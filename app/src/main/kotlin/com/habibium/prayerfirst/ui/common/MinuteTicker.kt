package com.habibium.prayerfirst.ui.common

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Emits now, then at each wall-clock minute boundary. Cold: it only ticks while collected, so
 * collect it lifecycle-aware to stop when the screen is not visible.
 */
fun minuteTicks(clock: Clock = Clock.systemDefaultZone()): Flow<Instant> = flow {
  while (true) {
    val now = clock.instant()
    emit(now)
    val nextMinute = now.truncatedTo(ChronoUnit.MINUTES).plus(1, ChronoUnit.MINUTES)
    delay(Duration.between(now, nextMinute).toMillis().coerceAtLeast(1))
  }
}
