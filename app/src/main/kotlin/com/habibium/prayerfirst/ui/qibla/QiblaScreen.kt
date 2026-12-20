package com.habibium.prayerfirst.ui.qibla

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.ui.common.EmptyState
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import com.habibium.prayerfirst.ui.theme.GoogleSansFlexRounded
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(onSearchCity: () -> Unit) {
  val container = LocalContext.current.appContainer
  val viewModel = viewModel { QiblaViewModel(container.settingsRepository) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  QiblaScaffold {
    when (val current = state) {
      QiblaUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(64.dp))
      }
      QiblaUiState.NoLocation -> EmptyState(
        icon = R.drawable.ic_location_off,
        title = stringResource(R.string.today_no_location_title),
        body = stringResource(R.string.qibla_no_location_body),
      ) {
        Button(onClick = onSearchCity) { Text(stringResource(R.string.action_search_city)) }
      }
      is QiblaUiState.Ready -> {
        val compass = rememberCompassState(current.bearingDegrees, current.declinationDegrees)
        QiblaContent(
          state = current,
          compassAvailable = compass.isAvailable,
          hasReading = compass.hasReading,
          aligned = compass.aligned,
          turnRight = compass.turnRight,
          lowAccuracy = compass.lowAccuracy,
          heading = { compass.heading },
        )
      }
    }
  }
}

@Composable
private fun QiblaScaffold(content: @Composable () -> Unit) {
  Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_qibla)) }) }) { padding ->
    Box(Modifier.padding(padding)) { content() }
  }
}

@Composable
fun QiblaContent(
  state: QiblaUiState.Ready,
  compassAvailable: Boolean,
  hasReading: Boolean,
  aligned: Boolean,
  turnRight: Boolean,
  lowAccuracy: Boolean,
  heading: () -> Float,
) {
  val haptics = LocalHapticFeedback.current
  LaunchedEffect(aligned) {
    if (aligned) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
  }
  val formatters = LocalFormatters.current
  val bearingText = stringResource(R.string.qibla_degrees, formatters.number(state.bearingDegrees.roundToInt()))

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (compassAvailable) {
      QiblaDial(heading = heading, bearing = state.bearingDegrees, aligned = aligned && hasReading, modifier = Modifier.padding(vertical = 16.dp))
      StatusLine(hasReading = hasReading, aligned = aligned, turnRight = turnRight)
    } else {
      Spacer(Modifier.height(48.dp))
      Icon(
        painter = painterResource(R.drawable.ic_explore_off),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(48.dp),
      )
      Spacer(Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.qibla_no_sensor, bearingText),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    Spacer(Modifier.height(24.dp))
    Text(
      text = bearingText,
      style = MaterialTheme.typography.displayLarge.copy(fontFamily = GoogleSansFlexRounded, fontWeight = FontWeight.Medium, fontSize = 64.sp),
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = stringResource(R.string.qibla_from_true_north),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.qibla_distance, formatters.groupedNumber(state.distanceKm.roundToInt())),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    AnimatedVisibility(visible = compassAvailable && lowAccuracy, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
      CalibrationHint(Modifier.padding(top = 24.dp))
    }
    Spacer(Modifier.height(24.dp))
  }
}

@Composable
private fun StatusLine(hasReading: Boolean, aligned: Boolean, turnRight: Boolean) {
  val status = when {
    !hasReading -> R.string.qibla_waiting
    aligned -> R.string.qibla_aligned
    turnRight -> R.string.qibla_turn_right
    else -> R.string.qibla_turn_left
  }
  AnimatedContent(
    targetState = status,
    transitionSpec = { fadeIn().togetherWith(fadeOut()) },
    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    label = "qiblaStatus",
  ) { res ->
    Text(
      text = stringResource(res),
      style = if (res == R.string.qibla_aligned) MaterialTheme.typography.headlineSmallEmphasized else MaterialTheme.typography.headlineSmall,
      color = if (res == R.string.qibla_aligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun CalibrationHint(modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.widthIn(max = 480.dp).fillMaxWidth(),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    shape = MaterialTheme.shapes.large,
  ) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(painterResource(R.drawable.ic_error), contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
      Spacer(Modifier.width(16.dp))
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = stringResource(R.string.qibla_calibrate_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text = stringResource(R.string.qibla_calibrate_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }
    }
  }
}

private val PreviewState = QiblaUiState.Ready("Dhaka", bearingDegrees = 277.6f, distanceKm = 5012.4, declinationDegrees = -0.6f)

@ScreenPreviews
@Composable
private fun QiblaPreview() {
  PreviewTheme {
    QiblaScaffold {
      QiblaContent(PreviewState, compassAvailable = true, hasReading = true, aligned = false, turnRight = true, lowAccuracy = true, heading = { 240f })
    }
  }
}

@ScreenPreviews
@Composable
private fun QiblaAlignedPreview() {
  PreviewTheme {
    QiblaScaffold {
      QiblaContent(PreviewState, compassAvailable = true, hasReading = true, aligned = true, turnRight = true, lowAccuracy = false, heading = { 276f })
    }
  }
}
