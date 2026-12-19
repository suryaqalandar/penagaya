package com.penagaya.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.penagaya.R

/**
 * Huruf Penagaya (lisensi SIL OFL, lihat docs/licenses):
 * - [ui] Open Sans: menu, tombol, formulir, dan semua tulisan antarmuka;
 * - [reading] Source Serif 4: bacaan panjang (jawaban Pena AI dan isi Catatan).
 * Teks Arab tetap memakai Amiri (lihat ArabicText). Dokumen Word/PDF dan tulisan di foto tidak memakai ini.
 *
 * Berkasnya satu font variabel per keluarga, hanya berisi huruf Latin dan transliterasi (ā ḥ ṣ ʿ ʾ) agar kecil.
 * Open Sans aslinya tidak punya huruf bertitik bawah (ḥ ṣ ḍ ṭ ẓ) dan ʿ ʾ; huruf itu disusun dari huruf dasar + titik bawah
 * Open Sans sendiri, dan ʿ ʾ memakai tanda kutip tunggal, agar nama ulama tidak tercampur huruf bawaan HP.
 */
object AppFonts {
    @OptIn(ExperimentalTextApi::class)
    private fun family(res: Int, vararg weights: Pair<FontWeight, Int>) = FontFamily(weights.map { (w, thickness) ->
        Font(res, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(thickness)))
    })

    /**
     * Antarmuka hanya memakai tiga ketebalan Open Sans: Regular (400), Medium (500), dan Semi-Bold (600). Permintaan tebal
     * (Bold ke atas) ditampilkan semi-bold, permintaan tipis (Light ke bawah) ditampilkan regular. Judul tetap menonjol dari tulisan biasa tanpa terasa berat. Diatur di sini agar berlaku di semua layar.
     * Layar fitur web (*WebScreen) paling tebal memakai SemiBold, jadi tampil medium (500).
     */
    val ui = family(
        R.font.open_sans,
        FontWeight.Thin to 400, FontWeight.ExtraLight to 400, FontWeight.Light to 400,
        FontWeight.Normal to 400, FontWeight.Medium to 500, FontWeight.SemiBold to 600,
        FontWeight.Bold to 600, FontWeight.ExtraBold to 600, FontWeight.Black to 600
    )
    val reading = family(R.font.source_serif, FontWeight.Normal to 400, FontWeight.Medium to 500, FontWeight.SemiBold to 600, FontWeight.Bold to 700)
}

// Jarak huruf memakai kerning bawaan Open Sans, tanpa tambahan dari gaya Material
private fun TextStyle.inter() = copy(fontFamily = AppFonts.ui, letterSpacing = 0.sp)

val Typography = Typography().run {
    copy(
        displayLarge = displayLarge.inter(), displayMedium = displayMedium.inter(), displaySmall = displaySmall.inter(),
        headlineLarge = headlineLarge.inter(), headlineMedium = headlineMedium.inter(), headlineSmall = headlineSmall.inter(),
        titleLarge = titleLarge.inter(), titleMedium = titleMedium.inter(), titleSmall = titleSmall.inter(),
        
        // Gaya bawaan semua teks tanpa gaya khusus. Sengaja tidak mewarisi bodyLarge Material: pengaturan tinggi barisnya
        // berbeda dan membuat baris terakhir di sel sempit (tanggal Hijriah di kalender) terpotong.
        bodyLarge = TextStyle(fontFamily = AppFonts.ui, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.inter(), bodySmall = bodySmall.inter(),
        labelLarge = labelLarge.inter(), labelMedium = labelMedium.inter(), labelSmall = labelSmall.inter()
    )
}

/**
 * Angka atau huruf di dalam lingkaran kecil (nomor langkah, peringkat): tinggi baris disamakan dengan ukuran huruf dan
 * diletakkan di tengah, tanpa ruang tambahan font, agar tepat di tengah lingkaran. Tinggi baris bawaan (24sp) membuat
 * angka Open Sans turun ke bawah.
 */
fun circleLabel(size: TextUnit) = TextStyle(
    fontFamily = AppFonts.ui, fontSize = size, lineHeight = size, letterSpacing = 0.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)
