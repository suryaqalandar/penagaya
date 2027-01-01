package com.penagaya.ui

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.data.database.entity.Note
import com.penagaya.util.PenaAi
import com.penagaya.util.PenaKoreksi
import com.penagaya.util.PenaPeriksa
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class PenaWarna(val gelap: Boolean) {
    val teks = if (gelap) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val redup = if (gelap) Color(0xFF94A3B8) else Color(0xFF64748B)
    val garis = if (gelap) Color(0xFF334155) else Color(0xFFDDE5E5)
    val kartu = if (gelap) Color(0xFF1E293B) else Color.White
    val aksen = penaAccent(gelap); val lembut = penaSoft(gelap)
}
internal enum class GayaPena { UTAMA, DATAR, LEMBUT }

/** Tombol halaman Pena AI: hijau untuk langkah utama, putih untuk pasangannya, hijau muda untuk yang berulang di tiap baris. */
@Composable
internal fun PenaTombol(label: String, gaya: GayaPena, w: PenaWarna, modifier: Modifier = Modifier, tinggi: Dp = 48.dp, aktif: Boolean = true, onClick: () -> Unit) {
    val (latar, isi) = when (gaya) { GayaPena.UTAMA -> PenaGreen to Color.White; GayaPena.DATAR -> w.kartu to w.aksen; GayaPena.LEMBUT -> (if (w.gelap) Color(0xFF134E4A) else Color(0xFFDDEEEC)) to w.aksen }
    Button(
        onClick, modifier.heightIn(min = tinggi), enabled = aktif, shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        border = if (gaya == GayaPena.DATAR) BorderStroke(1.dp, w.garis) else null,
        colors = ButtonDefaults.buttonColors(containerColor = latar, contentColor = isi, disabledContainerColor = w.garis, disabledContentColor = w.redup)
    ) { Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2) }
}

/** Dua tombol berdampingan; ditumpuk bila hurufnya besar. */
@Composable
internal fun DuaTombol(kiri: @Composable (Modifier) -> Unit, kanan: @Composable (Modifier) -> Unit) {
    if (hurufBesar()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { kanan(Modifier.fillMaxWidth()); kiri(Modifier.fillMaxWidth()) }
    else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { kiri(Modifier.weight(1f)); kanan(Modifier.weight(1f)) }
}

private const val DRAF = "periksa_draf"

/** Halaman Periksa Naskah. [awal]: naskah dari obrolan; kosong bila dibuka dari menu. [onPakai] memasang hasilnya ke obrolan. */
@Composable
internal fun PeriksaNaskahPage(awal: String?, keys: PenaAi.Keys, catatan: List<Note>, isDarkTheme: Boolean, onPakai: ((String) -> Unit)?, onSimpanCatatan: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val w = remember(isDarkTheme) { PenaWarna(isDarkTheme) }
    val prefs = remember { context.getSharedPreferences("pena_ui_prefs", Context.MODE_PRIVATE) }
    var teks by remember { mutableStateOf(awal ?: prefs.getString(DRAF, null).orEmpty()) }
    var hasil by remember { mutableStateOf<PenaPeriksa.Hasil?>(null) }
    var putusan by remember { mutableStateOf<Map<Int, Boolean>>(emptyMap()) }
    var kerja by remember { mutableStateOf<Job?>(null) }
    var galat by remember { mutableStateOf<String?>(null) }
    var pilih by remember { mutableStateOf(false) }
    fun ubah(t: String) { teks = t; galat = null; if (awal == null) prefs.edit().putString(DRAF, t).apply() }
    fun periksa() {
        galat = null
        kerja = scope.launch {
            try { val h = PenaPeriksa.periksa(context, keys, teks); putusan = emptyMap(); hasil = h }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { galat = PenaAi.friendlyError(e) }
            finally { kerja = null }
        }
    }
    val kini = remember(teks, hasil, putusan) { hasil?.let { naskahBetul(teks, it.temuan, putusan) } ?: teks }
    val mundur = { when { kerja != null -> kerja?.cancel(); pilih -> pilih = false; hasil != null -> { ubah(kini); hasil = null }; else -> onClose() } }
    PenaPage(if (pilih) "Pilih Catatan" else "Periksa Naskah", if (hasil != null) "Ketuk Betulkan untuk memasang perbaikannya" else "Pena AI", isDarkTheme, { mundur() }, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks) { kerja?.cancel(); if (pilih) pilih = false else onClose() } }) {
        val h = hasil
        when {
            pilih -> PilihCatatan(catatan, w) { ubah(naskahCatatan(it.title, it.content)); pilih = false }
            h != null -> HasilPeriksa(h, kini, putusan, w, { putusan = it }, {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Naskah", kini)); Toast.makeText(context, "Disalin", Toast.LENGTH_SHORT).show()
            }, { onSimpanCatatan(kini) }, onPakai?.let { { it(kini) } })
            else -> MasukanPeriksa(teks, ::ubah, kerja != null, galat, w, {
                val isi = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                if (isi.isNullOrEmpty()) Toast.makeText(context, "Belum ada teks yang disalin", Toast.LENGTH_SHORT).show() else ubah(isi)
            }, { pilih = true }.takeIf { catatan.isNotEmpty() }, ::periksa) { kerja?.cancel() }
        }
    }
}

