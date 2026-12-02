package com.harmanibike.voiceo3

import java.math.BigDecimal
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryProblemSolverTest {
    private val solver = StoryProblemSolver()

    @Test fun solvesAdditionStoryAndShowsVerification() {
        val answer = solver.solve("Ani punya 3 apel lalu membeli 2 apel. Berapa jumlah apel sekarang?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("3 + 2 = 5"))
        assertTrue(answer.contains("Pemeriksaan ulang: 5 − 2 = 3"))
        assertTrue(answer.contains("Jawaban: 5"))
    }

    @Test fun solvesSubtractionStoryAndShowsVerification() {
        val answer = solver.solve("Budi memiliki 10 kelereng, diberikan 3 kepada teman. Berapa sisa kelereng?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("10 − 3 = 7"))
        assertTrue(answer.contains("7 + 3 = 10"))
    }

    @Test fun solvesMultiplicationStoryAndShowsVerification() {
        val answer = solver.solve("Ada 3 kotak masing-masing berisi 5 pensil. Berapa jumlah pensil?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("3 × 5 = 15"))
        assertTrue(answer.contains("15 ÷ 5 = 3"))
    }

    @Test fun solvesTwoNumberContainerMultiplicationStory() {
        val answer = solver.solve("Ada 3 rak, setiap rak berisi 4 buku. Berapa jumlah buku?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("3 × 4 = 12"))
        assertTrue(answer.contains("Pemeriksaan ulang: 12 ÷ 4 = 3"))
    }

    @Test fun solvesMultiplicationByZeroStory() {
        val answer = solver.solve("Ada 3 kotak masing-masing berisi 0 pensil. Berapa jumlah pensil?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("3 × 0 = 0"))
        assertTrue(answer.contains("Pemeriksaan ulang: 3 × 0 = 0"))
    }

    @Test fun solvesDivisionStoryAndShowsVerification() {
        val answer = solver.solve("12 kue dibagikan kepada 3 anak sama rata. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("12 ÷ 3 = 4"))
        assertTrue(answer.contains("4 × 3 = 12"))
    }

    @Test fun nonTerminatingDivisionIsMarkedAsApproximate() {
        val answer = solver.solve("10 kue dibagikan kepada 3 anak sama rata. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("10 ÷ 3 ≈ 3,3333333333"))
        assertTrue(answer.contains("3,3333333333 × 3 ≈ 10"))
        assertTrue(answer.contains("dibulatkan sampai 10 angka desimal"))
    }

    @Test fun terminatingDivisionUsesExactEquality() {
        val answer = solver.solve("12 kue dibagikan kepada 3 anak sama rata. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("12 ÷ 3 = 4"))
        assertTrue(answer.contains("4 × 3 = 12"))
        assertTrue(!answer.contains("≈"))
        assertTrue(!answer.contains("dibulatkan"))
    }

    @Test fun preservesLargeIntegerPrecisionWithoutDoubleConversion() {
        val answer = solver.solve("Ani punya 12345678901234567890 apel lalu membeli 1 apel. Berapa jumlah apel?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("12345678901234567890 + 1 = 12345678901234567891"))
        assertTrue(answer.contains("Jawaban: 12345678901234567891"))
    }

    @Test fun preservesMoreThanTenDecimalPlacesForExactArithmetic() {
        val answer = solver.solve("Ani punya 0,123456789012345678 apel lalu membeli 0,000000000000000001 apel. Berapa jumlah apel?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("0,123456789012345678 + 0,000000000000000001 = 0,123456789012345679"))
        assertTrue(answer.contains("Jawaban: 0,123456789012345679"))
    }

    @Test fun rejectsAmbiguousStoriesAndUnsupportedNumberCounts() {
        assertNull(solver.solve("Ada beberapa apel dan jeruk. Berapa jumlah semuanya?"))
        assertNull(solver.solve("Ani punya 3 apel, membeli 2, lalu diberi 4. Berapa totalnya?"))
        assertNull(solver.solve("Ani memiliki 5 buku. Berapa jumlahnya?"))
    }

    @Test fun rejectsDivisionByZeroAndNonStoryArithmetic() {
        assertNull(solver.solve("0 kue dibagikan kepada 0 anak. Berapa tiap anak?"))
        assertNull(solver.solve("125 + 25"))
    }

    @Test fun structuredSolutionKeepsExactBigDecimalValues() {
        val solution = solver.solveStructured("Ada 4 kantong masing-masing berisi 6 kelereng. Berapa total?")
        assertNotNull(solution)
        assertTrue(solution!!.result.compareTo(BigDecimal("24")) == 0)
        assertTrue(solution.first.compareTo(BigDecimal("4")) == 0)
        assertTrue(solution.second.compareTo(BigDecimal("6")) == 0)
        assertTrue(solution.verification.contains("24"))
    }
}
