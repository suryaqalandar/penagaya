package com.penagaya.ui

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.penagaya.util.Logger
import com.penagaya.util.WatermarkUtils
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

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasLocationPermission = granted }
    )

    // Watermark & Style State
    var selectedStyle by remember { mutableStateOf(GpsWatermarkStyle.TIMEMARK_CLASSIC) }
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

    // GPS Engine Instance
    val gpsHelper = remember { GpsLocationHelper(context) }
    val locationDetails by gpsHelper.locationDetails.collectAsState()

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
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val bitmap = BitmapFactory.decodeStream(inputStream)
                        inputStream?.close()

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
                            val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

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
                                    watermarked.compress(Bitmap.CompressFormat.JPEG, 98, outStream)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    contentValues.clear()
                                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                                    resolver.update(destUri, contentValues, null, null)
                                }
                                val thumb = Bitmap.createScaledBitmap(watermarked, 128, 128, false)
                                withContext(Dispatchers.Main) {
                                    lastThumbnail = thumb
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
                    Rational(3, 4),
                    rotation
                ).setScaleType(ViewPort.FIT).build()

                val useCaseGroup = UseCaseGroup.Builder()
                    .setViewPort(viewPort)
                    .addUseCase(preview)
                    .addUseCase(imageCapture)
                    .build()

                try {
                    provider.unbindAll()
                    camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        useCaseGroup
                    )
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

            LaunchedEffect(lensFacing) {
                val cameraProvider = withContext(Dispatchers.IO) { cameraProviderFuture.get() }
                bindCamera(cameraProvider)
            }

            val viewfinderBlur by animateDpAsState(
                targetValue = if (showNoteDialog || showGpsDetailsDialog) 18.dp else 0.dp,
                label = "viewfinderBlur"
            )

            // Animation for top GPS pulsing dot and action button glow
            val uiPulseTransition = rememberInfiniteTransition(label = "uiPulse")
            val gpsPulseScale by uiPulseTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.45f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1100),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "gpsPulseScale"
            )
            val gpsPulseAlpha by uiPulseTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 0.95f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1100),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "gpsPulseAlpha"
            )
            val pencilBounce by uiPulseTransition.animateFloat(
                initialValue = -1.2f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1300),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pencilBounce"
            )

            val configuration = LocalConfiguration.current
            val isShortCameraScreen = configuration.screenHeightDp < 720
            val isCompactCameraWidth = configuration.screenWidthDp < 360
            val cameraElementSpacing = if (isShortCameraScreen) 6.dp else 10.dp
            val shutterSize = if (isShortCameraScreen) 70.dp else 82.dp
            val sideButtonSize = if (isShortCameraScreen) 46.dp else 54.dp

            // Main Camera Screen Layout (Top Bar -> Viewfinder -> Bottom Controls)
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Top Control Bar (Positioned safely below status bar with proportional spacing)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            top = if (isShortCameraScreen) 6.dp else 12.dp,
                            start = if (isCompactCameraWidth) 10.dp else 14.dp,
                            end = if (isCompactCameraWidth) 10.dp else 14.dp,
                            bottom = if (isShortCameraScreen) 6.dp else 10.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Back button (Frosted Glass Circular Button)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .bouncePress()
                            .shadow(8.dp, CircleShape, spotColor = Color.Black)
                            .background(Color(0x990F172A), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clip(CircleShape)
                            .clickable(onClick = onNavigateBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // GPS Status & Accuracy Pill (Glassmorphic Capsule with Pulsing GPS Indicator)
                    val isCoarse = locationDetails.hasFix && locationDetails.accuracy > 20f
                    val gpsAccentColor = when {
                        !locationDetails.hasFix -> Color(0xFFF59E0B)
                        isCoarse -> Color(0xFFF97316)
                        else -> Color(0xFF10B981)
                    }

                    Surface(
                        onClick = { showGpsDetailsDialog = true },
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.2.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    gpsAccentColor.copy(alpha = 0.9f),
                                    Color(0xFF34D399).copy(alpha = 0.5f),
                                    gpsAccentColor.copy(alpha = 0.9f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .height(38.dp)
                            .bouncePress()
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(22.dp),
                                spotColor = gpsAccentColor.copy(alpha = 0.4f),
                                ambientColor = Color.Black
                            )
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE60F172A),
                                        Color(0xF0062E24),
                                        Color(0xE60F172A)
                                    )
                                ),
                                RoundedCornerShape(22.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            // Pulsing GPS Connectivity Indicator
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .scale(gpsPulseScale)
                                        .background(
                                            gpsAccentColor.copy(alpha = gpsPulseAlpha * 0.4f),
                                            CircleShape
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(gpsAccentColor, CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = when {
                                    !locationDetails.hasFix -> "Mencari GPS..."
                                    isCoarse -> "⚠️ Akurasi Kasar (±${locationDetails.accuracy.toInt()}m)"
                                    else -> {
                                        val acc = if (locationDetails.accuracy > 0) "±${locationDetails.accuracy.toInt()}m" else "Terkunci"
                                        if (locationDetails.headingDegrees > 0f) "GPS ($acc) • ${locationDetails.headingDegrees.toInt()}°" else "GPS ($acc)"
                                    }
                                },
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(13.5.dp)
                            )
                        }
                    }

                    // Action buttons (Flash, Import, Settings in Sleek Frosted Glass Circular Badges)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Flash Toggle
                        val isFlashOn = flashMode == ImageCapture.FLASH_MODE_ON
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .bouncePress()
                                .shadow(6.dp, CircleShape, spotColor = if (isFlashOn) Color(0xFFFBBF24) else Color.Black)
                                .background(
                                    if (isFlashOn) Color(0xCC78350F) else Color(0x990F172A),
                                    CircleShape
                                )
                                .border(
                                    1.dp,
                                    if (isFlashOn) Color(0xFFFDE047) else Color.White.copy(alpha = 0.22f),
                                    CircleShape
                                )
                                .clip(CircleShape)
                                .clickable {
                                    flashMode = if (flashMode == ImageCapture.FLASH_MODE_OFF) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                                    imageCapture.flashMode = flashMode
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Flash",
                                tint = if (isFlashOn) Color(0xFFFDE047) else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Import Photo
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .bouncePress()
                                .shadow(6.dp, CircleShape, spotColor = Color.Black)
                                .background(Color(0x990F172A), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .clip(CircleShape)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AddPhotoAlternate,
                                contentDescription = "Import",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                    }
                }

                // 2. Center 3:4 Viewfinder Box (Camera Stream + Pinned Live Watermark)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val availableW = maxWidth
                    val availableH = maxHeight
                    val maxWFromH = availableH * (3f / 4f)
                    val vfWidth = if (availableW < maxWFromH) availableW else maxWFromH
                    val vfHeight = vfWidth * (4f / 3f)

                    Box(
                        modifier = Modifier
                            .size(vfWidth, vfHeight)
                            .clipToBounds()
                    ) {
                        AndroidView(
                            factory = {
                                previewView.apply {
                                    post {
                                        scope.launch {
                                            try {
                                                val provider = withContext(Dispatchers.IO) { cameraProviderFuture.get() }
                                                bindCamera(provider)
                                            } catch (e: Exception) {
                                                // Ignored
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(viewfinderBlur)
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
                                        camera?.let { cam ->
                                            val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                                            val action = FocusMeteringAction.Builder(point).build()
                                            cam.cameraControl.startFocusAndMetering(action)
                                        }
                                    }
                                }
                        )

                        // LIVE WYSIWYG WATERMARK PREVIEW (PINNED TO EXACT BOTTOM OF 3:4 VIEWPORT)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .clickable { showNoteDialog = true }
                        ) {
                            LiveWatermarkCardPreview(
                                locationDetails = locationDetails,
                                timeMillis = currentTimeMillis,
                                customNote = customNote,
                                showMap = showMap,
                                showDate = showDate,
                                showTime = showTime,
                                showLocation = showLocation
                            )
                        }
                    }
                }

                // 3. Bottom Controls Overlay (Always positioned cleanly below the viewfinder)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(
                            top = if (isShortCameraScreen) 6.dp else 10.dp,
                            bottom = if (isShortCameraScreen) 8.dp else 16.dp,
                            start = if (isCompactCameraWidth) 10.dp else 14.dp,
                            end = if (isCompactCameraWidth) 10.dp else 14.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cameraElementSpacing)
                ) {

                // Quick Note Action Bar (Sleek, Clean & Crisp Capsule)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val noteHasContent = customNote.isNotBlank()
                    val pillShape = CircleShape

                    Box(
                        modifier = Modifier
                            .bouncePress()
                            .shadow(
                                elevation = 8.dp,
                                shape = pillShape,
                                spotColor = if (noteHasContent) Color(0xFF10B981).copy(alpha = 0.5f) else Color.Black
                            )
                            .clip(pillShape)
                            .background(
                                if (noteHasContent) {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xF0004D38), Color(0xF0065F46), Color(0xF0004D38))
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xD90B1319), Color(0xE60A2A20), Color(0xD90B1319))
                                    )
                                }
                            )
                            .border(
                                1.dp,
                                if (noteHasContent) Color(0xFF34D399) else Color(0xFF10B981).copy(alpha = 0.7f),
                                pillShape
                            )
                            .clickable { showNoteDialog = true }
                            .padding(horizontal = 16.dp, vertical = 7.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = if (noteHasContent) Color(0xFF34D399) else Color(0xFFFDE047),
                                modifier = Modifier
                                    .size(13.dp)
                                    .offset(y = pencilBounce.dp)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = if (noteHasContent) "Catatan: $customNote" else if (isCompactCameraWidth) "Tambah Catatan..." else "Tambah Catatan Kegiatan / Agenda...",
                                color = Color.White,
                                fontSize = if (isCompactCameraWidth) 11.sp else 11.5.sp,
                                fontWeight = if (noteHasContent) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (noteHasContent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                        .clickable { customNote = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Hapus Catatan",
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Zoom Bar (Sleek Glassmorphic Floating Pills)
                val zoomState by (camera?.cameraInfo?.zoomState ?: androidx.lifecycle.MutableLiveData(null)).observeAsState()
                val minZoom = zoomState?.minZoomRatio ?: 1f
                val maxZoom = zoomState?.maxZoomRatio ?: 1f
                val currentZoom = zoomState?.zoomRatio ?: 1f
                val potentialZooms = listOf(minZoom, 1f, 2f, 5f).filter { it in minZoom..maxZoom }.distinct().sorted()

                if (potentialZooms.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        potentialZooms.forEach { zLevel ->
                            val isSelected = kotlin.math.abs(currentZoom - zLevel) < 0.1f
                            val zoomShape = CircleShape
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(36.dp)
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .shadow(6.dp, zoomShape, spotColor = Color(0xFF10B981))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFF006C50), Color(0xFF10B981))
                                                    ),
                                                    zoomShape
                                                )
                                                .border(1.2.dp, Color(0xFF6EE7B7), zoomShape)
                                        } else {
                                            Modifier
                                                .background(Color(0x990F172A), zoomShape)
                                                .border(1.dp, Color.White.copy(alpha = 0.2f), zoomShape)
                                        }
                                    )
                                    .clip(zoomShape)
                                    .clickable { camera?.cameraControl?.setZoomRatio(zLevel) },
                                contentAlignment = Alignment.Center
                            ) {
                                val label = if (zLevel % 1f == 0f) "${zLevel.toInt()}x" else "${String.format(Locale.US, "%.1f", zLevel)}x"
                                Text(
                                    label,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                                )
                            }
                        }
                    }
                }


                // Bottom Controls (Gallery, Shutter Button, Switch Camera)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    // Gallery Button (Recent Photo Thumbnail / Soft Illuminated Circular Backing)
                    Box(
                        modifier = Modifier
                            .size(sideButtonSize)
                            .bouncePress()
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                spotColor = Color(0xFF10B981).copy(alpha = 0.35f),
                                ambientColor = Color.Black
                            )
                            .background(Color(0x990F172A), CircleShape)
                            .border(
                                1.8.dp,
                                Brush.sweepGradient(
                                    listOf(
                                        Color.White,
                                        Color(0xFF10B981),
                                        Color.White.copy(alpha = 0.4f),
                                        Color.White
                                    )
                                ),
                                CircleShape
                            )
                            .clip(CircleShape)
                            .clickable {
                                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                    type = "image/*"
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Tidak dapat membuka galeri", Toast.LENGTH_SHORT).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (lastThumbnail != null) {
                            Image(
                                bitmap = lastThumbnail!!.asImageBitmap(),
                                contentDescription = "Galeri",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Filled.Image, contentDescription = "Galeri", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }

                    // Shutter Button (Glowing White & Metallic Ring)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(shutterSize)
                            .bouncePress(enabled = !isCapturing)
                            .shadow(
                                elevation = 16.dp,
                                shape = CircleShape,
                                spotColor = Color(0xFF10B981).copy(alpha = 0.45f),
                                ambientColor = Color.White
                            )
                            .clickable(enabled = !isCapturing) {
                                isCapturing = true
                                val tempFile = File.createTempFile("gps_cam_${System.currentTimeMillis()}", ".jpg", context.cacheDir)
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

                                imageCapture.takePicture(
                                    outputOptions,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onError(exc: ImageCaptureException) {
                                            Logger.error("Gagal mengambil foto", exc, "KameraGPS")
                                            isCapturing = false
                                            Toast.makeText(context, "Gagal mengambil foto: ${exc.localizedMessage}", Toast.LENGTH_SHORT).show()
                                        }

                                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                            isCapturing = false
                                            scope.launch(Dispatchers.IO) {
                                                try {
                                                    val bitmap = BitmapFactory.decodeFile(tempFile.absolutePath)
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
                                                        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)

                                                        val watermarked = WatermarkUtils.applyGpsWatermark(
                                                            context = context,
                                                            inputBitmap = rotated,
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

                                                        val finalBitmap = watermarked
                                                        val jpegQuality = 95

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
                                                                finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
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
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        // Outer Metallic Gradient Ring
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Transparent, CircleShape)
                                .border(
                                    4.5.dp,
                                    Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFFFFFFF),
                                            Color(0xFF94A3B8),
                                            Color(0xFFFFFFFF),
                                            Color(0xFF64748B),
                                            Color(0xFFFFFFFF)
                                        )
                                    ),
                                    CircleShape
                                )
                        )
                        // Inner Glowing White Shutter Core
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .shadow(8.dp, CircleShape, spotColor = Color.White)
                                .background(
                                    if (isCapturing) Color.LightGray else Color.White,
                                    CircleShape
                                )
                                .border(1.5.dp, Color(0xFFCBD5E1), CircleShape)
                        )
                    }

                    // Switch Camera Lens Button (Soft Illuminated Circular Backing)
                    Box(
                        modifier = Modifier
                            .size(sideButtonSize)
                            .bouncePress()
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                spotColor = Color(0xFF10B981).copy(alpha = 0.35f),
                                ambientColor = Color.Black
                            )
                            .background(Color(0x990F172A), CircleShape)
                            .border(
                                1.8.dp,
                                Brush.sweepGradient(
                                    listOf(
                                        Color.White,
                                        Color(0xFF10B981),
                                        Color.White.copy(alpha = 0.4f),
                                        Color.White
                                    )
                                ),
                                CircleShape
                            )
                            .clip(CircleShape)
                            .clickable {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Cameraswitch,
                            contentDescription = "Putar Kamera",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            }

            // --- NOTE INPUT DIALOG (MODERN & INTUITIF - DRIBBBLE / BEHANCE REDESIGN) ---
            if (showNoteDialog) {
                var tempNote by remember { mutableStateOf(customNote) }
                var userTemplates by remember { mutableStateOf(GpsTemplateManager.getCustomTemplates(context)) }
                Dialog(
                    onDismissRequest = { showNoteDialog = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .wrapContentHeight()
                            .shadow(
                                elevation = 20.dp,
                                shape = RoundedCornerShape(28.dp),
                                spotColor = Color(0xFF006C50).copy(alpha = 0.25f),
                                ambientColor = Color(0xFF006C50).copy(alpha = 0.12f)
                            ),
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFFFCFDFD),
                        border = BorderStroke(1.2.dp, Color(0xFF10B981).copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp)
                        ) {
                            // Header Icon & Title & Close Button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Glowing circular gradient badge in mint/emerald
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = CircleShape,
                                            spotColor = Color(0xFF10B981).copy(alpha = 0.45f)
                                        )
                                        .background(
                                            brush = Brush.linearGradient(
                                                listOf(Color(0xFFE6F4EA), Color(0xFFA7F3D0), Color(0xFF6EE7B7))
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color(0xFF006C50),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Catatan / Keterangan Kegiatan",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Spacious Modern Text Input Field
                            OutlinedTextField(
                                value = tempNote,
                                onValueChange = { tempNote = it },
                                placeholder = {
                                    Text(
                                        "Penyuluhan Agama di Majelis Binaan Al-Falah, Penitikan Tanah Wakaf...",
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF94A3B8),
                                        lineHeight = 18.sp
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                maxLines = 4,
                                shape = RoundedCornerShape(18.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF006C50),
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    cursorColor = Color(0xFF006C50),
                                    focusedContainerColor = Color(0xFFF8FAFC),
                                    unfocusedContainerColor = Color(0xFFF8FAFC)
                                ),
                                trailingIcon = {
                                    if (tempNote.isNotBlank()) {
                                        IconButton(onClick = { tempNote = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Hapus teks",
                                                tint = Color(0xFF94A3B8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            )

                            // Helper text & Counter
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Maksimal 3-4 baris ringkas",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${tempNote.length} karakter",
                                    fontSize = 11.sp,
                                    color = if (tempNote.length > 120) Color(0xFFDC2626) else Color(0xFF64748B),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Simpan ke Template Saya Button (jika teks diisi dan belum ada di template)
                            if (tempNote.isNotBlank() && !userTemplates.contains(tempNote.trim())) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            val trimmed = tempNote.trim()
                                            GpsTemplateManager.addCustomTemplate(context, trimmed)
                                            userTemplates = GpsTemplateManager.getCustomTemplates(context)
                                            Toast.makeText(context, "Disimpan ke Template Saya!", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF006C50)),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+ Simpan ke Template Saya", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Template Kustom Tersimpan Pengguna (jika ada)
                            if (userTemplates.isNotEmpty()) {
                                Text(
                                    "⭐ Template Saya:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF006C50)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    userTemplates.forEach { text ->
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = Color(0xFFECFDF5),
                                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                                            modifier = Modifier.clickable {
                                                tempNote = if (tempNote.isBlank()) text else "$tempNote, $text"
                                            }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = Color(0xFFD97706),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(text, fontSize = 11.sp, color = Color(0xFF065F46), fontWeight = FontWeight.SemiBold)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Hapus",
                                                    tint = Color(0xFFEF4444),
                                                    modifier = Modifier
                                                        .size(13.dp)
                                                        .clickable {
                                                            GpsTemplateManager.removeCustomTemplate(context, text)
                                                            userTemplates = GpsTemplateManager.getCustomTemplates(context)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            // Interactive Recommendation Chips (Rekomendasi)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp, 12.dp)
                                        .background(Color(0xFF006C50), RoundedCornerShape(2.dp))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Rekomendasi:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF006C50),
                                    letterSpacing = 0.2.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val suggestions = listOf(
                                    "Penyuluhan Agama",
                                    "Penitikan Tanah Wakaf",
                                    "Bimbingan Perkawinan (Bimwin)",
                                    "Penyuluhan Lintas Sektoral",
                                    "Pengabdian Masyarakat",
                                    "Bimbingan Kemasjidan",
                                    "Konsultasi Masyarakat",
                                    "Konsultasi BP4",
                                    "Kunjungan Tokoh Agama"
                                )
                                suggestions.forEach { text ->
                                    val isSelected = tempNote.contains(text)
                                    Surface(
                                        onClick = {
                                            tempNote = if (tempNote.isBlank()) {
                                                text
                                            } else if (tempNote.contains(text)) {
                                                tempNote
                                            } else {
                                                "$tempNote, $text"
                                            }
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isSelected) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                                        border = BorderStroke(
                                            1.1.dp,
                                            if (isSelected) Color(0xFF10B981) else Color(0xFFE2E8F0)
                                        ),
                                        shadowElevation = if (isSelected) 1.dp else 0.dp
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF006C50),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = text,
                                                fontSize = 11.5.sp,
                                                color = if (isSelected) Color(0xFF006C50) else Color(0xFF334155),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            // Action buttons with modern pill styling
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tempNote.isNotBlank() || customNote.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            tempNote = ""
                                            customNote = ""
                                            showNoteDialog = false
                                        },
                                        colors = ButtonDefaults.textButtonColors(
                                            contentColor = Color(0xFFDC2626)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kosongkan", fontSize = 12.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                // Batal pill button
                                Surface(
                                    onClick = { showNoteDialog = false },
                                    shape = CircleShape,
                                    color = Color(0xFFF1F5F9),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    ) {
                                        Text(
                                            "Batal",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF475569)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Simpan pill button with rich glowing gradient
                                Box(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = CircleShape,
                                            spotColor = Color(0xFF059669),
                                            ambientColor = Color(0xFF006C50)
                                        )
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                listOf(Color(0xFF006C50), Color(0xFF059669), Color(0xFF10B981))
                                            ),
                                            shape = CircleShape
                                        )
                                        .clip(CircleShape)
                                        .clickable {
                                            customNote = tempNote.trim()
                                            showNoteDialog = false
                                        }
                                        .padding(horizontal = 22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Simpan",
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.3.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // --- GPS ACCURACY DETAILS DIALOG (DRIBBBLE / BEHANCE REDESIGN) ---
            if (showGpsDetailsDialog) {
                Dialog(
                    onDismissRequest = { showGpsDetailsDialog = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .wrapContentHeight()
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(26.dp),
                                spotColor = Color(0xFF006C50).copy(alpha = 0.35f),
                                ambientColor = Color(0xFF006C50).copy(alpha = 0.15f)
                            ),
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0xFFFCFDFD),
                        border = BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF10B981).copy(alpha = 0.6f),
                                    Color(0xFF006C50).copy(alpha = 0.25f),
                                    Color(0xFF38BDF8).copy(alpha = 0.35f)
                                )
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Header Area: Glowing circular gradient badge in mint/emerald
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        spotColor = Color(0xFF10B981).copy(alpha = 0.45f)
                                    )
                                    .background(
                                        brush = Brush.linearGradient(
                                            listOf(Color(0xFFE6F4EA), Color(0xFFA7F3D0), Color(0xFF6EE7B7))
                                        ),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF006C50),
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Informasi Satelit & Lokasi GPS",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = "Telemetri presisi dokumentasi & presensi lapangan Indonesia",
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Structured Data Layout (Separated Rounded Micro-Cards)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 380.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val isFix = locationDetails.hasFix
                                val signalText = if (isFix) "Terkunci (Sangat Presisi)" else "Mencari Satelit..."
                                val hijriText = WatermarkUtils.getHijriDate(System.currentTimeMillis())

                                // Status Sinyal Hero Micro-Card
                                GpsDetailMicroCard(
                                    icon = Icons.Default.GpsFixed,
                                    label = "Status Sinyal",
                                    value = signalText,
                                    valueColor = if (isFix) Color(0xFF059669) else Color(0xFFD97706),
                                    isHighlighted = isFix
                                )

                                // Grid Row 1: Akurasi & Arah / Kompas
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val accStr = if (locationDetails.accuracy > 0) "±${String.format(Locale.US, "%.1f", locationDetails.accuracy)} meter" else "-"
                                    val compassStr = if (locationDetails.headingDegrees > 0f) "${locationDetails.headingDegrees.toInt()}° (${locationDetails.headingDirection})" else "-"

                                    GpsDetailMicroCard(
                                        icon = Icons.Default.GpsFixed,
                                        label = "Akurasi",
                                        value = accStr,
                                        valueColor = if (locationDetails.accuracy in 0.1f..15f) Color(0xFF059669) else Color(0xFF0F172A),
                                        modifier = Modifier.weight(1f)
                                    )
                                    GpsDetailMicroCard(
                                        icon = Icons.Default.Explore,
                                        label = "Arah / Kompas",
                                        value = compassStr,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Grid Row 2: Kalender Hijriah & Zona Waktu
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GpsDetailMicroCard(
                                        icon = Icons.Default.CalendarMonth,
                                        label = "Kalender Hijriah",
                                        value = hijriText.ifEmpty { "-" },
                                        valueColor = Color(0xFFB45309),
                                        modifier = Modifier.weight(1f)
                                    )
                                    GpsDetailMicroCard(
                                        icon = Icons.Default.Schedule,
                                        label = "Zona Waktu",
                                        value = locationDetails.timezone,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Grid Row 3: Ketinggian (Alt) & Koordinat DD
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val altStr = if (locationDetails.altitude != 0.0) "${String.format(Locale.US, "%.1f", locationDetails.altitude)} mdpl" else "-"
                                    val ddStr = locationDetails.ddCoordinates.ifEmpty { "${locationDetails.latitude}, ${locationDetails.longitude}" }

                                    GpsDetailMicroCard(
                                        icon = Icons.Default.Terrain,
                                        label = "Ketinggian (Alt)",
                                        value = altStr,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GpsDetailMicroCard(
                                        icon = Icons.Default.Place,
                                        label = "Koordinat DD",
                                        value = ddStr,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Koordinat DMS
                                val dmsStr = locationDetails.dmsCoordinates.ifEmpty { "-" }
                                if (dmsStr != "-") {
                                    GpsDetailMicroCard(
                                        icon = Icons.Default.LocationOn,
                                        label = "Koordinat DMS",
                                        value = dmsStr
                                    )
                                }

                                // RT / RW jika tersedia
                                if (locationDetails.rtRw.isNotBlank()) {
                                    GpsDetailMicroCard(
                                        icon = Icons.Default.LocationCity,
                                        label = "RT / RW",
                                        value = locationDetails.rtRw
                                    )
                                }

                                // Alamat Lengkap
                                val fullAddr = locationDetails.fullAddress.ifEmpty { "-" }
                                GpsDetailMicroCard(
                                    icon = Icons.Default.Home,
                                    label = "Alamat Lengkap",
                                    value = fullAddr
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Action Button: Modern pill-shaped button with rich emerald gradient
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = CircleShape,
                                        spotColor = Color(0xFF059669),
                                        ambientColor = Color(0xFF006C50)
                                    )
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(Color(0xFF006C50), Color(0xFF059669), Color(0xFF10B981))
                                        ),
                                        shape = CircleShape
                                    )
                                    .clip(CircleShape)
                                    .clickable { showGpsDetailsDialog = false }
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tutup Informasi",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.3.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }


        }
    } else {
        // Permission Request Fallback
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .width(320.dp)
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(54.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Izin Kamera & Lokasi Diperlukan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Fitur Kamera GPS memerlukan izin kamera dan akses lokasi presisi tinggi untuk menyematkan koordinat, peta, dan stempel waktu akurat.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Berikan Izin")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onNavigateBack, modifier = Modifier.fillMaxWidth()) {
                        Text("Kembali")
                    }
                }
            }
        }
    }
}



@Composable
private fun GpsDetailMicroCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color = Color(0xFF0F172A),
    isHighlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isHighlighted) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
        border = BorderStroke(
            1.dp,
            if (isHighlighted) Color(0xFF6EE7B7) else Color(0xFFE2E8F0)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(
                        if (isHighlighted) Color(0xFFD1FAE5) else Color(0xFFF1F5F9),
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isHighlighted) Color(0xFF059669) else Color(0xFF64748B),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B),
                    letterSpacing = 0.2.sp
                )
                Spacer(modifier = Modifier.height(1.5.dp))
                Text(
                    text = value,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    softWrap = true
                )
            }
        }
    }
}

