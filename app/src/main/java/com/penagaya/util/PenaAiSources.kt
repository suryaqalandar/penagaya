package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Sumber terverifikasi untuk Pena AI (Fase 2).
 *
 * - Mushaf: teks Rasm Utsmani riwayat Hafs (Kompleks Percetakan Al-Qur'an Madinah, sama dengan
 *   quran.com/Tanzil) dan terjemah Kementerian Agama RI, dari cermin data terbuka fawazahmed0/quran-api.
 *   AI hanya menulis penanda {{AYAT surah:ayat}}; teks Arab dan terjemahnya diisi aplikasi dari sini,
 *   sehingga ayat tidak mungkin dikarang.
 * - Tafsir: kitab-kitab tafsir mu'tabar (data quran.com/QUL lewat spa5k/tafsir_api).
 * - Kitab: pencarian ibarat di perpustakaan turath.io; kitab dari pengarang yang terafiliasi Wahabi
 *   (termasuk yang dilarang pengguna) selalu dibuang.
 */
object PenaAiSources {

    // ---------- Jaringan & cache ----------

    private val memory = ConcurrentHashMap<String, String>()

    private fun cacheFile(context: Context, key: String): File =
        File(File(context.cacheDir, "pena_ai_sumber").apply { mkdirs() }, key.replace(Regex("[^A-Za-z0-9._-]"), "_"))

    /** GET teks; disimpan di memori + berkas (mushaf & tafsir tidak berubah, jadi bisa dibaca offline). */
    private suspend fun get(context: Context, urls: List<String>, cacheKey: String?, persist: Boolean = true): String =
        withContext(Dispatchers.IO) {
            cacheKey?.let { k ->
                memory[k]?.let { return@withContext it }
                val f = cacheFile(context, k)
                if (persist && f.exists() && f.length() > 0) return@withContext f.readText().also { memory[k] = it }
            }
            var last: Exception? = null
            for (u in urls) {
                try {
                    val c = (URL(u).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000; readTimeout = 20_000
                        setRequestProperty("User-Agent", "Penagaya-PenaAI")
                    }
                    val code = c.responseCode
                    if (code in 200..299) {
                        val body = c.inputStream.bufferedReader(Charsets.UTF_8).readText()
                        c.disconnect()
                        cacheKey?.let { k ->
                            memory[k] = body
                            if (persist) runCatching { cacheFile(context, k).writeText(body) }
                        }
                        return@withContext body
                    }
                    c.disconnect()
                    last = Exception("HTTP $code")
                } catch (e: Exception) { last = e }
            }
            throw last ?: Exception("Sumber tidak tersedia")
        }

    // ---------- Mushaf ----------

    const val ED_ARAB = "ara-quranuthmanihaf"     // Rasm Utsmani, Hafs
    const val ED_ARAB_SIMPLE = "ara-quransimple"  // ejaan imla'i (untuk mencocokkan kutipan)
    const val ED_KEMENAG = "ind-indonesianislam"  // Terjemah Kemenag RI

