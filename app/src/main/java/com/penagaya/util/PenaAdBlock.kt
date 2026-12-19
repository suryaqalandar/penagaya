package com.penagaya.util

/**
 * Penyaring iklan untuk pembaca sumber Pena AI.
 * - PISS-KTB dibuka tanpa skrip sama sekali: artikelnya HTML biasa dan tetap utuh, sedangkan semua iklannya dipasang skrip.
 * - Situs lain tetap memakai skrip, tetapi permintaan ke jaringan iklan ditolak.
 */
object PenaAdBlock {
    private val HOSTS = listOf(
        "googlesyndication.com", "doubleclick.net", "googleadservices.com", "adtrafficquality.google", "adservice.google.com", "googletagservices.com",
        "adnow.com", "ads1-adnow.com", "mgid.com", "taboola.com", "outbrain.com", "revcontent.com", "popads.net", "popcash.net", "propellerads.com",
        "adsterra.com", "exoclick.com", "exosrv.com", "juicyads.com", "trafficjunky.net", "onclickads.net", "hilltopads.net", "clickadu.com",
        "monetag.com", "a-ads.com", "adnxs.com", "criteo.com", "amazon-adsystem.com", "yllix.com", "bidvertiser.com", "infolinks.com"
    )

    private fun host(url: String) = Regex("""^https?://([^/:?#]+)""", RegexOption.IGNORE_CASE).find(url.trim())?.groupValues?.get(1)?.lowercase().orEmpty()
    private fun under(host: String, domain: String) = host == domain || host.endsWith(".$domain")

    fun isAd(url: String): Boolean = host(url).let { h -> HOSTS.any { under(h, it) } }

    fun scriptsAllowed(url: String): Boolean = !under(host(url), "piss-ktb.com")

    /** Laman PISS-KTB dirapikan sebelum ditampilkan (lihat [cleanPiss]). */
    fun isPiss(url: String): Boolean = under(host(url), "piss-ktb.com")

    private val PISS_CSS = """<style id="penagaya-bersih">
#HTML7,#HTML6,.ntfC,.related-simplify,#sdv-right #search-form{display:none!important}
.pena-cari{display:flex;gap:8px;margin:14px 0 18px;padding:0}
.pena-cari input{flex:1;min-width:0;height:46px;box-sizing:border-box;padding:0 14px;border:1px solid #cfd8d6;border-radius:12px;font-size:16px;background:#fff;color:#1f2933;outline:none;-webkit-appearance:none}
.pena-cari input:focus{border-color:#00695c}
.pena-cari button{height:46px;padding:0 18px;border:0;border-radius:12px;background:#00695c;color:#fff;font-size:15px;font-weight:600}
</style>"""
    private const val PISS_FORM = """<form class="pena-cari" action="/search" method="get" role="search"><input type="search" name="q" placeholder="Cari pertanyaan di PISS-KTB" aria-label="Cari di PISS-KTB" enterkeyhint="search"><button type="submit">Cari</button></form>"""
    private val MAIN_BANNER = Regex("""(<div id='mnceo-tr'[^>]*>\s*<center>.*?</center>)""", RegexOption.DOT_MATCHES_ALL)
    private val MAIN_OPEN = Regex("""(<div id='mnceo-tr'[^>]*>)""")

    /**
     * PISS-KTB dibuka tanpa skrip, jadi iklannya yang berupa gambar biasa tetap tampil dan kolom carinya terselip jauh di
     * bawah. Iklan kaos (atas dan samping), bilah "Download Aplikasi", dan kotak "Baca juga" yang kosong disembunyikan;
     * kolom cari dipasang di bawah kepala situs. Pencarian Blogger tetap berjalan tanpa skrip.
     */
    fun cleanPiss(html: String): String {
        if ("penagaya-bersih" in html) return html
        var out = if ("</head>" in html) html.replaceFirst("</head>", PISS_CSS + "</head>") else PISS_CSS + html
        out = when {
            MAIN_BANNER.containsMatchIn(out) -> MAIN_BANNER.replaceFirst(out) { it.value + PISS_FORM }
            MAIN_OPEN.containsMatchIn(out) -> MAIN_OPEN.replaceFirst(out) { it.value + PISS_FORM }
            else -> out
        }
        return out
    }

    private val client by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    /**
     * Ambil laman utama PISS-KTB lalu rapikan. Bila gagal (jaringan, bukan HTML, bukan 200) mengembalikan null agar
     * WebView memuatnya sendiri seperti biasa.
     */
    fun fetchCleanPiss(url: String, headers: Map<String, String>): android.webkit.WebResourceResponse? = try {
        val req = okhttp3.Request.Builder().url(url).apply {
            headers.forEach { (k, v) -> if (!k.equals("Accept-Encoding", true)) header(k, v) }
        }.build()
        client.newCall(req).execute().use { res ->
            val type = res.header("Content-Type").orEmpty()
            if (res.code != 200 || !type.contains("text/html", true)) null
            else {
                val body = cleanPiss(res.body?.string().orEmpty())
                android.webkit.WebResourceResponse("text/html", "utf-8", 200, "OK", mapOf("Cache-Control" to "no-cache"),
                    java.io.ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)))
            }
        }
    } catch (e: Exception) { null }
}
