package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.TranslationRecordEntity
import com.example.data.model.DailyWord
import com.example.data.model.LanguageCatalog
import com.example.data.model.TranslationResult
import com.example.data.model.TranslationTone
import com.example.data.model.UiState
import com.example.data.service.TtsPlaybackState
import com.example.ui.components.BhashaBridgeEmblem
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.LanguageSelectorBar
import com.example.ui.components.OfflineLanguagePacksSheet
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.components.shareTranslationText
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandCardAccentGradient
import com.example.ui.viewmodel.HomeViewModel
import java.util.Calendar

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenDictionary: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenPhrasebook: () -> Unit,
    onOpenConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloadedPacks by viewModel.downloadedOfflinePacks.collectAsStateWithLifecycle()
    val downloadingPacks by viewModel.downloadingOfflinePacks.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSourcePicker by remember { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }
    var showOfflinePacksSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    LaunchedEffect(uiState.translationState) {
        if (uiState.translationState !is UiState.Idle) {
            listState.animateScrollToItem(index = 3)
        }
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Branded Hero Header
            item {
                HomeBrandHeader(
                    greeting = "$greeting, ${settings.userName.substringBefore(" ")}"
                )
            }

            // 1b. Quick Offline Mode & Language Packs Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isOfflineActive = settings.offlineModeOnly || !uiState.isDeviceOnline
                    FilterChip(
                        selected = settings.offlineModeOnly,
                        onClick = { viewModel.toggleOfflineMode(!settings.offlineModeOnly) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isOfflineActive) Icons.Rounded.WifiOff else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = when {
                                    settings.offlineModeOnly -> "Offline Mode On"
                                    !uiState.isDeviceOnline -> "Offline Fallback"
                                    else -> "Online + Offline"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("home_offline_mode_chip")
                    )

                    AssistChip(
                        onClick = {
                            viewModel.refreshOfflineStatus()
                            showOfflinePacksSheet = true
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (downloadedPacks.isNotEmpty()) Icons.Rounded.OfflinePin else Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = if (downloadedPacks.isNotEmpty()) AccentEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (downloadedPacks.isEmpty()) {
                                    "Offline Packs"
                                } else {
                                    "Packs (${downloadedPacks.size})"
                                },
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("home_offline_packs_chip")
                    )
                }
            }

            // 2. Language Selector Bar
            item {
                LanguageSelectorBar(
                    sourceLangCode = uiState.sourceLangCode,
                    targetLangCode = uiState.targetLangCode,
                    onSourceClick = { showSourcePicker = true },
                    onTargetClick = { showTargetPicker = true },
                    onSwapClick = { viewModel.swapLanguages() }
                )
            }

            // 3. Tone Selector Pills + Translation Input Card
            item {
                TranslationInputCard(
                    inputText = uiState.inputText,
                    selectedTone = uiState.selectedTone,
                    isLoading = uiState.translationState is UiState.Loading,
                    onInputChange = viewModel::onInputChanged,
                    onToneSelected = viewModel::selectTone,
                    onPasteClick = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        if (pasted.isNotBlank()) {
                            viewModel.onInputChanged(pasted)
                        } else {
                            viewModel.showSnackbar("Clipboard is empty")
                        }
                    },
                    onClearClick = viewModel::clearInput,
                    onTranslateClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        viewModel.translate()
                    }
                )
            }

            // 4. Translation Output / Loading / Error Area
            item {
                AnimatedContent(
                    targetState = uiState.translationState,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "home_translation_state"
                ) { state ->
                    when (state) {
                        UiState.Idle -> Spacer(modifier = Modifier.height(0.dp))
                        UiState.Loading -> ShimmerLoadingCard(
                            label = if (settings.offlineModeOnly || !uiState.isDeviceOnline) {
                                "Translating offline on-device…"
                            } else {
                                "Translating with Bhasha Bridge AI…"
                            }
                        )
                        is UiState.Error -> ErrorBannerCard(
                            message = state.message,
                            onRetry = if (uiState.inputText.isNotBlank()) {
                                { viewModel.translate() }
                            } else null,
                            actionLabel = if (uiState.missingOfflinePackCodes.isNotEmpty()) "Offline Packs" else null,
                            onAction = if (uiState.missingOfflinePackCodes.isNotEmpty()) {
                                {
                                    viewModel.refreshOfflineStatus()
                                    showOfflinePacksSheet = true
                                }
                            } else null
                        )
                        is UiState.Success -> TranslationResultCard(
                            result = state.data,
                            ttsState = ttsState,
                            onCopy = {
                                clipboard.setText(AnnotatedString(state.data.translatedText))
                                viewModel.showSnackbar("Translation copied to clipboard")
                            },
                            onListen = {
                                viewModel.speakText(
                                    text = state.data.translatedText,
                                    langCode = state.data.targetLangCode,
                                    itemId = "home_${state.data.recordId}"
                                )
                            },
                            onShare = {
                                val targetName = LanguageCatalog.findByCode(state.data.targetLangCode).name
                                shareTranslationText(
                                    context,
                                    state.data.sourceText,
                                    state.data.translatedText,
                                    targetName
                                )
                            },
                            onToggleFavorite = viewModel::toggleCurrentFavorite,
                            onSavePhrasebook = viewModel::saveCurrentToPhrasebook
                        )
                    }
                }
            }

            // 5. Quick Language Shortcuts
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick Language Shortcuts",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LanguageCatalog.quickShortcuts) { (src, tgt) ->
                            val srcItem = LanguageCatalog.findByCode(src)
                            val tgtItem = LanguageCatalog.findByCode(tgt)
                            val active = uiState.sourceLangCode == src && uiState.targetLangCode == tgt
                            FilterChip(
                                selected = active,
                                onClick = { viewModel.applyQuickPair(src, tgt) },
                                label = { Text("${srcItem.name} → ${tgtItem.name}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // 6. Quick-Action Tools Hub
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Language Tools",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolHubCard(
                            title = "Dictionary",
                            subtitle = "Meanings & synonyms",
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = onOpenDictionary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_dictionary_card")
                        )
                        ToolHubCard(
                            title = "Learning",
                            subtitle = "Vocab & AI quizzes",
                            icon = Icons.Rounded.School,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenLearning,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_learning_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolHubCard(
                            title = "Phrasebook",
                            subtitle = "100% offline ready",
                            icon = Icons.Rounded.OfflinePin,
                            accentColor = AccentEmerald,
                            onClick = onOpenPhrasebook,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_phrasebook_card")
                        )
                        ToolHubCard(
                            title = "Conversation",
                            subtitle = "Two-person live mode",
                            icon = Icons.Rounded.Forum,
                            accentColor = AccentAmber,
                            onClick = onOpenConversation,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hub_conversation_card")
                        )
                    }
                }
            }

            // 7. Daily Word Card
            item {
                DailyWordSection(
                    state = uiState.dailyWordState,
                    ttsState = ttsState,
                    onRefresh = { viewModel.loadDailyWord() },
                    onListen = { word ->
                        viewModel.speakText(word.word, word.targetLangCode, "daily_${word.dateKey}")
                    }
                )
            }

            // 8. Recently Translated Phrases
            if (recentHistory.isNotEmpty()) {
                item {
                    Text(
                        text = "Recently Translated",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(recentHistory, key = { "recent_${it.id}" }) { record ->
                    RecentTranslationRow(
                        record = record,
                        onClick = { viewModel.loadFromRecord(record) },
                        onListen = {
                            viewModel.speakText(
                                record.translatedText,
                                record.targetLangCode,
                                "recent_${record.id}"
                            )
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }

    if (showSourcePicker) {
        LanguagePickerSheet(
            title = "Translate From",
            selectedCode = uiState.sourceLangCode,
            includeAutoDetect = true,
            onLanguageSelected = {
                viewModel.selectSourceLanguage(it.code)
                showSourcePicker = false
            },
            onDismiss = { showSourcePicker = false }
        )
    }

    if (showTargetPicker) {
        LanguagePickerSheet(
            title = "Translate To",
            selectedCode = uiState.targetLangCode,
            includeAutoDetect = false,
            onLanguageSelected = {
                viewModel.selectTargetLanguage(it.code)
                showTargetPicker = false
            },
            onDismiss = { showTargetPicker = false }
        )
    }

    if (showOfflinePacksSheet) {
        OfflineLanguagePacksSheet(
            supportedLanguages = viewModel.supportedOfflineLanguages,
            downloadedCodes = downloadedPacks,
            downloadingCodes = downloadingPacks,
            isOnline = uiState.isDeviceOnline,
            suggestedCodes = (uiState.missingOfflinePackCodes + listOf(
                uiState.sourceLangCode,
                uiState.targetLangCode
            )).filter { it != LanguageCatalog.AUTO_CODE }.distinct(),
            onDownloadPack = viewModel::downloadOfflinePack,
            onDeletePack = viewModel::deleteOfflinePack,
            onDismiss = { showOfflinePacksSheet = false }
        )
    }
}

@Composable
private fun HomeBrandHeader(greeting: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .height(136.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_bridge_hero_1796909354464),
            contentDescription = "Bhasha Bridge arch banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xE6101B5C),
                            Color(0xBA243BFF),
                            Color(0x556D28D9)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BhashaBridgeEmblem(size = 38.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "BHASHA BRIDGE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Every Language. One Connection.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TranslationInputCard(
    inputText: String,
    selectedTone: TranslationTone,
    isLoading: Boolean,
    onInputChange: (String) -> Unit,
    onToneSelected: (TranslationTone) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onTranslateClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Tone selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TranslationTone.entries.forEach { tone ->
                    val isSelected = tone == selectedTone
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToneSelected(tone) },
                        label = {
                            Text(
                                text = tone.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("tone_${tone.name.lowercase()}_chip")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Large Text Input Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 220.dp)
            ) {
                if (inputText.isEmpty()) {
                    Text(
                        text = "Enter or paste text, idioms, or paragraphs in any of 100+ languages…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .testTag("home_translation_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(10.dp))

            // Bottom action row: Paste, Clear, Character Count, Translate CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onPasteClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("paste_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paste")
                    }

                    if (inputText.isNotEmpty()) {
                        TextButton(
                            onClick = onClearClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("clear_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }

                Button(
                    onClick = onTranslateClick,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("translate_button")
                ) {
                    Box(
                        modifier = Modifier
                            .background(BrandCardAccentGradient, RoundedCornerShape(14.dp))
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isLoading) "Translating…" else "Translate",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranslationResultCard(
    result: TranslationResult,
    ttsState: TtsPlaybackState,
    onCopy: () -> Unit,
    onListen: () -> Unit,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSavePhrasebook: () -> Unit
) {
    val targetLang = LanguageCatalog.findByCode(result.targetLangCode)
    val itemId = "home_${result.recordId}"
    val isSpeakingThis = ttsState.isSpeaking && ttsState.activeItemId == itemId

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("translation_result_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${result.detectedLangName} → ${targetLang.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = result.tone.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (result.isOffline) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AccentEmerald.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = AccentEmerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = result.engineLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentEmerald
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("favorite_translation_button")
                ) {
                    Icon(
                        imageVector = if (result.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Bookmark translation",
                        tint = if (result.isFavorite) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = result.translatedText,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (result.transliteration.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = result.transliteration,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (result.nuanceNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = result.nuanceNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onListen,
                        modifier = Modifier.testTag("listen_translation_button")
                    ) {
                        Icon(
                            imageVector = if (isSpeakingThis) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isSpeakingThis) "Pause audio" else "Listen to translation",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_translation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy translation",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("share_translation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share translation",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                TextButton(
                    onClick = onSavePhrasebook,
                    modifier = Modifier.testTag("save_phrasebook_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Offline")
                }
            }
        }
    }
}

@Composable
private fun ToolHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DailyWordSection(
    state: UiState<DailyWord>,
    ttsState: TtsPlaybackState,
    onRefresh: () -> Unit,
    onListen: (DailyWord) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_word_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Daily Word",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_daily_word_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Daily Word",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            when (state) {
                UiState.Idle, UiState.Loading -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Fetching today's curated word…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is UiState.Error -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is UiState.Success -> {
                    val word = state.data
                    val isSpeaking = ttsState.isSpeaking && ttsState.activeItemId == "daily_${word.dateKey}"
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = word.word,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${word.phonetic} • ${word.partOfSpeech} • ${word.targetLangName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onListen(word) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Pronounce Daily Word",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = word.meaning,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "“${word.exampleSentence}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = word.exampleTranslation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTranslationRow(
    record: TranslationRecordEntity,
    onClick: () -> Unit,
    onListen: () -> Unit
) {
    val targetLang = LanguageCatalog.findByCode(record.targetLangCode)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${record.detectedLangName} → ${targetLang.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = record.sourceText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = record.translatedText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onListen) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Listen to recent translation",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
