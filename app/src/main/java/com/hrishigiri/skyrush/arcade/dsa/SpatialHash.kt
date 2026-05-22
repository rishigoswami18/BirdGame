package com.hrishigiri.skyrush.arcade.dsa

import android.graphics.RectF

/**
 * DSA: Spatial Hashing for efficient collision detection.
 *
 * Divides the game world into a grid of cells. Each object is hashed
 * into the cell(s) it occupies. Collision checks only test objects
 * in the same or neighboring cells, dramatically reducing comparisons.
 *
 * Without spatial hashing: O(n²) collision checks per frame
 * With spatial hashing: O(n) average case
 *
 * Time Complexity:
 *   - Insert: O(1) amortized
 *   - Query: O(k) where k = objects in neighboring cells
 *   - Clear: O(n)
 */
class SpatialHash<T>(
    private val cellSize: Float,
    private val worldWidth: Float,
    private val worldHeight: Float
) {
    private val cols = (worldWidth / cellSize).toInt() + 1
    private val rows = (worldHeight / cellSize).toInt() + 1
    private val grid = HashMap<Long, MutableList<Pair<T, RectF>>>()

    /**
     * Hash function: converts 2D grid coordinates to a unique 1D key.
     * Uses bit shifting for fast computation.
     */
    private fun hashKey(col: Int, row: Int): Long {
        return (col.toLong() shl 32) or (row.toLong() and 0xFFFFFFFFL)
    }

    /** Clear all cells for the next frame */
    fun clear() {
        grid.values.forEach { it.clear() }
    }

    /**
     * Insert an object with its bounding box into the spatial hash.
     * Objects spanning multiple cells are inserted into each cell.
     */
    fun insert(obj: T, bounds: RectF) {
        val minCol = ((bounds.left / cellSize).toInt()).coerceIn(0, cols - 1)
        val maxCol = ((bounds.right / cellSize).toInt()).coerceIn(0, cols - 1)
        val minRow = ((bounds.top / cellSize).toInt()).coerceIn(0, rows - 1)
        val maxRow = ((bounds.bottom / cellSize).toInt()).coerceIn(0, rows - 1)

        for (col in minCol..maxCol) {
            for (row in minRow..maxRow) {
                val key = hashKey(col, row)
                grid.getOrPut(key) { mutableListOf() }.add(Pair(obj, bounds))
            }
        }
    }

    /**
     * Query: Find all objects that could potentially collide with the given bounds.
     * Only checks cells that the query bounds overlap with.
     */
    fun query(bounds: RectF): List<Pair<T, RectF>> {
        val result = mutableSetOf<Pair<T, RectF>>()
        val minCol = ((bounds.left / cellSize).toInt()).coerceIn(0, cols - 1)
        val maxCol = ((bounds.right / cellSize).toInt()).coerceIn(0, cols - 1)
        val minRow = ((bounds.top / cellSize).toInt()).coerceIn(0, rows - 1)
        val maxRow = ((bounds.bottom / cellSize).toInt()).coerceIn(0, rows - 1)

        for (col in minCol..maxCol) {
            for (row in minRow..maxRow) {
                val key = hashKey(col, row)
                grid[key]?.let { result.addAll(it) }
            }
        }
        return result.toList()
    }
}
