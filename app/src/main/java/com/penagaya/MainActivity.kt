package com.penagaya

import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.penagaya.data.database.PenagayaDatabase
import com.penagaya.data.repository.PenagayaRepository
import com.penagaya.ui.MainScreen
import com.penagaya.ui.isBitmapDark
import com.penagaya.ui.theme.PenagayaTheme
import com.penagaya.viewmodel.MainViewModel
import com.penagaya.viewmodel.MainViewModelFactory
import com.penagaya.util.Logger
import kotlinx.coroutines.delay
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.penagaya.R
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory

class MainActivity : ComponentActivity() {

    private val database by lazy { PenagayaDatabase.getDatabase(this) }
    private val repository by lazy { PenagayaRepository(database.userProfileDao(), database.activityDao(), database.noteDao()) }
    private val viewModel: MainViewModel by viewModels { MainViewModelFactory(repository, applicationContext) }

    /**
     * Mesin WebView (Chromium) dimuat sekali saat beranda sudah tenang. Tanpa ini, ketukan pertama pada layanan web
     * (e-PA, Pusaka, ASN Digital, dll.) membuat layar membeku sejenak di HP kelas menengah karena Chromium baru dimuat.
     */
    private fun warmUpWebView() {
        window.decorView.postDelayed({
            android.os.Looper.myQueue().addIdleHandler {
                if (!isFinishing && !isDestroyed) runCatching { android.webkit.WebView(applicationContext).destroy() }
                false
            }
        }, 2500)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            Logger.info("MainActivity onCreate started")

            val sharedPreferences = getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
            // Tambahan: load custom wallpaper URI dari penagaya_prefs
            val wallpaperPrefs = getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE)
            val customWallpaperUri = wallpaperPrefs.getString("custom_wallpaper_uri", null)
            if (customWallpaperUri != null) {
                viewModel.setCustomWallpaperUri(customWallpaperUri)
            }
            
