package com.noesis.app.core.richtext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.NoesisThemeTokens
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RichSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val bgKey: String = "",   // "", "red", "amber", "green", "blue", "violet"
    val fgKey: String = "",   // "", "red", "amber", "green", "blue", "violet"
    val sizeKey: String = ""  // "", "small", "h2", "h1", "large", "huge"
) {
    val isDefault: Boolean
        get() = !bold && !italic && !underline && !strike && bgKey.isEmpty() && fgKey.isEmpty() && sizeKey.isEmpty()

    fun sameStyleAs(other: RichSpan): Boolean =
        bold == other.bold &&
            italic == other.italic &&
            underline == other.underline &&
            strike == other.strike &&
            bgKey == other.bgKey &&
            fgKey == other.fgKey &&
            sizeKey == other.sizeKey
}

@Serializable
data class RichTextDoc(
    val rt: Int = 0,
    val text: String = "",
    val spans: List<RichSpan> = emptyList()
)

data class RichBrush(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val bgKey: String = "",
    val fgKey: String = "",
    val sizeKey: String = ""
) {
    val isEmpty: Boolean
        get() = !bold && !italic && !underline && !strike && bgKey.isEmpty() && fgKey.isEmpty() && sizeKey.isEmpty()
}

data class RichPaletteSwatch(
    val key: String,
    val color: Color
)

val RichColorSwatches: List<RichPaletteSwatch> = listOf(
    RichPaletteSwatch("red", Color(0xFFEF4444)),
    RichPaletteSwatch("amber", Color(0xFFF59E0B)),
    RichPaletteSwatch("green", Color(0xFF10B981)),
    RichPaletteSwatch("blue", Color(0xFF3B82F6)),
    RichPaletteSwatch("violet", Color(0xFF8B5CF6))
)

