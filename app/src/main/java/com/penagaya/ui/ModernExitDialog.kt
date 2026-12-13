package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Dialog konfirmasi keluar dari layanan web yang simpel, modern, dan intuitif.
 * Ditampilkan saat tombol back fisik perangkat ditekan pada halaman web,
 * untuk memastikan pengguna ingin keluar dari web dan kembali ke aplikasi PENAGAYA.
 */
@Composable
fun ModernExitDialog(
    isDarkTheme: Boolean,
    webTitle: String = "Web",
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(26.dp),
                        spotColor = if (isDarkTheme) Color.Black else Color(0x330F172A),
                        ambientColor = if (isDarkTheme) Color.Black else Color(0x180F172A)
                    ),
                shape = RoundedCornerShape(26.dp),
                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFFFFFFF),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Badge Ikon Keluar Elegan
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDarkTheme) Color(0xFFEF4444).copy(alpha = 0.15f)
                                else Color(0xFFFEE2E2)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFFEF4444).copy(alpha = 0.35f)
                                else Color(0xFFFECACA)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "Keluar dari Web",
                                    tint = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Judul Dialog
                    Text(
                        text = if (webTitle.isNotBlank() && webTitle != "Web") "Keluar dari $webTitle?" else "Keluar dari Web?",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Deskripsi Dialog
                    Text(
                        text = "Apakah Anda yakin ingin keluar dari halaman web ini dan kembali ke aplikasi?",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 19.sp,
                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Tombol Aksi (Batal & Keluar)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Tombol Batal
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onDismiss() },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFF1F5F9),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Batal",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF475569)
                                )
                            }
                        }

                        // Tombol Keluar (Menutup Web & Kembali ke Aplikasi)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onConfirmExit() },
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Transparent
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFFEF4444),
                                                Color(0xFFDC2626)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Keluar",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
