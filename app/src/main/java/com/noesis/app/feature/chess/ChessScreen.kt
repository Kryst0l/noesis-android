package com.noesis.app.feature.chess

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.AccentPillBadge
import com.noesis.app.core.designsystem.CognitiveSkill
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSegmentedTabs
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.NoesisTopBar
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.packs.ContentPackParser
import com.noesis.app.data.remote.LichessPuzzleClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

/**
 * Clean 2-level Chess Mastery module:
 * Lobby (Openings / Master Games / Tactics) -> Distraction-free full-width Board Workspace.
 */
@Composable
fun ChessScreen(
    repository: CognitiveRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()

    var tab by remember { mutableIntStateOf(0) } // 0 = Дебюты, 1 = Партии, 2 = Тактика
    var activeOpening by remember { mutableStateOf<ChessOpeningTree?>(null) }
    var activeGame by remember { mutableStateOf<ChessMasterGame?>(null) }

    val openingProg by repository.observeOpeningProgress().collectAsState(initial = emptyList())
    val openingProgMap = remember(openingProg) { openingProg.associateBy { it.openingId } }
    val deepProg by repository.observeAllDeepCases().collectAsState(initial = emptyList())
    val deepProgMap = remember(deepProg) { deepProg.associateBy { it.caseId } }

    when {
        activeOpening != null -> {
            OpeningDrillScreen(
                repository = repository,
                tree = activeOpening!!,
                onBack = { activeOpening = null }
            )
        }
        activeGame != null -> {
            MasterGameDetailScreen(
                repository = repository,
                game = activeGame!!,
                onBack = { activeGame = null }
            )
        }
        else -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.bgVoid)
            ) {
                NoesisTopBar(
                    title = "Шахматный расчёт",
                    subtitle = "Деревья дебютов · Планы партий · Тактика",
                    accent = colors.accentChess,
                    onBack = onBack
                )

                if (tab == 2) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        NoesisSegmentedTabs(
                            options = listOf("Дебюты", "Партии", "Тактика"),
                            selectedIndex = tab,
                            onSelect = { haptics.tick(); tab = it },
                            accent = colors.accentChess
                        )
                        ChessTacticsContent(repository = repository)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "ch_tabs") {
                            NoesisSegmentedTabs(
                                options = listOf("Дебюты", "Партии", "Тактика"),
                                selectedIndex = tab,
                                onSelect = { haptics.tick(); tab = it },
                                accent = colors.accentChess
                            )
                        }

                        if (tab == 0) {
                            item(key = "op_intro") {
                                Text(
                                    text = "Изучение дебютов до 14 полуходов с пониманием стратегической идеи каждого хода и интервальным повторением SM-2.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            items(items = ChessDataBank.openingTrees, key = { it.id }) { op ->
                                val mainProg = openingProgMap[op.branches.first().branchId]
                                NoesisCard(
                                    containerColor = colors.surface1,
                                    contentPadding = PaddingValues(20.dp),
                                    onClick = { haptics.tick(); activeOpening = op }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AccentPillBadge(text = "${op.eco} · ${op.branches.size} ветк.", accent = colors.accentChess)
                                        if (mainProg != null) {
                                            Text("SM-2: ${mainProg.intervalDays} д", style = NoesisTextStyles.TabularMetric, color = colors.textSecondary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(op.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(op.coreConcept, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary)
                                    }
                                }
                            }
                        } else {
                            item(key = "gm_intro") {
                                Text(
                                    text = "Пошаговый разбор полных партий мастеров с критическими остановками «Найди стратегический план в позиции».",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }
                            items(items = ChessDataBank.masterGames, key = { it.id }) { g ->
                                val prog = deepProgMap[g.id]
                                NoesisCard(
                                    containerColor = colors.surface1,
                                    contentPadding = PaddingValues(20.dp),
                                    onClick = { haptics.tick(); activeGame = g }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AccentPillBadge(text = "${g.year} · ${g.checkpoints.size} остановок", accent = colors.accentChess)
                                        if (prog?.isCompleted == true) {
                                            AccentPillBadge(text = "РАЗОБРАНО", accent = colors.success)
                                        } else if ((prog?.completionPercent ?: 0) > 0) {
                                            Text("${prog!!.completionPercent}%", style = NoesisTextStyles.TabularMetric, color = colors.accentChess)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(g.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(g.players, style = MaterialTheme.typography.bodySmall, color = colors.accentChess)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(g.theme, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
private fun OpeningDrillScreen(
    repository: CognitiveRepository,
    tree: ChessOpeningTree,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var branchIdx by remember(tree.id) { mutableIntStateOf(0) }
    val branch = tree.branches[branchIdx.coerceIn(0, tree.branches.lastIndex)]

    var position by remember(branch) { mutableStateOf(ChessEngine.startPosition()) }
    var plyIndex by remember(branch) { mutableIntStateOf(0) }
    var selectedSq by remember(branch) { mutableIntStateOf(-1) }
    var lastMove by remember(branch) { mutableStateOf<Pair<Int, Int>?>(null) }
    var mistakes by remember(branch) { mutableIntStateOf(0) }
    var showHint by remember(branch) { mutableStateOf(false) }
    var lastNote by remember(branch) { mutableStateOf(tree.coreConcept) }
    var completed by remember(branch) { mutableStateOf(false) }

    LaunchedEffect(branch, plyIndex, completed) {
        if (!completed && plyIndex < branch.moves.size && position.sideToMove != branch.playerColor) {
            delay(400L)
            val step = branch.moves[plyIndex]
            ChessEngine.applyUci(position, step.uci)?.let { next ->
                position = next
                ChessMove.fromUci(step.uci)?.let { lastMove = it.from to it.to }
                lastNote = "${step.san}: ${step.explanation}"
                plyIndex += 1
                if (plyIndex >= branch.moves.size) {
                    completed = true
                    repository.reviewChessOpening(branch.branchId, mistakes == 0)
                    repository.recordExerciseOutcome(CognitiveSkill.CHESS, "Дебют: ${tree.name}", 1340, mistakes <= 1, hintsUsed = mistakes)
                }
            }
        }
    }

    val legalTargets = remember(position, selectedSq) {
        if (selectedSq < 0) emptySet() else ChessEngine.legalMovesFrom(position, selectedSq).map { it.to }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgVoid)) {
        NoesisTopBar(
            title = tree.name,
            subtitle = "Ход $plyIndex из ${branch.moves.size} · ${if (branch.playerColor == PieceColor.WHITE) "Белые" else "Чёрные"}",
            accent = colors.accentChess,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (tree.branches.size > 1) {
                NoesisSegmentedTabs(
                    options = tree.branches.mapIndexed { idx, _ -> if (idx == 0) "Главная линия" else "Ветка ${idx + 1}" },
                    selectedIndex = branchIdx,
                    onSelect = { haptics.tick(); branchIdx = it },
                    accent = colors.accentChess
                )
            }

            NoesisChessBoard(
                position = position,
                selectedSquare = selectedSq,
                legalTargets = legalTargets,
                lastMove = lastMove,
                flipped = branch.playerColor == PieceColor.BLACK,
                onSquareTap = { sq ->
                    if (completed || plyIndex >= branch.moves.size || position.sideToMove != branch.playerColor) return@NoesisChessBoard
                    if (selectedSq < 0) {
                        val p = position.board[sq]
                        if (p != null && p.color == position.sideToMove) { haptics.tick(); selectedSq = sq }
                    } else if (sq == selectedSq) {
                        selectedSq = -1
                    } else if (sq in legalTargets) {
                        val expected = branch.moves[plyIndex]
                        val played = "${ChessMove.squareName(selectedSq)}${ChessMove.squareName(sq)}"
                        if (expected.uci.startsWith(played)) {
                            ChessEngine.applyUci(position, expected.uci)?.let { next ->
                                haptics.confirm()
                                position = next
                                lastMove = selectedSq to sq
                                selectedSq = -1
                                showHint = false
                                lastNote = "${expected.san} — ${expected.explanation}"
                                plyIndex += 1
                                if (plyIndex >= branch.moves.size) {
                                    completed = true
                                    scope.launch {
                                        repository.reviewChessOpening(branch.branchId, mistakes == 0)
                                        repository.recordExerciseOutcome(CognitiveSkill.CHESS, "Дебют: ${tree.name}", 1340, mistakes <= 1, hintsUsed = mistakes)
                                    }
                                }
                            }
                        } else {
                            haptics.error()
                            mistakes += 1
                            selectedSq = -1
                            lastNote = "Другой ход. Вспомните план: ${expected.explanation}"
                        }
                    } else {
                        val p = position.board[sq]
                        selectedSq = if (p != null && p.color == position.sideToMove) sq else -1
                    }
                }
            )

            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = if (completed) "ВЕТКА ПРОЙДЕНА (SM-2)" else "ИДЕЯ ПОЗИЦИИ",
                    style = NoesisTextStyles.MicroCaps,
                    color = if (completed) colors.success else colors.accentChess
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(lastNote, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                if (showHint && !completed && plyIndex < branch.moves.size) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Ход ветки: ${branch.moves[plyIndex].san}", style = MaterialTheme.typography.labelLarge, color = colors.accentFocus)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NoesisSecondaryButton(
                    text = "Подсказка",
                    icon = Icons.Rounded.Lightbulb,
                    accent = colors.accentFocus,
                    enabled = !completed,
                    onClick = { showHint = true },
                    modifier = Modifier.weight(1f)
                )
                NoesisSecondaryButton(
                    text = "Сначала",
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        position = ChessEngine.startPosition()
                        plyIndex = 0; selectedSq = -1; lastMove = null; mistakes = 0; showHint = false; completed = false
                        lastNote = tree.coreConcept
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MasterGameDetailScreen(
    repository: CognitiveRepository,
    game: ChessMasterGame,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var progressState by remember(game.id) { mutableStateOf(ChessGameProgressState()) }
    var elapsedSec by remember(game.id) { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var evalCp by remember { mutableIntStateOf(20) }
    var feedback by remember(game.id) { mutableStateOf<String?>(null) }
    var rewardBanner by remember(game.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(game.id) {
        repository.getDeepCaseProgress(game.id)?.let { saved ->
            elapsedSec = saved.elapsedSec
            runCatching { progressState = ContentPackParser.json.decodeFromString(saved.progressStateJson) }
        }
    }

    val (position, lastMove) = remember(game.id, progressState.currentPly) {
        var p = ChessEngine.startPosition()
        var lm: Pair<Int, Int>? = null
        for (i in 0 until progressState.currentPly.coerceIn(0, game.movesUci.size)) {
            val uci = game.movesUci[i]
            ChessEngine.applyUci(p, uci)?.let { next ->
                p = next
                ChessMove.fromUci(uci)?.let { lm = it.from to it.to }
            }
        }
        p to lm
    }

    LaunchedEffect(position) { evalCp = ChessEngine.evaluateCentipawns(position, depth = 1) }

    fun persist(next: ChessGameProgressState) {
        progressState = next
        val pct = (next.currentPly * 100 / game.movesUci.size.coerceAtLeast(1)).coerceIn(0, 100)
        scope.launch {
            repository.saveDeepCaseProgress(
                caseId = game.id,
                moduleType = "chess_game",
                title = "Партия: ${game.title}",
                stateJson = ContentPackParser.json.encodeToString(next),
                completionPercent = pct,
                elapsedSec = elapsedSec,
                isCompleted = next.finished
            )
        }
    }

    val activeCheckpoint = remember(game.id, progressState.currentPly, progressState.solvedCheckpoints) {
        game.checkpoints.firstOrNull { it.plyIndex == progressState.currentPly && it.plyIndex !in progressState.solvedCheckpoints }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgVoid)) {
        NoesisTopBar(
            title = game.title,
            subtitle = "Ход ${progressState.currentPly}/${game.movesUci.size} · Оценка ${if (evalCp >= 0) "+" else ""}${"%.1f".format(evalCp / 100.0)}",
            accent = colors.accentChess,
            onBack = onBack,
            trailing = {
                IconButton(onClick = { flipped = !flipped }) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Перевернуть доску", tint = colors.textSecondary)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NoesisChessBoard(
                position = position,
                selectedSquare = -1,
                legalTargets = emptySet(),
                lastMove = lastMove,
                flipped = flipped,
                evalCp = evalCp,
                onSquareTap = {}
            )

            if (rewardBanner != null) {
                NoesisCard(containerColor = colors.accentMemory.copy(alpha = 0.14f), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentMemory)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(rewardBanner!!, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }
                }
            }

            if (activeCheckpoint != null) {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    AccentPillBadge(text = "НАЙДИ ПЛАН В ПОЗИЦИИ", accent = colors.accentFocus)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(activeCheckpoint.prompt, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    activeCheckpoint.planOptions.forEachIndexed { idx, opt ->
                        NoesisSecondaryButton(
                            text = opt,
                            onClick = {
                                val ok = idx == activeCheckpoint.correctPlanIndex
                                if (ok) haptics.confirm() else haptics.error()
                                elapsedSec += 35
                                feedback = (if (ok) "Точно! " else "Неточный план. ") + activeCheckpoint.explanation
                                persist(
                                    progressState.copy(
                                        currentPly = (progressState.currentPly + 1).coerceAtMost(game.movesUci.size),
                                        solvedCheckpoints = progressState.solvedCheckpoints + activeCheckpoint.plyIndex,
                                        correctPlans = progressState.correctPlans + if (ok) 1 else 0
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )
                    }
                }
            } else {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    val lastSan = if (progressState.currentPly > 0) game.movesSan[progressState.currentPly - 1] else "Начальная позиция"
                    Text(lastSan, style = MaterialTheme.typography.titleSmall, color = colors.accentChess)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(feedback ?: game.theme, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NoesisSecondaryButton(
                        text = "Назад",
                        enabled = progressState.currentPly > 0,
                        onClick = { persist(progressState.copy(currentPly = (progressState.currentPly - 1).coerceAtLeast(0))) },
                        modifier = Modifier.weight(1f)
                    )
                    if (progressState.currentPly < game.movesUci.size) {
                        NoesisPrimaryButton(
                            text = "Следующий ход",
                            containerColor = colors.accentChess,
                            contentColor = colors.bgVoid,
                            icon = Icons.Rounded.SkipNext,
                            onClick = {
                                haptics.tick()
                                elapsedSec += 6
                                feedback = null
                                val nextPly = progressState.currentPly + 1
                                val done = nextPly >= game.movesUci.size
                                if (done && !progressState.finished) {
                                    val doneState = progressState.copy(currentPly = nextPly, finished = true)
                                    progressState = doneState
                                    scope.launch {
                                        val (eloRes, gotPass) = repository.completeDeepCaseAndReward(
                                            caseId = game.id,
                                            moduleType = "chess_game",
                                            title = "Партия: ${game.title}",
                                            skill = CognitiveSkill.CHESS,
                                            stateJson = ContentPackParser.json.encodeToString(doneState),
                                            challengeElo = game.difficultyElo,
                                            score = doneState.correctPlans.coerceAtLeast(1),
                                            maxScore = game.checkpoints.size,
                                            elapsedSec = elapsedSec
                                        )
                                        rewardBanner = "Разбор завершён · Elo ${if (eloRes.delta >= 0) "+" else ""}${eloRes.delta}" +
                                            if (gotPass) " · +1 Deep Pass!" else ""
                                    }
                                } else persist(progressState.copy(currentPly = nextPly))
                            },
                            modifier = Modifier.weight(1.4f)
                        )
                    } else {
                        NoesisSecondaryButton(
                            text = "Сначала",
                            icon = Icons.Rounded.Refresh,
                            onClick = { feedback = null; rewardBanner = null; persist(ChessGameProgressState()) },
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChessTacticsContent(repository: CognitiveRepository) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var puzzles by remember { mutableStateOf(ChessDataBank.tacticalPuzzles) }
    var idx by remember { mutableIntStateOf(0) }
    val puzzle = puzzles[idx.coerceIn(0, puzzles.lastIndex)]

    var position by remember(puzzle.id) { mutableStateOf(ChessEngine.fromFen(puzzle.fen)) }
    var stepIdx by remember(puzzle.id) { mutableIntStateOf(0) }
    var selectedSq by remember(puzzle.id) { mutableIntStateOf(-1) }
    var lastMove by remember(puzzle.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var solved by remember(puzzle.id) { mutableStateOf(false) }
    var failed by remember(puzzle.id) { mutableIntStateOf(0) }
    var showHint by remember(puzzle.id) { mutableStateOf(false) }
    var status by remember(puzzle.id) { mutableStateOf("Ход ${if (position.sideToMove == PieceColor.WHITE) "белых" else "чёрных"} — найдите лучший ход.") }
    var loadingLichess by remember { mutableStateOf(false) }

    val legalTargets = remember(position, selectedSq) {
        if (selectedSq < 0) emptySet() else ChessEngine.legalMovesFrom(position, selectedSq).map { it.to }.toSet()
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(puzzle.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("${puzzle.motif} · ${puzzle.rating} Elo", style = MaterialTheme.typography.bodySmall, color = colors.accentChess)
        }
        Text("${idx + 1}/${puzzles.size}", style = NoesisTextStyles.TabularMetric, color = colors.textSecondary)
    }

    NoesisChessBoard(
        position = position,
        selectedSquare = selectedSq,
        legalTargets = legalTargets,
        lastMove = lastMove,
        flipped = ChessEngine.fromFen(puzzle.fen).sideToMove == PieceColor.BLACK,
        onSquareTap = { sq ->
            if (solved) return@NoesisChessBoard
            if (selectedSq < 0) {
                val p = position.board[sq]
                if (p != null && p.color == position.sideToMove) { haptics.tick(); selectedSq = sq }
            } else if (sq == selectedSq) {
                selectedSq = -1
            } else if (sq in legalTargets) {
                val expected = puzzle.solutionUci.getOrNull(stepIdx).orEmpty()
                val played = "${ChessMove.squareName(selectedSq)}${ChessMove.squareName(sq)}"
                if (expected.startsWith(played)) {
                    ChessEngine.applyUci(position, expected)?.let { next ->
                        haptics.confirm()
                        position = next
                        lastMove = selectedSq to sq
                        selectedSq = -1
                        stepIdx += 1
                        if (stepIdx < puzzle.solutionUci.size) {
                            val reply = puzzle.solutionUci[stepIdx]
                            ChessEngine.applyUci(position, reply)?.let { after ->
                                position = after
                                ChessMove.fromUci(reply)?.let { lastMove = it.from to it.to }
                                stepIdx += 1
                            }
                        }
                        if (stepIdx >= puzzle.solutionUci.size) {
                            solved = true
                            status = "Верно! ${puzzle.explanation}"
                            scope.launch {
                                repository.recordExerciseOutcome(CognitiveSkill.CHESS, "Тактика", puzzle.rating, failed == 0, hintsUsed = if (showHint) 1 else 0)
                            }
                        }
                    }
                } else {
                    haptics.error(); failed += 1; selectedSq = -1
                    status = "Неточно. Ищите форсирующий ход (шах, взятие, мат)."
                }
            } else {
                val p = position.board[sq]
                selectedSq = if (p != null && p.color == position.sideToMove) sq else -1
            }
        }
    )

    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
        Text(status, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
        if (showHint && !solved) {
            Spacer(modifier = Modifier.height(6.dp))
            Text("Подсказка: ${puzzle.hint}", style = MaterialTheme.typography.bodySmall, color = colors.accentFocus)
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        NoesisSecondaryButton(text = "Подсказка", icon = Icons.Rounded.Lightbulb, accent = colors.accentFocus, enabled = !solved, onClick = { showHint = true }, modifier = Modifier.weight(1f))
        NoesisPrimaryButton(text = "Далее", containerColor = colors.accentChess, contentColor = colors.bgVoid, onClick = { idx = (idx + 1) % puzzles.size }, modifier = Modifier.weight(1f))
    }

    NoesisSecondaryButton(
        text = if (loadingLichess) "Загрузка Lichess..." else "Задача дня Lichess",
        icon = Icons.Rounded.CloudDownload,
        accent = colors.accentCyber,
        enabled = !loadingLichess,
        onClick = {
            loadingLichess = true
            scope.launch {
                val res = LichessPuzzleClient.fetchDailyPuzzle()
                loadingLichess = false
                res.onSuccess { daily ->
                    puzzles = listOf(daily) + puzzles.filterNot { it.id == daily.id }
                    idx = 0
                    status = "Загружена задача дня Lichess (${daily.rating} Elo)!"
                }.onFailure { status = "Lichess офлайн: ${it.message}" }
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(24.dp))
}
