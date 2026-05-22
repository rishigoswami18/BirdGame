package com.hrishigiri.skyrush.arcade.manager

import android.graphics.Canvas
import com.hrishigiri.skyrush.arcade.dsa.ObjectPool
import com.hrishigiri.skyrush.arcade.model.Particle
import kotlin.random.Random

/**
 * Particle system using ObjectPool (Queue DSA) for zero-allocation effects.
 * Manages creation, update, and rendering of all particle effects.
 */
class ParticleManager {
    private val particlePool = ObjectPool(
        capacity = 200,
        factory = { Particle() },
        reset = { it.reset() }
    )

    fun spawnExplosion(x: Float, y: Float, color: Int, count: Int = 15) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 360f
            val speed = Random.nextFloat() * 8f + 2f
            val vx = (Math.cos(Math.toRadians(angle.toDouble())) * speed).toFloat()
            val vy = (Math.sin(Math.toRadians(angle.toDouble())) * speed).toFloat()
            val p = particlePool.acquire()
            val type = if (Random.nextFloat() < 0.3f) Particle.ParticleType.STAR else Particle.ParticleType.SPARK
            p.init(x, y, vx, vy, Random.nextFloat() * 0.5f + 0.3f, Random.nextFloat() * 5f + 3f, color, type)
        }
    }

    fun spawnCoinCollect(x: Float, y: Float) {
        spawnExplosion(x, y, 0xFFFFD700.toInt(), 7)
        // Plus some ring effects
        for (i in 0..1) {
            val p = particlePool.acquire()
            p.init(x, y, 0f, -1f, 0.4f, 8f + i * 5f, 0xFFFFE082.toInt(), Particle.ParticleType.RING)
        }
    }

    fun spawnPowerUpCollect(x: Float, y: Float, color: Int) {
        spawnExplosion(x, y, color, 12)
    }

    fun spawnScorePopup(x: Float, y: Float) {
        for (i in 0..3) {
            val p = particlePool.acquire()
            val vx = (Random.nextFloat() - 0.5f) * 4f
            p.init(x, y, vx, -3f, 0.6f, 4f, 0xFFFFFFFF.toInt(), Particle.ParticleType.STAR)
        }
    }

    fun update() {
        val active = particlePool.getActiveObjects()
        for (p in active) {
            p.update()
            if (!p.isActive) particlePool.release(p)
        }
    }

    fun draw(canvas: Canvas) {
        for (p in particlePool.getActiveObjects()) {
            p.draw(canvas)
        }
    }

    fun clear() {
        particlePool.releaseAll()
    }
}
