package com.habibium.prayerfirst.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.hijriDateText

/**
 * The top of Today, drawn straight on the sky. With a [ring] size the countdown ring sits beside
 * the dates; without one, a one-line date sits over the compact hero. [onPlaced] reports the
 * hero's bounds in the root so the sky can keep the sun behind the ring.
 */
@Composable
fun Spotlight(
  state: TodayUiState.Ready,
  ring: Dp?,
  heroColors: HeroColors,
  onPlaced: (Rect) -> Unit,
  modifier: Modifier = Modifier,
) {
  val ink = heroColors.content
  val placed = modifier.onGloballyPositioned { onPlaced(it.boundsInRoot()) }
  if (ring != null) {
    Row(placed.padding(vertical = SpotlightPadding), verticalAlignment = Alignment.CenterVertically) {
      PrayerHero(state.next, state.progress, size = ring, heroColors = heroColors)
      Spacer(Modifier.width(16.dp))
      Dates(state, ink, Modifier.weight(1f))
    }
  } else {
    Column(placed.padding(vertical = 8.dp)) {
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

internal val SpotlightPadding = 16.dp

/** Width of the compact hero's ring, which the sun crosses when there's no full ring. */
internal val CompactRing = 64.dp

@Composable
private fun Dates(state: TodayUiState.Ready, ink: Color, modifier: Modifier) {
  val formatters = LocalFormatters.current
  val typography = MaterialTheme.typography
  Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(formatters.weekday(state.date), style = typography.titleMedium, color = ink.copy(alpha = 0.85f), maxLines = 1)
    Text(formatters.monthDay(state.date), style = typography.headlineSmall, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(6.dp))
    Text(hijriDateText(state.hijriDate), style = typography.bodyLarge, color = ink, maxLines = 2)
  }
}
