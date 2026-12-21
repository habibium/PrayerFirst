package com.habibium.prayerfirst.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.HighLatitudeRule
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.data.ThemeMode
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.NavigationRow
import com.habibium.prayerfirst.ui.common.RowIcon
import com.habibium.prayerfirst.ui.common.StaticRow
import com.habibium.prayerfirst.ui.common.SwitchRow
import com.habibium.prayerfirst.ui.common.hijriDateText
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.common.nameRes
import com.habibium.prayerfirst.ui.common.notificationsAllowed
import com.habibium.prayerfirst.ui.common.rememberNotificationPermissionRequest
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.common.summaryRes
import com.habibium.prayerfirst.ui.location.LocatorStatus
import com.habibium.prayerfirst.ui.location.rememberLocationPermissionRequest
import com.habibium.prayerfirst.ui.preview.PreviewData
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.data.methodOverridesWith
import com.habibium.prayerfirst.ui.common.MethodOverrideDialog
import com.habibium.prayerfirst.data.PeriodAlerts
import com.habibium.prayerfirst.ui.common.PeriodGlyph
import com.habibium.prayerfirst.ui.today.PeriodAlertOptions
import com.habibium.prayerfirst.ui.today.alertsSummary


class SettingsCallbacks(
  val onBack: () -> Unit,
  val onUpdate: ((UserSettings) -> UserSettings) -> Unit,
  val onUseCurrentLocation: () -> Unit,
  val onSearchCity: () -> Unit,
  val onOpenMethod: () -> Unit,
  val onOpenAdjustments: () -> Unit,
  val onOpenAbout: () -> Unit,
  val onFixNotifications: () -> Unit,
  val onFixExactAlarms: () -> Unit,
  val onOpenLanguage: () -> Unit,
)

