package com.noesis.app.gatekeeper

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import android.text.TextUtils
import com.noesis.app.data.local.BlockedAppEntity
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class TrackedAppUsageDto(
    val pkg: String = "",
    val name: String,
    val minutes: Int
)

@Serializable
data class DailyScreenTimePayload(
    val totalPhoneMinutes: Int,
    val apps: List<TrackedAppUsageDto> = emptyList()
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isPopularDistraction: Boolean,
    val isYouTubeFamily: Boolean = false,
    val variantBadge: String? = null
)

object GatekeeperPermissions {

    private val popularDistractionPackages = setOf(
        "com.google.android.youtube",
        "app.revanced.android.youtube",
        "app.rvx.android.youtube",
        "com.vanced.android.youtube",
        "com.instagram.android",
        "com.instagram.barcelona",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "org.telegram.messenger",
        "com.vkontakte.android",
        "com.vk.clips",
        "com.twitter.android",
        "com.x.android",
        "com.reddit.frontpage",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.netflix.mediaclient",
        "tv.twitch.android.app",
        "com.discord",
        "com.pinterest"
    )

    fun classifyYouTubeVariant(packageName: String, label: String): Pair<Boolean, String?> {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()
        val isEn = GatekeeperRuntimeCache.latestSettings.language == "en"
        return when {
            pkg == "com.google.android.youtube" -> true to (if (isEn) "Official YouTube" else "Обычный YouTube")
            pkg.contains("revanced") || pkg.contains("rvx") || lbl.contains("revanced") || lbl.contains("rvx") ->
                true to "ReVanced / Mod"
            pkg.contains("vanced") || lbl.contains("vanced") ->
                true to "Vanced / Mod"
            pkg.contains("youtube") || lbl.contains("youtube") || pkg.contains("newpipe") || pkg.contains("smarttube") ->
                true to (if (isEn) "YouTube Client" else "YouTube Клиент")
            else -> false to null
        }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(context, GatekeeperAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentStr = splitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentStr)
            if (enabledComponent != null && enabledComponent == expectedComponent) return true
        }
        return false
    }

    fun openAppInfoSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun openAccessibilitySettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    fun openUsageAccessSettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }
    }

    fun openOverlaySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            }
        }
    }

    fun loadInstalledLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        // Track label and whether each package is installed in Personal / Work profile
        data class RawEntry(var label: String, var inPersonal: Boolean = false, var inWork: Boolean = false)
        val collected = linkedMapOf<String, RawEntry>()

        for (info in resolved) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            val entry = collected.getOrPut(pkg) { RawEntry(label) }
            entry.inPersonal = true
            if (entry.label == pkg && label != pkg) entry.label = label
        }

        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val myHandle = Process.myUserHandle()
        if (userManager != null && launcherApps != null) {
            val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myHandle))
            for (handle in profiles) {
                val isWork = handle != myHandle
                val activities = runCatching { launcherApps.getActivityList(null, handle) }.getOrDefault(emptyList())
                for (ai in activities) {
                    val pkg = ai.applicationInfo.packageName ?: continue
                    if (pkg == context.packageName) continue
                    val label = ai.label?.toString()?.trim().orEmpty().ifBlank { pkg }
                    val entry = collected.getOrPut(pkg) { RawEntry(label) }
                    if (isWork) entry.inWork = true else entry.inPersonal = true
                    if (entry.label == pkg && label != pkg) entry.label = label
                }
            }
        }

        return collected.entries
            .map { (pkg, entry) ->
                val (isYt, ytBadge) = classifyYouTubeVariant(pkg, entry.label)
                val profileBadge = when {
                    entry.inPersonal && entry.inWork -> "Personal + Work"
                    entry.inWork -> "Work"
                    else -> null
                }
                val combinedBadge = listOfNotNull(ytBadge, profileBadge).joinToString(" · ").ifBlank { null }
                InstalledAppInfo(
                    packageName = pkg,
                    label = entry.label,
                    isPopularDistraction = isYt || pkg in popularDistractionPackages,
                    isYouTubeFamily = isYt,
                    variantBadge = combinedBadge
                )
            }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { it.isYouTubeFamily }
                    .thenByDescending { it.isPopularDistraction }
                    .thenBy { it.label.lowercase() }
                    .thenBy { it.packageName }
            )
    }

    fun queryTodayScreenTimeMinutes(context: Context, dayStartEpochMs: Long): Map<String, Int> =
        queryScreenTimeMinutesForRange(context, dayStartEpochMs, System.currentTimeMillis())

    fun queryScreenTimeMinutesForRange(
        context: Context,
        startEpochMs: Long,
        endEpochMs: Long
    ): Map<String, Int> {
        if (!hasUsageStatsPermission(context) || endEpochMs <= startEpochMs) return emptyMap()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
            val events = usm.queryEvents(startEpochMs, endEpochMs)
            val event = UsageEvents.Event()
            val activeStart = mutableMapOf<String, Long>()
            val totalMs = mutableMapOf<String, Long>()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        activeStart[pkg] = event.timeStamp
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val started = activeStart.remove(pkg)
                        if (started != null && event.timeStamp > started) {
                            totalMs[pkg] = (totalMs[pkg] ?: 0L) + (event.timeStamp - started)
                        }
                    }
                }
            }
            val capEnd = minOf(endEpochMs, System.currentTimeMillis())
            activeStart.forEach { (pkg, started) ->
                val delta = capEnd - started
                if (delta in 1L..14_400_000L) {
                    totalMs[pkg] = (totalMs[pkg] ?: 0L) + delta
                }
            }
            totalMs.mapValues { (_, ms) -> (ms / 60_000L).toInt() }.filterValues { it > 0 }
        }.getOrDefault(emptyMap())
    }

    private val screenTimeJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun decodeScreenTimePayload(raw: String): DailyScreenTimePayload? {
        if (raw.isBlank()) return null
        return runCatching { screenTimeJson.decodeFromString<DailyScreenTimePayload>(raw) }.getOrNull()
    }

    private fun resolveHomeLauncherPackages(context: Context): Set<String> {
        return runCatching {
            val pm = context.packageManager
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(homeIntent, 0)
            }
            resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())
    }

    fun buildDailyScreenTimeSnapshot(
        usageMinutes: Map<String, Int>,
        trackedPackages: Set<String>,
        labelMap: Map<String, String>,
        ignoredSystemPackages: Set<String>,
        isRussian: Boolean
    ): Pair<String, String> {
        val totalPhoneMinutes = usageMinutes.entries
            .filter { (pkg, mins) ->
                mins > 0 &&
                    pkg !in ignoredSystemPackages &&
                    !pkg.contains("inputmethod", ignoreCase = true) &&
                    !pkg.contains("keyboard", ignoreCase = true)
            }
            .sumOf { it.value }

        val trackedItems = usageMinutes.entries
            .filter { (pkg, mins) -> mins > 0 && pkg in trackedPackages }
            .sortedByDescending { it.value }
            .map { (pkg, mins) ->
                val cleanName = labelMap[pkg]?.substringBefore(" (")?.take(24)?.trim().orEmpty()
                    .ifBlank { pkg.substringAfterLast('.') }
                TrackedAppUsageDto(pkg = pkg, name = cleanName, minutes = mins)
            }

        if (totalPhoneMinutes <= 0 && trackedItems.isEmpty()) return "" to ""

        val effectiveTotal = maxOf(totalPhoneMinutes, trackedItems.maxOfOrNull { it.minutes } ?: 0)
        val totalStr = formatMinsShort(effectiveTotal, isRussian)
        val topParts = trackedItems.take(3).map { "${it.name} ${formatMinsShort(it.minutes, isRussian)}" }
        val summary = if (topParts.isNotEmpty()) {
            "$totalStr (${topParts.joinToString(" · ")})"
        } else {
            if (isRussian) "Всего: $totalStr" else "Total: $totalStr"
        }
        val detailsJson = screenTimeJson.encodeToString(
            DailyScreenTimePayload(
                totalPhoneMinutes = effectiveTotal,
                apps = trackedItems
            )
        )
        return summary to detailsJson
    }

    fun buildDailyScreenTimeSnapshot(
        context: Context,
        usageMinutes: Map<String, Int>,
        trackedPackages: Set<String>,
        labelMap: Map<String, String>,
        isRussian: Boolean
    ): Pair<String, String> {
        val ignored = setOf(
            context.packageName,
            "android",
            "com.android.systemui",
            "com.android.settings"
        ) + resolveHomeLauncherPackages(context)
        return buildDailyScreenTimeSnapshot(
            usageMinutes = usageMinutes,
            trackedPackages = trackedPackages,
            labelMap = labelMap,
            ignoredSystemPackages = ignored,
            isRussian = isRussian
        )
    }

    suspend fun syncRecentScreenTimeToCalendar(
        context: Context,
        repository: CognitiveRepository,
        settings: UserSettings,
        blockedApps: List<BlockedAppEntity>,
        isRussian: Boolean
    ) {
        if (!hasUsageStatsPermission(context)) return
        val apps = withContext(Dispatchers.IO) { loadInstalledLaunchableApps(context) }
        val labelMap = apps.associate { it.packageName to it.label }
        val trackedPkgs = blockedApps.filter { it.isEnabled }.map { it.packageName }.toSet() +
            settings.screenTimeExtraPkgsSet

        val today = settings.todayDate()
        val startToday = today.atStartOfDay().toInstant(settings.zoneOffset).toEpochMilli()
        val startYesterday = today.minusDays(1).atStartOfDay().toInstant(settings.zoneOffset).toEpochMilli()

        val usageToday = withContext(Dispatchers.IO) { queryTodayScreenTimeMinutes(context, startToday) }
        val (todaySummary, todayJson) = buildDailyScreenTimeSnapshot(context, usageToday, trackedPkgs, labelMap, isRussian)
        if (todaySummary.isNotBlank() || todayJson.isNotBlank()) {
            repository.saveDailyScreenTimeNote(today.toString(), todaySummary, todayJson)
        }

        val usageYest = withContext(Dispatchers.IO) { queryScreenTimeMinutesForRange(context, startYesterday, startToday) }
        val (yestSummary, yestJson) = buildDailyScreenTimeSnapshot(context, usageYest, trackedPkgs, labelMap, isRussian)
        if (yestSummary.isNotBlank() || yestJson.isNotBlank()) {
            repository.saveDailyScreenTimeNote(today.minusDays(1).toString(), yestSummary, yestJson)
        }
    }

    fun formatCompactScreenTimeSummary(
        usageMinutes: Map<String, Int>,
        trackedPackages: Set<String>,
        labelMap: Map<String, String>,
        isRussian: Boolean
    ): String {
        val relevant = usageMinutes.entries
            .filter { (pkg, mins) -> mins > 0 && pkg in trackedPackages }
            .sortedByDescending { it.value }
        if (relevant.isEmpty()) return ""
        val total = relevant.sumOf { it.value }
        val topParts = relevant.take(3).map { (pkg, mins) ->
            val name = labelMap[pkg]?.substringBefore(" (")?.take(14) ?: pkg.substringAfterLast('.')
            "$name ${formatMinsShort(mins, isRussian)}"
        }
        return "${formatMinsShort(total, isRussian)} (${topParts.joinToString(" · ")})"
    }

    fun formatMinsShort(minutes: Int, isRussian: Boolean): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (isRussian) {
            when {
                h > 0 && m > 0 -> "${h}ч ${m}м"
                h > 0 -> "${h}ч"
                else -> "${m}м"
            }
        } else {
            when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        }
    }
}
