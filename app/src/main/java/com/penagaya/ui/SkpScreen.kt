package com.penagaya.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.OutlinedFlag
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Verified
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.penagaya.util.IsiDrive
import com.penagaya.util.PilihDrive
import com.penagaya.util.Skp
import com.penagaya.util.SkpInduk
import com.penagaya.util.SkpIsian
import com.penagaya.util.SkpKotak
import com.penagaya.util.SkpLangkah
import com.penagaya.util.SkpLaporan
import com.penagaya.util.SkpPengingat
import com.penagaya.util.SkpPeriode
import com.penagaya.util.SkpRhk
import com.penagaya.util.SkpSimpanan
import com.penagaya.util.SkpStatus
import com.penagaya.util.SkpTahun
import com.penagaya.util.SkpTugas
import com.penagaya.util.SkpUsulAksi
import com.penagaya.util.tahunan
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Warna halaman SKP; tombolnya memakai TombolKaca. */
internal class SkpWarna(val gelap: Boolean) {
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
 * tidak hilang saat berpindah, juga saat portalnya ditinggalkan dengan tombol kembali. [dariPortal]: dibuka dari kotak ASN Digital, jadi yang tampil lebih dulu adalah portalnya.
 */
@Composable
internal fun SkpDanPortal(isDarkTheme: Boolean, dariPortal: Boolean, onKeluar: () -> Unit) {
    val context = LocalContext.current
    val k = remember { SkpKendali(context.applicationContext, SkpSimpanan.baca(context), dariPortal) }
    Box(Modifier.fillMaxSize()) {
        if (k.portal) AsnDigitalWebScreen(isDarkTheme, onNavigateBack = { k.akhiri(); if (dariPortal) onKeluar() else k.lembar = true }, skp = k)
        if (k.lembar) SkpScreen(k, isDarkTheme, onKembali = { if (dariPortal) k.lembar = false else onKeluar() })
    }
}

/** Lembar kecil di atas halaman SKP. */
private enum class SkpDialog { FOLDER, PENGUMUMAN, ISTILAH, CATATAN, PENGINGAT, HAPUS, SENDIRI }

/** Halaman SKP. Jarak hurufnya rapat supaya sebutan RHK muat satu baris di sebelah tombolnya. */
@Composable
internal fun SkpScreen(k: SkpKendali, isDark: Boolean, hariIni: LocalDate = remember { LocalDate.now() }, onKembali: () -> Unit) =
    androidx.compose.material3.ProvideTextStyle(TextStyle(letterSpacing = 0.sp)) { IsiSkp(k, isDark, k.hariContoh ?: hariIni, onKembali) }

@Composable
private fun IsiSkp(k: SkpKendali, isDark: Boolean, hariIni: LocalDate, onKembali: () -> Unit) {
    PapanKetikTanpaGeser()
    val w = remember(isDark) { SkpWarna(isDark) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("skp", Context.MODE_PRIVATE) }
    val d = k.tampil
    val tahun = d.tahun.firstOrNull { it.awal == k.tahunPilih } ?: d.tahun.firstOrNull { hariIni in it.awal..it.akhir } ?: d.tahun.firstOrNull()
    val tetap = k.folderTetap(tahun)
    // Catatan atasan yang sudah pernah dibuka tidak ditagih lagi di halaman utama
    var terlihat by remember { mutableStateOf(prefs.getStringSet("catatan_terlihat", emptySet()).orEmpty().toSet()) }
    fun tandaiTerlihat(t: SkpTahun?) {
        val baru = terlihat + t?.periode.orEmpty().flatMap { p -> Skp.catatanAtasan(p).map { kunciCatatan(p, it) } }
        if (baru == terlihat) return
        if (k.contoh == null) prefs.edit().putStringSet("catatan_terlihat", baru).apply()
        terlihat = baru
    }
    var dialog by remember { mutableStateOf<SkpDialog?>(null) }
    val periode = tahun?.periode?.firstOrNull { it.awal to it.akhir == k.periodePilih }
    val rhk = periode?.rhk?.firstOrNull { it.no to it.rhk == k.rhkPilih }
    val buat = k.buatPilih; val rancangan = k.rancangan
    // Tahun berjalan yang SKP-nya belum ada tampil sebagai halamannya sendiri, sampai pengguna memilih tahun lain
    val kosong = if (k.contoh == null && k.tahunPilih == null && periode == null && buat == null) Skp.tahunKosong(d, hariIni) else null
    // Rincian RHK dibuka dari halaman utama; RHK yang dibuka dari catatannya kembali ke sana lagi
    var rincian by remember { mutableStateOf(false) }
    val cocok = k.cocok.takeIf { tahun != null }
    // Dua halaman ini tidak bergantung pada SKP yang sudah dibaca
    val folder = k.folder; val susun = k.susunTahun; val rencana = susun?.let { y -> k.susunKe?.let { i -> k.susun(y).getOrNull(i) } }
    val lampiran = susun != null && rencana == null && k.susunLampiran
    val ambil = k.ambil.takeIf { susun != null && rencana == null && !lampiran }
    val lepas = folder != null || susun != null
    val diUtama = tahun != null && periode == null && buat == null && rancangan == null && cocok == null && !lepas
    val diRincian = diUtama && kosong == null && rincian
    // Belum pernah dibaca: halamannya sudah berbentuk seperti halaman utama, hanya belum berisi
    val diPembuka = tahun == null && rancangan == null && !lepas
    val kepala = if (diPembuka) tugasPembuka(k, hariIni) else if (!diUtama || diRincian) null else tugasUtama(k, tahun!!, kosong, hariIni)
    val mundur = {
        if (folder != null) { if (!folder.jalan) k.folder = null } else if (susun != null) { if (k.susunKe != null) k.tutupRencana(susun) else if (k.susunLampiran) k.susunLampiran = false else if (ambil != null) { if (!ambil.mundur()) k.ambil = null } else if (k.susunUrut) k.susunUrut = false else k.susunTahun = null }
        else if (cocok != null) k.cocok = null else if (rancangan != null) k.rancangan = null else if (k.buatPilih != null) k.buatPilih = null else if (rhk != null) k.rhkPilih = null else if (periode != null) k.periodePilih = null
        else if (diRincian) rincian = false else if (k.contoh != null) k.tutupContoh() else onKembali()
    }
    BackHandler(onBack = mundur)
    IkonBilahStatus(terang = isDark || kepala != null)
    var tinggiBilah by remember { mutableStateOf(0) }; var tinggiBawah by remember { mutableStateOf(0) }; var tinggiContoh by remember { mutableStateOf(0) }
    LaunchedEffect(k.bukaFolder) { if (k.bukaFolder) { k.bukaFolder = false; dialog = SkpDialog.FOLDER } }
    val mengetik by papanKetik()

    Surface(Modifier.fillMaxSize(), color = w.latar, contentColor = w.teks) {
        Box { Column(if (kepala != null) Modifier.fillMaxSize() else Modifier.fillMaxSize().statusBarsPadding().amanSamping(), horizontalAlignment = Alignment.CenterHorizontally) {
            val diBilah = if (kepala != null) Color.White else w.teks
            // Di halaman utama, bilah judul menyatu dengan kepala biru di bawahnya dan tetap terlihat saat digulir
            // Pembuka tidak memakai bilah judul: judulnya sudah besar di kepala, dan kembalinya lewat tombol bawaan perangkat. Tersisa bidang di balik jam dan baterai
            if (diPembuka) Box(Modifier.onSizeChanged { tinggiBilah = it.height }.background(WarnaKepala.atas(isDark)).motifSudut { 0 }.statusBarsPadding().fillMaxWidth().height(8.dp))
            // Tanpa panah: kembali lewat tombol bawaan perangkat (BackHandler di atas). Judulnya sejajar dengan isi halaman, juga di tablet
            else Box((if (kepala != null) Modifier.onSizeChanged { tinggiBilah = it.height }.background(WarnaKepala.atas(isDark)).motifSudut { 0 }.statusBarsPadding().amanSamping() else Modifier).fillMaxWidth(), contentAlignment = Alignment.TopCenter) { Row(Modifier.widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().heightIn(min = 60.dp).padding(start = 16.dp, end = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (folder != null) (if (folder.lengkap) "Folder di Drive" else "Buat Folder di Drive") else if (rencana != null) "RHK ${k.susunKe!! + 1}" else if (lampiran) "Lampiran SKP $susun" else if (ambil != null) ambil.judul else if (susun != null) (if (k.susunUrut) "Ubah Urutan RHK" else "Susun RHK $susun") else if (cocok != null) "Cocokkan Folder" else if (diRincian) "Rincian RHK" else if (rancangan != null) "Buat ${Skp.namaSkp(rancangan.awal, rancangan.akhir)}" else if (kosong != null) "SKP $kosong" else if (buat != null) (if (tahun?.periode.orEmpty().any { it.sama(buat.first, buat.second) }) "Rencana Aksi ${Skp.namaPeriode(buat.first, buat.second)}" else "Buat ${Skp.namaPeriode(buat.first, buat.second)}") else if (rhk != null) k.sebut(rhk) else periode?.nama ?: tahun?.let { "SKP ${it.nama}" } ?: "SKP",
                    color = diBilah, fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 12.dp)
                )
                if (kepala != null && tahun != null && k.contoh == null) SkpMenu(k, tahun, kosong, hariIni, tahun.periode.sumOf { p -> Skp.catatanAtasan(p).count { kunciCatatan(p, it) !in terlihat } }, isDark, w, diBilah) { dialog = it }
            } }
            if (k.contoh != null) Row(Modifier.fillMaxWidth().onSizeChanged { tinggiContoh = it.height }.background(if (kepala != null) WarnaKepala.atas(isDark) else w.sorotBg).then(if (kepala != null) Modifier.motifSudut { tinggiBilah } else Modifier).then(if (kepala != null) Modifier.amanSamping() else Modifier).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Kecil(if (k.hariContoh != null) "Uji coba dari RHK Anda" else "Ini contoh, bukan SKP Anda", w, Modifier.weight(1f).padding(end = 12.dp), warna = if (kepala != null) WarnaKepala.RUAS else w.kurang)
                TeksKetuk(if (k.hariContoh != null) "Tutup Uji" else "Tutup Contoh", w, bening = kepala != null) { rincian = false; k.tutupContoh() }
            }
            // Tiap halaman punya posisi gulir sendiri
            androidx.compose.runtime.key(k.periodePilih, k.rhkPilih, k.contoh != null, buat, rancangan != null, diRincian, cocok != null, folder != null, susun, k.susunKe, lampiran, ambil?.tahap) {
                val gulir = rememberScrollState()
                if (kepala != null) Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(gulir).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                    SkpKepala(kepala, isDark, sempit = hurufBesar(), ringkas = pendek() && ruang() >= 480f) { tinggiBilah + if (k.contoh != null) tinggiContoh else 0 }
                    Column(Modifier.amanSamping().widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 24.dp)) {
                        val induk = tahun?.let { Skp.disiapkan(d, it) }
                        if (tahun == null) SkpPembuka(k, isDark, w, hariIni) else if (kosong != null) SkpKosong(k, tahun, isDark, w, hariIni) else if (induk != null) SkpDisiapkan(k, tahun, induk, isDark, w, hariIni)
                        else SkpUtama(k, tahun, terlihat, isDark, w, hariIni, folderDiKepala = kepala?.tombol == BUAT_FOLDER) { rincian = true }
                    }
                } else Column(
                    Modifier.weight(1f).widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().imePadding().verticalScroll(gulir)
                        .padding(start = 16.dp, end = 16.dp, top = if (k.contoh != null) 14.dp else 4.dp, bottom = 24.dp).then(if (periode == null && buat == null && rancangan == null && cocok == null && !lepas) Modifier.navigationBarsPadding() else Modifier)
                ) {
                    when {
                        folder != null -> SkpFolder(k, folder, isDark, w)
                        rencana != null -> SkpRencanaUbah(k, susun!!, k.susunKe!!, rencana, isDark, w)
                        lampiran -> SkpLampiranUbah(k, susun!!, isDark, w)
                        ambil != null -> SkpAmbilRhk(k, ambil, isDark, w)
                        susun != null -> SkpSusunDaftar(k, susun, isDark, w)
                        cocok != null && tahun != null -> SkpCocokkan(k, tahun, cocok, isDark, w)
                        rancangan != null -> SkpBaru(k, rancangan, isDark, w, hariIni)
                        tahun == null -> Unit
                        buat != null -> SkpBuat(k, tahun, buat, isDark, w, hariIni)
                        rhk != null && periode != null -> SkpUbah(k, tahun, periode, rhk, tetap, isDark, w)
                        periode != null -> SkpPeriksa(k, tahun, periode, tetap, isDark, w, hariIni)
                        else -> SkpRincian(k, tahun, isDark, w, hariIni, { tandaiTerlihat(tahun) }) { p, x -> k.periodePilih = p.awal to p.akhir; k.rhkPilih = x.no to x.rhk }
                    }
                }
                // Selama mengetik, bilah bawah disembunyikan supaya ruangnya dipakai isian
                Box(Modifier.fillMaxWidth().onSizeChanged { tinggiBawah = it.height }) { if (mengetik) Unit
                else if (folder != null) BilahFolder(k, folder, isDark, w)
                else if (rencana != null) BilahRencana(k, rencana, susun!!, k.susunKe == k.susun(susun).lastIndex, isDark, w) else if (lampiran) BilahLampiran(k, isDark, w) else if (ambil != null) BilahAmbil(k, ambil, isDark, w) else if (susun != null) BilahSusun(k, susun, isDark, w, hariIni)
                else if (cocok != null && tahun != null) BilahCocok(k, tahun, cocok, isDark, w)
                else if (rancangan != null) BilahBaru(k, rancangan, isDark, w, hariIni)
                else if (buat != null && tahun != null) BilahBuat(k, tahun, buat, isDark, w, hariIni) else if (periode != null && tahun != null && rhk == null) BilahIsi(k, tahun, periode, tetap, isDark, w, hariIni)
                else if (rhk != null && periode != null && tahun != null) BilahUbah(k, tahun, periode, rhk, tetap, isDark, w) }
            }
        }
        // Pesan singkat muncul di atas bilah bawah, tidak menutupi tombolnya
        val bawah = with(androidx.compose.ui.platform.LocalDensity.current) { tinggiBawah.toDp() }
        PortalSnackHost(isDark, Modifier.align(Alignment.BottomCenter).imePadding().padding(bottom = bawah).then(if (tinggiBawah > 0) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) }
    }

    // "Tandai Selesai?" menggantikan kotak yang membukanya; bila dibatalkan, kotak itu kembali
    if (k.tandai == null) {
        k.siapIsi?.let { LembarIsikan(k, it, isDark, w, hariIni) }
        k.laporan?.let { LembarLaporan(k, it, isDark, w, hariIni) }
    }
    k.tandai?.let { LembarTandai(k, it, isDark, w) }
    PengambilFolder(k, isDark, w)
    if (dialog != null && tahun == null && dialog != SkpDialog.ISTILAH) dialog = null
    when (dialog) {
        SkpDialog.ISTILAH -> Lembar("Arti Istilah", isDark, w, { dialog = null }) { ISTILAH.forEach { (a, b) -> Text(a, color = w.teks, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp)); Kecil(b, w, Modifier.padding(top = 2.dp)) } }
        SkpDialog.PENGUMUMAN -> Lembar("Pengumuman e-Kinerja", isDark, w, { dialog = null }, samping = { TombolPerbarui(isDark) { dialog = null; tahun?.let { k.mulai(SkpTugas.Baca(it.awal), hariIni) } } }) {
            val baris = Skp.rapikanPengumuman(d.pengumuman).ifBlank { "Tidak ada pengumuman." }.lines()
            baris.forEachIndexed { n, x -> Text(x, color = w.teks, fontSize = 14.5.sp, lineHeight = 21.sp, fontWeight = if (n == 0 && baris.size > 1) FontWeight.Medium else null, modifier = Modifier.padding(top = if (n == 0) 10.dp else 4.dp)) }
            tahun?.let { Kecil("Dibaca ${kapanDibaca(it, hariIni)}, bisa sudah berubah.", w, Modifier.padding(top = 12.dp)) }
        }
        SkpDialog.FOLDER -> Lembar("Folder Google Drive Anda", isDark, w, { dialog = null }) {
            Spacer(Modifier.height(8.dp))
            PilihanKebiasaan(tetap, isDark, w) { k.aturFolder(it, false) }
            Spacer(Modifier.height(12.dp)); GarisTipis(w)
            FolderUtama(k, tahun, isDark, w, { dialog = null; tahun?.let { k.pilihFolder(context, SkpKendali.Tujuan.Utama(it.awal.year)) } }) { dialog = null; tahun?.let(k::bukaCocok) }
            val perlu = tahun?.let { t -> if (k.bisaBuatFolder && k.contoh == null && tetap) k.tanpaFolder(t).size else 0 } ?: 0
            if (perlu > 0) TombolDatar({ dialog = null; tahun?.let(k::siapkanFolder) }, isDark, Modifier.fillMaxWidth().padding(top = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol(if (hurufBesar()) "Buatkan Folder" else "Buatkan Folder untuk $perlu RHK") }
        }
        SkpDialog.CATATAN -> {
            val tutup = { dialog = null; tandaiTerlihat(tahun) }
            Lembar("Catatan Atasan", isDark, w, tutup) {
                if (tahun?.periode.orEmpty().all { Skp.catatanAtasan(it).isEmpty() }) Kecil("Belum ada catatan dari atasan.", w, Modifier.padding(top = 10.dp))
                IsiCatatan(k, tahun?.periode.orEmpty(), isDark, w) { p, x -> tutup(); k.periodePilih = p.awal to p.akhir; k.rhkPilih = x.no to x.rhk }
            }
        }
        SkpDialog.PENGINGAT -> {
            var nyala by remember { mutableStateOf(SkpPengingat.aktif(context)) }
            Lembar("Pengingat SKP", isDark, w, { dialog = null }) {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).bidangBaris().toggleable(nyala, role = Role.Switch) { nyala = it; SkpPengingat.atur(context, it) }.padding(horizontal = 10.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Ingatkan Batas SKP", color = w.teks, fontSize = 14.5.sp, modifier = Modifier.weight(1f).padding(end = 12.dp)); Sakelar(nyala, w)
                }
                Kecil("Pagi hari, 14, 7, 3, dan 1 hari sebelum batas, dan pada harinya.", w)
                if (nyala) {
                    val lanjut = remember(d) { SkpPengingat.berikutnyaBerisi(d, java.time.LocalDateTime.now().let { if (it.toLocalDate() == hariIni) it else hariIni.atTime(9, 0) }) }
                    if (lanjut != null) Kartu(w, Modifier.padding(top = 14.dp), warna = w.netralBg, garis = Color.Transparent) {
                        Kecil("Berikutnya, ${Skp.tanggal(lanjut.first)}", w); Text(lanjut.second.judul, color = w.teks, fontSize = 14.5.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    if (!androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                        Kecil("Notifikasi Penagaya sedang dimatikan di HP ini, jadi pengingatnya tidak akan muncul.", w, Modifier.padding(top = 14.dp), warna = w.kurang)
                        TeksKetuk("Nyalakan Notifikasi", w, Modifier.padding(top = 4.dp), timbul = true) {
                            try { context.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { PortalSnack.show("Buka Setelan HP, lalu cari notifikasi Penagaya") }
                        }
                    }
                }
            }
        }
        SkpDialog.HAPUS -> Lembar("Hapus Ringkasan SKP?", isDark, w, { dialog = null }, tutup = "Batal", utama = "Hapus", onUtama = { dialog = null; k.hapusData() }) {
            Kecil("Hanya ringkasan di perangkat ini yang dihapus, beserta nama RHK yang Anda ubah. SKP Anda di e-Kinerja tidak berubah." + if (k.adaSusunan) " RHK yang sedang Anda susun juga tetap ada." else "", w, Modifier.padding(top = 10.dp))
        }
        SkpDialog.SENDIRI -> tahunDisiapkan(k, tahun, kosong)?.let { LembarSendiri(k, it, isDark, w) { dialog = null } } ?: run { dialog = null }
        null -> {}
    }
}
/** Tahun yang SKP-nya sedang disiapkan di halaman ini: belum ada, atau masih Draf. */
private fun tahunDisiapkan(k: SkpKendali, t: SkpTahun?, kosong: Int?): Int? = kosong ?: t?.takeIf { Skp.disiapkan(k.tampil, it)?.tahap == SkpInduk.Tahap.DRAF }?.awal?.year

private fun kunciCatatan(p: SkpPeriode, c: Pair<SkpRhk, String>) = "${p.awal}|${c.first.kunci.hashCode()}|${c.second.hashCode()}"

/** Catatan atasan per periode, yang terbaru di atas. Diketuk: langsung ke RHK-nya, karena biasanya itu yang harus diperbaiki. */
@Composable
private fun IsiCatatan(k: SkpKendali, periode: List<SkpPeriode>, isDark: Boolean, w: SkpWarna, atas: Dp = 14.dp, onBuka: (SkpPeriode, SkpRhk) -> Unit) {
    periode.sortedByDescending { it.awal }.map { it to Skp.catatanAtasan(it) }.filter { it.second.isNotEmpty() }.forEachIndexed { i, (p, l) ->
        Kecil(p.nama, w, Modifier.padding(top = if (i == 0) atas else 14.dp))
        l.forEach { (x, c) ->
            Spacer(Modifier.height(8.dp))
            KotakRhk(w, PaddingValues(horizontal = 12.dp)) {
                Row(Modifier.fillMaxWidth().ketukPenuh(onClickLabel = "Buka ${k.sebut(x)}") { onBuka(p, x) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NomorRhk(k, x, isDark)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Kecil(k.nama(x), w); Text(c, color = w.teks, fontSize = 15.sp, lineHeight = 21.sp) }
                    PanahKanan(w)
                }
            }
        }
    }
}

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
        Skp.ringkasMenu(SkpSimpanan.baca(context), LocalDate.now())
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
private fun Kartu(w: SkpWarna, modifier: Modifier = Modifier, warna: Color = w.kartu, garis: Color = w.garis, dalam: PaddingValues = PaddingValues(14.dp), onClick: (() -> Unit)? = null, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val s = RoundedCornerShape(20.dp)
    Column(modifier.fillMaxWidth().clip(s).background(warna).border(1.dp, garis, s).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(dalam)) { DalamKotak(dalam) { isi() } }
}

/** [Kartu] untuk halaman SKP di berkas lain. */
@Composable
internal fun KartuSkp(w: SkpWarna, modifier: Modifier = Modifier, dalam: PaddingValues = PaddingValues(14.dp), isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) = Kartu(w, modifier, dalam = dalam, isi = isi)

@Composable
internal fun Kecil(s: String, w: SkpWarna, modifier: Modifier = Modifier, warna: Color = w.redup, rata: TextAlign = TextAlign.Start) =
    Text(s, color = warna, fontSize = 13.5.sp, lineHeight = 19.5.sp, textAlign = rata, modifier = modifier)

@Composable
internal fun Judul(s: String, w: SkpWarna, modifier: Modifier = Modifier, ukuran: Float = 15.5f) =
    Text(s, color = w.teks, fontSize = ukuran.sp, lineHeight = (ukuran * 1.42f).sp, fontWeight = FontWeight.Medium, modifier = modifier)

@Composable
internal fun Butir(s: String, w: SkpWarna, titik: Color) {
    Row(Modifier.padding(top = 6.dp)) {
        Box(Modifier.padding(top = 7.dp, end = 10.dp).size(7.dp).background(titik, CircleShape))
        Kecil(s, w)
    }
}

@Composable
internal fun TeksTombol(s: String, timbul: Boolean = false) =
    Text(s, fontSize = if (timbul) 15.5.sp else 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = teksTimbul(timbul), modifier = Modifier.hurufTengah(if (timbul) 15.5.sp else 14.sp))

internal val ISI_TOMBOL = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
internal fun Modifier.setinggi(t: Dp) = heightIn(min = t)

private fun jarak(z: LocalDate, hariIni: LocalDate): String = Skp.sisaHari(z, hariIni).let { if (it < 0) "sudah lewat" else if (it == 0L) "hari ini" else if (it == 1L) "besok" else "$it hari lagi" }

/** Tombol kecil di tengah isi (Ubah Nama, Jeda, Tutup): wadahnya 36dp, bidang ketuknya tetap 48dp. [wadah]: latar dari TombolKaca. */
@Composable
internal fun TombolPil(s: String, warna: Color, wadah: Modifier, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val sentuh = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(modifier.clickable(sentuh, null, role = Role.Button, onClick = onClick).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Box(wadah.indication(sentuh, androidx.compose.foundation.LocalIndication.current).heightIn(min = 36.dp).padding(horizontal = 16.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
            Text(s, color = warna, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.hurufTengah(14.sp))
        }
    }
}
/** Putih bergaris. [timbul]: biru timbul, untuk langkah yang diharapkan dari pengguna. [bening]: di atas bidang biru tua. */
@Composable
internal fun TeksKetuk(s: String, w: SkpWarna, modifier: Modifier = Modifier, timbul: Boolean = false, bening: Boolean = false, onClick: () -> Unit) =
    TombolPil(s, if (bening) Color.White else if (timbul) WarnaTombol.TIMBUL else w.aksen, if (bening) Modifier.tombolBening(PIL) else if (timbul) Modifier.tombolTimbul(PIL, w.gelap, bayangan = 3.dp) else Modifier.tombolDatar(PIL, w.gelap), modifier, onClick)

/** Label bagian di atas kartu, sejajar dengan tepi kartunya. */
@Composable
internal fun JudulBagian(s: String, w: SkpWarna, atas: Dp = 24.dp) = Kecil(s, w, Modifier.padding(top = atas, bottom = 8.dp))

/** Keterangan pendek berlatar warna, mis. "5 hari lagi". [uraian]: kalimat lengkapnya untuk pembaca layar. */
@Composable
private fun Pil(ikon: ImageVector, s: String, warna: Color, latar: Color, uraian: String = s) =
    Row(Modifier.clip(CircleShape).background(latar).heightIn(min = 26.dp).padding(start = 9.dp, end = 11.dp, top = 3.dp, bottom = 3.dp).clearAndSetSemantics { contentDescription = uraian; text = androidx.compose.ui.text.AnnotatedString(s) }, verticalAlignment = Alignment.CenterVertically) {
        Icon(ikon, null, tint = warna, modifier = Modifier.size(15.dp))
        Text(s, color = warna, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 5.dp).hurufTengah(12.5.sp))
    }

/** Batang tombol yang tetap terlihat di bawah layar. */
@Composable
internal fun BilahBawah(w: SkpWarna, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(w.latar), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
        Column(Modifier.widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp), content = isi)
    }
}

