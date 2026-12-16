package com.noesis.app.feature.train

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.CognitiveSkill
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.CognitiveRepository

private data class DisciplineItem(
    val skill: CognitiveSkill,
    val icon: ImageVector,
    val crispTagline: String
)

@Composable
fun TrainHubScreen(
    repository: CognitiveRepository,
    onOpenSkill: (CognitiveSkill) -> Unit,
    onOpenGatekeeper: () -> Unit,
    onOpenSettingsByok: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val skills by repository.observeSkills().collectAsState(initial = emptyList())
    val byId = skills.associateBy { it.skillId }
    val packs by repository.observeContentPacks().collectAsState(initial = emptyList())

    val disciplines = listOf(
        DisciplineItem(
            skill = CognitiveSkill.STRATEGY,
            icon = Icons.Rounded.Psychology,
            crispTagline = "Досье с шумом · Просчёт на 6–8 ходов вперёд"
        ),
        DisciplineItem(
            skill = CognitiveSkill.CYBER,
            icon = Icons.Rounded.Terminal,
            crispTagline = "Олимпиадные доказательства · CTF-цепочки"
        ),
        DisciplineItem(
            skill = CognitiveSkill.EQ,
            icon = Icons.Rounded.RemoveRedEye,
            crispTagline = "Чтение скрытых мотивов · Микровыражения FACS"
        ),
        DisciplineItem(
            skill = CognitiveSkill.CHESS,
            icon = Icons.Rounded.GridOn,
            crispTagline = "Глубокие дебюты · Планы партий · Тактика"
        ),
        DisciplineItem(
            skill = CognitiveSkill.MEMORY,
            icon = Icons.Rounded.Memory,
            crispTagline = "Большие тексты SM-2 · ЧБК · Дворец памяти"
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgVoid),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "hub_header") {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "DEEP MODE · ТРЕНИРОВКА УМА",
                    style = NoesisTextStyles.MicroCaps,
                    color = colors.textTertiary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Дисциплины",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
            }
        }

        items(items = disciplines, key = { it.skill.id }) { item ->
            val stat = byId[item.skill.id]
            val elo = stat?.elo ?: 1150

            NoesisCard(
                containerColor = colors.surface1,
                contentPadding = PaddingValues(18.dp),
                onClick = {
                    haptics.tick()
                    onOpenSkill(item.skill)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(item.skill.accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.skill.accentColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.skill.titleRu,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.crispTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = elo.toString(),
                        style = NoesisTextStyles.TabularMetric,
                        color = item.skill.accentColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Subtle footer card for Gemini / JSON pack expansion
        item(key = "packs_footer") {
            Spacer(modifier = Modifier.height(6.dp))
            NoesisCard(
                containerColor = colors.surface1,
                contentPadding = PaddingValues(18.dp),
                onClick = {
                    haptics.tick()
                    onOpenSettingsByok()
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accentCyber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Новые кейсы: Gemini API и JSON-паки",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (packs.isEmpty())
                                "Подключите бесплатный ключ Gemini или загрузите .json-файл"
                            else
                                "Загружено пользовательских паков: ${packs.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
