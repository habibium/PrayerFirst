package com.habibium.prayerfirst.ui.today

import androidx.compose.runtime.Immutable
import com.habibium.prayerfirst.core.HijriCalendar
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.data.DailySchedule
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
    val rows: List<PrayerRow>,
  ) : TodayUiState
}

@Immutable
data class NextPrayer(
  val prayer: Prayer,
  val time: ZonedDateTime,
  val minutesUntil: Long,
  val isTomorrow: Boolean,
)

@Immutable
data class PrayerRow(
  val prayer: Prayer,
  val time: ZonedDateTime?,
  val isCurrent: Boolean,
  val isPast: Boolean,
  val notificationEnabled: Boolean,
)

internal fun buildTodayState(schedule: DailySchedule, now: Instant): TodayUiState.Ready {
  val today = schedule.today
  val timed = DisplayedPrayers.mapNotNull { prayer -> today[prayer]?.let { prayer to it } }
  val current = timed.lastOrNull { (_, time) -> !time.toInstant().isAfter(now) }
  val nextToday = timed.firstOrNull { (prayer, time) -> prayer.isObligatory && time.toInstant().isAfter(now) }
  val next = nextToday ?: schedule.tomorrow[Prayer.Fajr]?.let { Prayer.Fajr to it }

  // Yesterday's Isha drifts by at most a few minutes from today's, close enough for a ring.
  val windowStart = current?.second ?: today[Prayer.Isha]?.minusDays(1)
  val progress = if (next != null && windowStart != null) {
    val total = Duration.between(windowStart, next.second).toMillis().toFloat()
    val elapsed = Duration.between(windowStart.toInstant(), now).toMillis().toFloat()
    if (total > 0f) (elapsed / total).coerceIn(0f, 1f) else 0f
  } else {
    0f
  }

  // TODO: switch to HijriCalendar.forMoment once the engine provides it.
  val maghrib = today[Prayer.Maghrib]
  val hijriDate = if (maghrib != null && !now.isBefore(maghrib.toInstant())) {
    HijriCalendar.fromGregorian(schedule.date.plusDays(1), schedule.settings.hijriAdjustmentDays)
  } else {
    schedule.hijriDate
  }

  val minuteNow = now.truncatedTo(ChronoUnit.MINUTES)
  return TodayUiState.Ready(
    locationName = schedule.location.name,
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
    rows = DisplayedPrayers.map { prayer ->
      val time = today[prayer]
      PrayerRow(
        prayer = prayer,
        time = time,
        isCurrent = current?.first == prayer,
        isPast = time != null && time.toInstant().isBefore(now) && current?.first != prayer,
        notificationEnabled = schedule.settings.isNotificationEnabled(prayer),
      )
    },
  )
}
