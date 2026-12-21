package com.habibium.prayerfirst.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.hijriDateText
import java.text.NumberFormat
import java.util.Locale

/**
 * The top of Today on a live sky. With a [ring] size the countdown ring sits beside the dates;
 * without one, a one-line date sits over the compact hero.
 */
@Composable
fun SpotlightCard(state: TodayUiState.Ready, ring: Dp?, modifier: Modifier = Modifier) {
  val palette = remember(state.now, state.sky) { skyPaletteAt(state.now, state.sky) }
  val heroColors = HeroColors.onSky(palette.isDark)
  val ink = heroColors.content
  val dimForDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
  Box(modifier.clip(RoundedCornerShape(SpotlightCorner))) {
    val laneEnd = SpotlightPadding + (ring ?: CompactRing)
    SkyBackground(palette, SpotlightPadding..laneEnd, Modifier.matchParentSize())
    if (dimForDarkTheme) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.18f)))
    if (ring != null) {
      Row(Modifier.padding(SpotlightPadding), verticalAlignment = Alignment.CenterVertically) {
        PrayerHero(state.next, state.progress, size = ring, heroColors = heroColors)
        Spacer(Modifier.width(16.dp))
        Dates(state, ink, Modifier.weight(1f))
      }
    } else {
      Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
          text = stringResource(R.string.today_date_line, LocalFormatters.current.fullDate(state.date), hijriDateText(state.hijriDate)),
          style = MaterialTheme.typography.titleSmall,
          color = ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        CompactHero(state.next, state.progress, Modifier.fillMaxWidth(), heroColors = heroColors)
      }
    }
  }
}

internal val SpotlightCorner = 32.dp
internal val SpotlightPadding = 16.dp
private val CompactRing = 64.dp

@Composable
private fun Dates(state: TodayUiState.Ready, ink: Color, modifier: Modifier) {
  val formatters = LocalFormatters.current
  val typography = MaterialTheme.typography
  Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(formatters.weekday(state.date), style = typography.titleMedium, color = ink.copy(alpha = 0.85f), maxLines = 1)
    Text(formatters.monthDay(state.date), style = typography.headlineSmall, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(6.dp))
    Text(hijriDateText(state.hijriDate), style = typography.bodyLarge, color = ink, maxLines = 2)
    if (formatters.locale.language != "ar") {
      Text(arabicHijri(state.hijriDate), style = typography.bodyLarge, color = ink.copy(alpha = 0.85f), maxLines = 1)
    }
  }
}

/** The Hijri date as written in Arabic, shown beside the localized one. */
private fun arabicHijri(date: HijriDate): String {
  val digits = NumberFormat.getIntegerInstance(Locale.forLanguageTag("ar-u-nu-arab")).apply { isGroupingUsed = false }
  return "${digits.format(date.day)} ${date.hijriMonth.arabicName} ${digits.format(date.year)} هـ"
}
