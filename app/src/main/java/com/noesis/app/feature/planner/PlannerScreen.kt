package com.noesis.app.feature.planner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.noesis.app.core.MotivationLibrary
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.WorkDurationSelector
import com.noesis.app.core.designsystem.CelebrationBurstOverlay
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisFormField
import com.noesis.app.core.designsystem.NoesisGoalColorOptions
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSegmentedTabs
import com.noesis.app.core.designsystem.NoesisTextStyles
import androidx.compose.ui.text.input.ImeAction
import com.noesis.app.core.designsystem.NoesisSentenceKeyboardOptions
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.goalColorForKey
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.localizedDetails
import com.noesis.app.data.local.localizedTitle
import com.noesis.app.feature.notes.KeepBackgroundCanvas
import com.noesis.app.feature.notes.KeepBackgroundPreset
import com.noesis.app.feature.notes.KeepNoteColor
import com.noesis.app.data.remote.ByokLlmClient
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.core.richtext.KeepInlineFormatBar
import com.noesis.app.core.richtext.KeepRichEditorState
import com.noesis.app.core.richtext.KeepSeamlessRichEditor
import com.noesis.app.core.richtext.RichTextCodec
import com.noesis.app.data.local.ActivityLogEntity
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.PlannerGoalEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.AiJudgeVerdict
import com.noesis.app.data.remote.AiProofJudge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 3-Tab Tasks & Growth Hub («Дела» / "Tasks"):
 * - Finger drag-and-drop vertical reordering (`DragIndicator` handle -> persists `sortOrder`)
 * - Unlimited Rich-Text task descriptions (tap any task/routine/goal to open WYSIWYG rich editor!)
 * - Clean compact 1-line preview on list cards (or hidden when empty)
 * - Safe Edit Mode (`Правка`) to prevent accidental deletion
 */
