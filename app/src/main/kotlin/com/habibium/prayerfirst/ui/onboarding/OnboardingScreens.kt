package com.habibium.prayerfirst.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.graphics.shapes.RoundedPolygon
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.appContainer
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.ui.common.MethodOption
import com.habibium.prayerfirst.ui.common.rememberNotificationPermissionRequest
import com.habibium.prayerfirst.ui.location.LocatorStatus
import com.habibium.prayerfirst.ui.location.rememberLocationPermissionRequest
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import com.habibium.prayerfirst.ui.settings.startActivitySafely
import kotlinx.coroutines.launch

@Composable
private fun onboardingViewModel(): OnboardingViewModel {
  val container = LocalContext.current.appContainer
  return viewModel { OnboardingViewModel(container.settingsRepository, container.locationService) }
}

@Composable
fun WelcomeScreen(onChooseCity: () -> Unit, onLocationSet: () -> Unit) {
  val viewModel = onboardingViewModel()
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  LaunchedEffect(state.locationJustSet) {
    if (state.locationJustSet) {
      viewModel.onLocationJustSetHandled()
      onLocationSet()
    }
  }
  val requestLocation = rememberLocationPermissionRequest { granted ->
    if (granted) viewModel.useDeviceLocation() else viewModel.onPermissionDenied()
  }
  WelcomeContent(state.locatorStatus, onUseMyLocation = requestLocation, onChooseCity = onChooseCity)
}

@Composable
fun WelcomeContent(status: LocatorStatus, onUseMyLocation: () -> Unit, onChooseCity: () -> Unit) {
  OnboardingLayout(
    shape = MaterialShapes.Cookie12Sided,
    icon = R.drawable.ic_launcher_monochrome,
    iconSize = 168,
    title = stringResource(R.string.onboarding_welcome_title),
    body = stringResource(R.string.onboarding_welcome_body),
  ) {
    val message = when (status) {
      LocatorStatus.PermissionDenied -> stringResource(R.string.onboarding_location_denied)
      LocatorStatus.Unavailable -> stringResource(R.string.onboarding_location_unavailable)
      else -> null
    }
    if (message != null) {
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
      )
    }
    val locating = status == LocatorStatus.Locating
    LargeButton(onClick = onUseMyLocation, enabled = !locating) {
      AnimatedContent(targetState = locating, label = "locating") { busy ->
        if (busy) {
          LoadingIndicator(Modifier.size(32.dp), color = MaterialTheme.colorScheme.onPrimary)
        } else {
          Text(stringResource(R.string.action_use_my_location))
        }
      }
    }
    Spacer(Modifier.height(12.dp))
    LargeTonalButton(onClick = onChooseCity, enabled = !locating) {
      Text(stringResource(R.string.action_choose_city))
    }
  }
}

@Composable
fun MethodStepScreen(onContinue: () -> Unit) {
  val viewModel = onboardingViewModel()
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  MethodStepContent(
    locationName = state.location?.name,
    selected = state.method,
    suggested = state.suggestedMethod,
    onSelect = viewModel::selectMethod,
    onContinue = onContinue,
  )
}

@Composable
fun MethodStepContent(
  locationName: String?,
  selected: CalculationMethod,
  suggested: CalculationMethod?,
  onSelect: (CalculationMethod) -> Unit,
  onContinue: () -> Unit,
) {
  val methods = CalculationMethod.entries
  Scaffold(
    bottomBar = {
      Surface(color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
          LargeButton(onClick = onContinue, modifier = Modifier.widthIn(max = 480.dp)) { Text(stringResource(R.string.action_continue)) }
        }
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        top = padding.calculateTopPadding() + 32.dp,
        bottom = padding.calculateBottomPadding() + 16.dp,
        start = 16.dp,
        end = 16.dp,
      ),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item(key = "title") {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
          Text(
            text = stringResource(R.string.onboarding_method_title),
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.semantics { heading() },
          )
          Spacer(Modifier.height(12.dp))
          Text(
            text = if (locationName != null) {
              stringResource(R.string.onboarding_method_body, locationName)
            } else {
              stringResource(R.string.onboarding_method_body_generic)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(24.dp))
        }
      }
      itemsIndexed(methods, key = { _, method -> method.name }) { index, method ->
        MethodOption(
          method = method,
          selected = method == selected,
          suggested = method == suggested,
          index = index,
          count = methods.size,
          onSelect = onSelect,
          modifier = Modifier.widthIn(max = 560.dp).padding(bottom = ListItemDefaults.SegmentedGap),
        )
      }
    }
  }
}

@Composable
fun NotificationStepScreen(onNeedsExactAlarms: () -> Unit, onDone: () -> Unit) {
  val viewModel = onboardingViewModel()
  val reminderScheduler = LocalContext.current.appContainer.reminderScheduler
  val finish = rememberFinishOnboarding(viewModel, onDone)
  val next: () -> Unit = { if (reminderScheduler.canScheduleExactAlarms()) finish() else onNeedsExactAlarms() }
  val requestPermission = rememberNotificationPermissionRequest { next() }
  NotificationStepContent(onAllow = requestPermission, onSkip = next)
}

