package com.habibium.prayerfirst.ui.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlinx.coroutines.channels.Channel

/**
 * Device heading relative to true north. [heading] changes every frame while the dial moves and
 * should only be read in draw or layer lambdas; the other properties change rarely and are safe
 * to read in composition.
 */
@Stable
class CompassState internal constructor(val isAvailable: Boolean) {
  var heading by mutableFloatStateOf(0f)
    private set
  var hasReading by mutableStateOf(false)
    private set
  var lowAccuracy by mutableStateOf(false)
    private set
  var aligned by mutableStateOf(false)
    private set
  var turnRight by mutableStateOf(true)
    private set

  internal var target = 0f
  internal var declination = 0f
  private val smoother = HeadingSmoother()

  // Written on the sensor thread; NaN until the first reading.
  @Volatile private var magneticAzimuth = Float.NaN
  @Volatile private var accuracyLow = false
  private val wake = Channel<Unit>(Channel.CONFLATED)

  internal fun postAzimuth(degrees: Float) {
    magneticAzimuth = degrees
    wake.trySend(Unit)
  }

  internal fun postAccuracy(accuracy: Int) {
    val low = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
    if (low != accuracyLow) {
      accuracyLow = low
      wake.trySend(Unit)
    }
  }

  /** Steps the heading once per frame while it moves; between samples at rest it requests no frames. */
  internal suspend fun animate() {
    while (true) {
      wake.receive()
      ingest()
      var lastFrameNanos = 0L
      while (!smoother.isSettled) {
        withFrameNanos { now ->
          val dt = if (lastFrameNanos == 0L) NominalFrameSeconds else ((now - lastFrameNanos) / 1e9f).coerceAtMost(MaxFrameSeconds)
          lastFrameNanos = now
          ingest()
          smoother.step(dt)
          publish()
        }
      }
    }
  }

  private fun ingest() {
    lowAccuracy = accuracyLow
    val azimuth = magneticAzimuth
    if (azimuth.isNaN()) return
    val first = !smoother.hasSample
    smoother.onSample(azimuth + declination)
    if (first) publish()
  }

  private fun publish() {
    heading = smoother.heading
    hasReading = true
    val delta = signedDelta(target, heading)
    // Hysteresis keeps the aligned state, and its haptic tick, from flickering at the edge.
    aligned = if (aligned) abs(delta) <= ExitAlignedDegrees else abs(delta) <= EnterAlignedDegrees
    turnRight = delta > 0f
  }

  companion object {
    const val EnterAlignedDegrees = 3f
    private const val ExitAlignedDegrees = 5f
    private const val NominalFrameSeconds = 1f / 60f
    private const val MaxFrameSeconds = 0.1f
  }
}

/** Shortest signed rotation from [from] to [to], in (-180, 180]. */
fun signedDelta(to: Float, from: Float): Float {
  val delta = ((to - from) % 360f + 540f) % 360f - 180f
  return if (delta == -180f) 180f else delta
}

/**
 * Listens to the rotation vector sensor (or accelerometer + magnetometer) on a background thread,
 * only while the lifecycle is resumed.
 */
@Composable
fun rememberCompassState(targetBearing: Float, declination: Float): CompassState {
  val context = LocalContext.current
  val sensorManager = remember(context) { context.getSystemService(SensorManager::class.java) }
  val rotationVector = remember(sensorManager) { sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
  val accelerometer = remember(sensorManager) { sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
  val magnetometer = remember(sensorManager) { sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
  val available = rotationVector != null || (accelerometer != null && magnetometer != null)
  val state = remember(available) { CompassState(available) }
  SideEffect {
    state.target = targetBearing
    state.declination = declination
  }
  LaunchedEffect(state) { state.animate() }

  LifecycleResumeEffect(sensorManager, state) {
    val thread = HandlerThread("Compass", Process.THREAD_PRIORITY_DISPLAY).apply { start() }
    val handler = Handler(thread.looper)
    val display = context.display
    val listener = CompassListener(display, state)
    val displayManager = context.getSystemService(DisplayManager::class.java)
    displayManager?.registerDisplayListener(listener, handler)
    if (sensorManager != null) {
      val sensors = if (rotationVector != null) listOf(rotationVector) else listOfNotNull(accelerometer, magnetometer).takeIf { it.size == 2 }
      sensors?.forEach { sensorManager.registerListener(listener, it, SamplingPeriodUs, 0, handler) }
    }
    onPauseOrDispose {
      sensorManager?.unregisterListener(listener)
      displayManager?.unregisterDisplayListener(listener)
      thread.quitSafely()
    }
  }
  return state
}

// SENSOR_DELAY_GAME: about one sample per 60 Hz frame; faster only burns battery.
private const val SamplingPeriodUs = 20_000

private class CompassListener(private val display: Display, private val state: CompassState) :
  SensorEventListener,
  DisplayManager.DisplayListener {
  private val rotation = FloatArray(9)
  private val remapped = FloatArray(9)
  private val orientation = FloatArray(3)
  private val gravity = FloatArray(3)
  private val geomagnetic = FloatArray(3)
  private var hasGravity = false
  private var hasGeomagnetic = false
  private var axisX = SensorManager.AXIS_X
  private var axisY = SensorManager.AXIS_Y

  init {
    updateAxes()
  }

  override fun onSensorChanged(event: SensorEvent) {
    when (event.sensor.type) {
      Sensor.TYPE_ROTATION_VECTOR -> {
        SensorManager.getRotationMatrixFromVector(rotation, event.values)
        state.postAccuracy(event.accuracy)
        publish()
      }
      Sensor.TYPE_ACCELEROMETER -> {
        lowPass(event.values, gravity, hasGravity)
        hasGravity = true
      }
      Sensor.TYPE_MAGNETIC_FIELD -> {
        lowPass(event.values, geomagnetic, hasGeomagnetic)
        hasGeomagnetic = true
        state.postAccuracy(event.accuracy)
        if (hasGravity && SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)) publish()
      }
    }
  }

  private fun publish() {
    SensorManager.remapCoordinateSystem(rotation, axisX, axisY, remapped)
    SensorManager.getOrientation(remapped, orientation)
    state.postAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
  }

  override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
    if (sensor.type != Sensor.TYPE_ACCELEROMETER) state.postAccuracy(accuracy)
  }

  override fun onDisplayChanged(displayId: Int) {
    if (displayId == display.displayId) updateAxes()
  }

  override fun onDisplayAdded(displayId: Int) = Unit

  override fun onDisplayRemoved(displayId: Int) = Unit

  private fun updateAxes() {
    when (display.rotation) {
      Surface.ROTATION_90 -> {
        axisX = SensorManager.AXIS_Y
        axisY = SensorManager.AXIS_MINUS_X
      }
      Surface.ROTATION_180 -> {
        axisX = SensorManager.AXIS_MINUS_X
        axisY = SensorManager.AXIS_MINUS_Y
      }
      Surface.ROTATION_270 -> {
        axisX = SensorManager.AXIS_MINUS_Y
        axisY = SensorManager.AXIS_X
      }
      else -> {
        axisX = SensorManager.AXIS_X
        axisY = SensorManager.AXIS_Y
      }
    }
  }

  private fun lowPass(input: FloatArray, output: FloatArray, initialized: Boolean) {
    for (i in 0 until 3) {
      output[i] = if (initialized) output[i] + 0.2f * (input[i] - output[i]) else input[i]
    }
  }
}
