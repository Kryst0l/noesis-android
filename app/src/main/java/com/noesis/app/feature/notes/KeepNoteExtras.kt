package com.noesis.app.feature.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noesis.app.core.richtext.RichTextCodec
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

/**
 * 12 authentic Google Keep adaptive note colours (Dark & Light modes + legacy key mapping).
 */
enum class KeepNoteColor(
    val key: String,
    val darkBg: Color,
    val lightBg: Color,
    val swatch: Color
) {
    DEFAULT("default", Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF424242)),
    CORAL("coral", Color(0xFF691829), Color(0xFFFAAFA8), Color(0xFF8C2438)),
    PEACH("peach", Color(0xFF5D2614), Color(0xFFF39F76), Color(0xFF9C471E)),
    SAND("sand", Color(0xFF6B4204), Color(0xFFFFF8B8), Color(0xFFAD6D07)),
    MINT("mint", Color(0xFF214635), Color(0xFFE2F6D3), Color(0xFF2D6B4F)),
    SAGE("sage", Color(0xFF0F4C4B), Color(0xFFB4DDD3), Color(0xFF197A75)),
    FOG("fog", Color(0xFF204D61), Color(0xFFD4E4ED), Color(0xFF2D6D8A)),
    STORM("storm", Color(0xFF243952), Color(0xFFAECCDC), Color(0xFF33537A)),
    DUSK("dusk", Color(0xFF422C54), Color(0xFFD3BFDB), Color(0xFF62427D)),
    BLOSSOM("blossom", Color(0xFF592D42), Color(0xFFF6E2DD), Color(0xFF854463)),
    CLAY("clay", Color(0xFF453D32), Color(0xFFE9E3D4), Color(0xFF695D4D)),
    CHALK("chalk", Color(0xFF232429), Color(0xFFEFEFF1), Color(0xFF52545C));

    fun resolveBg(isDark: Boolean): Color? = if (this == DEFAULT) null else if (isDark) darkBg else lightBg

    companion object {
        fun fromKey(rawKey: String): KeepNoteColor {
            return when (rawKey.lowercase()) {
                "rose", "coral" -> CORAL
                "amber", "peach" -> PEACH
                "sand" -> SAND
                "emerald", "mint" -> MINT
                "cyan", "sage" -> SAGE
                "fog" -> FOG
                "blue", "storm" -> STORM
                "violet", "dusk" -> DUSK
                "blossom" -> BLOSSOM
                "clay" -> CLAY
                "chalk" -> CHALK
                else -> entries.firstOrNull { it.key == rawKey.lowercase() } ?: DEFAULT
            }
        }
    }
}

