package com.penagaya.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.penagaya.data.BuktiDukungTemplate
import com.penagaya.data.TemplatePreferences
import com.penagaya.data.database.entity.UserProfile
import com.penagaya.util.BuktiDukungExporter
import com.penagaya.util.PhotoCompressor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Jenis kegiatan beserta judul dan subjudul resminya di PDF. */
internal enum class JenisBukti(val nama: String, val judul: String, val subjudul: String, val ikon: ImageVector, val warna: Color) {
    UMUM("Binaan Umum", "BIMBINGAN DAN PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN KELOMPOK BINAAN UMUM", "Laporan Bimbingan atau Penyuluhan Tatap Muka Kepada Kelompok Binaan Umum", Icons.Default.Layers, Color(0xFF0284C7)),
    KHUSUS("Binaan Khusus", "BIMBINGAN DAN PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN KELOMPOK BINAAN KHUSUS", "Laporan Bimbingan atau Penyuluhan Tatap Muka Kepada Kelompok Binaan Khusus", Icons.Default.SupervisorAccount, Color(0xFFF59E0B)),
    PENGABDIAN("Pengabdian Masyarakat", "PELAKSANAAN KEGIATAN PENGABDIAN MASYARAKAT DI BIDANG KEAGAMAAN DAN PEMBANGUNAN", "Laporan Pelaksanaan Kegiatan Pengabdian Masyarakat di Bidang Keagamaan dan Pembangunan", Icons.Default.Star, Color(0xFFEAB308)),
    KONSELING("Pelayanan Konseling", "PELAKSANAAN KEGIATAN PELAYANAN KONSELING INFORMASI DAN DIALOG", "Laporan Pelaksanaan Kegiatan Pelayanan Konseling Informasi dan Dialog", Icons.Default.Security, Color(0xFF10B981)),
    LINTAS("Lintas Sektor", "PELAKSANAAN KEGIATAN LINTAS SEKTOR", "Laporan Pelaksanaan Kegiatan Lintas Sektor", Icons.Default.Settings, Color(0xFFEC4899)),
    IT("Bimluh Berbasis IT", "BIMBINGAN DAN PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN BERBASIS TEKNOLOGI INFORMASI", "Laporan Bimbingan atau Penyuluhan Berbasis Teknologi/Informasi/Media Sosial", Icons.Default.Language, Color(0xFF6366F1)),
    BUKTI("Bukti Dukung", "BUKTI DUKUNG (EVIDEN)", "", Icons.Default.Assignment, Color(0xFF8B5CF6)),
    MANUAL("Manual", "", "", Icons.Default.Edit, Color(0xFF64748B))
}

/** Isian formulir Bukti Dukung. Dipegang layar utama agar tetap ada saat pratinjau PDF dibuka lalu ditutup. */
@Stable
internal class IsianBuktiDukung {
    var jenis by mutableStateOf(JenisBukti.UMUM)
    var judulManual by mutableStateOf("")
    var subjudulManual by mutableStateOf("")
    var nama by mutableStateOf("")
    var nip by mutableStateOf("")
    var jabatan by mutableStateOf("")
    var pangkat by mutableStateOf("")
    var sasaran by mutableStateOf("")
    var alamat by mutableStateOf("")
    var tanggalMillis by mutableLongStateOf(System.currentTimeMillis())
    var waktu by mutableStateOf("")
    var materi by mutableStateOf("")
    var keterangan by mutableStateOf(KETERANGAN_AWAL)
    var foto by mutableStateOf<Uri?>(null)
    var memproses by mutableStateOf(false)
    private var profilTerisi = false

    /** Isi identitas dari Profil, sekali untuk setiap laporan. */
    fun isiDariProfil(p: UserProfile?) {
        if (profilTerisi || p == null) return
        profilTerisi = true
        nama = p.name; nip = p.nip; jabatan = p.position
        pangkat = listOf(p.rank, p.group).filter { it.isNotEmpty() }.joinToString("/")
    }

