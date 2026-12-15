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
 * - Kitab: pencarian ibarat di perpustakaan turath.io, HANYA dari pengarang yang ada di daftar ulama
 *   mu'tabar Ahlussunnah wal Jamaah; pengarang yang dilarang pengguna selalu dibuang.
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
            arabic = join(ar, " ", number = true),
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
    fun expand(text: String): String = AYAT_TAG.replace(text) { m ->
        val ref = parseRef(m.groupValues[1]) ?: return@replace "⚠️ (rujukan ayat tidak valid: ${m.groupValues[1].trim()})"
        val v = cachedVerse(ref) ?: return@replace "⏳ Memuat ${ref.label} dari mushaf…"
        "${v.arabic}\n${v.translation}\n(${ref.label})"
    }

    // ---------- Tafsir ----------

    data class TafsirEdition(val slug: String, val name: String, val arabic: Boolean)

    /** Tafsir mu'tabar Ahlussunnah wal Jamaah saja (tafsir dari tokoh yang dilarang tidak disediakan). */
    val TAFSIR = listOf(
        TafsirEdition("in-tafsir-jalalayn", "Tafsir Jalalain (Indonesia)", false),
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

    /** Pengarang mu'tabar Aswaja (cocok sebagian nama Arab). Hanya hasil dari pengarang ini yang dipakai. */
    private val ALLOWED_AUTHORS = listOf(
        "البخاري", "مسلم بن الحجاج", "أبو داود", "الترمذي", "النسائي", "ابن ماجه", "مالك بن أنس", "الشافعي", "أحمد بن حنبل",
        "الدارمي", "الطبراني", "البيهقي", "الحاكم", "ابن حبان", "ابن خزيمة", "الدارقطني", "الهيثمي", "عبد الرزاق", "ابن أبي شيبة",
        "النووي", "ابن حجر", "السيوطي", "الغزالي", "القرطبي", "الطبري", "ابن كثير", "الرازي", "البغوي", "البيضاوي", "النسفي",
        "الآلوسي", "أبو السعود", "الثعالبي", "السمرقندي", "الماوردي", "ابن عطية", "ابن جزي", "المحلي", "الواحدي", "ابن الجوزي",
        "القشيري", "السلمي", "أبو نعيم", "ابن أبي الدنيا", "الخطيب البغدادي", "ابن عبد البر", "القاضي عياض", "ابن بطال", "العيني",
        "القسطلاني", "المناوي", "الزبيدي", "السبكي", "زكريا الأنصاري", "الشربيني", "الرملي", "الهيتمي", "البجيرمي", "البيجوري",
        "الباجوري", "الدسوقي", "الدردير", "الصاوي", "الخرشي", "الحطاب", "ابن عابدين", "الكاساني", "السرخسي", "ابن نجيم", "الزيلعي",
        "ابن الهمام", "المرغيناني", "ابن قدامة", "البهوتي", "المرداوي", "الشاطبي", "القرافي", "ابن رشد", "الجويني", "الآمدي",
        "الباقلاني", "الأشعري", "الماتريدي", "التفتازاني", "الإيجي", "الجرجاني", "السنوسي", "اللقاني", "ابن عطاء الله", "الشعراني",
        "الجيلاني", "زروق", "الحداد", "نووي الجاوي", "نووي بن عمر", "الترمسي", "هاشم أشعري", "الفاداني", "النبهاني", "علوي المالكي",
        "الكوثري", "الشنواني", "الدمياطي", "البكري", "ابن هشام", "القاري", "ملا علي", "ابن الملقن", "الزركشي", "العراقي", "السخاوي"
    )

    /** Pengarang yang dilarang pengguna (dan tokoh/lembaga Wahabi). Selalu dibuang, walau cocok daftar di atas. */
    private val BANNED_AUTHORS = listOf(
        "ابن تيمية", "ابن تيميه", "ابن القيم", "ابن قيم", "قيم الجوزية", "الألباني", "الالباني", "ابن باز", "عبد العزيز بن باز",
        "محمد بن عبد الوهاب", "ابن عبد الوهاب", "عبد الوهاب النجدي", "ابن عثيمين", "العثيمين", "الفوزان", "السعدي", "ابن جبرين",
        "الوادعي", "مقبل بن هادي", "المدخلي", "آل الشيخ", "بكر أبو زيد", "اللجنة الدائمة", "ابن حميد", "محمد الأمين الشنقيطي",
        "الراجحي", "عبد المحسن العباد", "صالح آل", "المنجد", "ابن بدران", "عبد الرحمن بن حسن", "سليمان بن عبد الله", "حمود التويجري",
        "ابن سحمان", "ابن عتيق", "أبا بطين", "ابن غنام", "مشهور حسن", "سليم الهلالي", "علي الحلبي", "عبد الله الغنيمان"
    )

    internal fun authorAllowed(name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty()) return false
        if (BANNED_AUTHORS.any { n.contains(it) }) return false
        return ALLOWED_AUTHORS.any { n.contains(it) }
    }

    data class KitabHit(
        val bookId: Int, val pageId: Int, val book: String, val author: String,
        val vol: String, val page: String, val text: String
    ) {
        val url get() = "https://app.turath.io/book/$bookId?page=$pageId"
        val citation get() = buildString {
            append(book); append(" — "); append(author)
            if (vol.isNotBlank() && vol != "0") append(", juz $vol")
            if (page.isNotBlank() && page != "0") append(", hlm. $page")
        }
    }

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
            val text = stripHtml(o.optString("text").ifBlank { o.optString("snip") })
            if (text.length < 40) return@mapNotNull null
            KitabHit(
                o.optInt("book_id"), meta.optInt("page_id"), meta.optString("book_name"), author,
                meta.optString("vol"), meta.optString("page"), text.take(1400)
            )
        }
    }

    suspend fun searchKitab(context: Context, query: String): List<KitabHit> {
        val q = URLEncoder.encode(query, "UTF-8")
        val raw = get(context, listOf("https://api.turath.io/search?q=$q&ver=3"), "k_$q".take(120), persist = false)
        return parseTurath(raw)
    }

    // ---------- Pencocokan kutipan Arab ----------

    /** Huruf Arab dasar saja: tanpa harakat/tanda Al-Qur'an/tatwil, alif & ya disamakan. */
    internal fun normalizeArabic(s: String): String = buildString {
        for (ch in s) {
            when {
                ch in 'ً'..'ٟ' || ch == 'ٰ' || ch in 'ۖ'..'ۭ' || ch == 'ـ' || ch in 'ؐ'..'ؚ' -> Unit
                ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' -> append('ا')
                ch == 'ى' || ch == 'ئ' -> append('ي')
                ch == 'ؤ' -> append('و')
                ch == 'ة' -> append('ه')
                ch in 'ء'..'ي' -> append(ch)
                ch.isWhitespace() -> if (isNotEmpty() && last() != ' ') append(' ')
            }
        }
    }.trim()

    /** Apakah kutipan Arab [quote] (≥ 3 kata) benar-benar ada di salah satu [sources]. */
    internal fun quoteFound(quote: String, sources: List<String>): Boolean {
        val q = normalizeArabic(quote)
        val words = q.split(' ').filter { it.isNotBlank() }
        if (words.size < 3) return true
        val norm = sources.map { normalizeArabic(it) }
        if (norm.any { it.contains(q) }) return true
        // izinkan sedikit perbedaan: 80% potongan 4 kata berurutan harus ada di sumber yang sama
        val grams = words.windowed(4, 1, partialWindows = false).map { it.joinToString(" ") }
        if (grams.isEmpty()) return norm.any { src -> words.all { src.contains(it) } }
        return norm.any { src -> grams.count { src.contains(it) } >= (grams.size * 0.8).toInt().coerceAtLeast(1) }
    }

    /** Baris yang sebagian besar berisi huruf Arab. */
    internal fun isArabicLine(line: String): Boolean {
        val letters = line.count { it.isLetter() }
        if (letters < 8) return false
        return line.count { it in '؀'..'ۿ' || it in 'ݐ'..'ݿ' || it in 'ﭐ'..'﻿' } >= letters * 0.6
    }

    const val UNVERIFIED_NOTE = "⚠️ Teks Arab di atas tidak ditemukan pada sumber yang dirujuk Pena AI. Mohon dicek ke kitab aslinya."

    /**
     * Tandai kutipan Arab yang tidak ditemukan di sumber terverifikasi (ayat dari mushaf, tafsir, ibarat kitab).
     * Penanda {{AYAT}} tidak diperiksa karena teksnya memang diisi dari mushaf.
     */
    fun markUnverified(answer: String, sources: List<String>): String =
        answer.lines().joinToString("\n") { line ->
            if (!AYAT_TAG.containsMatchIn(line) && isArabicLine(line) && !quoteFound(line, sources)) "$line\n$UNVERIFIED_NOTE"
            else line
        }
}
