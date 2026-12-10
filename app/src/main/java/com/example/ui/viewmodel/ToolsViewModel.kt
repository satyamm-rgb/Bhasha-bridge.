package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BhashaRepository
import com.example.data.local.LearningProgressEntity
import com.example.data.model.DictionaryEntry
import com.example.data.model.LanguageCatalog
import com.example.data.model.LearningItem
import com.example.data.model.QuizQuestion
import com.example.data.model.UiState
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

private const val TAG = "ToolsViewModel"

enum class LearningTab(val label: String) {
    VOCABULARY("Vocabulary"),
    PHRASES("Common Phrases"),
    QUIZ("Practice Quiz")
}

data class DictionaryUiState(
    val query: String = "",
    val sourceLangCode: String = LanguageCatalog.AUTO_CODE,
    val targetLangCode: String = "en",
    val lookupState: UiState<DictionaryEntry> = UiState.Idle,
    val recentSearches: List<String> = listOf("Namaste", "Serendipity", "Gratitude", "Wanderlust")
)

data class LearningUiState(
    val selectedTab: LearningTab = LearningTab.VOCABULARY,
    val targetLangCode: String = "hi",
    val selectedTopic: String = "Daily Essentials",
    val vocabState: UiState<List<LearningItem>> = UiState.Idle,
    val phrasesState: UiState<List<LearningItem>> = UiState.Idle,
    val quizState: UiState<List<QuizQuestion>> = UiState.Idle,
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val correctCount: Int = 0,
    val isQuizFinished: Boolean = false
)

