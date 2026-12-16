package com.penagaya.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.penagaya.R

/**
 * Huruf Penagaya (lisensi SIL OFL, lihat docs/licenses):
 * - [ui] Inter: menu, tombol, formulir, dan semua tulisan antarmuka;
 * - [reading] Source Serif 4: bacaan panjang (jawaban Pena AI dan isi Catatan).
 * Teks Arab tetap memakai Amiri (lihat ArabicText). Dokumen Word/PDF dan tulisan di foto tidak memakai ini.
 *
 * Berkasnya satu font variabel per keluarga, hanya berisi huruf Latin dan transliterasi (ā ḥ ṣ ʿ ʾ) agar kecil.
 */
object AppFonts {
    @OptIn(ExperimentalTextApi::class)
    private fun family(res: Int, vararg weights: FontWeight) = FontFamily(weights.map { w ->
        Font(res, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
    })

    val ui = family(R.font.inter, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)
    val reading = family(R.font.source_serif, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
}

// Inter sedikit lebih lebar dari huruf bawaan HP, jadi jarak hurufnya dibuat rapat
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
