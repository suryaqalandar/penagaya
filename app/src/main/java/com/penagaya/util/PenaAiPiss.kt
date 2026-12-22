package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Bahtsul masail PISS-KTB (Pustaka Ilmu Sunni Salafiyah, www.piss-ktb.com) sebagai sumber prioritas.
 *
 * Artikelnya dicari lewat umpan (feed) publik Blogger. Uraian Indonesianya menjadi acuan kesimpulan hukum, sedangkan
 * ibarat Arabnya TIDAK disalin dari artikel: setiap ibarat dilacak ke halaman kitab aslinya di Turath/Syamilah, sehingga
 * teks, juz, dan halamannya terverifikasi dan saringan pengarang tetap berlaku.
 */
object PenaAiPiss {
    const val SITE = "https://www.piss-ktb.com"
    private const val FEED = "$SITE/feeds/posts"

    data class Article(val title: String, val url: String, val text: String, val ibarat: List<String>, val site: String = "PISS-KTB") {
        val source get() = "$site: $title — $url"
        /** Label untuk AI: dari mana tulisan ini. */
        val heading get() = (if (site == "PISS-KTB") "Bahtsul masail PISS-KTB" else "Situs $site") + ": $title"
    }

    internal data class Entry(val id: String, val title: String, val url: String, val labels: List<String>)

    /** Ejaan yang berbeda-beda di situs ini untuk kata yang sama (yang pertama = bentuk baku untuk pencocokan). */
    private val SPELLING = listOf(
        listOf("wudhu", "wudu", "wudlu", "wudhlu", "wudu'", "wudhu'"), listOf("shalat", "sholat", "salat", "solat"),
        listOf("qadha", "qodho", "qada", "qadla", "qodlo", "mengqadha", "mengqodho", "diqodho"), listOf("jamak", "jama", "menjamak", "menjama", "dijamak"),
        listOf("batal", "membatalkan", "batalkan"), listOf("sentuh", "menyentuh", "bersentuhan", "persentuhan", "disentuh"),
        listOf("mayit", "mayyit", "mayat", "jenazah"), listOf("pahala", "pahalanya"), listOf("fitrah", "fitri"),
        listOf("utang", "hutang"), listOf("istri", "isteri", "istrinya"), listOf("suami", "suaminya"), listOf("jumat", "jum'at", "jum'ah"),
        listOf("ramadhan", "ramadan", "romadhon"), listOf("tawassul", "tawasul", "bertawassul"), listOf("bepergian", "safar", "musafir", "perjalanan"),
        listOf("quran", "qur'an", "alquran"), listOf("sedekah", "shodaqoh", "sodaqoh", "shadaqah"), listOf("talak", "thalaq", "talaq", "cerai"),
        listOf("iddah", "'iddah"), listOf("haid", "haidh", "haidl"), listOf("najis", "najasah"), listOf("kurban", "qurban"), listOf("akikah", "aqiqah"),
        listOf("waris", "warisan", "mawaris"), listOf("nikah", "menikah", "pernikahan", "perkawinan"), listOf("masjid", "mesjid"),
        listOf("makmum", "ma'mum"), listOf("doa", "do'a", "berdoa"), listOf("zikir", "dzikir"), listOf("ziarah", "ziyarah", "ziaroh"),
        listOf("hasad", "hasud", "dengki", "iri"), listOf("maulid", "maulud"), listOf("riba", "ribawi"), listOf("azan", "adzan"), listOf("puasa", "shaum", "berpuasa")
    )
    private val CANON: Map<String, String> = SPELLING.flatMap { g -> g.map { it.replace("'", "") to g.first() } }.toMap()
    private val FILLER = setOf("hukum", "hukumnya", "apakah", "bagaimana", "dan", "yang", "di", "ke", "dari", "dengan", "untuk", "pada", "bagi", "menurut", "dalam", "atau", "karena", "tentang", "saat", "ketika", "cara", "dalil")

    private fun words(s: String) = Regex("""[\p{L}'’`]+""").findAll(s.lowercase()).map { it.value.replace(Regex("['’`]"), "") }
        .filter { it.length >= 3 && it.none { c -> c in '\u0600'..'\u06FF' } }.toList()

    /** Kata inti sebuah frasa dalam bentuk baku. */
    internal fun terms(phrase: String): List<String> = words(phrase).filter { it !in FILLER }.map { CANON[it] ?: it }.distinct()

