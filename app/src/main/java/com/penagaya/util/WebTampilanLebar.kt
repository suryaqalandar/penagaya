package com.penagaya.util

import android.webkit.WebView
import kotlin.math.max

/**
 * "Tampilan desktop" untuk portal web (ASN Digital, SSO Kemenag, e-PA).
 *
 * Skala halaman dihitung dari lebar layar saat itu, bukan angka tetap. Dulu skalanya selalu 0,35 (pas untuk HP tegak),
 * sehingga saat HP diputar halaman hanya mengisi separuh layar.
 */
object WebTampilanLebar {
    const val LEBAR = 1280
    private const val LEBAR_MAKS = 2000

    private class Keadaan(var aktif: Boolean, var tabelPenuh: Boolean)
    private val keadaan = java.util.WeakHashMap<WebView, Keadaan>()

    /**
     * Nyalakan atau matikan tampilan lebar untuk halaman yang sedang terbuka. Dipanggil lagi tiap halaman selesai dimuat.
     * Selama aktif, halaman dipaskan ulang sendiri tiap kali lebar layar berubah (HP diputar, layar terbagi).
     */
    fun atur(view: WebView, aktif: Boolean, tabelPenuh: Boolean = false) {
        val k = keadaan.getOrPut(view) {
            view.addOnLayoutChangeListener { _, kiri, _, kanan, _, kiriLama, _, kananLama, _ ->
                if (kanan > kiri && kanan - kiri != kananLama - kiriLama && keadaan[view]?.aktif == true) view.post { terapkan(view) }
            }
            Keadaan(aktif, tabelPenuh)
        }
        k.aktif = aktif; k.tabelPenuh = tabelPenuh
        if (aktif) terapkan(view)
    }

    private fun terapkan(view: WebView) {
        val k = keadaan[view] ?: return
        val dp = view.width / view.resources.displayMetrics.density
        if (k.aktif && dp >= 1f) view.evaluateJavascript(skrip(dp, k.tabelPenuh), null)
    }

    /**
     * [tabelPenuh]: halaman dilebarkan sampai tabel yang terpotong tampil utuh. Bila pelebaran tidak menolong
     * (isi halaman berlebar tetap), kembali ke lebar biasa.
     */
    internal fun skrip(lebarDp: Float, tabelPenuh: Boolean): String = """
(function(dp, dasar, maks, tabel){
  var id = window.__penagayaLebar = (window.__penagayaLebar || 0) + 1;
  var meta = document.querySelector('meta[name="viewport"]');
  if (!meta) {
    meta = document.createElement('meta'); meta.name = 'viewport';
    (document.head || document.documentElement).appendChild(meta);
  }
  function pasang(w){
    var s = Math.floor(dp / w * 10000) / 10000;
    meta.setAttribute('content', 'width=' + w + ', initial-scale=' + s + ', minimum-scale=' + s + ', maximum-scale=5, user-scalable=yes');
  }
  function terpotong(){
    var m = 0;
    document.querySelectorAll('table').forEach(function(t){
      if (!t.getClientRects().length) return;
      for (var p = t.parentElement; p && p !== document.body; p = p.parentElement) {
        if (getComputedStyle(p).overflowX !== 'visible') { m = Math.max(m, p.scrollWidth - p.clientWidth); break; }
      }
    });
    return m;
  }
  var w = dasar;
  pasang(w);
  if (!tabel) return;
  var awal = -1, kali = 0;
  (function ukur(){
    setTimeout(function(){
      if (id !== window.__penagayaLebar) return;
      var k = terpotong();
      if (awal < 0) awal = k;
      if (k <= 4) return;
      if (kali > 0 && k > awal * 0.7) { pasang(dasar); return; }
      if (kali++ >= 3 || w >= maks) return;
      w = Math.min(maks, w + k + 8); pasang(w); ukur();
    }, 250);
  })();
})(${"%.2f".format(java.util.Locale.US, lebarDp)}, ${max(LEBAR, lebarDp.toInt())}, ${max(LEBAR_MAKS, lebarDp.toInt())}, $tabelPenuh);
"""

    /** Ada kolom kata sandi yang tampak di halaman (jawaban "true"/"false"), penanda pasti bahwa ini halaman masuk. */
    const val ADA_KOLOM_SANDI = "(function(){return Array.prototype.some.call(document.querySelectorAll('input[type=password]'),function(e){return e.getClientRects().length>0})})()"
}
