package com.catalyst.ai.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Brush gradient brand dinamis mengikuti tema warna aktif. */
@Composable
fun brandBrush(): Brush = Brush.linearGradient(LocalBrandGradient.current)

/**
 * Latar header dinamis: gradient tema warna aktif + gelembung/kilau lembut
 * atau animasi vektor lucu 60fps ketika tema animasi aktif (Kucing Neko, Shiba, Sakura, Astronot, Paus).
 * Parameter [overrideTheme] berguna untuk menampilkan preview hidup tiap tema di Galeri Tema.
 */
fun Modifier.brandHeaderBackground(
    shape: Shape = RectangleShape,
    overrideTheme: AppColorTheme? = null,
    useDarkGradient: Boolean = false
): Modifier = composed {
    val activeTheme = overrideTheme ?: LocalAppColorTheme.current
    val grad = when {
        overrideTheme != null -> if (useDarkGradient) overrideTheme.darkGradient else overrideTheme.lightGradient
        else -> LocalBrandGradient.current
    }

    if (!activeTheme.animated) {
        this
            .clip(shape)
            .background(Brush.linearGradient(grad))
            .drawBehind { drawCuteBubbles() }
    } else {
        val transition = rememberInfiniteTransition(label = "theme_anim_${activeTheme.id}")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        this
            .clip(shape)
            .background(Brush.linearGradient(grad))
            .drawBehind {
                drawCuteBubbles(soft = true)
                when (activeTheme) {
                    AppColorTheme.NEKO -> drawNekoScene(phase)
                    AppColorTheme.SHIBA -> drawShibaScene(phase)
                    AppColorTheme.SAKURA -> drawSakuraBunnyScene(phase)
                    AppColorTheme.ASTRONAUT -> drawAstronautCatScene(phase)
                    AppColorTheme.AQUARIUM -> drawAquariumWhaleScene(phase)
                    else -> Unit
                }
            }
    }
}

private fun DrawScope.drawCuteBubbles(soft: Boolean = false) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val mult = if (soft) 0.55f else 1f

    drawCircle(Color.White.copy(alpha = 0.10f * mult), radius = w * 0.30f, center = Offset(w * 0.95f, h * 0.02f))
    drawCircle(Color.White.copy(alpha = 0.06f * mult), radius = w * 0.22f, center = Offset(w * 0.04f, h * 1.02f))
    drawCircle(Color.White.copy(alpha = 0.14f * mult), radius = 7.dp.toPx(), center = Offset(w * 0.68f, h * 0.24f))
    drawCircle(Color.White.copy(alpha = 0.22f * mult), radius = 4.dp.toPx(), center = Offset(w * 0.90f, h * 0.70f))
    drawSparkle(Offset(w * 0.80f, h * 0.48f), 7.dp.toPx(), Color.White.copy(alpha = 0.55f * mult))
    drawSparkle(Offset(w * 0.56f, h * 0.12f), 4.5.dp.toPx(), Color.White.copy(alpha = 0.48f * mult))
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val (cx, cy) = center
    val path = Path().apply {
        moveTo(cx, cy - radius)
        quadraticTo(cx, cy, cx + radius, cy)
        quadraticTo(cx, cy, cx, cy + radius)
        quadraticTo(cx, cy, cx - radius, cy)
        quadraticTo(cx, cy, cx, cy - radius)
        close()
    }
    drawPath(path, color)
}

