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
}
