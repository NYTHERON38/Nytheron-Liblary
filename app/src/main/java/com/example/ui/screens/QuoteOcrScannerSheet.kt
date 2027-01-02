package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.OcrScanLineOverlay
import com.example.ui.theme.LoraFontFamily
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val OCR_TAG = "QuoteOcrScanner"

/**
 * Full-screen on-device book page OCR scanner.
 * Lets the reader photograph a physical book page via CameraX OR pick an image via zero-permission Photo Picker,
 * extracts paragraphs using ML Kit Text Recognition, lets them tap the exact sentences they want, and returns the quote text.
 */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteOcrScannerDialog(
    onQuoteExtracted: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val recognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    DisposableEffect(recognizer) {
        onDispose {
            runCatching { recognizer.close() }
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var recognizedBlocks by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedBlockIndices = remember { mutableStateListOf<Int>() }
    var editedText by remember { mutableStateOf("") }

    fun applyRecognizedBlocks(blocks: List<String>) {
        val cleaned = blocks
            .map { block ->
                block.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                    .replace(Regex("-\\s+"), "")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
            }
            .filter { it.length >= 6 }

        if (cleaned.isEmpty()) {
            statusMessage = "Sayfada okunabilir metin bulunamadı. Daha aydınlık bir açıdan tekrar dene."
            return
        }
        recognizedBlocks = cleaned
        selectedBlockIndices.clear()
        val bestIndex = cleaned.indices.maxByOrNull { cleaned[it].length } ?: 0
        selectedBlockIndices.add(bestIndex)
        editedText = cleaned[bestIndex]
        statusMessage = null
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun processUri(uri: Uri) {
        isProcessing = true
        statusMessage = "Fotoğraftaki metin okunuyor…"
        runCatching { InputImage.fromFilePath(context, uri) }
            .onSuccess { inputImage ->
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        isProcessing = false
                        val blocks = visionText.textBlocks.map { it.text }.ifEmpty {
                            listOfNotNull(visionText.text.takeIf { it.isNotBlank() })
                        }
                        applyRecognizedBlocks(blocks)
                    }
                    .addOnFailureListener { e ->
                        Log.w(OCR_TAG, "Gallery OCR failed", e)
                        isProcessing = false
                        statusMessage = "Metin okunamadı. Daha net bir sayfa fotoğrafı dene."
                    }
            }
            .onFailure { e ->
                Log.w(OCR_TAG, "Could not open picked image", e)
                isProcessing = false
                statusMessage = "Görsel açılamadı."
            }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            processUri(uri)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("quote_ocr_scanner_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sayfadan Alıntı Tara",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Kitap sayfasını kamerayla veya fotoğrafla oku",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("ocr_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("ocr_gallery_pick_button"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Galeriden sayfa seç")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        AnimatedContent(
            targetState = recognizedBlocks.isNotEmpty(),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "ocr_mode_transition",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) { hasResult ->
            if (!hasResult) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (hasCameraPermission) {
                        OcrCameraCapturePane(
                            isProcessing = isProcessing,
                            onCaptureImage = { imageProxy ->
                                isProcessing = true
                                statusMessage = "Sayfa metni analiz ediliyor…"
                                processCapturedProxy(
                                    imageProxy = imageProxy,
                                    recognizer = recognizer,
                                    onSuccess = { blocks ->
                                        isProcessing = false
                                        applyRecognizedBlocks(blocks)
                                    },
                                    onError = { msg ->
                                        isProcessing = false
                                        statusMessage = msg
                                    },
                                )
                            },
                            onError = { msg ->
                                statusMessage = msg
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Kitap Sayfasından Alıntı Oku",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Fiziksel kitabın sayfasını kamerayla taramak için kamera izni verebilir ya da galeriden sayfa fotoğrafı seçebilirsin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("ocr_request_camera_permission"),
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kamerayı Aç")
                                }
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ocr_gallery_bottom_button"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Galeriden Kitap Sayfası Seç")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "ocr_result_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bulunan Paragraflar (${recognizedBlocks.size})",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Alıntıya eklemek istediğin paragraflara dokun veya aşağıdan düzenle.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = {
                                    recognizedBlocks = emptyList()
                                    selectedBlockIndices.clear()
                                    editedText = ""
                                    statusMessage = null
                                },
                                modifier = Modifier.testTag("ocr_retake_button"),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tekrar Tara")
                            }
                        }
                    }

                    itemsIndexed(recognizedBlocks, key = { idx, _ -> "ocr_block_$idx" }) { idx, block ->
                        val isSelected = idx in selectedBlockIndices
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (isSelected) selectedBlockIndices.remove(idx) else selectedBlockIndices.add(idx)
                                    val combined = selectedBlockIndices
                                        .sorted()
                                        .mapNotNull { recognizedBlocks.getOrNull(it) }
                                        .joinToString("\n\n")
                                    editedText = combined
                                }
                                .testTag("ocr_block_$idx"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = block,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Seçili",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    item(key = "ocr_edit_field") {
                        OutlinedTextField(
                            value = editedText,
                            onValueChange = { if (it.length <= 1500) editedText = it },
                            label = { Text("Seçilen Alıntı Metni (Düzenlenebilir)") },
                            minLines = 3,
                            maxLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ocr_edited_quote_input"),
                        )
                    }

                    item(key = "ocr_confirm_row") {
                        Button(
                            onClick = {
                                val clean = editedText.trim()
                                if (clean.isNotBlank()) {
                                    onQuoteExtracted(clean)
                                }
                            },
                            enabled = editedText.trim().length >= 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("ocr_confirm_quote_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Alıntı Editörüne Aktar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OcrCameraCapturePane(
    isProcessing: Boolean,
    onCaptureImage: (ImageProxy) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { captureExecutor.shutdown() }
        }
    }

    LaunchedEffect(previewView, lifecycleOwner) {
        val pv = previewView ?: return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                runCatching {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = pv.surfaceProvider
                    }
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1920, 1080),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            )
                        )
                        .build()
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setResolutionSelector(resolutionSelector)
                        .build()

                    provider.unbindAll()
                    val cam = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        capture,
                    )
                    boundCamera = cam
                    imageCapture = capture
                }.onFailure { e ->
                    Log.w(OCR_TAG, "Failed to bind OCR camera", e)
                    onError("Kamera başlatılamadı. Galeriden sayfa fotoğrafı seçebilirsin.")
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .pointerInput(boundCamera, previewView) {
                    detectTapGestures { offset ->
                        val pv = previewView ?: return@detectTapGestures
                        val cam = boundCamera ?: return@detectTapGestures
                        val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        runCatching { cam.cameraControl.startFocusAndMetering(action) }
                    }
                },
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        previewView = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Clean book-page framing guide + animated scan line
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.72f)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (!isProcessing) {
                        OcrScanLineOverlay(
                            modifier = Modifier.fillMaxSize(),
                            lineColor = Color.White,
                        )
                    }
                }
            }

            // Torch toggle top-right
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier.testTag("ocr_torch_toggle"),
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Flaş",
                            tint = Color.White,
                        )
                    }
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(color = Color.White)
                        Text(
                            text = "Metin okunuyor…",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = {
                val cap = imageCapture
                if (cap == null) {
                    onError("Kamera henüz hazır değil, lütfen bir saniye bekle.")
                    return@FilledTonalButton
                }
                cap.takePicture(
                    captureExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            onCaptureImage(image)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.w(OCR_TAG, "OCR takePicture failed", exception)
                            onError("Fotoğraf çekilemedi. Tekrar dene veya galeriden seç.")
                        }
                    },
                )
            },
            enabled = !isProcessing,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ocr_capture_button"),
        ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sayfayı Tara")
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processCapturedProxy(
    imageProxy: ImageProxy,
    recognizer: com.google.mlkit.vision.text.TextRecognizer,
    onSuccess: (List<String>) -> Unit,
    onError: (String) -> Unit,
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        onError("Görüntü alınamadı, lütfen tekrar dene.")
        return
    }
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    recognizer.process(inputImage)
        .addOnSuccessListener { visionText ->
            val blocks = visionText.textBlocks.map { it.text }.ifEmpty {
                listOfNotNull(visionText.text.takeIf { it.isNotBlank() })
            }
            onSuccess(blocks)
        }
        .addOnFailureListener { e ->
            Log.w(OCR_TAG, "ML Kit text recognition failed", e)
            onError("Sayfa metni okunamadı. Işığı açıp tekrar dene.")
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
