package com.habibium.prayerfirst.data

import com.habibium.prayerfirst.core.AsrMethod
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
  val today: PrayerTimes,
  val tomorrow: PrayerTimes,
  /** Today's Hanafi Asr, set only when the user shows both Asr times. */
  val hanafiAsr: ZonedDateTime? = null,
)

class PrayerRepository(
  private val settingsRepository: SettingsRepository,
  private val clock: Clock = Clock.systemDefaultZone(),
) {

  fun timesFor(date: LocalDate, settings: UserSettings): PrayerTimes? {
    val location = settings.location ?: return null
    return PrayTimes.compute(date, location.coordinates, location.zone, settings.calculationParams)
  }

  /** The Hanafi Asr for [date] when [settings] show both Asr times, otherwise null. */
  fun hanafiAsrFor(date: LocalDate, settings: UserSettings): ZonedDateTime? {
    if (settings.asrMethod != AsrSetting.Both) return null
    val location = settings.location ?: return null
    val params = settings.calculationParams.copy(asr = AsrMethod.Hanafi)
    return PrayTimes.compute(date, location.coordinates, location.zone, params)[Prayer.Asr]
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
          today = checkNotNull(timesFor(date, settings)),
          tomorrow = checkNotNull(timesFor(date.plusDays(1), settings)),
          hanafiAsr = hanafiAsrFor(date, settings),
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
