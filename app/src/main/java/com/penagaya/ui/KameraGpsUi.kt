package com.penagaya.ui

import android.graphics.Bitmap
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.GpsLocationDetails
import com.penagaya.util.GpsTemplateManager
import com.penagaya.util.RtRw
import com.penagaya.util.WatermarkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Komponen antarmuka Kamera GPS. Prinsipnya: hitam netral, satu warna aksen Penagaya untuk keadaan aktif, ukuran
 * kelipatan 4 dp, area sentuh minimal 48 dp, dan tanpa efek dekoratif (glow, gradasi, bayangan berwarna, animasi terus-menerus).
 */
internal object Cam {
    val Bg = Color(0xFF000000)
    val Control = Color(0x29FFFFFF)        // latar kontrol di atas hitam (16%)
    val ControlPressed = Color(0x47FFFFFF)
    val OnDark = Color(0xFFFFFFFF)
    val OnDarkSub = Color(0xB3FFFFFF)
    val Accent = Color(0xFF3CC3B4)         // teal Penagaya yang terbaca di latar gelap
    val Brand = Color(0xFF027F75)          // teal identitas Penagaya (tombol solid)
    val Sheet = Color(0xFF15181B)
    val SheetLine = Color(0x14FFFFFF)
    val Good = Color(0xFF34C759)
    val Fair = Color(0xFFFFCC00)
    val Poor = Color(0xFFFF9F0A)
    val Off = Color(0xFFFF453A)
    val Flash = Color(0xFFFFCC00)
}

/** Keadaan GPS berdasarkan izin, layanan lokasi, dan akurasi yang dilaporkan perangkat (bukan sekadar "terkunci"). */
internal enum class GpsQuality(val label: String, val color: Color) {
    NO_PERMISSION("Lokasi tidak diizinkan", Cam.Off),
    DISABLED("Lokasi HP mati", Cam.Off),
    SEARCHING("Mencari lokasi…", Cam.Fair),
    ACCURATE("Akurat", Cam.Good),
    FAIR("Cukup akurat", Cam.Fair),
    COARSE("Akurasi rendah", Cam.Poor);

    companion object {
        fun of(details: GpsLocationDetails, permitted: Boolean, enabled: Boolean): GpsQuality = when {
            !permitted -> NO_PERMISSION
            !enabled -> DISABLED
            !details.hasFix || details.accuracy <= 0f -> SEARCHING
            details.accuracy <= 10f -> ACCURATE
            details.accuracy <= 20f -> FAIR
            else -> COARSE
        }
    }
}

internal fun meters(accuracy: Float): String =
    if (accuracy < 10f) String.format(Locale.US, "%.0f m", accuracy.coerceAtLeast(1f)) else "${accuracy.toInt()} m"

/** Kapsul GPS ringkas, mis. "GPS ±3 m · 281°". Titiknya berdenyut hanya saat masih mencari lokasi. */
@Composable
internal fun GpsStatusChip(quality: GpsQuality, details: GpsLocationDetails, onClick: () -> Unit) {
    val text = when (quality) {
        GpsQuality.ACCURATE, GpsQuality.FAIR, GpsQuality.COARSE -> buildString {
            append("GPS ±").append(meters(details.accuracy))
            if (details.headingDegrees > 0f) append(" · ").append(details.headingDegrees.toInt()).append("°")
        }
        else -> quality.label
    }
    val dotAlpha = if (quality == GpsQuality.SEARCHING) {
        rememberInfiniteTransition(label = "gpsSearch").animateFloat(
            0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "gpsDot"
        ).value
    } else 1f
    val dotColor by animateColorAsState(quality.color, tween(250), label = "gpsColor")
    val sentuh = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(sentuh, null, role = Role.Button, onClickLabel = "Lihat lokasi GPS", onClick = onClick)
            .semantics { contentDescription = "$text. ${quality.label}"; liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(CircleShape)
                .background(Cam.Control)
                .indication(sentuh, androidx.compose.foundation.LocalIndication.current)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(dotColor.copy(alpha = dotAlpha), CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(text, color = Cam.OnDark, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

/** Tombol ikon datar: ikon 24 dp, area sentuh 48 dp, tanpa bingkai. */
@Composable
internal fun CamIconButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = Cam.OnDark, rotation: Float = 0f) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).rotate(rotation))
    }
}

