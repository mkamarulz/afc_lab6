package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors =
  lightColorScheme(
    primary = SlateNavy,
    onPrimary = Color.White,
    primaryContainer = SignalGoldContainer,
    onPrimaryContainer = SignalGoldOnContainer,
    secondary = SignalGold,
    onSecondary = SignalGoldOnContainer,
    secondaryContainer = Color(0xFFF6E7BE),
    onSecondaryContainer = Color(0xFF2B1D00),
    tertiary = EmeraldTransit,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnContainer,
    background = TicketIvory,
    onBackground = SlateInk,
    surface = TicketPaper,
    onSurface = SlateInk,
    surfaceVariant = TicketVariant,
    onSurfaceVariant = Color(0xFF4C4F54),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFCF9),
    surfaceContainer = Color(0xFFF2F0E9),
    surfaceContainerHigh = Color(0xFFECE9E0),
    surfaceContainerHighest = Color(0xFFE5E1D6),
    outline = TicketOutlineStrong,
    outlineVariant = TicketOutline,
    error = FareCoral,
    onError = Color.White,
    errorContainer = FareCoralContainer,
    onErrorContainer = FareCoralOnContainer,
  )

private val DarkColors =
  darkColorScheme(
    primary = SignalGoldBright,
    onPrimary = SignalGoldOnContainer,
    primaryContainer = Color(0xFF3E3008),
    onPrimaryContainer = Color(0xFFFFDF8A),
    secondary = Color(0xFF9FB8D6),
    onSecondary = Color(0xFF0B1C2E),
    secondaryContainer = SlateNavyLight,
    onSecondaryContainer = Color(0xFFD5E4F5),
    tertiary = Color(0xFF5AD4B0),
    onTertiary = Color(0xFF003829),
    tertiaryContainer = Color(0xFF0D4E3D),
    onTertiaryContainer = Color(0xFFC2F5E5),
    background = NightBackground,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLowest = Color(0xFF080E16),
    surfaceContainerLow = Color(0xFF101924),
    surfaceContainer = NightSurface,
    surfaceContainerHigh = Color(0xFF192635),
    surfaceContainerHighest = NightSurfaceVariant,
    outline = Color(0xFF6B7B8F),
    outlineVariant = NightOutline,
    error = Color(0xFFFF9A8B),
    onError = Color(0xFF4F0E06),
    errorContainer = Color(0xFF691E14),
    onErrorContainer = Color(0xFFFFDAD4),
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PyNfcWalletTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColors else LightColors
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
