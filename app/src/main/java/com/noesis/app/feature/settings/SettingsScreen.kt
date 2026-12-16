package com.noesis.app.feature.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.noesis.app.core.AiAppProvider
import com.noesis.app.core.LauncherIconManager
import com.noesis.app.core.LauncherIconStyle
import com.noesis.app.core.MusicProvider
import com.noesis.app.core.MotivationLibrary
import com.noesis.app.core.designsystem.MotivationPosterCard
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisFluidSlider
import com.noesis.app.core.designsystem.NoesisFontMode
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSegmentedTabs
import com.noesis.app.core.designsystem.NoesisSentenceKeyboardOptions
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeMode
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.NoesisTopBar
import com.noesis.app.core.designsystem.SectionHeader
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.paletteForTheme
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.core.security.BlockerGuardDialog
import com.noesis.app.core.security.BlockerPasswordGuard
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.FullBackupManager
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.local.WeekdaySchedule
import com.noesis.app.data.remote.ByokLlmClient
import com.noesis.app.gatekeeper.GatekeeperPermissions
import com.noesis.app.gatekeeper.GrayscaleEnforcer
import com.noesis.app.gatekeeper.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Full bilingual (RU + EN) Settings screen:
 * - FREE (zero password): AI API, 5 Themes, 5 Switchable App Icons, 3 Fonts, Language, UTC,
 *   Haptics, Routine Default Checked, Show/Hide Tabs (Faces / Chess / Browser + AdBlock),
 *   Music & AI App choices, Editable Motivation Quotes + Guide, Today's Breather, Auto-Backup & Export.
 * - GUARDED BY ANTI-IMPULSE LOCK (once enabled): Guard key management, Per-Weekday Free Hours,
 *   Weekly Breather quota, Configurable Vacation days/duration, and Backup Import.
 */
