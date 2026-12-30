package com.catalyst.ai.ui.screen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.catalyst.ai.data.ReceiptParseResult
import com.catalyst.ai.ui.AccountLogoBadge
import com.catalyst.ai.ui.CustomCategoryRegistry
import com.catalyst.ai.ui.VoiceViewModel
import com.catalyst.ai.ui.rememberCategoryOptions
import com.catalyst.ai.ui.styleForAccount
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Emerald100
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.LocalBrandGradient
import com.catalyst.ai.ui.theme.Rose100
import com.catalyst.ai.ui.theme.Rose600
import com.catalyst.ai.ui.theme.Rose700
import com.catalyst.ai.util.VoiceCategoryMatcher
import com.catalyst.ai.util.formatRupiah
import com.catalyst.ai.util.formatTanggalReadable
import java.io.File

private val SAMPLE_VOICE_PROMPTS = listOf(
    "Beli kopi kenangan 28rb pakai DANA",
    "Makan siang nasi padang 35 ribu tunai",
    "Bayar tagihan listrik 350rb lewat BCA",
    "Terima gaji 8 juta masuk Mandiri"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceScreen(
    vm: VoiceViewModel,
    onBack: () -> Unit,
    onEditFull: (String) -> Unit
) {
    val ctx = LocalContext.current
    val state by vm.state.collectAsState()
    val transcript by vm.transcript.collectAsState()
    val customCategories by CustomCategoryRegistry.flow.collectAsState()
    val allCategories = rememberCategoryOptions()
    val samplePrompts = remember(customCategories) {
        VoiceCategoryMatcher.buildVoiceSamplePrompts(customCategories)
    }

    val sttAvailable = remember { SpeechRecognizer.isRecognitionAvailable(ctx) }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var audioFile by remember { mutableStateOf<File?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val latestVm by rememberUpdatedState(vm)

    fun startSpeechCapture() {
        if (sttAvailable) {
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(ctx)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    latestVm.onRmsChanged(rmsdB)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    val cur = latestVm.transcript.value
                    if (cur.isNotBlank() && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        latestVm.onFinalSpeech(cur)
                    } else {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Ucapan tidak terbaca. Coba dekatkan ke mikrofon atau ketik langsung."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara terdeteksi. Coba lagi."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Koneksi pengenal suara bermasalah."
                            else -> "Gagal mengenali suara (kode $error)."
                        }
                        latestVm.setError(msg)
                    }
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    latestVm.onFinalSpeech(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) latestVm.onPartialSpeech(partial, 2f)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer = sr
            latestVm.startListeningUi()
            sr.startListening(intent)
        } else {
            runCatching {
                val f = File(ctx.cacheDir, "catalyst_voice_${System.currentTimeMillis()}.m4a")
                val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(ctx)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                rec.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioSamplingRate(16000)
                    setAudioEncodingBitRate(32000)
                    setOutputFile(f.absolutePath)
                    prepare()
                    start()
                }
                mediaRecorder = rec
                audioFile = f
                latestVm.startRecordingAudioUi()
            }.onFailure { e ->
                latestVm.setError("Tidak bisa membuka mikrofon: ${e.message}")
            }
        }
    }

    fun stopAudioCaptureAndProcess() {
        val currentState = vm.state.value
        if (currentState is VoiceViewModel.VoiceState.Listening) {
            recognizer?.stopListening()
            if (transcript.isNotBlank()) {
                vm.onFinalSpeech(transcript)
            }
        } else if (currentState is VoiceViewModel.VoiceState.RecordingAudio) {
            runCatching { mediaRecorder?.stop() }
            runCatching { mediaRecorder?.release() }
            mediaRecorder = null
            val bytes = audioFile?.let { f -> runCatching { f.readBytes() }.getOrNull().also { f.delete() } }
            audioFile = null
            if (bytes != null && bytes.isNotEmpty()) {
                vm.analyzeAudio(bytes)
            } else {
                vm.setError("Rekaman audio kosong.")
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) startSpeechCapture()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recognizer?.destroy() }
            runCatching {
                mediaRecorder?.stop()
                mediaRecorder?.release()
            }
            audioFile?.delete()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Catat Suara AI", fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (val s = state) {
                is VoiceViewModel.VoiceState.Saved -> {
                    VoiceSavedCard(
                        summary = s.summary,
                        onRecordAgain = {
                            vm.updateTranscript("")
                            vm.reset()
                        },
                        onDone = onBack
                    )
                }

                is VoiceViewModel.VoiceState.Preview -> {
                    VoicePreviewCard(
                        transcript = s.transcript,
                        result = s.result,
                        usedGemini = s.usedGemini,
                        allCategories = allCategories,
                        customCategoryNames = customCategories.map { it.name }.toSet(),
                        onSelectCategory = vm::selectPreviewCategory,
                        onSaveDirect = { vm.saveDirectly(s.result) },
                        onEditFull = { onEditFull(s.parsedJson) },
                        onRetry = { vm.reset() }
                    )
                }

                else -> {
                    val isListening = s is VoiceViewModel.VoiceState.Listening ||
                        s is VoiceViewModel.VoiceState.RecordingAudio
                    val isProcessing = s is VoiceViewModel.VoiceState.Processing
                    val rms = (s as? VoiceViewModel.VoiceState.Listening)?.rmsDb ?: 0f

                    VoiceMicStage(
                        isListening = isListening,
                        isProcessing = isProcessing,
                        processingLabel = (s as? VoiceViewModel.VoiceState.Processing)?.label.orEmpty(),
                        rmsDb = rms,
                        subtitle = when (s) {
                            is VoiceViewModel.VoiceState.Listening -> "Sedang mendengarkan… sebutkan nominal & dompetmu"
                            is VoiceViewModel.VoiceState.RecordingAudio -> "Merekam audio untuk Gemini AI… tap lagi untuk selesai"
                            is VoiceViewModel.VoiceState.Processing -> s.label
                            else -> "Tap tombol mikrofon lalu ucapkan transaksimu secara alami"
                        },
                        onMicClick = {
                            when {
                                isProcessing -> Unit
                                isListening -> stopAudioCaptureAndProcess()
                                !hasMicPermission -> permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                else -> startSpeechCapture()
                            }
                        }
                    )

                    if (s is VoiceViewModel.VoiceState.Error) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Rose100,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                s.message,
                                color = Rose700,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    TranscriptCommandCard(
                        transcript = transcript,
                        isProcessing = isProcessing,
                        onTranscriptChange = vm::updateTranscript,
                        onClear = { vm.updateTranscript("") },
                        onProcess = { vm.analyzeText(transcript) }
                    )

                    if (customCategories.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Kategori kustom aktif (sebutkan langsung saat bicara):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(customCategories, key = { it.name }) { cat ->
                                    val st = styleForCategory(cat.name)
                                    Surface(
                                        onClick = {
                                            if (!isProcessing) {
                                                val cur = transcript.trim()
                                                val next = if (cur.isBlank()) {
                                                    "Bayar ${cat.name} "
                                                } else if (cur.contains(cat.name, ignoreCase = true)) {
                                                    cur
                                                } else {
                                                    "$cur kategori ${cat.name}"
                                                }
                                                vm.updateTranscript(next)
                                            }
                                        },
                                        shape = CircleShape,
                                        color = st.background.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, st.tint.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CategoryIcon(st, tint = st.tint, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                cat.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = st.tint
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Contoh kalimat cepat (tap untuk langsung coba):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            samplePrompts.forEach { sample ->
                                Surface(
                                    onClick = { if (!isProcessing) vm.analyzeText(sample) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            sample,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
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

@Composable
private fun VoiceMicStage(
    isListening: Boolean,
    isProcessing: Boolean,
    processingLabel: String,
    rmsDb: Float,
    subtitle: String,
    onMicClick: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "micPulse")
    val pulse by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(880),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(640),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wavePhase"
    )
    val rmsScale by animateFloatAsState(
        targetValue = if (isListening) (1f + (rmsDb.coerceIn(0f, 12f) / 34f)) else 1f,
        label = "rmsScale"
    )

    val brandGrad = LocalBrandGradient.current
    val primaryCol = MaterialTheme.colorScheme.primary
    val secondaryCol = MaterialTheme.colorScheme.secondary
    val stageBg = if (isListening) {
        Brush.verticalGradient(listOf(primaryCol.copy(alpha = 0.18f), secondaryCol.copy(alpha = 0.14f)))
    } else {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f)))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (isListening) primaryCol.copy(alpha = 0.48f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(stageBg)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = if (isListening) Rose100 else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isListening) Rose600 else if (isProcessing) primaryCol else Emerald700)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isProcessing -> "Menganalisis dengan AI..."
                            isListening -> "Mikrofon Aktif"
                            else -> "Siap Mendengarkan"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isListening) Rose700 else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier.size(146.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isListening) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .scale(pulse * rmsScale)
                            .clip(CircleShape)
                            .background(secondaryCol.copy(alpha = 0.17f))
                    )
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .scale(rmsScale)
                            .clip(CircleShape)
                            .background(primaryCol.copy(alpha = 0.24f))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(114.dp)
                            .clip(CircleShape)
                            .background(primaryCol.copy(alpha = 0.10f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (isListening) listOf(Rose600, primaryCol)
                                else brandGrad
                            )
                        )
                        .clickable(enabled = !isProcessing, onClick = onMicClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isListening) "Selesai" else "Mulai rekam",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            if (isListening) {
                val energy = (rmsDb.coerceIn(0f, 10f) / 10f)
                val barMultipliers = listOf(0.45f, 0.8f, 1f, 0.72f, 0.5f)
                Row(
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    barMultipliers.forEachIndexed { idx, base ->
                        val swing = if (idx % 2 == 0) wavePhase else 1f - wavePhase
                        val h = (10f + (16f * base * (0.4f + 0.6f * swing) * (0.5f + 0.5f * energy))).dp
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(h)
                                .clip(CircleShape)
                                .background(primaryCol)
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }

            Text(
                text = if (isProcessing) processingLabel else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun TranscriptCommandCard(
    transcript: String,
    isProcessing: Boolean,
    onTranscriptChange: (String) -> Unit,
    onClear: () -> Unit,
    onProcess: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        label = "voiceFieldBorder"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Teks Suara / Perintah Cepat",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AnimatedVisibility(
                    visible = transcript.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = "Bersihkan",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onClear)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(if (focused) 1.3.dp else 1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopStart
                    ) {
                        BasicTextField(
                            value = transcript,
                            onValueChange = onTranscriptChange,
                            minLines = 2,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.isFocused },
                            decorationBox = { innerTextField ->
                                if (transcript.isEmpty()) {
                                    Text(
                                        text = "Contoh: Beli kopi kenangan 28 ribu pakai DANA",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                    if (transcript.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Hapus teks",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(18.dp)
                                .clickable(onClick = onClear)
                        )
                    }
                }
            }

            Button(
                onClick = onProcess,
                enabled = transcript.isNotBlank() && !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Proses dengan AI", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun VoicePreviewCard(
    transcript: String,
    result: ReceiptParseResult,
    usedGemini: Boolean,
    allCategories: List<String>,
    customCategoryNames: Set<String>,
    onSelectCategory: (String) -> Unit,
    onSaveDirect: () -> Unit,
    onEditFull: () -> Unit,
    onRetry: () -> Unit
) {
    val isIncome = result.tipe.equals("Pemasukan", ignoreCase = true)
    val isCashTransfer = VoiceCategoryMatcher.isCashWithdrawalResult(result)
    val catStyle = styleForCategory(if (isCashTransfer) "Transfer" else result.kategori)
    val accStyle = styleForAccount(result.akun)
    val akunName = result.akun.ifBlank { "Tunai" }
    val orderedCategories = remember(allCategories, customCategoryNames, result.kategori) {
        val current = result.kategori.ifBlank { "Lainnya" }
        val customSet = customCategoryNames.map { it.lowercase() }.toSet()
        val customs = allCategories.filter { it.lowercase() in customSet && !it.equals(current, true) }
        val rest = allCategories.filter { !it.equals(current, true) && it.lowercase() !in customSet }
        listOf(current) + customs + rest
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        if (usedGemini) "✨ Diproses Gemini AI" else "Parser Suara Lokal",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accStyle.background
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountLogoBadge(
                            accountName = akunName,
                            size = 20.dp,
                            cornerRadius = 6.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isCashTransfer) "$akunName → Tunai" else akunName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accStyle.tint
                        )
                    }
                }
            }

            if (transcript.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "“$transcript”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(catStyle.background),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryIcon(catStyle, tint = catStyle.tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        result.merchant.ifBlank { result.kategori },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${result.kategori.ifBlank { "Lainnya" }} · ${formatTanggalReadable(result.tanggal)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isCashTransfer -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    isIncome -> Emerald100.copy(alpha = 0.55f)
                    else -> Rose100.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        when {
                            isCashTransfer -> "🔁 ${formatRupiah(result.total)}"
                            isIncome -> "+ ${formatRupiah(result.total)}"
                            else -> "- ${formatRupiah(result.total)}"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            isCashTransfer -> MaterialTheme.colorScheme.onPrimaryContainer
                            isIncome -> Emerald700
                            else -> Rose700
                        }
                    )
                    if (isCashTransfer) {
                        Text(
                            "Perpindahan saldo otomatis: $akunName → Tunai",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Ganti kategori cepat:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(orderedCategories, key = { it }) { catName ->
                        val active = catName.equals(result.kategori, ignoreCase = true)
                        val st = styleForCategory(catName)
                        Surface(
                            onClick = { onSelectCategory(catName) },
                            shape = CircleShape,
                            color = if (active) st.background else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) st.tint else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIcon(st, tint = st.tint, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    catName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) st.tint else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEditFull,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit Lengkap")
                }
                Button(
                    onClick = onSaveDirect,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp),
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Simpan", fontWeight = FontWeight.SemiBold)
                }
            }

            TextButton(
                onClick = onRetry,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ulangi Rekam")
            }
        }
    }
}

@Composable
private fun VoiceSavedCard(
    summary: String,
    onRecordAgain: () -> Unit,
    onDone: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Emerald100),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Emerald700,
                    modifier = Modifier.size(40.dp)
                )
            }
            Text("Transaksi Tercatat!", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRecordAgain,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape
                ) { Text("Catat Lagi") }
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape
                ) { Text("Selesai") }
            }
        }
    }
}
