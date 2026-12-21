package com.habibium.prayerfirst.ui.today

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayLayoutTest {
  private val rows = 7

  /** Content height between the top app bar and the bottom navigation bar. */
  private fun content(screenHeight: Dp) = screenHeight - 206.dp

  @Test
  fun bigPhonesGetTheRing() {
    val layout = fitTodayLayout(content(923.dp), 380.dp, rows, fontScale = 1f)
    assertTrue(layout.fits)
    assertTrue(layout.ring!! >= 160.dp)
    assertTrue(layout.rowHeight >= 56.dp)
  }

  @Test
  fun everyPortraitPhoneFitsWithoutScrolling() {
    for (height in 640..960 step 8) {
      val layout = fitTodayLayout(content(height.dp), 328.dp, rows, fontScale = 1f)
      assertTrue("${height}dp tall", layout.fits)
      assertTrue("${height}dp tall", layout.rowHeight >= 42.dp)
    }
  }

  @Test
  fun largeTextOnASmallPhoneScrollsRatherThanClipping() {
    assertFalse(fitTodayLayout(content(640.dp), 328.dp, rows, fontScale = 1.3f).fits)
  }

  @Test
  fun rowsNeverShrinkBelowTheirTextAtLargeFontScales() {
    val layout = fitTodayLayout(content(900.dp), 380.dp, rows, fontScale = 2f)
    assertTrue(layout.rowHeight >= 96.dp)
  }
}
