package com.penagaya.util

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Satu aspek pada RHK yang sedang disusun, sama seperti formulir Tambah Indikator di e-Kinerja. */
data class SkpIndikator(val indikator: String = "", val target: String = "") {
    val kosong get() = indikator.isBlank() && target.isBlank()
    val lengkap get() = indikator.isNotBlank() && target.isNotBlank()
}

/** Satu RHK yang disusun pengguna sebelum diisikan ke e-Kinerja. [tambahan]: Jenis RHK Tambahan, bukan Utama. [asal]: nomornya di daftar yang diambil. [catatan]: tulisan target di daftar yang perlu dibaca pengguna. */
data class SkpRencana(val rhk: String = "", val tambahan: Boolean = false, val indikator: Map<String, SkpIndikator> = emptyMap(), val asal: String = "", val catatan: String = "") {
    val kosong get() = rhk.isBlank() && indikator.all { (a, i) -> i.target.isBlank() && (i.indikator.isBlank() || i.indikator == SkpSusun.UMUM[a]) }
    /** Aspek yang indikator atau targetnya belum ada. */
    val kurang get() = SkpSusun.ASPEK.filter { indikator[it]?.lengkap != true }
    fun aspek(a: String) = indikator[a] ?: SkpIndikator()
    /** Dalam bentuk RHK biasa, untuk sebutan pendeknya. */
    fun rhk(no: Int) = SkpRhk("$no", if (tambahan) "Tambahan" else "Utama", rhk, "", false, emptyList(), emptyList())
}

/** RHK tahun berikutnya yang disusun dari kosong. Tersimpan di perangkat; belum menyentuh e-Kinerja. */
object SkpSusun {
    val ASPEK = listOf("Kuantitas", "Kualitas", "Waktu")
    /** Indikator bila bunyi RHK-nya kosong atau polanya tidak dikenali: umum untuk semua jabatan. */
    val UMUM = mapOf(
        "Kuantitas" to "Jumlah hasil kerja yang diselesaikan",
        "Kualitas" to "Persentase hasil kerja yang sesuai ketentuan",
        "Waktu" to "Jangka waktu penyelesaian hasil kerja",
    )
    /** Target yang lazim, dipasang dengan sekali ketuk. Kuantitas tidak punya, karena jumlahnya berbeda di tiap RHK. */
    val TARGET = mapOf("Kualitas" to listOf("100%"), "Waktu" to listOf("12 bulan", "3 bulan"))
    fun baru() = SkpRencana(indikator = UMUM.mapValues { SkpIndikator(it.value) })

    /** Kata pembuka RHK dan kata kerjanya di indikator: "Tersusunnya laporan" menjadi "Jumlah laporan yang disusun". Hanya yang hasilnya bisa dihitung. */
    private val KERJA: Map<String, String> = mapOf(
        "disusun" to "tersusun penyusunan menyusun", "dilaksanakan" to "terlaksana terlaksanakan pelaksanaan melaksanakan", "diselenggarakan" to "terselenggara terselenggarakan penyelenggaraan menyelenggarakan",
        "dibuat" to "terbuat pembuatan membuat", "dikumpulkan" to "terkumpul terkumpulkan pengumpulan mengumpulkan", "disediakan" to "tersedia tersediakan penyediaan menyediakan", "diterbitkan" to "terbit terbitkan penerbitan menerbitkan",
        "disampaikan" to "tersampaikan penyampaian menyampaikan", "dipetakan" to "terpetakan pemetaan memetakan", "didata" to "terdata pendataan mendata", "diselesaikan" to "terselesaikan selesai penyelesaian menyelesaikan",
        "dibentuk" to "terbentuk pembentukan membentuk", "dikelola" to "terkelola pengelolaan mengelola", "dilayani" to "terlayani melayani", "dicatat" to "tercatat pencatatan mencatat", "dibina" to "terbina pembinaan membina",
        "didokumentasikan" to "terdokumentasi terdokumentasikan pendokumentasian mendokumentasikan", "dipublikasikan" to "terpublikasi terpublikasikan mempublikasikan memublikasikan", "difasilitasi" to "terfasilitasi memfasilitasi",
        "disosialisasikan" to "tersosialisasi tersosialisasikan menyosialisasikan mensosialisasikan", "diinventarisasi" to "terinventarisasi menginventarisasi", "diidentifikasi" to "teridentifikasi mengidentifikasi", "diverifikasi" to "terverifikasi memverifikasi",
        "dilaporkan" to "terlaporkan terlapor melaporkan", "didistribusikan" to "terdistribusi terdistribusikan pendistribusian mendistribusikan", "disalurkan" to "tersalur tersalurkan penyaluran menyalurkan", "dipelihara" to "terpelihara pemeliharaan memelihara",
        "diperiksa" to "terperiksa pemeriksaan memeriksa", "diarsipkan" to "terarsip terarsipkan pengarsipan mengarsipkan", "dirumuskan" to "terumuskan perumusan merumuskan", "diproses" to "terproses pemrosesan memproses",
        "ditangani" to "tertangani penanganan menangani", "dipantau" to "terpantau pemantauan memantau", "dievaluasi" to "terevaluasi mengevaluasi", "dikembangkan" to "terkembangkan pengembangan mengembangkan"
    ).flatMap { (di, l) -> l.split(' ').map { it to di } }.toMap()
    private val BATAS = Regex("\\s+(?=(?:pada|di|bagi|kepada|untuk|dalam|melalui|tentang|mengenai|terkait|dengan|oleh|terhadap|berdasarkan|sesuai|secara|sebagai|guna|agar|yang)\\s)", RegexOption.IGNORE_CASE)

