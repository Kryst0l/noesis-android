package com.noesis.app.core

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache

data class ProfileAppCandidate(
    val packageName: String,
    val label: String,
    val isWorkProfile: Boolean
) {
    val encodedTarget: String
        get() = "$packageName|${if (isWorkProfile) "work" else "personal"}"
}

/**
 * Discovers and launches any installed app across BOTH Personal & Android Work Profiles,
 * as well as external web/deep links for Home Screen quick-launch shortcuts.
 */
object AppShortcutLauncher {

    fun loadAllProfileApps(context: Context): List<ProfileAppCandidate> {
        val result = mutableListOf<ProfileAppCandidate>()
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val myHandle = Process.myUserHandle()

        if (userManager != null && launcherApps != null) {
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myHandle))
            for (handle in profiles) {
                val isWork = handle != myHandle
                val activities = runCatching { launcherApps.getActivityList(null, handle) }.getOrDefault(emptyList())
                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    if (pkg == context.packageName) continue
                    val label = info.label?.toString()?.trim().orEmpty().ifBlank { pkg }
                    result.add(ProfileAppCandidate(packageName = pkg, label = label, isWorkProfile = isWork))
                }
            }
        }
        return result
            .distinctBy { it.encodedTarget }
            .sortedWith(compareBy<ProfileAppCandidate> { it.label.lowercase() }.thenBy { it.isWorkProfile })
    }

    fun launchEncodedApp(context: Context, encodedTarget: String) {
        val parts = encodedTarget.split('|')
        val pkg = parts.firstOrNull()?.trim().orEmpty()
        val preferWork = parts.getOrNull(1) == "work"
        if (pkg.isBlank()) return

        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val myHandle = Process.myUserHandle()

        if (userManager != null && launcherApps != null) {
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myHandle))
                .sortedBy { handle ->
                    val isWork = handle != myHandle
                    if (isWork == preferWork) 0 else 1
                }
            for (handle in profiles) {
                if (handle != myHandle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val quiet = runCatching { userManager.isQuietModeEnabled(handle) }.getOrDefault(false)
                    if (quiet) runCatching { userManager.requestQuietModeEnabled(false, handle) }
                }
                val activity = runCatching {
                    launcherApps.getActivityList(pkg, handle).firstOrNull()
                }.getOrNull()
                if (activity != null) {
                    if (runCatching { launcherApps.startMainActivity(activity.componentName, handle, null, null) }.isSuccess) {
                        return
                    }
                }
            }
        }

        val fallback = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (fallback != null && runCatching { context.startActivity(fallback) }.isSuccess) return

        val isEn = GatekeeperRuntimeCache.latestSettings.language == "en"
        Toast.makeText(
            context,
            if (isEn) "App not found or disabled" else "Приложение не найдено или отключено",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun launchLink(context: Context, rawUrl: String) {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return
        val normalized = if (clean.contains("://")) clean else "https://$clean"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isFailure) {
            val isEn = GatekeeperRuntimeCache.latestSettings.language == "en"
            Toast.makeText(
                context,
                if (isEn) "Could not open link" else "Не удалось открыть ссылку",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
