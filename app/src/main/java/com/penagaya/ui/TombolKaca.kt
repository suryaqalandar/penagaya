package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Gaya tombol Penagaya:
 * - [tombolTimbul]: biru laut dengan bingkai cahaya tipis, hanya untuk tombol utama dan pilihan yang aktif (merah untuk hapus);
 * - [tombolDatar]: polos bergaris tipis tanpa bayangan, untuk tombol pendukung;
 * - [tombolLembut]: biru muda tanpa garis, untuk tombol di dalam baris daftar;
 * - [tombolBening]: tembus pandang bergaris putih, untuk tombol pendukung di atas bidang biru tua;
 * - ikon kecil di daftar (⋮, panah) dan keterangan tetap polos, tidak memakai keduanya.
 * Ubah warna tombol cukup di sini.
 */
object WarnaTombol {
    /** Tulisan dan ikon di atas [tombolTimbul]. */
    val TIMBUL = Color(0xFFF4FAFF)
    /** Tulisan dan ikon tombol datar. */
    fun teks(gelap: Boolean) = if (gelap) Color(0xFFCFE6F2) else Color(0xFF235E7C)
    /** Garis penanda pilihan (hari ini, tanda tangan yang sudah ada). */
    fun aksen(gelap: Boolean) = if (gelap) Color(0xFF6FB1D0) else Color(0xFF2D7391)
    fun hapus(gelap: Boolean) = if (gelap) Color(0xFFFF8087) else Color(0xFFC93A42)
    fun garis(gelap: Boolean) = if (gelap) Color.White.copy(alpha = 0.14f) else Color(0xFFD3DEE6)
    fun datar(gelap: Boolean) = if (gelap) Color(0xFF243140) else Color.White
    /** Tebal garis tombol datar. */
    val TEBAL = 0.8.dp
    /** Tulisan pada bidang putih di dalam tombol timbul (lencana Word). */
    val DALAM = Color(0xFF22566F)
}

val PIL = RoundedCornerShape(50)

/** Tulisan putih yang tampak timbul di atas [tombolTimbul]. */
@Composable
fun teksTimbul(timbul: Boolean = true): TextStyle =
    if (timbul) LocalTextStyle.current.copy(shadow = Shadow(Color(0x8C061E2C), Offset(0f, -1.5f), 0.5f)) else LocalTextStyle.current

private class Kaca(val isi: List<Color>, val tepi: List<Color>, val luar: Color, val bayang: Color)

private val BIRU_TERANG = Kaca(
    listOf(Color(0xFF1F4C66), Color(0xFF286480), Color(0xFF357A99)),
    listOf(Color(0xFF8DBBD0), Color(0xFF3D7690), Color(0xFF478AA6), Color(0xFFA9DDF0)), Color(0xFF12384C), Color(0xFF10344A)
)
private val BIRU_GELAP = Kaca(
    listOf(Color(0xFF1B3C50), Color(0xFF234E67), Color(0xFF2D617E)),
    listOf(Color(0xFF5B8BA5), Color(0xFF2A566F), Color(0xFF33667F), Color(0xFF8CC3DE)), Color(0xFF081820), Color.Black
)
private val MERAH_TERANG = Kaca(
    listOf(Color(0xFF9E2A35), Color(0xFFB93A44), Color(0xFFC9484F)),
    listOf(Color(0xFFEBA3A8), Color(0xFFBC5058), Color(0xFFC65A62), Color(0xFFFFC4C6)), Color(0xFF6B1620), Color(0xFF6E1822)
)
private val MERAH_GELAP = Kaca(
    listOf(Color(0xFF6E1F28), Color(0xFF8A2D37), Color(0xFFA03B45)),
    listOf(Color(0xFFC2747B), Color(0xFF7F333B), Color(0xFF8D3C45), Color(0xFFEFA3A8)), Color(0xFF2A0A0E), Color.Black
)

