package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.PenaJadikan
import com.penagaya.util.PenaSampai
import com.penagaya.util.PenaSaranTema
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** "QS. Ibrahim: 7" tidak terpenggal di akhir baris. */
private fun menyatu(ayat: String) = ayat.split(", ").joinToString(", ") { it.replace(' ', '\u00A0') }
private val HARI_TANGGAL = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale("id", "ID"))
private val BULAN = DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale("id", "ID"))
private val BULAN_PENDEK = DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale("id", "ID"))

// ---------- Jadikan Bentuk Lain ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LembarJadikan(isDarkTheme: Boolean, onTutup: () -> Unit, onPilih: (PenaJadikan.Bentuk) -> Unit) {
    val w = remember(isDarkTheme) { PenaWarna(isDarkTheme) }
    ModalBottomSheet(onTutup, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(letterSpacing = 0.sp)) { IsiJadikan(w, onPilih) }
    }
}

@Composable
internal fun ColumnScope.IsiJadikan(w: PenaWarna, onPilih: (PenaJadikan.Bentuk) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
        Text("Jadikan", fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, color = w.teks)
        Text("Ayat dan nukilannya tetap sama.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup, modifier = Modifier.padding(bottom = 8.dp))
        PenaJadikan.Bentuk.entries.forEachIndexed { i, b ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(w.garis))
            val ikon = when (b) { PenaJadikan.Bentuk.KULTUM -> Icons.Outlined.Schedule; PenaJadikan.Bentuk.POIN -> Icons.AutoMirrored.Filled.FormatListBulleted; PenaJadikan.Bentuk.URAIAN -> Icons.Outlined.Assignment }
            Row(Modifier.fillMaxWidth().bidangBaris(12.dp).clickable { onPilih(b) }.padding(horizontal = 12.dp).heightIn(min = 72.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(if (w.gelap) Color(0xFF134E4A) else Color(0xFFDDEEEC)), contentAlignment = Alignment.Center) { Icon(ikon, null, tint = w.aksen, modifier = Modifier.size(22.dp)) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(b.judul, fontSize = 16.sp, lineHeight = 22.sp, color = w.teks)
                    Text(b.ket, fontSize = 13.5.sp, lineHeight = 19.sp, color = w.redup)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = w.redup)
            }
        }
    }
}

// ---------- Sudah Disampaikan ----------

@Composable
internal fun PeringatanSampai(b: PenaSampai.Butir, w: PenaWarna, onAyatLain: () -> Unit, onGantiTema: () -> Unit, onLanjut: () -> Unit) {
    val (latar, garis, judul, isi) = if (w.gelap) listOf(Color(0xFF3A2A0B), Color(0xFF6B4E16), Color(0xFFFCD48A), Color(0xFFE7D3AE)) else listOf(Color(0xFFFFF6E5), Color(0xFFF3DDAE), Color(0xFF7A4B00), Color(0xFF5B4A2B))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(latar).border(1.dp, garis, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, null, tint = judul, modifier = Modifier.size(21.dp))
            Text("Pernah disampaikan di sini", fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, color = judul, modifier = Modifier.padding(start = 8.dp))
        }
        Text("${b.tema}${if (b.ayat.isEmpty()) "" else " dengan ${menyatu(b.ayat)}"}, di ${b.tempat}, ${LocalDate.ofEpochDay(b.tanggal).format(BULAN).replace(' ', '\u00A0')}.", fontSize = 14.5.sp, lineHeight = 21.sp, color = isi, modifier = Modifier.padding(bottom = 4.dp))
        PenaTombol("Pakai Ayat Lain", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onAyatLain)
        val rata = if (w.gelap) PenaWarna(true, latar, garis) else w // tombol putih tidak menjadi kebiruan di kartu kuning gelap
        PenaTombol("Ganti Tema", GayaPena.DATAR, rata, Modifier.fillMaxWidth(), onClick = onGantiTema)
        PenaTombol("Tetap Lanjut", GayaPena.DATAR, rata, Modifier.fillMaxWidth(), onClick = onLanjut)
    }
}

