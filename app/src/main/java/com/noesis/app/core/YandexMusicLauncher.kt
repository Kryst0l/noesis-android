package com.noesis.app.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache

/**
 * Work-Profile-aware native app launcher for Yandex Music (`ru.yandex.music`).
 * Prioritizes Android Work Profile (Shelter / Island / Managed Profile) via LauncherApps & IntentForwarderActivity
 * and NEVER dumps the user into a web browser tab.
 */
object YandexMusicLauncher {

    private const val YANDEX_MUSIC_PKG = "ru.yandex.music"

    private val browserKeywords = listOf(
        "chrome", "browser", "firefox", "opera", "sbrowser", "brave", "edge", "duckduckgo", "vivaldi", "kiwi", "ucmobile"
    )

    fun open(context: Context, customPlaylistUrl: String = "") {
        val deepLink = toYandexMusicDeepLink(customPlaylistUrl)

        // 1. If user saved a specific playlist link, try native yandexmusic:// deep link (supports Work Profile forwarder)
        if (deepLink != null && tryOpenViaNativeOrForwarder(context, deepLink)) {
            return
        }

        // 2. Primary Work Profile launch via UserManager.userProfiles + LauncherApps
        var workProfilePaused = false
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val myHandle = Process.myUserHandle()

        if (userManager != null && launcherApps != null) {
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(emptyList())
            // Prioritize Work Profile (handles != current personal handle) FIRST!
            val orderedProfiles = profiles.sortedBy { if (it != myHandle) 0 else 1 }

            for (handle in orderedProfiles) {
                val isOtherProfile = handle != myHandle
                if (isOtherProfile) {
                    val quiet = runCatching { userManager.isQuietModeEnabled(handle) }.getOrDefault(false)
                    if (quiet) {
                        workProfilePaused = true
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            runCatching { userManager.requestQuietModeEnabled(false, handle) }
                        }
                    }
                }

                val exactList = runCatching {
                    launcherApps.getActivityList(YANDEX_MUSIC_PKG, handle)
                }.getOrDefault(emptyList())

                val candidate = exactList.firstOrNull() ?: runCatching {
                    launcherApps.getActivityList(null, handle).firstOrNull { info ->
                        info.applicationInfo.packageName.contains("yandex.music", ignoreCase = true)
                    }
                }.getOrNull()

                if (candidate != null) {
                    val launched = runCatching {
                        launcherApps.startMainActivity(candidate.componentName, handle, null, null)
                    }.isSuccess
                    if (launched) return
                }
            }
        }

        // 3. Cross-profile IntentForwarderActivity via yandexmusic:// scheme (never opens browsers!)
        if (tryOpenViaNativeOrForwarder(context, "yandexmusic://main")) return
        if (tryOpenViaNativeOrForwarder(context, "https://music.yandex.ru/home", requireForwarderOrYandex = true)) return

        // 4. Personal profile direct launch fallback
        val personalIntent = context.packageManager.getLaunchIntentForPackage(YANDEX_MUSIC_PKG)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (personalIntent != null && runCatching { context.startActivity(personalIntent) }.isSuccess) {
            return
        }

        // 5. Never fall back to Chrome web browser! Inform clearly instead.
        val isEn = GatekeeperRuntimeCache.latestSettings.language == "en"
        val msg = if (workProfilePaused) {
            if (isEn) "Work Profile is paused — enable it in Quick Settings and try again"
            else "Рабочий профиль сейчас выключен — включите его в шторке и нажмите снова"
        } else {
            if (isEn) "Yandex Music not found (check if it is paused in Work Profile)"
            else "Яндекс Музыка не найдена (проверьте, не заморожена ли она в Рабочем профиле)"
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    private fun toYandexMusicDeepLink(rawUrl: String): String? {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return null
        if (clean.startsWith("yandexmusic://", ignoreCase = true)) return clean
        val withoutScheme = clean
            .removePrefix("https://")
            .removePrefix("http://")
        val path = when {
            withoutScheme.startsWith("music.yandex.", ignoreCase = true) -> {
                val slash = withoutScheme.indexOf('/')
                if (slash >= 0) withoutScheme.substring(slash + 1) else "main"
            }
            else -> return null
        }
        return "yandexmusic://${path.trimStart('/').ifBlank { "main" }}"
    }

    private fun tryOpenViaNativeOrForwarder(
        context: Context,
        uriString: String,
        requireForwarderOrYandex: Boolean = false
    ): Boolean {
        val pm = context.packageManager
        val baseIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val matches: List<ResolveInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(baseIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(baseIntent, PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList())

        val nonBrowserMatches = matches.filter { ri ->
            val pkg = ri.activityInfo?.packageName?.lowercase().orEmpty()
            val cls = ri.activityInfo?.name?.lowercase().orEmpty()
            val isBrowser = browserKeywords.any { pkg.contains(it) }
            if (isBrowser) return@filter false
            val isForwarder = pkg == "android" || cls.contains("forwarder") || cls.contains("crossprofile")
            val isYandexMusic = pkg.contains("yandex.music")
            if (requireForwarderOrYandex) (isForwarder || isYandexMusic) else (isForwarder || isYandexMusic || pkg.isNotBlank())
        }.sortedBy { ri ->
            val pkg = ri.activityInfo?.packageName?.lowercase().orEmpty()
            val cls = ri.activityInfo?.name?.lowercase().orEmpty()
            when {
                pkg == "android" || cls.contains("forwarder") || cls.contains("crossprofile") -> 0
                pkg.contains("yandex.music") -> 1
                else -> 2
            }
        }

        for (ri in nonBrowserMatches) {
            val ai = ri.activityInfo ?: continue
            val explicit = Intent(baseIntent).apply {
                component = ComponentName(ai.packageName, ai.name)
            }
            if (runCatching { context.startActivity(explicit) }.isSuccess) return true
        }
        return false
    }
}
