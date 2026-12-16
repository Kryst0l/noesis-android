package com.noesis.app.feature.argumentation

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.NoesisCard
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
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.CustomChallengeEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.ByokLlmClient
import kotlinx.coroutines.launch

private const val MOD_LIVE_XRAY = "arg_live_xray"
private const val MOD_LIVE_SPARRING = "arg_live_sparring"
private const val MOD_LIVE_STEELMAN = "arg_live_steelman"

@Composable
fun ArgumentationScreen(
    repository: CognitiveRepository,
    initialMode: Int = 0,
    onBack: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val hasAi = remember(settings.byokBaseUrl, settings.byokApiKey) {
        ByokLlmClient.hasApiConfigured(settings.byokBaseUrl, settings.byokApiKey)
    }

    val xrayRows by repository.observeCustomChallengesByModule(MOD_LIVE_XRAY).collectAsState(initial = emptyList())
    val sparringRows by repository.observeCustomChallengesByModule(MOD_LIVE_SPARRING).collectAsState(initial = emptyList())
    val steelmanRows by repository.observeCustomChallengesByModule(MOD_LIVE_STEELMAN).collectAsState(initial = emptyList())

    var modeIndex by remember(initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 2)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
    ) {
        NoesisTopBar(
            title = if (isRu) "Аргументация" else "Argumentation",
            accent = colors.accentStrategy,
            onBack = onBack
        )

        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
            NoesisSegmentedTabs(
                options = if (isRu) listOf("Рентген", "Спарринг", "Steelman") else listOf("X-Ray", "Sparring", "Steelman"),
                selectedIndex = modeIndex,
                onSelect = { haptics.tick(); modeIndex = it },
                accent = colors.accentStrategy
            )
        }

        if (!hasAi) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                NoesisCard(
                    containerColor = colors.surface1,
                    borderColor = colors.accentStrategy.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentStrategy.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(22.dp))
                        }
                        Text(
                            text = if (isRu) "Живая работа с ИИ" else "Live AI Training",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isRu) {
                            "Рентген, Спарринг в реальном времени и Steelman работают только на живой нейросети: разбирают твои формулировки, поведение и новые сценарии без шаблонных ответов."
                        } else {
                            "X-Ray, real-time Sparring, and Steelman run exclusively with live AI so every scenario, behavioral move, and argument is evaluated dynamically."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        lineHeight = 21.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    NoesisPrimaryButton(
                        text = if (isRu) "Подключить API в Настройках" else "Connect AI Key in Settings",
                        icon = Icons.Rounded.Settings,
                        containerColor = colors.accentStrategy,
                        contentColor = colors.onAccent,
                        onClick = { haptics.tick(); onOpenSettings() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            return
        }

        when (modeIndex) {
            0 -> LiveXRayTab(
                repository = repository,
                settings = settings,
                savedRows = xrayRows,
                isRu = isRu
            )
            1 -> LiveSparringTab(
                repository = repository,
                settings = settings,
                savedRows = sparringRows,
                isRu = isRu
            )
            else -> LiveSteelmanTab(
                repository = repository,
                settings = settings,
                savedRows = steelmanRows,
                isRu = isRu
            )
        }
    }
}

