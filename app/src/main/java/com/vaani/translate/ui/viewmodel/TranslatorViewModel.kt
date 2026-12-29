package com.vaani.translate.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vaani.translate.AppContainer
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.domain.model.ActiveSpeaker
import com.vaani.translate.domain.model.ConversationMessage
import com.vaani.translate.domain.model.InterpreterPhase
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.domain.model.TranslationMode
import com.vaani.translate.translation.mlkit.TranslationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TranslatorViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _sourceLangCode = MutableStateFlow("en")
    val sourceLangCode: StateFlow<String> = _sourceLangCode.asStateFlow()

    private val _targetLangCode = MutableStateFlow("hi")
    val targetLangCode: StateFlow<String> = _targetLangCode.asStateFlow()

    // One-way translator state
    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _translatedText = MutableStateFlow("")
    val translatedText: StateFlow<String> = _translatedText.asStateFlow()

    private val _detectedLangCode = MutableStateFlow<String?>(null)
    val detectedLangCode: StateFlow<String?> = _detectedLangCode.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _lastSavedId = MutableStateFlow<Long?>(null)
    val lastSavedId: StateFlow<Long?> = _lastSavedId.asStateFlow()

    private val _lastSavedFavourite = MutableStateFlow(false)
    val lastSavedFavourite: StateFlow<Boolean> = _lastSavedFavourite.asStateFlow()

    // Two-way conversation state
    private val _activeSpeaker = MutableStateFlow(ActiveSpeaker.NONE)
    val activeSpeaker: StateFlow<ActiveSpeaker> = _activeSpeaker.asStateFlow()

    private val _conversationMessages = MutableStateFlow<List<ConversationMessage>>(emptyList())
    val conversationMessages: StateFlow<List<ConversationMessage>> = _conversationMessages.asStateFlow()

    // Continuous interpreter state
    private val _interpreterPhase = MutableStateFlow(InterpreterPhase.IDLE)
    val interpreterPhase: StateFlow<InterpreterPhase> = _interpreterPhase.asStateFlow()

    private val _interpreterTurn = MutableStateFlow(ActiveSpeaker.PERSON_A)
    val interpreterTurn: StateFlow<ActiveSpeaker> = _interpreterTurn.asStateFlow()

    private val _interpreterTranscript = MutableStateFlow<List<ConversationMessage>>(emptyList())
    val interpreterTranscript: StateFlow<List<ConversationMessage>> = _interpreterTranscript.asStateFlow()

    // Camera & Image OCR state
    private val _ocrExtractedText = MutableStateFlow("")
    val ocrExtractedText: StateFlow<String> = _ocrExtractedText.asStateFlow()

    private val _ocrTranslatedText = MutableStateFlow("")
    val ocrTranslatedText: StateFlow<String> = _ocrTranslatedText.asStateFlow()

    private val _ocrProcessing = MutableStateFlow(false)
    val ocrProcessing: StateFlow<Boolean> = _ocrProcessing.asStateFlow()

    // Live audio telemetry
    val isListening: StateFlow<Boolean> = container.asrEngine.isListening
    val micAmplitude: StateFlow<Float> = container.asrEngine.amplitude
    val isVoiceActive: StateFlow<Boolean> = container.asrEngine.isVoiceActive
    val isSpeaking: StateFlow<Boolean> = container.ttsEngine.isSpeaking

    val pairReadiness: StateFlow<LanguagePairReadiness> = combine(
        _sourceLangCode,
        _targetLangCode,
        container.modelManager.installedTranslateTags,
        container.modelManager.installedAsrCodes,
        container.ttsEngine.offlineVoiceLanguageCodes
    ) { src, tgt, trTags, asrCodes, voiceCodes ->
        val dlIds = container.modelManager.downloadingPackIds.value
        container.evaluateReadiness(
            source = LanguageCatalogue.getByCode(src),
            target = LanguageCatalogue.getByCode(tgt),
            installedTranslateTags = trTags,
            installedAsrCodes = asrCodes,
            offlineVoiceCodes = voiceCodes,
            downloadingPackIds = dlIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = container.evaluateReadiness(
            source = LanguageCatalogue.getByCode("en"),
            target = LanguageCatalogue.getByCode("hi"),
            installedTranslateTags = emptySet(),
            installedAsrCodes = emptySet(),
            offlineVoiceCodes = emptySet(),
            downloadingPackIds = emptySet()
        )
    )

    init {
        viewModelScope.launch {
            val prefs = container.settingsRepository.settings.first()
            _sourceLangCode.value = prefs.defaultSourceLang
            _targetLangCode.value = prefs.defaultTargetLang
        }
    }

    fun setSourceLanguage(code: String) {
        _sourceLangCode.value = code
        _errorMessage.value = null
    }

    fun setTargetLanguage(code: String) {
        _targetLangCode.value = code
        _errorMessage.value = null
    }

    fun swapLanguages() {
        val oldSrc = _sourceLangCode.value
        _sourceLangCode.value = _targetLangCode.value
        _targetLangCode.value = oldSrc
        _errorMessage.value = null
        if (_translatedText.value.isNotBlank()) {
            _inputText.value = _translatedText.value
            _translatedText.value = ""
        }
    }

    fun updateInputText(text: String) {
        _inputText.value = text
        _errorMessage.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearOneWay() {
        stopAllAudio()
        _inputText.value = ""
        _partialTranscript.value = ""
        _translatedText.value = ""
        _detectedLangCode.value = null
        _errorMessage.value = null
        _lastSavedId.value = null
        _lastSavedFavourite.value = false
    }

    fun translateOneWay(mode: TranslationMode = TranslationMode.TEXT, autoSpeakOverride: Boolean? = null) {
        val raw = _inputText.value.trim()
        if (raw.isEmpty()) return

        viewModelScope.launch {
            _isTranslating.value = true
            _errorMessage.value = null
            val prefs = container.settingsRepository.settings.first()

            var srcCode = _sourceLangCode.value
            if (prefs.autoDetectSource) {
                val detected = container.translationEngine.detectLanguageCode(raw)
                if (detected != null && LanguageCatalogue.findByCode(detected) != null) {
                    srcCode = detected
                    _detectedLangCode.value = detected
                }
            } else {
                _detectedLangCode.value = null
            }

            val tgtCode = _targetLangCode.value
            val srcInfo = LanguageCatalogue.getByCode(srcCode)
            val tgtInfo = LanguageCatalogue.getByCode(tgtCode)

            when (val res = container.translationEngine.translateOffline(
                text = raw,
                sourceTag = srcInfo.mlKitTranslateTag ?: srcCode,
                targetTag = tgtInfo.mlKitTranslateTag ?: tgtCode
            )) {
                is TranslationResult.Success -> {
                    _translatedText.value = res.translatedText
                    if (prefs.saveHistory && res.translatedText.isNotBlank()) {
                        val id = container.historyRepository.saveTranslation(
                            originalText = raw,
                            translatedText = res.translatedText,
                            sourceLangCode = srcCode,
                            targetLangCode = tgtCode,
                            mode = mode
                        )
                        _lastSavedId.value = id.takeIf { it > 0 }
                        _lastSavedFavourite.value = false
                    }
                    val shouldSpeak = autoSpeakOverride ?: prefs.autoSpeakTranslation
                    if (shouldSpeak && res.translatedText.isNotBlank()) {
                        speakText(res.translatedText, tgtCode)
                    }
                }

                is TranslationResult.Failure -> {
                    _errorMessage.value = res.reason
                }
            }
            _isTranslating.value = false
        }
    }

    fun toggleOneWayListening() {
        if (container.asrEngine.isListening.value) {
            container.asrEngine.stopListening()
            return
        }
        val srcCode = _sourceLangCode.value
        val lang = LanguageCatalogue.getByCode(srcCode)
        val modelDir = container.modelManager.getAsrModelDir(srcCode)
        if (!lang.supportsOfflineAsr) {
            _errorMessage.value = "No verified offline speech model available for ${lang.name}. Use manual text entry or OCR."
            return
        }
        if (modelDir == null) {
            _errorMessage.value = "Download the ${lang.name} speech pack in Language Packs to use offline voice input."
            return
        }
        _errorMessage.value = null
        _partialTranscript.value = ""
        container.ttsEngine.stop()
        container.asrEngine.startListening(
            modelDir = modelDir,
            onPartial = { partial -> _partialTranscript.value = partial },
            onFinal = { finalText ->
                _partialTranscript.value = ""
                _inputText.value = finalText
                translateOneWay(mode = TranslationMode.ONE_WAY)
            },
            onError = { err -> _errorMessage.value = err }
        )
    }

    // ================= TWO-WAY CONVERSATION =================

    fun toggleConversationTurn(speaker: ActiveSpeaker) {
        if (_activeSpeaker.value == speaker && container.asrEngine.isListening.value) {
            container.asrEngine.stopListening()
            _activeSpeaker.value = ActiveSpeaker.NONE
            return
        }
        // Strict alternating turn-taking: stop any previous capture or speech first
        container.asrEngine.stopListening()
        container.ttsEngine.stop()

        val srcCode = if (speaker == ActiveSpeaker.PERSON_A) _sourceLangCode.value else _targetLangCode.value
        val tgtCode = if (speaker == ActiveSpeaker.PERSON_A) _targetLangCode.value else _sourceLangCode.value
        val srcLang = LanguageCatalogue.getByCode(srcCode)
        val modelDir = container.modelManager.getAsrModelDir(srcCode)

        if (!srcLang.supportsOfflineAsr) {
            _errorMessage.value = "Offline speech recognition unavailable for ${srcLang.name}. Use the text input bar."
            return
        }
        if (modelDir == null) {
            _errorMessage.value = "Download ${srcLang.name} speech model in Language Packs first."
            return
        }

        _errorMessage.value = null
        _activeSpeaker.value = speaker
        _partialTranscript.value = ""

        container.asrEngine.startListening(
            modelDir = modelDir,
            onPartial = { partial -> _partialTranscript.value = partial },
            onFinal = { finalText ->
                _partialTranscript.value = ""
                container.asrEngine.stopListening()
                _activeSpeaker.value = ActiveSpeaker.NONE
                submitConversationText(speaker, finalText, srcCode, tgtCode)
            },
            onError = { err ->
                _activeSpeaker.value = ActiveSpeaker.NONE
                _errorMessage.value = err
            }
        )
    }

    fun submitConversationText(
        speaker: ActiveSpeaker,
        text: String,
        explicitSrc: String? = null,
        explicitTgt: String? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val srcCode = explicitSrc ?: if (speaker == ActiveSpeaker.PERSON_A) _sourceLangCode.value else _targetLangCode.value
        val tgtCode = explicitTgt ?: if (speaker == ActiveSpeaker.PERSON_A) _targetLangCode.value else _sourceLangCode.value

        viewModelScope.launch {
            _isTranslating.value = true
            val prefs = container.settingsRepository.settings.first()
            val srcInfo = LanguageCatalogue.getByCode(srcCode)
            val tgtInfo = LanguageCatalogue.getByCode(tgtCode)

            when (val res = container.translationEngine.translateOffline(
                text = clean,
                sourceTag = srcInfo.mlKitTranslateTag ?: srcCode,
                targetTag = tgtInfo.mlKitTranslateTag ?: tgtCode
            )) {
                is TranslationResult.Success -> {
                    val msg = ConversationMessage(
                        speaker = speaker,
                        sourceLangCode = srcCode,
                        targetLangCode = tgtCode,
                        originalText = clean,
                        translatedText = res.translatedText
                    )
                    _conversationMessages.value = _conversationMessages.value + msg
                    if (prefs.saveHistory) {
                        container.historyRepository.saveTranslation(
                            originalText = clean,
                            translatedText = res.translatedText,
                            sourceLangCode = srcCode,
                            targetLangCode = tgtCode,
                            mode = TranslationMode.CONVERSATION
                        )
                    }
                    if (prefs.autoSpeakTranslation) {
                        speakText(res.translatedText, tgtCode)
                    }
                }

                is TranslationResult.Failure -> {
                    _errorMessage.value = res.reason
                }
            }
            _isTranslating.value = false
        }
    }

    fun clearConversation() {
        stopAllAudio()
        _conversationMessages.value = emptyList()
        _activeSpeaker.value = ActiveSpeaker.NONE
    }

    // ================= CONTINUOUS INTERPRETER =================

    fun startInterpreter() {
        _errorMessage.value = null
        _interpreterPhase.value = InterpreterPhase.LISTENING
        listenCurrentInterpreterTurn()
    }

    fun pauseInterpreter() {
        container.asrEngine.stopListening()
        _interpreterPhase.value = InterpreterPhase.PAUSED
    }

    fun resumeInterpreter() {
        if (_interpreterPhase.value == InterpreterPhase.PAUSED) {
            _interpreterPhase.value = InterpreterPhase.LISTENING
            listenCurrentInterpreterTurn()
        }
    }

    fun switchInterpreterTurn() {
        val next = if (_interpreterTurn.value == ActiveSpeaker.PERSON_A) ActiveSpeaker.PERSON_B else ActiveSpeaker.PERSON_A
        _interpreterTurn.value = next
        if (_interpreterPhase.value == InterpreterPhase.LISTENING) {
            listenCurrentInterpreterTurn()
        }
    }

    fun stopInterpreter() {
        stopAllAudio()
        _interpreterPhase.value = InterpreterPhase.IDLE
    }

    fun clearInterpreterTranscript() {
        _interpreterTranscript.value = emptyList()
    }

    private fun listenCurrentInterpreterTurn() {
        val turn = _interpreterTurn.value
        val srcCode = if (turn == ActiveSpeaker.PERSON_A) _sourceLangCode.value else _targetLangCode.value
        val tgtCode = if (turn == ActiveSpeaker.PERSON_A) _targetLangCode.value else _sourceLangCode.value
        val srcLang = LanguageCatalogue.getByCode(srcCode)
        val modelDir = container.modelManager.getAsrModelDir(srcCode)

        if (!srcLang.supportsOfflineAsr || modelDir == null) {
            _interpreterPhase.value = InterpreterPhase.IDLE
            _errorMessage.value = if (!srcLang.supportsOfflineAsr) {
                "Offline speech model unavailable for ${srcLang.name}."
            } else {
                "Download the ${srcLang.name} speech pack before starting Continuous Interpreter."
            }
            return
        }

        _interpreterPhase.value = InterpreterPhase.LISTENING
        _partialTranscript.value = ""

        container.asrEngine.startListening(
            modelDir = modelDir,
            onPartial = { partial -> _partialTranscript.value = partial },
            onFinal = { finalText ->
                _partialTranscript.value = ""
                container.asrEngine.stopListening()
                processInterpreterUtterance(turn, finalText, srcCode, tgtCode)
            },
            onError = { err ->
                _errorMessage.value = err
                _interpreterPhase.value = InterpreterPhase.PAUSED
            }
        )
    }

    private fun processInterpreterUtterance(
        speaker: ActiveSpeaker,
        spokenText: String,
        srcCode: String,
        tgtCode: String
    ) {
        viewModelScope.launch {
            if (_interpreterPhase.value == InterpreterPhase.IDLE) return@launch
            _interpreterPhase.value = InterpreterPhase.PROCESSING
            val prefs = container.settingsRepository.settings.first()
            val srcInfo = LanguageCatalogue.getByCode(srcCode)
            val tgtInfo = LanguageCatalogue.getByCode(tgtCode)

            when (val res = container.translationEngine.translateOffline(
                text = spokenText,
                sourceTag = srcInfo.mlKitTranslateTag ?: srcCode,
                targetTag = tgtInfo.mlKitTranslateTag ?: tgtCode
            )) {
                is TranslationResult.Success -> {
                    val entry = ConversationMessage(
                        speaker = speaker,
                        sourceLangCode = srcCode,
                        targetLangCode = tgtCode,
                        originalText = spokenText,
                        translatedText = res.translatedText
                    )
                    _interpreterTranscript.value = _interpreterTranscript.value + entry
                    if (prefs.saveHistory) {
                        container.historyRepository.saveTranslation(
                            originalText = spokenText,
                            translatedText = res.translatedText,
                            sourceLangCode = srcCode,
                            targetLangCode = tgtCode,
                            mode = TranslationMode.INTERPRETER
                        )
                    }

                    // Alternate speaker for next turn
                    _interpreterTurn.value =
                        if (speaker == ActiveSpeaker.PERSON_A) ActiveSpeaker.PERSON_B else ActiveSpeaker.PERSON_A

                    if (prefs.autoSpeakTranslation && container.ttsEngine.hasOfflineVoice(tgtCode)) {
                        _interpreterPhase.value = InterpreterPhase.SPEAKING
                        // Never interrupt TTS unless user enabled allowInterruptTts
                        val spoken = container.ttsEngine.speakOffline(
                            text = res.translatedText,
                            languageCode = tgtCode,
                            preferredVoiceName = prefs.selectedVoiceByLang[tgtCode],
                            speechRate = prefs.speechRate,
                            speechPitch = prefs.speechPitch,
                            flushQueue = prefs.allowInterruptTts,
                            onComplete = {
                                if (_interpreterPhase.value == InterpreterPhase.SPEAKING) {
                                    listenCurrentInterpreterTurn()
                                }
                            }
                        )
                        if (!spoken && _interpreterPhase.value == InterpreterPhase.SPEAKING) {
                            listenCurrentInterpreterTurn()
                        }
                    } else if (_interpreterPhase.value != InterpreterPhase.PAUSED &&
                        _interpreterPhase.value != InterpreterPhase.IDLE
                    ) {
                        listenCurrentInterpreterTurn()
                    }
                }

                is TranslationResult.Failure -> {
                    _errorMessage.value = res.reason
                    _interpreterPhase.value = InterpreterPhase.PAUSED
                }
            }
        }
    }

    // ================= CAMERA & IMAGE OCR =================

    fun processImageForOcr(uri: Uri, mode: TranslationMode = TranslationMode.IMAGE) {
        viewModelScope.launch {
            _ocrProcessing.value = true
            _errorMessage.value = null
            _ocrExtractedText.value = ""
            _ocrTranslatedText.value = ""

            val srcLang = LanguageCatalogue.getByCode(_sourceLangCode.value)
            if (!srcLang.supportsOcr) {
                _ocrProcessing.value = false
                _errorMessage.value = "${srcLang.name} OCR script is not bundled in this offline build. Switch source language to a supported script (Latin, Devanagari, Chinese, Japanese, or Korean)."
                return@launch
            }

            val ocrRes = container.ocrEngine.recognizeFromUri(uri, srcLang.ocrScript)
            ocrRes.onSuccess { extracted ->
                if (extracted.isBlank()) {
                    _errorMessage.value = "No readable text found in the image."
                } else {
                    _ocrExtractedText.value = extracted
                    val tgtLang = LanguageCatalogue.getByCode(_targetLangCode.value)
                    val prefs = container.settingsRepository.settings.first()
                    when (val trRes = container.translationEngine.translateOffline(
                        text = extracted,
                        sourceTag = srcLang.mlKitTranslateTag ?: srcLang.code,
                        targetTag = tgtLang.mlKitTranslateTag ?: tgtLang.code
                    )) {
                        is TranslationResult.Success -> {
                            _ocrTranslatedText.value = trRes.translatedText
                            if (prefs.saveHistory) {
                                container.historyRepository.saveTranslation(
                                    originalText = extracted,
                                    translatedText = trRes.translatedText,
                                    sourceLangCode = srcLang.code,
                                    targetLangCode = tgtLang.code,
                                    mode = mode
                                )
                            }
                        }

                        is TranslationResult.Failure -> {
                            _errorMessage.value = trRes.reason
                        }
                    }
                }
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "On-device text recognition failed."
            }
            _ocrProcessing.value = false
        }
    }

    fun clearOcr() {
        _ocrExtractedText.value = ""
        _ocrTranslatedText.value = ""
        _errorMessage.value = null
    }

    // ================= AUDIO / FAVOURITES =================

    fun speakText(text: String, languageCode: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val prefs = container.settingsRepository.settings.first()
            val ok = container.ttsEngine.speakOffline(
                text = text,
                languageCode = languageCode,
                preferredVoiceName = prefs.selectedVoiceByLang[languageCode],
                speechRate = prefs.speechRate,
                speechPitch = prefs.speechPitch,
                flushQueue = true
            )
            if (!ok) {
                container.ttsEngine.lastError.value?.let { _errorMessage.value = it }
            }
        }
    }

    fun toggleLastSavedFavourite() {
        val id = _lastSavedId.value ?: return
        val next = !_lastSavedFavourite.value
        _lastSavedFavourite.value = next
        viewModelScope.launch {
            container.historyRepository.setFavourite(id, next)
        }
    }

    fun stopAllAudio() {
        container.asrEngine.stopListening()
        container.ttsEngine.stop()
        _activeSpeaker.value = ActiveSpeaker.NONE
        _partialTranscript.value = ""
    }

    override fun onCleared() {
        stopAllAudio()
        super.onCleared()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TranslatorViewModel(container) as T
        }
    }
}
