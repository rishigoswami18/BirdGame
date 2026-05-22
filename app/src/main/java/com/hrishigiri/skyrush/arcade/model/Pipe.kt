package com.hrishigiri.skyrush.arcade.model

import android.graphics.*

/**
 * Pipe obstacle entity with visual polish.
 * Pipes are managed via the ObjectPool (Queue DSA).
 */
class Pipe {
    var x = 0f
    var gapTopY = 0f
    var gapBottomY = 0f
    var width = 120f
    var speed = 8f
    var scored = false
    var nearMissTriggered = false
    var isActive = false

    // Colors for neon/cyberpunk gradient
    private val pipeCoreColor = 0xFF0D1117.toInt()     // Very dark blue/black
    private val pipeEdgeColor = 0xFF00E5FF.toInt()     // Neon Cyan
    private val pipeCapColor = 0xFF1A237E.toInt()      // Deep blue for cap core
    private val glowColor = 0x8800E5FF.toInt()         // Cyan glow

    companion object {
        const val CAP_HEIGHT = 40f
        const val CAP_EXTRA_WIDTH = 16f
    }

    fun init(startX: Float, gapTop: Float, gapBottom: Float, pipeSpeed: Float) {
        x = startX
        gapTopY = gapTop
        gapBottomY = gapBottom
        speed = pipeSpeed
        scored = false
        nearMissTriggered = false
        isActive = true
    }

    fun update(speedMultiplier: Float = 1f) {
        if (!isActive) return
        x -= speed * speedMultiplier
    }

    fun isOffScreen(): Boolean = x + width < -50f

    fun getTopPipeRect(): RectF {
        return RectF(x, 0f, x + width, gapTopY)
    }

    fun getBottomPipeRect(screenHeight: Float): RectF {
        return RectF(x, gapBottomY, x + width, screenHeight)
    }

    fun getTopCapRect(): RectF {
        return RectF(
            x - CAP_EXTRA_WIDTH / 2f,
            gapTopY - CAP_HEIGHT,
            x + width + CAP_EXTRA_WIDTH / 2f,
            gapTopY
        )
    }

    fun getBottomCapRect(): RectF {
        return RectF(
            x - CAP_EXTRA_WIDTH / 2f,
            gapBottomY,
            x + width + CAP_EXTRA_WIDTH / 2f,
            gapBottomY + CAP_HEIGHT
        )
    }

    fun draw(canvas: Canvas, screenHeight: Float, bitmap: Bitmap? = null) {
        if (!isActive) return

        val topRect = getTopPipeRect()
        val bottomRect = getBottomPipeRect(screenHeight)
        
        if (bitmap != null) {
            // Draw Top Pipe (flipped vertically)
            canvas.save()
            canvas.scale(1f, -1f, topRect.centerX(), topRect.centerY())
            canvas.drawBitmap(bitmap, null, topRect, null)
            canvas.restore()
            
            // Draw Bottom Pipe
            canvas.drawBitmap(bitmap, null, bottomRect, null)
            return
        }

        val topCapRect = getTopCapRect()
        val bottomCapRect = getBottomCapRect()

        // Glow Paint
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pipeEdgeColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
            setShadowLayer(15f, 0f, 0f, glowColor)
        }

        // Core Fill Paint
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                topRect.left, 0f, topRect.right, 0f,
                intArrayOf(pipeCoreColor, 0xFF15202B.toInt(), pipeCoreColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        // Cap Fill Paint
        val capFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                topCapRect.left, 0f, topCapRect.right, 0f,
                intArrayOf(pipeCapColor, 0xFF283593.toInt(), pipeCapColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        // Draw Top Pipe
        canvas.drawRoundRect(topRect, 10f, 10f, corePaint)
        canvas.drawRoundRect(topRect, 10f, 10f, glowPaint)
        
        // Top Cap
        canvas.drawRoundRect(topCapRect, 8f, 8f, capFillPaint)
        canvas.drawRoundRect(topCapRect, 8f, 8f, glowPaint)

        // Draw Bottom Pipe
        canvas.drawRoundRect(bottomRect, 10f, 10f, corePaint)
        canvas.drawRoundRect(bottomRect, 10f, 10f, glowPaint)
        
        // Bottom Cap
        canvas.drawRoundRect(bottomCapRect, 8f, 8f, capFillPaint)
        canvas.drawRoundRect(bottomCapRect, 8f, 8f, glowPaint)

        // Tech details - inner lines
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x6600E5FF.toInt()
            strokeWidth = 2f
        }
        
        // Top pipe details
        var y = topRect.top + 30f
        while (y < topRect.bottom - 20f) {
            canvas.drawLine(topRect.left + 15f, y, topRect.right - 15f, y, detailPaint)
            y += 40f
        }
        
        // Bottom pipe details
        y = bottomRect.top + 40f
        while (y < bottomRect.bottom - 20f) {
            canvas.drawLine(bottomRect.left + 15f, y, bottomRect.right - 15f, y, detailPaint)
            y += 40f
        }
    }

    fun reset() {
        x = 0f
        gapTopY = 0f
        gapBottomY = 0f
        scored = false
        nearMissTriggered = false
        isActive = false
    }
}
