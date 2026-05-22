package com.hrishigiri.skyrush.arcade.dsa

import com.hrishigiri.skyrush.arcade.manager.PrefsManager

/**
 * Adaptive difficulty with separate curves for EASY, MEDIUM, and HARD play.
 */
class DifficultyScaler {

    data class DifficultyLevel(
        val scoreThreshold: Int,
        val pipeSpeed: Float,
        val gapSize: Float,
        val spawnInterval: Long,
        val coinChance: Float,
        val powerUpChance: Float,
        val levelName: String
    )

    private val easyLevels = arrayOf(
        DifficultyLevel(0,    3.5f, 800f, 3200L, 0.90f, 0.20f, "Warm Up"),
        DifficultyLevel(10,   4.0f, 750f, 2900L, 0.85f, 0.18f, "Easy"),
        DifficultyLevel(25,   4.5f, 700f, 2700L, 0.80f, 0.16f, "Cruise"),
        DifficultyLevel(45,   5.0f, 650f, 2500L, 0.75f, 0.14f, "Flow"),
        DifficultyLevel(70,   5.6f, 600f, 2300L, 0.70f, 0.12f, "Spicy")
    )

    private val mediumLevels = arrayOf(
        DifficultyLevel(0,    4.5f, 700f, 2800L, 0.85f, 0.18f, "Warm Up"),
        DifficultyLevel(10,   5.0f, 650f, 2600L, 0.80f, 0.16f, "Easy"),
        DifficultyLevel(25,   5.6f, 600f, 2400L, 0.75f, 0.14f, "Cruise"),
        DifficultyLevel(45,   6.2f, 550f, 2200L, 0.70f, 0.12f, "Flow"),
        DifficultyLevel(70,   7.0f, 500f, 2000L, 0.65f, 0.10f, "Spicy"),
        DifficultyLevel(100,  8.0f, 450f, 1800L, 0.60f, 0.08f, "Fast")
    )

    private val hardLevels = arrayOf(
        DifficultyLevel(0,    6.0f, 600f, 2400L, 0.80f, 0.15f, "Hard Start"),
        DifficultyLevel(15,   6.8f, 550f, 2200L, 0.75f, 0.12f, "Harder"),
        DifficultyLevel(35,   7.8f, 500f, 2000L, 0.70f, 0.10f, "Flow"),
        DifficultyLevel(60,   9.0f, 450f, 1800L, 0.60f, 0.08f, "Fast"),
        DifficultyLevel(90,   10.5f, 400f, 1600L, 0.50f, 0.05f, "Expert"),
        DifficultyLevel(130,  12.0f, 350f, 1400L, 0.40f, 0.03f, "Elite")
    )

    private fun getLevels(mode: PrefsManager.GameMode): Array<DifficultyLevel> {
        return when (mode) {
            PrefsManager.GameMode.EASY -> easyLevels
            PrefsManager.GameMode.MEDIUM -> mediumLevels
            PrefsManager.GameMode.HARD -> hardLevels
        }
    }

    fun findDifficultyLevel(score: Int, mode: PrefsManager.GameMode): DifficultyLevel {
        val levels = getLevels(mode)
        var low = 0
        var high = levels.size - 1
        var result = 0

        while (low <= high) {
            val mid = low + (high - low) / 2
            if (levels[mid].scoreThreshold <= score) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return levels[result]
    }

    fun interpolateParameters(score: Int, mode: PrefsManager.GameMode): DifficultyLevel {
        val levels = getLevels(mode)
        val levelIdx = findLevelIndex(score, levels)
        if (levelIdx >= levels.size - 1) return levels.last()

        val current = levels[levelIdx]
        val next = levels[levelIdx + 1]
        val range = (next.scoreThreshold - current.scoreThreshold).toFloat()
        val progress = if (range > 0) {
            ((score - current.scoreThreshold).toFloat() / range).coerceIn(0f, 1f)
        } else {
            0f
        }

        return DifficultyLevel(
            scoreThreshold = score,
            pipeSpeed = lerp(current.pipeSpeed, next.pipeSpeed, progress),
            gapSize = lerp(current.gapSize, next.gapSize, progress),
            spawnInterval = lerp(current.spawnInterval.toFloat(), next.spawnInterval.toFloat(), progress).toLong(),
            coinChance = lerp(current.coinChance, next.coinChance, progress),
            powerUpChance = lerp(current.powerUpChance, next.powerUpChance, progress),
            levelName = current.levelName
        )
    }

    private fun findLevelIndex(score: Int, levels: Array<DifficultyLevel>): Int {
        var low = 0
        var high = levels.size - 1
        var result = 0
        while (low <= high) {
            val mid = low + (high - low) / 2
            if (levels[mid].scoreThreshold <= score) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