/** Naskah sesudah semua temuan yang disetujui dipasang; yang mengganti seluruh baris didahulukan. */
internal fun naskahBetul(asli: String, temuan: List<PenaPeriksa.Temuan>, putusan: Map<Int, Boolean>): String =
    temuan.filterIndexed { i, _ -> putusan[i] == true }.sortedByDescending { it.lama.length }.fold(asli) { s, t -> PenaPeriksa.pasang(s, t) }

@Composable
internal fun ColumnScope.MasukanPeriksa(teks: String, onTeks: (String) -> Unit, sibuk: Boolean, galat: String?, w: PenaWarna, onTempel: () -> Unit, onCatatan: (() -> Unit)?, onPeriksa: () -> Unit, onBatal: () -> Unit) {
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().padding(horizontal = 20.dp)) {
        Column(Modifier.weight(1f)) {
            Text("Tempel khutbah, kultum, atau materi Anda. Pena AI menunjukkan kesalahannya, Anda yang memutuskan.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(vertical = 8.dp))
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp))) {
                BasicTextField(
                    teks, onTeks, Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), enabled = !sibuk, cursorBrush = SolidColor(w.aksen),
                    textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 16.sp, lineHeight = 25.sp, color = w.teks),
                    decorationBox = { isi -> if (teks.isEmpty()) Text("Tulis atau tempel naskah di sini", fontSize = 16.sp, color = w.redup); isi() }
                )
            }
        }
        galat?.let { Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = if (w.gelap) Color(0xFFFCA5A5) else Color(0xFFB91C1C), modifier = Modifier.padding(top = 10.dp)) }
        Spacer(Modifier.height(12.dp))
        if (sibuk) {
            ThinkingLine("Memeriksa naskah…", w.gelap, Modifier.padding(bottom = 12.dp))
            PenaTombol("Batalkan", GayaPena.DATAR, w, Modifier.fillMaxWidth(), onClick = onBatal)
        } else {
            if (onCatatan == null) PenaTombol("Tempel", GayaPena.DATAR, w, Modifier.fillMaxWidth(), onClick = onTempel)
            else DuaTombol({ m -> PenaTombol("Tempel", GayaPena.DATAR, w, m, onClick = onTempel) }, { m -> PenaTombol("Dari Catatan", GayaPena.DATAR, w, m, onClick = onCatatan) })
            Spacer(Modifier.height(10.dp))
            PenaTombol("Periksa", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), 52.dp, aktif = teks.trim().length >= 40, onClick = onPeriksa)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ColumnScope.PilihCatatan(catatan: List<Note>, w: PenaWarna, onPilih: (Note) -> Unit) {
    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(catatan.sortedByDescending { it.updatedAt }) { _, n ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(16.dp)).clickable { onPilih(n) }.padding(16.dp)) {
                Text(n.title.ifBlank { "Tanpa judul" }, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = w.teks, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(remember(n.id) { naskahCatatan("", n.content).replace('\n', ' ').take(140) }, fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun ColumnScope.HasilPeriksa(h: PenaPeriksa.Hasil, naskah: String, putusan: Map<Int, Boolean>, w: PenaWarna, onPutusan: (Map<Int, Boolean>) -> Unit, onSalin: () -> Unit, onCatatan: () -> Unit, onPakai: (() -> Unit)?) {
    val sisa = h.temuan.indices.filter { it !in putusan && h.temuan[it].bisa }
    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(if (h.temuan.isEmpty()) "Tidak ada kesalahan yang ditemukan" else "${h.temuan.size} temuan", fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, color = w.teks)
            h.ringkasan().takeIf { it.isNotEmpty() }?.let { Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 2.dp)) }
            Text("Nukilan kitab tidak dicocokkan ke kitabnya. Temuan AI bisa keliru, periksa kembali.", fontSize = 13.sp, lineHeight = 19.sp, color = w.redup, modifier = Modifier.padding(top = 6.dp))
        }
        itemsIndexed(h.temuan) { i, t ->
            when (val p = putusan[i]) {
                null -> KartuTemuan(t, w, { onPutusan(putusan + (i to false)) }, { onPutusan(putusan + (i to true)) })
                else -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(w.lembut).padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (p) Icons.Default.Check else Icons.Default.Remove, null, tint = if (p) w.aksen else w.redup, modifier = Modifier.size(19.dp))
                    Text(if (p) t.tampilBaru else t.tampilLama, fontFamily = if (t.arab) com.penagaya.util.ArabicText.amiri else null, fontSize = if (t.arab) 19.sp else 15.sp, color = if (p) w.teks else w.redup, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    TextButton({ onPutusan(putusan - i) }) { Text("Urungkan", color = w.aksen, fontSize = 14.sp) }
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
    Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (sisa.isNotEmpty()) PenaTombol(if (sisa.size == 1) "Betulkan" else "Betulkan Semua (${sisa.size})", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), 52.dp) { onPutusan(putusan + sisa.associateWith { true }) }
        else {
            if (onPakai != null && putusan.containsValue(true)) PenaTombol("Pakai di Obrolan", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), 52.dp, onClick = onPakai)
            DuaTombol({ m -> PenaTombol("Salin", GayaPena.DATAR, w, m, onClick = onSalin) }, { m -> PenaTombol("Simpan ke Catatan", if (onPakai == null) GayaPena.UTAMA else GayaPena.DATAR, w, m, onClick = onCatatan) })
        }
    }
}

