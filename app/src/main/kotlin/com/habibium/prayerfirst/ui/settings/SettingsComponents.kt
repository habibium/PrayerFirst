package com.habibium.prayerfirst.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.ui.common.SectionTitle
import com.habibium.prayerfirst.ui.common.SegmentedColumn

private val MaxContentWidth = 640.dp

/** Pixel Settings style page: large collapsing title over a surfaceContainer background. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScaffold(
  title: String,
  onBack: () -> Unit,
  actions: @Composable RowScope.() -> Unit = {},
  content: LazyListScope.() -> Unit,
) {
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
  val background = MaterialTheme.colorScheme.surfaceContainer
  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    containerColor = background,
    topBar = {
      LargeFlexibleTopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
          }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        top = padding.calculateTopPadding(),
        bottom = padding.calculateBottomPadding() + 24.dp,
        start = 16.dp,
        end = 16.dp,
      ),
      horizontalAlignment = Alignment.CenterHorizontally,
      content = content,
    )
  }
}

fun LazyListScope.settingsSection(key: String, @StringRes title: Int?, content: @Composable ColumnScope.() -> Unit) {
  item(key = key, contentType = "section") {
    Column(Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()) {
      if (title != null) SectionTitle(stringResource(title)) else Spacer(Modifier.height(8.dp))
      SegmentedColumn(content = content)
    }
  }
}

/** Connected single-choice toggle buttons (M3 Expressive button group). */
@Composable
fun <T> ConnectedChoice(
  options: List<T>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  label: @Composable (T) -> String,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
  ) {
    options.forEachIndexed { index, option ->
      ToggleButton(
        checked = option == selected,
        onCheckedChange = { onSelect(option) },
        modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
        shapes = when (index) {
          0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
          options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
          else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        },
      ) {
        Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
fun Stepper(
  value: Int,
  range: IntRange,
  valueText: String,
  onValueChange: (Int) -> Unit,
  decreaseDescription: String,
  increaseDescription: String,
  modifier: Modifier = Modifier,
) {
  Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    FilledTonalIconButton(onClick = { onValueChange(value - 1) }, enabled = value > range.first) {
      Icon(painterResource(R.drawable.ic_remove), contentDescription = decreaseDescription)
    }
    Text(
      text = valueText,
      style = MaterialTheme.typography.titleMedium,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(min = 56.dp),
    )
    FilledTonalIconButton(onClick = { onValueChange(value + 1) }, enabled = value < range.last) {
      Icon(painterResource(R.drawable.ic_add), contentDescription = increaseDescription)
    }
  }
}
