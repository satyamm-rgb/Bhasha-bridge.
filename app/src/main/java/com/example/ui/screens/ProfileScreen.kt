package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.LanguageCatalog
import com.example.data.model.ThemeMode
import com.example.data.model.TranslationTone
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.components.OfflineLanguagePacksSheet
import com.example.ui.theme.BrandHeroGradient
import com.example.ui.viewmodel.ProfileViewModel
import java.util.Locale

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val downloadedPacks by viewModel.downloadedOfflinePacks.collectAsStateWithLifecycle()
    val downloadingPacks by viewModel.downloadingOfflinePacks.collectAsStateWithLifecycle()
    val offlineActionMessage by viewModel.offlineActionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showEditProfile by remember { mutableStateOf(false) }
    var showAppLangDialog by remember { mutableStateOf(false) }
    var showDefaultTargetPicker by remember { mutableStateOf(false) }
    var showOfflinePacksSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(offlineActionMessage) {
        val msg = offlineActionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearOfflineActionMessage()
    }

    val initials = remember(settings.userName) {
        settings.userName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "BB" }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Profile & Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. User Profile Card + Usage Stats
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(BrandHeroGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.userName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = settings.userBio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showEditProfile = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit profile",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Translations", stats.totalTranslations.toString())
                            StatPill("Favorites", stats.totalFavorites.toString())
                            StatPill("Offline", stats.totalOfflinePhrases.toString())
                            StatPill("Quizzes", stats.quizzesCompleted.toString())
                        }
                    }
                }
            }

            // 2. Appearance & App Language
            item {
                SettingsSectionCard(title = "Appearance & Language", icon = Icons.Rounded.Palette) {
                    Text(
                        text = "Theme Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_mode_selector")
                    ) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}_button")
                            ) {
                                Text(mode.label)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingsClickableRow(
                        icon = Icons.Rounded.Language,
                        title = "App Language",
                        subtitle = LanguageCatalog.findByCode(settings.appLanguageCode).name,
                        onClick = { showAppLangDialog = true },
                        modifier = Modifier.testTag("app_language_row")
                    )
                }
            }

            // 3. Translation Preferences
            item {
                SettingsSectionCard(title = "Translation Preferences", icon = Icons.Rounded.Translate) {
                    SettingsClickableRow(
                        icon = Icons.Rounded.Translate,
                        title = "Default Target Language",
                        subtitle = LanguageCatalog.findByCode(settings.defaultTargetLang).name,
                        onClick = { showDefaultTargetPicker = true },
                        modifier = Modifier.testTag("default_target_lang_row")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Default Translation Tone",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TranslationTone.entries.forEach { tone ->
                            FilterChip(
                                selected = settings.defaultTone == tone,
                                onClick = { viewModel.updateDefaultTone(tone) },
                                label = { Text(tone.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow(
                        title = "Preserve Paragraph Formatting",
                        subtitle = "Keep line breaks and bullet structure intact",
                        checked = settings.preserveFormatting,
                        onCheckedChange = viewModel::updatePreserveFormatting
                    )
                }
            }

            // 3b. Offline Mode & On-Device Packs
            item {
                SettingsSectionCard(title = "Offline Mode & Language Packs", icon = Icons.Rounded.OfflinePin) {
                    SettingsSwitchRow(
                        title = "Prefer Offline Translation",
                        subtitle = "Translate using on-device ML Kit models, Phrasebook, and saved history without calling cloud AI",
                        checked = settings.offlineModeOnly,
                        onCheckedChange = viewModel::updateOfflineModeOnly,
                        switchModifier = Modifier.testTag("offline_mode_switch")
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(4.dp))

                    SettingsClickableRow(
                        icon = Icons.Rounded.CloudDownload,
                        title = "Manage Offline Language Packs",
                        subtitle = if (downloadedPacks.isEmpty()) {
                            "Download language packs for full offline sentence translation"
                        } else {
                            "${downloadedPacks.size} language pack(s) ready on this device"
                        },
                        onClick = {
                            viewModel.refreshOfflinePacks()
                            showOfflinePacksSheet = true
                        },
                        modifier = Modifier.testTag("manage_offline_packs_row")
                    )
                }
            }

            // 4. Speech Settings
            item {
                SettingsSectionCard(title = "Speech & Audio", icon = Icons.Rounded.RecordVoiceOver) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Speech Rate", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.speechRate),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.speechRate,
                        onValueChange = viewModel::updateSpeechRate,
                        valueRange = 0.5f..1.8f,
                        modifier = Modifier.testTag("speech_rate_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Voice Pitch", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.speechPitch),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = settings.speechPitch,
                        onValueChange = viewModel::updateSpeechPitch,
                        valueRange = 0.6f..1.6f,
                        modifier = Modifier.testTag("speech_pitch_slider")
                    )

                    OutlinedButton(
                        onClick = viewModel::previewSpeechVoice,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_speech_voice_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preview Voice Output")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsSwitchRow(
                        title = "Auto-Speak Voice Translations",
                        subtitle = "Read aloud automatically after voice capture",
                        checked = settings.autoSpeakVoice,
                        onCheckedChange = viewModel::updateAutoSpeakVoice
                    )
                    SettingsSwitchRow(
                        title = "Auto-Speak in Conversation Mode",
                        subtitle = "Speak each translated dialogue turn aloud",
                        checked = settings.autoSpeakConversation,
                        onCheckedChange = viewModel::updateAutoSpeakConversation
                    )
                }
            }

            // 5. Privacy, About, Help & Support
            item {
                SettingsSectionCard(title = "Information & Support", icon = Icons.Rounded.Info) {
                    SettingsClickableRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "Local-first storage & secure AI attestation",
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.testTag("privacy_policy_row")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsClickableRow(
                        icon = Icons.Rounded.Info,
                        title = "About Bhasha Bridge",
                        subtitle = "Version 1.0 • Every Language. One Connection.",
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.testTag("about_app_row")
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsClickableRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = "Help & Support",
                        subtitle = "Tips for Voice, Camera OCR & Offline Mode",
                        onClick = { showHelpDialog = true },
                        modifier = Modifier.testTag("help_support_row")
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

    if (showEditProfile) {
        var name by remember { mutableStateOf(settings.userName) }
        var bio by remember { mutableStateOf(settings.userBio) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Local Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Tagline or Learning Goal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(name, bio)
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            }
        )
    }

    if (showAppLangDialog) {
        AlertDialog(
            onDismissRequest = { showAppLangDialog = false },
            title = { Text("App Language Preference") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LanguageCatalog.appInterfaceLanguages.forEach { lang ->
                        FilterChip(
                            selected = settings.appLanguageCode == lang.code,
                            onClick = {
                                viewModel.updateAppLanguage(lang.code)
                                showAppLangDialog = false
                            },
                            label = { Text("${lang.name} (${lang.nativeName})") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppLangDialog = false }) { Text("Close") }
            }
        )
    }

    if (showDefaultTargetPicker) {
        LanguagePickerSheet(
            title = "Default Target Language",
            selectedCode = settings.defaultTargetLang,
            includeAutoDetect = false,
            onLanguageSelected = {
                viewModel.updateDefaultLanguages(settings.defaultSourceLang, it.code)
                showDefaultTargetPicker = false
            },
            onDismiss = { showDefaultTargetPicker = false }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = { Text(stringResource(id = R.string.privacy_policy_body)) },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) { Text("Understood") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About Bhasha Bridge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bridge_hero_1796909354464),
                        contentDescription = "Bhasha Bridge hero artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Text(stringResource(id = R.string.about_app_body))
                }
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Help & Quick Guide") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HelpTip(
                        "Tone-Aware Translations",
                        "Switch between Conversational, Formal, and Informal pills on Home to match business emails, elders, or friends."
                    )
                    HelpTip(
                        "Two-Person Conversation",
                        "Open the Voice tab and switch to Conversation. Pick two languages so Person A and Person B can speak alternately."
                    )
                    HelpTip(
                        "Hybrid Camera OCR",
                        "Use Smart Hybrid for fast Latin & Devanagari scans, or AI Vision for Arabic, Tamil, CJK, Cyrillic, and handwriting."
                    )
                    HelpTip(
                        "Offline Packs & Phrasebook",
                        "Download Offline Language Packs here in Profile (or from Home) to translate full sentences without internet. Saved history, the built-in lexicon, and the Phrasebook always work offline."
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showHelpDialog = false }) { Text("Got It") }
            }
        )
    }

    if (showOfflinePacksSheet) {
        OfflineLanguagePacksSheet(
            supportedLanguages = viewModel.supportedOfflineLanguages,
            downloadedCodes = downloadedPacks,
            downloadingCodes = downloadingPacks,
            isOnline = viewModel.isDeviceOnline(),
            suggestedCodes = listOf(settings.defaultSourceLang, settings.defaultTargetLang, settings.learningTargetLang)
                .filter { it != LanguageCatalog.AUTO_CODE }
                .distinct(),
            onDownloadPack = viewModel::downloadOfflinePack,
            onDeletePack = viewModel::deleteOfflinePack,
            onDismiss = { showOfflinePacksSheet = false }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchModifier: Modifier = Modifier
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = switchModifier)
    }
}

@Composable
private fun HelpTip(title: String, description: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
