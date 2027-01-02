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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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

internal class PenaWarna(val gelap: Boolean, kartu: Color? = null, garis: Color? = null) {
    val teks = if (gelap) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val redup = if (gelap) Color(0xFF94A3B8) else Color(0xFF64748B)
    val garis = garis ?: if (gelap) Color(0xFF334155) else Color(0xFFDDE5E5)
    val kartu = kartu ?: if (gelap) Color(0xFF1E293B) else Color.White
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
    ) { Text(label, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp, textAlign = TextAlign.Center, maxLines = 2) }
}

/** Dua tombol berdampingan; ditumpuk bila hurufnya besar. */
@Composable
internal fun DuaTombol(kiri: @Composable (Modifier) -> Unit, kanan: @Composable (Modifier) -> Unit) {
    if (hurufBesar()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { kanan(Modifier.fillMaxWidth()); kiri(Modifier.fillMaxWidth()) }
    else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { kiri(Modifier.weight(1f)); kanan(Modifier.weight(1f)) }
}

private const val DRAF = "periksa_draf"

/** Halaman Periksa Naskah. [awal]: naskah dari obrolan, langsung diperiksa; kosong bila dibuka dari menu. [onPakai] memasang hasilnya ke obrolan. */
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
    var tanya by remember { mutableStateOf(false) }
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
    // Dibuka dari tombol di bawah naskah: tidak perlu mengetuk Periksa dua kali
    LaunchedEffect(Unit) { if (awal != null) periksa() }
    val kini = remember(teks, hasil, putusan) { hasil?.let { naskahBetul(teks, it.temuan, putusan) } ?: teks }
    val keNaskah = { ubah(kini); hasil = null; putusan = emptyMap() }
    // Perbaikan yang belum dipakai tidak hilang diam-diam: dari menu tersimpan sebagai draf, dari obrolan ditanyakan
    val tutup = { kerja?.cancel(); if (awal == null) { ubah(kini); onClose() } else if (kini != awal && onPakai != null) tanya = true else onClose() }
    val mundur = { when { kerja != null -> kerja?.cancel(); pilih -> pilih = false; hasil != null -> keNaskah(); else -> tutup() } }
    PenaPage(if (pilih) "Pilih Catatan" else "Periksa Naskah", "Pena AI", isDarkTheme, { mundur() }, sempit = true, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks) { if (pilih) pilih = false else tutup() } }) {
        val h = hasil
        val salin = { (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Naskah", kini)); Toast.makeText(context, "Disalin", Toast.LENGTH_SHORT).show() }
        when {
            pilih -> PilihCatatan(catatan, w) { ubah(naskahCatatan(it.title, it.content)); pilih = false }
            h != null -> HasilPeriksa(h, teks, putusan, w, { putusan = it }, salin, { onSimpanCatatan(kini) }, { keNaskah() }, { ubah(kini); hasil = null; periksa() }, onPakai?.let { { it(kini) } }, onClose)
            else -> MasukanPeriksa(teks, ::ubah, kerja != null, galat, w, {
                val isi = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                if (isi.isNullOrEmpty()) Toast.makeText(context, "Belum ada teks yang disalin", Toast.LENGTH_SHORT).show() else ubah(isi)
            }, { pilih = true }.takeIf { catatan.isNotEmpty() }, ::periksa) { kerja?.cancel() }
        }
    }
    if (tanya) AlertDialog(
        { tanya = false }, title = { Text("Pakai perbaikannya?", fontWeight = FontWeight.Medium, fontSize = 19.sp) }, text = { Text("Naskah di obrolan belum berubah.", fontSize = 15.sp, lineHeight = 22.sp) },
        confirmButton = { TextButton({ tanya = false; onPakai?.invoke(kini) }) { Text("Pakai di Obrolan", color = w.aksen, fontSize = 15.sp) } }, dismissButton = { TextButton({ tanya = false; onClose() }) { Text("Buang", color = w.redup, fontSize = 15.sp) } },
        containerColor = if (w.gelap) Color(0xFF1E293B) else Color.White, titleContentColor = w.teks, textContentColor = w.redup, shape = RoundedCornerShape(24.dp)
    )
}

/** Naskah sesudah semua temuan yang disetujui dipasang; yang mengganti seluruh baris didahulukan. */
internal fun naskahBetul(asli: String, temuan: List<PenaPeriksa.Temuan>, putusan: Map<Int, Boolean>): String =
    temuan.filterIndexed { i, _ -> putusan[i] == true }.sortedByDescending { it.lama.length }.fold(asli) { s, t -> PenaPeriksa.pasang(s, t) }

@Composable
internal fun ColumnScope.MasukanPeriksa(teks: String, onTeks: (String) -> Unit, sibuk: Boolean, galat: String?, w: PenaWarna, onTempel: () -> Unit, onCatatan: (() -> Unit)?, onPeriksa: () -> Unit, onBatal: () -> Unit) {
    val isi = teks.trim(); val sempit = pendek()
    var terhapus by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().padding(horizontal = 20.dp)) {
        if (isi.isEmpty() && !sempit) Text("Tempel khutbah, kultum, atau materi Anda. Pena AI menunjukkan kesalahannya, Anda yang memutuskan.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp))) {
            BasicTextField(
                teks, { terhapus = null; onTeks(it) }, Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), enabled = !sibuk, cursorBrush = SolidColor(w.aksen),
                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 16.sp, lineHeight = 25.sp, color = if (sibuk) w.redup else w.teks),
                decorationBox = { kolom -> Box { if (teks.isEmpty()) Text("Tulis atau tempel naskah di sini", fontSize = 16.sp, lineHeight = 25.sp, color = w.redup); kolom() } }
            )
        }
        galat?.let { Text(it, fontSize = 14.sp, lineHeight = 20.sp, color = if (w.gelap) Color(0xFFFCA5A5) else Color(0xFFB91C1C), modifier = Modifier.padding(top = 10.dp)) }
        if (sibuk) {
            ThinkingLine("Memeriksa naskah…", w.gelap, Modifier.padding(vertical = if (sempit) 8.dp else 14.dp), apaAdanya = true)
            PenaTombol("Batalkan", GayaPena.DATAR, w, Modifier.fillMaxWidth(), onClick = onBatal)
        } else if (isi.isEmpty()) {
            terhapus?.let { lama -> TextButton({ terhapus = null; onTeks(lama) }, Modifier.align(Alignment.End).offset(x = 12.dp)) { Text("Kembalikan naskah tadi", color = w.aksen, fontSize = 14.sp) } } ?: Spacer(Modifier.height(12.dp))
            if (onCatatan == null) PenaTombol("Tempel", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onTempel)
            else DuaTombol({ m -> PenaTombol("Dari Catatan", GayaPena.DATAR, w, m, onClick = onCatatan) }, { m -> PenaTombol("Tempel", GayaPena.UTAMA, w, m, onClick = onTempel) })
        } else {
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isi.length < 40) "Naskahnya masih terlalu pendek" else "${ribuan(isi.split(Regex("\\s+")).size)} kata", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.weight(1f))
                TextButton({ terhapus = teks; onTeks("") }, Modifier.offset(x = 12.dp)) { Text("Kosongkan", color = w.aksen, fontSize = 14.sp) }
            }
            PenaTombol("Periksa", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), aktif = isi.length >= 40, onClick = onPeriksa)
        }
        Spacer(Modifier.height(if (sempit) 8.dp else 16.dp))
    }
}
private fun ribuan(n: Int) = String.format(java.util.Locale("id", "ID"), "%,d", n)