/** Tombol teks berlatar netral (gaya bingkai, catatan). */
@Composable
internal fun CamPill(
    icon: ImageVector,
    text: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp)
            .clip(CircleShape)
            .background(Cam.Control)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(start = 12.dp, end = if (trailing != null) 4.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Cam.Accent else Cam.OnDarkSub, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text, color = Cam.OnDark, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        trailing?.invoke()
    }
}

/** Pilihan zoom tersegmen sesuai kemampuan lensa; segmen aktif menampilkan zoom sebenarnya (mis. "1.7x" saat dicubit). */
@Composable
internal fun ZoomSegments(presets: List<Float>, current: Float, onSelect: (Float) -> Unit) {
    if (presets.size < 2) return
    val active = presets.lastOrNull { current + 0.05f >= it } ?: presets.first()
    fun label(z: Float) = if (z % 1f == 0f) "${z.toInt()}x" else String.format(Locale.US, "%.1fx", z)
    Row(
        modifier = Modifier.background(Cam.Control, CircleShape).padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEach { z ->
            val isActive = z == active
            val shown = if (isActive && kotlin.math.abs(current - z) >= 0.05f) label(current) else label(z)
            val bg by animateColorAsState(if (isActive) Cam.OnDark else Color.Transparent, tween(150), label = "zoomBg")
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .widthIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable(role = Role.Tab, onClick = { onSelect(z) })
                    .semantics { selected = isActive; contentDescription = "Zoom ${label(z)}" }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(shown, color = if (isActive) Color.Black else Cam.OnDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Tombol rana: lingkaran putih dengan cincin tipis; mengecil singkat saat ditekan, getar ringan, tidak bisa diketuk ganda. */
@Composable
internal fun ShutterButton(busy: Boolean, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val view = LocalView.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed || busy) 0.88f else 1f, tween(110), label = "shutter")
    Box(
        modifier = Modifier
            .size(size)
            .border(3.dp, Cam.OnDark, CircleShape)
            .padding(6.dp)
            .clip(CircleShape)
            .clickable(interactionSource = source, indication = null, enabled = !busy, role = Role.Button) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            }
            .semantics { contentDescription = if (busy) "Menyimpan foto" else "Ambil foto" },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxSize().scale(scale).background(if (busy) Color(0xFFBDBDBD) else Cam.OnDark, CircleShape))
    }
}

/** Gambar mini foto terakhir; putaran kecil selama foto disimpan. */
@Composable
internal fun GalleryThumb(bitmap: Bitmap?, saving: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(Cam.Control)
            .border(1.dp, Color(0x33FFFFFF), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (bitmap != null) "Buka foto terakhir" else "Buka galeri" },
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            val image = remember(bitmap) { bitmap.asImageBitmap() }
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = Cam.OnDark, modifier = Modifier.size(24.dp))
        }
        if (saving) {
            Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Cam.OnDark, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Tombol ganti kamera: ikon berputar setengah lingkaran setiap ditekan. */
@Composable
internal fun SwitchCameraButton(onClick: () -> Unit) {
    var turns by remember { mutableIntStateOf(0) }
    val rotation by animateFloatAsState(turns * 180f, tween(280), label = "flip")
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Cam.Control)
            .clickable(role = Role.Button) { turns++; onClick() }
            .semantics { contentDescription = "Ganti kamera depan atau belakang" },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Cameraswitch, contentDescription = null, tint = Cam.OnDark, modifier = Modifier.size(24.dp).rotate(rotation))
    }
}

// ---------------------------------------------------------------- Lembar bawah

@Composable
private fun SheetTitle(text: String) {
    Text(
        text, color = Cam.OnDark, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() }
    )
}

@Composable
private fun InfoRow(label: String, value: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 24.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Cam.OnDarkSub, fontSize = 14.sp, modifier = Modifier.width(112.dp))
        Text(value, color = Cam.OnDark, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(color = Cam.SheetLine, thickness = 1.dp, modifier = Modifier.padding(start = 24.dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CamSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cam.Sheet,
        contentColor = Cam.OnDark,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0x4DFFFFFF), width = 32.dp, height = 4.dp) }
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalOverscrollFactory provides null) {
            Column(
                modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                content = content
            )
        }
    }
}

