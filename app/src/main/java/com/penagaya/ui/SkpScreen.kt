package com.penagaya.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.penagaya.util.Skp
import com.penagaya.util.SkpIsian
import com.penagaya.util.SkpKotak
import com.penagaya.util.SkpLangkah
import com.penagaya.util.SkpPengingat
import com.penagaya.util.SkpPeriode
import com.penagaya.util.SkpRhk
import com.penagaya.util.SkpSimpanan
import com.penagaya.util.SkpStatus
import com.penagaya.util.SkpTahun
import com.penagaya.util.SkpUsulAksi
import com.penagaya.util.tahunan
import com.penagaya.util.SkpTugas
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Warna halaman SKP; tombolnya memakai TombolKaca. */
private class SkpWarna(val gelap: Boolean) {
    val latar = if (gelap) Color(0xFF0F172A) else Color(0xFFFBFBFD)
    val kartu = if (gelap) Color(0xFF1B2636) else Color.White
    val garis = if (gelap) Color(0xFF2E3D50) else Color(0xFFDCE5EB)
    val teks = if (gelap) Color(0xFFEAF1F6) else Color(0xFF0F2B3A)
    val redup = if (gelap) Color(0xFF9DB0BF) else Color(0xFF5A7382)
    val baik = if (gelap) Color(0xFF6BD6AE) else Color(0xFF0B7A5B)
    val baikBg = if (gelap) Color(0xFF14382F) else Color(0xFFE3F4EC)
    val kurang = if (gelap) Color(0xFFF2B27C) else Color(0xFF9A4F0E)
    val kurangBg = if (gelap) Color(0xFF3D2A1B) else Color(0xFFFCEBDD)
    val netralBg = if (gelap) Color(0xFF26364A) else Color(0xFFE9EFF4)
    val titik = if (gelap) Color(0xFFE0914B) else Color(0xFFD07A2C)
    val sorotBg = if (gelap) Color(0xFF2C2419) else Color(0xFFFFF7EE)
    val sorotGaris = if (gelap) Color(0xFF5E4526) else Color(0xFFF0D3B4)
    val aksen get() = WarnaTombol.teks(gelap)
}

/**
 * Fitur SKP dan portal ASN Digital dalam satu wadah. Portalnya tetap hidup di balik halaman SKP, supaya sesi masuk
 * tidak hilang saat berpindah. [dariPortal]: dibuka dari kotak ASN Digital, jadi yang tampil lebih dulu adalah portalnya.
 */
@Composable
internal fun SkpDanPortal(isDarkTheme: Boolean, dariPortal: Boolean, onKeluar: () -> Unit) {
    val context = LocalContext.current
    val k = remember { SkpKendali(context.applicationContext, SkpSimpanan.baca(context), dariPortal) }
    Box(Modifier.fillMaxSize()) {
        if (k.portal) AsnDigitalWebScreen(isDarkTheme, onNavigateBack = { k.berhenti(); if (dariPortal) onKeluar() else { k.portal = false; k.lembar = true } }, skp = k)
        if (k.lembar) SkpScreen(k, isDarkTheme, onKembali = { if (dariPortal) k.lembar = false else onKeluar() })
    }
}

/** Lembar kecil di atas halaman SKP. */
private enum class SkpDialog { FOLDER, PENGUMUMAN, ISTILAH, CATATAN, PENGINGAT, HAPUS }