// =========================================================================
// 1. KUCING NEKO — Kucing mengintip, berkedip, ekor goyang & jejak kaki 🐾
// =========================================================================
private fun DrawScope.drawNekoScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val scale = (minOf(w, h * 1.6f) / 180f).coerceIn(0.45f, 1.35f)
    val rad = phase * 2f * PI.toFloat()

    // 3 Jejak kaki kucing melayang pelan ke atas
    val pawOffsets = listOf(Triple(0.18f, 0.0f, 0.85f), Triple(0.54f, 0.34f, 0.72f), Triple(0.76f, 0.68f, 0.80f))
    pawOffsets.forEach { (xFrac, pShift, sz) ->
        val p = (phase + pShift) % 1f
        val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.28f
        val px = w * xFrac + sin(rad + pShift * 6f) * 8f * scale
        val py = h * (0.95f - p * 0.85f)
        drawCatPaw(Offset(px, py), 8.5f * scale * sz, Color.White.copy(alpha = alpha))
    }

    // Kucing lucu mengintip di sisi kanan bawah header
    val bob = sin(rad * 2f) * 3.5f * scale
    val catX = w * 0.86f
    val catY = h * 0.76f + bob
    val headR = 22f * scale
    val bodyColor = Color.White.copy(alpha = 0.30f)
    val innerEar = Color(0xFFFFD1E8).copy(alpha = 0.48f)
    val detailColor = Color.White.copy(alpha = 0.78f)

    // Ekor melengkung bergoyang
    val tailWag = sin(rad * 3f) * 9f * scale
    val tailPath = Path().apply {
        moveTo(catX - headR * 0.95f, catY + headR * 0.55f)
        quadraticTo(
            catX - headR * 1.75f, catY + headR * 0.1f + tailWag * 0.4f,
            catX - headR * 1.45f + tailWag, catY - headR * 0.45f
        )
    }
    drawPath(tailPath, bodyColor, style = Stroke(width = 5.5f * scale, cap = StrokeCap.Round))

    // Telinga kiri & kanan (sedikit bergerak)
    val earTwitch = sin(rad * 4f) * 2.5f
    rotate(degrees = earTwitch, pivot = Offset(catX - headR * 0.55f, catY - headR * 0.55f)) {
        val leftEar = Path().apply {
            moveTo(catX - headR * 0.92f, catY - headR * 0.15f)
            lineTo(catX - headR * 0.72f, catY - headR * 1.28f)
            lineTo(catX - headR * 0.10f, catY - headR * 0.72f)
            close()
        }
        drawPath(leftEar, bodyColor)
        val leftInner = Path().apply {
            moveTo(catX - headR * 0.76f, catY - headR * 0.30f)
            lineTo(catX - headR * 0.66f, catY - headR * 1.02f)
            lineTo(catX - headR * 0.25f, catY - headR * 0.68f)
            close()
        }
        drawPath(leftInner, innerEar)
    }
    rotate(degrees = -earTwitch, pivot = Offset(catX + headR * 0.55f, catY - headR * 0.55f)) {
        val rightEar = Path().apply {
            moveTo(catX + headR * 0.92f, catY - headR * 0.15f)
            lineTo(catX + headR * 0.72f, catY - headR * 1.28f)
            lineTo(catX + headR * 0.10f, catY - headR * 0.72f)
            close()
        }
        drawPath(rightEar, bodyColor)
        val rightInner = Path().apply {
            moveTo(catX + headR * 0.76f, catY - headR * 0.30f)
            lineTo(catX + headR * 0.66f, catY - headR * 1.02f)
            lineTo(catX + headR * 0.25f, catY - headR * 0.68f)
            close()
        }
        drawPath(rightInner, innerEar)
    }

    // Kepala kucing bulat lembut
    drawOval(
        color = bodyColor,
        topLeft = Offset(catX - headR * 1.08f, catY - headR * 0.88f),
        size = Size(headR * 2.16f, headR * 1.76f)
    )

    // Mata berkedip (kedip cepat di 2 momen per siklus)
    val blinking = (phase in 0.22f..0.26f) || (phase in 0.74f..0.78f)
    val eyeY = catY - headR * 0.08f
    val eyeDx = headR * 0.42f
    if (blinking) {
        drawLine(detailColor, Offset(catX - eyeDx - 3.5f * scale, eyeY), Offset(catX - eyeDx + 3.5f * scale, eyeY), strokeWidth = 2f * scale, cap = StrokeCap.Round)
        drawLine(detailColor, Offset(catX + eyeDx - 3.5f * scale, eyeY), Offset(catX + eyeDx + 3.5f * scale, eyeY), strokeWidth = 2f * scale, cap = StrokeCap.Round)
    } else {
        drawCircle(detailColor, radius = 3.1f * scale, center = Offset(catX - eyeDx, eyeY))
        drawCircle(detailColor, radius = 3.1f * scale, center = Offset(catX + eyeDx, eyeY))
    }

    // Pipi merona & hidung kecil + kumis
    drawCircle(innerEar, radius = 4f * scale, center = Offset(catX - headR * 0.65f, catY + headR * 0.16f))
    drawCircle(innerEar, radius = 4f * scale, center = Offset(catX + headR * 0.65f, catY + headR * 0.16f))
    drawCircle(detailColor, radius = 2.2f * scale, center = Offset(catX, catY + headR * 0.14f))

    // Kumis kanan-kiri
    val wStroke = 1.3f * scale
    drawLine(detailColor.copy(alpha = 0.6f), Offset(catX - headR * 0.55f, catY + headR * 0.12f), Offset(catX - headR * 1.25f, catY + headR * 0.02f), wStroke, StrokeCap.Round)
    drawLine(detailColor.copy(alpha = 0.6f), Offset(catX - headR * 0.55f, catY + headR * 0.26f), Offset(catX - headR * 1.22f, catY + headR * 0.34f), wStroke, StrokeCap.Round)
    drawLine(detailColor.copy(alpha = 0.6f), Offset(catX + headR * 0.55f, catY + headR * 0.12f), Offset(catX + headR * 1.25f, catY + headR * 0.02f), wStroke, StrokeCap.Round)
    drawLine(detailColor.copy(alpha = 0.6f), Offset(catX + headR * 0.55f, catY + headR * 0.26f), Offset(catX + headR * 1.22f, catY + headR * 0.34f), wStroke, StrokeCap.Round)
}

