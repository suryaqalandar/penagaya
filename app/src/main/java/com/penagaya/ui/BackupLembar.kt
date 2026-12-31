package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.KeadaanBackup
import com.penagaya.util.StatusBackup

/** Berkas lama yang isinya lebih banyak daripada data di HP ini, jadi tidak boleh langsung ditimpa. */
class BerkasLebihLengkap(val aktivitas: Int, val catatan: Int, val aktivitasHp: Int, val catatanHp: Int)

private fun ikonBackup(k: KeadaanBackup) = when (k) { KeadaanBackup.NYALA -> Icons.Outlined.CloudDone; KeadaanBackup.TERHENTI -> Icons.Outlined.CloudOff; KeadaanBackup.BELUM -> Icons.Outlined.CloudQueue }

@Composable
private fun KartuStatus(s: StatusBackup, w: SkpWarna, modifier: Modifier = Modifier, kini: Long, onClick: (() -> Unit)? = null) {
    val k = s.keadaan; val (latar, garis, warna) = when (k) {
        KeadaanBackup.NYALA -> Triple(w.baikBg, w.baik.copy(alpha = 0.28f), w.baik); KeadaanBackup.TERHENTI -> Triple(w.sorotBg, w.sorotGaris, w.kurang); KeadaanBackup.BELUM -> Triple(w.kartu, w.garis, w.redup)
    }
    val bentuk = RoundedCornerShape(16.dp)
    Row(modifier.fillMaxWidth().clip(bentuk).background(latar).border(1.dp, garis, bentuk).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = "Buka Backup", onClick = onClick) else Modifier)
        .heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ikonBackup(k), null, tint = warna, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(s.judul, color = w.teks, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
            Text(s.keterangan(kini), color = if (k == KeadaanBackup.TERHENTI) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
        if (onClick != null) Icon(Icons.Outlined.ChevronRight, null, tint = w.redup, modifier = Modifier.size(20.dp))
    }
}

/** Peringatan di Menu lainnya; hanya tampil selama backup otomatis terhenti. */
@Composable
fun BarisBackupTerhenti(s: StatusBackup, isDark: Boolean, onClick: () -> Unit) {
    if (s.keadaan != KeadaanBackup.TERHENTI) return
    KartuStatus(s, remember(isDark) { SkpWarna(isDark) }, Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp), remember(s) { System.currentTimeMillis() }, onClick)
}

/** Lencana kecil di sudut ikon Backup, supaya keadaannya selalu terlihat. */
@Composable
fun LencanaBackup(k: KeadaanBackup, isDark: Boolean, modifier: Modifier = Modifier) {
    val w = remember(isDark) { SkpWarna(isDark) }
    val warna = when (k) { KeadaanBackup.NYALA -> Color(0xFF0B7A5B); KeadaanBackup.TERHENTI -> Color(0xFFC2620F); KeadaanBackup.BELUM -> Color(0xFF6B8291) }
    Box(modifier.size(20.dp).clip(CircleShape).background(w.latar).padding(2.dp).clip(CircleShape).background(warna), contentAlignment = Alignment.Center) {
        Icon(if (k == KeadaanBackup.NYALA) Icons.Default.Check else Icons.Default.PriorityHigh, when (k) { KeadaanBackup.NYALA -> "Backup otomatis nyala"; KeadaanBackup.TERHENTI -> "Backup terhenti"; KeadaanBackup.BELUM -> "Backup otomatis belum nyala" },
            tint = Color.White, modifier = Modifier.size(11.dp))
    }
}

