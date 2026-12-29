package com.penagaya.ui

import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/**
 * Melarang Android menggeser seluruh layar saat papan ketik terbuka. Dipasang di halaman jendela utama yang ruangnya sudah diatur
 * `imePadding()`; bila keduanya jalan, jaraknya dobel: bilah atas hilang dan kolom ketiknya melayang di tengah layar.
 *
 * Sejak Android 11 tinggi papan ketik tetap sampai ke `WindowInsets.ime` dengan ADJUST_NOTHING, sama seperti yang dipakai dialog Compose.
 * ADJUST_RESIZE saja tidak cukup, karena layarnya kadang tetap tergeser. Android 10 ke bawah masih memerlukan ADJUST_RESIZE.
 */
internal object PapanKetik {
    private class Pemakai(val semula: Int, var jumlah: Int)
    private val dipakai = java.util.WeakHashMap<Window, Pemakai>()
    val MODE = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING else @Suppress("DEPRECATION") WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE

    /** Halaman yang bertumpuk memakai satu catatan, supaya mode semula baru dikembalikan sesudah yang terakhir ditutup. */
    fun pasang(w: Window) {
        val semula = w.attributes.softInputMode
        dipakai.getOrPut(w) { Pemakai(semula, 0) }.jumlah++
        atur(w, (semula and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or MODE)
    }
    fun lepas(w: Window) { dipakai[w]?.let { if (--it.jumlah <= 0) { dipakai.remove(w); atur(w, it.semula) } } }
    /** Bukan lewat Window.setSoftInputMode: nilai 0 (bawaan) diabaikan di sana, jadi mode semula tidak pernah kembali. */
    private fun atur(w: Window, mode: Int) { w.attributes = w.attributes.apply { softInputMode = mode } }
}

@Composable
internal fun PapanKetikTanpaGeser() {
    val view = LocalView.current
    DisposableEffect(view) {
        var c: android.content.Context? = view.context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val w = (c as? android.app.Activity)?.window
        w?.let(PapanKetik::pasang)
        onDispose { w?.let(PapanKetik::lepas) }
    }
}