@Composable
internal fun ColumnScope.PilihCatatan(catatan: List<Note>, w: PenaWarna, onPilih: (Note) -> Unit) {
    var cari by remember { mutableStateOf("") }
    val urut = remember(catatan) { catatan.sortedByDescending { it.updatedAt }.map { Triple(it, naskahCatatan("", it.content).replace('\n', ' ').trim(), it.title.ifBlank { "Tanpa judul" }) } }
    val tampil = remember(urut, cari) { if (cari.isBlank()) urut else urut.filter { (_, isi, judul) -> judul.contains(cari.trim(), true) || isi.contains(cari.trim(), true) } }
    if (catatan.size > 6) OutlinedTextField(
        cari, { cari = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), placeholder = { Text("Cari catatan", fontSize = 16.sp, color = w.redup) }, leadingIcon = { Icon(Icons.Default.Search, null, tint = w.redup) }, singleLine = true, shape = RoundedCornerShape(16.dp),
        trailingIcon = if (cari.isEmpty()) null else { { IconButton({ cari = "" }) { Icon(Icons.Default.Close, "Hapus pencarian", tint = w.redup, modifier = Modifier.size(20.dp)) } } }, colors = w.kolom(w.kartu)
    )
    LazyColumn(Modifier.fillMaxWidth().weight(1f).imePadding(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (tampil.isEmpty()) item { Text("Catatannya tidak ditemukan.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup) }
        itemsIndexed(tampil, key = { _, t -> t.first.id }) { _, (n, isi, judul) ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp)).clickable { onPilih(n) }.padding(16.dp)) {
                Text(judul, fontSize = 16.sp, lineHeight = 22.sp, color = w.teks, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (isi.isNotEmpty()) Text(isi.take(200), fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

/** [asli]: naskah yang diperiksa, untuk menunjukkan kalimat tempat katanya berada. */
@Composable
internal fun ColumnScope.HasilPeriksa(h: PenaPeriksa.Hasil, asli: String, putusan: Map<Int, Boolean>, w: PenaWarna, onPutusan: (Map<Int, Boolean>) -> Unit, onSalin: () -> Unit, onCatatan: () -> Unit, onLihat: () -> Unit, onUlang: () -> Unit, onPakai: (() -> Unit)?, onSelesai: () -> Unit) {
    val sisa = h.temuan.indices.filter { it !in putusan && h.temuan[it].bisa }; val dibetulkan = putusan.count { it.value }
    val context = LocalContext.current; var ditutup by remember(h) { mutableStateOf(false) }
    val tawaran = remember(h, asli, putusan, PenaKoreksi.daftar) { PenaPeriksa.layakDiingat(asli, h.temuan.filterIndexed { i, _ -> putusan[i] == true }) }
    val belumLengkap = h.ayatTidakTerbaca || h.aiGagal; val selesai = h.temuan.isNotEmpty() && putusan.size == h.temuan.size
    // Selesai dan tawaran mengingat ada di atas; tanpa ini terlewat bila pengguna sedang di bagian bawah
    val gulir = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(selesai) { if (selesai) gulir.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxWidth().weight(1f), gulir, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            if (h.temuan.isEmpty() && !belumLengkap || selesai) Icon(Icons.Outlined.CheckCircle, null, tint = w.aksen, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp).size(34.dp))
            Text(if (selesai) "Selesai" else if (h.temuan.isNotEmpty()) "${h.temuan.size} temuan" else if (belumLengkap) "Pemeriksaan belum lengkap" else "Tidak ada kesalahan yang ditemukan", fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, color = w.teks)
            val ket = if (selesai) listOfNotNull(dibetulkan.takeIf { it > 0 }?.let { "$it dibetulkan" }, (putusan.size - dibetulkan).takeIf { it > 0 }?.let { "$it dibiarkan" }).joinToString(", ") + "." else h.ringkasan()
            if (ket.isNotEmpty()) Text(ket, fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 2.dp))
            if (belumLengkap) TextButton(onUlang, Modifier.offset(x = (-12).dp)) { Text("Periksa Ulang", color = w.aksen, fontSize = 15.sp) }
        }
        if (selesai && tawaran.isNotEmpty() && !ditutup) item(key = "ingat") {
            TawaranPeriksa(tawaran, w) { dipilih -> PenaKoreksi.ingat(context, dipilih); ditutup = true; Toast.makeText(context, "Diingat. Daftarnya ada di Pengaturan, Koreksi Saya", Toast.LENGTH_SHORT).show() }
        }
        itemsIndexed(h.temuan, key = { i, _ -> i }) { i, t ->
            when (val p = putusan[i]) {
                null -> KartuTemuan(t, remember(asli, t) { PenaPeriksa.konteks(asli, t) }, w, { onPutusan(putusan + (i to false)) }, { onPutusan(putusan + (i to true)) })
                else -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(w.lembut).heightIn(min = 52.dp).padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (p) Icons.Default.Check else Icons.Default.Remove, if (p) "Dibetulkan" else "Dibiarkan", tint = if (p) w.aksen else w.redup, modifier = Modifier.size(19.dp))
                    Text(if (p) t.tampilBaru else t.tampilLama, fontFamily = if (t.arab) com.penagaya.util.ArabicText.amiri else null, fontSize = if (t.arab) 19.sp else 15.sp, color = if (p) w.teks else w.redup, maxLines = if (hurufBesar()) 2 else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp))
                    TextButton({ onPutusan(putusan - i) }) { Text("Urungkan", color = w.aksen, fontSize = 14.sp) }
                }
            }
        }
        item { Text(if (h.temuan.isEmpty()) "Nukilan kitab tidak dicocokkan ke kitabnya." else "Nukilan kitab tidak dicocokkan ke kitabnya. Temuan AI bisa keliru, periksa kembali.", fontSize = 13.sp, lineHeight = 19.sp, color = w.redup) }
    }
    // Tinggal satu temuan: tombolnya sudah ada di kartunya
    if (sisa.size != 1) Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
        Column(Modifier.padding(horizontal = 20.dp, vertical = if (pendek()) 8.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                sisa.isNotEmpty() -> PenaTombol("Betulkan Semua (${sisa.size})", GayaPena.UTAMA, w, Modifier.fillMaxWidth()) { onPutusan(putusan + sisa.associateWith { true }) }
                onPakai != null -> if (dibetulkan > 0) PenaTombol("Pakai di Obrolan", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onPakai) else PenaTombol("Selesai", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onSelesai)
                else -> {
                    PenaTombol("Simpan ke Catatan", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onCatatan)
                    DuaTombol({ m -> PenaTombol("Lihat Naskah", GayaPena.DATAR, w, m, onClick = onLihat) }, { m -> PenaTombol("Salin", GayaPena.DATAR, w, m, onClick = onSalin) })
                }
            }
        }
    }
}

