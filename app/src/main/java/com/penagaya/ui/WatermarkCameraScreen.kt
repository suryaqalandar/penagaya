package com.penagaya.ui

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.semantics.paneTitle
import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.AspectRatio
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import android.util.Rational
import android.view.Surface
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import com.penagaya.util.GpsLocationDetails
import com.penagaya.util.GpsLocationHelper
import com.penagaya.util.GpsMapHelper
import com.penagaya.util.GpsTemplateManager
import com.penagaya.util.GpsWatermarkStyle
import com.penagaya.util.RtRw
import com.penagaya.util.Logger
import com.penagaya.util.PhotoCompressor
import com.penagaya.util.WatermarkUtils
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatermarkCameraScreen(
    onImageCaptured: (Uri) -> Unit,
    onNavigateBack: () -> Unit,
    profileImageUri: Uri? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onNavigateBack)

    // Kamera mengikuti arah HP: tegak atau lanskap. Di HP yang diputar, bilah status disembunyikan agar bingkai foto lebih besar.
    val lanskap = lanskap()
    SembunyikanBilahStatus(lanskapPendek())
    var displayRotation by remember { mutableIntStateOf(Surface.ROTATION_0) }
    val cameraView = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(cameraView, lanskap) {
        val dm = context.getSystemService(android.content.Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
        fun baca() { cameraView.display?.let { displayRotation = it.rotation } }
        // Putaran 180° (lanskap kiri ke lanskap kanan) tidak mengubah ukuran layar, jadi didengar langsung dari layarnya
        val listener = object : android.hardware.display.DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {}
            override fun onDisplayRemoved(displayId: Int) {}
            override fun onDisplayChanged(displayId: Int) = baca()
        }
        baca()
        dm?.registerDisplayListener(listener, android.os.Handler(android.os.Looper.getMainLooper()))
        onDispose { dm?.unregisterDisplayListener(listener) }
    }

    // Permission States
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Sudah pernah diminta: bila ditolak lagi tanpa dialog sistem, izin ditolak permanen (arahkan ke Pengaturan)
    var cameraAsked by remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted; cameraAsked = true }
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasLocationPermission = granted }
    )

    // Watermark & Style State
    // Gaya bingkai terakhir yang dipilih diingat; bawaannya Minimal Glass
    val cameraPrefs = remember { context.getSharedPreferences("kamera_gps", android.content.Context.MODE_PRIVATE) }
    var selectedStyle by remember {
        mutableStateOf(GpsWatermarkStyle.fromId(cameraPrefs.getString("gaya_bingkai", null)))
    }
    var showStyleSheet by remember { mutableStateOf(false) }
    val watermarkTypeface = remember { com.penagaya.util.WatermarkFonts.get(context) }
    var customNote by remember { mutableStateOf("") }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showGpsDetailsDialog by remember { mutableStateOf(false) }

    // Map & Metadata Toggles
    var showMap by remember { mutableStateOf(true) }
    var showDate by remember { mutableStateOf(true) }
    var showHijriDate by remember { mutableStateOf(true) }
    var showTime by remember { mutableStateOf(true) }
    var showLocation by remember { mutableStateOf(true) }
    var showAltitude by remember { mutableStateOf(true) }
    var showAccuracy by remember { mutableStateOf(true) }

    // Camera Hardware State
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var isCapturing by remember { mutableStateOf(false) }
    var lastThumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var lastPhotoUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var shutterFlashKey by remember { mutableIntStateOf(0) }

    // GPS Engine Instance
    val gpsHelper = remember { GpsLocationHelper(context) }
    androidx.compose.runtime.SideEffect { gpsHelper.displayRotation = displayRotation }
    val gps by gpsHelper.locationDetails.collectAsState()
    // RT/RW yang pernah dikoreksi di sekitar titik ini (radius 100 m) dipakai otomatis
    var rtRwStoreVersion by remember { mutableStateOf(0) }
    val correction: String? = remember(gps.latitude, gps.longitude, rtRwStoreVersion) {
        com.penagaya.util.RtRwStore.find(context, gps.latitude, gps.longitude)
    }
    val locationDetails = correction?.let { number ->
        gps.copy(
            rtRw = number,
            fullAddress = RtRw.format(
                listOf(gps.street, gps.village, gps.subDistrict, gps.city, gps.province, gps.postalCode),
                number, gps.fullAddress
            )
        )
    } ?: gps

    DisposableEffect(hasLocationPermission) {
        GpsMapHelper.initDiskCache(context)
        if (hasLocationPermission) {
            gpsHelper.startLocationUpdates()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        onDispose {
            gpsHelper.stopLocationUpdates()
        }
    }

    // Live Clock Ticker for preview
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // Photo picker for importing existing image and applying GPS watermark with Map
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch(Dispatchers.IO) {
                    try {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Menerapkan Watermark GPS & Peta...", Toast.LENGTH_SHORT).show()
                        }
                        val bitmap = PhotoCompressor.decodeSampled({ context.contentResolver.openInputStream(uri) })

                        if (bitmap != null) {
                            val exifStream = context.contentResolver.openInputStream(uri)
                            val exif = exifStream?.let { ExifInterface(it) }
                            exifStream?.close()
                            val orientation = exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED) ?: ExifInterface.ORIENTATION_UNDEFINED
                            val matrix = Matrix()
                            when (orientation) {
                                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                            }
                            val rotatedBitmap = PhotoCompressor.scaleToLongEdge(
                                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                            )

                            val watermarked = WatermarkUtils.applyGpsWatermark(
                                context = context,
                                inputBitmap = rotatedBitmap,
                                style = selectedStyle,
                                showDate = showDate,
                                showHijriDate = showHijriDate,
                                showTime = showTime,
                                showLocation = showLocation,
                                showMap = showMap,
                                locationDetails = locationDetails,
                                customNote = customNote.takeIf { it.isNotBlank() },
                                showAltitude = showAltitude,
                                showAccuracy = showAccuracy
                            )

                            val filename = "KameraGPS_Import_${System.currentTimeMillis()}.jpg"
                            val contentValues = ContentValues().apply {
                                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DCIM + "/Camera")
                                    put(MediaStore.Images.Media.IS_PENDING, 1)
                                }
                            }
                            val resolver = context.contentResolver
                            val destUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                            if (destUri != null) {
                                resolver.openOutputStream(destUri)?.use { outStream ->
                                    outStream.write(PhotoCompressor.encodeWithinLimit(watermarked))
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    contentValues.clear()
                                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                                    resolver.update(destUri, contentValues, null, null)
                                }
                                val thumb = Bitmap.createScaledBitmap(watermarked, 128, 128, false)
                                withContext(Dispatchers.Main) {
                                    lastThumbnail = thumb
                                    lastPhotoUri = destUri
                                    Toast.makeText(context, "Foto tersimpan di Galeri!", Toast.LENGTH_SHORT).show()
                                    onImageCaptured(destUri)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Logger.error("Gagal memproses gambar impor", e, "KameraGPS")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Gagal memproses: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasCameraPermission) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val previewView = remember {
                PreviewView(context).apply {
                    scaleType = PreviewView.ScaleType.FIT_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
            }
            val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
            val imageCapture = remember {
                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(
                        AspectRatioStrategy(
                            AspectRatio.RATIO_4_3,
                            AspectRatioStrategy.FALLBACK_RULE_AUTO
                        )
                    )
                    .build()
                ImageCapture.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setFlashMode(flashMode)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
            }

            var camera by remember { mutableStateOf<Camera?>(null) }

            // Latar kaca Minimal Glass: isi pratinjau kamera, dikecilkan lalu diburamkan beberapa kali per detik
            val glassScene = remember { mutableStateOf<com.penagaya.util.GlassScene?>(null) }
            LaunchedEffect(selectedStyle, lifecycleOwner) {
                if (selectedStyle != GpsWatermarkStyle.MINIMAL_GLASS) { glassScene.value = null; return@LaunchedEffect }
                lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                    val grabber = PreviewGrabber()
                    while (true) {
                        val frame = grabber.grab(previewView)
                        if (frame != null) glassScene.value = withContext(Dispatchers.Default) { com.penagaya.util.WatermarkGlass.scene(frame) }
                        delay(if (frame != null) 90L else 200L)
                    }
                }
            }

            // Function to bind camera use cases with synchronized ViewPort for 100% WYSIWYG
            fun bindCamera(provider: ProcessCameraProvider) {
                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(
                        AspectRatioStrategy(
                            AspectRatio.RATIO_4_3,
                            AspectRatioStrategy.FALLBACK_RULE_AUTO
                        )
                    )
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .build()
                preview.setSurfaceProvider(previewView.surfaceProvider)

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
                val viewPort = previewView.viewPort ?: ViewPort.Builder(
                    if (lanskap) Rational(4, 3) else Rational(3, 4),
                    rotation
                ).setScaleType(ViewPort.FIT).build()

                val useCaseGroup = UseCaseGroup.Builder()
                    .setViewPort(viewPort)
                    .addUseCase(preview)
                    .addUseCase(imageCapture)
                    .build()

                // HP diputar: kamera dipasang ulang untuk arah baru, zoom yang sedang dipakai dipertahankan
                val zoomLama = camera?.takeIf { it.cameraInfo.lensFacing == lensFacing }?.cameraInfo?.zoomState?.value?.zoomRatio
                try {
                    provider.unbindAll()
                    camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        useCaseGroup
                    )
                    zoomLama?.let { camera?.cameraControl?.setZoomRatio(it) }
                } catch (e: Exception) {
                    try {
                        provider.unbindAll()
                        camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                    } catch (e2: Exception) {
                        Logger.error("Camera binding failed", e2, "KameraGPS")
                    }
                }
            }

            // Device Orientation listener
            DisposableEffect(Unit) {
                val orientationEventListener = object : android.view.OrientationEventListener(context) {
                    override fun onOrientationChanged(orientation: Int) {
                        if (orientation == android.view.OrientationEventListener.ORIENTATION_UNKNOWN) return
                        val rotation = when (orientation) {
                            in 45 until 135 -> android.view.Surface.ROTATION_270
                            in 135 until 225 -> android.view.Surface.ROTATION_180
                            in 225 until 315 -> android.view.Surface.ROTATION_90
                            else -> android.view.Surface.ROTATION_0
                        }
                        try {
                            imageCapture.targetRotation = rotation
                        } catch (e: Exception) {
                            // Ignored
                        }
                    }
                }
                orientationEventListener.enable()
                onDispose { orientationEventListener.disable() }
            }

            // Dipasang setelah bingkai foto terukur, dan lagi setiap arah layar berubah
            var bidikMelebar by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(lensFacing, displayRotation, bidikMelebar) {
                if (bidikMelebar == null) return@LaunchedEffect
                if (camera != null) delay(150) // ukuran dan arah berubah bergantian; cukup sekali pasang
                val cameraProvider = withContext(Dispatchers.IO) { cameraProviderFuture.get() }
                bindCamera(cameraProvider)
            }

            // Keadaan GPS (izin, layanan lokasi HP, akurasi) dipakai kapsul GPS dan lembar Lokasi GPS
            val locationManager = remember { context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager }
            val locationOn = remember(currentTimeMillis / 3000L, hasLocationPermission) {
                locationManager?.let { runCatching { androidx.core.location.LocationManagerCompat.isLocationEnabled(it) }.getOrDefault(true) } ?: true
            }
            val gpsQuality = GpsQuality.of(locationDetails, hasLocationPermission, locationOn)

            /** Ambil foto: isi watermark dibekukan saat tombol ditekan, lalu diproses di latar belakang. */
            fun capture() {
                if (isCapturing) return // cegah jepret ganda
                isCapturing = true
                isSaving = true
                shutterFlashKey++
                // Bekukan isi watermark saat tombol ditekan (sama dengan yang tampil di pratinjau)
                val shotTimeMillis = System.currentTimeMillis()
                val shotLocation = locationDetails
                val shotNote = customNote
                val tempFile = File.createTempFile("gps_cam_${System.currentTimeMillis()}", ".jpg", context.cacheDir)
                val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

                imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onError(exc: ImageCaptureException) {
                            Logger.error("Gagal mengambil foto", exc, "KameraGPS")
                            isCapturing = false
                            isSaving = false
                            Toast.makeText(context, "Gagal mengambil foto: ${exc.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }

                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            isCapturing = false
                            scope.launch(Dispatchers.IO) {
                                try {
                                    // Baca dalam ukuran secukupnya (hemat RAM; foto akhir maks. 200 KB)
                                    val bitmap = PhotoCompressor.decodeSampled(tempFile.absolutePath)
                                    val exif = ExifInterface(tempFile.absolutePath)
                                    val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
                                    val matrix = Matrix()
                                    when (orientation) {
                                        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                                        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                                        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                                    }
                                    if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                        matrix.postScale(-1f, 1f) // Mirror selfie
                                    }

                                    if (bitmap != null) {
                                        val rotated = PhotoCompressor.scaleToLongEdge(
                                            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                                        )

                                        val watermarked = WatermarkUtils.applyGpsWatermark(
                                            context = context,
                                            inputBitmap = rotated,
                                            style = selectedStyle,
                                            showDate = showDate,
                                            showHijriDate = showHijriDate,
                                            showTime = showTime,
                                            showLocation = showLocation,
                                            showMap = showMap,
                                            locationDetails = shotLocation,
                                            customNote = shotNote.takeIf { it.isNotBlank() },
                                            showAltitude = showAltitude,
                                            showAccuracy = showAccuracy,
                                            timeMillis = shotTimeMillis
                                        )

                                        val finalBitmap = watermarked

                                        val filename = "KameraGPS_${System.currentTimeMillis()}.jpg"
                                        val contentValues = ContentValues().apply {
                                            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                                            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DCIM + "/Camera")
                                                put(MediaStore.Images.Media.IS_PENDING, 1)
                                            }
                                        }
                                        val resolver = context.contentResolver
                                        val destUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                                        if (destUri != null) {
                                            resolver.openOutputStream(destUri)?.use { out ->
                                                out.write(PhotoCompressor.encodeWithinLimit(finalBitmap))
                                            }

                                            // Injeksi Metadata EXIF standar industri (koordinat GPS, arah kompas, tanggal, agenda)
                                            try {
                                                resolver.openFileDescriptor(destUri, "rw")?.use { pfd ->
                                                    val exifInterface = ExifInterface(pfd.fileDescriptor)
                                                    if (locationDetails.latitude != 0.0 || locationDetails.longitude != 0.0) {
                                                        val gpsLoc = Location("gps").apply {
                                                            latitude = locationDetails.latitude
                                                            longitude = locationDetails.longitude
                                                            altitude = locationDetails.altitude
                                                            accuracy = locationDetails.accuracy
                                                            time = locationDetails.timestampMillis
                                                        }
                                                        exifInterface.setGpsInfo(gpsLoc)
                                                    }

                                                    val nowSdf = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                                                    val nowStr = nowSdf.format(Date())
                                                    exifInterface.setAttribute(ExifInterface.TAG_DATETIME, nowStr)
                                                    exifInterface.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, nowStr)
                                                    exifInterface.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, nowStr)

                                                    val noteText = customNote.ifBlank { "Dokumentasi Kegiatan Penyuluh Agama Kemenag" }
                                                    exifInterface.setAttribute(ExifInterface.TAG_USER_COMMENT, noteText)
                                                    exifInterface.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, noteText)
                                                    exifInterface.setAttribute(ExifInterface.TAG_MAKE, "Penagaya")
                                                    exifInterface.setAttribute(ExifInterface.TAG_MODEL, "Kamera GPS Terpadu")

                                                    exifInterface.saveAttributes()
                                                }
                                            } catch (ex: Exception) {
                                                Logger.warning("Gagal menyematkan EXIF: ${ex.message}", "KameraGPS")
                                            }

                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                contentValues.clear()
                                                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                                                resolver.update(destUri, contentValues, null, null)
                                            }
                                            val thumb = Bitmap.createScaledBitmap(finalBitmap, 128, 128, false)
                                            withContext(Dispatchers.Main) {
                                                lastThumbnail = thumb
                                                lastPhotoUri = destUri
                                                Toast.makeText(context, "Foto Kamera GPS Tersimpan!", Toast.LENGTH_SHORT).show()
                                                onImageCaptured(destUri)
                                            }
                                        }
                                    }
                                } catch (e: Exception) {
                                    Logger.error("Failed to process captured image", e, "KameraGPS")
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Gagal memproses foto: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                } finally {
                                    tempFile.delete()
                                    withContext(Dispatchers.Main) { isSaving = false }
                                }
                            }
                        }
                    }
                )
            }

            val configuration = LocalConfiguration.current
            val isShortCameraScreen = configuration.screenHeightDp < (if (lanskap) 480 else 720)
            val isCompactCameraWidth = if (lanskap) configuration.fontScale > 1.1f && configuration.screenWidthDp - configuration.screenHeightDp * 4 / 3 < 320
                else configuration.screenWidthDp < 360
            val shutterSize = if (lanskap && configuration.screenHeightDp < 340) 56.dp else if (isShortCameraScreen) 68.dp else 76.dp

            KameraTata(
                lanskap = lanskap,
                atas = {
                    KameraBarAtas(
                        lanskap = lanskap,
                        quality = gpsQuality,
                        details = locationDetails,
                        flashMenyala = flashMode == ImageCapture.FLASH_MODE_ON,
                        onGps = { showGpsDetailsDialog = true },
                        onFlash = {
                            flashMode = if (flashMode == ImageCapture.FLASH_MODE_OFF) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                            imageCapture.flashMode = flashMode
                        },
                        onImpor = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    )
                },
                // Bingkai foto (3:4 tegak, 4:3 lanskap): gambar kamera + pratinjau watermark
                bidik = {
                    var focusPoint by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
                    var focusKey by remember { mutableIntStateOf(0) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .onSizeChanged { if (it.width > 0 && it.height > 0) bidikMelebar = it.width > it.height }
                    ) {
                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        camera?.let { cam ->
                                            val curZoom = cam.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                                            val newZoom = (curZoom * zoom).coerceIn(
                                                cam.cameraInfo.zoomState.value?.minZoomRatio ?: 1f,
                                                cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
                                            )
                                            cam.cameraControl.setZoomRatio(newZoom)
                                        }
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        focusPoint = offset
                                        focusKey++
                                        camera?.let { cam ->
                                            val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                                            val action = FocusMeteringAction.Builder(point).build()
                                            cam.cameraControl.startFocusAndMetering(action)
                                        }
                                    }
                                }
                        )

                        // PRATINJAU WATERMARK: digambar dengan fungsi yang SAMA PERSIS dengan hasil jepretan
                        // (WatermarkUtils.drawTimemark) di atas bingkai foto, hanya beda skala.
                        val minuteKey = currentTimeMillis / 60_000L
                        val previewContent = remember(locationDetails, minuteKey, customNote, showMap, showDate, showTime, showLocation) {
                            WatermarkUtils.buildTimemarkContent(
                                locationDetails = locationDetails,
                                timeMillis = currentTimeMillis,
                                showDate = showDate,
                                showTime = showTime,
                                showLocation = showLocation,
                                showMap = showMap,
                                customNote = customNote
                            )
                        }
                        var watermarkBounds by remember { mutableStateOf(android.graphics.RectF()) }
                        TimemarkWatermarkOverlay(
                            content = previewContent,
                            style = selectedStyle,
                            typeface = watermarkTypeface,
                            modifier = Modifier.fillMaxSize(),
                            scene = { glassScene.value },
                            onBounds = { if (it != watermarkBounds) watermarkBounds = it }
                        )
                        // Ketuk watermark untuk mengisi catatan; ketuk di luar watermark untuk memfokuskan kamera
                        if (!watermarkBounds.isEmpty) {
                            val density = LocalDensity.current
                            with(density) {
                                Box(
                                    modifier = Modifier
                                        .offset(watermarkBounds.left.toDp(), watermarkBounds.top.toDp())
                                        .size(watermarkBounds.width().toDp(), watermarkBounds.height().toDp())
                                        .clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) { showNoteDialog = true }
                                        .semantics { contentDescription = "Watermark foto. Ketuk untuk mengubah catatan" }
                                )
                            }
                        }
                        // Lingkaran fokus di titik yang diketuk
                        focusPoint?.let { p ->
                            val ring = remember(focusKey) { androidx.compose.animation.core.Animatable(1.35f) }
                            val ringAlpha = remember(focusKey) { androidx.compose.animation.core.Animatable(1f) }
                            LaunchedEffect(focusKey) {
                                ring.animateTo(1f, tween(220))
                                delay(650)
                                ringAlpha.animateTo(0f, tween(250))
                                focusPoint = null
                            }
                            val density = LocalDensity.current
                            val ringSize = 64.dp
                            val half = with(density) { (ringSize / 2).toPx() }
                            Box(
                                modifier = Modifier
                                    .offset { androidx.compose.ui.unit.IntOffset((p.x - half).toInt(), (p.y - half).toInt()) }
                                    .size(ringSize)
                                    .scale(ring.value)
                                    .graphicsLayer { alpha = ringAlpha.value }
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                        // Kilatan singkat saat tombol jepret ditekan
                        if (shutterFlashKey > 0) {
                            val flash = remember(shutterFlashKey) { androidx.compose.animation.core.Animatable(0.55f) }
                            LaunchedEffect(shutterFlashKey) { flash.animateTo(0f, tween(220)) }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = flash.value }
                                    .background(Color.White)
                            )
                        }
                    }
                },
                kontrol = {
                    // Zoom sesuai kemampuan lensa perangkat; ikut berubah saat dicubit
                    val zoomState by (camera?.cameraInfo?.zoomState ?: androidx.lifecycle.MutableLiveData(null)).observeAsState()
                    val minZoom = zoomState?.minZoomRatio ?: 1f
                    val maxZoom = zoomState?.maxZoomRatio ?: 1f
                    val currentZoom = zoomState?.zoomRatio ?: 1f
                    val presets = listOf(minZoom, 1f, 2f, 5f).filter { it in minZoom..maxZoom }.distinct().sorted()
                    KameraKontrol(
                        lanskap = lanskap,
                        pendek = isShortCameraScreen,
                        gaya = if (isCompactCameraWidth) "Gaya" else selectedStyle.title,
                        catatan = customNote,
                        onGaya = { showStyleSheet = true },
                        onCatatan = { showNoteDialog = true },
                        zoom = { ZoomSegments(presets, currentZoom) { camera?.cameraControl?.setZoomRatio(it) } },
                        galeri = {
                            GalleryThumb(lastThumbnail, isSaving) {
                                // Buka foto terakhir bila ada; bila belum ada, buka galeri
                                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                    val uri = lastPhotoUri
                                    if (uri != null) setDataAndType(uri, "image/jpeg") else type = "image/*"
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Tidak dapat membuka galeri", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        rana = { ShutterButton(busy = isCapturing, size = shutterSize) { capture() } },
                        gantiKamera = {
                            SwitchCameraButton {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                            }
                        }
                    )
                }
            )

            if (showStyleSheet) {
                val sheetContent = remember(locationDetails, currentTimeMillis / 60_000L, customNote, showMap, showDate, showTime, showLocation) {
                    WatermarkUtils.buildTimemarkContent(
                        locationDetails = locationDetails,
                        timeMillis = currentTimeMillis,
                        showDate = showDate,
                        showTime = showTime,
                        showLocation = showLocation,
                        showMap = showMap,
                        customNote = customNote
                    )
                }
                WatermarkStyleSheet(
                    selected = selectedStyle,
                    content = sheetContent,
                    typeface = watermarkTypeface,
                    onSelect = {
                        selectedStyle = it
                        cameraPrefs.edit().putString("gaya_bingkai", it.id).apply()
                        showStyleSheet = false
                    },
                    onDismiss = { showStyleSheet = false }
                )
            }

            if (showNoteDialog) {
                NoteSheet(
                    initial = customNote,
                    onSave = { customNote = it; showNoteDialog = false },
                    onDismiss = { showNoteDialog = false }
                )
            }

            if (showGpsDetailsDialog) {
                LocationSheet(
                    details = locationDetails,
                    quality = gpsQuality,
                    rtRwSaved = correction != null,
                    nowMillis = currentTimeMillis,
                    onRtRw = { number ->
                        if (number == null) com.penagaya.util.RtRwStore.remove(context, gps.latitude, gps.longitude)
                        else com.penagaya.util.RtRwStore.save(context, gps.latitude, gps.longitude, number)
                        rtRwStoreVersion++
                    },
                    onFixLocation = {
                        if (!hasLocationPermission) locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        else runCatching {
                            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    onDismiss = { showGpsDetailsDialog = false }
                )
            }


        }
    } else {
        val activity = remember(context) {
            var c: android.content.Context? = context
            while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
            c as? android.app.Activity
        }
        CameraPermissionScreen(
            permanentlyDenied = cameraAsked && activity != null &&
                !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA),
            onRequest = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            },
            onBack = onNavigateBack
        )
    }
}



