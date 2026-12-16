package com.noesis.app.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.MotivationLibrary
import kotlin.math.hypot
import kotlin.random.Random

/**
 * 3 Signature Visual Treatments for NOESIS Motivational Quotes:
 * - "standard": Editorial theme-integrated card
 * - "noir": Pitch-black diagonal spotlight ray + film grain dust + centered thin silver type (Photo 1)
 * - "book_page": Monochrome vintage aged book paper + faint verso text bleed-through + tilted serif print (Photo 2)
 */
@Composable
fun MotivationPosterCard(
    quote: String,
    visualStyle: String,
    isRussian: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    val cardRadius = if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS) 22.dp else 18.dp
    val shape = RoundedCornerShape(cardRadius)

    when (visualStyle) {
        "noir" -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 172.dp)
                    .clip(shape)
                    .background(Color(0xFF050507))
                    .border(1.dp, Color(0xFF1C1E24), shape)
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    val source = Offset(w * 0.90f, -h * 0.08f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x32FFFFFF),
                                Color(0x14CBD5E1),
                                Color.Transparent
                            ),
                            center = source,
                            radius = maxOf(w, h) * 0.92f
                        ),
                        radius = maxOf(w, h) * 0.92f,
                        center = source
                    )

                    val cone = Path().apply {
                        moveTo(w * 0.80f, 0f)
                        lineTo(w * 0.98f, 0f)
                        lineTo(w * 0.62f, h)
                        lineTo(w * 0.04f, h)
                        close()
                    }
                    drawPath(
                        path = cone,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0x20FFFFFF), Color(0x04FFFFFF), Color.Transparent),
                            start = Offset(w * 0.90f, 0f),
                            end = Offset(w * 0.25f, h)
                        )
                    )

                    // Film-grain & dust particles illuminated inside the diagonal spotlight beam
                    val rng = Random(quote.hashCode())
                    val diag = hypot(w, h).coerceAtLeast(1f)
                    repeat(115) {
                        val px = rng.nextFloat() * w
                        val py = rng.nextFloat() * h
                        val distNorm = (hypot(px - w * 0.88f, py) / diag).coerceIn(0f, 1f)
                        val alpha = ((1f - distNorm) * 0.22f + 0.025f).coerceIn(0.02f, 0.24f)
                        val r = (0.7f + rng.nextFloat() * 1.1f).dp.toPx()
                        drawCircle(Color.White.copy(alpha = alpha), radius = r, center = Offset(px, py))
                    }

                    // Dark architectural silhouette beam edge along the right side
                    val beam = Path().apply {
                        moveTo(w * 0.86f, 0f)
                        lineTo(w * 0.94f, 0f)
                        lineTo(w * 0.83f, h)
                        lineTo(w * 0.77f, h)
                        close()
                    }
                    drawPath(beam, color = Color(0xEB030305))
                }

                AnimatedContent(
                    targetState = quote,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "noir_quote_fade"
                ) { q ->
                    val (lead, punch) = remember(q) { MotivationLibrary.splitQuoteLeadAndPunch(q) }
                    val combined = if (lead.isNotBlank()) "$lead\n$punch" else punch
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = combined,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.5.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = 0.2.sp
                            ),
                            color = Color(0xFFB6BCC6),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        "book_page" -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 168.dp)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFF5EFE4), Color(0xFFECE2D1), Color(0xFFE0D4C0))
                        )
                    )
                    .border(1.dp, Color(0xFFBCAE97), shape)
                    .clickable(onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    // Subtle left book-spine gutter vignette
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0x1C3A2E20), Color(0x053A2E20), Color.Transparent),
                            startX = 0f,
                            endX = w * 0.14f
                        ),
                        size = Size(w * 0.14f, h)
                    )

                    // Faint horizontal verso ink lines bleeding delicately through paper
                    val bleedRng = Random(quote.length * 37 + 9)
                    for (row in 0..8) {
                        val y = h * (0.12f + row * 0.095f)
                        val xStart = w * (0.10f + bleedRng.nextFloat() * 0.08f)
                        val xEnd = w * (0.58f + bleedRng.nextFloat() * 0.30f)
                        drawRect(
                            color = Color(0x0B241C14),
                            topLeft = Offset(xStart, y),
                            size = Size((xEnd - xStart).coerceAtLeast(24f), 4.5.dp.toPx())
                        )
                    }

                    // Delicate archival paper fibers
                    val rng = Random(quote.hashCode() xor 0x5A17)
                    repeat(95) {
                        val px = rng.nextFloat() * w
                        val py = rng.nextFloat() * h
                        val dark = rng.nextBoolean()
                        drawCircle(
                            color = if (dark) Color(0x0C3A2C1E) else Color(0x16FFFFFF),
                            radius = (0.6f + rng.nextFloat() * 0.8f).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

                AnimatedContent(
                    targetState = quote,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "book_quote_fade"
                ) { q ->
                    val (lead, punch) = remember(q) { MotivationLibrary.splitQuoteLeadAndPunch(q) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 26.dp, end = 22.dp, top = 18.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "— ✦ —",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 2.sp
                            ),
                            color = Color(0xFF8A7A65),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (lead.isNotBlank()) {
                            Text(
                                text = lead,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 17.5.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = Color(0xFF342A21)
                            )
                            Text(
                                text = punch,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 18.5.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFF15100B),
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = punch,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 18.5.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color(0xFF1A140E),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        else -> {
            val quoteBg = when (colors.cardStyle) {
                CardVisualStyle.LIQUID_GLASS -> Brush.verticalGradient(
                    listOf(colors.cardGradientTop, colors.cardGradientBottom)
                )
                CardVisualStyle.BRUSHED_METAL -> Brush.linearGradient(
                    listOf(colors.cardGradientTop, colors.surface1, colors.cardGradientBottom)
                )
                else -> Brush.linearGradient(
                    listOf(
                        colors.accentStrategy.copy(alpha = if (colors.isDark) 0.16f else 0.08f),
                        colors.surface1,
                        colors.accentFocus.copy(alpha = if (colors.isDark) 0.11f else 0.05f)
                    )
                )
            }
            val quoteBorder = when (colors.cardStyle) {
                CardVisualStyle.LIQUID_GLASS -> Brush.verticalGradient(
                    listOf(colors.glassHighlightTop, colors.glassHighlightMid, colors.glassHighlightBottom)
                )
                CardVisualStyle.BRUSHED_METAL -> Brush.linearGradient(
                    listOf(colors.glassHighlightTop, colors.glassHighlightBottom)
                )
                else -> Brush.linearGradient(
                    listOf(colors.accentStrategy.copy(alpha = 0.55f), colors.accentFocus.copy(alpha = 0.30f))
                )
            }

            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(quoteBg)
                    .border(1.2.dp, quoteBorder, shape)
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                AnimatedContent(
                    targetState = quote,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "std_quote_fade"
                ) { q ->
                    val (lead, punch) = remember(q) { MotivationLibrary.splitQuoteLeadAndPunch(q) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(
                                            Brush.horizontalGradient(listOf(colors.accentFocus, colors.accentStrategy))
                                        )
                                )
                                Text(
                                    text = if (isRussian) "ФОКУС" else "MINDSET",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = colors.accentFocus,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface2.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (lead.isNotBlank()) {
                            Text(
                                text = lead,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.5.sp,
                                    lineHeight = 22.sp
                                ),
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        Brush.verticalGradient(listOf(colors.accentStrategy, colors.accentFocus))
                                    )
                            )
                            Text(
                                text = punch,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 21.5.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
