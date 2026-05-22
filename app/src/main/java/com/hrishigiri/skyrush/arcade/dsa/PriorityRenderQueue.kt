package com.hrishigiri.skyrush.arcade.dsa

import java.util.PriorityQueue

/**
 * DSA: Priority Queue for render ordering.
 *
 * Uses a min-heap (PriorityQueue) to manage the rendering order of
 * game entities. Objects with lower z-order are drawn first (background),
 * ensuring correct visual layering without manual sorting each frame.
 *
 * Time Complexity:
 *   - Enqueue: O(log n)
 *   - Dequeue (render): O(log n)
 *   - Peek: O(1)
 */

data class RenderItem(
    val zOrder: Int,       // Lower = drawn first (background)
    val tag: String,       // Identifier for the renderable
    val drawAction: () -> Unit  // Lambda to execute the draw call
) : Comparable<RenderItem> {
    override fun compareTo(other: RenderItem): Int = this.zOrder.compareTo(other.zOrder)
}

class PriorityRenderQueue {
    private val queue = PriorityQueue<RenderItem>()

    /** Enqueue a renderable with its z-order priority */
    fun enqueue(zOrder: Int, tag: String, drawAction: () -> Unit) {
        queue.offer(RenderItem(zOrder, tag, drawAction))
    }

    /**
     * Render all items in priority order (lowest z-order first).
     * Dequeues each item and executes its draw action.
     * This guarantees correct visual layering every frame.
     */
    fun renderAll() {
        while (queue.isNotEmpty()) {
            queue.poll()?.drawAction?.invoke()
        }
    }

    /** Clear the render queue */
    fun clear() {
        queue.clear()
    }

    val size: Int get() = queue.size
}
