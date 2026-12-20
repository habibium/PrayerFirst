package com.habibium.prayerfirst.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.Prayer
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PrayerRepositoryTest {
  @get:Rule val tmp = TemporaryFolder()

  private val dhaka = SavedLocation("Dhaka, Bangladesh", 23.8103, 90.4125, "Asia/Dhaka", LocationSource.Manual, "Dhaka")
  private val settings = UserSettings(location = dhaka, calculationMethod = CalculationMethod.Karachi, hijriAdjustmentDays = 1)
  private val date = LocalDate.of(2026, 12, 20)

  private fun TestScope.repository() = PrayerRepository(
    SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tmp.root, "s.preferences_pb") }),
  )

  @Test
  fun hijriDateTurnsOverAtMaghrib() = runTest {
    val repository = repository()
    val maghrib = checkNotNull(repository.timesFor(date, settings)?.get(Prayer.Maghrib)).toInstant()
    val civil = HijriCalendar.fromGregorian(date, adjustmentDays = 1)
    val next = HijriCalendar.fromGregorian(date.plusDays(1), adjustmentDays = 1)
    assertEquals(civil, repository.hijriDateAt(maghrib.minusSeconds(60), settings))
    assertEquals(next, repository.hijriDateAt(maghrib, settings))
    assertEquals(next, repository.hijriDateAt(date.atTime(23, 59).atZone(ZoneId.of("Asia/Dhaka")).toInstant(), settings))
  }

  @Test
  fun hanafiAsrOnlyWhenBothAreShown() = runTest {
    val repository = repository()
    val both = settings.copy(asrMethod = AsrSetting.Both)
    val standardAsr = checkNotNull(repository.timesFor(date, settings)?.get(Prayer.Asr))
    val hanafiAsr = checkNotNull(repository.timesFor(date, settings.copy(asrMethod = AsrSetting.Hanafi))?.get(Prayer.Asr))
    assertEquals(standardAsr, repository.timesFor(date, both)?.get(Prayer.Asr))
    assertEquals(hanafiAsr, repository.hanafiAsrFor(date, both))
    assertTrue(hanafiAsr.isAfter(standardAsr))
    assertNull(repository.hanafiAsrFor(date, settings))
    assertNull(repository.hanafiAsrFor(date, settings.copy(asrMethod = AsrSetting.Hanafi)))
  }
}
