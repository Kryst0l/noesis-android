package com.noesis.app.feature.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.noesis.app.MainActivity
import com.noesis.app.NoesisApplication
import com.noesis.app.R
import com.noesis.app.core.MotivationLibrary
import com.noesis.app.gatekeeper.GatekeeperMonitorService
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class FocusPhase { WORK, BREAK }

data class FocusCompletionNotice(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val isWarning: Boolean = false
)

data class FocusSessionState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val phase: FocusPhase = FocusPhase.WORK,
    val pomodoroEnabled: Boolean = false,
    val workMinutes: Int = 35,
    val breakMinutes: Int = 5,
    val pomodoroCycle: Int = 1,
    val totalPhaseSec: Int = 35 * 60,
    val remainingSec: Int = 35 * 60,
    val elapsedGoalWorkSec: Int = 0,
    val totalSessionWorkSec: Int = 0,
    val elapsedBreakSec: Int = 0,
    val currentGoalId: Long = -1L,
    val currentGoalTitle: String = "",
    val currentGoalColorKey: String = "blue",
    val flipPhoneEnabled: Boolean = false,
    val flipWarningSec: Int = 0,
    val dndActive: Boolean = false,
    val appBlockActive: Boolean = false,
    val strictLockActive: Boolean = false,
    val ambientSoundId: String = "off",
    val ambientVolume: Float = 0.55f,
    val previewSoundPlaying: Boolean = false,
    val notice: FocusCompletionNotice? = null
)

object FocusSessionController {

    private val _state = MutableStateFlow(FocusSessionState())
    val state: StateFlow<FocusSessionState> = _state.asStateFlow()

    internal fun updateState(transform: (FocusSessionState) -> FocusSessionState) {
        _state.value = transform(_state.value)
    }

    fun consumeNotice() {
        updateState { it.copy(notice = null) }
    }

    fun startSession(
        context: Context,
        workMinutes: Int,
        breakMinutes: Int,
        pomodoroEnabled: Boolean,
        goalId: Long,
        goalTitle: String,
        goalColorKey: String,
        flipPhone: Boolean,
        blockNotifications: Boolean,
        blockApps: Boolean,
        blockedApps: Set<String>,
        strictLock: Boolean,
        ambientSoundId: String,
        ambientVolume: Float
    ) {
        val safeWork = workMinutes.coerceIn(5, 180)
        val safeBreak = breakMinutes.coerceIn(1, 30)
        val safeStrict = strictLock
        val safeFlip = flipPhone && !safeStrict
        _state.value = FocusSessionState(
            isRunning = true,
            isPaused = false,
            phase = FocusPhase.WORK,
            pomodoroEnabled = pomodoroEnabled,
            workMinutes = safeWork,
            breakMinutes = safeBreak,
            pomodoroCycle = 1,
            totalPhaseSec = safeWork * 60,
            remainingSec = safeWork * 60,
            elapsedGoalWorkSec = 0,
            totalSessionWorkSec = 0,
            elapsedBreakSec = 0,
            currentGoalId = goalId,
            currentGoalTitle = goalTitle,
            currentGoalColorKey = goalColorKey,
            flipPhoneEnabled = safeFlip,
            flipWarningSec = 0,
            dndActive = blockNotifications,
            appBlockActive = blockApps && blockedApps.isNotEmpty(),
            strictLockActive = safeStrict,
            ambientSoundId = ambientSoundId,
            ambientVolume = ambientVolume,
            previewSoundPlaying = false,
            notice = null
        )
        sendServiceAction(context, FocusSessionService.ACTION_START)
    }

    fun togglePause(context: Context) {
        sendServiceAction(context, FocusSessionService.ACTION_TOGGLE_PAUSE)
    }

    fun stopAndSave(context: Context) {
        sendServiceAction(context, FocusSessionService.ACTION_STOP_AND_SAVE)
    }

