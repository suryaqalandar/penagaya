package com.penagaya.ui

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.BerkasTabel
import com.penagaya.util.DaftarRhk
import com.penagaya.util.RhkDaftar
import com.penagaya.util.TabelBerkas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Mengambil RHK dari edaran: memilih berkas atau menempel tulisan, lalu lembar, kolom, dan jenjangnya bila perlu, lalu RHK-nya. */
class PengambilRhk(val tahun: Int, simpanan: DaftarRhk.Simpanan?) {
    enum class Tahap { MASUK, TABEL, KOLOM, JENJANG, PILIH }

    var tahap by mutableStateOf(if (simpanan == null) Tahap.MASUK else Tahap.PILIH); private set
    private val jejak = ArrayDeque<Tahap>()
    var teks by mutableStateOf(""); var galat by mutableStateOf<String?>(null); var sibuk by mutableStateOf(false)
    var sumber by mutableStateOf(simpanan?.sumber.orEmpty()); private set
    var tabel by mutableStateOf<List<TabelBerkas>>(emptyList()); private set
    var dipakai by mutableStateOf<TabelBerkas?>(null); private set
    var kolom by mutableStateOf<DaftarRhk.Kolom?>(null); private set
    var jenjang by mutableStateOf<String?>(null); private set
    /** Kolom angka tanpa judul dipakai sebagai target. */
    var tebakan by mutableStateOf(false); private set
    var butir by mutableStateOf(simpanan?.butir.orEmpty()); private set
    var dipilih by mutableStateOf<Set<String>>(emptySet()); private set
    var nomor by mutableStateOf(""); private set
    var nomorHilang by mutableStateOf<List<String>>(emptyList()); private set

    private fun ke(t: Tahap) { jejak.addLast(tahap); tahap = t; galat = null }
    /** false bila sudah di halaman pertama. */
    fun mundur(): Boolean { galat = null; tahap = jejak.removeLastOrNull() ?: return false; return true }
    fun gantiDaftar() { jejak.clear(); jejak.addLast(Tahap.PILIH); tahap = Tahap.MASUK; galat = null }

    fun terima(nama: String, l: List<TabelBerkas>) {
        sumber = DaftarRhk.rapi(nama.replace('_', ' ')); tabel = emptyList(); val kenal = l.filter { !it.tulisan && DaftarRhk.kenali(it) != null }
        if (kenal.size == 1) return pakai(kenal[0])
        if (kenal.size > 1) { tabel = kenal; return ke(Tahap.TABEL) }
        l.firstOrNull { it.tulisan }?.let { t -> DaftarRhk.dariTeks(t.baris.joinToString("\n") { it[0] }).takeIf { it.size >= 2 && l.size == 1 }?.let { return tampilkan(it, null, null, null) } }
        val mungkin = l.filter { !it.tulisan && DaftarRhk.pilihanKolom(it).isNotEmpty() }
        when (mungkin.size) { 0 -> galat = "Tidak ada daftar RHK yang bisa dikenali. Coba salin daftarnya, lalu tempel di sini."; 1 -> pakai(mungkin[0]); else -> { tabel = mungkin; ke(Tahap.TABEL) } }
    }
    fun pakai(t: TabelBerkas) { dipakai = t; val k = DaftarRhk.kenali(t); if (k == null) ke(Tahap.KOLOM) else pakaiKolom(k) }
    fun tunjuk(j: Int) = pakaiKolom(DaftarRhk.tunjuk(dipakai!!, j))
    private fun pakaiKolom(k: DaftarRhk.Kolom) { kolom = k; if (DaftarRhk.jenjang(dipakai!!, k).isNotEmpty()) ke(Tahap.JENJANG) else pilihJenjang(null) }
    fun pilihJenjang(j: String?) { val t = dipakai!!; val k = kolom!!; tebakan = false; val l = DaftarRhk.susun(t, k, j); if (l.isEmpty()) galat = "Belum ada RHK di kolom itu. Pilih kolom yang lain." else tampilkan(l, t, k, j) }
    private fun tampilkan(l: List<RhkDaftar>, t: TabelBerkas?, k: DaftarRhk.Kolom?, j: String?) { dipakai = t; kolom = k; jenjang = j; butir = l; dipilih = emptySet(); nomor = ""; nomorHilang = emptyList(); ke(Tahap.PILIH) }
    fun lanjutTeks() {
        val t = DaftarRhk.tabelDariTeks(teks); if (t != null) return terima("Tempelan", listOf(t))
        val l = DaftarRhk.dariTeks(teks); if (l.isEmpty()) { galat = "Belum ada RHK yang terbaca dari tulisan ini."; return }
        sumber = "Tempelan"; tampilkan(l, null, null, null)
    }
    fun pakaiTebakan(ya: Boolean) { val t = dipakai ?: return; val k = kolom ?: return; tebakan = ya; butir = DaftarRhk.susun(t, k, jenjang, ya) }

