package com.vaani.translate.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.domain.model.AppSettings
import com.vaani.translate.domain.model.OfflineVoiceInfo
import com.vaani.translate.domain.model.ThemeMode
import com.vaani.translate.util.NetworkAndStorageUtils
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    offlineVoices: List<OfflineVoiceInfo>,
    storageUsedBytes: Long,
    onBack: () -> Unit,
    onPickDefaultSource: () -> Unit,
    onPickDefaultTarget: () -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleAllowInterrupt: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onSelectVoice: (String, String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onOfflineOnlyChange: (Boolean) -> Unit,
    onSaveHistoryChange: (Boolean) -> Unit,
    onAutoDeleteDaysChange: (Int) -> Unit,
    onClearCache: () -> Unit,
    onOpenPacks: () -> Unit,
    onOpenAbout: () -> Unit
) {
    var showVoicePicker by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }

    val targetLang = LanguageCatalogue.getByCode(settings.defaultTargetLang)
    val voicesForTarget = remember(offlineVoices, settings.defaultTargetLang) {
        offlineVoices.filter { it.languageCode == settings.defaultTargetLang }
    }

    if (showVoicePicker) {
        AlertDialog(
            onDismissRequest = { showVoicePicker = false },
            title = { Text("Offline ${targetLang.name} voices") },
            text = {
                if (voicesForTarget.isEmpty()) {
                    Text("No offline TTS voices detected for ${targetLang.name}. Install voice data in Android System TTS settings.")
                } else {
                    Column {
                        voicesForTarget.forEach { voice ->
                            val selected = settings.selectedVoiceByLang[targetLang.code] == voice.voiceName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectVoice(targetLang.code, voice.voiceName)
                                        showVoicePicker = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = {
                                    onSelectVoice(targetLang.code, voice.voiceName)
                                    showVoicePicker = false
                                })
                                Column {
                                    Text(voice.voiceName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${voice.localeTag} • ${voice.qualityLabel} • Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoicePicker = false }) { Text("Close") }
            }
        )
    }

    if (showAutoDeleteDialog) {
        val options = listOf(0 to "Never", 7 to "After 7 days", 30 to "After 30 days", 90 to "After 90 days")
        AlertDialog(
            onDismissRequest = { showAutoDeleteDialog = false },
            title = { Text("Auto-delete history") },
            text = {
                Column {
                    options.forEach { (days, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAutoDeleteDaysChange(days)
                                    showAutoDeleteDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.autoDeleteHistoryDays == days,
                                onClick = {
                                    onAutoDeleteDaysChange(days)
                                    showAutoDeleteDialog = false
                                }
                            )
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoDeleteDialog = false }) { Text("Done") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsSectionHeader("Languages & Translation")
                SettingsGroupCard {
                    SettingsClickRow(
                        title = "Default source language",
                        subtitle = LanguageCatalogue.getByCode(settings.defaultSourceLang).let { "${it.name} (${it.nativeName})" },
                        onClick = onPickDefaultSource
                    )
                    SettingsClickRow(
                        title = "Default target language",
                        subtitle = targetLang.let { "${it.name} (${it.nativeName})" },
                        onClick = onPickDefaultTarget
                    )
                    SettingsSwitchRow(
                        title = "Automatic language detection",
                        subtitle = "Uses on-device ML Kit Language ID for typed text",
                        checked = settings.autoDetectSource,
                        onCheckedChange = onToggleAutoDetect
                    )
                }
            }

            item {
                SettingsSectionHeader("Speech & Offline Voices")
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = "Automatic speech playback",
                        subtitle = "Speak translations when an offline voice is installed",
                        checked = settings.autoSpeakTranslation,
                        onCheckedChange = onToggleAutoSpeak
                    )
                    SettingsSwitchRow(
                        title = "Allow interrupting TTS output",
                        subtitle = "Off by default in Continuous Interpreter",
                        checked = settings.allowInterruptTts,
                        onCheckedChange = onToggleAllowInterrupt
                    )
                    SettingsClickRow(
                        title = "Offline voice (${targetLang.name})",
                        subtitle = settings.selectedVoiceByLang[targetLang.code]
                            ?: if (voicesForTarget.isNotEmpty()) "Auto-select best offline voice" else "No offline voice installed",
                        onClick = { showVoicePicker = true }
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            text = "Speech rate: ${String.format(Locale.US, "%.1fx", settings.speechRate)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.speechRate,
                            onValueChange = onSpeechRateChange,
                            valueRange = 0.5f..2.0f
                        )
                        Text(
                            text = "Speech pitch: ${String.format(Locale.US, "%.1fx", settings.speechPitch)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.speechPitch,
                            onValueChange = onSpeechPitchChange,
                            valueRange = 0.5f..2.0f
                        )
                    }
                }
            }

            item {
                SettingsSectionHeader("Offline & Downloads")
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = "Offline-only mode",
                        subtitle = "Block all network requests including model downloads",
                        checked = settings.offlineOnlyMode,
                        onCheckedChange = onOfflineOnlyChange,
                        testTag = "switch_offline_only"
                    )
                    SettingsSwitchRow(
                        title = "Wi-Fi-only downloads",
                        subtitle = "Protect mobile data when fetching language packs",
                        checked = settings.wifiOnlyDownloads,
                        onCheckedChange = onWifiOnlyChange
                    )
                    SettingsClickRow(
                        title = "Manage language packs & storage",
                        subtitle = "Used: ${NetworkAndStorageUtils.formatBytes(storageUsedBytes)}",
                        leadingIcon = Icons.Rounded.Download,
                        onClick = onOpenPacks
                    )
                    SettingsClickRow(
                        title = "Clear temporary cache",
                        subtitle = "Removes leftover archive and OCR capture files",
                        leadingIcon = Icons.Rounded.CleaningServices,
                        onClick = onClearCache
                    )
                }
            }

            item {
                SettingsSectionHeader("Privacy & History")
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = "Save translation history",
                        subtitle = "Stored locally only — no audio is ever saved",
                        checked = settings.saveHistory,
                        onCheckedChange = onSaveHistoryChange
                    )
                    SettingsClickRow(
                        title = "Auto-delete history",
                        subtitle = if (settings.autoDeleteHistoryDays == 0) {
                            "Never (keep non-favourites until cleared)"
                        } else {
                            "Delete non-favourites after ${settings.autoDeleteHistoryDays} days"
                        },
                        onClick = { showAutoDeleteDialog = true }
                    )
                }
            }

            item {
                SettingsSectionHeader("Appearance")
                SettingsGroupCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Theme", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        val modes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size)
                                ) {
                                    Text(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> "System"
                                            ThemeMode.LIGHT -> "Light"
                                            ThemeMode.DARK -> "Dark"
                                        }
                                    )
                                }
                            }
                        }
                    }
                    SettingsSwitchRow(
                        title = "Dynamic wallpaper colour",
                        subtitle = "Use Material You system colours on Android 12+",
                        checked = settings.dynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }

            item {
                SettingsGroupCard {
                    SettingsClickRow(
                        title = "About Vaani Translate",
                        subtitle = "Privacy architecture, ML Kit notes & licences",
                        leadingIcon = Icons.Rounded.Info,
                        onClick = onOpenAbout,
                        testTag = "settings_about_row"
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
