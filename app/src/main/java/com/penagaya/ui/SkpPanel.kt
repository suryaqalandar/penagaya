package com.penagaya.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.SkpHalaman
import com.penagaya.util.SkpLaporan
import com.penagaya.util.SkpLangkah
import com.penagaya.util.SkpMesin
import com.penagaya.util.SkpMesin.Tahap
import com.penagaya.util.SkpPerintah
import com.penagaya.util.SkpSemua
import com.penagaya.util.SkpSimpanan
import com.penagaya.util.SkpTugas
import com.penagaya.util.gabung
import com.penagaya.util.denganInduk
import com.penagaya.util.tambahPeriode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.coroutines.resume

/**
 * Keadaan fitur SKP: ringkasan di perangkat, halaman yang tampil, dan tugas yang sedang berjalan di e-Kinerja.
 * Portal ASN Digital tetap hidup di balik halaman SKP, sehingga cukup masuk (dan OTP) sekali.
 */
class SkpKendali(private val app: Context, awal: SkpSemua, dariPortal: Boolean) {
    var data by mutableStateOf(awal); private set
    var portal by mutableStateOf(dariPortal)
    var lembar by mutableStateOf(!dariPortal)
    var mesin by mutableStateOf<SkpMesin?>(null); private set
    var tampilan by mutableStateOf<SkpTampilan?>(null); private set
    /** Keterangan di bawah penanda header sedang terbuka. */
    var infoBuka by mutableStateOf(false)

    // Halaman SKP yang sedang dibuka: tahun, periode, lalu satu RHK
    var tahunPilih by mutableStateOf<LocalDate?>(null)
    var periodePilih by mutableStateOf<Pair<LocalDate, LocalDate>?>(null)
    var rhkPilih by mutableStateOf<Pair<String, String>?>(null)
    /** Isian yang sedang disiapkan, per RHK. Kuncinya memuat isi RHK, jadi draf lama gugur sendiri sesudah RHK-nya berubah. */
    val draf = androidx.compose.runtime.mutableStateMapOf<Any, com.penagaya.util.SkpIsian>()
    /** Sedang menampilkan contoh; tidak ada yang dibuka atau disimpan. */
    var contoh by mutableStateOf<SkpSemua?>(null)
    val tampil get() = contoh ?: data
    /** Tanggal yang dianggap hari ini selama uji coba ([bukaUji]). */
    var hariContoh by mutableStateOf<LocalDate?>(null); private set
    /**
     * Hanya dipakai uji otomatis, tidak ada tombolnya di aplikasi: RHK yang disusun pengguna dianggap sudah disetujui dan sudah masuk Triwulan 1, lalu halaman-halamannya sama
     * persis dengan di rilis. Folder dibuat sungguhan di Drive, tetapi tidak ada yang disimpan ke data SKP atau e-Kinerja.
     */
    internal fun bukaUji(tahun: Int) {
        tutupContoh(); susunTahun = null; susunKe = null; susunLampiran = false; ambil = null; siapIsi = null; tahunPilih = null; utamaTahun = emptyMap(); folderRhk = emptyMap()
        contoh = com.penagaya.util.SkpSusun.tiruan(susun(tahun), tahun); hariContoh = LocalDate.of(tahun, 3, 25)
    }
    fun tutupContoh() {
        contoh = null; hariContoh = null; folder = null; periodePilih = null; rhkPilih = null; buatPilih = null; cocok = null; draf.clear(); drafAksi.clear()
        utamaTahun = petaSetelan("folder_utama_tahun"); folderRhk = petaSetelan("folder_rhk"); namaFolder = petaSetelan("folder_nama"); isi = null
    }
    /** Sebutan pendek tiap RHK, mis. "RKT/RKO". Yang dipakai bila RHK-nya ada di beberapa tahun: tahun terbaru. */
    private val sebutan by androidx.compose.runtime.derivedStateOf { tampil.tahun.asReversed().flatMap { com.penagaya.util.Skp.sebutan(it, tampil.khas).toList() }.toMap() }
    private val warna by androidx.compose.runtime.derivedStateOf { tampil.tahun.asReversed().flatMap { com.penagaya.util.Skp.warna(it).toList() }.toMap() }
    /** RHK yang baru disusun di Penagaya belum ada di ringkasan e-Kinerja: nama dan warnanya dari susunannya sendiri. */
    private val susunanRapi by androidx.compose.runtime.derivedStateOf { susunan.values.map { l -> l.mapIndexed { i, r -> r.rhk(i + 1) } }.flatMap { l -> val n = com.penagaya.util.Skp.sebutan(l); l.mapIndexed { i, r -> r.kunci to (n[r.kunci].orEmpty() to i) } }.toMap() }
    fun namaSusun(r: com.penagaya.util.SkpRhk): String = susunanRapi[r.kunci]?.first?.ifBlank { null } ?: nama(r)
    fun nama(r: com.penagaya.util.SkpRhk): String = sebutan[r.kunci] ?: com.penagaya.util.Skp.sebutan(listOf(r)).getValue(r.kunci)
    fun sebut(r: com.penagaya.util.SkpRhk) = "RHK ${nama(r)}"
    /** Sebutan bawaan, sebelum diganti pengguna. */
    fun bawaan(r: com.penagaya.util.SkpRhk): String = tampil.tahun.firstNotNullOfOrNull { com.penagaya.util.Skp.sebutan(it)[r.kunci] } ?: com.penagaya.util.Skp.sebutan(listOf(r)).getValue(r.kunci)
    private val nomorAsli by androidx.compose.runtime.derivedStateOf { tampil.tahun.asReversed().flatMap { t -> t.susunan.map { it.kunci to it.no } }.toMap() }
    /** Nomor di Detil SKP. e-Kinerja menomori ulang RHK di tiap triwulan, jadi nomor periodenya hanya dipakai untuk mencari barisnya. */
    fun nomor(r: com.penagaya.util.SkpRhk): String = nomorAsli[r.kunci]?.takeIf { it.isNotBlank() } ?: r.no
    /** Nomor warna pastel RHK ini, sama di semua periode. */
    fun warna(r: com.penagaya.util.SkpRhk): Int = warna[r.kunci] ?: 0
    /** Nama pilihan pengguna; kosong berarti kembali ke bawaan. Hanya di Penagaya, tidak dikirim ke e-Kinerja. */
    fun aturKhas(r: com.penagaya.util.SkpRhk, x: com.penagaya.util.SkpKhas) {
        fun SkpSemua.dengan() = copy(khas = if (x == com.penagaya.util.SkpKhas()) khas - r.kunci else khas + (r.kunci to x))
        if (contoh != null) contoh = contoh?.dengan() else if (data.dengan() != data) { data = data.dengan(); khasBaru = true }
    }
    private var khasBaru = false
    fun simpanKhas() { if (khasBaru) { khasBaru = false; SkpSimpanan.simpan(app, data) } }

    /** Periode yang sedang disiapkan untuk dibuat (atau dilengkapi rencana aksinya). */
    var buatPilih by mutableStateOf<Pair<LocalDate, LocalDate>?>(null)
    /** SKP tahun baru yang sedang disiapkan. Pendekatan kosong berarti belum dipilih. */
    data class Rancangan(val awal: LocalDate, val akhir: LocalDate, val pendekatan: String)
    var rancangan by mutableStateOf<Rancangan?>(null)
    fun siapkanSkp(hariIni: LocalDate) {
        val y = com.penagaya.util.Skp.tahunBuat(data, hariIni)
        rancangan = Rancangan(com.penagaya.util.Skp.awalBuat(data, y), LocalDate.of(y, 12, 31), com.penagaya.util.Skp.pendekatanTerakhir(data)?.pendekatan.orEmpty())
    }
    /** Perubahan pengguna pada usulan rencana aksi. */
    val drafAksi = androidx.compose.runtime.mutableStateMapOf<Any, com.penagaya.util.SkpUsulAksi>()

    /** OK Otomatis: Penagaya yang menekan OK di formulir yang sudah terisi. Bawaannya mati. */
    var okOtomatis by mutableStateOf(app.getSharedPreferences("skp", Context.MODE_PRIVATE).getBoolean("okOtomatis", false)); private set
    fun aturOk(nyala: Boolean) { okOtomatis = nyala; app.getSharedPreferences("skp", Context.MODE_PRIVATE).edit().putBoolean("okOtomatis", nyala).apply() }

