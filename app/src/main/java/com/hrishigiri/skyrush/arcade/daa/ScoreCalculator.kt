package com.hrishigiri.skyrush.arcade.daa

/**
 * DAA: Dynamic Programming for Score Multiplier Chain Calculation.
 *
 * Uses DP to calculate score multipliers based on consecutive actions.
 * The optimal substructure: multiplier[i] = f(multiplier[i-1], action[i])
 *
 * Subproblems overlap: the multiplier at step i depends on step i-1,
 * and the bonus at step i depends on the accumulated chain.
 *
 * This creates an addictive "combo" system where players are rewarded
 * for consistent performance, encouraging "one more try" behavior.
 *
 * Time Complexity: O(1) per update (memoized state)
 * Space Complexity: O(n) for the DP table (bounded by max chain)
 */
class ScoreCalculator {

    // DP memoization table: stores multiplier values for each chain length
    private val multiplierTable = FloatArray(MAX_CHAIN + 1)

    // Current state
    private var currentChain = 0
    private var totalScore = 0
    private var totalCoins = 0
    private var comboTimer = 0L
    private var lastActionTime = 0L

    companion object {
        const val MAX_CHAIN = 50
        const val COMBO_TIMEOUT_MS = 3000L  // Combo breaks after 3 seconds
        const val BASE_PIPE_SCORE = 1
        const val BASE_COIN_SCORE = 5
        const val CHAIN_BONUS_FACTOR = 0.1f  // Each chain step adds 10%
    }

    init {
        // Pre-compute multiplier DP table (bottom-up)
        buildMultiplierTable()
    }

    /**
     * DP: Build multiplier table bottom-up.
     *
     * Recurrence relation:
     *   multiplier[0] = 1.0 (base case)
     *   multiplier[i] = multiplier[i-1] + CHAIN_BONUS_FACTOR
     *                    (with diminishing returns after chain 20)
     *
     * This is a classic DP approach: solve smaller subproblems first
     * and use their solutions to compute larger ones.
     */
    private fun buildMultiplierTable() {
        multiplierTable[0] = 1.0f  // Base case

        for (i in 1..MAX_CHAIN) {
            // Optimal substructure: each level builds on the previous
            val bonus = if (i <= 20) {
                CHAIN_BONUS_FACTOR  // Linear growth for first 20 chains
            } else {
                CHAIN_BONUS_FACTOR * (1f / kotlin.math.log2(i.toDouble()).toFloat().coerceAtLeast(1f))
            }
            multiplierTable[i] = multiplierTable[i - 1] + bonus
        }
    }

    /**
     * Record passing through a pipe gate.
     * Increments chain if within combo timeout, resets otherwise.
     */
    fun onPipePassed(currentTime: Long): Int {
        updateCombo(currentTime)
        currentChain = (currentChain + 1).coerceAtMost(MAX_CHAIN)
        lastActionTime = currentTime

        val multiplier = getMultiplier()
        val score = (BASE_PIPE_SCORE * multiplier).toInt().coerceAtLeast(1)
        totalScore += score
        return score
    }

    /**
     * Record collecting a coin.
     * Adds to chain and applies multiplier bonus.
     */
    fun onCoinCollected(currentTime: Long): Int {
        updateCombo(currentTime)
        currentChain = (currentChain + 1).coerceAtMost(MAX_CHAIN)
        lastActionTime = currentTime
        totalCoins++

        val multiplier = getMultiplier()
        val score = (BASE_COIN_SCORE * multiplier).toInt().coerceAtLeast(5)
        totalScore += score
        return score
    }

    /**
     * Get current multiplier from DP table.
     * O(1) lookup since table is pre-computed.
     */
    fun getMultiplier(): Float {
        return multiplierTable[currentChain]
    }

    /**
     * Check and update combo timer.
     * If too much time passes between actions, combo resets.
     */
    private fun updateCombo(currentTime: Long) {
        if (lastActionTime > 0 && currentTime - lastActionTime > COMBO_TIMEOUT_MS) {
            currentChain = 0  // Combo broken!
        }
    }

    /** Get current combo chain length */
    fun getChainLength(): Int = currentChain

    /** Get total accumulated score */
    fun getTotalScore(): Int = totalScore

    /** Get total coins collected */
    fun getTotalCoins(): Int = totalCoins

    /** Get the display text for current multiplier */
    fun getMultiplierText(): String {
        val mult = getMultiplier()
        return if (mult > 1.0f) "x${String.format("%.1f", mult)}" else ""
    }

    /** Reset all scoring state */
    fun reset() {
        currentChain = 0
        totalScore = 0
        totalCoins = 0
        comboTimer = 0L
        lastActionTime = 0L
    }
}
