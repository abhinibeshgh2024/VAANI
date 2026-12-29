package com.example

import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.domain.model.OfflineReadinessStatus
import com.vaani.translate.domain.usecase.EvaluateReadinessUseCase
import com.vaani.translate.util.NetworkAndStorageUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaaniReadinessAndCatalogueTest {

    private val evaluator = EvaluateReadinessUseCase()

    @Test
    fun catalogue_containsAll22IndianAnd30InternationalLanguages() {
        assertEquals(22, LanguageCatalogue.indianLanguages().size)
        assertEquals(30, LanguageCatalogue.internationalLanguages().size)
        assertEquals(52, LanguageCatalogue.allLanguages.size)
    }

    @Test
    fun catalogue_neverInventsUnsupportedVoskUrls() {
        LanguageCatalogue.allLanguages.forEach { lang ->
            lang.voskModel?.let { spec ->
                assertTrue(spec.downloadUrl.startsWith("https://alphacephei.com/vosk/models/"))
                assertTrue(spec.zipFileName.endsWith(".zip"))
                assertTrue(spec.approxSizeMb > 0)
            }
        }
        // Bengali & Tamil have no verified official small Alpha Cephei URL in our registry
        assertFalse(LanguageCatalogue.getByCode("bn").supportsOfflineAsr)
        assertFalse(LanguageCatalogue.getByCode("ta").supportsOfflineAsr)
    }

    @Test
    fun readiness_reportsOfflineReadyOnlyWhenAllThreeCapabilitiesPresent() {
        val en = LanguageCatalogue.getByCode("en")
        val hi = LanguageCatalogue.getByCode("hi")

        val ready = evaluator(
            source = en,
            target = hi,
            installedTranslateTags = setOf("hi"),
            installedAsrCodes = setOf("en"),
            offlineVoiceCodes = setOf("hi"),
            downloadingPackIds = emptySet()
        )
        assertEquals(OfflineReadinessStatus.OFFLINE_READY, ready.overallStatus)
        assertFalse(ready.usesEnglishPivot)
    }

    @Test
    fun readiness_detectsEnglishPivotForNonEnglishPair() {
        val hi = LanguageCatalogue.getByCode("hi")
        val fr = LanguageCatalogue.getByCode("fr")

        val ready = evaluator(
            source = hi,
            target = fr,
            installedTranslateTags = setOf("hi", "fr"),
            installedAsrCodes = setOf("hi"),
            offlineVoiceCodes = setOf("fr"),
            downloadingPackIds = emptySet()
        )
        assertEquals(OfflineReadinessStatus.OFFLINE_READY, ready.overallStatus)
        assertTrue(ready.usesEnglishPivot)
    }

    @Test
    fun readiness_reportsTranslationUnavailableForUnsupportedIndicLanguage() {
        val en = LanguageCatalogue.getByCode("en")
        val asLang = LanguageCatalogue.getByCode("as") // Assamese

        val res = evaluator(
            source = en,
            target = asLang,
            installedTranslateTags = setOf("en", "hi"),
            installedAsrCodes = setOf("en"),
            offlineVoiceCodes = emptySet(),
            downloadingPackIds = emptySet()
        )
        assertEquals(OfflineReadinessStatus.TRANSLATION_UNAVAILABLE, res.overallStatus)
    }

    @Test
    fun readiness_reportsSpeechUnavailableWhenNoVerifiedAsrExists() {
        val bn = LanguageCatalogue.getByCode("bn")
        val en = LanguageCatalogue.getByCode("en")

        val res = evaluator(
            source = bn,
            target = en,
            installedTranslateTags = setOf("bn"),
            installedAsrCodes = emptySet(),
            offlineVoiceCodes = setOf("en"),
            downloadingPackIds = emptySet()
        )
        assertEquals(OfflineReadinessStatus.SPEECH_UNAVAILABLE, res.overallStatus)
    }

    @Test
    fun readiness_reportsOfflineVoiceUnavailableWhenTtsMissing() {
        val en = LanguageCatalogue.getByCode("en")
        val hi = LanguageCatalogue.getByCode("hi")

        val res = evaluator(
            source = en,
            target = hi,
            installedTranslateTags = setOf("hi"),
            installedAsrCodes = setOf("en"),
            offlineVoiceCodes = emptySet(),
            downloadingPackIds = emptySet()
        )
        assertEquals(OfflineReadinessStatus.OFFLINE_VOICE_UNAVAILABLE, res.overallStatus)
    }

    @Test
    fun readiness_reportsModelsMissingWhenTranslationPackNotDownloaded() {
        val en = LanguageCatalogue.getByCode("en")
        val hi = LanguageCatalogue.getByCode("hi")

        val res = evaluator(
            source = en,
            target = hi,
            installedTranslateTags = emptySet(),
            installedAsrCodes = setOf("en"),
            offlineVoiceCodes = setOf("hi"),
            downloadingPackIds = emptySet()
        )
        assertEquals(OfflineReadinessStatus.MODELS_MISSING, res.overallStatus)
    }

    @Test
    fun formatBytes_formatsCorrectly() {
        assertEquals("0 MB", NetworkAndStorageUtils.formatBytes(0))
        assertEquals("42 MB", NetworkAndStorageUtils.formatBytes(42L * 1024L * 1024L))
        assertEquals("1.5 GB", NetworkAndStorageUtils.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }
}
