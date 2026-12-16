package com.noesis.app.feature.eq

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.noesis.app.data.packs.ContentPackParser
import com.noesis.app.data.packs.EqDialogueCase
import com.noesis.app.data.packs.EqDialogueProgressState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

/**
 * Clean 2-level EQ & Micro-Expressions Lab:
 * Lobby (Dialogues list / FACS Flash Lab) -> Distraction-free Multi-Turn Dialogue Room.
 */
@Composable
fun EqScreen(
    repository: CognitiveRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    var tab by remember { mutableIntStateOf(0) } // 0 = Диалоги, 1 = FACS Вспышка

    val importedPacks by repository.observeContentPacks().collectAsState(initial = emptyList())
    val deepProgress by repository.observeAllDeepCases().collectAsState(initial = emptyList())
    val progMap = remember(deepProgress) { deepProgress.associateBy { it.caseId } }

    val allDialogues = remember(importedPacks) {
        val extras = importedPacks.flatMap { ContentPackParser.decodeStoredPack(it.rawJson)?.eqDialogues.orEmpty() }
        (EqDataBank.builtInDialogues + extras).distinctBy { it.id }
    }

    var activeDialogue by remember { mutableStateOf<EqDialogueCase?>(null) }

    if (activeDialogue != null) {
        EqDialogueDetailScreen(
            repository = repository,
            dlg = activeDialogue!!,
            onBack = { activeDialogue = null }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgVoid)
    ) {
        NoesisTopBar(
            title = "Чтение людей (EQ)",
            subtitle = "Скрытые мотивы · Микровыражения FACS",
            accent = colors.accentEq,
            onBack = onBack
        )

        if (tab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "eq_tabs") {
                    NoesisSegmentedTabs(
                        options = listOf("Диалоги", "FACS Вспышка"),
                        selectedIndex = tab,
                        onSelect = { haptics.tick(); tab = it },
                        accent = colors.accentEq
                    )
                }
                item(key = "eq_desc") {
                    Text(
                        text = "Длинные переговоры и конфликты: отслеживайте сдвиг эмоций собеседника, распознавайте манипуляции и выбирайте хладнокровный ответ.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                items(items = allDialogues, key = { it.id }) { dlg ->
                    val prog = progMap[dlg.id]
                    val pct = prog?.completionPercent ?: 0
                    NoesisCard(
                        containerColor = colors.surface1,
                        contentPadding = PaddingValues(20.dp),
                        onClick = { haptics.tick(); activeDialogue = dlg }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentPillBadge(text = "${dlg.turns.size} РЕПЛИК · ~${dlg.estimatedMinutes} МИН", accent = colors.accentEq)
                            if (prog?.isCompleted == true) {
                                AccentPillBadge(text = "ПРОЙДЕНО", accent = colors.success)
                            } else if (pct > 0) {
                                Text("$pct%", style = NoesisTextStyles.TabularMetric, color = colors.accentEq)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(dlg.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dlg.context,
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
                            Text("${dlg.difficultyElo} Elo · +1 Deep Pass", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                NoesisSegmentedTabs(
                    options = listOf("Диалоги", "FACS Вспышка"),
                    selectedIndex = tab,
                    onSelect = { haptics.tick(); tab = it },
                    accent = colors.accentEq
                )
                FacsFlashLabContent(repository = repository)
            }
        }
    }
}

@Composable
private fun EqDialogueDetailScreen(
    repository: CognitiveRepository,
    dlg: EqDialogueCase,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var state by remember(dlg.id) { mutableStateOf(EqDialogueProgressState()) }
    var elapsedSec by remember(dlg.id) { mutableIntStateOf(0) }
    var pickedTactic by remember(dlg.id, state.revealedTurnIndex) { mutableStateOf("") }
    var pickedMotive by remember(dlg.id, state.revealedTurnIndex) { mutableStateOf("") }
    var pickedRespId by remember(dlg.id, state.revealedTurnIndex) { mutableStateOf("") }
    var lastFeedback by remember(dlg.id) { mutableStateOf<String?>(null) }
    var rewardBanner by remember(dlg.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(dlg.id) {
        val saved = repository.getDeepCaseProgress(dlg.id)
        if (saved != null) {
            elapsedSec = saved.elapsedSec
            runCatching { state = ContentPackParser.json.decodeFromString(saved.progressStateJson) }
        }
    }

    fun persist(next: EqDialogueProgressState) {
        state = next
        val pct = ((next.revealedTurnIndex + 1) * 100 / dlg.turns.size.coerceAtLeast(1)).coerceIn(0, 100)
        scope.launch {
            repository.saveDeepCaseProgress(
                caseId = dlg.id,
                moduleType = "eq_dialogue",
                title = dlg.title,
                stateJson = ContentPackParser.json.encodeToString(next),
                completionPercent = if (next.finished) 100 else pct,
                elapsedSec = elapsedSec,
                isCompleted = next.finished
            )
        }
    }

    val currentTurn = dlg.turns[state.revealedTurnIndex.coerceIn(0, dlg.turns.lastIndex)]
    val pendingCheckpoint = if (currentTurn.checkpoint != null && currentTurn.index !in state.resolvedCheckpoints) {
        currentTurn.checkpoint
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgVoid)
    ) {
        NoesisTopBar(
            title = dlg.title,
            subtitle = "Реплика ${state.revealedTurnIndex + 1} из ${dlg.turns.size} · Автосохранение",
            accent = colors.accentEq,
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    EqBar("Раппорт", state.rapport, colors.accentChess, Modifier.weight(1f))
                    EqBar("Границы", state.boundaryControl, colors.accentEq, Modifier.weight(1f))
                }
            }

            dlg.turns.take(state.revealedTurnIndex + 1).forEach { turn ->
                NoesisCard(
                    containerColor = if (turn.index == state.revealedTurnIndex) colors.surface2 else colors.surface1,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(turn.speaker, style = MaterialTheme.typography.titleSmall, color = colors.accentEq, fontWeight = FontWeight.SemiBold)
                    Text(turn.emotionalStateLabel, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("«${turn.utterance}»", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    NoesisDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text("Невербалика: ${turn.visibleCue}", style = MaterialTheme.typography.bodySmall, color = colors.accentFocus)
                }
            }

            if (lastFeedback != null) {
                NoesisCard(
                    containerColor = colors.accentEq.copy(alpha = 0.12f),
                    borderColor = colors.accentEq.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(lastFeedback!!, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }

            if (pendingCheckpoint != null) {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    AccentPillBadge(text = "АНАЛИЗ ПОДТЕКСТА", accent = colors.accentEq)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(pendingCheckpoint.prompt, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)

                    Spacer(modifier = Modifier.height(14.dp))
                    EqSelectBlock("1. Скрытая тактика", pendingCheckpoint.tacticOptions, pickedTactic) { pickedTactic = it }
                    Spacer(modifier = Modifier.height(14.dp))
                    EqSelectBlock("2. Истинный мотив", pendingCheckpoint.motiveOptions, pickedMotive) { pickedMotive = it }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("3. Ваш ответ", style = MaterialTheme.typography.labelLarge, color = colors.accentEq)
                    Spacer(modifier = Modifier.height(8.dp))
                    pendingCheckpoint.responseOptions.forEach { resp ->
                        val sel = pickedRespId == resp.id
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) colors.accentEq.copy(alpha = 0.16f) else colors.surface2)
                                .border(1.dp, if (sel) colors.accentEq else colors.borderSubtle, RoundedCornerShape(12.dp))
                                .clickable { haptics.tick(); pickedRespId = resp.id }
                                .padding(14.dp)
                        ) {
                            Text(resp.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    val ready = pickedTactic.isNotBlank() && pickedMotive.isNotBlank() && pickedRespId.isNotBlank()
                    NoesisPrimaryButton(
                        text = "Ответить и продолжить",
                        enabled = ready,
                        containerColor = colors.accentEq,
                        contentColor = colors.bgVoid,
                        onClick = {
                            val chosen = pendingCheckpoint.responseOptions.first { it.id == pickedRespId }
                            var pts = 0
                            if (pickedTactic == pendingCheckpoint.correctTactic) pts++
                            if (pickedMotive == pendingCheckpoint.correctMotive) pts++
                            if (chosen.isStrongest) pts++
                            if (pts >= 2) haptics.confirm() else haptics.error()
                            elapsedSec += 45
                            lastFeedback = "Разбор: $pts/3. ${chosen.feedback}"
                            val nextIdx = (state.revealedTurnIndex + 1).coerceAtMost(dlg.turns.lastIndex)
                            val isEnd = state.revealedTurnIndex >= dlg.turns.lastIndex
                            val nextState = state.copy(
                                revealedTurnIndex = nextIdx,
                                rapport = (state.rapport + chosen.rapportDelta).coerceIn(0, 100),
                                boundaryControl = (state.boundaryControl + chosen.boundaryDelta).coerceIn(0, 100),
                                resolvedCheckpoints = state.resolvedCheckpoints + currentTurn.index,
                                correctChecks = state.correctChecks + pts,
                                totalChecks = state.totalChecks + 3,
                                finished = isEnd
                            )
                            if (isEnd) {
                                state = nextState
                                scope.launch {
                                    val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                        caseId = dlg.id,
                                        moduleType = "eq_dialogue",
                                        title = dlg.title,
                                        skill = CognitiveSkill.EQ,
                                        stateJson = ContentPackParser.json.encodeToString(nextState),
                                        challengeElo = dlg.difficultyElo,
                                        score = nextState.correctChecks,
                                        maxScore = nextState.totalChecks.coerceAtLeast(1),
                                        elapsedSec = elapsedSec
                                    )
                                    rewardBanner = "Диалог завершён · Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                        if (gotPass) " · +1 Deep Pass!" else ""
                                }
                            } else persist(nextState)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (!state.finished) {
                val isLast = state.revealedTurnIndex >= dlg.turns.lastIndex
                NoesisPrimaryButton(
                    text = if (isLast) "Завершить разбор" else "Далее",
                    containerColor = colors.accentEq,
                    contentColor = colors.bgVoid,
                    onClick = {
                        haptics.tick()
                        elapsedSec += 12
                        if (isLast) {
                            val nextState = state.copy(finished = true)
                            state = nextState
                            scope.launch {
                                val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                    caseId = dlg.id,
                                    moduleType = "eq_dialogue",
                                    title = dlg.title,
                                    skill = CognitiveSkill.EQ,
                                    stateJson = ContentPackParser.json.encodeToString(nextState),
                                    challengeElo = dlg.difficultyElo,
                                    score = nextState.correctChecks.coerceAtLeast(1),
                                    maxScore = nextState.totalChecks.coerceAtLeast(1),
                                    elapsedSec = elapsedSec
                                )
                                rewardBanner = "Разбор завершён · Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                    if (gotPass) " · +1 Deep Pass!" else ""
                            }
                        } else persist(state.copy(revealedTurnIndex = state.revealedTurnIndex + 1))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                    if (rewardBanner != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentMemory)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(rewardBanner!!, style = MaterialTheme.typography.titleSmall, color = colors.accentMemory)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text("ПСИХОЛОГИЧЕСКИЙ РАЗБОР", style = NoesisTextStyles.MicroCaps, color = colors.success)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(dlg.psychologicalDebrief, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    NoesisSecondaryButton(
                        text = "Пройти заново",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            scope.launch {
                                repository.resetDeepCase(dlg.id)
                                state = EqDialogueProgressState()
                                lastFeedback = null; rewardBanner = null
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
private fun EqSelectBlock(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = colors.accentEq)
        options.forEach { opt ->
            val sel = selected == opt
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) colors.accentEq.copy(alpha = 0.16f) else colors.surface2)
                    .border(1.dp, if (sel) colors.accentEq else colors.borderSubtle, RoundedCornerShape(12.dp))
                    .clickable { haptics.tick(); onSelect(opt) }
                    .padding(14.dp)
            ) {
                Text(opt, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun FacsFlashLabContent(repository: CognitiveRepository) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val speeds = listOf(150L, 300L, 500L, 0L)
    var speedIdx by remember { mutableIntStateOf(1) }
    val flashMs = speeds[speedIdx]

    var currentIdx by remember { mutableIntStateOf(0) }
    val target = EqDataBank.facsLibrary[currentIdx % EqDataBank.facsLibrary.size]

    var showingEmotion by remember(currentIdx, speedIdx) { mutableStateOf(flashMs == 0L) }
    var answered by remember(currentIdx) { mutableStateOf(false) }
    var wasCorrect by remember(currentIdx) { mutableStateOf(false) }
    var flashTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(flashTrigger, currentIdx, speedIdx) {
        if (flashMs == 0L) {
            showingEmotion = true
        } else if (flashTrigger > 0 && !answered) {
            showingEmotion = false
            delay(350L)
            showingEmotion = true
            delay(flashMs)
            showingEmotion = false
        }
    }

    val options = remember(currentIdx) {
        (listOf(target) + EqDataBank.facsLibrary.filter { it.id != target.id }.shuffled().take(3)).shuffled()
    }

    NoesisSegmentedTabs(
        options = listOf("150 мс", "300 мс", "500 мс", "Анатомия"),
        selectedIndex = speedIdx,
        onSelect = { haptics.tick(); speedIdx = it },
        accent = colors.accentEq
    )

    FacsAnatomicalCanvas(
        weights = if (showingEmotion || answered) target.weights else FacsWeights.Neutral,
        showXrayOverlay = answered || flashMs == 0L
    )

    if (!answered && flashMs > 0L) {
        NoesisPrimaryButton(
            text = if (flashTrigger == 0) "Показать вспышку (${flashMs} мс)" else "Повторить (${flashMs} мс)",
            containerColor = colors.accentEq,
            contentColor = colors.bgVoid,
            icon = Icons.Rounded.FlashOn,
            onClick = { haptics.tick(); flashTrigger += 1 },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (!answered) {
        Text(
            text = if (flashMs == 0L) "Мышцы: ${target.actionUnitsCode}" else "Какая микроэмоция промелькнула?",
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary
        )
        options.forEach { opt ->
            NoesisSecondaryButton(
                text = opt.labelRu,
                onClick = {
                    wasCorrect = opt.id == target.id
                    answered = true
                    if (wasCorrect) haptics.confirm() else haptics.error()
                    scope.launch {
                        repository.recordExerciseOutcome(
                            skill = CognitiveSkill.EQ,
                            mode = "FACS ${if (flashMs == 0L) "Анатомия" else "${flashMs}мс"}",
                            challengeElo = when (flashMs) { 150L -> 1520; 300L -> 1360; 500L -> 1240; else -> 1150 },
                            solved = wasCorrect,
                            durationSec = 8
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
            AccentPillBadge(
                text = "${if (wasCorrect) "ВЕРНО" else "ОШИБКА"} · ${target.actionUnitsCode}",
                accent = if (wasCorrect) colors.success else colors.danger
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(target.labelRu, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text("На какую мышцу смотреть: ${target.whereToLook}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(target.differentialTip, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(14.dp))
            NoesisPrimaryButton(
                text = "Далее",
                containerColor = colors.accentEq,
                contentColor = colors.bgVoid,
                icon = Icons.Rounded.Visibility,
                onClick = { haptics.tick(); currentIdx += 1; flashTrigger = 1 },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun EqBar(label: String, value: Int, accent: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    val colors = NoesisThemeTokens.colors
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text("$value%", style = NoesisTextStyles.TabularMetric, color = accent)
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
