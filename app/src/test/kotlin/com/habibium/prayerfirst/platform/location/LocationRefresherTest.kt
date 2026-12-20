package com.habibium.prayerfirst.platform.location

import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationRefresherTest {
  private val home = SavedLocation("Dhaka", 23.8103, 90.4125, "Asia/Dhaka", LocationSource.Device)

  @Test
  fun smallDriftKeepsSavedLocation() {
    assertFalse(LocationRefresher.shouldReplace(home, home.copy(latitude = 23.83, longitude = 90.43)))
  }

  @Test
  fun moveBeyondFiveKmReplaces() {
    assertTrue(LocationRefresher.shouldReplace(home, home.copy(latitude = 23.90)))
  }

  @Test
  fun zoneChangeReplacesEvenWithoutMoving() {
    assertTrue(LocationRefresher.shouldReplace(home, home.copy(zoneId = "Asia/Kolkata")))
  }
}
