package com.noesis.app.gatekeeper

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.noesis.app.core.MotivationLibrary
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.NoesisFontMode
import com.noesis.app.core.designsystem.NoesisThemeMode
import com.noesis.app.core.designsystem.goalColorIntForKey
import com.noesis.app.core.designsystem.paletteForTheme
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Theme-aware & font-aware full-bleed modal overlay for NOESIS Gatekeeper.
 * - Adapts authentically to all 5 signature themes (Graphite, Light, Liquid Glass, Onyx, Latte).
 * - Full-close exit stops background audio, waits 95ms for input focus, fires conditional BACK
 *   pulses to finish YouTube/ReVanced cleanly instead of minimizing it, falls back to HOME,
 *   and kills background processes after oom_adj drops.
 */
object GatekeeperOverlayController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val showingLock = AtomicBoolean(false)
    private var activeOverlayView: View? = null
    private var activeWindowManager: WindowManager? = null

    @Volatile
    var isShowing: Boolean = false
        private set

    @Volatile
    private var lastTriggerAtMs: Long = 0L

    fun showOrLaunchBarrier(
        context: Context,
        packageName: String,
        appName: String,
        isTest: Boolean = false,
        isShortsIntercept: Boolean = false,
        onResisted: () -> Unit,
        onGoHome: () -> Unit,
        onBack: (() -> Unit)? = null,
        isStillInBlockedApp: (() -> Boolean)? = null
    ) {
        val now = System.currentTimeMillis()
        if (!isTest) {
            if (now < GatekeeperRuntimeCache.dismissGraceUntilMs) return
            if (now - lastTriggerAtMs < 3500L && isShowing) return
        }
        if (!showingLock.compareAndSet(false, true)) return
        lastTriggerAtMs = now

        if (!Settings.canDrawOverlays(context)) {
            showingLock.set(false)
            launchChallengeActivity(context, packageName, appName, isTest = isTest)
            return
        }

        val appCtx = context.applicationContext
        mainHandler.post {
            if (activeOverlayView != null) {
                isShowing = true
                return@post
            }
            try {
                val themedCtx = ContextThemeWrapper(appCtx, android.R.style.Theme_Material_NoActionBar)
                val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    flags,
                    PixelFormat.OPAQUE
                ).apply {
                    gravity = Gravity.FILL
                    x = 0
                    y = 0
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        fitInsetsTypes = 0
                    }
                }

                val view = buildOverlayView(
                    context = themedCtx,
                    appName = appName,
                    isShortsIntercept = isShortsIntercept,
                    onResist = {
                        GatekeeperRuntimeCache.dismissGraceUntilMs = System.currentTimeMillis() + 6000L
                        dismissImmediateOnMain()
                        onResisted()
                        if (!isTest) {
                            closeBlockedAppCompletely(
                                appCtx = appCtx,
                                packageName = packageName,
                                appName = appName,
                                isShortsOnly = isShortsIntercept && !ShortsDetector.isWholeAppShortFeed(packageName),
                                onGoHome = onGoHome,
                                onBack = onBack,
                                isStillInBlockedApp = isStillInBlockedApp
                            )
                        }
                    },
                    onStartChallenge = {
                        GatekeeperRuntimeCache.dismissGraceUntilMs = System.currentTimeMillis() + 3000L
                        dismissImmediateOnMain()
                        launchChallengeActivity(appCtx, packageName, appName, isTest = isTest)
                    }
                )
                wm.addView(view, params)
                activeOverlayView = view
                activeWindowManager = wm
                isShowing = true
            } catch (_: Exception) {
                activeOverlayView = null
                activeWindowManager = null
                isShowing = false
                showingLock.set(false)
                launchChallengeActivity(appCtx, packageName, appName, isTest = isTest)
            }
        }
    }

    /**
     * Multi-stage full exit for YouTube / ReVanced:
     * 1) Immediately stop & pause media playback + request transient AudioFocus.
     * 2) Wait 95ms after overlay detach so the blocked app actually has window focus, then send
     *    up to 3 conditional BACK pulses (95ms, 220ms, 350ms) while still inside the blocked app
     *    to finish its Activity stack rather than minimizing it into Recents/PiP.
     * 3) Fallback to HOME at 460ms if still open.
     * 4) Terminate background process at 950ms, 1700ms, 2600ms after oom_adj drops.
     */
    private fun closeBlockedAppCompletely(
        appCtx: Context,
        packageName: String,
        appName: String,
        isShortsOnly: Boolean,
        onGoHome: () -> Unit,
        onBack: (() -> Unit)?,
        isStillInBlockedApp: (() -> Boolean)?
    ) {
        // 1. Silence any media playback immediately
        runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null) {
                am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_STOP))
                am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_STOP))
                am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
                am.requestAudioFocus(focusReq)
                mainHandler.postDelayed({ runCatching { am.abandonAudioFocusRequest(focusReq) } }, 650L)
            }
        }

        // For in-app Shorts/Reels exit, simply press BACK out of Shorts without killing main YouTube/Instagram
        if (isShortsOnly) {
            mainHandler.postDelayed({
                runCatching { onBack?.invoke() ?: GatekeeperAccessibilityService.instance?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK) }
            }, 90L)
            return
        }

        val sendHomeIntent = Runnable {
            val home = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            runCatching { onGoHome() }
            runCatching { appCtx.startActivity(home) }
        }

        // 2. Use AccessibilityService to dismiss from Recents (3-button & gesture nav compatible!)
        val svc = GatekeeperAccessibilityService.instance
        val clearRecents = GatekeeperRuntimeCache.latestSettings.clearFromRecentsEnabled
        if (svc != null) {
            svc.closeAndRemoveFromRecents(
                blockedPackage = packageName,
                blockedLabel = appName,
                clearRecents = clearRecents,
                onCompleteHomeFallback = { sendHomeIntent.run() }
            )
        } else if (onBack != null) {
            longArrayOf(95L, 220L, 350L).forEach { delayMs ->
                mainHandler.postDelayed({
                    if (isStillInBlockedApp?.invoke() != false) runCatching { onBack() }
                }, delayMs)
            }
            mainHandler.postDelayed(sendHomeIntent, 460L)
        } else {
            mainHandler.postDelayed(sendHomeIntent, 60L)
            mainHandler.postDelayed(sendHomeIntent, 220L)
        }

        // 3. Kill background processes after transition finishes
        val killBg = Runnable {
            runCatching {
                val actMgr = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                actMgr?.killBackgroundProcesses(packageName)
            }
        }
        mainHandler.postDelayed(killBg, 950L)
        mainHandler.postDelayed(killBg, 1800L)
        mainHandler.postDelayed(killBg, 2600L)
    }

    private fun dismissImmediateOnMain() {
        val view = activeOverlayView
        val wm = activeWindowManager
        if (view != null && wm != null) {
            runCatching { wm.removeViewImmediate(view) }
        }
        activeOverlayView = null
        activeWindowManager = null
        isShowing = false
        showingLock.set(false)
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dismissImmediateOnMain()
        } else {
            mainHandler.post { dismissImmediateOnMain() }
        }
    }

    fun launchChallengeActivity(context: Context, packageName: String, appName: String, isTest: Boolean) {
        val intent = Intent(context, GatekeeperBarrierActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(GatekeeperBarrierActivity.EXTRA_PACKAGE_NAME, packageName)
            putExtra(GatekeeperBarrierActivity.EXTRA_APP_NAME, appName)
            putExtra(GatekeeperBarrierActivity.EXTRA_IS_TEST, isTest)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Sleek full-screen lock shown when the user opens a distracting app during an active Focus Timer
     * (even if the normal daily Barrier is unlocked), or tries to leave NOESIS in Strict Focus Lock mode.
     */
    fun showFocusTimerLockOverlay(
        context: Context,
        packageName: String,
        appName: String,
        remainingSec: Int,
        isStrictAppReturn: Boolean = false,
        onReturnToTimer: () -> Unit,
        onBack: (() -> Unit)? = null,
        isStillInBlockedApp: (() -> Boolean)? = null
    ) {
        val now = System.currentTimeMillis()
        if (now < GatekeeperRuntimeCache.dismissGraceUntilMs) return
        if (now - lastTriggerAtMs < 2500L && isShowing) return
        if (!Settings.canDrawOverlays(context)) {
            onReturnToTimer()
            return
        }
        if (!showingLock.compareAndSet(false, true)) return
        lastTriggerAtMs = now

        val appCtx = context.applicationContext
        mainHandler.post {
            if (activeOverlayView != null) {
                isShowing = true
                return@post
            }
            try {
                val themedCtx = ContextThemeWrapper(appCtx, android.R.style.Theme_Material_NoActionBar)
                val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    flags,
                    PixelFormat.OPAQUE
                ).apply {
                    gravity = Gravity.FILL
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
                }

                val settings = GatekeeperRuntimeCache.latestSettings
                val isEn = settings.language == "en"
                val palette = paletteForTheme(NoesisThemeMode.fromId(settings.themeMode))
                val mm = (remainingSec.coerceAtLeast(0) / 60).toString().padStart(2, '0')
                val ss = (remainingSec.coerceAtLeast(0) % 60).toString().padStart(2, '0')

                fun dp(v: Int): Int = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), themedCtx.resources.displayMetrics
                ).toInt()

                fun handleReturn() {
                    GatekeeperRuntimeCache.dismissGraceUntilMs = System.currentTimeMillis() + 3500L
                    dismissImmediateOnMain()
                    closeBlockedAppCompletely(
                        appCtx = appCtx,
                        packageName = packageName,
                        appName = appName,
                        isShortsOnly = false,
                        onGoHome = onReturnToTimer,
                        onBack = onBack,
                        isStillInBlockedApp = isStillInBlockedApp
                    )
                    mainHandler.postDelayed({ runCatching { onReturnToTimer() } }, 180L)
                }

                val root = object : LinearLayout(themedCtx) {
                    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
                        if (event?.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                            handleReturn()
                            return true
                        }
                        return super.dispatchKeyEvent(event)
                    }
                }.apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isFocusableInTouchMode = true
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(palette.bgVoid.toArgb(), palette.surface1.toArgb(), palette.bgVoid.toArgb())
                    )
                    setPadding(dp(24), dp(48), dp(24), dp(48))
                }

                val card = LinearLayout(themedCtx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(26), dp(30), dp(26), dp(28))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(palette.cardGradientTop.toArgb(), palette.cardGradientBottom.toArgb())
                    ).apply {
                        cornerRadius = dp(28).toFloat()
                        setStroke(dp(1), palette.borderStrong.toArgb())
                    }
                }

                val badgeTv = TextView(themedCtx).apply {
                    text = if (isEn) "FOCUS SESSION ACTIVE" else "ФОКУС АКТИВЕН"
                    setTextColor(palette.accentChess.toArgb())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    typeface = Typeface.DEFAULT_BOLD
                    letterSpacing = 0.12f
                    setPadding(dp(12), dp(5), dp(12), dp(5))
                    background = GradientDrawable().apply {
                        setColor(blendColor(palette.surface2.toArgb(), palette.accentChess.toArgb(), 0.22f))
                        cornerRadius = dp(999).toFloat()
                    }
                }

                val timerTv = TextView(themedCtx).apply {
                    text = "$mm:$ss"
                    setTextColor(palette.textPrimary.toArgb())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 52f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, dp(14), 0, dp(10))
                }
                val titleTv = TextView(themedCtx).apply {
                    text = if (isStrictAppReturn) {
                        if (isEn) "Strict Focus Lock" else "Режим строгого фокуса"
                    } else {
                        if (isEn) "Hold Your Focus" else "Удерживай фокус"
                    }
                    setTextColor(palette.textPrimary.toArgb())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, 0, 0, dp(8))
                }
                val bodyTv = TextView(themedCtx).apply {
                    text = if (isStrictAppReturn) {
                        if (isEn) "Finish the session or use Emergency Exit inside NOESIS."
                        else "Завершите сессию или используйте Экстренный выход внутри NOESIS."
                    } else {
                        if (isEn) "$appName stays locked until your timer finishes."
                        else "«$appName» заблокировано до завершения таймера."
                    }
                    setTextColor(palette.textSecondary.toArgb())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                    gravity = Gravity.CENTER
                    setLineSpacing(dp(4).toFloat(), 1.05f)
                    setPadding(0, 0, 0, dp(24))
                }
                val btn = Button(themedCtx).apply {
                    text = if (isEn) "Back to Focus Timer" else "Вернуться к таймеру"
                    isAllCaps = false
                    setTextColor(0xFFFFFFFF.toInt())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    minimumHeight = dp(54)
                    setPadding(dp(22), dp(15), dp(22), dp(15))
                    background = GradientDrawable().apply {
                        setColor(palette.accentChess.toArgb())
                        cornerRadius = dp(999).toFloat()
                    }
                    setOnClickListener { handleReturn() }
                }

                card.addView(badgeTv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                card.addView(timerTv)
                card.addView(titleTv)
                card.addView(bodyTv)
                card.addView(btn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                root.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

                wm.addView(root, params)
                activeOverlayView = root
                activeWindowManager = wm
                isShowing = true
            } catch (_: Exception) {
                activeOverlayView = null
                activeWindowManager = null
                isShowing = false
                showingLock.set(false)
                onReturnToTimer()
            }
        }
    }

    private fun buildOverlayView(
        context: Context,
        appName: String,
        isShortsIntercept: Boolean,
        onResist: () -> Unit,
        onStartChallenge: () -> Unit
    ): View {
        fun dp(v: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), context.resources.displayMetrics
        ).toInt()

        val settings = GatekeeperRuntimeCache.latestSettings
        val isEn = settings.language == "en"
        val themeMode = NoesisThemeMode.fromId(settings.themeMode)
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val palette = paletteForTheme(themeMode, systemDark)
        val fontMode = NoesisFontMode.fromId(settings.fontMode)
        val quote = if (isShortsIntercept) {
            if (settings.motivationEnabled) {
                if (isEn) "$appName is blocked. | Don't trade your focus for 15-second loops."
                else "$appName заблокированы. | Не разменивай фокус на ролики по 15 секунд."
            } else {
                if (isEn) "Shorts blocked" else "Shorts заблокированы"
            }
        } else {
            MotivationLibrary.pickQuoteForSettings(
                sourceMode = settings.motivationSourceMode,
                customRaw = settings.customMotivationQuotesRaw,
                isRussian = !isEn
            )
        }
        val (lead, punch) = MotivationLibrary.splitQuoteLeadAndPunch(quote)

        val quoteTypeface = when (fontMode) {
            NoesisFontMode.SERIF -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            NoesisFontMode.MONO -> Typeface.MONOSPACE
            NoesisFontMode.MODERN -> Typeface.SANS_SERIF
        }
        val uiBold = when (fontMode) {
            NoesisFontMode.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            else -> Typeface.DEFAULT_BOLD
        }
        val uiRegular = when (fontMode) {
            NoesisFontMode.MONO -> Typeface.MONOSPACE
            else -> Typeface.DEFAULT
        }

        val bgBase = palette.bgVoid.toArgb()
        val bgMid = when (palette.cardStyle) {
            CardVisualStyle.LIQUID_GLASS -> blendColor(bgBase, palette.ambientGlowPrimary.toArgb(), 0.22f)
            CardVisualStyle.BRUSHED_METAL -> 0xFF060608.toInt()
            CardVisualStyle.SOFT_ELEVATED -> 0xFFEEE6DA.toInt()
            CardVisualStyle.FLAT -> blendColor(bgBase, palette.surface1.toArgb(), 0.35f)
        }
        val cardFillTop = when (palette.cardStyle) {
            CardVisualStyle.LIQUID_GLASS -> palette.cardGradientTop.copy(alpha = 0.96f).toArgb()
            CardVisualStyle.BRUSHED_METAL -> palette.cardGradientTop.toArgb()
            else -> palette.surface1.toArgb()
        }
        val cardFillBottom = when (palette.cardStyle) {
            CardVisualStyle.LIQUID_GLASS -> palette.cardGradientBottom.copy(alpha = 0.98f).toArgb()
            CardVisualStyle.BRUSHED_METAL -> palette.cardGradientBottom.toArgb()
            else -> palette.surface1.toArgb()
        }
        val cardBorder = when (palette.cardStyle) {
            CardVisualStyle.LIQUID_GLASS, CardVisualStyle.BRUSHED_METAL -> palette.glassHighlightTop.toArgb()
            else -> palette.borderStrong.toArgb()
        }
        val innerSurfaceBg = palette.surface2.copy(alpha = 1f).toArgb()
        val primaryText = palette.textPrimary.toArgb()
        val secondaryText = palette.textSecondary.toArgb()
        val tertiaryText = palette.textTertiary.toArgb()

        val isPillStyle = palette.cardStyle == CardVisualStyle.LIQUID_GLASS ||
            palette.cardStyle == CardVisualStyle.SOFT_ELEVATED
        val buttonCorner = if (isPillStyle) dp(999).toFloat() else dp(15).toFloat()

        val primaryBtnBg = when (themeMode) {
            NoesisThemeMode.LATTE_CREAM -> palette.accentStrategy.toArgb() // Rich Dark Espresso
            NoesisThemeMode.LIQUID_GLASS -> palette.accentStrategy.toArgb() // Vivid iOS Blue
            else -> palette.accentChess.toArgb()
        }
        val primaryBtnFg = when (themeMode) {
            NoesisThemeMode.LATTE_CREAM -> palette.onAccent.toArgb()
            NoesisThemeMode.LIQUID_GLASS -> 0xFFFFFFFF.toInt()
            else -> if (palette.isDark) 0xFF04130E.toInt() else 0xFFFFFFFF.toInt()
        }

        val root = object : LinearLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
                if (event?.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    onResist()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusableInTouchMode = true
            fitsSystemWindows = false
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(bgBase, bgMid, bgBase)
            )
            setPadding(dp(22), dp(48), dp(22), dp(48))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            setPadding(dp(24), dp(26), dp(24), dp(24))
            background = GradientDrawable(
                if (palette.cardStyle == CardVisualStyle.LIQUID_GLASS) {
                    GradientDrawable.Orientation.TOP_BOTTOM
                } else {
                    GradientDrawable.Orientation.TL_BR
                },
                intArrayOf(cardFillTop, cardFillBottom)
            ).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), cardBorder)
            }
        }

        // Motivation poster styled according to user's motivationVisualStyle ("standard" | "noir" | "book_page")
        val visualStyle = settings.motivationVisualStyle
        val quoteContainer: View = when (visualStyle) {
            "noir" -> {
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(18), dp(22), dp(18), dp(22))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TR_BL,
                        intArrayOf(0xFF1F222A.toInt(), 0xFF0A0B0E.toInt(), 0xFF040406.toInt())
                    ).apply {
                        cornerRadius = dp(18).toFloat()
                        setStroke(dp(1), 0xFF20222A.toInt())
                    }
                    val combined = if (lead.isNotBlank()) "$lead\n$punch" else punch
                    addView(
                        TextView(context).apply {
                            text = combined
                            setTextColor(0xFFB6BCC6.toInt())
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
                            gravity = Gravity.CENTER
                            setLineSpacing(dp(5).toFloat(), 1.08f)
                        }
                    )
                }
            }

            "book_page" -> {
                object : LinearLayout(context) {
                    private val bleedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0C241C14 }
                    private val gutterPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    private val clipPath = Path()
                    private val cardBounds = RectF()
                    private val cornerPx = dp(18).toFloat()

                    init {
                        setWillNotDraw(false)
                    }

                    override fun onDraw(canvas: Canvas) {
                        val w = width.toFloat()
                        val h = height.toFloat()
                        if (w > 0f && h > 0f) {
                            cardBounds.set(0f, 0f, w, h)
                            clipPath.reset()
                            clipPath.addRoundRect(cardBounds, cornerPx, cornerPx, Path.Direction.CW)
                            val save = canvas.save()
                            canvas.clipPath(clipPath)

                            gutterPaint.shader = LinearGradient(
                                0f, 0f, w * 0.14f, 0f,
                                intArrayOf(0x1C3A2E20, 0x053A2E20, 0x00000000),
                                null,
                                Shader.TileMode.CLAMP
                            )
                            canvas.drawRect(0f, 0f, w * 0.14f, h, gutterPaint)

                            val widths = floatArrayOf(0.56f, 0.72f, 0.48f, 0.68f, 0.52f, 0.74f, 0.44f)
                            widths.forEachIndexed { idx, wf ->
                                val topY = h * (0.14f + idx * 0.11f)
                                val leftX = w * (0.12f + (idx % 2) * 0.05f)
                                canvas.drawRect(leftX, topY, (leftX + w * wf).coerceAtMost(w * 0.90f), topY + dp(4).toFloat(), bleedPaint)
                            }
                            canvas.restoreToCount(save)
                        }
                        super.onDraw(canvas)
                    }
                }.apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(24), dp(18), dp(22), dp(22))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(0xFFF5EFE4.toInt(), 0xFFECE2D1.toInt(), 0xFFE0D4C0.toInt())
                    ).apply {
                        cornerRadius = dp(18).toFloat()
                        setStroke(dp(1), 0xFFBCAE97.toInt())
                    }
                    addView(
                        TextView(context).apply {
                            text = "— ✦ —"
                            setTextColor(0xFF8A7A65.toInt())
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                            typeface = Typeface.SERIF
                            letterSpacing = 0.15f
                            gravity = Gravity.CENTER
                            setPadding(0, 0, 0, dp(8))
                        }
                    )
                    if (lead.isNotBlank()) {
                        addView(
                            TextView(context).apply {
                                text = lead
                                setTextColor(0xFF342A21.toInt())
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                                typeface = Typeface.SERIF
                                setLineSpacing(dp(5).toFloat(), 1.06f)
                                setPadding(0, 0, 0, dp(10))
                            }
                        )
                        addView(
                            TextView(context).apply {
                                text = punch
                                setTextColor(0xFF15100B.toInt())
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f)
                                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                                gravity = Gravity.END
                                setLineSpacing(dp(5).toFloat(), 1.06f)
                            }
                        )
                    } else {
                        addView(
                            TextView(context).apply {
                                text = punch
                                setTextColor(0xFF1A140E.toInt())
                                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f)
                                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                                gravity = Gravity.CENTER
                                setLineSpacing(dp(5).toFloat(), 1.06f)
                            }
                        )
                    }
                }
            }

            else -> {
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    val accentBar = View(context).apply {
                        background = GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            intArrayOf(palette.accentFocus.toArgb(), palette.accentStrategy.toArgb())
                        ).apply {
                            cornerRadius = dp(99).toFloat()
                        }
                    }
                    addView(
                        accentBar,
                        LinearLayout.LayoutParams(dp(44), dp(4)).apply { bottomMargin = dp(14) }
                    )

                    val styledQuote = SpannableStringBuilder()
                    if (lead.isNotBlank()) {
                        styledQuote.append(lead)
                        styledQuote.setSpan(ForegroundColorSpan(secondaryText), 0, lead.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        styledQuote.setSpan(AbsoluteSizeSpan(16, true), 0, lead.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        styledQuote.append("\n\n")
                    }
                    val punchStart = styledQuote.length
                    styledQuote.append(punch)
                    styledQuote.setSpan(ForegroundColorSpan(primaryText), punchStart, styledQuote.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    styledQuote.setSpan(AbsoluteSizeSpan(24, true), punchStart, styledQuote.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    styledQuote.setSpan(StyleSpan(Typeface.BOLD), punchStart, styledQuote.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

                    addView(
                        TextView(context).apply {
                            text = styledQuote
                            typeface = quoteTypeface
                            setLineSpacing(dp(6).toFloat(), 1.06f)
                        }
                    )
                }
            }
        }

        // Active goals inside a height-capped ScrollView so 15+ goals or long names NEVER overflow!
        val activeGoals = GatekeeperRuntimeCache.activeGoals.ifEmpty {
            GatekeeperRuntimeCache.activeGoalTitles.map { ActiveGoalChip(it, "blue") }
        }
        val goalsBox = if (activeGoals.isNotEmpty()) {
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(innerSurfaceBg)
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(1), palette.borderSubtle.toArgb())
                }
            }
            val headerTv = TextView(context).apply {
                text = if (isEn) "Waiting for you" else "Твои цели"
                setTextColor(tertiaryText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = uiBold
                setPadding(0, 0, 0, dp(8))
            }
            container.addView(headerTv)

            val maxListHeightPx = dp(140)
            val scrollView = object : ScrollView(context) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val cappedSpec = MeasureSpec.makeMeasureSpec(maxListHeightPx, MeasureSpec.AT_MOST)
                    super.onMeasure(widthMeasureSpec, cappedSpec)
                }
            }.apply {
                isVerticalScrollBarEnabled = true
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            }

            val listCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
            }
            activeGoals.forEachIndexed { idx, goal ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, if (idx == 0) 0 else dp(7), 0, 0)
                }
                val dot = View(context).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(goalColorIntForKey(goal.colorKey))
                    }
                }
                val titleTv = TextView(context).apply {
                    text = goal.title
                    setTextColor(primaryText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                    typeface = uiRegular
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }
                row.addView(
                    dot,
                    LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(10) }
                )
                row.addView(
                    titleTv,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                )
                listCol.addView(row)
            }
            scrollView.addView(listCol)
            container.addView(
                scrollView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            container
        } else null

        val resistBtn = Button(context).apply {
            text = if (isShortsIntercept) {
                if (isEn) "Exit Shorts" else "Выйти из Shorts"
            } else {
                if (isEn) "Close & Focus" else "Закрыть и к делу"
            }
            isAllCaps = false
            setTextColor(primaryBtnFg)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = uiBold
            setPadding(dp(20), dp(15), dp(20), dp(15))
            background = GradientDrawable().apply {
                setColor(primaryBtnBg)
                cornerRadius = buttonCorner
            }
            setOnClickListener { onResist() }
        }

        val nowMs = System.currentTimeMillis()
        val emergencyCooldownLeftMin = if (settings.isEmergencyCooldownActive(nowMs)) {
            (((settings.focusEmergencyCooldownUntilMs - nowMs) / 60_000L) + 1L).toInt().coerceAtLeast(1)
        } else 0
        val showUnlockBtn = !(isShortsIntercept && settings.shortsBlockMode == "always") && emergencyCooldownLeftMin == 0
        val unlockThresholdMin = settings.effectiveFocusUnlockThresholdToday()

        val thresholdHintView = if (!isShortsIntercept) {
            TextView(context).apply {
                text = if (emergencyCooldownLeftMin > 0) {
                    if (isEn) "Emergency cooldown active · $emergencyCooldownLeftMin min remaining"
                    else "Экстренное остывание · осталось $emergencyCooldownLeftMin мин"
                } else {
                    if (isEn) "Daily focus auto-unlock: $unlockThresholdMin min (editable in Settings)"
                    else "Авто-снятие барьера за $unlockThresholdMin мин фокуса в день"
                }
                setTextColor(if (emergencyCooldownLeftMin > 0) palette.warning.toArgb() else tertiaryText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = uiRegular
                gravity = Gravity.CENTER
            }
        } else null

        val unlockBtn = if (showUnlockBtn) {
            Button(context).apply {
                text = if (settings.aiUnlockEnabled) {
                    if (isEn) "Confirm Work" else "Подтвердить работу"
                } else {
                    if (isEn) "Log Completed Work" else "Записать работу"
                }
                isAllCaps = false
                setTextColor(primaryText)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = uiBold
                setPadding(dp(20), dp(14), dp(20), dp(14))
                background = GradientDrawable().apply {
                    setColor(innerSurfaceBg)
                    cornerRadius = buttonCorner
                    setStroke(dp(1), cardBorder)
                }
                setOnClickListener { onStartChallenge() }
            }
        } else null

        if (settings.motivationEnabled || isShortsIntercept) {
            card.addView(
                quoteContainer,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(20)
                }
            )
        }
        if (goalsBox != null) {
            card.addView(
                goalsBox,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(20)
                }
            )
        }
        card.addView(
            resistBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        if (unlockBtn != null) {
            card.addView(
                unlockBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(10)
                }
            )
        }
        if (thresholdHintView != null) {
            card.addView(
                thresholdHintView,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(12)
                }
            )
        }

        root.addView(
            card,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return root
    }

    private fun blendColor(base: Int, tint: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (((base shr 16) and 0xFF) * inv + ((tint shr 16) and 0xFF) * ratio).toInt().coerceIn(0, 255)
        val g = (((base shr 8) and 0xFF) * inv + ((tint shr 8) and 0xFF) * ratio).toInt().coerceIn(0, 255)
        val b = ((base and 0xFF) * inv + (tint and 0xFF) * ratio).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
