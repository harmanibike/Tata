package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalReasoningEngineTest {
    private val engine = LocalReasoningEngine()

    @Test
    fun calculatesDirectExpressionsWithoutACommandWordOrTrailingEquals() {
        assertEquals("Hasil perhitungannya adalah 150.", engine.calculate("125 + 25"))
        assertEquals("Hasil perhitungannya adalah 150.", engine.calculate("125+25="))
        assertEquals("Hasil perhitungannya adalah 4.", engine.calculate("2+2="))
        assertEquals("Hasil perhitungannya adalah 3.", engine.calculate("12/4"))
        assertEquals("Hasil perhitungannya adalah 180.", engine.calculate("12×15="))
        assertEquals("Hasil perhitungannya adalah 20.", engine.calculate("4x5"))
        assertEquals("Hasil perhitungannya adalah 20.", engine.calculate("4x5="))
        assertEquals("Hasil perhitungannya adalah 20.", engine.calculate("4 X 5="))
        assertEquals("Hasil perhitungannya adalah 20.", engine.calculate("4 X 5"))
        assertEquals("Hasil perhitungannya adalah 20.", engine.calculate("4 х 5"))
        assertEquals("Hasil perhitungannya adalah 5.", engine.calculate("(8+2)/2="))
    }

    @Test
    fun rejectsEqualsSignInsideAnExpression() {
        assertEquals(null, engine.calculate("125=25+100"))
    }

    @Test
    fun calculatesIndonesianAdditionAndMultiplicationPrecedence() {
        assertEquals("Hasil perhitungannya adalah 200.", engine.calculate("berapa 125 tambah 75"))
        assertEquals("Hasil perhitungannya adalah 40.", engine.calculate("hitung 20 tambah 5 kali 4"))
    }

    @Test
    fun calculatesParenthesesAndDivision() {
        assertEquals("Hasil perhitungannya adalah 50.", engine.calculate("hitung (20 dikali 5) dibagi 2"))
    }

    @Test
    fun calculatesPowerWithMathematicalUnaryPrecedence() {
        assertEquals("Hasil perhitungannya adalah 8.", engine.calculate("berapa 2 pangkat 3"))
        assertEquals("Hasil perhitungannya adalah -4.", engine.calculate("hitung -2 pangkat 2"))
        assertEquals("Hasil perhitungannya adalah 0,25.", engine.calculate("hitung 2 pangkat -2"))
    }

    @Test
    fun calculatesPercentageOfValue() {
        assertEquals("Hasil perhitungannya adalah 20.", engine.calculate("berapa 10 persen dari 200"))
        assertEquals("Hasil perhitungannya adalah 12,5.", engine.calculate("hitung 25% dari 50"))
    }

    @Test
    fun convertsLengthMassVolumeAndTimeUnits() {
        assertEquals("2 km = 2.000 m.", engine.calculate("berapa 2 km ke meter"))
        assertEquals("500 g = 0,5 kg.", engine.calculate("ubah 500 gram ke kilogram"))
        assertEquals("2 l = 2.000 ml.", engine.calculate("konversi 2 liter ke ml"))
        assertEquals("120 menit = 2 jam.", engine.calculate("hitung 120 menit ke jam"))
        assertEquals("1,5 m = 150 cm.", engine.calculate("ubah 1,5 meter ke sentimeter"))
    }

    @Test
    fun rejectsIncompatibleUnitDimensions() {
        val result = engine.calculate("ubah 2 km ke kilogram")
        assertNotNull(result)
        assertTrue(result!!.contains("tidak sejenis"))
    }

    @Test
    fun calculatesDiscountAndFinalPrice() {
        assertEquals(
            "Diskon 10% dari Rp150.000 = Rp15.000. Harga setelah diskon: Rp135.000.",
            engine.calculate("hitung diskon 10 persen dari 150000")
        )
        assertEquals(
            "Persentase diskon harus 0–100% dan harga tidak boleh negatif.",
            engine.calculate("diskon 120 persen dari 100000")
        )
    }

    @Test
    fun calculatesPriceIncreaseAndDecrease() {
        assertEquals(
            "Perubahan 10% dari Rp100.000 adalah Rp10.000. Harga baru: Rp110.000.",
            engine.calculate("100000 naik 10 persen")
        )
        assertEquals(
            "Perubahan 20% dari Rp100.000 adalah Rp20.000. Harga baru: Rp80.000.",
            engine.calculate("harga 100000 turun 20 persen")
        )
        assertEquals(
            "Perubahan 5% dari Rp100.000 adalah Rp5.000. Harga baru: Rp105.000.",
            engine.calculate("naik 5 persen dari 100000")
        )
    }

    @Test
    fun calculatesProfitLossAndBreakEven() {
        assertEquals(
            "Keuntungan Rp25.000 (25% dari modal).",
            engine.calculate("hitung keuntungan modal 100000 jual 125000")
        )
        assertEquals(
            "Kerugian Rp10.000 (10% dari modal).",
            engine.calculate("modal 100000 jual 90000")
        )
        assertEquals(
            "Tidak untung dan tidak rugi. Harga jual sama dengan modal.",
            engine.calculate("modal 100000 jual 100000")
        )
    }

    @Test
    fun reportsDivisionByZero() {
        val result = engine.calculate("hitung 10 dibagi 0")
        assertNotNull(result)
        assertTrue(result!!.contains("pembagian dengan nol"))
    }

    @Test
    fun validatesGgufFileSignature() {
        assertTrue(LocalModelStore.isGgufHeader(byteArrayOf(71, 71, 85, 70)))
        assertEquals(false, LocalModelStore.isGgufHeader(byteArrayOf(71, 71, 85, 88)))
        assertEquals(false, LocalModelStore.isGgufHeader(byteArrayOf(71, 71, 85)))
    }

    @Test
    fun parsesSupportedGgufHeaderAndRejectsInvalidStructure() {
        val valid = java.nio.ByteBuffer.allocate(GgufHeaderReader.HEADER_SIZE)
            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
            .put(byteArrayOf(71, 71, 85, 70))
            .putInt(3)
            .putLong(32)
            .putLong(12)
            .array()
        val parsed = GgufHeaderReader.parse(valid)
        assertNotNull(parsed)
        assertEquals(3L, parsed!!.version)
        assertEquals(32L, parsed.tensorCount)
        assertEquals(12L, parsed.metadataCount)

        val invalidVersion = valid.copyOf().also {
            java.nio.ByteBuffer.wrap(it).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(4, 9)
        }
        assertEquals(null, GgufHeaderReader.parse(invalidVersion))

        val emptyModel = valid.copyOf().also {
            java.nio.ByteBuffer.wrap(it).order(java.nio.ByteOrder.LITTLE_ENDIAN).putLong(8, 0L)
        }
        assertEquals(null, GgufHeaderReader.parse(emptyModel))
        assertEquals(null, GgufHeaderReader.parse(byteArrayOf(71, 71, 85, 70)))
    }

    @Test
    fun keepsStorageReserveWhenImportingLocalModels() {
        val reserve = 256L * 1024L * 1024L
        assertEquals(0L, LocalModelStore.safeImportLimit(reserve))
        assertEquals(0L, LocalModelStore.safeImportLimit(reserve - 1L))
        assertEquals(1024L * 1024L, LocalModelStore.safeImportLimit(reserve + 1024L * 1024L))
    }

    @Test
    fun learningTransferDetectsDuplicatesAndConflictsWithoutOverwriting() {
        val existing = listOf(
            LearningRecord(1, "Apa itu fotosintesis?", "Proses tumbuhan membuat makanan.", "Buku", "diterima", 1L)
        )
        val incoming = listOf(
            TransferLearningRecord(" Apa itu FOTOSINTESIS? ", "Proses tumbuhan membuat makanan.", "Sumber lain"),
            TransferLearningRecord("Apa itu fotosintesis?", "Proses tumbuhan membuat makanan dengan bantuan cahaya.", "Referensi baru"),
            TransferLearningRecord("Apa itu gravitasi?", "Gaya tarik antar benda.", "Buku")
        )

        val preview = LearningLabTransfer.preview(incoming, existing)

        assertEquals(1, preview.duplicateCount)
        assertEquals(1, preview.conflictCount)
        assertEquals(2, preview.importCount)
        assertEquals("diterima", existing.single().status)
        assertEquals("Proses tumbuhan membuat makanan.", existing.single().correction)
    }

    @Test
    fun learningTransferFlagsDifferentAnswersForSameNewQuestion() {
        val incoming = listOf(
            TransferLearningRecord("Apa itu energi?", "Kemampuan melakukan usaha."),
            TransferLearningRecord("Apa itu energi?", "Sesuatu yang dapat menyebabkan perubahan.")
        )
        val preview = LearningLabTransfer.preview(incoming, emptyList())
        assertEquals(1, preview.newRecords.size)
        assertEquals(1, preview.conflictCount)
        assertEquals(2, preview.importCount)
    }

    @Test
    fun learningTransferUsesStableQuestionIdentityAcrossFormatting() {
        val first = LearningLabTransfer.questionIdentity("Apa itu Tata AI?")
        val normalized = LearningLabTransfer.questionIdentity("  APA   ITU tata ai? ")
        val other = LearningLabTransfer.questionIdentity("Apa itu Tata?")
        assertEquals(first, normalized)
        assertTrue(first != other)
    }

    @Test
    fun learningTransferFingerprintIgnoresCaseAndWhitespaceButNotCorrection() {
        val first = LearningLabTransfer.fingerprint("Apa itu AI?", "Kecerdasan buatan.")
        val normalized = LearningLabTransfer.fingerprint("  APA   ITU ai? ", "Kecerdasan   buatan.")
        val changed = LearningLabTransfer.fingerprint("Apa itu AI?", "Program komputer biasa.")

        assertEquals(first, normalized)
        assertTrue(first != changed)
    }

    @Test
    fun identifiesCommonTataIdentityQuestions() {
        assertTrue(TataIdentity.isIdentityQuestion("Siapa Tata AI?"))
        assertTrue(TataIdentity.isIdentityQuestion("siapa kamu"))
        assertTrue(TataIdentity.isIdentityQuestion("Halo, siapa nama kamu?"))
        assertTrue(TataIdentity.isIdentityQuestion("Apa kemampuanmu?"))
        assertEquals(false, TataIdentity.isIdentityQuestion("Siapa presiden Indonesia?"))
    }

    @Test
    fun answersIdentityQuestionsWithOnlyRelevantInformation() {
        val identityAnswer = TataIdentity.answer("Siapa Tata AI?")
        assertTrue(identityAnswer.contains("Saya Tata AI"))
        assertTrue(identityAnswer.contains("kecerdasan buatan"))
        val aiMeaningAnswer = TataIdentity.answer("Apa arti AI?")
        assertTrue(aiMeaningAnswer.contains("Artificial Intelligence"))
        assertTrue(aiMeaningAnswer.contains("kecerdasan buatan"))
        assertTrue(TataIdentity.answer("Versi berapa?", "2.4.0").contains("2.4.0"))
        assertTrue(TataIdentity.answer("Apa kemampuanmu?").contains("pengetahuan lokal"))
    }

    @Test
    fun localConversationContextUsesHistoryOnlyForFollowUps() {
        val context = LocalConversationContext(maxTurns = 2, promptLimit = 1400)
        context.remember("Apa itu fotosintesis?", "Fotosintesis adalah proses tumbuhan membuat makanan dengan bantuan cahaya.")
        val standalone = context.buildPrompt("Jelaskan sejarah Kerajaan Majapahit.")
        assertTrue(standalone.startsWith("Pertanyaan pengguna:"))
        assertFalse(standalone.contains("fotosintesis"))

        assertTrue(context.resolveQuestion("Contohnya bagaimana?").contains("fotosintesis"))
        assertTrue(context.resolveQuestion("Apa manfaatnya?").contains("fotosintesis"))

        val followUp = context.buildPrompt("Contohnya bagaimana?")
        assertTrue(followUp.contains("fotosintesis"))
        assertTrue(followUp.contains("Contohnya bagaimana?"))

        context.remember("Apa manfaatnya?", "Membantu proses kehidupan tumbuhan.")
        assertTrue(context.resolveQuestion("Berikan contoh lainnya.")
            .contains("fotosintesis"))
        assertTrue(context.resolveQuestion("Beri contoh lain.")
            .contains("fotosintesis"))
        context.clear()
        assertEquals(0, context.size())
        assertFalse(context.resolveQuestion("Contohnya bagaimana?").contains("Topik percakapan:"))
    }

    @Test
    fun localConversationContextKeepsOnlyRecentTurnsAndCanClear() {
        val context = LocalConversationContext(maxTurns = 2)
        context.remember("Pertanyaan satu", "Jawaban satu")
        context.remember("Pertanyaan dua", "Jawaban dua")
        context.remember("Pertanyaan tiga", "Jawaban tiga")
        assertEquals(2, context.size())
        val prompt = context.buildPrompt("Lanjutkan")
        assertFalse(prompt.contains("Pertanyaan satu"))
        assertTrue(prompt.contains("Pertanyaan dua"))
        assertTrue(prompt.contains("Pertanyaan tiga"))
        assertEquals("Lanjutkan", context.resolveQuestion("Lanjutkan"))
        assertEquals("Lanjutkan", context.resolveQuestion("Lanjutkan"))
        context.clear()
        assertEquals(0, context.size())
        assertTrue(context.buildPrompt("Lanjutkan").startsWith("Pertanyaan pengguna:"))
    }

    @Test
    fun localConversationContextBoundsPromptAndStoredTurns() {
        val context = LocalConversationContext(maxTurns = 2, promptLimit = 900)
        context.remember("Q".repeat(500), "A".repeat(500))
        val prompt = context.buildPrompt("Jelaskan lagi")
        assertTrue(prompt.length <= 900)
        assertTrue(context.size() <= 2)
    }

    @Test
    fun ignoresNonMathQuestions() {
        assertEquals(null, engine.calculate("siapa nama kamu"))
    }

    @Test
    fun webSearchRequiresAnExplicitRequest() {
        assertTrue(ResearchIntent.isExplicitWebSearch("Cari di internet tentang sejarah Kediri"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Tolong telusuri web harga sepeda"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Cari berita tentang emas"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Tolong cari berita terbaru tentang emas"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Cari berita di internet tentang teknologi AI"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Carikan berita tentang inflasi"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Tolong carikan berita ekonomi Indonesia"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Carikan 3 berita tentang emas"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Carikan 2 layanan bengkel"))
        assertTrue(ResearchIntent.isExplicitWebSearch("Carikan layanan bengkel di Kediri"))
        assertTrue(ResearchIntent.isNewsSearch("Carikan 3 berita tentang emas"))
        assertFalse(ResearchIntent.isNewsSearch("Carikan 2 layanan bengkel di Kediri"))
        assertFalse(ResearchIntent.isExplicitWebSearch("Jelaskan sejarah Kediri"))
        assertFalse(ResearchIntent.isExplicitWebSearch("Apa itu kecerdasan buatan"))
    }

    @Test
    fun webSearchPrefixIsRemovedFromQuery() {
        assertEquals("sejarah Kediri", ResearchIntent.cleanQuery("Cari di internet tentang sejarah Kediri"))
        assertEquals("harga sepeda", ResearchIntent.cleanQuery("tolong telusuri web harga sepeda"))
        assertEquals("emas", ResearchIntent.cleanQuery("Cari berita tentang emas"))
        assertEquals("emas", ResearchIntent.cleanQuery("Tolong cari berita terbaru tentang emas"))
        assertEquals("teknologi AI", ResearchIntent.cleanQuery("Cari berita di internet tentang teknologi AI"))
        assertEquals("inflasi", ResearchIntent.cleanQuery("Carikan berita tentang inflasi"))
        assertEquals("ekonomi Indonesia", ResearchIntent.cleanQuery("Tolong carikan berita ekonomi Indonesia"))
        assertEquals("emas", ResearchIntent.cleanQuery("Carikan 3 berita tentang emas"))
        assertEquals("bengkel", ResearchIntent.cleanQuery("Carikan 2 layanan bengkel"))
        assertEquals(3, ResearchIntent.resultLimit("Carikan 3 berita tentang emas"))
        assertEquals(2, ResearchIntent.resultLimit("Carikan 2 layanan bengkel"))
        assertEquals(5, ResearchIntent.resultLimit("Cari berita tentang emas"))
        assertEquals(10, ResearchIntent.resultLimit("Carikan 25 berita tentang emas"))
        assertEquals("bengkel di Kediri", ResearchIntent.cleanQuery("Carikan layanan bengkel di Kediri"))
        assertEquals("emas", ResearchIntent.cleanQuery("Carikan 3 berita hari ini tentang emas"))
        assertEquals("", ResearchIntent.cleanQuery("Carikan 3 berita"))
        assertEquals(1, ResearchIntent.dateWindowDays("Carikan berita hari ini tentang emas"))
        assertEquals(7, ResearchIntent.dateWindowDays("Carikan berita inflasi dalam 7 hari terakhir"))
        assertEquals(30, ResearchIntent.dateWindowDays("Carikan berita ekonomi bulan ini"))
        assertEquals(null, ResearchIntent.dateWindowDays("Carikan berita tentang emas"))
    }

    @Test
    fun topicMatcherAcceptsDifferentRequestedTopicsAndRejectsGenericHeadlines() {
        assertTrue(NewsTopicMatcher.matches("emas", "Harga emas dunia menguat", "Pasar logam mulia bergerak naik"))
        assertTrue(NewsTopicMatcher.matches("inflasi", "Inflasi Indonesia melandai", "Data harga konsumen terbaru"))
        assertTrue(NewsTopicMatcher.matches("teknologi AI", "Perusahaan teknologi meluncurkan AI baru", ""))
        assertFalse(NewsTopicMatcher.matches("inflasi", "Berita politik nasional terbaru", "Pembahasan kabinet dan pemilu"))
        assertTrue(NewsTopicMatcher.matches("berita terbaru", "Berita utama hari ini", ""))
    }

    @Test
    fun codeBasedGenerativeEngineCreatesGoalSpecificPlansWithoutInventingFacts() {
        val answer = TataGenerativeEngine().respond("Buatkan rencana untuk belajar Kotlin")
        assertNotNull(answer)
        assertTrue(answer!!.contains("belajar Kotlin"))
        assertTrue(answer.contains("Tentukan hasil"))
        assertTrue(answer.contains("target pertama"))
    }

    @Test
    fun codeBasedGenerativeEngineBuildsComparisonFrameworkAndRequestsMissingOptions() {
        val answer = TataGenerativeEngine().respond("Bandingkan Android dan iPhone")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Android dan iPhone"))
        assertTrue(answer.contains("kelebihan"))
        assertTrue(answer.contains("Sebutkan dua pilihan"))
    }

    @Test
    fun codeBasedGenerativeEngineDoesNotInterceptOrdinaryFactualQuestions() {
        val generator = TataGenerativeEngine()
        assertEquals(null, generator.respond("Siapa presiden Indonesia?"))
        assertEquals(null, generator.respond("Apa itu fotosintesis?"))
    }

    @Test
    fun codeBasedGenerativeEngineKeepsShortLivedContextForFollowUps() {
        val generator = TataGenerativeEngine()
        generator.respond("Buatkan rencana untuk belajar Kotlin")
        val followUp = generator.respond("Lanjutkan")
        assertNotNull(followUp)
        assertTrue(followUp!!.contains("belajar Kotlin"))
        generator.clearSession()
        assertEquals(null, generator.respond("Lanjutkan"))
    }

    @Test
    fun codeBasedGenerativeEngineCanBrainstormWithoutClaimingFacts() {
        val answer = TataGenerativeEngine().respond("Berikan ide untuk aplikasi pendidikan")
        assertNotNull(answer)
        assertTrue(answer!!.contains("aplikasi pendidikan"))
        assertTrue(answer.contains("versi percobaan"))
    }

    @Test
    fun intentClassifierRecognizesIndonesianParaphrases() {
        val classifier = TataIntentClassifier()
        assertEquals(TataIntent.PLAN, classifier.classify("Bantu saya merencanakan belajar bahasa Inggris"))
        assertEquals(TataIntent.PLAN, classifier.classify("Mulai dari mana untuk membuat aplikasi?"))
        assertEquals(TataIntent.COMPARE, classifier.classify("Apa beda Android dengan iPhone?"))
        assertEquals(TataIntent.COMPARE, classifier.classify("Lebih bagus mana, pilihan A atau B?"))
        assertEquals(TataIntent.DECISION, classifier.classify("Saya harus memilih yang mana?"))
        assertEquals(TataIntent.BRAINSTORM, classifier.classify("Ada ide untuk usaha kecil?"))
        assertEquals(TataIntent.FOLLOW_UP, classifier.classify("Bagaimana selanjutnya?"))
        assertEquals(TataIntent.UNKNOWN, classifier.classify("Siapa presiden Indonesia?"))
    }

    @Test
    fun generativeEngineRespondsToParaphrasedPlanningAndBrainstormingRequests() {
        val engine = TataGenerativeEngine()
        val plan = engine.respond("Bantu saya merencanakan belajar bahasa Inggris")
        assertNotNull(plan)
        assertTrue(plan!!.contains("belajar bahasa Inggris"))

        val ideas = TataGenerativeEngine().respond("Ada ide untuk usaha kecil?")
        assertNotNull(ideas)
        assertTrue(ideas!!.contains("usaha kecil"))
    }

    @Test
    fun knowledgeMatcherRanksStrongMatchesAndRejectsWeakOverlap() {
        val entries = listOf(
            KnowledgeEntry("Apa itu fotosintesis?", listOf("tumbuhan", "cahaya"), "Jawaban fotosintesis."),
            KnowledgeEntry("Apa itu gravitasi?", listOf("gaya tarik", "massa"), "Jawaban gravitasi."),
            KnowledgeEntry("Sejarah kerajaan", listOf("majapahit"), "Jawaban sejarah.")
        )
        val matches = KnowledgeMatcher.rank("Jelaskan proses fotosintesis pada tumbuhan", entries)
        assertEquals(1, matches.size)
        assertEquals("Jawaban fotosintesis.", matches.first().entry.answer)
        assertTrue(matches.first().score > 0.0)
    }

    @Test
    fun knowledgeMatcherDoesNotReturnGenericKeywordCollisions() {
        val entries = listOf(
            KnowledgeEntry("Apa itu fotosintesis?", listOf("proses", "tumbuhan"), "Jawaban fotosintesis."),
            KnowledgeEntry("Bagaimana cara membuat roti?", listOf("proses", "adonan"), "Jawaban roti.")
        )
        assertTrue(KnowledgeMatcher.rank("Jelaskan prosesnya", entries).isEmpty())
    }

    @Test
    fun knowledgeMatcherSupportsExactAndDistinctiveSingleWordQueries() {
        val entries = listOf(
            KnowledgeEntry("Apa itu Tata AI?", listOf("asisten digital"), "Tata AI."),
            KnowledgeEntry("Apa itu fotosintesis?", listOf("tumbuhan"), "Fotosintesis.")
        )
        assertEquals("Tata AI.", KnowledgeMatcher.rank("Apa itu Tata AI?", entries).first().entry.answer)
        assertEquals("Fotosintesis.", KnowledgeMatcher.rank("fotosintesis", entries).first().entry.answer)
    }

    @Test
    fun knowledgeAnswerComposerReturnsSingleApprovedAnswerWithoutAddingClaims() {
        val entries = listOf(
            KnowledgeEntry("Apa itu AI?", listOf("kecerdasan buatan"), "AI adalah kecerdasan buatan.")
        )
        assertEquals(
            "AI adalah kecerdasan buatan.",
            KnowledgeAnswerComposer.compose("Jelaskan AI", entries)
        )
    }

    @Test
    fun knowledgeAnswerComposerCombinesDistinctApprovedEntriesWithTheirQuestions() {
        val entries = listOf(
            KnowledgeEntry("Apa itu AI?", emptyList(), "AI adalah kecerdasan buatan."),
            KnowledgeEntry("Apa itu machine learning?", emptyList(), "Machine learning adalah bagian dari AI.")
        )
        val answer = KnowledgeAnswerComposer.compose("Jelaskan AI dan machine learning", entries)
        assertNotNull(answer)
        assertTrue(answer!!.contains("Apa itu AI?"))
        assertTrue(answer.contains("AI adalah kecerdasan buatan."))
        assertTrue(answer.contains("Apa itu machine learning?"))
        assertTrue(answer.contains("Machine learning adalah bagian dari AI."))
    }

    @Test
    fun knowledgeAnswerComposerRejectsEmptyOrUnusableEvidence() {
        assertEquals(null, KnowledgeAnswerComposer.compose("pertanyaan", emptyList()))
        assertEquals(
            null,
            KnowledgeAnswerComposer.compose(
                "pertanyaan",
                listOf(KnowledgeEntry("", emptyList(), ""))
            )
        )
    }

    @Test
    fun knowledgeMatcherAllowsExactQuestionsMadeOnlyOfShortWords() {
        val entries = listOf(
            KnowledgeEntry("Apa itu AI?", emptyList(), "AI adalah kecerdasan buatan.")
        )
        val matches = KnowledgeMatcher.rank("Apa itu AI?", entries)
        assertEquals(1, matches.size)
        assertEquals("AI adalah kecerdasan buatan.", matches.first().entry.answer)
    }
}


