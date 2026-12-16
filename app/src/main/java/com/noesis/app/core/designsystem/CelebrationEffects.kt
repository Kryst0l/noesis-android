package com.noesis.app.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noesis.app.data.local.ActivityLogEntity
import com.noesis.app.data.local.DayItemRecordEntity
import com.noesis.app.data.local.PlannerGoalEntity
import com.noesis.app.gatekeeper.DailyScreenTimePayload
import com.noesis.app.gatekeeper.GatekeeperPermissions
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Computes rolling 30-day total focus minutes (today minus 29 days .. today)
 * so the streak flame NEVER resets abruptly on the 1st of a new month.
 */
fun computeRolling30dMinutes(logs: List<ActivityLogEntity>, today: LocalDate): Int {
    val startIso = today.minusDays(29).toString()
    val endIso = today.toString()
    return logs.asSequence()
        .filter { it.dateIso in startIso..endIso }
        .sumOf { it.durationMinutes }
}

private data class FlameVisualStyle(
    val tier: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color
)

private fun flameStyleFor(
    streakDays: Int,
    rolling30dMinutes: Int,
    litToday: Boolean,
    colors: NoesisExtendedColors
): FlameVisualStyle {
    return when {
        streakDays >= 20 || rolling30dMinutes >= 900 -> FlameVisualStyle(
            tier = 3, // Blue-Violet Plasma Fire
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF818CF8),
            glowColor = Color(0xFF38BDF8)
        )
        streakDays >= 7 || rolling30dMinutes >= 300 -> FlameVisualStyle(
            tier = 2, // Blazing Orange-Crimson
            primaryColor = Color(0xFFFF5E1A),
            secondaryColor = Color(0xFFFF2D55),
            glowColor = Color(0xFFFF5E1A)
        )
        litToday || streakDays >= 1 || rolling30dMinutes > 0 -> FlameVisualStyle(
            tier = 1, // Warm Amber Ember
            primaryColor = Color(0xFFF59E0B),
            secondaryColor = Color(0xFFFBBF24),
            glowColor = Color(0xFFF59E0B)
        )
        else -> FlameVisualStyle(
            tier = 0, // Unlit
            primaryColor = colors.textTertiary,
            secondaryColor = colors.textTertiary,
            glowColor = Color.Transparent
        )
    }
}

/**
 * Evolving 4-tier Flame Streak badge driven by streakDays + rolling 30-day focus minutes.
 * Never resets sharply on the 1st of a month. Tapping opens the interactive Activity Calendar.
 */
@Composable
fun StreakFlameBadge(
    streakDays: Int,
    rolling30dMinutes: Int,
    litToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val style = flameStyleFor(streakDays, rolling30dMinutes, litToday, colors)

    val pulseAlpha = if (!reducedMotion && style.tier >= 2) {
        val transition = rememberInfiniteTransition(label = "flame_pulse")
        transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flame_glow_alpha"
        ).value
    } else if (style.tier >= 1) {
        0.16f
    } else {
        0f
    }

    val shape = if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || colors.cardStyle == CardVisualStyle.SOFT_ELEVATED) {
        RoundedCornerShape(999.dp)
    } else {
        RoundedCornerShape(12.dp)
    }

    val borderBrush = if (style.tier >= 2) {
        Brush.linearGradient(listOf(style.primaryColor.copy(alpha = 0.78f), style.secondaryColor.copy(alpha = 0.55f)))
    } else if (style.tier == 1) {
        Brush.linearGradient(listOf(style.primaryColor.copy(alpha = 0.45f), style.primaryColor.copy(alpha = 0.25f)))
    } else {
        Brush.linearGradient(listOf(colors.borderSubtle, colors.borderSubtle))
    }

    val bgBrush = if (style.tier >= 1) {
        Brush.linearGradient(
            listOf(
                style.primaryColor.copy(alpha = pulseAlpha),
                style.secondaryColor.copy(alpha = pulseAlpha * 0.55f)
            )
        )
    } else {
        Brush.linearGradient(listOf(colors.surface1, colors.surface1))
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center
        ) {
            if (style.tier >= 2) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glowR = size.minDimension * 0.65f
                    if (glowR <= 1f) return@Canvas
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(style.glowColor.copy(alpha = 0.45f), Color.Transparent)
                        ),
                        radius = glowR
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Календарь серии",
                tint = style.primaryColor,
                modifier = Modifier.size(if (style.tier >= 2) 20.dp else 18.dp)
            )
            if (style.tier >= 2) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (style.tier == 3) Color(0xFFE0F2FE) else Color(0xFFFFF3C4),
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = streakDays.toString(),
            style = NoesisTextStyles.TabularMetric,
            color = if (style.tier >= 1) colors.textPrimary else colors.textSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class CalendarRoutineRow(
    val itemKey: String,
    val title: String,
    val completed: Boolean,
    val activeGoal: PlannerGoalEntity?
)

