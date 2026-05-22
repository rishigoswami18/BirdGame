package com.hrishigiri.skyrush.arcade

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.animation.*
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.widget.ProgressBar
import android.animation.ObjectAnimator
import com.google.android.gms.ads.MobileAds
import com.hrishigiri.skyrush.arcade.R


class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Fullscreen immersive
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_splash)
        
        // Initialize Mobile Ads SDK
        MobileAds.initialize(this) {}

        val logo = findViewById<ImageView>(R.id.splashLogo)
        val title = findViewById<TextView>(R.id.splashTitle)
        val subtitle = findViewById<TextView>(R.id.splashSubtitle)

        // Animate logo
        val scaleUp = ScaleAnimation(0f, 1f, 0f, 1f,
            Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f).apply {
            duration = 800; interpolator = OvershootInterpolator(2f)
        }
        logo.startAnimation(scaleUp)

        // Animate title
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

        // Animate Progress Bar
        val progressBar = findViewById<ProgressBar>(R.id.splashProgress)
        progressBar.animate().alpha(1f).setStartDelay(1000).setDuration(400).start()
        
        ObjectAnimator.ofInt(progressBar, "progress", 0, 100).apply {
            duration = 1500
            startDelay = 1000
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, GameActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 2500)
    }
}
