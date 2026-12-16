package com.noesis.app.feature.gatekeeper

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.SectionHeader
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.core.security.BlockerGuardDialog
import com.noesis.app.core.security.BlockerPasswordGuard
import com.noesis.app.data.local.BlockedAppEntity
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.gatekeeper.GatekeeperBarrierActivity
import com.noesis.app.gatekeeper.GatekeeperMonitorService
import com.noesis.app.gatekeeper.GatekeeperOverlayController
import com.noesis.app.gatekeeper.GatekeeperPermissions
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import com.noesis.app.gatekeeper.InstalledAppInfo
import com.noesis.app.gatekeeper.ShortsPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified App & Shorts Shield («Барьер» / "Shield"):
 * - Separate Master App Blocker & AI Unlock toggles
 * - Independent Shorts / Reels / Clips Blocker with 3 regulation modes
 * - Auto-detected installed Social & Video apps with visual screen-time bars + Add-App picker
 * - Persists concise daily screen-time summaries into Calendar (`day_item_records`)
 * - Anti-Impulse Password Guard (first setup free; protects service-blocking settings once enabled)
 * - Editable Unlock Reward (All day or custom minutes 5..720)
 */
@Composable
fun GatekeeperScreen(
    repository: CognitiveRepository,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val blockedApps by repository.observeBlockedApps().collectAsState(initial = emptyList())
    val blockedMap = remember(blockedApps) { blockedApps.associateBy { it.packageName } }

    var hasOverlay by remember { mutableStateOf(false) }
    var accessibilityAlive by remember { mutableStateOf(false) }
    var hasUsageStats by remember { mutableStateOf(false) }
    var batteryUnrestricted by remember { mutableStateOf(false) }

    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var screenTimeToday by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var showPermissionsExpanded by remember { mutableStateOf(false) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var showCustomRewardDialog by remember { mutableStateOf(false) }
    var showShortsMinutesDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Anti-impulse guard state
    var pendingGuardedAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showGuardDialog by remember { mutableStateOf(false) }

    fun guarded(action: () -> Unit) {
        if (BlockerPasswordGuard.needsUnlock(settings)) {
            pendingGuardedAction = action
            showGuardDialog = true
        } else {
            action()
        }
    }

    fun refreshDiagnostics() {
        hasOverlay = GatekeeperPermissions.hasOverlayPermission(context)
        accessibilityAlive = GatekeeperRuntimeCache.accessibilityConnected ||
            GatekeeperPermissions.isAccessibilityServiceEnabled(context)
        hasUsageStats = GatekeeperPermissions.hasUsageStatsPermission(context)
        batteryUnrestricted = GatekeeperPermissions.isIgnoringBatteryOptimizations(context)
    }

    LaunchedEffect(Unit) {
        refreshDiagnostics()
        repository.syncGatekeeperRuntimeCache()
        val apps = withContext(Dispatchers.IO) {
            GatekeeperPermissions.loadInstalledLaunchableApps(context)
        }
        installedApps = apps
        val today = settings.todayDate()
        val startToday = today.atStartOfDay().toInstant(settings.zoneOffset).toEpochMilli()

        val usageToday = withContext(Dispatchers.IO) {
            GatekeeperPermissions.queryTodayScreenTimeMinutes(context, startToday)
        }
        screenTimeToday = usageToday

        GatekeeperPermissions.syncRecentScreenTimeToCalendar(
            context = context,
            repository = repository,
            settings = settings,
            blockedApps = blockedApps,
            isRussian = isRu
        )

        while (true) {
            delay(2500L)
            refreshDiagnostics()
        }
    }

    LaunchedEffect(blockedApps, settings.screenTimeExtraPkgsCsv) {
        if (installedApps.isNotEmpty()) {
            GatekeeperPermissions.syncRecentScreenTimeToCalendar(
                context = context,
                repository = repository,
                settings = settings,
                blockedApps = blockedApps,
                isRussian = isRu
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDiagnostics()
                scope.launch {
                    repository.syncGatekeeperRuntimeCache()
                    GatekeeperMonitorService.syncRunningState(context, settings.gatekeeperEnabled)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Show all enabled apps + detected social/video apps installed on this device
    val featuredApps = remember(installedApps, blockedMap) {
        installedApps.filter { it.isPopularDistraction || blockedMap[it.packageName]?.isEnabled == true }
    }
    val maxFeaturedMinutes = remember(featuredApps, screenTimeToday) {
        featuredApps.maxOfOrNull { screenTimeToday[it.packageName] ?: 0 }?.coerceAtLeast(1) ?: 1
    }
    val totalDistractionMinutes = remember(featuredApps, screenTimeToday) {
        featuredApps.sumOf { screenTimeToday[it.packageName] ?: 0 }
    }

    val enabledCount = blockedApps.count { it.isEnabled }
    val grantedCount = listOf(hasOverlay, accessibilityAlive, hasUsageStats, batteryUnrestricted).count { it }
    val allGranted = grantedCount == 4
    val exemptionReason = settings.activeExemptionReason()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "gk_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.blockerTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (settings.blockerLockActivated) colors.accentFocus.copy(alpha = 0.16f)
                            else colors.surface1
                        )
                        .border(
                            1.dp,
                            if (settings.blockerLockActivated) colors.accentFocus.copy(alpha = 0.55f) else colors.borderSubtle,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable {
                            haptics.tick()
                            if (!settings.blockerLockActivated) {
                                scope.launch {
                                    repository.prefs.setBlockerLockActivated(true)
                                    statusBanner = if (isRu) {
                                        "Защита включена. Ключ по умолчанию — в README на GitHub (можно сменить в Настройках)."
                                    } else {
                                        "Guard enabled. Default key is in the GitHub README (editable in Settings)."
                                    }
                                }
                            } else {
                                if (BlockerPasswordGuard.isSessionUnlocked()) {
                                    BlockerPasswordGuard.lockSessionImmediately()
                                    statusBanner = if (isRu) "Замок снова закрыт" else "Guard locked"
                                } else {
                                    pendingGuardedAction = {
                                        statusBanner = if (isRu) "Настройки открыты на 3 мин" else "Settings unlocked for 3 min"
                                    }
                                    showGuardDialog = true
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (settings.blockerLockActivated && !BlockerPasswordGuard.isSessionUnlocked()) {
                                Icons.Rounded.Lock
                            } else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (settings.blockerLockActivated) colors.accentFocus else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                !settings.blockerLockActivated -> if (isRu) "Вкл. пароль" else "Lock setup"
                                BlockerPasswordGuard.isSessionUnlocked() -> if (isRu) "Открыто" else "Unlocked"
                                else -> if (isRu) "Защищено" else "Locked"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.blockerLockActivated) colors.accentFocus else colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // First-time setup warning (zero password during initial setup!)
        if (!settings.blockerLockActivated) {
            item(key = "gk_first_setup") {
                NoesisCard(
                    containerColor = colors.accentStrategy.copy(alpha = 0.12f),
                    borderColor = colors.accentStrategy.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = if (isRu) {
                            "Первичная настройка без пароля. Когда настроите список — включите защиту сверху: ключ по умолчанию указан в GitHub README, или задайте свой в Настройках."
                        } else {
                            "First-time setup requires no password. When ready, enable Guard above — the default key is in the GitHub README, or set your own in Settings."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }
        }

        if (exemptionReason != null) {
            item(key = "gk_exemption") {
                NoesisCard(
                    containerColor = colors.accentChess.copy(alpha = 0.14f),
                    borderColor = colors.accentChess.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRu) "Пауза: $exemptionReason" else "Paused: $exemptionReason",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentChess,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenSettings) {
                            Text(if (isRu) "Настроить" else "Edit", color = colors.textPrimary)
                        }
                    }
                }
            }
        }

        if (statusBanner != null) {
            item(key = "gk_banner") {
                NoesisCard(
                    containerColor = colors.accentStrategy.copy(alpha = 0.14f),
                    borderColor = colors.accentStrategy.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(statusBanner!!, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }
        }

        // 1. Separate Master App Blocker + Separate AI Unlock Toggle + Recents Dismissal
        item(key = "gk_master") {
            val activeAccent = if (settings.gatekeeperEnabled && hasOverlay) colors.accentChess else colors.accentStrategy
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(activeAccent.copy(alpha = 0.16f))
                                .border(1.dp, activeAccent.copy(alpha = 0.32f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = activeAccent, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isRu) "Блокировка приложений" else "App Blocker",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (settings.gatekeeperEnabled) {
                                    if (isRu) "Активно: $enabledCount" else "Active: $enabledCount"
                                } else {
                                    if (isRu) "Выключено" else "Off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settings.gatekeeperEnabled) activeAccent else colors.textTertiary
                            )
                        }
                    }
                    Switch(
                        checked = settings.gatekeeperEnabled,
                        onCheckedChange = { checked ->
                            haptics.tick()
                            val apply: () -> Unit = {
                                scope.launch {
                                    repository.setGatekeeperShield(checked)
                                    GatekeeperMonitorService.syncRunningState(context, checked)
                                }
                            }
                            if (checked) apply() else guarded(apply)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = activeAccent)
                    )
                }

                NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Separate AI Proof Unlock toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accentStrategy.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isRu) "Проверка работы через ИИ" else "AI Proof Unlock",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (settings.aiUnlockEnabled) {
                                    if (isRu) "Кнопка разблокировки на барьере" else "AI proof unlock on barrier"
                                } else {
                                    if (isRu) "Вы сами решаете и вносите дело" else "Self-report completed work without AI"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                    Switch(
                        checked = settings.aiUnlockEnabled,
                        onCheckedChange = { checked ->
                            haptics.tick()
                            guarded {
                                scope.launch {
                                    repository.prefs.setAiUnlockEnabled(checked)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                    )
                }

                NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Clear from Android Recents switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isRu) "Убирать из списка открытых" else "Clear from Recents",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isRu) "Смахивает закрытое приложение из фона" else "Dismisses blocked app card from Overview",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                    Switch(
                        checked = settings.clearFromRecentsEnabled,
                        onCheckedChange = { checked ->
                            haptics.tick()
                            scope.launch {
                                repository.prefs.setClearFromRecentsEnabled(checked)
                                repository.syncGatekeeperRuntimeCache()
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                    )
                }

                NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                val thrMin = settings.effectiveFocusUnlockThresholdToday()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .clickable { haptics.tick(); onOpenSettings() }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRu) "Снятие барьера фокусом за день" else "Daily focus unlock goal",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (isRu) "от ${thrMin}м →" else "at ${thrMin}m →",
                        style = NoesisTextStyles.TabularMetric,
                        color = colors.accentStrategy,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 1.5 Quick Password-Free Breather for Today (moved here from Settings)
        if (settings.weeklyBreathersAllowed > 0 || settings.isBreatherActiveToday) {
            item(key = "gk_breather") {
                NoesisCard(
                    containerColor = colors.surface1,
                    borderColor = if (settings.isBreatherActiveToday) colors.accentChess.copy(alpha = 0.45f) else colors.borderSubtle,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRu) "Передышка (1 день)" else "Day Breather",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (settings.isBreatherActiveToday) {
                                    if (isRu) "Активна сегодня — барьер на паузе" else "Active today — shield paused"
                                } else {
                                    if (isRu) "Осталось на этой неделе: ${settings.breathersRemainingThisWeek} из ${settings.weeklyBreathersAllowed}"
                                    else "Remaining this week: ${settings.breathersRemainingThisWeek} / ${settings.weeklyBreathersAllowed}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settings.isBreatherActiveToday) colors.accentChess else colors.textSecondary
                            )
                        }
                        Text(
                            text = "${settings.breathersRemainingThisWeek} / ${settings.weeklyBreathersAllowed}",
                            style = NoesisTextStyles.TabularMetric,
                            color = colors.accentStrategy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!settings.isBreatherActiveToday) {
                        Spacer(modifier = Modifier.height(10.dp))
                        NoesisSecondaryButton(
                            text = if (isRu) "Взять передышку на сегодня (без пароля)" else "Take Breather Today (no password)",
                            accent = colors.accentStrategy,
                            enabled = settings.breathersRemainingThisWeek > 0,
                            onClick = {
                                haptics.confirm()
                                scope.launch {
                                    val ok = repository.prefs.activateBreatherForToday(settings)
                                    repository.syncGatekeeperRuntimeCache()
                                    if (ok) {
                                        statusBanner = if (isRu) "Передышка включена на сегодня" else "Breather active today"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 2. Independent Shorts / Reels / Vertical Video Shield
        item(key = "gk_shorts") {
            val activePlatforms = settings.shortsPlatformsSet
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.danger.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, tint = colors.danger, modifier = Modifier.size(21.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isRu) "Блокировка Shorts / Reels" else "Shorts & Reels Shield",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (settings.shortsBlockerEnabled) {
                                    when (settings.shortsBlockMode) {
                                        "always" -> if (isRu) "Полная блокировка 24/7" else "Always blocked"
                                        "daily_allowance" -> if (isRu) "Лимит: ${settings.shortsDailyMinutes} мин/день" else "Limit: ${settings.shortsDailyMinutes}m/day"
                                        else -> if (isRu) "Доступ после работы" else "Unlocks after work"
                                    }
                                } else {
                                    if (isRu) "Независимо от основного блока" else "Independent from app blocker"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settings.shortsBlockerEnabled) colors.danger else colors.textTertiary
                            )
                        }
                    }
                    Switch(
                        checked = settings.shortsBlockerEnabled,
                        onCheckedChange = { checked ->
                            haptics.tick()
                            val apply: () -> Unit = {
                                scope.launch {
                                    repository.prefs.setShortsConfig(checked, settings.shortsBlockMode, settings.shortsDailyMinutes, activePlatforms)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            }
                            if (checked) apply() else guarded(apply)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.danger)
                    )
                }

                if (settings.shortsBlockerEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    // Regulation mode pills
                    val modes = if (isRu) {
                        listOf("always" to "Полная", "daily_allowance" to "${settings.shortsDailyMinutes}м/день", "unlock_with_work" to "После дела")
                    } else {
                        listOf("always" to "Full 24/7", "daily_allowance" to "${settings.shortsDailyMinutes}m/day", "unlock_with_work" to "After work")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        modes.forEach { (modeId, label) ->
                            val sel = settings.shortsBlockMode == modeId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) colors.danger.copy(alpha = 0.18f) else colors.surface2)
                                    .border(1.dp, if (sel) colors.danger else colors.borderSubtle, RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.tick()
                                        guarded {
                                            if (modeId == "daily_allowance") {
                                                showShortsMinutesDialog = true
                                            } else {
                                                scope.launch {
                                                    repository.prefs.setShortsConfig(true, modeId, settings.shortsDailyMinutes, activePlatforms)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.danger else colors.textSecondary,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    // Platform selection chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShortsPlatform.entries.forEach { plat ->
                            val sel = plat.id in activePlatforms
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                                    .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.tick()
                                        val apply: () -> Unit = {
                                            val next = if (sel) activePlatforms - plat.id else activePlatforms + plat.id
                                            scope.launch {
                                                repository.prefs.setShortsConfig(true, settings.shortsBlockMode, settings.shortsDailyMinutes, next)
                                                repository.syncGatekeeperRuntimeCache()
                                            }
                                        }
                                        if (!sel) apply() else guarded(apply)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isRu) plat.labelRu else plat.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.accentStrategy else colors.textSecondary,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Smart Collapsible Permissions Card
        item(key = "gk_permissions") {
            val expanded = !allGranted || showPermissionsExpanded
            NoesisCard(
                containerColor = colors.surface1,
                borderColor = if (allGranted) colors.accentChess.copy(alpha = 0.45f) else colors.borderStrong,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { haptics.tick(); showPermissionsExpanded = !showPermissionsExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (allGranted) colors.accentChess else colors.accentFocus,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (allGranted) {
                                if (isRu) "Все разрешения активны (4/4)" else "Permissions ready (4/4)"
                            } else {
                                if (isRu) "Нужны разрешения ($grantedCount/4)" else "Permissions required ($grantedCount/4)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (allGranted) colors.accentChess else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                }

                if (expanded) {
                    Spacer(modifier = Modifier.height(10.dp))
                    NoesisDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    DiagStepRow("1", if (isRu) "Поверх окон" else "Display Over Apps", hasOverlay, if (hasOverlay) "OK" else (if (isRu) "Вкл." else "Enable")) {
                        GatekeeperPermissions.openOverlaySettings(context)
                    }
                    NoesisDivider(modifier = Modifier.padding(vertical = 8.dp))
                    DiagStepRow("2", if (isRu) "Спецвозможности (NOESIS)" else "Accessibility (NOESIS)", accessibilityAlive, if (accessibilityAlive) "OK" else (if (isRu) "Открыть" else "Open")) {
                        GatekeeperPermissions.openAccessibilitySettings(context)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentFocus.copy(alpha = if (accessibilityAlive) 0.06f else 0.12f))
                            .border(
                                1.dp,
                                colors.accentFocus.copy(alpha = if (accessibilityAlive) 0.20f else 0.38f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isRu) {
                                "APK установлен вручную (Android 13+)? Если спецвозможности серые: откройте «О приложении» → ⋮ сверху справа → «Разрешить ограниченные настройки» (Allow restricted settings), затем включите сервис."
                            } else {
                                "Sideloaded APK (Android 13+)? If Accessibility is greyed out: tap «App Info» → ⋮ (top right) → «Allow restricted settings», then enable the service."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.accentFocus.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                                .clickable {
                                    haptics.tick()
                                    GatekeeperPermissions.openAppInfoSettings(context)
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = colors.accentFocus,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isRu) "О приложении (App Info)" else "Open App Info",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    NoesisDivider(modifier = Modifier.padding(vertical = 8.dp))
                    DiagStepRow("3", if (isRu) "Статистика использования" else "Usage Access", hasUsageStats, if (hasUsageStats) "OK" else (if (isRu) "Вкл." else "Enable")) {
                        GatekeeperPermissions.openUsageAccessSettings(context)
                    }
                    NoesisDivider(modifier = Modifier.padding(vertical = 8.dp))
                    DiagStepRow("4", if (isRu) "Батарея без ограничений" else "Unrestricted Battery", batteryUnrestricted, if (batteryUnrestricted) "OK" else (if (isRu) "Разрешить" else "Allow")) {
                        GatekeeperPermissions.openBatteryOptimizationSettings(context)
                    }
                }
            }
        }

        // 4. Blocked Apps & Detected Social Networks + Visual Today Screen-Time Bars
        item(key = "gk_apps_section") {
            val totalTag = if (totalDistractionMinutes > 0) {
                " · ${GatekeeperPermissions.formatMinsShort(totalDistractionMinutes, isRu)}"
            } else ""
            SectionHeader(
                title = (if (isRu) "Блокируемые приложения" else "Blocked Apps") + totalTag,
                actionLabel = if (isRu) "+ Добавить" else "+ Add",
                onAction = { haptics.tick(); showAddAppDialog = true }
            )
            Spacer(modifier = Modifier.height(8.dp))
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                if (featuredApps.isEmpty()) {
                    Text(
                        text = if (isRu) "Нажмите «+ Добавить», чтобы выбрать приложения" else "Tap «+ Add» to pick apps to block",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    featuredApps.forEachIndexed { idx, appInfo ->
                        val mins = screenTimeToday[appInfo.packageName] ?: 0
                        CleanAppToggleRow(
                            appInfo = appInfo,
                            saved = blockedMap[appInfo.packageName],
                            todayUsedMinutes = mins,
                            usageFraction = (mins.toFloat() / maxFeaturedMinutes.toFloat()).coerceIn(0f, 1f),
                            isRussian = isRu,
                            onToggle = { checked ->
                                haptics.tick()
                                val apply: () -> Unit = {
                                    scope.launch {
                                        val displayName = if (appInfo.variantBadge != null) "${appInfo.label} (${appInfo.variantBadge})" else appInfo.label
                                        repository.toggleBlockedApp(appInfo.packageName, displayName, checked, settings.defaultTokenMinutes, settings.defaultDailyLimit)
                                        if (checked) GatekeeperMonitorService.syncRunningState(context, true)
                                    }
                                }
                                if (checked) apply() else guarded(apply)
                            }
                        )
                        if (idx < featuredApps.lastIndex) NoesisDivider()
                    }
                }
            }
        }

        // 5. Editable Unlock Reward (All Day OR 30m / 60m / Custom — no cramped 15m!)
        item(key = "gk_reward") {
            SectionHeader(title = if (isRu) "Награда за выполненное дело" else "Unlock Reward")
            Spacer(modifier = Modifier.height(8.dp))
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(14.dp)) {
                val isAllDay = settings.unlockRewardMode == "until_end_of_day"
                val curMins = settings.defaultTokenMinutes
                val customLabel = if (!isAllDay && curMins !in listOf(30, 60)) {
                    GatekeeperPermissions.formatMinsShort(curMins, isRu)
                } else {
                    if (isRu) "Своё" else "Custom"
                }
                val options = if (isRu) {
                    listOf(
                        Triple("Весь день", 0, 1.38f),
                        Triple("30м", 30, 0.88f),
                        Triple("60м", 60, 0.88f),
                        Triple(customLabel, -1, 1.02f)
                    )
                } else {
                    listOf(
                        Triple("All Day", 0, 1.32f),
                        Triple("30m", 30, 0.88f),
                        Triple("60m", 60, 0.88f),
                        Triple(customLabel, -1, 1.04f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { (label, mins, weight) ->
                        val active = when (mins) {
                            0 -> isAllDay
                            -1 -> !isAllDay && curMins !in listOf(30, 60)
                            else -> !isAllDay && curMins == mins
                        }
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .height(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (active) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                                .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(11.dp))
                                .clickable {
                                    haptics.tick()
                                    guarded {
                                        if (mins == -1) {
                                            showCustomRewardDialog = true
                                        } else {
                                            scope.launch {
                                                if (mins == 0) {
                                                    repository.prefs.setUnlockReward("until_end_of_day", curMins)
                                                } else {
                                                    repository.prefs.setUnlockReward("minutes", mins)
                                                    repository.updateAllBlockedAppsDefaults(mins, settings.defaultDailyLimit)
                                                }
                                                repository.syncGatekeeperRuntimeCache()
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.accentStrategy else colors.textSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 6. Test Actions Row
        item(key = "gk_tests") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NoesisSecondaryButton(
                    text = if (isRu) "Тест экрана" else "Test Overlay",
                    accent = colors.textPrimary,
                    onClick = {
                        haptics.tick()
                        if (hasOverlay) {
                            GatekeeperOverlayController.showOrLaunchBarrier(
                                context = context,
                                packageName = "app.revanced.android.youtube",
                                appName = "YouTube",
                                isTest = true,
                                onResisted = { statusBanner = if (isRu) "Экран блокировки проверен" else "Overlay OK" },
                                onGoHome = {}
                            )
                        } else {
                            statusBanner = if (isRu) "Выдайте разрешение №1 «Поверх окон»" else "Enable Overlay permission first"
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                NoesisSecondaryButton(
                    text = if (settings.aiUnlockEnabled) {
                        if (isRu) "Тест ИИ" else "Test AI"
                    } else {
                        if (isRu) "Тест отчёта" else "Test Log"
                    },
                    accent = colors.accentStrategy,
                    onClick = {
                        context.startActivity(
                            Intent(context, GatekeeperBarrierActivity::class.java).apply {
                                putExtra(GatekeeperBarrierActivity.EXTRA_PACKAGE_NAME, "app.revanced.android.youtube")
                                putExtra(GatekeeperBarrierActivity.EXTRA_APP_NAME, "YouTube")
                                putExtra(GatekeeperBarrierActivity.EXTRA_IS_TEST, true)
                            }
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Modal: Convenient Add Any Installed App Picker
    if (showAddAppDialog) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(installedApps, query) {
            if (query.isBlank()) installedApps
            else {
                val q = query.trim().lowercase()
                installedApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
            }
        }
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Добавить приложение" else "Add App", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(if (isRu) "Поиск..." else "Search...", color = colors.textTertiary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered.take(80), key = { it.packageName }) { appInfo ->
                            val isEnabled = blockedMap[appInfo.packageName]?.isEnabled == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isEnabled) colors.accentStrategy.copy(alpha = 0.14f) else colors.surface2)
                                    .clickable {
                                        haptics.tick()
                                        val next = !isEnabled
                                        val apply: () -> Unit = {
                                            scope.launch {
                                                val displayName = if (appInfo.variantBadge != null) "${appInfo.label} (${appInfo.variantBadge})" else appInfo.label
                                                repository.toggleBlockedApp(appInfo.packageName, displayName, next, settings.defaultTokenMinutes, settings.defaultDailyLimit)
                                                if (next) GatekeeperMonitorService.syncRunningState(context, true)
                                            }
                                        }
                                        if (next) apply() else guarded(apply)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(appInfo.label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val mins = screenTimeToday[appInfo.packageName] ?: 0
                                    if (mins > 0 || appInfo.variantBadge != null) {
                                        val sub = listOfNotNull(appInfo.variantBadge, if (mins > 0) GatekeeperPermissions.formatMinsShort(mins, isRu) else null).joinToString(" · ")
                                        Text(sub, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
                                    }
                                }
                                Icon(
                                    imageVector = if (isEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (isEnabled) colors.accentChess else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) { Text(if (isRu) "Готово" else "Done", color = colors.accentStrategy) }
            }
        )
    }

    // Modal: Custom Unlock Reward Minutes
    if (showCustomRewardDialog) {
        var minsDraft by remember { mutableStateOf(settings.defaultTokenMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomRewardDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Длительность награды (мин)" else "Unlock Duration (min)", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = minsDraft,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) minsDraft = it },
                    label = { Text(if (isRu) "Минуты (5–720)" else "Minutes (5–720)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val v = (minsDraft.toIntOrNull() ?: 30).coerceIn(5, 720)
                        showCustomRewardDialog = false
                        scope.launch {
                            repository.prefs.setUnlockReward("minutes", v)
                            repository.updateAllBlockedAppsDefaults(v, settings.defaultDailyLimit)
                            repository.syncGatekeeperRuntimeCache()
                        }
                    }
                ) { Text(strings.save, color = colors.accentStrategy, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRewardDialog = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    // Modal: Daily Shorts Allowance Minutes
    if (showShortsMinutesDialog) {
        var minsDraft by remember { mutableStateOf(settings.shortsDailyMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showShortsMinutesDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Лимит Shorts в день (мин)" else "Daily Shorts Limit (min)", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = minsDraft,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) minsDraft = it },
                    label = { Text(if (isRu) "Минуты в день (1–180)" else "Minutes per day (1–180)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val v = (minsDraft.toIntOrNull() ?: 10).coerceIn(1, 180)
                        showShortsMinutesDialog = false
                        scope.launch {
                            repository.prefs.setShortsConfig(true, "daily_allowance", v, settings.shortsPlatformsSet)
                            repository.syncGatekeeperRuntimeCache()
                        }
                    }
                ) { Text(strings.save, color = colors.accentStrategy, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showShortsMinutesDialog = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    // Anti-Impulse Password Dialog
    if (showGuardDialog) {
        BlockerGuardDialog(
            settings = settings,
            isRussian = isRu,
            onStartCooldownReset = {
                scope.launch {
                    repository.prefs.setPasswordResetUnlockAt(System.currentTimeMillis() + BlockerPasswordGuard.RESET_COOLDOWN_MS)
                }
            },
            onCompleteCooldownReset = {
                scope.launch {
                    repository.prefs.setBlockerMasterKey(BlockerPasswordGuard.DEFAULT_GITHUB_KEY)
                    statusBanner = if (isRu) "Ключ сброшен на стандартный из GitHub README" else "Key reset to GitHub README default"
                }
            },
            onDismiss = {
                showGuardDialog = false
                pendingGuardedAction = null
            },
            onVerified = {
                showGuardDialog = false
                val run = pendingGuardedAction
                pendingGuardedAction = null
                run?.invoke()
            }
        )
    }
}

@Composable
private fun CleanAppToggleRow(
    appInfo: InstalledAppInfo,
    saved: BlockedAppEntity?,
    todayUsedMinutes: Int,
    usageFraction: Float,
    isRussian: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val isProtected = saved?.isEnabled == true
    val now = System.currentTimeMillis()
    val minsLeft = if (saved != null && saved.unlockedUntilEpochMs > now) ((saved.unlockedUntilEpochMs - now) / 60_000L).coerceAtLeast(1) else 0L

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appInfo.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val usageTag = if (todayUsedMinutes > 0) {
                    val fmt = GatekeeperPermissions.formatMinsShort(todayUsedMinutes, isRussian)
                    if (isRussian) "Сегодня: $fmt" else "Today: $fmt"
                } else null
                val statusTag = when {
                    minsLeft > 120 -> if (isRussian) "Открыто до конца дня" else "Unlocked all day"
                    minsLeft > 0 -> if (isRussian) "Открыто ещё ${minsLeft}м" else "${minsLeft}m left"
                    appInfo.variantBadge != null -> appInfo.variantBadge
                    else -> null
                }
                val subtitle = listOfNotNull(statusTag, usageTag).joinToString(" · ").takeIf { it.isNotBlank() }
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (minsLeft > 0) colors.accentChess else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = isProtected,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
            )
        }
        if (todayUsedMinutes > 0) {
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { usageFraction.coerceAtLeast(0.05f) },
                color = if (todayUsedMinutes >= 60) colors.danger else colors.accentFocus,
                trackColor = colors.surface2,
                modifier = Modifier.fillMaxWidth().height(3.5.dp).clip(RoundedCornerShape(99.dp))
            )
        }
    }
}

@Composable
private fun DiagStepRow(
    num: String,
    title: String,
    ok: Boolean,
    statusText: String,
    onClick: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (ok) colors.success.copy(alpha = 0.16f) else colors.danger.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (ok) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(17.dp))
            else Text(num, style = NoesisTextStyles.TabularMetric, color = colors.danger)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(onClick = onClick) {
            Text(statusText, color = if (ok) colors.success else colors.accentStrategy, fontWeight = FontWeight.SemiBold)
        }
    }
}
