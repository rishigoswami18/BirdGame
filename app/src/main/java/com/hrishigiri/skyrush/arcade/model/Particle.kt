package com.hrishigiri.skyrush.arcade.model

import android.graphics.*

/**
 * Particle for visual effects (explosions, sparkles, trails).
 * Managed by ObjectPool for zero-allocation particle system.
 */
class Particle {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var life = 0f
    var maxLife = 1f
    var radius = 5f
    var color = Color.WHITE
    var isActive = false
    var alpha = 255
    var type = ParticleType.SPARK

    enum class ParticleType { SPARK, STAR, RING, TRAIL }

    fun init(px: Float, py: Float, pvx: Float, pvy: Float, pLife: Float, pRadius: Float, pColor: Int, pType: ParticleType = ParticleType.SPARK) {
        x = px; y = py; vx = pvx; vy = pvy
        life = pLife; maxLife = pLife; radius = pRadius
        color = pColor; type = pType; isActive = true; alpha = 255
    }

    fun update() {
        if (!isActive) return
        x += vx; y += vy
        vy += 0.3f // gravity on particles
        life -= 0.016f
        alpha = ((life / maxLife) * 255).toInt().coerceIn(0, 255)
        if (life <= 0) isActive = false
    }

    fun draw(canvas: Canvas) {
        if (!isActive || alpha <= 0) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, Color.red(this@Particle.color), Color.green(this@Particle.color), Color.blue(this@Particle.color))
        }
        val currentRadius = radius * (life / maxLife).coerceAtLeast(0.1f)
        when (type) {
            ParticleType.SPARK -> canvas.drawCircle(x, y, currentRadius, paint)
            ParticleType.STAR -> {
                canvas.drawCircle(x, y, currentRadius, paint)
                paint.strokeWidth = 1.5f
                canvas.drawLine(x - currentRadius, y, x + currentRadius, y, paint)
                canvas.drawLine(x, y - currentRadius, x, y + currentRadius, paint)
            }
            ParticleType.RING -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawCircle(x, y, currentRadius * 2, paint)
            }
            ParticleType.TRAIL -> canvas.drawCircle(x, y, currentRadius * 0.7f, paint)
        }
    }

    fun reset() {
        isActive = false; x = 0f; y = 0f; vx = 0f; vy = 0f
        life = 0f; alpha = 0
    }
}
