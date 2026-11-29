package com.harmanibike.voiceo3

import org.junit.Assert.assertTrue
import org.junit.Test

class ResearchEvidenceAnalyzerTest {
    @Test
    fun recognizesOfficialAndGovernmentDomainsWithoutCallingThemInfallible() {
        assertTrue(ResearchEvidenceAnalyzer.sourceLabel("https://www.kemkes.go.id/artikel").contains("pemerintah"))
        assertTrue(ResearchEvidenceAnalyzer.sourceLabel("https://www.who.int/news").contains("kesehatan resmi"))
        assertTrue(ResearchEvidenceAnalyzer.sourceLabel("https://example.com/page").contains("perlu verifikasi"))
    }

    @Test
    fun prioritizesRecognizedAuthorityDomainsOverGeneralSites() {
        assertTrue(ResearchEvidenceAnalyzer.authorityScore("https://www.kemkes.go.id") >
            ResearchEvidenceAnalyzer.authorityScore("https://example.com"))
        assertTrue(ResearchEvidenceAnalyzer.authorityScore("https://www.who.int") >= 3)
    }

    @Test
    fun findsSimilarStatementsAcrossDifferentSources() {
        val one = "Influenza adalah infeksi saluran pernapasan yang disebabkan oleh virus influenza. Gejala dapat berupa demam dan batuk."
        val two = "Influenza merupakan infeksi saluran pernapasan yang disebabkan oleh virus influenza. Penularan terjadi melalui percikan."
        val result = ResearchEvidenceAnalyzer.compareStatements(listOf(one, two))
        assertTrue(result.isNotEmpty())
        assertTrue(result.first().contains("Sumber 1 dan 2"))
    }

    @Test
    fun doesNotClaimAgreementWhenSourcesHaveNoSimilarStatements() {
        val result = ResearchEvidenceAnalyzer.compareStatements(
            listOf(
                "Rantai sepeda menghubungkan crank dengan sprocket belakang.",
                "Influenza disebabkan oleh virus dan dapat menimbulkan demam."
            )
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun emptySourcesProduceNoOverlap() {
        assertTrue(ResearchEvidenceAnalyzer.compareStatements(emptyList()).isEmpty())
    }

    @Test
    fun flagsPossibleNegationDifferenceInsteadOfCallingItAgreement() {
        val one = "Metode perawatan ini efektif untuk mengurangi korosi pada permukaan logam."
        val two = "Metode perawatan ini tidak efektif untuk mengurangi korosi pada permukaan logam."
        val result = ResearchEvidenceAnalyzer.compareStatements(listOf(one, two))
        assertTrue(result.isNotEmpty())
        assertTrue(result.first().contains("INDIKASI PERBEDAAN"))
        assertTrue(result.first().contains("perlu baca konteks"))
    }
    @Test
    fun extractsNumbersWithTheirSentenceContextAndSource() {
        val result = ResearchEvidenceAnalyzer.extractNumericStatements(
            listOf("Pada tahun 2025, jumlah kasus mencapai 1.250 kasus, naik 12 persen.")
        )
        assertTrue(result.size == 1)
        assertTrue(result.first().contains("Sumber 1"))
        assertTrue(result.first().contains("2025"))
        assertTrue(result.first().contains("12 persen"))
    }

    @Test
    fun ignoresBareNumbersWithoutRecognizedContext() {
        val result = ResearchEvidenceAnalyzer.extractNumericStatements(
            listOf("Kode produk 12345 tersedia di halaman ini.")
        )
        assertTrue(result.isEmpty())
    }

}
