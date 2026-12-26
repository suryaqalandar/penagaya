package com.penagaya.util

/** Memori dibentuk dari satu riwayat obrolan. Data lama memakai format Message yang sama. */
internal object PenaConversationMemory {
    private val words = Regex("""[\p{L}\p{N}]{3,}""")
    private val instruction = Regex("""\b(harus|wajib|jangan|gunakan|pakai|maksud saya|koreksi|yang benar|saya ingin|selanjutnya)\b""", RegexOption.IGNORE_CASE)
    private val boring = setOf("yang", "dan", "itu", "ini", "dengan", "tolong", "saya", "untuk", "jelaskan")
    private val item = Regex("""^\s*(?:#{1,5}\s+|\*{2}|\d+[.)]\s+|[-•]\s+)""")

    private fun terms(text: String) = words.findAll(text.lowercase()).map { it.value }.filterNot { it in boring }.toSet()

    private fun overlap(text: String, query: Set<String>) = terms(text).count { it in query }

    // Ambil potongan verbatim; pertahankan urutan, nomor bagian dan bagian akhir jawaban.
    internal fun excerpt(text: String, limit: Int, query: Set<String>): String {
        if (text.length <= limit) return text
        val lines = text.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        if (lines.isEmpty()) return ""
        if (lines.size == 1) {
            val line = lines.single()
            if (line.length <= limit) return line
            val half = (limit - 3) / 2
            val hit = query.map { line.indexOf(it, startIndex = half, ignoreCase = true) }.filter { it >= half }.minOrNull()
            val endStart = (hit?.minus(half / 4) ?: line.length - half).coerceIn(half, line.length - half)
            return line.take(half) + " … " + line.substring(endStart, endStart + half)
        }
        val selected = sortedMapOf<Int, String>()
        var room = limit
        val order = (listOf(0, lines.lastIndex) + lines.indices.map { it to (
            (if (query.any { token -> token.endsWith('.') && lines[it].trimStart('*', '#', ' ').startsWith(token) }) 100 else 0) +
                overlap(lines[it], query) * 4 + (if (item.containsMatchIn(lines[it])) 2 else 0) +
                (if (instruction.containsMatchIn(lines[it])) 1 else 0))
        }.sortedByDescending { it.second }.map { it.first }).distinct()
        for (i in order) {
            if (room < 32) break
            val line = lines[i]
            val cap = minOf(room - 6, maxOf(80, limit / 4))
            val value = if (line.length <= cap) line else {
                val anchor = query.map { line.indexOf(it, ignoreCase = true) }.filter { it >= 0 }.minOrNull()
                val start = (anchor?.minus(cap / 3) ?: if (i == lines.lastIndex) line.length - cap else 0)
                    .coerceIn(0, line.length - cap)
                (if (start > 0) "…" else "") + line.substring(start, start + cap) +
                    (if (start + cap < line.length) "…" else "")
            }
            selected[i] = value
            room -= value.length + 3
        }
        return selected.values.joinToString("\n…\n")
    }

    private fun priorText(message: PenaAi.Message): String {
        if (message.role != "model") return message.text
        val sources = PenaAi.parseSources(message.text)
        if (sources.isEmpty()) return PenaAi.withoutSources(message.text)
        return buildString {
            append(PenaAi.withoutSources(message.text))
            append("\nRujukan pada jawaban ini:")
            sources.forEachIndexed { index, source ->
                append("\n").append(index + 1).append(". ").append(source.title)
                if (source.detail.isNotBlank()) append(" · ").append(source.detail)
                source.url?.let { append(" — ").append(it) }
            }
        }
    }

    /** [planQuestion]: pertanyaan untuk perencana bila pengguna merujuk pertanyaan sebelumnya ("kembali ke pertanyaan pertama"). */
    data class Context(val messages: List<PenaAi.Message>, val researchContext: String, val planQuestion: String? = null)

