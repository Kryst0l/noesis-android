package com.noesis.app.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.widget.Toast

enum class MusicProvider(
    val id: String,
    val labelRu: String,
    val labelEn: String,
    val packageName: String
) {
    SPOTIFY("spotify", "Spotify", "Spotify", "com.spotify.music"),
    YT_MUSIC("yt_music", "YouTube Music", "YouTube Music", "com.google.android.apps.youtube.music"),
    APPLE_MUSIC("apple_music", "Apple Music", "Apple Music", "com.apple.android.music"),
    SOUNDCLOUD("soundcloud", "SoundCloud", "SoundCloud", "com.soundcloud.android"),
    DEEZER("deezer", "Deezer", "Deezer", "deezer.android.app"),
    YANDEX("yandex", "Яндекс Музыка", "Yandex Music", "ru.yandex.music"),
    VK_MUSIC("vk_music", "VK Музыка", "VK Music", "com.uma.musicvk"),
    CUSTOM("custom", "Своё приложение", "Custom App", "");

    companion object {
        fun fromId(id: String): MusicProvider = entries.firstOrNull { it.id == id } ?: SPOTIFY
    }
}

enum class AiAppProvider(
    val id: String,
    val label: String,
    val packageName: String,
    val webFallbackUrl: String
) {
    GEMINI("gemini", "Gemini", "com.google.android.apps.bard", "https://gemini.google.com/app"),
    CHATGPT("chatgpt", "ChatGPT", "com.openai.chatgpt", "https://chatgpt.com"),
    DEEPSEEK("deepseek", "DeepSeek", "com.deepseek.chat", "https://chat.deepseek.com"),
    CLAUDE("claude", "Claude", "com.anthropic.claude", "https://claude.ai"),
    PERPLEXITY("perplexity", "Perplexity", "ai.perplexity.app.android", "https://www.perplexity.ai"),
    GROK("grok", "Grok", "ai.x.grok", "https://grok.com"),
    COPILOT("copilot", "Copilot", "com.microsoft.copilot", "https://copilot.microsoft.com"),
    CUSTOM("custom", "Custom AI", "", "");

    companion object {
        fun fromId(id: String): AiAppProvider = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

/** A concrete app installation in a specific Android user profile (Personal or Work). */
data class InstalledProfileTarget(
    val providerId: String,
    val packageName: String,
    val label: String,
    val isWorkProfile: Boolean
) {
    val profilePref: String get() = if (isWorkProfile) "work" else "personal"
}

/**
 * Shared cross-profile engine: discovers and launches apps across Personal AND Android Work Profile
 * (Shelter / Island / managed profile) via UserManager + LauncherApps + IntentForwarderActivity.
 */
object CrossProfileLauncher {

    private val browserKeywords = listOf(
        "chrome", "browser", "firefox", "opera", "sbrowser", "brave", "edge", "duckduckgo", "vivaldi", "kiwi", "ucmobile"
    )

    /** Returns (handle, isWork) pairs where [pkg] has a launchable activity. */
    fun findInstallations(context: Context, pkg: String): List<Pair<UserHandle, Boolean>> {
        if (pkg.isBlank()) return emptyList()
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val myHandle = Process.myUserHandle()
        val result = mutableListOf<Pair<UserHandle, Boolean>>()
        if (userManager != null && launcherApps != null) {
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myHandle))
            for (handle in profiles) {
                val has = runCatching { launcherApps.getActivityList(pkg, handle).isNotEmpty() }.getOrDefault(false)
                if (has) result.add(handle to (handle != myHandle))
            }
        }
        if (result.none { !it.second }) {
            val personal = runCatching { context.packageManager.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (personal != null) result.add(0, myHandle to false)
        }
        return result
    }

    fun launchPackage(context: Context, pkg: String, profilePref: String): Boolean {
        if (pkg.isBlank()) return false
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val myHandle = Process.myUserHandle()

        if (userManager != null && launcherApps != null) {
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myHandle))
                .sortedBy { h ->
                    val isWork = h != myHandle
                    when (profilePref) {
                        "work" -> if (isWork) 0 else 1
                        "personal" -> if (isWork) 1 else 0
                        else -> if (isWork) 1 else 0
                    }
                }
            for (handle in profiles) {
                if (handle != myHandle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val quiet = runCatching { userManager.isQuietModeEnabled(handle) }.getOrDefault(false)
                    if (quiet) runCatching { userManager.requestQuietModeEnabled(false, handle) }
                }
                val activity = runCatching { launcherApps.getActivityList(pkg, handle).firstOrNull() }.getOrNull()
                if (activity != null && runCatching {
                        launcherApps.startMainActivity(activity.componentName, handle, null, null)
                    }.isSuccess
                ) return true
            }
        }
        val direct = context.packageManager.getLaunchIntentForPackage(pkg)?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return direct != null && runCatching { context.startActivity(direct) }.isSuccess
    }

    /**
     * Opens a deep link (chat URL / playlist) inside the target app, honoring the profile preference.
     * Work profile: tries cross-profile forwarder or native handler (never a browser) before falling back.
     */
    fun openDeepLink(context: Context, rawUrl: String, targetPkg: String, profilePref: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return false
        val uri = Uri.parse(if (clean.contains("://")) clean else "https://$clean")
        val installs = findInstallations(context, targetPkg)
        val hasPersonal = installs.any { !it.second }
        val hasWork = installs.any { it.second }

        val tryPersonalFirst = profilePref != "work" && hasPersonal
        if (tryPersonalFirst && targetPkg.isNotBlank()) {
            val direct = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(targetPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(direct) }.isSuccess) return true
        }

        if (hasWork || profilePref == "work") {
            if (tryForwarderOrNative(context, uri, targetPkg)) return true
        }

        if (targetPkg.isNotBlank() && hasPersonal) {
            val direct = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(targetPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(direct) }.isSuccess) return true
        }
        return false
    }

    private fun tryForwarderOrNative(context: Context, uri: Uri, targetPkg: String): Boolean {
        val pm = context.packageManager
        val base = Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val matches: List<ResolveInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(base, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(base, PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList())

        val candidates = matches.filter { ri ->
            val pkg = ri.activityInfo?.packageName?.lowercase().orEmpty()
            val cls = ri.activityInfo?.name?.lowercase().orEmpty()
            if (browserKeywords.any { pkg.contains(it) }) return@filter false
            val isForwarder = pkg == "android" || cls.contains("forwarder") || cls.contains("crossprofile")
            isForwarder || (targetPkg.isNotBlank() && pkg == targetPkg.lowercase())
        }.sortedBy { ri ->
            val pkg = ri.activityInfo?.packageName?.lowercase().orEmpty()
            val cls = ri.activityInfo?.name?.lowercase().orEmpty()
            if (pkg == "android" || cls.contains("forwarder") || cls.contains("crossprofile")) 0 else 1
        }
        for (ri in candidates) {
            val ai = ri.activityInfo ?: continue
            val explicit = Intent(base).apply { component = ComponentName(ai.packageName, ai.name) }
            if (runCatching { context.startActivity(explicit) }.isSuccess) return true
        }
        return false
    }

    fun detectTargets(context: Context, candidates: List<Triple<String, String, String>>): List<InstalledProfileTarget> {
        val out = mutableListOf<InstalledProfileTarget>()
        for ((id, pkg, label) in candidates) {
            if (pkg.isBlank()) continue
            findInstallations(context, pkg).distinctBy { it.second }.forEach { (_, isWork) ->
                out.add(InstalledProfileTarget(id, pkg, label, isWork))
            }
        }
        return out
    }
}

