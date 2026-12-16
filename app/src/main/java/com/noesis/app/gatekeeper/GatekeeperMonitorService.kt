package com.noesis.app.gatekeeper

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.noesis.app.MainActivity
import com.noesis.app.NoesisApplication
import com.noesis.app.feature.focus.StrictFocusOverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Backup Foreground Monitor powered by UsageStatsManager.
 * Yields automatically when AccessibilityService is actively handling events (prevents double-open on ReVanced),
 * and steps in immediately if the OS puts AccessibilityService to sleep.
 */
class GatekeeperMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastTriggeredPkg = ""
    private var lastTriggeredAt = 0L

    override fun onCreate() {
        super.onCreate()
        GatekeeperRuntimeCache.monitorServiceRunning = true
        ensureChannel()
        runCatching {
            val notif = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
        }
        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun startMonitoringLoop() {
        val app = application as? NoesisApplication ?: return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        scope.launch {
            app.repository.syncGatekeeperRuntimeCache()
            while (isActive) {
                // Zero-battery sleep when screen is OFF or when event-driven Accessibility is connected
                if (powerManager?.isInteractive == false) {
                    delay(8000L)
                    continue
                }
                if (GatekeeperRuntimeCache.accessibilityConnected) {
                    stopSelf()
                    return@launch
                }
                delay(2400L)
                val now = System.currentTimeMillis()
                val anyMonitorActive = GatekeeperRuntimeCache.shieldEnabled ||
                    GatekeeperRuntimeCache.focusTimerBlockActive ||
                    GatekeeperRuntimeCache.focusStrictLockActive
                if (!anyMonitorActive || GatekeeperOverlayController.isShowing || StrictFocusOverlayController.isShowing) continue
                if (now < GatekeeperRuntimeCache.dismissGraceUntilMs) continue
                if (!GatekeeperPermissions.hasUsageStatsPermission(this@GatekeeperMonitorService)) continue

                val fgPkg = queryFreshForegroundPackage(now) ?: continue
                if (fgPkg == packageName || fgPkg == "com.android.systemui") continue

                GatekeeperRuntimeCache.lastObservedPackage = fgPkg
                GatekeeperRuntimeCache.lastObservedAtMs = now

                if (GatekeeperRuntimeCache.isBlockedByActiveFocusTimer(fgPkg)) {
                    if (fgPkg == lastTriggeredPkg && now - lastTriggeredAt < 3000L) continue
                    lastTriggeredPkg = fgPkg
                    lastTriggeredAt = now
                    val appLabel = runCatching {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(fgPkg, 0)).toString()
                    }.getOrDefault(fgPkg.substringAfterLast('.'))
                    GatekeeperOverlayController.showFocusTimerLockOverlay(
                        context = this@GatekeeperMonitorService,
                        packageName = fgPkg,
                        appName = appLabel,
                        remainingSec = GatekeeperRuntimeCache.focusTimerRemainingSec,
                        isStrictAppReturn = false,
                        onReturnToTimer = {
                            val launch = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                            }
                            if (launch != null) runCatching { startActivity(launch) }
                        }
                    )
                    continue
                }

                val blocked = GatekeeperRuntimeCache.findBlockedNow(fgPkg) ?: continue
                if (fgPkg == lastTriggeredPkg && now - lastTriggeredAt < 4500L) continue

                lastTriggeredPkg = fgPkg
                lastTriggeredAt = now
                app.repository.recordGatekeeperEvent(blocked.packageName, blocked.appName, "INTERCEPTED")

                GatekeeperOverlayController.showOrLaunchBarrier(
                    context = this@GatekeeperMonitorService,
                    packageName = blocked.packageName,
                    appName = blocked.appName,
                    isTest = false,
                    onResisted = {
                        scope.launch {
                            app.repository.recordGatekeeperEvent(blocked.packageName, blocked.appName, "RESISTED")
                        }
                    },
                    onGoHome = {
                        val home = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                        }
                        runCatching { startActivity(home) }
                    }
                )
            }
        }
    }

    private fun queryFreshForegroundPackage(now: Long): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
            // Only consider events AFTER the last close/dismiss grace timestamp so dismissed apps never re-trigger!
            val begin = maxOf(now - 9_000L, GatekeeperRuntimeCache.dismissGraceUntilMs)
            if (begin >= now) return null
            val events = usm.queryEvents(begin, now)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                @Suppress("DEPRECATION")
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                ) {
                    latestPkg = event.packageName
                }
            }
            latestPkg
        } catch (_: Exception) {
            null
        }
    }

    private fun ensureChannel() {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val isEn = GatekeeperRuntimeCache.latestSettings.language == "en"
        val channel = NotificationChannel(
            CHANNEL_ID,
            if (isEn) "NOESIS Barrier" else "NOESIS Барьер",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = if (isEn) "NOESIS focus protection" else "Защита фокуса NOESIS"
            setShowBadge(false)
        }
        mgr.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val isEn = GatekeeperRuntimeCache.latestSettings.language == "en"
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(if (isEn) "NOESIS Active" else "NOESIS активен")
            .setContentText(if (isEn) "Barrier is protecting your focus" else "Барьер защищает твой фокус")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        GatekeeperRuntimeCache.monitorServiceRunning = false
        GatekeeperOverlayController.dismiss()
        scope.cancel()
    }

    companion object {
        private const val CHANNEL_ID = "noesis_gatekeeper_channel"
        private const val NOTIFICATION_ID = 4102

        fun syncRunningState(context: Context, enabled: Boolean) {
            val intent = Intent(context, GatekeeperMonitorService::class.java)
            try {
                // Only run fallback ForegroundService when AccessibilityService is NOT enabled (saves battery!)
                val needsFallback = enabled &&
                    GatekeeperPermissions.hasUsageStatsPermission(context) &&
                    !GatekeeperPermissions.isAccessibilityServiceEnabled(context) &&
                    !GatekeeperRuntimeCache.accessibilityConnected
                if (needsFallback) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } else {
                    context.stopService(intent)
                }
            } catch (_: Exception) {
                // Handled gracefully
            }
        }
    }
}
