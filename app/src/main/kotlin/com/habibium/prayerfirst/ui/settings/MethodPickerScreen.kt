package com.habibium.prayerfirst.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.ui.common.MethodOption
import com.habibium.prayerfirst.ui.onboarding.suggestedMethodFor
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews

@Composable
fun MethodPickerScreen(onBack: () -> Unit) {
  val container = LocalContext.current.appContainer
  val viewModel = viewModel { SettingsViewModel(container.settingsRepository, container.prayerRepository, container.locationService, container.reminderScheduler) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val settings = state?.settings ?: return
  MethodPickerContent(
    selected = settings.calculationMethod,
    suggested = settings.location?.let { suggestedMethodFor(it.zoneId) },
    onSelect = { method -> viewModel.update { it.copy(calculationMethod = method) } },
    onBack = onBack,
  )
}

@Composable
fun MethodPickerContent(
  selected: CalculationMethod,
  suggested: CalculationMethod?,
  onSelect: (CalculationMethod) -> Unit,
  onBack: () -> Unit,
) {
  val methods = CalculationMethod.entries
  SettingsScaffold(title = stringResource(R.string.settings_method), onBack = onBack) {
    itemsIndexed(methods, key = { _, method -> method.name }) { index, method ->
      MethodOption(
        method = method,
        selected = method == selected,
        suggested = method == suggested,
        index = index,
        count = methods.size,
        onSelect = onSelect,
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .padding(top = if (index == 0) 8.dp else 0.dp, bottom = ListItemDefaults.SegmentedGap),
      )
    }
  }
}

@ScreenPreviews
@Composable
private fun MethodPickerPreview() {
  PreviewTheme {
    MethodPickerContent(CalculationMethod.MWL, CalculationMethod.Karachi, onSelect = {}, onBack = {})
  }
}
