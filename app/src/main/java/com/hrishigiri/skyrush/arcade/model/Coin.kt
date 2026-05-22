package com.hrishigiri.skyrush.arcade.model

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Collectible coin with rotation animation.
 * Uses shared paints to avoid per-frame allocations.
 */
class Coin {
    var x = 0f
    var y = 0f
    var radius = 20f
    var isActive = false
    var speed = 8f
    private var rotationAngle = 0f
    private var sparklePhase = 0f

    companion object {
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFD700.toInt()
        }
        private val coinPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFB300.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF8F00.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
    }

    fun init(startX: Float, startY: Float, coinSpeed: Float) {
        x = startX
        y = startY
        speed = coinSpeed
        isActive = true
        rotationAngle = 0f
        sparklePhase = ((startX + startY) % 360f)
    }

    fun update(speedMultiplier: Float = 1f) {
        if (!isActive) return
        x -= speed * speedMultiplier
        rotationAngle += 5f
        sparklePhase += 3f
        if (x + radius < 0) isActive = false
    }

    fun draw(canvas: Canvas) {
        if (!isActive) return

        val scaleX = abs(cos(Math.toRadians(rotationAngle.toDouble()))).toFloat().coerceAtLeast(0.2f)

        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scaleX, 1f)

        canvas.drawCircle(0f, 0f, radius * 1.25f, glowPaint)

        coinPaint.shader = RadialGradient(
            -3f,
            -3f,
            radius,
            intArrayOf(0xFFFFE082.toInt(), 0xFFFFD700.toInt(), 0xFFFF8F00.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, 0f, radius, coinPaint)
        canvas.drawCircle(0f, 0f, radius * 0.7f, ringPaint)

        textPaint.textSize = radius * 0.9f
        canvas.drawText("*", 0f, radius * 0.3f, textPaint)

        val sparkleX = (cos(Math.toRadians(sparklePhase.toDouble())) * radius * 0.35f).toFloat()
        val sparkleY = (sin(Math.toRadians(sparklePhase.toDouble())) * radius * 0.35f).toFloat()
        canvas.drawCircle(sparkleX - 2f, sparkleY - 4f, 2.5f, sparklePaint)

        canvas.restore()
    }

    fun getBounds(): RectF {
        return RectF(x - radius, y - radius, x + radius, y + radius)
    }

    fun reset() {
        isActive = false
        x = 0f
        y = 0f
    }
}
