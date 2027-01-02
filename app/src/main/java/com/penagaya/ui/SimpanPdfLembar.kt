package com.penagaya.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.penagaya.util.BerkasPdf
import com.penagaya.util.PilihDrive
import com.penagaya.util.SimpanPdf
import com.penagaya.util.Skp
import com.penagaya.util.SkpRhk
import com.penagaya.util.SkpSimpanan
import com.penagaya.util.SkpTahun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val DRIVE = "com.google.android.apps.docs"

/** Lembar Simpan PDF: satu lembar yang sama untuk e-PA, Bukti Dukung, dan berkas yang dibagikan ke Penagaya. Tujuannya selalu dipilih pengguna. */
@Composable
internal fun LembarSimpanPdf(b: BerkasPdf, isDark: Boolean) {
    val c = LocalContext.current; val k = remember(b) { SkpKendali(c.applicationContext, SkpSimpanan.baca(c), false) }
    val tutup = { if (!b.jalan) { SimpanPdf.berkas = null; b.selesai(b.tahap == BerkasPdf.Tahap.TERKIRIM || b.tahap == BerkasPdf.Tahap.DIBAWA) } }
    Dialog(onDismissRequest = { if (b.tahap == BerkasPdf.Tahap.RHK) b.tahap = BerkasPdf.Tahap.PILIH else tutup() }) { SimpanPdfIsi(k, b, isDark, LocalDate.now(), tutup) }
}

