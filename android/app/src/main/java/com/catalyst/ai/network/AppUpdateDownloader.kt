package com.catalyst.ai.network

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.catalyst.ai.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()

    data class Downloading(
        val versionName: String,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateDownloadState() {
        val progress: Float?
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null

        val percent: Int?
            get() = progress?.let { (it * 100f).toInt().coerceIn(0, 100) }

        fun progressLabel(): String {
            val dl = AppUpdateDownloader.formatBytes(downloadedBytes)
            return if (totalBytes > 0L) {
                val tot = AppUpdateDownloader.formatBytes(totalBytes)
                "${percent ?: 0}% · $dl / $tot"
            } else {
                "Mengunduh · $dl"
            }
        }
    }

    data class ReadyToInstall(
        val versionName: String,
        val filePath: String
    ) : UpdateDownloadState()

    data class Failed(
        val versionName: String,
        val error: String
    ) : UpdateDownloadState()
}

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_INSTALL_PERMISSION,
    FILE_MISSING,
    FAILED
}

class AppUpdateDownloader(
    context: Context,
    http: OkHttpClient
) {
    private val appContext = context.applicationContext
    private val downloadHttp: OkHttpClient = http.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val state: StateFlow<UpdateDownloadState> = _state

    @Volatile private var activeJob: Job? = null
    @Volatile private var activeCall: Call? = null
    @Volatile private var autoPromptedPath: String? = null

    fun consumeAutoInstallPrompt(filePath: String): Boolean {
        if (filePath.isBlank() || autoPromptedPath == filePath) return false
        autoPromptedPath = filePath
        return true
    }

    fun startDownload(info: AppUpdateInfo, scope: CoroutineScope) {
        val urls = candidateDownloadUrls(info.apkUrl)
        if (urls.isEmpty()) {
            _state.value = UpdateDownloadState.Failed(info.versionName, "Tautan unduhan tidak valid.")
            return
        }

        val current = _state.value
        if (current is UpdateDownloadState.Downloading && current.versionName == info.versionName && activeJob?.isActive == true) {
            return
        }
        if (current is UpdateDownloadState.ReadyToInstall && current.versionName == info.versionName) {
            val existing = File(current.filePath)
            if (existing.exists() && existing.length() > MIN_APK_BYTES) {
                return
            }
        }

        cancelDownloadInternal(resetState = false)
        autoPromptedPath = null
        _state.value = UpdateDownloadState.Downloading(
            versionName = info.versionName,
            downloadedBytes = 0L,
            totalBytes = -1L
        )

        val job = scope.launch(Dispatchers.IO) {
            val dir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val safeVer = info.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }
            val targetFile = File(dir, "Catalyst-v$safeVer-release.apk")
            val partFile = File(dir, "Catalyst-v$safeVer-release.apk.part")

            // Bersihkan file unduhan lama agar cache tetap hemat
            dir.listFiles()?.forEach { f ->
                if (f.name != targetFile.name && f.name != partFile.name) {
                    runCatching { f.delete() }
                }
            }

            // Jika file versi ini sudah terunduh penuh & valid di cache, langsung siap pasang
            if (targetFile.exists() && targetFile.length() > MIN_APK_BYTES && hasValidApkHeader(targetFile)) {
                _state.value = UpdateDownloadState.ReadyToInstall(info.versionName, targetFile.absolutePath)
                return@launch
            }

            var lastError: Throwable? = null
            for (url in urls) {
                if (!isActive) break
                runCatching { partFile.delete() }
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("Cache-Control", "no-cache")
                        .get()
                        .build()
                    val call = downloadHttp.newCall(req)
                    activeCall = call
                    call.execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw IOException("Server merespons HTTP ${resp.code}")
                        }
                        val body = resp.body ?: throw IOException("Respons kosong dari server")
                        val totalBytes = body.contentLength()
                        val buf = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastEmitMs = 0L
                        var headerChecked = false

                        FileOutputStream(partFile).use { out ->
                            body.byteStream().use { input ->
                                while (true) {
                                    if (!isActive) throw CancellationException("Unduhan dibatalkan")
                                    val read = input.read(buf)
                                    if (read == -1) break
                                    if (!headerChecked && read >= 4) {
                                        if (!isValidApkHeader(buf, read)) {
                                            throw IOException("File yang diunduh bukan paket APK valid")
                                        }
                                        headerChecked = true
                                    }
                                    out.write(buf, 0, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmitMs >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                        lastEmitMs = now
                                        _state.value = UpdateDownloadState.Downloading(
                                            versionName = info.versionName,
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes
                                        )
                                    }
                                }
                            }
                        }

                        if (downloaded < MIN_APK_BYTES || !hasValidApkHeader(partFile)) {
                            throw IOException("File APK tidak lengkap atau rusak")
                        }
                        if (targetFile.exists()) targetFile.delete()
                        if (!partFile.renameTo(targetFile)) {
                            partFile.copyTo(targetFile, overwrite = true)
                            partFile.delete()
                        }
                        recordPendingUpdateMeta(appContext, targetFile.absolutePath, info.versionCode, info.versionName)
                        _state.value = UpdateDownloadState.ReadyToInstall(
                            versionName = info.versionName,
                            filePath = targetFile.absolutePath
                        )
                        return@launch
                    }
                } catch (ce: CancellationException) {
                    runCatching { partFile.delete() }
                    throw ce
                } catch (e: Throwable) {
                    runCatching { partFile.delete() }
                    lastError = e
                } finally {
                    activeCall = null
                }
            }

            if (isActive) {
                val msg = lastError?.message?.takeIf { it.isNotBlank() }
                    ?: "Gagal mengunduh pembaruan. Periksa koneksi internet."
                _state.value = UpdateDownloadState.Failed(info.versionName, msg)
            }
        }

        activeJob = job
        job.invokeOnCompletion { err ->
            if (err is CancellationException && _state.value is UpdateDownloadState.Downloading) {
                _state.value = UpdateDownloadState.Idle
            }
        }
    }

    fun cancelDownload() {
        cancelDownloadInternal(resetState = true)
    }

    /**
     * Hapus otomatis file APK update di cache internal yang versinya sudah terpasang
     * (`<= installedVersionName` atau `<= installedVersionCode`) beserta sisa file `.part`.
     */
    fun cleanupInstalledUpdates(
        installedVersionName: String = BuildConfig.VERSION_NAME,
        installedVersionCode: Int = BuildConfig.VERSION_CODE
    ): Int {
        if (_state.value is UpdateDownloadState.Downloading && activeJob?.isActive == true) {
            return 0
        }
        val deleted = cleanupInstalledUpdates(appContext, installedVersionName, installedVersionCode)
        val cur = _state.value
        if (cur is UpdateDownloadState.ReadyToInstall && !File(cur.filePath).exists()) {
            _state.value = UpdateDownloadState.Idle
        }
        return deleted
    }

    private fun cancelDownloadInternal(resetState: Boolean) {
        runCatching { activeCall?.cancel() }
        activeCall = null
        activeJob?.cancel()
        activeJob = null
        if (resetState) {
            _state.value = UpdateDownloadState.Idle
        }
    }

    fun launchInstall(context: Context, filePath: String): InstallLaunchResult {
        val file = File(filePath)
        if (!file.exists() || file.length() < MIN_APK_BYTES) {
            _state.value = UpdateDownloadState.Idle
            return InstallLaunchResult.FILE_MISSING
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                return InstallLaunchResult.NEEDS_INSTALL_PERMISSION
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.LAUNCHED
        } catch (_: Throwable) {
            InstallLaunchResult.FAILED
        }
    }

    private fun hasValidApkHeader(file: File): Boolean = runCatching {
        val buf = ByteArray(4)
        file.inputStream().use { inp ->
            val n = inp.read(buf)
            isValidApkHeader(buf, n)
        }
    }.getOrDefault(false)

    companion object {
        private const val MIN_APK_BYTES = 1_000_000L
        private const val CLEANUP_PREFS = "catalyst_update_cleanup"
        private const val KEY_PENDING_PATH = "pending_apk_path"
        private const val KEY_PENDING_CODE = "pending_apk_version_code"
        private const val KEY_PENDING_NAME = "pending_apk_version_name"
        private val CACHED_APK_VERSION_REGEX =
            Regex("""^Catalyst-v([^-]+)-release\.apk$""", RegexOption.IGNORE_CASE)

        internal fun recordPendingUpdateMeta(
            context: Context,
            filePath: String,
            versionCode: Int,
            versionName: String
        ) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(CLEANUP_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_PENDING_PATH, filePath)
                    .putInt(KEY_PENDING_CODE, versionCode)
                    .putString(KEY_PENDING_NAME, versionName)
                    .apply()
            }
        }

        fun shouldDeleteCachedUpdateFile(fileName: String, installedVersionName: String): Boolean {
            val clean = fileName.trim()
            if (clean.isEmpty()) return false
            if (clean.endsWith(".part", ignoreCase = true)) return true
            if (!clean.endsWith(".apk", ignoreCase = true)) return false
            val fileVersion = CACHED_APK_VERSION_REGEX.matchEntire(clean)?.groupValues?.getOrNull(1)
                ?.replace('_', '.')
                ?.trim()
                .orEmpty()
            if (fileVersion.isBlank()) return true
            return AppVersionComparator.compareSemver(fileVersion, installedVersionName) <= 0
        }

        fun cleanupInstalledUpdates(
            context: Context,
            installedVersionName: String = BuildConfig.VERSION_NAME,
            installedVersionCode: Int = BuildConfig.VERSION_CODE
        ): Int {
            val appCtx = context.applicationContext
            var deleted = 0

            // 1. Cek file pending yang tercatat saat unduhan terakhir selesai
            runCatching {
                val prefs = appCtx.getSharedPreferences(CLEANUP_PREFS, Context.MODE_PRIVATE)
                val pendingPath = prefs.getString(KEY_PENDING_PATH, "").orEmpty()
                val pendingCode = prefs.getInt(KEY_PENDING_CODE, 0)
                val pendingName = prefs.getString(KEY_PENDING_NAME, "").orEmpty()
                val alreadyInstalled = (pendingCode > 0 && installedVersionCode >= pendingCode) ||
                    (pendingName.isNotBlank() && AppVersionComparator.compareSemver(pendingName, installedVersionName) <= 0)
                if (pendingPath.isNotBlank() && alreadyInstalled) {
                    val pendingFile = File(pendingPath)
                    if (pendingFile.exists() && pendingFile.isFile && runCatching { pendingFile.delete() }.getOrDefault(false)) {
                        deleted++
                    }
                    prefs.edit().remove(KEY_PENDING_PATH).remove(KEY_PENDING_CODE).remove(KEY_PENDING_NAME).apply()
                }
            }

            // 2. Sapu bersih folder cacheDir/updates untuk semua APK lama/terpasang & sisa .part
            val dir = File(appCtx.cacheDir, "updates")
            if (!dir.exists() || !dir.isDirectory) return deleted
            dir.listFiles()?.forEach { f ->
                if (f.isFile && shouldDeleteCachedUpdateFile(f.name, installedVersionName)) {
                    if (runCatching { f.delete() }.getOrDefault(false)) deleted++
                }
            }
            if (dir.listFiles().isNullOrEmpty()) {
                runCatching { dir.delete() }
            }
            return deleted
        }

        fun isValidApkHeader(bytes: ByteArray, length: Int): Boolean {
            if (length < 4 || bytes.size < 4) return false
            return bytes[0] == 0x50.toByte() &&
                bytes[1] == 0x4B.toByte() &&
                bytes[2] == 0x03.toByte() &&
                bytes[3] == 0x04.toByte()
        }

        fun candidateDownloadUrls(primaryApkUrl: String): List<String> {
            val clean = primaryApkUrl.trim()
            if (clean.isBlank()) return emptyList()
            val out = mutableListOf(clean)
            val marker = "/downloads/"
            val idx = clean.indexOf(marker)
            if (idx > 0 && (
                    clean.contains("catalist.cv", ignoreCase = true) ||
                        clean.contains("dashboard-catat-keuangan.vercel.app", ignoreCase = true)
                    )
            ) {
                val fileName = clean.substring(idx + marker.length).substringBefore("?")
                if (fileName.endsWith(".apk", ignoreCase = true)) {
                    out.add("https://raw.githubusercontent.com/bobby175/Dashboard/main/downloads/$fileName")
                }
            }
            val rawPrefix = "https://raw.githubusercontent.com/bobby175/FileApk/main/"
            val ghRawPrefix = "https://github.com/bobby175/FileApk/raw/main/"
            if (clean.startsWith(rawPrefix, ignoreCase = true)) {
                val rel = clean.substring(rawPrefix.length).substringBefore("?")
                if (rel.endsWith(".apk", ignoreCase = true)) {
                    out.add("$ghRawPrefix$rel")
                }
            } else if (clean.startsWith(ghRawPrefix, ignoreCase = true)) {
                val rel = clean.substring(ghRawPrefix.length).substringBefore("?")
                if (rel.endsWith(".apk", ignoreCase = true)) {
                    out.add("$rawPrefix$rel")
                }
            }
            return out.distinct()
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) {
                String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", mb)
            } else {
                val kb = (bytes / 1024L).coerceAtLeast(1L)
                "$kb KB"
            }
        }
    }
}
