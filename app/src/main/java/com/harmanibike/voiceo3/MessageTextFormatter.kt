package com.harmanibike.voiceo3

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.graphics.Typeface

/**
 * Normalizes text received from knowledge packs and other serialized sources
 * before it is shown in the conversation UI.
 */
internal object MessageTextFormatter {
    private val sectionHeading = Regex("(?im)^(PERTANYAAN|JAWABAN|SUMBER)\\\\s*$")

    fun normalizeEscapedLineBreaks(value: String): String {
        return value
            .replace("\\\\r\\\\n", "\\n")
            .replace("\\r\\n", "\\n")
            .replace("\\n", "\\n")
            .replace("\\r", "\\n")
            .replace("\r\\n", "\\n")
            .replace('\r', '\\n')
    }

    /** Returns heading offsets without depending on Android text classes. */
    fun sectionHeadingRanges(value: String): List<IntRange> =
        sectionHeading.findAll(value).map { it.range }.toList()

    fun toStyledText(value: String): CharSequence {
        val result = SpannableStringBuilder(value)
        sectionHeadingRanges(value).forEach { range ->
            result.setSpan(
                StyleSpan(Typeface.BOLD),
                range.first,
                range.last + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        return result
    }
}
