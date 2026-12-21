package com.habibium.prayerfirst.ui.today

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Today's sun-driven moments, which set the sky's colours and the sun's place on its arc. */
@Immutable
data class SkyTimes(
  val fajr: Instant?,
  val sunrise: Instant?,
  val dhuhr: Instant?,
  val asr: Instant?,
  val sunset: Instant?,
  val isha: Instant?,
)

@Immutable
data class SkyPalette(
  val top: Color,
  val bottom: Color,
  val glow: Color,
  /** 0 by day, 1 in full night. */
  val stars: Float,
  /** Sun's progress from sunrise (0) to sunset (1); outside 0..1 it is below the horizon. */
  val sunArc: Float,
) {
  /** Text on this sky reads best in white; text sits a little below the middle of the card. */
  val isDark: Boolean get() = lerp(top, bottom, 0.6f).luminance() < 0.33f
}

private class Keyframe(val at: Instant, val top: Color, val bottom: Color, val glow: Color, val stars: Float)

private val NightTop = Color(0xFF0B1230)
private val NightBottom = Color(0xFF1F2A5C)
private val NightGlow = Color(0xFF2A3570)

/** Sky colours at [now], blended between keyframes pinned to the prayer times; night outside Fajr..Isha. */
fun skyPaletteAt(now: Instant, times: SkyTimes): SkyPalette {
  val sunrise = times.sunrise
  val sunset = times.sunset
  val sunArc = if (sunrise != null && sunset != null && sunset.isAfter(sunrise)) {
    Duration.between(sunrise, now).toMillis().toFloat() / Duration.between(sunrise, sunset).toMillis()
  } else {
    -1f
  }
  val frames = buildList {
    fun add(at: Instant?, top: Long, bottom: Long, glow: Long, stars: Float) {
      if (at != null) add(Keyframe(at, Color(top), Color(bottom), Color(glow), stars))
    }
    fun addNight(at: Instant?) {
      if (at != null) add(Keyframe(at, NightTop, NightBottom, NightGlow, 1f))
    }
    add(times.fajr, 0xFF1E2659, 0xFF5B4B8A, 0xFFD98BA0, 0.6f)
    add(sunrise?.minusSeconds(15 * 60), 0xFF3E5FA8, 0xFFE9A27F, 0xFFFFC48C, 0.1f)
    add(sunrise?.plusSeconds(45 * 60), 0xFF5E9BE6, 0xFFFFE0B5, 0xFFFFF1D6, 0f)
    add(times.dhuhr, 0xFF2F80E0, 0xFF9CCBFF, 0xFFE8F4FF, 0f)
    add(times.asr, 0xFF3C86D8, 0xFFCFE4F8, 0xFFFFF4DC, 0f)
    add(sunset?.minusSeconds(40 * 60), 0xFF4570B8, 0xFFFFC58A, 0xFFFFD9A8, 0f)
    add(sunset, 0xFF34407E, 0xFFEE7F5A, 0xFFFF9A6B, 0.05f)
    if (sunset != null && times.isha != null) {
      add(sunset.plus(Duration.between(sunset, times.isha).dividedBy(2)), 0xFF22285E, 0xFF7B4A86, 0xFFB5658A, 0.4f)
    }
    addNight(times.isha)
  }.sortedBy { it.at }

  val after = frames.indexOfFirst { it.at.isAfter(now) }
  if (frames.isEmpty() || after == 0 || after == -1) {
    return SkyPalette(NightTop, NightBottom, NightGlow, stars = 1f, sunArc = sunArc)
  }
  val a = frames[after - 1]
  val b = frames[after]
  val t = Duration.between(a.at, now).toMillis().toFloat() / Duration.between(a.at, b.at).toMillis().coerceAtLeast(1)
  return SkyPalette(
    top = lerp(a.top, b.top, t),
    bottom = lerp(a.bottom, b.bottom, t),
    glow = lerp(a.glow, b.glow, t),
    stars = a.stars + (b.stars - a.stars) * t,
    sunArc = sunArc,
  )
}

private class Star(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Int)

/**
 * A flat, animated sky: gradient, sun on its arc or moon, twinkling stars, drifting clouds and
 * two rolling hills. The sun crosses only [sunLane] (from the start edge) so it stays clear of
 * text. Animation reads its clock only while drawing, so it never recomposes.
 */
