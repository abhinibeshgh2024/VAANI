package com.vaani.translate.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.vaani.translate.data.LanguageCatalogue
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.ui.components.AudioWaveformBars
import com.vaani.translate.ui.components.LanguagePairBar
import com.vaani.translate.ui.components.OfflineReadinessCard
import com.vaani.translate.ui.components.PulsingMicButton
import com.vaani.translate.ui.components.copyTextToClipboard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneWayTranslatorScreen(
    inputText: String,
    partialTranscript: String,
    translatedText: String,
    detectedLangCode: String?,
    readiness: LanguagePairReadiness,
    offlineOnlyMode: Boolean,
    isListening: Boolean,
    micAmplitude: Float,
    isTranslating: Boolean,
    isSpeaking: Boolean,
    isFavourite: Boolean,
    canFavourite: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSelectSource: () -> Unit,
    onSelectTarget: () -> Unit,
    onSwapLanguages: () -> Unit,
    onInputChange: (String) -> Unit,
    onTranslate: () -> Unit,
    onMicToggle: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onStopAudio: () -> Unit,
    onToggleFavourite: () -> Unit,
    onClear: () -> Unit,
    onOpenPacks: () -> Unit
) {
    val context = LocalContext.current
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onMicToggle()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Voice & Text") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("oneway_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    if (inputText.isNotBlank() || translatedText.isNotBlank()) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OfflineReadinessCard(
                readiness = readiness,
                offlineOnlyMode = offlineOnlyMode,
                onManagePacks = onOpenPacks
            )

            LanguagePairBar(
                source = readiness.sourceLanguage,
                target = readiness.targetLanguage,
                onSelectSource = onSelectSource,
                onSelectTarget = onSelectTarget,
                onSwap = onSwapLanguages
            )

            // Source Text Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = detectedLangCode?.let {
                                "Detected: ${LanguageCatalogue.getByCode(it).name}"
                            } ?: readiness.sourceLanguage.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isListening) {
                            AudioWaveformBars(isActive = true, amplitude = micAmplitude)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = if (isListening && partialTranscript.isNotBlank()) partialTranscript else inputText,
                        onValueChange = onInputChange,
                        placeholder = { Text("Speak using microphone or type text here...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("oneway_source_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onTranslate,
                            enabled = inputText.isNotBlank() && !isTranslating,
                            shape = CircleShape,
                            modifier = Modifier.testTag("oneway_translate_button")
                        ) {
                            if (isTranslating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Translate Offline")
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = errorMessage,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Translated Output Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = readiness.targetLanguage.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (readiness.usesEnglishPivot) {
                            Text(
                                text = "via English pivot",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = translatedText.ifBlank { "Translation appears here on-device." },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (translatedText.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("oneway_translated_text")
                    )
                    if (translatedText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    if (isSpeaking) onStopAudio()
                                    else onSpeak(translatedText, readiness.targetLanguage.code)
                                },
                                modifier = Modifier.testTag("oneway_speak_button")
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(
                                        if (isSpeaking) R.string.cd_stop_audio else R.string.cd_play_audio
                                    )
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyTextToClipboard(context, "Vaani Translation", translatedText)
                                },
                                modifier = Modifier.testTag("oneway_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_text)
                                )
                            }
                            if (canFavourite) {
                                IconButton(
                                    onClick = onToggleFavourite,
                                    modifier = Modifier.testTag("oneway_fav_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFavourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = stringResource(R.string.cd_toggle_favourite),
                                        tint = if (isFavourite) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Centered Live Microphone Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                PulsingMicButton(
                    isListening = isListening,
                    enabled = true,
                    amplitude = micAmplitude,
                    label = when {
                        isListening -> "Listening locally… tap to stop"
                        !readiness.sourceAsrSupported -> "Speech unavailable (use text)"
                        !readiness.sourceAsrInstalled -> "Speech pack missing"
                        else -> "Tap to speak ${readiness.sourceLanguage.name}"
                    },
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            onMicToggle()
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    testTag = "oneway_mic_button"
                )
            }
        }
    }
}
