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
}