object RichTextCodec {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = false }

    fun decode(raw: String): RichTextDoc {
        if (raw.isEmpty()) return RichTextDoc()
        if (!raw.startsWith("{\"rt\":")) return RichTextDoc(text = raw)
        return runCatching {
            val parsed = json.decodeFromString<RichTextDoc>(raw)
            parsed.copy(spans = normalizeSpans(parsed.spans, parsed.text.length))
        }.getOrElse { RichTextDoc(text = raw) }
    }

    fun encode(doc: RichTextDoc): String {
        val cleanSpans = normalizeSpans(doc.spans, doc.text.length)
        if (cleanSpans.isEmpty()) return doc.text
        return json.encodeToString(RichTextDoc(rt = 1, text = doc.text, spans = cleanSpans))
    }

    fun extractPlainText(raw: String): String = decode(raw).text

    fun extractPlainPreview(raw: String, maxChars: Int = 160): String {
        val plain = extractPlainText(raw).replace('\r', ' ').replace(Regex("\\s+"), " ").trim()
        return if (plain.length <= maxChars) plain else plain.take(maxChars).trimEnd() + "…"
    }

    fun bgHighlightColor(key: String, isDark: Boolean): Color? {
        val alpha = if (isDark) 0.44f else 0.30f
        return when (key) {
            "red" -> Color(0xFFEF4444).copy(alpha = alpha)
            "amber" -> Color(0xFFF59E0B).copy(alpha = alpha)
            "green" -> Color(0xFF10B981).copy(alpha = alpha)
            "blue" -> Color(0xFF3B82F6).copy(alpha = alpha)
            "violet" -> Color(0xFF8B5CF6).copy(alpha = alpha)
            else -> null
        }
    }

    fun fgAccentColor(key: String, isDark: Boolean): Color? = when (key) {
        "red" -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
        "amber" -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        "green" -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        "blue" -> if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
        "violet" -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        else -> null
    }

    fun buildAnnotated(doc: RichTextDoc, isDark: Boolean, baseFontSizeSp: Float = 16f): AnnotatedString = buildAnnotatedString {
        append(doc.text)
        val len = doc.text.length
        doc.spans.forEach { s ->
            val st = s.start.coerceIn(0, len)
            val en = s.end.coerceIn(st, len)
            if (en > st && !s.isDefault) {
                val bg = bgHighlightColor(s.bgKey, isDark)
                val fg = fgAccentColor(s.fgKey, isDark)
                val fSize = when (s.sizeKey) {
                    "small" -> (baseFontSizeSp * 0.85f).sp
                    "h2" -> (baseFontSizeSp * 1.18f).sp
                    "large" -> (baseFontSizeSp * 1.22f).sp
                    "h1" -> (baseFontSizeSp * 1.42f).sp
                    "huge" -> (baseFontSizeSp * 1.42f).sp
                    else -> androidx.compose.ui.unit.TextUnit.Unspecified
                }
                val decList = buildList {
                    if (s.underline) add(TextDecoration.Underline)
                    if (s.strike) add(TextDecoration.LineThrough)
                }
                val textDec = if (decList.isEmpty()) null else TextDecoration.combine(decList)
                val fWeight = when {
                    s.bold || s.sizeKey == "h1" -> FontWeight.Bold
                    s.sizeKey == "h2" -> FontWeight.SemiBold
                    else -> null
                }
                addStyle(
                    SpanStyle(
                        fontWeight = fWeight,
                        fontStyle = if (s.italic) FontStyle.Italic else null,
                        textDecoration = textDec,
                        background = bg ?: Color.Unspecified,
                        color = fg ?: Color.Unspecified,
                        fontSize = fSize
                    ),
                    start = st,
                    end = en
                )
            }
        }
    }

    /**
     * Adjusts formatting spans smoothly as the user types or deletes anywhere in the note.
     */
    fun adjustSpansOnEdit(
        oldText: String,
        newText: String,
        oldSpans: List<RichSpan>,
        activeBrush: RichBrush? = null
    ): List<RichSpan> {
        if (oldText == newText) return normalizeSpans(oldSpans, newText.length)
        val minLen = minOf(oldText.length, newText.length)
        var prefix = 0
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
        var suffix = 0
        while (
            suffix < (minLen - prefix) &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) suffix++

        val oldEditEnd = oldText.length - suffix
        val newEditEnd = newText.length - suffix
        val delta = newEditEnd - oldEditEnd
        val insertedLen = (newEditEnd - prefix).coerceAtLeast(0)

        val adjusted = mutableListOf<RichSpan>()
        for (sp in oldSpans) {
            when {
                sp.end <= prefix -> adjusted.add(sp)
                sp.start >= oldEditEnd -> adjusted.add(sp.copy(start = sp.start + delta, end = sp.end + delta))
                else -> {
                    val leftEnd = sp.end.coerceAtMost(prefix)
                    if (leftEnd > sp.start) adjusted.add(sp.copy(end = leftEnd))
                    val rightStart = sp.start.coerceAtLeast(oldEditEnd)
                    if (sp.end > rightStart) {
                        adjusted.add(sp.copy(start = rightStart + delta, end = sp.end + delta))
                    }
                    // If user typed inside an existing span and no explicit brush overrides it, keep that span's style
                    if (insertedLen > 0 && (activeBrush == null || activeBrush.isEmpty) && sp.start <= prefix && sp.end >= oldEditEnd) {
                        adjusted.add(sp.copy(start = prefix, end = newEditEnd))
                    }
                }
            }
        }

        if (insertedLen > 0 && activeBrush != null && !activeBrush.isEmpty) {
            adjusted.add(
                RichSpan(
                    start = prefix,
                    end = newEditEnd,
                    bold = activeBrush.bold,
                    italic = activeBrush.italic,
                    underline = activeBrush.underline,
                    strike = activeBrush.strike,
                    bgKey = activeBrush.bgKey,
                    fgKey = activeBrush.fgKey,
                    sizeKey = activeBrush.sizeKey
                )
            )
        }
        return normalizeSpans(adjusted, newText.length)
    }

    /**
     * Applies a style transformation cleanly across `[rangeStart, rangeEnd)` by splitting boundary spans.
     */
    fun applyStyleToRange(
        textLength: Int,
        spans: List<RichSpan>,
        rangeStart: Int,
        rangeEnd: Int,
        transform: (RichSpan) -> RichSpan
    ): List<RichSpan> {
        val st = rangeStart.coerceIn(0, textLength)
        val en = rangeEnd.coerceIn(st, textLength)
        if (en <= st) return normalizeSpans(spans, textLength)

        val base = normalizeSpans(spans, textLength)
        val cutPoints = sortedSetOf(st, en)
        base.forEach {
            if (it.start in st..en) cutPoints.add(it.start)
            if (it.end in st..en) cutPoints.add(it.end)
        }

        val out = mutableListOf<RichSpan>()
        // Keep everything outside [st, en)
        base.forEach { sp ->
            if (sp.start < st) out.add(sp.copy(end = minOf(sp.end, st)))
            if (sp.end > en) out.add(sp.copy(start = maxOf(sp.start, en)))
        }
        // Transform every atomic sub-segment inside [st, en)
        val pts = cutPoints.toList()
        for (i in 0 until pts.lastIndex) {
            val segStart = pts[i]
            val segEnd = pts[i + 1]
            if (segEnd <= segStart) continue
            val existing = base.firstOrNull { it.start <= segStart && it.end >= segEnd }
                ?: RichSpan(segStart, segEnd)
            val updated = transform(existing.copy(start = segStart, end = segEnd))
            if (!updated.isDefault) out.add(updated)
        }
        return normalizeSpans(out, textLength)
    }

    fun normalizeSpans(spans: List<RichSpan>, textLength: Int): List<RichSpan> {
        if (spans.isEmpty() || textLength <= 0) return emptyList()
        val clipped = spans.mapNotNull { sp ->
            val st = sp.start.coerceIn(0, textLength)
            val en = sp.end.coerceIn(st, textLength)
            if (en > st && !sp.isDefault) sp.copy(start = st, end = en) else null
        }.sortedWith(compareBy<RichSpan> { it.start }.thenBy { it.end })

        // Flatten overlapping spans so later spans win cleanly on conflicts, then merge neighbors
        val points = sortedSetOf<Int>()
        clipped.forEach { points.add(it.start); points.add(it.end) }
        val pts = points.toList()
        val flat = mutableListOf<RichSpan>()
        for (i in 0 until pts.lastIndex) {
            val a = pts[i]
            val b = pts[i + 1]
            if (b <= a) continue
            val winner = clipped.lastOrNull { it.start <= a && it.end >= b } ?: continue
            val piece = winner.copy(start = a, end = b)
            val prev = flat.lastOrNull()
            if (prev != null && prev.end == piece.start && prev.sameStyleAs(piece)) {
                flat[flat.lastIndex] = prev.copy(end = piece.end)
            } else {
                flat.add(piece)
            }
        }
        return flat
    }
}

