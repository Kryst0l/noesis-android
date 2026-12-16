package com.noesis.app.gatekeeper

import com.noesis.app.data.local.BlockedAppEntity
import com.noesis.app.data.local.UserSettings

data class ActiveGoalChip(
    val title: String,
    val colorKey: String = "blue"
)

/**
 * Zero-latency volatile in-memory mirror of Gatekeeper state, schedule exemptions,
 * and active goals. Ensures instant detection and zero duplicate popups.
 */
object GatekeeperRuntimeCache {
    @Volatile
    var shieldEnabled: Boolean = false

    @Volatile
    var latestSettings: UserSettings = UserSettings()

    @Volatile
    var blockedByPackage: Map<String, BlockedAppEntity> = emptyMap()

    @Volatile
    var activeGoalTitles: List<String> = emptyList()

    @Volatile
    var activeGoals: List<ActiveGoalChip> = emptyList()

    @Volatile
    var accessibilityConnected: Boolean = false

    @Volatile
    var monitorServiceRunning: Boolean = false

    @Volatile
    var lastObservedPackage: String = ""

    @Volatile
    var lastObservedAtMs: Long = 0L

    /**
     * Suppresses re-intercept for a short grace window right after the user clicks "Close"
     * while Android finishes transitioning back to the Home launcher.
     */
    @Volatile
    var dismissGraceUntilMs: Long = 0L

    @Volatile
    var focusTimerBlockActive: Boolean = false

    @Volatile
    var focusTimerBlockedPkgs: Set<String> = emptySet()

    @Volatile
    var focusTimerRemainingSec: Int = 0

    @Volatile
    var focusStrictLockActive: Boolean = false

    fun isBlockedByActiveFocusTimer(packageName: String): Boolean {
        return focusTimerBlockActive && packageName in focusTimerBlockedPkgs
    }

    fun findBlockedNow(packageName: String): BlockedAppEntity? {
        if (!shieldEnabled) return null
        val now = System.currentTimeMillis()
        if (now < dismissGraceUntilMs) return null
        // Check Rest Day / Free Hours / Breather / Vacation exemption!
        if (latestSettings.activeExemptionReason() != null) return null

        val entry = blockedByPackage[packageName] ?: return null
        if (!entry.isEnabled) return null
        return if (entry.unlockedUntilEpochMs > now) null else entry
    }
}
