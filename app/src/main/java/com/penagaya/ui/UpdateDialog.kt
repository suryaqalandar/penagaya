package com.penagaya.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.util.UpdateChecker

@Composable
fun UpdateDialog(
    info: UpdateChecker.UpdateInfo,
    isDarkTheme: Boolean,
    onDownload: () -> Unit,
    onLater: () -> Unit,
    onSkip: () -> Unit
) {
    val primary = Color(0xFF0D9488)
    val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val bodyColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
    val notesBg = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9)
    val sizeMb = if (info.apkSizeBytes > 0) " · %.1f MB".format(info.apkSizeBytes / 1_048_576.0) else ""

    AlertDialog(
        onDismissRequest = onLater,
        title = {
            Column {
                Text("🎉 Pembaruan Tersedia", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = titleColor)
                Text(
                    "${info.title}${if (info.publishedLabel.isNotBlank()) " · ${info.publishedLabel}" else ""}$sizeMb",
                    fontSize = 12.sp,
                    color = bodyColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Catatan pembaruan:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = titleColor)
                Surface(color = notesBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        info.notes.ifBlank { "Lihat halaman rilis untuk detail pembaruan." },
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = bodyColor,
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
                Text(
                    "APK akan diunduh lewat browser. Setelah selesai, buka file-nya untuk memasang: aplikasi lama tertimpa dan data tetap aman.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = bodyColor
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = Color.White)
            ) { Text("Unduh", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onSkip) { Text("Lewati versi ini", color = bodyColor) }
                TextButton(onClick = onLater) { Text("Nanti", color = bodyColor) }
            }
        }
    )
}
