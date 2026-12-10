package com.example.data.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.LanguageCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "SpeechAudioManager"

data class TtsPlaybackState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val activeText: String = "",
    val activeLangCode: String = "en",
    val activeItemId: String = ""
)

data class SpeechCaptureState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsNormalized: Float = 0f,
    val errorMessage: String? = null
)

class SpeechAudioManager(private val context: Context) {

    private val _ttsState = MutableStateFlow(TtsPlaybackState())
    val ttsState: StateFlow<TtsPlaybackState> = _ttsState.asStateFlow()

    private val _speechState = MutableStateFlow(SpeechCaptureState())
    val speechState: StateFlow<SpeechCaptureState> = _speechState.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRate: Float = 1.0f
    private var speechPitch: Float = 1.0f

    private var pausedRemainingText: String = ""
    private var currentCharOffset: Int = 0
    private var currentSpokenSource: String = ""

    private var recognizer: SpeechRecognizer? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _ttsState.value = _ttsState.value.copy(
                            isSpeaking = true,
                            isPaused = false
                        )
                    }

                    override fun onDone(utteranceId: String?) {
                        pausedRemainingText = ""
                        currentCharOffset = 0
                        _ttsState.value = _ttsState.value.copy(
                            isSpeaking = false,
                            isPaused = false,
                            activeItemId = ""
                        )
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _ttsState.value = _ttsState.value.copy(
                            isSpeaking = false,
                            isPaused = false,
                            activeItemId = ""
                        )
                    }

                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        currentCharOffset = start
                    }
                })
                _ttsState.value = _ttsState.value.copy(isReady = true)
            } else {
                Log.w(TAG, "TextToSpeech initialization failed with status=$status")
            }
        }
    }

    fun updateSpeechParams(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.5f, 2.0f)
        speechPitch = pitch.coerceIn(0.5f, 2.0f)
        tts?.setSpeechRate(speechRate)
        tts?.setPitch(speechPitch)
    }

    fun speak(
        text: String,
        langCode: String,
        itemId: String = text.hashCode().toString()
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts ?: return

        val lang = LanguageCatalog.findByCode(langCode)
        val locale = Locale.forLanguageTag(lang.bcp47Locale)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag(lang.code))
        }
        engine.setSpeechRate(speechRate)
        engine.setPitch(speechPitch)

        currentSpokenSource = clean
        currentCharOffset = 0
        pausedRemainingText = ""

        _ttsState.value = _ttsState.value.copy(
            isSpeaking = true,
            isPaused = false,
            activeText = clean,
            activeLangCode = langCode,
            activeItemId = itemId
        )

        val utteranceId = UUID.randomUUID().toString()
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun togglePlayPause(text: String, langCode: String, itemId: String = text.hashCode().toString()) {
        val state = _ttsState.value
        when {
            state.isSpeaking && state.activeItemId == itemId -> pauseSpeaking()
            state.isPaused && state.activeItemId == itemId -> resumeSpeaking()
            else -> speak(text, langCode, itemId)
        }
    }

    fun pauseSpeaking() {
        val state = _ttsState.value
        if (!state.isSpeaking) return
        val remaining = if (currentCharOffset in 1 until currentSpokenSource.length) {
            currentSpokenSource.substring(currentCharOffset).trim()
        } else {
            currentSpokenSource
        }
        pausedRemainingText = remaining.ifEmpty { currentSpokenSource }
        tts?.stop()
        _ttsState.value = state.copy(isSpeaking = false, isPaused = true)
    }

    fun resumeSpeaking() {
        val state = _ttsState.value
        if (!state.isPaused) return
        val textToResume = pausedRemainingText.ifBlank { state.activeText }
        if (textToResume.isBlank()) return
        speak(textToResume, state.activeLangCode, state.activeItemId)
    }

    fun stopSpeaking() {
        pausedRemainingText = ""
        currentCharOffset = 0
        tts?.stop()
        _ttsState.value = _ttsState.value.copy(
            isSpeaking = false,
            isPaused = false,
            activeItemId = ""
        )
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        langCode: String,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopSpeaking()
        stopListening()

        if (!isSpeechRecognitionAvailable()) {
            val msg = "Speech recognition service is not available on this device. You can type directly or install Google Speech Services."
            _speechState.value = SpeechCaptureState(errorMessage = msg)
            onError(msg)
            return
        }

        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _speechState.value = SpeechCaptureState(isListening = true)
            }

            override fun onBeginningOfSpeech() {
                _speechState.value = _speechState.value.copy(isListening = true, errorMessage = null)
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                _speechState.value = _speechState.value.copy(rmsNormalized = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _speechState.value = _speechState.value.copy(isListening = false, rmsNormalized = 0f)
            }

            override fun onError(error: Int) {
                val message = mapSpeechError(error)
                _speechState.value = SpeechCaptureState(isListening = false, errorMessage = message)
                onError(message)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                _speechState.value = SpeechCaptureState(
                    isListening = false,
                    partialText = transcript
                )
                if (transcript.isNotEmpty()) {
                    onFinalResult(transcript)
                } else {
                    onError("No speech detected. Please speak clearly and try again.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    _speechState.value = _speechState.value.copy(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            if (langCode != LanguageCatalog.AUTO_CODE) {
                val localeTag = LanguageCatalog.findByCode(langCode).bcp47Locale
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            }
        }

        try {
            _speechState.value = SpeechCaptureState(isListening = true)
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            val msg = "Unable to start microphone listening: ${e.localizedMessage ?: "unknown error"}"
            _speechState.value = SpeechCaptureState(isListening = false, errorMessage = msg)
            onError(msg)
        }
    }

    fun stopListening() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        }
        recognizer = null
        _speechState.value = _speechState.value.copy(isListening = false, rmsNormalized = 0f)
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
    }

    private fun mapSpeechError(errorCode: Int): String = when (errorCode) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check microphone access."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Network issue during speech recognition. Check your connection."
        SpeechRecognizer.ERROR_NO_MATCH -> "Could not understand that. Try speaking a bit closer to the mic."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Tap again in a moment."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the mic and start speaking."
        else -> "Voice input stopped (code $errorCode). Please try again."
    }
}
