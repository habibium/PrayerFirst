package com.habibium.prayerfirst.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.countdownText
import com.habibium.prayerfirst.ui.common.labelRes
import com.habibium.prayerfirst.ui.preview.PreviewData
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.theme.GoogleSansFlexRounded
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import com.habibium.prayerfirst.core.Prayer

/** Clock-timer style hero: next prayer inside a cookie shape, ringed by window progress. */
@Composable
fun PrayerHero(next: NextPrayer?, progress: Float, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
    label = "windowProgress",
  )
  val density = LocalDensity.current
  val stroke = with(density) { Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round) }
  val description = next?.let {
    stringResource(
      R.string.hero_description,
      heroName(it),
      LocalFormatters.current.time(it.time),
      countdownText(it.minutesUntil),
    )
  }.orEmpty()

  Box(
    modifier = modifier
      .widthIn(max = 340.dp)
      .aspectRatio(1f)
      .clearAndSetSemantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    CircularWavyProgressIndicator(
      progress = { animatedProgress },
      modifier = Modifier.fillMaxSize(),
      color = colors.primary,
      trackColor = colors.surfaceContainerHighest,
      stroke = stroke,
      trackStroke = stroke,
      amplitude = { if (it in 0.02f..0.98f) 0.6f else 0f },
      wavelength = 40.dp,
      waveSpeed = 0.dp,
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(26.dp)
        .background(colors.primaryContainer, MaterialShapes.Cookie12Sided.toShape()),
      contentAlignment = Alignment.Center,
    ) {
      val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
      val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
      AnimatedContent(
        targetState = next,
        contentKey = { Triple(it?.prayer, it?.isTomorrow, it?.isHanafiAsr) },
        transitionSpec = {
          (fadeIn(enterSpec) + scaleIn(enterSpec, initialScale = 0.9f)).togetherWith(fadeOut(exitSpec))
        },
        label = "nextPrayer",
      ) { target ->
        HeroText(target)
      }
    }
  }
}

@Composable
private fun heroName(next: NextPrayer): String {
  val name = stringResource(next.prayer.labelRes)
  return when {
    next.isTomorrow -> stringResource(R.string.hero_tomorrow_prayer, name)
    next.isHanafiAsr -> stringResource(R.string.hero_hanafi_asr, name)
    else -> name
  }
}

@Composable
private fun HeroText(next: NextPrayer?) {
  val colors = MaterialTheme.colorScheme
  val formatters = LocalFormatters.current
  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    if (next == null) {
      Text(
        text = stringResource(R.string.hero_no_upcoming),
        style = MaterialTheme.typography.titleLarge,
        color = colors.onPrimaryContainer,
        textAlign = TextAlign.Center,
      )
      return@Column
    }
    Text(
      text = heroName(next),
      style = MaterialTheme.typography.titleLargeEmphasized,
      color = colors.onPrimaryContainer,
      textAlign = TextAlign.Center,
    )
    Text(
      text = formatters.time(next.time, markerSize = 28.sp),
      style = MaterialTheme.typography.displayLarge.copy(
        fontFamily = GoogleSansFlexRounded,
        fontWeight = FontWeight.Medium,
        fontSize = 60.sp,
        lineHeight = 64.sp,
      ),
      color = colors.onPrimaryContainer,
      maxLines = 1,
    )
    Text(
      text = countdownText(next.minutesUntil),
      style = MaterialTheme.typography.titleMedium,
      color = colors.onPrimaryContainer.copy(alpha = 0.8f),
      textAlign = TextAlign.Center,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun PrayerHeroPreview() {
  PreviewTheme {
    val times = PreviewData.times()
    PrayerHero(
      next = NextPrayer(Prayer.Asr, times[Prayer.Asr]!!, 83, isTomorrow = false),
      progress = 0.62f,
      modifier = Modifier.padding(24.dp),
    )
  }
}
