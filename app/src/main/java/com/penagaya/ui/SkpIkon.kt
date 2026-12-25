package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Diversity1
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Task
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.Skp
import com.penagaya.util.SkpKhas
import com.penagaya.util.SkpRhk
import kotlinx.coroutines.delay

/** Gambar dan nama tiap kunci ikon dari [Skp.ikon]. Susunannya juga susunan di pilihan ikon. */
private val GAMBAR: Map<String, Pair<ImageVector, String>> = linkedMapOf(
    "rencana" to (Icons.AutoMirrored.Outlined.EventNote to "Rencana"),
    "data" to (Icons.Outlined.Folder to "Data"),
    "bimbingan" to (Icons.Outlined.Groups to "Bimbingan"),
    "rukun" to (Icons.Outlined.Diversity1 to "Kerukunan"),
    "informasi" to (Icons.Outlined.Info to "Informasi"),
    "publikasi" to (Icons.Outlined.Newspaper to "Publikasi"),
    "konsultasi" to (Icons.Outlined.Forum to "Konsultasi"),
    "evaluasi" to (Icons.Outlined.QueryStats to "Evaluasi"),
    "damping" to (Icons.Outlined.Handshake to "Pendampingan"),
    "keluarga" to (Icons.Outlined.FavoriteBorder to "Keluarga"),
    "ibadah" to (Icons.Outlined.Mosque to "Ibadah"),
    "ajar" to (Icons.Outlined.School to "Pembelajaran"),
    "latihan" to (Icons.Outlined.HistoryEdu to "Pelatihan"),
    "kesehatan" to (Icons.Outlined.MedicalServices to "Kesehatan"),
    "layanan" to (Icons.Outlined.SupportAgent to "Layanan"),
    "surat" to (Icons.Outlined.MailOutline to "Surat"),
    "laporan" to (Icons.Outlined.Description to "Laporan"),
    "dokumen" to (Icons.Outlined.Task to "Dokumen"),
    "arsip" to (Icons.Outlined.Inventory2 to "Arsip"),
    "barang" to (Icons.Outlined.Widgets to "Barang"),
    "keuangan" to (Icons.Outlined.AccountBalanceWallet to "Keuangan"),
    "pegawai" to (Icons.Outlined.Badge to "Pegawai"),
    "komputer" to (Icons.Outlined.Computer to "Komputer"),
    "hukum" to (Icons.Outlined.Gavel to "Hukum"),
    "bangunan" to (Icons.Outlined.Construction to "Bangunan"),
    "tani" to (Icons.Outlined.Agriculture to "Pertanian")
)
internal val KUNCI_GAMBAR get() = GAMBAR.keys

/** Warna penanda RHK menurut urutannya; hanya membantu membedakan, tidak membawa arti baik atau buruk. */
private val WARNA_RHK = listOf(0xFF1F6E8C, 0xFF8A5A12, 0xFF2F7D5B, 0xFF7A4B9A, 0xFF2C63B0, 0xFFA8443A, 0xFF0B7F86, 0xFF5A55B5, 0xFF96612B).map { Color(it) }
private val WARNA_RHK_GELAP = listOf(0xFF74C0E0, 0xFFE6B566, 0xFF7FD3AB, 0xFFCDA2EA, 0xFF93B8F5, 0xFFF2A194, 0xFF6FD0D6, 0xFFB0ACF5, 0xFFE8B27C).map { Color(it) }
internal fun warnaRhk(urut: Int, gelap: Boolean): Color = (if (gelap) WARNA_RHK_GELAP else WARNA_RHK).let { it[urut.mod(it.size)] }

