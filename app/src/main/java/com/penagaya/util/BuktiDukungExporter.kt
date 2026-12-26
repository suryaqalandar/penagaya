package com.penagaya.util

import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.element.Image
import com.itextpdf.layout.properties.UnitValue
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.VerticalAlignment
import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine
import com.itextpdf.layout.borders.Border
import com.itextpdf.layout.borders.SolidBorder
import com.itextpdf.layout.element.Div
import com.itextpdf.layout.element.LineSeparator
import com.itextpdf.layout.properties.HorizontalAlignment
import java.io.OutputStream
import java.io.IOException
import com.itextpdf.io.font.constants.StandardFonts
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.kernel.colors.DeviceGray
import android.util.Log
import android.net.Uri
import android.content.Context
import java.io.ByteArrayOutputStream

object BuktiDukungExporter {

    /**
     * Foto Bukti Dukung: sama dengan e-PA (arah diluruskan, foto kecil tidak diperbesar, ukuran diperkecil
     * bertahap), dengan batas 200 KB agar tetap tajam di dokumen. Bila gagal, foto asli dipakai.
     */
    private fun compressImage(imageBytes: ByteArray): ByteArray {
        if (imageBytes.size <= MAX_PHOTO_BYTES && !needsRotation(imageBytes)) return imageBytes
        return runCatching { EpaPhotoCompressor.encode(imageBytes, MAX_PHOTO_BYTES) }.getOrNull() ?: imageBytes
    }

    private const val MAX_PHOTO_BYTES = 200 * 1024

    private fun needsRotation(bytes: ByteArray): Boolean = runCatching {
        androidx.exifinterface.media.ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(
            androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
            androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL
        ) !in listOf(androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL, androidx.exifinterface.media.ExifInterface.ORIENTATION_UNDEFINED)
    }.getOrDefault(false)

    /** Isian satu laporan Bukti Dukung. */
    data class Data(
        val judul: String, val subjudul: String,
        val nama: String, val nip: String, val jabatan: String, val pangkat: String,
        val sasaran: String, val alamat: String, val hariTanggal: String, val waktu: String,
        val materi: String, val keterangan: String, val tanggal: String
    )

    /**
     * Jabatan atasan di tanda tangan: persis seperti di Profil. Bila kosong atau hanya "Kepala KUA" tanpa nama tempat,
     * dilengkapi lokasi penugasan. Sebutan resminya "KUA [lokasi]", tanpa "Kec."/"Kecamatan".
     */
    internal fun jabatanAtasan(jabatan: String, lokasi: String): String {
        val j = jabatan.trim().ifEmpty { "Kepala KUA" }
        if (!Regex("""(?i)^(?:pl[th]\.?\s*)?kepala\s+kua$""").matches(j)) return j
        val tempat = lokasi.trim().replace(Regex("""(?i)^kec(?:amatan\b|\.)\s*"""), "")
        return if (tempat.isEmpty()) j else "$j $tempat"
    }

    /** Jabatan pegawai di tanda tangan mengikuti Profil (penyuluh, guru, dan lainnya); bila kosong, dari formulir. */
    internal fun jabatanPegawai(profil: String, formulir: String): String = profil.trim().ifEmpty { formulir.trim() }

    /** Buat PDF Bukti Dukung. Bila isinya sedikit melebihi satu halaman, huruf dan foto dirapatkan dulu agar pas. */
    fun export(
        context: Context, data: Data, profile: com.penagaya.data.database.entity.UserProfile?, imageUri: Uri?,
        ttdAtasan: Boolean, ttdPegawai: Boolean, outputStream: OutputStream
    ) {
        try {
            val foto = imageUri?.let { uri ->
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                    .onFailure { Log.w("BuktiDukungExporter", "Foto gagal dibaca: ${it.message}") }.getOrNull()
                    ?.takeIf { it.isNotEmpty() }?.let { compressImage(it) }
            }
            fun ttd(pakai: Boolean, nama: String) = if (pakai) java.io.File(context.filesDir, nama).takeIf { it.exists() }?.readBytes()?.let(WordExporter::trimSignature) else null
            val atasan = ttd(ttdAtasan, "signature_atasan.png")
            val pegawai = ttd(ttdPegawai, "signature_pegawai.png")
            var hasil: ByteArray? = null
            for (skala in listOf(1f, 0.94f, 0.88f)) {
                val (bytes, halaman) = render(data, profile, foto, atasan, pegawai, skala)
                if (hasil == null || halaman == 1) hasil = bytes
                if (halaman == 1) break
            }
            outputStream.write(hasil!!)
            outputStream.flush()
        } catch (e: Exception) {
            Log.e("BuktiDukungExporter", "Error creating Bukti Dukung PDF: ${e.message}", e)
            throw IOException("Gagal ekspor Bukti Dukung PDF: ${e.message}", e)
        }
    }

    private fun render(
        data: Data, profile: com.penagaya.data.database.entity.UserProfile?, foto: ByteArray?,
        ttdAtasan: ByteArray?, ttdPegawai: ByteArray?, skala: Float
    ): Pair<ByteArray, Int> {
        val out = ByteArrayOutputStream()
        val pdf = PdfDocument(PdfWriter(out).apply { setCompressionLevel(9) })
        val document = Document(pdf, PageSize.A4)
        document.setMargins(32f, 32f, 32f, 32f)
        val bold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD)
        val normal = PdfFontFactory.createFont(StandardFonts.HELVETICA)
        val garis = SolidBorder(DeviceGray(0.72f), 0.6f)
        fun teks(isi: String, ukuran: Float = 9f, tebal: Boolean = false, rata: TextAlignment = TextAlignment.LEFT) =
            Paragraph(isi).setFont(if (tebal) bold else normal).setFontSize(ukuran * skala).setTextAlignment(rata)
                .setMargin(0f).setMultipliedLeading(1.25f)