private fun DrawScope.drawCatPaw(center: Offset, sizePx: Float, color: Color) {
    drawOval(color, Offset(center.x - sizePx * 0.65f, center.y - sizePx * 0.2f), Size(sizePx * 1.3f, sizePx * 0.95f))
    val toeR = sizePx * 0.28f
    drawCircle(color, toeR, Offset(center.x - sizePx * 0.62f, center.y - sizePx * 0.45f))
    drawCircle(color, toeR, Offset(center.x - sizePx * 0.22f, center.y - sizePx * 0.72f))
    drawCircle(color, toeR, Offset(center.x + sizePx * 0.22f, center.y - sizePx * 0.72f))
    drawCircle(color, toeR, Offset(center.x + sizePx * 0.62f, center.y - sizePx * 0.45f))
}

// =========================================================================
// 2. SHIBA CERIA — Shiba lucu goyang telinga & hati kecil melayang 🐶💛
// =========================================================================
private fun DrawScope.drawShibaScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val scale = (minOf(w, h * 1.6f) / 180f).coerceIn(0.45f, 1.35f)
    val rad = phase * 2f * PI.toFloat()

    // Hati mungil melayang
    listOf(0.22f to 0.0f, 0.62f to 0.42f, 0.80f to 0.75f).forEach { (xf, shift) ->
        val p = (phase + shift) % 1f
        val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.34f
        drawMiniHeart(
            Offset(w * xf + sin(rad + shift * 5f) * 7f * scale, h * (0.90f - p * 0.78f)),
            7.5f * scale,
            Color.White.copy(alpha = alpha)
        )
    }

    val bounce = abs(sin(rad * 2f)) * -5f * scale
    val cx = w * 0.85f
    val cy = h * 0.74f + bounce
    val r = 22f * scale
    val fur = Color.White.copy(alpha = 0.30f)
    val cheek = Color(0xFFFFF3C4).copy(alpha = 0.45f)
    val ink = Color.White.copy(alpha = 0.82f)

    // Telinga Shiba lebar & ceria
    val wiggle = sin(rad * 3f) * 5f
    rotate(wiggle, Offset(cx - r * 0.6f, cy - r * 0.5f)) {
        val le = Path().apply {
            moveTo(cx - r * 0.98f, cy - r * 0.1f)
            lineTo(cx - r * 0.85f, cy - r * 1.22f)
            lineTo(cx - r * 0.18f, cy - r * 0.78f)
            close()
        }
        drawPath(le, fur)
    }
    rotate(-wiggle, Offset(cx + r * 0.6f, cy - r * 0.5f)) {
        val re = Path().apply {
            moveTo(cx + r * 0.98f, cy - r * 0.1f)
            lineTo(cx + r * 0.85f, cy - r * 1.22f)
            lineTo(cx + r * 0.18f, cy - r * 0.78f)
            close()
        }
        drawPath(re, fur)
    }

    // Kepala & pipi tembem Shiba
    drawOval(fur, Offset(cx - r * 1.15f, cy - r * 0.85f), Size(r * 2.3f, r * 1.72f))
    drawOval(cheek, Offset(cx - r * 0.78f, cy - r * 0.05f), Size(r * 1.56f, r * 0.88f))

    // Alis bulat khas Shiba
    drawCircle(ink.copy(alpha = 0.75f), 2.4f * scale, Offset(cx - r * 0.38f, cy - r * 0.42f))
    drawCircle(ink.copy(alpha = 0.75f), 2.4f * scale, Offset(cx + r * 0.38f, cy - r * 0.42f))

    // Mata tersenyum / berkedip
    val blink = phase in 0.46f..0.52f
    val eyeY = cy - r * 0.12f
    if (blink) {
        drawLine(ink, Offset(cx - r * 0.54f, eyeY), Offset(cx - r * 0.24f, eyeY), 2f * scale, StrokeCap.Round)
        drawLine(ink, Offset(cx + r * 0.24f, eyeY), Offset(cx + r * 0.54f, eyeY), 2f * scale, StrokeCap.Round)
    } else {
        drawCircle(ink, 3f * scale, Offset(cx - r * 0.39f, eyeY))
        drawCircle(ink, 3f * scale, Offset(cx + r * 0.39f, eyeY))
    }
    // Hidung oval
    drawOval(ink, Offset(cx - 3.5f * scale, cy + r * 0.08f), Size(7f * scale, 4.8f * scale))
}

