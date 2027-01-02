package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.Skp
import com.penagaya.util.SkpInduk
import com.penagaya.util.SkpLaporan
import com.penagaya.util.SkpSusun
import com.penagaya.util.SkpTugas
import java.time.LocalDate

// Langkah menyiapkan SKP tahun baru, dari menyusun RHK sampai disetujui atasan.

internal enum class LangkahBaru(val judul: String, val ket: String) {
    SUSUN("Susun RHK", "RHK, target, dan Lampiran"),
    BUAT("Buat SKP", "Periode dan pendekatannya"),
    ISIKAN("Isikan ke e-Kinerja", "Dari RHK yang sudah disusun"),
    AJUKAN("Ajukan SKP", "Lalu menunggu persetujuan atasan"),
    NILAI("Penilaian Triwulan", "Dibantu seperti biasa")
}

/** Langkah yang sedang dikerjakan. Langkah berikutnya tertutup sampai yang ini tuntas (diminta pemilik). */
internal fun langkahBaru(k: SkpKendali, tahun: Int, induk: SkpInduk?): LangkahBaru = when {
    induk?.tahap == SkpInduk.Tahap.PENGAJUAN -> LangkahBaru.AJUKAN
    !k.bolehBuat(tahun) -> LangkahBaru.SUSUN
    induk == null -> LangkahBaru.BUAT
    k.isiSendiri(tahun) || !k.sudahDiisikan(tahun) -> LangkahBaru.ISIKAN
    else -> LangkahBaru.AJUKAN
}

/** Kepala halaman selama SKP disiapkan: hanya langkah yang sedang dikerjakan. */
internal fun tugasBaru(k: SkpKendali, tahun: Int, nama: String, induk: SkpInduk?, awal: LocalDate, akhir: LocalDate, hariIni: LocalDate): SkpTugasUtama {
    val l = langkahBaru(k, tahun, induk); val susun = k.susun(tahun); val sendiri = k.isiSendiri(tahun); val urut = "Langkah ${l.ordinal + 1} dari ${LangkahBaru.entries.size}"
    val detil = { k.mulai(SkpTugas.Buka(awal, akhir), hariIni) }
    return when (l) {
        LangkahBaru.SUSUN -> SkpTugasUtama("Susun RHK SKP $nama", SkpSusun.ringkas(susun, k.lampiran(tahun)), tombol = if (susun.isEmpty()) "Mulai Menyusun" else "Lanjutkan Menyusun", urut = urut) { k.susunTahun = tahun }
        LangkahBaru.BUAT -> SkpTugasUtama("Buat SKP $nama", if (sendiri) "RHK-nya nanti Anda isi sendiri" else "${susun.size} RHK dan Lampiran sudah siap", tombol = "Buat Sekarang", urut = urut) { k.siapkanSkp(hariIni) }
        LangkahBaru.ISIKAN -> if (sendiri) SkpTugasUtama("Isi RHK SKP $nama", "Anda isi sendiri, lalu ajukan ke atasan", tombol = "Buka Detil SKP", urut = urut, aksi = detil) else {
            val sisa = k.sisaSusun(tahun)
            if (sisa != null) SkpTugasUtama("Isikan RHK SKP $nama", "${sisa.tersimpan.size} dari ${sisa.jumlah} isian sudah tersimpan", tombol = "Selesaikan Sisanya", urut = urut) { k.siapIsi = tahun }
            else SkpTugasUtama("Isikan RHK SKP $nama", "${susun.size} RHK dan Lampiran sudah siap", tombol = ISIKAN, urut = urut) { k.siapIsi = tahun }
        }
        else -> if (induk?.tahap == SkpInduk.Tahap.PENGAJUAN) SkpTugasUtama("Menunggu Persetujuan", "SKP $nama sudah diajukan ke atasan", tombol = "Periksa Status", urut = urut) { k.mulai(SkpTugas.Baca(awal), hariIni) }
        else SkpTugasUtama("Ajukan SKP $nama", "Periksa sekali lagi, lalu ajukan sendiri", tombol = "Buka Detil SKP", urut = urut, aksi = detil)
    }
}