@Composable
private fun KartuTemuan(t: PenaPeriksa.Temuan, w: PenaWarna, onBiarkan: () -> Unit, onBetulkan: () -> Unit) {
    val (latar, warna) = if (t.jenis.penting) (if (w.gelap) Color(0xFF4A1F1C) to Color(0xFFFFB4AB) else Color(0xFFFDECEA) to Color(0xFF9B2C22)) else (if (w.gelap) Color(0xFF1C3352) to Color(0xFFA9CBF5) else Color(0xFFE6EFFA) to Color(0xFF23558F))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t.jenis.label, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = warna, modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(latar).padding(horizontal = 10.dp, vertical = 3.dp))
            if (t.letak.size > 1) Text("${t.letak.size} tempat", fontSize = 13.sp, color = w.redup, modifier = Modifier.padding(start = 10.dp))
        }
        Spacer(Modifier.height(8.dp))
        @Composable fun kata(s: String, lama: Boolean) {
            val arab = s.any { it in '\u0621'..'\u064A' }
            CompositionLocalProvider(LocalLayoutDirection provides if (arab) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(s, fontFamily = if (arab) com.penagaya.util.ArabicText.amiri else null, fontSize = if (arab) 22.sp else 16.sp, lineHeight = if (arab) 40.sp else 23.sp, color = if (!lama) w.aksen else if (t.bisa) w.redup else w.teks,
                    textDecoration = if (lama && t.bisa && !arab) TextDecoration.LineThrough else null, modifier = Modifier.fillMaxWidth())
            }
        }
        kata(t.tampilLama, true); if (t.bisa) kata(t.tampilBaru, false)
        if (t.alasan.isNotEmpty()) Text(t.alasan, fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        if (!t.bisa) PenaTombol("Mengerti", GayaPena.DATAR, w, Modifier.fillMaxWidth(), 44.dp, onClick = onBiarkan)
        else DuaTombol({ m -> PenaTombol("Biarkan", GayaPena.DATAR, w, m, 44.dp, onClick = onBiarkan) }, { m -> PenaTombol("Betulkan", GayaPena.LEMBUT, w, m, 44.dp, onClick = onBetulkan) })
    }
}

// ---------- Ingat Koreksi Saya ----------

