package com.penagaya.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

/** Warna kartu di daftar Catatan; tetap sama untuk satu catatan. */
internal object WarnaCatatan {
    val TERANG = listOf(0xFFE3F2FD, 0xFFF3E5F5, 0xFFE8F5E9, 0xFFFFF3E0, 0xFFFCE4EC, 0xFFE0F2F1, 0xFFFFF9C4, 0xFFEDE7F6, 0xFFE1BEE7, 0xFFBBDEFB, 0xFFC8E6C9, 0xFFFFE0B2).map { Color(it) }
    // Jingga dan kuningnya cukup tua supaya tulisan putih di atasnya terbaca
    val GELAP = listOf(0xFF1A237E, 0xFF4A148C, 0xFF1B5E20, 0xFFA33A00, 0xFF880E4F, 0xFF004D40, 0xFF8F5200, 0xFF311B92, 0xFF6A1B9A, 0xFF0D47A1, 0xFF1B5E20, 0xFFBF360C).map { Color(it) }
    fun kartu(id: Long, gelap: Boolean) = (if (gelap) GELAP else TERANG).let { it[(id % it.size).toInt()] }

    /** Pilihan Warna Teks di penyunting, selain warna bawaan. */
    val PILIHAN = listOf("#2196F3", "#F44336", "#4CAF50", "#FFEB3B", "#FF9800", "#9C27B0", "#00BCD4", "#E91E63")

    /** Latar penyunting: warna tengah gradasinya. */
    fun halaman(gelap: Boolean) = if (gelap) Color(0xFF0B1120) else Color(0xFFF7F5F0)

    fun kontras(a: Color, b: Color): Float { val x = a.luminance(); val y = b.luminance(); return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f) }

    /**
     * Warna judul yang dipilih pengguna, dituakan atau dimudakan secukupnya supaya terbaca di atas [latar]. Coraknya tetap;
     * hanya kuning yang digeser ke cokelat emas, karena kuning yang dituakan menjadi hijau lumut. Warna yang tersimpan tidak diubah.
     */
    fun judul(warna: Color, latar: Color): Color {
        if (kontras(warna, latar) >= CUKUP) return warna
        val gelapkan = kontras(Color.Black, latar) > kontras(Color.White, latar)
        val h = FloatArray(3); ColorUtils.colorToHSL(warna.toArgb(), h)
        if (gelapkan && h[0] in 42f..66f) h[0] = 40f
        while (h[2] in 0.02f..0.98f) {
            h[2] += if (gelapkan) -0.02f else 0.02f
            Color(ColorUtils.HSLToColor(h)).let { if (kontras(it, latar) >= CUKUP) return it }
        }
        return if (gelapkan) Color.Black else Color.White
    }
    private const val CUKUP = 4.6f
}
