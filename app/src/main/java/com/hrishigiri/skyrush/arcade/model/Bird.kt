package com.hrishigiri.skyrush.arcade.model

import android.graphics.*

/**
 * Bird entity with physics-based movement.
 * Features smooth rotation based on velocity for realistic animation.
 */
class Bird {
    var x = 0f
    var y = 0f
    var velocityY = 0f
    var rotation = 0f
    var radius = 40f
    var isAlive = true
    var hasShield = false
    var shieldTimer = 0L
    var hasMagnet = false
    var magnetTimer = 0L
    var isSlowMo = false

    var wingAngle = 0f
    var wingDirection = 1f
    var legAngle = 0f
    var tailAngle = 0f
    var animTime = 0f
    var slowMoTimer = 0L

    // Animation
    private var trailPoints = mutableListOf<Pair<Float, Float>>()
    private val maxTrailLength = 12

    companion object {
        const val GRAVITY = 0.7f
        const val JUMP_FORCE = -12.5f
        const val MAX_VELOCITY = 18f
        const val ROTATION_SPEED = 4f
        const val MAX_ROTATION_UP = -30f
        const val MAX_ROTATION_DOWN = 70f
        const val SHIELD_DURATION = 5000L
        const val MAGNET_DURATION = 7000L
        const val SLOW_MO_DURATION = 4000L
        const val MAGNET_RANGE = 250f
    }

    fun init(startX: Float, startY: Float) {
        x = startX
        y = startY
        velocityY = 0f
        rotation = 0f
        isAlive = true
        hasShield = false
        hasMagnet = false
        isSlowMo = false
        trailPoints.clear()
    }

    fun update(screenHeight: Float, currentTime: Long) {
        if (!isAlive) return

        val gravityMult = if (isSlowMo) 0.5f else 1f

        // Apply gravity
        velocityY += GRAVITY * gravityMult
        velocityY = velocityY.coerceIn(-MAX_VELOCITY, MAX_VELOCITY)
        y += velocityY * gravityMult

        // Rotation based on velocity (smooth interpolation)
        val targetRotation = if (velocityY < 0) {
            MAX_ROTATION_UP
        } else {
            (velocityY / MAX_VELOCITY * MAX_ROTATION_DOWN).coerceAtMost(MAX_ROTATION_DOWN)
        }
        rotation += (targetRotation - rotation) * 0.1f * ROTATION_SPEED

        // Dynamic Animation Engine
        animTime += 0.1f
        val flapSpeed = if (velocityY < 0) 18f else 6f
        wingAngle += wingDirection * flapSpeed
        if (wingAngle > 40f || wingAngle < -40f) wingDirection *= -1f
        
        legAngle = (Math.sin(animTime.toDouble()) * 15f).toFloat()
        tailAngle = (Math.cos(animTime.toDouble() * 1.5) * 10f).toFloat()

        // Trail
        trailPoints.add(0, Pair(x, y))
        if (trailPoints.size > maxTrailLength) {
            trailPoints.removeAt(trailPoints.lastIndex)
        }

        // Bounds
        if (y > screenHeight - radius) {
            y = screenHeight - radius
            isAlive = false
        }
        if (y < radius) {
            y = radius
            velocityY = 0f
        }

        // Power-up timers
        if (hasShield && currentTime - shieldTimer > SHIELD_DURATION) hasShield = false
        if (hasMagnet && currentTime - magnetTimer > MAGNET_DURATION) hasMagnet = false
        if (isSlowMo && currentTime - slowMoTimer > SLOW_MO_DURATION) isSlowMo = false
    }

    fun jump() {
        if (!isAlive) return
        velocityY = JUMP_FORCE
    }

    fun activateShield(currentTime: Long) {
        hasShield = true
        shieldTimer = currentTime
    }

    fun activateMagnet(currentTime: Long) {
        hasMagnet = true
        magnetTimer = currentTime
    }

    fun activateSlowMo(currentTime: Long) {
        isSlowMo = true
        slowMoTimer = currentTime
    }

    fun getBounds(): RectF {
        return RectF(x - radius, y - radius, x + radius, y + radius)
    }

    fun draw(canvas: Canvas, bitmap: Bitmap? = null) {
        // Draw thruster trail
        drawTrail(canvas)

        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotation)

