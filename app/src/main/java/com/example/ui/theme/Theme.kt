package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ElvoraColorTheme(
  val title: String,
  val subtitle: String,
  val lightPrimary: Color,
  val lightSecondary: Color,
  val darkPrimary: Color,
  val darkSecondary: Color,
) {
  EMERALD_GOLD(
    title = "Emerald Bistro",
    subtitle = "Signature ELVORA Emerald & Amber Gold",
    lightPrimary = ElvoraEmeraldBrand,
    lightSecondary = ElvoraAmberDark,
    darkPrimary = ElvoraEmeraldBright,
    darkSecondary = ElvoraAmberLight,
  ),
  ROYAL_INDIGO(
    title = "Royal Indigo",
    subtitle = "Executive Indigo & Sky SaaS",
    lightPrimary = ElvoraIndigoBrand,
    lightSecondary = ElvoraSkyDark,
    darkPrimary = ElvoraIndigoLight,
    darkSecondary = ElvoraSky,
  ),
  SAFFRON_AMBER(
    title = "Saffron Gold",
    subtitle = "Warm Copper Amber & Forest Green",
    lightPrimary = ElvoraAmberSaffron,
    lightSecondary = ElvoraEmeraldBrand,
    darkPrimary = ElvoraAmber,
    darkSecondary = ElvoraEmerald,
  ),
  CRIMSON_PRO(
    title = "Crimson Classic",
    subtitle = "Bold Scarlet & Emerald POS",
    lightPrimary = ElvoraBrandCrimson,
    lightSecondary = ElvoraEmeraldDark,
    darkPrimary = ElvoraCrimsonLight,
    darkSecondary = ElvoraEmeraldBright,
  );

  companion object {
    fun fromName(name: String?): ElvoraColorTheme =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EMERALD_GOLD
  }
}

