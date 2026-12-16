package com.noesis.app.gatekeeper

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.noesis.app.feature.focus.StrictFocusOverlayController

/**
 * Experimental scheduled per-app Grayscale (Color Correction / Monochromacy) enforcer.
 *
 * Dual-mode architecture using 100% documented Android APIs:
 * 1. Auto-Switch Mode (when user optionally grants WRITE_SECURE_SETTINGS once via ADB/Shizuku):
 *    - Automatically turns system Monochromacy ON upon entering selected apps after the cutoff hour.
 *    - Immediately re-enables it if the user toggles Color Correction OFF inside a tracked app.
 *    - Optionally restores normal color when leaving back to desktop/other apps, and re-enables upon re-entry.
 * 2. Shortcut-Monitor Mode (zero ADB / root required — works with the user's Vol Up + Vol Down 2s shortcut):
 *    - Reads Android's public `accessibility_display_daltonizer_enabled` setting via ContentObserver.
 *    - Shows a lightweight non-focusable gate overlay (so hardware Volume Up + Volume Down shortcuts always pass
 *      straight through to Android!) whenever a tracked app is opened without grayscale active, or if grayscale
 *      is turned off mid-session. Dismisses automatically the instant Color Correction turns ON.
 */
object GrayscaleEnforcer {

    const val ADB_GRANT_COMMAND = "adb shell pm grant com.noesis.app android.permission.WRITE_SECURE_SETTINGS"
    private const val KEY_DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
    private const val KEY_DALTONIZER_MODE = "accessibility_display_daltonizer"
    private const val MODE_MONOCHROMACY = 0

    private val mainHandler: Handler by lazy { Handler(Looper.getMainLooper()) }
    @Volatile
    private var enforcedByNoesis: Boolean = false
    @Volatile
    private var lastTrackedPkg: String = ""
    @Volatile
    private var gateOverlayView: View? = null
    @Volatile
    private var lastReassertAtMs: Long = 0L

    val isGateShowing: Boolean
        get() = gateOverlayView != null

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun isSystemGrayscaleEnabled(context: Context): Boolean {
        return runCatching {
            val cr = context.contentResolver
            val enabled = Settings.Secure.getInt(cr, KEY_DALTONIZER_ENABLED, 0) == 1
            if (!enabled) return@runCatching false
            val mode = Settings.Secure.getInt(cr, KEY_DALTONIZER_MODE, MODE_MONOCHROMACY)
            // 0 = AOSP Monochromacy (Grayscale); -1 = unset default on some OEM skins when enabled
            mode == MODE_MONOCHROMACY || mode == -1
        }.getOrDefault(false)
    }

