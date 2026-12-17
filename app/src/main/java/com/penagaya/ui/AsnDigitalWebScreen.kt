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

// Script JS Viewport Desktop
private const val ASN_DESKTOP_VIEWPORT_SCRIPT = """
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
fun AsnDigitalWebScreen(
    isDarkTheme: Boolean,
    onNavigateBack: () -> Unit
) {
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
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Belum ada akun tersimpan. Buka menu Kunci untuk menyimpan akun.", Toast.LENGTH_SHORT).show()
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

    var showExitAppDialog by remember { mutableStateOf(false) }

    BackHandler {
        showExitAppDialog = true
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
        // Modern Top Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = if (isDarkTheme) 4.dp else 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerGradient)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    contentDescription = "Kembali",
                                    tint = headerText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Logo BKN & Judul
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { webView?.loadUrl(ASN_DIGITAL_DEFAULT_URL) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(0.8.dp, headerBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_bkn),
                                    contentDescription = "Logo BKN",
                                    modifier = Modifier.size(26.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Spacer(modifier = Modifier.width(9.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ASN Digital",
                                    color = headerText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.5.sp,
                                    letterSpacing = 0.3.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFFE0F2FE),
                                    border = BorderStroke(0.6.dp, if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.5f) else Color(0xFF7DD3FC))
                                ) {
                                    Text(
                                        text = "BKN",
                                        color = if (isDarkTheme) Color(0xFFBAE6FD) else Color(0xFF0369A1),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        // Toggle Mode Desktop
                        IconButton(
                            onClick = {
                                isDesktopMode = !isDesktopMode
                                webView?.settings?.userAgentString = if (isDesktopMode) ASN_DESKTOP_USER_AGENT else ASN_MOBILE_USER_AGENT
                                webView?.settings?.useWideViewPort = isDesktopMode
                                webView?.settings?.loadWithOverviewMode = isDesktopMode
                                if (isDesktopMode) {
                                    webView?.evaluateJavascript(ASN_DESKTOP_VIEWPORT_SCRIPT, null)
                                }
                                webView?.reload()
                                Toast.makeText(
                                    context,
                                    if (isDesktopMode) "Beralih ke Tampilan Desktop" else "Beralih ke Tampilan Ponsel",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = if (isDesktopMode) Icons.Default.DesktopWindows else Icons.Default.Smartphone,
                                contentDescription = "Mode Tampilan",
                                tint = if (isDesktopMode) Color(0xFF0284C7) else headerSubtext,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Kunci / Kredensial Akun
                        IconButton(
                            onClick = {
                                dialogUsername = savedUsername
                                dialogPassword = savedPassword
                                showCredentialsDialog = true
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = "Akun BKN",
                                tint = if (savedUsername.isNotBlank()) Color(0xFF0284C7) else headerSubtext,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Muat Ulang
                        IconButton(
                            onClick = { webView?.reload() },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Muat Ulang",
                                tint = headerSubtext,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Menu Lainnya
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .bouncePress()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Pilihan Lainnya",
                                    tint = headerSubtext,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnchoredDropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFFFFFF),
                                tonalElevation = 8.dp,
                                shadowElevation = if (isDarkTheme) 18.dp else 12.dp,
                                border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                modifier = Modifier.width(300.dp)
                            ) {
                                val itemTitleColor = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                val itemSubtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)

                                // Header Mini Menu: Judul Portal + Badge Incognito Status
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "MENU ASN DIGITAL",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.sp,
                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isIncognitoMode) {
                                            if (isDarkTheme) Color(0xFF0369A1).copy(alpha = 0.35f) else Color(0xFFE0F2FE)
                                        } else {
                                            if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                        },
                                        border = BorderStroke(
                                            0.6.dp,
                                            if (isIncognitoMode) Color(0xFF38BDF8)
                                            else if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)
                                        )
                                    ) {
                                        Text(
                                            text = if (isIncognitoMode) "INCOGNITO" else "NORMAL",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isIncognitoMode) {
                                                if (isDarkTheme) Color(0xFF7DD3FC) else Color(0xFF0284C7)
                                            } else {
                                                if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .height(0.8.dp)
                                        .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "AKUN & PRIVASI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                                )

                                // Item 1: Mode Incognito / Normal
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isIncognitoMode) {
                                                            if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFFE0F2FE)
                                                        } else {
                                                            if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9)
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isIncognitoMode) Icons.Default.Security else Icons.Default.VisibilityOff,
                                                    contentDescription = null,
                                                    tint = if (isIncognitoMode) {
                                                        if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                    } else {
                                                        if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    },
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = if (isIncognitoMode) "Mode Normal" else "Mode Incognito",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = if (isIncognitoMode) "Beralih untuk simpan riwayat & sesi" else "Sesi privat tanpa jejak data",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor
                                                )
                                            }
                                        }
                                    },
                                    trailingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isIncognitoMode) {
                                                if (isDarkTheme) Color(0xFF0369A1).copy(alpha = 0.35f) else Color(0xFFE0F2FE)
                                            } else {
                                                if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFF1F5F9)
                                            },
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (isIncognitoMode) Color(0xFF38BDF8)
                                                else if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.4f) else Color(0xFFCBD5E1)
                                            )
                                        ) {
                                            Text(
                                                text = if (isIncognitoMode) "Aktif" else "Normal",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isIncognitoMode) {
                                                    if (isDarkTheme) Color(0xFF7DD3FC) else Color(0xFF0284C7)
                                                } else {
                                                    if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF64748B)
                                                },
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        toggleIncognitoMode()
                                    }
                                )

                                // Item 2: Kelola Akun Login & Isi Otomatis
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isDarkTheme) Color(0xFF3B82F6).copy(alpha = 0.2f) else Color(0xFFEFF6FF)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.VpnKey,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF60A5FA) else Color(0xFF2563EB),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Kelola Akun Login",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = if (savedUsername.isNotBlank()) "Tersimpan: $savedUsername" else "Simpan NIP & Password untuk autofill",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    },
                                    trailingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (savedUsername.isNotBlank()) {
                                                if (isDarkTheme) Color(0xFF1E3A8A).copy(alpha = 0.4f) else Color(0xFFDBEAFE)
                                            } else {
                                                if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFF1F5F9)
                                            },
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (savedUsername.isNotBlank()) Color(0xFF60A5FA)
                                                else if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.4f) else Color(0xFFCBD5E1)
                                            )
                                        ) {
                                            Text(
                                                text = if (savedUsername.isNotBlank()) "Siap" else "Kosong",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (savedUsername.isNotBlank()) {
                                                    if (isDarkTheme) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                                                } else {
                                                    if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                },
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        dialogUsername = savedUsername
                                        dialogPassword = savedPassword
                                        showCredentialsDialog = true
                                    }
                                )

                                // Divider Sekat Kelompok
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .height(0.8.dp)
                                        .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "TAMPILAN & DOKUMEN",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                                )

                                // Item 3: Tampilan Desktop / Ponsel
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (isDesktopMode) {
                                                            if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFFE0F2FE)
                                                        } else {
                                                            if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9)
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isDesktopMode) Icons.Default.DesktopWindows else Icons.Default.Smartphone,
                                                    contentDescription = null,
                                                    tint = if (isDesktopMode) {
                                                        if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                    } else {
                                                        if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    },
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = if (isDesktopMode) "Tampilan Desktop" else "Tampilan Ponsel",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = if (isDesktopMode) "Beralih ke format layar ponsel" else "Beralih ke format layar PC",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor
                                                )
                                            }
                                        }
                                    },
                                    trailingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isDesktopMode) {
                                                if (isDarkTheme) Color(0xFF0369A1).copy(alpha = 0.35f) else Color(0xFFE0F2FE)
                                            } else {
                                                if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFF1F5F9)
                                            },
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (isDesktopMode) Color(0xFF38BDF8)
                                                else if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.4f) else Color(0xFFCBD5E1)
                                            )
                                        ) {
                                            Text(
                                                text = if (isDesktopMode) "Desktop" else "Ponsel",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDesktopMode) {
                                                    if (isDarkTheme) Color(0xFF7DD3FC) else Color(0xFF0284C7)
                                                } else {
                                                    if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF64748B)
                                                },
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        isDesktopMode = !isDesktopMode
                                        webView?.settings?.userAgentString = if (isDesktopMode) ASN_DESKTOP_USER_AGENT else ASN_MOBILE_USER_AGENT
                                        webView?.settings?.useWideViewPort = isDesktopMode
                                        webView?.settings?.loadWithOverviewMode = isDesktopMode
                                        if (isDesktopMode) {
                                            webView?.evaluateJavascript(ASN_DESKTOP_VIEWPORT_SCRIPT, null)
                                        }
                                        webView?.reload()
                                        Toast.makeText(
                                            context,
                                            if (isDesktopMode) "Beralih ke Tampilan Desktop" else "Beralih ke Tampilan Ponsel",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )

                                // Item: Cetak / Simpan PDF (Save as PDF)
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isDarkTheme) Color(0xFFEF4444).copy(alpha = 0.2f) else Color(0xFFFEF2F2)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PictureAsPdf,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Cetak / Simpan PDF",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = "Simpan dokumen atau rekapan sebagai berkas PDF",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor
                                                )
                                            }
                                        }
                                    },
                                    trailingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isDarkTheme) Color(0xFF7F1D1D).copy(alpha = 0.4f) else Color(0xFFFEE2E2),
                                            border = BorderStroke(0.6.dp, if (isDarkTheme) Color(0xFFF87171).copy(alpha = 0.6f) else Color(0xFFFCA5A5))
                                        ) {
                                            Text(
                                                text = "PDF",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        WebDownloadHelper.printWebPage(context, webView, "Dokumen_ASN")
                                    }
                                )

                                // Divider Sekat Kelompok
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .height(0.8.dp)
                                        .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "TAUTAN & PEMELIHARAAN",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                                )

                                // Item 4: Buka di Browser Eksternal
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.OpenInNew,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Buka di Browser Eksternal",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = "Buka halaman ini di Chrome / browser luar",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl.ifBlank { ASN_DIGITAL_DEFAULT_URL }))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Tidak ada browser eksternal yang tersedia", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )

                                // Item 5: Salin Tautan Halaman
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Salin Tautan Halaman",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = "Salin URL aktif ke clipboard",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("ASN Digital URL", currentUrl.ifBlank { ASN_DIGITAL_DEFAULT_URL }))
                                        Toast.makeText(context, "Tautan berhasil disalin", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                // Item 6: Bersihkan Cache Web
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CleaningServices,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Bersihkan Cache & Riwayat",
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = itemTitleColor
                                                )
                                                Text(
                                                    text = "Hapus data web untuk segarkan halaman",
                                                    fontSize = 11.sp,
                                                    color = itemSubtitleColor
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showMenu = false
                                        webView?.clearCache(true)
                                        WebStorage.getInstance().deleteAllData()
                                        Toast.makeText(context, "Cache browser ASN Digital berhasil dibersihkan", Toast.LENGTH_SHORT).show()
                                        webView?.reload()
                                    }
                                )
                            }
                        }
                    }

                    // Progress Bar saat Memuat
                    if (isLoading) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = Color(0xFF0284C7),
                            trackColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }

        // Peringatan Offline
        AnimatedVisibility(
            visible = !isOnline,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                color = Color(0xFFB91C1C),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Koneksi internet terputus",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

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
                                    view?.evaluateJavascript(ASN_DESKTOP_VIEWPORT_SCRIPT, null)
                                }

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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFE11D48),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Gagal Memuat ASN Digital",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = com.penagaya.util.WebReliability.errorMessage(webErrorCode, isOnline),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                hasError = false
                                webView?.reload()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Coba Muat Ulang", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Dialog Pengingat & Autofill Akun ASN Digital (BKN) - Modern Flat 2D (Material 3)
    if (showCredentialsDialog) {
        val brandColor = Color(0xFF0284C7)
        val brandGradient = Brush.horizontalGradient(listOf(Color(0xFF0369A1), Color(0xFF0284C7)))
        val autofillGradient = Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5)))

        Dialog(
            onDismissRequest = { showCredentialsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 420.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(28.dp),
                        spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.5f else 0.12f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.7f) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(28.dp)
                    ),
                shape = RoundedCornerShape(28.dp),
                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF8FAFC)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Header Bar with Squircle Icon, Title, and Sleek Circular Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Flat Squircle Icon (Rich dark royal blue to sky blue)
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(brandGradient, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Akun ASN Digital (BKN)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                            )
                        }

                        // Sleek circular semi-transparent 'X' (close) button
                        IconButton(
                            onClick = { showCredentialsDialog = false },
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                    CircleShape
                                )
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Input NIP / Username (Flat pill-like RoundedCornerShape with circular badge icon)
                    OutlinedTextField(
                        value = dialogUsername,
                        onValueChange = { dialogUsername = it },
                        label = { Text("NIP / Username BKN", fontSize = 13.sp) },
                        placeholder = { Text("Masukkan NIP BKN Anda...", fontSize = 13.sp) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(brandColor.copy(alpha = 0.10f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = brandColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = brandColor,
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color.White,
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.7f) else Color.White,
                            focusedLabelColor = brandColor,
                            unfocusedLabelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            focusedTextColor = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                            unfocusedTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.9f) else Color(0xFF0F172A),
                            focusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                            unfocusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Input Password (Flat pill-like RoundedCornerShape with circular badge & eye toggle)
                    OutlinedTextField(
                        value = dialogPassword,
                        onValueChange = { dialogPassword = it },
                        label = { Text("Password BKN", fontSize = 13.sp) },
                        placeholder = { Text("Masukkan Password BKN...", fontSize = 13.sp) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(brandColor.copy(alpha = 0.10f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = brandColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { isPasswordVisible = !isPasswordVisible },
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(
                                        if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f),
                                        CircleShape
                                    )
                                    .bouncePress()
                            ) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isPasswordVisible) "Sembunyikan Password" else "Lihat Password",
                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = brandColor,
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color.White,
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.7f) else Color.White,
                            focusedLabelColor = brandColor,
                            unfocusedLabelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                            focusedTextColor = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                            unfocusedTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.9f) else Color(0xFF0F172A),
                            focusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                            unfocusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Vibrant Action Pill Banner: Isi Otomatis Sekarang (Autofill)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(8.dp, CircleShape, spotColor = brandColor.copy(alpha = 0.35f))
                            .background(autofillGradient, CircleShape)
                            .bouncePress()
                            .clickable {
                                val u = dialogUsername.trim()
                                val p = dialogPassword.trim()
                                if (u.isNotBlank() || p.isNotBlank()) {
                                    credPrefs.edit().putString("saved_username", u).putString("saved_password", p).apply()
                                    savedUsername = u
                                    savedPassword = p
                                    autofillCredentials(webView, u, p, showToastIfEmpty = true)
                                    showCredentialsDialog = false
                                    Toast.makeText(context, "Mencoba mengisi otomatis ke form...", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Masukkan NIP/Username atau Password terlebih dahulu", Toast.LENGTH_SHORT).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Isi Otomatis Sekarang (Autofill)",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Secondary Action Row: Hapus (if saved), Tutup, Simpan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (savedUsername.isNotBlank() || savedPassword.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    credPrefs.edit().remove("saved_username").remove("saved_password").apply()
                                    savedUsername = ""
                                    savedPassword = ""
                                    dialogUsername = ""
                                    dialogPassword = ""
                                    showCredentialsDialog = false
                                    Toast.makeText(context, "Kredensial berhasil dihapus", Toast.LENGTH_SHORT).show()
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFFEF4444).copy(alpha = 0.08f),
                                    contentColor = Color(0xFFEF4444)
                                ),
                                modifier = Modifier
                                    .size(46.dp)
                                    .bouncePress(),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                            }
                        }

                        // Ghost outline 'Tutup' button
                        OutlinedButton(
                            onClick = { showCredentialsDialog = false },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .bouncePress(),
                            border = BorderStroke(1.2.dp, if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
                            )
                        ) {
                            Text("Tutup", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }

                        // Vibrant Capsule 'Simpan' button
                        Button(
                            onClick = {
                                val u = dialogUsername.trim()
                                val p = dialogPassword.trim()
                                credPrefs.edit().putString("saved_username", u).putString("saved_password", p).apply()
                                savedUsername = u
                                savedPassword = p
                                showCredentialsDialog = false
                                Toast.makeText(context, "Kredensial berhasil disimpan di perangkat", Toast.LENGTH_SHORT).show()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(46.dp)
                                .shadow(6.dp, CircleShape, spotColor = brandColor.copy(alpha = 0.3f))
                                .background(brandGradient, CircleShape)
                                .bouncePress(),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Simpan", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
