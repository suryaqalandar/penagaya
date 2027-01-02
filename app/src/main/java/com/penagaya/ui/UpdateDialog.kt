package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.penagaya.util.UpdateChecker
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle

/** Rilis yang sedang ditawarkan. Di luar komposisi supaya tidak hilang saat HP diputar. */
object PembaruanLayar {
    var info by mutableStateOf<UpdateChecker.UpdateInfo?>(null)
    /** Kotaknya sedang terbuka; bila tidak, menunggu beranda. */
    var terbuka by mutableStateOf(false)
    var antre by mutableStateOf(false)

    fun tawarkan(context: android.content.Context, i: UpdateChecker.UpdateInfo, langsung: Boolean) {
        info = i; if (langsung) buka(context) else antre = true
    }
    fun buka(context: android.content.Context) { antre = false; terbuka = true; UpdateChecker.tampil(context) }
    /** "Nanti", juga sesudah halaman unduh dibuka: bila pembaruannya belum jadi dipasang, diingatkan lagi enam jam kemudian. */
    fun tutup(context: android.content.Context) { terbuka = false; info = null; antre = false; UpdateChecker.nanti(context) }
}

/**
 * Memeriksa pembaruan selama aplikasi tampil, lalu menampilkannya di tengah layar. Hanya muncul di beranda ([diBeranda]),
 * supaya tidak menyela Mode Mimbar, mengetik, atau pekerjaan di portal.
 */
@Composable
fun PemberitahuanPembaruan(diBeranda: Boolean, isDarkTheme: Boolean, jendelaAktif: Boolean = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused) {
    val context = LocalContext.current; val layar = PembaruanLayar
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
    LaunchedEffect(layar.antre, diBeranda, jendelaAktif) { if (layar.antre && diBeranda && jendelaAktif) { delay(400); layar.buka(context) } }
    if (layar.terbuka) layar.info?.let { UpdateDialog(it, isDarkTheme) { layar.tutup(context) } }
}

/** Pembaruan aplikasi. Penagaya tidak mengunduh atau memasang apa pun sendiri: tombolnya membuka halaman unduh di peramban. */
@Composable
fun UpdateDialog(info: UpdateChecker.UpdateInfo, isDarkTheme: Boolean, onTutup: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        IsiPembaruan(info, com.penagaya.BuildConfig.VERSION_NAME.substringBefore("-"), isDarkTheme,
            onPerbarui = { if (UpdateChecker.bukaHalamanUnduh(context)) onTutup() else android.widget.Toast.makeText(context, "Peramban di HP ini tidak bisa dibuka.", android.widget.Toast.LENGTH_LONG).show() }, onTutup = onTutup)
    }
}

private fun mb(b: Long) = "%.1f".format(java.util.Locale("id", "ID"), b / 1_048_576.0)

@Composable
internal fun IsiPembaruan(info: UpdateChecker.UpdateInfo, versiSaya: String, isDarkTheme: Boolean, onPerbarui: () -> Unit, onTutup: () -> Unit) {
    val w = remember(isDarkTheme) { SkpWarna(isDarkTheme) }; val pendek = layarPendek(); val sempit = hurufBesar()
    val versi = info.tag.removePrefix("v").removePrefix("V"); val ukuran = if (info.apkSizeBytes > 0) "${mb(info.apkSizeBytes)}\u00A0MB" else ""
    Surface(shape = RoundedCornerShape(28.dp), color = w.kartu, contentColor = w.teks, border = BorderStroke(1.dp, w.garis), modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp).widthIn(max = if (pendek) 480.dp else 380.dp).fillMaxWidth()) {
        Column(Modifier.padding(if (pendek) 16.dp else 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Yang bergulir hanya isinya; tombolnya selalu utuh di bawah
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!pendek) {
                    Box(Modifier.size(60.dp).background(w.baikBg, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Download, null, tint = w.baik, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.height(14.dp))
                }
                Text(if (versi == versiSaya && !info.percobaan) "Perbaikan Penagaya $versi" else "Penagaya $versi Tersedia",
                    color = w.teks, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(4.dp))
                Text(listOf(if (info.percobaan) "Percobaan di APK uji" else if (versi == versiSaya) "Dirilis ${info.publishedLabel}" else "Versi Anda $versiSaya", if (ukuran.isBlank()) "" else "Ukuran\u00A0$ukuran").filter { it.isNotBlank() }.joinToString(". "),
                    color = w.redup, fontSize = 13.5.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
                val gulir = rememberScrollState()
                Box(Modifier.padding(top = if (pendek) 10.dp else 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(w.latar).heightIn(max = with(androidx.compose.ui.platform.LocalDensity.current) { 240.sp.toDp() })) {
                    Column(Modifier.fillMaxWidth().verticalScroll(gulir).padding(14.dp)) {
                        Text("Yang Baru", color = w.teks, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
                        Text(info.notes.ifBlank { "Perbaikan dan penyempurnaan Penagaya." }, color = w.redup, fontSize = 13.5.sp, lineHeight = 20.sp)
                    }
                    // Tepinya memudar selama masih ada isi di arah itu
                    val pudar = listOf(w.latar.copy(alpha = 0f), w.latar)
                    if (gulir.canScrollForward) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(44.dp).background(Brush.verticalGradient(pudar)))
                    if (gulir.canScrollBackward) Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(28.dp).background(Brush.verticalGradient(pudar.reversed())))
                }
            }
            Spacer(Modifier.height(if (pendek) 12.dp else 18.dp))
            // Tombol utama di atas dan pasangannya di bawah; berdampingan bila layarnya pendek
            val utama: @Composable (Modifier) -> Unit = { m -> TombolTimbul(onPerbarui, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol(if (sempit) "Perbarui" else "Perbarui Sekarang", timbul = true) } }
            val nanti: @Composable (Modifier) -> Unit = { m -> TombolDatar(onTutup, isDarkTheme, m.setinggi(50.dp), isi = ISI_TOMBOL) { TeksTombol("Nanti") } }
            if (pendek) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { nanti(Modifier.weight(1f)); utama(Modifier.weight(1f)) }
            else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { utama(Modifier.fillMaxWidth()); nanti(Modifier.fillMaxWidth()) }
        }
    }
}
