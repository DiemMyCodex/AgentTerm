package com.termux.ui.actionbar

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Fires an action only after the initial hold delay (350ms), then repeats it at a fixed
 * interval (50ms). Used for long-press actions such as holding Up to send Left.
 */
class KeyRepeatController(private val scope: CoroutineScope) {
    private var job: Job? = null

    fun startDeferred(onFire: () -> Unit) {
        stop()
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
