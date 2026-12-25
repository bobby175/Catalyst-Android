package com.catalyst.ai.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Pengelola penyimpanan foto struk & bukti transfer.
 *
 * - Mode Lokal: foto terkompresi disimpan permanen di folder internal aplikasi (`filesDir/receipts/`).
 * - Mode Cloud: foto tetap disimpan di cache lokal agar cepat & bisa dilihat offline, sekaligus
 *   diunggah ke Google Drive pribadi pengguna (folder `Catalyst Struk/`) via Apps Script `Code.gs v14`.
 */
class ReceiptPhotoStore(context: Context) {

    private val appContext = context.applicationContext
    private val receiptsDir: File by lazy {
        File(appContext.filesDir, "receipts").apply { if (!exists()) mkdirs() }
    }

    fun fileForTx(txId: String): File {
        val safe = txId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48).ifBlank { "rx_${System.currentTimeMillis()}" }
        return File(receiptsDir, "struk_$safe.jpg")
    }

    fun exists(localPath: String?): Boolean {
        val clean = localPath?.trim().orEmpty()
        return clean.isNotBlank() && File(clean).let { it.exists() && it.length() > 0L }
    }

    /** Kompres dan simpan dari [Uri] galeri/kamera ke folder internal receipts. Mengembalikan path file lokal. */
    suspend fun saveFromUri(uri: Uri, txId: String): String? = withContext(Dispatchers.IO) {
        val raw = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return@withContext null
        saveCompressedBytes(raw, txId)
    }

    /** Kompres dan simpan dari file sumber (mis. hasil kamera ScanScreen). */
    suspend fun saveFromFile(source: File, txId: String): String? = withContext(Dispatchers.IO) {
        if (!source.exists() || source.length() <= 0L) return@withContext null
        val raw = runCatching { source.readBytes() }.getOrNull() ?: return@withContext null
        saveCompressedBytes(raw, txId)
    }

    /** Kompres byte gambar mentah menjadi JPEG ringkas (~80-160 KB, max 1280px) lalu tulis ke disk. */
    suspend fun saveCompressedBytes(rawBytes: ByteArray, txId: String): String? = withContext(Dispatchers.IO) {
        if (rawBytes.isEmpty()) return@withContext null
        val jpegBytes = compressToReceiptJpeg(rawBytes) ?: return@withContext null
        val dst = fileForTx(txId)
        runCatching {
            FileOutputStream(dst).use { it.write(jpegBytes) }
            dst.absolutePath
        }.getOrNull()
    }

    /** Simpan hasil unduhan Base64 dari Google Drive ke cache lokal. */
    suspend fun saveBase64ToCache(base64: String, txId: String): String? = withContext(Dispatchers.IO) {
        val clean = base64.trim()
        if (clean.isBlank()) return@withContext null
        val bytes = runCatching { Base64.decode(clean, Base64.DEFAULT) }.getOrNull() ?: return@withContext null
        if (bytes.isEmpty()) return@withContext null
        val dst = fileForTx(txId)
        runCatching {
            FileOutputStream(dst).use { it.write(bytes) }
            dst.absolutePath
        }.getOrNull()
    }

    /** Baca file lokal sebagai Base64 (tanpa line-wrap) untuk diunggah ke Google Drive Apps Script. */
    suspend fun readAsBase64(localPath: String): String? = withContext(Dispatchers.IO) {
        val file = File(localPath)
        if (!file.exists() || file.length() <= 0L) return@withContext null
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@withContext null
        val ready = if (bytes.size > 450_000) compressToReceiptJpeg(bytes) ?: bytes else bytes
        Base64.encodeToString(ready, Base64.NO_WRAP)
    }

    /** Decode Bitmap dengan ukuran aman agar ringan di UI Jetpack Compose. */
    suspend fun decodeBitmap(localPath: String, maxDim: Int = 1280): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(localPath)
        if (!file.exists() || file.length() <= 0L) return@withContext null
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull()
    }

    fun deleteLocal(localPath: String?) {
        val clean = localPath?.trim().orEmpty()
        if (clean.isBlank()) return
        runCatching {
            val f = File(clean)
            if (f.exists() && f.parentFile?.absolutePath == receiptsDir.absolutePath) {
                f.delete()
            }
        }
    }

    fun clearAllLocal() {
        runCatching {
            receiptsDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun compressToReceiptJpeg(raw: ByteArray, maxDim: Int = 1280, quality: Int = 76): ByteArray? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sample = 1
            while (srcW / sample > maxDim * 2 || srcH / sample > maxDim * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, decodeOpts) ?: return@runCatching null

            val maxSide = maxOf(decoded.width, decoded.height)
            val scaled = if (maxSide > maxDim) {
                val ratio = maxDim.toFloat() / maxSide.toFloat()
                val nw = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val nh = (decoded.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, nw, nh, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            scaled.recycle()
            out.toByteArray()
        }.getOrNull()
    }
}