/** Isi [LembarSimpanPdf]; terpisah supaya bisa diuji tanpa jendela dialognya. */
@Composable
internal fun SimpanPdfIsi(k: SkpKendali, b: BerkasPdf, isDark: Boolean, hariIni: LocalDate, tutup: () -> Unit) {
    val c = LocalContext.current; val w = remember(isDark) { SkpWarna(isDark) }; val lingkup = rememberCoroutineScope()
    val t = remember(k.data, b.tanggal, hariIni) { SimpanPdf.tahun(k.data, b.tanggal ?: hariIni) }; val semua = remember(t) { t?.let(Skp::rhkSetahun).orEmpty() }
    /** Yang tanggal kegiatannya tidak termasuk SKP ini. */
    val luar = if (t == null) emptyList() else b.daftar.filter { x -> x.tanggalBukti?.let { it !in t.awal..t.akhir } == true }
    /** Yang namanya tidak memuat tanggal. Hanya perlu diperiksa bila SKP ini bukan SKP tahun berjalan. */
    val tanpaTanggal = if (t == null || hariIni in t.awal..t.akhir) 0 else b.daftar.count { it.tanggalBukti == null }
    // RHK terakhir hanya ditawarkan bila SKP-nya memang memuat tanggal kegiatannya, supaya bukti tidak masuk ke folder tahun lain
    var rhk by remember(t) { mutableStateOf(if (luar.isEmpty() && tanpaTanggal == 0) semua.firstOrNull { it.kunci == k.rhkKirim } else null) }
    val jalankan = izinGoogle({ b.jalan }, { b.jalan = it }, { b.gagal = it }, "Berkas belum bisa dikirim. Coba lagi.")
    // Simpan di tempat lain: satu berkas lewat pemilih berkas Android, beberapa berkas ke satu folder. Yang sudah masuk Drive hanya ikut bila semuanya sudah masuk
    fun salin(u: (com.penagaya.util.SatuPdf) -> android.net.Uri?) = lingkup.launch {
        val l = b.daftar.filter { b.tahap == BerkasPdf.Tahap.TERKIRIM || !it.terkirim }
        val jadi = withContext(Dispatchers.IO) { l.count { x -> try { c.contentResolver.openOutputStream(u(x)!!, "w")!!.use { o -> x.isi.inputStream().use { it.copyTo(o) } }; true } catch (e: Exception) { com.penagaya.util.Logger.error("PDF gagal disimpan: ${e.javaClass.simpleName}", null, "PenagayaApp-UI"); false } } }
        Toast.makeText(c, if (jadi == l.size) (if (jadi > 1) "$jadi PDF sudah disimpan" else "PDF sudah disimpan") else if (jadi > 0) "Baru $jadi dari ${l.size} PDF yang tersimpan. Coba pilih tempat lain." else "PDF belum tersimpan. Coba pilih tempat lain.", Toast.LENGTH_SHORT).show()
        if (jadi == l.size && b.tahap != BerkasPdf.Tahap.TERKIRIM) { SimpanPdf.berkas = null; b.selesai(true) }
    }
    val satu = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { u -> if (u != null) salin { u } }
    val sefolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u -> if (u != null) salin { x -> val d = android.provider.DocumentsContract.buildDocumentUriUsingTree(u, android.provider.DocumentsContract.getTreeDocumentId(u)); android.provider.DocumentsContract.createDocument(c.contentResolver, d, "application/pdf", x.namaBerkas) } }
    fun simpanLain() { val l = b.daftar.filter { b.tahap == BerkasPdf.Tahap.TERKIRIM || !it.terkirim }; if (l.size == 1) satu.launch(l[0].namaBerkas) else sefolder.launch(null) }
    var lihat by remember { mutableStateOf<com.penagaya.util.SatuPdf?>(null) }; lihat?.let { PdfPreviewDialog(it.isi, isDark, { lihat = null }, null) }
    Surface(Modifier.widthIn(max = 460.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = w.kartu, contentColor = w.teks) { Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)) { when (b.tahap) {
        BerkasPdf.Tahap.PILIH -> {
            KepalaLembar(if (b.banyak) "Simpan ${b.daftar.size} PDF" else "Simpan PDF", w, if (b.jalan) null else tutup)
            Bergulir(w) {
                if (b.banyak) DaftarBerkas(b, isDark, w) { lihat = it } else b.daftar.firstOrNull()?.let { x -> KotakRhk(w) { BarisBerkas(x, b.asal, !b.jalan && !x.terkirim, isDark, w) } }
                if (!b.banyak && !b.jalan && (!b.dilihat || b.cetak != null)) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(if (hurufBesar()) 8.dp else 0.dp)) {
                    if (!b.dilihat) TeksKetuk("Lihat Isinya", w) { lihat = b.daftar.first() }
                    b.cetak?.let { f -> TeksKetuk("Cetak", w) { SimpanPdf.berkas = null; b.selesai(false); f() } }
                }
                if (t == null) { JudulBagian("Folder RHK", w, 18.dp); Kecil("RHK Anda belum terbaca. Buka halaman SKP dan baca SKP Anda dulu, lalu folder RHK-nya muncul di sini.", w) }
                else {
                    JudulBagian("Folder RHK, SKP ${t.nama}", w, 18.dp)
                    if (luar.isNotEmpty()) Kecil(if (b.banyak) "${luar.size} berkas bertanggal di luar SKP ${t.nama}. Kirim terpisah supaya tidak masuk ke folder tahun yang salah." else luar[0].tanggalBukti!!.let { "Kegiatannya ${Skp.tanggal(it)}, tetapi SKP ${it.year} belum punya RHK di Penagaya." }, w, Modifier.padding(bottom = 8.dp), warna = w.kurang)
                    else if (tanpaTanggal > 0) Kecil((if (b.banyak) "$tanpaTanggal berkas tidak memuat tanggal kegiatan di namanya." else "Nama berkasnya tidak memuat tanggal kegiatan.") + " Pastikan kegiatannya termasuk SKP ${t.nama}.", w, Modifier.padding(bottom = 8.dp), warna = w.kurang)
                    val r = rhk; val folder = r?.let { k.folderKirim(t, it) }
                    KotakRhk(w) { Row(Modifier.fillMaxWidth().then(if (r == null) Modifier.ketukPenuh(!b.jalan) { b.tahap = BerkasPdf.Tahap.RHK } else Modifier).heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (r != null) NomorRhk(k, r, isDark) else KotakIkon(Icons.Outlined.Folder, w.aksen, isDark)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(r?.let(k::nama) ?: "Pilih RHK", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
                            val ket = if (r == null) if (b.banyak) "Semua berkas ini bukti untuk RHK yang mana?" else "Berkas ini bukti untuk RHK yang mana?" else if (folder == null) LEWAT_DRIVE else ""
                            if (ket.isNotBlank()) Text(ket, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                        }
                        if (r == null) PanahKanan(w) else if (!b.jalan && b.terkirim == 0) TeksKetuk("Ganti", w) { b.tahap = BerkasPdf.Tahap.RHK }
                    } }
                    if (r != null && folder == null) Kecil("Google hanya mengizinkan Penagaya menyimpan di folder buatannya sendiri. Untuk RHK ini aplikasi Drive dibuka, lalu Anda memilih foldernya.", w, Modifier.padding(top = 10.dp))
                    if (b.gagal.isNotBlank()) Kecil((if (b.terkirim > 0) "${b.terkirim} dari ${b.daftar.size} PDF sudah masuk. " else "") + b.gagal, w, Modifier.padding(top = 10.dp), warna = w.kurang)
                    val tulisan = when { b.jalan -> if (b.banyak) "Mengirim ${(b.terkirim + 1).coerceAtMost(b.daftar.size)} dari ${b.daftar.size}" else "Mengirim"; folder == null -> "Lanjut di Drive"; b.gagal.isNotBlank() -> "Coba Lagi"; hurufBesar() -> "Kirim ke Folder"; r != null -> "Kirim ke Folder RHK ${k.nomor(r).trim().trimEnd('.')}".trim(); else -> "" }
                    if (r != null) TombolTimbul({
                        if (folder == null) { k.ingatKirim(r); if (keDrive(c, b)) b.tahap = BerkasPdf.Tahap.DIBAWA else b.gagal = "Aplikasi Google Drive tidak ditemukan. Pakai Simpan di Tempat Lain." }
                        else { k.ingatKirim(r); jalankan { kunci -> b.kirim(kunci, folder) } }
                    }, isDark, Modifier.fillMaxWidth().padding(top = 14.dp).setinggi(50.dp), aktif = !b.jalan, isi = ISI_TOMBOL) { TeksTombol(tulisan, timbul = !b.jalan) }
                }
                Spacer(Modifier.height(12.dp))
                KotakRhk(w) { Row(Modifier.fillMaxWidth().ketukPenuh(!b.jalan) { simpanLain() }.heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    KotakIkon(Icons.Outlined.PhoneAndroid, if (b.jalan) w.redup else w.aksen, isDark)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text("Simpan di Tempat Lain", color = if (b.jalan) w.redup else w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text(if (b.daftar.size - b.terkirim > 1) "${b.daftar.size - b.terkirim} PDF ke satu folder di HP" else "HP, Drive, atau aplikasi lain", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
                    PanahKanan(w)
                } }
            }
        }
        BerkasPdf.Tahap.RHK -> DaftarRhkKirim(k, t!!, semua, rhk, isDark, w, { b.tahap = BerkasPdf.Tahap.PILIH }) { rhk = it; b.gagal = ""; b.tahap = BerkasPdf.Tahap.PILIH }
        BerkasPdf.Tahap.TERKIRIM -> Akhir("Sudah di Drive", "${if (b.banyak) "${b.daftar.size} PDF" else b.daftar.firstOrNull()?.hasil.orEmpty()} masuk ke folder RHK ${rhk?.let(k::nama).orEmpty()}.", w) {
            val url = rhk?.let { r -> t?.let { k.folderCocok(it, r) } }.orEmpty()
            DuaTombol(isDark, "Buka Folder", { layar(c)?.let { PilihDrive.bukaAplikasi(it, url) } }, "Simpan Juga di HP", ::simpanLain)
            TombolTimbul(tutup, isDark, Modifier.fillMaxWidth().padding(top = 10.dp).setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) }
        }
        BerkasPdf.Tahap.DIBAWA -> Akhir("Lanjutkan di Drive", "Pilih folder RHK ${rhk?.let(k::nama).orEmpty()} di aplikasi Drive, lalu unggah. Penagaya tidak bisa melihat apakah berkasnya sudah masuk.", w, centang = false) {
            DuaTombol(isDark, "Buka Drive Lagi", { keDrive(c, b) }, "Kembali", { b.tahap = BerkasPdf.Tahap.PILIH })
            TombolTimbul(tutup, isDark, Modifier.fillMaxWidth().padding(top = 10.dp).setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) }
        }
    } } }
}

