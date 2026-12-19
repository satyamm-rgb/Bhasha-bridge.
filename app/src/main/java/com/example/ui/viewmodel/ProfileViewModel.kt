package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BhashaRepository
import com.example.data.model.LanguageCatalog
import com.example.data.model.LanguageItem
import com.example.data.model.ThemeMode
import com.example.data.model.TranslationTone
import com.example.data.model.UserSettings
import com.example.data.service.SpeechAudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileStats(
    val totalTranslations: Int = 0,
    val totalFavorites: Int = 0,
    val totalOfflinePhrases: Int = 0,
    val quizzesCompleted: Int = 0
)

class ProfileViewModel(
    private val repository: BhashaRepository,
    private val speechAudioManager: SpeechAudioManager
) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val downloadedOfflinePacks: StateFlow<Set<String>> = repository.downloadedOfflinePacks
    val downloadingOfflinePacks: StateFlow<Set<String>> = repository.downloadingOfflinePacks
    val supportedOfflineLanguages: List<LanguageItem> = repository.supportedOfflineLanguages

    private val _offlineActionMessage = MutableStateFlow<String?>(null)
    val offlineActionMessage: StateFlow<String?> = _offlineActionMessage.asStateFlow()

    val stats: StateFlow<ProfileStats> = combine(
        repository.historyCount,
        repository.favoritesCount,
        repository.phrasebookCount,
        repository.learningProgress
    ) { history, favs, phrases, progress ->
        ProfileStats(
            totalTranslations = history,
            totalFavorites = favs,
            totalOfflinePhrases = phrases,
            quizzesCompleted = progress.sumOf { it.quizzesCompleted }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileStats())

    init {
        viewModelScope.launch {
            repository.refreshOfflinePacks()
        }
    }

    fun isDeviceOnline(): Boolean = repository.isOnline()

    fun refreshOfflinePacks() {
        viewModelScope.launch { repository.refreshOfflinePacks() }
    }

    fun updateOfflineModeOnly(enabled: Boolean) {
        viewModelScope.launch { repository.settingsDataStore.updateOfflineModeOnly(enabled) }
    }

    fun downloadOfflinePack(langCode: String) {
        val langName = LanguageCatalog.findByCode(langCode).name
        viewModelScope.launch {
            val res = repository.downloadOfflinePack(langCode)
            _offlineActionMessage.value = if (res.isSuccess) {
                "$langName offline pack downloaded"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to download $langName pack. Check connection."
            }
        }
    }

    fun deleteOfflinePack(langCode: String) {
        val langName = LanguageCatalog.findByCode(langCode).name
        viewModelScope.launch {
            val res = repository.deleteOfflinePack(langCode)
            _offlineActionMessage.value = if (res.isSuccess) {
                "$langName offline pack removed"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not remove $langName pack"
            }
        }
    }

    fun clearOfflineActionMessage() {
        _offlineActionMessage.value = null
    }

    fun updateProfile(name: String, bio: String) {
        viewModelScope.launch { repository.settingsDataStore.updateProfile(name, bio) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.settingsDataStore.updateThemeMode(mode) }
    }

    fun updateAppLanguage(code: String) {
        viewModelScope.launch { repository.settingsDataStore.updateAppLanguage(code) }
    }

    fun updateDefaultLanguages(source: String, target: String) {
        viewModelScope.launch { repository.settingsDataStore.updateDefaultLanguages(source, target) }
    }

    fun updateDefaultTone(tone: TranslationTone) {
        viewModelScope.launch { repository.settingsDataStore.updateDefaultTone(tone) }
    }

    fun updatePreserveFormatting(enabled: Boolean) {
        viewModelScope.launch { repository.settingsDataStore.updatePreserveFormatting(enabled) }
    }

    fun updateSpeechRate(rate: Float) {
        speechAudioManager.updateSpeechParams(rate, settings.value.speechPitch)
        viewModelScope.launch { repository.settingsDataStore.updateSpeechRate(rate) }
    }

    fun updateSpeechPitch(pitch: Float) {
        speechAudioManager.updateSpeechParams(settings.value.speechRate, pitch)
        viewModelScope.launch { repository.settingsDataStore.updateSpeechPitch(pitch) }
    }

    fun updateAutoSpeakVoice(enabled: Boolean) {
        viewModelScope.launch { repository.settingsDataStore.updateAutoSpeakVoice(enabled) }
    }

    fun updateAutoSpeakConversation(enabled: Boolean) {
        viewModelScope.launch { repository.settingsDataStore.updateAutoSpeakConversation(enabled) }
    }

    fun previewSpeechVoice() {
        val s = settings.value
        speechAudioManager.updateSpeechParams(s.speechRate, s.speechPitch)
        speechAudioManager.speak(
            text = "Welcome to Bhasha Bridge. Every language, one connection.",
            langCode = "en",
            itemId = "voice_preview"
        )
    }
}
