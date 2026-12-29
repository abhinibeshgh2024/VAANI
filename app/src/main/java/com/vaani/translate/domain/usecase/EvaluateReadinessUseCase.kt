package com.vaani.translate.domain.usecase

import com.vaani.translate.domain.model.LanguageInfo
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.domain.model.OfflineReadinessStatus

class EvaluateReadinessUseCase {

    operator fun invoke(
        source: LanguageInfo,
        target: LanguageInfo,
        installedTranslateTags: Set<String>,
        installedAsrCodes: Set<String>,
        offlineVoiceCodes: Set<String>,
        downloadingPackIds: Set<String>
    ): LanguagePairReadiness {
        val translationSupported = source.supportsTranslation && target.supportsTranslation
        val sourceTranslateInstalled = source.code == "en" ||
            (source.mlKitTranslateTag != null && source.mlKitTranslateTag in installedTranslateTags)
        val targetTranslateInstalled = target.code == "en" ||
            (target.mlKitTranslateTag != null && target.mlKitTranslateTag in installedTranslateTags)

        val sourceAsrSupported = source.supportsOfflineAsr
        val sourceAsrInstalled = sourceAsrSupported && source.code in installedAsrCodes
        val targetVoiceAvailable = target.code in offlineVoiceCodes

        val isDownloading = downloadingPackIds.any { id ->
            id.endsWith(":${source.code}") || id.endsWith(":${target.code}")
        }

        val usesPivot = translationSupported && source.code != "en" && target.code != "en"

        val (status, summary) = when {
            isDownloading -> OfflineReadinessStatus.DOWNLOADING_MODELS to
                "Downloading required on-device language packs."

            !translationSupported -> OfflineReadinessStatus.TRANSLATION_UNAVAILABLE to
                buildString {
                    val missing = listOfNotNull(
                        source.name.takeUnless { source.supportsTranslation },
                        target.name.takeUnless { target.supportsTranslation }
                    ).joinToString(" & ")
                    append("On-device ML Kit translation does not support $missing.")
                }

            !sourceTranslateInstalled || !targetTranslateInstalled -> OfflineReadinessStatus.MODELS_MISSING to
                buildString {
                    val needed = listOfNotNull(
                        source.name.takeUnless { sourceTranslateInstalled },
                        target.name.takeUnless { targetTranslateInstalled }
                    ).joinToString(" and ")
                    append("Download $needed translation model to translate offline.")
                }

            !sourceAsrSupported && !targetVoiceAvailable -> OfflineReadinessStatus.PARTIALLY_READY to
                "Offline text translation ready. No verified offline speech model for ${source.name} or offline voice for ${target.name}."

            !sourceAsrSupported -> OfflineReadinessStatus.SPEECH_UNAVAILABLE to
                "Text translation & voice ready. Offline speech model unavailable for ${source.name}; use text entry or OCR."

            !sourceAsrInstalled && !targetVoiceAvailable -> OfflineReadinessStatus.PARTIALLY_READY to
                "Text translation ready. Download ${source.name} speech pack and install an offline ${target.name} TTS voice."

            !sourceAsrInstalled -> OfflineReadinessStatus.MODELS_MISSING to
                "Download the ${source.name} offline speech pack for live microphone input."

            !targetVoiceAvailable -> OfflineReadinessStatus.OFFLINE_VOICE_UNAVAILABLE to
                "Speech recognition & translation ready offline. No offline TTS voice installed for ${target.name} — text output only."

            else -> OfflineReadinessStatus.OFFLINE_READY to
                if (usesPivot) {
                    "Fully offline ready (uses English pivot model on-device)."
                } else {
                    "Fully offline ready for voice, translation, and speech output."
                }
        }

        return LanguagePairReadiness(
            overallStatus = status,
            sourceLanguage = source,
            targetLanguage = target,
            sourceAsrSupported = sourceAsrSupported,
            sourceAsrInstalled = sourceAsrInstalled,
            translationSupported = translationSupported,
            sourceTranslationInstalled = sourceTranslateInstalled,
            targetTranslationInstalled = targetTranslateInstalled,
            targetOfflineVoiceAvailable = targetVoiceAvailable,
            isDownloadingAny = isDownloading,
            usesEnglishPivot = usesPivot,
            summary = summary
        )
    }
}
