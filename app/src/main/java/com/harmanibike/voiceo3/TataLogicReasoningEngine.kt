package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Mesin penalaran simbolik ringan untuk pola bahasa Indonesia.
 * Hasilnya memeriksa bentuk argumen, bukan memverifikasi fakta dunia nyata.
 */
internal class TataLogicReasoningEngine {
    fun analyze(raw: String): String? {
        val input = normalize(raw)
        if (input.isBlank()) return null

        val explicit = Regex("\\b(analisis logika|uji logika|tes logika|bedakan fakta dan fiksi|bedakan fiksi dan fakta|ini fakta atau fiksi|ini fiksi atau fakta|periksa penalaran|uji kesimpulan)\\b").containsMatchIn(input)
        val premise = input.replace(
            Regex("^(?:tolong )?(?:analisis logika|uji logika|tes logika|bedakan fakta dan fiksi|bedakan fiksi dan fakta|ini fakta atau fiksi|ini fiksi atau fakta|periksa penalaran|uji kesimpulan)\\s*[:,-]?\\s*"),
            ""
        ).trim()
        if (premise.isBlank() && explicit) return requestClaim()

        // Separate subjective opinions from factual claims; neither label alone proves truth.
        val opinion = Regex("^(?:menurut saya|menurut pendapat saya|opini saya|pendapat saya|saya suka|saya tidak suka) (.+)$")
            .matchEntire(premise)
        if (explicit && opinion != null) {
            return "Klasifikasi: OPINI/PENDAPAT. Kalimat ini menyampaikan penilaian atau preferensi subjektif ('${opinion.groupValues[1]}'), bukan fakta yang otomatis berlaku untuk semua orang. Jika ingin menguatkan alasannya, Tata dapat memisahkan alasan pribadi, kriteria penilaian, dan bukti yang bisa diperiksa."
        }

        val factualClaim = Regex("^(?:fakta bahwa|klaim faktual bahwa|klaim bahwa) (.+)$").matchEntire(premise)
        if (explicit && factualClaim != null) {
            return "Klasifikasi: KLAIM FAKTUAL. Kalimat ini menyatakan sesuatu yang pada prinsipnya dapat diperiksa dengan bukti. Label 'fakta' dari penutur belum membuktikan kebenarannya; perlu sumber tepercaya, waktu/konteks yang jelas, dan bukti yang relevan. Tata belum memverifikasi isi klaim hanya dari kalimat ini."
        }

        val hypothetical = Regex("\\b(jika|kalau|andaikan|misalkan|seandainya|anggap saja|bagaimana jika)\\b").containsMatchIn(premise)
        val fiction = Regex("\\b(dalam cerita|di dunia cerita|cerita fiksi|fiksi|fantasi|dongeng|khayalan|sihir|tokoh rekaan)\\b").containsMatchIn(premise)



        // Circular reasoning: the reason merely repeats the claim instead of adding support.
        val circularReasoning = Regex(
            "^(.+?) karena (?:memang )?\\1$"
        ).matchEntire(premise)
        if (circularReasoning != null) {
            return "Kemungkinan penalaran melingkar: alasan yang diberikan hanya mengulang klaim ('${circularReasoning.groupValues[1]}'), bukan bukti atau alasan independen. Agar kesimpulan kuat, berikan dasar yang berbeda dan dapat diperiksa."
        }

        // Detect weak appeals to popularity, authority, and reversed burden of proof.
        val popularity = Regex(
            "^(?:semua orang|banyak orang|mayoritas orang|kebanyakan orang) (?:percaya|mengatakan|menganggap) (?:bahwa )?(.+?),? (?:jadi|berarti|maka) (?:hal itu )?(?:benar|pasti benar)$"
        ).matchEntire(premise)
        if (popularity != null) {
            return "Kemungkinan sesat pikir bandwagon atau ikut mayoritas: banyak orang mempercayai '${popularity.groupValues[1]}' tidak dengan sendirinya membuktikan klaim itu benar. Periksa bukti langsung, metode pengujian, dan sumber independen. Pendapat mayoritas bisa menjadi petunjuk untuk diteliti, bukan pengganti bukti."
        }

        val authority = Regex(
            "^(.+?) (?:mengatakan|menyatakan|berkata|mengklaim) (?:bahwa )?(.+?),? (?:jadi|berarti|maka) (?:hal itu )?(?:pasti )?(?:benar|terbukti|paling baik|terbaik)$"
        ).matchEntire(premise)
        if (authority != null) {
            return "Kemungkinan sesat pikir banding kepada otoritas: pernyataan '${authority.groupValues[2]}' belum otomatis benar hanya karena diucapkan oleh '${authority.groupValues[1]}'. Periksa apakah orang tersebut ahli pada bidang yang tepat, apakah ada bukti yang dapat diuji, dan apakah sumber lain yang independen mendukungnya."
        }

        val burdenShift = Regex(
            "^(?:kalau kamu tidak bisa membuktikan|jika kamu tidak dapat membuktikan|tidak ada yang bisa membuktikan) (?:bahwa )?(.+?),? (?:berarti|maka|jadi) (?:hal itu )?(?:pasti )?(?:benar|tidak benar)$"
        ).matchEntire(premise)
        if (burdenShift != null) {
            return "Kemungkinan pembalikan beban pembuktian: ketidakmampuan seseorang membuktikan atau menyangkal '${burdenShift.groupValues[1]}' tidak otomatis membuat klaim itu benar atau salah. Pihak yang mengajukan klaim perlu menyertakan bukti yang relevan; kesimpulan sementara yang tepat bisa jadi 'belum terbukti'."
        }

        // Detect common informal fallacies without claiming to verify the underlying facts.
        val sampleToUniversal = Regex(
            "^(?:saya pernah melihat|saya melihat|saya kenal|saya bertemu|satu orang|seorang) (.+?),? (?:jadi|berarti|maka) (?:semua|seluruh|setiap) (.+)$"
        ).matchEntire(premise)
        if (sampleToUniversal != null) {
            return "Kemungkinan sesat pikir generalisasi tergesa-gesa: contoh yang terbatas ('${sampleToUniversal.groupValues[1]}') belum cukup untuk menyimpulkan sesuatu tentang seluruh kelompok ('${sampleToUniversal.groupValues[2]}'). Perlu sampel yang lebih banyak, beragam, dan representatif."
        }

        val stereotype = Regex(
            "^(?:karena )?(.+?) (?:berasal dari|termasuk|adalah) (.+?),? (?:pasti|tentu|sudah pasti) (.+)$"
        ).matchEntire(premise)
        if (stereotype != null && Regex("\\b(buruk|jahat|malas|bodoh|curang|tidak jujur|berbahaya|tidak mampu)\\b")
                .containsMatchIn(stereotype.groupValues[3])) {
            return "Kemungkinan prasangka atau generalisasi berdasarkan kelompok: keanggotaan atau asal seseorang tidak cukup untuk membuktikan sifat/perilaku pribadinya. Nilai klaim berdasarkan tindakan dan bukti individual yang relevan, bukan label kelompok."
        }

        val falseDilemma = Regex(
            "^(?:hanya ada dua pilihan|cuma ada dua pilihan|pilih salah satu):? (.+?) atau (.+)$"
        ).matchEntire(premise)
        val forcedBinary = Regex(
            "^(?:kalau|jika) (?:tidak )?(.+?) (?:maka|berarti) (?:harus )?(.+)$"
        ).matchEntire(premise)
        if (falseDilemma != null || (forcedBinary != null &&
                Regex("\\b(berarti hanya|tidak ada pilihan lain|satu satunya pilihan)\\b").containsMatchIn(premise))) {
            val options = falseDilemma?.let { "'${it.groupValues[1]}' atau '${it.groupValues[2]}'" } ?: "dua keadaan yang dipaksakan oleh kalimat"
            return "Kemungkinan sesat pikir dikotomi palsu: argumen membatasi keadaan menjadi $options seolah-olah tidak ada alternatif lain. Periksa apakah pilihan tambahan, jalan tengah, atau kondisi lain mungkin ada."
        }

        val contradiction = Regex("^(.+?) adalah (.+?) dan (.+?) bukan (.+?)$").matchEntire(premise)
        if (contradiction != null && contradiction.groupValues[1] == contradiction.groupValues[3] && contradiction.groupValues[2] == contradiction.groupValues[4]) {
            return "Ditemukan kontradiksi internal: subjek yang sama dinyatakan termasuk dan tidak termasuk kategori yang sama pada saat/konteks yang sama. Kedua klaim tidak dapat sekaligus benar dalam arti yang sama. Jika waktunya atau konteksnya berbeda, informasi itu perlu dijelaskan."
        }

        val dead = Regex("\\b(mati|meninggal|tewas)\\b").containsMatchIn(premise)
        val speaking = Regex("\\b(bicara|berbicara|ngomong|berkata|bersuara)\\b").containsMatchIn(premise)
        if (dead && speaking && !fiction) {
            val prefix = if (hypothetical) "Status premis: HIPOTESIS/PENGANDAIAN. " else ""
            return prefix + "Pemeriksaan: pernyataan ini bertentangan jika dimaksudkan secara harfiah di dunia nyata. Orang yang telah meninggal tidak dapat berbicara secara biologis. Namun, suara rekaman, pesan yang diputar, atau tokoh hantu dalam cerita bukan berarti tubuh orang yang meninggal sedang berbicara. Kesimpulan bergantung pada makna 'berbicara' yang dimaksud."
        }

        val animal = Regex("\\b(ayam|kucing|anjing|hewan)\\b").containsMatchIn(premise)
        val transformation = Regex("\\b(berubah|bertransformasi|menjadi|disulap)\\b").containsMatchIn(premise)
        val stone = Regex("\\b(batu|batuan|patung batu)\\b").containsMatchIn(premise)
        if (animal && transformation && stone) {
            val status = when { fiction -> "Klasifikasi: FIKSI/FANTASI. "; hypothetical -> "Klasifikasi: HIPOTESIS/PENGANDAIAN. "; else -> "" }
            return status + "Perubahan hewan menjadi batu bukan proses biologis yang dikenal di dunia nyata. Dalam fantasi, hal itu dapat diterima sebagai aturan cerita. Sebagai pengandaian, premis boleh diuji sementara, tetapi bukan bukti bahwa peristiwa itu benar-benar terjadi."
        }

        // Natural-language necessary/sufficient conditions.
        // "A hanya jika B" means A -> B; "A jika B" means B -> A.
        val onlyIf = Regex("^(.+?) hanya jika (.+?), (.+?), maka (.+)$").matchEntire(premise)
        if (onlyIf != null) {
            val a = onlyIf.groupValues[1].trim()
            val b = onlyIf.groupValues[2].trim()
            val second = onlyIf.groupValues[3].trim()
            val conclusion = onlyIf.groupValues[4].trim()
            return when {
                second == a && conclusion == b ->
                    "Penalaran valid (syarat perlu): '$a hanya jika $b' berarti jika '$a' terjadi, '$b' harus terpenuhi. Premis menyatakan '$a', sehingga '$b' mengikuti. Ini menguji bentuk argumen, bukan kebenaran faktual premis."
                second == "tidak $b" && conclusion == "tidak $a" ->
                    "Penalaran valid (modus tollens): jika '$a' hanya terjadi apabila '$b', dan '$b' tidak terpenuhi, maka '$a' tidak dapat terjadi dalam aturan yang diberikan. Validitas bergantung pada konsistensi istilah dan kebenaran aturan."
                second == b && conclusion == a ->
                    "Kesimpulan tidak valid: '$a hanya jika $b' tidak berarti setiap '$b' pasti menghasilkan '$a'. '$b' adalah syarat perlu, bukan otomatis syarat cukup."
                else ->
                    "Pola syarat perlu terdeteksi: '$a hanya jika $b' berarti '$b' diperlukan untuk '$a'. Premis kedua dan kesimpulan belum cukup cocok untuk dinilai; periksa arah implikasinya."
            }
        }

        // Parse the natural-language sufficient-condition form by comma-separated clauses.
        // This avoids a fragile whole-line regex when the antecedent/consequent contain spaces.
        val sufficientParts = premise.split(",").map { it.trim() }
        if (sufficientParts.size == 3 && sufficientParts[2].startsWith("maka ")) {
            val rule = Regex("^(.+?) jika (.+)$").matchEntire(sufficientParts[0])
            if (rule != null) {
                val result = rule.groupValues[1].trim()
                val condition = rule.groupValues[2].trim()
                val second = sufficientParts[1]
                val conclusion = sufficientParts[2].removePrefix("maka ").trim()
                when {
                    second == condition && conclusion == result ->
                        return "Penalaran valid (syarat cukup): '$result jika $condition' berarti '$condition' adalah kondisi yang cukup untuk menghasilkan '$result' menurut aturan. Jika kondisi terpenuhi, maka '$result' mengikuti aturan. Validitas ini bergantung pada kebenaran aturan dan premis."
                    second == result && conclusion == condition ->
                        return "Kesimpulan tidak valid (membenarkan akibat): '$result' terjadi belum membuktikan '$condition' sebagai satu-satunya penyebab. Hasil yang sama mungkin muncul karena penyebab lain."
                }
            }
        }

        val ifCondition = Regex("^(.+?) jika (.+?), (.+?), maka (.+)$").matchEntire(premise)
        if (ifCondition != null) {
            val result = ifCondition.groupValues[1].trim()
            val condition = ifCondition.groupValues[2].trim()
            val second = ifCondition.groupValues[3].trim()
            val conclusion = ifCondition.groupValues[4].trim()
            return when {
                second == condition && conclusion == result ->
                    "Penalaran valid (syarat cukup): '$result jika $condition' berarti '$condition' adalah kondisi yang cukup untuk menghasilkan '$result' menurut aturan. Jika kondisi terpenuhi, maka '$result' mengikuti aturan. Validitas ini bergantung pada kebenaran aturan dan premis."
                second == result && conclusion == condition ->
                    "Kesimpulan tidak valid (membenarkan akibat): '$result' terjadi belum membuktikan '$condition' sebagai satu-satunya penyebab. Hasil yang sama mungkin muncul karena penyebab lain."
                second == "tidak $condition" && conclusion == "tidak $result" ->
                    "Kesimpulan tidak valid (menyangkal syarat): tidak terpenuhinya '$condition' belum membuktikan '$result' tidak terjadi melalui cara lain."
                else ->
                    "Pola syarat cukup terdeteksi: '$condition' merupakan kondisi yang cukup untuk '$result' menurut aturan yang diberikan. Premis kedua dan kesimpulan belum cocok dengan pola yang dapat dipastikan."
            }
        }

        // Conditional reasoning: distinguish modus ponens from common invalid reversals.
        val conditional = Regex("^jika (.+?) maka (.+?), (.+?), maka (.+)$").matchEntire(premise)
        if (conditional != null) {
            val antecedent = conditional.groupValues[1].trim()
            val consequent = conditional.groupValues[2].trim()
            val secondPremise = conditional.groupValues[3].trim()
            val conclusion = conditional.groupValues[4].trim()
            val notAntecedent = secondPremise == "tidak $antecedent"
            val notConsequent = secondPremise == "tidak $consequent"
            val conclusionNegatesConsequent = conclusion == "tidak $consequent" ||
                conclusion == consequent.replaceFirst(" ", " tidak ")
            return when {
                secondPremise == antecedent && conclusion == consequent ->
                    "Penalaran valid (modus ponens): jika $antecedent maka $consequent; premis menyatakan '$antecedent'; jadi '$consequent' mengikuti aturan bersyarat. Validitas ini bergantung pada kebenaran aturan dan premis."
                secondPremise == consequent && conclusion == antecedent ->
                    "Kesimpulan tidak valid (membenarkan akibat): dari 'jika $antecedent maka $consequent' dan '$consequent' saja, belum tentu '$antecedent'. Akibat yang sama mungkin memiliki penyebab lain."
                notAntecedent && conclusionNegatesConsequent ->
                    "Kesimpulan tidak valid (menyangkal syarat): tidak terjadinya '$antecedent' belum membuktikan '$consequent' juga tidak terjadi. Akibat itu mungkin muncul melalui jalur lain."
                notConsequent && conclusion == "tidak $antecedent" ->
                    "Penalaran valid (modus tollens): jika $antecedent maka $consequent; ternyata bukan '$consequent'; maka '$antecedent' tidak terjadi, dengan asumsi aturan bersyarat berlaku dan istilahnya konsisten."
                else -> "Bentuk argumen bersyarat terdeteksi, tetapi hubungan premis kedua dan kesimpulannya belum cocok dengan pola yang dapat dipastikan. Tata tidak akan memaksakan kesimpulan; periksa kembali istilah dan arah hubungan 'jika ... maka ...'."
            }
        }

        // Multi-step categorical chain:
        // all A are B; all B are C; X is A; therefore X is C.
        val chainParts = premise.split(",").map { it.trim() }
        val makaIndex = chainParts.indexOfFirst { it.startsWith("maka ") }
        if (makaIndex >= 3 && makaIndex == chainParts.lastIndex) {
            val universal = chainParts.take(makaIndex).mapNotNull {
                Regex("^semua (.+?) adalah (.+)$").matchEntire(it)?.let { m -> m.groupValues[1] to m.groupValues[2] }
            }
            val individual = chainParts.take(makaIndex).mapNotNull {
                Regex("^(.+?) adalah (.+)$").matchEntire(it)?.let { m ->
                    if (it.startsWith("semua ")) null else m.groupValues[1] to m.groupValues[2]
                }
            }.lastOrNull()
            val conclusion = Regex("^maka (.+?) adalah (.+)$").matchEntire(chainParts.last())
            if (universal.size >= 2 && individual != null && conclusion != null &&
                individual.first == conclusion.groupValues[1]
            ) {
                val reachable = linkedSetOf(individual.second)
                var changed: Boolean
                do {
                    changed = false
                    universal.forEach { (from, to) ->
                        if (from in reachable && reachable.add(to)) changed = true
                    }
                } while (changed)
                val target = conclusion.groupValues[2]
                return if (target in reachable) {
                    "Kesimpulan valid secara bentuk melalui beberapa langkah: ${individual.first} termasuk ${individual.second}; hubungan kategori pada premis menghubungkan kategori tersebut hingga ${target}; maka kesimpulan mengikuti rangkaian premis. Ini hanya menguji konsistensi bentuk argumen, bukan membuktikan kebenaran faktual setiap premis."
                } else {
                    "Kesimpulan belum terbukti dari premis yang diberikan. Tata tidak menemukan jalur hubungan kategori dari ${individual.second} menuju ${target}. Diperlukan premis tambahan atau kesimpulan yang diperbaiki."
                }
            }
        }


        // Simple categorical syllogism.
        val syllogism = Regex("^semua (.+?) adalah (.+?), (.+?) adalah (.+?), maka (.+?) adalah (.+?)$").matchEntire(premise)
        if (syllogism != null && syllogism.groupValues[1] == syllogism.groupValues[4] && syllogism.groupValues[3] == syllogism.groupValues[5] && syllogism.groupValues[2] == syllogism.groupValues[6]) {
            return "Kesimpulan valid secara bentuk: semua ${syllogism.groupValues[1]} termasuk ${syllogism.groupValues[2]}; ${syllogism.groupValues[3]} termasuk ${syllogism.groupValues[1]}; maka ${syllogism.groupValues[3]} termasuk ${syllogism.groupValues[2]}. Kesimpulan mengikuti kedua premis. Namun, validitas bentuk tidak membuktikan bahwa premis awal benar di dunia nyata."
        }

        // Same syllogism shape, but terms do not connect: explain the missing link.
        if (syllogism != null) {
            return "Kesimpulan tidak otomatis mengikuti premis. Tata memeriksa apakah subjek dan kategori pada kedua premis tersambung; pada argumen ini ada istilah yang tidak cocok. Diperlukan premis penghubung atau kesimpulan yang diperbaiki."
        }

        // Synthesize several evidence items while treating strength labels as user-provided, not verified facts.
        val multiEvidence = Regex(
            "^klaim (.+?), bukti kuat (.+?), bukti lemah (.+?)(?:, bukti tambahan (.+))?$"
        ).matchEntire(premise)
        if (multiEvidence != null) {
            val claim = multiEvidence.groupValues[1]
            val stronger = multiEvidence.groupValues[2]
            val weaker = multiEvidence.groupValues[3]
            val additional = multiEvidence.groupValues[4].takeIf { it.isNotBlank() }
            val extraLine = additional?.let { "Bukti tambahan yang perlu diperiksa: $it.\\n" } ?: ""
            return "Sintesis beberapa bukti:\\n" +
                "Klaim yang dinilai: $claim.\\n" +
                "Bukti yang disebut kuat (label dari pengguna): $stronger.\\n" +
                "Bukti yang disebut lemah (label dari pengguna): $weaker.\\n" +
                extraLine +
                "Hubungan antar-bukti: kedua kelompok bukti perlu dinilai bersama; bukti yang disebut kuat tidak otomatis menghapus bukti yang berlawanan, dan bukti lemah tidak otomatis tidak berguna.\\n" +
                "Kesimpulan sementara: BELUM DAPAT DIPASTIKAN hanya dari label tersebut. Periksa sumber asli, relevansi terhadap klaim, metode, waktu, independensi, dan apakah bukti dapat diuji ulang. Cari bukti pembeda sebelum memilih kesimpulan. Tata belum memverifikasi isi bukti atau label kekuatannya."
        }

        // Assess only explicitly described source characteristics; do not imply independent fact-checking.
        val sourceAssessment = Regex(
            "^klaim (.+?), sumber (.+?), bukti (.+)$"
        ).matchEntire(premise)
        if (sourceAssessment != null) {
            val claim = sourceAssessment.groupValues[1]
            val source = sourceAssessment.groupValues[2]
            val evidence = sourceAssessment.groupValues[3]
            val sourceQuality = when {
                Regex("\\b(tidak terkait|tidak relevan|di luar topik)\\b").containsMatchIn(source) ||
                    Regex("\\b(tidak terkait|tidak relevan)\\b").containsMatchIn(evidence) ->
                    "TIDAK RELEVAN berdasarkan keterangan yang diberikan. Sumber atau bukti dinyatakan tidak berkaitan langsung dengan klaim."
                Regex("\\b(pesan berantai|blog anonim|akun anonim|katanya|rumor|tanpa sumber|tidak jelas sumbernya)\\b").containsMatchIn(source) ->
                    "LEMAH untuk dijadikan dasar tunggal. Identitas, metode, dan asal informasinya belum jelas."
                Regex("\\b(dokumen resmi|laporan resmi|data primer|penelitian ilmiah|jurnal ilmiah|tinjauan sistematis|hasil pengukuran langsung)\\b").containsMatchIn(source) ->
                    "BERPOTENSI LEBIH KUAT sebagai sumber, jika autentik, relevan, mutakhir, dan metodenya dapat diperiksa."
                else ->
                    "BELUM CUKUP untuk menilai kualitas sumber. Identitas penerbit, keahlian, metode, tanggal, dan bukti pendukung perlu diperiksa."
            }
            return "Penilaian awal kualitas sumber:\\n" +
                "Klaim yang diperiksa: $claim.\\n" +
                "Sumber yang disebutkan: $source.\\n" +
                "Bukti yang disebutkan: $evidence.\\n" +
                "Kategori sementara: $sourceQuality\\n" +
                "Catatan: kategori ini hanya berdasarkan deskripsi dalam pertanyaan, bukan pemeriksaan keaslian atau verifikasi isi sumber. Cocokkan dengan sumber asli dan sumber independen."
        }

        // Keep supporting and counter-evidence separate; conflicting evidence means the claim needs review.
        val conflictingEvidence = Regex(
            "^(.+?), bukti pendukung (.+?) mendukung (.+?), tetapi bukti penyangkal (.+?) melemahkan (.+)$"
        ).matchEntire(premise)
        if (conflictingEvidence != null) {
            val issue = conflictingEvidence.groupValues[1]
            val support = conflictingEvidence.groupValues[2]
            val claim = conflictingEvidence.groupValues[3]
            val counter = conflictingEvidence.groupValues[4]
            val alternative = conflictingEvidence.groupValues[5]
            return "Pemeriksaan bukti yang bertentangan:\n" +
                "Masalah/klaim: $issue — $claim.\n" +
                "Bukti pendukung yang disebutkan: $support.\n" +
                "Bukti yang melemahkan klaim: $counter.\n" +
                "Penjelasan pembanding: $alternative.\n" +
                "Kesimpulan sementara: bukti yang disebutkan belum searah. Jangan memilih satu kesimpulan dahulu. Periksa keandalan, waktu, konteks, dan sumber setiap bukti; cari apakah keduanya dapat dijelaskan bersama atau apakah salah satunya lebih kuat. Tata belum memverifikasi bukti tersebut."
        }

        // Compare hypotheses when the user explicitly describes evidence.
        // This reports the stated support; it does not independently verify the evidence.
        val evidenceComparison = Regex(
            "^(.+?), bukti (.+?) lebih mendukung (.+?) daripada (.+)$"
        ).matchEntire(premise)
        if (evidenceComparison != null) {
            val observation = evidenceComparison.groupValues[1]
            val evidence = evidenceComparison.groupValues[2]
            val stronger = evidenceComparison.groupValues[3]
            val alternative = evidenceComparison.groupValues[4]
            return "Perbandingan bukti:\\n" +
                "Pengamatan/masalah: $observation.\\n" +
                "Bukti yang disebutkan: $evidence.\\n" +
                "Hipotesis yang sementara lebih didukung: $stronger.\\n" +
                "Hipotesis pembanding: $alternative.\\n" +
                "Batas penilaian: Tata baru mencatat hubungan dukungan yang dinyatakan dalam pertanyaan; Tata belum memverifikasi bukti tersebut atau memastikan hipotesis pertama benar. Periksa keandalan sumber, kemungkinan penjelasan lain, dan apakah bukti yang sama juga cocok dengan hipotesis pembanding."
        }

        // Compare competing explanations without pretending the engine can choose
        // a winner when the input does not provide discriminating evidence.
        val competing = Regex(
            "^(.+?) (?:bisa terjadi karena|bisa karena|mungkin karena|kemungkinan karena|dapat disebabkan oleh|bisa disebabkan oleh) (.+?) atau (.+)$"
        ).matchEntire(premise)
        if (competing != null) {
            val observation = competing.groupValues[1]
            val first = competing.groupValues[2]
            val second = competing.groupValues[3]
            return "Ada setidaknya dua penjelasan yang perlu dibandingkan untuk '$observation': (1) $first; (2) $second. Dari kalimat ini saja Tata belum dapat menentukan mana yang benar. Cari bukti pembeda yang relevan—misalnya catatan waktu, kondisi sekitar, pengamatan langsung, atau sumber independen—lalu periksa apakah bukti itu lebih sesuai dengan salah satu penjelasan. Kemungkinan lain juga masih dapat ada."
        }

        // Check explicit causal wording before the generic observation-to-conclusion pattern.
        // This prevents a valid causal discussion from being swallowed as a generic inference.
        val causal = Regex("\\b(karena|disebabkan oleh|akibat)\\b").containsMatchIn(premise)
        if (causal && Regex("\\b(pasti|tentu|maka)\\b").containsMatchIn(premise)) {
            return "Pemeriksaan sebab-akibat: kata 'karena' atau 'akibat' menunjukkan dugaan hubungan sebab. Namun, urutan kejadian atau dua hal yang muncul bersamaan belum cukup membuktikan sebab-akibat. Perlu bukti mekanisme, pembanding, dan kemungkinan penyebab lain sebelum menyimpulkan 'pasti'."
        }

        // Flag a common hidden assumption in observation-to-conclusion arguments.
        val observationInference = Regex("^(.+?), (?:berarti|jadi|maka|pasti|tentu) (.+)$").matchEntire(premise)
        if (explicit && observationInference != null) {
            val observation = observationInference.groupValues[1]
            val conclusion = observationInference.groupValues[2]
            val umbrellaExample = Regex("\\b(payung|jas hujan)\\b").containsMatchIn(observation) &&
                Regex("\\b(hujan|sedang hujan)\\b").containsMatchIn(conclusion)
            val hiddenAssumption = if (umbrellaExample) {
                "orang memakai payung atau jas hujan hanya ketika hujan; padahal payung juga dapat dipakai untuk melindungi diri dari matahari atau alasan lain"
            } else {
                "pengamatan '$observation' hanya dapat terjadi jika kesimpulan '$conclusion' benar; hubungan itu belum dibuktikan"
            }
            return "Penguraian argumen:\n" +
                "Premis/pengamatan: $observation.\n" +
                "Asumsi tersembunyi: $hiddenAssumption.\n" +
                "Bukti tersedia: kalimat belum memberikan bukti pembeda atau premis penghubung yang cukup.\n" +
                "Kesimpulan sementara: '$conclusion' belum pasti dan belum dapat dipastikan dari pengamatan saja. Periksa kemungkinan penjelasan lain atau tambahkan bukti yang relevan."
        }

        if (fiction) return "Klasifikasi: FIKSI/FANTASI. Pernyataan ditempatkan dalam dunia rekaan. Penilaiannya mengikuti aturan cerita dan tidak otomatis menjadi fakta dunia nyata."
        if (hypothetical) return "Klasifikasi: HIPOTESIS/PENGANDAIAN. Kondisi ini sedang diminta untuk dibayangkan atau diuji, bukan dinyatakan sebagai kejadian nyata. Premis diterima sementara untuk penalaran; kebenaran faktualnya perlu bukti terpisah."
        if (explicit) return requestClaim()
        return null
    }

    private fun requestClaim() =
        "Kirimkan klaim atau rangkaian premis yang ingin diuji. Tata akan memeriksa konsistensi, asumsi, hubungan sebab-akibat, dan apakah kesimpulan benar-benar mengikuti premis."

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[.!?;]"), ",")
            .replace(Regex("[^\\p{L}\\p{N}, ]"), " ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s*,\\s*"), ", ")
            .trim().trim(',')
}