/**
 * Full WYSIWYG Rich-Text Editor (Google Keep / Apple Notes style):
 * - Zero raw markdown tags, zero cursor jumping (`OffsetMapping.Identity`)
 * - Bold, Italic, Strikethrough, Colored Background Highlight Squares, Text Color, Font Size, Bullets & Checkboxes
 * - Unlimited length!
 */
@Composable
fun NoesisRichTextEditor(
    rawValue: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isRussian: Boolean,
    modifier: Modifier = Modifier,
    minHeight: Dp = 180.dp,
    maxHeight: Dp = 460.dp
) {
    val colors = NoesisThemeTokens.colors
    val initialDoc = remember(rawValue) { RichTextCodec.decode(rawValue) }
    var spans by remember { mutableStateOf(initialDoc.spans) }
    var tfv by remember { mutableStateOf(TextFieldValue(initialDoc.text)) }
    var activeBrush by remember { mutableStateOf(RichBrush()) }
    var showBgPalette by remember { mutableStateOf(false) }
    var showFgPalette by remember { mutableStateOf(false) }

    // Sync if external caller loads a different note/task
    val decodedExternalText = initialDoc.text
    if (decodedExternalText != tfv.text && RichTextCodec.encode(RichTextDoc(1, tfv.text, spans)) != rawValue) {
        tfv = TextFieldValue(decodedExternalText, TextRange(decodedExternalText.length))
        spans = initialDoc.spans
    }

    fun emit(nextText: String, nextSpans: List<RichSpan>) {
        spans = nextSpans
        onValueChange(RichTextCodec.encode(RichTextDoc(1, nextText, nextSpans)))
    }

    fun applyToggle(
        brushUpdate: (RichBrush) -> RichBrush,
        spanUpdate: (RichSpan) -> RichSpan
    ) {
        val sel = tfv.selection
        if (!sel.collapsed) {
            val next = RichTextCodec.applyStyleToRange(
                textLength = tfv.text.length,
                spans = spans,
                rangeStart = sel.min,
                rangeEnd = sel.max,
                transform = spanUpdate
            )
            emit(tfv.text, next)
        } else {
            activeBrush = brushUpdate(activeBrush)
        }
    }

    val visualTransformation = remember(spans, colors.isDark) {
        VisualTransformation { text ->
            TransformedText(
                RichTextCodec.buildAnnotated(RichTextDoc(1, text.text, spans), colors.isDark),
                OffsetMapping.Identity
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Formatting Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FormatChip("B", activeBrush.bold, FontWeight.Bold) {
                applyToggle({ it.copy(bold = !it.bold) }, { it.copy(bold = !it.bold) })
            }
            FormatChip("I", activeBrush.italic, FontWeight.Medium, italic = true) {
                applyToggle({ it.copy(italic = !it.italic) }, { it.copy(italic = !it.italic) })
            }
            FormatChip("S", activeBrush.strike, FontWeight.Medium, strike = true) {
                applyToggle({ it.copy(strike = !it.strike) }, { it.copy(strike = !it.strike) })
            }

            // Font size cycler
            val nextSize = when (activeBrush.sizeKey) {
                "" -> "large"
                "large" -> "huge"
                "huge" -> "small"
                else -> ""
            }
            val sizeLabel = when (activeBrush.sizeKey) {
                "small" -> "A−"
                "large" -> "A+"
                "huge" -> "H1"
                else -> "A"
            }
            FormatChip(sizeLabel, activeBrush.sizeKey.isNotEmpty(), FontWeight.Bold) {
                applyToggle({ it.copy(sizeKey = nextSize) }, { it.copy(sizeKey = nextSize) })
            }

            // Background Highlight Square toggle
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (showBgPalette || activeBrush.bgKey.isNotEmpty()) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                    .border(1.dp, if (showBgPalette) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(9.dp))
                    .clickable { showBgPalette = !showBgPalette; showFgPalette = false }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(RichTextCodec.bgHighlightColor(activeBrush.bgKey.ifEmpty { "red" }, colors.isDark) ?: colors.danger)
                    )
                    Text(
                        text = if (isRussian) "Фон" else "Mark",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Text color toggle
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (showFgPalette || activeBrush.fgKey.isNotEmpty()) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                    .border(1.dp, if (showFgPalette) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(9.dp))
                    .clickable { showFgPalette = !showFgPalette; showBgPalette = false }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isRussian) "Цвет" else "Color",
                    style = MaterialTheme.typography.labelSmall,
                    color = RichTextCodec.fgAccentColor(activeBrush.fgKey, colors.isDark) ?: colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Quick checkbox & bullet insertion
            FormatChip("☐", false, FontWeight.Bold) {
                val pos = tfv.selection.end.coerceIn(0, tfv.text.length)
                val prefix = if (pos > 0 && tfv.text[pos - 1] != '\n') "\n☐ " else "☐ "
                val nextText = tfv.text.substring(0, pos) + prefix + tfv.text.substring(pos)
                val nextSpans = RichTextCodec.adjustSpansOnEdit(tfv.text, nextText, spans, null)
                tfv = TextFieldValue(nextText, TextRange(pos + prefix.length))
                emit(nextText, nextSpans)
            }
            FormatChip("•", false, FontWeight.Bold) {
                val pos = tfv.selection.end.coerceIn(0, tfv.text.length)
                val prefix = if (pos > 0 && tfv.text[pos - 1] != '\n') "\n• " else "• "
                val nextText = tfv.text.substring(0, pos) + prefix + tfv.text.substring(pos)
                val nextSpans = RichTextCodec.adjustSpansOnEdit(tfv.text, nextText, spans, null)
                tfv = TextFieldValue(nextText, TextRange(pos + prefix.length))
                emit(nextText, nextSpans)
            }
        }

        // Expandable Background Highlight Palette (colored squares behind text!)
        if (showBgPalette) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RichColorSwatches.forEach { sw ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(sw.color.copy(alpha = 0.72f))
                            .border(
                                width = if (activeBrush.bgKey == sw.key) 2.dp else 0.dp,
                                color = colors.textPrimary,
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable {
                                applyToggle({ it.copy(bgKey = sw.key) }, { it.copy(bgKey = sw.key) })
                                showBgPalette = false
                            }
                    )
                }
                Text(
                    text = if (isRussian) "Убрать" else "Clear",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable {
                            applyToggle({ it.copy(bgKey = "") }, { it.copy(bgKey = "") })
                            showBgPalette = false
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        // Expandable Text Foreground Color Palette
        if (showFgPalette) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RichColorSwatches.forEach { sw ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(sw.color)
                            .border(
                                width = if (activeBrush.fgKey == sw.key) 2.dp else 0.dp,
                                color = colors.textPrimary,
                                shape = CircleShape
                            )
                            .clickable {
                                applyToggle({ it.copy(fgKey = sw.key) }, { it.copy(fgKey = sw.key) })
                                showFgPalette = false
                            }
                    )
                }
                Text(
                    text = if (isRussian) "Сброс" else "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable {
                            applyToggle({ it.copy(fgKey = "") }, { it.copy(fgKey = "") })
                            showFgPalette = false
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }

        // Rich Text Input Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight, max = maxHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface2)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            if (tfv.text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary
                )
            }
            BasicTextField(
                value = tfv,
                onValueChange = { next ->
                    val nextSpans = RichTextCodec.adjustSpansOnEdit(
                        oldText = tfv.text,
                        newText = next.text,
                        oldSpans = spans,
                        activeBrush = if (next.text != tfv.text) activeBrush else null
                    )
                    tfv = next
                    if (next.text != initialDoc.text || nextSpans != spans) {
                        emit(next.text, nextSpans)
                    }
                },
                visualTransformation = visualTransformation,
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                ),
                cursorBrush = SolidColor(colors.accentStrategy),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FormatChip(
    label: String,
    active: Boolean,
    weight: FontWeight,
    italic: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) colors.accentStrategy else colors.surface2)
            .border(1.dp, if (active) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (strike) TextDecoration.LineThrough else TextDecoration.None,
            color = if (active) colors.onAccent else colors.textPrimary
        )
    }
}

