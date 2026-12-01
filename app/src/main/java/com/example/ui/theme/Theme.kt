package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = OnEmeraldPrimaryDark,
  primaryContainer = EmeraldContainerDark,
  onPrimaryContainer = OnEmeraldContainerDark,
  secondary = BrassSecondaryDark,
  onSecondary = OnBrassSecondaryDark,
  secondaryContainer = BrassContainerDark,
  onSecondaryContainer = OnBrassContainerDark,
  tertiary = SlateTertiaryDark,
  onTertiary = OnSlateTertiaryDark,
  tertiaryContainer = SlateContainerDark,
  onTertiaryContainer = OnSlateContainerDark,
  background = ObsidianBackground,
  onBackground = OnObsidianBackground,
  surface = ObsidianSurface,
  onSurface = OnObsidianBackground,
  surfaceVariant = ObsidianSurfaceVariant,
  onSurfaceVariant = OnObsidianSurfaceVariant,
  outline = ObsidianOutline,
  outlineVariant = ObsidianSurfaceVariant,
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = OnEmeraldPrimary,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = BrassSecondary,
  onSecondary = OnBrassSecondary,
  secondaryContainer = BrassContainer,
  onSecondaryContainer = OnBrassContainer,
  tertiary = SlateTertiary,
  onTertiary = OnSlateTertiary,
  tertiaryContainer = SlateContainer,
  onTertiaryContainer = OnSlateContainer,
  background = PaperBackground,
  onBackground = OnPaperBackground,
  surface = PaperSurface,
  onSurface = OnPaperBackground,
  surfaceVariant = PaperSurfaceVariant,
  onSurfaceVariant = OnPaperSurfaceVariant,
  outline = HairlineOutline,
  outlineVariant = HairlineOutlineVariant,
  error = ErrorRed,
  errorContainer = ErrorContainerLight,
)

val AppShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TaxInvoiceTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