/** Hanya RHK yang perlu langkah tambahan yang diberi keterangan, supaya daftarnya tidak berulang-ulang. */
private const val LEWAT_DRIVE = "Lewat aplikasi Drive"

/** Dibawa ke aplikasi Drive dengan nama yang benar; pengguna memilih foldernya di sana. */
private fun keDrive(c: Context, b: BerkasPdf): Boolean = try {
    val d = java.io.File(c.cacheDir, "simpan_pdf/kirim").apply { deleteRecursively(); mkdirs() }; val nama = mutableListOf<String>()
    val u = ArrayList(b.daftar.map { x -> val n = SimpanPdf.takSama(x.namaBerkas, nama).also { nama += it }; java.io.File(d, n).let { x.isi.copyTo(it, overwrite = true); FileProvider.getUriForFile(c, "${c.packageName}.provider", it) } })
    val i = if (u.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, u[0]).putExtra(Intent.EXTRA_SUBJECT, nama[0]) else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, u)
    c.startActivity(i.setType("application/pdf").setPackage(DRIVE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = android.content.ClipData.newRawUri(null, u[0]).also { x -> u.drop(1).forEach { x.addItem(android.content.ClipData.Item(it)) } } }); true
} catch (e: Exception) { com.penagaya.util.Logger.error("Aplikasi Drive tidak terbuka: ${e.javaClass.simpleName}", null, "PenagayaApp-UI"); false }

