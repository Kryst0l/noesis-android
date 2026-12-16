package com.noesis.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.WeekFields

internal fun defaultDeviceUtcOffsetHours(): Int = runCatching {
    (ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 3600).coerceIn(-12, 14)
}.getOrDefault(0)

private val Context.noesisDataStore: DataStore<Preferences> by preferencesDataStore(name = "noesis_prefs")

@Serializable
data class WeekdaySchedule(
    val restAllDay: Boolean = false,
    val freeHoursEnabled: Boolean = false,
    val startHour: Int = 21,
    val endHour: Int = 23
)

object ScheduleJsonCodec {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }

    fun decodeWeekdayMap(raw: String): Map<Int, WeekdaySchedule> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val strMap = json.decodeFromString<Map<String, WeekdaySchedule>>(raw)
            strMap.mapNotNull { (k, v) -> k.toIntOrNull()?.takeIf { it in 1..7 }?.to(v) }.toMap()
        }.getOrDefault(emptyMap())
    }

    fun encodeWeekdayMap(map: Map<Int, WeekdaySchedule>): String {
        val strMap = map.filterKeys { it in 1..7 }.mapKeys { it.key.toString() }
        return json.encodeToString(strMap)
    }

    fun decodeTtsRates(raw: String): Map<String, Float> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, Float>>(raw)
        }.getOrDefault(emptyMap())
    }

    fun encodeTtsRates(map: Map<String, Float>): String = json.encodeToString(map)

    fun decodeStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    fun encodeStringMap(map: Map<String, String>): String = json.encodeToString(map)
}

data class UserSettings(
    val language: String = "en",
    val themeMode: String = "auto",
    val fontMode: String = "modern",
    val launcherIconAlias: String = "default",
    val utcOffsetHours: Int = 0,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val aiSmartNotesEnabled: Boolean = true,
    val routineDefaultChecked: Boolean = false,
    val selectedFocusGoalId: Long = 0L,

    // App Blocker & Separate AI Verification Toggle
    val gatekeeperEnabled: Boolean = false,
    val aiUnlockEnabled: Boolean = true,
    val clearFromRecentsEnabled: Boolean = true,
    val strictFocusUntilMs: Long = 0L,
    val unlockRewardMode: String = "until_end_of_day", // "until_end_of_day" or "minutes"
    val defaultTokenMinutes: Int = 30,
    val defaultDailyLimit: Int = 4,
    val gatekeeperDifficulty: Int = 1,
    val gatekeeperChallengeMode: String = "ai_judge",
    val coolingBreathSeconds: Int = 5,
    val deepPassesAvailable: Int = 0,
    val dailyLimitLiftedDayKey: String = "",

    // Anti-Impulse Settings Lock (First setup free; default Master Key documented on GitHub README)
    val blockerLockActivated: Boolean = false,
    val blockerMasterKey: String = "NOESIS-GITHUB-FOCUS",
    val passwordResetUnlockAtMs: Long = 0L,

    // Independent Shorts / Reels / Vertical Feed Blocker
    val shortsBlockerEnabled: Boolean = false,
    val shortsBlockMode: String = "always", // "always" | "daily_allowance" | "unlock_with_work"
    val shortsDailyMinutes: Int = 10,
    val shortsUsedTodaySec: Int = 0,
    val shortsUsedDayKey: String = "",
    val shortsPlatformsCsv: String = "youtube,instagram,tiktok",

    // Motivation Customization
    val motivationEnabled: Boolean = true,
    val showMotivationOnFocus: Boolean = true,
    val motivationSourceMode: String = "builtin", // "builtin" | "custom" | "mixed"
    val motivationVisualStyle: String = "standard", // "standard" | "noir" | "book_page"
    val customMotivationQuotesRaw: String = "",

    // Rest Schedule (Global OR Per-Weekday Free Hours)
    val restDaysCsv: String = "",
    val freeHoursEnabled: Boolean = false,
    val freeHoursStart: Int = 21,
    val freeHoursEnd: Int = 23,
    val perDayFreeHoursEnabled: Boolean = false,
    val perDayFreeHoursJson: String = "",

    // Weekly Breather ("Передышка" — always usable without password!)
    val weeklyBreathersAllowed: Int = 1,
    val breathersUsedWeekKey: String = "",
    val breathersUsedCount: Int = 0,
    val breatherActiveDayKey: String = "",

    // Configurable Vacation ("Отпуск": customizable required active days & duration!)
    val totalActiveDays: Int = 0,
    val vacationRequiredActiveDays: Int = 30,
    val vacationDurationDays: Int = 7,
    val vacationActiveUntilDayKey: String = "",
    val lastVacationStartDayKey: String = "",

    // Home Screen & Tabs Customization (No password required)
    val showFieldOpsModule: Boolean = true,
    val showArgumentationModule: Boolean = true,
    val showCalibrationModule: Boolean = true,
    val showNotesModule: Boolean = true,
    val showPracticeHubInBar: Boolean = true,
    val fieldMissionsSeeded: Boolean = false,
    val lastCalibrationAuditText: String = "",
    val facesInBottomBar: Boolean = true,
    val toolsInBottomBar: Boolean = false,
    val fieldOpsInBottomBar: Boolean = false,
    val argumentationInBottomBar: Boolean = false,
    val calibrationInBottomBar: Boolean = false,
    val bottomNavOrderCsv: String = "focus,planner,faces,chess,practice,notes,blocker,field_ops,argumentation,calibration",
    val manualProfileRoutingEnabled: Boolean = false,
    val showScreenTimeInCalendar: Boolean = false,
    val screenTimeExtraPkgsCsv: String = "",
    val grayscaleEnabled: Boolean = false,
    val grayscaleStartHour: Int = 21,
    val grayscaleEndHour: Int = 7,
    val grayscaleAppsCsv: String = "",
    val grayscaleAutoRestoreColor: Boolean = true,
    val focusUnlockThresholdMinutes: Int = 37,
    val focusDurationMinutes: Int = 35,
    val focusPomodoroEnabled: Boolean = false,
    val focusPomodoroBreakMinutes: Int = 5,
    val focusSelectedGoalId: Long = -1L,
    val focusAmbientSound: String = "off",
    val focusAmbientVolume: Float = 0.55f,
    val focusFlipPhoneEnabled: Boolean = false,
    val focusBlockNotificationsEnabled: Boolean = false,
    val focusBlockAppsEnabled: Boolean = false,
    val focusBlockedAppsCsv: String = "",
    val focusStrictLockEnabled: Boolean = false,
    val focusZenClockStyle: String = "flip", // "flip" | "minimal"
    val focusAccentColor: String = "black", // "black" | "blue" | "emerald" | "amber" | "violet" | "rose"
    val focusPenaltyMinutesToday: Int = 0,
    val focusPenaltyDateKey: String = "",
    val focusEmergencyCooldownUntilMs: Long = 0L,
    val musicConfigured: Boolean = false,
    val musicProfilePref: String = "auto", // auto | personal | work
    val aiAppConfigured: Boolean = false,
    val aiProfilePref: String = "auto",
    val aiResponseLanguage: String = "auto", // auto | ru | en | de | es | fr
    val ttsEnginePkg: String = "",
    val ttsVoicesJson: String = "",
    val ttsPitch: Float = 1.0f,
    val ttsHighlightSpokenText: Boolean = true,
    val notesSortMode: String = "edited", // edited | created | title
    val showFacesTab: Boolean = true,
    val webTabMode: String = "chess", // "chess" | "browser" | "hidden"
    val lastBrowserUrl: String = "https://en.wikipedia.org",
    val lastBrowserTitle: String = "Web",
    val webAdBlockEnabled: Boolean = true,
    val showMusicCard: Boolean = true,
    val musicProvider: String = "spotify", // spotify, yt_music, apple_music, soundcloud, yandex, vk_music, custom
    val musicCustomPkg: String = "",
    val yandexMusicUrl: String = "",
    val showAiShortcutsSection: Boolean = true,
    val defaultAiApp: String = "gemini", // gemini, chatgpt, deepseek, claude, perplexity, grok, custom
    val customAiPkg: String = "",

    // AI Verifier / BYOK API
    val byokEnabled: Boolean = true,
    val byokBaseUrl: String = "https://generativelanguage.googleapis.com/v1beta",
    val byokApiKey: String = "",
    val byokModel: String = "gemini-2.5-flash",

    // Chess auto-saved slide + Faces counter + Streak
    val lastChessUrl: String = "https://lichess.org/learn",
    val lastChessTitle: String = "Lichess",
    val facesReviewedToday: Int = 0,
    val facesTodayDateKey: String = "",
    val streakDays: Int = 0,
    val lastActiveDateKey: String = "",

    // Multilingual TTS per-language speed rates & Rolling Auto-Backup
    val ttsRatesJson: String = "",
    val autoBackupEnabled: Boolean = true,
    val autoBackupCustomUri: String = "",
    val lastAutoBackupMs: Long = 0L
) {
    val zoneOffset: ZoneOffset
        get() = ZoneOffset.ofHours(utcOffsetHours.coerceIn(-12, 14))

    fun todayDate(): LocalDate = Instant.now().atOffset(zoneOffset).toLocalDate()
    fun nowZoned(): ZonedDateTime = Instant.now().atZone(zoneOffset)

    fun currentWeekKey(): String {
        val d = todayDate()
        val wf = WeekFields.ISO
        return "${d.get(wf.weekBasedYear())}-W${d.get(wf.weekOfWeekBasedYear())}"
    }

    val restDaysSet: Set<Int>
        get() = restDaysCsv.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()

    val shortsPlatformsSet: Set<String>
        get() = shortsPlatformsCsv.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

    val screenTimeExtraPkgsSet: Set<String>
        get() = screenTimeExtraPkgsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val grayscaleAppsSet: Set<String>
        get() = grayscaleAppsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun isGrayscaleScheduleActiveNow(): Boolean {
        if (!grayscaleEnabled || grayscaleAppsSet.isEmpty()) return false
        return com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(
            currentHour = nowZoned().hour,
            startHour = grayscaleStartHour,
            endHour = grayscaleEndHour
        )
    }

    val focusBlockedAppsSet: Set<String>
        get() = focusBlockedAppsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    val bottomNavOrderList: List<String>
        get() {
            val defaults = listOf(
                "focus", "planner", "faces", "chess", "practice",
                "notes", "blocker", "field_ops", "argumentation", "calibration", "tools"
            )
            val parsed = bottomNavOrderCsv.split(',').map { it.trim() }.filter { it in defaults }.distinct()
            return parsed + defaults.filter { it !in parsed }
        }

    fun effectiveFocusUnlockThresholdToday(): Int {
        val base = focusUnlockThresholdMinutes.coerceIn(10, 180)
        val penalty = if (focusPenaltyDateKey == todayDate().toString()) focusPenaltyMinutesToday.coerceAtLeast(0) else 0
        return base + penalty
    }

    fun isEmergencyCooldownActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        focusEmergencyCooldownUntilMs > nowMs

    fun effectiveAiLangCode(): String =
        if (aiResponseLanguage == "auto" || aiResponseLanguage.isBlank()) language else aiResponseLanguage.lowercase()

    fun effectiveAiLocaleTag(): String = when (effectiveAiLangCode()) {
        "ru" -> "ru-RU"
        "de" -> "de-DE"
        "es" -> "es-ES"
        "fr" -> "fr-FR"
        else -> "en-US"
    }

    fun effectiveAiLanguageDirective(): String = when (effectiveAiLangCode()) {
        "ru" -> "ОБЯЗАТЕЛЬНОЕ ПРАВИЛО ЯЗЫКА: Веди весь диалог, разбор и пояснения строго на русском языке."
        "en" -> "MANDATORY LANGUAGE RULE: Conduct all dialogue, analysis, and feedback strictly in English."
        "de" -> "MANDATORY LANGUAGE RULE: Conduct all dialogue, analysis, and feedback strictly in German (Deutsch)."
        "es" -> "MANDATORY LANGUAGE RULE: Conduct all dialogue, analysis, and feedback strictly in Spanish (Español)."
        "fr" -> "MANDATORY LANGUAGE RULE: Conduct all dialogue, analysis, and feedback strictly in French (Français)."
        else -> "MANDATORY LANGUAGE RULE: Conduct all dialogue, analysis, and feedback strictly in English."
    }

    fun perDayScheduleMap(): Map<Int, WeekdaySchedule> = ScheduleJsonCodec.decodeWeekdayMap(perDayFreeHoursJson)

    fun ttsRatesMap(): Map<String, Float> = ScheduleJsonCodec.decodeTtsRates(ttsRatesJson)

    fun ttsVoicesMap(): Map<String, String> = ScheduleJsonCodec.decodeStringMap(ttsVoicesJson)

    val effectiveShortsUsedTodaySec: Int
        get() = if (shortsUsedDayKey == todayDate().toString()) shortsUsedTodaySec else 0

    val breathersUsedThisWeek: Int
        get() = if (breathersUsedWeekKey == currentWeekKey()) breathersUsedCount else 0

    val breathersRemainingThisWeek: Int
        get() = (weeklyBreathersAllowed - breathersUsedThisWeek).coerceAtLeast(0)

    val isBreatherActiveToday: Boolean
        get() = breatherActiveDayKey == todayDate().toString()

    val isVacationActiveToday: Boolean
        get() {
            val until = runCatching { LocalDate.parse(vacationActiveUntilDayKey) }.getOrNull() ?: return false
            return !todayDate().isAfter(until)
        }

    val effectiveVacationRequiredDays: Int
        get() = vacationRequiredActiveDays.coerceIn(7, 180)

    val effectiveVacationDurationDays: Int
        get() = vacationDurationDays.coerceIn(1, 30)

    val canTakeMonthlyVacation: Boolean
        get() {
            val required = effectiveVacationRequiredDays
            if (totalActiveDays < required || isVacationActiveToday) return false
            val last = runCatching { LocalDate.parse(lastVacationStartDayKey) }.getOrNull() ?: return true
            return !todayDate().isBefore(last.plusDays(required.toLong()))
        }

    fun activeExemptionReason(): String? {
        val isRu = language != "en"
        val now = nowZoned()
        val today = now.toLocalDate()
        if (isVacationActiveToday) {
            return if (isRu) "Отпуск до $vacationActiveUntilDayKey" else "Vacation until $vacationActiveUntilDayKey"
        }
        if (isBreatherActiveToday) {
            return if (isRu) "Передышка на сегодня" else "Today's Breather"
        }

        val dayOfWeek = today.dayOfWeek.value // 1=Mon..7=Sun
        if (perDayFreeHoursEnabled) {
            val daySched = perDayScheduleMap()[dayOfWeek]
            if (daySched != null) {
                if (daySched.restAllDay) return if (isRu) "Выходной день" else "Rest Day"
                if (daySched.freeHoursEnabled && isHourInWindow(now.hour, daySched.startHour, daySched.endHour)) {
                    val win = "%02d:00–%02d:59".format(daySched.startHour, daySched.endHour)
                    return if (isRu) "Свободное время ($win)" else "Free hours ($win)"
                }
            }
            if (dayOfWeek in restDaysSet) return if (isRu) "Выходной день" else "Rest Day"
            return null
        }

        if (dayOfWeek in restDaysSet) return if (isRu) "Выходной день" else "Rest Day"
        if (freeHoursEnabled && isHourInWindow(now.hour, freeHoursStart, freeHoursEnd)) {
            val win = "%02d:00–%02d:59".format(freeHoursStart, freeHoursEnd)
            return if (isRu) "Свободное время ($win)" else "Free hours ($win)"
        }
        return null
    }

    private fun isHourInWindow(h: Int, start: Int, end: Int): Boolean {
        return if (start <= end) h in start..end else (h >= start || h <= end)
    }

    fun endOfTodayEpochMs(): Long {
        val tomorrowStart = todayDate().plusDays(1).atStartOfDay().toInstant(zoneOffset)
        return tomorrowStart.toEpochMilli()
    }

    val isStrictFocusActive: Boolean
        get() = strictFocusUntilMs > System.currentTimeMillis()

    val isDailyLimitLiftedToday: Boolean
        get() = dailyLimitLiftedDayKey == todayDate().toString()

    val effectiveFacesToday: Int
        get() = if (facesTodayDateKey == todayDate().toString()) facesReviewedToday else 0

    val isStreakLitToday: Boolean
        get() = lastActiveDateKey == todayDate().toString()
}

