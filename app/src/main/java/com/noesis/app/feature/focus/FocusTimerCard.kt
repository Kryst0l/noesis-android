package com.noesis.app.feature.focus

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.noesis.app.core.MusicPlayerLauncher
import com.noesis.app.core.MusicProvider
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.NoesisDivider
import com.noesis.app.core.designsystem.NoesisFluidSlider
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.goalColorForKey
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.PlannerGoalEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.local.localizedTitle
import com.noesis.app.gatekeeper.GatekeeperPermissions
import com.noesis.app.gatekeeper.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FOCUS_SLIDER_MIN = 5
private const val FOCUS_SLIDER_MAX = 90
private const val FOCUS_CUSTOM_MAX = 180

/**
 * Compact, aesthetic, one-screen Focus Timer (zero scrolling required on standard phones):
 * - Clean radial tick-ring dial without noisy "Pomodoro/Cycle/Every minute logged" clutter.
 * - Goal selector positioned right near thumb reach next to the fluid draggable slider & Start button.
 * - Direct Music player dock button (Yandex Music / Spotify / Apple Music etc.) replacing Full Screen button
 *   (full-screen Flip/Minimal clock automatically opens when a session runs!).
 * - Live +1m / -1m rest adjustments during Break phase.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusTimerCard(
    repository: CognitiveRepository,
    settings: UserSettings,
    focusGoals: List<PlannerGoalEntity>,
    todayMinutes: Int,
    focusState: FocusSessionState,
    isRu: Boolean,
    expandedLayout: Boolean = false,
    onOpenPlannerGoals: () -> Unit,
    onOpenFullScreenClock: () -> Unit,
    onStartRequested: (() -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        AmbientSoundEngine.attach(context)
    }

    var awaitingDndReturn by remember { mutableStateOf(false) }
    var awaitingOverlayReturn by remember { mutableStateOf(false) }
    var dndGranted by remember {
        mutableStateOf(
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                ?.isNotificationPolicyAccessGranted == true
        )
    }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    DisposableEffect(lifecycleOwner, awaitingDndReturn, awaitingOverlayReturn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val hasDnd = nm?.isNotificationPolicyAccessGranted == true
                val hasOverlay = Settings.canDrawOverlays(context)
                dndGranted = hasDnd
                overlayGranted = hasOverlay
                if (awaitingDndReturn) {
                    awaitingDndReturn = false
                    if (hasDnd) scope.launch { repository.prefs.setFocusProtectionModes(blockNotifications = true) }
                }
                if (awaitingOverlayReturn) {
                    awaitingOverlayReturn = false
                    if (hasOverlay) scope.launch { repository.prefs.setFocusProtectionModes(strictLock = true) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isRunning = focusState.isRunning
    val isBreak = isRunning && focusState.phase == FocusPhase.BREAK
    val effectiveGoalId = if (isRunning) focusState.currentGoalId else settings.focusSelectedGoalId
    val selectedGoal = remember(focusGoals, effectiveGoalId) {
        if (effectiveGoalId <= 0L) null else focusGoals.firstOrNull { it.id == effectiveGoalId }
    }
    val isMonochromeAccent = settings.focusAccentColor == "black" && selectedGoal == null && !isBreak
    val baseFocusAccent = when (settings.focusAccentColor) {
        "blue" -> Color(0xFF3B82F6)
        "emerald" -> Color(0xFF10B981)
        "amber" -> Color(0xFFF59E0B)
        "violet" -> Color(0xFF8B5CF6)
        "rose" -> Color(0xFFF43F5E)
        else -> if (colors.isDark) Color(0xFFF3F4F6) else Color(0xFF111318)
    }
    val targetAccent = when {
        isBreak -> colors.accentStrategy
        selectedGoal != null && selectedGoal.colorKey.lowercase() != "default" -> goalColorForKey(selectedGoal.colorKey)
        else -> baseFocusAccent
    }
    val activeAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(180),
        label = "focus_accent"
    )
    val startBtnContainer = when {
        isMonochromeAccent && colors.isDark -> Color(0xFF16181E)
        isMonochromeAccent && !colors.isDark -> Color(0xFF111318)
        else -> activeAccent
    }
    val startBtnContent = Color.White
    val startBtnBorder = if (isMonochromeAccent && colors.isDark) Color.White.copy(alpha = 0.24f) else Color.Transparent
    val startBtnShape = if (
        colors.cardStyle == CardVisualStyle.LIQUID_GLASS ||
        colors.cardStyle == CardVisualStyle.SOFT_ELEVATED
    ) RoundedCornerShape(999.dp) else RoundedCornerShape(16.dp)
    val badgeReachedAccent = if (isMonochromeAccent) activeAccent else colors.accentChess

    val persistedMinutes = settings.focusDurationMinutes.coerceIn(FOCUS_SLIDER_MIN, FOCUS_CUSTOM_MAX)
    var selectedMinutes by remember { mutableIntStateOf(persistedMinutes) }
    var sliderFloat by remember { mutableFloatStateOf(persistedMinutes.coerceIn(FOCUS_SLIDER_MIN, FOCUS_SLIDER_MAX).toFloat()) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var selectedViaPreset by remember { mutableStateOf(false) }

    LaunchedEffect(persistedMinutes) {
        if (!isDraggingSlider) {
            selectedMinutes = persistedMinutes
            sliderFloat = persistedMinutes.coerceIn(FOCUS_SLIDER_MIN, FOCUS_SLIDER_MAX).toFloat()
        }
    }

    val displaySec = if (isRunning) focusState.remainingSec else selectedMinutes * 60
    val totalSec = if (isRunning) focusState.totalPhaseSec.coerceAtLeast(1) else (selectedMinutes * 60).coerceAtLeast(1)
    val mm = (displaySec / 60).toString().padStart(2, '0')
    val ss = (displaySec % 60).toString().padStart(2, '0')

    val threshold = settings.effectiveFocusUnlockThresholdToday()
    val cooldownActive = settings.isEmergencyCooldownActive()
    val goalReached = todayMinutes >= threshold && !cooldownActive

    val instantSliderFraction = (sliderFloat / FOCUS_SLIDER_MAX.toFloat()).coerceIn(0.05f, 1f)
    val ringFraction = if (isRunning) {
        (1f - (displaySec.toFloat() / totalSec.toFloat())).coerceIn(0f, 1f)
    } else {
        (selectedMinutes.coerceIn(FOCUS_SLIDER_MIN, FOCUS_SLIDER_MAX).toFloat() / FOCUS_SLIDER_MAX.toFloat()).coerceIn(0.05f, 1f)
    }
    val animatedRing by animateFloatAsState(
        targetValue = ringFraction,
        animationSpec = tween(160),
        label = "focus_ring"
    )
    // Instant 1:1 tracking locked to fingertip while sliding; smooth easing for ticks & preset taps
    val displayedRing = if (!isRunning && isDraggingSlider) instantSliderFraction else animatedRing

    val endClockText = remember(displaySec, isRunning, focusState.isPaused, isRu) {
        if (isRunning && focusState.isPaused) {
            if (isRu) "Пауза" else "Paused"
        } else {
            val end = LocalTime.now().plusSeconds(displaySec.toLong())
            val hhmm = end.format(DateTimeFormatter.ofPattern("HH:mm"))
            if (isRu) "до $hhmm" else "until $hhmm"
        }
    }

    var showGoalPickerSheet by remember { mutableStateOf(false) }
    var pendingGoalSwitch by remember { mutableStateOf<Triple<Long, String, String>?>(null) }
    var showSoundSheet by remember { mutableStateOf(false) }
    var showBreakSheet by remember { mutableStateOf(false) }
    var showProtectionSheet by remember { mutableStateOf(false) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showCustomMinutesDialog by remember { mutableStateOf(false) }
    var showEmergencyDialog by remember { mutableStateOf(false) }

    val activeSound = if (isRunning) focusState.ambientSoundId else settings.focusAmbientSound
    val soundActive = activeSound != "off"
    val pomodoroOn = if (isRunning) focusState.pomodoroEnabled else settings.focusPomodoroEnabled
    val breakMin = if (isRunning) focusState.breakMinutes else settings.focusPomodoroBreakMinutes
    val strictOn = if (isRunning) focusState.strictLockActive else settings.focusStrictLockEnabled
    val flipOn = if (isRunning) focusState.flipPhoneEnabled else settings.focusFlipPhoneEnabled
    val dndOn = if (isRunning) focusState.dndActive else settings.focusBlockNotificationsEnabled
    val appBlockOn = if (isRunning) focusState.appBlockActive else (settings.focusBlockAppsEnabled && settings.focusBlockedAppsSet.isNotEmpty())
    val activeProtectionCount = listOf(strictOn, flipOn, dndOn, appBlockOn).count { it }
    val musicProv = MusicProvider.fromId(settings.musicProvider)

    val startAction: () -> Unit = {
        haptics.confirm()
        onStartRequested {
            FocusSessionController.startSession(
                context = context,
                workMinutes = selectedMinutes,
                breakMinutes = settings.focusPomodoroBreakMinutes,
                pomodoroEnabled = settings.focusPomodoroEnabled,
                goalId = selectedGoal?.id ?: -1L,
                goalTitle = selectedGoal?.localizedTitle(isRu) ?: "",
                goalColorKey = selectedGoal?.colorKey ?: "emerald",
                flipPhone = settings.focusFlipPhoneEnabled && !settings.focusStrictLockEnabled,
                blockNotifications = settings.focusBlockNotificationsEnabled,
                blockApps = settings.focusBlockAppsEnabled,
                blockedApps = settings.focusBlockedAppsSet,
                strictLock = settings.focusStrictLockEnabled,
                ambientSoundId = settings.focusAmbientSound,
                ambientVolume = settings.focusAmbientVolume
            )
            if (!settings.focusStrictLockEnabled && !settings.focusFlipPhoneEnabled) {
                onOpenFullScreenClock()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (expandedLayout) Modifier.fillMaxHeight() else Modifier)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (colors.isDark) {
                        listOf(colors.surface1.copy(alpha = 0.92f), colors.bgVoid.copy(alpha = 0.96f))
                    } else {
                        listOf(colors.surface1, colors.surface2.copy(alpha = 0.45f))
                    }
                )
            )
            .border(
                width = 1.dp,
                color = if (isRunning) activeAccent.copy(alpha = 0.36f) else colors.borderSubtle.copy(alpha = 0.65f),
                shape = RoundedCornerShape(30.dp)
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val glowRadius = size.width * 0.78f
            if (size.width <= 1f || size.height <= 1f || glowRadius <= 1f) return@Canvas
            val glowColor = if (isMonochromeAccent) {
                if (colors.isDark) Color.White.copy(alpha = 0.055f) else Color.Black.copy(alpha = 0.035f)
            } else {
                activeAccent.copy(alpha = if (colors.isDark) 0.11f else 0.065f)
            }
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * if (expandedLayout) 0.34f else 0.28f),
                    radius = glowRadius
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (expandedLayout) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 20.dp, vertical = if (expandedLayout) 18.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Luxury Minimalist Architectural Ring Dial (stable bounded size -> zero crash & zero fullscreen exit flicker)
            BoxWithConstraints(
                modifier = if (expandedLayout) {
                    Modifier.fillMaxWidth().weight(1f)
                } else {
                    Modifier.fillMaxWidth().height(216.dp)
                },
                contentAlignment = Alignment.Center
            ) {
                val dialSize = if (expandedLayout) {
                    minOf(254.dp, maxHeight, maxWidth).coerceAtLeast(132.dp)
                } else {
                    minOf(208.dp, maxWidth).coerceAtLeast(132.dp)
                }
                val isLargeDial = expandedLayout && dialSize >= 224.dp

                Box(
                    modifier = Modifier
                        .size(dialSize)
                        .clip(CircleShape)
                        .clickable(enabled = isRunning && !focusState.flipPhoneEnabled) {
                            haptics.tick()
                            onOpenFullScreenClock()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (size.width <= 4f || size.height <= 4f) return@Canvas
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val rMax = size.minDimension / 2f
                        val ringR = rMax - 14.dp.toPx()
                        if (ringR <= 4f) return@Canvas
                        val indexDotR = (rMax - 4.dp.toPx()).coerceAtLeast(ringR + 1f)
                        val innerDiscR = ringR - 8.dp.toPx()

                        // Subtle recessed velvet watch-face disc
                        if (innerDiscR > 1f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = if (colors.isDark) {
                                        listOf(
                                            colors.surface2.copy(alpha = 0.42f),
                                            colors.surface1.copy(alpha = 0.20f),
                                            Color.Transparent
                                        )
                                    } else {
                                        listOf(
                                            colors.surface1.copy(alpha = 0.90f),
                                            colors.surface2.copy(alpha = 0.35f),
                                            Color.Transparent
                                        )
                                    },
                                    center = c,
                                    radius = innerDiscR
                                ),
                                radius = innerDiscR,
                                center = c
                            )
                        }

                        // 12 ultra-subtle architectural perimeter watch indices (clean, zero clutter)
                        val dotColorIdle = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f)
                        val dotColorMajor = if (colors.isDark) Color.White.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.30f)
                        for (i in 0 until 12) {
                            val angle = -PI / 2.0 + (2.0 * PI * i / 12.0)
                            val pt = Offset(c.x + indexDotR * cos(angle).toFloat(), c.y + indexDotR * sin(angle).toFloat())
                            val isCardinal = i % 3 == 0
                            drawCircle(
                                color = if (isCardinal) dotColorMajor else dotColorIdle,
                                radius = (if (isCardinal) 2.1.dp else 1.25.dp).toPx(),
                                center = pt
                            )
                        }

                        // Crisp single precision track
                        val strokeW = (if (isLargeDial) 6.dp else 5.dp).toPx()
                        val trackColor = if (colors.isDark) Color.White.copy(alpha = 0.085f) else Color.Black.copy(alpha = 0.08f)
                        drawCircle(
                            color = trackColor,
                            radius = ringR,
                            center = c,
                            style = Stroke(width = strokeW)
                        )

                        // Instant 1:1 luminous progress arc
                        val sweep = (displayedRing * 360f).coerceIn(3f, 360f)
                        val arcTopLeft = Offset(c.x - ringR, c.y - ringR)
                        val arcSize = Size(ringR * 2f, ringR * 2f)

                        drawArc(
                            color = activeAccent.copy(alpha = if (isMonochromeAccent) 0.14f else 0.22f),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW * 2.1f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeAccent,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        // Precision sculpted head indicator right at the arc tip
                        val headAngle = -PI / 2.0 + (2.0 * PI * displayedRing.coerceIn(0.01f, 1f))
                        val headPt = Offset(
                            c.x + ringR * cos(headAngle).toFloat(),
                            c.y + ringR * sin(headAngle).toFloat()
                        )
                        drawCircle(
                            color = activeAccent,
                            radius = strokeW * 0.92f,
                            center = headPt
                        )
                        drawCircle(
                            color = if (isMonochromeAccent && colors.isDark) Color(0xFF111318) else Color.White,
                            radius = strokeW * 0.42f,
                            center = headPt
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(modifier = Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                            if (isBreak) {
                                Text(
                                    text = if (isRu) "ПЕРЕРЫВ" else "BREAK",
                                    style = NoesisTextStyles.MicroCaps.copy(fontSize = 10.sp),
                                    color = activeAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "$mm:$ss",
                            style = NoesisTextStyles.TimerHero.copy(
                                fontSize = when {
                                    mm.length >= 3 && isLargeDial -> 52.sp
                                    mm.length >= 3 -> 43.sp
                                    isLargeDial -> 64.sp
                                    else -> 52.sp
                                },
                                lineHeight = if (isLargeDial) 68.sp else 56.sp,
                                fontWeight = FontWeight.ExtraLight,
                                letterSpacing = (-2).sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = endClockText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                letterSpacing = 0.4.sp
                            ),
                            color = if (isRunning && focusState.isPaused) colors.warning else colors.textTertiary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (expandedLayout) 14.dp else 10.dp))

            // 2. Thumb-Reach Row: Goal Selector Pill + Daily Barrier Progress Badge (right next to controls!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surface2.copy(alpha = 0.90f))
                        .border(
                            width = 1.dp,
                            color = if (selectedGoal != null) activeAccent.copy(alpha = 0.50f) else colors.borderSubtle,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(role = Role.Button) { haptics.tick(); showGoalPickerSheet = true }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(activeAccent))
                    Text(
                        text = selectedGoal?.localizedTitle(isRu) ?: (if (isRu) "Просто фокус" else "Pure Focus"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                cooldownActive -> colors.warning.copy(alpha = 0.16f)
                                goalReached -> badgeReachedAccent.copy(alpha = 0.14f)
                                else -> colors.surface2
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                cooldownActive -> colors.warning.copy(alpha = 0.45f)
                                goalReached -> badgeReachedAccent.copy(alpha = 0.36f)
                                else -> colors.borderSubtle
                            },
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (goalReached) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = when {
                            cooldownActive -> colors.warning
                            goalReached -> badgeReachedAccent
                            else -> colors.textTertiary
                        },
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isRu) "$todayMinutes/$threshold м" else "$todayMinutes/${threshold}m",
                        style = NoesisTextStyles.TabularMetric.copy(fontSize = 11.5.sp),
                        color = when {
                            cooldownActive -> colors.warning
                            goalReached -> badgeReachedAccent
                            else -> colors.textSecondary
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Fixed-Height Control Zone (82dp — smooth Fluid Slider when idle; Break -1m/+1m or slim bar when running!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isRunning) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NoesisFluidSlider(
                            value = sliderFloat,
                            onValueChange = { raw ->
                                isDraggingSlider = true
                                selectedViaPreset = false
                                val clamped = raw.coerceIn(FOCUS_SLIDER_MIN.toFloat(), FOCUS_SLIDER_MAX.toFloat())
                                sliderFloat = clamped
                                selectedMinutes = clamped.roundToInt()
                            },
                            onValueChangeFinished = {
                                val snapped = sliderFloat.roundToInt().coerceIn(FOCUS_SLIDER_MIN, FOCUS_SLIDER_MAX)
                                sliderFloat = snapped.toFloat()
                                selectedMinutes = snapped
                                isDraggingSlider = false
                                scope.launch { repository.prefs.setFocusDurationMinutes(snapped) }
                            },
                            valueRange = FOCUS_SLIDER_MIN.toFloat()..FOCUS_SLIDER_MAX.toFloat(),
                            activeTrackColor = activeAccent,
                            inactiveTrackColor = colors.surface3,
                            thumbColor = activeAccent,
                            hapticStep = 1f,
                            showDetentTicks = true
                        )

                        val quickPresets = remember(threshold) {
                            val clampedT = threshold.coerceIn(10, FOCUS_SLIDER_MAX)
                            listOf(15, 25, clampedT, 60)
                                .distinct()
                                .let { list ->
                                    if (list.size < 4) (list + listOf(45, 90)).distinct().take(4) else list
                                }
                                .sorted()
                        }
                        val isCustomSelected = !isDraggingSlider && (showCustomMinutesDialog || selectedMinutes > FOCUS_SLIDER_MAX)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickPresets.forEach { mins ->
                                val sel = selectedViaPreset && !isDraggingSlider && selectedMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) activeAccent.copy(alpha = 0.18f) else colors.surface2)
                                        .border(
                                            1.dp,
                                            if (sel) activeAccent else colors.borderSubtle,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable(role = Role.Button) {
                                            haptics.detent()
                                            isDraggingSlider = false
                                            selectedViaPreset = true
                                            selectedMinutes = mins
                                            sliderFloat = mins.coerceIn(FOCUS_SLIDER_MIN, FOCUS_SLIDER_MAX).toFloat()
                                            scope.launch { repository.prefs.setFocusDurationMinutes(mins) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isRu) "${mins}м" else "${mins}m",
                                        style = NoesisTextStyles.TabularMetric.copy(fontSize = 12.5.sp),
                                        color = if (sel) activeAccent else colors.textSecondary,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1.12f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCustomSelected) activeAccent.copy(alpha = 0.18f) else colors.surface2)
                                    .border(
                                        1.dp,
                                        if (isCustomSelected) activeAccent else colors.borderSubtle,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(role = Role.Button) {
                                        haptics.tick()
                                        showCustomMinutesDialog = true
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
                                        tint = if (isCustomSelected) activeAccent else colors.textTertiary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (selectedMinutes > FOCUS_SLIDER_MAX) {
                                            if (isRu) "${selectedMinutes}м" else "${selectedMinutes}m"
                                        } else {
                                            if (isRu) "Своё" else "Custom"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                        color = if (isCustomSelected) activeAccent else colors.textSecondary,
                                        fontWeight = if (isCustomSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                } else if (focusState.flipWarningSec > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.danger.copy(alpha = 0.16f))
                            .border(1.dp, colors.danger.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isRu) "Экраном вниз · стоп через ${focusState.flipWarningSec} с"
                            else "Flip face down · ${focusState.flipWarningSec}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (isBreak) {
                    // Live -1m / +1m adjustment controls during Break
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BreakAdjustPill(
                            label = if (isRu) "−1 мин" else "−1 min",
                            icon = Icons.Rounded.Remove,
                            accent = colors.textSecondary,
                            enabled = focusState.remainingSec > 60,
                            onClick = {
                                haptics.detent()
                                FocusSessionController.adjustRemainingMinutes(context, -1)
                            }
                        )
                        BreakAdjustPill(
                            label = if (isRu) "+1 мин" else "+1 min",
                            icon = Icons.Rounded.Add,
                            accent = activeAccent,
                            enabled = true,
                            onClick = {
                                haptics.detent()
                                FocusSessionController.adjustRemainingMinutes(context, +1)
                            }
                        )
                    }
                } else {
                    // Clean slim progress bar ONLY (zero redundant sentences!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.surface3)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedRing.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(activeAccent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (expandedLayout) 14.dp else 10.dp))

            // 4. Primary Action Row (52dp expanded / 48dp compact — crisp monochrome obsidian support!)
            if (!isRunning) {
                NoesisPrimaryButton(
                    text = if (isRu) "Начать" else "Start",
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = startBtnContainer,
                    contentColor = startBtnContent,
                    onClick = startAction,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(if (expandedLayout) 52.dp else 48.dp)
                        .then(
                            if (startBtnBorder != Color.Transparent) {
                                Modifier.border(1.dp, startBtnBorder, startBtnShape)
                            } else Modifier
                        )
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (expandedLayout) 52.dp else 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!focusState.strictLockActive) {
                        NoesisPrimaryButton(
                            text = if (focusState.isPaused) {
                                if (isRu) "Далее" else "Resume"
                            } else {
                                if (isRu) "Пауза" else "Pause"
                            },
                            icon = if (focusState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            containerColor = startBtnContainer,
                            contentColor = startBtnContent,
                            onClick = {
                                haptics.tick()
                                FocusSessionController.togglePause(context)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (startBtnBorder != Color.Transparent) {
                                        Modifier.border(1.dp, startBtnBorder, startBtnShape)
                                    } else Modifier
                                )
                        )
                        NoesisSecondaryButton(
                            text = if (isRu) "Стоп" else "Finish",
                            icon = Icons.Rounded.Stop,
                            accent = colors.textPrimary,
                            onClick = {
                                haptics.confirm()
                                FocusSessionController.stopAndSave(context)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        NoesisSecondaryButton(
                            text = if (isRu) "Экстренный выход" else "Emergency Exit",
                            icon = Icons.Rounded.Warning,
                            accent = colors.danger,
                            onClick = { haptics.tick(); showEmergencyDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (expandedLayout) 16.dp else 12.dp))
            NoesisDivider(modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(modifier = Modifier.height(if (expandedLayout) 10.dp else 6.dp))

            // 5. Clean 4-Action Bottom Dock: Modes | Breaks | Music (Yandex/Spotify) | Sounds
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FocusDockItem(
                    icon = if (strictOn) Icons.Rounded.Lock else Icons.Rounded.Shield,
                    label = when {
                        strictOn -> if (isRu) "Строгий" else "Strict"
                        activeProtectionCount > 0 -> if (isRu) "Режим ($activeProtectionCount)" else "Modes ($activeProtectionCount)"
                        else -> if (isRu) "Режимы" else "Modes"
                    },
                    active = activeProtectionCount > 0,
                    accent = if (strictOn) colors.danger else colors.accentStrategy,
                    enabled = !isRunning,
                    onClick = { haptics.tick(); showProtectionSheet = true },
                    modifier = Modifier.weight(1f)
                )

                FocusDockItem(
                    icon = Icons.Rounded.LocalCafe,
                    label = if (pomodoroOn) "${breakMin}${if (isRu) "м" else "m"}" else (if (isRu) "Перерыв" else "Break"),
                    active = pomodoroOn,
                    accent = colors.accentChess,
                    enabled = !isRunning,
                    onClick = { haptics.tick(); showBreakSheet = true },
                    modifier = Modifier.weight(1f)
                )

                FocusDockItem(
                    icon = Icons.Rounded.Headphones,
                    label = if (settings.musicConfigured) {
                        if (isRu) musicProv.shortLabelRu() else musicProv.shortLabelEn()
                    } else {
                        if (isRu) "Музыка" else "Music"
                    },
                    active = settings.musicConfigured,
                    accent = colors.accentFocus,
                    enabled = true,
                    onClick = {
                        haptics.confirm()
                        if (!settings.musicConfigured) {
                            showMusicSheet = true
                        } else {
                            MusicPlayerLauncher.open(
                                context = context,
                                providerId = settings.musicProvider,
                                customPackage = settings.musicCustomPkg,
                                playlistUrl = settings.yandexMusicUrl,
                                isRussian = isRu,
                                profilePref = if (settings.manualProfileRoutingEnabled) settings.musicProfilePref else "auto"
                            )
                        }
                    },
                    onLongClick = {
                        haptics.tick()
                        showMusicSheet = true
                    },
                    modifier = Modifier.weight(1f)
                )

                FocusDockItem(
                    icon = Icons.Rounded.GraphicEq,
                    label = if (soundActive) AmbientSoundEngine.presetShortLabel(activeSound, isRu)
                    else (if (isRu) "Звуки" else "Sounds"),
                    active = soundActive,
                    accent = colors.accentMemory,
                    enabled = true,
                    onClick = { haptics.tick(); showSoundSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Sheet 1: Goal Picker Sheet (jumps straight to Дела → Цели on "+ Новая"!)
    if (showGoalPickerSheet) {
        FocusGoalPickerSheet(
            goals = focusGoals,
            selectedGoalId = effectiveGoalId,
            isRu = isRu,
            onDismiss = { showGoalPickerSheet = false },
            onAddGoal = {
                showGoalPickerSheet = false
                onOpenPlannerGoals()
            },
            onSelect = { targetId, targetTitle, targetColor ->
                showGoalPickerSheet = false
                if (targetId != effectiveGoalId) {
                    if (isRunning) {
                        pendingGoalSwitch = Triple(targetId, targetTitle, targetColor)
                    } else {
                        scope.launch { repository.prefs.setFocusTargetGoalId(targetId) }
                    }
                }
            }
        )
    }

    // Sheet 2: Pomodoro Breaks Sheet
    if (showBreakSheet) {
        PomodoroBreakSheet(
            enabled = settings.focusPomodoroEnabled,
            breakMinutes = settings.focusPomodoroBreakMinutes,
            isRu = isRu,
            onDismiss = { showBreakSheet = false },
            onApply = { enabled, mins ->
                scope.launch { repository.prefs.setFocusPomodoroConfig(enabled, mins) }
            }
        )
    }

    // Sheet 3: Ambient Sound Selector (Real Mixkit recordings + Fluid Volume Slider + Zero Jump!)
    if (showSoundSheet) {
        AmbientSoundSheet(
            selectedId = if (isRunning) focusState.ambientSoundId else settings.focusAmbientSound,
            volume = if (isRunning) focusState.ambientVolume else settings.focusAmbientVolume,
            isRunning = isRunning,
            isRu = isRu,
            onDismiss = {
                showSoundSheet = false
                if (!isRunning) {
                    FocusSessionController.setAmbientDuringSessionOrPreview(
                        context = context,
                        soundId = settings.focusAmbientSound,
                        volume = settings.focusAmbientVolume,
                        preview = false
                    )
                }
            },
            onSelect = { id, vol, preview ->
                FocusSessionController.setAmbientDuringSessionOrPreview(context, id, vol, preview = preview)
                scope.launch { repository.prefs.setFocusAmbientConfig(id, vol) }
            }
        )
    }

    // Sheet 4: Music Player Picker / Editor Sheet (tap Music when unconfigured, or long-press anytime!)
    if (showMusicSheet) {
        FocusMusicPickerSheet(
            repository = repository,
            settings = settings,
            isRu = isRu,
            onDismiss = { showMusicSheet = false }
        )
    }

    // Sheet 5: Protection Modes Sheet
    if (showProtectionSheet) {
        FocusProtectionSheet(
            repository = repository,
            settings = settings,
            dndGranted = dndGranted,
            overlayGranted = overlayGranted,
            isRu = isRu,
            onRequestOverlayPermission = {
                awaitingOverlayReturn = true
                GatekeeperPermissions.openOverlaySettings(context)
            },
            onRequestDndPermission = {
                awaitingDndReturn = true
                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
            },
            onDismiss = { showProtectionSheet = false }
        )
    }

    // Custom Duration Dialog (5..180 min)
    if (showCustomMinutesDialog) {
        var customDraft by remember(selectedMinutes) { mutableStateOf(selectedMinutes.toString()) }
        val parsedVal = customDraft.filter { it.isDigit() }.toIntOrNull()
        val validVal = parsedVal != null && parsedVal in FOCUS_SLIDER_MIN..FOCUS_CUSTOM_MAX

        AlertDialog(
            onDismissRequest = { showCustomMinutesDialog = false },
            containerColor = colors.surface1,
            title = {
                Text(
                    text = if (isRu) "Своё время" else "Custom Duration",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = customDraft,
                    onValueChange = { raw -> customDraft = raw.filter { it.isDigit() }.take(3) },
                    label = { Text(if (isRu) "Минуты (5–180)" else "Minutes (5–180)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = validVal,
                    onClick = {
                        val v = (parsedVal ?: 25).coerceIn(FOCUS_SLIDER_MIN, FOCUS_CUSTOM_MAX)
                        showCustomMinutesDialog = false
                        haptics.confirm()
                        selectedViaPreset = false
                        selectedMinutes = v
                        sliderFloat = v.coerceIn(FOCUS_SLIDER_MIN, FOCUS_SLIDER_MAX).toFloat()
                        scope.launch { repository.prefs.setFocusDurationMinutes(v) }
                    }
                ) {
                    Text(
                        text = if (isRu) "Применить" else "Apply",
                        color = if (validVal) activeAccent else colors.textTertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomMinutesDialog = false }) {
                    Text(if (isRu) "Отмена" else "Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Mid-Session Goal Switch Confirm
    pendingGoalSwitch?.let { (nextId, nextTitle, nextColor) ->
        val savedMin = FocusSessionService.computeLoggedMinutesFromSeconds(focusState.elapsedGoalWorkSec)
        AlertDialog(
            onDismissRequest = { pendingGoalSwitch = null },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Сменить занятие?" else "Switch Activity?", color = colors.textPrimary) },
            text = {
                val targetName = nextTitle.ifBlank { if (isRu) "Просто фокус" else "Pure Focus" }
                val prevName = focusState.currentGoalTitle.ifBlank { if (isRu) "Просто фокус" else "Pure Focus" }
                Text(
                    text = if (savedMin >= 1) {
                        if (isRu) "Прошедшие ${savedMin}м запишутся в «$prevName», а дальнейшее время пойдёт в «$targetName»."
                        else "${savedMin}m will be saved to \"$prevName\", and remaining time will go to \"$targetName\"."
                    } else {
                        if (isRu) "Дальнейшее время пойдёт в «$targetName»."
                        else "Remaining time will be logged under \"$targetName\"."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingGoalSwitch = null
                    haptics.confirm()
                    FocusSessionController.switchGoalDuringSession(context, nextId, nextTitle, nextColor)
                    scope.launch { repository.prefs.setFocusTargetGoalId(nextId) }
                }) { Text(if (isRu) "Переключить" else "Switch", color = colors.accentStrategy, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingGoalSwitch = null }) { Text(if (isRu) "Отмена" else "Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            containerColor = colors.surface1,
            title = { Text(if (isRu) "Экстренный выход" else "Emergency Exit", color = colors.danger, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (isRu) {
                        "Отработанные минуты сохранятся, но на сегодня к норме барьера добавится +15 мин, а доступ закроется на 10 мин."
                    } else {
                        "Earned minutes are saved, but +15m will be added to today's barrier threshold and unlocks enter a 10m cooldown."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showEmergencyDialog = false
                    haptics.error()
                    FocusSessionController.emergencyExitStrictLock(context)
                }) { Text(if (isRu) "Выйти" else "Exit Now", color = colors.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) { Text(if (isRu) "Остаться" else "Stay", color = colors.textPrimary) }
            }
        )
    }
}

private fun MusicProvider.shortLabelRu(): String = when (this) {
    MusicProvider.YANDEX -> "Я.Музыка"
    MusicProvider.SPOTIFY -> "Spotify"
    MusicProvider.APPLE_MUSIC -> "Apple"
    MusicProvider.YT_MUSIC -> "YT Music"
    MusicProvider.VK_MUSIC -> "VK Музыка"
    MusicProvider.SOUNDCLOUD -> "SoundCloud"
    MusicProvider.DEEZER -> "Deezer"
    MusicProvider.CUSTOM -> "Музыка"
}

private fun MusicProvider.shortLabelEn(): String = when (this) {
    MusicProvider.YANDEX -> "Yandex"
    MusicProvider.SPOTIFY -> "Spotify"
    MusicProvider.APPLE_MUSIC -> "Apple"
    MusicProvider.YT_MUSIC -> "YT Music"
    MusicProvider.VK_MUSIC -> "VK Music"
    MusicProvider.SOUNDCLOUD -> "SoundCloud"
    MusicProvider.DEEZER -> "Deezer"
    MusicProvider.CUSTOM -> "Music"
}

@Composable
private fun BreakAdjustPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) accent.copy(alpha = 0.14f) else colors.surface2)
            .border(1.dp, if (enabled) accent.copy(alpha = 0.45f) else colors.borderSubtle, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FocusDockItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = NoesisThemeTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .alpha(if (enabled) 1f else 0.45f)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (active) accent.copy(alpha = 0.16f) else colors.surface2.copy(alpha = 0.78f))
                    .border(
                        width = 1.dp,
                        color = if (active) accent.copy(alpha = 0.55f) else colors.borderSubtle.copy(alpha = 0.75f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) accent else colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (active) accent else colors.textSecondary,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusMusicPickerSheet(
    repository: CognitiveRepository,
    settings: UserSettings,
    isRu: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var providerDraft by remember { mutableStateOf(settings.musicProvider) }
    var customPkgDraft by remember { mutableStateOf(settings.musicCustomPkg) }
    var urlDraft by remember { mutableStateOf(settings.yandexMusicUrl) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isRu) "Музыкальный плеер" else "Music Player",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MusicProvider.entries.forEach { prov ->
                    val sel = providerDraft == prov.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) colors.accentFocus else colors.surface2)
                            .border(1.dp, if (sel) colors.accentFocus else colors.borderSubtle, RoundedCornerShape(999.dp))
                            .clickable { haptics.tick(); providerDraft = prov.id }
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isRu) prov.labelRu else prov.labelEn,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) Color.White else colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (providerDraft == "custom") {
                OutlinedTextField(
                    value = customPkgDraft,
                    onValueChange = { customPkgDraft = it },
                    label = { Text(if (isRu) "Пакет приложения" else "App package name") },
                    placeholder = { Text("com.spotify.music") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = urlDraft,
                onValueChange = { urlDraft = it },
                label = { Text(if (isRu) "Ссылка на плейлист (необяз.)" else "Playlist link (optional)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NoesisSecondaryButton(
                    text = if (isRu) "Сохранить" else "Save",
                    accent = colors.textPrimary,
                    onClick = {
                        haptics.confirm()
                        scope.launch {
                            val prof = if (settings.manualProfileRoutingEnabled) settings.musicProfilePref else "auto"
                            repository.prefs.setMusicChoice(true, providerDraft, prof, customPkgDraft)
                            repository.prefs.setYandexMusicUrl(urlDraft)
                        }
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                NoesisPrimaryButton(
                    text = if (isRu) "Открыть" else "Launch",
                    icon = Icons.Rounded.Headphones,
                    containerColor = colors.accentFocus,
                    contentColor = Color.White,
                    onClick = {
                        haptics.confirm()
                        val prof = if (settings.manualProfileRoutingEnabled) settings.musicProfilePref else "auto"
                        scope.launch {
                            repository.prefs.setMusicChoice(true, providerDraft, prof, customPkgDraft)
                            repository.prefs.setYandexMusicUrl(urlDraft)
                        }
                        MusicPlayerLauncher.open(
                            context = context,
                            providerId = providerDraft,
                            customPackage = customPkgDraft,
                            playlistUrl = urlDraft,
                            isRussian = isRu,
                            profilePref = prof
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PomodoroBreakSheet(
    enabled: Boolean,
    breakMinutes: Int,
    isRu: Boolean,
    onDismiss: () -> Unit,
    onApply: (enabled: Boolean, breakMinutes: Int) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = listOf(5, 10, 15, 20, 30)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRu) "Перерывы" else "Breaks",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isRu) "Отдых после завершения таймера" else "Automatic rest after each session",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { next ->
                        haptics.tick()
                        onApply(next, breakMinutes)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accentChess
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (enabled) 1f else 0.42f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { mins ->
                        val sel = enabled && breakMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (sel) colors.accentChess.copy(alpha = 0.20f) else colors.surface2)
                                .border(
                                    width = 1.dp,
                                    color = if (sel) colors.accentChess else colors.borderSubtle,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .clickable {
                                    haptics.detent()
                                    onApply(true, mins)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isRu) "${mins}м" else "${mins}m",
                                style = NoesisTextStyles.TabularMetric.copy(fontSize = 14.sp),
                                color = if (sel) colors.accentChess else colors.textPrimary,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            NoesisPrimaryButton(
                text = if (isRu) "Готово" else "Done",
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusGoalPickerSheet(
    goals: List<PlannerGoalEntity>,
    selectedGoalId: Long,
    isRu: Boolean,
    onDismiss: () -> Unit,
    onAddGoal: () -> Unit,
    onSelect: (id: Long, title: String, colorKey: String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRu) "На чём фокус?" else "Focus Target",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { haptics.tick(); onAddGoal() }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accentStrategy, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isRu) "Новая цель" else "New goal", color = colors.accentStrategy, fontWeight = FontWeight.SemiBold)
                }
            }

            GoalSheetRow(
                title = if (isRu) "Просто фокус" else "Pure Focus",
                color = colors.accentChess,
                selected = selectedGoalId <= 0L,
                onClick = { haptics.tick(); onSelect(-1L, "", "emerald") }
            )

            goals.forEach { goal ->
                val gTitle = goal.localizedTitle(isRu)
                GoalSheetRow(
                    title = gTitle,
                    color = goalColorForKey(goal.colorKey),
                    selected = selectedGoalId == goal.id,
                    onClick = { haptics.tick(); onSelect(goal.id, gTitle, goal.colorKey) }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun GoalSheetRow(
    title: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) color.copy(alpha = 0.16f) else colors.surface2)
            .border(1.dp, if (selected) color else colors.borderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusProtectionSheet(
    repository: CognitiveRepository,
    settings: UserSettings,
    dndGranted: Boolean,
    overlayGranted: Boolean,
    isRu: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestDndPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var appsList by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        appsList = withContext(Dispatchers.IO) { GatekeeperPermissions.loadInstalledLaunchableApps(context) }
    }
    val selectedPkgs = settings.focusBlockedAppsSet
    val filtered = remember(appsList, query) {
        if (query.isBlank()) appsList
        else {
            val q = query.trim().lowercase()
            appsList.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isRu) "Режимы фокуса" else "Focus Modes",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )

            ProtectionModeRow(
                icon = Icons.Rounded.Lock,
                accent = colors.danger,
                title = if (isRu) "Строгий режим" else "Strict Mode",
                subtitle = if (overlayGranted) {
                    if (isRu) "Таймер на весь экран без свайпа · выход: 10м блок +15м к цели"
                    else "Fullscreen lock overlay · early exit: 10m cooldown +15m today"
                } else {
                    if (isRu) "Нужно разрешение «Поверх других окон»" else "Requires Draw Over Apps permission"
                },
                checked = settings.focusStrictLockEnabled,
                onCheckedChange = { enabled ->
                    haptics.tick()
                    if (enabled && !overlayGranted) {
                        onRequestOverlayPermission()
                    } else {
                        scope.launch { repository.prefs.setFocusProtectionModes(strictLock = enabled) }
                    }
                }
            )

            ProtectionModeRow(
                icon = Icons.Rounded.ScreenRotation,
                accent = colors.accentFocus,
                title = if (isRu) "Flip Phone (экраном вниз)" else "Flip Phone (Face Down)",
                subtitle = if (settings.focusStrictLockEnabled) {
                    if (isRu) "Отключит Строгий режим при включении" else "Turns off Strict Mode when enabled"
                } else {
                    if (isRu) "Если поднять телефон — таймер остановится через 15с" else "Picking up the phone stops timer after 15s"
                },
                checked = settings.focusFlipPhoneEnabled,
                onCheckedChange = { enabled ->
                    haptics.tick()
                    scope.launch { repository.prefs.setFocusProtectionModes(flipPhone = enabled) }
                }
            )

            ProtectionModeRow(
                icon = Icons.Rounded.NotificationsOff,
                accent = colors.accentStrategy,
                title = if (isRu) "Блокировать уведомления" else "Silence Notifications (DND)",
                subtitle = if (dndGranted) {
                    if (isRu) "Глушит баннеры, мессенджеры и звук на время сессии"
                    else "Silences popups, chats & sounds during session"
                } else {
                    if (isRu) "Нажмите, чтобы выдать системный доступ «Не беспокоить»"
                    else "Tap to grant Do Not Disturb system access"
                },
                checked = settings.focusBlockNotificationsEnabled && dndGranted,
                onCheckedChange = { enabled ->
                    haptics.tick()
                    if (enabled && !dndGranted) {
                        onRequestDndPermission()
                    } else {
                        scope.launch { repository.prefs.setFocusProtectionModes(blockNotifications = enabled) }
                    }
                }
            )

            NoesisDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRu) "Блокировать приложения (${selectedPkgs.size})" else "Block Apps (${selectedPkgs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isRu) "Закрыты во время таймера, даже если барьер открыт" else "Blocked during sessions even if barrier is open",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.focusBlockAppsEnabled,
                    onCheckedChange = { enabled ->
                        haptics.tick()
                        scope.launch { repository.prefs.setFocusProtectionModes(blockApps = enabled) }
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.danger)
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isRu) "Поиск приложения..." else "Search apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered.take(80), key = { it.packageName }) { app ->
                    val sel = app.packageName in selectedPkgs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) colors.danger.copy(alpha = 0.15f) else colors.surface2)
                            .border(
                                1.dp,
                                if (sel) colors.danger.copy(alpha = 0.45f) else colors.borderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptics.tick()
                                val next = if (sel) selectedPkgs - app.packageName else selectedPkgs + app.packageName
                                scope.launch {
                                    repository.prefs.setFocusBlockedApps(next)
                                    repository.prefs.setFocusProtectionModes(blockApps = next.isNotEmpty())
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (sel) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            NoesisPrimaryButton(
                text = if (isRu) "Готово" else "Done",
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ProtectionModeRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) accent.copy(alpha = 0.10f) else colors.surface2)
            .border(1.dp, if (checked) accent.copy(alpha = 0.42f) else colors.borderSubtle, RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AmbientSoundSheet(
    selectedId: String,
    volume: Float,
    isRunning: Boolean,
    isRu: Boolean,
    onDismiss: () -> Unit,
    onSelect: (id: String, vol: Float, preview: Boolean) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var volDraft by remember(volume) { mutableFloatStateOf(volume.coerceIn(0.05f, 1f)) }
    val loadingId by AmbientSoundEngine.loadingId.collectAsState()

    val soundPresets = remember { AmbientSoundEngine.presets.filter { it.id != "off" } }
    val isMuted = selectedId == "off"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface1
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isRu) "Фоновые звуки" else "Ambient Sounds",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isMuted) colors.surface2 else colors.accentMemory.copy(alpha = 0.14f))
                        .border(1.dp, if (isMuted) colors.borderSubtle else colors.accentMemory.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .clickable(enabled = !isMuted) {
                            haptics.tick()
                            onSelect("off", volDraft, false)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isMuted) (if (isRu) "Выкл" else "Off") else (if (isRu) "Выключить" else "Mute"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMuted) colors.textTertiary else colors.accentMemory,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                soundPresets.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { preset ->
                            val sel = selectedId == preset.id
                            val isLoading = loadingId == preset.id
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) colors.accentMemory.copy(alpha = 0.20f) else colors.surface2)
                                    .border(1.dp, if (sel) colors.accentMemory else colors.borderSubtle, RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        if (sel) onSelect("off", volDraft, false)
                                        else onSelect(preset.id, volDraft, !isRunning)
                                    }
                                    .padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isRu) preset.labelRu else preset.labelEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (sel) colors.accentMemory else colors.textPrimary,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                when {
                                    isLoading -> {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.accentMemory)
                                    }
                                    sel -> {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accentMemory, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2)
                    .alpha(if (isMuted) 0.38f else 1f)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isRu) "Громкость" else "Volume", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Text("${(volDraft * 100).roundToInt()}%", style = NoesisTextStyles.TabularMetric, color = if (isMuted) colors.textTertiary else colors.accentMemory, fontWeight = FontWeight.Bold)
                }
                NoesisFluidSlider(
                    value = volDraft,
                    enabled = !isMuted,
                    onValueChange = { v ->
                        volDraft = v.coerceIn(0.05f, 1f)
                        AmbientSoundEngine.updateVolume(volDraft)
                    },
                    onValueChangeFinished = {
                        if (!isMuted) onSelect(selectedId, volDraft, !isRunning)
                    },
                    valueRange = 0.05f..1f,
                    activeTrackColor = colors.accentMemory,
                    inactiveTrackColor = colors.surface3,
                    thumbColor = colors.accentMemory,
                    hapticStep = 0.05f
                )
            }

            NoesisPrimaryButton(
                text = if (isRu) "Готово" else "Done",
                containerColor = colors.accentStrategy,
                contentColor = colors.onAccent,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * True Full-Screen Edge-to-Edge AMOLED Focus Clock hosted directly inside MainActivity's real Window
 * (covers 100% top-to-bottom behind status bar & nav bar with ZERO grey strips!).
 * Supports two selectable styles:
 * - "flip": 2×2 mechanical split-flap charcoal cards with center split seam
 * - "minimal": Giant ultra-light stacked digits (tap anywhere to toggle HUD chrome)
 */
