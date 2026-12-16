package com.noesis.app.feature.faces

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noesis.app.core.designsystem.AccentPillBadge
import com.noesis.app.core.designsystem.CelebrationBurstOverlay
import com.noesis.app.core.designsystem.CognitiveSkill
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.AiProofJudge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single-viewport, ZERO-SCROLL, ZERO-JUMP Real Human Faces Trainer.
 * Includes a compact image-only AI explanation pill in the top-right corner of the portrait stage
 * (AI sees strictly the raw photo, zero dataset labels/hints) displayed inside the stage with 0px layout shift.
 */
@Composable
fun RealFacesScreen(
    repository: CognitiveRepository,
    @Suppress("UNUSED_PARAMETER") onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())

    val facesRepo = remember(context) { RealFacesRepository(context) }

    val speeds = listOf(0L, 500L, 300L, 150L)
    val speedLabels = if (strings.isRussian) listOf("Изуч.", "500", "300", "150") else listOf("Study", "500", "300", "150")
    var speedIdx by remember { mutableIntStateOf(0) }
    val flashMs = speeds[speedIdx]

    var currentItem by remember { mutableStateOf<RealFaceItem?>(null) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var nextPreloaded by remember { mutableStateOf<Pair<RealFaceItem, Bitmap>?>(null) }
    var loadingPhoto by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var showingPhoto by remember { mutableStateOf(true) }
    var answered by remember { mutableStateOf(false) }
    var wasCorrect by remember { mutableStateOf(false) }
    var sessionCorrect by remember { mutableIntStateOf(0) }
    var sessionTotal by remember { mutableIntStateOf(0) }
    var flashNonce by remember { mutableIntStateOf(0) }
    var celebrationMsg by remember { mutableStateOf<String?>(null) }

    // Image-only AI Explanation state (0px layout shift overlay inside portrait frame)
    var aiExplanation by remember { mutableStateOf<String?>(null) }
    var aiLoading by remember { mutableStateOf(false) }

    fun preloadNext(exclude: RealEmotion?) {
        scope.launch {
            facesRepo.fetchNextFace(excludeEmotion = exclude)
                .onSuccess { pair -> nextPreloaded = pair }
        }
    }

    fun loadNextFace() {
        answered = false
        wasCorrect = false
        loadError = null
        aiExplanation = null
        aiLoading = false

        val pre = nextPreloaded
        if (pre != null) {
            currentItem = pre.first
            currentBitmap = pre.second
            nextPreloaded = null
            loadingPhoto = false
            flashNonce += 1
            preloadNext(pre.first.emotion)
            return
        }

        loadingPhoto = true
        scope.launch {
            facesRepo.fetchNextFace(excludeEmotion = currentItem?.emotion)
                .onSuccess { (item, bmp) ->
                    currentItem = item
                    currentBitmap = bmp
                    loadingPhoto = false
                    flashNonce += 1
                    preloadNext(item.emotion)
                }.onFailure { err ->
                    loadError = err.message ?: if (strings.isRussian) "Нет сети" else "No network"
                    loadingPhoto = false
                }
        }
    }

    LaunchedEffect(Unit) {
        loadNextFace()
    }

    LaunchedEffect(flashNonce, speedIdx, answered) {
        if (currentBitmap == null) return@LaunchedEffect
        if (answered || flashMs == 0L) {
            showingPhoto = true
        } else {
            showingPhoto = false
            delay(260L)
            showingPhoto = true
            delay(flashMs)
            showingPhoto = false
        }
    }

    val choices = remember(currentItem) {
        val target = currentItem?.emotion ?: RealEmotion.HAPPINESS
        val pool = RealEmotion.entries.filter { it != target }.shuffled().take(5)
        (listOf(target) + pool).shuffled()
    }

    Box(modifier = modifier.fillMaxSize().background(if (colors.isGlass) Color.Transparent else colors.bgVoid)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // 1. Compact Header (38dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (strings.isRussian) "Лица" else "Faces",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    speedLabels.forEachIndexed { idx, lbl ->
                        val active = idx == speedIdx
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.accentStrategy.copy(alpha = 0.18f) else colors.surface1)
                                .border(
                                    1.dp,
                                    if (active) colors.accentStrategy else colors.borderSubtle,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { haptics.tick(); speedIdx = idx }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.accentStrategy else colors.textSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    if (sessionTotal > 0) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "$sessionCorrect/$sessionTotal",
                            style = NoesisTextStyles.TabularMetric,
                            color = colors.accentChess,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Flexible Portrait Stage + Compact Image-Only AI Pill Overlay
            val stageBorder = when {
                answered && wasCorrect -> colors.success
                answered && !wasCorrect -> colors.danger
                else -> colors.borderSubtle
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface1)
                    .border(if (answered) 1.5.dp else 1.dp, stageBorder, RoundedCornerShape(18.dp))
                    .clickable(enabled = !answered && flashMs > 0L && !showingPhoto && currentBitmap != null) {
                        haptics.tick()
                        flashNonce += 1
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    loadError != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = loadError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            NoesisPrimaryButton(
                                text = if (strings.isRussian) "Повторить" else "Retry",
                                icon = Icons.Rounded.Refresh,
                                containerColor = colors.accentStrategy,
                                contentColor = Color.White,
                                onClick = { loadNextFace() }
                            )
                        }
                    }

                    loadingPhoto && currentBitmap == null -> {
                        CircularProgressIndicator(color = colors.accentStrategy, strokeWidth = 2.5.dp)
                    }

                    (showingPhoto || answered) && currentBitmap != null -> {
                        Image(
                            bitmap = currentBitmap!!.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (loadingPhoto) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(colors.bgVoid.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = colors.accentStrategy, strokeWidth = 2.5.dp)
                            }
                        }
                    }

                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlashOn,
                                contentDescription = null,
                                tint = colors.accentStrategy,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (strings.isRussian) "Нажми для повтора (${flashMs} мс)" else "Tap to replay (${flashMs}ms)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                // Compact Image-Only AI Explain button (top-right inside portrait — 0px layout shift!)
                if (currentBitmap != null && !loadingPhoto && loadError == null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xB80E1320))
                            .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(999.dp))
                            .clickable(enabled = !aiLoading) {
                                haptics.tick()
                                val bmp = currentBitmap ?: return@clickable
                                aiLoading = true
                                aiExplanation = null
                                scope.launch {
                                    val b64 = withContext(Dispatchers.IO) {
                                        AiProofJudge.bitmapToCompressedBase64(bmp, 768)
                                    }
                                    val res = AiProofJudge.explainFaceImageOnly(
                                        baseUrl = settings.byokBaseUrl,
                                        apiKey = settings.byokApiKey,
                                        model = settings.byokModel,
                                        photoBase64Jpeg = b64,
                                        isRussian = strings.isRussian,
                                        languageDirective = settings.effectiveAiLanguageDirective()
                                    )
                                    aiLoading = false
                                    aiExplanation = res.fold(
                                        onSuccess = { it },
                                        onFailure = { it.message ?: if (strings.isRussian) "Ошибка ИИ" else "AI error" }
                                    )
                                }
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = if (strings.isRussian) "Разбор ИИ" else "AI analysis",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (strings.isRussian) "ИИ" else "AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Floating Frosted Glass AI Explanation Card inside bottom of Portrait Stage (0px shift!)
                if (aiLoading || aiExplanation != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xDE0E1320))
                            .border(1.dp, Color(0x5093C5FD), RoundedCornerShape(14.dp))
                            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (aiLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF93C5FD),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (strings.isRussian) "ИИ смотрит на фото..." else "AI analyzing photo...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = aiExplanation.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF8FAFC),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { aiExplanation = null },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. FIXED-HEIGHT Bottom Control Deck (194dp ALWAYS — 0px layout shift!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
            ) {
                if (!answered) {
                    val enabled = !loadingPhoto && currentItem != null && loadError == null
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (enabled) 1f else 0.45f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        choices.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { emo ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(colors.surface1)
                                            .border(1.dp, colors.borderStrong, RoundedCornerShape(13.dp))
                                            .clickable(enabled = enabled) {
                                                val target = currentItem?.emotion ?: return@clickable
                                                val ok = emo == target
                                                wasCorrect = ok
                                                answered = true
                                                sessionTotal += 1
                                                if (ok) {
                                                    haptics.confirm()
                                                    sessionCorrect += 1
                                                    if (sessionCorrect % 10 == 0) {
                                                        celebrationMsg = if (strings.isRussian) "$sessionCorrect точных прочтений!" else "$sessionCorrect accurate reads!"
                                                    }
                                                } else {
                                                    haptics.error()
                                                }
                                                scope.launch {
                                                    val todayStr = settings.todayDate().toString()
                                                    val nextFacesCount = settings.effectiveFacesToday + 1
                                                    repository.prefs.incrementFacesToday(todayStr)
                                                    repository.recordDailyFacesPractice(todayStr, nextFacesCount)
                                                    repository.prefs.touchDisciplineStreak(settings.todayDate())
                                                    repository.recordExerciseOutcome(
                                                        skill = CognitiveSkill.EQ,
                                                        mode = "Лица",
                                                        challengeElo = when (flashMs) {
                                                            150L -> 1520
                                                            300L -> 1380
                                                            500L -> 1260
                                                            else -> 1180
                                                        },
                                                        solved = ok,
                                                        durationSec = 6
                                                    )
                                                }
                                            }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (strings.isRussian) emo.labelRu else emo.labelEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val emo = currentItem?.emotion ?: RealEmotion.HAPPINESS
                    NoesisCard(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = colors.surface1,
                        borderColor = if (wasCorrect) colors.success.copy(alpha = 0.6f) else colors.danger.copy(alpha = 0.6f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentPillBadge(
                                text = if (wasCorrect) (if (strings.isRussian) "ВЕРНО" else "CORRECT")
                                else (if (strings.isRussian) "ОШИБКА" else "MISSED"),
                                accent = if (wasCorrect) colors.success else colors.danger
                            )
                            Text(
                                text = if (strings.isRussian) emo.labelRu else emo.labelEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (strings.isRussian) emo.humanCueRu else emo.humanCueEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        NoesisPrimaryButton(
                            text = if (strings.isRussian) "Следующее лицо" else "Next Face",
                            containerColor = colors.accentStrategy,
                            contentColor = Color.White,
                            onClick = { haptics.tick(); loadNextFace() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        )
                    }
                }
            }
        }

        CelebrationBurstOverlay(
            message = celebrationMsg,
            onFinished = { celebrationMsg = null }
        )
    }
}
