package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LanguageCatalog
import com.example.data.model.ThemeMode
import com.example.data.model.TranslationTone
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bhashaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bhasha_bridge_prefs"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_BIO = stringPreferencesKey("user_bio")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DEFAULT_SOURCE_LANG = stringPreferencesKey("default_source_lang")
        val DEFAULT_TARGET_LANG = stringPreferencesKey("default_target_lang")
        val DEFAULT_TONE = stringPreferencesKey("default_tone")
        val AUTO_DETECT = booleanPreferencesKey("auto_detect")
        val PRESERVE_FORMATTING = booleanPreferencesKey("preserve_formatting")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AUTO_SPEAK_VOICE = booleanPreferencesKey("auto_speak_voice")
        val AUTO_SPEAK_CONVERSATION = booleanPreferencesKey("auto_speak_conversation")
        val LEARNING_TARGET_LANG = stringPreferencesKey("learning_target_lang")
        val OFFLINE_MODE_ONLY = booleanPreferencesKey("offline_mode_only")
    }

    val settingsFlow: Flow<UserSettings> = context.bhashaDataStore.data.map { prefs ->
        UserSettings(
            userName = prefs[Keys.USER_NAME] ?: "Language Explorer",
            userBio = prefs[Keys.USER_BIO] ?: "Connecting across cultures every day",
            themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                ThemeMode.entries.firstOrNull { it.name == raw }
            } ?: ThemeMode.SYSTEM,
            appLanguageCode = prefs[Keys.APP_LANGUAGE] ?: "en",
            defaultSourceLang = prefs[Keys.DEFAULT_SOURCE_LANG] ?: LanguageCatalog.AUTO_CODE,
            defaultTargetLang = prefs[Keys.DEFAULT_TARGET_LANG] ?: "hi",
            defaultTone = prefs[Keys.DEFAULT_TONE]?.let { raw ->
                TranslationTone.entries.firstOrNull { it.name == raw }
            } ?: TranslationTone.CONVERSATIONAL,
            autoDetectEnabled = prefs[Keys.AUTO_DETECT] ?: true,
            preserveFormatting = prefs[Keys.PRESERVE_FORMATTING] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            autoSpeakVoice = prefs[Keys.AUTO_SPEAK_VOICE] ?: true,
            autoSpeakConversation = prefs[Keys.AUTO_SPEAK_CONVERSATION] ?: true,
            learningTargetLang = prefs[Keys.LEARNING_TARGET_LANG] ?: "hi",
            offlineModeOnly = prefs[Keys.OFFLINE_MODE_ONLY] ?: false
        )
    }

    suspend fun updateProfile(name: String, bio: String) {
        context.bhashaDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = name.trim().ifBlank { "Language Explorer" }
            prefs[Keys.USER_BIO] = bio.trim().ifBlank { "Connecting across cultures every day" }
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.bhashaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAppLanguage(code: String) {
        context.bhashaDataStore.edit { it[Keys.APP_LANGUAGE] = code }
    }

    suspend fun updateDefaultLanguages(sourceCode: String, targetCode: String) {
        context.bhashaDataStore.edit {
            it[Keys.DEFAULT_SOURCE_LANG] = sourceCode
            it[Keys.DEFAULT_TARGET_LANG] = targetCode
        }
    }

    suspend fun updateDefaultTone(tone: TranslationTone) {
        context.bhashaDataStore.edit { it[Keys.DEFAULT_TONE] = tone.name }
    }

    suspend fun updatePreserveFormatting(enabled: Boolean) {
        context.bhashaDataStore.edit { it[Keys.PRESERVE_FORMATTING] = enabled }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.bhashaDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateSpeechPitch(pitch: Float) {
        context.bhashaDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.5f, 2.0f) }
    }

    suspend fun updateAutoSpeakVoice(enabled: Boolean) {
        context.bhashaDataStore.edit { it[Keys.AUTO_SPEAK_VOICE] = enabled }
    }

    suspend fun updateAutoSpeakConversation(enabled: Boolean) {
        context.bhashaDataStore.edit { it[Keys.AUTO_SPEAK_CONVERSATION] = enabled }
    }

    suspend fun updateLearningTargetLang(code: String) {
        context.bhashaDataStore.edit { it[Keys.LEARNING_TARGET_LANG] = code }
    }

    suspend fun updateOfflineModeOnly(enabled: Boolean) {
        context.bhashaDataStore.edit { it[Keys.OFFLINE_MODE_ONLY] = enabled }
    }
}
