package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TataMathIntelligenceTest {
    private val math = TataMathIntelligence()

    @Test fun choosesRectangleFromLengthAndWidthInsteadOfSquareFormula() {
        val answer = math.solve("Luas persegi dari panjang 10 dan lebar 5 adalah")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 50 satuan²"))
        assertTrue(answer.contains("persegi panjang"))
    }

    @Test fun calculatesCircleAreaFromDiameterRatherThanReturningFormulaOnly() {
        val answer = math.solve("Jika sebuah lingkaran berdiameter 28 cm maka luasnya")
        assertNotNull(answer)
        assertTrue(answer!!.contains("jari-jari = 14 cm"))
        assertTrue(answer.contains("Jawaban: 615,7521601 cm²"))
    }

    @Test fun routesFractionAndPercentageToDedicatedEngines() {
        assertTrue(math.solve("hitung 1/2 + 1/4")!!.contains("Hasil paling sederhana"))
        assertTrue(math.solve("25% dari 200")!!.contains("Jawaban: 50"))
    }

    @Test fun routesRatioAndNumberTheoryQuestions() {
        assertTrue(math.solve("Sederhanakan perbandingan 12:18")!!.contains("2:3"))
        assertTrue(math.solve("FPB dari 24 dan 36")!!.contains("12"))
    }

    @Test fun routesSquareRootAndLinearEquation() {
        assertTrue(math.solve("akar kuadrat dari 144")!!.contains("Jawaban: 12"))
        assertTrue(math.solve("Selesaikan 2x + 3 = 7")!!.contains("x = 2"))
    }

    @Test fun solvesQuadraticEquationAndShowsVerification() {
        val answer = math.solve("x² - 5x + 6 = 0")
        assertNotNull(answer)
        assertTrue(answer!!.contains("x₁ = 3"))
        assertTrue(answer.contains("x₂ = 2"))
        assertTrue(answer.contains("Pemeriksaan substitusi"))
    }

    @Test fun identifiesQuadraticEquationWithoutRealRoots() {
        val answer = math.solve("x^2 + x + 1 = 0")
        assertNotNull(answer)
        assertTrue(answer!!.contains("tidak memiliki akar real"))
    }

    @Test fun evaluatesBasicTrigonometricRatiosInDegrees() {
        assertTrue(math.solve("nilai sin 30 derajat")!!.contains("Jawaban: sin(30°) = 0,5"))
        assertTrue(math.solve("hitung cos 60°")!!.contains("Jawaban: cos(60°) = 0,5"))
        assertTrue(math.solve("tan 45")!!.contains("Jawaban: tan(45°) = 1"))
    }

    @Test fun reportsUndefinedTangentAtNinetyDegrees() {
        assertTrue(math.solve("tan 90 derajat")!!.contains("tidak terdefinisi"))
    }

    @Test fun solvesTwoVariableLinearSystemAndVerifiesBothEquations() {
        val answer = math.solve("Selesaikan 2x + 3y = 12 dan x - y = 1")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: x = 3 dan y = 2"))
        assertTrue(answer.contains("Pemeriksaan:"))
    }

    @Test fun identifiesDependentAndInconsistentLinearSystems() {
        assertTrue(math.solve("2x + 4y = 6 dan x + 2y = 3")!!.contains("tak terhingga"))
        assertTrue(math.solve("2x + 4y = 6 dan x + 2y = 4")!!.contains("tidak memiliki solusi"))
    }

    @Test fun formatsSpldvExplanationWithRealLineBreaks() {
        val answer = math.solve("Selesaikan 2x + 3y = 12 dan x - y = 1")!!
        assertTrue(answer.contains("\n"))
        assertTrue(!answer.contains("\\n"))
    }

    @Test fun solvesSpldvWithNegativeAndDecimalCoefficients() {
        val negative = math.solve("Selesaikan -x + 2y = 3 dan 3x + y = 5")!!
        assertTrue(negative.contains("Jawaban: x = 1 dan y = 2"))
        val decimal = math.solve("Selesaikan 0,5x + y = 2 dan x - y = 1")!!
        assertTrue(decimal.contains("Jawaban: x = 2 dan y = 1"))
    }

    @Test fun solvesLinearInequalitiesAndFlipsSignForNegativeCoefficient() {
        val negative = math.solve("Selesaikan -2x + 4 < 0")!!
        assertTrue(negative.contains("x > 2"))
        assertTrue(negative.contains("arah tanda dibalik"))

        val positive = math.solve("Tentukan 3x - 6 >= 0")!!
        assertTrue(positive.contains("x ≥ 2"))
    }

    @Test fun solvesStrictAndInclusiveInequalitiesWithDecimalCoefficients() {
        val strict = math.solve("2x + 1 < 5")!!
        assertTrue(strict.contains("x < 2"))
        val inclusive = math.solve("0,5x + 1 ≤ 2")!!
        assertTrue(inclusive.contains("x ≤ 2"))
    }

    @Test fun identifiesAlwaysTrueAndImpossibleInequalities() {
        assertTrue(math.solve("2x + 3 > 2x + 1")!!.contains("semua bilangan real"))
        assertTrue(math.solve("2x + 1 > 2x + 3")!!.contains("tidak ada penyelesaian"))
    }

    @Test fun solvesThreeVariableLinearSystemAndVerifiesAllEquations() {
        val answer = math.solve("Selesaikan x + y + z = 6 dan 2x - y + z = 3 dan x + 2y - z = 2")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: x = 1, y = 2, z = 3"))
        assertTrue(answer.contains("eliminasi Gauss"))
        assertTrue(answer.contains("Pemeriksaan:"))
    }

    @Test fun solvesSpltvWhenFirstEquationHasNoXAndAcceptsDecimalComma() {
        val answer = math.solve("Tentukan y + z = 5 dan x + y = 4 dan x + z = 3")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: x = 1, y = 3, z = 2"))

        val decimal = math.solve("Selesaikan 0,5x + y + z = 4,5 dan x + y - z = 2 dan x - y + z = 2")
        assertNotNull(decimal)
        assertTrue(decimal!!.contains("Jawaban: x = 4, y = 1, z = 1"))
    }

    @Test fun identifiesInconsistentAndUnderdeterminedThreeVariableSystems() {
        val inconsistent = math.solve("x + y + z = 3 dan 2x + 2y + 2z = 7 dan x - y + z = 1")
        assertNotNull(inconsistent)
        assertTrue(inconsistent!!.contains("tidak memiliki solusi"))

        val dependent = math.solve("x + y + z = 3 dan 2x + 2y + 2z = 6 dan x - y + z = 1")
        assertNotNull(dependent)
        assertTrue(dependent!!.contains("tak terhingga banyak solusi"))
    }

    @Test fun keepsFormulaLookupAsFallbackWhenNoDimensionsAreProvided() {
        assertTrue(math.solve("rumus lingkaran")!!.contains("Luas"))
    }
}
