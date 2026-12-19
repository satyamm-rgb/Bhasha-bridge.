package com.example.data.service

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.CameraTranslationResult
import com.example.data.model.DailyWord
import com.example.data.model.DictionaryEntry
import com.example.data.model.DictionaryExample
import com.example.data.model.LanguageCatalog
import com.example.data.model.LearningItem
import com.example.data.model.QuizQuestion
import com.example.data.model.TranslationResult
import com.example.data.model.TranslationTone
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.json.JSONObject

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiAiService {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedText" to Schema.string(
                description = "The natural, accurate translation preserving paragraph breaks and idioms."
            ),
            "detectedLanguageCode" to Schema.string(
                description = "ISO-639 language code of the source text (e.g., en, hi, es, fr, ja)."
            ),
            "detectedLanguageName" to Schema.string(
                description = "English name of the detected source language."
            ),
            "transliteration" to Schema.string(
                description = "Latin phonetic pronunciation guide when target script is non-Latin; empty string if not needed."
            ),
            "nuanceNote" to Schema.string(
                description = "Optional brief 1-sentence idiom, cultural, or tone note; empty string if none."
            )
        ),
        optionalProperties = listOf("transliteration", "nuanceNote")
    )

    private val visionOcrSchema = Schema.obj(
        properties = mapOf(
            "extractedText" to Schema.string(
                description = "All readable text extracted verbatim from the image, preserving line structure."
            ),
            "translatedText" to Schema.string(
                description = "Natural translation of the extracted text into the requested target language."
            ),
            "detectedLanguageCode" to Schema.string(
                description = "ISO-639 code of the detected text language in the image."
            ),
            "detectedLanguageName" to Schema.string(
                description = "English name of the detected language."
            ),
            "transliteration" to Schema.string(
                description = "Phonetic pronunciation if target uses a non-Latin script, otherwise empty string."
            )
        ),
        optionalProperties = listOf("transliteration")
    )

    private val dictionarySchema = Schema.obj(
        properties = mapOf(
            "word" to Schema.string(description = "Canonical lemma or queried word."),
            "languageName" to Schema.string(description = "Detected or requested source language name."),
            "phonetic" to Schema.string(description = "IPA or clear phonetic pronunciation."),
            "partOfSpeech" to Schema.string(description = "Primary part of speech (e.g., Noun, Verb, Adjective)."),
            "translation" to Schema.string(description = "Direct translation in the target language."),
            "definitions" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 clear definitions of the word."
            ),
            "synonyms" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 useful synonyms or closely related words in the source language."
            ),
            "examples" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sentence" to Schema.string(description = "Natural example sentence using the word."),
                        "translation" to Schema.string(description = "Translation of the example sentence.")
                    )
                ),
                description = "2 to 3 contextual example sentences."
            )
        )
    )

    private val dailyWordSchema = Schema.obj(
        properties = mapOf(
            "word" to Schema.string(description = "An inspiring, practical word in the target language."),
            "phonetic" to Schema.string(description = "Clear pronunciation guide."),
            "partOfSpeech" to Schema.string(description = "Part of speech."),
            "meaning" to Schema.string(description = "Clear English meaning."),
            "exampleSentence" to Schema.string(description = "Natural example sentence in the target language."),
            "exampleTranslation" to Schema.string(description = "Natural English translation of the example sentence.")
        )
    )

    private val lessonItemsSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "term" to Schema.string(description = "Word or phrase in the target language."),
                        "phonetic" to Schema.string(description = "Easy-to-read pronunciation guide."),
                        "meaning" to Schema.string(description = "Clear translation in the learner's base language."),
                        "usageNote" to Schema.string(description = "Short tip on when and how to say it naturally.")
                    )
                ),
                description = "8 practical vocabulary words or common phrases."
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string(description = "Clear quiz question testing comprehension or translation."),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 plausible answer choices."
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0..3) of the correct option."),
                        "explanation" to Schema.string(description = "Brief helpful explanation of why the answer is right.")
                    )
                ),
                description = "Exactly 5 multiple-choice questions."
            )
        )
    )

    private fun buildStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryTranslateModel by lazy {
        buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, translationSchema, 8192)
    }
    private val fallbackTranslateModel by lazy {
        buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, translationSchema, 8192)
    }

    private val primaryVisionModel by lazy {
        buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, visionOcrSchema, 8192)
    }
    private val fallbackVisionModel by lazy {
        buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, visionOcrSchema, 8192)
    }

    private val primaryDictionaryModel by lazy {
        buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, dictionarySchema, 4096)
    }
    private val fallbackDictionaryModel by lazy {
        buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, dictionarySchema, 4096)
    }

    private val primaryDailyWordModel by lazy {
        buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, dailyWordSchema, 4096)
    }
    private val fallbackDailyWordModel by lazy {
        buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, dailyWordSchema, 4096)
    }

    private val primaryLessonModel by lazy {
        buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, lessonItemsSchema, 8192)
    }
    private val fallbackLessonModel by lazy {
        buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, lessonItemsSchema, 8192)
    }

    private val primaryQuizModel by lazy {
        buildStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema, 8192)
    }
    private val fallbackQuizModel by lazy {
        buildStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema, 8192)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun streamJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(promptText).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
    }

    private suspend fun streamMultimodalJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptContent: Content
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(promptContent).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateText(
        text: String,
        sourceLangCode: String,
        targetLangCode: String,
        tone: TranslationTone,
        preserveFormatting: Boolean = true
    ): TranslationResult {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val sourceDirective = if (sourceLangCode == LanguageCatalog.AUTO_CODE) {
            "Automatically detect the source language."
        } else {
            val sourceLang = LanguageCatalog.findByCode(sourceLangCode)
            "The source language is ${sourceLang.name} (${sourceLang.code})."
        }
        val formattingDirective = if (preserveFormatting) {
            "Strictly preserve paragraph breaks, line breaks, bullet lists, and punctuation structure."
        } else {
            "Produce clean, flowing prose."
        }

        val prompt = """
            You are Bhasha Bridge, an expert multilingual translator.
            $sourceDirective
            Translate the user text into ${targetLang.name} (${targetLang.code}).
            Use a ${tone.promptDirective}.
            Translate idioms, metaphors, and everyday expressions naturally so they sound native rather than literal.
            $formattingDirective
            If the target language uses a non-Latin script, include a clear Latin phonetic transliteration in `transliteration`; otherwise leave `transliteration` empty.
            If there is an idiom or subtle cultural nuance worth noting, add a concise 1-sentence `nuanceNote`; otherwise leave it empty.

            Text to translate:
            $text
        """.trimIndent()

        val rawJson = streamJsonWithFallback(primaryTranslateModel, fallbackTranslateModel, prompt)
        return parseTranslationJson(
            rawJson = rawJson,
            sourceText = text,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            tone = tone
        )
    }

    private fun JsonObject.optStr(key: String, default: String = ""): String =
        this[key]?.jsonPrimitive?.contentOrNull ?: default

    internal fun parseTranslationJson(
        rawJson: String,
        sourceText: String,
        sourceLangCode: String,
        targetLangCode: String,
        tone: TranslationTone
    ): TranslationResult {
        if (rawJson.isBlank()) {
            throw IllegalStateException("The translation engine returned an empty response. Please try again.")
        }

        val json = Json.parseToJsonElement(rawJson).jsonObject
        val translated = json.optStr("translatedText").trim()
        if (translated.isBlank()) {
            throw IllegalStateException("Translation output was empty. Please retry.")
        }
        val detectedCode = json.optStr("detectedLanguageCode", sourceLangCode).ifBlank {
            if (sourceLangCode == LanguageCatalog.AUTO_CODE) "en" else sourceLangCode
        }
        val detectedName = json.optStr("detectedLanguageName").ifBlank {
            LanguageCatalog.findByCode(detectedCode).name
        }

        return TranslationResult(
            sourceText = sourceText,
            translatedText = translated,
            sourceLangCode = sourceLangCode,
            targetLangCode = targetLangCode,
            detectedLangCode = detectedCode,
            detectedLangName = detectedName,
            transliteration = json.optStr("transliteration").trim(),
            nuanceNote = json.optStr("nuanceNote").trim(),
            tone = tone
        )
    }

    suspend fun extractAndTranslateImage(
        bitmap: Bitmap,
        targetLangCode: String,
        tone: TranslationTone = TranslationTone.CONVERSATIONAL
    ): CameraTranslationResult {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val promptContent = content {
            image(bitmap)
            text(
                """
                Carefully read and extract ALL visible printed or handwritten text from this image in its original script (supports all 100+ world languages including Devanagari, Arabic, Tamil, Bengali, Chinese, Japanese, Korean, Cyrillic, Latin, etc.).
                Detect the language of the extracted text.
                Translate the extracted text naturally into ${targetLang.name} (${targetLang.code}) using a ${tone.promptDirective}, preserving logical line breaks.
                If no readable text exists in the image, return an empty string for `extractedText` and `translatedText`.
                """.trimIndent()
            )
        }

        val rawJson = streamMultimodalJsonWithFallback(primaryVisionModel, fallbackVisionModel, promptContent)
        return parseVisionOcrJson(rawJson = rawJson, targetLangCode = targetLangCode)
    }

    internal fun parseVisionOcrJson(
        rawJson: String,
        targetLangCode: String
    ): CameraTranslationResult {
        if (rawJson.isBlank()) {
            throw IllegalStateException("Vision OCR returned an empty response.")
        }

        val json = Json.parseToJsonElement(rawJson).jsonObject
        val extracted = json.optStr("extractedText").trim()
        val translated = json.optStr("translatedText").trim()
        if (extracted.isBlank()) {
            throw IllegalStateException("No readable text was detected in this image. Try closer framing or better lighting.")
        }

        val detectedCode = json.optStr("detectedLanguageCode", "en").ifBlank { "en" }
        val detectedName = json.optStr("detectedLanguageName").ifBlank {
            LanguageCatalog.findByCode(detectedCode).name
        }

        return CameraTranslationResult(
            extractedText = extracted,
            translatedText = translated.ifBlank { extracted },
            detectedLangCode = detectedCode,
            detectedLangName = detectedName,
            targetLangCode = targetLangCode,
            transliteration = json.optStr("transliteration").trim(),
            engineUsed = "Gemini AI Vision"
        )
    }

    suspend fun lookupDictionary(
        word: String,
        sourceLangCode: String,
        targetLangCode: String
    ): DictionaryEntry {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val sourceHint = if (sourceLangCode == LanguageCatalog.AUTO_CODE) {
            "Automatically detect the language of the word."
        } else {
            "The word is in ${LanguageCatalog.findByCode(sourceLangCode).name}."
        }

        val prompt = """
            Provide a rich, learner-friendly dictionary entry for the word or short expression "$word".
            $sourceHint
            Provide meanings, phonetic pronunciation, part of speech, synonyms in the source language, and 2-3 natural example sentences translated into ${targetLang.name}.
            Write definitions clearly in ${targetLang.name} (or English if source and target are the same).
        """.trimIndent()

        val rawJson = streamJsonWithFallback(primaryDictionaryModel, fallbackDictionaryModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Dictionary lookup returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val definitionsArray = json.optJSONArray("definitions")
        val definitions = buildList {
            if (definitionsArray != null) {
                for (i in 0 until definitionsArray.length()) {
                    val item = definitionsArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        val synonymsArray = json.optJSONArray("synonyms")
        val synonyms = buildList {
            if (synonymsArray != null) {
                for (i in 0 until synonymsArray.length()) {
                    val item = synonymsArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        val examplesArray = json.optJSONArray("examples")
        val examples = buildList {
            if (examplesArray != null) {
                for (i in 0 until examplesArray.length()) {
                    val obj = examplesArray.optJSONObject(i) ?: continue
                    val sentence = obj.optString("sentence").trim()
                    val trans = obj.optString("translation").trim()
                    if (sentence.isNotEmpty()) {
                        add(DictionaryExample(sentence = sentence, translation = trans))
                    }
                }
            }
        }

        return DictionaryEntry(
            word = json.optString("word", word).ifBlank { word },
            languageName = json.optString("languageName", "Detected"),
            targetLanguageName = targetLang.name,
            phonetic = json.optString("phonetic").trim(),
            partOfSpeech = json.optString("partOfSpeech", "Term").trim(),
            translation = json.optString("translation").trim(),
            definitions = definitions,
            synonyms = synonyms,
            examples = examples
        )
    }

    suspend fun fetchDailyWord(
        targetLangCode: String,
        dateKey: String
    ): DailyWord {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val prompt = """
            Select one memorable, practical, everyday Word of the Day in ${targetLang.name} (${targetLang.code}) for calendar date $dateKey.
            Provide the word in its native script, a clear phonetic pronunciation guide, part of speech, concise English meaning, one natural example sentence in ${targetLang.name}, and its English translation.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(primaryDailyWordModel, fallbackDailyWordModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Could not load today's word.")
        }

        val json = JSONObject(rawJson)
        return DailyWord(
            dateKey = dateKey,
            targetLangCode = targetLang.code,
            targetLangName = targetLang.name,
            word = json.optString("word").trim(),
            phonetic = json.optString("phonetic").trim(),
            partOfSpeech = json.optString("partOfSpeech", "Word").trim(),
            meaning = json.optString("meaning").trim(),
            exampleSentence = json.optString("exampleSentence").trim(),
            exampleTranslation = json.optString("exampleTranslation").trim()
        )
    }

    suspend fun generateLessonItems(
        targetLangCode: String,
        topic: String,
        isPhrases: Boolean
    ): List<LearningItem> {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val kind = if (isPhrases) "common everyday phrases" else "essential foundational vocabulary words"
        val prompt = """
            Create 8 $kind in ${targetLang.name} (${targetLang.code}) for the topic "$topic".
            Include native script in `term`, easy pronunciation in `phonetic`, crisp English translation in `meaning`, and a helpful 1-sentence cultural or grammar tip in `usageNote`.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(primaryLessonModel, fallbackLessonModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Could not generate learning content.")
        }

        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val term = obj.optString("term").trim()
                if (term.isNotEmpty()) {
                    add(
                        LearningItem(
                            term = term,
                            phonetic = obj.optString("phonetic").trim(),
                            meaning = obj.optString("meaning").trim(),
                            usageNote = obj.optString("usageNote").trim()
                        )
                    )
                }
            }
        }
    }

    suspend fun generateQuiz(
        targetLangCode: String,
        topic: String
    ): List<QuizQuestion> {
        val targetLang = LanguageCatalog.findByCode(targetLangCode)
        val prompt = """
            Create a fun, educational 5-question multiple-choice practice quiz for someone learning ${targetLang.name} (${targetLang.code}) focused on "$topic".
            Mix questions asking for the meaning of a ${targetLang.name} word/phrase (with phonetic pronunciation in parentheses) and questions asking how to say an English phrase in ${targetLang.name}.
            Each question MUST have exactly 4 distinct options and a valid `correctIndex` between 0 and 3, plus a short encouraging `explanation`.
        """.trimIndent()

        val rawJson = streamJsonWithFallback(primaryQuizModel, fallbackQuizModel, prompt)
        if (rawJson.isBlank()) {
            throw IllegalStateException("Could not generate practice quiz.")
        }

        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("questions") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val qPrompt = obj.optString("prompt").trim()
                val optsArr = obj.optJSONArray("options") ?: continue
                val options = (0 until optsArr.length()).map { optsArr.optString(it).trim() }
                    .filter { it.isNotEmpty() }
                if (qPrompt.isNotEmpty() && options.size >= 2) {
                    val rawIdx = obj.optInt("correctIndex", 0)
                    val safeIdx = rawIdx.coerceIn(0, options.lastIndex)
                    add(
                        QuizQuestion(
                            prompt = qPrompt,
                            options = options,
                            correctIndex = safeIdx,
                            explanation = obj.optString("explanation").trim()
                        )
                    )
                }
            }
        }
    }
}
