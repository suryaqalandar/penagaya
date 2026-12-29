package com.penagaya.ui

import androidx.compose.material.icons.automirrored.outlined.Login
import android.annotation.SuppressLint
import android.app.DownloadManager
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
import android.net.http.SslError
import android.os.Build
import android.os.Environment
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import com.penagaya.util.WebDownloadHelper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.penagaya.R
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.DeleteOutline

// URL Default Portal ASN Digital (BKN)
private const val ASN_DIGITAL_DEFAULT_URL = "https://asndigital.bkn.go.id/"

// User-Agent versi Mobile
private const val ASN_MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 10; K) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/120.0.0.0 Mobile Safari/537.36"

// User-Agent versi Desktop
private const val ASN_DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/120.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AsnDigitalWebScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit,
    skp: SkpKendali? = null
) {
    // Warna aksen portal ini juga dipakai oleh dialog dan lembar bersama (PortalDialogs)
    androidx.compose.runtime.CompositionLocalProvider(LocalPortalAccent provides PortalAccents.Asn) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(ASN_DIGITAL_DEFAULT_URL) }
    var canGoBack by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var webErrorCode by remember { mutableStateOf<Int?>(null) } // kode galat halaman utama
    var webKey by remember { mutableStateOf(0) } // naik → WebView dibuat ulang (mesin web mati)
    var isDesktopMode by rememberSaveable { mutableStateOf(false) }
    // Mode Default: Incognito = TRUE
    var isIncognitoMode by rememberSaveable { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }
    // Tampilan desktop: halaman dilebarkan sampai tabel (mis. SKP) tampil utuh. Pilihannya diingat.
    val tampilanPrefs = remember { context.getSharedPreferences("asn_digital_tampilan", Context.MODE_PRIVATE) }
    var tabelPenuh by remember { mutableStateOf(tampilanPrefs.getBoolean("tabel_penuh", false)) }
    // e-Kinerja di layar HP dirapikan menjadi kartu; pengguna bisa kembali ke tampilan aslinya
    var ringkas by remember { mutableStateOf(tampilanPrefs.getBoolean("ringkas", true)) }
    // Alamat e-Kinerja sesudah masuk juga memuat kata "auth", jadi tombol "Isi akun tersimpan" memastikan kolom sandinya ada
    var adaKolomSandi by remember { mutableStateOf(false) }
    val periksaKolomSandi = { v: WebView -> v.evaluateJavascript(com.penagaya.util.WebTampilanLebar.ADA_KOLOM_SANDI) { adaKolomSandi = it == "true" } }

    // Halaman kode OTP: Google Authenticator dibuka, dan kode yang disalin pengguna dipasang saat ia kembali
    val kodeMasuk = remember { com.penagaya.util.KodeMasuk() }
    var halamanKe by remember { mutableStateOf(0) }
    var kodeOtomatis by remember { mutableStateOf(tampilanPrefs.getBoolean("buka_authenticator", true)) }
    var adaAuthenticator by remember { mutableStateOf(com.penagaya.util.KodeMasuk.terpasang(context)) }
    val jendelaAktif = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    val bukaAuthenticator = {
        val a = context as? android.app.Activity
        if (a != null && com.penagaya.util.KodeMasuk.buka(a)) android.widget.Toast.makeText(context, "Ketuk kode ASN Digital, lalu kembali ke Penagaya", android.widget.Toast.LENGTH_LONG).show()
        else PortalSnack.show("Google Authenticator tidak bisa dibuka")
    }
    LaunchedEffect(halamanKe, webView) {
        if (halamanKe == 0) return@LaunchedEffect
        // Isi halamannya kadang menyusul sesudah selesai dimuat
        repeat(3) {
            webView?.evaluateJavascript(com.penagaya.util.KodeMasuk.PERIKSA) { j ->
                val boleh = kodeOtomatis && adaAuthenticator && skp?.lembar != true && (context as? android.app.Activity)?.hasWindowFocus() == true
                if (kodeMasuk.catat(j, boleh, System.currentTimeMillis())) bukaAuthenticator()
            }
            kotlinx.coroutines.delay(900)
        }
    }
    LaunchedEffect(jendelaAktif) {
        if (!jendelaAktif) return@LaunchedEffect
        adaAuthenticator = com.penagaya.util.KodeMasuk.terpasang(context)
        // Papan klip baru boleh dibaca sesudah jendelanya aktif, dan kadang terlambat sebentar
        repeat(4) {
            kotlinx.coroutines.delay(350)
            val v = webView; val kode = if (v != null && kodeMasuk.tampil) com.penagaya.util.KodeMasuk.papanKlip(context, kodeMasuk.sejak) else null
            if (v != null && kode != null) {
                kodeMasuk.dipakai(System.currentTimeMillis())
                v.evaluateJavascript(com.penagaya.util.KodeMasuk.isi(kode)) { j ->
                    if (j == "\"ok\"") { com.penagaya.util.KodeMasuk.bersihkanKlip(context); PortalSnack.show("Kode sudah terisi, tinggal menekan tombol masuk") }
                    else PortalSnack.show("Kode belum terisi. Tempel sendiri di kolomnya")
                }
                return@LaunchedEffect
            }
        }
    }

    // Cleanup saat keluar dari Incognito
    DisposableEffect(isIncognitoMode) {
        onDispose {
            if (isIncognitoMode) {
                try {
                    webView?.clearCache(true)
                    webView?.clearHistory()
                    WebStorage.getInstance().deleteAllData()
                    CookieManager.getInstance().removeSessionCookies(null)
                } catch (_: Exception) {}
            }
        }
    }

    // Fungsi toggle Incognito Mode
    val toggleIncognitoMode = {
        val newMode = !isIncognitoMode
        isIncognitoMode = newMode
        webView?.let { view ->
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies(null)
            view.clearCache(true)
            view.clearHistory()
            WebStorage.getInstance().deleteAllData()

            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(view, true)

            view.settings.cacheMode = if (newMode) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            view.reload()
        }
        val msg = if (newMode) "Mode Incognito (Penyamaran) Aktif" else "Mode Normal Aktif"
        PortalSnack.show(msg)
    }

    // Monitoring Koneksi Jaringan
    var isOnline by remember { mutableStateOf(true) }
    DisposableEffect(context) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { isOnline = true }
            override fun onLost(network: Network) { isOnline = false }
        }
        val request = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        connectivityManager.registerNetworkCallback(request, networkCallback)
        onDispose {
            try { connectivityManager.unregisterNetworkCallback(networkCallback) } catch (e: Exception) {}
        }
    }

    // SharedPreferences untuk Akun ASN Digital (BKN)
    val credPrefs = remember { context.getSharedPreferences("asn_digital_credentials", Context.MODE_PRIVATE) }
    var savedUsername by remember { mutableStateOf(credPrefs.getString("saved_username", "") ?: "") }
    var savedPassword by remember { mutableStateOf(credPrefs.getString("saved_password", "") ?: "") }

    var showCredentialsDialog by remember { mutableStateOf(false) }
    var dialogUsername by remember { mutableStateOf("") }
    var dialogPassword by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }

    // File Chooser untuk Upload Berkas / SK / Foto
    val filePathCallbackRef = remember { arrayOfNulls<ValueCallback<Array<Uri>>>(1) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallbackRef[0]
        filePathCallbackRef[0] = null
        if (callback == null) return@rememberLauncherForActivityResult

        val uris = WebDownloadHelper.parseFileChooserResult(result.resultCode, result.data)
        callback.onReceiveValue(uris)
    }

    // State & Penanganan Unduhan Berkas Dokumen/Rekap ASN Digital
    var lastDownloadUrl by remember { mutableStateOf("") }
    var lastDownloadTime by remember { mutableStateOf(0L) }

    // Fungsi Autofill Kredensial via JavaScript
    fun autofillCredentials(view: WebView?, username: String, pass: String, showToastIfEmpty: Boolean = false) {
        if (view == null) return
        if (username.isBlank() && pass.isBlank()) {
            if (showToastIfEmpty) {
                PortalSnack.show("Belum ada akun tersimpan. Buka menu Kunci untuk menyimpan akun.")
            }
            return
        }

        val escapedUser = username.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"")
        val escapedPass = pass.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"")

        val script = """
            (function() {
                var u = '$escapedUser';
                var p = '$escapedPass';
                var filled = false;

                // Cari input password
                // Kolom kode OTP yang disamarkan bukan kolom kata sandi
                var passInput = document.querySelector('input[type="password"]:not([id*="otp" i]):not([name*="otp" i]):not([autocomplete="one-time-code"])');
                if (passInput) {
                    // Cari input username / NIP / email di dalam form yang sama atau elemen sebelumnya
                    var form = passInput.closest('form');
                    var userInput = null;

                    if (form) {
                        userInput = form.querySelector('input[type="text"], input[type="email"], input[name*="user" i], input[name*="nip" i], input[id*="user" i], input[id*="nip" i]');
                    }
                    if (!userInput) {
                        var allInputs = Array.from(document.querySelectorAll('input:not([type="hidden"]):not([type="checkbox"]):not([type="radio"]):not([type="submit"]):not([type="button"])'));
                        var passIdx = allInputs.indexOf(passInput);
                        if (passIdx > 0) {
                            userInput = allInputs[passIdx - 1];
                        }
                    }

                    if (userInput && u) {
                        userInput.value = u;
                        userInput.dispatchEvent(new Event('input', { bubbles: true }));
                        userInput.dispatchEvent(new Event('change', { bubbles: true }));
                        filled = true;
                    }

                    if (p) {
                        passInput.value = p;
                        passInput.dispatchEvent(new Event('input', { bubbles: true }));
                        passInput.dispatchEvent(new Event('change', { bubbles: true }));
                        filled = true;
                    }
                }

                if (window.AsnCredentialBridge) {
                    window.AsnCredentialBridge.onAutofillResult(filled);
                }
            })();
        """.trimIndent()

        view.evaluateJavascript(script, null)
    }

    // Fungsi Pengunduhan Berkas Dokumen ASN Digital langsung ke folder Downloads perangkat
    val startDownload: (String, String?, String?, String?) -> Unit = { url, userAgent, contentDisposition, mimeType ->
        val now = System.currentTimeMillis()
        val isRecentDuplicate = (url == lastDownloadUrl && (now - lastDownloadTime) < 2000L)
        if (!isRecentDuplicate) {
            lastDownloadUrl = url
            lastDownloadTime = now
            WebDownloadHelper.downloadDirect(
                context = context,
                url = url,
                userAgent = userAgent ?: webView?.settings?.userAgentString,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                webView = webView,
                defaultPrefix = "Dokumen_ASN"
            )
        }
    }

    // Sesi yang habis tanpa pemberitahuan: halaman dilempar bolak-balik antarlayanan. Tidak dihitung selama Penagaya sendiri yang berpindah halaman
    val jejak = remember { com.penagaya.util.JejakHalaman() }
    var tanyaMasuk by remember { mutableStateOf<Boolean?>(null) } // true: terdeteksi berputar, false: diminta dari menu
    var diamSampai by remember { mutableStateOf(0L) }
    val catatJejak = { url: String?, tampil: Boolean ->
        val kini = android.os.SystemClock.elapsedRealtime(); val berputar = jejak.catat(url, tampil, kini)
        if (skp?.tampilan?.bekerja == true) jejak.mulaiLagi() else if (berputar && kini > diamSampai && tanyaMasuk == null) { jejak.mulaiLagi(); tanyaMasuk = true }
    }
    val masukUlang = {
        tanyaMasuk = null; hasError = false; webErrorCode = null
        com.penagaya.util.SesiPortal.hapus("bkn.go.id", (jejak.dilalui + currentUrl + ASN_DIGITAL_DEFAULT_URL).distinct()); jejak.mulaiLagi()
        // WebView dibuat ulang supaya data sementara halaman lama ikut hilang
        val lama = webView; webView = null; webKey++; runCatching { (lama?.parent as? ViewGroup)?.removeView(lama); lama?.destroy() }
        PortalSnack.show("Silakan masuk lagi dengan akun Anda")
    }
    LaunchedEffect(skp?.mintaMasuk) { if (skp?.mintaMasuk == true) { skp.mintaMasuk = false; masukUlang() } }
    tanyaMasuk?.let { terdeteksi ->
        PortalMasukUlangDialog("ASN Digital", terdeteksi, isDarkTheme, onConfirm = { masukUlang() }, onDismiss = { tanyaMasuk = null; diamSampai = android.os.SystemClock.elapsedRealtime() + 120_000 })
    }

    var showExitAppDialog by remember { mutableStateOf(false) }

    var confirmClearCache by remember { mutableStateOf(false) }
    if (confirmClearCache) {
        PortalClearCacheDialog("ASN Digital", isDarkTheme, onConfirm = {
            confirmClearCache = false
            
                                        showMenu = false
                                        webView?.clearCache(true)
                                        WebStorage.getInstance().deleteAllData()
                                        PortalSnack.show("Cache browser ASN Digital berhasil dibersihkan")
                                        webView?.reload()
                                    
        }, onDismiss = { confirmClearCache = false })
    }
    // Kembali: mundur ke halaman web sebelumnya; di halaman pertama baru menawarkan keluar.
    BackHandler {
        jejak.mulaiLagi()
        if (webView?.canGoBack() == true) webView?.goBack() else showExitAppDialog = true
    }

    if (showExitAppDialog) {
        ModernExitDialog(
            isDarkTheme = isDarkTheme,
            webTitle = "ASN Digital",
            onDismiss = { showExitAppDialog = false },
            onConfirmExit = {
                showExitAppDialog = false
                onNavigateBack()
            }
        )
    }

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
    val screenBg = if (isDarkTheme) Color(0xFF0A0F1D) else Color(0xFFF1F5F9)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        PortalHeader(
            title = "ASN Digital",
            isDark = isDarkTheme,
            isLoading = isLoading,
            progress = progress,
            menuOpen = showMenu,
            onBack = { jejak.mulaiLagi(); if (webView?.canGoBack() == true) webView?.goBack() else showExitAppDialog = true },
            onMenu = { showMenu = true },
            onDismissMenu = { showMenu = false },
            accent = PortalAccents.Asn,
            applyStatusBarInset = true,
            mengambang = "asn",
            indikator = if (skp?.mesin != null) { { SkpIndikator(skp, isDarkTheme) } } else null
        ) {
                PortalMenuAccount(savedUsername, isDarkTheme, onClick = {
                                        showMenu = false
                                        dialogUsername = savedUsername
                                        dialogPassword = savedPassword
                                        showCredentialsDialog = true
                                    })
                PortalMenuDivider(isDarkTheme)
                PortalQuickActions {
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.Refresh, "Muat ulang", isDarkTheme, onClick = {
                                    showMenu = false
                                    hasError = false
                                    webView?.reload()
                                })
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.PictureAsPdf, "PDF", isDarkTheme, onClick = {
                                                        showMenu = false
                                                        WebDownloadHelper.printWebPage(context, webView, "Dokumen_ASN")
                                                    })
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.Link, "Salin tautan", isDarkTheme, onClick = {
                                                        showMenu = false
                                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cb.setPrimaryClip(ClipData.newPlainText("ASN Digital URL", currentUrl.ifBlank { ASN_DIGITAL_DEFAULT_URL }))
                                                        PortalSnack.show("Tautan berhasil disalin")
                                                    })
                }
                if (skp != null) PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.ListAlt, "Periksa dan isi SKP", isDarkTheme, onClick = {
                                        showMenu = false
                                        skp.lembar = true
                                    })
                PortalMenuRow(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Login, "Masuk ulang", isDarkTheme, onClick = { showMenu = false; tanyaMasuk = false })
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.OpenInBrowser, "Buka di browser", isDarkTheme, onClick = {
                                        showMenu = false
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl.ifBlank { ASN_DIGITAL_DEFAULT_URL }))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            PortalSnack.show("Tidak ada browser eksternal yang tersedia")
                                        }
                                    })
                PortalMenuDivider(isDarkTheme)
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Computer, "Tampilan desktop", isDarkTheme, status = if (isDesktopMode) "Aktif" else "Mati", statusOn = isDesktopMode, onClick = {
                                        showMenu = false
                                        isDesktopMode = !isDesktopMode
                                        webView?.settings?.userAgentString = if (isDesktopMode) ASN_DESKTOP_USER_AGENT else ASN_MOBILE_USER_AGENT
                                        webView?.settings?.useWideViewPort = isDesktopMode
                                        webView?.settings?.loadWithOverviewMode = isDesktopMode
                                        webView?.let { com.penagaya.util.WebTampilanLebar.atur(it, isDesktopMode, tabelPenuh) }
                                        webView?.reload()
                                        PortalSnack.show(if (isDesktopMode) "Beralih ke Tampilan Desktop" else "Beralih ke Tampilan Ponsel")
                                    })
                if (!isDesktopMode && com.penagaya.util.KinerjaRingkas.eKinerja(currentUrl) && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp <= com.penagaya.util.KinerjaRingkas.LEBAR) PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.ViewAgenda, "Tampilan ringkas", isDarkTheme, status = if (ringkas) "Aktif" else "Mati", statusOn = ringkas, onClick = {
                                        showMenu = false
                                        ringkas = !ringkas
                                        tampilanPrefs.edit().putBoolean("ringkas", ringkas).apply()
                                        webView?.let { com.penagaya.util.KinerjaRingkas.atur(it, ringkas) }
                                        PortalSnack.show(if (ringkas) "e-Kinerja dirapikan untuk layar HP" else "Kembali ke tampilan asli e-Kinerja")
                                    })
                if (isDesktopMode) PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.TableChart, "Tabel penuh", isDarkTheme, status = if (tabelPenuh) "Aktif" else "Mati", statusOn = tabelPenuh, onClick = {
                                        showMenu = false
                                        tabelPenuh = !tabelPenuh
                                        tampilanPrefs.edit().putBoolean("tabel_penuh", tabelPenuh).apply()
                                        webView?.let { com.penagaya.util.WebTampilanLebar.atur(it, true, tabelPenuh) }
                                        PortalSnack.show(if (tabelPenuh) "Halaman dilebarkan agar tabel utuh" else "Lebar halaman kembali biasa")
                                    })
                if (adaAuthenticator) PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Password, "Bantuan kode OTP", isDarkTheme, status = if (kodeOtomatis) "Aktif" else "Mati", statusOn = kodeOtomatis, onClick = {
                                        showMenu = false
                                        kodeOtomatis = !kodeOtomatis
                                        tampilanPrefs.edit().putBoolean("buka_authenticator", kodeOtomatis).apply()
                                        PortalSnack.show(if (kodeOtomatis) "Authenticator dibuka sendiri di halaman kode OTP" else "Authenticator dibuka lewat tombol saja")
                                    })
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Shield, "Mode privat", isDarkTheme, status = if (isIncognitoMode) "Aktif" else "Mati", statusOn = isIncognitoMode, onClick = {
                                        showMenu = false
                                        toggleIncognitoMode()
                                    })
                PortalMenuDivider(isDarkTheme)
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.DeleteOutline, "Hapus cache", isDarkTheme, destructive = true, onClick = {
                    showMenu = false
                    confirmClearCache = true
                })
        }
        PortalOfflineStrip(visible = !isOnline && !hasError, isDark = isDarkTheme)

        // WebView Container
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
                            useWideViewPort = isDesktopMode
                            loadWithOverviewMode = isDesktopMode
                            builtInZoomControls = true
                            displayZoomControls = false
                            setSupportZoom(true)
                            allowFileAccess = true
                            allowContentAccess = true
                            setSupportMultipleWindows(true)
                            javaScriptCanOpenWindowsAutomatically = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            cacheMode = if (isIncognitoMode) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                            userAgentString = if (isDesktopMode) ASN_DESKTOP_USER_AGENT else ASN_MOBILE_USER_AGENT
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        // Bridge untuk notifikasi autofill
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onAutofillResult(success: Boolean) {
                                    // Optional feedback
                                }
                            },
                            "AsnCredentialBridge"
                        )

                        // Bridge untuk ekstraksi unduhan blob: URL
                        class AsnBlobBridge {
                            @JavascriptInterface
                            fun onBlobExtracted(base64Data: String, suggestedName: String) {
                                (context as? android.app.Activity)?.runOnUiThread {
                                    WebDownloadHelper.handlePendingBlobExtracted(context, base64Data, suggestedName)
                                }
                            }

                            @JavascriptInterface
                            fun onBlobError(errorMsg: String) {
                                (context as? android.app.Activity)?.runOnUiThread {
                                    WebDownloadHelper.handlePendingBlobError(errorMsg)
                                }
                            }
                        }
                        addJavascriptInterface(AsnBlobBridge(), "WebBlobBridge")

                        // Bridge untuk cetak / Simpan sebagai PDF dari JavaScript window.print()
                        addJavascriptInterface(
                            WebDownloadHelper.WebPrintBridge(context, this, "Dokumen_ASN"),
                            "AndroidPrintBridge"
                        )

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress / 100f
                                isLoading = newProgress < 100
                                if (newProgress >= 25) {
                                    view?.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                }
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                filePathCallbackRef[0]?.onReceiveValue(null)
                                filePathCallbackRef[0] = filePathCallback

                                val intent = WebDownloadHelper.createFileChooserIntent(fileChooserParams)
                                return try {
                                    fileChooserLauncher.launch(intent)
                                    true
                                } catch (e: Exception) {
                                    filePathCallbackRef[0]?.onReceiveValue(null)
                                    filePathCallbackRef[0] = null
                                    false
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
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    addJavascriptInterface(
                                        WebDownloadHelper.WebPrintBridge(context, this, "Dokumen_ASN"),
                                        "AndroidPrintBridge"
                                    )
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
                                            catatJejak(targetUrl, false)
                                            view.loadUrl(targetUrl)
                                            return true
                                        }

                                        override fun onPageFinished(v: WebView?, url: String?) {
                                            super.onPageFinished(v, url)
                                            v?.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                        }
                                    }
                                }
                                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                                transport.webView = tempWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            // Mesin web Android mati (mis. memori penuh): buang WebView ini, buat yang baru, aplikasi tidak tertutup
                            override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                                webView = null
                                webKey++
                                return com.penagaya.util.WebReliability.discard(view)
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                url?.let { currentUrl = it }
                                catatJejak(url, false)
                                canGoBack = canGoBack()
                                hasError = false
                                adaKolomSandi = false
                            }

                            // Pindah halaman tanpa muat ulang penuh: tabelnya baru, jadi ukur lagi
                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                view?.postDelayed({
                                    if (webView === view && !isLoading) {
                                        periksaKolomSandi(view)
                                        if (isDesktopMode && tabelPenuh) com.penagaya.util.WebTampilanLebar.atur(view, true, true)
                                        if (ringkas && !isDesktopMode) com.penagaya.util.KinerjaRingkas.atur(view, true)
                                    }
                                }, 900)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                url?.let { currentUrl = it }
                                if (!hasError) catatJejak(url, true)
                                halamanKe++
                                canGoBack = canGoBack()
                                isLoading = false

                                view?.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)

                                view?.let { com.penagaya.util.WebTampilanLebar.atur(it, isDesktopMode, tabelPenuh) }
                                if (ringkas && !isDesktopMode) view?.let { com.penagaya.util.KinerjaRingkas.atur(it, true) }
                                view?.let { v -> periksaKolomSandi(v); v.postDelayed({ periksaKolomSandi(v) }, 1200) }

                                // Jalankan autofill otomatis jika kredensial sudah tersimpan
                                if (savedUsername.isNotBlank() || savedPassword.isNotBlank()) {
                                    autofillCredentials(view, savedUsername, savedPassword)
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString() ?: return false
                                if (request.isForMainFrame) catatJejak(url, false)
                                if (url.startsWith("blob:") || url.startsWith("data:") || WebDownloadHelper.isDownloadableUrl(url)) {
                                    startDownload(url, view?.settings?.userAgentString, null, null)
                                    return true
                                }
                                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                                    return try {
                                        val intent = Intent(Intent.ACTION_VIEW, request.url)
                                        context.startActivity(intent)
                                        true
                                    } catch (_: Exception) {
                                        true
                                    }
                                }
                                return false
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
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.proceed() // Lanjutkan koneksi SSL instansi pemerintah
                            }
                        }

                        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            startDownload(url, userAgent, contentDisposition, mimeType)
                        }

                        loadUrl(ASN_DIGITAL_DEFAULT_URL)
                        webView = this
                    })
                },
                modifier = Modifier.fillMaxSize()
            )
            }

            // Layar Error Offline
