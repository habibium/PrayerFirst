package com.habibium.prayerfirst.ui.qibla

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.habibium.prayerfirst.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Compass dial that turns with the device; the centre arrow points to the Qibla. [heading] is
 * read only inside graphics layers and draw blocks so sensor updates never recompose.
 */
@Composable
fun QiblaDial(
  heading: () -> Float,
  bearing: Float,
  aligned: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val morph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.VerySunny) }
  // Read only in draw or QiblaArrow's scope so alignment animations don't recompose the dial.
  val morphProgress = animateFloatAsState(
    targetValue = if (aligned) 1f else 0f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "alignedMorph",
  )
  val centerColor = animateColorAsState(
    if (aligned) colors.primary else colors.primaryContainer,
    MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "centerColor",
  )
  val arrowColor = animateColorAsState(
    if (aligned) colors.onPrimary else colors.onPrimaryContainer,
    MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "arrowColor",
  )
  val textMeasurer = rememberTextMeasurer()
  val cardinals = listOf(
    stringResource(R.string.compass_north),
    stringResource(R.string.compass_east),
    stringResource(R.string.compass_south),
    stringResource(R.string.compass_west),
  )
  val dialColor = colors.surfaceContainerHigh
  val tickColor = colors.outline
  val majorTickColor = colors.onSurfaceVariant
  val northColor = colors.primary
  val qiblaColor = colors.tertiary
  val labelStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)

  Box(
    modifier = modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f),
    contentAlignment = Alignment.Center,
  ) {
    Spacer(
      Modifier
        .fillMaxSize()
        .padding(8.dp)
        .graphicsLayer { rotationZ = -heading() }
        .drawWithCache {
          val radius = min(size.width, size.height) / 2f
          val labels = cardinals.mapIndexed { index, label ->
            textMeasurer.measure(label, labelStyle.copy(color = if (index == 0) northColor else majorTickColor))
          }
          val tickOuter = radius - 10.dp.toPx()
          val majorTickInner = tickOuter - 14.dp.toPx()
          val minorTickInner = tickOuter - 7.dp.toPx()
          val majorStroke = 2.5.dp.toPx()
          val minorStroke = 1.5.dp.toPx()
          val labelDistance = radius - 46.dp.toPx()
          val qiblaSide = 18.dp.toPx()
          val qiblaTop = size.height / 2f - radius + 8.dp.toPx()
          val qiblaCorner = CornerRadius(4.dp.toPx())
          onDrawBehind {
            drawCircle(dialColor, radius)
            for (degree in 0 until 360 step 5) {
              val major = degree % 30 == 0
              rotate(degree.toFloat()) {
                drawLine(
                  color = if (major) majorTickColor else tickColor,
                  start = Offset(center.x, center.y - tickOuter),
                  end = Offset(center.x, center.y - if (major) majorTickInner else minorTickInner),
                  strokeWidth = if (major) majorStroke else minorStroke,
                  cap = StrokeCap.Round,
                )
              }
            }
            labels.forEachIndexed { index, layout ->
              val angle = Math.toRadians(index * 90.0)
              val anchor = Offset(
                center.x + (labelDistance * sin(angle)).toFloat(),
                center.y - (labelDistance * cos(angle)).toFloat(),
              )
              rotate(index * 90f, anchor) {
                drawText(layout, topLeft = anchor - Offset(layout.size.width / 2f, layout.size.height / 2f))
              }
            }
            rotate(bearing) {
              drawRoundRect(
                color = qiblaColor,
                topLeft = Offset(center.x - qiblaSide / 2f, qiblaTop),
                size = Size(qiblaSide, qiblaSide),
                cornerRadius = qiblaCorner,
              )
            }
          }
        },
    )
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .size(width = 4.dp, height = 20.dp)
        .background(colors.onSurface, MaterialTheme.shapes.extraSmall),
    )
    Box(
      modifier = Modifier
        .fillMaxSize(0.42f)
        .drawWithCache {
          val path = Path()
          val scale = Matrix().apply { scale(size.width, size.height) }
          onDrawBehind {
            path.rewind()
            morph.toPath(morphProgress.value, path)
            path.transform(scale)
            drawPath(path, centerColor.value)
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      QiblaArrow(tint = { arrowColor.value }, rotation = { bearing - heading() })
    }
  }
}

@Composable
private fun QiblaArrow(tint: () -> Color, rotation: () -> Float) {
  Icon(
    painter = painterResource(R.drawable.ic_navigation_filled),
    contentDescription = null,
    tint = tint(),
    modifier = Modifier
      .size(56.dp)
      .graphicsLayer { rotationZ = rotation() },
  )
}
