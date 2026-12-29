package com.penagaya.util

import android.net.Uri
import android.webkit.WebView

/**
 * "Tampilan ringkas" e-Kinerja di layar HP (assets/skp/hp.js): satu kartu tiap SKP, periode, dan RHK.
 * Hanya gayanya yang berubah. Di layar lebar dan di tampilan desktop, halamannya tetap seperti aslinya.
 */
object KinerjaRingkas {
    /** Lebar layar terbesar (dp) yang dirapikan; sama dengan LEBAR di hp.js. */
    const val LEBAR = 640
    private var pustaka: String? = null

    fun eKinerja(url: String?): Boolean = Uri.parse(url ?: "").host.orEmpty().lowercase().let { it.startsWith("kinerja") && it.endsWith(".bkn.go.id") }

    /** Boleh dipanggil berulang: halaman yang sudah dirapikan tidak disusun dua kali. */
    fun atur(view: WebView, nyala: Boolean) {
        if (!eKinerja(view.url)) return
        if (!nyala) { view.evaluateJavascript("window.__pgHp&&__pgHp.atur(false)", null); return }
        val js = pustaka ?: try { view.context.assets.open("skp/hp.js").bufferedReader().use { it.readText() } } catch (_: Exception) { return }.also { pustaka = it }
        view.evaluateJavascript("$js;__pgHp.atur(true)", null)
    }
}
