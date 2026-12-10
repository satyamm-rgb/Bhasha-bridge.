package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BhashaRepository
import com.example.data.model.CameraTranslationResult
import com.example.data.model.LanguageCatalog
import com.example.data.model.OcrMode
import com.example.data.model.UiState
import com.example.data.service.SpeechAudioManager
import com.example.data.service.TtsPlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CameraViewModel"

data class CameraUiState(
    val targetLangCode: String = "en",
    val ocrMode: OcrMode = OcrMode.HYBRID,
    val capturedBitmap: Bitmap? = null,
    val scanState: UiState<CameraTranslationResult> = UiState.Idle,
    val snackbarMessage: String? = null
)

class CameraViewModel(
    private val repository: BhashaRepository,
    val speechAudioManager: SpeechAudioManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    val ttsState: StateFlow<TtsPlaybackState> = speechAudioManager.ttsState

    init {
        viewModelScope.launch {
            val prefs = repository.settingsFlow.first()
            _uiState.update { it.copy(targetLangCode = prefs.defaultTargetLang) }
        }
    }

    fun selectTargetLanguage(code: String) {
        if (code == LanguageCatalog.AUTO_CODE) return
        _uiState.update { it.copy(targetLangCode = code) }
        val existingBitmap = _uiState.value.capturedBitmap
        if (existingBitmap != null && _uiState.value.scanState is UiState.Success) {
            processBitmap(existingBitmap)
        }
    }

    fun selectOcrMode(mode: OcrMode) {
        _uiState.update { it.copy(ocrMode = mode) }
    }

    fun processImageUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(scanState = UiState.Loading) }
            try {
                val bitmap = repository.loadScaledBitmap(context, uri)
                _uiState.update { it.copy(capturedBitmap = bitmap) }
                runScan(bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load selected image", e)
                _uiState.update {
                    it.copy(scanState = UiState.Error(e.localizedMessage ?: "Unable to read the selected image."))
                }
            }
        }
    }

    fun processBitmap(bitmap: Bitmap) {
        _uiState.update { it.copy(capturedBitmap = bitmap) }
        viewModelScope.launch {
            runScan(bitmap)
        }
    }

    private suspend fun runScan(bitmap: Bitmap) {
        _uiState.update { it.copy(scanState = UiState.Loading) }
        try {
            val prefs = repository.settingsFlow.first()
            val state = _uiState.value
            val result = repository.scanAndTranslateBitmap(
                bitmap = bitmap,
                targetLangCode = state.targetLangCode,
                ocrMode = state.ocrMode,
                tone = prefs.defaultTone
            )
            _uiState.update { it.copy(scanState = UiState.Success(result)) }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Camera OCR timed out", e)
            _uiState.update {
                it.copy(scanState = UiState.Error("OCR & translation timed out. Please try again."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Camera OCR failed", e)
            _uiState.update {
                it.copy(scanState = UiState.Error(e.localizedMessage ?: "Failed to extract or translate text."))
            }
        }
    }

    fun retryLastScan() {
        val bmp = _uiState.value.capturedBitmap ?: return
        processBitmap(bmp)
    }

    fun resetScan() {
        speechAudioManager.stopSpeaking()
        _uiState.update { it.copy(capturedBitmap = null, scanState = UiState.Idle) }
    }

    fun saveScanToPhrasebook() {
        val result = (_uiState.value.scanState as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.saveToPhrasebook(
                category = "Travel",
                sourceLangCode = result.detectedLangCode,
                targetLangCode = result.targetLangCode,
                originalPhrase = result.extractedText,
                translatedPhrase = result.translatedText,
                pronunciation = result.transliteration
            )
            _uiState.update { it.copy(snackbarMessage = "Saved scanned text to Offline Phrasebook") }
        }
    }

    fun toggleSpeak(text: String, langCode: String, itemId: String) {
        speechAudioManager.togglePlayPause(text, langCode, itemId)
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
