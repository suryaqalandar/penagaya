package com.penagaya.ui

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
import com.penagaya.data.database.PenagayaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.firstOrNull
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.DeleteOutline

// URL Default Portal SSO Kemenag
private const val SSO_KEMENAG_DEFAULT_URL = "https://sso.kemenag.go.id/auth/signin"

// User-Agent versi Mobile
private const val SSO_MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 10; K) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/120.0.0.0 Mobile Safari/537.36"

// User-Agent versi Desktop
private const val SSO_DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
    "AppleWebKit/537.36 (KHTML, like Gecko) " +
    "Chrome/120.0.0.0 Safari/537.36"

// Script JS Viewport Desktop
private const val SSO_DESKTOP_VIEWPORT_SCRIPT = """
(function() {
    var meta = document.querySelector('meta[name="viewport"]');
    if (!meta) {
        meta = document.createElement('meta');
        meta.name = 'viewport';
        document.getElementsByTagName('head')[0].appendChild(meta);
    }
    meta.setAttribute('content', 'width=1280, initial-scale=0.35, maximum-scale=5.0, user-scalable=yes');
    document.documentElement.style.width = '1280px';
    document.body.style.width = '1280px';
    document.body.style.minWidth = '1280px';
    document.body.style.overflowX = 'auto';
    window.dispatchEvent(new Event('resize'));
    window.dispatchEvent(new Event('orientationchange'));
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SsoKemenagWebScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit
) {
    // Warna aksen portal ini juga dipakai oleh dialog dan lembar bersama (PortalDialogs)
    androidx.compose.runtime.CompositionLocalProvider(LocalPortalAccent provides PortalAccents.Sso) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(SSO_KEMENAG_DEFAULT_URL) }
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

    // SharedPreferences untuk Akun SSO Kemenag
    val credPrefs = remember { context.getSharedPreferences("sso_kemenag_credentials", Context.MODE_PRIVATE) }
    var savedUsername by remember { mutableStateOf(credPrefs.getString("saved_username", "") ?: "") }
    var savedPassword by remember { mutableStateOf(credPrefs.getString("saved_password", "") ?: "") }

    var showCredentialsDialog by remember { mutableStateOf(false) }
    var dialogUsername by remember { mutableStateOf("") }
    var dialogPassword by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }

    // File Chooser untuk Upload Berkas jika ada formulir Kemenag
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

    // State untuk data atasan dari profil pengguna
    var atasanNama by remember { mutableStateOf("") }
    var atasanNip by remember { mutableStateOf("") }

    // Helper untuk mengecek apakah URL merupakan halaman autentikasi/login SSO
    fun isLoginPageUrl(url: String?): Boolean {
        val u = (url ?: "").lowercase()
        return u.contains("/auth") || u.contains("login") || u.contains("signin") || u.contains("sso.kemenag.go.id/auth")
    }

    // Ambil data atasan dan NIP pengguna dari profil pengguna (DB)
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val db = PenagayaDatabase.getDatabase(context)
                val profile = db.userProfileDao().getUserProfile().firstOrNull()
                if (profile != null) {
                    atasanNama = profile.pejabatKuaName
                    atasanNip = profile.pejabatKuaNip
                    android.util.Log.d("SSOAtasanAutofill", "Profil ditemukan: namaAtasan='${profile.pejabatKuaName}' nipAtasan='${profile.pejabatKuaNip}' userNip='${profile.nip}'")

                    // Pastikan akun SSO adalah akun pengguna sendiri (profile.nip), BUKAN nama/nip atasan
                    val currentSaved = credPrefs.getString("saved_username", "") ?: ""
                    val isCorruptedWithAtasan = currentSaved.isNotBlank() && 
                        (currentSaved.equals(profile.pejabatKuaName, ignoreCase = true) || currentSaved.equals(profile.pejabatKuaNip, ignoreCase = true))

                    if ((currentSaved.isBlank() || isCorruptedWithAtasan) && profile.nip.isNotBlank()) {
                        savedUsername = profile.nip
                        credPrefs.edit().putString("saved_username", profile.nip).apply()
                        android.util.Log.d("SSOAtasanAutofill", "Akun login SSO diset ke NIP pengguna: ${profile.nip}")
                    }
                } else {
                    android.util.Log.d("SSOAtasanAutofill", "Profil TIDAK ditemukan di DB")
                }
            } catch (e: Exception) {
                android.util.Log.e("SSOAtasanAutofill", "Error baca profil: ${e.message}")
            }
        }
    }

    // Fungsi Autofill Data Atasan di halaman presensi SSO (HANYA untuk tanda tangan presensi, BUKAN form login)
    fun autofillAtasanPresensi(view: WebView?, nama: String, nip: String) {
        if (view == null || (nama.isBlank() && nip.isBlank())) return

        // PENGAMAN: Jangan pernah jalankan di halaman login SSO!
        val current = view.url ?: ""
        if (isLoginPageUrl(current)) {
            android.util.Log.d("SSOAtasanAutofill", "Dibatalkan: Halaman saat ini adalah login/auth ($current)")
            return
        }

        val escapedNama = nama.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"")
        val escapedNip  = nip.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"")

        val script = """
            (function() {
                try {
                    // PENGAMAN 1: Jika di halaman terdapat form login (input password), JANGAN sentuh!
                    if (document.querySelector('input[type="password"]')) {
                        return "SKIPPED_LOGIN_PAGE_DETECTED";
                    }

                    // PENGAMAN 2: Cek URL halaman saat ini
                    var loc = (window.location.href || '').toLowerCase();
                    if (loc.indexOf('/auth') !== -1 || loc.indexOf('login') !== -1 || loc.indexOf('signin') !== -1) {
                        return "SKIPPED_AUTH_URL";
                    }

                    var namaAtasan = '$escapedNama';
                    var nipAtasan  = '$escapedNip';

                    function dispatchEvents(el) {
                        try {
                            el.focus();
                            ['input', 'change', 'keydown', 'keyup', 'blur'].forEach(function(ev) {
                                el.dispatchEvent(new Event(ev, { bubbles: true }));
                            });
                        } catch(e) {}
                    }

                    // HTML Tanda Tangan Resmi Kementerian Agama (Format Rapi Kedinasan)
                    var officialSignatureHtml = 
                        '<div style="display:block; text-align:left; font-family: -apple-system, BlinkMacSystemFont, \'Segoe UI\', Roboto, sans-serif; color: #1e293b; line-height: 1.45; padding: 4px; max-width: 300px;">' +
                            '<div style="font-size: 13.5px; font-weight: 500; margin-bottom: 2px; display: block;">Mengetahui,</div>' +
                            '<div style="font-size: 13.5px; font-weight: 600; margin-bottom: 50px; display: block;">Atasan Langsung</div>' +
                            '<div style="font-size: 14px; font-weight: bold; text-decoration: underline; color: #0f172a; margin-bottom: 3px; display: block;">' + namaAtasan + '</div>' +
                            '<div style="font-size: 13px; font-weight: 500; color: #334155; display: block;">NIP. ' + nipAtasan + '</div>' +
                        '</div>';

                    // ── 1. Cari kontainer box kartu tanda tangan di bawah tabel presensi ──
                    var allContainers = Array.from(document.querySelectorAll('div, section, td, form, p'));
                    var signBox = allContainers.find(function(c) {
                        if (c.querySelector('input[type="password"]') || c.querySelector('table')) return false;

                        var t = (c.innerText || c.textContent || '').trim();
                        var hasSignKeywords = (t.indexOf('Mengetahui') !== -1 && t.indexOf('Atasan Langsung') !== -1) || 
                                               (namaAtasan && t.indexOf(namaAtasan) !== -1 && t.indexOf('Atasan Langsung') !== -1);
                        return hasSignKeywords && t.length < 500 && c.offsetHeight > 50 && c.offsetWidth > 150;
                    });

                    if (signBox) {
                        // Cek apakah ada input terpisah (form input nama dan NIP)
                        var separateInputs = Array.from(signBox.querySelectorAll('input:not([type="hidden"]):not([type="password"]), textarea'));
                        if (separateInputs.length >= 2) {
                            separateInputs[0].value = namaAtasan;
                            dispatchEvents(separateInputs[0]);
                            separateInputs[1].value = nipAtasan;
                            dispatchEvents(separateInputs[1]);
                            return "SUCCESS_SEPARATE_INPUTS";
                        }

                        // Cegah duplikasi jika sudah terisi dengan benar tepat satu kali
                        var currentText = (signBox.innerText || signBox.textContent || '');
                        var firstIdx = currentText.indexOf(namaAtasan);
                        var lastIdx  = currentText.lastIndexOf(namaAtasan);
                        if (firstIdx !== -1 && firstIdx === lastIdx && currentText.indexOf(nipAtasan) !== -1) {
                            return "ALREADY_PERFECTLY_FILLED";
                        }

                        // Format ulang kartu tanda tangan secara atomik & bersih (menggantikan teks berulang/placeholder)
                        signBox.removeAttribute('readonly');
                        signBox.removeAttribute('disabled');
                        signBox.style.display = 'block';
                        signBox.style.textAlign = 'left';
                        signBox.style.whiteSpace = 'normal';
                        signBox.innerHTML = officialSignatureHtml;
                        dispatchEvents(signBox);
                        return "SUCCESS_CLEAN_SIGNBOX";
                    }

                    // ── 2. Fallback: Cari elemen apapun yang memuat teks 'Atasan Langsung' atau 'Mengetahui' ──
                    var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
                    while (walker.nextNode()) {
                        var nodeVal = (walker.currentNode.nodeValue || '').trim();
                        if (nodeVal.indexOf('Atasan Langsung') !== -1 || nodeVal.indexOf('Mengetahui') !== -1) {
                            var p = walker.currentNode.parentElement;
                            if (p && !p.querySelector('input[type="password"]') && !p.querySelector('table')) {
                                var targetBox = p.closest('div.card, div[class*="card"], div[class*="box"], div[class*="signature"], section') || p.closest('div') || p;
                                if (targetBox.offsetHeight < 50 && targetBox.parentElement && targetBox.parentElement.tagName === 'DIV') {
                                    targetBox = targetBox.parentElement;
                                }
                                targetBox.style.display = 'block';
                                targetBox.style.textAlign = 'left';
                                targetBox.style.whiteSpace = 'normal';
                                targetBox.innerHTML = officialSignatureHtml;
                                dispatchEvents(targetBox);
                                return "SUCCESS_TREEWALKER";
                            }
                        }
                    }

                    return "NOT_FOUND";
                } catch(err) { return 'ERR: ' + err.message; }
            })();
        """.trimIndent()

        view.evaluateJavascript(script) { result ->
            android.util.Log.d("SSOAtasanAutofill", "Result: $result | nama=$nama | nip=$nip")
        }
    }

    // State & Penanganan Unduhan Berkas Rekap / Dokumen SSO Kemenag
    var lastDownloadUrl by remember { mutableStateOf("") }
    var lastDownloadTime by remember { mutableStateOf(0L) }

    // Fungsi Autofill Kredensial SSO Kemenag via JavaScript
    fun autofillCredentials(view: WebView?, username: String, pass: String, showToastIfEmpty: Boolean = false) {
        if (view == null) return
        if (username.isBlank() && pass.isBlank()) {
            if (showToastIfEmpty) {
                PortalSnack.show("Belum ada akun SSO tersimpan. Buka menu Kunci untuk menyimpan akun.")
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
                var passInput = document.querySelector('input[type="password"]');
                var userInput = null;

                // Prioritaskan input spesifik NIP/User/Email
                var candidateSelectors = [
                    'input[name*="nip" i]',
                    'input[id*="nip" i]',
                    'input[placeholder*="nip" i]',
                    'input[name*="user" i]',
                    'input[id*="user" i]',
                    'input[name*="email" i]',
                    'input[id*="email" i]'
                ];

                for (var i = 0; i < candidateSelectors.length; i++) {
                    var el = document.querySelector(candidateSelectors[i]);
                    if (el && el.type !== 'hidden' && el.type !== 'password' && el.type !== 'checkbox' && el.type !== 'radio') {
                        userInput = el;
                        break;
                    }
                }

                // Fallback jika belum ketemu: cari input teks sebelum password di dalam form
                if (!userInput && passInput) {
                    var form = passInput.closest('form');
                    if (form) {
                        userInput = form.querySelector('input[type="text"], input[type="email"], input:not([type="password"]):not([type="hidden"]):not([type="checkbox"]):not([type="radio"]):not([type="submit"]):not([type="button"])');
                    }
                    if (!userInput) {
                        var allInputs = Array.from(document.querySelectorAll('input:not([type="hidden"]):not([type="checkbox"]):not([type="radio"]):not([type="submit"]):not([type="button"])'));
                        var passIdx = allInputs.indexOf(passInput);
                        if (passIdx > 0) {
                            userInput = allInputs[passIdx - 1];
                        }
                    }
                }

                if (userInput && u) {
                    userInput.value = u;
                    userInput.dispatchEvent(new Event('input', { bubbles: true }));
                    userInput.dispatchEvent(new Event('change', { bubbles: true }));
                    filled = true;
                }

                if (passInput && p) {
                    passInput.value = p;
                    passInput.dispatchEvent(new Event('input', { bubbles: true }));
                    passInput.dispatchEvent(new Event('change', { bubbles: true }));
                    filled = true;
                }

                if (window.SsoCredentialBridge) {
                    window.SsoCredentialBridge.onAutofillResult(filled);
                }
            })();
        """.trimIndent()

        view.evaluateJavascript(script, null)
    }

    // Fungsi Pengunduhan Berkas Rekap / Dokumen SSO Kemenag langsung ke folder Downloads perangkat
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
                defaultPrefix = "Rekap_SSO"
            )
        }
    }

    var showExitAppDialog by remember { mutableStateOf(false) }

    var confirmClearCache by remember { mutableStateOf(false) }
    if (confirmClearCache) {
        PortalClearCacheDialog("SSO Kemenag", isDarkTheme, onConfirm = {
            confirmClearCache = false
            
                                        showMenu = false
                                        webView?.clearCache(true)
                                        WebStorage.getInstance().deleteAllData()
                                        PortalSnack.show("Cache browser SSO Kemenag berhasil dibersihkan")
                                        webView?.reload()
                                    
        }, onDismiss = { confirmClearCache = false })
    }
    // Kembali: mundur ke halaman web sebelumnya; di halaman pertama baru menawarkan keluar.
    BackHandler {
        if (webView?.canGoBack() == true) webView?.goBack() else showExitAppDialog = true
    }

    if (showExitAppDialog) {
        ModernExitDialog(
            isDarkTheme = isDarkTheme,
            webTitle = "SSO Kemenag",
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
            title = "SSO Kemenag",
            isDark = isDarkTheme,
            isLoading = isLoading,
            progress = progress,
            menuOpen = showMenu,
            onBack = { if (webView?.canGoBack() == true) webView?.goBack() else showExitAppDialog = true },
            onMenu = { showMenu = true },
            onDismissMenu = { showMenu = false },
            accent = PortalAccents.Sso,
            applyStatusBarInset = true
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
                                                        WebDownloadHelper.printWebPage(context, webView, "Rekap_Kehadiran_SSO")
                                                    })
                    PortalQuickTile(androidx.compose.material.icons.Icons.Outlined.Link, "Salin tautan", isDarkTheme, onClick = {
                                                        showMenu = false
                                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cb.setPrimaryClip(ClipData.newPlainText("SSO Kemenag URL", currentUrl.ifBlank { SSO_KEMENAG_DEFAULT_URL }))
                                                        PortalSnack.show("Tautan berhasil disalin")
                                                    })
                }
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Draw, "Kolom \"Mengetahui\"", isDarkTheme, onClick = {
                                        showMenu = false
                                        val current = webView?.url ?: ""
                                        if (isLoginPageUrl(current)) {
                                            PortalSnack.show("Fitur ini khusus untuk tanda tangan presensi/laporan (bukan login)")
                                        } else if (atasanNama.isNotBlank() || atasanNip.isNotBlank()) {
                                            autofillAtasanPresensi(webView, atasanNama, atasanNip)
                                            PortalSnack.show("Mengisi nama & NIP atasan...")
                                        } else {
                                            PortalSnack.show("Data atasan belum ada di Profil Pengguna")
                                        }
                                    })
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.OpenInBrowser, "Buka di browser", isDarkTheme, onClick = {
                                        showMenu = false
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl.ifBlank { SSO_KEMENAG_DEFAULT_URL }))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            PortalSnack.show("Tidak ada browser eksternal yang tersedia")
                                        }
                                    })
                PortalMenuDivider(isDarkTheme)
                PortalMenuRow(androidx.compose.material.icons.Icons.Outlined.Computer, "Tampilan desktop", isDarkTheme, status = if (isDesktopMode) "Aktif" else "Mati", statusOn = isDesktopMode, onClick = {
                                        showMenu = false
                                        isDesktopMode = !isDesktopMode
                                        webView?.settings?.userAgentString = if (isDesktopMode) SSO_DESKTOP_USER_AGENT else SSO_MOBILE_USER_AGENT
                                        webView?.settings?.useWideViewPort = isDesktopMode
                                        webView?.settings?.loadWithOverviewMode = isDesktopMode
                                        if (isDesktopMode) {
                                            webView?.evaluateJavascript(SSO_DESKTOP_VIEWPORT_SCRIPT, null)
                                        }
                                        webView?.reload()
                                        PortalSnack.show(if (isDesktopMode) "Beralih ke Tampilan Desktop" else "Beralih ke Tampilan Ponsel")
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
                            userAgentString = if (isDesktopMode) SSO_DESKTOP_USER_AGENT else SSO_MOBILE_USER_AGENT
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onAutofillResult(success: Boolean) {
                                    // Optional feedback
                                }
                            },
                            "SsoCredentialBridge"
                        )

                        class SsoBlobBridge {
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
                        addJavascriptInterface(SsoBlobBridge(), "WebBlobBridge")

                        // Bridge untuk cetak / Simpan sebagai PDF dari JavaScript window.print()
                        addJavascriptInterface(
                            WebDownloadHelper.WebPrintBridge(context, this, "Rekap_Kehadiran_SSO"),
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
                                        WebDownloadHelper.WebPrintBridge(context, this, "Rekap_Kehadiran_SSO"),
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
                                canGoBack = canGoBack()
                                hasError = false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                url?.let { currentUrl = it }
                                canGoBack = canGoBack()
                                isLoading = false

                                view?.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)

                                if (isDesktopMode) {
                                    view?.evaluateJavascript(SSO_DESKTOP_VIEWPORT_SCRIPT, null)
                                }

                                val isAuthPage = isLoginPageUrl(url) || isLoginPageUrl(view?.url)

                                if (isAuthPage) {
                                    // Halaman Login / Auth SSO Kemenag: Isi NIP & Password Pengguna Sendiri
                                    if (savedUsername.isNotBlank() || savedPassword.isNotBlank()) {
                                        val capturedView = view
                                        val capturedUser = savedUsername
                                        val capturedPass = savedPassword
                                        autofillCredentials(capturedView, capturedUser, capturedPass)
                                        listOf(400L, 1000L, 2000L).forEach { delay ->
                                            capturedView?.postDelayed({
                                                autofillCredentials(capturedView, capturedUser, capturedPass)
                                            }, delay)
                                        }
                                    }
                                } else {
                                    // Halaman Selain Login (misal Presensi / Rekap): Isi Tanda Tangan Atasan jika ada
                                    if (atasanNama.isNotBlank() || atasanNip.isNotBlank()) {
                                        val capturedView = view
                                        val capturedNama = atasanNama
                                        val capturedNip  = atasanNip
                                        listOf(1200L, 2500L, 5000L).forEach { delay ->
                                            capturedView?.postDelayed({
                                                val curr = capturedView.url ?: ""
                                                if (!isLoginPageUrl(curr)) {
                                                    autofillAtasanPresensi(capturedView, capturedNama, capturedNip)
                                                }
                                            }, delay)
                                        }
                                    }
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val url = request?.url?.toString() ?: return false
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
                                handler?.proceed()
                            }
                        }

                        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            startDownload(url, userAgent, contentDisposition, mimeType)
                        }

                        loadUrl(SSO_KEMENAG_DEFAULT_URL)
                        webView = this
                    })
                },
                modifier = Modifier.fillMaxSize()
            )
            }

            // Layar Error Offline
if (hasError || !isOnline) {
                PortalErrorScreen(
                    portalName = "SSO Kemenag",
                    message = com.penagaya.util.WebReliability.errorMessage(webErrorCode, isOnline),
                    isOffline = !isOnline,
                    isDark = isDarkTheme,
                    onRetry = { hasError = false; webErrorCode = null; webView?.reload() }
                )
            }
        
            PortalFillAccountButton(
                visible = savedUsername.isNotBlank() && !isLoading && !hasError && isLoginPageUrl(currentUrl),
                isDark = isDarkTheme, accent = PortalAccents.Sso,
                modifier = Modifier.align(if (lanskap()) Alignment.BottomStart else Alignment.BottomCenter)
            ) { autofillCredentials(webView, savedUsername, savedPassword, showToastIfEmpty = true) }
            PortalSnackHost(isDarkTheme, Modifier.align(Alignment.BottomCenter))
        }
    }

    // Dialog Pengingat & Autofill Akun SSO Kemenag - Modern Flat 2D (Material 3)
    if (showCredentialsDialog) {
        PortalAccountDialog(
            portalName = "SSO Kemenag",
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
                                    PortalSnack.show("Masukkan NIP/Email atau Password terlebih dahulu")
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
