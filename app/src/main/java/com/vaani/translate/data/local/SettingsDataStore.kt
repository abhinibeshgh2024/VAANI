package com.vaani.translate.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vaani.translate.domain.model.AppSettings
import com.vaani.translate.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaaniDataStore: DataStore<Preferences> by preferencesDataStore(name = "vaani_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEFAULT_SOURCE = stringPreferencesKey("default_source_lang")
        val DEFAULT_TARGET = stringPreferencesKey("default_target_lang")
        val AUTO_DETECT_SOURCE = booleanPreferencesKey("auto_detect_source")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_translation")
        val ALLOW_INTERRUPT_TTS = booleanPreferencesKey("allow_interrupt_tts")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only_mode")
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val AUTO_DELETE_DAYS = intPreferencesKey("auto_delete_history_days")
        val FAV_LANGS = stringSetPreferencesKey("favourite_languages")
        val SELECTED_VOICES = stringSetPreferencesKey("selected_voices_map")
        val VERIFIED_MODELS = stringSetPreferencesKey("verified_model_timestamps")
    }

    val settingsFlow: Flow<AppSettings> = context.vaaniDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        val voicesMap = (prefs[Keys.SELECTED_VOICES] ?: emptySet())
            .mapNotNull { entry ->
                val idx = entry.indexOf('=')
                if (idx > 0 && idx < entry.lastIndex) {
                    entry.substring(0, idx) to entry.substring(idx + 1)
                } else null
            }.toMap()

        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            defaultSourceLang = prefs[Keys.DEFAULT_SOURCE] ?: "en",
            defaultTargetLang = prefs[Keys.DEFAULT_TARGET] ?: "hi",
            autoDetectSource = prefs[Keys.AUTO_DETECT_SOURCE] ?: false,
            autoSpeakTranslation = prefs[Keys.AUTO_SPEAK] ?: true,
            allowInterruptTts = prefs[Keys.ALLOW_INTERRUPT_TTS] ?: false,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            selectedVoiceByLang = voicesMap,
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: true,
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY] ?: false,
            saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
            autoDeleteHistoryDays = prefs[Keys.AUTO_DELETE_DAYS] ?: 0,
            favouriteLanguageCodes = prefs[Keys.FAV_LANGS] ?: setOf("en", "hi", "gu", "te", "fr", "es")
        )
    }

    val verifiedTimestampsFlow: Flow<Map<String, Long>> = context.vaaniDataStore.data.map { prefs ->
        (prefs[Keys.VERIFIED_MODELS] ?: emptySet()).mapNotNull { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0) {
                val ts = entry.substring(idx + 1).toLongOrNull()
                if (ts != null) entry.substring(0, idx) to ts else null
            } else null
        }.toMap()
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.vaaniDataStore.edit { prefs ->
            val currentTheme = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM)
            val currentVoices = (prefs[Keys.SELECTED_VOICES] ?: emptySet())
                .mapNotNull { entry ->
                    val idx = entry.indexOf('=')
                    if (idx > 0 && idx < entry.lastIndex) {
                        entry.substring(0, idx) to entry.substring(idx + 1)
                    } else null
                }.toMap()

            val current = AppSettings(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                defaultSourceLang = prefs[Keys.DEFAULT_SOURCE] ?: "en",
                defaultTargetLang = prefs[Keys.DEFAULT_TARGET] ?: "hi",
                autoDetectSource = prefs[Keys.AUTO_DETECT_SOURCE] ?: false,
                autoSpeakTranslation = prefs[Keys.AUTO_SPEAK] ?: true,
                allowInterruptTts = prefs[Keys.ALLOW_INTERRUPT_TTS] ?: false,
                speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
                speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
                selectedVoiceByLang = currentVoices,
                themeMode = currentTheme,
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: true,
                offlineOnlyMode = prefs[Keys.OFFLINE_ONLY] ?: false,
                saveHistory = prefs[Keys.SAVE_HISTORY] ?: true,
                autoDeleteHistoryDays = prefs[Keys.AUTO_DELETE_DAYS] ?: 0,
                favouriteLanguageCodes = prefs[Keys.FAV_LANGS] ?: setOf("en", "hi", "gu", "te", "fr", "es")
            )
            val next = transform(current)
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.DEFAULT_SOURCE] = next.defaultSourceLang
            prefs[Keys.DEFAULT_TARGET] = next.defaultTargetLang
            prefs[Keys.AUTO_DETECT_SOURCE] = next.autoDetectSource
            prefs[Keys.AUTO_SPEAK] = next.autoSpeakTranslation
            prefs[Keys.ALLOW_INTERRUPT_TTS] = next.allowInterruptTts
            prefs[Keys.SPEECH_RATE] = next.speechRate.coerceIn(0.5f, 2.0f)
            prefs[Keys.SPEECH_PITCH] = next.speechPitch.coerceIn(0.5f, 2.0f)
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = next.dynamicColor
            prefs[Keys.WIFI_ONLY] = next.wifiOnlyDownloads
            prefs[Keys.OFFLINE_ONLY] = next.offlineOnlyMode
            prefs[Keys.SAVE_HISTORY] = next.saveHistory
            prefs[Keys.AUTO_DELETE_DAYS] = next.autoDeleteHistoryDays
            prefs[Keys.FAV_LANGS] = next.favouriteLanguageCodes
            prefs[Keys.SELECTED_VOICES] = next.selectedVoiceByLang.entries.map { "${it.key}=${it.value}" }.toSet()
        }
    }

    suspend fun recordVerification(packId: String, timestampMs: Long) {
        context.vaaniDataStore.edit { prefs ->
            val map = (prefs[Keys.VERIFIED_MODELS] ?: emptySet())
                .mapNotNull { entry ->
                    val idx = entry.indexOf('=')
                    if (idx > 0) entry.substring(0, idx) to entry.substring(idx + 1) else null
                }.toMap().toMutableMap()
            map[packId] = timestampMs.toString()
            prefs[Keys.VERIFIED_MODELS] = map.entries.map { "${it.key}=${it.value}" }.toSet()
        }
    }

    suspend fun clearVerification(packId: String) {
        context.vaaniDataStore.edit { prefs ->
            val filtered = (prefs[Keys.VERIFIED_MODELS] ?: emptySet())
                .filterNot { it.startsWith("$packId=") }
                .toSet()
            prefs[Keys.VERIFIED_MODELS] = filtered
        }
    }
}
