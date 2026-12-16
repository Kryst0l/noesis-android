package com.noesis.app.feature.strategy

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.AccentPillBadge
import com.noesis.app.core.designsystem.CognitiveSkill
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSegmentedTabs
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.NoesisTopBar
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.packs.CaseDossier
import com.noesis.app.data.packs.ContentPackParser
import com.noesis.app.data.packs.DossierBoardState
import com.noesis.app.data.packs.EvidenceItem
import com.noesis.app.data.packs.EvidenceLink
import com.noesis.app.data.packs.GameTheoryProgressState
import com.noesis.app.data.packs.GameTheorySimulation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

/**
 * Clean 2-level Strategy & Deduction module:
 * Level 1: Calm Case/Simulation Lobby (with saved progress bars)
 * Level 2: Distraction-free Investigation Desk or Multi-Turn Game Theory Arena
 */
@Composable
fun StrategyScreen(
    repository: CognitiveRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()

    val importedPacks by repository.observeContentPacks().collectAsState(initial = emptyList())
    val deepProgress by repository.observeAllDeepCases().collectAsState(initial = emptyList())
    val progressById = remember(deepProgress) { deepProgress.associateBy { it.caseId } }

    val allDossiers = remember(importedPacks) {
        val extras = importedPacks.flatMap { ContentPackParser.decodeStoredPack(it.rawJson)?.dossiers.orEmpty() }
        (StrategyDataBank.builtInDossiers + extras).distinctBy { it.id }
    }
    val allSims = remember(importedPacks) {
        val extras = importedPacks.flatMap { ContentPackParser.decodeStoredPack(it.rawJson)?.gameTheorySims.orEmpty() }
        (StrategyDataBank.builtInGameTheorySims + extras).distinctBy { it.id }
    }

    var lobbyTab by remember { mutableIntStateOf(0) } // 0 = Досье, 1 = Теория игр
    var activeDossier by remember { mutableStateOf<CaseDossier?>(null) }
    var activeSim by remember { mutableStateOf<GameTheorySimulation?>(null) }

    when {
        activeDossier != null -> {
            CaseDossierDetailScreen(
                repository = repository,
                dossier = activeDossier!!,
                onBack = { activeDossier = null }
            )
        }
        activeSim != null -> {
            GameTheoryDetailScreen(
                repository = repository,
                sim = activeSim!!,
                onBack = { activeSim = null }
            )
        }
        else -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.bgVoid)
            ) {
                NoesisTopBar(
                    title = "Дедукция и Стратегия",
                    subtitle = "Просчёт наперёд · Неполная информация",
                    accent = colors.accentStrategy,
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "strat_tabs") {
                        NoesisSegmentedTabs(
                            options = listOf("Досье", "Теория игр"),
                            selectedIndex = lobbyTab,
                            onSelect = {
                                haptics.tick()
                                lobbyTab = it
                            },
                            accent = colors.accentStrategy
                        )
                    }

                    if (lobbyTab == 0) {
                        item(key = "dossier_intro") {
                            Text(
                                text = "Многодокументные расследования с шумом и ложными следами. Прогресс и заметки сохраняются автоматически — можно решать в несколько подходов.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        items(items = allDossiers, key = { it.id }) { d ->
                            val prog = progressById[d.id]
                            val pct = prog?.completionPercent ?: 0
                            val itemsTotal = d.timeline.size + d.suspects.size + d.commsAndLogs.size + d.documents.size
                            NoesisCard(
                                containerColor = colors.surface1,
                                contentPadding = PaddingValues(20.dp),
                                onClick = {
                                    haptics.tick()
                                    activeDossier = d
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccentPillBadge(
                                        text = "${d.code} · ~${d.estimatedMinutes} мин",
                                        accent = colors.accentStrategy
                                    )
                                    if (prog?.isCompleted == true) {
                                        AccentPillBadge(text = "РАСКРЫТО", accent = colors.success)
                                    } else if (pct > 0) {
                                        Text("$pct%", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = d.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = d.briefing,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$itemsTotal материалов · ${d.difficultyElo} Elo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary)
                                }
                                if (pct in 1..99) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { pct / 100f },
                                        color = colors.accentStrategy,
                                        trackColor = colors.surface3,
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "gt_intro") {
                            Text(
                                text = "Многоходовые партии на 6–8 раундов: считывайте скрытые мотивы и ограничения оппонента, управляйте рычагом и просчитывайте последствия.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        items(items = allSims, key = { it.id }) { s ->
                            val prog = progressById[s.id]
                            val pct = prog?.completionPercent ?: 0
                            NoesisCard(
                                containerColor = colors.surface1,
                                contentPadding = PaddingValues(20.dp),
                                onClick = {
                                    haptics.tick()
                                    activeSim = s
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccentPillBadge(text = "${s.turns.size} ХОДОВ · ~${s.estimatedMinutes} МИН", accent = colors.accentStrategy)
                                    if (prog?.isCompleted == true) {
                                        AccentPillBadge(text = "ПРОЙДЕНО", accent = colors.success)
                                    } else if (pct > 0) {
                                        Text("$pct%", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(s.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = s.setting,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${s.difficultyElo} Elo · +1 Deep Pass", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseDossierDetailScreen(
    repository: CognitiveRepository,
    dossier: CaseDossier,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var dossierTab by remember(dossier.id) { mutableIntStateOf(0) }
    var board by remember(dossier.id) { mutableStateOf(DossierBoardState()) }
    var elapsedSec by remember(dossier.id) { mutableIntStateOf(0) }
    var linkDraftFrom by remember(dossier.id) { mutableStateOf("") }
    var linkDraftTo by remember(dossier.id) { mutableStateOf("") }
    var linkDraftNote by remember(dossier.id) { mutableStateOf("") }
    var rewardBanner by remember(dossier.id) { mutableStateOf<String?>(null) }

    val allEvidenceIds = remember(dossier.id) {
        dossier.timeline.map { it.id } + dossier.commsAndLogs.map { it.id } + dossier.documents.map { it.id }
    }

    LaunchedEffect(dossier.id) {
        val saved = repository.getDeepCaseProgress(dossier.id)
        if (saved != null) {
            elapsedSec = saved.elapsedSec
            runCatching { board = ContentPackParser.json.decodeFromString(saved.progressStateJson) }
        }
    }

    LaunchedEffect(dossier.id, board.submitted) {
        while (!board.submitted) {
            delay(5000L)
            elapsedSec += 5
        }
    }

    fun persistBoard(next: DossierBoardState) {
        board = next
        val pct = if (next.submitted) 100 else {
            var p = 15
            if (next.suspiciousIds.isNotEmpty()) p += 20
            if (next.links.isNotEmpty()) p += 20
            if (next.hypothesisNotes.isNotBlank()) p += 15
            if (next.selectedCulprit.isNotBlank()) p += 10
            if (next.selectedMethod.isNotBlank()) p += 10
            p.coerceAtMost(95)
        }
        scope.launch {
            repository.saveDeepCaseProgress(
                caseId = dossier.id,
                moduleType = "strategy_dossier",
                title = "${dossier.code}: ${dossier.title}",
                stateJson = ContentPackParser.json.encodeToString(next),
                completionPercent = pct,
                elapsedSec = elapsedSec,
                isCompleted = next.submitted
            )
        }
    }

    fun toggleSuspicious(id: String) {
        haptics.tick()
        val s = if (id in board.suspiciousIds) board.suspiciousIds - id else board.suspiciousIds + id
        persistBoard(board.copy(suspiciousIds = s, noiseIds = board.noiseIds - id))
    }

    fun toggleNoise(id: String) {
        haptics.tick()
        val n = if (id in board.noiseIds) board.noiseIds - id else board.noiseIds + id
        persistBoard(board.copy(suspiciousIds = board.suspiciousIds - id, noiseIds = n))
    }

    fun pinForLink(id: String) {
        haptics.tick()
        if (linkDraftFrom.isBlank()) {
            linkDraftFrom = id
        } else if (linkDraftFrom != id) {
            linkDraftTo = id
            dossierTab = 4
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgVoid)
    ) {
        NoesisTopBar(
            title = dossier.title,
            subtitle = "${dossier.code} · Автосохранение · ${elapsedSec / 60} мин",
            accent = colors.accentStrategy,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Scrollable zero-clipping dossier navigation pills
            NoesisSegmentedTabs(
                options = listOf("Хронология", "Подозреваемые", "Логи и чаты", "Документы", "Доска вердикта"),
                selectedIndex = dossierTab,
                onSelect = {
                    haptics.tick()
                    dossierTab = it
                },
                accent = colors.accentStrategy
            )

            if (dossierTab == 0) {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    Text("ФАБУЛА ДЕЛА", style = NoesisTextStyles.MicroCaps, color = colors.accentStrategy)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(dossier.briefing, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }

            if (linkDraftFrom.isNotBlank() && dossierTab != 4) {
                NoesisCard(
                    containerColor = colors.accentStrategy.copy(alpha = 0.14f),
                    borderColor = colors.accentStrategy.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Связка от $linkDraftFrom — выберите вторую улику",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Отмена",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentStrategy,
                            modifier = Modifier.clickable { linkDraftFrom = ""; linkDraftTo = "" }.padding(4.dp)
                        )
                    }
                }
            }

            when (dossierTab) {
                0 -> dossier.timeline.forEach { item ->
                    CleanEvidenceCard(
                        item = item,
                        isSuspicious = item.id in board.suspiciousIds,
                        isNoise = item.id in board.noiseIds,
                        isLinkSource = linkDraftFrom == item.id,
                        onSuspicious = { toggleSuspicious(item.id) },
                        onNoise = { toggleNoise(item.id) },
                        onLink = { pinForLink(item.id) }
                    )
                }
                1 -> dossier.suspects.forEach { sp ->
                    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                        Text(sp.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text(sp.role, style = MaterialTheme.typography.bodySmall, color = colors.accentStrategy)
                        NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                        Text("Показания", style = NoesisTextStyles.MicroCaps, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("«${sp.statement}»", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Алиби: ${sp.alibiClaim}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Мотив: ${sp.motiveProfile}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Поведение: ${sp.behavioralNote}", style = MaterialTheme.typography.bodySmall, color = colors.accentEq)
                    }
                }
                2 -> dossier.commsAndLogs.forEach { item ->
                    CleanEvidenceCard(
                        item = item,
                        isSuspicious = item.id in board.suspiciousIds,
                        isNoise = item.id in board.noiseIds,
                        isLinkSource = linkDraftFrom == item.id,
                        onSuspicious = { toggleSuspicious(item.id) },
                        onNoise = { toggleNoise(item.id) },
                        onLink = { pinForLink(item.id) }
                    )
                }
                3 -> dossier.documents.forEach { item ->
                    CleanEvidenceCard(
                        item = item,
                        isSuspicious = item.id in board.suspiciousIds,
                        isNoise = item.id in board.noiseIds,
                        isLinkSource = linkDraftFrom == item.id,
                        onSuspicious = { toggleSuspicious(item.id) },
                        onNoise = { toggleNoise(item.id) },
                        onLink = { pinForLink(item.id) }
                    )
                }
                4 -> {
                    // Evidence Board & Notes
                    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                        Text("ДОСКА УЛИК И ГИПОТЕЗ", style = NoesisTextStyles.MicroCaps, color = colors.accentStrategy)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Подозрительные: " + if (board.suspiciousIds.isEmpty()) "не отмечены" else board.suspiciousIds.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentFocus
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = linkDraftFrom,
                                onValueChange = { linkDraftFrom = it.uppercase() },
                                placeholder = { Text("ID 1") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = linkDraftTo,
                                onValueChange = { linkDraftTo = it.uppercase() },
                                placeholder = { Text("ID 2") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = linkDraftNote,
                            onValueChange = { linkDraftNote = it },
                            placeholder = { Text("Почему эти две улики противоречат?") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NoesisSecondaryButton(
                            text = "Добавить связь",
                            icon = Icons.Rounded.Link,
                            accent = colors.accentStrategy,
                            enabled = linkDraftFrom.isNotBlank() && linkDraftTo.isNotBlank(),
                            onClick = {
                                haptics.confirm()
                                persistBoard(
                                    board.copy(
                                        links = board.links + EvidenceLink(
                                            linkDraftFrom.trim(), linkDraftTo.trim(), linkDraftNote.trim().ifBlank { "Связь" }
                                        )
                                    )
                                )
                                linkDraftFrom = ""; linkDraftTo = ""; linkDraftNote = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (board.links.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            board.links.forEachIndexed { idx, lk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${lk.fromId} ↔ ${lk.toId}", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
                                        Text(lk.note, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    IconButton(onClick = {
                                        val nextLinks = board.links.toMutableList().also { it.removeAt(idx) }
                                        persistBoard(board.copy(links = nextLinks))
                                    }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = board.hypothesisNotes,
                            onValueChange = { persistBoard(board.copy(hypothesisNotes = it)) },
                            label = { Text("Заметки и гипотезы") },
                            minLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accentStrategy,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedContainerColor = colors.bgVoid,
                                unfocusedContainerColor = colors.bgVoid,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Multi-part Verdict
                    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                        Text("ИТОГОВЫЙ ВЕРДИКТ (4 ОПОРЫ)", style = NoesisTextStyles.MicroCaps, color = colors.accentStrategy)
                        Spacer(modifier = Modifier.height(14.dp))

                        VerdictGroup("1. Кто виновен?", dossier.culpritOptions, board.selectedCulprit, !board.submitted) {
                            persistBoard(board.copy(selectedCulprit = it))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        VerdictGroup("2. Как совершено?", dossier.methodOptions, board.selectedMethod, !board.submitted) {
                            persistBoard(board.copy(selectedMethod = it))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        VerdictGroup("3. Истинный мотив?", dossier.motiveOptions, board.selectedMotive, !board.submitted) {
                            persistBoard(board.copy(selectedMotive = it))
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        Text("4. Ключевая пара противоречащих улик", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allEvidenceIds.forEach { eid ->
                                val sel = eid == board.contradictionIdA || eid == board.contradictionIdB
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) colors.accentStrategy.copy(alpha = 0.22f) else colors.surface2)
                                        .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !board.submitted) {
                                            haptics.tick()
                                            val next = when {
                                                board.contradictionIdA == eid -> board.copy(contradictionIdA = "")
                                                board.contradictionIdB == eid -> board.copy(contradictionIdB = "")
                                                board.contradictionIdA.isBlank() -> board.copy(contradictionIdA = eid)
                                                else -> board.copy(contradictionIdB = eid)
                                            }
                                            persistBoard(next)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(eid, style = NoesisTextStyles.TabularMetric, color = if (sel) colors.accentStrategy else colors.textSecondary)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Пара: ${board.contradictionIdA.ifBlank { "—" }} ↔ ${board.contradictionIdB.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentFocus
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        if (!board.submitted) {
                            val ready = board.selectedCulprit.isNotBlank() &&
                                board.selectedMethod.isNotBlank() &&
                                board.selectedMotive.isNotBlank() &&
                                board.contradictionIdA.isNotBlank() &&
                                board.contradictionIdB.isNotBlank()

                            NoesisPrimaryButton(
                                text = "Сдать вердикт",
                                enabled = ready,
                                containerColor = colors.accentStrategy,
                                contentColor = colors.bgVoid,
                                icon = Icons.Rounded.CheckCircle,
                                onClick = {
                                    var pillars = 0
                                    if (board.selectedCulprit == dossier.correctCulprit) pillars++
                                    if (board.selectedMethod == dossier.correctMethod) pillars++
                                    if (board.selectedMotive == dossier.correctMotive) pillars++
                                    val pair = setOf(board.contradictionIdA, board.contradictionIdB)
                                    val expected = dossier.keyContradictionIds.toSet()
                                    if (pair.intersect(expected).size == expected.size) pillars++

                                    if (pillars >= 3) haptics.unlock() else haptics.error()
                                    val done = board.copy(submitted = true, scorePillars = pillars)
                                    board = done
                                    scope.launch {
                                        val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                            caseId = dossier.id,
                                            moduleType = "strategy_dossier",
                                            title = "${dossier.code}: ${dossier.title}",
                                            skill = CognitiveSkill.STRATEGY,
                                            stateJson = ContentPackParser.json.encodeToString(done),
                                            challengeElo = dossier.difficultyElo,
                                            score = pillars,
                                            maxScore = 4,
                                            elapsedSec = elapsedSec
                                        )
                                        rewardBanner = "Результат: $pillars/4 · Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                            if (gotPass) " · +1 Deep Pass!" else ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            if (rewardBanner != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentMemory)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(rewardBanner!!, style = MaterialTheme.typography.titleSmall, color = colors.accentMemory)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Text("Эталонный разбор", style = MaterialTheme.typography.titleSmall, color = colors.success)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(dossier.masterReconstruction, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(14.dp))
                            NoesisSecondaryButton(
                                text = "Пройти заново",
                                icon = Icons.Rounded.Refresh,
                                onClick = {
                                    scope.launch {
                                        repository.resetDeepCase(dossier.id)
                                        board = DossierBoardState()
                                        elapsedSec = 0
                                        rewardBanner = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun CleanEvidenceCard(
    item: EvidenceItem,
    isSuspicious: Boolean,
    isNoise: Boolean,
    isLinkSource: Boolean,
    onSuspicious: () -> Unit,
    onNoise: () -> Unit,
    onLink: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    NoesisCard(
        containerColor = if (isNoise) colors.bgVoid else colors.surface1,
        borderColor = when {
            isLinkSource -> colors.accentStrategy
            isSuspicious -> colors.accentFocus.copy(alpha = 0.6f)
            else -> colors.borderSubtle
        },
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (item.timestamp.isNotBlank()) "${item.id} · ${item.timestamp}" else item.id,
                style = NoesisTextStyles.TabularMetric,
                color = if (isSuspicious) colors.accentFocus else colors.accentStrategy
            )
            Text(
                text = item.source,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isNoise) colors.textTertiary else colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.body,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isNoise) colors.textTertiary else colors.textSecondary
        )
        NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionTag("Подозр.", Icons.Rounded.Flag, isSuspicious, colors.accentFocus, onSuspicious)
            ActionTag("Шум", Icons.Rounded.VisibilityOff, isNoise, colors.textSecondary, onNoise)
            ActionTag("Связать", Icons.Rounded.Link, isLinkSource, colors.accentStrategy, onLink)
        }
    }
}

@Composable
private fun ActionTag(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent.copy(alpha = 0.16f) else colors.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (active) accent else colors.textSecondary, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) accent else colors.textSecondary)
    }
}

@Composable
private fun VerdictGroup(
    title: String,
    options: List<String>,
    selected: String,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        options.forEach { opt ->
            val sel = opt == selected
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                    .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) { onSelect(opt) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(opt, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun GameTheoryDetailScreen(
    repository: CognitiveRepository,
    sim: GameTheorySimulation,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var state by remember(sim.id) {
        mutableStateOf(
            GameTheoryProgressState(
                leverage = sim.initialLeverage,
                trust = sim.initialTrust,
                resources = sim.initialResources
            )
        )
    }
    var elapsedSec by remember(sim.id) { mutableIntStateOf(0) }
    var lastReaction by remember(sim.id) { mutableStateOf<String?>(null) }
    var lastAnalysis by remember(sim.id) { mutableStateOf<String?>(null) }
    var rewardBanner by remember(sim.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(sim.id) {
        val saved = repository.getDeepCaseProgress(sim.id)
        if (saved != null) {
            elapsedSec = saved.elapsedSec
            runCatching { state = ContentPackParser.json.decodeFromString(saved.progressStateJson) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgVoid)
    ) {
        NoesisTopBar(
            title = sim.title,
            subtitle = "Раунд ${(state.currentTurnIndex + 1).coerceAtMost(sim.turns.size)} из ${sim.turns.size} · Автосохранение",
            accent = colors.accentStrategy,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CleanGauge("Рычаг", state.leverage, colors.accentStrategy, Modifier.weight(1f))
                    CleanGauge("Доверие", state.trust, colors.accentChess, Modifier.weight(1f))
                    CleanGauge("Ресурсы", state.resources, colors.accentFocus, Modifier.weight(1f))
                }
            }

            if (lastReaction != null) {
                NoesisCard(containerColor = colors.surface2, contentPadding = PaddingValues(16.dp)) {
                    Text("РЕАКЦИЯ ОППОНЕНТА", style = NoesisTextStyles.MicroCaps, color = colors.accentStrategy)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(lastReaction!!, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    if (lastAnalysis != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(lastAnalysis!!, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }

            if (!state.finished && state.currentTurnIndex < sim.turns.size) {
                val turn = sim.turns[state.currentTurnIndex]
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                    AccentPillBadge(text = turn.phaseLabel, accent = colors.accentStrategy)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (state.currentTurnIndex == 0) {
                        Text(sim.setting, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    }
                    Text(turn.situation, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Наблюдение (Tell): ${turn.opponentTell}", style = MaterialTheme.typography.bodySmall, color = colors.accentFocus)
                }

                turn.choices.forEach { choice ->
                    NoesisCard(
                        containerColor = colors.surface1,
                        borderColor = colors.borderStrong,
                        contentPadding = PaddingValues(18.dp),
                        onClick = {
                            if (choice.isOptimal) haptics.confirm() else haptics.tick()
                            elapsedSec += 35
                            val nextTurn = state.currentTurnIndex + 1
                            val isDone = nextTurn >= sim.turns.size
                            val nextState = state.copy(
                                currentTurnIndex = nextTurn,
                                leverage = (state.leverage + choice.leverageDelta).coerceIn(0, 100),
                                trust = (state.trust + choice.trustDelta).coerceIn(0, 100),
                                resources = (state.resources + choice.resourcesDelta).coerceIn(0, 100),
                                chosenIds = state.chosenIds + choice.id,
                                reactionsLog = state.reactionsLog + choice.opponentReaction,
                                optimalCount = state.optimalCount + if (choice.isOptimal) 1 else 0,
                                finished = isDone
                            )
                            state = nextState
                            lastReaction = choice.opponentReaction
                            lastAnalysis = choice.strategicAnalysis
                            scope.launch {
                                if (isDone) {
                                    val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                        caseId = sim.id,
                                        moduleType = "strategy_gametheory",
                                        title = sim.title,
                                        skill = CognitiveSkill.STRATEGY,
                                        stateJson = ContentPackParser.json.encodeToString(nextState),
                                        challengeElo = sim.difficultyElo,
                                        score = nextState.optimalCount,
                                        maxScore = sim.turns.size,
                                        elapsedSec = elapsedSec
                                    )
                                    rewardBanner = "Партия завершена (${nextState.optimalCount}/${sim.turns.size}) · Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                        if (gotPass) " · +1 Deep Pass!" else ""
                                } else {
                                    repository.saveDeepCaseProgress(
                                        caseId = sim.id,
                                        moduleType = "strategy_gametheory",
                                        title = sim.title,
                                        stateJson = ContentPackParser.json.encodeToString(nextState),
                                        completionPercent = (nextTurn * 100) / sim.turns.size,
                                        elapsedSec = elapsedSec
                                    )
                                }
                            }
                        }
                    ) {
                        Text(choice.tacticTag, style = MaterialTheme.typography.labelSmall, color = colors.accentStrategy)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(choice.label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            } else {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                    if (rewardBanner != null) {
                        Text(rewardBanner!!, style = MaterialTheme.typography.titleSmall, color = colors.accentMemory)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text("СКРЫТАЯ ЦЕЛЬ ОППОНЕНТА", style = NoesisTextStyles.MicroCaps, color = colors.accentFocus)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(sim.hiddenOpponentObjective, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Text("РАЗБОР СТРАТЕГИИ", style = NoesisTextStyles.MicroCaps, color = colors.success)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(sim.strategicDebrief, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(16.dp))
                    NoesisSecondaryButton(
                        text = "Переиграть",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            scope.launch {
                                repository.resetDeepCase(sim.id)
                                state = GameTheoryProgressState(sim.initialLeverage, sim.initialTrust, sim.initialResources)
                                lastReaction = null; lastAnalysis = null; rewardBanner = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun CleanGauge(label: String, value: Int, accent: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val colors = NoesisThemeTokens.colors
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(value.toString(), style = NoesisTextStyles.TabularMetric, color = accent)
        }
        Spacer(modifier = Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            color = accent,
            trackColor = colors.surface3,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
        )
    }
}
