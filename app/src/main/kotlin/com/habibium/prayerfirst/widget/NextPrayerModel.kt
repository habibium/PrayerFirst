package com.habibium.prayerfirst.widget

import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import java.time.Instant
import java.time.ZonedDateTime

/**
 * What the widget shows at one render; [schedule] is the day [next] belongs to and [following]
 * the prayers after [next], continuing into the next day.
 */
data class NextPrayerModel(
  val next: Prayer,
  val nextTime: ZonedDateTime,
  val isTomorrow: Boolean,
  val schedule: List<Pair<Prayer, ZonedDateTime?>>,
  val following: List<Pair<Prayer, ZonedDateTime>>,
) {
  companion object {
    val ShownPrayers = Prayer.entries.filter { it.isObligatory }
    const val FollowingCount = 4

    fun build(today: PrayerTimes, tomorrow: PrayerTimes, now: Instant): NextPrayerModel? {
      val upcoming = listOf(today, tomorrow).flatMap { day ->
        ShownPrayers.mapNotNull { prayer -> day[prayer]?.takeIf { it.toInstant().isAfter(now) }?.let { Triple(day, prayer, it) } }
      }
      val (day, next, nextTime) = upcoming.firstOrNull() ?: return null
      return NextPrayerModel(
        next = next,
        nextTime = nextTime,
        isTomorrow = day === tomorrow,
        schedule = ShownPrayers.map { it to day[it] },
        following = upcoming.drop(1).take(FollowingCount).map { (_, prayer, time) -> prayer to time },
      )
    }
  }
}