    // ---------- Folder Google Drive ----------
    private val setelan = app.getSharedPreferences("skp", Context.MODE_PRIVATE)
    private fun petaSetelan(nama: String): Map<String, String> = try { org.json.JSONObject(setelan.getString(nama, "{}")!!).let { o -> o.keys().asSequence().associateWith { o.getString(it) } } } catch (_: Exception) { emptyMap() }
    /** Selama menampilkan contoh, pilihan folder hanya diingat di layar. */
    private fun simpanSetelan(nama: String, isi: String) { if (contoh == null) setelan.edit().putString(nama, isi).apply() }
    /** Kebiasaan folder: pilihan pengguna, atau null bila masih ditebak dari periode yang sudah ada. */
    var folderPilihan by mutableStateOf(if (setelan.contains("folder_tetap")) setelan.getBoolean("folder_tetap", true) else null); private set
    /** "Tetap Sama": folder terakhir dipakai lagi walau riwayatnya berganti, dan tidak ditanyakan lagi. */
    var folderTegas by mutableStateOf(setelan.getBoolean("folder_tegas", false)); private set
    /** Drive dibuka dari folder ini bila sudah ditentukan. */
    private var utamaTahun by mutableStateOf(petaSetelan("folder_utama_tahun"))
    /** Folder Utama milik tahun SKP itu saja: SKP tahun baru tidak memakai, dan tidak mengganti, milik tahun lalu. */
    fun folderUtama(t: com.penagaya.util.SkpTahun?) = t?.let { utamaTahun["${it.awal.year}"] }.orEmpty()
    private fun simpanUtama(tahun: Int, url: String) { utamaTahun = utamaTahun + ("$tahun" to url); simpanSetelan("folder_utama_tahun", org.json.JSONObject(utamaTahun).toString()) }
    init {
        // Versi sebelumnya menyimpan satu Folder Utama untuk semua tahun: itu milik SKP terakhir yang dibaca
        setelan.getString("folder_utama", "").orEmpty().let { lama ->
            if (lama.isNotBlank() && utamaTahun.isEmpty()) simpanUtama(awal.tahun.maxOfOrNull { it.awal.year } ?: LocalDate.now().year, lama)
            if (setelan.contains("folder_utama")) setelan.edit().remove("folder_utama").apply()
        }
    }
    fun folderTetap(t: com.penagaya.util.SkpTahun?) = folderPilihan ?: t?.let(com.penagaya.util.Skp::tebakFolderTetap) ?: true
    /** Isian awal satu RHK. Folder lama tidak dipasang bila folder RHK itu biasa berganti, kecuali pengguna menegaskannya. */
    fun isianAwal(t: com.penagaya.util.SkpTahun, p: com.penagaya.util.SkpPeriode, r: com.penagaya.util.SkpRhk) =
        isianTanpaCocok(t, p, r).let { i -> if (i.url.isBlank()) i.copy(url = folderRhk[kunciFolder(t, r)].orEmpty()) else i }
    private fun isianTanpaCocok(t: com.penagaya.util.SkpTahun, p: com.penagaya.util.SkpPeriode, r: com.penagaya.util.SkpRhk) =
        com.penagaya.util.Skp.isianAwal(t, p, r, folderTetap(t) && (folderTegas || !com.penagaya.util.Skp.folderBerganti(t, p, r)))

    /** Folder hasil pencocokan dari Folder Utama, per tahun dan RHK. Hanya mengisi yang belum punya tautan. */
    var folderRhk by mutableStateOf(petaSetelan("folder_rhk")); private set
    private fun kunciFolder(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk) = "${t.awal}|${r.kunci}"
    fun folderCocok(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk) = folderRhk[kunciFolder(t, r)].orEmpty()
    /** Memasang pilihan di halaman Cocokkan Folder; yang tidak dipilih dilepas lagi. */
    fun pasangFolder(t: com.penagaya.util.SkpTahun, c: PencocokFolder) = sesuaikanDraf {
        c.pilihan.values.forEach { catatNama(com.penagaya.util.PilihDrive.Hasil(it.url, it.nama)) }
        simpanFolderRhk(folderRhk - c.rhk.map { kunciFolder(t, it) }.toSet() + c.rhk.mapNotNull { r -> c.pilihan[r.kunci]?.let { kunciFolder(t, r) to it.url } })
    }
    fun bukaCocok(t: com.penagaya.util.SkpTahun) { val perlu = perluFolder(t); cocok = PencocokFolder(perlu, com.penagaya.util.Skp.rhkSetahun(t).filter { x -> perlu.none { it.kunci == x.kunci } }) }
    private fun simpanFolderRhk(x: Map<String, String>) { folderRhk = x; simpanSetelan("folder_rhk", org.json.JSONObject(x).toString()) }
    /** RHK setahun yang di salah satu periodenya belum punya tautan, tanpa menghitung hasil pencocokan. Periode yang memang tidak perlu diisi (target setahunnya sudah tercapai di periode lain) dilewati. */
    fun perluFolder(t: com.penagaya.util.SkpTahun): List<com.penagaya.util.SkpRhk> = com.penagaya.util.Skp.rhkSetahun(t).filter { x ->
        t.periode.none { p -> p.rhk.orEmpty().any { it.kunci == x.kunci } } || t.periode.any { p -> p.rhk.orEmpty().any { r -> r.kunci == x.kunci && r.aspek.any { it.bukti.isEmpty() } && !com.penagaya.util.Skp.cukup(t.periode, p, r) && isianTanpaCocok(t, p, r).url.isBlank() && (draf[Triple(p.awal, p.akhir, r)]?.url.orEmpty().let { it.isBlank() || it == folderCocok(t, r) }) } }
    }
    /** Halaman Cocokkan Folder yang sedang terbuka. */
    var cocok by mutableStateOf<PencocokFolder?>(null)
    /** Folder Utama baru saja dipilih: dialog foldernya dibuka lagi, supaya pencocokannya langsung terlihat. */
    var bukaFolder by mutableStateOf(false)
    /** Isi Folder Utama yang terakhir dibaca, beserta alamatnya; dibaca ulang bila foldernya berganti. */
    private var isi by mutableStateOf<Pair<String, com.penagaya.util.IsiDrive.Hasil>?>(null)
    fun isiUtama(t: com.penagaya.util.SkpTahun?) = isi?.takeIf { it.first == folderUtama(t) }?.second
    fun lupakanIsi() { isi = null }
    suspend fun bacaUtama(t: com.penagaya.util.SkpTahun?) {
        val u = folderUtama(t); val h = com.penagaya.util.IsiDrive.baca(u); if (u != folderUtama(t)) return
        if (h is com.penagaya.util.IsiDrive.Hasil.Ada && namaFolder(u).isBlank()) catatNama(com.penagaya.util.PilihDrive.Hasil(u, h.nama))
        isi = u to h
    }
    /** Mengganti kebiasaan folder. Jumlah dan isian lain yang sudah disiapkan tidak hilang; hanya tautan yang belum diubah pengguna yang menyesuaikan. */
    fun aturFolder(tetap: Boolean, tegas: Boolean) = sesuaikanDraf {
        folderPilihan = tetap; folderTegas = tegas; setelan.edit().putBoolean("folder_tetap", tetap).putBoolean("folder_tegas", tegas).apply()
    }
    private fun sesuaikanDraf(ubah: () -> Unit) {
        val draf0 = draf.entries.mapNotNull { (kunci, i) ->
            val x = kunci as? Triple<*, *, *> ?: return@mapNotNull null; val r = x.third as? com.penagaya.util.SkpRhk ?: return@mapNotNull null
            tampil.tahun.firstNotNullOfOrNull { t -> t.periode.firstOrNull { it.awal == x.first && it.akhir == x.second && it.rhk?.contains(r) == true }?.let { t to it } }?.let { (t, p) -> Triple(kunci, i to isianAwal(t, p, r).url) { isianAwal(t, p, r).url } }
        }
        ubah()
        draf0.forEach { (kunci, x, baru) -> val (i, lama) = x; if (i.url == lama) draf[kunci] = i.copy(url = baru()) }
    }
    // ---------- Membuat folder di Drive ----------