/** Kotak ikon di awal baris. [gambar] null: tampilkan [huruf]. */
@Composable
internal fun KotakIkon(gambar: ImageVector?, warna: Color, gelap: Boolean, modifier: Modifier = Modifier, huruf: String = "", ukuran: Dp = 30.dp) {
    Box(modifier.size(ukuran).background(warna.copy(alpha = if (gelap) 0.16f else 0.11f), RoundedCornerShape(9.dp)).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        if (gambar != null) Icon(gambar, null, tint = warna, modifier = Modifier.size(20.dp))
        else (12.5f / LocalDensity.current.fontScale.coerceAtLeast(1f)).let { f -> Text(huruf, color = warna, fontSize = f.sp, lineHeight = (f * 1.2f).sp, fontWeight = FontWeight.Medium, maxLines = 1) }
    }
}

/** Ikon satu RHK; sama di semua halaman SKP. */
@Composable
internal fun IkonRhk(k: SkpKendali, r: SkpRhk, gelap: Boolean, modifier: Modifier = Modifier) =
    KotakIkon(k.ikon(r)?.let { GAMBAR[it]?.first }, warnaRhk(k.urut(r), gelap), gelap, modifier, Skp.inisial(k.nama(r)))

/** Ganti nama dan ikon satu RHK, langsung terlihat. Hanya tampilan di Penagaya. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SuntingKhas(k: SkpKendali, r: SkpRhk, isDark: Boolean, w: SkpWarna, onTutup: () -> Unit) {
    val kini = k.tampil.khas[r.kunci] ?: SkpKhas(); val ikon = k.ikon(r) ?: INISIAL
    var nama by remember { mutableStateOf(k.nama(r)) }
    val warna = warnaRhk(k.urut(r), isDark)
    // Ditulis ke perangkat setelah berhenti mengetik, atau saat halamannya ditutup
    LaunchedEffect(kini) { delay(700); k.simpanKhas() }
    DisposableEffect(Unit) { onDispose { k.simpanKhas() } }
    Column(Modifier.fillMaxWidth()) {
        Kolom(nama, { x ->
            nama = x.replace("\n", " ").take(40)
            k.aturKhas(r, kini.copy(nama = nama.trim().let { if (it == k.bawaan(r)) "" else it }))
        }, w, k.bawaan(r), false, sebaris = true, uraian = "Nama RHK")
        FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable fun pilihan(kunci: String, arti: String, isi: @Composable () -> Unit) {
                val s = RoundedCornerShape(12.dp); val ya = ikon == kunci
                Box(Modifier.size(44.dp).clip(s).background(if (ya) warna.copy(alpha = if (isDark) 0.2f else 0.13f) else Color.Transparent).border(if (ya) 1.6.dp else 1.dp, if (ya) warna else w.garis, s)
                    .selectable(ya, role = Role.RadioButton) { k.aturKhas(r, kini.copy(ikon = if (kunci == (Skp.ikon(k.nama(r), r.rhk) ?: INISIAL)) "" else kunci)) }.semantics { contentDescription = arti }, contentAlignment = Alignment.Center) { isi() }
            }
            GAMBAR.forEach { (kunci, g) -> pilihan(kunci, "Ikon ${g.second}") { Icon(g.first, null, tint = if (ikon == kunci) warna else w.redup, modifier = Modifier.size(22.dp)) } }
            pilihan(INISIAL, "Ikon Huruf") { Text(Skp.inisial(k.nama(r)), color = if (ikon == INISIAL) warna else w.redup, fontSize = (14f / LocalDensity.current.fontScale.coerceAtLeast(1f)).sp, fontWeight = FontWeight.Medium, modifier = Modifier.clearAndSetSemantics {}) }
        }
        Kecil("Hanya tampilan di Penagaya, isi SKP di e-Kinerja tidak berubah.", w, Modifier.padding(top = 12.dp))
        FlowRow(Modifier.fillMaxWidth().offset(x = 10.dp), horizontalArrangement = Arrangement.End) {
            if (kini != SkpKhas()) TeksKetuk("Kembalikan ke Bawaan", w, w.redup) { k.aturKhas(r, SkpKhas()); nama = k.nama(r) }
            TeksKetuk("Tutup", w, onClick = onTutup)
        }
    }
}
