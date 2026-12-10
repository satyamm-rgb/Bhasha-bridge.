package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PhrasebookEntity
import com.example.data.local.PreSeededPhrasebook
import com.example.data.local.TranslationRecordEntity
import com.example.data.model.LanguageCatalog
import com.example.data.service.TtsPlaybackState
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.shareTranslationText
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.viewmodel.HistoryViewModel
import com.example.ui.viewmodel.LibraryTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val favoriteTags = listOf("All", "General", "Travel", "Work", "Study", "Daily")

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    initialTab: LibraryTab? = null,
    onOpenRecordInHome: (TranslationRecordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val history by viewModel.filteredHistory.collectAsStateWithLifecycle()
    val favorites by viewModel.filteredFavorites.collectAsStateWithLifecycle()
    val phrasebook by viewModel.filteredPhrasebook.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedPhraseCategory.collectAsStateWithLifecycle()
    val selectedFavTag by viewModel.selectedFavoriteTag.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showClearDialog by remember { mutableStateOf(false) }
    var showAddPhraseDialog by remember { mutableStateOf(false) }
    var tagEditingRecord by remember { mutableStateOf<TranslationRecordEntity?>(null) }

    LaunchedEffect(initialTab) {
        if (initialTab != null) {
            viewModel.selectTab(initialTab)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (selectedTab) {
                        LibraryTab.HISTORY -> "Translation History"
                        LibraryTab.FAVORITES -> "Saved Favorites"
                        LibraryTab.PHRASEBOOK -> "Offline Phrasebook"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (selectedTab == LibraryTab.HISTORY && history.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_all_history_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear All")
                    }
                } else if (selectedTab == LibraryTab.PHRASEBOOK) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AccentEmerald.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = AccentEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Offline Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentEmerald
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3-Way Segmented Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_tab_switcher")
            ) {
                LibraryTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = LibraryTab.entries.size),
                        modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchChanged,
                placeholder = { Text("Search translations or phrases…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )

            // Secondary Filter Chips for Favorites & Phrasebook
            if (selectedTab == LibraryTab.FAVORITES) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(favoriteTags) { tag ->
                        FilterChip(
                            selected = selectedFavTag == tag,
                            onClick = { viewModel.selectFavoriteTag(tag) },
                            label = { Text(tag) }
                        )
                    }
                }
            } else if (selectedTab == LibraryTab.PHRASEBOOK) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PreSeededPhrasebook.categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { viewModel.selectPhraseCategory(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab List Content
            when (selectedTab) {
                LibraryTab.HISTORY -> {
                    if (history.isEmpty()) {
                        EmptyIllustrationCard(
                            title = if (searchQuery.isBlank()) "No Translations Yet" else "No Matches Found",
                            subtitle = if (searchQuery.isBlank()) {
                                "Every text, voice, conversation, and camera translation is saved locally here for quick access."
                            } else {
                                "Try a different keyword or clear the search filter."
                            }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(history, key = { "hist_${it.id}" }) { record ->
                                TranslationRecordCard(
                                    record = record,
                                    ttsState = ttsState,
                                    showTagAction = false,
                                    onOpen = { onOpenRecordInHome(record) },
                                    onToggleFavorite = { viewModel.toggleFavorite(record) },
                                    onEditTag = { tagEditingRecord = record },
                                    onDelete = { viewModel.deleteHistoryItem(record.id) },
                                    onListen = {
                                        viewModel.toggleSpeak(
                                            record.translatedText,
                                            record.targetLangCode,
                                            "hist_${record.id}"
                                        )
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(record.translatedText))
                                    },
                                    onShare = {
                                        val tgt = LanguageCatalog.findByCode(record.targetLangCode).name
                                        shareTranslationText(context, record.sourceText, record.translatedText, tgt)
                                    }
                                )
                            }
                        }
                    }
                }

                LibraryTab.FAVORITES -> {
                    if (favorites.isEmpty()) {
                        EmptyIllustrationCard(
                            title = "No Bookmarked Phrases",
                            subtitle = "Tap the star icon on any translation to save and organize your most useful phrases here."
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(favorites, key = { "fav_${it.id}" }) { record ->
                                TranslationRecordCard(
                                    record = record,
                                    ttsState = ttsState,
                                    showTagAction = true,
                                    onOpen = { onOpenRecordInHome(record) },
                                    onToggleFavorite = { viewModel.toggleFavorite(record) },
                                    onEditTag = { tagEditingRecord = record },
                                    onDelete = { viewModel.deleteHistoryItem(record.id) },
                                    onListen = {
                                        viewModel.toggleSpeak(
                                            record.translatedText,
                                            record.targetLangCode,
                                            "fav_${record.id}"
                                        )
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(record.translatedText))
                                    },
                                    onShare = {
                                        val tgt = LanguageCatalog.findByCode(record.targetLangCode).name
                                        shareTranslationText(context, record.sourceText, record.translatedText, tgt)
                                    }
                                )
                            }
                        }
                    }
                }

                LibraryTab.PHRASEBOOK -> {
                    if (phrasebook.isEmpty()) {
                        EmptyIllustrationCard(
                            title = "No Phrases in This Category",
                            subtitle = "Tap the + button to save your own custom offline phrases.",
                            actionLabel = "Add Offline Phrase",
                            onActionClick = { showAddPhraseDialog = true }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(phrasebook, key = { "pb_${it.id}" }) { entry ->
                                PhrasebookItemCard(
                                    entry = entry,
                                    ttsState = ttsState,
                                    onListen = {
                                        viewModel.toggleSpeak(
                                            entry.translatedPhrase,
                                            entry.targetLangCode,
                                            "pb_${entry.id}"
                                        )
                                    },
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(entry.translatedPhrase))
                                    },
                                    onShare = {
                                        val tgt = LanguageCatalog.findByCode(entry.targetLangCode).name
                                        shareTranslationText(context, entry.originalPhrase, entry.translatedPhrase, tgt)
                                    },
                                    onDelete = if (entry.isUserCreated) {
                                        { viewModel.deletePhrasebookEntry(entry.id) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == LibraryTab.PHRASEBOOK) {
            FloatingActionButton(
                onClick = { showAddPhraseDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_offline_phrase_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add custom offline phrase")
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All History?") },
            text = { Text("This will permanently remove all saved translation history and favorites on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    tagEditingRecord?.let { record ->
        AlertDialog(
            onDismissRequest = { tagEditingRecord = null },
            title = { Text("Organize Favorite") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose a collection tag:", style = MaterialTheme.typography.bodyMedium)
                    favoriteTags.filterNot { it == "All" }.forEach { tag ->
                        FilterChip(
                            selected = record.favoriteTag == tag,
                            onClick = {
                                viewModel.updateFavoriteTag(record.id, tag)
                                tagEditingRecord = null
                            },
                            label = { Text(tag) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tagEditingRecord = null }) { Text("Done") }
            }
        )
    }

    if (showAddPhraseDialog) {
        AddOfflinePhraseDialog(
            onDismiss = { showAddPhraseDialog = false },
            onSave = { category, targetCode, original, translated, pronunciation ->
                viewModel.addCustomPhrase(category, "en", targetCode, original, translated, pronunciation)
                showAddPhraseDialog = false
            }
        )
    }
}

@Composable
private fun TranslationRecordCard(
    record: TranslationRecordEntity,
    ttsState: TtsPlaybackState,
    showTagAction: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditTag: () -> Unit,
    onDelete: () -> Unit,
    onListen: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val targetLang = LanguageCatalog.findByCode(record.targetLangCode)
    val dateLabel = remember(record.timestamp) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(record.timestamp))
    }
    val isSpeaking = ttsState.isSpeaking &&
        (ttsState.activeItemId == "hist_${record.id}" || ttsState.activeItemId == "fav_${record.id}")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${record.detectedLangName} → ${targetLang.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (showTagAction) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onEditTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Label,
                                    contentDescription = "Edit tag",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = record.favoriteTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = record.sourceText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = record.translatedText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (record.transliteration.isNotBlank()) {
                Text(
                    text = record.transliteration,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onListen) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Listen",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (record.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Toggle Favorite",
                            tint = if (record.isFavorite) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete record",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhrasebookItemCard(
    entry: PhrasebookEntity,
    ttsState: TtsPlaybackState,
    onListen: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val targetLang = LanguageCatalog.findByCode(entry.targetLangCode)
    val isSpeaking = ttsState.isSpeaking && ttsState.activeItemId == "pb_${entry.id}"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = entry.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = targetLang.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (entry.isUserCreated) {
                    Text(
                        text = "Saved by you",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentEmerald
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entry.originalPhrase,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.translatedPhrase,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (entry.pronunciation.isNotBlank()) {
                Text(
                    text = entry.pronunciation,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row {
                    IconButton(onClick = onListen) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Speak offline phrase",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy phrase",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share phrase",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete custom phrase",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddOfflinePhraseDialog(
    onDismiss: () -> Unit,
    onSave: (category: String, targetCode: String, original: String, translated: String, pronunciation: String) -> Unit
) {
    var category by remember { mutableStateOf("Travel") }
    var targetCode by remember { mutableStateOf("hi") }
    var original by remember { mutableStateOf("") }
    var translated by remember { mutableStateOf("") }
    var pronunciation by remember { mutableStateOf("") }
    var showLangPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Offline Phrase") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PreSeededPhrasebook.categories.filterNot { it == "All" }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                TextButton(onClick = { showLangPicker = true }) {
                    Text("Target Language: ${LanguageCatalog.findByCode(targetCode).name}")
                }
                OutlinedTextField(
                    value = original,
                    onValueChange = { original = it },
                    label = { Text("Original phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = translated,
                    onValueChange = { translated = it },
                    label = { Text("Translated phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pronunciation,
                    onValueChange = { pronunciation = it },
                    label = { Text("Pronunciation (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, targetCode, original, translated, pronunciation) },
                enabled = original.isNotBlank() && translated.isNotBlank()
            ) {
                Text("Save Offline")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showLangPicker) {
        LanguagePickerSheet(
            title = "Phrase Language",
            selectedCode = targetCode,
            includeAutoDetect = false,
            onLanguageSelected = {
                targetCode = it.code
                showLangPicker = false
            },
            onDismiss = { showLangPicker = false }
        )
    }
}
