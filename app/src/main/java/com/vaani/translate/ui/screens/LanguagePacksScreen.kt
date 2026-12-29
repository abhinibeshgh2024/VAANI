package com.vaani.translate.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.vaani.translate.domain.model.AppSettings
import com.vaani.translate.domain.model.LanguagePack
import com.vaani.translate.domain.model.ModelPackStatus
import com.vaani.translate.domain.model.ModelPackType
import com.vaani.translate.util.NetworkAndStorageUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePacksScreen(
    settings: AppSettings,
    allPacks: List<LanguagePack>,
    storageUsedBytes: Long,
    storageFreeBytes: Long,
    bannerMessage: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onDownloadTranslation: (String) -> Unit,
    onDownloadSpeech: (String) -> Unit,
    onCancelSpeech: (String) -> Unit,
    onDeletePack: (LanguagePack) -> Unit,
    onVerifyPack: (LanguagePack) -> Unit,
    onDownloadRecommended: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        ModelPackType.TRANSLATION,
        ModelPackType.SPEECH_RECOGNITION,
        ModelPackType.SPEECH_SYNTHESIS,
        ModelPackType.OCR
    )

    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage)
            onDismissBanner()
        }
    }

    val activeType = tabs[selectedTab]
    val filteredPacks = remember(allPacks, activeType) {
        allPacks
            .filter { it.type == activeType }
            .sortedWith(
                compareBy<LanguagePack> {
                    when (it.status) {
                        ModelPackStatus.DOWNLOADING, ModelPackStatus.EXTRACTING -> 0
                        ModelPackStatus.INSTALLED -> 1
                        ModelPackStatus.BUNDLED -> 2
                        ModelPackStatus.AVAILABLE, ModelPackStatus.FAILED -> 3
                        ModelPackStatus.UNAVAILABLE -> 4
                    }
                }.thenByDescending { it.isRecommended }.thenBy { it.languageName }
            )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Language Packs") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("packs_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("packs_refresh")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh model inventory")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Storage & Policy Header
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Models: ${NetworkAndStorageUtils.formatBytes(storageUsedBytes)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "Free: ${NetworkAndStorageUtils.formatBytes(storageFreeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                settings.offlineOnlyMode -> "Offline-only mode blocks downloads"
                                settings.wifiOnlyDownloads -> "Wi-Fi-only downloads enabled"
                                else -> "Mobile data downloads allowed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.offlineOnlyMode) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onDownloadRecommended,
                            enabled = !settings.offlineOnlyMode,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("download_recommended_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Recommended", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp
            ) {
                tabs.forEachIndexed { idx, type ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(type.label) },
                        modifier = Modifier.testTag("pack_tab_${type.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeType == ModelPackType.SPEECH_SYNTHESIS) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Android offline TTS voices are installed in your phone's system speech settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                                        }
                                    },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("TTS")
                                }
                            }
                        }
                    }
                }

                items(filteredPacks, key = { it.id }) { pack ->
                    LanguagePackCard(
                        pack = pack,
                        offlineOnlyMode = settings.offlineOnlyMode,
                        onDownload = {
                            when (pack.type) {
                                ModelPackType.TRANSLATION -> onDownloadTranslation(pack.languageCode)
                                ModelPackType.SPEECH_RECOGNITION -> onDownloadSpeech(pack.languageCode)
                                else -> Unit
                            }
                        },
                        onCancel = { onCancelSpeech(pack.languageCode) },
                        onDelete = { onDeletePack(pack) },
                        onVerify = { onVerifyPack(pack) }
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun LanguagePackCard(
    pack: LanguagePack,
    offlineOnlyMode: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onVerify: () -> Unit
) {
    val sizeText = when {
        pack.actualSizeBytes > 0L -> NetworkAndStorageUtils.formatBytes(pack.actualSizeBytes)
        pack.approxSizeBytes != null -> "~${NetworkAndStorageUtils.formatBytes(pack.approxSizeBytes)}"
        else -> null
    }
    val verifiedText = remember(pack.lastVerifiedEpochMs) {
        pack.lastVerifiedEpochMs?.let {
            SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(it))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pack.languageName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${pack.nativeName} • ${pack.languageCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = buildString {
                            append(pack.status.label)
                            if (sizeText != null) append(" • $sizeText")
                            if (verifiedText != null) append(" • Verified $verifiedText")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when (pack.status) {
                            ModelPackStatus.INSTALLED, ModelPackStatus.BUNDLED -> MaterialTheme.colorScheme.tertiary
                            ModelPackStatus.FAILED -> MaterialTheme.colorScheme.error
                            ModelPackStatus.DOWNLOADING, ModelPackStatus.EXTRACTING -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                when (pack.status) {
                    ModelPackStatus.AVAILABLE, ModelPackStatus.FAILED -> {
                        Button(
                            onClick = onDownload,
                            enabled = !offlineOnlyMode,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("download_${pack.id}")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pack.status == ModelPackStatus.FAILED) "Retry" else "Download")
                        }
                    }

                    ModelPackStatus.DOWNLOADING, ModelPackStatus.EXTRACTING -> {
                        if (pack.type == ModelPackType.SPEECH_RECOGNITION) {
                            IconButton(onClick = onCancel) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "Cancel download")
                            }
                        }
                    }

                    ModelPackStatus.INSTALLED -> {
                        Row {
                            IconButton(onClick = onVerify) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Verify model integrity",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (pack.type == ModelPackType.TRANSLATION || pack.type == ModelPackType.SPEECH_RECOGNITION) {
                                IconButton(onClick = onDelete) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    ModelPackStatus.BUNDLED -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Built-in offline",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    ModelPackStatus.UNAVAILABLE -> Unit
                }
            }

            if (pack.detailText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pack.detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!pack.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pack.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (pack.status == ModelPackStatus.DOWNLOADING || pack.status == ModelPackStatus.EXTRACTING) {
                Spacer(modifier = Modifier.height(8.dp))
                if (pack.progress > 0f) {
                    LinearProgressIndicator(
                        progress = { pack.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
