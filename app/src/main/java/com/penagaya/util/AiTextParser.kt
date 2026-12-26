package com.penagaya.util

/**
 * Memisahkan jawaban AI (Gemini dll.) menjadi Judul + Isi catatan dan merapikan formatnya.
 *
 * - Bila papan klip memuat versi HTML (Gemini menyalin dengan format), HTML itu yang dibaca
 *   ([htmlToText]) sehingga daftar bernomor tetap bernomor, daftar poin tetap poin, paragraf tetap terpisah.
 * - Kalimat basa-basi pembuka ("Tentu, berikut naskahnya:") dibuang.
 * - Baris pertama yang pendek menjadi judul (label "Judul:", tanda #, ** dan kutip dibuang).
 * - Isi dirapikan per blok ([formatBlocks]): satu baris kosong antar paragraf dan antar butir
 *   daftar yang berpenjelasan; daftar pendek tetap rapat.
 * - Format disesuaikan dengan catatan Penagaya (lihat [cleanLine]).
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
    private val bullet = Regex("""^\s*[*\-+•·]\s+""")
    private val numbered = Regex("""^\s*(\d{1,3})[.)]\s+""")
    private val listItem = Regex("""^(\d{1,3}\. |• )""")

    private val epilogue = listOf(
        Regex("""^(semoga|mudah-mudahan|harapannya)\s+(naskah|materi|artikel|tulisan|draf|draft|teks|khutbah|kultum|ceramah|ringkasan|jawaban|penjelasan|contoh|pengumuman|surat)\s+ini\b.*"""),
        Regex("""^(apakah|mau|ingin|perlu|butuh)\b.*\b(anda|bapak|ibu|kamu|panjenengan)\b.*\bsaya\b.*\?$"""),
        Regex("""^(mau|perlu|ingin|boleh)\s+saya\s+(buatkan|tambahkan|ringkas|ubah|sesuaikan|lanjutkan|bantu|perpanjang|persingkat)\b.*\?$"""),
        Regex("""^(jika|kalau|bila|apabila)\s+(anda|bapak|ibu|kamu|panjenengan)\s+(ingin|mau|butuh|memerlukan|perlu|menginginkan)\b.*\b(saya|beri tahu|kabari)\b.*"""),
        Regex("""^(silakan|jangan ragu)\s+(beri tahu|kabari|hubungi|untuk (bertanya|memberi tahu|meminta))\b.*"""),
        Regex("""^(saya|aku)\s+(bisa|dapat|siap|juga bisa|juga dapat)\s+(membantu|menyesuaikan|membuatkan|menambahkan|merevisi|meringkas|mengubah)\b.*"""),
    )

    /** Kalimat penutup yang ditujukan AI kepada penanya, bukan bagian naskah. */
    internal fun isEpilogue(line: String): Boolean {
        val t = line.replace("**", "").replace(Regex("""^[^\p{L}]+"""), "").trim().lowercase()
        return t.length in 8..300 && epilogue.any { it.matches(t) }
    }

    private val citeHeader = Regex("""^\s*\**\s*(kutipan|sumber|sumber web|referensi web|rujukan web|sources|citations|references)\s*\**\s*:?\s*\**\s*$""", RegexOption.IGNORE_CASE)
    private val citeItem = Regex("""^\s*(\[\d{1,3}]|\d{1,3}\.)\s*\S.*|^\s*(https?://|www\.)\S+\s*$""")
    private val url = Regex("""https?://\S+""")
    /** Tanda kutipan web di dalam kalimat, mis. "(QS. Al-Baqarah: 183)[1]" atau "kalimat.[1][2]". "Al-Hadid [57]" tetap. */
    private val inlineCite = Regex("""(?<=[^\s\[])(\[\d{1,3}])+""")

    /**
     * Buang daftar kutipan web di akhir teks: blok yang diawali judul "Kutipan:"/"Sumber:" lalu berisi butir
     * [1], [2], … atau tautan; atau, tanpa judul, beberapa butir [n] berisi tautan di baris-baris terakhir.
     */
    internal fun dropCitations(lines: MutableList<String>) {
        fun citationLike(l: String) = l.isBlank() || citeItem.matches(l) || url.containsMatchIn(l)
        val header = lines.indexOfLast { citeHeader.matches(it) }
        if (header >= 0 && lines.drop(header + 1).all { citationLike(it) || !it.trim().endsWith(".") && it.length < 160 } &&
            lines.drop(header + 1).any { url.containsMatchIn(it) || it.trim().startsWith("[") }) {
            while (lines.size > header) lines.removeAt(lines.lastIndex)
        } else {
            // Tanpa judul: butir [n] dan tautan berurutan di akhir (minimal dua butir, ada tautannya)
            var i = lines.size
            while (i > 0 && (lines[i - 1].isBlank() || lines[i - 1].trim().startsWith("[") && Regex("""^\s*\[\d{1,3}]""").containsMatchIn(lines[i - 1]) || url.matches(lines[i - 1].trim()))) i--
            val block = lines.subList(i, lines.size)
            if (block.count { Regex("""^\s*\[\d{1,3}]""").containsMatchIn(it) } >= 2 && block.any { url.containsMatchIn(it) }) {
                while (lines.size > i) lines.removeAt(lines.lastIndex)
            }
        }
        for (k in lines.indices) if (inlineCite.containsMatchIn(lines[k])) lines[k] = lines[k].replace(inlineCite, "")
    }

    /** True bila teks layak dianggap hasil AI (cukup panjang, lebih dari satu baris). */
    fun looksLikeAiResult(text: String?): Boolean {
        val t = text?.trim().orEmpty()
        return t.length >= 200 && t.count { it == '\n' } >= 2
    }

    /**
     * Rapikan satu baris isi. Catatan Penagaya mendukung **tebal** dan _miring_, jadi format itu
     * dipertahankan; yang tidak didukung diubah: "## Subjudul" → **Subjudul**, *miring* → _miring_,
     * "* poin"/"- poin" → "• poin", "1)  poin" → "1. poin", indentasi dibuang, garis --- dibuang.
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
        numbered.find(l)?.let { m -> l = "${m.groupValues[1]}. " + l.substring(m.range.last + 1).trimStart() }
        if (bullet.containsMatchIn(l)) l = "• " + l.replace(bullet, "")
        return l.trimStart()
    }

    /** Pisahkan judul & isi. [html] (bila ada) lebih diutamakan karena memuat struktur aslinya. */
    fun split(raw: String, html: String? = null): Result {
        val source = html?.takeIf { it.contains('<') }?.let(::htmlToText)?.takeIf { it.isNotBlank() } ?: raw
        val lines = source.replace("\r\n", "\n").replace(' ', ' ').lines().toMutableList()

        // Buang baris kosong & basa-basi di awal
        while (lines.isNotEmpty() && (lines.first().isBlank() || preamble.matches(lines.first().trim()))) {
            lines.removeAt(0)
        }
        // Daftar kutipan web di akhir (mis. Perplexity: "Kutipan:" lalu [1] judul, tautan, …) dibuang
        dropCitations(lines)
        // Buang basa-basi penutup AI di akhir ("Semoga naskah ini bermanfaat", "Apakah Anda ingin saya …?")
        while (lines.isNotEmpty() && (lines.last().isBlank() || rule.matches(lines.last()) || isEpilogue(lines.last()))) {
            lines.removeAt(lines.lastIndex)
        }
        if (lines.isEmpty()) return Result("", "")

        val first = lines.first().trim()
        val firstClean = cleanTitle(first)
        val isTitle = firstClean.isNotBlank() &&
            firstClean.length <= MAX_TITLE_LENGTH &&
            !numbered.containsMatchIn(first) &&
            (titleLabel.containsMatchIn(first) || heading.containsMatchIn(first) || first.startsWith("**") ||
                !firstClean.trimEnd().endsWith(".") || lines.getOrNull(1)?.isBlank() == true)

        val title = if (isTitle) firstClean else ""
        // Teks Arab yang menempel dengan terjemah di satu baris dipisah menjadi baris sendiri
        val bodyLines = (if (isTitle) lines.drop(1) else lines).flatMap { line ->
            val indent = line.takeWhile { it == ' ' || it == '\t' }
            ArabicText.separateArabicLines(line).split('\n').mapIndexed { i, part -> if (i == 0) part else indent + part }
        }
        val body = formatBlocks(
            bodyLines.map(::cleanLine),
            indented = bodyLines.map { it.isNotBlank() && (it.startsWith("  ") || it.startsWith("\t")) }
        )
        return Result(title, body)
    }

    /**
     * Susun ulang baris menjadi blok yang enak dibaca:
     * - paragraf dipisah satu baris kosong;
     * - butir daftar beserta penjelasannya (baris di bawahnya) menjadi satu blok;
     * - butir yang punya penjelasan dipisah baris kosong; daftar pendek satu baris tetap rapat.
     * Bila teks sumber sama sekali tidak memakai baris kosong, setiap baris dianggap paragraf.
     */
    internal fun formatBlocks(rawLines: List<String>, indented: List<Boolean> = emptyList()): String {
        val lines = renumber(rawLines)
        val noBlankLines = lines.none { it.isBlank() }
        val blocks = mutableListOf<MutableList<String>>()
        var current: MutableList<String>? = null
        for ((index, line) in lines.withIndex()) {
            val cur = current
            val wasIndented = indented.getOrElse(index) { false }
            when {
                line.isBlank() -> current = null
                listItem.containsMatchIn(line) -> { current = mutableListOf(line); blocks.add(current!!) }
                // Tanpa baris kosong sama sekali: baris lanjut milik butir hanya bila berindentasi
                cur != null && noBlankLines && listItem.containsMatchIn(cur.first()) && wasIndented -> cur.add(line)
                cur != null && !noBlankLines -> cur.add(line)
                else -> { current = mutableListOf(line); blocks.add(current!!) }
            }
        }
        val sb = StringBuilder()
        blocks.forEachIndexed { i, block ->
            if (i > 0) {
                val prev = blocks[i - 1]
                val compactList = prev.size == 1 && block.size == 1 &&
                    listItem.containsMatchIn(prev.first()) && listItem.containsMatchIn(block.first()) &&
                    runIsCompact(blocks, i)
                sb.append(if (compactList) "\n" else "\n\n")
            }
            sb.append(block.joinToString("\n"))
        }
        return sb.toString().trim()
    }

    /**
     * Rapikan nomor daftar dari AI. Gemini sering mengulang nomor setelah ada paragraf di antara
     * butir (mis. 1, 1, 2 padahal maksudnya 1, 2, 3).
     *
     * - Butir BAGIAN (butir berisi uraian, atau berdiri sendiri) dinomori ulang berurutan 1, 2, 3, …
     *   Hitungan dimulai lagi bila didahului kalimat pengantar yang diakhiri titik dua
     *   (mis. "Berikut tiga keutamaan silaturahmi:") atau bila daftar sebelumnya sudah bernomor
     *   benar lalu dimulai lagi dari 1.
     * - Butir RINGKAS (butir pendek yang berderet) dibiarkan, kecuali nomornya kembar (1, 1 → 1, 2).
     */
    internal fun renumber(lines: List<String>): List<String> {
        val num = Regex("""^(\d{1,3})\. """)
        val numbers = lines.map { num.find(it)?.groupValues?.get(1)?.toInt() }
        val items = numbers.indices.filter { numbers[it] != null }
        fun isShort(i: Int): Boolean {
            val textLen = lines[i].length - (num.find(lines[i])?.range?.last ?: 0)
            val hasContinuation = lines.getOrNull(i + 1)?.let { it.isNotBlank() && numbers[i + 1] == null } == true
            return textLen <= 60 && !hasContinuation
        }
        val compact = items.filter { i ->
            isShort(i) && (numbers.getOrNull(i + 1) != null || numbers.getOrNull(i - 1) != null)
        }.toSet()
        val out = lines.toMutableList()
        fun setNumber(i: Int, value: Int) {
            if (value != numbers[i]) out[i] = "$value. " + lines[i].substring(num.find(lines[i])!!.range.last + 1)
        }
        fun previousIndex(i: Int): Int {
            var j = i - 1
            while (j >= 0 && lines[j].isBlank()) j--
            return j
        }

        // Butir bagian: berurutan
        var counter = 0
        for (i in items.filterNot { it in compact }) {
            val n = numbers[i]!!
            val p = previousIndex(i)
            val introducedHere = p >= 0 && numbers[p] == null && lines[p].trimEnd().endsWith(":") &&
                counter > 0 && !isInsideItem(lines, numbers, i)
            counter = when {
                counter == 0 -> n
                introducedHere -> n
                // Butir bagian yang "mulai lagi dari 1" tanpa kalimat pengantar ":" tetap melanjutkan (…3, 4)
                else -> counter + 1
            }
            setNumber(i, counter)
        }

        // Butir ringkas: per deretan, hanya nomor kembar yang diperbaiki
        var run = mutableListOf<Int>()
        fun fixRun() {
            var last = 0
            for (i in run) {
                val n = numbers[i]!!
                val fixed = if (last > 0 && n <= last) last + 1 else n
                last = fixed
                setNumber(i, fixed)
            }
        }
        for (i in items.filter { it in compact }) {
            if (run.isNotEmpty() && run.last() + 1 != i) { fixRun(); run = mutableListOf() }
            run.add(i)
        }
        if (run.isNotEmpty()) fixRun()
        return out
    }

    /** True bila baris [i] masih berada di dalam uraian butir sebelumnya (tanpa baris kosong pemisah paragraf pengantar). */
    private fun isInsideItem(lines: List<String>, numbers: List<Int?>, i: Int): Boolean {
        var j = i - 1
        while (j >= 0 && lines[j].isBlank()) j--
        // Naik terus selama baris berisi (satu blok); bila blok itu diawali butir bernomor → di dalam butir
        while (j >= 0 && lines[j].isNotBlank()) {
            if (numbers[j] != null) return true
            j--
        }
        return false
    }

    /** Daftar rapat hanya bila SEMUA butir dalam rangkaian daftar itu satu baris. */
    private fun runIsCompact(blocks: List<List<String>>, index: Int): Boolean {
        fun isItem(b: List<String>) = listItem.containsMatchIn(b.first())
        var s = index
        while (s > 0 && isItem(blocks[s - 1])) s--
        var e = index
        while (e < blocks.lastIndex && isItem(blocks[e + 1])) e++
        return (s..e).all { blocks[it].size == 1 }
    }

    // ── HTML (dari papan klip) → teks catatan ──────────────────────────────────

    private val tagOrText = Regex("""<(/?)([a-zA-Z0-9]+)[^>]*?(/?)>|<!--.*?-->|([^<]+)""", RegexOption.DOT_MATCHES_ALL)

    /** Ubah HTML sederhana (p, br, h1–h6, ul/ol/li, b/strong, i/em) menjadi teks bergaya catatan Penagaya. */
    fun htmlToText(html: String): String {
        val body = Regex("""<body[^>]*>(.*)</body>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1) ?: html
        val out = StringBuilder()
        val lists = ArrayDeque<IntArray>() // [jenis (0=ul,1=ol), nomor berikutnya]
        var liParagraphs = 0
        var inHeading = false
        var skip = 0

        fun newLine() { if (out.isNotEmpty() && out.last() != '\n') out.append('\n') }
        fun blankLine() { newLine(); if (out.length >= 2 && !out.endsWith("\n\n")) out.append('\n') }

        for (m in tagOrText.findAll(body)) {
            val text = m.groups[4]?.value
            if (text != null) {
                if (skip > 0) continue
                // Spasi dirapatkan, tetapi baris baru di dalam teks (mis. ayat Arab lalu terjemah) dipertahankan
                val t = decodeEntities(text)
                    .replace(Regex("""[ \t\u000B\f\r]+"""), " ")
                    .replace(Regex(""" *\n *"""), "\n")
                if (t.isBlank() && (out.isEmpty() || out.last() == '\n')) continue
                out.append(if (out.isEmpty() || out.last() == '\n') t.trimStart() else t)
                continue
            }
            if (m.groups[2] == null) continue
            val closing = m.groupValues[1] == "/"
            when (val tag = m.groupValues[2].lowercase()) {
                "style", "script", "head", "title" -> if (closing) skip-- else skip++
                "br" -> out.append('\n')
                "p", "div", "blockquote", "section", "article", "table", "tr", "pre" -> {
                    if (lists.isNotEmpty()) {
                        // Paragraf di dalam butir: paragraf pertama menempel pada nomor, berikutnya baris baru
                        if (!closing && liParagraphs++ > 0) newLine()
                    } else blankLine()
                }
                "h1", "h2", "h3", "h4", "h5", "h6" -> {
                    if (!closing) { blankLine(); out.append("**"); inHeading = true }
                    else { trimTrailingSpaces(out); out.append("**"); inHeading = false; blankLine() }
                }
                "strong", "b" -> if (!inHeading) out.append("**")
                "em", "i" -> out.append("_")
                "ul", "ol" -> {
                    if (!closing) {
                        if (lists.isEmpty()) blankLine() else newLine()
                        // Gemini sering memecah daftar bernomor menjadi beberapa <ol start="2">, <ol start="3">
                        val start = Regex("""start\s*=\s*["']?(\d+)""", RegexOption.IGNORE_CASE)
                            .find(m.value)?.groupValues?.get(1)?.toIntOrNull() ?: 1
                        lists.addLast(intArrayOf(if (tag == "ol") 1 else 0, start))
                    } else {
                        lists.removeLastOrNull()
                        if (lists.isEmpty()) blankLine()
                    }
                }
                "li" -> if (!closing) {
                    newLine()
                    liParagraphs = 0
                    val top = lists.lastOrNull()
                    out.append(if (top != null && top[0] == 1) "${top[1]++}. " else "• ")
                } else newLine()
                "td", "th" -> if (closing) out.append(" | ")
                "hr" -> blankLine()
            }
        }
        return out.toString()
            .replace(Regex("""\*\*\s*\*\*"""), "")
            .lines().joinToString("\n") { it.trimEnd().removeSuffix(" |") }
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun trimTrailingSpaces(sb: StringBuilder) {
        while (sb.isNotEmpty() && sb.last() == ' ') sb.setLength(sb.length - 1)
    }

    private fun decodeEntities(s: String): String =
        s.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
            .replace("&#39;", "'").replace("&apos;", "'")
            .replace(Regex("""&#(\d+);""")) { it.groupValues[1].toIntOrNull()?.let { c -> String(Character.toChars(c)) } ?: it.value }
            .replace(Regex("""&#x([0-9a-fA-F]+);""")) { it.groupValues[1].toIntOrNull(16)?.let { c -> String(Character.toChars(c)) } ?: it.value }
            .replace("&amp;", "&")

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
