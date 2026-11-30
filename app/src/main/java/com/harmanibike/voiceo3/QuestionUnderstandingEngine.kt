package com.harmanibike.voiceo3

/**
 * Lapisan pemahaman pertanyaan sebelum mesin domain dijalankan.
 * Klasifikasi heuristik lokal; bukan pemahaman bahasa universal dan tidak menyimpan fakta.
 */
internal class QuestionUnderstandingEngine {
    enum class Intent {
        CALCULATION, FRACTION, PERCENTAGE, EQUATION, GEOMETRY, NUMBER_THEORY,
        UNIT_CONVERSION, STORY_PROBLEM, FACTUAL_QUESTION, COMPARISON, PLANNING,
        FOLLOW_UP, UNCLEAR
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
        val text = rawText.trim().lowercase()
        if (text.isBlank()) return unclear("Pertanyaannya belum tertulis. Apa yang ingin kamu tanyakan?")

        val numbers = Regex("-?\\d+(?:[.,]\\d+)?").findAll(text).map { it.value }.toList()
        val units = listOf("mm", "cm", "meter", "km", "mg", "gram", "kg", "ml", "liter",
            "detik", "menit", "jam", "hari", "derajat", "°")
            .filter { Regex("(?<![a-z])${Regex.escape(it)}(?![a-z])").containsMatchIn(text) }
        val cues = listOf("tambah", "ditambah", "kurang", "dikurangi", "kali", "dikali",
            "bagi", "dibagi", "persen", "pecahan", "perbandingan", "fpb", "kpk",
            "luas", "keliling", "volume", "akar", "pangkat", "persamaan",
            "jika", "kalau", "karena", "sebab", "akibat").filter { text.contains(it) }
        val important = (numbers + units + cues).distinct()

        val intent = when {
            Regex("\\b(fp[b]?|kpk)\\b").containsMatchIn(text) -> Intent.NUMBER_THEORY
            text.contains("persen") || text.contains("%") -> Intent.PERCENTAGE
            text.contains("pecahan") || Regex("\\d+\\s*/\\s*\\d+").containsMatchIn(text) -> Intent.FRACTION
            text.contains("persamaan") || Regex("\\b[a-z]\\s*[+*/=-]").containsMatchIn(text) -> Intent.EQUATION
            listOf("luas", "keliling", "volume", "luas permukaan").any { text.contains(it) } -> Intent.GEOMETRY
            listOf("konversi", "ubah", "menjadi", "ke meter", "ke kilogram").any { text.contains(it) } && units.isNotEmpty() -> Intent.UNIT_CONVERSION
            Regex("""\d\s*[+*/x×÷-]\s*\d""").containsMatchIn(text) -> Intent.CALCULATION
            numbers.size >= 2 && listOf("berapa", "hitung", "hasil", "tambah", "kurang", "kali", "bagi").any { text.contains(it) } -> Intent.CALCULATION
            listOf("bandingkan", "perbedaan", "lebih baik", "vs ").any { text.contains(it) } -> Intent.COMPARISON
            listOf("buatkan rencana", "susun jadwal", "rencanakan").any { text.contains(it) } -> Intent.PLANNING
            listOf("contohnya", "jelaskan lagi", "lanjutkan", "maksudnya").any { text.startsWith(it) } -> Intent.FOLLOW_UP
            numbers.size >= 2 && listOf("membeli", "memiliki", "dibagikan", "tersisa", "masing-masing").any { text.contains(it) } -> Intent.STORY_PROBLEM
            listOf("apa itu", "siapa", "kapan", "di mana", "mengapa", "kenapa", "jelaskan").any { text.startsWith(it) } -> Intent.FACTUAL_QUESTION
            else -> Intent.UNCLEAR
        }

        val clarification = when {
            intent == Intent.FOLLOW_UP -> "Aku belum yakin topik yang kamu maksud. Bisa sebutkan kembali topiknya?"
            intent == Intent.UNCLEAR && text.length < 12 -> "Aku belum memahami maksud pertanyaan itu. Bisa jelaskan sedikit lebih lengkap?"
            intent == Intent.COMPARISON && Regex("\\b(bandingkan|vs)\\b").containsMatchIn(text) &&
                listOf(" dan ", " dengan ", " vs ").none { text.contains(it) } ->
                "Apa dua hal yang ingin kamu bandingkan?"
            else -> null
        }
        val method = when (intent) {
            Intent.CALCULATION -> "Kenali operator dan urutan operasi, hitung, lalu periksa hasil."
            Intent.FRACTION -> "Identifikasi pembilang dan penyebut, samakan atau sederhanakan sesuai operasi."
            Intent.PERCENTAGE -> "Tentukan nilai dasar dan persentase, ubah persen menjadi per seratus, lalu hitung."
            Intent.EQUATION -> "Sederhanakan kedua ruas dan gunakan operasi yang sama untuk mengisolasi variabel."
            Intent.GEOMETRY -> "Kenali bangun dan ukuran yang diketahui, pilih rumus, lalu periksa satuan."
            Intent.NUMBER_THEORY -> "Tentukan apakah yang dicari FPB atau KPK, lalu gunakan faktorisasi atau algoritma Euclid."
            Intent.UNIT_CONVERSION -> "Pastikan dimensi satuan sama, ubah melalui satuan dasar, lalu konversikan."
            Intent.STORY_PROBLEM -> "Ambil data yang relevan, susun hubungan antar kejadian, lalu hitung bertahap."
            Intent.COMPARISON -> "Tetapkan objek dan kriteria yang sama sebelum membandingkan."
            Intent.PLANNING -> "Tentukan tujuan, batasan, urutan tindakan, dan hasil yang diharapkan."
            Intent.FACTUAL_QUESTION -> "Gunakan pengetahuan lokal yang tersedia; jika tidak cukup, akui keterbatasannya."
            Intent.FOLLOW_UP -> "Hubungkan pertanyaan dengan konteks percakapan terbaru jika tersedia."
            Intent.UNCLEAR -> "Minta konteks tambahan sebelum memilih metode agar tidak menebak."
        }
        val steps = listOf("Pahami tujuan pertanyaan dan jenis jawaban yang diminta.",
            "Pisahkan data penting dari kata atau angka yang tidak relevan.",
            "Pilih metode yang sesuai dengan jenis masalah.",
            "Jelaskan alasan dan langkah yang digunakan.",
            "Periksa kembali hasil terhadap data dan satuan awal.")
        val confidence = when {
            intent == Intent.UNCLEAR -> 0.35
            clarification != null -> 0.25
            intent == Intent.FACTUAL_QUESTION -> 0.65
            else -> 0.85
        }
        return Analysis(intent, important, method, confidence, clarification, steps)
    }

    /** Pemeriksaan umum; bukan bukti bahwa fakta atau seluruh perhitungan pasti benar. */
    fun isAnswerSane(answer: String?): Boolean {
        if (answer.isNullOrBlank()) return false
        val normalized = answer.lowercase()
        return !Regex("(?i)(?<![\\p{L}\\p{N}_])(?:nan|-?infinity)(?![\\p{L}\\p{N}_])").containsMatchIn(normalized)
    }

    private fun unclear(question: String) = Analysis(Intent.UNCLEAR, emptyList(),
        "Minta pengguna memperjelas maksud pertanyaan.", 0.0, question,
        listOf("Kenali maksud pertanyaan", "Minta informasi yang masih kurang"))
}
