package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SemanticWalletColors(
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val terminalBackground: Color,
    val terminalInk: Color,
    val terminalMuted: Color,
    val sectionRule: Color
)

private val LightSemanticColors = SemanticWalletColors(
    positive = PositiveEmerald,
    positiveContainer = PositiveSurface,
    warning = BronzeTertiary,
    warningContainer = WarningSurface,
    info = PetroleumTeal,
    infoContainer = InfoSurface,
    terminalBackground = TerminalBg,
    terminalInk = TerminalInk,
    terminalMuted = TerminalMuted,
    sectionRule = OutlineRule
)

private val DarkSemanticColors = SemanticWalletColors(
    positive = PositiveLight,
    positiveContainer = PositiveDarkContainer,
    warning = BronzeLight,
    warningContainer = BronzeDarkContainer,
    info = TealLight,
    infoContainer = TealDarkContainer,
    terminalBackground = Color(0xFF0B0C0E),
    terminalInk = ObsidianText,
    terminalMuted = ObsidianMutedText,
    sectionRule = ObsidianOutline
)

val LocalWalletSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val PatronLightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = InkOnPrimary,
    primaryContainer = GoldAccentContainer,
    onPrimaryContainer = OnGoldAccentContainer,
    secondary = PetroleumTeal,
    onSecondary = Color.White,
    secondaryContainer = InfoSurface,
    onSecondaryContainer = PetroleumTeal,
    tertiary = BronzeTertiary,
    onTertiary = Color.White,
    tertiaryContainer = WarningSurface,
    onTertiaryContainer = BronzeTertiary,
    background = StonePaperBackground,
    onBackground = InkPrimary,
    surface = CrispCardSurface,
    onSurface = InkPrimary,
    surfaceVariant = DossierSurfaceContainer,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = CrispCardSurface,
    surfaceContainerLow = CrispCardSurface,
    surfaceContainer = DossierSurfaceContainer,
    surfaceContainerHigh = DossierSurfaceContainerHigh,
    outline = OutlineRule,
    outlineVariant = OutlineSubtle,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSurface,
    onErrorContainer = ErrorCrimson
)

private val PatronDarkColorScheme = darkColorScheme(
    primary = GoldAccentContainer,
    onPrimary = InkPrimary,
    primaryContainer = GoldAccentContainer,
    onPrimaryContainer = InkPrimary,
    secondary = TealLight,
    onSecondary = InkPrimary,
    secondaryContainer = TealDarkContainer,
    onSecondaryContainer = TealLight,
    tertiary = BronzeLight,
    onTertiary = InkPrimary,
    tertiaryContainer = BronzeDarkContainer,
    onTertiaryContainer = BronzeLight,
    background = ObsidianBackground,
    onBackground = ObsidianText,
    surface = ObsidianSurface,
    onSurface = ObsidianText,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = ObsidianMutedText,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianHigh,
    error = ErrorLight,
    onError = InkPrimary,
    errorContainer = ErrorDarkContainer,
    onErrorContainer = ErrorLight
)

private val PatronShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

@Composable
fun PatronWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PatronDarkColorScheme else PatronLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalWalletSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PatronTypography,
            shapes = PatronShapes,
            content = content
        )
    }
}