    val bisaBuatFolder get() = com.penagaya.util.FolderDrive.TERBIT
    // ---------- Simpan PDF ke folder RHK ----------
    /** Folder RHK ini di Drive, hanya bila Penagaya yang membuatnya: izin Google-nya tidak berlaku untuk folder lain. */
    fun folderKirim(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk): String? = folderCocok(t, r).takeIf { it.isNotBlank() && com.penagaya.util.Skp.kodeTautan(it) in setelan.getStringSet("folder_milik", emptySet()).orEmpty() }?.substringAfter("/folders/")?.substringBefore('?')?.ifBlank { null }
    /** RHK yang terakhir dipakai di Simpan PDF. */
    val rhkKirim: String get() = setelan.getString("rhk_kirim", "").orEmpty()
    fun ingatKirim(r: com.penagaya.util.SkpRhk) { setelan.edit().putString("rhk_kirim", r.kunci).apply() }

    // ---------- Jumlah berkas bukti dukung di Drive ----------
    // Semua berkas di folder bukti dukung, apa pun formatnya dan siapa pun yang mengunggah; dibaca lewat link-nya, lalu disimpan di HP supaya tetap tampil tanpa internet
    private var isiFolder by mutableStateOf(com.penagaya.util.HitungBukti.baca(app))
    private fun kode(url: String) = if (com.penagaya.util.IsiDrive.alamat(url) == null) null else com.penagaya.util.Skp.kodeTautan(url).ifBlank { null }
    private fun tautanBukti(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk) = t.periode.flatMap { p -> p.rhk.orEmpty().filter { it.kunci == r.kunci }.flatMap { x -> x.aspek.flatMap { a -> a.bukti.map { p to it.url } } } }
    private fun folderBukti(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk): List<String> = (listOf(folderCocok(t, r)) + tautanBukti(t, r).map { it.second }).filter { kode(it) != null }.distinctBy(::kode)
    private fun isi(url: List<String>) = url.map { isiFolder[kode(it)] ?: return null }.takeIf { it.isNotEmpty() }
    /** Seluruh isi folder RHK ini. Null bila belum punya folder atau belum terbaca: yang tidak diketahui tidak ditulis nol. */
    fun jumlahBukti(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk): Int? = if (contoh != null) null else isi(folderBukti(t, r))?.takeIf { l -> l.any { it.terbuka } }?.flatMap { it.berkas }?.distinctBy { it.id }?.size
    /** Berkas untuk kegiatan [a] sampai [z]. Folder yang hanya dipakai di satu triwulan dihitung utuh; folder setahun dipilah menurut tanggal berkasnya. [url]: folder yang sedang dipasang di periode itu. */
    fun jumlahBukti(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk, a: LocalDate, z: LocalDate, url: String = ""): Int? {
        if (contoh != null) return null
        val semua = (folderBukti(t, r) + url).filter { kode(it) != null }.distinctBy(::kode); if (semua.isEmpty()) return null
        if (a <= t.awal && z >= t.akhir) return isi(semua)?.takeIf { l -> l.any { it.terbuka } }?.flatMap { it.berkas }?.distinctBy { it.id }?.size
        val sendiri = url.ifBlank { tautanBukti(t, r).firstOrNull { it.first.sama(a, z) }?.second.orEmpty() }
        if (khususPeriode(t, r, a, z, sendiri)) return isiFolder[kode(sendiri)]?.takeIf { it.terbuka }?.berkas?.size
        return isi(semua)?.takeIf { l -> l.any { it.terbuka } }?.flatMap { it.berkas }?.distinctBy { it.id }?.count { b -> b.tanggal?.let { it in a..z } == true }
    }
    private fun khususPeriode(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk, a: LocalDate, z: LocalDate, url: String): Boolean {
        val c = kode(url) ?: return false; return !folderTetap(t) && kode(folderCocok(t, r)) != c && tautanBukti(t, r).none { (p, u) -> !p.sama(a, z) && !com.penagaya.util.tahunan(p.awal, p.akhir) && kode(u) == c }
    }
    /** Ada folder RHK ini yang tidak bisa dibuka lewat link, jadi atasan juga tidak bisa membukanya. */
    fun buktiTertutup(t: com.penagaya.util.SkpTahun, r: com.penagaya.util.SkpRhk, url: String = "") = contoh == null && (folderBukti(t, r) + url).any { isiFolder[kode(it)]?.terbuka == false }
    /** Membaca ulang isi folder yang sudah lama tidak dibaca, beberapa sekaligus. Yang gagal karena jaringan tetap memakai hitungan terakhir. */
    suspend fun segarkanBukti(t: com.penagaya.util.SkpTahun, tambahan: List<String> = emptyList(), semua: Boolean = false) {
        if (contoh != null) return
        val kini = System.currentTimeMillis(); val perlu = (com.penagaya.util.Skp.rhkSetahun(t).flatMap { folderBukti(t, it) } + tambahan).filter { kode(it) != null }.distinctBy(::kode).filter { u -> semua || isiFolder[kode(u)].let { it == null || kini - it.dibaca !in 0..600_000 } }
        if (perlu.isEmpty()) return
        val pintu = kotlinx.coroutines.sync.Semaphore(4)
        kotlinx.coroutines.coroutineScope { perlu.forEach { u -> launch { pintu.acquire(); try { com.penagaya.util.HitungBukti.hitung(u, t.awal.year)?.let { synchronized(pintu) { isiFolder = isiFolder + (kode(u)!! to it) } } } finally { pintu.release() } } } }
        com.penagaya.util.HitungBukti.simpan(app, isiFolder)
    }

    /** RHK setahun yang belum punya tautan, juga belum dari hasil pencocokan atau buatan Penagaya. */
    fun tanpaFolder(t: com.penagaya.util.SkpTahun) = perluFolder(t).filter { folderCocok(t, it).isBlank() }
    /** Ditawari membuat folder (bukan untuk yang foldernya dipilih tiap triwulan): SKP-nya baru dan belum satu pun RHK punya folder, atau folder buatan Penagaya tahun itu belum lengkap. */
    fun folderBelumAda(t: com.penagaya.util.SkpTahun) = bisaBuatFolder && (folderPilihan != false || buatan(t.awal.year) != null) && tanpaFolder(t).let { l -> l.isNotEmpty() && (buatan(t.awal.year) != null ||
        l.size == com.penagaya.util.Skp.rhkSetahun(t).size && t.periode.all { p -> p.rhk.orEmpty().all { r -> r.aspek.all { a -> a.bukti.none { it.url.isNotBlank() } } } }) }
    /** Halaman Buat Folder yang sedang terbuka. */
    var folder by mutableStateOf<PembuatFolder?>(null)
    /** Folder Utama buatan Penagaya, per tahun SKP. */
    private var buatan = emptyMap<Int, com.penagaya.util.FolderDrive.Folder>()
    private fun buatan(tahun: Int) = buatan[tahun] ?: setelan.getString("folder_buatan_$tahun", null)?.takeIf { contoh == null }?.let { com.penagaya.util.FolderDrive.Folder(it, namaFolder("https://drive.google.com/drive/folders/$it")) }
    /** Hanya untuk RHK yang foldernya belum ada. Folder dari uji coba ditandai lain, supaya tidak terpakai di SKP yang sebenarnya. */
    fun siapkanFolder(t: com.penagaya.util.SkpTahun) { folder = PembuatFolder("SKP ${t.nama}", tanpaFolder(t), t, buatan(t.awal.year), if (contoh != null) "uji${t.awal.year}" else "${t.awal.year}") }
    /** Folder yang sudah jadi dipasang di RHK yang belum punya, juga bila pembuatannya terhenti di tengah. Tautan tahun lain tidak berubah. */
    fun pasangBuatan(f: PembuatFolder) {
        val t = f.tahun; val y = t.awal.year
        if (f.hilang) {
            // Folder Utama lama sudah tidak ada, jadi folder buatan Penagaya di dalamnya juga; pilihan pengguna sendiri tetap dipasang
            f.hilang = false; val milik = setelan.getStringSet("folder_milik", emptySet()).orEmpty()
            buatan = buatan - y; if (contoh == null) setelan.edit().remove("folder_buatan_$y").apply()
            sesuaikanDraf { simpanFolderRhk(folderRhk.filterNot { (kunci, url) -> kunci.startsWith("${t.awal}|") && com.penagaya.util.Skp.kodeTautan(url) in milik }) }
        }
        val u = f.utama ?: return
        buatan = buatan + (y to u); lupakanIsi(); simpanUtama(y, u.url)
        if (contoh == null) setelan.edit().putString("folder_buatan_$y", u.id).putStringSet("folder_milik", setelan.getStringSet("folder_milik", emptySet()).orEmpty() + f.jadi.values.map { com.penagaya.util.Skp.kodeTautan(it.url) }).apply()
        (f.jadi.values + u).forEach { catatNama(com.penagaya.util.PilihDrive.Hasil(it.url, it.nama)) }
        sesuaikanDraf { simpanFolderRhk(folderRhk + f.rhk.mapNotNull { r -> f.jadi[r.kunci]?.let { kunciFolder(t, r) to it.url } }) }
    }

