package com.termux.ui.actionbar

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Repeats an action after an initial hold delay (350ms) at a fixed interval (50ms).
 * Used exclusively for directional arrow keys.
 */
class KeyRepeatController(private val scope: CoroutineScope) {
    private var job: Job? = null

    fun start(onFire: () -> Unit) {
        stop()
        onFire()
        job = scope.launch {
            delay(INITIAL_DELAY_MS)
            while (isActive) {
                onFire()
                delay(REPEAT_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    companion object {
        const val INITIAL_DELAY_MS = 350L
        const val REPEAT_INTERVAL_MS = 50L
    }
}
