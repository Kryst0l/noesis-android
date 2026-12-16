package com.noesis.app.core.elo

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure cognitive analytics engine:
 * - Adaptive Elo with provisional K-factor, speed bonus, and hint attenuation
 * - SM-2 spaced repetition scheduler (with ease floor 1.3 and graduated intervals)
 */
object CognitiveMath {

    data class EloResult(
        val newElo: Int,
        val delta: Int
    )

    fun calculateElo(
        currentElo: Int,
        challengeElo: Int,
        solved: Boolean,
        sessionsCompleted: Int,
        hintsUsed: Int = 0,
        durationSeconds: Int = 30,
        targetSeconds: Int = 45
    ): EloResult {
        val kFactor = when {
            sessionsCompleted < 10 -> 36.0
            sessionsCompleted < 30 -> 24.0
            else -> 16.0
        }
        val expected = 1.0 / (1.0 + 10.0.pow((challengeElo - currentElo) / 400.0))
        val rawActual = if (solved) {
            val hintPenalty = (hintsUsed * 0.18).coerceAtMost(0.55)
            val speedBonus = if (durationSeconds in 1..targetSeconds && hintsUsed == 0) 0.12 else 0.0
            (1.0 - hintPenalty + speedBonus).coerceIn(0.35, 1.12)
        } else {
            0.0
        }
        val rawDelta = (kFactor * (rawActual - expected)).roundToInt()
        val clampedDelta = when {
            solved && rawDelta < 4 -> 4
            !solved && rawDelta > -3 -> -3
            else -> rawDelta.coerceIn(-45, 50)
        }
        val nextElo = (currentElo + clampedDelta).coerceIn(600, 2600)
        return EloResult(newElo = nextElo, delta = nextElo - currentElo)
    }

    fun normalizeEloForRadar(elo: Int): Float {
        // Maps 800..2200 smoothly into 0.22..1.00
        val ratio = (elo - 800f) / 1400f
        return (0.22f + ratio.coerceIn(0f, 1f) * 0.78f)
    }

    fun rankTitle(elo: Int): String = when {
        elo < 1050 -> "Инициатор"
        elo < 1200 -> "Наблюдатель"
        elo < 1350 -> "Аналитик"
        elo < 1500 -> "Тактик"
        elo < 1700 -> "Стратег"
        elo < 1900 -> "Архитектор"
        else -> "Ноэтик"
    }

    data class Sm2State(
        val easeFactor: Double,
        val intervalDays: Int,
        val repetitions: Int,
        val nextReviewAt: Long
    )

    /**
     * SuperMemo-2 algorithm.
     * quality: 1 = Again, 3 = Hard, 4 = Good, 5 = Easy
     */
    fun scheduleSm2(
        currentEase: Double,
        currentIntervalDays: Int,
        currentRepetitions: Int,
        quality: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Sm2State {
        val q = quality.coerceIn(0, 5)
        val dayMs = 86_400_000L
        if (q < 3) {
            return Sm2State(
                easeFactor = (currentEase - 0.2).coerceAtLeast(1.3),
                intervalDays = 1,
                repetitions = 0,
                nextReviewAt = nowMillis + 4L * 3_600_000L // Retry in 4 hours
            )
        }
        val nextReps = currentRepetitions + 1
        val nextInterval = when (nextReps) {
            1 -> 1
            2 -> 6
            else -> (currentIntervalDays * currentEase).roundToInt().coerceAtLeast(1)
        }
        val efDelta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        val nextEase = (currentEase + efDelta).coerceAtLeast(1.3)
        val adjustedInterval = if (q == 5) (nextInterval * 1.25).roundToInt() else nextInterval
        return Sm2State(
            easeFactor = nextEase,
            intervalDays = adjustedInterval,
            repetitions = nextReps,
            nextReviewAt = nowMillis + adjustedInterval * dayMs
        )
    }
}
