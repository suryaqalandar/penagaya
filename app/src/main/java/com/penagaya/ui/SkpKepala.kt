package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/** Isi kepala halaman utama SKP: satu tugas saja. [maju]: satu ruas per periode, terisi bila periodenya lengkap. [urut]: letaknya di urutan langkah, mis. "Langkah 1 dari 5". */
internal class SkpTugasUtama(val judul: String, val ket: String, val maju: List<Boolean> = emptyList(), val tombol: String? = null, val urut: String = "", val aksi: () -> Unit = {})

/** Warna kepala halaman utama SKP; biru laut, tanpa garis emas: emas hanya di kubah beranda. */
internal object WarnaKepala {
    fun atas(gelap: Boolean) = if (gelap) Color(0xFF122F42) else Color(0xFF17465F)
    fun bawah(gelap: Boolean) = if (gelap) Color(0xFF1A475E) else Color(0xFF1F5C78)
    val RUAS = Color(0xFFE8B94A)
    val KET = Color(0xFFD3E4EC)
}

private val JARI_MOTIF = 124.dp

/** Mandala halaman utama di kedua sudut atas. [geser]: jarak bidang ini dari tepi atas layar, supaya motifnya bersambung. */
internal fun Modifier.motifSudut(geser: () -> Int): Modifier = drawWithCache {
    // Goresannya banyak: digambar sekali, lalu dipakai ulang di setiap bingkai
    val r = ceil(JARI_MOTIF.toPx()).toInt().coerceAtLeast(1); val gambar = ImageBitmap(r, r)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(gambar), Size(r.toFloat(), r.toFloat())) { with(BatikLatar) { drawMandalaSudut(r.toFloat()) } }
    onDrawBehind {
        val y = -geser().toFloat()
        if (y + r > 0f) clipRect {
            drawImage(gambar, Offset(0f, y), alpha = 0.1f)
            scale(-1f, 1f) { drawImage(gambar, Offset(0f, y), alpha = 0.1f) }
        }
    }
}

/** Kepala halaman utama SKP. [ringkas]: tombolnya di samping judul, untuk layar yang pendek. */
@Composable
internal fun SkpKepala(x: SkpTugasUtama, gelap: Boolean, sempit: Boolean, ringkas: Boolean, geser: () -> Int) {
    Column(
        Modifier.fillMaxWidth().drawBehind {
            val sudut = CornerRadius(30.dp.toPx())
            fun bidang(h: Float) = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, h, bottomRightCornerRadius = sudut, bottomLeftCornerRadius = sudut)) }
            drawPath(bidang(size.height), Brush.verticalGradient(listOf(WarnaKepala.atas(gelap), WarnaKepala.bawah(gelap)), 0f, size.height))
        }.motifSudut(geser).amanSamping(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        @Composable fun tulisan(m: Modifier) = Column(m) {
            val u = if (sempit) 21f else 25f
            if (x.urut.isNotEmpty()) Text(x.urut, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(bottom = 8.dp).background(Color.White.copy(alpha = 0.14f), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp))
            Text(x.judul, color = Color.White, fontSize = u.sp, lineHeight = (u * 1.3f).sp, fontWeight = FontWeight.Medium)
            Text(x.ket, color = WarnaKepala.KET, fontSize = 14.5.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 3.dp))
            if (x.maju.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 18.dp).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                x.maju.forEach { Box(Modifier.weight(1f).height(6.dp).background(if (it) WarnaKepala.RUAS else Color.White.copy(alpha = 0.2f), CircleShape)) }
            }
        }
        @Composable fun tombol(m: Modifier) { if (x.tombol != null) TombolPutih(x.aksi, m.heightIn(min = 50.dp), isi = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
            Text(x.tombol, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        } }
        val m = Modifier.widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = if (ringkas) 4.dp else 12.dp, bottom = if (ringkas) 20.dp else 25.dp)
        if (ringkas && x.tombol != null) Row(m, verticalAlignment = Alignment.CenterVertically) { tulisan(Modifier.weight(1f)); tombol(Modifier.padding(start = 28.dp).width(230.dp)) }
        else Column(m) { tulisan(Modifier.fillMaxWidth()); tombol(Modifier.padding(top = 20.dp).fillMaxWidth()) }
    }
}

/** Jam dan baterai di bilah status: terang di atas bidang gelap, gelap di atas halaman terang. Dipulihkan saat keluar. */
@Composable
internal fun IkonBilahStatus(terang: Boolean) {
    val view = LocalView.current
    DisposableEffect(terang, view) {
        var c: android.content.Context? = view.context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val bilah = (c as? android.app.Activity)?.window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val semula = bilah?.isAppearanceLightStatusBars
        bilah?.isAppearanceLightStatusBars = !terang
        onDispose { if (bilah != null && semula != null) bilah.isAppearanceLightStatusBars = semula }
    }
}