/** Isi yang bisa digulir; garis tipis di bawahnya menandakan masih ada lanjutannya. */
@Composable
private fun ColumnScope.Bergulir(w: SkpWarna, isi: @Composable ColumnScope.() -> Unit) {
    val g = rememberScrollState(); Column(Modifier.weight(1f, fill = false).meluber(12.dp).verticalScroll(g).padding(horizontal = 12.dp), content = isi)
    Box(Modifier.fillMaxWidth().height(1.dp).background(if (g.canScrollForward) w.garis else androidx.compose.ui.graphics.Color.Transparent))
}

@Composable
private fun KepalaLembar(judul: String, w: SkpWarna, onTutup: (() -> Unit)?) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Judul(judul, w, ukuran = 18f, modifier = Modifier.weight(1f))
    if (onTutup != null) IconButton(onTutup, Modifier.size(48.dp).offset(x = 12.dp)) { Icon(Icons.Outlined.Close, "Tutup", tint = w.redup, modifier = Modifier.size(22.dp)) }
}

/** Nama satu berkas; pensilnya membuka kolom nama dan [tambahan]. */
@Composable
private fun BarisBerkas(x: com.penagaya.util.SatuPdf, ket: String, bisa: Boolean, isDark: Boolean, w: SkpWarna, tambahan: @Composable () -> Unit = {}) = Column {
    var ubah by remember(x) { mutableStateOf(x.nama.isBlank()) }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(Icons.Outlined.PictureAsPdf, w.aksen, isDark)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(if (x.terkirim) x.hasil else x.namaBerkas, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); if (ket.isNotBlank()) Text(ket, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
        if (x.terkirim) Icon(Icons.Outlined.Check, "Sudah terkirim", tint = w.baik, modifier = Modifier.size(20.dp))
        else if (bisa) IconButton({ ubah = !ubah }, Modifier.size(48.dp).offset(x = 10.dp)) { Icon(if (ubah) Icons.Outlined.Check else Icons.Outlined.Edit, if (ubah) "Selesai mengubah nama" else "Ubah nama berkas", tint = if (ubah) w.aksen else w.redup, modifier = Modifier.size(20.dp)) }
    }
    if (ubah && bisa) {
        Kolom(x.nama, { x.nama = it.replace("\n", " ").take(120) }, w, "Tulis nama berkasnya", x.nama.isBlank(), Modifier.padding(bottom = if (x.nama.isBlank()) 6.dp else 14.dp), uraian = "Nama Berkas")
        if (x.nama.isBlank()) Kecil("Biasanya tanggal kegiatannya, misalnya 05 Januari 2027.", w, Modifier.padding(bottom = 12.dp))
        tambahan()
    }
}

