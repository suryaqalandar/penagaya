package com.penagaya.util

import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.BasicStroke
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Calendar
import java.util.zip.ZipInputStream
import javax.imageio.ImageIO
import javax.xml.parsers.DocumentBuilderFactory

/** Ekspor Word tanpa Apache POI: berkas harus utuh, XML sah, dan berisi semua data laporan. */
class WordExporterTest {

    private fun sig(): File {
        val img = BufferedImage(600, 220, BufferedImage.TYPE_INT_ARGB)
        img.createGraphics().apply {
            color = Color(0, 0, 128); stroke = BasicStroke(5f)
            drawPolyline(intArrayOf(20, 80, 140, 220, 280), intArrayOf(100, 40, 110, 30, 90), 5); dispose()
        }
        return File.createTempFile("ttd", ".png").also { ImageIO.write(img, "png", it) }
    }

    private fun date(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { set(y, m - 1, d, 9, 0, 0) }.timeInMillis

    @Test fun eksporWordUtuh() {
        val profile = UserProfile(name = "Surya Qalandar", nip = "199001012020121001", position = "Penyuluh Agama Islam", rank = "Penata Muda", group = "III/a")
        val activities = listOf(
            Activity(activityName = "Bimbingan Perkawinan & Penyuluhan <KUA>", workDescription = "Memberi materi \"5 Pilar\" kepada 20 catin", date = date(2026, 12, 1)),
            Activity(activityName = "Rutinan ngaji Lapas", workDescription = "Satu Ayat, Satu Kebiasaan\u0001", date = date(2026, 12, 14))
        )
        val panjang = (3..22).map { i ->
            Activity(activityName = "Bimbingan Majelis Taklim Jama'ah Yasin Putri RT. 019-020 Ngares",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi Kajian Kitab Tafsir Yasin Syaikh Hamami dan Moderasi Beragama kepada Majelis Taklim Jama'ah Yasin Putri RT. 019-020 Ngares secara tatap muka.",
                date = date(2026, 12, i % 28 + 1))
        }
        val out = File("build/screenshots").apply { mkdirs() }.resolve("laporan-kerja-baru.docx")
        out.outputStream().use {
            WordExporter.createWordDocToStream(
                userProfile = profile, activities = activities + panjang,
                printedOnText = "Dicetak pada: Senin, 14 Desember 2026",
                pejabatKuaName = "H. Ahmad", pejabatKuaNip = "197001011990031001", pejabatKuaJabatan = "Kepala KUA",
                lokasi = "Trenggalek", tanggal = "14 Desember 2026",
                penyuluhName = "Surya Qalandar", penyuluhNip = "199001012020121001", jabatanPegawai = "Penyuluh Agama Islam",
                atasanSignatureFile = sig(), pegawaiSignatureFile = sig(), outputStream = it
            )
        }

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(out.inputStream()).use { z ->
            while (true) { val e = z.nextEntry ?: break; entries[e.name] = z.readBytes() }
        }
        assertTrue(entries.keys.containsAll(listOf("[Content_Types].xml", "_rels/.rels", "word/document.xml",
            "word/_rels/document.xml.rels", "word/styles.xml", "word/media/image1.png", "word/media/image2.png")))
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        entries.filterKeys { it.endsWith(".xml") || it.endsWith(".rels") }.forEach { (name, bytes) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes)) // gagal bila XML tidak sah
            assertTrue(name, bytes.isNotEmpty())
        }
        val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(entries["word/document.xml"]!!))
        val texts = doc.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main", "t")
        val all = (0 until texts.length).joinToString("|") { texts.item(it).textContent }
        listOf("Laporan Kerja", "Surya Qalandar", "Golongan/Ruang", "III/a", "No.", "Tanggal",
            "Bimbingan Perkawinan & Penyuluhan <KUA>", "Memberi materi \"5 Pilar\" kepada 20 catin",
            "Satu Ayat, Satu Kebiasaan", "01/12/2026", "14/12/2026", "Mengetahui,", "Trenggalek, 14 Desember 2026",
            "NIP. 197001011990031001", "NIP. 199001012020121001").forEach { assertTrue("hilang: $it", all.contains(it)) }
        assertEquals(3, doc.getElementsByTagNameNS("http://schemas.openxmlformats.org/wordprocessingml/2006/main", "tbl").length)
    }
}