    fun reset() {
        jenis = JenisBukti.UMUM; judulManual = ""; subjudulManual = ""
        nama = ""; nip = ""; jabatan = ""; pangkat = ""
        sasaran = ""; alamat = ""; tanggalMillis = System.currentTimeMillis(); waktu = ""; materi = ""; keterangan = KETERANGAN_AWAL
        foto = null; memproses = false; profilTerisi = false
    }

    val tanggal: String get() = SimpleDateFormat("dd MMMM yyyy", ID).format(Date(tanggalMillis))
    val hariTanggal: String get() = SimpleDateFormat("EEEE, dd MMMM yyyy", ID).format(Date(tanggalMillis))
    /** Nama berkas PDF: tanggal kegiatan saja, misalnya "24 Des 2026.pdf". Singkatan bulan ditulis sendiri karena tiap HP bisa berbeda. */
    fun namaBerkas(): String {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = tanggalMillis }
        return "${c.get(java.util.Calendar.DAY_OF_MONTH)} ${BULAN[c.get(java.util.Calendar.MONTH)]} ${c.get(java.util.Calendar.YEAR)}.pdf"
    }

    fun data() = BuktiDukungExporter.Data(
        judul = if (jenis == JenisBukti.MANUAL) judulManual else jenis.judul,
        subjudul = if (jenis == JenisBukti.MANUAL) subjudulManual else jenis.subjudul,
        nama = nama, nip = nip, jabatan = jabatan, pangkat = pangkat, sasaran = sasaran, alamat = alamat,
        hariTanggal = hariTanggal, waktu = waktu, materi = materi, keterangan = keterangan, tanggal = tanggal
    )

    /** Nama template bawaan: sasaran/binaan; bila belum diisi, jenis kegiatannya. Tidak pernah kosong. */
    val namaTemplateBawaan: String get() = sasaran.trim().replace(Regex("\\s+"), " ").ifEmpty { jenis.nama }

    fun jadiTemplate(namaTemplate: String) = BuktiDukungTemplate(
        name = namaTemplate, sasaranBinaan = sasaran, alamat = alamat, tanggal = "", waktu = waktu, materi = materi,
        keterangan = keterangan, jenis = jenis.nama, judul = judulManual, subjudul = subjudulManual
    )

    fun terapkan(t: BuktiDukungTemplate) {
        sasaran = t.sasaranBinaan; alamat = t.alamat; waktu = t.waktu; materi = t.materi; keterangan = t.keterangan
        // Template lama belum menyimpan jenis kegiatan: pilihan yang sedang aktif dibiarkan
        JenisBukti.entries.firstOrNull { it.nama == t.jenis }?.let { jenis = it; judulManual = t.judul.orEmpty(); subjudulManual = t.subjudul.orEmpty() }
    }

    companion object {
        const val KETERANGAN_AWAL = "Dengan dokumentasi kegiatan, sebagaimana terlampir"
        private val ID = Locale.forLanguageTag("id-ID")
        private val BULAN = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    }
}

/** Warna formulir untuk mode terang dan gelap. */
private class WarnaForm(gelap: Boolean) {
    val latar = if (gelap) Color(0xFF0B1120) else Color(0xFFF4F7FA)
    val kartu = if (gelap) Color(0xFF172033) else Color.White
    val kolom = if (gelap) Color(0xFF111A2B) else Color.White
    val teks = if (gelap) Color(0xFFE6EAF2) else Color(0xFF1E293B)
    val redup = if (gelap) Color(0xFF9AA8BC) else Color(0xFF64748B)
    val garis = if (gelap) Color(0xFF2C3950) else Color(0xFFE2E8F0)
    val putus = if (gelap) Color(0xFF52627C) else Color(0xFF94A3B8)
    val aksen = if (gelap) Color(0xFF62C3F5) else Color(0xFF0278B5)
    val lembut = if (gelap) Color(0xFF12344A) else Color(0xFFE3F2FB)
    val hapus = if (gelap) Color(0xFFFF9A9A) else Color(0xFFC62828)
    val utama = Color(0xFF0278B5)
}