enum class KeepBackgroundPreset(
    val key: String,
    val labelRu: String,
    val labelEn: String
) {
    NONE("none", "Без фона", "None"),
    TWILIGHT_CITY("twilight_city", "Сумерки", "Twilight"),
    NIGHT_PEAKS("night_peaks", "Горы", "Peaks"),
    CALM_WAVES("calm_waves", "Волны", "Waves"),
    WARM_DUNES("warm_dunes", "Дюны", "Dunes"),
    STARRY_SKY("starry_sky", "Звёзды", "Stars"),
    MINIMAL_GRID("minimal_grid", "Сетка", "Grid");

    companion object {
        fun fromKey(key: String): KeepBackgroundPreset =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

@Composable
fun KeepBackgroundCanvas(
    backgroundKey: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val preset = KeepBackgroundPreset.fromKey(backgroundKey)
    if (preset == KeepBackgroundPreset.NONE) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (preset) {
            KeepBackgroundPreset.TWILIGHT_CITY -> {
                // Soft purple twilight dusk sky + skyline silhouette & leafy trees matching Keep screenshot
                drawRect(
                    brush = Brush.verticalGradient(
                        if (isDark) listOf(Color(0x55644F7A), Color(0x883C2E4F), Color(0xAA251D38))
                        else listOf(Color(0x66D6C7EA), Color(0x88B8A4D9), Color(0xAA8E79B8))
                    )
                )
                // Distant buildings
                val silColor = if (isDark) Color(0x661C152B) else Color(0x555E4B80)
                val frontColor = if (isDark) Color(0xAA130E20) else Color(0x88443463)
                val bWidths = listOf(0.08f, 0.11f, 0.09f, 0.13f, 0.10f)
                val bHeights = listOf(0.24f, 0.34f, 0.28f, 0.40f, 0.22f)
                var x = w * 0.22f
                bWidths.forEachIndexed { idx, bwRatio ->
                    val bw = w * bwRatio
                    val bh = h * bHeights[idx]
                    drawRect(
                        color = silColor,
                        topLeft = Offset(x, h - bh),
                        size = androidx.compose.ui.geometry.Size(bw * 0.85f, bh)
                    )
                    x += bw
                }
                // Left & right foreground tree canopies at the bottom corners
                drawCircle(color = frontColor, radius = min(w, h) * 0.22f, center = Offset(w * 0.04f, h * 0.88f))
                drawCircle(color = frontColor, radius = min(w, h) * 0.18f, center = Offset(w * 0.16f, h * 0.94f))
                drawCircle(color = frontColor, radius = min(w, h) * 0.24f, center = Offset(w * 0.92f, h * 0.86f))
                drawCircle(color = frontColor, radius = min(w, h) * 0.18f, center = Offset(w * 0.80f, h * 0.95f))
            }

            KeepBackgroundPreset.NIGHT_PEAKS -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        if (isDark) listOf(Color(0x551E3A5F), Color(0x8815263D))
                        else listOf(Color(0x66B8D4EE), Color(0x888EB6DB))
                    )
                )
                drawCircle(
                    color = if (isDark) Color(0xAAFEF3C7) else Color(0xAAFFFFFF),
                    radius = min(w, h) * 0.055f,
                    center = Offset(w * 0.80f, h * 0.20f)
                )
                val backPeak = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.72f)
                    lineTo(w * 0.28f, h * 0.48f)
                    lineTo(w * 0.56f, h * 0.68f)
                    lineTo(w * 0.82f, h * 0.44f)
                    lineTo(w, h * 0.62f)
                    lineTo(w, h)
                    close()
                }
                drawPath(backPeak, color = if (isDark) Color(0x880E1B2E) else Color(0x6649749E))
                val frontPeak = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.84f)
                    lineTo(w * 0.36f, h * 0.62f)
                    lineTo(w * 0.72f, h * 0.80f)
                    lineTo(w, h * 0.70f)
                    lineTo(w, h)
                    close()
                }
                drawPath(frontPeak, color = if (isDark) Color(0xCC091321) else Color(0x882E5378))
            }

            KeepBackgroundPreset.CALM_WAVES -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        if (isDark) listOf(Color(0x440D4F4B), Color(0x88072E33))
                        else listOf(Color(0x66BCEAE5), Color(0x888DD3CD))
                    )
                )
                val wave1 = Path().apply {
                    moveTo(0f, h * 0.74f)
                    cubicTo(w * 0.3f, h * 0.65f, w * 0.65f, h * 0.84f, w, h * 0.72f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave1, color = if (isDark) Color(0x66136863) else Color(0x66459E97))
                val wave2 = Path().apply {
                    moveTo(0f, h * 0.84f)
                    cubicTo(w * 0.35f, h * 0.92f, w * 0.72f, h * 0.76f, w, h * 0.86f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave2, color = if (isDark) Color(0x990A3E3D) else Color(0x882B7A74))
            }

            KeepBackgroundPreset.WARM_DUNES -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        if (isDark) listOf(Color(0x555E3418), Color(0x88381C0C))
                        else listOf(Color(0x77FFE0C2), Color(0x99F7C292))
                    )
                )
                drawCircle(
                    color = if (isDark) Color(0x55FBBF24) else Color(0x99FFF7ED),
                    radius = min(w, h) * 0.14f,
                    center = Offset(w * 0.75f, h * 0.25f)
                )
                val dune = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(w * 0.42f, h * 0.62f, w * 0.68f, h * 0.88f, w, h * 0.75f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(dune, color = if (isDark) Color(0xAA261207) else Color(0x77C97B40))
            }

            KeepBackgroundPreset.STARRY_SKY -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        if (isDark) listOf(Color(0x880B1026), Color(0xAA171333))
                        else listOf(Color(0x66CBD5F5), Color(0x88B4BBE8))
                    )
                )
                val starColor = if (isDark) Color(0xCCF8FAFC) else Color(0xCCFFFFFF)
                val pts = listOf(
                    0.14f to 0.18f, 0.28f to 0.34f, 0.42f to 0.14f,
                    0.62f to 0.24f, 0.78f to 0.16f, 0.88f to 0.38f,
                    0.18f to 0.62f, 0.50f to 0.56f, 0.72f to 0.72f,
                    0.34f to 0.82f, 0.84f to 0.86f
                )
                pts.forEachIndexed { idx, (px, py) ->
                    drawCircle(starColor, radius = if (idx % 3 == 0) 2.2.dp.toPx() else 1.4.dp.toPx(), center = Offset(w * px, h * py))
                }
            }

            KeepBackgroundPreset.MINIMAL_GRID -> {
                val dotCol = if (isDark) Color(0x28FFFFFF) else Color(0x26000000)
                val step = 18.dp.toPx()
                var gy = step
                while (gy < h) {
                    var gx = step
                    while (gx < w) {
                        drawCircle(dotCol, radius = 1.2.dp.toPx(), center = Offset(gx, gy))
                        gx += step
                    }
                    gy += step
                }
            }

            KeepBackgroundPreset.NONE -> Unit
        }
    }
}

