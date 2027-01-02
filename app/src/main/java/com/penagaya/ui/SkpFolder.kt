package com.penagaya.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.FolderDrive
import com.penagaya.util.IzinDrive
import com.penagaya.util.PilihDrive
import com.penagaya.util.SkpRhk
import com.penagaya.util.SkpTahun
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Folder Utama dan folder tiap RHK yang akan dibuat di Drive.
 * [utama]: Folder Utama yang dulu dibuat Penagaya, dipakai lagi. [penanda]: tahun SKP yang ditulis di foldernya, supaya yang sudah ada
 * dikenali dan tidak dibuat dua kali, walau prosesnya pernah terputus.
 */
class PembuatFolder(val bawaanUtama: String, val rhk: List<SkpRhk>, val tahun: SkpTahun, utama: FolderDrive.Folder? = null, private val penanda: String = "${tahun.awal.year}") {
    var namaUtama by mutableStateOf(utama?.nama?.ifBlank { bawaanUtama } ?: bawaanUtama)
    val nama = mutableStateMapOf<String, String>().apply { rhk.forEach { put(it.kunci, FolderDrive.nama(it)) } }
    var utama by mutableStateOf(utama); private set
    val jadi = mutableStateMapOf<String, FolderDrive.Folder>()
    private var id = emptyList<String>()
    var jalan by mutableStateOf(false)
    /** Pengguna memilih folder yang berbeda tiap triwulan: tidak ada yang dibuat, foldernya dipilih sendiri nanti. */
    var tiapTriwulan by mutableStateOf(false)
    var gagal by mutableStateOf("")
    var dibagikan by mutableStateOf(false)
    /** Folder Utama ikut dibuat (atau dikenali lagi) pada kesempatan ini. */
    private var denganUtama by mutableStateOf(utama == null)
    /** Folder Utama yang lama sudah tidak ada di Drive; dibaca sekali oleh [SkpKendali.pasangBuatan]. */
    var hilang = false
    val jumlah get() = rhk.size + if (denganUtama) 1 else 0
    val sudah get() = jadi.size + if (utama != null && denganUtama) 1 else 0
    val lengkap get() = utama != null && rhk.all { it.kunci in jadi }

    suspend fun buat(kunci: String) {
        val ada = FolderDrive.cari(kunci, penanda)
        // Folder Utama dihapus di Drive, atau akun yang dipilih berbeda: dibuat lagi dari awal, bukan buntu
        utama?.let { u -> if (ada.none { it.id == u.id } && !FolderDrive.masihAda(kunci, u.id)) { utama = null; jadi.clear(); id = emptyList(); denganUtama = true; hilang = true } }
        if (utama == null) utama = ada.firstOrNull { it.tanda == FolderDrive.UTAMA }?.also { namaUtama = it.nama }
        rhk.forEach { r -> if (r.kunci !in jadi) ada.firstOrNull { it.tanda == FolderDrive.tanda(r) }?.let { jadi[r.kunci] = it; nama[r.kunci] = it.nama } }
        if (lengkap) return
        if (id.isEmpty()) id = FolderDrive.siapkanId(kunci, rhk.size + 1)
        val u = utama ?: FolderDrive.buat(kunci, id[0], namaUtama.trim().ifBlank { bawaanUtama }, null, penanda, FolderDrive.UTAMA).also { utama = it }
        rhk.forEachIndexed { i, r -> if (r.kunci !in jadi) jadi[r.kunci] = FolderDrive.buat(kunci, id[i + 1], nama.getValue(r.kunci).trim().ifBlank { FolderDrive.nama(r) }, u.id, penanda, FolderDrive.tanda(r)) }
    }
    suspend fun bagikan(kunci: String) { FolderDrive.bagikan(kunci, utama!!.id); dibagikan = true }
}

internal fun layar(c: Context): Activity? { var a: Context? = c; while (a is ContextWrapper && a !is Activity) a = a.baseContext; return a as? Activity }

