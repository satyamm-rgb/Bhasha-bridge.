package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BhashaRepository
import com.example.data.model.ConversationTurn
import com.example.data.model.LanguageCatalog
import com.example.data.model.SpeakerSide
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult
import com.example.data.model.TranslationTone
import com.example.data.model.UiState
import com.example.data.service.SpeechAudioManager
import com.example.data.service.SpeechCaptureState
import com.example.data.service.TtsPlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "VoiceViewModel"

enum class VoiceTabMode {
    SOLO,
    CONVERSATION
}

data class VoiceUiState(
    val mode: VoiceTabMode = VoiceTabMode.SOLO,
    // Solo Voice Translator
    val soloSourceLang: String = "en",
    val soloTargetLang: String = "hi",
    val spokenTranscript: String = "",
    val soloTranslationState: UiState<TranslationResult> = UiState.Idle,
    // Conversation Mode
    val personALang: String = "hi",
    val personBLang: String = "en",
    val activeSpeaker: SpeakerSide? = null,
    val conversationTurns: List<ConversationTurn> = emptyList(),
    val isTranslatingTurn: Boolean = false,
    val conversationError: String? = null,
    val autoSpeakEnabled: Boolean = true
)

class VoiceViewModel(
    private val repository: BhashaRepository,
    val speechAudioManager: SpeechAudioManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    val speechState: StateFlow<SpeechCaptureState> = speechAudioManager.speechState
    val ttsState: StateFlow<TtsPlaybackState> = speechAudioManager.ttsState

    init {
        viewModelScope.launch {
            val prefs = repository.settingsFlow.first()
            _uiState.update {
                it.copy(
                    autoSpeakEnabled = prefs.autoSpeakVoice
                )
            }
        }
    }

    fun setMode(mode: VoiceTabMode) {
        speechAudioManager.stopListening()
        speechAudioManager.stopSpeaking()
        _uiState.update { it.copy(mode = mode, activeSpeaker = null, conversationError = null) }
    }

    fun selectSoloSource(code: String) {
        _uiState.update { it.copy(soloSourceLang = code) }
    }

    fun selectSoloTarget(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _uiState.update { it.copy(soloTargetLang = code) }
    }

    fun swapSoloLanguages() {
        _uiState.update { state ->
            val src = if (state.soloSourceLang == LanguageCatalog.AUTO_CODE) "en" else state.soloSourceLang
            state.copy(soloSourceLang = state.soloTargetLang, soloTargetLang = src)
        }
    }

    fun selectPersonALang(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _uiState.update { it.copy(personALang = code) }
    }

    fun selectPersonBLang(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _uiState.update { it.copy(personBLang = code) }
    }

    fun swapConversationLanguages() {
        _uiState.update { it.copy(personALang = it.personBLang, personBLang = it.personALang) }
    }

    fun toggleAutoSpeak() {
        val next = !_uiState.value.autoSpeakEnabled
        _uiState.update { it.copy(autoSpeakEnabled = next) }
        viewModelScope.launch {
            repository.settingsDataStore.updateAutoSpeakVoice(next)
            repository.settingsDataStore.updateAutoSpeakConversation(next)
        }
    }

    fun toggleSoloListening() {
        if (speechState.value.isListening) {
            speechAudioManager.stopListening()
            return
        }
        val sourceCode = _uiState.value.soloSourceLang
        _uiState.update { it.copy(spokenTranscript = "", soloTranslationState = UiState.Idle) }
        speechAudioManager.startListening(
            langCode = sourceCode,
            onFinalResult = { transcript ->
                _uiState.update { it.copy(spokenTranscript = transcript) }
                translateSoloTranscript(transcript)
            },
            onError = { message ->
                _uiState.update { it.copy(soloTranslationState = UiState.Error(message)) }
            }
        )
    }

    fun translateSoloTranscript(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(soloTranslationState = UiState.Loading) }
            try {
                val prefs = repository.settingsFlow.first()
                val result = repository.translateAndSave(
                    text = clean,
                    sourceLangCode = state.soloSourceLang,
                    targetLangCode = state.soloTargetLang,
                    tone = prefs.defaultTone,
                    mode = TranslationMode.VOICE,
                    preserveFormatting = false
                )
                _uiState.update { it.copy(soloTranslationState = UiState.Success(result)) }
                if (state.autoSpeakEnabled) {
                    speechAudioManager.speak(
                        text = result.translatedText,
                        langCode = result.targetLangCode,
                        itemId = "solo_${result.recordId}"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice translation timed out", e)
                _uiState.update {
                    it.copy(soloTranslationState = UiState.Error("Voice translation timed out. Tap to retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice translation failed", e)
                _uiState.update {
                    it.copy(soloTranslationState = UiState.Error(e.localizedMessage ?: "Voice translation failed."))
                }
            }
        }
    }

    fun toggleConversationMic(speaker: SpeakerSide) {
        val currentlyListening = speechState.value.isListening
        if (currentlyListening && _uiState.value.activeSpeaker == speaker) {
            speechAudioManager.stopListening()
            _uiState.update { it.copy(activeSpeaker = null) }
            return
        }

        val state = _uiState.value
        val sourceLang = if (speaker == SpeakerSide.PERSON_A) state.personALang else state.personBLang
        val targetLang = if (speaker == SpeakerSide.PERSON_A) state.personBLang else state.personALang

        _uiState.update { it.copy(activeSpeaker = speaker, conversationError = null) }

        speechAudioManager.startListening(
            langCode = sourceLang,
            onFinalResult = { transcript ->
                _uiState.update { it.copy(activeSpeaker = null) }
                translateConversationTurn(
                    speaker = speaker,
                    sourceLang = sourceLang,
                    targetLang = targetLang,
                    transcript = transcript
                )
            },
            onError = { errorMsg ->
                _uiState.update { it.copy(activeSpeaker = null, conversationError = errorMsg) }
            }
        )
    }

    fun submitTypedConversationTurn(speaker: SpeakerSide, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val state = _uiState.value
        val sourceLang = if (speaker == SpeakerSide.PERSON_A) state.personALang else state.personBLang
        val targetLang = if (speaker == SpeakerSide.PERSON_A) state.personBLang else state.personALang
        translateConversationTurn(speaker, sourceLang, targetLang, clean)
    }

    private fun translateConversationTurn(
        speaker: SpeakerSide,
        sourceLang: String,
        targetLang: String,
        transcript: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingTurn = true, conversationError = null) }
            try {
                val result = repository.translateAndSave(
                    text = transcript,
                    sourceLangCode = sourceLang,
                    targetLangCode = targetLang,
                    tone = TranslationTone.CONVERSATIONAL,
                    mode = TranslationMode.CONVERSATION,
                    preserveFormatting = false
                )
                val turn = ConversationTurn(
                    id = System.currentTimeMillis(),
                    speaker = speaker,
                    sourceLangCode = sourceLang,
                    targetLangCode = targetLang,
                    originalText = transcript,
                    translatedText = result.translatedText,
                    transliteration = result.transliteration
                )
                _uiState.update {
                    it.copy(
                        conversationTurns = it.conversationTurns + turn,
                        isTranslatingTurn = false
                    )
                }
                if (_uiState.value.autoSpeakEnabled) {
                    speechAudioManager.speak(
                        text = turn.translatedText,
                        langCode = turn.targetLangCode,
                        itemId = "conv_${turn.id}"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Conversation translation timed out", e)
                _uiState.update {
                    it.copy(
                        isTranslatingTurn = false,
                        conversationError = "Translation timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Conversation translation failed", e)
                _uiState.update {
                    it.copy(
                        isTranslatingTurn = false,
                        conversationError = e.localizedMessage ?: "Could not translate message."
                    )
                }
            }
        }
    }

    fun clearConversation() {
        speechAudioManager.stopSpeaking()
        speechAudioManager.stopListening()
        _uiState.update {
            it.copy(
                conversationTurns = emptyList(),
                activeSpeaker = null,
                conversationError = null
            )
        }
    }

    fun toggleSpeak(text: String, langCode: String, itemId: String) {
        speechAudioManager.togglePlayPause(text, langCode, itemId)
    }

    fun stopSpeaking() {
        speechAudioManager.stopSpeaking()
    }

    override fun onCleared() {
        super.onCleared()
        speechAudioManager.stopListening()
    }
}
