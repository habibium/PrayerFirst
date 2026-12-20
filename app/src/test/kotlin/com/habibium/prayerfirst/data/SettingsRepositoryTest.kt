package com.habibium.prayerfirst.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.Prayer
import java.io.File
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
        notificationsEnabled = it.notificationsEnabled + (Prayer.Fajr to false),
        hijriAdjustmentDays = 5,
        themeMode = ThemeMode.Dark,
      )
    }
    val stored = repository.current()
    assertEquals(location, stored.location)
    assertEquals(CalculationMethod.Karachi, stored.calculationMethod)
    assertEquals(AsrMethod.Hanafi, stored.asrMethod)
    assertEquals(mapOf(Prayer.Maghrib to 2), stored.adjustmentMinutes)
    assertEquals(false, stored.isNotificationEnabled(Prayer.Fajr))
    assertEquals(true, stored.isNotificationEnabled(Prayer.Isha))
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
}
