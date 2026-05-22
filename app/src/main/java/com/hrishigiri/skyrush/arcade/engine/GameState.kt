package com.hrishigiri.skyrush.arcade.engine

/**
 * Game state machine for managing transitions.
 */
enum class GameState {
    READY,      // Waiting for first tap
    PLAYING,    // Active gameplay
    GAME_OVER,  // Bird died, showing death animation
    PAUSED      // Game paused
}