    // ---------- Menyusun RHK tahun baru ----------

    /** RHK yang disusun pengguna, per tahun. Disimpan tiap kali berubah. */
    private var susunan by mutableStateOf(com.penagaya.util.SkpSusun.dariJson(setelan.getString("susun", null)))
    val adaSusunan get() = susunan.values.any { it.isNotEmpty() }
    /** Lampiran SKP yang disusun pengguna, per tahun; kuncinya nama bagiannya. */
    private var lampiranSusunan by mutableStateOf(com.penagaya.util.SkpSusun.lampiranDariJson(setelan.getString("lampiran", null)))
    /** Halaman Lampiran sedang terbuka, di dalam Susun RHK. */
    var susunLampiran by mutableStateOf(false)
    fun lampiran(tahun: Int) = lampiranSusunan[tahun].orEmpty()
    fun aturLampiran(tahun: Int, bagian: String, isi: String) { lampiranSusunan = lampiranSusunan + (tahun to lampiran(tahun) + (bagian to isi)); setelan.edit().putString("lampiran", com.penagaya.util.SkpSusun.lampiranKeJson(lampiranSusunan)).apply() }
    /** SKP tahun itu yang masih Draf di e-Kinerja; hanya SKP ini yang bisa diisi dari susunan. */
    fun drafSusun(tahun: Int) = tampil.tahun.firstOrNull { it.awal.year == tahun && com.penagaya.util.Skp.disiapkan(tampil, it)?.tahap == com.penagaya.util.SkpInduk.Tahap.DRAF }
    fun susunSiap(tahun: Int) = com.penagaya.util.SkpSusun.siap(susun(tahun), lampiran(tahun))
    /** Susunan yang terakhir selesai diisikan, per tahun. Berubah sesudahnya berarti ada yang belum diisikan. */
    private var diisikan by mutableStateOf(petaSetelan("susun_diisikan"))
    fun sudahDiisikan(tahun: Int) = diisikan["$tahun"]?.let { it == com.penagaya.util.SkpSusun.sidik(susun(tahun), lampiran(tahun)) } == true
    fun catatDiisikan(tahun: Int, selesai: Boolean) { diisikan = if (selesai) diisikan + ("$tahun" to com.penagaya.util.SkpSusun.sidik(susun(tahun), lampiran(tahun))) else diisikan - "$tahun"; setelan.edit().putString("susun_diisikan", org.json.JSONObject(diisikan).toString()).apply() }
    /** Tahun yang RHK-nya dipilih untuk diisi sendiri di e-Kinerja, tanpa disusun di Penagaya. */
    private var sendiri by mutableStateOf(setelan.getStringSet("susun_sendiri", emptySet()).orEmpty().toSet())
    fun isiSendiri(tahun: Int) = "$tahun" in sendiri
    fun aturSendiri(tahun: Int, ya: Boolean) { sendiri = if (ya) sendiri + "$tahun" else sendiri - "$tahun"; setelan.edit().putStringSet("susun_sendiri", sendiri).apply() }
    /** SKP baru dibuat sesudah RHK dan Lampirannya tuntas, kecuali pengguna memilih mengisinya sendiri. */
    fun bolehBuat(tahun: Int) = isiSendiri(tahun) || susunSiap(tahun)
    internal fun kurangLangkah(tahun: Int, l: LangkahBaru) = if (l == LangkahBaru.SUSUN) "Selesaikan langkah 1 dulu: ${com.penagaya.util.SkpSusun.kurangApa(susun(tahun), lampiran(tahun))}"
        else if (l == LangkahBaru.AJUKAN && tampil.tahun.any { it.awal.year == tahun && com.penagaya.util.Skp.disiapkan(tampil, it)?.tahap == com.penagaya.util.SkpInduk.Tahap.PENGAJUAN }) "Menunggu persetujuan atasan" else "Selesaikan langkah ${l.ordinal + 1} dulu"
    /** Yang sudah tersimpan saat pengisian terakhir, selama susunannya belum diubah lagi: "sidik;jumlah;urutan". */
    private var tersisa by mutableStateOf(petaSetelan("susun_tersisa"))
    private fun aturSisa(x: Map<String, String>) { tersisa = x; setelan.edit().putString("susun_tersisa", org.json.JSONObject(x).toString()).apply() }
    fun sisaSusun(tahun: Int): SkpLaporan? {
        val x = tersisa["$tahun"]?.split(";") ?: return null; if (x.size != 3 || x[0] != com.penagaya.util.SkpSusun.sidik(susun(tahun), lampiran(tahun))) return null
        val t = tugasSusun(drafSusun(tahun) ?: return null); val ada = x[2].split(",").mapNotNull { it.toIntOrNull() }.toSet()
        return SkpLaporan(t, ada, emptySet(), t.langkah.size).takeIf { t.langkah.size.toString() == x[1] && ada.isNotEmpty() && !it.semua }
    }
    /** SKP-nya baru dibuat, jadi belum ada yang diisikan. */
    fun lupakanSusun(tahun: Int) { catatDiisikan(tahun, false); aturSisa(tersisa - "$tahun") }
    /** Hasil pengisian dicatat supaya langkah ini bisa dilanjutkan. Bila berhenti di tengah, yang tersimpan sebelumnya tetap dihitung. */
    fun catatSusun(l: SkpLaporan): SkpLaporan {
        val t = l.tugas as? SkpTugas.Susun ?: return l; val y = t.awal.year; val x = if (l.berhenti) l.copy(tersimpan = l.tersimpan + sisaSusun(y)?.tersimpan.orEmpty()) else l
        catatDiisikan(y, x.semua); aturSisa(if (x.semua) tersisa - "$y" else tersisa + ("$y" to "${com.penagaya.util.SkpSusun.sidik(susun(y), lampiran(y))};${x.jumlah};${x.tersimpan.sorted().joinToString(",")}"))
        return x
    }
    /** Lembar Tandai Selesai sedang terbuka untuk tahun ini. */
    var tandai by mutableStateOf<Int?>(null)
    /** Lembar persiapan Isikan ke e-Kinerja sedang terbuka untuk tahun ini. */
    var siapIsi by mutableStateOf<Int?>(null)
    fun tugasSusun(t: com.penagaya.util.SkpTahun) = SkpTugas.Susun(t.awal, t.akhir, com.penagaya.util.SkpSusun.langkah(susun(t.awal.year), lampiran(t.awal.year), com.penagaya.util.Skp.disiapkan(tampil, t)?.pendekatan.equals(com.penagaya.util.Skp.KUALITATIF, true)))
    /** Halaman Susun RHK yang terbuka, dan RHK yang sedang diubah di dalamnya. */
    var susunTahun by mutableStateOf<Int?>(null)
    var susunKe by mutableStateOf<Int?>(null)
    /** Daftar RHK sedang diurutkan ulang. */
    var susunUrut by mutableStateOf(false)
    fun susun(tahun: Int) = susunan[tahun].orEmpty()
    private fun aturSusunan(tahun: Int, l: List<com.penagaya.util.SkpRencana>) { susunan = susunan + (tahun to l); setelan.edit().putString("susun", com.penagaya.util.SkpSusun.keJson(susunan)).apply() }
    /** Daftar RHK terakhir yang diambil dari berkas atau tempelan, per tahun. Hanya tulisannya. */
    private var daftar by mutableStateOf(com.penagaya.util.DaftarRhk.dariJson(setelan.getString("daftarRhk", null)))
    fun daftarRhk(tahun: Int) = daftar[tahun]
    var ambil by mutableStateOf<PengambilRhk?>(null)
    /** Hanya daftarnya: RHK yang sudah masuk ke Susun RHK tetap ada. */
    fun hapusDaftar(tahun: Int) { ambil = null; daftar = daftar - tahun; setelan.edit().putString("daftarRhk", com.penagaya.util.DaftarRhk.keJson(daftar)).apply(); PortalSnack.show("Daftar dari berkas sudah dihapus") }
    fun bukaAmbil(tahun: Int) { ambil = PengambilRhk(tahun, daftar[tahun]) }
    /** RHK yang dipilih masuk ke susunan menurut urutan daftarnya; sisanya tetap di daftar. */
    fun masukkanRencana(x: PengambilRhk) {
        val l = x.terpilih; if (l.isEmpty()) return
        aturSusunan(x.tahun, susun(x.tahun) + l.map { com.penagaya.util.DaftarRhk.rencana(it) })
        daftar = daftar + (x.tahun to com.penagaya.util.DaftarRhk.Simpanan(x.asal, x.butir)); setelan.edit().putString("daftarRhk", com.penagaya.util.DaftarRhk.keJson(daftar)).apply()
        ambil = null; susunUrut = false; PortalSnack.show("${l.size} RHK masuk ke Susun RHK")
    }
    fun tambahRencana(tahun: Int) { aturSusunan(tahun, susun(tahun) + com.penagaya.util.SkpSusun.baru()); susunKe = susun(tahun).lastIndex; susunUrut = false }
    fun aturRencana(tahun: Int, ke: Int, r: com.penagaya.util.SkpRencana) { if (ke in susun(tahun).indices) aturSusunan(tahun, susun(tahun).toMutableList().also { it[ke] = r }) }
    fun hapusRencana(tahun: Int, ke: Int) { susunKe = null; aturSusunan(tahun, susun(tahun).filterIndexed { i, _ -> i != ke }) }
    /** Menukar tempat dengan RHK di atasnya ([geser] -1) atau di bawahnya (1); nomornya mengikuti tempatnya. */
    fun pindahRencana(tahun: Int, ke: Int, geser: Int) { val l = susun(tahun); if (ke in l.indices && ke + geser in l.indices) aturSusunan(tahun, l.toMutableList().also { it.add(ke + geser, it.removeAt(ke)) }) }
    /** Kembali ke daftar; yang belum diisi apa pun tidak disimpan. */
    fun tutupRencana(tahun: Int) { susunKe = null; if (susun(tahun).any { it.kosong }) aturSusunan(tahun, susun(tahun).filterNot { it.kosong }) }

