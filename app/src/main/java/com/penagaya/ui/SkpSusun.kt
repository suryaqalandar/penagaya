package com.penagaya.ui

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.Skp
import com.penagaya.util.SkpIndikator
import com.penagaya.util.SkpRencana
import com.penagaya.util.SkpSusun
import com.penagaya.util.SkpTahun
import java.time.LocalDate

internal const val ISIKAN = "Isikan ke e-Kinerja"

/** "17 RHK, 51 indikator, dan Lampiran" */
internal fun isiSusun(l: List<com.penagaya.util.SkpLangkah>): String {
    fun n(j: String) = l.count { it.jenis == j }
    return Skp.gabung(listOfNotNull(n("rhk").takeIf { it > 0 }?.let { "$it RHK" }, n("indikator").takeIf { it > 0 }?.let { "$it indikator" }, if (n("lampiran") > 0) "Lampiran" else null))
}

/** Yang perlu diketahui sebelum susunannya diisikan ke Detil SKP. */
@Composable
internal fun LembarIsikan(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) {
    val t = k.drafSusun(tahun) ?: run { k.siapIsi = null; return }; val x = remember(t, k.susun(tahun)) { k.tugasSusun(t) }
    // Pernah dijalankan dan masih ada sisanya: yang belum terisi disebutkan, dan pengguna boleh mengakhirinya
    k.sisaSusun(tahun)?.let { l ->
        Lembar("Selesaikan Sisanya", isDark, w, { k.siapIsi = null }, tutup = "Batal", utama = "Lanjutkan", utamaHapus = false, onUtama = { k.siapIsi = null; k.susunTahun = null; k.mulai(x, hariIni) }) {
            Kecil("${l.tersimpan.size} dari ${l.jumlah} isian sudah tersimpan. Yang sudah Anda isi sendiri di e-Kinerja ikut dihitung saat dilanjutkan.", w, Modifier.padding(top = 10.dp, bottom = 4.dp))
            DaftarSisa(k, l, isDark, w)
            TombolDatar({ k.tandai = tahun }, isDark, Modifier.fillMaxWidth().padding(top = 12.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Tandai Selesai") }
            Spacer(Modifier.height(10.dp)); PilihanOk(k, isDark, w)
        }
        return
    }
    Lembar("Isikan ke SKP ${t.nama}", isDark, w, { k.siapIsi = null }, tutup = "Batal", utama = "Mulai", utamaHapus = false, onUtama = { k.siapIsi = null; k.susunTahun = null; k.mulai(x, hariIni) }) {
        Kecil("${isiSusun(x.langkah)}.", w, Modifier.padding(top = 10.dp, bottom = 8.dp))
        Butir("Pastikan atasan sudah mengisi RHK-nya di e-Kinerja, karena tiap RHK Anda memerlukannya", w, w.aksen)
        Butir("Periksa RHK atasan di tiap RHK, lalu tekan OK", w, w.aksen)
        if (x.langkah.none { it.jenis == "indikator" }) Butir("SKP ini memakai pendekatan Kualitatif, jadi indikatornya Anda isi sendiri", w, w.aksen)
        Butir("Yang sudah ada di e-Kinerja tidak diubah", w, w.aksen)
        Butir("Ajukan SKP tetap Anda yang menekan", w, w.aksen)
        Spacer(Modifier.height(10.dp)); PilihanOk(k, isDark, w)
        Kecil("Hanya untuk indikator dan Lampiran.", w)
    }
}

@Composable
internal fun BarisSusunBelum(nama: String, no: String, ket: String, isDark: Boolean, w: SkpWarna) =
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (no.isBlank()) KotakIkon(Icons.Outlined.AttachFile, w.aksen, isDark) else NomorPastel(no, (no.toIntOrNull() ?: 1) - 1, isDark)
        Column(Modifier.weight(1f).padding(start = 10.dp)) { Text(nama, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text(ket, color = w.kurang, fontSize = 12.5.sp, lineHeight = 17.sp) }
    }

@Composable
private fun BarisMenuju(ikon: ImageVector, judul: String, ket: String, isDark: Boolean, w: SkpWarna, aktif: Boolean = true, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().ketukPenuh(aktif, onClick = onClick).heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(ikon, if (aktif) w.aksen else w.redup, isDark)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(judul, color = if (aktif) w.teks else w.redup, fontSize = 14.5.sp, lineHeight = 20.sp); Text(ket, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
        if (aktif) PanahKanan(w)
    }

/** Muncul di halaman utama selama SKP-nya baru dan foldernya belum dibuat, atau pembuatannya belum selesai. */
@Composable
internal fun KartuFolder(k: SkpKendali, t: SkpTahun, isDark: Boolean, w: SkpWarna, modifier: Modifier = Modifier) {
    val perlu = remember(t, k.folderRhk, k.folderUtama(t)) { if (k.folderBelumAda(t)) k.tanpaFolder(t).size else 0 }
    if (perlu > 0) KartuSkp(w, modifier, dalam = PaddingValues(horizontal = 14.dp)) { BarisMenuju(Icons.Outlined.FolderOpen, "Buat Folder di Drive", "$perlu RHK belum punya folder", isDark, w) { k.siapkanFolder(t) } }
}

/** Penanda bagian yang bisa dibuka di tempatnya. */
@Composable
internal fun PanahBuka(buka: Boolean, w: SkpWarna) = Icon(if (buka) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = w.redup, modifier = Modifier.size(22.dp))

/** RHK yang disusun, urut seperti ditambahkan. */
@Composable
internal fun SkpSusunDaftar(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna) {
    val l = k.susun(tahun)
    if (l.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(top = if (pendek()) 16.dp else 150.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Judul("Belum Ada RHK", w, ukuran = 18f)
            Kecil("Ambil dari edaran Excel atau Word, atau tambahkan satu per satu.", w, Modifier.widthIn(max = 270.dp).padding(top = 4.dp), rata = TextAlign.Center)
        }
        KotakDaftar(k, tahun, isDark, w)
        return
    }
    val nama = remember(l) { Skp.sebutan(l.mapIndexed { i, r -> r.rhk(i + 1) }) }
    JudulBagian("${l.size} RHK", w, 4.dp)
    l.forEachIndexed { i, r ->
        val x = r.rhk(i + 1); val kurang = r.kurang.isNotEmpty(); val buka = { k.susunKe = i }
        if (i > 0) Spacer(Modifier.height(8.dp))
        KotakRhk(w) {
            @Composable fun kiri(m: Modifier) = Row(m.heightIn(min = 62.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                NomorPastel(x.no, i, isDark)
                Column(Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)) {
                    Text(nama[x.kunci] ?: r.rhk.ifBlank { "Belum Bernama" }, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
                    if (!k.susunUrut && r.asal.isNotEmpty()) Text("No. ${r.asal} di daftar", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                    if (!k.susunUrut) Text(SkpSusun.ket(r), color = if (kurang) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                }
            }
            val ketuk = Modifier.ketukPenuh(onClickLabel = "Buka RHK ${x.no}", onClick = buka)
            if (k.susunUrut) {
                @Composable fun geser(m: Modifier) = Row(m, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolGeser(Icons.Outlined.KeyboardArrowUp, "Naikkan RHK ${x.no}", i > 0, isDark) { k.pindahRencana(tahun, i, -1) }
                    TombolGeser(Icons.Outlined.KeyboardArrowDown, "Turunkan RHK ${x.no}", i < l.lastIndex, isDark) { k.pindahRencana(tahun, i, 1) }
                }
                if (hurufBesar()) Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); geser(Modifier) }
                else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f)); geser(Modifier) }
            } else if (kurang && hurufBesar()) Column(Modifier.fillMaxWidth().then(ketuk).padding(bottom = 10.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); TombolBaris("Lengkapi", isDark, onClick = buka) }
            else Row(Modifier.fillMaxWidth().then(ketuk), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f)); if (kurang) TombolBaris("Lengkapi", isDark, onClick = buka) else PanahKanan(w) }
        }
    }
    if (k.susunUrut) return
    if (l.size > 1) TombolDatar({ k.susunUrut = true }, isDark, Modifier.fillMaxWidth().padding(top = 20.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Ubah Urutan") }
    Spacer(Modifier.height(20.dp)); if (k.daftarRhk(tahun) != null) { KotakDaftar(k, tahun, isDark, w); Spacer(Modifier.height(8.dp)) }
    KotakLampiran(k, tahun, isDark, w)
}

/** Lampiran sekali untuk satu SKP, jadi tempatnya sesudah semua RHK, seperti di Detil SKP. */
@Composable
private fun KotakLampiran(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna) = KotakRhk(w) {
    val x = k.lampiran(tahun); val kurang = SkpSusun.lampiranKurang(x).isNotEmpty(); val buka = { k.susunLampiran = true }
    val ketuk = Modifier.ketukPenuh(onClickLabel = "Buka Lampiran", onClick = buka)
    @Composable fun kiri(m: Modifier) = Row(m.heightIn(min = 62.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(Icons.Outlined.AttachFile, w.aksen, isDark)
        Column(Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)) { Text("Lampiran", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text(SkpSusun.ketLampiran(x), color = if (kurang) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
    }
    if (kurang && hurufBesar()) Column(Modifier.fillMaxWidth().then(ketuk).padding(bottom = 10.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); TombolBaris("Lengkapi", isDark, onClick = buka) }
    else Row(Modifier.fillMaxWidth().then(ketuk), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f)); if (kurang) TombolBaris("Lengkapi", isDark, onClick = buka) else PanahKanan(w) }
}

/** Isiannya sama dengan Edit Lampiran di e-Kinerja, dan dimulai dari kosong. Tersimpan sambil diketik. */
@Composable
internal fun SkpLampiranUbah(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna) {
    val x = k.lampiran(tahun)
    Kecil("Satu baris menjadi satu butir. Nomornya dibuat sendiri oleh e-Kinerja.", w, Modifier.padding(top = 4.dp))
    SkpSusun.LAMPIRAN.zip(listOf("Yang diperlukan untuk bekerja", "Cara melaporkan hasil kerja", "Bila target tercapai atau tidak")).forEachIndexed { n, (bagian, petunjuk) ->
        JudulBagian(bagian, w, if (n == 0) 16.dp else 20.dp)
        Kolom(x[bagian].orEmpty(), { k.aturLampiran(tahun, bagian, it.take(2000)) }, w, petunjuk, false, uraian = bagian)
    }
    // Hanya mengisi bagian yang masih kosong, jadi tulisan pengguna tidak pernah tertimpa
    val kosong = SkpSusun.lampiranKurang(x)
    if (kosong.isNotEmpty()) TombolDatar({ kosong.forEach { k.aturLampiran(tahun, it, SkpSusun.TEMPLATE_LAMPIRAN.getValue(it)) } }, isDark, Modifier.fillMaxWidth().padding(top = 20.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Pakai Template") }
}

@Composable
internal fun BilahLampiran(k: SkpKendali, isDark: Boolean, w: SkpWarna) = BilahBawah(w) {
    TombolTimbul({ k.susunLampiran = false }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) }
    KetBawah("Tersimpan di perangkat ini.", "", w)
}

@Composable
private fun TombolGeser(ikon: ImageVector, uraian: String, aktif: Boolean, isDark: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(44.dp).tombolLembut(PIL, isDark).clickable(aktif, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(ikon, uraian, tint = WarnaTombol.teks(isDark).copy(alpha = if (aktif) 1f else 0.3f), modifier = Modifier.size(24.dp))
    }

@Composable
internal fun BilahSusun(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna, hariIni: LocalDate) = BilahBawah(w) {
    if (k.susunUrut) {
        TombolTimbul({ k.susunUrut = false }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = true) }
        KetBawah("Nomor RHK mengikuti urutannya.", "", w); return@BilahBawah
    }
    // Semua sudah lengkap: langkah berikutnya mengisikannya, selama SKP-nya sudah dibuat dan masih Draf
    val siap = k.susunSiap(tahun)
    val draf = k.drafSusun(tahun) != null; val buat = !draf && Skp.tahunKosong(k.tampil, hariIni) == tahun
    if (siap && (draf || buat)) {
        @Composable fun isikan(m: Modifier) = TombolTimbul({ if (draf) k.siapIsi = tahun else { k.susunTahun = null; k.siapkanSkp(hariIni) } }, isDark, m.setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol(if (draf) ISIKAN else "Buat SKP $tahun", timbul = true) }
        @Composable fun lagi(m: Modifier) = TombolDatar({ k.tambahRencana(tahun) }, isDark, m.setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Tambah RHK") }
        if (hurufBesar()) { isikan(Modifier.fillMaxWidth()); Spacer(Modifier.height(10.dp)); lagi(Modifier.fillMaxWidth()) }
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { lagi(Modifier.weight(1f)); isikan(Modifier.weight(1.3f)) }
        KetBawah(if (buat) "Langkah 1 selesai, lanjut ke langkah 2." else if (k.sudahDiisikan(tahun)) "Sudah diisikan ke e-Kinerja." else "", "", w); return@BilahBawah
    }
    @Composable fun tambah(m: Modifier) = TombolTimbul({ k.tambahRencana(tahun) }, isDark, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Tambah RHK", timbul = true) }
    @Composable fun berkas(m: Modifier) = TombolDatar({ k.bukaAmbil(tahun) }, isDark, m.setinggi(50.dp), isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Ambil dari Berkas") }
    // Sesudah ada daftarnya, pintunya kotak "Daftar RHK dari Berkas" di atas; tidak ditulis dua kali
    if (k.daftarRhk(tahun) != null) tambah(Modifier.fillMaxWidth())
    else if (hurufBesar()) { tambah(Modifier.fillMaxWidth()); Spacer(Modifier.height(10.dp)); berkas(Modifier.fillMaxWidth()) }
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { berkas(Modifier.weight(1f)); tambah(Modifier.weight(1f)) }
    // Lampirannya di bawah semua RHK dan bisa di luar layar, jadi disebut di sini begitu tinggal itu yang belum
    val l = k.susun(tahun); val tinggalLampiran = l.isNotEmpty() && l.all { it.kurang.isEmpty() } && SkpSusun.lampiranKurang(k.lampiran(tahun)).isNotEmpty()
    val belumDibuat = siap && k.tampil.tahun.none { it.awal.year == tahun } && k.tampil.ada.none { it.first.year == tahun }
    KetBawah(if (l.isEmpty() || tinggalLampiran) "" else if (belumDibuat) "Bisa diisikan ke e-Kinerja sesudah SKP $tahun dibuat." else "Tersimpan di perangkat ini.", if (tinggalLampiran) "Tinggal mengisi Lampiran." else "", w)
}

/** Formulir satu RHK; isiannya sama dengan Tambah RHK dan Tambah Indikator di e-Kinerja. Tersimpan sambil diketik. */
@Composable
internal fun SkpRencanaUbah(k: SkpKendali, tahun: Int, ke: Int, r: SkpRencana, isDark: Boolean, w: SkpWarna) {
    fun atur(x: SkpRencana) = k.aturRencana(tahun, ke, x)
    var aspek by remember { mutableStateOf<String?>(null) }; var hapus by remember { mutableStateOf(false) }
    JudulBagian("Rencana Hasil Kerja", w, 4.dp)
    Kolom(r.rhk, { atur(SkpSusun.gantiRhk(r, it.replace("\n", " ").take(500))) }, w, "Tulis RHK Anda", false, uraian = "Rencana Hasil Kerja")
    JudulBagian("Jenis RHK", w, 20.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(false to "Utama", true to "Tambahan").forEach { (tambahan, s) ->
            val pilih = r.tambahan == tambahan
            Row(Modifier.weight(1f).heightIn(min = 44.dp).tombolDatar(PIL, isDark, ditandai = pilih).selectable(pilih, role = Role.RadioButton) { atur(r.copy(tambahan = tambahan)) }.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (pilih && !hurufBesar()) Icon(Icons.Outlined.Check, null, tint = w.aksen, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                Text(s, color = if (pilih) w.aksen else w.redup, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.hurufTengah(14.5.sp))
            }
        }
    }
    val usul = remember(r.rhk) { SkpSusun.indikator(r.rhk) }
    JudulBagian("Indikator dan Target Setahun", w, 20.dp)
    KartuSkp(w, dalam = PaddingValues(horizontal = 14.dp)) { SkpSusun.ASPEK.forEachIndexed { n, a ->
        val i = r.aspek(a); val ikon = when (a) { "Kuantitas" -> Icons.Outlined.Tag; "Kualitas" -> Icons.Outlined.Verified; else -> Icons.Outlined.Schedule }
        if (n > 0) GarisTipis(w)
        val buka = aspek == a
        val ketuk = Modifier.ketukPenuh(onClickLabel = if (buka) "Tutup $a" else "Isi $a") { aspek = if (buka) null else a }
        @Composable fun kepala(m: Modifier) = Row(m.fillMaxWidth().heightIn(min = 62.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(ikon, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(a, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                if (buka) Unit
                else if (i.kosong) Text("Belum diisi", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                else {
                    Text(i.indikator.ifBlank { "Indikator belum diisi" }, color = if (i.indikator.isBlank()) w.kurang else w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
                    Text(if (i.target.isBlank()) "Target belum diisi" else "Target ${i.target}", color = if (i.target.isNotBlank()) w.aksen else if (SkpSusun.ASPEK.all { r.aspek(it).target.isBlank() }) w.redup else w.kurang, fontSize = 12.5.sp, lineHeight = 17.sp)
                }
            }
            PanahBuka(buka, w)
        }
        // Tulisan di edaran yang belum jelas angkanya, misalnya "RKT 1 RKO 28": dibaca pengguna, tidak ditebak
        @Composable fun catatan() { if (a == "Kuantitas" && r.catatan.isNotEmpty() && (buka || i.target.isBlank())) Kecil("Di daftar tertulis: ${r.catatan}.", w, Modifier.padding(start = if (buka) 0.dp else 40.dp, bottom = 12.dp), warna = w.kurang) }
        /** Target yang lazim: cukup diketuk, tanpa membuka isiannya. */
        @OptIn(ExperimentalLayoutApi::class)
        @Composable fun cepat(m: Modifier) = SkpSusun.TARGET[a]?.let { l -> FlowRow(m, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { x ->
            Box(Modifier.heightIn(min = 40.dp).tombolLembut(PIL, isDark).clickable(role = Role.Button, onClickLabel = "Pasang target $a") { atur(r.copy(indikator = r.indikator + (a to i.copy(target = x)))) }.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                Text(x, color = WarnaTombol.teks(isDark), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.hurufTengah(14.sp))
            }
        } } }
        // Selama tertutup, seluruh bagiannya bisa diketuk, juga di sekitar target yang lazim
        if (buka) { kepala(ketuk); catatan() }
        else Column(Modifier.fillMaxWidth().then(ketuk)) { kepala(Modifier); catatan(); if (i.target.isBlank()) cepat(Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 14.dp)) }
        // Isiannya di dalam kartu, bukan di jendela tersendiri, supaya tidak terhimpit papan ketik
        if (buka) Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            val contoh = when (a) { "Kuantitas" -> "Misalnya 12 laporan"; "Kualitas" -> "Misalnya 100%"; else -> "Misalnya 12 bulan" }
            fun isi(x: SkpIndikator) = atur(r.copy(indikator = r.indikator + (a to x)))
            Kecil("Indikator", w, Modifier.padding(bottom = 6.dp))
            Kolom(i.indikator, { isi(i.copy(indikator = it.replace("\n", " ").take(300))) }, w, "Yang diukur", false, uraian = "Indikator $a")
            // Yang sudah diubah tidak lagi mengikuti bunyi RHK; dengan ini bisa dikembalikan
            if (i.indikator != usul[a]) TeksKetuk("Ikuti RHK", w, Modifier.padding(top = 10.dp)) { isi(i.copy(indikator = usul.getValue(a))) }
            Kecil("Target Setahun", w, Modifier.padding(top = 12.dp, bottom = 6.dp))
            Kolom(i.target, { isi(i.copy(target = it.replace("\n", " ").take(60))) }, w, contoh, false, sebaris = true, uraian = "Target $a")
            cepat(Modifier.fillMaxWidth().padding(top = 10.dp))
        }
    } }
    if (r.rhk.isNotBlank()) Kecil(if (usul == SkpSusun.UMUM) "Indikator memakai kalimat umum. Ketuk untuk mengubahnya." else "Indikator disusun dari bunyi RHK. Ketuk untuk mengubahnya.", w, Modifier.padding(top = 10.dp))
    if (!r.kosong) TombolDatar({ hapus = true }, isDark, Modifier.fillMaxWidth().padding(top = 20.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Hapus RHK Ini") }

    if (hapus) Lembar("Hapus RHK ${ke + 1}?", isDark, w, { hapus = false }, tutup = "Batal", utama = "Hapus", onUtama = { hapus = false; k.hapusRencana(tahun, ke) }) {
        Kecil("Isinya hilang dari Penagaya, dan nomor RHK sesudahnya maju satu.", w, Modifier.padding(top = 10.dp))
    }
}

/** [terakhir]: RHK yang baru ditambahkan, jadi bisa langsung dilanjutkan ke RHK berikutnya. */
@Composable
internal fun BilahRencana(k: SkpKendali, r: SkpRencana, tahun: Int, terakhir: Boolean, isDark: Boolean, w: SkpWarna) = BilahBawah(w) {
    val bisa = r.rhk.isNotBlank()
    @Composable fun selesai(m: Modifier) = TombolTimbul({ k.tutupRencana(tahun) }, isDark, m.setinggi(50.dp), aktif = bisa, isi = ISI_TOMBOL) { TeksTombol("Selesai", timbul = bisa) }
    @Composable fun lagi(m: Modifier) = TombolDatar({ k.tutupRencana(tahun); k.tambahRencana(tahun) }, isDark, m.setinggi(50.dp), aktif = bisa, isi = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) { TeksTombol("Tambah Lagi") }
    if (!terakhir) selesai(Modifier.fillMaxWidth())
    else if (hurufBesar()) { selesai(Modifier.fillMaxWidth()); Spacer(Modifier.height(10.dp)); lagi(Modifier.fillMaxWidth()) }
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { lagi(Modifier.weight(1f)); selesai(Modifier.weight(1f)) }
    KetBawah(if (bisa) "Tersimpan di perangkat ini." else "Isi Rencana Hasil Kerja dulu.", "", w)
}
