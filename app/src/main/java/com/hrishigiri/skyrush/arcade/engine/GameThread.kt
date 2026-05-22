package com.hrishigiri.skyrush.arcade.engine

import android.graphics.Canvas
import android.view.SurfaceHolder

/**
 * Dedicated game thread for smooth 60fps rendering.
 * Separates game loop from UI thread for consistent performance.
 */
class GameThread(
    private val surfaceHolder: SurfaceHolder,
    private val gameSurfaceView: GameSurfaceView
) : Thread() {

    var running = false
    private val targetFPS = 60
    private val targetFrameTime = 1000L / targetFPS

    override fun run() {
        var canvas: Canvas?
        while (running) {
            val startTime = System.currentTimeMillis()
            canvas = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    synchronized(surfaceHolder) {
                        gameSurfaceView.update()
                        gameSurfaceView.render(canvas)
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {}
                }
            }
            val elapsed = System.currentTimeMillis() - startTime
            val sleepTime = targetFrameTime - elapsed
            if (sleepTime > 0) {
                try { sleep(sleepTime) } catch (_: InterruptedException) {}
            }
        }
    }
}
