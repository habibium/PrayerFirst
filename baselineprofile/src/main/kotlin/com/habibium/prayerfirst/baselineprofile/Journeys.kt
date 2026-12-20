package com.habibium.prayerfirst.baselineprofile

import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

const val PackageName = "com.habibium.prayerfirst"

private const val TimeoutMs = 5_000L

/** Starts the app and lands on Today, walking through onboarding with "Dhaka" when the app is fresh. */
fun MacrobenchmarkScope.startOnToday() {
  startActivityAndWait()
  if (awaitEither(By.text("Choose a city"), By.text("Qibla")) == "Choose a city") completeOnboarding()
  device.wait(Until.hasObject(By.text("Qibla")), TimeoutMs)
  device.waitForIdle()
}

private fun MacrobenchmarkScope.completeOnboarding() {
  device.findObject(By.text("Choose a city")).click()
  device.wait(Until.findObject(By.clazz("android.widget.EditText")), TimeoutMs).text = "Dhaka"
  device.wait(Until.findObject(By.textStartsWith("Dhaka,")), TimeoutMs).click()
  device.wait(Until.findObject(By.text("Continue")), TimeoutMs).click()
  // Notifications, then exact alarms when the system has not granted them.
  repeat(2) {
    if (awaitEither(By.text("Not now"), By.text("Qibla")) == "Not now") {
      device.findObject(By.text("Not now")).click()
      device.waitForIdle()
    }
  }
}

fun MacrobenchmarkScope.scrollToday() {
  device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
  device.waitForIdle()
  device.findObject(By.scrollable(true))?.fling(Direction.UP)
  device.waitForIdle()
}

fun MacrobenchmarkScope.browseCalendar() {
  navItem("Calendar").click()
  device.wait(Until.hasObject(By.desc("Next month")), TimeoutMs)
  val width = device.displayWidth
  val y = device.displayHeight * 2 / 5
  repeat(2) {
    device.swipe(width * 4 / 5, y, width / 5, y, 20)
    device.waitForIdle()
  }
  device.swipe(width / 5, y, width * 4 / 5, y, 20)
  device.waitForIdle()
  device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
  device.waitForIdle()
}

fun MacrobenchmarkScope.openQibla() {
  navItem("Qibla").click()
  device.waitForIdle()
  SystemClock.sleep(1_000)
}

fun MacrobenchmarkScope.browseSettings() {
  navItem("Today").click()
  device.waitForIdle()
  device.wait(Until.findObject(By.desc("Settings")), TimeoutMs).click()
  device.wait(Until.hasObject(By.text("Location")), TimeoutMs)
  val list = device.findObject(By.scrollable(true))
  list?.setGestureMargin(device.displayHeight / 10)
  list?.scroll(Direction.DOWN, 3f)
  device.waitForIdle()
  list?.fling(Direction.UP)
  device.waitForIdle()
  device.pressBack()
  device.waitForIdle()
}

/** The bottom-most match, so a screen's own "Today" button never shadows the navigation item. */
private fun MacrobenchmarkScope.navItem(label: String): UiObject2 {
  device.wait(Until.hasObject(By.text(label)), TimeoutMs)
  return device.findObjects(By.text(label)).maxBy { it.visibleBounds.bottom }
}

private fun MacrobenchmarkScope.awaitEither(first: BySelector, second: BySelector): String? {
  val deadline = SystemClock.uptimeMillis() + TimeoutMs * 2
  while (SystemClock.uptimeMillis() < deadline) {
    device.findObject(first)?.let { return it.text }
    device.findObject(second)?.let { return it.text }
    SystemClock.sleep(200)
  }
  return null
}