/**
 * Shared state holder for Google Keep seamless editor + detachable inline toolbar + Undo/Redo stack.
 */
@Stable
class KeepRichEditorState(
    initialRawValue: String,
    private val onEncodedChange: (String) -> Unit
) {
    private val initialDoc = RichTextCodec.decode(initialRawValue)
    var tfv by mutableStateOf(TextFieldValue(initialDoc.text))
        internal set
    var spans by mutableStateOf(initialDoc.spans)
        internal set
    var activeBrush by mutableStateOf(RichBrush())
        internal set

    private data class Snapshot(val text: String, val selection: TextRange, val spans: List<RichSpan>)
    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    private fun pushUndo() {
        undoStack.addLast(Snapshot(tfv.text, tfv.selection, spans))
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo() {
        val snap = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(Snapshot(tfv.text, tfv.selection, spans))
        tfv = TextFieldValue(snap.text, snap.selection)
        spans = snap.spans
        onEncodedChange(RichTextCodec.encode(RichTextDoc(1, snap.text, snap.spans)))
    }

    fun redo() {
        val snap = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(Snapshot(tfv.text, tfv.selection, spans))
        tfv = TextFieldValue(snap.text, snap.selection)
        spans = snap.spans
        onEncodedChange(RichTextCodec.encode(RichTextDoc(1, snap.text, snap.spans)))
    }

    fun onValueChange(next: TextFieldValue) {
        if (next.text != tfv.text) {
            pushUndo()
        }
        val nextSpans = RichTextCodec.adjustSpansOnEdit(
            oldText = tfv.text,
            newText = next.text,
            oldSpans = spans,
            activeBrush = if (next.text != tfv.text) activeBrush else null
        )
        val changed = next.text != tfv.text || nextSpans != spans
        tfv = next
        if (changed) {
            spans = nextSpans
            onEncodedChange(RichTextCodec.encode(RichTextDoc(1, next.text, nextSpans)))
        }
    }

    fun appendExternalText(textToAppend: String) {
        if (textToAppend.isBlank()) return
        pushUndo()
        val sep = if (tfv.text.isEmpty() || tfv.text.endsWith('\n') || tfv.text.endsWith(' ')) "" else " "
        val nextText = tfv.text + sep + textToAppend.trim()
        val nextSpans = RichTextCodec.adjustSpansOnEdit(tfv.text, nextText, spans, null)
        tfv = TextFieldValue(nextText, TextRange(nextText.length))
        spans = nextSpans
        onEncodedChange(RichTextCodec.encode(RichTextDoc(1, nextText, nextSpans)))
    }

    fun applyStyle(
        brushUpdate: (RichBrush) -> RichBrush,
        spanUpdate: (RichSpan) -> RichSpan
    ) {
        val sel = tfv.selection
        if (!sel.collapsed) {
            pushUndo()
            val nextSpans = RichTextCodec.applyStyleToRange(
                textLength = tfv.text.length,
                spans = spans,
                rangeStart = sel.min,
                rangeEnd = sel.max,
                transform = spanUpdate
            )
            spans = nextSpans
            onEncodedChange(RichTextCodec.encode(RichTextDoc(1, tfv.text, nextSpans)))
        } else {
            activeBrush = brushUpdate(activeBrush)
        }
    }

    fun toggleLineHeading(sizeKey: String) {
        val text = tfv.text
        if (text.isEmpty()) {
            activeBrush = activeBrush.copy(sizeKey = if (activeBrush.sizeKey == sizeKey) "" else sizeKey)
            return
        }
        val sel = tfv.selection
        if (!sel.collapsed) {
            applyStyle(
                { it.copy(sizeKey = if (it.sizeKey == sizeKey) "" else sizeKey) },
                { it.copy(sizeKey = if (it.sizeKey == sizeKey) "" else sizeKey) }
            )
        } else {
            // Apply H1/H2/Aa to the entire current paragraph seamlessly like Google Keep!
            val cursor = sel.start.coerceIn(0, text.length)
            val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
            val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }
            if (lineEnd > lineStart) {
                pushUndo()
                val alreadySame = spans.any { it.start <= lineStart && it.end >= lineEnd && it.sizeKey == sizeKey }
                val targetKey = if (sizeKey == "" || alreadySame) "" else sizeKey
                val nextSpans = RichTextCodec.applyStyleToRange(
                    textLength = text.length,
                    spans = spans,
                    rangeStart = lineStart,
                    rangeEnd = lineEnd
                ) { it.copy(sizeKey = targetKey) }
                spans = nextSpans
                onEncodedChange(RichTextCodec.encode(RichTextDoc(1, text, nextSpans)))
            } else {
                activeBrush = activeBrush.copy(sizeKey = sizeKey)
            }
        }
    }
}