    val SURAH = listOf(
        "Al-Fatihah", "Al-Baqarah", "Ali 'Imran", "An-Nisa'", "Al-Ma'idah", "Al-An'am", "Al-A'raf", "Al-Anfal", "At-Taubah", "Yunus",
        "Hud", "Yusuf", "Ar-Ra'd", "Ibrahim", "Al-Hijr", "An-Nahl", "Al-Isra'", "Al-Kahf", "Maryam", "Taha",
        "Al-Anbiya'", "Al-Hajj", "Al-Mu'minun", "An-Nur", "Al-Furqan", "Asy-Syu'ara'", "An-Naml", "Al-Qasas", "Al-'Ankabut", "Ar-Rum",
        "Luqman", "As-Sajdah", "Al-Ahzab", "Saba'", "Fatir", "Yasin", "As-Saffat", "Sad", "Az-Zumar", "Gafir",
        "Fussilat", "Asy-Syura", "Az-Zukhruf", "Ad-Dukhan", "Al-Jasiyah", "Al-Ahqaf", "Muhammad", "Al-Fath", "Al-Hujurat", "Qaf",
        "Az-Zariyat", "At-Tur", "An-Najm", "Al-Qamar", "Ar-Rahman", "Al-Waqi'ah", "Al-Hadid", "Al-Mujadilah", "Al-Hasyr", "Al-Mumtahanah",
        "As-Saff", "Al-Jumu'ah", "Al-Munafiqun", "At-Tagabun", "At-Talaq", "At-Tahrim", "Al-Mulk", "Al-Qalam", "Al-Haqqah", "Al-Ma'arij",
        "Nuh", "Al-Jinn", "Al-Muzzammil", "Al-Muddassir", "Al-Qiyamah", "Al-Insan", "Al-Mursalat", "An-Naba'", "An-Nazi'at", "'Abasa",
        "At-Takwir", "Al-Infitar", "Al-Mutaffifin", "Al-Insyiqaq", "Al-Buruj", "At-Tariq", "Al-A'la", "Al-Gasyiyah", "Al-Fajr", "Al-Balad",
        "Asy-Syams", "Al-Lail", "Ad-Duha", "Asy-Syarh (Al-Insyirah)", "At-Tin", "Al-'Alaq", "Al-Qadr", "Al-Bayyinah", "Az-Zalzalah", "Al-'Adiyat",
        "Al-Qari'ah", "At-Takasur", "Al-'Asr", "Al-Humazah", "Al-Fil", "Quraisy", "Al-Ma'un", "Al-Kausar", "Al-Kafirun", "An-Nasr",
        "Al-Lahab", "Al-Ikhlas", "Al-Falaq", "An-Nas"
    )
    private val AYAH_COUNT = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6
    )

    data class Ref(val surah: Int, val from: Int, val to: Int) {
        val key get() = if (from == to) "$surah:$from" else "$surah:$from-$to"
        val label get() = "QS. ${SURAH[surah - 1]} [$surah]: ${if (from == to) "$from" else "$from-$to"}"
    }

    /** "2:153", "2:153-154" → Ref (null bila tidak sah, mis. ayat di luar jumlah ayat surah). */
    fun parseRef(s: String): Ref? {
        val m = Regex("""^\s*(\d{1,3})\s*[:.]\s*(\d{1,3})(?:\s*-\s*(\d{1,3}))?\s*$""").find(s) ?: return null
        val sura = m.groupValues[1].toInt()
        if (sura !in 1..114) return null
        val a = m.groupValues[2].toInt()
        val b = m.groupValues[3].takeIf { it.isNotEmpty() }?.toInt() ?: a
        val max = AYAH_COUNT[sura - 1]
        if (a < 1 || b < a || b > max || b - a > 9) return null
        return Ref(sura, a, b)
    }

    private fun chapterUrls(edition: String, surah: Int) = listOf(
        "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/$edition/$surah.min.json",
        "https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/$edition/$surah.min.json",
        "https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/$edition/$surah.json"
    )

    /** Semua ayat satu surah untuk satu edisi: nomor ayat → teks. */
    suspend fun chapter(context: Context, edition: String, surah: Int): Map<Int, String> {
        val raw = get(context, chapterUrls(edition, surah), "q_${edition}_$surah.json")
        val root = JSONObject(raw)
        val arr = root.optJSONArray("chapter") ?: root.optJSONArray("quran") ?: JSONArray()
        return (0 until arr.length()).associate { i -> arr.getJSONObject(i).let { it.getInt("verse") to it.getString("text") } }
    }

    data class Verse(val ref: Ref, val arabic: String, val translation: String, val simple: String)

    /** Ayat terverifikasi (Arab Utsmani + terjemah Kemenag). Cache memori untuk tampilan cepat. */
    private val verseCache = ConcurrentHashMap<String, Verse>()
    fun cachedVerse(ref: Ref): Verse? = verseCache[ref.key]

    /**
     * Data mushaf memuat spasi keliru antara tanwin fathah terbuka (U+08F0) dan alif sesudahnya
     * ("قِيَٰمࣰ ا"), sehingga alif tampil terpisah. Spasi itu dibuang: "قِيَٰمࣰا".
     */
    internal fun fixUthmani(t: String): String = t.replace(Regex("\u08F0\\s+ا"), "\u08F0ا")

    suspend fun verse(context: Context, ref: Ref): Verse {
        verseCache[ref.key]?.let { return it }
        val (ar, id, simple) = coroutineScope {
            listOf(ED_ARAB, ED_KEMENAG, ED_ARAB_SIMPLE).map { ed -> async { chapter(context, ed, ref.surah) } }.awaitAll()
        }
        val range = ref.from..ref.to
        fun join(m: Map<Int, String>, sep: String, number: Boolean) = range.joinToString(sep) { n ->
            val t = m[n].orEmpty().trim()
            if (number && ref.from != ref.to) "$t ${arabicNumber(n)}" else t
        }
        val v = Verse(
            ref,
            arabic = fixUthmani(join(ar, " ", number = true)),
            translation = range.joinToString(" ") { n -> (if (ref.from != ref.to) "($n) " else "") + cleanTranslation(id[n].orEmpty()) },
            simple = join(simple, " ", number = false)
        )
        verseCache[ref.key] = v
        return v
    }

    private fun arabicNumber(n: Int) = "﴿" + n.toString().map { "٠١٢٣٤٥٦٧٨٩"[it - '0'] }.joinToString("") + "﴾"

    /** Buang nomor catatan kaki terjemah ("…salat.39)" / "…sabar 814") agar terjemah bersih. */
    internal fun cleanTranslation(t: String): String =
        t.replace(Regex("""(?<=[\p{L}.,;:!?'"’)])\s?\d{1,4}\)"""), "")
            .replace(Regex("""(?<=[.,;:!?])\d{1,4}(?=\s|$)"""), "")
            .replace(Regex("""\s{2,}"""), " ").trim()

    // ---------- Penanda {{AYAT s:a}} ----------

    val AYAT_TAG = Regex("""\{\{\s*AYAT\s+([0-9:\s.-]+?)\s*\}\}""", RegexOption.IGNORE_CASE)

    fun refsIn(text: String): List<Ref> = AYAT_TAG.findAll(text).mapNotNull { parseRef(it.groupValues[1]) }.distinctBy { it.key }.toList()

    /** Ganti penanda dengan teks Arab + terjemah + rujukan. Ayat yang belum termuat ditampilkan "memuat…". */
    fun expand(text: String): String = spaceQuotationParagraphs(onOwnLines(AYAT_TAG.replace(previewNukil(text)) { m ->
        val ref = parseRef(m.groupValues[1]) ?: return@replace "⚠️ (rujukan ayat tidak valid: ${m.groupValues[1].trim()})"
        val v = cachedVerse(ref) ?: return@replace "⏳ Memuat ${ref.label} dari mushaf…"
        "$BLOCK_START${v.arabic}\n${v.translation}\n(${ref.label})$BLOCK_END"
    }))

    /** Satu baris kosong pada peralihan aksara di badan jawaban; metadata sumber tetap utuh. */
    internal fun spaceQuotationParagraphs(text: String): String {
        val body = text.substringBefore(PenaAi.SOURCES_HEADER)
        val lines = body.lines()
        val out = mutableListOf<String>()
        var previousArabic: Boolean? = null
        var blanks = 0
        for (line in lines) {
            if (line.isBlank()) { blanks++; continue }
            val first = line.firstOrNull(Char::isLetter)
            val arabic = first != null && Character.UnicodeScript.of(first.code) == Character.UnicodeScript.ARABIC
            val gap = if (previousArabic != null && previousArabic != arabic) 1 else blanks
            repeat(gap) { out.add("") }
            out.add(line)
            previousArabic = arabic
            blanks = 0
        }
        repeat(blanks) { out.add("") }
        return out.joinToString("\n") + text.removePrefix(body)
    }

    private const val BLOCK_START = "\u2063\u2060"
    private const val BLOCK_END = "\u2060\u2063"

    /**
     * Ayat/nukilan yang ditulis AI di tengah kalimat ("firman Allah {{AYAT 4:1}}, yang …") dipindah ke barisnya
     * sendiri, agar huruf Arab tidak bercampur dengan huruf Latin dalam satu baris.
     */
    internal fun onOwnLines(text: String): String {
        if (!text.contains(BLOCK_START)) return text
        val sb = StringBuilder()
        var i = 0
        while (i < text.length) {
            val s = text.indexOf(BLOCK_START, i)
            if (s < 0) { sb.append(text, i, text.length); break }
            val e = text.indexOf(BLOCK_END, s).let { if (it < 0) text.length else it }
            sb.append(text, i, s)
            val before = sb.trimEnd(' ', '\t')
            sb.setLength(before.length)
            if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
            sb.append(text, s + BLOCK_START.length, e)
            i = (e + BLOCK_END.length).coerceAtMost(text.length)
            // sisa kalimat sesudahnya (mis. ", yang mengingatkan …") turun ke baris baru
            while (i < text.length && (text[i] == ' ' || text[i] == ',' )) i++
            if (i < text.length && text[i] == '.' && (i + 1 == text.length || text[i + 1].isWhitespace())) {
                i++
                while (i < text.length && (text[i] == ' ' || text[i] == '\t')) i++
            }
            if (i < text.length && text[i] != '\n') sb.append('\n')
        }
        return sb.toString()
    }

    // ---------- Tafsir ----------

    data class TafsirEdition(val slug: String, val name: String, val arabic: Boolean)

    /** Halaman tafsir aslinya di web (tafsir.app; At-Tafsir Al-Wasith di quran.com). */
    fun tafsirUrl(slug: String, surah: Int, ayah: Int): String? {
        val app = mapOf(
            "ar-tafsir-al-jalalayn" to "jalalayn", "ar-tafsir-al-tabari" to "tabari", "ar-tafseer-al-qurtubi" to "qurtubi",
            "ar-tafsir-ibn-kathir" to "ibn-katheer", "ar-tafsir-al-baghawi" to "baghawi", "tafsir-al-razi" to "alrazi",
            "tafsir-al-baydawi" to "albaydawee", "tafsir-al-nasafi" to "alnasafi", "tafsir-al-alusi" to "alaloosi"
        )
        app[slug]?.let { return "https://tafsir.app/$it/$surah/$ayah" }
        if (slug == "ar-tafsir-al-wasit") return "https://quran.com/$surah/$ayah/tafsirs/ar-tafsir-al-wasit"
        return null
    }

    /** Dari baris sumber lama "Tafsir Ath-Thabari atas QS. Al-Kahf [18]: 66" → tautan tafsirnya. */
    fun tafsirUrlFromTitle(title: String): String? {
        val m = Regex("""^(.+?) atas QS\. .*\[(\d+)\]: (\d+)""").find(title.trim()) ?: return null
        val ed = TAFSIR.firstOrNull { it.name == m.groupValues[1].trim() } ?: return null
        return tafsirUrl(ed.slug, m.groupValues[2].toInt(), m.groupValues[3].toInt())
    }

    /** Tafsir mu'tabar Ahlussunnah wal Jamaah saja (tafsir dari tokoh yang dilarang tidak disediakan). */
    val TAFSIR = listOf(
        TafsirEdition("ar-tafsir-al-jalalayn", "Tafsir Al-Jalalain", true),
        TafsirEdition("ar-tafsir-al-tabari", "Tafsir Ath-Thabari", true),
        TafsirEdition("ar-tafseer-al-qurtubi", "Tafsir Al-Qurthubi", true),
        TafsirEdition("ar-tafsir-ibn-kathir", "Tafsir Ibnu Katsir", true),
        TafsirEdition("ar-tafsir-al-baghawi", "Tafsir Al-Baghawi", true),
        TafsirEdition("tafsir-al-razi", "Tafsir Ar-Razi (Mafatih al-Ghaib)", true),
        TafsirEdition("tafsir-al-baydawi", "Tafsir Al-Baidhawi", true),
        TafsirEdition("tafsir-al-nasafi", "Tafsir An-Nasafi", true),
        TafsirEdition("tafsir-al-alusi", "Tafsir Al-Alusi (Ruh al-Ma'ani)", true),
        TafsirEdition("ar-tafsir-al-wasit", "At-Tafsir Al-Wasith (Thanthawi)", true)
    )

    suspend fun tafsir(context: Context, slug: String, surah: Int, ayah: Int): String {
        val urls = listOf(
            "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$slug/$surah/$ayah.json",
            "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/$slug/$surah/$ayah.json"
        )
        val raw = get(context, urls, "t_${slug}_${surah}_$ayah.json")
        return stripHtml(JSONObject(raw).optString("text")).trim()
    }

    // ---------- Kitab (turath.io) ----------

    /**
     * Pengarang yang terafiliasi Wahabi (termasuk yang dilarang pengguna). Hasil dari mereka selalu dibuang;
     * kitab dari pengarang lain boleh dipakai.
     */
    private val BANNED_AUTHORS = listOf(
        "ابن تيمية", "ابن تيميه", "ابن القيم", "ابن قيم", "قيم الجوزية", "الألباني", "الالباني", "ابن باز", "عبد العزيز بن باز",
        "محمد بن عبد الوهاب", "ابن عبد الوهاب", "عبد الوهاب النجدي", "ابن عثيمين", "العثيمين", "الفوزان", "السعدي", "ابن جبرين",
        "الوادعي", "مقبل بن هادي", "المدخلي", "آل الشيخ", "بكر أبو زيد", "اللجنة الدائمة", "ابن حميد", "محمد الأمين الشنقيطي",
        "الراجحي", "عبد المحسن العباد", "صالح آل", "المنجد", "ابن بدران", "عبد الرحمن بن حسن", "سليمان بن عبد الله", "حمود التويجري",
        "ابن سحمان", "ابن عتيق", "أبا بطين", "ابن غنام", "مشهور حسن", "سليم الهلالي", "علي الحلبي", "عبد الله الغنيمان",
        "عبد اللطيف آل الشيخ", "محمد بن إبراهيم آل الشيخ", "حمد بن ناصر", "ابن معمر", "عبد الله بن قعود", "عبد الرزاق عفيفي",
        "هيئة كبار العلماء", "الحويني", "أبو إسحاق الحويني", "مصطفى العدوي", "محمد إسماعيل المقدم", "سفر الحوالي", "سلمان العودة",
        "ناصر العقل", "البراك", "عبد الكريم الخضير", "الخضير", "سليمان العلوان", "عبد الله بن عقيل", "محمد حامد الفقي",
        "عبد الرزاق البدر", "عبد المحسن البدر", "عبد السلام بن برجس", "محمد بن هادي", "عبيد الجابري", "صالح السحيمي",
        "زيد المدخلي", "أحمد النجمي", "صالح اللحيدان", "عبد الله بن جبرين", "عبد العزيز الراجحي", "عبد الله الجبرين",
        "ابن عبد الهادي", "صديق حسن خان", "القنوجي", "المباركفوري", "شمس الحق العظيم", "محمد رشيد رضا", "محمد خليل هراس",
        "عبد الرحمن الدوسري", "أبو بكر الجزائري", "عبد الرحمن بن ناصر", "ابن سعدي", "عبد الله البسام", "عطية سالم",
        "ابن ضويان", "محمد بن عبد اللطيف", "عبد الله بن حميد", "دار الإفتاء السعودية", "ابن منيع", "الشثري", "ابن غديان"
    )

    internal fun authorAllowed(name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty()) return false
        return BANNED_AUTHORS.none { n.contains(it) }
    }

    private val LATIN_READING = Regex("""[\p{IsLatin}\p{M} ʿʾ'’.-]+""")

    data class KitabHit(
        val bookId: Int, val pageId: Int, val book: String, val author: String, val authorId: Int,
        val vol: String, val page: String, val text: String,
        val catId: Int = 0,
        /** Teks halaman utuh (untuk pemeriksaan kutipan); [text] hanya potongannya. */
        val full: String = text
    ) {
        val url get() = shamelaUrl(bookId, pageId)
        val citation get() = buildString {
            append(book); append(" — "); append(author)
            if (vol.isNotBlank() && vol != "0") append(", juz $vol")
            if (page.isNotBlank() && page != "0") append(", hlm. $page")
        }
        // Ejaan judul dan pengarang dicocokkan dengan katalog manuskrip Chester Beatty.
        val readerCitation: String get() {
            if (book.trim() != "حسن التنبه لما ورد في التشبه" || author.trim() != "نجم الدين الغزي") return arabicCitation
            return latinCitation("Najm al-Dīn al-Ghazzī", "Ḥusn al-Tanabbuh limā Warada fī al-Tasyabbuh")
        }

        internal fun checkedLatinCitation(row: JSONObject): String? {
            if (row.optString("kitab") != book || row.optString("pengarang") != author) return null
            fun reading(key: String, original: String): String? {
                val value = row.optString(key).trim()
                if (value.length !in 2..(original.length * 4 + 10)) return null
                return value.takeIf { LATIN_READING.matches(it) && it.any(Char::isLetter) }
            }
            val title = reading("kitabLatin", book) ?: return null
            val name = reading("pengarangLatin", author) ?: return null
            return latinCitation(name, title)
        }

        private fun latinCitation(name: String, title: String) = buildString {
            append("(").append(name).append(", ").append(title)
            if (vol.isNotBlank() && vol != "0") append(", juz ").append(vol)
            if (page.isNotBlank() && page != "0") append(", hlm. ").append(page)
            append(")")
        }
        /** Rujukan seluruhnya berhuruf Arab (satu baris, tanpa campuran Latin). */
        val arabicCitation get() = buildString {
            append("("); append(book); append(" — "); append(author)
            if (vol.isNotBlank() && vol != "0") append("، ج ").append(toArabicDigits(vol))
            if (page.isNotBlank() && page != "0") append("، ص ").append(toArabicDigits(page))
            append(")")
        }
    }

    internal fun toArabicDigits(s: String) = s.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")

    /** Sumber berlabel untuk penanda {{NUKIL}}. */
    data class Labeled(val citation: String, val text: String, val url: String?)

    // Penanda lengkap "{{NUKIL K3|…}}", juga yang lupa ditutup (berakhir di ujung baris/tanda "}")
    private val NUKIL_TAG = Regex("""\{\{\s*NUKIL\s+([KTH]\d+)\s*[|:]\s*([^\n}]*?)\s*(?:\}\}|\}|(?=\n)|$)""")

    /**
     * Cari [quote] di halaman [page] (abaikan harakat/ejaan) dan kembalikan potongan ASLI halaman itu,
     * dari kata pertama sampai kata terakhir kutipan. Null bila tidak ditemukan.
     */
    /** Buang nomor catatan kaki "(١)" / "[2]" dan tanda baca yatim di tepi nukilan. */
    internal fun cleanQuote(t: String): String = t
        .replace(Regex("""\s*[(\[][٠-٩0-9]{1,3}[)\]]"""), "")
        .replace(Regex("""\s+([.،؛:؟!])"""), "$1")
        .replace(Regex("""[ \t]{2,}"""), " ")
        .trim().trim(':', '،', '؛', ',', ';', '-', ' ').trim()

    internal fun locate(page: String, quote: String): String? {
        val q = normalizeArabic(quote).split(' ').filter { it.isNotBlank() }
        if (q.size < 3) return null
        val toks = Regex("""\S+""").findAll(page).map { it to normalizeArabic(it.value).replace(" ", "") }
            .filter { it.second.isNotBlank() }.toList()
        if (toks.size < 3) return null
        val w = toks.map { it.second }
        var span: Pair<Int, Int>? = null
        // 1) Awal & akhir kutipan cocok persis
        val head = q.take(3); val tail = q.takeLast(3)
        loop@ for (i in 0..(w.size - 3)) {
            if (w[i] != head[0] || w[i + 1] != head[1] || w[i + 2] != head[2]) continue
            val maxEnd = minOf(w.size - 1, i + (q.size * 3) / 2 + 6)
            for (j in (i + 2)..maxEnd) {
                if (w[j] == tail[2] && w[j - 1] == tail[1] && w[j - 2] == tail[0]) { span = i to j; break@loop }
            }
        }
        // 2) Tidak persis (AI melompati/mengubah kata): cari jendela halaman yang paling mirip (≥ 70% kata sama)
        if (span == null) {
            val win = q.size + 4
            var best = -1; var bestScore = 0
            for (i in 0..maxOf(0, w.size - q.size)) {
                val bag = w.subList(i, minOf(w.size, i + win)).groupingBy { it }.eachCount().toMutableMap()
                var score = 0
                for (x in q) { val c = bag[x] ?: 0; if (c > 0) { score++; bag[x] = c - 1 } }
                if (score > bestScore) { bestScore = score; best = i }
            }
            if (best < 0 || bestScore * 10 < q.size * 7) return null
            val end = minOf(w.size, best + win)
            val firstSet = q.take(3).toSet(); val lastSet = q.takeLast(3).toSet()
            val a = (best until end).firstOrNull { w[it] in firstSet } ?: best
            val b = (end - 1 downTo a).firstOrNull { w[it] in lastSet } ?: (end - 1)
            span = a to b
        }
        val (i, j) = span
        var start = toks[i].first.range.first
        var stop = toks[j].first.range.last + 1
        // 3) Rapikan ke batas klausa TERDEKAT saja (paling jauh 4 kata), agar nukilan tetap sepadan
        //    dengan bagian yang diterjemahkan AI — tidak menyeret kalimat lain yang tak diterjemahkan.
        val marks = charArrayOf('.', '؟', '!', '،', '؛', ':', ',', ';', '\n')
        fun words(t: String) = t.trim().split(Regex("""\s+""")).count { it.isNotBlank() }
        val back = page.lastIndexOfAny(marks, (start - 1).coerceAtLeast(0))
        val before = if (back >= 0) page.substring(back + 1, start) else page.substring(0, start)
        if (words(before) in 1..4) start = if (back >= 0) back + 1 else 0
        if (stop > 0 && page[stop - 1] !in marks) {
            val fwd = page.indexOfAny(marks, stop)
            val after = if (fwd >= 0) page.substring(stop, fwd) else page.substring(stop)
            if (words(after) <= 4) stop = if (fwd < 0) page.length else if (page[fwd] in ".؟!") fwd + 1 else fwd
        }
        return cleanQuote(page.substring(start, stop))
    }

    private val translatedQuote = Regex(NUKIL_TAG.pattern + """(?:[ \t]*\r?\n[ \t]*Artinya:[ \t]*([^\r\n]+))?""")
    private val manualCitation = Regex("""(?im)^\s*\((?:Tafsir\b[^()\n]*|[^()\n]*\b(?:juz|hlm\.)\s*\d[^()\n]*)\)\s*$""")

    internal fun hasRepeatedCitation(text: String): Boolean = translatedQuote.findAll(text).any { quote ->
        val after = text.substring(quote.range.last + 1).trimStart().lineSequence()
        val following = after.take(4).takeWhile { !it.startsWith("{{") }.toList()
        following.firstOrNull { it.isNotBlank() }?.let { manualCitation.matches(it.trim()) } == true ||
            (quote.groups[3] == null && following.filter(String::isNotBlank).getOrNull(1)?.let { manualCitation.matches(it.trim()) } == true)
    }

    data class NukilResult(val text: String, val unresolved: List<String>)

    /**
     * Pasang setiap {{NUKIL K3|…}}: teks Arab persis dari halaman sumbernya + rujukan. Bila teks ternyata
     * ada di sumber lain, rujukannya ikut dipindah ke sumber itu. Yang tidak ditemukan di sumber mana pun dibuang.
     */
    fun resolveNukil(text: String, labeled: Map<String, Labeled>): NukilResult {
        val unresolved = mutableListOf<String>()
        val out = translatedQuote.replace(text) { m ->
            val label = m.groupValues[1]; val quote = m.groupValues[2].trim()
            val order = listOfNotNull(labeled[label]?.let { label to it }) + labeled.filterKeys { it != label }.toList()
            for ((_, src) in order) {
                val exact = locate(src.text, quote) ?: continue
                val translation = m.groups[3]?.value?.trim()
                val excerpt = if (translation == null) exact else "$exact\nArtinya: $translation"
                return@replace "$BLOCK_START$excerpt\n${src.citation}$BLOCK_END"
            }
            unresolved += quote
            ""
        }
        return NukilResult(onOwnLines(out).replace(Regex("\n{3,}"), "\n\n"), unresolved)
    }

    /** Tampilan sementara saat jawaban masih mengalir: penanda {{NUKIL}} ditampilkan sebagai teks Arabnya. */
    fun previewNukil(text: String): String = NUKIL_TAG.replace(text) { "$BLOCK_START${it.groupValues[2].trim()}$BLOCK_END" }

    /** Buang nomor urut/nomor hadis di awal baris ibarat (mis. "١٢٦٦ - ٣٩١٧ - وقال:" → "وقال:"). */
    internal fun cleanIbarat(s: String): String =
        s.lines()
            // Penilaian Al-Albani yang disisipkan di sebagian cetakan kitab hadis (mis. "[حكم الألباني] : صحيح") dibuang
            .filterNot { it.contains("الألباني") || it.contains("الالباني") }
            .joinToString("\n") { line ->
            line.replace(Regex("""^\s*(?:[(\[]?[0-9\u0660-\u0669]+[)\]]?\s*[-–—/.:]\s*)+"""), "").trimEnd()
        }.replace(Regex("\n{3,}"), "\n\n").trim()

    internal fun stripHtml(s: String): String =
        s.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace(Regex("[ \\t]{2,}"), " ").trim()

    internal fun parseTurath(raw: String): List<KitabHit> {
        val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val meta = runCatching { JSONObject(o.optString("meta")) }.getOrNull() ?: return@mapNotNull null
            val author = meta.optString("author_name")
            if (!authorAllowed(author)) return@mapNotNull null
            val text = cleanIbarat(stripHtml(o.optString("text").ifBlank { o.optString("snip") }))
            if (text.length < 40) return@mapNotNull null
            KitabHit(
                o.optInt("book_id"), meta.optInt("page_id"), meta.optString("book_name"), author, o.optInt("author_id"),
                meta.optString("vol"), meta.optString("page"), text.take(1400),
                catId = o.optInt("cat_id"), full = text
            )
        }
    }

    /**
     * Ulama kontemporer (wafat setelah 1350 H atau masih hidup) yang jelas Aswaja. Penulis modern lain
     * tidak dipakai, karena sebagian besar penulis kontemporer di katalog Turath berhaluan Wahabi/Salafi
     * dan namanya tidak mungkin didaftar satu per satu.
     */
    private val MODERN_ASWAJA = listOf(
        "هاشم أشعري", "ياسين الفاداني", "الفاداني", "علوي المالكي", "محمد بن علوي", "الكوثري", "الغماري", "البوطي",
        "الزحيلي", "علي جمعة", "الهرري", "حسن السقاف", "حسن بن علي السقاف", "النبهاني", "عبد الحليم محمود", "الشعراوي",
        "ابن عاشور", "محمد الخضر حسين", "محمود خطاب السبكي", "الجزيري", "الصابوني", "عمر بن حفيظ", "الجفري",
        "عبد الله بن بيه", "ابن بيه", "أحمد الطيب", "أبو غدة", "محمد عوامة", "نور الدين عتر", "مصطفى الخن", "مصطفى البغا",
        "البغا", "محمود سعيد ممدوح", "عبد الله سراج الدين", "محمد زكي إبراهيم", "يوسف خطار", "محمد هشام البرهاني",
        "الحبيب علي", "محمد الحامد", "أبو زهرة", "عبد الوهاب خلاف", "محمد بخيت المطيعي", "المطيعي", "سلامة القضاعي",
        "يوسف الدجوي", "الدجوي", "محمد زاهد", "إحسان جمفس", "إحسان دحلان", "محفوظ الترمسي", "نووي الجاوي", "محمد مختار"
    )

    private val authorDeath = ConcurrentHashMap<Int, Int>()

    private fun arabicDigits(s: String): Int? =
        s.map { c -> if (c in '٠'..'٩') ('0' + (c - '٠')) else c }.joinToString("").filter { it.isDigit() }.toIntOrNull()

    /** Tahun wafat (Hijriah) pengarang dari Turath; 0 bila tidak tercatat/masih hidup. */
    private suspend fun deathYear(context: Context, authorId: Int): Int {
        authorDeath[authorId]?.let { return it }
        val y = runCatching {
            val raw = get(context, listOf("https://api.turath.io/author?id=$authorId&ver=3"), "a_$authorId.json")
            arabicDigits(JSONObject(raw).optString("death")) ?: 0
        }.getOrDefault(-1)
        if (y >= 0) authorDeath[authorId] = y
        return y
    }

    /** Ulama terdahulu (wafat ≤ 1350 H) boleh, kecuali daftar terlarang; penulis kontemporer hanya yang jelas Aswaja. */
    internal fun authorOk(name: String, death: Int): Boolean {
        if (!authorAllowed(name)) return false
        if (death in 1..1350) return true
        return MODERN_ASWAJA.any { name.contains(it) }
    }

    /** Kategori Turath. */
    const val CAT_SUNNAH = 6
    const val CAT_SYAFII = 16

    /** Kitab fikih Syafi'i yang lazim dikaji di pesantren (ID Turath = ID Maktabah Syamilah); diutamakan. */
    val PESANTREN_BOOKS = setOf(
        35120, 11327, 963, 6121, 6140, 6146, 9059, 3565, 11444, 12036, 21598, 21599, 21603, 21843, 11468, 30130,
        2186, 499, 12096, 9973, 26535, 1655, 1142, 9851, 6157, 21848, 37344, 9472, 1956, 10639,
        // Akidah Asy'ariyah & akhlak/tasawuf mu'tabar: Qawa'id al-'Aqa'id & al-Iqtishad (al-Ghazali), Luma' al-Adillah
        // (al-Juwaini), al-Farq baina al-Firaq, Tabyin Kadzib al-Muftari, Qut al-Qulub, Adab an-Nufus & Risalah
        // al-Mustarsyidin (al-Muhasibi), Mizan al-'Amal, ar-Risalah al-Qusyairiyah, Tanbih al-Ghafilin (as-Samarqandi),
        // Bidayat al-Hidayah, Bustan al-'Arifin, al-Ghunyah, az-Zawajir, at-Tibyan, Riyadh ash-Shalihin, al-Adzkar
        6397, 9217, 6398, 6520, 6549, 482, 6853, 6871, 9264, 9953, 10488, 12718, 12719, 17817, 21629, 1969, 2348, 12014, 13566
    )

    /** Kitab hadis induk: Kutubus Sittah, Muwaththa', Musnad Ahmad, Mustadrak. */
    val HADITH_BOOKS = setOf(
        735, 1284, 1681, 1376, 1727, 711, 1726, 654, 117359, 1435, 1363, 7895, 829, 1339, 1198, 1194, 98138,
        1699, 28107, 25794, 98139, 2266, 1200, 1424
    )

    /** Urutan: kitab pesantren, kitab hadis induk, fikih Syafi'i, lainnya. */
    internal fun rank(hits: List<KitabHit>): List<KitabHit> = hits.sortedBy { h ->
        when {
            h.bookId in PESANTREN_BOOKS -> 0
            h.bookId in HADITH_BOOKS -> 1
            h.catId == CAT_SYAFII -> 2
            else -> 3
        }
    }

    suspend fun searchKitab(context: Context, query: String, catId: Int? = null): List<KitabHit> = coroutineScope {
        val q = URLEncoder.encode(query, "UTF-8")
        val cat = catId?.let { "&cat_id=$it" }.orEmpty()
        val raw = get(context, listOf("https://api.turath.io/search?q=$q&ver=3$cat"), "k_${catId ?: 0}_$q".take(120), persist = false)
        val hits = parseTurath(raw).take(16)
        val deaths = hits.map { it.authorId }.distinct()
            .map { id -> async { id to deathYear(context, id) } }.awaitAll().toMap()
        rank(hits.filter { h -> deaths[h.authorId]?.let { it >= 0 && authorOk(h.author, it) } ?: false })
    }

    /** Hadis dicari di kitab-kitab sunnah; kitab induk didahulukan. */
    suspend fun searchHadith(context: Context, matan: String): List<KitabHit> =
        searchKitab(context, matan, CAT_SUNNAH).sortedBy { if (it.bookId in HADITH_BOOKS) 0 else 1 }

    // ---------- Pemeriksaan kutipan Arab ----------

    // ---------- Pengenal ayat Al-Qur'an (agar ayat tidak dinisbatkan sebagai perkataan ulama) ----------

    @Volatile private var quranIndex: List<Triple<Int, Int, String>>? = null

    /** Seluruh ayat (ejaan imla'i) yang dinormalkan; diunduh sekali lalu disimpan di HP. */
    private suspend fun quranIndex(context: Context): List<Triple<Int, Int, String>> {
        quranIndex?.let { return it }
        val key = "quran_simple_all"
        val raw = get(context, listOf(
            "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/ara-quransimple.min.json",
            "https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/ara-quransimple.min.json"
        ), key)
        memory.remove(key) // teks mentah tidak perlu disimpan di memori
        val arr = JSONObject(raw).getJSONArray("quran")
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Triple(o.getInt("chapter"), o.getInt("verse"), normalizeArabic(o.getString("text")))
        }
        quranIndex = list
        return list
    }

    /** Bila [quote] adalah (potongan) ayat Al-Qur'an, kembalikan "surah:ayat"; selain itu null. */
    suspend fun ayahOf(context: Context, quote: String): String? {
        val pr = probe(quote)
        if (pr.split(' ').size < 3) return null
        val idx = runCatching { quranIndex(context) }.getOrNull() ?: return null
        // Ulama sering menyelipkan potongan ayat di tengah penjelasannya: baru dianggap ayat bila
        // hampir seluruh kata kutipan (≥ 80%) berasal dari ayat itu (atau ayat sesudahnya)
        val words = normalizeArabic(quote).split(' ').filter { it.isNotBlank() }
        for ((i, v) in idx.withIndex()) {
            if (!v.third.contains(pr)) continue
            val pool = (v.third + " " + (idx.getOrNull(i + 1)?.third ?: "")).split(' ').toSet()
            val inAyah = words.count { it in pool }
            if (inAyah * 10 >= words.size * 8) return "${v.first}:${v.second}"
        }
        return null
    }

    /** Huruf Arab tanpa harakat/tatwil, alif/ya/ta marbuthah diseragamkan, tanda baca dibuang. */
    internal fun normalizeArabic(s: String): String = s
        .replace(Regex("[\u064B-\u065F\u0670\u0640\u06D6-\u06ED]"), "")
        .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه').replace('ؤ', 'و').replace('ئ', 'ي')
        .replace(Regex("[^\u0621-\u064A\\s]"), " ")
        .replace(Regex("\\s+"), " ").trim()

    /** Baris teks Arab (hadis/ibarat) yang ditulis AI sendiri, paling banyak [max]. Ayat bertanda tidak ikut. */
    internal fun arabicQuotes(answer: String, max: Int = 8): List<String> =
        answer.lines().map { it.trim() }
            .filter { line ->
                if (line.contains("{{AYAT")) return@filter false
                if (line.startsWith("(") && line.endsWith(")")) return@filter false // baris rujukan
                val letters = line.count { it.isLetter() }
                val arabic = line.count { it in '\u0600'..'\u06FF' }
                letters > 0 && arabic * 10 >= letters * 7 && normalizeArabic(line).split(' ').count { it.length > 1 } >= 4
            }
            .distinctBy { normalizeArabic(it) }
            .take(max)

    /** Potongan 5 kata dari tengah kutipan (bagian yang paling khas). */
    internal fun probe(quote: String): String {
        val w = normalizeArabic(quote).split(' ').filter { it.isNotBlank() }
        if (w.size <= 5) return w.joinToString(" ")
        val start = ((w.size - 5) / 2).coerceAtLeast(0)
        return w.subList(start, start + 5).joinToString(" ")
    }

    data class QuoteCheck(val found: List<KitabHit>, val missing: List<String>)

    /**
     * Periksa setiap kutipan Arab di [answer]: sudah ada di sumber yang dibaca ([known]) → aman;
     * bila belum, cari di Turath (kitab umum dan kitab hadis). Yang ketemu ditambahkan sebagai rujukan,
     * yang tidak ketemu dikembalikan sebagai [QuoteCheck.missing].
     */
    suspend fun verifyQuotes(context: Context, answer: String, known: List<String>): QuoteCheck = coroutineScope {
        val knownNorm = known.map { normalizeArabic(it) }
        val quotes = arabicQuotes(answer)
        val results = quotes.map { q ->
            async {
                val pr = probe(q)
                if (pr.isBlank() || knownNorm.any { it.contains(pr) }) return@async q to (true to null)
                val hits = runCatching {
                    val a = async { runCatching { searchKitab(context, pr) }.getOrDefault(emptyList()) }
                    val b = async { runCatching { searchHadith(context, pr) }.getOrDefault(emptyList()) }
                    rank(b.await() + a.await())
                }.getOrDefault(emptyList())
                val hit = hits.firstOrNull { normalizeArabic(it.full).contains(pr) }
                q to ((hit != null) to hit)
            }
        }.awaitAll()
        QuoteCheck(
            found = results.mapNotNull { it.second.second }.distinctBy { it.bookId to it.pageId },
            missing = results.filter { !it.second.first }.map { it.first }
        )
    }


    /** Laman utama rujukan: Maktabah Syamilah (ID buku & halaman sama dengan Turath). */
    fun shamelaUrl(bookId: Int, pageId: Int) = "https://shamela.ws/book/$bookId/$pageId"

    /** (buku, halaman) dari tautan Syamilah atau Turath (lama maupun baru). */
    fun bookRef(url: String): Pair<String, String>? {
        Regex("""shamela\.ws/book/(\d+)/(\d+)""").find(url)?.let { return it.groupValues[1] to it.groupValues[2] }
        Regex("""turath\.io/book/(\d+)\?page=(\d+)""").find(url)?.let { return it.groupValues[1] to it.groupValues[2] }
        return null
    }

    /** Tautan kitab di riwayat lama (Turath) diarahkan ke Syamilah. */
    fun primaryUrl(url: String): String = bookRef(url)?.let { (b, pg) -> "https://shamela.ws/book/$b/$pg" } ?: url

    data class Mirror(val name: String, val note: String, val url: String)

    /** Judul kitab untuk pencarian: tanpa nama pengarang, keterangan cetakan ("- ط ..."), dan judul kedua ("= ..."). */
    internal fun searchTitle(title: String): String =
        title.substringBefore(" — ").substringBefore(" = ").substringBefore(" - ط").substringBefore(" ط ").trim()

    /**
     * Portal lain untuk memeriksa rujukan Turath yang sama. ID buku dan halaman Turath sama dengan Maktabah
     * Syamilah, jadi Syamilah dibuka tepat di halaman yang sama; portal lain dicari menurut judul kitab.
     */
    fun mirrors(url: String, title: String): List<Mirror> {
        val (book, page) = bookRef(url) ?: return emptyList()
        val q = URLEncoder.encode(searchTitle(title), "UTF-8").replace("+", "%20")
        return listOf(
            Mirror("Turath", "Halaman yang sama", "https://turath.io/book/$book?page=$page"),
            Mirror("Maktabah Waqfiyyah", "Cari naskah PDF (cetakan asli)", "https://waqfeya.net/search?q=$q&type=book"),
            Mirror("Jāmiʿ al-Kutub al-Islāmiyyah", "Cari kitab di KetabOnline", "https://ketabonline.com/ar/books?q=$q"),
            Mirror("Arabic Collections Online (NYU)", "Cari cetakan lama yang dipindai", "https://aco.dlib.nyu.edu/search?q=$q")
        )
    }
}
