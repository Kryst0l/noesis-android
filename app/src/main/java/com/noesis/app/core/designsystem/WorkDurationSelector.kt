package com.noesis.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Smooth 5..90 min haptic duration picker shared between Work Verification & Barrier Self-Report.
 * - Continuous 1:1 Float drag tracking with 1-minute tactile haptic detents.
 * - 4 balanced non-overflowing quick chips + compact inline "Custom" input (5..360 min).
 */
@Composable
fun WorkDurationSelector(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    isRussian: Boolean,
    accent: Color = NoesisThemeTokens.colors.accentStrategy,
    thresholdHint: Int = 37,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()

    val sliderMin = 5f
    val sliderMax = 90f

    var sliderFloat by remember { mutableFloatStateOf(minutes.toFloat().coerceIn(sliderMin, sliderMax)) }
    var isDragging by remember { mutableStateOf(false) }
    var selectedViaPreset by remember { mutableStateOf(false) }
    var lastHapticMin by remember { mutableIntStateOf(minutes) }
    var showCustomInput by remember { mutableStateOf(false) }
    var customDraft by remember(minutes, showCustomInput) { mutableStateOf(minutes.toString()) }

    LaunchedEffect(minutes) {
        if (!isDragging) {
            sliderFloat = minutes.toFloat().coerceIn(sliderMin, sliderMax)
            lastHapticMin = minutes
        }
    }

    val quickChips = remember(thresholdHint) {
        val t = thresholdHint.coerceIn(10, 90)
        listOf(25, t, 45, 60)
            .distinct()
            .let { list -> if (list.size < 4) (list + listOf(15, 30, 90)).distinct().take(4) else list }
            .sorted()
    }
    val isCustomActive = showCustomInput || (!isDragging && minutes > 90)

    fun applyCustom() {
        val parsed = customDraft.filter { it.isDigit() }.toIntOrNull()
        if (parsed != null && parsed in 5..360) {
            haptics.confirm()
            selectedViaPreset = false
            onMinutesChange(parsed)
            sliderFloat = parsed.toFloat().coerceIn(sliderMin, sliderMax)
            lastHapticMin = parsed
            showCustomInput = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isRussian) "Время работы" else "Session duration",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Text(
                text = formatDurationLabel(minutes, isRussian),
                style = NoesisTextStyles.TabularMetric.copy(fontSize = 15.sp),
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }

        NoesisFluidSlider(
            value = sliderFloat,
            onValueChange = { raw ->
                isDragging = true
                selectedViaPreset = false
                val clamped = raw.coerceIn(sliderMin, sliderMax)
                sliderFloat = clamped
                val rounded = clamped.roundToInt()
                if (rounded != minutes) {
                    onMinutesChange(rounded)
                }
            },
            onValueChangeFinished = {
                val snapped = sliderFloat.roundToInt().coerceIn(5, 90)
                sliderFloat = snapped.toFloat()
                isDragging = false
                onMinutesChange(snapped)
            },
            valueRange = sliderMin..sliderMax,
            activeTrackColor = accent,
            inactiveTrackColor = colors.surface3,
            thumbColor = accent,
            hapticStep = 1f,
            showDetentTicks = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickChips.forEach { preset ->
                val selected = selectedViaPreset && !showCustomInput && !isDragging && minutes == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) accent.copy(alpha = 0.18f) else colors.surface2)
                        .border(
                            width = 1.dp,
                            color = if (selected) accent else colors.borderSubtle,
                            shape = RoundedCornerShape(11.dp)
                        )
                        .clickable {
                            haptics.detent()
                            showCustomInput = false
                            isDragging = false
                            selectedViaPreset = true
                            sliderFloat = preset.toFloat().coerceIn(sliderMin, sliderMax)
                            lastHapticMin = preset
                            onMinutesChange(preset)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isRussian) "${preset}м" else "${preset}m",
                        style = NoesisTextStyles.TabularMetric.copy(fontSize = 12.5.sp),
                        color = if (selected) accent else colors.textSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Compact Custom Time Pill
            Box(
                modifier = Modifier
                    .weight(1.18f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isCustomActive) accent.copy(alpha = 0.18f) else colors.surface2)
                    .border(
                        width = 1.dp,
                        color = if (isCustomActive) accent else colors.borderSubtle,
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clickable {
                        haptics.tick()
                        showCustomInput = !showCustomInput
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = if (isCustomActive) accent else colors.textTertiary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (minutes > 90 && !showCustomInput) {
                            if (isRussian) "${minutes}м" else "${minutes}m"
                        } else {
                            if (isRussian) "Своё" else "Custom"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = if (isCustomActive) accent else colors.textSecondary,
                        fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (showCustomInput) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customDraft,
                    onValueChange = { raw -> customDraft = raw.filter { it.isDigit() }.take(3) },
                    placeholder = { Text(if (isRussian) "Минуты (5–360)" else "Minutes (5–360)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { applyCustom() }),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                val parsed = customDraft.toIntOrNull()
                val valid = parsed != null && parsed in 5..360
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (valid) accent else colors.surface2)
                        .clickable(enabled = valid) { applyCustom() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (valid) Color.White else colors.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun formatDurationLabel(minutes: Int, isRu: Boolean): String {
    if (minutes < 60) return if (isRu) "$minutes мин" else "$minutes min"
    val h = minutes / 60
    val m = minutes % 60
    return if (isRu) {
        if (m == 0) "$h ч" else "$h ч $m мин"
    } else {
        if (m == 0) "${h}h" else "${h}h ${m}m"
    }
}
