package com.habibium.prayerfirst.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A post and its shadow, [shadowLength] times the post's height, lit by a sun on the ray through the
 * shadow's tip and the post's top: the geometry that defines the two Asr times.
 */
@Composable
fun ShadowGlyph(shadowLength: Float, color: Color, modifier: Modifier = Modifier) {
  val mirror = LocalLayoutDirection.current == LayoutDirection.Rtl
  Canvas(modifier.graphicsLayer { if (mirror) scaleX = -1f }) {
    val stroke = 2.dp.toPx()
    val sunRadius = 3.dp.toPx()
    val unit = size.height * 0.42f
    val ground = size.height - stroke
    val postX = size.width - unit * 2f - stroke
    val base = Offset(postX, ground)
    val top = Offset(postX, ground - unit)
    val tip = Offset(postX + unit * shadowLength, ground)
    val toSun = (top - tip).let { it / it.getDistance() }
    val sunDistance = minOf((top.y - sunRadius - 1.dp.toPx()) / -toSun.y, (postX - sunRadius - 1.dp.toPx()) / -toSun.x)
    val sun = top + toSun * sunDistance
    drawLine(
      color.copy(alpha = 0.35f),
      sun,
      tip,
      strokeWidth = 1.dp.toPx(),
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx())),
    )
    drawLine(color.copy(alpha = 0.5f), base, tip, strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(color, base, top, strokeWidth = stroke, cap = StrokeCap.Round)
    drawCircle(color, radius = sunRadius, center = sun)
  }
}
