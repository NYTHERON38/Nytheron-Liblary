package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LoraFontFamily
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val SCANNER_TAG = "NytheronBarcodeScanner"

@Composable
fun BarcodeScannerScreen(
    isLookingUp: Boolean,
    errorText: String?,
    onIsbnDetected: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var manualIsbn by remember { mutableStateOf("") }
    var lastDetectedCode by remember { mutableStateOf<String?>(null) }
    var scannerRuntimeError by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var zoomEnabled by remember { mutableStateOf(false) }
    var scanNonce by remember { mutableStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("scanner_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Barkod (ISBN) Tara",
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Kitabın arkasındaki barkodu çerçeveye yaklaştırın",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Camera preview area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF141412)),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCameraPermission) {
                CameraBarcodePreview(
                    isPaused = isLookingUp,
                    torchEnabled = torchEnabled,
                    zoomEnabled = zoomEnabled,
                    scanNonce = scanNonce,
                    onBarcodeScanned = { code ->
                        if (!isLookingUp && code != lastDetectedCode) {
                            scannerRuntimeError = null
                            lastDetectedCode = code
                            manualIsbn = code
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onIsbnDetected(code)
                        }
                    },
                    onScannerError = { msg ->
                        scannerRuntimeError = msg
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Clean editorial viewfinder frame with subtle scanline
                val guideColor = if (lastDetectedCode != null && isLookingUp) {
                    Color(0xFF4ADE80)
                } else {
                    Color.White.copy(alpha = 0.88f)
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val frameW = size.width * 0.82f
                    val frameH = (frameW * 0.54f).coerceAtMost(size.height * 0.52f)
                    val left = (size.width - frameW) / 2f
                    val top = (size.height - frameH) / 2f
                    drawRoundRect(
                        color = guideColor,
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(frameW, frameH),
                        cornerRadius = CornerRadius(20f, 20f),
                        style = Stroke(width = 4.5f),
                    )
                    // Horizontal alignment line for 1D ISBN barcode bars
                    drawLine(
                        color = guideColor.copy(alpha = 0.65f),
                        start = Offset(left + 20f, top + frameH / 2f),
                        end = Offset(left + frameW - 20f, top + frameH / 2f),
                        strokeWidth = 2.5f,
                    )
                }

                // Top-right camera controls: Torch + Close-up Zoom
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    ) {
                        IconButton(
                            onClick = { zoomEnabled = !zoomEnabled },
                            modifier = Modifier.testTag("scanner_zoom_toggle"),
                        ) {
                            Icon(
                                imageVector = if (zoomEnabled) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                                contentDescription = if (zoomEnabled) "Yakınlaştırmayı kapat" else "Yakınlaştır",
                                tint = if (zoomEnabled) Color(0xFFFDE68A) else Color.White,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    ) {
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            modifier = Modifier.testTag("scanner_torch_toggle"),
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = if (torchEnabled) "Flaş ışığını kapat" else "Flaş ışığını aç",
                                tint = if (torchEnabled) Color(0xFFFDE68A) else Color.White,
                            )
                        }
                    }
                }

                // Bottom helper tip inside viewfinder
                if (!isLookingUp) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                    ) {
                        Text(
                            text = if (lastDetectedCode != null) {
                                "Okunan: $lastDetectedCode • Yeni barkod gösterin"
                            } else {
                                "Odaklamak için ekrana dokunun • Işık azsa flaşı açın"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Text(
                        text = "Kamera izni gerekli",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Barkodu otomatik taramak için kamera izni verin veya aşağıdaki kutucuğa ISBN numarasını elle yazın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.testTag("grant_camera_permission_button"),
                    ) {
                        Text("İzin Ver")
                    }
                }
            }

            if (isLookingUp) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = Color.White,
                        )
                        Text(
                            text = if (lastDetectedCode != null) {
                                "ISBN $lastDetectedCode aranıyor..."
                            } else {
                                "Kitap aranıyor..."
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }

        // Manual ISBN input fallback & status banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val activeBanner = errorText ?: scannerRuntimeError
            if (!activeBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = activeBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                lastDetectedCode = null
                                scannerRuntimeError = null
                                scanNonce++
                            },
                            modifier = Modifier.testTag("scanner_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tekrar Tara")
                        }
                    }
                }
            }

            Text(
                text = "veya ISBN numarasını elle girin",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = manualIsbn,
                    onValueChange = { if (it.length <= 20) manualIsbn = it },
                    placeholder = { Text("Örn: 9789750718533") },
                    leadingIcon = {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Search,
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            val trimmed = manualIsbn.trim()
                            if (trimmed.isNotBlank()) {
                                lastDetectedCode = trimmed
                                onIsbnDetected(trimmed)
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_isbn_input"),
                )
                Button(
                    onClick = {
                        keyboard?.hide()
                        val trimmed = manualIsbn.trim()
                        lastDetectedCode = trimmed
                        onIsbnDetected(trimmed)
                    },
                    enabled = manualIsbn.trim().length >= 8 && !isLookingUp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("search_isbn_button"),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "ISBN Ara")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ara")
                }
            }
        }
    }
}

