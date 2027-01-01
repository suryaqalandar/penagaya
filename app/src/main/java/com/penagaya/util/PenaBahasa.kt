package com.penagaya.util

/**
 * Bahasa jawaban Pena AI. Bawaannya Indonesia; bahasa lain dipakai bila pengguna memintanya atau menulis dalam bahasa itu.
 * Di dalam alur, baris terjemah selalu berawalan "Artinya:" agar pemeriksaan kutipan seragam; awalan itu baru diganti
 * sesuai bahasanya di akhir ([localize]).
 */
object PenaBahasa {
    const val ID = "Indonesia"
    const val JAWA = "Jawa"
    const val ARAB = "Arab"
    const val INGGRIS = "Inggris"

    private val NAMES = linkedMapOf(
        """jaw[ai]|jowo|javanese|jv""" to JAWA, """inggris|english|en""" to INGGRIS, """arab|arabic|ar""" to ARAB,
        """sunda|sundanese""" to "Sunda", """madura|madurese""" to "Madura", """bali|balinese""" to "Bali", """banjar""" to "Banjar",
        """bugis""" to "Bugis", """minang\w*""" to "Minangkabau", """aceh""" to "Aceh", """melayu|malay""" to "Melayu",
        """mandarin|tionghoa|cina|chinese""" to "Mandarin", """jepang|japanese""" to "Jepang", """korea|korean""" to "Korea",
        """turki|turkish""" to "Turki", """urdu""" to "Urdu", """persia|parsi|farsi""" to "Persia", """prancis|perancis|french""" to "Prancis",
        """jerman|german""" to "Jerman", """belanda|dutch""" to "Belanda", """spanyol|spanish""" to "Spanyol", """rusia|russian""" to "Rusia",
        """thailand|thai""" to "Thailand", """hindi""" to "Hindi", """tagalog|filipina""" to "Tagalog", """indonesia\w*|id""" to ID
    )
    private val ANY = NAMES.keys.flatMap { it.split('|') }.filter { it.length > 2 }.joinToString("|")

    /** Nama bahasa baku dari jawaban perencana ("jawa krama alus" → Jawa). Bahasa yang tidak terdaftar dipakai apa adanya. */
    fun normalize(raw: String?): String? {
        val t = raw?.trim()?.lowercase()?.removePrefix("bahasa ")?.trim().orEmpty()
        if (t.isEmpty() || t == "null" || t.length > 40) return null
        val first = t.split(Regex("""[^\p{L}]+""")).first()
        NAMES.entries.firstOrNull { Regex(it.key).matches(first) }?.let { return it.value }
        return first.replaceFirstChar(Char::uppercase).takeIf { it.length >= 3 }
    }

    private val ASKED = listOf(
        // "terjemahkan ke bahasa Jawa", "tulis dengan bahasa Inggris", "versi bahasa Arab"
        Regex("""\b(?:ke|ke dalam|dalam|dengan|pakai|memakai|menggunakan|gunakan|versi)\s+bahasa\s+($ANY)\b"""),
        // "khutbah Jumat bahasa Jawa", "kultum berbahasa Jawa krama"
        Regex("""\b(?:khutbah|kultum|ceramah|pidato|sambutan|artikel|naskah|doa)(?:\s+(?:jum'?at|idul\s+\w+|id|subuh|nikah|singkat|pendek))*\s+(?:ber)?bahasa\s+($ANY)\b"""),
        Regex("""\b(?:khutbah|kultum|ceramah|pidato|sambutan|artikel|naskah)\b[^.?\n]{0,90}\bberbahasa\s+($ANY)\b"""),
        Regex("""\b(?:in|into|to)\s+(english|arabic|javanese|malay|french|german|dutch|turkish|japanese|chinese)\b""")
    )

    /** Bahasa jawaban yang disebut tegas di permintaan; null bila tidak disebut. Cadangan bila perencana tidak menyebutkannya. */
    fun asked(question: String): String? {
        // Teks yang hendak diterjemahkan atau dirapikan bukan perintah: cukup awal permintaan
        val q = question.take(400).lowercase()
        return ASKED.firstNotNullOfOrNull { it.find(q) }?.groupValues?.get(1)?.let(::normalize)
    }

    /** Bahasa yang ditulis dengan huruf Arab: jawabannya sendiri bukan kutipan, jadi tidak boleh diperiksa sebagai ibarat. */
    fun arabicScript(bahasa: String) = bahasa in setOf(ARAB, "Urdu", "Persia", "Pegon", "Jawi")