class ToolsViewModel(
    private val repository: BhashaRepository,
    val speechAudioManager: SpeechAudioManager
) : ViewModel() {

    val topics = listOf(
        "Daily Essentials",
        "Greetings & Politeness",
        "Travel & Directions",
        "Food & Dining",
        "Numbers & Time",
        "Work & Conversation"
    )

    private val _dictionaryState = MutableStateFlow(DictionaryUiState())
    val dictionaryState: StateFlow<DictionaryUiState> = _dictionaryState.asStateFlow()

    private val _learningState = MutableStateFlow(LearningUiState())
    val learningState: StateFlow<LearningUiState> = _learningState.asStateFlow()

    val learningProgressList: StateFlow<List<LearningProgressEntity>> = repository.learningProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ttsState: StateFlow<TtsPlaybackState> = speechAudioManager.ttsState

    init {
        viewModelScope.launch {
            val prefs = repository.settingsFlow.first()
            val lang = prefs.learningTargetLang.takeIf { it != LanguageCatalog.AUTO_CODE } ?: "hi"
            _learningState.update { it.copy(targetLangCode = lang) }
        }
    }

    // --- Dictionary ---
    fun onDictionaryQueryChanged(q: String) {
        _dictionaryState.update { it.copy(query = q) }
    }

    fun selectDictionarySource(code: String) {
        _dictionaryState.update { it.copy(sourceLangCode = code) }
    }

    fun selectDictionaryTarget(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _dictionaryState.update { it.copy(targetLangCode = code) }
    }

    fun lookupWord(overrideWord: String? = null) {
        val word = (overrideWord ?: _dictionaryState.value.query).trim()
        if (word.isEmpty()) {
            _dictionaryState.update {
                it.copy(lookupState = UiState.Error("Type a word to search the AI Dictionary."))
            }
            return
        }
        _dictionaryState.update {
            it.copy(
                query = word,
                lookupState = UiState.Loading,
                recentSearches = (listOf(word) + it.recentSearches.filterNot { r -> r.equals(word, true) }).take(6)
            )
        }
        viewModelScope.launch {
            try {
                val state = _dictionaryState.value
                val entry = repository.lookupDictionary(
                    word = word,
                    sourceLangCode = state.sourceLangCode,
                    targetLangCode = state.targetLangCode
                )
                _dictionaryState.update { it.copy(lookupState = UiState.Success(entry)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Dictionary lookup timed out", e)
                _dictionaryState.update {
                    it.copy(lookupState = UiState.Error("Dictionary lookup timed out. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dictionary lookup failed", e)
                _dictionaryState.update {
                    it.copy(lookupState = UiState.Error(e.localizedMessage ?: "Unable to fetch dictionary entry."))
                }
            }
        }
    }

    // --- Learning Mode ---
    fun selectLearningTab(tab: LearningTab) {
        _learningState.update { it.copy(selectedTab = tab) }
        when (tab) {
            LearningTab.VOCABULARY -> {
                if (_learningState.value.vocabState is UiState.Idle) loadVocabulary()
            }
            LearningTab.PHRASES -> {
                if (_learningState.value.phrasesState is UiState.Idle) loadCommonPhrases()
            }
            LearningTab.QUIZ -> {
                if (_learningState.value.quizState is UiState.Idle) startNewQuiz()
            }
        }
    }

    fun selectLearningLanguage(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _learningState.update {
            it.copy(
                targetLangCode = code,
                vocabState = UiState.Idle,
                phrasesState = UiState.Idle,
                quizState = UiState.Idle,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctCount = 0,
                isQuizFinished = false
            )
        }
        viewModelScope.launch { repository.settingsDataStore.updateLearningTargetLang(code) }
        refreshActiveLearningTab()
    }

    fun selectLearningTopic(topic: String) {
        _learningState.update {
            it.copy(
                selectedTopic = topic,
                vocabState = UiState.Idle,
                phrasesState = UiState.Idle,
                quizState = UiState.Idle,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                correctCount = 0,
                isQuizFinished = false
            )
        }
        refreshActiveLearningTab()
    }

    fun ensureInitialLearningLoaded() {
        val state = _learningState.value
        if (state.selectedTab == LearningTab.VOCABULARY && state.vocabState is UiState.Idle) {
            loadVocabulary()
        }
    }

    private fun refreshActiveLearningTab() {
        when (_learningState.value.selectedTab) {
            LearningTab.VOCABULARY -> loadVocabulary()
            LearningTab.PHRASES -> loadCommonPhrases()
            LearningTab.QUIZ -> startNewQuiz()
        }
    }

    fun loadVocabulary() {
        val state = _learningState.value
        viewModelScope.launch {
            _learningState.update { it.copy(vocabState = UiState.Loading) }
            try {
                val items = repository.generateLessonItems(state.targetLangCode, state.selectedTopic, isPhrases = false)
                _learningState.update { it.copy(vocabState = UiState.Success(items)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load vocabulary", e)
                _learningState.update {
                    it.copy(vocabState = UiState.Error(e.localizedMessage ?: "Failed to load vocabulary."))
                }
            }
        }
    }

    fun loadCommonPhrases() {
        val state = _learningState.value
        viewModelScope.launch {
            _learningState.update { it.copy(phrasesState = UiState.Loading) }
            try {
                val items = repository.generateLessonItems(state.targetLangCode, state.selectedTopic, isPhrases = true)
                _learningState.update { it.copy(phrasesState = UiState.Success(items)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load common phrases", e)
                _learningState.update {
                    it.copy(phrasesState = UiState.Error(e.localizedMessage ?: "Failed to load phrases."))
                }
            }
        }
    }

    fun startNewQuiz() {
        val state = _learningState.value
        viewModelScope.launch {
            _learningState.update {
                it.copy(
                    quizState = UiState.Loading,
                    currentQuestionIndex = 0,
                    selectedOptionIndex = null,
                    correctCount = 0,
                    isQuizFinished = false
                )
            }
            try {
                val questions = repository.generateQuiz(state.targetLangCode, state.selectedTopic)
                if (questions.isEmpty()) {
                    _learningState.update { it.copy(quizState = UiState.Error("No quiz questions generated. Try again.")) }
                } else {
                    _learningState.update { it.copy(quizState = UiState.Success(questions)) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate quiz", e)
                _learningState.update {
                    it.copy(quizState = UiState.Error(e.localizedMessage ?: "Failed to generate quiz."))
                }
            }
        }
    }

    fun selectQuizAnswer(optionIndex: Int) {
        val state = _learningState.value
        if (state.selectedOptionIndex != null) return
        val questions = (state.quizState as? UiState.Success)?.data ?: return
        val currentQ = questions.getOrNull(state.currentQuestionIndex) ?: return
        val isCorrect = optionIndex == currentQ.correctIndex
        _learningState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount
            )
        }
    }

    fun nextQuizQuestion() {
        val state = _learningState.value
        val questions = (state.quizState as? UiState.Success)?.data ?: return
        if (state.currentQuestionIndex + 1 < questions.size) {
            _learningState.update {
                it.copy(
                    currentQuestionIndex = it.currentQuestionIndex + 1,
                    selectedOptionIndex = null
                )
            }
        } else {
            _learningState.update { it.copy(isQuizFinished = true) }
            viewModelScope.launch {
                repository.recordQuizCompletion(
                    languageCode = state.targetLangCode,
                    correctCount = state.correctCount,
                    totalCount = questions.size
                )
            }
        }
    }

    fun saveLearningItemOffline(item: LearningItem) {
        val lang = _learningState.value.targetLangCode
        viewModelScope.launch {
            repository.saveToPhrasebook(
                category = "Essentials",
                sourceLangCode = "en",
                targetLangCode = lang,
                originalPhrase = item.meaning,
                translatedPhrase = item.term,
                pronunciation = item.phonetic
            )
        }
    }

    fun toggleSpeak(text: String, langCode: String, itemId: String) {
        speechAudioManager.togglePlayPause(text, langCode, itemId)
    }
}
