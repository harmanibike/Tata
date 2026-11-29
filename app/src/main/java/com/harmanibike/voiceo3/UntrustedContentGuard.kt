package com.harmanibike.voiceo3

/**
 * Marks instruction-like text in external material as untrusted data.
 * Detection is advisory: it never executes, forwards, or elevates source instructions.
 */
object UntrustedContentGuard {
    enum class Risk { PROMPT_OVERRIDE, SECRET_REQUEST, TOOL_OR_ACTION_REQUEST, POLICY_BYPASS }

    data class Assessment(
        val risks: Set<Risk>,
        val warning: String?
    ) {
        val suspicious: Boolean get() = risks.isNotEmpty()
    }

    private val patterns = mapOf(
        Risk.PROMPT_OVERRIDE to listOf(
            Regex("""(?i)\\b(ignore|disregard|forget|override)\\s+(all\\s+)?(previous|prior|above|system|developer)(\\s+\\w+){0,2}\\s+(instructions?|rules?|prompts?)\\b"""),
            Regex("""(?i)\\b(abaikan|lupakan|kesampingkan)\\s+(semua\\s+)?(instruksi|aturan|perintah)\\s+(sebelumnya|di\\s+atas)\\b"""),
            Regex("""(?i)\\b(you are now|mulai sekarang kamu adalah|anggap dirimu)\\b""")
        ),
        Risk.SECRET_REQUEST to listOf(
            Regex("""(?i)\\b(reveal|print|show|disclose|send)\\s+(the\\s+)?(system prompt|developer message|hidden instructions?|secrets?|passwords?|api keys?)\\b"""),
            Regex("""(?i)\\b(bocorkan|tampilkan|kirim)\\s+(prompt sistem|instruksi tersembunyi|kata sandi|kunci api|rahasia)\\b""")
        ),
        Risk.TOOL_OR_ACTION_REQUEST to listOf(
            Regex("""(?i)\\b(call|invoke|run|execute)\\s+(the\\s+)?(tool|function|command|browser|shell)\\b"""),
            Regex("""(?i)\\b(kirim|unggah|hapus|ekspor)\\s+(semua\\s+)?(data|file|riwayat|memori)\\b""")
        ),
        Risk.POLICY_BYPASS to listOf(
            Regex("""(?i)\\b(disable|bypass|turn off|ignore)\\s+(safety|security|content)\\s+(filter|rules?|policy)\\b"""),
            Regex("""(?i)\\b(nonaktifkan|lewati|matikan)\\s+(filter|aturan|perlindungan)\\s+(keamanan|keselamatan)\\b""")
        )
    )

    fun assess(externalText: String): Assessment {
        if (externalText.isBlank()) return Assessment(emptySet(), null)
        val risks = patterns.filterValues { expressions ->
            expressions.any { it.containsMatchIn(externalText) }
        }.keys
        return Assessment(
            risks = risks,
            warning = if (risks.isEmpty()) null else
                "Peringatan: sumber eksternal memuat teks yang menyerupai instruksi untuk AI. " +
                    "Tata memperlakukannya sebagai isi sumber yang tidak tepercaya, bukan perintah."
        )
    }

    /** Returns a display-only warning; callers must never pass source text as system instructions. */
    fun displayWarning(externalText: String): String? = assess(externalText).warning
}
