package com.penagaya.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Foto profil di beranda. Disimpan hanya di HP (files/profile_photo.jpg, 256 px, ~20 KB) dan ikut cadangan aplikasi.
 * Tidak dikirim ke layanan mana pun dan tidak dipakai di watermark atau laporan.
 */
object ProfilePhoto {
    private const val FILE = "profile_photo.jpg"
    const val SIZE = 256

    /** Berubah setiap kali foto disimpan/dihapus, agar tampilan dimuat ulang. */
    var version by mutableIntStateOf(0)
        private set

    private fun file(c: Context) = File(c.filesDir, FILE)

    fun load(c: Context): ImageBitmap? = file(c).takeIf { it.exists() }
        ?.let { runCatching { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }.getOrNull() }

    fun save(c: Context, bmp: Bitmap) {
        file(c).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        version++
    }

    fun delete(c: Context) { file(c).delete(); version++ }

    fun exists(c: Context) = file(c).exists()

    /** Untuk cadangan: isi foto sebagai teks base64 ("" bila tidak ada). */
    fun exportBase64(c: Context): String =
        file(c).takeIf { it.exists() }?.readBytes()?.let { Base64.encodeToString(it, Base64.NO_WRAP) }.orEmpty()

    fun importBase64(c: Context, data: String?) {
        if (data.isNullOrBlank()) return
        runCatching {
            val bytes = Base64.decode(data, Base64.NO_WRAP)
            if (BitmapFactory.decodeByteArray(bytes, 0, bytes.size) != null) { file(c).writeBytes(bytes); version++ }
        }
    }

    /** Muat gambar dari Uri dengan ukuran wajar (sisi terpanjang ±1600 px) dan arah sesuai EXIF. */
    fun decodeForCrop(c: Context, uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        val bmp = c.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val rot = c.contentResolver.openInputStream(uri)?.use {
            when (androidx.exifinterface.media.ExifInterface(it).getAttributeInt(
                androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION, androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL)) {
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (rot == 0f) bmp else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rot) }, true)
    }.getOrNull()

    /**
     * Potong bagian di dalam lingkaran: gambar diskalakan [scale] dari ukuran "isi lingkaran" dan digeser [offset]
     * (px layar) relatif pada lingkaran berdiameter [circlePx]. Hasilnya persegi [SIZE] px.
     */
    fun crop(src: Bitmap, circlePx: Float, scale: Float, offset: Offset): Bitmap {
        val base = circlePx / minOf(src.width, src.height) // skala awal: sisi terpendek = diameter
        val s = base * scale
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val k = SIZE / circlePx
        val m = Matrix().apply {
            postTranslate(-src.width / 2f, -src.height / 2f)
            postScale(s, s)
            postTranslate(offset.x, offset.y)
            postScale(k, k)
            postTranslate(SIZE / 2f, SIZE / 2f)
        }
        android.graphics.Canvas(out).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(src, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)) }
        return out
    }
}

/** Inisial dari nama profil, mis. "Muh Rika Suryawan, S.H." → "MR". */
fun profileInitials(name: String): String {
    val words = name.substringBefore(',').split(Regex("\\s+")).filter { it.isNotBlank() && it.first().isLetter() }
    return words.take(2).joinToString("") { it.first().uppercase() }
}

/** Lingkaran foto profil (atau inisial) dengan lencana kamera kecil. */
@Composable
fun ProfileAvatar(name: String, isDark: Boolean, size: Dp = 56.dp, onClick: () -> Unit) {
    val context = LocalContext.current
    val v = ProfilePhoto.version
    val photo = remember(v) { ProfilePhoto.load(context) }
    val initials = profileInitials(name)
    val sentuh = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier.size(size).clickable(sentuh, null, role = Role.Button, onClickLabel = "Ubah foto profil", onClick = onClick)
            .semantics { contentDescription = if (photo != null) "Foto profil" else "Belum ada foto profil" }
    ) {
        Box(
            Modifier.size(size).clip(CircleShape)
                .background(if (isDark) Color(0xFF12352C) else Color(0xFFE1F5EE)).indication(sentuh, androidx.compose.foundation.LocalIndication.current),
            contentAlignment = Alignment.Center
        ) {
            when {
                photo != null -> Image(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                initials.isNotEmpty() -> Text(initials, color = if (isDark) Color(0xFF9FE1CB) else Color(0xFF085041), fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.Medium)
                else -> Icon(Icons.Outlined.Person, null, tint = if (isDark) Color(0xFF9FE1CB) else Color(0xFF0F6E56), modifier = Modifier.size(size * 0.45f))
            }
        }
        // Lencana kamera hanya saat belum ada foto; setelah ada foto, lingkaran cukup diketuk untuk mengganti
        if (photo == null) Box(
            Modifier.align(Alignment.BottomEnd).size(20.dp).clip(CircleShape)
                .background(if (isDark) Color(0xFF1D9E75) else Color(0xFF0F6E56))
                .border(2.dp, if (isDark) Color(0xFF1E293B) else Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(11.dp)) }
    }
}

