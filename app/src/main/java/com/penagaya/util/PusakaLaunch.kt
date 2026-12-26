package com.penagaya.util

import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Permintaan sekali jalan dari notifikasi pengingat: buka halaman Presensi di Pusaka.
 * Hanya berpindah halaman; tombol presensi tetap ditekan sendiri oleh pengguna di portal.
 * Bila pengguna belum masuk, halaman login dibiarkan; setelah masuk, Pusaka dipindah ke halaman Presensi satu kali.
 */
object PusakaLaunch {
    const val EXTRA_PAGE = "pusaka_page"
    const val PAGE_PRESENCE = "presence"
    const val HOST = "pusaka-v3.kemenag.go.id"
    const val PRESENCE_URL = "https://$HOST/profile/presence"

    var wantPresence by mutableStateOf(false)

    enum class Step { WAIT, DONE, GO }

    /** Langkah untuk alamat yang baru dimuat: tunggu (halaman login/situs lain), selesai, atau pindah ke Presensi. */
    fun stepFor(url: String?): Step {
        val uri = runCatching { java.net.URI(url ?: return Step.WAIT) }.getOrNull() ?: return Step.WAIT
        if (uri.host != HOST) return Step.WAIT
        val path = uri.path.orEmpty().trimEnd('/')
        return when {
            path.startsWith("/profile/presence") -> Step.DONE
            path == "/login" -> Step.WAIT
            else -> Step.GO
        }
    }

    /** Dipanggil saat halaman selesai dimuat. Mengembalikan true bila berpindah ke halaman Presensi. */
    fun maybeRoute(view: WebView?, url: String?): Boolean {
        if (!wantPresence || view == null) return false
        return when (stepFor(url)) {
            Step.WAIT -> false
            Step.DONE -> { wantPresence = false; false }
            Step.GO -> { wantPresence = false; view.loadUrl(PRESENCE_URL); true }
        }
    }
}