private fun DrawScope.drawMiniHeart(center: Offset, sizePx: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y + sizePx * 0.45f)
        cubicTo(center.x - sizePx, center.y - sizePx * 0.1f, center.x - sizePx * 0.65f, center.y - sizePx * 0.85f, center.x, center.y - sizePx * 0.30f)
        cubicTo(center.x + sizePx * 0.65f, center.y - sizePx * 0.85f, center.x + sizePx, center.y - sizePx * 0.1f, center.x, center.y + sizePx * 0.45f)
        close()
    }
    drawPath(p, color)
}

// =========================================================================
// 3. SAKURA & KELINCI — Kelopak sakura berjatuhan & kelinci mengintip 🌸🐰
// =========================================================================
private fun DrawScope.drawSakuraBunnyScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val scale = (minOf(w, h * 1.6f) / 180f).coerceIn(0.45f, 1.35f)
    val rad = phase * 2f * PI.toFloat()

    // 7 kelopak sakura jatuh menyamping lembut
    val petals = listOf(0.08f, 0.22f, 0.37f, 0.52f, 0.67f, 0.81f, 0.93f)
    petals.forEachIndexed { idx, xBase ->
        val p = (phase + idx * 0.143f) % 1f
        val px = (w * xBase + p * w * 0.18f + sin(rad + idx * 1.3f) * 10f * scale) % (w + 20f)
        val py = -12f + p * (h + 24f)
        val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.45f
        rotate(degrees = p * 220f + idx * 35f, pivot = Offset(px, py)) {
            drawOval(
                color = Color(0xFFFFE4F2).copy(alpha = alpha),
                topLeft = Offset(px - 6f * scale, py - 3.3f * scale),
                size = Size(12f * scale, 6.6f * scale)
            )
        }
    }

    // Kelinci mungil di kanan bawah
    val hop = abs(sin(rad * 2f)) * -4.5f * scale
    val bx = w * 0.86f
    val by = h * 0.78f + hop
    val r = 19f * scale
    val bodyCol = Color.White.copy(alpha = 0.32f)
    val earInner = Color(0xFFFFD6EC).copy(alpha = 0.50f)
    val eyeCol = Color.White.copy(alpha = 0.82f)

    // Dua telinga kelinci panjang sedikit bergoyang
    val earSway = sin(rad * 3f) * 6f
    rotate(degrees = -8f + earSway, pivot = Offset(bx - r * 0.35f, by - r * 0.6f)) {
        drawRoundRect(bodyCol, Offset(bx - r * 0.68f, by - r * 2.15f), Size(r * 0.56f, r * 1.65f), CornerRadius(r * 0.3f))
        drawRoundRect(earInner, Offset(bx - r * 0.56f, by - r * 1.92f), Size(r * 0.30f, r * 1.22f), CornerRadius(r * 0.2f))
    }
    rotate(degrees = 10f - earSway, pivot = Offset(bx + r * 0.35f, by - r * 0.6f)) {
        drawRoundRect(bodyCol, Offset(bx + r * 0.12f, by - r * 2.15f), Size(r * 0.56f, r * 1.65f), CornerRadius(r * 0.3f))
        drawRoundRect(earInner, Offset(bx + r * 0.25f, by - r * 1.92f), Size(r * 0.30f, r * 1.22f), CornerRadius(r * 0.2f))
    }

    drawOval(bodyCol, Offset(bx - r, by - r * 0.82f), Size(r * 2f, r * 1.65f))
    val blink = phase in 0.30f..0.34f
    val ey = by - r * 0.05f
    if (blink) {
        drawLine(eyeCol, Offset(bx - r * 0.45f, ey), Offset(bx - r * 0.20f, ey), 1.8f * scale, StrokeCap.Round)
        drawLine(eyeCol, Offset(bx + r * 0.20f, ey), Offset(bx + r * 0.45f, ey), 1.8f * scale, StrokeCap.Round)
    } else {
        drawCircle(eyeCol, 2.8f * scale, Offset(bx - r * 0.34f, ey))
        drawCircle(eyeCol, 2.8f * scale, Offset(bx + r * 0.34f, ey))
    }
    drawCircle(earInner, 3.6f * scale, Offset(bx - r * 0.62f, by + r * 0.22f))
    drawCircle(earInner, 3.6f * scale, Offset(bx + r * 0.62f, by + r * 0.22f))
    drawCircle(eyeCol, 2f * scale, Offset(bx, by + r * 0.18f))
}

