package com.catalyst.ai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.util.formatRupiahDigitsOnly
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Helper murni untuk animasi Smooth Count-Up / Count-Down (Opsi 3) + Pil Delta.
 */
object AnimatedCurrencyHelper {
    fun easeOutCubic(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        val inv = 1f - c
        return 1f - inv * inv * inv
    }

    fun interpolateAmount(from: Double, to: Double, progress: Float): Double {
        val p = progress.coerceIn(0f, 1f).toDouble()
        return from + (to - from) * p
    }

    /**
     * Menghitung selisih nominal (delta) untuk pil perubahan.
     * Mengembalikan null saat inisialisasi pertama ([previous] == null)
     * atau perubahan terlalu kecil (< Rp 0.5).
     */
    fun computeDeltaOrNull(previous: Double?, current: Double): Double? {
        if (previous == null) return null
        val diff = current - previous
        return if (abs(diff) >= 0.5) diff else null
    }

    fun formatDeltaPill(delta: Double): String {
        val sign = if (delta >= 0.0) "+Rp " else "−Rp "
        return sign + formatRupiahDigitsOnly(abs(delta))
    }
}

data class AnimatedCurrencyState(
    val displayValue: Double,
    val activeDelta: Double? = null,
    /** +1 = naik (hijau), -1 = turun (merah), 0 = normal */
    val flashDirection: Int = 0
)

private val EaseOutCubicEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Menganimasikan nominal Rupiah secara halus (Smooth Count-Up / Count-Down):
 * - Saat layar pertama kali dibuka: menghitung naik/turun mulus dari 0 ke nominal aktual (~700ms).
 * - Saat nominal berubah (transaksi baru / sync): menghitung dari nominal lama ke baru (~520ms),
 *   menampilkan pil delta sementara (+Rp / −Rp), dan memberi sinyal kilau warna halus.
 * - Saat [hidden] == true: langsung berhenti tanpa membocorkan angka.
 */
@Composable
fun rememberAnimatedCurrencyValue(
    target: Double,
    hidden: Boolean = false,
    initialDurationMs: Int = 700,
    updateDurationMs: Int = 520
): AnimatedCurrencyState {
    val safeTarget = if (target.isFinite()) target else 0.0
    var hasInitialized by remember { mutableStateOf(false) }
    var lastTarget by remember { mutableStateOf<Double?>(null) }
    var displayVal by remember { mutableDoubleStateOf(if (hidden) safeTarget else 0.0) }
    var activeDelta by remember { mutableStateOf<Double?>(null) }
    var flashDir by remember { mutableIntStateOf(0) }
    val progressAnim = remember { Animatable(1f) }

    LaunchedEffect(safeTarget, hidden) {
        if (hidden) {
            displayVal = safeTarget
            activeDelta = null
            flashDir = 0
            lastTarget = safeTarget
            hasInitialized = true
            return@LaunchedEffect
        }

        val prev = lastTarget
        if (!hasInitialized) {
            hasInitialized = true
            lastTarget = safeTarget
            if (abs(safeTarget) < 0.5) {
                displayVal = safeTarget
                return@LaunchedEffect
            }
            val startFrom = 0.0
            progressAnim.snapTo(0f)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = initialDurationMs, easing = EaseOutCubicEasing)
            ) {
                displayVal = AnimatedCurrencyHelper.interpolateAmount(startFrom, safeTarget, value)
            }
            displayVal = safeTarget
            return@LaunchedEffect
        }

        val delta = AnimatedCurrencyHelper.computeDeltaOrNull(prev, safeTarget)
        if (delta == null) {
            displayVal = safeTarget
            lastTarget = safeTarget
            return@LaunchedEffect
        }

        val startFrom = displayVal
        lastTarget = safeTarget
        activeDelta = delta
        flashDir = if (delta > 0.0) 1 else -1

        progressAnim.snapTo(0f)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = updateDurationMs, easing = EaseOutCubicEasing)
        ) {
            displayVal = AnimatedCurrencyHelper.interpolateAmount(startFrom, safeTarget, value)
        }
        displayVal = safeTarget

        delay(450L)
        flashDir = 0
        delay(1750L)
        activeDelta = null
    }

    return AnimatedCurrencyState(
        displayValue = displayVal,
        activeDelta = if (hidden) null else activeDelta,
        flashDirection = if (hidden) 0 else flashDir
    )
}

/**
 * Pil delta melayang singkat (+Rp / −Rp) di samping Total Aset saat ada transaksi baru.
 */
@Composable
fun FloatingDeltaPill(
    delta: Double?,
    modifier: Modifier = Modifier
) {
    val lastValid = remember { mutableStateOf<Double?>(null) }
    if (delta != null) lastValid.value = delta
    val shown = lastValid.value

    AnimatedVisibility(
        visible = delta != null,
        enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.88f) + slideInVertically(tween(200)) { it / 3 },
        exit = fadeOut(tween(320)) + scaleOut(tween(280), targetScale = 0.92f) + slideOutVertically(tween(320)) { -it / 3 },
        modifier = modifier
    ) {
        if (shown != null) {
            val isPos = shown >= 0.0
            val bg = if (isPos) Color(0x4710B981) else Color(0x4DF43F5E)
            val fg = if (isPos) Color(0xFFBBF7D0) else Color(0xFFFECDD3)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = AnimatedCurrencyHelper.formatDeltaPill(shown),
                    color = fg,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 13.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}