/**
 * Formulir Bukti Dukung: identitas ringkas, detail kegiatan, foto, dan tanda tangan dalam kartu terpisah; tombol
 * simpan template dan pratinjau selalu terlihat di bawah.
 */
@Composable
internal fun BuktiDukungForm(
    isian: IsianBuktiDukung,
    userProfile: UserProfile?,
    isDarkTheme: Boolean,
    ttdAtasanAda: Boolean,
    ttdPegawaiAda: Boolean,
    pakaiTtdAtasan: Boolean,
    pakaiTtdPegawai: Boolean,
    onPakaiTtdAtasan: (Boolean) -> Unit,
    onPakaiTtdPegawai: (Boolean) -> Unit,
    onAturTtd: (String) -> Unit,
    onPilihFoto: () -> Unit,
    onDismiss: () -> Unit,
    onPratinjau: () -> Unit
) {
    val w = remember(isDarkTheme) { WarnaForm(isDarkTheme) }
    LaunchedEffect(userProfile) { isian.isiDariProfil(userProfile) }
    BackHandler(onBack = onDismiss)
    var simpanTemplate by remember { mutableStateOf(false) }
    var pilihTemplate by remember { mutableStateOf(false) }
    var pilihTanggal by remember { mutableStateOf(false) }
    var ubahIdentitas by remember { mutableStateOf(false) }
    // Saat mengetik, bar bawah disembunyikan supaya kolom yang diisi tidak terdesak
    val mengetik = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Surface(Modifier.fillMaxSize(), color = w.latar, contentColor = w.teks) {
        Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.amanSamping().widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(w.kartu).border(1.dp, w.garis, CircleShape).clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", modifier = Modifier.size(20.dp)) }
                Text(
                    "Bukti Dukung", fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp).semantics { heading() }
                )
                Row(
                    Modifier.heightIn(min = 44.dp).clip(CircleShape).background(w.lembut).clickable(role = Role.Button, onClickLabel = "Pilih template tersimpan") { pilihTemplate = true }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.LibraryBooks, null, tint = w.aksen, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Template", color = w.aksen, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }

            Column(
                Modifier.weight(1f).amanSamping().widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Identitas pegawai: cukup satu baris, dibuka bila perlu diubah
                Kartu(w, null) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = if (ubahIdentitas) "Tutup identitas" else "Ubah identitas") { ubahIdentitas = !ubahIdentitas },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(40.dp).background(w.lembut, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, null, tint = w.aksen, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(isian.nama.ifBlank { "Identitas pegawai belum diisi" }, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (isian.nip.isBlank()) "NIP belum diisi" else "NIP ${isian.nip}", fontSize = 12.5.sp, color = w.redup, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text(if (ubahIdentitas) "Tutup" else "Ubah", color = w.aksen, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 10.dp))
                    }
                    if (ubahIdentitas) {
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Kolom(w, Icons.Default.Person, "Nama", isian.nama, { isian.nama = it })
                            Kolom(w, Icons.Default.Badge, "NIP", isian.nip, { isian.nip = it })
                            Kolom(w, Icons.Default.Work, "Jabatan", isian.jabatan, { isian.jabatan = it })
                            Kolom(w, Icons.Default.Star, "Pangkat/Golongan", isian.pangkat, { isian.pangkat = it })
                        }
                    }
                }

                // 2. Detail kegiatan
                Kartu(w, "Detail kegiatan") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PilihJenis(w, isian.jenis) { isian.jenis = it }
                        if (isian.jenis == JenisBukti.MANUAL) {
                            Kolom(w, Icons.Default.Edit, "Judul laporan", isian.judulManual, { isian.judulManual = it })
                            Kolom(w, Icons.Default.Description, "Subjudul laporan", isian.subjudulManual, { isian.subjudulManual = it })
                        }
                        Kolom(w, Icons.Default.SupervisorAccount, "Sasaran/binaan", isian.sasaran, { isian.sasaran = it })
                        Kolom(w, Icons.Default.LocationOn, "Alamat", isian.alamat, { isian.alamat = it })
                        // Layar sempit atau huruf besar: tanggal dan waktu ditumpuk agar tidak terpotong-potong
                        val konfig = androidx.compose.ui.platform.LocalConfiguration.current
                        val tanggal: @Composable (Modifier) -> Unit = { m -> KolomTekan(w, Icons.Default.DateRange, "Tanggal", isian.tanggal, m) { pilihTanggal = true } }
                        val waktu: @Composable (Modifier) -> Unit = { m -> Kolom(w, Icons.Default.Schedule, "Waktu", isian.waktu, { isian.waktu = it }, m, contoh = "08.00 - 10.00") }
                        if (konfig.screenWidthDp / konfig.fontScale < 320f) {
                            tanggal(Modifier); waktu(Modifier)
                        } else Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            tanggal(Modifier.weight(1f).fillMaxHeight()); waktu(Modifier.weight(1f).fillMaxHeight())
                        }
                        Kolom(w, Icons.Default.MenuBook, "Materi/tema", isian.materi, { isian.materi = it })
                        Kolom(w, Icons.Default.Info, "Keterangan", isian.keterangan, { isian.keterangan = it })
                    }
                }

                // 3. Foto
                Kartu(w, "Dokumentasi foto") { KartuFoto(w, isian.foto, onPilihFoto) { isian.foto = null } }

                // 4. Tanda tangan
                Kartu(w, "Tanda tangan di PDF") {
                    BarisTtd(w, "Atasan", ttdAtasanAda, pakaiTtdAtasan, onPakaiTtdAtasan) { onAturTtd("atasan") }
                    HorizontalDivider(color = w.garis)
                    BarisTtd(w, "Pegawai", ttdPegawaiAda, pakaiTtdPegawai, onPakaiTtdPegawai) { onAturTtd("pegawai") }
                }
            }

            if (!mengetik) Column(Modifier.fillMaxWidth().background(w.kartu), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider(color = w.garis)
                Row(
                    Modifier.amanSamping().widthIn(max = LEBAR_ISI_HALAMAN).fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)).background(w.lembut).clickable(role = Role.Button) { simpanTemplate = true },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.Save, contentDescription = "Simpan isian sebagai template", tint = w.aksen, modifier = Modifier.size(22.dp)) }
                    Row(
                        Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(15.dp)).background(w.utama).clickable(enabled = !isian.memproses, role = Role.Button, onClick = onPratinjau),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isian.memproses) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        else Icon(Icons.Default.PictureAsPdf, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(if (isian.memproses) "Menyiapkan…" else "Pratinjau PDF", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }

    if (simpanTemplate) DialogSimpanTemplate(isian, isDarkTheme) { simpanTemplate = false }
    if (pilihTemplate) DialogPilihTemplate(isian, isDarkTheme) { pilihTemplate = false }
    if (pilihTanggal) ModernDatePickerDialog(
        initialDateMillis = isian.tanggalMillis,
        isDarkTheme = isDarkTheme,
        onDateSelected = { isian.tanggalMillis = it; pilihTanggal = false },
        onDismissRequest = { pilihTanggal = false }
    )
}