/**
 * 1:1 Borderless Google Keep rich text surface.
 */
@Composable
fun KeepSeamlessRichEditor(
    state: KeepRichEditorState,
    placeholder: String,
    textColor: Color,
    hintColor: Color,
    cursorColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val visualTransformation = remember(state.spans, isDark) {
        VisualTransformation { text ->
            TransformedText(
                RichTextCodec.buildAnnotated(RichTextDoc(1, text.text, state.spans), isDark, baseFontSizeSp = 16f),
                OffsetMapping.Identity
            )
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (state.tfv.text.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(color = hintColor, fontSize = 16.sp, lineHeight = 24.sp)
            )
        }
        BasicTextField(
            value = state.tfv,
            onValueChange = { incoming ->
                val adjusted = if (
                    state.tfv.text.isEmpty() &&
                    incoming.text.length == 1 &&
                    incoming.text[0].isLetter() &&
                    incoming.text[0].isLowerCase()
                ) {
                    incoming.copy(text = incoming.text[0].titlecaseChar().toString())
                } else {
                    incoming
                }
                state.onValueChange(adjusted)
            },
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            textStyle = TextStyle(color = textColor, fontSize = 16.sp, lineHeight = 24.sp),
            cursorBrush = SolidColor(cursorColor),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
        )
    }
}

