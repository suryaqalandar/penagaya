package com.penagaya.ui

import com.penagaya.data.ActivityDayKey
import com.penagaya.data.ActivityWorkTemplate
import com.penagaya.data.ActivityWorkTemplatePreferences
import java.util.Calendar
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.Security
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentPaste
import com.penagaya.util.NoteAiMode
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import kotlinx.coroutines.launch

import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntOffset
import com.penagaya.util.MarkdownUtils
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.FormatStrikethrough

import android.widget.Toast
import androidx.compose.material.icons.rounded.GridView
import com.penagaya.R
import com.penagaya.data.database.entity.Activity
import com.penagaya.util.PdfExporter
import com.penagaya.util.WordExporter
import com.penagaya.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.TextField
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Divider
import androidx.compose.foundation.layout.heightIn
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.Flow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.border

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import android.os.Build
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Restore
import android.net.Uri
import com.penagaya.data.AiPreferences
import com.penagaya.util.GpsTemplateManager
import kotlinx.coroutines.flow.firstOrNull
import com.penagaya.data.database.entity.UserProfile
import com.penagaya.util.Logger
import com.penagaya.util.AppMonitor
import com.penagaya.util.BuktiDukungExporter
import com.penagaya.util.PdfMergeUtil
import com.google.gson.Gson
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.filled.Person
import android.graphics.BitmapFactory
import androidx.compose.ui.draw.clip
import java.io.File
import java.io.IOException
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import android.content.Intent
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.ui.platform.LocalConfiguration
import com.penagaya.util.ResponsiveUtils
import com.penagaya.util.ScreenSize
import com.penagaya.util.ScreenHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import com.penagaya.util.CalendarUtils
import com.penagaya.util.ReminderNotificationManager
import com.penagaya.data.ReminderPreferences
import com.penagaya.data.CalendarPreferences
import com.penagaya.data.FormHistoryPreferences
import com.penagaya.data.TemplatePreferences
import com.penagaya.data.BuktiDukungTemplate
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.window.Dialog

import java.time.LocalDate
import java.time.YearMonth
import com.penagaya.data.database.entity.Note
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.Scaffold
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.ui.focus.onFocusChanged

// Helper for contrast-aware text color
private fun computeLuminance(color: Color): Float {
    fun channel(c: Float): Float {
        val v = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        return v
    }
    val r = channel(color.red)
    val g = channel(color.green)
    val b = channel(color.blue)
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}

private fun readableTextFor(background: Color): Color {
    val lum = computeLuminance(background)
    return if (lum < 0.5f) Color(0xFFFDFDFD) else Color(0xFF1A1C1B)
}
 

// Tambahkan enum untuk ukuran teks
enum class TextSize(val label: String, val titleSize: Float, val contentSize: Float) {
    Small("Kecil", 12f, 10f),
    Medium("Sedang", 18f, 16f),
    Large("Besar", 27f, 25f)
}

val customDatePickerTypography @Composable get() = MaterialTheme.typography.copy(
    labelLarge = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp
    )
)

