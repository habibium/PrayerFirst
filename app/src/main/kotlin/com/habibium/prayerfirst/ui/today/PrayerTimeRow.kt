package com.habibium.prayerfirst.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.AsrSetting
import com.habibium.prayerfirst.ui.common.BothAsrTimes
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.labelRes

private val OuterCorner = 24.dp
private val InnerCorner = 6.dp

/**
 * One row of the day's schedule. Corners follow the segmented-list pattern; the current prayer
 * morphs to a fully rounded pill in primaryContainer.
 */
@Composable
fun PrayerTimeRow(
  row: PrayerRow,
  index: Int,
  count: Int,
  onNotificationChange: (Prayer, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
  val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
  val current = row.isCurrent
  val top by animateDpAsState(if (current || index == 0) OuterCorner else InnerCorner, spatial, label = "top")
  val bottom by animateDpAsState(if (current || index == count - 1) OuterCorner else InnerCorner, spatial, label = "bottom")
  val vertical by animateDpAsState(if (current) 14.dp else 8.dp, spatial, label = "padding")
  val container by animateColorAsState(if (current) colors.primaryContainer else colors.surfaceContainer, effects, label = "container")
  val content by animateColorAsState(
    when {
      current -> colors.onPrimaryContainer
      row.isPast -> colors.onSurfaceVariant
      else -> colors.onSurface
    },
    effects,
    label = "content",
  )
  val formatters = LocalFormatters.current
  val name = stringResource(row.prayer.labelRes)
  val currentLabel = stringResource(R.string.prayer_current)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
      .background(container)
      .heightIn(min = 64.dp)
      .padding(start = 20.dp, end = 8.dp, top = vertical, bottom = vertical),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .semantics(mergeDescendants = true) { if (current) stateDescription = currentLabel },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(Modifier.weight(1f, fill = false)) {
        Text(
          text = name,
          style = if (current) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleMedium,
          color = content,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (row.prayer == Prayer.Midnight) {
          Text(
            text = stringResource(R.string.prayer_midnight_detail),
            style = MaterialTheme.typography.bodyMedium,
            color = content.copy(alpha = 0.72f),
            maxLines = 2,
          )
        }
      }
      Spacer(Modifier.width(16.dp))
      if (row.hanafiAsr != null) {
        BothAsrTimes(
          standard = row.time?.let(formatters::time) ?: stringResource(R.string.time_unavailable),
          hanafi = row.hanafiAsr.let(formatters::time),
          content = content,
          emphasized = when {
            !current -> null
            row.hanafiAsrStarted -> AsrSetting.Hanafi
            else -> AsrSetting.Standard
          },
        )
      } else {
        Text(
          text = row.time?.let(formatters::time) ?: stringResource(R.string.time_unavailable),
          style = if (current) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleMedium,
          color = content,
          maxLines = 1,
        )
      }
    }
    Spacer(Modifier.width(4.dp))
    if (row.prayer == Prayer.Midnight) {
      // Keeps the time aligned with the rows that have a notification toggle.
      Spacer(Modifier.size(48.dp))
      return@Row
    }
    IconToggleButton(
      checked = row.notificationEnabled,
      onCheckedChange = { onNotificationChange(row.prayer, it) },
      colors = IconButtonDefaults.iconToggleButtonColors(
        contentColor = content.copy(alpha = 0.72f),
        checkedContentColor = if (current) colors.onPrimaryContainer else colors.primary,
      ),
    ) {
      Icon(
        painter = painterResource(if (row.notificationEnabled) R.drawable.ic_notifications_filled else R.drawable.ic_notifications_off),
        contentDescription = stringResource(R.string.prayer_notification_toggle, name),
      )
    }
  }
}
