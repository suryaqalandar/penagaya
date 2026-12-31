package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.penagaya.util.UnduhPembaruan
import com.penagaya.util.UnduhPembaruan.Keadaan
import com.penagaya.util.UpdateChecker
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle

/** Rilis yang sedang ditawarkan. Di luar komposisi supaya tidak hilang saat HP diputar. */
object PembaruanLayar {
    var info by mutableStateOf<UpdateChecker.UpdateInfo?>(null)
    /** Kotaknya sedang terbuka; bila tidak, menunggu beranda atau unduhannya berjalan di latar belakang. */
    var terbuka by mutableStateOf(false)
    var antre by mutableStateOf(false)

    fun tawarkan(context: android.content.Context, i: UpdateChecker.UpdateInfo, langsung: Boolean) {
        UnduhPembaruan.sesuaikan(context, i); info = i; if (langsung) buka(context) else antre = true
    }
    fun buka(context: android.content.Context) { antre = false; terbuka = true; UpdateChecker.tampil(context) }
    /** Ditutup saat mengunduh: unduhannya jalan terus. Selain itu berarti "Nanti". */
    fun tutup(context: android.content.Context) {
        terbuka = false
        if (sibuk(UnduhPembaruan.keadaan.value)) return
        info = null; antre = false; UpdateChecker.nanti(context)
    }
}
private fun sibuk(k: Keadaan) = k is Keadaan.Mengunduh || k is Keadaan.Memeriksa

/**
 * Memeriksa pembaruan selama aplikasi tampil, lalu menampilkannya di tengah layar. Hanya muncul di beranda ([diBeranda]),
 * supaya tidak menyela Mode Mimbar, mengetik, atau pekerjaan di portal.
 */
@Composable
fun PemberitahuanPembaruan(diBeranda: Boolean, isDarkTheme: Boolean, jendelaAktif: Boolean = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused) {
    val context = LocalContext.current; val layar = PembaruanLayar
    val keadaan by UnduhPembaruan.keadaan.collectAsState()
    val pemilik = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(pemilik) {
        pemilik.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            delay(3000)   // beri waktu aplikasi selesai tampil dulu
            while (true) {
                val h = if (layar.info == null) UpdateChecker.check(context, manual = false) else null
                if (h is UpdateChecker.Result.Available && layar.info == null) layar.tawarkan(context, h.info, langsung = false)
                delay(if (h is UpdateChecker.Result.Failed) 600_000L else 60_000L)
            }
        }
    }
    // Unduhan di latar belakang selesai atau gagal: beri tahu lagi
    LaunchedEffect(keadaan) { if (layar.info != null && !layar.terbuka && (keadaan is Keadaan.Siap || keadaan is Keadaan.Gagal)) layar.antre = true }
    LaunchedEffect(layar.antre, diBeranda, jendelaAktif) { if (layar.antre && diBeranda && jendelaAktif) { delay(400); layar.buka(context) } }
    if (layar.terbuka) layar.info?.let { UpdateDialog(it, isDarkTheme) { layar.tutup(context) } }
}

/** Pembaruan aplikasi: diunduh di sini juga, lalu dibuka ke pemasang Android. [onTutup] tidak menghentikan unduhan. */
@Composable
fun UpdateDialog(info: UpdateChecker.UpdateInfo, isDarkTheme: Boolean, onTutup: () -> Unit) {
    val context = LocalContext.current
    val keadaan by UnduhPembaruan.keadaan.collectAsState()
    var menungguIzin by rememberSaveable { mutableStateOf(false) }
    // Unduhan yang selesai di latar belakang menunggu tombol Pasang; pemasang hanya terbuka sendiri bila kotaknya sedang dilihat
    var sudahDibuka by rememberSaveable { mutableStateOf(UnduhPembaruan.keadaan.value is Keadaan.Siap) }
    fun pasang(k: Keadaan.Siap) {
        if (!UnduhPembaruan.bolehMemasang(context)) { menungguIzin = true; return }
        menungguIzin = false
        try { UnduhPembaruan.pasang(context, k.berkas) } catch (_: Exception) { android.widget.Toast.makeText(context, "Pemasang aplikasi di HP ini tidak bisa dibuka.", android.widget.Toast.LENGTH_LONG).show() }
    }
    // Selesai mengunduh: langsung buka pemasangnya, sekali saja
    LaunchedEffect(keadaan) { (keadaan as? Keadaan.Siap)?.let { if (!sudahDibuka) { sudahDibuka = true; pasang(it) } } }
    // Kembali dari halaman izin: lanjut memasang tanpa perlu mengetuk lagi
    val pemilik = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(pemilik) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME && menungguIzin && UnduhPembaruan.bolehMemasang(context)) (UnduhPembaruan.keadaan.value as? Keadaan.Siap)?.let { pasang(it) }
        }
        pemilik.lifecycle.addObserver(o); onDispose { pemilik.lifecycle.removeObserver(o) }
    }
    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        IsiPembaruan(info, com.penagaya.BuildConfig.VERSION_NAME.substringBefore("-"), keadaan, menungguIzin, isDarkTheme,
            onUnduh = { sudahDibuka = false; UnduhPembaruan.mulai(context, info) }, onBatal = { UnduhPembaruan.batal() },
            onPasang = { (keadaan as? Keadaan.Siap)?.let { pasang(it) } }, onIzin = { UnduhPembaruan.bukaIzin(context) }, onTutup = onTutup)
    }
}

private fun mb(b: Long) = "%.1f".format(java.util.Locale("id", "ID"), b / 1_048_576.0)

