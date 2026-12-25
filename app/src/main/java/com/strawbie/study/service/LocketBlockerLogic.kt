package com.strawbie.study.service

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

/**
 * Pure, unit-testable policy deciding whether Locket should intercept a foreground app.
 */
object LocketBlockerLogic {
    private val alwaysAllowedPackages = setOf(
        "com.android.systemui",
        "com.android.settings",
        "com.android.dialer",
        "com.samsung.android.dialer",
        "com.android.incallui",
        "com.samsung.android.incallui",
        "com.google.android.dialer",
        "com.android.emergency",
        "com.sec.android.app.launcher",
    )

    fun shouldBlockPackage(
        targetPackage: String,
        selfPackage: String,
        locketEnabled: Boolean,
        locketMode: String, // "FOCUS_BLOCK" or "INDEFINITE"
        blockedPackages: Set<String>,
        isTimerRunningFocus: Boolean,
        isOnBreak: Boolean,
        tempUnlockedUntilMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!locketEnabled) return false
        if (targetPackage.isBlank() || targetPackage == selfPackage) return false
        if (targetPackage in alwaysAllowedPackages) return false
        if (targetPackage !in blockedPackages) return false
        if (nowMillis < tempUnlockedUntilMillis) return false

        return when (locketMode) {
            "INDEFINITE" -> true
            "FOCUS_BLOCK" -> isTimerRunningFocus && !isOnBreak
            else -> false
        }
    }
}

object LocketPermissionHelper {
    fun isAccessibilityEnabled(context: Context): Boolean {
        val expected = ComponentName(context, LocketAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }

    fun isUsageStatsGranted(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun isOverlayGranted(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun getLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolves
            .map {
                InstalledAppInfo(
                    packageName = it.activityInfo.packageName,
                    label = it.loadLabel(pm).toString(),
                )
            }
            .filter { it.packageName != context.packageName && it.label.isNotBlank() }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
