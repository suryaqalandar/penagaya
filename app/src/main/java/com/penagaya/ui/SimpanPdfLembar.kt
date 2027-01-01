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
    val tanggal = b.tanggal ?: hariIni; val t = remember(k.data, tanggal) { SimpanPdf.tahun(k.data, tanggal) }; val semua = remember(t) { t?.let(Skp::rhkSetahun).orEmpty() }; val cocok = t != null && tanggal in t.awal..t.akhir
    // RHK terakhir hanya ditawarkan bila SKP-nya memang memuat tanggal kegiatannya, supaya bukti tidak masuk ke folder tahun lain
    var rhk by remember(t) { mutableStateOf(if (cocok) semua.firstOrNull { it.kunci == k.rhkKirim } else null) }
    val jalankan = izinGoogle({ b.jalan }, { b.jalan = it }, { b.gagal = it }, "Berkas belum bisa dikirim. Coba lagi.")
    // Simpan di tempat lain: pemilih berkas Android, sama seperti sebelumnya
    val lain = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { u -> if (u != null) lingkup.launch {
        val jadi = withContext(Dispatchers.IO) { try { c.contentResolver.openOutputStream(u, "w")!!.use { o -> b.isi.inputStream().use { it.copyTo(o) } }; true } catch (e: Exception) { com.penagaya.util.Logger.error("PDF gagal disimpan: ${e.javaClass.simpleName}", null, "PenagayaApp-UI"); false } }
        Toast.makeText(c, if (jadi) "PDF sudah disimpan" else "PDF belum tersimpan. Coba pilih tempat lain.", Toast.LENGTH_SHORT).show()
        if (jadi && b.tahap != BerkasPdf.Tahap.TERKIRIM) { SimpanPdf.berkas = null; b.selesai(true) }
    } }
    var lihat by remember { mutableStateOf(false) }; if (lihat) PdfPreviewDialog(b.isi, isDark, { lihat = false }, null)
    Surface(Modifier.widthIn(max = 460.dp).fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = w.kartu, contentColor = w.teks) { Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp)) { when (b.tahap) {
        BerkasPdf.Tahap.PILIH -> {
            KepalaLembar("Simpan PDF", w, if (b.jalan) null else tutup)
            Bergulir(w) {
                BarisBerkas(b, isDark, w)
                if (!b.jalan && (!b.dilihat || b.cetak != null)) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(if (hurufBesar()) 8.dp else 0.dp)) {
                    if (!b.dilihat) TeksKetuk("Lihat Isinya", w) { lihat = true }
                    b.cetak?.let { f -> TeksKetuk("Cetak", w) { SimpanPdf.berkas = null; b.selesai(false); f() } }
                }
                if (t == null) { JudulBagian("Folder RHK", w, 18.dp); Kecil("RHK Anda belum terbaca. Buka halaman SKP dan baca SKP Anda dulu, lalu folder RHK-nya muncul di sini.", w) }
                else {
                    JudulBagian("Folder RHK, SKP ${t.nama}", w, 18.dp)
                    if (!cocok) Kecil("Kegiatannya ${Skp.tanggal(tanggal)}, tetapi SKP ${tanggal.year} belum punya RHK di Penagaya.", w, Modifier.padding(bottom = 8.dp), warna = w.kurang)
                    val r = rhk; val folder = r?.let { k.folderKirim(t, it) }
                    KotakRhk(w) { Row(Modifier.fillMaxWidth().then(if (r == null) Modifier.clickable(!b.jalan, role = Role.Button) { b.tahap = BerkasPdf.Tahap.RHK } else Modifier).heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (r != null) NomorRhk(k, r, isDark) else KotakIkon(Icons.Outlined.Folder, w.aksen, isDark)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(r?.let(k::nama) ?: "Pilih RHK", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
                            val ket = if (r == null) "Berkas ini bukti untuk RHK yang mana?" else if (folder == null) LEWAT_DRIVE else ""
                            if (ket.isNotBlank()) Text(ket, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                        }
                        if (r == null) PanahKanan(w) else if (!b.jalan) TeksKetuk("Ganti", w) { b.tahap = BerkasPdf.Tahap.RHK }
                    } }
                    if (r != null && folder == null) Kecil("Google hanya mengizinkan Penagaya menyimpan di folder buatannya sendiri. Untuk RHK ini aplikasi Drive dibuka, lalu Anda memilih foldernya.", w, Modifier.padding(top = 10.dp))
                    if (b.gagal.isNotBlank()) Kecil(b.gagal, w, Modifier.padding(top = 10.dp), warna = w.kurang)
                    val tulisan = when { b.jalan -> "Mengirim"; folder == null -> "Lanjut di Drive"; b.gagal.isNotBlank() -> "Coba Lagi"; hurufBesar() -> "Kirim ke Folder"; r != null -> "Kirim ke Folder RHK ${k.nomor(r).trim().trimEnd('.')}".trim(); else -> "" }
                    if (r != null) TombolTimbul({
                        if (folder == null) { k.ingatKirim(r); if (keDrive(c, b)) b.tahap = BerkasPdf.Tahap.DIBAWA else b.gagal = "Aplikasi Google Drive tidak ditemukan. Pakai Simpan di Tempat Lain." }
                        else { k.ingatKirim(r); jalankan { kunci -> b.kirim(kunci, folder) } }
                    }, isDark, Modifier.fillMaxWidth().padding(top = 14.dp).setinggi(50.dp), aktif = !b.jalan, isi = ISI_TOMBOL) { TeksTombol(tulisan, timbul = !b.jalan) }
                }
                Spacer(Modifier.height(12.dp))
                KotakRhk(w) { Row(Modifier.fillMaxWidth().clickable(!b.jalan, role = Role.Button) { lain.launch(b.namaBerkas) }.heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    KotakIkon(Icons.Outlined.PhoneAndroid, if (b.jalan) w.redup else w.aksen, isDark)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text("Simpan di Tempat Lain", color = if (b.jalan) w.redup else w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text("HP, Drive, atau aplikasi lain", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
                    PanahKanan(w)
                } }
            }
        }
        BerkasPdf.Tahap.RHK -> DaftarRhkKirim(k, t!!, semua, rhk, isDark, w, { b.tahap = BerkasPdf.Tahap.PILIH }) { rhk = it; b.gagal = ""; b.tahap = BerkasPdf.Tahap.PILIH }
        BerkasPdf.Tahap.TERKIRIM -> Akhir("Sudah di Drive", "${b.hasil} masuk ke folder RHK ${rhk?.let(k::nama).orEmpty()}.", w) {
            val url = rhk?.let { r -> t?.let { k.folderCocok(it, r) } }.orEmpty()
            DuaTombol(isDark, "Buka Folder", { layar(c)?.let { PilihDrive.bukaAplikasi(it, url) } }, "Simpan Juga di HP", { lain.launch(b.namaBerkas) })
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
    val f = java.io.File(java.io.File(c.cacheDir, "simpan_pdf/kirim").apply { deleteRecursively(); mkdirs() }, b.namaBerkas); b.isi.copyTo(f, overwrite = true); val u = FileProvider.getUriForFile(c, "${c.packageName}.provider", f)
    c.startActivity(Intent(Intent.ACTION_SEND).setType("application/pdf").setPackage(DRIVE).putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_SUBJECT, b.namaBerkas).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = android.content.ClipData.newRawUri(null, u) }); true
} catch (e: Exception) { com.penagaya.util.Logger.error("Aplikasi Drive tidak terbuka: ${e.javaClass.simpleName}", null, "PenagayaApp-UI"); false }

/** Isi yang bisa digulir; garis tipis di bawahnya menandakan masih ada lanjutannya. */
@Composable
private fun ColumnScope.Bergulir(w: SkpWarna, isi: @Composable ColumnScope.() -> Unit) {
    val g = rememberScrollState(); Column(Modifier.weight(1f, fill = false).verticalScroll(g), content = isi)
    Box(Modifier.fillMaxWidth().height(1.dp).background(if (g.canScrollForward) w.garis else androidx.compose.ui.graphics.Color.Transparent))
}

@Composable
private fun KepalaLembar(judul: String, w: SkpWarna, onTutup: (() -> Unit)?) = Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Judul(judul, w, ukuran = 18f, modifier = Modifier.weight(1f))
    if (onTutup != null) IconButton(onTutup, Modifier.size(48.dp).offset(x = 12.dp)) { Icon(Icons.Outlined.Close, "Tutup", tint = w.redup, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun BarisBerkas(b: BerkasPdf, isDark: Boolean, w: SkpWarna) = KotakRhk(w) {
    var ubah by remember { mutableStateOf(b.nama.isBlank()) }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(Icons.Outlined.PictureAsPdf, w.aksen, isDark)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(b.namaBerkas, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text(b.asal, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
        if (!b.jalan) IconButton({ ubah = !ubah }, Modifier.size(48.dp).offset(x = 10.dp)) { Icon(if (ubah) Icons.Outlined.Check else Icons.Outlined.Edit, if (ubah) "Selesai mengubah nama" else "Ubah nama berkas", tint = if (ubah) w.aksen else w.redup, modifier = Modifier.size(20.dp)) }
    }
    if (ubah && !b.jalan) {
        Kolom(b.nama, { b.nama = it.replace("\n", " ").take(120) }, w, "Tulis nama berkasnya", b.nama.isBlank(), Modifier.padding(bottom = if (b.nama.isBlank()) 6.dp else 14.dp), uraian = "Nama Berkas")
        if (b.nama.isBlank()) Kecil("Biasanya tanggal kegiatannya, misalnya 05 Januari 2027.", w, Modifier.padding(bottom = 12.dp))
    }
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
            KotakRhk(w) { Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onPilih(r) }.heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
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
