package com.noesis.app.feature.journal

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.AccentPillBadge
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.IntelligenceNoteEntity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val journalCategories = listOf("Все", "Люди / EQ", "Ошибки мышления", "Стратегия", "Шахматы", "Инсайты")

@Composable
fun JournalScreen(
    repository: CognitiveRepository,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    val notes by repository.observeNotes().collectAsState(initial = emptyList())
    var selectedCategory by remember { mutableStateOf("Все") }
    var search by remember { mutableStateOf("") }
    var showComposer by remember { mutableStateOf(false) }

    val filtered = remember(notes, selectedCategory, search) {
        notes.filter { n ->
            val matchCat = selectedCategory == "Все" || n.category == selectedCategory
            val q = search.trim().lowercase()
            val matchSearch = q.isEmpty() ||
                n.title.lowercase().contains(q) ||
                n.body.lowercase().contains(q) ||
                n.tags.lowercase().contains(q)
            matchCat && matchSearch
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM · HH:mm", Locale("ru")) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgVoid),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "j_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PERSONAL INTELLIGENCE LOG", style = NoesisTextStyles.MicroCaps, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Дневник паттернов", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                }
                IconButton(
                    onClick = { haptics.tick(); showComposer = true },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.textPrimary)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Новая запись", tint = colors.bgVoid)
                }
            }
        }

        item(key = "j_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Поиск по наблюдениям, тегам и ошибкам...", color = colors.textTertiary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStrategy,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedContainerColor = colors.surface1,
                    unfocusedContainerColor = colors.surface1,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "j_cats") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                journalCategories.forEach { cat ->
                    val active = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.surface3 else colors.surface1)
                            .border(1.dp, if (active) colors.textPrimary else colors.borderSubtle, RoundedCornerShape(10.dp))
                            .clickable { haptics.tick(); selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.textPrimary else colors.textSecondary
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "j_empty") {
                NoesisCard(containerColor = colors.surface1) {
                    Text("Личный журнал наблюдений пуст", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Фиксируйте реальные паттерны: скрытые манипуляции в переговорах, собственные когнитивные ловушки, шахматные прозрения и идеи из книг. Все записи хранятся строго локально на устройстве.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    NoesisPrimaryButton(
                        text = "Записать первое наблюдение",
                        icon = Icons.Rounded.Add,
                        onClick = { showComposer = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(items = filtered, key = { it.id }) { note ->
                val catColor = when (note.category) {
                    "Люди / EQ" -> colors.accentEq
                    "Ошибки мышления" -> colors.accentFocus
                    "Стратегия" -> colors.accentStrategy
                    "Шахматы" -> colors.accentChess
                    else -> colors.accentMemory
                }
                NoesisCard(containerColor = colors.surface1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccentPillBadge(text = note.category, accent = catColor)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFormatter.format(Date(note.updatedAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    scope.launch { repository.deleteNote(note) }
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить запись", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(note.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(note.body, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    if (note.tags.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(note.tags, style = MaterialTheme.typography.labelSmall, color = catColor)
                    }
                }
            }
        }
    }

    if (showComposer) {
        NoteComposerDialog(
            onDismiss = { showComposer = false },
            onSave = { title, body, category, tags ->
                showComposer = false
                haptics.confirm()
                scope.launch {
                    repository.saveNote(
                        IntelligenceNoteEntity(
                            title = title.trim(),
                            body = body.trim(),
                            category = category,
                            tags = tags.trim()
                        )
                    )
                }
            }
        )
    }
}

@Composable
private fun NoteComposerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Люди / EQ") }
    var tags by remember { mutableStateOf("") }
    val selectable = journalCategories.drop(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface1,
        title = { Text("Новая запись в Дневник", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectable.forEach { cat ->
                        val active = cat == category
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.accentStrategy.copy(alpha = 0.22f) else colors.surface2)
                                .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(8.dp))
                                .clickable { category = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall, color = if (active) colors.accentStrategy else colors.textSecondary)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Заголовок паттерна / инсайта") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Разбор: что произошло, какой вывод") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Теги (напр. #переговоры #якорение)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && body.isNotBlank(),
                onClick = { onSave(title, body, category, tags) }
            ) {
                Text("Сохранить", color = colors.accentStrategy, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = colors.textSecondary) }
        }
    )
}
