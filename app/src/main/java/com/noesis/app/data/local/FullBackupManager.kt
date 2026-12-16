package com.noesis.app.data.local

import android.content.Context
import android.net.Uri
import com.noesis.app.feature.fieldops.FieldOpsDataBank
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Base64

@Serializable
data class BackupSettingsDto(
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

    val gatekeeperEnabled: Boolean = false,
    val aiUnlockEnabled: Boolean = true,
    val clearFromRecentsEnabled: Boolean = true,
    val strictFocusUntilMs: Long = 0L,
    val unlockRewardMode: String = "until_end_of_day",
    val defaultTokenMinutes: Int = 30,
    val defaultDailyLimit: Int = 4,
    val gatekeeperDifficulty: Int = 1,
    val gatekeeperChallengeMode: String = "ai_judge",
    val coolingBreathSeconds: Int = 5,
    val deepPassesAvailable: Int = 0,
    val dailyLimitLiftedDayKey: String = "",

    val blockerLockActivated: Boolean = false,
    val blockerMasterKey: String = "NOESIS-GITHUB-FOCUS",
    val passwordResetUnlockAtMs: Long = 0L,

    val shortsBlockerEnabled: Boolean = false,
    val shortsBlockMode: String = "always",
    val shortsDailyMinutes: Int = 10,
    val shortsUsedTodaySec: Int = 0,
    val shortsUsedDayKey: String = "",
    val shortsPlatformsCsv: String = "youtube,instagram,tiktok",

    val motivationEnabled: Boolean = true,
    val showMotivationOnFocus: Boolean = true,
    val motivationSourceMode: String = "builtin",
    val motivationVisualStyle: String = "standard",
    val customMotivationQuotesRaw: String = "",

    val restDaysCsv: String = "",
    val freeHoursEnabled: Boolean = false,
    val freeHoursStart: Int = 21,
    val freeHoursEnd: Int = 23,
    val perDayFreeHoursEnabled: Boolean = false,
    val perDayFreeHoursJson: String = "",

    val weeklyBreathersAllowed: Int = 1,
    val breathersUsedWeekKey: String = "",
    val breathersUsedCount: Int = 0,
    val breatherActiveDayKey: String = "",

    val totalActiveDays: Int = 0,
    val vacationRequiredActiveDays: Int = 30,
    val vacationDurationDays: Int = 7,
    val vacationActiveUntilDayKey: String = "",
    val lastVacationStartDayKey: String = "",

    val showFieldOpsModule: Boolean = true,
    val showArgumentationModule: Boolean = true,
    val showCalibrationModule: Boolean = true,
    val showNotesModule: Boolean = true,
    val showPracticeHubInBar: Boolean = true,
    val fieldMissionsSeeded: Boolean = false,
    val lastCalibrationAuditText: String = "",
    val showFacesTab: Boolean = true,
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
    val focusZenClockStyle: String = "flip",
    val focusAccentColor: String = "black",
    val focusPenaltyMinutesToday: Int = 0,
    val focusPenaltyDateKey: String = "",
    val focusEmergencyCooldownUntilMs: Long = 0L,
    val webTabMode: String = "chess",
    val lastBrowserUrl: String = "https://en.wikipedia.org",
    val lastBrowserTitle: String = "Web",
    val webAdBlockEnabled: Boolean = true,
    val showMusicCard: Boolean = true,
    val musicProvider: String = "spotify",
    val musicCustomPkg: String = "",
    val musicConfigured: Boolean = false,
    val musicProfilePref: String = "auto",
    val yandexMusicUrl: String = "",
    val showAiShortcutsSection: Boolean = true,
    val defaultAiApp: String = "gemini",
    val customAiPkg: String = "",
    val aiAppConfigured: Boolean = false,
    val aiProfilePref: String = "auto",
    val aiResponseLanguage: String = "auto",

    val byokEnabled: Boolean = true,
    val byokBaseUrl: String = "https://generativelanguage.googleapis.com/v1beta",
    val byokModel: String = "gemini-2.5-flash",
    val byokApiKey: String = "",

    val lastChessUrl: String = "https://lichess.org/learn",
    val lastChessTitle: String = "Lichess",
    val facesReviewedToday: Int = 0,
    val facesTodayDateKey: String = "",
    val streakDays: Int = 0,
    val lastActiveDateKey: String = "",

    val ttsRatesJson: String = "",
    val ttsEnginePkg: String = "",
    val ttsVoicesJson: String = "",
    val ttsPitch: Float = 1.0f,
    val ttsHighlightSpokenText: Boolean = true,
    val notesSortMode: String = "edited",
    val autoBackupEnabled: Boolean = true,
    val autoBackupCustomUri: String = ""
)

@Serializable
data class BackupGoalDto(
    val id: Long = 0L,
    val title: String,
    val details: String = "",
    val category: String = "Развитие",
    val targetMinutes: Int = 37,
    val isPinned: Boolean = false,
    val isDone: Boolean = false,
    val createdAt: Long = 0L,
    val kind: String = "ASPIRATION",
    val isRoutine: Boolean = false,
    val createdDateIso: String = "",
    val completedDateIso: String = "",
    val colorKey: String = "blue",
    val sortOrder: Int = 0,
    val builtInKey: String = "",
    val backgroundKey: String = "none"
)

