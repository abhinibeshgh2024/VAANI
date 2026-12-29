package com.vaani.translate.domain.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val defaultSourceLang: String = "en",
    val defaultTargetLang: String = "hi",
    val autoDetectSource: Boolean = false,
    val autoSpeakTranslation: Boolean = true,
    val allowInterruptTts: Boolean = false,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val selectedVoiceByLang: Map<String, String> = emptyMap(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val offlineOnlyMode: Boolean = false,
    val saveHistory: Boolean = true,
    val autoDeleteHistoryDays: Int = 0, // 0 = never
    val favouriteLanguageCodes: Set<String> = setOf("en", "hi", "gu", "te", "fr", "es")
)

data class OfflineVoiceInfo(
    val voiceName: String,
    val localeTag: String,
    val languageCode: String,
    val isNetworkRequired: Boolean,
    val qualityLabel: String
)

enum class ActiveSpeaker {
    NONE, PERSON_A, PERSON_B
}

enum class InterpreterPhase(val label: String) {
    IDLE("Ready to start"),
    LISTENING("Listening locally"),
    PROCESSING("Translating on-device"),
    SPEAKING("Speaking translation"),
    PAUSED("Paused")
}

data class ConversationMessage(
    val id: Long = System.nanoTime(),
    val speaker: ActiveSpeaker,
    val sourceLangCode: String,
    val targetLangCode: String,
    val originalText: String,
    val translatedText: String,
    val timestampMs: Long = System.currentTimeMillis()
)
