package com.habibium.prayerfirst.ui.today

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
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
  /** Multiplies the white cloud sprites: white by day, warm at the edges of the day, slate at night. */
  val cloud: Color,
  /** 0 by day, 1 in full night. */
  val stars: Float,
  /** Sun's progress from sunrise (0) to sunset (1); outside 0..1 it is below the horizon. */
  val sunArc: Float,
) {
  /** Text on this sky reads best in white; text sits a little below the middle of the sky band. */
  val isDark: Boolean get() = lerp(top, bottom, 0.6f).luminance() < 0.33f
}

private class Keyframe(val at: Instant, val top: Color, val bottom: Color, val glow: Color, val cloud: Color, val stars: Float)

private val NightTop = Color(0xFF070C24)
private val NightBottom = Color(0xFF1B2552)
private val NightGlow = Color(0xFF26306A)
private val NightCloud = Color(0xFF465276)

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
    fun add(at: Instant?, top: Long, bottom: Long, glow: Long, cloud: Long, stars: Float) {
      if (at != null) add(Keyframe(at, Color(top), Color(bottom), Color(glow), Color(cloud), stars))
    }
    add(times.fajr, 0xFF1A2257, 0xFF5D4A8C, 0xFFD98BA0, 0xFF8A7BAE, 0.6f)
    add(sunrise?.minusSeconds(15 * 60), 0xFF3C5DA6, 0xFFE9A27F, 0xFFFFC48C, 0xFFF6C7B4, 0.1f)
    add(sunrise?.plusSeconds(45 * 60), 0xFF5A98E4, 0xFFFFE0B5, 0xFFFFF1D6, 0xFFFFF6EC, 0f)
    add(times.dhuhr, 0xFF2D7DDD, 0xFF9CCBFF, 0xFFE8F4FF, 0xFFFFFFFF, 0f)
    add(times.asr, 0xFF3A84D6, 0xFFCDE3F8, 0xFFFFF4DC, 0xFFFFFBF2, 0f)
    add(sunset?.minusSeconds(40 * 60), 0xFF4470B8, 0xFFFFC58A, 0xFFFFD9A8, 0xFFFFE4C6, 0f)
    add(sunset, 0xFF333F7D, 0xFFEE7F5A, 0xFFFF9A6B, 0xFFF0A38A, 0.05f)
    if (sunset != null && times.isha != null) {
      add(sunset.plus(Duration.between(sunset, times.isha).dividedBy(2)), 0xFF1F255B, 0xFF7A4986, 0xFFB5658A, 0xFF8C6A92, 0.4f)
    }
    if (times.isha != null) add(Keyframe(times.isha, NightTop, NightBottom, NightGlow, NightCloud, 1f))
  }.sortedBy { it.at }

  val after = frames.indexOfFirst { it.at.isAfter(now) }
  if (frames.isEmpty() || after == 0 || after == -1) {
    return SkyPalette(NightTop, NightBottom, NightGlow, NightCloud, stars = 1f, sunArc = sunArc)
  }
  val a = frames[after - 1]
  val b = frames[after]
  val t = Duration.between(a.at, now).toMillis().toFloat() / Duration.between(a.at, b.at).toMillis().coerceAtLeast(1)
  return SkyPalette(
    top = lerp(a.top, b.top, t),
    bottom = lerp(a.bottom, b.bottom, t),
    glow = lerp(a.glow, b.glow, t),
    cloud = lerp(a.cloud, b.cloud, t),
    stars = a.stars + (b.stars - a.stars) * t,
    sunArc = sunArc,
  )
}

private class Star(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Int, val bright: Boolean)

/** One drifting cloud: which sprite, where in the sky band, how wide, and how many laps per loop. */
private class CloudSpec(val sprite: Int, val y: Float, val scale: Float, val laps: Int, val phase: Float, val alpha: Float)

// Far clouds are small, faint and slow; near ones are large and quicker, which reads as depth.
private val Clouds = listOf(
  CloudSpec(sprite = 0, y = 0.12f, scale = 0.5f, laps = 1, phase = 0.15f, alpha = 0.55f),
  CloudSpec(sprite = 1, y = 0.32f, scale = 0.42f, laps = 1, phase = 0.66f, alpha = 0.5f),
  CloudSpec(sprite = 2, y = 0.55f, scale = 0.72f, laps = 2, phase = 0.38f, alpha = 0.8f),
  CloudSpec(sprite = 0, y = 0.82f, scale = 0.95f, laps = 3, phase = 0.82f, alpha = 0.9f),
  CloudSpec(sprite = 1, y = 1.04f, scale = 1.15f, laps = 3, phase = 0.25f, alpha = 0.95f),
)

/** Shooting stars start at these points of the loop and streak for [MeteorSpan] of it. */
private val Meteors = listOf(0.13f, 0.47f, 0.81f)
private const val MeteorSpan = 0.006f

