package com.vaani.translate.data

import com.google.mlkit.nl.translate.TranslateLanguage
import com.vaani.translate.domain.model.LanguageInfo
import com.vaani.translate.domain.model.LanguageRegion
import com.vaani.translate.domain.model.OcrScript
import com.vaani.translate.domain.model.VoskModelSpec

/**
 * Verified language capability catalogue covering 22 Indian and 30 International languages.
 *
 * Honesty rules:
 * - Only languages explicitly present in Google ML Kit TranslateLanguage are marked as translatable.
 * - Only official Alpha Cephei Vosk small models with verified filenames/sizes are linked for ASR.
 * - Only scripts bundled in this APK (Latin, Devanagari, Chinese, Japanese, Korean) are marked OCR-ready.
 */
object LanguageCatalogue {

    private const val VOSK_BASE = "https://alphacephei.com/vosk/models"

    private fun vosk(modelId: String, approxSizeMb: Int, notes: String): VoskModelSpec =
        VoskModelSpec(
            modelId = modelId,
            zipFileName = "$modelId.zip",
            downloadUrl = "$VOSK_BASE/$modelId.zip",
            approxSizeMb = approxSizeMb,
            notes = notes
        )

    private fun mlTag(code: String): String? = runCatching {
        TranslateLanguage.fromLanguageTag(code)
    }.getOrNull()

