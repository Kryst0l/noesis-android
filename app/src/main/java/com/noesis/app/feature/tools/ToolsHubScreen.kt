package com.noesis.app.feature.tools

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noesis.app.core.AiAppProvider
import com.noesis.app.core.AiAssistantLauncher
import com.noesis.app.core.AppShortcutLauncher
import com.noesis.app.core.MusicPlayerLauncher
import com.noesis.app.core.MusicProvider
import com.noesis.app.core.ProfileAppCandidate
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisFormField
import com.noesis.app.core.designsystem.NoesisGoalColorOptions
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSentenceKeyboardOptions
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.goalColorForKey
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.GeminiShortcutEntity
import com.noesis.app.data.local.QuickLaunchEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.local.localizedPrompt
import com.noesis.app.data.local.localizedTitle
import com.noesis.app.data.local.resolvedColorKey
import com.noesis.app.feature.home.PdfReaderDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dedicated Tools Hub (hosted cleanly inside Practice by default, or pinnable as its own bottom-bar tab):
 * - Cross-profile AI Assistant prompt buttons (Gemini, ChatGPT, Claude, Perplexity, etc.)
 * - PDF Books with saved page memory, Installed Apps (Personal & Work profile), and Web Links
 * - Cross-profile Audio / Music Player launcher
 */
