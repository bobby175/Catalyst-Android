package com.catalyst.ai.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream

/**
 * Baca gambar dari Uri, perkecil (maks sisi terpanjang [maxSide] px), lalu kompres ke JPEG
 * (target ≤ ~1,2 MB) agar hemat kuota saat dikirim ke Gemini.
 */
fun compressImageUri(ctx: Context, uri: Uri, maxSide: Int = 2000): ByteArray? = runCatching {
    val raw = ctx.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "Tidak bisa membuka gambar" }.readBytes()
    }
    compressImageBytes(raw, maxSide)
}.getOrNull()

fun compressImageBytes(raw: ByteArray, maxSide: Int = 2000): ByteArray {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) {
        sample *= 2
    }
    val bmp = BitmapFactory.decodeByteArray(
        raw, 0, raw.size,
        BitmapFactory.Options().apply { inSampleSize = sample }
    ) ?: return raw

    val longest = maxOf(bmp.width, bmp.height)
    val scaled = if (longest > maxSide) {
        val ratio = maxSide.toFloat() / longest
        Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt(), (bmp.height * ratio).toInt(), true)
    } else bmp

    val out = ByteArrayOutputStream()
    var quality = 85
    do {
        out.reset()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        quality -= 10
    } while (out.size() > 1_200_000 && quality >= 35)
    return out.toByteArray()
}
