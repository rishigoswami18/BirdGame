package com.hrishigiri.skyrush.arcade.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import com.hrishigiri.skyrush.arcade.R
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.hrishigiri.skyrush.arcade.daa.CollisionDetector
import com.hrishigiri.skyrush.arcade.daa.GreedyPlacer
import com.hrishigiri.skyrush.arcade.daa.ScoreCalculator
import com.hrishigiri.skyrush.arcade.dsa.DifficultyScaler
import com.hrishigiri.skyrush.arcade.dsa.ObjectPool
import com.hrishigiri.skyrush.arcade.dsa.PriorityRenderQueue
import com.hrishigiri.skyrush.arcade.manager.ParticleManager
import com.hrishigiri.skyrush.arcade.manager.PrefsManager
import com.hrishigiri.skyrush.arcade.manager.SoundManager
import com.hrishigiri.skyrush.arcade.model.Bird
import com.hrishigiri.skyrush.arcade.model.Coin
import com.hrishigiri.skyrush.arcade.model.Pipe
import com.hrishigiri.skyrush.arcade.model.PowerUp
import kotlin.math.abs
import kotlin.random.Random

class GameSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    var onGameOver: ((score: Int, coins: Int, highScore: Int, isNewBest: Boolean, chain: Int) -> Unit)? = null
    var onRequestLobby: (() -> Unit)? = null

    private var gameThread: GameThread? = null
    private var gameState = GameState.READY
    private var screenW = 0f
    private var screenH = 0f

    private val prefsManager = PrefsManager(context)
    private val difficultyScaler = DifficultyScaler()
    private val scoreCalculator = ScoreCalculator()
    private val renderQueue = PriorityRenderQueue()
    private val particleManager = ParticleManager()
    private val soundManager = SoundManager().apply {
        enabled = prefsManager.soundEnabled
    }

    private val pipePool = ObjectPool(10, { Pipe() }, { it.reset() })
    private val coinPool = ObjectPool(30, { Coin() }, { it.reset() })
    private val powerUpPool = ObjectPool(5, { PowerUp() }, { it.reset() })

    private var bgBitmap: Bitmap? = null
    private var birdBitmap: Bitmap? = null
    private var pipeBitmap: Bitmap? = null

    private val bird = Bird()
    private var lastPipeSpawnTime = 0L
    private var gameStartTime = 0L

    private var bgOffset1 = 0f
    private var bgOffset2 = 0f
    private var bgOffset3 = 0f
    private var groundOffset = 0f

    private var scorePopups = mutableListOf<ScorePopup>()
    private var flashAlpha = 0
    private var shakeX = 0f
    private var shakeY = 0f
    private var readyPulse = 0f
    private var deathTime = 0L
    private var lastGapTop = -1f
    private var milestoneBannerText = ""
    private var milestoneBannerLife = 0f
    private var runDescriptor = "Find your rhythm"
    private var nearMissCount = 0

    private val groundH = 100f

    data class ScorePopup(var x: Float, var y: Float, var text: String, var life: Float, var color: Int)

    private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 80f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        setShadowLayer(6f, 2f, 2f, 0xAA000000.toInt())
    }
    private val comboTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD700.toInt()
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
    private val levelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val readyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 56f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        setShadowLayer(8f, 0f, 4f, 0xCC000000.toInt())
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xBBFFFFFF.toInt()
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }
    private val highScorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD700.toInt()
        textSize = 28f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val coinHudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x88000000.toInt()
    }
    private val coinTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD700.toInt()
        textSize = 34f
        textAlign = Paint.Align.LEFT
        typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        setShadowLayer(5f, 0f, 0f, 0xFFFF8F00.toInt())
    }

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        screenW = width.toFloat()
        screenH = height.toFloat()
        
        if (bgBitmap == null) {
            try {
                val originalBg = BitmapFactory.decodeResource(resources, R.drawable.bg_cyberpunk)
                val scale = screenH / originalBg.height
                val scaledWidth = (originalBg.width * scale).toInt()
                bgBitmap = Bitmap.createScaledBitmap(originalBg, scaledWidth, screenH.toInt(), true)

                val originalBird = BitmapFactory.decodeResource(resources, R.drawable.sprite_bird)
                birdBitmap = Bitmap.createScaledBitmap(originalBird, 140, 140, true)

                val originalPipe = BitmapFactory.decodeResource(resources, R.drawable.sprite_pipe)
                pipeBitmap = Bitmap.createScaledBitmap(originalPipe, 120, screenH.toInt() / 2, true)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        resetGame()
        gameThread = GameThread(this.holder, this).also {
            it.running = true
            it.start()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        screenW = width.toFloat()
        screenH = height.toFloat()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        gameThread?.running = false
        gameThread?.join()
        soundManager.release()
    }

    fun resetGame() {
        gameState = GameState.READY
        soundManager.enabled = prefsManager.soundEnabled
        bird.init(screenW * 0.25f, screenH * 0.45f)
        scoreCalculator.reset()
        pipePool.releaseAll()
        coinPool.releaseAll()
        powerUpPool.releaseAll()
        particleManager.clear()
        scorePopups.clear()
        lastPipeSpawnTime = 0L
        flashAlpha = 0
        shakeX = 0f
        shakeY = 0f
        readyPulse = 0f
        deathTime = 0L
        lastGapTop = -1f
        milestoneBannerText = ""
        milestoneBannerLife = 0f
        runDescriptor = "Find your rhythm"
        nearMissCount = 0
        gameStartTime = 0L
    }

    fun pauseForFocusLoss() {
        if (gameState == GameState.PLAYING) {
            gameState = GameState.PAUSED
        }
    }

    fun update() {
        val currentTime = System.currentTimeMillis()
        readyPulse += 0.05f

        when (gameState) {
            GameState.READY -> {
                bird.y = screenH * 0.45f + Math.sin(readyPulse.toDouble()).toFloat() * 20f
            }
            GameState.PLAYING -> {
                if (gameStartTime == 0L) gameStartTime = currentTime
                val speedMult = if (bird.isSlowMo) 0.5f else 1f
                val difficulty = difficultyScaler.interpolateParameters(scoreCalculator.getTotalScore(), prefsManager.selectedMode)

                bird.update(screenH - groundH, currentTime)
                if (!bird.isAlive) {
                    onDeath()
                    return
                }

                if (currentTime - lastPipeSpawnTime > difficulty.spawnInterval) {
                    spawnPipe(difficulty)
                    lastPipeSpawnTime = currentTime
                }

                for (pipe in pipePool.getActiveObjects()) {
                    pipe.update(speedMult)
                    maybeTriggerNearMiss(pipe)

                    if (!pipe.scored && pipe.x + pipe.width < bird.x) {
                        pipe.scored = true
                        val pts = scoreCalculator.onPipePassed(currentTime)
                        addScorePopup(bird.x, bird.y - 60f, "+$pts", 0xFFFFFFFF.toInt())
                        particleManager.spawnScorePopup(bird.x, bird.y - 40f)
                        soundManager.playScoreSound()
                        vibrate(20)
                        maybeTriggerMilestone()
                    }

                    if (
                        CollisionDetector.checkCircleRect(bird.x, bird.y, bird.radius, pipe.getTopPipeRect()) ||
                        CollisionDetector.checkCircleRect(bird.x, bird.y, bird.radius, pipe.getBottomPipeRect(screenH - groundH))
                    ) {
                        if (bird.hasShield) {
                            bird.hasShield = false
                            particleManager.spawnExplosion(bird.x, bird.y, 0xFF00E5FF.toInt(), 20)
                            soundManager.playShieldHitSound()
                        } else {
                            bird.isAlive = false
                            onDeath()
                            return
                        }
                    }

                    if (pipe.isOffScreen()) pipePool.release(pipe)
                }

                for (coin in coinPool.getActiveObjects()) {
                    coin.update(speedMult)
                    if (bird.hasMagnet) {
                        val dx = bird.x - coin.x
                        val dy = bird.y - coin.y
                        val dist = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                        if (dist < Bird.MAGNET_RANGE && dist > 1f) {
                            coin.x += dx / dist * 6f
                            coin.y += dy / dist * 6f
                        }
                    }
                    if (CollisionDetector.checkCircleCircle(bird.x, bird.y, bird.radius, coin.x, coin.y, coin.radius)) {
                        coin.isActive = false
                        val pts = scoreCalculator.onCoinCollected(currentTime)
                        particleManager.spawnCoinCollect(coin.x, coin.y)
                        addScorePopup(coin.x, coin.y - 30f, "+$pts", 0xFFFFD700.toInt())
                        soundManager.playCoinSound()
                        vibrate(15)
                        maybeTriggerMilestone()
                        coinPool.release(coin)
                    }
                    if (!coin.isActive) coinPool.release(coin)
                }

                for (powerUp in powerUpPool.getActiveObjects()) {
                    powerUp.update(speedMult)
                    if (CollisionDetector.checkCircleCircle(bird.x, bird.y, bird.radius, powerUp.x, powerUp.y, powerUp.radius)) {
                        powerUp.isActive = false
                        when (powerUp.type) {
                            GreedyPlacer.ItemType.SHIELD -> {
                                bird.activateShield(currentTime)
                                addScorePopup(powerUp.x, powerUp.y - 30f, "SHIELD!", 0xFF00B0FF.toInt())
                            }
                            GreedyPlacer.ItemType.MAGNET -> {
                                bird.activateMagnet(currentTime)
                                addScorePopup(powerUp.x, powerUp.y - 30f, "MAGNET!", 0xFFFF4081.toInt())
                            }
                            GreedyPlacer.ItemType.SLOW_MO -> {
                                bird.activateSlowMo(currentTime)
                                addScorePopup(powerUp.x, powerUp.y - 30f, "SLOW-MO!", 0xFF7C4DFF.toInt())
                            }
                            else -> Unit
                        }
                        particleManager.spawnPowerUpCollect(powerUp.x, powerUp.y, 0xFFFFFFFF.toInt())
                        soundManager.playPowerUpSound()
                        vibrate(30)
                        powerUpPool.release(powerUp)
                    }
                    if (!powerUp.isActive) powerUpPool.release(powerUp)
                }

                particleManager.update()
                updateRunDescriptor()

                bgOffset1 += 0.5f * speedMult
                bgOffset2 += 1.0f * speedMult
                bgOffset3 += 1.5f * speedMult
                groundOffset += difficulty.pipeSpeed * speedMult
            }
            GameState.GAME_OVER -> {
                if (flashAlpha > 0) flashAlpha -= 8
                if (abs(shakeX) > 0.5f) {
                    shakeX *= -0.85f
                    shakeY *= -0.85f
                } else {
                    shakeX = 0f
                    shakeY = 0f
                }
                particleManager.update()

                if (deathTime > 0 && currentTime - deathTime > 800) {
                    deathTime = 0L
                    val score = scoreCalculator.getTotalScore()
                    val coins = scoreCalculator.getTotalCoins()
                    val chain = scoreCalculator.getChainLength()
                    val isNew = prefsManager.highScore <= score && score > 0
                    post {
                        onGameOver?.invoke(score, coins, prefsManager.highScore, isNew, chain)
                    }
                }
            }
            GameState.PAUSED -> Unit
        }

        scorePopups.forEach {
            it.y -= 1.5f
            it.life -= 0.02f
        }
        scorePopups.removeAll { it.life <= 0f }

        if (milestoneBannerLife > 0f) {
            milestoneBannerLife -= 0.02f
            if (milestoneBannerLife <= 0f) milestoneBannerText = ""
        }
    }

    fun render(canvas: Canvas) {
        canvas.save()
        canvas.translate(shakeX, shakeY)

        drawBackground(canvas)
        drawGround(canvas)

        renderQueue.clear()
        renderQueue.enqueue(10, "pipes") { pipePool.getActiveObjects().forEach { it.draw(canvas, screenH - groundH, pipeBitmap) } }
        renderQueue.enqueue(20, "coins") { coinPool.getActiveObjects().filter { it.isActive }.forEach { it.draw(canvas) } }
        renderQueue.enqueue(25, "powerups") { powerUpPool.getActiveObjects().filter { it.isActive }.forEach { it.draw(canvas) } }
        renderQueue.enqueue(30, "particles") { particleManager.draw(canvas) }
        renderQueue.enqueue(40, "bird") { bird.draw(canvas, birdBitmap) }
        renderQueue.enqueue(50, "ui") { drawUI(canvas) }
        renderQueue.renderAll()

        if (flashAlpha > 0) {
            canvas.drawColor(Color.argb(flashAlpha.coerceIn(0, 255), 255, 255, 255))
        }

        canvas.restore()
    }

    private fun drawBackground(canvas: Canvas) {
        bgBitmap?.let { bmp ->
            val bgWidth = bmp.width.toFloat()
            val off = (groundOffset * 0.5f) % bgWidth
            canvas.drawBitmap(bmp, -off, 0f, null)
            canvas.drawBitmap(bmp, bgWidth - off, 0f, null)
            if (bgWidth - off < screenW) {
                canvas.drawBitmap(bmp, bgWidth * 2 - off, 0f, null)
            }
        } ?: run {
            canvas.drawColor(0xFF0D0221.toInt())
        }
    }

    private fun drawGround(canvas: Canvas) {
        val groundTop = screenH - groundH
        val groundBottomColor = 0xFF000000.toInt()
        val grassTopColor = 0xFF0D47A1.toInt()

        val groundPaint = Paint().apply {
            color = groundBottomColor
        }
        canvas.drawRect(0f, groundTop, screenW, screenH, groundPaint)

        val grassPaint = Paint().apply { color = grassTopColor }
        canvas.drawRect(0f, groundTop, screenW, groundTop + 15f, grassPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x6600FFFF
            strokeWidth = 4f
            setShadowLayer(10f, 0f, 0f, 0xFF00FFFF.toInt())
        }
        canvas.drawLine(0f, groundTop, screenW, groundTop, glowPaint)
    }



    private fun drawUI(canvas: Canvas) {
        val hamburgerRect = RectF(screenW - 120f, 40f, screenW - 40f, 120f)
        val drawHamburger = {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND }
            canvas.drawRoundRect(hamburgerRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 })
            canvas.drawLine(hamburgerRect.left + 25f, hamburgerRect.top + 25f, hamburgerRect.right - 25f, hamburgerRect.top + 25f, p)
            canvas.drawLine(hamburgerRect.left + 25f, hamburgerRect.top + 40f, hamburgerRect.right - 25f, hamburgerRect.top + 40f, p)
            canvas.drawLine(hamburgerRect.left + 25f, hamburgerRect.top + 55f, hamburgerRect.right - 25f, hamburgerRect.top + 55f, p)
        }

        when (gameState) {
            GameState.READY -> {
                val pulse = 1f + Math.sin(readyPulse * 3.0).toFloat() * 0.08f
                canvas.save()
                canvas.scale(pulse, pulse, screenW / 2f, screenH * 0.28f)
                canvas.drawText("SKY RUSH", screenW / 2f, screenH * 0.28f, readyPaint)
                canvas.restore()

                val tapPulse = 1f + Math.sin(readyPulse * 4.0).toFloat() * 0.1f
                val tapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 32f * tapPulse
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                    setShadowLayer(15f, 0f, 0f, 0xFF00E5FF.toInt())
                }
                canvas.drawText("Tap to launch", screenW / 2f, screenH * 0.38f, tapPaint)

                val hs = prefsManager.highScore
                if (hs > 0) {
                    canvas.drawText("Best Score: $hs", screenW / 2f, screenH * 0.45f, highScorePaint)
                }

                drawReadyInfo(canvas)
                
                drawHamburger()
                
                val modePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF00E5FF.toInt(); textSize = 24f; textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                }
                canvas.drawText(prefsManager.selectedMode.name, hamburgerRect.centerX(), hamburgerRect.bottom + 25f, modePaint)
            }
            GameState.PLAYING -> {
                val score = scoreCalculator.getTotalScore()
                val scoreText = score.toString()
                val textBounds = Rect()
                scorePaint.getTextBounds(scoreText, 0, scoreText.length, textBounds)

                val pillRect = RectF(
                    screenW / 2f - textBounds.width() / 2f - 40f,
                    120f - textBounds.height() - 20f,
                    screenW / 2f + textBounds.width() / 2f + 40f,
                    120f + 20f
                )
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x66000000
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(pillRect, 40f, 40f, pillPaint)
                canvas.drawText(scoreText, screenW / 2f, 120f, scorePaint)

                val mult = scoreCalculator.getMultiplierText()
                if (mult.isNotEmpty()) {
                    val comboPulse = 1f + Math.sin(System.currentTimeMillis() * 0.01).toFloat() * 0.1f
                    canvas.save()
                    canvas.scale(comboPulse, comboPulse, screenW / 2f, 170f)
                    comboTextPaint.setShadowLayer(10f, 0f, 0f, 0xFFFFD700.toInt())
                    canvas.drawText(mult, screenW / 2f, 170f, comboTextPaint)
                    canvas.restore()
                }

                canvas.drawRoundRect(20f, 40f, 230f, 100f, 30f, 30f, coinHudPaint)
                canvas.drawText("COINS ${scoreCalculator.getTotalCoins()}", 40f, 80f, coinTextPaint)

                drawPowerUpStatus(canvas)
                drawMilestoneBanner(canvas)
                drawHamburger()
            }
            GameState.GAME_OVER -> {
                canvas.drawColor(0xBB000000.toInt())
            }
            GameState.PAUSED -> {
                canvas.drawColor(0xCC000000.toInt()) // Dark overlay
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF00E5FF.toInt(); textSize = 70f; textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                }
                canvas.drawText("PAUSED", screenW / 2f, screenH * 0.25f, titlePaint)
                
                val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A1A24.toInt() }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00E5FF.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE; textSize = 40f; textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                }
                
                val drawBtn = { text: String, y: Float -> 
                    val rect = RectF(screenW * 0.2f, y, screenW * 0.8f, y + 100f)
                    canvas.drawRoundRect(rect, 20f, 20f, btnPaint)
                    canvas.drawRoundRect(rect, 20f, 20f, strokePaint)
                    canvas.drawText(text, screenW / 2f, y + 65f, textPaint)
                }
                
                drawBtn("RESUME", screenH * 0.26f)
                drawBtn("NEW GAME", screenH * 0.38f)
                drawBtn("SOUND: " + if(prefsManager.soundEnabled) "ON" else "OFF", screenH * 0.50f)
                drawBtn("VIBRATION: " + if(prefsManager.vibrationEnabled) "ON" else "OFF", screenH * 0.62f)
                drawBtn("LOBBY", screenH * 0.74f)
            }
        }

        for (popup in scorePopups) {
            val alpha = (popup.life * 255).toInt().coerceIn(0, 255)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alpha, Color.red(popup.color), Color.green(popup.color), Color.blue(popup.color))
                textSize = 32f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            }
            canvas.drawText(popup.text, popup.x, popup.y, paint)
        }
    }

    private fun drawPowerUpStatus(canvas: Canvas) {
        val statuses = mutableListOf<String>()
        val now = System.currentTimeMillis()
        if (bird.hasShield) statuses += "Shield ${((Bird.SHIELD_DURATION - (now - bird.shieldTimer)).coerceAtLeast(0L) / 1000) + 1}s"
        if (bird.hasMagnet) statuses += "Magnet ${((Bird.MAGNET_DURATION - (now - bird.magnetTimer)).coerceAtLeast(0L) / 1000) + 1}s"
        if (bird.isSlowMo) statuses += "Slow ${((Bird.SLOW_MO_DURATION - (now - bird.slowMoTimer)).coerceAtLeast(0L) / 1000) + 1}s"
        if (statuses.isEmpty()) return

        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x7A09111E }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }

        var top = 46f
        for (status in statuses) {
            val width = textPaint.measureText(status) + 42f
            val left = screenW - width - 20f
            canvas.drawRoundRect(left, top, screenW - 20f, top + 42f, 21f, 21f, chipPaint)
            canvas.drawText(status, screenW - 40f, top + 28f, textPaint)
            top += 52f
        }
    }

    private fun drawReadyInfo(canvas: Canvas) {
        val panelRect = RectF(screenW * 0.12f, screenH * 0.54f, screenW * 0.88f, screenH * 0.78f)
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x72101822 }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x6600E5FF
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt()
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawRoundRect(panelRect, 28f, 28f, panelPaint)
        canvas.drawRoundRect(panelRect, 28f, 28f, strokePaint)
        canvas.drawText("Quick briefing", screenW / 2f, panelRect.top + 44f, headingPaint)
        canvas.drawText("Tap anywhere to flap through gaps and keep the combo alive.", screenW / 2f, panelRect.top + 84f, bodyPaint)
        canvas.drawText("Coins spike score, power-ups buy breathing room.", screenW / 2f, panelRect.top + 120f, bodyPaint)
        canvas.drawText("Pause from the top-right whenever you need to reset.", screenW / 2f, panelRect.top + 156f, bodyPaint)
        canvas.drawText("Best combo ${prefsManager.bestChain}x | Bank ${prefsManager.totalCoins}", screenW / 2f, panelRect.top + 194f, highScorePaint)
    }

    private fun drawMilestoneBanner(canvas: Canvas) {
        if (milestoneBannerText.isBlank() || milestoneBannerLife <= 0f) return

        val alpha = (milestoneBannerLife.coerceIn(0f, 1f) * 255).toInt()
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha / 2, 0, 229, 255) }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 215, 64)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 255, 255)
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            setShadowLayer(12f, 0f, 0f, 0xFFFFD740.toInt())
        }

        val rect = RectF(screenW * 0.18f, screenH * 0.15f, screenW * 0.82f, screenH * 0.21f)
        canvas.drawRoundRect(rect, 28f, 28f, bannerPaint)
        canvas.drawRoundRect(rect, 28f, 28f, strokePaint)
        canvas.drawText(milestoneBannerText, screenW / 2f, rect.centerY() + 12f, textPaint)
    }

    private fun spawnPipe(difficulty: DifficultyScaler.DifficultyLevel) {
        val minGapTop = 150f
        val maxGapTop = (screenH - groundH - difficulty.gapSize - 150f).coerceAtLeast(minGapTop + 50f)
        
        val gapTop: Float
        if (lastGapTop == -1f) {
            gapTop = screenH / 2f - difficulty.gapSize / 2f
        } else {
            // Prevent impossible scenarios: constrain gap to reachable distance
            val maxJump = 250f 
            val maxFall = 350f 
            val minT = (lastGapTop - maxJump).coerceAtLeast(minGapTop)
            val maxT = (lastGapTop + maxFall).coerceAtMost(maxGapTop)
            gapTop = Random.nextFloat() * (maxT - minT) + minT
        }
        lastGapTop = gapTop
        
        val gapBottom = gapTop + difficulty.gapSize

        val pipe = pipePool.acquire()
        pipe.init(screenW + 50f, gapTop, gapBottom, difficulty.pipeSpeed)

        val placedCoins = GreedyPlacer.placeCoinPattern(screenW + 50f, gapTop, gapBottom, difficulty.coinChance, pipe.width)
        for (item in placedCoins) {
            if (item.type == GreedyPlacer.ItemType.COIN) {
                val coin = coinPool.acquire()
                coin.init(item.x, item.y, difficulty.pipeSpeed)
            }
        }

        val powerUp = GreedyPlacer.decidePowerUp(
            screenW + 50f + pipe.width / 2f,
            gapTop,
            gapBottom,
            difficulty.powerUpChance,
            scoreCalculator.getTotalScore()
        )
        if (powerUp != null) {
            val pooledPowerUp = powerUpPool.acquire()
            pooledPowerUp.init(powerUp.x, powerUp.y, powerUp.type, difficulty.pipeSpeed)
        }
    }

    private fun maybeTriggerMilestone() {
        val score = scoreCalculator.getTotalScore()
        if (score > 0 && score % 10 == 0) {
            milestoneBannerText = when {
                score >= 60 -> "MYTHIC STREAK"
                score >= 30 -> "CROWD GOING WILD"
                else -> "MOMENTUM UP"
            }
            milestoneBannerLife = 1f
            particleManager.spawnExplosion(bird.x, bird.y, 0xFFFFD740.toInt(), 10)
            vibrate(25)
        }
    }

    private fun maybeTriggerNearMiss(pipe: Pipe) {
        if (pipe.nearMissTriggered || !pipe.isActive) return
        val overlapsX = bird.x + bird.radius > pipe.x && bird.x - bird.radius < pipe.x + pipe.width
        if (!overlapsX) return

        val edgeDistance = minOf(abs(bird.y - pipe.gapTopY), abs(pipe.gapBottomY - bird.y))
        if (edgeDistance in 1f..44f) {
            pipe.nearMissTriggered = true
            nearMissCount++
            runDescriptor = "Clutch flying x$nearMissCount"
            milestoneBannerText = "NEAR MISS"
            milestoneBannerLife = 0.75f
            addScorePopup(bird.x, bird.y - 70f, "SMOOTH!", 0xFF80D8FF.toInt())
            particleManager.spawnPowerUpCollect(bird.x, bird.y, 0xFF80D8FF.toInt())
            if (scoreCalculator.getChainLength() >= 4) {
                addScorePopup(bird.x, bird.y - 100f, scoreCalculator.getMultiplierText(), 0xFFFFD740.toInt())
            }
            vibrate(10)
        }
    }

    private fun updateRunDescriptor() {
        runDescriptor = when {
            bird.hasShield -> "Shielded push"
            bird.hasMagnet -> "Coin vacuum online"
            bird.isSlowMo -> "Precision mode"
            scoreCalculator.getChainLength() >= 12 -> "Untouchable rhythm"
            scoreCalculator.getChainLength() >= 6 -> "Combo building"
            nearMissCount >= 3 -> "Clutch flying x$nearMissCount"
            else -> "Stay centered, keep flow"
        }
    }

    private fun onDeath() {
        if (gameState == GameState.GAME_OVER) return
        gameState = GameState.GAME_OVER
        deathTime = System.currentTimeMillis()
        flashAlpha = 200
        shakeX = 15f
        shakeY = 10f
        particleManager.spawnExplosion(bird.x, bird.y, 0xFFFF5722.toInt(), 18)
        soundManager.playCrashSound()
        vibrate(80)

        val score = scoreCalculator.getTotalScore()
        val coins = scoreCalculator.getTotalCoins()
        val chain = scoreCalculator.getChainLength()
        prefsManager.updateHighScore(score)
        prefsManager.addCoins(coins)
        prefsManager.incrementGamesPlayed()
        prefsManager.updateBestChain(chain)
    }

    private fun addScorePopup(x: Float, y: Float, text: String, color: Int) {
        scorePopups.add(ScorePopup(x, y, text, 1f, color))
    }

    private fun vibrate(ms: Long) {
        if (!prefsManager.vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val hamburgerRect = RectF(screenW - 140f, 20f, screenW - 20f, 140f)
            
            if (gameState == GameState.READY || gameState == GameState.PLAYING) {
                if (hamburgerRect.contains(event.x, event.y)) {
                    gameState = GameState.PAUSED
                    soundManager.playScoreSound()
                    vibrate(10)
                    return true
                }
            }

            when (gameState) {
                GameState.READY -> {
                    gameState = GameState.PLAYING
                    gameStartTime = System.currentTimeMillis()
                    lastPipeSpawnTime = System.currentTimeMillis()
                    bird.jump()
                    soundManager.playJumpSound()
                    vibrate(10)
                }
                GameState.PLAYING -> {
                    bird.jump()
                    soundManager.playJumpSound()
                    vibrate(10)
                }
                GameState.PAUSED -> {
                    val btnResume = RectF(screenW * 0.2f, screenH * 0.26f, screenW * 0.8f, screenH * 0.26f + 100f)
                    val btnNewGame = RectF(screenW * 0.2f, screenH * 0.38f, screenW * 0.8f, screenH * 0.38f + 100f)
                    val btnSound = RectF(screenW * 0.2f, screenH * 0.50f, screenW * 0.8f, screenH * 0.50f + 100f)
                    val btnVibration = RectF(screenW * 0.2f, screenH * 0.62f, screenW * 0.8f, screenH * 0.62f + 100f)
                    val btnLobby = RectF(screenW * 0.2f, screenH * 0.74f, screenW * 0.8f, screenH * 0.74f + 100f)
                    
                    if (btnResume.contains(event.x, event.y)) {
                        gameState = GameState.PLAYING
                        soundManager.playScoreSound()
                    } else if (btnNewGame.contains(event.x, event.y)) {
                        resetGame()
                        gameState = GameState.READY
                        soundManager.playScoreSound()
                    } else if (btnSound.contains(event.x, event.y)) {
                        prefsManager.soundEnabled = !prefsManager.soundEnabled
                        soundManager.enabled = prefsManager.soundEnabled
                        soundManager.playScoreSound()
                    } else if (btnVibration.contains(event.x, event.y)) {
                        prefsManager.vibrationEnabled = !prefsManager.vibrationEnabled
                        soundManager.playScoreSound()
                    } else if (btnLobby.contains(event.x, event.y)) {
                        onRequestLobby?.invoke()
                    }
                }
                else -> Unit
            }
        }
        return true
    }
}