    /**
     * Indikator yang disusun dari bunyi RHK, tanpa AI (diminta pemilik). Kuantitas menyebut hasilnya utuh; Kualitas dan Waktu cukup intinya.
     * Bunyi yang polanya tidak dikenali memakai [UMUM], lebih baik daripada kalimat yang janggal.
     */
    fun indikator(rhk: String): Map<String, String> {
        val s = rhk.replace(Regex("\\s+"), " ").trim().trimEnd('.', ',', ';').trim(); val kata = s.substringBefore(' ').lowercase()
        val pokok = kata.removeSuffix("nya"); val isi = s.substringAfter(' ', "").replace(Regex("^\\d+\\s+(?:\\([^)]*\\)\\s+)?"), "")
        val di = (if (kata.endsWith("nya") && Regex("di\\p{L}{4,}").matches(pokok)) pokok else KERJA[pokok]) ?: return UMUM
        val inti = isi.split(BATAS).first().trim().trimEnd(',')
        // "Tersusun dan terlaksananya ..." atau "Terlaksananya dengan baik ...": hasilnya tidak bisa ditentukan
        if (inti.length < 3 || Regex("(?:dan|atau|serta|dan/atau|pada|di|bagi|kepada|untuk|dalam|melalui|dengan|secara|yang)\\b.*", RegexOption.IGNORE_CASE).matches(inti)) return UMUM
        val utuh = "Jumlah $isi yang $di".takeIf { it.length <= 300 && !Regex("\\byang\\b", RegexOption.IGNORE_CASE).containsMatchIn(isi) } ?: "Jumlah $inti yang $di"
        return mapOf("Kuantitas" to utuh, "Kualitas" to "Persentase $inti yang sesuai ketentuan", "Waktu" to "Jangka waktu penyelesaian $inti").takeIf { m -> m.values.all { it.length <= 300 } } ?: UMUM
    }
    /** Kalimat bawaan versi sebelumnya, supaya susunan yang sudah tersimpan ikut menyesuaikan. */
    private val LAMA = mapOf("Kualitas" to "Persentase kesesuaian hasil kerja dengan ketentuan yang berlaku")
    /** Bunyi RHK diganti: indikator yang masih bawaan ikut menyesuaikan, yang sudah diubah atau dikosongkan pengguna tidak disentuh. */
    fun gantiRhk(r: SkpRencana, rhk: String): SkpRencana {
        val dulu = indikator(r.rhk); val kini = indikator(rhk)
        return r.copy(rhk = rhk, indikator = r.indikator.mapValues { (a, i) -> if (i.indikator.isNotBlank() && i.indikator in listOf(dulu[a], UMUM[a], LAMA[a])) i.copy(indikator = kini[a] ?: i.indikator) else i })
    }

    /** Tahun yang disusun: SKP yang masih Draf, atau tahun yang SKP-nya belum ada. Menjelang akhir tahun, yang belum pernah membaca SKP-nya menyiapkan tahun depan. */
    fun tahun(s: SkpSemua, hariIni: LocalDate): Int =
        s.tahun.filter { Skp.disiapkan(s, it)?.tahap == SkpInduk.Tahap.DRAF }.maxOfOrNull { it.awal.year }
            ?: if (s.tahun.isEmpty() && s.ada.isEmpty() && hariIni.monthValue >= 10) hariIni.year + 1 else Skp.tahunBuat(s, hariIni)

