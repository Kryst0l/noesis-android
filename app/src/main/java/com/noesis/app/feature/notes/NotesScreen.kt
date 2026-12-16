package com.noesis.app.feature.notes

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisFluidSlider
import com.noesis.app.core.designsystem.NoesisSentenceKeyboardOptions
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.core.richtext.KeepInlineFormatBar
import com.noesis.app.core.richtext.KeepRichEditorState
import com.noesis.app.core.richtext.KeepSeamlessRichEditor
import com.noesis.app.core.richtext.RichTextCodec
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.RichNoteEntity
import com.noesis.app.data.local.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1:1 Google Keep-inspired Rich Notebook («Заметки» / "Notes") with:
 * - True 2-column Masonry Staggered Grid + List view + Sort (`edited | created | title`) + Archive + Multi-select
 * - 12 authentic adaptive Keep card colours + 6 scenic illustrated backgrounds
 * - Borderless fullscreen editor with keyboard-docked bottom `[+]` `[🎨]` `[A]` `[⋮]` and `H1 H2 Aa B I U S` format bar
 * - Photo camera/gallery attachments, Finger Drawing canvas, Voice Dictation, and interactive Tick-Boxes
 * - Clean Selectable Neural Multilingual TTS Studio with engine/voice/sample-preview bottom sheet
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(
    repository: CognitiveRepository,
    onEditorVisibilityChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val isRu = strings.isRussian
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val allNotes by repository.observeRichNotes().collectAsState(initial = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var gridMode by remember { mutableStateOf(true) }
    var activeNote by remember { mutableStateOf<RichNoteEntity?>(null) }

    LaunchedEffect(activeNote != null) {
        onEditorVisibilityChange(activeNote != null)
    }
    DisposableEffect(Unit) {
        onDispose { onEditorVisibilityChange(false) }
    }

    // Long-press multi-select batch bar
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showBatchColorDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val availableTags = remember(allNotes) {
        allNotes.map { it.folderTag.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }
    val archivedCount = remember(allNotes) { allNotes.count { it.isArchived } }

    val filteredNotes = remember(allNotes, searchQuery, selectedTag, showArchived, settings.notesSortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = allNotes.filter { n ->
            val archiveOk = n.isArchived == showArchived
            val tagOk = selectedTag.isEmpty() || n.folderTag.equals(selectedTag, ignoreCase = true)
            val checklistText = if (n.isChecklist) {
                KeepChecklistCodec.decode(n.checklistJson).joinToString(" ") { it.text }
            } else ""
            val queryOk = q.isEmpty() ||
                n.title.lowercase().contains(q) ||
                n.plainPreview.lowercase().contains(q) ||
                n.folderTag.lowercase().contains(q) ||
                checklistText.lowercase().contains(q) ||
                RichTextCodec.extractPlainText(n.richBody).lowercase().contains(q)
            archiveOk && tagOk && queryOk
        }
        when (settings.notesSortMode) {
            "created" -> matched.sortedWith(compareByDescending<RichNoteEntity> { it.isPinned }.thenByDescending { it.createdAt })
            "title" -> matched.sortedWith(compareByDescending<RichNoteEntity> { it.isPinned }.thenBy { it.title.ifBlank { it.plainPreview }.lowercase() })
            else -> matched.sortedWith(compareByDescending<RichNoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
        }
    }

    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.isPinned } }
    val regularNotes = remember(filteredNotes) { filteredNotes.filter { !it.isPinned } }

    fun toggleSelection(noteId: Long) {
        haptics.tick()
        selectedIds = if (noteId in selectedIds) selectedIds - noteId else selectedIds + noteId
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (colors.isGlass) Color.Transparent else colors.bgVoid)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Floating Keep Pill Search Bar OR Multi-Select Contextual Bar
            if (selectedIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.accentStrategy.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textPrimary)
                    }
                    Text(
                        text = "${selectedIds.size}",
                        style = NoesisTextStyles.TabularMetric.copy(fontSize = 17.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val targets = allNotes.filter { it.id in selectedIds }
                        val allPinned = targets.all { it.isPinned }
                        scope.launch {
                            targets.forEach { repository.saveRichNote(it.copy(isPinned = !allPinned)) }
                            selectedIds = emptySet()
                        }
                    }) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = colors.textPrimary)
                    }
                    IconButton(onClick = { showBatchColorDialog = true }) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.textPrimary)
                    }
                    IconButton(onClick = {
                        val targets = allNotes.filter { it.id in selectedIds }
                        scope.launch {
                            targets.forEach { repository.saveRichNote(it.copy(isArchived = !showArchived, isPinned = false)) }
                            selectedIds = emptySet()
                        }
                    }) {
                        Icon(if (showArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive, contentDescription = null, tint = colors.textPrimary)
                    }
                    IconButton(onClick = { showBatchDeleteConfirm = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.danger)
                    }
                }
            } else {
                // Keep-style Top Search Capsule (comfortable touch targets, no SwapVert arrows!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surface1)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(28.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            showArchived = !showArchived
                        },
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = if (showArchived) Icons.Rounded.Archive else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (showArchived) colors.accentStrategy else colors.textSecondary,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = when {
                                    showArchived -> if (isRu) "Архив заметок..." else "Search Archive..."
                                    else -> if (isRu) "Искать в заметках" else "Search Keep"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentStrategy),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
                        }
                    }

                    // 1-col / 2-col Staggered Grid toggle
                    IconButton(
                        onClick = { haptics.tick(); gridMode = !gridMode },
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = if (gridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // Label & Archive Quick Chips Row
            if (availableTags.isNotEmpty() || archivedCount > 0 || showArchived) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KeepTagPill(
                        label = if (isRu) "Все" else "All",
                        active = selectedTag.isEmpty() && !showArchived
                    ) {
                        haptics.tick()
                        selectedTag = ""
                        showArchived = false
                    }
                    availableTags.forEach { tag ->
                        KeepTagPill(label = tag, active = selectedTag == tag) {
                            haptics.tick()
                            selectedTag = if (selectedTag == tag) "" else tag
                        }
                    }
                    if (archivedCount > 0 || showArchived) {
                        KeepTagPill(
                            label = if (isRu) "Архив ($archivedCount)" else "Archive ($archivedCount)",
                            active = showArchived
                        ) {
                            haptics.tick()
                            showArchived = !showArchived
                        }
                    }
                }
            }

            // 2-Column Masonry Staggered Grid (variable heights like real Google Keep!)
            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showArchived) {
                            if (isRu) "В архиве пока пусто" else "Archive is empty"
                        } else {
                            if (isRu) "Нажмите +, чтобы создать заметку" else "Tap + to capture a note"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(if (gridMode) 2 else 1),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp
                ) {
                    if (pinnedNotes.isNotEmpty()) {
                        item(key = "hdr_pin", span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                text = if (isRu) "Закрепленные" else "Pinned",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        items(pinnedNotes, key = { "pin_${it.id}" }) { note ->
                            KeepPreviewCard(
                                note = note,
                                isSelected = note.id in selectedIds,
                                onClick = {
                                    if (selectedIds.isNotEmpty()) toggleSelection(note.id)
                                    else { haptics.tick(); activeNote = note }
                                },
                                onLongClick = { toggleSelection(note.id) }
                            )
                        }
                    }

                    if (regularNotes.isNotEmpty()) {
                        if (pinnedNotes.isNotEmpty()) {
                            item(key = "hdr_other", span = StaggeredGridItemSpan.FullLine) {
                                Text(
                                    text = if (isRu) "Другие" else "Others",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 2.dp)
                                )
                            }
                        }
                        items(regularNotes, key = { "reg_${it.id}" }) { note ->
                            KeepPreviewCard(
                                note = note,
                                isSelected = note.id in selectedIds,
                                onClick = {
                                    if (selectedIds.isNotEmpty()) toggleSelection(note.id)
                                    else { haptics.tick(); activeNote = note }
                                },
                                onLongClick = { toggleSelection(note.id) }
                            )
                        }
                    }
                }
            }
        }

        // Large Rounded-Square Google Keep '+' FAB
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .size(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.accentStrategy)
                .clickable {
                    haptics.confirm()
                    activeNote = RichNoteEntity(folderTag = selectedTag)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addButton, tint = colors.onAccent, modifier = Modifier.size(28.dp))
        }

        // In-Window Full-Screen Google Keep Note Editor (shares MainActivity's real IME window -> toolbar stays glued above keyboard!)
        val openNote = activeNote
        if (openNote != null) {
            KeepFullNoteEditorOverlay(
                initial = openNote,
                settings = settings,
                isRussian = isRu,
                onUpdateTtsRate = { lang, rate -> scope.launch { repository.prefs.setTtsRate(lang, rate) } },
                onUpdateTtsEngine = { eng -> scope.launch { repository.prefs.setTtsEnginePkg(eng) } },
                onUpdateTtsVoice = { lang, voice -> scope.launch { repository.prefs.setTtsVoiceForLang(lang, voice) } },
                onUpdateTtsPitch = { pitch -> scope.launch { repository.prefs.setTtsPitch(pitch) } },
                onToggleTtsHighlight = { enabled -> scope.launch { repository.prefs.setTtsHighlightSpokenText(enabled) } },
                onDuplicate = { copyEntity ->
                    scope.launch {
                        repository.saveRichNote(copyEntity.copy(id = 0L, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
                    }
                },
                onDelete = if (openNote.id != 0L) {
                    {
                        activeNote = null
                        scope.launch { repository.deleteRichNote(openNote) }
                    }
                } else null,
                onSaveAndClose = { saved ->
                    activeNote = null
                    val hasContent = saved.title.isNotBlank() ||
                        RichTextCodec.extractPlainText(saved.richBody).isNotBlank() ||
                        KeepChecklistCodec.decode(saved.checklistJson).any { it.text.isNotBlank() } ||
                        KeepMediaStore.decodePaths(saved.mediaPathsJson).isNotEmpty()
                    if (hasContent || saved.id != 0L) {
                        scope.launch { repository.saveRichNote(saved) }
                    }
                }
            )
        }
    }

    // Multi-Select Batch Colour Picker
    if (showBatchColorDialog) {
        AlertDialog(
            onDismissRequest = { showBatchColorDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Цвет выбранных заметок" else "Colour Selected Notes", color = colors.textPrimary) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KeepNoteColor.entries.forEach { kc ->
                        val sw = kc.resolveBg(colors.isDark) ?: colors.surface2
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(sw)
                                .border(1.dp, colors.borderStrong, CircleShape)
                                .clickable {
                                    val targets = allNotes.filter { it.id in selectedIds }
                                    showBatchColorDialog = false
                                    scope.launch {
                                        targets.forEach { repository.saveRichNote(it.copy(colorKey = kc.key)) }
                                        selectedIds = emptySet()
                                    }
                                }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchColorDialog = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Удалить заметки (${selectedIds.size})?" else "Delete ${selectedIds.size} notes?", color = colors.textPrimary) },
            confirmButton = {
                TextButton(onClick = {
                    val targets = allNotes.filter { it.id in selectedIds }
                    showBatchDeleteConfirm = false
                    selectedIds = emptySet()
                    scope.launch { targets.forEach { repository.deleteRichNote(it) } }
                }) { Text(strings.delete, color = colors.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text(strings.cancel, color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun KeepTagPill(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) colors.accentStrategy else colors.surface1)
            .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) colors.onAccent else colors.textSecondary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeepPreviewCard(
    note: RichNoteEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val keepCol = KeepNoteColor.fromKey(note.colorKey)
    val tintBg = keepCol.resolveBg(colors.isDark)
    val cardBg = tintBg ?: colors.surface1
    val hasSceneBg = note.backgroundKey != "none"
    val borderCol = when {
        isSelected -> colors.accentStrategy
        tintBg != null || hasSceneBg -> Color.Transparent
        else -> colors.borderStrong.copy(alpha = 0.7f)
    }
    val mediaPaths = remember(note.mediaPathsJson) { KeepMediaStore.decodePaths(note.mediaPathsJson) }
    val checklistItems = remember(note.checklistJson, note.isChecklist) {
        if (note.isChecklist) KeepChecklistCodec.decode(note.checklistJson) else emptyList()
    }
    val richAnnotated = remember(note.richBody, colors.isDark) {
        val doc = RichTextCodec.decode(note.richBody)
        RichTextCodec.buildAnnotated(doc, colors.isDark, baseFontSizeSp = 13.5f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(if (isSelected) 2.5.dp else 1.dp, borderCol, RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        if (hasSceneBg) {
            KeepBackgroundCanvas(
                backgroundKey = note.backgroundKey,
                isDark = colors.isDark,
                modifier = Modifier.matchParentSize()
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            // Hero attachment preview at top of card if present
            if (mediaPaths.isNotEmpty()) {
                KeepLocalThumb(
                    path = mediaPaths.first(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val cardPrimaryInk = if (colors.isDark) Color.White else colors.textPrimary
                val cardSecondaryInk = if (colors.isDark) Color(0xE0FFFFFF) else colors.textSecondary
                val cardMutedInk = if (colors.isDark) Color(0x88FFFFFF) else colors.textTertiary
                if (note.title.isNotBlank()) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, lineHeight = 20.sp),
                        color = cardPrimaryInk,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (note.isChecklist && checklistItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        checklistItems.take(6).forEach { ci ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (ci.checked) "☑" else "☐",
                                    fontSize = 13.sp,
                                    color = if (ci.checked) cardMutedInk else cardSecondaryInk
                                )
                                Text(
                                    text = ci.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ci.checked) cardMutedInk else cardSecondaryInk,
                                    textDecoration = if (ci.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (checklistItems.size > 6) {
                            Text(
                                text = "+${checklistItems.size - 6}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cardMutedInk
                            )
                        }
                    }
                } else if (richAnnotated.isNotEmpty()) {
                    Text(
                        text = richAnnotated,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                        color = cardSecondaryInk,
                        maxLines = 9,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (note.folderTag.isNotBlank() || mediaPaths.size > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (note.folderTag.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (colors.isDark) Color(0x33FFFFFF) else Color(0x14000000))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(note.folderTag, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
                            }
                        }
                        if (mediaPaths.size > 1) {
                            Text("+${mediaPaths.size - 1} img", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepLocalThumb(
    path: String,
    preserveAspect: Boolean = false,
    maxHeightDp: Int = 460,
    modifier: Modifier = Modifier
) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, path, preserveAspect) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                val targetMax = if (preserveAspect) 1440 else 720
                var sample = 1
                while (maxSide / (sample * 2) >= targetMax) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val loaded = bmp
    if (loaded != null) {
        val ratio = (loaded.width.toFloat() / loaded.height.toFloat().coerceAtLeast(1f)).coerceIn(0.42f, 2.4f)
        if (preserveAspect) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = maxHeightDp.dp)
                    .aspectRatio(ratio, matchHeightConstraintsFirst = false)
            )
        } else {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    } else {
        Box(modifier = modifier.height(140.dp).background(Color(0x22888888)))
    }
}

// ==================== FULL-WINDOW GOOGLE KEEP EDITOR (NO DIALOG!) ====================

@Composable
private fun KeepFullNoteEditorOverlay(
    initial: RichNoteEntity,
    settings: UserSettings,
    isRussian: Boolean,
    onUpdateTtsRate: (String, Float) -> Unit,
    onUpdateTtsEngine: (String) -> Unit,
    onUpdateTtsVoice: (String, String) -> Unit,
    onUpdateTtsPitch: (Float) -> Unit,
    onToggleTtsHighlight: (Boolean) -> Unit,
    onDuplicate: (RichNoteEntity) -> Unit,
    onDelete: (() -> Unit)?,
    onSaveAndClose: (RichNoteEntity) -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()

    var title by remember { mutableStateOf(initial.title) }
    var richBody by remember { mutableStateOf(initial.richBody) }
    var colorKey by remember { mutableStateOf(initial.colorKey) }
    var backgroundKey by remember { mutableStateOf(initial.backgroundKey) }
    var folderTag by remember { mutableStateOf(initial.folderTag) }
    var isPinned by remember { mutableStateOf(initial.isPinned) }
    var isArchived by remember { mutableStateOf(initial.isArchived) }
    var isChecklist by remember { mutableStateOf(initial.isChecklist) }
    val checklistItems = remember {
        mutableStateListOf<KeepChecklistItem>().apply {
            addAll(KeepChecklistCodec.decode(initial.checklistJson))
        }
    }
    var completedCollapsed by remember { mutableStateOf(false) }
    var mediaPaths by remember { mutableStateOf(KeepMediaStore.decodePaths(initial.mediaPathsJson)) }
    var previewLightboxPath by remember { mutableStateOf<String?>(null) }
    var primaryLatinLang by remember { mutableStateOf(initial.primaryLatinLang.ifBlank { "en" }) }

    val richEditorState = remember(initial.id) {
        KeepRichEditorState(initial.richBody) { encoded -> richBody = encoded }
    }
    val titleFocusRequester = remember { FocusRequester() }
    LaunchedEffect(initial.id) {
        if (initial.id == 0L && title.isEmpty() && richBody.isEmpty() && checklistItems.all { it.text.isBlank() }) {
            kotlinx.coroutines.delay(60L)
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    var showFormatBar by remember { mutableStateOf(false) }
    var showInsertSheet by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showDrawingPad by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRepeatMenu by remember { mutableStateOf(false) }

    // TTS Floating Player Bar & Voice Studio Sheet
    var showTtsBar by remember { mutableStateOf(false) }
    var showTtsVoiceSheet by remember { mutableStateOf(false) }

    val ttsController = remember { MultilingualTtsController(context, settings.ttsEnginePkg) }
    val ttsState by ttsController.state.collectAsState()
    val ratesMap = remember(settings.ttsRatesJson) { settings.ttsRatesMap() }
    val voicesMap = remember(settings.ttsVoicesJson) { settings.ttsVoicesMap() }

    LaunchedEffect(ratesMap) { ttsController.updateRates(ratesMap) }
    LaunchedEffect(voicesMap) { ttsController.updatePreferredVoices(voicesMap) }
    LaunchedEffect(settings.ttsPitch) { ttsController.updatePitch(settings.ttsPitch) }
    DisposableEffect(Unit) { onDispose { ttsController.release() } }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            KeepMediaStore.saveBitmap(context, bmp)?.let { path ->
                mediaPaths = mediaPaths + path
            }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            KeepMediaStore.copyUri(context, uri)?.let { path ->
                mediaPaths = mediaPaths + path
            }
        }
    }

    fun buildCurrentEntity(archiveOverride: Boolean = isArchived): RichNoteEntity {
        val encodedChecklist = if (isChecklist) KeepChecklistCodec.encode(checklistItems.toList()) else ""
        val preview = if (isChecklist) {
            checklistItems.filter { it.text.isNotBlank() }.take(6).joinToString("\n") {
                "${if (it.checked) "☑" else "☐"} ${it.text}"
            }
        } else {
            RichTextCodec.extractPlainPreview(richBody, 220)
        }
        return initial.copy(
            title = title.trim(),
            richBody = richBody,
            plainPreview = preview,
            colorKey = colorKey,
            backgroundKey = backgroundKey,
            folderTag = folderTag.trim(),
            isPinned = isPinned,
            isArchived = archiveOverride,
            isChecklist = isChecklist,
            checklistJson = encodedChecklist,
            mediaPathsJson = KeepMediaStore.encodePaths(mediaPaths),
            primaryLatinLang = primaryLatinLang,
            updatedAt = System.currentTimeMillis()
        )
    }

    val speakablePlainText = remember(richBody, isChecklist, checklistItems.size, checklistItems.toList()) {
        if (isChecklist) checklistItems.filter { it.text.isNotBlank() }.joinToString("\n") { it.text }
        else RichTextCodec.extractPlainText(richBody)
    }

    val keepCol = KeepNoteColor.fromKey(colorKey)
    val surfaceBg = keepCol.resolveBg(colors.isDark) ?: colors.bgVoid
    val noteTextColor = if (colors.isDark) Color.White else colors.textPrimary
    val noteHintColor = if (colors.isDark) Color(0x99FFFFFF) else colors.textTertiary
    val chromePillBg = if (colors.isDark) Color(0x28FFFFFF) else Color(0x14000000)
    val bottomDockBg = if (keepCol == KeepNoteColor.DEFAULT) colors.surface1 else surfaceBg

    fun openExclusiveSheet(target: String) {
        showInsertSheet = target == "insert"
        showPaletteSheet = target == "palette"
        showMoreSheet = target == "more"
        showTtsVoiceSheet = target == "tts"
    }

    val anySheetOpen = showInsertSheet || showPaletteSheet || showMoreSheet || showTtsVoiceSheet

    BackHandler {
        when {
            previewLightboxPath != null -> previewLightboxPath = null
            anySheetOpen -> {
                showInsertSheet = false
                showPaletteSheet = false
                showMoreSheet = false
                showTtsVoiceSheet = false
            }
            else -> {
                ttsController.stop()
                onSaveAndClose(buildCurrentEntity())
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = surfaceBg) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (backgroundKey != "none") {
                KeepBackgroundCanvas(
                    backgroundKey = backgroundKey,
                    isDark = colors.isDark,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            ) {
                // Top Bar (Back + Voice, Pin, Archive)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { ttsController.stop(); onSaveAndClose(buildCurrentEntity()) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = noteTextColor)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        KeepTopPillIcon(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            active = showTtsBar || ttsState.isPlaying || ttsState.isPaused,
                            pillBg = chromePillBg,
                            activeBg = colors.accentStrategy.copy(alpha = 0.25f),
                            tint = if (showTtsBar || ttsState.isPlaying || ttsState.isPaused) colors.accentStrategy else noteTextColor
                        ) {
                            haptics.tick()
                            showTtsBar = !showTtsBar
                        }
                        KeepTopPillIcon(
                            icon = Icons.Rounded.PushPin,
                            active = isPinned,
                            pillBg = chromePillBg,
                            activeBg = colors.accentFocus.copy(alpha = 0.28f),
                            tint = if (isPinned) colors.accentFocus else noteTextColor
                        ) {
                            haptics.tick()
                            isPinned = !isPinned
                        }
                        KeepTopPillIcon(
                            icon = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            active = isArchived,
                            pillBg = chromePillBg,
                            activeBg = colors.accentChess.copy(alpha = 0.25f),
                            tint = if (isArchived) colors.accentChess else noteTextColor
                        ) {
                            haptics.confirm()
                            ttsController.stop()
                            onSaveAndClose(buildCurrentEntity(archiveOverride = !isArchived))
                        }
                    }
                }

                // Main Scrollable Canvas
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Uncropped Full-Width Photos & Drawings (tap to open full-screen viewer!)
                    if (mediaPaths.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            mediaPaths.forEach { path ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0x18000000))
                                        .clickable { previewLightboxPath = path }
                                ) {
                                    KeepLocalThumb(
                                        path = path,
                                        preserveAspect = true,
                                        maxHeightDp = 460,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xA8000000))
                                            .clickable { mediaPaths = mediaPaths - path },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Borderless Keep Title
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        if (title.isEmpty()) {
                            Text(
                                text = if (isRussian) "Заголовок" else "Title",
                                style = TextStyle(fontSize = 24.sp, color = noteHintColor)
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { next -> title = autoCapitalizeFirstChar(title, next) },
                            keyboardOptions = NoesisSentenceKeyboardOptions,
                            textStyle = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium,
                                color = noteTextColor
                            ),
                            cursorBrush = SolidColor(colors.accentStrategy),
                            modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester)
                        )
                    }

                    // Body: Interactive Keep Checklist OR Live TTS Highlight Reader OR Seamless Rich Editor
                    if (isChecklist) {
                        val unchecked = checklistItems.filter { !it.checked }
                        val checked = checklistItems.filter { it.checked }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            unchecked.forEach { item ->
                                KeepChecklistRow(
                                    item = item,
                                    textColor = noteTextColor,
                                    hintColor = noteHintColor,
                                    accent = colors.accentStrategy,
                                    onToggle = {
                                        haptics.confirm()
                                        val idx = checklistItems.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) checklistItems[idx] = item.copy(checked = true)
                                    },
                                    onTextChange = { newText ->
                                        val idx = checklistItems.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) {
                                            val cap = autoCapitalizeFirstChar(checklistItems[idx].text, newText)
                                            checklistItems[idx] = item.copy(text = cap)
                                        }
                                    },
                                    onRemove = { checklistItems.removeAll { it.id == item.id } }
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.tick()
                                        checklistItems.add(KeepChecklistItem(text = "", checked = false))
                                    }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = noteHintColor, modifier = Modifier.size(21.dp))
                                Text(
                                    text = if (isRussian) "Пункт списка" else "List item",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = noteHintColor
                                )
                            }

                            if (checked.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(noteHintColor.copy(alpha = 0.25f))
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { completedCollapsed = !completedCollapsed }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (completedCollapsed) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = noteHintColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = if (isRussian) "Отмеченные (${checked.size})" else "Checked (${checked.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = noteHintColor
                                    )
                                }
                                if (!completedCollapsed) {
                                    checked.forEach { item ->
                                        KeepChecklistRow(
                                            item = item,
                                            textColor = noteTextColor,
                                            hintColor = noteHintColor,
                                            accent = colors.accentStrategy,
                                            onToggle = {
                                                haptics.tick()
                                                val idx = checklistItems.indexOfFirst { it.id == item.id }
                                                if (idx >= 0) checklistItems[idx] = item.copy(checked = false)
                                            },
                                            onTextChange = { newText ->
                                                val idx = checklistItems.indexOfFirst { it.id == item.id }
                                                if (idx >= 0) checklistItems[idx] = item.copy(text = newText)
                                            },
                                            onRemove = { checklistItems.removeAll { it.id == item.id } }
                                        )
                                    }
                                }
                            }
                        }
                    } else if ((ttsState.isPlaying || ttsState.isPaused) && settings.ttsHighlightSpokenText && speakablePlainText.isNotBlank()) {
                        // Live Spoken-Text Highlight Reader (tap any sentence/paragraph to jump straight there!)
                        val highlightBg = if (colors.isDark) Color(0x8A787616) else Color(0x66FACC15)
                        val annotatedSpoken = remember(speakablePlainText, ttsState.activeStartChar, ttsState.activeEndChar, noteTextColor, highlightBg) {
                            buildAnnotatedString {
                                append(speakablePlainText)
                                val s = ttsState.activeStartChar
                                val e = ttsState.activeEndChar
                                if (s in 0 until speakablePlainText.length && e in (s + 1)..speakablePlainText.length) {
                                    addStyle(SpanStyle(background = highlightBg, color = noteTextColor), s, e)
                                }
                            }
                        }
                        @Suppress("DEPRECATION")
                        ClickableText(
                            text = annotatedSpoken,
                            style = TextStyle(
                                color = noteTextColor,
                                fontSize = 17.sp,
                                lineHeight = 27.sp
                            ),
                            onClick = { offset ->
                                haptics.tick()
                                ttsController.jumpToCharOffset(speakablePlainText, offset, primaryLatinLang)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        KeepSeamlessRichEditor(
                            state = richEditorState,
                            placeholder = if (isRussian) "Заметка" else "Note",
                            textColor = noteTextColor,
                            hintColor = noteHintColor,
                            cursorColor = colors.accentStrategy,
                            isDark = colors.isDark
                        )
                    }

                    if (folderTag.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(chromePillBg)
                                .clickable { showTagDialog = true }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(folderTag, style = MaterialTheme.typography.labelMedium, color = noteTextColor)
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Upgraded Speechify/ReadEra-inspired Bottom TTS Reader Bar (with Repeat Mode Dropdown!)
                if (showTtsBar || ttsState.isPlaying || ttsState.isPaused) {
                    val curRate = ratesMap[if (isRussian) "ru" else "en"] ?: 1.0f
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface1)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Close X
                            IconButton(
                                onClick = { ttsController.stop(); showTtsBar = false },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(21.dp))
                            }

                            // Studio Settings gear
                            IconButton(
                                onClick = { haptics.tick(); openExclusiveSheet("tts") },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                            }

                            // Prev + Big Center Play/Pause + Next
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    enabled = ttsState.isPlaying || ttsState.isPaused,
                                    onClick = { haptics.tick(); ttsController.stepUnit(-1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.SkipPrevious,
                                        contentDescription = null,
                                        tint = if (ttsState.isPlaying || ttsState.isPaused) colors.textPrimary else colors.textTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentStrategy)
                                        .clickable {
                                            haptics.confirm()
                                            when {
                                                ttsState.isPlaying -> ttsController.pause()
                                                ttsState.isPaused -> ttsController.resume()
                                                else -> ttsController.playText(speakablePlainText, primaryLatinLang, 0)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (ttsState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                IconButton(
                                    enabled = ttsState.isPlaying || ttsState.isPaused,
                                    onClick = { haptics.tick(); ttsController.stepUnit(+1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = if (ttsState.isPlaying || ttsState.isPaused) colors.textPrimary else colors.textTertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Quick Speed Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .clickable {
                                        haptics.tick()
                                        val steps = listOf(0.8f, 1.0f, 1.2f, 1.4f, 1.6f)
                                        val next = steps.firstOrNull { it > curRate + 0.05f } ?: steps.first()
                                        val langKey = if (isRussian) "ru" else "en"
                                        onUpdateTtsRate(langKey, next)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${"%.1f".format(curRate)}×",
                                    style = NoesisTextStyles.TabularMetric.copy(fontSize = 12.5.sp),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Repeat Mode Dropdown Trigger (Off / Sentence / Paragraph / Full Note)
                            Box {
                                val repeatActive = ttsState.repeatMode != TtsRepeatMode.OFF
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (repeatActive) colors.accentStrategy.copy(alpha = 0.20f) else Color.Transparent)
                                        .clickable { haptics.tick(); showRepeatMenu = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = null,
                                        tint = if (repeatActive) colors.accentStrategy else colors.textPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showRepeatMenu,
                                    onDismissRequest = { showRepeatMenu = false },
                                    modifier = Modifier.background(colors.surface2)
                                ) {
                                    TtsRepeatMode.entries.forEach { mode ->
                                        val sel = ttsState.repeatMode == mode
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (isRussian) mode.labelRu else mode.labelEn,
                                                    color = if (sel) colors.accentStrategy else colors.textPrimary,
                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            leadingIcon = if (sel) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(18.dp)) }
                                            } else null,
                                            onClick = {
                                                haptics.tick()
                                                showRepeatMenu = false
                                                ttsController.setRepeatMode(mode)
                                                if (ttsState.isPlaying || ttsState.isPaused) {
                                                    ttsController.playText(speakablePlainText, primaryLatinLang, ttsState.activeUnitIndex.coerceAtLeast(0))
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Compact bottom status line (Unit count + Repeat mode indicator)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (ttsState.totalUnits > 0 && ttsState.activeUnitIndex >= 0) {
                                    "${ttsState.activeUnitIndex + 1} / ${ttsState.totalUnits}"
                                } else {
                                    if (isRussian) "Готов к озвучке" else "Ready to read"
                                },
                                style = NoesisTextStyles.TabularMetric.copy(fontSize = 11.5.sp),
                                color = colors.textTertiary
                            )
                            Text(
                                text = (if (isRussian) "Повтор: " else "Repeat: ") +
                                    (if (isRussian) ttsState.repeatMode.labelRu else ttsState.repeatMode.labelEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ttsState.repeatMode != TtsRepeatMode.OFF) colors.accentStrategy else colors.textTertiary
                            )
                        }
                    }
                }

                // Keyboard-Glued Google Keep Bottom Dock
                NoesisDivider()
                if (showFormatBar && !isChecklist) {
                    KeepInlineFormatBar(
                        state = richEditorState,
                        containerColor = bottomDockBg,
                        activePillColor = chromePillBg,
                        contentColor = noteTextColor,
                        isDark = colors.isDark,
                        onClose = { showFormatBar = false }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bottomDockBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            KeepBottomSquareBtn(Icons.Rounded.AddBox, chromePillBg, noteTextColor) {
                                haptics.tick()
                                openExclusiveSheet("insert")
                            }
                            KeepBottomSquareBtn(Icons.Rounded.Palette, chromePillBg, noteTextColor) {
                                haptics.tick()
                                openExclusiveSheet("palette")
                            }
                            if (!isChecklist) {
                                KeepBottomSquareBtn(Icons.Rounded.TextFormat, chromePillBg, noteTextColor) {
                                    haptics.tick()
                                    showFormatBar = true
                                }
                            }
                        }

                        if (!isChecklist && (richEditorState.canUndo || richEditorState.canRedo)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(enabled = richEditorState.canUndo, onClick = { richEditorState.undo() }, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = null,
                                        tint = if (richEditorState.canUndo) noteTextColor else noteHintColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                IconButton(enabled = richEditorState.canRedo, onClick = { richEditorState.redo() }, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Redo,
                                        contentDescription = null,
                                        tint = if (richEditorState.canRedo) noteTextColor else noteHintColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        IconButton(onClick = { haptics.tick(); openExclusiveSheet("more") }, modifier = Modifier.size(46.dp)) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = noteTextColor, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }

            // [+] Insert Sheet (Voice Note removed as requested!)
            KeepInWindowBottomSheet(
                visible = showInsertSheet,
                containerColor = colors.surface1,
                onDismiss = { showInsertSheet = false }
            ) {
                KeepSheetRow(Icons.Rounded.CameraAlt, if (isRussian) "Сделать фото" else "Take photo") {
                    showInsertSheet = false
                    runCatching { cameraLauncher.launch(null) }
                }
                KeepSheetRow(Icons.Rounded.Image, if (isRussian) "Добавить картинку" else "Add image") {
                    showInsertSheet = false
                    galleryLauncher.launch("image/*")
                }
                KeepSheetRow(Icons.Rounded.Brush, if (isRussian) "Рисунок" else "Drawing") {
                    showInsertSheet = false
                    showDrawingPad = true
                }
                KeepSheetRow(
                    Icons.Rounded.CheckBox,
                    if (isChecklist) {
                        if (isRussian) "Убрать флажки" else "Hide tick boxes"
                    } else {
                        if (isRussian) "Флажки (список)" else "Tick boxes"
                    }
                ) {
                    showInsertSheet = false
                    if (!isChecklist) {
                        checklistItems.clear()
                        checklistItems.addAll(KeepChecklistCodec.fromRichBody(richBody))
                        isChecklist = true
                    } else {
                        val plain = KeepChecklistCodec.toPlainBody(checklistItems)
                        checklistItems.clear()
                        isChecklist = false
                        richBody = plain
                        richEditorState.onValueChange(androidx.compose.ui.text.input.TextFieldValue(plain))
                    }
                }
            }

                // [🎨] Colour & Scenic Background Sheet
                KeepInWindowBottomSheet(
                    visible = showPaletteSheet,
                    containerColor = colors.surface1,
                    onDismiss = { showPaletteSheet = false }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(if (isRussian) "Цвет" else "Colour", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KeepNoteColor.entries.forEach { kc ->
                                val active = KeepNoteColor.fromKey(colorKey) == kc
                                val bg = kc.resolveBg(colors.isDark) ?: colors.surface2
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(bg)
                                        .border(
                                            if (active) 2.5.dp else 1.dp,
                                            if (active) colors.accentStrategy else colors.borderStrong,
                                            CircleShape
                                        )
                                        .clickable { haptics.tick(); colorKey = kc.key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                                    } else if (kc == KeepNoteColor.DEFAULT) {
                                        Text("∅", color = colors.textSecondary, fontSize = 18.sp)
                                    }
                                }
                            }
                        }

                        Text(if (isRussian) "Фон" else "Background", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KeepBackgroundPreset.entries.forEach { bgPreset ->
                                val active = backgroundKey == bgPreset.key
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(colors.surface2)
                                            .border(
                                                if (active) 2.5.dp else 1.dp,
                                                if (active) colors.accentStrategy else colors.borderStrong,
                                                CircleShape
                                            )
                                            .clickable { haptics.tick(); backgroundKey = bgPreset.key },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bgPreset != KeepBackgroundPreset.NONE) {
                                            KeepBackgroundCanvas(bgPreset.key, colors.isDark, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Text("∅", color = colors.textSecondary, fontSize = 20.sp)
                                        }
                                        if (active) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accentStrategy),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isRussian) bgPreset.labelRu else bgPreset.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                        }
                    }
                }

                // [⋮] More Actions Sheet
                KeepInWindowBottomSheet(
                    visible = showMoreSheet,
                    containerColor = colors.surface1,
                    onDismiss = { showMoreSheet = false }
                ) {
                    if (onDelete != null) {
                        KeepSheetRow(Icons.Rounded.Delete, if (isRussian) "Удалить" else "Delete", tint = colors.danger) {
                            showMoreSheet = false
                            showDeleteConfirm = true
                        }
                    }
                    KeepSheetRow(Icons.Rounded.ContentCopy, if (isRussian) "Создать копию" else "Make a copy") {
                        showMoreSheet = false
                        onDuplicate(buildCurrentEntity())
                    }
                    KeepSheetRow(Icons.AutoMirrored.Rounded.Label, if (isRussian) "Ярлык" else "Labels") {
                        showMoreSheet = false
                        showTagDialog = true
                    }
                    KeepSheetRow(Icons.Rounded.Share, if (isRussian) "Поделиться" else "Send") {
                        showMoreSheet = false
                        val shareText = listOf(title, speakablePlainText).filter { it.isNotBlank() }.joinToString("\n\n")
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching { context.startActivity(Intent.createChooser(sendIntent, null)) }
                    }
                    KeepSheetRow(Icons.AutoMirrored.Rounded.VolumeUp, if (isRussian) "Студия озвучки и голоса" else "Voice & Speech Studio") {
                        showMoreSheet = false
                        showTtsBar = true
                        openExclusiveSheet("tts")
                    }
                }

                // Clean All-in-One Voice Studio Sheet (Highlight toggle, Repeat, Split, Sleep, Fluid Sliders & Neural Voices)
                KeepInWindowBottomSheet(
                    visible = showTtsVoiceSheet,
                    containerColor = colors.surface1,
                    onDismiss = { showTtsVoiceSheet = false }
                ) {
                    KeepTtsVoiceStudioContent(
                        isRussian = isRussian,
                        ttsController = ttsController,
                        ttsState = ttsState,
                        settings = settings,
                        primaryLatinLang = primaryLatinLang,
                        onPrimaryLatinChange = { primaryLatinLang = it },
                        onSelectEngine = { eng -> ttsController.switchEngine(eng); onUpdateTtsEngine(eng) },
                        onSelectVoice = { lang, vName -> onUpdateTtsVoice(lang, vName) },
                        onUpdateRate = onUpdateTtsRate,
                        onUpdatePitch = onUpdateTtsPitch,
                        onToggleHighlight = onToggleTtsHighlight
                    )
                }

                // Full-screen uncropped Lightbox viewer for attached photos & drawings
                val lbPath = previewLightboxPath
                if (lbPath != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { previewLightboxPath = null },
                        contentAlignment = Alignment.Center
                    ) {
                        KeepLocalThumb(
                            path = lbPath,
                            preserveAspect = true,
                            maxHeightDp = 820,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(18.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0x99FFFFFF))
                                .clickable { previewLightboxPath = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.Black, modifier = Modifier.size(22.dp))
                        }
                    }
                }
        }
    }

    if (showDrawingPad) {
        KeepDrawingDialog(
            isRussian = isRussian,
            onDismiss = { showDrawingPad = false },
            onSaveFile = { savedPath ->
                showDrawingPad = false
                mediaPaths = mediaPaths + savedPath
            }
        )
    }

    if (showTagDialog) {
        var tagDraft by remember { mutableStateOf(folderTag) }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRussian) "Ярлык / тег" else "Label", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = tagDraft,
                    onValueChange = { next ->
                        if (next.length <= 24) tagDraft = autoCapitalizeFirstChar(tagDraft, next)
                    },
                    placeholder = { Text(if (isRussian) "Напр. Английский" else "e.g. English") },
                    keyboardOptions = NoesisSentenceKeyboardOptions,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { folderTag = tagDraft.trim(); showTagDialog = false }) {
                    Text(if (isRussian) "Готово" else "Done", color = colors.accentStrategy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) { Text(if (isRussian) "Отмена" else "Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface1,
            title = { Text(if (isRussian) "Удалить заметку?" else "Delete note?", color = colors.textPrimary) },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; ttsController.stop(); onDelete() }) {
                    Text(if (isRussian) "Удалить" else "Delete", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(if (isRussian) "Отмена" else "Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun KeepInWindowBottomSheet(
    visible: Boolean,
    containerColor: Color,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!visible) return
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x8A000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = containerColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 10.dp, bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.textTertiary.copy(alpha = 0.45f))
                )
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
private fun KeepTopPillIcon(
    icon: ImageVector,
    active: Boolean,
    pillBg: Color,
    activeBg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeBg else pillBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun KeepBottomSquareBtn(
    icon: ImageVector,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun KeepSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = NoesisThemeTokens.colors.textPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun KeepChecklistRow(
    item: KeepChecklistItem,
    textColor: Color,
    hintColor: Color,
    accent: Color,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = null,
            tint = hintColor.copy(alpha = 0.65f),
            modifier = Modifier
                .padding(top = 6.dp, end = 6.dp)
                .size(18.dp)
        )
        // Clean Google Keep Rounded-Square Tick Box
        Box(
            modifier = Modifier
                .padding(top = 4.dp, end = 12.dp)
                .size(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (item.checked) hintColor.copy(alpha = 0.45f) else Color.Transparent)
                .border(
                    width = 1.8.dp,
                    color = if (item.checked) Color.Transparent else textColor.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(5.dp)
                )
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (item.checked) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(15.dp))
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(top = 2.dp)
                .alpha(if (item.checked) 0.56f else 1f)
        ) {
            if (item.text.isEmpty()) {
                Text("...", color = hintColor, fontSize = 16.5.sp)
            }
            BasicTextField(
                value = item.text,
                onValueChange = onTextChange,
                keyboardOptions = NoesisSentenceKeyboardOptions,
                textStyle = TextStyle(
                    fontSize = 16.5.sp,
                    lineHeight = 23.sp,
                    color = textColor,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = hintColor.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * Clean 1-Tap Voice Studio Sheet inside the Note Editor:
 * Spoken-Text Highlight toggle, Repeat modes, Granularity, Sleep Timer, Engine, Fluid Sliders & Neural Voices.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeepTtsVoiceStudioContent(
    isRussian: Boolean,
    ttsController: MultilingualTtsController,
    ttsState: TtsUiState,
    settings: UserSettings,
    primaryLatinLang: String,
    onPrimaryLatinChange: (String) -> Unit,
    onSelectEngine: (String) -> Unit,
    onSelectVoice: (String, String) -> Unit,
    onUpdateRate: (String, Float) -> Unit,
    onUpdatePitch: (Float) -> Unit,
    onToggleHighlight: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val ratesMap = remember(settings.ttsRatesJson) { settings.ttsRatesMap() }
    val voicesMap = remember(settings.ttsVoicesJson) { settings.ttsVoicesMap() }

    var selectedLangTab by remember { mutableIntStateOf(0) } // 0=RU, 1=EN, 2=Extra langs
    var extraLangCode by remember { mutableStateOf(primaryLatinLang.takeIf { it != "en" } ?: "fr") }

    val activeLangCode = when (selectedLangTab) {
        0 -> "ru"
        1 -> "en"
        else -> extraLangCode
    }
    val voicesForLang = ttsState.voicesByLang[activeLangCode].orEmpty()
    val currentVoiceName = voicesMap[activeLangCode].orEmpty().ifBlank {
        ttsState.activeVoiceByLang[activeLangCode].orEmpty()
    }
    val currentRate = ratesMap[activeLangCode] ?: 1.0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isRussian) "Студия озвучки" else "Voice Studio",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { MultilingualTtsController.openInstallOfflineVoices(context) }) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.accentChess, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isRussian) "Голоса ОС" else "OS Voices", color = colors.accentChess)
            }
        }

        // Toggle: Highlight Currently Spoken Sentence/Paragraph
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface2)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isRussian) "Подсвечивать озвучиваемый текст" else "Highlight spoken text",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isRussian) "Выделяет текущую фразу цветом при чтении" else "Highlights the active sentence while reading",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = settings.ttsHighlightSpokenText,
                onCheckedChange = { next ->
                    haptics.tick()
                    onToggleHighlight(next)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accentStrategy)
            )
        }

        // 1-Tap Repeat Mode Grid (NO multi-click cycling!)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (isRussian) "Режим повтора" else "Repeat Mode", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TtsRepeatMode.entries.forEach { mode ->
                    val active = ttsState.repeatMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                            .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(10.dp))
                            .clickable { haptics.tick(); ttsController.setRepeatMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (isRussian) mode.labelRu else mode.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.accentStrategy else colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 1-Tap Split Unit (Paragraphs | Sentences)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (isRussian) "Разбивка при чтении" else "Reading Unit", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    TtsGranularity.PARAGRAPH to (if (isRussian) "По абзацам" else "Paragraphs"),
                    TtsGranularity.SENTENCE to (if (isRussian) "По предложениям" else "Sentences")
                ).forEach { (gran, lbl) ->
                    val active = ttsState.granularity == gran
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.accentMemory.copy(alpha = 0.18f) else colors.surface2)
                            .border(1.dp, if (active) colors.accentMemory else colors.borderSubtle, RoundedCornerShape(10.dp))
                            .clickable { haptics.tick(); ttsController.setGranularity(gran) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.accentMemory else colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 1-Tap Sleep Timer Chips directly inside Studio Sheet
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = colors.accentFocus, modifier = Modifier.size(15.dp))
                Text(if (isRussian) "Таймер сна" else "Sleep Timer", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(0, 10, 20, 30, 45, 60).forEach { mins ->
                    val label = if (mins == 0) (if (isRussian) "Выкл" else "Off") else "${mins}м"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.surface2)
                            .clickable { haptics.tick(); ttsController.setSleepTimerMinutes(mins) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // TTS Engine Picker (e.g. Google / Samsung / RHVoice)
        if (ttsState.availableEngines.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isRussian) "Движок речи" else "TTS Engine", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ttsState.availableEngines.forEach { eng ->
                        val active = ttsState.currentEnginePkg == eng.packageName
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                                .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(10.dp))
                                .clickable { haptics.tick(); onSelectEngine(eng.packageName) }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = eng.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.accentStrategy else colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Language Tab Selector (RU | EN | + Extra)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val tabs = listOf(0 to "Русский", 1 to "English", 2 to (if (isRussian) "Другой" else "Other"))
            tabs.forEach { (idx, lbl) ->
                val sel = selectedLangTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface2)
                        .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(10.dp))
                        .clickable { haptics.tick(); selectedLangTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (sel) colors.accentStrategy else colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (selectedLangTab == 2) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MultilingualSegmenter.supportedLanguages
                    .filter { it.first != "ru" && it.first != "en" }
                    .forEach { (code, name) ->
                        val sel = extraLangCode == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) colors.accentMemory.copy(alpha = 0.18f) else colors.surface2)
                                .border(1.dp, if (sel) colors.accentMemory else colors.borderSubtle, RoundedCornerShape(999.dp))
                                .clickable {
                                    extraLangCode = code
                                    if (code in listOf("fr", "es", "de", "it")) onPrimaryLatinChange(code)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(name, style = MaterialTheme.typography.labelSmall, color = if (sel) colors.accentMemory else colors.textSecondary)
                        }
                    }
            }
        }

        // Speed & Pitch Fluid Draggable Sliders for Selected Language
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isRussian) "Скорость ($activeLangCode)" else "Speed ($activeLangCode)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text("${"%.2f".format(currentRate)}×", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
            }
            NoesisFluidSlider(
                value = currentRate,
                onValueChange = { onUpdateRate(activeLangCode, it) },
                valueRange = 0.6f..1.8f,
                activeTrackColor = colors.accentStrategy,
                inactiveTrackColor = colors.surface3,
                thumbColor = colors.accentStrategy,
                hapticStep = 0.1f
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (isRussian) "Тембр (Pitch)" else "Voice Pitch", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text("${"%.2f".format(settings.ttsPitch)}", style = NoesisTextStyles.TabularMetric, color = colors.accentStrategy)
            }
            NoesisFluidSlider(
                value = settings.ttsPitch,
                onValueChange = onUpdatePitch,
                valueRange = 0.7f..1.35f,
                activeTrackColor = colors.accentStrategy,
                inactiveTrackColor = colors.surface3,
                thumbColor = colors.accentStrategy,
                hapticStep = 0.05f
            )
        }

        // Selectable Neural Voices List with Instant ▶ Sample Preview
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isRussian) "Выбор голоса (нейросетевые сверху)" else "Choose Voice (Neural ranked first)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            if (voicesForLang.isEmpty()) {
                Text(
                    text = if (isRussian) "Офлайн-голоса для $activeLangCode не найдены. Нажмите «Голоса ОС»." else "No installed voices found for $activeLangCode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary
                )
            } else {
                voicesForLang.take(12).forEach { v ->
                    val active = currentVoiceName == v.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                            .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.confirm()
                                onSelectVoice(activeLangCode, v.name)
                                ttsController.previewVoice(activeLangCode, v.name, isRussian)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isRussian) v.displayLabelRu else v.displayLabelEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (active) colors.accentStrategy else colors.textPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { ttsController.previewVoice(activeLangCode, v.name, isRussian) },
                                modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.surface1)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(18.dp))
                            }
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
