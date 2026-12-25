package com.penagaya.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.penagaya.util.Skp
import com.penagaya.util.SkpHasil
import com.penagaya.util.SkpIsian
import com.penagaya.util.SkpPeriode
import com.penagaya.util.SkpSimpanan
import com.penagaya.util.SkpTahun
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

@Composable
internal fun SkpScreen(k: SkpKendali, isDark: Boolean, hariIni: LocalDate = remember { LocalDate.now() }, onKembali: () -> Unit) {
    val w = remember(isDark) { SkpWarna(isDark) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("skp", Context.MODE_PRIVATE) }
    val tahun = k.data.tahun.firstOrNull { it.awal == k.tahunPilih } ?: k.data.tahun.firstOrNull { hariIni in it.awal..it.akhir } ?: k.data.tahun.firstOrNull()
    // Kebiasaan folder Drive: pilihan pengguna, atau tebakan dari periode yang sudah ada
    var pilihan by remember { mutableStateOf(if (prefs.contains("folder_tetap")) prefs.getBoolean("folder_tetap", true) else null) }
    val tetap = pilihan ?: tahun?.let(Skp::tebakFolderTetap) ?: true
    val periode = tahun?.periode?.firstOrNull { it.awal to it.akhir == k.periodePilih }
    val rhk = periode?.rhk?.firstOrNull { it.no to it.rhk == k.rhkPilih }
    val mundur = { if (rhk != null) k.rhkPilih = null else if (periode != null) k.periodePilih = null else onKembali() }
    BackHandler(onBack = mundur)

    Surface(Modifier.fillMaxSize(), color = w.latar, contentColor = w.teks) {
        Column(Modifier.fillMaxSize().statusBarsPadding().amanSamping(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = mundur, modifier = Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = w.teks, modifier = Modifier.size(24.dp)) }
                Text(
                    if (rhk != null) (if (rhk.no.isBlank()) "Siapkan isian" else "Rencana hasil kerja ${rhk.no}") else periode?.nama ?: "SKP",
                    fontSize = 19.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 6.dp)
                )
                if (periode == null && tahun != null) PilihTahun(k, tahun, isDark, w)
            }
            // Tiap halaman punya posisi gulir sendiri
            androidx.compose.runtime.key(k.periodePilih, k.rhkPilih) {
                Column(
                    Modifier.weight(1f).widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)
                ) {
                    when {
                        tahun == null -> Kosong(k, isDark, w)
                        rhk != null && periode != null -> SkpSiapkan(tahun, periode, rhk, tetap, isDark, w) { k.mulai(it, hariIni) }
                        periode != null -> SkpRincian(k, tahun, periode, tetap, isDark, w, hariIni)
                        else -> SkpDaftar(k, tahun, tetap, isDark, w, hariIni) { pilihan = it; prefs.edit().putBoolean("folder_tetap", it).apply() }
                    }
                }
            }
        }
    }
}

