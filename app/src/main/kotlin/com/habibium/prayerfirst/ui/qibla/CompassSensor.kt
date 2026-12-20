package com.habibium.prayerfirst.ui.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Device heading relative to true north. [heading] changes at sensor rate and should only be
 * read in draw or layer lambdas; [aligned] and [turnRight] change rarely and are safe to read in
 * composition.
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
  private var sinSmooth = 0f
  private var cosSmooth = 1f

  internal fun onMagneticAzimuth(azimuthDegrees: Float) {
    val radians = Math.toRadians((azimuthDegrees + declination).toDouble())
    if (!hasReading) {
      sinSmooth = sin(radians).toFloat()
      cosSmooth = cos(radians).toFloat()
    } else {
      sinSmooth += Smoothing * (sin(radians).toFloat() - sinSmooth)
      cosSmooth += Smoothing * (cos(radians).toFloat() - cosSmooth)
    }
    val smoothed = Math.toDegrees(atan2(sinSmooth, cosSmooth).toDouble()).toFloat()
    heading = (smoothed + 360f) % 360f
    hasReading = true

    val delta = signedDelta(target, heading)
    // Hysteresis keeps the aligned state, and its haptic tick, from flickering at the edge.
    aligned = if (aligned) abs(delta) <= ExitAlignedDegrees else abs(delta) <= EnterAlignedDegrees
    turnRight = delta > 0f
  }

  internal fun onAccuracy(accuracy: Int) {
    lowAccuracy = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
  }

  companion object {
    private const val Smoothing = 0.15f
    const val EnterAlignedDegrees = 3f
    private const val ExitAlignedDegrees = 5f
  }
}

/** Shortest signed rotation from [from] to [to], in (-180, 180]. */
fun signedDelta(to: Float, from: Float): Float {
  val delta = ((to - from) % 360f + 540f) % 360f - 180f
  return if (delta == -180f) 180f else delta
}

/**
 * Listens to the rotation vector sensor (or accelerometer + magnetometer) only while the
 * lifecycle is resumed, at SENSOR_DELAY_UI.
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

  LifecycleResumeEffect(sensorManager, state) {
    val listener = CompassListener(context, state)
    if (sensorManager != null) {
      if (rotationVector != null) {
        sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
      } else if (accelerometer != null && magnetometer != null) {
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
      }
    }
    onPauseOrDispose { sensorManager?.unregisterListener(listener) }
  }
  return state
}

private class CompassListener(private val context: Context, private val state: CompassState) : SensorEventListener {
  private val rotation = FloatArray(9)
  private val remapped = FloatArray(9)
  private val orientation = FloatArray(3)
  private val gravity = FloatArray(3)
  private val geomagnetic = FloatArray(3)
  private var hasGravity = false
  private var hasGeomagnetic = false

  override fun onSensorChanged(event: SensorEvent) {
    when (event.sensor.type) {
      Sensor.TYPE_ROTATION_VECTOR -> {
        SensorManager.getRotationMatrixFromVector(rotation, event.values)
        state.onAccuracy(event.accuracy)
        publish()
      }
      Sensor.TYPE_ACCELEROMETER -> {
        lowPass(event.values, gravity, hasGravity)
        hasGravity = true
      }
      Sensor.TYPE_MAGNETIC_FIELD -> {
        lowPass(event.values, geomagnetic, hasGeomagnetic)
        hasGeomagnetic = true
        state.onAccuracy(event.accuracy)
        if (hasGravity && SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)) publish()
      }
    }
  }

  private fun publish() {
    val (axisX, axisY) = when (context.display.rotation) {
      Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
      Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
      Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
      else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
    }
    SensorManager.remapCoordinateSystem(rotation, axisX, axisY, remapped)
    SensorManager.getOrientation(remapped, orientation)
    state.onMagneticAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
  }

  override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
    if (sensor.type != Sensor.TYPE_ACCELEROMETER) state.onAccuracy(accuracy)
  }

  private fun lowPass(input: FloatArray, output: FloatArray, initialized: Boolean) {
    for (i in input.indices.take(3)) {
      output[i] = if (initialized) output[i] + 0.2f * (input[i] - output[i]) else input[i]
    }
  }
}
