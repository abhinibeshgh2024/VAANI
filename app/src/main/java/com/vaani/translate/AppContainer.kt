package com.vaani.translate

import android.content.Context
import com.vaani.translate.camera.OfflineOcrEngine
import com.vaani.translate.data.local.SettingsDataStore
import com.vaani.translate.data.local.VaaniDatabase
import com.vaani.translate.data.repository.SettingsRepository
import com.vaani.translate.data.repository.TranslationHistoryRepository
import com.vaani.translate.domain.usecase.EvaluateReadinessUseCase
import com.vaani.translate.models.manager.OfflineModelManager
import com.vaani.translate.speech.asr.VoskAsrEngine
import com.vaani.translate.speech.tts.OfflineTtsEngine
import com.vaani.translate.translation.mlkit.MlKitTranslationEngine

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: VaaniDatabase = VaaniDatabase.getInstance(appContext)
    val historyRepository = TranslationHistoryRepository(database.translationRecordDao())
    val settingsRepository = SettingsRepository(SettingsDataStore(appContext))

    val translationEngine = MlKitTranslationEngine()
    val asrEngine = VoskAsrEngine()
    val ttsEngine = OfflineTtsEngine(appContext)
    val ocrEngine = OfflineOcrEngine(appContext)
    val evaluateReadiness = EvaluateReadinessUseCase()

    val modelManager = OfflineModelManager(
        context = appContext,
        translationEngine = translationEngine,
        ttsEngine = ttsEngine,
        settingsRepository = settingsRepository
    )

    fun release() {
        asrEngine.close()
        ttsEngine.close()
        translationEngine.close()
        ocrEngine.close()
    }
}