/**
 * Lembar "Lokasi GPS": akurasi sebagai informasi utama, baris berpemisah halus, detail teknis disembunyikan sampai
 * dibuka, dan editor RT/RW langsung di dalam lembar (bukan dialog bertingkat).
 */
@Composable
internal fun LocationSheet(
    details: GpsLocationDetails,
    quality: GpsQuality,
    rtRwSaved: Boolean,
    nowMillis: Long,
    onRtRw: (String?) -> Unit,
    onFixLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    CamSheet(onDismiss) { LocationSheetBody(details, quality, rtRwSaved, nowMillis, onRtRw, onFixLocation) }
}

/** Isi lembar Lokasi GPS (dipisah agar bisa diuji tangkapan layar). */
@Composable
internal fun LocationSheetBody(
    details: GpsLocationDetails,
    quality: GpsQuality,
    rtRwSaved: Boolean,
    nowMillis: Long,
    onRtRw: (String?) -> Unit,
    onFixLocation: () -> Unit,
    startExpanded: Boolean = false
) {
    var more by rememberSaveable { mutableStateOf(startExpanded) }
    Column {
        SheetTitle("Lokasi GPS")
        Spacer(Modifier.height(16.dp))
        // Akurasi utama
        Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.Bottom) {
            val located = quality in listOf(GpsQuality.ACCURATE, GpsQuality.FAIR, GpsQuality.COARSE)
            Text(
                if (located) "±${meters(details.accuracy)}" else "—",
                color = Cam.OnDark, fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 44.sp
            )
            Spacer(Modifier.width(12.dp))
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).background(quality.color, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(quality.label, color = quality.color, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        val age = (nowMillis - details.timestampMillis) / 1000
        val note = when {
            quality == GpsQuality.NO_PERMISSION -> "Izinkan akses lokasi agar alamat dan koordinat tercantum di foto."
            quality == GpsQuality.DISABLED -> "Nyalakan lokasi di HP agar posisi bisa ditentukan."
            quality == GpsQuality.SEARCHING -> "Tunggu sebentar di tempat terbuka agar satelit terbaca."
            details.hasFix && age >= 120 -> "Posisi terakhir diperbarui ${age / 60} menit lalu."
            quality == GpsQuality.COARSE -> "Akurasi rendah. Pindah ke tempat terbuka agar lebih tepat."
            else -> ""
        }
        if (note.isNotEmpty()) {
            Text(note, color = Cam.OnDarkSub, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp))
        }
        if (quality == GpsQuality.NO_PERMISSION || quality == GpsQuality.DISABLED) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onFixLocation,
                colors = ButtonDefaults.buttonColors(containerColor = Cam.Brand, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(horizontal = 24.dp).heightIn(min = 48.dp)
            ) { Text(if (quality == GpsQuality.NO_PERMISSION) "Izinkan lokasi" else "Buka pengaturan lokasi", fontWeight = FontWeight.SemiBold) }
        }
        Spacer(Modifier.height(16.dp))
        RowDivider()
        InfoRow("Alamat", details.fullAddress.ifBlank { "Belum tersedia" })
        RowDivider()
        RtRwSection(details, rtRwSaved, onRtRw)
        RowDivider()
        InfoRow("Koordinat", details.ddCoordinates.ifBlank { if (details.hasFix) "${details.latitude}, ${details.longitude}" else "Belum tersedia" })
        RowDivider()
        InfoRow("Arah", if (details.headingDegrees > 0f) details.headingDirection.ifBlank { "${details.headingDegrees.toInt()}°" } else "Belum tersedia")
        RowDivider()
        // Detail teknis: dibuka bila perlu
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = if (more) "Sembunyikan detail" else "Tampilkan detail") { more = !more }
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .semantics { stateDescription = if (more) "Terbuka" else "Tertutup" },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Detail lainnya", color = Cam.Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Icon(if (more) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = Cam.Accent, modifier = Modifier.size(20.dp))
        }
        AnimatedVisibility(more, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                RowDivider()
                InfoRow("Koordinat DMS", details.dmsCoordinates.ifBlank { "Belum tersedia" })
                RowDivider()
                InfoRow("Ketinggian", if (details.altitude != 0.0) String.format(Locale.US, "%.1f mdpl", details.altitude) else "Belum tersedia")
                RowDivider()
                InfoRow("Zona waktu", details.timezone)
                RowDivider()
                InfoRow("Kalender Hijriah", WatermarkUtils.getHijriDate(nowMillis).ifEmpty { "-" })
                RowDivider()
                InfoRow("Status", if (details.hasFix) "Posisi terkunci" else if (details.isLocating) "Mencari satelit" else "Belum ada posisi")
            }
        }
    }
}