    fun aturFolderUtama(url: String, tahun: Int) {
        // Pasangan folder dari Folder Utama yang lama gugur, khusus tahun itu
        if (com.penagaya.util.Skp.kodeTautan(url) != com.penagaya.util.Skp.kodeTautan(utamaTahun["$tahun"].orEmpty())) { lupakanIsi(); if (folderRhk.keys.any { it.startsWith("$tahun-") }) sesuaikanDraf { simpanFolderRhk(folderRhk.filterKeys { !it.startsWith("$tahun-") }) } }
        simpanUtama(tahun, url)
    }
    /** Nama folder yang pernah dipilih lewat Drive, supaya yang terbaca bukan hanya alamatnya. */
    private var namaFolder by mutableStateOf(petaSetelan("folder_nama"))
    fun namaFolder(url: String) = if (url.isBlank()) "" else namaFolder[com.penagaya.util.Skp.kodeTautan(url)].orEmpty()
    fun catatNama(h: com.penagaya.util.PilihDrive.Hasil) {
        if (h.nama.isBlank()) return
        namaFolder = (namaFolder + (com.penagaya.util.Skp.kodeTautan(h.url) to h.nama)).entries.toList().takeLast(80).associate { it.key to it.value }
        simpanSetelan("folder_nama", org.json.JSONObject(namaFolder).toString())
    }

    private val ditanya = mutableSetOf<String>()
    /** Mencari nama folder yang tautannya sudah terpasang, supaya yang tampil namanya, bukan alamatnya. Hanya bisa bila foldernya dibagikan lewat link. */
    suspend fun kenaliNama(url: String) {
        val kode = com.penagaya.util.Skp.kodeTautan(url)
        if (contoh != null || namaFolder(url).isNotBlank() || kode in ditanya || com.penagaya.util.IsiDrive.alamat(url) == null) return
        kotlinx.coroutines.delay(300); val h = com.penagaya.util.IsiDrive.baca(url)
        if (h != com.penagaya.util.IsiDrive.Hasil.Gagal) ditanya += kode // gagal karena jaringan: dicoba lagi saat dibuka lagi
        if (h is com.penagaya.util.IsiDrive.Hasil.Ada) catatNama(com.penagaya.util.PilihDrive.Hasil(url, h.nama))
    }

    /** Untuk apa folder yang sedang dipilih di Drive. */
    sealed interface Tujuan {
        data class Rhk(val periode: Pair<LocalDate, LocalDate>, val no: String, val rhk: String, val ulang: Int = 0) : Tujuan
        data class Utama(val tahun: Int) : Tujuan
    }
    var tujuan by mutableStateOf<Tujuan?>(null)
    /** Sejak kapan menunggu; tautan yang disalin sebelumnya tidak dibaca. */
    var tujuanSejak = 0L; private set
    fun pilihFolder(c: Context, t: Tujuan, aplikasi: Boolean = false) {
        if (contoh != null) { PortalSnack.show(if (hariContoh != null) "Tidak dijalankan selama uji coba" else "Ini hanya contoh"); return }
        var a: Context? = c; while (a is android.content.ContextWrapper && a !is android.app.Activity) a = a.baseContext
        val layar = a as? android.app.Activity ?: return
        val mulai = (t as? Tujuan.Rhk)?.let { utamaTahun["${it.periode.first.year}"] }?.ifBlank { null } ?: com.penagaya.util.PilihDrive.BERANDA
        tujuan = t; tujuanSejak = System.currentTimeMillis()
        if (aplikasi) com.penagaya.util.PilihDrive.bukaAplikasi(layar, mulai)
        else com.penagaya.util.PilihDrive.buka(layar, mulai, if (t is Tujuan.Rhk) "Buka folder untuk ${sebut(rhkLangkah(t.no, t.rhk, t.ulang))}" else "Buka folder yang memuat semua folder SKP Anda")
    }

    /**
     * RHK yang tombol isiannya tidak ada di e-Kinerja: awal dan akhir periode, lalu kunci RHK. Tidak diikutkan lagi sampai pengguna
     * mengetuk Coba Lagi atau SKP dibaca ulang.
     */
    var tanpaTombol by mutableStateOf(emptySet<Triple<LocalDate, LocalDate, String>>())
    /** Yang terbaca tanpa tombol, tetapi pengguna minta dicoba. */
    private var dicoba by mutableStateOf(emptySet<Triple<LocalDate, LocalDate, String>>())
    /** Tidak ada tombol isiannya: ketahuan saat SKP dibaca, atau saat pengisian. */
    fun tanpaTombol(p: com.penagaya.util.SkpPeriode, r: com.penagaya.util.SkpRhk) = Triple(p.awal, p.akhir, r.kunci).let { it in tanpaTombol || (it !in dicoba && r.aspek.any { a -> !a.tombol }) }
    fun cobaTombol(p: com.penagaya.util.SkpPeriode, r: com.penagaya.util.SkpRhk) { val x = Triple(p.awal, p.akhir, r.kunci); tanpaTombol = tanpaTombol - x; dicoba = dicoba + x }

    /** Sesudah pengisian: [tanpa] adalah langkah yang tombolnya tidak ada; RHK lain yang ikut diisi berarti tombolnya ada. */
    fun catatTombol(t: SkpTugas.Isi, tanpa: List<com.penagaya.util.SkpLangkah>) {
        fun kunci(l: List<com.penagaya.util.SkpLangkah>) = l.map { x -> Triple(t.awal, t.akhir, x.milik.kunci) }.toSet()
        tanpaTombol = tanpaTombol - kunci(t.langkah) + kunci(tanpa); dicoba = dicoba - kunci(tanpa)
    }

