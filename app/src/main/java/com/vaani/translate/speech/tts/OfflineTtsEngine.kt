package com.vaani.translate.speech.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.vaani.translate.domain.model.OfflineVoiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.Closeable
import java.util.Locale
import java.util.UUID

/**
 * Offline-aware Android TextToSpeech wrapper.
 * Checks Voice.isNetworkConnectionRequired() and refuses online-only voices in offline operation.
 */
class OfflineTtsEngine(context: Context) : Closeable {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _availableOfflineVoices = MutableStateFlow<List<OfflineVoiceInfo>>(emptyList())
    val availableOfflineVoices: StateFlow<List<OfflineVoiceInfo>> = _availableOfflineVoices.asStateFlow()

    private val _offlineVoiceLanguageCodes = MutableStateFlow<Set<String>>(emptySet())
    val offlineVoiceLanguageCodes: StateFlow<Set<String>> = _offlineVoiceLanguageCodes.asStateFlow()

    private val _allVoices = MutableStateFlow<List<OfflineVoiceInfo>>(emptyList())
    val allVoices: StateFlow<List<OfflineVoiceInfo>> = _allVoices.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _engineReady = MutableStateFlow(false)
    val engineReady: StateFlow<Boolean> = _engineReady.asStateFlow()

    private var onCompleteCallback: (() -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isInitialized = true
                    _engineReady.value = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            val cb = onCompleteCallback
                            onCompleteCallback = null
                            cb?.invoke()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _lastError.value = "Speech playback failed on this device."
                            val cb = onCompleteCallback
                            onCompleteCallback = null
                            cb?.invoke()
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _lastError.value = "Speech synthesis error ($errorCode)."
                            val cb = onCompleteCallback
                            onCompleteCallback = null
                            cb?.invoke()
                        }
                    })
                    refreshVoiceInventory()
                } else {
                    isInitialized = false
                    _engineReady.value = false
                    _lastError.value = "Text-to-Speech engine could not be initialized on this device."
                }
            }
        }.onFailure {
            isInitialized = false
            _engineReady.value = false
            _lastError.value = "No Text-to-Speech engine available."
        }
    }

    fun refreshVoiceInventory() {
        val engine = tts ?: return
        if (!isInitialized) return
        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val mapped = voices.mapNotNull { voice ->
            val locale = voice.locale ?: return@mapNotNull null
            val langCode = normalizeLangCode(locale.language)
            val qualityLabel = when {
                voice.quality >= Voice.QUALITY_VERY_HIGH -> "Very High"
                voice.quality >= Voice.QUALITY_HIGH -> "High"
                voice.quality >= Voice.QUALITY_NORMAL -> "Standard"
                else -> "Compact"
            }
            OfflineVoiceInfo(
                voiceName = voice.name,
                localeTag = locale.toLanguageTag(),
                languageCode = langCode,
                isNetworkRequired = voice.isNetworkConnectionRequired,
                qualityLabel = qualityLabel
            )
        }.sortedWith(compareBy({ it.isNetworkRequired }, { it.languageCode }, { it.voiceName }))

        _allVoices.value = mapped
        val offlineOnly = mapped.filter { !it.isNetworkRequired }
        _availableOfflineVoices.value = offlineOnly
        _offlineVoiceLanguageCodes.value = offlineOnly.map { it.languageCode }.toSet()
    }

    fun getOfflineVoicesForLanguage(languageCode: String): List<OfflineVoiceInfo> {
        val norm = normalizeLangCode(languageCode)
        return _availableOfflineVoices.value.filter { it.languageCode == norm }
    }

    fun hasOfflineVoice(languageCode: String): Boolean {
        val norm = normalizeLangCode(languageCode)
        return norm in _offlineVoiceLanguageCodes.value
    }

    fun speakOffline(
        text: String,
        languageCode: String,
        preferredVoiceName: String? = null,
        speechRate: Float = 1.0f,
        speechPitch: Float = 1.0f,
        flushQueue: Boolean = true,
        onComplete: (() -> Unit)? = null
    ): Boolean {
        val engine = tts
        if (!isInitialized || engine == null || text.isBlank()) {
            _lastError.value = if (!isInitialized) "Text-to-Speech engine not ready." else null
            onComplete?.invoke()
            return false
        }

        val normCode = normalizeLangCode(languageCode)
        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val matchingOffline = voices.filter { voice ->
            !voice.isNetworkConnectionRequired &&
                voice.locale != null &&
                normalizeLangCode(voice.locale.language) == normCode
        }

        if (matchingOffline.isEmpty()) {
            // Strictly refuse online-only voices in offline-first design
            _lastError.value = "No offline voice installed for '$languageCode'. Install voice data in system TTS settings."
            onComplete?.invoke()
            return false
        }

        val chosenVoice = matchingOffline.firstOrNull { it.name == preferredVoiceName }
            ?: matchingOffline.firstOrNull {
                normCode == "en" && it.locale.country.equals("IN", ignoreCase = true)
            }
            ?: matchingOffline.maxByOrNull { it.quality }
            ?: matchingOffline.first()

        engine.voice = chosenVoice
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        engine.setPitch(speechPitch.coerceIn(0.5f, 2.0f))
        onCompleteCallback = onComplete
        _lastError.value = null

        val mode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = UUID.randomUUID().toString()
        val status = engine.speak(text.trim(), mode, null, utteranceId)
        if (status == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            _lastError.value = "Unable to synthesize speech offline."
            onCompleteCallback = null
            onComplete?.invoke()
            return false
        }
        return true
    }

    fun stop() {
        onCompleteCallback = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun clearError() {
        _lastError.value = null
    }

    private fun normalizeLangCode(raw: String): String {
        return when (raw.lowercase(Locale.ROOT)) {
            "in" -> "id"
            "iw" -> "he"
            "ji" -> "yi"
            "tl", "fil" -> "tl"
            "nb", "nn" -> "no"
            else -> raw.lowercase(Locale.ROOT).substringBefore("-")
        }
    }

    override fun close() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
        _engineReady.value = false
    }
}