    /**
     * Pilihan Susun RHK di menu hanya tampil saat diperlukan: SKP tahun berjalan belum ada atau masih Draf, atau sudah Oktober sehingga
     * waktunya menyiapkan tahun depan. RHK yang terlanjur disusun ([jumlah]) tetap bisa dibuka.
     */
    fun tampil(s: SkpSemua, hariIni: LocalDate, jumlah: Int): Boolean = jumlah > 0 || hariIni.monthValue >= 10 || tahun(s, hariIni) <= hariIni.year

    /** Keterangan di baris RHK: targetnya, atau yang masih kosong. */
    fun ket(r: SkpRencana): String = r.kurang.let { l -> when {
        l.isEmpty() -> "Setahun ${r.aspek("Kuantitas").target.trim()}"
        r.indikator.values.all { it.kosong } -> "Indikator belum diisi"
        ASPEK.all { r.aspek(it).target.isBlank() } -> "Target belum diisi"
        else -> "${Skp.gabung(l)} belum lengkap"
    } }
    fun ringkas(l: List<SkpRencana>, lampiran: Map<String, String>): String = l.count { it.kurang.isNotEmpty() }.let { n ->
        if (l.isEmpty()) "Belum ada RHK" else if (n > 0) "${l.size} RHK, $n belum lengkap" else if (lampiranKurang(lampiran).isNotEmpty()) "${l.size} RHK lengkap, Lampiran belum" else "${l.size} RHK dan Lampiran lengkap"
    }

    /** Yang masih kurang sebelum susunannya tuntas, mis. "3 RHK dan Lampiran belum lengkap". */
    fun kurangApa(l: List<SkpRencana>, lampiran: Map<String, String>): String {
        if (l.isEmpty()) return "belum ada RHK"
        val n = l.count { it.rhk.isBlank() || it.kurang.isNotEmpty() }
        return Skp.gabung(listOfNotNull(if (n > 0) "$n RHK" else null, if (lampiranKurang(lampiran).isNotEmpty()) "Lampiran" else null)) + " belum lengkap"
    }

    /** Tiga bagian Lampiran di Detil SKP, sekali untuk satu SKP dan wajib diisi (diminta pemilik). Satu baris menjadi satu butir; nomornya dibuat e-Kinerja. */
    val LAMPIRAN = listOf("Dukungan Sumber Daya", "Skema Pertanggungjawaban", "Konsekuensi")
    /** Template dari Lampiran SKP pemilik, dibuat umum supaya cocok untuk semua jabatan. Dipasang hanya bila pengguna mengetuk Pakai Template. */
    val TEMPLATE_LAMPIRAN = mapOf(
        "Dukungan Sumber Daya" to "Rekan kerja yang solid dan kompeten dalam menjalankan program kerja\nAparatur kantor yang memadai\nSarana dan prasarana yang memadai",
        "Skema Pertanggungjawaban" to "Laporan mingguan\nLaporan bulanan",
        "Konsekuensi" to "Apabila memenuhi ekspektasi pimpinan, diberi penghargaan sesuai kewenangan pimpinan dan aturan yang berlaku\nApabila tidak memenuhi ekspektasi pimpinan, diberi pembinaan dan sanksi sesuai aturan yang berlaku, serta wajib melaporkan hasil kegiatan yang belum memenuhi target"
    )
    fun lampiranKurang(x: Map<String, String>) = LAMPIRAN.filter { x[it].isNullOrBlank() }
    fun ketLampiran(x: Map<String, String>): String = lampiranKurang(x).let { l -> if (l.isEmpty()) "Sudah lengkap" else if (l.size == LAMPIRAN.size) "Belum diisi" else "${LAMPIRAN.size - l.size} dari ${LAMPIRAN.size} bagian terisi" }

