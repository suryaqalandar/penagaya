package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.SkpKhas
import com.penagaya.util.SkpRhk
import kotlinx.coroutines.delay

/** Satu pasang warna pastel untuk tiap RHK: kotaknya (muda), latar nomornya, dan angkanya. Hanya pembeda, tidak membawa arti baik atau buruk. */
private class Pastel(kotak: List<Long>, latar: List<Long>, angka: List<Long>) { val isi = List(kotak.size) { Triple(Color(kotak[it]), Color(latar[it]), Color(angka[it])) } }
private val PASTEL = Pastel(
    listOf(0xFFD9F2FF, 0xFFFFE9D8, 0xFFDDF5E4, 0xFFF5E8FF, 0xFFF3EFD5, 0xFFFFE5E6, 0xFFD5F5F5, 0xFFE7EDFF, 0xFFE8F2DA, 0xFFFFE5F3, 0xFFFAECD5, 0xFFDFF0FF, 0xFFCEEAFF, 0xFFFAE2C7, 0xFFCCF0DF, 0xFFF4DDF9, 0xFFE7E9C7, 0xFFFFDBD7, 0xFFC4F0F5, 0xFFE2E3FF, 0xFFDAEED0, 0xFFFFDAE8, 0xFFF2E6C5, 0xFFD8E7FF),
    listOf(0xFF9DDCFF, 0xFFFBC79C, 0xFFA8E3BB, 0xFFE3C4FC, 0xFFDFD496, 0xFFFFBDC1, 0xFF90E4E3, 0xFFC2CFFF, 0xFFC6DDA2, 0xFFFBBDDF, 0xFFEFCD95, 0xFFAFD6FF, 0xFF87C8FF, 0xFFEBB576, 0xFF7DD6B1, 0xFFDFACEA, 0xFFC5C778, 0xFFFCA7A0, 0xFF66D4E0, 0xFFBAB8FF, 0xFFA4D08D, 0xFFF6A5C4, 0xFFDABE71, 0xFFA1C0FF),
    listOf(0xFF004666, 0xFF5F3302, 0xFF0B4C2B, 0xFF4D3161, 0xFF4A4000, 0xFF652A31, 0xFF004D4E, 0xFF333B6C, 0xFF35470B, 0xFF5E2B4A, 0xFF573900, 0xFF1D406B, 0xFF003459, 0xFF4C2700, 0xFF003E26, 0xFF44214C, 0xFF353400, 0xFF551C1A, 0xFF003D46, 0xFF2E295A, 0xFF1D3A06, 0xFF511C34, 0xFF422E00, 0xFF1C2F5C)
)
private val PASTEL_GELAP = Pastel(
    listOf(0xFF20333E, 0xFF3D2D20, 0xFF233529, 0xFF352C3D, 0xFF34311E, 0xFF3F2A2B, 0xFF1C3535, 0xFF2B2F41, 0xFF2D3321, 0xFF3C2A34, 0xFF392F1D, 0xFF253140, 0xFF2C3C4A, 0xFF453828, 0xFF2B4036, 0xFF423545, 0xFF3B3C29, 0xFF4A3432, 0xFF263F42, 0xFF38384B, 0xFF333E2E, 0xFF48343B, 0xFF413A27, 0xFF323A4C),
    listOf(0xFF8EC6E7, 0xFFE2B38D, 0xFF97CDA9, 0xFFCDB1E2, 0xFFC9BF87, 0xFFEAAAAE, 0xFF82CDCD, 0xFFAFBBEF, 0xFFB3C792, 0xFFE2ABC9, 0xFFD7B986, 0xFF9DC1EE, 0xFF78B3E5, 0xFFD3A268, 0xFF6EC09D, 0xFFC799D2, 0xFFB0B269, 0xFFE2958E, 0xFF59BEC9, 0xFFA6A4E6, 0xFF92BA7D, 0xFFDD93AF, 0xFFC4AA63, 0xFF8FACE9),
    listOf(0xFF002A3F, 0xFF3B1E02, 0xFF062F19, 0xFF2F1D3C, 0xFF2D2700, 0xFF3F181D, 0xFF002F2F, 0xFF1E2343, 0xFF202B06, 0xFF3A192D, 0xFF362200, 0xFF102743, 0xFF062942, 0xFF392000, 0xFF002F1F, 0xFF331C38, 0xFF282900, 0xFF3F1917, 0xFF002E34, 0xFF242142, 0xFF192D0C, 0xFF3C1928, 0xFF322400, 0xFF182544)
)
private fun pastel(k: SkpKendali, r: SkpRhk, gelap: Boolean) = (if (gelap) PASTEL_GELAP else PASTEL).isi.let { it[k.warna(r).mod(it.size)] }
internal val JUMLAH_PASTEL get() = PASTEL.isi.size

