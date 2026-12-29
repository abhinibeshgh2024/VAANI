package com.vaani.translate.domain.model

enum class TranslationMode(val label: String) {
    CONVERSATION("Conversation"),
    ONE_WAY("Live Voice"),
    INTERPRETER("Interpreter"),
    TEXT("Text"),
    CAMERA("Camera OCR"),
    IMAGE("Image OCR")
}

enum class OfflineReadinessStatus(val label: String, val shortLabel: String) {
    OFFLINE_READY("Offline Ready", "Offline Ready"),
    PARTIALLY_READY("Partially Ready", "Partial"),
    MODELS_MISSING("Models Missing", "Missing Models"),
    DOWNLOADING_MODELS("Downloading Models", "Downloading"),
    SPEECH_UNAVAILABLE("Speech Recognition Unavailable", "No Offline ASR"),
    TRANSLATION_UNAVAILABLE("Translation Unavailable", "No Translation"),
    OFFLINE_VOICE_UNAVAILABLE("Offline Voice Unavailable", "Text Only")
}

data class LanguagePairReadiness(
    val overallStatus: OfflineReadinessStatus,
    val sourceLanguage: LanguageInfo,
    val targetLanguage: LanguageInfo,
    val sourceAsrSupported: Boolean,
    val sourceAsrInstalled: Boolean,
    val translationSupported: Boolean,
    val sourceTranslationInstalled: Boolean,
    val targetTranslationInstalled: Boolean,
    val targetOfflineVoiceAvailable: Boolean,
    val isDownloadingAny: Boolean,
    val usesEnglishPivot: Boolean,
    val summary: String
) {
    val canTranslateOfflineText: Boolean
        get() = translationSupported &&
            (sourceLanguage.code == "en" || sourceTranslationInstalled) &&
            (targetLanguage.code == "en" || targetTranslationInstalled)

    val canListenOffline: Boolean
        get() = sourceAsrSupported && sourceAsrInstalled

    val canSpeakOffline: Boolean
        get() = targetOfflineVoiceAvailable
}
