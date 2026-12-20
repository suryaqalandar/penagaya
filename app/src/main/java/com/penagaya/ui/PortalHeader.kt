package com.penagaya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Header bersih untuk fitur web/portal: tombol kembali, nama portal, ikon kotak empat (menu mengambang).
 * Tombol lain (muat ulang, desktop, akun, PDF, dst.) ada di menu. Logika tiap portal tetap di layarnya.
 */
internal object Pc {
    fun bg(d: Boolean) = if (d) Color(0xFF151A1E) else Color.White
    fun text(d: Boolean) = if (d) Color(0xFFE6E8EA) else Color(0xFF1A1C1E)
    fun sub(d: Boolean) = if (d) Color(0xFF9AA3AB) else Color(0xFF5F6670)
    fun line(d: Boolean) = if (d) Color(0xFF2A3036) else Color(0xFFE6E8EB)
    fun accent(d: Boolean) = if (d) Color(0xFF5DCAA5) else Color(0xFF0F6E56)
    fun danger(d: Boolean) = if (d) Color(0xFFFF8A80) else Color(0xFFBA1A1A)
    fun pressed(d: Boolean) = if (d) Color(0xFF232A30) else Color(0xFFF1F3F4)
}

@Composable
fun PortalHeader(
    title: String,
    isDark: Boolean,
    isLoading: Boolean,
    progress: Float,
    menuOpen: Boolean,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    applyStatusBarInset: Boolean = true,
    menu: @Composable () -> Unit
) {
    val insets = if (applyStatusBarInset) WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    else WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    Column(Modifier.fillMaxWidth().background(Pc.bg(isDark))) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(insets).heightIn(min = 56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali", tint = Pc.text(isDark))
            }
            Text(
                title,
                color = Pc.text(isDark),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }
            )
            Box {
                IconButton(
                    onClick = onMenu,
                    modifier = Modifier.clip(CircleShape).background(if (menuOpen) Pc.pressed(isDark) else Color.Transparent)
                ) {
                    Icon(
                        Icons.Outlined.GridView,
                        contentDescription = "Menu lainnya",
                        tint = if (menuOpen) Pc.accent(isDark) else Pc.text(isDark)
                    )
                }
                AnchoredDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = onDismissMenu,
                    modifier = Modifier.width(248.dp),
                    containerColor = Pc.bg(isDark),
                    shadowElevation = 12.dp,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Pc.line(isDark))
                ) {
                    Spacer(Modifier.height(6.dp)); menu(); Spacer(Modifier.height(6.dp))
                }
            }
        }
        // Garis muat tipis; kosong (tanpa garis apa pun) saat halaman sudah selesai
        Box(Modifier.fillMaxWidth().height(2.dp)) {
            if (isLoading) {
                val p = if (progress > 1f) progress / 100f else progress
                LinearProgressIndicator(
                    progress = { p.coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxSize().semantics { contentDescription = "Memuat halaman" },
                    color = Pc.accent(isDark),
                    trackColor = Color.Transparent,
                    drawStopIndicator = {}
                )
            }
        }
    }
}

/** Baris akun di atas menu: nama "Kelola akun" dan NIP yang disamarkan. */
@Composable
fun PortalMenuAccount(savedUser: String, isDark: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Key, null, tint = Pc.accent(isDark), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Kelola akun", color = Pc.text(isDark), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                if (savedUser.isNotBlank()) maskNip(savedUser) else "Belum ada akun tersimpan",
                color = Pc.sub(isDark), fontSize = 12.sp
            )
        }
    }
}

@Composable
fun PortalMenuRow(
    icon: ImageVector,
    label: String,
    isDark: Boolean,
    status: String? = null,
    statusOn: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val color = if (destructive) Pc.danger(isDark) else Pc.text(isDark)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = if (status != null) Role.Switch else Role.Button, onClick = onClick)
            .then(if (status != null) Modifier.semantics { stateDescription = status } else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (destructive) color else Pc.sub(isDark), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = color, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (status != null) {
            Text(status, color = if (statusOn) Pc.accent(isDark) else Pc.sub(isDark), fontSize = 12.sp,
                fontWeight = if (statusOn) FontWeight.Medium else FontWeight.Normal)
        }
    }
}

@Composable
fun PortalMenuDivider(isDark: Boolean) =
    HorizontalDivider(Modifier.padding(vertical = 4.dp), thickness = 0.5.dp, color = Pc.line(isDark))

/** Pita tipis saat luring, tepat di bawah header. */
@Composable
fun PortalOfflineStrip(visible: Boolean, isDark: Boolean) {
    if (!visible) return
    Row(
        Modifier.fillMaxWidth().background(Pc.pressed(isDark)).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.CloudOff, null, tint = Pc.sub(isDark), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text("Tidak ada koneksi internet", color = Pc.text(isDark), fontSize = 13.sp)
    }
}

/** Tombol mengambang di halaman masuk: isi formulir dengan akun yang tersimpan. */
@Composable
fun PortalFillAccountButton(visible: Boolean, isDark: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (!visible) return
    Row(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isDark) Color(0xFF1D9E75) else Color(0xFF0F6E56))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Key, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Isi akun tersimpan", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Konfirmasi sebelum menghapus cache dan data situs. */
@Composable
fun PortalClearCacheDialog(portal: String, isDark: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Pc.bg(isDark),
        shape = RoundedCornerShape(20.dp),
        title = { Text("Hapus cache?", color = Pc.text(isDark), fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Text(
                "Cache dan data situs $portal di aplikasi ini dihapus, lalu halaman dimuat ulang. Anda mungkin perlu masuk lagi.",
                color = Pc.sub(isDark), fontSize = 14.sp, lineHeight = 20.sp
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Hapus", color = Pc.danger(isDark), fontWeight = FontWeight.Medium) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = Pc.text(isDark), fontWeight = FontWeight.Medium) } }
    )
}

/** Samarkan bagian tengah NIP/nama pengguna: 1991 •••• •••• 1027. */
fun maskNip(value: String): String {
    val v = value.trim()
    if (v.contains('@')) return v.take(2) + "•••@" + v.substringAfter('@')
    if (v.length <= 8) return v.take(2) + "•".repeat((v.length - 2).coerceAtLeast(1))
    return v.take(4) + " •••• •••• " + v.takeLast(4)
}

/** Halaman masuk/autentikasi (untuk tombol "Isi akun tersimpan"). */
fun isPortalLoginUrl(url: String?): Boolean {
    val u = url?.lowercase() ?: return false
    return listOf("/login", "signin", "sign-in", "/auth", "masuk").any { it in u } &&
        "logout" !in u
}
