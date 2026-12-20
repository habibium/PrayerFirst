package com.habibium.prayerfirst.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Section title above a segmented group, in the style of Pixel Settings. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = modifier
      .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)
      .semantics { heading() },
  )
}

@Composable
fun SegmentedColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    content = content,
  )
}

@Composable
fun segmentedShapes(index: Int, count: Int): ListItemShapes = ListItemDefaults.segmentedShapes(index, count)

@Composable
fun RowIcon(@DrawableRes icon: Int) {
  Icon(painter = painterResource(icon), contentDescription = null)
}

@Composable
fun NavigationRow(
  title: String,
  onClick: () -> Unit,
  shapes: ListItemShapes,
  modifier: Modifier = Modifier,
  @DrawableRes icon: Int? = null,
  summary: String? = null,
  trailing: @Composable (() -> Unit)? = null,
) {
  SegmentedListItem(
    onClick = onClick,
    shapes = shapes,
    modifier = modifier,
    leadingContent = icon?.let { { RowIcon(it) } },
    supportingContent = summary?.let { { Text(it) } },
    trailingContent = trailing,
  ) {
    Text(title)
  }
}

@Composable
fun SwitchRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  shapes: ListItemShapes,
  modifier: Modifier = Modifier,
  @DrawableRes icon: Int? = null,
  summary: String? = null,
  enabled: Boolean = true,
) {
  SegmentedListItem(
    checked = checked,
    onCheckedChange = onCheckedChange,
    shapes = shapes,
    modifier = modifier,
    enabled = enabled,
    colors = unselectedSegmentedColors(),
    leadingContent = icon?.let { { RowIcon(it) } },
    supportingContent = summary?.let { { Text(it) } },
    trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
  ) {
    Text(title)
  }
}

@Composable
fun StaticRow(
  title: String,
  shapes: ListItemShapes,
  modifier: Modifier = Modifier,
  @DrawableRes icon: Int? = null,
  summary: String? = null,
  trailing: @Composable (() -> Unit)? = null,
) {
  SegmentedListItem(
    shapes = shapes,
    modifier = modifier,
    leadingContent = icon?.let { { RowIcon(it) } },
    supportingContent = summary?.let { { Text(it) } },
    trailingContent = trailing,
  ) {
    Text(title)
  }
}

/** Toggle rows keep the resting container; the switch alone shows state, as in Pixel Settings. */
@Composable
fun unselectedSegmentedColors(container: Color = MaterialTheme.colorScheme.surface): ListItemColors =
  ListItemDefaults.segmentedColors(containerColor = container, selectedContainerColor = container)
