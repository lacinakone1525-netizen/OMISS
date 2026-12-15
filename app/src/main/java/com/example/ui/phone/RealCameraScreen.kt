package com.example.ui.phone

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.device.openAppPermissionSettings
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun CameraAppScreen(
    latestPhoto: GalleryPhoto?,
    onCreatePhotoFile: () -> File?,
    onPhotoCaptured: (File, String) -> Unit,
    onFallbackCapture: (String) -> Unit,
    onImportFromPhone: (List<android.net.Uri>) -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        permissionRequested = true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportFromPhone(uris)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var activeMode by remember { mutableStateOf("PHOTO") }
    var showGrid by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var flashPulse by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var aiSceneOptimizer by remember { mutableStateOf(true) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val cameraScope = rememberCoroutineScope()

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(flashPulse) {
        if (flashPulse) {
            delay(140L)
            flashPulse = false
        }
    }

    LaunchedEffect(hasPermission, useFrontCamera, flashMode) {
        if (!hasPermission) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                try {
                    val cameraProvider = providerFuture.get()
                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setFlashMode(flashMode)
                        .build()

                    val preferredSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val selector = when {
                        cameraProvider.hasCamera(preferredSelector) -> preferredSelector
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }
                    if (selector == null) {
                        cameraError = "Aucun capteur photo détecté sur cet appareil."
                        return@addListener
                    }
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        capture,
                    )
                    boundCamera = camera
                    imageCapture = capture
                    cameraError = null
                    runCatching { camera.cameraControl.setZoomRatio(zoomRatio) }
                } catch (e: Exception) {
                    cameraError = e.localizedMessage ?: "Caméra temporairement indisponible"
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    LaunchedEffect(zoomRatio, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        val maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
        val minZoom = cam.cameraInfo.zoomState.value?.minZoomRatio ?: 1f
        runCatching {
            cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(minZoom, maxZoom))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .clickable {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                else -> ImageCapture.FLASH_MODE_AUTO
                            }
                            imageCapture?.flashMode = flashMode
                        }
                        .testTag("camera_flash_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                                ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
                                else -> Icons.Rounded.FlashAuto
                            },
                            contentDescription = "Mode flash",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> "Flash ON"
                                ImageCapture.FLASH_MODE_OFF -> "Flash OFF"
                                else -> "Flash Auto"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (timerSeconds > 0) Color(0x330381FE) else Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .clickable {
                            timerSeconds = when (timerSeconds) {
                                0 -> 3
                                3 -> 5
                                5 -> 10
                                else -> 0
                            }
                        }
                        .testTag("camera_timer_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Minuteur", tint = if (timerSeconds > 0) Color(0xFF7DD3FC) else Color.White, modifier = Modifier.size(15.dp))
                        Text(if (timerSeconds > 0) "${timerSeconds}s" else "Off", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (aiSceneOptimizer) Color(0x33F59E0B) else Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .clickable { aiSceneOptimizer = !aiSceneOptimizer }
                        .testTag("camera_ai_scene_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Optimiseur de scène", tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                        Text("Scène IA", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x2638BDF8),
                    modifier = Modifier
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        }
                        .testTag("camera_import_phone_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(15.dp))
                        Text("Importer", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showGrid) Color(0x33F59E0B) else Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.clickable { showGrid = !showGrid },
                ) {
                    Text(
                        text = if (showGrid) "Grille" else "Libre",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF1E293B)))),
            contentAlignment = Alignment.Center,
        ) {
            if (!hasPermission) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0x26F59E0B),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(32.dp))
                        }
                    }
                    Text(
                        text = stringResource(R.string.permission_camera_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.permission_camera_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF151321)),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("camera_grant_permission_button"),
                    ) {
                        Text("Autoriser la caméra")
                    }
                    if (permissionRequested) {
                        OutlinedButton(
                            onClick = { openAppPermissionSettings(context) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Ouvrir les paramètres", color = Color.White)
                        }
                    }
                }
            } else if (cameraError != null) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(40.dp))
                    Text(
                        text = cameraError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Vous pouvez quand même importer des photos du téléphone ou enregistrer une capture OMISSI.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (showGrid && hasPermission && cameraError == null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Color.White.copy(alpha = 0.22f)
                    drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                    drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                    drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                    drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.5f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                val zoomLabel = when {
                    zoomRatio < 0.85f -> "0.6×"
                    zoomRatio > 1.5f -> "2×"
                    else -> "1×"
                }
                val sceneSuffix = if (aiSceneOptimizer) {
                    when (activeMode) {
                        "PORTRAIT" -> " • Bokeh HDR"
                        "NUIT" -> " • Nuit claire"
                        "PRO" -> " • ISO Auto"
                        else -> " • Scène IA"
                    }
                } else {
                    ""
                }
                Text(
                    text = "${if (useFrontCamera) "Selfie" else "Galaxy"} • $activeMode • $zoomLabel$sceneSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            if (countdownRemaining > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(2.dp, Color(0xFFFBBF24)),
                    modifier = Modifier.size(88.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$countdownRemaining",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFBBF24),
                        )
                    }
                }
            }

            if (hasPermission && cameraError == null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0.6f to "0.6×", 1f to "1×", 2f to "2×").forEach { (ratio, label) ->
                        val selected = kotlin.math.abs(zoomRatio - ratio) < 0.2f
                        Surface(
                            shape = CircleShape,
                            color = if (selected) Color(0xFFF59E0B) else Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { zoomRatio = ratio },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color(0xFF151321) else Color.White,
                                )
                            }
                        }
                    }
                }
            }

            if (flashPulse) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.72f)),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("PRO", "PORTRAIT", "PHOTO", "VIDÉO", "NUIT").forEach { mode ->
                val selected = mode == activeMode
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) Color(0x33F59E0B) else Color.Transparent,
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .clickable { activeMode = mode },
                ) {
                    Text(
                        text = mode,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                        color = if (selected) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClick = onOpenGallery)
                    .testTag("camera_gallery_shortcut"),
                contentAlignment = Alignment.Center,
            ) {
                if (latestPhoto?.localPath != null) {
                    AsyncImage(
                        model = File(latestPhoto.localPath),
                        contentDescription = latestPhoto.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (latestPhoto != null) {
                    ScenicPhotoArtwork(photo = latestPhoto, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Galerie", tint = Color.White)
                }
            }

            Surface(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isCapturing && countdownRemaining == 0) {
                        val performCapture: () -> Unit = {
                            val capture = imageCapture
                            val outFile = onCreatePhotoFile()
                            if (hasPermission && capture != null && outFile != null && cameraError == null) {
                                isCapturing = true
                                flashPulse = true
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                capture.takePicture(
                                    outputOptions,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                            isCapturing = false
                                            onPhotoCaptured(outFile, activeMode)
                                            Toast.makeText(context, "Photo enregistrée dans Galerie & Fichiers", Toast.LENGTH_SHORT).show()
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isCapturing = false
                                            outFile.delete()
                                            Toast.makeText(
                                                context,
                                                exception.localizedMessage ?: "Erreur lors de la capture",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                )
                            } else {
                                flashPulse = true
                                onFallbackCapture(activeMode)
                            }
                        }
                        if (timerSeconds > 0) {
                            cameraScope.launch {
                                for (remaining in timerSeconds downTo 1) {
                                    countdownRemaining = remaining
                                    delay(1000L)
                                }
                                countdownRemaining = 0
                                performCapture()
                            }
                        } else {
                            performCapture()
                        }
                    }
                    .testTag("camera_shutter_button"),
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(4.dp, Color(0xFFFBBF24)),
            ) {
                if (isCapturing) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp, color = Color(0xFF151321))
                    }
                }
            }

            IconButton(
                onClick = { useFrontCamera = !useFrontCamera },
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .testTag("camera_switch_lens_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = "Changer de caméra",
                    tint = Color.White,
                )
            }
        }
    }
}