class LogicContextEngineTest {
    private val engine = LogicContextEngine()

    @Test
    fun identifiesLiteralDeathAndSpeechAsARealWorldContradiction() {
        val answer = engine.analyze("Jika saya mati, saya berbicara")!!
        assertTrue(answer.contains("bertentangan"))
        assertTrue(answer.contains("cerita fiksi"))
    }

    @Test
    fun separatesAnimalTransformationFantasyFromRealWorldClaim() {
        val answer = engine.analyze("Ayam bisa berubah jadi batu")!!
        assertTrue(answer.contains("kondisi nyata"))
        assertTrue(answer.contains("fiksi"))
    }

    @Test
    fun recognizesFictionAsASeparateStoryContext() {
        val answer = engine.analyze("Ini fiksi atau fakta: naga menjaga kerajaan")!!
        assertTrue(answer.contains("FIKSI/FANTASI"))
        assertTrue(answer.contains("dunia rekaan"))
    }

    @Test
    fun recognizesHypotheticalPremises() {
        val answer = engine.analyze("Andaikan manusia bisa terbang, apa akibatnya?")!!
        assertTrue(answer.contains("HIPOTESIS/PENGANDAIAN"))
        assertTrue(answer.contains("bukan pernyataan"))
    }

    @Test
    fun asksForTextWhenClassificationRequestHasNoStatement() {
        val answer = engine.analyze("Tolong bedakan fakta dan fiksi")!!
        assertTrue(answer.contains("perlu kalimat atau cerita"))
    }