// =========================================================================
// 4. KUCING ASTRONOT — Galaksi, bintang berkedip, meteor & kucing helm 🚀🐱
// =========================================================================
private fun DrawScope.drawAstronautCatScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val scale = (minOf(w, h * 1.6f) / 180f).coerceIn(0.45f, 1.35f)
    val rad = phase * 2f * PI.toFloat()

    // Bintang berkedip
    val stars = listOf(
        Triple(0.14f, 0.22f, 0.0f),
        Triple(0.32f, 0.72f, 0.25f),
        Triple(0.50f, 0.20f, 0.50f),
        Triple(0.66f, 0.58f, 0.75f),
        Triple(0.92f, 0.24f, 0.40f)
    )
    stars.forEach { (xf, yf, sh) ->
        val tw = 0.25f + 0.55f * (0.5f + 0.5f * sin(rad * 3f + sh * 6.28f))
        drawSparkle(Offset(w * xf, h * yf), 5.5f * scale, Color.White.copy(alpha = tw))
    }

    // Meteor / bintang jatuh periodik
    if (phase < 0.35f) {
        val mp = phase / 0.35f
        val mx = w * (0.12f + mp * 0.62f)
        val my = h * (0.10f + mp * 0.42f)
        val ma = sin(mp * PI.toFloat()).coerceIn(0f, 1f) * 0.65f
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = ma)),
                start = Offset(mx - 36f * scale, my - 20f * scale),
                end = Offset(mx, my)
            ),
            start = Offset(mx - 36f * scale, my - 20f * scale),
            end = Offset(mx, my),
            strokeWidth = 2f * scale,
            cap = StrokeCap.Round
        )
        drawCircle(Color.White.copy(alpha = ma), 2.5f * scale, Offset(mx, my))
    }

    // Planet cincin mungil di kiri atas
    val plX = w * 0.62f
    val plY = h * 0.26f + cos(rad) * 2.5f * scale
    drawCircle(Color(0xFF67E8F9).copy(alpha = 0.26f), 9f * scale, Offset(plX, plY))
    rotate(-18f, Offset(plX, plY)) {
        drawOval(
            Color.White.copy(alpha = 0.32f),
            Offset(plX - 15f * scale, plY - 3.2f * scale),
            Size(30f * scale, 6.4f * scale),
            style = Stroke(width = 1.6f * scale)
        )
    }

    // Kucing astronot melayang tanpa gravitasi
    val floatY = sin(rad * 2f) * 6f * scale
    val tilt = sin(rad * 2f) * 7f
    val ax = w * 0.85f
    val ay = h * 0.62f + floatY
    val hr = 22f * scale

    rotate(tilt, Offset(ax, ay)) {
        // Helm kaca astronot
        drawCircle(Color.White.copy(alpha = 0.16f), hr, Offset(ax, ay))
        drawCircle(Color.White.copy(alpha = 0.48f), hr, Offset(ax, ay), style = Stroke(width = 1.8f * scale))
        // Telinga kucing di dalam helm
        val earL = Path().apply {
            moveTo(ax - hr * 0.56f, ay - hr * 0.08f)
            lineTo(ax - hr * 0.44f, ay - hr * 0.72f)
            lineTo(ax - hr * 0.08f, ay - hr * 0.40f)
            close()
        }
        val earR = Path().apply {
            moveTo(ax + hr * 0.56f, ay - hr * 0.08f)
            lineTo(ax + hr * 0.44f, ay - hr * 0.72f)
            lineTo(ax + hr * 0.08f, ay - hr * 0.40f)
            close()
        }
        val catFace = Color.White.copy(alpha = 0.36f)
        drawPath(earL, catFace)
        drawPath(earR, catFace)
        drawCircle(catFace, hr * 0.58f, Offset(ax, ay + hr * 0.08f))
        // Mata berkilau
        drawCircle(Color.White.copy(alpha = 0.88f), 2.6f * scale, Offset(ax - hr * 0.24f, ay + hr * 0.05f))
        drawCircle(Color.White.copy(alpha = 0.88f), 2.6f * scale, Offset(ax + hr * 0.24f, ay + hr * 0.05f))
        // Kilau kaca helm
        drawCircle(Color.White.copy(alpha = 0.55f), 3f * scale, Offset(ax - hr * 0.48f, ay - hr * 0.46f))
    }
}