    fun ketikNomor(s: String, sudah: Set<String>) {
        nomor = s.take(300); val (ada, tidak) = DaftarRhk.nomor(nomor, butir); nomorHilang = tidak
        dipilih = butir.filter { it.no in ada && it.kunci !in sudah }.map { it.no }.toSet()
    }
    fun ambil(no: String, ya: Boolean) = atur(if (ya) dipilih + no else dipilih - no)
    fun semua(ya: Boolean, sudah: Set<String>) = atur(if (ya) butir.filter { it.kunci !in sudah }.map { it.no }.toSet() else emptySet())
    private fun atur(x: Set<String>) { dipilih = x; nomor = DaftarRhk.ringkas(x, butir); nomorHilang = emptyList() }
    fun pisahkan(no: String) { butir = DaftarRhk.pisahkan(butir, no); atur(dipilih) }
    /** Jenjang dan nama berkasnya, misalnya "Ahli Pertama, edaran.xlsx". */
    val asal get() = listOfNotNull(jenjang, sumber.takeIf { it.isNotBlank() }).joinToString(", ")
    val terpilih get() = butir.filter { it.no in dipilih }

    val judul get() = when (tahap) { Tahap.MASUK -> "Ambil RHK dari Berkas"; Tahap.TABEL -> if (tabel.all { it.nama.startsWith("Tabel ") }) "Pilih Tabel" else "Pilih Lembar"; Tahap.KOLOM -> "Pilih Kolom RHK"; Tahap.JENJANG -> "Pilih Jenjang"; Tahap.PILIH -> "Pilih RHK" }
}

private val JENIS = arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.ms-excel", "application/msword", "application/octet-stream")

/** Berkasnya dibaca sekali lalu ditutup; yang tersimpan hanya daftar RHK-nya. */
@Composable
private fun pemilihBerkas(x: PengambilRhk): () -> Unit {
    val c = LocalContext.current; val s = rememberCoroutineScope()
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u: Uri? ->
        if (u != null) s.launch {
            x.sibuk = true; x.galat = null
            try {
                val (nama, isi) = withContext(Dispatchers.IO) {
                    val n = c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Berkas"
                    n to (c.contentResolver.openInputStream(u)?.use { BerkasTabel.baca(it) } ?: throw BerkasTabel.Ditolak("Berkasnya tidak bisa dibuka."))
                }
                x.terima(nama, isi)
            } catch (e: BerkasTabel.Ditolak) { x.galat = e.message } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { x.galat = "Berkasnya tidak bisa dibuka." } finally { x.sibuk = false }
        }
    }
    return { try { l.launch(JENIS) } catch (_: android.content.ActivityNotFoundException) { x.galat = "Tidak ada aplikasi untuk memilih berkas di perangkat ini." } }
}

