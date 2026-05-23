package com.hrishigiri.skyrush.arcade

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.view.animation.*
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.hrishigiri.skyrush.arcade.manager.PrefsManager
import com.hrishigiri.skyrush.arcade.R
import android.view.View
import android.os.CountDownTimer
import android.widget.FrameLayout
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import android.util.Log

class GameOverActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_game_over)

        val score = intent.getIntExtra("score", 0)
        val coins = intent.getIntExtra("coins", 0)
        val highScore = intent.getIntExtra("highScore", 0)
        val isNewBest = intent.getBooleanExtra("isNewBest", false)
        val chain = intent.getIntExtra("chain", 0)
        val prefsManager = PrefsManager(this)

        findViewById<TextView>(R.id.gameOverTitle).text = if (isNewBest) "NEW RECORD!" else "RUN OVER"
        findViewById<TextView>(R.id.gameOverSubtitle).text = getSummaryLine(score, chain, isNewBest)
        findViewById<TextView>(R.id.scoreValue).text = "$score"
        findViewById<TextView>(R.id.bestValue).text = "$highScore"
        findViewById<TextView>(R.id.coinsValue).text = "$coins"
        findViewById<TextView>(R.id.chainValue).text = "${chain}x"
        findViewById<TextView>(R.id.bankValue).text = "${prefsManager.totalCoins}"

        // Animate card
        val card = findViewById<LinearLayout>(R.id.gameOverCard)
        val slideUp = AnimationSet(true).apply {
            addAnimation(TranslateAnimation(0f, 0f, 300f, 0f).apply { duration = 500 })
            addAnimation(AlphaAnimation(0f, 1f).apply { duration = 500 })
            interpolator = DecelerateInterpolator(2f)
        }
        card.startAnimation(slideUp)

        // Retry button
        findViewById<Button>(R.id.btnRetry).setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        findViewById<Button>(R.id.btnHome).setOnClickListener {
            startActivity(Intent(this, SplashActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        // --- Ad Logic ---
        if (prefsManager.gamesSinceLastAd >= 3) {
            loadAndShowRealAd(prefsManager)
        }
    }

    private var mInterstitialAd: InterstitialAd? = null

    private fun loadAndShowRealAd(prefs: PrefsManager) {
        val adRequest = AdRequest.Builder().build()
        val unitId = "ca-app-pub-4421164590159929/6295990819"

        InterstitialAd.load(this, unitId, adRequest, object : InterstitialAdLoadCallback() {
            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.e("AdMob", "Ad failed to load: ${adError.message}")
                mInterstitialAd = null
            }

            override fun onAdLoaded(interstitialAd: InterstitialAd) {
                Log.d("AdMob", "Ad loaded successfully")
                mInterstitialAd = interstitialAd
                prefs.gamesSinceLastAd = 0
                mInterstitialAd?.show(this@GameOverActivity)
            }
        })
    }

    @Deprecated("Use OnBackPressedCallback")
    override fun onBackPressed() {
        startActivity(Intent(this, SplashActivity::class.java))
        finish()
    }

    private fun getSummaryLine(score: Int, chain: Int, isNewBest: Boolean): String {
        return when {
            isNewBest -> "That run hit a new peak. Push again while the rhythm is warm."
            score >= 60 -> "Elite pace. One cleaner finish and this run becomes legendary."
            chain >= 12 -> "Your combo game is strong. Protect it a little longer next time."
            score >= 20 -> "Momentum is building. You are close to a breakout run."
            else -> "Lock into the center lane early and let the combo system do the rest."
        }
    }
}