@Composable
private fun Kartu(w: WarnaForm, judul: String?, isi: @Composable ColumnScope.() -> Unit) {
    val bentuk = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(bentuk).background(w.kartu).border(1.dp, w.garis, bentuk).padding(14.dp)) {
        if (judul != null) Text(judul, color = w.redup, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 12.dp).semantics { heading() })
        isi()
    }
}

private fun Modifier.bingkaiKolom(w: WarnaForm, aktif: Boolean): Modifier {
    val bentuk = RoundedCornerShape(14.dp)
    return clip(bentuk).background(w.kolom).border(if (aktif) 1.5.dp else 1.dp, if (aktif) w.aksen else w.garis, bentuk)
}

/** Kolom isian: labelnya menjadi tulisan kecil di atas begitu kolom terisi atau sedang diisi. */
@Composable
private fun Kolom(w: WarnaForm, ikon: ImageVector, label: String, nilai: String, onUbah: (String) -> Unit, modifier: Modifier = Modifier, contoh: String? = null) {
    val sumber = remember { MutableInteractionSource() }
    val fokus by sumber.collectIsFocusedAsState()
    BasicTextField(
        value = nilai,
        onValueChange = onUbah,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        interactionSource = sumber,
        cursorBrush = SolidColor(w.aksen),
        textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = w.teks, fontSize = 14.sp, lineHeight = 19.sp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
        decorationBox = { isi ->
            Row(Modifier.bingkaiKolom(w, fokus).heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(ikon, null, tint = w.aksen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    val kecil = nilai.isNotEmpty() || fokus
                    if (kecil) Text(label, color = w.redup, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
                    Box {
                        if (nilai.isEmpty()) Text(if (kecil) contoh.orEmpty() else label, color = w.redup.copy(alpha = if (kecil) 0.7f else 1f), fontSize = 14.sp, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        isi()
                    }
                }
            }
        }
    )
}

@Composable
private fun KolomTekan(w: WarnaForm, ikon: ImageVector, label: String, nilai: String, modifier: Modifier = Modifier, warnaIkon: Color = w.aksen, akhir: (@Composable () -> Unit)? = null, onTekan: () -> Unit) {
    Row(
        modifier.fillMaxWidth().bingkaiKolom(w, false).clickable(role = Role.Button, onClick = onTekan).heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ikon, null, tint = warnaIkon, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = w.redup, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
            Text(nilai, fontSize = 14.sp, lineHeight = 19.sp)
        }
        akhir?.invoke()
    }
}

@Composable
private fun PilihJenis(w: WarnaForm, jenis: JenisBukti, onPilih: (JenisBukti) -> Unit) {
    var buka by remember { mutableStateOf(false) }
    // Menu biasa, bukan ExposedDropdownMenuBox: kotak itu menangani ketukan sendiri, sehingga bersama ketukan kolom
    // menunya terbuka lalu langsung tertutup
    BoxWithConstraints {
        val lebar = maxWidth
        KolomTekan(
            w, jenis.ikon, "Jenis kegiatan", jenis.nama, warnaIkon = jenis.warna,
            akhir = { Icon(Icons.Default.KeyboardArrowDown, null, tint = w.redup, modifier = Modifier.size(22.dp).rotate(if (buka) 180f else 0f)) }
        ) { buka = true }
        DropdownMenu(expanded = buka, onDismissRequest = { buka = false }, modifier = Modifier.width(lebar), offset = androidx.compose.ui.unit.DpOffset(0.dp, 4.dp), shape = RoundedCornerShape(16.dp), containerColor = w.kartu, border = BorderStroke(1.dp, w.garis)) {
            JenisBukti.entries.forEach { j ->
                DropdownMenuItem(
                    text = { Text(j.nama, fontSize = 14.sp, color = if (j == jenis) w.aksen else w.teks) },
                    leadingIcon = { Icon(j.ikon, null, tint = j.warna, modifier = Modifier.size(20.dp)) },
                    trailingIcon = if (j == jenis) ({ Icon(Icons.Default.Check, "Terpilih", tint = w.aksen, modifier = Modifier.size(18.dp)) }) else null,
                    onClick = { onPilih(j); buka = false }
                )
            }
        }
    }
}

/** Foto untuk pratinjau: dibaca di latar belakang dalam ukuran kecil dan diluruskan menurut EXIF. */
private fun muatFoto(context: Context, uri: Uri): Bitmap? = runCatching {
    val bmp = PhotoCompressor.decodeSampled({ context.contentResolver.openInputStream(uri) }, 1080) ?: return null
    val putar = context.contentResolver.openInputStream(uri)?.use { androidx.exifinterface.media.ExifInterface(it).rotationDegrees } ?: 0
    if (putar == 0) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, android.graphics.Matrix().apply { postRotate(putar.toFloat()) }, true)
}.getOrNull()