@Composable
internal fun SkpAmbilRhk(k: SkpKendali, x: PengambilRhk, isDark: Boolean, w: SkpWarna) = when (x.tahap) {
    PengambilRhk.Tahap.MASUK -> AmbilMasuk(x, isDark, w)
    PengambilRhk.Tahap.TABEL -> AmbilTabel(x, w)
    PengambilRhk.Tahap.KOLOM -> AmbilKolom(x, w)
    PengambilRhk.Tahap.JENJANG -> AmbilJenjang(x, w)
    PengambilRhk.Tahap.PILIH -> AmbilPilih(k, x, isDark, w)
}

@Composable
private fun Galat(x: PengambilRhk, w: SkpWarna) { x.galat?.let { Kecil(it, w, Modifier.padding(top = 12.dp), warna = w.kurang) } }

@Composable
private fun AmbilMasuk(x: PengambilRhk, isDark: Boolean, w: SkpWarna) {
    val c = LocalContext.current; val pilih = pemilihBerkas(x)
    Kecil("Ambil dari edaran Excel (.xlsx) atau Word (.docx). Berkasnya hanya dibaca, tidak disimpan di Penagaya.", w, Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(14.dp))
    KotakRhk(w) {
        Row(Modifier.fillMaxWidth().clickable(!x.sibuk, role = Role.Button, onClick = pilih).heightIn(min = 66.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            KotakIkon(Icons.Outlined.UploadFile, w.aksen, isDark)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(if (x.sibuk) "Membaca Berkas…" else "Pilih Berkas", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text("Excel atau Word", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
            PanahKanan(w)
        }
    }
    JudulBagian("Atau Tempel Tulisannya", w, 22.dp)
    Kolom(x.teks, { x.teks = it.take(100_000); x.galat = null }, w, "Salin daftar RHK dari WA atau dokumen lain, lalu tempel di sini", false, uraian = "Daftar RHK")
    TombolDatar({
        if (x.teks.isNotEmpty()) x.teks = ""
        else (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString()?.trim().orEmpty().let { if (it.isEmpty()) PortalSnack.show("Belum ada tulisan yang disalin") else x.teks = it.take(100_000) }
        x.galat = null
    }, isDark, Modifier.fillMaxWidth().padding(top = 10.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol(if (x.teks.isEmpty()) "Tempel" else "Kosongkan") }
    Galat(x, w)
}

/** Baris pilihan: judul, keterangan, panah. */
@Composable
private fun BarisPilih(judul: String, ket: String, w: SkpWarna, onClick: () -> Unit) = KotakRhk(w) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 62.dp).padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) { Text(judul, color = w.teks, fontSize = 15.sp, lineHeight = 21.sp); if (ket.isNotEmpty()) Text(ket, color = w.redup, fontSize = 13.sp, lineHeight = 18.5.sp) }
        PanahKanan(w)
    }
}

@Composable
private fun AmbilTabel(x: PengambilRhk, w: SkpWarna) {
    Kecil("Daftar RHK-nya ada di mana?", w, Modifier.padding(top = 4.dp, bottom = 14.dp))
    x.tabel.forEachIndexed { i, t ->
        if (i > 0) Spacer(Modifier.height(8.dp))
        val n = remember(t) { DaftarRhk.kenali(t)?.let { DaftarRhk.susun(t, it, null).size } }
        BarisPilih(t.nama, if (n != null) "$n RHK" else "${t.baris.size} baris", w) { x.pakai(t) }
    }
    Galat(x, w)
}

@Composable
private fun AmbilKolom(x: PengambilRhk, w: SkpWarna) {
    Kecil("Judul kolom RHK-nya belum dikenali. Ketuk kolom yang berisi Rencana Hasil Kerja.", w, Modifier.padding(top = 4.dp, bottom = 14.dp))
    val l = remember(x.dipakai) { x.dipakai?.let { DaftarRhk.pilihanKolom(it) }.orEmpty() }
    l.forEachIndexed { i, (j, judul, contoh) -> if (i > 0) Spacer(Modifier.height(8.dp)); BarisPilih(judul, contoh, w) { x.tunjuk(j) } }
    Galat(x, w)
}

@Composable
private fun AmbilJenjang(x: PengambilRhk, w: SkpWarna) {
    Kecil("Daftar ini memuat beberapa jenjang. Yang ditampilkan nanti hanya RHK, satuan, dan target untuk jenjang Anda.", w, Modifier.padding(top = 4.dp, bottom = 14.dp))
    val l = remember(x.dipakai, x.kolom) { DaftarRhk.jenjang(x.dipakai!!, x.kolom!!) }
    l.forEachIndexed { i, (nama, n) -> if (i > 0) Spacer(Modifier.height(8.dp)); BarisPilih(nama, "$n RHK", w) { x.pilihJenjang(nama) } }
    Galat(x, w)
}

@Composable
private fun AmbilPilih(k: SkpKendali, x: PengambilRhk, isDark: Boolean, w: SkpWarna) {
    val susun = k.susun(x.tahun); val sudah = remember(susun) { susun.map { DaftarRhk.kunci(it.rhk) }.toSet() }; val bisa = x.butir.count { it.kunci !in sudah }
    Kecil(x.asal, w, Modifier.padding(top = 4.dp))
    // Di atas, supaya tidak perlu menggulir melewati semua RHK. Yang baru dibaca belum tersimpan, jadi belum ada yang dihapus
    var hapus by remember { mutableStateOf(false) }
    FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TeksKetuk("Ganti Daftar", w) { x.gantiDaftar() }
        if (k.daftarRhk(x.tahun) != null) TeksKetuk("Hapus Daftar", w) { hapus = true }
    }
    if (hapus) LembarHapusDaftar(k, x.tahun, isDark, w) { hapus = false }
    // Kolom angka tanpa judul sering berarti target yang ditambahkan sendiri; ditanyakan, bukan ditebak
    x.kolom?.tebakan?.takeIf { x.dipakai != null }?.let { j ->
        val contoh = remember(x.dipakai, j) { x.dipakai!!.baris.drop(x.kolom!!.kepala + 1).map { it.getOrElse(j) { "" }.trim() }.filter { it.toIntOrNull() != null }.distinct().take(4).joinToString(", ") }
        Spacer(Modifier.height(12.dp))
        KotakRhk(w, PaddingValues(start = 14.dp, end = 14.dp)) {
            @Composable fun kiri(m: Modifier) = Column(m.padding(vertical = 11.dp)) { Text("Kolom Tanpa Judul", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text(if (x.tebakan) "Dipakai sebagai target setahun." else "Isinya $contoh. Apakah ini target setahun?", color = w.redup, fontSize = 13.sp, lineHeight = 18.5.sp) }
            if (hurufBesar()) Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); TombolBaris(if (x.tebakan) "Batal" else "Pakai", isDark) { x.pakaiTebakan(!x.tebakan) } }
            else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f).padding(end = 10.dp)); TombolBaris(if (x.tebakan) "Batal" else "Pakai", isDark) { x.pakaiTebakan(!x.tebakan) } }
        }
    }
    JudulBagian("Nomor yang Diambil", w, 20.dp)
    Kolom(x.nomor, { x.ketikNomor(it, sudah) }, w, contohNomor(x.butir), x.nomorHilang.isNotEmpty(), sebaris = true, uraian = "Nomor yang diambil")
    if (x.nomorHilang.isNotEmpty()) Kecil("Nomor ${x.nomorHilang.take(5).joinToString(", ")} tidak ada di daftar.", w, Modifier.padding(top = 6.dp), warna = w.kurang)
    else Kecil("Atau ketuk Ambil satu per satu.", w, Modifier.padding(top = 6.dp))
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${x.dipilih.size} dari $bisa RHK diambil", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f).padding(end = 10.dp))
        val penuh = bisa > 0 && x.dipilih.size == bisa
        TeksKetuk(if (penuh) "Lewati Semua" else "Ambil Semua", w) { x.semua(!penuh, sudah) }
    }
    x.butir.forEachIndexed { i, b -> if (i > 0) Spacer(Modifier.height(8.dp)); BarisDaftar(b, b.no in x.dipilih, b.kunci in sudah, isDark, w, { x.pisahkan(b.no) }) { x.ambil(b.no, it) } }
}
private fun contohNomor(l: List<RhkDaftar>) = if (l.size < 6) "Misalnya ${l.take(2).joinToString(", ") { it.no }}" else "Misalnya ${l[0].no}, ${l[2].no}-${l[5].no}"