/**
 * Clean Google Keep-style Inline Formatting Bar (`H1 | H2 | Aa | B | I | U | S | ×`).
 * Spacious touch targets, zero horizontal clipping, no background word highlighting.
 */
@Composable
fun KeepInlineFormatBar(
    state: KeepRichEditorState,
    containerColor: Color,
    activePillColor: Color,
    contentColor: Color,
    @Suppress("UNUSED_PARAMETER") isDark: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brush = state.activeBrush

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeepBarGlyph("H1", brush.sizeKey == "h1", activePillColor, contentColor, FontWeight.Bold) {
                state.toggleLineHeading("h1")
            }
            KeepBarGlyph("H2", brush.sizeKey == "h2", activePillColor, contentColor, FontWeight.SemiBold) {
                state.toggleLineHeading("h2")
            }
            KeepBarGlyph("Aa", brush.sizeKey.isEmpty(), activePillColor, contentColor, FontWeight.Medium) {
                state.toggleLineHeading("")
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(24.dp)
                    .background(contentColor.copy(alpha = 0.16f))
            )

            KeepBarGlyph("B", brush.bold, activePillColor, contentColor, FontWeight.Bold) {
                state.applyStyle({ it.copy(bold = !it.bold) }, { it.copy(bold = !it.bold) })
            }
            KeepBarGlyph("I", brush.italic, activePillColor, contentColor, FontWeight.Medium, italic = true) {
                state.applyStyle({ it.copy(italic = !it.italic) }, { it.copy(italic = !it.italic) })
            }
            KeepBarGlyph("U", brush.underline, activePillColor, contentColor, FontWeight.Medium, underline = true) {
                state.applyStyle({ it.copy(underline = !it.underline) }, { it.copy(underline = !it.underline) })
            }
            KeepBarGlyph("S", brush.strike, activePillColor, contentColor, FontWeight.Medium, strike = true) {
                state.applyStyle({ it.copy(strike = !it.strike) }, { it.copy(strike = !it.strike) })
            }
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .width(1.dp)
                .height(24.dp)
                .background(contentColor.copy(alpha = 0.16f))
        )

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = contentColor, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun KeepBarGlyph(
    label: String,
    active: Boolean,
    activeBg: Color,
    contentColor: Color,
    weight: FontWeight,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    val dec = when {
        underline -> TextDecoration.Underline
        strike -> TextDecoration.LineThrough
        else -> TextDecoration.None
    }
    Box(
        modifier = Modifier
            .size(width = 43.dp, height = 42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) activeBg else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = dec,
            color = contentColor
        )
    }
}
