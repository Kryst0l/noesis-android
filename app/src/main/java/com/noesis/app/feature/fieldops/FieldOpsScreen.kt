package com.noesis.app.feature.fieldops

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.CelebrationBurstOverlay
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisFormField
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSegmentedTabs
import com.noesis.app.core.designsystem.NoesisSentenceKeyboardOptions
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.NoesisTopBar
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.FieldMissionEntity
import com.noesis.app.data.local.FieldMissionLogEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.ByokLlmClient
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FieldOpsScreen(
    repository: CognitiveRepository,
    onBack: (() -> Unit)? = null,
    openManageInitially: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val missions by repository.observeFieldMissions().collectAsState(initial = emptyList())
    val logs by repository.observeFieldMissionLogs().collectAsState(initial = emptyList())

    val todayKey = settings.todayDate().toString()
    val yesterdayKey = settings.todayDate().minusDays(1).toString()

    // 0 = Today workspace, 1 = Library (База), 2 = Debrief Journal (Журнал)
    var selectedTab by remember(openManageInitially) { mutableIntStateOf(if (openManageInitially) 1 else 0) }
    var levelFilter by remember { mutableStateOf<Int?>(null) }
    var contextFilter by remember { mutableStateOf<String?>(null) }
    var todayDrawLevel by remember { mutableStateOf<Int?>(null) }

    var showAiHubSheet by remember { mutableStateOf(false) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<FieldMissionEntity?>(null) }
    var debriefMissionTarget by remember { mutableStateOf<FieldMissionEntity?>(null) }
    var viewingLogTarget by remember { mutableStateOf<FieldMissionLogEntity?>(null) }
    var deleteMissionConfirm by remember { mutableStateOf<FieldMissionEntity?>(null) }
    var deleteLogConfirm by remember { mutableStateOf<FieldMissionLogEntity?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var celebrationMsg by remember { mutableStateOf<String?>(null) }

    val activeMission = remember(missions) { missions.firstOrNull { it.isActive } }
    val todayLogs = remember(logs, todayKey) { logs.filter { it.dateIso == todayKey } }
    val filteredMissions = remember(missions, levelFilter, contextFilter) {
        missions.filter { m ->
            (levelFilter == null || m.level == levelFilter) &&
                (contextFilter == null || m.contextType == contextFilter)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NoesisTopBar(
                title = if (isRu) "Полевые миссии" else "Field Ops",
                accent = colors.accentMemory,
                onBack = onBack,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { haptics.tick(); showAiHubSheet = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.accentMemory.copy(alpha = 0.16f))
                                .border(1.dp, colors.accentMemory.copy(alpha = 0.35f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = if (isRu) "ИИ и шпаргалка" else "AI & Cheat Sheet",
                                tint = colors.accentMemory,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { haptics.tick(); showCreateEditor = true },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.accentStrategy)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = if (isRu) "Добавить миссию" else "New mission",
                                tint = colors.onAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )

            Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                NoesisSegmentedTabs(
                    options = if (isRu) {
                        listOf("Сегодня", "База (${missions.size})", "Журнал (${logs.size})")
                    } else {
                        listOf("Today", "Library (${missions.size})", "Log (${logs.size})")
                    },
                    selectedIndex = selectedTab,
                    onSelect = { haptics.tick(); selectedTab = it },
                    accent = colors.accentMemory
                )
            }

            when (selectedTab) {
                // TAB 0: Dedicated Morning-to-Evening Focus Workspace
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (activeMission != null) {
                            item(key = "fo_today_active") {
                                NoesisCard(
                                    containerColor = colors.accentMemory.copy(alpha = if (colors.isDark) 0.11f else 0.08f),
                                    borderColor = colors.accentMemory.copy(alpha = 0.45f),
                                    contentPadding = PaddingValues(20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(colors.accentMemory.copy(alpha = 0.18f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${FieldOpsDataBank.levelShortBadge(activeMission.level, isRu)} · ${FieldOpsDataBank.contextLabel(activeMission.contextType, isRu)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accentMemory,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { haptics.tick(); editorTarget = activeMission },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptics.tick()
                                                    scope.launch { repository.activateFieldMission(0L) }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = missionTitle(activeMission, isRu),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 27.sp
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = missionBriefing(activeMission, isRu),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        color = colors.textSecondary,
                                        lineHeight = 25.sp
                                    )

                                    Spacer(modifier = Modifier.height(20.dp))
                                    NoesisPrimaryButton(
                                        text = if (isRu) "Завершить · Разбор" else "Complete & Debrief",
                                        icon = Icons.Rounded.Check,
                                        containerColor = colors.accentChess,
                                        contentColor = Color.White,
                                        onClick = {
                                            haptics.tick()
                                            debriefMissionTarget = activeMission
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            item(key = "fo_today_draw") {
                                NoesisCard(
                                    containerColor = colors.surface1,
                                    contentPadding = PaddingValues(20.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.accentMemory.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Explore, contentDescription = null, tint = colors.accentMemory, modifier = Modifier.size(22.dp))
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (isRu) "Миссия на сегодня" else "Today's Mission",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (isRu) "Возьми с утра — закрой вечером разбором" else "Draw in the morning — debrief at night",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FieldPill(
                                            label = if (isRu) "Любой уровень" else "Any Level",
                                            selected = todayDrawLevel == null,
                                            accent = colors.accentMemory
                                        ) { todayDrawLevel = null }
                                        listOf(1, 2, 3).forEach { lv ->
                                            FieldPill(
                                                label = FieldOpsDataBank.levelShortBadge(lv, isRu),
                                                selected = todayDrawLevel == lv,
                                                accent = colors.accentMemory
                                            ) { todayDrawLevel = lv }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                    NoesisPrimaryButton(
                                        text = if (isRu) "Выбрать миссию дня" else "Draw Today's Mission",
                                        icon = Icons.Rounded.Shuffle,
                                        containerColor = colors.accentMemory,
                                        contentColor = colors.onAccent,
                                        onClick = {
                                            val pool = missions.filter { todayDrawLevel == null || it.level == todayDrawLevel }
                                            val minDone = pool.minOfOrNull { it.completedCount } ?: 0
                                            val candidates = pool.filter { it.completedCount == minDone }.ifEmpty { pool }
                                            val pick = candidates.randomOrNull()
                                            if (pick != null) {
                                                haptics.confirm()
                                                scope.launch { repository.activateFieldMission(pick.id) }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        TextButton(onClick = { haptics.tick(); selectedTab = 1 }) {
                                            Text(
                                                text = if (isRu) "Выбрать вручную из базы (${missions.size})" else "Pick manually from library (${missions.size})",
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (todayLogs.isNotEmpty()) {
                            item(key = "fo_today_done_hdr") {
                                Text(
                                    text = if (isRu) "Сделано сегодня (${todayLogs.size})" else "Done Today (${todayLogs.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accentChess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                            items(items = todayLogs, key = { "today_log_${it.id}" }) { log ->
                                val resolvedBriefing = remember(log.id, log.missionBriefingSnapshot, missions, isRu) {
                                    resolveMissionBriefingSnapshot(log, missions, isRu)
                                }
                                FieldLogCard(
                                    log = log,
                                    resolvedBriefing = resolvedBriefing,
                                    humanDate = formatFieldLogHumanDate(log.dateIso, todayKey, yesterdayKey, isRu),
                                    isRu = isRu,
                                    onOpen = { haptics.tick(); viewingLogTarget = log }
                                )
                            }
                        }
                    }
                }

                // TAB 1: Library (База) + Filters + Cheat-Sheet/AI Shortcut
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "fo_lib_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoesisSecondaryButton(
                                    text = if (isRu) "Шпаргалка и ИИ" else "AI & Prompt Sheet",
                                    icon = Icons.Rounded.AutoAwesome,
                                    accent = colors.accentMemory,
                                    onClick = { haptics.tick(); showAiHubSheet = true },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { haptics.tick(); showResetConfirm = true },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surface1)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = if (isRu) "Сбросить стандартные" else "Reset defaults",
                                        tint = colors.textSecondary
                                    )
                                }
                            }
                        }

                        item(key = "fo_lib_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FieldPill(if (isRu) "Все" else "All", levelFilter == null, colors.accentMemory) { levelFilter = null }
                                    listOf(1, 2, 3).forEach { lv ->
                                        FieldPill(FieldOpsDataBank.levelShortBadge(lv, isRu), levelFilter == lv, colors.accentMemory) {
                                            levelFilter = if (levelFilter == lv) null else lv
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        FieldOpsDataBank.CTX_LIVE to FieldOpsDataBank.contextLabel(FieldOpsDataBank.CTX_LIVE, isRu),
                                        FieldOpsDataBank.CTX_TEXT to FieldOpsDataBank.contextLabel(FieldOpsDataBank.CTX_TEXT, isRu),
                                        FieldOpsDataBank.CTX_SELF to FieldOpsDataBank.contextLabel(FieldOpsDataBank.CTX_SELF, isRu)
                                    ).forEach { (ctx, lbl) ->
                                        FieldPill(lbl, contextFilter == ctx, colors.accentStrategy) {
                                            contextFilter = if (contextFilter == ctx) null else ctx
                                        }
                                    }
                                }
                            }
                        }

                        items(items = filteredMissions, key = { "lib_m_${it.id}" }) { mission ->
                            val title = missionTitle(mission, isRu)
                            val briefing = missionBriefing(mission, isRu)

                            NoesisCard(
                                containerColor = if (mission.isActive) colors.accentMemory.copy(alpha = 0.11f) else colors.surface1,
                                borderColor = if (mission.isActive) colors.accentMemory.copy(alpha = 0.5f) else colors.borderSubtle,
                                contentPadding = PaddingValues(16.dp),
                                onClick = {
                                    haptics.confirm()
                                    scope.launch {
                                        repository.activateFieldMission(mission.id)
                                        selectedTab = 0
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${FieldOpsDataBank.levelShortBadge(mission.level, isRu)} · ${FieldOpsDataBank.contextLabel(mission.contextType, isRu)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accentMemory,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (mission.completedCount > 0) {
                                            Text("×${mission.completedCount}", style = NoesisTextStyles.TabularMetric, color = colors.accentChess)
                                        }
                                        if (mission.isCustom) {
                                            Text(
                                                text = if (isRu) "своя" else "custom",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = colors.accentStrategy
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { haptics.tick(); editorTarget = mission },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = briefing,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    lineHeight = 22.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (mission.isActive) {
                                            if (isRu) "Активна на сегодня" else "Active today"
                                        } else {
                                            if (isRu) "Нажми на карточку — взять на сегодня" else "Tap card to set for today"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mission.isActive) colors.accentMemory else colors.textTertiary
                                    )
                                    if (mission.isActive) {
                                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = colors.accentMemory, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: Permanent Editable Debrief Log
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (logs.isEmpty()) {
                            item(key = "fo_logs_empty") {
                                Text(
                                    text = if (isRu) "Завершённые разборы появятся здесь и в Календаре." else "Completed debriefs will appear here and in Calendar.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                                )
                            }
                        } else {
                            items(items = logs, key = { "fml_${it.id}" }) { log ->
                                val resolvedBriefing = remember(log.id, log.missionBriefingSnapshot, missions, isRu) {
                                    resolveMissionBriefingSnapshot(log, missions, isRu)
                                }
                                FieldLogCard(
                                    log = log,
                                    resolvedBriefing = resolvedBriefing,
                                    humanDate = formatFieldLogHumanDate(log.dateIso, todayKey, yesterdayKey, isRu),
                                    isRu = isRu,
                                    onOpen = { haptics.tick(); viewingLogTarget = log }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Complete New Debrief Sheet
        debriefMissionTarget?.let { mission ->
            FieldDebriefDialog(
                titleText = missionTitle(mission, isRu),
                initialTitleEditable = false,
                initialDateIso = todayKey,
                todayKey = todayKey,
                yesterdayKey = yesterdayKey,
                isRussian = isRu,
                onDismiss = { debriefMissionTarget = null },
                onSubmit = { _, dateIso, ctx, react, takeaway ->
                    debriefMissionTarget = null
                    scope.launch {
                        repository.completeFieldMissionDebrief(mission, dateIso, ctx, react, takeaway, isRu)
                        haptics.unlock()
                        celebrationMsg = if (isRu) "Миссия закрыта и записана в Календарь" else "Mission logged to Calendar"
                    }
                }
            )
        }

        // Completed Mission Viewer + Inline Edit Sheet
        viewingLogTarget?.let { existingLog ->
            val resolvedBriefing = remember(existingLog.id, existingLog.missionBriefingSnapshot, missions, isRu) {
                resolveMissionBriefingSnapshot(existingLog, missions, isRu)
            }
            CompletedMissionViewerSheet(
                log = existingLog,
                resolvedBriefing = resolvedBriefing,
                todayKey = todayKey,
                yesterdayKey = yesterdayKey,
                isRussian = isRu,
                onDismiss = { viewingLogTarget = null },
                onDelete = {
                    viewingLogTarget = null
                    deleteLogConfirm = existingLog
                },
                onSave = { newTitle, newDate, newCtx, newReact, newTakeaway ->
                    val updatedLog = existingLog.copy(
                        missionTitleSnapshot = newTitle.ifBlank { existingLog.missionTitleSnapshot },
                        missionBriefingSnapshot = resolvedBriefing,
                        dateIso = newDate,
                        contextNote = newCtx,
                        reactionNote = newReact,
                        takeawayNote = newTakeaway
                    )
                    viewingLogTarget = updatedLog
                    scope.launch {
                        repository.updateFieldMissionLog(
                            previousDateIso = existingLog.dateIso,
                            updated = updatedLog,
                            isRussian = isRu
                        )
                        haptics.confirm()
                    }
                }
            )
        }

        // Simple 2-Field Mission Editor Sheet (+ Delete button inside)
        if (showCreateEditor || editorTarget != null) {
            FieldMissionEditorSheet(
                initial = editorTarget,
                isRussian = isRu,
                onDismiss = { showCreateEditor = false; editorTarget = null },
                onDelete = editorTarget?.let { target ->
                    {
                        editorTarget = null
                        deleteMissionConfirm = target
                    }
                },
                onSave = { updated ->
                    showCreateEditor = false
                    editorTarget = null
                    scope.launch {
                        repository.saveFieldMission(updated)
                        haptics.confirm()
                    }
                }
            )
        }

        // AI Generator & Copy-Paste Cheat-Sheet Hub
        if (showAiHubSheet) {
            FieldOpsAiHubSheet(
                settings = settings,
                existingMissions = missions,
                isRussian = isRu,
                onDismiss = { showAiHubSheet = false },
                onSaveMissions = { imported ->
                    showAiHubSheet = false
                    scope.launch {
                        imported.forEach { repository.saveFieldMission(it) }
                        haptics.unlock()
                        selectedTab = 1
                        celebrationMsg = if (isRu) "Добавлено миссий: ${imported.size}" else "Added ${imported.size} missions"
                    }
                }
            )
        }

        deleteMissionConfirm?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteMissionConfirm = null },
                containerColor = colors.surface1,
                title = { Text(if (isRu) "Удалить миссию?" else "Delete Mission?", color = colors.textPrimary) },
                text = {
                    Text(
                        text = if (isRu) "«${missionTitle(target, true)}» будет удалена. История прошлых разборов в Календаре сохранится."
                        else "\"${missionTitle(target, false)}\" will be removed. Past Calendar logs stay intact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val toDel = target
                        deleteMissionConfirm = null
                        scope.launch { repository.deleteFieldMission(toDel) }
                    }) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteMissionConfirm = null }) { Text(strings.cancel, color = colors.textSecondary) }
                }
            )
        }

        deleteLogConfirm?.let { targetLog ->
            AlertDialog(
                onDismissRequest = { deleteLogConfirm = null },
                containerColor = colors.surface1,
                title = { Text(if (isRu) "Удалить разбор?" else "Delete Debrief?", color = colors.textPrimary) },
                text = { Text(targetLog.missionTitleSnapshot, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) },
                confirmButton = {
                    TextButton(onClick = {
                        val toDel = targetLog
                        deleteLogConfirm = null
                        scope.launch { repository.deleteFieldMissionLog(toDel) }
                    }) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteLogConfirm = null }) { Text(strings.cancel, color = colors.textSecondary) }
                }
            )
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = colors.surface1,
                title = { Text(if (isRu) "Сбросить встроенные миссии?" else "Reset Built-in Missions?", color = colors.textPrimary) },
                text = {
                    Text(
                        text = if (isRu) "Восстановятся все 27 исходных миссий. Свои миссии и история Календаря останутся."
                        else "Restores all 27 default missions. Your custom missions and Calendar history remain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showResetConfirm = false
                        scope.launch { repository.resetBuiltInFieldMissions(keepCustom = true); haptics.confirm() }
                    }) { Text(if (isRu) "Сбросить" else "Reset", color = colors.warning, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancel, color = colors.textSecondary) }
                }
            )
        }

        CelebrationBurstOverlay(message = celebrationMsg, onFinished = { celebrationMsg = null })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FieldLogCard(
    log: FieldMissionLogEntity,
    resolvedBriefing: String,
    humanDate: String,
    isRu: Boolean,
    onOpen: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    NoesisCard(
        containerColor = colors.surface1,
        contentPadding = PaddingValues(15.dp),
        onClick = onOpen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.size(7.dp).graphicsLayer { rotationZ = 45f }.background(colors.accentMemory))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = log.missionTitleSnapshot,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${FieldOpsDataBank.levelShortBadge(log.level, isRu)} · ${FieldOpsDataBank.contextLabel(log.contextType, isRu)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentMemory
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.surface2)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = humanDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface2)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val pages = if (isRu) listOf("Задание", "Мой ответ") else listOf("Mission", "My Debrief")
            pages.forEachIndexed { idx, label ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) colors.surface1 else Color.Transparent)
                        .clickable {
                            haptics.tick()
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) colors.accentMemory else colors.textTertiary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            if (page == 0) {
                Text(
                    text = resolvedBriefing.ifBlank { log.missionTitleSnapshot },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    lineHeight = 20.sp
                )
            } else {
                if (log.contextNote.isBlank() && log.reactionNote.isBlank() && log.takeawayNote.isBlank()) {
                    Text(
                        text = if (isRu) "Ответ не заполнен — нажми на карточку, чтобы добавить." else "No debrief saved — tap card to add.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        if (log.contextNote.isNotBlank()) DebriefLine(if (isRu) "Контекст" else "Context", log.contextNote)
                        if (log.reactionNote.isNotBlank()) DebriefLine(if (isRu) "Реакция" else "Reaction", log.reactionNote)
                        if (log.takeawayNote.isNotBlank()) DebriefLine(if (isRu) "Вывод" else "Takeaway", log.takeawayNote, highlight = true)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompletedMissionViewerSheet(
    log: FieldMissionLogEntity,
    resolvedBriefing: String,
    todayKey: String,
    yesterdayKey: String,
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (title: String, dateIso: String, ctx: String, react: String, takeaway: String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isEditing by remember(log.id) { mutableStateOf(false) }
    var titleDraft by remember(log.id, log.missionTitleSnapshot) { mutableStateOf(log.missionTitleSnapshot) }
    var dateIso by remember(log.id, log.dateIso) { mutableStateOf(log.dateIso) }
    var ctx by remember(log.id, log.contextNote) { mutableStateOf(log.contextNote) }
    var reaction by remember(log.id, log.reactionNote) { mutableStateOf(log.reactionNote) }
    var takeaway by remember(log.id, log.takeawayNote) { mutableStateOf(log.takeawayNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accentMemory.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${FieldOpsDataBank.levelShortBadge(log.level, isRussian)} · ${formatFieldLogHumanDate(dateIso, todayKey, yesterdayKey, isRussian)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentMemory,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isEditing) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                            .border(1.dp, if (isEditing) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(999.dp))
                            .clickable { haptics.tick(); isEditing = !isEditing }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = if (isEditing) Icons.Rounded.Close else Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (isEditing) colors.accentStrategy else colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEditing) (if (isRussian) "Отмена" else "Cancel") else (if (isRussian) "Изменить" else "Edit"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEditing) colors.accentStrategy else colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (!isEditing) {
                Text(
                    text = log.missionTitleSnapshot,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface2)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (isRussian) "ЗАДАНИЕ" else "MISSION BRIEFING",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentMemory,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = resolvedBriefing.ifBlank { log.missionTitleSnapshot },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        lineHeight = 21.sp
                    )
                }

                NoesisDivider()

                if (ctx.isBlank() && reaction.isBlank() && takeaway.isBlank()) {
                    Text(
                        text = if (isRussian) "Разбор пока пустой — нажми «Изменить», чтобы записать итог." else "Debrief is empty — tap Edit to record takeaways.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ctx.isNotBlank()) DebriefLine(if (isRussian) "Контекст" else "Context", ctx)
                        if (reaction.isNotBlank()) DebriefLine(if (isRussian) "Реакция" else "Reaction", reaction)
                        if (takeaway.isNotBlank()) DebriefLine(if (isRussian) "Вывод" else "Takeaway", takeaway, highlight = true)
                    }
                }
            } else {
                NoesisFormField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = if (isRussian) "Миссия" else "Mission",
                    accent = colors.accentMemory,
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldPill(if (isRussian) "Сегодня" else "Today", dateIso == todayKey, colors.accentMemory) { dateIso = todayKey }
                    FieldPill(if (isRussian) "Вчера" else "Yesterday", dateIso == yesterdayKey, colors.accentMemory) { dateIso = yesterdayKey }
                    if (dateIso != todayKey && dateIso != yesterdayKey) {
                        FieldPill(formatFieldLogHumanDate(dateIso, todayKey, yesterdayKey, isRussian), true, colors.accentStrategy) {}
                    }
                }
                NoesisFormField(
                    value = ctx,
                    onValueChange = { ctx = it },
                    label = if (isRussian) "Контекст" else "Context",
                    placeholder = if (isRussian) "Где и с кем произошла ситуация..." else "Where and with whom it happened...",
                    accent = colors.accentMemory,
                    minLines = 2,
                    maxLines = 4
                )
                NoesisFormField(
                    value = reaction,
                    onValueChange = { reaction = it },
                    label = if (isRussian) "Реакция человека" else "Reaction",
                    placeholder = if (isRussian) "Что заметили в голосе, паузах, взгляде..." else "What shifted in tone, pauses, or body language...",
                    accent = colors.accentMemory,
                    minLines = 2,
                    maxLines = 4
                )
                NoesisFormField(
                    value = takeaway,
                    onValueChange = { takeaway = it },
                    label = if (isRussian) "Вывод" else "Takeaway",
                    placeholder = if (isRussian) "Главное правило на будущее..." else "Key lesson to keep...",
                    accent = colors.accentChess,
                    minLines = 2,
                    maxLines = 4
                )
                NoesisPrimaryButton(
                    text = if (isRussian) "Сохранить" else "Save",
                    icon = Icons.Rounded.Check,
                    containerColor = colors.accentChess,
                    contentColor = Color.White,
                    enabled = ctx.isNotBlank() || reaction.isNotBlank() || takeaway.isNotBlank(),
                    onClick = {
                        onSave(titleDraft, dateIso, ctx, reaction, takeaway)
                        isEditing = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun resolveMissionBriefingSnapshot(
    log: FieldMissionLogEntity,
    missions: List<FieldMissionEntity>,
    isRu: Boolean
): String {
    if (log.missionBriefingSnapshot.isNotBlank()) return log.missionBriefingSnapshot
    val matched = missions.firstOrNull {
        it.titleRu == log.missionTitleSnapshot || it.titleEn == log.missionTitleSnapshot
    }
    return matched?.let { missionBriefing(it, isRu) }.orEmpty()
}

private fun formatFieldLogHumanDate(
    dateIso: String,
    todayKey: String,
    yesterdayKey: String,
    isRu: Boolean
): String {
    val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return dateIso
    val today = runCatching { LocalDate.parse(todayKey) }.getOrNull() ?: parsed
    val loc = if (isRu) Locale("ru") else Locale.ENGLISH
    val dayMonth = if (parsed.year == today.year) {
        parsed.format(DateTimeFormatter.ofPattern("d MMM", loc))
    } else {
        parsed.format(DateTimeFormatter.ofPattern("d MMM yy", loc))
    }
    return when (dateIso) {
        todayKey -> if (isRu) "Сегодня, $dayMonth" else "Today, $dayMonth"
        yesterdayKey -> if (isRu) "Вчера, $dayMonth" else "Yesterday, $dayMonth"
        else -> dayMonth
    }
}

private fun missionTitle(m: FieldMissionEntity, isRu: Boolean): String =
    if (isRu) m.titleRu.ifBlank { m.titleEn } else m.titleEn.ifBlank { m.titleRu }

private fun missionBriefing(m: FieldMissionEntity, isRu: Boolean): String =
    if (isRu) m.briefingRu.ifBlank { m.briefingEn } else m.briefingEn.ifBlank { m.briefingRu }

@Composable
private fun FieldPill(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else colors.surface1)
            .border(1.dp, if (selected) accent else colors.borderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else colors.textSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DebriefLine(label: String, value: String, highlight: Boolean = false) {
    val colors = NoesisThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (highlight) colors.accentChess else colors.textTertiary, fontWeight = FontWeight.SemiBold)
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, lineHeight = 19.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldDebriefDialog(
    titleText: String,
    initialTitleEditable: Boolean,
    initialDateIso: String,
    todayKey: String,
    yesterdayKey: String,
    isRussian: Boolean,
    initialCtx: String = "",
    initialReact: String = "",
    initialTakeaway: String = "",
    onDismiss: () -> Unit,
    onSubmit: (title: String, dateIso: String, ctx: String, react: String, takeaway: String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var titleDraft by remember { mutableStateOf(titleText) }
    var dateIso by remember { mutableStateOf(initialDateIso) }
    var ctx by remember { mutableStateOf(initialCtx) }
    var reaction by remember { mutableStateOf(initialReact) }
    var takeaway by remember { mutableStateOf(initialTakeaway) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (initialTitleEditable) (if (isRussian) "Редактировать разбор" else "Edit Debrief")
                    else (if (isRussian) "Вечерний разбор" else "Evening Debrief"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (!initialTitleEditable) {
                    Text(titleText, style = MaterialTheme.typography.bodyMedium, color = colors.accentMemory)
                }
            }

            if (initialTitleEditable) {
                NoesisFormField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = if (isRussian) "Миссия" else "Mission",
                    accent = colors.accentMemory,
                    singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldPill(if (isRussian) "Сегодня" else "Today", dateIso == todayKey, colors.accentMemory) { dateIso = todayKey }
                FieldPill(if (isRussian) "Вчера" else "Yesterday", dateIso == yesterdayKey, colors.accentMemory) { dateIso = yesterdayKey }
                if (dateIso != todayKey && dateIso != yesterdayKey) {
                    FieldPill(dateIso, true, colors.accentStrategy) {}
                }
            }
            NoesisFormField(
                value = ctx,
                onValueChange = { ctx = it },
                label = if (isRussian) "Контекст" else "Context",
                placeholder = if (isRussian) "Ситуация и собеседник..." else "Situation and context...",
                accent = colors.accentMemory,
                minLines = 2,
                maxLines = 4
            )
            NoesisFormField(
                value = reaction,
                onValueChange = { reaction = it },
                label = if (isRussian) "Реакция человека" else "Reaction",
                placeholder = if (isRussian) "Что заметили в ответ..." else "How the other person reacted...",
                accent = colors.accentMemory,
                minLines = 2,
                maxLines = 4
            )
            NoesisFormField(
                value = takeaway,
                onValueChange = { takeaway = it },
                label = if (isRussian) "Вывод" else "Takeaway",
                placeholder = if (isRussian) "Что сработало и что улучшить..." else "Key insight for next time...",
                accent = colors.accentChess,
                minLines = 2,
                maxLines = 4
            )
            NoesisPrimaryButton(
                text = if (isRussian) "Сохранить разбор" else "Save Debrief",
                icon = Icons.Rounded.Check,
                containerColor = colors.accentChess,
                contentColor = Color.White,
                enabled = ctx.isNotBlank() || reaction.isNotBlank() || takeaway.isNotBlank(),
                onClick = { onSubmit(titleDraft, dateIso, ctx, reaction, takeaway) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldMissionEditorSheet(
    initial: FieldMissionEntity?,
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (FieldMissionEntity) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var level by remember(initial) { mutableIntStateOf(initial?.level ?: FieldOpsDataBank.LEVEL_OBSERVE) }
    var contextType by remember(initial) { mutableStateOf(initial?.contextType ?: FieldOpsDataBank.CTX_LIVE) }
    var title by remember(initial) { mutableStateOf(if (initial == null) "" else missionTitle(initial, isRussian)) }
    var briefing by remember(initial) { mutableStateOf(if (initial == null) "" else missionBriefing(initial, isRussian)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) (if (isRussian) "Новая миссия" else "New Mission") else (if (isRussian) "Редактировать миссию" else "Edit Mission"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(20.dp))
                    }
                }
            }

            NoesisFormField(
                value = title,
                onValueChange = { title = it },
                label = if (isRussian) "Название" else "Title",
                placeholder = if (isRussian) "Короткое название миссии..." else "Short mission title...",
                accent = colors.accentMemory,
                singleLine = true
            )

            NoesisFormField(
                value = briefing,
                onValueChange = { briefing = it },
                label = if (isRussian) "Инструкция" else "Briefing",
                placeholder = if (isRussian) "Что именно нужно наблюдать или проверить..." else "What exactly to observe or test in practice...",
                accent = colors.accentMemory,
                minLines = 3,
                maxLines = 7
            )

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 3).forEach { lv ->
                    FieldPill(FieldOpsDataBank.levelShortBadge(lv, isRussian), level == lv, colors.accentMemory) { level = lv }
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(FieldOpsDataBank.CTX_LIVE, FieldOpsDataBank.CTX_TEXT, FieldOpsDataBank.CTX_SELF).forEach { ctx ->
                    FieldPill(FieldOpsDataBank.contextLabel(ctx, isRussian), contextType == ctx, colors.accentStrategy) { contextType = ctx }
                }
            }

            NoesisPrimaryButton(
                text = if (isRussian) "Сохранить" else "Save",
                icon = Icons.Rounded.Check,
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                enabled = title.trim().length >= 3 && briefing.trim().length >= 8,
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanBrief = briefing.trim()
                    val result = if (initial == null) {
                        FieldMissionEntity(
                            level = level,
                            contextType = contextType,
                            titleRu = cleanTitle,
                            titleEn = cleanTitle,
                            briefingRu = cleanBrief,
                            briefingEn = cleanBrief,
                            isCustom = true,
                            isEdited = false
                        )
                    } else {
                        initial.copy(
                            level = level,
                            contextType = contextType,
                            titleRu = if (isRussian) cleanTitle else initial.titleRu.ifBlank { cleanTitle },
                            titleEn = if (!isRussian) cleanTitle else initial.titleEn.ifBlank { cleanTitle },
                            briefingRu = if (isRussian) cleanBrief else initial.briefingRu.ifBlank { cleanBrief },
                            briefingEn = if (!isRussian) cleanBrief else initial.briefingEn.ifBlank { cleanBrief },
                            isEdited = true
                        )
                    }
                    onSave(result)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldOpsAiHubSheet(
    settings: UserSettings,
    existingMissions: List<FieldMissionEntity>,
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onSaveMissions: (List<FieldMissionEntity>) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberNoesisHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val hasAi = remember(settings.byokBaseUrl, settings.byokApiKey) {
        ByokLlmClient.hasApiConfigured(settings.byokBaseUrl, settings.byokApiKey)
    }

    var modeTab by remember { mutableIntStateOf(if (hasAi) 1 else 0) } // 0 = Prompt cheat-sheet, 1 = BYOK AI
    var copiedPrompt by remember { mutableStateOf(false) }
    var pastedText by remember { mutableStateOf("") }

    var wishText by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var generatedList by remember { mutableStateOf<List<FieldMissionEntity>>(emptyList()) }

    val parsedFromPaste = remember(pastedText, isRussian) {
        FieldOpsAiHelper.parseImportedMissions(pastedText, isRussian)
    }
    val existingTitles = remember(existingMissions, isRussian) {
        existingMissions.map { missionTitle(it, isRussian) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isRussian) "Добавить миссии с помощью ИИ" else "Add Missions With AI",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            NoesisSegmentedTabs(
                options = if (isRussian) {
                    listOf("Шпаргалка + Вставка", "Через API")
                } else {
                    listOf("Prompt Cheat-Sheet", "In-App AI")
                },
                selectedIndex = modeTab,
                onSelect = { haptics.tick(); modeTab = it },
                accent = colors.accentMemory
            )

            if (modeTab == 0) {
                Text(
                    text = if (isRussian) {
                        "1. Скопируй готовый промпт — в нём уже перечислены твои текущие миссии, чтобы ChatGPT/Gemini не повторялись.\n2. Отправь нейросети и вставь её ответ сюда."
                    } else {
                        "1. Copy the ready prompt — it already lists your existing missions so ChatGPT/Gemini won't repeat them.\n2. Paste the AI reply below."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    lineHeight = 19.sp
                )

                NoesisSecondaryButton(
                    text = if (copiedPrompt) {
                        if (isRussian) "Промпт скопирован" else "Prompt Copied"
                    } else {
                        if (isRussian) "Скопировать промпт для ИИ" else "Copy AI Prompt"
                    },
                    icon = if (copiedPrompt) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    accent = if (copiedPrompt) colors.accentChess else colors.accentMemory,
                    onClick = {
                        val prompt = FieldOpsAiHelper.buildCheatSheetPrompt(existingTitles, isRussian)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("NOESIS Field Ops Prompt", prompt))
                        copiedPrompt = true
                        haptics.confirm()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text(if (isRussian) "Вставь ответ нейросети" else "Paste AI output here") },
                    placeholder = {
                        Text("2 | LIVE | Пауза после вопроса | Замолчи на 3 секунды...")
                    },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                if (pastedText.isNotBlank()) {
                    Text(
                        text = if (parsedFromPaste.isEmpty()) {
                            if (isRussian) "Пока не распознано строк формата LEVEL | CONTEXT | Название | Инструкция"
                            else "No valid LEVEL | CONTEXT | Title | Briefing lines detected yet"
                        } else {
                            if (isRussian) "Готово к добавлению: ${parsedFromPaste.size}" else "Ready to add: ${parsedFromPaste.size}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (parsedFromPaste.isEmpty()) colors.warning else colors.accentChess,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                NoesisPrimaryButton(
                    text = if (isRussian) "Добавить (${parsedFromPaste.size})" else "Import (${parsedFromPaste.size})",
                    icon = Icons.Rounded.Check,
                    containerColor = colors.accentStrategy,
                    contentColor = colors.onAccent,
                    enabled = parsedFromPaste.isNotEmpty(),
                    onClick = { onSaveMissions(parsedFromPaste) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                if (!hasAi) {
                    Text(
                        text = if (isRussian) "Подключи API-ключ в Настройках или переключись на «Шпаргалка + Вставка»." else "Connect an API key in Settings or use the Prompt Cheat-Sheet tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                } else {
                    OutlinedTextField(
                        value = wishText,
                        onValueChange = { next -> wishText = autoCapitalizeFirstChar(wishText, next) },
                        label = { Text(if (isRussian) "На чём сфокусироваться (необязательно)" else "Topic focus (optional)") },
                        placeholder = { Text(if (isRussian) "Например: переговоры, спокойствие под давлением" else "e.g. negotiation leverage, calm under pressure") },
                        keyboardOptions = NoesisSentenceKeyboardOptions,
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    NoesisPrimaryButton(
                        text = if (aiBusy) (if (isRussian) "Генерация 5 миссий..." else "Generating 5 missions...")
                        else (if (isRussian) "Сгенерировать 5 новых миссий" else "Generate 5 Fresh Missions"),
                        icon = Icons.Rounded.AutoAwesome,
                        containerColor = colors.accentMemory,
                        contentColor = colors.onAccent,
                        enabled = !aiBusy,
                        onClick = {
                            aiBusy = true
                            aiError = null
                            scope.launch {
                                val res = FieldOpsAiHelper.generateMissionsWithByok(
                                    settings = settings,
                                    existingMissions = existingMissions,
                                    userWish = wishText,
                                    levelFilter = null,
                                    contextFilter = null,
                                    isRussian = isRussian
                                )
                                aiBusy = false
                                res.onSuccess { list ->
                                    generatedList = list
                                    haptics.confirm()
                                }.onFailure { err ->
                                    aiError = err.message ?: "Error"
                                    haptics.error()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (aiError != null) {
                        Text(aiError!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                    }

                    if (generatedList.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            generatedList.forEach { m ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surface2)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${FieldOpsDataBank.levelShortBadge(m.level, isRussian)} · ${missionTitle(m, isRussian)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = missionBriefing(m, isRussian),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            NoesisPrimaryButton(
                                text = if (isRussian) "Сохранить все (${generatedList.size}) в базу" else "Save All (${generatedList.size})",
                                icon = Icons.Rounded.Check,
                                containerColor = colors.accentChess,
                                contentColor = Color.White,
                                onClick = { onSaveMissions(generatedList) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
