package com.hrishigiri.skyrush.arcade

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.view.animation.*
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.widget.ProgressBar
import android.animation.ObjectAnimator
import com.google.android.gms.ads.MobileAds
import com.hrishigiri.skyrush.arcade.manager.PrefsManager
import com.hrishigiri.skyrush.arcade.R


class SplashActivity : AppCompatActivity() {
    private lateinit var prefsManager: PrefsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_splash)
        prefsManager = PrefsManager(this)

        MobileAds.initialize(this) {}

        val logo = findViewById<ImageView>(R.id.splashLogo)
        val title = findViewById<TextView>(R.id.splashTitle)
        val subtitle = findViewById<TextView>(R.id.splashSubtitle)
        val progressBar = findViewById<ProgressBar>(R.id.splashProgress)
        val content = findViewById<LinearLayout>(R.id.lobbyContent)
        val onboardingCard = findViewById<LinearLayout>(R.id.onboardingCard)
        val statsLine = findViewById<TextView>(R.id.statsLine)
        val modeButton = findViewById<Button>(R.id.btnMode)
        val soundButton = findViewById<Button>(R.id.btnSound)
        val vibrationButton = findViewById<Button>(R.id.btnVibration)
        val startButton = findViewById<Button>(R.id.btnStart)
        val dismissTipsButton = findViewById<Button>(R.id.btnDismissTips)

        val scaleUp = ScaleAnimation(0f, 1f, 0f, 1f,
            Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f).apply {
            duration = 800; interpolator = OvershootInterpolator(2f)
        }
        logo.startAnimation(scaleUp)

        val fadeSlide = AnimationSet(true).apply {
            addAnimation(AlphaAnimation(0f, 1f).apply { duration = 600 })
            addAnimation(TranslateAnimation(0f, 0f, 80f, 0f).apply { duration = 600 })
            startOffset = 400
        }
        title.startAnimation(fadeSlide)

        // Animate subtitle
        val fadeIn = AlphaAnimation(0f, 1f).apply { 
            duration = 600
            startOffset = 800
            fillAfter = true 
        }
        subtitle.startAnimation(fadeIn)
        title.startAnimation(fadeSlide.apply { fillAfter = true })

        progressBar.animate().alpha(1f).setStartDelay(1000).setDuration(400).start()
        ObjectAnimator.ofInt(progressBar, "progress", 0, 100).apply {
            duration = 1100
            startDelay = 1000
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        content.alpha = 0f
        content.translationY = 40f
        content.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(1800)
            .setDuration(400)
            .start()

        if (prefsManager.onboardingSeen) {
            onboardingCard.animate().alpha(0f).setDuration(0).start()
            onboardingCard.visibility = View.GONE
        }

        fun updateLobby() {
            statsLine.text = "Best ${prefsManager.highScore} | Coins ${prefsManager.totalCoins} | Combo ${prefsManager.bestChain}x"
            modeButton.text = "MODE: ${prefsManager.selectedMode.name}"
            soundButton.text = "SOUND: ${if (prefsManager.soundEnabled) "ON" else "OFF"}"
            vibrationButton.text = "VIBRATION: ${if (prefsManager.vibrationEnabled) "ON" else "OFF"}"
        }

        updateLobby()

        startButton.setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        modeButton.setOnClickListener {
            prefsManager.selectedMode = when (prefsManager.selectedMode) {
                PrefsManager.GameMode.EASY -> PrefsManager.GameMode.MEDIUM
                PrefsManager.GameMode.MEDIUM -> PrefsManager.GameMode.HARD
                PrefsManager.GameMode.HARD -> PrefsManager.GameMode.EASY
            }
            updateLobby()
        }

        soundButton.setOnClickListener {
            prefsManager.soundEnabled = !prefsManager.soundEnabled
            updateLobby()
        }

        vibrationButton.setOnClickListener {
            prefsManager.vibrationEnabled = !prefsManager.vibrationEnabled
            updateLobby()
        }

        dismissTipsButton.setOnClickListener {
            prefsManager.onboardingSeen = true
            onboardingCard.animate().alpha(0f).setDuration(200).withEndAction {
                onboardingCard.visibility = View.GONE
            }.start()
        }
    }
}
