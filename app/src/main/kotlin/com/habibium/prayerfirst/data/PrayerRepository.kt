package com.habibium.prayerfirst.data

import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.PrayTimes
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class DailySchedule(
  val settings: UserSettings,
  val location: SavedLocation,
  val date: LocalDate,
  val yesterday: PrayerTimes,
  val today: PrayerTimes,
  val tomorrow: PrayerTimes,
  /** Today's Asr by the method the user didn't pick, shown for comparison. */
  val otherAsr: ZonedDateTime? = null,
  /** For each prayer in [UserSettings.MethodDependentPrayers], its time today under every method. */
  val methodTimes: Map<Prayer, Map<CalculationMethod, ZonedDateTime?>> = emptyMap(),
)

class PrayerRepository(
  private val settingsRepository: SettingsRepository,
  private val clock: Clock = Clock.systemDefaultZone(),
) {

  fun timesFor(date: LocalDate, settings: UserSettings): PrayerTimes? {
    val location = settings.location ?: return null
    return PrayTimes.compute(date, location.coordinates, location.zone, settings.calculationParams)
  }

  /** Asr on [date] by the method [settings] don't use. */
  fun otherAsrFor(date: LocalDate, settings: UserSettings): ZonedDateTime? {
    val location = settings.location ?: return null
    val other = if (settings.asrMethod == AsrMethod.Hanafi) AsrMethod.Standard else AsrMethod.Hanafi
    return PrayTimes.compute(date, location.coordinates, location.zone, settings.calculationParams.copy(asr = other))[Prayer.Asr]
  }

  /** [prayer]'s time on [date] under each method, the other prayers keeping their current methods. */
  fun timesByMethod(date: LocalDate, settings: UserSettings, prayer: Prayer): Map<CalculationMethod, ZonedDateTime?> =
    CalculationMethod.entries.associateWith { method ->
      timesFor(date, settings.copy(methodOverrides = settings.methodOverrides + (prayer to method)))?.get(prayer)
    }

  fun windowsFor(date: LocalDate, settings: UserSettings): List<PeriodWindow> {
    val day = timesFor(date, settings) ?: return emptyList()
    val nextDay = timesFor(date.plusDays(1), settings) ?: return emptyList()
    return periodWindows(day, nextDay)
  }

  /** The Hijri date at [now]; with a location, the Islamic day turns over at that day's Maghrib. */
  fun hijriDateAt(now: Instant, settings: UserSettings): HijriDate {
    val moment = now.atZone(settings.location?.zone ?: clock.zone)
    val maghrib = timesFor(moment.toLocalDate(), settings)?.get(Prayer.Maghrib)
    return HijriCalendar.forMoment(moment, maghrib, settings.hijriAdjustmentDays)
  }

  /** Emits null until a location is set; re-emits on settings change and at local midnight. */
  @OptIn(ExperimentalCoroutinesApi::class)
  val todaySchedule: Flow<DailySchedule?> = settingsRepository.settings
    .flatMapLatest { settings ->
      val location = settings.location ?: return@flatMapLatest flowOf(null)
      currentDate(location.zone).map { date ->
        DailySchedule(
          settings = settings,
          location = location,
          date = date,
          yesterday = checkNotNull(timesFor(date.minusDays(1), settings)),
          today = checkNotNull(timesFor(date, settings)),
          tomorrow = checkNotNull(timesFor(date.plusDays(1), settings)),
          otherAsr = otherAsrFor(date, settings),
          methodTimes = UserSettings.MethodDependentPrayers.associateWith { timesByMethod(date, settings, it) },
        )
      }
    }
    .flowOn(Dispatchers.Default)

  // delay() runs on the monotonic clock, which pauses in deep sleep; collectors are expected
  // to be lifecycle-aware so a fresh collection re-reads the date when the app resumes.
  private fun currentDate(zone: ZoneId): Flow<LocalDate> = flow {
    while (true) {
      val now = ZonedDateTime.now(clock.withZone(zone))
      emit(now.toLocalDate())
      val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
      delay(Duration.between(now, nextMidnight).toMillis() + 1)
    }
  }.distinctUntilChanged()
}
