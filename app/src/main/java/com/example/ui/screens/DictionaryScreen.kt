package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DictionaryEntry
import com.example.data.model.LanguageCatalog
import com.example.data.model.UiState
import com.example.data.service.TtsPlaybackState
import com.example.ui.components.EmptyIllustrationCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguageChipButton
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.viewmodel.ToolsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DictionaryScreen(
    viewModel: ToolsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.dictionaryState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()

    var pickerTarget by remember { mutableStateOf<String?>(null) }

    val sourceLang = LanguageCatalog.findByCode(state.sourceLangCode)
    val targetLang = LanguageCatalog.findByCode(state.targetLangCode)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("AI Dictionary") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dictionary_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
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
                // Language selector strip
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LanguageChipButton(
                                label = if (state.sourceLangCode == LanguageCatalog.AUTO_CODE) "Detect Word" else sourceLang.name,
                                subLabel = "Word language",
                                isAuto = state.sourceLangCode == LanguageCatalog.AUTO_CODE,
                                onClick = { pickerTarget = "src" },
                                modifier = Modifier.weight(1f)
                            )
                            Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            LanguageChipButton(
                                label = targetLang.name,
                                subLabel = "Meaning in",
                                isAuto = false,
                                onClick = { pickerTarget = "tgt" },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Word Search Field
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onDictionaryQueryChanged,
                            placeholder = { Text("Search any word or idiom…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.query.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onDictionaryQueryChanged("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear word")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.lookupWord() }),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dictionary_search_input")
                        )
                        Button(
                            onClick = { viewModel.lookupWord() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("dictionary_lookup_button")
                        ) {
                            Text("Define")
                        }
                    }
                }

                // Quick word chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.recentSearches) { word ->
                            AssistChip(
                                onClick = { viewModel.lookupWord(word) },
                                label = { Text(word) }
                            )
                        }
                    }
                }

                // Lookup Result
                item {
                    when (val lookup = state.lookupState) {
                        UiState.Idle -> EmptyIllustrationCard(
                            title = "Multilingual AI Dictionary",
                            subtitle = "Explore crisp definitions, phonetic pronunciation, synonyms, and bilingual example sentences across 100+ languages."
                        )
                        UiState.Loading -> ShimmerLoadingCard(label = "Looking up dictionary entry…")
                        is UiState.Error -> ErrorBannerCard(
                            message = lookup.message,
                            onRetry = { viewModel.lookupWord() }
                        )
                        is UiState.Success -> DictionaryResultContent(
                            entry = lookup.data,
                            ttsState = ttsState,
                            onListenWord = {
                                viewModel.toggleSpeak(
                                    lookup.data.word,
                                    if (state.sourceLangCode == LanguageCatalog.AUTO_CODE) "en" else state.sourceLangCode,
                                    "dict_word"
                                )
                            },
                            onSynonymClick = { synonym -> viewModel.lookupWord(synonym) }
                        )
                    }
                }
            }
        }
    }

    pickerTarget?.let { target ->
        LanguagePickerSheet(
            title = if (target == "src") "Word Language" else "Definition Language",
            selectedCode = if (target == "src") state.sourceLangCode else state.targetLangCode,
            includeAutoDetect = target == "src",
            onLanguageSelected = {
                if (target == "src") viewModel.selectDictionarySource(it.code)
                else viewModel.selectDictionaryTarget(it.code)
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DictionaryResultContent(
    entry: DictionaryEntry,
    ttsState: TtsPlaybackState,
    onListenWord: () -> Unit,
    onSynonymClick: (String) -> Unit
) {
    val isSpeaking = ttsState.isSpeaking && ttsState.activeItemId == "dict_word"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Word Hero Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dictionary_result_card"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.word,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (entry.phonetic.isNotBlank()) {
                                Text(
                                    text = entry.phonetic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = entry.partOfSpeech,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onListenWord,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Pause else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Pronounce word",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (entry.translation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${entry.targetLanguageName} Translation",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = entry.translation,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Definitions
        if (entry.definitions.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Meanings",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    entry.definitions.forEachIndexed { idx, def ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = def,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Synonyms
        if (entry.synonyms.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Synonyms (tap to explore)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.synonyms.forEach { syn ->
                            AssistChip(
                                onClick = { onSynonymClick(syn) },
                                label = { Text(syn) }
                            )
                        }
                    }
                }
            }
        }

        // Example Sentences
        if (entry.examples.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Example Sentences",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    entry.examples.forEach { ex ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = ex.sentence,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (ex.translation.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = ex.translation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