        document.add(teks(data.judul, 11f, tebal = true, rata = TextAlignment.CENTER))
        if (data.subjudul.isNotEmpty()) document.add(teks(data.subjudul, 10f, tebal = true, rata = TextAlignment.CENTER).setMarginTop(3f))
        document.add(LineSeparator(SolidLine(1f)).setMarginTop(10f).setMarginBottom(12f))

        // Kiri: data kegiatan. Kanan: foto.
        val utama = Table(UnitValue.createPercentArray(floatArrayOf(54f, 46f))).useAllAvailableWidth()
        val kiri = Cell().setBorder(Border.NO_BORDER).setPadding(0f).setPaddingRight(8f)
        kiri.add(teks("PELAKSANAAN KEGIATAN", 9.5f, tebal = true).setMarginBottom(6f))
        val tabel = Table(UnitValue.createPercentArray(floatArrayOf(36f, 64f))).useAllAvailableWidth().setFixedLayout()
        fun baris(label: String, isi: String) {
            tabel.addCell(Cell().add(teks(label, tebal = true)).setBorder(garis).setPadding(5f * skala).setPaddingLeft(7f).setPaddingRight(3f).setBackgroundColor(DeviceGray(0.955f)))
            tabel.addCell(Cell().add(teks(isi)).setBorder(garis).setPadding(5f * skala).setPaddingLeft(7f).setPaddingRight(6f))
        }
        baris("Nama", data.nama)
        baris("NIP", data.nip)
        baris("Jabatan", data.jabatan)
        baris("Pangkat/Golongan", data.pangkat)
        baris("Sasaran/Binaan", data.sasaran)
        baris("Alamat", data.alamat)
        baris("Hari/Tanggal", data.hariTanggal)
        baris("Waktu", data.waktu)
        baris("Materi/Tema", data.materi)
        baris("Keterangan", data.keterangan)
        kiri.add(tabel)
        utama.addCell(kiri)

        val kanan = Cell().setBorder(Border.NO_BORDER).setPadding(0f).setPaddingLeft(8f)
        kanan.add(teks("DOKUMENTASI KEGIATAN", 9.5f, tebal = true, rata = TextAlignment.CENTER).setMarginBottom(6f))
        val gambar = foto?.let { b -> runCatching { Image(ImageDataFactory.create(b)) }.getOrNull() }
        if (gambar != null) {
            val lebar = (PageSize.A4.width - 64f) * 0.46f - 10f
            gambar.scaleToFit(lebar, 300f * skala)
            gambar.setHorizontalAlignment(HorizontalAlignment.CENTER)
            gambar.setBorder(garis)
            kanan.add(gambar)
        } else {
            kanan.add(teks("[Foto Kegiatan]", rata = TextAlignment.CENTER).setPadding(60f).setBorder(garis))
        }
        utama.addCell(kanan)
        document.add(utama)

        // Tanda tangan: ruangnya sama tinggi kiri dan kanan, jadi kedua nama selalu sejajar
        val lokasi = profile?.lokasi.orEmpty().trim()
        fun kolom(baris1: String, baris2: String, ttd: ByteArray?, nama: String, nip: String) = Cell().setBorder(Border.NO_BORDER).apply {
            add(teks(baris1, rata = TextAlignment.CENTER))
            add(teks(baris2, rata = TextAlignment.CENTER))
            val ruang = Div().setHeight(RUANG_TTD * skala).setVerticalAlignment(VerticalAlignment.MIDDLE)
            ttd?.let { b -> runCatching { Image(ImageDataFactory.create(b)) }.getOrNull() }?.let { img ->
                img.scaleToFit(ImporTandaTangan.MAKS_LEBAR_PT, (RUANG_TTD - 6f) * skala)
                img.setHorizontalAlignment(HorizontalAlignment.CENTER)
                ruang.add(img)
            }
            add(ruang)
            add(teks(nama, tebal = true, rata = TextAlignment.CENTER))
            add(teks("NIP. $nip", rata = TextAlignment.CENTER))
        }
        val tandaTangan = Table(UnitValue.createPercentArray(floatArrayOf(50f, 50f))).useAllAvailableWidth()
            .setMarginTop(26f * skala).setKeepTogether(true)
        tandaTangan.addCell(kolom("Mengetahui Atasan Langsung,", jabatanAtasan(profile?.pejabatKuaJabatan.orEmpty(), lokasi), ttdAtasan,
            profile?.pejabatKuaName.orEmpty(), profile?.pejabatKuaNip.orEmpty()))
        tandaTangan.addCell(kolom(listOf(lokasi, data.tanggal).filter { it.isNotBlank() }.joinToString(", "), jabatanPegawai(profile?.jabatanPegawai.orEmpty(), data.jabatan), ttdPegawai,
            profile?.penyuluhName.orEmpty().ifBlank { data.nama }, profile?.penyuluhNip.orEmpty().ifBlank { data.nip }))
        document.add(tandaTangan)

        val halaman = pdf.numberOfPages
        document.close()
        return out.toByteArray() to halaman
    }

    private const val RUANG_TTD = 62f
}
