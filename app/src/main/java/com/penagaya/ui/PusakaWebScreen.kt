package com.penagaya.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Criteria
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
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
import com.penagaya.util.PlaceSearchHelper
import com.penagaya.util.PlaceSearchResult
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.penagaya.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

// URL Pusaka
private const val PUSAKA_DEFAULT_URL = "https://pusaka-v3.kemenag.go.id/login"

// User-Agent Mobile & Desktop
private const val PUSAKA_MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
private const val PUSAKA_DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

// Kata Sandi Rahasia
private const val HANTU_SECRET_PASSWORD = "sambalterasi"

// Model Favorit
data class GhostFavoritePoint(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val lat: String,
    val lng: String,
    val acc: String = "3.0"
)

// Helper Sinkronisasi Lokasi ke Sistem Android (Google Maps, dll)
object SystemLocationSpoofer {
    private var spoofJob: Job? = null
    private val spooferScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun isMockLocationPermitted(context: Context): Boolean {
        // 1. Cek via AppOpsManager (Android 6.0+)
        try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            if (appOps != null) {
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION, android.os.Process.myUid(), context.packageName)
                } else {
                    @Suppress("DEPRECATION")
                    appOps.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION, android.os.Process.myUid(), context.packageName)
                }
                if (mode == AppOpsManager.MODE_ALLOWED) return true
                if (mode == AppOpsManager.MODE_ERRORED || mode == AppOpsManager.MODE_IGNORED) return false
            }
        } catch (_: Exception) {}

        // 2. Probe langsung dengan addTestProvider
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        val probeProvider = "penagaya_mock_probe"
        return try {
            try {
                locationManager.removeTestProvider(probeProvider)
            } catch (_: Exception) {}
            locationManager.addTestProvider(
                probeProvider,
                false, false, false, false, false, false, false,
                Criteria.POWER_LOW, Criteria.ACCURACY_FINE
            )
            locationManager.removeTestProvider(probeProvider)
            true
        } catch (e: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun start(
        context: Context,
        scope: CoroutineScope,
        lat: Double,
        lng: Double,
        acc: Float,
        onPermissionNeeded: () -> Unit
    ) {
        stop(context)
        val appContext = context.applicationContext
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return

        // Daftarkan semua provider termasuk FUSED (krusial untuk Google Maps & Play Services)
        val providers = buildList {
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            } else {
                add("fused")
            }
        }

        try {
            providers.forEach { provider ->
                try {
                    locationManager.removeTestProvider(provider)
                } catch (_: Exception) {}

                try {
                    val isGps = provider == LocationManager.GPS_PROVIDER
                    val isNet = provider == LocationManager.NETWORK_PROVIDER
                    locationManager.addTestProvider(
                        provider,
                        isNet,  // requiresNetwork
                        isGps,  // requiresSatellite
                        isNet,  // requiresCell
                        false,  // hasMonetaryCost
                        true,   // supportsAltitude
                        true,   // supportsSpeed
                        true,   // supportsBearing
                        Criteria.POWER_LOW,
                        Criteria.ACCURACY_FINE
                    )
                    locationManager.setTestProviderEnabled(provider, true)
                    try {
                        @Suppress("DEPRECATION")
                        locationManager.setTestProviderStatus(
                            provider,
                            android.location.LocationProvider.AVAILABLE,
                            null,
                            System.currentTimeMillis()
                        )
                    } catch (_: Exception) {}
                } catch (_: Exception) {}
            }
        } catch (e: SecurityException) {
            onPermissionNeeded()
            return
        } catch (_: Exception) {}

        // Google Play Services FusedLocationProviderClient (kunci utama kestabilan di Google Maps)
        val fusedClient = try {
            LocationServices.getFusedLocationProviderClient(appContext).apply {
                setMockMode(true)
            }
        } catch (_: Exception) {
            null
        }

        // Akurasi tinggi agar sistem tidak override dengan sinyal seluler/wifi
        val fineAcc = minOf(acc, 1.5f)

        spoofJob = spooferScope.launch {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                val nowNanos = SystemClock.elapsedRealtimeNanos()

                // 1. Suntikkan ke seluruh LocationManager providers
                providers.forEach { provider ->
                    try {
                        val mockLocation = Location(provider).apply {
                            latitude = lat
                            longitude = lng
                            altitude = 18.5
                            accuracy = fineAcc
                            time = nowMs
                            elapsedRealtimeNanos = nowNanos
                            speed = 0f
                            bearing = 0f
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                bearingAccuracyDegrees = 0.1f
                                speedAccuracyMetersPerSecond = 0.1f
                                verticalAccuracyMeters = 0.5f
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                elapsedRealtimeUncertaintyNanos = 0.0
                            }
                        }
                        locationManager.setTestProviderLocation(provider, mockLocation)
                    } catch (_: Exception) {}
                }

                // 2. Suntikkan langsung ke Google Play Services Fused Location (Google Maps)
                try {
                    val fusedLocation = Location(LocationManager.GPS_PROVIDER).apply {
                        latitude = lat
                        longitude = lng
                        altitude = 18.5
                        accuracy = fineAcc
                        time = nowMs
                        elapsedRealtimeNanos = nowNanos
                        speed = 0f
                        bearing = 0f
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            bearingAccuracyDegrees = 0.1f
                            speedAccuracyMetersPerSecond = 0.1f
                            verticalAccuracyMeters = 0.5f
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            elapsedRealtimeUncertaintyNanos = 0.0
                        }
                    }
                    fusedClient?.setMockLocation(fusedLocation)
                } catch (_: Exception) {}

                // Frekuensi agresif 200ms mencegah Google Maps loncat (rubber-banding) ke lokasi asli
                delay(200)
            }
        }
    }

    fun stop(context: Context) {
        spoofJob?.cancel()
        spoofJob = null
        val appContext = context.applicationContext
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            "fused"
        )
        locationManager?.let { lm ->
            providers.forEach { provider ->
                try {
                    lm.setTestProviderEnabled(provider, false)
                    lm.removeTestProvider(provider)
                } catch (_: Exception) {}
            }
        }
        try {
            LocationServices.getFusedLocationProviderClient(appContext).setMockMode(false)
        } catch (_: Exception) {}
    }
}