@Composable
private fun KartuTemuan(t: PenaPeriksa.Temuan, konteks: Triple<String, String, String>?, w: PenaWarna, onBiarkan: () -> Unit, onBetulkan: () -> Unit) {
    val (latar, warna) = if (t.jenis.penting) (if (w.gelap) Color(0xFF4A1F1C) to Color(0xFFFFB4AB) else Color(0xFFFDECEA) to Color(0xFF9B2C22)) else (if (w.gelap) Color(0xFF1C3352) to Color(0xFFA9CBF5) else Color(0xFFE6EFFA) to Color(0xFF23558F))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t.jenis.label, fontSize = 13.sp, lineHeight = 18.sp, color = warna, modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(latar).padding(horizontal = 10.dp, vertical = 3.dp))
            if (t.letak.size > 1) Text("di ${t.letak.size} tempat", fontSize = 13.sp, lineHeight = 18.sp, color = w.redup, modifier = Modifier.padding(start = 10.dp))
        }
        Spacer(Modifier.height(10.dp))
        @Composable fun kata(s: String, lama: Boolean) {
            val arab = s.any { it in '\u0621'..'\u064A' }
            CompositionLocalProvider(LocalLayoutDirection provides if (arab) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(s, fontFamily = if (arab) com.penagaya.util.ArabicText.amiri else com.penagaya.ui.theme.AppFonts.reading, fontSize = if (arab) 22.sp else 16.sp, lineHeight = if (arab) 40.sp else 24.sp, color = if (!lama) w.aksen else if (t.bisa) w.redup else w.teks,
                    textDecoration = if (lama && t.bisa && !arab) TextDecoration.LineThrough else null, modifier = Modifier.fillMaxWidth())
            }
        }
        if (konteks != null) Text(buildAnnotatedString {
            // Kata lama dicoret dan gantinya ditulis di kalimatnya sendiri, supaya langsung terbaca cocok atau tidak
            val (depan, kata, belakang) = konteks
            withStyle(SpanStyle(color = w.redup)) { append(depan) }
            if (t.bisa) {
                withStyle(SpanStyle(color = w.redup, textDecoration = TextDecoration.LineThrough)) { append(kata) }
                append(" "); withStyle(SpanStyle(color = w.aksen)) { append(if (kata.first().isUpperCase()) t.tampilBaru.replaceFirstChar(Char::uppercase) else t.tampilBaru) }
            } else withStyle(SpanStyle(color = w.teks)) { append(kata) }
            withStyle(SpanStyle(color = w.redup)) { append(belakang) }
        }, fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 16.sp, lineHeight = 25.sp)
        else { kata(t.tampilLama, true); if (t.bisa) kata(t.tampilBaru, false) }
        if (t.alasan.isNotEmpty()) Text(t.alasan, fontSize = 14.sp, lineHeight = 20.sp, color = w.teks, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(14.dp))
        if (!t.bisa) PenaTombol("Mengerti", GayaPena.DATAR, w, Modifier.fillMaxWidth(), 44.dp, onClick = onBiarkan)
        else DuaTombol({ m -> PenaTombol("Biarkan", GayaPena.DATAR, w, m, 44.dp, onClick = onBiarkan) }, { m -> PenaTombol("Betulkan", GayaPena.LEMBUT, w, m, 44.dp, onClick = onBetulkan) })
    }
}