@Composable
fun NotificationStepContent(onAllow: () -> Unit, onSkip: () -> Unit) {
  OnboardingLayout(
    shape = MaterialShapes.Sunny,
    icon = R.drawable.ic_notifications_filled,
    iconSize = 72,
    title = stringResource(R.string.onboarding_notifications_title),
    body = stringResource(R.string.onboarding_notifications_body),
  ) {
    LargeButton(onClick = onAllow) { Text(stringResource(R.string.action_allow_notifications)) }
    Spacer(Modifier.height(12.dp))
    TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
      Text(stringResource(R.string.action_not_now), style = MaterialTheme.typography.titleMedium)
    }
  }
}

@Composable
fun ExactAlarmStepScreen(onDone: () -> Unit) {
  val viewModel = onboardingViewModel()
  val context = LocalContext.current
  val reminderScheduler = context.appContainer.reminderScheduler
  val finish = rememberFinishOnboarding(viewModel, onDone)
  LifecycleResumeEffect(reminderScheduler) {
    if (reminderScheduler.canScheduleExactAlarms()) finish()
    onPauseOrDispose {}
  }
  ExactAlarmStepContent(
    onAllow = { reminderScheduler.exactAlarmSettingsIntent()?.let(context::startActivitySafely) ?: finish() },
    onSkip = finish,
  )
}

@Composable
fun ExactAlarmStepContent(onAllow: () -> Unit, onSkip: () -> Unit) {
  OnboardingLayout(
    shape = MaterialShapes.Clover8Leaf,
    icon = R.drawable.ic_alarm,
    iconSize = 72,
    title = stringResource(R.string.onboarding_exact_alarms_title),
    body = stringResource(R.string.onboarding_exact_alarms_body),
  ) {
    LargeButton(onClick = onAllow) { Text(stringResource(R.string.action_allow)) }
    Spacer(Modifier.height(12.dp))
    TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
      Text(stringResource(R.string.action_not_now), style = MaterialTheme.typography.titleMedium)
    }
  }
}

/** Marks onboarding complete once, however many times the returned action fires. */
@Composable
private fun rememberFinishOnboarding(viewModel: OnboardingViewModel, onDone: () -> Unit): () -> Unit {
  val scope = rememberCoroutineScope()
  val latestOnDone by rememberUpdatedState(onDone)
  var finishing by remember { mutableStateOf(false) }
  return {
    if (!finishing) {
      finishing = true
      scope.launch {
        viewModel.complete()
        latestOnDone()
      }
    }
  }
}

@Composable
private fun OnboardingLayout(
  shape: RoundedPolygon,
  @DrawableRes icon: Int,
  iconSize: Int,
  title: String,
  body: String,
  actions: @Composable ColumnScope.() -> Unit,
) {
  Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(Modifier.weight(1f))
      Box(
        modifier = Modifier.size(220.dp).background(MaterialTheme.colorScheme.primaryContainer, shape.toShape()),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(icon),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(iconSize.dp),
        )
      }
      Spacer(Modifier.height(40.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.displaySmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 480.dp).semantics { heading() },
      )
      Spacer(Modifier.height(16.dp))
      Text(
        text = body,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 480.dp),
      )
      Spacer(Modifier.weight(1f))
      Spacer(Modifier.height(32.dp))
      Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), content = actions)
    }
  }
}

@Composable
private fun LargeButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
  val height = ButtonDefaults.MediumContainerHeight
  Button(
    onClick = onClick,
    enabled = enabled,
    shapes = ButtonDefaults.shapesFor(height),
    contentPadding = ButtonDefaults.contentPaddingFor(height),
    modifier = modifier.fillMaxWidth().heightIn(min = height),
  ) {
    ProvideTextStyle(ButtonDefaults.textStyleFor(height)) { content() }
  }
}

@Composable
private fun LargeTonalButton(onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) {
  val height = ButtonDefaults.MediumContainerHeight
  FilledTonalButton(
    onClick = onClick,
    enabled = enabled,
    shapes = ButtonDefaults.shapesFor(height),
    contentPadding = ButtonDefaults.contentPaddingFor(height),
    modifier = Modifier.fillMaxWidth().heightIn(min = height),
  ) {
    ProvideTextStyle(ButtonDefaults.textStyleFor(height)) { content() }
  }
}

@ScreenPreviews
@Composable
private fun WelcomePreview() {
  PreviewTheme { WelcomeContent(LocatorStatus.Idle, onUseMyLocation = {}, onChooseCity = {}) }
}

@ScreenPreviews
@Composable
private fun MethodStepPreview() {
  PreviewTheme {
    MethodStepContent("Dhaka", CalculationMethod.Karachi, CalculationMethod.Karachi, onSelect = {}, onContinue = {})
  }
}

@ScreenPreviews
@Composable
private fun NotificationStepPreview() {
  PreviewTheme { NotificationStepContent(onAllow = {}, onSkip = {}) }
}

@ScreenPreviews
@Composable
private fun ExactAlarmStepPreview() {
  PreviewTheme { ExactAlarmStepContent(onAllow = {}, onSkip = {}) }
}
