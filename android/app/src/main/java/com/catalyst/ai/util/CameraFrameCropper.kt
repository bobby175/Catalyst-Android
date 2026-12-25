package com.catalyst.ai.util

import kotlin.math.max
import kotlin.math.roundToInt

data class PixelCropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

/**
 * Menghitung area crop piksel yang presisi pada bitmap hasil jepretan kamera
 * agar HANYA area di dalam bingkai viewfinder (`FILL_CENTER`) yang diambil.
 */
object CameraFrameCropper {
    const val DEFAULT_FRAME_LEFT = 0.085f
    const val DEFAULT_FRAME_TOP = 0.16f
    const val DEFAULT_FRAME_WIDTH = 0.83f
    const val DEFAULT_FRAME_HEIGHT = 0.56f

    fun computeCropRect(
        bitmapWidth: Int,
        bitmapHeight: Int,
        previewWidth: Int,
        previewHeight: Int,
        frameLeftRatio: Float = DEFAULT_FRAME_LEFT,
        frameTopRatio: Float = DEFAULT_FRAME_TOP,
        frameWidthRatio: Float = DEFAULT_FRAME_WIDTH,
        frameHeightRatio: Float = DEFAULT_FRAME_HEIGHT
    ): PixelCropRect {
        if (bitmapWidth <= 1 || bitmapHeight <= 1) {
            return PixelCropRect(0, 0, max(1, bitmapWidth), max(1, bitmapHeight))
        }
        val safeLeftRatio = frameLeftRatio.coerceIn(0f, 0.95f)
        val safeTopRatio = frameTopRatio.coerceIn(0f, 0.95f)
        val safeWidthRatio = frameWidthRatio.coerceIn(0.05f, 1f - safeLeftRatio)
        val safeHeightRatio = frameHeightRatio.coerceIn(0.05f, 1f - safeTopRatio)

        // Jika dimensi preview belum terbaca, gunakan rasio langsung terhadap bitmap
        if (previewWidth <= 0 || previewHeight <= 0) {
            val l = (bitmapWidth * safeLeftRatio).roundToInt().coerceIn(0, bitmapWidth - 1)
            val t = (bitmapHeight * safeTopRatio).roundToInt().coerceIn(0, bitmapHeight - 1)
            val w = (bitmapWidth * safeWidthRatio).roundToInt().coerceIn(1, bitmapWidth - l)
            val h = (bitmapHeight * safeHeightRatio).roundToInt().coerceIn(1, bitmapHeight - t)
            return PixelCropRect(l, t, w, h)
        }

        // Pemetaan balik persis dari PreviewView ScaleType.FILL_CENTER
        val scale = max(
            previewWidth.toFloat() / bitmapWidth.toFloat(),
            previewHeight.toFloat() / bitmapHeight.toFloat()
        )
        val displayedW = bitmapWidth * scale
        val displayedH = bitmapHeight * scale
        val offsetX = (displayedW - previewWidth) / 2f
        val offsetY = (displayedH - previewHeight) / 2f

        val pxLeft = safeLeftRatio * previewWidth
        val pxTop = safeTopRatio * previewHeight
        val pxRight = (safeLeftRatio + safeWidthRatio) * previewWidth
        val pxBottom = (safeTopRatio + safeHeightRatio) * previewHeight

        val bxLeft = ((pxLeft + offsetX) / scale).roundToInt().coerceIn(0, bitmapWidth - 1)
        val byTop = ((pxTop + offsetY) / scale).roundToInt().coerceIn(0, bitmapHeight - 1)
        val bxRight = ((pxRight + offsetX) / scale).roundToInt().coerceIn(bxLeft + 1, bitmapWidth)
        val byBottom = ((pxBottom + offsetY) / scale).roundToInt().coerceIn(byTop + 1, bitmapHeight)

        return PixelCropRect(
            left = bxLeft,
            top = byTop,
            width = (bxRight - bxLeft).coerceAtLeast(1),
            height = (byBottom - byTop).coerceAtLeast(1)
        )
    }
}
