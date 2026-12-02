package com.harmanibike.voiceo3

/** Detects explicit LaTeX delimiters without treating ordinary prose as mathematics. */
internal object MathMarkupDetector {
    private val delimiters = Regex("""\$\$[\s\S]+?\$\$|\\\[[\s\S]+?\\\]|\\\([\s\S]+?\\\)|(?<!\\)\$(?!\$)[^$\n]+\$""")

    fun containsMath(value: String): Boolean = delimiters.containsMatchIn(value)
}
