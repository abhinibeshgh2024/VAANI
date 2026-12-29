package com.vaani.translate.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainerDark
import com.example.ui.theme.StatusAmberContainerLight
import com.example.ui.theme.StatusAmberTextDark
import com.example.ui.theme.StatusErrorContainerDark
import com.example.ui.theme.StatusErrorContainerLight
import com.example.ui.theme.StatusErrorRed
import com.example.ui.theme.StatusErrorTextDark
import com.example.ui.theme.StatusReadyContainerDark
import com.example.ui.theme.StatusReadyContainerLight
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyTextDark
import com.vaani.translate.domain.model.LanguageInfo
import com.vaani.translate.domain.model.LanguagePairReadiness
import com.vaani.translate.domain.model.OfflineReadinessStatus

/**
 * Minimal Vaani Translate logo: clean speech circle paired with subtle wave bars.
 */
@Composable
fun VaaniLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    glyphColor: Color = MaterialTheme.colorScheme.onPrimary,
    accentColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    val cd = stringResource(R.string.cd_vaani_logo)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(containerColor)
            .semantics { contentDescription = cd },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.2f)) {
            val w = this.size.width
            val h = this.size.height
            drawCircle(
                color = glyphColor,
                radius = w * 0.36f,
                center = Offset(w * 0.42f, h * 0.46f),
                style = Stroke(width = w * 0.09f)
            )
            // Subtle speech sound-wave bars
            val barW = w * 0.09f
            val heights = listOf(0.28f, 0.56f, 0.36f)
            heights.forEachIndexed { idx, frac ->
                val x = w * (0.64f + idx * 0.14f)
                val barH = h * frac
                drawRoundRect(
                    color = if (idx == 1) accentColor else glyphColor,
                    topLeft = Offset(x, (h - barH) / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
    }
}

@Composable
fun readinessColors(
    status: OfflineReadinessStatus,
    darkTheme: Boolean = isSystemInDarkTheme()
): Pair<Color, Color> {
    return when (status) {
        OfflineReadinessStatus.OFFLINE_READY -> if (darkTheme) {
            StatusReadyContainerDark to StatusReadyTextDark
        } else {
            StatusReadyContainerLight to StatusReadyGreen
        }

        OfflineReadinessStatus.DOWNLOADING_MODELS,
        OfflineReadinessStatus.PARTIALLY_READY,
        OfflineReadinessStatus.OFFLINE_VOICE_UNAVAILABLE,
        OfflineReadinessStatus.SPEECH_UNAVAILABLE -> if (darkTheme) {
            StatusAmberContainerDark to StatusAmberTextDark
        } else {
            StatusAmberContainerLight to StatusAmber
        }

        OfflineReadinessStatus.MODELS_MISSING,
        OfflineReadinessStatus.TRANSLATION_UNAVAILABLE -> if (darkTheme) {
            StatusErrorContainerDark to StatusErrorTextDark
        } else {
            StatusErrorContainerLight to StatusErrorRed
        }
    }
}

@Composable
fun OfflineStatusPill(
    status: OfflineReadinessStatus,
    offlineOnlyMode: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = readinessColors(status)
    val icon = when (status) {
        OfflineReadinessStatus.OFFLINE_READY -> Icons.Rounded.CheckCircle
        OfflineReadinessStatus.DOWNLOADING_MODELS -> Icons.Rounded.Downloading
        OfflineReadinessStatus.TRANSLATION_UNAVAILABLE -> Icons.Rounded.ErrorOutline
        OfflineReadinessStatus.MODELS_MISSING -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.CloudOff
    }
    val label = if (offlineOnlyMode && status == OfflineReadinessStatus.OFFLINE_READY) {
        "Offline-Only • Ready"
    } else {
        status.shortLabel
    }

    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = CircleShape,
        color = bg,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OfflineReadinessCard(
    readiness: LanguagePairReadiness,
    offlineOnlyMode: Boolean,
    onManagePacks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = readinessColors(readiness.overallStatus)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onManagePacks)
            .testTag("offline_readiness_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfflineStatusPill(
                    status = readiness.overallStatus,
                    offlineOnlyMode = offlineOnlyMode
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Packs",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(R.string.cd_open_packs),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = readiness.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniCapabilityDot(
                    label = "ASR",
                    active = readiness.sourceAsrInstalled,
                    unavailable = !readiness.sourceAsrSupported,
                    activeBg = bg,
                    activeFg = fg,
                    modifier = Modifier.weight(1f)
                )
                MiniCapabilityDot(
                    label = "Translate",
                    active = readiness.canTranslateOfflineText,
                    unavailable = !readiness.translationSupported,
                    activeBg = bg,
                    activeFg = fg,
                    modifier = Modifier.weight(1f)
                )
                MiniCapabilityDot(
                    label = "Voice",
                    active = readiness.targetOfflineVoiceAvailable,
                    unavailable = false,
                    activeBg = bg,
                    activeFg = fg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniCapabilityDot(
    label: String,
    active: Boolean,
    unavailable: Boolean,
    activeBg: Color,
    activeFg: Color,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        active -> StatusReadyGreen
        unavailable -> MaterialTheme.colorScheme.outline
        else -> StatusAmber
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (active) activeBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LanguagePairBar(
    source: LanguageInfo,
    target: LanguageInfo,
    onSelectSource: () -> Unit,
    onSelectTarget: () -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LanguagePillButton(
                language = source,
                onClick = onSelectSource,
                modifier = Modifier
                    .weight(1f)
                    .testTag("source_lang_button")
            )
            IconButton(
                onClick = onSwap,
                modifier = Modifier.testTag("swap_languages_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_swap_languages),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            LanguagePillButton(
                language = target,
                onClick = onSelectTarget,
                modifier = Modifier
                    .weight(1f)
                    .testTag("target_lang_button")
            )
        }
    }
}

@Composable
fun LanguagePillButton(
    language: LanguageInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = language.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = language.nativeName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PulsingMicButton(
    isListening: Boolean,
    enabled: Boolean,
    amplitude: Float,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    testTag: String = "mic_button"
) {
    val infinite = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val dynamicScale = if (isListening) pulse + (amplitude * 0.22f) else 1f
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerHighest
        isListening -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        isListening -> Color.White
        else -> MaterialTheme.colorScheme.onPrimary
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size + 28.dp)
        ) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .size(size)
                        .scale(dynamicScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.22f))
                )
            }
            Surface(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onClick)
                    .testTag(testTag),
                shape = CircleShape,
                color = container,
                shadowElevation = if (isListening) 6.dp else 2.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            !enabled -> Icons.Rounded.MicOff
                            isListening -> Icons.Rounded.Stop
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = stringResource(
                            if (isListening) R.string.cd_stop_listening else R.string.cd_start_listening
                        ),
                        tint = content,
                        modifier = Modifier.size(size * 0.42f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun AudioWaveformBars(
    isActive: Boolean,
    amplitude: Float,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_phase"
    )
    Canvas(
        modifier = modifier
            .height(28.dp)
            .width(110.dp)
    ) {
        val bars = 11
        val gap = size.width / (bars * 2f - 1f)
        val mid = size.height / 2f
        for (i in 0 until bars) {
            val distFromCenter = 1f - kotlin.math.abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f)
            val anim = if (isActive) {
                (0.28f + 0.72f * distFromCenter * (0.4f + amplitude * 0.6f + 0.3f * kotlin.math.sin((phase + i * 0.25f) * 6.28f).toFloat().let { (it + 1f) / 2f }))
            } else {
                0.16f + 0.14f * distFromCenter
            }
            val barH = (size.height * anim).coerceIn(4.dp.toPx(), size.height)
            val x = i * gap * 2f + gap / 2f
            drawLine(
                color = if (isActive) color else color.copy(alpha = 0.35f),
                start = Offset(x, mid - barH / 2f),
                end = Offset(x, mid + barH / 2f),
                strokeWidth = gap.coerceAtLeast(3.dp.toPx()),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun CapabilityBadge(
    label: String,
    supported: Boolean,
    installed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val (bg, fg) = when {
        installed -> if (isDark) StatusReadyContainerDark to StatusReadyTextDark else StatusReadyContainerLight to StatusReadyGreen
        supported -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun VaaniEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(20.dp))
            action()
        }
    }
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    if (text.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}
