package com.penagaya.util

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Pembuat berkas contoh. Bentuknya meniru edaran yang lazim: sel gabungan, kolom dan baris tersembunyi, dan jenjang yang bercampur. */
internal object BerkasContoh {
    fun zip(vararg isi: Pair<String, String>): ByteArray = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> isi.forEach { (n, s) -> z.putNextEntry(ZipEntry(n)); z.write(s.toByteArray()); z.closeEntry() } } }.toByteArray()
    private fun x(s: String) = s.replace("&", "&amp;").replace("<", "&lt;")
    private fun kol(j: Int): String = if (j < 26) "${'A' + j}" else kol(j / 26 - 1) + ('A' + j % 26)
    /** Tulisan disimpan di sharedStrings, angka langsung; sel null tidak ditulis. */
    fun xlsx(vararg lembar: Triple<String, List<List<Any?>>, String>, sembunyi: Map<String, Pair<Set<Int>, Set<Int>>> = emptyMap(), takTampil: Set<String> = emptySet()): ByteArray {
        val kata = mutableListOf<String>(); val ns = "xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""
        val isi = lembar.mapIndexed { n, (nama, b, gabung) ->
            val (kolom, baris) = sembunyi[nama] ?: (emptySet<Int>() to emptySet())
            "xl/worksheets/sheet${n + 1}.xml" to "<?xml version=\"1.0\"?><worksheet $ns><cols>" + kolom.joinToString("") { "<col min=\"${it + 1}\" max=\"${it + 1}\" hidden=\"1\"/>" } + "</cols><sheetData>" + b.mapIndexed { i, r ->
                "<row r=\"${i + 1}\"${if (i in baris) " hidden=\"1\"" else ""}>" + r.mapIndexedNotNull { j, v -> if (v == null) null else if (v is Number) "<c r=\"${kol(j)}${i + 1}\"><v>$v</v></c>" else { kata += v.toString(); "<c r=\"${kol(j)}${i + 1}\" t=\"s\"><v>${kata.lastIndex}</v></c>" } }.joinToString("") + "</row>"
            }.joinToString("") + "</sheetData>" + (if (gabung.isEmpty()) "" else "<mergeCells>" + gabung.split(' ').joinToString("") { "<mergeCell ref=\"$it\"/>" } + "</mergeCells>") + "</worksheet>"
        }
        return zip("xl/workbook.xml" to "<workbook $ns><sheets>" + lembar.mapIndexed { n, l -> "<sheet name=\"${x(l.first)}\" sheetId=\"${n + 1}\"${if (l.first in takTampil) " state=\"hidden\"" else ""} r:id=\"rId${n + 1}\"/>" }.joinToString("") + "</sheets></workbook>",
            "xl/_rels/workbook.xml.rels" to "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" + lembar.indices.joinToString("") { "<Relationship Id=\"rId${it + 1}\" Target=\"worksheets/sheet${it + 1}.xml\"/>" } + "</Relationships>", *isi.toTypedArray(),
            "xl/sharedStrings.xml" to "<sst $ns>" + kata.joinToString("") { "<si><r><t xml:space=\"preserve\">${x(it.take(3))}</t></r><r><t xml:space=\"preserve\">${x(it.drop(3))}</t></r></si>" } + "</sst>")
    }
    private val JENJANG = listOf("Jenjang Satu", "Jenjang Dua", "Jenjang Tiga")
    val RHK = listOf("1.1" to "Tersusunnya rencana kerja tahunan dan bulanan contoh", "1.2" to "Terkumpulnya data dan bahan contoh", "1.3" to "Terlaksananya bimbingan kelompok contoh", "2.1" to "Terlaksananya konsultasi perorangan contoh", "2.2" to "Tersusunnya laporan pelaksanaan contoh", "3.1" to "Terlaksananya kerja sama lintas sektor contoh", "3.2" to "Terlaksananya publikasi kegiatan contoh di media sosial")
    val TARGET = listOf<Any>("RKT 1 RKO 28", 4, 135, 60, 12, "1 atau kondisional", 48)
    /** RHK-nya sama untuk semua jenjang dan selnya digabung; satuannya berbeda. Kolom C tersembunyi berisi tulisan yang keliru, kolom F tanpa judul berisi target. */
    fun edaran(target: Boolean = true): ByteArray {
        val b = mutableListOf<List<Any?>>(listOf("MATRIKS CONTOH"), emptyList(), listOf("NO", "RUANG LINGKUP", "INDIKATOR KUANTITAS", "NO", "RENCANA HASIL KERJA", null, "INDIKATOR\nKUANTITAS", "INDIKATOR WAKTU", "RENCANA AKSI", "PELAKSANA KEGIATAN", "SATUAN / OUTPUT", "JUMLAH"), listOf(null, null, "x", null, null, null, "REALISASI", null, "y", 8)); val g = mutableListOf<String>()
        RHK.forEachIndexed { i, (no, s) -> val awal = b.size + 1
            JENJANG.forEachIndexed { j, n -> b += listOf(if (j == 0 && i % 3 == 0) i / 3 + 1 else null, if (j == 0 && i % 3 == 0) "Lingkup ${i / 3 + 1}" else null, "Jumlah yang keliru dan tersembunyi", if (j == 0) no else null, if (j == 0) s.replace(" dan ", " \ndan ") else null, if (j == 0 && target) TARGET[i] else null, if (j == 0) "Jumlah ${s.substringAfter(' ')} yang dikerjakan" else null, "Ketepatan waktu pelaksanaan", "Aksi $n", n, if (i == 2) "Dokumen Laporan Bimbingan" else "Dokumen ${i + 1} $n") }
            if (i == 0) b += listOf(null, null, null, null, null, null, null, "Ketepatan waktu pelaksanaan", "Aksi kedua", JENJANG[0], "Dokumen Bulanan")
            g += listOf("D$awal:D${awal + 2}", "E$awal:E${awal + 2}")
        }
        return xlsx(Triple("URAIAN TUGAS", b, g.joinToString(" ")), Triple("MATRIK", listOf(listOf("NOMOR", "URAIAN", "ASPEK"), listOf(1, "Mengidentifikasi bahan rencana kerja", "Kuantitas")), ""), sembunyi = mapOf("URAIAN TUGAS" to (setOf(2) to setOf(3))))
    }
    /** RHK berbeda di tiap jenjang, nomornya nomor ruang lingkup yang berulang. */
    fun edaranLama(): ByteArray = xlsx(Triple("2025", listOf(listOf<Any?>("NO", "RENCANA HASIL KERJA", "PELAKSANA", "SATUAN")) + listOf("I", "II", "III").flatMapIndexed { j, t -> listOf(1 to "Tersusunnya materi contoh tingkat $t", 1 to "Tersusunnya materi contoh tingkat $t", 2 to "Terlaksananya bimbingan contoh tingkat $t").mapIndexed { n, (a, s) -> listOf<Any?>(a, s, JENJANG[j], "Dokumen ${"Naskah Slide Laporan".split(' ')[n]}") } } + listOf(listOf<Any?>(3, "Mengikuti pelatihan contoh bersama", "Semua jenjang", "Sertifikat")), ""))
    private const val W = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\""
    private fun p(s: String) = "<w:p><w:r><w:t>${x(s.take(4))}</w:t></w:r><w:del><w:r><w:delText>dihapus</w:delText></w:r></w:del><w:r><w:t xml:space=\"preserve\">${x(s.drop(4))}</w:t></w:r></w:p>"
    /** null: lanjutan sel di atasnya. */
    fun docx(tabel: List<List<String?>>?, luar: List<String> = emptyList()) = zip("word/document.xml" to "<w:document $W><w:body>" + luar.joinToString("") { p(it) } + (tabel?.let { t -> "<w:tbl>" + t.mapIndexed { i, r -> "<w:tr>" + r.mapIndexed { j, s -> "<w:tc><w:tcPr>${if (s == null) "<w:vMerge/>" else if (t.getOrNull(i + 1)?.getOrNull(j) == null && i + 1 < t.size) "<w:vMerge w:val=\"restart\"/>" else ""}</w:tcPr>${p(s ?: "")}</w:tc>" }.joinToString("") + "</w:tr>" }.joinToString("") + "</w:tbl>" }.orEmpty()) + "</w:body></w:document>")
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DaftarRhkTest {
    private fun baca(b: ByteArray) = BerkasTabel.baca(b.inputStream())

    @Test fun edaranBerjenjang() {
        val l = baca(BerkasContoh.edaran()); assertEquals(listOf("URAIAN TUGAS", "MATRIK"), l.map { it.nama }); assertNull("lembar tanpa kolom RHK", DaftarRhk.kenali(l[1]))
        val t = l[0]; val k = DaftarRhk.kenali(t)!!; assertTrue("kolom tersembunyi dibuang", t.baris.none { r -> r.any { "tersembunyi" in it } }); assertEquals("nomor RHK, bukan nomor ruang lingkup", 2, k.no); assertEquals(4, k.tebakan); assertNull(k.target)
        assertEquals(listOf("Jenjang Satu" to 7, "Jenjang Dua" to 7, "Jenjang Tiga" to 7), DaftarRhk.jenjang(t, k))
        val s = DaftarRhk.susun(t, k, "Jenjang Satu"); assertEquals(BerkasContoh.RHK, s.map { it.no to it.rhk })
        assertEquals("baris lanjutan tanpa RHK ikut di atasnya", listOf("Dokumen 1 Jenjang Satu", "Dokumen Bulanan"), s[0].satuan); assertEquals(listOf("Dokumen 1 Jenjang Dua"), DaftarRhk.susun(t, k, "Jenjang Dua")[0].satuan)
        assertTrue("target tidak ditebak", s.all { it.capaian.isEmpty() }); val r0 = DaftarRhk.rencana(s[1]); assertEquals("", r0.aspek("Kuantitas").target); assertEquals("satuan Dokumen 2 Jenjang Satu", r0.catatan); assertEquals("1.2", r0.asal)
        assertEquals(listOf("Jumlah data dan bahan contoh yang dikerjakan", SkpSusun.indikator(s[1].rhk)["Kualitas"], "Ketepatan waktu pelaksanaan"), SkpSusun.ASPEK.map { r0.aspek(it).indikator })
        val d = DaftarRhk.susun(t, k, "Jenjang Satu", tebakan = true).map { DaftarRhk.rencana(it) }
        assertEquals(listOf("", "4 Dokumen 2 Jenjang Satu", "135 Dokumen Laporan Bimbingan", "60 Dokumen 4 Jenjang Satu", "12 Dokumen 5 Jenjang Satu", "", "48 Dokumen 7 Jenjang Satu"), d.map { it.aspek("Kuantitas").target })
        assertEquals("RKT 1 RKO 28, satuan Dokumen 1 Jenjang Satu, Dokumen Bulanan", d[0].catatan); assertTrue("1 atau kondisional" in d[5].catatan)
        val simpan = SkpSusun.dariJson(SkpSusun.keJson(mapOf(2027 to d))).getValue(2027); assertEquals(d, simpan)
        assertNull("tanpa kolom target tambahan", baca(BerkasContoh.edaran(target = false))[0].let { DaftarRhk.kenali(it)!!.tebakan })
    }
    @Test fun edaranBedaJenjang() {
        val t = baca(BerkasContoh.edaranLama())[0]; val k = DaftarRhk.kenali(t)!!; assertEquals("yang untuk semua jenjang selalu ikut", listOf(3, 3, 3), DaftarRhk.jenjang(t, k).map { it.second })
        val s = DaftarRhk.susun(t, k, "Jenjang Dua"); assertEquals(listOf("1" to "Tersusunnya materi contoh tingkat II", "2" to "Terlaksananya bimbingan contoh tingkat II", "3" to "Mengikuti pelatihan contoh bersama"), s.map { it.no to it.rhk })
        assertEquals("RHK yang sama digabung", listOf("Dokumen Naskah", "Dokumen Slide"), s[0].satuan); assertEquals("6 Dokumen", DaftarRhk.rencana(s[0].copy(capaian = mapOf("Kuantitas" to "6"))).aspek("Kuantitas").target)
        assertEquals("tanpa jenjang: semuanya, dinomori ulang", (1..7).map { "$it" }, DaftarRhk.susun(t, k, null).map { it.no })
    }
    /** Bentuk SKP: satu RHK tiga baris aspek, dengan kolom RHK pimpinan di sebelahnya. */
    @Test fun wordBerkolomAspek() {
        val h = listOf<String?>("No", "RHK Pimpinan yang Diintervensi", "Rencana Hasil Kerja", "Aspek", "Indikator Kinerja Individu", "Target")
        fun r(no: String, s: String, t: List<String>) = listOf("Kuantitas", "Kualitas", "Waktu").mapIndexed { i, a -> listOf(if (i == 0) no else null, if (i == 0) "Meningkatnya kualitas layanan pimpinan" else null, if (i == 0) s else null, a, "Indikator $a untuk $no", t[i]) }
        val l = baca(BerkasContoh.docx(listOf(h) + r("1", "Tersusunnya laporan contoh", listOf("12 laporan", "100%", "12 bulan")) + r("2", "Terlaksananya rapat contoh", listOf("4", "95", "3")), listOf("Lampiran surat", "Daftar contoh")))
        val k = DaftarRhk.kenali(l[0])!!; assertEquals(2, k.rhk); val s = DaftarRhk.susun(l[0], k, null).map { DaftarRhk.rencana(it) }; assertEquals(listOf("Tersusunnya laporan contoh", "Terlaksananya rapat contoh"), s.map { it.rhk })
        assertEquals(listOf("12 laporan", "100%", "12 laporan".let { "" }), listOf(s[0].aspek("Kuantitas").target, s[0].aspek("Kualitas").target, "")); assertEquals("Indikator Waktu untuk 1", s[0].aspek("Waktu").indikator); assertEquals("12 bulan", s[0].aspek("Waktu").target)
        assertEquals(listOf("4", "95%", "3 bulan"), SkpSusun.ASPEK.map { s[1].aspek(it).target }); assertTrue(s[0].kurang.isEmpty())
    }
    @Test fun wordTanpaTabelDanKolomTakDikenal() {
        val l = baca(BerkasContoh.docx(null, listOf("DAFTAR RHK CONTOH", "1. Tersusunnya laporan contoh", "2. Terlaksananya rapat contoh"))); assertTrue(l.single().tulisan); assertEquals(listOf("1", "2"), DaftarRhk.dariTeks(l[0].baris.joinToString("\n") { it[0] }).map { it.no })
        val t = baca(BerkasContoh.xlsx(Triple("A", listOf(listOf<Any?>("Kode", "Kegiatan"), listOf<Any?>("a", "Tersusunnya laporan bulanan contoh"), listOf<Any?>("b", "Terlaksananya rapat koordinasi contoh")), "")))[0]
        assertNull(DaftarRhk.kenali(t)); assertEquals(listOf(1), DaftarRhk.pilihanKolom(t).map { it.first }); assertEquals(2, DaftarRhk.susun(t, DaftarRhk.tunjuk(t, 1), null).size)
    }
    @Test fun berkasDitolak() {
        fun pesan(b: ByteArray) = try { baca(b); "" } catch (e: BerkasTabel.Ditolak) { e.message!! }
        assertTrue("format lama" in pesan(byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 1, 2, 3, 4, 5))); assertTrue("hanya Excel" in pesan("%PDF-1.7 contoh".toByteArray())); assertTrue("hanya Excel" in pesan(BerkasContoh.zip("a.txt" to "x"))); assertTrue("tidak bisa dibaca" in pesan(BerkasContoh.zip("xl/workbook.xml" to "<rusak")))
        assertEquals("lembar tersembunyi tidak ditawarkan", listOf("A"), baca(BerkasContoh.xlsx(Triple("A", listOf(listOf<Any?>("x")), ""), Triple("B", listOf(listOf<Any?>("y")), ""), takTampil = setOf("B"))).map { it.nama })
    }

    @Test fun tulisan() {
        val s = "*DAFTAR RHK 2027*\n1. Tersusunnya rencana kerja tahunan\n2) Terlaksananya rapat\nkoordinasi internal\n\n3. *Tersusunnya data potensi wilayah*\n10. Terlaksananya 12 laporan binaan"
        val l = DaftarRhk.dariTeks(s); assertEquals(listOf("1" to "Tersusunnya rencana kerja tahunan", "2" to "Terlaksananya rapat koordinasi internal", "3" to "Tersusunnya data potensi wilayah", "10" to "Terlaksananya 12 laporan binaan"), l.map { it.no to it.rhk })
        assertEquals(2, l[1].potongan.size); assertEquals(listOf("1", "2", "2b", "3", "10"), DaftarRhk.pisahkan(l, "2").map { it.no })
        assertEquals("tanpa nomor: satu baris satu RHK", listOf("1" to "Tersusunnya laporan bulanan", "2" to "Terlaksananya rapat koordinasi"), DaftarRhk.dariTeks("Tersusunnya laporan\nbulanan\nTerlaksananya rapat koordinasi").map { it.no to it.rhk })
        assertEquals(listOf("1.1", "1.2", "2.1"), DaftarRhk.dariTeks("1.1 Tersusunnya rencana kerja\n1.2. Terkumpulnya data bahan\n2.1 Terlaksananya konsultasi").map { it.no }); assertEquals(listOf("1", "2"), DaftarRhk.dariTeks("1 Tersusunnya rencana kerja\n2 Terkumpulnya data bahan").map { it.no })
        assertEquals(2, DaftarRhk.dariTeks("- Tersusunnya rencana kerja\n- Terkumpulnya data bahan").size); assertTrue(DaftarRhk.dariTeks("halo\n\n12").isEmpty())
        val t = DaftarRhk.tabelDariTeks("No\tRencana Hasil Kerja\tTarget\n7\tTersusunnya laporan contoh\t12\n9\tTerlaksananya rapat contoh\t4")!!; assertEquals(listOf("7" to "12", "9" to "4"), DaftarRhk.susun(t, DaftarRhk.kenali(t)!!, null).map { it.no to it.capaian["Kuantitas"] }); assertNull(DaftarRhk.tabelDariTeks(s))
    }
    @Test fun memilihLewatNomor() {
        val l = (1..30).map { RhkDaftar("$it", "Tersusunnya laporan nomor $it") }
        val (ada, tidak) = DaftarRhk.nomor("1, 4, 7-10, 12 15 18 - 20; 23 dan 25, 28., 30", l); assertEquals(15, ada.size); assertTrue(tidak.isEmpty()); assertEquals("1, 4, 7-10, 12, 15, 18-20, 23, 25, 28, 30", DaftarRhk.ringkas(ada, l))
        assertEquals(listOf("31", "99"), DaftarRhk.nomor("2, 31, 99", l).second); assertEquals(setOf("3", "4", "5"), DaftarRhk.nomor("5 s.d. 3", l).first); assertTrue(DaftarRhk.nomor("", l).first.isEmpty()); assertEquals("1-30", DaftarRhk.ringkas(l.map { it.no }.toSet(), l))
        val b = listOf("1.1", "1.2", "1.3", "2.1", "2.2").map { RhkDaftar(it, "Tersusunnya laporan $it") }; assertEquals(setOf("1.2", "1.3", "2.1"), DaftarRhk.nomor("1.2-2.1", b).first); assertEquals(setOf("2.2"), DaftarRhk.nomor("2.2", b).first)
        val x = DaftarRhk.Simpanan("edaran.xlsx", listOf(RhkDaftar("1.1", "Tersusunnya laporan", mapOf("Kuantitas" to "Jumlah"), mapOf("Kuantitas" to "4"), listOf("Dokumen"), listOf("Tersusunnya", "laporan")))); assertEquals(mapOf(2027 to x), DaftarRhk.dariJson(DaftarRhk.keJson(mapOf(2027 to x)))); assertTrue(DaftarRhk.dariJson("rusak").isEmpty())
    }
}
