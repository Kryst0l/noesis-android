package com.noesis.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "skill_ratings")
data class SkillRatingEntity(
    @PrimaryKey val skillId: String,
    val elo: Int = 1150,
    val peakElo: Int = 1150,
    val sessionsCompleted: Int = 0,
    val correctCount: Int = 0,
    val totalCount: Int = 0,
    val lastPracticedAt: Long = 0L
)

@Entity(tableName = "training_sessions")
data class TrainingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val skillId: String,
    val mode: String,
    val eloBefore: Int,
    val eloAfter: Int,
    val score: Int,
    val maxScore: Int,
    val durationSec: Int,
    val hintsUsed: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
    val dailyLimitTokens: Int = 4,
    val tokenMinutes: Int = 20,
    val unlocksToday: Int = 0,
    val lastUnlockDayKey: String = "",
    val interceptsTotal: Int = 0,
    val unlockedUntilEpochMs: Long = 0L
)

@Entity(tableName = "gatekeeper_events")
data class GatekeeperEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val action: String, // INTERCEPTED, UNLOCKED, RESISTED, AI_REJECTED, DEEP_PASS_USED
    val challengeSkill: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Editable To-Do / Desires / Goals list (e.g., "Начать учить программирование", "Изучать английский").
 * Automatically offered inside the YouTube blocker as Proof-of-Work choices!
 */
@Entity(tableName = "planner_goals")
data class PlannerGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val details: String = "",
    val category: String = "Развитие",
    val targetMinutes: Int = 37,
    val isPinned: Boolean = false,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val kind: String = "ASPIRATION", // "DAILY" (быстрые дела на день) or "ASPIRATION" (цели / рутина)
    val isRoutine: Boolean = false,  // true = рутина (холодный душ, ортолинзы) — НЕ разблокирует YouTube
    val createdDateIso: String = "",
    val completedDateIso: String = "",
    val colorKey: String = "blue",
    val sortOrder: Int = 0,
    val builtInKey: String = "",
    val backgroundKey: String = "none"
)

/**
 * Google Keep-style rich-text note with unlimited body length and per-note TTS preferences.
 */
@Entity(tableName = "rich_notes")
data class RichNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val richBody: String = "",        // Unlimited plain or JSON-encoded RichTextDoc
    val plainPreview: String = "",    // Fast 240-char preview for smooth scrolling
    val colorKey: String = "default", // Google Keep 12 colour keys + legacy aliases
    val folderTag: String = "",
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val primaryLatinLang: String = "en", // en, fr, es, de, it
    val loopParagraphIdx: Int = -1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val backgroundKey: String = "none", // none, twilight_city, night_peaks, calm_waves, warm_dunes, starry_sky, minimal_grid
    val isArchived: Boolean = false,
    val isChecklist: Boolean = false,
    val checklistJson: String = "",
    val mediaPathsJson: String = ""
)

/**
 * Permanent per-day snapshot of completed daily tasks and daily routines (done OR missed).
 * Deleting a goal or routine from `planner_goals` never erases historical Calendar records.
 */
@Entity(
    tableName = "day_item_records",
    primaryKeys = ["dateIso", "itemKey"]
)
data class DayItemRecordEntity(
    val dateIso: String,
    val itemKey: String,        // "routine_<id>", "daily_<id>", "field_op_<logId>", or "screen_time_summary"
    val titleSnapshot: String,
    val kind: String,           // "ROUTINE", "DAILY", "FIELD_OP", or "SCREEN_TIME"
    val completed: Boolean,     // true = done, false = missed (routines)
    val colorKey: String = "blue",
    val updatedAt: Long = System.currentTimeMillis(),
    val detailsSnapshot: String = ""
)

@Entity(tableName = "quick_launch_items")
data class QuickLaunchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val kind: String, // "PDF", "APP", "LINK"
    val targetUri: String, // content:// URI for PDF, "pkg|work" or "pkg|personal" for APP, URL for LINK
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val colorKey: String = "emerald"
)

