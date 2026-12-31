package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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
    private suspend fun get(context: Context, urls: List<String>, cacheKey: String?, persist: Boolean = true, accept: (String) -> Boolean = { true }): String =
        withContext(Dispatchers.IO) {
            cacheKey?.let { k ->
                memory[k]?.let { return@withContext it }
                val f = cacheFile(context, k)
                if (persist && f.exists() && f.length() > 0) return@withContext f.readText().also { memory[k] = it }
            }
            var last: Exception? = null
            for (u in urls) for (attempt in 0..2) {
                if (attempt > 0) delay(if (attempt == 1) 1_500L else 4_000L)
                var retry = false
                val turath = u.startsWith(TURATH_API)
                try {
                    val body = if (turath) { turathGate.withPermit { TurathPace.await(); fetchOnce(u) } } else fetchOnce(u)
                    if (turath) TurathPace.record(body.first, body.third, attempt)
                    // Halaman lain yang dikirim sebagai pengganti data (mis. pemeriksaan peramban) tidak disimpan dan tidak dicoba ulang
                    if (body.first in 200..299 && !accept(body.second)) throw NotData()
                    if (body.first in 200..299) {
                        cacheKey?.let { k ->
                            memory[k] = body.second
                            if (persist) runCatching { cacheFile(context, k).writeText(body.second) }
                        }
                        return@withContext body.second
                    }
                    last = Exception("HTTP ${body.first}")
                    retry = body.first == 429 || body.first >= 500
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: TurathBusy) { throw e }
                catch (e: NotData) { throw e }
                catch (e: Exception) { last = e; retry = e is java.net.SocketTimeoutException || e is java.io.IOException }
                if (!retry) break
            }
            throw last ?: Exception("Sumber tidak tersedia")
        }

    internal class NotData : Exception("Situs tidak mengirim data")

    /** Turath sedang beristirahat karena terus menolak permintaan; tidak perlu dicoba ulang sekarang. */
    internal class TurathBusy : Exception("Turath sedang membatasi permintaan")

    private const val TURATH_API = "https://api.turath.io/"
    private val turathGate = Semaphore(4)

    /**
     * Turath membatasi JUMLAH permintaan per menit (HTTP 429), bukan hanya yang bersamaan. Karena itu permintaan
     * dijatah per menit, dan begitu ditolak semua permintaan berhenti sejenak bersama-sama, bukan terus mencoba.
     */
    internal object TurathPace {
        const val PER_MINUTE = 120
        private val lock = Mutex()
        private val times = ArrayDeque<Long>()
        @Volatile private var pausedUntil = 0L
        private val sent = java.util.concurrent.atomic.AtomicInteger()
        private val refused = java.util.concurrent.atomic.AtomicInteger()
        /** Penolakan berturut-turut; bila terlalu banyak, permintaan langsung digagalkan sampai [closedUntil]. */
        private var streak = 0
        @Volatile private var closedUntil = 0L
        private const val MAX_STREAK = 6
        private const val REST = 40_000L
        private const val LONG_REST = 5 * 60_000L
        /** Sudah berapa kali beristirahat tanpa satu pun permintaan diterima sesudahnya. */
        private var rests = 0
        @Volatile private var lastRefusal = 0L
        @Volatile private var askedPause = 0

        /** Baru saja ditolak (tiga menit terakhir) atau sedang beristirahat. */
        fun troubled(now: Long = System.currentTimeMillis()) = restLeft(now) > 0 || (lastRefusal > 0 && now - lastRefusal < 180_000L)

        /** Sisa waktu istirahat (ms) karena Turath terus menolak; 0 = siap dipakai. */
        fun restLeft(now: Long = System.currentTimeMillis()): Long = (closedUntil - now).coerceAtLeast(0L)

        /** Lama menunggu (ms) sebelum permintaan berikutnya boleh dikirim; 0 = boleh sekarang. */
        internal fun waitFor(now: Long, recent: List<Long>, paused: Long): Long = when {
            now < paused -> paused - now
            recent.size < PER_MINUTE -> 0L
            else -> (recent.first() + 60_000L - now).coerceAtLeast(1L)
        }

        suspend fun await() {
            while (true) {
                if (restLeft() > 0) throw TurathBusy()
                val wait = lock.withLock {
                    val now = System.currentTimeMillis()
                    while (times.isNotEmpty() && now - times.first() >= 60_000L) times.removeFirst()
                    waitFor(now, times, pausedUntil).also { if (it == 0L) times.addLast(now) }
                }
                if (wait == 0L) return
                delay(wait)
            }
        }

        fun record(code: Int, retryAfter: Int?, attempt: Int) {
            sent.incrementAndGet()
            if (code != 429) { synchronized(this) { streak = 0; rests = 0 }; return }
            refused.incrementAndGet()
            val now = System.currentTimeMillis()
            lastRefusal = now
            retryAfter?.let { askedPause = maxOf(askedPause, it) }
            synchronized(this) {
                // Terus ditolak: jangan menghabiskan menit demi menit untuk mencoba; istirahat dulu lalu mulai lagi
                // Sesudah beristirahat, satu penolakan saja cukup untuk tahu jatahnya belum pulih.
                val asked = (retryAfter ?: 0) * 1_000L
                if (++streak >= MAX_STREAK || (rests > 0 && now >= closedUntil) || asked > 45_000L) {
                    streak = 0; rests++
                    closedUntil = maxOf(closedUntil, now + maxOf(if (rests > 1) LONG_REST else REST, asked.coerceAtMost(3_600_000L)))
                }
            }
            val pause = (retryAfter?.coerceIn(1, 30) ?: if (attempt == 0) 6 else 15) * 1_000L
            pausedUntil = maxOf(pausedUntil, System.currentTimeMillis() + pause)
        }

        fun reset() { sent.set(0); refused.set(0); askedPause = 0 }
        fun refusals() = refused.get()
        internal fun reopen() { synchronized(this) { streak = 0; rests = 0; closedUntil = 0L; pausedUntil = 0L; lastRefusal = 0L } }
        /** Untuk laporan uji mutu. */
        fun summary() = "Turath: ${sent.get()} permintaan, ${refused.get()} ditolak" + (if (askedPause > 0) " (diminta jeda $askedPause dtk)" else "")
    }

    private val sourceClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private suspend fun fetchOnce(url: String): Triple<Int, String, Int?> = suspendCancellableCoroutine { result ->
        val request = Request.Builder().url(url).header("User-Agent", "Penagaya-PenaAI").build()
        val call = sourceClient.newCall(request)
        result.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = result.resumeWithException(e)

            override fun onResponse(call: Call, response: Response) {
                val value = try {
                    response.use {
                        Triple(it.code, if (it.isSuccessful) it.body?.string().orEmpty() else "",
                            it.header("Retry-After")?.trim()?.toIntOrNull())
                    }
                } catch (e: IOException) {
                    result.resumeWithException(e)
                    return
                }
                result.resume(value)
            }
        })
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

    data class Verse(val ref: Ref, val arabic: String, val translation: String, val simple: String, val imla: String = simple)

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
            simple = join(simple, " ", number = false),
            imla = join(simple, " ", number = true)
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

    /** Naskah lisan memakai ejaan imla'i berharakat lengkap (bukan rasm Utsmani), supaya khatib tidak salah baca. */
    internal fun imla(text: String): String = AYAT_TAG.replace(text) { m -> if (m.groupValues[3].isNotEmpty()) m.value else "{{AYAT ${m.groupValues[1].trim()} ${m.groupValues[2]}".trimEnd() + " IMLA}}" }

    /** "ARAB" = teks Arab dan rujukan tanpa terjemah Kemenag; "TEKS" = teks Arab saja (khutbah kedua). */
    val AYAT_TAG = Regex("""\{\{\s*AYAT\s+([0-9:\s.-]+?)\s*(ARAB|TEKS)?\s*(IMLA)?\s*\}\}""", RegexOption.IGNORE_CASE)

    fun refsIn(text: String): List<Ref> = AYAT_TAG.findAll(text).mapNotNull { parseRef(it.groupValues[1]) }.distinctBy { it.key }.toList()

    /** Ganti penanda dengan teks Arab + terjemah + rujukan. Ayat yang belum termuat ditampilkan "memuat…". */
    fun expand(text: String): String = spaceQuotationParagraphs(onOwnLines(AYAT_TAG.replace(previewNukil(PenaKhutbah.expand(text))) { m ->
        val ref = parseRef(m.groupValues[1]) ?: return@replace "(rujukan ayat tidak valid: ${m.groupValues[1].trim()})"
        val v = cachedVerse(ref) ?: return@replace "⏳ Memuat ${ref.label} dari mushaf…"
        val arab = if (m.groupValues[3].isNotEmpty() && v.imla.isNotBlank()) v.imla.replace(Regex("[۞۩]"), "").trim() else v.arabic
        when (m.groupValues[2].uppercase()) {
            "TEKS" -> "$BLOCK_START$arab$BLOCK_END"
            "ARAB" -> "$BLOCK_START$arab\n(${ref.label})$BLOCK_END"
            else -> "$BLOCK_START$arab\n${v.translation}\n(${ref.label})$BLOCK_END"
        }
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
        "ابن سحمان", "بن سحمان", "السهسواني", "محمود شكري الألوسي", "ابن الألوسي", "نعمان الألوسي", "خير الدين الألوسي", "ابن أبي العز", "ابن عتيق", "أبا بطين", "ابن غنام", "مشهور حسن", "سليم الهلالي", "علي الحلبي", "عبد الله الغنيمان",
        "عبد اللطيف آل الشيخ", "محمد بن إبراهيم آل الشيخ", "حمد بن ناصر", "ابن معمر", "عبد الله بن قعود", "عبد الرزاق عفيفي",
        "هيئة كبار العلماء", "الحويني", "أبو إسحاق الحويني", "مصطفى العدوي", "محمد إسماعيل المقدم", "سفر الحوالي", "سلمان العودة",
        "ناصر العقل", "البراك", "عبد الكريم الخضير", "الخضير", "سليمان العلوان", "عبد الله بن عقيل", "محمد حامد الفقي",
        "عبد الرزاق البدر", "عبد المحسن البدر", "عبد السلام بن برجس", "محمد بن هادي", "عبيد الجابري", "صالح السحيمي",
        "زيد المدخلي", "أحمد النجمي", "صالح اللحيدان", "عبد الله بن جبرين", "عبد العزيز الراجحي", "عبد الله الجبرين",
        "ابن عبد الهادي", "صديق حسن خان", "القنوجي", "المباركفوري", "شمس الحق العظيم", "محمد رشيد رضا", "محمد خليل هراس",
        "عبد الرحمن الدوسري", "أبو بكر الجزائري", "عبد الرحمن بن ناصر", "ابن سعدي", "عبد الله البسام", "عطية سالم",
        "ابن ضويان", "محمد بن عبد اللطيف", "عبد الله بن حميد", "دار الإفتاء السعودية", "ابن منيع", "الشثري", "ابن غديان",
        // Tokoh dakwah Najd dan pembelanya yang wafat sebelum 1350 H (hasil audit katalog Turath)
        "محمد بن سعود", "آل سعود", "محمد بن علي بن غريب", "آل معمر", "عبد الهادي البكري", "حامد بن محسن", "أحمد بن عيسى",
        "إسماعيل بن عبد الغني الدهلوي", "المديهش", "العظيم آبادي", "خوقير",
        // Keputusan pengguna (16 Des 2026): bukan tokoh Wahabi, tetapi tidak dipakai sebagai rujukan
        "الشوكاني", "ابن الوزير", "جمال الدين القاسمي"
    )

    internal const val CAT_AKIDAH = 1
    private const val CAT_FIRAQ = 2
    /** Ushul fikih, kaidah fikih, fikih empat mazhab & umum, masail, peradilan, waris, fatwa. */
    private val CATS_FIKIH = setOf(11, 12) + (14..22)

    /** Pengarang yang hanya ditolak di bidang tertentu (keputusan pengguna): nama persis di katalog → kategori Turath. */
    private val BANNED_IN_CATS: Map<String, Set<Int>> = mapOf(
        "ابن رجب الحنبلي" to setOf(CAT_AKIDAH, CAT_FIRAQ),  // hadis & akhlak tetap dipakai
        "ابن حزم" to CATS_FIKIH,                            // bermazhab Zhahiri
        "السفاريني" to setOf(CAT_AKIDAH, CAT_FIRAQ)         // akidah Atsari; kitab adabnya (Ghidza' al-Albab) tetap dipakai
    )

    /** Boleh tidaknya [author] dipakai untuk kitab berkategori [catId]. */
    internal fun authorAllowedIn(author: String, catId: Int): Boolean =
        authorAllowed(author) && catId !in BANNED_IN_CATS[author.trim()].orEmpty()

    /**
     * Kitab yang dibuang walau pengarangnya sendiri tidak terlarang: ringkasan atau pujian atas karya tokoh terlarang,
     * dan cetakan yang memuat ta'liq/penilaian Al-Albani (ID Turath).
     */
    private val BANNED_BOOKS = setOf(
        296, 9859,          // ringkasan ash-Sharim al-Maslul & Iqtidha' ash-Shirath (Ibnu Taimiyyah)
        6531, 151020,       // ringkasan Minhaj as-Sunnah & Nashihat Ahl al-Iman (Ibnu Taimiyyah)
        8363,               // ringkasan ash-Shawa'iq al-Mursalah (Ibnu Qayyim)
        6659, 17551, 6661,  // kitab pujian untuk Ibnu Taimiyyah
        9568, 7318, 9647, 17616, // cetakan dengan ta'liq, ringkasan, atau penilaian Al-Albani
        11098,              // Tathhir al-I'tiqad
        // Kitab polemik Atsari yang menolak takwil Asy'ariyah: bukan Wahabi, tetapi bertentangan dengan bingkai akidah Pena AI
        730, 22921,                     // Ibthal at-Ta'wilat
        7350, 6463, 12444,              // al-'Arsy & al-'Uluw (adz-Dzahabi), al-'Arsy (Ibnu Abi Syaibah)
        132403, 1318, 7546, 6467,       // Shifat Rabb al-'Alamin, al-Iqtishad (al-Maqdisi), Tahrim an-Nazhar
        8680, 18091, 13023, 18089,      // ad-Darimi: Naqdh & ar-Radd 'ala al-Jahmiyyah
        8601, 8206, 323, 11213, 1427,   // al-Barbahari, Ibnu Baththah, as-Sunnah (Abdullah), as-Sijzi, Dzamm al-Kalam
        3976, 13022, 6487, 6475,        // Ibnu Mandah, Ibnu Syaikh al-Hazzamin, risalah itsbat al-istiwa'
        6446, 14088,                    // al-Hujjah fi Bayan al-Mahajjah (at-Taimi), al-I'tiqad al-Khalish (Ibnu al-'Aththar)
        20879,                          // al-Jami' li 'Ulum al-Imam Ahmad, bagian akidah (himpunan modern)
        9680, 9118,                     // Umm al-Qura & memoar politik: bukan rujukan keagamaan
        132, 151140,        // Fadhl 'Ilm as-Salaf (Ibnu Rajab): isinya akidah walau dikatalogkan sebagai akhlak
        97806               // 'Aqidah as-Salaf (Muqaddimah ar-Risalah): pengantar penyunting menolak takwil dan tafwid Asy'ariyah
    )

    /** Sejarah, biografi, nasab, negeri, syair, daftar pustaka, kedokteran, lain-lain: tidak dicari untuk soal keagamaan biasa. */
    val CATS_OFF_TOPIC = setOf(25, 26, 27, 28, 33, 34, 37, 38, 39, 40)

    /** Kitab yang "halaman"-nya di Turath sebenarnya nomor hadis (al-Jami' ash-Shaghir wa Ziyadatuh). */
    private val NUMBERED_BOOKS = setOf(21659)

    internal fun bookAllowed(id: Int): Boolean = id !in BANNED_BOOKS

    internal fun authorAllowed(name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty()) return false
        return BANNED_AUTHORS.none { n.contains(it) }
    }

    // Pasangkan judul dengan pengarang; edisi atau pengarang lain tetap memakai metadata Arab.
    private val catalogReadings = mapOf(
        // Chester Beatty, A Handlist of the Arabic Manuscripts, vol. I.
        ("حسن التنبه لما ورد في التشبه" to "نجم الدين الغزي") to
            ("Ḥusn al-Tanabbuh limā Warada fī al-Tasyabbuh" to "Najm al-Dīn al-Ghazzī"),
        // Alessandro Gori, p. 358 (Library of Congress, item 2021758906).
        ("رياض الصالحين" to "النووي") to ("Riyāḍ al-Ṣāliḥīn" to "al-Nawawī")
    )

    data class KitabHit(
        val bookId: Int, val pageId: Int, val book: String, val author: String, val authorId: Int,
        val vol: String, val page: String, val text: String,
        val catId: Int = 0,
        /** Teks halaman utuh (untuk pemeriksaan kutipan); [text] hanya potongannya. */
        val full: String = text
    ) {
        val url get() = shamelaUrl(bookId, pageId)
        /** Kitab himpunan hadis: nukilannya matan hadis, bukan qaul ulama. */
        val isHadith get() = bookId in HADITH_BOOKS || catId == CAT_SUNNAH
        /** Nomor yang sah untuk ditampilkan ("null" dan "0" berarti tidak ada di katalog). */
        private fun known(n: String) = n.isNotBlank() && n != "0" && n != "null"
        private val numbered get() = bookId in NUMBERED_BOOKS
        val citation get() = buildString {
            append(book); append(" — "); append(author)
            if (numbered) { if (known(page)) append(", no. $page"); return@buildString }
            if (known(vol)) append(", juz $vol")
            if (known(page)) append(", hlm. $page")
        }
        val readerCitation: String get() {
            val reading = catalogReadings[wordKey(book) to wordKey(author)] ?: return arabicCitation
            return latinCitation(reading.second, reading.first)
        }

        private fun latinCitation(name: String, title: String) = buildString {
            append("(").append(name).append(", ").append(title)
            if (known(vol)) append(", juz ").append(vol)
            if (known(page)) append(", hlm. ").append(page)
            append(")")
        }
        /** Rujukan seluruhnya berhuruf Arab (satu baris, tanpa campuran Latin). */
        val arabicCitation get() = buildString {
            append("("); append(book); append(" — "); append(author)
            if (numbered) { if (known(page)) append("، رقم ").append(toArabicDigits(page)) }
            else {
                if (known(vol)) append("، ج ").append(toArabicDigits(vol))
                if (known(page)) append("، ص ").append(toArabicDigits(page))
            }
            append(")")
        }
    }

    internal fun toArabicDigits(s: String) = s.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")

    /** Sumber berlabel untuk penanda {{NUKIL}}. */
    /** Tokoh yang tidak dipakai, bila dikutip DI DALAM teks kitab lain ("وقال الشوكاني في تحفة الذاكرين"). */
    private val BANNED_VOICES = listOf("ابن تيميه", "ابن القيم", "ابن قيم الجوزيه", "الشوكاني", "الالباني", "ابن باز", "ابن عثيمين", "محمد بن عبد الوهاب", "جمال الدين القاسمي", "استواء حقيقه", "بائن من خلقه", "على عرشه بذاته")

    internal fun bannedVoice(arabic: String): Boolean = (" " + wordKey(arabic) + " ").let { t -> BANNED_VOICES.any { " $it " in t || " و$it " in t } }

    private val SENTENCE_END = Regex("""(?<=[.؟!؛\n])\s*""")

    /** Bagian yang menukil tokoh terlarang dilewati saat teks kitab diberikan ke AI. */
    internal fun withoutBannedVoices(text: String): String =
        if (!bannedVoice(text)) text else text.split(SENTENCE_END).filterNot { bannedVoice(it) }.joinToString(" ")

    private fun loose(words: String) = words.map { if (it == ' ') "\\s+" else if (it == 'ا' || it == 'أ') "[اأإآ][\\p{M}ـ]*" else "$it[\\p{M}ـ]*" }.joinToString("")
    private val SANAD = Regex("(?:[(\\[][٠-٩0-9]+[)\\]]\\s*)?(?:${listOf("حدثنا", "حدثني", "أخبرنا", "أخبرني").joinToString("|") { loose(it) }})[\\s\\S]{0,900}?(?=(?:" +
        listOf("قال رسول الله", "سمعت رسول الله", "سمعت النبي", "قال النبي", "عن النبي", "أن النبي", "أن رسول الله", "عن رسول الله").joinToString("|") { loose(it) } + "))")

    /** Rantai perawi dihapus dari teks hadis yang diberikan ke AI, agar yang disalin dan diterjemahkan matannya saja. */
    internal fun withoutSanad(text: String): String = SANAD.replace(text, "… ").trim()

    /** Kalimat utuh dari halaman kitab yang layak dinukil (60–450 huruf, tanpa tokoh terlarang dan tanpa sanad). */
    internal fun sentences(page: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        fun flush() { cur.toString().trim().takeIf { it.isNotEmpty() }?.let { out += it }; cur.setLength(0) }
        for (part in page.split(SENTENCE_END)) {
            if (cur.isNotEmpty() && cur.length + part.length > 450) flush()
            if (cur.isNotEmpty()) cur.append(' ')
            cur.append(part.trim())
            if (cur.length >= 120) flush()
        }
        flush()
        return out.map { cleanQuote(it) }.filter { t ->
            t.length in 60..450 && !isHeading(t) && !isHanging(t) && !isOpening(t) && !bannedVoice(t) && !SANAD.containsMatchIn(t) && t.none { it in 'A'..'z' } && wordKey(t).split(' ').size >= 8
        }
    }

    data class Labeled(val citation: String, val text: String, val url: String?)

    // Penanda lengkap "{{NUKIL K3|…}}", juga yang lupa ditutup (berakhir di ujung baris/tanda "}")
    private val NUKIL_TAG = Regex("""\{\{\s*NUKIL\s+([KTH]\d+)\s*[|:]\s*([^{}]{1,2500}?(?=\s*\}\})|[^\n{}]*?)\s*(?:\}\}|\}|(?=\n)|$)""")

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

    // Bandingkan kata berurutan; pertahankan posisi agar teks hasil berasal dari halaman asli.
    private val quoteWord = Regex("""[\p{L}\p{N}][\p{L}\p{M}\p{N}ـ]*""")
    private val vocalization = Regex("""[\p{M}ـ]""")
    private val footnoteDigits = Regex("""(?<=\p{L})[٠-٩0-9]{1,3}$""") // nomor catatan kaki yang menempel: "بفائت١"
    private fun comparisonWord(word: String) = word.replace(vocalization, "").replace(footnoteDigits, "")
        .replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')
    private fun wordKey(text: String) = quoteWord.findAll(text).joinToString(" ") { comparisonWord(it.value) }
    private val negators = setOf("لا", "لم", "لن", "ليس", "ما", "غير")

    internal fun locate(page: String, quote: String): String? = locateRange(page, quote)?.let { page.substring(it.first, it.last + 1) }

    /** Teks untuk dipasang: persis dari halaman, kurung pembuka/penutup yang terpotong diikutkan, nomor catatan kaki dibuang. */
    internal fun exactQuote(page: String, quote: String): String? {
        val r = locateRange(page, quote) ?: return null
        var start = r.first; var end = r.last + 1
        val orphans = mutableSetOf<Char>()
        for ((open, close) in listOf('(' to ')', '﴿' to '﴾', '[' to ']', '«' to '»')) {
            val part = page.substring(start, end)
            var depth = 0; var openerMissing = false
            for (c in part) { if (c == open) depth++ else if (c == close) { if (depth == 0) openerMissing = true else depth-- } }
            if (openerMissing && start > 0 && page[start - 1] == open) start--
            // Kurung pembukanya jauh di depan: buang kurung penutup yatimnya saja
            else if (openerMissing) orphans += close
            if (depth > 0) {
                // penutupnya hanya beberapa huruf lagi: ikutkan sampai penutup
                val i = page.indexOf(close, end)
                if (i in end..(end + 2)) end = i + 1
            }
        }
        return dropOrphanClosers(page.substring(start, end), orphans).replace(Regex("""^[*•\-\s]+"""), "").replace(Regex("""(?<=[\p{L}\p{M}])[٠-٩]{1,2}(?=[\s.,،؛:)]|$)"""), "")
    }

    internal fun startsWithExample(quote: String): Boolean =
        wordKey(quote).substringBefore(' ') in setOf("كقوله", "وكقوله", "كقول", "وكقول", "ومثاله", "مثاله", "كمثال")

    /** Perluas contoh hanya dari bagian sebelumnya yang masih berada di paragraf dan halaman yang sama. */
    internal fun exampleWithContext(page: String, quote: String): String? {
        if (!startsWithExample(quote)) return null
        val match = locateRange(page, quote) ?: return null
        val before = page.substring(0, match.first)
        val paragraph = before.substring((Regex("\n[ \t]*\n").findAll(before).lastOrNull()?.range?.last ?: -1) + 1)
        val head = paragraph.trimEnd(' ', '\t', '\n', '\r', '(', '«', '[')
        val trimmed = head.trimEnd('.', '؟', '!', '؛', ':', '،', ' ')
        if (trimmed.isBlank()) return null
        val start = trimmed.indexOfLast { it in ".؟!؛\n" } + 1
        val preceding = head.substring(start).trim()
        if (preceding.length !in 12..280 || isHeading(preceding) || isOpening(preceding)) return null
        val candidate = paragraph.substring(start) + page.substring(match.first, match.last + 1)
        val exact = exactQuote(page, candidate) ?: return null
        return exact.takeIf {
            wordKey(it).endsWith(wordKey(quote)) && it.length > quote.length && !bannedVoice(it) &&
                !startsWithExample(it) && !isHeading(it)
        }
    }

    private fun dropOrphanClosers(text: String, closers: Set<Char>): String {
        if (closers.isEmpty()) return text
        val pairs = mapOf(')' to '(', '﴾' to '﴿', ']' to '[', '»' to '«')
        val depth = mutableMapOf<Char, Int>()
        return buildString {
            for (c in text) {
                if (c in pairs.values) depth[c] = (depth[c] ?: 0) + 1
                val opener = pairs[c]
                if (opener != null && c in closers) { if ((depth[opener] ?: 0) <= 0) continue; depth[opener] = depth[opener]!! - 1 }
                append(c)
            }
        }
    }

    // Termasuk kepala pembahasan Tafsir ath-Thabari: "القول في تأويل قوله تعالى …"
    private val HEADING = Regex("""^(?:باب|كتاب|فصل|مسألة|تنبيه|فرع|القول في تاويل)(?: |$)""")
    private val HANGING = setOf("ان", "في", "من", "على", "الي", "الى", "عن", "او", "ثم", "قال", "لان", "اذا", "اي", "وهو", "وان", "ما", "لا", "بل")

    /** Hanya judul bab ("باب قوله …"), bukan penjelasan ulama. */
    internal fun isHeading(arabic: String): Boolean = normalizeArabic(arabic).trim().let { HEADING.containsMatchIn(it) && it.split(' ').size <= 24 && Regex("[.؛؟]").findAll(arabic.trim().dropLast(1)).none() }

    /** Pembuka kitab (basmalah, hamdalah, selawat): bukan penjelasan apa pun. */
    internal fun isOpening(arabic: String): Boolean = normalizeArabic(arabic).trim().let {
        it.startsWith("بسم الله الرحمن") ||
            (Regex("^قال (الشيخ|الامام|المصنف|المولف|مولفه)").containsMatchIn(it) && "الحمد لله" in it.take(400)) || (it.startsWith("الحمد لله") && it.split(' ').size <= 40 && Regex("والصلا[ةه]|وصلى الله|والسلام").containsMatchIn(it))
    }

    /** Kalimat yang terpotong di akhir halaman ("… يستحيل أن"). */
    internal fun isHanging(arabic: String): Boolean = arabic.trim().lastOrNull()?.let { it.isLetter() || it in '\u064B'..'\u0652' } == true &&
        normalizeArabic(arabic).trim().substringAfterLast(' ') in HANGING

    private fun locateRange(page: String, quote: String): IntRange? {
        val wanted = quoteWord.findAll(quote).map { comparisonWord(it.value) }.toList()
        if (wanted.size < 3) return null
        val tokens = quoteWord.findAll(page).toList()
        val words = tokens.map { comparisonWord(it.value) }
        for (i in 0..(words.size - wanted.size)) {
            if (words.getOrNull(i - 1) in negators) continue
            if (!wanted.indices.all { words[i + it] == wanted[it] }) continue
            return tokens[i].range.first..tokens[i + wanted.lastIndex].range.last
        }
        return null
    }

    private val translatedQuote = Regex(NUKIL_TAG.pattern + """(?:[ \t]*\r?\n(?:[ \t]*\r?\n)?[ \t]*Artinya:[ \t]*([^\r\n]+))?""")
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
                val exact = exactQuote(src.text, quote) ?: continue
                if (bannedVoice(exact)) break
                val translation = m.groups[3]?.value?.trim()
                return@replace "$BLOCK_START${placeCitation(exact, translation, src.citation)}$BLOCK_END"
            }
            unresolved += quote
            ""
        }
        // Penanda tanpa teks Arab ("{{H2}}", "{{NUKIL K3}}") tidak bisa dipasang persis: dibuang bersama terjemahannya
        val bare = BARE_TAG.replace(out) { m -> unresolved += "(penanda ${m.groupValues[1]} tanpa teks Arab)"; "" }
        // Penanda karangan AI ("NUKIL 1", "NUKILAN 2: …", "{{NUKIL al-Umm}}") dibuang; teks Arab di bawahnya tetap diperiksa
        val cleaned = JUNK_TAG.replace(bare) { m -> unresolved += "(penanda tidak sah: ${m.value.trim().take(40)})"; "" }
        // Penanda yang terputus sebelum penanda berikutnya ("{{NUKIL T2|الرجال {{NUKIL T2|…}}") tidak boleh tersisa
        val closed = UNCLOSED_TAG.replace(cleaned, "")
        // Sisa "}}" yatim dan "Artinya:" di bawah ayat (terjemah Kemenag sudah dipasang aplikasi) dibuang
        val tidy = Regex("""\{\{[^{}\n]*\}\}|\}\}""").replace(closed) { if (it.value.startsWith("{{")) it.value else "" }
            .replace(Regex("""(\{\{\s*AYAT[0-9:\s.-]*\}\})[ \t]*\n\s*Artinya:[^\n]*"""), "$1")
            // Rujukan yang ditulis AI sendiri tepat di bawah nukilan yang sudah dirujuk aplikasi
            .replace(Regex("""($BLOCK_END)\s*\((?:Tafsir\b[^()\n]*|[^()\n]*\b(?:juz|hlm\.)\s*\d[^()\n]*)\)[ \t]*(?=\n|$)"""), "$1")
        return NukilResult(onOwnLines(tidy).replace(Regex("\n{3,}"), "\n\n"), unresolved)
    }

    private val JUNK_TAG = Regex("""(?im)^[ \t]*(?:\{\{\s*)?NUKIL(?:AN)?\b[^\n|]*$""")

    private val UNCLOSED_TAG = Regex("""\{\{\s*NUKIL\b[^{}\n\u2063]*(?=\n|\u2063|\{\{|$)""")

    private val BARE_TAG = Regex("""\{\{\s*(?:NUKIL\s+)?([KTH]\d+)\s*\}\}(?:[ \t]*\r?\n[ \t]*Artinya:[^\r\n]*)?""")

    /**
     * Letak rujukan mengikuti aksaranya: rujukan berhuruf Arab langsung di bawah kutipan Arab,
     * rujukan Latin (transliterasi) di bawah terjemahan.
     */
    internal fun placeCitation(arabic: String, translation: String?, citation: String): String {
        val arabicCitation = citation.firstOrNull(Char::isLetter)?.let { it in '\u0600'..'\u06FF' } == true
        return when {
            translation == null -> "$arabic\n$citation"
            arabicCitation -> "$arabic\n$citation\nArtinya: $translation"
            else -> "$arabic\nArtinya: $translation\n$citation"
        }
    }

    /** Tampilan sementara saat jawaban masih mengalir: penanda {{NUKIL}} ditampilkan sebagai teks Arabnya. */
    fun previewNukil(text: String): String = BARE_TAG.replace(NUKIL_TAG.replace(text) { "$BLOCK_START${it.groupValues[2].trim()}$BLOCK_END" }, "")

    /** Buang nomor urut/nomor hadis di awal baris ibarat (mis. "١٢٦٦ - ٣٩١٧ - وقال:" → "وقال:"). */
    internal fun cleanIbarat(s: String): String =
        s.lines()
            // Penilaian Al-Albani yang disisipkan di sebagian cetakan kitab hadis (mis. "[حكم الألباني] : صحيح") dibuang
            // Catatan kaki penyunting Wahabi di sebagian cetakan (mis. ta'liq Bin Baz pada Fath al-Bari cetakan Salafiyah) juga dibuang
            .filterNot { l -> listOf("الألباني", "الالباني", "ابن باز", "بن باز", "العثيمين", "الفوزان").any { l.contains(it) } }
            .joinToString("\n") { line ->
            line.replace(Regex("""^\s*(?:[(\[]?[0-9\u0660-\u0669]+[)\]]?\s*[-–—/.:]\s*)+"""), "").trimEnd()
        }.replace(Regex("\n{3,}"), "\n\n").trim()

    internal fun stripHtml(s: String): String =
        s.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace(Regex("[ \\t]{2,}"), " ").trim()

    /**
     * Catatan kaki penyunting (di bawah garis <hr> atau "_____") dibuang. Isinya bukan perkataan pengarang kitab:
     * mis. syarah yang dicetak di bawah Shahih Muslim pernah ternukil seolah-olah perkataan Imam Muslim.
     */
    internal fun withoutFootnotes(html: String): String =
        html.split(Regex("""(?i)<hr\b""")).first().replace(Regex("""\n\s*_{5,}[\s\S]*$"""), "")

    internal fun parseTurath(raw: String): List<KitabHit> {
        val arr = JSONObject(raw).optJSONArray("data") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val meta = runCatching { JSONObject(o.optString("meta")) }.getOrNull() ?: return@mapNotNull null
            val author = meta.optString("author_name")
            if (!authorAllowedIn(author, o.optInt("cat_id")) || !bookAllowed(o.optInt("book_id"))) return@mapNotNull null
            val text = cleanIbarat(stripHtml(withoutFootnotes(o.optString("text").ifBlank { o.optString("snip") })))
            if (text.length < 40) return@mapNotNull null
            // Halaman tanpa nomor = kata pengantar penyunting, bukan tulisan pengarang kitab
            if (meta.has("page") && meta.optString("page").let { it.isBlank() || it == "null" }) return@mapNotNull null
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
        "ابن عاشور", "محمد الخضر حسين", "محمود خطاب السبكي", "السبكي، محمود خطاب", "الجزيري", "الصابوني", "عمر بن حفيظ", "الجفري",
        "عبد الله بن بيه", "ابن بيه", "أحمد الطيب", "أبو غدة", "محمد عوامة", "نور الدين عتر", "مصطفى الخن", "مصطفى البغا",
        "البغا", "محمود سعيد ممدوح", "عبد الله سراج الدين", "محمد زكي إبراهيم", "يوسف خطار", "محمد هشام البرهاني",
        "الحبيب علي", "محمد الحامد", "أبو زهرة", "عبد الوهاب خلاف", "محمد بخيت المطيعي", "المطيعي", "سلامة القضاعي",
        "يوسف الدجوي", "الدجوي", "محمد زاهد", "إحسان جمفس", "إحسان دحلان", "محفوظ الترمسي", "نووي الجاوي", "محمد مختار"
    )

    private val authorDeath = ConcurrentHashMap<Int, Int>()

    private fun arabicDigits(s: String): Int? =
        s.map { c -> if (c in '٠'..'٩') ('0' + (c - '٠')) else c }.joinToString("").filter { it.isDigit() }.toIntOrNull()

    /**
     * Tahun wafat (Hijriah) pengarang; 0 bila tidak tercatat/masih hidup. Diambil dari katalog yang sudah tersimpan
     * di HP; Turath hanya ditanya untuk pengarang yang belum ada di katalog, agar jatah permintaannya tidak habis.
     */
    private suspend fun deathYear(context: Context, authorId: Int): Int {
        authorDeath[authorId]?.let { return it }
        catalog(context)?.deaths?.get(authorId)?.let { return it }
        val y = try {
            val raw = get(context, listOf("https://api.turath.io/author?id=$authorId&ver=3"), "a_$authorId.json")
            arabicDigits(JSONObject(raw).optString("death")) ?: 0
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { -1 }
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

    /** Umpan artikel (PISS-KTB): disimpan di cache seperti hasil pencarian. */
    internal suspend fun fetchFeed(context: Context, url: String, key: String, accept: (String) -> Boolean = { true }): String = get(context, listOf(url), key, accept = accept)

    /** Cari halaman kitab yang memuat [quote] (ibarat yang dikutip sebuah artikel). Null bila tidak ada di kitab yang boleh dipakai. */
    suspend fun traceQuote(context: Context, quote: String): KitabHit? {
        val w = quoteWord.findAll(quote).map { it.value }.toList()
        if (w.size < 10) return null
        // Tengah kutipan paling aman (awalnya sering berupa judul); kutipan panjang dicoba juga di seperempat awal
        for (at in if (w.size >= 24) listOf(w.size / 2, w.size / 4) else listOf(w.size / 2)) {
            val window = w.subList((at - 4).coerceAtLeast(0), (at + 4).coerceAtMost(w.size)).joinToString(" ")
            val hits = searchKitab(context, probe(window))
            for (h in hits) {
                val match = locate(h.full, window) ?: continue
                val start = h.full.indexOf(match)
                return h.copy(text = h.full.substring((start - 500).coerceAtLeast(0), (start + 900).coerceAtMost(h.full.length)))
            }
        }
        return null
    }

    @Volatile private var prunedAt = 0L

    /** Hasil pencarian disimpan di cache HP agar pertanyaan serupa tidak memakan jatah lagi; yang lama dibuang. */
    private fun pruneSearches(context: Context) {
        val now = System.currentTimeMillis()
        if (now - prunedAt < 10 * 60_000L) return
        prunedAt = now
        runCatching {
            val files = cacheFile(context, "x").parentFile?.listFiles { f -> f.name.startsWith("k_") }.orEmpty().sortedByDescending { it.lastModified() }
            var size = 0L
            files.forEach { f -> size += f.length(); if (size > 25_000_000L || now - f.lastModified() > 30L * 24 * 3_600_000L) f.delete() }
        }
    }

    /** Frasa yang lebih longgar bila frasa utuh (tiga kata atau lebih) tidak ditemukan: buang kata terakhir, lalu kata pertama. */
    internal fun looserPhrases(query: String): List<String> {
        val w = query.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (w.size < 3) return emptyList()
        return listOf(w.take(2), w.takeLast(2)).map { it.joinToString(" ") }.filter { it.length >= 6 }.distinct()
    }

    /** Semua kata harus muncul di satu halaman, jadi frasa panjang sering kosong; coba juga potongan dua katanya. */
    suspend fun searchLoose(context: Context, query: String, catId: Int?): List<KitabHit> {
        searchKitab(context, query, catId).takeIf { it.isNotEmpty() }?.let { return it }
        for (q in looserPhrases(query)) searchKitab(context, q, catId).takeIf { it.isNotEmpty() }?.let { return it }
        return emptyList()
    }

    suspend fun searchKitab(context: Context, query: String, catId: Int? = null, strict: Boolean = false, bookId: Int? = null): List<KitabHit> = coroutineScope {
        val q = URLEncoder.encode(query, "UTF-8")
        val cat = catId?.let { "&cat_id=$it" }.orEmpty() + bookId?.let { "&book_id=$it" }.orEmpty()
        val raw = get(context, listOf("https://api.turath.io/search?q=$q&ver=3$cat"), "k_${catId ?: 0}_${bookId ?: 0}_$q")
        pruneSearches(context)
        val hits = parseTurath(raw)
        val deaths = hits.map { it.authorId }.distinct()
            .map { id -> async { id to deathYear(context, id) } }.awaitAll().toMap()
        if (strict && deaths.values.any { it < 0 }) throw java.io.IOException("Metadata pengarang belum dapat diperiksa")
        rank(hits.filter { h -> deaths[h.authorId]?.let { it >= 0 && authorOk(h.author, it) } ?: false })
    }

    // ---------- Katalog kitab (untuk membuka kitab yang disebut AI) ----------

    data class Book(val id: Int, val name: String, val keys: List<String>, val author: String, val authorKey: String, val death: Int, val catId: Int = 0)

    internal class Catalog(val books: List<Book>, val deaths: Map<Int, Int>)

    private const val CATALOG_KEY = "turath_katalog_v3.json"
    private val catalogLock = Mutex()
    @Volatile private var catalogCache: Catalog? = null
    @Volatile private var catalogFailedAt = 0L

    /** Katalog Turath (judul, pengarang, tahun wafat): diunduh sekali lalu disimpan di HP. Null bila belum dapat diambil. */
    private suspend fun catalog(context: Context): Catalog? {
        catalogCache?.let { return it }
        return catalogLock.withLock {
            catalogCache?.let { return@withLock it }
            if (System.currentTimeMillis() - catalogFailedAt < 60_000L) return@withLock null
            try {
                val raw = get(context, listOf("https://files.turath.io/data-v3.json"), CATALOG_KEY)
                memory.remove(CATALOG_KEY) // teks mentah tidak perlu disimpan di memori
                withContext(Dispatchers.Default) {
                    val root = JSONObject(raw)
                    Catalog(parseCatalog(root), parseDeaths(root))
                }.also { catalogCache = it }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: org.json.JSONException) {
                // Berkas tersimpan rusak/terpotong: buang agar diunduh ulang
                cacheFile(context, CATALOG_KEY).delete(); catalogFailedAt = System.currentTimeMillis(); null
            }
            catch (_: Exception) { catalogFailedAt = System.currentTimeMillis(); null }
        }
    }

    internal fun parseDeaths(root: JSONObject): Map<Int, Int> {
        val authors = root.getJSONObject("authors")
        val out = HashMap<Int, Int>(authors.length() * 2)
        for (k in authors.keys()) k.toIntOrNull()?.let { out[it] = authors.getJSONObject(k).optInt("death", 0) }
        return out
    }

    internal fun parseCatalog(raw: String): List<Book> = parseCatalog(JSONObject(raw))

    internal fun parseCatalog(root: JSONObject): List<Book> {
        val authors = root.getJSONObject("authors")
        val books = root.getJSONObject("books")
        val out = ArrayList<Book>(books.length())
        for (k in books.keys()) {
            val b = books.getJSONObject(k)
            val a = authors.optJSONObject(b.optInt("author_id").toString())
            val author = a?.optString("name").orEmpty()
            val name = b.optString("name")
            out += Book(b.optInt("id"), name, name.split("=").map { wordKey(it) }.filter { it.isNotBlank() },
                author, wordKey(author), a?.optInt("death", 0) ?: 0, b.optInt("cat_id"))
        }
        return out
    }

    private val DERIVED = listOf("مختصر", "تخريج", "التعليق", "منهج", "درر", "موعظه", "تهذيب", "فهرس", "دراسه")

    /** Kitab yang judulnya paling cocok (judul persis/awal judul didahulukan; pengarang menjadi pembeda). */
    internal fun matchBook(books: List<Book>, title: String, author: String?): Book? {
        val q = wordKey(searchTitle(title))
        if (q.length < 3) return null
        val authorWords = wordKey(author.orEmpty()).split(' ').filter { it.length > 2 && it != "ابن" && it != "الامام" }
        return books.mapNotNull { b ->
            if (!bookAllowed(b.id) || !authorAllowedIn(b.author, b.catId) || !authorOk(b.author, b.death)) return@mapNotNull null
            val pos = b.keys.minOfOrNull { k ->
                when {
                    k == q -> 0
                    k.startsWith("$q ") -> 1
                    k.contains(" $q") || k.contains(q) -> 2
                    else -> 9
                }
            } ?: 9
            if (pos == 9) return@mapNotNull null
            val authorMiss = if (authorWords.isEmpty() || authorWords.any { b.authorKey.contains(it) }) 0 else 1
            val derived = if (DERIVED.any { d -> b.keys.any { it.contains(d) } && !q.contains(d) }) 1 else 0
            val pesantren = if (b.id in PESANTREN_BOOKS) 0 else 1
            b to listOf(authorMiss * 4 + pos + derived * 3, pesantren, b.name.length)
        }.minWithOrNull(compareBy<Pair<Book, List<Int>>>({ it.second[0] }, { it.second[1] }, { it.second[2] }))?.first
    }

    suspend fun findBook(context: Context, title: String, author: String?): Book? {
        if (title.isBlank()) return null
        val books = catalog(context)?.books ?: return null
        return matchBook(books, title, author)
    }

    /**
     * Kitab inti per bidang. Katalog akidah dan akhlak Turath didominasi penulis Wahabi/kontemporer yang dibuang
     * saringan, sehingga pencarian umum sering tidak menyisakan apa pun; kitab-kitab ini lalu dicari langsung.
     */
    val CORE_BOOKS: Map<String, List<Int>> = mapOf(
        // Idhah ad-Dalil (Ibnu Jama'ah), al-Asma' wa ash-Shifat (al-Baihaqi), al-Iqtishad & Qawa'id al-'Aqa'id (al-Ghazali),
        // Tamhid al-Awa'il (al-Baqillani), al-Minhaj fi Syu'ab al-Iman (al-Halimi), al-Mawahib al-Laduniyyah (al-Qasthallani),
        // Wafa' al-Wafa (as-Samhudi)
        "akidah" to listOf(6547, 9270, 9217, 6397, 6389, 18567, 23685, 23695),
        // Ihya', ar-Risalah al-Qusyairiyah, Qut al-Qulub, Bidayat al-Hidayah, Maqashid ar-Ri'ayah (Ibnu Abdissalam),
        // az-Zawajir, Adab ad-Dunya wa ad-Din (al-Mawardi), Tadzkirat as-Sami' (Ibnu Jama'ah)
        "akhlak" to listOf(9472, 9953, 482, 12718, 6875, 21629, 765, 151180)
    )

    /** Cari [queries] satu per satu di kitab inti [bidang] sampai didapat [need] kitab di luar [have]. */
    suspend fun searchCore(context: Context, bidang: String, queries: List<String>, have: Set<Int>, need: Int): List<KitabHit> = coroutineScope {
        val out = mutableListOf<KitabHit>()
        for (q in queries) {
            if (out.size >= need) break
            val left = CORE_BOOKS[bidang].orEmpty().filter { id -> id !in have && out.none { it.bookId == id } }
            out += left.map { id -> async {
                try { searchKitab(context, q, bookId = id).firstOrNull() }
                catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
            } }.awaitAll().filterNotNull()
        }
        out.take(need)
    }

    /** Hadis dicari di kitab-kitab sunnah; kitab induk didahulukan. */
    suspend fun searchHadith(context: Context, matan: String): List<KitabHit> =
        searchKitab(context, matan, CAT_SUNNAH).sortedBy { if (it.bookId in HADITH_BOOKS) 0 else 1 }

    // ---------- Pemeriksaan kutipan Arab ----------

    // ---------- Pengenal ayat Al-Qur'an (agar ayat tidak dinisbatkan sebagai perkataan ulama) ----------

    @Volatile private var quranIndex: List<Triple<Int, Int, String>>? = null
    private val quranIndexLock = Mutex()
    private var quranIndexRetryAt = 0L

    private suspend fun quranIndex(context: Context): List<Triple<Int, Int, String>>? {
        quranIndex?.let { return it }
        return quranIndexLock.withLock {
            quranIndex?.let { return@withLock it }
            if (android.os.SystemClock.elapsedRealtime() < quranIndexRetryAt) return@withLock null
            val key = "quran_simple_all"
            val index = try {
                val raw = get(context, listOf(
                    "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/ara-quransimple.min.json",
                    "https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/ara-quransimple.min.json"
                ), key)
                memory.remove(key)
                withContext(Dispatchers.Default) {
                    val arr = JSONObject(raw).getJSONArray("quran")
                    if (arr.length() != 6236) throw org.json.JSONException("Indeks ayat tidak lengkap")
                    List(arr.length()) { i ->
                        val o = arr.getJSONObject(i)
                        Triple(o.getInt("chapter"), o.getInt("verse"), wordKey(o.getString("text")))
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                quranIndexRetryAt = android.os.SystemClock.elapsedRealtime() + 60_000L
                if (e is org.json.JSONException) withContext(Dispatchers.IO) { cacheFile(context, key).delete() }
                return@withLock null
            }
            index.also { quranIndex = it }
        }
    }

    internal data class AyahMatch(val ref: String?, val checked: Boolean)

    internal suspend fun matchAyah(context: Context, quote: String): AyahMatch {
        // Nomor ayat di depan teks ("٣٥ - يَا أَيُّهَا …", gaya Mukhtashar Tafsir) bukan bagian lafaz ayat
        val key = verseKey(quote)
        if (key.count { it == ' ' } < 2) return AyahMatch(null, true)
        val idx = quranIndex(context) ?: return AyahMatch(null, false)
        return AyahMatch(findAyah(idx, key), true)
    }

    suspend fun ayahOf(context: Context, quote: String): String? = matchAyah(context, quote).ref

    internal fun verseKey(quote: String) = wordKey(quote).split(' ').filter { w -> w.any { it.isLetter() } }.joinToString(" ")

    private fun findAyah(idx: List<Triple<Int, Int, String>>, key: String): String? {
        val target = " $key "
        for ((i, v) in idx.withIndex()) {
            if (" ${v.third} ".contains(target)) return "${v.first}:${v.second}"
            val next = idx.getOrNull(i + 1) ?: continue
            if (next.first == v.first && " ${v.third} ${next.third} ".contains(target) &&
                !(" ${next.third} ".contains(target))) return "${v.first}:${v.second}-${next.second}"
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
                letters > 0 && arabic * 10 >= letters * 7 && wordKey(line).split(' ').count { it.length > 1 } >= 4
            }
            .distinctBy { wordKey(it) }
            .take(max)

    /** Potongan 5 kata dari tengah kutipan (bagian yang paling khas). */
    internal fun probe(quote: String): String {
        val w = normalizeArabic(quote).split(' ').filter { it.isNotBlank() }
        if (w.size <= 5) return w.joinToString(" ")
        val start = ((w.size - 5) / 2).coerceAtLeast(0)
        return w.subList(start, start + 5).joinToString(" ")
    }

    data class QuoteCheck(
        val found: List<KitabHit>, val missing: List<String>, val unavailable: List<String>
    )

    private suspend fun verificationSearch(context: Context, query: String, category: Int?): List<KitabHit>? =
        try { searchKitab(context, query, category, strict = true) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { null }

    suspend fun verifyQuotes(context: Context, quotes: List<String>, known: List<String>): QuoteCheck = coroutineScope {
        // 0 = ketemu di sumber yang dibaca, 1 = ketemu di Turath, 2 = tidak ada, 3 = tidak dapat diperiksa
        val results = quotes.map { quote ->
            async {
                if (known.any { locate(it, quote) != null }) return@async Triple(quote, 0, null as KitabHit?)
                val query = probe(quote)
                val searches = listOf(null, CAT_SUNNAH).map { cat -> async { verificationSearch(context, query, cat) } }.awaitAll()
                val hit = rank(searches.filterNotNull().flatten()).firstOrNull { locate(it.full, quote) != null }
                when {
                    hit != null -> Triple(quote, 1, hit)
                    searches.any { it == null } -> Triple(quote, 3, null)
                    else -> Triple(quote, 2, null)
                }
            }
        }.awaitAll()
        QuoteCheck(
            results.mapNotNull { it.third }.distinctBy { it.bookId to it.pageId },
            results.filter { it.second == 2 }.map { it.first },
            results.filter { it.second == 3 }.map { it.first }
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