class UserPreferencesRepository(private val context: Context) {

    var onSettingsMutated: (() -> Unit)? = null

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_MODE = stringPreferencesKey("font_mode")
        val LAUNCHER_ICON_ALIAS = stringPreferencesKey("launcher_icon_alias")
        val UTC_OFFSET = intPreferencesKey("utc_offset_hours")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val AI_SMART_NOTES = booleanPreferencesKey("ai_smart_notes_enabled")
        val ROUTINE_DEFAULT_CHECKED = booleanPreferencesKey("routine_default_checked")
        val SELECTED_FOCUS_GOAL_ID = longPreferencesKey("selected_focus_goal_id")

        val GATEKEEPER_ENABLED = booleanPreferencesKey("gatekeeper_enabled")
        val AI_UNLOCK_ENABLED = booleanPreferencesKey("ai_unlock_enabled")
        val CLEAR_FROM_RECENTS = booleanPreferencesKey("clear_from_recents_enabled")
        val STRICT_FOCUS_UNTIL = longPreferencesKey("strict_focus_until_ms")
        val UNLOCK_REWARD_MODE = stringPreferencesKey("unlock_reward_mode")
        val TOKEN_MINUTES = intPreferencesKey("default_token_minutes")
        val DAILY_LIMIT = intPreferencesKey("default_daily_limit")
        val GK_DIFFICULTY = intPreferencesKey("gk_difficulty")
        val GK_CHALLENGE_MODE = stringPreferencesKey("gk_challenge_mode")
        val COOLING_BREATH = intPreferencesKey("cooling_breath_seconds")
        val DEEP_PASSES = intPreferencesKey("deep_passes_available")
        val LIMIT_LIFTED_DAY = stringPreferencesKey("daily_limit_lifted_day")

        val BLOCKER_LOCK_ACTIVATED = booleanPreferencesKey("blocker_lock_activated")
        val BLOCKER_MASTER_KEY = stringPreferencesKey("blocker_master_key")
        val PASSWORD_RESET_UNLOCK_AT = longPreferencesKey("password_reset_unlock_at_ms")

        val SHORTS_BLOCKER_ENABLED = booleanPreferencesKey("shorts_blocker_enabled")
        val SHORTS_BLOCK_MODE = stringPreferencesKey("shorts_block_mode")
        val SHORTS_DAILY_MINUTES = intPreferencesKey("shorts_daily_minutes")
        val SHORTS_USED_TODAY_SEC = intPreferencesKey("shorts_used_today_sec")
        val SHORTS_USED_DAY_KEY = stringPreferencesKey("shorts_used_day_key")
        val SHORTS_PLATFORMS_CSV = stringPreferencesKey("shorts_platforms_csv")

