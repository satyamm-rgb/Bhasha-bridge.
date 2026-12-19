package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "translation_history")
data class TranslationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLangCode: String,
    val targetLangCode: String,
    val detectedLangCode: String,
    val detectedLangName: String,
    val transliteration: String = "",
    val nuanceNote: String = "",
    val tone: String = "CONVERSATIONAL",
    val mode: String = "TEXT",
    val isFavorite: Boolean = false,
    val favoriteTag: String = "General",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_phrasebook")
data class PhrasebookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val sourceLangCode: String,
    val targetLangCode: String,
    val originalPhrase: String,
    val translatedPhrase: String,
    val pronunciation: String = "",
    val isUserCreated: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_word_cache")
data class DailyWordCacheEntity(
    @PrimaryKey val cacheKey: String, // "YYYY-MM-DD_<langCode>"
    val dateKey: String,
    val targetLangCode: String,
    val targetLangName: String,
    val word: String,
    val phonetic: String,
    val partOfSpeech: String,
    val meaning: String,
    val exampleSentence: String,
    val exampleTranslation: String
)

@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val languageCode: String,
    val quizzesCompleted: Int = 0,
    val totalCorrect: Int = 0,
    val totalQuestions: Int = 0,
    val bestScorePercent: Int = 0,
    val streakCount: Int = 0,
    val lastPracticedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dictionary_cache")
data class DictionaryCacheEntity(
    @PrimaryKey val cacheKey: String,
    val word: String,
    val sourceLangCode: String,
    val targetLangCode: String,
    val languageName: String,
    val targetLanguageName: String,
    val phonetic: String,
    val partOfSpeech: String,
    val translation: String,
    val definitionsJson: String,
    val synonymsJson: String,
    val examplesJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lesson_cache")
data class LessonCacheEntity(
    @PrimaryKey val cacheKey: String,
    val targetLangCode: String,
    val topic: String,
    val isPhrases: Boolean,
    val itemsJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)