@Composable
fun SettingsScreen(
    repository: CognitiveRepository,
    onBack: () -> Unit,
    onOpenFieldOpsManager: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())

    var baseUrlDraft by remember { mutableStateOf(settings.byokBaseUrl) }
    var apiKeyDraft by remember { mutableStateOf(settings.byokApiKey) }
    var modelDraft by remember { mutableStateOf(settings.byokModel) }
    var customQuotesDraft by remember { mutableStateOf(settings.customMotivationQuotesRaw) }
    var showApiKey by remember { mutableStateOf(false) }
    var initDone by remember { mutableStateOf(false) }

    LaunchedEffect(settings.byokBaseUrl, settings.byokApiKey, settings.byokModel, settings.customMotivationQuotesRaw) {
        if (!initDone) {
            baseUrlDraft = settings.byokBaseUrl
            apiKeyDraft = settings.byokApiKey
            modelDraft = settings.byokModel
            customQuotesDraft = settings.customMotivationQuotesRaw
            initDone = true
        }
    }

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    var selectedWeekdayEdit by remember { mutableIntStateOf(1) } // 1=Mon..7=Sun
    var showChangeKeyDialog by remember { mutableStateOf(false) }
    var showScreenTimeExtraDialog by remember { mutableStateOf(false) }
    var showGrayscaleAppsDialog by remember { mutableStateOf(false) }
    var pendingGuardedAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showGuardDialog by remember { mutableStateOf(false) }

    fun guarded(action: () -> Unit) {
        if (BlockerPasswordGuard.needsUnlock(settings)) {
            pendingGuardedAction = action
            showGuardDialog = true
        } else {
            action()
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val txt = FullBackupManager.exportFullBackupTxt(repository)
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(txt) }
                            ?: error("Cannot open file")
                    }
                }
                statusBanner = res.fold(
                    onSuccess = { if (isRu) "Полная память сохранена в .txt" else "Full backup saved (.txt)" },
                    onFailure = { "Export error: ${it.message}" }
                )
            }
        }
    }

    val pickAutoBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            scope.launch {
                repository.prefs.setAutoBackupConfig(true, uri.toString())
                FullBackupManager.writeRollingAutoBackup(context, repository)
                statusBanner = if (isRu) "Авто-бэкап привязан к выбранному файлу" else "Auto-backup linked to selected file"
            }
        }
    }

    val importTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error(if (isRu) "Не удалось прочитать файл" else "Cannot read file")
                        val mediaDir = java.io.File(context.filesDir, "note_media")
                        FullBackupManager.restoreFromTxt(raw, repository, mediaDir).getOrThrow()
                    }
                }
                res.onSuccess { msg ->
                    haptics.unlock()
                    initDone = false
                    statusBanner = msg
                }.onFailure { err ->
                    haptics.error()
                    statusBanner = "Import error: ${err.message}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
    ) {
        NoesisTopBar(title = strings.settingsTitle, accent = colors.accentStrategy, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (statusBanner != null) {
                item(key = "set_banner") {
                    NoesisCard(
                        containerColor = colors.accentStrategy.copy(alpha = 0.14f),
                        borderColor = colors.accentStrategy.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(statusBanner!!, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                }
            }

            // 1. AI Verifier API
            item(key = "set_ai") {
                SectionHeader(title = if (isRu) "Нейросеть (API для проверки)" else "AI Verifier API")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    OutlinedTextField(
                        value = baseUrlDraft,
                        onValueChange = { baseUrlDraft = it },
                        label = { Text(if (isRu) "Base URL (агрегатор / OpenAI / Gemini)" else "Base URL (Proxy / OpenAI / Gemini)") },
                        placeholder = { Text("https://api.openai.com/v1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = modelDraft,
                        onValueChange = { modelDraft = it },
                        label = { Text(if (isRu) "Модель (с поддержкой фото)" else "Model (vision-capable)") },
                        placeholder = { Text("claude-sonnet-4-5 / gpt-5 / gemini-2.5-pro") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text(if (isRu) "API Ключ" else "API Key") },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null, tint = colors.textSecondary)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallTemplateChip("OpenAI") { haptics.tick(); baseUrlDraft = "https://api.openai.com/v1" }
                        SmallTemplateChip("OpenRouter") { haptics.tick(); baseUrlDraft = "https://openrouter.ai/api/v1" }
                        SmallTemplateChip("Google AI") { haptics.tick(); baseUrlDraft = ByokLlmClient.GEMINI_BASE_URL }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        NoesisPrimaryButton(
                            text = strings.save,
                            containerColor = colors.accentStrategy,
                            contentColor = colors.onAccent,
                            onClick = {
                                haptics.confirm()
                                scope.launch {
                                    repository.prefs.updateByokConfig(true, baseUrlDraft, apiKeyDraft, modelDraft)
                                    statusBanner = if (isRu) "Настройки API сохранены" else "API settings saved"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        NoesisSecondaryButton(
                            text = if (testing) "..." else (if (isRu) "Проверить" else "Test"),
                            accent = colors.accentChess,
                            enabled = !testing,
                            onClick = {
                                haptics.tick()
                                testing = true
                                scope.launch {
                                    repository.prefs.updateByokConfig(true, baseUrlDraft, apiKeyDraft, modelDraft)
                                    val res = ByokLlmClient.testConnection(baseUrlDraft, apiKeyDraft, modelDraft)
                                    testing = false
                                    statusBanner = res.fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Text(
                        text = if (isRu) "Язык ответов нейросети" else "AI Response Language",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val aiLangs = listOf(
                            "auto" to (if (isRu) "Авто" else "Auto"),
                            "ru" to "Русский",
                            "en" to "English",
                            "de" to "Deutsch",
                            "es" to "Español",
                            "fr" to "Français"
                        )
                        aiLangs.forEach { (code, label) ->
                            val sel = settings.aiResponseLanguage == code
                            SmallChoiceChip(label, sel) {
                                haptics.tick()
                                scope.launch { repository.prefs.setAiResponseLanguage(code) }
                            }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Краткие пометки ИИ в отчёте" else "AI Smart Notes in Report", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Автоматически заполнять заметку" else "Auto-fill session summary", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.aiSmartNotesEnabled,
                            onCheckedChange = { enabled -> haptics.tick(); scope.launch { repository.prefs.setAiSmartNotesEnabled(enabled) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }
                }
            }

            // 2. Design, 5 Launcher Icons, Font, Language, UTC & Routine Default
            item(key = "set_appearance") {
                val sign = if (settings.utcOffsetHours >= 0) "+${settings.utcOffsetHours}" else "${settings.utcOffsetHours}"
                val liveNow = settings.nowZoned().format(DateTimeFormatter.ofPattern("HH:mm"))

                SectionHeader(title = if (isRu) "Оформление и иконка" else "Design & App Icon")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    Text(if (isRu) "Тема оформления" else "Theme", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    val themes = NoesisThemeMode.entries
                    val currentThemeMode = NoesisThemeMode.fromId(settings.themeMode)
                    val systemDark = isSystemInDarkTheme()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        themes.chunked(2).forEach { rowModes ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowModes.forEach { mode ->
                                    val active = currentThemeMode == mode
                                    val preview = remember(mode, systemDark) { paletteForTheme(mode, systemDark) }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                                            .border(
                                                if (active) 1.5.dp else 1.dp,
                                                if (active) colors.accentStrategy else colors.borderSubtle,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                haptics.tick()
                                                scope.launch {
                                                    repository.prefs.setThemeMode(mode.id)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(preview.bgVoid)
                                                .border(1.dp, preview.borderStrong, RoundedCornerShape(8.dp))
                                                .padding(horizontal = 5.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(preview.accentChess))
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(preview.accentStrategy))
                                        }
                                        Text(
                                            text = if (isRu) mode.labelRu else mode.labelEn,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) colors.accentStrategy else colors.textPrimary,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(if (isRu) "Иконка приложения" else "App Launcher Icon", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LauncherIconStyle.entries.forEach { iconStyle ->
                            val sel = settings.launcherIconAlias == iconStyle.id
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                                    .border(if (sel) 1.5.dp else 1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.confirm()
                                        LauncherIconManager.applyIcon(context, iconStyle.id)
                                        scope.launch {
                                            repository.prefs.setLauncherIconAlias(iconStyle.id)
                                            statusBanner = if (isRu) "Иконка обновлена (лаунчер обновит её через пару секунд)" else "Launcher icon updated"
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(iconStyle.bgPreview).border(1.dp, colors.borderStrong, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("N", color = iconStyle.accentPreview, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleSmall)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(if (isRu) iconStyle.labelRu else iconStyle.labelEn, style = MaterialTheme.typography.labelSmall, color = if (sel) colors.accentStrategy else colors.textSecondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val fonts = NoesisFontMode.entries
                    NoesisSegmentedTabs(
                        options = fonts.map { if (isRu) it.labelRu else it.labelEn },
                        selectedIndex = fonts.indexOf(NoesisFontMode.fromId(settings.fontMode)).coerceAtLeast(0),
                        onSelect = { idx ->
                            haptics.tick()
                            scope.launch { repository.prefs.setFontMode(fonts[idx].id); repository.syncGatekeeperRuntimeCache() }
                        },
                        accent = colors.accentStrategy
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    NoesisSegmentedTabs(
                        options = listOf("English", "Русский"),
                        selectedIndex = if (settings.language == "en") 0 else 1,
                        onSelect = { idx ->
                            haptics.tick()
                            scope.launch { repository.prefs.setLanguage(if (idx == 0) "en" else "ru"); repository.syncGatekeeperRuntimeCache() }
                        },
                        accent = colors.accentStrategy
                    )

                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Text(
                        text = if (isRu) "Язык ответов нейросети" else "AI Response Language",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val aiLangs = listOf(
                            "auto" to (if (isRu) "Авто" else "Auto"),
                            "ru" to "Русский",
                            "en" to "English",
                            "de" to "Deutsch",
                            "es" to "Español",
                            "fr" to "Français"
                        )
                        aiLangs.forEach { (code, label) ->
                            val sel = settings.aiResponseLanguage == code
                            SmallChoiceChip(label, sel) {
                                haptics.tick()
                                scope.launch { repository.prefs.setAiResponseLanguage(code) }
                            }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(strings.timezoneLabel, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("UTC$sign · $liveNow", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StepperButton("−") { haptics.tick(); scope.launch { repository.prefs.setUtcOffsetHours(settings.utcOffsetHours - 1); repository.syncGatekeeperRuntimeCache() } }
                            StepperButton("+") { haptics.tick(); scope.launch { repository.prefs.setUtcOffsetHours(settings.utcOffsetHours + 1); repository.syncGatekeeperRuntimeCache() } }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Рутина выполнена по умолчанию" else "Routine checked by default", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Отмечена каждый день, пока не снимешь" else "Pre-checked daily unless unchecked", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.routineDefaultChecked,
                            onCheckedChange = { enabled -> haptics.tick(); scope.launch { repository.prefs.setRoutineDefaultChecked(enabled) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Виброотклик" else "Haptics", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { scope.launch { repository.prefs.setHapticsEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }
                }
            }

            // 3. Modules, Tabs, Browser + AdBlock, Music & AI Providers (ALL FREE — NO PASSWORD!)
            item(key = "set_modules") {
                SectionHeader(title = if (isRu) "Модули и вкладки" else "Modules & Tabs")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Полевые миссии" else "Field Ops", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Практика в реальной жизни и Календарь" else "Real-world missions & Calendar log", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.showFieldOpsModule,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setShowFieldOpsModule(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentMemory)
                        )
                    }
                    if (settings.showFieldOpsModule) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isRu) "Вынести «Миссии» в нижнюю панель" else "Pin Field Ops to Bottom Bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Switch(
                                checked = settings.fieldOpsInBottomBar,
                                onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setFieldOpsInBottomBar(it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentMemory)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        NoesisSecondaryButton(
                            text = if (isRu) "Редактировать базу миссий / Сброс" else "Edit Missions Database / Reset",
                            accent = colors.accentMemory,
                            onClick = { haptics.tick(); onOpenFieldOpsManager() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Аргументация и фрейм" else "Argumentation & Frame", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Рентген текста, спарринг, Steelman" else "Text X-Ray, sparring & Steelman", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.showArgumentationModule,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setShowArgumentationModule(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }
                    if (settings.showArgumentationModule) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isRu) "Вынести «Спор» в нижнюю панель" else "Pin Frame to Bottom Bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Switch(
                                checked = settings.argumentationInBottomBar,
                                onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setArgumentationInBottomBar(it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                            )
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Калибровка прогнозов · доп." else "Forecast Calibration · Add-on", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Прогнозы, точность и разбор промахов" else "Forecasts, real hit-rate & audit", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.showCalibrationModule,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setShowCalibrationModule(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentFocus)
                        )
                    }
                    if (settings.showCalibrationModule) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isRu) "Вынести «Прогнозы» в нижнюю панель" else "Pin Odds to Bottom Bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Switch(
                                checked = settings.calibrationInBottomBar,
                                onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setCalibrationInBottomBar(it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentFocus)
                            )
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Вкладка «Заметки»" else "Notes Tab", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "При скрытии все заметки сохраняются" else "All saved notes stay preserved when hidden", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.showNotesModule,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setShowNotesModule(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Вкладка «Практика»" else "Practice Hub Tab", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Можно скрыть и вынести нужные модули отдельно" else "Can be hidden when modules are pinned individually", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.showPracticeHubInBar,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setShowPracticeHubInBar(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Вкладка «Лица»" else "Faces Tab", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Switch(
                            checked = settings.showFacesTab,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setShowFacesTab(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }
                    if (settings.showFacesTab) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isRu) "Вынести «Лица» в нижнюю панель" else "Pin Faces to Bottom Bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Switch(
                                checked = settings.facesInBottomBar,
                                onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setFacesInBottomBar(it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentEq)
                            )
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text(if (isRu) "Вкладка «Шахматы / Браузер»" else "Chess / Browser Tab", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    val webModes = listOf("chess", "browser", "hidden")
                    NoesisSegmentedTabs(
                        options = if (isRu) listOf("Шахматы", "Браузер", "Скрыть") else listOf("Chess", "Browser", "Hide"),
                        selectedIndex = webModes.indexOf(settings.webTabMode).coerceAtLeast(0),
                        onSelect = { idx -> haptics.tick(); scope.launch { repository.prefs.setWebTabMode(webModes[idx]) } },
                        accent = colors.accentStrategy
                    )
                    if (settings.webTabMode != "hidden") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isRu) "Блокировка рекламы (AdBlock)" else "Built-in AdBlock", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Switch(
                                checked = settings.webAdBlockEnabled,
                                onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setWebAdBlockEnabled(it) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                            )
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Вынести «Инструменты» в нижнюю панель" else "Pin Tools to Bottom Bar", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "ИИ-чаты, книги, приложения и музыка отдельной вкладкой" else "AI buttons, PDF books, apps & music as a dedicated tab", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.toolsInBottomBar,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setToolsInBottomBar(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                        )
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Карточка музыки (в Инструментах)" else "Music Card (in Tools)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Switch(
                            checked = settings.showMusicCard,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setMusicConfig(it, settings.musicProvider, settings.musicCustomPkg, settings.yandexMusicUrl) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }
                    if (settings.showMusicCard) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MusicProvider.entries.forEach { mp ->
                                val active = settings.musicConfigured && settings.musicProvider == mp.id
                                SmallChoiceChip(if (isRu) mp.labelRu else mp.labelEn, active) {
                                    haptics.tick()
                                    val prof = if (settings.manualProfileRoutingEnabled) settings.musicProfilePref else "auto"
                                    scope.launch { repository.prefs.setMusicChoice(true, mp.id, prof, settings.musicCustomPkg) }
                                }
                            }
                        }
                        if (settings.manualProfileRoutingEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val profOpts = if (isRu) listOf("auto" to "Профиль: Авто", "personal" to "Личный", "work" to "Work")
                                else listOf("auto" to "Profile: Auto", "personal" to "Personal", "work" to "Work")
                                profOpts.forEach { (pid, lbl) ->
                                    SmallChoiceChip(lbl, settings.musicProfilePref == pid) {
                                        haptics.tick()
                                        scope.launch { repository.prefs.setMusicChoice(true, settings.musicProvider, pid, settings.musicCustomPkg) }
                                    }
                                }
                            }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Кнопки ИИ-чатов (в Инструментах)" else "AI Chat Buttons (in Tools)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Switch(
                            checked = settings.showAiShortcutsSection,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setAiAppConfig(it, settings.defaultAiApp, settings.customAiPkg) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }
                    if (settings.showAiShortcutsSection) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiAppProvider.entries.forEach { ap ->
                                val active = settings.aiAppConfigured && settings.defaultAiApp == ap.id
                                SmallChoiceChip(ap.label, active) {
                                    haptics.tick()
                                    val prof = if (settings.manualProfileRoutingEnabled) settings.aiProfilePref else "auto"
                                    scope.launch { repository.prefs.setAiChoice(true, ap.id, prof, settings.customAiPkg) }
                                }
                            }
                        }
                        if (settings.manualProfileRoutingEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val profOpts = if (isRu) listOf("auto" to "Профиль: Авто", "personal" to "Личный", "work" to "Work")
                                else listOf("auto" to "Profile: Auto", "personal" to "Personal", "work" to "Work")
                                profOpts.forEach { (pid, lbl) ->
                                    SmallChoiceChip(lbl, settings.aiProfilePref == pid) {
                                        haptics.tick()
                                        scope.launch { repository.prefs.setAiChoice(true, settings.defaultAiApp, pid, settings.customAiPkg) }
                                    }
                                }
                            }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Выбор профиля запуска вручную" else "Manual Profile Routing (Work/Personal)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                text = if (isRu) "По умолчанию профиль выбирается автоматически" else "Automatic detection across profiles by default",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.manualProfileRoutingEnabled,
                            onCheckedChange = { haptics.tick(); scope.launch { repository.prefs.setManualProfileRoutingEnabled(it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRu) "Экранное время в Календаре" else "Screen Time in Calendar",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isRu) "Выкл. по умолчанию (чтобы не давило); данные тихо записываются в фоне"
                                else "Off by default; usage still logs quietly in the background",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = settings.showScreenTimeInCalendar,
                            onCheckedChange = { enabled ->
                                haptics.tick()
                                scope.launch { repository.prefs.setShowScreenTimeInCalendar(enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.accentFocus
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    NoesisSecondaryButton(
                        text = if (isRu) "Отслеживаемые приложения (+${settings.screenTimeExtraPkgsSet.size})"
                        else "Extra Tracked Apps (+${settings.screenTimeExtraPkgsSet.size})",
                        accent = colors.accentFocus,
                        onClick = { haptics.tick(); showScreenTimeExtraDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    val showPracticeTabNow = settings.showPracticeHubInBar && (
                        !settings.toolsInBottomBar ||
                            (settings.showFacesTab && !settings.facesInBottomBar) ||
                            (settings.showFieldOpsModule && !settings.fieldOpsInBottomBar) ||
                            (settings.showArgumentationModule && !settings.argumentationInBottomBar) ||
                            (settings.showCalibrationModule && !settings.calibrationInBottomBar) ||
                            settings.showArgumentationModule ||
                            settings.showCalibrationModule
                        )
                    val activeTabKeys = settings.bottomNavOrderList.filter { key ->
                        when (key) {
                            "focus" -> true
                            "planner" -> true
                            "faces" -> settings.showFacesTab && settings.facesInBottomBar
                            "chess" -> settings.webTabMode != "hidden"
                            "practice" -> showPracticeTabNow
                            "notes" -> settings.showNotesModule
                            "blocker" -> true
                            "field_ops" -> settings.showFieldOpsModule && settings.fieldOpsInBottomBar
                            "argumentation" -> settings.showArgumentationModule && settings.argumentationInBottomBar
                            "calibration" -> settings.showCalibrationModule && settings.calibrationInBottomBar
                            "tools" -> settings.toolsInBottomBar
                            else -> false
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRu) "Порядок нижней панели" else "Bottom Bar Order",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        IconButton(
                            onClick = {
                                haptics.tick()
                                scope.launch {
                                    repository.prefs.setBottomNavOrder(
                                        listOf("focus", "planner", "faces", "chess", "practice", "notes", "blocker", "field_ops", "argumentation", "calibration", "tools")
                                    )
                                }
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        activeTabKeys.forEachIndexed { idx, key ->
                            val lbl = bottomTabDisplayName(key, settings.webTabMode, isRu)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lbl, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            haptics.tick()
                                            val full = settings.bottomNavOrderList.toMutableList()
                                            val prevKey = activeTabKeys[idx - 1]
                                            val i1 = full.indexOf(key)
                                            val i2 = full.indexOf(prevKey)
                                            if (i1 >= 0 && i2 >= 0) {
                                                full[i1] = prevKey
                                                full[i2] = key
                                                scope.launch { repository.prefs.setBottomNavOrder(full) }
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = if (idx > 0) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = idx < activeTabKeys.lastIndex,
                                        onClick = {
                                            haptics.tick()
                                            val full = settings.bottomNavOrderList.toMutableList()
                                            val nextKey = activeTabKeys[idx + 1]
                                            val i1 = full.indexOf(key)
                                            val i2 = full.indexOf(nextKey)
                                            if (i1 >= 0 && i2 >= 0) {
                                                full[i1] = nextKey
                                                full[i2] = key
                                                scope.launch { repository.prefs.setBottomNavOrder(full) }
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = if (idx < activeTabKeys.lastIndex) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    var thresholdDraft by remember(settings.focusUnlockThresholdMinutes) {
                        mutableIntStateOf(settings.focusUnlockThresholdMinutes.coerceIn(10, 180))
                    }
                    var lastHapticVal by remember { mutableIntStateOf(thresholdDraft) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRu) "Порог фокуса для снятия барьера" else "Focus Goal to Unlock Barrier",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isRu) "После этого времени за день барьер снимается" else "Auto-unlocks blocked apps once daily focus reaches this",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = if (isRu) "${thresholdDraft}м" else "${thresholdDraft}m",
                            style = NoesisTextStyles.TabularMetric,
                            color = colors.accentStrategy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    NoesisFluidSlider(
                        value = thresholdDraft.toFloat(),
                        onValueChange = { raw ->
                            val snapped = raw.roundToInt().coerceIn(10, 120)
                            lastHapticVal = snapped
                            thresholdDraft = snapped
                        },
                        onValueChangeFinished = {
                            val nextVal = thresholdDraft
                            val commit: () -> Unit = {
                                scope.launch {
                                    repository.prefs.setFocusUnlockThresholdMinutes(nextVal)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            }
                            if (nextVal < settings.focusUnlockThresholdMinutes) guarded(commit) else commit()
                        },
                        valueRange = 10f..120f,
                        activeTrackColor = colors.accentStrategy,
                        inactiveTrackColor = colors.surface3,
                        thumbColor = colors.accentStrategy,
                        hapticStep = 1f,
                        showDetentTicks = true
                    )

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text(
                        text = if (isRu) "Цвет акцента таймера" else "Focus Timer Accent",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val focusAccentChoices = listOf(
                        Triple("black", if (isRu) "Чёрный" else "Black", if (colors.isDark) Color(0xFF14161C) else Color(0xFF111318)),
                        Triple("blue", if (isRu) "Синий" else "Blue", Color(0xFF3B82F6)),
                        Triple("emerald", if (isRu) "Зелёный" else "Green", Color(0xFF10B981)),
                        Triple("amber", if (isRu) "Янтарь" else "Amber", Color(0xFFF59E0B)),
                        Triple("violet", if (isRu) "Фиолет" else "Violet", Color(0xFF8B5CF6)),
                        Triple("rose", if (isRu) "Алый" else "Rose", Color(0xFFF43F5E))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        focusAccentChoices.forEach { (key, lbl, swatch) ->
                            val selected = settings.focusAccentColor == key
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) colors.surface2 else colors.surface2.copy(alpha = 0.5f))
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) colors.textPrimary else colors.borderSubtle,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable {
                                        haptics.tick()
                                        scope.launch { repository.prefs.setFocusAccentColor(key) }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            1.dp,
                                            if (key == "black" && colors.isDark) Color.White.copy(alpha = 0.55f) else Color.Transparent,
                                            CircleShape
                                        )
                                )
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 4. Motivation Text Toggle & Custom Editor + Formatting Guide
            item(key = "set_motivation") {
                SectionHeader(title = if (isRu) "Мотивационный текст" else "Motivational Quotes")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Показывать мотивацию" else "Show motivation", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Switch(
                            checked = settings.motivationEnabled,
                            onCheckedChange = { en ->
                                haptics.tick()
                                scope.launch {
                                    repository.prefs.setMotivationConfig(en, settings.motivationSourceMode, customQuotesDraft)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                        )
                    }

                    if (settings.motivationEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isRu) "Показывать на главном экране (Фокус)" else "Show on Focus Home Screen",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (isRu) "Если выкл. — фразы останутся только на экране Барьера"
                                    else "When off, quotes stay only on the Barrier screen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = settings.showMotivationOnFocus,
                                onCheckedChange = { show ->
                                    haptics.tick()
                                    scope.launch {
                                        repository.prefs.setShowMotivationOnFocus(show)
                                        repository.syncGatekeeperRuntimeCache()
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentStrategy)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isRu) "Внешний вид" else "Visual Style",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val styleIds = listOf("standard", "noir", "book_page")
                        NoesisSegmentedTabs(
                            options = if (isRu) listOf("Тема", "Ночной луч", "Страница") else listOf("Theme", "Noir", "Book Page"),
                            selectedIndex = styleIds.indexOf(settings.motivationVisualStyle).coerceAtLeast(0),
                            onSelect = { idx ->
                                haptics.tick()
                                scope.launch {
                                    repository.prefs.setMotivationVisualStyle(styleIds[idx])
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            },
                            accent = colors.accentStrategy
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MotivationPosterCard(
                            quote = remember(settings.language, settings.motivationVisualStyle) {
                                MotivationLibrary.pickQuoteForSettings(settings.motivationSourceMode, customQuotesDraft, isRussian = isRu)
                            },
                            visualStyle = settings.motivationVisualStyle,
                            isRussian = isRu,
                            onRefresh = {}
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        val srcModes = listOf("builtin", "custom", "mixed")
                        NoesisSegmentedTabs(
                            options = if (isRu) listOf("Встроенные", "Свои", "Вместе") else listOf("Built-in", "Custom", "Mixed"),
                            selectedIndex = srcModes.indexOf(settings.motivationSourceMode).coerceAtLeast(0),
                            onSelect = { idx ->
                                haptics.tick()
                                scope.launch {
                                    repository.prefs.setMotivationConfig(true, srcModes[idx], customQuotesDraft)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            },
                            accent = colors.accentStrategy
                        )

                        if (settings.motivationSourceMode != "builtin") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isRu) {
                                    "Памятка: 1 строка = 1 фраза (выбираются случайно). Знак « | » делит фразу на спокойное начало и жирный акцент. Пример:\nТолпа скроллит ленту. | Ты строишь свой ум."
                                } else {
                                    "Guide: 1 line = 1 rotating quote. Use « | » to split subtle lead-in and bold punchline. Example:\nEveryone scrolls. | You build your mind."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customQuotesDraft,
                                onValueChange = { customQuotesDraft = autoCapitalizeFirstChar(customQuotesDraft, it) },
                                placeholder = { Text(if (isRu) "Ваши фразы, по одной на строку..." else "Your quotes, one per line...") },
                                keyboardOptions = NoesisSentenceKeyboardOptions,
                                minLines = 4,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NoesisSecondaryButton(
                                text = if (isRu) "Сохранить фразы" else "Save Quotes",
                                accent = colors.accentStrategy,
                                onClick = {
                                    haptics.confirm()
                                    scope.launch {
                                        repository.prefs.setMotivationConfig(true, settings.motivationSourceMode, customQuotesDraft)
                                        repository.syncGatekeeperRuntimeCache()
                                        statusBanner = if (isRu) "Мотивационные фразы сохранены" else "Custom quotes saved"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 5. Anti-Impulse Guard Settings
            item(key = "set_guard") {
                SectionHeader(title = if (isRu) "Защита настроек барьера" else "Blocker Settings Guard")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Пароль от срыва" else "Anti-Impulse Guard", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                text = if (settings.blockerLockActivated) {
                                    if (isRu) "Закрывает ослабление блокировки и отдыха" else "Guards blocker & rest schedule weakening"
                                } else {
                                    if (isRu) "Выкл. (первичная настройка свободна)" else "Off (initial setup is free)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = settings.blockerLockActivated,
                            onCheckedChange = { en ->
                                haptics.tick()
                                if (en) {
                                    scope.launch {
                                        repository.prefs.setBlockerLockActivated(true)
                                        statusBanner = if (isRu) "Защита включена (ключ по умолчанию в GitHub README)" else "Guard enabled (default key in GitHub README)"
                                    }
                                } else {
                                    guarded {
                                        scope.launch { repository.prefs.setBlockerLockActivated(false) }
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentFocus)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    NoesisSecondaryButton(
                        text = if (isRu) "Сменить мастер-ключ" else "Change Master Key",
                        icon = Icons.Rounded.Lock,
                        accent = colors.accentFocus,
                        onClick = { guarded { showChangeKeyDialog = true } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 6. Rest Schedule (Per-Day Free Hours!), Breather (Today Free!) & Configurable Vacation
            item(key = "set_rest") {
                val dayLabels = if (isRu) listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 7 to "Вс")
                else listOf(1 to "Mo", 2 to "Tu", 3 to "We", 4 to "Th", 5 to "Fr", 6 to "Sa", 7 to "Su")
                val activeDays = settings.restDaysSet
                val perDayMap = remember(settings.perDayFreeHoursJson) { settings.perDayScheduleMap() }

                SectionHeader(title = if (isRu) "Отдых, часы и отпуск" else "Rest, Free Hours & Vacation")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    // Toggle Global vs Per-Weekday Free Hours
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Отдельные часы по дням недели" else "Per-Weekday Free Hours", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(if (isRu) "Свой график для Пн–Вс" else "Individual schedule for Mon–Sun", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.perDayFreeHoursEnabled,
                            onCheckedChange = { en ->
                                haptics.tick()
                                guarded {
                                    scope.launch {
                                        repository.prefs.setPerDayFreeSchedule(en, perDayMap)
                                        repository.syncGatekeeperRuntimeCache()
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (settings.perDayFreeHoursEnabled) {
                        // Select a weekday tab (Пн..Вс) and configure Rest / Free Hours for THAT exact day!
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            dayLabels.forEach { (isoDay, label) ->
                                val dayCfg = perDayMap[isoDay] ?: WeekdaySchedule(restAllDay = isoDay in activeDays)
                                val hasAny = dayCfg.restAllDay || dayCfg.freeHoursEnabled
                                val sel = selectedWeekdayEdit == isoDay
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            when {
                                                sel -> colors.accentStrategy
                                                hasAny -> colors.accentChess.copy(alpha = 0.22f)
                                                else -> colors.surface2
                                            }
                                        )
                                        .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(9.dp))
                                        .clickable { haptics.tick(); selectedWeekdayEdit = isoDay },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) colors.onAccent else if (hasAny) colors.accentChess else colors.textSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val curSched = perDayMap[selectedWeekdayEdit] ?: WeekdaySchedule(restAllDay = selectedWeekdayEdit in activeDays)

                        fun updateDay(next: WeekdaySchedule) {
                            guarded {
                                val updated = perDayMap.toMutableMap().apply { put(selectedWeekdayEdit, next) }
                                scope.launch {
                                    repository.prefs.setPerDayFreeSchedule(true, updated)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isRu) "Выходной весь день" else "Full Rest Day", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Switch(
                                checked = curSched.restAllDay,
                                onCheckedChange = { updateDay(curSched.copy(restAllDay = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                            )
                        }

                        if (!curSched.restAllDay) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(if (isRu) "Свободные часы" else "Free Hours", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text("%02d:00 – %02d:59".format(curSched.startHour, curSched.endHour), style = NoesisTextStyles.TabularMetric, color = if (curSched.freeHoursEnabled) colors.accentChess else colors.textTertiary)
                                }
                                Switch(
                                    checked = curSched.freeHoursEnabled,
                                    onCheckedChange = { updateDay(curSched.copy(freeHoursEnabled = it)) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                                )
                            }
                            if (curSched.freeHoursEnabled) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HourStepperPill(if (isRu) "От" else "From", curSched.startHour, { updateDay(curSched.copy(startHour = it)) }, Modifier.weight(1f))
                                    HourStepperPill(if (isRu) "До" else "To", curSched.endHour, { updateDay(curSched.copy(endHour = it)) }, Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        Text(if (isRu) "Выходные дни" else "Rest Days", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            dayLabels.forEach { (isoDay, label) ->
                                val selected = isoDay in activeDays
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) colors.accentChess.copy(alpha = 0.22f) else colors.surface2)
                                        .border(1.dp, if (selected) colors.accentChess else colors.borderSubtle, RoundedCornerShape(9.dp))
                                        .clickable {
                                            haptics.tick()
                                            guarded {
                                                val next = if (selected) activeDays - isoDay else activeDays + isoDay
                                                scope.launch {
                                                    repository.prefs.setRestSchedule(next, settings.freeHoursEnabled, settings.freeHoursStart, settings.freeHoursEnd)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.accentChess else colors.textSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(if (isRu) "Свободные часы" else "Free Hours", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("%02d:00 – %02d:59".format(settings.freeHoursStart, settings.freeHoursEnd), style = NoesisTextStyles.TabularMetric, color = if (settings.freeHoursEnabled) colors.accentChess else colors.textTertiary)
                            }
                            Switch(
                                checked = settings.freeHoursEnabled,
                                onCheckedChange = { enabled ->
                                    haptics.tick()
                                    guarded {
                                        scope.launch {
                                            repository.prefs.setRestSchedule(activeDays, enabled, settings.freeHoursStart, settings.freeHoursEnd)
                                            repository.syncGatekeeperRuntimeCache()
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                            )
                        }
                        if (settings.freeHoursEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HourStepperPill(if (isRu) "От" else "From", settings.freeHoursStart, { h -> guarded { scope.launch { repository.prefs.setRestSchedule(activeDays, true, h, settings.freeHoursEnd); repository.syncGatekeeperRuntimeCache() } } }, Modifier.weight(1f))
                                HourStepperPill(if (isRu) "До" else "To", settings.freeHoursEnd, { h -> guarded { scope.launch { repository.prefs.setRestSchedule(activeDays, true, settings.freeHoursStart, h); repository.syncGatekeeperRuntimeCache() } } }, Modifier.weight(1f))
                            }
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))

                    // Weekly Breathers (taking today's breather is ALWAYS password-free!)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Передышка (1 день)" else "Weekly Breather", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("${settings.breathersRemainingThisWeek} / ${settings.weeklyBreathersAllowed}", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 2, 3).forEach { cnt ->
                            val active = settings.weeklyBreathersAllowed == cnt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                                    .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(9.dp))
                                    .clickable {
                                        haptics.tick()
                                        guarded {
                                            scope.launch { repository.prefs.setWeeklyBreathersAllowed(cnt); repository.syncGatekeeperRuntimeCache() }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isRu) "$cnt/нед" else "$cnt/wk", style = MaterialTheme.typography.labelSmall, color = if (active) colors.accentStrategy else colors.textSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isRu) "Передышку на день можно активировать во вкладке «Барьер»"
                        else "Activate today's breather directly from the Shield tab",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )

                    NoesisDivider(modifier = Modifier.padding(vertical = 14.dp))

                    // Configurable Vacation Policy (required active days + vacation length!)
                    val reqDays = settings.effectiveVacationRequiredDays
                    val vacDays = settings.effectiveVacationDurationDays
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isRu) "Отпуск ($vacDays дн.)" else "Vacation (${vacDays}d)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("${settings.totalActiveDays.coerceAtMost(reqDays)} / $reqDays", style = NoesisTextStyles.TabularMetric, color = if (settings.totalActiveDays >= reqDays) colors.accentChess else colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (settings.totalActiveDays.toFloat() / reqDays.toFloat()).coerceIn(0f, 1f) },
                        color = if (settings.totalActiveDays >= reqDays) colors.accentChess else colors.accentStrategy,
                        trackColor = colors.surface3,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Editable vacation requirement & duration steppers
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberStepperPill(
                            label = if (isRu) "Работа (дн.)" else "Work (d)",
                            value = reqDays,
                            step = 5,
                            min = 10,
                            max = 180,
                            onChange = { next -> guarded { scope.launch { repository.prefs.setVacationPolicy(next, vacDays) } } },
                            modifier = Modifier.weight(1f)
                        )
                        NumberStepperPill(
                            label = if (isRu) "Отдых (дн.)" else "Rest (d)",
                            value = vacDays,
                            step = 1,
                            min = 1,
                            max = 30,
                            onChange = { next -> guarded { scope.launch { repository.prefs.setVacationPolicy(reqDays, next) } } },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    when {
                        settings.isVacationActiveToday -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (isRu) "До ${settings.vacationActiveUntilDayKey}" else "Until ${settings.vacationActiveUntilDayKey}", style = MaterialTheme.typography.bodySmall, color = colors.accentChess)
                                NoesisSecondaryButton(if (isRu) "Завершить" else "End", { scope.launch { repository.prefs.cancelActiveVacation(); repository.syncGatekeeperRuntimeCache() } }, accent = colors.danger)
                            }
                        }
                        settings.canTakeMonthlyVacation -> {
                            NoesisPrimaryButton(
                                text = if (isRu) "Активировать отпуск ($vacDays дн.)" else "Start ${vacDays}-Day Vacation",
                                containerColor = colors.accentChess,
                                contentColor = Color.White,
                                onClick = {
                                    haptics.unlock()
                                    scope.launch {
                                        val ok = repository.prefs.activateMonthlyVacation(settings)
                                        repository.syncGatekeeperRuntimeCache()
                                        if (ok) statusBanner = if (isRu) "Отпуск активирован" else "Vacation active"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            val left = (reqDays - settings.totalActiveDays).coerceAtLeast(0)
                            Text(
                                text = if (left > 0) (if (isRu) "Осталось $left активных дн." else "$left active days remaining")
                                else (if (isRu) "Доступен раз в $reqDays дн." else "Available once per $reqDays days"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            }

            // 6b. Experimental Scheduled Per-App Grayscale (Color Correction Enforcer)
            item(key = "set_grayscale") {
                val hasAdbWrite = remember(settings.grayscaleEnabled) { GrayscaleEnforcer.hasWriteSecureSettings(context) }
                SectionHeader(
                    title = if (isRu) "Серый экран по расписанию (Эксп.)" else "Scheduled Grayscale (Beta)"
                )
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRu) "Монитор серой цветокоррекции" else "Grayscale App Monitor",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hasAdbWrite) {
                                    if (isRu) "Режим: Авто-переключение (ADB активен)" else "Mode: Auto-switch (ADB active)"
                                } else {
                                    if (isRu) "Режим: Контроль шортката (Громкость ↑+↓)" else "Mode: Shortcut monitor (Vol ↑+↓)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasAdbWrite) colors.accentChess else colors.accentFocus
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = settings.grayscaleEnabled,
                            onCheckedChange = { enabled ->
                                haptics.tick()
                                scope.launch {
                                    repository.prefs.setGrayscaleEnabled(enabled)
                                    repository.syncGatekeeperRuntimeCache()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onAccent,
                                checkedTrackColor = colors.accentStrategy
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentFocus.copy(alpha = 0.09f))
                            .border(1.dp, colors.accentFocus.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isRu) "Важно: функция не для всех (у части пользователей может не сработать)"
                            else "Note: power-user feature (may not work on all devices/ROMs)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentFocus,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isRu) {
                                "После выбранного часа следит, чтобы в отмеченных приложениях работала системная серая цветокоррекция (монохромность).\n" +
                                    "• Без ПК (шорткат): если вы зашли в приложение в цвете, отключили серый режим внутри или на рабочем столе и вернулись — NOESIS перекроет экран подсказкой зажать «Громкость ↑+↓» на 2 сек и сам закроется сразу после включения (нужны Спецвозможности и Поверх окон).\n" +
                                    "• Через ADB (опционально): одна команда с ПК выдаст WRITE_SECURE_SETTINGS, и NOESIS будет сам включать серый экран и возвращать цвет на рабочем столе."
                            } else {
                                "After the set hour, keeps system Grayscale (Color Correction → Monochromacy) active inside selected apps.\n" +
                                    "• No-PC mode: if you open a tracked app in color, turn grayscale off mid-app, or disable it on Home and return — NOESIS shows a gate prompt to hold Vol ↑+↓ (2s) and dismisses automatically once grayscale turns on (needs Accessibility & Overlay).\n" +
                                    "• Optional ADB mode: grant WRITE_SECURE_SETTINGS once via PC/Shizuku for fully automatic toggling."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }

                    if (settings.grayscaleEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NoesisDivider()
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface2)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isRu) "Включать после" else "Start after",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tick()
                                                val next = (settings.grayscaleStartHour + 23) % 24
                                                scope.launch {
                                                    repository.prefs.setGrayscaleWindow(next, settings.grayscaleEndHour)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                    Text(
                                        text = "%02d:00".format(settings.grayscaleStartHour),
                                        style = NoesisTextStyles.TabularMetric,
                                        color = colors.accentStrategy,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tick()
                                                val next = (settings.grayscaleStartHour + 1) % 24
                                                scope.launch {
                                                    repository.prefs.setGrayscaleWindow(next, settings.grayscaleEndHour)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface2)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isRu) "До часа" else "Until hour",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tick()
                                                val next = (settings.grayscaleEndHour + 23) % 24
                                                scope.launch {
                                                    repository.prefs.setGrayscaleWindow(settings.grayscaleStartHour, next)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                    Text(
                                        text = "%02d:00".format(settings.grayscaleEndHour),
                                        style = NoesisTextStyles.TabularMetric,
                                        color = colors.accentStrategy,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tick()
                                                val next = (settings.grayscaleEndHour + 1) % 24
                                                scope.launch {
                                                    repository.prefs.setGrayscaleWindow(settings.grayscaleStartHour, next)
                                                    repository.syncGatekeeperRuntimeCache()
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        NoesisSecondaryButton(
                            text = if (isRu) "Приложения для серого экрана (${settings.grayscaleAppsSet.size})"
                            else "Grayscale Apps (${settings.grayscaleAppsSet.size})",
                            accent = colors.accentStrategy,
                            onClick = { haptics.tick(); showGrayscaleAppsDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (hasAdbWrite) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isRu) "Возвращать цвет на рабочем столе" else "Restore color on Home screen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = settings.grayscaleAutoRestoreColor,
                                    onCheckedChange = { v ->
                                        haptics.tick()
                                        scope.launch {
                                            repository.prefs.setGrayscaleAutoRestoreColor(v)
                                            repository.syncGatekeeperRuntimeCache()
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.onAccent,
                                        checkedTrackColor = colors.accentChess
                                    )
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            NoesisSecondaryButton(
                                text = if (isRu) "Скопировать команду ADB (для авто-режима)" else "Copy ADB Command (Auto-Mode)",
                                accent = colors.textSecondary,
                                onClick = {
                                    haptics.tick()
                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("NOESIS ADB", GrayscaleEnforcer.ADB_GRANT_COMMAND))
                                    statusBanner = if (isRu) "Команда ADB скопирована" else "ADB command copied"
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 7. Rolling Auto-Backup (`noesis_backup.txt`) + Manual Export/Import
            item(key = "set_backup") {
                SectionHeader(title = if (isRu) "Авто-бэкап и память (.txt)" else "Auto-Backup & Memory (.txt)")
                Spacer(modifier = Modifier.height(8.dp))
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRu) "Авто-бэкап (noesis_backup.txt)" else "Rolling Auto-Backup (noesis_backup.txt)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            val pathHint = FullBackupManager.rollingBackupDisplayPath(context)
                            val lastSavedStr = if (settings.lastAutoBackupMs > 0L) {
                                val fmt = DateTimeFormatter.ofPattern("dd.MM HH:mm").format(Instant.ofEpochMilli(settings.lastAutoBackupMs).atZone(settings.zoneOffset))
                                if (isRu) "Обновлён: $fmt · $pathHint" else "Updated: $fmt · $pathHint"
                            } else {
                                if (isRu) "Папка на телефоне: $pathHint" else "Phone folder: $pathHint"
                            }
                            Text(lastSavedStr, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = settings.autoBackupEnabled,
                            onCheckedChange = { en ->
                                haptics.tick()
                                scope.launch {
                                    repository.prefs.setAutoBackupConfig(en)
                                    if (en) FullBackupManager.writeRollingAutoBackup(context, repository)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accentChess)
                        )
                    }

                    if (settings.autoBackupEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NoesisSecondaryButton(
                                text = if (isRu) "Восстановить из авто-бэкапа" else "Restore from Auto-Backup",
                                icon = Icons.Rounded.Restore,
                                accent = colors.accentFocus,
                                onClick = {
                                    guarded {
                                        scope.launch {
                                            val f = FullBackupManager.findExistingRollingBackupFile(context)
                                            if (f == null) {
                                                statusBanner = if (isRu) "Файл авто-бэкапа ещё не создан" else "No auto-backup file yet"
                                                return@launch
                                            }
                                            val res = withContext(Dispatchers.IO) {
                                                val mediaDir = java.io.File(context.filesDir, "note_media")
                                                runCatching { FullBackupManager.restoreFromTxt(f.readText(Charsets.UTF_8), repository, mediaDir).getOrThrow() }
                                            }
                                            statusBanner = res.fold(onSuccess = { initDone = false; it }, onFailure = { "Error: ${it.message}" })
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            NoesisSecondaryButton(
                                text = if (isRu) "Выбрать доп. файл (SAF)" else "Link Extra Folder File",
                                accent = colors.textPrimary,
                                onClick = { pickAutoBackupFileLauncher.launch(FullBackupManager.AUTO_BACKUP_FILENAME) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    NoesisDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoesisPrimaryButton(
                            text = if (isRu) "Скачать бэкап (.txt)" else "Export Backup (.txt)",
                            icon = Icons.Rounded.Download,
                            containerColor = colors.accentStrategy,
                            contentColor = colors.onAccent,
                            onClick = { haptics.tick(); exportTxtLauncher.launch("noesis_backup_${settings.todayDate()}.txt") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        NoesisSecondaryButton(
                            text = if (isRu) "Загрузить бэкап (.txt)" else "Import Backup (.txt)",
                            icon = Icons.Rounded.UploadFile,
                            accent = colors.accentStrategy,
                            onClick = { guarded { importTxtLauncher.launch(arrayOf("text/plain", "*/*")) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // Change Master Key Dialog
    if (showChangeKeyDialog) {
        var newKey by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangeKeyDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Новый мастер-ключ" else "New Master Key", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isRu) "Если забудете свой ключ, всегда доступен безопасный сброс через 15 минут остывания."
                        else "If forgotten, a safe 15-minute cooldown reset is always available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        label = { Text(if (isRu) "Новый ключ (мин. 4 симв.)" else "New key (min 4 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newKey.trim().length >= 4,
                    onClick = {
                        showChangeKeyDialog = false
                        scope.launch {
                            repository.prefs.setBlockerMasterKey(newKey.trim())
                            repository.prefs.setBlockerLockActivated(true)
                            statusBanner = if (isRu) "Мастер-ключ обновлён" else "Master key updated"
                        }
                    }
                ) { Text(strings.save, color = colors.accentStrategy, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showChangeKeyDialog = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    if (showScreenTimeExtraDialog) {
        var appsList by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
        var query by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            appsList = withContext(Dispatchers.IO) { GatekeeperPermissions.loadInstalledLaunchableApps(context) }
        }
        val extraSet = settings.screenTimeExtraPkgsSet
        val filtered = remember(appsList, query) {
            if (query.isBlank()) appsList
            else {
                val q = query.trim().lowercase()
                appsList.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
            }
        }
        AlertDialog(
            onDismissRequest = { showScreenTimeExtraDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Приложения в Календаре" else "Calendar Screen-Time Apps", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(if (isRu) "Поиск..." else "Search...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered.take(80), key = { it.packageName }) { app ->
                            val selected = app.packageName in extraSet
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.accentFocus.copy(alpha = 0.14f) else colors.surface2)
                                    .clickable {
                                        haptics.tick()
                                        val next = if (selected) extraSet - app.packageName else extraSet + app.packageName
                                        scope.launch { repository.prefs.setScreenTimeExtraPkgs(next) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1)
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accentFocus, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScreenTimeExtraDialog = false }) { Text(if (isRu) "Готово" else "Done", color = colors.accentStrategy, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showGrayscaleAppsDialog) {
        var appsList by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
        var query by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            appsList = withContext(Dispatchers.IO) { GatekeeperPermissions.loadInstalledLaunchableApps(context) }
        }
        val selectedSet = settings.grayscaleAppsSet
        val filtered = remember(appsList, query) {
            if (query.isBlank()) appsList
            else {
                val q = query.trim().lowercase()
                appsList.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
            }
        }
        AlertDialog(
            onDismissRequest = { showGrayscaleAppsDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Приложения с серым экраном" else "Grayscale Apps", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(if (isRu) "Поиск..." else "Search...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered.take(80), key = { it.packageName }) { app ->
                            val selected = app.packageName in selectedSet
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.accentStrategy.copy(alpha = 0.14f) else colors.surface2)
                                    .clickable {
                                        haptics.tick()
                                        val next = if (selected) selectedSet - app.packageName else selectedSet + app.packageName
                                        scope.launch {
                                            repository.prefs.setGrayscaleApps(next)
                                            repository.syncGatekeeperRuntimeCache()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1)
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGrayscaleAppsDialog = false }) { Text(if (isRu) "Готово" else "Done", color = colors.accentStrategy, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showGuardDialog) {
        BlockerGuardDialog(
            settings = settings,
            isRussian = isRu,
            onStartCooldownReset = {
                scope.launch { repository.prefs.setPasswordResetUnlockAt(System.currentTimeMillis() + BlockerPasswordGuard.RESET_COOLDOWN_MS) }
            },
            onCompleteCooldownReset = {
                scope.launch {
                    repository.prefs.setBlockerMasterKey(BlockerPasswordGuard.DEFAULT_GITHUB_KEY)
                    statusBanner = if (isRu) "Ключ сброшен на GitHub-стандарт" else "Key reset to GitHub default"
                }
            },
            onDismiss = { showGuardDialog = false; pendingGuardedAction = null },
            onVerified = {
                showGuardDialog = false
                val run = pendingGuardedAction
                pendingGuardedAction = null
                run?.invoke()
            }
        )
    }
}

@Composable
private fun SmallChoiceChip(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) colors.accentStrategy else colors.surface2)
            .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) colors.onAccent else colors.textSecondary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SmallTemplateChip(label: String, onClick: () -> Unit) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface2)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

@Composable
private fun StepperButton(label: String, onClick: () -> Unit) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.borderStrong, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HourStepperPill(label: String, hour: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Text("%02d:00".format(hour), style = NoesisTextStyles.TabularMetric, color = colors.textPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(colors.surface1).clickable { onChange((hour + 23) % 24) }, contentAlignment = Alignment.Center) {
                Text("−", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(colors.surface1).clickable { onChange((hour + 1) % 24) }, contentAlignment = Alignment.Center) {
                Text("+", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NumberStepperPill(
    label: String,
    value: Int,
    step: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Text(value.toString(), style = NoesisTextStyles.TabularMetric, color = colors.textPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(colors.surface1).clickable { onChange((value - step).coerceIn(min, max)) }, contentAlignment = Alignment.Center) {
                Text("−", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(colors.surface1).clickable { onChange((value + step).coerceIn(min, max)) }, contentAlignment = Alignment.Center) {
                Text("+", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun bottomTabDisplayName(key: String, webTabMode: String, isRu: Boolean): String = when (key) {
    "focus" -> if (isRu) "Фокус" else "Focus"
    "planner" -> if (isRu) "Дела" else "Tasks"
    "faces" -> if (isRu) "Лица" else "Faces"
    "chess" -> if (webTabMode == "browser") (if (isRu) "Браузер" else "Browser") else (if (isRu) "Шахматы" else "Chess")
    "practice" -> if (isRu) "Практика" else "Practice"
    "notes" -> if (isRu) "Заметки" else "Notes"
    "blocker" -> if (isRu) "Барьер" else "Shield"
    "field_ops" -> if (isRu) "Миссии" else "Ops"
    "argumentation" -> if (isRu) "Спор" else "Frame"
    "calibration" -> if (isRu) "Прогнозы" else "Odds"
    "tools" -> if (isRu) "Инструменты" else "Tools"
    else -> key
}
