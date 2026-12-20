package com.habibium.prayerfirst.core

import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class MethodSuggestionTest {
  @ParameterizedTest
  @CsvSource(
    "America/New_York, ISNA",
    "America/Indiana/Indianapolis, ISNA",
    "America/Toronto, ISNA",
    "US/Pacific, ISNA",
    "America/Mexico_City, ISNA",
    "Pacific/Honolulu, ISNA",
    "America/Sao_Paulo, MWL",
    "America/Bogota, MWL",
    "Africa/Cairo, Egypt",
    "Africa/Lagos, Egypt",
    "Africa/Khartoum, Egypt",
    "Asia/Damascus, Egypt",
    "Africa/Algiers, MWL",
    "Asia/Riyadh, Makkah",
    "Asia/Dubai, Makkah",
    "Asia/Kuwait, Makkah",
    "Asia/Karachi, Karachi",
    "Asia/Kolkata, Karachi",
    "Asia/Calcutta, Karachi",
    "Asia/Dhaka, Karachi",
    "Asia/Kabul, Karachi",
    "Asia/Tehran, Tehran",
    "Asia/Singapore, Singapore",
    "Asia/Kuala_Lumpur, Singapore",
    "Asia/Jakarta, Singapore",
    "Asia/Brunei, Singapore",
    "Europe/Paris, France",
    "Europe/Moscow, Russia",
    "Asia/Vladivostok, Russia",
    "Europe/London, MWL",
    "Europe/Istanbul, MWL",
    "Australia/Sydney, MWL",
    "UTC, MWL",
    "Not/A_Zone, MWL",
  )
  fun `suggests the regional method`(zoneId: String, expected: CalculationMethod) {
    assertEquals(expected, CalculationMethod.suggestedFor(zoneId))
  }

  @Test
  fun `every mapped zone is a real zone id`() {
    val available = ZoneId.getAvailableZoneIds()
    val unknown = MethodSuggestion.byZone.keys - available
    assertTrue(unknown.isEmpty(), "unknown zone ids: $unknown")
  }
}
