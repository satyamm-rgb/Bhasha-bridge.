package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.data.model.CameraTranslationResult
import com.example.data.model.DailyWord
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionaryExample
import com.example.data.model.LanguageCatalog
import com.example.data.model.LanguageItem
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
import com.example.data.service.OfflineTranslationService
import com.example.data.service.OnDeviceTranslateOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "BhashaRepository"

class BhashaRepository(
    private val database: BhashaDatabase,
    val settingsDataStore: SettingsDataStore,
    private val geminiAiService: GeminiAiService,
    private val hybridOcrService: HybridOcrService,
    private val offlineTranslationService: OfflineTranslationService,
    private val networkMonitor: NetworkMonitor
) {
    private val translationDao = database.translationDao()
    private val phrasebookDao = database.phrasebookDao()
    private val dailyWordDao = database.dailyWordDao()
    private val learningProgressDao = database.learningProgressDao()
    private val dictionaryCacheDao = database.dictionaryCacheDao()
    private val lessonCacheDao = database.lessonCacheDao()

    val settingsFlow: Flow<UserSettings> = settingsDataStore.settingsFlow
    val allHistory: Flow<List<TranslationRecordEntity>> = translationDao.observeAll()
    val recentHistory: Flow<List<TranslationRecordEntity>> = translationDao.observeRecent(6)
    val favorites: Flow<List<TranslationRecordEntity>> = translationDao.observeFavorites()
    val historyCount: Flow<Int> = translationDao.observeHistoryCount()
    val favoritesCount: Flow<Int> = translationDao.observeFavoritesCount()
    val phrasebookEntries: Flow<List<PhrasebookEntity>> = phrasebookDao.observeAll()
    val phrasebookCount: Flow<Int> = phrasebookDao.observeCount()
    val learningProgress: Flow<List<LearningProgressEntity>> = learningProgressDao.observeAll()

    val downloadedOfflinePacks: StateFlow<Set<String>> = offlineTranslationService.downloadedPacks
    val downloadingOfflinePacks: StateFlow<Set<String>> = offlineTranslationService.downloadingPacks
    val supportedOfflineLanguages: List<LanguageItem> = offlineTranslationService.supportedOfflineLanguages

    fun isOnline(): Boolean = networkMonitor.isOnline()

    suspend fun refreshOfflinePacks(): Set<String> = offlineTranslationService.refreshDownloadedPacks()

    suspend fun downloadOfflinePack(langCode: String): Result<Unit> =
        offlineTranslationService.downloadLanguagePack(langCode)

    suspend fun deleteOfflinePack(langCode: String): Result<Unit> =
        offlineTranslationService.deleteLanguagePack(langCode)

    fun isMlKitOfflineSupported(langCode: String): Boolean =
        offlineTranslationService.isLanguageSupported(langCode)

    private fun isNetworkFailure(throwable: Throwable): Boolean {
        if (throwable is TimeoutCancellationException) return true
        var current: Throwable? = throwable
        while (current != null) {
            if (current is UnknownHostException ||
                current is ConnectException ||
                current is NoRouteToHostException
            ) {
                return true
            }
            if (current is IOException && !isOnline()) {
                return true
            }
            val msg = current.message.orEmpty().lowercase(Locale.US)
            if ("unable to resolve host" in msg ||
                "failed to connect" in msg ||
                "network is unreachable" in msg ||
                "offline" in msg
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    suspend fun ensurePhrasebookSeeded() {
        if (phrasebookDao.countOnce() == 0) {
            phrasebookDao.insertAll(PreSeededPhrasebook.defaultEntries)
        }
    }

    private suspend fun translateOfflineCascade(
        text: String,
        sourceLangCode: String,
        targetLangCode: String,
        tone: TranslationTone
    ): TranslationResult {
        ensurePhrasebookSeeded()
        val historySnapshot = translationDao.getRecentSnapshot()
        val phrasebookSnapshot = phrasebookDao.getAllOnce()

        // 1. Instant match against saved Translation History, Offline Phrasebook, and Core Lexicon
        OfflineLexicon.matchFromCachesAndLexicon(
            text = text,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            tone = tone,
            historyRecords = historySnapshot,
            phrasebookEntries = phrasebookSnapshot
        )?.let { return it }

        // 2. Full sentence/paragraph translation using ML Kit On-Device Translation
        return when (
            val outcome = offlineTranslationService.translateOnDevice(
                text = text,
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode
            )
        ) {
            is OnDeviceTranslateOutcome.Translated -> TranslationResult(
                sourceText = text,
                translatedText = outcome.translatedText,
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                detectedLangCode = outcome.detectedLangCode,
                detectedLangName = outcome.detectedLangName,
                transliteration = "",
                nuanceNote = "Translated completely on-device without internet.",
                tone = tone,
                isOffline = true,
                engineLabel = "ML Kit On-Device"
            )

            is OnDeviceTranslateOutcome.ModelNotDownloaded -> {
                val names = outcome.missingLangCodes.joinToString(" & ") {
                    LanguageCatalog.findByCode(it).name
                }
                throw OfflinePackMissingException(
                    missingLangCodes = outcome.missingLangCodes,
                    message = "Offline pack needed for $names. Download it in Offline Packs when connected to translate any sentence offline."
                )
            }

            is OnDeviceTranslateOutcome.UnsupportedPair -> {
                val tgtName = LanguageCatalog.findByCode(targetLangCode).name
                throw OfflineException(
                    "On-device model isn't available for $tgtName yet. Connect to the internet for Gemini AI or use saved phrases."
                )
            }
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
        val prefs = settingsDataStore.settingsFlow.first()
        val preferOffline = prefs.offlineModeOnly || !isOnline()

        val result = if (preferOffline) {
            translateOfflineCascade(
                text = text,
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                tone = tone
            )
        } else {
            try {
                geminiAiService.translateText(
                    text = text,
                    sourceLangCode = sourceLangCode,
                    targetLangCode = targetLangCode,
                    tone = tone,
                    preserveFormatting = preserveFormatting
                )
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    Log.w(TAG, "Online translation timed out; attempting offline fallback", e)
                    runCatching {
                        translateOfflineCascade(text, sourceLangCode, targetLangCode, tone)
                    }.getOrElse { throw e }
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (isNetworkFailure(e)) {
                    Log.w(TAG, "Network unavailable; switching to offline translation", e)
                    translateOfflineCascade(text, sourceLangCode, targetLangCode, tone)
                } else {
                    throw e
                }
            }
        }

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

    private suspend fun scanAndTranslateOffline(
        bitmap: Bitmap,
        targetLangCode: String,
        tone: TranslationTone
    ): CameraTranslationResult {
        val extracted = hybridOcrService.extractTextOffline(bitmap)
        if (extracted.isBlank()) {
            throw OfflineException(
                "No Latin or Devanagari text could be read offline from this image. Try closer framing or connect for Gemini Vision."
            )
        }
        val translated = translateOfflineCascade(
            text = extracted,
            sourceLangCode = LanguageCatalog.AUTO_CODE,
            targetLangCode = targetLangCode,
            tone = tone
        )
        return CameraTranslationResult(
            extractedText = extracted,
            translatedText = translated.translatedText,
            detectedLangCode = translated.detectedLangCode,
            detectedLangName = translated.detectedLangName,
            targetLangCode = targetLangCode,
            transliteration = translated.transliteration,
            engineUsed = "ML Kit Offline (${translated.engineLabel})"
        )
    }

    suspend fun scanAndTranslateBitmap(
        bitmap: Bitmap,
        targetLangCode: String,
        ocrMode: OcrMode,
        tone: TranslationTone
    ): CameraTranslationResult {
        val prefs = settingsDataStore.settingsFlow.first()
        val preferOffline = prefs.offlineModeOnly || !isOnline()

        val result = if (preferOffline) {
            scanAndTranslateOffline(bitmap, targetLangCode, tone)
        } else {
            try {
                hybridOcrService.extractAndTranslate(
                    bitmap = bitmap,
                    targetLangCode = targetLangCode,
                    ocrMode = ocrMode,
                    tone = tone
                )
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    runCatching { scanAndTranslateOffline(bitmap, targetLangCode, tone) }
                        .getOrElse { throw e }
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (isNetworkFailure(e)) {
                    scanAndTranslateOffline(bitmap, targetLangCode, tone)
                } else {
                    throw e
                }
            }
        }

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
        val cleanWord = word.trim()
        val cacheKey = "${cleanWord.lowercase(Locale.US)}_${sourceLangCode}_$targetLangCode"
        val prefs = settingsDataStore.settingsFlow.first()
        val preferOffline = prefs.offlineModeOnly || !isOnline()

        if (!preferOffline) {
            try {
                val online = geminiAiService.lookupDictionary(cleanWord, sourceLangCode, targetLangCode)
                saveDictionaryCache(cacheKey, cleanWord, sourceLangCode, targetLangCode, online)
                return online
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
            } catch (e: Exception) {
                if (!isNetworkFailure(e)) throw e
            }
        }

        // Offline cache / Lexicon / ML Kit fallback
        val cached = dictionaryCacheDao.getByKey(cacheKey) ?: dictionaryCacheDao.getByWord(cleanWord)
        if (cached != null) {
            return cached.toDomain()
        }

        ensurePhrasebookSeeded()
        val onDeviceTranslated = (offlineTranslationService.translateOnDevice(
            text = cleanWord,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode
        ) as? OnDeviceTranslateOutcome.Translated)?.translatedText

        OfflineLexicon.buildOfflineDictionaryEntry(
            word = cleanWord,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            phrasebookEntries = phrasebookDao.getAllOnce(),
            historyRecords = translationDao.getRecentSnapshot(),
            onDeviceTranslation = onDeviceTranslated
        )?.let { return it }

        throw OfflineException(
            "No offline dictionary cache found for “$cleanWord”. Download the offline language pack or connect for AI Dictionary."
        )
    }

    suspend fun getOrFetchDailyWord(targetLangCode: String): DailyWord {
        val effectiveCode = if (targetLangCode == LanguageCatalog.AUTO_CODE) "hi" else targetLangCode
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cacheKey = "${dateKey}_$effectiveCode"

        dailyWordDao.getByKey(cacheKey)?.let { cached ->
            return cached.toDomain()
        }

        val prefs = settingsDataStore.settingsFlow.first()
        val preferOffline = prefs.offlineModeOnly || !isOnline()

        if (!preferOffline) {
            try {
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
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
            } catch (e: Exception) {
                if (!isNetworkFailure(e)) {
                    Log.w(TAG, "Online daily word fetch failed; falling back to offline", e)
                }
            }
        }

        dailyWordDao.getLatestForLanguage(effectiveCode)?.let { recent ->
            return recent.toDomain()
        }

        ensurePhrasebookSeeded()
        return OfflineLexicon.buildOfflineDailyWord(
            targetLangCode = effectiveCode,
            dateKey = dateKey,
            phrasebookEntries = phrasebookDao.getAllOnce()
        )
    }

    suspend fun generateLessonItems(
        targetLangCode: String,
        topic: String,
        isPhrases: Boolean
    ): List<LearningItem> {
        val cacheKey = "${targetLangCode}_${topic}_$isPhrases"
        val prefs = settingsDataStore.settingsFlow.first()
        val preferOffline = prefs.offlineModeOnly || !isOnline()

        if (!preferOffline) {
            try {
                val onlineItems = geminiAiService.generateLessonItems(targetLangCode, topic, isPhrases)
                if (onlineItems.isNotEmpty()) {
                    lessonCacheDao.insert(
                        LessonCacheEntity(
                            cacheKey = cacheKey,
                            targetLangCode = targetLangCode,
                            topic = topic,
                            isPhrases = isPhrases,
                            itemsJson = encodeLearningItems(onlineItems)
                        )
                    )
                    return onlineItems
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
            } catch (e: Exception) {
                if (!isNetworkFailure(e)) throw e
            }
        }

        lessonCacheDao.getByKey(cacheKey)?.let { cached ->
            val decoded = decodeLearningItems(cached.itemsJson)
            if (decoded.isNotEmpty()) return decoded
        }

        ensurePhrasebookSeeded()
        return OfflineLexicon.buildOfflineLessons(
            targetLangCode = targetLangCode,
            topic = topic,
            isPhrases = isPhrases,
            phrasebookEntries = phrasebookDao.getAllOnce()
        )
    }

    suspend fun generateQuiz(
        targetLangCode: String,
        topic: String
    ): List<QuizQuestion> {
        val prefs = settingsDataStore.settingsFlow.first()
        val preferOffline = prefs.offlineModeOnly || !isOnline()

        if (!preferOffline) {
            try {
                val onlineQuiz = geminiAiService.generateQuiz(targetLangCode, topic)
                if (onlineQuiz.isNotEmpty()) return onlineQuiz
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
            } catch (e: Exception) {
                if (!isNetworkFailure(e)) throw e
            }
        }

        ensurePhrasebookSeeded()
        return OfflineLexicon.buildOfflineQuiz(
            targetLangCode = targetLangCode,
            topic = topic,
            phrasebookEntries = phrasebookDao.getAllOnce()
        )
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

    private suspend fun saveDictionaryCache(
        cacheKey: String,
        word: String,
        sourceLangCode: String,
        targetLangCode: String,
        entry: DictionaryEntry
    ) {
        val defsJson = buildJsonArray { entry.definitions.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }.toString()
        val synsJson = buildJsonArray { entry.synonyms.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }.toString()
        val exJson = buildJsonArray {
            entry.examples.forEach { ex ->
                add(
                    buildJsonObject {
                        put("sentence", ex.sentence)
                        put("translation", ex.translation)
                    }
                )
            }
        }.toString()

        dictionaryCacheDao.insert(
            DictionaryCacheEntity(
                cacheKey = cacheKey,
                word = word,
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                languageName = entry.languageName,
                targetLanguageName = entry.targetLanguageName,
                phonetic = entry.phonetic,
                partOfSpeech = entry.partOfSpeech,
                translation = entry.translation,
                definitionsJson = defsJson,
                synonymsJson = synsJson,
                examplesJson = exJson
            )
        )
    }

    private fun DictionaryCacheEntity.toDomain(): DictionaryEntry {
        val defs = runCatching {
            Json.parseToJsonElement(definitionsJson).jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull }
        }.getOrDefault(emptyList())
        val syns = runCatching {
            Json.parseToJsonElement(synonymsJson).jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull }
        }.getOrDefault(emptyList())
        val examples = runCatching {
            Json.parseToJsonElement(examplesJson).jsonArray.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                DictionaryExample(
                    sentence = obj["sentence"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    translation = obj["translation"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }
        }.getOrDefault(emptyList())

        return DictionaryEntry(
            word = word,
            languageName = languageName,
            targetLanguageName = targetLanguageName,
            phonetic = phonetic,
            partOfSpeech = partOfSpeech,
            translation = translation,
            definitions = defs,
            synonyms = syns,
            examples = examples
        )
    }

    private fun DailyWordCacheEntity.toDomain(): DailyWord = DailyWord(
        dateKey = dateKey,
        targetLangCode = targetLangCode,
        targetLangName = targetLangName,
        word = word,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech,
        meaning = meaning,
        exampleSentence = exampleSentence,
        exampleTranslation = exampleTranslation
    )

    private fun encodeLearningItems(items: List<LearningItem>): String {
        val arr: JsonArray = buildJsonArray {
            items.forEach { item ->
                add(
                    buildJsonObject {
                        put("term", item.term)
                        put("phonetic", item.phonetic)
                        put("meaning", item.meaning)
                        put("usageNote", item.usageNote)
                    }
                )
            }
        }
        return arr.toString()
    }

    private fun decodeLearningItems(raw: String): List<LearningItem> {
        return runCatching {
            Json.parseToJsonElement(raw).jsonArray.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val term = obj["term"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (term.isBlank()) return@mapNotNull null
                LearningItem(
                    term = term,
                    phonetic = obj["phonetic"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    meaning = obj["meaning"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    usageNote = obj["usageNote"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }
        }.getOrDefault(emptyList())
    }
}

open class OfflineException(message: String) : Exception(message)

class OfflinePackMissingException(
    val missingLangCodes: List<String>,
    message: String
) : OfflineException(message)
