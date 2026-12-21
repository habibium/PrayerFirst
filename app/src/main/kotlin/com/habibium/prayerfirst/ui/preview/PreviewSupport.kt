package com.habibium.prayerfirst.ui.preview

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.HijriDate
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.PrayerTimes
import com.habibium.prayerfirst.data.DailySchedule
import com.habibium.prayerfirst.data.LocationSource
import com.habibium.prayerfirst.data.SavedLocation
import com.habibium.prayerfirst.data.UserSettings
import com.habibium.prayerfirst.ui.common.ProvideFormatters
import com.habibium.prayerfirst.ui.theme.PrayerFirstTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Preview(name = "Light", showBackground = true, widthDp = 412, heightDp = 915)
@Preview(
  name = "Dark",
  showBackground = true,
  widthDp = 412,
  heightDp = 915,
  uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "Arabic", showBackground = true, widthDp = 412, heightDp = 915, locale = "ar")
annotation class ScreenPreviews

@Composable
fun PreviewTheme(content: @Composable () -> Unit) {
  PrayerFirstTheme(darkTheme = isSystemInDarkTheme(), dynamicColor = false) {
    ProvideFormatters(content)
  }
}

object PreviewData {
  val zone: ZoneId = ZoneId.of("Asia/Dhaka")
  val date: LocalDate = LocalDate.of(2026, 12, 20)
  val hijriDate = HijriDate(1448, 7, 10)

  val location = SavedLocation("Dhaka", 23.8103, 90.4125, "Asia/Dhaka", LocationSource.Device)

  val settings = UserSettings(location = location, calculationMethod = CalculationMethod.Karachi, onboardingComplete = true)

  fun instant(hour: Int, minute: Int): Instant = date.atTime(hour, minute).atZone(zone).toInstant()

  fun schedule(): DailySchedule = DailySchedule(
    settings = settings,
    location = location,
    date = date,
    yesterday = times(date.minusDays(1)),
    today = times(),
    tomorrow = times(date.plusDays(1)),
  )

  fun times(date: LocalDate = this.date): PrayerTimes {
    fun at(hour: Int, minute: Int) = date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()
    return PrayerTimes(
      date = date,
      zone = zone,
      times = mapOf(
        Prayer.Fajr to at(5, 12),
        Prayer.Sunrise to at(6, 33),
        Prayer.Dhuhr to at(11, 57),
        Prayer.Asr to at(15, 2),
        Prayer.Sunset to at(17, 18),
        Prayer.Maghrib to at(17, 21),
        Prayer.Isha to at(18, 40),
        Prayer.Midnight to at(23, 55),
      ),
    )
  }
}
