package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ConversationTurn
import com.example.data.model.LanguageCatalog
import com.example.data.model.SpeakerSide
import com.example.data.model.UiState
import com.example.data.service.SpeechCaptureState
import com.example.data.service.TtsPlaybackState
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.components.shareTranslationText
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BrandHeroGradient
import com.example.ui.theme.PersonAGradient
import com.example.ui.theme.PersonBGradient
import com.example.ui.viewmodel.VoiceTabMode
import com.example.ui.viewmodel.VoiceUiState
import com.example.ui.viewmodel.VoiceViewModel

@Composable
fun VoiceScreen(
    viewModel: VoiceViewModel,
    initialMode: VoiceTabMode? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var permissionDeniedMessage by remember { mutableStateOf<String?>(null) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMessage = null
            pendingMicAction?.invoke()
            pendingMicAction = null
        } else {
            permissionDeniedMessage =
                "Microphone permission is needed to listen and translate your voice. Please allow microphone access to continue."
            pendingMicAction = null
        }
    }

    fun runWithMicPermission(action: () -> Unit) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            permissionDeniedMessage = null
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(initialMode) {
        if (initialMode != null) {
            viewModel.setMode(initialMode)
        }
    }

    var pickerTarget by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Mode Switcher: Solo Voice vs Two-Person Conversation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_mode_switcher")
                ) {
                    SegmentedButton(
                        selected = uiState.mode == VoiceTabMode.SOLO,
                        onClick = { viewModel.setMode(VoiceTabMode.SOLO) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("mode_solo_voice_button")
                    ) {
                        Text("Voice")
                    }
                    SegmentedButton(
                        selected = uiState.mode == VoiceTabMode.CONVERSATION,
                        onClick = { viewModel.setMode(VoiceTabMode.CONVERSATION) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                Icons.Rounded.Forum,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("mode_conversation_button")
                    ) {
                        Text("Conversation")
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { viewModel.toggleAutoSpeak() },
                    modifier = Modifier.testTag("toggle_auto_speak_button")
                ) {
                    Icon(
                        imageVector = if (uiState.autoSpeakEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = if (uiState.autoSpeakEnabled) {
                            "Auto-speak enabled"
                        } else {
                            "Auto-speak muted"
                        },
                        tint = if (uiState.autoSpeakEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            if (permissionDeniedMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                ErrorBannerCard(message = permissionDeniedMessage!!)
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (uiState.mode) {
                VoiceTabMode.SOLO -> SoloVoiceContent(
                    uiState = uiState,
                    speechState = speechState,
                    ttsState = ttsState,
                    onPickSource = { pickerTarget = "solo_src" },
                    onPickTarget = { pickerTarget = "solo_tgt" },
                    onSwap = viewModel::swapSoloLanguages,
                    onMicClick = { runWithMicPermission { viewModel.toggleSoloListening() } },
                    onRetryTranslate = { viewModel.translateSoloTranscript(uiState.spokenTranscript) },
                    onToggleSpeak = viewModel::toggleSpeak,
                    onStopSpeak = viewModel::stopSpeaking
                )

                VoiceTabMode.CONVERSATION -> ConversationModeContent(
                    uiState = uiState,
                    speechState = speechState,
                    ttsState = ttsState,
                    onPickPersonA = { pickerTarget = "conv_a" },
                    onPickPersonB = { pickerTarget = "conv_b" },
                    onSwap = viewModel::swapConversationLanguages,
                    onMicClick = { speaker ->
                        runWithMicPermission { viewModel.toggleConversationMic(speaker) }
                    },
                    onClearConversation = viewModel::clearConversation,
                    onToggleSpeak = viewModel::toggleSpeak
                )
            }
        }
    }

    pickerTarget?.let { target ->
        val (title, currentCode, allowAuto) = when (target) {
            "solo_src" -> Triple("Spoken Language", uiState.soloSourceLang, true)
            "solo_tgt" -> Triple("Translate To", uiState.soloTargetLang, false)
            "conv_a" -> Triple("Person A Language", uiState.personALang, false)
            else -> Triple("Person B Language", uiState.personBLang, false)
        }
        LanguagePickerSheet(
            title = title,
            selectedCode = currentCode,
            includeAutoDetect = allowAuto,
            onLanguageSelected = { lang ->
                when (target) {
                    "solo_src" -> viewModel.selectSoloSource(lang.code)
                    "solo_tgt" -> viewModel.selectSoloTarget(lang.code)
                    "conv_a" -> viewModel.selectPersonALang(lang.code)
                    "conv_b" -> viewModel.selectPersonBLang(lang.code)
                }
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@Composable
private fun SoloVoiceContent(
    uiState: VoiceUiState,
    speechState: SpeechCaptureState,
    ttsState: TtsPlaybackState,
    onPickSource: () -> Unit,
    onPickTarget: () -> Unit,
    onSwap: () -> Unit,
    onMicClick: () -> Unit,
    onRetryTranslate: () -> Unit,
    onToggleSpeak: (String, String, String) -> Unit,
    onStopSpeak: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LanguageSelectorBar(
            sourceLangCode = uiState.soloSourceLang,
            targetLangCode = uiState.soloTargetLang,
            onSourceClick = onPickSource,
            onTargetClick = onPickTarget,
            onSwapClick = onSwap
        )

        // Acoustic Mic Hero Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(
                1.dp,
                if (speechState.isListening) AccentRose.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 26.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (speechState.isListening) {
                        AccentRose.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    }
                ) {
                    Text(
                        text = when {
                            speechState.isListening -> "Listening… Speak naturally"
                            uiState.soloTranslationState is UiState.Loading -> "Translating spoken sentence…"
                            else -> "Tap microphone to speak"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (speechState.isListening) AccentRose else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                PulsingMicButton(
                    isListening = speechState.isListening,
                    rmsLevel = speechState.rmsNormalized,
                    onClick = onMicClick,
                    modifier = Modifier.testTag("solo_voice_mic_button")
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Live Audio Bars
                AudioWaveformRow(
                    isListening = speechState.isListening,
                    rmsLevel = speechState.rmsNormalized
                )

                val displaySpoken = when {
                    speechState.isListening && speechState.partialText.isNotBlank() -> speechState.partialText
                    uiState.spokenTranscript.isNotBlank() -> uiState.spokenTranscript
                    else -> ""
                }

                if (displaySpoken.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "You said",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = displaySpoken,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Translation Output Card with Play / Pause / Stop Audio Controls
        when (val resultState = uiState.soloTranslationState) {
            UiState.Idle -> Unit
            UiState.Loading -> ShimmerLoadingCard(label = "Translating speech…")
            is UiState.Error -> ErrorBannerCard(
                message = resultState.message,
                onRetry = if (uiState.spokenTranscript.isNotBlank()) onRetryTranslate else null
            )
            is UiState.Success -> {
                val res = resultState.data
                val itemId = "solo_${res.recordId}"
                val isSpeakingThis = ttsState.isSpeaking && ttsState.activeItemId == itemId
                val isPausedThis = ttsState.isPaused && ttsState.activeItemId == itemId
                val targetLang = LanguageCatalog.findByCode(res.targetLangCode)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_translation_result_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "${res.detectedLangName} → ${targetLang.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = res.translatedText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (res.transliteration.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = res.transliteration,
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onToggleSpeak(res.translatedText, res.targetLangCode, itemId)
                                        }
                                        .testTag("voice_play_pause_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeakingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isSpeakingThis) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = when {
                                                isSpeakingThis -> "Pause"
                                                isPausedThis -> "Resume"
                                                else -> "Play Audio"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                                if (isSpeakingThis || isPausedThis) {
                                    IconButton(
                                        onClick = onStopSpeak,
                                        modifier = Modifier.testTag("voice_stop_audio_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Stop,
                                            contentDescription = "Stop playback",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(res.translatedText))
                                }) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    shareTranslationText(
                                        context,
                                        res.sourceText,
                                        res.translatedText,
                                        targetLang.name
                                    )
                                }) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = "Share",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ConversationModeContent(
    uiState: VoiceUiState,
    speechState: SpeechCaptureState,
    ttsState: TtsPlaybackState,
    onPickPersonA: () -> Unit,
    onPickPersonB: () -> Unit,
    onSwap: () -> Unit,
    onMicClick: (SpeakerSide) -> Unit,
    onClearConversation: () -> Unit,
    onToggleSpeak: (String, String, String) -> Unit
) {
    val langA = LanguageCatalog.findByCode(uiState.personALang)
    val langB = LanguageCatalog.findByCode(uiState.personBLang)
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.conversationTurns.size) {
        if (uiState.conversationTurns.isNotEmpty()) {
            listState.animateScrollToItem(uiState.conversationTurns.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Conversation Language Header + Clear Action
        LanguageSelectorBar(
            sourceLangCode = uiState.personALang,
            targetLangCode = uiState.personBLang,
            onSourceClick = onPickPersonA,
            onTargetClick = onPickPersonB,
            onSwapClick = onSwap,
            allowAutoLabel = false
        )

        if (uiState.conversationTurns.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onClearConversation,
                    modifier = Modifier.testTag("clear_conversation_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Conversation")
                }
            }
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (uiState.conversationError != null) {
            ErrorBannerCard(message = uiState.conversationError)
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Scrollable Dialogue Stream
        Box(modifier = Modifier.weight(1f)) {
            if (uiState.conversationTurns.isEmpty() && !uiState.isTranslatingTurn && !speechState.isListening) {
                EmptyIllustrationCard(
                    title = "Two-Person Live Bridge",
                    subtitle = "Person A speaks ${langA.name} and Person B receives instant ${langB.name} text & audio—and vice versa. Tap either mic below to start.",
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(uiState.conversationTurns, key = { it.id }) { turn ->
                        ConversationBubble(
                            turn = turn,
                            ttsState = ttsState,
                            onListen = {
                                onToggleSpeak(turn.translatedText, turn.targetLangCode, "conv_${turn.id}")
                            }
                        )
                    }
                    if (speechState.isListening && speechState.partialText.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Listening: ${speechState.partialText}…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    if (uiState.isTranslatingTurn) {
                        item {
                            ShimmerLoadingCard(label = "Translating conversation turn…")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dual Speaker Microphone Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isAListening = speechState.isListening && uiState.activeSpeaker == SpeakerSide.PERSON_A
            val isBListening = speechState.isListening && uiState.activeSpeaker == SpeakerSide.PERSON_B

            ConversationSpeakerButton(
                speakerLabel = "Person A",
                languageLabel = langA.name,
                isListening = isAListening,
                gradient = PersonAGradient,
                onClick = { onMicClick(SpeakerSide.PERSON_A) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("conversation_mic_person_a")
            )

            ConversationSpeakerButton(
                speakerLabel = "Person B",
                languageLabel = langB.name,
                isListening = isBListening,
                gradient = PersonBGradient,
                onClick = { onMicClick(SpeakerSide.PERSON_B) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("conversation_mic_person_b")
            )
        }
    }
}

@Composable
private fun ConversationSpeakerButton(
    speakerLabel: String,
    languageLabel: String,
    isListening: Boolean,
    gradient: androidx.compose.ui.graphics.Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isListening) androidx.compose.ui.graphics.SolidColor(AccentRose) else gradient
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "$speakerLabel microphone",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isListening) "Listening…" else speakerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = languageLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationBubble(
    turn: ConversationTurn,
    ttsState: TtsPlaybackState,
    onListen: () -> Unit
) {
    val isA = turn.speaker == SpeakerSide.PERSON_A
    val srcLang = LanguageCatalog.findByCode(turn.sourceLangCode)
    val tgtLang = LanguageCatalog.findByCode(turn.targetLangCode)
    val itemId = "conv_${turn.id}"
    val isSpeaking = ttsState.isSpeaking && ttsState.activeItemId == itemId

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isA) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isA) 6.dp else 20.dp,
                bottomEnd = if (isA) 20.dp else 6.dp
            ),
            color = if (isA) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            },
            border = BorderStroke(
                1.dp,
                if (isA) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${if (isA) "Person A" else "Person B"} • ${srcLang.name} → ${tgtLang.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    IconButton(
                        onClick = onListen,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Play message audio",
                            tint = if (isA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = turn.originalText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = turn.translatedText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (turn.transliteration.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = turn.transliteration,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PulsingMicButton(
    isListening: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(contentAlignment = Alignment.Center) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(pulseScale + rmsLevel * 0.14f)
                    .clip(CircleShape)
                    .background(AccentRose.copy(alpha = 0.18f))
            )
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(1f + rmsLevel * 0.15f)
                    .clip(CircleShape)
                    .background(AccentRose.copy(alpha = 0.28f))
            )
        }
        Box(
            modifier = modifier
                .size(82.dp)
                .clip(CircleShape)
                .background(
                    if (isListening) androidx.compose.ui.graphics.SolidColor(AccentRose)
                    else BrandHeroGradient
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isListening) "Stop listening" else "Start voice translation",
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
private fun AudioWaveformRow(
    isListening: Boolean,
    rmsLevel: Float
) {
    val weights = listOf(0.4f, 0.7f, 1.0f, 0.85f, 0.55f, 0.95f, 0.65f, 0.45f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(34.dp)
    ) {
        weights.forEach { w ->
            val targetHeight = if (isListening) {
                (8f + 24f * w * rmsLevel.coerceAtLeast(0.25f)).dp
            } else {
                6.dp
            }
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(targetHeight)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isListening) AccentRose
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}
