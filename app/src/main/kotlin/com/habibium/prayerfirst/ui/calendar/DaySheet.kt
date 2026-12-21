package com.habibium.prayerfirst.ui.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.IslamicEvent
import com.habibium.prayerfirst.ui.common.PeriodGlyph
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.periodWindows
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.SegmentedColumn
import com.habibium.prayerfirst.ui.common.hijriDateText
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.preview.PreviewData
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import androidx.compose.material3.SegmentedListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(details: DayDetails, onDismiss: () -> Unit) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    DayDetailsContent(details)
  }
}

@Composable
fun DayDetailsContent(details: DayDetails, modifier: Modifier = Modifier) {
  val formatters = LocalFormatters.current
  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp)
      .padding(bottom = 24.dp),
  ) {
    Text(
      text = hijriDateText(details.hijri),
      style = MaterialTheme.typography.headlineMedium,
      modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = formatters.longDate(details.date),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (details.events.isNotEmpty()) {
      Spacer(Modifier.height(16.dp))
      details.events.forEach { EventBadge(it) }
    }
    Spacer(Modifier.height(24.dp))
    val windows = details.windows
    if (windows == null) {
      Text(
        text = stringResource(R.string.calendar_day_no_location),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      SegmentedColumn {
        windows.forEachIndexed { index, window ->
          SegmentedListItem(
            shapes = segmentedShapes(index, windows.size),
            colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            leadingContent = { PeriodGlyph(window.period, LocalContentColor.current) },
            trailingContent = { Text(formatters.time(window.start), style = MaterialTheme.typography.titleMedium) },
            supportingContent = when (window.period) {
              DayPeriod.Isha -> {
                { Text(stringResource(R.string.period_ends, formatters.time(window.end))) }
              }
              DayPeriod.LastThird -> {
                { Text(stringResource(R.string.period_last_third_detail)) }
              }
              else -> null
            },
            modifier = Modifier.semantics(mergeDescendants = true) {},
          ) {
            Text(stringResource(window.period.labelRes), style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }
  }
}

@Composable
private fun EventBadge(event: IslamicEvent) {
  Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.padding(bottom = 8.dp),
  ) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(painterResource(R.drawable.ic_star_filled), contentDescription = null)
      Spacer(Modifier.width(12.dp))
      Text(stringResource(event.labelRes), style = MaterialTheme.typography.titleMedium)
    }
  }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, locale = "ar")
@Composable
private fun DayDetailsPreview() {
  PreviewTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
      DayDetailsContent(
        DayDetails(PreviewData.date, PreviewData.hijriDate, listOf(IslamicEvent.IsraMiraj), periodWindows(PreviewData.times(), PreviewData.times(PreviewData.date.plusDays(1)))),
        Modifier.padding(top = 24.dp),
      )
    }
  }
}
