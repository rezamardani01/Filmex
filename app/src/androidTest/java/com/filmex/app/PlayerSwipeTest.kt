package com.filmex.app

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PlayerSwipeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun physicalDirectionAndLock() {
        val targets = mutableListOf<Long>()
        val enabled = mutableStateOf(true)
        val gestures = mutableStateOf(true)
        compose.setContent {
            GestureSurface(enabled.value, gestures.value, false, {},
                { 150000L to 300000L }, { targets.add(it) }) {}
        }
        compose.onRoot().performTouchInput { swipeRight() }
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.runOnIdle {
            assertEquals(2, targets.size)
            assertTrue(targets[0] > 150000L)
            assertTrue(targets[1] < 150000L)
            gestures.value = false
        }
        compose.onRoot().performTouchInput { swipeRight() }
        compose.runOnIdle {
            gestures.value = true
            enabled.value = false
        }
        compose.onRoot().performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(2, targets.size) }
    }
}
