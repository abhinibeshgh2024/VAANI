package com.vaani.translate.domain.model

enum class LanguageRegion(val label: String) {
    INDIAN("Indian Languages"),
    INTERNATIONAL("International")
}

enum class OcrScript(val label: String, val isBundled: Boolean) {
    LATIN("Latin OCR", true),
    DEVANAGARI("Devanagari OCR", true),
    CHINESE("Chinese OCR", true),
    JAPANESE("Japanese OCR", true),
    KOREAN("Korean OCR", true),
    UNSUPPORTED("OCR Unavailable", false)
}

data class VoskModelSpec(
    val modelId: String,
    val zipFileName: String,
    val downloadUrl: String,
    val approxSizeMb: Int,
    val notes: String
)

data class LanguageInfo(
    val code: String,
    val name: String,
    val nativeName: String,
    val region: LanguageRegion,
    val mlKitTranslateTag: String?,
    val ocrScript: OcrScript,
    val voskModel: VoskModelSpec? = null,
    val isRecommended: Boolean = false
) {
    val supportsTranslation: Boolean get() = mlKitTranslateTag != null
    val supportsOfflineAsr: Boolean get() = voskModel != null
    val supportsOcr: Boolean get() = ocrScript.isBundled
}