/**
 * Dated Activity Notebook ("позавчера изучал английский 1 час").
 */
@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val durationMinutes: Int = 30,
    val dateIso: String, // YYYY-MM-DD in user's chosen UTC offset
    val verifiedByAi: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Customizable launch buttons to open the Gemini app (or a specific Gemini chat URL!)
 * with a pre-copied tailored prompt.
 */
@Entity(tableName = "gemini_shortcuts")
data class GeminiShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val promptText: String,
    val chatUrl: String = "", // Optional specific Gemini chat link: https://gemini.google.com/app/...
    val accentKey: String = "strategy", // strategy, cyber, eq, chess, memory, focus
    val sortOrder: Int = 0,
    val builtInKey: String = "",
    val colorKey: String = ""
)

/**
 * Saved bookmarks for in-app Chess Web Academy (Lichess / Listudy / Chess.com).
 */
@Entity(tableName = "chess_bookmarks")
data class ChessBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "deep_case_progress")
data class DeepCaseProgressEntity(
    @PrimaryKey val caseId: String,
    val moduleType: String,
    val title: String,
    val progressStateJson: String = "{}",
    val completionPercent: Int = 0,
    val isCompleted: Boolean = false,
    val earnedDeepPass: Boolean = false,
    val elapsedSec: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "content_packs")
data class ContentPackEntity(
    @PrimaryKey val packId: String,
    val name: String,
    val description: String,
    val moduleType: String,
    val version: String = "1.0",
    val source: String = "FILE_IMPORT",
    val itemsCount: Int = 0,
    val rawJson: String,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_decks")
data class MemoryDeckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(tableName = "memory_palaces")
data class MemoryPalaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val lociSerialized: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "opening_progress")
data class ChessOpeningProgressEntity(
    @PrimaryKey val openingId: String,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val nextReviewAt: Long = 0L,
    val masteredCount: Int = 0
)

@Entity(tableName = "intelligence_notes")
data class IntelligenceNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String,
    val tags: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_challenges")
data class CustomChallengeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val moduleType: String,
    val subtype: String,
    val difficultyElo: Int = 1300,
    val title: String,
    val payloadJson: String,
    val source: String = "BYOK",
    val createdAt: Long = System.currentTimeMillis(),
    val solved: Boolean = false
)

/**
 * Editable real-world Field Ops mission template (bilingual RU/EN, 3 difficulty levels x 3 contexts).
 */
@Entity(tableName = "field_missions")
data class FieldMissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val builtInKey: String = "",
    val level: Int = 1,                 // 1 = OBSERVE, 2 = MICRO, 3 = DYNAMICS
    val contextType: String = "LIVE",   // "LIVE", "TEXT", "SELF"
    val titleRu: String,
    val titleEn: String,
    val briefingRu: String,
    val briefingEn: String,
    val isActive: Boolean = false,
    val isCustom: Boolean = false,
    val isEdited: Boolean = false,
    val completedCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Permanent debrief log for completed Field Ops missions (survives template edits or deletions forever).
 */
@Entity(tableName = "field_mission_logs")
data class FieldMissionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val missionTitleSnapshot: String,
    val level: Int = 1,
    val contextType: String = "LIVE",
    val contextNote: String = "",
    val reactionNote: String = "",
    val takeawayNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val missionBriefingSnapshot: String = ""
)

/**
 * Forecast Calibration entry with confidence 50..99% and Brier-score resolution tracking.
 */
@Entity(tableName = "calibration_forecasts")
data class CalibrationForecastEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val statement: String,
    val category: String = "PEOPLE",      // "PEOPLE", "DEALS", "EVENTS", "SELF"
    val confidencePercent: Int = 70,      // 50..99
    val createdDateIso: String,
    val checkDateIso: String,
    val status: String = "PENDING",       // "PENDING", "HAPPENED", "DID_NOT_HAPPEN", "CANCELED"
    val resolutionNote: String = "",
    val resolvedDateIso: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long = 0L
)
