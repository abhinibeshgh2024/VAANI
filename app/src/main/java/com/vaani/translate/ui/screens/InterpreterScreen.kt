package com.vaani.translate.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.vaani.translate.domain.model.ActiveSpeaker
import com.vaani.translate.domain.model.ConversationMessage
import com.vaani.translate.domain.model.InterpreterPhase
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.ui.components.AudioWaveformBars
import com.vaani.translate.ui.components.LanguagePairBar
import com.vaani.translate.ui.components.OfflineStatusPill
import com.vaani.translate.ui.components.VaaniEmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterpreterScreen(
    readiness: LanguagePairReadiness,
    phase: InterpreterPhase,
    currentTurn: ActiveSpeaker,
    partialTranscript: String,
    micAmplitude: Float,
    transcript: List<ConversationMessage>,
    errorMessage: String?,
    onBack: () -> Unit,
    onSelectSource: () -> Unit,
    onSelectTarget: () -> Unit,
    onSwapLanguages: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSwitchTurn: () -> Unit,
    onSpeak: (String, String) -> Unit,
    onOpenPacks: () -> Unit
) {
    val context = LocalContext.current
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStart()
    }

    val currentSpeakerLang = if (currentTurn == ActiveSpeaker.PERSON_A) {
        readiness.sourceLanguage
    } else {
        readiness.targetLanguage
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Continuous Interpreter") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("interpreter_back")) {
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
                    Spacer(modifier = Modifier.width(8.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LanguagePairBar(
                source = readiness.sourceLanguage,
                target = readiness.targetLanguage,
                onSelectSource = onSelectSource,
                onSelectTarget = onSelectTarget,
                onSwap = onSwapLanguages
            )

            // Live Phase & Speaker Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = if (phase == InterpreterPhase.LISTENING) 0.7f else 0.45f
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = phase.label.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Speaker: ${if (currentTurn == ActiveSpeaker.PERSON_A) "Person A" else "Person B"} (${currentSpeakerLang.name})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AudioWaveformBars(
                        isActive = phase == InterpreterPhase.LISTENING || phase == InterpreterPhase.SPEAKING,
                        amplitude = micAmplitude
                    )
                    if (partialTranscript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = partialTranscript,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (phase) {
                            InterpreterPhase.IDLE -> {
                                Button(
                                    onClick = {
                                        val ok = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (ok) onStart() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("interpreter_start_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Interpreter")
                                }
                            }

                            InterpreterPhase.PAUSED -> {
                                Button(
                                    onClick = onResume,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("interpreter_resume_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Resume")
                                }
                                OutlinedButton(onClick = onStop, shape = CircleShape) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop")
                                }
                            }

                            else -> {
                                FilledTonalButton(
                                    onClick = onPause,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("interpreter_pause_button")
                                ) {
                                    Icon(Icons.Rounded.Pause, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pause")
                                }
                                Button(
                                    onClick = onStop,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.testTag("interpreter_stop_button")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop")
                                }
                            }
                        }
                        IconButton(
                            onClick = onSwitchTurn,
                            modifier = Modifier.testTag("interpreter_switch_turn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Switch speaker turn"
                            )
                        }
                    }
                }
            }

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

            Text(
                text = "Session transcript",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (transcript.isEmpty()) {
                VaaniEmptyState(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Ready to interpret",
                    subtitle = "Automatically segments speech locally, translates on-device, and waits for voice output to finish before listening again.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(transcript.reversed(), key = { it.id }) { msg ->
                        val srcName = LanguageCatalogue.getByCode(msg.sourceLangCode).name
                        val tgtName = LanguageCatalogue.getByCode(msg.targetLangCode).name
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (msg.speaker == ActiveSpeaker.PERSON_A) "Person A" else "Person B"} • $srcName → $tgtName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = msg.originalText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = msg.translatedText,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = { onSpeak(msg.translatedText, msg.targetLangCode) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_play_audio),
                                        modifier = Modifier.size(20.dp)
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