    fun lampiranKeJson(x: Map<Int, Map<String, String>>): String = JSONObject().also { o -> x.forEach { (y, m) -> m.filterValues { it.isNotBlank() }.let { if (it.isNotEmpty()) o.put("$y", JSONObject(it)) } } }.toString()
    fun lampiranDariJson(s: String?): Map<Int, Map<String, String>> = try {
        JSONObject(s ?: "{}").let { o -> o.keys().asSequence().associate { y -> y.toInt() to o.getJSONObject(y).let { m -> LAMPIRAN.associateWith { m.optString(it) }.filterValues { it.isNotBlank() } } } }
    } catch (_: Exception) { emptyMap() }
    private val PETA_FOLDER = listOf("folder_rhk", "folder_utama_tahun", "folder_nama")
    /** Pasangan folder tiap RHK, supaya sesudah ganti HP foldernya langsung dikenali. Isinya hanya tautan dan nama folder; berkasnya tetap di Drive. */
    fun cadangkanFolder(c: android.content.Context): String {
        val p = c.getSharedPreferences("skp", android.content.Context.MODE_PRIVATE); val o = JSONObject()
        PETA_FOLDER.forEach { n -> p.getString(n, null)?.takeIf { it.length > 2 }?.let { o.put(n, JSONObject(it)) } }
        p.getStringSet("folder_milik", null)?.takeIf { it.isNotEmpty() }?.let { o.put("folder_milik", JSONArray(it.sorted())) }
        p.all.keys.filter { it.startsWith("folder_buatan_") }.forEach { o.put(it, p.getString(it, "")) }
        listOf("folder_tetap", "folder_tegas").forEach { if (p.contains(it)) o.put(it, p.getBoolean(it, false)) }
        return if (o.length() == 0) "" else o.toString()
    }
    /** Yang sudah ada di HP ini tidak diganti; cadangan hanya mengisi yang belum ada. */
    fun pulihkanFolder(c: android.content.Context, isi: String) {
        val o = JSONObject(isi.ifBlank { return }); val p = c.getSharedPreferences("skp", android.content.Context.MODE_PRIVATE); val e = p.edit()
        fun peta(x: JSONObject?) = x?.let { j -> j.keys().asSequence().associateWith { j.optString(it) } }.orEmpty().filterValues { it.isNotBlank() }
        PETA_FOLDER.forEach { n ->
            val baru = peta(o.optJSONObject(n)).let { m -> if (n == "folder_nama") m else m.filterValues { it.startsWith("https://") } }; if (baru.isEmpty()) return@forEach
            e.putString(n, JSONObject(baru + peta(p.getString(n, null)?.let { JSONObject(it) })).toString())
        }
        o.optJSONArray("folder_milik")?.let { a -> e.putStringSet("folder_milik", p.getStringSet("folder_milik", emptySet()).orEmpty() + List(a.length()) { a.getString(it) }) }
        o.keys().asSequence().filter { it.matches(Regex("folder_buatan_\\d{4}")) && !p.contains(it) }.forEach { e.putString(it, o.optString(it)) }
        if (!p.contains("folder_tetap")) listOf("folder_tetap", "folder_tegas").forEach { if (o.has(it)) e.putBoolean(it, o.optBoolean(it)) }
        e.apply()
    }

    /** Dicadangkan terpisah dari RHK-nya, supaya cadangan baru tetap terbaca Penagaya versi lama. */
    fun cadangkanLampiran(c: android.content.Context): String = c.getSharedPreferences("skp", android.content.Context.MODE_PRIVATE).getString("lampiran", null).orEmpty()
    fun pulihkanLampiran(c: android.content.Context, isi: String) {
        val baru = lampiranDariJson(isi).filterValues { it.isNotEmpty() }; if (baru.isEmpty()) return
        c.getSharedPreferences("skp", android.content.Context.MODE_PRIVATE).edit().putString("lampiran", lampiranKeJson(lampiranDariJson(cadangkanLampiran(c)) + baru)).apply()
    }

