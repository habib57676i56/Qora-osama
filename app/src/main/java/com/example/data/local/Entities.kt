package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ayahs",
    indices = [
        Index(value = ["surahNumber", "ayahNumber"], unique = true),
        Index(value = ["pageNumber"]),
        Index(value = ["juzNumber"])
    ]
)
data class AyahEntity(
    @PrimaryKey val id: Int, // 1..6236 global verse number
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val hizbQuarter: Int,
    val sajda: Boolean,
    val uthmaniText: String,
    val normalizedText: String,
    val englishTranslation: String,
    val tafsirMuyassar: String
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageNumber: Int,
    val surahNumber: Int,
    val ayahNumber: Int = 1,
    val label: String,
    val colorHex: Long,
    val isPrivate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "verse_notes",
    indices = [Index(value = ["surahNumber", "ayahNumber"], unique = true)]
)
data class VerseNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val noteText: String = "",
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_history")
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageNumber: Int,
    val surahNumber: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Int = 0
)

@Entity(tableName = "memorization_progress")
data class MemorizationProgressEntity(
    @PrimaryKey val pageNumber: Int,
    val status: String, // MemorizationStatus.name
    val strengthScore: Int = 0, // 0..100
    val lastReviewedAt: Long = System.currentTimeMillis(),
    val nextRevisionAt: Long = System.currentTimeMillis() + 86_400_000L,
    val notes: String = ""
)

@Entity(tableName = "recitation_recordings")
data class RecitationRecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahStart: Int,
    val ayahEnd: Int,
    val pageNumber: Int,
    val filePath: String,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_goal_logs")
data class DailyGoalLogEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val pagesRead: Int = 0,
    val ayahsMemorized: Int = 0,
    val pagesRevised: Int = 0
)