/** Kelima langkahnya. Yang tertutup bergembok; bila diketuk, disebut apa yang masih kurang. */
@Composable
internal fun KartuLangkah(k: SkpKendali, tahun: Int, nama: String, induk: SkpInduk?, isDark: Boolean, w: SkpWarna, onKini: () -> Unit) {
    val kini = langkahBaru(k, tahun, induk); val sendiri = k.isiSendiri(tahun); val susun = k.susun(tahun); val lampiran = k.lampiran(tahun); val diajukan = induk?.tahap == SkpInduk.Tahap.PENGAJUAN
    val siap = k.susunSiap(tahun)
    fun beres(l: LangkahBaru) = l < kini || l == LangkahBaru.BUAT && induk != null
    val kunci = LangkahBaru.entries.firstOrNull { it > kini && !beres(it) }
    JudulBagian("Langkah SKP $nama", w, 0.dp)
    KartuSkp(w, dalam = PaddingValues(5.dp)) { LangkahBaru.entries.forEach { l ->
        val jadi = beres(l); val aktif = l == kini; val terkunci = !jadi && !aktif
        // Yang mengisi sendiri boleh langsung mengajukan di halaman yang sama
        val bebas = sendiri && kini == LangkahBaru.ISIKAN && l == LangkahBaru.AJUKAN
        val ket = when {
            l == LangkahBaru.SUSUN && (sendiri || diajukan && !siap) -> "Dilewati"
            l == LangkahBaru.ISIKAN && (sendiri || jadi && !siap) -> "Anda isi sendiri"
            l == LangkahBaru.SUSUN && (jadi || susun.isNotEmpty()) -> if (siap) "${susun.size} RHK dan Lampiran lengkap" else SkpSusun.kurangApa(susun, lampiran).replaceFirstChar(Char::uppercase)
            l == LangkahBaru.BUAT && induk != null -> listOf(induk.pendekatan, if (induk.awal.dayOfYear == 1 && induk.akhir == LocalDate.of(induk.akhir.year, 12, 31)) "setahun penuh" else "").filter { it.isNotBlank() }.joinToString(", ").replaceFirstChar(Char::uppercase).ifBlank { "Sudah dibuat" }
            l == LangkahBaru.ISIKAN && jadi -> "Semuanya sudah diisikan"
            l == LangkahBaru.ISIKAN && aktif -> k.sisaSusun(tahun)?.let { "${it.jumlah - it.tersimpan.size} isian belum tersimpan" } ?: l.ket
            l == LangkahBaru.AJUKAN && diajukan -> "Sudah diajukan, sedang ditunggu"
            l == kunci && !bebas -> if (l == LangkahBaru.NILAI) "Terbuka sesudah disetujui atasan" else "Terbuka sesudah langkah ${kini.ordinal + 1} selesai"
            else -> l.ket
        }
        // Susunannya masih bisa diperbaiki sampai semuanya diisikan
        val lagi = l == LangkahBaru.SUSUN && jadi && !sendiri && !diajukan && kini <= LangkahBaru.ISIKAN
        val gembok = terkunci && !bebas
        val ketuk: (() -> Unit)? = if (aktif) onKini else if (lagi) ({ k.susunTahun = tahun }) else if (gembok) ({ PortalSnack.show(k.kurangLangkah(tahun, kini)) }) else null
        if (l.ordinal > 0 && !aktif && LangkahBaru.entries[l.ordinal - 1] != kini) Box(Modifier.padding(horizontal = 9.dp)) { GarisTipis(w) }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (aktif) (if (isDark) Color(0xFF203A50) else Color(0xFFEDF6FA)) else Color.Transparent, RoundedCornerShape(15.dp))
                .then(if (ketuk != null) Modifier.clickable(role = Role.Button, onClick = ketuk) else Modifier).semantics { stateDescription = if (jadi) "Selesai" else if (aktif) "Sedang dikerjakan" else if (gembok) "Terkunci" else "" }
                .heightIn(min = 60.dp).padding(horizontal = 9.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(30.dp).background(if (jadi) w.baikBg else if (aktif) (if (isDark) Color(0xFF2F6E91) else Color(0xFF1F5C78)) else w.netralBg, CircleShape), contentAlignment = Alignment.Center) {
                if (jadi) Icon(Icons.Outlined.Check, null, tint = w.baik, modifier = Modifier.size(18.dp))
                else { val f = 14f / LocalDensity.current.fontScale.coerceAtLeast(1f); Text("${l.ordinal + 1}", color = if (aktif) Color.White else w.redup, fontSize = f.sp, lineHeight = (f * 1.3f).sp, fontWeight = FontWeight.Medium) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(l.judul, color = if (terkunci) w.redup else w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                Text(ket, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
            if (lagi) PanahKanan(w) else if (gembok) Icon(Icons.Outlined.Lock, null, tint = w.redup.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
        }
    } }
}

/** Isi RHK sendiri di e-Kinerja, tanpa menyusunnya di Penagaya. Dipilih dari menu supaya pengguna baru tetap melihat satu jalan saja. */
@Composable
internal fun LembarSendiri(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna, onTutup: () -> Unit) =
    Lembar("Isi RHK Sendiri?", isDark, w, onTutup, tutup = "Batal", utama = "Isi Sendiri", utamaHapus = false, onUtama = { onTutup(); k.aturSendiri(tahun, true) }) {
        Kecil("Langkah Susun RHK dilewati. RHK, indikator, dan Lampiran Anda isi sendiri di e-Kinerja.", w, Modifier.padding(top = 10.dp))
        Kecil("Bisa dikembalikan lewat Susun di Penagaya di menu ini." + if (k.susun(tahun).isNotEmpty()) " RHK yang sudah Anda susun tidak hilang." else "", w, Modifier.padding(top = 10.dp))
    }

/** Isian yang belum ada di e-Kinerja, per RHK. */
@Composable
internal fun DaftarSisa(k: SkpKendali, l: SkpLaporan, isDark: Boolean, w: SkpWarna) = l.belum.forEach { b ->
    Spacer(Modifier.height(8.dp))
    KotakRhk(w, PaddingValues(horizontal = 12.dp)) { BarisSusunBelum(if (b.rhk.isBlank()) "Lampiran" else k.namaSusun(k.rhkLangkah(b.no, b.rhk, b.ulang)), b.no, b.keterangan, isDark, w) }
}

/** Sisanya tidak diisikan Penagaya lagi, supaya pengguna tidak tertahan di langkah ini. */
@Composable
internal fun LembarTandai(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna) {
    val l = k.sisaSusun(tahun) ?: run { k.tandai = null; return }
    Lembar("Tandai Selesai?", isDark, w, { k.tandai = null }, tutup = "Batal", utama = "Tandai Selesai", utamaHapus = false, onUtama = { k.tandai = null; k.siapIsi = null; k.laporan = null; k.catatDiisikan(tahun, true) }) {
        Kecil("${l.jumlah - l.tersimpan.size} isian ini belum terisi dan tidak akan diisikan Penagaya lagi. Isi sendiri di e-Kinerja bila masih diperlukan.", w, Modifier.padding(top = 10.dp, bottom = 4.dp))
        DaftarSisa(k, l, isDark, w)
    }
}

// ---------- Kebiasaan folder ----------

internal const val FOLDER_SETAHUN = "Satu Folder untuk Setahun"
internal const val FOLDER_TRIWULAN = "Folder Berbeda Tiap Triwulan"

/** Gambaran folder satu RHK selama setahun: satu folder untuk keempat triwulan, atau empat folder. */
@Composable
internal fun GambarFolder(setahun: Boolean, w: SkpWarna, isDark: Boolean, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth().clearAndSetSemantics {}) {
    val s = RoundedCornerShape(9.dp); val f = 12f / (LocalDensity.current.fontScale / 1.25f).coerceAtLeast(1f)
    @Composable fun folder(m: Modifier, i: Int) { val (latar, warna) = warnaPastel(i, isDark); Box(m.height(32.dp).background(latar, s), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.FolderOpen, null, tint = warna, modifier = Modifier.size(18.dp)) } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { if (setahun) folder(Modifier.weight(1f), 0) else repeat(4) { folder(Modifier.weight(1f), it) } }
    Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(4) { Text("TW ${it + 1}", color = w.redup, fontSize = f.sp, lineHeight = (f * 1.35f).sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f)) } }
}

/** Dua kebiasaan folder, dijelaskan dengan contoh dan gambarannya. */
@Composable
internal fun PilihanKebiasaan(setahun: Boolean, isDark: Boolean, w: SkpWarna, onPilih: (Boolean) -> Unit) {
    PilihanFolder(FOLDER_SETAHUN, "Tiap RHK punya satu folder. Berkas Triwulan 1 sampai 4 dimasukkan ke folder yang sama.", setahun, isDark, w, { GambarFolder(true, w, isDark, it) }) { onPilih(true) }
    Spacer(Modifier.height(10.dp))
    PilihanFolder(FOLDER_TRIWULAN, "Tiap RHK berganti folder di triwulan baru, dan foldernya Anda pilih lagi.", !setahun, isDark, w, { GambarFolder(false, w, isDark, it) }) { onPilih(false) }
}