/** Muncul beberapa detik sesudah menghapus dari daftar, supaya salah ketuk bisa dibatalkan. */
@Composable
internal fun PitaUrungkan(teks: String, w: PenaWarna, kunci: Any, onUrungkan: () -> Unit, onHabis: () -> Unit) {
    LaunchedEffect(kunci) { kotlinx.coroutines.delay(7_000); onHabis() }
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp).clip(RoundedCornerShape(16.dp)).background(if (w.gelap) Color(0xFF334155) else Color(0xFF1F2937)).heightIn(min = 52.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(teks, fontSize = 14.5.sp, lineHeight = 20.sp, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(vertical = 6.dp))
        TextButton(onUrungkan) { Text("Urungkan", color = Color(0xFF5EEAD4), fontSize = 14.5.sp) }
    }
}

// ---------- Ingat Koreksi Saya ----------

/** Tampil di bawah jawaban sesudah pengguna meminta mengganti kata. */
@Composable
internal fun TawaranIngat(l: List<PenaKoreksi.Butir>, w: PenaWarna, onTidak: () -> Unit, onIngat: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.lembut).border(1.dp, w.garis, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text("Ingat untuk seterusnya?", fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = w.teks)
        l.take(5).forEach { b ->
            Box(Modifier.padding(top = 8.dp)) { PasanganKata(b, w) }
        }
        if (l.size > 5) Text("dan ${l.size - 5} kata lain", fontSize = 14.sp, color = w.redup, modifier = Modifier.padding(top = 8.dp))
        Text("Pena AI tidak akan memakai kata itu lagi di naskah ${if (l.first().jawa) "Jawa" else "Indonesia"} berikutnya.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 10.dp, bottom = 12.dp))
        DuaTombol({ m -> PenaTombol("Kali Ini Saja", GayaPena.DATAR, w, m, 44.dp, onClick = onTidak) }, { m -> PenaTombol("Ingat", GayaPena.UTAMA, w, m, 44.dp, onClick = onIngat) })
    }
}

