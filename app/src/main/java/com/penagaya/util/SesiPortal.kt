package com.penagaya.util

import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.webkit.CookieManagerCompat
import androidx.webkit.WebViewFeature
import java.net.URI

/**
 * Mengenali sesi masuk yang habis tanpa pemberitahuan: halaman dilempar ke layanan lain lalu kembali lagi, berulang-ulang, dan tidak
 * pernah sampai ke tujuan. Hitungan murni; yang dicatat hanya alamat tanpa parameternya, dan hanya di memori.
 */
class JejakHalaman {
    private class Singgah(val host: String, val halaman: String, val tampil: Boolean, val pada: Long)
    private val jejak = ArrayDeque<Singgah>()
    private val alamat = linkedMapOf<String, String>()

    /** Alamat yang pernah dilalui, untuk mengetahui milik siapa sesi yang harus dihapus. */
    val dilalui: List<String> get() = alamat.values.toList()

    /**
     * [tampil]: halamannya benar-benar selesai dibuka; selain itu hanya dilewati (pengalihan). Hasilnya true bila halaman yang sama
     * sudah tiga kali tampil dalam semenit dan di antaranya selalu sempat ke situs lain, atau lima kali dalam 15 detik.
     */
    fun catat(url: String?, tampil: Boolean, pada: Long): Boolean {
        val u = try { URI(url.orEmpty().substringBefore('?').substringBefore('#')) } catch (_: Exception) { return false }
        val host = u.host?.lowercase() ?: return false
        if (u.scheme != "https" && u.scheme != "http") return false
        val halaman = host + u.path.orEmpty().trimEnd('/')
        alamat[halaman] = "https://$host${u.path.orEmpty().ifBlank { "/" }}"
        jejak.lastOrNull()?.let { if (it.halaman == halaman && it.tampil == tampil) return false }
        jejak.addLast(Singgah(host, halaman, tampil, pada))
        while (jejak.first().pada < pada - 60_000 || jejak.size > 80) jejak.removeFirst()
        if (!tampil) return false
        val sama = jejak.indices.filter { jejak[it].tampil && jejak[it].halaman == halaman }
        val berputar = sama.size >= 3 && sama.takeLast(3).zipWithNext().all { (a, b) -> (a + 1 until b).any { jejak[it].host != host } }
        return berputar || sama.count { jejak[it].pada >= pada - 15_000 } >= 5
    }

    /** Pengguna sendiri yang kembali atau memuat ulang: bukan tanda sesi habis. */
    fun mulaiLagi() = jejak.clear()
}

object SesiPortal {
    /** Perintah penghapus satu cookie. [info] berisi "nama=nilai; domain=…; path=…" bila WebView bisa memberikannya. */
    internal fun penghapus(info: String): String? {
        val bagian = info.split(';').map { it.trim() }; val nama = bagian.first().substringBefore('=').trim(); if (nama.isEmpty()) return null
        fun atribut(n: String) = bagian.drop(1).firstOrNull { it.substringBefore('=').trim().equals(n, true) }?.substringAfter('=', "")?.trim()?.ifBlank { null }
        val domain = atribut("domain")?.takeIf { it.startsWith(".") }
        return listOfNotNull("$nama=", "Max-Age=0", "Path=${atribut("path") ?: "/"}", domain?.let { "Domain=$it" }, "Secure").joinToString("; ")
    }

    /**
     * Menghapus sesi masuk satu layanan di aplikasi ini saja, seperti keluar akun: cookie dan data situs untuk host di bawah [domain].
     * Portal lain dan akun yang disimpan pengguna tidak tersentuh. Masuknya lagi tetap oleh pengguna, termasuk OTP.
     */
    fun hapus(domain: String, alamat: List<String>) {
        val milik = alamat.filter { a -> try { URI(a).host.orEmpty().let { it == domain || it.endsWith(".$domain") } } catch (_: Exception) { false } }
        val cm = CookieManager.getInstance()
        val rinci = runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.GET_COOKIE_INFO) }.getOrDefault(false)
        milik.forEach { a ->
            runCatching {
                if (rinci) CookieManagerCompat.getCookieInfo(cm, a).mapNotNull(::penghapus).forEach { cm.setCookie(a, it) }
                else cm.getCookie(a).orEmpty().split(';').map { it.substringBefore('=').trim() }.filter { it.isNotEmpty() }.forEach { n ->
                    // Letak cookie tidak diketahui: coba tiap tingkat alamatnya
                    val jalur = URI(a).path.orEmpty().split('/').filter { it.isNotEmpty() }.runningFold("/") { x, y -> x.trimEnd('/') + "/" + y }
                    jalur.flatMap { j -> listOf(j, "$j/") }.distinct().forEach { j -> cm.setCookie(a, "$n=; Max-Age=0; Path=$j; Secure"); cm.setCookie(a, "$n=; Max-Age=0; Path=$j; Domain=.$domain; Secure") }
                }
            }
        }
        milik.map { "https://" + URI(it).host }.distinct().forEach { runCatching { WebStorage.getInstance().deleteOrigin(it) } }
        runCatching { cm.flush() }
    }

    /** Layanan BKN yang menyimpan sesi masuk; dipakai saat jejak halamannya sudah tidak ada, mis. aplikasi ditutup paksa. */
    val BKN = listOf("asndigital", "kinerja", "sso-siasn", "siasn", "myasn").map { "https://$it.bkn.go.id/" }

    /**
     * Membersihkan satu layanan sampai tuntas: cookie, cache, dan data yang disimpan skrip halamannya (localStorage), lalu [selesai]
     * dipanggil sekali. [hapus] saja tidak cukup: WebStorage.deleteOrigin tidak menyentuh localStorage, sehingga data masuk yang lama
     * tertinggal dan e-Kinerja terus menolak sampai pengguna menekan Hapus Cache sendiri (kejadian 29 Des 2026).
     */
    fun bersihkan(domain: String, alamat: List<String>, view: android.webkit.WebView? = null, selesai: () -> Unit = {}) {
        var sudah = false; val sekali = { if (!sudah) { sudah = true; selesai() } }
        val utama = android.os.Handler(android.os.Looper.getMainLooper())
        hapus(domain, alamat)
        val khusus = runCatching {
            WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA).also { if (it) androidx.webkit.WebStorageCompat.deleteBrowsingDataForSite(WebStorage.getInstance(), domain) { sekali() } }
        }.getOrDefault(false)
        // Perangkat lama tidak bisa memilih satu situs
        if (!khusus) runCatching { WebStorage.getInstance().deleteAllData(); view?.clearCache(true) }
        // Bila tidak ada kabar selesai, jangan sampai halamannya tidak pernah dibuka
        utama.postDelayed({ sekali() }, if (khusus) 3_000L else 400L)
    }

    /**
     * Membuka halaman dengan cache dan data skrip yang bersih, sama seperti menekan Hapus Cache lalu memuat ulang. Dibersihkan sebelum
     * halamannya dimuat, bukan sesudahnya. Cookie tidak disentuh, jadi yang masih masuk tetap masuk.
     */
    fun bukaSegar(view: android.webkit.WebView, url: String) {
        runCatching { view.clearCache(true); WebStorage.getInstance().deleteAllData() }
        // Penghapusannya berjalan di belakang; beri waktu sebentar supaya tidak mengenai halaman yang baru
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { view.loadUrl(url) } }, 200L)
    }
}
