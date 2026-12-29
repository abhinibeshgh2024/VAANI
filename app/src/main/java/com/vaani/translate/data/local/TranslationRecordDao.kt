package com.vaani.translate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationRecordDao {

    @Query("SELECT * FROM translation_history ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<TranslationRecordEntity>>

    @Query("SELECT * FROM translation_history WHERE isFavourite = 1 ORDER BY timestampMs DESC")
    fun observeFavourites(): Flow<List<TranslationRecordEntity>>

    @Query("SELECT * FROM translation_history ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TranslationRecordEntity>>

    @Query(
        "SELECT * FROM translation_history " +
            "WHERE originalText LIKE '%' || :query || '%' " +
            "OR translatedText LIKE '%' || :query || '%' " +
            "ORDER BY timestampMs DESC"
    )
    fun search(query: String): Flow<List<TranslationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: TranslationRecordEntity): Long

    @Query("UPDATE translation_history SET isFavourite = :favourite WHERE id = :id")
    suspend fun setFavourite(id: Long, favourite: Boolean)

    @Query("DELETE FROM translation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translation_history")
    suspend fun deleteAll()

    @Query("DELETE FROM translation_history WHERE isFavourite = 0 AND timestampMs < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long)
}
