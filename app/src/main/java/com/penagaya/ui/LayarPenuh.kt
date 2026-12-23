package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Lebar isi terbesar: beranda dan daftar, serta halaman formulir/kalender (latarnya tetap memenuhi layar). */
internal val LEBAR_ISI_BERANDA = 1400.dp
internal val LEBAR_ISI_HALAMAN = 760.dp

/** Isi tidak masuk ke lubang kamera atau bilah navigasi samping (HP diputar). */
@Composable
internal fun Modifier.amanSamping(): Modifier = windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))

/** Jarak samping yang sama kiri dan kanan, supaya isi tetap segaris dengan puncak kubah di tengah layar. */
@Composable
internal fun jarakSampingSeimbang(): Dp {
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    return with(density) { maxOf(insets.getLeft(this, dir), insets.getRight(this, dir)).toDp() }
}

/**
 * Portal web memenuhi seluruh layar, termasuk sisi lubang kamera saat HP diputar. Hanya bilah navigasi samping
 * (tiga tombol) yang dihindari karena menutupi halaman. Di lanskap yang pendek, bilah status disembunyikan.
 */
@Composable
internal fun LayarPortal(isDarkTheme: Boolean, content: @Composable () -> Unit) {
    SembunyikanBilahStatus(lanskapPendek())
    Box(
        Modifier.fillMaxSize().background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD))
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
    ) { content() }
}

@Composable
internal fun lanskap(): Boolean = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }

/** HP yang diputar: lebar, tetapi tingginya terbatas. */
@Composable
internal fun lanskapPendek(): Boolean = lanskap() && LocalConfiguration.current.screenHeightDp < 500

/** Sembunyikan bilah status selama [aktif]; geser dari tepi atas untuk memunculkannya sebentar. Dipulihkan saat keluar. */
@Composable
internal fun SembunyikanBilahStatus(aktif: Boolean) {
    val view = LocalView.current
    DisposableEffect(aktif, view) {
        var c: android.content.Context? = view.context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val window = (c as? android.app.Activity)?.window
        if (!aktif || window == null) return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, view)
        val modeLama = window.attributes.layoutInDisplayCutoutMode
        // Tanpa ini Android lama memberi pita hitam di sisi lubang kamera begitu bilah status disembunyikan
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (android.os.Build.VERSION.SDK_INT >= 30) android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            else android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.statusBars())
            window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = modeLama }
        }
    }
}