/**
 * Lembar Backup: keadaannya, isinya, dan tempatnya. [lama]: berkas pilihan pengguna yang isinya lebih banyak daripada data di HP;
 * harus dipulihkan dulu, karena langsung memakainya akan menghapus data itu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LembarBackup(s: StatusBackup, berjalan: Boolean, lama: BerkasLebihLengkap?, isDark: Boolean, onSekarang: () -> Unit, onBuat: () -> Unit, onPakaiLama: () -> Unit, onPulihkan: () -> Unit, onBatalLama: () -> Unit, onTutup: () -> Unit) {
    val w = remember(isDark) { SkpWarna(isDark) }
    ModalBottomSheet(onDismissRequest = onTutup, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), sheetMaxWidth = 560.dp, containerColor = w.latar, contentColor = w.teks, tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), dragHandle = null) { IsiBackupLembar(s, berjalan, lama, isDark, onSekarang, onBuat, onPakaiLama, onPulihkan, onBatalLama) }
}

@Composable
internal fun IsiBackupLembar(s: StatusBackup, berjalan: Boolean, lama: BerkasLebihLengkap?, isDark: Boolean, onSekarang: () -> Unit, onBuat: () -> Unit, onPakaiLama: () -> Unit, onPulihkan: () -> Unit, onBatalLama: () -> Unit) {
    val w = remember(isDark) { SkpWarna(isDark) }; var ganti by remember(s.uri) { mutableStateOf(false) }
    val memilih = s.keadaan == KeadaanBackup.BELUM || ganti
    @Composable fun utama(t: String, aktif: Boolean = true, aksi: () -> Unit) = TombolTimbul(aksi, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = aktif, isi = ISI_TOMBOL) { TeksTombol(t, timbul = aktif) }
    @Composable fun putih(t: String, aksi: () -> Unit) = TombolDatar(aksi, isDark, Modifier.fillMaxWidth().setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol(t) }
    @Composable fun baris(l: String, n: String) = Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(l, color = w.teks, fontSize = 14.sp, lineHeight = 19.sp); Text(n, color = w.redup, fontSize = 13.5.sp, lineHeight = 18.sp, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(start = 12.dp))
    }
    Column(Modifier.fillMaxWidth().background(w.latar).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp)) {
        if (lama != null) {
            Text("Berkas Ini Lebih Lengkap", color = w.teks, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            KartuSkp(w, Modifier.padding(top = 16.dp), PaddingValues(horizontal = 14.dp)) {
                baris("Di berkas", "${lama.aktivitas} aktivitas, ${lama.catatan} catatan"); GarisTipis(w); baris("Di HP ini", "${lama.aktivitasHp} aktivitas, ${lama.catatanHp} catatan")
            }
            Kecil((if (lama.aktivitasHp + lama.catatanHp > 0) "Memulihkan akan mengganti data di HP ini dengan isi berkas." else "Pulihkan dulu supaya isinya tidak tertimpa.") + " Sesudah itu berkas ini dipakai untuk backup otomatis.", w, Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(20.dp)); utama("Pulihkan Dulu", aksi = onPulihkan); Spacer(Modifier.height(10.dp)); putih("Batal", onBatalLama)
            return@Column
        }
        Text("Backup", color = w.teks, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        KartuStatus(s, w, Modifier.padding(top = 16.dp), remember(s) { System.currentTimeMillis() })
        if (s.uri != null) KartuSkp(w, Modifier.padding(top = 12.dp), PaddingValues(horizontal = 14.dp)) {
            if (s.terakhir > 0) { baris("Isi", "${s.aktivitas} aktivitas, ${s.catatan} catatan"); GarisTipis(w) }
            baris("Lokasi", StatusBackup.namaLokasi(s.uri))
        }
        if (memilih) {
            Kecil("Simpan di Google Drive supaya tetap ada bila HP hilang atau berganti.", w, Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(20.dp)); utama("Buat Berkas Backup", aksi = onBuat); Spacer(Modifier.height(10.dp)); putih("Pakai Berkas Lama", onPakaiLama)
        } else {
            Spacer(Modifier.height(20.dp))
            if (s.lokasiHilang) { utama("Pilih Lokasi Lagi") { ganti = true }; Spacer(Modifier.height(10.dp)); putih(if (berjalan) "Mencadangkan…" else "Coba Lagi") { if (!berjalan) onSekarang() } }
            else { utama(if (berjalan) "Mencadangkan…" else "Backup Sekarang", aktif = !berjalan, aksi = onSekarang); Spacer(Modifier.height(10.dp)); putih("Ganti Lokasi") { ganti = true } }
        }
    }
}