object MusicPlayerLauncher {

    fun detectInstalledMusicTargets(context: Context, isRussian: Boolean): List<InstalledProfileTarget> =
        CrossProfileLauncher.detectTargets(
            context,
            MusicProvider.entries.filter { it != MusicProvider.CUSTOM }
                .map { Triple(it.id, it.packageName, if (isRussian) it.labelRu else it.labelEn) }
        )

    fun open(
        context: Context,
        providerId: String,
        customPackage: String = "",
        playlistUrl: String = "",
        isRussian: Boolean = true,
        profilePref: String = "auto"
    ) {
        val provider = MusicProvider.fromId(providerId)
        if (provider == MusicProvider.YANDEX && profilePref != "personal") {
            // Yandex launcher prioritizes Work Profile & never falls back to a browser
            if (profilePref == "work" || CrossProfileLauncher.findInstallations(context, provider.packageName).any { it.second }) {
                YandexMusicLauncher.open(context, playlistUrl)
                return
            }
        }

        val targetPkg = if (provider == MusicProvider.CUSTOM) customPackage.trim() else provider.packageName
        val cleanUrl = playlistUrl.trim()

        if (cleanUrl.isNotBlank() && targetPkg.isNotBlank() &&
            CrossProfileLauncher.openDeepLink(context, cleanUrl, targetPkg, profilePref)
        ) return

        if (targetPkg.isNotBlank() && CrossProfileLauncher.launchPackage(context, targetPkg, profilePref)) return

        if (provider == MusicProvider.YANDEX) {
            YandexMusicLauncher.open(context, playlistUrl)
            return
        }

        val name = if (isRussian) provider.labelRu else provider.labelEn
        Toast.makeText(
            context,
            if (isRussian) "$name не найдено на устройстве" else "$name is not installed",
            Toast.LENGTH_SHORT
        ).show()
    }

    internal fun launchPackageAcrossProfiles(context: Context, pkg: String, preferWorkProfile: Boolean): Boolean =
        CrossProfileLauncher.launchPackage(context, pkg, if (preferWorkProfile) "work" else "auto")
}

object AiAssistantLauncher {

    fun detectInstalledAiTargets(context: Context): List<InstalledProfileTarget> =
        CrossProfileLauncher.detectTargets(
            context,
            AiAppProvider.entries.filter { it != AiAppProvider.CUSTOM }.map { Triple(it.id, it.packageName, it.label) }
        )

    fun launchWithPrompt(
        context: Context,
        providerId: String,
        customPackage: String = "",
        promptText: String,
        specificChatUrl: String = "",
        isRussian: Boolean = true,
        profilePref: String = "auto"
    ) {
        val provider = AiAppProvider.fromId(providerId)
        val label = if (provider == AiAppProvider.CUSTOM) "AI" else provider.label

        if (promptText.isNotBlank()) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("NOESIS AI Prompt", promptText.trim()))
            Toast.makeText(
                context,
                if (isRussian) "Промпт скопирован — вставьте в $label" else "Prompt copied — paste into $label",
                Toast.LENGTH_SHORT
            ).show()
        }

        val targetPkg = if (provider == AiAppProvider.CUSTOM) customPackage.trim() else provider.packageName
        val cleanUrl = specificChatUrl.trim()

        if (cleanUrl.isNotBlank()) {
            if (CrossProfileLauncher.openDeepLink(context, cleanUrl, targetPkg, profilePref)) return
            if (targetPkg.isNotBlank() && CrossProfileLauncher.launchPackage(context, targetPkg, profilePref)) return
            AppShortcutLauncher.launchLink(context, cleanUrl)
            return
        }

        if (targetPkg.isNotBlank() && CrossProfileLauncher.launchPackage(context, targetPkg, profilePref)) return

        if (provider.webFallbackUrl.isNotBlank()) {
            AppShortcutLauncher.launchLink(context, provider.webFallbackUrl)
        }
    }
}
