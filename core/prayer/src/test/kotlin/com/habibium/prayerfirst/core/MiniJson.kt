package com.habibium.prayerfirst.core

/** Minimal JSON reader for golden test data; keeps the core module free of a JSON dependency. */
internal class MiniJson private constructor(private val s: String) {
  private var i = 0

  companion object {
    fun parse(text: String): Any? = MiniJson(text).run { value().also { skipWs(); check(i == s.length) } }
  }

  private fun value(): Any? {
    skipWs()
    return when (val c = s[i]) {
      '{' -> obj()
      '[' -> arr()
      '"' -> str()
      't' -> literal("true", true)
      'f' -> literal("false", false)
      'n' -> literal("null", null)
      else -> if (c == '-' || c.isDigit()) num() else error("Unexpected '$c' at $i")
    }
  }

  private fun obj(): Map<String, Any?> {
    val map = LinkedHashMap<String, Any?>()
    i++
    skipWs()
    if (s[i] == '}') return map.also { i++ }
    while (true) {
      skipWs()
      val key = str()
      skipWs()
      expect(':')
      map[key] = value()
      skipWs()
      if (s[i++] == '}') return map
    }
  }

  private fun arr(): List<Any?> {
    val list = ArrayList<Any?>()
    i++
    skipWs()
    if (s[i] == ']') return list.also { i++ }
    while (true) {
      list += value()
      skipWs()
      if (s[i++] == ']') return list
    }
  }

  private fun str(): String {
    expect('"')
    val sb = StringBuilder()
    while (true) {
      when (val c = s[i++]) {
        '"' -> return sb.toString()
        '\\' -> when (val e = s[i++]) {
          'u' -> sb.append(s.substring(i, i + 4).toInt(16).toChar()).also { i += 4 }
          'n' -> sb.append('\n')
          't' -> sb.append('\t')
          else -> sb.append(e)
        }
        else -> sb.append(c)
      }
    }
  }

  private fun num(): Double {
    val start = i
    while (i < s.length && s[i] in "+-0123456789.eE") i++
    return s.substring(start, i).toDouble()
  }

  private fun literal(word: String, result: Any?): Any? {
    check(s.startsWith(word, i)) { "Expected $word at $i" }
    i += word.length
    return result
  }

  private fun expect(c: Char) {
    check(s[i] == c) { "Expected '$c' at $i" }
    i++
  }

  private fun skipWs() {
    while (i < s.length && s[i].isWhitespace()) i++
  }
}
