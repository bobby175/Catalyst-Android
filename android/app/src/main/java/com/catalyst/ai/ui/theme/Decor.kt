package com.catalyst.ai.ui.theme

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/** Brush gradient brand (berry → orchid → periwinkle). */
fun brandBrush(): Brush = Brush.linearGradient(BrandGradientColors)

/**
 * Latar header bergaya "candy": gradient brand + gelembung dan kilau lembut.
 * Dipakai di header Home/Statistik/Money/Pengaturan, layar kunci, dan onboarding
 * supaya semua layar punya nuansa yang sama. Konten di atasnya tetap putih.
 */
fun Modifier.brandHeaderBackground(shape: Shape = RectangleShape): Modifier =
    this
        .clip(shape)
        .background(brandBrush())
        .drawBehind { drawCuteBubbles() }

private fun DrawScope.drawCuteBubbles() {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    // Gelembung besar di kanan atas & kiri bawah
    drawCircle(Color.White.copy(alpha = 0.10f), radius = w * 0.30f, center = Offset(w * 0.95f, h * 0.02f))
    drawCircle(Color.White.copy(alpha = 0.06f), radius = w * 0.22f, center = Offset(w * 0.04f, h * 1.02f))
    // Gelembung kecil yang "melayang"
    drawCircle(Color.White.copy(alpha = 0.14f), radius = 7.dp.toPx(), center = Offset(w * 0.68f, h * 0.24f))
    drawCircle(Peach300.copy(alpha = 0.30f), radius = 4.dp.toPx(), center = Offset(w * 0.90f, h * 0.70f))
    // Kilau bintang 4 sudut
    drawSparkle(Offset(w * 0.80f, h * 0.48f), 7.dp.toPx(), Color.White.copy(alpha = 0.55f))
    drawSparkle(Offset(w * 0.56f, h * 0.12f), 4.5.dp.toPx(), Butter300.copy(alpha = 0.65f))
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
