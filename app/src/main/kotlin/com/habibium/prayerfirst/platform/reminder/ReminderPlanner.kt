package com.habibium.prayerfirst.platform.reminder

import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.data.periodWindows
import java.time.Duration
import java.time.Instant

/** [Start] is the moment a period begins; the reminders lead its start or its end. */
enum class EventKind { Start, BeforeStart, BeforeEnd, DayStart }

data class ReminderEvent(
  val kind: EventKind,
  val at: Instant,
  val period: DayPeriod? = null,
  val start: Instant? = null,
  val end: Instant? = null,
  val notify: Boolean = false,
)

/** Pure scheduling rules: which instants need an alarm and which notifications are still timely. */
object ReminderPlanner {
  /** Exact alarms land within seconds; inexact ones may trail by their 10 minute window. */
  val StaleAfterExact: Duration = Duration.ofMinutes(5)
  val StaleAfterInexact: Duration = Duration.ofMinutes(15)

  /**
   * Events for consecutive [days]. A day's night runs into the next day, so the last day's Isha
   * has no known end and its last third is left out.
   */
  fun events(days: List<PrayerTimes>, settings: UserSettings): List<ReminderEvent> {
    val events = ArrayList<ReminderEvent>()
    days.forEachIndexed { index, day ->
      events += ReminderEvent(EventKind.DayStart, day.date.atStartOfDay(day.zone).toInstant())
      val nextDay = days.getOrNull(index + 1) ?: PrayerTimes(day.date.plusDays(1), day.zone, emptyMap())
      val windows = periodWindows(day, nextDay).associateBy { it.period }
      for (period in DayPeriod.entries) {
        val window = windows[period]
        val start = window?.start?.toInstant() ?: period.prayer?.let { day[it] }?.toInstant() ?: continue
        val end = window?.end?.toInstant()
        val alerts = settings.alertsFor(period)
        fun event(kind: EventKind, at: Instant, notify: Boolean) = ReminderEvent(kind, at, period, start, end, notify)
        // Obligatory starts are kept even when silent: they wake the widget at each prayer.
        if (period.isObligatory || alerts.atStart) events += event(EventKind.Start, start, alerts.atStart)
        if (alerts.beforeStart > 0) {
          events += event(EventKind.BeforeStart, start.minus(Duration.ofMinutes(alerts.beforeStart.toLong())), notify = true)
        }
        if (end != null && alerts.beforeEnd > 0 && period.hasEnd) {
          val at = end.minus(Duration.ofMinutes(alerts.beforeEnd.toLong()))
          if (at.isAfter(start)) events += event(EventKind.BeforeEnd, at, notify = true)
        }
      }
    }
    return events.sortedWith(compareBy({ it.at }, { it.kind.ordinal }))
  }

  fun next(events: List<ReminderEvent>, after: Instant): ReminderEvent? = events.firstOrNull { it.at > after }

  /**
   * Notifications to post when the alarm for [firedFor] runs at [now]: every notifying event in
   * [firedFor, now] that is at most [staleAfter] old. A lead reminder is dropped when the moment
   * it leads up to is also due.
   */
  fun due(
    events: List<ReminderEvent>,
    firedFor: Instant,
    now: Instant,
    staleAfter: Duration = StaleAfterExact,
  ): List<ReminderEvent> {
    val oldest = maxOf(firedFor, now.minus(staleAfter))
    val timely = events.filter { it.notify && it.at >= oldest && it.at <= now }
    val dueStarts = timely.filter { it.kind == EventKind.Start }.mapTo(HashSet()) { it.start }
    return timely.filterNot { it.kind == EventKind.BeforeStart && it.start in dueStarts }
  }
}
