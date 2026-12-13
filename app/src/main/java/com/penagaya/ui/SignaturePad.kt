package com.penagaya.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Canvas as AndroidCanvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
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
import java.io.FileOutputStream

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
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()
    
    val file = File(context.filesDir, filename)
    var isDrawingMode by remember { mutableStateOf(!file.exists()) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val newFile = processAndSaveImageSignature(context, uri, filename)
                if (newFile != null) {
                    onSaved(newFile)
                    isDrawingMode = false
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.94f) else Color(0xFFF1F5F9).copy(alpha = 0.95f),
            border = BorderStroke(
                1.5.dp,
                if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.85f)
            ),
            shadowElevation = 28.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Tanda Tangan Digital",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isDrawingMode) "Gambar tanda tangan di kanvas atau impor dari galeri" else "Tanda tangan saat ini",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                
                // Recessed canvas box with realistic inner shadow bevel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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
                                    1.0f to Color.White.copy(alpha = 0.6f)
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

                    if (isDrawingMode) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { boxSize = it }
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            val newPath = Path().apply {
                                                addPath(path)
                                                moveTo(offset.x, offset.y)
                                            }
                                            path = newPath
                                            isEmpty = false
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
                                text = "Goreskan tanda tangan di sini...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        val bitmap = remember(file) { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = "Tanda Tangan",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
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

                Spacer(modifier = Modifier.height(20.dp))

                if (isDrawingMode) {
                    // Drawing Mode Tool Bar: Bersihkan & Impor
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                path = Path()
                                isEmpty = true
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                            ),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bersihkan", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }

                        TextButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color(0xFF0284C7)
                            ),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Impor Foto", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bottom Row: Batal (ghost) & Simpan (tactile glowing emerald primary button)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { 
                                if (file.exists()) isDrawingMode = false else onDismiss()
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                            ),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("Batal", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        val canSave = !isEmpty && boxSize.width > 0
                        Box(
                            modifier = Modifier
                                .shadow(
                                    elevation = if (canSave) 14.dp else 0.dp,
                                    shape = RoundedCornerShape(50),
                                    spotColor = Color(0xFF059669).copy(alpha = 0.7f)
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (canSave) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF059669), Color(0xFF047857))
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF94A3B8), Color(0xFF64748B))
                                        )
                                    }
                                )
                                .clickable(enabled = canSave) {
                                    scope.launch {
                                        val newFile = saveSignatureToBitmap(context, path, boxSize.width, boxSize.height, filename)
                                        if (newFile != null) {
                                            onSaved(newFile)
                                        }
                                        onDismiss()
                                    }
                                }
                                .padding(horizontal = 26.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Simpan",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                } else {
                    // Preview Mode - Exactly matching the reference image:
                    // Left: "Hapus" (coral red)
                    // Center: "Tutup" (slate)
                    // Right: "Ubah" (tactile glowing emerald pill button)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hapus",
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (file.exists()) {
                                        file.delete()
                                    }
                                    onDeleted()
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tutup",
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF334155),
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDismiss() }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = RoundedCornerShape(50),
                                        spotColor = Color(0xFF059669).copy(alpha = 0.75f)
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF059669), Color(0xFF047857))
                                        )
                                    )
                                    .clickable { isDrawingMode = true }
                                    .padding(horizontal = 28.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Ubah",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun saveSignatureToBitmap(context: Context, composePath: Path, width: Int, height: Int, filename: String): File? {
    return try {
        // Buat bitmap transparan agar bisa ditaruh di PDF tanpa memblokir teks background
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        // Set transparent background
        canvas.drawColor(android.graphics.Color.TRANSPARENT)

        val paint = Paint().apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }

        canvas.drawPath(composePath.asAndroidPath(), paint)

        val file = File(context.filesDir, filename)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        file
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Tambahan fungsi untuk memproses gambar hasil impor (menghapus latar belakang)
private fun processAndSaveImageSignature(context: Context, uri: android.net.Uri, filename: String): File? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()
        
        if (originalBitmap == null) return null
        
        // Scale down if too large to avoid memory issues (max 1024px)
        val maxDimension = 1024
        var width = originalBitmap.width
        var height = originalBitmap.height
        if (width > maxDimension || height > maxDimension) {
            val ratio = Math.min(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
            width = (width * ratio).toInt()
            height = (height * ratio).toInt()
        }
        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, width, height, true)
        
        // Process pixels to remove background
        val resultBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        scaledBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        
        for (i in pixels.indices) {
            val color = pixels[i]
            val r = android.graphics.Color.red(color)
            val g = android.graphics.Color.green(color)
            val b = android.graphics.Color.blue(color)
            
            // Calculate luminance
            val luminance = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            
            // Threshold to determine background vs signature (> 200 is usually white/light background)
            if (luminance > 200) {
                // Make background fully transparent
                pixels[i] = android.graphics.Color.TRANSPARENT
            } else {
                // Keep signature, convert to black with alpha based on darkness for smooth edges
                // If the original color is needed, we could keep RGB and only adjust alpha.
                // But for signatures, making it dark/black often yields better results on documents.
                // You can adjust the logic below if original color is desired.
                val alpha = (255 - luminance).coerceIn(0, 255)
                // Threshold alpha to make signature more solid
                val finalAlpha = if (alpha > 50) 255 else alpha
                pixels[i] = android.graphics.Color.argb(finalAlpha, 0, 0, 0)
            }
        }
        
        resultBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        
        val file = File(context.filesDir, filename)
        FileOutputStream(file).use { out ->
            resultBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        file
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
