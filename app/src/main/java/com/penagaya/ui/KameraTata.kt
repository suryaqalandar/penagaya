package com.penagaya.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Style
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.penagaya.util.GpsLocationDetails

/** Lebar panel tombol di lanskap: cukup untuk kapsul GPS dan dua tombol ikon, tetapi tidak menyita bingkai foto. */
private val PANEL_MIN = 280.dp
private val PANEL_MAX = 380.dp

/**
 * Tata letak Kamera GPS.
 * - Tegak: bar atas, bingkai foto 3:4 di tengah, tombol di bawah.
 * - Lanskap: bingkai foto 4:3 di kiri setinggi layar, semua tombol di panel kanan (dekat ibu jari).
 *
 * Ketiga bagian selalu berada di susunan yang sama, jadi pratinjau kamera tidak dibuat ulang saat HP diputar.
 */
@Composable
internal fun KameraTata(
    lanskap: Boolean,
    modifier: Modifier = Modifier,
    atas: @Composable () -> Unit,
    bidik: @Composable () -> Unit,
    kontrol: @Composable () -> Unit
) {
    Layout(
        contents = listOf(atas, bidik, kontrol),
        modifier = modifier.fillMaxSize().then(if (lanskap) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
    ) { (mAtas, mBidik, mKontrol), c ->
        val w = c.maxWidth
        val h = c.maxHeight
        if (lanskap) {
            val penuh = h * 4 / 3
            val panel = (w - penuh).coerceIn(PANEL_MIN.roundToPx().coerceAtMost(w / 2), PANEL_MAX.roundToPx().coerceAtLeast(1))
            val bw = minOf(w - panel, penuh)
            val bh = bw * 3 / 4
            val pc = Constraints(minWidth = panel, maxWidth = panel, maxHeight = h)
            val a = mAtas.map { it.measure(pc) }
            val sisa = (h - (a.maxOfOrNull { it.height } ?: 0)).coerceAtLeast(0)
            val k = mKontrol.map { it.measure(pc.copy(maxHeight = sisa)) }
            val b = mBidik.map { it.measure(Constraints.fixed(bw, bh)) }
            layout(w, h) {
                b.forEach { it.place((w - panel - bw) / 2, (h - bh) / 2) }
                a.forEach { it.place(w - panel, 0) }
                k.forEach { it.place(w - panel, h - sisa + (sisa - it.height) / 2) }
            }
        } else {
            val lebar = minOf(w, 640.dp.roundToPx())
            val pc = Constraints(minWidth = lebar, maxWidth = lebar, maxHeight = h)
            val a = mAtas.map { it.measure(pc) }
            val k = mKontrol.map { it.measure(pc) }
            val ha = a.maxOfOrNull { it.height } ?: 0
            val hk = k.maxOfOrNull { it.height } ?: 0
            val sisa = (h - ha - hk).coerceAtLeast(0)
            val bw = minOf(w, sisa * 3 / 4)
            val bh = bw * 4 / 3
            val b = mBidik.map { it.measure(Constraints.fixed(bw, bh)) }
            layout(w, h) {
                a.forEach { it.place((w - lebar) / 2, 0) }
                b.forEach { it.place((w - bw) / 2, ha + (sisa - bh) / 2) }
                k.forEach { it.place((w - lebar) / 2, h - hk) }
            }
        }
    }
}

/** Bar atas: GPS di kiri, flash dan impor di kanan. Tanpa tombol kembali; kembali memakai navigasi Android. */
@Composable
internal fun KameraBarAtas(
    lanskap: Boolean,
    quality: GpsQuality,
    details: GpsLocationDetails,
    flashMenyala: Boolean,
    onGps: () -> Unit,
    onFlash: () -> Unit,
    onImpor: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (lanskap) Modifier else Modifier.statusBarsPadding().displayCutoutPadding())
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { GpsStatusChip(quality, details, onGps) }
        CamIconButton(
            icon = if (flashMenyala) Icons.Default.FlashOn else Icons.Default.FlashOff,
            description = if (flashMenyala) "Flash menyala. Ketuk untuk mematikan" else "Flash mati. Ketuk untuk menyalakan",
            tint = if (flashMenyala) Cam.Flash else Cam.OnDark,
            onClick = onFlash
        )
        CamIconButton(icon = Icons.Outlined.AddPhotoAlternate, description = "Beri watermark pada foto dari galeri", onClick = onImpor)
    }
}

/** Kontrol: gaya bingkai dan catatan, zoom, lalu galeri · rana · ganti kamera. */
@Composable
internal fun KameraKontrol(
    lanskap: Boolean,
    pendek: Boolean,
    gaya: String,
    catatan: String,
    onGaya: () -> Unit,
    onCatatan: () -> Unit,
    zoom: @Composable () -> Unit,
    galeri: @Composable () -> Unit,
    rana: @Composable () -> Unit,
    gantiKamera: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (lanskap) Modifier else Modifier.navigationBarsPadding())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (lanskap) 4.dp else if (pendek) 8.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (lanskap && !pendek) 16.dp else if (pendek) 4.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CamPill(icon = Icons.Outlined.Style, text = gaya, description = "Gaya bingkai: $gaya. Ketuk untuk mengganti", onClick = onGaya)
            val terisi = catatan.isNotBlank()
            CamPill(
                icon = Icons.Outlined.EditNote,
                // Panel lanskap lebih sempit: tulisannya diringkas, bukan dipotong
                text = if (terisi) catatan else if (lanskap) "Catatan" else "Tambah catatan",
                description = if (terisi) "Catatan foto: $catatan. Ketuk untuk mengubah" else "Tambah catatan foto",
                onClick = onCatatan,
                active = terisi,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        zoom()
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            galeri(); rana(); gantiKamera()
        }
    }
}