/** Sesudah Periksa Naskah selesai. Tidak ada yang tercentang lebih dulu: pengguna menilai dari kalimatnya. */
@Composable
internal fun TawaranPeriksa(l: List<PenaKoreksi.Butir>, w: PenaWarna, onIngat: (List<PenaKoreksi.Butir>) -> Unit) {
    var centang by remember { mutableStateOf<Set<String>>(emptySet()) }; val dipilih = l.filter { it.lama in centang }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.lembut).border(1.dp, w.garis, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text("Ingat untuk seterusnya?", fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = w.teks)
        Text("Centang yang perlu saja. Pena AI memakainya bila kalimatnya cocok.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
        l.forEach { b ->
            val on = b.lama in centang
            Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
            Row(Modifier.fillMaxWidth().meluber(16.dp).toggleable(on, role = androidx.compose.ui.semantics.Role.Checkbox) { centang = if (it) centang + b.lama else centang - b.lama }.padding(horizontal = 16.dp).heightIn(min = 52.dp).padding(vertical = 12.dp)) {
                Box(Modifier.padding(top = 1.dp).size(22.dp).clip(RoundedCornerShape(7.dp)).background(if (on) PenaGreen else Color.Transparent).border(1.5.dp, if (on) PenaGreen else w.redup, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) { if (on) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    PasanganKata(b, w)
                    if (b.contoh.isNotEmpty()) Text(b.contoh, fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 14.5.sp, lineHeight = 21.sp, color = w.redup, modifier = Modifier.padding(top = 1.dp))
                }
            }
        }
        PenaTombol(if (dipilih.isEmpty()) "Ingat" else "Ingat (${dipilih.size})", GayaPena.LEMBUT, w, Modifier.padding(top = 4.dp).fillMaxWidth(), 44.dp, aktif = dipilih.isNotEmpty()) { onIngat(dipilih) }
    }
}

@Composable
internal fun KoreksiPage(isDarkTheme: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current; val w = remember(isDarkTheme) { PenaWarna(isDarkTheme) }
    // Formulir: butir yang diubah, atau butir kosong untuk koreksi baru
    var sunting by remember { mutableStateOf<PenaKoreksi.Butir?>(null) }
    val s = sunting; val tutup = { if (sunting != null) sunting = null else onClose() }
    PenaPage(if (s == null) "Koreksi Saya" else if (s.lama.isEmpty()) "Tambah Koreksi" else "Ubah Koreksi", "Pena AI", isDarkTheme, tutup, sempit = true, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks, tutup) }) {
        if (s == null) IsiKoreksi(w, { sunting = it }) { sunting = PenaKoreksi.Butir("", "", true) }
        else FormKoreksi(s, w) { b -> if (s.lama.isNotEmpty()) PenaKoreksi.hapus(context, s); PenaKoreksi.ingat(context, listOf(b)); sunting = null }
    }
}

