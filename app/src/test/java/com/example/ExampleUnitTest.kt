package com.example

import com.example.data.local.OfflineLexicon
import com.example.data.local.PhrasebookEntity
import com.example.data.local.PreSeededPhrasebook
import com.example.data.local.TranslationRecordEntity
import com.example.data.model.LanguageCatalog
import com.example.data.model.OcrMode
import com.example.data.model.ThemeMode
import com.example.data.model.TranslationTone
import com.example.data.model.UserSettings
import com.example.data.service.AppCheckProviderMode
import com.example.data.service.GeminiAiService
import com.example.data.service.resolveAppCheckMode
import com.example.ui.viewmodel.VoiceTabMode
import com.example.ui.viewmodel.VoiceUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun appCheckModeSelectsDebugForInjectedTokenAndRecaptchaFallbackOtherwise() {
        // AI Studio emulator / test harness launch with intent debug token
        assertEquals(
            AppCheckProviderMode.DEBUG_TOKEN,
            resolveAppCheckMode(
                isDebugBuild = true,
                intentDebugToken = "debug-token-123",
                persistedDebugToken = null,
                recaptchaSiteKey = "site-key-abc"
            )
        )
        // Subsequent emulator launch using persisted debug token
        assertEquals(
            AppCheckProviderMode.DEBUG_TOKEN,
            resolveAppCheckMode(
                isDebugBuild = true,
                intentDebugToken = null,
                persistedDebugToken = "persisted-token-123",
                recaptchaSiteKey = "site-key-abc"
            )
        )
        // Standalone debug APK on physical device without debug token falls back to reCAPTCHA
        assertEquals(
            AppCheckProviderMode.RECAPTCHA,
            resolveAppCheckMode(
                isDebugBuild = true,
                intentDebugToken = null,
                persistedDebugToken = null,
                recaptchaSiteKey = "site-key-abc"
            )
        )
        // Release build always uses reCAPTCHA
        assertEquals(
            AppCheckProviderMode.RECAPTCHA,
            resolveAppCheckMode(
                isDebugBuild = false,
                intentDebugToken = "ignored-in-release",
                persistedDebugToken = "ignored-in-release",
                recaptchaSiteKey = "site-key-abc"
            )
        )
    }

    @Test
    fun languageCatalogHasOver100LanguagesAndFindsScripts() {
        assertTrue("Expected at least 100 languages", LanguageCatalog.languages.size >= 100)
        assertEquals("Hindi", LanguageCatalog.findByCode("hi").name)
        assertEquals("हिन्दी", LanguageCatalog.findByCode("hi").nativeName)
        assertEquals("hi-IN", LanguageCatalog.findByCode("hi").bcp47Locale)
        assertEquals("en-US", LanguageCatalog.findByCode("en").bcp47Locale)
        assertEquals(LanguageCatalog.AUTO_CODE, LanguageCatalog.findByCode("auto").code)

        val hindiMatches = LanguageCatalog.search("हिन्दी", includeAuto = false)
        assertTrue(hindiMatches.any { it.code == "hi" })

        val detectMatches = LanguageCatalog.search("detect", includeAuto = true)
        assertEquals(LanguageCatalog.AUTO_CODE, detectMatches.first().code)
    }

    @Test
    fun englishToHindiTranslationParserHandlesDevanagariAndTransliteration() {
        val service = GeminiAiService()
        val sampleJson = """
            {
              "translatedText": "नमस्ते, आप कैसे हैं?",
              "detectedLanguageCode": "en",
              "detectedLanguageName": "English",
              "transliteration": "Namaste, aap kaise hain?",
              "nuanceNote": "Polite everyday greeting in Hindi."
            }
        """.trimIndent()

        val result = service.parseTranslationJson(
            rawJson = sampleJson,
            sourceText = "Hello, how are you?",
            sourceLangCode = "en",
            targetLangCode = "hi",
            tone = TranslationTone.CONVERSATIONAL
        )

        assertEquals("नमस्ते, आप कैसे हैं?", result.translatedText)
        assertEquals("en", result.detectedLangCode)
        assertEquals("English", result.detectedLangName)
        assertEquals("Namaste, aap kaise hain?", result.transliteration)
        assertEquals("hi", result.targetLangCode)
    }

    @Test
    fun hindiToEnglishTranslationParserResolvesAutoDetectedLanguage() {
        val service = GeminiAiService()
        val sampleJson = """
            {
              "translatedText": "Where is the nearest train station?",
              "detectedLanguageCode": "hi",
              "detectedLanguageName": "Hindi",
              "transliteration": "",
              "nuanceNote": ""
            }
        """.trimIndent()

        val result = service.parseTranslationJson(
            rawJson = sampleJson,
            sourceText = "सबसे नज़दीकी रेलवे स्टेशन कहाँ है?",
            sourceLangCode = LanguageCatalog.AUTO_CODE,
            targetLangCode = "en",
            tone = TranslationTone.FORMAL
        )

        assertEquals("Where is the nearest train station?", result.translatedText)
        assertEquals("hi", result.detectedLangCode)
        assertEquals("Hindi", result.detectedLangName)
        assertEquals("en", result.targetLangCode)
    }

    @Test
    fun voiceAndConversationDefaultsSupportEnglishAndHindi() {
        val voiceState = VoiceUiState()
        assertEquals(VoiceTabMode.SOLO, voiceState.mode)
        assertEquals("en", voiceState.soloSourceLang)
        assertEquals("hi", voiceState.soloTargetLang)
        assertEquals("hi", voiceState.personALang)
        assertEquals("en", voiceState.personBLang)
        assertTrue(voiceState.autoSpeakEnabled)
    }

    @Test
    fun cameraVisionOcrParserExtractsAndTranslatesDevanagariSignage() {
        val service = GeminiAiService()
        val visionJson = """
            {
              "extractedText": "कृपया शांत रहें",
              "translatedText": "Please keep quiet",
              "detectedLanguageCode": "hi",
              "detectedLanguageName": "Hindi",
              "transliteration": ""
            }
        """.trimIndent()

        val result = service.parseVisionOcrJson(
            rawJson = visionJson,
            targetLangCode = "en"
        )

        assertEquals("कृपया शांत रहें", result.extractedText)
        assertEquals("Please keep quiet", result.translatedText)
        assertEquals("hi", result.detectedLangCode)
        assertEquals("Hindi", result.detectedLangName)
        assertEquals("Gemini AI Vision", result.engineUsed)
        assertTrue(OcrMode.entries.containsAll(listOf(OcrMode.HYBRID, OcrMode.AI_VISION)))
    }

    @Test
    fun preSeededOfflinePhrasebookCoversCoreCategories() {
        assertTrue(PreSeededPhrasebook.defaultEntries.size >= 20)
        val presentCategories = PreSeededPhrasebook.defaultEntries.map { it.category }.toSet()
        assertTrue(presentCategories.containsAll(listOf("Greetings", "Travel", "Dining", "Emergency", "Shopping", "Essentials")))
        assertTrue(PreSeededPhrasebook.defaultEntries.all { it.originalPhrase.isNotBlank() && it.translatedPhrase.isNotBlank() })
    }

    @Test
    fun userSettingsDefaultToSystemThemeAndConversationalTone() {
        val defaults = UserSettings()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(TranslationTone.CONVERSATIONAL, defaults.defaultTone)
        assertTrue(defaults.preserveFormatting)
        assertTrue(defaults.autoDetectEnabled)
        assertFalse(defaults.offlineModeOnly)
    }

    @Test
    fun offlineLexiconDetectsNonLatinScriptsWithoutNetwork() {
        assertEquals("hi", OfflineLexicon.detectScriptLanguageOffline("नमस्ते आप कैसे हैं?"))
        assertEquals("bn", OfflineLexicon.detectScriptLanguageOffline("নমস্কার"))
        assertEquals("ta", OfflineLexicon.detectScriptLanguageOffline("வணக்கம்"))
        assertEquals("ja", OfflineLexicon.detectScriptLanguageOffline("こんにちは"))
        assertEquals("ar", OfflineLexicon.detectScriptLanguageOffline("مرحبا"))
    }

    @Test
    fun offlineLexiconMatchesHistoryPhrasebookAndCoreEntriesInBothDirections() {
        val history = listOf(
            TranslationRecordEntity(
                id = 1L,
                sourceText = "See you tomorrow morning",
                translatedText = "कल सुबह मिलते हैं",
                sourceLangCode = "en",
                targetLangCode = "hi",
                detectedLangCode = "en",
                detectedLangName = "English",
                transliteration = "Kal subah milte hain"
            )
        )
        val phrasebook = listOf(
            PhrasebookEntity(
                id = 2L,
                category = "Travel",
                sourceLangCode = "en",
                targetLangCode = "hi",
                originalPhrase = "Where is the metro station?",
                translatedPhrase = "मेट्रो स्टेशन कहाँ है?",
                pronunciation = "Metro station kahan hai?"
            )
        )

        // Cached history match
        val historyHit = OfflineLexicon.matchFromCachesAndLexicon(
            text = "see you tomorrow morning",
            sourceLangCode = "en",
            targetLangCode = "hi",
            tone = TranslationTone.CONVERSATIONAL,
            historyRecords = history,
            phrasebookEntries = phrasebook
        )
        assertNotNull(historyHit)
        assertEquals("कल सुबह मिलते हैं", historyHit!!.translatedText)
        assertTrue(historyHit.isOffline)
        assertEquals("Offline Cache", historyHit.engineLabel)

        // Phrasebook match
        val phraseHit = OfflineLexicon.matchFromCachesAndLexicon(
            text = "Where is the metro station",
            sourceLangCode = LanguageCatalog.AUTO_CODE,
            targetLangCode = "hi",
            tone = TranslationTone.CONVERSATIONAL,
            historyRecords = emptyList(),
            phrasebookEntries = phrasebook
        )
        assertNotNull(phraseHit)
        assertEquals("मेट्रो स्टेशन कहाँ है?", phraseHit!!.translatedText)
        assertEquals("Offline Phrasebook", phraseHit.engineLabel)

        // Core lexicon reverse match (Hindi -> English)
        val reverseLexHit = OfflineLexicon.matchFromCachesAndLexicon(
            text = "धन्यवाद",
            sourceLangCode = LanguageCatalog.AUTO_CODE,
            targetLangCode = "en",
            tone = TranslationTone.CONVERSATIONAL,
            historyRecords = emptyList(),
            phrasebookEntries = emptyList()
        )
        assertNotNull(reverseLexHit)
        assertEquals("Thank you", reverseLexHit!!.translatedText)
        assertEquals("Offline Lexicon", reverseLexHit.engineLabel)
    }

    @Test
    fun offlineDailyWordDictionaryLessonsAndQuizAreValid() {
        val dailyWord = OfflineLexicon.buildOfflineDailyWord(
            targetLangCode = "hi",
            dateKey = "2026-12-18",
            phrasebookEntries = PreSeededPhrasebook.defaultEntries
        )
        assertTrue(dailyWord.word.isNotBlank())
        assertTrue(dailyWord.meaning.isNotBlank())
        assertEquals("hi", dailyWord.targetLangCode)

        val dictEntry = OfflineLexicon.buildOfflineDictionaryEntry(
            word = "Water",
            sourceLangCode = "en",
            targetLangCode = "hi",
            phrasebookEntries = PreSeededPhrasebook.defaultEntries,
            historyRecords = emptyList()
        )
        assertNotNull(dictEntry)
        assertEquals("पानी", dictEntry!!.translation)

        val lessons = OfflineLexicon.buildOfflineLessons(
            targetLangCode = "hi",
            topic = "Travel",
            isPhrases = true,
            phrasebookEntries = PreSeededPhrasebook.defaultEntries
        )
        assertTrue(lessons.isNotEmpty())

        val quiz = OfflineLexicon.buildOfflineQuiz(
            targetLangCode = "hi",
            topic = "Essentials",
            phrasebookEntries = PreSeededPhrasebook.defaultEntries
        )
        assertTrue(quiz.isNotEmpty())
        assertTrue(quiz.all { q -> q.options.size == 4 && q.correctIndex in q.options.indices })
    }
}