/** Sakelar OK Otomatis dan tombol utamanya: bersusun, atau bersebelahan bila layarnya pendek. */
@Composable
private fun AksiBawah(k: SkpKendali, ok: Boolean, isDark: Boolean, w: SkpWarna, tombol: @Composable () -> Unit) {
    if (ok && pendek()) Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f).padding(end = 20.dp)) { PilihanOk(k, isDark, w) }; Box(Modifier.weight(1.5f)) { tombol() } }
    else { if (ok) PilihanOk(k, isDark, w); tombol() }
}
/**
 * Keterangan di bawah tombol utama: yang akan terjadi, lalu yang masih ditunggu. [tetap]: isinya berganti selama halaman
 * dipakai, jadi ruangnya disediakan dan tidak menyusut, supaya tombol di atasnya tidak naik turun saat angka diketuk.
 */
@Composable
internal fun KetBawah(ket: String, tunggu: String, w: SkpWarna, tetap: Boolean = false) {
    var tinggi by remember { mutableStateOf(0) }
    val dua = with(androidx.compose.ui.platform.LocalDensity.current) { if (!tetap || pendek()) 0.dp else maxOf(39.sp.toDp() + 10.dp, tinggi.toDp()) }
    Column(Modifier.fillMaxWidth().heightIn(min = dua).onSizeChanged { if (it.height > tinggi) tinggi = it.height }) {
        if (ket.isNotBlank()) Kecil(ket, w, Modifier.fillMaxWidth().padding(top = 8.dp), rata = TextAlign.Center)
        if (tunggu.isNotBlank()) Kecil(tunggu, w, Modifier.fillMaxWidth().padding(top = if (ket.isBlank()) 8.dp else 2.dp), warna = w.kurang, rata = TextAlign.Center)
    }
}

/** Sakelar kecil; ketukannya diterima seluruh baris. Dikecilkan dari tepi kanan supaya tetap sejajar dengan tombol di bawahnya. */
@Composable
private fun Sakelar(nyala: Boolean, w: SkpWarna) =
    androidx.compose.material3.Switch(nyala, null, modifier = Modifier.graphicsLayer { scaleX = 0.84f; scaleY = 0.84f; transformOrigin = TransformOrigin(1f, 0.5f) }, colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF2B6A8A), checkedBorderColor = Color.Transparent, uncheckedThumbColor = w.redup, uncheckedTrackColor = w.netralBg, uncheckedBorderColor = w.garis))

/** Pilihan siapa yang menekan OK, di atas tombol mulai supaya terlihat sebelum pengisian berjalan. */
@Composable
internal fun PilihanOk(k: SkpKendali, isDark: Boolean, w: SkpWarna) {
    var tanya by remember { mutableStateOf(false) }
    fun ganti(n: Boolean) { if (n) tanya = true else k.aturOk(false) }
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).bidangBaris().toggleable(k.okOtomatis, role = Role.Switch, onValueChange = ::ganti).padding(horizontal = 10.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.TouchApp, null, tint = if (k.okOtomatis) w.aksen else w.redup, modifier = Modifier.size(22.dp))
        Text("OK Otomatis", color = w.teks, fontSize = 14.5.sp, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        Sakelar(k.okOtomatis, w)
    }
    if (tanya) Lembar("Nyalakan OK Otomatis?", isDark, w, { tanya = false }, tutup = "Batal", utama = "Nyalakan", utamaHapus = false, onUtama = { tanya = false; k.aturOk(true) }) {
        Kecil("Isian langsung tersimpan di e-Kinerja tanpa Anda periksa satu per satu. Pastikan semuanya sudah benar sebelum mulai.", w, Modifier.padding(top = 10.dp, bottom = 8.dp))
        Butir("Penagaya menekan OK hanya bila isi formulirnya sama dengan yang Anda siapkan", w, w.aksen)
        Butir("Bila ada yang meragukan atau belum tersimpan, pengisian berhenti dan Anda yang menekan OK", w, w.aksen)
        Butir("Membuat SKP, periode, dan RHK tetap Anda tekan sendiri", w, w.aksen)
        Butir("Ketuk penanda SKP di atas, lalu Jeda, untuk mengambil alih", w, w.aksen)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Lembar(judul: String, isDark: Boolean, w: SkpWarna, onTutup: () -> Unit, tutup: String = "Tutup", utama: String? = null, onUtama: () -> Unit = {}, utamaHapus: Boolean = true, samping: (@Composable () -> Unit)? = null, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onTutup) {
        Surface(Modifier.widthIn(max = 460.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = w.kartu, contentColor = w.teks) {
            Column(Modifier.padding(20.dp)) {
                Judul(judul, w, ukuran = 18f)
                val gulir = rememberScrollState()
                Column(Modifier.weight(1f, fill = false).meluber(12.dp).verticalScroll(gulir).padding(horizontal = 12.dp), content = isi) // lebih lebar, supaya efek sentuh barisnya tidak terpotong
                // Garis tipis: masih ada lanjutannya di bawah
                Box(Modifier.fillMaxWidth().height(1.dp).background(if (gulir.canScrollForward) w.garis else Color.Transparent))
                FlowRow(Modifier.fillMaxWidth().padding(top = 17.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolDatar(onTutup, isDark, Modifier.setinggi(44.dp), isi = PaddingValues(horizontal = 22.dp, vertical = 10.dp)) { TeksTombol(tutup) }
                    samping?.invoke()
                    if (utama != null) TombolTimbul(onUtama, isDark, Modifier.setinggi(44.dp), hapus = utamaHapus, isi = PaddingValues(horizontal = 22.dp, vertical = 10.dp)) { TeksTombol(utama) }
                }
            }
        }
    }
}

/** Yang jarang dipakai dikumpulkan di menu kotak empat, sama seperti di portal, supaya halaman utama hanya berisi pekerjaan. */
@Composable
private fun SkpMenu(k: SkpKendali, kini: SkpTahun, kosong: Int?, hariIni: LocalDate, catatanBaru: Int, isDark: Boolean, w: SkpWarna, warna: Color, onPilih: (SkpDialog) -> Unit) {
    var buka by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { buka = true }, modifier = Modifier.size(48.dp).clip(CircleShape).background(if (buka) warna.copy(alpha = 0.16f) else Color.Transparent)) { Icon(Icons.Outlined.GridView, "Menu SKP", tint = warna, modifier = Modifier.size(24.dp)) }
        AnchoredDropdownMenu(buka, { buka = false }, Modifier.width(292.dp), shape = RoundedCornerShape(16.dp), containerColor = w.kartu, shadowElevation = 12.dp, border = androidx.compose.foundation.BorderStroke(0.5.dp, Pc.line(isDark))) {
            @Composable fun baris(ikon: ImageVector, s: String, hapus: Boolean = false, nilai: String = "", tegas: Boolean = false, aksi: () -> Unit) = PortalMenuRow(ikon, s, isDark, destructive = hapus, nilai = nilai, nilaiWarna = if (tegas) w.kurang else null) { buka = false; aksi() }
            val lain = (k.data.ada + k.data.tahun.map { it.awal to it.akhir }).distinct().filter { kosong != null || it.first != kini.awal || it.second != kini.akhir }.sortedByDescending { it.second }
            Spacer(Modifier.height(6.dp))
            baris(Icons.Outlined.Refresh, "Perbarui") { k.mulai(if (kosong != null) SkpTugas.Baca() else SkpTugas.Baca(kini.awal)) }
            PortalMenuDivider(isDark)
            lain.forEach { t ->
                val ada = k.data.tahun.any { it.awal == t.first && it.akhir == t.second }
                baris(Icons.Outlined.CalendarMonth, "SKP " + SkpTahun(t.first, t.second, emptyList(), 0).namaRingkas, nilai = if (ada) "" else "Belum Dibaca") { if (ada) k.tahunPilih = t.first else k.mulai(SkpTugas.Baca(t.first)) }
            }
            val bisa = Skp.bisaBuat(k.data, hariIni)
            val boleh = k.bolehBuat(hariIni.year); val disiapkan = tahunDisiapkan(k, kini, kosong)
            val susun = com.penagaya.util.SkpSusun.tahun(k.data, hariIni); val n = k.susun(susun).size
            val bolehSusun = com.penagaya.util.SkpSusun.tampil(k.data, hariIni, n)
            if (bolehSusun && !k.isiSendiri(susun)) baris(Icons.Outlined.EditNote, "Susun RHK $susun", nilai = if (n > 0) "$n RHK" else "") { k.susunTahun = susun }
            // Urutannya sama dengan langkah di halaman: RHK dulu, baru SKP-nya
            if (bisa) baris(if (boleh) Icons.Outlined.Add else Icons.Outlined.Lock, "Buat SKP ${hariIni.year}", nilai = if (boleh) "" else "Terkunci") { if (boleh) k.siapkanSkp(hariIni) else PortalSnack.show(k.kurangLangkah(hariIni.year, LangkahBaru.SUSUN)) }
            if (disiapkan != null) { if (k.isiSendiri(disiapkan)) baris(Icons.Outlined.EditNote, "Susun di Penagaya") { k.aturSendiri(disiapkan, false) } else baris(Icons.Outlined.TouchApp, "Isi RHK Sendiri di e-Kinerja") { onPilih(SkpDialog.SENDIRI) } }
            if (lain.isNotEmpty() || bisa || bolehSusun) PortalMenuDivider(isDark)
            // Yang dibaca, lalu yang diatur
            baris(Icons.Outlined.ChatBubbleOutline, "Catatan Atasan", nilai = if (catatanBaru > 0) "$catatanBaru Baru" else "", tegas = true) { onPilih(SkpDialog.CATATAN) }
            baris(Icons.Outlined.Campaign, "Pengumuman e-Kinerja") { onPilih(SkpDialog.PENGUMUMAN) }
            baris(Icons.AutoMirrored.Outlined.HelpOutline, "Arti Istilah") { onPilih(SkpDialog.ISTILAH) }
            PortalMenuDivider(isDark)
            baris(Icons.Outlined.FolderOpen, "Folder Google Drive", nilai = if (k.folderTetap(kini)) "Setahun" else "Triwulan") { onPilih(SkpDialog.FOLDER) }
            val c = LocalContext.current
            baris(Icons.Outlined.NotificationsNone, "Pengingat SKP", nilai = if (SkpPengingat.aktif(c)) "Nyala" else "Mati") { onPilih(SkpDialog.PENGINGAT) }
            PortalMenuDivider(isDark)
            baris(Icons.Outlined.DeleteOutline, "Hapus Ringkasan", hapus = true) { onPilih(SkpDialog.HAPUS) }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** Lebar kendali di kanan baris (penghitung, "Pakai 12"): sama untuk semua baris supaya tepinya lurus. */
@Composable
internal fun lebarKanan(): Dp = (if (lebar()) 128.dp else 100.dp) * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.5f)

/** Daftar RHK, tiap RHK di [KotakRhk] sendiri; judul kolomnya sekali saja di atas. [tengah]: judul kanan tepat di atas tengah kolom tombolnya. */
@Composable
private fun KartuDaftar(kiri: String, kanan: String, w: SkpWarna, modifier: Modifier = Modifier, tengah: Boolean = true, isi: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (kiri.isNotBlank()) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Kecil(kiri, w, Modifier.weight(1f).padding(end = 8.dp))
            if (kanan.isNotBlank()) Box(Modifier.padding(end = 14.dp).then(if (tengah) Modifier.width(lebarKanan()) else Modifier), contentAlignment = Alignment.Center) {
                Text(kanan, color = w.redup, fontSize = 13.5.sp, lineHeight = 19.5.sp, maxLines = 1, softWrap = false, modifier = Modifier.wrapContentWidth(unbounded = true))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = isi)
    }
}
@Composable
internal fun GarisTipis(w: SkpWarna) = Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis.copy(alpha = 0.6f)))