/**
 * Salinan kecil isi pratinjau kamera, untuk latar kaca watermark. Dibaca langsung dalam ukuran kecil dari TextureView milik
 * PreviewView (PreviewView.getBitmap menyalin ukuran penuh dan terlalu berat bila berulang), lalu diletakkan seperti
 * tampilannya di layar. Dipanggil dari thread utama.
 */
private class PreviewGrabber {
    private var raw: Bitmap? = null

    fun grab(view: PreviewView): Bitmap? = try {
        val tv = (0 until view.childCount).firstNotNullOfOrNull { view.getChildAt(it) as? android.view.TextureView }
        if (tv == null || !tv.isAvailable || tv.width <= 0 || tv.height <= 0 || view.width <= 0 || view.height <= 0) null else {
            val k = 240f / minOf(tv.width, tv.height)
            val rw = (tv.width * k).toInt().coerceAtLeast(1); val rh = (tv.height * k).toInt().coerceAtLeast(1)
            val small = raw?.takeIf { it.width == rw && it.height == rh } ?: Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888).also { raw = it }
            tv.getBitmap(small)
            val s = 240f / minOf(view.width, view.height)
            val out = Bitmap.createBitmap((view.width * s).toInt(), (view.height * s).toInt(), Bitmap.Config.ARGB_8888)
            // Urutan yang sama dengan tampilan: koreksi arah layar, lalu skala dan letak TextureView di dalam PreviewView
            val m = android.graphics.Matrix().apply {
                setScale(tv.width.toFloat() / rw, tv.height.toFloat() / rh)
                postConcat(tv.getTransform(null))
                postConcat(tv.matrix)
                postTranslate(tv.left.toFloat(), tv.top.toFloat())
                postScale(s, s)
            }
            android.graphics.Canvas(out).drawBitmap(small, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
            out
        }
    } catch (e: Exception) {
        null // Kaca memakai latar terakhir, atau panel gelap polos
    }
}