// =========================================================================
// 5. PAUS & UBUR-UBUR — Paus mungil berenang, ubur-ubur & gelembung air 🐳🫧
// =========================================================================
private fun DrawScope.drawAquariumWhaleScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val scale = (minOf(w, h * 1.6f) / 180f).coerceIn(0.45f, 1.35f)
    val rad = phase * 2f * PI.toFloat()

    // Gelembung air naik
    listOf(Triple(0.16f, 0.0f, 5.5f), Triple(0.36f, 0.30f, 4f), Triple(0.58f, 0.55f, 6f), Triple(0.75f, 0.80f, 3.8f)).forEach { (xf, sh, r) ->
        val p = (phase + sh) % 1f
        val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.42f
        val bx = w * xf + sin(rad * 2f + sh * 6f) * 6f * scale
        val by = h * (0.96f - p * 0.90f)
        drawCircle(Color.White.copy(alpha = alpha), r * scale, Offset(bx, by), style = Stroke(width = 1.4f * scale))
        drawCircle(Color.White.copy(alpha = alpha * 0.7f), r * 0.28f * scale, Offset(bx - r * 0.3f * scale, by - r * 0.3f * scale))
    }

    // Ubur-ubur lembut mengapung di sisi kiri/tengah
    val jx = w * 0.64f + cos(rad) * 6f * scale
    val jy = h * 0.34f + sin(rad * 2f) * 6f * scale
    val jr = 12f * scale
    val jCol = Color.White.copy(alpha = 0.26f)
    drawArc(jCol, 180f, 180f, true, Offset(jx - jr, jy - jr), Size(jr * 2f, jr * 1.6f))
    for (t in -1..1) {
        val tx = jx + t * jr * 0.45f
        val sway = sin(rad * 3f + t) * 3f * scale
        val tent = Path().apply {
            moveTo(tx, jy - jr * 0.2f)
            quadraticTo(tx + sway, jy + jr * 0.5f, tx - sway * 0.6f, jy + jr * 1.15f)
        }
        drawPath(tent, jCol, style = Stroke(width = 1.6f * scale, cap = StrokeCap.Round))
    }

    // Paus mungil menggemaskan di kanan bawah
    val wx = w * 0.84f + sin(rad) * 6f * scale
    val wy = h * 0.74f + sin(rad * 2f) * 4f * scale
    val wr = 24f * scale
    val whaleCol = Color.White.copy(alpha = 0.30f)
    val ink = Color.White.copy(alpha = 0.85f)

    // Badan paus bulat lucu
    drawOval(whaleCol, Offset(wx - wr * 1.05f, wy - wr * 0.68f), Size(wr * 2.0f, wr * 1.32f))
    // Ekor paus kecil bergoyang
    val tailMove = sin(rad * 3f) * 5f
    rotate(tailMove, Offset(wx + wr * 0.90f, wy)) {
        val fin = Path().apply {
            moveTo(wx + wr * 0.80f, wy)
            lineTo(wx + wr * 1.38f, wy - wr * 0.48f)
            lineTo(wx + wr * 1.24f, wy)
            lineTo(wx + wr * 1.38f, wy + wr * 0.42f)
            close()
        }
        drawPath(fin, whaleCol)
    }
    // Mata paus & percikan air di atas kepala
    drawCircle(ink, 2.7f * scale, Offset(wx - wr * 0.52f, wy - wr * 0.08f))
    val spoutAlpha = (0.3f + 0.45f * abs(sin(rad * 2f))).coerceIn(0f, 0.75f)
    val spoutL = Path().apply {
        moveTo(wx - wr * 0.15f, wy - wr * 0.68f)
        quadraticTo(wx - wr * 0.25f, wy - wr * 1.18f, wx - wr * 0.55f, wy - wr * 1.08f)
    }
    val spoutR = Path().apply {
        moveTo(wx - wr * 0.15f, wy - wr * 0.68f)
        quadraticTo(wx - wr * 0.02f, wy - wr * 1.18f, wx + wr * 0.24f, wy - wr * 1.08f)
    }
    drawPath(spoutL, Color.White.copy(alpha = spoutAlpha), style = Stroke(width = 1.6f * scale, cap = StrokeCap.Round))
    drawPath(spoutR, Color.White.copy(alpha = spoutAlpha), style = Stroke(width = 1.6f * scale, cap = StrokeCap.Round))
}