@Composable
private fun KartuFoto(w: WarnaForm, foto: Uri?, onPilih: () -> Unit, onHapus: () -> Unit) {
    val context = LocalContext.current
    val bentuk = RoundedCornerShape(14.dp)
    if (foto == null) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 108.dp).clip(bentuk).clickable(role = Role.Button, onClick = onPilih)
                .drawBehind {
                    val tebal = 1.5.dp.toPx()
                    drawRoundRect(
                        w.putus, topLeft = androidx.compose.ui.geometry.Offset(tebal / 2, tebal / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - tebal, size.height - tebal), cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(tebal, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
                    )
                }.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
        ) {
            Icon(Icons.Default.PhotoCamera, null, tint = w.aksen, modifier = Modifier.size(26.dp))
            Text("Pilih foto kegiatan", color = w.aksen, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("Foto diluruskan dan diperkecil otomatis", color = w.redup, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        return
    }
    val hasil by produceState<Result<Bitmap>?>(null, foto) {
        value = withContext(Dispatchers.IO) { muatFoto(context, foto)?.let { Result.success(it) } ?: Result.failure(IllegalStateException()) }
    }
    Box(Modifier.fillMaxWidth().height(200.dp).clip(bentuk).background(w.lembut), contentAlignment = Alignment.Center) {
        val bmp = hasil?.getOrNull()
        when {
            bmp != null -> Image(remember(bmp) { bmp.asImageBitmap() }, contentDescription = "Foto kegiatan", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            hasil == null -> CircularProgressIndicator(color = w.aksen, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            else -> Text("Foto tidak bisa dibuka. Pilih foto lain.", color = w.hapus, fontSize = 13.sp)
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TombolFoto(w, Icons.Default.Refresh, "Ganti", w.aksen, Modifier.weight(1f), onPilih)
        TombolFoto(w, Icons.Default.Delete, "Hapus", w.hapus, Modifier.weight(1f), onHapus)
    }
}

@Composable
private fun TombolFoto(w: WarnaForm, ikon: ImageVector, teks: String, warna: Color, modifier: Modifier, onTekan: () -> Unit) {
    val bentuk = RoundedCornerShape(12.dp)
    Row(
        modifier.heightIn(min = 44.dp).clip(bentuk).border(1.dp, w.garis, bentuk).clickable(role = Role.Button, onClick = onTekan),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ikon, null, tint = warna, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(teks, color = warna, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** Satu baris tanda tangan: dipakai atau tidak, sudah tersimpan atau belum, dan tombol untuk mengaturnya. */
@Composable
private fun BarisTtd(w: WarnaForm, nama: String, ada: Boolean, pakai: Boolean, onPakai: (Boolean) -> Unit, onAtur: () -> Unit) {
    val dicentang = ada && pakai
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            // Belum ada tanda tangan: mencentang langsung membuka layar tanda tangan
            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Checkbox) { if (ada) onPakai(!pakai) else onAtur() }
                .semantics { toggleableState = androidx.compose.ui.state.ToggleableState(dicentang) }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val kotak = RoundedCornerShape(7.dp)
            Box(
                Modifier.size(24.dp).clip(kotak).background(if (dicentang) w.utama else Color.Transparent).border(if (dicentang) 0.dp else 2.dp, if (dicentang) Color.Transparent else w.putus, kotak),
                contentAlignment = Alignment.Center
            ) { if (dicentang) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
            Column(Modifier.padding(start = 12.dp)) {
                Text(nama, fontSize = 14.sp)
                Text(if (ada) "Tersimpan" else "Belum ada tanda tangan", fontSize = 12.5.sp, color = w.redup)
            }
        }
        Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClickLabel = "Atur tanda tangan $nama", onClick = onAtur).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(if (ada) "Atur" else "Buat", color = w.aksen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun DialogSimpanTemplate(isian: IsianBuktiDukung, isDarkTheme: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    // Langsung terisi nama sasaran/binaan; pengguna boleh mengubahnya. Bila dikosongkan, nama bawaan tetap dipakai.
    val bawaan = isian.namaTemplateBawaan
    var newTemplateName by remember { mutableStateOf(bawaan) }
    val textColor = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
            border = BorderStroke(
                1.dp,
                if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {
                // Header dengan ikon soft
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF80CBC4).copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F766E),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simpan Template",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Simpan isian form ini agar bisa dipakai kembali",
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Input nama template
                Text(
                    text = "Nama Template",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155),
                    modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                )
                OutlinedTextField(
                    value = newTemplateName,
                    onValueChange = { newTemplateName = it },
                    placeholder = {
                        Text(
                            bawaan,
                            color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (newTemplateName.isNotEmpty()) {
                            IconButton(onClick = { newTemplateName = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus teks",
                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                        focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                        unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Ringkasan Data yang Tersimpan
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.7f) else Color(0xFFF1F5F9),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            modifier = Modifier.size(16.dp).padding(top = 1.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Menyimpan: ${isian.jenis.nama}, sasaran (${isian.sasaran.ifBlank { "-" }}), alamat, waktu, materi, dan keterangan. Tanggal dan foto tidak ikut.",
                            fontSize = 11.5.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Tombol Aksi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDismiss() },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .bouncePress(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
                        )
                    ) {
                        Text("Batal", fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = {
                            val template = isian.jadiTemplate(newTemplateName.trim().ifEmpty { bawaan })
                            coroutineScope.launch {
                                TemplatePreferences.saveTemplate(context, template)
                                withContext(Dispatchers.Main.immediate) {
                                    Toast.makeText(context, "Template berhasil disimpan", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .bouncePress(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787),
                            contentColor = Color.White,
                            disabledContainerColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                            disabledContentColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                        )
                    ) {
                        Text("Simpan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogPilihTemplate(isian: IsianBuktiDukung, isDarkTheme: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val templates by remember { TemplatePreferences.getTemplates(context) }.collectAsState(initial = emptyList())
    Dialog(
        onDismissRequest = { onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
            border = BorderStroke(
                1.dp,
                if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp)
            ) {
                // Header dengan ikon soft dan tombol close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF80CBC4).copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryBooks,
                            contentDescription = null,
                            tint = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F766E),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pilih Template",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (templates.isEmpty()) "Belum ada template tersimpan" else "${templates.size} template siap digunakan",
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                        )
                    }
                    IconButton(
                        onClick = { onDismiss() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Daftar Template atau Empty State
                if (templates.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(
                                    color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryBooks,
                                contentDescription = null,
                                tint = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Belum Ada Template Tersimpan",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Isi form Bukti Dukung dan simpan sebagai template untuk mempercepat pengisian di masa mendatang.",
                            fontSize = 12.sp,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(templates.size) { index ->
                            val template = templates[index]
                            Surface(
                                onClick = {
                                    isian.terapkan(template)
                                    onDismiss()
                                    Toast.makeText(context, "Template '${template.name}' diterapkan", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.75f) else Color(0xFFF8FAFC),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                            color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                            shape = CircleShape
                                        ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF0F5143)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = template.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val previewDetails = listOfNotNull(
                                            template.jenis?.takeIf { it.isNotBlank() },
                                            template.sasaranBinaan.takeIf { it.isNotBlank() },
                                            template.materi.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (previewDetails.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = previewDetails,
                                                fontSize = 11.5.sp,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                TemplatePreferences.deleteTemplate(context, template.id)
                                                Toast.makeText(context, "Template dihapus", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = "Terapkan",
                                        tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = { onDismiss() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                        contentColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                    )
                ) {
                    Text("Tutup", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