/** Meminta izin Google bila belum ada, lalu menjalankan [kerja]. Kunci yang habis diminta ulang sekali. [umum]: pesan untuk galat yang tidak dikenal. */
@Composable
internal fun izinGoogle(sibuk: () -> Boolean, atur: (Boolean) -> Unit, gagal: (String) -> Unit, umum: String, akhir: () -> Unit = {}): (suspend (String) -> Unit) -> Unit {
    val c = LocalContext.current; val lingkup = rememberCoroutineScope()
    val nanti = remember { arrayOfNulls<CancellableContinuation<IzinDrive.Hasil>>(1) }
    val tanya = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { h -> nanti[0]?.let { n -> nanti[0] = null; if (n.isActive) n.resume(IzinDrive.jawaban(c, h.data)) } }
    return { kerja ->
        val a = layar(c)
        if (a != null && !sibuk()) lingkup.launch {
            atur(true); gagal("")
            suspend fun izin(): String = when (val x = IzinDrive.minta(a).let { h -> if (h is IzinDrive.Hasil.Tanya) suspendCancellableCoroutine { n -> nanti[0] = n; tanya.launch(IntentSenderRequest.Builder(h.layar.intentSender).build()) } else h }) {
                is IzinDrive.Hasil.Ada -> x.kunci; is IzinDrive.Hasil.Gagal -> throw FolderDrive.Galat(x.pesan); is IzinDrive.Hasil.Tanya -> throw FolderDrive.Galat("Izin Google belum diberikan.")
            }
            try {
                val kunci = izin()
                try { kerja(kunci) } catch (e: FolderDrive.Galat) { if (!e.ulangi) throw e; IzinDrive.lupakan(a, kunci); kerja(izin()) }
            } catch (e: FolderDrive.Galat) { gagal(e.message.orEmpty()) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                com.penagaya.util.Logger.error("Google Drive gagal: ${e.javaClass.simpleName}", null, "PenagayaApp-SKP"); gagal(umum)
            } finally { atur(false); akhir() }
        }
    }
}

/** Membaca jumlah berkas di folder bukti dukung saat halamannya dibuka, dan sekali lagi sesudah lembar Simpan PDF ditutup. */
@Composable
internal fun SegarkanBukti(k: SkpKendali, t: com.penagaya.util.SkpTahun, tambahan: List<String> = emptyList()) {
    val terbuka = com.penagaya.util.SimpanPdf.berkas != null; var sesudah by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(t.awal, terbuka, tambahan) { if (terbuka) sesudah = true else { k.segarkanBukti(t, tambahan, sesudah); sesudah = false } }
}
/** [untuk]: nama periodenya; kosong berarti seluruh isi folder. */
internal fun tulisBukti(n: Int?, untuk: String = "di Drive") = when (n) { null -> ""; 0 -> "Belum ada berkas $untuk"; else -> "$n berkas $untuk" }
internal const val TERTUTUP = "Foldernya belum bisa dibuka lewat link"

/** Yang sudah jadi dicatat walau belum semuanya. */
@Composable
private fun penggerakDrive(k: SkpKendali, f: PembuatFolder) = izinGoogle({ f.jalan }, { f.jalan = it }, { f.gagal = it }, "Folder belum bisa dibuat. Coba lagi.") { k.pasangBuatan(f) }

@Composable
internal fun SkpFolder(k: SkpKendali, f: PembuatFolder, isDark: Boolean, w: SkpWarna) {
    val c = LocalContext.current
    /** Yang namanya sedang diubah: kunci RHK, atau kosong untuk Folder Utama. */
    var ubah by remember { mutableStateOf<String?>(null) }
    fun bisa(jadi: Boolean) = !jadi && !f.jalan
    // Ditanyakan di sini, sebelum ada folder yang dibuat: folder buatan Penagaya dipakai sepanjang tahun
    if (f.utama == null && f.jadi.isEmpty() && !f.jalan && f.gagal.isEmpty()) {
        KartuSkp(w, Modifier.padding(bottom = 20.dp), dalam = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) { PilihanKebiasaan(!f.tiapTriwulan, isDark, w) { f.tiapTriwulan = !it } }
        if (f.tiapTriwulan) { Kecil("Folder tiap triwulan tidak dibuatkan Penagaya. Siapkan foldernya di Drive, lalu pilih di tiap triwulan lewat tombol Pilih Folder.", w); return }
    }
    KartuSkp(w, dalam = PaddingValues(horizontal = 14.dp)) {
        val bisa = bisa(f.utama != null); val buka = bisa && ubah == ""
        BarisBuatan(f.namaUtama.ifBlank { f.bawaanUtama }, "Folder Utama, di Drive Saya", f.utama != null, w, { KotakIkon(Icons.Outlined.FolderOpen, w.aksen, isDark) }, if (bisa) ({ ubah = if (buka) null else "" }) else null, buka)
        if (buka) Kolom(f.namaUtama, { f.namaUtama = it.replace("\n", " ").take(200) }, w, f.bawaanUtama, false, Modifier.padding(bottom = 14.dp), uraian = "Nama Folder")
    }
    JudulBagian("Folder RHK", w, 20.dp)
    f.rhk.forEachIndexed { i, r ->
        if (i > 0) Spacer(Modifier.height(8.dp))
        KotakRhk(w) {
            val jadi = r.kunci in f.jadi; val bisa = bisa(jadi); val buka = bisa && ubah == r.kunci; val nama = f.nama.getValue(r.kunci)
            BarisBuatan(k.nama(r), nama.ifBlank { FolderDrive.nama(r) }, jadi, w, { NomorRhk(k, r, isDark) }, if (bisa) ({ ubah = if (buka) null else r.kunci }) else null, buka, folder = true)
            if (buka) Kolom(nama, { f.nama[r.kunci] = it.replace("\n", " ").take(200) }, w, FolderDrive.nama(r), false, Modifier.padding(bottom = 14.dp), uraian = "Nama Folder")
        }
    }
    if (f.lengkap) TombolDatar({ layar(c)?.let { PilihDrive.bukaAplikasi(it, f.utama!!.url) } }, isDark, Modifier.fillMaxWidth().padding(top = 18.dp).setinggi(46.dp), isi = ISI_TOMBOL) { TeksTombol("Buka di Drive") }
}

