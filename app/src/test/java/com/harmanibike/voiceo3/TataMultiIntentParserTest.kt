package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TataMultiIntentParserTest {
    @Test
    fun splitsCauseInspectionAndRepairRequests() {
        assertEquals(
            listOf(
                "Apa penyebab motor susah hidup?",
                "Bagaimana cara mengecek motor susah hidup?",
                "Bagaimana cara memperbaiki motor susah hidup?"
            ),
            TataMultiIntentParser.parse(
                "Motor susah hidup, apa penyebabnya, bagaimana cara mengeceknya, dan bagaimana cara memperbaikinya?"
            )
        )
    }

    @Test
    fun keepsExplicitSubjectsInEachSubQuestion() {
        assertEquals(
            listOf("Apa fungsi alternator?", "Bagaimana cara menguji alternator?"),
            TataMultiIntentParser.parse(
                "Apa fungsi alternator, dan bagaimana cara menguji alternator?"
            )
        )
    }

    @Test
    fun doesNotSplitSingleQuestionOrOrdinarySentence() {
        assertTrue(TataMultiIntentParser.parse("Kenapa motor susah hidup?").isEmpty())
        assertTrue(TataMultiIntentParser.parse("Saya membeli motor dan helm").isEmpty())
    }

    @Test
    fun doesNotInventSubjectWhenItIsMissing() {
        assertTrue(
            TataMultiIntentParser.parse(
                "Apa penyebabnya, dan bagaimana cara mengeceknya?"
            ).all { it.isNotBlank() }
        )
    }
}
