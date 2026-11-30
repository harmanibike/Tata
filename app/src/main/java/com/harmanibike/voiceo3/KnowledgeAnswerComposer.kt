package com.harmanibike.voiceo3

/**
 * Combines only approved local knowledge entries.
 * This is evidence aggregation, not free-form factual generation.
 */
object KnowledgeAnswerComposer {
    fun compose(query: String, entries: List<KnowledgeEntry>): String? {
        if (query.isBlank() || entries.isEmpty()) return null
        val unique = entries
            .filter { it.question.isNotBlank() && it.answer.isNotBlank() }
            .distinctBy { normalize(it.answer) }
            .take(3)
        if (unique.isEmpty()) return null
        if (unique.size == 1) return unique.first().answer.trim()

        return buildString {
            append("Berdasarkan pengetahuan Tata yang sudah disetujui, berikut informasi yang relevan:\n")
            unique.forEachIndexed { index, entry ->
                append("\n")
                append(index + 1)
                append(". ")
                append(entry.question.trim())
                append("\n")
                append(entry.answer.trim())
                append("\n")
            }
            append("\nInformasi di atas berasal dari beberapa catatan pengetahuan lokal. Jika ada bagian yang belum sesuai, Anda dapat mengoreksinya melalui Learning Lab.")
        }
    }

    private fun normalize(value: String): String =
        value.lowercase(java.util.Locale("id", "ID"))
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}

/**
 * Curated facts shipped with the app so common questions can be answered offline.
 * This is deliberately a small, reviewed knowledge pack, not an unrestricted generator.
 */
object BuiltInKnowledge {
    private val entries = listOf(
        KnowledgeEntry(
            question = "Apakah semua percakapan otomatis menjadi pengetahuan?",
            keywords = listOf("percakapan", "obrolan", "otomatis", "menjadi", "pengetahuan", "disimpan", "menyimpan", "persetujuan", "izin", "learning lab"),
            answer = "Tidak. Percakapan tidak otomatis dijadikan pengetahuan. Pengguna harus menyetujui penyimpanan dan aktivasi pengetahuan melalui Learning Lab. Persetujuan untuk menyimpan atau mengaktifkan pengetahuan juga tidak otomatis memberi izin untuk kontribusi pelatihan model."
        ),
        KnowledgeEntry(
            question = "Apa fungsi freehub sepeda?",
            keywords = listOf("freehub", "hub belakang", "roda belakang", "ratchet", "pawl", "kaset", "sprocket", "mengayuh", "meluncur"),
            answer = "Freehub adalah mekanisme pada hub roda belakang yang menghubungkan kaset/sprocket dengan roda saat kita mengayuh, tetapi memungkinkan roda tetap berputar bebas ketika kita berhenti mengayuh. Mekanisme ratchet atau pawl di dalamnya juga biasanya menghasilkan suara klik saat roda meluncur. Singkatnya, freehub meneruskan tenaga kayuhan ke roda dan memungkinkan sepeda meluncur tanpa pedal terus berputar."
        ),
        KnowledgeEntry(
            question = "Apa perbedaan freehub dan freewheel?",
            keywords = listOf("freehub", "freewheel", "free wheel", "fungsi free wheel", "fungsi freewheel", "kaset", "ulir", "sprocket", "hub"),
            answer = "Freehub adalah mekanisme satu arah yang menyatu dengan hub belakang; sprocket kaset dipasang pada badan freehub. Freewheel adalah unit sprocket dan mekanisme ratchet yang menyatu dan dipasang dengan ulir pada hub. Keduanya memungkinkan roda meluncur saat pedal berhenti dikayuh, tetapi sistem pemasangan dan letak mekanismenya berbeda."
        ),
        KnowledgeEntry(
            question = "Apa fungsi derailleur sepeda?",
            keywords = listOf("derailleur", "oper gigi", "pindah gigi", "rantai", "sprocket", "gear"),
            answer = "Derailleur adalah mekanisme pemindah gigi pada sepeda. Derailleur menggeser rantai ke sprocket atau chainring lain agar rasio kayuhan berubah, sehingga pengendara dapat menyesuaikan kayuhan dengan kecepatan dan kondisi jalan."
        ),
        KnowledgeEntry(
            question = "Apa fungsi rantai sepeda?",
            keywords = listOf("rantai", "chain", "pedal", "crank", "sprocket", "tenaga"),
            answer = "Rantai sepeda meneruskan tenaga putaran dari crank dan chainring menuju sprocket belakang, sehingga roda belakang dapat digerakkan."
        ),
        KnowledgeEntry(
            question = "Apa fungsi crank sepeda?",
            keywords = listOf("crank", "engkol", "pedal", "chainring", "bottom bracket"),
            answer = "Crank atau engkol menghubungkan pedal dengan poros bottom bracket dan chainring. Saat pengendara menekan pedal, crank memutar chainring untuk meneruskan tenaga ke rantai."
        )
    )

    fun answer(query: String): String? =
        KnowledgeMatcher.rank(query, entries, 1).firstOrNull()?.entry?.answer
}