/** One full sky loop; twinkles, cloud laps and meteors are whole multiples of it so it never jumps. */
private const val CycleMillis = 240_000

/**
 * The Today screen's living sky, drawn edge to edge: a time-of-day gradient, soft cumulus clouds
 * drifting at different depths, the sun with its glare or the moon over a twinkling star field.
 * [hero] is the hero's box in this sky's coordinates: the sky's colours resolve just below it,
 * and the sun crosses only its first [laneWidth], behind the ring, so it never sits under text.
 * Animated values are read only while drawing, and cloud sprites are rendered once per size.
 */
@Composable
fun SkyScene(palette: SkyPalette, hero: Rect?, laneWidth: Dp, dim: Boolean, modifier: Modifier = Modifier) {
  val paletteState = rememberUpdatedState(palette)
  val heroState = rememberUpdatedState(hero)
  val laneState = rememberUpdatedState(laneWidth)
  val dimState = rememberUpdatedState(dim)
  val clock = rememberInfiniteTransition(label = "sky").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(CycleMillis, easing = LinearEasing)),
    label = "skyClock",
  )
  // Its own layer, so each frame re-records the sky alone and not the rows above it.
  val draw = remember { Modifier.graphicsLayer().drawWithCache { buildSky(paletteState, heroState, laneState, dimState, clock) } }
  Spacer(modifier.then(draw))
}

private fun CacheDrawScope.buildSky(
  paletteState: State<SkyPalette>,
  heroState: State<Rect?>,
  laneState: State<Dp>,
  dimState: State<Boolean>,
  clock: State<Float>,
): DrawResult {
  val w = size.width
  val h = size.height
  val random = Random(11)
  val stars = List(110) {
    val bright = it < 7
    Star(
      x = random.nextFloat() * w,
      y = random.nextFloat() * h * 0.55f,
      radius = (if (bright) 1.3f + random.nextFloat() * 0.6f else 0.45f + random.nextFloat() * 0.9f) * density,
      phase = random.nextFloat(),
      speed = 2 + random.nextInt(6),
      bright = bright,
    )
  }
  // Half resolution: the clouds are soft, so scaling them up costs nothing visible.
  val spriteWidth = (w * 0.45f).roundToInt().coerceAtLeast(8)
  val spriteHeight = (w * 0.2f).roundToInt().coerceAtLeast(4)
  val sprites = List(3) { cloudSprite(spriteWidth, spriteHeight, seed = 3 + it * 17) }
  val meteorStarts = Meteors.map { Offset(w * (0.2f + random.nextFloat() * 0.6f), h * (0.04f + random.nextFloat() * 0.12f)) }

  return onDrawBehind {
    val p = paletteState.value
    val hero = heroState.value ?: Rect(16.dp.toPx(), h * 0.1f, w * 0.5f, h * 0.36f)
    val band = hero.bottom + 24.dp.toPx()
    val t = clock.value

    drawRect(Brush.verticalGradient(listOf(p.top, p.bottom), startY = 0f, endY = band))
    drawRect(Brush.radialGradient(listOf(p.glow.copy(alpha = 0.6f), Color.Transparent), Offset(w * 0.5f, band), w * 0.95f))

    if (p.stars > 0.01f) {
      for (star in stars) {
        val twinkle = 0.5f + 0.5f * sin(2 * PI * (t * star.speed * 10 + star.phase)).toFloat()
        val alpha = p.stars * (if (star.bright) 0.75f + 0.25f * twinkle else 0.25f + 0.75f * twinkle)
        val at = Offset(star.x, star.y)
        if (star.bright) {
          drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f * alpha), Color.Transparent), at, star.radius * 5), star.radius * 5, at)
        }
        drawCircle(Color.White, star.radius, at, alpha = alpha)
      }
      drawMeteors(meteorStarts, t, p.stars)
      drawMoon(Offset(w * 0.72f, hero.top - 28.dp.toPx()), 11.dp.toPx(), p.stars)
    }

    drawSun(p.sunArc, hero.left, hero.left + laneState.value.toPx(), hero.top + 12.dp.toPx(), hero.bottom)

    val cloudAlpha = 0.95f - 0.45f * p.stars
    val tint = ColorFilter.tint(p.cloud, BlendMode.Modulate)
    for (cloud in Clouds) {
      val sprite = sprites[cloud.sprite]
      val scale = cloud.scale * w * 0.9f / sprite.width
      val cloudWidth = sprite.width * scale
      val x = ((t * cloud.laps + cloud.phase) % 1f) * (w + cloudWidth) - cloudWidth
      val y = band * cloud.y - sprite.height * scale * 0.7f
      withTransform({
        translate(x, y)
        scale(scale, scale, pivot = Offset.Zero)
      }) {
        drawImage(sprite, alpha = cloudAlpha * cloud.alpha, colorFilter = tint)
      }
    }

    if (dimState.value) drawRect(Color.Black.copy(alpha = 0.16f))
  }
}

