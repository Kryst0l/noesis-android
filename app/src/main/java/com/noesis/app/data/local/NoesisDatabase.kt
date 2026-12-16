package com.noesis.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SkillRatingEntity::class,
        TrainingSessionEntity::class,
        BlockedAppEntity::class,
        GatekeeperEventEntity::class,
        PlannerGoalEntity::class,
        ActivityLogEntity::class,
        GeminiShortcutEntity::class,
        ChessBookmarkEntity::class,
        DeepCaseProgressEntity::class,
        ContentPackEntity::class,
        MemoryDeckEntity::class,
        MemoryPalaceEntity::class,
        ChessOpeningProgressEntity::class,
        IntelligenceNoteEntity::class,
        CustomChallengeEntity::class,
        QuickLaunchEntity::class,
        DayItemRecordEntity::class,
        RichNoteEntity::class,
        FieldMissionEntity::class,
        FieldMissionLogEntity::class,
        CalibrationForecastEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class NoesisDatabase : RoomDatabase() {
    abstract fun skillRatingDao(): SkillRatingDao
    abstract fun trainingSessionDao(): TrainingSessionDao
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun gatekeeperEventDao(): GatekeeperEventDao
    abstract fun plannerGoalDao(): PlannerGoalDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun geminiShortcutDao(): GeminiShortcutDao
    abstract fun chessBookmarkDao(): ChessBookmarkDao
    abstract fun deepCaseProgressDao(): DeepCaseProgressDao
    abstract fun contentPackDao(): ContentPackDao
    abstract fun memoryDeckDao(): MemoryDeckDao
    abstract fun memoryPalaceDao(): MemoryPalaceDao
    abstract fun chessOpeningProgressDao(): ChessOpeningProgressDao
    abstract fun intelligenceNoteDao(): IntelligenceNoteDao
    abstract fun customChallengeDao(): CustomChallengeDao
    abstract fun quickLaunchDao(): QuickLaunchDao
    abstract fun dayItemRecordDao(): DayItemRecordDao
    abstract fun richNoteDao(): RichNoteDao
    abstract fun fieldMissionDao(): FieldMissionDao
    abstract fun fieldMissionLogDao(): FieldMissionLogDao
    abstract fun calibrationForecastDao(): CalibrationForecastDao

    companion object {
        @Volatile
        private var INSTANCE: NoesisDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `kind` TEXT NOT NULL DEFAULT 'ASPIRATION'")
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `isRoutine` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `createdDateIso` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `completedDateIso` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quick_launch_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `targetUri` TEXT NOT NULL,
                        `lastPage` INTEGER NOT NULL DEFAULT 0,
                        `totalPages` INTEGER NOT NULL DEFAULT 0,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `colorKey` TEXT NOT NULL DEFAULT 'blue'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `day_item_records` (
                        `dateIso` TEXT NOT NULL,
                        `itemKey` TEXT NOT NULL,
                        `titleSnapshot` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `colorKey` TEXT NOT NULL DEFAULT 'blue',
                        `updatedAt` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`dateIso`, `itemKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rich_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL DEFAULT '',
                        `richBody` TEXT NOT NULL DEFAULT '',
                        `plainPreview` TEXT NOT NULL DEFAULT '',
                        `colorKey` TEXT NOT NULL DEFAULT 'default',
                        `folderTag` TEXT NOT NULL DEFAULT '',
                        `isPinned` INTEGER NOT NULL DEFAULT 0,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0,
                        `primaryLatinLang` TEXT NOT NULL DEFAULT 'en',
                        `loopParagraphIdx` INTEGER NOT NULL DEFAULT -1,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        `updatedAt` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `day_item_records` ADD COLUMN `detailsSnapshot` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `field_missions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `builtInKey` TEXT NOT NULL DEFAULT '',
                        `level` INTEGER NOT NULL DEFAULT 1,
                        `contextType` TEXT NOT NULL DEFAULT 'LIVE',
                        `titleRu` TEXT NOT NULL,
                        `titleEn` TEXT NOT NULL,
                        `briefingRu` TEXT NOT NULL,
                        `briefingEn` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL DEFAULT 0,
                        `isCustom` INTEGER NOT NULL DEFAULT 0,
                        `isEdited` INTEGER NOT NULL DEFAULT 0,
                        `completedCount` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `field_mission_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `missionTitleSnapshot` TEXT NOT NULL,
                        `level` INTEGER NOT NULL DEFAULT 1,
                        `contextType` TEXT NOT NULL DEFAULT 'LIVE',
                        `contextNote` TEXT NOT NULL DEFAULT '',
                        `reactionNote` TEXT NOT NULL DEFAULT '',
                        `takeawayNote` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `calibration_forecasts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `statement` TEXT NOT NULL,
                        `category` TEXT NOT NULL DEFAULT 'PEOPLE',
                        `confidencePercent` INTEGER NOT NULL DEFAULT 70,
                        `createdDateIso` TEXT NOT NULL,
                        `checkDateIso` TEXT NOT NULL,
                        `status` TEXT NOT NULL DEFAULT 'PENDING',
                        `resolutionNote` TEXT NOT NULL DEFAULT '',
                        `resolvedDateIso` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        `resolvedAt` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `rich_notes` ADD COLUMN `backgroundKey` TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE `rich_notes` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `rich_notes` ADD COLUMN `isChecklist` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `rich_notes` ADD COLUMN `checklistJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `rich_notes` ADD COLUMN `mediaPathsJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `builtInKey` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `gemini_shortcuts` ADD COLUMN `builtInKey` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `gemini_shortcuts` ADD COLUMN `colorKey` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `quick_launch_items` ADD COLUMN `colorKey` TEXT NOT NULL DEFAULT 'emerald'")
                db.execSQL("ALTER TABLE `field_mission_logs` ADD COLUMN `missionBriefingSnapshot` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `planner_goals` ADD COLUMN `backgroundKey` TEXT NOT NULL DEFAULT 'none'")
            }
        }

        fun getInstance(context: Context): NoesisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoesisDatabase::class.java,
                    "noesis_cognitive.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .fallbackToDestructiveMigrationFrom(1, 2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
