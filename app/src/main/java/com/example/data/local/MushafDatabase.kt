package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AyahEntity::class,
        BookmarkEntity::class,
        VerseNoteEntity::class,
        ReadingHistoryEntity::class,
        MemorizationProgressEntity::class,
        RecitationRecordingEntity::class,
        DailyGoalLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MushafDatabase : RoomDatabase() {
    abstract fun ayahDao(): AyahDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun verseNoteDao(): VerseNoteDao
    abstract fun readingHistoryDao(): ReadingHistoryDao
    abstract fun memorizationDao(): MemorizationDao
    abstract fun recordingDao(): RecordingDao
    abstract fun dailyGoalDao(): DailyGoalDao

    companion object {
        @Volatile
        private var INSTANCE: MushafDatabase? = null

        fun getInstance(context: Context): MushafDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MushafDatabase::class.java,
                    "madinah_mushaf.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
