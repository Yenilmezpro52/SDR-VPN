package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.ThemeMode

private val SdrDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF002026),
    primaryContainer = CyanMuted,
    onPrimaryContainer = ElectricCyan,
    secondary = EmeraldSignal,
    onSecondary = Color(0xFF002110),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldSignal,
    tertiary = AmberSignal,
    onTertiary = Color(0xFF281900),
    background = VoidObsidian,
    onBackground = TextPrimaryDark,
    surface = DeepSlate,
    onSurface = TextPrimaryDark,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = DeepSlate,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = Color(0xFF1A2940),
    outline = SlateBorder,
    outlineVariant = Color(0xFF19273C),
    error = CoralAlert,
    onError = Color(0xFF330000)
)

private val SdrLightColorScheme = lightColorScheme(
    primary = DeepOcean,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0ECFF),
    onPrimaryContainer = Color(0xFF002B45),
    secondary = DeepEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF7DF),
    onSecondaryContainer = Color(0xFF003118),
    tertiary = Color(0xFFB26A00),
    onTertiary = Color.White,
    background = FrostWhite,
    onBackground = TextPrimaryLight,
    surface = FrostSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = FrostSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = FrostSurface,
    surfaceContainerLow = Color(0xFFF0F5FA),
    surfaceContainer = FrostSurfaceVariant,
    surfaceContainerHigh = Color(0xFFDCE6F2),
    outline = Color(0xFFB8C7D9),
    outlineVariant = Color(0xFFD6E1EE),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

@Composable
fun SdrVpnTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) SdrDarkColorScheme else SdrLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SdrTypography,
        content = content
    )
}
