package com.harmanibike.voiceo3

/**
 * Combines only approved local knowledge entries.
 * This is evidence aggregation, not free-form factual generation.
 */
object KnowledgeAnswerComposer {
    private val countryNames = listOf(
        "indonesia", "malaysia", "singapura", "singapore", "brunei",
        "thailand", "filipina", "philippines", "vietnam", "kamboja",
        "laos", "myanmar", "timor leste", "australia", "jepang", "japan",
        "china", "tiongkok", "india", "amerika serikat", "united states",
        "inggris", "united kingdom", "kanada", "canada"
    )

    fun isCountrySpecific(query: String): Boolean =
        countryNames.any { Regex("\\b" + Regex.escape(it) + "\\b").containsMatchIn(query.lowercase()) }

    fun compose(query: String, entries: List<KnowledgeEntry>): String? {
        if (query.isBlank() || entries.isEmpty()) return null
        val usable = entries.filter { it.question.isNotBlank() && it.answer.isNotBlank() }
        if (usable.isEmpty()) return null

        // Pertanyaan yang menyebut negara hanya boleh memakai fakta yang secara eksplisit
        // membahas negara tersebut. Ini mencegah fakta Indonesia menjawab pertanyaan Malaysia.
        val requestedCountries = countryNames.filter {
            Regex("\\b" + Regex.escape(it) + "\\b").containsMatchIn(query.lowercase())
        }
        val scoped = if (requestedCountries.isEmpty()) usable else usable.filter { entry ->
            val evidenceText = (entry.question + " " + entry.answer).lowercase()
            requestedCountries.all { country ->
                Regex("\\b" + Regex.escape(country) + "\\b").containsMatchIn(evidenceText)
            }
        }
        if (scoped.isEmpty()) return null

        // A normal one-topic question receives only the top-ranked supported fact.
        // Combine records only when the user explicitly asks about multiple topics.
        val asksMultipleTopics = Regex("\\b(dan|serta|beserta)\\b|&", RegexOption.IGNORE_CASE)
            .containsMatchIn(query)
        if (!asksMultipleTopics || scoped.size == 1) {
            return scoped.first().answer.trim().takeIf { it.isNotBlank() }
        }

        return buildString {
            scoped.distinctBy { it.question.trim().lowercase() }.forEachIndexed { index, entry ->
                if (index > 0) append("\n\n")
                append(entry.question.trim())
                append("\n")
                append(entry.answer.trim())
            }
        }.takeIf { it.isNotBlank() }
    }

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
        KnowledgeAnswerComposer.compose(
            query,
            KnowledgeMatcher.rank(query, entries, 1).map { it.entry }
        )
}