@Composable
fun FocusFullScreenOverlay(
    focusState: FocusSessionState,
    clockStyle: String,
    isRu: Boolean,
    onSelectClockStyle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = rememberNoesisHaptics()

    var showStylePicker by remember { mutableStateOf(false) }
    var showChrome by remember { mutableStateOf(true) }
    var soundMutedLocally by remember { mutableStateOf(false) }

    BackHandler {
        if (showStylePicker) showStylePicker = false
        else onDismiss()
    }

    // Hide BOTH status bar & navigation bar on the real Activity window -> true edge-to-edge #000000!
    DisposableEffect(Unit) {
        val win = context.findHostActivity()?.window
        if (win != null) {
            runCatching {
                WindowCompat.setDecorFitsSystemWindows(win, false)
                win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    win.attributes = win.attributes.apply {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                val ctrl = WindowInsetsControllerCompat(win, view)
                ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctrl.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (win != null) {
                runCatching {
                    win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    WindowInsetsControllerCompat(win, view).show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    // Auto-hide chrome in Minimal mode after 4s for pure distraction-free digits
    LaunchedEffect(clockStyle, showChrome, showStylePicker) {
        if (clockStyle == "minimal" && showChrome && !showStylePicker) {
            delay(4000L)
            showChrome = false
        }
    }

    val remSec = focusState.remainingSec.coerceAtLeast(0)
    val mins = remSec / 60
    val secs = remSec % 60
    val mStr = mins.toString().padStart(2, '0')
    val sStr = secs.toString().padStart(2, '0')
    val isBreak = focusState.phase == FocusPhase.BREAK

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showStylePicker) {
                    showStylePicker = false
                } else {
                    showChrome = !showChrome
                }
            }
    ) {
        // Center Clock Display
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (clockStyle == "minimal") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        text = mStr,
                        fontSize = if (mStr.length >= 3) 128.sp else 164.sp,
                        lineHeight = 166.sp,
                        fontWeight = FontWeight.ExtraLight,
                        color = Color(0xFFD0D4DC),
                        letterSpacing = 6.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = sStr,
                        fontSize = 164.sp,
                        lineHeight = 166.sp,
                        fontWeight = FontWeight.ExtraLight,
                        color = Color(0xFFD0D4DC),
                        letterSpacing = 6.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                // 2x2 Mechanical Split-Flap Cards (matching user's reference screenshot!)
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (mStr.length >= 3) {
                        FlipPairWideCard(text = mStr)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlipDigitCard(digit = mStr[0].toString(), modifier = Modifier.weight(1f))
                            FlipDigitCard(digit = mStr[1].toString(), modifier = Modifier.weight(1f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlipDigitCard(digit = sStr[0].toString(), modifier = Modifier.weight(1f))
                        FlipDigitCard(digit = sStr[1].toString(), modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Top HUD Bar (Close X + Sound + Clock Style Switcher)
        AnimatedVisibility(
            visible = showChrome || clockStyle == "flip",
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            haptics.tick()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                }

                if (isBreak) {
                    Text(
                        text = if (isRu) "ПЕРЕРЫВ" else "BREAK",
                        style = NoesisTextStyles.MicroCaps,
                        color = Color(0xFF94A3B8),
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (focusState.ambientSoundId != "off") {
                        Icon(
                            imageVector = if (soundMutedLocally) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color(0xFFD0D4DC),
                            modifier = Modifier
                                .size(26.dp)
                                .clickable {
                                    haptics.tick()
                                    soundMutedLocally = !soundMutedLocally
                                    if (soundMutedLocally) {
                                        AmbientSoundEngine.stop()
                                    } else {
                                        AmbientSoundEngine.start(focusState.ambientSoundId, focusState.ambientVolume)
                                    }
                                }
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = null,
                        tint = Color(0xFFD0D4DC),
                        modifier = Modifier
                            .size(26.dp)
                            .clickable {
                                haptics.tick()
                                showStylePicker = true
                            }
                    )
                }
            }
        }

        // Bottom Floating Control Capsule (-1 [break] | +1 | Pause/Play | Close X [paused])
        AnimatedVisibility(
            visible = showChrome || clockStyle == "flip",
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF1D1E26))
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (isBreak) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (remSec > 60) 0.92f else 0.30f))
                            .clickable(enabled = remSec > 60) {
                                haptics.detent()
                                FocusSessionController.adjustRemainingMinutes(context, -1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("−1", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            haptics.detent()
                            FocusSessionController.adjustRemainingMinutes(context, +1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+1", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0xFF343642)))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            haptics.tick()
                            FocusSessionController.togglePause(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (focusState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (focusState.isPaused && !focusState.strictLockActive) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF323440))
                            .clickable {
                                haptics.confirm()
                                FocusSessionController.stopAndSave(context)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Flip vs Minimal Clock Style Picker Modal (matching user's reference screenshot!)
        if (showStylePicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB8000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showStylePicker = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF1C1D24))
                        .border(1.dp, Color(0xFF2E303D), RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = if (isRu) "Стиль часов" else "Clock Style",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Flip Preview Tile
                        val flipSel = clockStyle != "minimal"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                                .border(if (flipSel) 2.dp else 1.dp, if (flipSel) Color.White else Color(0xFF2E303D), RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.tick()
                                    onSelectClockStyle("flip")
                                    showStylePicker = false
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("2", "5", "0", "0").forEach { d ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 24.dp, height = 38.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF22242B)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(d, color = Color(0xFFE2E5EC), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.Black))
                                    }
                                }
                            }
                        }

                        // Minimal Thin Preview Tile
                        val minSel = clockStyle == "minimal"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                                .border(if (minSel) 2.dp else 1.dp, if (minSel) Color.White else Color(0xFF2E303D), RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.tick()
                                    onSelectClockStyle("minimal")
                                    showStylePicker = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "25 00",
                                color = Color(0xFFD0D4DC),
                                fontWeight = FontWeight.ExtraLight,
                                fontSize = 26.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showStylePicker = false }) {
                            Text(if (isRu) "Закрыть" else "Close", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipDigitCard(digit: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(210.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1A1B1F)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit,
            fontSize = 128.sp,
            lineHeight = 132.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFCFD3DC),
            maxLines = 1,
            softWrap = false
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.Black)
        )
    }
}

@Composable
private fun FlipPairWideCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1A1B1F)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 112.sp,
            lineHeight = 116.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFCFD3DC),
            letterSpacing = 6.sp,
            maxLines = 1,
            softWrap = false
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.Black)
        )
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