/**
 * Pratinjau watermark Timemark: menggambar dengan WatermarkUtils.drawTimemark, fungsi yang sama
 * dengan yang dipakai pada hasil jepretan, sehingga pratinjau = foto (hanya beda resolusi).
 * [modifier] harus berukuran sama dengan bingkai foto (viewfinder 3:4).
 */
@Composable
internal fun TimemarkWatermarkOverlay(
    content: WatermarkUtils.TimemarkContent,
    modifier: Modifier = Modifier,
    style: GpsWatermarkStyle = GpsWatermarkStyle.DEFAULT,
    typeface: android.graphics.Typeface? = null,
    scene: () -> com.penagaya.util.GlassScene? = { null },
    onBounds: (android.graphics.RectF) -> Unit = {}
) {
    val context = LocalContext.current
    val tf = typeface ?: remember { com.penagaya.util.WatermarkFonts.get(context) }
    Canvas(modifier = modifier) {
        val bounds = WatermarkUtils.drawTimemark(
            canvas = drawContext.canvas.nativeCanvas,
            width = size.width.toInt(),
            height = size.height.toInt(),
            content = content,
            style = style,
            typeface = tf,
            scene = scene()
        )
        onBounds(bounds)
    }
}

/**
 * Lembar pilihan gaya bingkai. Tiap kartu menampilkan contoh nyata yang digambar dengan mesin yang sama
 * dengan pratinjau dan foto, memakai isi watermark saat ini.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WatermarkStyleSheet(
    selected: GpsWatermarkStyle,
    content: WatermarkUtils.TimemarkContent,
    typeface: android.graphics.Typeface,
    onSelect: (GpsWatermarkStyle) -> Unit,
    onDismiss: () -> Unit
) {
    // Tanpa posisi setengah terbuka dan tanpa efek tarik-lentur di dalam lembar: saat lembar penuh diturunkan pelan,
    // isi yang bisa digulir tidak lagi bergantian dengan gerak lembar (penyebab lembar memantul).
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0F1A1C),
        contentColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.3f)) }
    ) {
        // Tinggi lembar tetap setengah layar. Daftar gaya digulir di dalamnya; gulirannya tidak diteruskan ke lembar,
        // jadi lembar hanya bergerak lewat pegangan di atas (tarik ke bawah untuk menutup) atau ketuk di luar.
        val keepInside = androidx.compose.runtime.remember {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                override fun onPostScroll(
                    consumed: androidx.compose.ui.geometry.Offset,
                    available: androidx.compose.ui.geometry.Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
                ) = available
                override suspend fun onPostFling(
                    consumed: androidx.compose.ui.unit.Velocity,
                    available: androidx.compose.ui.unit.Velocity
                ) = available
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalOverscrollFactory provides null) {
            WatermarkStylePicker(
                selected = selected,
                content = content,
                typeface = typeface,
                onSelect = onSelect,
                modifier = Modifier
                    .fillMaxHeight(if (lanskapPendek()) 0.9f else 0.5f)
                    .navigationBarsPadding()
                    .nestedScroll(keepInside)
                    .verticalScroll(rememberScrollState())
            )
        }
    }
}

/** Isi lembar pilihan gaya (dipisah agar bisa diuji tangkapan layar). */
@Composable
internal fun WatermarkStylePicker(
    selected: GpsWatermarkStyle,
    content: WatermarkUtils.TimemarkContent,
    typeface: android.graphics.Typeface,
    onSelect: (GpsWatermarkStyle) -> Unit,
    modifier: Modifier = Modifier
) {
        val sample = remember { com.penagaya.util.WatermarkGlass.sample() }
        val sampleScene = remember { com.penagaya.util.WatermarkGlass.scene(sample) }
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                .semantics { paneTitle = "Gaya bingkai foto" },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GpsWatermarkStyle.values().forEach { style ->
                val isSelected = style == selected
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color.White.copy(alpha = if (isSelected) 0.07f else 0.03f))
                        .border(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.10f),
                            shape
                        )
                        .clickable { onSelect(style) }
                        .semantics { contentDescription = "${style.title}. ${style.subtitle}" }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Contoh: bagian bawah bingkai 3:4 di atas latar contoh yang sama untuk ketiga gaya
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2.05f)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        val fullH = size.width * 4f / 3f
                        val native = drawContext.canvas.nativeCanvas
                        native.save()
                        native.translate(0f, size.height - fullH)
                        native.drawBitmap(sample, null, android.graphics.RectF(0f, 0f, size.width, fullH), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                        WatermarkUtils.drawTimemark(native, size.width.toInt(), fullH.toInt(), content, style, typeface, sampleScene)
                        native.restore()
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(style.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                if (style == GpsWatermarkStyle.DEFAULT) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Bawaan",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF5EEAD4),
                                        modifier = Modifier
                                            .background(Color(0x332DD4BF), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(style.subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.62f))
                        }
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Dipilih", tint = Color(0xFF2DD4BF), modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
}
