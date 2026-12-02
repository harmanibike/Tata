package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeMatcherTest {
    private val entries = listOf(
        KnowledgeEntry(
            question = "Apa itu fotosintesis?",
            keywords = listOf("tumbuhan", "klorofil", "cahaya matahari"),
            answer = "Fotosintesis adalah proses tumbuhan membuat makanan dengan bantuan cahaya."
        ),
        KnowledgeEntry(
            question = "Bagaimana cara merawat rantai sepeda?",
            keywords = listOf("sepeda", "rantai", "pelumasan"),
            answer = "Bersihkan rantai, keringkan, lalu gunakan pelumas khusus rantai."
        )
    )

    @Test
    fun answersWhetherConversationsAutomaticallyBecomeKnowledgeOffline() {
        val answer = BuiltInKnowledge.answer("Apakah semua percakapan otomatis menjadi pengetahuan?")
        assertTrue(answer.orEmpty().contains("Tidak. Percakapan tidak otomatis"))
        assertTrue(answer.orEmpty().contains("Learning Lab"))
        assertTrue(answer.orEmpty().contains("tidak otomatis memberi izin"))
    }

    @Test
    fun exactQuestionGetsHighestRank() {
        val result = KnowledgeMatcher.rank("Apa itu fotosintesis?", entries)
        assertEquals(1, result.size)
        assertEquals("Apa itu fotosintesis?", result.first().entry.question)
        assertEquals(100.0, result.first().score, 0.0)
    }

    @Test
    fun tataAiIdentityQuestionFindsApprovedLearningLabCorrection() {
        val lesson = KnowledgeEntry(
            question = "Tata AI",
            keywords = listOf("artificial", "intelligence", "android", "offline", "online"),
            answer = "Tata AI adalah asisten kecerdasan buatan Android yang dikembangkan oleh Agung."
        )
        listOf("Tata AI", "Apa itu Tata AI?", "Jelaskan tentang Tata AI")
            .forEach { query ->
                val result = KnowledgeMatcher.rank(query, listOf(lesson))
                assertEquals("Query: $query", lesson.answer, result.firstOrNull()?.entry?.answer)
            }
    }

    @Test
    fun relevantKeywordsCanRetrieveApprovedKnowledge() {
        val result = KnowledgeMatcher.rank("cara pelumasan rantai sepeda", entries)
        assertTrue(result.isNotEmpty())
        assertEquals("Bagaimana cara merawat rantai sepeda?", result.first().entry.question)
    }

    @Test
    fun unrelatedOrVeryWeakQueriesDoNotReturnFacts() {
        assertTrue(KnowledgeMatcher.rank("resep rendang", entries).isEmpty())
        assertTrue(KnowledgeMatcher.rank("roda", entries).isEmpty())
    }

    @Test
    fun reviewedLearningAnswerCreatesUsefulLocalSearchTerms() {
        val keywords = LearningKeywordExtractor.extract(
            "Apa fungsi freehub sepeda?",
            "Freehub memakai mekanisme ratchet dan pawl untuk meneruskan kayuhan serta membuat roda meluncur."
        )
        assertTrue(keywords.contains("freehub"))
        assertTrue(keywords.contains("ratchet"))
        assertTrue(keywords.contains("pawl"))
        assertTrue(keywords.size <= 20)
        assertTrue(KnowledgeMatcher.rank(
            "Bagaimana mekanisme ratchet?",
            listOf(KnowledgeEntry("Apa fungsi freehub sepeda?", keywords, "Jawaban yang telah ditinjau."))
        ).isNotEmpty())
    }

    @Test
    fun shortParaphraseWithOneDistinctiveTechnicalTermFindsLesson() {
        val lesson = KnowledgeEntry(
            question = "Apa fungsi mekanisme ratchet pada freehub?",
            keywords = listOf("freehub", "ratchet", "pawl"),
            answer = "Ratchet dan pawl meneruskan tenaga kayuhan."
        )
        val result = KnowledgeMatcher.rank("mekanisme ratchet", listOf(lesson))
        assertEquals(1, result.size)
        assertEquals(lesson.answer, result.first().entry.answer)
    }

    @Test
    fun oneCommonOrBroadWordDoesNotRetrieveUnrelatedLesson() {
        val lesson = KnowledgeEntry(
            question = "Bagaimana cara merawat rantai sepeda?",
            keywords = listOf("sepeda", "rantai", "pelumasan"),
            answer = "Bersihkan dan lumasi rantai."
        )
        assertTrue(KnowledgeMatcher.rank("sepeda", listOf(lesson)).isEmpty())
        assertTrue(KnowledgeMatcher.rank("bagaimana sepeda", listOf(lesson)).isEmpty())
    }

    @Test
    fun keywordExtractorSkipsCommonWordsAndHonorsLimit() {
        val keywords = LearningKeywordExtractor.extract(
            "Apa itu sepeda?",
            "Sepeda adalah kendaraan untuk berolahraga dengan pedal dan rantai.",
            limit = 3
        )
        assertEquals(3, keywords.size)
        assertTrue("adalah" !in keywords)
        assertTrue("untuk" !in keywords)
    }

    @Test
    fun understandsCommonIndonesianParaphrasesForTheSameIntent() {
        val freehub = KnowledgeEntry(
            question = "Apa fungsi freehub sepeda?",
            keywords = listOf("freehub", "hub belakang", "ratchet", "pawl"),
            answer = "Freehub meneruskan tenaga kayuhan dan memungkinkan roda meluncur."
        )
        val variants = listOf(
            "Apa kegunaan freehub?",
            "Apa manfaat freehub?",
            "Bagaimana freehub bekerja?"
        )
        variants.forEach { query ->
            val result = KnowledgeMatcher.rank(query, listOf(freehub))
            assertEquals("Query: $query", freehub.answer, result.firstOrNull()?.entry?.answer)
        }
    }

    @Test
    fun understandsMotorStartingProblemParaphrasesAcrossDifferentWording() {
        val lesson = KnowledgeEntry(
            question = "Apa penyebab motor susah dihidupkan?",
            keywords = listOf("motor", "mesin", "starter", "pengapian"),
            answer = "Penyebabnya dapat berkaitan dengan sistem starter, pengapian, atau pasokan bahan bakar."
        )
        val result = KnowledgeMatcher.rank(
            "Apa penyebab mesin sulit menyala?",
            listOf(lesson)
        )
        assertEquals(lesson.answer, result.firstOrNull()?.entry?.answer)
    }

    @Test
    fun recognizesCauseAndEffectSynonymsWithoutChangingTheTopic() {
        val lesson = KnowledgeEntry(
            question = "Apa dampak kerusakan baterai?",
            keywords = listOf("baterai", "kelistrikan", "tegangan"),
            answer = "Kerusakan baterai dapat mengganggu pasokan listrik."
        )
        val result = KnowledgeMatcher.rank(
            "Apa akibat baterai rusak?",
            listOf(lesson)
        )
        assertEquals(lesson.answer, result.firstOrNull()?.entry?.answer)
    }

    @Test
    fun recognizesDefinitionSynonyms() {
        val lesson = KnowledgeEntry(
            question = "Apa pengertian fotosintesis?",
            keywords = listOf("tumbuhan", "klorofil", "cahaya matahari"),
            answer = "Fotosintesis adalah proses tumbuhan membuat makanan dengan bantuan cahaya."
        )
        val result = KnowledgeMatcher.rank(
            "Apa arti fotosintesis?",
            listOf(lesson)
        )
        assertEquals(lesson.answer, result.firstOrNull()?.entry?.answer)
    }

    @Test
    fun semanticNormalizationStillRejectsDifferentTopics() {
        val lesson = KnowledgeEntry(
            question = "Apa penyebab motor susah dihidupkan?",
            keywords = listOf("motor", "mesin", "starter", "pengapian"),
            answer = "Catatan tentang sistem starter motor."
        )
        assertTrue(
            KnowledgeMatcher.rank(
                "Apa akibat baterai rusak?",
                listOf(lesson)
            ).isEmpty()
        )
    }

    @Test
    fun paraphraseNormalizationDoesNotMakeAnUnrelatedTopicMatch() {
        val freehub = KnowledgeEntry(
            question = "Apa fungsi freehub sepeda?",
            keywords = listOf("freehub", "hub belakang", "ratchet", "pawl"),
            answer = "Freehub meneruskan tenaga kayuhan."
        )
        assertTrue(KnowledgeMatcher.rank("manfaat memasak nasi", listOf(freehub)).isEmpty())
    }

    @Test
    fun rejectsSameTopicWhenStoredAnswerIntentDoesNotMatchTheQuestion() {
        val functionNote = KnowledgeEntry(
            question = "Apa fungsi freehub sepeda?",
            keywords = listOf("freehub", "ratchet", "pawl"),
            answer = "Freehub meneruskan tenaga kayuhan."
        )
        assertTrue(KnowledgeMatcher.rank("Bagaimana cara memperbaiki freehub?", listOf(functionNote)).isEmpty())
    }

    @Test
    fun rejectsProcedureQueryWhenOnlySharedTopicWordsMatchAFunctionNote() {
        val functionNote = KnowledgeEntry(
            question = "Apa fungsi rantai sepeda?",
            keywords = listOf("rantai", "sepeda", "transmisi", "tenaga"),
            answer = "Rantai meneruskan tenaga kayuhan ke roda belakang."
        )
        assertTrue(KnowledgeMatcher.rank("Bagaimana cara merawat rantai sepeda?", listOf(functionNote)).isEmpty())
    }

    @Test
    fun prefersTheNoteWithTheSameQuestionIntentForOneTopic() {
        val procedure = KnowledgeEntry(
            question = "Bagaimana cara merawat freehub?",
            keywords = listOf("freehub", "pelumasan", "pembersihan"),
            answer = "Bersihkan dan lumasi freehub sesuai petunjuk pabrik."
        )
        val function = KnowledgeEntry(
            question = "Apa fungsi freehub?",
            keywords = listOf("freehub", "ratchet", "pawl"),
            answer = "Freehub meneruskan tenaga kayuhan dan memungkinkan roda meluncur."
        )
        val result = KnowledgeMatcher.rank("Apa kegunaan freehub?", listOf(procedure, function), 2)
        assertEquals(function.answer, result.first().entry.answer)
    }

    @Test
    fun recognizesMechanismIntentBeforeGenericProcedureCue() {
        val mechanismNote = KnowledgeEntry(
            question = "Bagaimana cara kerja freehub?",
            keywords = listOf("freehub", "ratchet", "pawl"),
            answer = "Ratchet dan pawl mengunci saat dikayuh dan melepas saat roda meluncur."
        )
        val result = KnowledgeMatcher.rank("Apa mekanisme freehub?", listOf(mechanismNote))
        assertEquals(mechanismNote.answer, result.firstOrNull()?.entry?.answer)
    }

    @Test
    fun mechanismQuestionDoesNotMatchProcedureOnlyNote() {
        val procedureNote = KnowledgeEntry(
            question = "Bagaimana cara merawat freehub?",
            keywords = listOf("freehub", "pelumasan", "pembersihan"),
            answer = "Bersihkan dan lumasi freehub sesuai petunjuk pabrik."
        )
        assertTrue(KnowledgeMatcher.rank("Bagaimana cara kerja freehub?", listOf(procedureNote)).isEmpty())
    }

    @Test
    fun recognizesDefinitionParaphrasesWithoutExactQuestionWords() {
        val note = KnowledgeEntry(
            question = "Apa itu fotosintesis?",
            keywords = listOf("tumbuhan", "klorofil", "cahaya matahari"),
            answer = "Fotosintesis adalah proses tumbuhan membuat makanan dengan bantuan cahaya."
        )
        val result = KnowledgeMatcher.rank("Jelaskan pengertian fotosintesis", listOf(note))
        assertEquals(note.answer, result.firstOrNull()?.entry?.answer)
    }

    @Test
    fun answerComposerDoesNotInventWhenThereIsNoMatch() {
        assertNull(KnowledgeAnswerComposer.compose("resep rendang", emptyList()))
    }

    @Test
    fun answerComposerUsesOnlySuppliedKnowledgeAnswers() {
        val answer = KnowledgeAnswerComposer.compose("fotosintesis", entries.take(1))
        assertEquals(entries.first().answer, answer)
    }

    @Test
    fun indonesiaKeywordDoesNotPullUnrelatedFactsIntoCapitalQuestion() {
        val notes = listOf(
            KnowledgeEntry("Apa ibu kota Indonesia?", listOf("ibukota", "ibu kota", "nusantara", "indonesia"), "Ibu kota Indonesia adalah Nusantara."),
            KnowledgeEntry("Apa mata uang Indonesia?", listOf("mata uang", "rupiah", "indonesia"), "Mata uang Indonesia adalah Rupiah."),
            KnowledgeEntry("Siapa presiden pertama Indonesia?", listOf("presiden", "soekarno", "indonesia"), "Presiden pertama Indonesia adalah Ir. Soekarno.")
        )
        val ranked = KnowledgeMatcher.rank("Ibukota Indonesia", notes, 3)
        val answer = KnowledgeAnswerComposer.compose("Ibukota Indonesia", ranked.map { it.entry })
        assertEquals(1, ranked.size)
        assertEquals("Apa ibu kota Indonesia?", ranked.first().entry.question)
        assertEquals("Ibu kota Indonesia adalah Nusantara.", answer)
        assertTrue(answer.orEmpty().none { it == '\n' })
        assertTrue(!answer.orEmpty().contains("Rupiah"))
        assertTrue(!answer.orEmpty().contains("Soekarno"))
    }

    @Test
    fun restoreKeywordRebuildCreatesPhraseAndSpellingVariants() {
        val keywords = LearningKeywordExtractor.extract(
            "Apa ibu kota negara Indonesia?",
            "Ibu kota Indonesia adalah Nusantara, Kalimantan Timur."
        )
        assertTrue("ibu kota indonesia" in keywords)
        assertTrue("ibukota indonesia" in keywords)
        assertTrue("ibu kota negara" in keywords)
        assertTrue("indonesia" !in keywords)
    }

    @Test
    fun distinctiveCountryKeywordPreventsCrossCountryPresidentAnswer() {
        val indonesia = KnowledgeEntry(
            "Siapa presiden pertama Indonesia?",
            listOf("presiden", "pertama", "indonesia", "soekarno"),
            "Presiden pertama Indonesia adalah Ir. Soekarno."
        )
        val malaysia = KnowledgeEntry(
            "Siapa presiden pertama Malaysia?",
            listOf("presiden", "pertama", "malaysia"),
            "Malaysia tidak memiliki jabatan presiden; kepala pemerintahannya adalah perdana menteri."
        )
        val result = KnowledgeMatcher.rank("Siapa presiden pertama Malaysia?", listOf(indonesia, malaysia), 2)
        assertEquals(1, result.size)
        assertEquals(malaysia.answer, result.first().entry.answer)
        assertTrue(KnowledgeMatcher.rank("Siapa presiden pertama Malaysia?", listOf(indonesia)).isEmpty())
    }

    @Test
    fun distinctiveObjectKeywordSeparatesMathematicsFormulaTopics() {
        val circle = KnowledgeEntry(
            "Rumus luas lingkaran",
            listOf("rumus", "luas", "lingkaran"),
            "Luas lingkaran adalah L = pi r kuadrat."
        )
        val triangle = KnowledgeEntry(
            "Rumus luas segitiga",
            listOf("rumus", "luas", "segitiga"),
            "Luas segitiga adalah L = setengah alas kali tinggi."
        )
        val result = KnowledgeMatcher.rank("Rumus luas lingkaran", listOf(circle, triangle), 2)
        assertEquals(1, result.size)
        assertEquals(circle.answer, result.first().entry.answer)
    }

    @Test
    fun distinctiveYearKeywordSeparatesTimeSpecificFacts() {
        val fact2025 = KnowledgeEntry(
            "Harga emas tahun 2025",
            listOf("harga", "emas", "2025"),
            "Catatan harga emas tahun 2025."
        )
        val fact2026 = KnowledgeEntry(
            "Harga emas tahun 2026",
            listOf("harga", "emas", "2026"),
            "Catatan harga emas tahun 2026."
        )
        val result = KnowledgeMatcher.rank("Harga emas tahun 2026", listOf(fact2025, fact2026), 2)
        assertEquals(1, result.size)
        assertEquals(fact2026.answer, result.first().entry.answer)
    }

    @Test
    fun conversationalFillerDoesNotBreakContextualMatching() {
        val circle = KnowledgeEntry(
            "Rumus luas lingkaran",
            listOf("rumus", "luas", "lingkaran"),
            "Luas lingkaran adalah L = pi r kuadrat."
        )
        assertEquals(
            circle.answer,
            KnowledgeMatcher.rank("Tolong rumus luas lingkaran dong", listOf(circle)).firstOrNull()?.entry?.answer
        )
    }

    @Test
    fun recognizesCommonIndonesianAffixesWithoutLosingTheTopic() {
        val calculation = KnowledgeEntry(
            "Cara menghitung luas persegi",
            listOf("hitung", "luas", "persegi"),
            "Luas persegi adalah sisi dikali sisi."
        )
        val result = KnowledgeMatcher.rank(
            "Bagaimana perhitungan luas persegi?",
            listOf(calculation)
        )
        assertEquals(calculation.answer, result.firstOrNull()?.entry?.answer)

        val activity = KnowledgeEntry(
            "Bagaimana cara berlari yang benar?",
            listOf("lari", "olahraga", "teknik"),
            "Mulailah berlari dengan pemanasan dan peningkatan intensitas bertahap."
        )
        assertEquals(
            activity.answer,
            KnowledgeMatcher.rank("Cara lari yang benar", listOf(activity)).firstOrNull()?.entry?.answer
        )
    }

    @Test
    fun learningExtractorStoresNormalizedMorphologyHints() {
        val keywords = LearningKeywordExtractor.extract(
            "Bagaimana cara menghitung luas persegi?",
            "Perhitungan dilakukan dengan mengalikan sisi."
        )
        assertTrue("hitung" in keywords)
    }

    @Test
    fun learningKeywordExtractorPreservesYearsAndNumericIdentifiers() {
        val keywords = LearningKeywordExtractor.extract(
            "Berapa harga emas tahun 2026?",
            "Catatan harga emas untuk tahun 2026."
        )
        assertTrue("2026" in keywords)
        assertTrue(keywords.any { it.contains("2026") })
    }

    @Test
    fun recognizesCommonPhoneAndMotorcycleSpellingVariants() {
        val phone = KnowledgeEntry(
            "Bagaimana merawat telepon genggam?",
            listOf("telepon_genggam", "layar", "baterai"),
            "Rawat telepon genggam dengan menjaga layar dan baterainya."
        )
        assertEquals(
            phone.answer,
            KnowledgeMatcher.rank("Bagaimana merawat smartphone?", listOf(phone)).firstOrNull()?.entry?.answer
        )

        val motorcycle = KnowledgeEntry(
            "Apa penyebab sepeda motor sulit menyala?",
            listOf("motor", "starter", "pengapian"),
            "Periksa sistem starter dan pengapian."
        )
        assertEquals(
            motorcycle.answer,
            KnowledgeMatcher.rank("Apa penyebab motor susah hidup?", listOf(motorcycle)).firstOrNull()?.entry?.answer
        )
    }

    @Test
    fun broadStandaloneCountryKeywordDoesNotRetrieveEveryCountryFact() {
        val notes = listOf(
            KnowledgeEntry("Apa ibu kota Indonesia?", listOf("ibukota", "ibu kota", "indonesia"), "Ibu kota Indonesia adalah Nusantara."),
            KnowledgeEntry("Apa mata uang Indonesia?", listOf("mata uang", "rupiah", "indonesia"), "Mata uang Indonesia adalah Rupiah."),
            KnowledgeEntry("Siapa presiden pertama Indonesia?", listOf("presiden", "soekarno", "indonesia"), "Presiden pertama Indonesia adalah Ir. Soekarno.")
        )
        assertTrue(KnowledgeMatcher.rank("Indonesia", notes, 3).isEmpty())
    }


    @Test
    fun equatorSpellingVariantsFindTheSameApprovedDefinition() {
        val lesson = KnowledgeEntry(
            question = "Apa itu garis khatulistiwa?",
            keywords = emptyList(),
            answer = "Garis khatulistiwa adalah garis khayal yang mengelilingi Bumi dan membagi Bumi menjadi belahan utara dan selatan."
        )
        listOf(
            "Apa itu katulistiwa?",
            "Apa itu khatulistiwa?",
            "Apa itu garis ekuator?",
            "Garis khatulistiwa adalah"
        ).forEach { query ->
            val result = KnowledgeMatcher.rank(query, listOf(lesson))
            assertEquals("Query: $query", lesson.answer, result.firstOrNull()?.entry?.answer)
        }
    }

    @Test
    fun answerTermsCanRetrieveKnowledgeWhenQuestionUsesDifferentWording() {
        val lesson = KnowledgeEntry(
            question = "Apa itu garis khatulistiwa?",
            keywords = emptyList(),
            answer = "Garis khatulistiwa adalah garis khayal yang mengelilingi Bumi."
        )
        val result = KnowledgeMatcher.rank("Garis khayal", listOf(lesson))
        assertEquals(lesson.answer, result.firstOrNull()?.entry?.answer)
    }

    @Test
    fun equatorAliasDoesNotCauseUnrelatedTopicToMatch() {
        val lesson = KnowledgeEntry(
            question = "Apa itu garis khatulistiwa?",
            keywords = emptyList(),
            answer = "Garis khatulistiwa adalah garis khayal yang mengelilingi Bumi."
        )
        assertTrue(KnowledgeMatcher.rank("cara memperbaiki sepeda", listOf(lesson)).isEmpty())
    }

    @Test
    fun answerComposerSkipsBlankRecordsAndReturnsSingleAnswerWithoutPreamble() {
        val answer = KnowledgeAnswerComposer.compose("tes", listOf(
            KnowledgeEntry("", emptyList(), "   "),
            KnowledgeEntry("Pertanyaan", emptyList(), "Jawaban tunggal.")
        ))
        assertEquals("Jawaban tunggal.", answer)
    }

    @Test
    fun dateAnswerDoesNotMatchQuestionAskingForDayOfWeek() {
        val dateNote = KnowledgeEntry(
            question = "Kapan Indonesia merdeka?",
            keywords = listOf("indonesia", "merdeka", "17 agustus 1945"),
            answer = "Indonesia merdeka pada tanggal 17 Agustus 1945."
        )
        assertTrue(KnowledgeMatcher.rank("17 Agustus 1945 hari apa", listOf(dateNote)).isEmpty())
    }

    @Test
    fun inventorAnswerDoesNotMatchDefinitionQuestionAboutTheInventor() {
        val inventorNote = KnowledgeEntry(
            question = "Siapa penemu bola lampu?",
            keywords = listOf("thomas", "alva", "edison", "lampu"),
            answer = "Penemunya adalah Thomas Alva Edison."
        )
        assertTrue(KnowledgeMatcher.rank("Thomas Alva Edison adalah", listOf(inventorNote)).isEmpty())
    }

    @Test
    fun matchingPersonIdentityQuestionStillFindsInventorNote() {
        val inventorNote = KnowledgeEntry(
            question = "Siapa penemu bola lampu?",
            keywords = listOf("thomas", "alva", "edison", "lampu"),
            answer = "Penemunya adalah Thomas Alva Edison."
        )
        assertEquals(
            inventorNote.answer,
            KnowledgeMatcher.rank("Siapa penemu bola lampu?", listOf(inventorNote)).firstOrNull()?.entry?.answer
        )
    }

}

class HealthKnowledgeTest {
    @Test
    fun answersGeneralInfluenzaQuestionWithSafetyNote() {
        val answer = HealthKnowledge.answer("Apa itu influenza?")
        assertTrue(answer.orEmpty().contains("virus influenza"))
        assertTrue(answer.orEmpty().contains("bukan diagnosis"))
    }

    @Test
    fun doesNotRecommendAntibioticsForFlu() {
        val answer = HealthKnowledge.answer("Apakah antibiotik bisa menyembuhkan influenza?")
        assertTrue(answer.orEmpty().contains("tidak membunuh virus influenza"))
    }

    @Test
    fun urgentSymptomsReturnEmergencyGuidance() {
        val answer = HealthKnowledge.answer("Saya mengalami sesak napas")
        assertTrue(answer.orEmpty().contains("Segera hubungi layanan darurat"))
    }

    @Test
    fun unrelatedHealthQueryDoesNotGuess() {
        assertNull(HealthKnowledge.answer("Bagaimana memperbaiki freehub sepeda?"))
    }
}
