package com.noesis.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Adaptive NOESIS card supporting all 5 signature themes:
 * - LIQUID_GLASS: iOS 26 top-lit translucent capsule with 3-stop white specular rim
 * - BRUSHED_METAL: Apple Wallet diagonal titanium sheen on pure OLED black
 * - SOFT_ELEVATED: Warm Latte porcelain card with gentle shadow and sand hairline
 * - FLAT: Clean classic Graphite / Light surfaces
 */
@Composable
fun NoesisCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NoesisThemeTokens.colors.surface1,
    borderColor: Color = NoesisThemeTokens.colors.borderSubtle,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val isDefaultSurface = containerColor == colors.surface1 && borderColor == colors.borderSubtle
    val effectiveRadius = when {
        colors.cardStyle == CardVisualStyle.LIQUID_GLASS && cornerRadius < 24.dp -> 24.dp
        colors.cardStyle == CardVisualStyle.BRUSHED_METAL && cornerRadius < 22.dp -> 22.dp
        else -> cornerRadius
    }
    val shape = RoundedCornerShape(effectiveRadius)

    val borderStroke = when {
        isDefaultSurface && colors.cardStyle == CardVisualStyle.LIQUID_GLASS -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to colors.glassHighlightTop,
                    0.42f to colors.glassHighlightMid,
                    1.0f to colors.glassHighlightBottom
                )
            )
        )
        isDefaultSurface && colors.cardStyle == CardVisualStyle.BRUSHED_METAL -> BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(colors.glassHighlightTop, colors.glassHighlightMid, colors.glassHighlightBottom)
            )
        )
        isDefaultSurface && colors.isDark -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(colors.borderStrong.copy(alpha = 0.55f), colors.borderSubtle)
            )
        )
        else -> BorderStroke(1.dp, borderColor)
    }

    val innerModifier = when {
        isDefaultSurface && (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || (colors.cardStyle == CardVisualStyle.FLAT && colors.isDark)) -> Modifier
            .background(
                Brush.verticalGradient(
                    listOf(colors.cardGradientTop, colors.cardGradientBottom)
                )
            )
            .padding(contentPadding)
        isDefaultSurface && colors.cardStyle == CardVisualStyle.BRUSHED_METAL -> Modifier
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to colors.cardGradientTop,
                        0.48f to colors.surface1,
                        1.0f to colors.cardGradientBottom
                    )
                )
            )
            .padding(contentPadding)
        else -> Modifier.padding(contentPadding)
    }

    val surfaceColor = if (
        isDefaultSurface &&
        (colors.cardStyle == CardVisualStyle.LIQUID_GLASS ||
            colors.cardStyle == CardVisualStyle.BRUSHED_METAL ||
            (colors.cardStyle == CardVisualStyle.FLAT && colors.isDark))
    ) Color.Transparent else containerColor

    val shadow = if (!colors.isDark && isDefaultSurface) 2.5.dp else 0.dp

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (isPressed && !reducedMotion) 0.982f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "card_press_scale"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            shape = shape,
            color = surfaceColor,
            shadowElevation = shadow,
            border = borderStroke
        ) {
            Column(modifier = innerModifier, content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = surfaceColor,
            shadowElevation = shadow,
            border = borderStroke
        ) {
            Column(modifier = innerModifier, content = content)
        }
    }
}

@Composable
fun NoesisDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = NoesisThemeTokens.colors.borderSubtle
    )
}

