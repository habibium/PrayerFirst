package com.habibium.prayerfirst.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.Prayer
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
  @get:Rule val tmp = TemporaryFolder()

  private fun TestScope.dataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope) {
    File(tmp.root, "settings.preferences_pb")
  }

  private fun TestScope.repository() = SettingsRepository(dataStore())

  @Test
  fun defaultsWhenEmpty() = runTest {
    assertEquals(UserSettings(), repository().current())
  }

  @Test
  fun updateRoundTrips() = runTest {
    val repository = repository()
    val location = SavedLocation("Gulshan, Bangladesh", 23.7925, 90.4078, "Asia/Dhaka", LocationSource.Manual, shortName = "Gulshan")
    repository.update {
      it.copy(
        location = location,
        calculationMethod = CalculationMethod.Karachi,
        asrMethod = AsrMethod.Hanafi,
        adjustmentMinutes = mapOf(Prayer.Maghrib to 2),
        alerts = it.alerts + (DayPeriod.Fajr to PeriodAlerts(beforeStart = 10, beforeEnd = 15)) +
          (DayPeriod.LastThird to PeriodAlerts(atStart = true)),
        hijriAdjustmentDays = 5,
        themeMode = ThemeMode.Dark,
      )
    }
    val stored = repository.current()
    assertEquals(location, stored.location)
    assertEquals(CalculationMethod.Karachi, stored.calculationMethod)
    assertEquals(AsrMethod.Hanafi, stored.asrMethod)
    assertEquals(mapOf(Prayer.Maghrib to 2), stored.adjustmentMinutes)
    assertEquals(PeriodAlerts(beforeStart = 10, beforeEnd = 15), stored.alertsFor(DayPeriod.Fajr))
    assertEquals(PeriodAlerts(atStart = true), stored.alertsFor(DayPeriod.LastThird))
    assertEquals(PeriodAlerts(atStart = true), stored.alertsFor(DayPeriod.Isha))
    assertEquals(2, stored.hijriAdjustmentDays)
    assertEquals(ThemeMode.Dark, stored.themeMode)
  }

  @Test
  fun removedCalculationMethodsFallBackToDefault() = runTest {
    val dataStore = dataStore()
    val repository = SettingsRepository(dataStore)
    for (removed in listOf("Tehran", "Jafari")) {
      dataStore.edit {
        it[stringPreferencesKey("calculation_method")] = removed
        it[stringPreferencesKey("asr_method")] = AsrMethod.Hanafi.name
      }
      val stored = repository.current()
      assertEquals(UserSettings().calculationMethod, stored.calculationMethod)
      assertEquals(AsrMethod.Hanafi, stored.asrMethod)
    }
  }

  @Test
  fun removedBothAsrFallsBackToStandard() = runTest {
    val dataStore = dataStore()
    dataStore.edit { it[stringPreferencesKey("asr_method")] = "Both" }
    assertEquals(AsrMethod.Standard, SettingsRepository(dataStore).current().asrMethod)
  }

  @Test
  fun perPrayerTogglesAndTheOldEarlyReminderCarryOver() = runTest {
    val dataStore = dataStore()
    dataStore.edit {
      it[booleanPreferencesKey("notification_Fajr")] = true
      it[booleanPreferencesKey("notification_Asr")] = false
      it[booleanPreferencesKey("notification_Sunrise")] = true
      it[intPreferencesKey("pre_reminder_minutes")] = 10
    }
    val repository = SettingsRepository(dataStore)
    val stored = repository.current()
    assertEquals(PeriodAlerts(atStart = true, beforeStart = 10), stored.alertsFor(DayPeriod.Fajr))
    assertEquals(PeriodAlerts(), stored.alertsFor(DayPeriod.Asr))
    assertEquals(PeriodAlerts(atStart = true, beforeStart = 10), stored.alertsFor(DayPeriod.Sunrise))
    assertEquals(PeriodAlerts(), stored.alertsFor(DayPeriod.LastThird))
    // Writing settings moves the reminder into each period and drops the old key.
    repository.update { it }
    assertEquals(null, dataStore.data.first()[intPreferencesKey("pre_reminder_minutes")])
    assertEquals(stored, repository.current())
  }

  @Test
  fun methodOverridesRoundTripAndDropUnknownMethods() = runTest {
    val dataStore = dataStore()
    val repository = SettingsRepository(dataStore)
    repository.update { it.copy(calculationMethod = CalculationMethod.Makkah, methodOverrides = mapOf(Prayer.Isha to CalculationMethod.Karachi)) }
    assertEquals(mapOf(Prayer.Isha to CalculationMethod.Karachi), repository.current().methodOverrides)
    dataStore.edit { it[stringPreferencesKey("method_override_Fajr")] = "Tehran" }
    assertEquals(mapOf(Prayer.Isha to CalculationMethod.Karachi), repository.current().methodOverrides)
    repository.update { it.copy(methodOverrides = emptyMap()) }
    assertEquals(null, dataStore.data.first()[stringPreferencesKey("method_override_Isha")])
  }
}
