package com.habibium.prayerfirst.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Fallback when dynamic color is off: Material tonal-spot scheme from seed #00695C.

internal val LightColorScheme = lightColorScheme(
  primary = Color(0xFF006B5E),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFF9FF2E1),
  onPrimaryContainer = Color(0xFF005046),
  inversePrimary = Color(0xFF83D5C5),
  secondary = Color(0xFF4A635E),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFCDE8E1),
  onSecondaryContainer = Color(0xFF334B46),
  tertiary = Color(0xFF446279),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFFCAE6FF),
  onTertiaryContainer = Color(0xFF2C4A60),
  background = Color(0xFFF4FBF8),
  onBackground = Color(0xFF171D1B),
  surface = Color(0xFFF4FBF8),
  onSurface = Color(0xFF171D1B),
  surfaceVariant = Color(0xFFDAE5E1),
  onSurfaceVariant = Color(0xFF3F4946),
  surfaceTint = Color(0xFF006B5E),
  inverseSurface = Color(0xFF2B3230),
  inverseOnSurface = Color(0xFFECF2EF),
  error = Color(0xFFBA1A1A),
  onError = Color(0xFFFFFFFF),
  errorContainer = Color(0xFFFFDAD6),
  onErrorContainer = Color(0xFF93000A),
  outline = Color(0xFF6F7976),
  outlineVariant = Color(0xFFBEC9C5),
  scrim = Color(0xFF000000),
  surfaceBright = Color(0xFFF4FBF8),
  surfaceContainer = Color(0xFFE9EFEC),
  surfaceContainerHigh = Color(0xFFE3EAE6),
  surfaceContainerHighest = Color(0xFFDEE4E1),
  surfaceContainerLow = Color(0xFFEFF5F2),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceDim = Color(0xFFD5DBD8),
  primaryFixed = Color(0xFF9FF2E1),
  primaryFixedDim = Color(0xFF83D5C5),
  onPrimaryFixed = Color(0xFF00201B),
  onPrimaryFixedVariant = Color(0xFF005046),
  secondaryFixed = Color(0xFFCDE8E1),
  secondaryFixedDim = Color(0xFFB1CCC5),
  onSecondaryFixed = Color(0xFF06201B),
  onSecondaryFixedVariant = Color(0xFF334B46),
  tertiaryFixed = Color(0xFFCAE6FF),
  tertiaryFixedDim = Color(0xFFACCAE5),
  onTertiaryFixed = Color(0xFF001E30),
  onTertiaryFixedVariant = Color(0xFF2C4A60),
)

internal val DarkColorScheme = darkColorScheme(
  primary = Color(0xFF83D5C5),
  onPrimary = Color(0xFF003730),
  primaryContainer = Color(0xFF005046),
  onPrimaryContainer = Color(0xFF9FF2E1),
  inversePrimary = Color(0xFF006B5E),
  secondary = Color(0xFFB1CCC5),
  onSecondary = Color(0xFF1C3530),
  secondaryContainer = Color(0xFF334B46),
  onSecondaryContainer = Color(0xFFCDE8E1),
  tertiary = Color(0xFFACCAE5),
  onTertiary = Color(0xFF133348),
  tertiaryContainer = Color(0xFF2C4A60),
  onTertiaryContainer = Color(0xFFCAE6FF),
  background = Color(0xFF0E1513),
  onBackground = Color(0xFFDEE4E1),
  surface = Color(0xFF0E1513),
  onSurface = Color(0xFFDEE4E1),
  surfaceVariant = Color(0xFF3F4946),
  onSurfaceVariant = Color(0xFFBEC9C5),
  surfaceTint = Color(0xFF83D5C5),
  inverseSurface = Color(0xFFDEE4E1),
  inverseOnSurface = Color(0xFF2B3230),
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF93000A),
  onErrorContainer = Color(0xFFFFDAD6),
  outline = Color(0xFF899390),
  outlineVariant = Color(0xFF3F4946),
  scrim = Color(0xFF000000),
  surfaceBright = Color(0xFF343B39),
  surfaceContainer = Color(0xFF1B211F),
  surfaceContainerHigh = Color(0xFF252B2A),
  surfaceContainerHighest = Color(0xFF303634),
  surfaceContainerLow = Color(0xFF171D1B),
  surfaceContainerLowest = Color(0xFF090F0E),
  surfaceDim = Color(0xFF0E1513),
  primaryFixed = Color(0xFF9FF2E1),
  primaryFixedDim = Color(0xFF83D5C5),
  onPrimaryFixed = Color(0xFF00201B),
  onPrimaryFixedVariant = Color(0xFF005046),
  secondaryFixed = Color(0xFFCDE8E1),
  secondaryFixedDim = Color(0xFFB1CCC5),
  onSecondaryFixed = Color(0xFF06201B),
  onSecondaryFixedVariant = Color(0xFF334B46),
  tertiaryFixed = Color(0xFFCAE6FF),
  tertiaryFixedDim = Color(0xFFACCAE5),
  onTertiaryFixed = Color(0xFF001E30),
  onTertiaryFixedVariant = Color(0xFF2C4A60),
)

/** Amber roles Material lacks, from the tonal palette of #B86E00; used for a period running low. */
@Immutable
data class WarningColors(val warning: Color, val warningContainer: Color, val onWarningContainer: Color)

internal val LightWarningColors = WarningColors(
  warning = Color(0xFF8B5000),
  warningContainer = Color(0xFFFFDCBE),
  onWarningContainer = Color(0xFF2C1600),
)

internal val DarkWarningColors = WarningColors(
  warning = Color(0xFFFFB870),
  warningContainer = Color(0xFF6A3C00),
  onWarningContainer = Color(0xFFFFDCBE),
)

val LocalWarningColors = staticCompositionLocalOf { LightWarningColors }