/**
 * Redesigned spacious Activity Calendar Dialog:
 * - Clean squircle grid with study intensity + routine/daily indicator dots
 * - Rolling 30-day minutes stat + streak tier badge
 * - Per-day permanent breakdown (survives goal/routine deletion!):
 *   1) Занятия (focus & verified logs with notes)
 *   2) Дела за день (completed daily tasks only; unfinished carry over)
 *   3) Рутина (done ✓ & missed ✕ — interactive for today & yesterday!)
 */
@Composable
fun StreakCalendarDialog(
    logs: List<ActivityLogEntity>,
    dayRecords: List<DayItemRecordEntity>,
    activeRoutines: List<PlannerGoalEntity>,
    routineDefaultChecked: Boolean,
    onToggleRoutineForDate: (PlannerGoalEntity, String, Boolean) -> Unit,
    streakDays: Int,
    totalActiveDays: Int,
    rolling30dMinutes: Int,
    today: LocalDate,
    isRussian: Boolean,
    showScreenTimeInCalendar: Boolean = false,
    onDismiss: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val flameStyle = flameStyleFor(streakDays, rolling30dMinutes, true, colors)

    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    var showStatsView by remember { mutableStateOf(false) }

    val entriesByDate = remember(logs) { logs.groupBy { it.dateIso } }
    val minutesByDate = remember(entriesByDate) {
        entriesByDate.mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
    }
    val recordsByDate = remember(dayRecords) { dayRecords.groupBy { it.dateIso } }

    val monthTitle = remember(displayedMonth, isRussian) {
        val locale = if (isRussian) Locale("ru") else Locale.ENGLISH
        val fmt = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
        displayedMonth.atDay(1).format(fmt).replaceFirstChar { it.titlecase(locale) }
    }

    val weekdays = if (isRussian) {
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    } else {
        listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    }

    val todayKey = today.toString()
    val yesterdayKey = today.minusDays(1).toString()
    val selectedKey = selectedDate.toString()
    val selectedEntries = entriesByDate[selectedKey].orEmpty()
    val selectedMinutes = minutesByDate[selectedKey] ?: 0
    val selectedDayRecords = recordsByDate[selectedKey].orEmpty()
    val selectedCompletedDailies = remember(selectedDayRecords) {
        selectedDayRecords.filter { it.kind == "DAILY" && it.completed }
    }
    val selectedScreenTimeRecord = remember(selectedDayRecords) {
        selectedDayRecords.firstOrNull { it.kind == "SCREEN_TIME" }
    }
    val selectedScreenTimeNote = selectedScreenTimeRecord?.titleSnapshot.orEmpty()
    val selectedScreenTimePayload = remember(selectedScreenTimeRecord) {
        GatekeeperPermissions.decodeScreenTimePayload(selectedScreenTimeRecord?.detailsSnapshot.orEmpty())
    }
    val selectedFieldOps = remember(selectedDayRecords) {
        selectedDayRecords.filter { it.kind == "FIELD_OP" && it.completed }
    }
    val selectedFacesCount = remember(selectedDayRecords) {
        selectedDayRecords.firstOrNull { it.kind == "PRACTICE_FACES" }?.titleSnapshot?.toIntOrNull() ?: 0
    }
    val selectedChessMinutes = remember(selectedDayRecords) {
        selectedDayRecords.firstOrNull { it.kind == "PRACTICE_CHESS" }?.titleSnapshot?.toIntOrNull() ?: 0
    }
    val selectedRestMinutes = remember(selectedDayRecords) {
        selectedDayRecords.firstOrNull { it.kind == "FOCUS_REST" }?.titleSnapshot?.toIntOrNull() ?: 0
    }
    val selectedTotalWithRest = selectedMinutes + selectedRestMinutes

    // Merge stored historical routine snapshots with any currently active routines for today/yesterday
    val selectedRoutineRows = remember(selectedDayRecords, activeRoutines, selectedKey, routineDefaultChecked) {
        val storedRoutines = selectedDayRecords.filter { it.kind == "ROUTINE" }
        val byKey = storedRoutines.associateBy { it.itemKey }.toMutableMap()
        val result = mutableListOf<CalendarRoutineRow>()
        val isRecent = selectedKey == todayKey || selectedKey == yesterdayKey

        // Active routines first (if recent or already has a snapshot on that day)
        activeRoutines.forEach { habit ->
            val key = "routine_${habit.id}"
            val stored = byKey.remove(key)
            val existedThen = habit.createdDateIso.isBlank() || habit.createdDateIso <= selectedKey
            if (stored != null) {
                result.add(CalendarRoutineRow(key, stored.titleSnapshot, stored.completed, habit))
            } else if (isRecent && existedThen) {
                val defaultDone = (habit.completedDateIso == selectedKey) || routineDefaultChecked
                result.add(CalendarRoutineRow(key, habit.title, defaultDone, habit))
            }
        }
        // Historical snapshots of deleted routines (never lost!)
        byKey.values.forEach { archived ->
            result.add(CalendarRoutineRow(archived.itemKey, archived.titleSnapshot, archived.completed, null))
        }
        result
    }

    val selectedDateLabel = remember(selectedDate, isRussian) {
        val locale = if (isRussian) Locale("ru") else Locale.ENGLISH
        selectedDate.format(DateTimeFormatter.ofPattern("d MMMM", locale))
    }
    val canEditSelectedRoutines = selectedKey == todayKey || selectedKey == yesterdayKey

    val allTimeFocusMinutes = remember(logs) { logs.sumOf { it.durationMinutes } }
    val totalSessionsCount = logs.size
    val completedDailiesTotal = remember(dayRecords) { dayRecords.count { it.kind == "DAILY" && it.completed } }
    val routineAdherencePct = remember(dayRecords) {
        val routines = dayRecords.filter { it.kind == "ROUTINE" }
        if (routines.isEmpty()) null else (routines.count { it.completed } * 100 / routines.size)
    }
    val totalFacesTotal = remember(dayRecords) {
        dayRecords.filter { it.kind == "PRACTICE_FACES" }.sumOf { it.titleSnapshot.toIntOrNull() ?: 0 }
    }
    val totalChessTotal = remember(dayRecords) {
        dayRecords.filter { it.kind == "PRACTICE_CHESS" }.sumOf { it.titleSnapshot.toIntOrNull() ?: 0 }
    }
    val totalFieldOpsTotal = remember(dayRecords) { dayRecords.count { it.kind == "FIELD_OP" && it.completed } }
    val last14Days = remember(minutesByDate, today) {
        (13 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            d to (minutesByDate[d.toString()] ?: 0)
        }
    }
    val currentMonthPrefix = remember(today) {
        "%04d-%02d-".format(today.year, today.monthValue)
    }
    val monthScreenTimeAgg = remember(dayRecords, currentMonthPrefix) {
        aggregateScreenTimeRecords(dayRecords, monthPrefix = currentMonthPrefix)
    }
    val allTimeScreenTimeAgg = remember(dayRecords) {
        aggregateScreenTimeRecords(dayRecords, monthPrefix = null)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.borderStrong)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = flameStyle.primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRussian) "Календарь" else "Calendar",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.surface2)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Compact Top Summary + Statistics Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surface2)
                                .border(1.dp, flameStyle.primaryColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = flameStyle.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isRussian) "$streakDays дн." else "${streakDays}d",
                                style = NoesisTextStyles.TabularMetric,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "·",
                                color = colors.textTertiary
                            )
                            Text(
                                text = if (isRussian) "30д: ${formatMinutesCompact(rolling30dMinutes, true)}"
                                else "30d: ${formatMinutesCompact(rolling30dMinutes, false)}",
                                style = NoesisTextStyles.TabularMetric,
                                color = colors.accentChess,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (showStatsView) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                                .border(
                                    1.dp,
                                    if (showStatsView) colors.accentStrategy else colors.borderSubtle,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { haptics.tick(); showStatsView = !showStatsView }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (showStatsView) Icons.Rounded.CalendarMonth else Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = if (showStatsView) colors.accentStrategy else colors.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (showStatsView) {
                                    if (isRussian) "Календарь" else "Calendar"
                                } else {
                                    if (isRussian) "Статистика" else "Stats"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showStatsView) colors.accentStrategy else colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (showStatsView) {
                        CalendarStatisticsDashboard(
                            streakDays = streakDays,
                            totalActiveDays = totalActiveDays,
                            allTimeFocusMinutes = allTimeFocusMinutes,
                            rolling30dMinutes = rolling30dMinutes,
                            last14Days = last14Days,
                            totalSessions = totalSessionsCount,
                            completedDailies = completedDailiesTotal,
                            routineAdherencePct = routineAdherencePct,
                            totalFaces = totalFacesTotal,
                            totalChessMinutes = totalChessTotal,
                            totalFieldOps = totalFieldOpsTotal,
                            showScreenTime = showScreenTimeInCalendar,
                            monthScreenTime = monthScreenTimeAgg,
                            allTimeScreenTime = allTimeScreenTimeAgg,
                            isRussian = isRussian
                        )
                    } else {
                    // Month switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { haptics.tick(); displayedMonth = displayedMonth.minusMonths(1) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.surface2)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = colors.textPrimary)
                        }
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = { haptics.tick(); displayedMonth = displayedMonth.plusMonths(1) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.surface2)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textPrimary)
                        }
                    }

                    // Weekday row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        weekdays.forEach { wd ->
                            Text(
                                text = wd,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 7-column squircle calendar grid
                    val firstDayOffset = displayedMonth.atDay(1).dayOfWeek.value - 1
                    val daysInMonth = displayedMonth.lengthOfMonth()
                    val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (rowStart in 0 until totalCells step 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = rowStart + col
                                    val dayNum = cellIndex - firstDayOffset + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = displayedMonth.atDay(dayNum)
                                        val key = date.toString()
                                        val mins = minutesByDate[key] ?: 0
                                        val recs = recordsByDate[key].orEmpty()
                                        val routineRecs = recs.filter { it.kind == "ROUTINE" }
                                        val hasMissedRoutine = routineRecs.any { !it.completed }
                                        val hasAllRoutinesDone = routineRecs.isNotEmpty() && !hasMissedRoutine
                                        val hasDailyDone = recs.any { it.kind == "DAILY" && it.completed }
                                        val hasFieldOp = recs.any { it.kind == "FIELD_OP" && it.completed }
                                        val isToday = date == today
                                        val isSelected = date == selectedDate

                                        val cellBg = when {
                                            mins >= 60 -> colors.accentChess
                                            mins >= 30 -> colors.accentChess.copy(alpha = 0.50f)
                                            mins > 0 -> colors.accentChess.copy(alpha = 0.24f)
                                            else -> colors.surface2
                                        }
                                        val textColor = when {
                                            mins >= 60 -> if (colors.isDark) Color(0xFF04130E) else Color.White
                                            mins > 0 || isToday || isSelected -> colors.textPrimary
                                            else -> colors.textTertiary
                                        }
                                        val borderCol = when {
                                            isSelected -> colors.accentStrategy
                                            isToday -> colors.borderStrong
                                            else -> Color.Transparent
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(cellBg)
                                                .border(
                                                    width = if (isSelected) 1.8.dp else 1.dp,
                                                    color = borderCol,
                                                    shape = RoundedCornerShape(11.dp)
                                                )
                                                .clickable {
                                                    haptics.tick()
                                                    selectedDate = date
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                fontSize = 13.sp,
                                                fontWeight = if (mins >= 60 || isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = textColor,
                                                modifier = Modifier.padding(bottom = if (routineRecs.isNotEmpty() || hasDailyDone || hasFieldOp) 4.dp else 0.dp)
                                            )
                                            if (routineRecs.isNotEmpty() || hasDailyDone || hasFieldOp) {
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(bottom = 4.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (hasMissedRoutine) {
                                                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(colors.danger))
                                                    } else if (hasAllRoutinesDone) {
                                                        Box(
                                                            Modifier.size(4.5.dp).clip(CircleShape).background(
                                                                if (mins >= 60) Color.White else colors.accentChess
                                                            )
                                                        )
                                                    }
                                                    if (hasDailyDone) {
                                                        Box(
                                                            Modifier.size(4.5.dp).clip(CircleShape).background(
                                                                if (mins >= 60) Color.White.copy(alpha = 0.85f) else colors.accentStrategy
                                                            )
                                                        )
                                                    }
                                                    if (hasFieldOp) {
                                                        Box(
                                                            Modifier
                                                                .size(5.dp)
                                                                .graphicsLayer { rotationZ = 45f }
                                                                .background(
                                                                    if (mins >= 60) Color(0xFFF3E8FF) else colors.accentMemory
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).height(42.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Per-Day Full Breakdown Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = selectedDateLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (selectedRestMinutes > 0 && selectedTotalWithRest > selectedMinutes) {
                                    Text(
                                        text = if (isRussian) {
                                            "с отдыхом ${formatMinutesCompact(selectedTotalWithRest, true)}"
                                        } else {
                                            "${formatMinutesCompact(selectedTotalWithRest, false)} incl. breaks"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = colors.textTertiary
                                    )
                                }
                            }
                            if (selectedMinutes > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.accentChess.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = formatMinutesCompact(selectedMinutes, isRussian),
                                        style = NoesisTextStyles.TabularMetric,
                                        color = colors.accentChess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        val hasVisibleScreenTime = showScreenTimeInCalendar &&
                            (selectedScreenTimePayload != null || selectedScreenTimeNote.isNotBlank())
                        val hasAnything = selectedEntries.isNotEmpty() ||
                            selectedCompletedDailies.isNotEmpty() ||
                            selectedRoutineRows.isNotEmpty() ||
                            selectedFieldOps.isNotEmpty() ||
                            selectedFacesCount > 0 ||
                            selectedChessMinutes > 0 ||
                            selectedRestMinutes > 0 ||
                            hasVisibleScreenTime

                        if (!hasAnything) {
                            Text(
                                text = if (isRussian) "Нет записей" else "No records",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        } else {
                            var renderedBefore = false

                            // 1. Focus Timer & Sessions (FIRST)
                            if (selectedEntries.isNotEmpty()) {
                                renderedBefore = true
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isRussian) "Фокус-таймер и занятия" else "Focus Timer & Sessions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentChess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    selectedEntries.forEach { entry ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surface1)
                                                .padding(horizontal = 11.dp, vertical = 9.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = entry.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.textPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (entry.verifiedByAi) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .background(colors.accentStrategy.copy(alpha = 0.16f))
                                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                                        ) {
                                                            Text(
                                                                text = if (isRussian) "ИИ" else "AI",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                                color = colors.accentStrategy,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(colors.accentChess.copy(alpha = 0.14f))
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = formatMinutesCompact(entry.durationMinutes, isRussian),
                                                        style = NoesisTextStyles.TabularMetric,
                                                        color = colors.accentChess,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            if (entry.notes.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = entry.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Routines (SECOND — done ✓ & missed ✕, interactive for today/yesterday)
                            if (selectedRoutineRows.isNotEmpty()) {
                                if (renderedBefore) HorizontalDivider(color = colors.borderSubtle)
                                renderedBefore = true
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isRussian) "Рутина" else "Routine",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    selectedRoutineRows.forEach { r ->
                                        val canTap = canEditSelectedRoutines && r.activeGoal != null
                                        val statusColor = if (r.completed) colors.accentChess else colors.danger
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (canTap) colors.surface1 else Color.Transparent)
                                                .then(
                                                    if (canTap) {
                                                        Modifier.clickable {
                                                            haptics.confirm()
                                                            onToggleRoutineForDate(r.activeGoal!!, selectedKey, !r.completed)
                                                        }
                                                    } else Modifier
                                                )
                                                .padding(horizontal = if (canTap) 10.dp else 2.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = r.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (r.completed) colors.textPrimary else colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(statusColor.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (r.completed) Icons.Rounded.Check else Icons.Rounded.Close,
                                                    contentDescription = null,
                                                    tint = statusColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Compact Practice Breakdown (Faces count, Chess minutes & Field Ops)
                            if (selectedFacesCount > 0 || selectedChessMinutes > 0 || selectedFieldOps.isNotEmpty()) {
                                if (renderedBefore) HorizontalDivider(color = colors.borderSubtle)
                                renderedBefore = true
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (isRussian) "Тренировки и Полевые миссии" else "Training & Field Ops",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentMemory,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selectedFacesCount > 0) {
                                            CalendarPracticeChip(
                                                text = if (isRussian) "Лица: $selectedFacesCount" else "Faces: $selectedFacesCount",
                                                accent = colors.accentEq
                                            )
                                        }
                                        if (selectedChessMinutes > 0) {
                                            CalendarPracticeChip(
                                                text = if (isRussian) "Шахматы: ${formatMinutesCompact(selectedChessMinutes, true)}" else "Chess: ${formatMinutesCompact(selectedChessMinutes, false)}",
                                                accent = colors.accentChess
                                            )
                                        }
                                        if (selectedFieldOps.isNotEmpty()) {
                                            CalendarPracticeChip(
                                                text = if (isRussian) "Миссий: ${selectedFieldOps.size}" else "Ops: ${selectedFieldOps.size}",
                                                accent = colors.accentMemory
                                            )
                                        }
                                    }
                                    selectedFieldOps.forEach { op ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surface1)
                                                .padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .graphicsLayer { rotationZ = 45f }
                                                        .background(colors.accentMemory)
                                                )
                                                Text(
                                                    text = op.titleSnapshot,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (op.detailsSnapshot.isNotBlank()) {
                                                Text(
                                                    text = op.detailsSnapshot,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. Completed Daily Tasks (permanent snapshots)
                            if (selectedCompletedDailies.isNotEmpty()) {
                                if (renderedBefore) HorizontalDivider(color = colors.borderSubtle)
                                renderedBefore = true
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isRussian) "Дела за день" else "Completed Tasks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    selectedCompletedDailies.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accentChess.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = colors.accentChess,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(9.dp))
                                            Text(
                                                text = item.titleSnapshot,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // 5. Optional Daily Screen-Time Breakdown (VERY BOTTOM — opt-in via Settings)
                            if (hasVisibleScreenTime) {
                                if (renderedBefore) HorizontalDivider(color = colors.borderSubtle)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surface1.copy(alpha = 0.78f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isRussian) "Экранное время" else "Screen Time",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (selectedScreenTimePayload != null && selectedScreenTimePayload.totalPhoneMinutes > 0) {
                                            Text(
                                                text = (if (isRussian) "Телефон: " else "Phone: ") +
                                                    formatMinutesCompact(selectedScreenTimePayload.totalPhoneMinutes, isRussian),
                                                style = NoesisTextStyles.TabularMetric.copy(fontSize = 11.sp),
                                                color = colors.textTertiary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    if (selectedScreenTimePayload != null && selectedScreenTimePayload.apps.isNotEmpty()) {
                                        val trackedSum = selectedScreenTimePayload.apps.sumOf { it.minutes }
                                        val denom = maxOf(
                                            selectedScreenTimePayload.totalPhoneMinutes,
                                            selectedScreenTimePayload.apps.maxOf { it.minutes }
                                        ).coerceAtLeast(1)
                                        selectedScreenTimePayload.apps.forEach { app ->
                                            val frac = (app.minutes.toFloat() / denom.toFloat()).coerceIn(0.06f, 1f)
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = app.name,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.textSecondary,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = formatMinutesCompact(app.minutes, isRussian),
                                                        style = NoesisTextStyles.TabularMetric.copy(fontSize = 12.sp),
                                                        color = colors.textSecondary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.5.dp)
                                                        .clip(RoundedCornerShape(99.dp))
                                                        .background(colors.surface2)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(frac)
                                                            .fillMaxHeight()
                                                            .clip(RoundedCornerShape(99.dp))
                                                            .background(colors.textTertiary.copy(alpha = 0.60f))
                                                    )
                                                }
                                            }
                                        }
                                        if (selectedScreenTimePayload.apps.size > 1 && trackedSum > 0) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (isRussian) "Всего в выбранных" else "Tracked total",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textTertiary
                                                )
                                                Text(
                                                    text = formatMinutesCompact(trackedSum, isRussian),
                                                    style = NoesisTextStyles.TabularMetric.copy(fontSize = 11.5.sp),
                                                    color = colors.textSecondary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    } else if (selectedScreenTimeNote.isNotBlank()) {
                                        Text(
                                            text = selectedScreenTimeNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun CalendarStatisticsDashboard(
    streakDays: Int,
    totalActiveDays: Int,
    allTimeFocusMinutes: Int,
    rolling30dMinutes: Int,
    last14Days: List<Pair<LocalDate, Int>>,
    totalSessions: Int,
    completedDailies: Int,
    routineAdherencePct: Int?,
    totalFaces: Int,
    totalChessMinutes: Int,
    totalFieldOps: Int,
    showScreenTime: Boolean,
    monthScreenTime: AggregatedScreenTimeSummary,
    allTimeScreenTime: AggregatedScreenTimeSummary,
    isRussian: Boolean
) {
    val colors = NoesisThemeTokens.colors
    val max14Min = remember(last14Days) { (last14Days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30) }
    val sum14Min = remember(last14Days) { last14Days.sumOf { it.second } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalendarStatBox(
                label = if (isRussian) "Активных дней" else "Active Days",
                value = "$totalActiveDays",
                accent = colors.accentStrategy,
                modifier = Modifier.weight(1f)
            )
            CalendarStatBox(
                label = if (isRussian) "Фокус за всё время" else "All-Time Focus",
                value = formatMinutesCompact(allTimeFocusMinutes, isRussian),
                accent = colors.accentChess,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalendarStatBox(
                label = if (isRussian) "Текущая серия" else "Current Streak",
                value = if (isRussian) "$streakDays дн." else "${streakDays}d",
                accent = colors.accentFocus,
                modifier = Modifier.weight(1f)
            )
            CalendarStatBox(
                label = if (isRussian) "За 30 дней" else "Last 30 Days",
                value = formatMinutesCompact(rolling30dMinutes, isRussian),
                accent = colors.accentMemory,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface2)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRussian) "Фокус за 14 дней" else "14-Day Focus",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatMinutesCompact(sum14Min, isRussian),
                    style = NoesisTextStyles.TabularMetric,
                    color = colors.accentChess,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                last14Days.forEachIndexed { idx, (day, mins) ->
                    val isTodayBar = idx == last14Days.lastIndex
                    val frac = if (mins <= 0) 0.04f else (mins.toFloat() / max14Min.toFloat()).coerceIn(0.10f, 1f)
                    val barColor = when {
                        mins <= 0 -> colors.borderSubtle
                        isTodayBar -> colors.accentChess
                        else -> colors.accentChess.copy(alpha = 0.65f)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .background(barColor)
                            )
                        }
                        Text(
                            text = if (idx % 2 == 1 || isTodayBar) day.dayOfMonth.toString() else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (isTodayBar) colors.textPrimary else colors.textTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface2)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isRussian) "Сводка развития" else "Development Summary",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            CalendarSummaryRow(
                label = if (isRussian) "Сессий фокуса" else "Focus sessions",
                value = "$totalSessions",
                accent = colors.accentChess
            )
            CalendarSummaryRow(
                label = if (isRussian) "Выполнено дел на день" else "Daily tasks done",
                value = "$completedDailies",
                accent = colors.accentStrategy
            )
            CalendarSummaryRow(
                label = if (isRussian) "Соблюдение рутины" else "Routine adherence",
                value = routineAdherencePct?.let { "$it%" } ?: "—",
                accent = colors.accentFocus
            )
            CalendarSummaryRow(
                label = if (isRussian) "Разобрано лиц" else "Faces trained",
                value = "$totalFaces",
                accent = colors.accentEq
            )
            CalendarSummaryRow(
                label = if (isRussian) "Шахматы" else "Chess practice",
                value = formatMinutesCompact(totalChessMinutes, isRussian),
                accent = colors.accentChess
            )
            CalendarSummaryRow(
                label = if (isRussian) "Полевых миссий закрыто" else "Field Ops completed",
                value = "$totalFieldOps",
                accent = colors.accentMemory
            )
        }

        // Subtle, quiet Screen Time breakdown at the very bottom of Statistics (opt-in via Settings)
        if (showScreenTime && (allTimeScreenTime.apps.isNotEmpty() || allTimeScreenTime.totalPhoneMinutes > 0)) {
            var showAllTimeRange by remember { mutableStateOf(false) }
            val activeAgg = if (showAllTimeRange) allTimeScreenTime else monthScreenTime

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2.copy(alpha = 0.62f))
                    .border(1.dp, colors.borderSubtle.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRussian) "Экранное время" else "Screen Time",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textTertiary,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.surface1)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(
                            false to (if (isRussian) "Месяц" else "Month"),
                            true to (if (isRussian) "Всё время" else "All time")
                        ).forEach { (allFlag, lbl) ->
                            val sel = showAllTimeRange == allFlag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) colors.surface3 else Color.Transparent)
                                    .clickable { showAllTimeRange = allFlag }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = if (sel) colors.textPrimary else colors.textTertiary,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                if (activeAgg.apps.isEmpty() && activeAgg.totalPhoneMinutes == 0) {
                    Text(
                        text = if (isRussian) "Пока нет записей за период" else "No data for this period yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeAgg.trackedAppsTotalMinutes > 0) {
                            Text(
                                text = (if (isRussian) "Выбранные: " else "Selected: ") +
                                    formatMinutesCompact(activeAgg.trackedAppsTotalMinutes, isRussian),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (activeAgg.totalPhoneMinutes > 0) {
                            Text(
                                text = (if (isRussian) "Телефон: " else "Phone: ") +
                                    formatMinutesCompact(activeAgg.totalPhoneMinutes, isRussian),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }

                    val maxAppMin = (activeAgg.apps.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(1)
                    activeAgg.apps.forEach { app ->
                        val frac = (app.minutes.toFloat() / maxAppMin.toFloat()).coerceIn(0.06f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatMinutesCompact(app.minutes, isRussian),
                                    style = NoesisTextStyles.TabularMetric.copy(fontSize = 11.5.sp),
                                    color = colors.textTertiary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(colors.surface1)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(colors.textTertiary.copy(alpha = 0.55f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class AggregatedAppScreenTime(
    val key: String,
    val name: String,
    val minutes: Int
)

internal data class AggregatedScreenTimeSummary(
    val totalPhoneMinutes: Int,
    val trackedAppsTotalMinutes: Int,
    val apps: List<AggregatedAppScreenTime>
)

internal fun aggregateScreenTimeRecords(
    dayRecords: List<DayItemRecordEntity>,
    monthPrefix: String?
): AggregatedScreenTimeSummary {
    var totalPhone = 0
    val minutesByAppKey = linkedMapOf<String, Int>()
    val displayNameByKey = mutableMapOf<String, String>()

    dayRecords
        .asSequence()
        .filter { it.kind == "SCREEN_TIME" && (monthPrefix == null || it.dateIso.startsWith(monthPrefix)) }
        .forEach { rec ->
            val payload = GatekeeperPermissions.decodeScreenTimePayload(rec.detailsSnapshot) ?: return@forEach
            totalPhone += payload.totalPhoneMinutes.coerceAtLeast(0)
            payload.apps.forEach { app ->
                if (app.minutes > 0) {
                    val key = app.pkg.ifBlank { app.name.lowercase() }
                    minutesByAppKey[key] = (minutesByAppKey[key] ?: 0) + app.minutes
                    displayNameByKey[key] = app.name
                }
            }
        }

    val sortedApps = minutesByAppKey.entries
        .map { (k, mins) -> AggregatedAppScreenTime(k, displayNameByKey[k] ?: k, mins) }
        .sortedByDescending { it.minutes }

    return AggregatedScreenTimeSummary(
        totalPhoneMinutes = totalPhone,
        trackedAppsTotalMinutes = sortedApps.sumOf { it.minutes },
        apps = sortedApps
    )
}

@Composable
private fun CalendarSummaryRow(
    label: String,
    value: String,
    accent: Color
) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface1)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = NoesisTextStyles.TabularMetric,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CalendarPracticeChip(
    text: String,
    accent: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CalendarStatBox(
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
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = NoesisTextStyles.TabularMetric,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary,
            maxLines = 1
        )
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

private data class SparkParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

/**
 * Clean celebratory spark burst + praise toast shown when completing a task or focus session.
 */
@Composable
fun CelebrationBurstOverlay(
    message: String?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (message == null) return
    val colors = NoesisThemeTokens.colors
    val progress = remember(message) { Animatable(0f) }

    val particles = remember(message) {
        val palette = listOf(
            colors.accentStrategy,
            colors.accentChess,
            colors.accentFocus,
            colors.accentEq
        )
        List(36) { i ->
            SparkParticle(
                angleRad = (i * (2.0 * PI / 36.0) + Random.nextDouble(-0.15, 0.15)).toFloat(),
                speed = Random.nextFloat() * 0.65f + 0.35f,
                radius = Random.nextFloat() * 5.5f + 3f,
                color = palette[i % palette.size]
            )
        }
    }

    LaunchedEffect(message) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(1200, easing = FastOutSlowInEasing))
        delay(800L)
        onFinished()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val maxDist = minOf(size.width, size.height) * 0.44f
            val alpha = (1f - t).coerceIn(0f, 1f)

            drawCircle(
                color = colors.accentStrategy.copy(alpha = alpha * 0.4f),
                radius = maxDist * t * 0.85f,
                center = Offset(cx, cy),
                style = Stroke(width = (5.dp.toPx() * (1f - t * 0.7f)).coerceAtLeast(1f))
            )

            particles.forEach { p ->
                val dist = maxDist * p.speed * t
                val gravity = t * t * 85f
                val px = cx + cos(p.angleRad) * dist
                val py = cy + sin(p.angleRad) * dist + gravity
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - t * 0.4f),
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface1)
                .border(1.5.dp, colors.accentChess.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}
