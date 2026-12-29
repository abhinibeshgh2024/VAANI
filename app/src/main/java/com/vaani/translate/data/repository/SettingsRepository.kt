package com.vaani.translate.data.repository

import com.vaani.translate.data.local.SettingsDataStore
import com.vaani.translate.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settings: Flow<AppSettings> = dataStore.settingsFlow
    val verifiedTimestamps: Flow<Map<String, Long>> = dataStore.verifiedTimestampsFlow

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataStore.update(transform)
    }

    suspend fun markModelVerified(packId: String, timestampMs: Long = System.currentTimeMillis()) {
        dataStore.recordVerification(packId, timestampMs)
    }

    suspend fun clearModelVerification(packId: String) {
        dataStore.clearVerification(packId)
    }
}