            setContent {
                var isDarkTheme by remember {
                    mutableStateOf(sharedPreferences.getBoolean("is_dark_theme", false))
                }

                val onThemeToggle = {
                    isDarkTheme = !isDarkTheme
                    with(sharedPreferences.edit()) {
                        putBoolean("is_dark_theme", isDarkTheme)
                        apply()
                    }
                }

                

                val customWallpaperUri by viewModel.customWallpaperUri.collectAsState()
                val context = LocalContext.current

                // Deteksi brightness wallpaper custom
                // Wallpaper di-decode di background thread & diperkecil ke ukuran layar
                // (lihat WallpaperLoader) agar pembukaan aplikasi tidak tersendat.
                val wallpaperDarkness by androidx.compose.runtime.produceState<Boolean?>(null, customWallpaperUri) {
                    val uri = customWallpaperUri
                    value = if (uri == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.penagaya.util.WallpaperLoader.load(context, uri)?.let { isBitmapDark(it) }
                    }
                }
                val isFontDark = if (customWallpaperUri == null) isDarkTheme else (wallpaperDarkness ?: false)

                PenagayaTheme(darkTheme = isDarkTheme, forceFontDark = isFontDark) {
                    val rootBgColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFD)
                    val view = LocalView.current
                    if (!view.isInEditMode) {
                        SideEffect {
                            val window = (context as? Activity)?.window
                            window?.decorView?.setBackgroundColor(if (isDarkTheme) 0xFF0F172A.toInt() else 0xFFFBFBFD.toInt())
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(rootBgColor)
                    ) {
                        // BatikBackground dipindahkan ke dalam MainScreen agar ikut kena blur
                        // Batasi pembesaran huruf (maks. 130%) agar tata letak tidak rusak,
                        // Lebarnya tidak dibatasi di sini: tiap layar memenuhi perangkat dan mengatur lebar isinya sendiri.
                        val baseDensity = androidx.compose.ui.platform.LocalDensity.current
                        val cappedDensity = androidx.compose.ui.unit.Density(
                            density = baseDensity.density,
                            fontScale = baseDensity.fontScale.coerceAtMost(com.penagaya.ui.MAX_APP_FONT_SCALE)
                        )
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.ui.platform.LocalDensity provides cappedDensity
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = androidx.compose.ui.Alignment.TopCenter
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxSize(),
                                    color = Color.Transparent
                                ) {
                                    MainScreen(
                                        viewModel = viewModel,
                                        isDarkTheme = isDarkTheme,
                                        onThemeToggle = onThemeToggle,
                                        forceFontDark = isFontDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            Logger.info("MainActivity onCreate completed successfully")
            warmUpWebView()
            
            // Inisialisasi shortcut dinamis dan periksa intent shortcut
            com.penagaya.util.ShortcutHelper.initShortcuts(this)
            handleShortcutIntent(intent)
            
        } catch (e: Exception) {
            Logger.logFeatureError("MainActivity", "onCreate", e)
            throw e
        }
    }

    override fun onPause() {
        super.onPause()
        // Simpan sesi login semua portal (Pusaka, e-PA, ASN Digital, SSO, Pi7) ke penyimpanan,
        // agar tidak perlu login ulang bila aplikasi ditutup paksa atau dibersihkan dari memori
        runCatching { android.webkit.CookieManager.getInstance().flush() }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action == android.content.Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
            val subject = intent.getStringExtra(android.content.Intent.EXTRA_SUBJECT)
            if (!text.isNullOrBlank()) {
                // Subjek (bila ada dan belum ada di teks) dijadikan baris judul
                val full = if (!subject.isNullOrBlank() && !text.trimStart().startsWith(subject.trim())) "$subject\n\n$text" else text
                Logger.info("Shared text received (${full.length} chars)", "PenagayaApp-Share")
                viewModel.receiveSharedText(full)
            }
            return
        }
        if (intent.type == "application/pdf" && (action == android.content.Intent.ACTION_SEND || action == android.content.Intent.ACTION_SEND_MULTIPLE)) {
            val uri = if (action == android.content.Intent.ACTION_SEND) listOfNotNull(androidx.core.content.IntentCompat.getParcelableExtra(intent, android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java))
                else androidx.core.content.IntentCompat.getParcelableArrayListExtra(intent, android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java).orEmpty()
            intent.action = null // sekali saja, juga bila layarnya dibuat ulang
            fun pesan(s: String) = android.widget.Toast.makeText(applicationContext, s, android.widget.Toast.LENGTH_LONG).show()
            if (com.penagaya.util.SimpanPdf.berkas?.jalan == true) { pesan("PDF sebelumnya masih dikirim. Bagikan lagi sesudah selesai."); return }
            kotlinx.coroutines.MainScope().launch {
                val b = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.penagaya.util.SimpanPdf.terima(applicationContext, uri) }
                if (b == null) pesan("Berkas PDF-nya tidak bisa dibaca") else { com.penagaya.util.SimpanPdf.berkas = b; (uri.distinct().size - b.daftar.size).let { if (it > 0) pesan("$it berkas tidak bisa dibaca sebagai PDF, jadi dilewati") } }
            }
            return
        }
        if (action == com.penagaya.util.SkpPengingat.AKSI) { com.penagaya.util.SkpPengingat.minta = true; return }
        val feature = intent.getStringExtra(com.penagaya.util.ShortcutHelper.EXTRA_OPEN_FEATURE)
        val data = intent.dataString
        if (action == com.penagaya.util.ShortcutHelper.ACTION_OPEN_PUSAKA ||
            feature == com.penagaya.util.ShortcutHelper.FEATURE_PUSAKA ||
            data?.contains("pusaka") == true
        ) {
            Logger.info("Pusaka shortcut intent received, opening Pusaka screen", "PenagayaApp-Shortcut")
            if (intent.getStringExtra(com.penagaya.util.PusakaLaunch.EXTRA_PAGE) == com.penagaya.util.PusakaLaunch.PAGE_PRESENCE) {
                com.penagaya.util.PusakaLaunch.wantPresence = true
            }
            viewModel.requestNavigateToPusaka()
        }
    }
}