    /** Hasil pengisian terakhir, tampil sekali di halaman SKP. */
    var laporan by mutableStateOf<SkpLaporan?>(null)

    fun mulai(t: SkpTugas, hariIni: LocalDate = LocalDate.now()) {
        infoBuka = false; laporan = null
        if (contoh != null) { PortalSnack.show(if (hariContoh != null) "Tidak dijalankan selama uji coba" else "Ini hanya contoh"); return }
        lateinit var m: SkpMesin
        m = SkpMesin(t, hariIni, okOtomatis && (t is SkpTugas.Isi || t is SkpTugas.BuatPeriode || t is SkpTugas.Susun)) { th, umum ->
            data = data.gabung(th, umum).let { d -> if (m.daftarTahun.isEmpty()) d else d.copy(ada = m.daftarTahun) }.denganInduk(m.induk)
            // Dibaca tanpa memilih tahun: biarkan halaman SKP menampilkan tahun yang sedang berjalan
            tahunPilih = th.awal.takeUnless { t == SkpTugas.Baca() }
            SkpSimpanan.simpan(app, data)
        }
        if (t is SkpTugas.Baca) { tanpaTombol = emptySet(); dicoba = emptySet() }
        mesin = m; segarkan(); portal = true; lembar = false
    }
    /** Pengguna memilih masuk ulang; portal yang menghapus sesinya lalu membuka halaman masuk. Tugasnya dilanjutkan sesudah masuk. */
    var mintaMasuk by mutableStateOf(false)
    /** Selesai, atau dihentikan pengguna: hasilnya dicatat dulu, lalu kembali ke halaman SKP. */
    fun akhiri() {
        mesin?.laporan()?.let { l ->
            (l.tugas as? SkpTugas.Isi)?.let { t -> catatTombol(t.copy(langkah = t.langkah.filterIndexed { i, _ -> i in l.tersimpan || i in l.tanpaTombol }), l.tanpaTombol.map { t.langkah[it] }) }
            laporan = catatSusun(l)
        }
        berhenti()
    }
    fun berhenti() { mesin = null; tampilan = null; infoBuka = false }
    fun segarkan() {
        val lama = tampilan
        tampilan = mesin?.let { m ->
            val susun = m.tugas is SkpTugas.Susun; val rhk = m.kini?.takeIf { it.rhk.isNotBlank() }?.let { rhkLangkah(it.no, it.rhk, it.ulang) }
            SkpTampilan(m.tahap, m.pesan, m.indeks, m.langkah.size, m.kini, m.manual, m.tersimpan.size, m.jeda, m.jumlahTerbaca, m.jumlahPeriode, rhk?.let(if (susun) ::namaSusun else ::nama).orEmpty(), m.akanMenekan, m.sesiHabis, m.terputus, if (susun) (rhk?.no?.toIntOrNull() ?: 1) - 1 else rhk?.let(::warna) ?: 0, m.perluAtasan)
        }
        // Keterangan terbuka sendiri hanya saat ada yang gagal; selebihnya cukup penanda kecil supaya halaman tidak tertutup
        fun perlu(t: SkpTampilan?) = t?.gagal == true || (t?.terputus == true && t.tahap == Tahap.MASUK)
        if (perlu(tampilan) != perlu(lama)) infoBuka = perlu(tampilan)
        if (tampilan?.perluAtasan == true && lama?.perluAtasan != true) PortalSnack.show("Pilih RHK atasan di kotak bertanda jingga, lalu tekan OK")
    }
    /** RHK milik satu langkah, cukup untuk nama, nomor, dan warnanya. */
    fun rhkLangkah(no: String, rhk: String, ulang: Int = 0) = com.penagaya.util.SkpRhk(no, "", rhk, "", false, emptyList(), emptyList(), ulang = ulang)
    /** Daftar periode yang kebetulan terbuka di portal: periode yang baru dibuat langsung dikenali. */
    fun amati(h: SkpHalaman) {
        val (d, baru) = data.tambahPeriode(h.skp.firstOrNull(), h.periode); if (baru.isEmpty()) return
        data = d; SkpSimpanan.simpan(app, d)
        PortalSnack.show("${baru.joinToString(" dan ") { it.nama }} sudah ada. Buka SKP di menu untuk melihat RHK yang belum lengkap")
    }
    /** Daftar SKP yang kebetulan terbuka: statusnya (Draf, Pengajuan, Persetujuan) ikut diperbarui. */
    fun amatiInduk(h: SkpHalaman) { val d = data.denganInduk(h.induk); if (d != data) { data = d; SkpSimpanan.simpan(app, d) } }
    fun hapusData() { rancangan = null; siapIsi = null; diisikan = emptyMap(); tersisa = emptyMap(); tandai = null; setelan.edit().remove("susun_diisikan").remove("susun_tersisa").apply(); data = SkpSemua(); khasBaru = false; tahunPilih = null; periodePilih = null; rhkPilih = null; buatPilih = null; draf.clear(); drafAksi.clear(); cocok = null; folder = null; simpanFolderRhk(emptyMap()); isiFolder = emptyMap(); com.penagaya.util.HitungBukti.simpan(app, isiFolder); SkpSimpanan.hapus(app) }
}

/** Pencocokan folder yang sedang diperiksa pengguna. Belum ada yang dipasang sebelum tombol Pasang diketuk. */
class PencocokFolder(val rhk: List<com.penagaya.util.SkpRhk>, val punya: List<com.penagaya.util.SkpRhk>) {
    var usul by mutableStateOf<Map<String, com.penagaya.util.CocokFolder.Usul>>(emptyMap())
    var folder by mutableStateOf<List<com.penagaya.util.IsiDrive.Folder>>(emptyList())
    /** Folder yang akan dipasang, per kunci RHK. */
    val pilihan = androidx.compose.runtime.mutableStateMapOf<String, com.penagaya.util.IsiDrive.Folder>()
    /** RHK yang semula meragukan tetap di kelompoknya sesudah dipilih, supaya barisnya tidak melompat. */
    var ragu by mutableStateOf<Set<String>>(emptySet())
    var ulang by mutableStateOf(0)
    fun terima(l: List<com.penagaya.util.IsiDrive.Folder>, tautan: (com.penagaya.util.SkpRhk) -> String, terpasang: (com.penagaya.util.SkpRhk) -> String) {
        fun folderDari(u: String) = if (u.isBlank()) null else l.firstOrNull { com.penagaya.util.Skp.kodeTautan(it.url) == com.penagaya.util.Skp.kodeTautan(u) }
        if (folder == l && l.isNotEmpty()) return
        folder = l; usul = com.penagaya.util.CocokFolder.cocokkan(rhk + punya, l, punya.mapNotNull { r -> folderDari(tautan(r))?.let { r.kunci to it } }.toMap()); pilihan.clear()
        rhk.forEach { r ->
            (folderDari(terpasang(r)) ?: usul[r.kunci]?.folder)?.let { pilihan[r.kunci] = it }
        }
        ragu = rhk.map { it.kunci }.filter { it !in pilihan }.toSet()
    }
}

data class SkpTampilan(val tahap: Tahap, val pesan: String, val indeks: Int, val jumlah: Int, val kini: SkpLangkah?, val manual: Boolean, val tersimpan: Int, val jeda: Boolean = false, val terbaca: Int = 0, val periode: Int = 0, val rhk: String = "", val otomatis: Boolean = false, val sesiHabis: Boolean = false, val terputus: Boolean = false, val warna: Int = 0, val perluAtasan: Boolean = false) {
    val gagal get() = tahap == Tahap.GAGAL || (tahap == Tahap.SIAP && manual)
    /** Penagaya sedang bekerja sendiri: layar dijaga tetap menyala, karena pengisian berhenti saat layarnya mati. */
    val bekerja get() = when (tahap) { Tahap.JALAN, Tahap.MEMBUKA, Tahap.MEMASTIKAN -> true; Tahap.SIAP -> !jeda && !manual; Tahap.TERISI -> otomatis; else -> false }
}

private suspend fun WebView.jalankan(js: String): String? = withTimeoutOrNull(5_000) {
    suspendCancellableCoroutine { k -> evaluateJavascript(js) { if (k.isActive) k.resume(it) } }
}