private fun pickBestIsbnBarcode(barcodes: List<Barcode>): String? {
    val candidates = barcodes.mapNotNull { barcode ->
        val raw = barcode.rawValue?.trim().orEmpty()
        val digitsOnly = raw.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase()
        when {
            // Exact 13-digit book ISBN (978... or 979...)
            digitsOnly.length == 13 && (digitsOnly.startsWith("978") || digitsOnly.startsWith("979")) ->
                100 to digitsOnly
            // Embedded 13-digit ISBN inside a QR URL or composite barcode
            Regex("(978|979)\\d{10}").find(digitsOnly) != null ->
                90 to Regex("(978|979)\\d{10}").find(digitsOnly)!!.value
            // Valid 10-digit ISBN
            digitsOnly.length == 10 && digitsOnly.dropLast(1).all { it.isDigit() } ->
                80 to digitsOnly
            // Any standard EAN-13 / UPC-A / EAN-8 (ignore 2/5-digit publisher price add-ons)
            digitsOnly.length >= 8 ->
                50 to digitsOnly
            else -> null
        }
    }
    return candidates.maxByOrNull { it.first }?.second
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraBarcodePreview(
    isPaused: Boolean,
    torchEnabled: Boolean,
    zoomEnabled: Boolean,
    scanNonce: Int,
    onBarcodeScanned: (String) -> Unit,
    onScannerError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val hasHit = remember { AtomicBoolean(false) }
    val pausedRef = remember { AtomicBoolean(isPaused) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val latestOnBarcodeScanned by rememberUpdatedState(onBarcodeScanned)
    val latestOnScannerError by rememberUpdatedState(onScannerError)

    val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_QR_CODE,
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    LaunchedEffect(isPaused, scanNonce) {
        pausedRef.set(isPaused)
        if (!isPaused) {
            hasHit.set(false)
        }
    }

    LaunchedEffect(boundCamera, torchEnabled) {
        runCatching {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }
        }
    }

    LaunchedEffect(boundCamera, zoomEnabled) {
        runCatching {
            val cam = boundCamera ?: return@LaunchedEffect
            val maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 2f
            val targetZoom = if (zoomEnabled) 1.75f.coerceAtMost(maxZoom) else 1.0f
            cam.cameraControl.setZoomRatio(targetZoom)
        }
    }

    // Periodic gentle center autofocus so close-up 1D book barcodes stay razor-sharp
    LaunchedEffect(boundCamera, isPaused) {
        val cam = boundCamera ?: return@LaunchedEffect
        while (!isPaused) {
            runCatching {
                val w = previewView.width.toFloat()
                val h = previewView.height.toFloat()
                if (w > 0f && h > 0f) {
                    val point = previewView.meteringPointFactory.createPoint(w * 0.5f, h * 0.5f)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    cam.cameraControl.startFocusAndMetering(action)
                }
            }
            delay(2200L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var resolvedProvider: ProcessCameraProvider? = null
        val disposed = AtomicBoolean(false)

        cameraProviderFuture.addListener({
            if (disposed.get()) return@addListener
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                resolvedProvider = cameraProvider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1920, 1080),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                        )
                    )
                    .build()
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(executor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage == null || disposed.get() || pausedRef.get() || hasHit.get()) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    val inputImage = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees,
                    )
                    scanner.process(inputImage)
                        .addOnSuccessListener { barcodes ->
                            if (disposed.get() || pausedRef.get()) return@addOnSuccessListener
                            val bestCode = pickBestIsbnBarcode(barcodes)
                            if (!bestCode.isNullOrBlank() && hasHit.compareAndSet(false, true)) {
                                previewView.post { latestOnBarcodeScanned(bestCode) }
                            }
                        }
                        .addOnFailureListener { err ->
                            Log.w(SCANNER_TAG, "ML Kit barcode process failed", err)
                        }
                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
                boundCamera = camera
            }.onFailure { err ->
                Log.e(SCANNER_TAG, "CameraX bind failed", err)
                latestOnScannerError("Kamera başlatılamadı. ISBN numarasını aşağıdan elle girebilirsiniz.")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed.set(true)
            boundCamera = null
            runCatching { resolvedProvider?.unbindAll() }
            runCatching { scanner.close() }
            executor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.pointerInput(boundCamera) {
            detectTapGestures { offset ->
                val cam = boundCamera ?: return@detectTapGestures
                runCatching {
                    val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    cam.cameraControl.startFocusAndMetering(action)
                }
            }
        },
    )
}
