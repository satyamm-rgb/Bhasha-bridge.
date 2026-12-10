package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.model.CameraTranslationResult
import com.example.data.model.DailyWord
import com.example.data.model.DictionaryEntry
import com.example.data.model.LanguageCatalog
import com.example.data.model.LearningItem
import com.example.data.model.OcrMode
import com.example.data.model.QuizQuestion
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult
import com.example.data.model.TranslationTone
import com.example.data.model.UserSettings
import com.example.data.service.GeminiAiService
import com.example.data.service.HybridOcrService
import com.example.data.service.NetworkMonitor
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class BhashaRepository(
    private val database: BhashaDatabase,
    val settingsDataStore: SettingsDataStore,
    private val geminiAiService: GeminiAiService,
    private val hybridOcrService: HybridOcrService,
    private val networkMonitor: NetworkMonitor
) {
    private val translationDao = database.translationDao()
    private val phrasebookDao = database.phrasebookDao()
    private val dailyWordDao = database.dailyWordDao()
    private val learningProgressDao = database.learningProgressDao()

    val settingsFlow: Flow<UserSettings> = settingsDataStore.settingsFlow
    val allHistory: Flow<List<TranslationRecordEntity>> = translationDao.observeAll()
    val recentHistory: Flow<List<TranslationRecordEntity>> = translationDao.observeRecent(6)
    val favorites: Flow<List<TranslationRecordEntity>> = translationDao.observeFavorites()
    val historyCount: Flow<Int> = translationDao.observeHistoryCount()
    val favoritesCount: Flow<Int> = translationDao.observeFavoritesCount()
    val phrasebookEntries: Flow<List<PhrasebookEntity>> = phrasebookDao.observeAll()
    val phrasebookCount: Flow<Int> = phrasebookDao.observeCount()
    val learningProgress: Flow<List<LearningProgressEntity>> = learningProgressDao.observeAll()

    fun isOnline(): Boolean = networkMonitor.isOnline()

    suspend fun ensurePhrasebookSeeded() {
        if (phrasebookDao.countOnce() == 0) {
            phrasebookDao.insertAll(PreSeededPhrasebook.defaultEntries)
        }
    }

    suspend fun translateAndSave(
        text: String,
        sourceLangCode: String,
        targetLangCode: String,
        tone: TranslationTone,
        mode: TranslationMode,
        preserveFormatting: Boolean = true
    ): TranslationResult {
        if (!isOnline()) {
            throw OfflineException("You appear to be offline. Connect to translate with AI, or use the Offline Phrasebook.")
        }
        val result = geminiAiService.translateText(
            text = text,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            tone = tone,
            preserveFormatting = preserveFormatting
        )
        val recordId = translationDao.insert(
            TranslationRecordEntity(
                sourceText = result.sourceText,
                translatedText = result.translatedText,
                sourceLangCode = result.sourceLangCode,
                targetLangCode = result.targetLangCode,
                detectedLangCode = result.detectedLangCode,
                detectedLangName = result.detectedLangName,
                transliteration = result.transliteration,
                nuanceNote = result.nuanceNote,
                tone = tone.name,
                mode = mode.name,
                isFavorite = false
            )
        )
        return result.copy(recordId = recordId)
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri): Bitmap =
        hybridOcrService.loadScaledBitmap(context, uri)

    suspend fun scanAndTranslateBitmap(
        bitmap: Bitmap,
        targetLangCode: String,
        ocrMode: OcrMode,
        tone: TranslationTone
    ): CameraTranslationResult {
        if (!isOnline()) {
            throw OfflineException("Internet connection is required to translate scanned text.")
        }
        val result = hybridOcrService.extractAndTranslate(
            bitmap = bitmap,
            targetLangCode = targetLangCode,
            ocrMode = ocrMode,
            tone = tone
        )
        translationDao.insert(
            TranslationRecordEntity(
                sourceText = result.extractedText,
                translatedText = result.translatedText,
                sourceLangCode = result.detectedLangCode,
                targetLangCode = result.targetLangCode,
                detectedLangCode = result.detectedLangCode,
                detectedLangName = result.detectedLangName,
                transliteration = result.transliteration,
                tone = tone.name,
                mode = TranslationMode.CAMERA.name,
                isFavorite = false
            )
        )
        return result
    }

    suspend fun lookupDictionary(
        word: String,
        sourceLangCode: String,
        targetLangCode: String
    ): DictionaryEntry {
        if (!isOnline()) {
            throw OfflineException("Connect to the internet to look up live AI dictionary entries.")
        }
        return geminiAiService.lookupDictionary(word, sourceLangCode, targetLangCode)
    }

    suspend fun getOrFetchDailyWord(targetLangCode: String): DailyWord {
        val effectiveCode = if (targetLangCode == LanguageCatalog.AUTO_CODE) "hi" else targetLangCode
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cacheKey = "${dateKey}_$effectiveCode"

        dailyWordDao.getByKey(cacheKey)?.let { cached ->
            return DailyWord(
                dateKey = cached.dateKey,
                targetLangCode = cached.targetLangCode,
                targetLangName = cached.targetLangName,
                word = cached.word,
                phonetic = cached.phonetic,
                partOfSpeech = cached.partOfSpeech,
                meaning = cached.meaning,
                exampleSentence = cached.exampleSentence,
                exampleTranslation = cached.exampleTranslation
            )
        }

        if (!isOnline()) {
            throw OfflineException("Connect to load today's Daily Word.")
        }

        val fresh = geminiAiService.fetchDailyWord(effectiveCode, dateKey)
        dailyWordDao.insert(
            DailyWordCacheEntity(
                cacheKey = cacheKey,
                dateKey = fresh.dateKey,
                targetLangCode = fresh.targetLangCode,
                targetLangName = fresh.targetLangName,
                word = fresh.word,
                phonetic = fresh.phonetic,
                partOfSpeech = fresh.partOfSpeech,
                meaning = fresh.meaning,
                exampleSentence = fresh.exampleSentence,
                exampleTranslation = fresh.exampleTranslation
            )
        )
        return fresh
    }

    suspend fun generateLessonItems(
        targetLangCode: String,
        topic: String,
        isPhrases: Boolean
    ): List<LearningItem> {
        if (!isOnline()) {
            throw OfflineException("Connect to generate fresh AI lessons, or study saved phrases offline.")
        }
        return geminiAiService.generateLessonItems(targetLangCode, topic, isPhrases)
    }

    suspend fun generateQuiz(
        targetLangCode: String,
        topic: String
    ): List<QuizQuestion> {
        if (!isOnline()) {
            throw OfflineException("Connect to generate a new AI practice quiz.")
        }
        return geminiAiService.generateQuiz(targetLangCode, topic)
    }

    suspend fun recordQuizCompletion(
        languageCode: String,
        correctCount: Int,
        totalCount: Int
    ) {
        val percent = if (totalCount > 0) ((correctCount * 100f) / totalCount).roundToInt() else 0
        val existing = learningProgressDao.getForLanguage(languageCode)
        val updated = if (existing == null) {
            LearningProgressEntity(
                languageCode = languageCode,
                quizzesCompleted = 1,
                totalCorrect = correctCount,
                totalQuestions = totalCount,
                bestScorePercent = percent,
                streakCount = 1,
                lastPracticedAt = System.currentTimeMillis()
            )
        } else {
            existing.copy(
                quizzesCompleted = existing.quizzesCompleted + 1,
                totalCorrect = existing.totalCorrect + correctCount,
                totalQuestions = existing.totalQuestions + totalCount,
                bestScorePercent = max(existing.bestScorePercent, percent),
                streakCount = existing.streakCount + 1,
                lastPracticedAt = System.currentTimeMillis()
            )
        }
        learningProgressDao.upsert(updated)
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        translationDao.updateFavorite(id, isFavorite)
    }

    suspend fun updateFavoriteTag(id: Long, tag: String) {
        translationDao.updateFavoriteTag(id, tag)
    }

    suspend fun deleteHistoryItem(id: Long) {
        translationDao.deleteById(id)
    }

    suspend fun clearAllHistory() {
        translationDao.clearAllHistory()
    }

    suspend fun saveToPhrasebook(
        category: String,
        sourceLangCode: String,
        targetLangCode: String,
        originalPhrase: String,
        translatedPhrase: String,
        pronunciation: String = ""
    ) {
        phrasebookDao.insert(
            PhrasebookEntity(
                category = category.ifBlank { "Essentials" },
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                originalPhrase = originalPhrase.trim(),
                translatedPhrase = translatedPhrase.trim(),
                pronunciation = pronunciation.trim(),
                isUserCreated = true
            )
        )
    }

    suspend fun deletePhrasebookEntry(id: Long) {
        phrasebookDao.deleteById(id)
    }
}

class OfflineException(message: String) : Exception(message)