    fun emergencyExitStrictLock(context: Context) {
        sendServiceAction(context, FocusSessionService.ACTION_EMERGENCY_EXIT)
    }

    fun adjustRemainingMinutes(context: Context, deltaMinutes: Int) {
        if (deltaMinutes == 0) return
        val intent = Intent(context, FocusSessionService::class.java).apply {
            action = FocusSessionService.ACTION_ADJUST_MINUTES
            putExtra(FocusSessionService.EXTRA_DELTA_MINUTES, deltaMinutes)
        }
        startCompat(context, intent)
    }

    fun switchGoalDuringSession(
        context: Context,
        newGoalId: Long,
        newGoalTitle: String,
        newGoalColorKey: String
    ) {
        val intent = Intent(context, FocusSessionService::class.java).apply {
            action = FocusSessionService.ACTION_SWITCH_GOAL
            putExtra(FocusSessionService.EXTRA_GOAL_ID, newGoalId)
            putExtra(FocusSessionService.EXTRA_GOAL_TITLE, newGoalTitle)
            putExtra(FocusSessionService.EXTRA_GOAL_COLOR, newGoalColorKey)
        }
        startCompat(context, intent)
    }

    fun setAmbientDuringSessionOrPreview(
        @Suppress("UNUSED_PARAMETER") context: Context,
        soundId: String,
        volume: Float,
        preview: Boolean
    ) {
        val cur = _state.value
        _state.value = cur.copy(
            ambientSoundId = soundId,
            ambientVolume = volume,
            previewSoundPlaying = !cur.isRunning && preview && soundId != "off"
        )
        if (cur.isRunning) {
            if (!cur.isPaused && soundId != "off") {
                AmbientSoundEngine.start(soundId, volume)
                AmbientSoundEngine.updateVolume(volume)
            } else {
                AmbientSoundEngine.stop()
            }
        } else if (preview && soundId != "off") {
            AmbientSoundEngine.start(soundId, volume)
            AmbientSoundEngine.updateVolume(volume)
        } else {
            AmbientSoundEngine.stop()
        }
    }

    private fun sendServiceAction(context: Context, action: String) {
        val intent = Intent(context, FocusSessionService::class.java).apply { this.action = action }
        startCompat(context, intent)
    }

    private fun startCompat(context: Context, intent: Intent) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

class FocusSessionService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    private var sensorManager: SensorManager? = null
    private var flipSensor: Sensor? = null
    private var flipRegistered = false
    @Volatile
    private var isPhoneFaceDown = true
    private var graceAfterStartSec = 0