@Composable
internal fun ColumnScope.IsiKoreksi(w: PenaWarna, onUbah: (PenaKoreksi.Butir) -> Unit, onTambah: () -> Unit) {
    val context = LocalContext.current; val l = PenaKoreksi.daftar
    var dihapus by remember { mutableStateOf<PenaKoreksi.Butir?>(null) }
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 2.dp, bottom = 16.dp)) {
        Text(if (l.isEmpty()) "Belum ada kata yang diingat. Di obrolan, tulis misalnya \"Kata nggilut ganti nindakaken\", lalu ketuk Ingat." else "Pena AI memakai kata yang hijau, bukan kata lamanya. Ikut Backup.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup)
        if (l.isNotEmpty()) Column(Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp))) {
            l.forEachIndexed { i, b ->
                if (i > 0) Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(w.garis))
                Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Ubah") { onUbah(b) }.heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        PasanganKata(b, w)
                        Text("Naskah ${if (b.jawa) "Jawa" else "Indonesia"}, ${if (b.selalu) "selalu diganti" else "bila kalimatnya cocok"}", fontSize = 13.sp, lineHeight = 18.sp, color = w.redup, modifier = Modifier.padding(top = 2.dp))
                    }
                    PageAction(Icons.Default.DeleteOutline, "Hapus koreksi ${b.lama}", if (w.gelap) Color(0xFFFCA5A5) else Color(0xFFB42318)) { PenaKoreksi.hapus(context, b); dihapus = b }
                }
            }
        }
    }
    dihapus?.let { b -> PitaUrungkan("${b.lama} dihapus", w, b, { PenaKoreksi.ingat(context, listOf(b)); dihapus = null }) { dihapus = null } }
    BilahBawah(w) { PenaTombol("Tambah Koreksi", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onTambah) }
}

/** "nggilut → nindakaken", turun baris seperti tulisan biasa bila panjang. */
@Composable
private fun PasanganKata(b: PenaKoreksi.Butir, w: PenaWarna) = Text(buildAnnotatedString {
    withStyle(SpanStyle(color = w.redup)) { append(b.lama); append("  →\u00A0 ") }
    withStyle(SpanStyle(color = w.aksen)) { append(b.baru) }
}, fontSize = 16.sp, lineHeight = 23.sp, letterSpacing = 0.sp, modifier = Modifier.clearAndSetSemantics { contentDescription = "${b.lama} menjadi ${b.baru}" })

@Composable
internal fun BilahBawah(w: PenaWarna, isi: @Composable () -> Unit) = Column {
    val tepi = if (pendek()) 8.dp else 14.dp
    Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis)); Box(Modifier.padding(horizontal = 20.dp, vertical = tepi)) { isi() }
}

@Composable
internal fun PenaWarna.kolom(latar: Color = Color.Transparent) = OutlinedTextFieldDefaults.colors(focusedBorderColor = aksen, focusedLabelColor = aksen, unfocusedBorderColor = garis, unfocusedLabelColor = redup, cursorColor = aksen, focusedTextColor = teks, unfocusedTextColor = teks, focusedContainerColor = latar, unfocusedContainerColor = latar)