/**
 * A cumulus: dozens of soft puffs piled higher in the middle, lit from above, shaded underneath
 * and cut to a soft flat base. Rendered once into a bitmap and tinted per time of day.
 */
private fun cloudSprite(width: Int, height: Int, seed: Int): ImageBitmap {
  val bitmap = ImageBitmap(width, height)
  CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), Size(width.toFloat(), height.toFloat())) {
    val random = Random(seed)
    val base = height * 0.8f
    val shade = Color(0xFFC9D2DF)
    repeat(34) {
      val along = random.nextFloat()
      val bell = sin(PI * along).toFloat()
      val radius = height * (0.1f + 0.24f * bell) * (0.7f + 0.5f * random.nextFloat())
      val cx = width * (0.1f + 0.8f * along)
      val cy = base - radius * (0.25f + 0.9f * bell * random.nextFloat())
      drawCircle(
        brush = Brush.radialGradient(
          0f to Color.White,
          0.5f to Color.White.copy(alpha = 0.95f),
          0.78f to shade.copy(alpha = 0.55f),
          1f to Color.Transparent,
          center = Offset(cx - radius * 0.12f, cy - radius * 0.22f),
          radius = radius,
        ),
        radius = radius,
        center = Offset(cx, cy),
      )
    }
    // Wisps trailing off both ends keep the outline from reading as a row of balls.
    repeat(10) {
      val left = random.nextBoolean()
      val cx = width * (if (left) 0.04f + 0.14f * random.nextFloat() else 0.82f + 0.14f * random.nextFloat())
      val radius = height * (0.05f + 0.07f * random.nextFloat())
      val cy = base - radius * random.nextFloat()
      drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.6f), Color.Transparent), Offset(cx, cy), radius), radius, Offset(cx, cy))
    }
    drawRect(
      Brush.verticalGradient(0.45f to Color.Transparent, 0.95f to Color(0xFF9AA5B8).copy(alpha = 0.45f), startY = 0f, endY = base),
      blendMode = BlendMode.SrcAtop,
    )
    drawRect(
      Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = base - height * 0.1f, endY = base + height * 0.06f),
      blendMode = BlendMode.DstOut,
    )
  }
  return bitmap
}

/** The sun on its arc across [from]..[to], rising from [horizon] to [peak], with a soft glare. */
private fun DrawScope.drawSun(arc: Float, from: Float, to: Float, peak: Float, horizon: Float) {
  if (arc < -0.06f || arc > 1.06f) return
  val height = sin(PI * arc.coerceIn(0f, 1f)).toFloat()
  val center = Offset(from + (to - from) * arc, horizon - (horizon - peak) * height)
  val radius = 14.dp.toPx()
  val warm = 1f - height
  val core = lerp(Color(0xFFFFF7DE), Color(0xFFFF9A55), warm * 0.9f)
  val glare = lerp(Color(0xFFFFFBEA), Color(0xFFFFB27A), warm)
  drawCircle(Brush.radialGradient(listOf(glare.copy(alpha = 0.45f), Color.Transparent), center, radius * 10), radius * 10, center)
  drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Transparent), center, radius * 3.2f), radius * 3.2f, center)
  drawCircle(Brush.radialGradient(0.6f to core, 1f to core.copy(alpha = 0f), center = center, radius = radius * 1.15f), radius * 1.15f, center)
}

private fun DrawScope.drawMoon(center: Offset, radius: Float, visibility: Float) {
  drawCircle(Brush.radialGradient(listOf(Color(0xFFE9E6FF).copy(alpha = 0.28f * visibility), Color.Transparent), center, radius * 6), radius * 6, center)
  val moon = Path().apply { addOval(Rect(center, radius)) }
  val bite = Path().apply { addOval(Rect(center + Offset(radius * 0.55f, -radius * 0.35f), radius * 0.85f)) }
  drawPath(Path().apply { op(moon, bite, PathOperation.Difference) }, Color(0xFFF6F0D6), alpha = visibility)
}

private fun DrawScope.drawMeteors(starts: List<Offset>, clock: Float, visibility: Float) {
  if (visibility < 0.6f) return
  val angle = PI * 0.8
  val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
  val length = 120.dp.toPx()
  starts.forEachIndexed { index, start ->
    val progress = (clock - Meteors[index]) / MeteorSpan
    if (progress !in 0f..1f) return@forEachIndexed
    val head = start + direction * (length * 1.6f * progress)
    val tail = head - direction * (length * (0.3f + 0.7f * sin(PI * progress).toFloat()))
    drawLine(
      Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.9f * (1f - progress) * visibility)), tail, head),
      tail,
      head,
      strokeWidth = 1.6.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }
}
