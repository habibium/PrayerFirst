package com.habibium.prayerfirst.platform

/** Wraps in FSI…PDI so this text's script can't reorder its neighbours or flip the paragraph direction. */
internal fun String.bidiIsolated(): String = "\u2068$this\u2069"