@Composable
internal fun ColumnScope.FormKoreksi(awal: PenaKoreksi.Butir, w: PenaWarna, onSimpan: (PenaKoreksi.Butir) -> Unit) {
    var lama by remember { mutableStateOf(awal.lama) }; var baru by remember { mutableStateOf(awal.baru) }; var jawa by remember { mutableStateOf(awal.jawa) }
    var selalu by remember { mutableStateOf(awal.selalu) }
    // Contoh kalimat hanya berlaku untuk pasangan kata asalnya
    val contoh = awal.contoh.takeIf { lama.trim() == awal.lama && baru.trim() == awal.baru }.orEmpty()
    val b = PenaKoreksi.Butir(lama.trim(), baru.trim(), jawa, selalu, contoh)
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 2.dp, bottom = 20.dp)) {
        @Composable fun kolom(nilai: String, judul: String, akhir: Boolean, ganti: (String) -> Unit) = OutlinedTextField(nilai, { ganti(it.replace('\n', ' ').take(60)) }, Modifier.fillMaxWidth().padding(bottom = 12.dp), label = { Text(judul) }, maxLines = 3, shape = RoundedCornerShape(16.dp), colors = w.kolom(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = if (akhir) androidx.compose.ui.text.input.ImeAction.Done else androidx.compose.ui.text.input.ImeAction.Next))
        kolom(lama, "Kata yang dihindari", false) { lama = it }; kolom(baru, "Gantinya", true) { baru = it }
        Text("Cara memakainya", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(bottom = 8.dp))
        PilihanCara("Bila kalimatnya cocok", if (contoh.isEmpty()) "Pena AI menimbang dulu, aplikasi tidak menggantinya" else "Pena AI menimbang dulu. Contohnya: \"$contoh\"", !selalu, w) { selalu = false }
        PilihanCara("Selalu diganti", "Untuk kata yang memang tidak ingin Anda pakai lagi", selalu, w) { selalu = true }
        Text("Berlaku di", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
        val pilihan: @Composable (Modifier) -> Unit = { m -> PilihanBahasa("Naskah Jawa", jawa, w, m) { jawa = true }; PilihanBahasa("Naskah Indonesia", !jawa, w, m) { jawa = false } }
        if (hurufBesar()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { pilihan(Modifier.fillMaxWidth()) } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { pilihan(Modifier.weight(1f)) }
        // Alasan tombolnya belum aktif dijelaskan, bukan dibiarkan menebak
        val salah = lama.isNotBlank() && baru.isNotBlank() && !PenaKoreksi.sah(b)
        if (salah) Text(if (lama.trim().equals(baru.trim(), true)) "Gantinya masih sama dengan kata lama." else "Kata ini tidak bisa dikoreksi. Tulis satu sampai empat kata berhuruf Latin, tanpa tanda baca dan bukan nama Allah atau Nabi.", fontSize = 14.sp, lineHeight = 20.sp, color = if (w.gelap) Color(0xFFFCA5A5) else Color(0xFFB91C1C), modifier = Modifier.padding(top = 12.dp))
        Spacer(Modifier.height(20.dp))
        PenaTombol("Simpan", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), aktif = PenaKoreksi.sah(b)) { onSimpan(b) }
    }
}

@Composable
private fun PilihanCara(judul: String, ket: String, aktif: Boolean, w: PenaWarna, onClick: () -> Unit) =
    Row(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (!aktif) w.kartu else if (w.gelap) Color(0xFF134E4A) else Color(0xFFDDEEEC)).border(1.dp, if (aktif) w.aksen else w.garis, RoundedCornerShape(16.dp)).selectable(aktif, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Box(Modifier.padding(top = 2.dp).size(18.dp)) { if (aktif) Icon(Icons.Default.Check, null, tint = w.aksen) }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(judul, fontSize = 15.5.sp, lineHeight = 22.sp, color = w.teks)
            Text(ket, fontSize = 13.5.sp, lineHeight = 19.sp, color = if (aktif && w.gelap) Color(0xFFB6D5D1) else w.redup)
        }
    }

/** Pilihan, bukan tombol aksi: yang dipilih bertanda centang dan bergaris hijau, tidak hijau penuh seperti Simpan. */
@Composable
private fun PilihanBahasa(teks: String, aktif: Boolean, w: PenaWarna, modifier: Modifier, onClick: () -> Unit) =
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(if (!aktif) w.kartu else if (w.gelap) Color(0xFF134E4A) else Color(0xFFDDEEEC)).border(1.dp, if (aktif) w.aksen else w.garis, RoundedCornerShape(16.dp)).selectable(aktif, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (aktif) Icon(Icons.Default.Check, null, tint = w.aksen, modifier = Modifier.padding(end = 6.dp).size(17.dp))
        Text(teks, fontSize = 14.5.sp, lineHeight = 20.sp, letterSpacing = 0.sp, textAlign = TextAlign.Center, color = if (aktif) w.aksen else w.redup)
    }
