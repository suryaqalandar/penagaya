package com.penagaya.util

import java.net.HttpURLConnection
import java.net.URL

/**
 * Bahtsul masail NU Online (islam.nu.or.id) sebagai salah satu sumber hukum Pena AI.
 * NU Online tidak punya API, jadi artikel dicari lewat Google Search bawaan Gemini (dibatasi ke
 * situs NU Online), lalu halaman artikelnya dibaca langsung agar isinya terverifikasi.
 */
object PenaAiNuOnline {
    data class Article(val title: String, val url: String, val text: String)

    /** Rubrik keislaman yang dipakai (bukan berita). */
    private val RUBRIK = setOf("bahtsul-masail", "syariah", "ubudiyah", "ilmu-tauhid", "tasawuf-akhlak")

    /** URL artikel NU Online yang sah untuk dibaca, dinormalkan ke islam.nu.or.id. */
    internal fun normalize(raw: String): String? {
        val u = runCatching { URL(raw.trim().trimEnd('.', ',', ')', ']')) }.getOrNull() ?: return null
        if (!u.host.endsWith("nu.or.id")) return null
        val parts = u.path.trim('/').split('/')
        if (parts.size != 2 || parts[0] !in RUBRIK || parts[1].length < 10) return null
        return "https://islam.nu.or.id/${parts[0]}/${parts[1]}"
    }

    /** Ikuti satu pengalihan (tautan perantara Google) tanpa mengunduh isinya. */
    internal fun resolveRedirect(link: String): String = runCatching {
        if (!link.contains("grounding-api-redirect")) return link
        val c = (URL(link).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false; connectTimeout = 8_000; readTimeout = 8_000; requestMethod = "GET"
        }
        val loc = c.getHeaderField("Location"); c.disconnect()
        loc ?: link
    }.getOrDefault(link)

    /** Ambil judul dan isi artikel (bagian #detail-content), tanpa menu dan daftar terpopuler. */
    internal fun parseArticle(html: String, url: String): Article? {
        val title = Regex("""<meta property="og:title" content="([^"]*)"""").find(html)?.groupValues?.get(1)?.let { decode(it) }
            ?: return null
        val i = html.indexOf("id=\"detail-content\"")
        if (i < 0) return null
        var t = html.substring(i, minOf(html.length, i + 80_000))
            .replace(Regex("(?s)<script.*?</script>"), "")
            .replace(Regex("(?s)<style.*?</style>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n").replace(Regex("(?i)</p>"), "\n")
            .replace(Regex("<[^>]+>"), "")
        t = decode(t).removePrefix("id=\"detail-content\">")
        t = t.lines().map { it.replace(Regex("[ \\t\\u00A0]+"), " ").trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        // Potong bagian setelah artikel
        listOf("\nTags\n", "\nTerpopuler\n").map { t.indexOf(it) }.filter { it > 0 }.minOrNull()?.let { t = t.substring(0, it) }
        // Buang tautan "Baca Juga" beserta judul di bawahnya
        t = t.replace(Regex("""Baca Juga\n[^\n]*\n"""), "")
        if (t.length < 200) return null
        return Article(title, url, t.trim())
    }

    private fun decode(s: String) = android.text.Html.fromHtml(s, android.text.Html.FROM_HTML_MODE_LEGACY).toString()

    internal fun fetch(url: String): Article? = runCatching {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 12_000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) Penagaya")
        }
        val code = c.responseCode
        val body = if (code in 200..299) c.inputStream.bufferedReader().readText() else ""
        c.disconnect()
        parseArticle(body, url)
    }.getOrNull()

    /** Prompt pencarian untuk Gemini + Google Search. */
    internal fun searchPrompt(question: String) = """
        Cari di situs NU Online (islam.nu.or.id) artikel rubrik Bahtsul Masail, Syariah, atau Ubudiyah yang menjawab persoalan berikut.
        Gunakan Google Search dengan kata kunci yang diawali "site:islam.nu.or.id".
        Tuliskan HANYA alamat URL artikel yang benar-benar membahas persoalan ini (paling banyak 3), satu per baris. Bila tidak ada, tulis: TIDAK ADA.

        Persoalan:
        ${question.take(1500)}
    """.trimIndent()
}
