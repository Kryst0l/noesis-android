package com.noesis.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SkillRatingDao {
    @Query("SELECT * FROM skill_ratings")
    fun observeAll(): Flow<List<SkillRatingEntity>>

    @Query("SELECT * FROM skill_ratings")
    suspend fun getAll(): List<SkillRatingEntity>

    @Query("SELECT * FROM skill_ratings WHERE skillId = :skillId")
    suspend fun getById(skillId: String): SkillRatingEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<SkillRatingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SkillRatingEntity)

    @Query("DELETE FROM skill_ratings")
    suspend fun deleteAll()
}

@Dao
interface TrainingSessionDao {
    @Query("SELECT * FROM training_sessions ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<TrainingSessionEntity>>

    @Query("SELECT * FROM training_sessions ORDER BY timestamp DESC")
    suspend fun getAll(): List<TrainingSessionEntity>

    @Insert
    suspend fun insert(session: TrainingSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TrainingSessionEntity>)

    @Query("DELETE FROM training_sessions")
    suspend fun deleteAll()
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY isEnabled DESC, appName ASC")
    fun observeAll(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_apps WHERE isEnabled = 1")
    suspend fun getEnabled(): List<BlockedAppEntity>

    @Query("SELECT * FROM blocked_apps")
    suspend fun getAll(): List<BlockedAppEntity>

    @Query("DELETE FROM blocked_apps")
    suspend fun deleteAll()

    @Query("SELECT * FROM blocked_apps WHERE packageName = :pkg")
    suspend fun getByPackage(pkg: String): BlockedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: BlockedAppEntity)

    @Delete
    suspend fun delete(app: BlockedAppEntity)
}

@Dao
interface GatekeeperEventDao {
    @Query("SELECT * FROM gatekeeper_events ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<GatekeeperEventEntity>>

    @Query("SELECT COUNT(*) FROM gatekeeper_events WHERE action = :action")
    fun observeCountByAction(action: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM gatekeeper_events WHERE action = 'INTERCEPTED'")
    fun observeTotalIntercepts(): Flow<Int>

    @Insert
    suspend fun insert(event: GatekeeperEventEntity): Long
}

@Dao
interface PlannerGoalDao {
    @Query("SELECT * FROM planner_goals ORDER BY isDone ASC, sortOrder ASC, isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<PlannerGoalEntity>>

    @Query("SELECT * FROM planner_goals WHERE kind = 'ASPIRATION' AND isRoutine = 0 AND isDone = 0 ORDER BY sortOrder ASC, isPinned DESC, createdAt DESC")
    suspend fun getActive(): List<PlannerGoalEntity>

    @Query("SELECT * FROM planner_goals ORDER BY isDone ASC, sortOrder ASC, isPinned DESC, createdAt DESC")
    suspend fun getAll(): List<PlannerGoalEntity>

    @Query("UPDATE planner_goals SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

    @Query("DELETE FROM planner_goals")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM planner_goals")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: PlannerGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(goals: List<PlannerGoalEntity>)

    @Delete
    suspend fun delete(goal: PlannerGoalEntity)
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs ORDER BY dateIso DESC, createdAt DESC")
    fun observeAll(): Flow<List<ActivityLogEntity>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM activity_logs WHERE dateIso = :dateIso")
    fun observeMinutesForDate(dateIso: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM activity_logs WHERE dateIso = :dateIso")
    suspend fun getMinutesForDate(dateIso: String): Int

    @Query("UPDATE activity_logs SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String)

    @Query("SELECT * FROM activity_logs ORDER BY dateIso DESC, createdAt DESC")
    suspend fun getAll(): List<ActivityLogEntity>

    @Query("DELETE FROM activity_logs")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: ActivityLogEntity): Long

    @Delete
    suspend fun delete(log: ActivityLogEntity)
}

@Dao
interface GeminiShortcutDao {
    @Query("SELECT * FROM gemini_shortcuts ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<GeminiShortcutEntity>>

    @Query("SELECT COUNT(*) FROM gemini_shortcuts")
    suspend fun count(): Int

    @Query("SELECT * FROM gemini_shortcuts ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<GeminiShortcutEntity>

    @Query("UPDATE gemini_shortcuts SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

    @Query("DELETE FROM gemini_shortcuts")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(shortcut: GeminiShortcutEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(shortcuts: List<GeminiShortcutEntity>)

    @Delete
    suspend fun delete(shortcut: GeminiShortcutEntity)
}

@Dao
interface ChessBookmarkDao {
    @Query("SELECT * FROM chess_bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ChessBookmarkEntity>>

    @Query("SELECT * FROM chess_bookmarks ORDER BY createdAt DESC")
    suspend fun getAll(): List<ChessBookmarkEntity>

    @Query("DELETE FROM chess_bookmarks")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: ChessBookmarkEntity): Long

    @Delete
    suspend fun delete(bookmark: ChessBookmarkEntity)
}

@Dao
interface DeepCaseProgressDao {
    @Query("SELECT * FROM deep_case_progress ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DeepCaseProgressEntity>>

    @Query("SELECT * FROM deep_case_progress WHERE isCompleted = 0 AND completionPercent > 0 ORDER BY updatedAt DESC LIMIT 5")
    fun observeInProgress(): Flow<List<DeepCaseProgressEntity>>

    @Query("SELECT * FROM deep_case_progress WHERE caseId = :caseId")
    suspend fun getById(caseId: String): DeepCaseProgressEntity?

    @Query("SELECT * FROM deep_case_progress ORDER BY updatedAt DESC")
    suspend fun getAll(): List<DeepCaseProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DeepCaseProgressEntity)

    @Query("DELETE FROM deep_case_progress WHERE caseId = :caseId")
    suspend fun deleteById(caseId: String)

    @Query("DELETE FROM deep_case_progress")
    suspend fun deleteAll()
}

@Dao
interface ContentPackDao {
    @Query("SELECT * FROM content_packs ORDER BY importedAt DESC")
    fun observeAll(): Flow<List<ContentPackEntity>>

    @Query("SELECT * FROM content_packs ORDER BY importedAt DESC")
    suspend fun getAll(): List<ContentPackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: ContentPackEntity)

    @Delete
    suspend fun delete(pack: ContentPackEntity)

    @Query("DELETE FROM content_packs")
    suspend fun deleteAll()
}

@Dao
interface MemoryDeckDao {
    @Query("SELECT * FROM memory_decks ORDER BY nextReviewAt ASC, id ASC")
    fun observeAll(): Flow<List<MemoryDeckEntity>>

    @Query("SELECT * FROM memory_decks ORDER BY id ASC")
    suspend fun getAll(): List<MemoryDeckEntity>

    @Query("SELECT COUNT(*) FROM memory_decks")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM memory_decks WHERE nextReviewAt <= :nowMs")
    fun observeDueCount(nowMs: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(deck: MemoryDeckEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(decks: List<MemoryDeckEntity>)

    @Update
    suspend fun update(deck: MemoryDeckEntity)

    @Delete
    suspend fun delete(deck: MemoryDeckEntity)

    @Query("DELETE FROM memory_decks")
    suspend fun deleteAll()
}

@Dao
interface MemoryPalaceDao {
    @Query("SELECT * FROM memory_palaces ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryPalaceEntity>>

    @Query("SELECT * FROM memory_palaces ORDER BY createdAt DESC")
    suspend fun getAll(): List<MemoryPalaceEntity>

    @Query("SELECT COUNT(*) FROM memory_palaces")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(palace: MemoryPalaceEntity): Long

    @Delete
    suspend fun delete(palace: MemoryPalaceEntity)

    @Query("DELETE FROM memory_palaces")
    suspend fun deleteAll()
}

@Dao
interface ChessOpeningProgressDao {
    @Query("SELECT * FROM opening_progress")
    fun observeAll(): Flow<List<ChessOpeningProgressEntity>>

    @Query("SELECT * FROM opening_progress")
    suspend fun getAll(): List<ChessOpeningProgressEntity>

    @Query("SELECT * FROM opening_progress WHERE openingId = :id")
    suspend fun getById(id: String): ChessOpeningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ChessOpeningProgressEntity)

    @Query("DELETE FROM opening_progress")
    suspend fun deleteAll()
}

@Dao
interface IntelligenceNoteDao {
    @Query("SELECT * FROM intelligence_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<IntelligenceNoteEntity>>

    @Query("SELECT * FROM intelligence_notes ORDER BY updatedAt DESC")
    suspend fun getAll(): List<IntelligenceNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: IntelligenceNoteEntity): Long

    @Delete
    suspend fun delete(note: IntelligenceNoteEntity)

    @Query("DELETE FROM intelligence_notes")
    suspend fun deleteAll()
}

@Dao
interface CustomChallengeDao {
    @Query("SELECT * FROM custom_challenges ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomChallengeEntity>>

    @Query("SELECT * FROM custom_challenges WHERE moduleType = :moduleType ORDER BY createdAt DESC")
    fun observeByModule(moduleType: String): Flow<List<CustomChallengeEntity>>

    @Query("SELECT * FROM custom_challenges ORDER BY createdAt DESC")
    suspend fun getAll(): List<CustomChallengeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(challenge: CustomChallengeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(challenges: List<CustomChallengeEntity>)

    @Delete
    suspend fun delete(challenge: CustomChallengeEntity)

    @Query("DELETE FROM custom_challenges")
    suspend fun deleteAll()
}

@Dao
interface QuickLaunchDao {
    @Query("SELECT * FROM quick_launch_items ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<QuickLaunchEntity>>

    @Query("SELECT * FROM quick_launch_items ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<QuickLaunchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: QuickLaunchEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<QuickLaunchEntity>)

    @Query("UPDATE quick_launch_items SET lastPage = :page, totalPages = :total WHERE id = :id")
    suspend fun updatePdfProgress(id: Long, page: Int, total: Int)

    @Query("UPDATE quick_launch_items SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

    @Delete
    suspend fun delete(item: QuickLaunchEntity)

    @Query("DELETE FROM quick_launch_items")
    suspend fun deleteAll()
}

@Dao
interface DayItemRecordDao {
    @Query("SELECT * FROM day_item_records ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAll(): Flow<List<DayItemRecordEntity>>

    @Query("SELECT * FROM day_item_records ORDER BY dateIso DESC, updatedAt DESC")
    suspend fun getAll(): List<DayItemRecordEntity>

    @Query("SELECT * FROM day_item_records WHERE dateIso = :dateIso")
    suspend fun getForDate(dateIso: String): List<DayItemRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DayItemRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(records: List<DayItemRecordEntity>)

    @Query("DELETE FROM day_item_records WHERE dateIso = :dateIso AND itemKey = :itemKey")
    suspend fun deleteRecord(dateIso: String, itemKey: String)

    @Query("DELETE FROM day_item_records")
    suspend fun deleteAll()
}

@Dao
interface RichNoteDao {
    @Query("SELECT * FROM rich_notes ORDER BY isPinned DESC, sortOrder ASC, updatedAt DESC")
    fun observeAll(): Flow<List<RichNoteEntity>>

    @Query("SELECT * FROM rich_notes ORDER BY isPinned DESC, sortOrder ASC, updatedAt DESC")
    suspend fun getAll(): List<RichNoteEntity>

    @Query("SELECT * FROM rich_notes WHERE id = :id")
    suspend fun getById(id: Long): RichNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: RichNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<RichNoteEntity>)

    @Delete
    suspend fun delete(note: RichNoteEntity)

    @Query("DELETE FROM rich_notes")
    suspend fun deleteAll()
}

@Dao
interface FieldMissionDao {
    @Query("SELECT * FROM field_missions ORDER BY isActive DESC, level ASC, id ASC")
    fun observeAll(): Flow<List<FieldMissionEntity>>

    @Query("SELECT * FROM field_missions ORDER BY level ASC, id ASC")
    suspend fun getAll(): List<FieldMissionEntity>

    @Query("SELECT COUNT(*) FROM field_missions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mission: FieldMissionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(missions: List<FieldMissionEntity>)

    @Query("UPDATE field_missions SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE field_missions SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Delete
    suspend fun delete(mission: FieldMissionEntity)

    @Query("DELETE FROM field_missions WHERE isCustom = 0")
    suspend fun deleteBuiltIns()

    @Query("DELETE FROM field_missions")
    suspend fun deleteAll()
}

@Dao
interface FieldMissionLogDao {
    @Query("SELECT * FROM field_mission_logs ORDER BY dateIso DESC, createdAt DESC")
    fun observeAll(): Flow<List<FieldMissionLogEntity>>

    @Query("SELECT * FROM field_mission_logs ORDER BY dateIso DESC, createdAt DESC")
    suspend fun getAll(): List<FieldMissionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: FieldMissionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<FieldMissionLogEntity>)

    @Delete
    suspend fun delete(log: FieldMissionLogEntity)

    @Query("DELETE FROM field_mission_logs")
    suspend fun deleteAll()
}

@Dao
interface CalibrationForecastDao {
    @Query("SELECT * FROM calibration_forecasts ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END ASC, checkDateIso ASC, createdAt DESC")
    fun observeAll(): Flow<List<CalibrationForecastEntity>>

    @Query("SELECT * FROM calibration_forecasts ORDER BY createdAt DESC")
    suspend fun getAll(): List<CalibrationForecastEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CalibrationForecastEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CalibrationForecastEntity>)

    @Delete
    suspend fun delete(item: CalibrationForecastEntity)

    @Query("DELETE FROM calibration_forecasts")
    suspend fun deleteAll()
}
