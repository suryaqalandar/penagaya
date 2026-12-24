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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
private val AKTIVITAS_TILE = TileColors(Color(0xFFEDE9F8), Color(0xFFD9D1F0), Color(0xFF3B2F6B).copy(alpha = 0.55f), Color(0xFFA78BFA).copy(alpha = 0.30f))
private val EPA_TILE = TileColors(Color(0xFFFBF3E1), Color(0xFFEFE1C0), Color(0xFF78350F).copy(alpha = 0.35f), Color(0xFFFBBF24).copy(alpha = 0.30f))
private val PUSAKA_TILE = TileColors(Color(0xFFE0F0FA), Color(0xFFC6E1F2), Color(0xFF0C4A6E).copy(alpha = 0.45f), Color(0xFF38BDF8).copy(alpha = 0.30f))

/**
 * Empat fitur utama di beranda (2×2): Pena AI, Aktivitas Harian, e-PA, Pusaka.
 * Di HP kotaknya persegi dengan lebar grid ±78% lebar konten, sesuai desain pemilik; di layar lebar kotak
 * mengisi lebar kartu dan sisa tinggi layar.
 */
@Composable
internal fun BerandaFeatureGrid(
    isDarkTheme: Boolean,
    tileSize: Dp? = null,
    onPenaAi: () -> Unit,
    onAktivitas: () -> Unit,
    onEpa: () -> Unit,
    onPusaka: () -> Unit,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val gap = 8.dp
        val w: Dp; val h: Dp; val satuBaris: Boolean
        if (maxWidth >= 540.dp) {
            // Tablet dan layar lipat: kotak selebar kartu di atasnya. Dua baris atau satu baris, dipilih yang kotaknya
            // lebih besar untuk sisa tinggi layar, sehingga layar terisi tanpa perlu digulir.
            val w2 = (maxWidth - gap) / 2
            val w4 = (maxWidth - gap * 3) / 4
            val h2 = tileSize ?: w4
            val h1 = if (tileSize != null) tileSize * 2 + gap else w4
            satuBaris = minOf(w4, h1) > minOf(w2, h2)
            w = if (satuBaris) w4 else w2
            h = (if (satuBaris) h1 else h2).coerceIn(96.dp, maxOf(96.dp, w * 1.25f))
        } else {
            // Lebar grid ±78% lebar konten (desain pemilik); bila tinggi layar tidak cukup, kotak mengecil
            // agar beranda muat satu layar tanpa digulir.
            val byWidth = ((maxWidth * 0.78f).coerceAtMost(360.dp) - gap) / 2
            satuBaris = false
            w = (if (tileSize != null) minOf(byWidth, tileSize) else byWidth).coerceAtLeast(64.dp)
            h = w
        }
        // Ukuran ikon dan huruf mengikuti sisi terpendek kotak
        val sisi = minOf(w, h, 240.dp)
        val penaAi = @Composable {
            FeatureTile(w, h, sisi, "Pena AI", isDarkTheme, PENA_TILE, onPenaAi) {
                Image(painterResource(R.drawable.ic_pena_ai_beranda), contentDescription = null, modifier = Modifier.height(sisi * 0.40f).aspectRatio(253f / 300f))
            }
        }
        val aktivitas = @Composable {
            FeatureTile(w, h, sisi, "+ Aktivitas", isDarkTheme, AKTIVITAS_TILE, onAktivitas) {
                Image(painterResource(R.drawable.ic_aktivitas_harian), contentDescription = null, modifier = Modifier.height(sisi * 0.40f).aspectRatio(168f / 208f))
            }
        }
        val epa = @Composable {
            FeatureTile(w, h, sisi, "e-PA", isDarkTheme, EPA_TILE, onEpa) {
                // Tinggi ruang ikon sama dengan kotak lain, supaya nama di bawahnya sejajar
                Box(Modifier.height(sisi * 0.40f), contentAlignment = Alignment.Center) {
                    Image(painterResource(if (isDarkTheme) R.drawable.ic_epa_gelap else R.drawable.ic_epa_terang), contentDescription = null, modifier = Modifier.width(sisi * 0.56f).aspectRatio(242f / 104f))
                }
            }
        }
        val pusaka = @Composable {
            FeatureTile(w, h, sisi, "Pusaka", isDarkTheme, PUSAKA_TILE, onPusaka) {
                Image(painterResource(R.drawable.logo_pusaka_beranda), contentDescription = null, modifier = Modifier.height(sisi * 0.40f).aspectRatio(173f / 218f))
            }
        }
        if (satuBaris) Row(horizontalArrangement = Arrangement.spacedBy(gap)) { penaAi(); aktivitas(); epa(); pusaka() }
        else Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) { penaAi(); aktivitas() }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) { epa(); pusaka() }
        }
    }
}