/** Panggil fungsi skp.js. Pustakanya hanya dikirim bila halaman ini belum memilikinya. */
private suspend fun WebView.skp(pustaka: String, js: String): String? {
    val s = lepas(jalankan("window.__pgSkp?String($js):'__kosong'"))
    return if (s == "__kosong") lepas(jalankan("$pustaka;String($js)")) else s
}

private fun bkn(v: WebView) = Uri.parse(v.url ?: "").host.orEmpty().let { it == "bkn.go.id" || it.endsWith(".bkn.go.id") }

/** Jawaban evaluateJavascript berupa teks yang dibungkus JSON sekali lagi. */
private fun lepas(s: String?): String? = try { org.json.JSONTokener(s ?: "").nextValue() as? String } catch (_: Exception) { null }

/** Menjalankan tugas SKP di halaman e-Kinerja. Tidak menggambar apa pun; keadaannya tampak di [SkpIndikator]. */
@Composable
internal fun SkpPenggerak(k: SkpKendali, web: WebView?) {
    val context = LocalContext.current; val siklus = androidx.compose.ui.platform.LocalLifecycleOwner.current
    if (k.mesin == null && k.data.tahun.isNotEmpty() && web != null) LaunchedEffect(web) {
        // Tidak sedang bertugas: cukup mengamati daftar periode yang dibuka pengguna sendiri, tanpa menyentuh halamannya
        val pustaka = try { context.assets.open("skp/skp.js").bufferedReader().use { it.readText() } } catch (_: Exception) { return@LaunchedEffect }
        var lama: List<LocalDate>? = null; var indukLama: List<com.penagaya.util.SkpInduk>? = null
        while (true) {
            delay(2_000)
            // Aplikasi sedang tidak tampil: tidak perlu membaca apa pun
            if (!siklus.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) || !bkn(web)) continue
            val h = SkpHalaman.dari(web.skp(pustaka, "JSON.stringify(__pgSkp.baca())")) ?: continue
            if (h.jenis == "DAFTAR" && !h.sibuk && h.form == null) { if (h.induk.isNotEmpty() && h.induk == indukLama) k.amatiInduk(h); indukLama = h.induk } else indukLama = null
            val kini = if (h.jenis == "PENILAIAN" && !h.sibuk && h.form == null) h.periode.map { it.awal } else null
            if (!kini.isNullOrEmpty() && kini == lama) k.amati(h)
            lama = kini
        }
    }
    val mesin = k.mesin ?: return
    val layar = androidx.compose.ui.platform.LocalView.current; val nyala = k.tampilan?.bekerja == true
    androidx.compose.runtime.DisposableEffect(layar, nyala) { layar.keepScreenOn = nyala; onDispose { layar.keepScreenOn = false } }
    LaunchedEffect(mesin, web) {
        val pustaka = try { context.assets.open("skp/skp.js").bufferedReader().use { it.readText() } } catch (_: Exception) { return@LaunchedEffect }
        var tahapLama: Tahap? = null
        while (true) {
            delay(400)
            val v = web ?: continue
            // OK otomatis hanya bekerja saat aplikasinya tampil, supaya tidak ada yang tersimpan tanpa terlihat
            if (k.tampilan?.otomatis == true && !siklus.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) continue
            // Hanya halaman BKN yang dibaca; halaman lain dianggap belum sampai
            val h = SkpHalaman.dari(if (bkn(v)) v.skp(pustaka, "JSON.stringify(__pgSkp.baca())") else """{"jenis":"LUAR"}""")
            if (h != null) when (val p = mesin.terima(h, System.currentTimeMillis())) {
                is SkpPerintah.Js -> mesin.jawaban(p, v.skp(pustaka, "__pgSkp.${p.js}") ?: "ok", System.currentTimeMillis())
                SkpPerintah.Mundur -> if (v.canGoBack()) v.goBack()
                SkpPerintah.Tunggu -> {}
            }
            k.segarkan()
            if (mesin.tahap != tahapLama) {
                tahapLama = mesin.tahap
                // Petunjuk singkat yang hilang sendiri, hanya bila pengguna memang perlu bertindak
                if (mesin.tahap == Tahap.MASUK && k.data.tahun.isEmpty()) PortalSnack.show("Masuk, lalu buka e-Kinerja. Ketuk tanda SKP di atas untuk petunjuk")
            }
            if (mesin.tahap == Tahap.SELESAI) {
                when (val t = mesin.tugas) {
                    is SkpTugas.Isi -> {} // hasilnya ditampilkan di halaman SKP
                    is SkpTugas.BuatPeriode -> {
                        // Baca ulang supaya periode barunya lengkap, lalu langsung tampilkan
                        k.buatPilih = null; k.drafAksi.clear(); k.rhkPilih = null; k.periodePilih = t.awal to t.akhir
                        PortalSnack.show("${com.penagaya.util.Skp.namaPeriode(t.awal, t.akhir)} sudah dibuat, dibaca ulang sebentar"); k.mulai(SkpTugas.Baca(t.tahunAwal)); break
                    }
                    is SkpTugas.Susun -> {} // dicatat bersama laporannya
                    is SkpTugas.BuatSkp -> { k.lupakanSusun(t.awal.year); k.rancangan = null; k.rhkPilih = null; k.periodePilih = null; if (mesin.tersimpan.isNotEmpty()) PortalSnack.show("${com.penagaya.util.Skp.namaSkp(t.awal, t.akhir)} sudah ada di e-Kinerja") }
                    // Hanya mengantar: pengguna bekerja sendiri di halaman itu
                    is SkpTugas.Buka -> { k.berhenti(); break }
                    is SkpTugas.Baca -> {}
                }
                k.akhiri(); k.lembar = true; break
            }
        }
    }
}

@Composable
internal fun SkpIndikator(k: SkpKendali, isDark: Boolean) {
    val mesin = k.mesin ?: return; val t = k.tampilan ?: return
    SkpPenanda(
        t, mesin.tugas, isDark, k.infoBuka, { k.infoBuka = it },
        onBuka = { mesin.buka(); k.segarkan(); k.infoBuka = false }, onLewati = { mesin.lewati(); k.segarkan(); k.infoBuka = false },
        onJeda = { mesin.jeda(); k.segarkan(); k.infoBuka = false }, onUlang = { if (mesin.sesiHabis) k.mintaMasuk = true; mesin.cobaLagi(); k.segarkan(); k.infoBuka = false },
        onTutup = { k.akhiri(); k.lembar = true }
    )
}