fun buildElvoraColorScheme(
  darkTheme: Boolean,
  colorTheme: ElvoraColorTheme,
): ColorScheme {
  if (darkTheme) {
    return when (colorTheme) {
      ElvoraColorTheme.EMERALD_GOLD -> darkColorScheme(
        primary = ElvoraEmeraldBright,
        onPrimary = ElvoraObsidian,
        primaryContainer = ElvoraEmeraldContainerDark,
        onPrimaryContainer = ElvoraEmeraldBright,
        secondary = ElvoraAmberLight,
        onSecondary = ElvoraObsidian,
        secondaryContainer = ElvoraAmberContainerDark,
        onSecondaryContainer = ElvoraAmberLight,
        tertiary = ElvoraSky,
        onTertiary = ElvoraObsidian,
        tertiaryContainer = ElvoraSkyContainerDark,
        onTertiaryContainer = ElvoraSky,
      )
      ElvoraColorTheme.ROYAL_INDIGO -> darkColorScheme(
        primary = ElvoraIndigoLight,
        onPrimary = ElvoraObsidian,
        primaryContainer = ElvoraIndigoContainerDark,
        onPrimaryContainer = ElvoraIndigoLight,
        secondary = ElvoraSky,
        onSecondary = ElvoraObsidian,
        secondaryContainer = ElvoraSkyContainerDark,
        onSecondaryContainer = ElvoraSky,
        tertiary = ElvoraEmeraldBright,
        onTertiary = ElvoraObsidian,
        tertiaryContainer = ElvoraEmeraldContainerDark,
        onTertiaryContainer = ElvoraEmeraldBright,
      )
      ElvoraColorTheme.SAFFRON_AMBER -> darkColorScheme(
        primary = ElvoraAmber,
        onPrimary = ElvoraObsidian,
        primaryContainer = ElvoraAmberContainerDark,
        onPrimaryContainer = ElvoraAmberLight,
        secondary = ElvoraEmerald,
        onSecondary = ElvoraObsidian,
        secondaryContainer = ElvoraEmeraldContainerDark,
        onSecondaryContainer = ElvoraEmerald,
        tertiary = ElvoraSky,
        onTertiary = ElvoraObsidian,
        tertiaryContainer = ElvoraSkyContainerDark,
        onTertiaryContainer = ElvoraSky,
      )
      ElvoraColorTheme.CRIMSON_PRO -> darkColorScheme(
        primary = ElvoraCrimsonLight,
        onPrimary = ElvoraObsidian,
        primaryContainer = ElvoraCrimsonContainerDark,
        onPrimaryContainer = ElvoraCrimsonLight,
        secondary = ElvoraEmeraldBright,
        onSecondary = ElvoraObsidian,
        secondaryContainer = ElvoraEmeraldContainerDark,
        onSecondaryContainer = ElvoraEmeraldBright,
        tertiary = ElvoraAmberLight,
        onTertiary = ElvoraObsidian,
        tertiaryContainer = ElvoraAmberContainerDark,
        onTertiaryContainer = ElvoraAmberLight,
      )
    }.copy(
      background = ElvoraObsidian,
      onBackground = ElvoraTextLight,
      surface = ElvoraNavySurface,
      onSurface = ElvoraTextLight,
      surfaceVariant = ElvoraCardDark,
      onSurfaceVariant = ElvoraTextMutedLight,
      surfaceContainerLow = ElvoraNavySurface,
      surfaceContainer = ElvoraCardDark,
      surfaceContainerHigh = ElvoraCardElevatedDark,
      outline = ElvoraBorderDark,
      outlineVariant = ElvoraBorderDark,
      error = ElvoraCrimson,
      onError = ElvoraPureWhite,
      errorContainer = ElvoraCrimsonContainerDark,
      onErrorContainer = ElvoraCrimson,
    )
  }

  return when (colorTheme) {
    ElvoraColorTheme.EMERALD_GOLD -> lightColorScheme(
      primary = ElvoraEmeraldBrand,
      onPrimary = ElvoraPureWhite,
      primaryContainer = ElvoraEmeraldContainerLight,
      onPrimaryContainer = ElvoraTextDark,
      secondary = ElvoraAmberDark,
      onSecondary = ElvoraPureWhite,
      secondaryContainer = ElvoraAmberContainerLight,
      onSecondaryContainer = ElvoraTextDark,
      tertiary = ElvoraRoyalBlue,
      onTertiary = ElvoraPureWhite,
      tertiaryContainer = ElvoraSkyContainerLight,
      onTertiaryContainer = ElvoraTextDark,
      background = ElvoraWarmIvory,
    )
    ElvoraColorTheme.ROYAL_INDIGO -> lightColorScheme(
      primary = ElvoraIndigoBrand,
      onPrimary = ElvoraPureWhite,
      primaryContainer = ElvoraIndigoContainerLight,
      onPrimaryContainer = ElvoraTextDark,
      secondary = ElvoraSkyDark,
      onSecondary = ElvoraPureWhite,
      secondaryContainer = ElvoraSkyContainerLight,
      onSecondaryContainer = ElvoraTextDark,
      tertiary = ElvoraEmeraldBrand,
      onTertiary = ElvoraPureWhite,
      tertiaryContainer = ElvoraEmeraldContainerLight,
      onTertiaryContainer = ElvoraTextDark,
      background = ElvoraIvory,
    )
    ElvoraColorTheme.SAFFRON_AMBER -> lightColorScheme(
      primary = ElvoraAmberSaffron,
      onPrimary = ElvoraPureWhite,
      primaryContainer = ElvoraAmberContainerLight,
      onPrimaryContainer = ElvoraTextDark,
      secondary = ElvoraEmeraldBrand,
      onSecondary = ElvoraPureWhite,
      secondaryContainer = ElvoraEmeraldContainerLight,
      onSecondaryContainer = ElvoraTextDark,
      tertiary = ElvoraRoyalBlue,
      onTertiary = ElvoraPureWhite,
      tertiaryContainer = ElvoraSkyContainerLight,
      onTertiaryContainer = ElvoraTextDark,
      background = ElvoraWarmIvory,
    )
    ElvoraColorTheme.CRIMSON_PRO -> lightColorScheme(
      primary = ElvoraBrandCrimson,
      onPrimary = ElvoraPureWhite,
      primaryContainer = ElvoraCrimsonContainerLight,
      onPrimaryContainer = ElvoraTextDark,
      secondary = ElvoraEmeraldDark,
      onSecondary = ElvoraPureWhite,
      secondaryContainer = ElvoraEmeraldContainerLight,
      onSecondaryContainer = ElvoraTextDark,
      tertiary = ElvoraRoyalBlue,
      onTertiary = ElvoraPureWhite,
      tertiaryContainer = ElvoraStoneLight,
      onTertiaryContainer = ElvoraTextDark,
      background = ElvoraIvory,
    )
  }.copy(
    onBackground = ElvoraTextDark,
    surface = ElvoraPureWhite,
    onSurface = ElvoraTextDark,
    surfaceVariant = ElvoraPureWhite,
    onSurfaceVariant = ElvoraTextMutedDark,
    surfaceContainerLow = ElvoraPureWhite,
    surfaceContainer = ElvoraStoneLight,
    surfaceContainerHigh = ElvoraPureWhite,
    outline = ElvoraBorderLight,
    outlineVariant = ElvoraBorderLight,
    error = ElvoraCrimsonDark,
    onError = ElvoraPureWhite,
    errorContainer = ElvoraCrimsonContainerLight,
    onErrorContainer = ElvoraCrimsonDark,
  )
}

val ElvoraShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun ElvoraTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  colorTheme: ElvoraColorTheme = ElvoraColorTheme.EMERALD_GOLD,
  content: @Composable () -> Unit,
) {
  val colorScheme = buildElvoraColorScheme(darkTheme = darkTheme, colorTheme = colorTheme)
  MaterialTheme(
    colorScheme = colorScheme,
    typography = ElvoraTypography,
    shapes = ElvoraShapes,
    content = content,
  )
}
