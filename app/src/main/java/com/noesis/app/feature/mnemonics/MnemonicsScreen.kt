package com.noesis.app.feature.mnemonics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import com.noesis.app.data.local.MemoryDeckEntity
import com.noesis.app.data.packs.ContentPackParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlin.math.abs
import kotlin.random.Random

/**
 * Clean 2-level Mnemonics Studio:
 * Lobby (Texts library / ČBK Numbers / Memory Palace & Faces) -> Calm focused Text Eraser Canvas.
 */
@Composable
fun MnemonicsScreen(
    repository: CognitiveRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) } // 0 = Тексты, 1 = Числа ЧБК, 2 = Локусы
    val decks by repository.observeMemoryDecks().collectAsState(initial = emptyList())
    var activeDeckId by remember { mutableStateOf<Long?>(null) }
    var showAddTextDialog by remember { mutableStateOf(false) }

    val activeDeck = remember(decks, activeDeckId) { decks.firstOrNull { it.id == activeDeckId } }

    if (activeDeck != null) {
        TextEraserDetailScreen(
            repository = repository,
            deck = activeDeck,
            onBack = { activeDeckId = null }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgVoid)
    ) {
        NoesisTopBar(
            title = "Гиперпамять",
            subtitle = "Большие тексты SM-2 · ЧБК · Дворец памяти",
            accent = colors.accentMemory,
            onBack = onBack,
            trailing = if (tab == 0) {
                {
                    IconButton(onClick = { showAddTextDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить текст", tint = colors.accentMemory)
                    }
                }
            } else null
        )

        if (tab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "mem_tabs") {
                    NoesisSegmentedTabs(
                        options = listOf("Тексты", "Числа ЧБК", "Локусы"),
                        selectedIndex = tab,
                        onSelect = { haptics.tick(); tab = it },
                        accent = colors.accentMemory
                    )
                }
                item(key = "mem_desc") {
                    Text(
                        text = "Большие тексты автоматически делятся на блоки с картой слабых мест. Нажмите «+» сверху, чтобы вставить свой стих или конспект.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                items(items = decks, key = { it.id }) { deck ->
                    val blocksCount = deck.content.split(Regex("\\n\\s*\\n")).count { it.isNotBlank() }.coerceAtLeast(1)
                    val weakMap: Map<Int, Int> = runCatching {
                        ContentPackParser.json.decodeFromString<Map<Int, Int>>(deck.weakBlocksJson)
                    }.getOrDefault(emptyMap())
                    val weakCount = weakMap.values.count { it > 0 }
                    val due = deck.nextReviewAt <= System.currentTimeMillis()

                    NoesisCard(
                        containerColor = colors.surface1,
                        contentPadding = PaddingValues(20.dp),
                        onClick = { haptics.tick(); activeDeckId = deck.id }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccentPillBadge(
                                text = if (due) "ПОВТОРИТЬ · SM-2" else "ЧЕРЕЗ ${deck.intervalDays} Д",
                                accent = if (due) colors.accentFocus else colors.accentMemory
                            )
                            Text("$blocksCount бл.", style = NoesisTextStyles.TabularMetric, color = colors.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(deck.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (weakCount > 0) "${deck.author} · Слабых блоков: $weakCount" else "${deck.author} · ${deck.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (weakCount > 0) colors.accentEq else colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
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
                    options = listOf("Тексты", "Числа ЧБК", "Локусы"),
                    selectedIndex = tab,
                    onSelect = { haptics.tick(); tab = it },
                    accent = colors.accentMemory
                )
                if (tab == 1) NumberMajorSystemContent(repository = repository)
                else PalaceAndFacesContent(repository = repository)
            }
        }
    }

    if (showAddTextDialog) {
        AddMemoryTextDialog(
            onDismiss = { showAddTextDialog = false },
            onSave = { title, author, category, content ->
                showAddTextDialog = false
                scope.launch { repository.addCustomMemoryDeck(title, author, category, content) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextEraserDetailScreen(
    repository: CognitiveRepository,
    deck: MemoryDeckEntity,
    onBack: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val blocks = remember(deck.id, deck.content) {
        deck.content.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(deck.content) }
    }
    val weakMap: Map<Int, Int> = remember(deck.id, deck.weakBlocksJson) {
        runCatching { ContentPackParser.json.decodeFromString<Map<Int, Int>>(deck.weakBlocksJson) }.getOrDefault(emptyMap())
    }

    var onlyWeak by remember(deck.id) { mutableStateOf(false) }
    val visibleIndices = remember(blocks, weakMap, onlyWeak) {
        if (!onlyWeak) blocks.indices.toList() else blocks.indices.filter { (weakMap[it] ?: 0) > 0 }.ifEmpty { blocks.indices.toList() }
    }

    var blockIdx by remember(deck.id) { mutableIntStateOf(0) }
    val safeBlockIdx = blockIdx.coerceIn(0, blocks.lastIndex)
    var eraseStage by remember(deck.id) { mutableIntStateOf(deck.masteryStage.coerceIn(0, 4)) }
    var peeked by remember(deck.id, safeBlockIdx, eraseStage) { mutableStateOf(emptySet<Int>()) }
    var recallInput by remember(deck.id, safeBlockIdx) { mutableStateOf("") }
    var recallScore by remember(deck.id, safeBlockIdx) { mutableStateOf<Int?>(null) }
    var feedback by remember(deck.id) { mutableStateOf<String?>(null) }

    val blockText = blocks[safeBlockIdx]
    val tokens = remember(blockText) { blockText.split(Regex("\\s+")).filter { it.isNotEmpty() } }

    fun markWeak(delta: Int = 1) {
        val m = weakMap.toMutableMap()
        m[safeBlockIdx] = ((m[safeBlockIdx] ?: 0) + delta).coerceAtLeast(0)
        scope.launch { repository.updateMemoryWeakBlocks(deck, ContentPackParser.json.encodeToString(m)) }
    }

    fun clearWeak() {
        val m = weakMap.toMutableMap()
        m.remove(safeBlockIdx)
        scope.launch { repository.updateMemoryWeakBlocks(deck, ContentPackParser.json.encodeToString(m)) }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgVoid)) {
        NoesisTopBar(
            title = deck.title,
            subtitle = "Блок ${safeBlockIdx + 1} из ${blocks.size} · ${deck.author}",
            accent = colors.accentMemory,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Block heatmap rail + Weak filter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleIndices.forEach { idx ->
                        val errs = weakMap[idx] ?: 0
                        val sel = idx == safeBlockIdx
                        val col = when { errs >= 3 -> colors.danger; errs > 0 -> colors.accentFocus; else -> colors.accentMemory }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) col.copy(alpha = 0.2f) else colors.surface1)
                                .border(1.dp, if (sel) col else colors.borderSubtle, RoundedCornerShape(10.dp))
                                .clickable { haptics.tick(); blockIdx = idx }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(if (errs > 0) "Бл.${idx + 1} !$errs" else "Блок ${idx + 1}", style = NoesisTextStyles.TabularMetric, color = if (sel || errs > 0) col else colors.textSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (onlyWeak) colors.accentEq.copy(alpha = 0.18f) else colors.surface1)
                        .border(1.dp, if (onlyWeak) colors.accentEq else colors.borderSubtle, RoundedCornerShape(10.dp))
                        .clickable {
                            haptics.tick(); onlyWeak = !onlyWeak
                            if (onlyWeak && visibleIndices.isNotEmpty()) blockIdx = visibleIndices.first()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.FilterList, contentDescription = "Только слабые блоки", tint = if (onlyWeak) colors.accentEq else colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }

            // Masking depth scrollable pills
            NoesisSegmentedTabs(
                options = listOf("Чтение", "Скрыть 25%", "Скрыть 50%", "Первые буквы", "Чистый лист"),
                selectedIndex = eraseStage,
                onSelect = { haptics.tick(); eraseStage = it },
                accent = colors.accentMemory
            )

            // Calm Eraser Text Surface
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                Text("Нажмите на скрытое слово, чтобы подсмотреть", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    tokens.forEachIndexed { idx, word ->
                        val hash = abs((word + idx + safeBlockIdx * 31).hashCode()) % 100
                        val hide = when (eraseStage) {
                            0 -> false
                            1 -> hash < 28 && word.length > 2
                            2 -> hash < 55 && word.length > 2
                            else -> true
                        }
                        val isPeeked = idx in peeked
                        val disp = when {
                            !hide || isPeeked -> word
                            eraseStage == 3 -> word.first() + "·".repeat((word.length - 1).coerceIn(1, 5))
                            else -> "─".repeat(word.length.coerceIn(3, 7))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isPeeked -> colors.accentFocus.copy(alpha = 0.16f)
                                        hide -> colors.surface2
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(enabled = hide && !isPeeked) {
                                    haptics.tick()
                                    peeked = peeked + idx
                                    markWeak(1)
                                }
                                .padding(horizontal = if (hide) 8.dp else 2.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = disp,
                                style = MaterialTheme.typography.bodyLarge,
                                color = when {
                                    isPeeked -> colors.accentFocus
                                    hide -> colors.textSecondary
                                    else -> colors.textPrimary
                                }
                            )
                        }
                    }
                }
            }

            // Active Recall Self-Check
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                OutlinedTextField(
                    value = recallInput,
                    onValueChange = { recallInput = it },
                    label = { Text("Воспроизвести по памяти") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NoesisSecondaryButton(
                        text = "Проверить точность",
                        accent = colors.accentMemory,
                        onClick = {
                            val exp = tokens.map { it.lowercase().filter(Char::isLetterOrDigit) }.filter { it.isNotEmpty() }
                            val got = recallInput.lowercase().split(Regex("\\s+")).map { it.filter(Char::isLetterOrDigit) }.filter { it.isNotEmpty() }
                            val pct = if (exp.isEmpty()) 0 else (exp.count { it in got } * 100) / exp.size
                            recallScore = pct
                            if (pct >= 80) { haptics.confirm(); clearWeak() } else { haptics.error(); markWeak(2) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (recallScore != null) {
                        AccentPillBadge(text = "${recallScore}%", accent = if (recallScore!! >= 80) colors.success else colors.accentFocus)
                    }
                }
            }

            // SM-2 Rating
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                Text("ОЦЕНКА SM-2", style = NoesisTextStyles.MicroCaps, color = colors.textTertiary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple("Снова", 1, colors.danger),
                        Triple("Трудно", 3, colors.accentFocus),
                        Triple("Хорошо", 4, colors.accentMemory),
                        Triple("Легко", 5, colors.success)
                    ).forEach { (lbl, q, acc) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(acc.copy(alpha = 0.14f))
                                .clickable {
                                    if (q >= 4) haptics.confirm() else haptics.tick()
                                    val nextStage = if (q >= 4) (eraseStage + 1).coerceAtMost(4) else eraseStage
                                    scope.launch {
                                        repository.reviewMemoryDeck(deck, q, nextStage)
                                        feedback = "Сохранено ($lbl). Интервал SM-2 обновлён."
                                        if (safeBlockIdx + 1 < blocks.size) blockIdx = safeBlockIdx + 1
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, color = acc, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
                if (feedback != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(feedback!!, style = MaterialTheme.typography.bodySmall, color = colors.success)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NumberMajorSystemContent(repository: CognitiveRepository) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val lengths = listOf(8, 12, 18, 24, 32)
    var lenIdx by remember { mutableIntStateOf(1) }
    val digitCount = lengths[lenIdx]

    var phase by remember { mutableIntStateOf(0) }
    var targetNumber by remember { mutableStateOf(generateDigits(12)) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var userInput by remember { mutableStateOf("") }
    var showTable by remember { mutableStateOf(false) }
    var accuracy by remember { mutableIntStateOf(0) }

    LaunchedEffect(phase) {
        if (phase == 0) {
            elapsedSec = 0
            while (phase == 0) { delay(1000L); elapsedSec += 1 }
        }
    }

    val majorCode = listOf(
        "0" to "Н / М", "1" to "Г / Ж", "2" to "Д / Т", "3" to "К / Х", "4" to "Ч / Щ",
        "5" to "П / Б", "6" to "Ш / Л", "7" to "С / З", "8" to "В / Ф", "9" to "Р / Ц"
    )

    NoesisSegmentedTabs(
        options = lengths.map { "$it цифр" },
        selectedIndex = lenIdx,
        onSelect = { haptics.tick(); lenIdx = it; targetNumber = generateDigits(lengths[it]); userInput = ""; phase = 0 },
        accent = colors.accentMemory
    )

    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            AccentPillBadge(
                text = when (phase) { 0 -> "ЗАПОМИНАНИЕ · ${elapsedSec}с"; 1 -> "ПРОВЕРКА"; else -> "ТОЧНОСТЬ $accuracy%" },
                accent = colors.accentMemory
            )
            TextButton(onClick = { showTable = !showTable }) {
                Text(if (showTable) "Скрыть ЧБК" else "Таблица ЧБК", color = colors.accentMemory)
            }
        }

        if (showTable) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgVoid).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                majorCode.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (d, v) ->
                            Text("$d → $v", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        when (phase) {
            0 -> {
                Text(
                    text = targetNumber.chunked(2).joinToString("  "),
                    style = NoesisTextStyles.EloMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.bgVoid).padding(18.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                NoesisPrimaryButton(
                    text = "Скрыть и проверить",
                    containerColor = colors.accentMemory,
                    contentColor = colors.bgVoid,
                    icon = Icons.Rounded.Visibility,
                    onClick = { haptics.tick(); phase = 1 },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            1 -> {
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it.filter(Char::isDigit) },
                    label = { Text("Введите $digitCount цифр") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                NoesisPrimaryButton(
                    text = "Проверить",
                    containerColor = colors.accentMemory,
                    contentColor = colors.bgVoid,
                    enabled = userInput.isNotEmpty(),
                    onClick = {
                        var ok = 0
                        for (i in targetNumber.indices) if (i < userInput.length && userInput[i] == targetNumber[i]) ok++
                        accuracy = (ok * 100) / targetNumber.length
                        if (accuracy >= 85) haptics.confirm() else haptics.error()
                        phase = 2
                        scope.launch {
                            repository.recordExerciseOutcome(CognitiveSkill.MEMORY, "ЧБК ($digitCount ц.)", 1100 + digitCount * 22, accuracy >= 85, ok, digitCount, elapsedSec.coerceAtLeast(5))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                Text("Эталон: ${targetNumber.chunked(2).joinToString(" ")}", style = NoesisTextStyles.CodeBlock, color = colors.success)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Ответ:  ${userInput.chunked(2).joinToString(" ")}", style = NoesisTextStyles.CodeBlock, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(16.dp))
                NoesisPrimaryButton(
                    text = "Новый ряд",
                    containerColor = colors.accentMemory,
                    contentColor = colors.bgVoid,
                    icon = Icons.Rounded.Refresh,
                    onClick = { targetNumber = generateDigits(digitCount); userInput = ""; phase = 0 },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun PalaceAndFacesContent(repository: CognitiveRepository) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    var subMode by remember { mutableIntStateOf(0) }
    val palaces by repository.observeMemoryPalaces().collectAsState(initial = emptyList())
    var showCreate by remember { mutableStateOf(false) }

    val factPool = remember {
        listOf(
            "1815 — Битва при Ватерлоо", "Эффект Даннинга-Крюгера", "Константа Авогадро 6.02×10²³",
            "Принцип Парето 80/20", "1969 — запуск ARPANET", "Дейкстра O((V+E)logV)",
            "AU14 — маркер презрения", "Бритва Хэнлона", "Теорема Байеса P(A|B)", "Равновесие Нэша (1950)"
        )
    }

    var palacePhase by remember { mutableIntStateOf(0) }
    var pairs by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var quizIdx by remember { mutableIntStateOf(0) }
    var quizScore by remember { mutableIntStateOf(0) }
    var quizDone by remember { mutableStateOf(false) }

    data class PersonItem(val name: String, val role: String, val detail: String, val accent: Color, val seed: Int)
    val people = remember {
        listOf(
            PersonItem("Алексей Громов", "Нейрохирург", "Титановые часы на правой руке", Color(0xFF4F8EF7), 1),
            PersonItem("Марина Ветрова", "Архитектор БД", "Пишет зелёными чернилами", Color(0xFF10B981), 2),
            PersonItem("Виктор Орлов", "Переговорщик", "Держит стакан левой рукой", Color(0xFFF59E0B), 3),
            PersonItem("Елена Соколова", "Криптограф", "Собирает старые шахматные книги", Color(0xFFE8639A), 4),
            PersonItem("Дмитрий Лисицын", "Аудитор", "Прищуривается перед вопросом", Color(0xFF9B7BF7), 5)
        )
    }
    var facePhase by remember { mutableIntStateOf(0) }
    var faceIdx by remember { mutableIntStateOf(0) }
    var faceScore by remember { mutableIntStateOf(0) }

    NoesisSegmentedTabs(
        options = listOf("Дворец памяти", "Имена и лица"),
        selectedIndex = subMode,
        onSelect = { haptics.tick(); subMode = it },
        accent = colors.accentMemory
    )

    if (subMode == 0) {
        val activePalace = palaces.firstOrNull()
        if (activePalace != null && palacePhase == 0) {
            val stations = activePalace.lociSerialized.lines().filter { it.isNotBlank() }
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = colors.accentMemory)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(activePalace.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { showCreate = true }) { Text("+ Новый", color = colors.accentMemory) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (pairs.isEmpty()) {
                    stations.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) }
                    Spacer(modifier = Modifier.height(14.dp))
                    NoesisPrimaryButton(
                        text = "Разложить 6 фактов",
                        containerColor = colors.accentMemory,
                        contentColor = colors.bgVoid,
                        onClick = {
                            val chosen = factPool.shuffled().take(minOf(6, stations.size))
                            pairs = stations.take(chosen.size).zip(chosen)
                            quizIdx = 0; quizScore = 0; quizDone = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    pairs.forEach { (loc, fact) ->
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(10.dp)).background(colors.surface2).padding(12.dp)) {
                            Text(loc, style = MaterialTheme.typography.labelSmall, color = colors.accentMemory)
                            Text(fact, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    NoesisPrimaryButton(
                        text = "Проверить маршрут",
                        containerColor = colors.accentMemory,
                        contentColor = colors.bgVoid,
                        onClick = { palacePhase = 1 },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (palacePhase == 1 && pairs.isNotEmpty()) {
            if (!quizDone) {
                val (loc, ans) = pairs[quizIdx]
                val opts = remember(quizIdx, pairs) { (listOf(ans) + factPool.filter { it != ans }.shuffled().take(3)).shuffled() }
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    Text("Станция ${quizIdx + 1} / ${pairs.size}", style = MaterialTheme.typography.labelSmall, color = colors.accentMemory)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(loc, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(14.dp))
                    opts.forEach { opt ->
                        NoesisSecondaryButton(
                            text = opt,
                            onClick = {
                                if (opt == ans) { haptics.confirm(); quizScore++ } else haptics.error()
                                if (quizIdx + 1 >= pairs.size) {
                                    quizDone = true
                                    scope.launch { repository.recordExerciseOutcome(CognitiveSkill.MEMORY, "Дворец памяти", 1320, quizScore >= pairs.size - 1, quizScore, pairs.size) }
                                } else quizIdx++
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        )
                    }
                }
            } else {
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                    Text("Результат: $quizScore / ${pairs.size}", style = MaterialTheme.typography.titleLarge, color = colors.success)
                    Spacer(modifier = Modifier.height(14.dp))
                    NoesisPrimaryButton(text = "Новый спринт", containerColor = colors.accentMemory, contentColor = colors.bgVoid, onClick = { pairs = emptyList(); palacePhase = 0 }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    } else {
        if (facePhase == 0) {
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                people.forEach { p ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        MinimalFaceDot(p.accent, p.seed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("${p.name} · ${p.role}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(p.detail, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                NoesisPrimaryButton(text = "Начать проверку", containerColor = colors.accentMemory, contentColor = colors.bgVoid, onClick = { faceIdx = 0; faceScore = 0; facePhase = 1 }, modifier = Modifier.fillMaxWidth())
            }
        } else if (faceIdx < people.size) {
            val target = people[faceIdx]
            val opts = remember(faceIdx) { people.map { it.detail }.shuffled() }
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MinimalFaceDot(target.accent, target.seed)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(target.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                Spacer(modifier = Modifier.height(14.dp))
                opts.forEach { opt ->
                    NoesisSecondaryButton(
                        text = opt,
                        onClick = {
                            if (opt == target.detail) { haptics.confirm(); faceScore++ } else haptics.error()
                            faceIdx++
                            if (faceIdx >= people.size) {
                                scope.launch { repository.recordExerciseOutcome(CognitiveSkill.MEMORY, "Имена-Лица", 1280, faceScore >= 4, faceScore, people.size) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                }
            }
        } else {
            NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(20.dp)) {
                Text("Результат: $faceScore / ${people.size}", style = MaterialTheme.typography.titleLarge, color = colors.success)
                Spacer(modifier = Modifier.height(14.dp))
                NoesisPrimaryButton(text = "Ещё раз", containerColor = colors.accentMemory, contentColor = colors.bgVoid, onClick = { facePhase = 0 }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showCreate) {
        CreatePalaceDialog(
            onDismiss = { showCreate = false },
            onSave = { name, loci -> showCreate = false; scope.launch { repository.savePalace(name, loci) } }
        )
    }
    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun MinimalFaceDot(accent: Color, seed: Int) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val cx = size.width / 2f; val cy = size.height / 2f
            drawCircle(accent.copy(alpha = 0.35f), radius = size.width * 0.34f, center = Offset(cx, cy * 0.85f))
            drawCircle(colors.textPrimary, radius = 2.2f, center = Offset(cx - 4.5f, cy * 0.8f))
            drawCircle(colors.textPrimary, radius = 2.2f, center = Offset(cx + 4.5f, cy * 0.8f))
            val b = (seed % 3 - 1) * 1.5f
            drawLine(colors.textPrimary, Offset(cx - 7f, cy * 0.6f + b), Offset(cx - 2f, cy * 0.6f), strokeWidth = 1.6f)
            drawLine(colors.textPrimary, Offset(cx + 2f, cy * 0.6f), Offset(cx + 7f, cy * 0.6f - b), strokeWidth = 1.6f)
        }
    }
}

@Composable
private fun AddMemoryTextDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    val colors = NoesisThemeTokens.colors
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface1,
        title = { Text("Добавить текст", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Автор") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Текст (блоки через пустую строку)") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && content.isNotBlank(), onClick = { onSave(title, author, "Личное", content) }) {
                Text("Сохранить", color = colors.accentMemory, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = colors.textSecondary) } }
    )
}

@Composable
private fun CreatePalaceDialog(onDismiss: () -> Unit, onSave: (String, List<String>) -> Unit) {
    val colors = NoesisThemeTokens.colors
    var name by remember { mutableStateOf("") }
    var stations by remember { mutableStateOf("1. Вход\n2. Прихожая\n3. Кухня\n4. Стол\n5. Окно\n6. Шкаф") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface1,
        title = { Text("Новый Дворец памяти", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stations, onValueChange = { stations = it }, label = { Text("Станции (по одной на строку)") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && stations.isNotBlank(), onClick = { onSave(name, stations.lines()) }) {
                Text("Создать", color = colors.accentMemory, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = colors.textSecondary) } }
    )
}

private fun generateDigits(count: Int): String = (1..count).map { Random.nextInt(0, 10) }.joinToString("")
