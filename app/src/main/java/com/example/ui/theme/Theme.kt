package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = CoralSpark,
    onPrimary = Color.White,
    primaryContainer = WarmBlushContainer,
    onPrimaryContainer = WarmBlushOnContainer,
    secondary = WarmSunset,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDE5),
    onSecondaryContainer = Color(0xFF4A1B08),
    tertiary = SafeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SafeEmeraldContainer,
    onTertiaryContainer = Color(0xFF043A24),
    background = WarmCream,
    onBackground = Color(0xFF1F1619),
    surface = WarmCream,
    onSurface = Color(0xFF1F1619),
    surfaceVariant = SoftRoseSurface,
    onSurfaceVariant = Color(0xFF5D4B51),
    outline = Color(0xFFE3CCD1),
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralSparkDark,
    onPrimary = Color(0xFF3E000D),
    primaryContainer = DeepRose,
    onPrimaryContainer = WarmBlushContainer,
    secondary = WarmSunset,
    onSecondary = Color(0xFF3A1200),
    secondaryContainer = Color(0xFF5C2610),
    onSecondaryContainer = Color(0xFFFFEDE5),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF00391C),
    tertiaryContainer = Color(0xFF0B5233),
    onTertiaryContainer = SafeEmeraldContainer,
    background = VelvetObsidian,
    onBackground = Color(0xFFF6ECF0),
    surface = VelvetCardDark,
    onSurface = Color(0xFFF6ECF0),
    surfaceVariant = PlumSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBBBC2),
    outline = Color(0xFF4E3F4B),
)

@Composable
fun NearSparkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NearSparkTypography,
        content = content,
    )
}