    private val backReference = Regex("""(?i)\bpertanyaan\s+(?:saya\s+)?(?:yang\s+)?(pertama|kedua|ketiga|keempat|kelima|sebelumnya|tadi|terakhir)\b""")
    private val ORDINALS = listOf("pertama", "kedua", "ketiga", "keempat", "kelima")

    /** Pertanyaan yang dirujuk oleh pesan terbaru, atau null. */
    internal fun referredQuestion(thread: List<PenaAi.Message>): String? {
        val m = backReference.find(thread.lastOrNull()?.text.orEmpty()) ?: return null
        val users = thread.dropLast(1).filter { it.role == "user" }
        if (users.isEmpty()) return null
        val word = m.groupValues[1].lowercase()
        val i = ORDINALS.indexOf(word)
        return (if (i >= 0) users.getOrNull(i) else users.last())?.text
    }

    fun from(thread: List<PenaAi.Message>): Context {
        require(thread.isNotEmpty() && thread.last().role == "user")
        val question = thread.last()
        val prior = thread.dropLast(1).dropWhile { it.role != "user" }.map { it.copy(text = priorText(it)) }
        if (prior.isEmpty()) return Context(listOf(question), "")
        val ordinal = Regex("""\b(?:poin|bagian|nomor|sumber|rujukan|referensi|butir)\s+(?:ke[- ]?)?(\d+)\b""", RegexOption.IGNORE_CASE)
            .find(question.text)?.groupValues?.get(1)?.toIntOrNull()
            ?: listOf("pertama", "kedua", "ketiga", "keempat", "kelima").indexOfFirst {
                question.text.contains(Regex("""\b$it\b""", RegexOption.IGNORE_CASE))
            }.takeIf { it >= 0 }?.plus(1)
        val query = terms(question.text).take(80).toSet() + listOfNotNull(ordinal?.let { "$it." })
        val recent = prior.indexOfLast { it.role == "user" }.coerceAtLeast(0)
        val turns = mutableListOf<MutableList<PenaAi.Message>>()
        for (message in prior.take(recent)) {
            if (message.role == "user") turns.add(mutableListOf(message))
            else turns.lastOrNull()?.add(message)
        }
        val selected = sortedMapOf<Int, List<PenaAi.Message>>()
        var room = 24000
        // Pilih pasangan tanya-jawab bersama agar tidak salah menisbatkan sebuah jawaban.
        val order = turns.indices.map { i ->
            val turn = turns[i]
            val relevance = turn.maxOf { overlap(it.text, query) }
            i to ((if (i == turns.lastIndex) 15 else 0) + (if (i == 0) 6 else 0) +
                (if (instruction.containsMatchIn(turn.first().text)) 8 else 0) + minOf(12, relevance) * 3)
        }.sortedByDescending { it.second }.map { it.first }
        for (i in order) {
            val turn = turns[i]
            if (room < 256 * turn.size) continue
            val cap = minOf(5000, room / turn.size)
            val snippets = turn.map { it.copy(text = excerpt(it.text, cap, query)) }
            selected[i] = snippets
            room -= snippets.sumOf { it.text.length }
        }
        val previous = if (prior.sumOf { it.text.length.toLong() } <= 44000) prior else selected.values.flatten() + prior.drop(recent).map {
            it.copy(text = excerpt(it.text, if (it.role == "model") 20000 else 5000, query))
        }
        fun researchText(messages: List<PenaAi.Message>) = messages.joinToString("\n\n") {
            (if (it.role == "user") "Pengguna: " else "Pena AI: ") + excerpt(it.text, 1600, query)
        }
        val lastPairSize = prior.size - recent
        val research = listOf(excerpt(researchText(previous.dropLast(lastPairSize)), 4000, query),
            researchText(previous.takeLast(lastPairSize))).filter(String::isNotBlank).joinToString("\n\n")
        val planQuestion = referredQuestion(thread)?.let { "${question.text}\n\nPertanyaan yang dirujuk: $it" }
        return Context(previous + question, research, planQuestion)
    }
}
