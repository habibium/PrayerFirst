package com.habibium.prayerfirst.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.data.AsrSetting

/** Standard and Hanafi Asr stacked, each marked by its shadow; [emphasized] is the window that has begun. */
@Composable
fun BothAsrTimes(
  standard: String,
  hanafi: String,
  content: Color,
  modifier: Modifier = Modifier,
  emphasized: AsrSetting? = null,
) {
  Column(modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(2.dp)) {
    AsrTimeLine(1f, stringResource(R.string.asr_standard), standard, emphasized == AsrSetting.Standard, content)
    AsrTimeLine(2f, stringResource(R.string.asr_hanafi), hanafi, emphasized == AsrSetting.Hanafi, content)
  }
}

@Composable
private fun AsrTimeLine(shadowLength: Float, label: String, time: String, emphasized: Boolean, content: Color) {
  val typography = MaterialTheme.typography
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    ShadowGlyph(shadowLength, content, Modifier.size(width = 36.dp, height = 22.dp))
    Spacer(Modifier.width(6.dp))
    Text(text = label, style = typography.labelLarge, color = content.copy(alpha = 0.72f), maxLines = 1)
    Spacer(Modifier.weight(1f).widthIn(min = 12.dp))
    Text(
      text = time,
      style = if (emphasized) typography.titleMediumEmphasized else typography.titleMedium,
      color = content,
      maxLines = 1,
    )
  }
}

/**
 * A post and its shadow, [shadowLength] times the post's height, lit by a sun on the ray through the
 * shadow's tip and the post's top: the geometry that defines the two Asr times.
 */
@Composable
private fun ShadowGlyph(shadowLength: Float, color: Color, modifier: Modifier = Modifier) {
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