    /** Semua kata wajib ada; tiap kata diberi pilihan ejaannya: "(wudhu|wudu|wudlu) (istri|isteri)". */
    internal fun feedQuery(terms: List<String>): String = terms.joinToString(" ") { t ->
        SPELLING.firstOrNull { it.first() == t }?.let { "(" + it.joinToString("|") + ")" } ?: t
    }

    internal fun parseEntries(raw: String): List<Entry> {
        val arr = JSONObject(raw).getJSONObject("feed").optJSONArray("entry") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> arr.getJSONObject(i).let(::entryOf) }
    }

    private fun entryOf(o: JSONObject): Entry? {
        val links = o.optJSONArray("link") ?: return null
        val url = (0 until links.length()).map { links.getJSONObject(it) }.firstOrNull { it.optString("rel") == "alternate" }?.optString("href") ?: return null
        val labels = o.optJSONArray("category")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).optString("term") } }.orEmpty()
        val id = o.getJSONObject("id").optString("\$t").substringAfter("post-", "")
        if (id.isBlank()) return null
        return Entry(id, PenaAiSources.stripHtml(o.getJSONObject("title").optString("\$t")).replace(Regex("""\s+"""), " ").trim(), url.replaceFirst("http://", "https://"), labels)
    }

    /**
     * Seberapa cocok judul dengan kata inti: jumlah kata yang disebut. Daftar isi, dokumen foto, dan kumpulan panjang
     * hampir selalu ikut muncul di pencarian, tetapi tidak menjawab satu persoalan, jadi tidak dipakai.
     */
    internal fun score(e: Entry, terms: List<String>): Int {
        if (e.labels.any { it.startsWith("Daftar Isi") || it == "Dokumen Foto" } || bannedLatin(e.title)) return 0
        val title = words(e.title).map { CANON[it] ?: it }
        return terms.count { t -> title.any { it == t || (t.length >= 5 && it.contains(t)) } }
    }

    // "Ibnu Qayyim", "Ibnul Qayyim", "Ibn al-Qayyim", "Ibnu Taimiyah", "al-Albani", "Bin Baz", "Utsaimin", "Fauzan", "Syaukani", "Muhammad bin Abdul Wahhab"
    private val BANNED_LATIN = Regex("""(?i)\bibn?u?(?:l|\s+al)?[-\s]*(?:taimiy|taymiy|tamiy|qay+im|qoy+im|utsaimin|uthaymin|baa?z\b)|\bsyau?k[aā]ni|\bshawk[aā]ni|\bal-?\s?alb[aā]ni\b|\bal-?b[aā]ni\b|\bnashiruddin\b|\bbin\s+baa?z\b|\butsaimin|\buthaymeen|\bal-?\s?fauzan\b|\bmuhammad\s+(?:bin|ibn)\s+(?:abdul|abd\s?al-?)\s?wahh?[aā]b""")
    internal fun bannedLatin(s: String) = BANNED_LATIN.containsMatchIn(s)

    private fun isArabic(p: String): Boolean {
        val letters = p.count { it.isLetter() }
        return letters > 0 && p.count { it in '\u0621'..'\u064A' } * 10 >= letters * 7
    }

    /** Pisahkan uraian Indonesia (tanpa nama penanya/penjawab) dan ibarat Arab dari isi artikel. */
    internal fun parseArticle(title: String, url: String, html: String): Article {
        val plain = java.text.Normalizer.normalize(
            PenaAiSources.stripHtml(html.replace(Regex("""(?i)<br\s*/?>|</p>|</div>|</li>|</h\d>"""), "\n")), java.text.Normalizer.Form.NFKC)
            .replace(Regex("""&#(x?)([0-9A-Fa-f]{1,6});""")) { m -> m.groupValues[2].toIntOrNull(if (m.groupValues[1].isEmpty()) 10 else 16)?.takeIf { it in 32..0xFFFF }?.toChar()?.toString().orEmpty() }
            .replace(Regex("[\u200B-\u200F\u202A-\u202E\u2066-\u2069]"), "").substringBefore("LINK ASAL")
            // "> Nama Penanya" dan "Oleh Nama" pada artikel lama
            .replace(Regex("""(?m)^[ \t\u00A0]*(?:>|Oleh\b)[^\n.:?]{2,45}$"""), "")
        // Baris yang dipatahkan di tengah kalimat disatukan; baris kosong memisahkan paragraf
        val paragraphs = plain.split(Regex("""\n[ \t\u00A0]*\n+""")).map { it.replace(Regex("""\s+"""), " ").trim() }.filter { it.isNotEmpty() }
        val ibarat = paragraphs.filter { p -> isArabic(p) && p.split(' ').size >= 10 && !PenaAiSources.bannedVoice(p) }
        val prose = paragraphs.filter { p -> !isArabic(p) && !bannedLatin(p) }
            // "[Wiji Nanang]" = nama penanya/penjawab: tidak perlu disebarkan ke AI
            .map { p -> p.replace(Regex("""\[[^\]\u0600-\u06FF]{2,160}\]\s*\.?"""), "").replace(Regex("""[\u0600-\u06FF][\u0600-\u06FF\s،؛.:«»()]{12,}"""), "… ").trim() }
            .filter { it.length > 2 }
        return Article(title.replace(Regex("""^\s*[A-Z]?\d+\s*[.:]\s*"""), ""), url, prose.joinToString("\n"), ibarat)
    }

    /**
     * Pilih artikel yang judulnya paling tepat. Judul yang membahas hal lain (banyak kata di luar persoalan) turun peringkat,
     * dan artikel kedua hanya dipakai bila hampir setepat yang pertama.
     */
    /** Kata yang muncul di hampir semua judul; kecocokannya saja belum berarti membahas persoalan yang sama. */
    private val GENERIC = setOf("shalat", "masjid", "jamaah", "allah", "nabi", "suami", "istri", "islam", "tafsir", "surah", "surat", "ayat", "makna", "arti",
        "sifat", "wajib", "syarat", "sah", "dua", "puluh", "hari", "orang", "ulama", "kitab", "hadis", "hadits", "baca", "membaca", "amal", "manusia", "laki", "perempuan", "wanita")

    /** Judul memuat kata khas persoalannya; frasa yang seluruhnya kata umum harus cocok semua. */
    internal fun matches(e: Entry, t: List<String>): Boolean {
        val special = t.filter { it !in GENERIC }
        return if (special.isEmpty()) score(e, t) == t.size else score(e, special) >= 1 && score(e, t) >= minOf(2, t.size)
    }

    internal fun pick(found: List<Entry>, wanted: List<List<String>>, max: Int): List<Entry> {
        val ranked = found.filter { e -> wanted.any { t -> matches(e, t) } }.map { e ->
            e to wanted.filter { matches(e, it) }.maxOf { t -> val s = score(e, t).toDouble(); s / t.size + s / 4 + 2 * s / terms(e.title).size.coerceAtLeast(3) }
        }.sortedByDescending { it.second }
        val top = ranked.firstOrNull()?.second ?: return emptyList()
        return ranked.filter { it.second >= top * 0.7 }.take(max).map { it.first }
    }

    /** Cari paling banyak [max] artikel yang judulnya memang membahas persoalan ini. */
    suspend fun search(context: Context, phrases: List<String>, max: Int = 2): List<Article> = coroutineScope {
        val wanted = phrases.map { terms(it).take(4) }.filter { it.isNotEmpty() }.distinct().take(3)
        if (wanted.isEmpty()) return@coroutineScope emptyList()
        suspend fun entries(t: List<String>): List<Entry> = runCatching {
            parseEntries(PenaAiSources.fetchFeed(context, "$FEED/summary?alt=json&max-results=10&q=${URLEncoder.encode(feedQuery(t), "UTF-8")}", "k_piss_${t.joinToString("_")}"))
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrDefault(emptyList())
        val found = wanted.map { t -> async {
            // Semua kata harus ada; bila kosong, coba dua kata pertama saja
            entries(t).ifEmpty { if (t.size > 2) entries(t.take(2)) else emptyList() }
        } }.awaitAll().flatten().distinctBy { it.id }
        val best = pick(found, wanted, max)
        best.map { e -> async {
            runCatching {
                val o = JSONObject(PenaAiSources.fetchFeed(context, "$FEED/default/${e.id}?alt=json", "k_piss_${e.id}")).getJSONObject("entry")
                parseArticle(e.title, e.url, o.getJSONObject("content").optString("\$t"))
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
        } }.awaitAll().filterNotNull().filter { it.text.length >= 80 }
    }

    /** Lacak ibarat di artikel ke halaman kitab aslinya; yang tidak ditemukan tidak dinukil. */
    suspend fun trace(context: Context, articles: List<Article>, max: Int = 5): List<PenaAiSources.KitabHit> = coroutineScope {
        // Bergiliran antarartikel agar satu artikel panjang tidak menghabiskan jatah pencarian
        val longest = articles.maxOfOrNull { it.ibarat.size } ?: 0
        val picks = (0 until longest).flatMap { i -> articles.mapNotNull { it.ibarat.getOrNull(i) } }.distinct()
            // Qaul ulama didahulukan; riwayat hadis di artikel punya jalur pencarian sendiri
            .sortedBy { if (HADITH_MARK.containsMatchIn(PenaAiSources.normalizeArabic(it))) 1 else 0 }.take(max)
        picks.map { q -> async {
            runCatching { PenaAiSources.traceQuote(context, q) }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
        } }.awaitAll().filterNotNull().filter { !it.isHadith && it.catId !in PenaAiSources.CATS_OFF_TOPIC }.distinctBy { it.bookId to it.pageId }
    }

    private val HADITH_MARK = Regex("رواه|اخرجه|حدثنا|قال رسول|سمعت رسول|عن النبي")

    private const val SITES = """(?:PISS[- ]?KTB|Pustaka Ilmu Sunni Salafiyah(?: KTB)?|(?:situs|laman|website|web)(?: resmi| web)?(?: pondok)?(?: pesantren)? (?:Lirboyo|Sidogiri|Tebuireng|An-Nur II|Langitan))"""
    // Pengantar yang juga menyebut sumber lain ("PISS-KTB dan kitab …") tidak disentuh
    private const val GAP = """(?:(?! dan | serta | maupun )[^,.:;\n]){0,80}?"""
    private const val TOLD = """(?:dijelaskan|disebutkan|diterangkan|ditegaskan|dinyatakan|disimpulkan|dibahas)"""
    private val LEAD = Regex("""(^|[.!?]\s+)(?:menurut|berdasarkan|dalam|di|merujuk|mengacu|sebagaimana|sesuai|dari|pada)\b$GAP$SITES$GAP(?:,\s*(?:$TOLD\s+)?(?:bahwa\s+)?|\s+$TOLD\s+(?:bahwa\s+)?)(\S)""", RegexOption.IGNORE_CASE)
    private val SUBJECT = Regex("""(^|[.!?]\s+)(?:(?:kesimpulan|hasil|pembahasan|forum|tim|keputusan|bahtsul|masail|tulisan|artikel|di|dari)\s+){0,5}$SITES\s+(?:menyatakan|menjelaskan|menyebutkan|menyimpulkan|menegaskan|menerangkan)\s+(?:bahwa\s+)?(\S)""", RegexOption.IGNORE_CASE)
    private val INNER = Regex(""",?\s+(?:menurut|sebagaimana|seperti|sesuai|berdasarkan)\b$GAP$SITES$GAP(?=[,.;])""", RegexOption.IGNORE_CASE)
    private val PAREN = Regex("""\s*\([^()\n]{0,60}$SITES[^()\n]{0,40}\)""", RegexOption.IGNORE_CASE)

    /** Nama situs tidak perlu disebut di kalimat jawaban; tautannya sudah ada di daftar sumber. Dilewati bila pengguna sendiri menanyakannya. */
    fun dropMentions(text: String, question: String): String {
        if (Regex(SITES, RegexOption.IGNORE_CASE).containsMatchIn(question)) return text
        return text.lines().joinToString("\n") { l ->
            if (l.trim().startsWith("Artinya:") || l.trim().startsWith("{{") || "http" in l) return@joinToString l
            fun capital(m: MatchResult) = m.groupValues[1] + m.groupValues[2].uppercase()
            var t = LEAD.replace(l, ::capital)
            t = SUBJECT.replace(t, ::capital)
            PAREN.replace(INNER.replace(t, ""), "")
        }
    }

    const val RULE = "SUMBER PRIORITAS [P] adalah tanya jawab bahtsul masail PISS-KTB dan tulisan di situs pondok pesantren. Bila [P] benar-benar membahas persoalan yang sama, jadikan kesimpulannya acuan utama. " +
        "JANGAN menyebut nama situsnya di jawaban (misalnya \"Menurut bahtsul masail PISS-KTB\" atau \"Dalam tulisan di situs Pondok Pesantren Lirboyo\"): langsung sampaikan isinya, karena tautannya sudah dicantumkan aplikasi di daftar sumber. Tulis dengan kalimat sendiri, jangan menyalin paragrafnya, dan jangan menulis penanda NUKIL untuk [P]: teks Arabnya dinukil dari kitab [K], " +
        "karena ibarat yang dirujuk artikel itu sudah diambilkan dari kitab aslinya. Bila [P] berbeda dengan kitab mu'tabar [K], dahulukan kitab. Bila [P] tidak membahas persoalan yang sama, abaikan. " +
        "Keadaan penanya di [P] (rumahnya, keluarganya, kasusnya) BUKAN keadaan pengguna: jangan menyebutnya seolah-olah keadaan pengguna."
}
