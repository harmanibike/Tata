package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiStepStoryProblemSolverTest {
    private val solver = MultiStepStoryProblemSolver()

    @Test fun solvesSequentialAdditionAndSubtraction() {
        val answer = solver.solve("Ani punya 20 kelereng, membeli 5 lagi, lalu memberikan 3 kepada temannya. Berapa sisa kelereng?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Langkah 1: 20 + 5 = 25"))
        assertTrue(answer.contains("Langkah 2: 25 − 3 = 22"))
        assertTrue(answer.contains("Jawaban akhir: 22"))
    }

    @Test fun solvesMultiplicationThenSubtraction() {
        val answer = solver.solve("Ada 4 kotak masing-masing berisi 6 pensil, lalu 5 pensil dipakai. Berapa pensil tersisa?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("4 × 6 = 24"))
        assertTrue(answer.contains("24 − 5 = 19"))
    }

    @Test fun solvesDivisionThenAddition() {
        val answer = solver.solve("24 kue dibagikan kepada 6 anak, lalu setiap anak mendapat tambahan 2 kue. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("24 ÷ 6 = 4"))
        assertTrue(answer.contains("4 + 2 = 6"))
    }

    @Test fun solvesThreeSequentialOperations() {
        val answer = solver.solve("Budi punya 10 buku, membeli 4 buku, memberikan 3 buku, lalu membeli 2 buku. Berapa jumlah buku sekarang?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Langkah 3: 11 + 2 = 13"))
        assertTrue(answer.contains("Jawaban akhir: 13"))
    }

    @Test fun solvesSequentialOperationsWithDecimalComma() {
        val answer = solver.solve("Dina memiliki 1,5 liter air, membeli 0,5 liter lagi, lalu menggunakan 0,25 liter. Berapa sisa air?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Langkah 1: 1,5 + 0,5 = 2"))
        assertTrue(answer.contains("Langkah 2: 2 − 0,25 = 1,75"))
        assertTrue(answer.contains("Jawaban akhir: 1,75"))
    }

    @Test fun marksRoundedDivisionResultsAsApproximate() {
        val answer = solver.solve("10 kue dibagikan kepada 3 anak, lalu setiap anak mendapat tambahan 1 kue. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("dibulatkan sampai 8 angka desimal"))
        assertTrue(answer.contains("Ada pembagian yang hasilnya berupa pendekatan"))
        assertTrue(answer.contains("3,33333333 × 3 ≈ 10"))
    }

    @Test fun exactDivisionUsesEqualityInVerification() {
        val answer = solver.solve("12 kue dibagikan kepada 3 anak, lalu setiap anak mendapat tambahan 1 kue. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("4 × 3 = 12"))
        assertTrue(!answer.contains("4 × 3 ≈ 12"))
    }

    @Test fun exactDivisionDoesNotClaimRounding() {
        val answer = solver.solve("12 kue dibagikan kepada 3 anak, lalu setiap anak mendapat tambahan 1 kue. Berapa kue tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Langkah 1: 12 ÷ 3 = 4"))
        assertTrue(answer.contains("Langkah 2: 4 + 1 = 5"))
        assertTrue(!answer.contains("dibulatkan sampai"))
        assertTrue(!answer.contains("hasilnya berupa pendekatan"))
    }

    @Test fun recognizesEveryContainerMultiplicationPhrase() {
        val answer = solver.solve("Ada 3 rak, setiap rak berisi 4 buku, lalu membeli 2 buku lagi. Berapa jumlah buku?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("3 × 4 = 12"))
        assertTrue(answer.contains("12 + 2 = 14"))
    }

    @Test fun recognizesEqualSharingPhrase() {
        val answer = solver.solve("12 jeruk dibagi sama rata kepada 4 anak, lalu setiap anak mendapat 1 jeruk lagi. Berapa jumlah jeruk tiap anak?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("12 ÷ 4 = 3"))
        assertTrue(answer.contains("3 + 1 = 4"))
    }

    @Test fun rejectsAmbiguousOperationAndTooManyNumbers() {
        assertNull(solver.solve("Ada 10 buku, 4 pensil, dan 3 penghapus. Berapa jumlah barang?"))
        assertNull(solver.solve("Ada 1, 2, 3, 4, 5, 6 barang. Berapa jumlahnya?"))
    }

    @Test fun rejectsDivisionByZero() {
        assertNull(solver.solve("12 kue dibagikan kepada 0 anak, lalu mendapat 2 kue. Berapa tiap anak?"))
    }
    @Test fun solvesMultiStepStoryWhenMultiplicationOperandIsZero() {
        val answer = solver.solve("Ada 3 kotak masing-masing berisi 0 pensil, lalu mendapat 2 pensil lagi. Berapa jumlah pensil?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Langkah 1: 3 × 0 = 0"))
        assertTrue(answer.contains("Pemeriksaan: 3 × 0 = 0"))
        assertTrue(answer.contains("Langkah 2: 0 + 2 = 2"))
        assertTrue(answer.contains("Jawaban akhir: 2"))
    }

}
