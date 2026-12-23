package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

/** Pembungkus portal web: memenuhi layar, tetapi halamannya tidak tertutup lubang kamera. */
@Composable
internal fun LayarPortal(isDarkTheme: Boolean, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD)).amanSamping()) { content() }
}
