package com.noesis.app.feature.calibration

import com.noesis.app.data.local.CalibrationForecastEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.remote.ByokLlmClient
import java.util.Locale
import kotlin.math.roundToInt

data class CalibrationBucket(
    val label: String,
    val minPct: Int,
    val maxPct: Int,
    val midpointProb: Float,
    val count: Int,
    val meanPredicted: Float,
    val actualHitRate: Float
)

data class CalibrationSummary(
    val resolvedCount: Int,
    val pendingCount: Int,
    val dueCount: Int,
    val meanBrierScore: Double?,
    val meanConfidence: Double?,
    val actualHitRate: Double?,
    val overconfidenceDelta: Double?, // positive => overconfident, negative => underconfident
    val buckets: List<CalibrationBucket>
)

object CalibrationMath {

    const val STATUS_PENDING = "PENDING"
    const val STATUS_HAPPENED = "HAPPENED"
    const val STATUS_DID_NOT_HAPPEN = "DID_NOT_HAPPEN"
    const val STATUS_CANCELED = "CANCELED"

    const val CAT_PEOPLE = "PEOPLE"
    const val CAT_DEALS = "DEALS"
    const val CAT_EVENTS = "EVENTS"
    const val CAT_SELF = "SELF"

    fun categoryLabel(cat: String, isRussian: Boolean): String = when (cat) {
        CAT_PEOPLE -> if (isRussian) "Люди" else "People"
        CAT_DEALS -> if (isRussian) "Переговоры" else "Deals"
        CAT_EVENTS -> if (isRussian) "События" else "Events"
        else -> if (isRussian) "Решения" else "Self"
    }

    fun brierRatingLabel(brier: Double?, isRussian: Boolean): String = when {
        brier == null -> if (isRussian) "Нет данных" else "No data"
        brier <= 0.12 -> if (isRussian) "Очень точно" else "Superforecaster"
        brier <= 0.18 -> if (isRussian) "Хорошо" else "Sharp"
        brier <= 0.24 -> if (isRussian) "Норма" else "Solid"
        else -> if (isRussian) "Переуверен" else "Overconfident"
    }

    fun computeSummary(
        forecasts: List<CalibrationForecastEntity>,
        todayIso: String
    ): CalibrationSummary {
        val pending = forecasts.filter { it.status == STATUS_PENDING }
        val dueCount = pending.count { it.checkDateIso.isNotBlank() && it.checkDateIso <= todayIso }

        val resolved = forecasts.filter {
            it.status == STATUS_HAPPENED || it.status == STATUS_DID_NOT_HAPPEN
        }

        val bucketDefs = listOf(
            Triple("50–59%", 50, 59),
            Triple("60–69%", 60, 69),
            Triple("70–79%", 70, 79),
            Triple("80–89%", 80, 89),
            Triple("90–99%", 90, 99)
        )

        if (resolved.isEmpty()) {
            val emptyBuckets = bucketDefs.map { (lbl, lo, hi) ->
                CalibrationBucket(
                    label = lbl,
                    minPct = lo,
                    maxPct = hi,
                    midpointProb = ((lo + hi) / 2f) / 100f,
                    count = 0,
                    meanPredicted = 0f,
                    actualHitRate = 0f
                )
            }
            return CalibrationSummary(
                resolvedCount = 0,
                pendingCount = pending.size,
                dueCount = dueCount,
                meanBrierScore = null,
                meanConfidence = null,
                actualHitRate = null,
                overconfidenceDelta = null,
                buckets = emptyBuckets
            )
        }

        var brierSum = 0.0
        var confSum = 0.0
        var hitSum = 0.0

        for (item in resolved) {
            val p = item.confidencePercent.coerceIn(50, 99) / 100.0
            val o = if (item.status == STATUS_HAPPENED) 1.0 else 0.0
            brierSum += (p - o) * (p - o)
            confSum += p
            hitSum += o
        }

        val n = resolved.size.toDouble()
        val meanBrier = brierSum / n
        val meanConf = confSum / n
        val hitRate = hitSum / n

        val buckets = bucketDefs.map { (lbl, lo, hi) ->
            val inBucket = resolved.filter { it.confidencePercent.coerceIn(50, 99) in lo..hi }
            if (inBucket.isEmpty()) {
                CalibrationBucket(
                    label = lbl,
                    minPct = lo,
                    maxPct = hi,
                    midpointProb = ((lo + hi) / 2f) / 100f,
                    count = 0,
                    meanPredicted = 0f,
                    actualHitRate = 0f
                )
            } else {
                val meanP = inBucket.map { it.confidencePercent.coerceIn(50, 99) / 100f }.average().toFloat()
                val actual = inBucket.count { it.status == STATUS_HAPPENED }.toFloat() / inBucket.size.toFloat()
                CalibrationBucket(
                    label = lbl,
                    minPct = lo,
                    maxPct = hi,
                    midpointProb = ((lo + hi) / 2f) / 100f,
                    count = inBucket.size,
                    meanPredicted = meanP,
                    actualHitRate = actual
                )
            }
        }

        return CalibrationSummary(
            resolvedCount = resolved.size,
            pendingCount = pending.size,
            dueCount = dueCount,
            meanBrierScore = meanBrier,
            meanConfidence = meanConf,
            actualHitRate = hitRate,
            overconfidenceDelta = meanConf - hitRate,
            buckets = buckets
        )
    }

    fun formatBrier(score: Double?): String =
        if (score == null) "—" else String.format(Locale.US, "%.2f", score)

    data class CalibrationHumanInsight(
        val levelNumber: Int,
        val levelTitle: String,
        val headline: String,
        val advice: String
    )

