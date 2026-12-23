package com.catalyst.ai.notification

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.catalyst.ai.data.SettingsRepository

/** true kalau izin runtime POST_NOTIFICATIONS (Android 13+) belum diberikan. */
fun needsNotificationRuntimePermission(ctx: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/**
 * Minta izin notifikasi sekali saja (Android 13+) saat pertama masuk aplikasi, supaya
 * notifikasi "pencatatan berhasil" bisa tampil. Kalau ditolak, tidak ditanya ulang;
 * user bisa mengaktifkannya lagi dari Pengaturan → Notifikasi.
 */
@Composable
fun AskNotificationPermissionOnce(settings: SettingsRepository) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* status izin dibaca ulang setiap kali notifikasi akan dikirim */ }
    LaunchedEffect(Unit) {
        if (settings.get().successNotifEnabled &&
            !settings.wasNotifPermissionAsked() &&
            needsNotificationRuntimePermission(ctx)
        ) {
            settings.markNotifPermissionAsked()
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Buka halaman pengaturan notifikasi aplikasi ini di sistem. */
fun openAppNotificationSettings(ctx: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
    } else {
        Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", ctx.packageName, null)
        )
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(intent) }
}
