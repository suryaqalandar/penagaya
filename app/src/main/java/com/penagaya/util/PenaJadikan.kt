package com.penagaya.util

import android.content.Context

/**
 * Mengubah naskah yang sudah ada menjadi kultum, poin ceramah, atau uraian aktivitas tanpa mencari sumber baru.
 * Ayat dan nukilan disalin aplikasi dari naskah asal: AI hanya menaruh penandanya, jadi teks Arab, rujukan, dan terjemahnya tidak bisa berubah.
 */
internal object PenaJadikan {
    enum class Bentuk(val judul: String, val ket: String, val pesan: String) {
        KULTUM("Kultum 7 Menit", "Satu ayat, satu nukilan, satu ajakan", "Jadikan kultum 7 menit"),
        POIN("Poin Ceramah", "Garis besar untuk dibawa berbicara", "Jadikan poin ceramah"),
        URAIAN("Uraian Aktivitas", "Untuk laporan kegiatan Anda", "Jadikan uraian aktivitas")
    }

    private val MINTA = Regex("""(?i)^(?:tolong |mohon |coba )?(?:jadikan|ubah|ringkas)(?: (?:khutbah|kultum|ceramah|materi|naskah))?(?: (?:ini|itu|tadi|di atas))?(?: (?:menjadi|jadi|ke|dalam bentuk))? (kultum(?: 7 menit| tujuh menit| singkat)?|poin(?:-poin)?(?: ceramah)?|uraian (?:aktivitas|kegiatan))[.!]?$""")
    fun diminta(pesan: String): Bentuk? = MINTA.find(pesan.trim().replace(Regex("""\s+"""), " "))?.groupValues?.get(1)?.lowercase()?.let { if (it.startsWith("kultum")) Bentuk.KULTUM else if (it.startsWith("poin")) Bentuk.POIN else Bentuk.URAIAN }

    /** Naskah yang bisa diubah bentuknya: naskah lisan, atau tulisan yang cukup panjang. */
    fun layak(teks: String) = com.penagaya.ui.isPulpitText(teks) || PenaAi.withoutSources(teks).length >= 1200
    fun asal(thread: List<PenaAi.Message>): String? = thread.lastOrNull { it.role == "model" && layak(it.text) }?.text

    // ---------- Dalil dari naskah asal ----------

    /** [isi]: teks Arab, rujukan, dan terjemah persis seperti di naskah. [pengantar]: kalimat yang menyebut siapa yang berkata. */
    class Blok(val no: Int, val pengantar: String, val isi: String, val rujukan: String, val terjemah: String, val ayat: Boolean, val dari: Int, val sampai: Int) { val utuh get() = if (pengantar.isEmpty()) isi else "$pengantar\n\n$isi" }

    fun blok(badan: String): List<Blok> {
        val b = PenaRevisi.baris(badan); val asal = badan.lines(); val out = mutableListOf<Blok>(); var i = 0
        while (i < b.size) {
            if (b[i].jenis != PenaRevisi.Jenis.ARAB) { i++; continue }
            var j = i; while (j + 1 < b.size && b[j + 1].jenis == PenaRevisi.Jenis.ARAB) j++
            while (j + 1 < b.size && b[j + 1].jenis.let { it == PenaRevisi.Jenis.RUJUKAN || it == PenaRevisi.Jenis.TERJEMAH }) j++
            val g = b.subList(i, j + 1); val terjemah = g.filter { it.jenis == PenaRevisi.Jenis.TERJEMAH }.joinToString(" ") { it.teks }
            // Rukun khutbah berbahasa Arab tidak berterjemah dan bukan dalil naskah
            if (terjemah.isNotEmpty()) {
                val antar = b.getOrNull(i - 1)?.takeIf { it.jenis == PenaRevisi.Jenis.ISI && it.teks.endsWith(":") }
                val ruj = g.filter { it.jenis == PenaRevisi.Jenis.RUJUKAN }.joinToString(" ") { it.teks }
                out += Blok(out.size + 1, antar?.teks.orEmpty(), asal.subList(g.first().letak, g.last().letak + 1).joinToString("\n").trim('\n'), ruj, terjemah, g.any { PenaPeriksa.rujukanAyat(it.teks) != null }, (antar ?: g.first()).letak, g.last().letak)
            }
            i = j + 1
        }
        return out
    }