if (hasError || !isOnline) {
                PortalErrorScreen(
                    portalName = "ASN Digital",
                    message = com.penagaya.util.WebReliability.errorMessage(webErrorCode, isOnline),
                    isOffline = !isOnline,
                    isDark = isDarkTheme,
                    onRetry = { hasError = false; webErrorCode = null; webView?.reload() }
                )
            }
        
            PortalFillAccountButton(
                visible = savedUsername.isNotBlank() && !isLoading && !hasError && isPortalLoginUrl(currentUrl) && adaKolomSandi && kodeMasuk.halaman != com.penagaya.util.KodeMasuk.Halaman.KODE,
                isDark = isDarkTheme, accent = PortalAccents.Asn, mengambang = "asn",
                modifier = Modifier.align(if (lanskap()) Alignment.BottomStart else Alignment.BottomCenter)
            ) { autofillCredentials(webView, savedUsername, savedPassword, showToastIfEmpty = true) }
            PortalFillAccountButton(
                visible = adaAuthenticator && !isLoading && !hasError && kodeMasuk.halaman == com.penagaya.util.KodeMasuk.Halaman.KODE,
                isDark = isDarkTheme, accent = PortalAccents.Asn, mengambang = "asn", teks = "Buka Authenticator", ikon = androidx.compose.material.icons.Icons.Outlined.OpenInNew,
                modifier = Modifier.align(if (lanskap()) Alignment.BottomStart else Alignment.BottomCenter)
            ) { kodeMasuk.dibuka(System.currentTimeMillis()); bukaAuthenticator() }
            if (skp != null && !skp.lembar) {
                SkpPenggerak(skp, webView)
                // HP mendatar tidak memakai header, jadi penandanya mengambang di pojok
                if (tombolPortalMengambang("asn")) Box(Modifier.align(Alignment.TopEnd).padding(end = 6.dp)) { SkpIndikator(skp, isDarkTheme) }
            }
            PortalSnackHost(isDarkTheme, Modifier.align(Alignment.BottomCenter))
        }
    }

    // Dialog Pengingat & Autofill Akun ASN Digital (BKN) - Modern Flat 2D (Material 3)
    if (showCredentialsDialog) {
        PortalAccountDialog(
            portalName = "ASN Digital (BKN)",
            initialUser = savedUsername,
            initialPassword = savedPassword,
            isDark = isDarkTheme,
            onDismiss = { showCredentialsDialog = false },
            onSave = { u, p -> 
                                credPrefs.edit().putString("saved_username", u).putString("saved_password", p).apply()
                                savedUsername = u
                                savedPassword = p
                                showCredentialsDialog = false
                                PortalSnack.show("Kredensial berhasil disimpan di perangkat")
                             },
            onSaveAndFill = { u, p -> 
                                if (u.isNotBlank() || p.isNotBlank()) {
                                    credPrefs.edit().putString("saved_username", u).putString("saved_password", p).apply()
                                    savedUsername = u
                                    savedPassword = p
                                    autofillCredentials(webView, u, p, showToastIfEmpty = true)
                                    showCredentialsDialog = false
                                    PortalSnack.show("Mencoba mengisi otomatis ke form...")
                                } else {
                                    PortalSnack.show("Masukkan NIP/Username atau Password terlebih dahulu")
                                }
                             },
            onDelete = { 
                                    credPrefs.edit().remove("saved_username").remove("saved_password").apply()
                                    savedUsername = ""
                                    savedPassword = ""
                                    
                                    
                                    showCredentialsDialog = false
                                    PortalSnack.show("Kredensial berhasil dihapus")
                                 }
        )
    }
    }
}
