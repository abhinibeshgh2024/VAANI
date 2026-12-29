package com.vaani.translate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TranslationRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VaaniDatabase : RoomDatabase() {
    abstract fun translationRecordDao(): TranslationRecordDao

    companion object {
        @Volatile
        private var instance: VaaniDatabase? = null

        fun getInstance(context: Context): VaaniDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaaniDatabase::class.java,
                    "vaani_translate.db"
                ).build().also { instance = it }
            }
        }
    }
}
