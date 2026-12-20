package com.habibium.prayerfirst.widget

/** Pre-formatted strings, so composition does no date math. */
sealed interface WidgetState {
  data object NoLocation : WidgetState

  data class Ready(
    val locationName: String,
    val nextName: String,
    val nextTime: String,
    val countdown: String,
    val hijriDate: String,
    val isTomorrow: Boolean,
    val rows: List<Row>,
    /** The prayers after the next one, possibly into tomorrow. */
    val upcoming: List<Row>,
  ) : WidgetState

  data class Row(val name: String, val time: String, val isNext: Boolean)
}
