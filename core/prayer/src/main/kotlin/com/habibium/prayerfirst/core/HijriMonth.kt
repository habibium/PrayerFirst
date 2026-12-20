package com.habibium.prayerfirst.core

enum class HijriMonth(val arabicName: String, val transliteration: String) {
  Muharram("محرم", "Muharram"),
  Safar("صفر", "Safar"),
  RabiAlAwwal("ربيع الأول", "Rabi' al-Awwal"),
  RabiAlThani("ربيع الآخر", "Rabi' al-Thani"),
  JumadaAlUla("جمادى الأولى", "Jumada al-Ula"),
  JumadaAlAkhirah("جمادى الآخرة", "Jumada al-Akhirah"),
  Rajab("رجب", "Rajab"),
  Shaban("شعبان", "Sha'ban"),
  Ramadan("رمضان", "Ramadan"),
  Shawwal("شوال", "Shawwal"),
  DhuAlQadah("ذو القعدة", "Dhu al-Qa'dah"),
  DhuAlHijjah("ذو الحجة", "Dhu al-Hijjah");

  /** 1-based month number. */
  val number: Int get() = ordinal + 1

  companion object {
    fun of(number: Int): HijriMonth = entries[number - 1]
  }
}
