package com.raspberry.client.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InstalledGameInfo(
    val installed: Boolean,
    val versionName: String? = null
)

object PackageUtils {
    fun getInstalledGameInfo(context: Context, packageName: String): InstalledGameInfo {
        if (packageName.isBlank()) return InstalledGameInfo(false)
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            InstalledGameInfo(installed = true, versionName = info.versionName ?: "Installed")
        } catch (_: PackageManager.NameNotFoundException) {
            InstalledGameInfo(installed = false, versionName = null)
        } catch (_: Exception) {
            InstalledGameInfo(installed = false, versionName = null)
        }
    }

    fun getLaunchIntent(context: Context, packageName: String): Intent? {
        return try {
            context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun createOverlayPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun trimLauncherMemory(context: Context) {
        try {
            context.cacheDir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        } catch (_: Exception) {
            // Best-effort cache trim
        }
        System.gc()
    }

    fun formatLastLaunched(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Never"
        val now = System.currentTimeMillis()
        val diffMs = (now - timestampMs).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            minutes < 60 * 24 -> "${minutes / 60}h ago"
            else -> {
                val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                fmt.format(Date(timestampMs))
            }
        }
    }
}
