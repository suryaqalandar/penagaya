package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.data.database.entity.Note
import com.penagaya.util.NoteExporter
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/** Pratinjau halaman PDF ekspor catatan (teks Arab + terjemah) sebagai gambar. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h900dp-notnight-xxhdpi", application = PenagayaApplication::class)
class NotePdfScreenshotTest {
    @Test fun pdfCatatanArab() {
        val content = """
Islam memandang aktivitas makan dan minum bukan sekadar cara memuaskan kebutuhan biologis, melainkan sarana untuk merawat diri agar dapat beribadah kepada Allah Subhanahu wa Taala. Imam al-Ghazali menjelaskan bahwa memelihara kesehatan tubuh dengan makanan yang halal merupakan bagian dari agama.

Sebelum menyantap hidangan, dianjurkan untuk mencuci tangan guna mencari keberkahan. Ketika hendak mulai makan, seseorang disunnahkan untuk menyebut nama Allah dengan mengucapkan basmalah.

بركة الطعام الوضوء قبله والوضوء بعده
(البيان في مذهب الإمام الشافعي — العمراني، ج ٩، ص ٤٩١)

Artinya: Berkah makanan itu didapat dengan berwudu sebelumnya dan berwudu sesudahnya.

«إِذَا أَكَلَ أَحَدُكُمْ طَعَامًا فَلْيَقُلْ: بِسْمِ اللَّهِ، فَإِنْ نَسِيَ فِي أَوَّلِهِ فَلْيَقُلْ: بِسْمِ اللَّهِ فِي أَوَّلِهِ وَآخِرِهِ»
(سنن الترمذي - ت بشار — الترمذي، ج ٣، ص ٤٣٤)

Artinya: Jika salah seorang di antara kalian memakan makanan, maka hendaknya ia membaca bismillah. Jika ia lupa pada permulaannya, maka hendaknya ia membaca bismillah fi awwalihi wa akhirihi.

Saat proses makan berlangsung, terdapat beberapa ketentuan akhlak yang perlu dijaga agar tidak melampaui batas. Seseorang dilarang mengambil makanan dari bagian tengah piring.

يَا غُلاَمُ، سَمِّ اللَّهَ، وَكُلْ بِيَمِينِكَ، وَكُلْ مِمَّا يَلِيكَ
(صحيح البخاري - ط السلطانية — البخاري، ج ٧، ص ٦٨)

Artinya: Wahai anak muda, sebutlah nama Allah, makanlah dengan tangan kananmu, dan makanlah dari apa yang berada di dekatmu.
        """.trimIndent()
        val note = Note(title = "Adab Makan dan Minum dalam Islam", content = content, iconName = "note", color = "")
        val out = File("build/screenshots/pdf").apply { mkdirs() }
        val pages = mutableListOf<Bitmap>()
        val scale = 2f
        NoteExporter.pageCanvasOverride = { _ ->
            val bmp = Bitmap.createBitmap((595 * scale).toInt(), (842 * scale).toInt(), Bitmap.Config.ARGB_8888)
            pages += bmp
            Canvas(bmp).apply { drawColor(Color.WHITE); scale(scale, scale) }
        }
        try {
            NoteExporter.createNotePdfToStream(note, null, ByteArrayOutputStream())
        } finally {
            NoteExporter.pageCanvasOverride = null
        }
        pages.forEachIndexed { i, b ->
            File(out, "catatan-arab-hal${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertTrue(pages.isNotEmpty())
    }
}
