package com.catalyst.ai.ui.screen

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.ui.AiChatMessage
import com.catalyst.ai.ui.AiFinanceViewModel
import com.catalyst.ai.ui.theme.Amber500
import com.catalyst.ai.ui.theme.Emerald500
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.LocalBrandGradient
import com.catalyst.ai.ui.theme.Rose600
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class BubbleDockState(
    val onRightEdge: Boolean = true,
    val verticalFraction: Float = 0.76f
)

/**
 * Fisika posisi Floating AI Bubble:
 * - Selalu menempel (snap) HANYA di pinggir Kiri atau pinggir Kanan layar.
 * - Posisi vertikal dijaga aman di antara status bar dan bottom navigation bar.
 */
object FloatingBubblePhysics {
    fun snapToEdge(
        centerX: Float,
        centerY: Float,
        containerWidth: Float,
        containerHeight: Float,
        bubbleSizePx: Float,
        minTopPx: Float,
        maxBottomPx: Float
    ): BubbleDockState {
        val onRight = centerX >= (containerWidth / 2f)
        val topBound = minTopPx.coerceAtLeast(0f)
        val bottomBound = (maxBottomPx - bubbleSizePx).coerceAtLeast(topBound + 1f)
        val clampedTop = (centerY - bubbleSizePx / 2f).coerceIn(topBound, bottomBound)
        val frac = ((clampedTop - topBound) / (bottomBound - topBound)).coerceIn(0f, 1f)
        return BubbleDockState(onRightEdge = onRight, verticalFraction = frac)
    }