@Composable
private fun BarisDaftar(b: RhkDaftar, diambil: Boolean, sudah: Boolean, isDark: Boolean, w: SkpWarna, onPisah: () -> Unit, onAmbil: (Boolean) -> Unit) = KotakRhk(w) {
    val target = remember(b) { DaftarRhk.rencana(b).let { it.aspek("Kuantitas").target.ifEmpty { it.catatan.replaceFirstChar(Char::uppercase) } } }
    // RHK di edaran sering panjang: di HP kalimatnya memakai seluruh lebar dan tombolnya di bawahnya, sama untuk semua RHK
    val atas = !hurufBesar() && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600; val panjang = atas && !sudah
    @Composable fun kiri(m: Modifier) = Row(m.heightIn(min = 62.dp).padding(top = 11.dp, bottom = if (panjang) 6.dp else 11.dp), verticalAlignment = if (atas) Alignment.Top else Alignment.CenterVertically) {
        // Nomor dari daftar kantor, bukan nomor RHK-nya: abu-abu, tidak berwarna seperti nomor di SKP
        Box(Modifier.widthIn(min = 34.dp).heightIn(min = 34.dp).background(w.netralBg, RoundedCornerShape(9.dp)).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { Text(b.no, color = w.redup, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false) }
        Column(Modifier.weight(1f).padding(start = 10.dp, end = if (panjang) 0.dp else 10.dp, top = if (atas) 6.dp else 0.dp)) {
            Text(b.rhk, color = if (sudah) w.redup else w.teks, fontSize = 14.5.sp, lineHeight = 20.5.sp)
            if (sudah) Text("Sudah ada di Susun RHK", color = w.baik, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
            else if (target.isNotEmpty() && !panjang) Text(target, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
            if (b.potongan.size > 1 && !sudah) { Text("Digabung dari ${b.potongan.size} baris", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp)); TeksKetuk("Pisahkan", w, onClick = onPisah) }
        }
    }
    @Composable fun pil() = TombolAmbil(b, diambil, isDark, w, onAmbil)
    if (sudah) kiri(Modifier.fillMaxWidth())
    else if (hurufBesar()) Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalAlignment = Alignment.End) { kiri(Modifier.fillMaxWidth()); pil() }
    else if (panjang) Column(Modifier.fillMaxWidth().padding(bottom = 11.dp)) { kiri(Modifier.fillMaxWidth()); Row(Modifier.fillMaxWidth().padding(start = 44.dp), verticalAlignment = Alignment.CenterVertically) { Text(target, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f).padding(end = 10.dp)); pil() } }
    else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { kiri(Modifier.weight(1f)); pil() }
}

