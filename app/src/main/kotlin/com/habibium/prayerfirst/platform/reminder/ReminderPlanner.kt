package com.habibium.prayerfirst.platform.reminder

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.data.UserSettings
import java.time.Duration
import java.time.Instant

enum class EventKind { Prayer, PreReminder, DayStart }

/** [prayerTime] is the prayer's own time; for a [EventKind.PreReminder] it lies after [at]. */
data class ReminderEvent(
  val kind: EventKind,
  val at: Instant,
  val prayer: Prayer? = null,
  val prayerTime: Instant? = null,
  val notify: Boolean = false,
)

/** Pure scheduling rules: which instants need an alarm and which notifications are still timely. */
object ReminderPlanner {
  /** Exact alarms land within seconds; inexact ones may trail by their 10 minute window. */
  val StaleAfterExact: Duration = Duration.ofMinutes(5)
  val StaleAfterInexact: Duration = Duration.ofMinutes(15)

  private val boundaryPrayers = listOf(Prayer.Fajr, Prayer.Sunrise, Prayer.Dhuhr, Prayer.Asr, Prayer.Maghrib, Prayer.Isha)

  fun events(days: List<PrayerTimes>, settings: UserSettings): List<ReminderEvent> {
    val events = ArrayList<ReminderEvent>()
    val preReminder = settings.preReminderMinutes.takeIf { it > 0 }?.let { Duration.ofMinutes(it.toLong()) }
    for (day in days) {
      events += ReminderEvent(EventKind.DayStart, day.date.atStartOfDay(day.zone).toInstant())
      for (prayer in boundaryPrayers) {
        val time = day[prayer]?.toInstant() ?: continue
        val notify = settings.isNotificationEnabled(prayer)
        if (prayer.isObligatory || notify) {
          events += ReminderEvent(EventKind.Prayer, time, prayer, time, notify)
        }
        if (notify && preReminder != null) {
          events += ReminderEvent(EventKind.PreReminder, time.minus(preReminder), prayer, time, notify = true)
        }
      }
    }
    return events.sortedWith(compareBy({ it.at }, { it.kind.ordinal }))
  }

  fun next(events: List<ReminderEvent>, after: Instant): ReminderEvent? = events.firstOrNull { it.at > after }

  /**
   * Notifications to post when the alarm for [firedFor] runs at [now]: every notifying event in
   * [firedFor, now] that is at most [staleAfter] old. A reminder is dropped when its prayer is also due.
   */
  fun due(
    events: List<ReminderEvent>,
    firedFor: Instant,
    now: Instant,
    staleAfter: Duration = StaleAfterExact,
  ): List<ReminderEvent> {
    val oldest = maxOf(firedFor, now.minus(staleAfter))
    val timely = events.filter { it.notify && it.at >= oldest && it.at <= now }
    val duePrayers = timely.filter { it.kind == EventKind.Prayer }.mapTo(HashSet()) { it.prayerTime }
    return timely.filterNot { it.kind == EventKind.PreReminder && it.prayerTime in duePrayers }
  }
}
