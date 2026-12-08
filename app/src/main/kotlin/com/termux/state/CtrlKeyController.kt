package com.termux.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class CtrlMode { Off, Once, Locked }

class CtrlKeyController {
    var mode by mutableStateOf(CtrlMode.Off)
        private set

    fun tap() {
        mode = when (mode) {
            CtrlMode.Off -> CtrlMode.Once
            CtrlMode.Once -> CtrlMode.Locked
            CtrlMode.Locked -> CtrlMode.Off
        }
    }

    fun longPress() {
        mode = CtrlMode.Locked
    }

    fun readAndConsume(): Boolean = when (mode) {
        CtrlMode.Off -> false
        CtrlMode.Once -> {
            mode = CtrlMode.Off
            true
        }
        CtrlMode.Locked -> true
    }
}
