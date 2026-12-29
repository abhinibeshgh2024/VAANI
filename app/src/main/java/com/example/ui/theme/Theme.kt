package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val VaaniLightColorScheme = lightColorScheme(
    primary = VaaniVioletPrimary,
    onPrimary = VaaniOnPrimary,
    primaryContainer = VaaniPrimaryContainer,
    onPrimaryContainer = VaaniOnPrimaryContainer,
    secondary = VaaniLavenderSecondary,
    onSecondary = VaaniOnSecondary,
    secondaryContainer = VaaniSecondaryContainer,
    onSecondaryContainer = VaaniOnSecondaryContainer,
    tertiary = VaaniTertiary,
    onTertiary = VaaniOnTertiary,
    tertiaryContainer = VaaniTertiaryContainer,
    onTertiaryContainer = VaaniOnTertiaryContainer,
    background = VaaniLightBackground,
    onBackground = VaaniLightOnSurface,
    surface = VaaniLightSurface,
    onSurface = VaaniLightOnSurface,
    surfaceVariant = VaaniLightSurfaceVariant,
    onSurfaceVariant = VaaniLightOnSurfaceVariant,
    surfaceContainerLowest = VaaniLightSurfaceContainerLowest,
    surfaceContainerLow = VaaniLightSurfaceContainerLow,
    surfaceContainer = VaaniLightSurfaceContainer,
    surfaceContainerHigh = VaaniLightSurfaceContainerHigh,
    surfaceContainerHighest = VaaniLightSurfaceContainerHighest,
    outline = VaaniLightOutline,
    outlineVariant = VaaniLightOutlineVariant,
    error = StatusErrorRed,
    errorContainer = StatusErrorContainerLight
)

private val VaaniDarkColorScheme = darkColorScheme(
    primary = VaaniDarkPrimary,
    onPrimary = VaaniDarkOnPrimary,
    primaryContainer = VaaniDarkPrimaryContainer,
    onPrimaryContainer = VaaniDarkOnPrimaryContainer,
    secondary = VaaniDarkSecondary,
    onSecondary = VaaniDarkOnSecondary,
    secondaryContainer = VaaniDarkSecondaryContainer,
    onSecondaryContainer = VaaniDarkOnSecondaryContainer,
    tertiary = VaaniDarkTertiary,
    onTertiary = VaaniDarkOnTertiary,
    tertiaryContainer = VaaniDarkTertiaryContainer,
    onTertiaryContainer = VaaniDarkOnTertiaryContainer,
    background = VaaniDarkBackground,
    onBackground = VaaniDarkOnSurface,
    surface = VaaniDarkSurface,
    onSurface = VaaniDarkOnSurface,
    surfaceVariant = VaaniDarkSurfaceVariant,
    onSurfaceVariant = VaaniDarkOnSurfaceVariant,
    surfaceContainerLowest = VaaniDarkSurfaceContainerLowest,
    surfaceContainerLow = VaaniDarkSurfaceContainerLow,
    surfaceContainer = VaaniDarkSurfaceContainer,
    surfaceContainerHigh = VaaniDarkSurfaceContainerHigh,
    surfaceContainerHighest = VaaniDarkSurfaceContainerHighest,
    outline = VaaniDarkOutline,
    outlineVariant = VaaniDarkOutlineVariant,
    error = StatusErrorTextDark,
    errorContainer = StatusErrorContainerDark
)

val VaaniShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VaaniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> VaaniDarkColorScheme
        else -> VaaniLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = VaaniShapes,
        content = content
    )
}
