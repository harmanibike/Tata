package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Test

class TataIntentClassifierTest {
    private val classifier = TataIntentClassifier()

    @Test
    fun recognizesNaturalIndonesianFollowUpQuestions() {
        listOf(
            "Apa penyebabnya?",
            "Apa dampaknya?",
            "Apa hubungannya?",
            "Bagaimana penerapannya?",
            "Bagaimana cara memeriksanya?",
            "Contoh nyata"
        ).forEach { phrase ->
            assertEquals(phrase, TataIntent.FOLLOW_UP, classifier.classify(phrase))
        }
    }

    @Test
    fun recognizesEllipticalRepairFollowUps() {
        listOf(
            "Kalau sudah diganti masih sama?",
            "Setelah diperbaiki tetap begitu?",
            "Masih sama?"
        ).forEach { phrase ->
            assertEquals(phrase, TataIntent.FOLLOW_UP, classifier.classify(phrase))
        }
    }

    @Test
    fun doesNotMisclassifyStandaloneQuestionsAsFollowUps() {
        assertEquals(
            TataIntent.UNKNOWN,
            classifier.classify("Bagaimana cara memperbaiki motor mogok?")
        )
        assertEquals(
            TataIntent.UNKNOWN,
            classifier.classify("Apa penyebab mesin motor sulit hidup?")
        )
    }
}
