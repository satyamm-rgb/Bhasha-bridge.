package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BhashaRepository
import com.example.data.local.PhrasebookEntity
import com.example.data.local.TranslationRecordEntity
import com.example.data.service.SpeechAudioManager
import com.example.data.service.TtsPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryTab(val label: String) {
    HISTORY("History"),
    FAVORITES("Favorites"),
    PHRASEBOOK("Phrasebook")
}

class HistoryViewModel(
    private val repository: BhashaRepository,
    val speechAudioManager: SpeechAudioManager
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(LibraryTab.HISTORY)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPhraseCategory = MutableStateFlow("All")
    val selectedPhraseCategory: StateFlow<String> = _selectedPhraseCategory.asStateFlow()

    private val _selectedFavoriteTag = MutableStateFlow("All")
    val selectedFavoriteTag: StateFlow<String> = _selectedFavoriteTag.asStateFlow()

    val ttsState: StateFlow<TtsPlaybackState> = speechAudioManager.ttsState

    val filteredHistory: StateFlow<List<TranslationRecordEntity>> = combine(
        repository.allHistory,
        _searchQuery
    ) { records, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) records else records.filter {
            it.sourceText.lowercase().contains(q) ||
                it.translatedText.lowercase().contains(q) ||
                it.detectedLangName.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredFavorites: StateFlow<List<TranslationRecordEntity>> = combine(
        repository.favorites,
        _searchQuery,
        _selectedFavoriteTag
    ) { records, query, tag ->
        val q = query.trim().lowercase()
        records.filter { rec ->
            val matchesTag = tag == "All" || rec.favoriteTag.equals(tag, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                rec.sourceText.lowercase().contains(q) ||
                rec.translatedText.lowercase().contains(q)
            matchesTag && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredPhrasebook: StateFlow<List<PhrasebookEntity>> = combine(
        repository.phrasebookEntries,
        _searchQuery,
        _selectedPhraseCategory
    ) { entries, query, category ->
        val q = query.trim().lowercase()
        entries.filter { item ->
            val matchesCat = category == "All" || item.category.equals(category, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                item.originalPhrase.lowercase().contains(q) ||
                item.translatedPhrase.lowercase().contains(q) ||
                item.pronunciation.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensurePhrasebookSeeded()
        }
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun onSearchChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectPhraseCategory(category: String) {
        _selectedPhraseCategory.value = category
    }

    fun selectFavoriteTag(tag: String) {
        _selectedFavoriteTag.value = tag
    }

    fun toggleFavorite(record: TranslationRecordEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(record.id, !record.isFavorite)
        }
    }

    fun updateFavoriteTag(recordId: Long, tag: String) {
        viewModelScope.launch {
            repository.updateFavoriteTag(recordId, tag)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }

    fun addCustomPhrase(
        category: String,
        sourceLangCode: String,
        targetLangCode: String,
        original: String,
        translated: String,
        pronunciation: String
    ) {
        if (original.isBlank() || translated.isBlank()) return
        viewModelScope.launch {
            repository.saveToPhrasebook(
                category = category,
                sourceLangCode = sourceLangCode,
                targetLangCode = targetLangCode,
                originalPhrase = original,
                translatedPhrase = translated,
                pronunciation = pronunciation
            )
        }
    }

    fun deletePhrasebookEntry(id: Long) {
        viewModelScope.launch {
            repository.deletePhrasebookEntry(id)
        }
    }

    fun toggleSpeak(text: String, langCode: String, itemId: String) {
        speechAudioManager.togglePlayPause(text, langCode, itemId)
    }
}
