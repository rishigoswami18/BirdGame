package com.hrishigiri.skyrush.arcade.dsa

import java.util.LinkedList

/**
 * DSA: Queue-based Object Pool using LinkedList as a Queue.
 *
 * Uses a circular queue (LinkedList) to efficiently recycle game objects
 * (pipes, coins, particles) instead of creating new ones each frame.
 * This eliminates garbage collection stutters and maintains smooth 60fps.
 *
 * Time Complexity: O(1) for acquire and release
 * Space Complexity: O(n) where n = pool capacity
 */
class ObjectPool<T>(
    private val capacity: Int,
    private val factory: () -> T,
    private val reset: (T) -> Unit
) {
    // LinkedList used as a Queue (FIFO) for object recycling
    private val available: LinkedList<T> = LinkedList()
    private val inUse: LinkedList<T> = LinkedList()

    init {
        // Pre-populate the pool to avoid runtime allocations
        for (i in 0 until capacity) {
            available.offer(factory())
        }
    }

    /**
     * Acquire an object from the pool.
     * Dequeues from the available queue (O(1)).
     * If pool is exhausted, creates a new object (overflow handling).
     */
    fun acquire(): T {
        val obj = if (available.isNotEmpty()) {
            available.poll()!!
        } else {
            // Pool exhausted - create overflow object
            factory()
        }
        inUse.offer(obj)
        return obj
    }

    /**
     * Release an object back to the pool.
     * Resets the object and enqueues it back (O(1)).
     */
    fun release(obj: T) {
        inUse.remove(obj)
        reset(obj)
        if (available.size < capacity) {
            available.offer(obj)
        }
    }

    /**
     * Release all objects back to the pool.
     * Iterates through in-use queue and moves all back to available.
     */
    fun releaseAll() {
        while (inUse.isNotEmpty()) {
            val obj = inUse.poll()!!
            reset(obj)
            if (available.size < capacity) {
                available.offer(obj)
            }
        }
    }

    /** Get count of currently active objects */
    val activeCount: Int get() = inUse.size

    /** Get count of available objects in pool */
    val availableCount: Int get() = available.size

    /** Get all currently in-use objects as a list */
    fun getActiveObjects(): List<T> = inUse.toList()
}
