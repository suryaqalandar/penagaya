package com.penagaya.util

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Membuat folder di Google Drive pengguna dan mengirim PDF ke dalamnya, hanya saat ia memintanya. Izinnya `drive.file`: Penagaya tidak bisa melihat berkas lain
 * di Drive. Persetujuannya ditangani Google; kata sandi tidak pernah lewat Penagaya, dan kunci masuknya tidak disimpan maupun dicatat.
 */
object FolderDrive {
    /** Aplikasinya sudah diterbitkan di Google Cloud (In production) sejak 29 Desember 2026, jadi semua akun Google bisa memberi izin. */
    const val TERBIT = true

    /** [tanda]: untuk apa folder ini dibuat (lihat [tanda]); kosong bila tidak diketahui. */
    data class Folder(val id: String, val nama: String, val tanda: String = "") { val url get() = "https://drive.google.com/drive/folders/$id" }
    /** [ulangi]: kunci masuknya sudah habis, cukup diminta lagi. */
    class Galat(pesan: String, val ulangi: Boolean = false) : Exception(pesan)

    private const val API = "https://www.googleapis.com/drive/v3/files"
    private val klien by lazy { OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS).build() }
    /** Satu permintaan: alamat, isi (null berarti hanya membaca), dan kunci masuk. Diganti di pengujian. */
    internal var kirim: (String, String?, String) -> Pair<Int, String> = { alamat, isi, kunci ->
        klien.newCall(Request.Builder().url(alamat).header("Authorization", "Bearer $kunci").apply { isi?.let { post(it.toRequestBody("application/json; charset=utf-8".toMediaType())) } }.build()).execute().use { it.code to it.peekBody(200_000).string() }
    }

    /** "3. Terlaksananya ...": nomor dan bunyi RHK persis seperti di e-Kinerja. */
    fun nama(r: SkpRhk) = listOf(r.no.trim().trimEnd('.'), r.rhk.replace(Regex("\\s+"), " ").trim().trimEnd('.')).filter { it.isNotBlank() }.joinToString(". ").take(200)

    private suspend fun minta(alamat: String, isi: String?, kunci: String, boleh: Int = 0): JSONObject = withContext(Dispatchers.IO) {
        jawab(boleh) { kirim(alamat, isi, kunci) }
    }
    private fun jawab(boleh: Int, kerja: () -> Pair<Int, String>): JSONObject {
        val (kode, teks) = try { kerja() } catch (e: java.io.IOException) { throw Galat("Tidak tersambung ke Google Drive. Periksa internet, lalu coba lagi.") }
        if (kode in 200..299 || kode == boleh) return try { JSONObject(teks) } catch (_: Exception) { JSONObject() }
        Logger.error("Drive menjawab $kode", null, "PenagayaApp-SKP")
        throw when {
            kode == 401 -> Galat("Izin Google sudah habis. Coba lagi.", ulangi = true)
            "accessNotConfigured" in teks || "SERVICE_DISABLED" in teks -> Galat("Google Drive belum dinyalakan di pendaftaran Penagaya.")
            "insufficient" in teks -> Galat("Izin Drive belum dicentang. Coba lagi, lalu izinkan Penagaya membuat folder.", ulangi = true)
            "storageQuota" in teks -> Galat("Google Drive Anda sudah penuh. Kosongkan dulu, atau simpan di tempat lain.")
            else -> Galat("Google Drive menolak (kode $kode). Coba lagi nanti.")
        }
    }

    const val UTAMA = "utama"
    /** Penanda satu RHK di folder buatan Penagaya: ringkas, tidak memuat bunyinya. */
    fun tanda(r: SkpRhk): String = java.security.MessageDigest.getInstance("SHA-256").digest(r.kunci.toByteArray()).take(8).joinToString("") { "%02x".format(it) }

    /**
     * Folder yang pernah dibuat Penagaya untuk [penanda] (tahun SKP) dan tidak sedang di Sampah, yang terlama lebih dulu. Penandanya
     * tersimpan di Drive dan hanya terbaca oleh Penagaya, jadi tetap dikenali sesudah sambungan putus, ringkasan dihapus, atau ganti HP.
     */
    suspend fun cari(kunci: String, penanda: String): List<Folder> {
        val q = "appProperties has { key='skp' and value='$penanda' } and mimeType='application/vnd.google-apps.folder' and trashed=false"
        val h = minta("$API?q=${java.net.URLEncoder.encode(q, "UTF-8")}&orderBy=createdTime&pageSize=200&fields=files(id,name,appProperties)", null, kunci).optJSONArray("files") ?: return emptyList()
        return List(h.length()) { h.getJSONObject(it) }.map { Folder(it.getString("id"), it.optString("name"), it.optJSONObject("appProperties")?.optString("rhk").orEmpty()) }
    }
    /** Masih ada dan tidak di Sampah. Folder milik akun lain juga dianggap tidak ada. */
    suspend fun masihAda(kunci: String, id: String): Boolean = minta("$API/$id?fields=id,trashed", null, kunci, boleh = 404).let { it.has("id") && !it.optBoolean("trashed") }

    /** Nomor pengenal disiapkan dulu, supaya mencoba lagi sesudah sambungan putus tidak membuat folder dobel. */
    suspend fun siapkanId(kunci: String, jumlah: Int): List<String> =
        minta("$API/generateIds?count=$jumlah&space=drive&type=files", null, kunci).optJSONArray("ids")?.let { a -> List(a.length()) { a.getString(it) } }?.takeIf { it.size == jumlah } ?: throw Galat("Google Drive tidak menjawab dengan benar. Coba lagi.")

    /** [induk]: folder tempatnya; null berarti di Drive Saya. Jawaban 409 berarti folder ini sudah jadi pada percobaan sebelumnya. */
    suspend fun buat(kunci: String, id: String, nama: String, induk: String?, penanda: String, tanda: String): Folder {
        minta("$API?fields=id", JSONObject().put("id", id).put("name", nama).put("mimeType", "application/vnd.google-apps.folder").put("appProperties", JSONObject().put("skp", penanda).put("rhk", tanda)).apply { if (induk != null) put("parents", JSONArray(listOf(induk))) }.toString(), kunci, boleh = 409)
        return Folder(id, nama, tanda)
    }

    // ---------- Mengirim berkas ----------

    private const val UNGGAH = "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id"
    private val kurir by lazy { klien.newBuilder().writeTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).callTimeout(5, TimeUnit.MINUTES).build() }
    /** Keterangan berkas, isinya, dan kunci masuk. Diganti di pengujian. */
    internal var kirimBerkas: (String, java.io.File, String) -> Pair<Int, String> = { ket, isi, kunci ->
        kurir.newCall(Request.Builder().url(UNGGAH).header("Authorization", "Bearer $kunci").header("X-Upload-Content-Type", "application/pdf").post(ket.toRequestBody("application/json; charset=utf-8".toMediaType())).build()).execute().use { a ->
            val ke = a.header("Location"); if (!a.isSuccessful || ke == null) (if (a.isSuccessful) 500 else a.code) to a.peekBody(200_000).string()
            else kurir.newCall(Request.Builder().url(ke).header("Authorization", "Bearer $kunci").put(isi.asRequestBody("application/pdf".toMediaType())).build()).execute().use { it.code to it.peekBody(200_000).string() }
        }
    }
    /** Berkas di [folder] yang dikirim Penagaya; berkas lain di sana tidak terlihat. */
    suspend fun isi(kunci: String, folder: String): List<Folder> {
        val h = minta("$API?q=${java.net.URLEncoder.encode("'$folder' in parents and trashed=false", "UTF-8")}&orderBy=createdTime%20desc&pageSize=1000&fields=files(id,name)", null, kunci).optJSONArray("files") ?: return emptyList()
        return List(h.length()) { h.getJSONObject(it) }.map { Folder(it.getString("id"), it.optString("name")) }
    }
    /** Jawaban 409 berarti berkas ini sudah masuk pada percobaan sebelumnya. */
    suspend fun unggah(kunci: String, id: String, isi: java.io.File, nama: String, folder: String, ciri: Map<String, String> = emptyMap()) { withContext(Dispatchers.IO) { jawab(409) { kirimBerkas(JSONObject().put("id", id).put("name", nama).put("mimeType", "application/pdf").put("parents", JSONArray(listOf(folder))).also { if (ciri.isNotEmpty()) it.put("appProperties", JSONObject(ciri)) }.toString(), isi, kunci) } } }

    /** Satu PDF yang pernah dikirim Penagaya. [rhk] dan [tahun]: penandanya saat dikirim; [tanggal]: tanggal kegiatannya, atau tanggal dikirim bila tidak diketahui. */
    data class Berkas(val induk: List<String>, val rhk: String, val tahun: String, val tanggal: java.time.LocalDate)
    /** Semua PDF yang dikirim Penagaya dan tidak di Sampah. Izinnya tidak menjangkau berkas yang diunggah dengan cara lain. */
    suspend fun terkirim(kunci: String): List<Berkas> {
        val l = mutableListOf<Berkas>(); var lanjut = ""
        for (n in 1..20) {
            val h = minta("$API?q=${java.net.URLEncoder.encode("mimeType='application/pdf' and trashed=false", "UTF-8")}&pageSize=1000&fields=nextPageToken,files(name,parents,createdTime,appProperties)" + if (lanjut.isBlank()) "" else "&pageToken=${java.net.URLEncoder.encode(lanjut, "UTF-8")}", null, kunci)
            h.optJSONArray("files")?.let { a -> for (i in 0 until a.length()) a.getJSONObject(i).let { o ->
                val c = o.optJSONObject("appProperties"); fun tgl(s: String?) = try { java.time.LocalDate.parse(s.orEmpty().take(10)) } catch (_: Exception) { null }
                (tgl(c?.optString("tgl")) ?: NamaPdfEpa.tanggal(o.optString("name")) ?: tgl(o.optString("createdTime")))?.let { t -> l += Berkas(o.optJSONArray("parents")?.let { p -> List(p.length()) { p.getString(it) } }.orEmpty(), c?.optString("bukti").orEmpty(), c?.optString("thn").orEmpty(), t) }
            } }
            lanjut = h.optString("nextPageToken"); if (lanjut.isBlank()) break
        }
        return l
    }

    /** Siapa pun yang punya linknya bisa melihat, tidak bisa mengubah. Folder di dalamnya ikut. */
    suspend fun bagikan(kunci: String, id: String) { minta("$API/$id/permissions?fields=id", JSONObject().put("role", "reader").put("type", "anyone").toString(), kunci) }
}