    private var savedInterruptionFilter: Int? = null
    private var savedNotificationPolicy: NotificationManager.Policy? = null
    private var dndApplied = false
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        AmbientSoundEngine.attach(this)
        ensureChannel()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        flipSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    private fun ensureForegroundStarted() {
        val notif = buildNotification()
        runCatching {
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
            foregroundStarted = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!foregroundStarted) {
            ensureForegroundStarted()
        }
        when (intent?.action) {
            ACTION_START -> {
                ensureForegroundStarted()
                graceAfterStartSec = 5
                isPhoneFaceDown = true
                applyRuntimeProtections()
                startTickLoop()
            }
            ACTION_TOGGLE_PAUSE -> {
                val cur = FocusSessionController.state.value
                if (cur.isRunning) {
                    val nextPaused = !cur.isPaused
                    FocusSessionController.updateState {
                        it.copy(isPaused = nextPaused, flipWarningSec = 0)
                    }
                    if (!nextPaused) graceAfterStartSec = 5
                    applyRuntimeProtections()
                    refreshNotification()
                }
            }
            ACTION_SWITCH_GOAL -> {
                val newId = intent.getLongExtra(EXTRA_GOAL_ID, -1L)
                val newTitle = intent.getStringExtra(EXTRA_GOAL_TITLE).orEmpty()
                val newColor = intent.getStringExtra(EXTRA_GOAL_COLOR).orEmpty().ifBlank { "blue" }
                scope.launch {
                    commitCurrentGoalProgressIfAny(resetAfter = true)
                    FocusSessionController.updateState {
                        it.copy(
                            currentGoalId = newId,
                            currentGoalTitle = newTitle,
                            currentGoalColorKey = newColor
                        )
                    }
                    refreshNotification()
                }
            }
            ACTION_STOP_AND_SAVE -> {
                scope.launch {
                    finishAndShutdown(isEmergency = false, stoppedByFlip = false)
                }
            }
            ACTION_EMERGENCY_EXIT -> {
                scope.launch {
                    finishAndShutdown(isEmergency = true, stoppedByFlip = false)
                }
            }
            ACTION_ADJUST_MINUTES -> {
                val deltaMin = intent.getIntExtra(EXTRA_DELTA_MINUTES, 0)
                val cur = FocusSessionController.state.value
                if (cur.isRunning && deltaMin != 0) {
                    val minAllowedSec = if (cur.phase == FocusPhase.BREAK) 60 else 60
                    val nextRem = (cur.remainingSec + deltaMin * 60).coerceIn(minAllowedSec, 180 * 60)
                    val nextTotal = maxOf(cur.totalPhaseSec, nextRem)
                    FocusSessionController.updateState {
                        it.copy(
                            remainingSec = nextRem,
                            totalPhaseSec = nextTotal
                        )
                    }
                    GatekeeperRuntimeCache.focusTimerRemainingSec = nextRem
                    refreshNotification()
                    StrictFocusOverlayController.updateTick(FocusSessionController.state.value)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val cur = FocusSessionController.state.value
                if (!cur.isRunning) break
                if (cur.isPaused) continue

                // 1. Handle Flip Phone check (15s face-up grace -> auto-stop & vibrate)
                if (cur.flipPhoneEnabled && flipSensor != null) {
                    if (graceAfterStartSec > 0) {
                        graceAfterStartSec--
                    } else if (!isPhoneFaceDown) {
                        val nextWarn = if (cur.flipWarningSec <= 0) 15 else (cur.flipWarningSec - 1)
                        vibratePulse(190L)
                        if (nextWarn <= 0) {
                            finishAndShutdown(isEmergency = false, stoppedByFlip = true)
                            break
                        } else {
                            FocusSessionController.updateState { it.copy(flipWarningSec = nextWarn) }
                        }
                    } else if (cur.flipWarningSec > 0) {
                        FocusSessionController.updateState { it.copy(flipWarningSec = 0) }
                    }
                }

                // 2. Advance active clock
                val latest = FocusSessionController.state.value
                val nextRem = (latest.remainingSec - 1).coerceAtLeast(0)
                val nextGoalElapsed = if (latest.phase == FocusPhase.WORK) latest.elapsedGoalWorkSec + 1 else latest.elapsedGoalWorkSec
                val nextTotalWork = if (latest.phase == FocusPhase.WORK) latest.totalSessionWorkSec + 1 else latest.totalSessionWorkSec
                val nextBreakElapsed = if (latest.phase == FocusPhase.BREAK) latest.elapsedBreakSec + 1 else latest.elapsedBreakSec

                GatekeeperRuntimeCache.focusTimerRemainingSec = nextRem

                if (nextRem == 0) {
                    if (latest.pomodoroEnabled) {
                        vibratePulse(320L)
                        if (latest.phase == FocusPhase.WORK) {
                            commitMinutesInternal(
                                goalTitle = latest.currentGoalTitle,
                                minutes = computeLoggedMinutesFromSeconds(nextGoalElapsed).coerceAtLeast(latest.workMinutes)
                            )
                            val breakSec = latest.breakMinutes * 60
                            FocusSessionController.updateState {
                                it.copy(
                                    phase = FocusPhase.BREAK,
                                    totalPhaseSec = breakSec,
                                    remainingSec = breakSec,
                                    elapsedGoalWorkSec = 0,
                                    totalSessionWorkSec = nextTotalWork,
                                    elapsedBreakSec = 0,
                                    flipWarningSec = 0
                                )
                            }
                        } else {
                            val restMins = computeLoggedMinutesFromSeconds(nextBreakElapsed).coerceAtLeast(1)
                            commitRestMinutesInternal(restMins)
                            val workSec = latest.workMinutes * 60
                            FocusSessionController.updateState {
                                it.copy(
                                    phase = FocusPhase.WORK,
                                    pomodoroCycle = it.pomodoroCycle + 1,
                                    totalPhaseSec = workSec,
                                    remainingSec = workSec,
                                    elapsedGoalWorkSec = 0,
                                    elapsedBreakSec = 0,
                                    flipWarningSec = 0
                                )
                            }
                        }
                        refreshNotification()
                        StrictFocusOverlayController.updateTick(FocusSessionController.state.value)
                    } else {
                        FocusSessionController.updateState {
                            it.copy(
                                remainingSec = 0,
                                elapsedGoalWorkSec = nextGoalElapsed,
                                totalSessionWorkSec = nextTotalWork,
                                elapsedBreakSec = nextBreakElapsed
                            )
                        }
                        vibratePulse(380L)
                        finishAndShutdown(isEmergency = false, stoppedByFlip = false)
                        break
                    }
                } else {
                    FocusSessionController.updateState {
                        it.copy(
                            remainingSec = nextRem,
                            elapsedGoalWorkSec = nextGoalElapsed,
                            totalSessionWorkSec = nextTotalWork,
                            elapsedBreakSec = nextBreakElapsed
                        )
                    }
                    refreshNotification()
                    StrictFocusOverlayController.updateTick(FocusSessionController.state.value)
                }
            }
        }
    }

    private suspend fun commitCurrentGoalProgressIfAny(resetAfter: Boolean) {
        val cur = FocusSessionController.state.value
        val mins = computeLoggedMinutesFromSeconds(cur.elapsedGoalWorkSec)
        if (mins >= 1) {
            commitMinutesInternal(cur.currentGoalTitle, mins)
        }
        if (resetAfter) {
            FocusSessionController.updateState { it.copy(elapsedGoalWorkSec = 0) }
        }
    }

    private suspend fun commitRestMinutesInternal(minutes: Int) {
        if (minutes <= 0) return
        val app = application as? NoesisApplication ?: return
        val settings = app.preferences.settingsFlow.first()
        val todayKey = settings.todayDate().toString()
        app.repository.addDailyFocusRestMinutes(todayKey, minutes)
    }

    private suspend fun commitMinutesInternal(goalTitle: String, minutes: Int): Pair<Boolean, Int> {
        if (minutes <= 0) return false to 0
        val app = application as? NoesisApplication ?: return false to 0
        val settings = app.preferences.settingsFlow.first()
        val isRu = settings.language != "en"
        val todayKey = settings.todayDate().toString()
        val finalTitle = goalTitle.ifBlank { if (isRu) "Фокус" else "Focus" }
        app.repository.addActivityLog(
            title = finalTitle,
            notes = "",
            durationMinutes = minutes,
            dateIso = todayKey,
            verifiedByAi = false
        )
        val cumulativeToday = app.repository.getTotalMinutesForDate(todayKey)
        val threshold = settings.effectiveFocusUnlockThresholdToday()
        val unlocked = cumulativeToday >= threshold && !settings.isEmergencyCooldownActive()
        if (unlocked) {
            app.repository.grantUnlockToken("*", finalTitle, "focus_cumulative")
        }
        return unlocked to cumulativeToday
    }

    private suspend fun finishAndShutdown(isEmergency: Boolean, stoppedByFlip: Boolean) {
        val cur = FocusSessionController.state.value
        val app = application as? NoesisApplication
        val settings = app?.preferences?.settingsFlow?.first()
        val isRu = (settings?.language ?: "en") != "en"
        val todayKey = settings?.todayDate()?.toString() ?: ""

        val minsToSave = if (cur.remainingSec == 0 && !cur.pomodoroEnabled && cur.phase == FocusPhase.WORK) {
            computeLoggedMinutesFromSeconds(cur.elapsedGoalWorkSec).coerceAtLeast(cur.workMinutes)
        } else {
            computeLoggedMinutesFromSeconds(cur.elapsedGoalWorkSec)
        }

        val (unlockedYt, _) = if (minsToSave >= 1) {
            commitMinutesInternal(cur.currentGoalTitle, minsToSave)
        } else {
            false to (app?.repository?.getTotalMinutesForDate(todayKey) ?: 0)
        }

        val restMinsToSave = computeLoggedMinutesFromSeconds(cur.elapsedBreakSec)
        if (restMinsToSave >= 1) {
            commitRestMinutesInternal(restMinsToSave)
        }

        if (isEmergency && app != null) {
            app.repository.revokeTemporaryUnlocks()
            app.preferences.applyEmergencyFocusPenalty(
                todayKey = todayKey,
                extraThresholdMin = 15,
                cooldownMinutes = 10
            )
        }

        val notice = when {
            isEmergency -> FocusCompletionNotice(
                message = if (isRu) "Экстренный выход · доступ закрыт на 10м (+15м к цели сегодня)"
                else "Emergency exit · 10m cooldown (+15m added today)",
                isWarning = true
            )
            stoppedByFlip -> FocusCompletionNotice(
                message = if (minsToSave >= 1) {
                    if (isRu) "Телефон перевёрнут · остановлено, но +${minsToSave}м засчитано"
                    else "Phone flipped up · stopped (+${minsToSave}m logged)"
                } else {
                    if (isRu) "Телефон перевёрнут — таймер остановлен" else "Phone flipped up — timer stopped"
                },
                isWarning = true
            )
            minsToSave >= 1 -> {
                val praise = (if (isRu) MotivationLibrary.victoryLinesRu else MotivationLibrary.victoryLinesEn).random()
                val tail = if (unlockedYt) {
                    if (isRu) " (+${minsToSave}м · барьер снят)" else " (+${minsToSave}m · unlocked)"
                } else {
                    if (isRu) " (+${minsToSave}м)" else " (+${minsToSave}m)"
                }
                FocusCompletionNotice(message = "$praise$tail")
            }
            else -> null
        }

        clearRuntimeProtections(app)
        tickJob?.cancel()
        FocusSessionController.updateState {
            it.copy(
                isRunning = false,
                isPaused = false,
                phase = FocusPhase.WORK,
                pomodoroCycle = 1,
                totalPhaseSec = it.workMinutes * 60,
                remainingSec = it.workMinutes * 60,
                elapsedGoalWorkSec = 0,
                totalSessionWorkSec = 0,
                elapsedBreakSec = 0,
                flipWarningSec = 0,
                dndActive = false,
                appBlockActive = false,
                strictLockActive = false,
                notice = notice
            )
        }
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        foregroundStarted = false
        stopSelf()
    }

    private fun applyRuntimeProtections() {
        val cur = FocusSessionController.state.value
        val active = cur.isRunning && !cur.isPaused
        val app = application as? NoesisApplication

        scope.launch {
            val settings = app?.preferences?.settingsFlow?.first()
            val blockedPkgs = settings?.focusBlockedAppsSet.orEmpty()
            val appBlock = active && cur.appBlockActive && blockedPkgs.isNotEmpty()
            val strictLock = active && cur.strictLockActive

            GatekeeperRuntimeCache.focusTimerBlockActive = appBlock
            GatekeeperRuntimeCache.focusTimerBlockedPkgs = if (appBlock) blockedPkgs else emptySet()
            GatekeeperRuntimeCache.focusTimerRemainingSec = cur.remainingSec
            GatekeeperRuntimeCache.focusStrictLockActive = strictLock

            if (app != null) {
                val shieldOn = settings?.gatekeeperEnabled == true
                GatekeeperMonitorService.syncRunningState(this@FocusSessionService, shieldOn || appBlock || strictLock)
            }
        }

        // Sound
        if (active && cur.ambientSoundId != "off") {
            AmbientSoundEngine.start(cur.ambientSoundId, cur.ambientVolume)
        } else if (!cur.previewSoundPlaying) {
            AmbientSoundEngine.stop()
        }

        // Flip Phone sensor
        if (active && cur.flipPhoneEnabled && flipSensor != null) {
            if (!flipRegistered) {
                runCatching {
                    sensorManager?.registerListener(this, flipSensor, SensorManager.SENSOR_DELAY_NORMAL)
                    flipRegistered = true
                }
            }
        } else {
            unregisterFlipSensor()
        }

        // Fullscreen Strict Mode overlay (cannot be swiped away; only Emergency Exit with sanctions)
        if (active && cur.strictLockActive) {
            StrictFocusOverlayController.show(
                context = this,
                initialState = cur,
                onEmergencyExit = { FocusSessionController.emergencyExitStrictLock(this) }
            )
        } else {
            StrictFocusOverlayController.dismiss()
        }

        // DND Notifications block
        if (active && cur.dndActive) {
            enableDnd()
        } else {
            restoreDnd()
        }
    }

    private fun clearRuntimeProtections(app: NoesisApplication?) {
        StrictFocusOverlayController.dismiss()
        AmbientSoundEngine.stop()
        unregisterFlipSensor()
        restoreDnd()
        GatekeeperRuntimeCache.focusTimerBlockActive = false
        GatekeeperRuntimeCache.focusTimerBlockedPkgs = emptySet()
        GatekeeperRuntimeCache.focusTimerRemainingSec = 0
        GatekeeperRuntimeCache.focusStrictLockActive = false
        if (app != null) {
            scope.launch {
                val s = app.preferences.settingsFlow.first()
                GatekeeperMonitorService.syncRunningState(this@FocusSessionService, s.gatekeeperEnabled)
            }
        }
    }

    private fun unregisterFlipSensor() {
        if (flipRegistered) {
            runCatching { sensorManager?.unregisterListener(this) }
            flipRegistered = false
        }
    }

    private fun enableDnd() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        runCatching {
            if (!dndApplied) {
                savedInterruptionFilter = nm.currentInterruptionFilter
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    savedNotificationPolicy = nm.notificationPolicy
                }
            }
            // Suppress heads-up peeks, status bar previews & ambient alerts so messaging apps stay silent on Xiaomi/HyperOS/Pixel
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val suppressed = NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK or
                    NotificationManager.Policy.SUPPRESSED_EFFECT_STATUS_BAR or
                    NotificationManager.Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT or
                    NotificationManager.Policy.SUPPRESSED_EFFECT_AMBIENT or
                    NotificationManager.Policy.SUPPRESSED_EFFECT_LIGHTS
                nm.setNotificationPolicy(
                    NotificationManager.Policy(
                        NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS,
                        0,
                        0,
                        suppressed
                    )
                )
            }
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            dndApplied = true
        }
    }

    private fun restoreDnd() {
        if (!dndApplied) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val prevFilter = savedInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        val prevPolicy = savedNotificationPolicy
        if (nm.isNotificationPolicyAccessGranted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && prevPolicy != null) {
                runCatching { nm.setNotificationPolicy(prevPolicy) }
            }
            runCatching { nm.setInterruptionFilter(prevFilter) }
        }
        dndApplied = false
        savedInterruptionFilter = null
        savedNotificationPolicy = null
    }

    private fun vibratePulse(ms: Long) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val z = event?.values?.getOrNull(2) ?: return
        // Z < -6.2 m/s^2 -> screen facing downward
        isPhoneFaceDown = z < -6.2f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val ch = NotificationChannel(CHANNEL_ID, "NOESIS Focus Live", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Live countdown timer for active focus sessions"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ch)
    }

    private fun refreshNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.notify(NOTIFICATION_ID, buildNotification()) }
    }

    private fun buildNotification(): Notification {
        val cur = FocusSessionController.state.value
        val isRu = GatekeeperRuntimeCache.latestSettings.language != "en"
        val mm = (cur.remainingSec / 60).toString().padStart(2, '0')
        val ss = (cur.remainingSec % 60).toString().padStart(2, '0')
        val goalLbl = cur.currentGoalTitle.trim()
        val subtitleLine = when {
            cur.phase == FocusPhase.BREAK -> if (isRu) "Перерыв" else "Break"
            goalLbl.isNotBlank() -> goalLbl
            else -> ""
        }

        val openPending = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pausePending = PendingIntent.getService(
            this, 1, Intent(this, FocusSessionService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPending = PendingIntent.getService(
            this, 2, Intent(this, FocusSessionService::class.java).apply { action = ACTION_STOP_AND_SAVE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val showCloseBtn = cur.isPaused && !cur.strictLockActive
        val remoteViews = RemoteViews(packageName, R.layout.notification_focus_timer).apply {
            if (subtitleLine.isNotBlank()) {
                setViewVisibility(R.id.tv_focus_subtitle, View.VISIBLE)
                setTextViewText(R.id.tv_focus_subtitle, subtitleLine)
            } else {
                setViewVisibility(R.id.tv_focus_subtitle, View.GONE)
            }
            setTextViewText(R.id.tv_focus_time, "$mm:$ss")
            setImageViewResource(
                R.id.btn_focus_toggle,
                if (cur.isPaused) R.drawable.ic_noesis_notif_play else R.drawable.ic_noesis_notif_pause
            )
            setOnClickPendingIntent(R.id.btn_focus_toggle, pausePending)
            setViewVisibility(R.id.btn_focus_stop, if (showCloseBtn) View.VISIBLE else View.GONE)
            setOnClickPendingIntent(R.id.btn_focus_stop, stopPending)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noesis_notif_timer)
            .setColor(android.graphics.Color.parseColor("#111318"))
            .setContentTitle("$mm:$ss")
            .setContentText(subtitleLine.ifBlank { "NOESIS" })
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        tickJob?.cancel()
        clearRuntimeProtections(application as? NoesisApplication)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "noesis_focus_live_v2"
        private const val NOTIFICATION_ID = 4108

        const val ACTION_START = "com.noesis.app.focus.START"
        const val ACTION_TOGGLE_PAUSE = "com.noesis.app.focus.TOGGLE_PAUSE"
        const val ACTION_SWITCH_GOAL = "com.noesis.app.focus.SWITCH_GOAL"
        const val ACTION_STOP_AND_SAVE = "com.noesis.app.focus.STOP_AND_SAVE"
        const val ACTION_EMERGENCY_EXIT = "com.noesis.app.focus.EMERGENCY_EXIT"
        const val ACTION_ADJUST_MINUTES = "com.noesis.app.focus.ADJUST_MINUTES"

        const val EXTRA_GOAL_ID = "goal_id"
        const val EXTRA_GOAL_TITLE = "goal_title"
        const val EXTRA_GOAL_COLOR = "goal_color"
        const val EXTRA_DELTA_MINUTES = "delta_minutes"

        /**
         * Logs ANY real timer work or rest (>= 10s -> at least 1 min, then nearest-minute rounding)
         * so cancelled or short focus sessions are never lost in the Calendar.
         */
        fun computeLoggedMinutesFromSeconds(elapsedSec: Int): Int {
            if (elapsedSec < 10) return 0
            return ((elapsedSec + 29) / 60).coerceAtLeast(1)
        }
    }
}
