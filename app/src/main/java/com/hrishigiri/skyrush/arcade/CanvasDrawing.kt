package com.hrishigiri.skyrush.arcade

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class CanvasDrawing @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {


    private var birdX = 300f
    private var birdY = 600f


    private var velocityY = 0f

    private val gravity = 2.0f
    private val jumpForce = -30f

    private val birdRadius = 45f

    private val birdPaint = Paint().apply {
        color = Color.BLACK

        isAntiAlias = true

    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)




        canvas.drawCircle(birdX, birdY, birdRadius, birdPaint)


        velocityY += gravity
        birdY += velocityY


        if (birdY > height - birdRadius) {
            birdY = height - birdRadius
            velocityY = 0f
        }


        if (birdY < birdRadius) {
            birdY = birdRadius
            velocityY = 0f
        }


        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            velocityY = jumpForce

        }
        return true
    }
}
