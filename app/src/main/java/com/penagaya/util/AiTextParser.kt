package com.penagaya.util

/**
 * Memisahkan jawaban AI (Gemini dll.) menjadi Judul + Isi catatan dan membersihkan sisa format.
 *
 * - Kalimat basa-basi pembuka ("Tentu, berikut naskahnya:") dibuang.
 * - Baris pertama yang pendek menjadi judul (label "Judul:", tanda #, ** dan kutip dibuang).
 * - Format di isi disesuaikan dengan catatan Penagaya (lihat [cleanLine]).
 */
object AiTextParser {

    data class Result(val title: String, val body: String)

    private const val MAX_TITLE_LENGTH = 140

    private val preamble = Regex(
        """^(tentu|baik|siap|berikut|oke|ok|tentu saja|dengan senang hati)\b[^\n]{0,160}[:.!]\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val titleLabel = Regex("""^(judul|title|topik)\s*[:：-]\s*""", RegexOption.IGNORE_CASE)
    private val heading = Regex("""^\s{0,3}#{1,6}\s*""")
    private val bold = Regex("""(\*\*|__)(.+?)\1""")
    private val italic = Regex("""(?<![\p{L}\p{N}*])\*(?!\s)([^*\n]+?)(?<!\s)\*(?![\p{L}\p{N}*])""")
    private val rule = Regex("""^\s*([-*_]\s*){3,}$""")
    private val bullet = Regex("""^(\s*)[*\-+]\s+""")

    /** True bila teks layak dianggap hasil AI (cukup panjang, lebih dari satu baris). */
    fun looksLikeAiResult(text: String?): Boolean {
        val t = text?.trim().orEmpty()
        return t.length >= 200 && t.count { it == '\n' } >= 2
    }

    /**
     * Rapikan satu baris isi. Catatan Penagaya mendukung **tebal** dan _miring_, jadi format itu
     * dipertahankan; yang tidak didukung diubah: "## Subjudul" → **Subjudul**, *miring* → _miring_,
     * "* poin"/"- poin" → "• poin", garis --- dibuang.
     */
    fun cleanLine(line: String): String {
        var l = line.trimEnd()
        if (rule.matches(l)) return ""
        if (heading.containsMatchIn(l)) {
            val text = l.replace(heading, "").replace("**", "").trim()
            return if (text.isBlank()) "" else "**$text**"
        }
        l = l.replace("__", "**")
        l = l.replace(italic, "_$1_")
        l = l.replace(bullet, "$1• ")
        return l
    }

    fun split(raw: String): Result {
        val lines = raw.replace("\r\n", "\n").replace(' ', ' ').lines().toMutableList()

        // Buang baris kosong & basa-basi di awal
        while (lines.isNotEmpty() && (lines.first().isBlank() || preamble.matches(lines.first().trim()))) {
            lines.removeAt(0)
        }
        if (lines.isEmpty()) return Result("", "")

        val first = lines.first().trim()
        val firstClean = cleanTitle(first)
        val isTitle = firstClean.isNotBlank() &&
            firstClean.length <= MAX_TITLE_LENGTH &&
            (titleLabel.containsMatchIn(first) || heading.containsMatchIn(first) || first.startsWith("**") ||
                !firstClean.trimEnd().endsWith(".") || lines.getOrNull(1)?.isBlank() == true)

        val title = if (isTitle) firstClean else ""
        val bodyLines = (if (isTitle) lines.drop(1) else lines).map(::cleanLine)

        // Rapikan baris kosong: maksimal satu baris kosong berturut-turut, tanpa kosong di awal/akhir
        val body = buildList {
            var blank = false
            for (l in bodyLines) {
                if (l.isBlank()) { if (!blank && isNotEmpty()) add(""); blank = true }
                else { add(l); blank = false }
            }
        }.joinToString("\n").trim()

        return Result(title, body)
    }

    private fun cleanTitle(line: String): String {
        var t = line.trim()
        t = t.replace(heading, "")
        t = t.replace(bold, "$2").replace("**", "").replace("__", "")
        t = t.replace(italic, "$1")
        t = t.trim().replace(titleLabel, "")
        t = t.trim().trim('"', '“', '”', '\'', '*', ' ')
        return t
    }
}