@Composable
internal fun IsiPembaruan(
    info: UpdateChecker.UpdateInfo, versiSaya: String, keadaan: Keadaan, menungguIzin: Boolean, isDarkTheme: Boolean,
    onUnduh: () -> Unit, onBatal: () -> Unit, onPasang: () -> Unit, onIzin: () -> Unit, onTutup: () -> Unit
) {
    val w = remember(isDarkTheme) { SkpWarna(isDarkTheme) }; val pendek = layarPendek(); val sempit = hurufBesar()
    val versi = info.tag.removePrefix("v").removePrefix("V"); val ukuran = if (info.apkSizeBytes > 0) "${mb(info.apkSizeBytes)}\u00A0MB" else ""
    // Tombol utama di atas dan pasangannya di bawah; berdampingan bila layarnya pendek
    @Composable fun tombol(utama: String?, aksiUtama: () -> Unit, lain: String, aksiLain: () -> Unit, utamaDatar: String = "") {
        val u: @Composable (Modifier) -> Unit = { m -> if (utama != null) TombolTimbul(aksiUtama, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(utama, timbul = true) } else TombolDatar(aksiUtama, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(utamaDatar) } }
        val l: @Composable (Modifier) -> Unit = { m -> TombolDatar(aksiLain, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(lain) } }
        if (pendek) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { l(Modifier.weight(1f)); u(Modifier.weight(1f)) }
        else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { u(Modifier.fillMaxWidth()); l(Modifier.fillMaxWidth()) }
    }
    Surface(shape = RoundedCornerShape(28.dp), color = w.kartu, contentColor = w.teks, border = BorderStroke(1.dp, w.garis), modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp).widthIn(max = if (pendek) 480.dp else 380.dp).fillMaxWidth()) {
        Column(Modifier.padding(if (pendek) 16.dp else 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Yang bergulir hanya isinya; tombolnya selalu utuh di bawah
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!pendek) {
                    val (ikon, warna, latar) = when (keadaan) { is Keadaan.Siap -> Triple(Icons.Default.Check, w.baik, w.baikBg); is Keadaan.Gagal -> Triple(Icons.Default.Refresh, w.kurang, w.kurangBg); else -> Triple(Icons.Default.Download, w.baik, w.baikBg) }
                    Box(Modifier.size(60.dp).background(latar, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Icon(ikon, null, tint = warna, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.height(14.dp))
                }
                Text(when { keadaan is Keadaan.Siap && menungguIzin -> "Izinkan Pemasangan"; keadaan is Keadaan.Siap -> "Siap Dipasang"; keadaan is Keadaan.Gagal -> "Unduhan Belum Selesai"; sibuk(keadaan) -> "Mengunduh Pembaruan"
                        versi == versiSaya && !info.percobaan -> "Perbaikan Penagaya $versi"; else -> "Penagaya $versi Tersedia" },
                    color = w.teks, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(4.dp))
                @Composable fun kecil(t: String) = Text(t, color = w.redup, fontSize = 13.5.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
                when (keadaan) {
                    is Keadaan.Mengunduh, Keadaan.Memeriksa -> {
                        val m = keadaan as? Keadaan.Mengunduh
                        kecil(if (m == null) "Memeriksa berkas…" else if (m.total > 0) "${mb(m.sudah)} dari ${mb(m.total)} MB, ${(m.bagian * 100).toInt()}%" else "${mb(m.sudah)} MB")
                        val batang = Modifier.padding(top = 14.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        if (m != null && m.total > 0) LinearProgressIndicator({ m.bagian }, batang, color = w.aksen, trackColor = w.garis, gapSize = 0.dp, drawStopIndicator = {})
                        else LinearProgressIndicator(batang, color = w.aksen, trackColor = w.garis)
                    }
                    is Keadaan.Siap -> kecil(if (menungguIzin) "Android meminta izin sekali saja. Nyalakan \"Izinkan dari sumber ini\" untuk Penagaya, lalu kembali ke sini." else "Data Anda tetap ada. Aplikasi lama hanya diganti dengan yang baru.")
                    is Keadaan.Gagal -> kecil(keadaan.pesan)
                    Keadaan.Diam -> {
                        kecil(listOf(if (info.percobaan) "Percobaan di APK uji" else if (versi == versiSaya) "Dirilis ${info.publishedLabel}" else "Versi Anda $versiSaya", if (ukuran.isBlank()) "" else "Ukuran\u00A0$ukuran").filter { it.isNotBlank() }.joinToString(". "))
                        Column(Modifier.padding(top = if (pendek) 10.dp else 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(w.latar).heightIn(max = with(androidx.compose.ui.platform.LocalDensity.current) { 240.sp.toDp() }).verticalScroll(rememberScrollState()).padding(14.dp)) {
                            Text("Yang Baru", color = w.teks, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
                            Text(info.notes.ifBlank { "Perbaikan dan penyempurnaan Penagaya." }, color = w.redup, fontSize = 13.5.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(if (pendek) 12.dp else 18.dp))
            when {
                sibuk(keadaan) -> tombol(null, onTutup, "Batalkan", onBatal, if (sempit || pendek) "Sembunyikan" else "Lanjut di Latar Belakang")
                keadaan is Keadaan.Siap && menungguIzin -> tombol("Buka Izin", onIzin, "Nanti", onTutup)
                keadaan is Keadaan.Siap -> tombol("Pasang", onPasang, "Nanti", onTutup)
                keadaan is Keadaan.Gagal -> tombol("Coba Lagi", onUnduh, "Nanti", onTutup)
                else -> tombol(if (sempit) "Perbarui" else "Perbarui Sekarang", onUnduh, "Nanti", onTutup)
            }
        }
    }
}
