package com.noesis.app.feature.focus

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.noesis.app.core.designsystem.NoesisFontMode
import com.noesis.app.core.designsystem.NoesisThemeMode
import com.noesis.app.core.designsystem.paletteForTheme
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Full-bleed TYPE_APPLICATION_OVERLAY lock screen for Focus Strict Mode.
 * Prevents swiping away or jumping into other apps during a strict focus session.
 * Only exit paths: finish the session naturally, or confirm "Emergency Exit" (10m cooldown +15m today).
 */
object StrictFocusOverlayController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val attachLock = AtomicBoolean(false)

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var ringView: StrictTickRingView? = null
    private var tvPhase: TextView? = null
    private var tvClock: TextView? = null
    private var tvGoal: TextView? = null
    private var tvStatusHint: TextView? = null
    private var btnDim: TextView? = null
    private var btnSound: TextView? = null
    private var btnEmergency: TextView? = null
    private var controlsContainer: View? = null
    private var confirmOverlay: View? = null
    private var confirmBody: TextView? = null
    private var dimVeil: View? = null

    private var isDimmed = false
    private var isSoundMuted = false
    private var isRuCached = false
    private var activeSoundIdCached = "off"
    private var activeSoundVolCached = 0.55f

    @Volatile
    var isShowing: Boolean = false
        private set

    fun show(
        context: Context,
        initialState: FocusSessionState,
        onEmergencyExit: () -> Unit
    ) {
        if (!Settings.canDrawOverlays(context)) return
        if (!attachLock.compareAndSet(false, true)) {
            updateTick(initialState)
            return
        }

        val appCtx = context.applicationContext
        mainHandler.post {
            if (rootView != null) {
                isShowing = true
                updateViewsOnMain(initialState)
                return@post
            }
            try {
                val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val themedCtx = ContextThemeWrapper(appCtx, android.R.style.Theme_Material_NoActionBar)
                val settings = GatekeeperRuntimeCache.latestSettings
                isRuCached = settings.language != "en"
                isDimmed = false
                isSoundMuted = false
                activeSoundIdCached = initialState.ambientSoundId
                activeSoundVolCached = initialState.ambientVolume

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

                val view = buildRootView(themedCtx, onEmergencyExit)
                wm.addView(view, params)
                windowManager = wm
                rootView = view
                isShowing = true
                updateViewsOnMain(initialState)
            } catch (_: Exception) {
                clearRefsOnMain()
            }
        }
    }

    fun updateTick(state: FocusSessionState) {
        if (!isShowing) return
        mainHandler.post {
            if (rootView != null) {
                updateViewsOnMain(state)
            }
        }
    }

    fun dismiss() {
        mainHandler.post {
            val view = rootView
            val wm = windowManager
            if (view != null && wm != null) {
                runCatching { wm.removeViewImmediate(view) }
            }
            clearRefsOnMain()
        }
    }

    private fun clearRefsOnMain() {
        rootView = null
        windowManager = null
        ringView = null
        tvPhase = null
        tvClock = null
        tvGoal = null
        tvStatusHint = null
        btnDim = null
        btnSound = null
        btnEmergency = null
        controlsContainer = null
        confirmOverlay = null
        confirmBody = null
        dimVeil = null
        isShowing = false
        isDimmed = false
        attachLock.set(false)
    }

    private fun updateViewsOnMain(state: FocusSessionState) {
        val mm = (state.remainingSec / 60).toString().padStart(2, '0')
        val ss = (state.remainingSec % 60).toString().padStart(2, '0')
        tvClock?.text = "$mm:$ss"

        val progress = if (state.totalPhaseSec > 0) {
            (1f - state.remainingSec.toFloat() / state.totalPhaseSec.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        ringView?.setProgress(progress, isBreak = state.phase == FocusPhase.BREAK)

        val phaseStr = when {
            state.phase == FocusPhase.BREAK -> if (isRuCached) "ПЕРЕРЫВ · #${state.pomodoroCycle}" else "BREAK · #${state.pomodoroCycle}"
            state.pomodoroEnabled -> if (isRuCached) "СТРОГИЙ ФОКУС · #${state.pomodoroCycle}" else "STRICT FOCUS · #${state.pomodoroCycle}"
            else -> if (isRuCached) "СТРОГИЙ РЕЖИМ" else "STRICT MODE"
        }
        tvPhase?.text = phaseStr

        val goalStr = state.currentGoalTitle.ifBlank { if (isRuCached) "Просто фокус" else "Just focus" }
        tvGoal?.text = goalStr

        val workedMin = state.elapsedGoalWorkSec / 60
        tvStatusHint?.text = if (isRuCached) {
            if (workedMin >= 1) "Записано: $workedMin мин · держи ритм" else "Экран зафиксирован до окончания таймера"
        } else {
            if (workedMin >= 1) "Logged: ${workedMin}m · stay locked in" else "Screen locked until timer finishes"
        }

        activeSoundIdCached = state.ambientSoundId
        activeSoundVolCached = state.ambientVolume
        btnSound?.visibility = if (state.ambientSoundId != "off") View.VISIBLE else View.GONE
        btnSound?.text = if (isSoundMuted) {
            if (isRuCached) "Звук выкл" else "Muted"
        } else {
            AmbientSoundEngine.presetShortLabel(state.ambientSoundId, isRuCached)
        }
    }

    private fun buildRootView(context: Context, onEmergencyExit: () -> Unit): View {
        val settings = GatekeeperRuntimeCache.latestSettings
        val themeMode = NoesisThemeMode.fromId(settings.themeMode)
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val palette = paletteForTheme(themeMode, systemDark)
        val fontMode = NoesisFontMode.fromId(settings.fontMode)
        val isRu = settings.language != "en"

        val dp = { v: Float ->
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, context.resources.displayMetrics).toInt()
        }
        val baseTf = when (fontMode) {
            NoesisFontMode.SERIF -> Typeface.SERIF
            NoesisFontMode.MONO -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }

        val accentColor = palette.accentFocus.toArgb()
        val breakColor = palette.accentStrategy.toArgb()
        val dangerColor = palette.danger.toArgb()

        val root = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
                // Consume BACK so user cannot exit strict mode via back gesture/button
                if (event?.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.action == KeyEvent.ACTION_UP && confirmOverlay?.visibility == View.VISIBLE) {
                        confirmOverlay?.visibility = View.GONE
                    }
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFocusable = true
            isFocusableInTouchMode = true
            isClickable = true
            setBackgroundColor(Color.parseColor("#06090F"))
        }

        // Subtle atmospheric backdrop canvas
        val backdrop = object : View(context) {
            private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                canvas.drawColor(Color.parseColor("#05080E"))
                val cx = width * 0.5f
                val cy = height * 0.40f
                val radius = min(width, height) * 0.72f
                if (radius > 10f) {
                    glowPaint.shader = RadialGradient(
                        cx, cy, radius,
                        intArrayOf(
                            Color.argb(46, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                            Color.argb(18, Color.red(breakColor), Color.green(breakColor), Color.blue(breakColor)),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
                }
            }
        }
        root.addView(backdrop, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Main vertical content
        val mainCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24f), dp(64f), dp(24f), dp(42f))
        }

        // Top badge pill: Strict Mode + Goal
        val goalPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(99f).toFloat()
                setColor(Color.argb(34, 255, 255, 255))
                setStroke(dp(1f), Color.argb(48, 255, 255, 255))
            }
            setPadding(dp(16f), dp(8f), dp(16f), dp(8f))
        }
        val dot = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentColor)
            }
        }
        goalPill.addView(dot, LinearLayout.LayoutParams(dp(8f), dp(8f)).apply { marginEnd = dp(9f) })
        val goalTv = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.parseColor("#E6ECF5"))
            typeface = Typeface.create(baseTf, Typeface.BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        tvGoal = goalTv
        goalPill.addView(goalTv)
        mainCol.addView(goalPill, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Spacer
        mainCol.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))

        // Center ring + clock stack
        val dialBox = FrameLayout(context)
        val dialSize = dp(286f)
        val ring = StrictTickRingView(context, accentColor, breakColor)
        ringView = ring
        dialBox.addView(ring, FrameLayout.LayoutParams(dialSize, dialSize, Gravity.CENTER))

        val clockCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val phaseTv = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTextColor(Color.argb(185, 210, 224, 240))
            typeface = Typeface.create(baseTf, Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
        }
        tvPhase = phaseTv
        clockCol.addView(phaseTv)

        val clockTv = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 62f)
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        tvClock = clockTv
        clockCol.addView(clockTv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8f)
        })

        dialBox.addView(clockCol, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        mainCol.addView(dialBox, LinearLayout.LayoutParams(dialSize, dialSize))

        val hintTv = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(Color.argb(150, 200, 214, 232))
            typeface = baseTf
            gravity = Gravity.CENTER
        }
        tvStatusHint = hintTv
        mainCol.addView(hintTv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(22f)
        })

        // Spacer
        mainCol.addView(View(context), LinearLayout.LayoutParams(1, 0, 1.1f))

        // Bottom controls container (hidden when dimmed to pure black)
        val bottomBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        controlsContainer = bottomBox

        val utilRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun makeChip(label: String, strokeColor: Int, bgAlpha: Int, textColor: Int, onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(textColor)
                typeface = Typeface.create(baseTf, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = dp(99f).toFloat()
                    setColor(Color.argb(bgAlpha, 255, 255, 255))
                    setStroke(dp(1f), strokeColor)
                }
                setPadding(dp(18f), dp(11f), dp(18f), dp(11f))
                setOnClickListener { onClick() }
            }
        }

        val soundChip = makeChip(
            label = if (isRu) "Звук" else "Sound",
            strokeColor = Color.argb(54, 255, 255, 255),
            bgAlpha = 22,
            textColor = Color.parseColor("#DDE6F3")
        ) {
            isSoundMuted = !isSoundMuted
            if (isSoundMuted) {
                AmbientSoundEngine.stop()
            } else if (activeSoundIdCached != "off") {
                AmbientSoundEngine.start(activeSoundIdCached, activeSoundVolCached)
            }
            btnSound?.text = if (isSoundMuted) {
                if (isRu) "Звук выкл" else "Muted"
            } else {
                AmbientSoundEngine.presetShortLabel(activeSoundIdCached, isRu)
            }
        }
        btnSound = soundChip
        utilRow.addView(soundChip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(10f)
        })

        val dimChip = makeChip(
            label = if (isRu) "Чёрный экран" else "AMOLED Black",
            strokeColor = Color.argb(54, 255, 255, 255),
            bgAlpha = 22,
            textColor = Color.parseColor("#DDE6F3")
        ) {
            isDimmed = true
            dimVeil?.visibility = View.VISIBLE
            controlsContainer?.visibility = View.INVISIBLE
            goalPill.visibility = View.INVISIBLE
            tvStatusHint?.visibility = View.INVISIBLE
        }
        btnDim = dimChip
        utilRow.addView(dimChip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        bottomBox.addView(utilRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Emergency exit subtle crimson button
        val emergencyBtn = TextView(context).apply {
            text = if (isRu) "Экстренный выход" else "Emergency exit"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTextColor(Color.argb(235, Color.red(dangerColor), Color.green(dangerColor), Color.blue(dangerColor)))
            typeface = Typeface.create(baseTf, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(99f).toFloat()
                setColor(Color.argb(28, Color.red(dangerColor), Color.green(dangerColor), Color.blue(dangerColor)))
                setStroke(dp(1f), Color.argb(110, Color.red(dangerColor), Color.green(dangerColor), Color.blue(dangerColor)))
            }
            setPadding(dp(22f), dp(11f), dp(22f), dp(11f))
            setOnClickListener {
                confirmOverlay?.visibility = View.VISIBLE
            }
        }
        btnEmergency = emergencyBtn
        bottomBox.addView(emergencyBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(16f)
        })

        mainCol.addView(bottomBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        root.addView(mainCol, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Pure black AMOLED dim veil (behind ring/clock? No — semi-opaque full veil that lets tap wake controls, or pure black behind mainCol? Better: tap-to-wake transparent layer over screen while dimming background to pure #000000!)
        val veil = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
            isClickable = true
            setOnClickListener {
                isDimmed = false
                visibility = View.GONE
                controlsContainer?.visibility = View.VISIBLE
                goalPill.visibility = View.VISIBLE
                tvStatusHint?.visibility = View.VISIBLE
            }
        }
        // Keep the pure black backdrop *behind* mainCol? No, if dimVeil is added between backdrop and mainCol and mainCol stays clickable when dimmed:
        root.addView(veil, 1, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        dimVeil = veil
        mainCol.setOnClickListener {
            if (isDimmed) {
                isDimmed = false
                veil.visibility = View.GONE
                controlsContainer?.visibility = View.VISIBLE
                goalPill.visibility = View.VISIBLE
                tvStatusHint?.visibility = View.VISIBLE
            }
        }

        // Inline Emergency Exit Confirmation Modal
        val modalBg = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(215, 4, 6, 10))
            visibility = View.GONE
            isClickable = true
            setOnClickListener { visibility = View.GONE }
        }
        val modalCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(24f).toFloat()
                setColor(Color.parseColor("#131823"))
                setStroke(dp(1f), Color.argb(120, Color.red(dangerColor), Color.green(dangerColor), Color.blue(dangerColor)))
            }
            setPadding(dp(22f), dp(22f), dp(22f), dp(20f))
            isClickable = true
        }
        val modalTitle = TextView(context).apply {
            text = if (isRu) "Прервать строгий режим?" else "Abort Strict Mode?"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            setTextColor(Color.WHITE)
            typeface = Typeface.create(baseTf, Typeface.BOLD)
        }
        modalCard.addView(modalTitle)

        val modalBody = TextView(context).apply {
            text = if (isRu) {
                "Отработанные минуты сохранятся в дневник.\n\nСанкции за досрочный выход:\n• Доступ к заблокированным приложениям закроется на 10 минут\n• К норме барьера сегодня добавится +15 минут"
            } else {
                "Logged minutes will be saved.\n\nEarly exit penalties:\n• Blocked apps stay locked for a 10-minute cooldown\n• +15 minutes added to today's barrier threshold"
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.parseColor("#B8C4D8"))
            typeface = baseTf
            setLineSpacing(0f, 1.25f)
        }
        confirmBody = modalBody
        modalCard.addView(modalBody, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10f)
        })

        val modalBtnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        val stayBtn = TextView(context).apply {
            text = if (isRu) "Остаться" else "Stay focused"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.WHITE)
            typeface = Typeface.create(baseTf, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(14f).toFloat()
                setColor(accentColor)
            }
            setPadding(dp(18f), dp(11f), dp(18f), dp(11f))
            setOnClickListener { modalBg.visibility = View.GONE }
        }
        val exitBtn = TextView(context).apply {
            text = if (isRu) "Выйти" else "Exit"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(dangerColor)
            typeface = Typeface.create(baseTf, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = dp(14f).toFloat()
                setColor(Color.argb(34, Color.red(dangerColor), Color.green(dangerColor), Color.blue(dangerColor)))
            }
            setPadding(dp(18f), dp(11f), dp(18f), dp(11f))
            setOnClickListener {
                modalBg.visibility = View.GONE
                onEmergencyExit()
            }
        }
        modalBtnRow.addView(exitBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(10f)
        })
        modalBtnRow.addView(stayBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        modalCard.addView(modalBtnRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(20f)
        })

        modalBg.addView(modalCard, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
            marginStart = dp(24f)
            marginEnd = dp(24f)
        })
        confirmOverlay = modalBg
        root.addView(modalBg, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        return root
    }

    private class StrictTickRingView(
        context: Context,
        private val workColor: Int,
        private val breakColor: Int
    ) : View(context) {

        private var progress = 0f
        private var isBreak = false

        private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val idlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(46, 255, 255, 255)
        }

        fun setProgress(value: Float, isBreak: Boolean) {
            this.progress = value.coerceIn(0f, 1f)
            this.isBreak = isBreak
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val outerR = min(width, height) / 2f - 6f
            val innerR = outerR - outerR * 0.11f
            val tickCount = 84
            val litTicks = (progress * tickCount).toInt()
            val strokeW = (outerR * 0.022f).coerceAtLeast(3.5f)
            activePaint.strokeWidth = strokeW
            idlePaint.strokeWidth = strokeW * 0.9f
            activePaint.color = if (isBreak) breakColor else workColor

            for (i in 0 until tickCount) {
                val angle = -PI / 2.0 + (2.0 * PI * i / tickCount)
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val sx = cx + innerR * cosA
                val sy = cy + innerR * sinA
                val ex = cx + outerR * cosA
                val ey = cy + outerR * sinA
                val p = if (i < litTicks) activePaint else idlePaint
                canvas.drawLine(sx, sy, ex, ey, p)
            }
        }
    }
}