@Composable
fun SettingsScreen(
  onBack: () -> Unit,
  onSearchCity: () -> Unit,
  onOpenMethod: () -> Unit,
  onOpenAdjustments: () -> Unit,
  onOpenAbout: () -> Unit,
) {
  val context = LocalContext.current
  val container = context.appContainer
  val viewModel = viewModel { SettingsViewModel(container.settingsRepository, container.prayerRepository, container.locationService, container.reminderScheduler) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  var notificationsAllowed by remember { mutableStateOf(true) }
  var exactAlarmsNeeded by remember { mutableStateOf(false) }
  LifecycleResumeEffect(viewModel) {
    notificationsAllowed = context.notificationsAllowed()
    exactAlarmsNeeded = !viewModel.canScheduleExactAlarms() && viewModel.exactAlarmSettingsIntent() != null
    onPauseOrDispose {}
  }

  val requestLocation = rememberLocationPermissionRequest { granted ->
    if (granted) viewModel.useDeviceLocation() else viewModel.onLocationPermissionDenied()
  }
  val requestNotifications = rememberNotificationPermissionRequest { granted ->
    notificationsAllowed = context.notificationsAllowed()
    if (!granted || !notificationsAllowed) context.openAppNotificationSettings()
  }
  val callbacks = remember(viewModel) {
    SettingsCallbacks(
      onBack = onBack,
      onUpdate = viewModel::update,
      onUseCurrentLocation = requestLocation,
      onSearchCity = onSearchCity,
      onOpenMethod = onOpenMethod,
      onOpenAdjustments = onOpenAdjustments,
      onOpenAbout = onOpenAbout,
      onFixNotifications = requestNotifications,
      onFixExactAlarms = { viewModel.exactAlarmSettingsIntent()?.let(context::startActivitySafely) },
      onOpenLanguage = { context.openAppLanguageSettings() },
    )
  }
  val current = state ?: return
  SettingsContent(current, notificationsAllowed, exactAlarmsNeeded, callbacks)
}

@Composable
fun SettingsContent(
  state: SettingsUiState,
  notificationsAllowed: Boolean,
  exactAlarmsNeeded: Boolean,
  callbacks: SettingsCallbacks,
) {
  val settings = state.settings
  val formatters = LocalFormatters.current
  var showHighLatitudeDialog by rememberSaveable { mutableStateOf(false) }
  var alertsPeriod by rememberSaveable { mutableStateOf<DayPeriod?>(null) }
  var methodPrayer by rememberSaveable { mutableStateOf<Prayer?>(null) }

  SettingsScaffold(title = stringResource(R.string.settings_title), onBack = callbacks.onBack) {
    settingsSection("location", R.string.settings_section_location) {
      StaticRow(
        title = settings.location?.name ?: stringResource(R.string.settings_location_none),
        summary = stringResource(R.string.settings_location_current),
        icon = R.drawable.ic_location_on,
        shapes = segmentedShapes(0, 3),
      )
      NavigationRow(
        title = stringResource(R.string.settings_use_current_location),
        summary = when (state.locatorStatus) {
          LocatorStatus.PermissionDenied -> stringResource(R.string.onboarding_location_denied)
          LocatorStatus.Unavailable -> stringResource(R.string.onboarding_location_unavailable)
          else -> null
        },
        icon = R.drawable.ic_my_location,
        onClick = callbacks.onUseCurrentLocation,
        shapes = segmentedShapes(1, 3),
        trailing = if (state.locatorStatus == LocatorStatus.Locating) {
          { LoadingIndicator(Modifier.size(28.dp)) }
        } else {
          null
        },
      )
      NavigationRow(
        title = stringResource(R.string.action_search_city),
        icon = R.drawable.ic_search,
        onClick = callbacks.onSearchCity,
        shapes = segmentedShapes(2, 3),
      )
    }

    settingsSection("calculation", R.string.settings_section_calculation) {
      NavigationRow(
        title = stringResource(R.string.settings_method),
        summary = stringResource(settings.calculationMethod.nameRes),
        icon = R.drawable.ic_calculate,
        onClick = callbacks.onOpenMethod,
        shapes = segmentedShapes(0, CalculationRows),
      )
      UserSettings.MethodDependentPrayers.forEachIndexed { index, prayer ->
        val override = settings.methodOverrides[prayer]
        val period = DayPeriod.entries.first { it.prayer == prayer }
        SegmentedListItem(
          onClick = { methodPrayer = prayer },
          shapes = segmentedShapes(1 + index, CalculationRows),
          leadingContent = { PeriodGlyph(period, LocalContentColor.current) },
          supportingContent = {
            Text(if (override == null) stringResource(R.string.method_same_as_default) else stringResource(override.nameRes))
          },
        ) {
          Text(stringResource(R.string.settings_method_for, stringResource(prayer.labelRes)))
        }
      }
      ChoiceRow(
        title = stringResource(R.string.settings_asr),
        summary = stringResource(settings.asrMethod.summaryRes),
        icon = R.drawable.ic_wb_sunny,
        index = 3,
        count = CalculationRows,
      ) {
        ConnectedChoice(
          options = AsrMethod.entries,
          selected = settings.asrMethod,
          onSelect = { method -> callbacks.onUpdate { it.copy(asrMethod = method) } },
          label = { stringResource(it.labelRes) },
        )
      }
      NavigationRow(
        title = stringResource(R.string.settings_high_latitude),
        summary = stringResource(settings.highLatitudeRule.labelRes),
        icon = R.drawable.ic_public,
        onClick = { showHighLatitudeDialog = true },
        shapes = segmentedShapes(4, CalculationRows),
      )
      val adjusted = settings.adjustmentMinutes.count { it.value != 0 }
      NavigationRow(
        title = stringResource(R.string.settings_adjustments),
        summary = if (adjusted == 0) {
          stringResource(R.string.settings_adjustments_none)
        } else {
          pluralStringResource(R.plurals.settings_adjustments_count, adjusted, formatters.number(adjusted))
        },
        icon = R.drawable.ic_tune,
        onClick = callbacks.onOpenAdjustments,
        shapes = segmentedShapes(5, CalculationRows),
      )
    }

    settingsSection("hijri", R.string.settings_section_hijri) {
      SegmentedListItem(
        shapes = segmentedShapes(0, 1),
        leadingContent = { RowIcon(R.drawable.ic_calendar_month) },
        supportingContent = { Text(hijriDateText(state.todayHijri)) },
        trailingContent = {
          Stepper(
            value = settings.hijriAdjustmentDays,
            range = UserSettings.HijriAdjustmentRange,
            valueText = formatters.signedNumber(settings.hijriAdjustmentDays),
            onValueChange = { days -> callbacks.onUpdate { it.copy(hijriAdjustmentDays = days) } },
            decreaseDescription = stringResource(R.string.settings_hijri_decrease),
            increaseDescription = stringResource(R.string.settings_hijri_increase),
          )
        },
      ) {
        Text(stringResource(R.string.settings_hijri_adjustment))
      }
    }

    val fixRows = listOfNotNull(
      if (!notificationsAllowed) "notifications" else null,
      if (exactAlarmsNeeded) "exact" else null,
    )
    val notificationRowCount = fixRows.size + DayPeriod.entries.size
    settingsSection("notifications", R.string.settings_section_notifications) {
      fixRows.forEachIndexed { index, row ->
        val isNotifications = row == "notifications"
        SegmentedListItem(
          onClick = if (isNotifications) callbacks.onFixNotifications else callbacks.onFixExactAlarms,
          shapes = segmentedShapes(index, notificationRowCount),
          colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.errorContainer),
          leadingContent = {
            Icon(painterResource(R.drawable.ic_error), contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
          },
          supportingContent = {
            Text(
              stringResource(if (isNotifications) R.string.settings_notifications_off_summary else R.string.settings_exact_alarms_summary),
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          },
        ) {
          Text(
            stringResource(if (isNotifications) R.string.settings_notifications_off else R.string.settings_exact_alarms),
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
      DayPeriod.entries.forEachIndexed { index, period ->
        SegmentedListItem(
          onClick = { alertsPeriod = period },
          shapes = segmentedShapes(fixRows.size + index, notificationRowCount),
          leadingContent = { PeriodGlyph(period, LocalContentColor.current) },
          supportingContent = { Text(alertsSummary(period, settings.alertsFor(period))) },
        ) {
          Text(stringResource(period.labelRes))
        }
      }
    }

    settingsSection("appearance", R.string.settings_section_appearance) {
      ChoiceRow(title = stringResource(R.string.settings_theme), icon = R.drawable.ic_dark_mode, index = 0, count = 2) {
        ConnectedChoice(
          options = ThemeMode.entries,
          selected = settings.themeMode,
          onSelect = { mode -> callbacks.onUpdate { it.copy(themeMode = mode) } },
          label = { stringResource(it.labelRes) },
        )
      }
      SwitchRow(
        title = stringResource(R.string.settings_dynamic_color),
        summary = stringResource(R.string.settings_dynamic_color_summary),
        checked = settings.useDynamicColor,
        onCheckedChange = { enabled -> callbacks.onUpdate { it.copy(useDynamicColor = enabled) } },
        icon = R.drawable.ic_palette,
        shapes = segmentedShapes(1, 2),
      )
    }

    settingsSection("language", R.string.settings_section_language) {
      val locale = LocalConfiguration.current.locales[0]
      NavigationRow(
        title = stringResource(R.string.settings_language),
        summary = locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) },
        icon = R.drawable.ic_language,
        onClick = callbacks.onOpenLanguage,
        shapes = segmentedShapes(0, 1),
        trailing = { RowIcon(R.drawable.ic_open_in_new) },
      )
    }

    settingsSection("about", R.string.settings_section_about) {
      NavigationRow(
        title = stringResource(R.string.about_title),
        summary = stringResource(R.string.about_summary),
        icon = R.drawable.ic_info,
        onClick = callbacks.onOpenAbout,
        shapes = segmentedShapes(0, 1),
      )
    }
  }

  methodPrayer?.let { prayer ->
    MethodOverrideDialog(
      prayer = prayer,
      defaultMethod = settings.calculationMethod,
      selected = settings.methodOverrides[prayer],
      times = null,
      onSelect = { method ->
        callbacks.onUpdate { it.copy(methodOverrides = methodOverridesWith(it, prayer, method)) }
        methodPrayer = null
      },
      onDismiss = { methodPrayer = null },
    )
  }

  alertsPeriod?.let { period ->
    AlertsSheet(
      period = period,
      alerts = settings.alertsFor(period),
      onChange = { alerts -> callbacks.onUpdate { it.copy(alerts = it.alerts + (period to alerts)) } },
      onDismiss = { alertsPeriod = null },
    )
  }

  if (showHighLatitudeDialog) {
    HighLatitudeDialog(
      selected = settings.highLatitudeRule,
      onSelect = { rule ->
        callbacks.onUpdate { it.copy(highLatitudeRule = rule) }
        showHighLatitudeDialog = false
      },
      onDismiss = { showHighLatitudeDialog = false },
    )
  }
}

/** Default method, Fajr and Isha methods, Asr, high latitudes and adjustments. */
private const val CalculationRows = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlertsSheet(period: DayPeriod, alerts: PeriodAlerts, onChange: (PeriodAlerts) -> Unit, onDismiss: () -> Unit) {
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
      Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PeriodGlyph(period, MaterialTheme.colorScheme.primary, size = 32.dp)
        Spacer(Modifier.width(16.dp))
        Text(stringResource(period.labelRes), style = MaterialTheme.typography.headlineSmall)
      }
      Spacer(Modifier.height(8.dp))
      PeriodAlertOptions(period, alerts, start = null, end = null, onChange = onChange)
    }
  }
}