    fun trySetSystemGrayscale(context: Context, enable: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return runCatching {
            val cr = context.contentResolver
            if (enable) {
                Settings.Secure.putInt(cr, KEY_DALTONIZER_MODE, MODE_MONOCHROMACY)
                Settings.Secure.putInt(cr, KEY_DALTONIZER_ENABLED, 1)
                enforcedByNoesis = true
            } else {
                Settings.Secure.putInt(cr, KEY_DALTONIZER_ENABLED, 0)
                enforcedByNoesis = false
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Pure schedule helper (unit-tested):
     * - startHour == endHour -> active 24h
     * - startHour < endHour  -> active in [startHour, endHour) e.g. 14..22 means 14:00–21:59
     * - startHour > endHour  -> overnight window e.g. 21..7 means 21:00–06:59; 21..0 means 21:00–23:59
     */
    fun isHourInWindow(currentHour: Int, startHour: Int, endHour: Int): Boolean {
        val h = currentHour.coerceIn(0, 23)
        val s = startHour.coerceIn(0, 23)
        val e = endHour.coerceIn(0, 23)
        if (s == e) return true
        return if (s < e) {
            h in s until e
        } else {
            h >= s || h < e
        }
    }

    fun evaluateForPackage(
        context: Context,
        pkg: String?,
        onGoHome: () -> Unit
    ) {
        val settings = GatekeeperRuntimeCache.latestSettings
        if (!settings.grayscaleEnabled || settings.grayscaleAppsSet.isEmpty()) {
            dismissGateOverlay(context)
            return
        }

        // Never collide with full Barrier or Strict Focus overlays
        if (GatekeeperOverlayController.isShowing || StrictFocusOverlayController.isShowing) {
            dismissGateOverlay(context)
            return
        }

        val cleanPkg = pkg.orEmpty()
        val isTrackedApp = cleanPkg.isNotBlank() && cleanPkg in settings.grayscaleAppsSet
        val scheduleActive = settings.isGrayscaleScheduleActiveNow()

        if (!scheduleActive || !isTrackedApp) {
            onLeftTrackedApp(context)
            return
        }

        lastTrackedPkg = cleanPkg
        if (isSystemGrayscaleEnabled(context)) {
            dismissGateOverlay(context)
            return
        }

        // Grayscale is currently OFF inside a tracked app during active schedule!
        val now = System.currentTimeMillis()
        if (hasWriteSecureSettings(context)) {
            dismissGateOverlay(context)
            if (now - lastReassertAtMs >= 300L) {
                lastReassertAtMs = now
                trySetSystemGrayscale(context, true)
            }
            return
        }

        // Fallback mode (no ADB): show sleek non-focusable gate so Vol Up + Vol Down 2s shortcut works natively!
        val appLabel = runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(cleanPkg, 0)).toString()
        }.getOrDefault(cleanPkg.substringAfterLast('.'))

        showGateOverlay(
            context = context,
            appName = appLabel,
            startHour = settings.grayscaleStartHour,
            isEn = settings.language == "en",
            onGoHome = {
                dismissGateOverlay(context)
                onGoHome()
            }
        )
    }

    fun onLeftTrackedApp(context: Context) {
        dismissGateOverlay(context)
        val settings = GatekeeperRuntimeCache.latestSettings
        if (enforcedByNoesis && settings.grayscaleAutoRestoreColor && hasWriteSecureSettings(context)) {
            trySetSystemGrayscale(context, false)
        }
        lastTrackedPkg = ""
    }

    fun onSystemDaltonizerChanged(
        context: Context,
        activePackageProvider: () -> String?,
        onGoHome: () -> Unit
    ) {
        val settings = GatekeeperRuntimeCache.latestSettings
        if (!settings.grayscaleEnabled || !settings.isGrayscaleScheduleActiveNow()) {
            dismissGateOverlay(context)
            return
        }

        if (isSystemGrayscaleEnabled(context)) {
            // User enabled Color Correction via shortcut (or ADB succeeded) -> immediately unblock!
            dismissGateOverlay(context)
            return
        }

        // User just turned Color Correction OFF! Check whether they are currently inside a tracked app.
        val currentPkg = activePackageProvider() ?: lastTrackedPkg
        if (currentPkg.isNotBlank() && currentPkg in settings.grayscaleAppsSet) {
            evaluateForPackage(context, currentPkg, onGoHome)
        }
    }

    private fun showGateOverlay(
        context: Context,
        appName: String,
        startHour: Int,
        isEn: Boolean,
        onGoHome: () -> Unit
    ) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (gateOverlayView != null) return@post
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return@post
            val dm = context.resources.displayMetrics
            fun dp(v: Int): Int = (v * dm.density).toInt()

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#F50A0B0F"))
                setPadding(dp(26), dp(40), dp(26), dp(40))
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(22), dp(26), dp(22), dp(22))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#16181F"))
                    cornerRadius = dp(24).toFloat()
                    setStroke(dp(1), Color.parseColor("#38FFFFFF"))
                }
            }

            val badge = TextView(context).apply {
                text = if (isEn) "GRAYSCALE · AFTER %02d:00".format(startHour) else "СЕРЫЙ ЭКРАН · ПОСЛЕ %02d:00".format(startHour)
                setTextColor(Color.parseColor("#A1A8B8"))
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(12), dp(5), dp(12), dp(5))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#24FFFFFF"))
                    cornerRadius = dp(999).toFloat()
                }
            }
            card.addView(badge)

            val titleTv = TextView(context).apply {
                text = if (isEn) "Switch $appName to Grayscale" else "Включите серый экран для $appName"
                setTextColor(Color.WHITE)
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(0, dp(16), 0, dp(10))
            }
            card.addView(titleTv)

            val bodyTv = TextView(context).apply {
                text = if (isEn) {
                    "Hold Volume ↑ + ↓ for 2 seconds (or enable Color Correction → Grayscale).\n\nThis screen closes automatically as soon as grayscale turns on."
                } else {
                    "Зажмите «Громкость ↑ + ↓» на 2 секунды (или включите системную серую цветокоррекцию).\n\nЭто окно исчезнет автоматически сразу после включения."
                }
                setTextColor(Color.parseColor("#C4CAD8"))
                textSize = 14.5f
                gravity = Gravity.CENTER
                setLineSpacing(dp(4).toFloat(), 1f)
                setPadding(0, 0, 0, dp(22))
            }
            card.addView(bodyTv)

            val homeBtn = TextView(context).apply {
                text = if (isEn) "Leave App" else "Выйти на рабочий стол"
                setTextColor(Color.WHITE)
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(14), dp(20), dp(14))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2A2E3B"))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#44FFFFFF"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener { onGoHome() }
            }
            card.addView(homeBtn)

            val settingsBtn = TextView(context).apply {
                text = if (isEn) "Open Accessibility Settings" else "Открыть настройки цветокоррекции"
                setTextColor(Color.parseColor("#8D96AA"))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(14), dp(12), dp(4))
                setOnClickListener {
                    dismissGateOverlay(context)
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                }
            }
            card.addView(settingsBtn)

            root.addView(
                card,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            // CRITICAL: FLAG_NOT_FOCUSABLE keeps hardware Volume Up + Volume Down (2s) Android Accessibility shortcut working!
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            runCatching {
                wm.addView(root, params)
                gateOverlayView = root
            }
        }
    }

    fun dismissGateOverlay(context: Context) {
        mainHandler.post {
            val view = gateOverlayView ?: return@post
            gateOverlayView = null
            runCatching {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.removeViewImmediate(view)
            }
        }
    }
}
