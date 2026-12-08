package com.termux

import com.termux.state.CtrlKeyController
import com.termux.state.CtrlMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CtrlKeyStateTest {

    @Test
    fun tapCyclesOffOnceLockedOff() {
        val controller = CtrlKeyController()
        assertEquals(CtrlMode.Off, controller.mode)
        controller.tap()
        assertEquals(CtrlMode.Once, controller.mode)
        controller.tap()
        assertEquals(CtrlMode.Locked, controller.mode)
        controller.tap()
        assertEquals(CtrlMode.Off, controller.mode)
    }

    @Test
    fun onceModeIsConsumedByTheNextKeyOnly() {
        val controller = CtrlKeyController()
        controller.tap()
        assertTrue(controller.readAndConsume())
        assertFalse(controller.readAndConsume())
        assertEquals(CtrlMode.Off, controller.mode)
    }

    @Test
    fun longPressLocksAndStaysOnUntilTappedOff() {
        val controller = CtrlKeyController()
        controller.longPress()
        assertEquals(CtrlMode.Locked, controller.mode)
        assertTrue(controller.readAndConsume())
        assertTrue(controller.readAndConsume())
        assertTrue(controller.readAndConsume())
        controller.tap()
        assertEquals(CtrlMode.Off, controller.mode)
        assertFalse(controller.readAndConsume())
    }
}
