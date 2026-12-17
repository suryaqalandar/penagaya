package com.penagaya.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.penagaya.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.penagaya.util.Pi7Downloader
import com.penagaya.util.WebDownloadHelper
import android.provider.MediaStore
import java.io.ByteArrayInputStream
import java.util.Locale

// URL Target Pi7 Image Tool
private const val PI7_URL = "https://image.pi7.org/"

// User-Agent Mobile
private const val MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

// Daftar domain iklan & tracker umum yang diblokir oleh AdBlocker
private val AD_DOMAINS = setOf(
    // Ezoic
    "ezojs.com",
    "ezoic.net",
    "ezoic.com",
    "ezodn.com",
    "gatekeeperconsent.com",
    "the.gatekeeperconsent.com",
    // Google AdSense & DoubleClick
    "pagead2.googlesyndication.com",
    "googleads.g.doubleclick.net",
    "adservice.google.com",
    "securepubads.g.doubleclick.net",
    "googletagservices.com",
    "googlesyndication.com",
    "doubleclick.net",
    "google-analytics.com",
    "analytics.google.com",
    // Programmatic & Ad Networks
    "amazon-adsystem.com",
    "criteo.com",
    "criteo.net",
    "taboola.com",
    "outbrain.com",
    "adnxs.com",
    "rubiconproject.com",
    "pubmatic.com",
    "casalemedia.com",
    "openx.net",
    "popads.net",
    "propellerads.com",
    "monetag.com",
    "adcash.com",
    "flashtalking.com",
    "smartadserver.com",
    "bidswitch.net",
    "mgid.com",
    "revcontent.com",
    "adroll.com",
    "infolinks.com",
    "media.net",
    "adthrive.com"
)

// Kata kunci pada URL yang mengindikasikan iklan
private val AD_URL_KEYWORDS = listOf(
    "/pagead/",
    "/ads/",
    "/adservice/",
    "/adbanner/",
    "/ad-tag/",
    "adsbygoogle",
    "ezoic/sa.min.js",
    "cmp.min.js",
    "gatekeeperconsent"
)

// Script CSS Injection untuk menyembunyikan kontainer iklan agar tidak meninggalkan kotak kosong
private const val AD_BLOCK_CSS_SCRIPT = """
(function() {
    function injectAdBlockCss() {
        var css = 'ins.adsbygoogle, [id^="google_ads"], [id^="ad_"], .ad-slot, .ad-container, .ad-box, .ad-wrapper, .ezoic-ad, .ezoic-ad-adaptive, .ezoic-pub-ad, [class*="ezoic"], [id*="ezoic"], #ez-ad-wrapper, div[data-ad], div[aria-label*="advertisement" i], .sticky-ad, #ad-footer, .ad-placement, .ad_unit, #adswithloader, .artiad, [class*="artiad"], [xad], div[id*="adwith"], div[class*="adwith"], .adtext { display: none !important; visibility: hidden !important; height: 0 !important; width: 0 !important; min-height: 0 !important; min-width: 0 !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; pointer-events: none !important; }';
        var style = document.getElementById('pi7-adblock-style');
        if (!style) {
            style = document.createElement('style');
            style.id = 'pi7-adblock-style';
            style.type = 'text/css';
            style.appendChild(document.createTextNode(css));
            (document.head || document.documentElement).appendChild(style);
        }
    }
    injectAdBlockCss();
    if (!window.__pi7AdBlockObserver) {
        window.__pi7AdBlockObserver = true;
        var observer = new MutationObserver(function() {
            injectAdBlockCss();
        });
        if (document.body) {
            observer.observe(document.body, { childList: true, subtree: true });
        } else {
            document.addEventListener('DOMContentLoaded', function() {
                observer.observe(document.body, { childList: true, subtree: true });
            });
        }
    }
})();
"""