@Composable
fun ToolsHubScreen(
    repository: CognitiveRepository,
    onBack: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val shortcuts by repository.observeGeminiShortcuts().collectAsState(initial = emptyList())
    val quickItems by repository.observeQuickLaunchItems().collectAsState(initial = emptyList())

    val installedMusicTargets = remember(isRu) {
        MusicPlayerLauncher.detectInstalledMusicTargets(context, isRu)
            .distinctBy { it.providerId }
    }
    val installedAiTargets = remember {
        AiAssistantLauncher.detectInstalledAiTargets(context)
            .distinctBy { it.providerId }
    }

    var activePdfItem by remember { mutableStateOf<QuickLaunchEntity?>(null) }
    var showAddQuickChooser by remember { mutableStateOf(false) }
    var showAppPickerDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }

    var editingShortcut by remember { mutableStateOf<GeminiShortcutEntity?>(null) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var reorderAiMode by remember { mutableStateOf(false) }
    var reorderBooksMode by remember { mutableStateOf(false) }
    var editingQuickLaunch by remember { mutableStateOf<QuickLaunchEntity?>(null) }
    var showMusicEditor by remember { mutableStateOf(false) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = resolveToolDocumentName(context, uri)
                .removeSuffix(".pdf")
                .removeSuffix(".PDF")
                .ifBlank { if (isRu) "Книга PDF" else "PDF Book" }
            scope.launch {
                repository.saveQuickLaunchItem(
                    QuickLaunchEntity(
                        title = displayName,
                        kind = "PDF",
                        targetUri = uri.toString(),
                        lastPage = 0,
                        totalPages = 0
                    )
                )
            }
        }
    }

    val iconShape = if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || colors.cardStyle == CardVisualStyle.SOFT_ELEVATED) {
        CircleShape
    } else {
        RoundedCornerShape(14.dp)
    }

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
            // Header
            item(key = "tools_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = { haptics.tick(); onBack() },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(iconShape)
                                    .background(colors.surface1)
                                    .border(1.dp, colors.borderSubtle, iconShape)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column {
                            Text(
                                text = if (isRu) "Инструменты" else "Tools",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isRu) "ИИ-чаты, книги, приложения и музыка" else "AI prompts, PDF books, apps & music",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                    IconButton(
                        onClick = { haptics.tick(); onOpenSettings() },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(iconShape)
                            .background(colors.surface1)
                            .border(1.dp, colors.borderSubtle, iconShape)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // 1. Cross-Profile Music Player Card
            if (settings.showMusicCard) {
                item(key = "t_music") {
                    if (!settings.musicConfigured) {
                        NoesisCard(
                            containerColor = colors.surface1,
                            borderColor = colors.borderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentStrategy.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = if (isRu) "Музыка" else "Music",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRu) "Скрыть" else "Hide",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.tick()
                                            scope.launch { repository.prefs.setMusicConfig(false, settings.musicProvider, settings.musicCustomPkg, settings.yandexMusicUrl) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val targets = installedMusicTargets.ifEmpty {
                                MusicProvider.entries.filter { it != MusicProvider.CUSTOM }.take(4).map {
                                    com.noesis.app.core.InstalledProfileTarget(
                                        providerId = it.id,
                                        packageName = it.packageName,
                                        label = if (isRu) it.labelRu else it.labelEn,
                                        isWorkProfile = false
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                targets.forEach { t ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(colors.surface2)
                                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(999.dp))
                                            .clickable {
                                                haptics.confirm()
                                                val pref = if (settings.manualProfileRoutingEnabled) settings.musicProfilePref else "auto"
                                                scope.launch { repository.prefs.setMusicChoice(true, t.providerId, pref, "") }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(t.label, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.accentStrategy.copy(alpha = 0.14f))
                                        .clickable { haptics.tick(); showMusicEditor = true }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(if (isRu) "Другое" else "Other", style = MaterialTheme.typography.labelMedium, color = colors.accentStrategy, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        val musicProv = MusicProvider.fromId(settings.musicProvider)
                        NoesisCard(
                            containerColor = colors.surface1,
                            borderColor = colors.borderSubtle,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                            onClick = {
                                haptics.confirm()
                                MusicPlayerLauncher.open(
                                    context = context,
                                    providerId = settings.musicProvider,
                                    customPackage = settings.musicCustomPkg,
                                    playlistUrl = settings.yandexMusicUrl,
                                    isRussian = isRu,
                                    profilePref = if (settings.manualProfileRoutingEnabled) settings.musicProfilePref else "auto"
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(colors.accentStrategy.copy(alpha = 0.14f))
                                        .border(1.dp, colors.accentStrategy.copy(alpha = 0.28f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(21.dp))
                                }
                                Spacer(modifier = Modifier.width(13.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isRu) musicProv.labelRu else musicProv.labelEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (settings.yandexMusicUrl.isNotBlank()) {
                                            if (isRu) "Плейлист настроен" else "Playlist linked"
                                        } else {
                                            if (isRu) "Открыть аудиоплеер" else "Launch audio player"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { haptics.tick(); showMusicEditor = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 2. Cross-Profile AI Assistant Section
            if (settings.showAiShortcutsSection) {
                if (!settings.aiAppConfigured) {
                    item(key = "t_ai_choose") {
                        NoesisCard(
                            containerColor = colors.surface1,
                            borderColor = colors.borderSubtle,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentStrategy.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = if (isRu) "ИИ-ассистент" else "AI Assistant",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRu) "Скрыть" else "Hide",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.tick()
                                            scope.launch { repository.prefs.setAiAppConfig(false, settings.defaultAiApp, settings.customAiPkg) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val aiTargets = installedAiTargets.ifEmpty {
                                AiAppProvider.entries.filter { it != AiAppProvider.CUSTOM }.take(5).map {
                                    com.noesis.app.core.InstalledProfileTarget(it.id, it.packageName, it.label, false)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                aiTargets.forEach { t ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(colors.surface2)
                                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(999.dp))
                                            .clickable {
                                                haptics.confirm()
                                                val pref = if (settings.manualProfileRoutingEnabled) settings.aiProfilePref else "auto"
                                                scope.launch { repository.prefs.setAiChoice(true, t.providerId, pref, "") }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(t.label, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val aiProv = AiAppProvider.fromId(settings.defaultAiApp)
                    item(key = "t_ai_hdr") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = aiProv.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surface1)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.tick()
                                            scope.launch { repository.prefs.resetAiChoice() }
                                        }
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (shortcuts.size > 1) {
                                    Text(
                                        text = if (reorderAiMode) (if (isRu) "Готово" else "Done") else (if (isRu) "Порядок" else "Order"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (reorderAiMode) colors.accentStrategy else colors.textSecondary,
                                        fontWeight = if (reorderAiMode) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { haptics.tick(); reorderAiMode = !reorderAiMode }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                Text(
                                    text = "+ ${strings.addButton}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { haptics.tick(); editingShortcut = null; showShortcutDialog = true }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(items = shortcuts, key = { _, it -> "t_gem_${it.id}" }) { idx, sc ->
                        val scColor = goalColorForKey(sc.resolvedColorKey())
                        val localizedTitleText = sc.localizedTitle(isRu)
                        val localizedPromptText = sc.localizedPrompt(isRu)
                        NoesisCard(
                            containerColor = colors.surface1,
                            borderColor = colors.borderSubtle,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                            onClick = {
                                if (!reorderAiMode) {
                                    haptics.confirm()
                                    AiAssistantLauncher.launchWithPrompt(
                                        context = context,
                                        providerId = settings.defaultAiApp,
                                        customPackage = settings.customAiPkg,
                                        promptText = localizedPromptText,
                                        specificChatUrl = sc.chatUrl,
                                        isRussian = isRu,
                                        profilePref = if (settings.manualProfileRoutingEnabled) settings.aiProfilePref else "auto"
                                    )
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(scColor.copy(alpha = 0.16f))
                                        .border(1.dp, scColor.copy(alpha = 0.32f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (sc.chatUrl.isNotBlank()) Icons.Rounded.Link else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = scColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(13.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = localizedTitleText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (reorderAiMode) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val list = shortcuts.toMutableList()
                                            val moved = list.removeAt(idx)
                                            list.add(idx - 1, moved)
                                            haptics.tick()
                                            scope.launch { repository.reorderGeminiShortcuts(list.map { it.id }) }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = if (idx > 0) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = idx < shortcuts.lastIndex,
                                        onClick = {
                                            val list = shortcuts.toMutableList()
                                            val moved = list.removeAt(idx)
                                            list.add(idx + 1, moved)
                                            haptics.tick()
                                            scope.launch { repository.reorderGeminiShortcuts(list.map { it.id }) }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = if (idx < shortcuts.lastIndex) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            editingShortcut = sc
                                            showShortcutDialog = true
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Books & Apps Section
            item(key = "t_books_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isRu) "Книги и приложения" else "Books & Apps",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (quickItems.isNotEmpty()) {
                            Text(
                                text = if (reorderBooksMode) (if (isRu) "Готово" else "Done") else (if (isRu) "Порядок" else "Order"),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reorderBooksMode) colors.accentChess else colors.textSecondary,
                                fontWeight = if (reorderBooksMode) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { haptics.tick(); reorderBooksMode = !reorderBooksMode }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            text = "+ ${strings.addButton}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { haptics.tick(); showAddQuickChooser = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (quickItems.isEmpty()) {
                item(key = "t_books_empty") {
                    NoesisCard(
                        containerColor = colors.surface1,
                        borderColor = colors.borderSubtle,
                        contentPadding = PaddingValues(16.dp),
                        onClick = { haptics.tick(); showAddQuickChooser = true }
                    ) {
                        Text(
                            text = if (isRu) "Нажмите «+ Добавить», чтобы прикрепить PDF-книгу, приложение или ссылку" else "Tap «+ Add» to pin a PDF book, app or web link",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                itemsIndexed(items = quickItems, key = { _, it -> "t_ql_${it.id}" }) { idx, item ->
                    val (icon, subtitle) = when (item.kind) {
                        "PDF" -> {
                            val sub = if (item.totalPages > 0) {
                                if (isRu) "Стр. ${item.lastPage + 1} / ${item.totalPages}" else "Page ${item.lastPage + 1} / ${item.totalPages}"
                            } else "PDF"
                            Icons.AutoMirrored.Rounded.MenuBook to sub
                        }
                        "LINK" -> Icons.Rounded.Link to item.targetUri
                        else -> Icons.Rounded.Apps to (if (isRu) "Приложение" else "App")
                    }
                    NoesisCard(
                        containerColor = colors.surface1,
                        borderColor = colors.borderSubtle,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        onClick = {
                            if (!reorderBooksMode) {
                                haptics.confirm()
                                when (item.kind) {
                                    "PDF" -> activePdfItem = item
                                    "LINK" -> AppShortcutLauncher.launchLink(context, item.targetUri)
                                    else -> AppShortcutLauncher.launchEncodedApp(context, item.targetUri)
                                }
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val qlColor = goalColorForKey(item.colorKey)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(qlColor.copy(alpha = 0.16f))
                                    .border(1.dp, qlColor.copy(alpha = 0.32f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = qlColor, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.kind == "PDF") qlColor else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.kind == "PDF" && item.totalPages > 0) {
                                    val bookProgress = ((item.lastPage + 1).toFloat() / item.totalPages.toFloat()).coerceIn(0.03f, 1f)
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(colors.surface3)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(bookProgress)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(qlColor)
                                        )
                                    }
                                }
                            }
                            if (reorderBooksMode) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val list = quickItems.toMutableList()
                                        val moved = list.removeAt(idx)
                                        list.add(idx - 1, moved)
                                        haptics.tick()
                                        scope.launch { repository.reorderQuickLaunchItems(list.map { it.id }) }
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = if (idx > 0) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = idx < quickItems.lastIndex,
                                    onClick = {
                                        val list = quickItems.toMutableList()
                                        val moved = list.removeAt(idx)
                                        list.add(idx + 1, moved)
                                        haptics.tick()
                                        scope.launch { repository.reorderQuickLaunchItems(list.map { it.id }) }
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = if (idx < quickItems.lastIndex) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { haptics.tick(); editingQuickLaunch = item },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = { haptics.tick(); scope.launch { repository.deleteQuickLaunchItem(item) } },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = colors.danger, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Native PDF Book Reader
    val pdf = activePdfItem
    if (pdf != null) {
        PdfReaderDialog(
            item = pdf,
            onUpdateProgress = { page, total ->
                scope.launch { repository.updatePdfProgress(pdf.id, page, total) }
            },
            onDismiss = { activePdfItem = null }
        )
    }

    // Add Book / App / Link chooser
    if (showAddQuickChooser) {
        AlertDialog(
            onDismissRequest = { showAddQuickChooser = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Добавить" else "Add", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NoesisPrimaryButton(
                        text = if (isRu) "Книга PDF" else "PDF Book",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        containerColor = colors.accentStrategy,
                        contentColor = colors.onAccent,
                        onClick = {
                            showAddQuickChooser = false
                            pdfPickerLauncher.launch(arrayOf("application/pdf"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NoesisSecondaryButton(
                        text = if (isRu) "Приложение" else "Installed App",
                        icon = Icons.Rounded.Apps,
                        accent = colors.textPrimary,
                        onClick = {
                            showAddQuickChooser = false
                            showAppPickerDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    NoesisSecondaryButton(
                        text = if (isRu) "Ссылка" else "Web Link",
                        icon = Icons.Rounded.Link,
                        accent = colors.textPrimary,
                        onClick = {
                            showAddQuickChooser = false
                            showLinkDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddQuickChooser = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    // Installed Apps Picker
    if (showAppPickerDialog) {
        var appsList by remember { mutableStateOf<List<ProfileAppCandidate>>(emptyList()) }
        var filter by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            appsList = withContext(Dispatchers.IO) { AppShortcutLauncher.loadAllProfileApps(context) }
        }
        val filtered = remember(appsList, filter) {
            if (filter.isBlank()) appsList
            else {
                val q = filter.trim().lowercase()
                appsList.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
            }
        }
        AlertDialog(
            onDismissRequest = { showAppPickerDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Выбрать приложение" else "Pick App", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text(if (isRu) "Поиск..." else "Search...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered.take(50), key = { it.encodedTarget }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .clickable {
                                        showAppPickerDialog = false
                                        haptics.confirm()
                                        scope.launch {
                                            repository.saveQuickLaunchItem(
                                                QuickLaunchEntity(
                                                    title = app.label,
                                                    kind = "APP",
                                                    targetUri = app.encodedTarget
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val labelText = if (app.isWorkProfile) "${app.label} · Work" else app.label
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPickerDialog = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    // Web Link Shortcut Sheet
    if (showLinkDialog) {
        var linkTitle by remember { mutableStateOf("") }
        var linkUrl by remember { mutableStateOf("") }
        ToolsFormBottomSheet(
            title = if (isRu) "Добавить ссылку" else "Add Link",
            onDismiss = { showLinkDialog = false }
        ) {
            NoesisFormField(
                value = linkTitle,
                onValueChange = { linkTitle = it },
                label = if (isRu) "Название" else "Title",
                placeholder = if (isRu) "Например: Конспекты или курс" else "e.g. Docs or course",
                accent = colors.accentStrategy,
                singleLine = true
            )
            NoesisFormField(
                value = linkUrl,
                onValueChange = { linkUrl = it },
                label = "URL",
                placeholder = "https://...",
                accent = colors.accentStrategy,
                autoCapitalize = false,
                singleLine = true
            )
            NoesisPrimaryButton(
                text = strings.save,
                icon = Icons.Rounded.Check,
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                enabled = linkTitle.isNotBlank() && linkUrl.isNotBlank(),
                onClick = {
                    showLinkDialog = false
                    haptics.confirm()
                    scope.launch {
                        repository.saveQuickLaunchItem(
                            QuickLaunchEntity(
                                title = linkTitle.trim(),
                                kind = "LINK",
                                targetUri = linkUrl.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showShortcutDialog) {
        ToolsAiShortcutEditorDialog(
            initial = editingShortcut,
            isRussian = isRu,
            onDismiss = { showShortcutDialog = false },
            onDelete = if (editingShortcut != null) {
                {
                    showShortcutDialog = false
                    scope.launch { repository.deleteGeminiShortcut(editingShortcut!!) }
                }
            } else null,
            onSave = { updated ->
                showShortcutDialog = false
                haptics.confirm()
                scope.launch { repository.saveGeminiShortcut(updated) }
            }
        )
    }

    if (showMusicEditor) {
        var urlDraft by remember { mutableStateOf(settings.yandexMusicUrl) }
        var providerDraft by remember { mutableStateOf(settings.musicProvider) }
        var profileDraft by remember { mutableStateOf(settings.musicProfilePref) }
        var customPkgDraft by remember { mutableStateOf(settings.musicCustomPkg) }
        AlertDialog(
            onDismissRequest = { showMusicEditor = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Музыкальный плеер" else "Music Player", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MusicProvider.entries.forEach { prov ->
                            val sel = providerDraft == prov.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) colors.accentStrategy else colors.surface2)
                                    .clickable { providerDraft = prov.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isRu) prov.labelRu else prov.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.onAccent else colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (settings.manualProfileRoutingEnabled) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val profs = if (isRu) {
                                listOf("auto" to "Авто", "personal" to "Личный", "work" to "Work")
                            } else {
                                listOf("auto" to "Auto", "personal" to "Personal", "work" to "Work")
                            }
                            profs.forEach { (pid, pLbl) ->
                                val sel = profileDraft == pid
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (sel) colors.accentMemory.copy(alpha = 0.2f) else colors.surface2)
                                        .clickable { profileDraft = pid }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(pLbl, style = MaterialTheme.typography.labelSmall, color = if (sel) colors.accentMemory else colors.textSecondary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    if (providerDraft == "custom") {
                        NoesisFormField(
                            value = customPkgDraft,
                            onValueChange = { customPkgDraft = it },
                            label = if (isRu) "Пакет приложения" else "App package name",
                            placeholder = "com.spotify.music",
                            accent = colors.accentStrategy,
                            autoCapitalize = false,
                            singleLine = true
                        )
                    }
                    NoesisFormField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = if (isRu) "Ссылка на плейлист (необяз.)" else "Playlist link (optional)",
                        placeholder = "https://...",
                        accent = colors.accentStrategy,
                        autoCapitalize = false,
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showMusicEditor = false
                    scope.launch {
                        val effectiveProfile = if (settings.manualProfileRoutingEnabled) profileDraft else "auto"
                        repository.prefs.setMusicChoice(true, providerDraft, effectiveProfile, customPkgDraft)
                        repository.prefs.setYandexMusicUrl(urlDraft)
                    }
                }) { Text(strings.save, color = colors.accentStrategy, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showMusicEditor = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    val editingQl = editingQuickLaunch
    if (editingQl != null) {
        ToolsQuickLaunchEditorDialog(
            initial = editingQl,
            isRussian = isRu,
            onDismiss = { editingQuickLaunch = null },
            onDelete = {
                val target = editingQl
                editingQuickLaunch = null
                scope.launch { repository.deleteQuickLaunchItem(target) }
            },
            onSave = { updated ->
                editingQuickLaunch = null
                haptics.confirm()
                scope.launch { repository.saveQuickLaunchItem(updated) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToolsFormBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                    text = title,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger, modifier = Modifier.size(20.dp))
                    }
                }
            }
            content()
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ToolsQuickLaunchEditorDialog(
    initial: QuickLaunchEntity,
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (QuickLaunchEntity) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var targetUri by remember(initial.id) { mutableStateOf(initial.targetUri) }
    var colorKey by remember(initial.id) { mutableStateOf(initial.colorKey.ifBlank { "emerald" }) }

    ToolsFormBottomSheet(
        title = if (isRussian) "Редактировать" else "Edit Item",
        onDismiss = onDismiss,
        onDelete = onDelete
    ) {
        NoesisFormField(
            value = title,
            onValueChange = { title = it },
            label = if (isRussian) "Название" else "Title",
            placeholder = if (isRussian) "Название книги или ссылки..." else "Book, app or link title...",
            accent = goalColorForKey(colorKey),
            singleLine = true
        )
        if (initial.kind == "LINK") {
            NoesisFormField(
                value = targetUri,
                onValueChange = { targetUri = it },
                label = "URL",
                placeholder = "https://...",
                accent = goalColorForKey(colorKey),
                autoCapitalize = false,
                singleLine = true
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isRussian) "Цвет иконки" else "Icon Colour",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoesisGoalColorOptions.forEach { opt ->
                    val active = colorKey == opt.key
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(opt.color)
                            .border(if (active) 2.5.dp else 1.dp, if (active) colors.textPrimary else Color.Transparent, CircleShape)
                            .clickable { haptics.tick(); colorKey = opt.key },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        NoesisPrimaryButton(
            text = if (isRussian) "Сохранить" else "Save",
            icon = Icons.Rounded.Check,
            containerColor = colors.accentStrategy,
            contentColor = colors.onAccent,
            enabled = title.isNotBlank(),
            onClick = {
                onSave(
                    initial.copy(
                        title = title.trim(),
                        targetUri = if (initial.kind == "LINK") targetUri.trim() else initial.targetUri,
                        colorKey = colorKey
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ToolsAiShortcutEditorDialog(
    initial: GeminiShortcutEntity?,
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (GeminiShortcutEntity) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    var title by remember(initial?.id, isRussian) { mutableStateOf(initial?.localizedTitle(isRussian) ?: "") }
    var prompt by remember(initial?.id, isRussian) { mutableStateOf(initial?.localizedPrompt(isRussian) ?: "") }
    var chatUrl by remember(initial?.id) { mutableStateOf(initial?.chatUrl ?: "") }
    var colorKey by remember(initial?.id) { mutableStateOf(initial?.resolvedColorKey() ?: "blue") }
    var showChatUrlField by remember(initial?.id) { mutableStateOf(initial?.chatUrl?.isNotBlank() == true) }

    ToolsFormBottomSheet(
        title = if (initial == null) (if (isRussian) "Новая кнопка ИИ" else "New AI Shortcut")
        else (if (isRussian) "Редактировать кнопку" else "Edit AI Shortcut"),
        onDismiss = onDismiss,
        onDelete = onDelete
    ) {
        NoesisFormField(
            value = title,
            onValueChange = { title = it },
            label = if (isRussian) "Название" else "Title",
            placeholder = if (isRussian) "Например: Разбор задачи" else "e.g. Problem Breakdown",
            accent = goalColorForKey(colorKey),
            singleLine = true
        )
        NoesisFormField(
            value = prompt,
            onValueChange = { prompt = it },
            label = if (isRussian) "Промпт" else "Prompt",
            placeholder = if (isRussian) "Текст, который скопируется перед открытием ИИ..." else "Prompt copied automatically before opening AI...",
            accent = goalColorForKey(colorKey),
            minLines = 4,
            maxLines = 8
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isRussian) "Цвет акцента" else "Accent Colour",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoesisGoalColorOptions.forEach { opt ->
                    val active = colorKey == opt.key
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(opt.color)
                            .border(if (active) 2.5.dp else 1.dp, if (active) colors.textPrimary else Color.Transparent, CircleShape)
                            .clickable { haptics.tick(); colorKey = opt.key },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        if (showChatUrlField) {
            NoesisFormField(
                value = chatUrl,
                onValueChange = { chatUrl = it },
                label = if (isRussian) "Ссылка на чат" else "Chat URL",
                placeholder = "https://...",
                accent = colors.accentStrategy,
                autoCapitalize = false,
                singleLine = true
            )
        } else {
            Text(
                text = if (isRussian) "+ Ссылка на чат (необязательно)" else "+ Chat link (optional)",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accentStrategy,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { haptics.tick(); showChatUrlField = true }
                    .padding(vertical = 4.dp)
            )
        }
        NoesisPrimaryButton(
            text = if (isRussian) "Сохранить" else "Save",
            icon = Icons.Rounded.Check,
            containerColor = colors.accentStrategy,
            contentColor = colors.onAccent,
            enabled = title.isNotBlank() && prompt.isNotBlank(),
            onClick = {
                val base = initial ?: GeminiShortcutEntity(title = title.trim(), promptText = prompt.trim())
                onSave(
                    base.copy(
                        title = title.trim(),
                        subtitle = "",
                        promptText = prompt.trim(),
                        chatUrl = chatUrl.trim(),
                        colorKey = colorKey,
                        builtInKey = ""
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun resolveToolDocumentName(context: android.content.Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx).orEmpty()
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "PDF"
}
