package com.penagaya

import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.WarnaCatatan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = PenagayaApplication::class)
class WarnaCatatanTest {
    /** Setiap pilihan warna di setiap kartu, terang dan gelap, dan di penyuntingnya. */
    @Test fun judulSelaluTerbaca() {
        val latar = WarnaCatatan.TERANG + WarnaCatatan.GELAP + WarnaCatatan.halaman(false) + WarnaCatatan.halaman(true)
        (WarnaCatatan.PILIHAN + "#FFF9C4" + "#FFFFFF" + "#000000").forEach { h ->
            val w = Color(android.graphics.Color.parseColor(h))
            latar.forEach { l -> assertTrue("$h di atas $l", WarnaCatatan.kontras(WarnaCatatan.judul(w, l), l) >= 4.5f) }
        }
    }
    @Test fun yangSudahTerbacaTidakDiubah() { val biruTua = Color(0xFF0D47A1); assertEquals(biruTua, WarnaCatatan.judul(biruTua, WarnaCatatan.TERANG[0])) }
}
