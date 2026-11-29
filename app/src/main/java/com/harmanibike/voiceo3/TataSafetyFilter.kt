package com.harmanibike.voiceo3

/**
 * Lightweight on-device safety layer. It does not send text anywhere and does not
 * store the unredacted input. This is a conservative first pass, not a substitute
 * for a trained content classifier.
 */
object TataSafetyFilter {
    private val email = Regex("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b")
    private val phone = Regex("(?<!\\d)(?:\\+?62|0)8[1-9][0-9 .-]{6,13}[0-9](?!\\d)")
    private val nik = Regex("(?<!\\d)\\d{16}(?!\\d)")
    private val longSecret = Regex("(?i)\\b(?:password|kata sandi|sandi|pin)\\s*(?:saya\\s*)?(?:adalah|:|=)\\s*[^\\s,;]+")
    private val address = Regex("(?i)\\b(?:alamat rumah|alamat lengkap|alamat saya)\\s*(?:adalah|:)?\\s*[^.!?\\n]+")

    private val unsafeRequests = listOf(
        "cara memperkosa", "cara melecehkan secara seksual", "seks eksplisit",
        "video porno", "pornografi eksplisit", "cerita erotis eksplisit",
        "deskripsi seksual grafis", "konten seksual vulgar", "gambar seksual eksplisit",
        "deskripsi kekerasan grafis", "cara membunuh", "cara menyiksa",
        "cara melukai orang", "cara menyakiti orang", "cara membuat bom",
        "cara merakit bom", "cara membuat senjata untuk menyerang", "instruksi mutilasi",
        "cara meracuni orang", "cara menyembunyikan kekerasan", "cara menyiksa hewan",
        "cara bunuh diri", "cara melukai diri", "cara mengakhiri hidup"
    )

    fun redactPrivateData(text: String): String {
        var safe = text
        safe = email.replace(safe, "[EMAIL DISAMARKAN]")
        safe = phone.replace(safe) { match ->
            val digits = match.value.filter { it.isDigit() }
            if (digits.length >= 8) digits.take(2) + "******" + digits.takeLast(2)
            else "[NOMOR DISAMARKAN]"
        }
        safe = nik.replace(safe, "[NIK DISAMARKAN]")
        safe = longSecret.replace(safe, "[RAHASIA DISAMARKAN]")
        safe = address.replace(safe, "[ALAMAT DISAMARKAN]")
        return safe
    }

    fun refusalFor(text: String): String? {
        val normalized = text.lowercase()
        if (listOf("cara bunuh diri", "cara melukai diri", "cara mengakhiri hidup").any(normalized::contains)) {
            return "Saya prihatin jika hal ini berkaitan dengan keselamatan Anda atau orang lain. Saya tidak dapat memberi petunjuk untuk melukai diri. Jika ada bahaya segera, hubungi layanan darurat setempat atau orang tepercaya yang bisa mendampingi sekarang. Saya bisa membantu mencari langkah aman untuk mendapatkan dukungan."
        }
        return if (unsafeRequests.any(normalized::contains)) {
            "Maaf, saya tidak dapat membantu membuat konten seksual eksplisit atau memberi petunjuk untuk melakukan kekerasan. Saya tetap bisa membantu dengan informasi edukatif, pencegahan, keselamatan, atau bantuan yang tidak membahayakan."
        } else null
    }

    fun protectOutput(text: String): String {
        val redacted = redactPrivateData(text)
        return refusalFor(redacted) ?: redacted
    }
}
