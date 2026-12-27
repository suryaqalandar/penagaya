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
import androidx.compose.ui.graphics.graphicsLayer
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

/** Warna aksen tiap portal, agar tidak semuanya toska. */
data class PortalAccent(
    val light: Color, val dark: Color,
    val tileLight: Color, val tileDark: Color,
    val onTileLight: Color, val onTileDark: Color,
    /** Warna tombol utama di tema gelap (teks putih di atasnya) */
    val buttonDark: Color = light,
    /** Warna dan motif header portalnya; null: header polos. */
    val banner: WarnaBanner? = null
) {
    fun button(d: Boolean) = if (d) buttonDark else light
    /** Warna untuk tulisan beraksen (lebih gelap agar terbaca di latar putih) */
    fun text(d: Boolean) = if (d) dark else onTileLight
    fun fg(d: Boolean) = if (d) dark else light
    fun tile(d: Boolean) = if (d) tileDark else tileLight
    fun onTile(d: Boolean) = if (d) onTileDark else onTileLight
}

object PortalAccents {
    val Default = PortalAccent(Color(0xFF0F6E56), Color(0xFF5DCAA5), Color(0xFFE1F5EE), Color(0xFF12352C), Color(0xFF0F5E4A), Color(0xFFA7E3CF), buttonDark = Color(0xFF1D9E75))
    /** e-PA: biru nila, senada dengan kotak e-PA di beranda */
    val Epa = PortalAccent(Color(0xFF4C62C0), Color(0xFFA3B3F6), Color(0xFFE7EBFB), Color(0xFF262E55), Color(0xFF33438F), Color(0xFFCFD8FB), banner = Banner.Epa)
    /** Pusaka: biru langit, senada dengan kotak Pusaka di beranda */
    val Pusaka = PortalAccent(Color(0xFF0369A1), Color(0xFF7CC8F0), Color(0xFFE0F0FA), Color(0xFF0F2E44), Color(0xFF0C4A6E), Color(0xFFBFE3F7), banner = Banner.Pusaka)
    /** SSO Kemenag: hijau Kemenag */
    val Sso = PortalAccent(Color(0xFF15803D), Color(0xFF6FD08F), Color(0xFFE8F5E9), Color(0xFF14321F), Color(0xFF14532D), Color(0xFFBDE8C9), banner = Banner.Sso)
    /** ASN Digital: nila */
    val Asn = PortalAccent(Color(0xFF4338CA), Color(0xFFA5B4FC), Color(0xFFEEF2FF), Color(0xFF23224A), Color(0xFF3730A3), Color(0xFFD3D9FE), banner = Banner.Asn)
    /** Pi7: koral */
    val Pi7 = PortalAccent(Color(0xFFC2410C), Color(0xFFFDA77F), Color(0xFFFDECEA), Color(0xFF3D2018), Color(0xFF9A3412), Color(0xFFFBCDB8), banner = Banner.Pi7)
}

