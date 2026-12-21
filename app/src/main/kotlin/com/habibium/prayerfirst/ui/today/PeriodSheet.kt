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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.ui.common.MethodOverrideDialog
import com.habibium.prayerfirst.ui.common.RowIcon
import com.habibium.prayerfirst.ui.common.methodRuleText
import com.habibium.prayerfirst.ui.common.nameRes
import com.habibium.prayerfirst.ui.common.shortNameRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.PeriodAlerts
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.PeriodGlyph
import com.habibium.prayerfirst.ui.common.SectionTitle
import com.habibium.prayerfirst.ui.common.SegmentedColumn
import com.habibium.prayerfirst.ui.common.ShadowGlyph
import com.habibium.prayerfirst.ui.common.SwitchRow
import com.habibium.prayerfirst.ui.common.durationText
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.common.rememberNotificationPermissionRequest
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.common.summaryRes
import com.habibium.prayerfirst.ui.settings.ConnectedChoice
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodSheet(
  row: PeriodRow,
  asr: AsrTimes,
  method: MethodChoice?,
  onAlertsChange: (DayPeriod, PeriodAlerts) -> Unit,
  onAsrMethodChange: (AsrMethod) -> Unit,
  onMethodChange: (Prayer, CalculationMethod?) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(
      Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
    ) {
      PeriodHeader(row)
      if (row.period == DayPeriod.Asr) {
        SectionTitle(stringResource(R.string.asr_calculations))
        AsrChoices(asr, onAsrMethodChange)
      }
      if (method != null) {
        SectionTitle(stringResource(R.string.settings_method))
        MethodRow(method, onMethodChange)
      }
      SectionTitle(stringResource(R.string.settings_section_notifications))
      PeriodAlertOptions(row.period, row.alerts, row.start, row.end) { onAlertsChange(row.period, it) }
    }
  }
}

