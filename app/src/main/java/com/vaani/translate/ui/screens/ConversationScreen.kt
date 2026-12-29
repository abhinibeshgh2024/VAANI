package com.vaani.translate.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.vaani.translate.domain.model.ActiveSpeaker
import com.vaani.translate.domain.model.ConversationMessage
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.ui.components.AudioWaveformBars
import com.vaani.translate.ui.components.OfflineStatusPill
import com.vaani.translate.ui.components.PulsingMicButton
import com.vaani.translate.ui.components.copyTextToClipboard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    sourceLangCode: String,
    targetLangCode: String,
    readiness: LanguagePairReadiness,
    activeSpeaker: ActiveSpeaker,
    isListening: Boolean,
    micAmplitude: Float,
    partialTranscript: String,
    messages: List<ConversationMessage>,
    errorMessage: String?,
    onBack: () -> Unit,
    onSelectPersonA: () -> Unit,
    onSelectPersonB: () -> Unit,
    onSwapLanguages: () -> Unit,
    onMicPress: (ActiveSpeaker) -> Unit,
    onSendText: (ActiveSpeaker, String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onClear: () -> Unit,
    onOpenPacks: () -> Unit
) {
    val context = LocalContext.current
    val personALang = LanguageCatalogue.getByCode(sourceLangCode)
    val personBLang = LanguageCatalogue.getByCode(targetLangCode)

    var pendingSpeaker by remember { mutableStateOf(ActiveSpeaker.NONE) }
    var textDraftA by remember { mutableStateOf("") }
    var textDraftB by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingSpeaker != ActiveSpeaker.NONE) {
            onMicPress(pendingSpeaker)
        }
        pendingSpeaker = ActiveSpeaker.NONE
    }

    fun requestMicAndToggle(speaker: ActiveSpeaker) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            onMicPress(speaker)
        } else {
            pendingSpeaker = speaker
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Two-Way Conversation", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Alternating offline turn-taking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("conversation_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    OfflineStatusPill(
                        status = readiness.overallStatus,
                        onClick = onOpenPacks
                    )
                    IconButton(onClick = onSwapLanguages) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.cd_swap_languages)
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear conversation"
                            )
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = errorMessage,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Person A (Top half panel)
            ConversationParticipantPanel(
                label = "Person A",
                languageName = "${personALang.name} (${personALang.nativeName})",
                isListening = isListening && activeSpeaker == ActiveSpeaker.PERSON_A,
                micAmplitude = micAmplitude,
                partialText = if (activeSpeaker == ActiveSpeaker.PERSON_A) partialTranscript else "",
                latestMessage = messages.lastOrNull { it.speaker == ActiveSpeaker.PERSON_A },
                draftText = textDraftA,
                onDraftChange = { textDraftA = it },
                onSendText = {
                    if (textDraftA.isNotBlank()) {
                        onSendText(ActiveSpeaker.PERSON_A, textDraftA)
                        textDraftA = ""
                    }
                },
                onSelectLanguage = onSelectPersonA,
                onMicClick = { requestMicAndToggle(ActiveSpeaker.PERSON_A) },
                onSpeak = onSpeak,
                onCopy = { copyTextToClipboard(context, "Translation", it) },
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                testTagPrefix = "person_a",
                modifier = Modifier.weight(1f)
            )

            // Scrollable shared message history strip when multiple turns exist
            if (messages.size > 2) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    LazyColumn(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(messages.dropLast(1), key = { it.id }) { msg ->
                            Text(
                                text = "${if (msg.speaker == ActiveSpeaker.PERSON_A) "A" else "B"}: ${msg.originalText} → ${msg.translatedText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Person B (Bottom half panel)
            ConversationParticipantPanel(
                label = "Person B",
                languageName = "${personBLang.name} (${personBLang.nativeName})",
                isListening = isListening && activeSpeaker == ActiveSpeaker.PERSON_B,
                micAmplitude = micAmplitude,
                partialText = if (activeSpeaker == ActiveSpeaker.PERSON_B) partialTranscript else "",
                latestMessage = messages.lastOrNull { it.speaker == ActiveSpeaker.PERSON_B },
                draftText = textDraftB,
                onDraftChange = { textDraftB = it },
                onSendText = {
                    if (textDraftB.isNotBlank()) {
                        onSendText(ActiveSpeaker.PERSON_B, textDraftB)
                        textDraftB = ""
                    }
                },
                onSelectLanguage = onSelectPersonB,
                onMicClick = { requestMicAndToggle(ActiveSpeaker.PERSON_B) },
                onSpeak = onSpeak,
                onCopy = { copyTextToClipboard(context, "Translation", it) },
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                testTagPrefix = "person_b",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ConversationParticipantPanel(
    label: String,
    languageName: String,
    isListening: Boolean,
    micAmplitude: Float,
    partialText: String,
    latestMessage: ConversationMessage?,
    draftText: String,
    onDraftChange: (String) -> Unit,
    onSendText: () -> Unit,
    onSelectLanguage: () -> Unit,
    onMicClick: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onCopy: (String) -> Unit,
    containerColor: androidx.compose.ui.graphics.Color,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .clickable(onClick = onSelectLanguage)
                        .testTag("${testTagPrefix}_lang_button"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "$label • $languageName",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isListening) {
                    AudioWaveformBars(isActive = true, amplitude = micAmplitude)
                }
            }

            // Spoken & translated output
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                when {
                    partialText.isNotBlank() -> {
                        Text(
                            text = partialText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    latestMessage != null -> {
                        Text(
                            text = latestMessage.originalText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = latestMessage.translatedText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row {
                            IconButton(
                                onClick = {
                                    onSpeak(latestMessage.translatedText, latestMessage.targetLangCode)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_play_audio),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onCopy(latestMessage.translatedText) }) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_text),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "Tap the mic or type below to speak in this turn.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Input & Mic control bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = onDraftChange,
                    placeholder = { Text("Type text...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_text_input"),
                    trailingIcon = {
                        IconButton(
                            onClick = onSendText,
                            enabled = draftText.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Translate typed message"
                            )
                        }
                    }
                )
                PulsingMicButton(
                    isListening = isListening,
                    enabled = true,
                    amplitude = micAmplitude,
                    label = if (isListening) "Stop" else "Speak",
                    onClick = onMicClick,
                    size = 58.dp,
                    testTag = "${testTagPrefix}_mic_button"
                )
            }
        }
    }
}