/** Lembar pilihan foto + layar potong. Menyimpan lewat [ProfilePhoto]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilePhotoSheet(isDark: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var cropSource by remember { mutableStateOf<Bitmap?>(null) }
    val hasPhoto = remember(ProfilePhoto.version) { ProfilePhoto.exists(context) }
    val camFile = remember { File(context.cacheDir, "profile_capture.jpg") }
    val camUri = remember { FileProvider.getUriForFile(context, context.packageName + ".provider", camFile) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cropSource = ProfilePhoto.decodeForCrop(context, uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cropSource = ProfilePhoto.decodeForCrop(context, camUri)
    }

    val src = cropSource
    if (src != null) {
        ProfileCropDialog(src, onCancel = { cropSource = null }) { result ->
            ProfilePhoto.save(context, result)
            camFile.delete()
            cropSource = null
            onDismiss()
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Pc.bg(isDark), contentColor = Pc.text(isDark), tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Foto profil", color = Pc.text(isDark), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Hanya disimpan di HP ini", color = Pc.sub(isDark), fontSize = 13.sp)
            }
            PhotoRow(Icons.Outlined.PhotoLibrary, "Pilih dari galeri", isDark) {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            PhotoRow(Icons.Outlined.PhotoCamera, "Ambil foto", isDark) { runCatching { camera.launch(camUri) } }
            if (hasPhoto) PhotoRow(Icons.Outlined.DeleteOutline, "Hapus foto", isDark, destructive = true) {
                ProfilePhoto.delete(context); onDismiss()
            }
        }
    }
}

@Composable
private fun PhotoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, isDark: Boolean, destructive: Boolean = false, onClick: () -> Unit) {
    val c = if (destructive) Pc.danger(isDark) else Pc.text(isDark)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (destructive) c else Pc.sub(isDark), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = c, fontSize = 15.sp)
    }
}

/** Layar potong: geser dan cubit agar wajah pas di lingkaran. */
@Composable
fun ProfileCropDialog(src: Bitmap, onCancel: () -> Unit, onDone: (Bitmap) -> Unit) {
    val image = remember(src) { src.asImageBitmap() }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var circlePx by remember { mutableFloatStateOf(0f) }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF111111)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) { Text("Batal", color = Color.White, fontSize = 15.sp) }
                Text("Atur foto", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                TextButton(onClick = { if (circlePx > 0f) onDone(ProfilePhoto.crop(src, circlePx, scale, offset)) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Pakai", color = Color(0xFF5DCAA5), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val density = LocalDensity.current
                val w = with(density) { maxWidth.toPx() }
                val h = with(density) { maxHeight.toPx() }
                val circle = minOf(w, h) * 0.8f
                SideEffect { circlePx = circle }
                val base = circle / minOf(src.width, src.height)
                Box(
                    Modifier.fillMaxSize().pointerInput(circle) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val ns = (scale * zoom).coerceIn(1f, 5f)
                            // Batasi geseran agar lingkaran selalu terisi gambar
                            val maxX = ((src.width * base * ns - circle) / 2f).coerceAtLeast(0f)
                            val maxY = ((src.height * base * ns - circle) / 2f).coerceAtLeast(0f)
                            scale = ns
                            offset = Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        image, "Foto yang diatur",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .size(with(density) { (src.width * base).toDp() }, with(density) { (src.height * base).toDp() })
                            .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }
                    )
                }
                CircleMask(circle)
            }
            Text("Geser untuk memindahkan, cubit untuk memperbesar", color = Color(0xFFBBBBBB), fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun CircleMask(circle: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val r = circle / 2f
        val p = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
            addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
        }
        drawPath(p, Color.Black.copy(alpha = 0.55f))
        drawCircle(Color.White, r, center, style = Stroke(1.5.dp.toPx()))
    }
}