    /** Naskah untuk dibaca AI: dalil diganti penandanya, rukun berbahasa Arab dihilangkan. */
    internal fun kerangka(badan: String, blok: List<Blok>): String {
        val arab = PenaRevisi.baris(badan).filter { it.jenis == PenaRevisi.Jenis.ARAB }.map { it.letak }.toSet()
        return badan.lines().mapIndexedNotNull { i, l -> blok.firstOrNull { i in it.dari..it.sampai }?.let { b -> if (i == b.dari) "{{BLOK ${b.no}}}" else null } ?: if (blok.any { i in it.dari..it.sampai } || i in arab) null else l }
            .joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    // ---------- Menyusun hasil ----------

    private val TANDA = Regex("""\{\{\s*BLOK\s*(\d+)\s*\}\}""")
    private val ARAB = Regex("""[\u0600-\u06FF\uFD3E\uFD3F][\u0600-\u06FF\uFD3E\uFD3F\s\p{P}]*""")
    private val SUMBER = Regex("""(?i)\bQ\.?\s?S\.?\s|\bHR\.|\bjuz\s+\d|\bhlm\.|https?://|\[[KTHP]\d+\]""")
    const val SALAM = "Assalamu'alaikum warahmatullahi wabarakatuh."
    const val TUTUP = "Wassalamu'alaikum warahmatullahi wabarakatuh."

    /** Kalimat yang menyebut ayat, hadis, kitab, atau tokoh yang tidak ada di naskah asal dibuang. */
    private fun aman(kalimat: String, badan: String, kunci: Set<String>): Boolean {
        if (PenaAiPiss.bannedLatin(kalimat)) return false
        val asal = badan.lowercase()
        return SUMBER.findAll(kalimat).all { m -> if (m.value.trim().lowercase().startsWith("q")) PenaPeriksa.rujukanAyat(kalimat.substring(m.range.first))?.key in kunci else m.value.lowercase() in asal } &&
            Regex("""(?:Imam|Syekh|Syaikh|Habib|KH\.?|Kiai|Ibnu|Abu) (?:an-|ar-|as-|asy-|at-|ath-|az-|al-|Al-)?\p{Lu}[\p{L}'’]+""").findAll(kalimat).all { it.value.substringAfterLast(' ').lowercase() in asal }
    }
    private fun saring(baris: String, badan: String, kunci: Set<String>): String {
        val tanpaArab = if (baris.any { it in '\u0621'..'\u064A' }) baris.replace(ARAB, " ").replace(Regex(" {2,}"), " ").trim() else baris
        if (aman(tanpaArab, badan, kunci)) return tanpaArab
        return tanpaArab.split(Regex("""(?<=[.!?])(?<!QS\.)(?<!HR\.)(?<!hlm\.)\s+""")).filter { aman(it, badan, kunci) }.joinToString(" ")
    }

    fun susun(raw: String, bentuk: Bentuk, badan: String, blok: List<Blok>): String {
        val kunci = blok.mapNotNull { PenaPeriksa.rujukanAyat(it.rujukan.ifEmpty { it.isi })?.key }.toSet() + PenaRevisi.baris(badan).mapNotNull { PenaPeriksa.rujukanAyat(it.teks)?.key }
        val bersih = raw.replace(Regex("""(?m)^```\w*\s*$"""), "").replace(Regex("""[*_#]{2,}|(?m)^#\s+"""), "").trim()
        if (bentuk == Bentuk.URAIAN) return saring(bersih.replace(TANDA, " ").replace(Regex("""\s+"""), " ").trim(), badan, kunci)
        val out = mutableListOf<String>(); val pakai = mutableSetOf<Int>()
        fun pasang(b: Blok) {
            if (!pakai.add(b.no)) return
            // Pengantar asli menang: penyebutan siapa yang berkata tidak boleh bergeser
            if (b.pengantar.isNotEmpty() && out.lastOrNull()?.let { it.endsWith(":") && it.length <= 200 } == true) out.removeAt(out.lastIndex)
            out += b.utuh
        }
        bersih.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { l ->
            var akhir = 0
            TANDA.findAll(l).forEach { m ->
                saring(l.substring(akhir, m.range.first).trim(), badan, kunci).takeIf { it.length > 2 }?.let { out += it }
                blok.firstOrNull { it.no == m.groupValues[1].toInt() }?.let(::pasang); akhir = m.range.last + 1
            }
            saring(l.substring(akhir).trim(), badan, kunci).takeIf { it.length > 2 }?.let { out += it }
        }
        if (bentuk == Bentuk.KULTUM) {
            if (blok.isNotEmpty() && pakai.isEmpty()) (blok.firstOrNull { it.ayat } ?: blok.first()).let { pakai += it.no; out.add(minOf(3, out.size), it.utuh) }
            if (!com.penagaya.ui.isPulpitText(out.take(3).joinToString("\n"))) out.add(minOf(1, out.size), SALAM)
            if (!Regex("""(?i)wassal[aā]mu""").containsMatchIn(out.takeLast(2).joinToString(" "))) out += TUTUP
        } else blok.filter { it.no !in pakai }.takeIf { it.isNotEmpty() }?.let { sisa -> sisa.forEach { pakai += it.no; out += it.utuh } } // semua dalil tetap ada
        return out.joinToString("\n\n")
    }

    internal fun perintah(bentuk: Bentuk, badan: String, blok: List<Blok>, jawa: Boolean): String = buildString {
        append("Kamu membantu penyuluh agama mengubah bentuk naskahnya sendiri. Pakai HANYA isi naskah di bawah: jangan menambah ayat, hadis, nukilan, kisah, nama ulama, atau rujukan baru.\n\n")
        append(when (bentuk) {
            Bentuk.KULTUM -> "Ubah menjadi KULTUM lisan sekitar 7 menit (600 sampai 800 kata). Baris pertama judul tanpa tanda baca. Lalu salam \"$SALAM\", pujian dan shalawat satu kalimat dalam bahasa naskah, sapaan jamaah, SATU ayat, SATU nukilan ulama atau hadis yang paling kuat, penjelasan yang mengalir dengan contoh sehari-hari dari naskah, SATU ajakan yang jelas dan bisa dikerjakan hari itu juga, penutup singkat, lalu \"$TUTUP\". Tanpa sebutan khutbah, khatib, atau wasiat takwa dari mimbar Jumat.\n"
            Bentuk.POIN -> "Ubah menjadi POIN CERAMAH untuk dipegang saat berbicara. Baris pertama judul. Lalu 4 sampai 7 poin bernomor (1. 2. 3.), tiap poin satu kalimat inti yang singkat, diikuti paling banyak dua baris penjelas yang diawali \"- \". Taruh setiap penanda dalil di bawah poin yang dijelaskannya; SEMUA penanda wajib dipakai. Poin terakhir berisi ajakan penutup.\n"
            Bentuk.URAIAN -> "Tulis URAIAN AKTIVITAS untuk laporan kegiatan ASN: satu paragraf bahasa Indonesia baku 40 sampai 90 kata, diawali kata \"Menyampaikan\". Sebutkan jenis naskahnya (khutbah, ceramah, atau materi), temanya, ayat dan ulama pokok yang memang ada di naskah, serta inti ajakannya. Tanpa teks Arab, tanpa judul, tanpa penanda. Jangan menyebut tempat, tanggal, jumlah jamaah, atau hasil kegiatan, karena kamu tidak mengetahuinya.\n"
        })
        if (bentuk != Bentuk.URAIAN) {
            append("\nDalil tidak kamu tulis sendiri. Tulis penandanya saja, misalnya {{BLOK 1}}, di barisnya sendiri; aplikasi memasang kalimat pengantar, teks Arab, rujukan, dan terjemahnya. Jangan menulis teks Arab dan jangan mengulang terjemahnya.\n")
            append("Bahasanya sama dengan bahasa naskah.").append(if (jawa) " Krama alus yang mudah dimengerti jamaah.\n\n${PenaNaskah.JAWA_GAMPANG}\n" else "\n")
            PenaKoreksi.perintah().takeIf { it.isNotEmpty() }?.let { append("\n").append(it).append("\n") }
        }
        append("Tulis teks polos tanpa tebal, tanpa tanda pagar, tanpa komentar.\n\n")
        if (blok.isNotEmpty()) { append("DAFTAR DALIL:\n"); blok.forEach { b -> append("{{BLOK ${b.no}}} (${if (b.ayat) "ayat" else "nukilan"}) ${b.pengantar} ${b.rujukan} ${b.terjemah.take(400)}\n".replace(Regex(" {2,}"), " ")) }; append("\n") }
        append("NASKAH:\n").append(kerangka(badan, blok))
    }

    suspend fun kerjakan(context: Context, keys: PenaAi.Keys, naskah: String, bentuk: Bentuk, onStage: (String) -> Unit): String {
        onStage("Menyusun ${bentuk.judul.lowercase()}…")
        PenaAi.loadVerses(context, naskah)
        val penuh = PenaAiSources.expand(naskah); val badan = PenaAi.withoutSources(penuh); val sumber = penuh.removePrefix(badan).trim()
        val blok = blok(badan); val jawa = PenaKoreksi.jawa(badan)
        val perintah = perintah(bentuk, badan, blok, jawa); val minimal = if (bentuk == Bentuk.URAIAN) 80 else 300
        var hasil = ""
        for (coba in 0..1) {
            hasil = susun(PenaAi.generate(context, keys, perintah, task = PenaAi.Task.ANSWER), bentuk, badan, blok)
            if (hasil.length >= minimal) break
        }
        if (hasil.length < minimal) throw PenaAi.PenaAiException("Hasilnya belum lengkap. Coba ulangi.", 0)
        if (bentuk == Bentuk.URAIAN) return hasil
        if (jawa) { onStage("Mengganti kata yang sulit…"); hasil = PenaNaskah.rapikanJawa(hasil); hasil = PenaNaskah.gantiSulit(hasil, PenaNaskah.kataSulit(context, keys, hasil)) }
        return PenaKoreksi.terapkan(hasil) + if (sumber.isEmpty()) "" else "\n\n$sumber"
    }

    /** Nama kegiatan untuk formulir Aktivitas, misalnya "Khutbah: Menjaga Lisan". */
    fun nama(naskah: String?): String {
        if (naskah == null) return ""
        val judul = PenaRevisi.baris(PenaAi.withoutSources(naskah)).firstOrNull()?.takeIf { it.jenis == PenaRevisi.Jenis.JUDUL }?.teks.orEmpty()
        val jenis = if ("KHUTBAH PERTAMA" in naskah) "Khutbah" else if (com.penagaya.ui.isPulpitText(naskah)) "Kultum" else "Materi"
        return if (judul.isEmpty()) jenis else if (judul.startsWith(jenis, true)) judul else "$jenis: $judul"
    }
}
