package com.habibium.prayerfirst.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.PeriodGlyph
import com.habibium.prayerfirst.ui.common.durationText
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.common.shortNameRes
import com.habibium.prayerfirst.ui.theme.LocalWarningColors
import com.habibium.prayerfirst.ui.theme.WarningColors

private val OuterCorner = 24.dp
private val InnerCorner = 6.dp

/**
 * One period of the day, filled like a progress bar as its time passes. The fill turns amber and
 * then red as the period runs out.
 */
@Composable
fun PeriodTimeRow(
  row: PeriodRow,
  index: Int,
  count: Int,
  height: Dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val warning = LocalWarningColors.current
  val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
  val current = row.isCurrent
  val top = if (index == 0) OuterCorner else InnerCorner
  val bottom = if (index == count - 1) OuterCorner else InnerCorner
  val fill by animateColorAsState(row.urgency.fill(colors, warning), effects, label = "fill")
  val accent by animateColorAsState(
    when {
      current -> row.urgency.accent(colors, warning)
      row.isPast -> colors.onSurfaceVariant.copy(alpha = 0.6f)
      else -> colors.onSurfaceVariant
    },
    effects,
    label = "accent",
  )
  val content by animateColorAsState(
    when {
      current -> row.urgency.onFill(colors, warning)
      row.isPast -> colors.onSurfaceVariant
      else -> colors.onSurface
    },
    effects,
    label = "content",
  )
  val progress by animateFloatAsState(
    targetValue = if (current) row.progress else 0f,
    animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
    label = "progress",
  )
  val formatters = LocalFormatters.current
  val currentLabel = stringResource(R.string.prayer_current)
  val detail = detailText(row, showsTimeLeft = current)
  val roomy = height >= 60.dp
  val nameStyle = when {
    current && roomy -> MaterialTheme.typography.titleLargeEmphasized
    current -> MaterialTheme.typography.titleMediumEmphasized
    else -> MaterialTheme.typography.titleMedium
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .height(height)
      .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
      .background(colors.surfaceContainer)
      .drawBehind {
        if (progress <= 0f) return@drawBehind
        val width = size.width * progress
        val x = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
        drawRect(fill, topLeft = Offset(x, 0f), size = Size(width, size.height))
      }
      .clickable(onClickLabel = stringResource(R.string.period_open), onClick = onClick)
      .semantics(mergeDescendants = true) { if (current) stateDescription = currentLabel }
      .padding(start = 16.dp, end = 20.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PeriodGlyph(row.period, accent, size = if (roomy) 28.dp else 24.dp, alpha = if (row.isPast) 0.55f else 1f)
    Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f)) {
      Text(
        text = stringResource(row.period.labelRes),
        style = nameStyle,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      // Two lines need about 52dp; on tighter screens the detail moves into the sheet.
      if (detail != null && height >= 52.dp) {
        Text(
          text = detail,
          style = MaterialTheme.typography.bodySmall,
          color = content.copy(alpha = 0.78f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Spacer(Modifier.width(12.dp))
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = row.start?.let(formatters::time) ?: stringResource(R.string.time_unavailable),
        style = nameStyle,
        color = content,
        maxLines = 1,
      )
      val note = row.asrMethod?.let { if (it == AsrMethod.Standard) R.string.asr_hint_standard else R.string.asr_hanafi }
        ?: row.methodOverride?.shortNameRes
      if (note != null && height >= 52.dp) {
        Text(
          text = stringResource(note),
          style = MaterialTheme.typography.bodySmall,
          color = content.copy(alpha = 0.78f),
          maxLines = 1,
        )
      }
    }
  }
}

/** Time left while a period runs; otherwise only what the next row's start doesn't already say. */
@Composable
private fun detailText(row: PeriodRow, showsTimeLeft: Boolean): String? {
  val formatters = LocalFormatters.current
  val timeLeft = if (showsTimeLeft && row.minutesLeft != null && row.minutesLeft > 0) {
    stringResource(R.string.period_time_left, durationText(row.minutesLeft))
  } else {
    null
  }
  val about = when {
    timeLeft != null -> null
    row.period == DayPeriod.Isha && row.end != null -> stringResource(R.string.period_ends, formatters.time(row.end))
    row.period == DayPeriod.LastThird -> stringResource(R.string.period_last_third_detail)
    else -> null
  }
  return timeLeft ?: about
}

private fun Urgency.fill(colors: ColorScheme, warning: WarningColors): Color = when (this) {
  Urgency.Normal -> colors.primaryContainer
  Urgency.Warning -> warning.warningContainer
  Urgency.Critical -> colors.errorContainer
}

private fun Urgency.onFill(colors: ColorScheme, warning: WarningColors): Color = when (this) {
  Urgency.Normal -> colors.onPrimaryContainer
  Urgency.Warning -> warning.onWarningContainer
  Urgency.Critical -> colors.onErrorContainer
}

private fun Urgency.accent(colors: ColorScheme, warning: WarningColors): Color = when (this) {
  Urgency.Normal -> colors.primary
  Urgency.Warning -> warning.warning
  Urgency.Critical -> colors.error
}
