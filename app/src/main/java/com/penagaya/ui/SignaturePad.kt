package com.penagaya.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.penagaya.util.ImporTandaTangan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import java.io.File

@Composable
fun SignatureDialog(
    context: Context,
    filename: String = "signature.png",
    isDarkTheme: Boolean = false,
    onDismiss: () -> Unit,
    onSaved: (File) -> Unit,
    onDeleted: () -> Unit = {}
) {
    var path by remember { mutableStateOf(Path()) }
    var isEmpty by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    
    val file = File(context.filesDir, filename)
    var isDrawingMode by remember { mutableStateOf(!file.exists()) }
    var memproses by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    var baruDiimpor by remember { mutableStateOf(false) }
    var versi by remember { mutableIntStateOf(0) } // berkasnya sama; angka ini memaksa gambar dibaca ulang

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                memproses = true; galat = null
                val berhasil = withContext(Dispatchers.Default) {
                    try {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        val gambar = bytes?.let { ImporTandaTangan.dariFoto(it) }
                        gambar != null && ImporTandaTangan.simpan(gambar, file)
                    } catch (e: Exception) {
                        Log.w("SignaturePad", "Impor tanda tangan gagal: ${e.message}"); false
                    } catch (e: OutOfMemoryError) {
                        Log.w("SignaturePad", "Foto terlalu besar untuk memori"); false
                    }
                }
                memproses = false
                if (berhasil) {
                    path = Path(); isEmpty = true; versi++; baruDiimpor = true; isDrawingMode = false
                    onSaved(file) // dialog tetap terbuka supaya hasilnya bisa diperiksa
                } else galat = "Tanda tangan tidak terbaca. Coba foto lebih dekat, dengan cahaya cukup dan latar polos."
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
            border = BorderStroke(
                1.5.dp,
                if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.85f)
            ),
            shadowElevation = 28.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .wrapContentHeight()
        ) {
            val pendek = layarPendek()
            Column(
                modifier = Modifier.padding(horizontal = if (pendek) 18.dp else 24.dp, vertical = if (pendek) 14.dp else 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // HP mendatar: judulnya mengalah, supaya kanvas dan tombolnya tetap utuh
                if (!pendek) Text(
                    text = "Tanda Tangan Digital",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )
                if (!pendek) Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when {
                        isDrawingMode -> "Gambar tanda tangan di kanvas atau impor dari galeri"
                        baruDiimpor -> "Hasil impor sudah disimpan. Kurang pas? Ketuk Ubah."
                        else -> "Tanda tangan saat ini"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(if (pendek) 8.dp else 20.dp))
                
                // Recessed canvas box with realistic inner shadow bevel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .height(230.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                        .border(
                            1.5.dp,
                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                            RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Vertical inset shadow
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.12f),
                                    0.12f to Color.Black.copy(alpha = 0.03f),
                                    0.88f to Color.Transparent,
                                    1.0f to Color.White.copy(alpha = if (isDarkTheme) 0.05f else 0.6f)
                                )
                            )
                    )
                    // Horizontal inset shadow
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.08f),
                                    0.10f to Color.Transparent,
                                    0.90f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.04f)
                                )
                            )
                    )

                    if (memproses) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = WarnaTombol.aksen(isDarkTheme), strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Merapikan tanda tangan…", style = MaterialTheme.typography.bodySmall, color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B))
                        }
                    } else if (isDrawingMode) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val newPath = Path().apply {
                                                addPath(path)
                                                moveTo(offset.x, offset.y)
                                            }
                                            path = newPath
                                            isEmpty = false
                                            galat = null
                                        }
                                    ) { change, _ ->
                                        change.consume()
                                        val newPath = Path().apply {
                                            addPath(path)
                                            lineTo(change.position.x, change.position.y)
                                        }
                                        path = newPath
                                    }
                                }
                        ) {
                            drawPath(
                                path = path,
                                color = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                                style = Stroke(
                                    width = 5.5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        if (isEmpty) {
                            Text(
                                text = galat ?: "Goreskan tanda tangan di sini...",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (galat == null) Color(0xFF94A3B8) else WarnaTombol.hapus(isDarkTheme),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    } else {
                        val bitmap = remember(file, versi) { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "Tanda Tangan",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(22.dp),
                                // Berkasnya tinta hitam transparan; di tema gelap ditampilkan terang agar terlihat
                                colorFilter = if (isDarkTheme) ColorFilter.tint(Color(0xFFF1F5F9)) else null,
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Text(
                                "Gagal memuat tanda tangan",
                                color = Color(0xFFEF4444),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (pendek) 10.dp else 20.dp))

                if (isDrawingMode) {
                    val canSave = !isEmpty && !memproses
                    // Bersihkan & Impor
                    @Composable fun alat(m: Modifier) = Row(modifier = m, horizontalArrangement = Arrangement.spacedBy(if (pendek) 8.dp else 12.dp)) {
                        val tombol = Modifier.weight(1f).height(42.dp)
                        val isi = PaddingValues(horizontal = 8.dp)
                        TombolDatar(onClick = { path = Path(); isEmpty = true; galat = null }, gelap = isDarkTheme, modifier = tombol, isi = isi) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bersihkan", fontSize = cappedSp(13f, 1.1f), fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                        TombolDatar(onClick = { if (!memproses) imagePickerLauncher.launch("image/*") }, gelap = isDarkTheme, modifier = tombol, isi = isi) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor Foto", fontSize = cappedSp(13f, 1.1f), fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }

                    @Composable fun simpan(m: Modifier) = Row(modifier = m, horizontalArrangement = Arrangement.spacedBy(if (pendek) 8.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TombolDatar(
                            onClick = { if (file.exists()) isDrawingMode = false else onDismiss() },
                            gelap = isDarkTheme, modifier = Modifier.weight(1f).height(46.dp)
                        ) { Text("Batal", fontWeight = FontWeight.Medium, fontSize = cappedSp(14f, 1.1f)) }
                        TombolTimbul(
                            onClick = {
                                scope.launch {
                                    val berhasil = withContext(Dispatchers.Default) {
                                        ImporTandaTangan.dariGoresan(path.asAndroidPath())?.let { ImporTandaTangan.simpan(it, file) } == true
                                    }
                                    if (berhasil) { onSaved(file); onDismiss() }
                                    else { path = Path(); isEmpty = true; galat = "Goresannya terlalu kecil. Coba tulis lebih besar." }
                                }
                            },
                            gelap = isDarkTheme, aktif = canSave, modifier = Modifier.weight(1.3f).height(46.dp)
                        ) { Text("Simpan", style = teksTimbul(canSave), fontWeight = FontWeight.SemiBold, fontSize = cappedSp(15f, 1.1f)) }
                    }
                    if (pendek) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { alat(Modifier.weight(1f)); simpan(Modifier.weight(1f)) }
                    else { alat(Modifier.fillMaxWidth()); Spacer(modifier = Modifier.height(14.dp)); simpan(Modifier.fillMaxWidth()) }
                } else {
                    // Tanda tangan tersimpan: Hapus, Tutup, Ubah
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val isi = PaddingValues(horizontal = 6.dp)
                        TombolDatar(
                            onClick = {
                                if (file.exists()) {
                                    file.delete()
                                }
                                onDeleted()
                                onDismiss()
                            },
                            gelap = isDarkTheme, hapus = true, modifier = Modifier.weight(1f).height(46.dp), isi = isi
                        ) { Text("Hapus", fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1) }
                        TombolDatar(onClick = { onDismiss() }, gelap = isDarkTheme, modifier = Modifier.weight(1f).height(46.dp), isi = isi) {
                            Text("Tutup", fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
                        }
                        TombolTimbul(onClick = { isDrawingMode = true; baruDiimpor = false }, gelap = isDarkTheme, modifier = Modifier.weight(1.2f).height(46.dp), isi = isi) {
                            Text("Ubah", style = teksTimbul(), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