    /**
     * Semua formulir untuk memindahkan susunan ke Detil SKP: RHK dulu, lalu indikator tiap RHK, lalu Lampiran. Urutan RHK-nya menentukan nomornya.
     * Pendekatan kualitatif tidak memakai aspek dan target angka, jadi indikatornya tidak ikut.
     */
    fun langkah(l: List<SkpRencana>, lampiran: Map<String, String>, kualitatif: Boolean = false): List<SkpLangkah> {
        val dulu = mutableMapOf<String, Int>()
        val x = l.filter { it.rhk.isNotBlank() }.mapIndexed { i, r -> val s = r.rhk.replace(Regex("\\s+"), " ").trim(); val k = Skp.kunciTulisan(s); val u = dulu[k] ?: 0; dulu[k] = u + 1; Triple(r, s, u) to "${i + 1}" }
        return x.map { (r, no) -> SkpLangkah(no, r.second, "", "rhk", r.second, if (r.first.tambahan) "Tambahan" else "Utama", ulang = r.third) } +
            (if (kualitatif) emptyList() else x.flatMap { (r, no) -> ASPEK.mapNotNull { a -> r.first.aspek(a).takeIf { it.lengkap }?.let { SkpLangkah(no, r.second, a, "indikator", it.indikator.trim(), it.target.trim(), ulang = r.third) } } }) +
            LAMPIRAN.mapNotNull { b -> lampiran[b]?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() }?.takeIf { it.isNotEmpty() }?.let { SkpLangkah("", "", b, "lampiran", it.joinToString("\n"), "") } }
    }
    /** Semua RHK beserta Lampirannya sudah terisi lengkap, jadi siap diisikan. */
    fun siap(l: List<SkpRencana>, lampiran: Map<String, String>) = l.isNotEmpty() && l.all { it.rhk.isNotBlank() && it.kurang.isEmpty() } && lampiranKurang(lampiran).isEmpty()
    /** Penanda isi susunan saat ini; berubah bila ada yang diubah sesudah diisikan. */
    fun sidik(l: List<SkpRencana>, lampiran: Map<String, String>) = langkah(l, lampiran).joinToString("|") { "${it.jenis}${it.aspek}${it.satu}${it.dua}" }.hashCode().toString()

    /** RHK susunan sebagai SKP yang sudah disetujui dan sudah punya Triwulan 1. Hanya untuk uji coba; yang belum diisi memakai angka umum. */
    fun tiruan(l: List<SkpRencana>, tahun: Int): SkpSemua {
        val a = LocalDate.of(tahun, 1, 1); val dibaca = LocalDate.of(tahun, 3, 25).atTime(8, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val rhk = l.filter { it.rhk.isNotBlank() }.mapIndexed { i, r ->
            val target = ASPEK.zip(listOf("4 laporan", "100%", "12 bulan")).map { (n, umum) -> n to r.aspek(n).target.trim().ifBlank { umum } }
            val setahun = Skp.angka(target[0].second) ?: 4.0
            r.rhk(i + 1).copy(aksi = r.rhk, adaAksi = true, target = listOf(Skp.rapi(kotlin.math.ceil(setahun / 4))), aspek = target.map { (n, t) -> SkpAspek(n, t, emptyList(), "", "") })
        }
        return SkpSemua(listOf(SkpTahun(a, LocalDate.of(tahun, 12, 31), listOf(SkpPeriode(a, LocalDate.of(tahun, 3, 31), LocalDate.of(tahun, 4, 10), "", rhk)), dibaca)))
    }

    /** Untuk Backup & Restore. Susunan di cadangan menggantikan yang ada di perangkat, khusus tahun yang ada di cadangannya. */
    fun cadangkan(c: android.content.Context): String = c.getSharedPreferences("skp", android.content.Context.MODE_PRIVATE).getString("susun", null).orEmpty()
    fun pulihkan(c: android.content.Context, isi: String) {
        val baru = dariJson(isi).filterValues { it.isNotEmpty() }; if (baru.isEmpty()) return
        c.getSharedPreferences("skp", android.content.Context.MODE_PRIVATE).edit().putString("susun", keJson(dariJson(cadangkan(c)) + baru)).apply()
    }

    fun keJson(x: Map<Int, List<SkpRencana>>): String = JSONObject().also { o -> x.filterValues { it.isNotEmpty() }.forEach { (y, l) ->
        o.put("$y", JSONArray(l.map { r -> JSONObject().put("rhk", r.rhk).put("tambahan", r.tambahan).also { if (r.asal.isNotEmpty()) it.put("asal", r.asal); if (r.catatan.isNotEmpty()) it.put("catatan", r.catatan) }.put("aspek", JSONObject().also { a -> r.indikator.forEach { (n, i) -> a.put(n, JSONObject().put("indikator", i.indikator).put("target", i.target)) } }) }))
    } }.toString()
    fun dariJson(s: String?): Map<Int, List<SkpRencana>> = try {
        JSONObject(s ?: "{}").let { o -> o.keys().asSequence().associate { y -> y.toInt() to o.getJSONArray(y).daftar { r ->
            val a = r.optJSONObject("aspek") ?: JSONObject()
            // Aspek yang belum pernah disentuh (susunan dari versi sebelumnya) memakai indikator umum; yang dikosongkan sendiri tetap kosong
            SkpRencana(r.optString("rhk"), r.optBoolean("tambahan"), baru().indikator + a.keys().asSequence().associateWith { n -> a.getJSONObject(n).let { SkpIndikator(it.optString("indikator"), it.optString("target")) } }, r.optString("asal"), r.optString("catatan")).let { x -> gantiRhk(x, x.rhk) }
        }.filterNot { it.kosong } } }
    } catch (_: Exception) { emptyMap() }
}
