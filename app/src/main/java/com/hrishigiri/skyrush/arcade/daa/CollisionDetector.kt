package com.hrishigiri.skyrush.arcade.daa

import android.graphics.RectF

/**
 * DAA: Axis-Aligned Bounding Box (AABB) Collision Detection.
 *
 * Implements the AABB collision detection algorithm - a fundamental
 * Divide and Conquer approach where we decompose complex shapes into
 * simple rectangles and test for overlap.
 *
 * Algorithm: Two rectangles collide if and only if they overlap on
 * BOTH the X-axis AND the Y-axis simultaneously.
 *
 * For the bird (circle), we use a slightly smaller bounding box to
 * create a "forgiving" hitbox - a game design trick that makes the
 * game feel fair while maintaining challenge.
 *
 * Time Complexity: O(1) per collision test
 * Space Complexity: O(1)
 */
object CollisionDetector {

    /**
     * Core AABB collision test.
     * Two rectangles overlap iff:
     *   a.left < b.right AND a.right > b.left AND
     *   a.top < b.bottom AND a.bottom > b.top
     */
    fun checkAABB(a: RectF, b: RectF): Boolean {
        return a.left < b.right &&
                a.right > b.left &&
                a.top < b.bottom &&
                a.bottom > b.top
    }

    /**
     * Circle-Rectangle collision for bird vs pipe.
     * Creates a forgiving hitbox by shrinking the circle's bounding box
     * by a tolerance factor (makes the game feel "fair").
     *
     * @param cx Circle center X
     * @param cy Circle center Y
     * @param radius Circle radius
     * @param rect Rectangle to test against
     * @param tolerance Hitbox shrink factor (0.0 = no forgiveness, 0.3 = very forgiving)
     */
    fun checkCircleRect(
        cx: Float, cy: Float, radius: Float,
        rect: RectF,
        tolerance: Float = 0.35f
    ): Boolean {
        val adjustedRadius = radius * (1f - tolerance)
        val birdRect = RectF(
            cx - adjustedRadius,
            cy - adjustedRadius,
            cx + adjustedRadius,
            cy + adjustedRadius
        )
        return checkAABB(birdRect, rect)
    }

    /**
     * Check if a point is inside a rectangle.
     * Used for coin/power-up collection detection.
     */
    fun checkPointInRect(px: Float, py: Float, rect: RectF): Boolean {
        return px >= rect.left && px <= rect.right &&
                py >= rect.top && py <= rect.bottom
    }

    /**
     * Circle-Circle collision for coin collection.
     * Distance² < (r1 + r2)² means collision.
     * We avoid sqrt for performance.
     */
    fun checkCircleCircle(
        x1: Float, y1: Float, r1: Float,
        x2: Float, y2: Float, r2: Float
    ): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val distSq = dx * dx + dy * dy
        val radiusSum = r1 + r2
        return distSq < radiusSum * radiusSum
    }

    /**
     * Batch collision check: bird against multiple obstacles.
     * Returns the first colliding obstacle or null.
     * Uses early exit for efficiency.
     */
    fun checkBirdAgainstObstacles(
        birdX: Float, birdY: Float, birdRadius: Float,
        obstacles: List<RectF>
    ): RectF? {
        for (obstacle in obstacles) {
            if (checkCircleRect(birdX, birdY, birdRadius, obstacle)) {
                return obstacle
            }
        }
        return null
    }
}