@Composable
private fun TombolAmbil(b: RhkDaftar, diambil: Boolean, isDark: Boolean, w: SkpWarna, onAmbil: (Boolean) -> Unit) =
    Row(Modifier.width(lebarKanan()).heightIn(min = 40.dp).then(if (diambil) Modifier.tombolDatar(PIL, isDark, ditandai = true) else Modifier.tombolLembut(PIL, isDark)).toggleable(diambil, role = Role.Checkbox, onValueChange = onAmbil).semantics { contentDescription = "Ambil RHK ${b.no}" }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (diambil) Icon(Icons.Outlined.Check, null, tint = w.aksen, modifier = Modifier.padding(end = 4.dp).size(17.dp))
        Text(if (diambil) "Diambil" else "Ambil", color = if (diambil) w.aksen else WarnaTombol.teks(isDark), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, modifier = Modifier.hurufTengah(14.sp))
    }

@Composable
internal fun BilahAmbil(k: SkpKendali, x: PengambilRhk, isDark: Boolean, w: SkpWarna) {
    when (x.tahap) {
        PengambilRhk.Tahap.MASUK -> if (x.teks.isNotBlank()) BilahBawah(w) {
            val n = remember(x.teks) { if (DaftarRhk.tabelDariTeks(x.teks) != null) null else DaftarRhk.dariTeks(x.teks).size }
            TombolTimbul({ x.lanjutTeks() }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = n != 0, isi = ISI_TOMBOL) { TeksTombol("Lanjut", timbul = n != 0) }
            KetBawah(if (n == null) "Tabel terbaca." else if (n == 0) "" else "$n RHK terbaca.", if (n == 0) "Belum ada RHK yang terbaca." else "", w)
        }
        PengambilRhk.Tahap.PILIH -> BilahBawah(w) {
            val n = x.dipilih.size; val sisa = remember(x.butir, x.dipilih, k.susun(x.tahun)) { val s = k.susun(x.tahun).map { DaftarRhk.kunci(it.rhk) }.toSet(); x.butir.count { it.kunci !in s && it.no !in x.dipilih } }
            TombolTimbul({ k.masukkanRencana(x) }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = n > 0, isi = ISI_TOMBOL) { TeksTombol(if (n == 0) "Masukkan RHK" else "Masukkan $n RHK", timbul = n > 0) }
            KetBawah(if (n == 0) "Pilih RHK yang akan dikerjakan." else if (sisa > 0) "$sisa lainnya tetap tersimpan di daftar." else "", "", w)
        }
        else -> Unit
    }
}

