package com.habibium.prayerfirst.ui.common

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.data.DayPeriod
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The sun's (or moon's) place in the sky for each period, drawn on a 24-unit grid over a horizon. */
@Composable
fun PeriodGlyph(period: DayPeriod, color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
  Spacer(
    modifier.size(size).drawWithCache {
      val u = this.size.minDimension / 24f
      val line = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
      val paths = glyphPaths(period, u)
      onDrawBehind {
        drawLine(color, Offset(2f * u, 20f * u), Offset(22f * u, 20f * u), line.width, StrokeCap.Round)
        paths.fill?.let { drawPath(it, color) }
        paths.stroke?.let { drawPath(it, color, style = line) }
        paths.extra(this, color, u)
      }
    },
  )
}

private class GlyphPaths(val fill: Path?, val stroke: Path?, val extra: DrawScope.(Color, Float) -> Unit = { _, _ -> })

private fun glyphPaths(period: DayPeriod, u: Float): GlyphPaths {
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
  return when (period) {
    DayPeriod.Fajr -> GlyphPaths(
      fill = sparkle(p(18f, 7f), 3f * u),
      stroke = Path().apply { arcTo(Rect(center = p(10f, 20f), radius = 5.5f * u), 180f, 180f, forceMoveTo = true) },
    )
    DayPeriod.Sunrise -> GlyphPaths(fill = halfDisc(5.5f), stroke = chevron(up = true))
    DayPeriod.Dhuhr -> GlyphPaths(
      fill = Path().apply { addOval(Rect(center = p(12f, 9f), radius = 3.8f * u)) },
      stroke = rays(p(12f, 9f), inner = 6f * u, outer = 8f * u, count = 8),
    )
    DayPeriod.Asr -> GlyphPaths(
      fill = Path().apply { addOval(Rect(center = p(18f, 6.5f), radius = 3.2f * u)) },
      // A post and the shadow it casts away from the sun: the Asr rule is a shadow length.
      stroke = Path().apply {
        moveTo(9f * u, 20f * u)
        lineTo(9f * u, 12f * u)
      },
      extra = { color, unit ->
        drawLine(color, Offset(2.5f * unit, 20f * unit), Offset(9f * unit, 20f * unit), 4f * unit, StrokeCap.Round)
      },
    )
    DayPeriod.Maghrib -> GlyphPaths(fill = halfDisc(5.5f), stroke = chevron(up = false))
    DayPeriod.Isha -> GlyphPaths(fill = crescent(p(12f, 10.5f), 6.5f * u), stroke = null)
    DayPeriod.LastThird -> GlyphPaths(
      fill = crescent(p(9.5f, 12f), 5.5f * u).apply {
        addPath(sparkle(p(18.5f, 5.5f), 2.6f * u))
        addPath(sparkle(p(19f, 13.5f), 1.7f * u))
      },
      stroke = null,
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