@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PusakaWebScreen(
    isDarkTheme: Boolean = false,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("pusaka_browser_prefs", Context.MODE_PRIVATE) }
    val credPrefs = remember { context.getSharedPreferences("pusaka_credentials", Context.MODE_PRIVATE) }
    val gson = remember { Gson() }

    // State Kredensial Akun Pusaka (Persisten di Mode Normal & Incognito)
    var savedUsername by remember { mutableStateOf(credPrefs.getString("saved_username", "") ?: "") }
    var savedPassword by remember { mutableStateOf(credPrefs.getString("saved_password", "") ?: "") }
    var showAccountDialog by remember { mutableStateOf(false) }

    // State browser & WebView
    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by rememberSaveable { mutableStateOf(PUSAKA_DEFAULT_URL) }
    var pageTitle by rememberSaveable { mutableStateOf("Pusaka SuperApps") }
    var isLoading by remember { mutableStateOf(true) }
    var loadingProgress by remember { mutableFloatStateOf(0f) }
    var canGoBack by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    // Mode Default: Incognito = TRUE
    var isIncognitoMode by rememberSaveable { mutableStateOf(true) }
    var isDesktopMode by rememberSaveable { mutableStateOf(false) }

    // Fitur Hantu States (Persisten & Ter-sanitasi)
    var isGhostActive by rememberSaveable {
        mutableStateOf(prefs.getBoolean("ghost_active", false))
    }
    var ghostLatitude by rememberSaveable {
        mutableStateOf(prefs.getString("ghost_lat", "-6.170275") ?: "-6.170275")
    }
    var ghostLongitude by rememberSaveable {
        mutableStateOf(prefs.getString("ghost_lng", "106.834415") ?: "106.834415")
    }
    var ghostAccuracy by rememberSaveable {
        mutableStateOf(prefs.getString("ghost_acc", "3.0") ?: "3.0")
    }
    var ghostLabel by rememberSaveable {
        val stored = prefs.getString("ghost_label", "") ?: ""
        val isSus = stored.contains("titik", ignoreCase = true) ||
                stored.contains("kemenag", ignoreCase = true) ||
                stored.contains("kanwil", ignoreCase = true) ||
                stored.contains("banteng", ignoreCase = true) ||
                stored.contains("thamrin", ignoreCase = true) ||
                stored.contains("lokasi", ignoreCase = true)
        val sanitized = if (isSus) "" else stored
        if (isSus) prefs.edit().putString("ghost_label", sanitized).apply()
        mutableStateOf(sanitized)
    }


    // Daftar Favorit: Untuk pengguna awal, kosong secara default (biarkan pengguna menitik dan membuat sendiri)
    fun loadFavorites(): List<GhostFavoritePoint> {
        val json = prefs.getString("ghost_favorites_json", null)
        if (json.isNullOrBlank()) return emptyList()

        return try {
            val type = object : TypeToken<List<GhostFavoritePoint>>() {}.type
            val parsed: List<GhostFavoritePoint>? = gson.fromJson(json, type)
            if (parsed.isNullOrEmpty()) {
                emptyList()
            } else {
                // Deteksi dan bersihkan profil bawaan lama (Profil 1, Profil 2, Profil 3) jika masih ada
                val isOldDefaultList = parsed.size == 3 &&
                        parsed.any { it.name == "Profil 1" && it.lat == "-6.170275" } &&
                        parsed.any { it.name == "Profil 2" && it.lat == "-6.216342" } &&
                        parsed.any { it.name == "Profil 3" && it.lat == "-6.186851" }

                if (isOldDefaultList) {
                    prefs.edit().remove("ghost_favorites_json").apply()
                    emptyList()
                } else {
                    var modified = false
                    val sanitizedList = parsed.mapIndexed { idx, fav ->
                        val isSus = fav.name.contains("titik", ignoreCase = true) ||
                                fav.name.contains("kemenag", ignoreCase = true) ||
                                fav.name.contains("kanwil", ignoreCase = true) ||
                                fav.name.contains("banteng", ignoreCase = true) ||
                                fav.name.contains("thamrin", ignoreCase = true) ||
                                fav.name.contains("lokasi", ignoreCase = true)
                        if (isSus) {
                            modified = true
                            fav.copy(name = "Profil ${idx + 1}")
                        } else {
                            fav
                        }
                    }
                    if (modified) {
                        prefs.edit().putString("ghost_favorites_json", gson.toJson(sanitizedList)).apply()
                    }
                    sanitizedList
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    var favoritesList by remember { mutableStateOf(loadFavorites()) }

    fun saveFavorites(list: List<GhostFavoritePoint>) {
        favoritesList = list
        prefs.edit().putString("ghost_favorites_json", gson.toJson(list)).apply()
    }

    fun getNextAvailableProfileName(favorites: List<GhostFavoritePoint>, candidate: String? = null): String {
        val cleanCandidate = candidate?.trim().orEmpty()
        if (cleanCandidate.isNotBlank() && !favorites.any { it.name.equals(cleanCandidate, ignoreCase = true) }) {
            return cleanCandidate
        }
        var counter = favorites.size + 1
        while (favorites.any { it.name.equals("Profil $counter", ignoreCase = true) }) {
            counter++
        }
        return "Profil $counter"
    }

    // State sementara untuk form Pengaturan Ciluk Ba & Penyelaras Peta
    var ghostTempLat by rememberSaveable { mutableStateOf(ghostLatitude) }
    var ghostTempLng by rememberSaveable { mutableStateOf(ghostLongitude) }
    var ghostTempAcc by rememberSaveable { mutableStateOf(ghostAccuracy) }
    var ghostTempLabel by rememberSaveable { mutableStateOf(ghostLabel) }

    // Dialog States
    var isAdvancedSettingsUnlocked by rememberSaveable {
        mutableStateOf(prefs.getBoolean("advanced_settings_unlocked", false))
    }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showGhostSettingsDialog by remember { mutableStateOf(false) }
    var showInteractiveMapDialog by remember { mutableStateOf(false) }

    LaunchedEffect(showGhostSettingsDialog) {
        if (showGhostSettingsDialog) {
            ghostTempLat = ghostLatitude
            ghostTempLng = ghostLongitude
            ghostTempAcc = ghostAccuracy
            ghostTempLabel = ghostLabel
        }
    }

    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf(false) }

    // Status Koneksi Internet
    var isConnected by remember { mutableStateOf(true) }

    // File Upload Handler
    var fileUploadCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebDownloadHelper.parseFileChooserResult(result.resultCode, result.data)
        fileUploadCallback?.onReceiveValue(uris)
        fileUploadCallback = null
    }

    // Penanganan Pengunduhan Berkas Dokumen/Rekap Pusaka langsung ke folder Downloads
    var lastDownloadUrl by remember { mutableStateOf("") }
    var lastDownloadTime by remember { mutableStateOf(0L) }

    val startDownload: (String, String?, String?, String?) -> Unit = { url, userAgent, contentDisposition, mimeType ->
        val now = System.currentTimeMillis()
        val isRecentDuplicate = (url == lastDownloadUrl && (now - lastDownloadTime) < 2500L)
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
                defaultPrefix = "Dokumen_Pusaka"
            )
        }
    }

    // Monitor Jaringan
    DisposableEffect(context) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { isConnected = true }
            override fun onLost(network: Network) { isConnected = false }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback)

        onDispose {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    // Sinkronisasi Lokasi ke Sistem & Google Maps
    val syncSystemLocation: () -> Unit = {
        if (isGhostActive) {
            val lat = ghostLatitude.toDoubleOrNull() ?: -6.170275
            val lng = ghostLongitude.toDoubleOrNull() ?: 106.834415
            val acc = ghostAccuracy.toFloatOrNull() ?: 3.0f
            SystemLocationSpoofer.start(
                context = context,
                scope = coroutineScope,
                lat = lat,
                lng = lng,
                acc = acc,
                onPermissionNeeded = {
                    // Pop-up mode pengembang tidak dimunculkan otomatis di sini agar tidak mengganggu saat layar dibuka
                }
            )
        } else {
            SystemLocationSpoofer.stop(context)
        }
    }

    // Efek ketika status aktif / koordinat berubah
    LaunchedEffect(isGhostActive, ghostLatitude, ghostLongitude, ghostAccuracy) {
        syncSystemLocation()
    }

    // Cleanup saat layar ditutup
    DisposableEffect(Unit) {
        onDispose {
            SystemLocationSpoofer.stop(context)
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

    // Helper Pengisi Otomatis Username & Password ke Formulir Login Pusaka
    fun autofillCredentials(view: WebView?, username: String, pass: String, showToastIfEmpty: Boolean = false) {
        if (view == null) return
        if (username.isEmpty() && pass.isEmpty()) {
            if (showToastIfEmpty) {
                Toast.makeText(context, "Belum ada akun tersimpan. Buka Kelola Akun untuk menyimpan.", Toast.LENGTH_SHORT).show()
            }
            return
        }

        val escapedUser = username.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")
        val escapedPass = pass.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")

        val js = """
            (function() {
                var u = '$escapedUser';
                var p = '$escapedPass';
                if (!u && !p) return false;

                function setVal(el, val) {
                    if (!el) return;
                    try {
                        el.focus();
                        var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value')?.set;
                        if (setter) {
                            setter.call(el, val);
                        } else {
                            el.value = val;
                        }
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        el.dispatchEvent(new Event('blur', { bubbles: true }));
                    } catch(e) {
                        el.value = val;
                    }
                }

                function isDateOrNonCredentialInput(el) {
                    if (!el) return true;
                    var t = (el.type || '').toLowerCase();
                    if (t === 'date' || t === 'datetime' || t === 'datetime-local' || t === 'time' || 
                        t === 'month' || t === 'week' || t === 'checkbox' || t === 'radio' || 
                        t === 'submit' || t === 'button' || t === 'file' || t === 'hidden') {
                        return true;
                    }
                    var attrs = ((el.name || '') + ' ' + (el.id || '') + ' ' + (el.placeholder || '') + ' ' + (el.className || '')).toLowerCase();
                    if (attrs.indexOf('date') !== -1 ||
                        attrs.indexOf('tanggal') !== -1 ||
                        attrs.indexOf('tgl') !== -1 ||
                        attrs.indexOf('time') !== -1 ||
                        attrs.indexOf('jam') !== -1 ||
                        attrs.indexOf('tahun') !== -1 ||
                        attrs.indexOf('bulan') !== -1 ||
                        attrs.indexOf('hari') !== -1 ||
                        attrs.indexOf('search') !== -1 ||
                        attrs.indexOf('cari') !== -1 ||
                        attrs.indexOf('picker') !== -1 ||
                        attrs.indexOf('calendar') !== -1 ||
                        attrs.indexOf('flatpickr') !== -1) {
                        return true;
                    }
                    return false;
                }

                function tryFill() {
                    var passInputs = document.querySelectorAll('input[type="password"]');
                    if (passInputs.length === 0) {
                        return false;
                    }

                    var passInput = passInputs[0];
                    var form = passInput.form || passInput.closest('form') || document;
                    var candidates = form.querySelectorAll('input[name="username"], input[name="email"], input[name*="user"], input[id*="username"], input[id*="user"], input[placeholder*="Username"], input[placeholder*="username"], input[type="text"]:not([type="hidden"]), input[type="email"]');
                    
                    var userInput = null;
                    for (var i = 0; i < candidates.length; i++) {
                        var cand = candidates[i];
                        if (cand !== passInput && !isDateOrNonCredentialInput(cand)) {
                            userInput = cand;
                            break;
                        }
                    }

                    var filled = false;
                    if (userInput && u) {
                        setVal(userInput, u);
                        filled = true;
                    }
                    if (passInput && p) {
                        setVal(passInput, p);
                        filled = true;
                    }
                    var checkboxes = form.querySelectorAll('input[type="checkbox"]');
                    for (var i = 0; i < checkboxes.length; i++) {
                        if (!checkboxes[i].checked) {
                            try { checkboxes[i].click(); } catch(e) { checkboxes[i].checked = true; }
                        }
                    }
                    return filled;
                }

                var success = tryFill();
                var attempts = 0;
                var timer = setInterval(function() {
                    attempts++;
                    if (tryFill() || attempts >= 15) {
                        clearInterval(timer);
                    }
                }, 350);

                return success;
            })();
        """.trimIndent()

        view.evaluateJavascript(js) { res ->
            if (showToastIfEmpty && res == "true") {
                Toast.makeText(context, "Akun Pusaka berhasil diisi otomatis", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Skrip Pengamat Kredensial untuk Auto-Save saat Pengguna Menekan Masuk
    val PUSAKA_CREDENTIAL_OBSERVER_SCRIPT = """
        (function() {
            if (window._pusakaObserverInstalled) return;
            window._pusakaObserverInstalled = true;

            function extractAndSave() {
                try {
                    var passInputs = document.querySelectorAll('input[type="password"]');
                    if (!passInputs || passInputs.length === 0) return;
                    var pass = passInputs[0].value;
                    if (!pass) return;

                    var userInputs = document.querySelectorAll('input[name="username"], input[name="email"], input[name*="user"], input[id*="username"], input[id*="user"], input[placeholder*="Username"], input[placeholder*="username"], input[type="text"]:not([type="hidden"])');
                    var user = "";
                    for (var i = 0; i < userInputs.length; i++) {
                        var val = (userInputs[i].value || '').trim();
                        if (val.length > 0) {
                            user = val;
                            break;
                        }
                    }

                    if (user && pass && window.PusakaCredentialBridge) {
                        window.PusakaCredentialBridge.saveCredentials(user, pass);
                    }
                } catch(e) {}
            }

            document.addEventListener('submit', function(e) {
                extractAndSave();
            }, true);

            document.addEventListener('click', function(e) {
                var t = e.target;
                if (!t) return;
                var btn = t.closest('button, [type="submit"], .btn-primary, [role="button"], a');
                if (btn) {
                    var txt = (btn.innerText || btn.textContent || '').trim().toLowerCase();
                    if (txt.indexOf('masuk') !== -1 || txt.indexOf('login') !== -1 || btn.type === 'submit') {
                        extractAndSave();
                    }
                }
            }, true);
        })();
    """.trimIndent()

    // Skrip Injeksi Anti-Deteksi untuk WebView
    val applyGhostScript: (WebView) -> Unit = { view ->
        if (isGhostActive) {
            val lat = ghostLatitude.toDoubleOrNull() ?: -6.170275
            val lng = ghostLongitude.toDoubleOrNull() ?: 106.834415
            val acc = ghostAccuracy.toDoubleOrNull() ?: 3.0

            val script = """
                (function() {
                    try {
                        const targetLat = $lat;
                        const targetLng = $lng;
                        const targetAcc = $acc;

                        function buildGhostPosition() {
                            return {
                                coords: {
                                    latitude: targetLat,
                                    longitude: targetLng,
                                    accuracy: targetAcc,
                                    altitude: 18.5,
                                    altitudeAccuracy: 1.0,
                                    heading: null,
                                    speed: null
                                },
                                timestamp: Date.now()
                            };
                        }

                        if (window.navigator && window.navigator.geolocation) {
                            const origGet = window.navigator.geolocation.getCurrentPosition ? window.navigator.geolocation.getCurrentPosition.bind(window.navigator.geolocation) : null;
                            const origWatch = window.navigator.geolocation.watchPosition ? window.navigator.geolocation.watchPosition.bind(window.navigator.geolocation) : null;

                            window.navigator.geolocation.getCurrentPosition = function(success, error, options) {
                                if (typeof success === 'function') {
                                    setTimeout(function() {
                                        try { success(buildGhostPosition()); } catch(e) {}
                                    }, 80);
                                    return;
                                }
                                if (origGet) origGet(success, error, options);
                            };

                            let watchCounter = 1000;
                            const activeWatches = {};
                            window.navigator.geolocation.watchPosition = function(success, error, options) {
                                const wid = ++watchCounter;
                                if (typeof success === 'function') {
                                    setTimeout(function() {
                                        try { success(buildGhostPosition()); } catch(e) {}
                                    }, 50);
                                    activeWatches[wid] = setInterval(function() {
                                        try { success(buildGhostPosition()); } catch(e) {}
                                    }, (options && options.maximumAge) || 2500);
                                    return wid;
                                }
                                if (origWatch) return origWatch(success, error, options);
                                return wid;
                            };

                            window.navigator.geolocation.clearWatch = function(wid) {
                                if (activeWatches[wid]) {
                                    clearInterval(activeWatches[wid]);
                                    delete activeWatches[wid];
                                }
                            };
                        }

                        if (window.navigator && window.navigator.permissions && window.navigator.permissions.query) {
                            const origQuery = window.navigator.permissions.query.bind(window.navigator.permissions);
                            window.navigator.permissions.query = function(params) {
                                if (params && params.name === 'geolocation') {
                                    return Promise.resolve({
                                        state: 'granted',
                                        name: 'geolocation',
                                        onchange: null
                                    });
                                }
                                return origQuery(params);
                            };
                        }
                    } catch(err) {}
                })();
            """.trimIndent()
            view.evaluateJavascript(script, null)
        }
    }



    var showExitAppDialog by remember { mutableStateOf(false) }

    BackHandler {
        showExitAppDialog = true
    }

    if (showExitAppDialog) {
        ModernExitDialog(
            isDarkTheme = isDarkTheme,
            webTitle = "Pusaka Kemenag",
            onDismiss = { showExitAppDialog = false },
            onConfirmExit = {
                showExitAppDialog = false
                onNavigateBack()
            }
        )
    }

    // ── WARNA HEADER & LAYAR: PREMIUM DARK TITANIUM / SLATE (TIDAK HIJAU) ──
    val headerGradient = Brush.verticalGradient(
        if (isDarkTheme) listOf(
            Color(0xFF0F172A), // Deep Slate Navy
            Color(0xFF1E293B)  // Dark Graphite Slate
        ) else listOf(
            Color(0xFFFFFFFF), // Pure Crisp White
            Color(0xFFF1F5F9)  // Subtle Light Slate
        )
    )
    val screenBg = if (isDarkTheme) Color(0xFF0A0F1D) else Color(0xFFF1F5F9)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        // ── Modern Sleek Header Bar ──
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = if (isDarkTheme) 5.dp else 3.dp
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
                            border = BorderStroke(0.8.dp, if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .size(36.dp)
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
                                    tint = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Logo Pusaka + Identitas (TANPA SUBTEXT DI BAWAHNYA AGAR CLEAN)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { webView?.loadUrl(PUSAKA_DEFAULT_URL) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(0.8.dp, if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.4f) else Color(0xFFBAE6FD), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_pusaka),
                                    contentDescription = "Logo Pusaka",
                                    modifier = Modifier.size(28.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Spacer(modifier = Modifier.width(9.dp))

                            // Hanya Judul & Badge v3 (Super Clean, Bebas Teks Ekstra)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Pusaka",
                                    color = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    letterSpacing = 0.3.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.2f) else Color(0xFFE0F2FE),
                                    border = BorderStroke(0.6.dp, if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.5f) else Color(0xFFBAE6FD))
                                ) {
                                    Text(
                                        text = "v3",
                                        color = if (isDarkTheme) Color(0xFFBAE6FD) else Color(0xFF0284C7),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        // Tombol Reload
                        Surface(
                            shape = CircleShape,
                            color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                            border = BorderStroke(0.8.dp, if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .size(36.dp)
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
                                    tint = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Tombol Kunci / Isi Akun Pusaka Cepat
                        Surface(
                            shape = CircleShape,
                            color = if (savedUsername.isNotEmpty()) {
                                if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.35f) else Color(0xFFE0F2FE)
                            } else {
                                if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                            },
                            border = BorderStroke(
                                0.8.dp,
                                if (savedUsername.isNotEmpty()) Color(0xFF38BDF8)
                                else if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (savedUsername.isNotEmpty() || savedPassword.isNotEmpty()) {
                                        autofillCredentials(webView, savedUsername, savedPassword, showToastIfEmpty = true)
                                    } else {
                                        showAccountDialog = true
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = "Isi Akun Pusaka",
                                    tint = if (savedUsername.isNotEmpty()) {
                                        if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                    } else {
                                        if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    },
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Tombol Menu Titik Tiga
                        Box {
                            Surface(
                                shape = CircleShape,
                                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                border = BorderStroke(0.8.dp, if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { showMenu = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Opsi",
                                        tint = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // ── DROPDOWN MENU ELEGAN (ADAPTIF TEMA TERANG & GELAP, TANPA HIJAU) ──
                            AnchoredDropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFFFFFF),
                                tonalElevation = 8.dp,
                                shadowElevation = if (isDarkTheme) 18.dp else 12.dp,
                                border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                modifier = Modifier.width(320.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    // ── BANNER SIMPEL PI7 STYLE ──
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color.White)
                                                        .border(0.6.dp, if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.4f) else Color(0xFFCBD5E1), RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.logo_pusaka),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(26.dp),
                                                        contentScale = ContentScale.Fit
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Pusaka SuperApps",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        text = "pusaka-v3.kemenag.go.id",
                                                        fontSize = 10.5.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                // Badge status Incognito / Normal di banner
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (isIncognitoMode) {
                                                        if (isDarkTheme) Color(0xFF0C4A6E).copy(alpha = 0.6f) else Color(0xFFE0F2FE)
                                                    } else {
                                                        if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                                                    },
                                                    border = BorderStroke(
                                                        0.6.dp,
                                                        if (isIncognitoMode) {
                                                            if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.6f) else Color(0xFFBAE6FD)
                                                        } else {
                                                            if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFCBD5E1)
                                                        }
                                                    )
                                                ) {
                                                    Text(
                                                        text = if (isIncognitoMode) "INCOGNITO" else "NORMAL",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isIncognitoMode) {
                                                            if (isDarkTheme) Color(0xFF7DD3FC) else Color(0xFF0284C7)
                                                        } else {
                                                            if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            if (isAdvancedSettingsUnlocked) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.6.dp)
                                                        .background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))

                                                // Sakelar Fitur Hantu (Warna Biru Safir & Slate)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(
                                                                if (isGhostActive) Color(0xFF2563EB).copy(alpha = 0.25f)
                                                                else (if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9))
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.ic_cilukba),
                                                            contentDescription = "Ciluk Ba",
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(9.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Ciluk Ba",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                                                        )
                                                        Text(
                                                            text = if (isGhostActive) "● Pemberitahuan: Ciluk Ba Aktif" else "○ Pemberitahuan: Ciluk Ba Nonaktif",
                                                            fontSize = 10.5.sp,
                                                            fontWeight = if (isGhostActive) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = if (isGhostActive) {
                                                                if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                            } else {
                                                                if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                            }
                                                        )
                                                    }
                                                    Switch(
                                                        checked = isGhostActive,
                                                        onCheckedChange = { checked ->
                                                            isGhostActive = checked
                                                            prefs.edit().putBoolean("ghost_active", checked).apply()
                                                            webView?.let { wv ->
                                                                applyGhostScript(wv)
                                                                wv.reload()
                                                            }
                                                            syncSystemLocation()
                                                            val msg = if (checked) "Ciluk Ba Diaktifkan" else "Ciluk Ba Dinonaktifkan"
                                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                        },
                                                        colors = SwitchDefaults.colors(
                                                            checkedThumbColor = Color.White,
                                                            checkedTrackColor = Color(0xFF2563EB),
                                                            uncheckedThumbColor = Color(0xFF94A3B8),
                                                            uncheckedTrackColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                                                        ),
                                                        modifier = Modifier.height(24.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "AKUN & PENGATURAN",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )

                                    // Item: Kelola Akun Pusaka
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
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        "Kelola Akun Pusaka",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        "Atur username & password tersimpan",
                                                        fontSize = 11.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showAccountDialog = true
                                        }
                                    )

                                    // Item: Pengingat Presensi (Senin–Jumat, kecuali libur & cuti bersama)
                                    var presensiReminderOn by remember { mutableStateOf(com.penagaya.util.PresensiReminder.isEnabled(context)) }
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF059669).copy(alpha = if (isDarkTheme) 0.2f else 0.12f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Notifications,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF059669),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Pengingat Presensi",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        "Datang 07.00 · Pulang 16.00 (Jumat 16.30)",
                                                        fontSize = 11.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                                Switch(
                                                    checked = presensiReminderOn,
                                                    onCheckedChange = {
                                                        presensiReminderOn = it
                                                        com.penagaya.util.PresensiReminder.setEnabled(context, it)
                                                    },
                                                    modifier = Modifier.scale(0.8f)
                                                )
                                            }
                                        },
                                        onClick = {
                                            presensiReminderOn = !presensiReminderOn
                                            com.penagaya.util.PresensiReminder.setEnabled(context, presensiReminderOn)
                                        }
                                    )

                                    if (isAdvancedSettingsUnlocked) {
                                        // Item: Pengaturan Ciluk Ba
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFF2563EB).copy(alpha = if (isDarkTheme) 0.2f else 0.12f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.ic_cilukba),
                                                            contentDescription = "Pengaturan Ciluk Ba",
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            "Pengaturan Ciluk Ba",
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                        )
                                                        Text(
                                                            if (isGhostActive) "Aktif: $ghostLabel" else "Konfigurasi & Preferensi",
                                                            fontSize = 11.sp,
                                                            color = if (isGhostActive) {
                                                                if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                            } else {
                                                                if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                            }
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                showGhostSettingsDialog = true
                                            }
                                        )

                                        // Item: Kunci Pengaturan Lanjutan
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFFEF4444).copy(alpha = if (isDarkTheme) 0.15f else 0.12f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Lock,
                                                            contentDescription = null,
                                                            tint = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626),
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            "Kunci Pengaturan Lanjutan",
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            color = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
                                                        )
                                                        Text(
                                                            "Sembunyikan kembali fitur Ciluk Ba",
                                                            fontSize = 11.sp,
                                                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                isAdvancedSettingsUnlocked = false
                                                prefs.edit().putBoolean("advanced_settings_unlocked", false).apply()
                                                Toast.makeText(context, "Fitur Ciluk Ba disembunyikan", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    } else {
                                        // Item: Pengaturan Lanjutan (Memerlukan sandi sambalterasi)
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
                                                            imageVector = Icons.Default.Tune,
                                                            contentDescription = null,
                                                            tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569),
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            "Pengaturan Lanjutan",
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                        )
                                                        Text(
                                                            "Konfigurasi lanjutan & preferensi sistem",
                                                            fontSize = 11.sp,
                                                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                        )
                                                    }
                                                }
                                            },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                passwordInput = ""
                                                passwordError = false
                                                showPasswordDialog = true
                                            }
                                        )
                                    }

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
                                        text = "TAMPILAN & SESI",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )

                                    // Item: Mode Incognito / Normal
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            if (isIncognitoMode) Color(0xFF0284C7).copy(alpha = if (isDarkTheme) 0.2f else 0.12f)
                                                            else (if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9))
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
                                                        color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        text = if (isIncognitoMode) "Beralih untuk simpan riwayat & sesi" else "Sesi privat tanpa jejak data",
                                                        fontSize = 11.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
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
                                                    if (isIncognitoMode) {
                                                        if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.6f) else Color(0xFFBAE6FD)
                                                    } else {
                                                        if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.4f) else Color(0xFFCBD5E1)
                                                    }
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
                                            val newMode = !isIncognitoMode
                                            isIncognitoMode = newMode
                                            if (newMode) {
                                                webView?.clearCache(true)
                                                WebStorage.getInstance().deleteAllData()
                                                CookieManager.getInstance().removeSessionCookies(null)
                                                webView?.reload()
                                                Toast.makeText(context, "Mode Incognito (Penyamaran) Aktif", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Mode Normal Aktif", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )

                                    // Item: Beralih Desktop / Mobile
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF6366F1).copy(alpha = if (isDarkTheme) 0.2f else 0.12f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (isDesktopMode) Icons.Default.Smartphone else Icons.Default.DesktopWindows,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF4F46E5),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        if (isDesktopMode) "Tampilan Mobile" else "Tampilan Desktop",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        if (isDesktopMode) "Beralih ke antarmuka HP" else "Beralih ke antarmuka PC",
                                                        fontSize = 11.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            isDesktopMode = !isDesktopMode
                                            webView?.let { wv ->
                                                wv.settings.userAgentString = if (isDesktopMode) PUSAKA_DESKTOP_USER_AGENT else PUSAKA_MOBILE_USER_AGENT
                                                wv.settings.useWideViewPort = isDesktopMode
                                                wv.settings.loadWithOverviewMode = isDesktopMode
                                                wv.reload()
                                            }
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
                                        text = "DOKUMEN & PERAWATAN",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF64748B),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )

                                    // Item: Cetak / Simpan PDF (Modern Blue/Indigo, NO GREEN!)
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF0284C7).copy(alpha = if (isDarkTheme) 0.25f else 0.12f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PictureAsPdf,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        "Cetak / Simpan PDF",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        "Simpan rekapan/dokumen sebagai berkas PDF",
                                                        fontSize = 11.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            WebDownloadHelper.printWebPage(context, webView, "Dokumen_Pusaka")
                                        }
                                    )

                                    // Item: Bersihkan Cache
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFFEF4444).copy(alpha = if (isDarkTheme) 0.2f else 0.12f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CleaningServices,
                                                        contentDescription = null,
                                                        tint = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626),
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text(
                                                        "Bersihkan Jejak & Cache",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = if (isDarkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
                                                    )
                                                    Text(
                                                        "Hapus cookies, cache & sesi",
                                                        fontSize = 11.sp,
                                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            webView?.clearCache(true)
                                            webView?.clearHistory()
                                            WebStorage.getInstance().deleteAllData()
                                            CookieManager.getInstance().removeSessionCookies(null)
                                            Toast.makeText(context, "Cache dan sesi browser berhasil dibersihkan", Toast.LENGTH_SHORT).show()
                                            webView?.reload()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isLoading) {
                        LinearProgressIndicator(
                            progress = { loadingProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = Color(0xFF38BDF8),
                            trackColor = Color(0xFF0F172A)
                        )
                    }
                }
            }
        }

        // Peringatan Offline
        AnimatedVisibility(
            visible = !isConnected,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFDC2626)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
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
                        "Koneksi internet terputus. Memeriksa kembali jaringan...",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Area WebView
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )

                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        setBackgroundColor(android.graphics.Color.WHITE)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = true
                            allowContentAccess = true
                            loadsImagesAutomatically = true
                            blockNetworkImage = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            useWideViewPort = isDesktopMode
                            loadWithOverviewMode = isDesktopMode
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            setGeolocationEnabled(true)
                            setSupportMultipleWindows(true)
                            javaScriptCanOpenWindowsAutomatically = true

                            if (isIncognitoMode) {
                                cacheMode = WebSettings.LOAD_NO_CACHE
                            } else {
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }

                            userAgentString = if (isDesktopMode) PUSAKA_DESKTOP_USER_AGENT else PUSAKA_MOBILE_USER_AGENT
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        class PusakaCredentialBridge(
                            private val onSave: (String, String) -> Unit
                        ) {
                            @JavascriptInterface
                            fun saveCredentials(username: String, pass: String) {
                                onSave(username, pass)
                            }
                        }

                        addJavascriptInterface(
                            PusakaCredentialBridge { u, p ->
                                val cleanUser = u.trim()
                                val cleanPass = p.trim()
                                if (cleanUser.isNotEmpty() && cleanPass.isNotEmpty()) {
                                    credPrefs.edit().putString("saved_username", cleanUser).putString("saved_password", cleanPass).apply()
                                    savedUsername = cleanUser
                                    savedPassword = cleanPass
                                    (context as? android.app.Activity)?.runOnUiThread {
                                        Toast.makeText(context, "Kredensial Pusaka tersimpan otomatis", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            "PusakaCredentialBridge"
                        )

                        // Bridge untuk ekstraksi unduhan blob: URL
                        class PusakaBlobBridge {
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
                        addJavascriptInterface(PusakaBlobBridge(), "WebBlobBridge")

                        // Bridge untuk cetak / Simpan sebagai PDF dari JavaScript window.print()
                        addJavascriptInterface(
                            WebDownloadHelper.WebPrintBridge(context, this, "Dokumen_Pusaka"),
                            "AndroidPrintBridge"
                        )

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadingProgress = newProgress / 100f
                                isLoading = newProgress < 100

                                if (view != null && newProgress >= 15) {
                                    applyGhostScript(view)
                                    view.evaluateJavascript(PUSAKA_CREDENTIAL_OBSERVER_SCRIPT, null)
                                    view.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                }
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                super.onReceivedTitle(view, title)
                                if (!title.isNullOrBlank() && !title.startsWith("http")) {
                                    pageTitle = title
                                }
                            }

                            override fun onGeolocationPermissionsShowPrompt(
                                origin: String?,
                                callback: GeolocationPermissions.Callback?
                            ) {
                                callback?.invoke(origin, true, false)
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?
                            ): Boolean {
                                fileUploadCallback?.onReceiveValue(null)
                                fileUploadCallback = filePathCallback

                                val intent = WebDownloadHelper.createFileChooserIntent(fileChooserParams)
                                return try {
                                    fileChooserLauncher.launch(intent)
                                    true
                                } catch (e: Exception) {
                                    fileUploadCallback?.onReceiveValue(null)
                                    fileUploadCallback = null
                                    Toast.makeText(context, "Tidak dapat membuka pemilih berkas", Toast.LENGTH_SHORT).show()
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
                                        WebDownloadHelper.WebPrintBridge(context, this, "Dokumen_Pusaka"),
                                        "AndroidPrintBridge"
                                    )
                                    setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                                        startDownload(url, userAgent, contentDisposition, mimetype)
                                    }
                                    webViewClient = object : WebViewClient() {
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
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                hasError = false
                                if (url != null) currentUrl = url
                                view?.let { applyGhostScript(it) }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                canGoBack = canGoBack()
                                if (url != null) currentUrl = url
                                view?.let {
                                    applyGhostScript(it)
                                    it.evaluateJavascript(PUSAKA_CREDENTIAL_OBSERVER_SCRIPT, null)
                                    it.evaluateJavascript(WebDownloadHelper.PRINT_INTERCEPTOR_SCRIPT, null)
                                    if (savedUsername.isNotEmpty() || savedPassword.isNotEmpty()) {
                                        autofillCredentials(it, savedUsername, savedPassword)
                                    }
                                }
                            }

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                canGoBack = canGoBack()
                                if (url != null) currentUrl = url
                                view?.let {
                                    it.evaluateJavascript(PUSAKA_CREDENTIAL_OBSERVER_SCRIPT, null)
                                    if (savedUsername.isNotEmpty() || savedPassword.isNotEmpty()) {
                                        autofillCredentials(it, savedUsername, savedPassword)
                                    }
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    hasError = true
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                val urlStr = error?.url ?: ""
                                if (urlStr.contains("kemenag.go.id")) {
                                    handler?.proceed()
                                } else {
                                    super.onReceivedSslError(view, handler, error)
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
                                if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:")) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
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
                        }

                        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            startDownload(url, userAgent, contentDisposition, mimeType)
                        }

                        loadUrl(PUSAKA_DEFAULT_URL)
                        webView = this
                    }
                },
                update = { wv -> webView = wv }
            )

            if (hasError) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = screenBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFEF4444).copy(alpha = 0.15f),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Gagal Memuat Pusaka",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Pastikan perangkat terhubung ke internet atau periksa kembali koneksi jaringan.",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                hasError = false
                                webView?.loadUrl(currentUrl)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Muat Ulang Halaman")
                        }
                    }
                }
            }
        }
    }

    // ── DIALOG KELOLA AKUN PUSAKA (SIMPAN USERNAME & PASSWORD) - Modern Flat 2D Redesign ──
    if (showAccountDialog) {
        var inputUsername by remember { mutableStateOf(savedUsername) }
        var inputPassword by remember { mutableStateOf(savedPassword) }
        var isPasswordVisible by remember { mutableStateOf(false) }

        val pusakaBlueGradient = Brush.horizontalGradient(
            listOf(
                Color(0xFF0369A1), // Ocean Blue
                Color(0xFF0284C7)  // Vibrant Sky Blue
            )
        )
        val pusakaAutofillGradient = Brush.horizontalGradient(
            listOf(
                Color(0xFF0284C7), // Sky Blue
                Color(0xFF4F46E5)  // Royal Indigo
            )
        )

        Dialog(
            onDismissRequest = { showAccountDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        1.dp,
                        if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFDDE5E0),
                        RoundedCornerShape(28.dp)
                    ),
                shape = RoundedCornerShape(28.dp),
                color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    // Header Bar with Key Squircle Icon, Bold Navy Title, and Sleek Circular Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(4.dp, RoundedCornerShape(14.dp), spotColor = Color(0xFF0284C7).copy(alpha = 0.35f))
                                .background(pusakaBlueGradient, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Text(
                            text = "Akun Pusaka SuperApps",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.5.sp,
                            color = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0))
                                .clickable { showAccountDialog = false }
                                .bouncePress(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Input 1: Username / NIP
                    OutlinedTextField(
                        value = inputUsername,
                        onValueChange = { inputUsername = it },
                        placeholder = {
                            Text(
                                text = "Username / NIP",
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                fontWeight = FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .padding(start = 6.dp, end = 2.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF0284C7),
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.7f) else Color(0xFFCBD5E1),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                            focusedTextColor = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                            unfocusedTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.9f) else Color(0xFF0F172A),
                            focusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                            unfocusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Input 2: Password
                    OutlinedTextField(
                        value = inputPassword,
                        onValueChange = { inputPassword = it },
                        placeholder = {
                            Text(
                                text = "Password Pusaka",
                                fontSize = 14.sp,
                                color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                fontWeight = FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .padding(start = 6.dp, end = 2.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        },
                        trailingIcon = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFE2E8F0))
                                    .clickable { isPasswordVisible = !isPasswordVisible }
                                    .bouncePress(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isPasswordVisible) "Sembunyikan Password" else "Lihat Password",
                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF0284C7),
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.7f) else Color(0xFFCBD5E1),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                            focusedTextColor = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                            unfocusedTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.9f) else Color(0xFF0F172A),
                            focusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                            unfocusedPlaceholderColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Prominent Banner: Isi Otomatis Sekarang
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape,
                                spotColor = Color(0xFF0284C7).copy(alpha = 0.35f)
                            )
                            .clip(CircleShape)
                            .background(pusakaAutofillGradient)
                            .clickable {
                                val u = inputUsername.trim()
                                val p = inputPassword.trim()
                                if (u.isNotBlank() || p.isNotBlank()) {
                                    credPrefs.edit().putString("saved_username", u).putString("saved_password", p).apply()
                                    savedUsername = u
                                    savedPassword = p
                                    autofillCredentials(webView, u, p)
                                    showAccountDialog = false
                                    Toast.makeText(context, "Mencoba mengisi otomatis ke form...", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Masukkan Username atau Password terlebih dahulu", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .bouncePress(),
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
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                "Isi Otomatis Sekarang (Autofill)",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action Buttons Row: Tutup & Simpan
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (savedUsername.isNotBlank() || savedPassword.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .shadow(2.dp, CircleShape, spotColor = Color(0xFFEF4444).copy(alpha = 0.25f))
                                    .background(if (isDarkTheme) Color(0xFF450A0A) else Color(0xFFFEE2E2), CircleShape)
                                    .clickable {
                                        credPrefs.edit().remove("saved_username").remove("saved_password").apply()
                                        savedUsername = ""
                                        savedPassword = ""
                                        inputUsername = ""
                                        inputPassword = ""
                                        showAccountDialog = false
                                        Toast.makeText(context, "Akun Pusaka berhasil dihapus", Toast.LENGTH_SHORT).show()
                                    }
                                    .bouncePress(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Hapus",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Bottom-left: Tutup (Ghost outline button)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8), CircleShape)
                                .clickable { showAccountDialog = false }
                                .bouncePress(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tutup",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
                            )
                        }

                        // Bottom-right: Simpan
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .shadow(4.dp, CircleShape, spotColor = Color(0xFF0284C7).copy(alpha = 0.35f))
                                .clip(CircleShape)
                                .background(pusakaBlueGradient)
                                .clickable {
                                    val u = inputUsername.trim()
                                    val p = inputPassword.trim()
                                    credPrefs.edit().putString("saved_username", u).putString("saved_password", p).apply()
                                    savedUsername = u
                                    savedPassword = p
                                    showAccountDialog = false
                                    Toast.makeText(context, "Akun Pusaka berhasil disimpan di perangkat", Toast.LENGTH_SHORT).show()
                                }
                                .bouncePress(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Simpan",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── DIALOG 1: SANDI PENGATURAN LANJUTAN (WARNA SLATE GELAP PREMIUM) ──
    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = {
                showPasswordDialog = false
                passwordInput = ""
                passwordError = false
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFF0F172A),
            tonalElevation = 6.dp,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF2563EB).copy(alpha = 0.2f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Pengaturan Lanjutan",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFFF8FAFC)
                        )
                        Text(
                            "Masukkan sandi untuk membuka fitur",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = false
                        },
                        label = { Text("Kata Sandi", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = passwordError,
                        supportingText = {
                            if (passwordError) {
                                Text("Kata sandi salah! Akses ditolak.", color = Color(0xFFF87171), fontSize = 11.sp)
                            }
                        },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            errorBorderColor = Color(0xFFEF4444)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (passwordInput == HANTU_SECRET_PASSWORD) {
                            showPasswordDialog = false
                            passwordInput = ""
                            passwordError = false
                            isAdvancedSettingsUnlocked = true
                            prefs.edit().putBoolean("advanced_settings_unlocked", true).apply()
                            Toast.makeText(context, "Pengaturan Lanjutan Terbuka", Toast.LENGTH_SHORT).show()
                        } else {
                            passwordError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Buka Akses")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPasswordDialog = false
                    passwordInput = ""
                    passwordError = false
                }) {
                    Text("Batal", color = Color(0xFF94A3B8))
                }
            }
        )
    }

    // ── DIALOG 2: PENGATURAN FITUR HANTU (WARNA SLATE GELAP ELEGAN, TANPA HIJAU, TANPA KATA TITIK UTAMA) ──
    if (showGhostSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showGhostSettingsDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFF0F172A),
            tonalElevation = 6.dp,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF2563EB).copy(alpha = 0.25f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_cilukba),
                                contentDescription = "Ciluk Ba",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "Pengaturan Ciluk Ba",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color(0xFFF8FAFC)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tombol Buka Peta Interaktif
                    Surface(
                        onClick = { showInteractiveMapDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B),
                        border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF2563EB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Map,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Buka Peta Penyelaras (Interaktif)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Field Label Profil
                    OutlinedTextField(
                        value = ghostTempLabel,
                        onValueChange = { ghostTempLabel = it },
                        label = { Text("Label Profil", color = Color(0xFF94A3B8)) },
                        placeholder = { Text("Nama profil (misal: Kantor KUA, Rumah, dll.)", color = Color(0xFF64748B), fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Field Lintang & Bujur
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ghostTempLat,
                            onValueChange = { ghostTempLat = it },
                            label = { Text("Lintang (Lat)", color = Color(0xFF94A3B8)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = ghostTempLng,
                            onValueChange = { ghostTempLng = it },
                            label = { Text("Bujur (Lng)", color = Color(0xFF94A3B8)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Field Akurasi
                    OutlinedTextField(
                        value = ghostTempAcc,
                        onValueChange = { ghostTempAcc = it },
                        label = { Text("Akurasi (Meter)", color = Color(0xFF94A3B8)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Daftar Profil Favorit
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Daftar Profil Tersimpan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE2E8F0)
                        )

                        TextButton(
                            onClick = {
                                val labelCandidate = ghostTempLabel.trim().ifBlank {
                                    getNextAvailableProfileName(favoritesList)
                                }
                                val labelToSave = if (favoritesList.any { it.name.equals(labelCandidate, ignoreCase = true) && (it.lat != ghostTempLat || it.lng != ghostTempLng) }) {
                                    getNextAvailableProfileName(favoritesList)
                                } else {
                                    labelCandidate
                                }
                                val newFav = GhostFavoritePoint(
                                    name = labelToSave,
                                    lat = ghostTempLat,
                                    lng = ghostTempLng,
                                    acc = ghostTempAcc
                                )
                                val updated = favoritesList + newFav
                                saveFavorites(updated)
                                ghostTempLabel = labelToSave
                                Toast.makeText(context, "Profil '$labelToSave' berhasil disimpan!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Simpan ke Profil", fontSize = 11.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                        }
                    }

                    // List Kartu Profil Favorit atau Tampilan Kosong
                    if (favoritesList.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B).copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color(0xFF334155).copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp, horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF0284C7).copy(alpha = 0.2f),
                                    border = BorderStroke(0.8.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    "Belum Ada Profil Tersimpan",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFFF1F5F9)
                                )
                                Text(
                                    "Buka peta interaktif di atas untuk menitik lokasi sendiri, lalu klik 'Simpan ke Profil'.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            favoritesList.forEach { fav ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF1E293B),
                                    border = BorderStroke(0.8.dp, if (ghostTempLat == fav.lat && ghostTempLng == fav.lng) Color(0xFF38BDF8) else Color(0xFF334155)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (ghostTempLat == fav.lat && ghostTempLng == fav.lng) Color(0xFFF59E0B) else Color(0xFF64748B),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                fav.name,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = Color(0xFFF8FAFC)
                                            )
                                            Text(
                                                "${fav.lat}, ${fav.lng} (±${fav.acc}m)",
                                                fontSize = 10.sp,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))

                                        Surface(
                                            onClick = {
                                                ghostTempLat = fav.lat
                                                ghostTempLng = fav.lng
                                                ghostTempAcc = fav.acc
                                                ghostTempLabel = fav.name
                                                Toast.makeText(context, "Memilih: ${fav.name}", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF2563EB).copy(alpha = 0.25f)
                                        ) {
                                            Text(
                                                "Pakai",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF38BDF8),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val updated = favoritesList.filter { it.id != fav.id }
                                                saveFavorites(updated)
                                                Toast.makeText(context, "Profil '${fav.name}' dihapus", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Hapus",
                                                tint = Color(0xFF64748B),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val labelToApply = ghostTempLabel.trim().ifBlank { "Profil Kustom" }
                        isGhostActive = true
                        ghostLatitude = ghostTempLat
                        ghostLongitude = ghostTempLng
                        ghostAccuracy = ghostTempAcc
                        ghostLabel = labelToApply

                        prefs.edit()
                            .putBoolean("ghost_active", true)
                            .putString("ghost_lat", ghostTempLat)
                            .putString("ghost_lng", ghostTempLng)
                            .putString("ghost_acc", ghostTempAcc)
                            .putString("ghost_label", labelToApply)
                            .apply()

                        showGhostSettingsDialog = false
                        webView?.let { wv ->
                            applyGhostScript(wv)
                            wv.reload()
                        }
                        syncSystemLocation()
                        Toast.makeText(context, "Ciluk Ba Diterapkan: $labelToApply", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Simpan & Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGhostSettingsDialog = false }) {
                    Text("Tutup", color = Color(0xFF94A3B8))
                }
            }
        )
    }

    // ── DIALOG 3: INTERACTIVE MAP PICKER (DESAIN INTUITIF & MODERN) ──
    if (showInteractiveMapDialog) {
        var pickedLat by remember { mutableStateOf(ghostTempLat.toDoubleOrNull() ?: ghostLatitude.toDoubleOrNull() ?: -6.170275) }
        var pickedLng by remember { mutableStateOf(ghostTempLng.toDoubleOrNull() ?: ghostLongitude.toDoubleOrNull() ?: 106.834415) }
        val initialPickedLat = remember { pickedLat }
        val initialPickedLng = remember { pickedLng }
        var autoDetectedPlaceName by remember { mutableStateOf<String?>(null) }
        var locationQuery by remember { mutableStateOf("") }
        var mapSearchTarget by remember { mutableStateOf<Pair<Double, Double>?>(null) }
        var locationResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
        var isSearchingLocation by remember { mutableStateOf(false) }
        var locationSearchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        val focusManager = LocalFocusManager.current

        LaunchedEffect(pickedLat, pickedLng) {
            kotlinx.coroutines.delay(400)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    if (Geocoder.isPresent()) {
                        val geocoder = Geocoder(context, Locale("id", "ID"))
                        @Suppress("DEPRECATION")
                        val addrs = geocoder.getFromLocation(pickedLat, pickedLng, 1)
                        if (!addrs.isNullOrEmpty()) {
                            val addr = addrs[0]
                            val premises = addr.premises.orEmpty().trim()
                            val feature = addr.featureName.orEmpty().trim()
                            val thoroughfare = addr.thoroughfare.orEmpty().trim()
                            val subLocality = addr.subLocality.orEmpty().trim()
                            val locality = addr.locality.orEmpty().trim()
                            val subAdmin = addr.subAdminArea.orEmpty().trim()
                            val rawLine = addr.getAddressLine(0).orEmpty()
                                .replace(Regex(",?\\s*Indonesia$", RegexOption.IGNORE_CASE), "")
                                .trim()
                            val firstPart = rawLine.split(",").firstOrNull().orEmpty().trim()

                            val name = when {
                                premises.isNotBlank() -> premises
                                firstPart.isNotBlank() && !firstPart.matches(Regex("^\\d+$")) &&
                                        !firstPart.equals(subAdmin, ignoreCase = true) -> firstPart
                                feature.isNotBlank() && !feature.matches(Regex("^\\d+$")) &&
                                        !feature.equals(subAdmin, ignoreCase = true) -> feature
                                thoroughfare.isNotBlank() -> thoroughfare
                                subLocality.isNotBlank() -> "Desa $subLocality"
                                locality.isNotBlank() -> "Kecamatan $locality"
                                else -> null
                            }
                            if (!name.isNullOrBlank()) {
                                autoDetectedPlaceName = name
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        val leafletCss = remember {
            try {
                context.assets.open("leaflet/leaflet.css").bufferedReader().use { it.readText() }
            } catch (e: Exception) { "" }
        }
        val leafletJs = remember {
            try {
                context.assets.open("leaflet/leaflet.js").bufferedReader().use { it.readText() }
            } catch (e: Exception) { "" }
        }

        val applyPlace: (PlaceSearchResult) -> Unit = { place ->
            pickedLat = place.latitude
            pickedLng = place.longitude
            mapSearchTarget = place.latitude to place.longitude
            locationQuery = if (place.subtitle.isNotBlank()) "${place.title}, ${place.subtitle}" else place.title
            locationResults = emptyList()
            focusManager.clearFocus()
            Toast.makeText(context, "Titik dipindahkan ke: ${place.title}", Toast.LENGTH_SHORT).show()
        }

        val performSearch: () -> Unit = {
            val query = locationQuery.trim()
            if (query.isNotBlank()) {
                focusManager.clearFocus()
                locationSearchJob?.cancel()
                // Titik peta saat ini dipakai sebagai acuan "terdekat"
                val biasLat = pickedLat
                val biasLng = pickedLng
                locationSearchJob = coroutineScope.launch {
                    isSearchingLocation = true
                    locationResults = emptyList()
                    val results = try {
                        PlaceSearchHelper.searchPlaces(context, query, biasLat, biasLng) { partial ->
                            locationResults = partial
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) { emptyList() }
                    isSearchingLocation = false
                    val single = results.singleOrNull()
                    if (single != null && single.source == PlaceSearchHelper.SOURCE_COORDINATE) {
                        applyPlace(single)
                    } else {
                        locationResults = results
                        if (results.isEmpty()) {
                            Toast.makeText(
                                context,
                                if (com.penagaya.util.MapLinkParser.isLink(query)) "Link tidak memuat titik lokasi. Coba salin koordinat dari Google Maps."
                                else "Lokasi tidak ditemukan. Coba nama kecamatan/jalan, atau tempel koordinat/link Google Maps.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }

        val getCurrentLocation: () -> Unit = {
            try {
                val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                    fusedClient.lastLocation.addOnSuccessListener { loc: Location? ->
                        if (loc != null) {
                            pickedLat = loc.latitude
                            pickedLng = loc.longitude
                            mapSearchTarget = loc.latitude to loc.longitude
                            Toast.makeText(context, "Lokasi saat ini ditemukan!", Toast.LENGTH_SHORT).show()
                        } else {
                            val locManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                            val gpsLoc = locManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                                ?: locManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                            if (gpsLoc != null) {
                                pickedLat = gpsLoc.latitude
                                pickedLng = gpsLoc.longitude
                                mapSearchTarget = gpsLoc.latitude to gpsLoc.longitude
                                Toast.makeText(context, "Lokasi saat ini ditemukan!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Tidak dapat membaca GPS. Pastikan GPS aktif.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }.addOnFailureListener {
                        Toast.makeText(context, "Gagal mendapatkan lokasi GPS", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Izin lokasi diperlukan untuk fitur ini", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal membaca lokasi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        val latStr = String.format(Locale.US, "%.6f", pickedLat)
        val lngStr = String.format(Locale.US, "%.6f", pickedLng)

        AlertDialog(
            onDismissRequest = { showInteractiveMapDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFF0F172A),
            tonalElevation = 6.dp,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0284C7).copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Pilih Koordinat Presisi",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFFF8FAFC)
                        )
                    }
                    IconButton(
                        onClick = { showInteractiveMapDialog = false },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. HUD Card: Koordinat Terpilih & Salin
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Latitude Chip
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF0369A1).copy(alpha = 0.25f),
                                    border = BorderStroke(0.6.dp, Color(0xFF0284C7).copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("LAT", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF38BDF8))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(latStr, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF1F5F9))
                                    }
                                }

                                // Longitude Chip
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF0369A1).copy(alpha = 0.25f),
                                    border = BorderStroke(0.6.dp, Color(0xFF0284C7).copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("LNG", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF38BDF8))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(lngStr, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF1F5F9))
                                    }
                                }
                            }

                            // Copy Button
                            Surface(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clip = ClipData.newPlainText("Koordinat Presisi", "$latStr, $lngStr")
                                    clipboard?.setPrimaryClip(clip)
                                    Toast.makeText(context, "Koordinat disalin: $latStr, $lngStr", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF334155).copy(alpha = 0.6f),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Salin Koordinat",
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Kotak Pencarian Alamat Terintegrasi & Rapi
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B),
                        border = BorderStroke(1.dp, if (locationQuery.isNotEmpty()) Color(0xFF38BDF8).copy(alpha = 0.5f) else Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Cari",
                                tint = if (isSearchingLocation) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            OutlinedTextField(
                                value = locationQuery,
                                onValueChange = { newValue ->
                                    val pasted = newValue.length - locationQuery.length > 6
                                    locationQuery = newValue
                                    // Koordinat / link Google Maps yang ditempel langsung diproses
                                    if (pasted && com.penagaya.util.MapLinkParser.looksLikeLocationInput(newValue)) {
                                        performSearch()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = {
                                    Text("Cari tempat, koordinat, atau link Maps", color = Color(0xFF64748B), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = Color(0xFF38BDF8),
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                )
                            )
                            if (locationQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        locationSearchJob?.cancel()
                                        isSearchingLocation = false
                                        locationQuery = ""
                                        locationResults = emptyList()
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Hapus",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Button(
                                enabled = locationQuery.isNotBlank(),
                                onClick = { performSearch() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    disabledContainerColor = Color(0xFF334155).copy(alpha = 0.5f)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                if (isSearchingLocation) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Cari", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // 3. Dropdown Hasil Pencarian (Semua hasil yang mirip/serupa ditampilkan lengkap seperti di Google Maps)
                    if (locationResults.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.2.dp, Color(0xFF0284C7).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 290.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(6.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Pilih Hasil Lokasi (${locationResults.size} ditemukan):",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF38BDF8)
                                    )
                                    IconButton(
                                        onClick = { locationResults = emptyList() },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Tutup Hasil",
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                locationResults.forEachIndexed { index, place ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = Color(0xFF334155).copy(alpha = 0.6f),
                                            thickness = 0.7.dp,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                    }

                                    val (catBgColor, catTextColor) = when (place.category) {
                                        "KUA / Instansi" -> Color(0xFF059669).copy(alpha = 0.25f) to Color(0xFF34D399)
                                        "Kantor Kemenag" -> Color(0xFF0D9488).copy(alpha = 0.25f) to Color(0xFF2DD4BF)
                                        "Kantor / Instansi" -> Color(0xFF2563EB).copy(alpha = 0.25f) to Color(0xFF60A5FA)
                                        "Tempat Ibadah" -> Color(0xFFD97706).copy(alpha = 0.25f) to Color(0xFFFBBF24)
                                        "Pendidikan" -> Color(0xFF7C3AED).copy(alpha = 0.25f) to Color(0xFFA78BFA)
                                        "Kesehatan" -> Color(0xFFE11D48).copy(alpha = 0.25f) to Color(0xFFFB7185)
                                        "Alamat Jalan" -> Color(0xFF0284C7).copy(alpha = 0.25f) to Color(0xFF38BDF8)
                                        "Kelurahan / Desa" -> Color(0xFF475569).copy(alpha = 0.35f) to Color(0xFFCBD5E1)
                                        "Kecamatan" -> Color(0xFF334155).copy(alpha = 0.5f) to Color(0xFF94A3B8)
                                        else -> Color(0xFF334155).copy(alpha = 0.35f) to Color(0xFF94A3B8)
                                    }

                                    Surface(
                                        onClick = { applyPlace(place) },
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = catBgColor,
                                                border = BorderStroke(0.8.dp, catTextColor.copy(alpha = 0.5f)),
                                                modifier = Modifier.padding(top = 2.dp).size(28.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Place,
                                                        contentDescription = null,
                                                        tint = catTextColor,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                // Badge Kategori & Sumber
                                                if (place.category.isNotBlank()) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = catBgColor,
                                                            border = BorderStroke(0.5.dp, catTextColor.copy(alpha = 0.4f))
                                                        ) {
                                                            Text(
                                                                text = place.category,
                                                                color = catTextColor,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                        val distLabel = place.distanceKm?.let { d ->
                                                            if (d < 1) "${(d * 1000).toInt()} m"
                                                            else if (d < 10) String.format(Locale("id", "ID"), "%.1f km", d)
                                                            else "${d.toInt()} km"
                                                        }
                                                        if (place.source.isNotBlank() || distLabel != null) {
                                                            Text(
                                                                text = listOfNotNull(place.source.ifBlank { null }, distLabel).joinToString(" • ", prefix = "• "),
                                                                color = Color(0xFF64748B),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                }

                                                // Nama Tempat Spesifik (Title)
                                                Text(
                                                    place.title,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                // Detail Alamat Jalan Presisi jika ada
                                                if (place.roadAddress.isNotBlank() && !place.title.contains(place.roadAddress, ignoreCase = true)) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        place.roadAddress,
                                                        color = Color(0xFFE2E8F0),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                // Hirarki Wilayah (Subtitle)
                                                if (place.subtitle.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        place.subtitle,
                                                        color = Color(0xFF94A3B8),
                                                        fontSize = 11.sp,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Area Peta Interaktif dengan Petunjuk & Floating Button GPS
                    val mapHtml = remember(pickedLat, pickedLng, leafletCss, leafletJs) {
                        buildString {
                            append("<!DOCTYPE html><html><head><meta charset='utf-8'/>")
                            append("<meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'/>")
                            append("<style>")
                            append(leafletCss)
                            append("""
                                html, body {
                                    width: 100%;
                                    height: 100%;
                                    margin: 0;
                                    padding: 0;
                                    background: #0f172a;
                                    overflow: hidden;
                                    -webkit-user-select: none;
                                    user-select: none;
                                }
                                #map {
                                    width: 100%;
                                    height: 100%;
                                    min-height: 250px;
                                    background: #0f172a;
                                }
                                .leaflet-control-attribution { display: none !important; }
                                .custom-pin {
                                    width: 34px;
                                    height: 34px;
                                    position: relative;
                                }
                                .pin-head {
                                    width: 24px;
                                    height: 24px;
                                    border-radius: 50% 50% 50% 0;
                                    background: #0284c7;
                                    position: absolute;
                                    transform: rotate(-45deg);
                                    left: 5px;
                                    top: 0px;
                                    border: 2.5px solid #ffffff;
                                    box-shadow: 0 4px 10px rgba(0,0,0,0.6);
                                }
                                .pin-head::after {
                                    content: '';
                                    width: 8px;
                                    height: 8px;
                                    margin: 5.5px 0 0 5.5px;
                                    background: #ffffff;
                                    position: absolute;
                                    border-radius: 50%;
                                }
                                .pin-pulse {
                                    background: rgba(2, 132, 199, 0.5);
                                    border-radius: 50%;
                                    height: 14px;
                                    width: 14px;
                                    position: absolute;
                                    left: 10px;
                                    top: 20px;
                                    transform: rotateX(60deg);
                                    box-shadow: 0 0 8px #0284c7;
                                }
                            </style></head><body><div id='map'></div><script>
                            """)
                            append(leafletJs)
                            append("</script><script>")
                            append("""
                                var initLat = $latStr;
                                var initLng = $lngStr;

                                var map = L.map('map', { 
                                    center: [initLat, initLng],
                                    zoom: 16,
                                    zoomControl: true,
                                    attributionControl: false
                                });

                                var googleTile = L.tileLayer('https://mt{s}.google.com/vt/lyrs=m&hl=id&x={x}&y={y}&z={z}', {
                                    maxZoom: 20,
                                    subdomains: ['0','1','2','3']
                                }).addTo(map);

                                var osmTile = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                                    maxZoom: 19
                                });

                                googleTile.on('tileerror', function() {
                                    if (!map.hasLayer(osmTile)) {
                                        osmTile.addTo(map);
                                    }
                                });

                                var pinIcon = L.divIcon({
                                    className: 'custom-pin',
                                    html: '<div class="pin-head"></div><div class="pin-pulse"></div>',
                                    iconSize: [34, 34],
                                    iconAnchor: [17, 30]
                                });

                                var marker = L.marker([initLat, initLng], { 
                                    draggable: true,
                                    icon: pinIcon
                                }).addTo(map);

                                function send(lat, lng) {
                                    if (window.AndroidMapBridge && window.AndroidMapBridge.onPointChanged) {
                                        window.AndroidMapBridge.onPointChanged(lat, lng);
                                    }
                                }

                                marker.on('drag', function(e) {
                                    var pos = marker.getLatLng();
                                    send(pos.lat, pos.lng);
                                });

                                marker.on('dragend', function(e) {
                                    var pos = marker.getLatLng();
                                    map.panTo(pos);
                                    send(pos.lat, pos.lng);
                                });

                                map.on('click', function(e) {
                                    marker.setLatLng(e.latlng);
                                    map.panTo(e.latlng);
                                    send(e.latlng.lat, e.latlng.lng);
                                });

                                window.moveToPoint = function(lat, lng) {
                                    marker.setLatLng([lat, lng]);
                                    if (map.flyTo) {
                                        map.flyTo([lat, lng], Math.max(map.getZoom(), 16), { duration: 1.0 });
                                    } else {
                                        map.setView([lat, lng], Math.max(map.getZoom(), 16));
                                    }
                                };

                                function refreshSize() {
                                    if (map) map.invalidateSize(true);
                                }
                                window.addEventListener('resize', refreshSize);
                                setTimeout(refreshSize, 100);
                                setTimeout(refreshSize, 300);
                                setTimeout(refreshSize, 600);
                                setTimeout(refreshSize, 1200);
                            </script></body></html>
                            """)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.2.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(android.graphics.Color.parseColor("#0F172A"))
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.allowFileAccess = true
                                    settings.allowContentAccess = true
                                    settings.setSupportZoom(true)
                                    settings.builtInZoomControls = false
                                    settings.displayZoomControls = false
                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                    settings.userAgentString = "Mozilla/5.0 (Linux; Android 13; Mobile) PenagayaApp/1.0"

                                    setOnTouchListener { v, _ ->
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                        false
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                                            handler?.proceed()
                                        }
                                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                            super.onReceivedError(view, request, error)
                                        }
                                    }
                                    webChromeClient = WebChromeClient()

                                    addJavascriptInterface(object {
                                        @JavascriptInterface
                                        fun onPointChanged(lat: Double, lng: Double) {
                                            Handler(Looper.getMainLooper()).post {
                                                pickedLat = lat
                                                pickedLng = lng
                                            }
                                        }
                                    }, "AndroidMapBridge")

                                    loadDataWithBaseURL("https://www.google.com", mapHtml, "text/html", "UTF-8", null)
                                }
                            },
                            update = { view ->
                                mapSearchTarget?.let { (lat, lng) ->
                                    val latValue = String.format(Locale.US, "%.6f", lat)
                                    val lngValue = String.format(Locale.US, "%.6f", lng)
                                    view.evaluateJavascript("if (window.moveToPoint) window.moveToPoint($latValue, $lngValue);", null)
                                    mapSearchTarget = null
                                }
                            }
                        )

                        // Petunjuk Intuitif Melayang (Hint Overlay)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.88f),
                            border = BorderStroke(0.6.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    "Ketuk peta atau geser pin untuk atur titik",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        // Floating Action Button: Lokasi Saat Ini (GPS)
                        Surface(
                            onClick = { getCurrentLocation() },
                            shape = CircleShape,
                            color = Color(0xFF0F172A).copy(alpha = 0.92f),
                            border = BorderStroke(1.2.dp, Color(0xFF38BDF8)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = "Lokasi Saya",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val formattedLat = String.format(Locale.US, "%.6f", pickedLat)
                        val formattedLng = String.format(Locale.US, "%.6f", pickedLng)
                        ghostLatitude = formattedLat
                        ghostLongitude = formattedLng
                        ghostTempLat = formattedLat
                        ghostTempLng = formattedLng

                        val currentLabel = ghostTempLabel.trim()
                        val isMatchingFavorite = favoritesList.any { it.name.equals(currentLabel, ignoreCase = true) }
                        val hasMovedLocation = kotlin.math.abs(pickedLat - initialPickedLat) > 0.00005 || kotlin.math.abs(pickedLng - initialPickedLng) > 0.00005

                        val newProfileLabel = if (isMatchingFavorite || hasMovedLocation || currentLabel.isBlank()) {
                            val searchCandidate = if (locationQuery.isNotBlank()) {
                                locationQuery.substringBefore(",").trim()
                            } else null

                            val detectedCandidate = when {
                                !searchCandidate.isNullOrBlank() && !favoritesList.any { it.name.equals(searchCandidate, ignoreCase = true) } -> searchCandidate
                                !autoDetectedPlaceName.isNullOrBlank() && !favoritesList.any { it.name.equals(autoDetectedPlaceName, ignoreCase = true) } -> autoDetectedPlaceName
                                else -> null
                            }

                            if (!detectedCandidate.isNullOrBlank()) {
                                detectedCandidate
                            } else {
                                getNextAvailableProfileName(favoritesList)
                            }
                        } else {
                            currentLabel
                        }

                        ghostLabel = newProfileLabel
                        ghostTempLabel = newProfileLabel

                        prefs.edit()
                            .putString("ghost_lat", formattedLat)
                            .putString("ghost_lng", formattedLng)
                            .putString("ghost_label", newProfileLabel)
                            .apply()
                        showInteractiveMapDialog = false
                        Toast.makeText(context, "Koordinat diselaraskan ke: $newProfileLabel", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Terapkan Koordinat Ini", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            },
            dismissButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tombol Buka di Google Maps (Sekunder Elegan)
                    OutlinedButton(
                        onClick = {
                            val gmmIntentUri = Uri.parse("geo:$pickedLat,$pickedLng?q=$pickedLat,$pickedLng(Lokasi+Presisi)")
                            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
                                setPackage("com.google.android.apps.maps")
                            }
                            try {
                                context.startActivity(mapIntent)
                            } catch (e: Exception) {
                                try {
                                    val fallbackIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.google.com/maps/search/?api=1&query=$pickedLat,$pickedLng")
                                    )
                                    context.startActivity(fallbackIntent)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Tidak dapat membuka Google Maps", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF38BDF8)),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Maps", fontSize = 11.5.sp)
                    }

                    TextButton(
                        onClick = { showInteractiveMapDialog = false },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Batal", color = Color(0xFF94A3B8), fontSize = 12.5.sp)
                    }
                }
            }
        )
    }
}

