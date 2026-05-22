package com.hrishigiri.skyrush.arcade.model

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.hrishigiri.skyrush.arcade.daa.GreedyPlacer
import kotlin.math.sin

/**
 * Power-up items: Shield, Magnet, Slow-Mo.
 * Uses shared paints to keep rendering lighter.
 */
class PowerUp {
    var x = 0f
    var y = 0f
    var type = GreedyPlacer.ItemType.SHIELD
    var isActive = false
    var speed = 8f
    var radius = 26f
    private var pulsePhase = 0f

    companion object {
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val symbolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
    }

    fun init(startX: Float, startY: Float, itemType: GreedyPlacer.ItemType, itemSpeed: Float) {
        x = startX
        y = startY
        type = itemType
        speed = itemSpeed
        isActive = true
        pulsePhase = 0f
    }

    fun update(speedMultiplier: Float = 1f) {
        if (!isActive) return
        x -= speed * speedMultiplier
        pulsePhase += 4f
        y += sin(Math.toRadians(pulsePhase.toDouble())).toFloat() * 0.55f
        if (x + radius < 0) isActive = false
    }

    fun draw(canvas: Canvas) {
        if (!isActive) return

        val pulse = 1f + sin(Math.toRadians(pulsePhase.toDouble())).toFloat() * 0.08f
        val drawRadius = radius * pulse
        val bgColor = when (type) {
            GreedyPlacer.ItemType.SHIELD -> 0xFF00B0FF.toInt()
            GreedyPlacer.ItemType.MAGNET -> 0xFFFF4081.toInt()
            GreedyPlacer.ItemType.SLOW_MO -> 0xFF7C4DFF.toInt()
            else -> 0xFFFFFFFF.toInt()
        }

        glowPaint.color = (bgColor and 0x00FFFFFF) or 0x33000000
        bgPaint.color = bgColor
        symbolPaint.textSize = drawRadius * 0.8f

        canvas.drawCircle(x, y, drawRadius * 1.35f, glowPaint)
        canvas.drawCircle(x, y, drawRadius, bgPaint)

        val symbol = when (type) {
            GreedyPlacer.ItemType.SHIELD -> "S"
            GreedyPlacer.ItemType.MAGNET -> "M"
            GreedyPlacer.ItemType.SLOW_MO -> "T"
            else -> "?"
        }
        canvas.drawText(symbol, x, y + drawRadius * 0.3f, symbolPaint)
        canvas.drawCircle(x, y, drawRadius, borderPaint)
    }

    fun getBounds(): RectF = RectF(x - radius, y - radius, x + radius, y + radius)

    fun reset() {
        isActive = false
        x = 0f
        y = 0f
    }
}
