package com.harmanibike.voiceo3

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TataLogicReasoningEngineTest {
    private val engine = TataLogicReasoningEngine()

    @Test fun labelsHypotheticalWithoutCallingItFact() {
        val answer = engine.analyze("Jika ayam berubah menjadi batu, apa artinya?")!!
        assertTrue(answer.contains("HIPOTESIS/PENGANDAIAN"))
        assertTrue(answer.contains("bukan bukti"))
    }

    @Test fun distinguishesFictionFromRealWorldClaim() {
        val answer = engine.analyze("Dalam cerita fiksi, ayam disulap menjadi batu")!!
        assertTrue(answer.contains("FIKSI/FANTASI"))
        assertTrue(answer.contains("aturan cerita"))
    }

    @Test fun explainsLiteralDeathAndSpeechWithNuance() {
        val answer = engine.analyze("Jika saya mati, saya berbicara")!!
        assertTrue(answer.contains("HIPOTESIS/PENGANDAIAN"))
        assertTrue(answer.contains("rekaman"))
    }

    @Test fun detectsDirectContradiction() {
        val answer = engine.analyze("Uji logika: Budi adalah siswa dan Budi bukan siswa")!!
        assertTrue(answer.contains("kontradiksi internal"))
    }

    @Test fun checksValidCategoricalSyllogism() {
        val answer = engine.analyze("Uji logika: semua kucing adalah hewan, Milo adalah kucing, maka Milo adalah hewan")!!
        assertTrue(answer.contains("valid secara bentuk"))
        assertTrue(answer.contains("milo"))
    }

    @Test fun checksMultiStepCategoricalReasoning() {
        val answer = engine.analyze("Uji logika: semua manusia adalah mamalia, semua mamalia adalah hewan, Budi adalah manusia, maka Budi adalah hewan")!!
        assertTrue(answer.contains("valid secara bentuk"))
        assertTrue(answer.contains("beberapa langkah"))
    }

    @Test fun rejectsConclusionNotSupportedByPremises() {
        val answer = engine.analyze("Uji logika: semua manusia adalah mamalia, semua mamalia adalah hewan, Budi adalah manusia, maka Budi adalah batu")!!
        assertTrue(answer.contains("belum terbukti dari premis"))
    }

    @Test fun identifiesUnsupportedSyllogismConclusion() {
        val answer = engine.analyze("Uji logika: semua kucing adalah hewan, Milo adalah anjing, maka Milo adalah kucing")!!
        assertTrue(answer.contains("tidak otomatis mengikuti premis"))
    }

    @Test fun identifiesHiddenAssumptionInObservation() {
        val answer = engine.analyze("Uji logika: Budi memakai payung, berarti hujan")!!
        assertTrue(answer.contains("Asumsi tersembunyi:"))
        assertTrue(answer.contains("belum pasti"))
    }

    @Test fun separatesObservationAssumptionEvidenceAndProvisionalConclusion() {
        val answer = engine.analyze("Uji logika: lampu menyala, berarti ada orang di rumah")!!
        assertTrue(answer.contains("Premis/pengamatan:"))
        assertTrue(answer.contains("Asumsi tersembunyi:"))
        assertTrue(answer.contains("Bukti tersedia:"))
        assertTrue(answer.contains("Kesimpulan sementara:"))
        assertTrue(answer.contains("belum dapat dipastikan"))
    }

    @Test fun synthesizesStrongAndWeakEvidenceWithoutBlindlyChoosingAWinner() {
        val answer = engine.analyze("Uji logika: klaim hujan menyebabkan jalan basah, bukti kuat catatan cuaca menunjukkan hujan, bukti lemah jalan juga dapat disiram")!!
        assertTrue(answer.contains("Sintesis beberapa bukti"))
        assertTrue(answer.contains("catatan cuaca menunjukkan hujan"))
        assertTrue(answer.contains("jalan juga dapat disiram"))
        assertTrue(answer.contains("BELUM DAPAT DIPASTIKAN"))
        assertTrue(answer.contains("belum memverifikasi"))
    }

    @Test fun includesAdditionalEvidenceInMultiEvidenceSynthesis() {
        val answer = engine.analyze("Uji logika: klaim tanaman layu karena kurang air, bukti kuat tanah sangat kering, bukti lemah daun menguning, bukti tambahan akar membusuk")!!
        assertTrue(answer.contains("akar membusuk"))
        assertTrue(answer.contains("relevansi terhadap klaim"))
        assertTrue(answer.contains("bukti pembeda"))
    }

    @Test fun classifiesAnonymousChainMessageAsWeakSource() {
        val answer = engine.analyze("Uji logika: klaim ramuan menyembuhkan penyakit, sumber pesan berantai, bukti katanya banyak orang sembuh")!!
        assertTrue(answer.contains("LEMAH"))
        assertTrue(answer.contains("belum jelas"))
        assertTrue(answer.contains("bukan pemeriksaan"))
    }

    @Test fun treatsOfficialPrimarySourceAsPotentiallyStrongerNotAutomaticallyTrue() {
        val answer = engine.analyze("Uji logika: klaim jumlah penduduk meningkat, sumber laporan resmi data primer, bukti tabel sensus tahunan")!!
        assertTrue(answer.contains("BERPOTENSI LEBIH KUAT"))
        assertTrue(answer.contains("jika autentik"))
        assertTrue(answer.contains("bukan pemeriksaan"))
    }

    @Test fun marksExplicitlyUnrelatedEvidenceAsIrrelevant() {
        val answer = engine.analyze("Uji logika: klaim mesin rusak, sumber tidak terkait, bukti berita pertandingan sepak bola")!!
        assertTrue(answer.contains("TIDAK RELEVAN"))
    }

    @Test fun marksUnspecifiedSourceQualityAsInsufficient() {
        val answer = engine.analyze("Uji logika: klaim harga naik, sumber sebuah situs, bukti sebuah tulisan")!!
        assertTrue(answer.contains("BELUM CUKUP"))
        assertTrue(answer.contains("metode"))
    }

    @Test fun keepsSupportingAndCounterEvidenceSeparate() {
        val answer = engine.analyze("Uji logika: jalan basah, bukti pendukung hujan turun mendukung hujan, tetapi bukti penyangkal saluran irigasi bocor melemahkan hujan")!!
        assertTrue(answer.contains("Bukti pendukung yang disebutkan: hujan turun"))
        assertTrue(answer.contains("Bukti yang melemahkan klaim: saluran irigasi bocor"))
        assertTrue(answer.contains("bukti yang disebutkan belum searah"))
        assertTrue(answer.contains("belum memverifikasi"))
    }

    @Test fun comparesHypothesesUsingExplicitlyDescribedEvidenceWithoutClaimingVerification() {
        val answer = engine.analyze("Uji logika: jalan basah, bukti saluran irigasi bocor lebih mendukung disiram daripada hujan")!!
        assertTrue(answer.contains("Perbandingan bukti:"))
        assertTrue(answer.contains("saluran irigasi bocor"))
        assertTrue(answer.contains("lebih didukung: disiram"))
        assertTrue(answer.contains("belum memverifikasi"))
        assertTrue(answer.contains("hipotesis pembanding"))
    }

    @Test fun comparesCompetingExplanationsWithoutChoosingWithoutEvidence() {
        val answer = engine.analyze("Uji logika: jalan basah bisa karena hujan atau disiram")!!
        assertTrue(answer.contains("setidaknya dua penjelasan"))
        assertTrue(answer.contains("hujan"))
        assertTrue(answer.contains("disiram"))
        assertTrue(answer.contains("belum dapat menentukan mana yang benar"))
        assertTrue(answer.contains("bukti pembeda"))
    }

    @Test
    fun understandsNecessaryConditionAndItsValidInference() {
        val answer = engine.analyze("Uji logika: seseorang lulus hanya jika memenuhi syarat, seseorang lulus, maka memenuhi syarat")!!
        assertTrue(answer.contains("valid (syarat perlu)"))
        assertTrue(answer.contains("harus terpenuhi"))
    }

    @Test
    fun doesNotTreatNecessaryConditionAsSufficient() {
        val answer = engine.analyze("Uji logika: seseorang lulus hanya jika memenuhi syarat, memenuhi syarat, maka seseorang lulus")!!
        assertTrue(answer.contains("tidak valid"))
        assertTrue(answer.contains("syarat perlu"))
        assertTrue(answer.contains("bukan otomatis syarat cukup"))
    }

    @Test
    fun understandsSufficientConditionInNaturalIndonesian() {
        val answer = engine.analyze("Uji logika: tanaman tumbuh jika mendapat air, mendapat air, maka tanaman tumbuh")!!
        assertTrue(answer.contains("valid (syarat cukup)"))
        assertTrue(answer.contains("kondisi yang cukup"))
    }

    @Test
    fun doesNotReverseSufficientCondition() {
        val answer = engine.analyze("Uji logika: tanaman tumbuh jika mendapat air, tanaman tumbuh, maka mendapat air")!!
        assertTrue(answer.contains("tidak valid"))
        assertTrue(answer.contains("penyebab lain"))
    }

    @Test fun validatesModusPonens() {
        val answer = engine.analyze("Uji logika: jika hujan maka jalan basah, hujan, maka jalan basah")!!
        assertTrue(answer.contains("valid (modus ponens)"))
    }

    @Test fun rejectsAffirmingTheConsequent() {
        val answer = engine.analyze("Uji logika: jika hujan maka jalan basah, jalan basah, maka hujan")!!
        assertTrue(answer.contains("tidak valid (membenarkan akibat)"))
        assertTrue(answer.contains("penyebab lain"))
    }

    @Test fun rejectsDenyingTheAntecedent() {
        val answer = engine.analyze("Uji logika: jika hujan maka jalan basah, tidak hujan, maka jalan tidak basah")!!
        assertTrue(answer.contains("tidak valid (menyangkal syarat)"))
        assertTrue(answer.contains("belum membuktikan"))
    }

    @Test fun validatesModusTollens() {
        val answer = engine.analyze("Uji logika: jika hujan maka jalan basah, tidak jalan basah, maka tidak hujan")!!
        assertTrue(answer.contains("valid (modus tollens)"))
    }

    @Test fun warnsThatCorrelationDoesNotProveCause() {
        val answer = engine.analyze("Uji logika: karena jalan basah maka pasti hujan")!!
        assertTrue(answer.contains("belum cukup membuktikan sebab-akibat"))
    }



    @Test fun flagsHastyGeneralizationFromOneExample() {
        val answer = engine.analyze("Uji logika: saya kenal satu orang dari kota itu, berarti semua orang kota itu tidak jujur")!!
        assertTrue(answer.contains("generalisasi tergesa-gesa"))
        assertTrue(answer.contains("sampel"))
    }

    @Test fun flagsPrejudiceBasedOnGroupMembership() {
        val answer = engine.analyze("Uji logika: dia berasal dari kelompok itu, pasti malas")!!
        assertTrue(answer.contains("prasangka"))
        assertTrue(answer.contains("bukti individual"))
    }

    @Test fun flagsFalseDilemma() {
        val answer = engine.analyze("Uji logika: hanya ada dua pilihan: setuju atau menjadi musuh")!!
        assertTrue(answer.contains("dikotomi palsu"))
        assertTrue(answer.contains("alternatif"))
    }

    @Test fun classifiesOpinionWithoutTreatingItAsUniversalFact() {
        val answer = engine.analyze("Uji logika: menurut saya motor merah lebih bagus")!!
        assertTrue(answer.contains("OPINI/PENDAPAT"))
        assertTrue(answer.contains("subjektif"))
    }

    @Test fun classifiesFactualClaimWithoutAssumingItIsTrue() {
        val answer = engine.analyze("Uji logika: fakta bahwa jalan ini selalu aman")!!
        assertTrue(answer.contains("KLAIM FAKTUAL"))
        assertTrue(answer.contains("belum memverifikasi"))
    }

    @Test fun flagsCircularReasoningThatRepeatsTheClaim() {
        val answer = engine.analyze("Uji logika: aturan ini benar karena memang aturan ini benar")!!
        assertTrue(answer.contains("penalaran melingkar"))
        assertTrue(answer.contains("bukan bukti"))
    }

    @Test fun doesNotFlagAClaimWithAnIndependentReason() {
        val answer = engine.analyze("Uji logika: jalan basah karena hujan turun sepanjang malam, maka kemungkinan hujan menjadi penyebab")!!
        assertTrue(answer.contains("sebab-akibat"))
    }

    @Test fun flagsAppealToPopularity() {
        val answer = engine.analyze("Uji logika: semua orang percaya bahwa ramuan itu manjur, berarti pasti benar")!!
        assertTrue(answer.contains("ikut mayoritas"))
        assertTrue(answer.contains("bukti langsung"))
    }

    @Test fun flagsAppealToAuthorityWithoutDismissingExpertise() {
        val answer = engine.analyze("Uji logika: artis itu mengatakan produk ini terbaik, jadi pasti terbukti")!!
        assertTrue(answer.contains("banding kepada otoritas"))
        assertTrue(answer.contains("ahli pada bidang yang tepat"))
    }

    @Test fun flagsReversedBurdenOfProof() {
        val answer = engine.analyze("Uji logika: kalau kamu tidak bisa membuktikan bahwa makhluk itu tidak ada, berarti pasti benar")!!
        assertTrue(answer.contains("pembalikan beban pembuktian"))
        assertTrue(answer.contains("belum terbukti"))
    }

    @Test fun leavesUnrecognizedQuestionsToOtherEngines() {
        assertNull(engine.analyze("Siapa presiden Indonesia?"))
    }

    @Test
    fun formatsEvidenceReasoningWithRealLineBreaks() {
        val answers = listOf(
            engine.analyze("Uji logika: klaim hujan menyebabkan jalan basah, bukti kuat catatan cuaca menunjukkan hujan, bukti lemah jalan juga dapat disiram")!!,
            engine.analyze("Uji logika: klaim ramuan menyembuhkan penyakit, sumber pesan berantai, bukti katanya banyak orang sembuh")!!,
            engine.analyze("Uji logika: jalan basah, bukti saluran irigasi bocor lebih mendukung disiram daripada hujan")!!
        )

        answers.forEach { answer ->
            assertTrue("Jawaban harus memiliki baris baru nyata", answer.contains('\n'))
            assertTrue("Jawaban tidak boleh menampilkan teks literal \\n", !answer.contains("\\n"))
        }
    }

    @Test fun asksForClaimWhenClassificationHasNoTarget() {
        val answer = engine.analyze("Bedakan fakta dan fiksi")!!
        assertTrue(answer.contains("Kirimkan klaim"))
    }
}