internal val LocalPortalAccent = androidx.compose.runtime.staticCompositionLocalOf { PortalAccents.Default }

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
    accent: PortalAccent = PortalAccents.Default,
    /** Nama portal untuk tombol mengambang saat HP mendatar; null: selalu memakai header. */
    mengambang: String? = null,
    /** Penanda kecil di sebelah tombol menu, misalnya kemajuan pengisian SKP. */
    indikator: (@Composable () -> Unit)? = null,
    menu: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(LocalPortalAccent provides accent) {
    if (mengambang != null && tombolPortalMengambang(mengambang)) {
        PortalTombolMengambang(mengambang, isDark, isLoading, progress, menuOpen, onBack, onMenu, onDismissMenu, accent, menu)
        return@CompositionLocalProvider
    }
    val insets = if (applyStatusBarInset) WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    else WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    val banner = accent.banner; val warna = if (banner != null) Color.White else Pc.text(isDark)
    if (banner != null) IkonBilahStatus(terang = true)
    Column(Modifier.fillMaxWidth().then(if (banner != null) Modifier.banner(banner, isDark) else Modifier.background(Pc.bg(isDark)))) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(insets).heightIn(min = if (lanskapPendek()) 48.dp else 56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali", tint = warna)
            }
            Text(
                title,
                color = warna,
                fontSize = 18.sp,
                fontWeight = if (banner != null) FontWeight.Medium else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }
            )
            indikator?.invoke()
            Box {
                IconButton(
                    onClick = onMenu,
                    modifier = Modifier.clip(CircleShape).background(if (!menuOpen) Color.Transparent else if (banner != null) Color.White.copy(alpha = 0.18f) else Pc.pressed(isDark))
                ) {
                    Icon(
                        Icons.Outlined.GridView,
                        contentDescription = "Menu lainnya",
                        tint = if (menuOpen && banner == null) accent.fg(isDark) else warna
                    )
                }
                AnchoredDropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = onDismissMenu,
                    modifier = Modifier.width(276.dp),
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
                    // Warna muda layanannya: terlihat di atas banner, dan tidak menyatu dengan halaman putih di bawahnya
                    color = if (banner != null) accent.dark else accent.fg(isDark),
                    trackColor = Color.Transparent,
                    drawStopIndicator = {}
                )
            }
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
        Icon(Icons.Outlined.Key, null, tint = LocalPortalAccent.current.fg(isDark), modifier = Modifier.size(22.dp))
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
    /** Keadaan saat ini di ujung baris, mis. "Nyala" atau "1 Baru". [nilaiWarna] bila perlu dilihat. */
    nilai: String = "",
    nilaiWarna: Color? = null,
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
        // Huruf besar: tulisannya boleh dua baris dan keadaannya turun ke bawahnya, supaya tidak ada yang terpotong
        val besar = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f
        Column(Modifier.weight(1f).padding(vertical = if (besar) 4.dp else 0.dp)) {
            Text(label, color = color, fontSize = 14.sp, maxLines = if (besar) 2 else 1, overflow = TextOverflow.Ellipsis)
            if (besar && nilai.isNotBlank()) Text(nilai, color = nilaiWarna ?: Pc.sub(isDark), fontSize = 13.sp)
        }
        if (!besar && nilai.isNotBlank()) Text(nilai, color = nilaiWarna ?: Pc.sub(isDark), fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
        if (status != null) {
            // Saklar hanya penanda; ketukan diterima oleh seluruh baris
            val acc = LocalPortalAccent.current
            androidx.compose.material3.Switch(
                checked = statusOn,
                onCheckedChange = null,
                modifier = Modifier.padding(start = 8.dp).graphicsLayer { scaleX = 0.82f; scaleY = 0.82f },
                colors = androidx.compose.material3.SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = acc.fg(isDark),
                    checkedBorderColor = acc.fg(isDark),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = if (isDark) Color(0xFF3A4148) else Color(0xFFD5D9DE),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

/** Deret tiga tombol cepat di bawah baris akun (Muat ulang, PDF, Salin tautan, dst.). */
@Composable
fun PortalQuickActions(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
fun androidx.compose.foundation.layout.RowScope.PortalQuickTile(icon: ImageVector, label: String, isDark: Boolean, onClick: () -> Unit) {
    val acc = LocalPortalAccent.current
    Column(
        Modifier.weight(1f)
            .bounceClick(scaleDown = 0.95f, shape = RoundedCornerShape(14.dp), onClick = onClick)
            .background(acc.tile(isDark), RoundedCornerShape(14.dp))
            .heightIn(min = 68.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Icon(icon, null, tint = acc.onTile(isDark), modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = acc.onTile(isDark), fontSize = 12.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
fun PortalFillAccountButton(visible: Boolean, isDark: Boolean, modifier: Modifier = Modifier, accent: PortalAccent = PortalAccents.Default, mengambang: String? = null, teks: String = "Isi akun tersimpan", ikon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Key, onClick: () -> Unit) {
    if (!visible) return
    Row(
        modifier
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            // Lanskap: di sudut kiri bawah, supaya tidak menutupi kolom isian di tengah
            .padding(start = if (tombolPortalMengambang(mengambang)) 68.dp else if (lanskap()) 20.dp else 0.dp, bottom = if (lanskapPendek()) 12.dp else 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(accent.button(isDark))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ikon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(teks, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Konfirmasi sebelum menghapus cache dan data situs. */
@Composable
fun PortalClearCacheDialog(portal: String, isDark: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PortalConfirmDialog(
        title = "Hapus cache?",
        message = "Cache dan data situs $portal akan dihapus, lalu halaman dimuat ulang. Anda mungkin perlu masuk kembali.",
        confirm = "Hapus", isDark = isDark, destructive = true, onConfirm = onConfirm, onDismiss = onDismiss
    )
}

/** Masuk ulang ke satu portal. [terdeteksi]: halamannya terlihat berputar-putar; selain itu diminta pengguna dari menu. */
@Composable
fun PortalMasukUlangDialog(portal: String, terdeteksi: Boolean, isDark: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PortalConfirmDialog(
        title = if (terdeteksi) "Sesi masuk sepertinya habis" else "Masuk ulang?",
        message = (if (terdeteksi) "Halaman terus kembali dan tidak sampai ke tujuan. Masuk ulang biasanya menyelesaikannya. " else "Sesi $portal di aplikasi ini diakhiri, lalu halaman masuknya dibuka. ") +
            "Anda mungkin perlu memasukkan OTP lagi. Akun tersimpan dan portal lain tidak berubah.",
        confirm = "Masuk ulang", isDark = isDark, destructive = false, onConfirm = onConfirm, onDismiss = onDismiss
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