@Composable
fun NoesisTopBar(
    title: String,
    subtitle: String? = null,
    accent: Color = NoesisThemeTokens.colors.textSecondary,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = NoesisThemeTokens.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surface1)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(10.dp))
                trailing()
            }
        }
        NoesisDivider()
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun NoesisPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NoesisThemeTokens.colors.accentStrategy,
    contentColor: Color = NoesisThemeTokens.colors.onAccent,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = NoesisThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "btn_primary_scale"
    )
    val buttonShape = if (
        colors.cardStyle == CardVisualStyle.LIQUID_GLASS ||
        colors.cardStyle == CardVisualStyle.SOFT_ELEVATED
    ) RoundedCornerShape(999.dp) else RoundedCornerShape(16.dp)

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .defaultMinSize(minHeight = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = buttonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = colors.surface2,
            disabledContentColor = colors.textTertiary
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NoesisSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = NoesisThemeTokens.colors.textPrimary,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = NoesisThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.978f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "btn_secondary_scale"
    )
    val buttonShape = if (
        colors.cardStyle == CardVisualStyle.LIQUID_GLASS ||
        colors.cardStyle == CardVisualStyle.SOFT_ELEVATED
    ) RoundedCornerShape(999.dp) else RoundedCornerShape(16.dp)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = buttonShape,
        border = BorderStroke(1.dp, if (enabled) colors.borderStrong else colors.borderSubtle),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface1,
            contentColor = accent,
            disabledContentColor = colors.textTertiary
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AccentPillBadge(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = NoesisTextStyles.MicroCaps,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean, zero-clipping horizontal tabs:
 * - For 2-3 short items: crisp balanced segmented control.
 * - For 4+ items or long labels: automatically switches to scrollable pill rail so text NEVER cuts off!
 */
@Composable
fun NoesisSegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    accent: Color = NoesisThemeTokens.colors.textPrimary,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val shouldScroll = options.size > 3 || options.any { it.length > 13 }

    if (shouldScroll) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (selected) accent.copy(alpha = 0.16f) else colors.surface1,
                    animationSpec = tween(150),
                    label = "pill_bg"
                )
                val border = if (selected) accent.copy(alpha = 0.55f) else colors.borderSubtle
                val fg = if (selected) accent else colors.textSecondary

                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(1.dp, border, RoundedCornerShape(14.dp))
                        .clickable(role = Role.Tab) { onSelect(idx) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface2.copy(alpha = if (colors.isDark) 0.72f else 0.85f))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (selected) {
                        if (colors.isDark) accent.copy(alpha = 0.20f) else colors.surface1
                    } else Color.Transparent,
                    animationSpec = tween(160),
                    label = "seg_bg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) accent else colors.textSecondary,
                    animationSpec = tween(160),
                    label = "seg_fg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .then(
                            if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                            else Modifier
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) { onSelect(idx) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

data class RadarAxisPoint(
    val skill: CognitiveSkill,
    val elo: Int,
    val normalized: Float
)

/**
 * Clean, zero-overlap Cognitive Radar Chart:
 * Pure geometric hexagonal plot on top + spacious 2×3 interactive legend grid cleanly separated underneath.
 * Guarantees ZERO text clipping or overlap on every Android screen width!
 */
@Composable
fun CognitiveRadarChart(
    axes: List<RadarAxisPoint>,
    selectedSkill: CognitiveSkill?,
    onSelectSkill: (CognitiveSkill) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val reducedMotion = LocalReducedMotion.current
    val progress = remember { Animatable(if (reducedMotion) 1f else 0.2f) }

    LaunchedEffect(axes, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    val safeAxes = if (axes.size == 6) axes else CognitiveSkill.entries.map {
        RadarAxisPoint(it, 1150, 0.42f)
    }
    val radarAccent = selectedSkill?.accentColor ?: colors.accentStrategy

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Когнитивный радар шести навыков с рейтингами Elo" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pure unobstructed radar geometry
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = minOf(size.width, size.height) * 0.43f

            val rings = listOf(0.33f, 0.66f, 1.0f)
            rings.forEachIndexed { idx, factor ->
                val path = Path()
                for (i in 0 until 6) {
                    val angle = (-PI / 2.0) + i * (2.0 * PI / 6.0)
                    val px = cx + maxR * factor * cos(angle).toFloat()
                    val py = cy + maxR * factor * sin(angle).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(
                    path = path,
                    color = if (idx == rings.lastIndex) colors.borderStrong else colors.borderSubtle,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Spokes + colored axis tips
            for (i in 0 until 6) {
                val angle = (-PI / 2.0) + i * (2.0 * PI / 6.0)
                val endX = cx + maxR * cos(angle).toFloat()
                val endY = cy + maxR * sin(angle).toFloat()
                val isSel = safeAxes[i].skill == selectedSkill
                drawLine(
                    color = if (isSel) safeAxes[i].skill.accentColor.copy(alpha = 0.55f) else colors.borderSubtle,
                    start = Offset(cx, cy),
                    end = Offset(endX, endY),
                    strokeWidth = if (isSel) 1.5.dp.toPx() else 1.dp.toPx()
                )
                drawCircle(
                    color = safeAxes[i].skill.accentColor.copy(alpha = if (isSel) 1f else 0.45f),
                    radius = if (isSel) 3.5.dp.toPx() else 2.2.dp.toPx(),
                    center = Offset(endX, endY)
                )
            }

            // Data polygon
            val dataPath = Path()
            val pts = mutableListOf<Offset>()
            safeAxes.forEachIndexed { i, axis ->
                val angle = (-PI / 2.0) + i * (2.0 * PI / 6.0)
                val r = maxR * (axis.normalized.coerceIn(0.18f, 1.0f) * progress.value)
                val px = cx + r * cos(angle).toFloat()
                val py = cy + r * sin(angle).toFloat()
                pts.add(Offset(px, py))
                if (i == 0) dataPath.moveTo(px, py) else dataPath.lineTo(px, py)
            }
            dataPath.close()

            if (maxR > 1f) {
                drawPath(
                    path = dataPath,
                    brush = Brush.radialGradient(
                        colors = listOf(radarAccent.copy(alpha = 0.28f), radarAccent.copy(alpha = 0.06f)),
                        center = Offset(cx, cy),
                        radius = maxR
                    )
                )
            }
            drawPath(
                path = dataPath,
                color = radarAccent,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            pts.forEachIndexed { idx, pt ->
                val axis = safeAxes[idx]
                val isSel = axis.skill == selectedSkill
                drawCircle(color = colors.surface1, radius = if (isSel) 5.5.dp.toPx() else 4.dp.toPx(), center = pt)
                drawCircle(color = axis.skill.accentColor, radius = if (isSel) 3.8.dp.toPx() else 2.6.dp.toPx(), center = pt)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Clean 2×3 tappable skill matrix (never overflows, crystal clear hierarchy!)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            safeAxes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { axis ->
                        val isSel = axis.skill == selectedSkill
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) colors.surface2 else colors.bgVoid.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    if (isSel) axis.skill.accentColor.copy(alpha = 0.6f) else colors.borderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(role = Role.Button) { onSelectSkill(axis.skill) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(axis.skill.accentColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = axis.skill.shortTitleRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSel) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = axis.elo.toString(),
                                style = NoesisTextStyles.TabularMetric,
                                color = if (isSel) axis.skill.accentColor else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

val NoesisSentenceKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.Sentences
)

fun autoCapitalizeFirstChar(previous: String, current: String): String {
    if (previous.isEmpty() && current.length == 1 && current[0].isLetter() && current[0].isLowerCase()) {
        return current[0].titlecaseChar().toString()
    }
    return current
}

/**
 * Comfortable, high-contrast, modern input field modeled after Today's quick-add bar:
 * - Larger 16.5sp readable text with generous padding and 16dp rounded container.
 * - Soft animated focus-glow border that makes typing feel crisp and inviting across every sheet & dialog.
 */
@Composable
fun NoesisFormField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    label: String? = null,
    placeholder: String = "",
    accent: Color = NoesisThemeTokens.colors.accentStrategy,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    autoCapitalize: Boolean = true,
    keyboardOptions: KeyboardOptions = NoesisSentenceKeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = NoesisThemeTokens.colors
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) accent else colors.borderSubtle,
        animationSpec = tween(150),
        label = "form_field_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) {
            if (colors.isDark) colors.surface2 else colors.surface1
        } else {
            colors.surface2.copy(alpha = if (colors.isDark) 0.90f else 0.85f)
        },
        animationSpec = tween(150),
        label = "form_field_bg"
    )
    val minHeightDp = when {
        singleLine -> 52.dp
        minLines >= 4 -> 118.dp
        minLines == 3 -> 94.dp
        minLines == 2 -> 72.dp
        else -> 52.dp
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused) accent else colors.textSecondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeightDp)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .border(
                    width = if (isFocused) 1.6.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 15.dp, vertical = 13.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = colors.textTertiary
                    )
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    val processed = if (autoCapitalize) autoCapitalizeFirstChar(value, next) else next
                    onValueChange(processed)
                },
                singleLine = singleLine,
                minLines = if (singleLine) 1 else minLines,
                maxLines = if (singleLine) 1 else maxLines,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                textStyle = TextStyle(
                    fontSize = 16.5.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
    }
}
