package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translation_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TranslationRecordEntity>>

    @Query("SELECT * FROM translation_history ORDER BY timestamp DESC LIMIT 250")
    suspend fun getRecentSnapshot(): List<TranslationRecordEntity>

    @Query("SELECT * FROM translation_history ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 6): Flow<List<TranslationRecordEntity>>

    @Query(
        """
        SELECT * FROM translation_history
        WHERE sourceText LIKE '%' || :query || '%'
           OR translatedText LIKE '%' || :query || '%'
           OR detectedLangName LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
        """
    )
    fun searchHistory(query: String): Flow<List<TranslationRecordEntity>>

    @Query("SELECT * FROM translation_history WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun observeFavorites(): Flow<List<TranslationRecordEntity>>

    @Query("SELECT COUNT(*) FROM translation_history")
    fun observeHistoryCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM translation_history WHERE isFavorite = 1")
    fun observeFavoritesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: TranslationRecordEntity): Long

    @Query("UPDATE translation_history SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE translation_history SET favoriteTag = :tag WHERE id = :id")
    suspend fun updateFavoriteTag(id: Long, tag: String)

    @Query("DELETE FROM translation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translation_history WHERE isFavorite = 0")
    suspend fun clearNonFavoriteHistory()

    @Query("DELETE FROM translation_history")
    suspend fun clearAllHistory()
}

@Dao
interface PhrasebookDao {
    @Query("SELECT * FROM offline_phrasebook ORDER BY isUserCreated DESC, timestamp DESC")
    fun observeAll(): Flow<List<PhrasebookEntity>>

    @Query("SELECT COUNT(*) FROM offline_phrasebook")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM offline_phrasebook")
    suspend fun countOnce(): Int

    @Query("SELECT * FROM offline_phrasebook")
    suspend fun getAllOnce(): List<PhrasebookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PhrasebookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<PhrasebookEntity>)

    @Query("DELETE FROM offline_phrasebook WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DailyWordDao {
    @Query("SELECT * FROM daily_word_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): DailyWordCacheEntity?

    @Query("SELECT * FROM daily_word_cache WHERE targetLangCode = :targetLangCode ORDER BY dateKey DESC LIMIT 1")
    suspend fun getLatestForLanguage(targetLangCode: String): DailyWordCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DailyWordCacheEntity)
}

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM learning_progress ORDER BY lastPracticedAt DESC")
    fun observeAll(): Flow<List<LearningProgressEntity>>

    @Query("SELECT * FROM learning_progress WHERE languageCode = :languageCode LIMIT 1")
    suspend fun getForLanguage(languageCode: String): LearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LearningProgressEntity)
}

@Dao
interface DictionaryCacheDao {
    @Query("SELECT * FROM dictionary_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): DictionaryCacheEntity?

    @Query("SELECT * FROM dictionary_cache WHERE LOWER(word) = LOWER(:word) ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getByWord(word: String): DictionaryCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DictionaryCacheEntity)
}

@Dao
interface LessonCacheDao {
    @Query("SELECT * FROM lesson_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): LessonCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LessonCacheEntity)
}
