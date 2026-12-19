package com.example.data.model

import kotlinx.serialization.Serializable

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class TranslationTone(val label: String, val promptDirective: String) {
    CONVERSATIONAL(
        label = "Conversational",
        promptDirective = "natural, clear, everyday conversational tone"
    ),
    FORMAL(
        label = "Formal",
        promptDirective = "polite, respectful, formal and professional register"
    ),
    INFORMAL(
        label = "Informal",
        promptDirective = "warm, relaxed, casual and friendly tone"
    )
}

enum class TranslationMode(val label: String) {
    TEXT("Text"),
    VOICE("Voice"),
    CAMERA("Camera"),
    CONVERSATION("Conversation")
}

enum class OcrMode(val label: String, val subtitle: String) {
    HYBRID(
        label = "Smart Hybrid",
        subtitle = "Fast ML Kit + AI Vision fallback"
    ),
    AI_VISION(
        label = "AI Vision",
        subtitle = "All 100+ scripts & handwriting"
    )
}

enum class SpeakerSide {
    PERSON_A,
    PERSON_B
}

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LanguageItem(
    val code: String,
    val name: String,
    val nativeName: String,
    val bcp47Locale: String,
    val region: String,
    val isPopular: Boolean = false
)

data class TranslationResult(
    val sourceText: String,
    val translatedText: String,
    val sourceLangCode: String,
    val targetLangCode: String,
    val detectedLangCode: String,
    val detectedLangName: String,
    val transliteration: String = "",
    val nuanceNote: String = "",
    val tone: TranslationTone = TranslationTone.CONVERSATIONAL,
    val recordId: Long = 0L,
    val isFavorite: Boolean = false,
    val isOffline: Boolean = false,
    val engineLabel: String = "Gemini AI"
)

data class CameraTranslationResult(
    val extractedText: String,
    val translatedText: String,
    val detectedLangCode: String,
    val detectedLangName: String,
    val targetLangCode: String,
    val transliteration: String = "",
    val engineUsed: String = "ML Kit + Gemini"
)

data class DictionaryExample(
    val sentence: String,
    val translation: String
)

data class DictionaryEntry(
    val word: String,
    val languageName: String,
    val targetLanguageName: String,
    val phonetic: String,
    val partOfSpeech: String,
    val translation: String,
    val definitions: List<String>,
    val synonyms: List<String>,
    val examples: List<DictionaryExample>
)

data class DailyWord(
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

data class LearningItem(
    val term: String,
    val phonetic: String,
    val meaning: String,
    val usageNote: String
)

data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ConversationTurn(
    val id: Long,
    val speaker: SpeakerSide,
    val sourceLangCode: String,
    val targetLangCode: String,
    val originalText: String,
    val translatedText: String,
    val transliteration: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class UserSettings(
    val userName: String = "Language Explorer",
    val userBio: String = "Connecting across cultures every day",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguageCode: String = "en",
    val defaultSourceLang: String = LanguageCatalog.AUTO_CODE,
    val defaultTargetLang: String = "hi",
    val defaultTone: TranslationTone = TranslationTone.CONVERSATIONAL,
    val autoDetectEnabled: Boolean = true,
    val preserveFormatting: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val autoSpeakVoice: Boolean = true,
    val autoSpeakConversation: Boolean = true,
    val learningTargetLang: String = "es",
    val offlineModeOnly: Boolean = false
)

@Serializable
sealed interface AppRoute {
    @Serializable data object Home : AppRoute
    @Serializable data object Voice : AppRoute
    @Serializable data object Camera : AppRoute
    @Serializable data object History : AppRoute
    @Serializable data object Profile : AppRoute
    @Serializable data object Dictionary : AppRoute
    @Serializable data object Learning : AppRoute
    @Serializable data class Phrasebook(val initialCategory: String = "All") : AppRoute
}
