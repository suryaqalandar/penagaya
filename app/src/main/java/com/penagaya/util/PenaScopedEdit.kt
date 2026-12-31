package com.penagaya.util

import android.content.Context

internal object PenaScopedEdit {
    enum class Part { TITLE, INTRO, END, CITATIONS }

    internal fun target(request: String): Part? {
        // Hanya perintah sunting pendek; pesan yang juga bertanya atau meminta dalil memakai jalur riset biasa
        if (request.length > 160 || request.contains('?') || Regex("""\b(apa|apakah|bagaimana|bolehkah|mengapa|kenapa|siapa|berapa|hukum(?:nya)?|dalil|tambah(?:kan)?|jelaskan|carikan)\b""",
                RegexOption.IGNORE_CASE).containsMatchIn(request)) return null
        if (!Regex("""\b(ubah|ganti|perbaiki|rapikan|revisi|koreksi|persingkat|perbaikan)\b""", RegexOption.IGNORE_CASE)
                .containsMatchIn(request)) return null
        // Menyebut bahasa, kata, atau isi naskah juga: bukan sunting satu bagian saja (lihat [PenaRevisi])
        if (Regex("""\b(bahasa|kata|kalimat|isi|naskah|semua|seluruh)\w*\b""", RegexOption.IGNORE_CASE).containsMatchIn(request)) return null
        val targets = mapOf(
            Part.TITLE to """\bjudul(?:nya)?\b""",
            Part.INTRO to """\b(pembuka|pendahuluan)(?:nya)?\b""",
            Part.END to """\b(penutup|kesimpulan)(?:nya)?\b""",
            Part.CITATIONS to """\btransliterasi(?:nya)?\b"""
        )
        return targets.filterValues { Regex(it, RegexOption.IGNORE_CASE).containsMatchIn(request) }.keys.singleOrNull()
    }

    private val paragraphs = Regex("""(?m)^[^\r\n \t][^\r\n]*(?:\r?\n(?![ \t]*(?:\r?\n|$))[^\r\n]+)*""")

    internal fun select(body: String, part: Part): IntRange? {
        val blocks = paragraphs.findAll(body).toList()
        val first = blocks.firstOrNull() ?: return null
        // Judul dan pembuka kadang ditulis tanpa baris kosong.
        val firstLine = first.value.lineSequence().first()
        val title = firstLine.length <= 120 && firstLine.lastOrNull() !in listOf('.', '?', '!', ':')
        return when (part) {
            Part.TITLE -> if (title) first.range.first until first.range.first + firstLine.length else null
            Part.INTRO -> when {
                !title -> first.range
                first.value.length > firstLine.length -> {
                    val start = body.indexOf('\n', first.range.first) + 1
                    start..first.range.last
                }
                else -> blocks.getOrNull(1)?.range
            }
            Part.END -> blocks.lastOrNull()?.range
            Part.CITATIONS -> null
        }
    }

    private fun citations(original: String): String {
        var body = PenaAi.withoutSources(original)
        val suffix = original.removePrefix(body)
        for (s in PenaAi.parseSources(original)) {
            val names = s.title.split(" — ", limit = 2)
            if (names.size != 2) continue
            val volume = Regex("""Juz ([^ ·]+)""").find(s.detail)?.groupValues?.get(1).orEmpty()
            val page = Regex("""Hlm\. ([^ ·]+)""").find(s.detail)?.groupValues?.get(1).orEmpty()
            val hit = PenaAiSources.KitabHit(0, 0, names[0], names[1], 0, volume, page, "")
            if (hit.readerCitation != hit.arabicCitation) body = body.lines().joinToString("\n") {
                if (it.trim() == hit.arabicCitation) it.replace(hit.arabicCitation, hit.readerCitation) else it
            }
        }
        val result = body + suffix
        return if (result != original) result
        else "Belum ada perubahan transliterasi yang dapat dipastikan dari katalog untuk rujukan jawaban ini."
    }

    suspend fun apply(context: Context, keys: PenaAi.Keys, request: String, original: String): String? {
        val part = target(request) ?: return null
        if (part == Part.CITATIONS) return citations(original)
        val body = PenaAi.withoutSources(original)
        val range = select(body, part) ?: return "Bagian yang dimaksud belum dapat dikenali. Sebutkan teks yang ingin disunting."
        val before = body.substring(range)
        val protected = Regex("""[\u0600-\u06ff]|\{\{|https?://|\((?:QS\.|[^)]*(?:juz|hlm\.))""")
        if (protected.containsMatchIn(before)) return "Bagian ini memuat kutipan atau rujukan. Sebutkan kalimat prosa yang ingin disunting."
        val prompt = "Sunting hanya bagian terpilih sesuai permintaan. Pertahankan fakta dan makna. " +
            "Kembalikan teks pengganti saja. Jangan menambah klaim keagamaan, kutipan atau sumber.\n" +
            org.json.JSONObject().put("permintaan", request).put("bagian", before).toString()
        val replacement = PenaAi.generate(context, keys, prompt).trim()
        if (replacement.isEmpty() || protected.containsMatchIn(replacement) ||
            replacement.contains(PenaAi.SOURCES_HEADER) || (part == Part.TITLE && replacement.contains('\n'))) {
            return "Hasil suntingan belum dapat diterapkan pada bagian yang dipilih."
        }
        return original.replaceRange(range, replacement)
    }
}
