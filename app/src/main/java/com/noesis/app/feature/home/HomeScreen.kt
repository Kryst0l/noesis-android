package com.noesis.app.feature.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.noesis.app.core.MotivationLibrary
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.CelebrationBurstOverlay
import com.noesis.app.core.designsystem.MotivationPosterCard
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.StreakCalendarDialog
import com.noesis.app.core.designsystem.StreakFlameBadge
import com.noesis.app.core.designsystem.computeRolling30dMinutes
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.feature.focus.FocusSessionController
import com.noesis.app.feature.focus.FocusTimerCard
import com.noesis.app.gatekeeper.GatekeeperPermissions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure, calm, one-screen Focus home screen (fits cleanly without needing to scroll!):
 * - Minimal header (NOESIS + Evolving Flame Calendar + Settings)
 * - Optional compact Motivational Quote (before today's work is logged)
 * - Compact aesthetic Focus Timer with direct Music dock button & auto-popup Full-Screen Flip/Minimal clock.
 */
@Composable
fun HomeScreen(
    repository: CognitiveRepository,
    onOpenSettings: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenFaces: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenChess: () -> Unit,
    onOpenPlannerGoals: () -> Unit,
    onShowFullScreenClock: () -> Unit,
    isFullScreenClockShowing: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val allGoals by repository.observeGoals().collectAsState(initial = emptyList())
    val activityLogs by repository.observeActivityLogs().collectAsState(initial = emptyList())
    val dayRecords by repository.observeDayItemRecords().collectAsState(initial = emptyList())
    val blockedApps by repository.observeBlockedApps().collectAsState(initial = emptyList())
    val focusState by FocusSessionController.state.collectAsState()

    LaunchedEffect(Unit) {
        if (GatekeeperPermissions.hasUsageStatsPermission(context)) {
            GatekeeperPermissions.syncRecentScreenTimeToCalendar(
                context = context,
                repository = repository,
                settings = settings,
                blockedApps = blockedApps,
                isRussian = strings.isRussian
            )
        }
    }

    val today = settings.todayDate()
    val todayKey = today.toString()
    val yesterdayKey = today.minusDays(1).toString()
    val todayMinutes by repository.observeMinutesForDate(todayKey).collectAsState(initial = 0)
    val rolling30dMinutes = remember(activityLogs, today) { computeRolling30dMinutes(activityLogs, today) }
    val didWorkToday = todayMinutes > 0 || settings.isStreakLitToday
    val activeExemption = settings.activeExemptionReason()

    val focusGoals = remember(allGoals) {
        allGoals.filter { it.kind == "ASPIRATION" && !it.isRoutine && !it.isDone }
    }
    val activeRoutines = remember(allGoals) {
        allGoals.filter { it.kind == "ASPIRATION" && it.isRoutine }
    }

    LaunchedEffect(activeRoutines, todayKey, settings.routineDefaultChecked) {
        if (activeRoutines.isNotEmpty()) {
            repository.ensureRoutineSnapshotsForDate(activeRoutines, todayKey, settings.routineDefaultChecked)
            repository.ensureRoutineSnapshotsForDate(activeRoutines, yesterdayKey, settings.routineDefaultChecked)
        }
    }

    var currentQuote by remember(strings.isRussian, settings.motivationSourceMode, settings.customMotivationQuotesRaw) {
        mutableStateOf(
            MotivationLibrary.pickQuoteForSettings(
                sourceMode = settings.motivationSourceMode,
                customRaw = settings.customMotivationQuotesRaw,
                isRussian = strings.isRussian
            )
        )
    }

    var showStreakCalendar by remember { mutableStateOf(false) }
    var celebrationMsg by remember { mutableStateOf<String?>(null) }
    var lastInteractionMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var pendingStartAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingStartAction?.invoke()
        pendingStartAction = null
    }

    LaunchedEffect(focusState.notice?.id) {
        val n = focusState.notice
        if (n != null) {
            celebrationMsg = n.message
            FocusSessionController.consumeNotice()
        }
    }

    // Auto-pop back into full-screen clock after 15s inactivity while running (disabled in Strict Mode and Flip Phone mode)
    LaunchedEffect(focusState.isRunning, focusState.isPaused, focusState.strictLockActive, focusState.flipPhoneEnabled, isFullScreenClockShowing) {
        if (focusState.isRunning && !focusState.isPaused && !focusState.strictLockActive && !focusState.flipPhoneEnabled && !isFullScreenClockShowing) {
            while (focusState.isRunning && !focusState.isPaused && !focusState.strictLockActive && !focusState.flipPhoneEnabled && !isFullScreenClockShowing) {
                delay(2000L)
                if (System.currentTimeMillis() - lastInteractionMs >= 15_000L) {
                    onShowFullScreenClock()
                }
            }
        }
    }

    BackHandler(enabled = focusState.isRunning && focusState.strictLockActive) {
        // Prevent impulsive Back exit while Strict Mode is active
    }

    val showQuote = settings.motivationEnabled &&
        settings.showMotivationOnFocus &&
        !didWorkToday &&
        activeExemption == null &&
        !focusState.isRunning

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
            }
    ) {
        val fillScreenTimer = !showQuote && maxHeight >= 560.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (fillScreenTimer) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Compact Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NOESIS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StreakFlameBadge(
                        streakDays = settings.streakDays,
                        rolling30dMinutes = rolling30dMinutes,
                        litToday = didWorkToday,
                        onClick = { haptics.tick(); showStreakCalendar = true }
                    )
                    val iconShape = if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || colors.cardStyle == CardVisualStyle.SOFT_ELEVATED) {
                        CircleShape
                    } else {
                        RoundedCornerShape(13.dp)
                    }
                    IconButton(
                        onClick = { haptics.tick(); onOpenSettings() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(iconShape)
                            .background(colors.surface1)
                            .border(1.dp, colors.borderSubtle, iconShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2. Optional Motivational Quote (only before first work of the day; removed cleanly without squeezing weight(1f) timer)
            if (showQuote) {
                MotivationPosterCard(
                    quote = currentQuote,
                    visualStyle = settings.motivationVisualStyle,
                    isRussian = strings.isRussian,
                    onRefresh = {
                        haptics.tick()
                        currentQuote = MotivationLibrary.pickQuoteForSettings(
                            sourceMode = settings.motivationSourceMode,
                            customRaw = settings.customMotivationQuotesRaw,
                            exclude = currentQuote,
                            isRussian = strings.isRussian
                        )
                    }
                )
            }

            // 3. Dedicated Focus Timer (expands smoothly to fill screen when quote is hidden)
            FocusTimerCard(
                repository = repository,
                settings = settings,
                focusGoals = focusGoals,
                todayMinutes = todayMinutes,
                focusState = focusState,
                isRu = strings.isRussian,
                expandedLayout = fillScreenTimer,
                onOpenPlannerGoals = onOpenPlannerGoals,
                onOpenFullScreenClock = onShowFullScreenClock,
                onStartRequested = { startBlock ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        pendingStartAction = startBlock
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        startBlock()
                    }
                },
                modifier = if (fillScreenTimer) Modifier.weight(1f) else Modifier.fillMaxWidth()
            )

            if (!fillScreenTimer) {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        CelebrationBurstOverlay(
            message = celebrationMsg,
            onFinished = { celebrationMsg = null }
        )
    }

    if (showStreakCalendar) {
        StreakCalendarDialog(
            logs = activityLogs,
            dayRecords = dayRecords,
            activeRoutines = activeRoutines,
            routineDefaultChecked = settings.routineDefaultChecked,
            onToggleRoutineForDate = { habit, dateIso, done ->
                scope.launch { repository.setRoutineStatusForDate(habit, dateIso, done) }
            },
            streakDays = settings.streakDays,
            totalActiveDays = settings.totalActiveDays,
            rolling30dMinutes = rolling30dMinutes,
            today = today,
            isRussian = strings.isRussian,
            showScreenTimeInCalendar = settings.showScreenTimeInCalendar,
            onDismiss = { showStreakCalendar = false }
        )
    }
}
