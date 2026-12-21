package com.habibium.prayerfirst.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.Prayer
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
  fun otherAsrIsTheMethodNotInUse() = runTest {
    val repository = repository()
    val hanafiSettings = settings.copy(asrMethod = AsrMethod.Hanafi)
    val standardAsr = checkNotNull(repository.timesFor(date, settings)?.get(Prayer.Asr))
    val hanafiAsr = checkNotNull(repository.timesFor(date, hanafiSettings)?.get(Prayer.Asr))
    assertTrue(hanafiAsr.isAfter(standardAsr))
    assertEquals(hanafiAsr, repository.otherAsrFor(date, settings))
    assertEquals(standardAsr, repository.otherAsrFor(date, hanafiSettings))
  }

  @Test
  fun windowsCoverTheDayAndItsNight() = runTest {
    val repository = repository()
    val windows = repository.windowsFor(date, settings)
    assertEquals(DayPeriod.entries, windows.map { it.period })
    val today = checkNotNull(repository.timesFor(date, settings))
    val tomorrow = checkNotNull(repository.timesFor(date.plusDays(1), settings))
    assertEquals(today[Prayer.Sunrise], windows.first().end)
    assertEquals(tomorrow[Prayer.Fajr], windows.last().end)
    windows.zipWithNext { a, b -> assertTrue(!b.start.isBefore(a.start)) }
  }

  @Test
  fun ishaFollowsItsOwnMethodWhileTheRestKeepTheDefault() = runTest {
    val repository = repository()
    val makkah = settings.copy(calculationMethod = CalculationMethod.Makkah)
    val mixed = makkah.copy(methodOverrides = mapOf(Prayer.Isha to CalculationMethod.Karachi))
    val pureMakkah = checkNotNull(repository.timesFor(date, makkah))
    val pureKarachi = checkNotNull(repository.timesFor(date, settings.copy(calculationMethod = CalculationMethod.Karachi)))
    val times = checkNotNull(repository.timesFor(date, mixed))
    assertEquals(pureKarachi[Prayer.Isha], times[Prayer.Isha])
    assertEquals(pureMakkah[Prayer.Fajr], times[Prayer.Fajr])
    for (prayer in listOf(Prayer.Sunrise, Prayer.Dhuhr, Prayer.Asr, Prayer.Maghrib)) assertEquals(pureMakkah[prayer], times[prayer])
    // Umm al-Qura's Isha is 90 minutes after Maghrib; Karachi's 18° falls elsewhere.
    assertTrue(pureMakkah[Prayer.Isha] != times[Prayer.Isha])
  }

  @Test
  fun timesByMethodVariesOnlyThatPrayer() = runTest {
    val repository = repository()
    val byMethod = repository.timesByMethod(date, settings, Prayer.Fajr)
    assertEquals(CalculationMethod.entries.toSet(), byMethod.keys)
    assertEquals(repository.timesFor(date, settings)?.get(Prayer.Fajr), byMethod[settings.calculationMethod])
    assertTrue(byMethod.values.toSet().size > 1)
  }

  @Test
  fun pickingTheDefaultOrNothingClearsTheOverride() {
    val withIsha = settings.copy(methodOverrides = mapOf(Prayer.Isha to CalculationMethod.MWL))
    assertEquals(emptyMap<Prayer, CalculationMethod>(), methodOverridesWith(withIsha, Prayer.Isha, null))
    assertEquals(emptyMap<Prayer, CalculationMethod>(), methodOverridesWith(withIsha, Prayer.Isha, settings.calculationMethod))
    assertEquals(
      mapOf(Prayer.Isha to CalculationMethod.MWL, Prayer.Fajr to CalculationMethod.Egypt),
      methodOverridesWith(withIsha, Prayer.Fajr, CalculationMethod.Egypt),
    )
  }
}
