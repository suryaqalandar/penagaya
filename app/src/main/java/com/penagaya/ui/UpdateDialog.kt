package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.penagaya.util.UnduhPembaruan
import com.penagaya.util.UnduhPembaruan.Keadaan
import com.penagaya.util.UpdateChecker

/** Pembaruan aplikasi: diunduh di sini juga, lalu dibuka ke pemasang Android. [onTutup] tidak menghentikan unduhan. */
@Composable
fun UpdateDialog(info: UpdateChecker.UpdateInfo, isDarkTheme: Boolean, onTutup: () -> Unit, onSkip: () -> Unit) {
    val context = LocalContext.current
    val keadaan by UnduhPembaruan.keadaan.collectAsState()
    var menungguIzin by rememberSaveable { mutableStateOf(false) }
    var sudahDibuka by rememberSaveable { mutableStateOf(false) }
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
    val sibuk = keadaan is Keadaan.Mengunduh || keadaan is Keadaan.Memeriksa
    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = !sibuk)) {
        IsiPembaruan(info, keadaan, menungguIzin, isDarkTheme,
            onUnduh = { sudahDibuka = false; UnduhPembaruan.mulai(context, info) }, onBatal = { UnduhPembaruan.batal() },
            onPasang = { (keadaan as? Keadaan.Siap)?.let { pasang(it) } }, onIzin = { UnduhPembaruan.bukaIzin(context) }, onTutup = onTutup, onSkip = onSkip)
    }
}

private fun mb(b: Long) = "%.1f".format(java.util.Locale("id", "ID"), b / 1_048_576.0)

@Composable
internal fun IsiPembaruan(
    info: UpdateChecker.UpdateInfo, keadaan: Keadaan, menungguIzin: Boolean, isDarkTheme: Boolean,
    onUnduh: () -> Unit, onBatal: () -> Unit, onPasang: () -> Unit, onIzin: () -> Unit, onTutup: () -> Unit, onSkip: () -> Unit
) {
    val w = remember(isDarkTheme) { SkpWarna(isDarkTheme) }; val pendek = layarPendek()
    @Composable fun utama(t: String, m: Modifier, aksi: () -> Unit) = TombolTimbul(aksi, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(t, timbul = true) }
    @Composable fun putih(t: String, m: Modifier, aksi: () -> Unit) = TombolDatar(aksi, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(t) }
    @Composable fun berdua(kiri: @Composable (Modifier) -> Unit, kanan: @Composable (Modifier) -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { kiri(Modifier.weight(1f)); kanan(Modifier.weight(1f)) }
    Surface(shape = RoundedCornerShape(28.dp), color = w.kartu, contentColor = w.teks, border = BorderStroke(1.dp, w.garis), modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).widthIn(max = 480.dp).fillMaxWidth()) {
        Column(Modifier.padding(if (pendek) 16.dp else 22.dp)) {
            Text(when { keadaan is Keadaan.Siap && menungguIzin -> "Izinkan Pemasangan"; keadaan is Keadaan.Siap -> "Siap Dipasang"; keadaan is Keadaan.Gagal -> "Unduhan Belum Selesai"; keadaan is Keadaan.Diam -> "Pembaruan Tersedia"; else -> "Mengunduh Pembaruan" },
                color = w.teks, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            Kecil(listOf(info.title, info.publishedLabel, if (info.apkSizeBytes > 0) "${mb(info.apkSizeBytes)} MB" else "").filter { it.isNotBlank() }.joinToString(", "), w, Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(if (pendek) 10.dp else 16.dp))
            // Yang bergulir hanya isinya; tombolnya selalu utuh di bawah
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                when (keadaan) {
                    is Keadaan.Mengunduh, Keadaan.Memeriksa -> {
                        val m = keadaan as? Keadaan.Mengunduh
                        if (m != null && m.total > 0) LinearProgressIndicator({ m.bagian }, Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)), color = w.aksen, trackColor = w.garis, drawStopIndicator = {})
                        else LinearProgressIndicator(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)), color = w.aksen, trackColor = w.garis)
                        Kecil(if (m == null) "Memeriksa berkas…" else if (m.total > 0) "${mb(m.sudah)} dari ${mb(m.total)} MB, ${(m.bagian * 100).toInt()}%" else "${mb(m.sudah)} MB", w, Modifier.padding(top = 10.dp))
                    }
                    is Keadaan.Siap -> Kecil(if (menungguIzin) "Android meminta izin sekali saja. Nyalakan \"Izinkan dari sumber ini\" untuk Penagaya, lalu kembali ke sini." else "Aplikasi lama akan tertimpa dan data Anda tetap ada.", w)
                    is Keadaan.Gagal -> Kecil(keadaan.pesan, w)
                    Keadaan.Diam -> Text(info.notes.ifBlank { "Perbaikan dan penyempurnaan Penagaya." }, color = w.redup, fontSize = 13.5.sp, lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(w.latar).heightIn(max = 280.dp).verticalScroll(rememberScrollState()).padding(14.dp))
                }
            }
            Spacer(Modifier.height(if (pendek) 12.dp else 20.dp))
            when {
                keadaan is Keadaan.Mengunduh || keadaan is Keadaan.Memeriksa -> putih("Batal", Modifier.fillMaxWidth(), onBatal)
                keadaan is Keadaan.Siap && menungguIzin -> berdua({ putih("Nanti", it, onTutup) }, { utama("Buka Izin", it, onIzin) })
                keadaan is Keadaan.Siap -> berdua({ putih("Nanti", it, onTutup) }, { utama("Pasang", it, onPasang) })
                keadaan is Keadaan.Gagal -> berdua({ putih("Nanti", it, onTutup) }, { utama("Coba Lagi", it, onUnduh) })
                else -> {
                    berdua({ putih("Nanti", it, onTutup) }, { utama("Unduh", it, onUnduh) })
                    Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onSkip).heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text("Lewati Versi Ini", color = w.redup, fontSize = 13.5.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
    }
}
