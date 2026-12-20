package com.habibium.prayerfirst.core

/** [month] and [day] are the event's 1-based Hijri date. */
enum class IslamicEvent(val month: Int, val day: Int) {
  IslamicNewYear(1, 1),
  Ashura(1, 10),
  MawlidAnNabi(3, 12),
  IsraMiraj(7, 27),
  MidShaban(8, 15),
  RamadanStart(9, 1),
  LaylatAlQadr(9, 27),
  EidAlFitr(10, 1),
  DayOfArafah(12, 9),
  EidAlAdha(12, 10),
}
