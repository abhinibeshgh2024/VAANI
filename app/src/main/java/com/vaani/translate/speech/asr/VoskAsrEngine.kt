package com.vaani.translate.speech.asr

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.Closeable
import java.io.File
import kotlin.math.sqrt

sealed class AsrEvent {
    data object Idle : AsrEvent()
    data class Partial(val text: String) : AsrEvent()
    data class Final(val text: String) : AsrEvent()
    data class Error(val message: String) : AsrEvent()
}

/**
 * Genuine on-device offline speech recognition engine powered by Vosk (Kaldi/Sherpa-style local graph).
 * Streams 16kHz PCM mono audio directly from AudioRecord on Dispatchers.IO.
 * Never records to disk or uploads audio anywhere.
 */
class VoskAsrEngine : Closeable {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var loadedModelPath: String? = null
    private var loadedModel: Model? = null
    private var activeRecognizer: Recognizer? = null
    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    private val _event = MutableStateFlow<AsrEvent>(AsrEvent.Idle)
    val event: StateFlow<AsrEvent> = _event.asStateFlow()

    private val sampleRate = 16000
    private val speechRmsThreshold = 750.0
    private val silenceSegmentationMs = 1500L

    @SuppressLint("MissingPermission")
    fun startListening(
        modelDir: File,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopListening()

        if (!modelDir.exists() || !modelDir.isDirectory) {
            val msg = "Offline speech model is not installed locally."
            _event.value = AsrEvent.Error(msg)
            onError(msg)
            return
        }

        recordingJob = scope.launch {
            try {
                val model = ensureModelLoaded(modelDir)
                val recognizer = Recognizer(model, sampleRate.toFloat()).apply {
                    setWords(false)
                }
                activeRecognizer = recognizer

                val minBufferSize = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBufferSize <= 0) {
                    val msg = "Microphone does not support 16 kHz PCM capture."
                    _event.value = AsrEvent.Error(msg)
                    onError(msg)
                    return@launch
                }

                val bufferSize = (minBufferSize * 2).coerceAtLeast(4096)
                val recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    val msg = "Unable to open microphone. Check microphone permissions."
                    _event.value = AsrEvent.Error(msg)
                    onError(msg)
                    return@launch
                }

                audioRecord = recorder
                recorder.startRecording()
                _isListening.value = true
                _event.value = AsrEvent.Idle

                val buffer = ShortArray(2048)
                var hasSpeechInSegment = false
                var lastSpeechTimestampMs = System.currentTimeMillis()
                var lastPartial = ""

                while (isActive && _isListening.value) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) continue

                    val rms = computeRms(buffer, read)
                    _amplitude.value = (rms / 6000.0).toFloat().coerceIn(0f, 1f)
                    val now = System.currentTimeMillis()
                    val speaking = rms > speechRmsThreshold
                    _isVoiceActive.value = speaking
                    if (speaking) {
                        hasSpeechInSegment = true
                        lastSpeechTimestampMs = now
                    }

                    val isFinalChunk = recognizer.acceptWaveForm(buffer, read)
                    if (isFinalChunk) {
                        val finalText = extractJsonField(recognizer.result, "text")
                        if (finalText.isNotBlank()) {
                            lastPartial = ""
                            hasSpeechInSegment = false
                            _event.value = AsrEvent.Final(finalText)
                            onFinal(finalText)
                        }
                    } else {
                        val partial = extractJsonField(recognizer.partialResult, "partial")
                        if (partial.isNotBlank() && partial != lastPartial) {
                            lastPartial = partial
                            _event.value = AsrEvent.Partial(partial)
                            onPartial(partial)
                        }
                        // Voice activity + silence sentence segmentation
                        if (hasSpeechInSegment && (now - lastSpeechTimestampMs) >= silenceSegmentationMs && partial.isNotBlank()) {
                            val flushed = extractJsonField(recognizer.finalResult, "text")
                            val resolved = flushed.ifBlank { partial }
                            lastPartial = ""
                            hasSpeechInSegment = false
                            if (resolved.isNotBlank()) {
                                _event.value = AsrEvent.Final(resolved)
                                onFinal(resolved)
                            }
                            recognizer.reset()
                        }
                    }
                }

                // Flush trailing utterance on manual stop
                val tail = extractJsonField(recognizer.finalResult, "text")
                if (tail.isNotBlank()) {
                    _event.value = AsrEvent.Final(tail)
                    onFinal(tail)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: SecurityException) {
                val msg = "Microphone permission is required for offline voice input."
                _event.value = AsrEvent.Error(msg)
                onError(msg)
            } catch (e: Throwable) {
                val msg = "Offline speech engine error: ${e.localizedMessage ?: e.javaClass.simpleName}"
                _event.value = AsrEvent.Error(msg)
                onError(msg)
            } finally {
                releaseCaptureResources()
            }
        }
    }

    fun stopListening() {
        _isListening.value = false
        _isVoiceActive.value = false
        _amplitude.value = 0f
        recordingJob?.cancel()
        recordingJob = null
        releaseCaptureResources()
    }

    private fun releaseCaptureResources() {
        _isListening.value = false
        _isVoiceActive.value = false
        _amplitude.value = 0f
        runCatching {
            audioRecord?.let { rec ->
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
                rec.release()
            }
        }
        audioRecord = null
        runCatching { activeRecognizer?.close() }
        activeRecognizer = null
    }

    private fun ensureModelLoaded(modelDir: File): Model {
        val path = modelDir.absolutePath
        if (loadedModelPath == path && loadedModel != null) {
            return loadedModel!!
        }
        runCatching { loadedModel?.close() }
        loadedModel = Model(path)
        loadedModelPath = path
        return loadedModel!!
    }

    private fun computeRms(buffer: ShortArray, readCount: Int): Double {
        var sum = 0.0
        for (i in 0 until readCount) {
            val s = buffer[i].toDouble()
            sum += s * s
        }
        return sqrt(sum / readCount.coerceAtLeast(1))
    }

    private fun extractJsonField(json: String?, key: String): String {
        if (json.isNullOrBlank()) return ""
        return runCatching { JSONObject(json).optString(key, "").trim() }.getOrDefault("")
    }

    override fun close() {
        stopListening()
        runCatching { loadedModel?.close() }
        loadedModel = null
        loadedModelPath = null
    }
}
