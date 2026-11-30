package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TataReasoningCoordinatorTest {
    private val coordinator = TataReasoningCoordinator()

    @Test
    fun asksForClarificationInsteadOfGuessingAtUnclearShortInput() {
        val result = coordinator.solveDeterministic("itu")
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.LOGIC, result!!.kind)
        assertTrue(result.answer.contains("belum memahami"))
    }

    @Test
    fun intentUnderstandingDoesNotBlockPlainArithmetic() {
        val result = coordinator.solveDeterministic("4x5")
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.CALCULATION, result!!.kind)
        assertTrue(result.answer.contains("20"))
    }

    @Test
    fun routesHypotheticalLogicBeforeOtherEngines() {
        val result = coordinator.solveDeterministic("Jika saya mati, saya berbicara")
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.LOGIC, result!!.kind)
        assertTrue(result.answer.contains("bertentangan"))
    }

    @Test
    fun routesDirectArithmeticWithoutCommandWord() {
        val result = coordinator.solveDeterministic("125 + 25=")
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.CALCULATION, result!!.kind)
        assertTrue(result.answer.contains("1. DIKETAHUI"))
        assertTrue(result.answer.contains("2. DITANYA"))
        assertTrue(result.answer.contains("3. LANGKAH-LANGKAH"))
        assertTrue(result.answer.contains("4. PENJELASAN"))
        assertTrue(result.answer.contains("5. JAWABAN AKHIR"))
        assertTrue(result.answer.contains("150."))
    }

    @Test
    fun routesFractionAndSquareRootQuestionsThroughBasicMathEngine() {
        val fraction = coordinator.solveDeterministic("Berapa setengah dari 80?")
        assertNotNull(fraction)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, fraction!!.kind)
        assertTrue(fraction.answer.contains("5. JAWABAN AKHIR"))
        assertTrue(fraction.answer.contains("40"))

        val root = coordinator.solveDeterministic("Akar kuadrat dari 81")
        assertNotNull(root)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, root!!.kind)
        assertTrue(root.answer.contains("√81 = 9"))
        assertTrue(root.answer.contains("5. JAWABAN AKHIR"))
    }

    @Test
    fun routesRatioAndProportionQuestionsThroughCoordinator() {
        val simplified = coordinator.solveDeterministic("Sederhanakan perbandingan 8:12")
        assertNotNull(simplified)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, simplified!!.kind)
        assertTrue(simplified.answer.contains("2:3"))

        val proportion = coordinator.solveDeterministic("Jika perbandingan 2:3 = 8:x, berapa x?")
        assertNotNull(proportion)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, proportion!!.kind)
        assertTrue(proportion.answer.contains("x = 12"))
    }

    @Test
    fun routesFractionArithmeticThroughCoordinator() {
        val result = coordinator.solveDeterministic("1/2 + 1/3")
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, result!!.kind)
        assertTrue(result.answer.contains("⅚ (5/6)"))
    }

    @Test
    fun routesFractionAndDecimalConversionsThroughCoordinator() {
        val decimalToFraction = coordinator.solveDeterministic("Ubah 0,75 menjadi pecahan")
        assertNotNull(decimalToFraction)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, decimalToFraction!!.kind)
        assertTrue(decimalToFraction.answer.contains("5. JAWABAN AKHIR\n3/4"))

        val fractionToDecimal = coordinator.solveDeterministic("Ubah 3/4 menjadi desimal")
        assertNotNull(fractionToDecimal)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, fractionToDecimal!!.kind)
        assertTrue(fractionToDecimal.answer.contains("5. JAWABAN AKHIR\n0,75"))
    }

    @Test
    fun routesGeometryQuestionsThroughCoordinator() {
        val square = coordinator.solveDeterministic("Luas persegi sisi 5 cm")
        assertNotNull(square)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, square!!.kind)
        assertTrue(square.answer.contains("5. JAWABAN AKHIR\\n25 cm²."))
        assertTrue(square.answer.contains("4. PENJELASAN"))

        val cuboid = coordinator.solveDeterministic("Volume balok panjang 4 cm lebar 3 cm tinggi 2 cm")
        assertNotNull(cuboid)
        assertTrue(cuboid!!.answer.contains("5. JAWABAN AKHIR\\n24 cm³."))
    }

    @Test
    fun routesSupportedStoryProblemThroughCoordinator() {
        val result = coordinator.solveDeterministic(
            "Ani punya 3 apel lalu membeli 2 apel. Berapa jumlah apel sekarang?"
        )
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.STORY_PROBLEM, result!!.kind)
        assertTrue(result.answer.contains("3 + 2 = 5"))
        assertTrue(result.answer.contains("1. DIKETAHUI"))
        assertTrue(result.answer.contains("2. DITANYA"))
        assertTrue(result.answer.contains("3. LANGKAH-LANGKAH"))
        assertTrue(result.answer.contains("4. PENJELASAN"))
        assertTrue(result.answer.contains("5. JAWABAN AKHIR"))
        assertTrue(result.answer.contains("Pemeriksaan ulang"))
        assertTrue(result.answer.contains("5. JAWABAN AKHIR\n5"))
    }

    @Test
    fun routesMultiStepStoryProblemThroughCoordinator() {
        val result = coordinator.solveDeterministic(
            "Ani punya 20 kelereng, membeli 5 lagi, lalu memberikan 3 kepada temannya. Berapa sisa kelereng?"
        )
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.STORY_PROBLEM, result!!.kind)
        assertTrue(result.answer.contains("Langkah 1: 20 + 5 = 25"))
        assertTrue(result.answer.contains("Langkah 2: 25 − 3 = 22"))
        assertTrue(result.answer.contains("5. JAWABAN AKHIR\n22"))
    }

    @Test
    fun doesNotGuessWhenStoryProblemIsAmbiguous() {
        assertNull(
            coordinator.solveDeterministic(
                "Ani punya beberapa apel lalu membeli beberapa lagi. Berapa jumlahnya?"
            )
        )
    }

    @Test
    fun leavesUnknownFactualQuestionsForKnowledgeOrModelLayers() {
        assertNull(coordinator.solveDeterministic("Siapa presiden Indonesia?"))
    }

    @Test
    fun compositionIsExplicitlyMarkedAsNonFactualFallback() {
        val result = coordinator.compose("Buatkan rencana untuk belajar Kotlin")
        assertNotNull(result)
        assertEquals(TataReasoningCoordinator.Kind.COMPOSITION, result!!.kind)
        assertTrue(result.answer.contains("belajar Kotlin"))
    }

    @Test
    fun doesNotComposeAnAnswerForAnUnknownFactualQuestion() {
        assertNull(coordinator.compose("Siapa presiden Indonesia?"))
    }
}
