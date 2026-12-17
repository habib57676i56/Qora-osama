package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AyahDao {
    @Query("SELECT COUNT(*) FROM ayahs")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getCount(): Int

    @Query("SELECT * FROM ayahs WHERE pageNumber = :pageNumber ORDER BY id ASC")
    fun observeAyahsByPage(pageNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE pageNumber = :pageNumber ORDER BY id ASC")
    suspend fun getAyahsByPage(pageNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getAyah(surahNumber: Int, ayahNumber: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE normalizedText LIKE '%' || :normalizedQuery || '%' OR uthmaniText LIKE '%' || :rawQuery || '%' ORDER BY id ASC LIMIT 80")
    suspend fun searchVerses(normalizedQuery: String, rawQuery: String): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun findExactReference(surahNumber: Int, ayahNumber: Int): AyahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ayahs: List<AyahEntity>)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE (:includePrivate = 1 OR isPrivate = 0) ORDER BY createdAt DESC")
    fun observeBookmarks(includePrivate: Boolean): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllOnce(): List<BookmarkEntity>
}

@Dao
interface VerseNoteDao {
    @Query("SELECT * FROM verse_notes WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<VerseNoteEntity>>

    @Query("SELECT * FROM verse_notes WHERE LENGTH(TRIM(noteText)) > 0 ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<VerseNoteEntity>>

    @Query("SELECT * FROM verse_notes WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getNote(surahNumber: Int, ayahNumber: Int): VerseNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: VerseNoteEntity)

    @Query("DELETE FROM verse_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM verse_notes")
    suspend fun getAllOnce(): List<VerseNoteEntity>
}

@Dao
interface ReadingHistoryDao {
    @Query("SELECT * FROM reading_history ORDER BY timestamp DESC LIMIT 50")
    fun observeRecent(): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT COUNT(DISTINCT pageNumber) FROM reading_history")
    fun observeDistinctPagesReadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ReadingHistoryEntity)

    @Query("DELETE FROM reading_history")
    suspend fun clearAll()
}

@Dao
interface MemorizationDao {
    @Query("SELECT * FROM memorization_progress ORDER BY pageNumber ASC")
    fun observeAll(): Flow<List<MemorizationProgressEntity>>

    @Query("SELECT * FROM memorization_progress WHERE pageNumber = :pageNumber LIMIT 1")
    suspend fun getByPage(pageNumber: Int): MemorizationProgressEntity?

    @Query("SELECT * FROM memorization_progress WHERE status = 'REVISION_DUE' OR (status = 'MEMORIZED' AND nextRevisionAt <= :nowMillis) ORDER BY nextRevisionAt ASC")
    fun observeDueRevisions(nowMillis: Long): Flow<List<MemorizationProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MemorizationProgressEntity)

    @Query("SELECT * FROM memorization_progress")
    suspend fun getAllOnce(): List<MemorizationProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MemorizationProgressEntity>)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recitation_recordings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RecitationRecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: RecitationRecordingEntity): Long

    @Query("DELETE FROM recitation_recordings WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DailyGoalDao {
    @Query("SELECT * FROM daily_goal_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeForDate(dateKey: String): Flow<DailyGoalLogEntity?>

    @Query("SELECT * FROM daily_goal_logs ORDER BY dateKey DESC LIMIT 14")
    fun observeRecentDays(): Flow<List<DailyGoalLogEntity>>

    @Query("SELECT * FROM daily_goal_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getForDate(dateKey: String): DailyGoalLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DailyGoalLogEntity)
}
