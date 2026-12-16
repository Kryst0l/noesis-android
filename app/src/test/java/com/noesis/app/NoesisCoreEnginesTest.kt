package com.noesis.app

import android.speech.tts.Voice
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.noesis.app.core.LauncherIconStyle
import com.noesis.app.core.MotivationLibrary
import com.noesis.app.core.richtext.RichBrush
import com.noesis.app.core.richtext.RichSpan
import com.noesis.app.core.richtext.RichTextCodec
import com.noesis.app.core.richtext.RichTextDoc
import com.noesis.app.core.security.BlockerPasswordGuard
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.NoesisFontMode
import com.noesis.app.core.designsystem.NoesisGoalColorOptions
import com.noesis.app.core.designsystem.NoesisThemeMode
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.computeRolling30dMinutes
import com.noesis.app.core.designsystem.goalColorForKey
import com.noesis.app.core.designsystem.paletteForTheme
import com.noesis.app.core.designsystem.typographyForMode
import com.noesis.app.core.elo.CognitiveMath
import com.noesis.app.data.local.ActivityLogEntity
import com.noesis.app.data.local.BackupActivityLogDto
import com.noesis.app.data.local.BackupBlockedAppDto
import com.noesis.app.data.local.BackupCalibrationForecastDto
import com.noesis.app.data.local.BackupCustomChallengeDto
import com.noesis.app.data.local.BackupDayItemRecordDto
import com.noesis.app.data.local.BackupFieldMissionDto
import com.noesis.app.data.local.BackupFieldMissionLogDto
import com.noesis.app.data.local.BackupGeminiShortcutDto
import com.noesis.app.data.local.BackupGoalDto
import com.noesis.app.data.local.BackupQuickLaunchDto
import com.noesis.app.data.local.BackupRichNoteDto
import com.noesis.app.data.local.BackupSettingsDto
import com.noesis.app.data.local.BlockedAppEntity
import com.noesis.app.data.local.BuiltInDefaultsLocalization
import com.noesis.app.data.local.CalibrationForecastEntity
import com.noesis.app.data.local.FullBackupManager
import com.noesis.app.data.local.GeminiShortcutEntity
import com.noesis.app.data.local.KairosMemorySnapshot
import com.noesis.app.data.local.ScheduleJsonCodec
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.local.WeekdaySchedule
import com.noesis.app.data.local.localizedPrompt
import com.noesis.app.data.local.localizedTitle
import com.noesis.app.feature.focus.AmbientSoundEngine
import com.noesis.app.feature.planner.pickNextUnusedDailyColor
import com.noesis.app.data.packs.ContentPackParser
import com.noesis.app.data.remote.AiJudgeVerdict
import com.noesis.app.data.remote.ByokLlmClient
import com.noesis.app.feature.argumentation.ArgumentationAiClient
import com.noesis.app.feature.argumentation.ArgumentationDataBank
import com.noesis.app.feature.calibration.CalibrationMath
import com.noesis.app.feature.chess.ChessDataBank
import com.noesis.app.feature.chess.ChessEngine
import com.noesis.app.feature.chess.WebAdBlocker
import com.noesis.app.feature.cyber.CyberDataBank
import com.noesis.app.feature.eq.EqDataBank
import com.noesis.app.feature.faces.RealEmotion
import com.noesis.app.feature.fieldops.FieldOpsAiHelper
import com.noesis.app.feature.fieldops.FieldOpsDataBank
import com.noesis.app.feature.notes.KeepBackgroundPreset
import com.noesis.app.feature.notes.KeepChecklistCodec
import com.noesis.app.feature.notes.KeepNoteColor
import com.noesis.app.feature.notes.MultilingualSegmenter
import com.noesis.app.feature.notes.MultilingualTtsController
import com.noesis.app.feature.notes.TtsGranularity
import com.noesis.app.feature.strategy.StrategyDataBank
import com.noesis.app.gatekeeper.GatekeeperPermissions
import com.noesis.app.gatekeeper.GatekeeperRuntimeCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoesisCoreEnginesTest {

    @Test
    fun chessStartPositionHasExactly20LegalMoves() {
        val pos = ChessEngine.startPosition()
        assertEquals(20, ChessEngine.legalMoves(pos).size)
    }

    @Test
    fun chessDetectsFoolsMateCheckmate() {
        var pos = ChessEngine.startPosition()
        for (uci in listOf("f2f3", "e7e5", "g2g4", "d8h4")) {
            pos = requireNotNull(ChessEngine.applyUci(pos, uci)) { "Illegal move $uci" }
        }
        assertTrue(ChessEngine.isCheckmate(pos))
    }

    @Test
    fun allBuiltInOpeningTreesHave100PercentLegalMoves() {
        for (tree in ChessDataBank.openingTrees) {
            for (branch in tree.branches) {
                var pos = ChessEngine.startPosition()
                for (step in branch.moves) {
                    val next = ChessEngine.applyUci(pos, step.uci)
                    assertNotNull("Illegal opening move ${step.uci} in ${branch.branchId}", next)
                    pos = next!!
                }
            }
        }
    }

    @Test
    fun allBuiltInMasterGamesHave100PercentLegalMovesAndValidCheckpoints() {
        for (game in ChessDataBank.masterGames) {
            var pos = ChessEngine.startPosition()
            for (uci in game.movesUci) {
                val next = ChessEngine.applyUci(pos, uci)
                assertNotNull("Illegal game move $uci in ${game.id}", next)
                pos = next!!
            }
            for (cp in game.checkpoints) {
                assertEquals(
                    "Checkpoint expectedUci mismatch in ${game.id}",
                    game.movesUci[cp.plyIndex],
                    cp.expectedUci
                )
            }
        }
    }

    @Test
    fun allBuiltInTacticalPuzzlesHaveLegalSolutionMoves() {
        for (puzzle in ChessDataBank.tacticalPuzzles) {
            var pos = ChessEngine.fromFen(puzzle.fen)
            for (uci in puzzle.solutionUci) {
                val next = ChessEngine.applyUci(pos, uci)
                assertNotNull("Illegal puzzle move $uci in ${puzzle.id}", next)
                pos = next!!
            }
        }
    }

    @Test
    fun adaptiveEloRewardsFastCleanWinMoreThanHintedWin() {
        val clean = CognitiveMath.calculateElo(
            currentElo = 1200,
            challengeElo = 1400,
            solved = true,
            sessionsCompleted = 5,
            hintsUsed = 0,
            durationSeconds = 20
        )
        val hinted = CognitiveMath.calculateElo(
            currentElo = 1200,
            challengeElo = 1400,
            solved = true,
            sessionsCompleted = 5,
            hintsUsed = 2,
            durationSeconds = 90
        )
        assertTrue(clean.delta > hinted.delta)
        assertTrue(clean.newElo > 1200)
    }

    @Test
    fun sm2SchedulesGraduatedIntervalsAndResetsOnAgain() {
        val r1 = CognitiveMath.scheduleSm2(2.5, 1, 0, quality = 4)
        assertEquals(1, r1.intervalDays)
        val r2 = CognitiveMath.scheduleSm2(r1.easeFactor, r1.intervalDays, r1.repetitions, quality = 4)
        assertEquals(6, r2.intervalDays)
        val r3 = CognitiveMath.scheduleSm2(r2.easeFactor, r2.intervalDays, r2.repetitions, quality = 4)
        assertTrue(r3.intervalDays > 10)
        val again = CognitiveMath.scheduleSm2(r3.easeFactor, r3.intervalDays, r3.repetitions, quality = 1)
        assertEquals(0, again.repetitions)
    }

    @Test
    fun jsonPackReferenceTemplateParsesCleanly() {
        val template = ContentPackParser.buildReferenceTemplateJson()
        val parsed = ContentPackParser.parsePack(template, source = "TEST")
        assertTrue("Template must parse cleanly: $parsed", parsed is ContentPackParser.ParseResult.Success)
        val success = parsed as ContentPackParser.ParseResult.Success
        assertEquals(1, success.entity.itemsCount)
        assertEquals("dossier", success.entity.moduleType)
    }

    @Test
    fun deepDataBanksIntegrityCheck() {
        // Every dossier contradiction pair must exist inside the dossier evidence items
        for (d in StrategyDataBank.builtInDossiers) {
            val allIds = (d.timeline + d.commsAndLogs + d.documents).map { it.id }.toSet()
            assertTrue("Dossier ${d.id} needs rich evidence count >= 14", allIds.size >= 14)
            for (cid in d.keyContradictionIds) {
                assertTrue("Missing contradiction ID $cid in ${d.id}", cid in allIds)
            }
            assertTrue(d.correctCulprit in d.culpritOptions)
            assertTrue(d.correctMethod in d.methodOptions)
            assertTrue(d.correctMotive in d.motiveOptions)
        }
        assertTrue(StrategyDataBank.builtInGameTheorySims.all { it.turns.size >= 6 })
        assertTrue(EqDataBank.builtInDialogues.all { it.turns.any { t -> t.checkpoint != null } })
        assertTrue(CyberDataBank.builtInCtfChains.all { it.stages.size == 4 })
        assertTrue(CyberDataBank.builtInOlympiadProblems.all { it.steps.size == 3 })
    }

    @Test
    fun gatekeeperDistinguishesStandardYouTubeAndReVanced() {
        val (stdIsYt, stdBadge) = GatekeeperPermissions.classifyYouTubeVariant("com.google.android.youtube", "YouTube")
        val (revIsYt, revBadge) = GatekeeperPermissions.classifyYouTubeVariant("app.revanced.android.youtube", "YouTube")
        val (rvxIsYt, rvxBadge) = GatekeeperPermissions.classifyYouTubeVariant("app.rvx.android.youtube", "YouTube")
        val (tgIsYt, _) = GatekeeperPermissions.classifyYouTubeVariant("org.telegram.messenger", "Telegram")

        assertTrue(stdIsYt)
        assertEquals("Official YouTube", stdBadge)
        assertTrue(revIsYt)
        assertEquals("ReVanced / Mod", revBadge)
        assertTrue(rvxIsYt)
        assertEquals("ReVanced / Mod", rvxBadge)
        assertFalse(tgIsYt)
    }

    @Test
    fun byokDetectsNativeGeminiEndpointCorrectly() {
        assertTrue(ByokLlmClient.isNativeGemini("https://generativelanguage.googleapis.com/v1beta"))
        assertFalse(ByokLlmClient.isNativeGemini("https://api.openai.com/v1"))
        assertFalse(ByokLlmClient.isNativeGemini("https://openrouter.ai/api/v1"))
    }

    @Test
    fun realEmotionCsvParserMapsAll8UniversalEmotions() {
        assertEquals(RealEmotion.ANGER, RealEmotion.fromCsv("anger"))
        assertEquals(RealEmotion.DISGUST, RealEmotion.fromCsv("DISGUST"))
        assertEquals(RealEmotion.FEAR, RealEmotion.fromCsv("fear"))
        assertEquals(RealEmotion.SURPRISE, RealEmotion.fromCsv("surprise"))
        assertEquals(RealEmotion.SADNESS, RealEmotion.fromCsv("sadness"))
        assertEquals(RealEmotion.HAPPINESS, RealEmotion.fromCsv("happiness"))
        assertEquals(RealEmotion.CONTEMPT, RealEmotion.fromCsv("contempt"))
        assertEquals(RealEmotion.NEUTRAL, RealEmotion.fromCsv("neutral"))
    }

    @Test
    fun runtimeCacheBlocksReVancedWhileLeavingStandardYouTubeFree() {
        GatekeeperRuntimeCache.shieldEnabled = true
        GatekeeperRuntimeCache.blockedByPackage = mapOf(
            "app.revanced.android.youtube" to BlockedAppEntity(
                packageName = "app.revanced.android.youtube",
                appName = "YouTube (ReVanced / Mod)",
                isEnabled = true,
                unlockedUntilEpochMs = 0L
            )
        )
        assertNotNull(GatekeeperRuntimeCache.findBlockedNow("app.revanced.android.youtube"))
        assertEquals(null, GatekeeperRuntimeCache.findBlockedNow("com.google.android.youtube"))
        GatekeeperRuntimeCache.shieldEnabled = false
    }

    @Test
    fun motivationLibraryHasOver70UniqueRussianQuotesAndRandomSplit() {
        assertTrue("Need at least 70 quotes, got ${MotivationLibrary.quotesRu.size}", MotivationLibrary.quotesRu.size >= 70)
        assertEquals(MotivationLibrary.quotesRu.size, MotivationLibrary.quotesRu.distinct().size)

        val first = MotivationLibrary.pickRandomQuote(isRussian = true)
        val second = MotivationLibrary.pickRandomQuote(exclude = first, isRussian = true)
        assertTrue(first.isNotBlank())
        assertTrue(second.isNotBlank())
        assertTrue(first != second)

        val (lead, punch) = MotivationLibrary.splitQuoteLeadAndPunch(MotivationLibrary.quotesRu.first())
        assertTrue(lead.isNotBlank())
        assertTrue(punch.isNotBlank())
    }

    @Test
    fun restScheduleAndMonthlyVacation30DayGateWork() {
        val freshUser = UserSettings(totalActiveDays = 14)
        assertFalse("Vacation must stay locked before 30 active days", freshUser.canTakeMonthlyVacation)

        val veteranUser = UserSettings(totalActiveDays = 30)
        assertTrue("Vacation unlocks at 30 active days", veteranUser.canTakeMonthlyVacation)

        val today = veteranUser.todayDate()
        val withBreather = veteranUser.copy(breatherActiveDayKey = today.toString())
        assertNotNull(withBreather.activeExemptionReason())

        val withRestDay = veteranUser.copy(restDaysCsv = today.dayOfWeek.value.toString())
        assertNotNull(withRestDay.activeExemptionReason())

        val normalDay = veteranUser.copy(restDaysCsv = "", freeHoursEnabled = false)
        assertNull(normalDay.activeExemptionReason())
    }

    @Test
    fun fullBackupTxtRoundTripPreservesAllMemory() {
        val original = KairosMemorySnapshot(
            exportedAt = 1_700_000_000_000L,
            settings = BackupSettingsDto(
                language = "ru",
                themeMode = "liquid_glass",
                fontMode = "serif",
                aiSmartNotesEnabled = false,
                routineDefaultChecked = true,
                utcOffsetHours = 5,
                unlockRewardMode = "until_end_of_day",
                restDaysCsv = "6,7",
                weeklyBreathersAllowed = 2,
                totalActiveDays = 34,
                streakDays = 12,
                yandexMusicUrl = "https://music.yandex.ru/users/test/playlists/1",
                lastChessUrl = "https://lichess.org/learn#/7"
            ),
            goals = listOf(
                BackupGoalDto(title = "Английский", targetMinutes = 40, isPinned = true, kind = "ASPIRATION", isRoutine = false, colorKey = "emerald"),
                BackupGoalDto(title = "Холодный душ", kind = "ASPIRATION", isRoutine = true, colorKey = "cyan"),
                BackupGoalDto(title = "Пропылесосить", kind = "DAILY", createdDateIso = "2026-12-11", colorKey = "amber")
            ),
            activityLogs = listOf(BackupActivityLogDto(title = "Код", durationMinutes = 60, dateIso = "2026-12-10", verifiedByAi = true)),
            geminiShortcuts = listOf(
                BackupGeminiShortcutDto(
                    title = "Мой чат стратегии",
                    promptText = "Дай задачу",
                    chatUrl = "https://gemini.google.com/app/abc123"
                )
            ),
            quickLaunchItems = listOf(
                BackupQuickLaunchDto(title = "Чистый код", kind = "PDF", targetUri = "content://doc/42", lastPage = 87, totalPages = 420)
            ),
            blockedApps = listOf(BackupBlockedAppDto("app.revanced.android.youtube", "YouTube ReVanced", true)),
            dayItemRecords = listOf(
                BackupDayItemRecordDto(
                    dateIso = "2026-12-11",
                    itemKey = "routine_4",
                    titleSnapshot = "Холодный душ",
                    kind = "ROUTINE",
                    completed = false,
                    colorKey = "cyan"
                )
            )
        )

        val txt = FullBackupManager.formatAsTxt(original)
        assertTrue(txt.contains("NOESIS"))
        assertTrue(txt.contains("Мой чат стратегии"))

        val parsed = FullBackupManager.parseFromTxt(txt).getOrThrow()
        assertEquals("liquid_glass", parsed.settings.themeMode)
        assertEquals("serif", parsed.settings.fontMode)
        assertFalse(parsed.settings.aiSmartNotesEnabled)
        assertTrue(parsed.settings.routineDefaultChecked)
        assertEquals(34, parsed.settings.totalActiveDays)
        assertEquals(3, parsed.goals.size)
        assertEquals("emerald", parsed.goals[0].colorKey)
        assertTrue(parsed.goals[1].isRoutine)
        assertEquals("DAILY", parsed.goals[2].kind)
        assertEquals(87, parsed.quickLaunchItems.first().lastPage)
        assertEquals(420, parsed.quickLaunchItems.first().totalPages)
        assertEquals("https://gemini.google.com/app/abc123", parsed.geminiShortcuts.first().chatUrl)
        assertEquals("https://lichess.org/learn#/7", parsed.settings.lastChessUrl)
        assertEquals(1, parsed.blockedApps.size)
        assertEquals(1, parsed.dayItemRecords.size)
        assertFalse(parsed.dayItemRecords.first().completed)

        // Legacy KAIROS marker compatibility
        val legacyTxt = txt
            .replace("=== NOESIS_STATE_DATA_START ===", "=== KAIROS_STATE_DATA_START ===")
            .replace("=== NOESIS_STATE_DATA_END ===", "=== KAIROS_STATE_DATA_END ===")
        assertEquals(34, FullBackupManager.parseFromTxt(legacyTxt).getOrThrow().settings.totalActiveDays)
    }

    @Test
    fun affectNetHqLabelMappingAndNaturalHumanCuesAreValid() {
        assertEquals(9, RealEmotion.entries.size)
        for (lbl in 0..6) {
            assertNotNull("Label $lbl must map to RealEmotion", RealEmotion.fromAffectNetHqLabel(lbl))
        }
        assertEquals(RealEmotion.HAPPINESS, RealEmotion.fromAffectNetHqLabel(3))
        assertEquals(RealEmotion.TIRED, RealEmotion.fromCsv("tired"))
        for (emo in RealEmotion.entries) {
            assertTrue("Non-blank human cue for ${emo.key}", emo.humanCueRu.isNotBlank())
            assertFalse("No robotic AU codes in human cue for ${emo.key}", emo.humanCueRu.contains("AU"))
        }
    }

    @Test
    fun customAggregatorUrlAndReasoningThinkExtractionWork() {
        assertEquals(
            "https://my-proxy.org/v1/chat/completions",
            ByokLlmClient.normalizeOpenAiUrl("https://my-proxy.org/v1")
        )
        assertEquals(
            "https://my-proxy.org/api/v1/chat/completions",
            ByokLlmClient.normalizeOpenAiUrl("https://my-proxy.org/api/v1/")
        )
        assertEquals(
            "https://my-proxy.org/v1/chat/completions",
            ByokLlmClient.normalizeOpenAiUrl("https://my-proxy.org/v1/chat/completions")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            ByokLlmClient.normalizeOpenAiUrl("https://generativelanguage.googleapis.com/v1beta/openai")
        )

        val reasoningOutput = """
            <think>
            Let's check the user's proof carefully {note: 40 min}. Seems genuine.
            </think>
            ```json
            {"approved": true, "estimatedMinutes": 40, "verdict": "Отличная работа", "summaryNote": "Прошёл функции Python"}
            ```
        """.trimIndent()
        val extracted = ContentPackParser.extractJsonObject(reasoningOutput)
        val decoded = ContentPackParser.json.decodeFromString(AiJudgeVerdict.serializer(), extracted)
        assertTrue(decoded.approved)
        assertEquals(40, decoded.estimatedMinutes)
        assertEquals("Прошёл функции Python", decoded.summaryNote)
    }

    @Test
    fun allSignatureThemesAutoSystemAndLegacyIdsResolveCleanly() {
        assertEquals(8, NoesisThemeMode.entries.size)
        assertEquals("auto", UserSettings().themeMode)
        assertEquals(NoesisThemeMode.PURE_BLACK, NoesisThemeMode.resolveEffective(NoesisThemeMode.AUTO, isSystemDark = true))
        assertEquals(NoesisThemeMode.SKY_LIGHT, NoesisThemeMode.resolveEffective(NoesisThemeMode.AUTO, isSystemDark = false))
        assertTrue(paletteForTheme(NoesisThemeMode.AUTO, isSystemDark = true).isDark)
        assertFalse(paletteForTheme(NoesisThemeMode.AUTO, isSystemDark = false).isDark)
        assertFalse(paletteForTheme(NoesisThemeMode.SKY_LIGHT).isDark)
        assertTrue(paletteForTheme(NoesisThemeMode.PURE_BLACK).isDark)
        assertEquals(7, LauncherIconStyle.entries.size)
        assertEquals(LauncherIconStyle.SKY, LauncherIconStyle.fromId("sky"))
        assertEquals(LauncherIconStyle.BLACK, LauncherIconStyle.fromId("black"))
        assertEquals(CardVisualStyle.FLAT, paletteForTheme(NoesisThemeMode.OBSIDIAN).cardStyle)
        assertEquals(CardVisualStyle.FLAT, paletteForTheme(NoesisThemeMode.LIGHT).cardStyle)
        assertFalse(paletteForTheme(NoesisThemeMode.LIGHT).isDark)
        assertFalse(paletteForTheme(NoesisThemeMode.LIGHT).isGlass)
        assertEquals(CardVisualStyle.LIQUID_GLASS, paletteForTheme(NoesisThemeMode.LIQUID_GLASS).cardStyle)
        assertTrue(paletteForTheme(NoesisThemeMode.LIQUID_GLASS).isGlass)
        assertEquals(CardVisualStyle.BRUSHED_METAL, paletteForTheme(NoesisThemeMode.ONYX_METAL).cardStyle)
        assertEquals(CardVisualStyle.SOFT_ELEVATED, paletteForTheme(NoesisThemeMode.LATTE_CREAM).cardStyle)
        assertFalse(paletteForTheme(NoesisThemeMode.LATTE_CREAM).isDark)

        // Legacy theme ID compatibility
        assertEquals(NoesisThemeMode.LIQUID_GLASS, NoesisThemeMode.fromId("aurora_glass"))
        assertEquals(NoesisThemeMode.LIQUID_GLASS, NoesisThemeMode.fromId("amethyst_glass"))
        assertEquals(NoesisThemeMode.ONYX_METAL, NoesisThemeMode.fromId("emerald_glass"))
        assertEquals(NoesisThemeMode.OBSIDIAN, NoesisThemeMode.fromId("midnight"))

        assertEquals(3, NoesisFontMode.entries.size)
        for (fm in NoesisFontMode.entries) {
            assertNotNull(typographyForMode(fm))
        }

        // Rolling 30d minutes never clips at month boundary
        val jan1 = java.time.LocalDate.of(2027, 1, 1)
        val logs = listOf(
            ActivityLogEntity(title = "Код", durationMinutes = 60, dateIso = "2026-12-31"),
            ActivityLogEntity(title = "Англ", durationMinutes = 40, dateIso = "2027-01-01"),
            ActivityLogEntity(title = "Старое", durationMinutes = 90, dateIso = "2026-11-20")
        )
        assertEquals(100, computeRolling30dMinutes(logs, jan1))
        assertNotNull(goalColorForKey("emerald"))
    }

    @Test
    fun multilingualSegmenterSplitsMixedEnRuAndCjkCleanly() {
        val runs = MultilingualSegmenter.segmentMixedLine("supplements - полезные пищевые добавки витамины")
        assertEquals(2, runs.size)
        assertEquals("en", runs[0].langCode)
        assertEquals("supplements", runs[0].text)
        assertEquals("ru", runs[1].langCode)
        assertEquals("полезные пищевые добавки витамины", runs[1].text)

        val jpRuns = MultilingualSegmenter.segmentMixedLine("こんにちは — привет")
        assertEquals(2, jpRuns.size)
        assertEquals("ja", jpRuns[0].langCode)
        assertEquals("ru", jpRuns[1].langCode)

        val zhRuns = MultilingualSegmenter.segmentMixedLine("学习 — учиться")
        assertEquals(2, zhRuns.size)
        assertEquals("zh", zhRuns[0].langCode)
        assertEquals("ru", zhRuns[1].langCode)

        val units = MultilingualSegmenter.splitIntoUnits(
            plainText = "First sentence. Second sentence!\nНовый абзац.",
            granularity = TtsGranularity.SENTENCE
        )
        assertEquals(3, units.size)
        assertEquals("en", units[0].runs.first().langCode)
        assertEquals("ru", units[2].runs.first().langCode)
    }

    @Test
    fun richTextCodecHandlesHighlightBoxesEditsAndBackwardCompat() {
        val plain = RichTextCodec.decode("Обычный старый текст без стилей")
        assertEquals("Обычный старый текст без стилей", plain.text)
        assertTrue(plain.spans.isEmpty())
        assertEquals("Обычный старый текст без стилей", RichTextCodec.encode(plain))

        val text = "Важная инструкция по Python"
        val styledSpans = RichTextCodec.applyStyleToRange(
            textLength = text.length,
            spans = emptyList(),
            rangeStart = 0,
            rangeEnd = 6
        ) { it.copy(bold = true, bgKey = "red") }

        val encoded = RichTextCodec.encode(RichTextDoc(text = text, spans = styledSpans))
        assertTrue(encoded.startsWith("{\"rt\":"))
        val decoded = RichTextCodec.decode(encoded)
        assertEquals(text, decoded.text)
        assertEquals(1, decoded.spans.size)
        assertTrue(decoded.spans[0].bold)
        assertEquals("red", decoded.spans[0].bgKey)

        // Inserting prefix shifts span forward accurately
        val shifted = RichTextCodec.adjustSpansOnEdit(
            oldText = text,
            newText = ">> $text",
            oldSpans = decoded.spans,
            activeBrush = RichBrush()
        )
        assertEquals(3, shifted[0].start)
        assertEquals(9, shifted[0].end)
        assertEquals("red", shifted[0].bgKey)
    }

    @Test
    fun blockerPasswordGuardAntiAutopilotAndCooldownResetWork() {
        val challenge = BlockerPasswordGuard.generateFrictionChallenge()
        assertEquals(11, challenge.length)
        assertEquals('-', challenge[3])
        assertEquals('-', challenge[7])

        // Master key is case-insensitive, friction challenge is case-sensitive
        assertTrue(
            BlockerPasswordGuard.verifyUnlock(
                enteredMasterKey = "noesis-github-focus",
                expectedMasterKey = BlockerPasswordGuard.DEFAULT_GITHUB_KEY,
                enteredChallenge = challenge,
                expectedChallenge = challenge
            )
        )
        assertFalse(
            BlockerPasswordGuard.verifyUnlock(
                enteredMasterKey = "WRONG-KEY",
                expectedMasterKey = BlockerPasswordGuard.DEFAULT_GITHUB_KEY,
                enteredChallenge = challenge,
                expectedChallenge = challenge
            )
        )
        assertFalse(
            BlockerPasswordGuard.verifyUnlock(
                enteredMasterKey = BlockerPasswordGuard.DEFAULT_GITHUB_KEY,
                expectedMasterKey = BlockerPasswordGuard.DEFAULT_GITHUB_KEY,
                enteredChallenge = "ZZZ-999-aaa",
                expectedChallenge = challenge
            )
        )

        val now = 1_700_000_000_000L
        val pendingReset = UserSettings(passwordResetUnlockAtMs = now + 60_000L)
        assertFalse(BlockerPasswordGuard.isResetReady(pendingReset, now))
        assertEquals(60L, BlockerPasswordGuard.resetRemainingSec(pendingReset, now))
        assertTrue(BlockerPasswordGuard.isResetReady(pendingReset, now + 60_000L))
    }

    @Test
    fun perWeekdayFreeHoursAndConfigurableVacationPolicyWork() {
        val now = UserSettings().nowZoned()
        val todayIso = now.dayOfWeek.value
        val curHour = now.hour

        val scheduleJson = ScheduleJsonCodec.encodeWeekdayMap(
            mapOf(
                todayIso to WeekdaySchedule(
                    restAllDay = false,
                    freeHoursEnabled = true,
                    startHour = curHour,
                    endHour = (curHour + 1) % 24
                )
            )
        )
        val settings = UserSettings(
            perDayFreeHoursEnabled = true,
            perDayFreeHoursJson = scheduleJson,
            totalActiveDays = 15,
            vacationRequiredActiveDays = 15,
            vacationDurationDays = 10
        )
        assertNotNull("Current hour in per-weekday schedule must exempt", settings.activeExemptionReason())
        assertTrue("Configurable 15-day vacation gate must unlock at 15 active days", settings.canTakeMonthlyVacation)
        assertEquals(10, settings.vacationDurationDays)

        val lockedAt14 = settings.copy(totalActiveDays = 14)
        assertFalse(lockedAt14.canTakeMonthlyVacation)
    }

    @Test
    fun customMotivationQuotesAndPipeDividerWork() {
        val customRaw = """
            # comment line ignored
            Меньше шума | Делай шаг прямо сейчас
            Вторая своя цитата | Держи фокус
        """.trimIndent()

        val parsed = MotivationLibrary.parseCustomQuotes(customRaw)
        assertEquals(2, parsed.size)

        val picked = MotivationLibrary.pickQuoteForSettings(
            sourceMode = "custom",
            customRaw = customRaw,
            exclude = parsed[0],
            isRussian = true
        )
        assertEquals(parsed[1], picked)

        val (lead, punch) = MotivationLibrary.splitQuoteLeadAndPunch("Меньше шума | Делай шаг прямо сейчас")
        assertEquals("Меньше шума", lead)
        assertEquals("Делай шаг прямо сейчас", punch)
    }

    @Test
    fun webAdBlockerFiltersTrackersAndAllowsCleanSites() {
        assertTrue(WebAdBlocker.shouldBlockHost("googleads.g.doubleclick.net"))
        assertTrue(WebAdBlocker.shouldBlockHost("an.yandex.ru"))
        assertTrue(WebAdBlocker.shouldBlockHost("mc.yandex.ru"))
        assertFalse(WebAdBlocker.shouldBlockHost("lichess.org"))
        assertFalse(WebAdBlocker.shouldBlockHost("en.wikipedia.org"))
        assertFalse(WebAdBlocker.shouldBlockHost(null))
    }

    @Test
    fun fullBackupV2PreservesAllNewSettingsRichNotesAndOrder() {
        val snapshot = KairosMemorySnapshot(
            schemaVersion = 2,
            exportedAt = 1_750_000_000_000L,
            settings = BackupSettingsDto(
                language = "en",
                themeMode = "onyx_metal",
                launcherIconAlias = "glass",
                gatekeeperEnabled = true,
                aiUnlockEnabled = false,
                clearFromRecentsEnabled = true,
                unlockRewardMode = "minutes",
                defaultTokenMinutes = 45,
                blockerLockActivated = true,
                blockerMasterKey = "MY-SECRET-KEY",
                shortsBlockerEnabled = true,
                shortsBlockMode = "daily_allowance",
                shortsDailyMinutes = 12,
                shortsPlatformsCsv = "youtube,instagram",
                motivationEnabled = true,
                motivationSourceMode = "custom",
                customMotivationQuotesRaw = "Line 1 | Punch 1",
                perDayFreeHoursEnabled = true,
                perDayFreeHoursJson = "{\"6\":{\"restAllDay\":true}}",
                vacationRequiredActiveDays = 15,
                vacationDurationDays = 10,
                showFacesTab = false,
                webTabMode = "browser",
                lastBrowserUrl = "https://kotlinlang.org",
                webAdBlockEnabled = true,
                showMusicCard = true,
                musicProvider = "spotify",
                showAiShortcutsSection = true,
                defaultAiApp = "chatgpt",
                ttsRatesJson = "{\"en\":0.9,\"ru\":1.15}",
                autoBackupEnabled = true
            ),
            goals = listOf(
                BackupGoalDto(title = "Task A", details = "{\"rt\":1,\"text\":\"Hi\",\"spans\":[]}", sortOrder = 2),
                BackupGoalDto(title = "Task B", sortOrder = 1)
            ),
            richNotes = listOf(
                BackupRichNoteDto(
                    title = "English Vocab",
                    richBody = "{\"rt\":1,\"text\":\"supplements - добавки\",\"spans\":[{\"start\":0,\"end\":11,\"bold\":true,\"bgKey\":\"red\"}]}",
                    plainPreview = "supplements - добавки",
                    colorKey = "blue",
                    folderTag = "english",
                    isPinned = true,
                    primaryLatinLang = "en"
                )
            ),
            dayItemRecords = listOf(
                BackupDayItemRecordDto(
                    dateIso = "2026-12-14",
                    itemKey = "screen_time_summary",
                    titleSnapshot = "YT 18m • TG 12m",
                    kind = "SCREEN_TIME",
                    completed = true
                )
            )
        )

        val txt = FullBackupManager.formatAsTxt(snapshot)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()

        assertEquals(2, restored.schemaVersion)
        assertEquals("glass", restored.settings.launcherIconAlias)
        assertFalse(restored.settings.aiUnlockEnabled)
        assertTrue(restored.settings.shortsBlockerEnabled)
        assertEquals("daily_allowance", restored.settings.shortsBlockMode)
        assertEquals(12, restored.settings.shortsDailyMinutes)
        assertEquals(15, restored.settings.vacationRequiredActiveDays)
        assertEquals(10, restored.settings.vacationDurationDays)
        assertFalse(restored.settings.showFacesTab)
        assertEquals("browser", restored.settings.webTabMode)
        assertEquals("spotify", restored.settings.musicProvider)
        assertEquals("chatgpt", restored.settings.defaultAiApp)
        assertEquals("{\"en\":0.9,\"ru\":1.15}", restored.settings.ttsRatesJson)
        assertEquals(2, restored.goals[0].sortOrder)
        assertEquals(1, restored.richNotes.size)
        assertEquals("English Vocab", restored.richNotes[0].title)
        assertEquals("english", restored.richNotes[0].folderTag)
        assertEquals("SCREEN_TIME", restored.dayItemRecords[0].kind)
    }

    @Test
    fun fieldOpsDataBankHas27ValidBilingualMissions() {
        val missions = FieldOpsDataBank.defaultMissionEntities()
        assertEquals(27, missions.size)
        assertEquals(27, missions.map { it.builtInKey }.distinct().size)
        val validContexts = setOf(FieldOpsDataBank.CTX_LIVE, FieldOpsDataBank.CTX_TEXT, FieldOpsDataBank.CTX_SELF)
        for (m in missions) {
            assertTrue(m.level in 1..3)
            assertTrue(m.contextType in validContexts)
            assertTrue(m.titleRu.isNotBlank())
            assertTrue(m.titleEn.isNotBlank())
            assertTrue(m.briefingRu.isNotBlank())
            assertTrue(m.briefingEn.isNotBlank())
        }
        assertEquals(9, missions.count { it.level == 1 })
        assertEquals(9, missions.count { it.level == 2 })
        assertEquals(9, missions.count { it.level == 3 })
    }

    @Test
    fun argumentationBanksXRaySparringSteelmanAreValid() {
        val validTagIds = ArgumentationDataBank.tags.map { it.id }.toSet()
        assertEquals(8, ArgumentationDataBank.builtInXRayCases.size)
        for (c in ArgumentationDataBank.builtInXRayCases) {
            val traps = c.segments.filter { it.trapTagId != null }
            val clean = c.segments.filter { it.trapTagId == null }
            assertTrue("X-Ray ${c.id} needs >=2 traps", traps.size >= 2)
            assertTrue("X-Ray ${c.id} needs >=1 clean clause", clean.isNotEmpty())
            for (t in traps) {
                assertTrue(t.trapTagId in validTagIds)
                assertEquals(4, t.optionTagIds.size)
                assertTrue(t.trapTagId in t.optionTagIds)
                assertTrue(t.counterMoveRu.isNotBlank() && t.counterMoveEn.isNotBlank())
            }
            // Verify JSON codec round-trip for AI saved cases
            val redecoded = ArgumentationAiClient.decodeXRayCase(ArgumentationAiClient.encodeXRayCase(c))
            assertNotNull(redecoded)
            assertEquals(c.segments.size, redecoded!!.segments.size)
        }

        assertEquals(5, ArgumentationDataBank.builtInSparringScenarios.size)
        for (s in ArgumentationDataBank.builtInSparringScenarios) {
            assertTrue("Sparring ${s.id} needs >=4 turns", s.turns.size >= 4)
            for (turn in s.turns) {
                assertEquals(3, turn.options.size)
                assertTrue("Turn ${turn.turnNumber} in ${s.id} must have a positive move", turn.options.any { it.initiativeDelta > 0 })
            }
        }

        assertEquals(6, ArgumentationDataBank.builtInSteelmanCases.size)
        for (st in ArgumentationDataBank.builtInSteelmanCases) {
            assertEquals(3, st.steelmanOptionsRu.size)
            assertEquals(3, st.steelmanOptionsEn.size)
            assertEquals(3, st.flawOptionsRu.size)
            assertEquals(3, st.flawOptionsEn.size)
            assertTrue(st.correctSteelmanIdx in 0..2)
            assertTrue(st.correctFlawIdx in 0..2)
        }
    }

    @Test
    fun calibrationMathComputesExactBrierScoreBucketsAndDueCount() {
        val today = "2026-12-14"
        val items = listOf(
            // 80% happened => (0.8 - 1.0)^2 = 0.04
            CalibrationForecastEntity(
                statement = "Client approves scope",
                confidencePercent = 80,
                createdDateIso = "2026-12-10",
                checkDateIso = "2026-12-12",
                status = CalibrationMath.STATUS_HAPPENED
            ),
            // 90% missed => (0.9 - 0.0)^2 = 0.81
            CalibrationForecastEntity(
                statement = "Ships without bug",
                confidencePercent = 90,
                createdDateIso = "2026-12-10",
                checkDateIso = "2026-12-13",
                status = CalibrationMath.STATUS_DID_NOT_HAPPEN
            ),
            // Canceled must be excluded from Brier math!
            CalibrationForecastEntity(
                statement = "Meeting canceled",
                confidencePercent = 95,
                createdDateIso = "2026-12-10",
                checkDateIso = "2026-12-13",
                status = CalibrationMath.STATUS_CANCELED
            ),
            // Pending due today
            CalibrationForecastEntity(
                statement = "Reply arrives today",
                confidencePercent = 70,
                createdDateIso = "2026-12-12",
                checkDateIso = "2026-12-14",
                status = CalibrationMath.STATUS_PENDING
            ),
            // Pending future
            CalibrationForecastEntity(
                statement = "Future event",
                confidencePercent = 65,
                createdDateIso = "2026-12-14",
                checkDateIso = "2026-12-20",
                status = CalibrationMath.STATUS_PENDING
            )
        )

        val summary = CalibrationMath.computeSummary(items, today)
        assertEquals(2, summary.resolvedCount)
        assertEquals(2, summary.pendingCount)
        assertEquals(1, summary.dueCount)
        // Expected Brier = (0.04 + 0.81) / 2 = 0.425
        assertEquals(0.425, summary.meanBrierScore!!, 1e-6)
        assertEquals(0.85, summary.meanConfidence!!, 1e-6)
        assertEquals(0.50, summary.actualHitRate!!, 1e-6)
        assertEquals(0.35, summary.overconfidenceDelta!!, 1e-6)
        assertEquals(5, summary.buckets.size)
        assertEquals(1, summary.buckets[3].count) // 80-89%
        assertEquals(1f, summary.buckets[3].actualHitRate, 1e-5f)
        assertEquals(1, summary.buckets[4].count) // 90-99%
        assertEquals(0f, summary.buckets[4].actualHitRate, 1e-5f)
    }

    @Test
    fun fullBackupV3PreservesFieldOpsArgumentationAndCalibration() {
        val snap = KairosMemorySnapshot(
            schemaVersion = 3,
            exportedAt = 1_760_000_000_000L,
            settings = BackupSettingsDto(
                showFieldOpsModule = false,
                showArgumentationModule = true,
                showCalibrationModule = false,
                fieldMissionsSeeded = true,
                lastCalibrationAuditText = "Watch 90% overconfidence on deadlines."
            ),
            dayItemRecords = listOf(
                BackupDayItemRecordDto(
                    dateIso = "2026-12-14",
                    itemKey = "field_op_7",
                    titleSnapshot = "Спокойная пауза 2 секунды",
                    kind = "FIELD_OP",
                    completed = true,
                    colorKey = "violet",
                    detailsSnapshot = "Контекст: переговоры • Вывод: оппонент сам уточнил условия"
                )
            ),
            fieldMissions = listOf(
                BackupFieldMissionDto(
                    builtInKey = "",
                    level = 2,
                    contextType = "LIVE",
                    titleRu = "Своя миссия",
                    titleEn = "Custom mission",
                    briefingRu = "Держать ровный голос",
                    briefingEn = "Keep voice calm",
                    isCustom = true,
                    completedCount = 3
                )
            ),
            fieldMissionLogs = listOf(
                BackupFieldMissionLogDto(
                    dateIso = "2026-12-14",
                    missionTitleSnapshot = "Спокойная пауза 2 секунды",
                    level = 2,
                    contextType = "LIVE",
                    contextNote = "Созвон с клиентом",
                    reactionNote = "Сделал шаг навстречу",
                    takeawayNote = "Пауза сильнее оправданий"
                )
            ),
            calibrationForecasts = listOf(
                BackupCalibrationForecastDto(
                    statement = "Дедлайн перенесут",
                    category = "DEALS",
                    confidencePercent = 78,
                    createdDateIso = "2026-12-10",
                    checkDateIso = "2026-12-14",
                    status = CalibrationMath.STATUS_HAPPENED,
                    resolutionNote = "Сработал ранний сигнал в чате",
                    resolvedDateIso = "2026-12-14"
                )
            ),
            customChallenges = listOf(
                BackupCustomChallengeDto(
                    moduleType = "arg_xray",
                    subtype = "xray",
                    title = "AI Scope Creep",
                    payloadJson = "{\"id\":\"ai_1\"}"
                )
            )
        )

        val txt = FullBackupManager.formatAsTxt(snap)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()

        assertEquals(3, restored.schemaVersion)
        assertFalse(restored.settings.showFieldOpsModule)
        assertTrue(restored.settings.showArgumentationModule)
        assertFalse(restored.settings.showCalibrationModule)
        assertTrue(restored.settings.fieldMissionsSeeded)
        assertEquals("Watch 90% overconfidence on deadlines.", restored.settings.lastCalibrationAuditText)
        assertEquals("FIELD_OP", restored.dayItemRecords.first().kind)
        assertTrue(restored.dayItemRecords.first().detailsSnapshot.contains("переговоры"))
        assertEquals(1, restored.fieldMissions.size)
        assertEquals(3, restored.fieldMissions.first().completedCount)
        assertEquals(1, restored.fieldMissionLogs.size)
        assertEquals("Пауза сильнее оправданий", restored.fieldMissionLogs.first().takeawayNote)
        assertEquals(1, restored.calibrationForecasts.size)
        assertEquals(78, restored.calibrationForecasts.first().confidencePercent)
        assertEquals(1, restored.customChallenges.size)
        assertEquals("arg_xray", restored.customChallenges.first().moduleType)
    }

    @Test
    fun richTextCodecSupportsUnderlineAndKeepHeadingsH1H2() {
        val doc = RichTextDoc(
            rt = 1,
            text = "HeaderOne SubHeader KeyWord",
            spans = listOf(
                RichSpan(start = 0, end = 9, sizeKey = "h1"),
                RichSpan(start = 10, end = 19, sizeKey = "h2"),
                RichSpan(start = 20, end = 27, underline = true, bold = true)
            )
        )
        val encoded = RichTextCodec.encode(doc)
        val decoded = RichTextCodec.decode(encoded)

        assertEquals(doc.text, decoded.text)
        assertEquals(3, decoded.spans.size)
        assertEquals("h1", decoded.spans[0].sizeKey)
        assertEquals("h2", decoded.spans[1].sizeKey)
        assertTrue(decoded.spans[2].underline)
        assertTrue(decoded.spans[2].bold)

        val annotated = RichTextCodec.buildAnnotated(decoded, isDark = true, baseFontSizeSp = 16f)
        assertEquals(doc.text, annotated.text)
        assertEquals(3, annotated.spanStyles.size)
        assertEquals(FontWeight.Bold, annotated.spanStyles[0].item.fontWeight)
        assertEquals(16f * 1.42f, annotated.spanStyles[0].item.fontSize.value, 0.01f)
        assertEquals(FontWeight.SemiBold, annotated.spanStyles[1].item.fontWeight)
        assertEquals(16f * 1.18f, annotated.spanStyles[1].item.fontSize.value, 0.01f)
        assertTrue(annotated.spanStyles[2].item.textDecoration!!.contains(TextDecoration.Underline))
    }

    @Test
    fun keepChecklistCodecAndAdaptiveColorsRoundTrip() {
        val converted = KeepChecklistCodec.fromRichBody("☐ Buy milk\n☑ Read chapter")
        assertEquals(2, converted.size)
        assertEquals("Buy milk", converted[0].text)
        assertFalse(converted[0].checked)
        assertEquals("Read chapter", converted[1].text)
        assertTrue(converted[1].checked)

        val encoded = KeepChecklistCodec.encode(converted)
        val decoded = KeepChecklistCodec.decode(encoded)
        assertEquals(converted, decoded)
        assertEquals("Buy milk\nRead chapter", KeepChecklistCodec.toPlainBody(decoded))

        assertEquals(KeepNoteColor.CORAL, KeepNoteColor.fromKey("coral"))
        assertEquals(KeepNoteColor.CORAL, KeepNoteColor.fromKey("rose"))
        assertEquals(KeepNoteColor.STORM, KeepNoteColor.fromKey("blue"))
        assertEquals(KeepNoteColor.DEFAULT, KeepNoteColor.fromKey("unknown_color_xyz"))
        assertEquals(KeepBackgroundPreset.TWILIGHT_CITY, KeepBackgroundPreset.fromKey("twilight_city"))
    }

    @Test
    fun multilingualTtsVoiceScorerRanksNeuralOfflineAboveLegacy() {
        val offlineNeural = MultilingualTtsController.scoreVoiceNameAndFeatures(
            voiceName = "ru-ru-x-ruf-local",
            quality = Voice.QUALITY_VERY_HIGH,
            isOffline = true
        )
        val networkNeural = MultilingualTtsController.scoreVoiceNameAndFeatures(
            voiceName = "ru-ru-x-ruf-network",
            quality = Voice.QUALITY_HIGH,
            isOffline = false
        )
        val legacyCompact = MultilingualTtsController.scoreVoiceNameAndFeatures(
            voiceName = "ru-ru-l-compact",
            quality = Voice.QUALITY_LOW,
            isOffline = true
        )
        val espeakLegacy = MultilingualTtsController.scoreVoiceNameAndFeatures(
            voiceName = "espeak-ru",
            quality = Voice.QUALITY_LOW,
            isOffline = true
        )

        assertTrue(offlineNeural > networkNeural)
        assertTrue(networkNeural > legacyCompact)
        assertTrue(offlineNeural > espeakLegacy)
    }

    @Test
    fun argumentationSparringSteelmanCodecsAndOverrideMerge() {
        val sampleSparring = ArgumentationDataBank.builtInSparringScenarios.first()
        val encodedSparring = ArgumentationAiClient.encodeSparringScenario(sampleSparring)
        val decodedSparring = ArgumentationAiClient.decodeSparringScenario(encodedSparring)
        assertNotNull(decodedSparring)
        assertEquals(sampleSparring, decodedSparring)

        val sampleSteelman = ArgumentationDataBank.builtInSteelmanCases.first()
        val encodedSteelman = ArgumentationAiClient.encodeSteelmanCase(sampleSteelman)
        val decodedSteelman = ArgumentationAiClient.decodeSteelmanCase(encodedSteelman)
        assertNotNull(decodedSteelman)
        assertEquals(sampleSteelman, decodedSteelman)

        val customNew = sampleSparring.copy(id = "custom_sparring_99", titleEn = "Custom Room Trap")
        val overriddenFirst = sampleSparring.copy(titleEn = "Edited Built-In Title")
        val merged = ArgumentationAiClient.mergeBuiltInsWithCustom(
            builtIns = ArgumentationDataBank.builtInSparringScenarios,
            customs = listOf(customNew, overriddenFirst),
            idOf = { it.id }
        )

        assertEquals("custom_sparring_99", merged.first().id)
        assertEquals(ArgumentationDataBank.builtInSparringScenarios.size + 1, merged.size)
        val replaced = merged.first { it.id == sampleSparring.id }
        assertEquals("Edited Built-In Title", replaced.titleEn)
        assertEquals(1, merged.count { it.id == sampleSparring.id })
    }

    @Test
    fun fullBackupV4PreservesKeepNotesNeuralTtsAndCrossProfilePrefs() {
        val snap = KairosMemorySnapshot(
            schemaVersion = 4,
            exportedAt = 1_760_100_000_000L,
            settings = BackupSettingsDto(
                facesInBottomBar = true,
                musicConfigured = true,
                musicProfilePref = "work",
                aiAppConfigured = true,
                aiProfilePref = "personal",
                ttsEnginePkg = "com.google.android.tts",
                ttsVoicesJson = "{\"ru\":\"ru-ru-x-ruf-local\"}",
                ttsPitch = 1.05f,
                notesSortMode = "created"
            ),
            richNotes = listOf(
                BackupRichNoteDto(
                    title = "Work Checklist",
                    richBody = "",
                    plainPreview = "Item",
                    colorKey = "sage",
                    backgroundKey = "twilight_city",
                    isPinned = true,
                    isArchived = true,
                    isChecklist = true,
                    checklistJson = "[{\"id\":\"a1\",\"text\":\"Item\",\"checked\":true}]",
                    mediaPathsJson = "[\"/data/img1.jpg\"]"
                )
            )
        )

        val txt = FullBackupManager.formatAsTxt(snap)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()

        assertEquals(4, restored.schemaVersion)
        assertTrue(restored.settings.facesInBottomBar)
        assertTrue(restored.settings.musicConfigured)
        assertEquals("work", restored.settings.musicProfilePref)
        assertTrue(restored.settings.aiAppConfigured)
        assertEquals("personal", restored.settings.aiProfilePref)
        assertEquals("com.google.android.tts", restored.settings.ttsEnginePkg)
        assertEquals("{\"ru\":\"ru-ru-x-ruf-local\"}", restored.settings.ttsVoicesJson)
        assertEquals(1.05f, restored.settings.ttsPitch, 1e-4f)
        assertEquals("created", restored.settings.notesSortMode)

        assertEquals(1, restored.richNotes.size)
        val note = restored.richNotes.first()
        assertEquals("sage", note.colorKey)
        assertEquals("twilight_city", note.backgroundKey)
        assertTrue(note.isPinned)
        assertTrue(note.isArchived)
        assertTrue(note.isChecklist)
        assertEquals("[{\"id\":\"a1\",\"text\":\"Item\",\"checked\":true}]", note.checklistJson)
        assertEquals("[\"/data/img1.jpg\"]", note.mediaPathsJson)
    }

    @Test
    fun fullBackupV5PreservesNewAiLanguageQuoteStyleAndNavPrefs() {
        val snap = KairosMemorySnapshot(
            schemaVersion = 5,
            exportedAt = 1_760_200_000_000L,
            settings = BackupSettingsDto(
                aiResponseLanguage = "en",
                motivationVisualStyle = "book_page",
                screenTimeExtraPkgsCsv = "com.reddit.frontpage,tv.twitch.android.app",
                manualProfileRoutingEnabled = true,
                fieldOpsInBottomBar = true
            )
        )

        val txt = FullBackupManager.formatAsTxt(snap)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()

        assertEquals(5, restored.schemaVersion)
        assertEquals("en", restored.settings.aiResponseLanguage)
        assertEquals("book_page", restored.settings.motivationVisualStyle)
        assertEquals("com.reddit.frontpage,tv.twitch.android.app", restored.settings.screenTimeExtraPkgsCsv)
        assertTrue(restored.settings.manualProfileRoutingEnabled)
        assertTrue(restored.settings.fieldOpsInBottomBar)
    }

    @Test
    fun screenTimeSnapshotTotalsPhoneAndFiltersUntrackedApps() {
        val usage = mapOf(
            "com.noesis.app" to 15,
            "com.miui.home" to 12,
            "com.android.systemui" to 5,
            "com.google.android.youtube" to 42,
            "org.telegram.messenger" to 38,
            "com.reddit.frontpage" to 18,
            "com.whatsapp" to 22
        )
        val tracked = setOf("com.google.android.youtube", "com.reddit.frontpage")
        val labels = mapOf(
            "com.google.android.youtube" to "YouTube",
            "com.reddit.frontpage" to "Reddit",
            "org.telegram.messenger" to "Telegram"
        )
        val ignored = setOf("com.noesis.app", "com.miui.home", "com.android.systemui")

        val (summary, json) = GatekeeperPermissions.buildDailyScreenTimeSnapshot(
            usageMinutes = usage,
            trackedPackages = tracked,
            labelMap = labels,
            ignoredSystemPackages = ignored,
            isRussian = true
        )

        val payload = GatekeeperPermissions.decodeScreenTimePayload(json)
        assertNotNull(payload)
        // Total phone usage = 42 + 38 + 18 + 22 = 120m (excluding noesis, launcher, systemui)
        assertEquals(120, payload!!.totalPhoneMinutes)
        assertTrue(summary.contains("2ч"))
        // Only tracked apps appear in per-app list; untracked Telegram & WhatsApp are excluded
        assertEquals(listOf("com.google.android.youtube", "com.reddit.frontpage"), payload.apps.map { it.pkg })
        assertEquals(42, payload.apps[0].minutes)
        assertEquals(18, payload.apps[1].minutes)
    }

    @Test
    fun fieldOpsAiHelperParsesImportedMissionsAndInjectsAntiRepeat() {
        val existing = listOf("Две секунды тишины", "Чтение дыхания")
        val cheatSheet = FieldOpsAiHelper.buildCheatSheetPrompt(existing, isRussian = true)
        assertTrue(cheatSheet.contains("Две секунды тишины"))
        assertTrue(cheatSheet.contains("Чтение дыхания"))

        val rawMixedOutput = """
            ```text
            1. 2 | LIVE | Пауза перед ответом | После прямого вопроса выдержи две спокойные секунды и смотри на собеседника без оправданий.
            - 3 | TEXT | Зеркало условия | Верни собеседнику его же критерий без добавления встречных оправданий.
            ```
        """.trimIndent()

        val parsed = FieldOpsAiHelper.parseImportedMissions(rawMixedOutput, isRussian = true)
        assertEquals(2, parsed.size)
        assertEquals(2, parsed[0].level)
        assertEquals(FieldOpsDataBank.CTX_LIVE, parsed[0].contextType)
        assertEquals("Пауза перед ответом", parsed[0].titleRu)
        assertEquals(3, parsed[1].level)
        assertEquals(FieldOpsDataBank.CTX_TEXT, parsed[1].contextType)
        assertTrue(parsed[0].isCustom)
    }

    @Test
    fun calibrationMathComputesHumanInsightLevels() {
        val emptySummary = CalibrationMath.computeSummary(emptyList(), "2026-12-14")
        val emptyInsight = CalibrationMath.computeHumanInsight(emptySummary, isRussian = true)
        assertEquals(1, emptyInsight.levelNumber)
        assertTrue(emptyInsight.levelTitle.contains("1"))

        val resolved = (1..5).map { idx ->
            CalibrationForecastEntity(
                id = idx.toLong(),
                statement = "Case $idx",
                confidencePercent = 90,
                createdDateIso = "2026-12-01",
                checkDateIso = "2026-12-10",
                status = if (idx <= 3) CalibrationMath.STATUS_HAPPENED else CalibrationMath.STATUS_DID_NOT_HAPPEN,
                resolvedDateIso = "2026-12-10"
            )
        }
        val summary = CalibrationMath.computeSummary(resolved, "2026-12-14")
        val insight = CalibrationMath.computeHumanInsight(summary, isRussian = false)
        assertTrue(insight.levelNumber in 2..4)
        assertTrue(insight.advice.contains("overestimate", ignoreCase = true) || insight.advice.contains("+30%"))
    }

    @Test
    fun expanded12GoalColorsResolveDistinctly() {
        assertEquals(12, NoesisGoalColorOptions.size)
        val keys = NoesisGoalColorOptions.map { it.key }
        assertEquals(12, keys.distinct().size)
        val resolvedColors = keys.map { goalColorForKey(it).value }.distinct()
        assertEquals(12, resolvedColors.size)
    }

    @Test
    fun fullBackupV6PreservesBottomNavFocusModesAndColorShortcuts() {
        val snap = KairosMemorySnapshot(
            schemaVersion = 6,
            exportedAt = 1_760_300_000_000L,
            settings = BackupSettingsDto(
                showNotesModule = false,
                showPracticeHubInBar = false,
                argumentationInBottomBar = true,
                calibrationInBottomBar = true,
                bottomNavOrderCsv = "focus,planner,blocker,argumentation,calibration,faces,chess,field_ops,practice,notes",
                focusUnlockThresholdMinutes = 45,
                focusAmbientSound = "rain",
                focusFlipPhoneEnabled = true,
                focusStrictLockEnabled = true
            ),
            geminiShortcuts = listOf(
                BackupGeminiShortcutDto(
                    title = "Strategic Situation Analysis",
                    subtitle = "",
                    promptText = "Analyze systematically",
                    builtInKey = "neutral_strategy",
                    colorKey = "crimson"
                )
            ),
            quickLaunchItems = listOf(
                BackupQuickLaunchDto(
                    title = "Thinking Fast",
                    kind = "PDF",
                    targetUri = "content://book/1",
                    lastPage = 14,
                    totalPages = 320,
                    colorKey = "violet"
                )
            ),
            fieldMissionLogs = listOf(
                BackupFieldMissionLogDto(
                    dateIso = "2026-12-14",
                    missionTitleSnapshot = "Pause 2s",
                    level = 2,
                    contextType = "LIVE",
                    contextNote = "Call",
                    reactionNote = "More relaxed",
                    takeawayNote = "Works cleanly",
                    missionBriefingSnapshot = "Wait calmly for two seconds before replying."
                )
            )
        )

        val txt = FullBackupManager.formatAsTxt(snap)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()

        assertEquals(6, restored.schemaVersion)
        assertFalse(restored.settings.showNotesModule)
        assertFalse(restored.settings.showPracticeHubInBar)
        assertTrue(restored.settings.argumentationInBottomBar)
        assertTrue(restored.settings.calibrationInBottomBar)
        assertTrue(restored.settings.bottomNavOrderCsv.startsWith("focus,planner,blocker"))
        assertEquals(45, restored.settings.focusUnlockThresholdMinutes)
        assertEquals("rain", restored.settings.focusAmbientSound)
        assertTrue(restored.settings.focusFlipPhoneEnabled)
        assertTrue(restored.settings.focusStrictLockEnabled)
        assertEquals("neutral_strategy", restored.geminiShortcuts.first().builtInKey)
        assertEquals("crimson", restored.geminiShortcuts.first().colorKey)
        assertEquals("violet", restored.quickLaunchItems.first().colorKey)
        assertEquals(
            "Wait calmly for two seconds before replying.",
            restored.fieldMissionLogs.first().missionBriefingSnapshot
        )
    }

    @Test
    fun builtInShortcutsAreNeutralAndAutoLocalizeUnlessEdited() {
        val defaults = BuiltInDefaultsLocalization.defaultShortcutEntities()
        assertEquals(3, defaults.size)
        defaults.forEach { shortcut ->
            assertFalse(BuiltInDefaultsLocalization.isLegacyAnimeOrUneditedSeed(shortcut))
            assertFalse(shortcut.title.contains("Кира", ignoreCase = true))
            assertFalse(shortcut.title.contains("Лайта", ignoreCase = true))
            assertFalse(shortcut.promptText.contains("Yagami Light", ignoreCase = true))
        }

        val first = defaults.first()
        assertTrue(first.builtInKey.isNotBlank())
        assertEquals("Разбор ситуации и стратегия", first.localizedTitle(isRu = true))
        assertEquals("Strategic Situation Analysis", first.localizedTitle(isRu = false))
        assertTrue(first.localizedPrompt(isRu = true) != first.localizedPrompt(isRu = false))

        val edited = GeminiShortcutEntity(
            title = "Мой кастомный чат",
            promptText = "Мой личный промпт",
            builtInKey = "",
            colorKey = "amber"
        )
        assertEquals("Мой кастомный чат", edited.localizedTitle(isRu = true))
        assertEquals("Мой кастомный чат", edited.localizedTitle(isRu = false))
        assertEquals("Мой личный промпт", edited.localizedPrompt(isRu = false))
    }

    @Test
    fun autoCapitalizeFirstCharCapitalizesInitialLetterOnly() {
        assertEquals("П", autoCapitalizeFirstChar("", "п"))
        assertEquals("H", autoCapitalizeFirstChar("", "h"))
        assertEquals("Hello", autoCapitalizeFirstChar("Hell", "Hello"))
        assertEquals("hello", autoCapitalizeFirstChar("", "hello"))
        assertEquals("API", autoCapitalizeFirstChar("AP", "API"))
        assertEquals("https://api.openai.com", autoCapitalizeFirstChar("https://api.openai.co", "https://api.openai.com"))
    }

    @Test
    fun effectiveFocusUnlockThresholdIncludesEmergencyPenaltyOnlyForToday() {
        val baseSettings = UserSettings(focusUnlockThresholdMinutes = 37)
        val todayKey = baseSettings.todayDate().toString()
        val yesterdayKey = baseSettings.todayDate().minusDays(1).toString()

        assertEquals(37, baseSettings.effectiveFocusUnlockThresholdToday())

        val penalizedToday = baseSettings.copy(
            focusPenaltyDateKey = todayKey,
            focusPenaltyMinutesToday = 20
        )
        assertEquals(57, penalizedToday.effectiveFocusUnlockThresholdToday())

        val penalizedYesterday = baseSettings.copy(
            focusPenaltyDateKey = yesterdayKey,
            focusPenaltyMinutesToday = 20
        )
        assertEquals(37, penalizedYesterday.effectiveFocusUnlockThresholdToday())
    }

    @Test
    fun ambientSoundCatalogContainsVerifiedRealRecordingsAndShortLabels() {
        val presets = AmbientSoundEngine.presets
        assertEquals(11, presets.size)
        val downloadable = presets.filter { it.url != null }
        assertEquals(9, downloadable.size)
        downloadable.forEach { p ->
            assertTrue("Expected https Mixkit URL for ${p.id}", p.url!!.startsWith("https://assets.mixkit.co/"))
            assertTrue(AmbientSoundEngine.presetShortLabel(p.id, isRu = true).isNotBlank())
            assertTrue(AmbientSoundEngine.presetShortLabel(p.id, isRu = false).isNotBlank())
            assertTrue(AmbientSoundEngine.presetLabel(p.id, isRu = true).isNotBlank())
            assertTrue(AmbientSoundEngine.presetLabel(p.id, isRu = false).isNotBlank())
        }
        assertEquals("Шум", AmbientSoundEngine.presetShortLabel("white_noise", isRu = true))
        assertEquals("Noise", AmbientSoundEngine.presetShortLabel("white_noise", isRu = false))
    }

    @Test
    fun backupRoundTripPreservesToolsZenClockAndTtsHighlight() {
        val snap = KairosMemorySnapshot(
            schemaVersion = 6,
            exportedAt = 1_760_300_000_000L,
            settings = BackupSettingsDto(
                toolsInBottomBar = true,
                focusZenClockStyle = "minimal",
                ttsHighlightSpokenText = false,
                bottomNavOrderCsv = "focus,planner,tools,practice,blocker"
            )
        )
        val txt = FullBackupManager.formatAsTxt(snap)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()
        assertTrue(restored.settings.toolsInBottomBar)
        assertEquals("minimal", restored.settings.focusZenClockStyle)
        assertFalse(restored.settings.ttsHighlightSpokenText)
        assertTrue(UserSettings().bottomNavOrderList.contains("tools"))
    }

    @Test
    fun dailyTaskColorPickerAssignsUnusedDistinctColors() {
        val picked = mutableListOf<String>()
        repeat(12) {
            val next = pickNextUnusedDailyColor(picked)
            assertFalse("Color $next should not repeat until all 12 used", next in picked)
            picked.add(next)
        }
        assertEquals(12, picked.distinct().size)
    }

    @Test
    fun ttsSegmenterComputesExactCharacterHighlightRanges() {
        val text = "First sentence. Second sentence!\nThird line."
        val units = MultilingualSegmenter.splitIntoUnits(text, TtsGranularity.SENTENCE, "en")
        assertEquals(3, units.size)
        assertEquals("First sentence.", text.substring(units[0].startChar, units[0].endChar))
        assertEquals("Second sentence!", text.substring(units[1].startChar, units[1].endChar))
        assertEquals("Third line.", text.substring(units[2].startChar, units[2].endChar))
    }

    @Test
    fun focusTimerLogsShortAndCancelledSessionsAccurately() {
        assertEquals(0, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(0))
        assertEquals(0, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(9))
        assertEquals(1, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(10))
        assertEquals(1, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(45))
        assertEquals(1, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(89))
        assertEquals(2, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(91))
        assertEquals(25, com.noesis.app.feature.focus.FocusSessionService.computeLoggedMinutesFromSeconds(25 * 60))
    }

    @Test
    fun fullBackupV7PreservesGoalBackgroundsFontsRichSpansRestLogsAndNoteMedia() {
        val richDoc = com.noesis.app.core.richtext.RichTextDoc(
            text = "Key Insight",
            spans = listOf(
                com.noesis.app.core.richtext.RichSpan(0, 3, bold = true, italic = true, underline = true, bgKey = "amber", fgKey = "blue"),
                com.noesis.app.core.richtext.RichSpan(4, 11, sizeKey = "h1")
            )
        )
        val encodedRich = com.noesis.app.core.richtext.RichTextCodec.encode(richDoc)

        val snap = KairosMemorySnapshot(
            schemaVersion = 7,
            exportedAt = 1_760_500_000_000L,
            settings = BackupSettingsDto(
                language = "en",
                themeMode = "sky_light",
                fontMode = "mono",
                launcherIconAlias = "sky",
                ttsPitch = 1.15f,
                ttsHighlightSpokenText = true
            ),
            goals = listOf(
                BackupGoalDto(
                    id = 42L,
                    title = "Algorithms",
                    details = encodedRich,
                    kind = "ASPIRATION",
                    isRoutine = false,
                    colorKey = "dusk",
                    backgroundKey = "twilight_city"
                )
            ),
            richNotes = listOf(
                BackupRichNoteDto(
                    title = "Study Note",
                    richBody = encodedRich,
                    colorKey = "coral",
                    backgroundKey = "night_peaks",
                    mediaPathsJson = """["/old/device/note_media/draw_1.png"]"""
                )
            ),
            noteMediaFiles = mapOf("draw_1.png" to "iVBORw0KGgo="),
            dayItemRecords = listOf(
                BackupDayItemRecordDto(
                    dateIso = "2026-12-16",
                    itemKey = "focus_rest",
                    titleSnapshot = "15",
                    kind = "FOCUS_REST",
                    completed = true,
                    colorKey = "mint"
                )
            )
        )

        val txt = FullBackupManager.formatAsTxt(snap)
        val restored = FullBackupManager.parseFromTxt(txt).getOrThrow()

        assertEquals("en", restored.settings.language)
        assertEquals("sky_light", restored.settings.themeMode)
        assertEquals("mono", restored.settings.fontMode)
        assertEquals("sky", restored.settings.launcherIconAlias)
        assertEquals(1.15f, restored.settings.ttsPitch, 0.001f)
        assertEquals(42L, restored.goals.first().id)
        assertEquals("dusk", restored.goals.first().colorKey)
        assertEquals("twilight_city", restored.goals.first().backgroundKey)

        val decodedGoalDoc = com.noesis.app.core.richtext.RichTextCodec.decode(restored.goals.first().details)
        assertEquals("Key Insight", decodedGoalDoc.text)
        assertEquals(2, decodedGoalDoc.spans.size)
        assertTrue(decodedGoalDoc.spans[0].bold && decodedGoalDoc.spans[0].italic && decodedGoalDoc.spans[0].underline)
        assertEquals("amber", decodedGoalDoc.spans[0].bgKey)
        assertEquals("blue", decodedGoalDoc.spans[0].fgKey)
        assertEquals("h1", decodedGoalDoc.spans[1].sizeKey)

        assertEquals("night_peaks", restored.richNotes.first().backgroundKey)
        assertEquals("iVBORw0KGgo=", restored.noteMediaFiles["draw_1.png"])
        val remapped = FullBackupManager.remapMediaPathsJson(
            restored.richNotes.first().mediaPathsJson,
            mapOf("draw_1.png" to "/new/device/note_media/draw_1.png")
        )
        assertTrue(remapped.contains("/new/device/note_media/draw_1.png"))
        assertEquals("FOCUS_REST", restored.dayItemRecords.first().kind)
        assertEquals("15", restored.dayItemRecords.first().titleSnapshot)
    }

    @Test
    fun backupSettingsDtoCoversEveryPersistedUserSettingsField() {
        val ignoredVolatile = setOf("lastAutoBackupMs")
        val settingsFields = UserSettings::class.java.declaredFields
            .map { it.name }
            .filterNot { it.startsWith("$") || it == "Companion" || it in ignoredVolatile }
            .toSet()
        val backupFields = BackupSettingsDto::class.java.declaredFields
            .map { it.name }
            .filterNot { it.startsWith("$") || it == "Companion" }
            .toSet()
        val missing = settingsFields - backupFields
        assertTrue("Every UserSettings field must exist in BackupSettingsDto; missing: $missing", missing.isEmpty())
    }

    @Test
    fun calendarScreenTimeAggregatesMonthlyAndAllTimePerAppCleanly() {
        assertFalse("Screen time in calendar must be OFF by default", UserSettings().showScreenTimeInCalendar)

        val day1Json = GatekeeperPermissions.buildDailyScreenTimeSnapshot(
            usageMinutes = mapOf("com.google.android.youtube" to 80, "com.zhiliaoapp.musically" to 50),
            trackedPackages = setOf("com.google.android.youtube", "com.zhiliaoapp.musically"),
            labelMap = mapOf("com.google.android.youtube" to "YouTube", "com.zhiliaoapp.musically" to "TikTok"),
            ignoredSystemPackages = emptySet(),
            isRussian = true
        ).second
        val day2Json = GatekeeperPermissions.buildDailyScreenTimeSnapshot(
            usageMinutes = mapOf("com.google.android.youtube" to 40, "com.zhiliaoapp.musically" to 25),
            trackedPackages = setOf("com.google.android.youtube", "com.zhiliaoapp.musically"),
            labelMap = mapOf("com.google.android.youtube" to "YouTube", "com.zhiliaoapp.musically" to "TikTok"),
            ignoredSystemPackages = emptySet(),
            isRussian = true
        ).second

        val records = listOf(
            com.noesis.app.data.local.DayItemRecordEntity("2026-12-15", "screen_time_summary", "", "SCREEN_TIME", true, detailsSnapshot = day1Json),
            com.noesis.app.data.local.DayItemRecordEntity("2026-11-28", "screen_time_summary", "", "SCREEN_TIME", true, detailsSnapshot = day2Json)
        )

        val decOnly = com.noesis.app.core.designsystem.aggregateScreenTimeRecords(records, monthPrefix = "2026-12-")
        assertEquals(130, decOnly.trackedAppsTotalMinutes)
        assertEquals(2, decOnly.apps.size)
        assertEquals("YouTube", decOnly.apps[0].name)
        assertEquals(80, decOnly.apps[0].minutes)
        assertEquals("TikTok", decOnly.apps[1].name)
        assertEquals(50, decOnly.apps[1].minutes)

        val allTime = com.noesis.app.core.designsystem.aggregateScreenTimeRecords(records, monthPrefix = null)
        assertEquals(195, allTime.trackedAppsTotalMinutes)
        assertEquals(120, allTime.apps[0].minutes)
        assertEquals(75, allTime.apps[1].minutes)
    }

    @Test
    fun grayscaleScheduleWindowAndDefaultsWorkCorrectly() {
        val defaults = UserSettings()
        assertFalse("Grayscale must be OFF by default", defaults.grayscaleEnabled)
        assertEquals(21, defaults.grayscaleStartHour)
        assertEquals(7, defaults.grayscaleEndHour)

        // Overnight window: 21:00..06:59
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(21, 21, 7))
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(23, 21, 7))
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(0, 21, 7))
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(6, 21, 7))
        assertFalse(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(7, 21, 7))
        assertFalse(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(14, 21, 7))

        // Late-evening only window: 21:00..23:59 (endHour = 0)
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(22, 21, 0))
        assertFalse(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(0, 21, 0))

        // Daytime window: 14:00..19:59
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(14, 14, 20))
        assertFalse(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(20, 14, 20))

        // 24h window when start == end
        assertTrue(com.noesis.app.gatekeeper.GrayscaleEnforcer.isHourInWindow(12, 0, 0))
    }

    @Test
    fun freshInstallDefaultsToEnglishWithBilingualAutoLocalization() {
        assertEquals("en", UserSettings().language)
        assertEquals("en", BackupSettingsDto().language)

        val defaultGoals = BuiltInDefaultsLocalization.defaultGoalEntities()
        assertTrue(defaultGoals.isNotEmpty())
        assertEquals("Programming", defaultGoals.first().title)
        assertEquals("Programming", defaultGoals.first().localizedTitle(isRu = false))
        assertEquals("Программирование", defaultGoals.first().localizedTitle(isRu = true))

        val defaultShortcuts = BuiltInDefaultsLocalization.defaultShortcutEntities()
        assertEquals("Strategic Situation Analysis", defaultShortcuts.first().title)
        assertEquals("Strategic Situation Analysis", defaultShortcuts.first().localizedTitle(isRu = false))
        assertEquals("Разбор ситуации и стратегия", defaultShortcuts.first().localizedTitle(isRu = true))
    }
}