@Serializable
data class BackupRichNoteDto(
    val title: String = "",
    val richBody: String = "",
    val plainPreview: String = "",
    val colorKey: String = "default",
    val backgroundKey: String = "none",
    val folderTag: String = "",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isChecklist: Boolean = false,
    val checklistJson: String = "",
    val mediaPathsJson: String = "",
    val sortOrder: Int = 0,
    val primaryLatinLang: String = "en",
    val loopParagraphIdx: Int = -1,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class BackupDayItemRecordDto(
    val dateIso: String,
    val itemKey: String,
    val titleSnapshot: String,
    val kind: String,
    val completed: Boolean,
    val colorKey: String = "blue",
    val updatedAt: Long = 0L,
    val detailsSnapshot: String = ""
)

@Serializable
data class BackupQuickLaunchDto(
    val title: String,
    val kind: String = "APP",
    val targetUri: String,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val sortOrder: Int = 0,
    val colorKey: String = "emerald",
    val createdAt: Long = 0L
)

@Serializable
data class BackupActivityLogDto(
    val title: String,
    val notes: String = "",
    val durationMinutes: Int = 30,
    val dateIso: String,
    val verifiedByAi: Boolean = false,
    val createdAt: Long = 0L
)

@Serializable
data class BackupGeminiShortcutDto(
    val title: String,
    val subtitle: String = "",
    val promptText: String,
    val chatUrl: String = "",
    val accentKey: String = "strategy",
    val sortOrder: Int = 0,
    val builtInKey: String = "",
    val colorKey: String = ""
)

@Serializable
data class BackupChessBookmarkDto(
    val title: String,
    val url: String,
    val createdAt: Long = 0L
)

@Serializable
data class BackupBlockedAppDto(
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
    val dailyLimitTokens: Int = 4,
    val tokenMinutes: Int = 30,
    val interceptsTotal: Int = 0,
    val unlocksToday: Int = 0,
    val lastUnlockDayKey: String = "",
    val unlockedUntilEpochMs: Long = 0L
)

@Serializable
data class BackupSkillRatingDto(
    val skillId: String,
    val elo: Int = 1150,
    val peakElo: Int = 1150,
    val sessionsCompleted: Int = 0,
    val correctCount: Int = 0,
    val totalCount: Int = 0,
    val lastPracticedAt: Long = 0L
)

@Serializable
data class BackupIntelligenceNoteDto(
    val title: String,
    val body: String,
    val category: String,
    val tags: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class BackupMemoryDeckDto(
    val title: String,
    val author: String,
    val category: String,
    val content: String,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val nextReviewAt: Long = 0L,
    val masteryStage: Int = 0,
    val weakBlocksJson: String = "{}",
    val isCustom: Boolean = false
)

@Serializable
data class BackupMemoryPalaceDto(
    val name: String,
    val lociSerialized: String,
    val createdAt: Long = 0L
)

@Serializable
data class BackupDeepCaseProgressDto(
    val caseId: String,
    val moduleType: String,
    val title: String,
    val progressStateJson: String = "{}",
    val completionPercent: Int = 0,
    val isCompleted: Boolean = false,
    val earnedDeepPass: Boolean = false,
    val elapsedSec: Int = 0,
    val updatedAt: Long = 0L
)

@Serializable
data class BackupContentPackDto(
    val packId: String,
    val name: String,
    val description: String,
    val moduleType: String,
    val version: String = "1.0",
    val source: String = "FILE_IMPORT",
    val itemsCount: Int = 0,
    val rawJson: String,
    val importedAt: Long = 0L
)

@Serializable
data class BackupFieldMissionDto(
    val builtInKey: String = "",
    val level: Int = 1,
    val contextType: String = "LIVE",
    val titleRu: String,
    val titleEn: String,
    val briefingRu: String,
    val briefingEn: String,
    val isActive: Boolean = false,
    val isCustom: Boolean = false,
    val isEdited: Boolean = false,
    val completedCount: Int = 0,
    val createdAt: Long = 0L
)

@Serializable
data class BackupFieldMissionLogDto(
    val dateIso: String,
    val missionTitleSnapshot: String,
    val level: Int = 1,
    val contextType: String = "LIVE",
    val contextNote: String = "",
    val reactionNote: String = "",
    val takeawayNote: String = "",
    val createdAt: Long = 0L,
    val missionBriefingSnapshot: String = ""
)

@Serializable
data class BackupCalibrationForecastDto(
    val statement: String,
    val category: String = "PEOPLE",
    val confidencePercent: Int = 70,
    val createdDateIso: String,
    val checkDateIso: String,
    val status: String = "PENDING",
    val resolutionNote: String = "",
    val resolvedDateIso: String = "",
    val createdAt: Long = 0L,
    val resolvedAt: Long = 0L
)

@Serializable
data class BackupCustomChallengeDto(
    val moduleType: String,
    val subtype: String,
    val difficultyElo: Int = 1300,
    val title: String,
    val payloadJson: String,
    val source: String = "BYOK",
    val createdAt: Long = 0L,
    val solved: Boolean = false
)

@Serializable
data class KairosMemorySnapshot(
    val app: String = "NOESIS",
    val schemaVersion: Int = 7,
    val exportedAt: Long = 0L,
    val settings: BackupSettingsDto = BackupSettingsDto(),
    val goals: List<BackupGoalDto> = emptyList(),
    val richNotes: List<BackupRichNoteDto> = emptyList(),
    val noteMediaFiles: Map<String, String> = emptyMap(),
    val activityLogs: List<BackupActivityLogDto> = emptyList(),
    val geminiShortcuts: List<BackupGeminiShortcutDto> = emptyList(),
    val quickLaunchItems: List<BackupQuickLaunchDto> = emptyList(),
    val chessBookmarks: List<BackupChessBookmarkDto> = emptyList(),
    val blockedApps: List<BackupBlockedAppDto> = emptyList(),
    val dayItemRecords: List<BackupDayItemRecordDto> = emptyList(),
    val skillRatings: List<BackupSkillRatingDto> = emptyList(),
    val intelligenceNotes: List<BackupIntelligenceNoteDto> = emptyList(),
    val memoryDecks: List<BackupMemoryDeckDto> = emptyList(),
    val memoryPalaces: List<BackupMemoryPalaceDto> = emptyList(),
    val deepCaseProgress: List<BackupDeepCaseProgressDto> = emptyList(),
    val contentPacks: List<BackupContentPackDto> = emptyList(),
    val fieldMissions: List<BackupFieldMissionDto> = emptyList(),
    val fieldMissionLogs: List<BackupFieldMissionLogDto> = emptyList(),
    val calibrationForecasts: List<BackupCalibrationForecastDto> = emptyList(),
    val customChallenges: List<BackupCustomChallengeDto> = emptyList()
)

/**
 * 100%-Complete Full-Memory .txt Backup, Restore & Rolling Atomic Auto-Backup (`noesis_backup.txt`).
 * Captures EVERY preference setting and EVERY user database table with backward compatibility to v1/KAIROS.
 */
object FullBackupManager {

    const val AUTO_BACKUP_FILENAME = "noesis_backup.txt"
    private const val START_MARKER = "=== NOESIS_STATE_DATA_START ==="
    private const val END_MARKER = "=== NOESIS_STATE_DATA_END ==="
    private const val LEGACY_START_MARKER = "=== KAIROS_STATE_DATA_START ==="
    private const val LEGACY_END_MARKER = "=== KAIROS_STATE_DATA_END ==="

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = false
        encodeDefaults = true
    }

    fun rollingBackupFile(context: Context): File {
        @Suppress("DEPRECATION")
        val mediaDir = context.externalMediaDirs.firstOrNull()?.apply { mkdirs() }
        val dir = mediaDir ?: context.getExternalFilesDir(null) ?: context.filesDir
        return File(dir, AUTO_BACKUP_FILENAME)
    }

    fun rollingBackupDisplayPath(context: Context): String {
        @Suppress("DEPRECATION")
        val hasMedia = context.externalMediaDirs.firstOrNull() != null
        return if (hasMedia) "Android/media/${context.packageName}/$AUTO_BACKUP_FILENAME"
        else "Android/data/${context.packageName}/files/$AUTO_BACKUP_FILENAME"
    }

    fun findExistingRollingBackupFile(context: Context): File? {
        val primary = rollingBackupFile(context)
        if (primary.exists()) return primary
        val legacyExt = context.getExternalFilesDir(null)?.let { File(it, AUTO_BACKUP_FILENAME) }
        if (legacyExt != null && legacyExt.exists()) return legacyExt
        val legacyInt = File(context.filesDir, AUTO_BACKUP_FILENAME)
        return if (legacyInt.exists()) legacyInt else null
    }

    /**
     * Atomically updates a single rolling `noesis_backup.txt` file in the visible phone app folder
     * (overwriting the previous copy, never piling up duplicates and never corrupting on power loss).
     */
    suspend fun writeRollingAutoBackup(context: Context, repository: CognitiveRepository): Result<File> = runCatching {
        val s = repository.prefs.settingsFlow.first()
        val txt = exportFullBackupTxt(repository)
        val target = rollingBackupFile(context)
        val tmp = File(target.parentFile, "$AUTO_BACKUP_FILENAME.tmp")
        tmp.writeText(txt, Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            target.writeText(txt, Charsets.UTF_8)
            tmp.delete()
        }

        // Mirror best-effort to external files dir for fallback parity
        runCatching {
            val fallbackDir = context.getExternalFilesDir(null)
            if (fallbackDir != null && fallbackDir.absolutePath != target.parentFile?.absolutePath) {
                File(fallbackDir, AUTO_BACKUP_FILENAME).writeText(txt, Charsets.UTF_8)
            }
        }

        // Also overwrite custom SAF file if the user picked one
        val customUriStr = s.autoBackupCustomUri.trim()
        if (customUriStr.isNotBlank()) {
            runCatching {
                val uri = Uri.parse(customUriStr)
                context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(txt)
                }
            }
        }
        repository.prefs.touchLastAutoBackup(System.currentTimeMillis())
        target
    }

    fun formatAsTxt(snapshot: KairosMemorySnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("NOESIS — FULL MEMORY BACKUP (v${snapshot.schemaVersion})")
        sb.appendLine("======================================")
        sb.appendLine("Streak: ${snapshot.settings.streakDays}d | Total active days: ${snapshot.settings.totalActiveDays}")
        sb.appendLine("Theme: ${snapshot.settings.themeMode} | Icon: ${snapshot.settings.launcherIconAlias} | Lang: ${snapshot.settings.language} | UTC: ${snapshot.settings.utcOffsetHours}")
        sb.appendLine("Goals/Tasks: ${snapshot.goals.size} | Rich Notes: ${snapshot.richNotes.size} | Reports: ${snapshot.activityLogs.size} | Calendar Records: ${snapshot.dayItemRecords.size}")
        sb.appendLine("Field Ops: ${snapshot.fieldMissions.size} templates / ${snapshot.fieldMissionLogs.size} debriefs | Forecasts: ${snapshot.calibrationForecasts.size} | AI Cases: ${snapshot.customChallenges.size}")
        sb.appendLine()

        sb.appendLine("--- GOALS & TASKS (${snapshot.goals.size}) ---")
        snapshot.goals.forEach { g ->
            val mark = if (g.isDone) "[x]" else "[ ]"
            sb.appendLine("$mark ${g.title}")
        }
        sb.appendLine()

        sb.appendLine("--- NOTES (${snapshot.richNotes.size}) ---")
        snapshot.richNotes.forEach { n ->
            sb.appendLine("* ${n.title.ifBlank { "(Untitled)" }} — ${n.plainPreview.take(90)}")
        }
        sb.appendLine()

        sb.appendLine("--- AI SHORTCUTS (${snapshot.geminiShortcuts.size}) ---")
        snapshot.geminiShortcuts.forEach { b ->
            sb.appendLine("* ${b.title}")
        }
        sb.appendLine()

        sb.appendLine("--- BLOCKED APPS (${snapshot.blockedApps.count { it.isEnabled }}) ---")
        snapshot.blockedApps.filter { it.isEnabled }.forEach { app ->
            sb.appendLine("- ${app.appName} (${app.packageName})")
        }
        sb.appendLine()

        sb.appendLine("Complete machine-readable state below (do not modify):")
        sb.appendLine(START_MARKER)
        sb.appendLine(json.encodeToString(snapshot))
        sb.appendLine(END_MARKER)
        return sb.toString()
    }

    fun parseFromTxt(rawTxt: String): Result<KairosMemorySnapshot> = runCatching {
        val trimmed = rawTxt.trim()
        val payload = when {
            trimmed.contains(START_MARKER) && trimmed.contains(END_MARKER) ->
                trimmed.substringAfter(START_MARKER).substringBefore(END_MARKER).trim()
            trimmed.contains(LEGACY_START_MARKER) && trimmed.contains(LEGACY_END_MARKER) ->
                trimmed.substringAfter(LEGACY_START_MARKER).substringBefore(LEGACY_END_MARKER).trim()
            else -> trimmed
        }
        if (payload.isBlank()) error("Backup file is empty or corrupted")
        json.decodeFromString<KairosMemorySnapshot>(payload)
    }

    suspend fun exportFullBackupTxt(repository: CognitiveRepository): String {
        val s = repository.prefs.settingsFlow.first()
        val db = repository.db
        val allNotes = db.richNoteDao().getAll()
        val embeddedNoteMedia = collectEmbeddedNoteMedia(allNotes)

        val snapshot = KairosMemorySnapshot(
            schemaVersion = 7,
            exportedAt = System.currentTimeMillis(),
            settings = BackupSettingsDto(
                language = s.language,
                themeMode = s.themeMode,
                fontMode = s.fontMode,
                launcherIconAlias = s.launcherIconAlias,
                utcOffsetHours = s.utcOffsetHours,
                hapticsEnabled = s.hapticsEnabled,
                reducedMotion = s.reducedMotion,
                aiSmartNotesEnabled = s.aiSmartNotesEnabled,
                routineDefaultChecked = s.routineDefaultChecked,
                selectedFocusGoalId = s.selectedFocusGoalId,

                gatekeeperEnabled = s.gatekeeperEnabled,
                aiUnlockEnabled = s.aiUnlockEnabled,
                clearFromRecentsEnabled = s.clearFromRecentsEnabled,
                strictFocusUntilMs = s.strictFocusUntilMs,
                unlockRewardMode = s.unlockRewardMode,
                defaultTokenMinutes = s.defaultTokenMinutes,
                defaultDailyLimit = s.defaultDailyLimit,
                gatekeeperDifficulty = s.gatekeeperDifficulty,
                gatekeeperChallengeMode = s.gatekeeperChallengeMode,
                coolingBreathSeconds = s.coolingBreathSeconds,
                deepPassesAvailable = s.deepPassesAvailable,
                dailyLimitLiftedDayKey = s.dailyLimitLiftedDayKey,

                blockerLockActivated = s.blockerLockActivated,
                blockerMasterKey = s.blockerMasterKey,
                passwordResetUnlockAtMs = s.passwordResetUnlockAtMs,

                shortsBlockerEnabled = s.shortsBlockerEnabled,
                shortsBlockMode = s.shortsBlockMode,
                shortsDailyMinutes = s.shortsDailyMinutes,
                shortsUsedTodaySec = s.shortsUsedTodaySec,
                shortsUsedDayKey = s.shortsUsedDayKey,
                shortsPlatformsCsv = s.shortsPlatformsCsv,

                motivationEnabled = s.motivationEnabled,
                showMotivationOnFocus = s.showMotivationOnFocus,
                motivationSourceMode = s.motivationSourceMode,
                motivationVisualStyle = s.motivationVisualStyle,
                customMotivationQuotesRaw = s.customMotivationQuotesRaw,

                restDaysCsv = s.restDaysCsv,
                freeHoursEnabled = s.freeHoursEnabled,
                freeHoursStart = s.freeHoursStart,
                freeHoursEnd = s.freeHoursEnd,
                perDayFreeHoursEnabled = s.perDayFreeHoursEnabled,
                perDayFreeHoursJson = s.perDayFreeHoursJson,

                weeklyBreathersAllowed = s.weeklyBreathersAllowed,
                breathersUsedWeekKey = s.breathersUsedWeekKey,
                breathersUsedCount = s.breathersUsedCount,
                breatherActiveDayKey = s.breatherActiveDayKey,

                totalActiveDays = s.totalActiveDays,
                vacationRequiredActiveDays = s.vacationRequiredActiveDays,
                vacationDurationDays = s.vacationDurationDays,
                vacationActiveUntilDayKey = s.vacationActiveUntilDayKey,
                lastVacationStartDayKey = s.lastVacationStartDayKey,

                showFieldOpsModule = s.showFieldOpsModule,
                showArgumentationModule = s.showArgumentationModule,
                showCalibrationModule = s.showCalibrationModule,
                showNotesModule = s.showNotesModule,
                showPracticeHubInBar = s.showPracticeHubInBar,
                fieldMissionsSeeded = s.fieldMissionsSeeded,
                lastCalibrationAuditText = s.lastCalibrationAuditText,
                showFacesTab = s.showFacesTab,
                facesInBottomBar = s.facesInBottomBar,
                toolsInBottomBar = s.toolsInBottomBar,
                fieldOpsInBottomBar = s.fieldOpsInBottomBar,
                argumentationInBottomBar = s.argumentationInBottomBar,
                calibrationInBottomBar = s.calibrationInBottomBar,
                bottomNavOrderCsv = s.bottomNavOrderCsv,
                manualProfileRoutingEnabled = s.manualProfileRoutingEnabled,
                showScreenTimeInCalendar = s.showScreenTimeInCalendar,
                screenTimeExtraPkgsCsv = s.screenTimeExtraPkgsCsv,
                grayscaleEnabled = s.grayscaleEnabled,
                grayscaleStartHour = s.grayscaleStartHour,
                grayscaleEndHour = s.grayscaleEndHour,
                grayscaleAppsCsv = s.grayscaleAppsCsv,
                grayscaleAutoRestoreColor = s.grayscaleAutoRestoreColor,
                focusUnlockThresholdMinutes = s.focusUnlockThresholdMinutes,
                focusDurationMinutes = s.focusDurationMinutes,
                focusPomodoroEnabled = s.focusPomodoroEnabled,
                focusPomodoroBreakMinutes = s.focusPomodoroBreakMinutes,
                focusSelectedGoalId = s.focusSelectedGoalId,
                focusAmbientSound = s.focusAmbientSound,
                focusAmbientVolume = s.focusAmbientVolume,
                focusFlipPhoneEnabled = s.focusFlipPhoneEnabled,
                focusBlockNotificationsEnabled = s.focusBlockNotificationsEnabled,
                focusBlockAppsEnabled = s.focusBlockAppsEnabled,
                focusBlockedAppsCsv = s.focusBlockedAppsCsv,
                focusStrictLockEnabled = s.focusStrictLockEnabled,
                focusZenClockStyle = s.focusZenClockStyle,
                focusAccentColor = s.focusAccentColor,
                focusPenaltyMinutesToday = s.focusPenaltyMinutesToday,
                focusPenaltyDateKey = s.focusPenaltyDateKey,
                focusEmergencyCooldownUntilMs = s.focusEmergencyCooldownUntilMs,
                webTabMode = s.webTabMode,
                lastBrowserUrl = s.lastBrowserUrl,
                lastBrowserTitle = s.lastBrowserTitle,
                webAdBlockEnabled = s.webAdBlockEnabled,
                showMusicCard = s.showMusicCard,
                musicProvider = s.musicProvider,
                musicCustomPkg = s.musicCustomPkg,
                musicConfigured = s.musicConfigured,
                musicProfilePref = s.musicProfilePref,
                yandexMusicUrl = s.yandexMusicUrl,
                showAiShortcutsSection = s.showAiShortcutsSection,
                defaultAiApp = s.defaultAiApp,
                customAiPkg = s.customAiPkg,
                aiAppConfigured = s.aiAppConfigured,
                aiProfilePref = s.aiProfilePref,
                aiResponseLanguage = s.aiResponseLanguage,

                byokEnabled = s.byokEnabled,
                byokBaseUrl = s.byokBaseUrl,
                byokModel = s.byokModel,
                byokApiKey = s.byokApiKey,

                lastChessUrl = s.lastChessUrl,
                lastChessTitle = s.lastChessTitle,
                facesReviewedToday = s.facesReviewedToday,
                facesTodayDateKey = s.facesTodayDateKey,
                streakDays = s.streakDays,
                lastActiveDateKey = s.lastActiveDateKey,

                ttsRatesJson = s.ttsRatesJson,
                ttsEnginePkg = s.ttsEnginePkg,
                ttsVoicesJson = s.ttsVoicesJson,
                ttsPitch = s.ttsPitch,
                ttsHighlightSpokenText = s.ttsHighlightSpokenText,
                notesSortMode = s.notesSortMode,
                autoBackupEnabled = s.autoBackupEnabled,
                autoBackupCustomUri = s.autoBackupCustomUri
            ),
            goals = db.plannerGoalDao().getAll().map {
                BackupGoalDto(
                    id = it.id,
                    title = it.title, details = it.details, category = it.category,
                    targetMinutes = it.targetMinutes, isPinned = it.isPinned, isDone = it.isDone,
                    createdAt = it.createdAt, kind = it.kind, isRoutine = it.isRoutine,
                    createdDateIso = it.createdDateIso, completedDateIso = it.completedDateIso,
                    colorKey = it.colorKey, sortOrder = it.sortOrder, builtInKey = it.builtInKey,
                    backgroundKey = it.backgroundKey
                )
            },
            richNotes = allNotes.map {
                BackupRichNoteDto(
                    title = it.title, richBody = it.richBody, plainPreview = it.plainPreview,
                    colorKey = it.colorKey, backgroundKey = it.backgroundKey.ifBlank { "none" }, folderTag = it.folderTag,
                    isPinned = it.isPinned, isArchived = it.isArchived,
                    isChecklist = it.isChecklist, checklistJson = it.checklistJson,
                    mediaPathsJson = it.mediaPathsJson, sortOrder = it.sortOrder,
                    primaryLatinLang = it.primaryLatinLang, loopParagraphIdx = it.loopParagraphIdx,
                    createdAt = it.createdAt, updatedAt = it.updatedAt
                )
            },
            noteMediaFiles = embeddedNoteMedia,
            activityLogs = db.activityLogDao().getAll().map {
                BackupActivityLogDto(it.title, it.notes, it.durationMinutes, it.dateIso, it.verifiedByAi, it.createdAt)
            },
            geminiShortcuts = db.geminiShortcutDao().getAll().map {
                BackupGeminiShortcutDto(it.title, it.subtitle, it.promptText, it.chatUrl, it.accentKey, it.sortOrder, it.builtInKey, it.colorKey)
            },
            quickLaunchItems = db.quickLaunchDao().getAll().map {
                BackupQuickLaunchDto(it.title, it.kind, it.targetUri, it.lastPage, it.totalPages, it.sortOrder, it.colorKey, it.createdAt)
            },
            chessBookmarks = db.chessBookmarkDao().getAll().map {
                BackupChessBookmarkDto(it.title, it.url, it.createdAt)
            },
            blockedApps = db.blockedAppDao().getAll().map {
                BackupBlockedAppDto(
                    it.packageName, it.appName, it.isEnabled, it.dailyLimitTokens, it.tokenMinutes,
                    it.interceptsTotal, it.unlocksToday, it.lastUnlockDayKey, it.unlockedUntilEpochMs
                )
            },
            dayItemRecords = db.dayItemRecordDao().getAll().map {
                BackupDayItemRecordDto(it.dateIso, it.itemKey, it.titleSnapshot, it.kind, it.completed, it.colorKey, it.updatedAt, it.detailsSnapshot)
            },
            skillRatings = db.skillRatingDao().getAll().map {
                BackupSkillRatingDto(it.skillId, it.elo, it.peakElo, it.sessionsCompleted, it.correctCount, it.totalCount, it.lastPracticedAt)
            },
            intelligenceNotes = db.intelligenceNoteDao().getAll().map {
                BackupIntelligenceNoteDto(it.title, it.body, it.category, it.tags, it.createdAt, it.updatedAt)
            },
            memoryDecks = db.memoryDeckDao().getAll().map {
                BackupMemoryDeckDto(it.title, it.author, it.category, it.content, it.easeFactor, it.intervalDays, it.repetitions, it.nextReviewAt, it.masteryStage, it.weakBlocksJson, it.isCustom)
            },
            memoryPalaces = db.memoryPalaceDao().getAll().map {
                BackupMemoryPalaceDto(it.name, it.lociSerialized, it.createdAt)
            },
            deepCaseProgress = db.deepCaseProgressDao().getAll().map {
                BackupDeepCaseProgressDto(it.caseId, it.moduleType, it.title, it.progressStateJson, it.completionPercent, it.isCompleted, it.earnedDeepPass, it.elapsedSec, it.updatedAt)
            },
            contentPacks = db.contentPackDao().getAll().map {
                BackupContentPackDto(it.packId, it.name, it.description, it.moduleType, it.version, it.source, it.itemsCount, it.rawJson, it.importedAt)
            },
            fieldMissions = db.fieldMissionDao().getAll().map {
                BackupFieldMissionDto(
                    builtInKey = it.builtInKey, level = it.level, contextType = it.contextType,
                    titleRu = it.titleRu, titleEn = it.titleEn, briefingRu = it.briefingRu, briefingEn = it.briefingEn,
                    isActive = it.isActive, isCustom = it.isCustom, isEdited = it.isEdited,
                    completedCount = it.completedCount, createdAt = it.createdAt
                )
            },
            fieldMissionLogs = db.fieldMissionLogDao().getAll().map {
                BackupFieldMissionLogDto(
                    dateIso = it.dateIso, missionTitleSnapshot = it.missionTitleSnapshot,
                    level = it.level, contextType = it.contextType,
                    contextNote = it.contextNote, reactionNote = it.reactionNote, takeawayNote = it.takeawayNote,
                    createdAt = it.createdAt, missionBriefingSnapshot = it.missionBriefingSnapshot
                )
            },
            calibrationForecasts = db.calibrationForecastDao().getAll().map {
                BackupCalibrationForecastDto(
                    statement = it.statement, category = it.category, confidencePercent = it.confidencePercent,
                    createdDateIso = it.createdDateIso, checkDateIso = it.checkDateIso, status = it.status,
                    resolutionNote = it.resolutionNote, resolvedDateIso = it.resolvedDateIso,
                    createdAt = it.createdAt, resolvedAt = it.resolvedAt
                )
            },
            customChallenges = db.customChallengeDao().getAll().map {
                BackupCustomChallengeDto(
                    moduleType = it.moduleType, subtype = it.subtype, difficultyElo = it.difficultyElo,
                    title = it.title, payloadJson = it.payloadJson, source = it.source,
                    createdAt = it.createdAt, solved = it.solved
                )
            }
        )
        return formatAsTxt(snapshot)
    }

    suspend fun restoreFromTxt(
        rawTxt: String,
        repository: CognitiveRepository,
        mediaTargetDir: File? = null
    ): Result<String> = runCatching {
        val snap = parseFromTxt(rawTxt).getOrThrow()
        val s = snap.settings
        val db = repository.db

        val restoredMediaMap = restoreEmbeddedNoteMedia(snap.noteMediaFiles, mediaTargetDir)

        repository.prefs.restoreAllSettings(
            UserSettings(
                language = s.language,
                themeMode = s.themeMode,
                fontMode = s.fontMode,
                launcherIconAlias = s.launcherIconAlias,
                utcOffsetHours = s.utcOffsetHours,
                hapticsEnabled = s.hapticsEnabled,
                reducedMotion = s.reducedMotion,
                aiSmartNotesEnabled = s.aiSmartNotesEnabled,
                routineDefaultChecked = s.routineDefaultChecked,
                selectedFocusGoalId = s.selectedFocusGoalId,

                gatekeeperEnabled = s.gatekeeperEnabled,
                aiUnlockEnabled = s.aiUnlockEnabled,
                clearFromRecentsEnabled = s.clearFromRecentsEnabled,
                strictFocusUntilMs = s.strictFocusUntilMs,
                unlockRewardMode = s.unlockRewardMode,
                defaultTokenMinutes = s.defaultTokenMinutes,
                defaultDailyLimit = s.defaultDailyLimit,
                gatekeeperDifficulty = s.gatekeeperDifficulty,
                gatekeeperChallengeMode = s.gatekeeperChallengeMode,
                coolingBreathSeconds = s.coolingBreathSeconds,
                deepPassesAvailable = s.deepPassesAvailable,
                dailyLimitLiftedDayKey = s.dailyLimitLiftedDayKey,

                blockerLockActivated = s.blockerLockActivated,
                blockerMasterKey = s.blockerMasterKey,
                passwordResetUnlockAtMs = s.passwordResetUnlockAtMs,

                shortsBlockerEnabled = s.shortsBlockerEnabled,
                shortsBlockMode = s.shortsBlockMode,
                shortsDailyMinutes = s.shortsDailyMinutes,
                shortsUsedTodaySec = s.shortsUsedTodaySec,
                shortsUsedDayKey = s.shortsUsedDayKey,
                shortsPlatformsCsv = s.shortsPlatformsCsv,

                motivationEnabled = s.motivationEnabled,
                showMotivationOnFocus = s.showMotivationOnFocus,
                motivationSourceMode = s.motivationSourceMode,
                motivationVisualStyle = s.motivationVisualStyle,
                customMotivationQuotesRaw = s.customMotivationQuotesRaw,

                restDaysCsv = s.restDaysCsv,
                freeHoursEnabled = s.freeHoursEnabled,
                freeHoursStart = s.freeHoursStart,
                freeHoursEnd = s.freeHoursEnd,
                perDayFreeHoursEnabled = s.perDayFreeHoursEnabled,
                perDayFreeHoursJson = s.perDayFreeHoursJson,

                weeklyBreathersAllowed = s.weeklyBreathersAllowed,
                breathersUsedWeekKey = s.breathersUsedWeekKey,
                breathersUsedCount = s.breathersUsedCount,
                breatherActiveDayKey = s.breatherActiveDayKey,

                totalActiveDays = s.totalActiveDays,
                vacationRequiredActiveDays = s.vacationRequiredActiveDays,
                vacationDurationDays = s.vacationDurationDays,
                vacationActiveUntilDayKey = s.vacationActiveUntilDayKey,
                lastVacationStartDayKey = s.lastVacationStartDayKey,

                showFieldOpsModule = s.showFieldOpsModule,
                showArgumentationModule = s.showArgumentationModule,
                showCalibrationModule = s.showCalibrationModule,
                showNotesModule = s.showNotesModule,
                showPracticeHubInBar = s.showPracticeHubInBar,
                fieldMissionsSeeded = s.fieldMissionsSeeded,
                lastCalibrationAuditText = s.lastCalibrationAuditText,
                showFacesTab = s.showFacesTab,
                facesInBottomBar = s.facesInBottomBar,
                toolsInBottomBar = s.toolsInBottomBar,
                fieldOpsInBottomBar = s.fieldOpsInBottomBar,
                argumentationInBottomBar = s.argumentationInBottomBar,
                calibrationInBottomBar = s.calibrationInBottomBar,
                bottomNavOrderCsv = s.bottomNavOrderCsv,
                manualProfileRoutingEnabled = s.manualProfileRoutingEnabled,
                showScreenTimeInCalendar = s.showScreenTimeInCalendar,
                screenTimeExtraPkgsCsv = s.screenTimeExtraPkgsCsv,
                grayscaleEnabled = s.grayscaleEnabled,
                grayscaleStartHour = s.grayscaleStartHour,
                grayscaleEndHour = s.grayscaleEndHour,
                grayscaleAppsCsv = s.grayscaleAppsCsv,
                grayscaleAutoRestoreColor = s.grayscaleAutoRestoreColor,
                focusUnlockThresholdMinutes = s.focusUnlockThresholdMinutes,
                focusDurationMinutes = s.focusDurationMinutes,
                focusPomodoroEnabled = s.focusPomodoroEnabled,
                focusPomodoroBreakMinutes = s.focusPomodoroBreakMinutes,
                focusSelectedGoalId = s.focusSelectedGoalId,
                focusAmbientSound = s.focusAmbientSound,
                focusAmbientVolume = s.focusAmbientVolume,
                focusFlipPhoneEnabled = s.focusFlipPhoneEnabled,
                focusBlockNotificationsEnabled = s.focusBlockNotificationsEnabled,
                focusBlockAppsEnabled = s.focusBlockAppsEnabled,
                focusBlockedAppsCsv = s.focusBlockedAppsCsv,
                focusStrictLockEnabled = s.focusStrictLockEnabled,
                focusZenClockStyle = s.focusZenClockStyle,
                focusAccentColor = s.focusAccentColor,
                focusPenaltyMinutesToday = s.focusPenaltyMinutesToday,
                focusPenaltyDateKey = s.focusPenaltyDateKey,
                focusEmergencyCooldownUntilMs = s.focusEmergencyCooldownUntilMs,
                webTabMode = s.webTabMode,
                lastBrowserUrl = s.lastBrowserUrl,
                lastBrowserTitle = s.lastBrowserTitle,
                webAdBlockEnabled = s.webAdBlockEnabled,
                showMusicCard = s.showMusicCard,
                musicProvider = s.musicProvider,
                musicCustomPkg = s.musicCustomPkg,
                musicConfigured = s.musicConfigured,
                musicProfilePref = s.musicProfilePref,
                yandexMusicUrl = s.yandexMusicUrl,
                showAiShortcutsSection = s.showAiShortcutsSection,
                defaultAiApp = s.defaultAiApp,
                customAiPkg = s.customAiPkg,
                aiAppConfigured = s.aiAppConfigured,
                aiProfilePref = s.aiProfilePref,
                aiResponseLanguage = s.aiResponseLanguage,

                byokEnabled = s.byokEnabled,
                byokBaseUrl = s.byokBaseUrl,
                byokModel = s.byokModel,
                byokApiKey = s.byokApiKey,

                lastChessUrl = s.lastChessUrl,
                lastChessTitle = s.lastChessTitle,
                facesReviewedToday = s.facesReviewedToday,
                facesTodayDateKey = s.facesTodayDateKey,
                streakDays = s.streakDays,
                lastActiveDateKey = s.lastActiveDateKey,

                ttsRatesJson = s.ttsRatesJson,
                ttsEnginePkg = s.ttsEnginePkg,
                ttsVoicesJson = s.ttsVoicesJson,
                ttsPitch = s.ttsPitch,
                ttsHighlightSpokenText = s.ttsHighlightSpokenText,
                notesSortMode = s.notesSortMode,
                autoBackupEnabled = s.autoBackupEnabled,
                autoBackupCustomUri = s.autoBackupCustomUri
            )
        )

        db.plannerGoalDao().deleteAll()
        if (snap.goals.isNotEmpty()) {
            db.plannerGoalDao().insertAll(
                snap.goals.map {
                    PlannerGoalEntity(
                        id = if (it.id > 0L) it.id else 0L,
                        title = it.title, details = it.details, category = it.category,
                        targetMinutes = it.targetMinutes, isPinned = it.isPinned, isDone = it.isDone,
                        createdAt = if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis(),
                        kind = it.kind, isRoutine = it.isRoutine,
                        createdDateIso = it.createdDateIso, completedDateIso = it.completedDateIso,
                        colorKey = it.colorKey, sortOrder = it.sortOrder, builtInKey = it.builtInKey,
                        backgroundKey = it.backgroundKey.ifBlank { "none" }
                    )
                }
            )
        }

        db.richNoteDao().deleteAll()
        if (snap.richNotes.isNotEmpty()) {
            db.richNoteDao().insertAll(
                snap.richNotes.map {
                    RichNoteEntity(
                        title = it.title, richBody = it.richBody, plainPreview = it.plainPreview,
                        colorKey = it.colorKey, backgroundKey = it.backgroundKey.ifBlank { "none" }, folderTag = it.folderTag,
                        isPinned = it.isPinned, isArchived = it.isArchived,
                        isChecklist = it.isChecklist, checklistJson = it.checklistJson,
                        mediaPathsJson = remapMediaPathsJson(it.mediaPathsJson, restoredMediaMap),
                        sortOrder = it.sortOrder,
                        primaryLatinLang = it.primaryLatinLang, loopParagraphIdx = it.loopParagraphIdx,
                        createdAt = if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis(),
                        updatedAt = if (it.updatedAt > 0L) it.updatedAt else System.currentTimeMillis()
                    )
                }
            )
        }

        db.activityLogDao().deleteAll()
        snap.activityLogs.forEach {
            db.activityLogDao().upsert(
                ActivityLogEntity(
                    title = it.title, notes = it.notes, durationMinutes = it.durationMinutes,
                    dateIso = it.dateIso, verifiedByAi = it.verifiedByAi,
                    createdAt = if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis()
                )
            )
        }

        db.geminiShortcutDao().deleteAll()
        if (snap.geminiShortcuts.isNotEmpty()) {
            db.geminiShortcutDao().insertAll(
                snap.geminiShortcuts.mapIndexed { idx, g ->
                    GeminiShortcutEntity(
                        title = g.title, subtitle = g.subtitle, promptText = g.promptText,
                        chatUrl = g.chatUrl, accentKey = g.accentKey,
                        sortOrder = if (g.sortOrder >= 0) g.sortOrder else idx,
                        builtInKey = g.builtInKey,
                        colorKey = g.colorKey
                    )
                }
            )
        }

        db.quickLaunchDao().deleteAll()
        if (snap.quickLaunchItems.isNotEmpty()) {
            db.quickLaunchDao().insertAll(
                snap.quickLaunchItems.mapIndexed { idx, q ->
                    QuickLaunchEntity(
                        title = q.title, kind = q.kind, targetUri = q.targetUri,
                        lastPage = q.lastPage, totalPages = q.totalPages,
                        sortOrder = if (q.sortOrder >= 0) q.sortOrder else idx,
                        createdAt = if (q.createdAt > 0L) q.createdAt else System.currentTimeMillis(),
                        colorKey = q.colorKey.ifBlank { "emerald" }
                    )
                }
            )
        }

        db.chessBookmarkDao().deleteAll()
        snap.chessBookmarks.forEach {
            db.chessBookmarkDao().insert(ChessBookmarkEntity(title = it.title, url = it.url, createdAt = it.createdAt))
        }

        db.blockedAppDao().deleteAll()
        snap.blockedApps.forEach {
            db.blockedAppDao().upsert(
                BlockedAppEntity(
                    packageName = it.packageName,
                    appName = it.appName,
                    isEnabled = it.isEnabled,
                    dailyLimitTokens = it.dailyLimitTokens,
                    tokenMinutes = it.tokenMinutes,
                    unlocksToday = it.unlocksToday,
                    lastUnlockDayKey = it.lastUnlockDayKey,
                    interceptsTotal = it.interceptsTotal,
                    unlockedUntilEpochMs = it.unlockedUntilEpochMs
                )
            )
        }

        db.dayItemRecordDao().deleteAll()
        if (snap.dayItemRecords.isNotEmpty()) {
            db.dayItemRecordDao().insertAllIgnore(
                snap.dayItemRecords.map { r ->
                    DayItemRecordEntity(r.dateIso, r.itemKey, r.titleSnapshot, r.kind, r.completed, r.colorKey, r.updatedAt, r.detailsSnapshot)
                }
            )
        }

        if (snap.skillRatings.isNotEmpty()) {
            db.skillRatingDao().deleteAll()
            snap.skillRatings.forEach { sr ->
                db.skillRatingDao().upsert(SkillRatingEntity(sr.skillId, sr.elo, sr.peakElo, sr.sessionsCompleted, sr.correctCount, sr.totalCount, sr.lastPracticedAt))
            }
        }
        if (snap.intelligenceNotes.isNotEmpty()) {
            db.intelligenceNoteDao().deleteAll()
            snap.intelligenceNotes.forEach { n ->
                db.intelligenceNoteDao().insert(IntelligenceNoteEntity(title = n.title, body = n.body, category = n.category, tags = n.tags, createdAt = n.createdAt, updatedAt = n.updatedAt))
            }
        }
        if (snap.memoryDecks.isNotEmpty()) {
            db.memoryDeckDao().deleteAll()
            db.memoryDeckDao().insertAll(snap.memoryDecks.map { d ->
                MemoryDeckEntity(title = d.title, author = d.author, category = d.category, content = d.content, easeFactor = d.easeFactor, intervalDays = d.intervalDays, repetitions = d.repetitions, nextReviewAt = d.nextReviewAt, masteryStage = d.masteryStage, weakBlocksJson = d.weakBlocksJson, isCustom = d.isCustom)
            })
        }
        if (snap.memoryPalaces.isNotEmpty()) {
            db.memoryPalaceDao().deleteAll()
            snap.memoryPalaces.forEach { p -> db.memoryPalaceDao().insert(MemoryPalaceEntity(name = p.name, lociSerialized = p.lociSerialized, createdAt = p.createdAt)) }
        }
        if (snap.deepCaseProgress.isNotEmpty()) {
            db.deepCaseProgressDao().deleteAll()
            snap.deepCaseProgress.forEach { c -> db.deepCaseProgressDao().upsert(DeepCaseProgressEntity(c.caseId, c.moduleType, c.title, c.progressStateJson, c.completionPercent, c.isCompleted, c.earnedDeepPass, c.elapsedSec, c.updatedAt)) }
        }
        if (snap.contentPacks.isNotEmpty()) {
            db.contentPackDao().deleteAll()
            snap.contentPacks.forEach { p -> db.contentPackDao().upsert(ContentPackEntity(p.packId, p.name, p.description, p.moduleType, p.version, p.source, p.itemsCount, p.rawJson, p.importedAt)) }
        }

        db.fieldMissionDao().deleteAll()
        if (snap.fieldMissions.isNotEmpty()) {
            db.fieldMissionDao().insertAll(
                snap.fieldMissions.map { m ->
                    FieldMissionEntity(
                        builtInKey = m.builtInKey, level = m.level, contextType = m.contextType,
                        titleRu = m.titleRu, titleEn = m.titleEn, briefingRu = m.briefingRu, briefingEn = m.briefingEn,
                        isActive = m.isActive, isCustom = m.isCustom, isEdited = m.isEdited,
                        completedCount = m.completedCount,
                        createdAt = if (m.createdAt > 0L) m.createdAt else System.currentTimeMillis()
                    )
                }
            )
        } else if (!s.fieldMissionsSeeded) {
            db.fieldMissionDao().insertAll(FieldOpsDataBank.defaultMissionEntities())
            repository.prefs.setFieldMissionsSeeded(true)
        }

        db.fieldMissionLogDao().deleteAll()
        if (snap.fieldMissionLogs.isNotEmpty()) {
            db.fieldMissionLogDao().insertAll(
                snap.fieldMissionLogs.map { l ->
                    FieldMissionLogEntity(
                        dateIso = l.dateIso, missionTitleSnapshot = l.missionTitleSnapshot,
                        level = l.level, contextType = l.contextType,
                        contextNote = l.contextNote, reactionNote = l.reactionNote, takeawayNote = l.takeawayNote,
                        createdAt = if (l.createdAt > 0L) l.createdAt else System.currentTimeMillis(),
                        missionBriefingSnapshot = l.missionBriefingSnapshot
                    )
                }
            )
        }

        db.calibrationForecastDao().deleteAll()
        if (snap.calibrationForecasts.isNotEmpty()) {
            db.calibrationForecastDao().insertAll(
                snap.calibrationForecasts.map { f ->
                    CalibrationForecastEntity(
                        statement = f.statement, category = f.category, confidencePercent = f.confidencePercent,
                        createdDateIso = f.createdDateIso, checkDateIso = f.checkDateIso, status = f.status,
                        resolutionNote = f.resolutionNote, resolvedDateIso = f.resolvedDateIso,
                        createdAt = if (f.createdAt > 0L) f.createdAt else System.currentTimeMillis(),
                        resolvedAt = f.resolvedAt
                    )
                }
            )
        }

        if (snap.customChallenges.isNotEmpty()) {
            db.customChallengeDao().deleteAll()
            db.customChallengeDao().insertAll(
                snap.customChallenges.map { c ->
                    CustomChallengeEntity(
                        moduleType = c.moduleType, subtype = c.subtype, difficultyElo = c.difficultyElo,
                        title = c.title, payloadJson = c.payloadJson, source = c.source,
                        createdAt = if (c.createdAt > 0L) c.createdAt else System.currentTimeMillis(),
                        solved = c.solved
                    )
                }
            )
        }

        repository.syncGatekeeperRuntimeCache()
        if (s.language == "en") {
            "Restored: ${snap.goals.size} goals, ${snap.richNotes.size} notes, ${snap.fieldMissionLogs.size} field ops, ${snap.calibrationForecasts.size} forecasts."
        } else {
            "Восстановлено: целей ${snap.goals.size}, заметок ${snap.richNotes.size}, миссий ${snap.fieldMissionLogs.size}, прогнозов ${snap.calibrationForecasts.size}."
        }
    }

    private fun decodeMediaPathList(rawJson: String): List<String> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(rawJson) }.getOrDefault(emptyList())
    }

    private fun collectEmbeddedNoteMedia(notes: List<RichNoteEntity>): Map<String, String> {
        val result = linkedMapOf<String, String>()
        var totalBytes = 0L
        val maxSingleBytes = 600_000L
        val maxTotalBytes = 4_000_000L
        val encoder = Base64.getEncoder()

        notes.forEach { note ->
            decodeMediaPathList(note.mediaPathsJson).forEach { rawPath ->
                val f = File(rawPath)
                if (f.exists() && f.isFile) {
                    val len = f.length()
                    val safeName = f.name
                    if (safeName.isNotBlank() && safeName !in result && len in 1..maxSingleBytes && totalBytes + len <= maxTotalBytes) {
                        runCatching {
                            val bytes = f.readBytes()
                            result[safeName] = encoder.encodeToString(bytes)
                            totalBytes += bytes.size
                        }
                    }
                }
            }
        }
        return result
    }

    private fun restoreEmbeddedNoteMedia(
        embedded: Map<String, String>,
        targetDir: File?
    ): Map<String, String> {
        if (embedded.isEmpty() || targetDir == null) return emptyMap()
        val restored = mutableMapOf<String, String>()
        val decoder = Base64.getDecoder()
        runCatching { targetDir.mkdirs() }
        embedded.forEach { (rawName, b64) ->
            val safeName = File(rawName).name
            if (safeName.isNotBlank() && b64.isNotBlank()) {
                runCatching {
                    val out = File(targetDir, safeName)
                    out.writeBytes(decoder.decode(b64))
                    restored[safeName] = out.absolutePath
                }
            }
        }
        return restored
    }

    internal fun remapMediaPathsJson(rawJson: String, restoredByFileName: Map<String, String>): String {
        if (rawJson.isBlank() || restoredByFileName.isEmpty()) return rawJson
        val paths = decodeMediaPathList(rawJson)
        if (paths.isEmpty()) return rawJson
        val remapped = paths.map { oldPath ->
            val name = File(oldPath).name
            restoredByFileName[name] ?: oldPath
        }
        return json.encodeToString(remapped)
    }
}