/** Persetujuan Google untuk [FolderDrive]. */
object IzinDrive {
    sealed interface Hasil {
        data class Ada(val kunci: String) : Hasil { override fun toString() = "Ada" }
        /** Pengguna perlu memilih akun dan mengizinkan dulu. */
        data class Tanya(val layar: PendingIntent) : Hasil
        data class Gagal(val pesan: String) : Hasil
    }
    private const val LINGKUP = "https://www.googleapis.com/auth/drive.file"

    /** Diganti di pengujian. */
    internal var minta: suspend (Activity) -> Hasil = { a ->
        try { urai(Identity.getAuthorizationClient(a).authorize(AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(LINGKUP))).build()).tunggu()) } catch (e: Exception) { Hasil.Gagal(pesan(e)) }
    }
    fun jawaban(c: Context, i: Intent?): Hasil = try { urai(Identity.getAuthorizationClient(c).getAuthorizationResultFromIntent(i)) } catch (e: Exception) { Hasil.Gagal(pesan(e)) }
    /** Kunci yang sudah habis dilupakan, supaya permintaan berikutnya mendapat yang baru. */
    internal var lupakan: suspend (Activity, String) -> Unit = { a, kunci -> try { Identity.getAuthorizationClient(a).clearToken(ClearTokenRequest.builder().setToken(kunci).build()).tunggu() } catch (_: Exception) {} }

    private fun urai(r: AuthorizationResult): Hasil {
        r.pendingIntent?.let { if (r.hasResolution()) return Hasil.Tanya(it) }
        val kunci = r.accessToken
        return if (kunci.isNullOrBlank() || r.grantedScopes.none { it == LINGKUP }) Hasil.Gagal("Izin Drive belum dicentang. Coba lagi, lalu izinkan Penagaya membuat folder.") else Hasil.Ada(kunci)
    }
    internal fun pesan(e: Exception): String {
        val kode = (e as? ApiException)?.statusCode
        Logger.error("Izin Drive gagal: ${kode ?: e.javaClass.simpleName}", null, "PenagayaApp-SKP")
        return when (kode) {
            16, 12501 -> "Izin Google belum diberikan."
            7, 15 -> "Tidak tersambung ke Google. Periksa internet, lalu coba lagi."
            10 -> "Pendaftaran Penagaya di Google belum cocok (kode 10)."
            else -> "Izin Google gagal (${kode?.let { "kode $it" } ?: "layanan Google tidak tersedia"})."
        }
    }
    private suspend fun <T> Task<T>.tunggu(): T = suspendCancellableCoroutine { k -> addOnSuccessListener { k.resume(it) }.addOnFailureListener { k.resumeWithException(it) }.addOnCanceledListener { k.cancel() } }
}