    @Test
    fun leavesOrdinaryQuestionsForOtherEngines() {
        assertEquals(null, engine.analyze("Berapa 2 tambah 3?"))
        assertEquals(null, engine.analyze("Siapa presiden Indonesia?"))
    }

    @Test
    fun reasonsFromAnOxygenPremiseInsteadOfReturningOnlyHypothesisLabel() {
        val answer = engine.analyze(
            "Jika semua manusia membutuhkan oksigen, apakah manusia bisa hidup tanpa oksigen?"
        )!!
        assertTrue(answer.startsWith("Tidak."))
        assertTrue(answer.contains("Berdasarkan premis"))
        assertFalse(answer.contains("Klasifikasi: HIPOTESIS"))
    }

    @Test
    fun followsDirectAnswerInstructionForOxygenReasoningQuestion() {
        val answer = engine.analyze(
            "Jawab langsung: Jika semua manusia membutuhkan oksigen, apakah manusia dapat hidup tanpa oksigen? Jelaskan alasannya dalam 2 kalimat. Jangan mengklasifikasikan pertanyaan."
        )!!
        assertTrue(answer.startsWith("Tidak."))
        assertTrue(answer.contains("Oksigen diperlukan tubuh"))
        assertFalse(answer.contains("Klasifikasi: HIPOTESIS"))
    }

    @Test
    fun explicitClassificationRequestIsNotReplacedByPremiseEvaluation() {
        val answer = engine.analyze(
            "Klasifikasikan: Jika semua manusia membutuhkan oksigen, apakah manusia bisa hidup tanpa oksigen?"
        )!!
        assertTrue(answer.contains("HIPOTESIS/PENGANDAIAN"))
    }

    @Test
    fun keepsDeathAndSpeechContradictionDetection() {
        val answer = engine.analyze("Jika saya mati, saya berbicara")!!
        assertTrue(answer.contains("bertentangan"))
    }
}