@Composable
internal fun SampaiPage(isDarkTheme: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current; val w = remember(isDarkTheme) { PenaWarna(isDarkTheme) }
    var sunting by remember { mutableStateOf<PenaSampai.Butir?>(null) }
    val s = sunting
    if (s != null) CatatSampaiPage(s, isDarkTheme) { sunting = null }
    else PenaPage("Sudah Disampaikan", "Pena AI", isDarkTheme, onClose, sempit = true, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks, onClose) }) {
        IsiSampai(PenaSampai.daftar, w, { sunting = it }, { PenaSampai.hapus(context, it.id) }, { PenaSampai.simpan(context, it) }) { sunting = PenaSampai.Butir(java.util.UUID.randomUUID().toString(), "", "", "", LocalDate.now().toEpochDay()) }
    }
}

@Composable
internal fun ColumnScope.IsiSampai(l: List<PenaSampai.Butir>, w: PenaWarna, onBuka: (PenaSampai.Butir) -> Unit, onHapus: (PenaSampai.Butir) -> Unit, onKembalikan: (PenaSampai.Butir) -> Unit, onTambah: () -> Unit) {
    var dihapus by remember { mutableStateOf<PenaSampai.Butir?>(null) }
    LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(if (l.isEmpty()) "Belum ada catatan. Ketuk titik tiga di bawah naskah lalu Catat Sudah Disampaikan, atau tambahkan di sini. Pena AI mengingatkan bila tema yang sama diminta lagi untuk tempat itu." else "Supaya tema dan ayatnya tidak terulang di tempat yang sama.", fontSize = 14.sp, lineHeight = 20.sp, color = w.redup) }
        items(l, key = { it.id }) { b ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp)).clickable(onClickLabel = "Ubah") { onBuka(b) }.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(b.tema, fontSize = 16.sp, lineHeight = 22.sp, color = w.teks)
                    if (b.ayat.isNotEmpty()) Text(menyatu(b.ayat), fontSize = 14.sp, lineHeight = 20.sp, color = w.redup)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(Icons.Outlined.Place to b.tempat, Icons.Outlined.CalendarToday to LocalDate.ofEpochDay(b.tanggal).format(BULAN_PENDEK)).forEach { (i, t) ->
                            Row(verticalAlignment = Alignment.CenterVertically) { Icon(i, null, tint = w.redup, modifier = Modifier.size(16.dp)); Text(t, fontSize = 13.5.sp, lineHeight = 19.sp, color = w.teks, modifier = Modifier.padding(start = 6.dp)) }
                        }
                    }
                }
                PageAction(Icons.Default.DeleteOutline, "Hapus catatan ${b.tema}", if (w.gelap) Color(0xFFFCA5A5) else Color(0xFFB42318)) { onHapus(b); dihapus = b }
            }
        }
    }
    dihapus?.let { b -> PitaUrungkan("${b.tema} dihapus", w, b, { onKembalikan(b); dihapus = null }) { dihapus = null } }
    BilahBawah(w) { PenaTombol("Tambah Catatan", GayaPena.UTAMA, w, Modifier.fillMaxWidth(), onClick = onTambah) }
}

@Composable
internal fun CatatSampaiPage(awal: PenaSampai.Butir, isDarkTheme: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current; val w = remember(isDarkTheme) { PenaWarna(isDarkTheme) }
    val baru = awal.tempat.isEmpty()
    PenaPage(if (baru) "Catat Sudah Disampaikan" else "Ubah Catatan", "Pena AI", isDarkTheme, onClose, sempit = true, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks, onClose) }) {
        IsiCatatSampai(awal, PenaSampai.tempat(), w) { PenaSampai.simpan(context, it); android.widget.Toast.makeText(context, if (baru) "Tercatat. Daftarnya ada di Pengaturan Pena AI" else "Tersimpan", android.widget.Toast.LENGTH_SHORT).show(); onClose() }
    }
}