@Composable
private fun SpeechMicButton(
    localeTag: String,
    accent: Color,
    isRu: Boolean,
    onResult: (String) -> Unit,
    onUnavailable: (String) -> Unit
) {
    val haptics = rememberNoesisHaptics()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                haptics.confirm()
                onResult(spoken)
            }
        }
    }

    IconButton(
        onClick = {
            haptics.tick()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, if (isRu) "Говори свободно..." else "Speak clearly...")
            }
            try {
                launcher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                onUnavailable(
                    if (isRu) "На устройстве не найден голосовой ввод"
                    else "Voice recognition is unavailable on this device"
                )
            }
        },
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = if (isRu) "Голосовой ввод" else "Voice input",
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ScenarioStripBar(
    items: List<Pair<String, String>>, // (id, title)
    selectedId: String,
    accent: Color,
    isRu: Boolean,
    generating: Boolean,
    canEditCurrent: Boolean,
    onSelect: (String) -> Unit,
    onGenerateNew: () -> Unit,
    onEditCurrent: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoesisSecondaryButton(
                text = if (generating) (if (isRu) "Генерация..." else "Generating...") else (if (isRu) "Новый с ИИ" else "New With AI"),
                icon = Icons.Rounded.AutoAwesome,
                accent = accent,
                enabled = !generating,
                onClick = onGenerateNew,
                modifier = Modifier.weight(1f)
            )
            if (canEditCurrent) {
                IconButton(
                    onClick = onEditCurrent,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface1)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { (id, title) ->
                    val sel = id == selectedId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) accent.copy(alpha = 0.18f) else colors.surface1)
                            .border(1.dp, if (sel) accent else colors.borderSubtle, RoundedCornerShape(999.dp))
                            .clickable { onSelect(id) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) accent else colors.textSecondary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveXRayTab(
    repository: CognitiveRepository,
    settings: UserSettings,
    savedRows: List<CustomChallengeEntity>,
    isRu: Boolean
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val savedItems = remember(savedRows) {
        savedRows.mapNotNull { row ->
            ArgumentationAiClient.decodeLiveXRay(row.payloadJson)?.let { row to it }
        }
    }
    val starter = remember(isRu) { starterLiveXRay(isRu) }
    val allScenarios = remember(savedItems, starter) {
        if (savedItems.isEmpty()) listOf(null to starter) else savedItems
    }

    var selectedId by remember { mutableStateOf(allScenarios.first().second.id) }
    val activePair = allScenarios.firstOrNull { it.second.id == selectedId } ?: allScenarios.first()
    val activeRow = activePair.first
    val scenario = activePair.second

    LaunchedEffect(allScenarios.size) {
        if (allScenarios.none { it.second.id == selectedId }) {
            selectedId = allScenarios.first().second.id
        }
    }

    var selectedClauseIdx by remember(scenario.id) { mutableStateOf<Int?>(null) }
    var userNote by remember(scenario.id) { mutableStateOf("") }
    var checkingBusy by remember(scenario.id) { mutableStateOf(false) }
    var errorMsg by remember(scenario.id) { mutableStateOf<String?>(null) }
    val verdicts = remember(scenario.id) { mutableStateMapOf<Int, LiveXRayVerdict>() }

    var showGenerateSheet by remember { mutableStateOf(false) }
    var generateBusy by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<Pair<CustomChallengeEntity, LiveXRayScenario>?>(null) }
    var deleteConfirmRow by remember { mutableStateOf<CustomChallengeEntity?>(null) }

    val coveredTitles = remember(allScenarios) { allScenarios.map { it.second.title }.distinct() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "xray_bar") {
            ScenarioStripBar(
                items = allScenarios.map { it.second.id to it.second.title },
                selectedId = scenario.id,
                accent = colors.accentStrategy,
                isRu = isRu,
                generating = generateBusy,
                canEditCurrent = true,
                onSelect = { haptics.tick(); selectedId = it },
                onGenerateNew = { haptics.tick(); showGenerateSheet = true },
                onEditCurrent = {
                    haptics.tick()
                    val row = activeRow ?: CustomChallengeEntity(
                        moduleType = MOD_LIVE_XRAY,
                        subtype = "live",
                        title = scenario.title,
                        payloadJson = ArgumentationAiClient.encodeLiveXRay(scenario)
                    )
                    editingTarget = row to scenario
                }
            )
        }

        item(key = "xray_card") {
            NoesisCard(
                containerColor = colors.surface1,
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (scenario.context.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = scenario.context,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isRu) "Нажми на любую фразу — ИИ разберёт её:" else "Tap any sentence to analyze with AI:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentStrategy,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    scenario.clauses.forEachIndexed { idx, clause ->
                        val isSel = selectedClauseIdx == idx
                        val verdict = verdicts[idx]
                        val borderCol = when {
                            verdict != null && verdict.isManipulation -> colors.danger.copy(alpha = 0.65f)
                            verdict != null && !verdict.isManipulation -> colors.accentChess.copy(alpha = 0.6f)
                            isSel -> colors.accentStrategy
                            else -> colors.borderSubtle
                        }
                        val bgCol = when {
                            isSel -> colors.accentStrategy.copy(alpha = 0.14f)
                            verdict != null && verdict.isManipulation -> colors.danger.copy(alpha = 0.08f)
                            verdict != null -> colors.accentChess.copy(alpha = 0.08f)
                            else -> colors.surface2
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgCol)
                                .border(if (isSel) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(12.dp))
                                .clickable { haptics.tick(); selectedClauseIdx = idx; errorMsg = null }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            verdict != null && verdict.isManipulation -> colors.danger
                                            verdict != null -> colors.accentChess
                                            isSel -> colors.accentStrategy
                                            else -> colors.textTertiary.copy(alpha = 0.45f)
                                        }
                                    )
                            )
                            Text(
                                text = clause,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                lineHeight = 21.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        val activeIdx = selectedClauseIdx
        if (activeIdx != null && activeIdx in scenario.clauses.indices) {
            val clauseText = scenario.clauses[activeIdx]
            val currentVerdict = verdicts[activeIdx]

            item(key = "xray_analyze_box") {
                NoesisCard(
                    containerColor = colors.surface1,
                    borderColor = colors.accentStrategy.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "«$clauseText»",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = userNote,
                            onValueChange = { next -> userNote = autoCapitalizeFirstChar(userNote, next) },
                            label = { Text(if (isRu) "В чём уловка / что сказать (по желанию)" else "Your hypothesis (optional)") },
                            keyboardOptions = NoesisSentenceKeyboardOptions,
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.weight(1f)
                        )
                        SpeechMicButton(
                            localeTag = settings.effectiveAiLocaleTag(),
                            accent = colors.accentStrategy,
                            isRu = isRu,
                            onResult = { spoken ->
                                userNote = if (userNote.isBlank()) spoken else "${userNote.trim()} $spoken"
                            },
                            onUnavailable = { errorMsg = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    NoesisPrimaryButton(
                        text = if (checkingBusy) (if (isRu) "ИИ анализирует..." else "Analyzing...")
                        else (if (isRu) "Разобрать фразу с ИИ" else "Analyze With AI"),
                        icon = Icons.Rounded.AutoAwesome,
                        containerColor = colors.accentStrategy,
                        contentColor = colors.onAccent,
                        enabled = !checkingBusy,
                        onClick = {
                            checkingBusy = true
                            errorMsg = null
                            scope.launch {
                                val res = ArgumentationAiClient.analyzeLiveXRayClause(
                                    settings = settings,
                                    scenarioContext = scenario.context,
                                    fullText = scenario.clauses.joinToString(" "),
                                    selectedClause = clauseText,
                                    userNote = userNote,
                                    isRussian = isRu
                                )
                                checkingBusy = false
                                res.onSuccess { v ->
                                    verdicts[activeIdx] = v
                                    if (v.isManipulation) haptics.unlock() else haptics.confirm()
                                }.onFailure { err ->
                                    errorMsg = err.message ?: "Error"
                                    haptics.error()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMsg != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                    }

                    if (currentVerdict != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        NoesisDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        val badgeColor = if (currentVerdict.isManipulation) colors.danger else colors.accentChess
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(badgeColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = currentVerdict.tacticName.ifBlank {
                                    if (currentVerdict.isManipulation) (if (isRu) "Манипуляция" else "Manipulation")
                                    else (if (isRu) "Чистая позиция" else "Clean Statement")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isRu) "ПОЧЕМУ ТАК" else "WHY IT MATTERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = currentVerdict.whyExplanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            lineHeight = 21.sp
                        )

                        if (currentVerdict.behavioralGuidance.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isRu) "КАК СЕБЯ ПОВЕСТИ И НА ЧТО УКАЗАТЬ" else "HOW TO ACT & WHAT TO POINT OUT",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accentStrategy,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = currentVerdict.behavioralGuidance,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGenerateSheet) {
        AiScenarioGeneratorSheet(
            title = if (isRu) "Новый текст для Рентгена" else "New X-Ray Scenario",
            hint = if (isRu) "Тема: переговоры, давление руководства, бытовая манипуляция..." else "Topic: negotiation, workplace pressure, manipulation...",
            isRu = isRu,
            busy = generateBusy,
            error = errorMsg,
            onDismiss = { if (!generateBusy) showGenerateSheet = false },
            onGenerate = { topic ->
                generateBusy = true
                errorMsg = null
                scope.launch {
                    val res = ArgumentationAiClient.generateLiveXRayScenario(settings, topic, coveredTitles, isRu)
                    generateBusy = false
                    res.onSuccess { generated ->
                        val row = CustomChallengeEntity(
                            moduleType = MOD_LIVE_XRAY,
                            subtype = "live",
                            title = generated.title,
                            payloadJson = ArgumentationAiClient.encodeLiveXRay(generated)
                        )
                        repository.saveCustomChallenge(row)
                        selectedId = generated.id
                        showGenerateSheet = false
                        haptics.confirm()
                    }.onFailure { err ->
                        errorMsg = err.message ?: "Error"
                        haptics.error()
                    }
                }
            }
        )
    }

    editingTarget?.let { (row, item) ->
        SimpleTwoFieldEditorSheet(
            sheetTitle = if (isRu) "Редактировать сценарий" else "Edit Scenario",
            field1Label = if (isRu) "Название" else "Title",
            field1Init = item.title,
            field2Label = if (isRu) "Фразы (по 1 предложению на строку)" else "Sentences (1 per line)",
            field2Init = item.clauses.joinToString("\n"),
            isRu = isRu,
            onDismiss = { editingTarget = null },
            onDelete = if (row.id > 0L) {
                {
                    editingTarget = null
                    deleteConfirmRow = row
                }
            } else null,
            onSave = { newTitle, newBody ->
                val clauses = newBody.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
                val updatedItem = item.copy(title = newTitle.trim(), clauses = clauses)
                editingTarget = null
                scope.launch {
                    repository.saveCustomChallenge(
                        row.copy(
                            title = updatedItem.title,
                            payloadJson = ArgumentationAiClient.encodeLiveXRay(updatedItem)
                        )
                    )
                    selectedId = updatedItem.id
                    haptics.confirm()
                }
            }
        )
    }

    deleteConfirmRow?.let { row ->
        AlertDialog(
            onDismissRequest = { deleteConfirmRow = null },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Удалить сценарий?" else "Delete Scenario?", color = colors.textPrimary) },
            text = { Text(row.title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val toDel = row
                    deleteConfirmRow = null
                    scope.launch { repository.deleteCustomChallenge(toDel) }
                }) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmRow = null }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }
}

private data class LiveSparringEntry(
    val isUser: Boolean,
    val text: String,
    val critique: String = "",
    val strongerMove: String = "",
    val delta: Int = 0
)

@Composable
private fun LiveSparringTab(
    repository: CognitiveRepository,
    settings: UserSettings,
    savedRows: List<CustomChallengeEntity>,
    isRu: Boolean
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val savedItems = remember(savedRows) {
        savedRows.mapNotNull { row ->
            ArgumentationAiClient.decodeLiveSparring(row.payloadJson)?.let { row to it }
        }
    }
    val starter = remember(isRu) { starterLiveSparring(isRu) }
    val allScenarios = remember(savedItems, starter) {
        if (savedItems.isEmpty()) listOf(null to starter) else savedItems
    }

    var selectedId by remember { mutableStateOf(allScenarios.first().second.id) }
    val activePair = allScenarios.firstOrNull { it.second.id == selectedId } ?: allScenarios.first()
    val activeRow = activePair.first
    val scenario = activePair.second

    LaunchedEffect(allScenarios.size) {
        if (allScenarios.none { it.second.id == selectedId }) {
            selectedId = allScenarios.first().second.id
        }
    }

    var initiative by remember(scenario.id) { mutableIntStateOf(50) }
    var turnCount by remember(scenario.id) { mutableIntStateOf(1) }
    var entries by remember(scenario.id) {
        mutableStateOf(listOf(LiveSparringEntry(isUser = false, text = scenario.opponentFirstLine)))
    }
    var draftInput by remember(scenario.id) { mutableStateOf("") }
    var sendBusy by remember(scenario.id) { mutableStateOf(false) }
    var errorMsg by remember(scenario.id) { mutableStateOf<String?>(null) }

    var showGenerateSheet by remember { mutableStateOf(false) }
    var generateBusy by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<Pair<CustomChallengeEntity, LiveSparringOpening>?>(null) }
    var deleteConfirmRow by remember { mutableStateOf<CustomChallengeEntity?>(null) }

    val coveredTitles = remember(allScenarios) { allScenarios.map { it.second.title }.distinct() }

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScenarioStripBar(
                items = allScenarios.map { it.second.id to it.second.title },
                selectedId = scenario.id,
                accent = colors.accentFocus,
                isRu = isRu,
                generating = generateBusy,
                canEditCurrent = true,
                onSelect = { haptics.tick(); selectedId = it },
                onGenerateNew = { haptics.tick(); showGenerateSheet = true },
                onEditCurrent = {
                    haptics.tick()
                    val row = activeRow ?: CustomChallengeEntity(
                        moduleType = MOD_LIVE_SPARRING,
                        subtype = "live",
                        title = scenario.title,
                        payloadJson = ArgumentationAiClient.encodeLiveSparring(scenario)
                    )
                    editingTarget = row to scenario
                }
            )

            // Compact Initiative Meter
            val initCol = when {
                initiative >= 60 -> colors.accentChess
                initiative >= 40 -> colors.accentFocus
                else -> colors.danger
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface1)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRu) "Инициатива" else "Initiative",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surface3)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(initiative.coerceIn(0, 100) / 100f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(initCol)
                    )
                }
                Text(
                    text = "$initiative%",
                    style = NoesisTextStyles.TabularMetric,
                    color = initCol,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = {
                        haptics.tick()
                        initiative = 50
                        turnCount = 1
                        entries = listOf(LiveSparringEntry(isUser = false, text = scenario.opponentFirstLine))
                        errorMsg = null
                    },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (scenario.context.isNotBlank()) {
                item(key = "spar_ctx") {
                    Text(
                        text = scenario.context,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            itemsIndexed(entries) { _, item ->
                NoesisCard(
                    containerColor = if (item.isUser) colors.accentStrategy.copy(alpha = 0.11f) else colors.surface1,
                    borderColor = if (item.isUser) colors.accentStrategy.copy(alpha = 0.4f) else colors.borderSubtle,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (item.isUser) (if (isRu) "ТЫ / ТВОЙ ХОД" else "YOUR MOVE") else (if (isRu) "ОППОНЕНТ" else "OPPONENT"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.isUser) colors.accentStrategy else colors.accentFocus,
                            fontWeight = FontWeight.Bold
                        )
                        if (!item.isUser && item.delta != 0) {
                            val dCol = if (item.delta > 0) colors.accentChess else colors.danger
                            Text(
                                text = if (item.delta > 0) "+${item.delta}" else "${item.delta}",
                                style = NoesisTextStyles.TabularMetric,
                                color = dCol,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        lineHeight = 21.sp
                    )
                    if (item.critique.isNotBlank() || item.strongerMove.isNotBlank()) {
                        NoesisDivider(modifier = Modifier.padding(vertical = 8.dp))
                        if (item.critique.isNotBlank()) {
                            Text(
                                text = item.critique,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                lineHeight = 19.sp
                            )
                        }
                        if (item.strongerMove.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = (if (isRu) "Сильнее: " else "Stronger: ") + item.strongerMove,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.accentFocus,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }

        if (errorMsg != null) {
            Text(
                text = errorMsg!!,
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        // Composer Row: Supports Text OR Behavioral Description + Voice Mic
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface1)
                .border(1.dp, colors.borderSubtle)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draftInput,
                onValueChange = { next -> draftInput = autoCapitalizeFirstChar(draftInput, next) },
                placeholder = {
                    Text(
                        text = if (isRu) "Ответ или как себя повести..." else "Reply or describe your move...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                keyboardOptions = NoesisSentenceKeyboardOptions,
                minLines = 1,
                maxLines = 4,
                modifier = Modifier.weight(1f)
            )
            SpeechMicButton(
                localeTag = settings.effectiveAiLocaleTag(),
                accent = colors.accentFocus,
                isRu = isRu,
                onResult = { spoken ->
                    draftInput = if (draftInput.isBlank()) spoken else "${draftInput.trim()} $spoken"
                },
                onUnavailable = { errorMsg = it }
            )
            IconButton(
                enabled = !sendBusy && draftInput.trim().isNotEmpty(),
                onClick = {
                    val userText = draftInput.trim()
                    draftInput = ""
                    errorMsg = null
                    sendBusy = true
                    val hist = entries.map { (if (it.isUser) "user" else "opponent") to it.text }
                    entries = entries + LiveSparringEntry(isUser = true, text = userText)
                    scope.launch {
                        val res = ArgumentationAiClient.runFreeSparringTurn(
                            settings = settings,
                            scenarioTitle = scenario.title,
                            scenarioContext = scenario.context,
                            history = hist,
                            userReply = userText,
                            currentInitiative = initiative,
                            turnNumber = turnCount,
                            isRussian = isRu
                        )
                        sendBusy = false
                        res.onSuccess { turn ->
                            initiative = (initiative + turn.initiativeDelta).coerceIn(0, 100)
                            turnCount += 1
                            entries = entries + LiveSparringEntry(
                                isUser = false,
                                text = turn.opponentReply,
                                critique = turn.tacticalCritique,
                                strongerMove = turn.strongerAlternative,
                                delta = turn.initiativeDelta
                            )
                            if (turn.initiativeDelta >= 0) haptics.confirm() else haptics.tick()
                        }.onFailure { err ->
                            errorMsg = err.message ?: "Error"
                            haptics.error()
                        }
                    }
                },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (!sendBusy && draftInput.trim().isNotEmpty()) colors.accentFocus else colors.surface2)
            ) {
                if (sendBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accentFocus)
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = if (draftInput.trim().isNotEmpty()) colors.onAccent else colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showGenerateSheet) {
        AiScenarioGeneratorSheet(
            title = if (isRu) "Новый спарринг с ИИ" else "New AI Sparring",
            hint = if (isRu) "Тема: зарплата, манипуляция временем, конфликт интересов..." else "Topic: salary talk, guilt-tripping, leverage conflict...",
            isRu = isRu,
            busy = generateBusy,
            error = errorMsg,
            onDismiss = { if (!generateBusy) showGenerateSheet = false },
            onGenerate = { topic ->
                generateBusy = true
                errorMsg = null
                scope.launch {
                    val res = ArgumentationAiClient.generateLiveSparringOpening(settings, topic, coveredTitles, isRu)
                    generateBusy = false
                    res.onSuccess { generated ->
                        val row = CustomChallengeEntity(
                            moduleType = MOD_LIVE_SPARRING,
                            subtype = "live",
                            title = generated.title,
                            payloadJson = ArgumentationAiClient.encodeLiveSparring(generated)
                        )
                        repository.saveCustomChallenge(row)
                        selectedId = generated.id
                        showGenerateSheet = false
                        haptics.confirm()
                    }.onFailure { err ->
                        errorMsg = err.message ?: "Error"
                        haptics.error()
                    }
                }
            }
        )
    }

    editingTarget?.let { (row, item) ->
        SimpleTwoFieldEditorSheet(
            sheetTitle = if (isRu) "Редактировать спарринг" else "Edit Sparring",
            field1Label = if (isRu) "Название" else "Title",
            field1Init = item.title,
            field2Label = if (isRu) "Первая реплика оппонента" else "Opponent Opening Line",
            field2Init = item.opponentFirstLine,
            isRu = isRu,
            onDismiss = { editingTarget = null },
            onDelete = if (row.id > 0L) {
                {
                    editingTarget = null
                    deleteConfirmRow = row
                }
            } else null,
            onSave = { newTitle, newOpening ->
                val updated = item.copy(title = newTitle.trim(), opponentFirstLine = newOpening.trim())
                editingTarget = null
                scope.launch {
                    repository.saveCustomChallenge(
                        row.copy(
                            title = updated.title,
                            payloadJson = ArgumentationAiClient.encodeLiveSparring(updated)
                        )
                    )
                    selectedId = updated.id
                    haptics.confirm()
                }
            }
        )
    }

    deleteConfirmRow?.let { row ->
        AlertDialog(
            onDismissRequest = { deleteConfirmRow = null },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Удалить спарринг?" else "Delete Sparring?", color = colors.textPrimary) },
            text = { Text(row.title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val toDel = row
                    deleteConfirmRow = null
                    scope.launch { repository.deleteCustomChallenge(toDel) }
                }) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmRow = null }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun LiveSteelmanTab(
    repository: CognitiveRepository,
    settings: UserSettings,
    savedRows: List<CustomChallengeEntity>,
    isRu: Boolean
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val savedItems = remember(savedRows) {
        savedRows.mapNotNull { row ->
            ArgumentationAiClient.decodeLiveSteelman(row.payloadJson)?.let { row to it }
        }
    }
    val starter = remember(isRu) { starterLiveSteelman(isRu) }
    val allScenarios = remember(savedItems, starter) {
        if (savedItems.isEmpty()) listOf(null to starter) else savedItems
    }

    var selectedId by remember { mutableStateOf(allScenarios.first().second.id) }
    val activePair = allScenarios.firstOrNull { it.second.id == selectedId } ?: allScenarios.first()
    val activeRow = activePair.first
    val scenario = activePair.second

    LaunchedEffect(allScenarios.size) {
        if (allScenarios.none { it.second.id == selectedId }) {
            selectedId = allScenarios.first().second.id
        }
    }

    var userSteelman by remember(scenario.id) { mutableStateOf("") }
    var userVulnerability by remember(scenario.id) { mutableStateOf("") }
    var evalBusy by remember(scenario.id) { mutableStateOf(false) }
    var verdict by remember(scenario.id) { mutableStateOf<AiSteelmanVerdict?>(null) }
    var errorMsg by remember(scenario.id) { mutableStateOf<String?>(null) }

    var showGenerateSheet by remember { mutableStateOf(false) }
    var generateBusy by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<Pair<CustomChallengeEntity, LiveSteelmanPrompt>?>(null) }
    var deleteConfirmRow by remember { mutableStateOf<CustomChallengeEntity?>(null) }

    val coveredTitles = remember(allScenarios) { allScenarios.map { it.second.title }.distinct() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "steel_bar") {
            ScenarioStripBar(
                items = allScenarios.map { it.second.id to it.second.title },
                selectedId = scenario.id,
                accent = colors.accentMemory,
                isRu = isRu,
                generating = generateBusy,
                canEditCurrent = true,
                onSelect = { haptics.tick(); selectedId = it },
                onGenerateNew = { haptics.tick(); showGenerateSheet = true },
                onEditCurrent = {
                    haptics.tick()
                    val row = activeRow ?: CustomChallengeEntity(
                        moduleType = MOD_LIVE_STEELMAN,
                        subtype = "live",
                        title = scenario.title,
                        payloadJson = ArgumentationAiClient.encodeLiveSteelman(scenario)
                    )
                    editingTarget = row to scenario
                }
            )
        }

        item(key = "steel_thesis") {
            NoesisCard(
                containerColor = colors.surface1,
                borderColor = colors.accentMemory.copy(alpha = 0.35f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = if (isRu) "ТЕЗИС ОППОНЕНТА" else "OPPONENT THESIS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentMemory,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = scenario.opponentThesis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    lineHeight = 23.sp
                )
            }
        }

        item(key = "steel_inputs") {
            NoesisCard(
                containerColor = colors.surface1,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = userSteelman,
                        onValueChange = { next -> userSteelman = autoCapitalizeFirstChar(userSteelman, next) },
                        label = { Text(if (isRu) "Сильная версия позиции оппонента" else "Strongest version of their view") },
                        keyboardOptions = NoesisSentenceKeyboardOptions,
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.weight(1f)
                    )
                    SpeechMicButton(
                        localeTag = settings.effectiveAiLocaleTag(),
                        accent = colors.accentMemory,
                        isRu = isRu,
                        onResult = { spoken ->
                            userSteelman = if (userSteelman.isBlank()) spoken else "${userSteelman.trim()} $spoken"
                        },
                        onUnavailable = { errorMsg = it }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OutlinedTextField(
                        value = userVulnerability,
                        onValueChange = { next -> userVulnerability = autoCapitalizeFirstChar(userVulnerability, next) },
                        label = { Text(if (isRu) "Главная уязвимость / как повести себя" else "Core vulnerability / counter-move") },
                        keyboardOptions = NoesisSentenceKeyboardOptions,
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.weight(1f)
                    )
                    SpeechMicButton(
                        localeTag = settings.effectiveAiLocaleTag(),
                        accent = colors.accentMemory,
                        isRu = isRu,
                        onResult = { spoken ->
                            userVulnerability = if (userVulnerability.isBlank()) spoken else "${userVulnerability.trim()} $spoken"
                        },
                        onUnavailable = { errorMsg = it }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                NoesisPrimaryButton(
                    text = if (evalBusy) (if (isRu) "ИИ проверяет..." else "Evaluating...")
                    else (if (isRu) "Разобрать с ИИ" else "Evaluate With AI"),
                    icon = Icons.Rounded.AutoAwesome,
                    containerColor = colors.accentMemory,
                    contentColor = colors.onAccent,
                    enabled = !evalBusy && userSteelman.trim().length >= 8 && userVulnerability.trim().length >= 6,
                    onClick = {
                        evalBusy = true
                        errorMsg = null
                        scope.launch {
                            val res = ArgumentationAiClient.evaluateFreeSteelman(
                                settings = settings,
                                thesis = scenario.opponentThesis,
                                userSteelman = userSteelman.trim(),
                                userVulnerability = userVulnerability.trim(),
                                isRussian = isRu
                            )
                            evalBusy = false
                            res.onSuccess { v ->
                                verdict = v
                                haptics.unlock()
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Error"
                                haptics.error()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                }
            }
        }

        verdict?.let { v ->
            item(key = "steel_verdict") {
                val scoreCol = if (v.honestyScore >= 75) colors.accentChess else if (v.honestyScore >= 50) colors.accentStrategy else colors.danger
                NoesisCard(
                    containerColor = colors.surface1,
                    borderColor = scoreCol.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRu) "Честность разбора" else "Intellectual Honesty",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${v.honestyScore}/100",
                            style = NoesisTextStyles.TabularMetric.copy(fontSize = 18.sp),
                            color = scoreCol,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (v.slippedIntoStrawman) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isRu) "Замечено упрощение позиции оппонента (strawman)" else "Subtle strawman detected",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warning,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(v.critique, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, lineHeight = 21.sp)
                    NoesisDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text(if (isRu) "СИЛЬНЕЙШИЙ STEELMAN" else "MASTER STEELMAN", style = MaterialTheme.typography.labelSmall, color = colors.accentMemory, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(v.masterSteelman, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, lineHeight = 19.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(if (isRu) "ТОЧКА УЯЗВИМОСТИ" else "STRUCTURAL FLAW", style = MaterialTheme.typography.labelSmall, color = colors.accentChess, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(v.masterVulnerability, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, lineHeight = 19.sp)
                }
            }
        }
    }

    if (showGenerateSheet) {
        AiScenarioGeneratorSheet(
            title = if (isRu) "Новый тезис для Steelman" else "New Steelman Thesis",
            hint = if (isRu) "Тема: удалёнка, жёсткий менеджмент, выбор приоритетов..." else "Topic: leadership, risk tradeoffs, incentives...",
            isRu = isRu,
            busy = generateBusy,
            error = errorMsg,
            onDismiss = { if (!generateBusy) showGenerateSheet = false },
            onGenerate = { topic ->
                generateBusy = true
                errorMsg = null
                scope.launch {
                    val res = ArgumentationAiClient.generateLiveSteelmanPrompt(settings, topic, coveredTitles, isRu)
                    generateBusy = false
                    res.onSuccess { generated ->
                        val row = CustomChallengeEntity(
                            moduleType = MOD_LIVE_STEELMAN,
                            subtype = "live",
                            title = generated.title,
                            payloadJson = ArgumentationAiClient.encodeLiveSteelman(generated)
                        )
                        repository.saveCustomChallenge(row)
                        selectedId = generated.id
                        showGenerateSheet = false
                        haptics.confirm()
                    }.onFailure { err ->
                        errorMsg = err.message ?: "Error"
                        haptics.error()
                    }
                }
            }
        )
    }

    editingTarget?.let { (row, item) ->
        SimpleTwoFieldEditorSheet(
            sheetTitle = if (isRu) "Редактировать тезис" else "Edit Thesis",
            field1Label = if (isRu) "Название" else "Title",
            field1Init = item.title,
            field2Label = if (isRu) "Позиция оппонента" else "Opponent Thesis",
            field2Init = item.opponentThesis,
            isRu = isRu,
            onDismiss = { editingTarget = null },
            onDelete = if (row.id > 0L) {
                {
                    editingTarget = null
                    deleteConfirmRow = row
                }
            } else null,
            onSave = { newTitle, newThesis ->
                val updated = item.copy(title = newTitle.trim(), opponentThesis = newThesis.trim())
                editingTarget = null
                scope.launch {
                    repository.saveCustomChallenge(
                        row.copy(
                            title = updated.title,
                            payloadJson = ArgumentationAiClient.encodeLiveSteelman(updated)
                        )
                    )
                    selectedId = updated.id
                    haptics.confirm()
                }
            }
        )
    }

    deleteConfirmRow?.let { row ->
        AlertDialog(
            onDismissRequest = { deleteConfirmRow = null },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Удалить тезис?" else "Delete Thesis?", color = colors.textPrimary) },
            text = { Text(row.title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val toDel = row
                    deleteConfirmRow = null
                    scope.launch { repository.deleteCustomChallenge(toDel) }
                }) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmRow = null }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiScenarioGeneratorSheet(
    title: String,
    hint: String,
    isRu: Boolean,
    busy: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onGenerate: (topic: String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var topic by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = topic,
                onValueChange = { next -> topic = autoCapitalizeFirstChar(topic, next) },
                label = { Text(if (isRu) "Тема (необязательно)" else "Topic (optional)") },
                placeholder = { Text(hint) },
                keyboardOptions = NoesisSentenceKeyboardOptions,
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Text(error, style = MaterialTheme.typography.bodySmall, color = colors.danger)
            }
            NoesisPrimaryButton(
                text = if (busy) (if (isRu) "ИИ создаёт сценарий..." else "Generating...") else (if (isRu) "Сгенерировать" else "Generate"),
                icon = Icons.Rounded.AutoAwesome,
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                enabled = !busy,
                onClick = { onGenerate(topic) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleTwoFieldEditorSheet(
    sheetTitle: String,
    field1Label: String,
    field1Init: String,
    field2Label: String,
    field2Init: String,
    isRu: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (String, String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var f1 by remember(field1Init) { mutableStateOf(field1Init) }
    var f2 by remember(field2Init) { mutableStateOf(field2Init) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(sheetTitle, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(20.dp))
                    }
                }
            }
            OutlinedTextField(
                value = f1,
                onValueChange = { next -> f1 = autoCapitalizeFirstChar(f1, next) },
                label = { Text(field1Label) },
                keyboardOptions = NoesisSentenceKeyboardOptions,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = f2,
                onValueChange = { next -> f2 = autoCapitalizeFirstChar(f2, next) },
                label = { Text(field2Label) },
                keyboardOptions = NoesisSentenceKeyboardOptions,
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )
            NoesisPrimaryButton(
                text = if (isRu) "Сохранить" else "Save",
                icon = Icons.Rounded.Check,
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                enabled = f1.trim().isNotBlank() && f2.trim().isNotBlank(),
                onClick = { onSave(f1, f2) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun starterLiveXRay(isRu: Boolean): LiveXRayScenario = if (isRu) {
    LiveXRayScenario(
        id = "starter_xray_ru",
        title = "Срочная переделка сметы",
        context = "Партнёр пишет за час до сдачи проекта, перекладывая ответственность.",
        clauses = listOf(
            "Я посмотрел финальные материалы — клиент ожидает совершенно другой акцент.",
            "Все в команде уже согласились с моей правкой, только ты задерживаешь релиз.",
            "Либо ты переделаешь три блока сегодня ночью, либо придётся объяснять заказчику срыв лично.",
            "Я сам всегда прикрывал твои участки без лишних вопросов, когда тебе было нужно.",
            "К утру нужна обновлённая версия на согласование."
        )
    )
} else {
    LiveXRayScenario(
        id = "starter_xray_en",
        title = "Last-Minute Scope Shift",
        context = "A partner messages an hour before deadline trying to shift blame and extra work.",
        clauses = listOf(
            "I reviewed the final deck and the client clearly expects a different angle.",
            "Everyone else already signed off on my edits, so your section is holding up launch.",
            "Either you rewrite these three sections tonight, or you explain the delay tomorrow.",
            "I always covered your part silently whenever you needed extra time before.",
            "Send the updated draft by morning."
        )
    )
}

private fun starterLiveSparring(isRu: Boolean): LiveSparringOpening = if (isRu) {
    LiveSparringOpening(
        id = "starter_sparring_ru",
        title = "Перенос условий в последний момент",
        context = "Заказчик пытается расширить объём работ за ту же оплату, давя на лояльность.",
        opponentFirstLine = "Слушай, там пара мелких доработок появилась. Для тебя это пустяк на час, сделаешь в рамках текущей суммы? А то мне начинает казаться, что тебе безразличен результат."
    )
} else {
    LiveSparringOpening(
        id = "starter_sparring_en",
        title = "Late Scope Creep Pressure",
        context = "A client asks for extra deliverables for free while subtly questioning your commitment.",
        opponentFirstLine = "Look, it's just two small additions. That'll take you barely an hour under the current budget, right? Otherwise it feels like you don't really care about how this turns out."
    )
}

private fun starterLiveSteelman(isRu: Boolean): LiveSteelmanPrompt = if (isRu) {
    LiveSteelmanPrompt(
        id = "starter_steelman_ru",
        title = "Жёсткий контроль вместо автономии",
        opponentThesis = "В критическом проекте свобода без ежедневного микро-контроля порождает скрытые провалы: жесткие отчёты утром и вечером спасают сроки надёжнее любого доверия."
    )
} else {
    LiveSteelmanPrompt(
        id = "starter_steelman_en",
        title = "Tight Control Over Autonomy",
        opponentThesis = "On high-stakes projects, unstructured autonomy breeds silent delays: twice-daily check-ins protect delivery more reliably than trust alone."
    )
}