// Script JavaScript untuk mengalihbahasakan seluruh konten web Pi7 ke Bahasa Indonesia secara otomatis, akurat, dan menyeluruh
private const val INDONESIAN_TRANSLATION_SCRIPT = """
(function() {
    if (window.__pi7TranslateInjected) {
        if (typeof window.__pi7RunTranslate === 'function') {
            window.__pi7RunTranslate();
        }
        return;
    }
    window.__pi7TranslateInjected = true;

    try {
        document.documentElement.lang = 'id';
    } catch(e) {}

    var dict = {
        // Judul Utama, Kategori & Header
        "Compress, Resize & Edit Pictures": "Kompres, Ubah Ukuran & Edit Foto",
        "Compress, Resize & Edit Images": "Kompres, Ubah Ukuran & Edit Gambar",
        "Search Tool": "Cari Alat...",
        "Search tools": "Cari alat...",
        "Most Used Tools": "Alat Paling Sering Digunakan",
        "Basic Editing": "Pengeditan Dasar",
        "Resize & Crop": "Ubah Ukuran & Pangkas",
        "Compress & Convert": "Kompres & Konversi",
        "All Image Tools": "Semua Alat Gambar",
        "All Tools": "Semua Alat",

        // Daftar Alat Pengolah Gambar Lengkap
        "Passport Photo Maker": "Pembuat Pasfoto / Foto Paspor",
        "Reduce Image Size in KB": "Kompres Ukuran Foto (KB)",
        "Reduce Image Size In KB": "Kompres Ukuran Foto (KB)",
        "Resize Image Pixel": "Ubah Ukuran Piksel Foto",
        "Text to Handwriting": "Teks ke Tulisan Tangan",
        "Image to Text (OCR)": "Gambar ke Teks (OCR)",
        "Photo Collage Maker": "Pembuat Kolase Foto",
        "Generate Signature": "Buat Tanda Tangan Digital",
        "Generale Signature": "Buat Tanda Tangan Digital",
        "Increase Image Size in KB": "Perbesar Ukuran Foto (KB)",
        "Increase Image Size In KB": "Perbesar Ukuran Foto (KB)",
        "AI Photo Enhancer": "Peningkat Kualitas Foto (AI)",
        "Resize Signature": "Ubah Ukuran Tanda Tangan",
        "Resize Image in Centimeter": "Ubah Ukuran Foto (Sentimeter)",
        "Resize Image In Centimeter": "Ubah Ukuran Foto (Sentimeter)",
        "Resize Image (3.5cm x 4.5cm)": "Ubah Ukuran Foto (3.5cm x 4.5cm)",
        "Blur Background": "Buramkan Latar Belakang",
        "Remove Background": "Hapus Latar Belakang",
        "Remove Text from Image": "Hapus Teks dari Gambar",
        "Remove Logo from Photo": "Hapus Logo dari Foto",
        "Remove Object from Photo": "Hapus Objek dari Foto",
        "Add Name & DOB on Photo": "Tambah Nama & Tgl Lahir pada Foto",
        "Add Name and DOB on Photo": "Tambah Nama & Tgl Lahir pada Foto",
        "Face Blur": "Sensor / Buramkan Wajah",
        "Skin Retouching": "Penghalus Kulit / Wajah",
        "Bulk Image Compressor": "Kompres Banyak Foto Sekaligus",
        "Photo Joiner": "Gabungkan Foto (Kolase)",
        "Crop Image": "Potong / Pangkas Foto",
        "Rotate Image": "Putar Posisi Foto",
        "Flip Image": "Balik Foto (Mirror)",
        "JPG to PNG": "Ubah JPG ke PNG",
        "PNG to JPG": "Ubah PNG ke JPG",
        "WebP to JPG": "Ubah WebP ke JPG",
        "HEIC to JPG": "Ubah HEIC ke JPG",
        "Image to PDF": "Ubah Gambar ke PDF",
        "PDF to JPG": "Ubah PDF ke Gambar (JPG)",
        "Upload from Device": "Unggah dari Perangkat",
        "Take Photo": "Ambil Foto",
        "From Camera": "Dari Kamera",
        "From Gallery": "Dari Galeri",
        "Dimensions": "Dimensi",
        "Custom Size": "Ukuran Kustom",
        "Crop & Download": "Pangkas & Unduh",
        "Start Over": "Mulai Ulang",

        // Tombol Aksi Utama
        "Select Images": "Pilih Gambar",
        "Select Image": "Pilih Gambar",
        "Select Picture": "Pilih Foto",
        "Select Pictures": "Pilih Foto",
        "Upload Image": "Unggah Foto",
        "Upload Images": "Unggah Foto",
        "Choose File": "Pilih Berkas",
        "Choose Files": "Pilih Berkas",
        "Browse": "Pilih dari Galeri",
        "Browse Images": "Pilih dari Galeri",
        "Compress Image": "Kompres Foto Sekarang",
        "Compress Images": "Kompres Semua Foto",
        "Resize Image": "Ubah Ukuran Foto",
        "Resize Images": "Ubah Ukuran Foto",
        "Enhance Image": "Tingkatkan Kualitas Foto",
        "Download": "Unduh",
        "Download Image": "Unduh Hasil Foto",
        "Download Images": "Unduh Semua Foto",
        "Download All": "Unduh Semua (ZIP)",
        "Download in ZIP": "Unduh Paket ZIP",
        "Download ZIP": "Unduh ZIP",
        "Save Image": "Simpan Gambar",
        "Process Image": "Proses Foto",
        "Process": "Proses",
        "Convert": "Konversi",
        "Clear": "Bersihkan",
        "Clear All": "Bersihkan Semua",
        "Reset": "Atur Ulang",
        "Remove": "Hapus",
        "Delete": "Hapus",
        "Preview": "Pratinjau",
        "Apply": "Terapkan",
        "Close": "Tutup",
        "Done": "Selesai",
        "Add More": "Tambah Foto Lagi",
        "Add More Images": "Tambah Foto Lainnya",
        "Rotate Left": "Putar ke Kiri",
        "Rotate Right": "Putar ke Kanan",
        "Flip Horizontal": "Balik Horizontal",
        "Flip Vertical": "Balik Vertikal",
        "Crop": "Pangkas",

        // Pengaturan, Label & Formulir
        "Target Size": "Ukuran Target",
        "Target Size (KB)": "Ukuran Target (KB)",
        "Required Size": "Ukuran yang Diinginkan",
        "Enter Required Size": "Masukkan Ukuran Target",
        "Enter Size": "Masukkan Ukuran",
        "Enter Image Size in KB": "Masukkan Ukuran Foto dalam KB",
        "File Size": "Ukuran Berkas",
        "Original Size": "Ukuran Asli",
        "Compressed Size": "Ukuran Terkompresi",
        "New Size": "Ukuran Baru",
        "Width": "Lebar (Width)",
        "Height": "Tinggi (Height)",
        "Width (px)": "Lebar (px)",
        "Height (px)": "Tinggi (px)",
        "Pixels": "Piksel (px)",
        "Centimeters": "Sentimeter (cm)",
        "Millimeters": "Milimeter (mm)",
        "Inches": "Inci (in)",
        "Maintain Aspect Ratio": "Kunci Rasio Aspek (Proporsional)",
        "Lock Aspect Ratio": "Kunci Rasio Aspek",
        "Quality": "Kualitas",
        "Image Quality": "Kualitas Hasil Foto",
        "Select Format": "Pilih Format",
        "Output Format": "Format Hasil",
        "Format": "Format",
        "Resolution": "Resolusi",
        "DPI": "DPI (Kepadatan)",
        "Background Color": "Warna Latar Belakang",
        "Background": "Latar Belakang",
        "White": "Putih",
        "Blue": "Biru",
        "Red": "Merah",
        "Transparent": "Transparan",
        "Select Country": "Pilih Negara",
        "Country": "Negara",
        "Suit": "Setelan Jas",
        "Dress": "Pakaian Resmi",
        "Custom": "Kustom / Sesuaikan",
        "Percentage": "Persentase",
        "Percent": "Persen",

        // Pesan Status & Petunjuk
        "Drop image here": "Letakkan foto di sini atau klik pilih",
        "Drop your images here or browse": "Seret foto ke sini atau pilih dari galeri",
        "Drag & Drop Image Here": "Pilih atau Seret Foto ke Sini",
        "Drag & Drop Images Here": "Pilih atau Seret Foto ke Sini",
        "Drag and drop image here": "Pilih atau seret foto ke sini",
        "or click to browse": "atau klik untuk memilih dari galeri",
        "No file chosen": "Belum ada berkas dipilih",
        "Processing...": "Sedang memproses...",
        "Compressing...": "Sedang mengompres...",
        "Uploading...": "Sedang mengunggah...",
        "Please wait...": "Mohon tunggu sebentar...",
        "Ready to download": "Foto siap diunduh",
        "Success": "Berhasil",
        "Error": "Terjadi Kesalahan"
    };

    var phraseRules = [
        [/Select\s+Images?/gi, "Pilih Foto"],
        [/Upload\s+Images?/gi, "Unggah Foto"],
        [/Compress\s+Images?/gi, "Kompres Foto"],
        [/Resize\s+Images?/gi, "Ubah Ukuran Foto"],
        [/Download\s+Images?/gi, "Unduh Foto"],
        [/Download\s+All/gi, "Unduh Semua"],
        [/Maintain\s+Aspect\s+Ratio/gi, "Kunci Proporsi Aspek"],
        [/Lock\s+Aspect\s+Ratio/gi, "Kunci Proporsi Aspek"],
        [/Target\s+Size/gi, "Ukuran Target"],
        [/File\s+Size/gi, "Ukuran Berkas"],
        [/Original\s+Size/gi, "Ukuran Asli"],
        [/Compressed\s+Size/gi, "Ukuran Terkompresi"],
        [/Please\s+wait\.{1,3}/gi, "Mohon tunggu..."],
        [/Processing\.{1,3}/gi, "Sedang memproses..."],
        [/Compressing\.{1,3}/gi, "Sedang mengompres..."]
    ];

    function translateText(text) {
        if (!text || !text.trim()) return text;
        var trimmed = text.trim();
        if (dict[trimmed]) {
            return text.replace(trimmed, dict[trimmed]);
        }
        var res = text;
        for (var i = 0; i < phraseRules.length; i++) {
            res = res.replace(phraseRules[i][0], phraseRules[i][1]);
        }
        return res;
    }

    function walk(node) {
        if (node.nodeType === 3) {
            var orig = node.nodeValue;
            var trans = translateText(orig);
            if (trans !== orig) {
                node.nodeValue = trans;
            }
        } else if (node.nodeType === 1) {
            var tag = node.tagName.toUpperCase();
            if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'NOSCRIPT' || tag === 'SVG' || tag === 'TEXTAREA') return;

            if (node.placeholder) {
                var tp = translateText(node.placeholder);
                if (tp !== node.placeholder) node.placeholder = tp;
            }
            if ((tag === 'INPUT' && (node.type === 'button' || node.type === 'submit')) && node.value) {
                var tv = translateText(node.value);
                if (tv !== node.value) node.value = tv;
            }

            var child = node.firstChild;
            while (child) {
                walk(child);
                child = child.nextSibling;
            }
        }
    }

    var timeout = null;
    function scheduleTranslate() {
        if (timeout) clearTimeout(timeout);
        timeout = setTimeout(function() {
            if (document.body) {
                walk(document.body);
            }
        }, 40);
    }

    window.__pi7RunTranslate = scheduleTranslate;
    scheduleTranslate();

    var observer = new MutationObserver(function() {
        scheduleTranslate();
    });
    if (document.body) {
        observer.observe(document.body, { childList: true, subtree: true, characterData: true });
    } else {
        document.addEventListener('DOMContentLoaded', function() {
            observer.observe(document.body, { childList: true, subtree: true, characterData: true });
            scheduleTranslate();
        });
    }
})();
"""