/** Latar tombol utama. Tombol yang belum bisa dipakai ([aktif] = false) tampil abu datar. */
fun Modifier.tombolTimbul(shape: Shape, gelap: Boolean, aktif: Boolean = true, hapus: Boolean = false, bayangan: Dp = 6.dp): Modifier {
    if (!aktif) return background(if (gelap) Color(0xFF2B3746) else Color(0xFFDDE5EA), shape).clip(shape)
    val k = if (hapus) (if (gelap) MERAH_GELAP else MERAH_TERANG) else (if (gelap) BIRU_GELAP else BIRU_TERANG)
    return shadow(bayangan, shape, ambientColor = k.bayang.copy(alpha = 0.35f), spotColor = k.bayang.copy(alpha = 0.75f))
        .background(Brush.verticalGradient(k.isi), shape)
        .border(0.5.dp, k.luar, shape)
        .padding(0.5.dp)
        .border(0.9.dp, Brush.verticalGradient(0f to k.tepi[0], 0.35f to k.tepi[1], 0.62f to k.tepi[2], 1f to k.tepi[3]), shape)
        .border(1.3.dp, k.luar.copy(alpha = 0.16f), shape)
        .clip(shape)
}

/** Latar tombol pendukung. [ditandai] memberi garis biru laut yang lebih tegas (mis. tanda tangan sudah tersimpan). */
fun Modifier.tombolDatar(shape: Shape, gelap: Boolean, ditandai: Boolean = false): Modifier =
    background(WarnaTombol.datar(gelap), shape)
        .border(if (ditandai) 1.4.dp else WarnaTombol.TEBAL, if (ditandai) WarnaTombol.aksen(gelap) else WarnaTombol.garis(gelap), shape)
        .clip(shape)

/** Latar tombol pendukung di dalam baris daftar (mis. "Pakai 12"): biru muda tanpa garis, supaya beda dari angka yang bisa diubah. */
fun Modifier.tombolLembut(shape: Shape, gelap: Boolean): Modifier = background(if (gelap) Color(0xFF24405A) else Color(0xFFE4F0F6), shape).clip(shape)

/** Latar tombol pendukung di atas bidang biru tua (kepala halaman SKP, keterangan di portal): tembus pandang bergaris putih tipis. */
fun Modifier.tombolBening(shape: Shape): Modifier = background(Color.White.copy(alpha = 0.12f), shape).border(WarnaTombol.TEBAL, Color.White.copy(alpha = 0.38f), shape).clip(shape)

/**
 * Menaruh tulisan sebaris tepat di tengah wadahnya: yang ditengahkan tinggi huruf besarnya, bukan kotak teksnya (yang
 * memuat ruang ekor huruf dan pembulatan jarak baris). Tinggi huruf besar Inter 0,727 dari ukuran hurufnya.
 */
fun Modifier.hurufTengah(ukuran: TextUnit): Modifier = layout { isi, batas ->
    val p = isi.measure(batas); val dasar = p[FirstBaseline]
    if (dasar == AlignmentLine.Unspecified || p[LastBaseline] != dasar) return@layout layout(p.width, p.height) { p.place(0, 0) }
    val pusat = dasar - ukuran.toPx() * 0.3636f; val sisi = ceil(maxOf(pusat, p.height - pusat)).toInt()
    layout(p.width, sisi * 2) { p.place(0, (sisi - pusat).roundToInt()) }
}

private fun androidx.compose.ui.unit.Constraints.lebih(x: Int, y: Int) = androidx.compose.ui.unit.Constraints(minWidth + x, if (hasBoundedWidth) maxWidth + x else maxWidth, minHeight + y, if (hasBoundedHeight) maxHeight + y else maxHeight)
/**
 * Melebarkan bidang ketuk ke luar tempatnya tanpa menggeser isi: dipasang sebelum clickable, lalu sesudahnya padding sebesar yang sama.
 * Dipakai supaya efek sentuh memenuhi kotaknya sampai tepi, tidak berhenti di batas jarak dalam kotak.
 */
