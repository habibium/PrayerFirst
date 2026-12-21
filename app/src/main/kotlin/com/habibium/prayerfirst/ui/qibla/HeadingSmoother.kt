package com.habibium.prayerfirst.ui.qibla

import kotlin.math.abs
import kotlin.math.exp

/**
 * Critically damped follower for a compass heading. Samples are unwrapped onto a continuous
 * target so 359° → 1° moves 2°, and stepping by real frame time keeps it frame-rate independent.
 * New samples only move the target, so the motion carries its velocity instead of restarting.
 */
class HeadingSmoother(private val omega: Float = DefaultOmega) {
  private var target = 0f
  private var position = 0f
  private var velocity = 0f
  var hasSample = false
    private set

  /** Current heading in [0, 360). */
  val heading: Float
    get() = ((position % 360f) + 360f) % 360f

  val isSettled: Boolean
    get() = abs(target - position) < SettleDegrees && abs(velocity) < SettleDegreesPerSecond

  fun onSample(degrees: Float) {
    if (!hasSample) {
      target = degrees
      position = degrees
      velocity = 0f
      hasSample = true
      return
    }
    val delta = signedDelta(degrees, target)
    // At rest, sub-pixel jitter is ignored so the dial stays still and stops requesting frames.
    if (isSettled && abs(delta) < RestDeadbandDegrees) return
    target += delta
    // Keep both values small so float precision doesn't erode after many full turns.
    if (abs(position) > 3600f) {
      val shift = position - position % 360f
      position -= shift
      target -= shift
    }
  }

  fun step(dtSeconds: Float) {
    if (!hasSample || dtSeconds <= 0f) return
    val offset = position - target
    val drift = velocity + omega * offset
    val decay = exp(-omega * dtSeconds)
    position = target + (offset + drift * dtSeconds) * decay
    velocity = (velocity - omega * drift * dtSeconds) * decay
    if (isSettled) {
      position = target
      velocity = 0f
    }
  }

  companion object {
    /** Reaches ~90% of a step in about 220 ms and damps sensor jitter above a few hertz. */
    const val DefaultOmega = 18f
    private const val RestDeadbandDegrees = 0.25f
    private const val SettleDegrees = 0.02f
    private const val SettleDegreesPerSecond = 0.2f
  }
}
