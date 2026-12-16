package com.noesis.app.data.local

import com.noesis.app.core.designsystem.CognitiveSkill
import com.noesis.app.core.elo.CognitiveMath
import com.noesis.app.data.packs.ContentPackParser
import com.noesis.app.feature.fieldops.FieldOpsDataBank
import com.noesis.app.gatekeeper.ActiveGoalChip
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class DopamineStats(
    val totalIntercepts: Int = 0,
    val unlockedViaTask: Int = 0,
    val resistedImpulses: Int = 0,
    val deepPassesUsed: Int = 0
) {
    val convertedTotal: Int get() = unlockedViaTask + resistedImpulses
    val conversionPercent: Int
        get() = if (totalIntercepts == 0) 100 else ((convertedTotal * 100) / totalIntercepts).coerceIn(0, 100)
}

class CognitiveRepository(
    val db: NoesisDatabase,
    val prefs: UserPreferencesRepository
) {
    private val skillDao = db.skillRatingDao()
    private val sessionDao = db.trainingSessionDao()
    private val blockedDao = db.blockedAppDao()
    private val gkEventDao = db.gatekeeperEventDao()
    private val goalDao = db.plannerGoalDao()
    private val activityDao = db.activityLogDao()
    private val geminiDao = db.geminiShortcutDao()
    private val chessBookmarkDao = db.chessBookmarkDao()
    private val deepDao = db.deepCaseProgressDao()
    private val packDao = db.contentPackDao()
    private val memoryDao = db.memoryDeckDao()
    private val palaceDao = db.memoryPalaceDao()
    private val openingDao = db.chessOpeningProgressDao()
    private val noteDao = db.intelligenceNoteDao()
    private val quickLaunchDao = db.quickLaunchDao()
    private val dayRecordDao = db.dayItemRecordDao()
    private val richNoteDao = db.richNoteDao()
    private val fieldMissionDao = db.fieldMissionDao()
    private val fieldMissionLogDao = db.fieldMissionLogDao()
    private val calibrationForecastDao = db.calibrationForecastDao()
    private val customChallengeDao = db.customChallengeDao()

    var onDataMutated: (() -> Unit)? = null
    private fun notifyMutated() { onDataMutated?.invoke() }

    fun observeSkills(): Flow<List<SkillRatingEntity>> = skillDao.observeAll().map { list ->
        val byId = list.associateBy { it.skillId }
        CognitiveSkill.entries.map { skill -> byId[skill.id] ?: SkillRatingEntity(skillId = skill.id) }
    }

    fun observeRecentSessions(limit: Int = 20): Flow<List<TrainingSessionEntity>> = sessionDao.observeRecent(limit)

    fun observeDopamineStats(): Flow<DopamineStats> = combine(
        gkEventDao.observeTotalIntercepts(),
        gkEventDao.observeCountByAction("UNLOCKED"),
        gkEventDao.observeCountByAction("RESISTED"),
        gkEventDao.observeCountByAction("DEEP_PASS_USED")
    ) { intercepts, unlocked, resisted, deepUsed ->
        DopamineStats(intercepts, unlocked, resisted, deepUsed)
    }

    fun observeBlockedApps(): Flow<List<BlockedAppEntity>> = blockedDao.observeAll()
    fun observeGatekeeperEvents(limit: Int = 40): Flow<List<GatekeeperEventEntity>> = gkEventDao.observeRecent(limit)
    fun observeGoals(): Flow<List<PlannerGoalEntity>> = goalDao.observeAll()
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>> = activityDao.observeAll()
    fun observeMinutesForDate(dateIso: String): Flow<Int> = activityDao.observeMinutesForDate(dateIso)
    fun observeGeminiShortcuts(): Flow<List<GeminiShortcutEntity>> = geminiDao.observeAll()
    fun observeQuickLaunchItems(): Flow<List<QuickLaunchEntity>> = quickLaunchDao.observeAll()
    fun observeDayItemRecords(): Flow<List<DayItemRecordEntity>> = dayRecordDao.observeAll()
    fun observeRichNotes(): Flow<List<RichNoteEntity>> = richNoteDao.observeAll()
    fun observeChessBookmarks(): Flow<List<ChessBookmarkEntity>> = chessBookmarkDao.observeAll()
    fun observeInProgressDeepCases(): Flow<List<DeepCaseProgressEntity>> = deepDao.observeInProgress()
    fun observeAllDeepCases(): Flow<List<DeepCaseProgressEntity>> = deepDao.observeAll()
    fun observeContentPacks(): Flow<List<ContentPackEntity>> = packDao.observeAll()
    fun observeMemoryDecks(): Flow<List<MemoryDeckEntity>> = memoryDao.observeAll()
    fun observeDueMemoryCount(): Flow<Int> = memoryDao.observeDueCount(System.currentTimeMillis())
    fun observeMemoryPalaces(): Flow<List<MemoryPalaceEntity>> = palaceDao.observeAll()
    fun observeOpeningProgress(): Flow<List<ChessOpeningProgressEntity>> = openingDao.observeAll()
    fun observeNotes(): Flow<List<IntelligenceNoteEntity>> = noteDao.observeAll()
    fun observeFieldMissions(): Flow<List<FieldMissionEntity>> = fieldMissionDao.observeAll()
    fun observeFieldMissionLogs(): Flow<List<FieldMissionLogEntity>> = fieldMissionLogDao.observeAll()
    fun observeCalibrationForecasts(): Flow<List<CalibrationForecastEntity>> = calibrationForecastDao.observeAll()
    fun observeCustomChallengesByModule(moduleType: String): Flow<List<CustomChallengeEntity>> =
        customChallengeDao.observeByModule(moduleType)

    suspend fun syncGatekeeperRuntimeCache() {
        val settings = prefs.settingsFlow.first()
        val isRu = settings.language != "en"
        val enabledApps = blockedDao.getEnabled()
        val goals = goalDao.getActive()
        GatekeeperRuntimeCache.latestSettings = settings
        GatekeeperRuntimeCache.shieldEnabled = settings.gatekeeperEnabled
        GatekeeperRuntimeCache.blockedByPackage = enabledApps.associateBy { it.packageName }
        GatekeeperRuntimeCache.activeGoalTitles = goals.map { it.localizedTitle(isRu) }
        GatekeeperRuntimeCache.activeGoals = goals.map { ActiveGoalChip(it.localizedTitle(isRu), it.colorKey) }
    }

    suspend fun ensureSeeded() {
        val defaultSkills = CognitiveSkill.entries.map { SkillRatingEntity(skillId = it.id) }
        skillDao.insertAllIgnore(defaultSkills)

        if (goalDao.count() == 0) {
            goalDao.insertAll(defaultGoals())
        }
        val existingShortcuts = geminiDao.getAll()
        if (existingShortcuts.isEmpty()) {
            geminiDao.insertAll(defaultGeminiShortcuts())
        } else if (existingShortcuts.any { BuiltInDefaultsLocalization.isLegacyAnimeOrUneditedSeed(it) }) {
            val legacyRows = existingShortcuts.filter { BuiltInDefaultsLocalization.isLegacyAnimeOrUneditedSeed(it) }
            val customRows = existingShortcuts.filterNot { BuiltInDefaultsLocalization.isLegacyAnimeOrUneditedSeed(it) }
            legacyRows.forEach { geminiDao.delete(it) }
            if (customRows.isEmpty()) {
                geminiDao.insertAll(defaultGeminiShortcuts())
            } else {
                val existingKeys = customRows.mapNotNull { it.builtInKey.takeIf { k -> k.isNotBlank() } }.toSet()
                val neutrals = defaultGeminiShortcuts().filter { it.builtInKey !in existingKeys }
                if (neutrals.isNotEmpty()) geminiDao.insertAll(neutrals)
            }
            notifyMutated()
        }
        if (memoryDao.count() == 0) {
            memoryDao.insertAll(defaultMemoryDecks())
        }
        if (palaceDao.count() == 0) {
            palaceDao.insert(
                MemoryPalaceEntity(
                    name = "Квартира (10 станций)",
                    lociSerialized = "1. Дверь\n2. Прихожая\n3. Кухня\n4. Стол\n5. Монитор\n6. Полка\n7. Диван\n8. Окно\n9. Кровать\n10. Шкаф"
                )
            )
        }
        if (!prefs.settingsFlow.first().fieldMissionsSeeded && fieldMissionDao.count() == 0) {
            fieldMissionDao.insertAll(FieldOpsDataBank.defaultMissionEntities())
            prefs.setFieldMissionsSeeded(true)
        }
        syncGatekeeperRuntimeCache()
    }

    // ==================== PLANNER GOALS & ACTIVITY NOTEBOOK ====================

    suspend fun saveGoal(goal: PlannerGoalEntity) {
        goalDao.upsert(goal)
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun deleteGoal(goal: PlannerGoalEntity) {
        goalDao.delete(goal)
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun reorderGoals(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            goalDao.updateSortOrder(id, index)
        }
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun saveRichNote(note: RichNoteEntity): Long {
        val id = richNoteDao.upsert(note.copy(updatedAt = System.currentTimeMillis()))
        notifyMutated()
        return id
    }

    suspend fun deleteRichNote(note: RichNoteEntity) {
        richNoteDao.delete(note)
        notifyMutated()
    }

    // ==================== FIELD OPS (REAL-WORLD MISSIONS) ====================

    suspend fun activateFieldMission(missionId: Long) {
        fieldMissionDao.clearAllActive()
        if (missionId > 0L) {
            fieldMissionDao.setActive(missionId, true)
        }
        notifyMutated()
    }

    suspend fun saveFieldMission(mission: FieldMissionEntity): Long {
        val id = fieldMissionDao.upsert(mission)
        notifyMutated()
        return id
    }

    suspend fun deleteFieldMission(mission: FieldMissionEntity) {
        fieldMissionDao.delete(mission)
        notifyMutated()
    }

    suspend fun resetBuiltInFieldMissions(keepCustom: Boolean = true) {
        if (keepCustom) {
            fieldMissionDao.deleteBuiltIns()
        } else {
            fieldMissionDao.deleteAll()
        }
        fieldMissionDao.insertAll(FieldOpsDataBank.defaultMissionEntities())
        prefs.setFieldMissionsSeeded(true)
        notifyMutated()
    }

    suspend fun completeFieldMissionDebrief(
        mission: FieldMissionEntity,
        dateIso: String,
        contextNote: String,
        reactionNote: String,
        takeawayNote: String,
        isRussian: Boolean
    ): Long {
        val titleSnap = if (isRussian) {
            mission.titleRu.ifBlank { mission.titleEn }
        } else {
            mission.titleEn.ifBlank { mission.titleRu }
        }
        val briefingSnap = if (isRussian) {
            mission.briefingRu.ifBlank { mission.briefingEn }
        } else {
            mission.briefingEn.ifBlank { mission.briefingRu }
        }
        val cleanCtx = contextNote.trim()
        val cleanReact = reactionNote.trim()
        val cleanTakeaway = takeawayNote.trim()

        val logId = fieldMissionLogDao.insert(
            FieldMissionLogEntity(
                dateIso = dateIso,
                missionTitleSnapshot = titleSnap,
                level = mission.level,
                contextType = mission.contextType,
                contextNote = cleanCtx,
                reactionNote = cleanReact,
                takeawayNote = cleanTakeaway,
                missionBriefingSnapshot = briefingSnap
            )
        )

        fieldMissionDao.upsert(
            mission.copy(
                isActive = false,
                completedCount = mission.completedCount + 1
            )
        )

        val detailsSnap = buildFieldDebriefDetails(cleanCtx, cleanReact, cleanTakeaway, isRussian)

        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = "field_op_$logId",
                titleSnapshot = titleSnap,
                kind = "FIELD_OP",
                completed = true,
                colorKey = "violet",
                updatedAt = System.currentTimeMillis(),
                detailsSnapshot = detailsSnap
            )
        )
        notifyMutated()
        return logId
    }

    private fun buildFieldDebriefDetails(
        ctx: String,
        react: String,
        takeaway: String,
        isRussian: Boolean
    ): String {
        val parts = buildList {
            if (ctx.isNotBlank()) add((if (isRussian) "Контекст: " else "Context: ") + ctx.trim())
            if (react.isNotBlank()) add((if (isRussian) "Реакция: " else "Reaction: ") + react.trim())
            if (takeaway.isNotBlank()) add((if (isRussian) "Вывод: " else "Takeaway: ") + takeaway.trim())
        }
        return parts.joinToString(" • ")
    }

    suspend fun updateFieldMissionLog(
        previousDateIso: String,
        updated: FieldMissionLogEntity,
        isRussian: Boolean
    ) {
        val cleanLog = updated.copy(
            missionTitleSnapshot = updated.missionTitleSnapshot.trim(),
            contextNote = updated.contextNote.trim(),
            reactionNote = updated.reactionNote.trim(),
            takeawayNote = updated.takeawayNote.trim()
        )
        fieldMissionLogDao.insert(cleanLog)
        val itemKey = "field_op_${cleanLog.id}"
        if (previousDateIso != cleanLog.dateIso && previousDateIso.isNotBlank()) {
            dayRecordDao.deleteRecord(previousDateIso, itemKey)
        }
        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = cleanLog.dateIso,
                itemKey = itemKey,
                titleSnapshot = cleanLog.missionTitleSnapshot,
                kind = "FIELD_OP",
                completed = true,
                colorKey = "violet",
                updatedAt = System.currentTimeMillis(),
                detailsSnapshot = buildFieldDebriefDetails(
                    cleanLog.contextNote,
                    cleanLog.reactionNote,
                    cleanLog.takeawayNote,
                    isRussian
                )
            )
        )
        notifyMutated()
    }

    suspend fun deleteFieldMissionLog(log: FieldMissionLogEntity) {
        fieldMissionLogDao.delete(log)
        dayRecordDao.deleteRecord(log.dateIso, "field_op_${log.id}")
        notifyMutated()
    }

    // ==================== ARGUMENTATION CUSTOM AI CASES ====================

    suspend fun saveCustomChallenge(challenge: CustomChallengeEntity): Long {
        val id = customChallengeDao.insert(challenge)
        notifyMutated()
        return id
    }

    suspend fun deleteCustomChallenge(challenge: CustomChallengeEntity) {
        customChallengeDao.delete(challenge)
        notifyMutated()
    }

    // ==================== FORECAST CALIBRATION ====================

    suspend fun saveCalibrationForecast(item: CalibrationForecastEntity): Long {
        val id = calibrationForecastDao.upsert(item)
        notifyMutated()
        return id
    }

    suspend fun resolveCalibrationForecast(
        item: CalibrationForecastEntity,
        outcomeStatus: String,
        whyNote: String,
        todayIso: String
    ) {
        calibrationForecastDao.upsert(
            item.copy(
                status = outcomeStatus,
                resolutionNote = whyNote.trim(),
                resolvedDateIso = todayIso,
                resolvedAt = System.currentTimeMillis()
            )
        )
        notifyMutated()
    }

    suspend fun deleteCalibrationForecast(item: CalibrationForecastEntity) {
        calibrationForecastDao.delete(item)
        notifyMutated()
    }

    suspend fun saveDailyScreenTimeNote(dateIso: String, summary: String, detailsJson: String = "") {
        if (summary.isBlank() && detailsJson.isBlank()) return
        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = "screen_time_summary",
                titleSnapshot = summary,
                kind = "SCREEN_TIME",
                completed = true,
                colorKey = "amber",
                updatedAt = System.currentTimeMillis(),
                detailsSnapshot = detailsJson
            )
        )
        notifyMutated()
    }

    suspend fun recordDailyFacesPractice(dateIso: String, countToday: Int) {
        if (countToday <= 0) return
        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = "practice_faces",
                titleSnapshot = countToday.toString(),
                kind = "PRACTICE_FACES",
                completed = true,
                colorKey = "cyan",
                updatedAt = System.currentTimeMillis()
            )
        )
        notifyMutated()
    }

    suspend fun addDailyChessMinutes(dateIso: String, deltaMinutes: Int) {
        if (deltaMinutes <= 0) return
        val prev = dayRecordDao.getForDate(dateIso)
            .firstOrNull { it.itemKey == "practice_chess" }
            ?.titleSnapshot
            ?.toIntOrNull()
            ?: 0
        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = "practice_chess",
                titleSnapshot = (prev + deltaMinutes).toString(),
                kind = "PRACTICE_CHESS",
                completed = true,
                colorKey = "emerald",
                updatedAt = System.currentTimeMillis()
            )
        )
        notifyMutated()
    }

    suspend fun addDailyFocusRestMinutes(dateIso: String, deltaMinutes: Int) {
        if (deltaMinutes <= 0 || dateIso.isBlank()) return
        val prev = dayRecordDao.getForDate(dateIso)
            .firstOrNull { it.itemKey == "focus_rest" }
            ?.titleSnapshot
            ?.toIntOrNull()
            ?: 0
        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = "focus_rest",
                titleSnapshot = (prev + deltaMinutes).toString(),
                kind = "FOCUS_REST",
                completed = true,
                colorKey = "mint",
                updatedAt = System.currentTimeMillis()
            )
        )
        notifyMutated()
    }

    suspend fun getActiveGoals(): List<PlannerGoalEntity> = goalDao.getActive()

    suspend fun setRoutineStatusForDate(
        habit: PlannerGoalEntity,
        dateIso: String,
        completed: Boolean
    ) {
        dayRecordDao.upsert(
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = "routine_${habit.id}",
                titleSnapshot = habit.title,
                kind = "ROUTINE",
                completed = completed,
                colorKey = habit.colorKey,
                updatedAt = System.currentTimeMillis()
            )
        )
        val settings = prefs.settingsFlow.first()
        if (dateIso == settings.todayDate().toString()) {
            goalDao.upsert(habit.copy(completedDateIso = if (completed) dateIso else ""))
        }
        notifyMutated()
    }

    suspend fun ensureRoutineSnapshotsForDate(
        routines: List<PlannerGoalEntity>,
        dateIso: String,
        defaultChecked: Boolean
    ) {
        if (routines.isEmpty()) return
        val existingKeys = dayRecordDao.getForDate(dateIso).map { it.itemKey }.toSet()
        val toInsert = routines.mapNotNull { habit ->
            val key = "routine_${habit.id}"
            if (key in existingKeys) return@mapNotNull null
            if (habit.createdDateIso.isNotBlank() && habit.createdDateIso > dateIso) return@mapNotNull null
            DayItemRecordEntity(
                dateIso = dateIso,
                itemKey = key,
                titleSnapshot = habit.title,
                kind = "ROUTINE",
                completed = (habit.completedDateIso == dateIso) || defaultChecked,
                colorKey = habit.colorKey,
                updatedAt = System.currentTimeMillis()
            )
        }
        if (toInsert.isNotEmpty()) {
            dayRecordDao.insertAllIgnore(toInsert)
        }
    }

    suspend fun setDailyTaskCompleted(
        task: PlannerGoalEntity,
        todayIso: String,
        done: Boolean
    ) {
        val targetDate = if (done) todayIso else task.completedDateIso.ifBlank { todayIso }
        goalDao.upsert(
            task.copy(
                isDone = done,
                completedDateIso = if (done) todayIso else ""
            )
        )
        val itemKey = "daily_${task.id}"
        if (done) {
            dayRecordDao.upsert(
                DayItemRecordEntity(
                    dateIso = todayIso,
                    itemKey = itemKey,
                    titleSnapshot = task.title,
                    kind = "DAILY",
                    completed = true,
                    colorKey = task.colorKey,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            dayRecordDao.deleteRecord(targetDate, itemKey)
        }
        notifyMutated()
    }

    suspend fun getTotalMinutesForDate(dateIso: String): Int = activityDao.getMinutesForDate(dateIso)

    suspend fun updateActivityLogNotes(id: Long, notes: String) {
        activityDao.updateNotes(id, notes.trim())
        notifyMutated()
    }

    suspend fun addActivityLogReturningId(
        title: String,
        notes: String,
        durationMinutes: Int,
        dateIso: String,
        verifiedByAi: Boolean = false
    ): Long {
        val id = activityDao.upsert(
            ActivityLogEntity(
                title = title.trim(),
                notes = notes.trim(),
                durationMinutes = durationMinutes.coerceIn(1, 720),
                dateIso = dateIso,
                verifiedByAi = verifiedByAi
            )
        )
        val settings = prefs.settingsFlow.first()
        prefs.touchDisciplineStreak(settings.todayDate())
        notifyMutated()
        return id
    }

    suspend fun addActivityLog(
        title: String,
        notes: String,
        durationMinutes: Int,
        dateIso: String,
        verifiedByAi: Boolean = false
    ) {
        addActivityLogReturningId(title, notes, durationMinutes, dateIso, verifiedByAi)
    }

    suspend fun deleteActivityLog(log: ActivityLogEntity) {
        activityDao.delete(log)
        notifyMutated()
    }

    // ==================== GEMINI & QUICK LAUNCH SHORTCUTS ====================

    suspend fun saveGeminiShortcut(shortcut: GeminiShortcutEntity): Long {
        val id = geminiDao.upsert(shortcut)
        notifyMutated()
        return id
    }
    suspend fun deleteGeminiShortcut(shortcut: GeminiShortcutEntity) {
        geminiDao.delete(shortcut)
        notifyMutated()
    }

    suspend fun reorderGeminiShortcuts(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            geminiDao.updateSortOrder(id, index)
        }
        notifyMutated()
    }

    suspend fun saveQuickLaunchItem(item: QuickLaunchEntity): Long {
        val id = quickLaunchDao.upsert(item)
        notifyMutated()
        return id
    }
    suspend fun updatePdfProgress(id: Long, page: Int, total: Int) {
        quickLaunchDao.updatePdfProgress(id, page, total)
        notifyMutated()
    }
    suspend fun deleteQuickLaunchItem(item: QuickLaunchEntity) {
        quickLaunchDao.delete(item)
        notifyMutated()
    }

    suspend fun reorderQuickLaunchItems(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            quickLaunchDao.updateSortOrder(id, index)
        }
        notifyMutated()
    }

    // ==================== CHESS BOOKMARKS ====================

    suspend fun addChessBookmark(title: String, url: String) {
        chessBookmarkDao.insert(ChessBookmarkEntity(title = title.trim(), url = url.trim()))
        notifyMutated()
    }

    suspend fun deleteChessBookmark(item: ChessBookmarkEntity) {
        chessBookmarkDao.delete(item)
        notifyMutated()
    }

    // ==================== GATEKEEPER ====================

    suspend fun setGatekeeperShield(enabled: Boolean) {
        prefs.setGatekeeperEnabled(enabled)
        if (!prefs.settingsFlow.first().fieldMissionsSeeded && fieldMissionDao.count() == 0) {
            fieldMissionDao.insertAll(FieldOpsDataBank.defaultMissionEntities())
            prefs.setFieldMissionsSeeded(true)
        }
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun toggleBlockedApp(
        packageName: String,
        appName: String,
        enabled: Boolean,
        tokenMinutes: Int,
        dailyLimit: Int
    ) {
        val existing = blockedDao.getByPackage(packageName)
        if (existing == null && enabled) {
            blockedDao.upsert(
                BlockedAppEntity(
                    packageName = packageName,
                    appName = appName,
                    isEnabled = true,
                    tokenMinutes = tokenMinutes,
                    dailyLimitTokens = dailyLimit
                )
            )
        } else if (existing != null) {
            blockedDao.upsert(
                existing.copy(
                    appName = appName,
                    isEnabled = enabled,
                    tokenMinutes = tokenMinutes,
                    dailyLimitTokens = dailyLimit
                )
            )
        }
        // Auto-arm shield when user enables their first blocked app!
        if (enabled) {
            prefs.setGatekeeperEnabled(true)
        }
        if (!prefs.settingsFlow.first().fieldMissionsSeeded && fieldMissionDao.count() == 0) {
            fieldMissionDao.insertAll(FieldOpsDataBank.defaultMissionEntities())
            prefs.setFieldMissionsSeeded(true)
        }
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun updateAllBlockedAppsDefaults(tokenMinutes: Int, dailyLimit: Int) {
        blockedDao.getEnabled().forEach { app ->
            blockedDao.upsert(app.copy(tokenMinutes = tokenMinutes, dailyLimitTokens = dailyLimit))
        }
        if (!prefs.settingsFlow.first().fieldMissionsSeeded && fieldMissionDao.count() == 0) {
            fieldMissionDao.insertAll(FieldOpsDataBank.defaultMissionEntities())
            prefs.setFieldMissionsSeeded(true)
        }
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun recordGatekeeperEvent(
        packageName: String,
        appName: String,
        action: String,
        challengeSkill: String = ""
    ) {
        gkEventDao.insert(
            GatekeeperEventEntity(
                packageName = packageName,
                appName = appName,
                action = action,
                challengeSkill = challengeSkill
            )
        )
        val existing = blockedDao.getByPackage(packageName)
        if (existing != null && action == "INTERCEPTED") {
            blockedDao.upsert(existing.copy(interceptsTotal = existing.interceptsTotal + 1))
        }
        if (action == "RESISTED") {
            val settings = prefs.settingsFlow.first()
            prefs.touchDisciplineStreak(settings.todayDate())
            recordExerciseOutcome(CognitiveSkill.DISCIPLINE, "Импульс остановлен", 1250, true, durationSec = 5)
        } else if (action == "UNLOCKED") {
            val settings = prefs.settingsFlow.first()
            prefs.touchDisciplineStreak(settings.todayDate())
            recordExerciseOutcome(CognitiveSkill.DISCIPLINE, "Отчёт принят ИИ", 1360, true, durationSec = 1500)
        }
    }

    suspend fun grantUnlockToken(
        packageName: String,
        appName: String,
        challengeSkill: String,
        overrideMinutes: Int? = null
    ) {
        val settings = prefs.settingsFlow.first()
        val today = settings.todayDate().toString()
        val unlockUntil = if (overrideMinutes == null && settings.unlockRewardMode == "until_end_of_day") {
            settings.endOfTodayEpochMs()
        } else {
            val mins = overrideMinutes ?: settings.defaultTokenMinutes.coerceIn(5, 240)
            System.currentTimeMillis() + mins * 60_000L
        }

        if (packageName == "*" || (overrideMinutes == null && settings.unlockRewardMode == "until_end_of_day")) {
            // Unlock ALL enabled blocked apps (YouTube, ReVanced, etc.)!
            blockedDao.getEnabled().forEach { app ->
                val used = if (app.lastUnlockDayKey == today) app.unlocksToday else 0
                blockedDao.upsert(
                    app.copy(
                        unlocksToday = used + 1,
                        lastUnlockDayKey = today,
                        unlockedUntilEpochMs = unlockUntil
                    )
                )
            }
        } else {
            val existing = blockedDao.getByPackage(packageName) ?: BlockedAppEntity(
                packageName = packageName,
                appName = appName,
                isEnabled = true,
                tokenMinutes = settings.defaultTokenMinutes,
                dailyLimitTokens = settings.defaultDailyLimit
            )
            val usedToday = if (existing.lastUnlockDayKey == today) existing.unlocksToday else 0
            blockedDao.upsert(
                existing.copy(
                    unlocksToday = usedToday + 1,
                    lastUnlockDayKey = today,
                    unlockedUntilEpochMs = unlockUntil
                )
            )
        }
        recordGatekeeperEvent(packageName, appName, "UNLOCKED", challengeSkill)
        if (!prefs.settingsFlow.first().fieldMissionsSeeded && fieldMissionDao.count() == 0) {
            fieldMissionDao.insertAll(FieldOpsDataBank.defaultMissionEntities())
            prefs.setFieldMissionsSeeded(true)
        }
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun revokeTemporaryUnlocks() {
        blockedDao.getAll().forEach { app ->
            if (app.unlockedUntilEpochMs > 0L) {
                blockedDao.upsert(app.copy(unlockedUntilEpochMs = 0L))
            }
        }
        syncGatekeeperRuntimeCache()
        notifyMutated()
    }

    suspend fun isPackageBlockedNow(packageName: String): BlockedAppEntity? {
        val cached = GatekeeperRuntimeCache.findBlockedNow(packageName)
        if (cached != null) return cached
        val settings = prefs.settingsFlow.first()
        if (!settings.gatekeeperEnabled) return null
        val entry = blockedDao.getByPackage(packageName) ?: return null
        if (!entry.isEnabled) return null
        return if (entry.unlockedUntilEpochMs > System.currentTimeMillis()) null else entry
    }

    suspend fun canRequestSprintUnlock(entry: BlockedAppEntity): Boolean {
        val settings = prefs.settingsFlow.first()
        if (settings.isDailyLimitLiftedToday) return true
        val today = settings.todayDate().toString()
        val used = if (entry.lastUnlockDayKey == today) entry.unlocksToday else 0
        return used < entry.dailyLimitTokens
    }

    suspend fun redeemDeepPassForApp(packageName: String, appName: String): Boolean {
        if (!prefs.consumeDeepPass()) return false
        val settings = prefs.settingsFlow.first()
        val today = settings.todayDate().toString()
        blockedDao.getByPackage(packageName)?.let { existing ->
            blockedDao.upsert(
                existing.copy(
                    lastUnlockDayKey = today,
                    unlockedUntilEpochMs = System.currentTimeMillis() + 60L * 60_000L
                )
            )
        }
        recordGatekeeperEvent(packageName, appName, "DEEP_PASS_USED", "deep_pass")
        syncGatekeeperRuntimeCache()
        return true
    }

    // ==================== ELO & LEGACY SUPPORT ====================

    suspend fun recordExerciseOutcome(
        skill: CognitiveSkill,
        mode: String,
        challengeElo: Int,
        solved: Boolean,
        score: Int = if (solved) 1 else 0,
        maxScore: Int = 1,
        durationSec: Int = 30,
        hintsUsed: Int = 0
    ): CognitiveMath.EloResult {
        val current = skillDao.getById(skill.id) ?: SkillRatingEntity(skillId = skill.id)
        val result = CognitiveMath.calculateElo(
            currentElo = current.elo,
            challengeElo = challengeElo,
            solved = solved,
            sessionsCompleted = current.sessionsCompleted,
            hintsUsed = hintsUsed,
            durationSeconds = durationSec
        )
        skillDao.upsert(
            current.copy(
                elo = result.newElo,
                peakElo = maxOf(current.peakElo, result.newElo),
                sessionsCompleted = current.sessionsCompleted + 1,
                correctCount = current.correctCount + score,
                totalCount = current.totalCount + maxScore,
                lastPracticedAt = System.currentTimeMillis()
            )
        )
        sessionDao.insert(
            TrainingSessionEntity(
                skillId = skill.id,
                mode = mode,
                eloBefore = current.elo,
                eloAfter = result.newElo,
                score = score,
                maxScore = maxScore,
                durationSec = durationSec,
                hintsUsed = hintsUsed
            )
        )
        return result
    }

    suspend fun getDeepCaseProgress(caseId: String): DeepCaseProgressEntity? = deepDao.getById(caseId)

    suspend fun saveDeepCaseProgress(
        caseId: String,
        moduleType: String,
        title: String,
        stateJson: String,
        completionPercent: Int,
        elapsedSec: Int,
        isCompleted: Boolean = false
    ) {
        val existing = deepDao.getById(caseId)
        deepDao.upsert(
            DeepCaseProgressEntity(
                caseId = caseId,
                moduleType = moduleType,
                title = title,
                progressStateJson = stateJson,
                completionPercent = completionPercent.coerceIn(0, 100),
                isCompleted = isCompleted || (existing?.isCompleted == true),
                earnedDeepPass = existing?.earnedDeepPass ?: false,
                elapsedSec = elapsedSec,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun completeDeepCaseAndReward(
        caseId: String,
        moduleType: String,
        title: String,
        skill: CognitiveSkill,
        stateJson: String,
        challengeElo: Int,
        score: Int,
        maxScore: Int,
        elapsedSec: Int,
        hintsUsed: Int = 0
    ): Pair<CognitiveMath.EloResult, Boolean> {
        val existing = deepDao.getById(caseId)
        val award = existing?.earnedDeepPass != true && score >= (maxScore + 1) / 2
        if (award) prefs.addDeepPass(1)
        deepDao.upsert(
            DeepCaseProgressEntity(
                caseId = caseId,
                moduleType = moduleType,
                title = title,
                progressStateJson = stateJson,
                completionPercent = 100,
                isCompleted = true,
                earnedDeepPass = (existing?.earnedDeepPass == true) || award,
                elapsedSec = elapsedSec,
                updatedAt = System.currentTimeMillis()
            )
        )
        val res = recordExerciseOutcome(skill, title.take(24), challengeElo, score >= (maxScore + 1) / 2, score, maxScore, elapsedSec.coerceAtLeast(30), hintsUsed)
        notifyMutated()
        return res to award
    }

    suspend fun resetDeepCase(caseId: String) {
        deepDao.deleteById(caseId)
        notifyMutated()
    }

    suspend fun importContentPackJson(rawJson: String, source: String = "FILE_IMPORT"): ContentPackParser.ParseResult {
        val result = ContentPackParser.parsePack(rawJson, source)
        if (result is ContentPackParser.ParseResult.Success) {
            packDao.upsert(result.entity)
            notifyMutated()
        }
        return result
    }

    suspend fun deleteContentPack(pack: ContentPackEntity) {
        packDao.delete(pack)
        notifyMutated()
    }
    suspend fun reviewMemoryDeck(deck: MemoryDeckEntity, quality: Int, nextStage: Int, weakBlocksJson: String = deck.weakBlocksJson) {
        val sm2 = CognitiveMath.scheduleSm2(deck.easeFactor, deck.intervalDays, deck.repetitions, quality)
        memoryDao.update(deck.copy(easeFactor = sm2.easeFactor, intervalDays = sm2.intervalDays, repetitions = sm2.repetitions, nextReviewAt = sm2.nextReviewAt, masteryStage = nextStage.coerceIn(0, 4), weakBlocksJson = weakBlocksJson))
        notifyMutated()
    }
    suspend fun updateMemoryWeakBlocks(deck: MemoryDeckEntity, weakBlocksJson: String) {
        memoryDao.update(deck.copy(weakBlocksJson = weakBlocksJson))
        notifyMutated()
    }
    suspend fun addCustomMemoryDeck(title: String, author: String, category: String, content: String) {
        memoryDao.insert(MemoryDeckEntity(title = title.trim(), author = author.trim().ifBlank { "Личное" }, category = category, content = content.trim(), isCustom = true, nextReviewAt = System.currentTimeMillis()))
        notifyMutated()
    }
    suspend fun savePalace(name: String, loci: List<String>) {
        palaceDao.insert(MemoryPalaceEntity(name = name.trim(), lociSerialized = loci.filter { it.isNotBlank() }.joinToString("\n")))
        notifyMutated()
    }
    suspend fun reviewChessOpening(openingId: String, perfect: Boolean) {
        val prev = openingDao.getById(openingId) ?: ChessOpeningProgressEntity(openingId = openingId)
        val sm2 = CognitiveMath.scheduleSm2(prev.easeFactor, prev.intervalDays, prev.repetitions, if (perfect) 5 else 3)
        openingDao.upsert(prev.copy(easeFactor = sm2.easeFactor, intervalDays = sm2.intervalDays, repetitions = sm2.repetitions, nextReviewAt = sm2.nextReviewAt, masteredCount = prev.masteredCount + if (perfect) 1 else 0))
        notifyMutated()
    }
    suspend fun saveNote(note: IntelligenceNoteEntity) {
        noteDao.insert(note.copy(updatedAt = System.currentTimeMillis()))
        notifyMutated()
    }
    suspend fun deleteNote(note: IntelligenceNoteEntity) {
        noteDao.delete(note)
        notifyMutated()
    }

    private fun defaultGoals(): List<PlannerGoalEntity> =
        BuiltInDefaultsLocalization.defaultGoalEntities()

    private fun defaultGeminiShortcuts(): List<GeminiShortcutEntity> =
        BuiltInDefaultsLocalization.defaultShortcutEntities()

    private fun defaultMemoryDecks(): List<MemoryDeckEntity> = listOf(
        MemoryDeckEntity(
            title = "Размышления: Внутренняя цитадель",
            author = "Марк Аврелий",
            category = "Философия",
            content = "У тебя есть власть над своим разумом, но не над внешними событиями. Осознай это, и ты обретешь силу.",
            nextReviewAt = System.currentTimeMillis()
        )
    )
}
