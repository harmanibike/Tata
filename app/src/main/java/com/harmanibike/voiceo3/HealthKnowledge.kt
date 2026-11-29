package com.harmanibike.voiceo3

/**
 * Curated, conservative health education shipped offline with Tata.
 * This pack is informational only: it does not diagnose, prescribe, or replace clinicians.
 */
object HealthKnowledge {
    private val emergencyTerms = listOf(
        "sesak napas", "sulit bernapas", "napas terengah", "nyeri dada",
        "bibir membiru", "bibir kebiruan", "kejang", "tidak sadar",
        "sulit dibangunkan", "penurunan kesadaran", "perdarahan hebat",
        "muntah terus menerus", "tangan dingin", "pucat dan berkeringat"
    )

    private val entries = listOf(
        KnowledgeEntry(
            question = "Apa itu influenza dan bagaimana penularannya?",
            keywords = listOf("influenza", "flu", "virus", "batuk", "pilek", "demam", "penularan"),
            answer = "Influenza atau flu adalah infeksi saluran pernapasan yang disebabkan oleh virus influenza. Gejalanya dapat berupa demam, batuk, pilek, nyeri tenggorokan, sakit kepala, nyeri otot, dan lemas. Penularan dapat terjadi melalui percikan pernapasan dan kontak dengan permukaan yang terkontaminasi lalu menyentuh wajah. Informasi ini bersifat umum; gejala saja tidak cukup untuk memastikan diagnosis."
        ),
        KnowledgeEntry(
            question = "Apakah antibiotik bisa menyembuhkan influenza?",
            keywords = listOf("antibiotik", "influenza", "flu", "virus", "bakteri", "obat"),
            answer = "Antibiotik tidak membunuh virus influenza karena antibiotik digunakan untuk infeksi bakteri, bukan infeksi virus. Jangan menggunakan antibiotik tanpa penilaian tenaga medis. Dokter dapat menilai apakah ada infeksi bakteri tambahan atau kondisi lain yang membutuhkan penanganan."
        ),
        KnowledgeEntry(
            question = "Bagaimana mencegah penularan flu dan infeksi pernapasan?",
            keywords = listOf("mencegah", "pencegahan", "flu", "influenza", "infeksi", "pernapasan", "cuci tangan", "masker", "batuk"),
            answer = "Untuk membantu mengurangi penularan infeksi pernapasan: cuci tangan dengan sabun secara rutin, terapkan etika batuk dan bersin, gunakan masker ketika sedang bergejala atau sesuai risiko, dan kurangi kontak dekat dengan orang lain saat sakit. Vaksinasi influenza dapat mengurangi risiko sakit berat, tetapi tidak menjamin seseorang sepenuhnya terhindar dari infeksi."
        ),
        KnowledgeEntry(
            question = "Apa tanda bahaya saat mengalami demam atau flu?",
            keywords = listOf("tanda bahaya", "demam", "flu", "influenza", "sesak", "nyeri dada", "kejang", "dehidrasi", "lemas"),
            answer = "Segera cari pertolongan medis jika demam atau gejala flu disertai sesak atau napas cepat, nyeri dada, bibir kebiruan, kejang, sangat lemas atau sulit dibangunkan, tanda dehidrasi berat, atau kondisi memburuk. Pada bayi, lansia, ibu hamil, dan orang dengan penyakit kronis, sebaiknya lebih cepat berkonsultasi dengan tenaga kesehatan."
        ),
        KnowledgeEntry(
            question = "Apa tanda bahaya demam berdarah dengue?",
            keywords = listOf("demam berdarah", "dbd", "dengue", "demam", "perdarahan", "muntah", "nyeri perut", "tanda bahaya"),
            answer = "Pada dugaan dengue, tanda bahaya yang memerlukan pemeriksaan segera antara lain perdarahan dari hidung atau gusi, muntah terus-menerus, nyeri perut, lesu atau gelisah, napas terengah-engah, urin sangat berkurang, tampak pucat, banyak berkeringat, atau tangan terasa dingin. Tanda bahaya dapat muncul meskipun demam mulai turun. Tata tidak dapat memastikan DBD; segera periksa ke fasilitas kesehatan bila ada tanda tersebut."
        ),
        KnowledgeEntry(
            question = "Mengapa cuci tangan penting untuk kesehatan?",
            keywords = listOf("cuci tangan", "sabun", "kebersihan", "kuman", "virus", "bakteri", "kesehatan"),
            answer = "Mencuci tangan dengan sabun dan air mengalir membantu mengangkat kotoran dan mikroorganisme sehingga mengurangi risiko penularan penyakit. Biasakan mencuci tangan sebelum makan atau menyiapkan makanan, setelah dari toilet, setelah batuk atau bersin, dan ketika tangan terlihat kotor."
        )
    )

    fun answer(query: String): String? {
        val normalized = query.lowercase(java.util.Locale("id", "ID"))
        if (emergencyTerms.any(normalized::contains)) {
            return "Gejala yang Anda sebutkan dapat menandakan keadaan darurat. Segera hubungi layanan darurat setempat atau pergi ke IGD/fasilitas kesehatan terdekat sekarang. Jangan menunda untuk menunggu jawaban dari Tata. Saya tidak dapat menentukan penyebabnya melalui chat."
        }
        val answer = KnowledgeMatcher.rank(query, entries, 1).firstOrNull()?.entry?.answer
            ?: return null
        return "$answer\n\nCatatan: ini informasi kesehatan umum, bukan diagnosis atau pengganti konsultasi tenaga kesehatan."
    }
}
