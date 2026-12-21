package com.penagaya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.R

/** Warna satu kotak fitur di beranda (terang dan gelap). */
private data class TileColors(val bgLight: Color, val borderLight: Color, val bgDark: Color, val borderDark: Color)

private val PENA_TILE = TileColors(Color(0xFFE2F4EF), Color(0xFFCBE9E0), Color(0xFF134E4A).copy(alpha = 0.45f), Color(0xFF2DD4BF).copy(alpha = 0.30f))
private val AKTIVITAS_TILE = TileColors(Color(0xFFE6EDF4), Color(0xFFD2DEE9), Color(0xFF1E3A5F).copy(alpha = 0.55f), Color(0xFF60A5FA).copy(alpha = 0.30f))
private val EPA_TILE = TileColors(Color(0xFFFBF3E1), Color(0xFFEFE1C0), Color(0xFF78350F).copy(alpha = 0.35f), Color(0xFFFBBF24).copy(alpha = 0.30f))
private val PUSAKA_TILE = TileColors(Color(0xFFE3EFF6), Color(0xFFCDE1EC), Color(0xFF0C4A6E).copy(alpha = 0.45f), Color(0xFF38BDF8).copy(alpha = 0.30f))

/**
 * Empat fitur utama di beranda (2×2): Pena AI, Aktivitas Harian, e-PA, Pusaka.
 * Kotak berbentuk persegi; lebar grid ±78% lebar konten, sesuai desain pemilik.
 */
@Composable
internal fun BerandaFeatureGrid(
    isDarkTheme: Boolean,
    onPenaAi: () -> Unit,
    onAktivitas: () -> Unit,
    onEpa: () -> Unit,
    onPusaka: () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(0.78f).widthIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeatureTile(Modifier.weight(1f), "Pena AI", isDarkTheme, PENA_TILE, onPenaAi) {
                    Image(painterResource(R.drawable.ic_pena_ai_3d), contentDescription = null, modifier = Modifier.fillMaxWidth(0.46f).aspectRatio(1f))
                }
                FeatureTile(Modifier.weight(1f), "Aktivitas Harian", isDarkTheme, AKTIVITAS_TILE, onAktivitas) {
                    Image(painterResource(R.drawable.ic_aktivitas_harian), contentDescription = null, modifier = Modifier.fillMaxWidth(0.5f).aspectRatio(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeatureTile(Modifier.weight(1f), "e-PA", isDarkTheme, EPA_TILE, onEpa) {
                    Image(painterResource(R.drawable.logo_epa), contentDescription = null, modifier = Modifier.fillMaxWidth(0.7f).aspectRatio(2.29f))
                }
                FeatureTile(Modifier.weight(1f), "Pusaka", isDarkTheme, PUSAKA_TILE, onPusaka) {
                    Image(painterResource(R.drawable.logo_pusaka), contentDescription = null, modifier = Modifier.fillMaxWidth(0.42f).aspectRatio(0.87f))
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(
    modifier: Modifier,
    label: String,
    isDarkTheme: Boolean,
    colors: TileColors,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (isDarkTheme) colors.bgDark else colors.bgLight, shape)
            .border(1.dp, if (isDarkTheme) colors.borderDark else colors.borderLight, shape)
            .bounceClick(scaleDown = 0.96f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Ikon dan label diukur dari lebar kotak, jadi tetap pas di HP kecil maupun besar.
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) { icon() }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().weight(0.62f), contentAlignment = Alignment.TopCenter) {
                Text(
                    text = penaAiText(label, isDarkTheme),
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF1F2A30),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

/**
 * Bar "Menu lainnya" + sakelar tema (gelap/terang). Semua bagian yang bisa diketuk minimal 48 dp.
 */
@Composable
internal fun BerandaMenuBar(
    isDarkTheme: Boolean,
    onMenu: () -> Unit,
    onThemeToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val accent = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F5C5A)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                    .clickable(role = Role.Button, onClick = onMenu)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(14.dp))
                Text(
                    "Menu lainnya",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                )
            }
            Box(
                Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
            )
            Spacer(Modifier.width(12.dp))
            ThemeSwitch(isDarkTheme, onThemeToggle)
        }
    }
}

@Composable
private fun ThemeSwitch(isDarkTheme: Boolean, onThemeToggle: () -> Unit) {
    val pill = RoundedCornerShape(50)
    val selectedBg = if (isDarkTheme) Color(0xFF14B8A6) else Color(0xFF13777A)
    Row(
        modifier = Modifier
            .clip(pill)
            .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFE8F3F2), pill)
            .border(1.dp, if (isDarkTheme) Color(0xFF334155) else Color(0xFFCFE3E1), pill)
            .padding(3.dp)
    ) {
        ThemeSegment("Tema gelap", Icons.Rounded.DarkMode, selected = isDarkTheme, selectedBg = selectedBg, isDarkTheme = isDarkTheme) {
            if (!isDarkTheme) onThemeToggle()
        }
        ThemeSegment("Tema terang", Icons.Rounded.LightMode, selected = !isDarkTheme, selectedBg = selectedBg, isDarkTheme = isDarkTheme) {
            if (isDarkTheme) onThemeToggle()
        }
    }
}

@Composable
private fun ThemeSegment(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedBg: Color,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 44.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) selectedBg else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = when {
                selected -> Color.White
                isDarkTheme -> Color(0xFF94A3B8)
                else -> Color(0xFF13777A)
            },
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Judul halaman Aktivitas Harian dengan tombol kembali ke beranda. */
@Composable
internal fun AktivitasHeader(isDarkTheme: Boolean, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali ke beranda",
                tint = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF1E293B)
            )
        }
        Spacer(Modifier.width(4.dp))
        Image(painterResource(R.drawable.ic_aktivitas_harian), contentDescription = null, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "Aktivitas Harian",
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
        )
    }
}

internal val BerandaGap: Dp = 14.dp
