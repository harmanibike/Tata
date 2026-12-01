package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Lapisan pemahaman pertanyaan umum sebelum mesin domain dijalankan.
 * Klasifikasi bersifat lokal dan heuristik; hasilnya bukan bukti kebenaran fakta.
 */
internal class QuestionUnderstandingEngine {
    enum class Intent {
        CALCULATION, FRACTION, PERCENTAGE, EQUATION, GEOMETRY, NUMBER_THEORY,
        UNIT_CONVERSION, STORY_PROBLEM, DATE_DAY, DATE_EVENT, PERSON_IDENTITY, FACTUAL_QUESTION, DEFINITION, HOW_TO,
        CAUSE_EFFECT, COMPARISON, RECOMMENDATION, OPINION, PLANNING, FOLLOW_UP, UNCLEAR
    }

    data class Analysis(
        val intent: Intent,
        val importantInformation: List<String>,
        val suggestedMethod: String,
        val confidence: Double,
        val clarification: String? = null,
        val reasoningSteps: List<String>
    )

    fun analyze(rawText: String): Analysis {
        val text = normalize(rawText)
        if (text.isBlank()) return unclear("Pertanyaannya belum tertulis. Apa yang ingin kamu tanyakan?")

        val numbers = Regex("-?\\d+(?:[.,]\\d+)?").findAll(text).map { it.value }.toList()
        val unitWords = listOf("milimeter", "sentimeter", "meter", "kilometer", "mm", "cm", "km",
            "miligram", "gram", "kilogram", "mg", "kg", "mililiter", "liter", "ml",
            "detik", "sekon", "menit", "jam", "hari", "derajat", "celcius", "fahrenheit")
        val units = unitWords.filter { hasPhrase(text, it) }
        val cues = listOf("tambah", "ditambah", "kurang", "dikurangi", "kali", "dikali",
            "bagi", "dibagi", "persen", "pecahan", "perbandingan", "fpb", "kpk",
            "luas", "keliling", "volume", "akar", "pangkat", "persamaan",
            "jika", "kalau", "karena", "sebab", "akibat")
            .filter { hasPhrase(text, it) }
        val important = (numbers + units + cues).distinct()

        val intent = when {
            hasPhrase(text, "fpb") || hasPhrase(text, "faktor persekutuan terbesar") ||
                hasPhrase(text, "kpk") || hasPhrase(text, "kelipatan persekutuan terkecil") -> Intent.NUMBER_THEORY
            hasPhrase(text, "persen") || text.contains("%") -> Intent.PERCENTAGE
            hasPhrase(text, "pecahan") || Regex("\\d+\\s*/\\s*\\d+").containsMatchIn(text) -> Intent.FRACTION
            hasPhrase(text, "persamaan") ||
                Regex("(?:\\d\\s*x\\s*[+*/=-]|\\bx\\s*[+*/=-]|[+*/=-]\\s*x\\b|\\bx\\s*=)").containsMatchIn(text) -> Intent.EQUATION
            listOf("luas", "keliling", "volume", "luas permukaan").any { hasPhrase(text, it) } -> Intent.GEOMETRY
            listOf("konversi", "ubah", "menjadi", "ke meter", "ke kilogram").any { hasPhrase(text, it) } && units.isNotEmpty() -> Intent.UNIT_CONVERSION
            Regex("""\d\s*[+*/x×÷-]\s*\d""").containsMatchIn(text) -> Intent.CALCULATION
            numbers.size >= 2 && listOf("berapa", "hitung", "hasil", "tambah", "kurang", "kali", "bagi").any { hasPhrase(text, it) } -> Intent.CALCULATION
            listOf("membeli", "memiliki", "dibagikan", "tersisa", "masing masing").any { hasPhrase(text, it) } && numbers.size >= 2 -> Intent.STORY_PROBLEM
            Regex("\\b(hari apa|hari apakah)\\b").containsMatchIn(text) -> Intent.DATE_DAY
            Regex("\\b(kapan|tanggal berapa)\\b").containsMatchIn(text) -> Intent.DATE_EVENT
            Regex("^siapa\\b").containsMatchIn(text) -> Intent.PERSON_IDENTITY
            listOf("bandingkan", "perbedaan", "apa beda", "bedanya", "lebih baik", "vs").any { hasPhrase(text, it) } -> Intent.COMPARISON
            listOf("rekomendasikan", "rekomendasi", "rekomendasi untuk", "apa rekomendasi", "minta rekomendasi",
                "beri rekomendasi", "berikan rekomendasi", "sarankan", "beri saran", "berikan saran",
                "saran untuk", "pilihan yang cocok untuk", "apa yang cocok untuk").any { hasPhrase(text, it) } -> Intent.RECOMMENDATION
            listOf("menurutmu", "menurut kamu", "pendapatmu", "apa pendapat", "bagaimana pendapat").any { hasPhrase(text, it) } -> Intent.OPINION
            listOf("buatkan rencana", "susun jadwal", "rencanakan", "bagaimana mengatur").any { hasPhrase(text, it) } -> Intent.PLANNING
            listOf("contohnya", "jelaskan lagi", "lanjutkan", "maksudnya", "yang tadi", "itu bagaimana").any { text.startsWith(it) } -> Intent.FOLLOW_UP
            listOf("bagaimana cara", "cara membuat", "cara menggunakan", "langkah membuat", "langkah untuk", "bagaimana meng").any { hasPhrase(text, it) } -> Intent.HOW_TO
            listOf("mengapa", "kenapa", "apa penyebab", "apa akibat", "apa dampak", "mengakibatkan", "disebabkan").any { hasPhrase(text, it) } -> Intent.CAUSE_EFFECT
            listOf("apa itu", "pengertian", "definisi", "arti dari", "apa yang dimaksud").any { hasPhrase(text, it) } || Regex("\\b(adalah|merupakan)$").containsMatchIn(text) -> Intent.DEFINITION
            listOf("siapa", "kapan", "di mana", "dimana", "berapa umur", "berapa lama", "berapa jauh", "apa", "bagaimana", "jelaskan").any { text.startsWith(it) } -> Intent.FACTUAL_QUESTION
            else -> Intent.UNCLEAR
        }

        val clarification = when {
            intent == Intent.FOLLOW_UP -> "Aku belum yakin topik yang kamu maksud. Bisa sebutkan kembali topiknya?"
            intent == Intent.UNCLEAR && text.length < 12 -> "Aku belum memahami maksud pertanyaan itu. Bisa jelaskan sedikit lebih lengkap?"
            intent == Intent.COMPARISON && listOf(" dan ", " dengan ", " vs ").none { text.contains(it) } ->
                "Apa dua hal yang ingin kamu bandingkan?"
            intent == Intent.HOW_TO && text.length < 22 ->
                "Kamu ingin mengetahui cara melakukan apa? Sebutkan tujuan atau kegiatannya."
            else -> null
        }
        val method = when (intent) {
            Intent.CALCULATION -> "Kenali operator dan urutan operasi, hitung, lalu periksa hasil."
            Intent.FRACTION -> "Identifikasi pembilang dan penyebut, lalu sederhanakan atau lakukan operasi yang diminta."
            Intent.PERCENTAGE -> "Tentukan nilai dasar dan persentase, ubah persen menjadi per seratus, lalu hitung."
            Intent.EQUATION -> "Sederhanakan kedua ruas dan gunakan operasi setara untuk mengisolasi variabel."
            Intent.GEOMETRY -> "Kenali bangun dan ukuran yang diketahui, pilih rumus, lalu periksa satuan."
            Intent.NUMBER_THEORY -> "Tentukan apakah yang dicari FPB atau KPK, lalu gunakan metode yang sesuai."
            Intent.UNIT_CONVERSION -> "Pastikan satuan berasal dari dimensi yang sama, lalu konversikan melalui satuan dasar."
            Intent.STORY_PROBLEM -> "Ambil data yang relevan, susun hubungan antar kejadian, lalu hitung bertahap."
            Intent.DEFINITION -> "Jelaskan makna istilah dengan bahasa sederhana, ciri utama, dan contoh bila membantu."
            Intent.HOW_TO -> "Uraikan tujuan, alat atau prasyarat, langkah berurutan, dan hal yang perlu diperhatikan."
            Intent.CAUSE_EFFECT -> "Pisahkan penyebab, proses, dan akibat; jangan menganggap hubungan sebagai sebab-akibat tanpa dasar."
            Intent.COMPARISON -> "Tetapkan objek dan kriteria yang sama sebelum membandingkan."
            Intent.RECOMMENDATION -> "Tentukan kebutuhan dan kriteria, bandingkan opsi berdasarkan bukti, lalu jelaskan alasan serta komprominya. Jika konteks kurang, tanyakan prioritas pengguna."\n            Intent.OPINION -> "Sampaikan penilaian sebagai pendapat, jelaskan alasan, dan bedakan dari fakta."
            Intent.PLANNING -> "Tentukan tujuan, batasan, urutan tindakan, dan hasil yang diharapkan."
            Intent.DATE_DAY -> "Identifikasi tanggal lengkap, lalu tentukan nama hari dengan kalender yang sesuai."
            Intent.DATE_EVENT -> "Cari tanggal peristiwa dari pengetahuan yang cocok; jangan samakan dengan pertanyaan nama hari."
            Intent.PERSON_IDENTITY -> "Identifikasi orang yang dimaksud dan jawab identitasnya, bukan sekadar mengulang nama."
            Intent.FACTUAL_QUESTION -> "Gunakan pengetahuan lokal yang tersedia; jika tidak cukup, akui keterbatasannya."
            Intent.FOLLOW_UP -> "Hubungkan pertanyaan dengan konteks percakapan terbaru jika tersedia."
            Intent.UNCLEAR -> "Minta konteks tambahan sebelum memilih metode agar tidak menebak."
        }
        val steps = listOf(
            "Pahami tujuan pertanyaan dan jenis jawaban yang diminta.",
            "Pisahkan informasi penting dari detail yang tidak relevan.",
            "Pilih metode atau pengetahuan yang sesuai.",
            "Susun jawaban dan jelaskan alasan yang mendukungnya.",
            "Periksa konsistensi jawaban serta nyatakan batas kepastian bila diperlukan."
        )
        val confidence = when {
            intent == Intent.UNCLEAR -> 0.35
            clarification != null -> 0.25
            intent == Intent.FACTUAL_QUESTION || intent == Intent.DEFINITION -> 0.65
            else -> 0.85
        }
        return Analysis(intent, important, method, confidence, clarification, steps)
    }

    /** Pemeriksaan umum; bukan bukti bahwa fakta atau seluruh perhitungan pasti benar. */
    fun isAnswerSane(answer: String?): Boolean {
        if (answer.isNullOrBlank()) return false
        val normalized = answer.lowercase(Locale("id", "ID"))
        return !Regex("(?i)(?<![\\p{L}\\p{N}_])(?:nan|-?infinity)(?![\\p{L}\\p{N}_])").containsMatchIn(normalized)
    }

    private fun hasPhrase(text: String, phrase: String): Boolean =
        Regex("(^|\\s)" + Regex.escape(phrase) + "($|\\s)").containsMatchIn(text)

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace('’', '\'')
            .replace(Regex("[?!.:,;()\\[\\]{}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun unclear(question: String) = Analysis(
        Intent.UNCLEAR, emptyList(), "Minta pengguna memperjelas maksud pertanyaan.",
        0.0, question, listOf("Kenali maksud pertanyaan", "Minta informasi yang masih kurang")
    )
}