@Composable
fun SkyBackground(palette: SkyPalette, sunLane: ClosedRange<Dp>, modifier: Modifier = Modifier) {
  val clock by rememberInfiniteTransition(label = "sky").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(CycleMillis, easing = LinearEasing)),
    label = "skyClock",
  )
  Spacer(
    modifier.drawWithCache {
      val w = size.width
      val h = size.height
      val random = Random(7)
      val stars = List(28) {
        Star(random.nextFloat() * w, random.nextFloat() * h * 0.7f, (0.6f + random.nextFloat()) * density, random.nextFloat(), 1 + random.nextInt(4))
      }
      val sky = Brush.verticalGradient(listOf(palette.top, palette.bottom))
      val hillFar = hill(w, h, crest = 0.78f, phase = 0.2f)
      val hillNear = hill(w, h, crest = 0.86f, phase = 0.65f)
      val farColor = lerp(palette.bottom, palette.top, 0.55f).copy(alpha = 0.4f)
      val nearColor = lerp(palette.top, Color.Black, 0.25f).copy(alpha = 0.42f)
      val moon = crescent(Offset(w * 0.9f, h * 0.17f), h * 0.07f)
      val cloudTint = lerp(Color.White, palette.glow, 0.45f)
      val rtl = layoutDirection == LayoutDirection.Rtl
      val laneStart = sunLane.start.toPx().let { if (rtl) w - it else it }
      val laneEnd = sunLane.endInclusive.toPx().let { if (rtl) w - it else it }
      val cloudAlpha = 0.5f - palette.stars * 0.42f
      onDrawBehind {
        drawRect(sky)
        drawRect(Brush.radialGradient(listOf(palette.glow.copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.5f, h), w * 0.8f))
        if (palette.stars > 0f) {
          for (star in stars) {
            val twinkle = 0.55f + 0.45f * sin(2 * PI * (clock * star.speed * 8 + star.phase)).toFloat()
            drawCircle(Color.White, star.radius, Offset(star.x, star.y), alpha = palette.stars * twinkle)
          }
          drawPath(moon, Color(0xFFF3EBC8), alpha = palette.stars)
        }
        drawSun(palette, laneStart, laneEnd, h)
        drawCloud(cloudTint, cloudAlpha, x = drift(clock * 3, w, h * 0.5f), y = h * 0.16f, scale = h * 0.0026f)
        drawCloud(cloudTint, cloudAlpha * 0.75f, x = drift(clock * 2 + 0.55f, w, h * 0.4f), y = h * 0.36f, scale = h * 0.0019f)
        drawPath(hillFar, farColor)
        drawPath(hillNear, nearColor)
      }
    },
  )
}

/** One full sky loop; star twinkles and cloud drift are whole multiples of it so it never jumps. */
private const val CycleMillis = 240_000

private fun DrawScope.drawSun(palette: SkyPalette, from: Float, to: Float, h: Float) {
  val arc = palette.sunArc
  if (arc < -0.06f || arc > 1.06f) return
  val horizon = h * 0.86f
  val x = from + (to - from) * arc
  val y = horizon - sin(PI * arc.coerceIn(0f, 1f)).toFloat() * h * 0.66f
  val radius = h * 0.075f
  val center = Offset(x, y)
  drawCircle(Brush.radialGradient(listOf(Color(0x66FFF3C4), Color.Transparent), center, radius * 3.2f), radius * 3.2f, center)
  drawCircle(lerp(Color(0xFFFFD54F), Color(0xFFFF8A50), (1f - sin(PI * arc.coerceIn(0f, 1f)).toFloat()) * 0.9f), radius, center)
}

private fun drift(progress: Float, width: Float, cloudWidth: Float): Float {
  val travel = width + cloudWidth
  return (progress % 1f) * travel - cloudWidth * 0.6f
}

private fun DrawScope.drawCloud(color: Color, alpha: Float, x: Float, y: Float, scale: Float) {
  if (alpha <= 0f) return
  val puffs = listOf(Triple(0f, 0f, 38f), Triple(42f, -16f, 48f), Triple(92f, 0f, 36f), Triple(46f, 14f, 40f))
  for ((dx, dy, r) in puffs) drawCircle(color, r * scale, Offset(x + dx * scale, y + dy * scale), alpha = alpha)
}

private fun hill(w: Float, h: Float, crest: Float, phase: Float): Path = Path().apply {
  moveTo(0f, h)
  lineTo(0f, h * (crest + 0.04f))
  val steps = 24
  for (i in 0..steps) {
    val fx = i / steps.toFloat()
    val y = h * (crest + 0.035f * sin(2 * PI * (fx * 1.3f + phase)).toFloat())
    lineTo(w * fx, y)
  }
  lineTo(w, h)
  close()
}

private fun crescent(center: Offset, radius: Float): Path {
  val moon = Path().apply { addOval(Rect(center, radius)) }
  val bite = Path().apply { addOval(Rect(center + Offset(radius * 0.55f, -radius * 0.35f), radius * 0.85f)) }
  return Path().apply { op(moon, bite, PathOperation.Difference) }
}