/** Beberapa berkas sekaligus; yang panjang dilipat supaya pilihan RHK-nya tetap terlihat. */
@Composable
private fun DaftarBerkas(b: BerkasPdf, isDark: Boolean, w: SkpWarna, onLihat: (com.penagaya.util.SatuPdf) -> Unit) {
    var semua by remember(b) { mutableStateOf(b.daftar.size <= 4) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (if (semua) b.daftar.toList() else b.daftar.take(3)).forEach { x -> androidx.compose.runtime.key(x) { KotakRhk(w) { BarisBerkas(x, "", !b.jalan && !x.terkirim, isDark, w) {
            FlowRow(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(if (hurufBesar()) 8.dp else 0.dp)) { TeksKetuk("Lihat Isinya", w) { onLihat(x) }; TeksKetuk("Keluarkan", w) { b.daftar.remove(x) } }
        } } } }
    }
    if (!semua) TeksKetuk("Lihat ${b.daftar.size - 3} Lainnya", w, Modifier.padding(top = 6.dp)) { semua = true }
}

/** Semua RHK setahun dengan nomor dan warna yang sama seperti di halaman SKP. */
@Composable
private fun ColumnScope.DaftarRhkKirim(k: SkpKendali, t: SkpTahun, semua: List<SkpRhk>, dipilih: SkpRhk?, isDark: Boolean, w: SkpWarna, onKembali: () -> Unit, onPilih: (SkpRhk) -> Unit) {
    var cari by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onKembali, Modifier.size(48.dp).offset(x = (-12).dp)) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = w.teks, modifier = Modifier.size(22.dp)) }
        Judul("Pilih RHK", w, ukuran = 18f, modifier = Modifier.weight(1f).offset(x = (-8).dp))
    }
    if (semua.size > 7) Kolom(cari, { cari = it }, w, "Cari RHK", false, Modifier.padding(bottom = 10.dp), sebaris = true, uraian = "Cari RHK")
    val l = semua.filter { r -> cari.isBlank() || cari.trim().let { it in k.nomor(r) || k.nama(r).contains(it, true) || r.rhk.contains(it, true) } }
    Bergulir(w) {
        l.forEachIndexed { i, r ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            KotakRhk(w) { Row(Modifier.fillMaxWidth().ketukPenuh { onPilih(r) }.heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                NomorRhk(k, r, isDark)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(k.nama(r), color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); if (k.folderKirim(t, r) == null) Text(LEWAT_DRIVE, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
                if (r.kunci == dipilih?.kunci) Icon(Icons.Outlined.Check, "Terpilih", tint = w.baik, modifier = Modifier.size(20.dp)) else PanahKanan(w)
            } }
        }
        if (l.isEmpty()) Kecil("Tidak ada RHK yang cocok.", w, Modifier.fillMaxWidth().padding(vertical = 24.dp), rata = TextAlign.Center)
    }
}

@Composable
private fun ColumnScope.Akhir(judul: String, ket: String, w: SkpWarna, centang: Boolean = true, tombol: @Composable ColumnScope.() -> Unit) = Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    if (centang) Box(Modifier.size(54.dp).background(w.baikBg, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Check, null, tint = w.baik, modifier = Modifier.size(28.dp)) }
    Judul(judul, w, ukuran = 18f, modifier = Modifier.padding(top = if (centang) 12.dp else 0.dp))
    Kecil(ket, w, Modifier.padding(top = 6.dp, bottom = 16.dp), rata = TextAlign.Center)
    tombol()
}

@Composable
private fun DuaTombol(isDark: Boolean, a: String, onA: () -> Unit, b: String, onB: () -> Unit) {
    @Composable fun satu(s: String, f: () -> Unit, m: Modifier) = TombolDatar(f, isDark, m.setinggi(48.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol(s) }
    if (ruang() < 335f) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { satu(a, onA, Modifier.fillMaxWidth()); satu(b, onB, Modifier.fillMaxWidth()) }
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { satu(a, onA, Modifier.weight(1f)); satu(b, onB, Modifier.weight(1.2f)) }
}
