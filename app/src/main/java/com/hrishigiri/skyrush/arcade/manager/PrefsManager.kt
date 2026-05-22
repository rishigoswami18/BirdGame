package com.hrishigiri.skyrush.arcade.manager

import android.content.Context
import android.content.SharedPreferences

/**
 * Manages persistent data via SharedPreferences.
 * Stores high scores, total coins, games played.
 */
class PrefsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("bird_game_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_HIGH_SCORE = "high_score"
        private const val KEY_TOTAL_COINS = "total_coins"
        private const val KEY_GAMES_PLAYED = "games_played"
        private const val KEY_BEST_CHAIN = "best_chain"
        private const val KEY_SELECTED_MODE = "selected_mode"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_ONBOARDING_SEEN = "onboarding_seen"
        private const val KEY_GAMES_SINCE_AD = "games_since_ad"
    }

    enum class GameMode {
        EASY,
        MEDIUM,
        HARD
    }

    var highScore: Int
        get() = prefs.getInt(KEY_HIGH_SCORE, 0)
        set(value) = prefs.edit().putInt(KEY_HIGH_SCORE, value).apply()

    var totalCoins: Int
        get() = prefs.getInt(KEY_TOTAL_COINS, 0)
        set(value) = prefs.edit().putInt(KEY_TOTAL_COINS, value).apply()

    var gamesPlayed: Int
        get() = prefs.getInt(KEY_GAMES_PLAYED, 0)
        set(value) = prefs.edit().putInt(KEY_GAMES_PLAYED, value).apply()

    var bestChain: Int
        get() = prefs.getInt(KEY_BEST_CHAIN, 0)
        set(value) = prefs.edit().putInt(KEY_BEST_CHAIN, value).apply()

    var selectedMode: GameMode
        get() = GameMode.valueOf(prefs.getString(KEY_SELECTED_MODE, GameMode.MEDIUM.name) ?: GameMode.MEDIUM.name)
        set(value) = prefs.edit().putString(KEY_SELECTED_MODE, value.name).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND_ENABLED, value).apply()

    var vibrationEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, value).apply()

    var onboardingSeen: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_SEEN, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_SEEN, value).apply()

    var gamesSinceLastAd: Int
        get() = prefs.getInt(KEY_GAMES_SINCE_AD, 0)
        set(value) = prefs.edit().putInt(KEY_GAMES_SINCE_AD, value).apply()

    fun updateHighScore(score: Int): Boolean {
        if (score > highScore) {
            highScore = score
            return true
        }
        return false
    }

    fun addCoins(coins: Int) {
        totalCoins += coins
    }

    fun incrementGamesPlayed() {
        gamesPlayed++
        gamesSinceLastAd++
    }

    fun updateBestChain(chain: Int) {
        if (chain > bestChain) bestChain = chain
    }
}