/** Penanda kecil di header portal. Diketuk: keterangan dan tombolnya muncul tepat di bawahnya. */
@Composable
internal fun SkpPenanda(
    t: SkpTampilan, tugas: SkpTugas, isDark: Boolean, buka: Boolean, onInfo: (Boolean) -> Unit,
    onBuka: () -> Unit, onLewati: () -> Unit, onJeda: () -> Unit, onUlang: () -> Unit, onTutup: () -> Unit
) {
    val tekan = t.tahap == Tahap.TERISI && !t.otomatis // saatnya pengguna menekan OK: warnanya sama dengan bingkai tombol OK di halaman
    val perlu = t.gagal || (t.jeda && t.tahap == Tahap.SIAP) || (t.terputus && t.tahap == Tahap.MASUK)
    val warna = if (tekan) Color(0xFF3A2204) else if (perlu) (if (isDark) Color(0xFFF2B27C) else Color(0xFF9A4F0E)) else PortalAccents.Asn.onTile(isDark)
    val latar = if (tekan) Color(0xFFF2A33A) else if (perlu) (if (isDark) Color(0xFF3D2A1B) else Color(0xFFFCEBDD)) else if (isDark) Color(0xFF3D3887) else PortalAccents.Asn.tile(false)
    val maju = "${(t.indeks + 1).coerceAtMost(t.jumlah)}/${t.jumlah}"
    val teks = if (tekan) (if (t.perluAtasan) "Pilih $maju" else if (t.jumlah > 1) "OK $maju" else "Tekan OK") else if (tugas !is SkpTugas.Baca && t.tahap !in setOf(Tahap.MASUK, Tahap.JALAN, Tahap.GAGAL)) maju else if (tugas is SkpTugas.Baca && t.periode > 0 && t.tahap == Tahap.JALAN) "${t.terbaca}/${t.periode}" else "SKP"
    val besar = androidx.compose.ui.platform.LocalDensity.current.fontScale.let { if (it > 1.25f) 1.25f / it else 1f }
    val sentuh = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box {
        Box(
            Modifier.heightIn(min = 48.dp).clickable(sentuh, null, role = Role.Button) { onInfo(!buka) }
                .semantics { contentDescription = "Keterangan SKP, " + (if (tekan) "${if (t.perluAtasan) "Pilih RHK atasan" else "Tekan OK"}, ${maju.replace("/", " dari ")}" else teks) + if (perlu) ", perlu dilihat" else ""; liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center
        ) {
            Row(Modifier.clip(CircleShape).background(latar).indication(sentuh, androidx.compose.foundation.LocalIndication.current).padding(horizontal = 11.dp).height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    tekan -> Icon(Icons.Outlined.TouchApp, null, tint = warna, modifier = Modifier.size(18.dp))
                    t.gagal || (perlu && t.terputus) -> Icon(Icons.Outlined.ErrorOutline, null, tint = warna, modifier = Modifier.size(17.dp))
                    perlu -> Icon(Icons.Outlined.Pause, null, tint = warna, modifier = Modifier.size(17.dp))
                    t.tahap in setOf(Tahap.JALAN, Tahap.MEMBUKA, Tahap.MEMASTIKAN, Tahap.SIAP, Tahap.TERISI) -> CircularProgressIndicator(Modifier.size(14.dp), color = warna, strokeWidth = 2.dp)
                    else -> Icon(Icons.Outlined.Info, null, tint = warna, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(teks, color = warna, fontSize = (13.5f * besar).sp, lineHeight = (17f * besar).sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
        AnchoredDropdownMenu(
            buka, { onInfo(false) }, Modifier.width((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 24).coerceAtMost(360).dp),
            containerColor = NAVY, shadowElevation = 12.dp, shape = RoundedCornerShape(20.dp), diTengah = true
        ) { androidx.compose.material3.ProvideTextStyle(androidx.compose.ui.text.TextStyle(letterSpacing = 0.sp)) { SkpKeterangan(t, tugas, onBuka, onLewati, onJeda, onUlang, onTutup) { onInfo(false) } } }
    }
}

private val NAVY = Color(0xFF12324A)
private val PUCAT = Color(0xFFB9D3E2)

@Composable
private fun SkpKeterangan(t: SkpTampilan, tugas: SkpTugas, onBuka: () -> Unit, onLewati: () -> Unit, onJeda: () -> Unit, onUlang: () -> Unit, onTutup: () -> Unit, onDisalin: () -> Unit) {
    // Formulir satu RHK: nomor, warna, dan namanya di atas, karena itu yang perlu dicocokkan sebelum menekan OK
    val formulir = t.tahap in setOf(Tahap.SIAP, Tahap.MEMBUKA, Tahap.TERISI, Tahap.MEMASTIKAN); val adaRhk = formulir && t.rhk.isNotBlank() && t.kini != null
    val judul: String; val bawah: String
    /** Yang perlu dibaca pengguna: kegagalan, atau formulir yang diserahkan kepadanya. */
    val penting = if (!formulir) "" else if (t.manual || (t.tahap == Tahap.TERISI && ("sendiri" in t.pesan || t.kini?.jenis == "rhk"))) t.pesan else ""
    val keadaan = when {
        !formulir || penting.isNotBlank() -> ""
        t.tahap == Tahap.MEMBUKA -> "Membuka formulir"
        t.tahap == Tahap.MEMASTIKAN -> "Memastikan tersimpan"
        t.tahap == Tahap.TERISI -> if (t.otomatis) "OK ditekan otomatis" else if (t.jumlah > 1 && t.indeks + 1 >= t.jumlah) "Formulir terakhir, tekan OK" else if (t.jeda) "Tekan OK, lalu berhenti dulu" else "Sudah terisi, tekan OK"
        t.pesan.isNotBlank() -> t.pesan
        t.jeda -> "Dijeda"
        else -> "Bersiap membuka formulir"
    }
    when (t.tahap) {
        Tahap.MASUK -> { judul = t.pesan; bawah = "Sesudah e-Kinerja terbuka, Penagaya melanjutkan sendiri" }
        Tahap.JALAN -> { judul = t.pesan.ifBlank { "Sebentar" }; bawah = if (tugas is SkpTugas.Baca) "Hanya membaca, tidak mengubah apa pun" else "Tunggu halamannya terbuka" }
        Tahap.SELESAI -> { judul = "Selesai"; bawah = t.pesan }
        Tahap.GAGAL -> { judul = "Belum berhasil"; bawah = t.pesan }
        else -> { judul = if (adaRhk) t.rhk else t.kini?.judul.orEmpty().replaceFirstChar { it.uppercase() }; bawah = if (adaRhk) t.kini?.judul.orEmpty() else if (t.kini?.jenis == "skp") "Pendekatan ${t.kini.dua}" else "" }
    }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (adaRhk) { NomorPastel(t.kini!!.no, t.warna, false); Spacer(Modifier.width(12.dp)) }
                else if (t.tahap in setOf(Tahap.JALAN, Tahap.MEMBUKA, Tahap.MEMASTIKAN)) { CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF7CC4E4), strokeWidth = 2.dp); Spacer(Modifier.width(14.dp)) }
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(judul, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
                    if (bawah.isNotBlank()) Text(bawah, color = PUCAT, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = if (adaRhk) 0.dp else 2.dp))
                }
                if (t.tahap in setOf(Tahap.JALAN, Tahap.MASUK)) Polos("Batal", onTutup)
                // Selalu ada jalan berhenti: jeda sesudah formulir ini, atau berhenti bila ini yang terakhir
                if (t.tahap in setOf(Tahap.TERISI, Tahap.MEMBUKA, Tahap.MEMASTIKAN)) { if (!t.jeda && (t.otomatis || (t.tahap == Tahap.TERISI && t.indeks + 1 < t.jumlah))) Polos("Jeda", onJeda) else Polos("Berhenti", onTutup) }
            }
            if (penting.isNotBlank()) Text(penting, fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
            if (t.manual && t.kini != null && t.kini.jenis != "skp" && t.tahap == Tahap.SIAP) {
                Spacer(Modifier.height(8.dp)); Salin(t.kini.satu, onDisalin); if (t.kini.jenis != "rhk") Salin(t.kini.dua, onDisalin)
            }
            when (t.tahap) {
                Tahap.SIAP -> if (t.jeda) Baris { if (t.manual) Polos("Lewati", onLewati) else Polos("Selesai", onTutup); Timbul(if (t.manual) "Coba Lagi" else "Lanjutkan", onBuka) }
                Tahap.GAGAL -> Baris { Polos("Tutup", onTutup); Timbul(if (t.sesiHabis) "Masuk Ulang" else "Coba Lagi", onUlang) }
                else -> {}
            }
            // Kemajuan seluruh isian, juga saat berpindah antarformulir
            val maju = tugas !is SkpTugas.Baca && t.jumlah > 1 && formulir
            if (maju) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).background(Color(0xFF3B5F77), CircleShape)) {
                    Box(Modifier.fillMaxWidth(((t.indeks + 1f) / t.jumlah).coerceIn(0f, 1f)).height(6.dp).background(Color(0xFF7CC4E4), CircleShape))
                }
            }
            if (maju || keadaan.isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(keadaan, color = PUCAT, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
                if (maju) Text("${t.indeks + 1} dari ${t.jumlah}", color = PUCAT, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Baris(isi: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) { isi() }

@Composable
private fun Polos(teks: String, onClick: () -> Unit) = TombolPil(teks, Color(0xFFEAF4F9), Modifier.tombolBening(PIL), onClick = onClick)

@Composable
private fun Timbul(teks: String, onClick: () -> Unit) = TombolPil(teks, WarnaTombol.TIMBUL, Modifier.tombolTimbul(PIL, false, bayangan = 3.dp), onClick = onClick)

/** Cadangan bila pengisian otomatis tidak berhasil. */
@Composable
private fun Salin(isi: String, sesudah: () -> Unit) {
    if (isi.isBlank()) return
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(isi, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Polos("Salin") {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SKP", isi))
            PortalSnack.show("Sudah disalin"); sesudah()
        }
    }
}
