package com.habibium.prayerfirst.ui.today

import androidx.compose.runtime.Immutable
import com.habibium.prayerfirst.core.AsrMethod
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.DailySchedule
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.PeriodAlerts
import com.habibium.prayerfirst.data.PeriodWindow
import com.habibium.prayerfirst.data.periodWindows
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

val DisplayedPrayers = listOf(Prayer.Fajr, Prayer.Sunrise, Prayer.Dhuhr, Prayer.Asr, Prayer.Maghrib, Prayer.Isha)

@Immutable
sealed interface TodayUiState {
  data object Loading : TodayUiState

  data object NoLocation : TodayUiState

  @Immutable
  data class Ready(
    val locationName: String,
    val date: LocalDate,
    val hijriDate: HijriDate,
    val next: NextPrayer?,
    /** Elapsed fraction of the window between the previous time and [next]. */
    val progress: Float,
    val rows: List<PeriodRow>,
    val asr: AsrTimes,
    val now: Instant,
    val sky: SkyTimes,
  ) : TodayUiState
}

@Immutable
data class NextPrayer(
  val prayer: Prayer,
  val time: ZonedDateTime,
  val minutesUntil: Long,
  val isTomorrow: Boolean,
)

enum class Urgency { Normal, Warning, Critical }

@Immutable
data class PeriodRow(
  val period: DayPeriod,
  val start: ZonedDateTime?,
  val end: ZonedDateTime?,
  /** Elapsed share of the period: 0 before it starts, 1 once it has ended. */
  val progress: Float,
  val isCurrent: Boolean,
  val minutesLeft: Long?,
  val alerts: PeriodAlerts,
  /** Set on the Asr row only: the school whose shadow rule the time follows. */
  val asrMethod: AsrMethod? = null,
) {
  val isPast: Boolean get() = !isCurrent && progress >= 1f

  /** Like a battery: amber in the last quarter, red in the last tenth. */
  val urgency: Urgency
    get() = when {
      !isCurrent -> Urgency.Normal
      progress >= 0.9f -> Urgency.Critical
      progress >= 0.75f -> Urgency.Warning
      else -> Urgency.Normal
    }
}

/** Today's Asr by both shadow rules, with the one the schedule uses. */
@Immutable
data class AsrTimes(val selected: AsrMethod, val standard: ZonedDateTime?, val hanafi: ZonedDateTime?)

/** Periods that cross midnight: yesterday's may still be running this morning. */
private val NightPeriods = setOf(DayPeriod.Isha, DayPeriod.LastThird)

internal fun buildTodayState(schedule: DailySchedule, now: Instant): TodayUiState.Ready {
  val today = schedule.today
  val timed = DisplayedPrayers.mapNotNull { prayer -> today[prayer]?.let { prayer to it } }
  val current = timed.lastOrNull { (_, time) -> !time.toInstant().isAfter(now) }
  val nextToday = timed.firstOrNull { (prayer, time) -> prayer.isObligatory && time.toInstant().isAfter(now) }
  val next = nextToday ?: schedule.tomorrow[Prayer.Fajr]?.let { Prayer.Fajr to it }

  val windowStart = current?.second ?: schedule.yesterday[Prayer.Isha]
  val progress = if (next != null && windowStart != null) {
    val total = Duration.between(windowStart, next.second).toMillis().toFloat()
    val elapsed = Duration.between(windowStart.toInstant(), now).toMillis().toFloat()
    if (total > 0f) (elapsed / total).coerceIn(0f, 1f) else 0f
  } else {
    0f
  }

  val hijriDate = HijriCalendar.forMoment(now.atZone(today.zone), today[Prayer.Maghrib], schedule.settings.hijriAdjustmentDays)
  val todayWindows = periodWindows(today, schedule.tomorrow)
  val lastNight = periodWindows(schedule.yesterday, today).filter { it.period in NightPeriods && it.end.toInstant().isAfter(now) }

  val minuteNow = now.truncatedTo(ChronoUnit.MINUTES)
  val selectedAsr = schedule.settings.asrMethod
  return TodayUiState.Ready(
    locationName = schedule.location.shortName,
    date = schedule.date,
    hijriDate = hijriDate,
    next = next?.let { (prayer, time) ->
      NextPrayer(
        prayer = prayer,
        time = time,
        minutesUntil = Duration.between(minuteNow, time.toInstant()).toMinutes().coerceAtLeast(0),
        isTomorrow = nextToday == null,
      )
    },
    progress = progress,
    rows = DayPeriod.entries.map { period ->
      val window = lastNight.firstOrNull { it.period == period } ?: todayWindows.firstOrNull { it.period == period }
      periodRow(period, window, now, schedule.settings.alertsFor(period)).copy(asrMethod = selectedAsr.takeIf { period == DayPeriod.Asr })
    },
    now = minuteNow,
    sky = SkyTimes(
      fajr = today[Prayer.Fajr]?.toInstant(),
      sunrise = today[Prayer.Sunrise]?.toInstant(),
      dhuhr = today[Prayer.Dhuhr]?.toInstant(),
      asr = today[Prayer.Asr]?.toInstant(),
      sunset = today[Prayer.Sunset]?.toInstant(),
      isha = today[Prayer.Isha]?.toInstant(),
    ),
    asr = AsrTimes(
      selected = selectedAsr,
      standard = if (selectedAsr == AsrMethod.Standard) today[Prayer.Asr] else schedule.otherAsr,
      hanafi = if (selectedAsr == AsrMethod.Hanafi) today[Prayer.Asr] else schedule.otherAsr,
    ),
  )
}

private fun periodRow(period: DayPeriod, window: PeriodWindow?, now: Instant, alerts: PeriodAlerts): PeriodRow {
  val active = window?.isActiveAt(now) == true
  return PeriodRow(
    period = period,
    start = window?.start,
    end = window?.end,
    progress = window?.progressAt(now) ?: 0f,
    isCurrent = active,
    minutesLeft = if (active) Duration.between(now, window.end.toInstant()).plusSeconds(59).toMinutes() else null,
    alerts = alerts,
  )
}
