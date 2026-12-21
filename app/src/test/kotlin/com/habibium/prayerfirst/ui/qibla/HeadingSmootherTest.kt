package com.habibium.prayerfirst.ui.qibla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadingSmootherTest {
  private fun HeadingSmoother.run(frames: Int, frameSeconds: Float = 1f / 60f) {
    repeat(frames) { step(frameSeconds) }
  }

  @Test
  fun `first sample is taken as is`() {
    val smoother = HeadingSmoother()
    smoother.onSample(123f)
    assertEquals(123f, smoother.heading, 0f)
    assertTrue(smoother.isSettled)
  }

  @Test
  fun `crossing north takes the short way`() {
    val smoother = HeadingSmoother()
    smoother.onSample(355f)
    smoother.onSample(5f)
    val seen = mutableListOf<Float>()
    repeat(120) {
      smoother.step(1f / 60f)
      seen += smoother.heading
    }
    assertTrue(seen.all { it >= 355f || it <= 5f })
    assertEquals(5f, smoother.heading, 0.01f)
  }

  @Test
  fun `critically damped motion does not overshoot`() {
    val smoother = HeadingSmoother()
    smoother.onSample(0f)
    smoother.onSample(90f)
    var previous = 0f
    repeat(120) {
      smoother.step(1f / 60f)
      assertTrue(smoother.heading >= previous)
      assertTrue(smoother.heading <= 90f)
      previous = smoother.heading
    }
    assertTrue(smoother.isSettled)
    assertEquals(90f, smoother.heading, 0f)
  }

  @Test
  fun `result does not depend on frame rate`() {
    val at60 = HeadingSmoother().apply { onSample(0f); onSample(60f) }
    val at120 = HeadingSmoother().apply { onSample(0f); onSample(60f) }
    at60.run(6, 1f / 60f)
    at120.run(12, 1f / 120f)
    assertEquals(at60.heading, at120.heading, 0.05f)
  }

  @Test
  fun `retargeting mid motion keeps moving smoothly`() {
    val smoother = HeadingSmoother()
    smoother.onSample(0f)
    smoother.onSample(40f)
    smoother.run(3)
    val before = smoother.heading
    smoother.onSample(80f)
    smoother.step(1f / 60f)
    assertTrue(smoother.heading > before)
    assertFalse(smoother.isSettled)
  }

  @Test
  fun `jitter at rest is ignored`() {
    val smoother = HeadingSmoother()
    smoother.onSample(200f)
    smoother.onSample(200.1f)
    assertTrue(smoother.isSettled)
    assertEquals(200f, smoother.heading, 0f)
    smoother.onSample(201f)
    assertFalse(smoother.isSettled)
  }

  @Test
  fun `many full turns stay precise`() {
    val smoother = HeadingSmoother()
    smoother.onSample(0f)
    repeat(200) {
      for (degrees in 0 until 360 step 10) {
        smoother.onSample(degrees.toFloat())
        smoother.step(1f / 60f)
      }
    }
    smoother.onSample(45f)
    smoother.run(120)
    assertEquals(45f, smoother.heading, 0.01f)
  }
}
