package com.habibium.prayerfirst.ui.common

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.data.DayPeriod
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What each part of a glyph is, so it can take a colour of its own. */
private enum class Part { Sun, Ray, Moon, Star, Dawn, Post }

/**
 * The sun's (or moon's) place in the sky for each period, drawn on a 24-unit grid over a horizon.
 * Colourful by default; [color] tints the horizon, or the whole glyph when [colorful] is false.
 */
@Composable
fun PeriodGlyph(
  period: DayPeriod,
  color: Color,
  modifier: Modifier = Modifier,
  size: Dp = 24.dp,
  colorful: Boolean = true,
  alpha: Float = 1f,
) {
  val palette = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) DarkPalette else LightPalette
  Spacer(
    modifier.size(size).drawWithCache {
      val u = this.size.minDimension / 24f
      val line = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
      val parts = glyphParts(period, u)
      onDrawBehind {
        drawLine(color, Offset(2f * u, 20f * u), Offset(22f * u, 20f * u), line.width, StrokeCap.Round, alpha = alpha)
        for ((part, path, stroke) in parts) {
          val tint = if (colorful) palette.getValue(part) else color
          drawPath(path, tint, alpha = alpha, style = if (stroke) line else Fill)
        }
      }
    },
  )
}

private val LightPalette = mapOf(
  Part.Sun to Color(0xFFFFA000),
  Part.Ray to Color(0xFFFF7043),
  Part.Moon to Color(0xFF5C6BC0),
  Part.Star to Color(0xFFFFB300),
  Part.Dawn to Color(0xFF8E6CC9),
  Part.Post to Color(0xFF8D6E63),
)

private val DarkPalette = mapOf(
  Part.Sun to Color(0xFFFFCA28),
  Part.Ray to Color(0xFFFF8A65),
  Part.Moon to Color(0xFF9FA8DA),
  Part.Star to Color(0xFFFFD54F),
  Part.Dawn to Color(0xFFB39DDB),
  Part.Post to Color(0xFFBCAAA4),
)

private fun glyphParts(period: DayPeriod, u: Float): List<Triple<Part, Path, Boolean>> {
  fun p(x: Float, y: Float) = Offset(x * u, y * u)
  fun halfDisc(r: Float) = Path().apply {
    arcTo(Rect(center = p(12f, 20f), radius = r * u), 180f, 180f, forceMoveTo = true)
    close()
  }
  fun chevron(up: Boolean) = Path().apply {
    val tip = if (up) 3f else 9f
    val base = if (up) 6.5f else 5.5f
    moveTo(9f * u, base * u)
    lineTo(12f * u, tip * u)
    lineTo(15f * u, base * u)
  }
  fun disc(x: Float, y: Float, r: Float) = Path().apply { addOval(Rect(center = p(x, y), radius = r * u)) }
  return when (period) {
    DayPeriod.Fajr -> listOf(
      Triple(Part.Dawn, Path().apply { arcTo(Rect(center = p(10f, 20f), radius = 5.5f * u), 180f, 180f, forceMoveTo = true) }, true),
      Triple(Part.Star, sparkle(p(18f, 7f), 3f * u), false),
    )
    DayPeriod.Sunrise -> listOf(Triple(Part.Sun, halfDisc(5.5f), false), Triple(Part.Ray, chevron(up = true), true))
    DayPeriod.Dhuhr -> listOf(
      Triple(Part.Sun, disc(12f, 9f, 3.8f), false),
      Triple(Part.Ray, rays(p(12f, 9f), inner = 6f * u, outer = 8f * u, count = 8), true),
    )
    DayPeriod.Asr -> listOf(
      Triple(Part.Sun, disc(18f, 6.5f, 3.2f), false),
      // A post and the shadow it casts away from the sun: the Asr rule is a shadow length.
      Triple(Part.Post, Path().apply { moveTo(9f * u, 20f * u); lineTo(9f * u, 12f * u) }, true),
      Triple(Part.Post, Path().apply { addRoundRect(RoundRect(Rect(0.5f * u, 18f * u, 11f * u, 22f * u), 2f * u, 2f * u)) }, false),
    )
    DayPeriod.Maghrib -> listOf(Triple(Part.Ray, halfDisc(5.5f), false), Triple(Part.Moon, chevron(up = false), true))
    DayPeriod.Isha -> listOf(Triple(Part.Moon, crescent(p(12f, 10.5f), 6.5f * u), false))
    DayPeriod.LastThird -> listOf(
      Triple(Part.Dawn, crescent(p(9.5f, 12f), 5.5f * u), false),
      Triple(Part.Star, sparkle(p(18.5f, 5.5f), 2.6f * u), false),
      Triple(Part.Star, sparkle(p(19f, 13.5f), 1.7f * u), false),
    )
  }
}

private fun crescent(center: Offset, radius: Float): Path {
  val moon = Path().apply { addOval(Rect(center, radius)) }
  val bite = Path().apply { addOval(Rect(center + Offset(radius * 0.62f, -radius * 0.42f), radius * 0.86f)) }
  return Path().apply { op(moon, bite, PathOperation.Difference) }
}

/** A four-pointed star with concave sides. */
private fun sparkle(center: Offset, radius: Float): Path = Path().apply {
  val waist = radius * 0.28f
  moveTo(center.x, center.y - radius)
  quadraticTo(center.x + waist, center.y - waist, center.x + radius, center.y)
  quadraticTo(center.x + waist, center.y + waist, center.x, center.y + radius)
  quadraticTo(center.x - waist, center.y + waist, center.x - radius, center.y)
  quadraticTo(center.x - waist, center.y - waist, center.x, center.y - radius)
  close()
}

private fun rays(center: Offset, inner: Float, outer: Float, count: Int): Path = Path().apply {
  repeat(count) { i ->
    val angle = 2 * PI * i / count
    val dx = cos(angle).toFloat()
    val dy = sin(angle).toFloat()
    moveTo(center.x + dx * inner, center.y + dy * inner)
    lineTo(center.x + dx * outer, center.y + dy * outer)
  }
}