@Composable
private fun FeatureTile(
    width: Dp,
    height: Dp,
    size: Dp,
    label: String,
    isDarkTheme: Boolean,
    colors: TileColors,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .size(width, height)
            .bounceClick(scaleDown = 0.96f, shape = shape, onClick = onClick)
            .background(if (isDarkTheme) colors.bgDark else colors.bgLight, shape)
            .border(1.dp, if (isDarkTheme) colors.borderDark else colors.borderLight, shape),
        contentAlignment = Alignment.Center
    ) {
        // Ikon + label disusun sebagai satu kelompok yang diletakkan
        // tepat di tengah kotak: jarak atas dan bawah sama, garis tengah ikon & label segaris.
        // Ruang di bawah garis dasar huruf (descent) membuat kelompok tampak terlalu tinggi;
        // geser turun separuhnya supaya tinta ikon+label benar-benar di tengah.
        var descentPx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val density = androidx.compose.ui.platform.LocalDensity.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .offset(y = with(density) { (descentPx / 2f).toDp() }),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Gambar ikon sudah dipangkas pas ke bentuknya, jadi kelompok ikon+label benar-benar di tengah.
            icon()
            Spacer(Modifier.height(size * 0.08f))
            // Ukuran huruf mengikuti ukuran kotak (bukan setelan huruf HP), jadi label tidak terpotong.
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val labelSp = (size.value * 0.1f).coerceIn(11f, 20f) / fontScale
            // Bila tetap tidak muat (kotak sangat kecil), huruf dikecilkan sampai label utuh terlihat.
            var shrink by androidx.compose.runtime.remember(label, size) { androidx.compose.runtime.mutableFloatStateOf(1f) }
            Text(
                text = penaAiText(label, isDarkTheme),
                fontSize = (labelSp * shrink).sp,
                lineHeight = (labelSp * shrink * 1.2f).sp,
                onTextLayout = {
                    if (it.didOverflowWidth && shrink > 0.55f) shrink *= 0.92f
                    descentPx = it.size.height - it.lastBaseline
                },
                style = androidx.compose.ui.text.TextStyle(
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both
                    )
                ),
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF1F2A30),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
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
    val sempit = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 320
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
                    .padding(start = if (sempit) 12.dp else 18.dp, end = if (sempit) 6.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(if (sempit) 8.dp else 14.dp))
                val fs = androidx.compose.ui.platform.LocalDensity.current.fontScale
                var shrink by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
                Text(
                    "Menu lainnya",
                    // Huruf besar di HP kecil: dikecilkan secukupnya supaya tidak terpotong.
                    fontSize = (17f * (1.15f / fs).coerceAtMost(1f) * shrink).sp,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { if (it.didOverflowWidth && shrink > 0.55f) shrink *= 0.92f },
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
            Spacer(Modifier.width(if (sempit) 6.dp else 12.dp))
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
            .size(width = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 320) 40.dp else 52.dp, height = 36.dp)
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

internal val BerandaGap: Dp = 14.dp
