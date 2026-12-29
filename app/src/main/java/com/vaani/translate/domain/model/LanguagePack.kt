package com.vaani.translate.domain.model

enum class ModelPackType(val label: String) {
    TRANSLATION("Translation"),
    SPEECH_RECOGNITION("Speech"),
    SPEECH_SYNTHESIS("Voice (TTS)"),
    OCR("OCR Script")
}

enum class ModelPackStatus(val label: String) {
    AVAILABLE("Not Installed"),
    DOWNLOADING("Downloading"),
    EXTRACTING("Verifying"),
    INSTALLED("Installed"),
    FAILED("Failed"),
    UNAVAILABLE("Unavailable"),
    BUNDLED("Built-in Offline")
}

data class LanguagePack(
    val id: String,
    val languageCode: String,
    val languageName: String,
    val nativeName: String,
    val type: ModelPackType,
    val status: ModelPackStatus,
    val approxSizeBytes: Long?,
    val actualSizeBytes: Long = 0L,
    val progress: Float = 0f,
    val lastVerifiedEpochMs: Long? = null,
    val detailText: String = "",
    val errorMessage: String? = null,
    val isRecommended: Boolean = false
)
