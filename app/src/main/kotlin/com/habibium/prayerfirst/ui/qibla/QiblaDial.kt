package com.habibium.prayerfirst.ui.qibla

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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
  val morphProgress by animateFloatAsState(
    targetValue = if (aligned) 1f else 0f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "alignedMorph",
  )
  val centerColor by animateColorAsState(
    if (aligned) colors.primary else colors.primaryContainer,
    MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "centerColor",
  )
  val arrowColor by animateColorAsState(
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
    Canvas(Modifier.fillMaxSize().padding(8.dp).graphicsLayer { rotationZ = -heading() }) {
      val radius = min(size.width, size.height) / 2f
      drawCircle(dialColor, radius)
      for (degree in 0 until 360 step 5) {
        val major = degree % 30 == 0
        val outer = radius - 10.dp.toPx()
        val inner = outer - if (major) 14.dp.toPx() else 7.dp.toPx()
        rotate(degree.toFloat()) {
          drawLine(
            color = if (major) majorTickColor else tickColor,
            start = Offset(center.x, center.y - outer),
            end = Offset(center.x, center.y - inner),
            strokeWidth = if (major) 2.5.dp.toPx() else 1.5.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
      cardinals.forEachIndexed { index, label ->
        val angle = Math.toRadians(index * 90.0)
        val distance = radius - 46.dp.toPx()
        val layout = textMeasurer.measure(label, labelStyle.copy(color = if (index == 0) northColor else majorTickColor))
        val anchor = Offset(
          center.x + (distance * sin(angle)).toFloat(),
          center.y - (distance * cos(angle)).toFloat(),
        )
        rotate(index * 90f, anchor) {
          drawText(layout, topLeft = anchor - Offset(layout.size.width / 2f, layout.size.height / 2f))
        }
      }
      rotate(bearing) {
        val side = 18.dp.toPx()
        drawRoundRect(
          color = qiblaColor,
          topLeft = Offset(center.x - side / 2f, center.y - radius + 8.dp.toPx()),
          size = Size(side, side),
          cornerRadius = CornerRadius(4.dp.toPx()),
        )
      }
    }
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .size(width = 4.dp, height = 20.dp)
        .background(colors.onSurface, MaterialTheme.shapes.extraSmall),
    )
    Box(
      modifier = Modifier
        .fillMaxSize(0.42f)
        .background(centerColor, MorphShape(morph, morphProgress)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_navigation_filled),
        contentDescription = null,
        tint = arrowColor,
        modifier = Modifier
          .size(56.dp)
          .graphicsLayer { rotationZ = bearing - heading() },
      )
    }
  }
}

private class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
    val path = morph.toPath(progress)
    path.transform(Matrix().apply { scale(size.width, size.height) })
    return Outline.Generic(path)
  }
}