/** Tinggi panel Menu: minimal 75% layar, bertambah bila isinya lebih panjang (maks. 95%) agar tidak terpotong. */
private const val MENU_SHEET_MIN_FRACTION = 0.75f
private const val MENU_SHEET_MAX_FRACTION = 0.95f
/** Tinggi panel Catatan: sama dengan panel Menu (75% layar). */
private const val NOTES_SHEET_FRACTION = MENU_SHEET_MIN_FRACTION

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    forceFontDark: Boolean = false
) {
    // Track screen view
    LaunchedEffect(Unit) {
        Logger.info("MainScreen displayed", "PenagayaApp-UI")
        AppMonitor.trackScreenView("MainScreen")
    }
    // Helper for screen height in pixels
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp.dp
    val screenHeightPx = with(LocalDensity.current) { screenHeightDp.toPx() }
    val gson = remember { Gson() }
    val userProfile by viewModel.userProfile.collectAsState()
    val activities by viewModel.activities.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val filterDate by viewModel.filterDate.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val selectedYear by viewModel.selectedYear.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val customWallpaperUri by viewModel.customWallpaperUri.collectAsState()

    var name by remember(userProfile) { mutableStateOf(userProfile?.name ?: "") }
    var nip by remember(userProfile) { mutableStateOf(userProfile?.nip ?: "") }
    var position by remember(userProfile) { mutableStateOf(userProfile?.position ?: "") }
    var rank by remember(userProfile) { mutableStateOf(userProfile?.rank ?: "") }
    var group by remember(userProfile) { mutableStateOf(userProfile?.group ?: "") }
    var pejabatKuaName by remember(userProfile) { mutableStateOf(userProfile?.pejabatKuaName ?: "") }
    var pejabatKuaNip by remember(userProfile) { mutableStateOf(userProfile?.pejabatKuaNip ?: "") }
    var pejabatKuaJabatan by remember(userProfile) { mutableStateOf(userProfile?.pejabatKuaJabatan ?: "") }
    var lokasi by remember(userProfile) { mutableStateOf(userProfile?.lokasi ?: "") }
    var penyuluhName by remember(userProfile) { mutableStateOf(userProfile?.penyuluhName ?: name) }
    var penyuluhNip by remember(userProfile) { mutableStateOf(userProfile?.penyuluhNip ?: nip) }
    var jabatanPegawai by remember(userProfile) { mutableStateOf(userProfile?.jabatanPegawai ?: "") }

    var showProfilePhotoSheet by remember { mutableStateOf(false) }
    if (showProfilePhotoSheet) ProfilePhotoSheet(isDarkTheme) { showProfilePhotoSheet = false }
    var isUserProfileVisible by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    // Beranda menampilkan fitur utama; daftar aktivitas dibuka dari kotak "Aktivitas Harian".
    var showAktivitas by rememberSaveable { mutableStateOf(false) }
    var homeRightH by remember { mutableIntStateOf(0) }
    // Ukuran beranda diukur saat tampil, supaya kotak fitur mengisi sisa layar tanpa perlu digulir
    // (di semua resolusi, DPI, dan ukuran huruf).
    var homeListH by remember { mutableStateOf(0) }
    var homeProfileH by remember { mutableStateOf(0) }
    var homeCalendarH by remember { mutableStateOf(0) }
    var homeMenuH by remember { mutableStateOf(0) }
    var selectedActivity by remember { mutableStateOf<Activity?>(null) }
    
    // PDF Preview State
    var showPdfPreview by remember { mutableStateOf(false) }
    var previewPdfFile by remember { mutableStateOf<File?>(null) }
    var onPreviewSave by remember { mutableStateOf<() -> Unit>({}) }
    var tempPdfFileForExport by remember { mutableStateOf<File?>(null) }
    
    val context = LocalContext.current
    val sharedPreferences = remember(context) { context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE) }
    
    var signatureTarget by remember { mutableStateOf<String?>(null) }
    var includePegawaiSignature by remember { mutableStateOf(sharedPreferences.getBoolean("include_pegawai_signature", false)) }
    var includeAtasanSignature by remember { mutableStateOf(sharedPreferences.getBoolean("include_atasan_signature", false)) }
    
    Isolated { if (signatureTarget != null) {
        val filename = if (signatureTarget == "atasan") "signature_atasan.png" else "signature_pegawai.png"
        SignatureDialog(
            context = context,
            filename = filename,
            isDarkTheme = isDarkTheme,
            onDismiss = { signatureTarget = null },
            onSaved = { _ ->
                if (signatureTarget == "atasan") {
                    includeAtasanSignature = true
                    sharedPreferences.edit().putBoolean("include_atasan_signature", true).apply()
                } else {
                    includePegawaiSignature = true
                    sharedPreferences.edit().putBoolean("include_pegawai_signature", true).apply()
                }
                signatureTarget = null
                Toast.makeText(context, "Tanda tangan disimpan", Toast.LENGTH_SHORT).show()
            },
            onDeleted = {
                if (signatureTarget == "atasan") {
                    includeAtasanSignature = false
                    sharedPreferences.edit().putBoolean("include_atasan_signature", false).apply()
                } else {
                    includePegawaiSignature = false
                    sharedPreferences.edit().putBoolean("include_pegawai_signature", false).apply()
                }
                signatureTarget = null
                Toast.makeText(context, "Tanda tangan dihapus", Toast.LENGTH_SHORT).show()
            }
        )
    } }
    
    val scope = rememberCoroutineScope()

    // ===== Pemberitahuan pembaruan dari GitHub Releases =====
    var availableUpdate by remember { mutableStateOf<com.penagaya.util.UpdateChecker.UpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    // Cek otomatis setiap kali aplikasi dibuka atau kembali ke layar (dibatasi tiap 30 menit di UpdateChecker)
    val updateLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(updateLifecycleOwner) {
        var job: kotlinx.coroutines.Job? = null
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START && availableUpdate == null) {
                job?.cancel()
                job = scope.launch {
                    kotlinx.coroutines.delay(3000) // beri waktu aplikasi selesai tampil dulu
                    val result = com.penagaya.util.UpdateChecker.check(context, manual = false)
                    if (result is com.penagaya.util.UpdateChecker.Result.Available) availableUpdate = result.info
                }
            }
        }
        updateLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            job?.cancel()
            updateLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val checkUpdateManually: () -> Unit = {
        if (!isCheckingUpdate) {
            isCheckingUpdate = true
            Toast.makeText(context, "Memeriksa pembaruan…", Toast.LENGTH_SHORT).show()
            scope.launch {
                when (val result = com.penagaya.util.UpdateChecker.check(context, manual = true)) {
                    is com.penagaya.util.UpdateChecker.Result.Available -> availableUpdate = result.info
                    is com.penagaya.util.UpdateChecker.Result.UpToDate ->
                        Toast.makeText(context, "Anda sudah memakai versi terbaru (${result.latestTag}).", Toast.LENGTH_LONG).show()
                    is com.penagaya.util.UpdateChecker.Result.Failed ->
                        Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                    com.penagaya.util.UpdateChecker.Result.Skipped -> Unit
                }
                isCheckingUpdate = false
            }
        }
    }
    availableUpdate?.let { info ->
        UpdateDialog(
            info = info,
            isDarkTheme = isDarkTheme,
            onDownload = {
                availableUpdate = null
                try {
                    context.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(info.apkUrl))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    Toast.makeText(context, "Tidak ada browser untuk mengunduh pembaruan.", Toast.LENGTH_LONG).show()
                }
            },
            onLater = { availableUpdate = null },
            onSkip = {
                com.penagaya.util.UpdateChecker.skip(context, info)
                availableUpdate = null
            }
        )
    }
    
    val focusManager = LocalFocusManager.current
    // Reminders persistence
    val remindersJson by ReminderPreferences.getRemindersJson(context).collectAsState(initial = null)
    val remindersState = remember(remindersJson) {
        val map = mutableStateMapOf<LocalDate, MutableList<String>>()
        try {
            if (!remindersJson.isNullOrBlank()) {
                val type = object : com.google.gson.reflect.TypeToken<Map<String, List<String>>>() {}.type
                val parsed: Map<String, List<String>> = gson.fromJson(remindersJson, type)
                parsed.forEach { (k, v) -> map[LocalDate.parse(k)] = v.toMutableList() }
            }
        } catch (_: Exception) { }
        map
    }
    
    // Jadwalkan ulang semua notifikasi saat reminders di-load
    LaunchedEffect(remindersJson) {
        if (remindersJson != null) {
            ReminderNotificationManager.rescheduleAllReminders(context, remindersState)
        }
    }
    // sharedPreferences moved up
    var backupFileUriString by remember { mutableStateOf(sharedPreferences.getString("backup_uri", null)) }

    var showNotificationPermissionDialog by remember { mutableStateOf(false) }
    
    // Launcher untuk meminta izin notifikasi
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // Simpan bahwa dialog sudah ditampilkan
        sharedPreferences.edit().putBoolean("notification_permission_asked", true).apply()
        showNotificationPermissionDialog = false
        if (isGranted) {
            // Izin diberikan, jadwalkan ulang notifikasi
            ReminderNotificationManager.scheduleDailyActivityReminder(context)
        }
    }
    


    // Tampilkan dialog jika pertama kali dan izin belum diberikan
    LaunchedEffect(Unit) {
        // Delay untuk memastikan UI sudah ter-render sepenuhnya
        kotlinx.coroutines.delay(1500)
        
        try {
            // Cek apakah ini pertama kali dan Android 13+
            val notificationPermissionAsked = sharedPreferences.getBoolean("notification_permission_asked", false)
            val isTiramisu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            
            Logger.info("Checking notification permission - asked: $notificationPermissionAsked, isTiramisu: $isTiramisu", "PenagayaApp-UI")
            
            if (!notificationPermissionAsked && isTiramisu) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                
                Logger.info("Has permission: $hasPermission", "PenagayaApp-UI")
                
                if (!hasPermission) {
                    Logger.info("Showing notification permission dialog", "PenagayaApp-UI")
                    // Gunakan coroutine untuk mengupdate state
                    kotlinx.coroutines.delay(100)
                    showNotificationPermissionDialog = true
                } else {
                    // Jika izin sudah diberikan (misalnya dari pengaturan), tandai bahwa dialog sudah ditampilkan
                    sharedPreferences.edit().putBoolean("notification_permission_asked", true).apply()
                }
            }
        } catch (e: Exception) {
            Logger.error("Error checking notification permission", e, "PenagayaApp-UI")
        }
    }

    // Persisted Hijri offset
    val hijriOffset by CalendarPreferences.getHijriOffsetDays(context).collectAsState(initial = 0)
    LaunchedEffect(hijriOffset) {
        CalendarUtils.setHijriOffsetDays(hijriOffset.toLong())
    }
    // persistReminders dideklarasikan setelah performBackup
    

    // Per-tanggal: palet kontainer & teks yang kontras
    val activityDateFormatter = remember { SimpleDateFormat("dd/MM/yy", Locale.getDefault()) }
    val distinctDates = remember(activities) { activities.map { activityDateFormatter.format(Date(it.date)) }.distinct() }

    val dateContainerPalette = remember(isDarkTheme) {
        if (isDarkTheme) listOf(
            // Dark theme: warna lebih gelap/medium agar tidak silau (ditambah variasi)
            Color(0xFF263238), Color(0xFF37474F), Color(0xFF283593), Color(0xFF004D40),
            Color(0xFF1B5E20), Color(0xFF4E342E), Color(0xFF311B92), Color(0xFF880E4F),
            Color(0xFF0D47A1), Color(0xFF1A237E), Color(0xFF01579B), Color(0xFF004D40),
            Color(0xFF3E2723), Color(0xFF263238), Color(0xFF2E7D32), Color(0xFF455A64),
            Color(0xFF37474F), Color(0xFF5D4037), Color(0xFF6A1B9A), Color(0xFF1B5E20),
            Color(0xFF006064), Color(0xFF283593), Color(0xFF33691E), Color(0xFF424242),
            Color(0xFF1B5E20), Color(0xFF2C3E50), Color(0xFF2F3640), Color(0xFF1F2A44),
            Color(0xFF003C8F), Color(0xFF1E3A5F), Color(0xFF123B36), Color(0xFF2C2C2C),
            Color(0xFF1C313A), Color(0xFF263238), Color(0xFF263238), Color(0xFF004D40)
        ) else listOf(
            // Light theme: warna pastel/lebih muda agar lembut (ditambah variasi)
            Color(0xFFE3F2FD), Color(0xFFFFEBEE), Color(0xFFF3E5F5), Color(0xFFE0F2F1),
            Color(0xFFE8F5E9), Color(0xFFFFF3E0), Color(0xFFEDE7F6), Color(0xFFFCE4EC),
            Color(0xFFE1F5FE), Color(0xFFE8EAF6), Color(0xFFE0F7FA), Color(0xFFE0F2F1),
            Color(0xFFEFEBE9), Color(0xFFECEFF1), Color(0xFFE8F5E9), Color(0xFFE3F2FD),
            Color(0xFFFFFDE7), Color(0xFFF1F8E9), Color(0xFFFFF8E1), Color(0xFFF9FBE7),
            Color(0xFFFFF3E0), Color(0xFFEDE7F6), Color(0xFFF1F8E9), Color(0xFFE0F7FA),
            Color(0xFFF8BBD0), Color(0xFFB3E5FC), Color(0xFFC8E6C9), Color(0xFFFFF9C4),
            Color(0xFFFFCCBC), Color(0xFFDCEDC8), Color(0xFFD1C4E9), Color(0xFFB2DFDB),
            Color(0xFFE6EE9C), Color(0xFFFFCDD2), Color(0xFFB0BEC5), Color(0xFFFFF59D)
        )
    }
    val dateToContainer = remember(distinctDates, dateContainerPalette) {
        val map = mutableMapOf<String, Color>()
        distinctDates.forEachIndexed { index, dateStr ->
            map[dateStr] = dateContainerPalette[index % dateContainerPalette.size]
        }
        map
    }
    val dateToText = remember(dateToContainer) {
        dateToContainer.mapValues { readableTextFor(it.value) }
    }

    // Fungsi untuk melakukan backup
    fun performBackup(uri: Uri, silent: Boolean = false) {
        scope.launch {
            try {
                Logger.info("Starting backup operation to uri: $uri", "PenagayaApp-UI")
                if (!silent) {
                    AppMonitor.trackButtonClick("MainScreen", "Backup")
                }
                
                // Ambil SEMUA data untuk backup (tanpa filter bulan)
                val allActivities = viewModel.getAllActivitiesForBackup()
                val allNotes = viewModel.getAllNotesForBackup()
                
                Logger.info("Backup: Found ${allActivities.size} total activities, ${allNotes.size} total notes", "PenagayaApp-UI")
                

                
                // Log breakdown per bulan untuk memastikan semua bulan ter-backup
                val activitiesByMonth = allActivities.groupBy { activity ->
                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = activity.date }
                    "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH) + 1}"
                }
                activitiesByMonth.forEach { (monthYear, monthActivities) ->
                    Logger.info("Backup: Month $monthYear has ${monthActivities.size} activities", "PenagayaApp-UI")
                }
                
                // JSON pengingat kalender dari state saat ini
                val remindersJsonForBackup = try {
                    gson.toJson(remindersState.mapKeys { it.key.toString() }.mapValues { it.value.toList() })
                } catch (_: Exception) { "{}" }
                
                // Form auto-fill history
                val formHistoryMap = try {
                    FormHistoryPreferences.getAllHistoryForBackup(context)
                } catch (_: Exception) { emptyMap() }

                // Template bukti dukung
                val templatesJson = try {
                    TemplatePreferences.getTemplatesJsonForBackup(context)
                } catch (_: Exception) { "[]" }

                // Web autofill credentials
                val epaPrefs = context.getSharedPreferences("epa_account_prefs", Context.MODE_PRIVATE)
                val pusakaCreds = context.getSharedPreferences("pusaka_credentials", Context.MODE_PRIVATE)
                val asndigitalCreds = context.getSharedPreferences("asn_digital_credentials", Context.MODE_PRIVATE)
                val ssoKemenagCreds = context.getSharedPreferences("sso_kemenag_credentials", Context.MODE_PRIVATE)

                val autofillCredentials = mapOf(
                    "epa" to mapOf(
                        "saved_username" to (epaPrefs.getString("saved_username", null) ?: ""),
                        "saved_password" to (epaPrefs.getString("saved_password", null) ?: "")
                    ),
                    "pusaka" to mapOf(
                        "saved_username" to (pusakaCreds.getString("saved_username", null) ?: ""),
                        "saved_password" to (pusakaCreds.getString("saved_password", null) ?: "")
                    ),
                    "asnDigital" to mapOf(
                        "saved_username" to (asndigitalCreds.getString("saved_username", null) ?: ""),
                        "saved_password" to (asndigitalCreds.getString("saved_password", null) ?: "")
                    ),
                    "ssoKemenag" to mapOf(
                        "saved_username" to (ssoKemenagCreds.getString("saved_username", null) ?: ""),
                        "saved_password" to (ssoKemenagCreds.getString("saved_password", null) ?: "")
                    )
                )

                // Pusaka Browser Ghost Settings
                val pusakaBrowserPrefs = context.getSharedPreferences("pusaka_browser_prefs", Context.MODE_PRIVATE)
                val pusakaPrefsMap = mapOf(
                    "ghost_active" to pusakaBrowserPrefs.getBoolean("ghost_active", false),
                    "ghost_lat" to (pusakaBrowserPrefs.getString("ghost_lat", null) ?: ""),
                    "ghost_lng" to (pusakaBrowserPrefs.getString("ghost_lng", null) ?: ""),
                    "ghost_acc" to (pusakaBrowserPrefs.getString("ghost_acc", null) ?: "3.0"),
                    "ghost_label" to (pusakaBrowserPrefs.getString("ghost_label", null) ?: "")
                )

                // Custom GPS Templates
                val customGpsTemplates = try {
                    GpsTemplateManager.getCustomTemplates(context)
                } catch (_: Exception) { emptyList() }

                // Pi7 Image Compress Settings
                val pi7Prefs = context.getSharedPreferences("pi7_prefs", Context.MODE_PRIVATE)
                val pi7Map = pi7Prefs.all.filterValues { it != null }

                // Theme Preferences
                val themePrefs = context.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
                val themePrefsMap = themePrefs.all.filterValues { it != null }

                // Penagaya App Preferences
                val penagayaPrefs = context.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE)
                val appPrefsMap = penagayaPrefs.all.filterValues { it != null }

                // Signatures in filesDir encoded in Base64
                val signaturesMap = mutableMapOf<String, String>()
                try {
                    val pegawaiSigFile = java.io.File(context.filesDir, "signature_pegawai.png")
                    if (pegawaiSigFile.exists() && pegawaiSigFile.length() > 0) {
                        val bytes = pegawaiSigFile.readBytes()
                        signaturesMap["signature_pegawai"] = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    }
                    val atasanSigFile = java.io.File(context.filesDir, "signature_atasan.png")
                    if (atasanSigFile.exists() && atasanSigFile.length() > 0) {
                        val bytes = atasanSigFile.readBytes()
                        signaturesMap["signature_atasan"] = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    }
                } catch (e: Exception) {
                    Logger.error("Failed encoding signatures for backup", e, "PenagayaApp-UI")
                }

                // Hijri Offset
                val hijriOffset = try {
                    CalendarPreferences.getHijriOffsetForBackup(context)
                } catch (_: Exception) { 0 }

                // AI API Key
                // Kunci Pena AI tersimpan di DataStore (sebelumnya keliru dibaca dari SharedPreferences sehingga kosong)
                val penaKeys = try {
                    com.penagaya.data.AiPreferences.currentKeys(context)
                } catch (_: Exception) { com.penagaya.util.PenaAi.Keys() }
                val aiApiKey = penaKeys.gemini.orEmpty()

                // Konversi data ke format yang konsisten untuk backup
                val backupData = mapOf(
                    "userProfile" to mapOf(
                        "id" to (userProfile?.id ?: 1L),
                        "name" to (userProfile?.name ?: ""),
                        "nip" to (userProfile?.nip ?: ""),
                        "position" to (userProfile?.position ?: ""),
                        "rank" to (userProfile?.rank ?: ""),
                        "group" to (userProfile?.group ?: ""),
                        "pejabatKuaName" to (userProfile?.pejabatKuaName ?: ""),
                        "pejabatKuaNip" to (userProfile?.pejabatKuaNip ?: ""),
                        "pejabatKuaJabatan" to (userProfile?.pejabatKuaJabatan ?: ""),
                        "lokasi" to (userProfile?.lokasi ?: ""),
                        "penyuluhName" to (userProfile?.penyuluhName ?: ""),
                        "penyuluhNip" to (userProfile?.penyuluhNip ?: ""),
                        "jabatanPegawai" to (userProfile?.jabatanPegawai ?: "")
                    ),
                    "activities" to allActivities.map { activity ->
                        mapOf(
                            "id" to activity.id,
                            "activityName" to activity.activityName,
                            "workDescription" to activity.workDescription,
                            "date" to activity.date
                        )
                    },
                    "notes" to allNotes.map { note ->
                        mapOf(
                            "id" to note.id,
                            "title" to note.title,
                            "content" to note.content,
                            "iconName" to note.iconName,
                            "color" to note.color,
                            "alignment" to note.alignment,
                            "textSize" to note.textSize,
                            "isFavorite" to note.isFavorite,
                            "createdAt" to note.createdAt,
                            "updatedAt" to note.updatedAt
                        )
                    },
                    "reminders" to remindersJsonForBackup,
                    "formHistory" to formHistoryMap,
                    "templates" to templatesJson,
                    "autofillCredentials" to autofillCredentials,
                    "pusakaPrefs" to pusakaPrefsMap,
                    "gpsTemplates" to customGpsTemplates,
                    "pi7Prefs" to pi7Map,
                    "themePrefs" to themePrefsMap,
                    "appPrefs" to appPrefsMap,
                    "signatures" to signaturesMap,
                    "hijriOffset" to hijriOffset,
                    "aiApiKey" to aiApiKey,
                    "claudeApiKey" to penaKeys.claude.orEmpty(),
                    "openaiApiKey" to penaKeys.openai.orEmpty(),
                    "sandbaseApiKey" to penaKeys.sandbase.orEmpty(),
                    "mnemonicApiKey" to penaKeys.mnemonic.orEmpty(),
                    "profilePhoto" to ProfilePhoto.exportBase64(context),
                    "aiProviderOrder" to penaKeys.order.joinToString(",") { it.name },
                    // RT/RW Kamera GPS yang tersimpan per lokasi
                    "rtRw" to try { com.penagaya.util.RtRwStore.exportJson(context) } catch (_: Exception) { "[]" }
                )
                val json = gson.toJson(backupData)
                
                // Log informasi backup untuk debugging
                Logger.info("Backup data: ${allActivities.size} activities, ${allNotes.size} notes", "PenagayaApp-UI")
                
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(json.toByteArray())
                }
                if (!silent) {
                    withContext(Dispatchers.Main) {
                        val monthCount = activitiesByMonth.size
                        val message = if (monthCount > 1) {
                            "Backup berhasil diperbarui (${allActivities.size} aktivitas dari $monthCount bulan, ${allNotes.size} catatan)"
                        } else {
                            "Backup berhasil diperbarui (${allActivities.size} aktivitas, ${allNotes.size} catatan)"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                } else {
                    // Log untuk backup otomatis
                    Logger.info("Automatic backup completed silently with ${allActivities.size} activities from ${activitiesByMonth.size} months, ${allNotes.size} notes", "PenagayaApp-UI")
                }
                Logger.info("Backup completed successfully", "PenagayaApp-UI")
                AppMonitor.trackFileOperation("BACKUP", "JSON", true, System.currentTimeMillis())
            } catch (e: Exception) {
                Logger.error("Backup failed", e, "PenagayaApp-UI")
                AppMonitor.trackFileOperation("BACKUP", "JSON", false, System.currentTimeMillis())
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Backup gagal: ${e.message}", Toast.LENGTH_LONG).show()
                    // Hapus URI yang tidak valid
                    sharedPreferences.edit().remove("backup_uri").apply()
                    backupFileUriString = null
                }
            }
        }
    }

    fun persistReminders() {
        scope.launch {
            val map = remindersState.mapKeys { it.key.toString() }.mapValues { it.value.toList() }
            ReminderPreferences.setRemindersJson(context, gson.toJson(map))
            
            // Jadwalkan notifikasi untuk semua reminders
            ReminderNotificationManager.rescheduleAllReminders(context, remindersState)
            
            // Auto-backup jika pengguna sudah memilih lokasi backup
            backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
        }
    }

    val isInitialBackupCheck = remember { mutableStateOf(true) }
    val rtRwChanges by com.penagaya.util.RtRwStore.changes.collectAsState()
    LaunchedEffect(notes, activities, userProfile, rtRwChanges) {
        if (isInitialBackupCheck.value) {
            isInitialBackupCheck.value = false
            return@LaunchedEffect
        }
        backupFileUriString?.let { uri ->
            performBackup(Uri.parse(uri), silent = true)
        }
    }

    val profileImageUriString by viewModel.profileImageUri.collectAsState()
    var profileImageUri by remember(profileImageUriString) {
        mutableStateOf(profileImageUriString?.let {
            if (it.startsWith("content://")) {
                Uri.parse(it)
            } else {
                val file = File(it)
                if (file.exists()) Uri.fromFile(file) else null
            }
        })
    }
    var isDeleteIconVisible by remember { mutableStateOf(false) }
    var selectedActivityForOptions by remember { mutableStateOf<Activity?>(null) }
    var selectedActivities by remember { mutableStateOf(setOf<Long>()) }
    val isSelectionMode = selectedActivities.isNotEmpty()
    var sortNewestFirst by rememberSaveable { mutableStateOf(true) }
    val activityListState = rememberLazyListState()

    
    // Bottom Sheet Menu state
    var showSheet by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = showAktivitas) { showAktivitas = false }
    LaunchedEffect(showAktivitas) { activityListState.scrollToItem(0) }
    // Aktivitas baru langsung terlihat: gulir ke posisinya begitu ia masuk ke daftar.
    // (Tanpa ini daftar tetap "menempel" pada kartu lama, sehingga kartu baru tersembunyi di atas.)
    var knownActivityIds by remember { mutableStateOf<Set<Any>?>(null) }
    LaunchedEffect(activities) {
        val ids: Set<Any> = activities.map { it.id as Any }.toSet()
        val before = knownActivityIds
        knownActivityIds = ids
        if (before == null || !showAktivitas) return@LaunchedEffect
        val added = ids - before
        if (added.size != 1) return@LaunchedEffect
        val newId = added.first()
        val ordered = if (sortNewestFirst) activities.sortedByDescending { it.date } else activities.sortedBy { it.date }
        val index = ordered.indexOfFirst { it.id == newId }
        if (index >= 0) activityListState.animateScrollToItem(index)
    }
    // Tinggi panel Menu terakhir (px); panel Catatan memakai tinggi yang persis sama
    var menuSheetHeightPx by remember { mutableIntStateOf(0) }
    val defaultSheetFraction = when {
        configuration.screenHeightDp < 700 -> 0.94f
        configuration.screenHeightDp < 860 -> 0.90f
        else -> 0.82f
    }
    var currentHeightFraction by rememberSaveable(defaultSheetFraction) { mutableStateOf(defaultSheetFraction) }
    
    // Note states
    var showNotesScreen by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var selectedNote by remember { mutableStateOf<Note?>(null) }
    var pendingSharedNoteText by remember { mutableStateOf<String?>(null) }
    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }
    var selectedIconName by remember { mutableStateOf("Note") }
    var selectedColor by remember { mutableStateOf("#2196F3") }
    // Set the default color based on the theme
    val defaultNoteColor = if (isDarkTheme) "#E0E3EB" else "#3F3A3C"
    // Update colorPalette to include the default text color as the first option
    val colorPalette = listOf(
        defaultNoteColor, // Default text color for current theme
        "#2196F3", "#F44336", "#4CAF50", "#FFEB3B", "#FF9800", "#9C27B0", "#00BCD4", "#E91E63"
    )
    var showColorPalette by rememberSaveable { mutableStateOf(false) }
    
    var selectedAlignment by remember {
        mutableStateOf(TextAlign.Start)
    }
    val alignmentOptions = listOf(
        TextAlign.Start to "Rata Kiri",
        TextAlign.Center to "Tengah",
        TextAlign.End to "Kanan",
        TextAlign.Justify to "Justify"
    )
    
    // Tambahkan state global untuk ukuran teks catatan
    var noteTextSize by remember { 
        mutableStateOf(sharedPreferences.getFloat("note_text_size", 16f)) 
    }
    // Update SharedPreferences when noteTextSize changes
    LaunchedEffect(noteTextSize) {
        sharedPreferences.edit().putFloat("note_text_size", noteTextSize).apply()
    }
    // Tambahkan state untuk id note yang sedang dalam mode hapus
    var noteIdForDeleteIcon by remember { mutableStateOf<Long?>(null) }


    
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            // Hapus file lama jika ada
            profileImageUriString?.let {
                val oldFile = File(it)
                if (oldFile.exists()) oldFile.delete()
            }
            // Simpan file baru dengan nama unik
            val fileName = "profile_image_${System.currentTimeMillis()}.jpg"
            val file = File(context.filesDir, fileName)
            val inputStream = context.contentResolver.openInputStream(uri)
            inputStream?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            profileImageUri = Uri.fromFile(file)
            viewModel.saveProfileImageUri(file.absolutePath)
        }
    }

    // Launcher untuk memilih file backup pertama kali
    // Launcher untuk memilih file backup pertama kali
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        uri?.let {
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(it, takeFlags)
                sharedPreferences.edit().putString("backup_uri", it.toString()).apply()
                backupFileUriString = it.toString()
                performBackup(it, silent = false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(context, "Lokasi backup berhasil disimpan", Toast.LENGTH_SHORT).show()
                }
            } catch (e: SecurityException) {
                Logger.error("Failed to get persistable permission for backup URI", e, "PenagayaApp-UI")
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal menyimpan lokasi backup, izin ditolak.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Logger.error("Failed to save backup location", e, "PenagayaApp-UI")
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal menyimpan lokasi backup: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Launcher untuk memilih file backup lama jika belum ada
    val openBackupFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(it, takeFlags)
            sharedPreferences.edit().putString("backup_uri", it.toString()).apply()
            backupFileUriString = it.toString()
            // Setelah memilih file backup lama, lakukan backup ke file tersebut
            performBackup(it, silent = false)
            scope.launch(Dispatchers.Main) {
                Toast.makeText(context, "File backup lama berhasil dipilih", Toast.LENGTH_SHORT).show()
            }
        } ?: run {
            // Jika user batal memilih, beri opsi untuk membuat file backup baru
            backupLauncher.launch("backup_penagaya.txt")
        }
    }

    val filterDatePickerState = rememberDatePickerState()
    var showFilterDatePicker by remember { mutableStateOf(false) }

    // Tanggal cetak yang dipilih pengguna (dipakai ekspor PDF maupun Word)
    var selectedPrintDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showPrintDatePicker by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var exportType by remember { mutableStateOf<String?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var tempMonth by remember { mutableStateOf(selectedMonth ?: java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)) }
    var tempYear by remember { mutableStateOf(selectedYear ?: java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)) }
    
    // Bukti Dukung states
    var showBuktiDukungDialog by remember { mutableStateOf(false) }
    var buktiDukungImageUri by remember { mutableStateOf<Uri?>(null) }
    var buktiDukungFormData by remember { mutableStateOf<Map<String, String>?>(null) }

    // Launcher yang duplikat dihapus dari sini. Menggunakan yang sudah ada di bawah.
    
    // PDF Merge states
    var showPdfMergeDialog by remember { mutableStateOf(false) }
    var selectedPdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    // Hapus semua state dan fungsi terkait Speech-to-Text

    // Tambahkan launcher untuk ekspor Word
    val exportWordLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                val profile = userProfile
                if (profile == null) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Profil belum lengkap", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }
                try {
                    Logger.info("Starting Word export via launcher", "PenagayaApp-UI")
                    AppMonitor.trackButtonClick("MainScreen", "ExportWord")
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        val selectedPrintDate = selectedPrintDateMillis
                        val printDateStr = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(selectedPrintDate))
                        val atasanSignatureFile = if (includeAtasanSignature) java.io.File(context.filesDir, "signature_atasan.png") else null
                        val pegawaiSignatureFile = if (includePegawaiSignature) java.io.File(context.filesDir, "signature_pegawai.png") else null
                        WordExporter.createWordDocToStream(
                            userProfile = profile,
                            activities = activities,
                            printedOnText = context.getString(R.string.printed_on, printDateStr),
                            pejabatKuaName = profile.pejabatKuaName,
                            pejabatKuaNip = profile.pejabatKuaNip,
                            pejabatKuaJabatan = profile.pejabatKuaJabatan,
                            lokasi = profile.lokasi,
                            tanggal = printDateStr,
                            penyuluhName = profile.penyuluhName,
                            penyuluhNip = profile.penyuluhNip,
                            jabatanPegawai = profile.jabatanPegawai,
                            atasanSignatureFile = atasanSignatureFile,
                            pegawaiSignatureFile = pegawaiSignatureFile,
                            outputStream = outputStream
                        )
                    }
                    Logger.info("Word export completed successfully", "PenagayaApp-UI")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Ekspor Word berhasil!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Logger.error("Word export failed", e, "PenagayaApp-UI")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Ekspor Word gagal: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
    // Refactor exportPdfLauncher
    val exportPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                val userProfile = viewModel.userProfile.value
                val outputStream = context.contentResolver.openOutputStream(it)
                if (outputStream != null) {
                    try {
                        // Check if we have a temp file from preview
                        if (tempPdfFileForExport != null && tempPdfFileForExport!!.exists()) {
                            tempPdfFileForExport!!.inputStream().use { input ->
                                input.copyTo(outputStream)
                            }
                            // Clean up temp file? Maybe keep it for cache or delete it.
                            // tempPdfFileForExport!!.delete() 
                            tempPdfFileForExport = null
                        } else {
                            // Fallback: regenerate (e.g. if direct export without preview, though we plan to always preview)
                            // Fallback: regenerate (e.g. if direct export without preview, though we plan to always preview)
                            if (userProfile != null) {
                                val selectedPrintDate = selectedPrintDateMillis
                                val printDateStr = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(selectedPrintDate))
                                val atasanSignatureFile = if (includeAtasanSignature) java.io.File(context.filesDir, "signature_atasan.png") else null
                                val pegawaiSignatureFile = if (includePegawaiSignature) java.io.File(context.filesDir, "signature_pegawai.png") else null
                                PdfExporter.createPdfToStream(
                                    userProfile = userProfile,
                                    activities = activities,
                                    printedOnText = context.getString(R.string.printed_on, printDateStr),
                                    pejabatKuaName = userProfile.pejabatKuaName,
                                    pejabatKuaNip = userProfile.pejabatKuaNip,
                                    pejabatKuaJabatan = userProfile.pejabatKuaJabatan,
                                    lokasi = userProfile.lokasi,
                                    tanggal = printDateStr,
                                    penyuluhName = userProfile.penyuluhName,
                                    penyuluhNip = userProfile.penyuluhNip,
                                    jabatanPegawai = userProfile.jabatanPegawai,
                                    atasanSignatureFile = atasanSignatureFile,
                                    pegawaiSignatureFile = pegawaiSignatureFile,
                                    outputStream = outputStream
                                )
                            } else {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Profil pengguna tidak ditemukan", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        outputStream.flush()
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Laporan berhasil diekspor ke PDF", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Logger.error("Failed to export PDF", e, "PenagayaApp-UI")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Gagal mengekspor PDF: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } finally {
                        outputStream.close()
                    }
                }
            }
        }
    }
    
    // Launcher untuk memilih gambar bukti dukung
    val buktiDukungImagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        buktiDukungImageUri = uri
    }
    
    // Launcher untuk memilih PDF files (multiple)
    // Launcher untuk memilih PDF files (multiple)
    val pdfPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                val cachedUris = mutableListOf<Uri>()
                var failCount = 0
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Memproses ${uris.size} file...", Toast.LENGTH_SHORT).show()
                }

                for (uri in uris) {
                    val cachedUri = PdfMergeUtil.copyToCache(context, uri)
                    if (cachedUri != null) {
                        cachedUris.add(cachedUri)
                    } else {
                        failCount++
                    }
                }
                
                withContext(Dispatchers.Main) {
                    if (failCount > 0) {
                        Toast.makeText(context, "Gagal memproses $failCount file", Toast.LENGTH_LONG).show()
                    }
                    selectedPdfUris = cachedUris
                }
            }
        } else {
            selectedPdfUris = emptyList()
        }
    }
    
    // Launcher untuk menyimpan PDF gabungan
    val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                val outputStream = context.contentResolver.openOutputStream(it)
                if (outputStream != null) {
                    try {
                        if (tempPdfFileForExport != null && tempPdfFileForExport!!.exists()) {
                            tempPdfFileForExport!!.inputStream().use { input ->
                                input.copyTo(outputStream)
                            }
                            tempPdfFileForExport = null
                        } else {
                            // Fallback
                            val failedFiles = PdfMergeUtil.mergePdfs(context, selectedPdfUris, outputStream, compress = true)
                            outputStream.flush()
                            if (failedFiles.isNotEmpty()) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Beberapa file gagal digabungkan: ${failedFiles.joinToString(", ")}", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "PDF berhasil digabungkan", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        // Success message for temp file copy
                        if (tempPdfFileForExport == null) { // It was nulled above
                             withContext(Dispatchers.Main) {
                                Toast.makeText(context, "PDF berhasil disimpan", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } catch (e: Exception) {
                        Logger.error("Failed to merge PDFs", e, "PenagayaApp-UI")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Gagal menggabungkan PDF: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } finally {
                        outputStream.close()
                        // Reset selection
                        selectedPdfUris = emptyList()
                    }
                }
            }
        }
    }
    
    // Launcher untuk ekspor Bukti Dukung PDF
    val exportBuktiDukungLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                val profile = userProfile
                val formData = buktiDukungFormData
                if (profile == null || formData == null) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Profil belum lengkap atau data form kosong", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }
                try {
                    Logger.info("Starting Bukti Dukung PDF export via launcher", "PenagayaApp-UI")
                    AppMonitor.trackButtonClick("MainScreen", "ExportBuktiDukungPDF")
                    
                    // Use a robust approach for file export compatibility
                    // For Android 15+, use write mode to ensure proper file creation
                    val outputStream = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        context.contentResolver.openOutputStream(it, "w")
                    } else {
                        context.contentResolver.openOutputStream(it)
                    }
                    if (outputStream != null) {
                        try {
                            if (tempPdfFileForExport != null && tempPdfFileForExport!!.exists()) {
                                tempPdfFileForExport!!.inputStream().use { input ->
                                    input.copyTo(outputStream)
                                }
                                tempPdfFileForExport = null
                            } else {
                                val atasanSignatureFile = if (includeAtasanSignature) java.io.File(context.filesDir, "signature_atasan.png") else null
                                val pegawaiSignatureFile = if (includePegawaiSignature) java.io.File(context.filesDir, "signature_pegawai.png") else null
                                BuktiDukungExporter.createBuktiDukungPdfToStream(
                                    context = context,
                                    title = formData["title"] ?: "",
                                    subtitle = formData["subtitle"] ?: "",
                                    nama = formData["nama"] ?: profile.name,
                                    nip = formData["nip"] ?: profile.nip,
                                    jenjangJabatan = formData["jenjangJabatan"] ?: profile.position,
                                    pangkatGolongan = formData["pangkatGolongan"] ?: if (profile.rank.isEmpty() && profile.group.isEmpty()) {
                                        "-"
                                    } else if (profile.rank.isEmpty()) {
                                        profile.group
                                    } else if (profile.group.isEmpty()) {
                                        profile.rank
                                    } else {
                                        "${profile.rank}/${profile.group}"
                                    },
                                    kelompokBinaan = formData["kelompokBinaan"] ?: "",
                                    alamat = formData["alamat"] ?: "",
                                    hariTanggal = formData["hariTanggal"] ?: "",
                                    waktu = formData["waktu"] ?: "",
                                    materi = formData["materi"] ?: "",
                                    keterangan = formData["keterangan"] ?: "Dengan dokumentasi kegiatan, sebagaimana terlampir",
                                    kepalaKuaName = profile.pejabatKuaName,
                                    kepalaKuaNip = profile.pejabatKuaNip,
                                    penyuluhName = profile.penyuluhName,
                                    penyuluhNip = profile.penyuluhNip,
                                    lokasi = profile.lokasi,
                                    tanggal = formData["tanggal"]?.takeIf { it.isNotBlank() } ?: SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date()),
                                    imageUri = buktiDukungImageUri,
                                    atasanSignatureFile = atasanSignatureFile,
                                    pegawaiSignatureFile = pegawaiSignatureFile,
                                    outputStream = outputStream
                                )
                            }
                            
                            // Ensure data is written
                            outputStream.flush()
                            
                            Logger.info("Bukti Dukung PDF export completed successfully", "PenagayaApp-UI")
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Ekspor Bukti Dukung PDF berhasil!", Toast.LENGTH_SHORT).show()
                            }
                            // Clear form data after successful export
                            buktiDukungFormData = null
                            buktiDukungImageUri = null
                        } finally {
                            try {
                                outputStream.close()
                            } catch (closeException: Exception) {
                                Logger.error("Error closing output stream", closeException, "PenagayaApp-UI")
                            }
                        }
                    } else {
                        throw IOException("Tidak dapat membuka output stream. Pastikan aplikasi memiliki izin akses file.")
                    }
                } catch (e: Exception) {
                    Logger.error("Bukti Dukung PDF export failed", e, "PenagayaApp-UI")
                    withContext(Dispatchers.Main) {
                        val errorMessage = when {
                            e.message?.contains("stream") == true -> "Gagal membuka file untuk ekspor PDF"
                            e.message?.contains("write") == true -> "Gagal menulis file PDF"
                            e.message?.contains("Permission") == true -> "Izin akses file diperlukan untuk ekspor PDF"
                            else -> "Ekspor Bukti Dukung PDF gagal: ${e.message}"
                        }
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    Isolated { if (showFilterDatePicker) {
        ModernDatePickerDialog(
            initialDateMillis = filterDatePickerState.selectedDateMillis ?: System.currentTimeMillis(),
            isDarkTheme = isDarkTheme,
            onDateSelected = { millis ->
                viewModel.onFilterDateChanged(millis)
                showFilterDatePicker = false
            },
            onDismissRequest = { showFilterDatePicker = false }
        )
    } }

    Isolated { if (showPrintDatePicker) {
        ModernDatePickerDialog(
            initialDateMillis = selectedPrintDateMillis,
            isDarkTheme = isDarkTheme,
            onDateSelected = { selectedPrintDate ->
                showPrintDatePicker = false
                selectedPrintDateMillis = selectedPrintDate
                // Launch export based on type
                when (exportType) {
                    "PDF" -> {
                        // Generate temp file and show preview
                        scope.launch(Dispatchers.IO) {
                            try {
                                val tempFile = File.createTempFile("preview_laporan", ".pdf", context.cacheDir)
                                val userProfile = viewModel.userProfile.value
                                val printDateStr = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(selectedPrintDate))
                                val atasanSignatureFile = if (includeAtasanSignature) java.io.File(context.filesDir, "signature_atasan.png") else null
                                val pegawaiSignatureFile = if (includePegawaiSignature) java.io.File(context.filesDir, "signature_pegawai.png") else null
                                
                                if (userProfile != null) {
                                    PdfExporter.createPdfToStream(
                                        userProfile = userProfile,
                                        activities = activities,
                                        printedOnText = context.getString(R.string.printed_on, printDateStr),
                                        pejabatKuaName = userProfile.pejabatKuaName,
                                        pejabatKuaNip = userProfile.pejabatKuaNip,
                                        pejabatKuaJabatan = userProfile.pejabatKuaJabatan,
                                        lokasi = userProfile.lokasi,
                                        tanggal = printDateStr,
                                        penyuluhName = userProfile.penyuluhName,
                                        penyuluhNip = userProfile.penyuluhNip,
                                        jabatanPegawai = userProfile.jabatanPegawai,
                                        atasanSignatureFile = atasanSignatureFile,
                                        pegawaiSignatureFile = pegawaiSignatureFile,
                                        outputStream = tempFile.outputStream()
                                    )
                                    
                                    withContext(Dispatchers.Main) {
                                        previewPdfFile = tempFile
                                        tempPdfFileForExport = tempFile
                                        onPreviewSave = {
                                            exportPdfLauncher.launch(com.penagaya.util.LapkinName.of(selectedMonth, selectedYear, activities.map { it.date }) + ".pdf")
                                        }
                                        showPdfPreview = true
                                    }
                                } else {
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Profil pengguna tidak ditemukan", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } catch (e: Exception) {
                                Logger.error("Failed to generate preview", e, "PenagayaApp-UI")
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Gagal memuat preview: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                    "WORD" -> exportWordLauncher.launch(com.penagaya.util.LapkinName.of(selectedMonth, selectedYear, activities.map { it.date }) + ".docx")
                }
                exportType = null
            },
            onDismissRequest = { 
                showPrintDatePicker = false
                exportType = null
            }
        )
    } }

    Isolated { if (showExportDialog) {
        val atasanFile = remember(showExportDialog) { java.io.File(context.filesDir, "signature_atasan.png") }
        val pegawaiFile = remember(showExportDialog) { java.io.File(context.filesDir, "signature_pegawai.png") }
        val hasAtasanSignature = atasanFile.exists()
        val hasPegawaiSignature = pegawaiFile.exists()

        Dialog(
            onDismissRequest = { showExportDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                border = BorderStroke(
                    1.5.dp,
                    if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.85f)
                ),
                shadowElevation = 28.dp,
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 36.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Row with "T.T. Atasan" and "T.T. Pegawai" pill buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // T.T. Atasan button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .then(
                                    if (hasAtasanSignature) {
                                        Modifier.shadow(
                                            elevation = 6.dp,
                                            shape = RoundedCornerShape(50),
                                            spotColor = Color(0xFF06B6D4).copy(alpha = 0.45f)
                                        )
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (hasAtasanSignature) {
                                        if (isDarkTheme) Color(0xFF0F172A) else Color.White
                                    } else {
                                        if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.35f) else Color(0xFFE2E8F0).copy(alpha = 0.5f)
                                    }
                                )
                                .border(
                                    width = if (hasAtasanSignature) 2.dp else 1.2.dp,
                                    color = if (hasAtasanSignature) Color(0xFF2DD4BF) else (if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { signatureTarget = "atasan" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "T.T. Atasan",
                                fontSize = 13.sp,
                                fontWeight = if (hasAtasanSignature) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                            )
                        }

                        // T.T. Pegawai button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .then(
                                    if (hasPegawaiSignature) {
                                        Modifier.shadow(
                                            elevation = 6.dp,
                                            shape = RoundedCornerShape(50),
                                            spotColor = Color(0xFF06B6D4).copy(alpha = 0.45f)
                                        )
                                    } else Modifier
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (hasPegawaiSignature) {
                                        if (isDarkTheme) Color(0xFF0F172A) else Color.White
                                    } else {
                                        if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.35f) else Color(0xFFE2E8F0).copy(alpha = 0.5f)
                                    }
                                )
                                .border(
                                    width = if (hasPegawaiSignature) 2.dp else 1.2.dp,
                                    color = if (hasPegawaiSignature) Color(0xFF2DD4BF) else (if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { signatureTarget = "pegawai" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "T.T. Pegawai",
                                fontSize = 13.sp,
                                fontWeight = if (hasPegawaiSignature) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Row with glowing circular checkboxes: "Atasan" and "Pegawai"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Checkbox 1: Atasan
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val newVal = !includeAtasanSignature
                                    includeAtasanSignature = newVal
                                    sharedPreferences.edit().putBoolean("include_atasan_signature", newVal).apply()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .then(
                                        if (includeAtasanSignature) {
                                            Modifier.shadow(
                                                elevation = 10.dp,
                                                shape = CircleShape,
                                                spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.6f) else Color(0xFF2563EB).copy(alpha = 0.5f)
                                            )
                                        } else Modifier
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        if (includeAtasanSignature) {
                                            Brush.radialGradient(
                                                if (isDarkTheme) {
                                                    listOf(Color(0xFF818CF8), Color(0xFF4F46E5))
                                                } else {
                                                    listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                                }
                                            )
                                        } else {
                                            Brush.radialGradient(
                                                listOf(
                                                    if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                                                    if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (includeAtasanSignature) 1.5.dp else 1.2.dp,
                                        color = if (includeAtasanSignature) (if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF60A5FA)) else (if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8)),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (includeAtasanSignature) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Atasan",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                            )
                        }

                        // Checkbox 2: Pegawai
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val newVal = !includePegawaiSignature
                                    includePegawaiSignature = newVal
                                    sharedPreferences.edit().putBoolean("include_pegawai_signature", newVal).apply()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .then(
                                        if (includePegawaiSignature) {
                                            Modifier.shadow(
                                                elevation = 10.dp,
                                                shape = CircleShape,
                                                spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.6f) else Color(0xFF2563EB).copy(alpha = 0.5f)
                                            )
                                        } else Modifier
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        if (includePegawaiSignature) {
                                            Brush.radialGradient(
                                                if (isDarkTheme) {
                                                    listOf(Color(0xFF818CF8), Color(0xFF4F46E5))
                                                } else {
                                                    listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                                }
                                            )
                                        } else {
                                            Brush.radialGradient(
                                                listOf(
                                                    if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                                                    if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (includePegawaiSignature) 1.5.dp else 1.2.dp,
                                        color = if (includePegawaiSignature) (if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF60A5FA)) else (if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8)),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (includePegawaiSignature) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Pegawai",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Button 1: Ekspor ke PDF (Vibrant Blue Pill with Glowing Shadow)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = Color(0xFF1D4ED8).copy(alpha = 0.65f)
                            )
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0284C7), Color(0xFF2563EB))
                                )
                            )
                            .clickable {
                                showExportDialog = false
                                exportType = "PDF"
                                showPrintDatePicker = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Ekspor ke PDF",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Button 2: Ekspor ke Word (Vibrant Blue Pill with Glowing Shadow & Word badge)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = Color(0xFF2563EB).copy(alpha = 0.65f)
                            )
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0284C7), Color(0xFF1E40AF))
                                )
                            )
                            .clickable {
                                showExportDialog = false
                                exportType = "WORD"
                                showPrintDatePicker = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "W",
                                    color = Color(0xFF1D4ED8),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Ekspor ke Word",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Batal text button at bottom right (coral red)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Batal",
                            color = Color(0xFFEF4444),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showExportDialog = false }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    } }

    // Notification Permission Dialog - Pindahkan ke awal untuk memastikan muncul
    Isolated { if (showNotificationPermissionDialog) {
        AlertDialog(
            onDismissRequest = {
                // Simpan bahwa dialog sudah ditampilkan meskipun user menutup tanpa memberikan izin
                sharedPreferences.edit().putBoolean("notification_permission_asked", true).apply()
                showNotificationPermissionDialog = false
            },
            title = {
                Text(
                    "Aktifkan Notifikasi",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Aplikasi Penagaya memerlukan izin notifikasi untuk:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Mengingatkan Anda untuk mengisi kegiatan harian setiap Senin-Jumat pukul 06:00",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• Memberikan pengingat kegiatan sehari sebelum tanggal yang Anda tentukan",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Dengan memberikan izin ini, Anda akan selalu diingatkan untuk tidak lupa mengisi kegiatan harian.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDarkTheme) Color(0xFFB0BEC5) else Color(0xFF616161)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            sharedPreferences.edit().putBoolean("notification_permission_asked", true).apply()
                            showNotificationPermissionDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)
                    )
                ) {
                    Text("Aktifkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        sharedPreferences.edit().putBoolean("notification_permission_asked", true).apply()
                        showNotificationPermissionDialog = false
                    }
                ) {
                    Text("Nanti")
                }
            }
        )
    } }
    
    Isolated { if (showInfoDialog) {
        val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        val bodyColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
        val primaryTeal = Color(0xFF0D9488)

        AlertDialog(
            onDismissRequest = { 
                showInfoDialog = false 
                showSheet = true
            },
            title = null,
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Di lanskap layar lebih pendek dari 520 dp: sesuaikan agar dialog tidak terpotong
                        .height((configuration.screenHeightDp * 0.62f).dp.coerceAtMost(520.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Top,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // HEADER
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = R.drawable.logo_penagaya),
                            contentDescription = "Logo Penagaya",
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "PENAGAYA",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Platform Digital & Dokumentasi Kinerja",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = primaryTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val appVersion = remember {
                            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
                        }
                        if (appVersion.isNotEmpty()) Text(
                            "Versi $appVersion",
                            fontSize = 11.sp,
                            color = bodyColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // KONTEN SCROLLABLE
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Penagaya adalah platform digital inovatif yang dirancang untuk menghadirkan solusi modern, cepat, dan efisien dalam dokumentasi aktivitas kerja, pelaporan kinerja, dan administrasi harian.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Justify,
                                color = bodyColor,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Fitur Penagaya",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = titleColor,
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            // Item-item fitur unggulan Penagaya (sesuai fitur yang ada sekarang)
                            InfoFeatureItem(
                                icon = Icons.Outlined.EditNote, accent = Color(0xFF0D9488),
                                title = "Aktivitas & Laporan Kinerja",
                                description = "Catat, cari, dan saring aktivitas per bulan dengan template uraian kerja; ekspor laporan ke PDF (dengan pratinjau) dan Word lengkap dengan tanda tangan Pegawai dan Atasan.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.PictureAsPdf, accent = Color(0xFFDC2626),
                                title = "Bukti Dukung & PDF",
                                description = "Bukti dukung terisi otomatis dari profil (Nama, NIP, Jabatan, Golongan), dan pratinjau PDF.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.PhotoCamera, accent = Color(0xFFDB2777),
                                title = "Kamera GPS",
                                description = "Tiga gaya bingkai foto (Minimal Glass, Editorial Clean, Compact Pro) berisi jam, tanggal dan hari, alamat, koordinat, catatan, dan mini-map. Panel GPS menampilkan akurasi, kompas, ketinggian, dan tanggal Hijriah.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.CalendarMonth, accent = Color(0xFF0284C7),
                                title = "Kalender 3-in-1 & Pengingat",
                                description = "Masehi, Hijriah, dan Pasaran Jawa dalam satu tampilan, dengan hari libur nasional dan cuti bersama, pengingat kegiatan, serta pengingat jam presensi Pusaka.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.StickyNote2, accent = Color(0xFFD97706),
                                title = "Catatan & Tanya AI",
                                description = "Editor Markdown layar penuh dengan kartu berwarna, favorit, dan ekspor. Naskah bisa ditulis langsung oleh Pena AI, atau lewat aplikasi Gemini lalu kutipan Arabnya dicocokkan dengan kitab.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                image = R.drawable.ic_pena_ai_3d, accent = Color(0xFF027F75),
                                title = "Pena AI",
                                badge = "Tahap uji & pengembangan",
                                description = "Asisten keagamaan yang membuka kitab sebelum menjawab: ayat dan terjemah Kemenag, tafsir, qaul ulama beserta teks Arabnya, bahtsul masail, dan artikel. Masih diuji dan dikembangkan; telaah kembali jawabannya sebelum dipakai.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.Language, accent = Color(0xFF4F46E5),
                                title = "Portal Layanan",
                                description = "Buka ASN Digital (BKN), SSO Kemenag, e-PA, Pusaka, dan Pi7 tanpa keluar aplikasi; foto dikompres otomatis saat diunggah.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.SettingsBackupRestore, accent = Color(0xFF059669),
                                title = "Backup & Restore",
                                description = "Cadangkan dan pulihkan aktivitas, catatan, dan profil kapan pun dibutuhkan.",
                                isDarkTheme = isDarkTheme
                            )
                            InfoFeatureItem(
                                icon = Icons.Outlined.DarkMode, accent = Color(0xFF475569),
                                title = "Ringan & Responsif",
                                description = "Tema terang dan gelap, tata letak menyesuaikan ukuran layar dan huruf, serta hemat memori.",
                                isDarkTheme = isDarkTheme
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Salam hangat,\nDeveloper — Muh Rika Suryawan",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = bodyColor
                            )

                            // Kartu Apresiasi Kopi
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF8FAFC),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.7f) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        val clip = android.content.ClipData.newPlainText("GoPay", "081332139015")
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, "Nomor GoPay 0813-3213-9015 disalin!", Toast.LENGTH_SHORT).show()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isDarkTheme) Color(0xFF78350F).copy(alpha = 0.4f) else Color.White,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isDarkTheme) Color(0xFFB45309).copy(alpha = 0.35f) else Color(0xFFE2E8F0)
                                        ),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = "☕", fontSize = 18.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Ingin membelikan secangkir kopi?",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF475569)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "0813-3213-9015",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (isDarkTheme) Color(0xFF0D9488).copy(alpha = 0.25f) else Color(0xFFCCFBF1)
                                            ) {
                                                AutoSizeText(
                                                    text = "GoPay",
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDarkTheme) Color(0xFF2DD4BF) else Color(0xFF0F766E),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Salin",
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { 
                        showInfoDialog = false 
                        showSheet = true
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = checkUpdateManually,
                    enabled = !isCheckingUpdate,
                    colors = ButtonDefaults.textButtonColors(contentColor = primaryTeal)
                ) {
                    Text(if (isCheckingUpdate) "Memeriksa…" else "Cek Pembaruan", fontWeight = FontWeight.Bold)
                }
            }
        )
    } }

    Isolated { if (showMonthPicker) {
        val thisYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val yearOptions = remember(thisYear) { (thisYear - 9..thisYear).toList().reversed() }
        var expandedYear by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            tempMonth = selectedMonth ?: java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
            tempYear = selectedYear ?: thisYear
        }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showMonthPicker = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(28.dp),
                            spotColor = if (isDarkTheme) Color.Black else Color(0x350F172A),
                            ambientColor = if (isDarkTheme) Color.Black else Color(0x150F172A)
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    if (isDarkTheme) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.9f),
                                    if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color(0xFFE2E8F0).copy(alpha = 0.6f)
                                )
                            ),
                            shape = RoundedCornerShape(28.dp)
                        ),
                    shape = RoundedCornerShape(28.dp),
                    color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFFFFFFF)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Year Selector (Elevated floating card - clean solid)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 2.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    spotColor = if (isDarkTheme) Color.Black else Color(0x12000000)
                                )
                                .background(
                                    color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { expandedYear = !expandedYear }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Tahun",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
                                        )
                                        Text(
                                            text = tempYear.toString(),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (expandedYear) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Pilih Tahun",
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                            }

                            DropdownMenu(
                                expanded = expandedYear,
                                onDismissRequest = { expandedYear = false },
                                offset = androidx.compose.ui.unit.DpOffset(0.dp, 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                containerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                                tonalElevation = 0.dp,
                                shadowElevation = 8.dp,
                                border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .widthIn(min = 160.dp, max = 240.dp)
                                    .heightIn(max = 260.dp)
                            ) {
                                yearOptions.forEach { yearVal ->
                                    val isSelectedYear = yearVal == tempYear
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = yearVal.toString(),
                                                fontSize = 15.sp,
                                                fontWeight = if (isSelectedYear) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelectedYear) {
                                                    if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0E7490)
                                                } else {
                                                    if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF334155)
                                                }
                                            )
                                        },
                                        trailingIcon = if (isSelectedYear) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0E7490),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            tempYear = yearVal
                                            expandedYear = false
                                        },
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Month Grid (3x4 Micro-cards)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (row in 0 until 4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (col in 0 until 3) {
                                        val monthIdx = row * 3 + col
                                        val monthShort = java.text.DateFormatSymbols().shortMonths.getOrNull(monthIdx)?.replace(".", "") ?: ""
                                        val isSelected = tempMonth == monthIdx

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier
                                                            .shadow(
                                                                elevation = 8.dp,
                                                                shape = RoundedCornerShape(14.dp),
                                                                spotColor = Color(0x660D9488)
                                                            )
                                                            .background(
                                                                brush = Brush.horizontalGradient(
                                                                    listOf(
                                                                        Color(0xFF0D9488),
                                                                        Color(0xFF0E7490),
                                                                        Color(0xFF059669)
                                                                    )
                                                                ),
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                            .border(
                                                                width = 1.dp,
                                                                color = Color.White.copy(alpha = 0.45f),
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                    } else {
                                                        Modifier
                                                            .background(
                                                                color = if (isDarkTheme) Color(0xFF283548) else Color(0xFFF1F5F9),
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                            .border(
                                                                width = 1.dp,
                                                                color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0),
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                    }
                                                )
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { tempMonth = monthIdx },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = monthShort,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Color.White else (if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155)),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Action Buttons: Batal & Terapkan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Batal (Ghost / Outline Button)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .background(
                                        color = if (isDarkTheme) Color(0xFF283548) else Color(0xFFF1F5F9),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else Color(0xFFCBD5E1),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showMonthPicker = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Batal",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                )
                            }

                            // Terapkan (Primary Capsule with Rich Teal Gradient and Glowing Shadow)
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(46.dp)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = RoundedCornerShape(50),
                                        spotColor = Color(0x660E7490)
                                    )
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF0D9488),
                                                Color(0xFF0E7490),
                                                Color(0xFF1E3A8A)
                                            )
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.45f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        viewModel.selectMonthYear(tempMonth, tempYear)
                                        showMonthPicker = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Terapkan",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 0.3.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    } }

    var showCameraScreen by remember { mutableStateOf(false) }
    var showSimpenaisScreen by remember { mutableStateOf(false) }
    var showPi7Screen by remember { mutableStateOf(false) }
    var showPenaAiScreen by rememberSaveable { mutableStateOf(false) }
    var showPusakaScreen by rememberSaveable { mutableStateOf(false) }
    var showAsnDigitalScreen by rememberSaveable { mutableStateOf(false) }
    var showSsoKemenagScreen by rememberSaveable { mutableStateOf(false) }
    // Teks dibagikan dari aplikasi lain (Gemini/Chrome/WhatsApp) → buka editor catatan baru
    val sharedNoteText by viewModel.sharedNoteText.collectAsState()
    LaunchedEffect(sharedNoteText) {
        if (sharedNoteText != null) {
            pendingSharedNoteText = sharedNoteText
            selectedNote = null
            showNoteDialog = true
            viewModel.onSharedTextConsumed()
        }
    }
    val navigateToPusaka by viewModel.navigateToPusaka.collectAsState()
    LaunchedEffect(navigateToPusaka) {
        if (navigateToPusaka) {
            showPusakaScreen = true
            showSheet = false
            viewModel.onPusakaNavigated()
        }
    }
    var showAiSettingsDialogSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    // Hapus: val wallpaperPrefs, wallpaperPickerLauncher, showWallpaperDialog, AlertDialog, dan IconButton Wallpaper di sheet

    // Menggunakan ResponsiveUtils untuk konsistensi
    val screenSize = ResponsiveUtils.getScreenSize()
    val screenHeight = ResponsiveUtils.getScreenHeight()
    val responsivePadding = ResponsiveUtils.getResponsivePadding()
    val responsiveTextSize = ResponsiveUtils.getResponsiveTextSize()
    val responsiveButtonSize = ResponsiveUtils.getResponsiveButtonSize()
    val responsiveProfileImageSize = ResponsiveUtils.getResponsiveProfileImageSize()
    val headerTextColor = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
    
    if (showDialog) {
        AddEditActivityDialog(
            activity = selectedActivity,
            isDarkTheme = isDarkTheme,
            onDismiss = { 
                Logger.debug("Activity dialog dismissed", "PenagayaApp-UI")
                showDialog = false 
            },
            onSave = { activityName, workDescription, date ->
                try {
                    if (selectedActivity == null) {
                        Logger.info("Adding new activity: $activityName", "PenagayaApp-UI")
                        AppMonitor.trackButtonClick("MainScreen", "AddActivity")
                        viewModel.addActivity(activityName, workDescription, date = date)
                    } else {
                        selectedActivity?.let { activity ->
                            Logger.info("Updating activity: ${activity.id}", "PenagayaApp-UI")
                            AppMonitor.trackButtonClick("MainScreen", "EditActivity")
                            viewModel.updateActivity(activity.copy(activityName = activityName, workDescription = workDescription, date = date))
                        } ?: run {
                            Logger.error("selectedActivity is null when trying to update", null, "PenagayaApp-UI")
                        }
                    }
                    showDialog = false
                    backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                } catch (e: Exception) {
                    Logger.error("Failed to save activity", e, "PenagayaApp-UI")
                }
            }
        )
    } else if (showBuktiDukungDialog) {
        BuktiDukungDialog(
            userProfile = userProfile,
            isDarkTheme = isDarkTheme,
            imageUri = buktiDukungImageUri,
            onDismiss = { 
                showBuktiDukungDialog = false
                buktiDukungImageUri = null
                buktiDukungFormData = null
                showSheet = true  // Kembali ke bottom sheet
            },
            onImagePick = { buktiDukungImagePickerLauncher.launch("image/*") },
            onExport = { formData ->
                buktiDukungFormData = formData
                // Gunakan tanggal dari formData, bukan tanggal ekspor
                val tanggalFromForm = formData["tanggal"] ?: ""
                val fileName = try {
                    if (tanggalFromForm.isNotEmpty()) {
                        // Parse tanggal dari format "dd MMMM yyyy" (contoh: "15 Januari 2024")
                        var date: Date? = null
                        // Coba dengan Locale default terlebih dahulu
                        try {
                            val inputFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
                            date = inputFormat.parse(tanggalFromForm)
                        } catch (e: Exception) {
                            // Fallback ke Locale Indonesia jika default gagal
                            try {
                                val inputFormat = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
                                date = inputFormat.parse(tanggalFromForm)
                            } catch (e2: Exception) {
                                // Jika masih gagal, date tetap null
                            }
                        }
                        if (date != null) {
                            // Format ke "ddMMyyyy" untuk nama file (contoh: 11 November 2025 -> 11112025)
                            val outputFormat = SimpleDateFormat("ddMMyyyy", Locale.getDefault())
                            "Bukti_Dukung_${outputFormat.format(date)}.pdf"
                        } else {
                            // Fallback ke tanggal saat ini jika parsing gagal
                            "Bukti_Dukung_${SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())}.pdf"
                        }
                    } else {
                        // Fallback ke tanggal saat ini jika tanggal kosong
                        "Bukti_Dukung_${SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())}.pdf"
                    }
                } catch (e: Exception) {
                    // Fallback ke tanggal saat ini jika terjadi error
                    "Bukti_Dukung_${SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())}.pdf"
                }
                
                // Generate temp file and show preview
                scope.launch(Dispatchers.IO) {
                    try {
                        val tempFile = File.createTempFile("preview_bukti_dukung", ".pdf", context.cacheDir)
                        val profile = viewModel.userProfile.value
                        
                        BuktiDukungExporter.createBuktiDukungPdfToStream(
                            context = context,
                            title = formData["title"] ?: "BUKTI DUKUNG (EVIDEN)",
                            subtitle = formData["subtitle"] ?: "",
                            nama = formData["nama"] ?: "",
                            nip = formData["nip"] ?: "",
                            jenjangJabatan = formData["jenjangJabatan"] ?: "",
                            pangkatGolongan = formData["pangkatGolongan"] ?: "",
                            kelompokBinaan = formData["kelompokBinaan"] ?: "",
                            alamat = formData["alamat"] ?: "",
                            hariTanggal = formData["hariTanggal"] ?: "",
                            waktu = formData["waktu"] ?: "",
                            materi = formData["materi"] ?: "",
                            keterangan = formData["keterangan"] ?: "",
                            kepalaKuaName = profile?.pejabatKuaName ?: "",
                            kepalaKuaNip = profile?.pejabatKuaNip ?: "",
                            penyuluhName = profile?.penyuluhName ?: "",
                            penyuluhNip = profile?.penyuluhNip ?: "",
                            lokasi = profile?.lokasi ?: "",
                            tanggal = formData["tanggal"] ?: "",
                            imageUri = buktiDukungImageUri,
                            atasanSignatureFile = if (includeAtasanSignature) java.io.File(context.filesDir, "signature_atasan.png") else null,
                            pegawaiSignatureFile = if (includePegawaiSignature) java.io.File(context.filesDir, "signature_pegawai.png") else null,
                            outputStream = tempFile.outputStream()
                        )
                        
                        withContext(Dispatchers.Main) {
                            previewPdfFile = tempFile
                            tempPdfFileForExport = tempFile
                            onPreviewSave = {
                                exportBuktiDukungLauncher.launch(fileName)
                            }
                            showPdfPreview = true
                            showBuktiDukungDialog = false
                            showSheet = true // Kembali ke bottom sheet (akan tertutup oleh preview sementara)
                        }
                    } catch (e: Exception) {
                        Logger.error("Failed to generate bukti dukung preview", e, "PenagayaApp-UI")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Gagal memuat preview: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            context = context,
            includeAtasanSignature = includeAtasanSignature,
            includePegawaiSignature = includePegawaiSignature,
            onIncludeAtasanSignatureChange = { 
                includeAtasanSignature = it
                sharedPreferences.edit().putBoolean("include_atasan_signature", it).apply()
            },
            onIncludePegawaiSignatureChange = { 
                includePegawaiSignature = it
                sharedPreferences.edit().putBoolean("include_pegawai_signature", it).apply()
            },
            onManageSignature = { target ->
                signatureTarget = target
            }
        )
    } else if (showCalendarDialog) {
        CalendarDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { 
                showCalendarDialog = false 
                showSheet = true
            },
            reminders = remindersState,
            onPersistReminders = { persistReminders() },
            activities = activities
        )
    } else {
        // Ukuran beranda yang sebenarnya (layar penuh, layar terbagi, lipat, diputar)
        val latarDensity = LocalDensity.current
        var berandaPx by remember(configuration.screenWidthDp, configuration.screenHeightDp) {
            mutableStateOf(with(latarDensity) { androidx.compose.ui.unit.IntSize(configuration.screenWidthDp.dp.roundToPx(), configuration.screenHeightDp.dp.roundToPx()) })
        }
        val kubah = BatikLatar.arch(berandaPx.width.toFloat(), berandaPx.height.toFloat(), latarDensity.density)
        // Lanskap yang pendek: layar tidak cukup tinggi untuk susunan tegak
        val isShortLandscape = configuration.screenWidthDp > configuration.screenHeightDp && configuration.screenHeightDp < 680
        // "pena • gaya" hanya tampil bila seluruh isi muat, jadi tidak pernah tertindih kartu
        val tampilkanKaki by remember(isShortLandscape) {
            androidx.compose.runtime.derivedStateOf { !isShortLandscape && !activityListState.canScrollForward && !activityListState.canScrollBackward }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { berandaPx = it }
                .pointerInput(isDeleteIconVisible, selectedActivityForOptions, selectedActivities) {
                    detectTapGestures {
                        focusManager.clearFocus()
                        if (isDeleteIconVisible) {
                            isDeleteIconVisible = false
                        }
                        if (selectedActivityForOptions != null) {
                            selectedActivityForOptions = null
                        }
                        if (selectedActivities.isNotEmpty()) {
                            selectedActivities = setOf()
                        }
                    }
                }
        ) {
        BatikBackground(isDarkTheme = isDarkTheme, customWallpaperUri = customWallpaperUri, context = context, showFooter = tampilkanKaki)
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = jarakSampingSeimbang())
        ) {
            // Tinggi judul paling sedikit sampai bawah garis kubah, jadi kartu pertama tidak menindih garis emas
            val bawahKubah = with(latarDensity) { kubah.baseY.toDp() } + (BatikLatar.STROKE_DP / 2f).dp
            Column(Modifier.fillMaxWidth().heightIn(min = if (customWallpaperUri == null) bawahKubah + 12.dp else 0.dp)) {
            // Responsive top spacing based on screen height
            val topSpacing = when (screenHeight) {
                ScreenHeight.SHORT -> 24.dp
                ScreenHeight.TALL -> 48.dp
            }
            Spacer(modifier = Modifier.height(topSpacing))
            
            // HEADER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = when (screenHeight) {
                            ScreenHeight.SHORT -> 16.dp
                            ScreenHeight.TALL -> 32.dp
                        }, 
                        start = responsivePadding.horizontal, 
                        end = responsivePadding.horizontal
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "PENAGAYA",
                        style = when (screenHeight) {
                            ScreenHeight.SHORT -> MaterialTheme.typography.headlineSmall
                            ScreenHeight.TALL -> MaterialTheme.typography.headlineMedium
                        },
                        fontWeight = FontWeight.Bold,
                        // Lanskap pendek: kubahnya kecil, jadi judul mengikuti lebar kubah agar tidak menyentuh garis emas
                        fontSize = if (isShortLandscape && customWallpaperUri == null) with(latarDensity) {
                            minOf(MaterialTheme.typography.headlineSmall.fontSize.toPx(), kubah.width * 0.068f).toSp()
                        } else androidx.compose.ui.unit.TextUnit.Unspecified,
                        maxLines = 1,
                        color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "SuperApp",
                        style = when (screenHeight) {
                            ScreenHeight.SHORT -> MaterialTheme.typography.bodySmall
                            ScreenHeight.TALL -> MaterialTheme.typography.bodyMedium
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
                    )
                }
            }
            Spacer(modifier = Modifier.height(when (screenHeight) {
                ScreenHeight.SHORT -> 8.dp
                ScreenHeight.TALL -> 12.dp
            }))
            }
            
            // KONTEN SCROLLABLE: batasi lebar pada layar besar agar kartu tetap mudah dibaca.
            val listGap = when (screenHeight) {
                ScreenHeight.SHORT -> 6.dp
                ScreenHeight.TALL -> 8.dp
            }
            val listWidthMod = Modifier
                .widthIn(max = LEBAR_ISI_BERANDA)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = responsivePadding.horizontal)
            // part 0 = beranda; part 1 = bagian atas halaman Aktivitas (diam, sampai kotak Daftar Aktivitas);
            // part 2 = daftar kegiatan (satu-satunya bagian yang digulir).
            val listContent: androidx.compose.foundation.lazy.LazyListScope.(Int) -> Unit = { part ->
                // Tombol hapus massal jika mode seleksi aktif
                if (isSelectionMode && part == 1) {
                    item(key = "delete_selected_button") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Button(
                                onClick = {
                                    // Hapus semua yang ditandai
                                    activities.filter { selectedActivities.contains(it.id) }
                                        .forEach { viewModel.deleteActivity(it) }
                                    selectedActivities = setOf()
                                    backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 0.dp,
                                    hoveredElevation = 0.dp
                                )
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hapus yang Ditandai (${selectedActivities.size})")
                            }
                        }
                    }
                }
                if (part == 0 || part == 3) {
                item(key = "user_profile_section") { Box(Modifier.onSizeChanged { homeProfileH = it.height }) {
                    val arrowRotation by animateFloatAsState(
                        targetValue = if (isUserProfileVisible) 180f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "profileArrowRotation"
                    )

                    val cardBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
                    val cardBorder: BorderStroke? = if (isDarkTheme) BorderStroke(1.dp, Color(0xFF334155)) else null
                    val headerTextColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F2B48)
                    val accentIconTint = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF2563EB)

                    val profileFieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6),
                        unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                        focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color.White,
                        unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                        focusedLabelColor = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF2563EB),
                        unfocusedLabelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                        focusedLeadingIconColor = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6),
                        unfocusedLeadingIconColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                        focusedTextColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                        unfocusedTextColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                        cursorColor = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF3B82F6)
                    )
                    val profileFieldShape = RoundedCornerShape(14.dp)
                    val fieldTextStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, 
                        color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                        fontSize = 14.sp
                    )

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 0.dp
                        ),
                        border = cardBorder,
                        colors = CardDefaults.cardColors(
                            containerColor = cardBg
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isUserProfileVisible = !isUserProfileVisible }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ProfileAvatar(name = name, isDark = isDarkTheme, size = 56.dp) { showProfilePhotoSheet = true }
                                    Column {
                                        Text(
                                            stringResource(R.string.user_profile),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = headerTextColor
                                        )
                                        Text(
                                            if (name.isNotBlank()) name else "Atur profil & jabatan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.size(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.toggle_profile_visibility),
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(arrowRotation),
                                        tint = accentIconTint
                                    )
                                }
                            }

                            if (isUserProfileVisible) {
                                HorizontalDivider(
                                    color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFF1F5F9),
                                    thickness = 1.dp
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = when (screenHeight) {
                                            ScreenHeight.SHORT -> 380.dp
                                            ScreenHeight.TALL -> 480.dp
                                        })
                                ) {
                                    val scrollState = rememberScrollState()
                                    Scaffold(
                                        containerColor = Color.Transparent,
                                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                        bottomBar = {
                                            Surface(
                                                color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            viewModel.saveUserProfile(
                                                                name = name,
                                                                nip = nip,
                                                                position = position,
                                                                rank = rank,
                                                                group = group,
                                                                pejabatKuaName = pejabatKuaName,
                                                                pejabatKuaNip = pejabatKuaNip,
                                                                pejabatKuaJabatan = pejabatKuaJabatan,
                                                                lokasi = lokasi,
                                                                penyuluhName = penyuluhName,
                                                                penyuluhNip = penyuluhNip,
                                                                jabatanPegawai = jabatanPegawai
                                                            )
                                                            focusManager.clearFocus()
                                                            isUserProfileVisible = false
                                                            backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .shadow(
                                                                elevation = 8.dp,
                                                                shape = RoundedCornerShape(50),
                                                                spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.5f) else Color(0xFF2563EB).copy(alpha = 0.45f),
                                                                ambientColor = if (isDarkTheme) Color(0xFF4F46E5).copy(alpha = 0.25f) else Color(0xFF1D4ED8).copy(alpha = 0.2f)
                                                            ),
                                                        shape = RoundedCornerShape(50),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = Color.Transparent,
                                                            contentColor = Color.White
                                                        ),
                                                        contentPadding = PaddingValues()
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(
                                                                    Brush.horizontalGradient(
                                                                        colors = if (isDarkTheme) listOf(
                                                                            Color(0xFF4338CA),
                                                                            Color(0xFF4F46E5),
                                                                            Color(0xFF6366F1)
                                                                        ) else listOf(
                                                                            Color(0xFF1D4ED8),
                                                                            Color(0xFF2563EB),
                                                                            Color(0xFF3B82F6)
                                                                        )
                                                                    ),
                                                                    shape = RoundedCornerShape(50)
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.Center
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.Save, 
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(
                                                                    stringResource(R.string.save_profile),
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 14.sp,
                                                                    color = Color.White,
                                                                    letterSpacing = 0.5.sp
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    ) { innerPadding ->
                                        Column(
                                            modifier = Modifier
                                                .padding(bottom = innerPadding.calculateBottomPadding())
                                                .fillMaxWidth()
                                                .verticalScroll(scrollState)
                                                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            AutocompleteOutlinedTextField(
                                                value = name,
                                                onValueChange = { name = it },
                                                label = { Text("Nama Lengkap", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Ahmad Muhammad, S.H.", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getNameHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.saveName(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = nip,
                                                onValueChange = { nip = it },
                                                label = { Text("Nomor Induk Pegawai (NIP)", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("18 digit NIP", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getNipHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.saveNip(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = position,
                                                onValueChange = { position = it },
                                                label = { Text("Jabatan", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Penyuluh Agama Islam", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getPositionHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.savePosition(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = rank,
                                                onValueChange = { rank = it },
                                                label = { Text("Pangkat", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Ahli Pertama", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getRankHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.saveRank(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = group,
                                                onValueChange = { group = it },
                                                label = { Text("Golongan / Ruang", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: IX / III/a", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getGroupHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.saveGroup(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 12.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                HorizontalDivider(modifier = Modifier.weight(1f), color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                                    border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1)),
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Edit,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(13.dp),
                                                            tint = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF2563EB)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = "Kolom untuk Tanda Tangan",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
                                                        )
                                                    }
                                                }
                                                HorizontalDivider(modifier = Modifier.weight(1f), color = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))
                                            }

                                            AutocompleteOutlinedTextField(
                                                value = pejabatKuaName,
                                                onValueChange = { pejabatKuaName = it },
                                                label = { Text("Nama Lengkap Atasan", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Dr. H. Abdullah, M.Ag.", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.SupervisorAccount, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getPejabatKuaNameHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.savePejabatKuaName(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = pejabatKuaNip,
                                                onValueChange = { pejabatKuaNip = it },
                                                label = { Text("NIP Atasan", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("NIP Pejabat Atasan", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getPejabatKuaNipHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.savePejabatKuaNip(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = pejabatKuaJabatan,
                                                onValueChange = { pejabatKuaJabatan = it },
                                                label = { Text("Jabatan Atasan", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Kepala KUA Kec. Trenggalek", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.BusinessCenter, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getPejabatKuaJabatanHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.savePejabatKuaJabatan(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = lokasi,
                                                onValueChange = { lokasi = it },
                                                label = { Text("Lokasi Penugasan", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Trenggalek", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getLokasiHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.saveLokasi(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = penyuluhName,
                                                onValueChange = { penyuluhName = it },
                                                label = { Text("Nama Lengkap Pegawai", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("Nama pegawai penyuluh", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getPenyuluhNameHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.savePenyuluhName(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            AutocompleteOutlinedTextField(
                                                value = penyuluhNip,
                                                onValueChange = { penyuluhNip = it },
                                                label = { Text("NIP Pegawai", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("NIP pegawai penyuluh", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                historyFlow = FormHistoryPreferences.getPenyuluhNipHistory(context),
                                                onSaveHistory = { FormHistoryPreferences.savePenyuluhNip(context, it) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape,
                                                isDarkTheme = isDarkTheme
                                            )
                                            OutlinedTextField(
                                                value = jabatanPegawai,
                                                onValueChange = { jabatanPegawai = it },
                                                label = { Text("Jabatan Pegawai", fontWeight = FontWeight.Medium) },
                                                placeholder = { Text("misal: Penyuluh Agama Islam", color = Color.Gray.copy(alpha = 0.6f)) },
                                                leadingIcon = { Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(20.dp)) },
                                                modifier = Modifier.fillMaxWidth(),
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                                textStyle = fieldTextStyle,
                                                colors = profileFieldColors,
                                                shape = profileFieldShape
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } }
                }
                if (part == 0 || part == 3) {
                    item(key = "home_calendar") {
                        Column(Modifier.onSizeChanged { homeCalendarH = it.height }) {
                            Spacer(Modifier.height(4.dp))
                            CalendarInfoRow(isDarkTheme = isDarkTheme, horizontalPadding = 0.dp, onClick = { showCalendarDialog = true })
                        }
                    }
                }
                if (part == 0 || part == 4) {
                    item(key = "home_features") {
                        val density = LocalDensity.current
                        val listGap = when (screenHeight) { ScreenHeight.SHORT -> 6.dp; ScreenHeight.TALL -> 8.dp }
                        val homeTileSize = if (part == 4 && homeRightH > 0) with(density) {
                            // Lanskap: kolom kanan hanya berisi kotak fitur dan bar menu
                            val menuH = if (homeMenuH > 0) homeMenuH.toDp() else 122.dp
                            (homeRightH.toDp() - menuH - listGap - 16.dp) / 2
                        } else if (homeListH > 0 && homeProfileH > 0 && homeCalendarH > 0) with(density) {
                            // Sisa tinggi untuk dua baris kotak: tinggi daftar dikurangi profil, kalender, bar menu,
                            // jarak antar-item (3), jarak atas grid (6 dp) dan jarak antar-baris (8 dp).
                            // Bar menu belum terukur bila masih di luar layar: pakai perkiraannya.
                            val menuH = if (homeMenuH > 0) homeMenuH.toDp() else 122.dp
                            (homeListH.toDp() - homeProfileH.toDp() - homeCalendarH.toDp() - menuH - listGap * 3 - 16.dp) / 2
                        } else null
                        Column {
                            Spacer(Modifier.height(6.dp))
                            BerandaFeatureGrid(
                                isDarkTheme = isDarkTheme,
                                tileSize = homeTileSize,
                                onPenaAi = { showPenaAiScreen = true },
                                onAktivitas = { showAktivitas = true },
                                onEpa = { showSimpenaisScreen = true },
                                onPusaka = { showPusakaScreen = true }
                            )
                        }
                    }
                    item(key = "home_menu") {
                        Column(Modifier.onSizeChanged { homeMenuH = it.height }) {
                            Spacer(Modifier.height(6.dp))
                            BerandaMenuBar(isDarkTheme = isDarkTheme, onMenu = { showSheet = true }, onThemeToggle = onThemeToggle)
                            Spacer(Modifier.height(if (part == 4) 8.dp else 46.dp))
                        }
                    }
                }

                if (part == 1) {
                item {
                    val circleBtnSize = responsiveButtonSize.height
                    val circleIconSize = if (screenSize == ScreenSize.SMALL) 20.dp else 22.dp
                    val verticalSpacing = when (screenHeight) {
                        ScreenHeight.SHORT -> 11.dp
                        ScreenHeight.TALL -> 14.dp
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = verticalSpacing,
                                bottom = (verticalSpacing - 3.dp).coerceAtLeast(8.dp)
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Paling Kiri: kembali ke beranda (berbentuk lingkaran)
                        Box(
                            modifier = Modifier
                                .size(circleBtnSize)
                                .bouncePress()
                                .shadow(
                                    elevation = if (isDarkTheme) 0.dp else 3.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = 0.04f),
                                    spotColor = Color.Black.copy(alpha = 0.08f)
                                )
                                .background(
                                    if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                                    CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFE2E8F0),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable { showAktivitas = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali ke beranda",
                                modifier = Modifier.size(circleIconSize),
                                tint = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // 2. Di Tengah: Tombol Menu (berbentuk lingkaran, menggantikan avatar profil)
                        Box(
                            modifier = Modifier
                                .size(circleBtnSize)
                                .bouncePress()
                                .shadow(
                                    elevation = if (isDarkTheme) 0.dp else 3.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = 0.04f),
                                    spotColor = Color.Black.copy(alpha = 0.08f)
                                )
                                .background(
                                    if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                                    CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFE2E8F0),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable { showSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = "Layanan Lainnya",
                                modifier = Modifier.size(circleIconSize),
                                tint = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Tombol Tambah Aktivitas kembali ke bentuk pil seperti sebelumnya.
                        val configuration = LocalConfiguration.current
                        val exportButtonWidth = (((configuration.screenWidthDp.dp - (responsivePadding.horizontal * 2)) / 2) - 24.dp).coerceIn(120.dp, 420.dp)

                        val addActivityInteractionSource = remember { MutableInteractionSource() }
                        val isAddActivityPressed by addActivityInteractionSource.collectIsPressedAsState()
                        val addBtnScale = remember { androidx.compose.animation.core.Animatable(1f) }
                        val addIconRotate = remember { androidx.compose.animation.core.Animatable(0f) }

                        LaunchedEffect(isAddActivityPressed) {
                            if (isAddActivityPressed) {
                                addBtnScale.animateTo(
                                    targetValue = 0.92f,
                                    animationSpec = androidx.compose.animation.core.tween(70, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                )
                            } else if (addBtnScale.value < 1f) {
                                addBtnScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                        stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(responsiveButtonSize.height)
                                .width(exportButtonWidth)
                                .graphicsLayer {
                                    scaleX = addBtnScale.value
                                    scaleY = addBtnScale.value
                                }
                                .shadow(
                                    elevation = if (isAddActivityPressed) 1.dp else 4.dp,
                                    shape = RoundedCornerShape(50),
                                    spotColor = Color(0x350E7490)
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF0E7490),
                                            Color(0xFF155E75),
                                            Color(0xFF1E3A8A)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.35f),
                                            Color.Transparent
                                        )
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable(
                                    interactionSource = addActivityInteractionSource,
                                    indication = LocalIndication.current
                                ) {
                                    scope.launch {
                                        // Animasi tekan membal (tactile bounce) & rotasi halus ikon tambah
                                        launch {
                                            addBtnScale.animateTo(
                                                targetValue = 0.88f,
                                                animationSpec = androidx.compose.animation.core.tween(70, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                            )
                                            addBtnScale.animateTo(
                                                targetValue = 1f,
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                        launch {
                                            addIconRotate.animateTo(
                                                targetValue = 90f,
                                                animationSpec = androidx.compose.animation.core.tween(150, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                            )
                                            addIconRotate.snapTo(0f)
                                        }
                                        kotlinx.coroutines.delay(90)
                                        selectedActivity = null
                                        showDialog = true
                                    }
                                }
                                .padding(horizontal = if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(if (screenSize == ScreenSize.SMALL) 16.dp else 18.dp)
                                        .graphicsLayer { rotationZ = addIconRotate.value },
                                    tint = Color.White
                                )
                                Spacer(Modifier.width(if (screenSize == ScreenSize.SMALL) 4.dp else 6.dp))
                                AutoSizeText(
                                    text = stringResource(R.string.add_activity),
                                    fontSize = if (screenSize == ScreenSize.SMALL) 11.5.sp else responsiveTextSize.small,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    minScale = 0.7f
                                )
                            }
                        }
                    }
                }

                item {
                    val focusManager = LocalFocusManager.current
                    // Add state to track focus
                    var isSearchFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    focusManager.clearFocus()
                                })
                            }
                    ) {
                        Column {
                            // Cari Aktivitas header removed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.onSearchQueryChange(it) },
                                label = null,
                                placeholder = {
                                    Text(
                                        "Cari Aktivitas",
                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        fontSize = if (screenSize == ScreenSize.SMALL) 11.5.sp else 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = responsiveButtonSize.height + (if (screenSize == ScreenSize.SMALL) 2.dp else 6.dp))
                                    .padding(top = 4.dp, bottom = 4.dp)
                                    .shadow(
                                        elevation = 3.dp,
                                        shape = CircleShape,
                                        spotColor = if (isDarkTheme) Color.Black.copy(alpha = 0.4f) else Color(0x12000000)
                                    )
                                    .onFocusChanged { focusState -> isSearchFocused = focusState.isFocused },
                                shape = CircleShape,
                                singleLine = true,
                                maxLines = 1,
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, 
                                    color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF1E293B),
                                    fontSize = if (screenSize == ScreenSize.SMALL) 12.sp else 13.5.sp
                                ),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Cari",
                                        tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF2B6787),
                                        modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 18.dp else 20.dp)
                                    )
                                },
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0),
                                    focusedBorderColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0E7490),
                                    focusedContainerColor = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.9f) else Color.White.copy(alpha = 0.95f),
                                    unfocusedContainerColor = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.88f)
                                )
                            )

                            Spacer(Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 10.dp))

                            // Elevated Tactile Square Calendar Button with rounded corners
                            val calBtnSize = if (screenSize == ScreenSize.SMALL) responsiveButtonSize.height else responsiveButtonSize.height + 4.dp
                            Box(
                                modifier = Modifier
                                    .size(calBtnSize)
                                    .bouncePress()
                                    .shadow(
                                        elevation = 4.dp,
                                        shape = RoundedCornerShape(14.dp),
                                        spotColor = if (isDarkTheme) Color.Black.copy(alpha = 0.45f) else Color(0x18000000)
                                    )
                                    .background(
                                        color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showFilterDatePicker = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = stringResource(R.string.filter_by_date),
                                    tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF2B6787),
                                    modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 19.dp else 21.dp)
                                )
                            }
                        }
                    }
                }

                    filterDate?.let {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.filtering_by, SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = headerTextColor
                            )
                                Button(
                                    onClick = { viewModel.onFilterDateChanged(null) },
                                    modifier = Modifier.bouncePress(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787),
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 0.dp,
                                        pressedElevation = 0.dp,
                                        hoveredElevation = 0.dp
                                    )
                                ) {
                                        Icon(
                                            Icons.Default.Clear, 
                                            contentDescription = null,
                                            modifier = Modifier.size(responsiveButtonSize.iconSize)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            stringResource(R.string.clear_filter),
                                            fontSize = responsiveTextSize.small
                                        )
                                    }
                        }
                    }
                }



                item {
                    Spacer(modifier = Modifier.height(1.dp))
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedMonth != null && selectedYear != null) {
                            Button(
                                onClick = { viewModel.clearMonthYear() },
                                modifier = Modifier
                                    .bouncePress()
                                    .height(responsiveButtonSize.height)
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 0.dp,
                                    hoveredElevation = 0.dp
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                listOf(
                                                    Color(0xFF246A8E),
                                                    Color(0xFF2B789E),
                                                    Color(0xFF1E5B7C)
                                                )
                                            ),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .border(
                                            width = 1.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.35f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "Bulan ini",
                                        fontSize = responsiveTextSize.small,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { showMonthPicker = true },
                            modifier = Modifier
                                .bouncePress()
                                .height(responsiveButtonSize.height)
                                .weight(1f)
                                .padding(horizontal = if (selectedMonth != null && selectedYear != null) 8.dp else 12.dp),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp,
                                hoveredElevation = 0.dp
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF246A8E),
                                                Color(0xFF2B789E),
                                                Color(0xFF1E5B7C)
                                            )
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Pilih Bulan", 
                                    fontSize = responsiveTextSize.small,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color.White
                                )
                            }
                        }
                        Button(
                            onClick = { showExportDialog = true },
                            modifier = Modifier
                                .bouncePress()
                                .height(responsiveButtonSize.height)
                                .weight(1f)
                                .padding(horizontal = if (selectedMonth != null && selectedYear != null) 8.dp else 12.dp),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp,
                                hoveredElevation = 0.dp
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF246A8E),
                                                Color(0xFF2B789E),
                                                Color(0xFF1E5B7C)
                                            )
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Ekspor", 
                                    fontSize = responsiveTextSize.small,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Teks bulan dan tahun di tengah antara tombol dan header tabel
                selectedMonth?.let { month ->
                    selectedYear?.let { year ->
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            val monthName = java.text.DateFormatSymbols().months[month]
                            Text(
                                "$monthName $year",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C),
                                fontSize = responsiveTextSize.medium,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(0.dp))
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                item(key = "daftar_aktivitas_header") {
                    Surface(
                        color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.92f) else Color(0xFFFBFBFD).copy(alpha = 0.92f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF80CBC4).copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Assignment,
                                        contentDescription = null,
                                        tint = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F766E),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Daftar Aktivitas",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.85f) else Color(0xFFF1F5F9),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0)
                                )
                            ) {
                                AutoSizeText(
                                    text = if (searchQuery.isNotBlank()) "${activities.size} hasil" else "Total: ${activities.size}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                }
                if (part == 2) {
                val displayActivities = if (sortNewestFirst) {
                    activities.sortedByDescending { it.date }
                } else {
                    activities.sortedBy { it.date }
                }

                itemsIndexed(items = displayActivities, key = { _, activity -> activity.id }) { index, activity ->
                    val isSelectedForOptions = selectedActivityForOptions?.id == activity.id
                    val isMarked = selectedActivities.contains(activity.id)
                    val dateKey = activityDateFormatter.format(Date(activity.date))
                    val perDateContainerColor = dateToContainer[dateKey]
                        ?: if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFE0E3EB)
                    val perDateTextColor = dateToText[dateKey]
                        ?: (if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF3F3A3C))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(activity.id, isSelectionMode) {
                                detectTapGestures(
                                    onTap = {
                                        if (isSelectionMode) {
                                            selectedActivities = if (isMarked) selectedActivities - activity.id else selectedActivities + activity.id
                                        } else {
                                            selectedActivity = activity
                                            showDialog = true
                                        }
                                    },
                                    onLongPress = {
                                        selectedActivities = selectedActivities + activity.id
                                    }
                                )
                            },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isMarked) Color(0xFF4CAF50) 
                                    else if (isDarkTheme) Color.White.copy(alpha = 0.08f) 
                                    else Color(0xFFE2E8F0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isMarked && isDarkTheme -> Color(0xFF388E3C).copy(alpha = 0.25f)
                                isMarked && !isDarkTheme -> Color(0xFFE8F5E9)
                                else -> perDateContainerColor
                            }
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 1. Nomor urut (Badge lingkaran)
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(
                                                color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF0F5143)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // 2. Garis vertikal aksen
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(38.dp)
                                            .background(
                                                color = if (isDarkTheme) Color(0xFF2DD4BF) else Color(0xFF80CBC4),
                                                shape = RoundedCornerShape(2.dp)
                                            )
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // 3. Kolom teks: Judul & Keterangan
                                    val compactItem = effectiveWidthDp() < 330f
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = activity.activityName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (screenSize == ScreenSize.SMALL) 13.sp else 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isMarked) (if (isDarkTheme) MaterialTheme.colorScheme.onSurface else Color(0xFF3F3A3C)) else perDateTextColor,
                                            lineHeight = 18.sp
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = activity.workDescription,
                                            fontSize = if (screenSize == ScreenSize.SMALL) 11.5.sp else 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isMarked) (if (isDarkTheme) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f) else Color(0xFF64748B)) else perDateTextColor.copy(alpha = 0.75f),
                                            lineHeight = 16.sp
                                        )
                                        if (compactItem) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(activity.date)),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // 4. Tanggal & Tombol Aksi (Kanan)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Tanggal & Ikon Kalender (di layar sempit tanggal pindah ke bawah deskripsi)
                                        if (!compactItem) Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(end = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DateRange,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(Date(activity.date)),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155)
                                            )
                                        }

                                        // Kolom Aksi: Titik Tiga (Atas) & Panah Kanan (Bawah)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            var menuExpanded by remember { mutableStateOf(false) }
                                            Box {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .bounceClick(shape = CircleShape) { menuExpanded = true },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.MoreVert,
                                                        contentDescription = "Opsi",
                                                        modifier = Modifier.size(18.dp),
                                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { menuExpanded = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("Detail & Ubah") },
                                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            selectedActivity = activity
                                                            showDialog = true
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (isMarked) "Batal Tandai" else "Tandai") },
                                                        leadingIcon = { Icon(if (isMarked) Icons.Default.Close else Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            selectedActivities = if (isMarked) selectedActivities - activity.id else selectedActivities + activity.id
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            viewModel.deleteActivity(activity)
                                                            backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                                                        }
                                                    )
                                                }
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .bounceClick(shape = CircleShape) {
                                                        selectedActivity = activity
                                                        showDialog = true
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowRight,
                                                    contentDescription = "Detail",
                                                    modifier = Modifier.size(18.dp),
                                                    tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Opsi yang muncul saat long press (jika ingin tetap ada)
                                if (isSelectedForOptions) {
                                    Divider(
                                        color = if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f) else Color.Gray.copy(alpha = 0.3f),
                                        thickness = 1.dp
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        Button(
                                            onClick = {
                                                selectedActivities = selectedActivities + activity.id
                                                selectedActivityForOptions = null
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787),
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(
                                                defaultElevation = 0.dp,
                                                pressedElevation = 0.dp,
                                                hoveredElevation = 0.dp
                                            ),
                                            modifier = Modifier.weight(1f).padding(end = 4.dp).bouncePress()
                                        ) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Tandai",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                "Tandai",
                                                fontSize = responsiveTextSize.small
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.deleteActivity(activity)
                                                selectedActivityForOptions = null
                                                backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            elevation = ButtonDefaults.buttonElevation(
                                                defaultElevation = 0.dp,
                                                pressedElevation = 0.dp,
                                                hoveredElevation = 0.dp
                                            ),
                                            modifier = Modifier.weight(1f).padding(start = 4.dp).bouncePress()
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Hapus",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                "Hapus",
                                                fontSize = responsiveTextSize.small
                                            )
                                        }
                                    }
                                }
                            }

                            // Ikon visual jika sudah ditandai
                            if (isMarked) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Ditandai",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                    }
                }
                }
            }
            if (!showAktivitas && isShortLandscape) {
                // Beranda dua kolom: profil dan kalender di kiri, kotak fitur dan menu di kanan
                Row(
                    Modifier.widthIn(max = LEBAR_ISI_BERANDA).fillMaxWidth().align(Alignment.CenterHorizontally)
                        .padding(horizontal = responsivePadding.horizontal).weight(1f).navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LazyColumn(
                        state = activityListState,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(listGap),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) { listContent(3) }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxHeight().onSizeChanged { homeRightH = it.height },
                        verticalArrangement = Arrangement.spacedBy(listGap)
                    ) { listContent(4) }
                }
            } else if (showAktivitas && isShortLandscape) {
                // Lanskap: seluruh halaman Aktivitas bergulir bersama agar daftar tetap terlihat
                LazyColumn(
                    state = activityListState,
                    modifier = listWidthMod.weight(1f).navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(listGap)
                ) { listContent(1); listContent(2) }
            } else if (!showAktivitas) {
                LazyColumn(
                    state = activityListState,
                    modifier = listWidthMod
                        .weight(1f)
                        .navigationBarsPadding()
                        // Diukur sesudah bilah navigasi: hanya tinggi yang benar-benar bisa dipakai isi
                        .onSizeChanged { homeListH = it.height },
                    verticalArrangement = Arrangement.spacedBy(listGap)
                ) { listContent(0) }
            } else {
                // Bagian atas diam di tempat; hanya daftar kegiatan yang bergulir di bawah kotak Daftar Aktivitas.
                LazyColumn(
                    userScrollEnabled = false,
                    modifier = listWidthMod,
                    verticalArrangement = Arrangement.spacedBy(listGap)
                ) { listContent(1) }
                LazyColumn(
                    state = activityListState,
                    modifier = listWidthMod
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(top = listGap, bottom = 46.dp), // ruang "pena • gaya"
                    verticalArrangement = Arrangement.spacedBy(listGap)
                ) { listContent(2) }
            }
        }
    }


    Isolated { if (showSheet) {
        val isCompactScreen = configuration.screenHeightDp < 860 || configuration.screenWidthDp < 400
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        // Geser-tutup yang mengikuti jari (panel hanya digeser, tinggi tetap → tidak mantul)
        val menuDrag = rememberSheetDragController { showSheet = false }
        
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = Color.Transparent, // latar digambar oleh isi agar ikut tergeser
            scrimColor = Color.Black.copy(alpha = 0.6f * (1f - menuDrag.progress)),
            dragHandle = null, // Hide default handle to use custom one
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            sheetGesturesEnabled = false
        ) {
            // Tinggi panel minimal 75% layar; bila isi lebih panjang (HP kecil/huruf besar) panel ikut
            // meninggi sampai 95% agar semua tampil. Tanpa animasi ubah-ukuran (tidak memantul).
            Column(
                modifier = Modifier
                    .sheetDragContainer(menuDrag)
                    .onSizeChanged { if (it.height > 0) menuSheetHeightPx = it.height }
                    .background(
                        if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFBFBFC),
                        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    )
                    .navigationBarsPadding()
                    .heightIn(
                        min = configuration.screenHeightDp.dp * MENU_SHEET_MIN_FRACTION,
                        max = configuration.screenHeightDp.dp * MENU_SHEET_MAX_FRACTION
                    )
            ) {
                // Area pegangan di atas panel: geser ke bawah, panel ikut jari
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .sheetDragHandle(menuDrag)
                )

                val sheetScrollState = rememberScrollState()

                // Restore Launcher registered at the sheet level
                val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                    uri?.let {
                        scope.launch {
                            try {
                                val inputStream = context.contentResolver.openInputStream(it)
                                val reader = com.google.gson.stream.JsonReader(inputStream?.reader(Charsets.UTF_8))
                                reader.isLenient = true
                                val type = object : com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
                                val backupData: Map<String, Any> = gson.fromJson(reader, type)
                                
                                if (!backupData.containsKey("userProfile") || !backupData.containsKey("activities") || !backupData.containsKey("notes")) {
                                    throw IllegalArgumentException("Format backup tidak valid: missing required fields")
                                }
                                
                                val activities = backupData["activities"] as? List<*>
                                if (activities == null || activities.isEmpty()) {
                                    Logger.warning("No activities found in backup data", "PenagayaApp-UI")
                                } else {
                                    Logger.info("Found ${activities.size} activities in backup data", "PenagayaApp-UI")
                                }
                                
                                viewModel.restoreFromBackup(backupData)
                                withContext(Dispatchers.Main) {
                                    val activityCount = (backupData["activities"] as? List<*>)?.size ?: 0
                                    val noteCount = (backupData["notes"] as? List<*>)?.size ?: 0
                                    Toast.makeText(context, "Data berhasil direstore! ($activityCount aktivitas, $noteCount catatan, & seluruh isian/pengaturan)", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Logger.error("Restore failed", e, "PenagayaApp-UI")
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "File backup rusak atau tidak valid. Silakan gunakan file backup lain.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(sheetScrollState)
                ) {
                    // Bagian 1: Kalender & Penanggalan (Indonesia, Hijriah, Jawa)
                    CalendarInfoRow(isDarkTheme = isDarkTheme, onClick = { 
                        showCalendarDialog = true 
                        showSheet = false
                    })
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Bagian 2: Grid Menu Fitur (Baris 1: Info, Backup, Restore, Catatan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Info",
                            iconRes = R.drawable.icon_info,
                            contentDescription = "Information",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF0369A1).copy(alpha = 0.22f) else Color(0xFFE0F2FE),
                            containerBorder = if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.35f) else Color(0xFFBAE6FD),
                            onClick = {
                                showInfoDialog = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Backup",
                            iconRes = R.drawable.icon_backup,
                            contentDescription = "Backup Data",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFFB45309).copy(alpha = 0.22f) else Color(0xFFFEF3C7),
                            containerBorder = if (isDarkTheme) Color(0xFFFBBF24).copy(alpha = 0.35f) else Color(0xFFFDE68A),
                            onClick = {
                                if (backupFileUriString != null) {
                                    performBackup(Uri.parse(backupFileUriString), silent = false)
                                } else {
                                    openBackupFileLauncher.launch(arrayOf("text/plain", "application/json"))
                                }
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Restore",
                            iconRes = R.drawable.icon_restore,
                            contentDescription = "Restore Data",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF4338CA).copy(alpha = 0.22f) else Color(0xFFEEF2FF),
                            containerBorder = if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.35f) else Color(0xFFC7D2FE),
                            onClick = {
                                restoreLauncher.launch(arrayOf("text/plain", "application/json"))
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Catatan",
                            iconRes = R.drawable.icon_catatan,
                            contentDescription = "Catatan",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFFA16207).copy(alpha = 0.22f) else Color(0xFFFEF9C3),
                            containerBorder = if (isDarkTheme) Color(0xFFFACC15).copy(alpha = 0.35f) else Color(0xFFFEF08A),
                            onClick = {
                                showNotesScreen = true
                                showSheet = false
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(14.dp))

                    // Bagian 2: Grid Menu Fitur (Baris 2: ASN Digital, SSO Kemenag, e-PA, Pusaka)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "ASN Digital",
                            iconRes = R.drawable.logo_bkn,
                            contentDescription = "ASN Digital - BKN",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF1E3A8A).copy(alpha = 0.25f) else Color(0xFFEFF6FF),
                            containerBorder = if (isDarkTheme) Color(0xFF60A5FA).copy(alpha = 0.35f) else Color(0xFFBFDBFE),
                            onClick = {
                                showAsnDigitalScreen = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "SSO Kemenag",
                            iconRes = R.drawable.logo_sso_kemenag,
                            contentDescription = "SSO Kemenag",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.22f) else Color(0xFFE0F2FE),
                            containerBorder = if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.35f) else Color(0xFFBAE6FD),
                            onClick = {
                                showSsoKemenagScreen = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "e-PA",
                            iconRes = R.drawable.logo_epa,
                            contentDescription = "e-PA",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            isWideLogo = true,
                            containerBg = if (isDarkTheme) Color(0xFF065F46).copy(alpha = 0.25f) else Color(0xFFECFDF5),
                            containerBorder = if (isDarkTheme) Color(0xFF34D399).copy(alpha = 0.35f) else Color(0xFFA7F3D0),
                            onClick = {
                                showSimpenaisScreen = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Pusaka",
                            iconRes = R.drawable.logo_pusaka,
                            contentDescription = "Pusaka KEMENAG",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF115E59).copy(alpha = 0.22f) else Color(0xFFF0FDFA),
                            containerBorder = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF99F6E4),
                            onClick = {
                                showPusakaScreen = true
                                showSheet = false
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(14.dp))

                    // Bagian 2: Grid Menu Fitur (Baris 3: Bukti Dukung, Pi7 Image, Kamera GPS, Placeholder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Bukti Dukung",
                            iconRes = R.drawable.icon_bukti_dukung,
                            contentDescription = "Bukti Dukung",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF075985).copy(alpha = 0.22f) else Color(0xFFF0F9FF),
                            containerBorder = if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.35f) else Color(0xFFBAE6FD),
                            onClick = {
                                showBuktiDukungDialog = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Pi7 Image",
                            iconRes = R.drawable.ic_pi7_logo,
                            contentDescription = "Pi7 Image Tool",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF581C87).copy(alpha = 0.25f) else Color(0xFFF5F3FF),
                            containerBorder = if (isDarkTheme) Color(0xFFA855F7).copy(alpha = 0.35f) else Color(0xFFDDD6FE),
                            onClick = {
                                showPi7Screen = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Kamera GPS",
                            iconRes = R.drawable.ic_camera_3d,
                            contentDescription = "Kamera GPS",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF831843).copy(alpha = 0.25f) else Color(0xFFFDF2F8),
                            containerBorder = if (isDarkTheme) Color(0xFFF472B6).copy(alpha = 0.35f) else Color(0xFFFBCFE8),
                            onClick = {
                                showCameraScreen = true
                                showSheet = false
                            }
                        )
                        ModernFeatureGridItem(
                            modifier = Modifier.weight(1f),
                            title = "Pena AI",
                            iconRes = R.drawable.ic_pena_ai_3d,
                            contentDescription = "Pena AI",
                            isDarkTheme = isDarkTheme,
                            isCompactScreen = isCompactScreen,
                            containerBg = if (isDarkTheme) Color(0xFF134E4A).copy(alpha = 0.35f) else Color(0xFFF0FDFA),
                            containerBorder = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF99F6E4),
                            onClick = {
                                showPenaAiScreen = true
                                showSheet = false
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactScreen) 14.dp else 18.dp))

                    // Bagian 3: Donasi Secangkir Kopi (Sleek, Flat Card with faint warm cream tint)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .shadow(
                                elevation = if (isDarkTheme) 0.dp else 1.5.dp,
                                shape = RoundedCornerShape(18.dp),
                                ambientColor = Color.Black.copy(alpha = 0.03f),
                                spotColor = Color.Black.copy(alpha = 0.05f)
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("GoPay", "081332139015")
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Nomor GoPay 0813-3213-9015 disalin!", Toast.LENGTH_SHORT).show()
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDarkTheme) Color(0xFF1E222B) else Color(0xFFFFFDF8),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.7f) else Color(0xFFF1E9DA)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = if (isCompactScreen) 10.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isCompactScreen) 40.dp else 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isDarkTheme) Color(0xFF78350F).copy(alpha = 0.28f)
                                        else Color(0xFFFEF3C7)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isDarkTheme) Color(0xFFB45309).copy(alpha = 0.4f) else Color(0xFFFDE68A),
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "☕",
                                    fontSize = if (isCompactScreen) 21.sp else 24.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Ingin membelikan secangkir kopi?",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF475569)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AutoSizeText(
                                        text = "0813-3213-9015",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                        modifier = Modifier.weight(1f, fill = false),
                                        minScale = 0.6f
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF00AED6).copy(alpha = if (isDarkTheme) 0.25f else 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF00AED6).copy(alpha = if (isDarkTheme) 0.45f else 0.25f))
                                    ) {
                                        AutoSizeText(
                                            text = "GoPay",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0092B3),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.7f) else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF475569).copy(alpha = 0.5f) else Color(0xFFE2E8F0)),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Salin Nomor",
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isCompactScreen) 14.dp else 16.dp))
                }

                Spacer(modifier = Modifier.height(if (isCompactScreen) 8.dp else 14.dp))
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    } }
    }


    // Notes Screen - Shows when notes icon is clicked
    Isolated { if (showNotesScreen) {
        val notesSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        
        val notesDrag = rememberSheetDragController {
            showNotesScreen = false
            showSheet = true
        }
        ModalBottomSheet(
            onDismissRequest = { 
                showNotesScreen = false
                showSheet = true
            },
            sheetState = notesSheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = Color.Transparent, // latar digambar oleh isi agar ikut tergeser
            scrimColor = Color.Black.copy(alpha = 0.6f * (1f - notesDrag.progress)),
            dragHandle = null, // Custom handle provided below
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            sheetGesturesEnabled = false
        ) {
            // Tinggi panel 75% layar (sama dengan Menu); geser-tutup mengikuti jari (tidak memantul)
            Column(
                modifier = Modifier
                    .sheetDragContainer(notesDrag)
                    // Tinggi persis sama dengan panel Menu (termasuk area tombol navigasi)
                    .then(
                        if (menuSheetHeightPx > 0) Modifier.height(with(LocalDensity.current) { menuSheetHeightPx.toDp() })
                        else Modifier.fillMaxHeight(NOTES_SHEET_FRACTION)
                    )
                    .background(
                        if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF8F9FA),
                        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    )
                    .navigationBarsPadding()
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.40f) else Color(0xFF4F46E5).copy(alpha = 0.25f),
                                if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.15f) else Color(0xFF818CF8).copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    )
            ) {
                // Area pegangan di atas panel: geser ke bawah, panel ikut jari
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .sheetDragHandle(notesDrag)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    // Header with Circular Translucent Badge and Subtitle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        // Translucent Circular Gradient Badge for Back Button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .shadow(elevation = 3.dp, shape = CircleShape, spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.3f) else Color(0xFF4F46E5).copy(alpha = 0.2f))
                                .background(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.20f) else Color(0xFF4F46E5).copy(alpha = 0.10f),
                                            if (isDarkTheme) Color(0xFF1E293B) else Color.White
                                        )
                                    ),
                                    shape = CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.35f) else Color(0xFF4F46E5).copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable {
                                    showNotesScreen = false
                                    showSheet = true
                                }
                                .align(Alignment.CenterStart),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Kembali",
                                tint = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF1E293B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Prominent Tactile Pill Button: "+ Tambah Catatan Baru"
                    Surface(
                        onClick = {
                            selectedNote = null
                            noteTitle = ""
                            noteContent = ""
                            selectedIconName = "Note"
                            selectedColor = defaultNoteColor
                            showNoteDialog = true
                            showNotesScreen = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        shadowElevation = 8.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.horizontalGradient(
                                        if (isDarkTheme) {
                                            listOf(
                                                Color(0xFF4338CA),
                                                Color(0xFF4F46E5),
                                                Color(0xFF6366F1)
                                            )
                                        } else {
                                            listOf(
                                                Color(0xFF1E3A8A),
                                                Color(0xFF2563EB),
                                                Color(0xFF3B82F6)
                                            )
                                        }
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(50)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color.White.copy(alpha = 0.22f), shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Tambah Catatan Baru",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    letterSpacing = 0.3.sp
                                )
                            }
                        }
                    }
                
                // Notes List
                if (notes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDarkTheme) Color(0xFF2A2A2A) else Color(0xFFF5F5F5)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .padding(16.dp)
                                .pointerInput(noteIdForDeleteIcon) {
                                    detectTapGestures(
                                        onTap = {
                                            noteIdForDeleteIcon = null
                                        }
                                    )
                                }
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalItemSpacing = 8.dp
                            ) {
                                items(notes) { note ->
                                    NoteCard(
                                        note = note,
                                        isDarkTheme = isDarkTheme,
                                        onEdit = {
                                            selectedNote = note
                                            noteTitle = note.title
                                            noteContent = note.content
                                            selectedIconName = note.iconName
                                            selectedColor = note.color
                                            showNoteDialog = true
                                            showNotesScreen = false
                                        },
                                        onDelete = {
                                            viewModel.deleteNote(note)
                                            backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                                        },
                                        showDeleteIcon = noteIdForDeleteIcon == note.id,
                                        onShowDeleteIcon = { noteIdForDeleteIcon = note.id },
                                        onHideDeleteIcon = { noteIdForDeleteIcon = null },
                                        onFavorite = { viewModel.toggleNoteFavorite(note) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Creative & Alive Empty State
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // 3D Layered Notes Illustration
                            Box(
                                modifier = Modifier.size(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // Ambient glow backdrop
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .background(
                                            brush = Brush.radialGradient(
                                                listOf(
                                                    if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.25f) else Color(0xFF3B82F6).copy(alpha = 0.15f),
                                                    if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.08f) else Color(0xFF60A5FA).copy(alpha = 0.05f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                )

                                // Decorative floating page (offset, rotated)
                                Box(
                                    modifier = Modifier
                                        .size(76.dp, 92.dp)
                                        .offset(x = 16.dp, y = (-10).dp)
                                        .rotate(14f)
                                        .shadow(6.dp, shape = RoundedCornerShape(14.dp), spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.25f) else Color(0xFF3B82F6).copy(alpha = 0.2f))
                                        .background(
                                            color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFEEF2FF),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.35f) else Color(0xFF818CF8).copy(alpha = 0.35f),
                                            RoundedCornerShape(14.dp)
                                        )
                                )

                                // Main Notebook card
                                Box(
                                    modifier = Modifier
                                        .size(84.dp, 102.dp)
                                        .shadow(12.dp, shape = RoundedCornerShape(16.dp), spotColor = if (isDarkTheme) Color(0xFF4F46E5).copy(alpha = 0.35f) else Color(0xFF2563EB).copy(alpha = 0.25f))
                                        .background(
                                            brush = Brush.linearGradient(
                                                if (isDarkTheme) {
                                                    listOf(Color(0xFF1E1B4B), Color(0xFF312E81))
                                                } else {
                                                    listOf(Color(0xFFE0E7FF), Color(0xFFC7D2FE))
                                                }
                                            ),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .border(
                                            1.5.dp,
                                            if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.5f) else Color(0xFF6366F1).copy(alpha = 0.4f),
                                            RoundedCornerShape(16.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        // Gold ribbon accent
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp, 7.dp)
                                                .background(
                                                    Brush.horizontalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))),
                                                    RoundedCornerShape(3.dp)
                                                )
                                        )
                                        // Ruled note lines
                                        Box(
                                            modifier = Modifier
                                                .width(42.dp)
                                                .height(4.dp)
                                                .background((if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5)).copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(32.dp)
                                                .height(4.dp)
                                                .background((if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5)).copy(alpha = 0.3f), RoundedCornerShape(2.dp))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(4.dp)
                                                .background((if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5)).copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                                        )
                                    }
                                }

                                // Floating Pencil / Edit badge
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .offset(x = (-34).dp, y = 24.dp)
                                        .rotate(-18f)
                                        .shadow(8.dp, shape = CircleShape, spotColor = if (isDarkTheme) Color(0xFF4F46E5).copy(alpha = 0.3f) else Color(0xFF2563EB).copy(alpha = 0.25f))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(0xFFFDE68A),
                                                    Color(0xFFF59E0B)
                                                )
                                            ),
                                            CircleShape
                                        )
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color(0xFF78350F),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Friendly Micro-Copy
                            Text(
                                text = "Belum ada catatan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Buat catatan baru untuk mendokumentasikan kegiatan Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    } }
    }
    
    // Note Full Screen Interface
    Isolated { if (showNoteDialog) {
        NoteFullScreenInterface(
            note = selectedNote,
            userProfile = userProfile,
            isDarkTheme = isDarkTheme,
            onDismiss = { 
                showNoteDialog = false
                pendingSharedNoteText = null
                showNotesScreen = true
            },
            onShowSheet = { showSheet = true },
            onSave = { title, content, iconName, color, alignment, textSize ->
                selectedNote?.let { note ->
                    viewModel.updateNote(
                        note.copy(
                            title = title,
                            content = content,
                            iconName = iconName,
                            color = color,
                            alignment = alignment,
                            textSize = textSize
                        ),
                        alignment,
                        textSize
                    )
                } ?: run {
                    viewModel.addNote(title, content, iconName, color, alignment, textSize)
                }
                backupFileUriString?.let { performBackup(Uri.parse(it), silent = true) }
                showNoteDialog = false
                pendingSharedNoteText = null
                showNotesScreen = true
            },
            textSize = noteTextSize,
            onTextSizeChange = { noteTextSize = it },
            initialSharedText = pendingSharedNoteText
        )
    } }
    

    
    // Error Dialog
    var mergeErrorMessage by remember { mutableStateOf<String?>(null) }
    Isolated { if (mergeErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { mergeErrorMessage = null },
            title = { Text("Gagal Menggabungkan PDF") },
            text = { Text(mergeErrorMessage ?: "Terjadi kesalahan yang tidak diketahui") },
            confirmButton = {
                TextButton(onClick = { mergeErrorMessage = null }) {
                    Text("OK")
                }
            }
        )
    } }
    
    
    Isolated { if (showBuktiDukungDialog) {
        BuktiDukungDialog(
            userProfile = userProfile,
            isDarkTheme = isDarkTheme,
            imageUri = buktiDukungImageUri,
            onDismiss = { showBuktiDukungDialog = false },
            onImagePick = { buktiDukungImagePickerLauncher.launch("image/*") },
            onExport = { formData ->
                buktiDukungFormData = formData
                
                // Determine filename for later use
                val tanggalFromForm = formData["tanggal"] ?: ""
                val fileName = try {
                    if (tanggalFromForm.isNotEmpty()) {
                        // Parse tanggal dari format "dd MMMM yyyy" (contoh: "15 Januari 2024")
                        var date: Date? = null
                        // Coba dengan Locale default terlebih dahulu
                        try {
                            val inputFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
                            date = inputFormat.parse(tanggalFromForm)
                        } catch (e: Exception) {
                            // Fallback ke Locale Indonesia jika default gagal
                            try {
                                val inputFormat = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
                                date = inputFormat.parse(tanggalFromForm)
                            } catch (e2: Exception) {
                                // Jika masih gagal, date tetap null
                            }
                        }
                        if (date != null) {
                            // Format ke "ddMMyyyy" untuk nama file (contoh: 11 November 2025 -> 11112025)
                            val outputFormat = SimpleDateFormat("ddMMyyyy", Locale.getDefault())
                            "Bukti_Dukung_${outputFormat.format(date)}.pdf"
                        } else {
                            // Fallback ke tanggal saat ini jika parsing gagal
                            "Bukti_Dukung_${SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())}.pdf"
                        }
                    } else {
                        // Fallback ke tanggal saat ini jika tanggal kosong
                        "Bukti_Dukung_${SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())}.pdf"
                    }
                } catch (e: Exception) {
                    // Fallback ke tanggal saat ini jika terjadi error
                    "Bukti_Dukung_${SimpleDateFormat("ddMMyyyy", Locale.getDefault()).format(Date())}.pdf"
                }
                
                // Generate temp file and show preview
                scope.launch(Dispatchers.IO) {
                    try {
                        val tempFile = File.createTempFile("preview_bukti_dukung", ".pdf", context.cacheDir)
                        val profile = viewModel.userProfile.value
                        
                        val atasanSignatureFile = if (includeAtasanSignature) java.io.File(context.filesDir, "signature_atasan.png") else null
                        val pegawaiSignatureFile = if (includePegawaiSignature) java.io.File(context.filesDir, "signature_pegawai.png") else null

                        BuktiDukungExporter.createBuktiDukungPdfToStream(
                            context = context,
                            title = formData["title"] ?: "BUKTI DUKUNG (EVIDEN)",
                            subtitle = formData["subtitle"] ?: "",
                            nama = formData["nama"] ?: "",
                            nip = formData["nip"] ?: "",
                            jenjangJabatan = formData["jenjangJabatan"] ?: "",
                            pangkatGolongan = formData["pangkatGolongan"] ?: "",
                            kelompokBinaan = formData["kelompokBinaan"] ?: "",
                            alamat = formData["alamat"] ?: "",
                            hariTanggal = formData["hariTanggal"] ?: "",
                            waktu = formData["waktu"] ?: "",
                            materi = formData["materi"] ?: "",
                            keterangan = formData["keterangan"] ?: "",
                            kepalaKuaName = profile?.pejabatKuaName ?: "",
                            kepalaKuaNip = profile?.pejabatKuaNip ?: "",
                            penyuluhName = profile?.penyuluhName ?: "",
                            penyuluhNip = profile?.penyuluhNip ?: "",
                            lokasi = profile?.lokasi ?: "",
                            tanggal = formData["tanggal"] ?: "",
                            imageUri = buktiDukungImageUri,
                            atasanSignatureFile = atasanSignatureFile,
                            pegawaiSignatureFile = pegawaiSignatureFile,
                            outputStream = tempFile.outputStream()
                        )
                        
                        withContext(Dispatchers.Main) {
                            previewPdfFile = tempFile
                            tempPdfFileForExport = tempFile
                            onPreviewSave = {
                                exportBuktiDukungLauncher.launch(fileName)
                            }
                            showPdfPreview = true
                            showBuktiDukungDialog = false
                        }
                    } catch (e: Exception) {
                        Logger.error("Failed to generate bukti dukung preview", e, "PenagayaApp-UI")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Gagal memuat preview: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            context = context,
            includeAtasanSignature = includeAtasanSignature,
            includePegawaiSignature = includePegawaiSignature,
            onIncludeAtasanSignatureChange = { 
                includeAtasanSignature = it
                sharedPreferences.edit().putBoolean("include_atasan_signature", it).apply()
            },
            onIncludePegawaiSignatureChange = { 
                includePegawaiSignature = it
                sharedPreferences.edit().putBoolean("include_pegawai_signature", it).apply()
            },
            onManageSignature = { target ->
                signatureTarget = target
            }
        )
    } }

    // PDF Merge Dialog
    Isolated { if (showPdfMergeDialog) {
        PdfMergeDialog(
            isDarkTheme = isDarkTheme,
            selectedPdfUris = selectedPdfUris,
            onDismiss = { 
                showPdfMergeDialog = false
                selectedPdfUris = emptyList()
            },
            onSelectPdfs = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
            onProcess = {
                if (selectedPdfUris.isEmpty()) {
                    Toast.makeText(context, "Pilih file PDF terlebih dahulu", Toast.LENGTH_SHORT).show()
                    return@PdfMergeDialog
                }
                
                // Generate temp file and show preview
                scope.launch(Dispatchers.IO) {
                    try {
                        val tempFile = File.createTempFile("preview_merge", ".pdf", context.cacheDir)
                        val failedFiles = PdfMergeUtil.mergePdfs(context, selectedPdfUris, tempFile.outputStream(), compress = true)
                        
                        withContext(Dispatchers.Main) {
                            if (failedFiles.isNotEmpty()) {
                                mergeErrorMessage = "Beberapa file gagal diproses:\n${failedFiles.joinToString("\n")}"
                            } else {
                                previewPdfFile = tempFile
                                tempPdfFileForExport = tempFile
                                onPreviewSave = {
                                    val fileName = "PDF_Gabungan_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.pdf"
                                    savePdfLauncher.launch(fileName)
                                }
                                showPdfPreview = true
                                // Dismiss merge dialog as we move to preview
                                showPdfMergeDialog = false
                            }
                        }
                    } catch (e: Exception) {
                        Logger.error("Failed to generate merge preview", e, "PenagayaApp-UI")
                        withContext(Dispatchers.Main) {
                            mergeErrorMessage = "Gagal memuat preview:\n${e.message}\n\nStack Trace:\n${e.stackTraceToString().take(500)}"
                        }
                    }
                }
            },
            context = context
        )
    } }




    Isolated { if (showPdfPreview && previewPdfFile != null) {
        PdfPreviewDialog(
            pdfFile = previewPdfFile!!,
            isDarkTheme = isDarkTheme,
            onDismiss = {
                showPdfPreview = false
                showSheet = true
            },
            onSave = {
                onPreviewSave()
                showPdfPreview = false
                showSheet = true
            }
        )
    } }
    Isolated { if (showSimpenaisScreen) { LayarPortal(isDarkTheme) {
        SimpenaisWebScreen(
            isDarkTheme = isDarkTheme,
            onNavigateBack = { 
                showSimpenaisScreen = false 
                showSheet = true
            }
        )
    } } }
    Isolated { if (showPenaAiScreen) {
        PenaAiScreen(
            isDarkTheme = isDarkTheme,
            onNavigateBack = {
                showPenaAiScreen = false
                showSheet = true
            },
            onSaveAsNote = { text ->
                // Buka editor catatan baru berisi jawaban (judul & isi dipisah otomatis)
                showPenaAiScreen = false
                pendingSharedNoteText = text
                selectedNote = null
                showNoteDialog = true
            }
        )
    } }
    Isolated { if (showPi7Screen) { LayarPortal(isDarkTheme) {
        Pi7WebScreen(
            isDarkTheme = isDarkTheme,
            onNavigateBack = { 
                showPi7Screen = false 
                showSheet = true
            }
        )
    } } }
    Isolated { if (showPusakaScreen) { LayarPortal(isDarkTheme) {
        PusakaWebScreen(
            isDarkTheme = isDarkTheme,
            onNavigateBack = { 
                showPusakaScreen = false 
                showSheet = true
            }
        )
    } } }
    Isolated { if (showAsnDigitalScreen) { LayarPortal(isDarkTheme) {
        AsnDigitalWebScreen(
            isDarkTheme = isDarkTheme,
            onNavigateBack = { 
                showAsnDigitalScreen = false 
                showSheet = true
            }
        )
    } } }
    Isolated { if (showSsoKemenagScreen) { LayarPortal(isDarkTheme) {
        SsoKemenagWebScreen(
            isDarkTheme = isDarkTheme,
            onNavigateBack = { 
                showSsoKemenagScreen = false 
                showSheet = true
            }
        )
    } } }
    Isolated { if (showCameraScreen) {
        WatermarkCameraScreen(
            onImageCaptured = { uri ->
                // Stay on screen to allow multiple shots
                // Toast is already shown in WatermarkCameraScreen
            },
            onNavigateBack = { 
                showCameraScreen = false 
                showSheet = true
            },
            profileImageUri = profileImageUri
        )
    } }
}

/**
 * Bagian layar yang dibaca di dalam [content] dihitung ulang sendiri. Membuka panel layanan atau dialog tidak lagi
 * menghitung ulang seluruh beranda (fungsi MainScreen sangat besar, sehingga di HP kelas menengah terasa lag).
 */
@Composable
private fun Isolated(content: @Composable () -> Unit) = content()

@Composable
private fun ModernFeatureGridItem(
    modifier: Modifier = Modifier,
    title: String,
    iconRes: Int,
    contentDescription: String,
    isDarkTheme: Boolean,
    isCompactScreen: Boolean,
    containerBg: Color,
    containerBorder: Color,
    isWideLogo: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val squircleSize = if (isCompactScreen) 54.dp else 58.dp
        val squircleShape = RoundedCornerShape(18.dp)

        Box(
            modifier = Modifier
                .size(squircleSize)
                .bouncePress()
                .shadow(
                    elevation = if (isDarkTheme) 0.dp else 1.5.dp,
                    shape = squircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.04f),
                    spotColor = Color.Black.copy(alpha = 0.06f)
                )
                .clip(squircleShape)
                .background(containerBg)
                .border(
                    width = 1.dp,
                    color = containerBorder,
                    shape = squircleShape
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            if (isWideLogo) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .height(if (isCompactScreen) 20.dp else 22.dp)
                        .width(if (isCompactScreen) 44.dp else 48.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(if (isCompactScreen) 27.dp else 30.dp),
                    colorFilter = null,
                    contentScale = ContentScale.Fit
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Label mengecil otomatis agar tidak terpotong ("ASN Digi…") saat huruf HP diperbesar
        AutoSizeText(
            text = title,
            fontSize = if (isCompactScreen) 10.5.sp else 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF334155),
            textAlign = TextAlign.Center,
            minScale = 0.55f,
            annotated = if (title.contains("Pena AI")) penaAiText(title, isDarkTheme) else null
        )
    }
}

@Composable
private fun CalendarInfoRow(isDarkTheme: Boolean, horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp, onClick: () -> Unit) {
    val date = remember { com.penagaya.util.CalendarUtils.todayLocalDate() }
    val idLocale = remember { java.util.Locale("id", "ID") }
    val dayName = remember(date) { date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE", idLocale)) }
    val masehiDate = remember(date) { date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)) }
    val hijri = remember(date, CalendarUtils.dataVersion.intValue) { CalendarUtils.formatHijriDate(date) }
    val jawaPasaran = remember(date) { CalendarUtils.javanesePasaran(date) }

    val cardBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val borderColor = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFE2E8F0)
    val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val subtitleColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .bouncePress()
            .shadow(
                elevation = if (isDarkTheme) 0.dp else 2.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = 0.03f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        color = cardBg,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header bar
            var lebarKartu by remember { mutableIntStateOf(0) }
            val kartuSempit = with(LocalDensity.current) { if (lebarKartu > 0) lebarKartu.toDp().value / fontScale.coerceAtLeast(1f) < 285f else effectiveWidthDp() < 330f }
            Row(
                modifier = Modifier.fillMaxWidth().onSizeChanged { lebarKartu = it.width },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(accentColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    AutoSizeText(
                        text = "Kalender & Penanggalan",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        minScale = 0.65f
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AutoSizeText(
                        text = if (kartuSempit) "Buka" else "Buka Kalender",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 Column Grid with rounded cards & subtle pastel tints
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Kolom 1: Masehi (Pastel Sky)
                CalendarInfoColumn(
                    modifier = Modifier.weight(1f),
                    badgeText = "Masehi",
                    badgeColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                    primaryText = dayName,
                    secondaryText = masehiDate,
                    bgColor = if (isDarkTheme) Color(0xFF0C2438).copy(alpha = 0.65f) else Color(0xFFF0F9FF),
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    borderColor = if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.45f) else Color(0xFFBAE6FD)
                )

                // Kolom 2: Hijriah (Pastel Mint)
                val hijriMonth = hijri.substringBeforeLast(" ", hijri)
                val hijriYear = hijri.substringAfterLast(" ", "").let { if (it.isNotBlank()) "$it H" else "" }
                CalendarInfoColumn(
                    modifier = Modifier.weight(1f),
                    badgeText = "Hijriah",
                    badgeColor = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669),
                    primaryText = hijriMonth,
                    secondaryText = hijriYear,
                    bgColor = if (isDarkTheme) Color(0xFF0B2E24).copy(alpha = 0.65f) else Color(0xFFF0FDF4),
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    borderColor = if (isDarkTheme) Color(0xFF059669).copy(alpha = 0.45f) else Color(0xFFA7F3D0)
                )

                // Kolom 3: Jawa (Pastel Gold/Amber)
                CalendarInfoColumn(
                    modifier = Modifier.weight(1f),
                    badgeText = "Jawa",
                    badgeColor = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFD97706),
                    primaryText = jawaPasaran,
                    secondaryText = "$dayName $jawaPasaran",
                    bgColor = if (isDarkTheme) Color(0xFF2C220E).copy(alpha = 0.65f) else Color(0xFFFFFBEB),
                    titleColor = titleColor,
                    subtitleColor = subtitleColor,
                    borderColor = if (isDarkTheme) Color(0xFFD97706).copy(alpha = 0.45f) else Color(0xFFFDE68A)
                )
            }
        }
    }
}