@Composable
private fun ChoiceRow(
  title: String,
  icon: Int,
  index: Int,
  count: Int,
  summary: String? = null,
  choice: @Composable () -> Unit,
) {
  SegmentedListItem(
    shapes = segmentedShapes(index, count),
    leadingContent = { RowIcon(icon) },
    supportingContent = {
      Column {
        if (summary != null) Text(summary)
        Spacer(Modifier.height(12.dp))
        choice()
      }
    },
  ) {
    Text(title)
  }
}

@Composable
private fun HighLatitudeDialog(selected: HighLatitudeRule, onSelect: (HighLatitudeRule) -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.settings_high_latitude)) },
    text = {
      Column(Modifier.selectableGroup()) {
        Text(
          stringResource(R.string.settings_high_latitude_body),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        HighLatitudeRule.entries.forEach { rule ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .selectable(selected = rule == selected, onClick = { onSelect(rule) }, role = Role.RadioButton)
              .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(selected = rule == selected, onClick = null)
            Text(stringResource(rule.labelRes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
  )
}

private val ThemeMode.labelRes: Int
  get() = when (this) {
    ThemeMode.System -> R.string.theme_system
    ThemeMode.Light -> R.string.theme_light
    ThemeMode.Dark -> R.string.theme_dark
  }

internal fun Context.startActivitySafely(intent: Intent) {
  try {
    startActivity(intent)
  } catch (_: ActivityNotFoundException) {
    // Some OEM builds ship without these settings screens; there is nothing better to open.
  }
}

private fun Context.openAppNotificationSettings() {
  startActivitySafely(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
}

private fun Context.openAppLanguageSettings() {
  val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", packageName, null))
  } else {
    Intent(Settings.ACTION_LOCALE_SETTINGS)
  }
  startActivitySafely(intent)
}

@ScreenPreviews
@Composable
private fun SettingsPreview() {
  PreviewTheme {
    SettingsContent(
      state = SettingsUiState(PreviewData.settings, LocatorStatus.Idle, PreviewData.hijriDate),
      notificationsAllowed = false,
      exactAlarmsNeeded = false,
      callbacks = SettingsCallbacks({}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
    )
  }
}
