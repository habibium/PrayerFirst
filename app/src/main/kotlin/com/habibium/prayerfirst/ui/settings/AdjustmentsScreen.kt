package com.habibium.prayerfirst.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import com.habibium.prayerfirst.ui.today.DisplayedPrayers

val AdjustmentRange = -30..30

@Composable
fun AdjustmentsScreen(onBack: () -> Unit) {
  val container = LocalContext.current.appContainer
  val viewModel = viewModel { SettingsViewModel(container.settingsRepository, container.prayerRepository, container.locationService, container.reminderScheduler) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val settings = state?.settings ?: return
  AdjustmentsContent(
    adjustments = settings.adjustmentMinutes,
    onChange = { prayer, minutes -> viewModel.update { it.copy(adjustmentMinutes = it.adjustmentMinutes + (prayer to minutes)) } },
    onReset = { viewModel.update { it.copy(adjustmentMinutes = emptyMap()) } },
    onBack = onBack,
  )
}

@Composable
fun AdjustmentsContent(
  adjustments: Map<Prayer, Int>,
  onChange: (Prayer, Int) -> Unit,
  onReset: () -> Unit,
  onBack: () -> Unit,
) {
  val formatters = LocalFormatters.current
  SettingsScaffold(
    title = stringResource(R.string.settings_adjustments),
    onBack = onBack,
    actions = {
      TextButton(onClick = onReset, enabled = adjustments.values.any { it != 0 }) { Text(stringResource(R.string.action_reset)) }
    },
  ) {
    item(key = "intro") {
      Text(
        text = stringResource(R.string.adjustments_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 16.dp),
      )
    }
    settingsSection("prayers", title = null) {
      DisplayedPrayers.forEachIndexed { index, prayer ->
        val minutes = adjustments[prayer] ?: 0
        val name = stringResource(prayer.labelRes)
        SegmentedListItem(
          shapes = segmentedShapes(index, DisplayedPrayers.size),
          trailingContent = {
            Stepper(
              value = minutes,
              range = AdjustmentRange,
              valueText = formatters.signedNumber(minutes),
              onValueChange = { onChange(prayer, it) },
              decreaseDescription = stringResource(R.string.adjustments_decrease, name),
              increaseDescription = stringResource(R.string.adjustments_increase, name),
            )
          },
          supportingContent = {
            Text(
              if (minutes == 0) {
                stringResource(R.string.adjustments_none)
              } else {
                pluralStringResource(R.plurals.adjustments_minutes, kotlin.math.abs(minutes), formatters.signedNumber(minutes))
              },
            )
          },
        ) {
          Text(name)
        }
      }
    }
  }
}

@ScreenPreviews
@Composable
private fun AdjustmentsPreview() {
  PreviewTheme {
    AdjustmentsContent(mapOf(Prayer.Fajr to -2, Prayer.Isha to 5), onChange = { _, _ -> }, onReset = {}, onBack = {})
  }
}