@Composable
private fun PeriodHeader(row: PeriodRow) {
  val colors = MaterialTheme.colorScheme
  val formatters = LocalFormatters.current
  Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(
      Modifier.size(64.dp).background(colors.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
      contentAlignment = Alignment.Center,
    ) {
      PeriodGlyph(row.period, colors.onPrimaryContainer, size = 36.dp)
    }
    Spacer(Modifier.width(16.dp))
    Column {
      Text(
        text = stringResource(row.period.labelRes),
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.semantics { heading() },
      )
      val range = if (row.start != null && row.end != null && row.period.hasEnd) {
        stringResource(R.string.period_range, formatters.time(row.start), formatters.time(row.end))
      } else {
        row.start?.let(formatters::time) ?: stringResource(R.string.time_unavailable)
      }
      Text(range, style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
      if (row.period == DayPeriod.LastThird) {
        Text(stringResource(R.string.period_last_third_detail), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun AsrChoices(asr: AsrTimes, onSelect: (AsrMethod) -> Unit) {
  val colors = MaterialTheme.colorScheme
  val formatters = LocalFormatters.current
  SegmentedColumn {
    AsrMethod.entries.forEachIndexed { index, method ->
      val selected = method == asr.selected
      val time = if (method == AsrMethod.Standard) asr.standard else asr.hanafi
      val content = if (selected) colors.onSecondaryContainer else colors.onSurface
      SegmentedListItem(
        onClick = { onSelect(method) },
        shapes = segmentedShapes(index, AsrMethod.entries.size),
        colors = ListItemDefaults.segmentedColors(
          containerColor = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
        ),
        modifier = Modifier.semantics { this.selected = selected },
        leadingContent = { ShadowGlyph(method.shadowFactor.toFloat(), content, Modifier.size(width = 36.dp, height = 22.dp)) },
        supportingContent = {
          Text(stringResource(if (selected) R.string.asr_in_use else method.summaryRes))
        },
        trailingContent = {
          Text(
            text = time?.let(formatters::time) ?: stringResource(R.string.time_unavailable),
            style = if (selected) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
          )
        },
      ) {
        Text(stringResource(method.labelRes))
      }
    }
  }
}

@Composable
private fun MethodRow(choice: MethodChoice, onChange: (Prayer, CalculationMethod?) -> Unit) {
  var picking by rememberSaveable { mutableStateOf(false) }
  val method = choice.override ?: choice.defaultMethod
  SegmentedListItem(
    onClick = { picking = true },
    shapes = segmentedShapes(0, 1),
    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    leadingContent = { RowIcon(R.drawable.ic_calculate) },
    supportingContent = {
      val origin = if (choice.override == null) {
        stringResource(R.string.method_follows_default)
      } else {
        stringResource(R.string.method_override_instead, stringResource(choice.defaultMethod.shortNameRes))
      }
      Text(stringResource(R.string.method_default_detail, origin, methodRuleText(method, choice.prayer)))
    },
    trailingContent = { RowIcon(R.drawable.ic_chevron_right) },
  ) {
    Text(stringResource(method.nameRes))
  }
  if (picking) {
    MethodOverrideDialog(
      prayer = choice.prayer,
      defaultMethod = choice.defaultMethod,
      selected = choice.override,
      times = choice.times,
      onSelect = {
        onChange(choice.prayer, it)
        picking = false
      },
      onDismiss = { picking = false },
    )
  }
}

/** Lead-time and on-time alerts for one period; shared by the Today sheet and Settings. */
@Composable
fun PeriodAlertOptions(
  period: DayPeriod,
  alerts: PeriodAlerts,
  start: ZonedDateTime?,
  end: ZonedDateTime?,
  onChange: (PeriodAlerts) -> Unit,
) {
  val formatters = LocalFormatters.current
  val requestPermission = rememberNotificationPermissionRequest { }
  val change = { updated: PeriodAlerts ->
    if (updated.isAnyOn) requestPermission()
    onChange(updated)
  }
  val count = if (period.hasEnd) 3 else 2
  SegmentedColumn {
    LeadTimeRow(
      title = stringResource(R.string.alert_before_start),
      minutes = alerts.beforeStart,
      onSelect = { change(alerts.copy(beforeStart = it)) },
      index = 0,
      count = count,
      summary = { stringResource(R.string.alert_before_start_summary, durationText(it.toLong())) },
    )
    SwitchRow(
      title = stringResource(R.string.alert_at_start),
      summary = start?.let(formatters::time),
      checked = alerts.atStart,
      onCheckedChange = { change(alerts.copy(atStart = it)) },
      shapes = segmentedShapes(1, count),
    )
    if (period.hasEnd) {
      LeadTimeRow(
        title = stringResource(R.string.alert_before_end),
        minutes = alerts.beforeEnd,
        onSelect = { change(alerts.copy(beforeEnd = it)) },
        index = 2,
        count = count,
        summary = { minutes ->
          val lead = durationText(minutes.toLong())
          if (end == null) {
            stringResource(R.string.alert_before_end_short, lead)
          } else {
            stringResource(R.string.alert_before_end_summary, lead, formatters.time(end))
          }
        },
      )
    }
  }
}

@Composable
private fun LeadTimeRow(
  title: String,
  minutes: Int,
  onSelect: (Int) -> Unit,
  index: Int,
  count: Int,
  summary: @Composable (Int) -> String,
) {
  val formatters = LocalFormatters.current
  SegmentedListItem(
    shapes = segmentedShapes(index, count),
    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surface),
    supportingContent = {
      Column {
        Text(if (minutes > 0) summary(minutes) else stringResource(R.string.alert_off_summary))
        Spacer(Modifier.height(12.dp))
        ConnectedChoice(
          options = UserSettings.LeadMinuteOptions,
          selected = minutes.takeIf { it in UserSettings.LeadMinuteOptions } ?: 0,
          onSelect = onSelect,
          label = { if (it == 0) stringResource(R.string.alert_off) else formatters.number(it) },
        )
      }
    },
  ) {
    Text(title)
  }
}

/** One-line summary of a period's alerts, for Settings. */
@Composable
fun alertsSummary(period: DayPeriod, alerts: PeriodAlerts): String {
  if (!alerts.isAnyOn) return stringResource(R.string.alert_off_summary)
  val parts = buildList {
    if (alerts.beforeStart > 0) add(stringResource(R.string.alert_before_start_summary, durationText(alerts.beforeStart.toLong())))
    if (alerts.atStart) add(stringResource(R.string.alert_at_start_short))
    if (alerts.beforeEnd > 0 && period.hasEnd) add(stringResource(R.string.alert_before_end_short, durationText(alerts.beforeEnd.toLong())))
  }
  return parts.joinToString(stringResource(R.string.list_separator))
}