@Composable
internal fun ColumnScope.IsiCatatSampai(awal: PenaSampai.Butir, tempatLama: List<String>, w: PenaWarna, onSimpan: (PenaSampai.Butir) -> Unit) {
    var b by remember { mutableStateOf(awal) }; var tanggal by remember { mutableStateOf(false) }
    @Composable fun kolom(nilai: String, judul: String, besar: KeyboardCapitalization = KeyboardCapitalization.Words, ganti: (String) -> Unit) = OutlinedTextField(nilai, { ganti(it.replace('\n', ' ').take(160)) }, Modifier.fillMaxWidth().padding(bottom = 12.dp), label = { Text(judul) }, shape = RoundedCornerShape(16.dp), maxLines = 3, keyboardOptions = KeyboardOptions(capitalization = besar), colors = w.kolom())
    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 2.dp)) {
        kolom(b.tempat, "Tempat") { b = b.copy(tempat = it) }
        val saran = tempatLama.filter { b.tempat.isBlank() || it.contains(b.tempat.trim(), true) && !it.equals(b.tempat.trim(), true) }.take(6)
        @OptIn(ExperimentalLayoutApi::class)
        if (saran.isNotEmpty()) FlowRow(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            saran.forEach { t -> Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (w.gelap) Color(0xFF134E4A) else Color(0xFFDDEEEC)).clickable { b = b.copy(tempat = t) }.heightIn(min = 44.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Text(t, fontSize = 14.sp, color = w.aksen, maxLines = 1) } }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, w.garis, RoundedCornerShape(16.dp)).clickable(onClickLabel = "Ganti tanggal") { tanggal = true }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tanggal", fontSize = 12.sp, lineHeight = 16.sp, color = w.redup)
                Text(LocalDate.ofEpochDay(b.tanggal).format(HARI_TANGGAL), fontSize = 16.sp, lineHeight = 22.sp, color = w.teks)
            }
            Icon(Icons.Outlined.CalendarToday, null, tint = w.aksen, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        kolom(b.tema, "Tema", KeyboardCapitalization.Sentences) { b = b.copy(tema = it) }
        kolom(b.ayat, "Ayat (boleh kosong)", KeyboardCapitalization.Sentences) { b = b.copy(ayat = it) }
        PenaTombol("Simpan", GayaPena.UTAMA, w, Modifier.padding(top = 8.dp).fillMaxWidth(), aktif = b.tempat.isNotBlank() && b.tema.isNotBlank()) { onSimpan(b.copy(tempat = b.tempat.trim(), tema = b.tema.trim(), ayat = b.ayat.trim())) }
        Spacer(Modifier.height(20.dp))
    }
    if (tanggal) ModernDatePickerDialog(LocalDate.ofEpochDay(b.tanggal).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), { b = b.copy(tanggal = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()); tanggal = false }, { tanggal = false }, w.gelap)
}

// ---------- Saran Tema ----------

@Composable
internal fun SaranTema(l: List<PenaSaranTema.Saran>, w: PenaWarna, modifier: Modifier = Modifier, onPilih: (String) -> Unit) {
    @Composable fun kartu(s: PenaSaranTema.Saran, m: Modifier) = Row(m.clip(RoundedCornerShape(18.dp)).background(w.kartu).border(1.dp, w.garis, RoundedCornerShape(18.dp)).clickable { onPilih(s.isi) }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.DarkMode, null, tint = w.aksen, modifier = Modifier.size(20.dp))
        Column(Modifier.padding(start = 14.dp)) { Text(s.judul, fontSize = 15.sp, lineHeight = 21.sp, color = w.teks); Text(s.ket, fontSize = 13.sp, lineHeight = 18.sp, color = w.redup) }
    }
    if (LocalConfiguration.current.screenHeightDp < 480) Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { kartu(it, Modifier.weight(1f)) } }
    else Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) { l.forEach { kartu(it, Modifier.fillMaxWidth()) } }
}
