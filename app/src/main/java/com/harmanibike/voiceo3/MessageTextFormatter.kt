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
    private val sectionHeading = Regex("(?im)^(PERTANYAAN|JAWABAN|SUMBER)\\s*$")

    fun normalizeEscapedLineBreaks(value: String): String {
        return value
            .replace("\\\\r\\\\n", "\n")
            .replace("\\r\\n", "\n")
            .replace("\\n", "\n")
            .replace("\\r", "\n")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
    }

    fun toStyledText(value: String): CharSequence {
        val result = SpannableStringBuilder(value)
        sectionHeading.findAll(value).forEach { match ->
            result.setSpan(
                StyleSpan(Typeface.BOLD),
                match.range.first,
                match.range.last + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        return result
    }
}