/** Baris SKP di menu, dengan keadaan dari pembacaan terakhir. */
@Composable
internal fun SkpBaris(isDark: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val ket = remember {
        val hariIni = LocalDate.now(); val d = SkpSimpanan.baca(context)
        val t = d.tahun.firstOrNull { hariIni in it.awal..it.akhir }
        if (t == null) "Periode dan kelengkapannya" else Skp.belumDibuat(t, hariIni).firstOrNull()?.let { "${Skp.namaPeriode(it.first, it.second)} belum dibuat" }
            ?: t.periode.sumOf { p -> Skp.periksa(p).count { it.kurang.isNotEmpty() } }.let { if (it > 0) "$it rencana hasil kerja perlu dilengkapi" else "Semua periode lengkap" }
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
private fun Lencana(s: String, warna: Color, bg: Color) =
    Text(s, color = warna, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.background(bg, CircleShape).padding(horizontal = 11.dp, vertical = 5.dp))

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

private fun periodePanjang(p: Pair<LocalDate, LocalDate>) =
    if (p.first.month == p.second.month) "${Skp.bulan(p.first)} ${p.second.year}" else "${Skp.bulan(p.first)} sampai ${Skp.bulan(p.second)} ${p.second.year}"

private fun jarak(z: LocalDate, hariIni: LocalDate): String = Skp.sisaHari(z, hariIni).let { if (it < 0) "sudah lewat" else if (it == 0L) "hari ini" else if (it == 1L) "besok" else "$it hari lagi" }

@Composable
private fun PilihTahun(k: SkpKendali, kini: SkpTahun, isDark: Boolean, w: SkpWarna) {
    var buka by remember { mutableStateOf(false) }
    val semua = (k.data.ada + k.data.tahun.map { it.awal to it.akhir }).distinct().sortedByDescending { it.second }
    if (semua.size < 2) { Text(kini.nama, color = w.redup, fontSize = 15.sp, modifier = Modifier.padding(end = 6.dp)); return }
    Box {
        TombolDatar({ buka = true }, isDark, Modifier.setinggi(42.dp), isi = PaddingValues(start = 16.dp, end = 10.dp)) {
            TeksTombol(kini.nama); Spacer(Modifier.width(4.dp)); Icon(Icons.Outlined.ExpandMore, "Pilih tahun", modifier = Modifier.size(20.dp))
        }
        AnchoredDropdownMenu(buka, { buka = false }, Modifier.width(200.dp), shape = RoundedCornerShape(16.dp), containerColor = w.kartu, border = androidx.compose.foundation.BorderStroke(0.8.dp, w.garis)) {
            semua.forEach { t ->
                val ada = k.data.tahun.firstOrNull { it.awal == t.first && it.akhir == t.second }
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { buka = false; if (ada != null) k.tahunPilih = t.first else k.mulai(SkpTugas.Baca(t.first)) }.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
                    Text(SkpTahun(t.first, t.second, emptyList(), 0).nama, color = w.teks, fontSize = 15.sp)
                    if (ada == null) Kecil("Belum dibaca", w)
                }
            }
        }
    }
}

// ---------- Belum pernah dibaca ----------

@Composable
private fun Kosong(k: SkpKendali, isDark: Boolean, w: SkpWarna) {
    Kartu(w, Modifier.padding(top = 4.dp)) {
        Judul("Baca SKP Anda dari e-Kinerja", w, ukuran = 17f)
        Kecil("Penagaya membuka ASN Digital, lalu membaca semua periode dan menunjukkan mana yang belum atau kurang.", w, Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(10.dp))
        Butir("Masuk sendiri seperti biasa, termasuk kode OTP", w, w.aksen)
        Butir("Buka layanan e-Kinerja, sesudah itu Penagaya yang membuka halamannya", w, w.aksen)
        Butir("Hanya membaca, tidak mengubah SKP", w, w.aksen)
        Spacer(Modifier.height(18.dp))
        TombolTimbul({ k.mulai(SkpTugas.Baca()) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Baca SKP", timbul = true) }
    }
    Kecil("Ringkasannya disimpan di perangkat ini saja.", w, Modifier.fillMaxWidth().padding(top = 14.dp), rata = TextAlign.Center)
}

// ---------- Semua periode ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkpDaftar(k: SkpKendali, t: SkpTahun, tetap: Boolean, isDark: Boolean, w: SkpWarna, hariIni: LocalDate, onFolder: (Boolean) -> Unit) {
    val dibaca = remember(t.dibaca) { Instant.ofEpochMilli(t.dibaca).atZone(ZoneId.systemDefault()) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val hari = if (dibaca.toLocalDate() == hariIni) "hari ini" else Skp.tanggal(dibaca.toLocalDate())
        Kecil("Dibaca dari e-Kinerja $hari, %02d.%02d".format(dibaca.hour, dibaca.minute), w, Modifier.weight(1f).padding(start = 2.dp))
        Box(Modifier.clip(CircleShape).clickable(role = Role.Button) { k.mulai(SkpTugas.Baca(t.awal)) }.heightIn(min = 48.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text("Perbarui", color = w.aksen, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
        }
    }
    Spacer(Modifier.height(6.dp))

    val belum = Skp.belumDibuat(t, hariIni)
    belum.forEachIndexed { i, p ->
        Kartu(w, Modifier.padding(bottom = 12.dp), w.sorotBg, w.sorotGaris) {
            Judul("${Skp.namaPeriode(p.first, p.second)} belum dibuat", w, ukuran = 17f)
            val s = Skp.sisaHari(p.second, hariIni)
            Kecil(periodePanjang(p) + (if (s < 0) ". Periodenya sudah berakhir." else if (s == 0L) ". Berakhir hari ini." else ". Sisa $s hari sebelum berakhir."), w, Modifier.padding(top = 5.dp, bottom = 14.dp))
            val buka = { k.mulai(SkpTugas.BuatPeriode(t.awal, t.akhir, p.first, p.second), hariIni) }
            if (i == 0) TombolTimbul(buka, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Buat di e-Kinerja", timbul = true) }
            else TombolDatar(buka, isDark, Modifier.fillMaxWidth().setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Buat di e-Kinerja") }
        }
    }

    if (t.periode.isNotEmpty()) Kecil("Periode yang sudah ada", w, Modifier.padding(start = 2.dp, top = 6.dp, bottom = 8.dp))
    t.periode.sortedByDescending { it.awal }.forEach { p ->
        val n = Skp.periksa(p, t.periode, tetap).count { it.kurang.isNotEmpty() }
        Kartu(w, Modifier.padding(bottom = 10.dp), onClick = { if (p.rhk != null) k.periodePilih = p.awal to p.akhir else k.mulai(SkpTugas.Baca(t.awal)) }) {
            // Huruf HP besar: lencana turun ke bawah nama, bukan mendesaknya
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Judul(p.nama, w, Modifier.padding(end = 10.dp))
                when { p.rhk == null -> Lencana("Belum terbaca", w.redup, w.netralBg); n > 0 -> Lencana("$n perlu dilengkapi", w.kurang, w.kurangBg); else -> Lencana("Lengkap", w.baik, w.baikBg) }
            }
            Kecil(periodePanjang(p.awal to p.akhir).substringBeforeLast(" "), w, Modifier.padding(top = 3.dp))
            val dekat = p.batas != null && n > 0 && Skp.sisaHari(p.batas, hariIni) <= 14
            val info = listOfNotNull(p.nilai.takeIf { it.isNotBlank() }?.let { "Nilai $it" }, p.batas?.let { "Batas " + (if (it.year == t.akhir.year) "${it.dayOfMonth} ${Skp.bulan(it)}" else Skp.tanggal(it)) + if (dekat) ", ${jarak(it, hariIni)}" else "" })
            if (info.isNotEmpty()) Kecil(info.joinToString("  ·  "), w, Modifier.padding(top = 3.dp), warna = if (dekat) w.kurang else w.redup)
        }
    }

    Kecil("Folder Google Drive Anda", w, Modifier.padding(start = 2.dp, top = 12.dp, bottom = 8.dp))
    Kartu(w) {
        PilihanFolder("Sama sepanjang tahun", "Tautan lama langsung diusulkan untuk periode baru", tetap, isDark, w) { onFolder(true) }
        PilihanFolder("Baru tiap periode", "Diingatkan bila masih memakai tautan periode lama", !tetap, isDark, w) { onFolder(false) }
    }

    if (k.data.pengumuman.isNotBlank()) {
        var penuh by remember { mutableStateOf(false) }
        Kecil("Pengumuman di e-Kinerja saat dibaca", w, Modifier.padding(start = 2.dp, top = 20.dp, bottom = 8.dp))
        Kartu(w, onClick = { penuh = !penuh }) {
            Text(k.data.pengumuman, color = w.redup, fontSize = 13.5.sp, lineHeight = 19.5.sp, maxLines = if (penuh) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
        }
    }
    Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
        var yakin by remember { mutableStateOf(false) }
        LaunchedEffect(yakin) { if (yakin) { kotlinx.coroutines.delay(4000); yakin = false } }
        Box(Modifier.clip(CircleShape).clickable(role = Role.Button) { if (yakin) k.hapusData() else yakin = true }.heightIn(min = 48.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(if (yakin) "Ketuk sekali lagi untuk menghapus" else "Hapus ringkasan dari perangkat", color = if (yakin) WarnaTombol.hapus(isDark) else w.redup, fontSize = 13.5.sp)
        }
    }
}

@Composable
private fun PilihanFolder(judul: String, ket: String, dipilih: Boolean, isDark: Boolean, w: SkpWarna, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).selectable(dipilih, role = Role.RadioButton, onClick = onClick).heightIn(min = 52.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).border(if (dipilih) 7.dp else 1.4.dp, if (dipilih) WarnaTombol.aksen(isDark) else if (isDark) Color(0xFF6B8092) else Color(0xFF8FA9B8), CircleShape))
        Column(Modifier.padding(start = 12.dp)) { Text(judul, color = w.teks, fontSize = 14.5.sp); Kecil(ket, w) }
    }
}

// ---------- Yang belum dan kurang ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkpRincian(k: SkpKendali, t: SkpTahun, p: SkpPeriode, tetap: Boolean, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val hasil = Skp.periksa(p, t.periode, tetap)
    val kurang = hasil.filter { it.kurang.isNotEmpty() || it.periksa.isNotEmpty() }
    var semua by remember { mutableStateOf(kurang.isEmpty()) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(false to "Perlu dilihat ${kurang.size}", true to "Semua ${hasil.size}").forEach { (s, n) ->
            if (semua == s) TombolTimbul({ semua = s }, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(n) } else TombolDatar({ semua = s }, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(n) }
        }
    }
    val catatan = listOfNotNull(
        p.batas?.let { "Batas ${Skp.tanggal(it)}, ${jarak(it, hariIni)}." },
        if (p.nilai.isNotBlank()) "Sudah dinilai ${p.nilai}, jadi perubahan mungkin tidak bisa disimpan lagi." else null
    )
    if (catatan.isNotEmpty()) Kecil(catatan.joinToString(" "), w, Modifier.padding(start = 2.dp, top = 12.dp))
    Spacer(Modifier.height(14.dp))
    val tampil = if (semua) hasil else kurang
    if (tampil.isEmpty()) Kecil(if (hasil.isEmpty()) "Belum ada rencana hasil kerja yang terbaca." else "Semua rencana hasil kerja sudah lengkap.", w, Modifier.fillMaxWidth().padding(vertical = 30.dp), rata = TextAlign.Center)
    tampil.forEach { h -> KartuRhk(h, isDark, w) { k.rhkPilih = h.rhk.no to h.rhk.rhk } }
}

@Composable
private fun KartuRhk(h: SkpHasil, isDark: Boolean, w: SkpWarna, onClick: () -> Unit) {
    val lengkap = h.kurang.isEmpty()
    Kartu(w, Modifier.padding(bottom = 10.dp), onClick = onClick) {
        Judul((if (h.rhk.no.isBlank()) "" else "${h.rhk.no.trimEnd('.')}. ") + h.rhk.rhk, w)
        h.kurang.forEach { Butir(it, w, w.titik) }
        h.periksa.forEach { Butir(it, w, w.redup) }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { if (lengkap) Lencana("Lengkap", w.baik, w.baikBg) }
            TombolDatar(onClick, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(if (lengkap) "Lihat" else "Lengkapi") }
        }
    }
}

// ---------- Siapkan isian satu RHK ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkpSiapkan(t: SkpTahun, p: SkpPeriode, r: com.penagaya.util.SkpRhk, tetap: Boolean, isDark: Boolean, w: SkpWarna, onMulai: (SkpTugas.Isi) -> Unit) {
    val context = LocalContext.current
    val awal = remember(p, r, tetap) { Skp.isianAwal(t, p, r, tetap) }
    var i by remember(awal) { mutableStateOf(awal) }
    val hasil = remember(p, r, tetap) { Skp.periksa(p, t.periode, tetap).firstOrNull { it.rhk == r } }

    Judul(r.rhk, w)
    if (r.target.isNotEmpty()) Kecil("Target " + r.target.joinToString(" dan "), w, Modifier.padding(top = 4.dp))
    hasil?.kurang?.forEach { Butir(it, w, w.titik) }
    hasil?.periksa?.forEach { Butir(it, w, w.redup) }
    if (r.adaAksi && r.aksi.isBlank()) Kecil("Isi dulu rencana aksinya di e-Kinerja, baru bukti dukung dan realisasi.", w, Modifier.padding(top = 8.dp), warna = w.kurang)
    Spacer(Modifier.height(20.dp))

    Kecil("Tautan bukti di Google Drive", w, Modifier.padding(start = 2.dp, bottom = 7.dp))
    val salah = i.url.isNotBlank() && !Skp.tautanWajar(i.url)
    Kolom(i.url, { v -> i = i.copy(url = v.trim()) }, w, "Tempel tautan folder atau berkas", salah, sebaris = true, uraian = "Tautan bukti") {
        Box(Modifier.clip(CircleShape).clickable(role = Role.Button) {
            val teks = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
            val u = Regex("https?://\\S+").find(teks)?.value
            if (u != null) i = i.copy(url = u) else android.widget.Toast.makeText(context, "Belum ada tautan yang disalin", android.widget.Toast.LENGTH_SHORT).show()
        }.heightIn(min = 44.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) { Text("Tempel", color = w.aksen, fontSize = 14.5.sp, fontWeight = FontWeight.Medium) }
    }
    when {
        salah -> Kecil("Tautannya belum lengkap. Salin lagi dari Drive.", w, Modifier.padding(start = 2.dp, top = 7.dp), warna = w.kurang)
        i.url.isNotBlank() && i.url == awal.url && awal.tautanLama -> Kecil("Dari periode sebelumnya. Pastikan berkas ${p.nama} sudah dimasukkan ke foldernya.", w, Modifier.padding(start = 2.dp, top = 7.dp), warna = w.kurang)
        else -> Kecil("Cukup sekali, dipakai untuk semua aspek", w, Modifier.padding(start = 2.dp, top = 7.dp), warna = w.baik)
    }
    if (i.url.isNotBlank() && !salah) TombolDatar({
        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(i.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { android.widget.Toast.makeText(context, "Tautannya tidak bisa dibuka", android.widget.Toast.LENGTH_SHORT).show() }
    }, isDark, Modifier.padding(top = 10.dp).setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol("Buka di Drive") }

    if (!salah) Skp.berbeda(r, i.url).forEach { a ->
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Kecil((if (a.isBlank()) "Sudah ada bukti" else "$a sudah punya bukti") + " dengan tautan lain" + if (a in i.ganti) ", akan diganti" else ", dibiarkan", w, Modifier.weight(1f).padding(start = 2.dp, end = 10.dp))
            TombolDatar({ i = i.copy(ganti = if (a in i.ganti) i.ganti - a else i.ganti + a) }, isDark, Modifier.setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol(if (a in i.ganti) "Biarkan" else "Ganti") }
        }
    }

    Kecil("Nama bukti dukung", w, Modifier.padding(start = 2.dp, top = 20.dp, bottom = 7.dp))
    Kolom(i.nama, { v -> i = i.copy(nama = v.replace("\n", " ")) }, w, "Nama bukti", i.nama.isBlank(), uraian = "Nama bukti dukung")

    Kecil("Realisasi", w, Modifier.padding(start = 2.dp, top = 20.dp, bottom = 7.dp))
    Kartu(w) {
        r.aspek.forEachIndexed { n, a ->
            if (n > 0) Box(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(1.dp).background(w.garis))
            val v = i.realisasi[a.aspek].orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(a.aspek.ifBlank { "Capaian" }, color = w.teks, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    if (a.target.isNotBlank()) Kecil("Setahun ${a.target}", w)
                }
                Kolom(v, { x -> i = i.copy(realisasi = i.realisasi + (a.aspek to x)) }, w, "Belum diisi", false, sebaris = true, modifier = Modifier.weight(1.15f), uraian = "Realisasi ${a.aspek}")
            }
            if (a.realisasi.isNotBlank() && v.trim() != a.realisasi.trim()) Kecil("Isian lama ${a.realisasi}", w, Modifier.padding(top = 6.dp), warna = w.kurang)
            if (a.aspek in awal.realisasiLama && v == awal.realisasi[a.aspek]) Kecil("Dari periode sebelumnya, periksa dulu", w, Modifier.padding(top = 6.dp))
            val usul = if (a.aspek.equals("Kuantitas", true) && v.isBlank()) Skp.usulKuantitas(t, r) else null
            if (usul != null) TombolDatar({ i = i.copy(realisasi = i.realisasi + (a.aspek to usul)) }, isDark, Modifier.padding(top = 8.dp).setinggi(42.dp), isi = ISI_TOMBOL) { TeksTombol("Sesuai target, $usul") }
        }
    }
    Kecil("Sumber data", w, Modifier.padding(start = 2.dp, top = 20.dp, bottom = 7.dp))
    Kolom(i.sumber, { v -> i = i.copy(sumber = v.replace("\n", " ")) }, w, "Sumber data", i.sumber.isBlank(), uraian = "Sumber data")

    val l = Skp.langkah(r, awal, i)
    val bisa = l.isNotEmpty() && !salah && i.sumber.isNotBlank()
    Spacer(Modifier.height(22.dp))
    TombolTimbul({ onMulai(SkpTugas.Isi(t.awal, t.akhir, p.awal, p.akhir, l)) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = bisa, isi = ISI_TOMBOL) { TeksTombol("Isi ke e-Kinerja", timbul = bisa) }
    Kecil(if (l.isEmpty()) "Tidak ada yang perlu diisi" else "${l.size} isian dibuka satu per satu. Anda periksa, lalu tekan OK sendiri.", w, Modifier.fillMaxWidth().padding(top = 10.dp), rata = TextAlign.Center)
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
