package com.catalyst.ai.network

import com.catalyst.ai.BuildConfig
import com.catalyst.ai.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class AppUpdateInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkUrl: String = "",
    val releaseNotes: String = "",
    val publishedAt: String = ""
)

object AppVersionComparator {
    fun isUpdateAvailable(
        currentCode: Int,
        currentName: String,
        remoteCode: Int,
        remoteName: String
    ): Boolean {
        if (remoteCode > currentCode) return true
        if (remoteCode == currentCode && remoteCode > 0) {
            return compareSemver(remoteName, currentName) > 0
        }
        if (remoteCode <= 0 && remoteName.isNotBlank()) {
            return compareSemver(remoteName, currentName) > 0
        }
        return false
    }

    internal fun compareSemver(a: String, b: String): Int {
        val pa = parseParts(a)
        val pb = parseParts(b)
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun parseParts(v: String): List<Int> =
        v.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
}

class AppUpdateChecker(
    http: OkHttpClient,
    private val json: Json,
    private val settings: SettingsRepository
) {
    private val quickHttp: OkHttpClient = http.newBuilder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdate(force: Boolean = false): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && now - settings.lastUpdateCheckAt() < CHECK_INTERVAL_MS) {
            return@withContext Result.success(null)
        }
        runCatching {
            var lastErr: Throwable? = null
            var info: AppUpdateInfo? = null
            for (baseUrl in MANIFEST_URLS) {
                try {
                    val req = Request.Builder()
                        .url("$baseUrl?t=$now")
                        .header("Cache-Control", "no-cache")
                        .get()
                        .build()
                    quickHttp.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                        info = json.decodeFromString(AppUpdateInfo.serializer(), body)
                    }
                    if (info != null) break
                } catch (e: Throwable) {
                    lastErr = e
                }
            }
            val parsed = info ?: throw (lastErr ?: IOException("Gagal mengambil version.json"))
            settings.setLastUpdateCheckAt(now)
            if (parsed.apkUrl.isNotBlank() &&
                AppVersionComparator.isUpdateAvailable(
                    currentCode = BuildConfig.VERSION_CODE,
                    currentName = BuildConfig.VERSION_NAME,
                    remoteCode = parsed.versionCode,
                    remoteName = parsed.versionName
                )
            ) {
                parsed
            } else {
                null
            }
        }
    }

    companion object {
        val MANIFEST_URLS = listOf(
            "https://raw.githubusercontent.com/bobby175/FileApk/main/Catalyst/version.json",
            "https://cdn.jsdelivr.net/gh/bobby175/FileApk@main/Catalyst/version.json",
            "https://dashboard-catat-keuangan.vercel.app/version.json",
            "https://raw.githubusercontent.com/bobby175/Dashboard/main/version.json"
        )
        const val MANIFEST_URL = "https://raw.githubusercontent.com/bobby175/FileApk/main/Catalyst/version.json"
        private const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    }
}
