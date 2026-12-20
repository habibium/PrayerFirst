package com.habibium.prayerfirst.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.ui.common.LocalFormatters
import com.habibium.prayerfirst.ui.common.hijriDateText
import com.habibium.prayerfirst.ui.common.labelRes
import java.time.DayOfWeek

val CalendarCellHeight: Dp = 60.dp
const val CalendarRows = 6

@Composable
fun WeekdayHeader(firstDayOfWeek: DayOfWeek, modifier: Modifier = Modifier) {
  val formatters = LocalFormatters.current
  Row(modifier.fillMaxWidth()) {
    for (i in 0 until 7) {
      val day = firstDayOfWeek.plus(i.toLong())
      Text(
        text = formatters.narrowWeekday(day),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f).clearAndSetSemantics {},
      )
    }
  }
}

@Composable
fun MonthGrid(month: CalendarMonth, onDayClick: (CalendarDay) -> Unit, modifier: Modifier = Modifier) {
  Column(modifier.fillMaxWidth()) {
    for (row in 0 until CalendarRows) {
      Row(Modifier.fillMaxWidth().height(CalendarCellHeight)) {
        for (column in 0 until 7) {
          val index = row * 7 + column - month.leadingBlanks
          val day = month.days.getOrNull(index)
          Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (day != null) DayCell(day, onDayClick)
          }
        }
      }
    }
  }
}

@Composable
private fun DayCell(day: CalendarDay, onDayClick: (CalendarDay) -> Unit) {
  val colors = MaterialTheme.colorScheme
  val formatters = LocalFormatters.current
  val hasEvents = day.events.isNotEmpty()
  val container = when {
    day.isToday -> colors.primary
    hasEvents -> colors.tertiaryContainer
    else -> null
  }
  val primaryText = when {
    day.isToday -> colors.onPrimary
    hasEvents -> colors.onTertiaryContainer
    else -> colors.onSurface
  }
  val secondaryText = when {
    day.isToday -> colors.onPrimary.copy(alpha = 0.8f)
    hasEvents -> colors.onTertiaryContainer.copy(alpha = 0.8f)
    else -> colors.onSurfaceVariant
  }
  val shape = if (day.isToday) MaterialShapes.Cookie9Sided.toShape() else CircleShape
  val description = buildString {
    append(hijriDateText(day.hijri))
    append(", ")
    append(formatters.longDate(day.gregorian))
    if (day.isToday) append(", ").append(stringResource(R.string.calendar_today))
    day.events.forEach { append(", ").append(stringResource(it.labelRes)) }
  }

  Column(
    modifier = Modifier
      .size(52.dp)
      .clip(shape)
      .then(if (container != null) Modifier.background(container) else Modifier)
      .clickable { onDayClick(day) }
      .clearAndSetSemantics {
        contentDescription = description
        role = Role.Button
        onClick { onDayClick(day); true }
      },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = formatters.number(day.hijri.day),
      style = if (day.isToday) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium,
      color = primaryText,
    )
    Text(
      text = formatters.number(day.gregorian.dayOfMonth),
      style = MaterialTheme.typography.labelSmall,
      color = secondaryText,
    )
  }
}
