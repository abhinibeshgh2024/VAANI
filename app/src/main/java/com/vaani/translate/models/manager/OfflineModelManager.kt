package com.vaani.translate.models.manager

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.data.repository.SettingsRepository
import com.vaani.translate.domain.model.AppSettings
import com.vaani.translate.domain.model.LanguagePack
import com.vaani.translate.domain.model.ModelPackStatus
import com.vaani.translate.domain.model.ModelPackType
import com.vaani.translate.speech.tts.OfflineTtsEngine
import com.vaani.translate.translation.mlkit.MlKitTranslationEngine
import com.vaani.translate.util.NetworkAndStorageUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

/**
 * Centralized manager for all on-device model categories:
 * 1. ML Kit Translation models (RemoteModelManager)
 * 2. Vosk Offline Speech Recognition models (WorkManager + local verification)
 * 3. Android Offline TTS Voices (non-network inventory)
 * 4. Bundled ML Kit OCR Scripts
 */
class OfflineModelManager(
    private val context: Context,
    private val translationEngine: MlKitTranslationEngine,
    private val ttsEngine: OfflineTtsEngine,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    private val _installedTranslateTags = MutableStateFlow<Set<String>>(emptySet())
    val installedTranslateTags: StateFlow<Set<String>> = _installedTranslateTags.asStateFlow()

    private val _installedAsrCodes = MutableStateFlow<Set<String>>(emptySet())
    val installedAsrCodes: StateFlow<Set<String>> = _installedAsrCodes.asStateFlow()

    private val _activeTranslateDownloads = MutableStateFlow<Set<String>>(emptySet())
    private val _asrProgressMap = MutableStateFlow<Map<String, Float>>(emptyMap())
    private val _asrPhaseMap = MutableStateFlow<Map<String, ModelPackStatus>>(emptyMap())
    private val _errorMap = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _allPacks = MutableStateFlow<List<LanguagePack>>(emptyList())
    val allPacks: StateFlow<List<LanguagePack>> = _allPacks.asStateFlow()

    private val _downloadingPackIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingPackIds: StateFlow<Set<String>> = _downloadingPackIds.asStateFlow()

    private val _totalStorageUsedBytes = MutableStateFlow(0L)
    val totalStorageUsedBytes: StateFlow<Long> = _totalStorageUsedBytes.asStateFlow()

    private val _availableStorageBytes = MutableStateFlow(0L)
    val availableStorageBytes: StateFlow<Long> = _availableStorageBytes.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        observePackState()
        refreshInventory()
    }

    private fun observePackState() {
        scope.launch {
            combine(
                _installedTranslateTags,
                _installedAsrCodes,
                ttsEngine.offlineVoiceLanguageCodes,
                _activeTranslateDownloads,
                _asrPhaseMap
            ) { trTags, asrCodes, voiceCodes, trDownloading, asrPhases ->
                Quint(trTags, asrCodes, voiceCodes, trDownloading, asrPhases)
            }.combine(
                combine(_asrProgressMap, _errorMap, settingsRepository.verifiedTimestamps) { p, e, v ->
                    Triple(p, e, v)
                }
            ) { state, extras ->
                val (trTags, asrCodes, voiceCodes, trDownloading, asrPhases) = state
                val (asrProgress, errors, verified) = extras
                buildPacks(trTags, asrCodes, voiceCodes, trDownloading, asrPhases, asrProgress, errors, verified)
            }.collect { packs ->
                _allPacks.value = packs
                _downloadingPackIds.value = packs
                    .filter { it.status == ModelPackStatus.DOWNLOADING || it.status == ModelPackStatus.EXTRACTING }
                    .map { it.id }
                    .toSet()
            }
        }
    }

    fun refreshInventory() {
        scope.launch {
            _installedTranslateTags.value = translationEngine.getDownloadedModelTags()
            _installedAsrCodes.value = scanInstalledAsrCodes()
            ttsEngine.refreshVoiceInventory()
            updateStorageMetrics()
        }
    }

    private fun scanInstalledAsrCodes(): Set<String> {
        val root = File(context.filesDir, ModelDownloadWorker.VOSK_MODELS_DIR)
        if (!root.exists()) return emptySet()
        return LanguageCatalogue.allLanguages.mapNotNull { lang ->
            val spec = lang.voskModel ?: return@mapNotNull null
            val dir = File(root, spec.modelId)
            if (ModelDownloadWorker.isValidVoskModelDir(dir)) lang.code else null
        }.toSet()
    }

    fun getAsrModelDir(languageCode: String): File? {
        val spec = LanguageCatalogue.findByCode(languageCode)?.voskModel ?: return null
        val dir = File(context.filesDir, "${ModelDownloadWorker.VOSK_MODELS_DIR}/${spec.modelId}")
        return if (ModelDownloadWorker.isValidVoskModelDir(dir)) dir else null
    }

    private fun updateStorageMetrics() {
        val voskBytes = NetworkAndStorageUtils.directorySizeBytes(
            File(context.filesDir, ModelDownloadWorker.VOSK_MODELS_DIR)
        )
        // ML Kit stores downloaded translation models in internal no_backup storage (~30 MB avg)
        val mlkitEstimate = _installedTranslateTags.value.size * 30L * 1024L * 1024L
        _totalStorageUsedBytes.value = voskBytes + mlkitEstimate
        _availableStorageBytes.value = NetworkAndStorageUtils.availableInternalBytes(context)
    }

    fun downloadTranslationModel(languageCode: String) {
        val lang = LanguageCatalogue.findByCode(languageCode) ?: return
        val tag = lang.mlKitTranslateTag ?: return
        val packId = packId(ModelPackType.TRANSLATION, languageCode)
        if (packId in _activeTranslateDownloads.value) return

        scope.launch {
            val settings = settingsRepository.settings.first()
            if (!canDownload(settings)) return@launch

            _errorMap.value = _errorMap.value - packId
            _activeTranslateDownloads.value = _activeTranslateDownloads.value + packId
            val result = translationEngine.downloadModel(
                languageTag = tag,
                requireWifi = settings.wifiOnlyDownloads,
                offlineOnlyMode = settings.offlineOnlyMode
            )
            _activeTranslateDownloads.value = _activeTranslateDownloads.value - packId
            result.onSuccess {
                settingsRepository.markModelVerified(packId)
                _installedTranslateTags.value = translationEngine.getDownloadedModelTags()
                updateStorageMetrics()
                _statusBanner.value = "${lang.name} translation model ready for offline use."
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Download failed."
                _errorMap.value = _errorMap.value + (packId to msg)
                _statusBanner.value = "${lang.name} translation download failed: $msg"
            }
        }
    }

    fun downloadSpeechModel(languageCode: String) {
        val lang = LanguageCatalogue.findByCode(languageCode) ?: return
        val spec = lang.voskModel ?: run {
            _statusBanner.value = "No verified offline speech model is available for ${lang.name}."
            return
        }
        val packId = packId(ModelPackType.SPEECH_RECOGNITION, languageCode)

        scope.launch {
            val settings = settingsRepository.settings.first()
            if (!canDownload(settings)) return@launch
            val requiredBytes = spec.approxSizeMb.toLong() * 1024L * 1024L * 3L
            val free = NetworkAndStorageUtils.availableInternalBytes(context)
            if (free in 1 until requiredBytes) {
                val msg = "Low storage: need ${NetworkAndStorageUtils.formatBytes(requiredBytes)} free."
                _errorMap.value = _errorMap.value + (packId to msg)
                _statusBanner.value = msg
                return@launch
            }

            _errorMap.value = _errorMap.value - packId
            _asrPhaseMap.value = _asrPhaseMap.value + (languageCode to ModelPackStatus.DOWNLOADING)
            _asrProgressMap.value = _asrProgressMap.value + (languageCode to 0.02f)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (settings.wifiOnlyDownloads) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .build()

            val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
                .setConstraints(constraints)
                .setInputData(
                    workDataOf(
                        ModelDownloadWorker.KEY_LANG_CODE to languageCode,
                        ModelDownloadWorker.KEY_WIFI_ONLY to settings.wifiOnlyDownloads
                    )
                )
                .build()

            val uniqueName = "vosk_dl_$languageCode"
            workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.KEEP, request)
            observeWorker(languageCode, packId, uniqueName)
        }
    }

    private fun observeWorker(languageCode: String, packId: String, uniqueName: String) {
        scope.launch(Dispatchers.Main) {
            workManager.getWorkInfosForUniqueWorkFlow(uniqueName).collect { infos ->
                val info = infos.firstOrNull() ?: return@collect
                when (info.state) {
                    WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING -> {
                        val pct = info.progress.getInt(ModelDownloadWorker.KEY_PROGRESS, 0) / 100f
                        val phase = info.progress.getString(ModelDownloadWorker.KEY_PHASE)
                        _asrProgressMap.value = _asrProgressMap.value + (languageCode to pct)
                        _asrPhaseMap.value = _asrPhaseMap.value + (
                            languageCode to if (phase == "EXTRACTING") {
                                ModelPackStatus.EXTRACTING
                            } else {
                                ModelPackStatus.DOWNLOADING
                            }
                            )
                    }

                    WorkInfo.State.SUCCEEDED -> {
                        _asrPhaseMap.value = _asrPhaseMap.value - languageCode
                        _asrProgressMap.value = _asrProgressMap.value - languageCode
                        _errorMap.value = _errorMap.value - packId
                        scope.launch {
                            settingsRepository.markModelVerified(packId)
                            _installedAsrCodes.value = scanInstalledAsrCodes()
                            updateStorageMetrics()
                            val langName = LanguageCatalogue.getByCode(languageCode).name
                            _statusBanner.value = "$langName offline speech pack verified and ready."
                        }
                    }

                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                        val err = info.outputData.getString(ModelDownloadWorker.KEY_ERROR)
                            ?: if (info.state == WorkInfo.State.CANCELLED) "Download cancelled." else "Download failed."
                        _asrPhaseMap.value = _asrPhaseMap.value - languageCode
                        _asrProgressMap.value = _asrProgressMap.value - languageCode
                        if (info.state == WorkInfo.State.FAILED) {
                            _errorMap.value = _errorMap.value + (packId to err)
                        }
                        _statusBanner.value = err
                    }

                    else -> Unit
                }
            }
        }
    }

    fun cancelSpeechDownload(languageCode: String) {
        workManager.cancelUniqueWork("vosk_dl_$languageCode")
        _asrPhaseMap.value = _asrPhaseMap.value - languageCode
        _asrProgressMap.value = _asrProgressMap.value - languageCode
    }

    fun deletePack(pack: LanguagePack) {
        scope.launch {
            when (pack.type) {
                ModelPackType.TRANSLATION -> {
                    val tag = LanguageCatalogue.findByCode(pack.languageCode)?.mlKitTranslateTag ?: return@launch
                    translationEngine.deleteModel(tag)
                    settingsRepository.clearModelVerification(pack.id)
                    _installedTranslateTags.value = translationEngine.getDownloadedModelTags()
                    updateStorageMetrics()
                    _statusBanner.value = "Deleted ${pack.languageName} translation model."
                }

                ModelPackType.SPEECH_RECOGNITION -> {
                    val spec = LanguageCatalogue.findByCode(pack.languageCode)?.voskModel ?: return@launch
                    val dir = File(context.filesDir, "${ModelDownloadWorker.VOSK_MODELS_DIR}/${spec.modelId}")
                    runCatching { dir.deleteRecursively() }
                    settingsRepository.clearModelVerification(pack.id)
                    _installedAsrCodes.value = scanInstalledAsrCodes()
                    updateStorageMetrics()
                    _statusBanner.value = "Deleted ${pack.languageName} offline speech pack."
                }

                else -> Unit
            }
        }
    }

    fun verifyPack(pack: LanguagePack) {
        scope.launch {
            when (pack.type) {
                ModelPackType.TRANSLATION -> {
                    val tag = LanguageCatalogue.findByCode(pack.languageCode)?.mlKitTranslateTag ?: return@launch
                    val ok = translationEngine.isModelDownloaded(tag)
                    if (ok) {
                        settingsRepository.markModelVerified(pack.id)
                        _statusBanner.value = "Verified ${pack.languageName} translation model."
                    } else {
                        settingsRepository.clearModelVerification(pack.id)
                        _statusBanner.value = "${pack.languageName} translation model is not present."
                    }
                    _installedTranslateTags.value = translationEngine.getDownloadedModelTags()
                }

                ModelPackType.SPEECH_RECOGNITION -> {
                    val ok = getAsrModelDir(pack.languageCode) != null
                    if (ok) {
                        settingsRepository.markModelVerified(pack.id)
                        _statusBanner.value = "Verified ${pack.languageName} speech model integrity."
                    } else {
                        settingsRepository.clearModelVerification(pack.id)
                        _statusBanner.value = "${pack.languageName} speech model failed integrity check."
                    }
                    _installedAsrCodes.value = scanInstalledAsrCodes()
                }

                ModelPackType.SPEECH_SYNTHESIS -> {
                    ttsEngine.refreshVoiceInventory()
                    val ok = ttsEngine.hasOfflineVoice(pack.languageCode)
                    _statusBanner.value = if (ok) {
                        "Verified offline TTS voice for ${pack.languageName}."
                    } else {
                        "No offline TTS voice found for ${pack.languageName}."
                    }
                }

                ModelPackType.OCR -> {
                    _statusBanner.value = "OCR script is bundled directly inside Vaani Translate."
                }
            }
        }
    }

    fun downloadRecommendedPacks() {
        scope.launch {
            val settings = settingsRepository.settings.first()
            if (!canDownload(settings)) return@launch
            val recommended = listOf("hi", "gu", "te", "en")
            recommended.forEach { code ->
                val lang = LanguageCatalogue.findByCode(code) ?: return@forEach
                if (code != "en" && lang.supportsTranslation && lang.mlKitTranslateTag !in _installedTranslateTags.value) {
                    downloadTranslationModel(code)
                }
                if (lang.supportsOfflineAsr && code !in _installedAsrCodes.value) {
                    downloadSpeechModel(code)
                }
            }
            _statusBanner.value = "Queued recommended offline language packs."
        }
    }

    fun clearTemporaryCache() {
        scope.launch {
            runCatching {
                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
            updateStorageMetrics()
            _statusBanner.value = "Temporary download cache cleared."
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun canDownload(settings: AppSettings): Boolean {
        if (settings.offlineOnlyMode) {
            _statusBanner.value = "Offline-only mode blocks all downloads. Disable it in Settings first."
            return false
        }
        if (!NetworkAndStorageUtils.isOnline(context)) {
            _statusBanner.value = "No internet connection. Connect to download language packs."
            return false
        }
        if (settings.wifiOnlyDownloads && !NetworkAndStorageUtils.isWifiConnected(context)) {
            _statusBanner.value = "Wi-Fi-only downloads enabled. Connect to Wi-Fi or turn it off in Settings."
            return false
        }
        return true
    }

    private fun buildPacks(
        trTags: Set<String>,
        asrCodes: Set<String>,
        voiceCodes: Set<String>,
        trDownloading: Set<String>,
        asrPhases: Map<String, ModelPackStatus>,
        asrProgress: Map<String, Float>,
        errors: Map<String, String>,
        verified: Map<String, Long>
    ): List<LanguagePack> {
        val list = mutableListOf<LanguagePack>()
        val voskRoot = File(context.filesDir, ModelDownloadWorker.VOSK_MODELS_DIR)

        LanguageCatalogue.allLanguages.forEach { lang ->
            // 1. Translation Pack
            val trId = packId(ModelPackType.TRANSLATION, lang.code)
            val trStatus = when {
                lang.code == "en" -> ModelPackStatus.BUNDLED
                !lang.supportsTranslation -> ModelPackStatus.UNAVAILABLE
                trId in trDownloading -> ModelPackStatus.DOWNLOADING
                lang.mlKitTranslateTag in trTags -> ModelPackStatus.INSTALLED
                errors.containsKey(trId) -> ModelPackStatus.FAILED
                else -> ModelPackStatus.AVAILABLE
            }
            list += LanguagePack(
                id = trId,
                languageCode = lang.code,
                languageName = lang.name,
                nativeName = lang.nativeName,
                type = ModelPackType.TRANSLATION,
                status = trStatus,
                approxSizeBytes = if (lang.supportsTranslation && lang.code != "en") 30L * 1024L * 1024L else null,
                actualSizeBytes = if (trStatus == ModelPackStatus.INSTALLED) 30L * 1024L * 1024L else 0L,
                lastVerifiedEpochMs = verified[trId],
                detailText = when {
                    lang.code == "en" -> "Base pivot language (no download needed)"
                    lang.supportsTranslation -> "ML Kit on-device model (pairs via English)"
                    else -> "Not supported by ML Kit Translation"
                },
                errorMessage = errors[trId],
                isRecommended = lang.isRecommended
            )

            // 2. Speech Recognition Pack (Vosk)
            val asrId = packId(ModelPackType.SPEECH_RECOGNITION, lang.code)
            val spec = lang.voskModel
            val actualAsrBytes = if (spec != null && lang.code in asrCodes) {
                NetworkAndStorageUtils.directorySizeBytes(File(voskRoot, spec.modelId))
            } else 0L
            val asrStatus = when {
                spec == null -> ModelPackStatus.UNAVAILABLE
                asrPhases.containsKey(lang.code) -> asrPhases.getValue(lang.code)
                lang.code in asrCodes -> ModelPackStatus.INSTALLED
                errors.containsKey(asrId) -> ModelPackStatus.FAILED
                else -> ModelPackStatus.AVAILABLE
            }
            list += LanguagePack(
                id = asrId,
                languageCode = lang.code,
                languageName = lang.name,
                nativeName = lang.nativeName,
                type = ModelPackType.SPEECH_RECOGNITION,
                status = asrStatus,
                approxSizeBytes = spec?.approxSizeMb?.toLong()?.times(1024L * 1024L),
                actualSizeBytes = actualAsrBytes,
                progress = asrProgress[lang.code] ?: 0f,
                lastVerifiedEpochMs = verified[asrId],
                detailText = spec?.let { "${it.modelId} • ${it.notes}" }
                    ?: "No verified official small Vosk model available",
                errorMessage = errors[asrId],
                isRecommended = lang.isRecommended && spec != null
            )

            // 3. Speech Synthesis (Offline TTS Voice)
            val ttsId = packId(ModelPackType.SPEECH_SYNTHESIS, lang.code)
            val hasVoice = lang.code in voiceCodes
            list += LanguagePack(
                id = ttsId,
                languageCode = lang.code,
                languageName = lang.name,
                nativeName = lang.nativeName,
                type = ModelPackType.SPEECH_SYNTHESIS,
                status = if (hasVoice) ModelPackStatus.INSTALLED else ModelPackStatus.UNAVAILABLE,
                approxSizeBytes = null,
                detailText = if (hasVoice) {
                    "Offline voice detected in Android Text-to-Speech"
                } else {
                    "Install offline voice in Android System TTS settings"
                },
                isRecommended = lang.isRecommended
            )

            // 4. OCR Script Support (bundled)
            val ocrId = packId(ModelPackType.OCR, lang.code)
            list += LanguagePack(
                id = ocrId,
                languageCode = lang.code,
                languageName = lang.name,
                nativeName = lang.nativeName,
                type = ModelPackType.OCR,
                status = if (lang.supportsOcr) ModelPackStatus.BUNDLED else ModelPackStatus.UNAVAILABLE,
                approxSizeBytes = null,
                detailText = if (lang.supportsOcr) {
                    "${lang.ocrScript.label} bundled offline in app"
                } else {
                    "Script not bundled in on-device ML Kit OCR"
                },
                isRecommended = false
            )
        }
        return list
    }

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    companion object {
        fun packId(type: ModelPackType, code: String): String = "${type.name}:$code"
    }
}
