package com.catalyst.ai.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import com.catalyst.ai.util.CameraFrameCropper
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catalyst.ai.data.SharedContentHolder
import com.catalyst.ai.ui.ScanViewModel
import com.catalyst.ai.ui.theme.Berry500
import com.catalyst.ai.ui.theme.Orchid500
import com.catalyst.ai.ui.theme.Periwinkle500
import com.catalyst.ai.ui.theme.Rose500
import com.catalyst.ai.util.compressImageUri
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executor
import java.util.concurrent.Executors

private val ScanBackdropGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF1A0F2E), Color(0xFF0D0818))
)

@Composable
fun ScanScreen(
    vm: ScanViewModel,
    onBack: () -> Unit,
    onParsed: (String) -> Unit
) {
    val ctx = LocalContext.current
    val state by vm.state.collectAsState()
    val pendingShared by SharedContentHolder.pending.collectAsState()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(pendingShared) {
        when (val payload = SharedContentHolder.take()) {
            is SharedContentHolder.Payload.Image -> vm.process(payload.bytes, payload.sourceHint)
            is SharedContentHolder.Payload.Text -> vm.processText(payload.text, payload.sourceHint)
            null -> {
                if (!hasPermission && state is ScanViewModel.ScanState.Idle) {
                    permLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }
    }

    LaunchedEffect(state) {
        val s = state
        if (s is ScanViewModel.ScanState.Success) {
            onParsed(s.parsedJson)
            vm.reset()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScanBackdropGradient)
    ) {
        when {
            state is ScanViewModel.ScanState.Processing -> ProcessingView(onBack = onBack)

            state is ScanViewModel.ScanState.Error -> ErrorView(
                message = (state as ScanViewModel.ScanState.Error).message,
                onRetry = vm::resetAndClearPhoto,
                onBack = onBack
            )

            !hasPermission -> PermissionRationale(
                onBack = onBack,
                onRequest = { permLauncher.launch(Manifest.permission.CAMERA) },
                onPickGallery = { bytes -> vm.process(bytes) }
            )

            else -> CameraCapture(
                onBack = onBack,
                onCaptured = vm::process
            )
        }
    }
}

@Composable
private fun GlassCircleIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(42.dp),
        shape = CircleShape,
        color = if (active) Berry500.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.24f)
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun ProcessingView(onBack: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "procPulse")
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "procOrb"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(ScanBackdropGradient)
    ) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopStart)
        ) {
            GlassCircleIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Berry500, Orchid500, Periwinkle500))),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White.copy(alpha = 0.92f),
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(64.dp)
                    )
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "Membaca bukti transaksi...",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "AI sedang mengekstrak nominal, kategori, dompet & tujuan transaksi",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(ScanBackdropGradient),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.padding(horizontal = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Rose500.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Rose500,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Gagal memproses gambar",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    message,
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("Kembali") }
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Berry500, contentColor = Color.White)
                    ) { Text("Coba Lagi", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun PermissionRationale(
    onBack: () -> Unit,
    onRequest: () -> Unit,
    onPickGallery: (ByteArray) -> Unit
) {
    val ctx = LocalContext.current
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bytes = compressImageUri(ctx, uri)
            if (bytes != null) onPickGallery(bytes)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(ScanBackdropGradient)
    ) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopStart)
        ) {
            GlassCircleIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Berry500, Orchid500))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Izin kamera diperlukan",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Aktifkan kamera untuk memindai struk langsung, atau pilih foto bukti transfer dari galeri.",
                    color = Color.White.copy(alpha = 0.76f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) { Text("Galeri") }
                    Button(
                        onClick = onRequest,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Berry500, contentColor = Color.White)
                    ) { Text("Beri Izin", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun CameraCapture(
    onBack: () -> Unit,
    onCaptured: (ByteArray) -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor: Executor = remember { Executors.newSingleThreadExecutor() }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setTargetResolution(Size(1280, 1920))
            .build()
    }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var showTip by remember { mutableStateOf(false) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bytes = compressImageUri(ctx, uri)
            if (bytes != null) onCaptured(bytes)
        }
    }

    val scanAnim = rememberInfiniteTransition(label = "scanLaser")
    val beamProgress by scanAnim.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beamPos"
    )

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { previewSize = it }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                val previewView = PreviewView(c).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val providerFuture = ProcessCameraProvider.getInstance(c)
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    runCatching {
                        provider.unbindAll()
                        boundCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    }
                }, ContextCompat.getMainExecutor(c))
                previewView
            }
        )

        // Viewfinder overlay: dimmed scrim with clear rounded cutout + pastel corner brackets + animated scan beam
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val frameLeft = size.width * CameraFrameCropper.DEFAULT_FRAME_LEFT
            val frameTop = size.height * CameraFrameCropper.DEFAULT_FRAME_TOP
            val frameW = size.width * CameraFrameCropper.DEFAULT_FRAME_WIDTH
            val frameH = size.height * CameraFrameCropper.DEFAULT_FRAME_HEIGHT
            val cornerR = 24.dp.toPx()

            drawRect(color = Color.Black.copy(alpha = 0.52f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(frameLeft, frameTop),
                size = ComposeSize(frameW, frameH),
                cornerRadius = CornerRadius(cornerR, cornerR),
                blendMode = BlendMode.Clear
            )

            // Sweeping AI laser beam inside cutout
            val beamY = frameTop + frameH * beamProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Berry500.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.95f),
                        Orchid500.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    startX = frameLeft + 16f,
                    endX = frameLeft + frameW - 16f
                ),
                start = Offset(frameLeft + 16f, beamY),
                end = Offset(frameLeft + frameW - 16f, beamY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Subtle inner guide outline
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(frameLeft, frameTop),
                size = ComposeSize(frameW, frameH),
                cornerRadius = CornerRadius(cornerR, cornerR),
                style = Stroke(width = 1.dp.toPx())
            )

            // 4 Candy Pastel L-corner brackets
            val bracketLen = 28.dp.toPx()
            val bracketStroke = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val bracketBrush = Brush.linearGradient(listOf(Berry500, Orchid500, Periwinkle500))
            val r = frameLeft + frameW
            val b = frameTop + frameH

            val tl = Path().apply {
                moveTo(frameLeft, frameTop + bracketLen)
                lineTo(frameLeft, frameTop + cornerR * 0.6f)
                quadraticTo(frameLeft, frameTop, frameLeft + cornerR * 0.6f, frameTop)
                lineTo(frameLeft + bracketLen, frameTop)
            }
            val tr = Path().apply {
                moveTo(r - bracketLen, frameTop)
                lineTo(r - cornerR * 0.6f, frameTop)
                quadraticTo(r, frameTop, r, frameTop + cornerR * 0.6f)
                lineTo(r, frameTop + bracketLen)
            }
            val bl = Path().apply {
                moveTo(frameLeft, b - bracketLen)
                lineTo(frameLeft, b - cornerR * 0.6f)
                quadraticTo(frameLeft, b, frameLeft + cornerR * 0.6f, b)
                lineTo(frameLeft + bracketLen, b)
            }
            val br = Path().apply {
                moveTo(r - bracketLen, b)
                lineTo(r - cornerR * 0.6f, b)
                quadraticTo(r, b, r, b - cornerR * 0.6f)
                lineTo(r, b - bracketLen)
            }
            drawPath(tl, bracketBrush, style = bracketStroke)
            drawPath(tr, bracketBrush, style = bracketStroke)
            drawPath(bl, bracketBrush, style = bracketStroke)
            drawPath(br, bracketBrush, style = bracketStroke)
        }

        // Top floating frosted-glass overlay bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Berry500,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Scan Struk AI",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val hasFlash = boundCamera?.cameraInfo?.hasFlashUnit() == true
            GlassCircleIconButton(
                onClick = {
                    val cam = boundCamera ?: return@GlassCircleIconButton
                    if (cam.cameraInfo.hasFlashUnit()) {
                        val next = !torchOn
                        torchOn = next
                        cam.cameraControl.enableTorch(next)
                    }
                },
                enabled = hasFlash,
                active = torchOn
            ) {
                Icon(
                    imageVector = if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = if (torchOn) "Matikan flash" else "Nyalakan flash",
                    tint = if (hasFlash) Color.White else Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom floating dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = showTip,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        "Tips: Klik Bagikan di aplikasi M-Banking lalu pilih Catalyst untuk proses instan!",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
            ) {
                Text(
                    "Hanya area di dalam bingkai yang difoto",
                    color = Color.White.copy(alpha = 0.94f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Galeri
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { galleryLauncher.launch("image/*") }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.PhotoLibrary,
                                contentDescription = "Pilih dari galeri",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Galeri",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Dual-ring Pro Shutter Button
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(listOf(Berry500, Orchid500, Periwinkle500)),
                            shape = CircleShape
                        )
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable {
                            imageCapture.takePicture(
                                executor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val bytes = image.toCompressedJpeg(
                                            previewWidth = previewSize.width,
                                            previewHeight = previewSize.height
                                        )
                                        image.close()
                                        onCaptured(bytes)
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        exception.printStackTrace()
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Color(0xFFE5E7EB), CircleShape)
                        )
                    }
                }

                // Tips button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showTip = !showTip }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = if (showTip) Berry500.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = "Tips scan",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tips",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun ImageProxy.toCompressedJpeg(
    previewWidth: Int = 0,
    previewHeight: Int = 0
): ByteArray {
    val buffer = planes[0].buffer
    val raw = ByteArray(buffer.remaining()).also { buffer.get(it) }
    val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw
    val rotation = imageInfo.rotationDegrees
    val rotated = if (rotation != 0) {
        val m = Matrix().apply { postRotate(rotation.toFloat()) }
        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).also {
            if (it !== bmp) bmp.recycle()
        }
    } else bmp

    val cropRect = CameraFrameCropper.computeCropRect(
        bitmapWidth = rotated.width,
        bitmapHeight = rotated.height,
        previewWidth = previewWidth,
        previewHeight = previewHeight
    )
    val finalBmp = runCatching {
        Bitmap.createBitmap(
            rotated,
            cropRect.left,
            cropRect.top,
            cropRect.width,
            cropRect.height
        )
    }.getOrElse { rotated }
    if (finalBmp !== rotated) rotated.recycle()

    val out = ByteArrayOutputStream()
    var quality = 85
    do {
        out.reset()
        finalBmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
        quality -= 10
    } while (out.size() > 1_200_000 && quality >= 35)
    finalBmp.recycle()
    return out.toByteArray()
}
