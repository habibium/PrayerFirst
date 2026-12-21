package com.habibium.prayerfirst.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.core.CalculationMethod
import com.habibium.prayerfirst.core.Prayer
import com.habibium.prayerfirst.core.TwilightParam
import java.time.ZonedDateTime

/** How [method] places [prayer]: the sun's depth below the horizon, or minutes after Maghrib. */
@Composable
fun methodRuleText(method: CalculationMethod, prayer: Prayer): String {
  val formatters = LocalFormatters.current
  val rule = if (prayer == Prayer.Fajr) TwilightParam.Angle(method.params.fajr) else method.params.isha
  return when (rule) {
    is TwilightParam.Angle -> stringResource(R.string.method_rule_angle, formatters.decimal(rule.degrees))
    is TwilightParam.Minutes -> stringResource(R.string.method_rule_minutes, formatters.number(rule.minutes.toInt()))
  }
}

@get:StringRes
val CalculationMethod.shortNameRes: Int
  get() = when (this) {
    CalculationMethod.MWL -> R.string.method_mwl_short
    CalculationMethod.ISNA -> R.string.method_isna_short
    CalculationMethod.Egypt -> R.string.method_egypt_short
    CalculationMethod.Makkah -> R.string.method_makkah_short
    CalculationMethod.Karachi -> R.string.method_karachi_short
    CalculationMethod.France -> R.string.method_france_short
    CalculationMethod.Russia -> R.string.method_russia_short
    CalculationMethod.Singapore -> R.string.method_singapore_short
  }

/**
 * Picks the method for one prayer: the default first, then every other method with its rule and,
 * when [times] is known, the time it gives today. Selecting null means "same as default".
 */
@Composable
fun MethodOverrideDialog(
  prayer: Prayer,
  defaultMethod: CalculationMethod,
  selected: CalculationMethod?,
  times: Map<CalculationMethod, ZonedDateTime?>?,
  onSelect: (CalculationMethod?) -> Unit,
  onDismiss: () -> Unit,
) {
  val formatters = LocalFormatters.current
  val name = stringResource(prayer.labelRes)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.method_override_title, name)) },
    text = {
      Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
        Text(
          stringResource(R.string.method_override_body, name),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        MethodOption(
          title = stringResource(R.string.method_same_as_default),
          detail = stringResource(R.string.method_default_detail, stringResource(defaultMethod.shortNameRes), methodRuleText(defaultMethod, prayer)),
          time = times?.get(defaultMethod)?.let(formatters::time),
          selected = selected == null,
          onClick = { onSelect(null) },
        )
        val others = CalculationMethod.entries.filter { it != defaultMethod }
        val ordered = if (times == null) others else others.sortedBy { times[it]?.toInstant() }
        ordered.forEach { method ->
          MethodOption(
            title = stringResource(method.shortNameRes),
            detail = methodRuleText(method, prayer),
            time = times?.get(method)?.let(formatters::time),
            selected = selected == method,
            onClick = { onSelect(method) },
          )
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
  )
}

@Composable
private fun MethodOption(title: String, detail: String, time: String?, selected: Boolean, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RadioButton(selected = selected, onClick = null)
    Spacer(Modifier.width(16.dp))
    Column(Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (time != null) {
      Spacer(Modifier.width(12.dp))
      Text(time, style = if (selected) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium)
    }
  }
}
