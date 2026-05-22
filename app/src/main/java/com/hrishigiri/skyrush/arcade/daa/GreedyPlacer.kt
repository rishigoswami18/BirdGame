package com.hrishigiri.skyrush.arcade.daa

import kotlin.random.Random

/**
 * DAA: Greedy Algorithm for Optimal Coin & Power-Up Placement.
 *
 * Uses a greedy strategy to place coins and power-ups between pipes.
 * The greedy choice property: at each pipe gap, place the item that
 * maximizes player engagement based on local optimal criteria:
 *
 * 1. Coins are placed in patterns that guide the player through the gap
 * 2. Power-ups appear based on difficulty and time since last power-up
 * 3. Items are placed to create risk-reward decisions
 *
 * Greedy Choice: Always place the locally optimal item that maximizes
 * the current engagement metric without considering future placements.
 *
 * Time Complexity: O(k) where k = items to place per pipe
 * Space Complexity: O(k)
 */
object GreedyPlacer {

    data class PlacedItem(
        val x: Float,
        val y: Float,
        val type: ItemType
    )

    enum class ItemType {
        COIN, SHIELD, MAGNET, SLOW_MO
    }

    /**
     * Greedy coin placement: Creates patterns within the pipe gap.
     *
     * Greedy choice: Place coins along the path that maximizes
     * the likelihood of player collection while maintaining challenge.
     *
     * Patterns: LINE, ARC, ZIGZAG (chosen based on gap position)
     */
    fun placeCoinPattern(
        pipeX: Float,
        gapTopY: Float,
        gapBottomY: Float,
        coinChance: Float,
        pipeWidth: Float
    ): List<PlacedItem> {
        val items = mutableListOf<PlacedItem>()

        // Greedy decision: should we place coins at all?
        if (Random.nextFloat() > coinChance) return items

        val gapCenter = (gapTopY + gapBottomY) / 2f
        val gapHeight = gapBottomY - gapTopY
        val coinSpacing = 60f

        // Greedy pattern selection based on gap properties
        val pattern = selectBestPattern(gapHeight, gapCenter)

        when (pattern) {
            CoinPattern.LINE -> {
                // Straight line through the center - easiest pattern
                val count = (3..5).random()
                for (i in 0 until count) {
                    items.add(PlacedItem(
                        x = pipeX + pipeWidth / 2f + (i - count / 2) * coinSpacing,
                        y = gapCenter,
                        type = ItemType.COIN
                    ))
                }
            }
            CoinPattern.ARC -> {
                // Arc pattern - coins follow a curved path
                val count = 4
                for (i in 0 until count) {
                    val t = i.toFloat() / (count - 1)
                    val xOffset = (t - 0.5f) * coinSpacing * count
                    val yOffset = -Math.abs(xOffset) * 0.3f // Parabolic arc
                    items.add(PlacedItem(
                        x = pipeX + pipeWidth / 2f + xOffset,
                        y = gapCenter + yOffset.toFloat(),
                        type = ItemType.COIN
                    ))
                }
            }
            CoinPattern.ZIGZAG -> {
                // Zigzag - requires precise movement
                val count = 4
                for (i in 0 until count) {
                    val yOff = if (i % 2 == 0) -gapHeight * 0.15f else gapHeight * 0.15f
                    items.add(PlacedItem(
                        x = pipeX + pipeWidth / 2f + (i - count / 2) * coinSpacing,
                        y = gapCenter + yOff,
                        type = ItemType.COIN
                    ))
                }
            }
        }

        return items
    }

    /**
     * Greedy power-up placement decision.
     *
     * Greedy choice: Place the power-up that provides the most benefit
     * given the current game state (difficulty, time since last power-up).
     */
    fun decidePowerUp(
        pipeX: Float,
        gapTopY: Float,
        gapBottomY: Float,
        powerUpChance: Float,
        currentScore: Int
    ): PlacedItem? {
        if (Random.nextFloat() > powerUpChance) return null

        val gapCenter = (gapTopY + gapBottomY) / 2f

        // Greedy selection: choose the power-up that maximizes value
        // at the current difficulty level
        val type = when {
            currentScore > 50 -> {
                // High difficulty: shield is most valuable
                val roll = Random.nextFloat()
                when {
                    roll < 0.5f -> ItemType.SHIELD
                    roll < 0.8f -> ItemType.SLOW_MO
                    else -> ItemType.MAGNET
                }
            }
            currentScore > 20 -> {
                // Medium difficulty: balanced distribution
                val roll = Random.nextFloat()
                when {
                    roll < 0.4f -> ItemType.MAGNET
                    roll < 0.7f -> ItemType.SHIELD
                    else -> ItemType.SLOW_MO
                }
            }
            else -> {
                // Low difficulty: magnet helps learn coin collection
                if (Random.nextFloat() < 0.6f) ItemType.MAGNET else ItemType.SLOW_MO
            }
        }

        // Place slightly off-center to create risk-reward choice
        val yOffset = (Random.nextFloat() - 0.5f) * (gapBottomY - gapTopY) * 0.3f

        return PlacedItem(
            x = pipeX,
            y = gapCenter + yOffset,
            type = type
        )
    }

    /**
     * Greedy pattern selection: Choose the pattern that best fits
     * the gap configuration.
     */
    private fun selectBestPattern(gapHeight: Float, gapCenter: Float): CoinPattern {
        return when {
            gapHeight > 450f -> CoinPattern.ARC       // Large gap: interesting arc
            gapHeight > 350f -> CoinPattern.LINE       // Medium gap: safe line
            else -> CoinPattern.ZIGZAG                  // Small gap: challenging zigzag
        }
    }

    private enum class CoinPattern {
        LINE, ARC, ZIGZAG
    }
}
