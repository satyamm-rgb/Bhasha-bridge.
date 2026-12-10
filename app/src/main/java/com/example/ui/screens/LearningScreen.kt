package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LanguageCatalog
import com.example.data.model.LearningItem
import com.example.data.model.QuizQuestion
import com.example.data.model.UiState
import com.example.data.service.TtsPlaybackState
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguageChipButton
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.BrandHeroGradient
import com.example.ui.viewmodel.LearningTab
import com.example.ui.viewmodel.LearningUiState
import com.example.ui.viewmodel.ToolsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningScreen(
    viewModel: ToolsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.learningState.collectAsStateWithLifecycle()
    val progressList by viewModel.learningProgressList.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showLanguagePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.ensureInitialLearningLoaded()
    }

    val targetLang = LanguageCatalog.findByCode(state.targetLangCode)
    val langProgress = progressList.firstOrNull { it.languageCode == state.targetLangCode }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Learning Mode") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("learning_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    LanguageChipButton(
                        label = targetLang.name,
                        subLabel = "Learning",
                        isAuto = false,
                        onClick = { showLanguagePicker = true },
                        modifier = Modifier.testTag("learning_language_button")
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Progress Summary Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(BrandHeroGradient)
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Practice ${targetLang.name}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "${langProgress?.quizzesCompleted ?: 0} quizzes • Best score ${langProgress?.bestScorePercent ?: 0}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${langProgress?.streakCount ?: 0}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Mode Switcher: Vocabulary | Common Phrases | Practice Quiz
                item {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("learning_tab_switcher")
                    ) {
                        LearningTab.entries.forEachIndexed { index, tab ->
                            SegmentedButton(
                                selected = state.selectedTab == tab,
                                onClick = { viewModel.selectLearningTab(tab) },
                                shape = SegmentedButtonDefaults.itemShape(index, LearningTab.entries.size),
                                modifier = Modifier.testTag("learning_tab_${tab.name.lowercase()}")
                            ) {
                                Text(tab.label, maxLines = 1)
                            }
                        }
                    }
                }

                // Topic Selector Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewModel.topics) { topic ->
                            FilterChip(
                                selected = state.selectedTopic == topic,
                                onClick = { viewModel.selectLearningTopic(topic) },
                                label = { Text(topic) }
                            )
                        }
                    }
                }

                // Active Tab Body
                when (state.selectedTab) {
                    LearningTab.VOCABULARY -> {
                        when (val vocab = state.vocabState) {
                            UiState.Idle, UiState.Loading -> item {
                                ShimmerLoadingCard(label = "Generating ${targetLang.name} vocabulary…")
                            }
                            is UiState.Error -> item {
                                ErrorBannerCard(message = vocab.message, onRetry = viewModel::loadVocabulary)
                            }
                            is UiState.Success -> {
                                items(vocab.data) { entry ->
                                    LearningCardItem(
                                        item = entry,
                                        langCode = state.targetLangCode,
                                        ttsState = ttsState,
                                        onListen = {
                                            viewModel.toggleSpeak(entry.term, state.targetLangCode, "vocab_${entry.term}")
                                        },
                                        onSaveOffline = {
                                            viewModel.saveLearningItemOffline(entry)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Saved “${entry.term}” to Offline Phrasebook")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    LearningTab.PHRASES -> {
                        when (val phrases = state.phrasesState) {
                            UiState.Idle, UiState.Loading -> item {
                                ShimmerLoadingCard(label = "Generating common ${targetLang.name} phrases…")
                            }
                            is UiState.Error -> item {
                                ErrorBannerCard(message = phrases.message, onRetry = viewModel::loadCommonPhrases)
                            }
                            is UiState.Success -> {
                                items(phrases.data) { entry ->
                                    LearningCardItem(
                                        item = entry,
                                        langCode = state.targetLangCode,
                                        ttsState = ttsState,
                                        onListen = {
                                            viewModel.toggleSpeak(entry.term, state.targetLangCode, "phrase_${entry.term}")
                                        },
                                        onSaveOffline = {
                                            viewModel.saveLearningItemOffline(entry)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Saved to Offline Phrasebook")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    LearningTab.QUIZ -> {
                        item {
                            QuizSection(
                                state = state,
                                onSelectOption = viewModel::selectQuizAnswer,
                                onNext = viewModel::nextQuizQuestion,
                                onRestart = viewModel::startNewQuiz
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            title = "Language to Learn",
            selectedCode = state.targetLangCode,
            includeAutoDetect = false,
            onLanguageSelected = {
                viewModel.selectLearningLanguage(it.code)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }
}

@Composable
private fun LearningCardItem(
    item: LearningItem,
    langCode: String,
    ttsState: TtsPlaybackState,
    onListen: () -> Unit,
    onSaveOffline: () -> Unit
) {
    val isSpeaking = ttsState.isSpeaking &&
        (ttsState.activeItemId == "vocab_${item.term}" || ttsState.activeItemId == "phrase_${item.term}")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.term,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (item.phonetic.isNotBlank()) {
                        Text(
                            text = item.phonetic,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onListen) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Pronounce",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onSaveOffline) {
                        Icon(
                            Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save to offline phrasebook",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.meaning,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (item.usageNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.usageNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuizSection(
    state: LearningUiState,
    onSelectOption: (Int) -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit
) {
    when (val quiz = state.quizState) {
        UiState.Idle, UiState.Loading -> ShimmerLoadingCard(label = "Crafting a custom practice quiz…")
        is UiState.Error -> ErrorBannerCard(message = quiz.message, onRetry = onRestart)
        is UiState.Success -> {
            val questions = quiz.data
            if (state.isQuizFinished) {
                QuizFinishedCard(
                    correctCount = state.correctCount,
                    totalCount = questions.size,
                    onRestart = onRestart
                )
            } else {
                val question = questions.getOrNull(state.currentQuestionIndex) ?: return
                ActiveQuizCard(
                    question = question,
                    index = state.currentQuestionIndex,
                    total = questions.size,
                    selectedOption = state.selectedOptionIndex,
                    onSelectOption = onSelectOption,
                    onNext = onNext
                )
            }
        }
    }
}

@Composable
private fun ActiveQuizCard(
    question: QuizQuestion,
    index: Int,
    total: Int,
    selectedOption: Int?,
    onSelectOption: (Int) -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_question_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Question ${index + 1} of $total",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / total.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Text(
                text = question.prompt,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            question.options.forEachIndexed { optIdx, optText ->
                val answered = selectedOption != null
                val isSelected = selectedOption == optIdx
                val isCorrect = optIdx == question.correctIndex

                val borderColor = when {
                    !answered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> AccentEmerald
                    isSelected && !isCorrect -> AccentRose
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }
                val bgColor = when {
                    !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    isCorrect -> AccentEmerald.copy(alpha = 0.14f)
                    isSelected && !isCorrect -> AccentRose.copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surface
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !answered) { onSelectOption(optIdx) }
                        .testTag("quiz_option_$optIdx"),
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    border = BorderStroke(1.5.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (answered && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = AccentEmerald)
                        } else if (answered && isSelected) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Incorrect", tint = AccentRose)
                        }
                    }
                }
            }

            if (selectedOption != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = question.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quiz_next_button")
                ) {
                    Text(if (index + 1 < total) "Next Question" else "Finish Quiz")
                }
            }
        }
    }
}

@Composable
private fun QuizFinishedCard(
    correctCount: Int,
    totalCount: Int,
    onRestart: () -> Unit
) {
    val pct = if (totalCount > 0) (correctCount * 100) / totalCount else 0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "Quiz complete",
                tint = AccentEmerald,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Quiz Complete! $correctCount / $totalCount",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "You scored $pct%. Your local progress has been saved!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onRestart,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("quiz_new_quiz_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate New Quiz")
            }
        }
    }
}
