package com.noesis.app.feature.calibration

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisFluidSlider
import com.noesis.app.core.designsystem.NoesisFormField
import com.noesis.app.core.designsystem.NoesisDivider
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
import com.noesis.app.data.local.CalibrationForecastEntity
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.ByokLlmClient
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScreen(
    repository: CognitiveRepository,
    onBack: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val forecasts by repository.observeCalibrationForecasts().collectAsState(initial = emptyList())

    val today = settings.todayDate()
    val todayKey = today.toString()

    val summary = remember(forecasts, todayKey) { CalibrationMath.computeSummary(forecasts, todayKey) }
    val insight = remember(summary, isRu) { CalibrationMath.computeHumanInsight(summary, isRu) }

    val dueForecasts = remember(forecasts, todayKey) {
        forecasts.filter { it.status == CalibrationMath.STATUS_PENDING && it.checkDateIso <= todayKey }
    }
    val upcomingForecasts = remember(forecasts, todayKey) {
        forecasts.filter { it.status == CalibrationMath.STATUS_PENDING && it.checkDateIso > todayKey }
    }
    val resolvedForecasts = remember(forecasts) {
        forecasts.filter { it.status != CalibrationMath.STATUS_PENDING }
    }
    val scoredResolved = remember(forecasts) {
        forecasts.filter { it.status == CalibrationMath.STATUS_HAPPENED || it.status == CalibrationMath.STATUS_DID_NOT_HAPPEN }
    }

    val hasAi = remember(settings.byokBaseUrl, settings.byokApiKey) {
        ByokLlmClient.hasApiConfigured(settings.byokBaseUrl, settings.byokApiKey)
    }

    var listTab by remember { mutableIntStateOf(0) } // 0 = Active, 1 = Archive
    var showChart by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingForecast by remember { mutableStateOf<CalibrationForecastEntity?>(null) }
    var resolveTarget by remember { mutableStateOf<CalibrationForecastEntity?>(null) }
    var deleteConfirmItem by remember { mutableStateOf<CalibrationForecastEntity?>(null) }

    var auditBusy by remember { mutableStateOf(false) }
    var auditError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
    ) {
        NoesisTopBar(
            title = if (isRu) "Калибровка" else "Calibration",
            accent = colors.accentFocus,
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { haptics.tick(); showCreateSheet = true },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.accentStrategy)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (isRu) "Новый прогноз" else "New forecast",
                        tint = colors.onAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Human Level & Plain-Language Diagnosis
            item(key = "cal_level_card") {
                val levelAccent = when {
                    summary.resolvedCount == 0 -> colors.accentStrategy
                    insight.levelNumber >= 4 -> colors.accentChess
                    insight.levelNumber == 3 -> colors.accentStrategy
                    else -> colors.warning
                }
                val hitPct = summary.actualHitRate?.let { "${(it * 100).roundToInt()}%" } ?: "—"
                val avgConfPct = summary.meanConfidence?.let { "${(it * 100).roundToInt()}%" } ?: "—"

                NoesisCard(
                    containerColor = colors.surface1,
                    borderColor = levelAccent.copy(alpha = 0.28f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(levelAccent.copy(alpha = 0.15f))
                                .border(1.dp, levelAccent.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = insight.levelTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = levelAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (summary.resolvedCount > 0) {
                            Text(
                                text = if (isRu) "Закрыто: ${summary.resolvedCount}" else "Resolved: ${summary.resolvedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = insight.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = insight.advice,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        lineHeight = 19.sp
                    )

                    if (summary.resolvedCount > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalMetricTile(
                                label = if (isRu) "Сбылось" else "Actual Hits",
                                value = hitPct,
                                accent = colors.accentChess,
                                modifier = Modifier.weight(1f)
                            )
                            CalMetricTile(
                                label = if (isRu) "Уверенность" else "Avg Confidence",
                                value = avgConfPct,
                                accent = colors.accentStrategy,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (summary.resolvedCount >= 2) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .clickable { haptics.tick(); showChart = !showChart }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRu) "Уверенность vs реальность" else "Confidence vs. Reality",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (showChart) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        AnimatedVisibility(visible = showChart) {
                            CalibrationBandComparisonList(
                                resolved = scoredResolved,
                                isRu = isRu,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }

                    if (scoredResolved.size >= 3) {
                        NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                        NoesisSecondaryButton(
                            text = if (auditBusy) (if (isRu) "Анализ промахов..." else "Analyzing misses...")
                            else (if (isRu) "Разбор перекосов через ИИ" else "AI Blind-Spot Audit"),
                            icon = Icons.Rounded.AutoAwesome,
                            accent = colors.accentMemory,
                            enabled = !auditBusy,
                            onClick = {
                                haptics.tick()
                                if (!hasAi) {
                                    onOpenSettings()
                                } else {
                                    auditBusy = true
                                    auditError = null
                                    scope.launch {
                                        val res = CalibrationAiClient.analyzeBiases(settings, scoredResolved, summary, isRu)
                                        auditBusy = false
                                        res.onSuccess { report ->
                                            repository.prefs.setLastCalibrationAuditText(report)
                                            haptics.confirm()
                                        }.onFailure { err ->
                                            auditError = err.message ?: "Error"
                                            haptics.error()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (auditError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(auditError!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                        }
                        if (settings.lastCalibrationAuditText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface2)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isRu) "Последний разбор ИИ" else "Latest AI Audit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentMemory,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = settings.lastCalibrationAuditText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Due Forecasts Surface Right Below With Instant 1-Tap Resolve
            if (dueForecasts.isNotEmpty()) {
                item(key = "cal_due_hdr") {
                    Text(
                        text = if (isRu) "Ждут итога (${dueForecasts.size})" else "Due Now (${dueForecasts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentFocus,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
                items(items = dueForecasts, key = { "due_${it.id}" }) { item ->
                    ForecastCard(
                        item = item,
                        today = today,
                        isDue = true,
                        isRu = isRu,
                        onCardTap = { haptics.tick(); resolveTarget = item },
                        onQuickResolve = { outcome ->
                            scope.launch {
                                repository.resolveCalibrationForecast(item, outcome, item.resolutionNote, todayKey)
                                if (outcome == CalibrationMath.STATUS_HAPPENED) haptics.unlock() else haptics.confirm()
                            }
                        },
                        onEditTap = { haptics.tick(); editingForecast = item }
                    )
                }
            }

            // 3. Clean Active vs Archive Switch
            item(key = "cal_tabs") {
                NoesisSegmentedTabs(
                    options = if (isRu) {
                        listOf("Активные (${upcomingForecasts.size})", "Архив (${resolvedForecasts.size})")
                    } else {
                        listOf("Active (${upcomingForecasts.size})", "Archive (${resolvedForecasts.size})")
                    },
                    selectedIndex = listTab,
                    onSelect = { haptics.tick(); listTab = it },
                    accent = colors.accentFocus
                )
            }

            val shownList = if (listTab == 0) upcomingForecasts else resolvedForecasts
            if (shownList.isEmpty()) {
                item(key = "cal_empty") {
                    Text(
                        text = if (listTab == 0) {
                            if (isRu) "Нажми «+» справа вверху — запиши прогноз и уверенность в %." else "Tap «+» above to record a forecast and confidence %."
                        } else {
                            if (isRu) "Закрытые прогнозы появятся здесь." else "Resolved forecasts will appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
            } else {
                items(items = shownList, key = { "fc_${it.id}" }) { item ->
                    ForecastCard(
                        item = item,
                        today = today,
                        isDue = false,
                        isRu = isRu,
                        onCardTap = {
                            haptics.tick()
                            if (item.status == CalibrationMath.STATUS_PENDING) {
                                resolveTarget = item
                            } else {
                                editingForecast = item
                            }
                        },
                        onQuickResolve = null,
                        onEditTap = { haptics.tick(); editingForecast = item }
                    )
                }
            }
        }
    }

    // Create or Edit Bottom Sheet
    val activeEditTarget = editingForecast
    if (showCreateSheet || activeEditTarget != null) {
        ForecastEditorSheet(
            initial = activeEditTarget,
            today = today,
            isRu = isRu,
            onDismiss = {
                showCreateSheet = false
                editingForecast = null
            },
            onDelete = activeEditTarget?.let { target ->
                {
                    editingForecast = null
                    deleteConfirmItem = target
                }
            },
            onSave = { statement, cat, confPct, checkIso, status, whyNote ->
                val target = activeEditTarget
                showCreateSheet = false
                editingForecast = null
                scope.launch {
                    val nextResolvedIso = when {
                        status == CalibrationMath.STATUS_PENDING -> ""
                        target != null && target.resolvedDateIso.isNotBlank() && target.status == status -> target.resolvedDateIso
                        else -> todayKey
                    }
                    val nextResolvedAt = when {
                        status == CalibrationMath.STATUS_PENDING -> 0L
                        target != null && target.resolvedAt > 0L && target.status == status -> target.resolvedAt
                        else -> System.currentTimeMillis()
                    }
                    val updated = target?.copy(
                        statement = statement,
                        category = cat,
                        confidencePercent = confPct,
                        checkDateIso = checkIso,
                        status = status,
                        resolutionNote = whyNote.trim(),
                        resolvedDateIso = nextResolvedIso,
                        resolvedAt = nextResolvedAt
                    ) ?: CalibrationForecastEntity(
                        statement = statement,
                        category = cat,
                        confidencePercent = confPct,
                        createdDateIso = todayKey,
                        checkDateIso = checkIso,
                        status = status,
                        resolutionNote = whyNote.trim(),
                        resolvedDateIso = nextResolvedIso,
                        resolvedAt = nextResolvedAt
                    )
                    repository.saveCalibrationForecast(updated)
                    haptics.confirm()
                }
            }
        )
    }

    // Minimal One-Tap Resolve Sheet
    resolveTarget?.let { item ->
        ResolveForecastSheet(
            item = item,
            isRu = isRu,
            onDismiss = { resolveTarget = null },
            onResolve = { outcome, why ->
                resolveTarget = null
                scope.launch {
                    repository.resolveCalibrationForecast(item, outcome, why, todayKey)
                    if (outcome == CalibrationMath.STATUS_HAPPENED) haptics.unlock() else haptics.confirm()
                }
            }
        )
    }

    // Safe Delete Confirmation
    deleteConfirmItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteConfirmItem = null },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Удалить прогноз?" else "Delete Forecast?", color = colors.textPrimary) },
            text = {
                Text(
                    text = item.statement,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toDel = item
                        deleteConfirmItem = null
                        scope.launch { repository.deleteCalibrationForecast(toDel) }
                    }
                ) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmItem = null }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun CalMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
        Text(value, style = NoesisTextStyles.TabularMetric.copy(fontSize = 17.sp), color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun CalibrationBandComparisonList(
    resolved: List<CalibrationForecastEntity>,
    isRu: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val bands = remember(resolved) {
        listOf(
            "50–65%" to resolved.filter { it.confidencePercent in 50..65 },
            "66–80%" to resolved.filter { it.confidencePercent in 66..80 },
            "81–99%" to resolved.filter { it.confidencePercent in 81..99 }
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        bands.forEach { (label, items) ->
            val count = items.size
            val statedAvg = if (count > 0) items.map { it.confidencePercent }.average().roundToInt() else 0
            val hitPct = if (count > 0) {
                (items.count { it.status == CalibrationMath.STATUS_HAPPENED } * 100f / count).roundToInt()
            } else 0
            val diff = kotlin.math.abs(statedAvg - hitPct)
            val actualColor = if (count == 0) colors.textTertiary else if (diff <= 12) colors.accentChess else colors.warning

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = NoesisTextStyles.TabularMetric,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (count == 0) (if (isRu) "Нет данных" else "No calls")
                        else if (isRu) "$count прогн. · Ожидал $statedAvg% · На деле $hitPct%"
                        else "$count calls · Stated $statedAvg% · Hits $hitPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (count == 0) colors.textTertiary else actualColor,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (count > 0) {
                    // Stated bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.surface3)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((statedAvg / 100f).coerceIn(0.04f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.accentStrategy.copy(alpha = 0.55f))
                        )
                    }
                    // Actual hits bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.surface3)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((hitPct / 100f).coerceIn(0.02f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(actualColor)
                        )
                    }
                }
            }
        }
    }
}

private fun formatCalibrationHumanDate(dateIso: String, today: LocalDate, isRu: Boolean): String {
    val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return dateIso
    return when (parsed) {
        today -> if (isRu) "Сегодня" else "Today"
        today.plusDays(1) -> if (isRu) "Завтра" else "Tomorrow"
        today.minusDays(1) -> if (isRu) "Вчера" else "Yesterday"
        else -> {
            val loc = if (isRu) Locale("ru") else Locale.ENGLISH
            parsed.format(DateTimeFormatter.ofPattern("d MMM", loc))
        }
    }
}

@Composable
private fun ForecastCard(
    item: CalibrationForecastEntity,
    today: LocalDate,
    isDue: Boolean,
    isRu: Boolean,
    onCardTap: () -> Unit,
    onQuickResolve: ((outcomeStatus: String) -> Unit)?,
    onEditTap: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val statusColor = when (item.status) {
        CalibrationMath.STATUS_HAPPENED -> colors.accentChess
        CalibrationMath.STATUS_DID_NOT_HAPPEN -> colors.danger
        CalibrationMath.STATUS_CANCELED -> colors.textTertiary
        else -> if (isDue) colors.accentFocus else colors.accentStrategy
    }
    val dateHint = remember(item.resolvedDateIso, item.checkDateIso, today, isRu) {
        val raw = if (item.status == CalibrationMath.STATUS_PENDING) item.checkDateIso
        else item.resolvedDateIso.ifBlank { item.checkDateIso }
        formatCalibrationHumanDate(raw, today, isRu)
    }
    val statusText = when (item.status) {
        CalibrationMath.STATUS_HAPPENED -> if (isRu) "Сбылось · $dateHint" else "Yes · $dateHint"
        CalibrationMath.STATUS_DID_NOT_HAPPEN -> if (isRu) "Не сбылось · $dateHint" else "Missed · $dateHint"
        CalibrationMath.STATUS_CANCELED -> if (isRu) "Отменено · $dateHint" else "Void · $dateHint"
        else -> if (isDue) (if (isRu) "Сегодня" else "Due") else dateHint
    }

    NoesisCard(
        containerColor = if (isDue) colors.accentFocus.copy(alpha = if (colors.isDark) 0.12f else 0.07f) else colors.surface1,
        borderColor = if (isDue) colors.accentFocus.copy(alpha = 0.50f) else colors.borderSubtle,
        contentPadding = PaddingValues(14.dp),
        onClick = onCardTap
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${item.confidencePercent}%",
                        style = NoesisTextStyles.TabularMetric,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = CalibrationMath.categoryLabel(item.category, isRu),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onEditTap, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(15.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = item.statement,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Medium,
            lineHeight = 20.sp
        )
        if (item.resolutionNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.resolutionNote,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        if (isDue && onQuickResolve != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentChess.copy(alpha = 0.18f))
                        .border(1.dp, colors.accentChess.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { onQuickResolve(CalibrationMath.STATUS_HAPPENED) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentChess, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isRu) "Сбылось" else "Yes",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentChess,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.danger.copy(alpha = 0.15f))
                        .border(1.dp, colors.danger.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .clickable { onQuickResolve(CalibrationMath.STATUS_DID_NOT_HAPPEN) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isRu) "Не сбылось" else "Missed",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForecastEditorSheet(
    initial: CalibrationForecastEntity?,
    today: LocalDate,
    isRu: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (statement: String, category: String, confidence: Int, checkIso: String, status: String, whyNote: String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val statementFocus = remember { FocusRequester() }
    val isEditing = initial != null
    LaunchedEffect(initial?.id) {
        if (initial == null) {
            kotlinx.coroutines.delay(60L)
            runCatching { statementFocus.requestFocus() }
        }
    }
    val initialOffsetDays = remember(initial, today) {
        if (initial == null || initial.checkDateIso.isBlank()) {
            3
        } else {
            runCatching {
                ChronoUnit.DAYS.between(today, LocalDate.parse(initial.checkDateIso)).toInt().coerceIn(-365, 365)
            }.getOrDefault(3)
        }
    }

    var statement by remember(initial) { mutableStateOf(initial?.statement ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: CalibrationMath.CAT_PEOPLE) }
    var confidence by remember(initial) { mutableIntStateOf(initial?.confidencePercent?.coerceIn(50, 99) ?: 70) }
    var offsetDays by remember(initial) { mutableIntStateOf(initialOffsetDays) }
    var status by remember(initial) { mutableStateOf(initial?.status ?: CalibrationMath.STATUS_PENDING) }
    var whyNote by remember(initial) { mutableStateOf(initial?.resolutionNote ?: "") }

    val targetDate = today.plusDays(offsetDays.toLong())
    val formattedTarget = remember(targetDate, isRu) {
        val loc = if (isRu) Locale("ru") else Locale.ENGLISH
        targetDate.format(DateTimeFormatter.ofPattern("d MMM", loc))
    }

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
                    text = if (isEditing) (if (isRu) "Редактировать прогноз" else "Edit Forecast") else (if (isRu) "Новый прогноз" else "New Forecast"),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = { haptics.tick(); onDelete() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(20.dp))
                    }
                }
            }

            NoesisFormField(
                value = statement,
                onValueChange = { statement = it },
                focusRequester = statementFocus,
                label = if (isRu) "Что должно произойти?" else "What will happen?",
                placeholder = if (isRu) "Например: А. перенесёт встречу до пятницы" else "e.g. Client will move the meeting before Friday",
                accent = colors.accentStrategy,
                minLines = 2,
                maxLines = 4
            )

            // Single horizontal row of categories
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    CalibrationMath.CAT_PEOPLE,
                    CalibrationMath.CAT_DEALS,
                    CalibrationMath.CAT_EVENTS,
                    CalibrationMath.CAT_SELF
                ).forEach { cat ->
                    val sel = category == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                            .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(999.dp))
                            .clickable { haptics.tick(); category = cat }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = CalibrationMath.categoryLabel(cat, isRu),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) colors.accentStrategy else colors.textSecondary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Clean Confidence Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRu) "Уверенность" else "Confidence",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "$confidence%",
                        style = NoesisTextStyles.TabularMetric.copy(fontSize = 24.sp),
                        color = colors.accentStrategy,
                        fontWeight = FontWeight.Bold
                    )
                }
                NoesisFluidSlider(
                    value = confidence.toFloat(),
                    onValueChange = { raw ->
                        confidence = raw.roundToInt().coerceIn(50, 99)
                    },
                    valueRange = 50f..99f,
                    activeTrackColor = colors.accentStrategy,
                    inactiveTrackColor = colors.surface3,
                    thumbColor = colors.accentStrategy,
                    hapticStep = 1f
                )
            }

            // Compact Date Row: 1-tap Presets + Stepper
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRu) "Проверить" else "Check on",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors.surface2)
                                .clickable {
                                    val minOffset = if (isEditing) -365 else 0
                                    offsetDays = (offsetDays - 1).coerceAtLeast(minOffset)
                                },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp)) }
                        Text(
                            text = formattedTarget,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors.surface2)
                                .clickable { offsetDays = (offsetDays + 1).coerceAtMost(365) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp)) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = if (isRu) {
                        listOf(1 to "Завтра", 3 to "+3д", 7 to "Нед.", 30 to "Мес.")
                    } else {
                        listOf(1 to "Tomorrow", 3 to "+3d", 7 to "1w", 30 to "1m")
                    }
                    presets.forEach { (days, lbl) ->
                        val sel = offsetDays == days
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) colors.accentFocus.copy(alpha = 0.2f) else colors.surface2)
                                .clickable { offsetDays = days }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) colors.accentFocus else colors.textSecondary,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statuses = listOf(
                        Triple(CalibrationMath.STATUS_PENDING, if (isRu) "Ждёт" else "Active", colors.accentStrategy),
                        Triple(CalibrationMath.STATUS_HAPPENED, if (isRu) "Сбылось" else "Yes", colors.accentChess),
                        Triple(CalibrationMath.STATUS_DID_NOT_HAPPEN, if (isRu) "Нет" else "No", colors.danger),
                        Triple(CalibrationMath.STATUS_CANCELED, if (isRu) "Отм." else "Void", colors.textSecondary)
                    )
                    statuses.forEach { (st, lbl, accent) ->
                        val sel = status == st
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) accent.copy(alpha = 0.2f) else colors.surface2)
                                .border(1.dp, if (sel) accent else colors.borderSubtle, RoundedCornerShape(10.dp))
                                .clickable { status = st }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) accent else colors.textSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
                NoesisFormField(
                    value = whyNote,
                    onValueChange = { whyNote = it },
                    label = if (isRu) "Комментарий" else "Note",
                    placeholder = if (isRu) "Заметки или причина..." else "Notes or reasoning...",
                    accent = colors.accentStrategy,
                    minLines = 2,
                    maxLines = 4
                )
            }

            NoesisPrimaryButton(
                text = if (isRu) "Сохранить" else "Save",
                icon = Icons.Rounded.Check,
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                enabled = statement.trim().length >= 3,
                onClick = { haptics.confirm(); onSave(statement.trim(), category, confidence, targetDate.toString(), status, whyNote) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResolveForecastSheet(
    item: CalibrationForecastEntity,
    isRu: Boolean,
    onDismiss: () -> Unit,
    onResolve: (outcomeStatus: String, whyNote: String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var whyNote by remember(item.id) { mutableStateOf(item.resolutionNote) }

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
                    text = if (isRu) "Итог прогноза" else "Resolve Forecast",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.accentStrategy.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${item.confidencePercent}%",
                        style = NoesisTextStyles.TabularMetric,
                        color = colors.accentStrategy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = item.statement,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp),
                color = colors.textPrimary,
                lineHeight = 23.sp
            )

            NoesisFormField(
                value = whyNote,
                onValueChange = { whyNote = it },
                label = if (isRu) "Почему так вышло (необязательно)" else "Why it turned out this way (optional)",
                placeholder = if (isRu) "Короткий разбор ошибки или попадания..." else "Short reflection on what moved the outcome...",
                accent = colors.accentStrategy,
                minLines = 2,
                maxLines = 4
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoesisPrimaryButton(
                    text = if (isRu) "Сбылось" else "Happened",
                    icon = Icons.Rounded.Check,
                    containerColor = colors.accentChess,
                    contentColor = Color.White,
                    onClick = { onResolve(CalibrationMath.STATUS_HAPPENED, whyNote) },
                    modifier = Modifier.weight(1f)
                )
                NoesisPrimaryButton(
                    text = if (isRu) "Не сбылось" else "Missed",
                    icon = Icons.Rounded.Close,
                    containerColor = colors.danger,
                    contentColor = Color.White,
                    onClick = { onResolve(CalibrationMath.STATUS_DID_NOT_HAPPEN, whyNote) },
                    modifier = Modifier.weight(1f)
                )
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = { onResolve(CalibrationMath.STATUS_CANCELED, whyNote) }) {
                    Text(
                        text = if (isRu) "Отменить прогноз (условия изменились)" else "Void forecast (conditions changed)",
                        color = colors.textTertiary
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
