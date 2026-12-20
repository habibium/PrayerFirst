package com.habibium.prayerfirst.core

import com.habibium.prayerfirst.core.TwilightParam.Angle
import com.habibium.prayerfirst.core.TwilightParam.Minutes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CalculationMethodTest {
  @Test
  fun `method defaults match praytime js`() {
    assertEquals(Minutes(90.0), CalculationMethod.Makkah.params.isha)
    assertEquals(Angle(14.0), CalculationMethod.Tehran.params.isha)
    assertEquals(Angle(4.5), CalculationMethod.Tehran.params.maghrib)
    assertEquals(MidnightMode.SunsetToFajr, CalculationMethod.Jafari.params.midnight)
    assertEquals(Minutes(1.0), CalculationMethod.MWL.params.maghrib)
    assertEquals(HighLatitudeRule.NightMiddle, CalculationMethod.ISNA.params.highLatitudeRule)
  }

  @Test
  fun `hijri months are numbered from one`() {
    assertEquals(HijriMonth.Ramadan, HijriMonth.of(9))
    assertEquals(12, HijriMonth.DhuAlHijjah.number)
  }
}