@Serializable
data class KeepChecklistItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val text: String = "",
    val checked: Boolean = false
)

object KeepChecklistCodec {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

    fun encode(items: List<KeepChecklistItem>): String =
        if (items.isEmpty()) "" else json.encodeToString(items)

    fun decode(raw: String): List<KeepChecklistItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<KeepChecklistItem>>(raw) }.getOrDefault(emptyList())
    }

    /** Converts plain/rich body text into clean checklist items losslessly when enabling Tick Boxes. */
    fun fromRichBody(rawRichBody: String): List<KeepChecklistItem> {
        val plain = RichTextCodec.extractPlainText(rawRichBody)
        if (plain.isBlank()) return listOf(KeepChecklistItem(text = "", checked = false))
        return plain.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                val isChecked = line.startsWith("☑") || line.startsWith("[x]", ignoreCase = true)
                val clean = line
                    .removePrefix("☑")
                    .removePrefix("☐")
                    .removePrefix("[x]")
                    .removePrefix("[X]")
                    .removePrefix("[ ]")
                    .removePrefix("•")
                    .trim()
                KeepChecklistItem(text = clean, checked = isChecked)
            }
            .ifEmpty { listOf(KeepChecklistItem(text = "", checked = false)) }
    }

    /** Converts checklist items back into clean plain text when turning off Tick Boxes. */
    fun toPlainBody(items: List<KeepChecklistItem>): String =
        items.filter { it.text.isNotBlank() }.joinToString("\n") { it.text.trim() }
}