/** RT/RW: nilai, lalu editor yang membuka di tempat (cari otomatis atau isi manual). */
@Composable
private fun RtRwSection(details: GpsLocationDetails, saved: Boolean, onChange: (String?) -> Unit) {
    var editing by rememberSaveable(details.addressId) { mutableStateOf(false) }
    var rt by rememberSaveable(details.addressId) { mutableStateOf("") }
    var rw by rememberSaveable(details.addressId) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var statusWarn by remember { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    fun fill(number: String) {
        rt = number.split("/").firstOrNull { it.trim().startsWith("RT ") }?.trim()?.removePrefix("RT ").orEmpty()
        rw = number.split("/").firstOrNull { it.trim().startsWith("RW ") }?.trim()?.removePrefix("RW ").orEmpty()
    }

    InfoRow("RT/RW", details.rtRw.ifBlank { "Belum tersedia" } + if (saved) " · tersimpan" else "") {
        if (!editing && details.hasFix) {
            TextButton(onClick = { fill(details.rtRw); status = ""; editing = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Ubah", color = Cam.Accent, fontWeight = FontWeight.Medium)
            }
        }
    }
    AnimatedVisibility(editing, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val canSearch = details.accuracy > 0f && details.accuracy <= 20f
        val valid = listOf(rt, rw).all { it.isEmpty() || it.any { ch -> ch in '1'..'9' } }
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Cam.OnDark, unfocusedTextColor = Cam.OnDark,
            focusedBorderColor = Cam.Accent, unfocusedBorderColor = Color(0x33FFFFFF),
            focusedLabelColor = Cam.Accent, unfocusedLabelColor = Cam.OnDarkSub, cursorColor = Cam.Accent
        )
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("RT" to rt, "RW" to rw).forEach { (label, value) ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { input -> if (input.matches(Regex("[0-9]{0,4}[a-zA-Z]?"))) { if (label == "RT") rt = input else rw = input } },
                        label = { Text(label) },
                        singleLine = true,
                        enabled = !busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, capitalization = KeyboardCapitalization.Characters,
                            imeAction = if (label == "RT") ImeAction.Next else ImeAction.Done),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !busy && canSearch,
                    onClick = {
                        busy = true; status = ""; statusWarn = false
                        scope.launch {
                            try {
                                val result = withContext(Dispatchers.IO) { RtRw.lookup(context, details.latitude, details.longitude) }
                                val entered = RtRw.parse(listOf("RT $rt", "RW $rw"))
                                val combined = RtRw.suggest(listOf(entered, result.number))
                                if (!combined.conflict && result.number.isNotBlank()) fill(combined.number)
                                statusWarn = combined.conflict || result.conflict || result.number.isBlank()
                                status = when {
                                    combined.conflict -> "Saran ${result.number} berbeda dari isian Anda. Periksa kembali."
                                    result.conflict -> "Ada nomor berbeda dalam 30 m. Periksa dan isi manual."
                                    result.number.isBlank() -> "RT/RW belum tercatat dalam 30 m. Isi manual."
                                    else -> "Saran alamat sekitar: ${result.number}. Periksa sebelum menyimpan."
                                }
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (_: java.net.SocketTimeoutException) {
                                statusWarn = true; status = "Pencarian terlalu lama. Coba lagi atau isi manual."
                            } catch (_: java.net.UnknownHostException) {
                                statusWarn = true; status = "Koneksi gagal. Periksa internet atau isi manual."
                            } catch (_: Exception) {
                                statusWarn = true; status = "Layanan alamat sedang bermasalah. Coba lagi atau isi manual."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FFFFFF)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cam.OnDark),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    if (busy) CircularProgressIndicator(color = Cam.OnDark, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    else Icon(Icons.Outlined.TravelExplore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Mencari…" else "Cari otomatis")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { editing = false }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) { Text("Batal", color = Cam.OnDarkSub) }
                Button(
                    enabled = !busy && valid && (rt.isNotEmpty() || rw.isNotEmpty()),
                    onClick = { onChange(RtRw.parse(listOf("RT $rt", "RW $rw"))); editing = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Cam.Brand, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan", fontWeight = FontWeight.SemiBold) }
            }
            if (!canSearch) Text("Pencarian otomatis perlu akurasi GPS 20 m atau lebih baik.", color = Cam.Poor, fontSize = 12.sp)
            if (!valid) Text("Nomor RT/RW tidak boleh nol semua.", color = Cam.Off, fontSize = 12.sp)
            if (status.isNotEmpty()) Text(status, color = if (statusWarn) Cam.Poor else Cam.Good, fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Text(
                "Disimpan untuk lokasi ini dan dipakai otomatis setiap memotret dalam radius 100 m. Cari otomatis memakai koordinat " +
                    "untuk mencari alamat sekitar melalui Android dan Photon (© OpenStreetMap contributors).",
                color = Cam.OnDarkSub, fontSize = 12.sp, lineHeight = 16.sp
            )
            if (saved) TextButton(onClick = { onChange(null); editing = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Hapus RT/RW tersimpan", color = Cam.Off)
            }
        }
    }
}

private val NOTE_SUGGESTIONS = listOf(
    "Penyuluhan Agama", "Penitikan Tanah Wakaf", "Bimbingan Perkawinan (Bimwin)", "Penyuluhan Lintas Sektoral",
    "Pengabdian Masyarakat", "Bimbingan Kemasjidan", "Konsultasi Masyarakat", "Konsultasi BP4", "Kunjungan Tokoh Agama"
)

/** Batas wajar panjang catatan: di foto catatan paling banyak dua baris, sisanya dipotong. */
internal const val NOTE_SOFT_LIMIT = 120

/** Lembar "Catatan foto": kolom langsung siap diketik, template dan rekomendasi sebagai chip, satu tombol Simpan. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NoteSheet(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    CamSheet(onDismiss) { NoteSheetBody(initial, onSave) }
}

/** Isi lembar Catatan foto (dipisah agar bisa diuji tangkapan layar). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NoteSheetBody(initial: String, onSave: (String) -> Unit, autoFocus: Boolean = true) {
    val context = LocalContext.current
    val view = LocalView.current
    var text by rememberSaveable { mutableStateOf(initial) }
    var templates by remember { mutableStateOf(GpsTemplateManager.getCustomTemplates(context)) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocus) runCatching { focus.requestFocus() } }
    fun add(piece: String) { text = if (text.isBlank()) piece else if (text.contains(piece)) text else "${text.trimEnd()}, $piece" }
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color.Transparent, labelColor = Cam.OnDark, iconColor = Cam.OnDarkSub,
        selectedContainerColor = Cam.Accent.copy(alpha = 0.18f), selectedLabelColor = Cam.OnDark, selectedLeadingIconColor = Cam.Accent
    )
    // Tanpa judul agar lebih bersih; pembaca layar tetap menyebut "Catatan foto"
    Column(Modifier.semantics { paneTitle = "Catatan foto" }) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Mis. Penyuluhan Agama di Majelis Binaan Al-Falah", color = Color(0x66FFFFFF)) },
            minLines = 3, maxLines = 5,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Cam.OnDark, unfocusedTextColor = Cam.OnDark, cursorColor = Cam.Accent,
                focusedBorderColor = Cam.Accent, unfocusedBorderColor = Color(0x33FFFFFF),
                focusedContainerColor = Color(0x0DFFFFFF), unfocusedContainerColor = Color(0x0DFFFFFF)
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).focusRequester(focus)
        )
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val over = text.length > NOTE_SOFT_LIMIT
            Text(
                if (over) "Catatan panjang akan dipotong di foto" else "Tampil di foto, paling banyak dua baris",
                color = if (over) Cam.Poor else Cam.OnDarkSub, fontSize = 12.sp, modifier = Modifier.weight(1f)
            )
            Text("${text.length}/$NOTE_SOFT_LIMIT", color = if (over) Cam.Poor else Cam.OnDarkSub, fontSize = 12.sp,
                modifier = Modifier.semantics { contentDescription = "${text.length} dari $NOTE_SOFT_LIMIT karakter" })
        }
        val trimmed = text.trim()
        if (trimmed.isNotEmpty() && trimmed !in templates) {
            TextButton(
                onClick = {
                    GpsTemplateManager.addCustomTemplate(context, trimmed)
                    templates = GpsTemplateManager.getCustomTemplates(context)
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    android.widget.Toast.makeText(context, "Disimpan ke Template Saya", android.widget.Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.padding(start = 12.dp).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, tint = Cam.Accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan sebagai template", color = Cam.Accent, fontWeight = FontWeight.Medium)
            }
        }
        if (templates.isNotEmpty()) {
            Text("Template Saya", color = Cam.OnDarkSub, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp).semantics { heading() })
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                templates.forEach { t ->
                    InputChip(
                        selected = text.contains(t),
                        onClick = { add(t) },
                        label = { Text(t, maxLines = 1) },
                        trailingIcon = {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        GpsTemplateManager.removeCustomTemplate(context, t)
                                        templates = GpsTemplateManager.getCustomTemplates(context)
                                    }
                                    .semantics { contentDescription = "Hapus template $t" },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        },
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = Color.Transparent, labelColor = Cam.OnDark, trailingIconColor = Cam.OnDarkSub,
                            selectedContainerColor = Cam.Accent.copy(alpha = 0.18f), selectedLabelColor = Cam.OnDark, selectedTrailingIconColor = Cam.OnDarkSub
                        ),
                        border = InputChipDefaults.inputChipBorder(enabled = true, selected = text.contains(t), borderColor = Color(0x33FFFFFF), selectedBorderColor = Cam.Accent)
                    )
                }
            }
        }
        Text("Rekomendasi", color = Cam.OnDarkSub, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp).semantics { heading() })
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NOTE_SUGGESTIONS.forEach { s ->
                val on = text.contains(s)
                FilterChip(
                    selected = on,
                    onClick = { add(s) },
                    label = { Text(s) },
                    leadingIcon = if (on) { { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) } } else null,
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = on, borderColor = Color(0x33FFFFFF), selectedBorderColor = Cam.Accent)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            if (text.isNotBlank() || initial.isNotBlank()) {
                TextButton(onClick = { text = ""; onSave("") }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Kosongkan", color = Cam.Off)
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM); onSave(text.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = Cam.Brand, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Simpan", fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** Layar izin: singkat, alasan jelas, dan arahan ke Pengaturan bila izin ditolak permanen. */
@Composable
internal fun CameraPermissionScreen(permanentlyDenied: Boolean, onRequest: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Cam.Bg).systemBarsPadding(), contentAlignment = Alignment.Center) {
    Column(
        modifier = Modifier.amanSamping().widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = Cam.Accent, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(16.dp))
        Text("Izinkan kamera dan lokasi", color = Cam.OnDark, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Text(
            "Kamera dipakai untuk memotret. Lokasi dipakai untuk mencantumkan alamat, koordinat, dan peta pada foto dokumentasi.",
            color = Cam.OnDarkSub, fontSize = 15.sp, lineHeight = 22.sp
        )
        if (permanentlyDenied) {
            Spacer(Modifier.height(8.dp))
            Text("Izin kamera sedang ditolak. Aktifkan dari Pengaturan aplikasi.", color = Cam.Poor, fontSize = 14.sp, lineHeight = 20.sp)
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = if (permanentlyDenied) onOpenSettings else onRequest,
            colors = ButtonDefaults.buttonColors(containerColor = Cam.Brand, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(if (permanentlyDenied) "Buka Pengaturan" else "Izinkan", fontWeight = FontWeight.SemiBold) }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Nanti saja", color = Cam.OnDarkSub) }
    }
    }
}
