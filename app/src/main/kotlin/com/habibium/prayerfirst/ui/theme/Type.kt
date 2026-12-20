package com.habibium.prayerfirst.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.habibium.prayerfirst.R

// res/font/google_sans_flex.ttf is Google Sans Flex (SIL OFL 1.1) subset to Latin with the
// slnt and wdth axes pinned; opsz, wght and ROND stay variable.

private val Weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)

private fun googleSansFlex(opticalSize: Float, roundness: Float = 0f): FontFamily = FontFamily(
  Weights.map { weight ->
    Font(
      resId = R.font.google_sans_flex,
      weight = weight,
      variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("ROND", roundness),
      ),
    )
  },
)

val GoogleSansFlexText: FontFamily = googleSansFlex(opticalSize = 18f)

val GoogleSansFlexDisplay: FontFamily = googleSansFlex(opticalSize = 72f)

/** Fully rounded cut for hero numerals, as in Pixel Clock. */
val GoogleSansFlexRounded: FontFamily = googleSansFlex(opticalSize = 96f, roundness = 100f)

private fun TextStyle.display() = copy(fontFamily = GoogleSansFlexDisplay)

private fun TextStyle.text() = copy(fontFamily = GoogleSansFlexText)

internal val PrayerFirstTypography: Typography = Typography().run {
  copy(
    displayLarge = displayLarge.display(),
    displayMedium = displayMedium.display(),
    displaySmall = displaySmall.display(),
    headlineLarge = headlineLarge.display(),
    headlineMedium = headlineMedium.display(),
    headlineSmall = headlineSmall.display(),
    titleLarge = titleLarge.text(),
    titleMedium = titleMedium.text(),
    titleSmall = titleSmall.text(),
    bodyLarge = bodyLarge.text(),
    bodyMedium = bodyMedium.text(),
    bodySmall = bodySmall.text(),
    labelLarge = labelLarge.text(),
    labelMedium = labelMedium.text(),
    labelSmall = labelSmall.text(),
    displayLargeEmphasized = displayLargeEmphasized.display(),
    displayMediumEmphasized = displayMediumEmphasized.display(),
    displaySmallEmphasized = displaySmallEmphasized.display(),
    headlineLargeEmphasized = headlineLargeEmphasized.display(),
    headlineMediumEmphasized = headlineMediumEmphasized.display(),
    headlineSmallEmphasized = headlineSmallEmphasized.display(),
    titleLargeEmphasized = titleLargeEmphasized.text(),
    titleMediumEmphasized = titleMediumEmphasized.text(),
    titleSmallEmphasized = titleSmallEmphasized.text(),
    bodyLargeEmphasized = bodyLargeEmphasized.text(),
    bodyMediumEmphasized = bodyMediumEmphasized.text(),
    bodySmallEmphasized = bodySmallEmphasized.text(),
    labelLargeEmphasized = labelLargeEmphasized.text(),
    labelMediumEmphasized = labelMediumEmphasized.text(),
    labelSmallEmphasized = labelSmallEmphasized.text(),
  )
}