    fun computePixelPosition(
        dock: BubbleDockState,
        containerWidth: Float,
        bubbleSizePx: Float,
        edgeMarginPx: Float,
        minTopPx: Float,
        maxBottomPx: Float
    ): Pair<Float, Float> {
        val x = if (dock.onRightEdge) {
            (containerWidth - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        } else {
            edgeMarginPx
        }
        val topBound = minTopPx.coerceAtLeast(0f)
        val bottomBound = (maxBottomPx - bubbleSizePx).coerceAtLeast(topBound)
        val y = topBound + (bottomBound - topBound) * dock.verticalFraction.coerceIn(0f, 1f)
        return x to y
    }
}

private const val FLOATING_AI_PREFS = "catalyst_floating_ai_prefs"
private const val KEY_BUBBLE_RIGHT = "bubble_on_right"
private const val KEY_BUBBLE_Y_FRAC = "bubble_y_frac"

private val FLOATING_QUICK_PROMPTS = listOf(
    "Pos paling boros?",
    "Budget aman?",
    "Tips hemat bulan ini",
    "Cek kartu & hutang"
)

@Composable
fun FloatingAiChatOverlay(
    vm: AiFinanceViewModel,
    visible: Boolean,
    onExpandFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(FLOATING_AI_PREFS, Context.MODE_PRIVATE) }
    var dock by remember {
        mutableStateOf(
            BubbleDockState(
                onRightEdge = prefs.getBoolean(KEY_BUBBLE_RIGHT, true),
                verticalFraction = prefs.getFloat(KEY_BUBBLE_Y_FRAC, 0.76f).coerceIn(0f, 1f)
            )
        )
    }
    var chatOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = chatOpen) {
        chatOpen = false
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val bubbleSizeDp = 52.dp
        val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
        val edgeMarginPx = with(density) { 10.dp.toPx() }
        val minTopPx = with(density) { 88.dp.toPx() }
        val maxBottomPx = (containerH - with(density) { 116.dp.toPx() }).coerceAtLeast(minTopPx + bubbleSizePx)

        val initialPos = remember(dock, containerW, containerH) {
            FloatingBubblePhysics.computePixelPosition(
                dock = dock,
                containerWidth = containerW,
                bubbleSizePx = bubbleSizePx,
                edgeMarginPx = edgeMarginPx,
                minTopPx = minTopPx,
                maxBottomPx = maxBottomPx
            )
        }

        val animX = remember { Animatable(initialPos.first) }
        val animY = remember { Animatable(initialPos.second) }
        var isDragging by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        LaunchedEffect(containerW, containerH) {
            if (!isDragging && containerW > 0f && containerH > 0f) {
                val (tx, ty) = FloatingBubblePhysics.computePixelPosition(
                    dock = dock,
                    containerWidth = containerW,
                    bubbleSizePx = bubbleSizePx,
                    edgeMarginPx = edgeMarginPx,
                    minTopPx = minTopPx,
                    maxBottomPx = maxBottomPx
                )
                animX.snapTo(tx)
                animY.snapTo(ty)
            }
        }

        // Floating Chat Popup saat bubble diklik
        AnimatedVisibility(
            visible = chatOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { chatOpen = false }
            )
        }

        AnimatedVisibility(
            visible = chatOpen,
            enter = fadeIn() + scaleIn(
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(if (dock.onRightEdge) 0.92f else 0.08f, 0.85f)
            ),
            exit = fadeOut() + scaleOut(
                targetScale = 0.88f,
                transformOrigin = TransformOrigin(if (dock.onRightEdge) 0.92f else 0.08f, 0.85f)
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 14.dp, end = 14.dp, top = 56.dp, bottom = 92.dp)
        ) {
            FloatingAiChatCard(
                vm = vm,
                onExpandFullScreen = {
                    chatOpen = false
                    onExpandFullScreen()
                },
                onClose = { chatOpen = false }
            )
        }

        // Draggable Edge-Snap Floating AI Bubble (disembunyikan saat popup chat terbuka)
        val brandGrad = LocalBrandGradient.current
        if (!chatOpen && containerW > 0f && containerH > 0f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(animX.value.roundToInt(), animY.value.roundToInt()) }
                    .size(bubbleSizeDp)
                    .shadow(
                        elevation = if (isDragging) 14.dp else 8.dp,
                        shape = CircleShape,
                        ambientColor = brandGrad.first().copy(alpha = 0.40f),
                        spotColor = brandGrad.last().copy(alpha = 0.42f)
                    )
                    .clip(CircleShape)
                    .background(Brush.linearGradient(brandGrad))
                    .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                    .pointerInput(containerW, containerH) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                isDragging = false
                                val centerX = animX.value + bubbleSizePx / 2f
                                val centerY = animY.value + bubbleSizePx / 2f
                                val snapped = FloatingBubblePhysics.snapToEdge(
                                    centerX = centerX,
                                    centerY = centerY,
                                    containerWidth = containerW,
                                    containerHeight = containerH,
                                    bubbleSizePx = bubbleSizePx,
                                    minTopPx = minTopPx,
                                    maxBottomPx = maxBottomPx
                                )
                                dock = snapped
                                prefs.edit()
                                    .putBoolean(KEY_BUBBLE_RIGHT, snapped.onRightEdge)
                                    .putFloat(KEY_BUBBLE_Y_FRAC, snapped.verticalFraction)
                                    .apply()
                                val (tx, ty) = FloatingBubblePhysics.computePixelPosition(
                                    dock = snapped,
                                    containerWidth = containerW,
                                    bubbleSizePx = bubbleSizePx,
                                    edgeMarginPx = edgeMarginPx,
                                    minTopPx = minTopPx,
                                    maxBottomPx = maxBottomPx
                                )
                                scope.launch {
                                    launch {
                                        animX.animateTo(
                                            tx,
                                            animationSpec = spring(
                                                dampingRatio = 0.72f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                    launch {
                                        animY.animateTo(
                                            ty,
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                val (tx, ty) = FloatingBubblePhysics.computePixelPosition(
                                    dock = dock,
                                    containerWidth = containerW,
                                    bubbleSizePx = bubbleSizePx,
                                    edgeMarginPx = edgeMarginPx,
                                    minTopPx = minTopPx,
                                    maxBottomPx = maxBottomPx
                                )
                                scope.launch {
                                    animX.animateTo(tx)
                                    animY.animateTo(ty)
                                }
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val nextX = (animX.value + dragAmount.x)
                                .coerceIn(edgeMarginPx, (containerW - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                            val nextY = (animY.value + dragAmount.y)
                                .coerceIn(minTopPx, (maxBottomPx - bubbleSizePx).coerceAtLeast(minTopPx))
                            scope.launch {
                                animX.snapTo(nextX)
                                animY.snapTo(nextY)
                            }
                        }
                    }
                    .clickable {
                        vm.refreshSnapshot()
                        chatOpen = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Buka AI Finance Chat",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(Emerald500)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun FloatingAiChatCard(
    vm: AiFinanceViewModel,
    onExpandFullScreen: () -> Unit,
    onClose: () -> Unit
) {
    val state by vm.uiState.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.sending) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.76f)
            .shadow(18.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(Modifier.fillMaxSize()) {
            val brandGrad = LocalBrandGradient.current
            // Compact Brand Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(brandGrad))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "AI Finance Coach",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val score = state.snapshot?.healthScore
                    if (score != null) {
                        val badgeBg = when {
                            score >= 70 -> Emerald700
                            score >= 50 -> Amber500
                            else -> Rose600
                        }
                        Surface(
                            shape = CircleShape,
                            color = badgeBg.copy(alpha = 0.92f),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                "Skor $score/100 · ${state.snapshot?.healthLabel.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Text(
                            if (state.hasGeminiKey) "Gemini AI · Data Live" else "Analisis Lokal",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                IconButton(
                    onClick = vm::refreshSnapshot,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Perbarui data", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onExpandFullScreen,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.OpenInFull, contentDescription = "Layar penuh", tint = Color.White, modifier = Modifier.size(17.dp))
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }

            // Quick Prompt Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FLOATING_QUICK_PROMPTS.forEach { prompt ->
                    Surface(
                        onClick = { if (!state.sending) vm.ask(prompt) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    ) {
                        Text(
                            prompt,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    FloatingChatBubbleItem(msg)
                }
                if (state.sending) {
                    item(key = "floating_typing") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                "AI sedang menganalisis keuanganmu...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(400) },
                    placeholder = {
                        Text(
                            "Tanya keuanganmu...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                val canSend = input.isNotBlank() && !state.sending
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) Brush.linearGradient(brandGrad)
                            else Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        )
                        .clickable(enabled = canSend) {
                            val q = input.trim()
                            input = ""
                            vm.ask(q)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Kirim",
                        tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingChatBubbleItem(msg: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 270.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (msg.isUser) 16.dp else 4.dp,
                bottomEnd = if (msg.isUser) 4.dp else 16.dp
            ),
            color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = if (msg.isUser) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
