package com.penagaya.util

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Keandalan bersama untuk semua portal web (Pusaka, e-PA, ASN Digital, SSO Kemenag, Pi7).
 *
 * - [wrapPull]: tarik ke bawah untuk memuat ulang. Tidak aktif saat jari berada di peta, kanvas,
 *   video, korsel, area yang masih bisa digulir ke atas, atau lembar bawah/modal/laci yang sedang
 *   terbuka, sehingga menggeser peta presensi atau menutup lembar tidak memicu muat ulang.
 * - [discard]: saat mesin web Android mati (memori penuh), WebView dibuang agar aplikasi tidak
 *   ikut tertutup paksa; layar lalu membuat WebView baru.
 * - [errorMessage]: pesan gagal muat yang membedakan internet mati dan server bermasalah.
 */
object WebReliability {

    private const val PULL_JS = """
(function(){
  if (window.__penagayaPull) return; window.__penagayaPull = 1;
  var RX = /leaflet|mapboxgl|maplibre|ol-viewport|gm-style|esri|swiper|slick|carousel|owl-stage|splide/i;
  var SHEET = /modal|offcanvas|bottom-?sheet|sheet|drawer|dialog|popup|popover|swal|overlay|backdrop/i;
  function blocks(el){
    // Jendela modal terbuka: tarikan untuk jendela itu, bukan untuk memuat ulang halaman
    if (document.querySelector('[aria-modal="true"],dialog[open]')) return true;
    for (; el && el.nodeType === 1 && el !== document.documentElement && el !== document.body; el = el.parentElement) {
      var t = el.tagName;
      if (t === 'CANVAS' || t === 'IFRAME' || t === 'VIDEO' || t === 'TEXTAREA' || t === 'SELECT') return true;
      var c = el.className; c = (c && c.baseVal !== undefined) ? c.baseVal : (c || '');
      if (RX.test(c) || RX.test(el.id || '')) return true;
      if (SHEET.test(c) || SHEET.test(el.id || '') || el.getAttribute('role') === 'dialog') return true;
      // Elemen melayang (position: fixed) yang menutupi sebagian layar biasanya lembar bawah atau jendela kecil
      try {
        var st = getComputedStyle(el);
        var h = el.getBoundingClientRect().height;
        // Bingkai aplikasi selebar layar penuh tidak dihitung, agar tarik-muat-ulang di halaman biasa tetap jalan
        if (st.position === 'fixed' && h > window.innerHeight * 0.3 && h < window.innerHeight * 0.97) return true;
      } catch(_) {}
      if (el.scrollTop > 0) {
        var oy = getComputedStyle(el).overflowY;
        if (oy === 'auto' || oy === 'scroll' || oy === 'overlay') return true;
      }
    }
    var se = document.scrollingElement || document.documentElement;
    return se.scrollTop > 0;
  }
  document.addEventListener('touchstart', function(e){
    try { PenagayaPull.block(blocks(e.target)); } catch(_) {}
  }, {capture: true, passive: true});
})();
"""

    private class PullBridge(private val blocked: AtomicBoolean) {
        @JavascriptInterface fun block(b: Boolean) = blocked.set(b)
    }

    /** Bungkus WebView dengan "tarik untuk memuat ulang". Dipanggil di factory AndroidView. */
    @SuppressLint("JavascriptInterface")
    fun wrapPull(webView: WebView): SwipeRefreshLayout {
        val layout = SwipeRefreshLayout(webView.context)
        layout.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        (webView.parent as? ViewGroup)?.removeView(webView)
        layout.addView(webView, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val supported = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT) }.getOrDefault(false)
        if (!supported) {
            // WebView terlalu lama: tanpa deteksi peta, tarik-muat-ulang dimatikan agar presensi aman
            layout.isEnabled = false
            return layout
        }
        val blocked = AtomicBoolean(false)
        webView.addJavascriptInterface(PullBridge(blocked), "PenagayaPull")
        runCatching { WebViewCompat.addDocumentStartJavaScript(webView, PULL_JS, setOf("*")) }
            .onFailure { layout.isEnabled = false }

        layout.setColorSchemeColors(Color.parseColor("#0284C7"), Color.parseColor("#059669"))
        layout.setOnChildScrollUpCallback { _, _ ->
            blocked.get() || webView.scrollY > 0 || webView.canScrollVertically(-1)
        }
        layout.setOnRefreshListener {
            webView.reload()
            var waited = 0
            fun check() {
                if (!layout.isRefreshing) return
                if (webView.progress >= 100 || waited >= 20_000) layout.isRefreshing = false
                else { waited += 250; layout.postDelayed({ check() }, 250) }
            }
            layout.postDelayed({ check() }, 400)
        }
        return layout
    }

    /** Buang WebView yang mesinnya mati. Selalu mengembalikan true (aplikasi tidak ikut tertutup). */
    fun discard(view: WebView?): Boolean {
        runCatching {
            view?.let {
                (it.parent as? ViewGroup)?.removeView(it)
                it.destroy()
            }
        }
        Logger.error("Mesin web (renderer) berhenti; halaman dimuat ulang", null, "PenagayaApp-Web")
        return true
    }

    /** Pesan halaman gagal: internet mati, alamat tak ditemukan, server lambat/gangguan. */
    fun errorMessage(code: Int?, online: Boolean): String = when {
        !online -> "Internet di HP sedang tidak tersambung. Halaman akan dimuat ulang otomatis begitu internet kembali."
        code == WebViewClient.ERROR_HOST_LOOKUP ->
            "Alamat server tidak ditemukan. Biasanya karena sinyal lemah atau jaringan sedang bermasalah. Coba lagi sebentar."
        code == WebViewClient.ERROR_TIMEOUT ->
            "Server terlalu lama merespons. Kemungkinan server sedang sibuk atau gangguan. Coba lagi beberapa saat."
        code == WebViewClient.ERROR_CONNECT ->
            "Tidak bisa terhubung ke server. Kemungkinan server sedang gangguan atau dalam pemeliharaan."
        code == WebViewClient.ERROR_FAILED_SSL_HANDSHAKE ->
            "Koneksi aman ke server gagal dibuat. Coba lagi, atau ganti jaringan (data seluler/WiFi)."
        else -> "Halaman gagal dimuat. Coba lagi dalam beberapa saat."
    }
}
