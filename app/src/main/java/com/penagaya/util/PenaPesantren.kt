package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Tulisan di situs pondok pesantren (Lirboyo, Sidogiri, Tebuireng, dan lainnya) sebagai sumber prioritas bersama PISS-KTB.
 *
 * Dibaca lewat pencarian publik situsnya (WordPress). Uraiannya menjadi acuan penjelasan; ibarat Arabnya tetap dilacak ke
 * kitab aslinya. Situs yang menolak atau meminta pemeriksaan peramban dilewati dan tidak dicoba lagi sementara waktu.
 */
object PenaPesantren {
    data class Site(val host: String, val name: String)

    val SITES = listOf(
        Site("lirboyo.net", "Pondok Pesantren Lirboyo"),
        Site("sidogiri.net", "Pondok Pesantren Sidogiri"),
        Site("tebuireng.online", "Pesantren Tebuireng"),
        Site("annur2.net", "Pondok Pesantren An-Nur II Malang"),
        Site("langitan.net", "Pondok Pesantren Langitan")
    )

    fun siteOf(url: String): Site? = SITES.firstOrNull { Regex("""^https?://(?:www\.)?${Regex.escape(it.host)}(?:/|$)""").containsMatchIn(url) }

    private const val REST = 15 * 60_000L
    private val resting = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** Situs yang sedang menolak permintaan (untuk laporan uji mutu). */
    fun refusing(): List<String> = resting.filterValues { it > System.currentTimeMillis() }.keys.sorted()

    private fun isJson(s: String) = s.trimStart().firstOrNull().let { it == '[' || it == '{' }

    /** Judul WordPress memuat entitas HTML ("Jama&#8217;") dan penanda bahasa lama ("<!--:id-->"). */
    internal fun plainTitle(s: String): String = PenaAiSources.stripHtml(
        s.replace(Regex("""&#(x?)([0-9A-Fa-f]{1,6});""")) { m ->
            m.groupValues[2].toIntOrNull(if (m.groupValues[1].isEmpty()) 10 else 16)?.takeIf { it in 32..0xFFFF }?.toChar()?.toString().orEmpty()
        }).replace(Regex("""[\s\u00A0\u200B]+"""), " ").trim()

    internal fun parseEntries(raw: String, site: Site): List<PenaAiPiss.Entry> {
        val arr = JSONArray(raw.trim())
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = plainTitle(o.optJSONObject("title")?.optString("rendered").orEmpty())
            val url = o.optString("link")
            if (title.isBlank() || siteOf(url) == null || NEWS.containsMatchIn(title)) null
            else PenaAiPiss.Entry("${site.host}/${o.optLong("id")}", title, url, emptyList())
        }
    }

    /** Berita kegiatan pondok bukan pembahasan persoalan. */
    private val NEWS = Regex("""(?i)\b(gelar|resmi|meriahkan|hadiri|kunjung\w*|sambut haul|haul (?:ke|akbar)|juara|pelatihan|pendaftaran|pengumuman|penerimaan santri|seminar|peziarah|rapat|wisuda|jadwal|agenda|puisi)\b""")
    private val SUBSTANCE = Regex("""(?i)\b(hukum\w*|ulama|imam|mazhab|madzhab|kitab|hadi[st]s?|fi[kq]i?h|syarat|dalil|sunnah|wajib|haram|makruh|boleh|ayat|menurut)\b""")

    /** Artikel yang benar-benar membahas: memuat ibarat kitab atau cukup banyak istilah pembahasan. */
    internal fun substantial(a: PenaAiPiss.Article): Boolean =
        a.text.length >= 300 && (a.ibarat.isNotEmpty() || SUBSTANCE.findAll(a.text).count() >= 6)

    internal fun parseArticle(e: PenaAiPiss.Entry, html: String): PenaAiPiss.Article {
        val clean = html.replace(Regex("""(?is)<(script|style|figure|iframe|form)\b.*?</\1>"""), "")
            .replace(Regex("""(?i)(</p>|</h\d>|</li>|</blockquote>|</div>)"""), "$1\n\n")
            .replace(Regex("""(?im)^.{0,40}\b(?:baca juga|simak juga|tonton juga|follow|subscribe)\b.*$"""), "")
        val a = PenaAiPiss.parseArticle(e.title, e.url, clean)
        return a.copy(site = siteOf(e.url)?.name ?: "Situs pesantren")
    }

    /** Cari paling banyak [max] tulisan yang judulnya memang membahas persoalan ini, dari situs yang berbeda. */
    suspend fun search(context: Context, phrases: List<String>, max: Int = 2): List<PenaAiPiss.Article> = coroutineScope {
        val wanted = phrases.map { PenaAiPiss.terms(it).take(3) }.filter { it.isNotEmpty() }.distinct().take(2)
        if (wanted.isEmpty()) return@coroutineScope emptyList()
        suspend fun fetch(site: Site, path: String, key: String): String? {
            if ((resting[site.host] ?: 0L) > System.currentTimeMillis()) return null
            return try { PenaAiSources.fetchFeed(context, "https://${site.host}/wp-json/wp/v2/posts$path", key, ::isJson) }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { resting[site.host] = System.currentTimeMillis() + REST; null }
        }
        val found = SITES.map { site -> async {
            // Berurutan per situs agar tidak membebani server pondok
            wanted.flatMap { t ->
                fetch(site, "?per_page=10&orderby=relevance&_fields=id,link,title&search=${URLEncoder.encode(t.joinToString(" "), "UTF-8")}",
                    "k_pes_${site.host}_${t.joinToString("_")}")?.let { raw -> runCatching { parseEntries(raw, site) }.getOrNull() }.orEmpty()
            }
        } }.awaitAll().flatten().distinctBy { it.id }
        PenaAiPiss.pick(found, wanted, max + 2).map { e -> async {
            val site = siteOf(e.url) ?: return@async null
            fetch(site, "/${e.id.substringAfter('/')}?_fields=content", "k_pes_${e.id}")?.let { raw ->
                runCatching { parseArticle(e, JSONObject(raw.trim()).getJSONObject("content").optString("rendered")) }.getOrNull()
            }
        } }.awaitAll().filterNotNull().filter(::substantial).distinctBy { it.site }.take(max)
    }
}
