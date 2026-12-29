package com.vaani.translate.data.repository

import com.vaani.translate.data.local.TranslationRecordDao
import com.vaani.translate.data.local.TranslationRecordEntity
import com.vaani.translate.domain.model.TranslationMode
import kotlinx.coroutines.flow.Flow

class TranslationHistoryRepository(
    private val dao: TranslationRecordDao
) {
    val allRecords: Flow<List<TranslationRecordEntity>> = dao.observeAll()
    val favourites: Flow<List<TranslationRecordEntity>> = dao.observeFavourites()

    fun recentRecords(limit: Int = 5): Flow<List<TranslationRecordEntity>> = dao.observeRecent(limit)

    fun search(query: String): Flow<List<TranslationRecordEntity>> {
        return if (query.isBlank()) dao.observeAll() else dao.search(query.trim())
    }

    suspend fun saveTranslation(
        originalText: String,
        translatedText: String,
        sourceLangCode: String,
        targetLangCode: String,
        mode: TranslationMode
    ): Long {
        if (originalText.isBlank() || translatedText.isBlank()) return -1L
        return dao.insert(
            TranslationRecordEntity(
                originalText = originalText.trim(),
                translatedText = translatedText.trim(),
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                timestampMs = System.currentTimeMillis(),
                mode = mode.name,
                isFavourite = false
            )
        )
    }

    suspend fun setFavourite(id: Long, favourite: Boolean) {
        dao.setFavourite(id, favourite)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }

    suspend fun pruneOlderThanDays(days: Int) {
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - (days * 86_400_000L)
        dao.deleteOlderThan(cutoff)
    }
}