@Composable
private fun LembarHapusDaftar(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna, onTutup: () -> Unit) =
    Lembar("Hapus Daftar dari Berkas?", isDark, w, onTutup, tutup = "Batal", utama = "Hapus", onUtama = { onTutup(); k.hapusDaftar(tahun) }) {
        Kecil(if (k.susun(tahun).isEmpty()) "Daftarnya bisa diambil lagi dari berkasnya." else "RHK yang sudah masuk ke Susun RHK tidak ikut terhapus. Daftarnya bisa diambil lagi dari berkasnya.", w, Modifier.padding(top = 10.dp))
    }

/** Sisa daftar yang belum diambil, di Susun RHK. */
@Composable
internal fun KotakDaftar(k: SkpKendali, tahun: Int, isDark: Boolean, w: SkpWarna) {
    val d = k.daftarRhk(tahun) ?: return; val susun = k.susun(tahun)
    val sisa = remember(d, susun) { val s = susun.map { DaftarRhk.kunci(it.rhk) }.toSet(); d.butir.count { it.kunci !in s } }
    var hapus by remember { mutableStateOf(false) }; if (hapus) LembarHapusDaftar(k, tahun, isDark, w) { hapus = false }
    KotakRhk(w) { Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Buka daftar RHK") { k.bukaAmbil(tahun) }.heightIn(min = 62.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        KotakIkon(Icons.AutoMirrored.Outlined.FormatListBulleted, w.aksen, isDark)
        Column(Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)) { Text("Daftar RHK dari Berkas", color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp); Text(if (sisa == 0) "Semuanya sudah diambil" else "$sisa RHK belum diambil", color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp) }
        IconButton({ hapus = true }, Modifier.size(48.dp)) { Icon(Icons.Outlined.DeleteOutline, "Hapus daftar RHK dari berkas", tint = w.redup, modifier = Modifier.size(22.dp)) }
        PanahKanan(w)
    } }
}