/** [folder]: keterangannya nama folder, didahului ikon folder. Centang berarti sudah ada di Drive. */
@Composable
private fun BarisBuatan(judul: String, ket: String, jadi: Boolean, w: SkpWarna, depan: @Composable () -> Unit, onKetuk: (() -> Unit)?, buka: Boolean = false, folder: Boolean = false) =
    Row(Modifier.fillMaxWidth().then(if (onKetuk != null) Modifier.clickable(role = Role.Button, onClickLabel = if (buka) "Selesai mengubah" else "Ubah nama folder", onClick = onKetuk) else Modifier).heightIn(min = 60.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        depan()
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(judul, color = w.teks, fontSize = 14.5.sp, lineHeight = 20.sp)
            Row(Modifier.padding(top = 1.dp)) {
                if (folder) Icon(Icons.Outlined.FolderOpen, null, tint = w.redup, modifier = Modifier.padding(top = 1.dp, end = 6.dp).size(15.dp))
                Text(ket, color = w.redup, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
        }
        if (jadi) Box(Modifier.size(26.dp).background(w.baikBg, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Check, "Sudah dibuat", tint = w.baik, modifier = Modifier.size(17.dp)) }
        else PanahBuka(buka, w)
    }

@Composable
internal fun BilahFolder(k: SkpKendali, f: PembuatFolder, isDark: Boolean, w: SkpWarna) {
    val jalankan = penggerakDrive(k, f); val aktif = !f.jalan
    val tulisan = when {
        f.jalan && f.lengkap -> "Membagikan"
        f.jalan -> if (f.sudah == 0) "Menunggu Google" else "Membuat ${f.sudah + 1} dari ${f.jumlah}"
        !f.lengkap -> if (f.sudah > 0) "Lanjutkan" else "Buat ${f.jumlah} Folder"
        !f.dibagikan -> "Bagikan ke Atasan"
        else -> "Selesai"
    }
    val ket = when {
        f.gagal.isNotBlank() -> ""
        !f.lengkap -> "Ketuk satu baris untuk mengubah namanya."
        !f.dibagikan -> "Siapa pun yang punya linknya bisa melihat isinya, tetapi tidak bisa mengubah."
        else -> "Terpasang di ${f.rhk.size} RHK dan bisa dibuka atasan."
    }
    if (f.tiapTriwulan) { BilahBawah(w) { TombolTimbul({ k.aturFolder(false, false); k.folder = null; PortalSnack.show("Foldernya Anda pilih di tiap triwulan") }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Pakai Pilihan Ini", timbul = true) }; KetBawah("Bisa diubah lagi di menu, Folder Google Drive.", "", w, tetap = true) }; return }
    BilahBawah(w) {
        TombolTimbul({ if (f.lengkap && f.dibagikan) k.folder = null else jalankan { kunci -> if (f.lengkap) f.bagikan(kunci) else f.buat(kunci) } }, isDark, Modifier.fillMaxWidth().setinggi(50.dp), aktif = aktif, isi = ISI_TOMBOL) { TeksTombol(tulisan, timbul = aktif) }
        KetBawah(ket, f.gagal, w, tetap = true)
    }
}
