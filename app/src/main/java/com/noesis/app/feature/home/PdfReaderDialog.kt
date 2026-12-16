package com.noesis.app.feature.home

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisFluidSlider
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.data.local.QuickLaunchEntity
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Built-in Native Android PDF Book Reader with exact page persistence,
 * pinch/double-tap zoom, slider navigation, and external reader handoff.
 */
@Composable
fun PdfReaderDialog(
    item: QuickLaunchEntity,
    onUpdateProgress: (page: Int, totalPages: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val isRu = GatekeeperRuntimeCache.latestSettings.language != "en"
    val renderMutex = remember { Mutex() }

    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var totalPages by remember { mutableIntStateOf(item.totalPages) }
    var currentPage by remember { mutableIntStateOf(item.lastPage.coerceAtLeast(0)) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    // Zoom & pan state (resets on page turn)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 3.5f)
        scale = nextScale
        offset = if (nextScale > 1.05f) offset + panChange else Offset.Zero
    }

    // Open PDF document once
    LaunchedEffect(item.targetUri) {
        loading = true
        errorMsg = null
        val opened = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(item.targetUri)
                val fd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error(
                        if (isRu) "Нет доступа к файлу PDF — выберите книгу заново"
                        else "Cannot access PDF file — please re-pick the book"
                    )
                val r = PdfRenderer(fd)
                fd to r
            }
        }
        opened.onSuccess { (fd, r) ->
            pfd = fd
            renderer = r
            totalPages = r.pageCount
            currentPage = item.lastPage.coerceIn(0, (r.pageCount - 1).coerceAtLeast(0))
            onUpdateProgress(currentPage, r.pageCount)
        }.onFailure { err ->
            errorMsg = err.message ?: if (isRu) "Не удалось открыть PDF" else "Could not open PDF"
            loading = false
        }
    }

    // Render current page onto crisp white-backed high-DPI Bitmap
    LaunchedEffect(renderer, currentPage) {
        val r = renderer ?: return@LaunchedEffect
        if (r.pageCount <= 0) return@LaunchedEffect
        val safePage = currentPage.coerceIn(0, r.pageCount - 1)
        scale = 1f
        offset = Offset.Zero
        loading = true
        val bmp = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                runCatching {
                    r.openPage(safePage).use { page ->
                        val targetW = (context.resources.displayMetrics.widthPixels * 1.6f).toInt().coerceIn(900, 2048)
                        val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetH = (targetW * ratio).toInt().coerceIn(900, 3200)
                        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        // CRITICAL: PDF pages have transparent background — paint white first!
                        Canvas(out).drawColor(android.graphics.Color.WHITE)
                        page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        out
                    }
                }.getOrNull()
            }
        }
        if (bmp != null) {
            pageBitmap = bmp
            onUpdateProgress(safePage, r.pageCount)
        }
        loading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgVoid)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface1)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.textPrimary)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalPages > 0) {
                        Text(
                            text = if (isRu) "Стр. ${currentPage + 1} из $totalPages" else "Page ${currentPage + 1} of $totalPages",
                            style = NoesisTextStyles.TabularMetric,
                            color = colors.accentStrategy
                        )
                    }
                }
                IconButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse(item.targetUri), "application/pdf")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                if (isRu) "Внешний PDF-ридер не найден" else "External PDF reader not found",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = if (isRu) "Внешний ридер" else "External reader",
                        tint = colors.textSecondary
                    )
                }
            }
            NoesisDivider()

            // Page Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF0E1117))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.1f
                                }
                            }
                        )
                    }
                    .transformable(state = transformState),
                contentAlignment = Alignment.Center
            ) {
                when {
                    errorMsg != null -> {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.danger,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                    pageBitmap != null -> {
                        Image(
                            bitmap = pageBitmap!!.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                }
                if (loading) {
                    CircularProgressIndicator(color = colors.accentStrategy, strokeWidth = 2.5.dp)
                }
            }

            // Bottom Page Controls
            if (totalPages > 0) {
                NoesisDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface1)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        enabled = currentPage > 0,
                        onClick = { if (currentPage > 0) currentPage -= 1 },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = if (currentPage > 0) colors.textPrimary else colors.textTertiary
                        )
                    }

                    if (totalPages > 1) {
                        NoesisFluidSlider(
                            value = currentPage.toFloat(),
                            onValueChange = { currentPage = it.toInt().coerceIn(0, totalPages - 1) },
                            valueRange = 0f..(totalPages - 1).toFloat(),
                            activeTrackColor = colors.accentStrategy,
                            inactiveTrackColor = colors.surface3,
                            thumbColor = colors.accentStrategy,
                            hapticStep = 1f,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    IconButton(
                        enabled = currentPage < totalPages - 1,
                        onClick = { if (currentPage < totalPages - 1) currentPage += 1 },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (currentPage < totalPages - 1) colors.textPrimary else colors.textTertiary
                        )
                    }
                }
            }
        }
    }
}
