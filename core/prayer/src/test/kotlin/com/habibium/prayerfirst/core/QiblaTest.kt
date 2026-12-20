package com.habibium.prayerfirst.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class QiblaTest {
  // Expected values from an independent vector-based spherical computation.
  @ParameterizedTest
  @CsvSource(
    "New York, 40.7128, -74.0060, 58.4817, 10306.322",
    "London, 51.5074, -0.1278, 118.9872, 4793.783",
    "Sydney, -33.8688, 151.2093, 277.4996, 13236.273",
    "Jakarta, -6.2088, 106.8456, 295.1517, 7920.137",
    "Tokyo, 35.6762, 139.6503, 292.9987, 9471.863",
    "Medina, 24.4672, 39.6111, 176.2352, 339.273",
    "Cape Town, -33.9249, 18.4241, 23.3526, 6558.313",
    "Los Angeles, 34.0522, -118.2437, 23.8571, 13424.338",
  )
  fun `bearing and distance match reference`(city: String, lat: Double, lng: Double, bearing: Double, km: Double) {
    val from = Coordinates(lat, lng)
    assertEquals(bearing, Qibla.bearingDegrees(from), 1e-3, city)
    assertEquals(km, Qibla.distanceKm(from), 1e-2, city)
  }

  @Test
  fun `bearing stays within range at the kaaba and antipode`() {
    assertEquals(0.0, Qibla.distanceKm(Qibla.Kaaba), 1e-9)
    val antipode = Coordinates(-Qibla.Kaaba.latitude, Qibla.Kaaba.longitude - 180)
    assertEquals(Math.PI * 6371.0088, Qibla.distanceKm(antipode), 1e-6)
    for (from in listOf(Qibla.Kaaba, antipode, Coordinates(89.9, 0.0), Coordinates(21.0, 39.826206))) {
      val bearing = Qibla.bearingDegrees(from)
      assertTrue(bearing >= 0.0 && bearing < 360.0, "$from: $bearing")
    }
  }
}
