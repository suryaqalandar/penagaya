package com.penagaya.util

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Penghitung permintaan data di halaman BKN (assets/skp/pantau.js), supaya mesin SKP tahu kapan halamannya sudah selesai memuat.
 * Harus terpasang sebelum halamannya mulai jalan. Perangkat yang tidak mendukungnya memakai jeda biasa di skp.js.
 */
object PantauHalaman {
    val ASAL = setOf("https://bkn.go.id", "https://*.bkn.go.id")
    fun pasang(view: WebView) {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
            WebViewCompat.addDocumentStartJavaScript(view, view.context.assets.open("skp/pantau.js").bufferedReader().use { it.readText() }, ASAL)
        } catch (e: Exception) { Logger.error("Pemantau halaman tidak terpasang", e, "PenagayaApp-SKP") }
    }
}