    val allLanguages: List<LanguageInfo> by lazy {
        listOf(
            // ================= INDIAN LANGUAGES (22) =================
            LanguageInfo(
                code = "en",
                name = "English",
                nativeName = "English",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("en"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-en-in-0.4", 36, "Official Vosk Indian English small model"),
                isRecommended = true
            ),
            LanguageInfo(
                code = "hi",
                name = "Hindi",
                nativeName = "हिन्दी",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("hi"),
                ocrScript = OcrScript.DEVANAGARI,
                voskModel = vosk("vosk-model-small-hi-0.22", 42, "Official Vosk Hindi small model"),
                isRecommended = true
            ),
            LanguageInfo(
                code = "bn",
                name = "Bengali",
                nativeName = "বাংলা",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("bn"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = null,
                isRecommended = true
            ),
            LanguageInfo(
                code = "as",
                name = "Assamese",
                nativeName = "অসমীয়া",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "or",
                name = "Odia",
                nativeName = "ଓଡ଼ିଆ",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "ta",
                name = "Tamil",
                nativeName = "தமிழ்",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("ta"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = null,
                isRecommended = true
            ),
            LanguageInfo(
                code = "te",
                name = "Telugu",
                nativeName = "తెలుగు",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("te"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = vosk("vosk-model-small-te-0.42", 58, "Official Vosk Telugu small model"),
                isRecommended = true
            ),
            LanguageInfo(
                code = "kn",
                name = "Kannada",
                nativeName = "ಕನ್ನಡ",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("kn"),
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "ml",
                name = "Malayalam",
                nativeName = "മലയാളം",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "mr",
                name = "Marathi",
                nativeName = "मराठी",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("mr"),
                ocrScript = OcrScript.DEVANAGARI,
                isRecommended = true
            ),
            LanguageInfo(
                code = "gu",
                name = "Gujarati",
                nativeName = "ગુજરાતી",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("gu"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = vosk("vosk-model-small-gu-0.42", 100, "Official Vosk Gujarati small model"),
                isRecommended = true
            ),
            LanguageInfo(
                code = "pa",
                name = "Punjabi",
                nativeName = "ਪੰਜਾਬੀ",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "ur",
                name = "Urdu",
                nativeName = "اردو",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = mlTag("ur"),
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "sa",
                name = "Sanskrit",
                nativeName = "संस्कृतम्",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.DEVANAGARI
            ),
            LanguageInfo(
                code = "ne",
                name = "Nepali",
                nativeName = "नेपाली",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.DEVANAGARI
            ),
            LanguageInfo(
                code = "ks",
                name = "Kashmiri",
                nativeName = "کٲشُر",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "sd",
                name = "Sindhi",
                nativeName = "سنڌي",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "kok",
                name = "Konkani",
                nativeName = "कोंकणी",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.DEVANAGARI
            ),
            LanguageInfo(
                code = "mni",
                name = "Manipuri",
                nativeName = "মৈতৈলোন্",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "brx",
                name = "Bodo",
                nativeName = "बड़ो",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.DEVANAGARI
            ),
            LanguageInfo(
                code = "doi",
                name = "Dogri",
                nativeName = "डोगरी",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.DEVANAGARI
            ),
            LanguageInfo(
                code = "sat",
                name = "Santali",
                nativeName = "ᱥᱟᱱᱛᱟᱲᱤ",
                region = LanguageRegion.INDIAN,
                mlKitTranslateTag = null,
                ocrScript = OcrScript.UNSUPPORTED
            ),

            // ================= INTERNATIONAL LANGUAGES (30) =================
            LanguageInfo(
                code = "fr",
                name = "French",
                nativeName = "Français",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("fr"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-fr-0.22", 41, "Official Vosk French small model"),
                isRecommended = true
            ),
            LanguageInfo(
                code = "de",
                name = "German",
                nativeName = "Deutsch",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("de"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-de-0.15", 45, "Official Vosk German small model")
            ),
            LanguageInfo(
                code = "es",
                name = "Spanish",
                nativeName = "Español",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("es"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-es-0.42", 39, "Official Vosk Spanish small model"),
                isRecommended = true
            ),
            LanguageInfo(
                code = "pt",
                name = "Portuguese",
                nativeName = "Português",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("pt"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-pt-0.3", 31, "Official Vosk Portuguese small model")
            ),
            LanguageInfo(
                code = "it",
                name = "Italian",
                nativeName = "Italiano",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("it"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-it-0.22", 48, "Official Vosk Italian small model")
            ),
            LanguageInfo(
                code = "nl",
                name = "Dutch",
                nativeName = "Nederlands",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("nl"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-nl-0.22", 39, "Official Vosk Dutch small model")
            ),
            LanguageInfo(
                code = "ru",
                name = "Russian",
                nativeName = "Русский",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("ru"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = vosk("vosk-model-small-ru-0.22", 45, "Official Vosk Russian small model")
            ),
            LanguageInfo(
                code = "uk",
                name = "Ukrainian",
                nativeName = "Українська",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("uk"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = vosk("vosk-model-small-uk-v3-nano", 73, "Official Vosk Ukrainian nano model")
            ),
            LanguageInfo(
                code = "pl",
                name = "Polish",
                nativeName = "Polski",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("pl"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-pl-0.22", 50, "Official Vosk Polish small model")
            ),
            LanguageInfo(
                code = "ar",
                name = "Arabic",
                nativeName = "العربية",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("ar"),
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "fa",
                name = "Persian",
                nativeName = "فارسی",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("fa"),
                ocrScript = OcrScript.UNSUPPORTED,
                voskModel = vosk("vosk-model-small-fa-0.42", 53, "Official Vosk Persian small model")
            ),
            LanguageInfo(
                code = "tr",
                name = "Turkish",
                nativeName = "Türkçe",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("tr"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-tr-0.3", 35, "Official Vosk Turkish small model")
            ),
            LanguageInfo(
                code = "ja",
                name = "Japanese",
                nativeName = "日本語",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("ja"),
                ocrScript = OcrScript.JAPANESE,
                voskModel = vosk("vosk-model-small-ja-0.22", 48, "Official Vosk Japanese small model")
            ),
            LanguageInfo(
                code = "ko",
                name = "Korean",
                nativeName = "한국어",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("ko"),
                ocrScript = OcrScript.KOREAN,
                voskModel = vosk("vosk-model-small-ko-0.22", 82, "Official Vosk Korean small model")
            ),
            LanguageInfo(
                code = "zh",
                name = "Chinese",
                nativeName = "中文",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("zh"),
                ocrScript = OcrScript.CHINESE,
                voskModel = vosk("vosk-model-small-cn-0.22", 42, "Official Vosk Chinese small model")
            ),
            LanguageInfo(
                code = "th",
                name = "Thai",
                nativeName = "ไทย",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("th"),
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "vi",
                name = "Vietnamese",
                nativeName = "Tiếng Việt",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("vi"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-vn-0.4", 32, "Official Vosk Vietnamese small model")
            ),
            LanguageInfo(
                code = "id",
                name = "Indonesian",
                nativeName = "Bahasa Indonesia",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("id"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "ms",
                name = "Malay",
                nativeName = "Bahasa Melayu",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("ms"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "tl",
                name = "Filipino",
                nativeName = "Filipino",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("tl"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "sw",
                name = "Swahili",
                nativeName = "Kiswahili",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("sw"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "el",
                name = "Greek",
                nativeName = "Ελληνικά",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("el"),
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "he",
                name = "Hebrew",
                nativeName = "עברית",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("he"),
                ocrScript = OcrScript.UNSUPPORTED
            ),
            LanguageInfo(
                code = "ro",
                name = "Romanian",
                nativeName = "Română",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("ro"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "sv",
                name = "Swedish",
                nativeName = "Svenska",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("sv"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-sv-rhasspy-0.15", 289, "Official Vosk Swedish model (Rhasspy)")
            ),
            LanguageInfo(
                code = "no",
                name = "Norwegian",
                nativeName = "Norsk",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("no"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "da",
                name = "Danish",
                nativeName = "Dansk",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("da"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "fi",
                name = "Finnish",
                nativeName = "Suomi",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("fi"),
                ocrScript = OcrScript.LATIN
            ),
            LanguageInfo(
                code = "cs",
                name = "Czech",
                nativeName = "Čeština",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("cs"),
                ocrScript = OcrScript.LATIN,
                voskModel = vosk("vosk-model-small-cs-0.4-rhasspy", 44, "Official Vosk Czech small model")
            ),
            LanguageInfo(
                code = "hu",
                name = "Hungarian",
                nativeName = "Magyar",
                region = LanguageRegion.INTERNATIONAL,
                mlKitTranslateTag = mlTag("hu"),
                ocrScript = OcrScript.LATIN
            )
        )
    }

    private val byCode: Map<String, LanguageInfo> by lazy { allLanguages.associateBy { it.code } }

    fun getByCode(code: String): LanguageInfo = byCode[code] ?: byCode.getValue("en")

    fun findByCode(code: String): LanguageInfo? = byCode[code]

    fun indianLanguages(): List<LanguageInfo> =
        allLanguages.filter { it.region == LanguageRegion.INDIAN }

    fun internationalLanguages(): List<LanguageInfo> =
        allLanguages.filter { it.region == LanguageRegion.INTERNATIONAL }

    fun recommendedLanguages(): List<LanguageInfo> =
        allLanguages.filter { it.isRecommended }
}