/** Kotak ikon di awal baris yang bukan RHK (Kuantitas, tautan Drive, catatan). */
@Composable
internal fun KotakIkon(gambar: ImageVector, warna: Color, gelap: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.size(30.dp).background(warna.copy(alpha = if (gelap) 0.16f else 0.11f), RoundedCornerShape(9.dp)).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Icon(gambar, null, tint = warna, modifier = Modifier.size(20.dp))
    }
}

/** Benar di dalam [KotakRhk]: tombol barisnya memakai latar putih supaya tidak menyatu dengan warna kotaknya. */
internal val LocalDiKotak = staticCompositionLocalOf { false }

/** Kotak satu RHK, seluruhnya berwarna pastel miliknya. Isinya memakai warna tulisan yang lebih tegas supaya tetap terbaca. */
@Composable
internal fun KotakRhk(k: SkpKendali, r: SkpRhk, w: SkpWarna, dalam: PaddingValues = PaddingValues(horizontal = 14.dp), isi: @Composable ColumnScope.(SkpWarna) -> Unit) {
    val x = remember(w.gelap) { SkpWarna(w.gelap, diKotak = true) }
    CompositionLocalProvider(LocalDiKotak provides true) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pastel(k, r, w.gelap).first).padding(dalam)) { isi(x) }
    }
}

/** Nomor RHK persis seperti di SKP, di atas warna pastel miliknya; sama di semua halaman dan semua periode. */
@Composable
internal fun NomorRhk(k: SkpKendali, r: SkpRhk, gelap: Boolean, siap: Boolean = false) = NomorPastel(r.no, k.warna(r), gelap, siap)

/** [siap]: isiannya lengkap dan ikut diisikan; ditandai centang kecil di sudut, di luar angkanya. */
@Composable
internal fun NomorPastel(nomor: String, urut: Int, gelap: Boolean, siap: Boolean = false) {
    val (kotak, latar, warna) = (if (gelap) PASTEL_GELAP else PASTEL).isi.let { it[urut.mod(it.size)] }
    val no = nomor.trim().trimEnd('.'); val f = (if (no.length > 2) 12f else 14.5f) / LocalDensity.current.fontScale.coerceAtLeast(1f)
    Box(Modifier.size(30.dp).clearAndSetSemantics { contentDescription = listOfNotNull(if (no.isBlank()) null else "Nomor $no", if (siap) "siap diisi" else null).joinToString(", ") }) {
        Box(Modifier.fillMaxSize().background(latar, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            Text(no, color = warna, fontSize = f.sp, lineHeight = (f * 1.2f).sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
        if (siap) Box(Modifier.align(Alignment.BottomEnd).offset(x = 9.dp, y = 9.dp).requiredSize(18.dp).background(kotak, CircleShape).padding(2.dp).background(if (gelap) Color(0xFF6BD6AE) else Color(0xFF0B7A5B), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, null, tint = if (gelap) Color(0xFF0B2A20) else Color.White, modifier = Modifier.size(11.dp))
        }
    }
}

/** Ganti nama satu RHK, langsung terlihat. Hanya tampilan di Penagaya. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SuntingNama(k: SkpKendali, r: SkpRhk, w: SkpWarna, onTutup: () -> Unit) {
    val kini = k.tampil.khas[r.kunci] ?: SkpKhas()
    var nama by remember { mutableStateOf(k.nama(r)) }
    // Ditulis ke perangkat setelah berhenti mengetik, atau saat halamannya ditutup
    LaunchedEffect(kini) { delay(700); k.simpanKhas() }
    DisposableEffect(Unit) { onDispose { k.simpanKhas() } }
    Column(Modifier.fillMaxWidth()) {
        Kolom(nama, { x -> nama = x.replace("\n", " ").take(40); k.aturKhas(r, SkpKhas(nama.trim().let { if (it == k.bawaan(r)) "" else it })) }, w, k.bawaan(r), false, sebaris = true, uraian = "Nama RHK")
        Kecil("Hanya tampilan di Penagaya, isi SKP di e-Kinerja tidak berubah.", w, Modifier.padding(top = 10.dp))
        FlowRow(Modifier.fillMaxWidth().offset(x = 10.dp), horizontalArrangement = Arrangement.End) {
            if (kini != SkpKhas()) TeksKetuk("Kembalikan ke Bawaan", w, w.redup) { k.aturKhas(r, SkpKhas()); nama = k.nama(r) }
            TeksKetuk("Tutup", w, onClick = onTutup)
        }
    }
}