    private val LABEL = mapOf(
        JAWA to "Tegesipun:", INGGRIS to "Meaning:", "Sunda" to "Hartosna:", "Melayu" to "Maksudnya:",
        "Prancis" to "Traduction :", "Jerman" to "Übersetzung:", "Belanda" to "Vertaling:", "Spanyol" to "Traducción:", "Turki" to "Anlamı:",
        "Mandarin" to "译文：", "Jepang" to "訳：", "Korea" to "번역:", "Rusia" to "Перевод:"
    )

    private val ANY_LABEL = Regex("""(?m)^([\s\u2060\u2063]*)(?:""" +
        (LABEL.values + listOf("Tegese:", "Translation:")).joinToString("|") { Regex.escape(it) } + ")")

    /**
     * Model kadang langsung menulis "Meaning:" atau "Tegesipun:". Selama pemeriksaan semua awalan terjemah diseragamkan menjadi
     * "Artinya:" agar terjemah ikut diperiksa dan dibuang bersama nukilannya; [localize] mengembalikannya di akhir.
     */
    fun unifyLabels(text: String): String = ANY_LABEL.replace(text) { it.groupValues[1] + "Artinya:" }

    /** "Artinya:" → awalan terjemah dalam bahasa jawaban. */
    fun localize(text: String, bahasa: String): String {
        val label = LABEL[bahasa] ?: return text
        return text.replace(Regex("""(?m)^([\s\u2060\u2063]*)Artinya:"""), "$1$label")
    }

    private val PLAIN_AYAT = Regex("""\{\{\s*AYAT\s+([0-9:\s.-]+?)\s*\}\}""", RegexOption.IGNORE_CASE)
    private val TRANSLATED_AYAT = Regex(PLAIN_AYAT.pattern + """(?=[ \t]*\r?\n\s*Artinya:)""", RegexOption.IGNORE_CASE)

    /**
     * Jawaban bukan bahasa Indonesia tidak memakai terjemah Kemenag: ayat yang sudah diterjemahkan AI di bawahnya
     * cukup menampilkan teks Arab dan rujukannya. Tanpa terjemahan AI, terjemah Kemenag tetap dipasang.
     */
    fun prepareTags(text: String, bahasa: String): String = when {
        bahasa == ID -> text
        arabicScript(bahasa) -> PLAIN_AYAT.replace(text) { "{{AYAT ${it.groupValues[1].trim()} ARAB}}" }
        else -> TRANSLATED_AYAT.replace(text) { "{{AYAT ${it.groupValues[1].trim()} ARAB}}" }
    }

    /** Bagian yang diapit «…» di jawaban berhuruf Arab = kutipan; selebihnya tulisan Pena AI sendiri. */
    internal fun quotedSegments(text: String): List<String> =
        Regex("""«([^«»\n]{12,900})»""").findAll(text).map { it.groupValues[1].trim() }.filter { it.split(' ').size >= 4 }.distinct().take(16).toList()