        val MOTIVATION_ENABLED = booleanPreferencesKey("motivation_enabled")
        val SHOW_MOTIVATION_ON_FOCUS = booleanPreferencesKey("show_motivation_on_focus")
        val MOTIVATION_SOURCE_MODE = stringPreferencesKey("motivation_source_mode")
        val MOTIVATION_VISUAL_STYLE = stringPreferencesKey("motivation_visual_style")
        val CUSTOM_MOTIVATION_RAW = stringPreferencesKey("custom_motivation_quotes_raw")

        val REST_DAYS_CSV = stringPreferencesKey("rest_days_csv")
        val FREE_HOURS_ENABLED = booleanPreferencesKey("free_hours_enabled")
        val FREE_HOURS_START = intPreferencesKey("free_hours_start")
        val FREE_HOURS_END = intPreferencesKey("free_hours_end")
        val PER_DAY_FREE_ENABLED = booleanPreferencesKey("per_day_free_hours_enabled")
        val PER_DAY_FREE_JSON = stringPreferencesKey("per_day_free_hours_json")

        val WEEKLY_BREATHERS_ALLOWED = intPreferencesKey("weekly_breathers_allowed")
        val BREATHERS_WEEK_KEY = stringPreferencesKey("breathers_week_key")
        val BREATHERS_USED = intPreferencesKey("breathers_used_count")
        val BREATHER_ACTIVE_DAY = stringPreferencesKey("breather_active_day")

        val TOTAL_ACTIVE_DAYS = intPreferencesKey("total_active_days")
        val VACATION_REQUIRED_DAYS = intPreferencesKey("vacation_required_active_days")
        val VACATION_DURATION_DAYS = intPreferencesKey("vacation_duration_days")
        val VACATION_UNTIL_DAY = stringPreferencesKey("vacation_until_day")
        val LAST_VACATION_START = stringPreferencesKey("last_vacation_start")

        val SHOW_FIELD_OPS = booleanPreferencesKey("show_field_ops_module")
        val SHOW_ARGUMENTATION = booleanPreferencesKey("show_argumentation_module")
        val SHOW_CALIBRATION = booleanPreferencesKey("show_calibration_module")
        val SHOW_NOTES_MODULE = booleanPreferencesKey("show_notes_module")
        val SHOW_PRACTICE_HUB_IN_BAR = booleanPreferencesKey("show_practice_hub_in_bar")
        val FIELD_MISSIONS_SEEDED = booleanPreferencesKey("field_missions_seeded")
        val LAST_CALIBRATION_AUDIT = stringPreferencesKey("last_calibration_audit_text")
        val FACES_IN_BOTTOM_BAR = booleanPreferencesKey("faces_in_bottom_bar")
        val TOOLS_IN_BOTTOM_BAR = booleanPreferencesKey("tools_in_bottom_bar")
        val FIELD_OPS_IN_BOTTOM_BAR = booleanPreferencesKey("field_ops_in_bottom_bar")
        val ARGUMENTATION_IN_BOTTOM_BAR = booleanPreferencesKey("argumentation_in_bottom_bar")
        val CALIBRATION_IN_BOTTOM_BAR = booleanPreferencesKey("calibration_in_bottom_bar")
        val BOTTOM_NAV_ORDER_CSV = stringPreferencesKey("bottom_nav_order_csv")
        val MANUAL_PROFILE_ROUTING_ENABLED = booleanPreferencesKey("manual_profile_routing_enabled")
        val SHOW_SCREEN_TIME_IN_CALENDAR = booleanPreferencesKey("show_screen_time_in_calendar")
        val SCREEN_TIME_EXTRA_PKGS_CSV = stringPreferencesKey("screen_time_extra_pkgs_csv")
        val GRAYSCALE_ENABLED = booleanPreferencesKey("grayscale_enabled")
        val GRAYSCALE_START_HOUR = intPreferencesKey("grayscale_start_hour")
        val GRAYSCALE_END_HOUR = intPreferencesKey("grayscale_end_hour")
        val GRAYSCALE_APPS_CSV = stringPreferencesKey("grayscale_apps_csv")
        val GRAYSCALE_AUTO_RESTORE_COLOR = booleanPreferencesKey("grayscale_auto_restore_color")
        val FOCUS_UNLOCK_THRESHOLD_MINUTES = intPreferencesKey("focus_unlock_threshold_minutes")
        val FOCUS_DURATION_MINUTES = intPreferencesKey("focus_duration_minutes")
        val FOCUS_POMODORO_ENABLED = booleanPreferencesKey("focus_pomodoro_enabled")
        val FOCUS_POMODORO_BREAK_MINUTES = intPreferencesKey("focus_pomodoro_break_minutes")
        val FOCUS_SELECTED_GOAL_ID_V2 = longPreferencesKey("focus_selected_goal_id_v2")
        val FOCUS_AMBIENT_SOUND = stringPreferencesKey("focus_ambient_sound")
        val FOCUS_AMBIENT_VOLUME = floatPreferencesKey("focus_ambient_volume")
        val FOCUS_FLIP_PHONE_ENABLED = booleanPreferencesKey("focus_flip_phone_enabled")
        val FOCUS_BLOCK_NOTIFICATIONS_ENABLED = booleanPreferencesKey("focus_block_notifications_enabled")
        val FOCUS_BLOCK_APPS_ENABLED = booleanPreferencesKey("focus_block_apps_enabled")
        val FOCUS_BLOCKED_APPS_CSV = stringPreferencesKey("focus_blocked_apps_csv")
        val FOCUS_STRICT_LOCK_ENABLED = booleanPreferencesKey("focus_strict_lock_enabled")
        val FOCUS_ZEN_CLOCK_STYLE = stringPreferencesKey("focus_zen_clock_style")
        val FOCUS_ACCENT_COLOR = stringPreferencesKey("focus_accent_color")
        val FOCUS_PENALTY_MINUTES_TODAY = intPreferencesKey("focus_penalty_minutes_today")
        val FOCUS_PENALTY_DATE_KEY = stringPreferencesKey("focus_penalty_date_key")
        val FOCUS_EMERGENCY_COOLDOWN_UNTIL_MS = longPreferencesKey("focus_emergency_cooldown_until_ms")
        val MUSIC_CONFIGURED = booleanPreferencesKey("music_configured")
        val MUSIC_PROFILE_PREF = stringPreferencesKey("music_profile_pref")
        val AI_APP_CONFIGURED = booleanPreferencesKey("ai_app_configured")
        val AI_PROFILE_PREF = stringPreferencesKey("ai_profile_pref")
        val AI_RESPONSE_LANGUAGE = stringPreferencesKey("ai_response_language")
        val TTS_ENGINE_PKG = stringPreferencesKey("tts_engine_pkg")
        val TTS_VOICES_JSON = stringPreferencesKey("tts_voices_json")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_HIGHLIGHT_SPOKEN_TEXT = booleanPreferencesKey("tts_highlight_spoken_text")
        val NOTES_SORT_MODE = stringPreferencesKey("notes_sort_mode")
        val SHOW_FACES_TAB = booleanPreferencesKey("show_faces_tab")
        val WEB_TAB_MODE = stringPreferencesKey("web_tab_mode")
        val LAST_BROWSER_URL = stringPreferencesKey("last_browser_url")
        val LAST_BROWSER_TITLE = stringPreferencesKey("last_browser_title")
        val WEB_ADBLOCK_ENABLED = booleanPreferencesKey("web_adblock_enabled")

        val SHOW_MUSIC_CARD = booleanPreferencesKey("show_music_card")
        val MUSIC_PROVIDER = stringPreferencesKey("music_provider")
        val MUSIC_CUSTOM_PKG = stringPreferencesKey("music_custom_pkg")
        val YANDEX_MUSIC_URL = stringPreferencesKey("yandex_music_url")
        val SHOW_AI_SHORTCUTS = booleanPreferencesKey("show_ai_shortcuts_section")
        val DEFAULT_AI_APP = stringPreferencesKey("default_ai_app")
        val CUSTOM_AI_PKG = stringPreferencesKey("custom_ai_pkg")

        val BYOK_ENABLED = booleanPreferencesKey("byok_enabled")
        val BYOK_BASE_URL = stringPreferencesKey("byok_base_url")
        val BYOK_API_KEY = stringPreferencesKey("byok_api_key")
        val BYOK_MODEL = stringPreferencesKey("byok_model")

        val LAST_CHESS_URL = stringPreferencesKey("last_chess_url")
        val LAST_CHESS_TITLE = stringPreferencesKey("last_chess_title")
        val FACES_TODAY = intPreferencesKey("faces_reviewed_today")
        val FACES_DAY_KEY = stringPreferencesKey("faces_today_day_key")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_ACTIVE_DAY = stringPreferencesKey("last_active_day_key")