object KeepMediaStore {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun decodePaths(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    fun encodePaths(paths: List<String>): String =
        if (paths.isEmpty()) "" else json.encodeToString(paths)

    fun saveBitmap(context: Context, bitmap: Bitmap): String? = runCatching {
        val dir = File(context.filesDir, "note_media").apply { mkdirs() }
        val file = File(dir, "media_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        file.absolutePath
    }.getOrNull()

    fun copyUri(context: Context, uri: Uri): String? = runCatching {
        val dir = File(context.filesDir, "note_media").apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}.jpg")
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return@runCatching null
        FileOutputStream(file).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        file.absolutePath
    }.getOrNull()
}

private data class DrawStroke(
    val colorInt: Int,
    val strokeWidthPx: Float,
    val points: List<Offset>
)

@Composable
fun KeepDrawingDialog(
    isRussian: Boolean,
    onDismiss: () -> Unit,
    onSaveFile: (String) -> Unit
) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeColor by remember { mutableStateOf(Color(0xFF38BDF8)) }
    var strokeWidthPx by remember { mutableFloatStateOf(9f) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1440)) }

    val palette = listOf(
        Color(0xFF111827),
        Color(0xFFFFFFFF),
        Color(0xFFEF4444),
        Color(0xFFF59E0B),
        Color(0xFF10B981),
        Color(0xFF38BDF8),
        Color(0xFFA855F7)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF16181D)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF20232A))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Text(
                        text = if (isRussian) "Рисунок" else "Drawing",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { if (strokes.isNotEmpty()) strokes.removeLast() }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                tint = if (strokes.isNotEmpty()) Color.White else Color(0xFF6B7280)
                            )
                        }
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { strokes.clear() }
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color(0xFFF87171))
                        }
                        IconButton(
                            onClick = {
                                val w = canvasSize.width.coerceAtLeast(512)
                                val h = canvasSize.height.coerceAtLeast(512)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                val c = android.graphics.Canvas(bmp)
                                c.drawColor(android.graphics.Color.WHITE)
                                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                    style = android.graphics.Paint.Style.STROKE
                                    strokeCap = android.graphics.Paint.Cap.ROUND
                                    strokeJoin = android.graphics.Paint.Join.ROUND
                                }
                                strokes.forEach { st ->
                                    if (st.points.isEmpty()) return@forEach
                                    paint.color = st.colorInt
                                    paint.strokeWidth = st.strokeWidthPx
                                    if (st.points.size == 1) {
                                        c.drawPoint(st.points[0].x, st.points[0].y, paint)
                                    } else {
                                        val p = android.graphics.Path().apply {
                                            moveTo(st.points[0].x, st.points[0].y)
                                            for (i in 1 until st.points.size) {
                                                lineTo(st.points[i].x, st.points[i].y)
                                            }
                                        }
                                        c.drawPath(p, paint)
                                    }
                                }
                                val savedPath = KeepMediaStore.saveBitmap(context, bmp)
                                if (savedPath != null) onSaveFile(savedPath) else onDismiss()
                            }
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF34D399))
                        }
                    }
                }

                // Drawing Paper Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.White)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(activeColor, strokeWidthPx) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    currentPoints = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints = currentPoints + change.position
                                },
                                onDragEnd = {
                                    if (currentPoints.isNotEmpty()) {
                                        strokes.add(DrawStroke(activeColor.toArgb(), strokeWidthPx, currentPoints))
                                        currentPoints = emptyList()
                                    }
                                },
                                onDragCancel = { currentPoints = emptyList() }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        fun drawList(pts: List<Offset>, col: Color, width: Float) {
                            if (pts.size < 2) {
                                pts.firstOrNull()?.let { drawCircle(col, radius = width / 2f, center = it) }
                                return
                            }
                            val p = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                            }
                            drawPath(
                                path = p,
                                color = col,
                                style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        strokes.forEach { st -> drawList(st.points, Color(st.colorInt), st.strokeWidthPx) }
                        if (currentPoints.isNotEmpty()) drawList(currentPoints, activeColor, strokeWidthPx)
                    }
                }

                // Ink & Thickness Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF20232A))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        palette.forEach { c ->
                            val sel = activeColor == c
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color(0xFF60A5FA) else Color(0xFF4B5563), CircleShape)
                                    .clickable { activeColor = c }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(5f to 8.dp, 10f to 13.dp, 18f to 18.dp).forEach { (wPx, dotSize) ->
                            val sel = strokeWidthPx == wPx
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (sel) Color(0x33FFFFFF) else Color.Transparent)
                                    .clickable { strokeWidthPx = wPx },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(modifier = Modifier.size(dotSize).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                }
            }
        }
    }
}
