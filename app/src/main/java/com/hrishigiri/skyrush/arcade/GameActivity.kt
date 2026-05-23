package com.hrishigiri.skyrush.arcade

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.hrishigiri.skyrush.arcade.engine.GameSurfaceView
import com.hrishigiri.skyrush.arcade.R

class GameActivity : AppCompatActivity() {
    private lateinit var gameSurface: GameSurfaceView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        gameSurface = GameSurfaceView(this)
        setContentView(gameSurface)

        gameSurface.onRequestLobby = {
            startActivity(Intent(this, SplashActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

        gameSurface.onGameOver = { score, coins, highScore, isNewBest, chain ->
            val intent = Intent(this, GameOverActivity::class.java).apply {
                putExtra("score", score)
                putExtra("coins", coins)
                putExtra("highScore", highScore)
                putExtra("isNewBest", isNewBest)
                putExtra("chain", chain)
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }

    override fun onPause() {
        super.onPause()
        gameSurface.pauseForFocusLoss()
    }
}