fun Modifier.meluber(kiri: Dp, kanan: Dp = kiri, atas: Dp = 0.dp, bawah: Dp = 0.dp): Modifier = layout { isi, batas ->
    val a = kiri.roundToPx(); val b = kanan.roundToPx(); val c = atas.roundToPx(); val d = bawah.roundToPx()
    val p = isi.measure(batas.lebih(a + b, c + d)); layout((p.width - a - b).coerceAtLeast(0), (p.height - c - d).coerceAtLeast(0)) { p.place(-a, -c) }
}

/** Jarak dalam kiri dan kanan dari kotak yang memuat isi ini; diisi oleh kotaknya sendiri untuk [ketukPenuh]. */
val LocalTepiKotak = androidx.compose.runtime.compositionLocalOf { 0.dp }

/** Pengganti clickable untuk baris selebar kotak: efek sentuhnya memenuhi kotak dari tepi ke tepi. */
@Composable
fun Modifier.ketukPenuh(enabled: Boolean = true, onClickLabel: String? = null, role: Role? = Role.Button, onClick: () -> Unit): Modifier {
    val tepi = LocalTepiKotak.current; return meluber(tepi).clickable(enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick).padding(horizontal = tepi)
}

/** Bidang ketuk untuk baris tanpa kotak: bersudut lengkung dan sedikit lebih lebar daripada isinya. Sesudah clickable, pasang padding(horizontal = [lebih]). */
fun Modifier.bidangBaris(lebih: Dp = 10.dp, sudut: Dp = 14.dp): Modifier = meluber(lebih).clip(androidx.compose.foundation.shape.RoundedCornerShape(sudut))

/** Lingkaran pilihan yang belum dicentang: garisnya lebih tegas daripada tombol datar supaya jelas bisa diketuk. */
fun Modifier.kotakCentang(gelap: Boolean): Modifier =
    background(WarnaTombol.datar(gelap), CircleShape)
        .border(1.2.dp, if (gelap) Color(0xFF6B8092) else Color(0xFF8FA9B8), CircleShape)
        .clip(CircleShape)

/** Tombol utama siap pakai. */
@Composable
fun TombolTimbul(
    onClick: () -> Unit, gelap: Boolean, modifier: Modifier = Modifier, aktif: Boolean = true, hapus: Boolean = false,
    shape: Shape = PIL, isi: PaddingValues = PaddingValues(horizontal = 16.dp), content: @Composable RowScope.() -> Unit
) = Tombol(onClick, modifier.tombolTimbul(shape, gelap, aktif, hapus), aktif, isi,
    if (aktif) WarnaTombol.TIMBUL else if (gelap) Color(0xFFA9B8C5) else Color(0xFF4F6472), content)

/** Tombol pendukung siap pakai; [hapus] hanya memerahkan tulisannya. */
@Composable
fun TombolDatar(
    onClick: () -> Unit, gelap: Boolean, modifier: Modifier = Modifier, aktif: Boolean = true, hapus: Boolean = false,
    shape: Shape = PIL, isi: PaddingValues = PaddingValues(horizontal = 16.dp), content: @Composable RowScope.() -> Unit
) = Tombol(onClick, modifier.tombolDatar(shape, gelap), aktif, isi, (if (hapus) WarnaTombol.hapus(gelap) else WarnaTombol.teks(gelap)).let { if (aktif) it else it.copy(alpha = 0.45f) }, content)

/** Tombol utama di atas bidang biru laut (kepala halaman SKP): putih polos, karena [TombolTimbul] tidak terlihat di sana. */
@Composable
fun TombolPutih(onClick: () -> Unit, modifier: Modifier = Modifier, shape: Shape = PIL, isi: PaddingValues = PaddingValues(horizontal = 16.dp), content: @Composable RowScope.() -> Unit) =
    Tombol(onClick, modifier.background(Color.White, shape).clip(shape), true, isi, Color(0xFF1E5F80), content)

@Composable
private fun Tombol(onClick: () -> Unit, modifier: Modifier, aktif: Boolean, isi: PaddingValues, warna: Color, content: @Composable RowScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides warna) {
        Row(
            modifier = modifier.clickable(enabled = aktif, role = Role.Button, onClick = onClick).padding(isi),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, content = content
        )
    }
}