/** Lebar layar bila hurufnya berukuran biasa: HP kecil dan huruf besar sama-sama membuat ruangnya sempit. */
@Composable
internal fun ruang(): Float = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / androidx.compose.ui.platform.LocalDensity.current.fontScale
/** Ruangnya tidak cukup untuk nama RHK dan kendalinya sebaris: kendalinya turun ke bawah, supaya kata tidak terpenggal. */
@Composable
internal fun hurufBesar() = ruang() < 285f
/** Tablet dan HP lipat yang dibuka. */
@Composable
private fun lebar() = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
/** HP yang dimiringkan: tinggi layarnya sedikit, jadi bilah bawah diringkas. */
@Composable
internal fun pendek() = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480

/** Jarak dari tepi isi kartu ke tulisan di sebelah ikon. */
private val SESUDAH_IKON = 40.dp

/** Satu RHK: nomor, nama, satu baris keterangan bila perlu, dan kendalinya di kanan. Pada huruf besar, kendalinya turun ke bawah nama ([turun]). */
@Composable
private fun BarisRhk(k: SkpKendali, r: SkpRhk, w: SkpWarna, onNama: (() -> Unit)?, label: String, ket: String = "", awas: Boolean = false, tinggi: Dp = 60.dp, turun: Boolean = true, siap: Boolean = false, bukti: String = "", tertutup: Boolean = false, kaki: (@Composable ColumnScope.() -> Unit)? = null, kanan: @Composable () -> Unit = {}) {
    @Composable fun kiri(m: Modifier) = Row(m.heightIn(min = tinggi).padding(top = 8.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        NomorRhk(k, r, w.gelap, siap)
        Column(Modifier.padding(start = 10.dp)) {
            Text(k.nama(r), color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
            if (ket.isNotBlank()) Text(ket, color = if (awas) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
            if (tertutup || bukti.isNotBlank()) Text(if (tertutup) TERTUTUP else bukti, color = if (tertutup) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
    }
    // Seluruh kotak yang terasa ditekan, juga di sekitar kendalinya dan di [kaki]; kendalinya sendiri tetap punya ketukannya
    Column(Modifier.fillMaxWidth().then(if (onNama != null) Modifier.ketukPenuh(onClickLabel = label, onClick = onNama) else Modifier)) {
        if (hurufBesar() && turun) Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); kanan() }
        else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f)); kanan() }
        kaki?.invoke(this)
    }
}
@Composable
internal fun PanahKanan(w: SkpWarna) = Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = w.redup, modifier = Modifier.size(22.dp).offset(x = 5.dp))

/** Tulisan di kolom selebar [lebarKanan]; angka atau kata yang panjang sedikit dikecilkan supaya tetap utuh. */
private fun ukuranMuat(s: String, biasa: Float, muat: Float) = (if (s.length <= muat) biasa else biasa * muat / s.length).coerceAtLeast(10f).sp

@Composable
private fun Penghitung(n: String, benda: String, isDark: Boolean, w: SkpWarna, ketik: (String) -> Unit, geser: (Int) -> Unit) {
    var mengetik by remember { mutableStateOf(false) }
    if (mengetik) { KolomAngka(n, benda, isDark, w, ketik) { mengetik = false }; return }
    Row(Modifier.width(lebarKanan()).heightIn(min = 40.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min).tombolDatar(PIL, isDark), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun sisi(ikon: ImageVector, nama: String, d: Int) = Box(Modifier.width(if (lebar()) 44.dp else 34.dp).heightIn(min = 40.dp).fillMaxHeight().clickable(role = Role.Button, onClickLabel = nama) { geser(d) }.semantics { contentDescription = nama }, contentAlignment = Alignment.Center) {
            Icon(ikon, null, tint = WarnaTombol.teks(isDark), modifier = Modifier.size(18.dp))
        }
        sisi(Icons.Outlined.Remove, "Kurangi $benda", -1)
        Box(Modifier.weight(1f).heightIn(min = 40.dp).fillMaxHeight().clickable(role = Role.Button, onClickLabel = "Ketik $benda") { mengetik = true }, contentAlignment = Alignment.Center) {
            val f = ukuranMuat(n, 16f, if (lebar()) 4f else 3.4f)
            Text(n, color = w.teks, fontSize = f, lineHeight = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.padding(vertical = 6.dp).hurufTengah(f))
        }
        sisi(Icons.Outlined.Add, "Tambah $benda", 1)
    }
}

/** Papan ketik sedang terbuka. Dibaca lewat derivedStateOf supaya halamannya tidak digambar ulang di tiap bingkai animasinya. */
@Composable
private fun papanKetik(): androidx.compose.runtime.State<Boolean> {
    val ime = WindowInsets.ime; val rapat = androidx.compose.ui.platform.LocalDensity.current
    return remember(ime, rapat) { androidx.compose.runtime.derivedStateOf { ime.getBottom(rapat) > 0 } }
}

