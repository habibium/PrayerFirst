package com.habibium.prayerfirst.widget

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import java.time.Instant
import java.time.ZonedDateTime

/** What the widget shows at one render; [schedule] is the day [next] belongs to. */
data class NextPrayerModel(
  val next: Prayer,
  val nextTime: ZonedDateTime,
  val isTomorrow: Boolean,
  val schedule: List<Pair<Prayer, ZonedDateTime?>>,
) {
  companion object {
    val ShownPrayers = Prayer.entries.filter { it.isObligatory }

    fun build(today: PrayerTimes, tomorrow: PrayerTimes, now: Instant): NextPrayerModel? {
      for ((day, isTomorrow) in listOf(today to false, tomorrow to true)) {
        val next = ShownPrayers.firstNotNullOfOrNull { prayer ->
          day[prayer]?.takeIf { it.toInstant().isAfter(now) }?.let { prayer to it }
        } ?: continue
        return NextPrayerModel(next.first, next.second, isTomorrow, ShownPrayers.map { it to day[it] })
      }
      return null
    }
  }
}
