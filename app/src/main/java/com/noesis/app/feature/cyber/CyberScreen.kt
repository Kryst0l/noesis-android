package com.noesis.app.feature.cyber

import android.util.Base64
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.noesis.app.core.designsystem.NoesisFluidSlider
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSegmentedTabs
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.NoesisTopBar
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.packs.ContentPackParser
import com.noesis.app.data.packs.CtfChainMission
import com.noesis.app.data.packs.CtfChainProgressState
import com.noesis.app.data.packs.DeepOlympiadProblem
import com.noesis.app.data.packs.OlympiadProgressState
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlin.math.roundToInt

/**
 * Clean 2-level Olympiads & Cyber Arena:
 * Lobby (Olympiad Proofs / Multi-Stage CTF Chains) -> Focused Mission Workspace.
 */
@Composable
fun CyberScreen(
    repository: CognitiveRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    var lobbyTab by remember { mutableIntStateOf(0) } // 0 = Олимпиады (primary!), 1 = CTF Цепочки

    val importedPacks by repository.observeContentPacks().collectAsState(initial = emptyList())
    val deepProgress by repository.observeAllDeepCases().collectAsState(initial = emptyList())
    val progMap = remember(deepProgress) { deepProgress.associateBy { it.caseId } }

    val allOlympiads = remember(importedPacks) {
        val extras = importedPacks.flatMap { ContentPackParser.decodeStoredPack(it.rawJson)?.olympiadProblems.orEmpty() }
        (CyberDataBank.builtInOlympiadProblems + extras).distinctBy { it.id }
    }
    val allChains = remember(importedPacks) {
        val extras = importedPacks.flatMap { ContentPackParser.decodeStoredPack(it.rawJson)?.ctfChains.orEmpty() }
        (CyberDataBank.builtInCtfChains + extras).distinctBy { it.id }
    }

    var activeOlympiad by remember { mutableStateOf<DeepOlympiadProblem?>(null) }
    var activeChain by remember { mutableStateOf<CtfChainMission?>(null) }

    when {
        activeOlympiad != null -> {
            OlympiadDetailScreen(repository = repository, prob = activeOlympiad!!, onBack = { activeOlympiad = null })
        }
        activeChain != null -> {
            CtfChainDetailScreen(repository = repository, mission = activeChain!!, onBack = { activeChain = null })
        }
        else -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.bgVoid)
            ) {
                NoesisTopBar(
                    title = "Олимпиады и Логика",
                    subtitle = "Строгие доказательства · CTF-цепочки",
                    accent = colors.accentCyber,
                    onBack = onBack
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "cy_tabs") {
                        NoesisSegmentedTabs(
                            options = listOf("Олимпиады", "CTF Цепочки"),
                            selectedIndex = lobbyTab,
                            onSelect = { haptics.tick(); lobbyTab = it },
                            accent = colors.accentCyber
                        )
                    }

                    if (lobbyTab == 0) {
                        item(key = "oly_intro") {
                            Text(
                                text = "Сложные олимпиадные задачи с пошаговой проверкой промежуточных выводов, инвариантов и сократическими подсказками.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        items(items = allOlympiads, key = { it.id }) { prob ->
                            val prog = progMap[prob.id]
                            val pct = prog?.completionPercent ?: 0
                            NoesisCard(
                                containerColor = colors.surface1,
                                contentPadding = PaddingValues(20.dp),
                                onClick = { haptics.tick(); activeOlympiad = prob }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccentPillBadge(text = prob.topic, accent = colors.accentCyber)
                                    if (prog?.isCompleted == true) {
                                        AccentPillBadge(text = "ДОКАЗАНО", accent = colors.success)
                                    } else if (pct > 0) {
                                        Text("$pct%", style = NoesisTextStyles.TabularMetric, color = colors.accentCyber)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(prob.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(prob.statement, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${prob.steps.size} шага · ${prob.difficultyElo} Elo", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary)
                                }
                            }
                        }
                    } else {
                        item(key = "ctf_intro") {
                            Text(
                                text = "4-этапные расследования инцидентов: шумные серверные логи → декодирование в Крипто-верстаке → многофайловый аудит кода → флаг.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        items(items = allChains, key = { it.id }) { m ->
                            val prog = progMap[m.id]
                            val pct = prog?.completionPercent ?: 0
                            NoesisCard(
                                containerColor = colors.surface1,
                                contentPadding = PaddingValues(20.dp),
                                onClick = { haptics.tick(); activeChain = m }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AccentPillBadge(text = "${m.codeName} · ${m.stages.size} ЭТАПА", accent = colors.accentCyber)
                                    if (prog?.isCompleted == true) {
                                        AccentPillBadge(text = "ФЛАГ ВЗЯТ", accent = colors.success)
                                    } else if (pct > 0) {
                                        Text("$pct%", style = NoesisTextStyles.TabularMetric, color = colors.accentCyber)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(m.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(m.briefing, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("~${m.estimatedMinutes} мин · ${m.difficultyElo} Elo", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
private fun OlympiadDetailScreen(
    repository: CognitiveRepository,
    prob: DeepOlympiadProblem,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var state by remember(prob.id) { mutableStateOf(OlympiadProgressState()) }
    var elapsedSec by remember(prob.id) { mutableIntStateOf(0) }
    var hintDepth by remember(prob.id, state.currentStepIndex) { mutableIntStateOf(0) }
    var stepFeedback by remember(prob.id, state.currentStepIndex) { mutableStateOf<String?>(null) }
    var rewardBanner by remember(prob.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(prob.id) {
        val saved = repository.getDeepCaseProgress(prob.id)
        if (saved != null) {
            elapsedSec = saved.elapsedSec
            runCatching { state = ContentPackParser.json.decodeFromString(saved.progressStateJson) }
        }
    }

    fun persist(next: OlympiadProgressState) {
        state = next
        val pct = (next.completedSteps.size * 100) / prob.steps.size.coerceAtLeast(1)
        scope.launch {
            repository.saveDeepCaseProgress(
                caseId = prob.id,
                moduleType = "cyber_olympiad",
                title = prob.title,
                stateJson = ContentPackParser.json.encodeToString(next),
                completionPercent = if (next.finished) 100 else pct,
                elapsedSec = elapsedSec,
                isCompleted = next.finished
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgVoid)) {
        NoesisTopBar(
            title = prob.title,
            subtitle = "${prob.topic} · Шаг ${(state.currentStepIndex + 1).coerceAtMost(prob.steps.size)}/${prob.steps.size}",
            accent = colors.accentCyber,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                Text("УСЛОВИЕ ЗАДАЧИ", style = NoesisTextStyles.MicroCaps, color = colors.accentCyber)
                Spacer(modifier = Modifier.height(8.dp))
                Text(prob.statement, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
            }

            OutlinedTextField(
                value = state.scratchpad,
                onValueChange = { persist(state.copy(scratchpad = it)) },
                label = { Text("Черновик рассуждений (автосохранение)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentCyber,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedContainerColor = colors.surface1,
                    unfocusedContainerColor = colors.surface1,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!state.finished && state.currentStepIndex < prob.steps.size) {
                val step = prob.steps[state.currentStepIndex]
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    Text(step.prompt, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(14.dp))

                    step.options.forEach { opt ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (opt == step.correctAnswer) {
                                        haptics.confirm()
                                        elapsedSec += 50
                                        stepFeedback = null
                                        val nextDone = (state.completedSteps + state.currentStepIndex).distinct()
                                        val nextIdx = state.currentStepIndex + 1
                                        val allDone = nextIdx >= prob.steps.size
                                        val nextState = state.copy(
                                            currentStepIndex = nextIdx.coerceAtMost(prob.steps.lastIndex),
                                            completedSteps = nextDone,
                                            finished = allDone
                                        )
                                        if (allDone) {
                                            haptics.unlock()
                                            state = nextState
                                            scope.launch {
                                                val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                                    caseId = prob.id,
                                                    moduleType = "cyber_olympiad",
                                                    title = prob.title,
                                                    skill = CognitiveSkill.CYBER,
                                                    stateJson = ContentPackParser.json.encodeToString(nextState),
                                                    challengeElo = prob.difficultyElo,
                                                    score = prob.steps.size,
                                                    maxScore = prob.steps.size,
                                                    elapsedSec = elapsedSec,
                                                    hintsUsed = nextState.hintsUsedTotal
                                                )
                                                rewardBanner = "Доказано! Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                                    if (gotPass) " · +1 Deep Pass!" else ""
                                            }
                                        } else persist(nextState)
                                    } else {
                                        haptics.error()
                                        stepFeedback = "Этот шаг не даёт строгого доказательства. Проверьте инвариант или откройте подсказку."
                                    }
                                }
                                .padding(14.dp)
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }

                    if (hintDepth > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        step.hints.take(hintDepth).forEachIndexed { i, h ->
                            Text("Подсказка ${i + 1}: $h", style = MaterialTheme.typography.bodySmall, color = colors.accentFocus)
                        }
                    }
                    if (stepFeedback != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stepFeedback!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                    }
                    if (hintDepth < step.hints.size) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NoesisSecondaryButton(
                            text = "Подсказка (${hintDepth}/${step.hints.size})",
                            icon = Icons.Rounded.Lightbulb,
                            accent = colors.accentFocus,
                            onClick = {
                                haptics.tick()
                                hintDepth += 1
                                persist(state.copy(hintsUsedTotal = state.hintsUsedTotal + 1))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                    if (rewardBanner != null) {
                        Text(rewardBanner!!, style = MaterialTheme.typography.titleSmall, color = colors.accentMemory)
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Text("ПОЛНОЕ ДОКАЗАТЕЛЬСТВО", style = NoesisTextStyles.MicroCaps, color = colors.success)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(prob.fullProof, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    NoesisSecondaryButton(
                        text = "Пройти заново",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            scope.launch {
                                repository.resetDeepCase(prob.id)
                                state = OlympiadProgressState()
                                rewardBanner = null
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
private fun CtfChainDetailScreen(
    repository: CognitiveRepository,
    mission: CtfChainMission,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var state by remember(mission.id) { mutableStateOf(CtfChainProgressState()) }
    var elapsedSec by remember(mission.id) { mutableIntStateOf(0) }
    var selectedFileIdx by remember(mission.id, state.currentStageIndex) { mutableIntStateOf(0) }
    var answerInput by remember(mission.id, state.currentStageIndex) { mutableStateOf("") }
    var showWorkbench by remember(mission.id, state.currentStageIndex) { mutableStateOf(false) }
    var stageFeedback by remember(mission.id, state.currentStageIndex) { mutableStateOf<String?>(null) }
    var rewardBanner by remember(mission.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(mission.id) {
        val saved = repository.getDeepCaseProgress(mission.id)
        if (saved != null) {
            elapsedSec = saved.elapsedSec
            runCatching { state = ContentPackParser.json.decodeFromString(saved.progressStateJson) }
        }
    }

    val safeStageIdx = state.currentStageIndex.coerceIn(0, mission.stages.lastIndex)
    val stage = mission.stages[safeStageIdx]

    LaunchedEffect(stage.showCryptoWorkbench) { showWorkbench = stage.showCryptoWorkbench }

    fun persist(next: CtfChainProgressState) {
        state = next
        val pct = (next.solvedStageIndices.size * 100) / mission.stages.size.coerceAtLeast(1)
        scope.launch {
            repository.saveDeepCaseProgress(
                caseId = mission.id,
                moduleType = "cyber_ctf_chain",
                title = "${mission.codeName}: ${mission.title}",
                stateJson = ContentPackParser.json.encodeToString(next),
                completionPercent = if (next.finished) 100 else pct,
                elapsedSec = elapsedSec,
                isCompleted = next.finished
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgVoid)) {
        NoesisTopBar(
            title = mission.title,
            subtitle = "${mission.codeName} · Этап ${stage.stageNumber} из ${mission.stages.size}",
            accent = colors.accentCyber,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Clean stage progress bar
            LinearProgressIndicator(
                progress = { (state.solvedStageIndices.size.toFloat() / mission.stages.size.coerceAtLeast(1)).coerceIn(0.05f, 1f) },
                color = colors.accentCyber,
                trackColor = colors.surface3,
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
            )

            // Previous extracted artifacts
            val carried = mission.stages.filterIndexed { idx, _ -> idx in state.solvedStageIndices && idx < safeStageIdx }
                .map { it.extractedArtifactNote }
            if (carried.isNotEmpty()) {
                NoesisCard(containerColor = colors.surface2, contentPadding = PaddingValues(14.dp)) {
                    Text("АРТЕФАКТЫ ПРЕДЫДУЩИХ ЭТАПОВ", style = NoesisTextStyles.MicroCaps, color = colors.success)
                    Spacer(modifier = Modifier.height(6.dp))
                    carried.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary) }
                }
            }

            // Stage objective + Multi-file code/log viewer
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                Text(stage.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(stage.objective, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                if (stage.files.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    if (stage.files.size > 1) {
                        NoesisSegmentedTabs(
                            options = stage.files.map { it.fileName },
                            selectedIndex = selectedFileIdx.coerceIn(0, stage.files.lastIndex),
                            onSelect = { haptics.tick(); selectedFileIdx = it },
                            accent = colors.accentCyber
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    val file = stage.files[selectedFileIdx.coerceIn(0, stage.files.lastIndex)]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bgVoid)
                            .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        val numbered = file.content.lines().mapIndexed { idx, line ->
                            "${(idx + 1).toString().padStart(2, '0')} | $line"
                        }.joinToString("\n")
                        Text(numbered, style = NoesisTextStyles.CodeBlock, color = colors.accentCyber)
                    }
                }
            }

            NoesisSecondaryButton(
                text = if (showWorkbench) "Скрыть Крипто-верстак" else "Открыть Крипто-верстак",
                icon = Icons.Rounded.Build,
                accent = colors.accentCyber,
                onClick = { haptics.tick(); showWorkbench = !showWorkbench },
                modifier = Modifier.fillMaxWidth()
            )
            if (showWorkbench) InteractiveCryptoWorkbench()

            if (!state.finished) {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    Text(stage.question, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (stage.quickOptions.isNotEmpty()) {
                        stage.quickOptions.forEach { opt ->
                            val sel = answerInput == opt
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) colors.accentCyber.copy(alpha = 0.16f) else colors.surface2)
                                    .border(1.dp, if (sel) colors.accentCyber else colors.borderSubtle, RoundedCornerShape(12.dp))
                                    .clickable { haptics.tick(); answerInput = opt }
                                    .padding(14.dp)
                            ) {
                                Text(opt, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = answerInput,
                            onValueChange = { answerInput = it },
                            placeholder = { Text("Введите ответ / IP / путь...", color = colors.textTertiary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val hintsUnlocked = state.unlockedHintsPerStage[safeStageIdx.toString()] ?: 0
                    if (hintsUnlocked > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        stage.hints.take(hintsUnlocked).forEachIndexed { i, h ->
                            Text("Подсказка ${i + 1}: $h", style = MaterialTheme.typography.bodySmall, color = colors.accentFocus)
                        }
                    }
                    if (stageFeedback != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stageFeedback!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (hintsUnlocked < stage.hints.size) {
                            NoesisSecondaryButton(
                                text = "Подсказка",
                                icon = Icons.Rounded.Lightbulb,
                                accent = colors.accentFocus,
                                onClick = {
                                    haptics.tick()
                                    val nextH = state.unlockedHintsPerStage.toMutableMap()
                                    nextH[safeStageIdx.toString()] = hintsUnlocked + 1
                                    persist(state.copy(unlockedHintsPerStage = nextH))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        NoesisPrimaryButton(
                            text = if (safeStageIdx == mission.stages.lastIndex) "Взять флаг" else "Проверить",
                            enabled = answerInput.isNotBlank(),
                            containerColor = colors.accentCyber,
                            contentColor = colors.bgVoid,
                            icon = Icons.Rounded.Terminal,
                            onClick = {
                                val norm = answerInput.trim().lowercase()
                                if (stage.acceptedAnswers.any { it.trim().lowercase() == norm }) {
                                    haptics.confirm()
                                    stageFeedback = null
                                    elapsedSec += 55
                                    val nextSolved = (state.solvedStageIndices + safeStageIdx).distinct()
                                    val allDone = nextSolved.size >= mission.stages.size
                                    val nextState = state.copy(
                                        currentStageIndex = (safeStageIdx + 1).coerceAtMost(mission.stages.lastIndex),
                                        solvedStageIndices = nextSolved,
                                        finished = allDone
                                    )
                                    answerInput = ""
                                    if (allDone) {
                                        haptics.unlock()
                                        state = nextState
                                        scope.launch {
                                            val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                                caseId = mission.id,
                                                moduleType = "cyber_ctf_chain",
                                                title = "${mission.codeName}: ${mission.title}",
                                                skill = CognitiveSkill.CYBER,
                                                stateJson = ContentPackParser.json.encodeToString(nextState),
                                                challengeElo = mission.difficultyElo,
                                                score = mission.stages.size,
                                                maxScore = mission.stages.size,
                                                elapsedSec = elapsedSec,
                                                hintsUsed = nextState.unlockedHintsPerStage.values.sum()
                                            )
                                            rewardBanner = "Флаг захвачен! Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                                if (gotPass) " · +1 Deep Pass!" else ""
                                        }
                                    } else persist(nextState)
                                } else {
                                    haptics.error()
                                    stageFeedback = "Неточно — перепроверьте лог или воспользуйтесь Крипто-верстаком."
                                }
                            },
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            } else {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                    if (rewardBanner != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentMemory)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(rewardBanner!!, style = MaterialTheme.typography.titleSmall, color = colors.accentMemory)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    AccentPillBadge(text = mission.finalFlag, accent = colors.success)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(mission.postMortem, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(14.dp))
                    NoesisSecondaryButton(
                        text = "Сбросить операцию",
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            scope.launch {
                                repository.resetDeepCase(mission.id)
                                state = CtfChainProgressState()
                                rewardBanner = null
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
private fun InteractiveCryptoWorkbench() {
    val colors = NoesisThemeTokens.colors
    var toolIdx by remember { mutableIntStateOf(0) }
    var inputText by remember { mutableStateOf("") }
    var xorKeyText by remember { mutableStateOf("42") }
    var caesarShift by remember { mutableIntStateOf(-7) }

    val decodedOutput = remember(toolIdx, inputText, xorKeyText, caesarShift) {
        val raw = inputText.trim()
        if (raw.isEmpty()) "Результат появится здесь..."
        else when (toolIdx) {
            0 -> runCatching { String(Base64.decode(raw, Base64.DEFAULT), Charsets.UTF_8) }.getOrElse { "Невалидный Base64" }
            1 -> runCatching {
                val key = xorKeyText.trim().toIntOrNull()?.and(0xFF) ?: 0
                val cleanHex = raw.replace(" ", "").replace("0x", "")
                if (cleanHex.length % 2 != 0) "Нечётная длина Hex"
                else cleanHex.chunked(2).map { (it.toInt(16) xor key).toChar() }.joinToString("")
            }.getOrElse { "Невалидный Hex или ключ" }
            else -> raw.map { ch ->
                when (ch) {
                    in 'A'..'Z' -> ('A' + Math.floorMod(ch - 'A' + caesarShift, 26))
                    in 'a'..'z' -> ('a' + Math.floorMod(ch - 'a' + caesarShift, 26))
                    else -> ch
                }
            }.joinToString("")
        }
    }

    NoesisCard(containerColor = colors.surface2, contentPadding = PaddingValues(16.dp)) {
        Text("КРИПТО-ВЕРСТАК", style = NoesisTextStyles.MicroCaps, color = colors.accentCyber)
        Spacer(modifier = Modifier.height(10.dp))
        NoesisSegmentedTabs(
            options = listOf("Base64", "Hex XOR", "Цезарь"),
            selectedIndex = toolIdx,
            onSelect = { toolIdx = it },
            accent = colors.accentCyber
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            placeholder = { Text("Вставьте шифротекст...", color = colors.textTertiary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (toolIdx == 1) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = xorKeyText,
                onValueChange = { xorKeyText = it.filter(Char::isDigit) },
                label = { Text("Ключ XOR (0..255)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (toolIdx == 2) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Сдвиг: $caesarShift", style = NoesisTextStyles.TabularMetric, color = colors.accentCyber)
            NoesisFluidSlider(
                value = caesarShift.toFloat(),
                onValueChange = { caesarShift = it.roundToInt() },
                valueRange = -25f..25f,
                activeTrackColor = colors.accentCyber,
                thumbColor = colors.accentCyber,
                hapticStep = 1f
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.bgVoid)
                .padding(12.dp)
        ) {
            Text(decodedOutput, style = NoesisTextStyles.CodeBlock, color = colors.success)
        }
    }
}