@Composable
private fun CalendarInfoColumn(
    badgeText: String,
    badgeColor: Color,
    primaryText: String,
    secondaryText: String,
    bgColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            AutoSizeText(
                text = primaryText,
                fontSize = if (primaryText.length > 12) 11.5.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                minScale = 0.55f
            )

            Spacer(modifier = Modifier.height(2.dp))

            AutoSizeText(
                text = secondaryText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = subtitleColor,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                minScale = 0.55f
            )
        }
    }
}

@Composable
private fun InfoFeatureItem(
    title: String,
    description: String,
    isDarkTheme: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    image: Int? = null,
    badge: String? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ikon vektor di kotak berwarna lembut: tajam di semua kerapatan layar, warnanya membedakan tiap fitur
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (isDarkTheme) 0.22f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    image != null -> androidx.compose.foundation.Image(
                        painter = painterResource(id = image), contentDescription = null, modifier = Modifier.size(24.dp),
                        colorFilter = null
                    )
                    icon != null -> Icon(icon, contentDescription = null, tint = if (isDarkTheme) accent.copy(alpha = 0.95f).compositeOver(Color.White.copy(alpha = 0.25f)) else accent, modifier = Modifier.size(21.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = penaAiText(title, isDarkTheme),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                    )
                )
                if (badge != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isDarkTheme) Color(0xFFB45309).copy(alpha = 0.25f) else Color(0xFFFEF3C7)
                    ) {
                        Text(
                            badge,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDarkTheme) Color(0xFFFCD34D) else Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDialog(
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    reminders: androidx.compose.runtime.snapshots.SnapshotStateMap<LocalDate, MutableList<String>>,
    onPersistReminders: () -> Unit,
    activities: List<Activity>
) {
    var current by remember { mutableStateOf(LocalDate.now()) }
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showAiSettingsDialog by remember { mutableStateOf(false) }
    var showAddNote by remember { mutableStateOf(false) }
    var selectedDateForNote by remember { mutableStateOf<LocalDate?>(null) }
    var noteText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    

    var showEditReminder by remember { mutableStateOf(false) }
    var editDate by remember { mutableStateOf<LocalDate?>(null) }
    var editIndex by remember { mutableStateOf<Int?>(null) }
    var editText by remember { mutableStateOf("") }
    var actionTarget by remember { mutableStateOf<Pair<LocalDate, Int>?>(null) }
    val ym = remember(current) { YearMonth.from(current) }
    val firstDay = ym.atDay(1)
    val daysInMonth = ym.lengthOfMonth()
    val startIndex = (firstDay.dayOfWeek.value % 7)

    val bg = if (isDarkTheme) MaterialTheme.colorScheme.background else Color(0xFFF7F6FA)
    val fg = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
    val textColor = fg
    val primaryColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)

    androidx.activity.compose.BackHandler {
        onDismiss()
    }

    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val calendarBgBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            listOf(Color(0xFF0F172A), Color(0xFF020617), Color(0xFF0F172A))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFFAF9F6), Color(0xFFF3F0E6), Color(0xFFFAF9F6))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(calendarBgBrush)
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = {
                        if (totalDrag > 100) {
                            current = current.minusMonths(1)
                        } else if (totalDrag < -100) {
                            current = current.plusMonths(1)
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                    }
                )
            }
    ) {
    Scaffold(
        modifier = Modifier.align(Alignment.TopCenter).amanSamping().widthIn(max = LEBAR_ISI_HALAMAN),
        containerColor = Color.Transparent,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Sleek circular translucent Back button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color.Black.copy(alpha = 0.15f))
                        .background(if (isDarkTheme) Color(0x4D334155) else Color.White, CircleShape)
                        .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color(0xFFE2E8F0), CircleShape)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Kembali",
                        tint = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                // Teks di tengah dengan navigasi bulan (Translucent pill controls)
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sleek circular translucent Left Chevron
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .shadow(elevation = 5.dp, shape = CircleShape, spotColor = Color(0xFF006C50).copy(alpha = 0.2f))
                            .background(if (isDarkTheme) Color(0x4D1E293B) else Color.White, CircleShape)
                            .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color(0xFFE2E8F0), CircleShape)
                            .clip(CircleShape)
                            .clickable { current = current.minusMonths(1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowLeft,
                            contentDescription = "Bulan Sebelumnya",
                            tint = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF006C50),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    
                    // Nama bulan, tahun dan badge hijriah
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMonthYearPicker = true }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        AutoSizeText(
                            text = ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("id","ID")) + " " + ym.year,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                            letterSpacing = (-0.3).sp
                        )
                        Spacer(modifier = Modifier.height(2.5.dp))
                        val hijriHeader = CalendarUtils.formatHijriDate(current)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDarkTheme) Color(0x33F59E0B) else Color(0xFFFEF3C7),
                            border = BorderStroke(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.5f))
                        ) {
                            AutoSizeText(
                                text = "🌙 $hijriHeader",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color(0xFFFDE047) else Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                    
                    // Sleek circular translucent Right Chevron
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .shadow(elevation = 5.dp, shape = CircleShape, spotColor = Color(0xFF006C50).copy(alpha = 0.2f))
                            .background(if (isDarkTheme) Color(0x4D1E293B) else Color.White, CircleShape)
                            .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color(0xFFE2E8F0), CircleShape)
                            .clip(CircleShape)
                            .clickable { current = current.plusMonths(1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowRight,
                            contentDescription = "Bulan Selanjutnya",
                            tint = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF006C50),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                
                // Sleek circular translucent Settings button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color.Black.copy(alpha = 0.15f))
                        .background(if (isDarkTheme) Color(0x4D334155) else Color.White, CircleShape)
                        .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color(0xFFE2E8F0), CircleShape)
                        .clip(CircleShape)
                        .clickable { showSettings = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Pengaturan",
                        tint = if (isDarkTheme) Color.White else Color(0xFF0F172A),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    , content = { innerPadding: androidx.compose.foundation.layout.PaddingValues ->
            if (showMonthYearPicker) {
                var tempYear by remember { mutableIntStateOf(current.year) }
                var tempMonth by remember { mutableIntStateOf(current.monthValue - 1) } // 0-based index
                var expandedYear by remember { mutableStateOf(false) }
                val yearOptions = (current.year - 10..current.year + 10).toList()

                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showMonthYearPicker = false },
                    text = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // Dropdown tahun
                            ExposedDropdownMenuBox(
                                expanded = expandedYear,
                                onExpandedChange = { expandedYear = !expandedYear },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            ) {
                                TextField(
                                    value = tempYear.toString(),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Tahun") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedYear) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                                    colors = ExposedDropdownMenuDefaults.textFieldColors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedYear,
                                    onDismissRequest = { expandedYear = false }
                                ) {
                                    yearOptions.forEach { yearVal ->
                                        DropdownMenuItem(
                                            text = { Text(yearVal.toString()) },
                                            onClick = {
                                                tempYear = yearVal
                                                expandedYear = false
                                            }
                                        )
                                    }
                                }
                            }
                            // Grid bulan
                            Column {
                                for (row in 0 until 4) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        for (col in 0 until 3) {
                                            val monthIdx = row * 3 + col
                                            if (monthIdx < 12) {
                                                val monthShort = java.text.DateFormatSymbols().shortMonths[monthIdx]
                                                Button(
                                                    onClick = { tempMonth = monthIdx },
                                                    modifier = Modifier
                                                        .padding(2.dp)
                                                        .height(32.dp)
                                                        .width(60.dp),
                                                    colors = if (isDarkTheme)
                                                        if (tempMonth == monthIdx)
                                                            ButtonDefaults.buttonColors(
                                                                containerColor = MaterialTheme.colorScheme.primary,
                                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                                            )
                                                        else
                                                            ButtonDefaults.buttonColors(
                                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                    else
                                                        if (tempMonth == monthIdx)
                                                            ButtonDefaults.buttonColors(
                                                                containerColor = Color(0xFF2B6787),
                                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                                            )
                                                        else
                                                            ButtonDefaults.buttonColors(
                                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                            ),
                                                    elevation = ButtonDefaults.buttonElevation(
                                                        defaultElevation = 0.dp,
                                                        pressedElevation = 0.dp,
                                                        hoveredElevation = 0.dp
                                                    ),
                                                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 0.dp)
                                                ) {
                                                    Text(
                                                        monthShort,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(60.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                current = LocalDate.of(tempYear, tempMonth + 1, 1)
                                showMonthYearPicker = false
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Terapkan")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showMonthYearPicker = false },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Batal")
                        }
                    }
                )
            }

            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Top
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Modern Floating Glassmorphic Calendar Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (isDarkTheme) 14.dp else 10.dp,
                            shape = RoundedCornerShape(26.dp),
                            spotColor = if (isDarkTheme) Color.Black.copy(alpha = 0.5f) else Color(0xFF006C50).copy(alpha = 0.08f),
                            ambientColor = Color.Black.copy(alpha = 0.03f)
                        ),
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.85f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    ) {
                        // Days of the week row ('Ahad' to 'Sabtu')
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDarkTheme) Color(0x330F172A) else Color(0x66F1F5F9),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 9.dp, horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Layar sempit / huruf besar: pakai nama hari singkat
                                val dayNames = if (effectiveWidthDp() < 400f)
                                    listOf("Ahad", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
                                else listOf("Ahad", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
                                dayNames.forEachIndexed { index, dayName ->
                                    val isSun = index == 0
                                    Text(
                                        text = dayName,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        color = if (isSun) {
                                            Color(0xFFEF4444)
                                        } else {
                                            if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSun) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = cappedSp(12f),
                                            letterSpacing = 0.2.sp
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Calendar Grid rows
                        val totalCells = startIndex + daysInMonth
                        val rows = (totalCells + 6) / 7
                        var day = 1

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            repeat(rows) { r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    repeat(7) { c ->
                                        val index = r * 7 + c
                                        if (index < startIndex || day > daysInMonth) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(68.dp)
                                                    .padding(2.dp)
                                            )
                                        } else {
                                            val currentDayNumber = day
                                            val cellDate = ym.atDay(currentDayNumber)
                                            val isSelected = cellDate == selectedDate
                                            val isSunday = cellDate.dayOfWeek == java.time.DayOfWeek.SUNDAY
                                            val pasaran = CalendarUtils.javanesePasaran(cellDate)
                                            val hijriDay = CalendarUtils.hijriDayOfMonth(cellDate)
                                            // Hari libur SKB 3 Menteri: libur nasional = merah (seperti Minggu), cuti bersama = oranye
                                            val holiday = com.penagaya.util.HolidayUtils.holidayFor(cellDate)
                                            val isRedDay = isSunday || holiday?.type == com.penagaya.util.HolidayUtils.Type.LIBUR_NASIONAL
                                            val isCutiBersama = !isRedDay && holiday?.type == com.penagaya.util.HolidayUtils.Type.CUTI_BERSAMA
                                            val hasReminder = reminders[cellDate]?.isNotEmpty() == true
                                            val hasActivity = remember(cellDate, activities) {
                                                activities.any { activity ->
                                                    val activityDate = java.time.Instant.ofEpochMilli(activity.date)
                                                        .atZone(java.time.ZoneId.systemDefault())
                                                        .toLocalDate()
                                                    activityDate == cellDate
                                                }
                                            }

                                            // Cell Box with tactile 3D effect
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(68.dp)
                                                    .padding(2.dp)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier
                                                                .shadow(
                                                                    elevation = 10.dp,
                                                                    shape = RoundedCornerShape(16.dp),
                                                                    spotColor = Color(0xFF10B981).copy(alpha = 0.65f),
                                                                    ambientColor = Color(0xFF059669).copy(alpha = 0.35f)
                                                                )
                                                                .background(
                                                                    brush = Brush.verticalGradient(
                                                                        colors = listOf(
                                                                            Color(0xFF10B981),
                                                                            Color(0xFF059669),
                                                                            Color(0xFF047857)
                                                                        )
                                                                    ),
                                                                    shape = RoundedCornerShape(16.dp)
                                                                )
                                                                .border(
                                                                    width = 1.2.dp,
                                                                    brush = Brush.verticalGradient(
                                                                        colors = listOf(
                                                                            Color(0xFFA7F3D0),
                                                                            Color(0xFF34D399).copy(alpha = 0.7f)
                                                                        )
                                                                    ),
                                                                    shape = RoundedCornerShape(16.dp)
                                                                )
                                                        } else if (isCutiBersama) {
                                                            Modifier
                                                                .background(
                                                                    color = if (isDarkTheme) Color(0x26F59E0B) else Color(0x1AF59E0B),
                                                                    shape = RoundedCornerShape(14.dp)
                                                                )
                                                                .border(
                                                                    width = 0.8.dp,
                                                                    color = if (isDarkTheme) Color(0x40F59E0B) else Color(0x33F59E0B),
                                                                    shape = RoundedCornerShape(14.dp)
                                                                )
                                                        } else if (isRedDay) {
                                                            // Tanpa bayangan: di atas latar transparan bayangannya tembus dan tampak seperti kotak putih
                                                            Modifier
                                                                .background(
                                                                    color = if (isDarkTheme) Color(0x22EF4444) else Color(0x14EF4444),
                                                                    shape = RoundedCornerShape(14.dp)
                                                                )
                                                                .border(
                                                                    width = 0.8.dp,
                                                                    color = if (isDarkTheme) Color(0x33EF4444) else Color(0x22EF4444),
                                                                    shape = RoundedCornerShape(14.dp)
                                                                )
                                                        } else {
                                                            Modifier.background(
                                                                color = Color.Transparent,
                                                                shape = RoundedCornerShape(14.dp)
                                                            )
                                                        }
                                                    )
                                                    .clip(RoundedCornerShape(if (isSelected) 16.dp else 14.dp))
                                                    .clickable {
                                                        selectedDate = cellDate
                                                        selectedDateForNote = cellDate
                                                        noteText = ""
                                                        showAddNote = true
                                                    }
                                                    .padding(horizontal = 2.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxHeight()
                                                ) {
                                                    // Masehi date number
                                                    Text(
                                                        text = currentDayNumber.toString(),
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            fontWeight = if (isSelected || isRedDay || isCutiBersama) FontWeight.ExtraBold else FontWeight.Bold,
                                                            fontSize = cappedSp(15f),
                                                            letterSpacing = (-0.2).sp
                                                        ),
                                                        color = when {
                                                            isSelected -> Color.White
                                                            isRedDay -> if (isDarkTheme) Color(0xFFF87171) else Color(0xFFEF4444)
                                                            isCutiBersama -> if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
                                                            else -> if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                                                        }
                                                    )

                                                    // Pasaran Jowo
                                                    Text(
                                                        text = pasaran,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = cappedSp(8.5f),
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                        ),
                                                        color = when {
                                                            isSelected -> Color(0xFFD1FAE5)
                                                            isRedDay -> if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                                            isCutiBersama -> if (isDarkTheme) Color(0xFFFCD34D) else Color(0xFFB45309)
                                                            else -> if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                        },
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Clip
                                                    )

                                                    // Hijri date number
                                                    Text(
                                                        text = hijriDay.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = cappedSp(8.5f),
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        color = when {
                                                            isSelected -> Color(0xFFFEF3C7)
                                                            else -> if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                                                        }
                                                    )

                                                    // Indicator micro-badges / glowing dots
                                                    Row(
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .padding(top = 2.dp)
                                                            .height(6.dp)
                                                    ) {
                                                        if (hasActivity) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.5.dp)
                                                                    .shadow(
                                                                        elevation = 4.dp,
                                                                        shape = CircleShape,
                                                                        spotColor = if (isSelected) Color.White else Color(0xFF10B981)
                                                                    )
                                                                    .background(
                                                                        if (isSelected) Color.White else (if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669)),
                                                                        CircleShape
                                                                    )
                                                            )
                                                        }
                                                        if (hasActivity && hasReminder) {
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                        }
                                                        if (hasReminder) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.5.dp)
                                                                    .shadow(
                                                                        elevation = 4.dp,
                                                                        shape = CircleShape,
                                                                        spotColor = if (isSelected) Color(0xFFBAE6FD) else Color(0xFF38BDF8)
                                                                    )
                                                                    .background(
                                                                        if (isSelected) Color(0xFFBAE6FD) else (if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)),
                                                                        CircleShape
                                                                    )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            day++
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))

                // Daftar Libur Nasional & Cuti Bersama (SKB 3 Menteri) bulan ini
                val monthHolidays = remember(ym, com.penagaya.util.HolidayUtils.dataVersion.intValue) {
                    com.penagaya.util.HolidayUtils.holidaysIn(ym)
                }
                if (monthHolidays.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color(0xFFFECACA)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFFEF4444), CircleShape)
                                )
                                Text(
                                    "Hari Libur Bulan Ini (SKB 3 Menteri)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                                )
                            }
                            monthHolidays.forEach { h ->
                                val isLibur = h.type == com.penagaya.util.HolidayUtils.Type.LIBUR_NASIONAL
                                val accent = if (isLibur) Color(0xFFEF4444) else Color(0xFFD97706)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = h.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM", java.util.Locale("id", "ID"))),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                        modifier = Modifier.width(78.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = h.name,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                                        )
                                        Text(
                                            text = h.type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Reminders list below calendar for current month (scrollable)
                val monthReminders = remember(reminders, ym) {
                    reminders
                        .filter { it.key.year == ym.year && it.key.month == ym.month }
                        .toSortedMap()
                }
                if (monthReminders.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = if (isDarkTheme) 10.dp else 6.dp,
                                shape = RoundedCornerShape(22.dp),
                                spotColor = if (isDarkTheme) Color.Black.copy(alpha = 0.4f) else Color(0xFF006C50).copy(alpha = 0.06f)
                            ),
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF38BDF8), CircleShape)
                                )
                                Text(
                                    "Pengingat Bulan Ini",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    ),
                                    color = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val reminderEntries = remember(monthReminders) {
                                monthReminders.flatMap { (date, items) ->
                                    items.mapIndexed { idx, item -> Triple(date, idx, item) }
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 240.dp),
                                contentPadding = PaddingValues(bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                var lastDate: LocalDate? = null
                                items(reminderEntries.size) { idx ->
                                    val (date, indexInDay, item) = reminderEntries[idx]
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (lastDate != date) {
                                            Text(
                                                CalendarUtils.formatIndonesianDate(date),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669),
                                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                            )
                                            lastDate = date
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isDarkTheme) Color(0x33334155) else Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .pointerInput(Unit) {
                                                    detectTapGestures(
                                                        onLongPress = {
                                                            actionTarget = date to indexInDay
                                                        },
                                                        onTap = {
                                                            actionTarget = null
                                                        }
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    item,
                                                    modifier = Modifier.weight(1f),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF334155)
                                                )
                                                if (actionTarget == date to indexInDay) {
                                                    Row {
                                                        IconButton(
                                                            onClick = {
                                                                editDate = date
                                                                editIndex = indexInDay
                                                                editText = item
                                                                showEditReminder = true
                                                            },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Edit,
                                                                contentDescription = null,
                                                                tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val list = reminders[date]
                                                                if (list != null && indexInDay in list.indices) {
                                                                    list.removeAt(indexInDay)
                                                                    if (list.isEmpty()) reminders.remove(date)
                                                                    onPersistReminders()
                                                                }
                                                            },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Delete,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.error,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        })
    }

    if (showEditReminder && editDate != null && editIndex != null) {
        val date = editDate!!
        val dialogBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
        val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        val bodyColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
        val primaryTeal = Color(0xFF0D9488)

        Dialog(
            onDismissRequest = { showEditReminder = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = dialogBg,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Icon Header
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(primaryTeal.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = primaryTeal,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Edit Pengingat",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = titleColor
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Date Pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = primaryTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = CalendarUtils.formatIndonesianDate(date),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = titleColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Outlined Text Field
                    OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        placeholder = {
                            Text(
                                "Tulis catatan atau pengingat agenda...",
                                fontSize = 13.sp,
                                color = bodyColor.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryTeal,
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFAFAFA),
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFAFAFA),
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor
                        )
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Action Buttons (Batal & Simpan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditReminder = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress(),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        ) {
                            Text(
                                "Batal",
                                color = bodyColor,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                editDate?.let { d ->
                                    editIndex?.let { i ->
                                        val list = reminders[d]
                                        if (list != null && i in list.indices) {
                                            list[i] = editText.ifBlank { list[i] }
                                            onPersistReminders()
                                        }
                                    }
                                }
                                showEditReminder = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = primaryTeal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Simpan",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        var tempOffset by remember { mutableIntStateOf(CalendarUtils.getHijriOffsetDays().toInt()) }
        val dialogBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
        val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        val bodyColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
        val primaryTeal = Color(0xFF0D9488)

        Dialog(
            onDismissRequest = { showSettings = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = dialogBg,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Icon Header
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(primaryTeal.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = primaryTeal,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Pengaturan Kalender",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = titleColor
                        ),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Penyesuaian Tanggal Hijriah",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = bodyColor,
                            fontSize = 12.5.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Stepper Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Koreksi Hari (Offset)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = bodyColor,
                                    fontWeight = FontWeight.Medium
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                // Tombol Minus
                                val canMinus = tempOffset > -2
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(
                                            if (canMinus) primaryTeal else (if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                            CircleShape
                                        )
                                        .clip(CircleShape)
                                        .clickable(enabled = canMinus) { tempOffset-- },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "–",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canMinus) Color.White else (if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8))
                                    )
                                }

                                // Status Tampilan Nilai
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    val offsetText = when {
                                        tempOffset > 0 -> "+$tempOffset Hari"
                                        tempOffset < 0 -> "$tempOffset Hari"
                                        else -> "0 Hari"
                                    }
                                    val statusDesc = when {
                                        tempOffset > 0 -> "Maju $tempOffset hari"
                                        tempOffset < 0 -> "Mundur ${-tempOffset} hari"
                                        else -> "Standar Kemenag RI"
                                    }
                                    val statusColor = when {
                                        tempOffset > 0 -> Color(0xFF059669)
                                        tempOffset < 0 -> Color(0xFFDC2626)
                                        else -> primaryTeal
                                    }

                                    Text(
                                        text = offsetText,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = statusColor
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = statusDesc,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = bodyColor,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.5.sp
                                        )
                                    )
                                }

                                // Tombol Plus
                                val canPlus = tempOffset < 2
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(
                                            if (canPlus) primaryTeal else (if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
                                            CircleShape
                                        )
                                        .clip(CircleShape)
                                        .clickable(enabled = canPlus) { tempOffset++ },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canPlus) Color.White else (if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8))
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Kotak Info Bantuan
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryTeal.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = primaryTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Gunakan fitur ini jika ada perbedaan 1-2 hari pada penanggalan Hijriah setempat.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Action Buttons (Batal & Simpan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSettings = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress(),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        ) {
                            Text(
                                "Batal",
                                color = bodyColor,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                CalendarUtils.setHijriOffsetDays(tempOffset.toLong())
                                scope.launch { CalendarPreferences.setHijriOffsetDays(context, tempOffset) }
                                showSettings = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = primaryTeal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Simpan",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddNote && selectedDateForNote != null) {
        val date = selectedDateForNote!!
        val dialogBg = if (isDarkTheme) Color(0xFF1E293B) else Color.White
        val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        val bodyColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
        val primaryTeal = Color(0xFF0D9488)

        Dialog(
            onDismissRequest = { showAddNote = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = dialogBg,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Icon Header
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(primaryTeal.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = null,
                            tint = primaryTeal,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Buat Pengingat",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = titleColor
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Date Pill
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF1F5F9),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = primaryTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = CalendarUtils.formatIndonesianDate(date),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = titleColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Outlined Text Field
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = {
                            Text(
                                "Tulis catatan atau pengingat agenda...",
                                fontSize = 13.sp,
                                color = bodyColor.copy(alpha = 0.6f)
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryTeal,
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFAFAFA),
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFFAFAFA),
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor
                        )
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Action Buttons (Batal & Simpan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddNote = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress(),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
                            )
                        ) {
                            Text(
                                "Batal",
                                color = bodyColor,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = {
                                val text = noteText.ifBlank { "Pengingat kegiatan" }
                                val list = reminders.getOrPut(date) { mutableListOf() }
                                list.add(text)
                                onPersistReminders()
                                showAddNote = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = primaryTeal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncePress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Simpan",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditActivityDialog(
    activity: Activity?,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    var activityName by remember { mutableStateOf(activity?.activityName ?: "") }
    var workDescription by remember { mutableStateOf(activity?.workDescription ?: "") }
    var selectedDate by remember { mutableStateOf(activity?.date ?: System.currentTimeMillis()) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
    var showDatePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val customDatePickerTypography = MaterialTheme.typography.copy(
        labelLarge = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    )
    
    // Menggunakan ResponsiveUtils untuk konsistensi
    val screenSize = ResponsiveUtils.getScreenSize()
    val responsiveTextSize = ResponsiveUtils.getResponsiveTextSize()
    val responsiveButtonSize = ResponsiveUtils.getResponsiveButtonSize()

    val textColor = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
    val primaryColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)

    val handleBackNavigation = {
        if (activityName.isNotBlank() && workDescription.isNotBlank()) {
            onSave(activityName, workDescription, selectedDate)
        }
        onDismiss()
    }

    androidx.activity.compose.BackHandler {
        handleBackNavigation()
    }

    if (showDatePicker) {
        ModernDatePickerDialog(
            initialDateMillis = selectedDate,
            isDarkTheme = isDarkTheme,
            onDateSelected = { millis ->
                selectedDate = millis
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    val backgroundBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF0B1120),
                Color(0xFF070B14)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFBFBFD),
                Color(0xFFF4F6F9),
                Color(0xFFEDF1F7)
            )
        )
    }

    val inputContainerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val inputBorderFocused = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val inputBorderUnfocused = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val inputShape = RoundedCornerShape(18.dp)

    val fieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedBorderColor = inputBorderFocused,
        unfocusedBorderColor = inputBorderUnfocused,
        focusedContainerColor = inputContainerColor,
        unfocusedContainerColor = inputContainerColor,
        disabledContainerColor = inputContainerColor,
        errorContainerColor = inputContainerColor,
        focusedLabelColor = inputBorderFocused,
        unfocusedLabelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
        focusedLeadingIconColor = inputBorderFocused,
        unfocusedLeadingIconColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        cursorColor = inputBorderFocused
    )

    val isFormValid = activityName.isNotBlank() && workDescription.isNotBlank()

    var isContentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isContentVisible = true
    }

    // Animasi entrance transparan dan bertingkat (staggered) yang ringan & intuitif
    val screenAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "screenAlpha"
    )

    val headerAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "headerAlpha"
    )

    // Animasi field kegiatan
    val activityFieldAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 300, delayMillis = 40, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "activityFieldAlpha"
    )
    val activityFieldOffsetY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 0f else 26f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "activityFieldOffsetY"
    )

    // Animasi field uraian tugas pekerjaan
    val workFieldAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 300, delayMillis = 100, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "workFieldAlpha"
    )
    val workFieldOffsetY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 0f else 26f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "workFieldOffsetY"
    )

    // Animasi tombol aksi (Pilih tanggal & Simpan)
    val actionsAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 300, delayMillis = 160, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "actionsAlpha"
    )
    val actionsOffsetY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isContentVisible) 0f else 26f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "actionsOffsetY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = screenAlpha }
        ) {
            Scaffold(
                modifier = Modifier.align(Alignment.TopCenter).amanSamping().widthIn(max = LEBAR_ISI_HALAMAN),
                containerColor = Color.Transparent,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .graphicsLayer {
                            alpha = headerAlpha
                            translationY = (1f - headerAlpha) * -12f
                        }
                ) {
                    // Back button circular surface
                    Surface(
                        onClick = { handleBackNavigation() },
                        shape = CircleShape,
                        color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(42.dp)
                            .align(Alignment.CenterStart)
                            .bouncePress()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Kembali",
                                tint = textColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.Top
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Activity Input Field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = activityFieldAlpha
                            translationY = activityFieldOffsetY
                        }
                        .shadow(
                            elevation = 4.dp,
                            shape = inputShape,
                            spotColor = Color(0xFF64748B).copy(alpha = 0.12f),
                            ambientColor = Color(0xFF64748B).copy(alpha = 0.06f)
                        )
                ) {
                    AutocompleteOutlinedTextField(
                        value = activityName,
                        onValueChange = { activityName = it },
                        label = { Text(stringResource(R.string.table_header_activity), fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                        placeholder = { Text("Masukkan nama kegiatan...", color = Color.Gray.copy(alpha = 0.6f), fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Assignment,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        historyFlow = FormHistoryPreferences.getActivityNameHistory(context),
                        onSaveHistory = { FormHistoryPreferences.saveActivityName(context, it) },
                        textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = 15.sp),
                        colors = fieldColors,
                        shape = inputShape,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                        modifier = Modifier.fillMaxWidth(),
                        isDarkTheme = isDarkTheme
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Work Description Input Field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = workFieldAlpha
                            translationY = workFieldOffsetY
                        }
                        .shadow(
                            elevation = 4.dp,
                            shape = inputShape,
                            spotColor = Color(0xFF64748B).copy(alpha = 0.12f),
                            ambientColor = Color(0xFF64748B).copy(alpha = 0.06f)
                        )
                ) {
                    AutocompleteOutlinedTextField(
                        value = workDescription,
                        onValueChange = { workDescription = it },
                        label = { Text(stringResource(R.string.table_header_work), fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                        placeholder = { Text("Masukkan uraian tugas/pekerjaan...", color = Color.Gray.copy(alpha = 0.6f), fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.BusinessCenter,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        historyFlow = FormHistoryPreferences.getWorkDescriptionHistory(context),
                        onSaveHistory = { FormHistoryPreferences.saveWorkDescription(context, it) },
                        textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = 15.sp),
                        colors = fieldColors,
                        shape = inputShape,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                        modifier = Modifier.fillMaxWidth(),
                        isDarkTheme = isDarkTheme
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = actionsAlpha
                            translationY = actionsOffsetY
                        },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Date Selector Pill Button
                    Button(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .bouncePress()
                            .shadow(
                                elevation = 3.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = Color.Black.copy(alpha = 0.12f),
                                ambientColor = Color.Black.copy(alpha = 0.06f)
                            ),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFF334E68),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Pilih Tanggal",
                                tint = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AutoSizeText(
                                text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(selectedDate)),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                    }

                    // Save Button with vibrant blue gradient and soft glowing shadow
                    Button(
                        onClick = {
                            if (isFormValid) {
                                onSave(activityName, workDescription, selectedDate)
                                onDismiss()
                            }
                        },
                        enabled = isFormValid,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .bouncePress(enabled = isFormValid)
                            .shadow(
                                elevation = if (isFormValid) 10.dp else 0.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = Color(0xFF0072FF).copy(alpha = 0.45f),
                                ambientColor = Color(0xFF00C6FF).copy(alpha = 0.25f)
                            ),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = PaddingValues()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (isFormValid) {
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF00C6FF),
                                                Color(0xFF0072FF)
                                            )
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                                                if (isDarkTheme) Color(0xFF1E293B) else Color(0xFF94A3B8)
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(50)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (isFormValid) Color.White else Color.White.copy(alpha = 0.7f),
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                // ── PEMBATAS ANTARA ATAS DAN TEMPLATE (GARIS BIRU) ──
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFCBD5E1),
                                    if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.5f) else Color(0xFF0284C7).copy(alpha = 0.45f),
                                    if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.8f) else Color(0xFFCBD5E1),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Section Template Harian (Area Template & Jadwal)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ActivityWorkTemplateSection(
                        isDarkTheme = isDarkTheme,
                        selectedDate = selectedDate,
                        activityName = activityName,
                        workDescription = workDescription,
                        onApplyTemplate = { act, work ->
                            activityName = act
                            workDescription = work
                        },
                        onUpdateWorkDescription = { updatedWork ->
                            workDescription = updatedWork
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
} 

// Generate consistent random color based on note ID
private fun getRandomColorForNote(noteId: Long, isDarkTheme: Boolean): Color {
    // Palet warna yang bagus untuk note cards
    val lightThemeColors = listOf(
        Color(0xFFE3F2FD), // Light Blue
        Color(0xFFF3E5F5), // Light Purple
        Color(0xFFE8F5E9), // Light Green
        Color(0xFFFFF3E0), // Light Orange
        Color(0xFFFCE4EC), // Light Pink
        Color(0xFFE0F2F1), // Light Teal
        Color(0xFFFFF9C4), // Light Yellow
        Color(0xFFEDE7F6), // Light Deep Purple
        Color(0xFFE1BEE7), // Light Purple 200
        Color(0xFFBBDEFB), // Light Blue 200
        Color(0xFFC8E6C9), // Light Green 200
        Color(0xFFFFE0B2), // Light Orange 200
    )
    
    val darkThemeColors = listOf(
        Color(0xFF1A237E), // Dark Blue
        Color(0xFF4A148C), // Dark Purple
        Color(0xFF1B5E20), // Dark Green
        Color(0xFFE65100), // Dark Orange
        Color(0xFF880E4F), // Dark Pink
        Color(0xFF004D40), // Dark Teal
        Color(0xFFF57F17), // Dark Yellow
        Color(0xFF311B92), // Dark Deep Purple
        Color(0xFF6A1B9A), // Dark Purple 800
        Color(0xFF0D47A1), // Dark Blue 900
        Color(0xFF1B5E20), // Dark Green 800
        Color(0xFFBF360C), // Dark Deep Orange
    )
    
    val colorPalette = if (isDarkTheme) darkThemeColors else lightThemeColors
    val index = (noteId % colorPalette.size).toInt()
    return colorPalette[index]
}

@Composable
fun NoteCard(
    note: Note,
    isDarkTheme: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showDeleteIcon: Boolean = false,
    onShowDeleteIcon: () -> Unit = {},
    onHideDeleteIcon: () -> Unit = {},
    onFavorite: (() -> Unit)? = null
) {
    val cardBackgroundColor = getRandomColorForNote(note.id, isDarkTheme)
    val textColor = readableTextFor(cardBackgroundColor)
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(note.id) {
                detectTapGestures(
                    onLongPress = {
                        onShowDeleteIcon()
                    },
                    onTap = {
                        if (showDeleteIcon) {
                            onHideDeleteIcon()
                        } else {
                            onEdit()
                        }
                    }
                )
            },
        colors = CardDefaults.cardColors(
            containerColor = cardBackgroundColor
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Extract color logic to be available for both title and content
                val defaultNoteColor = if (isDarkTheme) "#E0E3EB" else "#3F3A3C"
                val noteColor = if (note.color == "#3F3A3C" || note.color == "#E0E3EB") textColor else Color(android.graphics.Color.parseColor(note.color))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.title.isNotBlank()) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = noteColor,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (note.isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favorit",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(20.dp).padding(start = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (note.content.isNotBlank()) {
                    val contentTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.90f) else textColor.copy(alpha = 0.80f)
                    Text(
                        text = MarkdownUtils.parseMarkdown(note.content, contentTextColor),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = com.penagaya.ui.theme.AppFonts.reading),
                        color = contentTextColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Tidak ada teks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor.copy(alpha = 0.5f),
                        fontStyle = FontStyle.Italic
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = SimpleDateFormat("d MMMM", Locale("id", "ID")).format(Date(note.updatedAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.5f)
                )
            }
            if (showDeleteIcon) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(4.dp)
                        .background(Color.White.copy(alpha = 0.95f), shape = RoundedCornerShape(8.dp))
                ) {
                    IconButton(
                        onClick = {
                            onFavorite?.invoke()
                            onHideDeleteIcon()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (note.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (note.isFavorite) "Unfavorite" else "Favorite",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp)) // Increased space between icons
                    IconButton(
                        onClick = {
                            onDelete()
                            onHideDeleteIcon()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Note",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteFullScreenInterface(
    note: Note?,
    userProfile: UserProfile?,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onShowSheet: () -> Unit = {},
    onSave: (String, String, String, String, String, Float) -> Unit,
    textSize: Float,
    onTextSizeChange: (Float) -> Unit,
    initialSharedText: String? = null
) {
    // Set the default color based on the theme
    val defaultNoteColor = if (isDarkTheme) "#E0E3EB" else "#3F3A3C"
    val context = LocalContext.current
    var showFormattingOptions by rememberSaveable { mutableStateOf(false) }
    var showFab by rememberSaveable { mutableStateOf(false) }
    var showEditedText by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf(note?.title ?: "") }
    var content by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(note?.content ?: "")) }

    // ── Hasil AI: tempel sekali ketuk, judul & isi terpisah otomatis ──
    var awaitingAiResult by rememberSaveable { mutableStateOf(false) }
    var clipboardAtAsk by rememberSaveable { mutableStateOf(0) }
    var aiClipCandidate by remember { mutableStateOf<String?>(null) }
    var aiUndo by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Aplikasi AI pilihan pengguna (tersimpan) dan permintaan yang menunggu pilihan pertama
    var aiAppPackage by remember { mutableStateOf(com.penagaya.util.AiApps.current(context)?.id) }
    var showAiAppPicker by remember { mutableStateOf(false) }
    var pendingAiAsk by remember { mutableStateOf<Pair<String, NoteAiMode>?>(null) }
    // Sumber yang dikirim ke Gemini, untuk mencocokkan kutipan Arab saat hasilnya ditempel kembali
    var geminiSources by remember { mutableStateOf<com.penagaya.util.PenaAi.Prepared?>(null) }
    val readClipboard: () -> String? = {
        runCatching {
            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        }.getOrNull()
    }
    // Versi HTML papan klip (Gemini menyalin dengan format: nomor, poin, paragraf)
    val readClipboardHtml: () -> String? = {
        runCatching {
            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.htmlText
        }.getOrNull()
    }
    var aiClipHtml by remember { mutableStateOf<String?>(null) }
    // Pena AI di editor catatan: kunci API, pratinjau tulisan yang sedang mengalir, galat
    val penaKeysStored by com.penagaya.data.AiPreferences.getKeys(context).collectAsState(initial = null)
    // Pena AI terkunci sampai diizinkan Pengembang: selama terkunci, kunci API dianggap tidak ada
    val penaGateOpen by com.penagaya.util.PenaGate.unlocked(context)
    val penaKeys = if (penaGateOpen) penaKeysStored else penaKeysStored?.let { com.penagaya.util.PenaAi.Keys() }
    var showPenaLock by remember { mutableStateOf(false) }
    var showPenaKeySetup by remember { mutableStateOf(false) }
    var penaPreview by remember { mutableStateOf<String?>(null) }
    var penaError by remember { mutableStateOf<String?>(null) }
    var penaJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var penaStage by remember { mutableStateOf<String?>(null) }
    // Mesin Tanya AI di Catatan (diingat): "pena" bila kunci sudah ada, selain itu "gemini"
    var aiEngine by remember {
        mutableStateOf(
            context.getSharedPreferences("pena_ai", Context.MODE_PRIVATE).getString("note_engine", null) ?: "auto"
        )
    }
    LaunchedEffect(penaKeys) {
        if (aiEngine == "auto" && penaKeys != null) aiEngine = if (penaKeys?.any == true) "pena" else "gemini"
    }
    // Pilih aplikasi AI yang terpasang; pilihan disimpan dan dipakai terus sampai diganti
    if (showAiAppPicker) {
        val apps = remember { com.penagaya.util.AiApps.all(context) }
        val choose: (com.penagaya.util.AiApps.Ai) -> Unit = { ai ->
            com.penagaya.util.AiApps.save(context, ai.id)
            aiAppPackage = ai.id
            showAiAppPicker = false
            pendingAiAsk?.let { (input, mode) ->
                awaitingAiResult = true
                com.penagaya.util.AiHelper.askAiNote(context, input, mode, ai)
            }
            pendingAiAsk = null
        }
        AlertDialog(
            onDismissRequest = { showAiAppPicker = false; pendingAiAsk = null },
            title = {
                Text("Pilih aplikasi AI", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            },
            text = {
                AiAppGrid(apps, aiAppPackage, isDarkTheme, Modifier.verticalScroll(rememberScrollState())) { choose(it) }
            },
            confirmButton = { TextButton(onClick = { showAiAppPicker = false; pendingAiAsk = null }) { Text("Batal") } }
        )
    }
    if (showPenaLock) {
        PenaLockDialog(
            isDarkTheme = isDarkTheme,
            onDismiss = { showPenaLock = false },
            onUnlocked = {
                showPenaLock = false
                aiEngine = "pena"
                context.getSharedPreferences("pena_ai", Context.MODE_PRIVATE).edit().putString("note_engine", "pena").apply()
                // Sesudah dibuka, arahkan ke pengisian kunci API
                showPenaKeySetup = true
            }
        )
    }
    if (showPenaKeySetup) PenaKeySetupPage(isDarkTheme = isDarkTheme, onClose = { showPenaKeySetup = false })
    if (penaPreview != null || penaError != null) {
        PenaWritingDialog(
            isDarkTheme = isDarkTheme,
            stage = penaStage,
            preview = penaPreview.orEmpty(),
            error = penaError,
            onStop = { penaJob?.cancel(); penaPreview = null },
            onClose = { penaError = null }
        )
    }
    val applyAiText: (String) -> Unit = { original ->
        // Prompt yang ikut tersalin bersama jawaban (mis. dari Perplexity) dibuang
        val lastPrompt = com.penagaya.util.AiHelper.lastPrompt
            ?: context.getSharedPreferences("pena_ai", Context.MODE_PRIVATE).getString("last_ai_prompt", null)
        val raw = com.penagaya.util.AiApps.withoutPrompt(original, lastPrompt)
        val parsed = com.penagaya.util.AiTextParser.split(raw, if (raw == original) aiClipHtml else null)
        aiClipHtml = null
        aiUndo = title to content.text
        if (parsed.title.isNotBlank()) title = parsed.title
        val body = parsed.body.ifBlank { raw.trim() }
        content = TextFieldValue(body, selection = TextRange(0))
        aiClipCandidate = null
        awaitingAiResult = false
        clipboardAtAsk = original.hashCode()
    }
    // Hasil Gemini ditempel apa adanya: artikel dari Gemini sudah jadi, tidak diperiksa atau diberi tanda
    // Kembali dari Gemini: tawarkan tempel bila papan klip berisi teks hasil AI yang baru
    val noteLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(noteLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && awaitingAiResult) {
                // Android hanya mengizinkan membaca papan klip saat aplikasi sudah fokus
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    val clip = readClipboard()
                    val hash = clip?.hashCode() ?: 0
                    if (com.penagaya.util.AiTextParser.looksLikeAiResult(clip) && hash != clipboardAtAsk && hash != com.penagaya.util.AiHelper.copiedPromptHash) {
                        aiClipCandidate = clip
                        aiClipHtml = readClipboardHtml()
                    }
                }, 500)
            }
        }
        noteLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { noteLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Teks yang dibagikan dari aplikasi lain (Gemini, Chrome, WhatsApp) → langsung jadi catatan
    LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank() && note == null && title.isBlank() && content.text.isBlank()) {
            applyAiText(initialSharedText)
            aiUndo = null
        }
    }
    var selectedIconName by rememberSaveable { mutableStateOf(note?.iconName ?: "Note") }
    // Track if the user selected the default color (first palette color)
    var isDefaultColorSelected by rememberSaveable { mutableStateOf(note?.color == null || note?.color == "#3F3A3C" || note?.color == "#E0E3EB") }
    var selectedColor by rememberSaveable { mutableStateOf(note?.color ?: defaultNoteColor) }
    // Update selectedColor if theme changes and default color is selected
    LaunchedEffect(isDarkTheme, isDefaultColorSelected) {
        if (isDefaultColorSelected) {
            selectedColor = defaultNoteColor
        }
    }
    // Update colorPalette to include the default text color as the first option
    val colorPalette = listOf(
        defaultNoteColor, // Default text color for current theme
        "#2196F3", "#F44336", "#4CAF50", "#FFEB3B", "#FF9800", "#9C27B0", "#00BCD4", "#E91E63"
    )
    var sliderPosition by rememberSaveable { mutableStateOf(textSize) }
    // Tambahan untuk alignment catatan
    var selectedAlignment by remember {
        mutableStateOf(
            when (note?.alignment) {
                "Center" -> TextAlign.Center
                "End" -> TextAlign.End
                "Justify" -> TextAlign.Justify
                else -> TextAlign.Start
            }
        )
    }
    val exportNoteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val currentNote = Note(
                        id = note?.id ?: 0,
                        title = title,
                        content = MarkdownUtils.normalizeListFormatting(content.text),
                        iconName = selectedIconName,
                        color = selectedColor,
                        alignment = when (selectedAlignment) {
                            TextAlign.Center -> "Center"
                            TextAlign.End -> "End"
                            TextAlign.Justify -> "Justify"
                            else -> "Start"
                        },
                        textSize = textSize,
                        createdAt = note?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                        isFavorite = note?.isFavorite ?: false
                    )
                    com.penagaya.util.NoteExporter.createNotePdfToStream(currentNote, userProfile, outputStream)
                    Toast.makeText(context, "Catatan berhasil diekspor", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Gagal mengekspor catatan", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val alignmentOptions = listOf(
        TextAlign.Start to "Rata Kiri",
        TextAlign.Center to "Tengah",
        TextAlign.End to "Kanan",
        TextAlign.Justify to "Justify"
    )
    val color = Color(android.graphics.Color.parseColor(selectedColor))
    val textColor = if (isDarkTheme) Color.White else Color(0xFF3F3A3C)
    val dateFormat = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
    val editedText = note?.updatedAt?.let {
        "Edited  " + dateFormat.format(java.util.Date(it))
    } ?: ""


    val coroutineScope = rememberCoroutineScope()

    val handleBackNavigation = {
        val alignmentString = when (selectedAlignment) {
            TextAlign.Center -> "Center"
            TextAlign.End -> "End"
            TextAlign.Justify -> "Justify"
            else -> "Start"
        }

        val isNewNote = note == null
        val hasContent = title.isNotBlank() || content.text.isNotBlank()

        val normalizedContent = MarkdownUtils.normalizeListFormatting(content.text)
        if (isNewNote) {
            if (hasContent) {
                onSave(title, normalizedContent, selectedIconName, selectedColor, alignmentString, textSize)
            }
        } else { // Existing note
            note?.let { n ->
                val isChanged = title != n.title ||
                        normalizedContent != n.content ||
                        selectedColor != n.color ||
                        alignmentString != n.alignment
                if (isChanged) {
                    onSave(title, normalizedContent, selectedIconName, selectedColor, alignmentString, textSize)
                }
            }
        }
        onDismiss()
        onShowSheet()
    }

    Dialog(
        onDismissRequest = { handleBackNavigation() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val innerContext = LocalContext.current
        val screenBgGradient = if (isDarkTheme) {
            Brush.verticalGradient(
                listOf(Color(0xFF0F172A), Color(0xFF0B1120), Color(0xFF070B14))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFFFAF9F6), Color(0xFFF7F5F0), Color(0xFFF2EFE9))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBgGradient)
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { handleBackNavigation() },
                            shape = CircleShape,
                            color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.9f),
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ArrowBack,
                                    contentDescription = "Kembali",
                                    tint = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        var showAiMenu by remember { mutableStateOf(false) }

                        // Tanya AI Button with DropdownMenu
                        Box {
                            Surface(
                                onClick = { showAiMenu = true },
                                shape = RoundedCornerShape(50),
                                color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.92f),
                                shadowElevation = 2.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.35f) else Color(0xFF6366F1).copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Tanya AI",
                                        tint = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF4F46E5),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Tanya AI",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                                        fontSize = 12.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showAiMenu,
                                onDismissRequest = { showAiMenu = false },
                                offset = androidx.compose.ui.unit.DpOffset(0.dp, 6.dp),
                                shape = RoundedCornerShape(18.dp),
                                containerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                                tonalElevation = 0.dp,
                                shadowElevation = 10.dp,
                                border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                                modifier = Modifier.widthIn(min = 270.dp, max = 320.dp)
                            ) {
                                val handleAiAction = { mode: NoteAiMode ->
                                    showAiMenu = false
                                    val rawContent = content.text.trim()
                                    val rawTitle = title.trim()
                                    val inputPrompt = if (mode == NoteAiMode.RAPIKAN_TEKS) {
                                        if (rawContent.isNotBlank()) rawContent else rawTitle
                                    } else {
                                        if (rawContent.isNotBlank()) {
                                            if (rawTitle.isNotBlank() && !rawContent.contains(rawTitle, ignoreCase = true)) {
                                                "Judul/Topik: $rawTitle\n\n$rawContent"
                                            } else {
                                                rawContent
                                            }
                                        } else {
                                            rawTitle
                                        }
                                    }

                                    if (inputPrompt.isBlank()) {
                                        val message = if (mode == NoteAiMode.RAPIKAN_TEKS) {
                                            "Tempel teks web yang ingin dirapikan ke dalam catatan terlebih dahulu"
                                        } else {
                                            "Tulis judul atau topik materi terlebih dahulu"
                                        }
                                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                    } else {
                                        val key = penaKeys?.takeIf { it.any }
                                        if (aiEngine == "pena" && !penaGateOpen) {
                                            showPenaLock = true
                                        } else if (aiEngine == "pena" && key == null) {
                                            Toast.makeText(context, "Aktifkan Pena AI dulu: buka Pena AI di menu, lalu isi kunci API Gemini.", Toast.LENGTH_LONG).show()
                                        } else if (aiEngine == "pena" && key != null) {
                                            // Pena AI: langsung ditulis di sini, tanpa salin-tempel dari Gemini
                                            penaPreview = ""
                                            penaError = null
                                            penaJob = coroutineScope.launch {
                                                val sb = StringBuilder()
                                                try {
                                                    val P = com.penagaya.util.PenaAi
                                                    // Dalil dari mushaf & kitab mu'tabar (kecuali Rapikan Teks)
                                                    val H = com.penagaya.util.AiHelper
                                                    val plain = com.penagaya.util.PenaAi.Prepared("", listOf(inputPrompt), emptyList(), emptyList(), targetQaul = 0, mode = P.guessMode(inputPrompt))
                                                    val sources = if (mode == NoteAiMode.RAPIKAN_TEKS) plain
                                                    else runCatching { P.prepare(context, key, inputPrompt, "", noteLength(mode)) { penaStage = it } }
                                                        .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull() ?: plain
                                                    val prepared = sources.copy(mode = H.noteMode(sources.mode, mode))
                                                    // Satu perintah sistem sesuai jenis naskah (khutbah, kultum, artikel, …), bukan selalu artikel
                                                    val system = P.systemFor(prepared.mode, prepared.bahasa)
                                                    val prompt = H.noteTask(inputPrompt, mode) +
                                                        (if (prepared.isEmpty) "" else "\n\n" + prepared.contextBlock)
                                                    P.stream(context, key, listOf(com.penagaya.util.PenaAi.Message("user", prompt)), system = system,
                                                        onProvider = { pv -> penaStage = "Menulis naskah (${pv.label})…" })
                                                        .collect { part -> sb.append(part); penaPreview = sb.toString() }
                                                    if (sb.isNotBlank()) {
                                                        val (checked, p2) = P.verifyAndRevise(
                                                            context, key, listOf(com.penagaya.util.PenaAi.Message("user", prompt)), sb.toString(), prepared,
                                                            onStage = { penaStage = it }, onText = { penaPreview = it }, system = system
                                                        )
                                                        val final = P.finalize(checked, p2 ?: prepared)
                                                        P.loadVerses(context, final)
                                                        applyAiText(com.penagaya.util.PenaAi.withoutSources(com.penagaya.util.PenaAiSources.expand(final))); penaPreview = null
                                                    } else penaError = "Pena AI tidak memberi jawaban. Coba lagi."
                                                } catch (e: kotlinx.coroutines.CancellationException) {
                                                    penaPreview = null
                                                } catch (e: Exception) {
                                                    penaError = com.penagaya.util.PenaAi.friendlyError(e)
                                                } finally { penaJob = null; penaStage = null }
                                            }
                                        } else {
                                            clipboardAtAsk = readClipboard()?.hashCode() ?: 0
                                            aiClipCandidate = null
                                            // Aplikasi AI: kirim ke aplikasi AI pilihan pengguna (tersimpan); pertama kali, pilih dulu
                                            geminiSources = null
                                            val app = com.penagaya.util.AiApps.current(context)
                                            if (app == null) {
                                                pendingAiAsk = inputPrompt to mode
                                                showAiAppPicker = true
                                            } else {
                                                awaitingAiResult = true
                                                com.penagaya.util.AiHelper.askAiNote(context, inputPrompt, mode, app)
                                            }
                                        }
                                    }
                                }

                                // Pilih mesin AI: Gemini (aplikasi Gemini, salin-tempel) atau Pena AI (langsung di sini)
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).widthIn(min = 240.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("gemini" to "Aplikasi AI", "pena" to "Pena AI").forEach { (id, label) ->
                                        val penaLocked = id == "pena" && !penaGateOpen
                                        // Selama Pena AI terkunci, pilihan yang berlaku adalah Gemini
                                        val selected = if (id == "pena") aiEngine == "pena" && penaGateOpen
                                            else aiEngine == id || aiEngine == "auto" || (aiEngine == "pena" && !penaGateOpen)
                                        val accent = if (id == "pena") Color(0xFF06706C) else Color(0xFF4285F4)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) accent.copy(alpha = if (isDarkTheme) 0.28f else 0.12f) else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                // Efek sentuh dipotong mengikuti sudut kartu agar tidak keluar kotak
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else (if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)), RoundedCornerShape(14.dp))
                                                .clickable {
                                                    if (penaLocked) {
                                                        showAiMenu = false
                                                        showPenaLock = true
                                                    } else {
                                                        aiEngine = id
                                                        context.getSharedPreferences("pena_ai", Context.MODE_PRIVATE).edit().putString("note_engine", id).apply()
                                                    }
                                                }
                                        ) {
                                            // Ikon + label tepat di tengah kartu: jarak atas dan bawah sama
                                            Box(Modifier.fillMaxWidth().height(78.dp), contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                if (id == "pena") PenaLogo(Modifier.size(30.dp), bright = isDarkTheme)
                                                else AiAppIcon(com.penagaya.util.AiApps.byId(aiAppPackage), 30.dp, isDarkTheme)
                                                Spacer(Modifier.height(6.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (penaLocked) {
                                                        Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = penaRed(isDarkTheme), modifier = Modifier.size(12.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                    }
                                                    Text(penaAiText(label, isDarkTheme), fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) accent else (if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)),
                                                        style = androidx.compose.material3.LocalTextStyle.current.copy(
                                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                                                            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                                                                androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                                                                androidx.compose.ui.text.style.LineHeightStyle.Trim.Both
                                                            )
                                                        ))
                                                }
                                            }
                                            }
                                        }
                                    }
                                }

                                // Aplikasi AI tersimpan dan tombol menggantinya
                                if (!(aiEngine == "pena" && penaGateOpen)) {
                                    Row(
                                        Modifier.fillMaxWidth().clickable { showAiMenu = false; pendingAiAsk = null; showAiAppPicker = true }.padding(horizontal = 16.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            com.penagaya.util.AiApps.byId(aiAppPackage)?.let { ai -> "Aplikasi: " + ai.label + (if (com.penagaya.util.AiApps.isInstalled(context, ai)) "" else " (web)") } ?: "Aplikasi AI belum dipilih",
                                            fontSize = 12.sp, color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569), modifier = Modifier.weight(1f)
                                        )
                                        Text("Ganti aplikasi AI", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF4285F4))
                                    }
                                }

                                Text(
                                    text = "PILIHAN TANYA AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )

                                // Option 1: Pendek
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = "Pendek",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                            )
                                            Text(
                                                text = "Naskah singkat ~1 halaman (poin penting)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.18f) else Color(0xFFE0F2FE),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Description,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = { handleAiAction(NoteAiMode.PENDEK) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                )

                                // Option 2: Sedang
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = "Sedang",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                            )
                                            Text(
                                                text = "Naskah ulasan sedang & proporsional",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.18f) else Color(0xFFEEF2FF),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Article,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF4F46E5),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = { handleAiAction(NoteAiMode.SEDANG) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                )

                                // Option 3: Panjang
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = "Panjang",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                            )
                                            Text(
                                                text = "Kajian lengkap, mendalam & komprehensif",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDarkTheme) Color(0xFF8B5CF6).copy(alpha = 0.18f) else Color(0xFFF3E8FF),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.MenuBook,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFFA78BFA) else Color(0xFF7C3AED),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = { handleAiAction(NoteAiMode.PANJANG) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
                                )

                                // Option 4: Rapikan Teks
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = "Rapikan Teks",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669)
                                            )
                                            Text(
                                                text = "Bersihkan teks salinan web & buang iklan",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDarkTheme) Color(0xFF10B981).copy(alpha = 0.18f) else Color(0xFFECFDF5),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.AutoFixHigh,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = { handleAiAction(NoteAiMode.RAPIKAN_TEKS) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                )

                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
                                )

                                // Option 5: Tempel hasil AI dari papan klip (judul & isi dipisah otomatis)
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = "Tempel Hasil AI",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
                                            )
                                            Text(
                                                text = "Judul & isi dari teks salinan dipisah otomatis",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                fontSize = 11.5.sp,
                                                lineHeight = 15.sp
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.18f) else Color(0xFFEEF2FF),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.ContentPaste,
                                                    contentDescription = null,
                                                    tint = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        showAiMenu = false
                                        val clip = readClipboard()
                                        aiClipHtml = readClipboardHtml()
                                        if (clip.isNullOrBlank()) {
                                            Toast.makeText(context, "Papan klip kosong. Salin dulu jawaban dari Gemini.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            applyAiText(clip)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        // Share Note Button
                        Surface(
                            onClick = {
                                val context = innerContext
                                val tempFile = java.io.File(context.cacheDir, "${com.penagaya.util.NoteExporter.fileNameForTitle(title)}.pdf")
                                
                                val currentNote = Note(
                                    id = note?.id ?: 0,
                                    title = title,
                                    content = MarkdownUtils.normalizeListFormatting(content.text),
                                    iconName = selectedIconName,
                                    color = selectedColor,
                                    alignment = when (selectedAlignment) {
                                        TextAlign.Center -> "Center"
                                        TextAlign.End -> "End"
                                        TextAlign.Justify -> "Justify"
                                        else -> "Start"
                                    },
                                    textSize = textSize,
                                    createdAt = note?.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis(),
                                    isFavorite = note?.isFavorite ?: false
                                )

                                try {
                                    val outputStream = java.io.FileOutputStream(tempFile)
                                    com.penagaya.util.NoteExporter.createNotePdfToStream(currentNote, userProfile, outputStream)
                                    outputStream.close()

                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.provider",
                                        tempFile
                                    )

                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Catatan"))
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    Toast.makeText(context, "Gagal membagikan catatan", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = CircleShape,
                            color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.9f),
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Bagikan",
                                    tint = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Export Note Button
                        Surface(
                            onClick = {
                                // Nama file = judul catatan, agar mudah diingat & dicari
                                val fileName = "${com.penagaya.util.NoteExporter.fileNameForTitle(title)}.pdf"
                                exportNoteLauncher.launch(fileName)
                            },
                            shape = CircleShape,
                            color = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.9f),
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.SaveAlt,
                                    contentDescription = "Ekspor",
                                    tint = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Formatting & Settings Button
                        Surface(
                            onClick = { showFormattingOptions = !showFormattingOptions },
                            shape = CircleShape,
                            color = if (showFormattingOptions) MaterialTheme.colorScheme.primary else if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.9f),
                            shadowElevation = if (showFormattingOptions) 4.dp else 2.dp,
                            border = BorderStroke(
                                1.dp,
                                if (showFormattingOptions) MaterialTheme.colorScheme.primary else if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "Pengaturan Teks",
                                    tint = if (showFormattingOptions) Color.White else if (isDarkTheme) Color.White else Color(0xFF1E293B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                contentWindowInsets = WindowInsets.statusBars
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize()
                        .background(Color.Transparent),
                    verticalArrangement = Arrangement.Top
                ) {
                    // Banner hasil AI: tempel sekali ketuk / urungkan
                    val aiBannerText = when {
                        aiClipCandidate != null -> "Hasil AI siap ditempel. Judul & isi dipisah otomatis."
                        aiUndo != null -> "Hasil AI sudah ditempel."
                        else -> null
                    }
                    if (aiBannerText != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDarkTheme) Color(0xFF312E81).copy(alpha = 0.55f) else Color(0xFFEEF2FF),
                            border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.4f) else Color(0xFFC7D2FE)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome, contentDescription = null,
                                    tint = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    aiBannerText,
                                    fontSize = 12.5.sp,
                                    color = if (isDarkTheme) Color.White else Color(0xFF1E293B),
                                    modifier = Modifier.weight(1f)
                                )
                                if (aiClipCandidate != null) {
                                    TextButton(onClick = { aiClipCandidate?.let { applyAiText(it) } }) {
                                        Text("Tempel", fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { aiClipCandidate = null; awaitingAiResult = false }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    TextButton(onClick = {
                                        aiUndo?.let { (t, c) -> title = t; content = TextFieldValue(c) }
                                        aiUndo = null
                                    }) { Text("Urungkan") }
                                    IconButton(onClick = { aiUndo = null }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Formatting Selection Toolbar (when text is highlighted)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !content.selection.collapsed,
                        enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            shadowElevation = 6.dp,
                            color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val applyFormat = { startMarker: String, endMarker: String ->
                                    val start = content.selection.min
                                    val end = content.selection.max
                                    val selectedText = content.text.substring(start, end)
                                    val newText = content.text.replaceRange(start, end, "$startMarker$selectedText$endMarker")
                                    val newCursorPos = end + startMarker.length + endMarker.length
                                    content = TextFieldValue(
                                        text = newText,
                                        selection = TextRange(newCursorPos)
                                    )
                                }

                                IconButton(
                                    onClick = { applyFormat("**", "**") },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.FormatBold, contentDescription = "Bold", modifier = Modifier.size(20.dp), tint = if (isDarkTheme) Color.White else Color(0xFF1E293B))
                                }
                                IconButton(
                                    onClick = { applyFormat("_", "_") },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(20.dp), tint = if (isDarkTheme) Color.White else Color(0xFF1E293B))
                                }
                                IconButton(
                                    onClick = { applyFormat("<u>", "</u>") },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.FormatUnderlined, contentDescription = "Underline", modifier = Modifier.size(20.dp), tint = if (isDarkTheme) Color.White else Color(0xFF1E293B))
                                }
                                IconButton(
                                    onClick = { applyFormat("~~", "~~") },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.FormatStrikethrough, contentDescription = "Strikethrough", modifier = Modifier.size(20.dp), tint = if (isDarkTheme) Color.White else Color(0xFF1E293B))
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp)
                    ) {
                        // Judul besar
                        TextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = {
                                Text(
                                    "Judul",
                                    fontFamily = com.penagaya.ui.theme.AppFonts.reading,
                                    color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (textSize * 1.35f).sp,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 3
                                )
                            },
                            textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.reading,
                                color = color,
                                fontWeight = FontWeight.Bold,
                                fontSize = (textSize * 1.35f).sp,
                                textAlign = TextAlign.Start
                            ),
                            singleLine = false,
                            maxLines = 3,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                autoCorrect = false
                            )
                        )

                        // Tanggal & Jumlah Karakter Badges
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = dateFormat.format(java.util.Date(note?.updatedAt ?: System.currentTimeMillis())),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f),
                                border = BorderStroke(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${content.text.length} karakter",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Konten catatan
                        TextField(
                            value = content,
                            onValueChange = { newValue ->
                                val oldText = content.text
                                val newText = newValue.text
                                val cursor = newValue.selection.start
                                val insertedNewline = newText.length == oldText.length + 1 &&
                                        newValue.selection.collapsed && cursor > 0 &&
                                        newText.getOrNull(cursor - 1) == '\n'

                                val insertedSpace = newText.length == oldText.length + 1 &&
                                        newValue.selection.collapsed && cursor > 0 &&
                                        newText.getOrNull(cursor - 1) == ' '

                                if (insertedNewline) {
                                    val previousLine = newText.substring(0, cursor - 1).substringAfterLast('\n')
                                    if (MarkdownUtils.isDividerLine(previousLine)) {
                                        content = newValue
                                    } else {
                                        val marker = MarkdownUtils.listMarkerRegex.matchEntire(previousLine)
                                        if (marker != null) {
                                            val indent = marker.groupValues[1]
                                            val listMarker = marker.groupValues[2]
                                            val itemText = marker.groupValues[3]
                                            if (itemText.isBlank()) {
                                                val lineStart = cursor - 1 - previousLine.length
                                                val cleaned = newText.removeRange(lineStart, cursor - 1)
                                                content = TextFieldValue(cleaned, TextRange(lineStart))
                                            } else {
                                                val nextMarker = when {
                                                    listMarker.first().isDigit() -> {
                                                        val number = listMarker.dropLast(1).toIntOrNull() ?: 0
                                                        "${number + 1}${listMarker.last()}"
                                                    }
                                                    listMarker in listOf("-", "*", "+", "•", "●", "▪", "▫", "◦", "⁃", "‣") -> "•"
                                                    listMarker.contains("[ ]") -> "☐"
                                                    listMarker.contains("[x]", ignoreCase = true) -> "☑"
                                                    else -> listMarker
                                                }
                                                val prefix = "$indent$nextMarker "
                                                val updated = newText.substring(0, cursor) + prefix + newText.substring(cursor)
                                                content = newValue.copy(text = updated, selection = TextRange(cursor + prefix.length))
                                            }
                                        } else content = newValue
                                    }
                                } else if (insertedSpace) {
                                    val currentLineBeforeCursor = newText.substring(0, cursor).substringAfterLast('\n')
                                    val autoBulletMatch = Regex("^(\\s*)([-*+•●▪▫◦⁃‣])\\s$").matchEntire(currentLineBeforeCursor)
                                    if (autoBulletMatch != null) {
                                        val indent = autoBulletMatch.groupValues[1]
                                        val lineStart = cursor - currentLineBeforeCursor.length
                                        val updated = newText.substring(0, lineStart) + "$indent• " + newText.substring(cursor)
                                        content = TextFieldValue(updated, TextRange(lineStart + indent.length + 2))
                                    } else {
                                        content = newValue
                                    }
                                } else if (Math.abs(newText.length - oldText.length) > 1 || (newText != oldText && newText.contains("\n"))) {
                                    val normalized = MarkdownUtils.normalizeListFormatting(newText)
                                    if (normalized != newText) {
                                        val cursorDelta = normalized.length - newText.length
                                        val newCursor = (cursor + cursorDelta).coerceIn(0, normalized.length)
                                        content = newValue.copy(text = normalized, selection = TextRange(newCursor))
                                    } else {
                                        content = newValue
                                    }
                                } else content = newValue
                            },
                            placeholder = {
                                Text(
                                    "Mulai mengetik… atau tulis topik lalu ketuk Tanya AI",
                                    fontFamily = com.penagaya.ui.theme.AppFonts.reading,
                                    color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    fontSize = textSize.sp
                                )
                            },
                            textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.reading,
                                color = textColor,
                                fontSize = textSize.sp,
                                // Paragraf berisi teks Arab mendapat jarak baris sendiri (lihat ArabicText)
                                lineHeight = (textSize * 1.55f).sp,
                                textAlign = selectedAlignment,
                                // Arah per paragraf mengikuti huruf pertama: paragraf Arab otomatis dari kanan
                                textDirection = androidx.compose.ui.text.style.TextDirection.Content
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                autoCorrect = false
                            ),
                            visualTransformation = remember(textColor) {
                                com.penagaya.util.MarkdownVisualTransformation(textColor)
                            }
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.ime.union(WindowInsets.navigationBars)))
                    }
                }

                // Text Settings Modal (Overlay Bottom Sheet)
                if (showFormattingOptions) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .pointerInput(Unit) {
                                detectTapGestures { showFormattingOptions = false }
                            }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            color = if (isDarkTheme) Color(0xFF0F172A) else Color.White,
                            shadowElevation = 24.dp,
                            border = BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.45f) else Color(0xFF4F46E5).copy(alpha = 0.35f),
                                        if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.15f) else Color(0xFF818CF8).copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .pointerInput(Unit) { detectTapGestures {} }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 24.dp, vertical = 18.dp)
                            ) {
                                // Drag handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .width(42.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isDarkTheme) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1))
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                // Header row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        if (isDarkTheme) {
                                                            listOf(Color(0xFF4338CA), Color(0xFF6366F1))
                                                        } else {
                                                            listOf(Color(0xFF1E3A8A), Color(0xFF3B82F6))
                                                        }
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                "Pengaturan Teks",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkTheme) Color.White else Color(0xFF0F172A)
                                            )
                                            Text(
                                                "Sesuaikan tampilan & format catatan",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showFormattingOptions = false },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Tutup",
                                            tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // 1. Ukuran Teks
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Ukuran Teks",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.18f) else Color(0xFF4F46E5).copy(alpha = 0.10f),
                                        border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.35f) else Color(0xFF4F46E5).copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = "${textSize.toInt()} sp",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            color = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4338CA),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                Slider(
                                    value = sliderPosition,
                                    onValueChange = {
                                        sliderPosition = it
                                        onTextSizeChange(it)
                                    },
                                    valueRange = 12f..30f,
                                    steps = 18,
                                    colors = SliderDefaults.colors(
                                        thumbColor = if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF4F46E5),
                                        activeTrackColor = if (isDarkTheme) Color(0xFF6366F1) else Color(0xFF4F46E5),
                                        inactiveTrackColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // 2. Perataan Teks
                                Text(
                                    "Perataan Teks",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFF1F5F9),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        alignmentOptions.forEach { (align, label) ->
                                            val isSelected = selectedAlignment == align
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isSelected) {
                                                            Brush.horizontalGradient(
                                                                if (isDarkTheme) {
                                                                    listOf(Color(0xFF4338CA), Color(0xFF6366F1))
                                                                } else {
                                                                    listOf(Color(0xFF1E3A8A), Color(0xFF2563EB))
                                                                }
                                                            )
                                                        } else {
                                                            SolidColor(Color.Transparent)
                                                        }
                                                    )
                                                    .clickable { selectedAlignment = align }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = when (align) {
                                                        TextAlign.Center -> Icons.Default.FormatAlignCenter
                                                        TextAlign.End -> Icons.Default.FormatAlignRight
                                                        TextAlign.Justify -> Icons.Default.FormatAlignJustify
                                                        else -> Icons.Default.FormatAlignLeft
                                                    },
                                                    contentDescription = label,
                                                    tint = if (isSelected) Color.White else if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // 3. Warna Teks
                                Text(
                                    "Warna Teks",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(colorPalette) { colorHex ->
                                        val c = Color(android.graphics.Color.parseColor(colorHex))
                                        val isSelected = selectedColor == colorHex

                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(
                                                    width = if (isSelected) 3.dp else 1.dp,
                                                    color = if (isSelected) {
                                                        if (isDarkTheme) Color(0xFF818CF8) else Color(0xFF2563EB)
                                                    } else if (isDarkTheme) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.1f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    selectedColor = colorHex
                                                    isDefaultColorSelected = (colorHex == defaultNoteColor)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Terpilih",
                                                    tint = if (computeLuminance(c) > 0.5) Color.Black else Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ActivityItemMeta(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color
)

private fun getActivityTypeMeta(type: String): ActivityItemMeta {
    return when (type) {
        "Binaan Umum" -> ActivityItemMeta(Icons.Default.Layers, Color(0xFF0284C7))
        "Binaan Khusus" -> ActivityItemMeta(Icons.Default.SupervisorAccount, Color(0xFFF59E0B))
        "Pengabdian Masyarakat" -> ActivityItemMeta(Icons.Default.Star, Color(0xFFEAB308))
        "Pelayanan Konseling" -> ActivityItemMeta(Icons.Default.Security, Color(0xFF10B981))
        "Lintas Sektor" -> ActivityItemMeta(Icons.Default.Settings, Color(0xFFEC4899))
        "Bimluh Berbasis IT" -> ActivityItemMeta(Icons.Default.Language, Color(0xFF6366F1))
        "Bukti Dukung" -> ActivityItemMeta(Icons.Default.Assignment, Color(0xFF8B5CF6))
        else -> ActivityItemMeta(Icons.Default.Edit, Color(0xFF64748B))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuktiDukungDialog(
    userProfile: UserProfile?,
    isDarkTheme: Boolean,
    imageUri: Uri?,
    onDismiss: () -> Unit,
    onImagePick: () -> Unit,
    onExport: (Map<String, String>) -> Unit,
    context: Context,
    includeAtasanSignature: Boolean = false,
    includePegawaiSignature: Boolean = false,
    onIncludeAtasanSignatureChange: (Boolean) -> Unit = {},
    onIncludePegawaiSignatureChange: (Boolean) -> Unit = {},
    onManageSignature: (String) -> Unit = {}
) {
    val screenSize = ResponsiveUtils.getScreenSize()
    val responsiveTextSize = ResponsiveUtils.getResponsiveTextSize()

    val formOuterPadding = when (screenSize) {
        ScreenSize.SMALL -> 10.dp
        ScreenSize.MEDIUM -> 14.dp
        else -> 16.dp
    }
    val formInnerPadding = when (screenSize) {
        ScreenSize.SMALL -> 12.dp
        ScreenSize.MEDIUM -> 16.dp
        else -> 18.dp
    }
    val fieldLabelSize = when (screenSize) {
        ScreenSize.SMALL -> 11.5.sp
        ScreenSize.MEDIUM -> 12.sp
        else -> 13.sp
    }
    val fieldTextSize = when (screenSize) {
        ScreenSize.SMALL -> 13.sp
        ScreenSize.MEDIUM -> 13.5.sp
        else -> 14.5.sp
    }
    val buttonTextSize = when (screenSize) {
        ScreenSize.SMALL -> 12.5.sp
        ScreenSize.MEDIUM -> 13.sp
        else -> 14.sp
    }

    // Title Options
    val titleOptions = listOf(
        Triple("Binaan Umum", "BIMBINGAN DAN PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN KELOMPOK BINAAN UMUM", "Laporan Bimbingan atau Penyuluhan Tatap Muka Kepada Kelompok Binaan Umum"),
        Triple("Binaan Khusus", "BIMBINGAN DAN PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN KELOMPOK BINAAN KHUSUS", "Laporan Bimbingan atau Penyuluhan Tatap Muka Kepada Kelompok Binaan Khusus"),
        Triple("Pengabdian Masyarakat", "PELAKSANAAN KEGIATAN PENGABDIAN MASYARAKAT DI BIDANG KEAGAMAAN DAN PEMBANGUNAN", "Laporan Pelaksanaan Kegiatan Pengabdian Masyarakat di Bidang Keagamaan dan Pembangunan"),
        Triple("Pelayanan Konseling", "PELAKSANAAN KEGIATAN PELAYANAN KONSELING INFORMASI DAN DIALOG", "Laporan Pelaksanaan Kegiatan Pelayanan Konseling Informasi dan Dialog"),
        Triple("Lintas Sektor", "PELAKSANAAN KEGIATAN LINTAS SEKTOR", "Laporan Pelaksanaan Kegiatan Lintas Sektor"),
        Triple("Bimluh Berbasis IT", "BIMBINGAN DAN PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN BERBASIS TEKNOLOGI INFORMASI", "Laporan Bimbingan atau Penyuluhan Berbasis Teknologi/Informasi/Media Sosial"),
        Triple("Bukti Dukung", "BUKTI DUKUNG (EVIDEN)", ""),
        Triple("Manual", "Manual", "")
    )
    
    var selectedOption by remember { mutableStateOf(titleOptions[0]) }
    var expanded by remember { mutableStateOf(false) }
    var manualTitle by remember { mutableStateOf("") }
    var manualSubtitle by remember { mutableStateOf("") }
    
    var nama by remember { mutableStateOf(userProfile?.name ?: "") }
    var nip by remember { mutableStateOf(userProfile?.nip ?: "") }
    var jenjangJabatan by remember { mutableStateOf(userProfile?.position ?: "") }
    var pangkatGolongan by remember { 
        mutableStateOf(
            if (userProfile?.rank.isNullOrEmpty() && userProfile?.group.isNullOrEmpty()) {
                ""
            } else if (userProfile?.rank.isNullOrEmpty()) {
                userProfile?.group ?: ""
            } else if (userProfile?.group.isNullOrEmpty()) {
                userProfile?.rank ?: ""
            } else {
                "${userProfile?.rank}/${userProfile?.group}"
            }
        )
    }
    var kelompokBinaan by remember { mutableStateOf("") }
    var alamat by remember { mutableStateOf("") }
    var hariTanggal by remember { mutableStateOf("") }
    var waktu by remember { mutableStateOf("") }
    var materi by remember { mutableStateOf("") }
    var keterangan by remember { mutableStateOf("Dengan dokumentasi kegiatan, sebagaimana terlampir") }
    var tanggal by remember { mutableStateOf(SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())) }
    
    val templates by TemplatePreferences.getTemplates(context).collectAsState(initial = emptyList())
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showLoadTemplateDialog by remember { mutableStateOf(false) }
    var newTemplateName by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    
    
    val textColor = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
    val primaryColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)
    
    val handleBackNavigation = {
        onDismiss()
    }
    
    androidx.activity.compose.BackHandler {
        handleBackNavigation()
    }
    
    val backgroundBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF0B1120),
                Color(0xFF070B14)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFBFBFD),
                Color(0xFFF4F6F9),
                Color(0xFFEDF1F7)
            )
        )
    }

    val inputContainerColor = if (isDarkTheme) Color(0xFF1E293B) else Color.White
    val inputBorderFocused = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val inputBorderUnfocused = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
    val inputShape = RoundedCornerShape(16.dp)

    val fieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedBorderColor = inputBorderFocused,
        unfocusedBorderColor = inputBorderUnfocused,
        focusedContainerColor = inputContainerColor,
        unfocusedContainerColor = inputContainerColor,
        disabledContainerColor = inputContainerColor,
        errorContainerColor = inputContainerColor,
        focusedLabelColor = inputBorderFocused,
        unfocusedLabelColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
        focusedLeadingIconColor = inputBorderFocused,
        unfocusedLeadingIconColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        cursorColor = inputBorderFocused
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            modifier = Modifier.align(Alignment.TopCenter).amanSamping().widthIn(max = LEBAR_ISI_HALAMAN),
            containerColor = Color.Transparent,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = formOuterPadding, vertical = if (screenSize == ScreenSize.SMALL) 8.dp else 12.dp)
                ) {
                    // Back button circular surface
                    Surface(
                        onClick = { handleBackNavigation() },
                        shape = CircleShape,
                        color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(if (screenSize == ScreenSize.SMALL) 38.dp else 42.dp)
                            .align(Alignment.CenterStart)
                            .bouncePress()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Kembali",
                                tint = textColor,
                                modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 18.dp else 20.dp)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = formOuterPadding, vertical = if (screenSize == ScreenSize.SMALL) 8.dp else 12.dp),
                verticalArrangement = Arrangement.Top
            ) {
                // Glassmorphic form container
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.6f) else Color.White
                    ),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(formInnerPadding),
                        verticalArrangement = Arrangement.spacedBy(if (screenSize == ScreenSize.SMALL) 11.dp else 14.dp)
                    ) {
                        // Modern Motion Dropdown for Title Selection (Jenis Kegiatan)
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "chevronRotation"
                        )
                        val currentMeta = getActivityTypeMeta(selectedOption.first)

                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                readOnly = true,
                                value = selectedOption.first,
                                onValueChange = { },
                                label = { Text("Jenis Kegiatan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(if (screenSize == ScreenSize.SMALL) 28.dp else 32.dp)
                                            .background(
                                                color = currentMeta.color.copy(alpha = if (isDarkTheme) 0.22f else 0.12f),
                                                shape = RoundedCornerShape(9.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            currentMeta.icon,
                                            contentDescription = null,
                                            tint = currentMeta.color,
                                            modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 16.dp else 18.dp)
                                        )
                                    }
                                },
                                trailingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(
                                                color = if (expanded) {
                                                    if (isDarkTheme) Color(0xFF38BDF8).copy(alpha = 0.18f)
                                                    else Color(0xFF0284C7).copy(alpha = 0.10f)
                                                } else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (expanded) "Tutup" else "Buka",
                                            tint = if (expanded) {
                                                if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                            } else (if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)),
                                            modifier = Modifier
                                                .size(22.dp)
                                                .rotate(chevronRotation)
                                        )
                                    }
                                },
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                    unfocusedBorderColor = if (expanded) (if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)) else inputBorderUnfocused,
                                    focusedContainerColor = inputContainerColor,
                                    unfocusedContainerColor = inputContainerColor,
                                    disabledContainerColor = inputContainerColor,
                                    errorContainerColor = inputContainerColor,
                                    focusedLabelColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                    unfocusedLabelColor = if (expanded) (if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)) else (if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)),
                                    focusedLeadingIconColor = currentMeta.color,
                                    unfocusedLeadingIconColor = currentMeta.color,
                                    focusedTextColor = textColor,
                                    unfocusedTextColor = textColor,
                                    cursorColor = inputBorderFocused
                                ),
                                shape = inputShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize, fontWeight = FontWeight.SemiBold)
                            )

                            // Clean Glassmorphic Dropdown Card with seamless rounded edges and matching width
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.98f) else Color.White,
                                shadowElevation = 10.dp,
                                border = BorderStroke(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF38BDF8).copy(alpha = 0.55f),
                                            Color(0xFF2DD4BF).copy(alpha = 0.35f),
                                            if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.4f) else Color(0xFFE2E8F0)
                                        )
                                    )
                                ),
                                modifier = Modifier.exposedDropdownSize(matchAnchorWidth = true)
                            ) {
                                titleOptions.forEach { option ->
                                    val isSelected = selectedOption.first == option.first
                                    val meta = getActivityTypeMeta(option.first)

                                    Surface(
                                        onClick = {
                                            selectedOption = option
                                            expanded = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            if (isDarkTheme) Color(0xFF0EA5E9).copy(alpha = 0.20f)
                                            else Color(0xFF0EA5E9).copy(alpha = 0.10f)
                                        } else {
                                            Color.Transparent
                                        },
                                        border = if (isSelected) {
                                            BorderStroke(
                                                1.dp,
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color(0xFF0284C7).copy(alpha = 0.50f),
                                                        Color(0xFF14B8A6).copy(alpha = 0.45f)
                                                    )
                                                )
                                            )
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // Micro-icon badge
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .background(
                                                        color = meta.color.copy(alpha = if (isDarkTheme) 0.22f else 0.12f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    meta.icon,
                                                    contentDescription = null,
                                                    tint = meta.color,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }

                                            // Option Label
                                            Text(
                                                text = option.first,
                                                fontSize = if (screenSize == ScreenSize.SMALL) 13.5.sp else 14.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
                                                } else textColor,
                                                modifier = Modifier.weight(1f)
                                            )

                                            // Active Checkmark Indicator
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .background(
                                                            color = Color(0xFF14B8A6).copy(alpha = 0.18f),
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = "Terpilih",
                                                        tint = if (isDarkTheme) Color(0xFF2DD4BF) else Color(0xFF0D9488),
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Ambient depth dimming for fields beneath dropdown
                        val formFieldsAlpha by animateFloatAsState(
                            targetValue = if (expanded) 0.42f else 1f,
                            animationSpec = tween(durationMillis = 250),
                            label = "formFieldsAlpha"
                        )

                        Column(
                            modifier = Modifier
                                 .fillMaxWidth()
                                 .alpha(formFieldsAlpha),
                            verticalArrangement = Arrangement.spacedBy(if (screenSize == ScreenSize.SMALL) 11.dp else 14.dp)
                        ) {
                            if (selectedOption.first == "Manual") {
                                // Judul Laporan
                                OutlinedTextField(
                                    value = manualTitle,
                                    onValueChange = { manualTitle = it },
                                    label = { Text("Judul Laporan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = inputBorderFocused,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                    colors = fieldColors,
                                    shape = inputShape,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false)
                                )

                                // Sub Judul Laporan
                                OutlinedTextField(
                                    value = manualSubtitle,
                                    onValueChange = { manualSubtitle = it },
                                    label = { Text("Sub Judul Laporan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Description,
                                            contentDescription = null,
                                            tint = inputBorderFocused,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                    colors = fieldColors,
                                    shape = inputShape,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false)
                                )
                            }

                            // Nama Field with Person icon
                            AutocompleteOutlinedTextField(
                                value = nama,
                                onValueChange = { nama = it },
                                label = { Text("Nama", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getNameHistory(context),
                                onSaveHistory = { FormHistoryPreferences.saveName(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // NIP Field with Badge icon
                            AutocompleteOutlinedTextField(
                                value = nip,
                                onValueChange = { nip = it },
                                label = { Text("NIP", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Badge,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getNipHistory(context),
                                onSaveHistory = { FormHistoryPreferences.saveNip(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // Jabatan Field with BusinessCenter/Work icon
                            AutocompleteOutlinedTextField(
                                value = jenjangJabatan,
                                onValueChange = { jenjangJabatan = it },
                                label = { Text("Jabatan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.BusinessCenter,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getPositionHistory(context),
                                onSaveHistory = { FormHistoryPreferences.savePosition(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // Pangkat/Golongan with Star icon
                            OutlinedTextField(
                                value = pangkatGolongan,
                                onValueChange = { pangkatGolongan = it },
                                label = { Text("Pangkat/Golongan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Star,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false)
                            )

                            // Sleek & Tactile "Pilih Template Tersimpan" button
                            if (templates.isNotEmpty()) {
                                Surface(
                                    onClick = { showLoadTemplateDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncePress(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF0F9FF),
                                    border = BorderStroke(1.5.dp, Color(0xFF0284C7)),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (screenSize == ScreenSize.SMALL) 12.dp else 16.dp,
                                            vertical = if (screenSize == ScreenSize.SMALL) 10.dp else 13.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Default.Menu, contentDescription = null, modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 17.dp else 19.dp), tint = Color(0xFF0284C7))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Pilih Template Tersimpan",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = buttonTextSize,
                                            color = Color(0xFF0284C7)
                                        )
                                    }
                                }
                            }

                            // Sasaran/Binaan with SupervisorAccount icon
                            AutocompleteOutlinedTextField(
                                value = kelompokBinaan,
                                onValueChange = { kelompokBinaan = it },
                                label = { Text("Sasaran/Binaan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.SupervisorAccount,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getKelompokBinaanHistory(context),
                                onSaveHistory = { FormHistoryPreferences.saveKelompokBinaan(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // Alamat with LocationOn icon
                            AutocompleteOutlinedTextField(
                                value = alamat,
                                onValueChange = { alamat = it },
                                label = { Text("Alamat", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getAlamatHistory(context),
                                onSaveHistory = { FormHistoryPreferences.saveAlamat(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // Date / Time inputs transformed into elegant side-by-side cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (screenSize == ScreenSize.SMALL) 8.dp else 10.dp)
                            ) {
                                // Tanggal Card
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (screenSize == ScreenSize.SMALL) 62.dp else 68.dp)
                                        .clickable { showDatePicker = true },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                                    ),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = if (screenSize == ScreenSize.SMALL) 8.dp else 10.dp,
                                                vertical = if (screenSize == ScreenSize.SMALL) 8.dp else 10.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (screenSize == ScreenSize.SMALL) 28.dp else 32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.2f) else Color(0xFFE0F2FE)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.DateRange,
                                                contentDescription = "Tanggal",
                                                tint = Color(0xFF0284C7),
                                                modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 15.dp else 17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            if (hariTanggal.isNotBlank()) {
                                                Text(
                                                    text = "Tanggal",
                                                    fontSize = if (screenSize == ScreenSize.SMALL) 10.sp else 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                )
                                                Text(
                                                    text = hariTanggal,
                                                    fontSize = if (screenSize == ScreenSize.SMALL) 11.5.sp else 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = "Tanggal",
                                                    fontSize = if (screenSize == ScreenSize.SMALL) 12.5.sp else 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Waktu Card
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (screenSize == ScreenSize.SMALL) 62.dp else 68.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)
                                    ),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = if (screenSize == ScreenSize.SMALL) 8.dp else 10.dp,
                                                vertical = if (screenSize == ScreenSize.SMALL) 8.dp else 6.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (screenSize == ScreenSize.SMALL) 28.dp else 32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isDarkTheme) Color(0xFF0284C7).copy(alpha = 0.2f) else Color(0xFFE0F2FE)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = Color(0xFF0284C7),
                                                modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 15.dp else 17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "Waktu",
                                                fontSize = if (screenSize == ScreenSize.SMALL) 10.sp else 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                                            )
                                            BasicTextField(
                                                value = waktu,
                                                onValueChange = { waktu = it },
                                                singleLine = true,
                                                maxLines = 1,
                                                modifier = Modifier.fillMaxWidth(),
                                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, 
                                                    fontSize = if (screenSize == ScreenSize.SMALL) 11.5.sp else 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textColor
                                                ),
                                                decorationBox = { innerTextField ->
                                                    if (waktu.isEmpty()) {
                                                        Text(
                                                            "08.00 - 10.00",
                                                            fontSize = if (screenSize == ScreenSize.SMALL) 11.sp else 11.5.sp,
                                                            color = Color.Gray.copy(alpha = 0.5f),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                    innerTextField()
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Materi/Tema with MenuBook icon
                            AutocompleteOutlinedTextField(
                                value = materi,
                                onValueChange = { materi = it },
                                label = { Text("Materi/Tema", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getMateriHistory(context),
                                onSaveHistory = { FormHistoryPreferences.saveMateri(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // Keterangan with Info icon
                            AutocompleteOutlinedTextField(
                                value = keterangan,
                                onValueChange = { keterangan = it },
                                label = { Text("Keterangan", fontWeight = FontWeight.SemiBold, fontSize = fieldLabelSize) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = inputBorderFocused,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                historyFlow = FormHistoryPreferences.getKeteranganHistory(context),
                                onSaveHistory = { FormHistoryPreferences.saveKeterangan(context, it) },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.ui, color = textColor, fontSize = fieldTextSize),
                                colors = fieldColors,
                                shape = inputShape,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, autoCorrect = false),
                                isDarkTheme = isDarkTheme
                            )

                            // Sleek & Tactile "Simpan Isian Sebagai Template" button
                            Surface(
                                onClick = { showSaveTemplateDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncePress(),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDarkTheme) Color(0xFF1E1B4B).copy(alpha = 0.4f) else Color(0xFFEEF2FF),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (isDarkTheme) Color(0xFF818CF8).copy(alpha = 0.45f) else Color(0xFF4F46E5).copy(alpha = 0.35f)
                                ),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (screenSize == ScreenSize.SMALL) 12.dp else 16.dp,
                                        vertical = if (screenSize == ScreenSize.SMALL) 10.dp else 13.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 17.dp else 19.dp),
                                        tint = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4338CA)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Simpan Isian Sebagai Template",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = buttonTextSize,
                                        color = if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF4338CA)
                                    )
                                }
                            }

                            // --- Sleek Tactile Signature UI ---
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (screenSize == ScreenSize.SMALL) 8.dp else 10.dp)
                            ) {
                                // T.T. Atasan
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (screenSize == ScreenSize.SMALL) 38.dp else 42.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF8FAFC)
                                        )
                                        .border(
                                            1.2.dp,
                                            if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8),
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { onManageSignature("atasan") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "T.T. Atasan",
                                        fontSize = if (screenSize == ScreenSize.SMALL) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                    )
                                }

                                // T.T. Pegawai
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (screenSize == ScreenSize.SMALL) 38.dp else 42.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF8FAFC)
                                        )
                                        .border(
                                            1.2.dp,
                                            if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8),
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { onManageSignature("pegawai") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "T.T. Pegawai",
                                        fontSize = if (screenSize == ScreenSize.SMALL) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                    )
                                }
                            }

                            // Glowing Mint Checkbox Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Atasan Checkbox
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onIncludeAtasanSignatureChange(!includeAtasanSignature) }
                                        .padding(horizontal = if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (screenSize == ScreenSize.SMALL) 26.dp else 32.dp)
                                            .then(
                                                if (includeAtasanSignature) {
                                                    Modifier.shadow(
                                                        elevation = 8.dp,
                                                        shape = CircleShape,
                                                        spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.6f) else Color(0xFF2563EB).copy(alpha = 0.5f)
                                                    )
                                                } else Modifier
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                if (includeAtasanSignature) {
                                                    Brush.radialGradient(
                                                        if (isDarkTheme) {
                                                            listOf(Color(0xFF818CF8), Color(0xFF4F46E5))
                                                        } else {
                                                            listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                                        }
                                                    )
                                                } else {
                                                    Brush.radialGradient(
                                                        listOf(
                                                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                                                            if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                                        )
                                                    )
                                                }
                                            )
                                            .border(
                                                width = if (includeAtasanSignature) 1.5.dp else 1.2.dp,
                                                color = if (includeAtasanSignature) (if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF60A5FA)) else (if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8)),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (includeAtasanSignature) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 14.dp else 17.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp))
                                    Text(
                                        "Atasan",
                                        fontSize = if (screenSize == ScreenSize.SMALL) 12.5.sp else 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                    )
                                }

                                // Pegawai Checkbox
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onIncludePegawaiSignatureChange(!includePegawaiSignature) }
                                        .padding(horizontal = if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (screenSize == ScreenSize.SMALL) 26.dp else 32.dp)
                                            .then(
                                                if (includePegawaiSignature) {
                                                    Modifier.shadow(
                                                        elevation = 8.dp,
                                                        shape = CircleShape,
                                                        spotColor = if (isDarkTheme) Color(0xFF6366F1).copy(alpha = 0.6f) else Color(0xFF2563EB).copy(alpha = 0.5f)
                                                    )
                                                } else Modifier
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                if (includePegawaiSignature) {
                                                    Brush.radialGradient(
                                                        if (isDarkTheme) {
                                                            listOf(Color(0xFF818CF8), Color(0xFF4F46E5))
                                                        } else {
                                                            listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                                        }
                                                    )
                                                } else {
                                                    Brush.radialGradient(
                                                        listOf(
                                                            if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                                                            if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                                        )
                                                    )
                                                }
                                            )
                                            .border(
                                                width = if (includePegawaiSignature) 1.5.dp else 1.2.dp,
                                                color = if (includePegawaiSignature) (if (isDarkTheme) Color(0xFFA5B4FC) else Color(0xFF60A5FA)) else (if (isDarkTheme) Color(0xFF475569) else Color(0xFF94A3B8)),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (includePegawaiSignature) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 14.dp else 17.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 8.dp))
                                    Text(
                                        "Pegawai",
                                        fontSize = if (screenSize == ScreenSize.SMALL) 12.5.sp else 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkTheme) Color.White else Color(0xFF1E293B)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Vibrant pill-shaped buttons with rich gradients (Dark Navy for Foto, Cyan for Preview)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (screenSize == ScreenSize.SMALL) 10.dp else 14.dp)
                ) {
                    // Button Foto: Rich Dark Navy Gradient with soft drop shadow
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (screenSize == ScreenSize.SMALL) 48.dp else 54.dp)
                            .bouncePress()
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = Color(0xFF0F172A).copy(alpha = 0.55f)
                            )
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF0F172A),
                                        Color(0xFF1E293B),
                                        Color(0xFF334E68)
                                    )
                                )
                            )
                            .clickable { onImagePick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Camera,
                                contentDescription = null,
                                modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 18.dp else 20.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 10.dp))
                            Text(
                                "Foto",
                                fontWeight = FontWeight.Bold,
                                fontSize = if (screenSize == ScreenSize.SMALL) 14.sp else 15.sp,
                                color = Color.White
                            )
                        }
                    }

                    // Button Preview: Vibrant Cyan Gradient with glowing drop shadow
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (screenSize == ScreenSize.SMALL) 48.dp else 54.dp)
                            .bouncePress()
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(50),
                                spotColor = Color(0xFF0072FF).copy(alpha = 0.6f)
                            )
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF00C6FF),
                                        Color(0xFF0072FF)
                                    )
                                )
                            )
                            .clickable {
                                val finalHariTanggal = if (hariTanggal.isNotBlank()) {
                                    hariTanggal
                                } else {
                                    val date = Date()
                                    val calendar = java.util.Calendar.getInstance()
                                    calendar.time = date
                                    val dayNames = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
                                    dayNames[calendar.get(java.util.Calendar.DAY_OF_WEEK) - 1] + ", " + SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(date)
                                }

                                val finalTanggal = if (tanggal.isNotBlank()) {
                                    tanggal
                                } else {
                                    SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())
                                }

                                val formData = mapOf(
                                    "nama" to nama,
                                    "nip" to nip,
                                    "jenjangJabatan" to jenjangJabatan,
                                    "pangkatGolongan" to pangkatGolongan,
                                    "kelompokBinaan" to kelompokBinaan,
                                    "alamat" to alamat,
                                    "hariTanggal" to finalHariTanggal,
                                    "waktu" to waktu,
                                    "materi" to materi,
                                    "keterangan" to keterangan,
                                    "tanggal" to finalTanggal,
                                    "title" to if (selectedOption.first == "Manual") manualTitle else selectedOption.second,
                                    "subtitle" to if (selectedOption.first == "Manual") manualSubtitle else selectedOption.third
                                )

                                onExport(formData)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(if (screenSize == ScreenSize.SMALL) 18.dp else 20.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(if (screenSize == ScreenSize.SMALL) 6.dp else 10.dp))
                            Text(
                                "Preview",
                                fontWeight = FontWeight.Bold,
                                fontSize = if (screenSize == ScreenSize.SMALL) 14.sp else 15.sp,
                                color = Color.White
                            )
                        }
                    }
                }
                
                // Show selected image preview if available
                imageUri?.let { uri ->
                    Spacer(modifier = Modifier.height(8.dp))
                    var bitmap by remember(uri) { mutableStateOf<android.graphics.Bitmap?>(null) }
                    var imageError by remember(uri) { mutableStateOf<String?>(null) }
                    
                    LaunchedEffect(uri) {
                        try {
                            val inputStream = context.contentResolver.openInputStream(uri)
                            if (inputStream != null) {
                                bitmap = BitmapFactory.decodeStream(inputStream)
                                inputStream.close()
                                imageError = null
                            } else {
                                imageError = "Tidak dapat membuka gambar"
                            }
                        } catch (e: Exception) {
                            imageError = "Gagal memuat gambar: ${e.message}"
                            bitmap = null
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        when {
                            bitmap != null -> {
                                bitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Preview",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            imageError != null -> {
                                Text(
                                    imageError ?: "Gagal memuat gambar",
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            else -> {
                                Text(
                                    "Memuat gambar...",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.ime))
            }
        }
    }

    if (showSaveTemplateDialog) {
        Dialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 440.dp)
                    .shadow(16.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
                )
            ) {
                Column(
                    modifier = Modifier.padding(22.dp)
                ) {
                    // Header dengan ikon soft
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF80CBC4).copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                tint = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F766E),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Simpan Template",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Simpan isian form ini agar bisa dipakai kembali",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Input nama template
                    Text(
                        text = "Nama Template",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF334155),
                        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = newTemplateName,
                        onValueChange = { newTemplateName = it },
                        placeholder = {
                            Text(
                                "Misal: Binaan Al-Falah",
                                color = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                fontSize = 13.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (newTemplateName.isNotEmpty()) {
                                IconButton(onClick = { newTemplateName = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Hapus teks",
                                        tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            unfocusedBorderColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFCBD5E1),
                            focusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                            unfocusedContainerColor = if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Ringkasan Data yang Tersimpan
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.7f) else Color(0xFFF1F5F9),
                        border = BorderStroke(
                            1.dp,
                            if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                modifier = Modifier.size(16.dp).padding(top = 1.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Menyimpan: Sasaran Binaan (${kelompokBinaan.ifBlank { "-" }}), Waktu (${waktu.ifBlank { "-" }}), & Materi (${materi.ifBlank { "-" }}).",
                                fontSize = 11.5.sp,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Tombol Aksi
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSaveTemplateDialog = false },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .bouncePress(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
                            )
                        ) {
                            Text("Batal", fontWeight = FontWeight.Medium)
                        }

                        Button(
                            onClick = {
                                if (newTemplateName.isNotBlank()) {
                                    val template = BuktiDukungTemplate(
                                        name = newTemplateName.trim(),
                                        sasaranBinaan = kelompokBinaan,
                                        alamat = alamat,
                                        tanggal = "",
                                        waktu = waktu,
                                        materi = materi,
                                        keterangan = keterangan
                                    )
                                    coroutineScope.launch {
                                        TemplatePreferences.saveTemplate(context, template)
                                        showSaveTemplateDialog = false
                                        newTemplateName = ""
                                        Toast.makeText(context, "Template berhasil disimpan", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = newTemplateName.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .bouncePress(enabled = newTemplateName.isNotBlank()),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787),
                                contentColor = Color.White,
                                disabledContainerColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                                disabledContentColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8)
                            )
                        ) {
                            Text("Simpan", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showLoadTemplateDialog) {
        Dialog(
            onDismissRequest = { showLoadTemplateDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 440.dp)
                    .shadow(16.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = if (isDarkTheme) Color(0xFF1E293B) else Color.White,
                border = BorderStroke(
                    1.dp,
                    if (isDarkTheme) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
                )
            ) {
                Column(
                    modifier = Modifier.padding(22.dp)
                ) {
                    // Header dengan ikon soft dan tombol close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(
                                    color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isDarkTheme) Color(0xFF2DD4BF).copy(alpha = 0.35f) else Color(0xFF80CBC4).copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryBooks,
                                contentDescription = null,
                                tint = if (isDarkTheme) Color(0xFF5EEAD4) else Color(0xFF0F766E),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pilih Template",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (templates.isEmpty()) "Belum ada template tersimpan" else "${templates.size} template siap digunakan",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
                            )
                        }
                        IconButton(
                            onClick = { showLoadTemplateDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Tutup",
                                tint = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Daftar Template atau Empty State
                    if (templates.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .background(
                                        color = if (isDarkTheme) Color(0xFF334155).copy(alpha = 0.5f) else Color(0xFFF1F5F9),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryBooks,
                                    contentDescription = null,
                                    tint = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Belum Ada Template Tersimpan",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Isi form Bukti Dukung dan simpan sebagai template untuk mempercepat pengisian di masa mendatang.",
                                fontSize = 12.sp,
                                color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    } else {
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(templates.size) { index ->
                                val template = templates[index]
                                Surface(
                                    onClick = {
                                        kelompokBinaan = template.sasaranBinaan
                                        alamat = template.alamat
                                        waktu = template.waktu
                                        materi = template.materi
                                        keterangan = template.keterangan
                                        showLoadTemplateDialog = false
                                        Toast.makeText(context, "Template '${template.name}' diterapkan", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDarkTheme) Color(0xFF0F172A).copy(alpha = 0.75f) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(
                                                color = if (isDarkTheme) Color(0xFF064E3B).copy(alpha = 0.45f) else Color(0xFFE0F2F1),
                                                shape = CircleShape
                                            ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF0F5143)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = template.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val previewDetails = listOfNotNull(
                                                template.sasaranBinaan.takeIf { it.isNotBlank() },
                                                template.materi.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                            if (previewDetails.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = previewDetails,
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    TemplatePreferences.deleteTemplate(context, template.id)
                                                    Toast.makeText(context, "Template dihapus", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Hapus",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.Default.ArrowForward,
                                            contentDescription = "Terapkan",
                                            tint = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7),
                                            modifier = Modifier
                                                .padding(start = 4.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = { showLoadTemplateDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0),
                            contentColor = if (isDarkTheme) Color(0xFFF1F5F9) else Color(0xFF1E293B)
                        )
                    ) {
                        Text("Tutup", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        ModernDatePickerDialog(
            initialDateMillis = selectedDateMillis ?: System.currentTimeMillis(),
            isDarkTheme = isDarkTheme,
            onDateSelected = { millis ->
                selectedDateMillis = millis
                val date = Date(millis)
                val calendar = java.util.Calendar.getInstance()
                calendar.time = date
                val dayNames = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
                val dayName = dayNames[calendar.get(java.util.Calendar.DAY_OF_WEEK) - 1]
                hariTanggal = "$dayName, ${SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(date)}"
                tanggal = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(date)
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false }
        )
    }
}

/**
 * Composable untuk OutlinedTextField dengan autocomplete berdasarkan history input
 * NOTE: Fitur auto-complete telah dinonaktifkan
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    historyFlow: Flow<List<String>> = kotlinx.coroutines.flow.emptyFlow(),
    onSaveHistory: suspend (String) -> Unit = {},
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    textStyle: TextStyle = TextStyle.Default,
    colors: androidx.compose.material3.TextFieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(),
    isDarkTheme: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.OutlinedTextFieldDefaults.shape
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Auto-complete feature disabled
    val history by historyFlow.collectAsState(initial = emptyList())
    var expanded by remember { mutableStateOf(false) }
    var filteredSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Ensure autocomplete is always disabled
    LaunchedEffect(Unit) {
        filteredSuggestions = emptyList()
        expanded = false
    }
    
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = { newValue ->
                onValueChange(newValue)
                // Jangan tutup suggestions saat user mengetik
                // Suggestions akan tetap terbuka selama ada yang cocok
            },
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = keyboardOptions,
            textStyle = textStyle,
            colors = colors,
            enabled = enabled,
            shape = shape,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            trailingIcon = if (filteredSuggestions.isNotEmpty() && value.isNotEmpty()) {
                {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "Tutup suggestions" else "Buka suggestions",
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else trailingIcon
        )
        
        // Suggestions sebagai Card di bawah TextField (tidak mengambil fokus)
        if (expanded && filteredSuggestions.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF5F5F5)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    filteredSuggestions.forEachIndexed { index, suggestion ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth(),
                                color = if (isDarkTheme) Color(0xFF3A3A3A) else Color(0xFFE0E0E0)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick {
                                    onValueChange(suggestion)
                                    expanded = false
                                    scope.launch {
                                        onSaveHistory(suggestion)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = suggestion,
                                maxLines = Int.MAX_VALUE,
                                color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfMergeDialog(
    isDarkTheme: Boolean,
    selectedPdfUris: List<Uri>,
    onDismiss: () -> Unit,
    onSelectPdfs: () -> Unit,
    onProcess: () -> Unit,
    context: Context
) {
    val screenSize = ResponsiveUtils.getScreenSize()
    val responsiveTextSize = ResponsiveUtils.getResponsiveTextSize()
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Gabungkan PDF",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Info text
                Text(
                    text = if (selectedPdfUris.isEmpty()) {
                        "Pilih file PDF yang ingin digabungkan"
                    } else if (selectedPdfUris.size == 1) {
                        "1 file PDF dipilih"
                    } else {
                        "${selectedPdfUris.size} file PDF dipilih"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
                
                // Button to select PDFs
                Button(
                    onClick = onSelectPdfs,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncePress(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih File PDF")
                }
                
                // Show selected files
                if (selectedPdfUris.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "File yang dipilih:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    selectedPdfUris.forEachIndexed { index, uri ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFD6DEE6)
                            )
                        ) {
                            Text(
                                text = "${index + 1}. ${uri.lastPathSegment ?: "File PDF"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDarkTheme) Color(0xFFE0E3EB) else Color(0xFF3F3A3C),
                                modifier = Modifier.padding(12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onProcess,
                enabled = selectedPdfUris.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncePress(enabled = selectedPdfUris.isNotEmpty()),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else Color(0xFF2B6787),
                    disabledContainerColor = Color.Gray.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = if (selectedPdfUris.size > 1) {
                        "Preview Gabungan"
                    } else {
                        "Preview"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
@Composable
fun BatikBackground(isDarkTheme: Boolean, customWallpaperUri: String?, context: Context, showFooter: Boolean = true) {
    if (customWallpaperUri != null) {
        // Decode di background thread, diperkecil ke ukuran layar, dan memakai salinan
        // yang sama dengan MainActivity (WallpaperLoader) agar tidak di-decode dua kali.
        val wallpaperState by androidx.compose.runtime.produceState(
            initialValue = false to (null as androidx.compose.ui.graphics.ImageBitmap?),
            customWallpaperUri
        ) {
            val image = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.penagaya.util.WallpaperLoader.load(context, customWallpaperUri)?.asImageBitmap()
            }
            value = true to image
        }
        val (wallpaperLoaded, wallpaperImage) = wallpaperState
        if (!wallpaperLoaded) return // tunggu sebentar; latar dasar tetap tampil
        if (wallpaperImage != null) {
            androidx.compose.foundation.Image(
                bitmap = wallpaperImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
            return
        }
    }
    // Latar bawaan digambar kode (kubah utuh dan tajam di semua rasio, resolusi, dan kerapatan layar)
    BatikLatarDrawn(isDarkTheme = isDarkTheme, showFooter = showFooter)
}

fun isBitmapDark(bitmap: android.graphics.Bitmap): Boolean {
    var darkPixels = 0
    var totalPixels = 0
    val width = bitmap.width
    val height = bitmap.height
    val step = (width * height / 10000).coerceAtLeast(1) // Sampling
    for (y in 0 until height step step) {
        for (x in 0 until width step step) {
            val pixel = bitmap.getPixel(x, y)
            val r = (pixel shr 16) and 0xff
            val g = (pixel shr 8) and 0xff
            val b = pixel and 0xff
            val brightness = (r * 299 + g * 587 + b * 114) / 1000
            if (brightness < 128) darkPixels++
            totalPixels++
        }
    }
    return darkPixels > totalPixels / 2
}

/** Panjang naskah catatan menentukan jumlah minimal qaul ulama (Pena AI maupun sumber yang dikirim ke Gemini). */
internal fun noteLength(mode: com.penagaya.util.NoteAiMode): com.penagaya.util.PenaPanjang = when (mode) {
    com.penagaya.util.NoteAiMode.SEDANG -> com.penagaya.util.PenaPanjang.SEDANG
    com.penagaya.util.NoteAiMode.PANJANG -> com.penagaya.util.PenaPanjang.PANJANG
    else -> com.penagaya.util.PenaPanjang.PENDEK
}

/**
 * Ikon aplikasi AI: ikon aplikasinya bila terpasang, ikon resmi situsnya (diunduh sekali lalu disimpan) bila belum,
 * dan huruf awal namanya bila ikon belum tersedia.
 */
@Composable
fun AiAppIcon(ai: com.penagaya.util.AiApps.Ai?, size: androidx.compose.ui.unit.Dp, isDarkTheme: Boolean) {
    val context = LocalContext.current
    var icon by remember(ai?.id) {
        mutableStateOf(ai?.let { com.penagaya.util.AiApps.installedPackage(context, it) }?.let { pkg ->
            runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        })
    }
    LaunchedEffect(ai?.id) {
        if (icon == null && ai != null) {
            icon = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.penagaya.util.AiApps.loadWebIcon(context, ai) }?.asImageBitmap()
        }
    }
    val bmp = icon
    when {
        bmp != null -> Image(bitmap = bmp, contentDescription = ai?.label, modifier = Modifier.size(size).clip(RoundedCornerShape(size / 4)))
        ai == null -> Icon(Icons.Default.AutoAwesome, contentDescription = "Aplikasi AI", tint = Color(0xFF4285F4), modifier = Modifier.size(size))
        else -> Box(
            Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0)),
            contentAlignment = Alignment.Center
        ) { Text(ai.label.take(1), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (isDarkTheme) Color.White else Color(0xFF334155)) }
    }
}

/** Kisi pilihan aplikasi AI, dikelompokkan: yang terpasang di HP, lalu yang dibuka lewat web. */
@Composable
fun AiAppGrid(
    apps: List<com.penagaya.util.AiApps.Choice>, selectedId: String?, isDarkTheme: Boolean,
    modifier: Modifier = Modifier, onChoose: (com.penagaya.util.AiApps.Ai) -> Unit
) {
    val muted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accent = Color(0xFF4285F4)
    Column(modifier) {
        listOf("TERPASANG DI HP" to apps.filter { it.installed }, "LEWAT WEB" to apps.filter { !it.installed }).forEach { (header, group) ->
            if (group.isEmpty()) return@forEach
            Text(header, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp, color = muted,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp))
            group.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { choice ->
                        val selected = choice.ai.id == selectedId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) accent.copy(alpha = if (isDarkTheme) 0.25f else 0.10f)
                                else (if (isDarkTheme) Color(0xFF1E293B) else Color.White),
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else (if (isDarkTheme) Color(0xFF334155) else Color(0xFFE2E8F0))),
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onChoose(choice.ai) }
                        ) {
                            Box(Modifier.fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AiAppIcon(choice.ai, 36.dp, isDarkTheme)
                                    Spacer(Modifier.height(8.dp))
                                    Text(choice.ai.label, fontSize = 12.5.sp, maxLines = 1,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) accent else (if (isDarkTheme) Color.White else Color(0xFF1E293B)))
                                }
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = "Dipakai", tint = accent,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(16.dp))
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