        val TTS_RATES_JSON = stringPreferencesKey("tts_rates_json")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_CUSTOM_URI = stringPreferencesKey("auto_backup_custom_uri")
        val LAST_AUTO_BACKUP_MS = longPreferencesKey("last_auto_backup_ms")
    }

    val settingsFlow: Flow<UserSettings> = context.noesisDataStore.data.map { p ->
        UserSettings(
            language = p[Keys.LANGUAGE] ?: "en",
            themeMode = p[Keys.THEME_MODE] ?: "auto",
            fontMode = p[Keys.FONT_MODE] ?: "modern",
            launcherIconAlias = p[Keys.LAUNCHER_ICON_ALIAS] ?: "default",
            utcOffsetHours = p[Keys.UTC_OFFSET] ?: defaultDeviceUtcOffsetHours(),
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            aiSmartNotesEnabled = p[Keys.AI_SMART_NOTES] ?: true,
            routineDefaultChecked = p[Keys.ROUTINE_DEFAULT_CHECKED] ?: false,
            selectedFocusGoalId = p[Keys.SELECTED_FOCUS_GOAL_ID] ?: 0L,

            gatekeeperEnabled = p[Keys.GATEKEEPER_ENABLED] ?: false,
            aiUnlockEnabled = p[Keys.AI_UNLOCK_ENABLED] ?: true,
            clearFromRecentsEnabled = p[Keys.CLEAR_FROM_RECENTS] ?: true,
            strictFocusUntilMs = p[Keys.STRICT_FOCUS_UNTIL] ?: 0L,
            unlockRewardMode = p[Keys.UNLOCK_REWARD_MODE] ?: "until_end_of_day",
            defaultTokenMinutes = p[Keys.TOKEN_MINUTES] ?: 30,
            defaultDailyLimit = p[Keys.DAILY_LIMIT] ?: 4,
            gatekeeperDifficulty = p[Keys.GK_DIFFICULTY] ?: 1,
            gatekeeperChallengeMode = p[Keys.GK_CHALLENGE_MODE] ?: "ai_judge",
            coolingBreathSeconds = p[Keys.COOLING_BREATH] ?: 5,
            deepPassesAvailable = p[Keys.DEEP_PASSES] ?: 0,
            dailyLimitLiftedDayKey = p[Keys.LIMIT_LIFTED_DAY] ?: "",

            blockerLockActivated = p[Keys.BLOCKER_LOCK_ACTIVATED] ?: false,
            blockerMasterKey = p[Keys.BLOCKER_MASTER_KEY] ?: "NOESIS-GITHUB-FOCUS",
            passwordResetUnlockAtMs = p[Keys.PASSWORD_RESET_UNLOCK_AT] ?: 0L,

            shortsBlockerEnabled = p[Keys.SHORTS_BLOCKER_ENABLED] ?: false,
            shortsBlockMode = p[Keys.SHORTS_BLOCK_MODE] ?: "always",
            shortsDailyMinutes = p[Keys.SHORTS_DAILY_MINUTES] ?: 10,
            shortsUsedTodaySec = p[Keys.SHORTS_USED_TODAY_SEC] ?: 0,
            shortsUsedDayKey = p[Keys.SHORTS_USED_DAY_KEY] ?: "",
            shortsPlatformsCsv = p[Keys.SHORTS_PLATFORMS_CSV] ?: "youtube,instagram,tiktok",

            motivationEnabled = p[Keys.MOTIVATION_ENABLED] ?: true,
            showMotivationOnFocus = p[Keys.SHOW_MOTIVATION_ON_FOCUS] ?: true,
            motivationSourceMode = p[Keys.MOTIVATION_SOURCE_MODE] ?: "builtin",
            motivationVisualStyle = p[Keys.MOTIVATION_VISUAL_STYLE] ?: "standard",
            customMotivationQuotesRaw = p[Keys.CUSTOM_MOTIVATION_RAW] ?: "",

            restDaysCsv = p[Keys.REST_DAYS_CSV] ?: "",
            freeHoursEnabled = p[Keys.FREE_HOURS_ENABLED] ?: false,
            freeHoursStart = p[Keys.FREE_HOURS_START] ?: 21,
            freeHoursEnd = p[Keys.FREE_HOURS_END] ?: 23,
            perDayFreeHoursEnabled = p[Keys.PER_DAY_FREE_ENABLED] ?: false,
            perDayFreeHoursJson = p[Keys.PER_DAY_FREE_JSON] ?: "",

            weeklyBreathersAllowed = p[Keys.WEEKLY_BREATHERS_ALLOWED] ?: 1,
            breathersUsedWeekKey = p[Keys.BREATHERS_WEEK_KEY] ?: "",
            breathersUsedCount = p[Keys.BREATHERS_USED] ?: 0,
            breatherActiveDayKey = p[Keys.BREATHER_ACTIVE_DAY] ?: "",

            totalActiveDays = p[Keys.TOTAL_ACTIVE_DAYS] ?: 0,
            vacationRequiredActiveDays = p[Keys.VACATION_REQUIRED_DAYS] ?: 30,
            vacationDurationDays = p[Keys.VACATION_DURATION_DAYS] ?: 7,
            vacationActiveUntilDayKey = p[Keys.VACATION_UNTIL_DAY] ?: "",
            lastVacationStartDayKey = p[Keys.LAST_VACATION_START] ?: "",

            showFieldOpsModule = p[Keys.SHOW_FIELD_OPS] ?: true,
            showArgumentationModule = p[Keys.SHOW_ARGUMENTATION] ?: true,
            showCalibrationModule = p[Keys.SHOW_CALIBRATION] ?: true,
            showNotesModule = p[Keys.SHOW_NOTES_MODULE] ?: true,
            showPracticeHubInBar = p[Keys.SHOW_PRACTICE_HUB_IN_BAR] ?: true,
            fieldMissionsSeeded = p[Keys.FIELD_MISSIONS_SEEDED] ?: false,
            lastCalibrationAuditText = p[Keys.LAST_CALIBRATION_AUDIT] ?: "",
            facesInBottomBar = p[Keys.FACES_IN_BOTTOM_BAR] ?: true,
            toolsInBottomBar = p[Keys.TOOLS_IN_BOTTOM_BAR] ?: false,
            fieldOpsInBottomBar = p[Keys.FIELD_OPS_IN_BOTTOM_BAR] ?: false,
            argumentationInBottomBar = p[Keys.ARGUMENTATION_IN_BOTTOM_BAR] ?: false,
            calibrationInBottomBar = p[Keys.CALIBRATION_IN_BOTTOM_BAR] ?: false,
            bottomNavOrderCsv = p[Keys.BOTTOM_NAV_ORDER_CSV]
                ?: "focus,planner,faces,chess,practice,notes,blocker,field_ops,argumentation,calibration",
            manualProfileRoutingEnabled = p[Keys.MANUAL_PROFILE_ROUTING_ENABLED] ?: false,
            showScreenTimeInCalendar = p[Keys.SHOW_SCREEN_TIME_IN_CALENDAR] ?: false,
            screenTimeExtraPkgsCsv = p[Keys.SCREEN_TIME_EXTRA_PKGS_CSV] ?: "",
            grayscaleEnabled = p[Keys.GRAYSCALE_ENABLED] ?: false,
            grayscaleStartHour = p[Keys.GRAYSCALE_START_HOUR] ?: 21,
            grayscaleEndHour = p[Keys.GRAYSCALE_END_HOUR] ?: 7,
            grayscaleAppsCsv = p[Keys.GRAYSCALE_APPS_CSV] ?: "",
            grayscaleAutoRestoreColor = p[Keys.GRAYSCALE_AUTO_RESTORE_COLOR] ?: true,
            focusUnlockThresholdMinutes = p[Keys.FOCUS_UNLOCK_THRESHOLD_MINUTES] ?: 37,
            focusDurationMinutes = p[Keys.FOCUS_DURATION_MINUTES] ?: 35,
            focusPomodoroEnabled = p[Keys.FOCUS_POMODORO_ENABLED] ?: false,
            focusPomodoroBreakMinutes = p[Keys.FOCUS_POMODORO_BREAK_MINUTES] ?: 5,
            focusSelectedGoalId = p[Keys.FOCUS_SELECTED_GOAL_ID_V2] ?: -1L,
            focusAmbientSound = p[Keys.FOCUS_AMBIENT_SOUND] ?: "off",
            focusAmbientVolume = p[Keys.FOCUS_AMBIENT_VOLUME] ?: 0.55f,
            focusFlipPhoneEnabled = p[Keys.FOCUS_FLIP_PHONE_ENABLED] ?: false,
            focusBlockNotificationsEnabled = p[Keys.FOCUS_BLOCK_NOTIFICATIONS_ENABLED] ?: false,
            focusBlockAppsEnabled = p[Keys.FOCUS_BLOCK_APPS_ENABLED] ?: false,
            focusBlockedAppsCsv = p[Keys.FOCUS_BLOCKED_APPS_CSV] ?: "",
            focusStrictLockEnabled = p[Keys.FOCUS_STRICT_LOCK_ENABLED] ?: false,
            focusZenClockStyle = p[Keys.FOCUS_ZEN_CLOCK_STYLE] ?: "flip",
            focusAccentColor = p[Keys.FOCUS_ACCENT_COLOR] ?: "black",
            focusPenaltyMinutesToday = p[Keys.FOCUS_PENALTY_MINUTES_TODAY] ?: 0,
            focusPenaltyDateKey = p[Keys.FOCUS_PENALTY_DATE_KEY] ?: "",
            focusEmergencyCooldownUntilMs = p[Keys.FOCUS_EMERGENCY_COOLDOWN_UNTIL_MS] ?: 0L,
            musicConfigured = p[Keys.MUSIC_CONFIGURED]
                ?: (p[Keys.MUSIC_PROVIDER] != null || !p[Keys.YANDEX_MUSIC_URL].isNullOrBlank()),
            musicProfilePref = p[Keys.MUSIC_PROFILE_PREF] ?: "auto",
            aiAppConfigured = p[Keys.AI_APP_CONFIGURED] ?: (p[Keys.DEFAULT_AI_APP] != null),
            aiProfilePref = p[Keys.AI_PROFILE_PREF] ?: "auto",
            aiResponseLanguage = p[Keys.AI_RESPONSE_LANGUAGE] ?: "auto",
            ttsEnginePkg = p[Keys.TTS_ENGINE_PKG] ?: "",
            ttsVoicesJson = p[Keys.TTS_VOICES_JSON] ?: "",
            ttsPitch = p[Keys.TTS_PITCH] ?: 1.0f,
            ttsHighlightSpokenText = p[Keys.TTS_HIGHLIGHT_SPOKEN_TEXT] ?: true,
            notesSortMode = p[Keys.NOTES_SORT_MODE] ?: "edited",
            showFacesTab = p[Keys.SHOW_FACES_TAB] ?: true,
            webTabMode = p[Keys.WEB_TAB_MODE] ?: "chess",
            lastBrowserUrl = p[Keys.LAST_BROWSER_URL] ?: "https://en.wikipedia.org",
            lastBrowserTitle = p[Keys.LAST_BROWSER_TITLE] ?: "Web",
            webAdBlockEnabled = p[Keys.WEB_ADBLOCK_ENABLED] ?: true,
            showMusicCard = p[Keys.SHOW_MUSIC_CARD] ?: true,
            musicProvider = p[Keys.MUSIC_PROVIDER] ?: "spotify",
            musicCustomPkg = p[Keys.MUSIC_CUSTOM_PKG] ?: "",
            yandexMusicUrl = p[Keys.YANDEX_MUSIC_URL] ?: "",
            showAiShortcutsSection = p[Keys.SHOW_AI_SHORTCUTS] ?: true,
            defaultAiApp = p[Keys.DEFAULT_AI_APP] ?: "gemini",
            customAiPkg = p[Keys.CUSTOM_AI_PKG] ?: "",

            byokEnabled = p[Keys.BYOK_ENABLED] ?: true,
            byokBaseUrl = p[Keys.BYOK_BASE_URL] ?: "https://generativelanguage.googleapis.com/v1beta",
            byokApiKey = p[Keys.BYOK_API_KEY] ?: "",
            byokModel = p[Keys.BYOK_MODEL] ?: "gemini-2.5-flash",

            lastChessUrl = p[Keys.LAST_CHESS_URL] ?: "https://lichess.org/learn",
            lastChessTitle = p[Keys.LAST_CHESS_TITLE] ?: "Lichess",
            facesReviewedToday = p[Keys.FACES_TODAY] ?: 0,
            facesTodayDateKey = p[Keys.FACES_DAY_KEY] ?: "",
            streakDays = p[Keys.STREAK_DAYS] ?: 0,
            lastActiveDateKey = p[Keys.LAST_ACTIVE_DAY] ?: "",

            ttsRatesJson = p[Keys.TTS_RATES_JSON] ?: "",
            autoBackupEnabled = p[Keys.AUTO_BACKUP_ENABLED] ?: true,
            autoBackupCustomUri = p[Keys.AUTO_BACKUP_CUSTOM_URI] ?: "",
            lastAutoBackupMs = p[Keys.LAST_AUTO_BACKUP_MS] ?: 0L
        )
    }

    private suspend fun editAndNotify(notifyBackup: Boolean = true, block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.noesisDataStore.edit(block)
        if (notifyBackup) onSettingsMutated?.invoke()
    }

    suspend fun setLanguage(lang: String) = editAndNotify { it[Keys.LANGUAGE] = if (lang == "en") "en" else "ru" }
    suspend fun setThemeMode(mode: String) = editAndNotify { it[Keys.THEME_MODE] = mode }
    suspend fun setFontMode(mode: String) = editAndNotify { it[Keys.FONT_MODE] = mode }
    suspend fun setLauncherIconAlias(alias: String) = editAndNotify { it[Keys.LAUNCHER_ICON_ALIAS] = alias }
    suspend fun setUtcOffsetHours(hours: Int) = editAndNotify { it[Keys.UTC_OFFSET] = hours.coerceIn(-12, 14) }
    suspend fun setHapticsEnabled(enabled: Boolean) = editAndNotify { it[Keys.HAPTICS] = enabled }
    suspend fun setReducedMotion(enabled: Boolean) = editAndNotify { it[Keys.REDUCED_MOTION] = enabled }
    suspend fun setAiSmartNotesEnabled(enabled: Boolean) = editAndNotify { it[Keys.AI_SMART_NOTES] = enabled }
    suspend fun setRoutineDefaultChecked(enabled: Boolean) = editAndNotify { it[Keys.ROUTINE_DEFAULT_CHECKED] = enabled }
    suspend fun setSelectedFocusGoalId(id: Long) = editAndNotify { it[Keys.SELECTED_FOCUS_GOAL_ID] = id }

    suspend fun setGatekeeperEnabled(enabled: Boolean) = editAndNotify { it[Keys.GATEKEEPER_ENABLED] = enabled }
    suspend fun setAiUnlockEnabled(enabled: Boolean) = editAndNotify { it[Keys.AI_UNLOCK_ENABLED] = enabled }
    suspend fun setClearFromRecentsEnabled(enabled: Boolean) = editAndNotify { it[Keys.CLEAR_FROM_RECENTS] = enabled }
    suspend fun setStrictFocusUntil(epochMs: Long) = editAndNotify { it[Keys.STRICT_FOCUS_UNTIL] = epochMs }

    suspend fun setBlockerLockActivated(active: Boolean) = editAndNotify { it[Keys.BLOCKER_LOCK_ACTIVATED] = active }
    suspend fun setBlockerMasterKey(key: String) = editAndNotify {
        it[Keys.BLOCKER_MASTER_KEY] = key.trim().ifBlank { "NOESIS-GITHUB-FOCUS" }
        it[Keys.PASSWORD_RESET_UNLOCK_AT] = 0L
    }
    suspend fun setPasswordResetUnlockAt(epochMs: Long) = editAndNotify { it[Keys.PASSWORD_RESET_UNLOCK_AT] = epochMs }

    suspend fun setShortsConfig(
        enabled: Boolean,
        mode: String,
        dailyMinutes: Int,
        platforms: Set<String>
    ) = editAndNotify {
        it[Keys.SHORTS_BLOCKER_ENABLED] = enabled
        it[Keys.SHORTS_BLOCK_MODE] = mode
        it[Keys.SHORTS_DAILY_MINUTES] = dailyMinutes.coerceIn(1, 180)
        it[Keys.SHORTS_PLATFORMS_CSV] = platforms.sorted().joinToString(",")
    }

    suspend fun addShortsUsedSeconds(todayKey: String, deltaSec: Int) = editAndNotify(notifyBackup = false) {
        val prevDay = it[Keys.SHORTS_USED_DAY_KEY] ?: ""
        val cur = if (prevDay == todayKey) (it[Keys.SHORTS_USED_TODAY_SEC] ?: 0) else 0
        it[Keys.SHORTS_USED_DAY_KEY] = todayKey
        it[Keys.SHORTS_USED_TODAY_SEC] = (cur + deltaSec).coerceAtLeast(0)
    }

    suspend fun setMotivationConfig(enabled: Boolean, sourceMode: String, customRaw: String) = editAndNotify {
        it[Keys.MOTIVATION_ENABLED] = enabled
        it[Keys.MOTIVATION_SOURCE_MODE] = sourceMode
        it[Keys.CUSTOM_MOTIVATION_RAW] = customRaw
    }

    suspend fun setShowFacesTab(show: Boolean) = editAndNotify { it[Keys.SHOW_FACES_TAB] = show }
    suspend fun setWebTabMode(mode: String) = editAndNotify { it[Keys.WEB_TAB_MODE] = mode }
    suspend fun setWebAdBlockEnabled(enabled: Boolean) = editAndNotify { it[Keys.WEB_ADBLOCK_ENABLED] = enabled }
    suspend fun saveLastBrowserPosition(url: String, title: String) {
        if (url.isBlank() || url.startsWith("about:")) return
        editAndNotify(notifyBackup = false) {
            it[Keys.LAST_BROWSER_URL] = url
            if (title.isNotBlank()) it[Keys.LAST_BROWSER_TITLE] = title.take(64)
        }
    }

    suspend fun setMusicConfig(show: Boolean, provider: String, customPkg: String, playlistUrl: String) = editAndNotify {
        it[Keys.SHOW_MUSIC_CARD] = show
        it[Keys.MUSIC_PROVIDER] = provider
        it[Keys.MUSIC_CUSTOM_PKG] = customPkg.trim()
        it[Keys.YANDEX_MUSIC_URL] = playlistUrl.trim()
    }
    suspend fun setYandexMusicUrl(url: String) = editAndNotify { it[Keys.YANDEX_MUSIC_URL] = url.trim() }

    suspend fun setAiAppConfig(showSection: Boolean, provider: String, customPkg: String) = editAndNotify {
        it[Keys.SHOW_AI_SHORTCUTS] = showSection
        it[Keys.DEFAULT_AI_APP] = provider
        it[Keys.CUSTOM_AI_PKG] = customPkg.trim()
    }

    suspend fun setTtsRate(langCode: String, rate: Float) = editAndNotify {
        val current = ScheduleJsonCodec.decodeTtsRates(it[Keys.TTS_RATES_JSON] ?: "").toMutableMap()
        current[langCode.lowercase()] = rate.coerceIn(0.5f, 2.2f)
        it[Keys.TTS_RATES_JSON] = ScheduleJsonCodec.encodeTtsRates(current)
    }

    suspend fun setAutoBackupConfig(enabled: Boolean, customUri: String? = null) = editAndNotify(notifyBackup = false) {
        it[Keys.AUTO_BACKUP_ENABLED] = enabled
        if (customUri != null) it[Keys.AUTO_BACKUP_CUSTOM_URI] = customUri
    }

    suspend fun touchLastAutoBackup(epochMs: Long) = editAndNotify(notifyBackup = false) {
        it[Keys.LAST_AUTO_BACKUP_MS] = epochMs
    }

    suspend fun setUnlockReward(mode: String, minutes: Int) = editAndNotify {
        it[Keys.UNLOCK_REWARD_MODE] = mode
        it[Keys.TOKEN_MINUTES] = minutes.coerceIn(5, 720)
    }

    suspend fun setRestSchedule(restDays: Set<Int>, freeHoursEnabled: Boolean, startHour: Int, endHour: Int) = editAndNotify {
        it[Keys.REST_DAYS_CSV] = restDays.sorted().joinToString(",")
        it[Keys.FREE_HOURS_ENABLED] = freeHoursEnabled
        it[Keys.FREE_HOURS_START] = startHour.coerceIn(0, 23)
        it[Keys.FREE_HOURS_END] = endHour.coerceIn(0, 23)
    }

    suspend fun setPerDayFreeSchedule(enabled: Boolean, scheduleMap: Map<Int, WeekdaySchedule>) = editAndNotify {
        it[Keys.PER_DAY_FREE_ENABLED] = enabled
        it[Keys.PER_DAY_FREE_JSON] = ScheduleJsonCodec.encodeWeekdayMap(scheduleMap)
    }

    suspend fun setVacationPolicy(requiredActiveDays: Int, durationDays: Int) = editAndNotify {
        it[Keys.VACATION_REQUIRED_DAYS] = requiredActiveDays.coerceIn(7, 180)
        it[Keys.VACATION_DURATION_DAYS] = durationDays.coerceIn(1, 30)
    }

    suspend fun setWeeklyBreathersAllowed(count: Int) = editAndNotify {
        it[Keys.WEEKLY_BREATHERS_ALLOWED] = count.coerceIn(0, 7)
    }

    suspend fun activateBreatherForToday(settings: UserSettings): Boolean {
        if (settings.isBreatherActiveToday || settings.breathersRemainingThisWeek <= 0) return false
        val weekKey = settings.currentWeekKey()
        val todayKey = settings.todayDate().toString()
        editAndNotify {
            val prevWeek = it[Keys.BREATHERS_WEEK_KEY] ?: ""
            val used = if (prevWeek == weekKey) (it[Keys.BREATHERS_USED] ?: 0) else 0
            it[Keys.BREATHERS_WEEK_KEY] = weekKey
            it[Keys.BREATHERS_USED] = used + 1
            it[Keys.BREATHER_ACTIVE_DAY] = todayKey
        }
        return true
    }

    suspend fun activateMonthlyVacation(settings: UserSettings): Boolean {
        if (!settings.canTakeMonthlyVacation) return false
        val today = settings.todayDate()
        val days = settings.effectiveVacationDurationDays
        editAndNotify {
            it[Keys.LAST_VACATION_START] = today.toString()
            it[Keys.VACATION_UNTIL_DAY] = today.plusDays((days - 1).coerceAtLeast(0).toLong()).toString()
        }
        return true
    }

    suspend fun cancelActiveVacation() = editAndNotify { it[Keys.VACATION_UNTIL_DAY] = "" }

    suspend fun saveLastChessPosition(url: String, title: String) {
        if (url.isBlank() || url.startsWith("about:")) return
        editAndNotify(notifyBackup = false) {
            it[Keys.LAST_CHESS_URL] = url
            if (title.isNotBlank()) it[Keys.LAST_CHESS_TITLE] = title.take(64)
        }
    }

    suspend fun incrementFacesToday(todayKey: String) = editAndNotify(notifyBackup = false) {
        val prevKey = it[Keys.FACES_DAY_KEY] ?: ""
        val cur = if (prevKey == todayKey) (it[Keys.FACES_TODAY] ?: 0) else 0
        it[Keys.FACES_DAY_KEY] = todayKey
        it[Keys.FACES_TODAY] = cur + 1
    }

    suspend fun touchDisciplineStreak(today: LocalDate) {
        val todayStr = today.toString()
        val yesterdayStr = today.minusDays(1).toString()
        editAndNotify {
            val last = it[Keys.LAST_ACTIVE_DAY] ?: ""
            val currentStreak = it[Keys.STREAK_DAYS] ?: 0
            val totalDays = it[Keys.TOTAL_ACTIVE_DAYS] ?: 0
            when (last) {
                todayStr -> Unit
                yesterdayStr -> {
                    it[Keys.STREAK_DAYS] = currentStreak + 1
                    it[Keys.TOTAL_ACTIVE_DAYS] = totalDays + 1
                    it[Keys.LAST_ACTIVE_DAY] = todayStr
                }
                else -> {
                    it[Keys.STREAK_DAYS] = 1
                    it[Keys.TOTAL_ACTIVE_DAYS] = totalDays + 1
                    it[Keys.LAST_ACTIVE_DAY] = todayStr
                }
            }
        }
    }

    suspend fun addDeepPass(delta: Int = 1) = editAndNotify {
        it[Keys.DEEP_PASSES] = ((it[Keys.DEEP_PASSES] ?: 0) + delta).coerceAtLeast(0)
    }

    suspend fun consumeDeepPassForLimitLift(todayKey: String): Boolean {
        var success = false
        editAndNotify {
            val cur = it[Keys.DEEP_PASSES] ?: 0
            if (cur > 0) {
                it[Keys.DEEP_PASSES] = cur - 1
                it[Keys.LIMIT_LIFTED_DAY] = todayKey
                success = true
            }
        }
        return success
    }

    suspend fun consumeDeepPass(): Boolean {
        var success = false
        editAndNotify {
            val cur = it[Keys.DEEP_PASSES] ?: 0
            if (cur > 0) { it[Keys.DEEP_PASSES] = cur - 1; success = true }
        }
        return success
    }

    suspend fun updateGatekeeperRules(
        tokenMinutes: Int,
        dailyLimit: Int,
        difficulty: Int,
        challengeMode: String,
        coolingBreathSec: Int
    ) = editAndNotify {
        it[Keys.TOKEN_MINUTES] = tokenMinutes.coerceIn(5, 720)
        it[Keys.DAILY_LIMIT] = dailyLimit.coerceIn(1, 20)
        it[Keys.GK_DIFFICULTY] = difficulty.coerceIn(0, 2)
        it[Keys.GK_CHALLENGE_MODE] = challengeMode
        it[Keys.COOLING_BREATH] = coolingBreathSec.coerceIn(0, 15)
    }

    suspend fun updateByokConfig(enabled: Boolean, baseUrl: String, apiKey: String, model: String) = editAndNotify {
        it[Keys.BYOK_ENABLED] = enabled
        it[Keys.BYOK_BASE_URL] = baseUrl.trim().ifBlank { "https://generativelanguage.googleapis.com/v1beta" }
        it[Keys.BYOK_API_KEY] = apiKey.trim()
        it[Keys.BYOK_MODEL] = model.trim().ifBlank { "gemini-2.5-flash" }
    }

    suspend fun setShowFieldOpsModule(show: Boolean) = editAndNotify { it[Keys.SHOW_FIELD_OPS] = show }
    suspend fun setShowArgumentationModule(show: Boolean) = editAndNotify { it[Keys.SHOW_ARGUMENTATION] = show }
    suspend fun setShowCalibrationModule(show: Boolean) = editAndNotify { it[Keys.SHOW_CALIBRATION] = show }
    suspend fun setShowNotesModule(show: Boolean) = editAndNotify { it[Keys.SHOW_NOTES_MODULE] = show }
    suspend fun setShowPracticeHubInBar(show: Boolean) = editAndNotify { it[Keys.SHOW_PRACTICE_HUB_IN_BAR] = show }
    suspend fun setFieldMissionsSeeded(seeded: Boolean) = editAndNotify(notifyBackup = false) { it[Keys.FIELD_MISSIONS_SEEDED] = seeded }
    suspend fun setLastCalibrationAuditText(text: String) = editAndNotify { it[Keys.LAST_CALIBRATION_AUDIT] = text.trim() }
    suspend fun setFacesInBottomBar(enabled: Boolean) = editAndNotify { it[Keys.FACES_IN_BOTTOM_BAR] = enabled }
    suspend fun setToolsInBottomBar(enabled: Boolean) = editAndNotify { it[Keys.TOOLS_IN_BOTTOM_BAR] = enabled }
    suspend fun setFieldOpsInBottomBar(enabled: Boolean) = editAndNotify { it[Keys.FIELD_OPS_IN_BOTTOM_BAR] = enabled }
    suspend fun setArgumentationInBottomBar(enabled: Boolean) = editAndNotify { it[Keys.ARGUMENTATION_IN_BOTTOM_BAR] = enabled }
    suspend fun setCalibrationInBottomBar(enabled: Boolean) = editAndNotify { it[Keys.CALIBRATION_IN_BOTTOM_BAR] = enabled }
    suspend fun setBottomNavOrder(order: List<String>) = editAndNotify {
        it[Keys.BOTTOM_NAV_ORDER_CSV] = order.map { s -> s.trim() }.filter { s -> s.isNotEmpty() }.distinct().joinToString(",")
    }
    suspend fun setShowMotivationOnFocus(show: Boolean) = editAndNotify {
        it[Keys.SHOW_MOTIVATION_ON_FOCUS] = show
    }
    suspend fun setFocusAccentColor(colorKey: String) = editAndNotify {
        it[Keys.FOCUS_ACCENT_COLOR] = colorKey.trim().lowercase().ifBlank { "black" }
    }
    suspend fun setMotivationVisualStyle(style: String) = editAndNotify { it[Keys.MOTIVATION_VISUAL_STYLE] = style }
    suspend fun setAiResponseLanguage(lang: String) = editAndNotify { it[Keys.AI_RESPONSE_LANGUAGE] = lang.trim().lowercase().ifBlank { "auto" } }
    suspend fun setShowScreenTimeInCalendar(show: Boolean) = editAndNotify {
        it[Keys.SHOW_SCREEN_TIME_IN_CALENDAR] = show
    }
    suspend fun setScreenTimeExtraPkgs(pkgs: Set<String>) = editAndNotify {
        it[Keys.SCREEN_TIME_EXTRA_PKGS_CSV] = pkgs.map { p -> p.trim() }.filter { p -> p.isNotEmpty() }.sorted().joinToString(",")
    }
    suspend fun setGrayscaleEnabled(enabled: Boolean) = editAndNotify {
        it[Keys.GRAYSCALE_ENABLED] = enabled
    }
    suspend fun setGrayscaleWindow(startHour: Int, endHour: Int) = editAndNotify {
        it[Keys.GRAYSCALE_START_HOUR] = startHour.coerceIn(0, 23)
        it[Keys.GRAYSCALE_END_HOUR] = endHour.coerceIn(0, 23)
    }
    suspend fun setGrayscaleApps(pkgs: Set<String>) = editAndNotify {
        it[Keys.GRAYSCALE_APPS_CSV] = pkgs.map { p -> p.trim() }.filter { p -> p.isNotEmpty() }.sorted().joinToString(",")
    }
    suspend fun setGrayscaleAutoRestoreColor(enabled: Boolean) = editAndNotify {
        it[Keys.GRAYSCALE_AUTO_RESTORE_COLOR] = enabled
    }
    suspend fun setFocusUnlockThresholdMinutes(minutes: Int) = editAndNotify {
        it[Keys.FOCUS_UNLOCK_THRESHOLD_MINUTES] = minutes.coerceIn(10, 180)
    }
    suspend fun setFocusDurationMinutes(minutes: Int) = editAndNotify {
        it[Keys.FOCUS_DURATION_MINUTES] = minutes.coerceIn(5, 180)
    }
    suspend fun setFocusPomodoroConfig(enabled: Boolean, breakMinutes: Int) = editAndNotify {
        it[Keys.FOCUS_POMODORO_ENABLED] = enabled
        it[Keys.FOCUS_POMODORO_BREAK_MINUTES] = breakMinutes.coerceIn(1, 30)
    }
    suspend fun setFocusTargetGoalId(goalId: Long) = editAndNotify {
        it[Keys.FOCUS_SELECTED_GOAL_ID_V2] = goalId
    }
    suspend fun setFocusAmbientConfig(soundId: String, volume: Float) = editAndNotify {
        it[Keys.FOCUS_AMBIENT_SOUND] = soundId.ifBlank { "off" }
        it[Keys.FOCUS_AMBIENT_VOLUME] = volume.coerceIn(0f, 1f)
    }
    suspend fun setFocusProtectionModes(
        flipPhone: Boolean? = null,
        blockNotifications: Boolean? = null,
        blockApps: Boolean? = null,
        strictLock: Boolean? = null
    ) = editAndNotify {
        // Strict Lock (fullscreen overlay) and Flip Phone (face-down) are mutually exclusive
        val enablingStrict = strictLock == true
        val enablingFlip = flipPhone == true
        flipPhone?.let { v -> it[Keys.FOCUS_FLIP_PHONE_ENABLED] = v && !enablingStrict }
        blockNotifications?.let { v -> it[Keys.FOCUS_BLOCK_NOTIFICATIONS_ENABLED] = v }
        blockApps?.let { v -> it[Keys.FOCUS_BLOCK_APPS_ENABLED] = v }
        strictLock?.let { v -> it[Keys.FOCUS_STRICT_LOCK_ENABLED] = v && !enablingFlip }
        if (enablingStrict) it[Keys.FOCUS_FLIP_PHONE_ENABLED] = false
        if (enablingFlip) it[Keys.FOCUS_STRICT_LOCK_ENABLED] = false
    }
    suspend fun setFocusBlockedApps(pkgs: Set<String>) = editAndNotify {
        it[Keys.FOCUS_BLOCKED_APPS_CSV] = pkgs.map { p -> p.trim() }.filter { p -> p.isNotEmpty() }.sorted().joinToString(",")
    }
    suspend fun applyEmergencyFocusPenalty(todayKey: String, extraThresholdMin: Int, cooldownMinutes: Int) = editAndNotify {
        val cur = if (it[Keys.FOCUS_PENALTY_DATE_KEY] == todayKey) (it[Keys.FOCUS_PENALTY_MINUTES_TODAY] ?: 0) else 0
        it[Keys.FOCUS_PENALTY_DATE_KEY] = todayKey
        it[Keys.FOCUS_PENALTY_MINUTES_TODAY] = (cur + extraThresholdMin).coerceIn(0, 180)
        it[Keys.FOCUS_EMERGENCY_COOLDOWN_UNTIL_MS] = System.currentTimeMillis() + cooldownMinutes * 60_000L
    }
    suspend fun setManualProfileRoutingEnabled(enabled: Boolean) = editAndNotify {
        it[Keys.MANUAL_PROFILE_ROUTING_ENABLED] = enabled
        if (!enabled) {
            it[Keys.MUSIC_PROFILE_PREF] = "auto"
            it[Keys.AI_PROFILE_PREF] = "auto"
        }
    }

    suspend fun setMusicChoice(show: Boolean, provider: String, profilePref: String, customPkg: String = "") = editAndNotify {
        it[Keys.SHOW_MUSIC_CARD] = show
        it[Keys.MUSIC_PROVIDER] = provider
        it[Keys.MUSIC_PROFILE_PREF] = profilePref
        if (customPkg.isNotBlank()) it[Keys.MUSIC_CUSTOM_PKG] = customPkg.trim()
        it[Keys.MUSIC_CONFIGURED] = true
    }

    suspend fun resetMusicChoice() = editAndNotify { it[Keys.MUSIC_CONFIGURED] = false; it[Keys.SHOW_MUSIC_CARD] = true }

    suspend fun setAiChoice(show: Boolean, provider: String, profilePref: String, customPkg: String = "") = editAndNotify {
        it[Keys.SHOW_AI_SHORTCUTS] = show
        it[Keys.DEFAULT_AI_APP] = provider
        it[Keys.AI_PROFILE_PREF] = profilePref
        if (customPkg.isNotBlank()) it[Keys.CUSTOM_AI_PKG] = customPkg.trim()
        it[Keys.AI_APP_CONFIGURED] = true
    }

    suspend fun resetAiChoice() = editAndNotify { it[Keys.AI_APP_CONFIGURED] = false; it[Keys.SHOW_AI_SHORTCUTS] = true }

    suspend fun setTtsEnginePkg(pkg: String) = editAndNotify { it[Keys.TTS_ENGINE_PKG] = pkg.trim() }

    suspend fun setTtsVoiceForLang(langCode: String, voiceName: String) = editAndNotify {
        val cur = ScheduleJsonCodec.decodeStringMap(it[Keys.TTS_VOICES_JSON] ?: "").toMutableMap()
        if (voiceName.isBlank()) cur.remove(langCode.lowercase()) else cur[langCode.lowercase()] = voiceName
        it[Keys.TTS_VOICES_JSON] = ScheduleJsonCodec.encodeStringMap(cur)
    }

    suspend fun setTtsPitch(pitch: Float) = editAndNotify { it[Keys.TTS_PITCH] = pitch.coerceIn(0.5f, 1.8f) }
    suspend fun setTtsHighlightSpokenText(enabled: Boolean) = editAndNotify { it[Keys.TTS_HIGHLIGHT_SPOKEN_TEXT] = enabled }
    suspend fun setFocusZenClockStyle(style: String) = editAndNotify {
        it[Keys.FOCUS_ZEN_CLOCK_STYLE] = if (style == "minimal") "minimal" else "flip"
    }
    suspend fun setNotesSortMode(mode: String) = editAndNotify { it[Keys.NOTES_SORT_MODE] = mode }

    suspend fun restoreAllSettings(s: UserSettings) = editAndNotify(notifyBackup = false) {
        it[Keys.LANGUAGE] = s.language
        it[Keys.THEME_MODE] = s.themeMode
        it[Keys.FONT_MODE] = s.fontMode
        it[Keys.LAUNCHER_ICON_ALIAS] = s.launcherIconAlias
        it[Keys.UTC_OFFSET] = s.utcOffsetHours
        it[Keys.HAPTICS] = s.hapticsEnabled
        it[Keys.REDUCED_MOTION] = s.reducedMotion
        it[Keys.AI_SMART_NOTES] = s.aiSmartNotesEnabled
        it[Keys.ROUTINE_DEFAULT_CHECKED] = s.routineDefaultChecked
        it[Keys.SELECTED_FOCUS_GOAL_ID] = s.selectedFocusGoalId

        it[Keys.GATEKEEPER_ENABLED] = s.gatekeeperEnabled
        it[Keys.AI_UNLOCK_ENABLED] = s.aiUnlockEnabled
        it[Keys.CLEAR_FROM_RECENTS] = s.clearFromRecentsEnabled
        it[Keys.STRICT_FOCUS_UNTIL] = s.strictFocusUntilMs
        it[Keys.UNLOCK_REWARD_MODE] = s.unlockRewardMode
        it[Keys.TOKEN_MINUTES] = s.defaultTokenMinutes
        it[Keys.DAILY_LIMIT] = s.defaultDailyLimit
        it[Keys.GK_DIFFICULTY] = s.gatekeeperDifficulty
        it[Keys.GK_CHALLENGE_MODE] = s.gatekeeperChallengeMode
        it[Keys.COOLING_BREATH] = s.coolingBreathSeconds
        it[Keys.DEEP_PASSES] = s.deepPassesAvailable
        it[Keys.LIMIT_LIFTED_DAY] = s.dailyLimitLiftedDayKey

        it[Keys.BLOCKER_LOCK_ACTIVATED] = s.blockerLockActivated
        it[Keys.BLOCKER_MASTER_KEY] = s.blockerMasterKey.ifBlank { "NOESIS-GITHUB-FOCUS" }
        it[Keys.PASSWORD_RESET_UNLOCK_AT] = s.passwordResetUnlockAtMs

        it[Keys.SHORTS_BLOCKER_ENABLED] = s.shortsBlockerEnabled
        it[Keys.SHORTS_BLOCK_MODE] = s.shortsBlockMode
        it[Keys.SHORTS_DAILY_MINUTES] = s.shortsDailyMinutes
        it[Keys.SHORTS_USED_TODAY_SEC] = s.shortsUsedTodaySec
        it[Keys.SHORTS_USED_DAY_KEY] = s.shortsUsedDayKey
        it[Keys.SHORTS_PLATFORMS_CSV] = s.shortsPlatformsCsv

        it[Keys.MOTIVATION_ENABLED] = s.motivationEnabled
        it[Keys.SHOW_MOTIVATION_ON_FOCUS] = s.showMotivationOnFocus
        it[Keys.MOTIVATION_SOURCE_MODE] = s.motivationSourceMode
        it[Keys.MOTIVATION_VISUAL_STYLE] = s.motivationVisualStyle
        it[Keys.CUSTOM_MOTIVATION_RAW] = s.customMotivationQuotesRaw

        it[Keys.REST_DAYS_CSV] = s.restDaysCsv
        it[Keys.FREE_HOURS_ENABLED] = s.freeHoursEnabled
        it[Keys.FREE_HOURS_START] = s.freeHoursStart
        it[Keys.FREE_HOURS_END] = s.freeHoursEnd
        it[Keys.PER_DAY_FREE_ENABLED] = s.perDayFreeHoursEnabled
        it[Keys.PER_DAY_FREE_JSON] = s.perDayFreeHoursJson

        it[Keys.WEEKLY_BREATHERS_ALLOWED] = s.weeklyBreathersAllowed
        it[Keys.BREATHERS_WEEK_KEY] = s.breathersUsedWeekKey
        it[Keys.BREATHERS_USED] = s.breathersUsedCount
        it[Keys.BREATHER_ACTIVE_DAY] = s.breatherActiveDayKey

        it[Keys.TOTAL_ACTIVE_DAYS] = s.totalActiveDays
        it[Keys.VACATION_REQUIRED_DAYS] = s.vacationRequiredActiveDays
        it[Keys.VACATION_DURATION_DAYS] = s.vacationDurationDays
        it[Keys.VACATION_UNTIL_DAY] = s.vacationActiveUntilDayKey
        it[Keys.LAST_VACATION_START] = s.lastVacationStartDayKey

        it[Keys.SHOW_FIELD_OPS] = s.showFieldOpsModule
        it[Keys.SHOW_ARGUMENTATION] = s.showArgumentationModule
        it[Keys.SHOW_CALIBRATION] = s.showCalibrationModule
        it[Keys.SHOW_NOTES_MODULE] = s.showNotesModule
        it[Keys.SHOW_PRACTICE_HUB_IN_BAR] = s.showPracticeHubInBar
        it[Keys.FIELD_MISSIONS_SEEDED] = s.fieldMissionsSeeded
        it[Keys.LAST_CALIBRATION_AUDIT] = s.lastCalibrationAuditText
        it[Keys.FACES_IN_BOTTOM_BAR] = s.facesInBottomBar
        it[Keys.TOOLS_IN_BOTTOM_BAR] = s.toolsInBottomBar
        it[Keys.FIELD_OPS_IN_BOTTOM_BAR] = s.fieldOpsInBottomBar
        it[Keys.ARGUMENTATION_IN_BOTTOM_BAR] = s.argumentationInBottomBar
        it[Keys.CALIBRATION_IN_BOTTOM_BAR] = s.calibrationInBottomBar
        it[Keys.BOTTOM_NAV_ORDER_CSV] = s.bottomNavOrderCsv
        it[Keys.MANUAL_PROFILE_ROUTING_ENABLED] = s.manualProfileRoutingEnabled
        it[Keys.SHOW_SCREEN_TIME_IN_CALENDAR] = s.showScreenTimeInCalendar
        it[Keys.SCREEN_TIME_EXTRA_PKGS_CSV] = s.screenTimeExtraPkgsCsv
        it[Keys.GRAYSCALE_ENABLED] = s.grayscaleEnabled
        it[Keys.GRAYSCALE_START_HOUR] = s.grayscaleStartHour
        it[Keys.GRAYSCALE_END_HOUR] = s.grayscaleEndHour
        it[Keys.GRAYSCALE_APPS_CSV] = s.grayscaleAppsCsv
        it[Keys.GRAYSCALE_AUTO_RESTORE_COLOR] = s.grayscaleAutoRestoreColor
        it[Keys.FOCUS_UNLOCK_THRESHOLD_MINUTES] = s.focusUnlockThresholdMinutes
        it[Keys.FOCUS_DURATION_MINUTES] = s.focusDurationMinutes
        it[Keys.FOCUS_POMODORO_ENABLED] = s.focusPomodoroEnabled
        it[Keys.FOCUS_POMODORO_BREAK_MINUTES] = s.focusPomodoroBreakMinutes
        it[Keys.FOCUS_SELECTED_GOAL_ID_V2] = s.focusSelectedGoalId
        it[Keys.FOCUS_AMBIENT_SOUND] = s.focusAmbientSound
        it[Keys.FOCUS_AMBIENT_VOLUME] = s.focusAmbientVolume
        it[Keys.FOCUS_FLIP_PHONE_ENABLED] = s.focusFlipPhoneEnabled
        it[Keys.FOCUS_BLOCK_NOTIFICATIONS_ENABLED] = s.focusBlockNotificationsEnabled
        it[Keys.FOCUS_BLOCK_APPS_ENABLED] = s.focusBlockAppsEnabled
        it[Keys.FOCUS_BLOCKED_APPS_CSV] = s.focusBlockedAppsCsv
        it[Keys.FOCUS_STRICT_LOCK_ENABLED] = s.focusStrictLockEnabled
        it[Keys.FOCUS_ZEN_CLOCK_STYLE] = s.focusZenClockStyle
        it[Keys.FOCUS_ACCENT_COLOR] = s.focusAccentColor
        it[Keys.FOCUS_PENALTY_MINUTES_TODAY] = s.focusPenaltyMinutesToday
        it[Keys.FOCUS_PENALTY_DATE_KEY] = s.focusPenaltyDateKey
        it[Keys.FOCUS_EMERGENCY_COOLDOWN_UNTIL_MS] = s.focusEmergencyCooldownUntilMs
        it[Keys.MUSIC_CONFIGURED] = s.musicConfigured
        it[Keys.MUSIC_PROFILE_PREF] = s.musicProfilePref
        it[Keys.AI_APP_CONFIGURED] = s.aiAppConfigured
        it[Keys.AI_PROFILE_PREF] = s.aiProfilePref
        it[Keys.AI_RESPONSE_LANGUAGE] = s.aiResponseLanguage
        it[Keys.TTS_ENGINE_PKG] = s.ttsEnginePkg
        it[Keys.TTS_VOICES_JSON] = s.ttsVoicesJson
        it[Keys.TTS_PITCH] = s.ttsPitch
        it[Keys.TTS_HIGHLIGHT_SPOKEN_TEXT] = s.ttsHighlightSpokenText
        it[Keys.NOTES_SORT_MODE] = s.notesSortMode
        it[Keys.SHOW_FACES_TAB] = s.showFacesTab
        it[Keys.WEB_TAB_MODE] = s.webTabMode
        it[Keys.LAST_BROWSER_URL] = s.lastBrowserUrl
        it[Keys.LAST_BROWSER_TITLE] = s.lastBrowserTitle
        it[Keys.WEB_ADBLOCK_ENABLED] = s.webAdBlockEnabled
        it[Keys.SHOW_MUSIC_CARD] = s.showMusicCard
        it[Keys.MUSIC_PROVIDER] = s.musicProvider
        it[Keys.MUSIC_CUSTOM_PKG] = s.musicCustomPkg
        it[Keys.YANDEX_MUSIC_URL] = s.yandexMusicUrl
        it[Keys.SHOW_AI_SHORTCUTS] = s.showAiShortcutsSection
        it[Keys.DEFAULT_AI_APP] = s.defaultAiApp
        it[Keys.CUSTOM_AI_PKG] = s.customAiPkg

        it[Keys.BYOK_ENABLED] = s.byokEnabled
        it[Keys.BYOK_BASE_URL] = s.byokBaseUrl
        it[Keys.BYOK_MODEL] = s.byokModel
        if (s.byokApiKey.isNotBlank()) it[Keys.BYOK_API_KEY] = s.byokApiKey

        it[Keys.LAST_CHESS_URL] = s.lastChessUrl
        it[Keys.LAST_CHESS_TITLE] = s.lastChessTitle
        it[Keys.FACES_TODAY] = s.facesReviewedToday
        it[Keys.FACES_DAY_KEY] = s.facesTodayDateKey
        it[Keys.STREAK_DAYS] = s.streakDays
        it[Keys.LAST_ACTIVE_DAY] = s.lastActiveDateKey

        it[Keys.TTS_RATES_JSON] = s.ttsRatesJson
        it[Keys.AUTO_BACKUP_ENABLED] = s.autoBackupEnabled
        if (s.autoBackupCustomUri.isNotBlank()) it[Keys.AUTO_BACKUP_CUSTOM_URI] = s.autoBackupCustomUri
    }
}