@Composable
internal fun SkpScreen(k: SkpKendali, isDark: Boolean, hariIni: LocalDate = remember { LocalDate.now() }, onKembali: () -> Unit) {
    val w = remember(isDark) { SkpWarna(isDark) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("skp", Context.MODE_PRIVATE) }
    val d = k.tampil
    val tahun = d.tahun.firstOrNull { it.awal == k.tahunPilih } ?: d.tahun.firstOrNull { hariIni in it.awal..it.akhir } ?: d.tahun.firstOrNull()
    // Kebiasaan folder Drive: pilihan pengguna, atau tebakan dari periode yang sudah ada
    var pilihan by remember { mutableStateOf(if (prefs.contains("folder_tetap")) prefs.getBoolean("folder_tetap", true) else null) }
    val tetap = pilihan ?: tahun?.let(Skp::tebakFolderTetap) ?: true
    // Catatan atasan yang sudah pernah dibuka tidak ditagih lagi di halaman utama
    var terlihat by remember { mutableStateOf(prefs.getStringSet("catatan_terlihat", emptySet()).orEmpty().toSet()) }
    var dialog by remember { mutableStateOf<SkpDialog?>(null) }
    val periode = tahun?.periode?.firstOrNull { it.awal to it.akhir == k.periodePilih }
    val rhk = periode?.rhk?.firstOrNull { it.no to it.rhk == k.rhkPilih }
    val buat = k.buatPilih
    val mundur = {
        if (k.buatPilih != null) k.buatPilih = null else if (rhk != null) k.rhkPilih = null else if (periode != null) k.periodePilih = null
        else if (k.contoh != null) { k.contoh = null; k.draf.clear() } else onKembali()
    }
    BackHandler(onBack = mundur)

    Surface(Modifier.fillMaxSize(), color = w.latar, contentColor = w.teks) {
        Box { Column(Modifier.fillMaxSize().statusBarsPadding().amanSamping(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = mundur, modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = w.teks, modifier = Modifier.size(24.dp)) }
                Text(
                    if (buat != null) (if (tahun?.periode.orEmpty().any { it.sama(buat.first, buat.second) }) "Rencana Aksi ${Skp.namaPeriode(buat.first, buat.second)}" else "Buat ${Skp.namaPeriode(buat.first, buat.second)}") else if (rhk != null) k.sebut(rhk) else periode?.nama ?: tahun?.let { "SKP ${it.nama}" } ?: "SKP",
                    fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 6.dp)
                )
                if (periode == null && tahun != null && k.contoh == null && buat == null) SkpMenu(k, tahun, isDark, w) { dialog = it }
            }
            if (k.contoh != null) Row(Modifier.fillMaxWidth().background(w.sorotBg).padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Kecil("Ini contoh, bukan SKP Anda", w, Modifier.weight(1f), warna = w.kurang)
                TeksKetuk("Tutup Contoh", w) { k.contoh = null; k.periodePilih = null; k.rhkPilih = null; k.draf.clear() }
            }
            // Tiap halaman punya posisi gulir sendiri
            androidx.compose.runtime.key(k.periodePilih, k.rhkPilih, k.contoh != null, buat) {
                Column(
                    Modifier.weight(1f).widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp).then(if (periode == null && buat == null) Modifier.navigationBarsPadding() else Modifier)
                ) {
                    when {
                        tahun == null -> SkpPembuka(k, isDark, w, hariIni) { dialog = SkpDialog.ISTILAH }
                        buat != null -> SkpBuat(k, tahun, buat, isDark, w, hariIni)
                        rhk != null && periode != null -> SkpUbah(k, tahun, periode, rhk, tetap, isDark, w)
                        periode != null -> SkpPeriksa(k, tahun, periode, tetap, isDark, w, hariIni)
                        else -> SkpUtama(k, tahun, terlihat, isDark, w, hariIni) { dialog = it }
                    }
                }
                if (buat != null && tahun != null) BilahBuat(k, tahun, buat, isDark, w, hariIni) else if (periode != null && tahun != null && rhk == null) BilahIsi(k, tahun, periode, tetap, isDark, w, hariIni)
                else if (rhk != null) BilahBawah(w) { TombolTimbul({ k.rhkPilih = null }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) } }
            }
        }
        PortalSnackHost(isDark, Modifier.align(Alignment.BottomCenter)) }
    }

    if (dialog != null && tahun == null && dialog != SkpDialog.ISTILAH) dialog = null
    when (dialog) {
        SkpDialog.ISTILAH -> Lembar("Arti Istilah", isDark, w, { dialog = null }) { ISTILAH.forEach { (a, b) -> Text(a, color = w.teks, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp)); Kecil(b, w, Modifier.padding(top = 2.dp)) } }
        SkpDialog.PENGUMUMAN -> Lembar("Pengumuman e-Kinerja", isDark, w, { dialog = null }) {
            Kecil(d.pengumuman.ifBlank { "Tidak ada pengumuman saat terakhir dibaca." }, w, Modifier.padding(top = 10.dp))
            if (d.pengumuman.isNotBlank()) Kecil("Bisa sudah berubah. Ketuk Perbarui untuk membaca yang terbaru.", w, Modifier.padding(top = 12.dp))
        }
        SkpDialog.FOLDER -> Lembar("Folder Google Drive Anda", isDark, w, { dialog = null }) {
            Spacer(Modifier.height(8.dp))
            fun atur(v: Boolean) { pilihan = v; prefs.edit().putBoolean("folder_tetap", v).apply(); k.draf.clear() }
            PilihanFolder("Sama Sepanjang Tahun", "Tautan lama langsung diusulkan untuk periode baru", tetap, isDark, w) { atur(true) }
            PilihanFolder("Baru Tiap Periode", "Diingatkan bila masih memakai tautan periode lama", !tetap, isDark, w) { atur(false) }
        }
        SkpDialog.CATATAN -> {
            val semua = tahun?.periode.orEmpty().sortedByDescending { it.awal }.flatMap { p -> Skp.catatanAtasan(p).map { p to it } }
            Lembar("Catatan Atasan", isDark, w, {
                dialog = null; val baru = terlihat + semua.map { (p, c) -> kunciCatatan(p, c) }
                if (k.contoh == null && baru != terlihat) prefs.edit().putStringSet("catatan_terlihat", baru).apply()
                terlihat = baru
            }) {
                if (semua.isEmpty()) Kecil("Belum ada catatan dari atasan.", w, Modifier.padding(top = 10.dp))
                semua.forEach { (p, c) ->
                    Kecil("${p.nama}, ${k.sebut(c.first)}", w, Modifier.padding(top = 14.dp))
                    Text(c.second, color = w.teks, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        SkpDialog.PENGINGAT -> {
            var nyala by remember { mutableStateOf(SkpPengingat.aktif(context)) }
            Lembar("Pengingat SKP", isDark, w, { dialog = null }) {
                Kecil("Muncul 14, 7, 3, dan 1 hari sebelum batas, dan pada harinya. Dihitung dari pembacaan terakhir.", w, Modifier.padding(top = 10.dp, bottom = 8.dp))
                PilihanFolder("Nyala", "Diingatkan pagi hari sekitar pukul 08.10", nyala, isDark, w) { nyala = true; SkpPengingat.atur(context, true) }
                PilihanFolder("Mati", "Tidak ada pengingat SKP", !nyala, isDark, w) { nyala = false; SkpPengingat.atur(context, false) }
            }
        }
        SkpDialog.HAPUS -> Lembar("Hapus Ringkasan SKP?", isDark, w, { dialog = null }, tutup = "Batal", utama = "Hapus", onUtama = { dialog = null; k.hapusData() }) {
            Kecil("Hanya ringkasan di perangkat ini yang dihapus. SKP Anda di e-Kinerja tidak berubah.", w, Modifier.padding(top = 10.dp))
        }
        null -> {}
    }
}

private fun kunciCatatan(p: SkpPeriode, c: Pair<SkpRhk, String>) = "${p.awal}|${c.first.kunci.hashCode()}|${c.second.hashCode()}"

private val ISTILAH = listOf(
    "SKP (Sasaran Kinerja Pegawai)" to "Rencana kerja Anda selama setahun.",
    "RHK (Rencana Hasil Kerja)" to "Hasil yang harus dicapai. Satu SKP berisi beberapa RHK. Di Penagaya tiap RHK disebut dengan kata kuncinya, misalnya RHK RKT/RKO.",
    "Rencana Aksi" to "Kegiatan untuk mencapai satu RHK pada satu periode, beserta targetnya.",
    "Periode Penilaian" to "Masa yang dinilai atasan, biasanya tiga bulan sekali. TW 1 berarti Triwulan 1.",
    "Periode Tahunan (Final)" to "Penutup yang merangkum setahun, dibuat sesudah triwulan terakhir.",
    "Kuantitas, Kualitas, Waktu" to "Tiga ukuran untuk tiap RHK: jumlahnya, mutunya, dan ketepatan waktunya.",
    "Bukti Dukung" to "Berkas yang membuktikan kegiatan, disimpan di Google Drive lalu tautannya ditempel.",
    "Realisasi" to "Hasil yang benar-benar dicapai, misalnya 12 berkas.",
    "Sumber Data" to "Asal angka Realisasi, biasanya bukti dukung yang diunggah."
)

/** Baris SKP di menu, dengan keadaan dari pembacaan terakhir. */
@Composable
internal fun SkpBaris(isDark: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val ket = remember {
        val hariIni = LocalDate.now(); val d = SkpSimpanan.baca(context)
        val t = d.tahun.firstOrNull { hariIni in it.awal..it.akhir }
        if (t == null) "Periksa dan Lengkapi SKP" else Skp.pekerjaan(t, hariIni).firstOrNull()?.let { when (it.status) { SkpStatus.BELUM_ADA -> "${it.nama} belum dibuat"; SkpStatus.BELUM_TERBACA -> "${it.nama} perlu dibaca"; else -> "${it.nama} perlu dilengkapi" } } ?: "Semua periode lengkap"
    }
    val s = RoundedCornerShape(20.dp); val aksen = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    Row(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(s).background(if (isDark) Color(0xFF1E293B) else Color.White)
            .border(1.dp, if (isDark) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFE2E8F0), s).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(26.dp).background(aksen.copy(alpha = 0.12f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.TaskAlt, null, tint = aksen, modifier = Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text("SKP e-Kinerja", color = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(ket, color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B), fontSize = 12.sp, lineHeight = 16.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = aksen, modifier = Modifier.size(20.dp))
    }
}

// ---------- Bagian kecil ----------

@Composable
private fun Kartu(w: SkpWarna, modifier: Modifier = Modifier, warna: Color = w.kartu, garis: Color = w.garis, onClick: (() -> Unit)? = null, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val s = RoundedCornerShape(20.dp)
    Column(modifier.fillMaxWidth().clip(s).background(warna).border(1.dp, garis, s).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(16.dp), content = isi)
}

@Composable
private fun Kecil(s: String, w: SkpWarna, modifier: Modifier = Modifier, warna: Color = w.redup, rata: TextAlign = TextAlign.Start) =
    Text(s, color = warna, fontSize = 13.5.sp, lineHeight = 19.5.sp, textAlign = rata, modifier = modifier)

@Composable
private fun Judul(s: String, w: SkpWarna, modifier: Modifier = Modifier, ukuran: Float = 15.5f) =
    Text(s, color = w.teks, fontSize = ukuran.sp, lineHeight = (ukuran * 1.42f).sp, fontWeight = FontWeight.Medium, modifier = modifier)

@Composable
private fun Butir(s: String, w: SkpWarna, titik: Color) {
    Row(Modifier.padding(top = 6.dp)) {
        Box(Modifier.padding(top = 7.dp, end = 10.dp).size(7.dp).background(titik, CircleShape))
        Kecil(s, w)
    }
}

@Composable
private fun TeksTombol(s: String, timbul: Boolean = false) =
    Text(s, fontSize = if (timbul) 15.5.sp else 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = teksTimbul(timbul))

private val ISI_TOMBOL = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
private fun Modifier.setinggi(t: Dp) = heightIn(min = t)

private fun jarak(z: LocalDate, hariIni: LocalDate): String = Skp.sisaHari(z, hariIni).let { if (it < 0) "sudah lewat" else if (it == 0L) "hari ini" else if (it == 1L) "besok" else "$it hari lagi" }

@Composable
private fun TeksKetuk(s: String, w: SkpWarna, warna: Color = w.aksen, onClick: () -> Unit) {
    Box(Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
        Text(s, color = warna, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Batang tombol yang tetap terlihat di bawah layar. */
@Composable
private fun BilahBawah(w: SkpWarna, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(w.latar), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
        Column(Modifier.widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp), content = isi)
    }
}

/** Pilihan siapa yang menekan OK, di atas tombol mulai supaya terlihat sebelum pengisian berjalan. */
@Composable
private fun PilihanOk(k: SkpKendali, isDark: Boolean, w: SkpWarna) {
    var tanya by remember { mutableStateOf(false) }
    fun ganti(n: Boolean) { if (n) tanya = true else k.aturOk(false) }
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).toggleable(k.okOtomatis, role = Role.Switch, onValueChange = ::ganti).heightIn(min = 44.dp).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("OK Otomatis", color = w.teks, fontSize = 14.5.sp, modifier = Modifier.weight(1f).padding(end = 10.dp))
        androidx.compose.material3.Switch(k.okOtomatis, null, modifier = Modifier.scale(0.82f), colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF2B6A8A), checkedBorderColor = Color.Transparent, uncheckedThumbColor = w.redup, uncheckedTrackColor = w.netralBg, uncheckedBorderColor = w.garis))
    }
    if (tanya) Lembar("Nyalakan OK Otomatis?", isDark, w, { tanya = false }, tutup = "Batal", utama = "Nyalakan", utamaHapus = false, onUtama = { tanya = false; k.aturOk(true) }) {
        Kecil("Isian langsung tersimpan di e-Kinerja tanpa Anda periksa satu per satu. Pastikan jumlah dan tautannya sudah benar sebelum mulai.", w, Modifier.padding(top = 10.dp, bottom = 8.dp))
        Butir("Penagaya menekan OK hanya bila isi formulirnya sama dengan yang Anda siapkan", w, w.aksen)
        Butir("Bila ada yang meragukan atau belum tersimpan, pengisian berhenti dan Anda yang menekan OK", w, w.aksen)
        Butir("Membuat periode tetap Anda tekan sendiri", w, w.aksen)
        Butir("Ketuk penanda SKP di atas, lalu Jeda, untuk mengambil alih", w, w.aksen)
    }
}