    fun computeHumanInsight(summary: CalibrationSummary, isRussian: Boolean): CalibrationHumanInsight {
        if (summary.resolvedCount == 0) {
            return CalibrationHumanInsight(
                levelNumber = 1,
                levelTitle = if (isRussian) "Уровень 1 · Старт" else "Level 1 · Baseline",
                headline = if (isRussian) "Точность пока не измерена" else "Accuracy not measured yet",
                advice = if (isRussian) {
                    "Запиши 3 конкретных прогноза со сроком проверки — после итогов появится твой реальный уровень."
                } else {
                    "Log 3 concrete predictions with a check date to establish your real calibration level."
                }
            )
        }
        if (summary.resolvedCount < 3) {
            return CalibrationHumanInsight(
                levelNumber = 2,
                levelTitle = if (isRussian) "Уровень 2 · Ранняя оценка" else "Level 2 · Early Signal",
                headline = if (isRussian) "Собрано ${summary.resolvedCount} из 3 прогнозов" else "${summary.resolvedCount} of 3 predictions resolved",
                advice = if (isRussian) {
                    "До надёжного замера калибровки осталось закрыть ещё ${3 - summary.resolvedCount}."
                } else {
                    "Resolve ${3 - summary.resolvedCount} more to unlock a reliable calibration reading."
                }
            )
        }

        val brier = summary.meanBrierScore ?: 0.25
        val deltaPct = ((summary.overconfidenceDelta ?: 0.0) * 100.0).roundToInt()

        val (levelNum, title, headline) = when {
            brier <= 0.14 && summary.resolvedCount >= 8 -> Triple(
                5,
                if (isRussian) "Уровень 5 · Мастер прогноза" else "Level 5 · Superforecaster",
                if (isRussian) "Исключительная точность расчёта" else "Exceptional forecasting precision"
            )
            brier <= 0.19 -> Triple(
                4,
                if (isRussian) "Уровень 4 · Точный расчёт" else "Level 4 · Sharp Calibrator",
                if (isRussian) "Высокая точность: проценты близки к фактам" else "Strong accuracy: odds closely match reality"
            )
            brier <= 0.24 -> Triple(
                3,
                if (isRussian) "Уровень 3 · Базовый баланс" else "Level 3 · Steady Learner",
                if (isRussian) "Средний уровень: оценки часто плавают" else "Average accuracy: confidence still drifts"
            )
            else -> Triple(
                2,
                if (isRussian) "Уровень 2 · Смещение оценок" else "Level 2 · Needs Recalibration",
                if (isRussian) "Заявленная уверенность расходится с исходами" else "Stated odds diverge from real outcomes"
            )
        }

        val advice = when {
            deltaPct > 10 -> if (isRussian) {
                "В среднем ты завышаешь уверенность на +$deltaPct%. Сдвигай шкалу на 10–15% ближе к 50%."
            } else {
                "You overestimate odds by +$deltaPct% on average. Pull borderline calls 10–15% lower."
            }
            deltaPct < -10 -> if (isRussian) {
                "Ты перестраховываешься на ${kotlin.math.abs(deltaPct)}%. Смелее ставь выше процент при ясных фактах."
            } else {
                "You understate odds by ${kotlin.math.abs(deltaPct)}%. Bet higher when facts clearly line up."
            }
            else -> if (isRussian) {
                "Хороший баланс уверенности и реальных попаданий (расхождение $deltaPct%). Продолжай копить выборку."
            } else {
                "Well-balanced confidence vs. actual hits ($deltaPct% drift). Keep logging tough calls."
            }
        }

        return CalibrationHumanInsight(
            levelNumber = levelNum,
            levelTitle = title,
            headline = headline,
            advice = advice
        )
    }
}

object CalibrationAiClient {

    suspend fun analyzeBiases(
        settings: UserSettings,
        resolved: List<CalibrationForecastEntity>,
        summary: CalibrationSummary,
        isRussian: Boolean
    ): Result<String> {
        val lang = if (isRussian) "Russian" else "English"
        val systemPrompt = """
            You are a rigorous forecasting calibration coach (Tetlock superforecasting style) for NOESIS.
            Analyze the user's resolved predictions (especially high-confidence misses) in concise $lang.
            Provide a crisp, structured 3-part report (max 140 words total, zero fluff):
            1) Main recurring bias pattern you spot in their probabilities or categories.
            2) The costliest miscalibration in the log.
            3) 2 concrete numerical rules for their next 10 predictions.
        """.trimIndent()

        val recent = resolved.take(30)
        val userPrompt = buildString {
            appendLine("SUMMARY: n=${summary.resolvedCount}, Brier=${CalibrationMath.formatBrier(summary.meanBrierScore)}, meanConf=${((summary.meanConfidence ?: 0.0) * 100).toInt()}%, hitRate=${((summary.actualHitRate ?: 0.0) * 100).toInt()}%")
            appendLine("PREDICTIONS:")
            recent.forEach { item ->
                val outcome = if (item.status == CalibrationMath.STATUS_HAPPENED) "HAPPENED" else "MISSED"
                appendLine("- [${item.category}] ${item.confidencePercent}% -> $outcome | \"${item.statement}\" | why: ${item.resolutionNote.ifBlank { "-" }}")
            }
        }

        return ByokLlmClient.completeText(
            baseUrl = settings.byokBaseUrl,
            apiKey = settings.byokApiKey,
            model = settings.byokModel,
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            expectJson = false,
            temperature = 0.35,
            isRussian = isRussian,
            languageDirective = settings.effectiveAiLanguageDirective()
        )
    }
}
