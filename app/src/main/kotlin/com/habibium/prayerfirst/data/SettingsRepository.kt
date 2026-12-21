package com.habibium.prayerfirst.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.Prayer
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

  val settings: Flow<UserSettings> = dataStore.data
    .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
    .map { it.toUserSettings() }
    .distinctUntilChanged()

  suspend fun current(): UserSettings = settings.first()

  suspend fun update(transform: (UserSettings) -> UserSettings) {
    dataStore.edit { prefs -> prefs.write(transform(prefs.toUserSettings())) }
  }
}

private object Keys {
  val LocationName = stringPreferencesKey("location_name")
  val LocationShortName = stringPreferencesKey("location_short_name")
  val LocationLatitude = doublePreferencesKey("location_latitude")
  val LocationLongitude = doublePreferencesKey("location_longitude")
  val LocationZone = stringPreferencesKey("location_zone")
  val LocationSource = stringPreferencesKey("location_source")
  val CalculationMethod = stringPreferencesKey("calculation_method")
  val AsrMethod = stringPreferencesKey("asr_method")
  val HighLatitudeRule = stringPreferencesKey("high_latitude_rule")
  val HijriAdjustmentDays = intPreferencesKey("hijri_adjustment_days")
  val PreReminderMinutes = intPreferencesKey("pre_reminder_minutes")
  val ThemeMode = stringPreferencesKey("theme_mode")
  val UseDynamicColor = booleanPreferencesKey("use_dynamic_color")
  val OnboardingComplete = booleanPreferencesKey("onboarding_complete")

  fun adjustment(prayer: Prayer) = intPreferencesKey("adjustment_${prayer.name}")

  // Named after the period so values saved when alerts were per prayer still apply.
  fun notification(period: DayPeriod) = booleanPreferencesKey("notification_${period.name}")

  fun methodOverride(prayer: Prayer) = stringPreferencesKey("method_override_${prayer.name}")

  fun beforeStart(period: DayPeriod) = intPreferencesKey("before_start_${period.name}")

  fun beforeEnd(period: DayPeriod) = intPreferencesKey("before_end_${period.name}")
}

private inline fun <reified E : Enum<E>> Preferences.enumOrDefault(key: Preferences.Key<String>, default: E): E =
  this[key]?.let { stored -> enumValues<E>().firstOrNull { it.name == stored } } ?: default

private fun Preferences.toUserSettings(): UserSettings {
  val defaults = UserSettings()
  val name = this[Keys.LocationName]
  val latitude = this[Keys.LocationLatitude]
  val longitude = this[Keys.LocationLongitude]
  val zone = this[Keys.LocationZone]
  val location = if (name != null && latitude != null && longitude != null && zone != null) {
    SavedLocation(
      name = name,
      latitude = latitude,
      longitude = longitude,
      zoneId = zone,
      source = enumOrDefault(Keys.LocationSource, LocationSource.Manual),
      // Locations saved before the short name existed only have the joined "City, Region, Country".
      shortName = this[Keys.LocationShortName] ?: name.substringBefore(", ").substringBefore("، "),
    )
  } else {
    null
  }
  return UserSettings(
    location = location,
    calculationMethod = enumOrDefault(Keys.CalculationMethod, defaults.calculationMethod),
    methodOverrides = UserSettings.MethodDependentPrayers.mapNotNull { prayer ->
      val stored = this[Keys.methodOverride(prayer)]
      CalculationMethod.entries.firstOrNull { it.name == stored }?.let { prayer to it }
    }.toMap(),
    asrMethod = enumOrDefault(Keys.AsrMethod, defaults.asrMethod),
    highLatitudeRule = enumOrDefault(Keys.HighLatitudeRule, defaults.highLatitudeRule),
    adjustmentMinutes = Prayer.entries
      .mapNotNull { prayer -> this[Keys.adjustment(prayer)]?.let { prayer to it } }
      .toMap(),
    hijriAdjustmentDays = (this[Keys.HijriAdjustmentDays] ?: defaults.hijriAdjustmentDays)
      .coerceIn(UserSettings.HijriAdjustmentRange),
    alerts = DayPeriod.entries.associateWith { period ->
      val atStart = this[Keys.notification(period)] ?: defaults.alertsFor(period).atStart
      // The old app-wide reminder applied before every prayer that notified.
      val legacyBefore = this[Keys.PreReminderMinutes]?.takeIf { atStart } ?: 0
      PeriodAlerts(
        atStart = atStart,
        beforeStart = this[Keys.beforeStart(period)] ?: legacyBefore,
        beforeEnd = this[Keys.beforeEnd(period)] ?: 0,
      )
    },
    themeMode = enumOrDefault(Keys.ThemeMode, defaults.themeMode),
    useDynamicColor = this[Keys.UseDynamicColor] ?: defaults.useDynamicColor,
    onboardingComplete = this[Keys.OnboardingComplete] ?: defaults.onboardingComplete,
  )
}

private fun MutablePreferences.write(settings: UserSettings) {
  val location = settings.location
  if (location != null) {
    this[Keys.LocationName] = location.name
    this[Keys.LocationShortName] = location.shortName
    this[Keys.LocationLatitude] = location.latitude
    this[Keys.LocationLongitude] = location.longitude
    this[Keys.LocationZone] = location.zoneId
    this[Keys.LocationSource] = location.source.name
  } else {
    remove(Keys.LocationName)
    remove(Keys.LocationShortName)
    remove(Keys.LocationLatitude)
    remove(Keys.LocationLongitude)
    remove(Keys.LocationZone)
    remove(Keys.LocationSource)
  }
  this[Keys.CalculationMethod] = settings.calculationMethod.name
  for (prayer in UserSettings.MethodDependentPrayers) {
    val method = settings.methodOverrides[prayer]
    if (method == null) remove(Keys.methodOverride(prayer)) else this[Keys.methodOverride(prayer)] = method.name
  }
  this[Keys.AsrMethod] = settings.asrMethod.name
  this[Keys.HighLatitudeRule] = settings.highLatitudeRule.name
  for (prayer in Prayer.entries) {
    val minutes = settings.adjustmentMinutes[prayer]
    if (minutes == null || minutes == 0) remove(Keys.adjustment(prayer)) else this[Keys.adjustment(prayer)] = minutes
  }
  for (period in DayPeriod.entries) {
    val alerts = settings.alertsFor(period)
    this[Keys.notification(period)] = alerts.atStart
    this[Keys.beforeStart(period)] = alerts.beforeStart
    this[Keys.beforeEnd(period)] = alerts.beforeEnd
  }
  this[Keys.HijriAdjustmentDays] = settings.hijriAdjustmentDays.coerceIn(UserSettings.HijriAdjustmentRange)
  remove(Keys.PreReminderMinutes)
  this[Keys.ThemeMode] = settings.themeMode.name
  this[Keys.UseDynamicColor] = settings.useDynamicColor
  this[Keys.OnboardingComplete] = settings.onboardingComplete
}