    /** Buang kalimat yang memuat kutipan yang tidak ditemukan sumbernya (untuk jawaban berhuruf Arab). */
    internal fun dropSentences(text: String, quotes: List<String>): String {
        if (quotes.isEmpty()) return text
        return text.lines().mapNotNull { line ->
            if (quotes.none { "«$it»" in line }) return@mapNotNull line
            var rest = line
            for (q in quotes) {
                val at = rest.indexOf("«$q»"); if (at < 0) continue
                val start = rest.substring(0, at).lastIndexOfAny(charArrayOf('.', '؟', '!')).let { if (it < 0) 0 else it + 1 }
                val close = at + q.length + 2
                val end = rest.indexOfAny(charArrayOf('.', '؟', '!'), close).let { if (it < 0) rest.length else it + 1 }
                rest = rest.substring(0, start) + rest.substring(end)
            }
            rest.trim().ifEmpty { null }
        }.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private val ID_WORDS = setOf("yang", "dan", "dengan", "untuk", "adalah", "ini", "itu", "dari", "pada", "atau", "tidak", "kamu", "engkau", "kepada", "mereka", "jika", "maka", "kami", "karena", "sesungguhnya", "bahwa", "telah", "akan", "barangsiapa", "kalian")

    /** Baris yang masih berbahasa Indonesia di naskah berbahasa lain. */
    private val EN_WORDS = setOf("what", "the", "is", "are", "does", "do", "how", "why", "which", "according", "during", "of", "to", "can", "should", "when", "who", "breaks", "school")

    /** Bahasa tulisan pertanyaan bila jelas bukan Indonesia (saat ini: Inggris). */
    fun written(question: String): String? {
        val words = Regex("[A-Za-z']+").findAll(question.lowercase()).map { it.value }.toList()
        if (words.size < 4) return null
        val en = words.count { it in EN_WORDS }
        val id = words.count { it in ID_WORDS }
        return if (en >= 2 && en > id * 2) INGGRIS else null
    }

    internal fun looksIndonesian(line: String): Boolean {
        val words = Regex("[A-Za-z]+").findAll(line).map { it.value.lowercase() }.toList()
        val hits = words.count { it in ID_WORDS }
        return hits >= 2 && hits * 100 >= words.size * 12
    }

    /** Terjemah ayat dan nukilan yang disalin begitu saja dalam bahasa Indonesia dialihkan ke bahasa jawaban. */
    internal suspend fun translateLeftovers(context: android.content.Context, keys: PenaAi.Keys, text: String, bahasa: String): String {
        if (bahasa == ID || bahasa == "Melayu" || arabicScript(bahasa)) return text
        val level = if (bahasa == JAWA) " krama alus (krama inggil untuk Gusti Allah, Nabi, dan ulama)" else ""
        var result = text
        // Model ringan kadang membalas dengan jumlah butir yang salah atau tetap berbahasa Indonesia: yang tersisa dicoba lagi
        for (attempt in 0..2) {
            val lines = leftoverLines(result)
            if (lines.isEmpty()) break
            val out = try {
                val raw = PenaAi.generate(context, keys, "Terjemahkan setiap butir ke bahasa $bahasa$level. Maknanya tetap utuh, tanpa tambahan dan tanpa teks Arab. " +
                    "Balas HANYA JSON {\"baris\": [\"…\"]} dengan jumlah dan urutan yang sama.\n" + org.json.JSONObject().put("baris", org.json.JSONArray(lines)), json = true)
                org.json.JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("baris")
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { continue }
            if (out.length() == lines.size) result = applyTranslations(result, lines, List(lines.size) { out.optString(it) })
        }
        return result
    }

    /** Baris terjemah dalil yang masih berbahasa Indonesia di naskah berbahasa lain. */
    internal fun leftoverLines(text: String): List<String> {
        val labels = listOf("Artinya:", "Tegesipun:", "Tegese:", "Meaning:", "Translation:")
        return PenaAi.withoutSources(text).lines().map { it.trim() }
            .mapNotNull { l -> labels.firstOrNull { l.startsWith(it) }?.let { l.removePrefix(it).trim() } }
            .filter { looksIndonesian(it) }.distinct().take(12)
    }

    /** Pasang terjemahan baru; yang kosong, terlalu pendek, atau masih berbahasa Indonesia dilewati. */
    internal fun applyTranslations(text: String, old: List<String>, new: List<String>): String {
        var result = text
        old.zip(new).forEach { (o, raw) ->
            val n = raw.replace('\n', ' ').trim()
            if (n.length >= o.length / 3 && !looksIndonesian(n)) result = result.replace(o, n)
        }
        return result
    }

    /** Baca ulang terjemahan pendek ke bahasa selain Indonesia: ejaan, tata bahasa, dan kata yang belum diterjemahkan. */
    internal suspend fun proofread(context: android.content.Context, keys: PenaAi.Keys, request: String, answer: String, bahasa: String): String {
        if (answer.length > 2500) return answer
        val hint = when (bahasa) {
            ARAB -> "Periksa imla', harakat, nahwu, dan huruf jar yang menyertai kata kerja (mis. اِحْتَاجَ إِلَى)."
            JAWA -> "Periksa unggah-ungguh krama, pakai kata sehari-hari yang mudah dimengerti (bukan kata sastra), dan pastikan tidak ada kata Indonesia yang tertinggal (mis. \"sedang\" menjadi \"saweg\")."
            else -> "Periksa ejaan, tata bahasa, dan kata yang belum diterjemahkan."
        }
        val raw = try {
            PenaAi.generate(context, keys, "Permintaan: \"${request.take(1500)}\"\n\nHasil terjemahan ke bahasa $bahasa:\n$answer\n\n$hint Maknanya harus sama dengan teks asal. " +
                "Bila sudah benar, salin apa adanya. Balas HANYA teks terjemahannya, tanpa komentar.")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { return answer }
        return acceptProofread(answer, raw)
    }

    /** Hasil baca ulang dipakai hanya bila bentuknya masih sama: panjang, jumlah baris, dan aksaranya. */
    internal fun acceptProofread(answer: String, raw: String): String {
        val out = raw.trim()
        fun arabic(t: String) = t.count { it in '\u0621'..'\u064A' } * 2 > t.count { it.isLetter() }
        val sameShape = out.length in (answer.length * 7 / 10)..(answer.length * 14 / 10 + 10) &&
            out.lines().count { it.isNotBlank() } == answer.lines().count { it.isNotBlank() } && arabic(out) == arabic(answer)
        return if (sameShape) out else answer
    }

    private const val EXPERT = "Kamu menguasai bahasa Indonesia, Jawa, Inggris, Arab, bahasa-bahasa daerah Nusantara, dan bahasa dunia lainnya setara penutur asli yang terpelajar: " +
        "tata bahasa, pilihan kata, ungkapan, tingkat tutur, dan rasa bahasanya. Susun gagasan langsung dalam bahasa tujuan, jangan menerjemahkan mentah dari bahasa lain. " +
        "Bila ragu pada sebuah kata, pakai kata lain yang pasti lazim; jangan mengarang kata."

    /** Pedoman bahasa untuk satu jawaban. */
    fun rule(bahasa: String, spoken: Boolean): String = buildString {
        append("BAHASA JAWABAN: ").append(if (bahasa == ID) "Indonesia." else "$bahasa. Seluruh jawaban, termasuk judul dan penjelasan, ditulis dalam bahasa ini, bukan bahasa Indonesia.")
        append("\n").append(if (bahasa == JAWA) PenaNaskah.JAWA_GAMPANG else EXPERT)
        when (bahasa) {
            ID -> append("\nBahasa Indonesia baku sesuai EYD, hangat, lugas, dan alami; kalimat efektif dengan subjek dan predikat yang jelas.")
            JAWA -> {
                append("\nBahasa Jawa: ")
                append(if (spoken) "pakai krama alus sehari-hari seperti kiai kampung berbicara kepada jamaahnya" else "pakai krama sehari-hari yang santun")
                append(", kecuali pengguna meminta ngoko, krama madya, atau dialek tertentu. Jaga unggah-ungguh secara ajek:")
                append("\n- Untuk Gusti Allah, Kanjeng Nabi, para ulama, dan jamaah pakai krama inggil (ngendika, dhawuh, maringi, kagungan, rawuh, mirsani, kersa, panjenengan). Untuk diri sendiri pakai krama andhap (matur, nyuwun, kula, sowan), jangan krama inggil.")
                append("\n- Imbuhan krama: dipun-, -ipun/-nipun, -aken (bukan di-, -e/-ne, -ake). Kata tugas krama: ingkang, saha, dhateng, wonten ing, kaliyan, awit, supados, boten, sampun, badhe, punika/menika. Jangan mencampur ngoko atau bahasa Indonesia di tengah kalimat krama.")
                append("\n- Ejaan Latin Jawa baku: bedakan d/dh dan t/th (dhateng, kathah), tulis a jejeg sebagai a (sedaya, bukan sedoyo).")
                append("\n").append(PenaNaskah.PELAJARAN_JAWA)
                if (spoken) append("\n- Sapaan dan ajakan terasa hidup untuk didengar, misalnya \"Para jamaah ingkang dipun rahmati Allah\" dan \"Sumangga kita sami ngindhakaken raos takwa\". Paribasan Jawa boleh dipakai bila tepat.")
            }
            ARAB -> {
                append("\nBahasa Arab: fusha yang fasih dengan nahwu, sharaf, dan imla' yang benar (hamzah, ta' marbuthah, 'adad-ma'dud, i'rab). Beri harakat penuh untuk khutbah, doa, dan pelajaran; selain itu cukup pada kata yang rawan salah baca.")
                append("\nJangan menulis \"Artinya:\" atau terjemahan. Kutipan selain penanda AYAT dan NUKIL diapit «…» dan disebut sumbernya.")
            }
            INGGRIS -> append("\nEnglish: idiomatic, precise, and natural in a consistent variety. Keep established Islamic terms (salah, zakat, taqwa) and gloss them briefly at first use.")
            else -> append("\nPakai tingkat tutur yang sopan dan aksara yang lazim untuk bahasa itu. Untuk bahasa daerah, pakai ragam halusnya kecuali diminta lain.")
        }
        if (bahasa != ID && !arabicScript(bahasa)) append("\nAYAT DAN NUKILAN: di bawah setiap penanda AYAT dan NUKIL tetap tulis satu baris berawalan persis \"Artinya:\" yang diikuti terjemahannya dalam bahasa $bahasa " +
            "(untuk ayat, berpeganglah pada makna terjemah Kemenag yang diberikan). Aplikasi menyesuaikan awalan itu.")
    }
}