/** Tampil di bawah jawaban sesudah pengguna meminta mengganti kata. */
@Composable
internal fun TawaranIngat(l: List<PenaKoreksi.Butir>, w: PenaWarna, onTidak: () -> Unit, onIngat: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.lembut).border(1.dp, w.garis, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text("Ingat untuk seterusnya?", fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = w.teks)
        l.take(5).forEach { b ->
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(b.lama, fontSize = 15.sp, color = w.redup, modifier = Modifier.weight(1f, fill = false))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, "menjadi", tint = w.redup, modifier = Modifier.padding(horizontal = 10.dp).size(17.dp))
                Text(b.baru, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = w.aksen, modifier = Modifier.weight(1f, fill = false))
            }
        }
        if (l.size > 5) Text("dan ${l.size - 5} kata lain", fontSize = 14.sp, color = w.redup, modifier = Modifier.padding(top = 8.dp))
        Text("Pena AI tidak akan memakai kata itu lagi di naskah ${if (l.first().jawa) "Jawa" else "Indonesia"} berikutnya.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp))
        DuaTombol({ m -> PenaTombol("Kali Ini Saja", GayaPena.DATAR, w, m, 44.dp, onClick = onTidak) }, { m -> PenaTombol("Ingat", GayaPena.UTAMA, w, m, 44.dp, onClick = onIngat) })
    }
}

@Composable
internal fun KoreksiPage(isDarkTheme: Boolean, onClose: () -> Unit) {
    val w = remember(isDarkTheme) { PenaWarna(isDarkTheme) }
    PenaPage("Koreksi Saya", "Dipakai di semua naskah Pena AI", isDarkTheme, onClose, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks, onClose) }) { IsiKoreksi(w) }
}

@Composable
internal fun ColumnScope.IsiKoreksi(w: PenaWarna) {
    val context = LocalContext.current; val l = PenaKoreksi.daftar
    var tambah by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(if (l.isEmpty()) "Belum ada kata yang diingat. Di obrolan, tulis misalnya \"Kata nggilut ganti nindakaken\", lalu ketuk Ingat." else "Tersimpan di HP ini dan ikut Backup.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup)
        if (l.isNotEmpty()) Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp))) {
            l.forEachIndexed { i, b ->
                if (i > 0) Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(w.garis))
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(b.lama, fontSize = 16.sp, lineHeight = 22.sp, color = w.teks)
                        Text("menjadi ${b.baru}, naskah ${if (b.jawa) "Jawa" else "Indonesia"}", fontSize = 13.5.sp, lineHeight = 19.sp, color = w.redup)
                    }
                    PageAction(Icons.Default.DeleteOutline, "Hapus koreksi ${b.lama}", if (w.gelap) Color(0xFFFCA5A5) else Color(0xFFB42318)) { PenaKoreksi.hapus(context, b) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (!tambah) PenaTombol("Tambah Koreksi", GayaPena.DATAR, w, Modifier.fillMaxWidth()) { tambah = true }
        else {
            var lama by remember { mutableStateOf("") }; var baru by remember { mutableStateOf("") }; var jawa by remember { mutableStateOf(true) }
            val b = PenaKoreksi.Butir(lama.trim(), baru.trim(), jawa)
            @Composable fun kolom(nilai: String, judul: String, ganti: (String) -> Unit) = OutlinedTextField(nilai, { ganti(it.replace('\n', ' ').take(60)) }, Modifier.fillMaxWidth().padding(bottom = 10.dp), label = { Text(judul) }, singleLine = true, shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = w.aksen, focusedLabelColor = w.aksen, unfocusedBorderColor = w.garis, unfocusedLabelColor = w.redup, cursorColor = w.aksen, focusedTextColor = w.teks, unfocusedTextColor = w.teks))
            kolom(lama, "Kata yang dihindari") { lama = it }; kolom(baru, "Gantinya") { baru = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                listOf(true to "Naskah Jawa", false to "Naskah Indonesia").forEach { (j, t) ->
                    Box(Modifier.weight(1f, fill = false).clip(RoundedCornerShape(14.dp)).background(if (jawa == j) PenaGreen else w.lembut).clickable { jawa = j }.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(t, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, color = if (jawa == j) Color.White else w.teks)
                    }
                }
            }
            DuaTombol({ m -> PenaTombol("Batal", GayaPena.DATAR, w, m) { tambah = false } }, { m -> PenaTombol("Simpan", GayaPena.UTAMA, w, m, aktif = PenaKoreksi.sah(b)) { PenaKoreksi.ingat(context, listOf(b)); tambah = false } })
        }
        Spacer(Modifier.height(24.dp))
    }
}
