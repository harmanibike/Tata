package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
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

    @Test fun rejectsAmbiguousStoriesAndUnsupportedNumberCounts() {
        assertNull(solver.solve("Ada beberapa apel dan jeruk. Berapa jumlah semuanya?"))
        assertNull(solver.solve("Ani punya 3 apel, membeli 2, lalu diberi 4. Berapa totalnya?"))
        assertNull(solver.solve("Ani memiliki 5 buku. Berapa jumlahnya?"))
    }

    @Test fun rejectsDivisionByZeroAndNonStoryArithmetic() {
        assertNull(solver.solve("0 kue dibagikan kepada 0 anak. Berapa tiap anak?"))
        assertNull(solver.solve("125 + 25"))
    }

    @Test fun structuredSolutionContainsFiniteVerifiedResult() {
        val solution = solver.solveStructured("Ada 4 kantong masing-masing berisi 6 kelereng. Berapa total?")
        assertNotNull(solution)
        assertEquals(24.0, solution!!.result, 0.0)
        assertTrue(solution.verification.contains("24"))
    }
}
