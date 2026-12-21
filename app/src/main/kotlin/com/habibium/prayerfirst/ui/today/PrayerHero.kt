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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import com.habibium.prayerfirst.data.DayPeriod
import com.habibium.prayerfirst.ui.common.PeriodGlyph
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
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
fun PrayerHero(
  next: NextPrayer?,
  progress: Float,
  size: Dp,
  modifier: Modifier = Modifier,
  heroColors: HeroColors = HeroColors.fromTheme(),
) {
  val colors = MaterialTheme.colorScheme
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
    label = "windowProgress",
  )
  val density = LocalDensity.current
  val scale = size / HeroDesignSize
  val stroke = with(density) { Stroke(width = (10.dp * scale).coerceAtLeast(6.dp).toPx(), cap = StrokeCap.Round) }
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
      .size(size)
      .clearAndSetSemantics { contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    CircularWavyProgressIndicator(
      progress = { animatedProgress },
      modifier = Modifier.fillMaxSize(),
      color = heroColors.ring,
      trackColor = heroColors.track,
      stroke = stroke,
      trackStroke = stroke,
      amplitude = { if (it in 0.02f..0.98f) 0.6f else 0f },
      wavelength = 40.dp,
      waveSpeed = 0.dp,
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(26.dp * scale)
        .background(heroColors.cookie, MaterialShapes.Cookie12Sided.toShape()),
      contentAlignment = Alignment.Center,
    ) {
      val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
      val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
      AnimatedContent(
        targetState = next,
        contentKey = { it?.prayer to it?.isTomorrow },
        transitionSpec = {
          (fadeIn(enterSpec) + scaleIn(enterSpec, initialScale = 0.9f)).togetherWith(fadeOut(exitSpec))
        },
        label = "nextPrayer",
      ) { target ->
        HeroText(target, scale, heroColors.content)
      }
    }
  }
}

@Composable
internal fun heroName(next: NextPrayer): String {
  val name = stringResource(next.prayer.labelRes)
  return if (next.isTomorrow) stringResource(R.string.hero_tomorrow_prayer, name) else name
}

@Composable
private fun HeroText(next: NextPrayer?, scale: Float, content: Color) {
  val colors = MaterialTheme.colorScheme
  val formatters = LocalFormatters.current
  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    if (next == null) {
      Text(
        text = stringResource(R.string.hero_no_upcoming),
        style = MaterialTheme.typography.titleLarge,
        color = content,
        textAlign = TextAlign.Center,
      )
      return@Column
    }
    Text(
      text = heroName(next),
      style = MaterialTheme.typography.titleLargeEmphasized.let { it.copy(fontSize = it.fontSize * scale.coerceAtLeast(0.75f)) },
      color = content,
      textAlign = TextAlign.Center,
    )
    Text(
      text = formatters.time(next.time, markerSize = 28.sp * scale),
      style = MaterialTheme.typography.displayLarge.copy(
        fontFamily = GoogleSansFlexRounded,
        fontWeight = FontWeight.Medium,
        fontSize = 60.sp * scale,
        lineHeight = 64.sp * scale,
      ),
      color = content,
      maxLines = 1,
    )
    Text(
      text = countdownText(next.minutesUntil),
      style = MaterialTheme.typography.titleMedium.let { it.copy(fontSize = it.fontSize * scale.coerceAtLeast(0.8f)) },
      color = content.copy(alpha = 0.8f),
      textAlign = TextAlign.Center,
    )
  }
}

/** [cookie] backs the text inside the ring; [content] is that text, and the compact hero's. */
@Immutable
data class HeroColors(val ring: Color, val track: Color, val cookie: Color, val content: Color) {
  companion object {
    @Composable
    fun fromTheme(): HeroColors {
      val colors = MaterialTheme.colorScheme
      return HeroColors(colors.primary, colors.surfaceContainerHighest, colors.primaryContainer, colors.onPrimaryContainer)
    }

    /** Glassy white on a dark sky, ink on a bright one. */
    fun onSky(dark: Boolean): HeroColors = if (dark) {
      HeroColors(Color.White, Color.White.copy(alpha = 0.28f), Color(0xFF0E1736).copy(alpha = 0.55f), Color.White)
    } else {
      HeroColors(Color(0xFF1B2B48), Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.72f), Color(0xFF1B2B48))
    }
  }
}

/** The ring and text are laid out for this size and scale with it. */
private val HeroDesignSize = 300.dp

/** A single line of hero for screens too short for the ring: glyph, name, time and countdown. */
@Composable
fun CompactHero(
  next: NextPrayer?,
  progress: Float,
  modifier: Modifier = Modifier,
  heroColors: HeroColors = HeroColors.fromTheme(),
) {
  val colors = MaterialTheme.colorScheme
  val formatters = LocalFormatters.current
  val animatedProgress by animateFloatAsState(progress, MaterialTheme.motionScheme.slowEffectsSpec(), label = "windowProgress")
  val description = next?.let {
    stringResource(R.string.hero_description, heroName(it), formatters.time(it.time), countdownText(it.minutesUntil))
  } ?: stringResource(R.string.hero_no_upcoming)
  Row(
    modifier = modifier.clearAndSetSemantics { contentDescription = description },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
      CircularWavyProgressIndicator(
        progress = { animatedProgress },
        modifier = Modifier.fillMaxSize(),
        color = heroColors.ring,
        trackColor = heroColors.track,
        amplitude = { 0f },
      )
      val period = next?.prayer?.let { prayer -> DayPeriod.entries.firstOrNull { it.prayer == prayer } }
      if (period != null) PeriodGlyph(period, heroColors.content, size = 28.dp)
    }
    Spacer(Modifier.width(16.dp))
    if (next == null) {
      Text(stringResource(R.string.hero_no_upcoming), style = MaterialTheme.typography.titleLarge)
      return@Row
    }
    Column {
      Text(heroName(next), style = MaterialTheme.typography.titleMediumEmphasized, color = heroColors.content)
      Text(
        text = formatters.time(next.time, markerSize = 18.sp),
        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = GoogleSansFlexRounded, fontWeight = FontWeight.Medium),
        color = heroColors.content,
        maxLines = 1,
      )
    }
    Spacer(Modifier.weight(1f).widthIn(min = 12.dp))
    Text(
      text = countdownText(next.minutesUntil),
      style = MaterialTheme.typography.titleMedium,
      color = heroColors.content.copy(alpha = 0.8f),
      textAlign = TextAlign.End,
      maxLines = 2,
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
      size = 300.dp,
      modifier = Modifier.padding(24.dp),
    )
  }
}
