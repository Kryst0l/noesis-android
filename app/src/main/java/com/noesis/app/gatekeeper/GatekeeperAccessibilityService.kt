package com.noesis.app.gatekeeper

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.noesis.app.NoesisApplication
import com.noesis.app.feature.focus.StrictFocusOverlayController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Ultra-low-battery event-driven Accessibility interceptor:
 * - ZERO polling loops! Wakes strictly on OS window/content events and sleeps completely when screen is OFF.
 * - Automatically stops redundant Foreground MonitorService when connected (~0% idle drain).
 * - Handles full app interception, independent Shorts/Reels/Clips blocking, and true Recents dismissal
 *   across both 3-button and gesture navigation Android devices.
 */
class GatekeeperAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: GatekeeperAccessibilityService? = null
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastInterceptPkg: String = ""
    private var lastInterceptAtMs: Long = 0L
    private var lastStrictNudgeAtMs: Long = 0L
    private var lastShortsScanAtMs: Long = 0L
    private var lastShortsTickAtMs: Long = 0L
    private var lastShortsInterceptAtMs: Long = 0L
    private var lastGrayscaleContentCheckAtMs: Long = 0L

    @Volatile
    private var isScreenInteractive: Boolean = true

    private val daltonizerObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            if (!isScreenInteractive) return
            GrayscaleEnforcer.onSystemDaltonizerChanged(
                context = this@GatekeeperAccessibilityService,
                activePackageProvider = { detectActivePackage() },
                onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) }
            )
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    lastShortsTickAtMs = 0L
                    GrayscaleEnforcer.dismissGateOverlay(this@GatekeeperAccessibilityService)
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                    val activePkg = detectActivePackage()
                    if (!activePkg.isNullOrBlank()) {
                        GrayscaleEnforcer.evaluateForPackage(
                            context = this@GatekeeperAccessibilityService,
                            pkg = activePkg,
                            onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) }
                        )
                    }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        GatekeeperRuntimeCache.accessibilityConnected = true
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenInteractive = pm?.isInteractive ?: true

        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            registerReceiver(screenReceiver, filter)
        }

        runCatching {
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor("accessibility_display_daltonizer_enabled"),
                false,
                daltonizerObserver
            )
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor("accessibility_display_daltonizer"),
                false,
                daltonizerObserver
            )
        }

        // Stop redundant ForegroundService polling so background battery stays near 0%
        GatekeeperMonitorService.syncRunningState(this, false)

        val app = application as? NoesisApplication
        serviceScope.launch {
            app?.repository?.syncGatekeeperRuntimeCache()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !isScreenInteractive) return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return

        val pkg = (
            event.packageName?.toString()
                ?: if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) detectActivePackage() else null
            ) ?: return

        if (pkg == packageName) {
            if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                GrayscaleEnforcer.onLeftTrackedApp(this)
            }
            return
        }
        if (pkg == "com.android.systemui" || pkg == "android") return

        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            handleFullAppObserved(pkg)
        } else {
            val gs = GatekeeperRuntimeCache.latestSettings
            if (gs.grayscaleEnabled && pkg in gs.grayscaleAppsSet) {
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastGrayscaleContentCheckAtMs >= 15_000L) {
                    lastGrayscaleContentCheckAtMs = nowMs
                    GrayscaleEnforcer.evaluateForPackage(
                        context = this,
                        pkg = pkg,
                        onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) }
                    )
                }
            }
        }

        // Independent Shorts / Reels / Clips detection (strictly throttled & scoped to short-video apps)
        handleShortsCheckIfNeeded(pkg, force = (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED))
    }

    fun detectActivePackage(): String? {
        runCatching {
            rootInActiveWindow?.packageName?.toString()?.let {
                if (it != packageName && it != "com.android.systemui" && it != "android") return it
            }
            val winList = windows.orEmpty()
            // Inspect active/focused application windows first across Personal & Work profiles
            winList.lastOrNull { w ->
                val p = w.root?.packageName?.toString()
                w.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                    (w.isActive || w.isFocused) &&
                    !p.isNullOrBlank() && p != packageName && p != "com.android.systemui" && p != "android"
            }?.root?.packageName?.toString()?.let { return it }

            winList.lastOrNull { w ->
                val p = w.root?.packageName?.toString()
                w.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                    !p.isNullOrBlank() && p != packageName && p != "com.android.systemui" && p != "android"
            }?.root?.packageName?.toString()?.let { return it }

            winList.lastOrNull { w ->
                val p = w.root?.packageName?.toString()
                !p.isNullOrBlank() && p != packageName && p != "com.android.systemui" && p != "android"
            }?.root?.packageName?.toString()?.let { return it }
        }
        return null
    }

    private fun handleFullAppObserved(pkg: String) {
        val now = System.currentTimeMillis()
        GatekeeperRuntimeCache.lastObservedPackage = pkg
        GatekeeperRuntimeCache.lastObservedAtMs = now

        if (now < GatekeeperRuntimeCache.dismissGraceUntilMs) return
        if (GatekeeperOverlayController.isShowing) return
        if (StrictFocusOverlayController.isShowing) return

        // 0. Active Focus Timer App Block / Strict Lock takes highest priority (even if app was unlocked for day!)
        if (GatekeeperRuntimeCache.isBlockedByActiveFocusTimer(pkg)) {
            if (pkg == lastInterceptPkg && now - lastInterceptAtMs < 2500L) return
            lastInterceptPkg = pkg
            lastInterceptAtMs = now
            val appLabel = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg.substringAfterLast('.'))
            GatekeeperOverlayController.showFocusTimerLockOverlay(
                context = this,
                packageName = pkg,
                appName = appLabel,
                remainingSec = GatekeeperRuntimeCache.focusTimerRemainingSec,
                isStrictAppReturn = false,
                onReturnToTimer = {
                    val launch = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    }
                    if (launch != null) runCatching { startActivity(launch) } else performGlobalAction(GLOBAL_ACTION_HOME)
                },
                onBack = { performGlobalAction(GLOBAL_ACTION_BACK) },
                isStillInBlockedApp = { detectActivePackage() == pkg }
            )
            return
        }

        if (GatekeeperRuntimeCache.focusStrictLockActive && !isEssentialStrictFocusWhitelist(pkg)) {
            if (now - lastStrictNudgeAtMs >= 3000L) {
                lastStrictNudgeAtMs = now
                val appLabel = runCatching {
                    packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                GatekeeperOverlayController.showFocusTimerLockOverlay(
                    context = this,
                    packageName = pkg,
                    appName = appLabel,
                    remainingSec = GatekeeperRuntimeCache.focusTimerRemainingSec,
                    isStrictAppReturn = true,
                    onReturnToTimer = {
                        val launch = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                        }
                        if (launch != null) runCatching { startActivity(launch) }
                    },
                    onBack = { performGlobalAction(GLOBAL_ACTION_BACK) },
                    isStillInBlockedApp = { detectActivePackage() == pkg }
                )
            }
            return
        }

        val blocked = GatekeeperRuntimeCache.findBlockedNow(pkg)
        if (blocked == null) {
            // App is allowed right now -> enforce scheduled per-app Grayscale (or restore color on desktop/other apps)
            GrayscaleEnforcer.evaluateForPackage(
                context = this,
                pkg = pkg,
                onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) }
            )
            return
        }
        GrayscaleEnforcer.dismissGateOverlay(this)
        if (pkg == lastInterceptPkg && now - lastInterceptAtMs < 3500L) return

        lastInterceptPkg = pkg
        lastInterceptAtMs = now
        val app = application as? NoesisApplication ?: return

        serviceScope.launch {
            app.repository.recordGatekeeperEvent(blocked.packageName, blocked.appName, "INTERCEPTED")
        }

        GatekeeperOverlayController.showOrLaunchBarrier(
            context = this,
            packageName = blocked.packageName,
            appName = blocked.appName,
            isTest = false,
            isShortsIntercept = false,
            onResisted = {
                serviceScope.launch {
                    app.repository.recordGatekeeperEvent(blocked.packageName, blocked.appName, "RESISTED")
                }
            },
            onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) },
            onBack = { performGlobalAction(GLOBAL_ACTION_BACK) },
            isStillInBlockedApp = { detectActivePackage() == blocked.packageName }
        )
    }

    private fun handleShortsCheckIfNeeded(pkg: String, force: Boolean) {
        val settings = GatekeeperRuntimeCache.latestSettings
        if (!settings.shortsBlockerEnabled) return
        val platform = ShortsDetector.platformForPackage(pkg) ?: return
        if (platform.id !in settings.shortsPlatformsSet) return

        val now = System.currentTimeMillis()
        if (!force && now - lastShortsScanAtMs < 480L) return
        lastShortsScanAtMs = now

        if (now < GatekeeperRuntimeCache.dismissGraceUntilMs) return
        if (GatekeeperOverlayController.isShowing) return
        if (StrictFocusOverlayController.isShowing) return

        val inShortFeed = runCatching {
            ShortsDetector.isNodeTreeInShortFeed(pkg, rootInActiveWindow)
        }.getOrDefault(false)

        if (!inShortFeed) {
            lastShortsTickAtMs = 0L
            return
        }

        val hasWorkToday = settings.isStreakLitToday ||
            GatekeeperRuntimeCache.blockedByPackage.values.any { it.unlockedUntilEpochMs > now }
        val app = application as? NoesisApplication ?: return

        if (settings.shortsBlockMode == "daily_allowance" &&
            !ShortsDetector.isShortsBlockedNow(settings, hasWorkToday)
        ) {
            if (lastShortsTickAtMs > 0L) {
                val deltaSec = ((now - lastShortsTickAtMs) / 1000L).toInt().coerceIn(0, 5)
                if (deltaSec >= 1) {
                    lastShortsTickAtMs = now
                    serviceScope.launch {
                        app.repository.prefs.addShortsUsedSeconds(settings.todayDate().toString(), deltaSec)
                        app.repository.syncGatekeeperRuntimeCache()
                    }
                }
            } else {
                lastShortsTickAtMs = now
            }
            return
        }

        if (!ShortsDetector.isShortsBlockedNow(settings, hasWorkToday)) return
        if (now - lastShortsInterceptAtMs < 2400L) return
        lastShortsInterceptAtMs = now

        // Immediately back out of Shorts/Reels player so regular YouTube/Instagram stays clean
        if (!ShortsDetector.isWholeAppShortFeed(pkg)) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }

        serviceScope.launch {
            app.repository.recordGatekeeperEvent(pkg, platform.labelEn, "INTERCEPTED", "shorts_shield")
        }

        GatekeeperOverlayController.showOrLaunchBarrier(
            context = this,
            packageName = pkg,
            appName = if (settings.language == "en") platform.labelEn else platform.labelRu,
            isTest = false,
            isShortsIntercept = true,
            onResisted = {
                serviceScope.launch {
                    app.repository.recordGatekeeperEvent(pkg, platform.labelEn, "RESISTED", "shorts_shield")
                }
            },
            onGoHome = { performGlobalAction(GLOBAL_ACTION_HOME) },
            onBack = { performGlobalAction(GLOBAL_ACTION_BACK) },
            isStillInBlockedApp = { detectActivePackage() == pkg }
        )
    }

    /**
     * Navigation-mode-independent (3-button AND gesture nav) full app dismissal:
     * Uses GLOBAL_ACTION_RECENTS -> AccessibilityAction.ACTION_DISMISS on the task node
     * (with upward swipe GestureDescription fallback) -> GLOBAL_ACTION_HOME!
     */
    fun closeAndRemoveFromRecents(
        blockedPackage: String,
        blockedLabel: String,
        clearRecents: Boolean,
        onCompleteHomeFallback: () -> Unit
    ) {
        if (!clearRecents) {
            val backDelays = longArrayOf(85L, 210L, 340L)
            backDelays.forEach { d ->
                mainHandler.postDelayed({
                    if (detectActivePackage() == blockedPackage) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                }, d)
            }
            mainHandler.postDelayed({
                performGlobalAction(GLOBAL_ACTION_HOME)
                onCompleteHomeFallback()
            }, 440L)
            return
        }

        val targetLabels = resolveTargetLabels(blockedPackage, blockedLabel)

        // 1. Open system Recents (works identically on 3-button and gesture navigation!)
        mainHandler.postDelayed({
            performGlobalAction(GLOBAL_ACTION_RECENTS)
        }, 65L)

        // 2. Dismiss ONLY the exact blocked app card (with 1 delayed retry if Recents was still animating)
        var dismissed = false
        mainHandler.postDelayed({
            dismissed = dismissExactBlockedTaskInRecents(targetLabels)
        }, 360L)

        mainHandler.postDelayed({
            if (!dismissed) {
                dismissed = dismissExactBlockedTaskInRecents(targetLabels)
            }
        }, 520L)

        // 3. Return cleanly to Home screen without ever swiping an unrelated previous app
        mainHandler.postDelayed({
            performGlobalAction(GLOBAL_ACTION_HOME)
            onCompleteHomeFallback()
        }, 680L)
    }

    private fun resolveTargetLabels(blockedPackage: String, blockedLabel: String): Set<String> {
        val cleanPassed = blockedLabel.substringBefore("(").trim().lowercase()
        val pmLabel = runCatching {
            val ai = packageManager.getApplicationInfo(blockedPackage, 0)
            packageManager.getApplicationLabel(ai).toString().trim().lowercase()
        }.getOrNull().orEmpty()

        return buildSet {
            if (cleanPassed.isNotBlank()) add(cleanPassed)
            if (pmLabel.isNotBlank()) add(pmLabel)
            if (cleanPassed.contains("youtube") || pmLabel.contains("youtube") || blockedPackage.contains("youtube")) {
                if (blockedPackage.contains("revanced") || blockedPackage.contains("rvx") || cleanPassed.contains("revanced")) {
                    add("revanced")
                    add("rvx")
                }
                add("youtube")
            }
        }
    }

    private fun dismissExactBlockedTaskInRecents(targetLabels: Set<String>): Boolean {
        if (targetLabels.isEmpty()) return false
        val roots = buildList {
            rootInActiveWindow?.let { add(it) }
            runCatching { windows?.mapNotNull { it.root } }.getOrNull()?.let { addAll(it) }
        }
        val selfLabels = setOf("noesis")
        val dm = resources.displayMetrics

        for (root in roots) {
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited < 120) {
                val node = queue.removeFirst()
                visited++

                val hasDismiss = node.actionList?.any {
                    it.id == AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS.id
                } == true

                if (hasDismiss) {
                    val subtreeText = collectSubtreeText(node)
                    val matchesSelf = selfLabels.any { subtreeText.contains(it) } && targetLabels.none { subtreeText.contains(it) }
                    if (!matchesSelf && matchesBestTarget(subtreeText, targetLabels)) {
                        if (node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS.id)) {
                            return true
                        }
                    }
                } else {
                    val ownText = "${node.contentDescription?.toString().orEmpty()} ${node.text?.toString().orEmpty()}".lowercase()
                    if (ownText.isNotBlank() && matchesBestTarget(ownText, targetLabels)) {
                        // Walk up ancestor chain looking for dismissable parent OR bounded task card for targeted upward swipe
                        var anc = node.parent
                        var steps = 0
                        var bestBounds: Rect? = null
                        while (anc != null && steps < 6) {
                            val ancDismiss = anc.actionList?.any {
                                it.id == AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS.id
                            } == true
                            if (ancDismiss) {
                                if (anc.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_DISMISS.id)) {
                                    return true
                                }
                            }
                            val r = Rect()
                            anc.getBoundsInScreen(r)
                            if (r.width() >= (dm.widthPixels * 0.22f) &&
                                r.height() >= (dm.heightPixels * 0.15f) &&
                                r.width() <= (dm.widthPixels * 0.96f)
                            ) {
                                bestBounds = r
                            }
                            anc = anc.parent
                            steps++
                        }
                        if (bestBounds != null && dispatchTargetedCardDismiss(bestBounds)) {
                            return true
                        }
                    }
                }

                for (i in 0 until node.childCount.coerceAtMost(14)) {
                    node.getChild(i)?.let { queue.addLast(it) }
                }
            }
        }
        return false
    }

    private fun matchesBestTarget(text: String, targetLabels: Set<String>): Boolean {
        if (text.isBlank()) return false
        return targetLabels.any { lbl -> lbl.length >= 2 && text.contains(lbl) }
    }

    private fun collectSubtreeText(node: AccessibilityNodeInfo, maxDepth: Int = 6): String {
        val sb = StringBuilder()
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(node to 0)
        var visited = 0
        while (queue.isNotEmpty() && visited < 45) {
            val (cur, depth) = queue.removeFirst()
            visited++
            cur.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { sb.append(' ').append(it) }
            cur.text?.toString()?.takeIf { it.isNotBlank() }?.let { sb.append(' ').append(it) }
            if (depth < maxDepth) {
                for (i in 0 until cur.childCount.coerceAtMost(10)) {
                    cur.getChild(i)?.let { queue.addLast(it to (depth + 1)) }
                }
            }
        }
        return sb.toString().lowercase()
    }

    private fun dispatchTargetedCardDismiss(cardRect: Rect): Boolean {
        return runCatching {
            val dm = resources.displayMetrics
            val swipeX = cardRect.exactCenterX().coerceIn(dm.widthPixels * 0.12f, dm.widthPixels * 0.88f)
            val startY = cardRect.bottom.coerceAtMost((dm.heightPixels * 0.78f).toInt()).toFloat()
            val endY = dm.heightPixels * 0.10f
            if (startY <= endY + 40f) return@runCatching false
            val swipePath = Path().apply {
                moveTo(swipeX, startY)
                lineTo(swipeX, endY)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(swipePath, 0L, 110L))
                .build()
            dispatchGesture(gesture, null, null)
        }.getOrDefault(false)
    }

    private fun isEssentialStrictFocusWhitelist(pkg: String): Boolean {
        val low = pkg.lowercase()
        if (low == packageName.lowercase() || low == "com.android.systemui" || low == "android") return true
        if (low.contains("dialer") || low.contains("incall") || low.contains("telecom") ||
            low.contains("contacts") || low.contains("deskclock") || low.contains("clock") ||
            low.contains("permissioncontroller") || low.contains("launcher")
        ) return true
        return false
    }

    override fun onInterrupt() {
        GatekeeperOverlayController.dismiss()
        GrayscaleEnforcer.dismissGateOverlay(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        GatekeeperRuntimeCache.accessibilityConnected = false
        runCatching { unregisterReceiver(screenReceiver) }
        runCatching { contentResolver.unregisterContentObserver(daltonizerObserver) }
        GatekeeperOverlayController.dismiss()
        GrayscaleEnforcer.dismissGateOverlay(this)
        serviceScope.cancel()
    }
}
