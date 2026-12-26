package com.penagaya.util

import android.app.Activity
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Kode OTP di halaman masuk ASN Digital. Penagaya mengantar ke Google Authenticator, pengguna sendiri yang mengetuk kodenya di sana,
 * lalu kode yang baru disalin itu dipasang di kolomnya saat ia kembali. Penagaya tidak membaca isi Authenticator, tidak menyimpan
 * kodenya, tidak mencatatnya di log, dan tidak menekan tombol masuk.
 */
class KodeMasuk {
    enum class Halaman { BUKAN, KODE, GABUNG }

    /** GABUNG: kolom kodenya satu halaman dengan kata sandi, jadi tidak boleh ditinggal otomatis. */
    var halaman by mutableStateOf(Halaman.BUKAN); private set
    val tampil get() = halaman != Halaman.BUKAN
    /** Hanya kode yang disalin sesudah halaman kodenya muncul yang dipakai. */
    var sejak = 0L; private set
    private var sudahDibuka = false

    /** Hasil pemeriksaan halaman. Mengembalikan true bila Authenticator patut dibuka sekarang: sekali saja tiap kali masuk. */
    fun catat(jawab: String?, otomatis: Boolean, kini: Long): Boolean {
        val h = when (jawab?.trim('"')) { "kode" -> Halaman.KODE; "gabung" -> Halaman.GABUNG; else -> Halaman.BUKAN }
        if (h == Halaman.BUKAN) { halaman = h; sudahDibuka = false; return false }
        if (!tampil) sejak = kini
        halaman = h
        // Kode yang ditolak memunculkan halaman yang sama lagi: pesannya harus sempat terbaca, jadi cukup tombolnya yang tampil
        if (h != Halaman.KODE || !otomatis || sudahDibuka) return false
        sudahDibuka = true; return true
    }
    /** Dibuka lewat tombol: kode yang disalin sebelumnya tidak dipakai lagi. */
    fun dibuka(kini: Long) { sudahDibuka = true; sejak = kini }
    fun dipakai(kini: Long) { sejak = kini }

    companion object {
        const val PAKET = "com.google.android.apps.authenticator2"

        fun terpasang(c: Context) = c.packageManager.getLaunchIntentForPackage(PAKET) != null

        /** Dibuka di atas Penagaya, supaya tombol Kembali langsung menuju halaman ini lagi. */
        fun buka(a: Activity): Boolean {
            val i = a.packageManager.getLaunchIntentForPackage(PAKET) ?: return false
            return try { a.startActivity(Intent(i).apply { flags = 0; setPackage(PAKET) }); true }
            catch (_: Exception) { try { a.startActivity(i); true } catch (_: Exception) { false } }
        }

        /** Enam angka saja, boleh berspasi di tengah seperti tampilan Authenticator. */
        fun angka(s: String?): String? = s?.trim()?.takeIf { Regex("\\d{3}[\\s\\u00A0\\u2009\\u202F]?\\d{3}").matches(it) }?.filter(Char::isDigit)

        /** Kode yang disalin sesudah [sejak]. Isi papan klip lain tidak dipakai. */
        fun papanKlip(c: Context, sejak: Long): String? = try {
            val m = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager; val d: ClipDescription? = m.primaryClipDescription
            if (d == null || d.timestamp < sejak || !d.hasMimeType("text/*")) null else angka(m.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString())
        } catch (_: Exception) { null }

        /** Kode yang sudah terpasang tidak dibiarkan tertinggal di papan klip. */
        fun bersihkanKlip(c: Context) { if (Build.VERSION.SDK_INT >= 28) try { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).clearPrimaryClip() } catch (_: Exception) {} }

        private const val CARI = """
var tampak=function(e){return e.getClientRects().length>0&&!e.disabled&&!e.readOnly};
var semua=Array.prototype.filter.call(document.querySelectorAll('input'),function(e){return tampak(e)&&/^(text|tel|number|password|)$/i.test(e.getAttribute('type')||'')});
var ket=function(e){var l=e.id&&document.querySelector('label[for="'+(window.CSS&&CSS.escape?CSS.escape(e.id):e.id)+'"]');return [e.id,e.name,e.placeholder,e.getAttribute('aria-label'),e.getAttribute('autocomplete'),l?l.textContent:''].join(' ').toLowerCase()};
var pola=/(^|[^a-z])t?otp([^a-z]|$)|one[-_ ]?time|authenticator|(^|[^a-z])(mfa|2fa)([^a-z]|$)|kode (verifikasi|otp)|verification code/;
var kotak=semua.filter(function(e){return e.maxLength===1&&!/user|nip/.test(ket(e))});
var kode=kotak.length===6?kotak:semua.filter(function(e){return pola.test(ket(e))}).slice(0,1);
var resmi=location.protocol==='https:'&&/(^|\.)bkn\.go\.id$/i.test(location.hostname);
"""
        /** "kode", "gabung" (bersama kata sandi), atau "bukan". Halaman mendaftarkan Authenticator dan kode lewat email tidak dihitung. */
        const val PERIKSA = "(function(){try{" + CARI + """
if(!resmi||!kode.length)return 'bukan';
var t=(document.body.innerText||'').toLowerCase();
if(/device name|nama perangkat|pindai|scan (the|this|qr)|qr ?code|kode qr/.test(t)||document.querySelector('#userLabel'))return 'bukan';
if(/(dikirim|kirim|sent|send)[^.]{0,80}(e-?mail|sms|whatsapp)|send otp|kirim otp/.test(t)||/reset|forgot|lupa/i.test(location.pathname))return 'bukan';
return semua.some(function(e){return /^password$/i.test(e.type)&&kode.indexOf(e)<0})?'gabung':'kode';
}catch(e){return 'bukan'}})()"""

        /** [kode] sudah pasti enam angka ([angka]). Hanya mengisi kolomnya. */
        fun isi(kode: String): String { require(angka(kode) == kode); return "(function(){try{" + CARI + """
if(!resmi||!kode.length)return 'tidak ada';
var k='$kode',tulis=function(e,v){var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');e.focus();d.set.call(e,v);['input','change'].forEach(function(n){e.dispatchEvent(new Event(n,{bubbles:true}))})};
if(kode.length===6)kode.forEach(function(e,i){tulis(e,k.charAt(i))});else tulis(kode[0],k);
return kode.map(function(e){return e.value}).join('')===k?'ok':'gagal';
}catch(e){return 'gagal'}})()""" }
    }
}