/** Mengetik angkanya langsung, di tempat dan selebar penghitungnya. Selesai saat papan ketiknya ditutup; dikosongkan berarti angka semula. */
@Composable
private fun KolomAngka(n: String, benda: String, isDark: Boolean, w: SkpWarna, ketik: (String) -> Unit, selesai: () -> Unit) {
    var isi by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(n, androidx.compose.ui.text.TextRange(0, n.length))) }
    val fokus = remember { androidx.compose.ui.focus.FocusRequester() }; var pernah by remember { mutableStateOf(false) }; var papan by remember { mutableStateOf(false) }
    val terbuka by papanKetik()
    LaunchedEffect(Unit) { fokus.requestFocus() }
    LaunchedEffect(terbuka) { if (terbuka) papan = true else if (papan) selesai() }
    Box(Modifier.width(lebarKanan()).heightIn(min = 40.dp).background(w.kartu, PIL).border(2.dp, WarnaTombol.aksen(isDark), PIL).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
        BasicTextField(
            isi, { x -> if (x.text.length <= 6 && Regex("\\d*(?:[.,]\\d*)?").matches(x.text)) { isi = x; ketik(x.text.trimEnd('.', ',')) } },
            Modifier.fillMaxWidth().focusRequester(fokus).onFocusChanged { if (it.isFocused) pernah = true else if (pernah) selesai() }.semantics { contentDescription = "Ketik $benda" }, singleLine = true,
            textStyle = TextStyle(color = w.teks, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, fontFamily = androidx.compose.material3.LocalTextStyle.current.fontFamily), cursorBrush = SolidColor(w.aksen),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { selesai() })
        )
    }
}
@Composable
internal fun TombolBaris(s: String, isDark: Boolean, timbul: Boolean = false, onClick: () -> Unit) = Box(Modifier.width(lebarKanan()).heightIn(min = if (timbul) 44.dp else 40.dp).then(if (timbul) Modifier.tombolTimbul(PIL, isDark, bayangan = 3.dp) else Modifier.tombolLembut(PIL, isDark)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
    val f = ukuranMuat(s, 14.5f, 12f)
    Text(s, color = if (timbul) WarnaTombol.TIMBUL else WarnaTombol.teks(isDark), fontSize = f, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.hurufTengah(f))
}

// ---------- Pertama kali dibuka ----------

private fun tugasPembuka(k: SkpKendali, hariIni: LocalDate) =
    // Awal tahun, SKP yang terbaca bisa masih milik tahun lalu
    SkpTugasUtama(if (hariIni.monthValue <= 2) "Baca SKP Anda" else "Baca SKP ${hariIni.year}", "Belum pernah dibaca", tombol = "Mulai") { k.mulai(SkpTugas.Baca()) }

@Composable
private fun SkpPembuka(k: SkpKendali, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    UrutanSetahun(remember(hariIni) { Skp.setahun(SkpTahun(LocalDate.of(hariIni.year, 1, 1), LocalDate.of(hariIni.year, 12, 31), emptyList(), 0L), hariIni) }, w, null)
    Kecil("Tahap membaca tidak mengubah SKP Anda. Ringkasannya disimpan di perangkat ini saja.", w, Modifier.fillMaxWidth().padding(top = 20.dp), rata = TextAlign.Center)
}

// ---------- Halaman utama ----------

/** Satu tugas yang ditampilkan di kepala halaman: tahun yang belum punya SKP, SKP yang masih disiapkan, atau periode pertama yang perlu dikerjakan. */
@Composable
private fun tugasUtama(k: SkpKendali, t: SkpTahun, kosong: Int?, hariIni: LocalDate): SkpTugasUtama {
    if (kosong != null) return tugasBaru(k, kosong, "$kosong", null, hariIni, hariIni, hariIni)
    Skp.disiapkan(k.tampil, t)?.let { return tugasBaru(k, t.awal.year, t.nama, it, t.awal, t.akhir, hariIni) }
    val kotak = remember(t, hariIni) { Skp.setahun(t, hariIni) }; val q = remember(t, hariIni) { Skp.pekerjaan(t, hariIni) }.firstOrNull()
    val maju = kotak.map { it.status == SkpStatus.LENGKAP }; val lengkap = "${maju.count { it }} dari ${maju.size} periode sudah lengkap"
    if (q == null) return if (maju.all { it }) SkpTugasUtama("SKP ${t.nama} Lengkap", "Semua periode sudah terisi", maju) else SkpTugasUtama("Sejauh Ini Lengkap", lengkap, maju)
    val batas = if (q.batas == LocalDate.MAX) "" else jarak(q.batas, hariIni)
    // Sebelum penutup setahun: RHK yang belum pernah diambil dituntaskan dulu, selama triwulan terakhirnya belum dinilai
    val terlewat = if (q.tahunan && q.status == SkpStatus.BELUM_ADA) remember(t, hariIni) { Skp.terlewat(t, hariIni) } else emptyList(); val ujung = kotak.lastOrNull { !it.tahunan }
    if (terlewat.isNotEmpty() && ujung?.periode?.nilai?.isBlank() == true) return SkpTugasUtama("Ambil RHK yang Terlewat", "${terlewat.size} RHK belum diambil di triwulan mana pun", maju, "Pilih RHK") { k.buatPilih = ujung.awal to ujung.akhir }
    return when (q.status) {
        SkpStatus.BELUM_ADA -> SkpTugasUtama(if (q.tahunan) "Tinggal ${namaKotak(q)}" else "Buat ${namaKotak(q)}",
            if (batas.isBlank()) lengkap else if (batas == "sudah lewat") "Belum dibuat, periodenya sudah berakhir" else "Belum dibuat, berakhir $batas", maju, "Buat Sekarang") { bukaKotak(k, t, q, hariIni) }
        SkpStatus.BELUM_TERBACA -> SkpTugasUtama("Periksa ${namaKotak(q)}", "Isinya perlu dibaca dulu", maju, "Baca Sekarang") { bukaKotak(k, t, q, hariIni) }
        // Satu langkah berikutnya saja: tanpa folder, bukti dukungnya belum bisa diisi
        else -> if (remember(t, k.folderRhk, k.folderUtama(t)) { k.folderBelumAda(t) }) SkpTugasUtama("Buat Folder Dulu", "${k.tanpaFolder(t).size} RHK belum punya folder di Drive", maju, BUAT_FOLDER) { k.siapkanFolder(t) }
        else SkpTugasUtama("Lengkapi ${namaKotak(q)}", "${q.kurang} RHK belum lengkap" + if (batas.isBlank()) "" else ", batasnya $batas", maju, "Lengkapi Sekarang") { bukaKotak(k, t, q, hariIni) }
    }
}
private const val BUAT_FOLDER = "Buat Folder"
private fun namaKotak(q: SkpKotak) = if (q.tahunan) "Tahunan (Final)" else q.nama
private fun bukaKotak(k: SkpKendali, t: SkpTahun, q: SkpKotak, hariIni: LocalDate) { when (q.status) {
    SkpStatus.BELUM_ADA -> k.buatPilih = q.awal to q.akhir
    SkpStatus.BELUM_TERBACA -> k.mulai(SkpTugas.Baca(t.awal), hariIni)
    SkpStatus.NANTI -> PortalSnack.show(if (q.tahunan) "Periode Tahunan (Final) dibuat sesudah triwulan terakhir" else "${q.nama} belum mulai")
    else -> k.periodePilih = q.awal to q.akhir
} }

@Composable
private fun SkpUtama(k: SkpKendali, t: SkpTahun, terlihat: Set<String>, isDark: Boolean, w: SkpWarna, hariIni: LocalDate, folderDiKepala: Boolean, onRincian: () -> Unit) {
    UrutanSetahun(remember(t, hariIni) { Skp.setahun(t, hariIni) }, w) { bukaKotak(k, t, it, hariIni) }

    val baru = t.periode.sumOf { p -> Skp.catatanAtasan(p).count { kunciCatatan(p, it) !in terlihat } }
    val capai = remember(t) { Skp.capaian(t) }; val terlewat = remember(t, hariIni) { Skp.terlewat(t, hariIni).size }
    if (!folderDiKepala) KartuFolder(k, t, isDark, w, Modifier.padding(top = 14.dp))
    Kartu(w, Modifier.padding(top = 14.dp), onClick = onRincian) {
        @Composable fun kabar(m: Modifier = Modifier) = Text("$baru Catatan Baru", color = w.kurang, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, modifier = m)
        Row(Modifier.heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(Icons.AutoMirrored.Outlined.ListAlt, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text("Rincian RHK", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
                Text(if (terlewat > 0) "$terlewat RHK belum diambil" else if (capai.isNotEmpty() && capai.all { it.sisa <= 0 }) "Semua target tercapai" else "Target dan Catatan", color = if (terlewat > 0) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                if (baru > 0 && hurufBesar()) kabar(Modifier.padding(top = 2.dp))
            }
            if (baru > 0 && !hurufBesar()) kabar()
            PanahKanan(w)
        }
    }

    val berikut = if (k.contoh != null) null else Skp.tahunKosong(k.data, hariIni)
    if (berikut != null) { JudulBagian("Tahun Ini", w); BarisKerja("SKP $berikut", "Belum ada di e-Kinerja", "Siapkan", isDark, w, Icons.Outlined.CalendarMonth) { k.siapkanSkp(hariIni) } }

    BarisDibaca(k, t, isDark, w, hariIni)
}

/** Target setahun tiap RHK dan yang sudah dicapai, lalu catatan atasan. [onTerlihat] dipanggil begitu catatannya benar-benar tampak di layar. */
@Composable
private fun SkpRincian(k: SkpKendali, t: SkpTahun, isDark: Boolean, w: SkpWarna, hariIni: LocalDate, onTerlihat: () -> Unit, onBuka: (SkpPeriode, SkpRhk) -> Unit) {
    val capai = remember(t) { Skp.capaian(t) }; val target = remember(t, hariIni) { Skp.targetSetahun(t, hariIni) }
    var buka by remember(t) { mutableStateOf<String?>(null) }
    val belum = remember(t) { Skp.belumDiambil(t).map { it.kunci }.toSet() }; val terlewat = remember(t, hariIni) { Skp.terlewat(t, hariIni).isNotEmpty() }
    SegarkanBukti(k, t)
    fun bukti(r: SkpRhk) = tulisBukti(k.jumlahBukti(t, r))
    fun tertutup(r: SkpRhk) = k.buktiTertutup(t, r)
    val mulai = remember(t, hariIni) { Skp.setahun(t, hariIni).filter { !it.tahunan && it.awal <= hariIni } }
    val tanpaAngka = Skp.rhkSetahun(t).filter { r -> (bukti(r).isNotBlank() || tertutup(r)) && capai.none { it.rhk.kunci == r.kunci } }
    // Jumlahnya selalu genap dengan jumlah di atasnya: yang tanpa tanggal atau di luar triwulan berjalan masuk "Lainnya"
    @Composable fun perTriwulan(r: SkpRhk) { val n = k.jumlahBukti(t, r) ?: return; if (n == 0) return
        val l = mulai.map { q -> q.nama to (k.jumlahBukti(t, r, q.awal, q.akhir) ?: 0) }; val lain = n - l.sumOf { it.second }
        (if (lain > 0) l + ("Lainnya" to lain) else l).forEachIndexed { i, (nama, x) -> Kecil("$nama: ${if (x == 0) "belum ada berkas" else "$x berkas"}", w, Modifier.padding(top = if (i == 0) 8.dp else 2.dp)) }
    }
    if (capai.isNotEmpty() || tanpaAngka.isNotEmpty()) KartuDaftar("Target Setahun", "", w, Modifier.padding(top = 4.dp)) { capai.forEach { x ->
        val terbuka = buka == x.rhk.kunci; val rencana = target?.isi?.firstOrNull { it.rhk.kunci == x.rhk.kunci }; val untuk = target?.untuk
        // Target triwulan yang jumlahnya tidak sama dengan target setahun tetap diberitahukan
        val beda = if (rencana == null || untuk != null) "" else if (rencana.sisa > 0) ", target triwulan kurang ${Skp.rapi(rencana.sisa)}" else ", target triwulan lebih ${Skp.rapi(-rencana.sisa)}"
        KotakRhk(w) {
            BarisRhk(k, x.rhk, w, { buka = if (terbuka) null else x.rhk.kunci }, if (terbuka) "Tutup rincian" else "Lihat rincian", if (x.rhk.kunci in belum) "Belum diambil, setahun ${Skp.rapi(x.setahun)}" else "Sudah ${Skp.rapi(x.sudah)} dari ${Skp.rapi(x.setahun)}$beda", awas = if (x.rhk.kunci in belum) terlewat else beda.isNotBlank(), bukti = bukti(x.rhk), tertutup = tertutup(x.rhk), kaki = if (!terbuka) null else ({ Column(Modifier.padding(start = SESUDAH_IKON, bottom = 12.dp)) {
                Kecil(x.rhk.rhk, w)
                if (rencana != null && untuk != null) Kecil("Target untuk ${untuk.nama}: ${Skp.rapi(rencana.sisa)}", w, Modifier.padding(top = 4.dp), warna = w.kurang)
                perTriwulan(x.rhk)
            } })) {
                Text(if (x.sisa <= 0) "Tercapai" else "Sisa ${Skp.rapi(x.sisa)}", color = if (x.sisa <= 0) w.baik else w.kurang, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
        tanpaAngka.forEach { r -> val terbuka = buka == r.kunci; KotakRhk(w) {
            BarisRhk(k, r, w, { buka = if (terbuka) null else r.kunci }, if (terbuka) "Tutup rincian" else "Lihat rincian", bukti = bukti(r), tertutup = tertutup(r),
                kaki = if (!terbuka) null else ({ Column(Modifier.padding(start = SESUDAH_IKON, bottom = 12.dp)) { Kecil(r.rhk, w); perTriwulan(r) } }))
        } }
    }
    JudulBagian("Catatan Atasan", w, if (capai.isEmpty() && tanpaAngka.isEmpty()) 4.dp else 24.dp)
    if (t.periode.all { Skp.catatanAtasan(it).isEmpty() }) Kecil("Belum ada catatan dari atasan.", w)
    else Column(Modifier.onGloballyPositioned { if (!it.boundsInRoot().isEmpty) onTerlihat() }) { IsiCatatan(k, t.periode, isDark, w, 0.dp, onBuka) }
}

@Composable
private fun BarisDibaca(k: SkpKendali, t: SkpTahun, isDark: Boolean, w: SkpWarna, hariIni: LocalDate, semua: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Kecil("Dibaca ${kapanDibaca(t, hariIni)}", w, Modifier.weight(1f).padding(end = 12.dp))
        TombolPerbarui(isDark) { k.mulai(if (semua) SkpTugas.Baca() else SkpTugas.Baca(t.awal), hariIni) }
    }
}

/** Membaca ulang e-Kinerja. Rupanya sama di mana pun muncul. */
@Composable
private fun TombolPerbarui(isDark: Boolean, onClick: () -> Unit) = TombolTimbul(onClick, isDark, Modifier.setinggi(44.dp), isi = PaddingValues(start = 14.dp, end = 18.dp, top = 10.dp, bottom = 10.dp)) {
    Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); TeksTombol("Perbarui")
}

private fun kapanDibaca(t: SkpTahun, hariIni: LocalDate): String {
    val z = Instant.ofEpochMilli(t.dibaca).atZone(ZoneId.systemDefault())
    return (if (z.toLocalDate() == hariIni) "hari ini" else Skp.tanggal(z.toLocalDate())) + ", %02d.%02d".format(z.hour, z.minute)
}

@Composable
private fun BarisKerja(judul: String, ket: String, tombol: String, isDark: Boolean, w: SkpWarna, ikon: ImageVector = Icons.Outlined.ChatBubbleOutline, onClick: () -> Unit) {
    Kartu(w, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(ikon, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(judul, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); if (ket.isNotBlank()) Text(ket.replaceFirstChar { it.uppercase() }, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
            }
            if (!hurufBesar()) TombolBaris(tombol, isDark, onClick = onClick)
        }
        if (hurufBesar()) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.CenterEnd) { TombolBaris(tombol, isDark, onClick = onClick) }
    }
}

private fun ketStatus(q: SkpKotak) = when (q.status) { SkpStatus.LENGKAP -> "Lengkap"; SkpStatus.KURANG -> "Kurang ${q.kurang}"; SkpStatus.BELUM_TERBACA -> "Baca"; SkpStatus.BELUM_ADA -> "Buat"; SkpStatus.NANTI -> "Nanti" }
private fun warnaStatus(q: SkpKotak, w: SkpWarna) = when (q.status) { SkpStatus.LENGKAP -> w.baik; SkpStatus.KURANG -> w.kurang; SkpStatus.NANTI -> w.redup; else -> w.kurang }

/** Lingkaran dengan busur sepanjang bagian yang sudah beres. */
@Composable
private fun CincinMaju(bagian: Float, warna: Color, w: SkpWarna, ukuran: Dp, isi: @Composable () -> Unit) =
    Box(Modifier.size(ukuran).drawBehind {
        val t = 3.dp.toPx(); val u = Size(size.width - t, size.height - t); val o = Offset(t / 2, t / 2)
        drawArc(w.garis, 0f, 360f, false, o, u, style = Stroke(t))
        if (bagian > 0f) drawArc(warna, -90f, 360f * bagian, false, o, u, style = Stroke(t, cap = StrokeCap.Round))
    }.clearAndSetSemantics {}, contentAlignment = Alignment.Center) { isi() }
/** Angka di dalam lingkaran; ukurannya tetap walau hurufnya diperbesar, supaya muat. */
@Composable
private fun AngkaCincin(s: String, warna: Color) = (14f / androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)).let { f -> Text(s, color = warna, fontSize = f.sp, lineHeight = (f * 1.2f).sp, fontWeight = FontWeight.Medium, maxLines = 1) }

/** Penanda satu periode di [UrutanSetahun]: berwarna penuh bila lengkap, jingga bila perlu dikerjakan, abu-abu bila belum waktunya. */
@Composable
private fun PenandaPeriode(q: SkpKotak, w: SkpWarna) {
    val lengkap = q.status == SkpStatus.LENGKAP; val nanti = q.status == SkpStatus.NANTI
    Box(Modifier.size(32.dp).background(if (lengkap) w.baik else if (nanti) w.netralBg else w.kurangBg, CircleShape), contentAlignment = Alignment.Center) {
        val ikon = when (q.status) {
            SkpStatus.LENGKAP -> Icons.Outlined.Check
            SkpStatus.KURANG -> Icons.Outlined.PriorityHigh
            SkpStatus.BELUM_TERBACA -> Icons.Outlined.Refresh
            SkpStatus.BELUM_ADA -> if (q.tahunan) Icons.Outlined.OutlinedFlag else Icons.Outlined.Add
            SkpStatus.NANTI -> if (q.tahunan) Icons.Outlined.OutlinedFlag else Icons.Outlined.MoreHoriz
        }
        Icon(ikon, null, tint = if (lengkap) (if (w.gelap) w.latar else Color.White) else warnaStatus(q, w), modifier = Modifier.size(20.dp))
    }
}

/** Periode yang belum pernah dibaca: lingkaran putus-putus seukuran [PenandaPeriode]. */
@Composable
private fun PenandaKosong(w: SkpWarna) {
    val garis = if (w.gelap) Color(0xFF5C7285) else Color(0xFFA9BCC8)
    Box(Modifier.size(32.dp).background(w.kartu, CircleShape).drawBehind {
        val t = 1.4.dp.toPx(); val r = (size.minDimension - t) / 2; val ruas = (2 * Math.PI * r / 36).toFloat()
        drawCircle(garis, r, style = androidx.compose.ui.graphics.drawscope.Stroke(t, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(ruas, ruas))))
    })
}

/** Perjalanan setahun dari atas ke bawah: tiap periode satu baris yang bersambung, ditutup periode tahunan. [buka] null: belum pernah dibaca, lingkarannya masih kosong. */
@Composable
private fun UrutanSetahun(kotak: List<SkpKotak>, w: SkpWarna, buka: ((SkpKotak) -> Unit)?) {
    val sempit = hurufBesar()
    kotak.forEachIndexed { i, q ->
        val bulan = if (q.tahunan) "Penutup setahun" else "${Skp.bulan(q.awal)} sampai ${Skp.bulan(q.akhir)}".takeIf { it != q.nama && q.nama != Skp.bulan(q.awal) }.orEmpty()
        Row(
            Modifier.fillMaxWidth().then(if (buka == null) Modifier else Modifier.bidangBaris().clickable(role = Role.Button, onClickLabel = "Buka ${q.nama}") { buka(q) }.padding(horizontal = 10.dp)).drawBehind {
                val x = 16.dp.toPx(); val c = size.height / 2; val jari = 16.dp.toPx(); val t = 2.dp.toPx()
                fun warna(sesudah: SkpKotak?) = if (sesudah?.status == SkpStatus.LENGKAP) w.baik.copy(alpha = 0.45f) else w.garis
                if (i > 0) drawLine(warna(kotak[i - 1]), Offset(x, 0f), Offset(x, c - jari), t)
                if (i < kotak.lastIndex) drawLine(warna(q), Offset(x, c + jari), Offset(x, size.height), t)
            }.heightIn(min = 60.dp).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (buka == null) PenandaKosong(w) else PenandaPeriode(q, w)
            @Composable fun status() = Text(ketStatus(q), color = warnaStatus(q, w), fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(namaKotak(q), color = w.teks, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                if (bulan.isNotBlank()) Text(bulan, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                if (sempit && buka != null) status()
            }
            if (buka != null) {
                if (!sempit) { status(); Spacer(Modifier.width(12.dp)) }
                PanahKanan(w)
            }
        }
    }
}

@Composable
internal fun PilihanFolder(judul: String, ket: String, dipilih: Boolean, isDark: Boolean, w: SkpWarna, gambar: @Composable (Modifier) -> Unit = {}, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().bidangBaris(8.dp, 12.dp).selectable(dipilih, role = Role.RadioButton, onClick = onClick).padding(horizontal = 8.dp).heightIn(min = 52.dp).padding(vertical = 6.dp)) {
        // Bulatannya setinggi baris judul, bukan di tengah seluruh tulisannya
        Box(Modifier.width(22.dp).height(with(androidx.compose.ui.platform.LocalDensity.current) { 20.sp.toDp() }), contentAlignment = Alignment.Center) { Box(Modifier.requiredSize(22.dp).border(if (dipilih) 7.dp else 1.4.dp, if (dipilih) WarnaTombol.aksen(isDark) else if (isDark) Color(0xFF6B8092) else Color(0xFF8FA9B8), CircleShape)) }
        Column(Modifier.padding(start = 12.dp)) { Text(judul, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Kecil(ket, w); gambar(Modifier.padding(top = 8.dp)) }
    }
}

// ---------- Periksa satu periode, lalu isi sekaligus ----------

/** Isian awal seluruh RHK satu periode; dihitung sekali, bukan tiap ketukan. */
@Composable
private fun isianAwal(k: SkpKendali, t: SkpTahun, p: SkpPeriode): Map<SkpRhk, SkpIsian> = remember(t, p, k.folderPilihan, k.folderTegas, k.folderRhk) { p.rhk.orEmpty().associateWith { k.isianAwal(t, p, it) } }
private fun kunciDraf(p: SkpPeriode, r: SkpRhk) = Triple(p.awal, p.akhir, r)
/** Isian RHK ini: draf pengguna bila ada, atau isian awal. */
private fun isian(k: SkpKendali, awal: Map<SkpRhk, SkpIsian>, p: SkpPeriode, r: SkpRhk): Pair<SkpIsian, SkpIsian> { val a = awal.getValue(r); return a to (k.draf[kunciDraf(p, r)] ?: a) }
private fun ubah(k: SkpKendali, p: SkpPeriode, r: SkpRhk, i: SkpIsian) { k.draf[kunciDraf(p, r)] = i }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkpPeriksa(k: SkpKendali, t: SkpTahun, p: SkpPeriode, tetap: Boolean, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val hasil = remember(p, t, tetap) { Skp.periksa(p, t.periode, tetap) }; val semuaAwal = isianAwal(k, t, p)
    val kurang = hasil.filter { it.kurang.isNotEmpty() }; val cukup = hasil.filter { it.cukup }; val lengkap = hasil - kurang.toSet() - cukup.toSet(); val final = tahunan(p.awal, p.akhir)
    var semua by remember { mutableStateOf(kurang.isEmpty()) }
    // Yang sudah lengkap hanya ikut diisikan bila pengguna mengubahnya
    fun diubah(r: SkpRhk) = k.draf[kunciDraf(p, r)] != null && isian(k, semuaAwal, p, r).let { (a, i) -> siap(p, r, a, i) }
    val prefs = LocalContext.current.getSharedPreferences("skp", Context.MODE_PRIVATE)
    SegarkanBukti(k, t, kurang.map { isian(k, semuaAwal, p, it.rhk).second.url }.filter { it.isNotBlank() }.distinct())
    // Semuanya tanpa tombol: cukup dikatakan sekali di atas
    val semuaTanpa = kurang.size > 1 && kurang.all { kendali(k, t, p, it.rhk, isian(k, semuaAwal, p, it.rhk).second) == Kendali.TOMBOL }
    val info = listOfNotNull(
        if (semuaTanpa) "e-Kinerja tidak menampilkan tombol isian di periode ini. Periksa Rencana Aksi-nya, lalu ketuk Perbarui di halaman depan SKP." else
        if (kurang.any { isian(k, semuaAwal, p, it.rhk).let { (a, i) -> a.tautanLama && a.url == i.url } }) (if (final) "Pastikan foldernya di Drive memuat berkas setahun." else "Folder yang terpasang sama dengan periode sebelumnya. Pastikan berkas ${p.nama} sudah dimasukkan.") else null,
        if (!tetap && !final && !semuaTanpa && kurang.any { kendali(k, t, p, it.rhk, isian(k, semuaAwal, p, it.rhk).second) == Kendali.FOLDER }) "Foldernya berbeda tiap triwulan, jadi pilih folder untuk ${p.nama}." else null,
        // Hilang sesudah pengguna pernah membuka satu RHK
        if (kurang.isNotEmpty() && !semuaTanpa && !prefs.getBoolean(TAHU_KETUK, false)) "Ketuk nama RHK untuk mengubah tautannya." else null,
        if (!final && tetap && kurang.any { k.jumlahBukti(t, it.rhk, p.awal, p.akhir, isian(k, semuaAwal, p, it.rhk).second.url) != null }) "Berkas ${p.nama} di Drive dikenali dari tanggal di namanya, atau dari tanggal unggahnya." else null,
        if (p.nilai.isNotBlank()) "Sudah dinilai ${p.nilai}, jadi perubahan mungkin tidak bisa disimpan lagi." else null
    )
    if (hasil.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        p.batas?.let { z -> jarak(z, hariIni).let { j -> Pil(Icons.Outlined.Schedule, j.replaceFirstChar(Char::uppercase), w.kurang, w.kurangBg, "Batas $j") } }
        val beres = hasil.size - kurang.size
        if (kurang.isEmpty()) Pil(Icons.Outlined.Check, "Semua lengkap", w.baik, w.baikBg) else if (beres > 0) Pil(Icons.Outlined.Check, "$beres dari ${hasil.size} lengkap", w.baik, w.baikBg)
    }
    // Folder lama sengaja tidak dipasang karena biasa berganti: tanyakan sekali kebiasaannya
    val berganti = remember(t, p) { kurang.count { Skp.folderBerganti(t, p, it.rhk) } }
    if (tetap && !k.folderTegas && !final && berganti > 0 && berganti * 2 >= kurang.size) Kartu(w, Modifier.padding(top = 14.dp), w.sorotBg, w.sorotGaris, PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp)) {
        Text(if (k.folderPilihan == true) "Folder Anda berganti tiap triwulan, padahal pilihannya $FOLDER_SETAHUN." else "Folder Anda sepertinya berganti tiap triwulan.", color = w.teks, fontSize = 14.sp, lineHeight = 20.sp)
        FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeksKetuk("Tiap Triwulan", w, timbul = true) { k.aturFolder(false, false) }
            TeksKetuk("Tetap Sama", w) { k.aturFolder(true, true) }
        }
    }
    if (info.isNotEmpty()) Kecil(info.joinToString(" "), w, Modifier.padding(top = 10.dp))
    Spacer(Modifier.height(16.dp))
    // Periode tahunan: jumlah dari realisasi yang sudah pengguna nyatakan di tiap triwulan
    if (final) {
        val bisa = kurang.map { it.rhk }.mapNotNull { r ->
            val a = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) } ?: return@mapNotNull null; val i = isian(k, semuaAwal, p, r).second
            if (!i.realisasi[a.aspek].isNullOrBlank()) null else Skp.jumlahSetahun(t, r, a.aspek)?.let { Triple(r, i, i.realisasi + (a.aspek to it)) }
        }
        if (bisa.size > 1) TombolTimbul({ bisa.forEach { (r, i, x) -> ubah(k, p, r, i.copy(realisasi = x)) } }, isDark, Modifier.fillMaxWidth().padding(bottom = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Pakai Jumlah Triwulan untuk ${bisa.size} RHK") }
    }
    if (kurang.any { it.rhk.aksi.isBlank() && it.rhk.adaAksi } && !final)
        TombolTimbul({ k.buatPilih = p.awal to p.akhir }, isDark, Modifier.fillMaxWidth().padding(bottom = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Isi Rencana Aksi Dulu") }
    val tanpaFolder = kurang.count { kendali(k, t, p, it.rhk, isian(k, semuaAwal, p, it.rhk).second) == Kendali.FOLDER }
    // SKP baru yang belum satu pun RHK-nya punya folder: dibuatkan. Selain itu, dicocokkan dengan folder yang sudah ada
    val belumAda = remember(t, k.folderRhk, k.folderUtama(t)) { k.folderBelumAda(t) }
    if (belumAda && tanpaFolder > 0)
        TombolTimbul({ k.siapkanFolder(t) }, isDark, Modifier.fillMaxWidth().padding(bottom = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Buat Folder di Drive") }
    else if (tanpaFolder > 1 && k.contoh == null && k.folderUtama(t).isNotBlank())
        TombolTimbul({ k.bukaCocok(t) }, isDark, Modifier.fillMaxWidth().padding(bottom = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Cocokkan Folder untuk $tanpaFolder RHK") }
    if (hasil.isEmpty()) Kecil("Belum ada RHK yang terbaca.", w, Modifier.fillMaxWidth().padding(vertical = 30.dp), rata = TextAlign.Center)
    if (kurang.isNotEmpty()) {
        val satuan = remember(t, p, kurang) { kurang.mapNotNull { h -> Skp.usulKuantitas(t, p, h.rhk)?.let(::satuan) }.distinct().singleOrNull().orEmpty() }
        val adaJumlah = kurang.any { h -> kendali(k, t, p, h.rhk, isian(k, semuaAwal, p, h.rhk).second) in setOf(Kendali.PAKAI, Kendali.JUMLAH) }
        KartuDaftar("RHK", if (adaJumlah) "Jumlah ${satuan.replaceFirstChar(Char::uppercase)}".trim() else "", w, Modifier.padding(bottom = 10.dp)) { kurang.forEach { h -> BarisIsi(k, t, p, h.rhk, isian(k, semuaAwal, p, h.rhk), isDark, w, semuaTanpa) } }
    }
    if (lengkap.isNotEmpty()) {
        Lipatan(if (kurang.isEmpty() && cukup.isEmpty()) "Semua ${lengkap.size} RHK sudah lengkap" else "${lengkap.size} RHK sudah lengkap", semua, w) { semua = !semua }
        if (semua) KartuDaftar("", "", w, Modifier.padding(bottom = 10.dp)) { lengkap.forEach { h ->
            // Yang meragukan didahulukan; selebihnya cukup hasilnya
            KotakRhk(w) {
                BarisRhk(k, h.rhk, w, { k.rhkPilih = h.rhk.no to h.rhk.rhk }, "Ubah ${k.sebut(h.rhk)}", h.periksa.joinToString(". ").ifBlank { h.rhk.aspek.map { it.realisasi }.filter { it.isNotBlank() }.joinToString(", ") }, h.periksa.isNotEmpty(), turun = false, siap = diubah(h.rhk)) { PanahKanan(w) }
            }
        } }
    }
    if (cukup.isNotEmpty()) {
        var lihat by remember { mutableStateOf(false) }
        Lipatan("${cukup.size} RHK sudah memenuhi target setahun", lihat, w) { lihat = !lihat }
        if (lihat) {
            Kecil("Tidak perlu diisi di ${p.nama}. Ketuk namanya kalau tetap ingin mengisi.", w, Modifier.padding(bottom = 8.dp))
            KartuDaftar("", "", w, Modifier.padding(bottom = 10.dp)) { cukup.forEach { h ->
                KotakRhk(w) {
                    BarisRhk(k, h.rhk, w, { k.rhkPilih = h.rhk.no to h.rhk.rhk }, "Buka ${k.sebut(h.rhk)}", tinggi = 56.dp, turun = false, siap = diubah(h.rhk)) { PanahKanan(w) }
                }
            } }
        }
    }
    if (kurang.none { it.rhk.aksi.isBlank() && it.rhk.adaAksi }) AmbilRhkLain(k, t, p, isDark)
}

/** RHK di SKP yang belum ada di periode ini tetap bisa diambil, selama periodenya belum dinilai. */
@Composable
private fun AmbilRhkLain(k: SkpKendali, t: SkpTahun, p: SkpPeriode, isDark: Boolean) {
    val n = remember(t, p) { if (p.nilai.isBlank()) Skp.bisaDiambil(t, p).size else 0 }
    if (n > 0) TombolDatar({ k.buatPilih = p.awal to p.akhir }, isDark, Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Ambil $n RHK Lain") }
}

/** Baris ringkas yang bisa dibuka, untuk RHK yang tidak perlu dikerjakan. */
@Composable
private fun Lipatan(teks: String, buka: Boolean, w: SkpWarna, onClick: () -> Unit) = Kartu(w, Modifier.padding(bottom = 10.dp), dalam = PaddingValues(horizontal = 14.dp, vertical = 8.dp), onClick = onClick) {
    Row(Modifier.heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(Icons.Outlined.Check, w.baik, w.gelap)
        Text(teks, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        Icon(if (buka) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (buka) "Tutup" else "Lihat", tint = w.redup, modifier = Modifier.size(22.dp))
    }
}

private fun satuan(s: String) = s.replace(Regex("^[\\d.,\\s]+"), "").trim()

/** Yang tampil di kanan satu RHK di halaman isi, dari yang harus dibereskan lebih dulu. */
private enum class Kendali { AKSI, TOMBOL, FOLDER, LENGKAPI, PAKAI, ISI, JUMLAH }
private fun lainKosong(r: SkpRhk, i: SkpIsian) = r.aspek.filter { !it.aspek.equals("Kuantitas", true) && i.realisasi[it.aspek].isNullOrBlank() }.map { it.aspek.ifBlank { "Realisasi" } }
/** Nama atau sumber data yang terhapus; tanpa itu formulirnya tidak bisa disimpan. */
private fun namaKosong(p: SkpPeriode, r: SkpRhk, i: SkpIsian) = Skp.menunggu(p, r, i).filter { it == "Nama Bukti Dukung" || it == "Sumber Data" }
private fun tanpaTautan(r: SkpRhk, i: SkpIsian) = i.url.isBlank() && r.aspek.any { it.bukti.isEmpty() }
private fun kendali(k: SkpKendali, t: SkpTahun, p: SkpPeriode, r: SkpRhk, i: SkpIsian): Kendali {
    val final = tahunan(p.awal, p.akhir); val kuant = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }
    return when {
        r.adaAksi && r.aksi.isBlank() && !final -> Kendali.AKSI
        k.tanpaTombol(p, r) -> Kendali.TOMBOL
        tanpaTautan(r, i) -> Kendali.FOLDER
        lainKosong(r, i).isNotEmpty() || namaKosong(p, r, i).isNotEmpty() -> Kendali.LENGKAPI
        kuant == null -> Kendali.ISI
        !i.realisasi[kuant.aspek].isNullOrBlank() -> Kendali.JUMLAH
        Skp.usul(t, p, r, kuant) != null -> Kendali.PAKAI
        else -> Kendali.ISI
    }
}

/** Satu RHK yang belum lengkap. Keterangannya hanya yang perlu diperhatikan; rinciannya di halaman RHK, dibuka dengan mengetuk namanya. */
@Composable
private fun BarisIsi(k: SkpKendali, t: SkpTahun, p: SkpPeriode, r: SkpRhk, isian: Pair<SkpIsian, SkpIsian>, isDark: Boolean, w: SkpWarna, semuaTanpa: Boolean = false) {
    val (awal, i) = isian; val context = LocalContext.current
    val final = tahunan(p.awal, p.akhir); val target = remember(p, r) { Skp.targetPeriode(p, r) }; val kuant = r.aspek.firstOrNull { it.aspek.equals("Kuantitas", true) }
    val v = kuant?.let { i.realisasi[it.aspek] }.orEmpty()
    val jumlah = remember(t, p, r) { if (final && kuant != null) Skp.jumlahSetahun(t, r, kuant.aspek) else null }
    val usul = remember(t, p, r) { if (kuant == null) null else if (final) jumlah else Skp.usulKuantitas(t, p, r) }
    val catatan = remember(p, r) { Skp.catatanAtasan(p).firstOrNull { it.first == r }?.second }
    val kendali = kendali(k, t, p, r, i); val tanpaAksi = kendali == Kendali.AKSI
    val lainKosong = lainKosong(r, i) + namaKosong(p, r, i)
    val belum = r.aspek.filter { it.bukti.isEmpty() || it.realisasi.isBlank() }.map { it.aspek }
    fun bukaRhk() { if (tanpaAksi) k.buatPilih = p.awal to p.akhir else k.rhkPilih = r.no to r.rhk }
    fun pakai(s: String) = ubah(k, p, r, i.copy(realisasi = i.realisasi + (kuant!!.aspek to s)))
    // Periode tahunan: jumlah yang akan diisikan masih di bawah target setahun. Hanya pemberitahuan, tetap boleh diisi
    val kurangTarget = if (!final || target == null) null else (Skp.angka(v) ?: jumlah?.let(Skp::angka))?.let { target - it }?.takeIf { it > 0 }
    val (ket, awas) = when {
        tanpaAksi -> "Rencana Aksi belum ada" to true
        kendali == Kendali.TOMBOL && !semuaTanpa -> "Tombol isiannya tidak ada di e-Kinerja" to true
        lainKosong.isNotEmpty() -> "${Skp.gabung(lainKosong)} belum diisi" to true
        final && jumlah == null && v.isBlank() -> "Ada triwulan yang jumlahnya masih kosong" to true
        kurangTarget != null -> "Kurang ${Skp.rapi(kurangTarget)} dari ${Skp.rapi(target!!)}" to true
        belum.isNotEmpty() && kuant != null && kuant.aspek !in belum && kuant.realisasi.trim() == v.trim() && (target == null || (Skp.angka(v) ?: 0.0) >= target) -> "Tinggal ${Skp.gabung(belum)}" to false
        else -> listOfNotNull(target?.let { "Target ${Skp.rapi(it)}" } ?: r.target.takeIf { it.isNotEmpty() }?.let { "Target " + it.joinToString(" dan ") }, if (kuant != null && kuant.realisasi.isNotBlank() && kuant.realisasi.trim() != v.trim()) "sebelumnya ${kuant.realisasi}" else null).joinToString(", ").replaceFirstChar(Char::uppercase) to false
    }
    KotakRhk(w) {
        BarisRhk(k, r, w, ::bukaRhk, if (tanpaAksi) "Isi Rencana Aksi" else "Buka ${k.sebut(r)}", ket, awas, siap = kendali != Kendali.TOMBOL && siap(p, r, awal, i), bukti = tulisBukti(k.jumlahBukti(t, r, p.awal, p.akhir, i.url), if (final) "setahun" else p.nama), tertutup = k.buktiTertutup(t, r, i.url),
            kaki = catatan?.let { c -> { Text("Catatan Atasan: $c", color = w.kurang, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = SESUDAH_IKON, end = 4.dp, bottom = 12.dp)) } }) {
            val a = Skp.angka(v)
            when (kendali) {
                Kendali.AKSI, Kendali.ISI -> TombolBaris("Isi", isDark, onClick = ::bukaRhk)
                Kendali.TOMBOL -> TombolBaris("Coba Lagi", isDark) { k.cobaTombol(p, r) }
                Kendali.FOLDER -> TombolBaris("Pilih Folder", isDark) { k.pilihFolder(context, SkpKendali.Tujuan.Rhk(p.awal to p.akhir, r.no, r.rhk, r.ulang)) }
                Kendali.LENGKAPI -> TombolBaris("Lengkapi", isDark, onClick = ::bukaRhk)
                Kendali.PAKAI -> TombolBaris("Pakai ${Skp.angka(usul!!)?.let(Skp::rapi)}", isDark) { pakai(usul) }
                Kendali.JUMLAH -> if (a != null) Penghitung(Skp.rapi(a), "jumlah", isDark, w, { pakai(Skp.gantiAngka(v, it)) }) { pakai(Skp.ubahAngka(v, it)) }
                else Text(v, color = w.teks, fontSize = 14.5.sp, textAlign = TextAlign.Center, modifier = Modifier.width(lebarKanan()))
            }
        }
    }
}

/** Tidak ada lagi yang ditunggu, dan memang ada yang akan diisikan. */
private fun siap(p: SkpPeriode, r: SkpRhk, awal: SkpIsian, i: SkpIsian) = Skp.menunggu(p, r, i).isEmpty() && Skp.langkah(r, awal, i).isNotEmpty()

/** Semua RHK yang sudah siap diisikan berurutan; yang masih menunggu sesuatu disebutkan. */
@Composable
private fun BilahIsi(k: SkpKendali, t: SkpTahun, p: SkpPeriode, tetap: Boolean, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val kurang = remember(p, t, tetap) { Skp.periksa(p, t.periode, tetap).filter { it.kurang.isNotEmpty() }.map { it.rhk }.toSet() }
    val semuaAwal = isianAwal(k, t, p)
    val siap = mutableListOf<Pair<SkpRhk, List<SkpLangkah>>>(); val tunggu = mutableListOf<Pair<String, List<String>>>(); var tanpa = 0
    p.rhk.orEmpty().forEach { r ->
        val (awal, i) = isian(k, semuaAwal, p, r); val l = Skp.langkah(r, awal, i)
        // RHK yang sudah lengkap hanya ikut bila isiannya memang diubah pengguna
        if (r !in kurang && (k.draf[kunciDraf(p, r)] == null || l.isEmpty())) return@forEach
        val m = Skp.menunggu(p, r, i)
        if (k.tanpaTombol(p, r) && kendali(k, t, p, r, i) == Kendali.TOMBOL) tanpa++ else if (m.isNotEmpty()) tunggu += k.nama(r) to m else if (l.isNotEmpty()) siap += r to l
    }
    if (siap.isEmpty() && tunggu.isEmpty() && tanpa == 0) { Spacer(Modifier.navigationBarsPadding()); return }
    val n = siap.sumOf { it.second.size }
    BilahBawah(w) {
        AksiBawah(k, siap.isNotEmpty(), isDark, w) {
        TombolTimbul({ k.mulai(SkpTugas.Isi(t.awal, t.akhir, p.awal, p.akhir, siap.flatMap { it.second }), hariIni) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = siap.isNotEmpty(), isi = ISI_TOMBOL) {
            TeksTombol(if (siap.isEmpty()) "Belum Ada yang Siap" else if (siap.size == 1) "Isi 1 RHK" else "Isi ${siap.size} RHK Sekaligus", timbul = siap.isNotEmpty())
        }
        }
        val s = listOfNotNull(if (n > 0) if (k.okOtomatis) "$n formulir, OK ditekan otomatis." else "$n formulir, Anda tinggal menekan OK." else null, if (tanpa > 0) "$tanpa RHK tanpa tombol tidak diikutkan." else null)
        KetBawah(s.joinToString(" "), Skp.kalimatMenunggu(tunggu), w, tetap = true)
    }
}

/** Selesai, atau langsung ke RHK berikutnya yang belum lengkap, menurut urutan di daftar. */
@Composable
private fun BilahUbah(k: SkpKendali, t: SkpTahun, p: SkpPeriode, r: SkpRhk, tetap: Boolean, isDark: Boolean, w: SkpWarna) {
    val semuaAwal = isianAwal(k, t, p)
    val urut = remember(p, t, tetap) { Skp.periksa(p, t.periode, tetap).filter { it.kurang.isNotEmpty() }.map { it.rhk } }
    val lanjut = if (r !in urut) null else urut.drop(urut.indexOf(r) + 1).firstOrNull { x -> kendali(k, t, p, x, isian(k, semuaAwal, p, x).second) !in setOf(Kendali.AKSI, Kendali.TOMBOL) }
    val tutup = { k.rhkPilih = null }
    BilahBawah(w) {
        if (lanjut == null) TombolTimbul(tutup, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) }
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TombolDatar(tutup, isDark, Modifier.weight(1f).setinggi(50.dp), isi = PaddingValues(horizontal = 6.dp, vertical = 10.dp)) { TeksTombol("Selesai") }
            TombolTimbul({ k.rhkPilih = lanjut.no to lanjut.rhk }, isDark, Modifier.weight(if (hurufBesar()) 1.4f else 1.75f).setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                TeksTombol(if (hurufBesar()) "Berikutnya" else "RHK Berikutnya", timbul = true)
                if (!hurufBesar()) Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, modifier = Modifier.padding(start = 8.dp).size(20.dp))
            }
        }
    }
}

// ---------- Folder dari Drive ----------

/** RHK lain yang triwulan lalu memakai folder yang sama, ditawari folder barunya. */
private class TawaranFolder(val url: String, val dari: SkpRhk, val periodeLalu: String, val periode: SkpPeriode, val lain: List<SkpRhk>)

/** Memasang folder yang dipilih di Drive, dari tombolnya atau dari tautan yang disalin, begitu pengguna kembali ke Penagaya. */
@Composable
private fun PengambilFolder(k: SkpKendali, isDark: Boolean, w: SkpWarna) {
    val context = LocalContext.current; val siklus = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("skp", Context.MODE_PRIVATE) }
    var kosong by remember { mutableStateOf<SkpKendali.Tujuan?>(null) }; var tawaran by remember { mutableStateOf<TawaranFolder?>(null) }
    fun pasang(h: PilihDrive.Hasil) {
        val g = k.tujuan ?: return; k.tujuan = null; k.catatNama(h)
        when (g) {
            is SkpKendali.Tujuan.Utama -> { k.aturFolderUtama(h.url, g.tahun); k.bukaFolder = true }
            is SkpKendali.Tujuan.Rhk -> {
                val (t, p) = k.tampil.tahun.firstNotNullOfOrNull { t -> t.periode.firstOrNull { it.awal to it.akhir == g.periode }?.let { t to it } } ?: return
                val r = p.rhk?.firstOrNull { it.no == g.no && it.rhk == g.rhk } ?: return
                fun kini(x: SkpRhk) = k.draf[kunciDraf(p, x)] ?: k.isianAwal(t, p, x)
                ubah(k, p, r, kini(r).copy(url = h.url))
                val lain = Skp.sefolder(t, p, r).filter { tanpaTautan(it, kini(it)) }
                if (lain.isEmpty()) PortalSnack.show("Folder ${h.nama} terpasang di ${k.sebut(r)}".replace("  ", " "))
                else tawaran = TawaranFolder(h.url, r, Skp.folderTerakhir(t, p, r)?.first?.nama.orEmpty(), p, lain)
            }
        }
    }
    val hasil = PilihDrive.hasil
    LaunchedEffect(hasil) { if (hasil != null && k.tujuan != null) { PilihDrive.hasil = null; pasang(hasil) } }
    androidx.compose.runtime.DisposableEffect(siklus) {
        val tangan = android.os.Handler(android.os.Looper.getMainLooper())
        val o = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) tangan.removeCallbacksAndMessages(null)
            // Papan klip baru boleh dibaca sesudah jendelanya aktif lagi
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME && k.tujuan != null) tangan.postDelayed({
                val g = k.tujuan
                if (g != null && PilihDrive.hasil == null) PilihDrive.papanKlip(context, k.tujuanSejak)?.let(::pasang) ?: run {
                    k.tujuan = null
                    // Cara lainnya cukup dijelaskan sekali; sesudah itu, batal memilih bukan kegagalan
                    if (prefs.getBoolean(TAHU_DRIVE, false)) PortalSnack.show("Belum ada folder yang dipilih") else { prefs.edit().putBoolean(TAHU_DRIVE, true).apply(); kosong = g }
                }
            }, 700)
        }
        siklus.lifecycle.addObserver(o); onDispose { tangan.removeCallbacksAndMessages(null); siklus.lifecycle.removeObserver(o) }
    }
    kosong?.let { g ->
        Lembar("Belum Ada Folder yang Dipilih", isDark, w, { kosong = null }, utama = "Buka Aplikasi Drive", utamaHapus = false, onUtama = { kosong = null; k.pilihFolder(context, g, aplikasi = true) }) {
            Kecil("Bisa juga lewat aplikasi Drive:", w, Modifier.padding(top = 10.dp))
            Butir("Ketuk titik tiga di foldernya, lalu Salin link", w, w.aksen)
            Butir("Kembali ke Penagaya, tautannya terisi sendiri", w, w.aksen)
        }
    }
    tawaran?.let { x ->
        Lembar("Pakai Juga untuk RHK Lain?", isDark, w, { tawaran = null }, tutup = "Tidak", utama = "Pakai Juga", utamaHapus = false, onUtama = {
            val t = k.tampil.tahun.firstOrNull { x.periode in it.periode }
            if (t != null) x.lain.forEach { r -> ubah(k, x.periode, r, (k.draf[kunciDraf(x.periode, r)] ?: k.isianAwal(t, x.periode, r)).copy(url = x.url)) }
            tawaran = null; PortalSnack.show("Folder terpasang di ${x.lain.size + 1} RHK")
        }) {
            Kecil("Di ${x.periodeLalu}, RHK ini memakai folder yang sama dengan ${k.sebut(x.dari)}.", w, Modifier.padding(top = 10.dp, bottom = 4.dp))
            x.lain.forEach { r -> Spacer(Modifier.height(8.dp)); KotakRhk(w, PaddingValues(horizontal = 12.dp)) { BarisRhk(k, r, w, null, "", tinggi = 48.dp, turun = false) } }
        }
    }
}

// ---------- Cocokkan folder dari Folder Utama ----------

/** Folder Utama di dialog folder: penjelasannya, isinya bila bisa dibaca, dan jalan ke pencocokan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderUtama(k: SkpKendali, t: SkpTahun?, isDark: Boolean, w: SkpWarna, onPilih: () -> Unit, onCocok: () -> Unit) {
    if (k.folderUtama(t).isBlank()) {
        @Composable fun tulisan(m: Modifier) = Column(m) {
            Text("Folder Utama", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
            Kecil("Folder induk yang memuat semua folder RHK${t?.let { ", misalnya SKP ${it.nama}" }.orEmpty()}. Boleh dikosongkan.", w)
        }
        // Ruangnya sempit atau hurufnya besar: tombolnya turun supaya tulisannya tidak terdesak
        if (ruang() < 320f) Column(Modifier.fillMaxWidth().padding(top = 14.dp)) { tulisan(Modifier.fillMaxWidth()); Box(Modifier.align(Alignment.End).padding(top = 10.dp)) { TombolBaris("Pilih", isDark, timbul = true, onClick = onPilih) } }
        else Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) { tulisan(Modifier.weight(1f).padding(end = 12.dp)); TombolBaris("Pilih", isDark, timbul = true, onClick = onPilih) }
        return
    }
    LaunchedEffect(k.folderUtama(t), k.isiUtama(t) == null) { if (k.isiUtama(t) == null) k.bacaUtama(t) }
    val isi = k.isiUtama(t); val ada = (isi as? IsiDrive.Hasil.Ada)?.folder.orEmpty()
    Text("Folder Utama", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 14.dp))
    Kecil("Folder induk yang memuat semua folder RHK.", w)
    Kartu(w, Modifier.padding(top = 10.dp), dalam = PaddingValues(horizontal = 14.dp)) {
        Row(Modifier.heightIn(min = 58.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(Icons.Outlined.FolderOpen, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(k.namaFolder(k.folderUtama(t)).ifBlank { "Sudah dipilih" }, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(ketIsi(isi), color = if (isi == null || ada.isNotEmpty()) w.redup else w.kurang, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
        }
        GarisTipis(w)
        AksiKartu(w, listOf(AksiKecil(Icons.Outlined.FolderOpen, "Ganti", onPilih), AksiKecil(Icons.Outlined.Close, "Kosongkan") { t?.let { k.aturFolderUtama("", it.awal.year) } }))
    }
    if (isi == IsiDrive.Hasil.Terkunci) Kecil("Supaya bisa dicocokkan dengan RHK, bagikan foldernya ke siapa saja yang memiliki link.", w, Modifier.padding(top = 8.dp))
    if (ada.isNotEmpty() && t != null && Skp.rhkSetahun(t).isNotEmpty())
        TombolTimbul(onCocok, isDark, Modifier.fillMaxWidth().padding(top = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Cocokkan dengan RHK") }
    if (isi != null && isi !is IsiDrive.Hasil.Ada) TeksKetuk("Coba Lagi", w, Modifier.padding(top = 4.dp), timbul = true) { k.lupakanIsi() }
}
private fun ketIsi(isi: IsiDrive.Hasil?) = when (isi) {
    null -> "Membaca isinya"
    is IsiDrive.Hasil.Ada -> if (isi.folder.isEmpty()) "Tidak ada folder di dalamnya" else "${isi.folder.size} folder di dalamnya"
    IsiDrive.Hasil.Terkunci -> "Belum dibagikan lewat link"
    IsiDrive.Hasil.TidakAda -> "Foldernya tidak ditemukan"
    IsiDrive.Hasil.Gagal -> "Isinya belum terbaca, periksa internet Anda"
}

/** Pasangan RHK dan foldernya. Hanya usulan: yang meragukan dipilih pengguna, dan semuanya baru terpasang sesudah tombol Pasang diketuk. */
@Composable
private fun SkpCocokkan(k: SkpKendali, t: SkpTahun, c: PencocokFolder, isDark: Boolean, w: SkpWarna) {
    LaunchedEffect(c, c.ulang) { if (k.isiUtama(t) !is IsiDrive.Hasil.Ada) k.bacaUtama(t) }
    val isi = k.isiUtama(t)
    LaunchedEffect(c, isi) { if (isi is IsiDrive.Hasil.Ada) c.terima(isi.folder, { r -> Skp.tautanTerbaru(t, r) }) { r -> k.folderCocok(t, r) } }
    if (isi !is IsiDrive.Hasil.Ada) {
        if (isi == null) Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = w.aksen, strokeWidth = 2.dp); Kecil("Membaca folder di Drive", w, Modifier.padding(start = 12.dp))
        } else {
            Kecil(ketIsi(isi) + "." + if (isi == IsiDrive.Hasil.Terkunci) " Bagikan foldernya ke siapa saja yang memiliki link, lalu coba lagi." else "", w, Modifier.padding(top = 16.dp), warna = w.kurang)
            TombolTimbul({ k.lupakanIsi(); c.ulang++ }, isDark, Modifier.fillMaxWidth().padding(top = 16.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Coba Lagi") }
        }
        return
    }
    if (c.folder.isEmpty()) { if (isi.folder.isEmpty()) Kecil("Tidak ada folder di dalam Folder Utama.", w, Modifier.padding(top = 16.dp)); return }
    var ganti by remember { mutableStateOf<SkpRhk?>(null) }
    val nama = k.namaFolder(k.folderUtama(t))
    if (c.rhk.isEmpty()) Kecil("Semua RHK sudah punya tautan, jadi belum ada yang perlu dicocokkan.", w)
    else Kecil(listOf(if (nama.isBlank()) "" else "Dari Folder Utama $nama.", "Ketuk RHK untuk mengganti foldernya.").filter { it.isNotBlank() }.joinToString(" "), w)
    val ragu = c.rhk.filter { it.kunci in c.ragu }; val yakin = c.rhk - ragu.toSet()
    if (ragu.isNotEmpty()) JudulBagian("Perlu Dipilih", w, atas = 16.dp)
    ragu.forEachIndexed { n, r ->
        if (n > 0) Spacer(Modifier.height(8.dp))
        val calon = c.usul[r.kunci]?.calon.orEmpty(); val pilih = c.pilihan[r.kunci]
        KotakRhk(w, PaddingValues(start = 14.dp, end = 14.dp, bottom = 8.dp)) {
            BarisRhk(k, r, w, null, "", if (pilih != null) "" else when (calon.size) { 0 -> "Belum ada folder yang cocok"; 1 -> "Satu folder mirip, pilih bila benar"; else -> "${if (calon.size == 2) "Dua" else "Tiga"} folder namanya mirip, pilih salah satu" }, awas = true, tinggi = 52.dp, turun = false)
            Column(Modifier.padding(start = SESUDAH_IKON)) {
                // Sebutan pendeknya tidak cukup untuk memilih: tampilkan bunyi RHK-nya
                Kecil(r.rhk, w, Modifier.padding(bottom = 6.dp), warna = w.teks)
                (calon + listOfNotNull(pilih?.takeIf { it !in calon })).forEach { f -> BarisFolder(f.nama, f == pilih, isDark, w) { c.pilihan[r.kunci] = f } }
                TeksKetuk(if (calon.isEmpty() && pilih == null) "Pilih Folder" else "Folder Lain", w, timbul = calon.isEmpty() && pilih == null) { ganti = r }
            }
        }
    }
    if (yakin.isNotEmpty()) JudulBagian("Sudah Cocok", w, atas = 16.dp)
    yakin.forEachIndexed { n, r ->
        if (n > 0) Spacer(Modifier.height(8.dp))
        KotakRhk(w) { Row(Modifier.fillMaxWidth().ketukPenuh(onClickLabel = "Ganti folder ${k.sebut(r)}") { ganti = r }.heightIn(min = 60.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { IsiPasangan(k, r, c.pilihan[r.kunci]?.nama ?: "Tidak dipasang", isDark, w, Modifier.weight(1f)); PanahKanan(w) } }
    }
    if (c.punya.isNotEmpty()) {
        var lihat by remember { mutableStateOf(c.rhk.isEmpty()) }
        Spacer(Modifier.height(16.dp)); Lipatan("${c.punya.size} RHK sudah punya tautan", lihat, w) { lihat = !lihat }
        if (lihat) c.punya.forEachIndexed { n, r ->
            if (n > 0) Spacer(Modifier.height(8.dp))
            val url = remember(t, r) { Skp.tautanTerbaru(t, r) }
            val f = c.folder.firstOrNull { Skp.kodeTautan(it.url) == Skp.kodeTautan(url) }?.nama ?: k.namaFolder(url).ifBlank { "Bukan folder di dalam Folder Utama" }
            KotakRhk(w) { Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { IsiPasangan(k, r, f, isDark, w, Modifier.weight(1f)) } }
        }
    }
    ganti?.let { r ->
        Lembar("Folder untuk ${k.sebut(r)}", isDark, w, { ganti = null }) {
            Kecil(r.rhk, w, Modifier.padding(top = 8.dp, bottom = 8.dp))
            c.folder.forEach { f -> BarisFolder(f.nama, c.pilihan[r.kunci] == f, isDark, w) { c.pilihan[r.kunci] = f; ganti = null } }
            BarisFolder("Tidak Dipasang", c.pilihan[r.kunci] == null, isDark, w) { c.pilihan.remove(r.kunci); ganti = null }
        }
    }
}

/** Nama RHK dan folder pasangannya. */
@Composable
private fun IsiPasangan(k: SkpKendali, r: SkpRhk, folder: String, isDark: Boolean, w: SkpWarna, modifier: Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    NomorRhk(k, r, isDark)
    Column(Modifier.padding(start = 10.dp, end = 8.dp)) {
        Text(k.nama(r), color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FolderOpen, null, tint = w.redup, modifier = Modifier.size(14.dp))
            Text(folder, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 5.dp))
        }
    }
}

/** Satu folder yang bisa dipilih. Namanya ditulis utuh, karena yang mirip sering baru berbeda di ujungnya. */
@Composable
private fun BarisFolder(nama: String, dipilih: Boolean, isDark: Boolean, w: SkpWarna, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().bidangBaris(8.dp, 12.dp).selectable(dipilih, role = Role.RadioButton, onClick = onClick).padding(horizontal = 8.dp).heightIn(min = 48.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).background(if (isDark) Color.Transparent else Color.White, CircleShape).border(if (dipilih) 7.dp else 1.4.dp, if (dipilih) WarnaTombol.aksen(isDark) else if (isDark) Color(0xFF8398A8) else Color(0xFF7F97A5), CircleShape))
        Text(nama, color = w.teks, fontSize = 13.5.sp, lineHeight = 18.5.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
    }

@Composable
private fun BilahCocok(k: SkpKendali, t: SkpTahun, c: PencocokFolder, isDark: Boolean, w: SkpWarna) {
    if (c.folder.isEmpty() || c.rhk.isEmpty()) { Spacer(Modifier.navigationBarsPadding()); return }
    val n = c.pilihan.size; val sisa = c.rhk.size - n
    BilahBawah(w) {
        TombolTimbul({ k.pasangFolder(t, c); k.cocok = null; PortalSnack.show("Folder terpasang di $n RHK") }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = n > 0, isi = ISI_TOMBOL) {
            TeksTombol(if (n == 0) "Belum Ada yang Dipilih" else "Pasang di $n RHK", timbul = n > 0)
        }
        KetBawah("", if (sisa > 0) "$sisa RHK belum dipilih foldernya." else "", w)
    }
}

// ---------- Laporan pengisian ----------

/** Hasil satu pengisian: semuanya tersimpan, ada yang terlewat beserta alasannya, atau berhenti di tengah dan bisa dilanjutkan. */
@Composable
private fun LembarLaporan(k: SkpKendali, l: SkpLaporan, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val tutup = { k.laporan = null }; val n = l.tersimpan.size; val beres = l.rhkSelesai
    val warna = if (l.semua) w.baik else w.kurang; val susun = l.tugas as? SkpTugas.Susun
    Dialog(onDismissRequest = tutup) {
        androidx.compose.material3.ProvideTextStyle(TextStyle(letterSpacing = 0.sp)) {
            Surface(Modifier.widthIn(max = 460.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = w.latar, contentColor = w.teks) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CincinMaju(n / l.jumlah.toFloat(), warna, w, 52.dp) {
                            if (l.semua) Icon(Icons.Outlined.Check, null, tint = warna, modifier = Modifier.size(24.dp)) else AngkaCincin("$n", warna)
                        }
                        Column(Modifier.padding(start = 14.dp)) {
                            Judul(if (l.semua) "Semua Tersimpan" else if (l.berhenti) "Berhenti di $n dari ${l.jumlah}" else "$n dari ${l.jumlah} Tersimpan", w, ukuran = 18f)
                            Kecil(if (l.semua && susun != null) isiSusun(l.langkah) else if (l.semua) "$n isian untuk ${l.jumlahRhk} RHK" else "$beres RHK selesai, ${l.jumlahRhk - beres} belum", w)
                        }
                    }
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        if (l.sebab.isNotBlank()) Kecil(l.sebab, w, Modifier.padding(top = 14.dp), warna = w.kurang)
                        val belum = l.belum
                        if (belum.isNotEmpty()) {
                            Kecil("Belum Terisi", w, Modifier.padding(top = 18.dp))
                            if (susun != null) DaftarSisa(k, l, isDark, w) else belum.forEach { b ->
                                Spacer(Modifier.height(8.dp))
                                KotakRhk(w, PaddingValues(horizontal = 12.dp)) { BarisRhk(k, k.rhkLangkah(b.no, b.rhk, b.ulang), w, null, "", b.keterangan, turun = false) }
                            }
                        }
                        if (susun != null && l.semua) Kecil("Periksa sekali lagi di Detil SKP, lalu tekan Ajukan SKP di sana.", w, Modifier.padding(top = 14.dp))
                        if (susun != null && !l.semua) Kecil("Saat dilanjutkan, yang sudah Anda isi sendiri di e-Kinerja ikut dihitung.", w, Modifier.padding(top = 14.dp))
                        else if (l.berhenti) Kecil("Yang sudah tersimpan tidak akan diisi ulang.", w, Modifier.padding(top = 14.dp))
                    }
                    if (l.semua && susun != null) {
                        @Composable fun nanti(m: Modifier) = TombolDatar(tutup, isDark, m.setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Tutup") }
                        @Composable fun periksa(m: Modifier) = TombolTimbul({ k.mulai(SkpTugas.Buka(susun.awal, susun.akhir), hariIni) }, isDark, m.setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Buka Detil SKP", timbul = true) }
                        if (hurufBesar()) Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { periksa(Modifier.fillMaxWidth()); nanti(Modifier.fillMaxWidth()) }
                        else Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { nanti(Modifier.weight(1f)); periksa(Modifier.weight(1.3f)) }
                    } else {
                    if (susun != null && k.sisaSusun(susun.awal.year) != null) TombolDatar({ k.tandai = susun.awal.year }, isDark, Modifier.fillMaxWidth().padding(top = 18.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Tandai Selesai") }
                    Row(Modifier.fillMaxWidth().padding(top = if (susun != null) 10.dp else 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (l.semua) TombolTimbul(tutup, isDark, Modifier.weight(1f).setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) }
                        else TombolDatar(tutup, isDark, Modifier.weight(1f).setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Tutup") }
                        if (l.berhenti || susun != null && !l.semua) TombolTimbul({ k.mulai(l.sisa, hariIni) }, isDark, Modifier.weight(1f).setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Lanjutkan", timbul = true) }
                    }
                    }
                }
            }
        }
    }
}

// ---------- SKP tahun baru ----------

/** Tahun sudah berganti, tetapi SKP-nya belum ada. Pekerjaan tahun lalu tetap satu ketukan jauhnya. */
@Composable
private fun SkpKosong(k: SkpKendali, lalu: SkpTahun, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    KartuLangkah(k, hariIni.year, "${hariIni.year}", null, isDark, w) { tugasBaru(k, hariIni.year, "${hariIni.year}", null, hariIni, hariIni, hariIni).aksi() }
    KartuTahunLalu(k, lalu, isDark, w, hariIni)
    BarisDibaca(k, lalu, isDark, w, hariIni, semua = true)
}

/** Pekerjaan tahun lalu tidak bergantung pada langkah tahun baru, jadi bisa dibuka kapan saja. */
@Composable
private fun KartuTahunLalu(k: SkpKendali, lalu: SkpTahun, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    JudulBagian("Tahun Lalu", w)
    val sisa = remember(lalu, hariIni) { Skp.pekerjaan(lalu, hariIni) }
    Kartu(w, onClick = { k.tahunPilih = lalu.awal }) { Row(Modifier.heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(if (sisa.isEmpty()) Icons.Outlined.Check else Icons.Outlined.CalendarMonth, if (sisa.isEmpty()) w.baik else w.kurang, isDark)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text("SKP ${lalu.nama}", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
            Kecil(if (sisa.isEmpty()) "Semua periode lengkap" else "${Skp.gabung(sisa.map { it.nama })} belum lengkap", w, warna = if (sisa.isEmpty()) w.redup else w.kurang)
        }
        PanahKanan(w)
    } }
}

/** Membuat SKP: masa dan pendekatannya. Formulirnya satu, dan OK-nya ditekan pengguna. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkpBaru(k: SkpKendali, x: SkpKendali.Rancangan, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    var ubah by remember { mutableStateOf(false) }; var pilih by remember { mutableStateOf<Boolean?>(null) }
    val penuh = x.awal.dayOfYear == 1 && x.akhir == LocalDate.of(x.awal.year, 12, 31)
    JudulBagian("Periode", w, 4.dp)
    Kartu(w, dalam = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = if (ubah) 0.dp else 6.dp)) {
        Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(Icons.Outlined.CalendarMonth, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp)) {
                // Angka dan nama bulannya tidak dipisah baris, selama ruangnya cukup
                val rapat = !hurufBesar(); fun utuh(s: String) = if (rapat) s.replaceFirst(' ', '\u00A0') else s
                Text("${utuh(if (x.awal.year == x.akhir.year) "${x.awal.dayOfMonth} ${Skp.bulan(x.awal)}" else Skp.tanggal(x.awal))} sampai ${utuh(Skp.tanggal(x.akhir))}", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
                Text(if (penuh) "Setahun penuh" else "Tidak setahun penuh", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
            if (!hurufBesar()) TeksKetuk(if (ubah) "Selesai" else "Ubah", w, timbul = ubah) { ubah = !ubah }
        }
        // Huruf besar: tombolnya turun supaya tanggalnya tidak terdesak
        if (hurufBesar()) Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.CenterEnd) { TeksKetuk(if (ubah) "Selesai" else "Ubah", w, timbul = ubah) { ubah = !ubah } }
        if (ubah) listOf(true to x.awal, false to x.akhir).forEach { (awal, t) ->
            GarisTipis(w)
            FlowRow(Modifier.fillMaxWidth().ketukPenuh(onClickLabel = "Ganti tanggal") { pilih = awal }.heightIn(min = 50.dp).padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Kecil(if (awal) "Awal" else "Akhir", w, Modifier.padding(end = 8.dp))
                Text(Skp.tanggal(t), color = w.aksen, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
    pilih?.let { awal ->
        val zona = ZoneId.systemDefault()
        ModernDatePickerDialog((if (awal) x.awal else x.akhir).atStartOfDay(zona).toInstant().toEpochMilli(), { ms -> val t = Instant.ofEpochMilli(ms).atZone(zona).toLocalDate(); k.rancangan = if (awal) x.copy(awal = t) else x.copy(akhir = t); pilih = null }, { pilih = null }, isDark)
    }

    JudulBagian("Pendekatan", w)
    val dulu = remember(k.data) { Skp.pendekatanTerakhir(k.data) }
    listOf(Skp.KUANTITATIF to "Target tiap RHK berupa angka, misalnya 12 berkas", Skp.KUALITATIF to "Target tiap RHK berupa uraian hasil yang diharapkan").forEachIndexed { n, (nama, ket) ->
        val dipilih = x.pendekatan == nama; val s = RoundedCornerShape(20.dp)
        if (n > 0) Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(s).background(w.kartu).border(if (dipilih) 2.dp else 1.dp, if (dipilih) WarnaTombol.aksen(isDark) else w.garis, s).selectable(dipilih, role = Role.RadioButton) { k.rancangan = x.copy(pendekatan = nama) }.padding(14.dp)) {
            Box(Modifier.size(22.dp).border(if (dipilih) 7.dp else 1.4.dp, if (dipilih) WarnaTombol.aksen(isDark) else if (isDark) Color(0xFF6B8092) else Color(0xFF8FA9B8), CircleShape))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Judul(nama, w, Modifier.padding(end = 8.dp))
                    if (dulu?.pendekatan == nama) Text("Dipakai di ${dulu.akhir.year}", color = w.aksen, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clip(CircleShape).background(if (isDark) Color(0xFF24415A) else Color(0xFFE4F0F6)).padding(horizontal = 11.dp, vertical = 3.dp))
                }
                Kecil(ket, w, Modifier.padding(top = 2.dp))
            }
        }
    }

    Row(Modifier.padding(top = 18.dp)) {
        Icon(Icons.Outlined.Info, null, tint = w.kurang, modifier = Modifier.padding(top = 1.dp).size(20.dp))
        Column(Modifier.padding(start = 12.dp)) {
            Kecil("Cek unit kerja dan atasan di menu Profil dulu, supaya tidak perlu membuat ulang.", w)
            TeksKetuk("Buka Profil e-Kinerja", w, Modifier.padding(top = 4.dp)) { k.mulai(SkpTugas.Buka(null, null), hariIni) }
        }
    }
}

@Composable
private fun BilahBaru(k: SkpKendali, x: SkpKendali.Rancangan, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val salah = remember(k.data, x) { Skp.salahPeriodeSkp(k.data, x.awal, x.akhir) }; val bisa = salah == null && x.pendekatan.isNotBlank()
    BilahBawah(w) {
        TombolTimbul({ k.mulai(SkpTugas.BuatSkp(x.awal, x.akhir, x.pendekatan), hariIni) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = bisa, isi = ISI_TOMBOL) {
            TeksTombol(if (hurufBesar()) "Buat SKP" else "Buat ${Skp.namaSkp(x.awal, x.akhir)}", timbul = bisa)
        }
        KetBawah(if (bisa) "1 formulir, Anda tinggal menekan OK." else "", salah ?: if (bisa) "" else "Pilih pendekatannya dulu.", w)
    }
}

/** SKP sudah dibuat, tetapi belum disetujui: langkah berikutnya, dan RHK yang sedang disusun. */
@Composable
private fun SkpDisiapkan(k: SkpKendali, t: SkpTahun, x: SkpInduk, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    KartuLangkah(k, t.awal.year, t.nama, x, isDark, w) { tugasBaru(k, t.awal.year, t.nama, x, t.awal, t.akhir, hariIni).aksi() }
    k.tampil.tahun.filter { it.akhir.isBefore(t.awal) }.maxByOrNull { it.akhir }?.let { KartuTahunLalu(k, it, isDark, w, hariIni) }
    BarisDibaca(k, t, isDark, w, hariIni)
}

// ---------- Membuat periode ----------

private fun kunciAksi(p: Pair<LocalDate, LocalDate>, u: SkpUsulAksi) = Triple(p, u.rhk.kunci, u.urut)
/** Usulan rencana aksi beserta perubahan pengguna. Usulan awalnya dihitung sekali, bukan tiap huruf yang diketik. */
@Composable
private fun rencanaBuat(k: SkpKendali, t: SkpTahun, p: Pair<LocalDate, LocalDate>, hariIni: LocalDate): List<Pair<SkpUsulAksi, SkpUsulAksi>> {
    val lalu = k.tampil.tahun.filter { it.akhir.isBefore(t.awal) }.maxByOrNull { it.akhir }
    val asli = remember(t, p, hariIni, lalu) { Skp.usulAksi(t, p.first, p.second, hariIni, lalu) }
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
        val terlewat = Skp.terlewat(t, hariIni)
        if (terlewat.isNotEmpty()) Kecil("Belum diambil di triwulan mana pun: ${terlewat.joinToString(", ") { k.nama(it) }}. Sebaiknya diambil dulu, supaya semua RHK terpenuhi.", w, Modifier.padding(top = 12.dp), warna = w.kurang)
        if (belum.isNotEmpty()) Kecil("${belum.joinToString(" dan ") { it.nama }} belum lengkap. Sebaiknya dilengkapi dulu, supaya jumlah setahunnya benar.", w, Modifier.padding(top = 12.dp), warna = w.kurang)
        return
    }
    if (usul.isEmpty()) { Kecil("Rencana Aksi diisi sesudah periodenya ada.", w); return }
    Kecil("Ambil RHK yang dikerjakan di ${Skp.namaPeriode(p.first, p.second)} saja. " + (if (usul.any { it.first.sisa != null }) "Target diisi dari sisa setahun." else "Target diambil dari periode sebelumnya.") + " Ketuk nama untuk melihat atau mengubah Rencana Aksi.", w, Modifier.padding(bottom = 14.dp))
    // Semua RHK ditawarkan; berapa yang diambil terserah pengguna
    val pilihan = usul.filterNot { (a, u) -> a.cukup && u.lewat }; val jumlah = pilihan.map { it.first.rhk.kunci }.distinct().size; val diambil = pilihan.filterNot { it.second.lewat }.map { it.first.rhk.kunci }.distinct().size
    if (jumlah > 1) FlowRow(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text("$diambil dari $jumlah RHK diambil", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
        TeksKetuk(if (diambil > 0) "Lewati Semua" else "Ambil Semua", w) { pilihan.forEach { (a, u) -> k.drafAksi[kunciAksi(p, a)] = u.copy(lewat = diambil > 0) } }
    }
    var terbuka by remember { mutableStateOf(emptySet<Any>()) }
    // Yang target setahunnya sudah terpenuhi dipisah, kecuali pengguna mengikutkannya
    val (cukup, tampil) = usul.partition { (awal, u) -> awal.cukup && u.lewat }
    if (tampil.isNotEmpty()) KartuDaftar("RHK", "Target", w, Modifier.padding(bottom = 10.dp)) { tampil.forEach { (awal, u) ->
        val kunci = kunciAksi(p, u); var ubah by remember(kunci) { mutableStateOf(false) }; val rinci = kunci in terbuka
        fun atur(x: SkpUsulAksi) { k.drafAksi[kunci] = x }
        val a = Skp.angka(u.target); val tulisan = u.target.isNotBlank() && a == null
        val salah = if (u.lewat) null else if (u.aksi.isBlank()) "Rencana Aksi belum diisi" else if (u.target.isBlank()) "Target belum diisi" else null
        val ket = when {
            u.lewat -> u.sisa?.let { "Dilewati, sisa setahun ${Skp.rapi(it.sisa)}" } ?: "Dilewati"
            salah != null -> salah
            // Satu RHK bisa punya beberapa Rencana Aksi: bedakan dengan tulisannya
            !rinci && usul.count { it.first.rhk.kunci == u.rhk.kunci } > 1 -> if (u.aksi.length > 48) u.aksi.take(46).trimEnd() + "…" else u.aksi
            else -> u.sisa?.let { "Setahun ${Skp.rapi(it.setahun)}" }.orEmpty()
        }
        KotakRhk(w) {
            BarisRhk(k, u.rhk, w, { terbuka = if (rinci) terbuka - kunci else terbuka + kunci; ubah = false }, if (rinci) "Tutup rincian" else "Lihat rincian", ket, salah != null) {
                if (u.lewat) TombolBaris("Ambil", isDark) { atur(u.copy(lewat = false)) }
                else if (!tulisan) Penghitung(a?.let(Skp::rapi) ?: "0", "target", isDark, w, { s -> if (s.isNotBlank()) atur(u.copy(target = if (a == null) s else Skp.gantiAngka(u.target, s))) }) { d -> if (a == null) { if (d > 0) atur(u.copy(target = "1")) } else atur(u.copy(target = Skp.ubahAngka(u.target, d))) }
            }
            if (tulisan && !u.lewat) Kolom(u.target, { atur(u.copy(target = it)) }, w, "Target", false, Modifier.padding(bottom = 10.dp), sebaris = true, uraian = "Target ${k.sebut(u.rhk)}")
            if (rinci && !u.lewat) Column(Modifier.fillMaxWidth().padding(start = if (hurufBesar()) 0.dp else SESUDAH_IKON)) {
                if (ubah) Kolom(u.aksi, { atur(u.copy(aksi = it.replace("\n", " "))) }, w, "Tulis Rencana Aksi", u.aksi.isBlank(), uraian = "Rencana Aksi ${k.nama(u.rhk)}") else Kecil(u.aksi, w)
                Kecil(u.sisa?.let { "Target setahun ${Skp.rapi(it.setahun)}, sudah ${Skp.rapi(it.sudah)}" } ?: "Target sama seperti periode sebelumnya", w, Modifier.padding(top = if (ubah) 8.dp else 3.dp))
                FlowRow(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    TeksKetuk("Lewati", w) { atur(u.copy(aksi = u.aksi.ifBlank { awal.aksi }, lewat = true)); ubah = false }
                    TeksKetuk(if (ubah) "Selesai" else "Ubah Tulisan", w, timbul = ubah) { ubah = !ubah }
                }
            }
        }
    } }
    if (cukup.isNotEmpty()) {
        var lihat by remember { mutableStateOf(false) }
        Lipatan("${cukup.map { it.first.rhk.kunci }.distinct().size} RHK sudah memenuhi target setahun", lihat, w) { lihat = !lihat }
        var baca by remember { mutableStateOf<String?>(null) }
        if (lihat) KartuDaftar("Tidak perlu dibuat lagi", "", w, Modifier.padding(bottom = 10.dp)) { cukup.forEach { (_, u) ->
            KotakRhk(w) {
                val buka = baca == u.rhk.kunci
                BarisRhk(k, u.rhk, w, { baca = if (buka) null else u.rhk.kunci }, if (buka) "Tutup rincian" else "Lihat rincian",
                    kaki = if (!buka) null else ({ Kecil(u.rhk.rhk, w, Modifier.padding(start = SESUDAH_IKON, bottom = 12.dp)) })) { TombolBaris("Ambil", isDark) { k.drafAksi[kunciAksi(p, u)] = u.copy(lewat = false) } }
            }
        } }
    }
}

@Composable
private fun BilahBuat(k: SkpKendali, t: SkpTahun, p: Pair<LocalDate, LocalDate>, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val usul = rencanaBuat(k, t, p, hariIni).map { it.second }; val l = Skp.langkahBuat(p.first, p.second, usul); val tunggu = usul.filter { !it.lewat && (it.aksi.isBlank() || it.target.isBlank()) }
    val ada = t.periode.any { it.sama(p.first, p.second) }
    val kosong = usul.isNotEmpty() && usul.all { it.lewat }
    val n = l.size - 1; val bisa = if (ada) n > 0 else !kosong
    BilahBawah(w) {
        AksiBawah(k, n > 0, isDark, w) {
            TombolTimbul({ k.mulai(SkpTugas.BuatPeriode(t.awal, t.akhir, p.first, p.second, l), hariIni) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = bisa, isi = ISI_TOMBOL) {
                TeksTombol(if (ada) (if (n > 0) "Isi $n Rencana Aksi" else "Isi Rencana Aksi") else if (Skp.lama(p.first, p.second) == 12) "Buat Tahunan (Final)" else "Buat ${Skp.namaPeriode(p.first, p.second)}", timbul = bisa)
            }
        }
        val ket = if (kosong) "Ambil paling sedikit satu RHK." else if (!bisa) "" else "${if (ada) n else n + 1} formulir, " + if (!k.okOtomatis || n == 0) "Anda tinggal menekan OK." else if (ada) "OK ditekan otomatis." else "OK pertama Anda tekan sendiri, sisanya otomatis."
        KetBawah(ket, Skp.kalimatMenunggu(tunggu.map { k.nama(it.rhk) to listOfNotNull(if (it.aksi.isBlank()) "Rencana Aksi" else null, if (it.target.isBlank()) "Target" else null) }), w, tetap = true)
    }
}

// ---------- Ubah isian satu RHK ----------

private const val TAHU_KETUK = "tahu_ketuk_rhk"
private const val TAHU_DRIVE = "tahu_cara_drive"

/** Nama aspek dan kolom isiannya: bersebelahan, atau kolomnya di bawah ([turun]). Satu susunan supaya kolomnya tidak kehilangan kursor saat berpindah. */
@Composable
private fun JudulDanKolom(turun: Boolean, lebarKolom: Dp, judul: @Composable () -> Unit, kolom: @Composable () -> Unit) = androidx.compose.ui.layout.Layout({ Box { judul() }; Box { kolom() } }) { (a, b), c ->
    val lebar = c.maxWidth
    if (turun) {
        val x = a.measure(androidx.compose.ui.unit.Constraints(maxWidth = lebar)); val y = b.measure(androidx.compose.ui.unit.Constraints.fixedWidth(lebar))
        val tepi = 12.dp.roundToPx(); val sela = 8.dp.roundToPx()
        layout(lebar, tepi + x.height + sela + y.height + tepi) { x.placeRelative(0, tepi); y.placeRelative(0, tepi + x.height + sela) }
    } else {
        val y = b.measure(androidx.compose.ui.unit.Constraints.fixedWidth(lebarKolom.roundToPx())); val x = a.measure(androidx.compose.ui.unit.Constraints(maxWidth = (lebar - y.width - 10.dp.roundToPx()).coerceAtLeast(0)))
        val tinggi = maxOf(72.dp.roundToPx(), x.height + 16.dp.roundToPx(), y.height)
        layout(lebar, tinggi) { x.placeRelative(0, (tinggi - x.height) / 2); y.placeRelative(lebar - y.width, (tinggi - y.height) / 2) }
    }
}

@Composable
private fun SkpUbah(k: SkpKendali, t: SkpTahun, p: SkpPeriode, r: SkpRhk, tetap: Boolean, isDark: Boolean, w: SkpWarna) {
    val context = LocalContext.current
    val (awal, i) = isian(k, isianAwal(k, t, p), p, r)
    fun atur(x: SkpIsian) = ubah(k, p, r, x)
    val hasil = remember(p, r, tetap) { Skp.periksa(p, t.periode, tetap).firstOrNull { it.rhk == r } }

    if (k.contoh == null) LaunchedEffect(Unit) { context.getSharedPreferences("skp", Context.MODE_PRIVATE).edit().putBoolean(TAHU_KETUK, true).apply() }
    val pengukur = rememberTextMeasurer(); val gayaIsian = TextStyle(fontSize = 14.5.sp, fontFamily = androidx.compose.material3.LocalTextStyle.current.fontFamily)
    var khas by remember { mutableStateOf(false) }; val uraian = Skp.kualitatif(r)
    KotakRhk(w, PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 8.dp)) {
        Row {
            NomorRhk(k, r, isDark)
            Column(Modifier.padding(start = 10.dp)) {
                Text(r.rhk, color = w.teks, fontSize = 14.sp, lineHeight = 20.sp)
                // Target periodenya ditulis di baris Kuantitas; di sini hanya bila barisnya tidak ada
                if (r.target.isNotEmpty() && r.aspek.none { it.aspek.equals("Kuantitas", true) }) Kecil("Target ${p.nama}: " + r.target.joinToString(" dan "), w, Modifier.padding(top = 6.dp))
                hasil?.periksa?.forEach { Butir(it, w, w.titik) }
                if (khas) Spacer(Modifier.height(12.dp)) else TeksKetuk("Ubah Nama", w, Modifier.padding(top = 4.dp)) { khas = true }
            }
        }
        if (khas) SuntingNama(k, r, w) { khas = false }
    }

    fun ketTarget(a: com.penagaya.util.SkpAspek) = when {
        !tahunan(p.awal, p.akhir) && a.aspek.equals("Kuantitas", true) && r.target.isNotEmpty() -> "Target " + r.target.joinToString(" dan ")
        a.target.isBlank() -> ""
        // Pendekatan kualitatif: targetnya uraian, ditulis apa adanya
        uraian -> a.target
        // Kualitas berlaku sama di tiap periode; yang lain jumlah untuk setahun
        tahunan(p.awal, p.akhir) || "%" in a.target -> "Target ${a.target.lowercase()}"
        else -> "Setahun ${a.target.lowercase()}"
    }
    JudulBagian("Realisasi", w)
    androidx.compose.foundation.layout.BoxWithConstraints { val lebarKartu = maxWidth
    // Semua kolom selebar dan sebaris: melebar bersama bila ada isian yang agak panjang, turun bersama bila tetap tidak muat
    val (turun, lebarKolom) = with(androidx.compose.ui.platform.LocalDensity.current) {
        fun ukur(x: String, g: TextStyle) = pengukur.measure(x, g, maxLines = 1, softWrap = false).size.width.toDp()
        val isi = r.aspek.maxOfOrNull { ukur(i.realisasi[it.aspek].orEmpty().ifBlank { "Belum diisi" }, gayaIsian) }.let { it ?: 0.dp } + 31.dp
        val label = r.aspek.maxOfOrNull { maxOf(ukur(it.aspek, gayaIsian.copy(fontWeight = FontWeight.Medium)), ukur(ketTarget(it), gayaIsian.copy(fontSize = 12.5.sp))) }.let { it ?: 0.dp } + SESUDAH_IKON
        val sisa = lebarKartu - 28.dp - label - 10.dp
        if (uraian || hurufBesar()) true to 0.dp else if (isi <= 128.dp) false to 128.dp else if (isi <= sisa) false to maxOf(isi, minOf(sisa, 200.dp)) else true to 0.dp
    }
    Kartu(w, dalam = PaddingValues(horizontal = 14.dp)) {
        r.aspek.forEachIndexed { n, a ->
            if (n > 0) GarisTipis(w)
            val v = i.realisasi[a.aspek].orEmpty()
            @Composable fun judul(m: Modifier) = Row(m, verticalAlignment = Alignment.CenterVertically) {
                KotakIkon(when (a.aspek.lowercase()) { "kuantitas" -> Icons.Outlined.Tag; "kualitas" -> Icons.Outlined.Verified; "waktu" -> Icons.Outlined.Schedule; else -> Icons.Outlined.TaskAlt }, w.aksen, isDark)
                Column(Modifier.padding(start = 10.dp)) {
                    Text(a.aspek.ifBlank { "Capaian" }, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                    val target = ketTarget(a)
                    if (target.isNotBlank()) Text(target, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                }
            }
            @Composable fun kolom(m: Modifier) = Kolom(v, { x -> atur(i.copy(realisasi = i.realisasi + (a.aspek to if (uraian) x.replace("\n", " ") else x))) }, w, if (uraian) "Tulis hasil yang dicapai" else "Belum diisi", false, sebaris = !uraian, modifier = m, uraian = "Realisasi ${a.aspek}")
            JudulDanKolom(turun, lebarKolom, { judul(Modifier) }, { kolom(Modifier) })
            if (a.realisasi.isNotBlank() && v.trim() != a.realisasi.trim()) Kecil("Sebelumnya ${a.realisasi}", w, Modifier.padding(start = SESUDAH_IKON, bottom = 12.dp), warna = w.kurang)
            val usul = if (v.isBlank()) Skp.usul(t, p, r, a) else null
            if (usul != null) Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.heightIn(min = 40.dp).tombolLembut(PIL, isDark).clickable(role = Role.Button) { atur(i.copy(realisasi = i.realisasi + (a.aspek to usul))) }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { Text(if (a.aspek.equals("Waktu", true)) usul else if (a.aspek.equals("Kuantitas", true) && tahunan(p.awal, p.akhir)) "Jumlah Triwulan, $usul" else "Sesuai Target, $usul", color = w.aksen, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 6.dp).hurufTengah(14.5.sp)) }
            }
        }
    } }

    val lama = r.aspek.map { it.aspek }.filter { it in awal.realisasiLama && i.realisasi[it] == awal.realisasi[it] }
    if (lama.isNotEmpty()) Kecil("${Skp.gabung(lama)} " + (if (tahunan(p.awal, p.akhir)) "diambil dari triwulan" else "diambil dari periode sebelumnya") + ", periksa dulu.", w, Modifier.padding(top = 8.dp))

    JudulBagian("Bukti Dukung di Google Drive", w)
    val salah = i.url.isNotBlank() && !Skp.tautanWajar(i.url)
    val dariLama = i.url.isNotBlank() && i.url == awal.url && awal.tautanLama
    LaunchedEffect(i.url) { if (i.url.isNotBlank() && !salah) k.kenaliNama(i.url) }
    // Yang tampil nama foldernya. Alamatnya baru terlihat bila nama itu diketuk, untuk diperbaiki dengan tangan
    var alamat by remember(r.kunci) { mutableStateOf(false) }; var diketik by remember(r.kunci) { mutableStateOf(false) }
    Kartu(w, garis = if (salah) w.titik else w.garis, dalam = PaddingValues(horizontal = 14.dp)) {
        val sunting = i.url.isBlank() || salah || alamat || diketik
        Row(Modifier.fillMaxWidth().then(if (sunting) Modifier else Modifier.ketukPenuh(onClickLabel = "Ubah alamatnya") { alamat = true }).heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(Icons.Outlined.FolderOpen, w.aksen, isDark)
            if (sunting) {
                val fokus = remember { androidx.compose.ui.focus.FocusRequester() }; val papan by papanKetik(); val pengatur = androidx.compose.ui.platform.LocalFocusManager.current
                LaunchedEffect(alamat) { if (alamat) fokus.requestFocus() }
                LaunchedEffect(papan) { if (!papan && diketik && !alamat) pengatur.clearFocus() else if (papan) alamat = false }
                Isian(i.url, { v -> atur(i.copy(url = v.trim())) }, w, "Belum ada tautan", true, "Tautan bukti", Modifier.weight(1f).padding(start = 10.dp).focusRequester(fokus).onFocusChanged { if (diketik && !it.isFocused) alamat = false; diketik = it.isFocused })
            } else {
                val nama = k.namaFolder(i.url); val jenis = if (IsiDrive.alamat(i.url) != null) "Folder Google Drive" else if (Skp.tautanDrive(i.url) != null) "Berkas Google Drive" else "Tautan Bukti Dukung"
                val asal = if (dariLama) "Dari " + (Skp.folderTerakhir(t, p, r)?.takeIf { Skp.kodeTautan(it.second) == Skp.kodeTautan(i.url) }?.first?.nama ?: "periode sebelumnya") else if (nama.isNotBlank()) jenis else "Tautan sudah terpasang"
                Column(Modifier.weight(1f).heightIn(min = 58.dp).padding(start = 10.dp, top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.Center) {
                    Text(nama.ifBlank { jenis }, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(asal, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                }
            }
        }
        GarisTipis(w)
        AksiKartu(w, listOfNotNull(
            AksiKecil(Icons.Outlined.FolderOpen, if (i.url.isBlank()) "Pilih di Drive" else "Pilih Lagi") { k.pilihFolder(context, SkpKendali.Tujuan.Rhk(p.awal to p.akhir, r.no, r.rhk, r.ulang)) },
            AksiKecil(Icons.Outlined.ContentPaste, "Tempel") {
                val teks = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                val u = Regex("https?://\\S+").find(teks)?.value
                if (u != null) atur(i.copy(url = Skp.tautanDrive(u) ?: u)) else android.widget.Toast.makeText(context, "Belum ada tautan yang disalin", android.widget.Toast.LENGTH_SHORT).show()
            },
            if (i.url.isBlank() || salah) null else AksiKecil(Icons.AutoMirrored.Outlined.OpenInNew, "Buka") {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(i.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { android.widget.Toast.makeText(context, "Tautannya tidak bisa dibuka", android.widget.Toast.LENGTH_SHORT).show() }
            }
        ))
    }
    when {
        salah -> Kecil("Tautannya belum lengkap. Salin lagi dari Drive.", w, Modifier.padding(top = 8.dp), warna = w.kurang)
        dariLama -> Kecil(if (tahunan(p.awal, p.akhir)) "Pastikan foldernya memuat berkas setahun." else "Pastikan berkas ${p.nama} sudah dimasukkan ke foldernya.", w, Modifier.padding(top = 8.dp), warna = w.kurang)
        i.url.isBlank() -> {
            val lama = remember(t, p, r) { Skp.folderTerakhir(t, p, r) }; val berganti = remember(t, p, r) { Skp.folderBerganti(t, p, r) }
            Kecil(if (berganti) "Folder RHK ini biasa berganti, jadi yang lama tidak dipasang." else if (!k.folderTetap(t)) "Pilih folder untuk ${p.nama}. Dipakai untuk semua aspek." else "Cukup sekali, dipakai untuk semua aspek.", w, Modifier.padding(top = 8.dp))
            if (lama != null) TeksKetuk("Pakai Folder ${lama.first.nama}", w, Modifier.padding(top = 4.dp), timbul = true) { atur(i.copy(url = lama.second)) }
        }
        else -> Kecil("Dipakai untuk semua aspek. Pastikan atasan bisa membukanya.", w, Modifier.padding(top = 8.dp))
    }

    if (!salah) Skp.berbeda(r, i.url).forEach { a ->
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Kecil((if (a.isBlank()) "Sudah ada bukti" else "$a sudah punya bukti") + " dengan tautan lain" + if (a in i.ganti) ", akan diganti" else ", dibiarkan", w, Modifier.weight(1f).padding(end = 10.dp))
            TombolBaris(if (a in i.ganti) "Biarkan" else "Ganti", isDark) { atur(i.copy(ganti = if (a in i.ganti) i.ganti - a else i.ganti + a)) }
        }
    }

    // Jarang diubah, jadi dilipat. Terbuka sendiri bila ada yang kosong
    var lainnya by remember(r.kunci) { mutableStateOf(i.nama.isBlank() || i.sumber.isBlank()) }
    Kartu(w, Modifier.padding(top = 24.dp), dalam = PaddingValues(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().ketukPenuh { lainnya = !lainnya }.heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(Icons.AutoMirrored.Outlined.Notes, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text("Keterangan Bukti", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); if (!lainnya) (if (i.nama.isBlank()) "Nama Bukti Dukung masih kosong" else if (i.sumber.isBlank()) "Sumber Data masih kosong" else "").let { x -> Text(x.ifBlank { "Sudah terisi, jarang perlu diubah" }, color = if (x.isBlank()) w.redup else w.kurang, fontSize = 12.5.sp, lineHeight = 17.sp) } }
            Icon(if (lainnya) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (lainnya) "Tutup" else "Buka", tint = w.redup, modifier = Modifier.size(22.dp))
        }
        if (lainnya) {
            GarisTipis(w)
            Kecil("Nama Bukti Dukung", w, Modifier.padding(top = 12.dp, bottom = 6.dp))
            Kolom(i.nama, { v -> atur(i.copy(nama = v.replace("\n", " "))) }, w, "Nama Bukti Dukung", i.nama.isBlank(), uraian = "Nama Bukti Dukung")
            Kecil("Sumber Data", w, Modifier.padding(top = 12.dp, bottom = 6.dp))
            Kolom(i.sumber, { v -> atur(i.copy(sumber = v.replace("\n", " "))) }, w, "Sumber Data", i.sumber.isBlank(), Modifier.padding(bottom = 14.dp), uraian = "Sumber Data")
        }
    }
}

private class AksiKecil(val ikon: ImageVector, val teks: String, val aksi: () -> Unit)
/** Pilihan di kaki kartu, dipisah garis. Lebarnya mengikuti panjang tulisannya supaya jarak di kiri dan kanannya sama; di ruang yang sempit bersusun ke bawah supaya tulisannya utuh. */
@Composable
private fun AksiKartu(w: SkpWarna, isi: List<AksiKecil>) {
    val susun = hurufBesar(); val berikon = susun || ruang() >= 340f; val rapat = androidx.compose.ui.platform.LocalDensity.current
    val pengukur = rememberTextMeasurer(); val gaya = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Medium, fontFamily = androidx.compose.material3.LocalTextStyle.current.fontFamily)
    /** Lebar tulisan dan ikonnya, ditambah jarak 13dp di tiap sisi. */
    fun lebarTombol(s: String) = with(rapat) { pengukur.measure(s, gaya, maxLines = 1, softWrap = false).size.width.toDp().value } + (if (berikon) 26f else 0f) + 26f
    BarisAtauSusun(susun) { bagian -> isi.forEachIndexed { n, a ->
        if (n > 0) { if (susun) GarisTipis(w) else Box(Modifier.width(1.dp).height(24.dp).background(w.garis)) }
        Row(bagian(lebarTombol(a.teks)).heightIn(min = 52.dp).clickable(role = Role.Button, onClick = a.aksi), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (berikon) { Icon(a.ikon, null, tint = w.aksen, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(a.teks, color = w.aksen, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, modifier = Modifier.hurufTengah(14.5.sp))
        }
    } }
}

/** Isi yang sama, sebaris atau bersusun; [isi] menerima lebar untuk tiap bagiannya. */
@Composable
private fun BarisAtauSusun(susun: Boolean, isi: @Composable ((Float) -> Modifier) -> Unit) =
    if (susun) Column(Modifier.fillMaxWidth().meluber(LocalTepiKotak.current)) { isi { Modifier.fillMaxWidth() } } else Row(Modifier.fillMaxWidth().meluber(LocalTepiKotak.current).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { isi { Modifier.weight(it) } }

/** Tempat mengetik tanpa bingkai; bingkainya dari [Kolom] atau dari kartunya. Selama tidak diketik, isian sebaris yang kepanjangan diakhiri titik-titik, bukan terpotong di tepi. */
@Composable
private fun Isian(nilai: String, onUbah: (String) -> Unit, w: SkpWarna, petunjuk: String, sebaris: Boolean, uraian: String, modifier: Modifier) {
    var diketik by remember { mutableStateOf(false) }
    val gaya = TextStyle(color = w.teks, fontSize = 14.5.sp, lineHeight = 21.sp, fontFamily = androidx.compose.material3.LocalTextStyle.current.fontFamily, letterSpacing = 0.sp)
    BasicTextField(
        nilai, onUbah, modifier.onFocusChanged { diketik = it.isFocused }.semantics { contentDescription = uraian }, singleLine = sebaris, textStyle = gaya, cursorBrush = SolidColor(w.aksen),
        // Jaraknya di dalam, supaya mengetuk tepi kotaknya juga membuka papan ketik
        decorationBox = { isi -> Box(Modifier.padding(vertical = 12.dp)) {
            if (nilai.isEmpty()) Text(petunjuk, color = w.redup, fontSize = 14.5.sp, lineHeight = 21.sp, maxLines = if (sebaris) 1 else 3, overflow = TextOverflow.Ellipsis)
            val ringkas = sebaris && !diketik && nilai.isNotEmpty()
            Box(if (ringkas) Modifier.graphicsLayer { alpha = 0f } else Modifier) { isi() }
            if (ringkas) Text(nilai, style = gaya, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clearAndSetSemantics {})
        } }
    )
}

@Composable
internal fun Kolom(nilai: String, onUbah: (String) -> Unit, w: SkpWarna, petunjuk: String, salah: Boolean, modifier: Modifier = Modifier, sebaris: Boolean = false, uraian: String) {
    val s = RoundedCornerShape(12.dp)
    Row(modifier.fillMaxWidth().clip(s).background(w.kartu).border(1.dp, if (salah) w.titik else if (w.gelap) Color(0xFF3E5268) else Color(0xFFCBD8E0), s).heightIn(min = 46.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Isian(nilai, onUbah, w, petunjuk, sebaris, uraian, Modifier.weight(1f))
    }
}
