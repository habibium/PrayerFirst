package com.habibium.prayerfirst.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.CalculationMethod

/** Single-choice row for a calculation method; the suggested one carries a small tag. */
@Composable
fun MethodOption(
  method: CalculationMethod,
  selected: Boolean,
  suggested: Boolean,
  index: Int,
  count: Int,
  onSelect: (CalculationMethod) -> Unit,
  modifier: Modifier = Modifier,
) {
  SegmentedListItem(
    selected = selected,
    onClick = { onSelect(method) },
    shapes = segmentedShapes(index, count),
    modifier = modifier.semantics { role = Role.RadioButton },
    supportingContent = {
      Text(
        if (suggested) stringResource(R.string.method_suggested_region, stringResource(method.regionRes)) else stringResource(method.regionRes),
      )
    },
    trailingContent = if (selected) {
      { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
    } else if (suggested) {
      { SuggestedTag() }
    } else {
      null
    },
  ) {
    Text(stringResource(method.nameRes))
  }
}

@Composable
private fun SuggestedTag() {
  Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
    Text(
      text = stringResource(R.string.method_suggested),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onTertiaryContainer,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}
