package com.vaani.translate.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vaani.translate.AppContainer
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.data.local.TranslationRecordEntity
import com.vaani.translate.domain.model.AppSettings
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.domain.model.LanguagePack
import com.vaani.translate.domain.model.OfflineVoiceInfo
import com.vaani.translate.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainAppViewModel(
    private val container: AppContainer
) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    val allPacks: StateFlow<List<LanguagePack>> = container.modelManager.allPacks
    val totalStorageUsedBytes: StateFlow<Long> = container.modelManager.totalStorageUsedBytes
    val availableStorageBytes: StateFlow<Long> = container.modelManager.availableStorageBytes
    val modelBanner: StateFlow<String?> = container.modelManager.statusBanner
    val availableOfflineVoices: StateFlow<List<OfflineVoiceInfo>> = container.ttsEngine.availableOfflineVoices
    val isSpeaking: StateFlow<Boolean> = container.ttsEngine.isSpeaking
    val ttsError: StateFlow<String?> = container.ttsEngine.lastError

    val recentHistory: StateFlow<List<TranslationRecordEntity>> =
        container.historyRepository.recentRecords(limit = 5)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historySearchQuery = MutableStateFlow("")

    val filteredHistory: StateFlow<List<TranslationRecordEntity>> = historySearchQuery
        .flatMapLatest { q -> container.historyRepository.search(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favourites: StateFlow<List<TranslationRecordEntity>> =
        container.historyRepository.favourites
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val defaultReadiness: StateFlow<LanguagePairReadiness> = combine(
        settings,
        container.modelManager.installedTranslateTags,
        container.modelManager.installedAsrCodes,
        container.ttsEngine.offlineVoiceLanguageCodes,
        container.modelManager.downloadingPackIds
    ) { prefs, trTags, asrCodes, voiceCodes, dlIds ->
        container.evaluateReadiness(
            source = LanguageCatalogue.getByCode(prefs.defaultSourceLang),
            target = LanguageCatalogue.getByCode(prefs.defaultTargetLang),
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
            settings.collect { prefs ->
                if (prefs.autoDeleteHistoryDays > 0) {
                    container.historyRepository.pruneOlderThanDays(prefs.autoDeleteHistoryDays)
                }
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(onboardingCompleted = true) }
        }
    }

    fun setDefaultSource(code: String) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(defaultSourceLang = code) }
        }
    }

    fun setDefaultTarget(code: String) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(defaultTargetLang = code) }
        }
    }

    fun toggleFavouriteLanguage(code: String) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { current ->
                val next = current.favouriteLanguageCodes.toMutableSet()
                if (!next.add(code)) next.remove(code)
                current.copy(favouriteLanguageCodes = next)
            }
        }
    }

    fun setAutoDetect(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(autoDetectSource = enabled) }
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(autoSpeakTranslation = enabled) }
        }
    }

    fun setAllowInterruptTts(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(allowInterruptTts = enabled) }
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(speechRate = rate) }
        }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(speechPitch = pitch) }
        }
    }

    fun selectVoiceForLanguage(langCode: String, voiceName: String) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { current ->
                current.copy(selectedVoiceByLang = current.selectedVoiceByLang + (langCode to voiceName))
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(dynamicColor = enabled) }
        }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(wifiOnlyDownloads = enabled) }
        }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(offlineOnlyMode = enabled) }
        }
    }

    fun setSaveHistory(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(saveHistory = enabled) }
        }
    }

    fun setAutoDeleteDays(days: Int) {
        viewModelScope.launch {
            container.settingsRepository.updateSettings { it.copy(autoDeleteHistoryDays = days) }
        }
    }

    fun toggleRecordFavourite(record: TranslationRecordEntity) {
        viewModelScope.launch {
            container.historyRepository.setFavourite(record.id, !record.isFavourite)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { container.historyRepository.deleteById(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { container.historyRepository.clearAll() }
    }

    fun replayAudio(text: String, languageCode: String) {
        val prefs = settings.value
        container.ttsEngine.speakOffline(
            text = text,
            languageCode = languageCode,
            preferredVoiceName = prefs.selectedVoiceByLang[languageCode],
            speechRate = prefs.speechRate,
            speechPitch = prefs.speechPitch,
            flushQueue = true
        )
    }

    fun stopAudio() = container.ttsEngine.stop()
    fun clearTtsError() = container.ttsEngine.clearError()

    fun refreshModels() = container.modelManager.refreshInventory()
    fun downloadTranslationModel(code: String) = container.modelManager.downloadTranslationModel(code)
    fun downloadSpeechModel(code: String) = container.modelManager.downloadSpeechModel(code)
    fun cancelSpeechDownload(code: String) = container.modelManager.cancelSpeechDownload(code)
    fun deletePack(pack: LanguagePack) = container.modelManager.deletePack(pack)
    fun verifyPack(pack: LanguagePack) = container.modelManager.verifyPack(pack)
    fun downloadRecommendedPacks() = container.modelManager.downloadRecommendedPacks()
    fun clearCache() = container.modelManager.clearTemporaryCache()
    fun clearModelBanner() = container.modelManager.clearBanner()

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainAppViewModel(container) as T
        }
    }
}