@Composable
fun PlannerScreen(
    repository: CognitiveRepository,
    requestedTab: Int = -1,
    onConsumeRequestedTab: () -> Unit = {},
    onEditorVisibilityChange: (Boolean) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val stepPx = with(LocalDensity.current) { 54.dp.toPx() }

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val allGoals by repository.observeGoals().collectAsState(initial = emptyList())
    val logs by repository.observeActivityLogs().collectAsState(initial = emptyList())
    val dayRecords by repository.observeDayItemRecords().collectAsState(initial = emptyList())

    val today = settings.todayDate()
    val todayKey = today.toString()
    val yesterdayKey = today.minusDays(1).toString()

    val todayMinutes = remember(logs, todayKey) {
        logs.filter { it.dateIso == todayKey }.sumOf { it.durationMinutes }
    }
    val weekMinutes = remember(logs, today) {
        val weekAgo = today.minusDays(6).toString()
        logs.filter { it.dateIso >= weekAgo }.sumOf { it.durationMinutes }
    }

    var activeTab by remember { mutableIntStateOf(if (requestedTab in 0..2) requestedTab else 0) } // 0 = Сегодня, 1 = Цели, 2 = Отчёт
    LaunchedEffect(requestedTab) {
        if (requestedTab in 0..2) {
            activeTab = requestedTab
            onConsumeRequestedTab()
        }
    }
    var quickDailyDraft by remember { mutableStateOf("") }
    var isQuickAddFocused by remember { mutableStateOf(false) }

    var dailyViewOffset by remember { mutableIntStateOf(0) }
    var routineDayOffset by remember { mutableIntStateOf(0) }
    val routineTargetDateKey = if (routineDayOffset == 0) todayKey else yesterdayKey

    var showAddDailyDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<PlannerGoalEntity?>(null) }
    var showAiVerifyDialog by remember { mutableStateOf(false) }
    var editingNoteLog by remember { mutableStateOf<ActivityLogEntity?>(null) }
    var celebrationMsg by remember { mutableStateOf<String?>(null) }

    // Live drag state
    var draggingGoalId by remember { mutableStateOf<Long?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }

    val routineHabits = remember(allGoals) {
        allGoals.filter { it.kind == "ASPIRATION" && it.isRoutine }
    }
    val growthGoals = remember(allGoals) {
        allGoals.filter { it.kind == "ASPIRATION" && !it.isRoutine }
    }

    LaunchedEffect(routineHabits, todayKey, settings.routineDefaultChecked) {
        if (routineHabits.isNotEmpty()) {
            repository.ensureRoutineSnapshotsForDate(routineHabits, todayKey, settings.routineDefaultChecked)
            repository.ensureRoutineSnapshotsForDate(routineHabits, yesterdayKey, settings.routineDefaultChecked)
        }
    }

    val recordMap = remember(dayRecords) {
        dayRecords.associateBy { "${it.dateIso}|${it.itemKey}" }
    }

    val dailyTodayItems = remember(allGoals, todayKey) {
        allGoals.filter { it.kind == "DAILY" && (!it.isDone || it.completedDateIso == todayKey) }
            .sortedWith(compareBy<PlannerGoalEntity> { it.isDone }.thenBy { it.sortOrder }.thenByDescending { it.createdAt })
    }
    val dailyYesterdayCompleted = remember(dayRecords, yesterdayKey) {
        dayRecords.filter { it.dateIso == yesterdayKey && it.kind == "DAILY" && it.completed }
    }

    val groupedLogs = remember(logs) { logs.groupBy { it.dateIso } }
    val hasApiKey = ByokLlmClient.hasApiConfigured(settings.byokBaseUrl, settings.byokApiKey)

    fun moveItemInList(list: List<PlannerGoalEntity>, fromIdx: Int, toIdx: Int) {
        if (fromIdx !in list.indices || toIdx !in list.indices || fromIdx == toIdx) return
        val mutable = list.toMutableList()
        val item = mutable.removeAt(fromIdx)
        mutable.add(toIdx, item)
        haptics.tick()
        scope.launch { repository.reorderGoals(mutable.map { it.id }) }
    }

    val isAnyEditorOpen = showAddDailyDialog || showAddGoalDialog || editingGoal != null
    LaunchedEffect(isAnyEditorOpen) {
        onEditorVisibilityChange(isAnyEditorOpen)
    }
    DisposableEffect(Unit) {
        onDispose { onEditorVisibilityChange(false) }
    }

    val headerBtnShape = if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || colors.cardStyle == CardVisualStyle.SOFT_ELEVATED) {
        CircleShape
    } else {
        RoundedCornerShape(12.dp)
    }

    Box(modifier = modifier.fillMaxSize().background(if (colors.isGlass) Color.Transparent else colors.bgVoid)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "pl_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.plannerTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (activeTab == 0) {
                            CompactDayToggle(
                                selectedOffset = dailyViewOffset,
                                isRussian = isRu,
                                onSelect = { haptics.tick(); dailyViewOffset = it }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(headerBtnShape)
                            .background(colors.accentStrategy)
                            .clickable {
                                haptics.tick()
                                when (activeTab) {
                                    0 -> showAddDailyDialog = true
                                    1 -> showAddGoalDialog = true
                                    else -> showAiVerifyDialog = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.addButton,
                            tint = colors.onAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            item(key = "pl_tabs") {
                NoesisSegmentedTabs(
                    options = if (isRu) listOf("Сегодня", "Цели", "Отчёт") else listOf("Today", "Goals", "Report"),
                    selectedIndex = activeTab,
                    onSelect = { haptics.tick(); activeTab = it },
                    accent = colors.accentStrategy
                )
            }

            when (activeTab) {
                // ================= TAB 0: СЕГОДНЯ =================
                0 -> {
                    if (dailyViewOffset == 0) {
                        val activeDailyItems = dailyTodayItems.filter { !it.isDone }
                        val doneDailyItems = dailyTodayItems.filter { it.isDone }

                        item(key = "daily_quick_add") {
                            val submitQuickDaily = {
                                val raw = quickDailyDraft.trim()
                                if (raw.isNotBlank()) {
                                    // Supports both single task and comma/newline list ("Картошка, помидоры, хлеб")
                                    val pieces = raw
                                        .split(Regex("[,;\\n]+"))
                                        .map { part ->
                                            val clean = part.trim()
                                            if (clean.isNotEmpty() && clean[0].isLowerCase()) {
                                                clean[0].titlecaseChar() + clean.substring(1)
                                            } else clean
                                        }
                                        .filter { it.isNotBlank() }
                                    quickDailyDraft = ""
                                    if (pieces.isNotEmpty()) {
                                        haptics.confirm()
                                        val usedColors = dailyTodayItems.map { it.colorKey }.toMutableList()
                                        scope.launch {
                                            pieces.forEach { piece ->
                                                val nextColor = pickNextUnusedDailyColor(usedColors)
                                                usedColors.add(nextColor)
                                                repository.saveGoal(
                                                    PlannerGoalEntity(
                                                        title = piece,
                                                        kind = "DAILY",
                                                        isRoutine = false,
                                                        colorKey = nextColor,
                                                        createdDateIso = todayKey
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val hasDraft = quickDailyDraft.isNotBlank()
                            val activeGlow = isQuickAddFocused || hasDraft
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (activeGlow) colors.accentStrategy.copy(alpha = if (colors.isDark) 0.22f else 0.13f)
                                        else colors.surface1
                                    )
                                    .border(
                                        width = if (activeGlow) 2.dp else 1.2.dp,
                                        color = if (activeGlow) colors.accentStrategy else colors.accentStrategy.copy(alpha = 0.40f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                                    if (quickDailyDraft.isEmpty()) {
                                        Text(
                                            text = if (isRu) "Добавить дело или список через запятую..." else "Add task or comma-separated list...",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = if (isQuickAddFocused) colors.textPrimary.copy(alpha = 0.55f) else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = quickDailyDraft,
                                        onValueChange = { next -> quickDailyDraft = autoCapitalizeFirstChar(quickDailyDraft, next) },
                                        singleLine = true,
                                        keyboardOptions = NoesisSentenceKeyboardOptions.copy(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { submitQuickDaily() }),
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary
                                        ),
                                        cursorBrush = SolidColor(colors.accentStrategy),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { isQuickAddFocused = it.isFocused }
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasDraft) colors.accentStrategy
                                            else colors.accentStrategy.copy(alpha = if (isQuickAddFocused) 0.34f else 0.18f)
                                        )
                                        .clickable(enabled = hasDraft) { submitQuickDaily() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = if (isRu) "Добавить" else "Add",
                                        tint = if (hasDraft) Color.White else colors.accentStrategy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        if (dailyTodayItems.isEmpty()) {
                            item(key = "daily_empty_today") {
                                EmptyHintRow(if (isRu) "Задач на сегодня нет" else "No tasks for today")
                            }
                        } else {
                            // Active (Uncompleted) Daily Tasks
                            itemsIndexed(items = activeDailyItems, key = { _, it -> "day_${it.id}" }) { index, task ->
                                val isCarriedOver = task.createdDateIso.isNotBlank() && task.createdDateIso < todayKey
                                val accentColor = goalColorForKey(task.colorKey)
                                val isDragging = draggingGoalId == task.id
                                val preview = remember(task.details, isRu) { RichTextCodec.extractPlainPreview(task.localizedDetails(isRu), 75) }

                                NoesisCard(
                                    modifier = Modifier
                                        .zIndex(if (isDragging) 10f else 0f)
                                        .graphicsLayer {
                                            translationY = if (isDragging) draggingOffsetY else 0f
                                            scaleX = if (isDragging) 1.02f else 1f
                                            scaleY = if (isDragging) 1.02f else 1f
                                        },
                                    containerColor = accentColor.copy(alpha = if (colors.isDark) 0.13f else 0.08f),
                                    borderColor = if (isDragging) colors.accentStrategy else accentColor.copy(alpha = if (colors.isDark) 0.45f else 0.38f),
                                    contentPadding = PaddingValues(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                    cornerRadius = 16.dp,
                                    onClick = { haptics.tick(); editingGoal = task }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        DragHandleBox(
                                            itemId = task.id,
                                            currentIndex = index,
                                            listSize = activeDailyItems.size,
                                            stepPx = stepPx,
                                            onDragStart = { draggingGoalId = task.id; draggingOffsetY = 0f },
                                            onDragDelta = { dy -> draggingOffsetY += dy },
                                            onStepSwap = { dir ->
                                                moveItemInList(activeDailyItems, index, index + dir)
                                                draggingOffsetY = 0f
                                            },
                                            onDragEnd = { draggingGoalId = null; draggingOffsetY = 0f }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(accentColor)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.localizedTitle(isRu),
                                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp),
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (preview.isNotBlank()) {
                                                Text(
                                                    text = preview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isCarriedOver) {
                                                Text(
                                                    text = if (isRu) "перенесено" else "carried over",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.accentFocus
                                                )
                                            }
                                        }
                                        RightCheckButton(
                                            checked = false,
                                            checkedColor = colors.success,
                                            onToggle = {
                                                haptics.confirm()
                                                scope.launch { repository.setDailyTaskCompleted(task, todayKey, true) }
                                            }
                                        )
                                    }
                                }
                            }

                            // Crisp Divider separating Active vs Completed tasks!
                            if (doneDailyItems.isNotEmpty()) {
                                item(key = "daily_done_divider") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(colors.borderStrong)
                                        )
                                        Text(
                                            text = if (isRu) "Выполнено · ${doneDailyItems.size}" else "Done · ${doneDailyItems.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(colors.borderStrong)
                                        )
                                    }
                                }

                                itemsIndexed(items = doneDailyItems, key = { _, it -> "day_done_${it.id}" }) { _, task ->
                                    NoesisCard(
                                        containerColor = colors.surface1.copy(alpha = 0.72f),
                                        borderColor = colors.borderSubtle,
                                        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                        cornerRadius = 15.dp,
                                        onClick = { haptics.tick(); editingGoal = task }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(22.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(colors.textTertiary.copy(alpha = 0.35f))
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = task.localizedTitle(isRu),
                                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                                color = colors.textTertiary,
                                                textDecoration = TextDecoration.LineThrough,
                                                fontWeight = FontWeight.Normal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            RightCheckButton(
                                                checked = true,
                                                checkedColor = colors.success,
                                                onToggle = {
                                                    haptics.tick()
                                                    scope.launch { repository.setDailyTaskCompleted(task, todayKey, false) }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (dailyYesterdayCompleted.isEmpty()) {
                            item(key = "daily_empty_yest") {
                                EmptyHintRow(if (isRu) "Вчера выполненных дел не было" else "No completed tasks yesterday")
                            }
                        } else {
                            itemsIndexed(items = dailyYesterdayCompleted, key = { _, it -> "dy_${it.itemKey}" }) { _, rec ->
                                NoesisCard(
                                    containerColor = colors.surface1,
                                    borderColor = colors.borderSubtle,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    cornerRadius = 16.dp
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = rec.titleSnapshot,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = colors.textSecondary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(colors.success.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.success, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ================= TAB 1: ЦЕЛИ (РУТИНА ПЕРВОЙ -> ЦЕЛИ ВТОРЫМИ) =================
                1 -> {
                    item(key = "sec_routine_hdr") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRu) "Рутина" else "Routine",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            CompactDayToggle(
                                selectedOffset = routineDayOffset,
                                isRussian = isRu,
                                onSelect = { haptics.tick(); routineDayOffset = it }
                            )
                        }
                    }

                    if (routineHabits.isEmpty()) {
                        item(key = "routine_empty") {
                            EmptyHintRow(if (isRu) "Нажми +, чтобы добавить рутину" else "Tap + to add a daily routine")
                        }
                    } else {
                        itemsIndexed(items = routineHabits, key = { _, it -> "rt_${it.id}" }) { index, habit ->
                            val recKey = "$routineTargetDateKey|routine_${habit.id}"
                            val storedRec = recordMap[recKey]
                            val isDone = storedRec?.completed
                                ?: ((habit.completedDateIso == routineTargetDateKey) || settings.routineDefaultChecked)
                            val explicitlyMissed = storedRec != null && !storedRec.completed
                            val dotColor = goalColorForKey(habit.colorKey)
                            val isDragging = draggingGoalId == habit.id
                            val preview = remember(habit.details, isRu) { RichTextCodec.extractPlainPreview(habit.localizedDetails(isRu), 75) }

                            NoesisCard(
                                modifier = Modifier
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) draggingOffsetY else 0f
                                        scaleX = if (isDragging) 1.02f else 1f
                                        scaleY = if (isDragging) 1.02f else 1f
                                    },
                                containerColor = colors.surface1,
                                borderColor = if (isDragging) colors.accentStrategy else colors.borderSubtle,
                                contentPadding = PaddingValues(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                cornerRadius = 16.dp,
                                onClick = { haptics.tick(); editingGoal = habit }
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    DragHandleBox(
                                        itemId = habit.id,
                                        currentIndex = index,
                                        listSize = routineHabits.size,
                                        stepPx = stepPx,
                                        onDragStart = { draggingGoalId = habit.id; draggingOffsetY = 0f },
                                        onDragDelta = { dy -> draggingOffsetY += dy },
                                        onStepSwap = { dir ->
                                            moveItemInList(routineHabits, index, index + dir)
                                            draggingOffsetY = 0f
                                        },
                                        onDragEnd = { draggingGoalId = null; draggingOffsetY = 0f }
                                    )
                                    Box(
                                        modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.localizedTitle(isRu),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (isDone) colors.textPrimary else colors.textSecondary,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (preview.isNotBlank()) {
                                            Text(
                                                text = preview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textTertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    RightCheckButton(
                                        checked = isDone,
                                        checkedColor = dotColor,
                                        showMissedCross = routineDayOffset == 1 && explicitlyMissed,
                                        onToggle = {
                                            val next = !isDone
                                            if (next) haptics.confirm() else haptics.tick()
                                            scope.launch { repository.setRoutineStatusForDate(habit, routineTargetDateKey, next) }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "sec_goals_hdr") {
                        Text(
                            text = if (isRu) "Цели" else "Goals",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (growthGoals.isEmpty()) {
                        item(key = "goals_empty") {
                            EmptyHintRow(if (isRu) "Нажми +, чтобы добавить цель" else "Tap + to add a goal")
                        }
                    } else {
                        itemsIndexed(items = growthGoals, key = { _, it -> "gl_${it.id}" }) { index, goal ->
                            val isDragging = draggingGoalId == goal.id
                            val keepColor = KeepNoteColor.fromKey(goal.colorKey)
                            val hasBg = goal.backgroundKey != "none"
                            val resolvedFill = keepColor.resolveBg(colors.isDark)
                            val hasCustomSurface = resolvedFill != null || hasBg
                            val cardBg = resolvedFill ?: colors.surface1
                            val borderCol = when {
                                isDragging -> colors.accentStrategy
                                hasCustomSurface -> if (colors.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)
                                else -> colors.borderSubtle
                            }
                            val titleInk = if (hasCustomSurface && colors.isDark) Color.White else colors.textPrimary
                            val subInk = if (hasCustomSurface && colors.isDark) Color(0xFFDADEE8) else colors.textSecondary
                            val iconInk = if (hasCustomSurface && colors.isDark) Color(0xFFBCC4D6) else colors.textTertiary
                            val preview = remember(goal.details, isRu) { RichTextCodec.extractPlainPreview(goal.localizedDetails(isRu), 85) }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) draggingOffsetY else 0f
                                        scaleX = if (isDragging) 1.02f else 1f
                                        scaleY = if (isDragging) 1.02f else 1f
                                    }
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(cardBg)
                                    .border(
                                        width = if (isDragging) 1.8.dp else 1.dp,
                                        color = borderCol,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { haptics.tick(); editingGoal = goal }
                            ) {
                                if (hasBg) {
                                    KeepBackgroundCanvas(
                                        backgroundKey = goal.backgroundKey,
                                        isDark = colors.isDark,
                                        modifier = Modifier.matchParentSize()
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 64.dp)
                                        .padding(start = 6.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DragHandleBox(
                                        itemId = goal.id,
                                        currentIndex = index,
                                        listSize = growthGoals.size,
                                        stepPx = stepPx,
                                        onDragStart = { draggingGoalId = goal.id; draggingOffsetY = 0f },
                                        onDragDelta = { dy -> draggingOffsetY += dy },
                                        onStepSwap = { dir ->
                                            moveItemInList(growthGoals, index, index + dir)
                                            draggingOffsetY = 0f
                                        },
                                        onDragEnd = { draggingGoalId = null; draggingOffsetY = 0f }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = goal.localizedTitle(isRu),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp),
                                            color = titleInk,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (preview.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = preview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = subInk,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { haptics.tick(); editingGoal = goal }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = iconInk, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // ================= TAB 2: ОТЧЁТ =================
                else -> {
                    item(key = "report_summary_and_cta") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ReportMetricPill(
                                    label = if (isRu) "Сегодня" else "Today",
                                    value = formatMinutesCompact(todayMinutes, isRu),
                                    accent = colors.accentChess,
                                    modifier = Modifier.weight(1f)
                                )
                                ReportMetricPill(
                                    label = if (isRu) "За 7 дней" else "7 Days",
                                    value = formatMinutesCompact(weekMinutes, isRu),
                                    accent = colors.accentStrategy,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            NoesisPrimaryButton(
                                text = if (settings.aiUnlockEnabled) {
                                    if (isRu) "Подтвердить работу" else "Verify Work"
                                } else {
                                    if (isRu) "Записать работу" else "Log Work"
                                },
                                icon = Icons.Rounded.AutoAwesome,
                                containerColor = colors.accentStrategy,
                                contentColor = colors.onAccent,
                                onClick = { haptics.tick(); showAiVerifyDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (groupedLogs.isEmpty()) {
                        item(key = "report_empty") {
                            EmptyHintRow(if (isRu) "Записей пока нет" else "No entries yet")
                        }
                    } else {
                        groupedLogs.forEach { (dateIso, dayEntries) ->
                            item(key = "hdr_$dateIso") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatRelativeDate(dateIso, today, isRu),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = formatMinutesCompact(dayEntries.sumOf { it.durationMinutes }, isRu),
                                        style = NoesisTextStyles.TabularMetric,
                                        color = colors.accentChess
                                    )
                                }
                            }
                            itemsIndexed(items = dayEntries, key = { _, it -> "log_${it.id}" }) { _, entry ->
                                NoesisCard(
                                    containerColor = colors.surface1,
                                    borderColor = colors.borderSubtle,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    cornerRadius = 16.dp,
                                    onClick = { haptics.tick(); editingNoteLog = entry }
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = entry.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (entry.verifiedByAi) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = colors.accentChess, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            if (entry.notes.isNotBlank()) {
                                                Text(
                                                    text = entry.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = if (isRu) "+ Заметка" else "+ Note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textTertiary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = formatMinutesCompact(entry.durationMinutes, isRu),
                                            style = NoesisTextStyles.TabularMetric,
                                            color = colors.accentChess,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        CelebrationBurstOverlay(
            message = celebrationMsg,
            onFinished = { celebrationMsg = null }
        )

        // Full-window In-Activity Reader & Editor (shares MainActivity's real IME window so toolbar stays glued above keyboard!)
        if (showAddDailyDialog) {
            val nextUnused = remember(dailyTodayItems) {
                pickNextUnusedDailyColor(dailyTodayItems.map { it.colorKey })
            }
            TaskSeamlessEditorOverlay(
                initial = null,
                fixedKind = "DAILY",
                defaultColorKey = nextUnused,
                isRussian = isRu,
                onDismiss = { showAddDailyDialog = false },
                onDelete = null,
                onSave = { created ->
                    showAddDailyDialog = false
                    haptics.confirm()
                    scope.launch {
                        repository.saveGoal(created.copy(kind = "DAILY", isRoutine = false, createdDateIso = todayKey))
                    }
                }
            )
        }

        if (showAddGoalDialog) {
            TaskSeamlessEditorOverlay(
                initial = null,
                fixedKind = "ASPIRATION",
                defaultColorKey = "default",
                isRussian = isRu,
                onDismiss = { showAddGoalDialog = false },
                onDelete = null,
                onSave = { created ->
                    showAddGoalDialog = false
                    haptics.confirm()
                    scope.launch {
                        repository.saveGoal(created.copy(kind = "ASPIRATION", createdDateIso = todayKey))
                    }
                }
            )
        }

        val editing = editingGoal
        if (editing != null) {
            TaskSeamlessEditorOverlay(
                initial = editing,
                fixedKind = editing.kind,
                defaultColorKey = editing.colorKey,
                isRussian = isRu,
                onDismiss = { editingGoal = null },
                onDelete = {
                    editingGoal = null
                    scope.launch { repository.deleteGoal(editing) }
                },
                onSave = { updated ->
                    editingGoal = null
                    haptics.confirm()
                    scope.launch { repository.saveGoal(updated) }
                }
            )
        }
    }

    // Dialog: Manual Short Note Editor on Report entry (also supports delete)
    val noteLog = editingNoteLog
    if (noteLog != null) {
        var noteDraft by remember(noteLog.id) { mutableStateOf(noteLog.notes) }
        AlertDialog(
            onDismissRequest = { editingNoteLog = null },
            containerColor = colors.surface1,
            title = {
                Text(noteLog.title, color = colors.textPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoesisFormField(
                        value = noteDraft,
                        onValueChange = { next -> if (next.length <= 240) noteDraft = next },
                        label = if (isRu) "Что прошёл (кратко)" else "Short summary",
                        placeholder = if (isRu) "Короткий итог сессии..." else "Short session summary...",
                        accent = colors.accentStrategy,
                        minLines = 2,
                        maxLines = 4
                    )
                    TextButton(
                        onClick = {
                            editingNoteLog = null
                            haptics.tick()
                            scope.launch { repository.deleteActivityLog(noteLog) }
                        }
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRu) "Удалить запись" else "Delete entry", color = colors.danger)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    editingNoteLog = null
                    haptics.confirm()
                    scope.launch { repository.updateActivityLogNotes(noteLog.id, noteDraft) }
                }) { Text(strings.save, color = colors.accentStrategy, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteLog = null }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    if (showAiVerifyDialog) {
        AiWorkVerifyDialog(
            settings = settings,
            hasApiKey = hasApiKey,
            today = today,
            isRussian = isRu,
            onOpenSettings = { showAiVerifyDialog = false; onOpenSettings() },
            onDismiss = { showAiVerifyDialog = false },
            onApproved = { title, smartNote, durationMin, targetDateIso, verifiedByAi ->
                showAiVerifyDialog = false
                haptics.unlock()
                scope.launch {
                    val savedId = repository.addActivityLogReturningId(
                        title = title,
                        notes = smartNote,
                        durationMinutes = durationMin,
                        dateIso = targetDateIso,
                        verifiedByAi = verifiedByAi
                    )
                    val unlocked = targetDateIso == todayKey
                    if (unlocked) repository.grantUnlockToken("*", title, if (verifiedByAi) "ai_report" else "self_report")
                    val praise = if (isRu) MotivationLibrary.victoryLinesRu.random() else "Verified!"
                    celebrationMsg = if (unlocked) {
                        if (isRu) "$praise · Доступ открыт" else "$praise · Unlocked"
                    } else praise
                    editingNoteLog = ActivityLogEntity(
                        id = savedId,
                        title = title,
                        notes = smartNote,
                        durationMinutes = durationMin,
                        dateIso = targetDateIso,
                        verifiedByAi = verifiedByAi
                    )
                }
            }
        )
    }
}

@Composable
private fun DragHandleBox(
    itemId: Long,
    currentIndex: Int,
    listSize: Int,
    stepPx: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onStepSwap: (Int) -> Unit,
    onDragEnd: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    var acc by remember(itemId, currentIndex) { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(width = 30.dp, height = 42.dp)
            .pointerInput(itemId, currentIndex, listSize) {
                detectVerticalDragGestures(
                    onDragStart = { acc = 0f; onDragStart() },
                    onDragEnd = { acc = 0f; onDragEnd() },
                    onDragCancel = { acc = 0f; onDragEnd() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        acc += dragAmount
                        onDragDelta(dragAmount)
                        if (acc > stepPx && currentIndex < listSize - 1) {
                            acc = 0f
                            onStepSwap(+1)
                        } else if (acc < -stepPx && currentIndex > 0) {
                            acc = 0f
                            onStepSwap(-1)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = null,
            tint = colors.textTertiary.copy(alpha = 0.65f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Picks a vivid contrasting color NOT currently present among today's tasks (falls back to least-used).
 */
internal fun pickNextUnusedDailyColor(usedKeys: List<String>): String {
    val paletteOrder = listOf(
        "cyan", "coral", "violet", "emerald", "rose", "amber",
        "blue", "berry", "teal", "indigo", "gold", "slate"
    )
    val usedSet = usedKeys.toSet()
    val firstUnused = paletteOrder.firstOrNull { it !in usedSet }
    if (firstUnused != null) return firstUnused
    val counts = usedKeys.groupingBy { it }.eachCount()
    return paletteOrder.minByOrNull { counts[it] ?: 0 } ?: "cyan"
}

/**
 * Full-window In-Activity Reader & Editor for Tasks, Routines & Goals:
 * Hosted directly in MainActivity's real Window (NOT an Android Dialog!) so WindowInsets.ime
 * glues the Keep formatting toolbar flush above the soft keyboard on every Android / HyperOS device.
 */
@Composable
private fun TaskSeamlessEditorOverlay(
    initial: PlannerGoalEntity?,
    fixedKind: String,
    defaultColorKey: String,
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (PlannerGoalEntity) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    var title by remember { mutableStateOf(initial?.localizedTitle(isRussian) ?: "") }
    var richDetails by remember { mutableStateOf(initial?.localizedDetails(isRussian) ?: "") }
    var isRoutine by remember { mutableStateOf(initial?.isRoutine ?: false) }
    var colorKey by remember { mutableStateOf(initial?.colorKey ?: defaultColorKey) }
    var backgroundKey by remember { mutableStateOf(initial?.backgroundKey ?: "none") }
    val titleFocusRequester = remember { FocusRequester() }

    LaunchedEffect(initial?.id) {
        if (initial == null) {
            kotlinx.coroutines.delay(60L)
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    val richEditorState = remember(initial?.id ?: -1L) {
        KeepRichEditorState(richDetails) { encoded -> richDetails = encoded }
    }

    var showFormatBar by remember { mutableStateOf(fixedKind == "ASPIRATION") }
    var showColorStrip by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isMainGoal = fixedKind == "ASPIRATION" && !isRoutine
    val keepColor = KeepNoteColor.fromKey(colorKey)
    val resolvedKeepBg = if (isMainGoal) keepColor.resolveBg(colors.isDark) else null
    val hasGoalScene = isMainGoal && backgroundKey != "none"
    val hasCustomBackdrop = resolvedKeepBg != null || hasGoalScene
    val pageBg = resolvedKeepBg ?: colors.bgVoid
    val barBg = resolvedKeepBg ?: colors.surface1
    val editorInkPrimary = if (hasCustomBackdrop && colors.isDark) Color.White else colors.textPrimary
    val editorInkSecondary = if (hasCustomBackdrop && colors.isDark) Color(0xFFD0D6E4) else colors.textSecondary
    val editorInkHint = if (hasCustomBackdrop && colors.isDark) Color(0xFFB0B8CC) else colors.textTertiary
    val goalAccent = goalColorForKey(colorKey)
    val chromePillBg = if (colors.isDark) Color(0x30FFFFFF) else Color(0x16000000)

    fun commitAndClose() {
        if (title.isNotBlank()) {
            val base = initial ?: PlannerGoalEntity(title = title.trim())
            onSave(
                base.copy(
                    title = title.trim(),
                    details = richDetails,
                    kind = fixedKind,
                    isRoutine = if (fixedKind == "ASPIRATION") isRoutine else false,
                    colorKey = colorKey,
                    backgroundKey = if (fixedKind == "ASPIRATION" && !isRoutine) backgroundKey else "none",
                    builtInKey = ""
                )
            )
        } else {
            onDismiss()
        }
    }

    BackHandler {
        if (initial != null) commitAndClose() else onDismiss()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = pageBg) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasGoalScene) {
                KeepBackgroundCanvas(
                    backgroundKey = backgroundKey,
                    isDark = colors.isDark,
                    modifier = Modifier.matchParentSize()
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            ) {
                // Clean Seamless Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { if (initial != null) commitAndClose() else onDismiss() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = editorInkPrimary)
                    }

                    if (fixedKind == "ASPIRATION") {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chromePillBg)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(999.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(false to (if (isRussian) "Цель" else "Goal"), true to (if (isRussian) "Рутина" else "Routine")).forEach { (rFlag, lbl) ->
                                val active = isRoutine == rFlag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) goalAccent else Color.Transparent)
                                        .clickable { haptics.tick(); isRoutine = rFlag }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) Color.White else editorInkSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (onDelete != null) {
                            IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(20.dp))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (title.isNotBlank()) colors.accentStrategy else chromePillBg)
                                .clickable(enabled = title.isNotBlank()) { commitAndClose() }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (isRussian) "Готово" else "Save",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (title.isNotBlank()) colors.onAccent else editorInkHint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Seamless Reading & Editing Canvas
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isMainGoal) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(goalAccent)
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (title.isEmpty()) {
                                Text(
                                    text = if (fixedKind == "DAILY") {
                                        if (isRussian) "Название дела" else "Task title"
                                    } else {
                                        if (isRussian) "Название цели" else "Goal title"
                                    },
                                    style = TextStyle(fontSize = 23.sp, color = editorInkHint)
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = { next -> title = autoCapitalizeFirstChar(title, next) },
                                keyboardOptions = NoesisSentenceKeyboardOptions.copy(imeAction = ImeAction.Next),
                                textStyle = TextStyle(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = editorInkPrimary
                                ),
                                cursorBrush = SolidColor(goalAccent),
                                modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester)
                            )
                        }
                    }

                    KeepSeamlessRichEditor(
                        state = richEditorState,
                        placeholder = if (isRussian) "Описание, шаги, заметки (читай и правь прямо здесь)..." else "Description, steps, notes (read & edit directly here)...",
                        textColor = editorInkPrimary,
                        hintColor = editorInkHint,
                        cursorColor = goalAccent,
                        isDark = colors.isDark
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Expandable Palette Tray above Bottom Dock (Keep Colour + Scenic Background for Goals; 12 accents for Daily/Routine)
                if (showColorStrip) {
                    NoesisDivider()
                    if (isMainGoal) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface1)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isRussian) "Цвет" else "Colour",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KeepNoteColor.entries.forEach { kc ->
                                    val active = KeepNoteColor.fromKey(colorKey) == kc
                                    val swatchBg = kc.resolveBg(colors.isDark) ?: colors.surface2
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(swatchBg)
                                            .border(
                                                if (active) 2.5.dp else 1.dp,
                                                if (active) colors.accentStrategy else colors.borderStrong,
                                                CircleShape
                                            )
                                            .clickable { haptics.tick(); colorKey = kc.key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (colors.isDark) Color.White else colors.textPrimary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        } else if (kc == KeepNoteColor.DEFAULT) {
                                            Text("∅", color = colors.textSecondary, fontSize = 17.sp)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (isRussian) "Фон" else "Background",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KeepBackgroundPreset.entries.forEach { bgPreset ->
                                    val active = backgroundKey == bgPreset.key
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(colors.surface2)
                                                .border(
                                                    if (active) 2.5.dp else 1.dp,
                                                    if (active) colors.accentStrategy else colors.borderStrong,
                                                    CircleShape
                                                )
                                                .clickable { haptics.tick(); backgroundKey = bgPreset.key },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bgPreset != KeepBackgroundPreset.NONE) {
                                                KeepBackgroundCanvas(bgPreset.key, colors.isDark, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Text("∅", color = colors.textSecondary, fontSize = 18.sp)
                                            }
                                            if (active) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.accentStrategy),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (isRussian) bgPreset.labelRu else bgPreset.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface1)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NoesisGoalColorOptions.forEach { opt ->
                                val active = colorKey == opt.key
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(opt.color)
                                        .border(if (active) 2.5.dp else 1.dp, if (active) colors.textPrimary else Color.Transparent, CircleShape)
                                        .clickable { haptics.tick(); colorKey = opt.key; showColorStrip = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Keyboard-Docked Bottom Action & Formatting Bar
                NoesisDivider()
                if (showFormatBar) {
                    KeepInlineFormatBar(
                        state = richEditorState,
                        containerColor = barBg,
                        activePillColor = chromePillBg,
                        contentColor = editorInkPrimary,
                        isDark = colors.isDark,
                        onClose = { showFormatBar = false }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(barBg)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (showColorStrip) goalAccent.copy(alpha = 0.28f) else chromePillBg)
                                    .clickable { haptics.tick(); showColorStrip = !showColorStrip },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = if (showColorStrip) goalAccent else editorInkPrimary, modifier = Modifier.size(22.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(chromePillBg)
                                    .clickable { haptics.tick(); showColorStrip = false; showFormatBar = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.TextFormat, contentDescription = null, tint = editorInkPrimary, modifier = Modifier.size(22.dp))
                            }
                        }

                        if (richEditorState.canUndo || richEditorState.canRedo) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(enabled = richEditorState.canUndo, onClick = { richEditorState.undo() }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = if (richEditorState.canUndo) editorInkPrimary else editorInkHint, modifier = Modifier.size(20.dp))
                                }
                                IconButton(enabled = richEditorState.canRedo, onClick = { richEditorState.redo() }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = null, tint = if (richEditorState.canRedo) editorInkPrimary else editorInkHint, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface1,
            title = { Text(if (isRussian) "Удалить?" else "Delete?", color = colors.textPrimary) },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text(if (isRussian) "Удалить" else "Delete", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isRussian) "Отмена" else "Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun RightCheckButton(
    checked: Boolean,
    checkedColor: Color,
    showMissedCross: Boolean = false,
    onToggle: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when {
                        checked -> checkedColor
                        showMissedCross -> colors.danger.copy(alpha = 0.16f)
                        else -> colors.surface2
                    }
                )
                .border(
                    width = 1.6.dp,
                    color = when {
                        checked -> checkedColor
                        showMissedCross -> colors.danger
                        else -> colors.borderStrong
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            } else if (showMissedCross) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun CompactDayToggle(
    selectedOffset: Int,
    isRussian: Boolean,
    onSelect: (Int) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val labels = if (isRussian) listOf(0 to "Сегодня", 1 to "Вчера") else listOf(0 to "Today", 1 to "Yesterday")
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.surface1)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(999.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        labels.forEach { (off, label) ->
            val active = selectedOffset == off
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) colors.accentStrategy else Color.Transparent)
                    .clickable { onSelect(off) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) colors.onAccent else colors.textSecondary,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun EmptyHintRow(text: String) {
    val colors = NoesisThemeTokens.colors
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = colors.textTertiary)
    }
}

@Composable
private fun ReportMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    NoesisCard(
        modifier = modifier,
        containerColor = colors.surface1,
        borderColor = colors.borderSubtle,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        cornerRadius = 16.dp
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = NoesisTextStyles.EloMedium, color = accent, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiWorkVerifyDialog(
    settings: UserSettings,
    hasApiKey: Boolean,
    today: LocalDate,
    isRussian: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    onApproved: (title: String, smartNote: String, durationMinutes: Int, dateIso: String, verifiedByAi: Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val useAiJudge = settings.aiUnlockEnabled

    var logTitle by remember { mutableStateOf("") }
    var logDetails by remember { mutableStateOf("") }
    var logDaysBack by remember { mutableIntStateOf(0) }
    var logDuration by remember { mutableIntStateOf(45) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedBase64 by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var aiVerdict by remember { mutableStateOf<AiJudgeVerdict?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            attachedBitmap = bmp
            scope.launch(Dispatchers.IO) { attachedBase64 = AiProofJudge.bitmapToCompressedBase64(bmp) }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
                }
                if (decoded != null) {
                    attachedBitmap = decoded
                    attachedBase64 = withContext(Dispatchers.IO) { AiProofJudge.bitmapToCompressedBase64(decoded) }
                }
            }
        }
    }

    fun submit() {
        val cleanTitle = logTitle.trim()
        if (cleanTitle.isBlank()) return
        val targetDateIso = today.minusDays(logDaysBack.toLong()).toString()
        if (!useAiJudge) {
            haptics.confirm()
            onApproved(cleanTitle, logDetails.trim().take(160), logDuration, targetDateIso, false)
            return
        }
        haptics.tick()
        isVerifying = true
        aiVerdict = null
        aiError = null
        val reportBody = logDetails.trim().ifBlank { cleanTitle }

        scope.launch {
            val res = AiProofJudge.evaluateProof(
                baseUrl = settings.byokBaseUrl,
                apiKey = settings.byokApiKey,
                model = settings.byokModel,
                goalTitle = cleanTitle,
                userText = reportBody,
                photoBase64Jpeg = attachedBase64,
                language = settings.effectiveAiLangCode(),
                languageDirective = settings.effectiveAiLanguageDirective()
            )
            isVerifying = false
            res.onSuccess { v ->
                aiVerdict = v
                if (v.approved) {
                    val smartNote = if (settings.aiSmartNotesEnabled && v.summaryNote.isNotBlank()) v.summaryNote.trim()
                    else logDetails.trim().take(160)
                    onApproved(cleanTitle, smartNote, maxOf(logDuration, v.estimatedMinutes.coerceIn(15, 240)), targetDateIso, true)
                } else {
                    haptics.error()
                }
            }.onFailure { err ->
                haptics.error()
                aiError = err.message ?: if (isRussian) "Ошибка сети" else "Network error"
            }
        }
    }

    val canSubmit = !isVerifying && logTitle.isNotBlank() &&
        (!useAiJudge || (hasApiKey && (logDetails.isNotBlank() || attachedBase64 != null)))

    ModalBottomSheet(
        onDismissRequest = { if (!isVerifying) onDismiss() },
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
                    text = if (useAiJudge) {
                        if (isRussian) "Подтвердить работу" else "Verify Work"
                    } else {
                        if (isRussian) "Записать работу" else "Log Work"
                    },
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                CompactDayToggle(
                    selectedOffset = logDaysBack,
                    isRussian = isRussian,
                    onSelect = { haptics.tick(); logDaysBack = it }
                )
            }

            NoesisFormField(
                value = logTitle,
                onValueChange = { logTitle = it },
                label = if (isRussian) "Занятие" else "Activity",
                placeholder = if (isRussian) "Например: Английский, алгоритмы, чтение..." else "e.g. Algorithms, English, reading...",
                accent = colors.accentStrategy,
                singleLine = true
            )

            NoesisFormField(
                value = logDetails,
                onValueChange = { logDetails = it },
                label = if (isRussian) "Отчёт / конспект" else "Summary / Notes",
                placeholder = if (isRussian) "Ключевые выводы, решённые задачи, что усвоили..." else "Key takeaways, solved tasks, notes...",
                accent = colors.accentStrategy,
                minLines = if (useAiJudge) 3 else 2,
                maxLines = 6
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface2.copy(alpha = 0.72f))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                WorkDurationSelector(
                    minutes = logDuration,
                    onMinutesChange = { logDuration = it },
                    isRussian = isRussian,
                    accent = colors.accentStrategy,
                    thresholdHint = settings.focusUnlockThresholdMinutes
                )
            }

            if (useAiJudge) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NoesisSecondaryButton(if (isRussian) "Камера" else "Camera", { cameraLauncher.launch(null) }, Modifier.weight(1f), colors.textPrimary, Icons.Rounded.CameraAlt)
                    NoesisSecondaryButton(if (isRussian) "Фото" else "Photo", { galleryLauncher.launch("image/*") }, Modifier.weight(1f), colors.textPrimary, Icons.Rounded.PhotoLibrary)
                }
                if (attachedBitmap != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(bitmap = attachedBitmap!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)))
                        IconButton(onClick = { attachedBitmap = null; attachedBase64 = null }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(30.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f))) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (aiVerdict != null && !aiVerdict!!.approved) {
                    Text(aiVerdict!!.verdict, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                }
                if (aiError != null) {
                    Text(aiError!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                }
                if (!hasApiKey) {
                    NoesisSecondaryButton(if (isRussian) "Настроить API ключ" else "Configure API Key", onOpenSettings, Modifier.fillMaxWidth(), colors.accentFocus, Icons.Rounded.Settings)
                }
                if (isVerifying) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.accentStrategy, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRussian) "Проверка..." else "Checking...", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }

            NoesisPrimaryButton(
                text = if (useAiJudge) (if (isRussian) "Проверить" else "Verify") else (if (isRussian) "Записать" else "Save"),
                icon = if (useAiJudge) Icons.Rounded.AutoAwesome else Icons.Rounded.Check,
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                enabled = canSubmit,
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun formatMinutesCompact(minutes: Int, isRussian: Boolean): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (isRussian) {
        when {
            h > 0 && m > 0 -> "${h}ч ${m}м"
            h > 0 -> "${h} ч"
            else -> "${m} мин"
        }
    } else {
        when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }
}

private fun formatRelativeDate(dateIso: String, today: LocalDate, isRussian: Boolean): String {
    val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return dateIso
    return when (parsed) {
        today -> if (isRussian) "Сегодня" else "Today"
        today.minusDays(1) -> if (isRussian) "Вчера" else "Yesterday"
        else -> parsed.format(DateTimeFormatter.ofPattern("d MMM", if (isRussian) Locale("ru") else Locale.ENGLISH))
    }
}