@Composable
private fun Lembar(judul: String, isDark: Boolean, w: SkpWarna, onTutup: () -> Unit, tutup: String = "Tutup", utama: String? = null, onUtama: () -> Unit = {}, utamaHapus: Boolean = true, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onTutup) {
        Surface(Modifier.widthIn(max = 460.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = w.kartu, contentColor = w.teks) {
            Column(Modifier.padding(20.dp)) {
                Judul(judul, w, ukuran = 18f)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = isi)
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TombolDatar(onTutup, isDark, Modifier.setinggi(44.dp), isi = PaddingValues(horizontal = 22.dp, vertical = 10.dp)) { TeksTombol(tutup) }
                    if (utama != null) TombolTimbul(onUtama, isDark, Modifier.setinggi(44.dp), hapus = utamaHapus, isi = PaddingValues(horizontal = 22.dp, vertical = 10.dp)) { TeksTombol(utama) }
                }
            }
        }
    }
}

/** Yang jarang dipakai dikumpulkan di menu kotak empat, sama seperti di portal, supaya halaman utama hanya berisi pekerjaan. */
@Composable
private fun SkpMenu(k: SkpKendali, kini: SkpTahun, isDark: Boolean, w: SkpWarna, onPilih: (SkpDialog) -> Unit) {
    var buka by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { buka = true }, modifier = Modifier.size(48.dp).clip(CircleShape).background(if (buka) Pc.pressed(isDark) else Color.Transparent)) { Icon(Icons.Outlined.GridView, "Menu SKP", tint = if (buka) w.aksen else w.teks, modifier = Modifier.size(24.dp)) }
        AnchoredDropdownMenu(buka, { buka = false }, Modifier.width(276.dp), shape = RoundedCornerShape(16.dp), containerColor = Pc.bg(isDark), shadowElevation = 12.dp, border = androidx.compose.foundation.BorderStroke(0.5.dp, Pc.line(isDark))) {
            @Composable fun baris(ikon: androidx.compose.ui.graphics.vector.ImageVector, s: String, hapus: Boolean = false, aksi: () -> Unit) = PortalMenuRow(ikon, s, isDark, destructive = hapus) { buka = false; aksi() }
            val lain = (k.data.ada + k.data.tahun.map { it.awal to it.akhir }).distinct().filter { it.first != kini.awal || it.second != kini.akhir }.sortedByDescending { it.second }
            Spacer(Modifier.height(6.dp))
            baris(Icons.Outlined.Refresh, "Perbarui") { k.mulai(SkpTugas.Baca(kini.awal)) }
            PortalMenuDivider(isDark)
            lain.forEach { t ->
                val ada = k.data.tahun.any { it.awal == t.first && it.akhir == t.second }
                baris(Icons.Outlined.CalendarMonth, "SKP " + SkpTahun(t.first, t.second, emptyList(), 0).nama + if (ada) "" else " (Belum Dibaca)") { if (ada) k.tahunPilih = t.first else k.mulai(SkpTugas.Baca(t.first)) }
            }
            if (lain.isNotEmpty()) PortalMenuDivider(isDark)
            baris(Icons.Outlined.NotificationsNone, "Pengingat SKP") { onPilih(SkpDialog.PENGINGAT) }
            baris(Icons.Outlined.ChatBubbleOutline, "Catatan Atasan") { onPilih(SkpDialog.CATATAN) }
            baris(Icons.Outlined.FolderOpen, "Folder Google Drive") { onPilih(SkpDialog.FOLDER) }
            baris(Icons.Outlined.Campaign, "Pengumuman e-Kinerja") { onPilih(SkpDialog.PENGUMUMAN) }
            baris(Icons.AutoMirrored.Outlined.HelpOutline, "Arti Istilah") { onPilih(SkpDialog.ISTILAH) }
            PortalMenuDivider(isDark)
            baris(Icons.Outlined.DeleteOutline, "Hapus Ringkasan", hapus = true) { onPilih(SkpDialog.HAPUS) }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** Daftar dengan judul kolom sekali saja di atas, supaya barisnya cukup berisi nama dan angkanya. */
@Composable
private fun KartuDaftar(kiri: String, kanan: String, w: SkpWarna, modifier: Modifier = Modifier, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val s = RoundedCornerShape(20.dp)
    Column(modifier.padding(bottom = 10.dp).fillMaxWidth().clip(s).background(w.kartu).border(1.dp, w.garis, s).padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 13.dp, bottom = 9.dp)) { Kecil(kiri, w, Modifier.weight(1f)); Kecil(kanan, w) }
        Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
        isi()
    }
}
@Composable
private fun GarisTipis(w: SkpWarna) = Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis.copy(alpha = 0.6f)))

@Composable
private fun hurufBesar() = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.35f

/** Nama RHK di kiri, angkanya di kanan. Pada huruf besar, angkanya turun ke bawah nama. */
@Composable
private fun BarisRhk(nama: String, w: SkpWarna, onNama: () -> Unit, label: String, ket: @Composable () -> Unit, kanan: @Composable () -> Unit) {
    @Composable fun kiri(m: Modifier) = Column(m.clickable(role = Role.Button, onClickLabel = label, onClick = onNama).heightIn(min = 48.dp).padding(vertical = 4.dp), verticalArrangement = Arrangement.Center) {
        Text(nama, color = w.teks, fontSize = 15.sp, lineHeight = 21.sp); ket()
    }
    if (hurufBesar()) Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); kanan() }
    else Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f).padding(end = 8.dp)); kanan() }
}

@Composable
private fun Penghitung(n: String, benda: String, isDark: Boolean, w: SkpWarna, geser: (Int) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    BulatIkon(Icons.Outlined.Remove, "Kurangi $benda", isDark) { geser(-1) }
    Text(n, color = w.teks, fontSize = 16.5.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 34.dp))
    BulatIkon(Icons.Outlined.Add, "Tambah $benda", isDark) { geser(1) }
}