@Composable
private fun LiveMapThumbnail(
    mapBitmap: Bitmap?,
    lat: Double,
    lon: Double,
    headingDegrees: Float = 0f,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(mapBitmap, lat, lon, headingDegrees) {
        mapBitmap ?: GpsMapHelper.createProceduralMap(lat, lon, 256, headingDegrees)
    }

    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Peta Lokasi Satelit",
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

/**
 * Live Watermark Preview on Screen (WYSIWYG dengan gambar peta dan tata letak persis Timemark Penagaya)
 */
@Composable
private fun LiveWatermarkCardPreview(
    locationDetails: GpsLocationDetails,
    timeMillis: Long,
    customNote: String,
    showMap: Boolean,
    showDate: Boolean,
    showTime: Boolean,
    showLocation: Boolean,
    modifier: Modifier = Modifier,
    style: GpsWatermarkStyle = GpsWatermarkStyle.TIMEMARK_PENAGAYA,
    showHijriDate: Boolean = false,
    showAltitude: Boolean = false,
    showAccuracy: Boolean = false
) {
    val date = Date(timeMillis)
    val timeFormatted = if (showTime) SimpleDateFormat("HH:mm", Locale.getDefault()).format(date) else ""
    val dateFormatted = if (showDate) SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")).format(date) else ""
    val dayFormatted = if (showDate) SimpleDateFormat("EEEE", Locale("id", "ID")).format(date).replaceFirstChar { it.uppercase() } else ""

    val address = if (showLocation) {
        locationDetails.fullAddress.ifEmpty {
            if (locationDetails.latitude != 0.0) locationDetails.ddCoordinates else "Mencari sinyal GPS..."
        }
    } else ""

    val coordString = if (showLocation && (locationDetails.latitude != 0.0 || locationDetails.longitude != 0.0)) {
        WatermarkUtils.formatTimemarkCoordinates(locationDetails.latitude, locationDetails.longitude)
    } else if (showLocation) {
        "Koordinat: Mencari sinyal GPS..."
    } else ""

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val W = maxWidth
        val H = W * (4f / 3f)

        val leftMargin = W * 0.045f
        val rightMargin = W * 0.045f
        val bottomMargin = H * 0.042f

        // Map dimensions
        val mapWidth = W * 0.285f
        val mapHeight = mapWidth * 1.05f
        val mapCornerRadius = W * 0.016f
        val mapBorderWidth = (W.value * 0.0038f).coerceAtLeast(1.2f).dp

        // Font sizes
        val timeFontSize = (W.value * 0.088f).sp
        val dateFontSize = (W.value * 0.027f).sp
        val addressFontSize = (W.value * 0.028f).sp
        val addressLineHeight = (W.value * 0.037f).sp
        val infoFontSize = (W.value * 0.024f).sp
        val vertFontSize = (W.value * 0.0155f).sp

        val textShadow = Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(1.5f, 2f),
            blurRadius = 4f
        )
        val timeShadow = Shadow(
            color = Color.Black.copy(alpha = 0.90f),
            offset = Offset(2f, 2.5f),
            blurRadius = 6f
        )

        // Outer positioning box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = leftMargin,
                    end = rightMargin,
                    bottom = bottomMargin
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // LEFT COLUMN (Time + Date + Address + Info Capsule)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = W * 0.030f),
                    verticalArrangement = Arrangement.spacedBy(W * 0.014f)
                ) {
                    // 1. Time + Divider + Date/Day
                    if (showTime || showDate) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showTime && timeFormatted.isNotBlank()) {
                                Text(
                                    text = timeFormatted,
                                    color = Color.White,
                                    fontSize = timeFontSize,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(shadow = timeShadow),
                                    lineHeight = timeFontSize
                                )
                            }

                            if (showDate && dateFormatted.isNotBlank()) {
                                // Amber vertical divider line
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = W * 0.016f)
                                        .width((W.value * 0.0038f).coerceAtLeast(1.2f).dp)
                                        .height(W * 0.065f)
                                        .background(Color(0xFFF59E0B))
                                )

                                Column(
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dateFormatted,
                                        color = Color.White,
                                        fontSize = dateFontSize,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(shadow = textShadow),
                                        lineHeight = dateFontSize * 1.15f
                                    )
                                    Spacer(modifier = Modifier.height(W * 0.003f))
                                    Text(
                                        text = dayFormatted,
                                        color = Color.White,
                                        fontSize = dateFontSize,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(shadow = textShadow),
                                        lineHeight = dateFontSize * 1.15f
                                    )
                                }
                            }
                        }
                    }

                    // 2. Full Address
                    if (showLocation && address.isNotBlank()) {
                        Text(
                            text = address,
                            color = Color.White,
                            fontSize = addressFontSize,
                            lineHeight = addressLineHeight,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = textShadow)
                        )
                    }

                    // 3. Info Capsule (Coordinates & Note)
                    if (showLocation) {
                        Surface(
                            shape = RoundedCornerShape(W * 0.012f),
                            color = Color(0x7D0F172A),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = W * 0.022f,
                                    vertical = W * 0.016f
                                ),
                                verticalArrangement = Arrangement.spacedBy(W * 0.006f)
                            ) {
                                if (coordString.isNotBlank()) {
                                    Text(
                                        text = coordString,
                                        color = Color.White,
                                        fontSize = infoFontSize,
                                        style = TextStyle(shadow = textShadow),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (customNote.isNotBlank()) {
                                    Text(
                                        text = "Catatan: $customNote",
                                        color = Color.White,
                                        fontSize = infoFontSize,
                                        style = TextStyle(shadow = textShadow),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // RIGHT COLUMN (Satellite Map & Vertical Verified text)
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(W * 0.010f)
                ) {
                    if (showMap) {
                        Box(
                            modifier = Modifier
                                .size(mapWidth, mapHeight)
                                .clip(RoundedCornerShape(mapCornerRadius))
                                .border(
                                    width = mapBorderWidth,
                                    color = Color.White,
                                    shape = RoundedCornerShape(mapCornerRadius)
                                )
                        ) {
                            LiveMapThumbnail(
                                mapBitmap = locationDetails.mapBitmap,
                                lat = locationDetails.latitude,
                                lon = locationDetails.longitude,
                                headingDegrees = locationDetails.headingDegrees,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Rotated text via Canvas to guarantee exact alignment & zero clipping
                    Canvas(
                        modifier = Modifier
                            .width(W * 0.045f)
                            .height(mapHeight)
                    ) {
                        drawContext.canvas.nativeCanvas.apply {
                            save()
                            rotate(-90f, size.width / 2f, size.height / 2f)
                            val paint = android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(200, 255, 255, 255)
                                textSize = vertFontSize.toPx()
                                textAlign = android.graphics.Paint.Align.CENTER
                                isAntiAlias = true
                                setShadowLayer(2f, 1f, 1f, android.graphics.Color.argb(160, 0, 0, 0))
                            }
                            drawText("penagaya verified", size.width / 2f, size.height / 2f + (paint.textSize / 3f), paint)
                            restore()
                        }
                    }
                }
            }
        }
    }
}

