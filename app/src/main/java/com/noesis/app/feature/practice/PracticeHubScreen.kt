package com.noesis.app.feature.practice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.feature.calibration.CalibrationMath
import kotlin.math.roundToInt

/**
 * Clean dedicated bottom-bar Practice Bento Hub hosting:
 * - Real Human Faces Trainer (when not pinned directly to bottom bar)
 * - Field Ops (Real-World Missions + Calendar Log)
 * - Argumentation & Frame Control (direct 1-tap launch pills into X-Ray / Sparring / Steelman)
 * - Forecast Calibration (optional Brier Score add-on)
 */
@Composable
fun PracticeHubScreen(
    repository: CognitiveRepository,
    onOpenTools: () -> Unit,
    onOpenFaces: () -> Unit,
    onOpenFieldOps: () -> Unit,
    onOpenArgumentation: (initialMode: Int) -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val fieldMissions by repository.observeFieldMissions().collectAsState(initial = emptyList())
    val fieldLogs by repository.observeFieldMissionLogs().collectAsState(initial = emptyList())
    val forecasts by repository.observeCalibrationForecasts().collectAsState(initial = emptyList())
    val shortcuts by repository.observeGeminiShortcuts().collectAsState(initial = emptyList())
    val quickItems by repository.observeQuickLaunchItems().collectAsState(initial = emptyList())

    val todayKey = settings.todayDate().toString()
    val activeMission = remember(fieldMissions) { fieldMissions.firstOrNull { it.isActive } }
    val calSummary = remember(forecasts, todayKey) { CalibrationMath.computeSummary(forecasts, todayKey) }
    val showToolsHere = !settings.toolsInBottomBar
    val showFacesHere = settings.showFacesTab && !settings.facesInBottomBar
    val showFieldOpsHere = settings.showFieldOpsModule && !settings.fieldOpsInBottomBar
    val showArgHere = settings.showArgumentationModule && !settings.argumentationInBottomBar
    val showCalHere = settings.showCalibrationModule && !settings.calibrationInBottomBar

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "pr_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.tabPractice,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isRu) "Когнитивные тренажёры и реальная среда" else "Cognitive labs & real-world drills",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                    val iconShape = if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || colors.cardStyle == CardVisualStyle.SOFT_ELEVATED) {
                        CircleShape
                    } else {
                        RoundedCornerShape(14.dp)
                    }
                    IconButton(
                        onClick = { haptics.tick(); onOpenSettings() },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(iconShape)
                            .background(colors.surface1)
                            .border(1.dp, colors.borderSubtle, iconShape)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // 0. Tools Hub (AI Prompts, PDF Books, Apps & Music — pinnable as its own bottom tab in Settings)
            if (showToolsHere) {
                item(key = "pr_tools") {
                    val count = shortcuts.size + quickItems.size
                    PracticeBentoCard(
                        title = if (isRu) "ИИ, книги и музыка" else "AI, Books & Music",
                        subtitle = if (isRu) "Промпты ИИ-чатов, PDF-книги, приложения и аудиоплеер" else "AI prompt buttons, PDF reader, apps & audio player",
                        accent = colors.accentChess,
                        icon = Icons.Rounded.AutoAwesome,
                        metricBadge = if (count > 0) "$count" else null,
                        badgeAccent = colors.accentChess,
                        onClick = { haptics.confirm(); onOpenTools() }
                    )
                }
            }

            // 1. Field Ops Card (when not pinned to Bottom Bar)
            if (showFieldOpsHere) {
                item(key = "pr_fieldops") {
                    val activeTitle = activeMission?.let { m ->
                        if (isRu) m.titleRu.ifBlank { m.titleEn } else m.titleEn.ifBlank { m.titleRu }
                    }
                    PracticeBentoCard(
                        title = if (isRu) "Полевые миссии" else "Field Ops",
                        subtitle = activeTitle ?: (if (isRu) "Наблюдение, хладнокровие и управление динамикой вживую" else "Live observation, composure & dynamics control"),
                        accent = colors.accentMemory,
                        icon = Icons.Rounded.Explore,
                        metricBadge = if (activeMission != null) {
                            if (isRu) "Активна" else "Active"
                        } else if (fieldLogs.isNotEmpty()) {
                            if (isRu) "Закрыто: ${fieldLogs.size}" else "Done: ${fieldLogs.size}"
                        } else null,
                        badgeAccent = if (activeMission != null) colors.accentChess else colors.accentMemory,
                        onClick = { haptics.confirm(); onOpenFieldOps() }
                    )
                }
            }

            // 2. Argumentation & Frame Control Card (with 3 direct mode launch pills!)
            if (showArgHere) {
                item(key = "pr_arg") {
                    PracticeBentoCard(
                        title = if (isRu) "Аргументация и фрейм" else "Frame & Logic",
                        subtitle = if (isRu) "Защита от манипуляций, удержание инициативы и сильный разбор" else "Expose fallacies, hold frame under fire & test Steelman mastery",
                        accent = colors.accentStrategy,
                        icon = Icons.Rounded.Forum,
                        metricBadge = null,
                        badgeAccent = colors.accentStrategy,
                        onClick = { haptics.confirm(); onOpenArgumentation(0) }
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val modes = if (isRu) {
                                listOf(0 to "Рентген", 1 to "Спарринг", 2 to "Steelman")
                            } else {
                                listOf(0 to "X-Ray", 1 to "Sparring", 2 to "Steelman")
                            }
                            modes.forEach { (idx, label) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accentStrategy.copy(alpha = 0.14f))
                                        .border(1.dp, colors.accentStrategy.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                                        .clickable { haptics.tick(); onOpenArgumentation(idx) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accentStrategy,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Real Faces Emotion Reading Card (when hosted inside Practice hub)
            if (showFacesHere) {
                item(key = "pr_faces") {
                    PracticeBentoCard(
                        title = strings.facesTitle,
                        subtitle = if (isRu) "Чтение реальных микровыражений лиц + ИИ-разбор деталей" else "Real human expression recognition + optional Vision breakdown",
                        accent = colors.accentEq,
                        icon = Icons.Rounded.RemoveRedEye,
                        metricBadge = if (settings.effectiveFacesToday > 0) {
                            if (isRu) "Сегодня: ${settings.effectiveFacesToday}" else "Today: ${settings.effectiveFacesToday}"
                        } else null,
                        badgeAccent = colors.accentEq,
                        onClick = { haptics.confirm(); onOpenFaces() }
                    )
                }
            }

            // 4. Forecast Calibration Card
            if (showCalHere) {
                item(key = "pr_cal") {
                    val badge = when {
                        calSummary.dueCount > 0 -> if (isRu) "Проверить: ${calSummary.dueCount}" else "Due: ${calSummary.dueCount}"
                        calSummary.actualHitRate != null -> "${(calSummary.actualHitRate * 100).roundToInt()}%"
                        else -> null
                    }
                    val sub = when {
                        calSummary.dueCount > 0 -> if (isRu) "Наступила дата проверки прогноза" else "Forecasts ready to resolve"
                        calSummary.resolvedCount > 0 -> if (isRu) "Проверено прогнозов: ${calSummary.resolvedCount}" else "Resolved forecasts: ${calSummary.resolvedCount}"
                        else -> if (isRu) "Уверенность 50–99%, реальная точность и разбор перекосов" else "50–99% confidence tracking & real hit-rate"
                    }
                    PracticeBentoCard(
                        title = if (isRu) "Калибровка прогнозов" else "Forecast Calibration",
                        subtitle = sub,
                        accent = colors.accentFocus,
                        icon = Icons.Rounded.TrackChanges,
                        metricBadge = badge,
                        badgeAccent = if (calSummary.dueCount > 0) colors.accentFocus else colors.accentChess,
                        onClick = { haptics.confirm(); onOpenCalibration() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PracticeBentoCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    metricBadge: String?,
    badgeAccent: Color,
    onClick: () -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    val colors = NoesisThemeTokens.colors
    NoesisCard(
        containerColor = colors.surface1,
        borderColor = accent.copy(alpha = if (colors.isDark) 0.34f else 0.25f),
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = size.width * 0.55f
                if (size.width <= 1f || size.height <= 1f || r <= 1f) return@Canvas
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.18f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(size.width * 0.92f, size.height * 0.18f)
                )
            }

            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
                    }
                    Spacer(modifier = Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (!metricBadge.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeAccent.copy(alpha = 0.16f))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = metricBadge,
                                style = NoesisTextStyles.TabularMetric.copy(fontSize = 11.sp),
                                color = badgeAccent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (extraContent != null) extraContent()
            }
        }
    }
}
