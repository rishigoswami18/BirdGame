package com.hrishigiri.skyrush.arcade.manager

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Handles synthesized game audio using Android's built-in ToneGenerator.
 * This avoids needing external MP3 files while still providing 
 * retro 8-bit style arcade sound effects for the game.
 */
class SoundManager {
    var enabled = true

    // Use STREAM_MUSIC so volume is controlled by media keys
    private val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)

    fun playJumpSound() {
        if (!enabled) return
        // High pitched quick beep
        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
    }

    fun playCoinSound() {
        if (!enabled) return
        // High pitched melody tone for collecting coins
        toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 50)
    }

    fun playScoreSound() {
        if (!enabled) return
        // Quick subtle click for passing a pipe
        toneGen.startTone(ToneGenerator.TONE_PROP_PROMPT, 30)
    }

    fun playPowerUpSound() {
        if (!enabled) return
        // Ascending alert sound for power ups
        toneGen.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 150)
    }

    fun playCrashSound() {
        if (!enabled) return
        // Low buzzing tone for crash/death
        toneGen.startTone(ToneGenerator.TONE_SUP_ERROR, 200)
    }

    fun playShieldHitSound() {
        if (!enabled) return
        // Hard short beep for shield deflecting
        toneGen.startTone(ToneGenerator.TONE_SUP_INTERCEPT, 100)
    }
    
    fun release() {
        toneGen.release()
    }
}