        // Dinosaur Body Colors (Neon Cyber-Dino)
        val bodyColor = 0xFF1A1A24.toInt()
        val highlightColor = 0xFF00E5FF.toInt()
        val eyeColor = 0xFFFF4081.toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = highlightColor
            setShadowLayer(8f, 0f, 0f, highlightColor)
        }

        // --- BACK WING ---
        canvas.save()
        canvas.translate(-radius * 0.2f, -radius * 0.2f)
        canvas.scale(1f, (wingAngle / 40f)) // 3D Flap effect
        val backWingPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(-radius * 1.5f, -radius * 1.2f)
            lineTo(-radius * 0.5f, -radius * 1.8f)
            lineTo(radius * 0.8f, -radius * 0.8f)
            close()
        }
        paint.color = 0xFF0D0D14.toInt()
        canvas.drawPath(backWingPath, paint)
        canvas.drawPath(backWingPath, strokePaint)
        canvas.restore()

        // --- TAIL ---
        canvas.save()
        canvas.translate(-radius * 0.8f, 0f)
        canvas.rotate(tailAngle)
        val tailPath = Path().apply {
            moveTo(0f, radius * 0.2f)
            lineTo(-radius * 1.8f, 0f)
            lineTo(0f, -radius * 0.2f)
            close()
        }
        paint.color = bodyColor
        canvas.drawPath(tailPath, paint)
        canvas.drawPath(tailPath, strokePaint)
        canvas.restore()

        // --- LEGS ---
        paint.color = bodyColor
        val drawLeg = { ang: Float, xOff: Float ->
            canvas.save()
            canvas.translate(xOff, radius * 0.5f)
            canvas.rotate(ang)
            val legPath = Path().apply {
                moveTo(-5f, 0f)
                lineTo(-5f, radius * 0.8f)
                lineTo(10f, radius * 0.8f)
                lineTo(10f, radius * 0.6f)
                lineTo(5f, radius * 0.6f)
                lineTo(5f, 0f)
                close()
            }
            canvas.drawPath(legPath, paint)
            canvas.drawPath(legPath, strokePaint)
            canvas.restore()
        }
        drawLeg(legAngle, -radius * 0.2f) // Back leg
        drawLeg(-legAngle, radius * 0.2f) // Front leg

        // --- BODY ---
        val bodyPath = Path().apply {
            val oval = RectF(-radius, -radius * 0.6f, radius * 0.8f, radius * 0.6f)
            addOval(oval, Path.Direction.CW)
        }
        paint.color = bodyColor
        canvas.drawPath(bodyPath, paint)
        canvas.drawPath(bodyPath, strokePaint)

        // --- HEAD & NECK ---
        val headPath = Path().apply {
            moveTo(radius * 0.5f, -radius * 0.2f) // neck bottom
            lineTo(radius * 1.2f, -radius * 0.8f) // head back
            lineTo(radius * 1.8f, -radius * 0.6f) // snout tip
            lineTo(radius * 1.6f, -radius * 0.2f) // jaw
            lineTo(radius * 0.7f, radius * 0.2f) // neck front
            close()
        }
        canvas.drawPath(headPath, paint)
        canvas.drawPath(headPath, strokePaint)

        // --- EYE ---
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            color = eyeColor
            setShadowLayer(10f, 0f, 0f, eyeColor)
        }
        canvas.drawCircle(radius * 1.3f, -radius * 0.5f, 6f, eyePaint)
        // Angry eyebrow
        val browPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = highlightColor
            strokeWidth = 4f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(radius * 1.2f, -radius * 0.6f, radius * 1.4f, -radius * 0.45f, browPaint)

        // --- FRONT WING ---
        canvas.save()
        canvas.translate(0f, -radius * 0.2f)
        canvas.scale(1f, (wingAngle / 40f)) // 3D Flap effect
        val frontWingPath = Path().apply {
            moveTo(-radius * 0.2f, 0f)
            lineTo(-radius * 1.2f, -radius * 1.5f)
            lineTo(0f, -radius * 2.2f)
            lineTo(radius * 1.2f, -radius * 1.0f)
            close()
        }
        paint.color = bodyColor
        canvas.drawPath(frontWingPath, paint)
        canvas.drawPath(frontWingPath, strokePaint)
        
        // Wing details
        canvas.drawLine(0f, -radius * 2.2f, -radius * 0.2f, 0f, strokePaint)
        canvas.restore()

        canvas.restore()

        // Shield effect
        if (hasShield) {
            val shieldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x5500E5FF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawCircle(x, y, radius + 12f, shieldPaint)
            val shieldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x2200E5FF.toInt()
            }
            canvas.drawCircle(x, y, radius + 12f, shieldFill)
        }

        // Magnet indicator
        if (hasMagnet) {
            val magnetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33FF4081.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
            }
            canvas.drawCircle(x, y, MAGNET_RANGE, magnetPaint)
        }
    }

    private fun drawTrail(canvas: Canvas) {
        if (trailPoints.size < 2) return
        for (i in 1 until trailPoints.size) {
            val progress = 1f - i.toFloat() / trailPoints.size
            val alpha = (progress * 150).toInt()
            
            // Outer cyan glow
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alpha, 0, 229, 255)
                setShadowLayer(10f, 0f, 0f, 0xFF00E5FF.toInt())
            }
            // Inner white-hot core
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(alpha, 255, 255, 255)
            }
            
            val trailRadius = radius * progress * 0.7f
            canvas.drawCircle(trailPoints[i].first, trailPoints[i].second, trailRadius, glowPaint)
            canvas.drawCircle(trailPoints[i].first, trailPoints[i].second, trailRadius * 0.4f, corePaint)
        }
    }
}
