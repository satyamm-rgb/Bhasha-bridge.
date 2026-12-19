package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BhashaRepository
import com.example.data.local.OfflinePackMissingException
import com.example.data.local.TranslationRecordEntity
import com.example.data.model.DailyWord
import com.example.data.model.LanguageCatalog
import com.example.data.model.LanguageItem
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult
import com.example.data.model.TranslationTone
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.data.service.SpeechAudioManager
import com.example.data.service.TtsPlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "HomeViewModel"

data class HomeUiState(
    val inputText: String = "",
    val sourceLangCode: String = LanguageCatalog.AUTO_CODE,
    val targetLangCode: String = "hi",
    val selectedTone: TranslationTone = TranslationTone.CONVERSATIONAL,
    val translationState: UiState<TranslationResult> = UiState.Idle,
    val dailyWordState: UiState<DailyWord> = UiState.Idle,
    val missingOfflinePackCodes: List<String> = emptyList(),
    val isDeviceOnline: Boolean = true,
    val snackbarMessage: String? = null
)

class HomeViewModel(
    private val repository: BhashaRepository,
    val speechAudioManager: SpeechAudioManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val recentHistory: StateFlow<List<TranslationRecordEntity>> = repository.recentHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    val downloadedOfflinePacks: StateFlow<Set<String>> = repository.downloadedOfflinePacks
    val downloadingOfflinePacks: StateFlow<Set<String>> = repository.downloadingOfflinePacks
    val supportedOfflineLanguages: List<LanguageItem> = repository.supportedOfflineLanguages

    val ttsState: StateFlow<TtsPlaybackState> = speechAudioManager.ttsState

    init {
        viewModelScope.launch {
            repository.ensurePhrasebookSeeded()
            repository.refreshOfflinePacks()
            val saved = repository.settingsFlow.first()
            speechAudioManager.updateSpeechParams(saved.speechRate, saved.speechPitch)
            _uiState.update {
                it.copy(
                    sourceLangCode = saved.defaultSourceLang,
                    targetLangCode = saved.defaultTargetLang,
                    selectedTone = saved.defaultTone,
                    isDeviceOnline = repository.isOnline()
                )
            }
            loadDailyWord(saved.learningTargetLang)
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { s ->
                speechAudioManager.updateSpeechParams(s.speechRate, s.speechPitch)
            }
        }
    }

    fun onInputChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
        if (text.isBlank() && _uiState.value.translationState is UiState.Error) {
            _uiState.update { it.copy(translationState = UiState.Idle) }
        }
    }

    fun clearInput() {
        speechAudioManager.stopSpeaking()
        _uiState.update {
            it.copy(
                inputText = "",
                translationState = UiState.Idle
            )
        }
    }

    fun selectSourceLanguage(code: String) {
        _uiState.update { state ->
            val updatedTarget = if (code != LanguageCatalog.AUTO_CODE && code == state.targetLangCode) {
                if (state.sourceLangCode == LanguageCatalog.AUTO_CODE) "en" else state.sourceLangCode
            } else {
                state.targetLangCode
            }
            state.copy(sourceLangCode = code, targetLangCode = updatedTarget)
        }
    }

    fun selectTargetLanguage(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _uiState.update { state ->
            val updatedSource = if (code == state.sourceLangCode) state.targetLangCode else state.sourceLangCode
            state.copy(sourceLangCode = updatedSource, targetLangCode = code)
        }
    }

    fun applyQuickPair(sourceCode: String, targetCode: String) {
        _uiState.update {
            it.copy(
                sourceLangCode = sourceCode,
                targetLangCode = targetCode
            )
        }
    }

    fun swapLanguages() {
        _uiState.update { state ->
            val currentResult = (state.translationState as? UiState.Success)?.data
            val resolvedSource = if (state.sourceLangCode == LanguageCatalog.AUTO_CODE) {
                currentResult?.detectedLangCode?.takeIf { it != LanguageCatalog.AUTO_CODE && it != state.targetLangCode }
                    ?: if (state.targetLangCode == "en") "hi" else "en"
            } else {
                state.sourceLangCode
            }
            val nextInput = currentResult?.translatedText ?: state.inputText
            state.copy(
                sourceLangCode = state.targetLangCode,
                targetLangCode = resolvedSource,
                inputText = nextInput,
                translationState = UiState.Idle
            )
        }
    }

    fun selectTone(tone: TranslationTone) {
        _uiState.update { it.copy(selectedTone = tone) }
    }

    fun loadFromRecord(record: TranslationRecordEntity) {
        _uiState.update {
            it.copy(
                inputText = record.sourceText,
                sourceLangCode = record.sourceLangCode,
                targetLangCode = record.targetLangCode,
                selectedTone = TranslationTone.entries.firstOrNull { t -> t.name == record.tone }
                    ?: TranslationTone.CONVERSATIONAL,
                translationState = UiState.Success(
                    TranslationResult(
                        sourceText = record.sourceText,
                        translatedText = record.translatedText,
                        sourceLangCode = record.sourceLangCode,
                        targetLangCode = record.targetLangCode,
                        detectedLangCode = record.detectedLangCode,
                        detectedLangName = record.detectedLangName,
                        transliteration = record.transliteration,
                        nuanceNote = record.nuanceNote,
                        tone = TranslationTone.entries.firstOrNull { t -> t.name == record.tone }
                            ?: TranslationTone.CONVERSATIONAL,
                        recordId = record.id,
                        isFavorite = record.isFavorite
                    )
                )
            )
        }
    }

    fun translate() {
        val current = _uiState.value
        val text = current.inputText.trim()
        if (text.isEmpty()) {
            _uiState.update {
                it.copy(translationState = UiState.Error("Enter or paste text before translating."))
            }
            return
        }

        viewModelScope.launch {
            val online = repository.isOnline()
            _uiState.update {
                it.copy(
                    translationState = UiState.Loading,
                    missingOfflinePackCodes = emptyList(),
                    isDeviceOnline = online
                )
            }
            try {
                val preserveFormatting = settings.value.preserveFormatting
                val result = repository.translateAndSave(
                    text = text,
                    sourceLangCode = current.sourceLangCode,
                    targetLangCode = current.targetLangCode,
                    tone = current.selectedTone,
                    mode = TranslationMode.TEXT,
                    preserveFormatting = preserveFormatting
                )
                _uiState.update {
                    it.copy(
                        translationState = UiState.Success(result),
                        missingOfflinePackCodes = emptyList()
                    )
                }
            } catch (e: OfflinePackMissingException) {
                Log.w(TAG, "Offline language pack missing: ${e.missingLangCodes}", e)
                _uiState.update {
                    it.copy(
                        translationState = UiState.Error(e.message ?: "Download an offline language pack to translate offline."),
                        missingOfflinePackCodes = e.missingLangCodes
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out", e)
                _uiState.update {
                    it.copy(translationState = UiState.Error("Translation timed out. Please check your connection and try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _uiState.update {
                    it.copy(
                        translationState = UiState.Error(
                            e.localizedMessage ?: "Translation failed. Please try again."
                        )
                    )
                }
            }
        }
    }

    fun refreshOfflineStatus() {
        viewModelScope.launch {
            repository.refreshOfflinePacks()
            _uiState.update { it.copy(isDeviceOnline = repository.isOnline()) }
        }
    }

    fun toggleOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.settingsDataStore.updateOfflineModeOnly(enabled)
            _uiState.update {
                it.copy(
                    isDeviceOnline = repository.isOnline(),
                    snackbarMessage = if (enabled) {
                        "Prefer Offline mode enabled"
                    } else {
                        "Auto Cloud + Offline fallback enabled"
                    }
                )
            }
        }
    }

    fun downloadOfflinePack(langCode: String) {
        val langName = LanguageCatalog.findByCode(langCode).name
        viewModelScope.launch {
            val res = repository.downloadOfflinePack(langCode)
            _uiState.update { state ->
                val updatedMissing = if (res.isSuccess) {
                    state.missingOfflinePackCodes - langCode
                } else {
                    state.missingOfflinePackCodes
                }
                state.copy(
                    missingOfflinePackCodes = updatedMissing,
                    snackbarMessage = if (res.isSuccess) {
                        "$langName offline pack ready"
                    } else {
                        res.exceptionOrNull()?.localizedMessage ?: "Failed to download $langName pack"
                    }
                )
            }
        }
    }

    fun deleteOfflinePack(langCode: String) {
        val langName = LanguageCatalog.findByCode(langCode).name
        viewModelScope.launch {
            val res = repository.deleteOfflinePack(langCode)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (res.isSuccess) {
                        "$langName offline pack removed"
                    } else {
                        res.exceptionOrNull()?.localizedMessage ?: "Could not remove $langName pack"
                    }
                )
            }
        }
    }

    fun toggleCurrentFavorite() {
        val current = (_uiState.value.translationState as? UiState.Success)?.data ?: return
        if (current.recordId <= 0L) return
        val nextFav = !current.isFavorite
        viewModelScope.launch {
            repository.toggleFavorite(current.recordId, nextFav)
            _uiState.update { state ->
                val latest = (state.translationState as? UiState.Success)?.data
                if (latest != null && latest.recordId == current.recordId) {
                    state.copy(
                        translationState = UiState.Success(latest.copy(isFavorite = nextFav)),
                        snackbarMessage = if (nextFav) "Added to Favorites" else "Removed from Favorites"
                    )
                } else {
                    state
                }
            }
        }
    }

    fun saveCurrentToPhrasebook() {
        val current = (_uiState.value.translationState as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.saveToPhrasebook(
                category = "Essentials",
                sourceLangCode = current.detectedLangCode,
                targetLangCode = current.targetLangCode,
                originalPhrase = current.sourceText,
                translatedPhrase = current.translatedText,
                pronunciation = current.transliteration
            )
            _uiState.update { it.copy(snackbarMessage = "Saved to Offline Phrasebook") }
        }
    }

    fun loadDailyWord(targetLangCode: String = settings.value.learningTargetLang) {
        viewModelScope.launch {
            _uiState.update { it.copy(dailyWordState = UiState.Loading) }
            try {
                val word = repository.getOrFetchDailyWord(targetLangCode)
                _uiState.update { it.copy(dailyWordState = UiState.Success(word)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Daily word load failed", e)
                _uiState.update {
                    it.copy(
                        dailyWordState = UiState.Error(
                            e.localizedMessage ?: "Tap retry to load today's word."
                        )
                    )
                }
            }
        }
    }

    fun speakText(text: String, langCode: String, itemId: String) {
        speechAudioManager.togglePlayPause(text, langCode, itemId)
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