// ---------- Pertama kali dibuka ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkpPembuka(k: SkpKendali, isDark: Boolean, w: SkpWarna, hariIni: LocalDate, onIstilah: () -> Unit) {
    Judul("Lihat yang Belum Lengkap, lalu Isi dengan Mudah", w, Modifier.padding(start = 2.dp, top = 6.dp), ukuran = 21f)
    Kecil("Penagaya membaca SKP Anda di e-Kinerja dan membantu mengisinya.", w, Modifier.padding(start = 2.dp, top = 6.dp, bottom = 18.dp))
    Kartu(w) {
        listOf("Masuk ke ASN Digital" to "Anda masuk sendiri, termasuk kode OTP, lalu buka e-Kinerja", "Penagaya Membaca" to "Semua triwulan diperiksa satu per satu", "Anda Tinggal Melengkapi" to "Penagaya mengisi formulir, Anda menekan OK").forEachIndexed { i, (a, b) ->
            Row(Modifier.padding(top = if (i == 0) 0.dp else 18.dp)) {
                Box(Modifier.size(34.dp).background(if (isDark) Color(0xFF24415A) else Color(0xFFE4F0F6), CircleShape), contentAlignment = Alignment.Center) { Text("${i + 1}", color = w.aksen, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
                Column(Modifier.padding(start = 14.dp, top = 4.dp)) { Judul(a, w); Kecil(b, w, Modifier.padding(top = 2.dp)) }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    TombolTimbul({ k.mulai(SkpTugas.Baca()) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Mulai", timbul = true) }
    FlowRow(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TombolDatar({ k.contoh = Skp.contoh(hariIni) }, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol("Lihat Contoh Hasilnya") }
        TombolDatar(onIstilah, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol("Arti Istilah") }
    }
    Kecil("Tahap membaca tidak mengubah SKP Anda. Ringkasannya disimpan di perangkat ini saja.", w, Modifier.fillMaxWidth().padding(top = 18.dp), rata = TextAlign.Center)
}

// ---------- Halaman utama ----------

private fun tenggat(q: SkpKotak, hariIni: LocalDate): String = if (q.batas == LocalDate.MAX) "" else jarak(q.batas, hariIni).let { j ->
    if (q.status == SkpStatus.BELUM_ADA) (if (j == "sudah lewat") "Periodenya sudah berakhir" else "Berakhir $j") else if (j == "sudah lewat") "Batasnya sudah lewat" else "Batas $j"
}

@Composable
private fun SkpUtama(k: SkpKendali, t: SkpTahun, terlihat: Set<String>, isDark: Boolean, w: SkpWarna, hariIni: LocalDate, onDialog: (SkpDialog) -> Unit) {
    val kerja = remember(t, hariIni) { Skp.pekerjaan(t, hariIni) }
    fun buka(q: SkpKotak) { when (q.status) {
        SkpStatus.BELUM_ADA -> k.buatPilih = q.awal to q.akhir
        SkpStatus.BELUM_TERBACA -> k.mulai(SkpTugas.Baca(t.awal), hariIni)
        SkpStatus.NANTI -> PortalSnack.show(if (q.tahunan) "Periode Tahunan (Final) dibuat sesudah triwulan terakhir" else "${q.nama} belum mulai")
        else -> k.periodePilih = q.awal to q.akhir
    } }

    val q = kerja.firstOrNull()
    if (q == null) Kartu(w, Modifier.padding(bottom = 18.dp), if (isDark) Color(0xFF14322B) else Color(0xFFEFF9F4), if (isDark) Color(0xFF24564A) else Color(0xFFC6E7D8)) {
        Judul("Semua Sudah Lengkap", w, ukuran = 18f); Kecil("Tidak ada yang perlu dikerjakan saat ini.", w, Modifier.padding(top = 4.dp))
    } else Kartu(w, Modifier.padding(bottom = 18.dp), w.sorotBg, w.sorotGaris) {
        Kecil("Kerjakan Dulu", w, warna = w.kurang)
        Judul(ajakan(q), w, Modifier.padding(top = 2.dp), ukuran = 18f)
        Kecil(listOf(when (q.status) { SkpStatus.BELUM_ADA -> "Periodenya belum ada di e-Kinerja"; SkpStatus.BELUM_TERBACA -> "Periodenya sudah ada, isinya perlu dibaca dulu"; else -> "" }, tenggat(q, hariIni)).filter { it.isNotBlank() }.joinToString(". "), w, Modifier.padding(top = 2.dp))
        // Langsung terlihat RHK mana yang harus dilengkapi
        val rhk = remember(t, q) { Skp.rhkKurang(t, q.periode) }.map { k.nama(it) }
        if (rhk.isNotEmpty()) Text(Skp.gabung(if (rhk.size > 3) rhk.take(2) + "${rhk.size - 2} lainnya" else rhk), color = w.teks, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(16.dp))
        TombolTimbul({ buka(q) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(when (q.status) { SkpStatus.BELUM_ADA -> "Buat Sekarang"; SkpStatus.BELUM_TERBACA -> "Baca Sekarang"; else -> "Lengkapi Sekarang" }, timbul = true) }
    }

    Kecil("Setahun Ini", w, Modifier.padding(start = 2.dp, bottom = 8.dp))
    val semuaKotak = remember(t, hariIni) { Skp.setahun(t, hariIni) }
    val kotak = semuaKotak.filter { !it.tahunan }
    // Huruf sangat besar: dua kotak per baris supaya tulisannya tidak terpotong
    val kolom = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.35f && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600) 2 else 4
    kotak.chunked(kolom).forEach { baris ->
        Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            baris.forEach { x -> KotakPeriode(x, isDark, w, Modifier.weight(1f)) { buka(x) } }
            repeat(kolom - baris.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    // Penutup setahun, dibuat dan diisi sesudah triwulan terakhir
    semuaKotak.filter { it.tahunan }.forEach { x -> KotakTahunan(x, kotak.lastOrNull(), w) { buka(x) } }

    val target = remember(t, hariIni) { Skp.targetSetahun(t, hariIni) }
    if (target != null) {
        var buka by remember(t) { mutableStateOf<String?>(null) }
        Kecil(target.untuk?.let { "Kekurangan Target untuk ${it.nama}" } ?: "Selisih dari Target Setahun", w, Modifier.padding(start = 2.dp, top = 12.dp, bottom = 8.dp))
        KartuDaftar("RHK", if (target.untuk != null) "Kurang" else "Selisih", w) {
            target.isi.forEachIndexed { i, x ->
                if (i > 0) GarisTipis(w)
                val terbuka = buka == x.rhk.kunci
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = if (terbuka) "Tutup rincian" else "Lihat rincian") { buka = if (terbuka) null else x.rhk.kunci }.heightIn(min = 46.dp).padding(vertical = 11.dp), verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(k.nama(x.rhk), color = w.teks, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
                        Text(if (target.untuk != null) Skp.rapi(x.sisa) else if (x.sisa > 0) "Kurang ${Skp.rapi(x.sisa)}" else "Lebih ${Skp.rapi(-x.sisa)}", color = w.kurang, fontSize = if (target.untuk != null) 16.sp else 14.5.sp, fontWeight = FontWeight.Medium)
                    }
                    if (terbuka) { Kecil(x.rhk.rhk, w, Modifier.padding(top = 4.dp, end = 40.dp)); Kecil("Target setahun ${Skp.rapi(x.setahun)}, sudah ${Skp.rapi(x.sudah)}", w, Modifier.padding(top = 4.dp)) }
                }
            }
        }
    }

    val catatan = t.periode.flatMap { p -> Skp.catatanAtasan(p).filter { kunciCatatan(p, it) !in terlihat } }
    if (catatan.isNotEmpty()) {
        Kecil("Dari Atasan", w, Modifier.padding(start = 2.dp, top = 18.dp, bottom = 8.dp))
        BarisKerja(if (catatan.size == 1) "Catatan ${k.sebut(catatan[0].first)}" else "Catatan di ${catatan.size} RHK", catatan.first().second, "Baca", isDark, w) { onDialog(SkpDialog.CATATAN) }
    }

    val dibaca = remember(t.dibaca) { Instant.ofEpochMilli(t.dibaca).atZone(ZoneId.systemDefault()) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val hari = if (dibaca.toLocalDate() == hariIni) "hari ini" else Skp.tanggal(dibaca.toLocalDate())
        Kecil("Dibaca $hari, %02d.%02d".format(dibaca.hour, dibaca.minute), w, Modifier.weight(1f).padding(start = 2.dp))
        TeksKetuk("Perbarui", w) { k.mulai(SkpTugas.Baca(t.awal), hariIni) }
    }
}

private fun ajakan(q: SkpKotak) = when (q.status) { SkpStatus.BELUM_ADA -> "Buat ${q.nama}"; SkpStatus.BELUM_TERBACA -> "Periksa ${q.nama}"; else -> "Lengkapi ${q.nama}" }

@Composable
private fun BarisKerja(judul: String, ket: String, tombol: String, isDark: Boolean, w: SkpWarna, onClick: () -> Unit) {
    Kartu(w, Modifier.padding(bottom = 8.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Judul(judul, w); if (ket.isNotBlank()) Text(ket.replaceFirstChar { it.uppercase() }, color = w.redup, fontSize = 13.5.sp, lineHeight = 19.5.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
            TombolDatar(onClick, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(tombol) }
        }
    }
}

private fun ketStatus(q: SkpKotak) = when (q.status) { SkpStatus.LENGKAP -> "Lengkap"; SkpStatus.KURANG -> "RHK Kurang"; SkpStatus.BELUM_TERBACA -> "Belum Dibaca"; SkpStatus.BELUM_ADA -> "Buat"; SkpStatus.NANTI -> "Nanti" }

@Composable
private fun BulatStatus(q: SkpKotak, w: SkpWarna) {
    val (warna, bg) = when (q.status) { SkpStatus.LENGKAP -> w.baik to w.baikBg; SkpStatus.KURANG -> w.kurang to w.kurangBg; else -> w.redup to w.netralBg }
    Box(Modifier.size(26.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        when (q.status) {
            SkpStatus.LENGKAP -> Icon(Icons.Outlined.Check, null, tint = warna, modifier = Modifier.size(16.dp))
            SkpStatus.BELUM_ADA -> Icon(Icons.Outlined.Add, null, tint = warna, modifier = Modifier.size(16.dp))
            SkpStatus.KURANG -> (13f / androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)).let { f -> Text("${q.kurang}", color = warna, fontSize = f.sp, lineHeight = (f * 1.2f).sp, maxLines = 1) }
            else -> Box(Modifier.size(6.dp).background(warna, CircleShape))
        }
    }
}

/** Penutup setahun. [sesudah]: triwulan (atau bulan) terakhir, yang harus ada lebih dulu. */
@Composable
private fun KotakTahunan(q: SkpKotak, sesudah: SkpKotak?, w: SkpWarna, onClick: () -> Unit) {
    val s = RoundedCornerShape(16.dp)
    Row(Modifier.padding(bottom = 8.dp).fillMaxWidth().clip(s).background(w.kartu).border(1.dp, w.garis, s).clickable(role = Role.Button, onClickLabel = "Buka ${q.nama}", onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        val judul = @Composable { Text("Tahunan (Final)", color = if (q.status == SkpStatus.NANTI) w.redup else w.teks, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium) }
        val (ket, warna) = when (q.status) {
            SkpStatus.NANTI -> "Nanti, sesudah ${sesudah?.let { Skp.namaPendek(it.awal, it.akhir) } ?: "triwulan terakhir"}" to w.redup
            SkpStatus.KURANG -> "${q.kurang} RHK Kurang" to w.kurang
            SkpStatus.LENGKAP -> "Lengkap" to w.baik
            else -> ketStatus(q) to w.aksen
        }
        val status = @Composable { Text(ket, color = warna, fontSize = 13.sp, lineHeight = 18.sp) }
        if (hurufBesar()) Column { judul(); status() } else { Box(Modifier.weight(1f).padding(end = 10.dp)) { judul() }; status() }
    }
}

@Composable
private fun KotakPeriode(q: SkpKotak, isDark: Boolean, w: SkpWarna, modifier: Modifier, onClick: () -> Unit) {
    val s = RoundedCornerShape(16.dp); val nanti = q.status == SkpStatus.NANTI
    Column(
        modifier.fillMaxHeight().clip(s).background(w.kartu).border(1.dp, w.garis, s).clickable(role = Role.Button, onClickLabel = "Buka ${q.nama}", onClick = onClick).padding(horizontal = 2.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BulatStatus(q, w)
        Text(Skp.namaPendek(q.awal, q.akhir), color = if (nanti) w.redup else w.teks, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        Text(ketStatus(q), color = if (q.status == SkpStatus.BELUM_ADA) w.aksen else w.redup, fontSize = 11.3.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PilihanFolder(judul: String, ket: String, dipilih: Boolean, isDark: Boolean, w: SkpWarna, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).selectable(dipilih, role = Role.RadioButton, onClick = onClick).heightIn(min = 52.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).border(if (dipilih) 7.dp else 1.4.dp, if (dipilih) WarnaTombol.aksen(isDark) else if (isDark) Color(0xFF6B8092) else Color(0xFF8FA9B8), CircleShape))
        Column(Modifier.padding(start = 12.dp)) { Text(judul, color = w.teks, fontSize = 14.5.sp); Kecil(ket, w) }
    }
}

// ---------- Periksa satu periode, lalu isi sekaligus ----------

/** Isian awal seluruh RHK satu periode; dihitung sekali, bukan tiap ketukan. */
@Composable
private fun isianAwal(t: SkpTahun, p: SkpPeriode, tetap: Boolean): Map<SkpRhk, SkpIsian> = remember(t, p, tetap) { p.rhk.orEmpty().associateWith { Skp.isianAwal(t, p, it, tetap) } }
private fun kunciDraf(p: SkpPeriode, r: SkpRhk) = Triple(p.awal, p.akhir, r)
/** Isian RHK ini: draf pengguna bila ada, atau isian awal. */
private fun isian(k: SkpKendali, awal: Map<SkpRhk, SkpIsian>, p: SkpPeriode, r: SkpRhk): Pair<SkpIsian, SkpIsian> { val a = awal.getValue(r); return a to (k.draf[kunciDraf(p, r)] ?: a) }
private fun ubah(k: SkpKendali, p: SkpPeriode, r: SkpRhk, i: SkpIsian) { k.draf[kunciDraf(p, r)] = i }

@Composable
private fun SkpPeriksa(k: SkpKendali, t: SkpTahun, p: SkpPeriode, tetap: Boolean, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val hasil = remember(p, t, tetap) { Skp.periksa(p, t.periode, tetap) }; val semuaAwal = isianAwal(t, p, tetap)
    val kurang = hasil.filter { it.kurang.isNotEmpty() }; val cukup = hasil.filter { it.cukup }; val lengkap = hasil - kurang.toSet() - cukup.toSet(); val final = tahunan(p.awal, p.akhir)
    var semua by remember { mutableStateOf(kurang.isEmpty()) }
    val info = listOfNotNull(
        p.batas?.let { "Batas ${jarak(it, hariIni)}." },
        if (kurang.any { isian(k, semuaAwal, p, it.rhk).let { (a, i) -> a.tautanLama && a.url == i.url } }) (if (final) "Pastikan foldernya di Drive memuat berkas setahun." else "Pastikan berkasnya sudah ada di Drive.") else null,
        if (p.nilai.isNotBlank()) "Sudah dinilai ${p.nilai}, jadi perubahan mungkin tidak bisa disimpan lagi." else null
    )
    if (info.isNotEmpty()) Kecil(info.joinToString(" "), w, Modifier.padding(start = 2.dp, bottom = 12.dp))
    // Periode tahunan: jumlah dari realisasi yang sudah pengguna nyatakan di tiap triwulan
    if (final) {
        val bisa = kurang.map { it.rhk }.mapNotNull { r ->
            val a = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) } ?: return@mapNotNull null; val i = isian(k, semuaAwal, p, r).second
            if (!i.realisasi[a.aspek].isNullOrBlank()) null else Skp.jumlahSetahun(t, r, a.aspek)?.let { Triple(r, i, i.realisasi + (a.aspek to it)) }
        }
        if (bisa.size > 1) TombolDatar({ bisa.forEach { (r, i, x) -> ubah(k, p, r, i.copy(realisasi = x)) } }, isDark, Modifier.fillMaxWidth().padding(bottom = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Pakai Jumlah Triwulan untuk ${bisa.size} RHK") }
    }
    if (kurang.any { it.rhk.aksi.isBlank() && it.rhk.adaAksi } && !final)
        TombolDatar({ k.buatPilih = p.awal to p.akhir }, isDark, Modifier.fillMaxWidth().padding(bottom = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Isi Rencana Aksi Dulu") }
    if (hasil.isEmpty()) Kecil("Belum ada RHK yang terbaca.", w, Modifier.fillMaxWidth().padding(vertical = 30.dp), rata = TextAlign.Center)
    if (kurang.isNotEmpty()) {
        val satuan = remember(t, p, kurang) { kurang.mapNotNull { h -> Skp.usulKuantitas(t, p, h.rhk)?.let(::satuan) }.distinct().singleOrNull().orEmpty() }
        KartuDaftar("RHK", "Jumlah ${satuan.replaceFirstChar(Char::uppercase)}".trim(), w) { kurang.forEachIndexed { n, h -> if (n > 0) GarisTipis(w); BarisIsi(k, t, p, h.rhk, isian(k, semuaAwal, p, h.rhk).second, isDark, w) } }
    }
    if (lengkap.isNotEmpty()) {
        Lipatan(if (kurang.isEmpty() && cukup.isEmpty()) "Semua ${lengkap.size} RHK sudah lengkap" else "${lengkap.size} RHK sudah lengkap", semua, w) { semua = !semua }
        if (semua) lengkap.forEach { h ->
            Kartu(w, Modifier.padding(bottom = 10.dp), onClick = { k.rhkPilih = h.rhk.no to h.rhk.rhk }) {
                Row(verticalAlignment = Alignment.CenterVertically) { Judul(k.nama(h.rhk), w, Modifier.weight(1f).padding(end = 10.dp)); Text("Ubah", color = w.aksen, fontSize = 14.5.sp, fontWeight = FontWeight.Medium) }
                Text(h.rhk.rhk, color = w.redup, fontSize = 13.5.sp, lineHeight = 19.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                val n = h.rhk.aspek.map { it.realisasi }.filter { it.isNotBlank() }
                if (n.isNotEmpty()) Text(n.joinToString(", "), color = w.teks, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                h.periksa.forEach { Butir(it, w, w.titik) }
            }
        }
    }
    if (cukup.isNotEmpty()) {
        var lihat by remember { mutableStateOf(false) }
        Lipatan("${cukup.size} RHK sudah memenuhi target setahun", lihat, w) { lihat = !lihat }
        if (lihat) {
            Kecil("Tidak perlu diisi di ${p.nama}. Ketuk namanya kalau tetap ingin mengisi.", w, Modifier.padding(start = 2.dp, bottom = 8.dp))
            Kartu(w, Modifier.padding(bottom = 10.dp)) { cukup.forEachIndexed { n, h ->
                if (n > 0) GarisTipis(w)
                Box(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Buka ${k.sebut(h.rhk)}") { k.rhkPilih = h.rhk.no to h.rhk.rhk }.heightIn(min = 46.dp), contentAlignment = Alignment.CenterStart) { Text(k.nama(h.rhk), color = w.teks, fontSize = 15.sp, lineHeight = 21.sp) }
            } }
        }
    }
}

/** Baris ringkas yang bisa dibuka, untuk RHK yang tidak perlu dikerjakan. */
@Composable
private fun Lipatan(teks: String, buka: Boolean, w: SkpWarna, onClick: () -> Unit) = Kartu(w, Modifier.padding(bottom = 10.dp), onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(teks, color = w.baik, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f).padding(end = 10.dp))
        Text(if (buka) "Tutup" else "Lihat", color = w.aksen, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}

private fun satuan(s: String) = s.replace(Regex("^[\\d.,\\s]+"), "").trim()

/** Satu RHK yang belum lengkap. Keterangannya hanya yang perlu diperhatikan; rinciannya di halaman RHK, dibuka dengan mengetuk namanya. */
@Composable
private fun BarisIsi(k: SkpKendali, t: SkpTahun, p: SkpPeriode, r: SkpRhk, i: SkpIsian, isDark: Boolean, w: SkpWarna) {
    val final = tahunan(p.awal, p.akhir); val target = remember(p, r) { Skp.targetPeriode(p, r) }; val kuant = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }
    val v = kuant?.let { i.realisasi[it.aspek] }.orEmpty()
    val jumlah = remember(t, p, r) { if (final && kuant != null) Skp.jumlahSetahun(t, r, kuant.aspek) else null }
    val usul = remember(t, p, r) { if (kuant == null) null else if (final) jumlah else Skp.usulKuantitas(t, p, r) }
    val catatan = remember(p, r) { Skp.catatanAtasan(p).firstOrNull { it.first == r }?.second }
    val tanpaAksi = r.adaAksi && r.aksi.isBlank() && !final
    val lainKosong = r.aspek.filter { it !== kuant && i.realisasi[it.aspek].isNullOrBlank() }.map { it.aspek.ifBlank { "Realisasi" } }
    val belum = r.aspek.filter { it.bukti.isEmpty() || it.realisasi.isBlank() }.map { it.aspek }
    val tanpaTautan = i.url.isBlank() && r.aspek.any { it.bukti.isEmpty() }
    fun bukaRhk() { if (tanpaAksi) k.buatPilih = p.awal to p.akhir else k.rhkPilih = r.no to r.rhk }
    fun pakai(s: String) = ubah(k, p, r, i.copy(realisasi = i.realisasi + (kuant!!.aspek to s)))
    BarisRhk(k.nama(r), w, ::bukaRhk, if (tanpaAksi) "Isi Rencana Aksi" else "Buka ${k.sebut(r)}", {
        val (s, awas) = when {
            tanpaAksi -> "Rencana Aksi belum ada" to true
            tanpaTautan -> "Tautan Drive belum ada" to true
            lainKosong.isNotEmpty() -> "${Skp.gabung(lainKosong)} belum diisi" to true
            final && jumlah == null && v.isBlank() -> "Ada triwulan yang jumlahnya masih kosong" to true
            belum.isNotEmpty() && kuant != null && kuant.aspek !in belum && kuant.realisasi.trim() == v.trim() && (target == null || (Skp.angka(v) ?: 0.0) >= target) -> "Tinggal ${Skp.gabung(belum)}" to false
            else -> listOfNotNull(target?.let { "Target ${Skp.rapi(it)}" } ?: r.target.takeIf { it.isNotEmpty() }?.let { "Target " + it.joinToString(" dan ") }, if (kuant != null && kuant.realisasi.isNotBlank() && kuant.realisasi.trim() != v.trim()) "sebelumnya ${kuant.realisasi}" else null).joinToString(", ").replaceFirstChar(Char::uppercase) to false
        }
        if (s.isNotBlank()) Text(s, color = if (awas) w.kurang else w.redup, fontSize = 13.sp, lineHeight = 18.sp)
    }) {
        val a = Skp.angka(v)
        when {
            tanpaAksi -> {}
            tanpaTautan || lainKosong.isNotEmpty() -> TombolDatar(::bukaRhk, isDark, Modifier.setinggi(44.dp), isi = ISI_TOMBOL) { TeksTombol("Lengkapi") }
            v.isBlank() && usul != null -> TombolDatar({ pakai(usul) }, isDark, Modifier.setinggi(44.dp), isi = ISI_TOMBOL) { TeksTombol("Pakai ${Skp.angka(usul)?.let(Skp::rapi)}") }
            v.isBlank() -> TombolDatar(::bukaRhk, isDark, Modifier.setinggi(44.dp), isi = ISI_TOMBOL) { TeksTombol("Isi") }
            a != null -> Penghitung(Skp.rapi(a), "jumlah", isDark, w) { pakai(Skp.ubahAngka(v, it)) }
            else -> Text(v, color = w.teks, fontSize = 14.5.sp)
        }
    }
    if (catatan != null) Text("Catatan Atasan: $catatan", color = w.kurang, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun Garis(w: SkpWarna, bawah: Dp = 11.dp) = Box(Modifier.padding(top = 12.dp, bottom = bawah).fillMaxWidth().height(1.dp).background(w.garis))

@Composable
private fun BulatIkon(ikon: androidx.compose.ui.graphics.vector.ImageVector, nama: String, isDark: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).tombolDatar(CircleShape, isDark).clickable(role = Role.Button, onClickLabel = nama, onClick = onClick).semantics { contentDescription = nama }, contentAlignment = Alignment.Center) {
        Icon(ikon, null, tint = WarnaTombol.teks(isDark), modifier = Modifier.size(20.dp))
    }
}

/** Semua RHK yang sudah siap diisikan berurutan; yang masih menunggu sesuatu disebutkan. */
@Composable
private fun BilahIsi(k: SkpKendali, t: SkpTahun, p: SkpPeriode, tetap: Boolean, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val kurang = remember(p, t, tetap) { Skp.periksa(p, t.periode, tetap).filter { it.kurang.isNotEmpty() }.map { it.rhk }.toSet() }
    val semuaAwal = isianAwal(t, p, tetap)
    val siap = mutableListOf<Pair<SkpRhk, List<SkpLangkah>>>(); val tunggu = mutableListOf<SkpRhk>()
    p.rhk.orEmpty().forEach { r ->
        val (awal, i) = isian(k, semuaAwal, p, r); val l = Skp.langkah(r, awal, i)
        // RHK yang sudah lengkap hanya ikut bila isiannya memang diubah pengguna
        if (r !in kurang && (k.draf[kunciDraf(p, r)] == null || l.isEmpty())) return@forEach
        val m = Skp.menunggu(p, r, i)
        if (m.isNotEmpty()) tunggu += r else if (l.isNotEmpty()) siap += r to l
    }
    if (siap.isEmpty() && tunggu.isEmpty()) return
    val n = siap.sumOf { it.second.size }
    BilahBawah(w) {
        if (siap.isNotEmpty()) PilihanOk(k, isDark, w)
        TombolTimbul({ k.mulai(SkpTugas.Isi(t.awal, t.akhir, p.awal, p.akhir, siap.flatMap { it.second }), hariIni) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = siap.isNotEmpty(), isi = ISI_TOMBOL) {
            TeksTombol(if (siap.isEmpty()) "Belum Ada yang Siap Diisi" else if (siap.size == 1) "Isi 1 RHK" else "Isi ${siap.size} RHK Sekaligus", timbul = siap.isNotEmpty())
        }
        val s = listOfNotNull(if (n > 0) if (k.okOtomatis) "$n formulir, OK ditekan otomatis." else "$n formulir, Anda tinggal menekan OK." else null, if (tunggu.isNotEmpty()) "${tunggu.size} RHK masih menunggu." else null)
        Kecil(s.joinToString(" "), w, Modifier.fillMaxWidth().padding(top = 8.dp), rata = TextAlign.Center)
    }
}

// ---------- Membuat periode ----------

private fun kunciAksi(p: Pair<LocalDate, LocalDate>, u: SkpUsulAksi) = Triple(p, u.rhk.kunci, u.urut)
/** Usulan rencana aksi beserta perubahan pengguna. Usulan awalnya dihitung sekali, bukan tiap huruf yang diketik. */
@Composable
private fun rencanaBuat(k: SkpKendali, t: SkpTahun, p: Pair<LocalDate, LocalDate>, hariIni: LocalDate): List<Pair<SkpUsulAksi, SkpUsulAksi>> {
    val asli = remember(t, p, hariIni) { Skp.usulAksi(t, p.first, p.second, hariIni) }
    return asli.map { it to (k.drafAksi[kunciAksi(p, it)] ?: it) }
}

@Composable
private fun SkpBuat(k: SkpKendali, t: SkpTahun, p: Pair<LocalDate, LocalDate>, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val usul = rencanaBuat(k, t, p, hariIni)
    if (tahunan(p.first, p.second)) {
        Kartu(w) {
            Judul("Penutup SKP Setahun", w)
            Butir("Dibuat sesudah triwulan terakhir ada", w, w.aksen)
            Butir("Sesudah dibuat, Realisasi diusulkan dari jumlah semua triwulan", w, w.aksen)
            Butir("Hanya untuk SKP jabatan definitif yang berakhir 31 Desember", w, w.aksen)
        }
        val belum = Skp.setahun(t, hariIni).filter { !it.tahunan && it.status == SkpStatus.KURANG }
        if (belum.isNotEmpty()) Kecil("${belum.joinToString(" dan ") { it.nama }} belum lengkap. Sebaiknya dilengkapi dulu, supaya jumlah setahunnya benar.", w, Modifier.padding(start = 2.dp, top = 12.dp), warna = w.kurang)
        return
    }
    if (usul.isEmpty()) { Kecil("Rencana Aksi diisi sesudah periodenya ada.", w, Modifier.padding(start = 2.dp)); return }
    Kecil((if (usul.any { it.first.sisa != null }) "Target diisi dari sisa setahun." else "Target diambil dari periode sebelumnya.") + " Ketuk nama untuk melihat atau mengubah Rencana Aksi.", w, Modifier.padding(start = 2.dp, bottom = 12.dp))
    var terbuka by remember { mutableStateOf(emptySet<Any>()) }
    // Yang target setahunnya sudah terpenuhi dipisah, kecuali pengguna mengikutkannya
    val (cukup, tampil) = usul.partition { (awal, u) -> awal.cukup && u.lewat }
    if (tampil.isNotEmpty()) KartuDaftar("RHK", "Target", w) { tampil.forEachIndexed { n, (awal, u) ->
        val kunci = kunciAksi(p, u); var ubah by remember(kunci) { mutableStateOf(false) }; val rinci = kunci in terbuka
        fun atur(x: SkpUsulAksi) { k.drafAksi[kunci] = x }
        val a = Skp.angka(u.target); val tulisan = u.target.isNotBlank() && a == null
        if (n > 0) GarisTipis(w)
        BarisRhk(k.nama(u.rhk), w, { terbuka = if (rinci) terbuka - kunci else terbuka + kunci; ubah = false }, if (rinci) "Tutup rincian" else "Lihat rincian", {
            val s = if (u.lewat) "Dilewati" else if (u.aksi.isBlank()) "Rencana Aksi belum diisi" else if (u.target.isBlank()) "Target belum diisi" else null
            if (s != null) Text(s, color = if (u.lewat) w.redup else w.kurang, fontSize = 13.sp, lineHeight = 18.sp)
            // Satu RHK bisa punya beberapa Rencana Aksi: bedakan dengan tulisannya
            else if (!rinci && usul.count { it.first.rhk.kunci == u.rhk.kunci } > 1) Text(u.aksi, color = w.redup, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }) {
            if (u.lewat) TombolDatar({ atur(u.copy(lewat = false)) }, isDark, Modifier.setinggi(44.dp), isi = ISI_TOMBOL) { TeksTombol("Ikutkan") }
            else if (!tulisan) Penghitung(a?.let(Skp::rapi) ?: "0", "target", isDark, w) { d -> if (a == null) { if (d > 0) atur(u.copy(target = "1")) } else atur(u.copy(target = Skp.ubahAngka(u.target, d))) }
        }
        if (tulisan && !u.lewat) Kolom(u.target, { atur(u.copy(target = it)) }, w, "Target", false, Modifier.padding(bottom = 10.dp), sebaris = true, uraian = "Target ${k.sebut(u.rhk)}")
        if (rinci && !u.lewat) Column(Modifier.fillMaxWidth()) {
            if (ubah) Kolom(u.aksi, { atur(u.copy(aksi = it.replace("\n", " "))) }, w, "Tulis Rencana Aksi", u.aksi.isBlank(), uraian = "Rencana Aksi ${k.nama(u.rhk)}") else Kecil(u.aksi, w)
            Kecil(u.sisa?.let { "Target setahun ${Skp.rapi(it.setahun)}, sudah ${Skp.rapi(it.sudah)}" } ?: "Target sama seperti periode sebelumnya", w, Modifier.padding(top = if (ubah) 8.dp else 3.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                TeksKetuk("Lewati", w, w.redup) { atur(u.copy(aksi = u.aksi.ifBlank { awal.aksi }, lewat = true)); ubah = false }
                TeksKetuk(if (ubah) "Selesai" else "Ubah Tulisan", w) { ubah = !ubah }
            }
        }
    } }
    if (cukup.isNotEmpty()) {
        var lihat by remember { mutableStateOf(false) }
        Lipatan("${cukup.map { it.first.rhk.kunci }.distinct().size} RHK sudah memenuhi target setahun", lihat, w) { lihat = !lihat }
        if (lihat) KartuDaftar("Tidak perlu dibuat lagi", "", w) { cukup.forEachIndexed { n, (_, u) ->
            if (n > 0) GarisTipis(w)
            BarisRhk(k.nama(u.rhk), w, {}, "RHK", {}) { TombolDatar({ k.drafAksi[kunciAksi(p, u)] = u.copy(lewat = false) }, isDark, Modifier.setinggi(44.dp), isi = ISI_TOMBOL) { TeksTombol("Ikutkan") } }
        } }
    }
}

@Composable
private fun BilahBuat(k: SkpKendali, t: SkpTahun, p: Pair<LocalDate, LocalDate>, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val usul = rencanaBuat(k, t, p, hariIni).map { it.second }; val l = Skp.langkahBuat(p.first, p.second, usul); val tunggu = usul.filter { !it.lewat && (it.aksi.isBlank() || it.target.isBlank()) }
    val ada = t.periode.any { it.sama(p.first, p.second) }
    val n = l.size - 1; val bisa = !ada || n > 0
    BilahBawah(w) {
        if (n > 0) PilihanOk(k, isDark, w)
        TombolTimbul({ k.mulai(SkpTugas.BuatPeriode(t.awal, t.akhir, p.first, p.second, l), hariIni) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = bisa, isi = ISI_TOMBOL) {
            TeksTombol(if (ada) "Isi $n Rencana Aksi" else "Buat ${Skp.namaPeriode(p.first, p.second)}", timbul = bisa)
        }
        Kecil("${if (ada) n else n + 1} formulir" + if (tunggu.isEmpty()) (if (!k.okOtomatis || n == 0) ". Anda tinggal menekan OK." else if (ada) ". OK ditekan otomatis." else ". OK pertama Anda tekan sendiri, sisanya otomatis.") else ". ${if (tunggu.size == 1) k.sebut(tunggu[0].rhk) else "${tunggu.size} RHK"} menunggu ${if (tunggu.any { it.aksi.isBlank() }) "Rencana Aksi" else "Target"}.", w, Modifier.fillMaxWidth().padding(top = 8.dp), rata = TextAlign.Center)
    }
}

// ---------- Ubah isian satu RHK ----------

@Composable
private fun SkpUbah(k: SkpKendali, t: SkpTahun, p: SkpPeriode, r: SkpRhk, tetap: Boolean, isDark: Boolean, w: SkpWarna) {
    val context = LocalContext.current
    val (awal, i) = isian(k, isianAwal(t, p, tetap), p, r)
    fun atur(x: SkpIsian) = ubah(k, p, r, x)
    val hasil = remember(p, r, tetap) { Skp.periksa(p, t.periode, tetap).firstOrNull { it.rhk == r } }

    Kecil(r.rhk, w, Modifier.padding(start = 2.dp))
    if (r.target.isNotEmpty()) Text("Target ${p.nama}: " + r.target.joinToString(" dan "), color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 2.dp, top = 6.dp))
    hasil?.periksa?.forEach { Butir(it, w, w.titik) }
    Spacer(Modifier.height(16.dp))

    Kecil("Realisasi", w, Modifier.padding(start = 2.dp, bottom = 7.dp))
    Kartu(w) {
        r.aspek.forEachIndexed { n, a ->
            if (n > 0) Garis(w)
            val v = i.realisasi[a.aspek].orEmpty()
            @Composable fun judul(m: Modifier) = Column(m) {
                Text(a.aspek.ifBlank { "Capaian" }, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                if (a.target.isNotBlank()) Kecil("Target setahun ${a.target}", w)
            }
            @Composable fun kolom(m: Modifier) = Kolom(v, { x -> atur(i.copy(realisasi = i.realisasi + (a.aspek to x))) }, w, "Belum diisi", false, sebaris = true, modifier = m, uraian = "Realisasi ${a.aspek}")
            // Huruf besar: kolomnya selebar kartu supaya isinya tidak terpotong
            if (hurufBesar()) { judul(Modifier); kolom(Modifier.padding(top = 8.dp)) } else Row(verticalAlignment = Alignment.CenterVertically) { judul(Modifier.weight(1f).padding(end = 12.dp)); kolom(Modifier.weight(1.15f)) }
            if (a.realisasi.isNotBlank() && v.trim() != a.realisasi.trim()) Kecil("Sebelumnya ${a.realisasi}", w, Modifier.padding(top = 6.dp), warna = w.kurang)
            val usul = if (v.isBlank()) Skp.usul(t, p, r, a) else null
            if (usul != null) TombolDatar({ atur(i.copy(realisasi = i.realisasi + (a.aspek to usul))) }, isDark, Modifier.padding(top = 8.dp).setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(if (a.aspek.equals("Waktu", true)) usul else "Sesuai Target, $usul") }
        }
    }

    val lama = r.aspek.map { it.aspek }.filter { it in awal.realisasiLama && i.realisasi[it] == awal.realisasi[it] }
    if (lama.isNotEmpty()) Kecil("${Skp.gabung(lama)} " + (if (tahunan(p.awal, p.akhir)) "diambil dari triwulan" else "diambil dari periode sebelumnya") + ", periksa dulu", w, Modifier.padding(start = 2.dp, top = 7.dp))

    Kecil("Tautan Bukti Dukung di Google Drive", w, Modifier.padding(start = 2.dp, top = 20.dp, bottom = 7.dp))
    val salah = i.url.isNotBlank() && !Skp.tautanWajar(i.url)
    Kolom(i.url, { v -> atur(i.copy(url = v.trim())) }, w, "Tempel tautan folder atau berkas", salah, sebaris = true, uraian = "Tautan bukti") {
        TeksKetuk("Tempel", w) {
            val teks = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
            val u = Regex("https?://\\S+").find(teks)?.value
            if (u != null) atur(i.copy(url = u)) else android.widget.Toast.makeText(context, "Belum ada tautan yang disalin", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    when {
        salah -> Kecil("Tautannya belum lengkap. Salin lagi dari Drive.", w, Modifier.padding(start = 2.dp, top = 7.dp), warna = w.kurang)
        i.url.isNotBlank() && i.url == awal.url && awal.tautanLama -> Kecil(if (tahunan(p.awal, p.akhir)) "Dari triwulan terakhir. Pastikan foldernya memuat berkas setahun." else "Dari periode sebelumnya. Pastikan berkas ${p.nama} sudah dimasukkan ke foldernya.", w, Modifier.padding(start = 2.dp, top = 7.dp), warna = w.kurang)
        else -> Kecil("Cukup sekali, dipakai untuk semua aspek", w, Modifier.padding(start = 2.dp, top = 7.dp), warna = w.baik)
    }
    if (i.url.isNotBlank() && !salah) TombolDatar({
        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(i.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { android.widget.Toast.makeText(context, "Tautannya tidak bisa dibuka", android.widget.Toast.LENGTH_SHORT).show() }
    }, isDark, Modifier.padding(top = 10.dp).setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol("Buka di Drive") }

    if (!salah) Skp.berbeda(r, i.url).forEach { a ->
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Kecil((if (a.isBlank()) "Sudah ada bukti" else "$a sudah punya bukti") + " dengan tautan lain" + if (a in i.ganti) ", akan diganti" else ", dibiarkan", w, Modifier.weight(1f).padding(start = 2.dp, end = 10.dp))
            TombolDatar({ atur(i.copy(ganti = if (a in i.ganti) i.ganti - a else i.ganti + a)) }, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(if (a in i.ganti) "Biarkan" else "Ganti") }
        }
    }

    // Jarang diubah, jadi dilipat. Terbuka sendiri bila ada yang kosong
    var lainnya by remember(r.kunci) { mutableStateOf(i.nama.isBlank() || i.sumber.isBlank()) }
    Kartu(w, Modifier.padding(top = 20.dp), onClick = { lainnya = !lainnya }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) { Text("Nama Bukti Dukung dan Sumber Data", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); if (!lainnya) Kecil("Sudah terisi, jarang perlu diubah", w) }
            Icon(if (lainnya) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (lainnya) "Tutup" else "Buka", tint = w.redup, modifier = Modifier.size(22.dp))
        }
    }
    if (lainnya) {
        Kecil("Nama Bukti Dukung", w, Modifier.padding(start = 2.dp, top = 14.dp, bottom = 7.dp))
        Kolom(i.nama, { v -> atur(i.copy(nama = v.replace("\n", " "))) }, w, "Nama Bukti Dukung", i.nama.isBlank(), uraian = "Nama Bukti Dukung")
        Kecil("Sumber Data", w, Modifier.padding(start = 2.dp, top = 16.dp, bottom = 7.dp))
        Kolom(i.sumber, { v -> atur(i.copy(sumber = v.replace("\n", " "))) }, w, "Sumber Data", i.sumber.isBlank(), uraian = "Sumber Data")
    }
}

@Composable
private fun Kolom(
    nilai: String, onUbah: (String) -> Unit, w: SkpWarna, petunjuk: String, salah: Boolean, modifier: Modifier = Modifier, sebaris: Boolean = false, uraian: String, ujung: (@Composable () -> Unit)? = null
) {
    val s = RoundedCornerShape(14.dp)
    Row(modifier.fillMaxWidth().clip(s).background(w.kartu).border(1.dp, if (salah) w.titik else if (w.gelap) Color(0xFF3E5268) else Color(0xFFCBD8E0), s).heightIn(min = 48.dp).padding(start = 14.dp, end = if (ujung == null) 14.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            nilai, onUbah, Modifier.weight(1f).padding(vertical = 12.dp).semantics { contentDescription = uraian }, singleLine = sebaris,
            textStyle = TextStyle(color = w.teks, fontSize = 14.5.sp, lineHeight = 21.sp, fontFamily = androidx.compose.material3.LocalTextStyle.current.fontFamily), cursorBrush = SolidColor(w.aksen),
            decorationBox = { isi -> Box { if (nilai.isEmpty()) Text(petunjuk, color = w.redup, fontSize = 14.5.sp, lineHeight = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); isi() } }
        )
        ujung?.invoke()
    }
}