@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Pi7WebScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val primaryColor = Color(0xFF4449A6) // Warna Brand Pi7 Image Tool
    val accentColor = Color(0xFF5C6BC0)

    // Pengaturan Preferensi Terjemahan (Default Bawaan: Aktif Bahasa Indonesia)
    val prefs = remember { context.getSharedPreferences("pi7_prefs", Context.MODE_PRIVATE) }
    var isTranslateToIndonesian by remember { mutableStateOf(prefs.getBoolean("pref_pi7_translate_id", true)) }

    // State browser & AdBlock
    var isAdBlockEnabled by remember { mutableStateOf(true) }
    var blockedAdsCount by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var webErrorCode by remember { mutableStateOf<Int?>(null) } // kode galat halaman utama
    var webKey by remember { mutableStateOf(0) } // naik → WebView dibuat ulang (mesin web mati)
    var isOnline by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pageTitle by remember { mutableStateOf("Pi7 Image Tool") }
    var currentUrl by remember { mutableStateOf(PI7_URL) }

    // State Upload File / Foto
    val filePathCallbackRef = remember { arrayOfNulls<ValueCallback<Array<Uri>>>(1) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallbackRef[0]
        filePathCallbackRef[0] = null

        if (callback == null) return@rememberLauncherForActivityResult

        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            val data = result.data!!
            val uriList = mutableListOf<Uri>()

            // 1. Ambil dari clipData (jika pengguna memilih beberapa foto dari Galeri)
            val clipData = data.clipData
            if (clipData != null && clipData.itemCount > 0) {
                for (i in 0 until clipData.itemCount) {
                    val uri = clipData.getItemAt(i).uri
                    if (uri != null) {
                        uriList.add(uri)
                    }
                }
            }

            // 2. Ambil dari data.data (jika pengguna memilih 1 foto)
            val singleUri = data.data
            if (singleUri != null && !uriList.contains(singleUri)) {
                uriList.add(singleUri)
            }

            // 3. Fallback jika clipData & data kosong
            if (uriList.isEmpty()) {
                val parsed = WebChromeClient.FileChooserParams.parseResult(result.resultCode, data)
                if (parsed != null && parsed.isNotEmpty()) {
                    uriList.addAll(parsed)
                }
            }

            Log.d("Pi7WebScreen", "Foto dipilih dari galeri: ${uriList.size} berkas")

            if (uriList.isNotEmpty()) {
                callback.onReceiveValue(uriList.toTypedArray())
            } else {
                callback.onReceiveValue(null)
            }
        } else {
            Log.d("Pi7WebScreen", "Pemilihan foto dibatalkan (resultCode: ${result.resultCode})")
            callback.onReceiveValue(null)
        }
    }

    // State untuk menyimpan file yang sudah disiapkan sementara sebelum user memilih lokasi simpan
    var pendingDownload by remember { mutableStateOf<Pi7Downloader.PreparedDownload?>(null) }

    // Launcher untuk memilih lokasi simpan (file saver picker)
    val saveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val download = pendingDownload
        if (uri != null && download != null) {
            Pi7Downloader.savePreparedDownloadToUri(context, download, uri)
        } else {
            download?.tempFile?.delete()
        }
        pendingDownload = null
    }

    // Penanganan Pengunduhan: siapkan file, lalu buka picker lokasi simpan
    var lastDownloadUrl by remember { mutableStateOf<String?>(null) }
    var lastDownloadTime by remember { mutableStateOf(0L) }

    val startDownload: (String, String?, String?, String?) -> Unit = { url, userAgent, contentDisposition, mimeType ->
        val now = System.currentTimeMillis()
        val isRecentDuplicate = (url == lastDownloadUrl && (now - lastDownloadTime) < 2500L)
        if (!isRecentDuplicate) {
            lastDownloadUrl = url
            lastDownloadTime = now
            Toast.makeText(context, "Mempersiapkan lokasi simpan...", Toast.LENGTH_SHORT).show()
            Pi7Downloader.prepareDownload(
                context = context,
                url = url,
                userAgent = userAgent ?: webView?.settings?.userAgentString,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                webView = webView,
                onPrepared = { prepared ->
                    pendingDownload?.tempFile?.delete()
                    pendingDownload = prepared
                    saveFileLauncher.launch(prepared.fileName)
                },
                onError = { errorMsg ->
                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    // Pemantau Jaringan Internet
    DisposableEffect(context) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline = true
            }
            override fun onLost(network: Network) {
                isOnline = false
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback)
        onDispose {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    // Tangani Tombol Kembali Fisik HP dengan Dialog Konfirmasi Keluar
    var showExitAppDialog by remember { mutableStateOf(false) }

    BackHandler {
        showExitAppDialog = true
    }

    if (showExitAppDialog) {
        ModernExitDialog(
            isDarkTheme = isDarkTheme,
            webTitle = "Pi7 Image Tool",
            onDismiss = { showExitAppDialog = false },
            onConfirmExit = {
                showExitAppDialog = false
                onNavigateBack()
            }
        )
    }

    // Status Bar & Background
    val backgroundColor = if (isDarkTheme) Color(0xFF121212) else Color(0xFFF8F9FA)
    val headerSurfaceColor = if (isDarkTheme) Color(0xFF1E1E2E) else Color.White
    val textColor = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF2B2D42)
    val subtitleColor = if (isDarkTheme) Color(0xFFA0AAB5) else Color(0xFF6C757D)

    val headerGradient = Brush.verticalGradient(
        colors = if (isDarkTheme) {
            listOf(Color(0xFF0F172A), Color(0xFF1E293B))
        } else {
            listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))
        }
    )
    val headerText = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val headerSubtext = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val headerBorder = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFCBD5E1)

    var loadingProgress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header Top Bar Modern & Rapi
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = if (isDarkTheme) 4.dp else 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerGradient)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tombol Kembali
                            Surface(
                                shape = CircleShape,
                                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                border = BorderStroke(0.8.dp, headerBorder),
                                modifier = Modifier
                                    .size(36.dp)
                                    .bouncePress()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (webView?.canGoBack() == true) {
                                            webView?.goBack()
                                        } else {
                                            onNavigateBack()
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowBack,
                                        contentDescription = "Kembali ke Beranda",
                                        tint = headerText,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Identitas: Pi7 Image + Badge RESIZER
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Badge Icon Pi7 Logo Asli
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                        .border(0.8.dp, headerBorder, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_pi7_logo),
                                        contentDescription = "Pi7 Logo",
                                        modifier = Modifier.size(30.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Text(
                                    text = "Pi7 Image",
                                    color = headerText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    letterSpacing = 0.3.sp
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (isDarkTheme) Color(0xFF4F46E5).copy(alpha = 0.25f) else Color(0xFFEEF2FF),
                                    border = BorderStroke(0.6.dp, if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.6f) else Color(0xFFA5B4FC))
                                ) {
                                    Text(
                                        text = "RESIZER",
                                        color = if (isDarkTheme) Color(0xFFC7D2FE) else Color(0xFF4338CA),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Tombol Reload / Batal
                            Surface(
                                shape = CircleShape,
                                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                border = BorderStroke(0.8.dp, headerBorder),
                                modifier = Modifier
                                    .size(36.dp)
                                    .bouncePress()
                                    .clip(CircleShape)
                                    .clickable {
                                        hasError = false
                                        if (isLoading) {
                                            webView?.stopLoading()
                                            isLoading = false
                                        } else {
                                            webView?.reload()
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isLoading) Icons.Default.Close else Icons.Default.Refresh,
                                        contentDescription = if (isLoading) "Batal" else "Refresh",
                                        tint = headerText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Tombol Menu Titik Tiga
                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = if (showMenu) (if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)) else (if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
                                    border = BorderStroke(0.8.dp, headerBorder),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .bouncePress()
                                        .clip(CircleShape)
                                        .clickable { showMenu = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Menu Opsi",
                                            tint = headerText,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                // Dropdown Menu Modern, Rapi, Terstruktur & Intuitif
                                AnchoredDropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    shape = RoundedCornerShape(20.dp),
                                    containerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFFFFFF),
                                    tonalElevation = 8.dp,
                                    shadowElevation = if (isDarkTheme) 20.dp else 12.dp,
                                    border = BorderStroke(1.2.dp, if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.9f) else Color(0xFFE2E8F0)),
                                    modifier = Modifier.width(315.dp)
                                ) {
                                    val itemTitleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                                    val itemSubtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        // Kartu Informasi Web & AdBlock Switch
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.85f) else Color(0xFFF8FAFC),
                                            border = BorderStroke(0.8.dp, if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFE2E8F0))
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color.White)
                                                            .border(0.6.dp, headerBorder, RoundedCornerShape(8.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.ic_pi7_logo),
                                                            contentDescription = "Pi7 Logo",
                                                            modifier = Modifier.size(28.dp),
                                                            contentScale = ContentScale.Fit
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Pi7 Image Compressor",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = itemTitleColor
                                                        )
                                                        Text(
                                                            text = "https://image.pi7.org",
                                                            fontSize = 10.5.sp,
                                                            color = itemSubtitleColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.6.dp)
                                                        .background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))

                                                // Sakelar AdBlock Terintegrasi
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(
                                                                if (isAdBlockEnabled) {
                                                                    if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFFE0F2FE)
                                                                } else {
                                                                    if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.4f) else Color(0xFFF1F5F9)
                                                                }
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Shield,
                                                            contentDescription = null,
                                                            tint = if (isAdBlockEnabled) {
                                                                if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                            } else {
                                                                if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                            },
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(9.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "AdBlocker Otomatis",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = itemTitleColor
                                                        )
                                                        Text(
                                                            text = if (isAdBlockEnabled) "$blockedAdsCount iklan berhasil disaring" else "Iklan diizinkan tampil",
                                                            fontSize = 10.5.sp,
                                                            color = if (isAdBlockEnabled) {
                                                                if (isDarkTheme) Color(0xFF7DD3FC) else Color(0xFF0284C7)
                                                            } else {
                                                                itemSubtitleColor
                                                            }
                                                        )
                                                    }
                                                    Switch(
                                                        checked = isAdBlockEnabled,
                                                        onCheckedChange = {
                                                            isAdBlockEnabled = it
                                                            webView?.reload()
                                                        },
                                                        colors = SwitchDefaults.colors(
                                                            checkedThumbColor = Color.White,
                                                            checkedTrackColor = Color(0xFF0284C7),
                                                            uncheckedThumbColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                            uncheckedTrackColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                                        ),
                                                        modifier = Modifier.height(24.dp)
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.6.dp)
                                                        .background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))

                                                // Sakelar Bahasa Indonesia (Default Bawaan Aktif)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(
                                                                if (isTranslateToIndonesian) {
                                                                    if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.25f) else Color(0xFFEEF2FF)
                                                                } else {
                                                                    if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.4f) else Color(0xFFF1F5F9)
                                                                }
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Language,
                                                            contentDescription = null,
                                                            tint = if (isTranslateToIndonesian) {
                                                                if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
                                                            } else {
                                                                if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                            },
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(9.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Bahasa Indonesia",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = itemTitleColor
                                                        )
                                                        Text(
                                                            text = if (isTranslateToIndonesian) "Terjemahan aktif (Bawaan)" else "Tampilan bahasa Inggris asli",
                                                            fontSize = 10.5.sp,
                                                            color = if (isTranslateToIndonesian) {
                                                                if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
                                                            } else {
                                                                itemSubtitleColor
                                                            }
                                                        )
                                                    }
                                                    Switch(
                                                        checked = isTranslateToIndonesian,
                                                        onCheckedChange = { enabled ->
                                                            isTranslateToIndonesian = enabled
                                                            prefs.edit().putBoolean("pref_pi7_translate_id", enabled).apply()
                                                            if (enabled) {
                                                                webView?.evaluateJavascript(INDONESIAN_TRANSLATION_SCRIPT, null)
                                                            } else {
                                                                webView?.reload()
                                                            }
                                                        },
                                                        colors = SwitchDefaults.colors(
                                                            checkedThumbColor = Color.White,
                                                            checkedTrackColor = Color(0xFF6366F1),
                                                            uncheckedThumbColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                            uncheckedTrackColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                                        ),
                                                        modifier = Modifier.height(24.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Divider Sekat Kelompok
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp)
                                                .height(0.8.dp)
                                                .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0))
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Kategori 1: NAVIGASI & TAUTAN
                                        Text(
                                            text = "NAVIGASI & TAUTAN",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp,
                                            color = Color(0xFF64748B),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )

                                        // Item: Beranda Pi7 Tool
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.Center) {
                                                    Text(
                                                        text = "Beranda Pi7 Tool",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = itemTitleColor
                                                    )
                                                    Text(
                                                        text = "Kembali ke beranda awal alat gambar",
                                                        fontSize = 10.5.sp,
                                                        color = itemSubtitleColor
                                                    )
                                                }
                                            },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(if (isDarkTheme) Color(0xFF0891B2).copy(alpha = 0.18f) else Color(0xFFECFEFF))
                                                        .border(0.6.dp, if (isDarkTheme) Color(0xFF06B6D4).copy(alpha = 0.4f) else Color(0xFFA5F3FC), RoundedCornerShape(9.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Home,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFF22D3EE) else Color(0xFF0891B2),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                webView?.loadUrl(PI7_URL)
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        )

                                        // Item: Salin Tautan Halaman
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.Center) {
                                                    Text(
                                                        text = "Salin Tautan Halaman",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = itemTitleColor
                                                    )
                                                    Text(
                                                        text = "Salin URL halaman saat ini ke papan klip",
                                                        fontSize = 10.5.sp,
                                                        color = itemSubtitleColor
                                                    )
                                                }
                                            },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(if (isDarkTheme) Color(0xFF7C3AED).copy(alpha = 0.18f) else Color(0xFFF5F3FF))
                                                        .border(0.6.dp, if (isDarkTheme) Color(0xFFA78BFA).copy(alpha = 0.4f) else Color(0xFFDDD6FE), RoundedCornerShape(9.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("URL Pi7", currentUrl))
                                                Toast.makeText(context, "Tautan berhasil disalin", Toast.LENGTH_SHORT).show()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        )

                                        // Item: Buka di Browser Luar
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.Center) {
                                                    Text(
                                                        text = "Buka di Browser Luar",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = itemTitleColor
                                                    )
                                                    Text(
                                                        text = "Buka via Chrome atau peramban HP",
                                                        fontSize = 10.5.sp,
                                                        color = itemSubtitleColor
                                                    )
                                                }
                                            },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.18f) else Color(0xFFF0F9FF))
                                                        .border(0.6.dp, if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.4f) else Color(0xFFBAE6FD), RoundedCornerShape(9.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.OpenInNew,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                try {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))
                                                    context.startActivity(intent)
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Tidak dapat membuka browser", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        )

                                        // Divider Sekat Kelompok
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp)
                                                .height(0.8.dp)
                                                .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0))
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Kategori 2: PERAWATAN SISTEM
                                        Text(
                                            text = "PERAWATAN SISTEM",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp,
                                            color = Color(0xFF64748B),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )

                                        // Item: Bersihkan Cache & Data
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.Center) {
                                                    Text(
                                                        text = "Bersihkan Cache & Data",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isDarkTheme) Color(0xFFFDA4AF) else Color(0xFFE11D48)
                                                    )
                                                    Text(
                                                        text = "Kosongkan memori sementara & cookies",
                                                        fontSize = 10.5.sp,
                                                        color = itemSubtitleColor
                                                    )
                                                }
                                            },
                                            leadingIcon = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(if (isDarkTheme) Color(0xFFE11D48).copy(alpha = 0.18f) else Color(0xFFFFF1F2))
                                                        .border(0.6.dp, if (isDarkTheme) Color(0xFFFB7185).copy(alpha = 0.4f) else Color(0xFFFECDD3), RoundedCornerShape(9.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CleaningServices,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFFFB7185) else Color(0xFFE11D48),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                webView?.clearCache(true)
                                                WebStorage.getInstance().deleteAllData()
                                                CookieManager.getInstance().removeAllCookies(null)
                                                CookieManager.getInstance().flush()
                                                blockedAdsCount = 0
                                                webView?.reload()
                                                Toast.makeText(context, "Cache & data browser berhasil dibersihkan", Toast.LENGTH_SHORT).show()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Progress Bar Halus saat Memuat Halaman
                        if (isLoading) {
                            LinearProgressIndicator(
                                progress = { loadingProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp),
                                color = Color(0xFF6366F1),
                                trackColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }

            // Konten Utama: WebView atau Layar Error
            Box(modifier = Modifier.fillMaxSize()) {
                // Muat ulang otomatis begitu internet tersambung kembali
                LaunchedEffect(isOnline) {
                    if (isOnline && hasError) {
                        kotlinx.coroutines.delay(1200)
                        if (hasError) { hasError = false; webErrorCode = null; webView?.reload() }
                    }
                }
                androidx.compose.runtime.key(webKey) {
                AndroidView(
                    factory = { ctx ->
                        com.penagaya.util.WebReliability.wrapPull(WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )

                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                setSupportZoom(true)
                                builtInZoomControls = true
                                displayZoomControls = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                allowFileAccess = true
                                allowContentAccess = true
                                setSupportMultipleWindows(true)
                                javaScriptCanOpenWindowsAutomatically = true
                                cacheMode = WebSettings.LOAD_DEFAULT
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                userAgentString = MOBILE_USER_AGENT
                            }

                            // Native Bridge untuk Blob Download (Pi7 Image Tool)
                            class Pi7NativeBridge {
                                @JavascriptInterface
                                fun onBlobExtracted(base64Data: String, suggestedFileName: String) {
                                    Pi7Downloader.handlePendingBlobExtracted(ctx, base64Data, suggestedFileName)
                                }

                                @JavascriptInterface
                                fun onBlobError(errorMsg: String) {
                                    Pi7Downloader.handlePendingBlobError(errorMsg)
                                }
                            }
                            addJavascriptInterface(Pi7NativeBridge(), "Pi7NativeDownloader")
                            addJavascriptInterface(Pi7NativeBridge(), "WebBlobBridge")
                            addJavascriptInterface(
                                WebDownloadHelper.WebPrintBridge(ctx, this, "Foto_Pi7"),
                                "AndroidPrintBridge"
                            )

                            // WebChromeClient untuk Progress & File Chooser
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadingProgress = newProgress / 100f
                                    isLoading = newProgress < 100
                                    if (newProgress >= 30) {
                                        view?.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                    }
                                    if (newProgress >= 40 && isTranslateToIndonesian) {
                                        view?.evaluateJavascript(INDONESIAN_TRANSLATION_SCRIPT, null)
                                    }
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!title.isNullOrBlank()) {
                                        pageTitle = title
                                    }
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallbackParam: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    filePathCallbackRef[0]?.onReceiveValue(null)
                                    filePathCallbackRef[0] = filePathCallbackParam

                                    try {
                                        val chooserIntent = WebDownloadHelper.createFileChooserIntent(fileChooserParams)
                                        fileChooserLauncher.launch(chooserIntent)
                                        return true
                                    } catch (e: Exception) {
                                        Log.w("Pi7WebScreen", "Gagal membuka chooser berkas", e)
                                        try {
                                            val fallbackIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                                                type = "image/*"
                                            }
                                            fileChooserLauncher.launch(fallbackIntent)
                                            return true
                                        } catch (fallbackException: Exception) {
                                            Log.e("Pi7WebScreen", "Gagal membuka galeri", fallbackException)
                                            filePathCallbackRef[0]?.onReceiveValue(null)
                                            filePathCallbackRef[0] = null
                                            Toast.makeText(ctx, "Gagal membuka galeri: ${fallbackException.message}", Toast.LENGTH_SHORT).show()
                                            return false
                                        }
                                    }
                                }

                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: android.os.Message?
                                ): Boolean {
                                    if (view == null || resultMsg == null) return false
                                    val tempWebView = WebView(view.context).apply {
                                        setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                                            startDownload(url, userAgent, contentDisposition, mimetype)
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean =
                                                com.penagaya.util.WebReliability.discard(view) // jangan ikut menutup aplikasi

                                            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                                                val targetUrl = request.url.toString()
                                                if (WebDownloadHelper.isDownloadableUrl(targetUrl) || targetUrl.startsWith("blob:") || targetUrl.startsWith("data:")) {
                                                    startDownload(targetUrl, view.settings.userAgentString, null, null)
                                                    return true
                                                }
                                                view.loadUrl(targetUrl)
                                                return true
                                            }
                                        }
                                    }
                                    val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                                    transport.webView = tempWebView
                                    resultMsg.sendToTarget()
                                    return true
                                }
                            }

                            // WebViewClient dengan AdBlock Interception & CSS Injection
                            webViewClient = object : WebViewClient() {
                                // Mesin web Android mati (mis. memori penuh): buang WebView ini, buat yang baru, aplikasi tidak tertutup
                                override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                                    webView = null
                                    webKey++
                                    return com.penagaya.util.WebReliability.discard(view)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    isLoading = true
                                    hasError = false
                                    url?.let { currentUrl = it }
                                    if (isAdBlockEnabled) {
                                        view?.evaluateJavascript(AD_BLOCK_CSS_SCRIPT, null)
                                    }
                                    if (isTranslateToIndonesian) {
                                        view?.evaluateJavascript(INDONESIAN_TRANSLATION_SCRIPT, null)
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    isLoading = false
                                    url?.let { currentUrl = it }
                                    if (isAdBlockEnabled) {
                                        view?.evaluateJavascript(AD_BLOCK_CSS_SCRIPT, null)
                                    }
                                    if (isTranslateToIndonesian) {
                                        view?.evaluateJavascript(INDONESIAN_TRANSLATION_SCRIPT, null)
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        hasError = true
                                        webErrorCode = error?.errorCode
                                        isLoading = false
                                    }
                                }

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    if (isAdBlockEnabled && request != null) {
                                        val reqUrl = request.url
                                        val host = reqUrl.host?.lowercase(Locale.ROOT) ?: ""
                                        val path = reqUrl.path?.lowercase(Locale.ROOT) ?: ""
                                        val fullUrl = reqUrl.toString().lowercase(Locale.ROOT)

                                        val isAdDomain = AD_DOMAINS.any { host.contains(it) }
                                        val isAdKeyword = AD_URL_KEYWORDS.any { fullUrl.contains(it) }

                                        if (isAdDomain || isAdKeyword) {
                                            view?.post { blockedAdsCount++ }
                                            return WebResourceResponse(
                                                "text/plain",
                                                "UTF-8",
                                                ByteArrayInputStream(ByteArray(0))
                                            )
                                        }
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString() ?: return false
                                    val lower = url.lowercase(Locale.ROOT)

                                    // Tangani skema eksternal (whatsapp, intent, tel, mailto)
                                    if (!lower.startsWith("http://") && !lower.startsWith("https://") && !lower.startsWith("blob:") && !lower.startsWith("data:")) {
                                        return try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            ctx.startActivity(intent)
                                            true
                                        } catch (e: Exception) {
                                            true
                                        }
                                    }

                                    // Blokir redirect iklan yang tidak diinginkan
                                    if (isAdBlockEnabled) {
                                        val reqHost = request.url.host?.lowercase(Locale.ROOT) ?: ""
                                        if (AD_DOMAINS.any { reqHost.contains(it) }) {
                                            view?.post { blockedAdsCount++ }
                                            return true
                                        }
                                    }

                                    return false
                                }
                            }

                            // Download Listener untuk hasil kompres/edit gambar
                            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                                startDownload(url, userAgent, contentDisposition, mimeType)
                            }

                            loadUrl(PI7_URL)
                            webView = this
                        })
                    },
                    modifier = Modifier.fillMaxSize()
                )
                }

                // Layar Error jika gagal memuat
                if (hasError || !isOnline) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Gagal Memuat Halaman",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = com.penagaya.util.WebReliability.errorMessage(webErrorCode, isOnline),
                                fontSize = 13.sp,
                                color = subtitleColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    hasError = false
                                    webView?.reload()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryColor, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Coba Lagi")
                            }
                        }
                    }
                }
            }
        }
    }
}
