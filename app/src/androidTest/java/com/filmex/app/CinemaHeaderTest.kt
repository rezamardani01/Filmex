package com.filmex.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.filmex.app.screens.CinemaHeader
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CinemaHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun longRtlAndEnglishFallbackStayInBounds() {
        val fa = "به من اعتماد کن پیامبر دروغین ".repeat(5).trim()
        val en = "Trust Me The False Prophet"
        val home = mutableStateOf(true)
        val primary = mutableStateOf(fa)
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    CinemaHeader("", "", primary.value, en, Modifier.width(320.dp).height(320.dp),
                        home = home.value) { Text("مشاهده جزئیات") }
                }
            }
        }
        compose.onNodeWithText(fa).assertIsDisplayed()
        compose.onNodeWithText(en).assertIsDisplayed()
        compose.onNodeWithText("مشاهده جزئیات").assertIsDisplayed()
        val right = compose.onNodeWithText(fa).fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { home.value = false }
        val left = compose.onNodeWithText(fa).fetchSemanticsNode().boundsInRoot
        assertTrue(right.left > left.left && right.right > left.right)
        compose.runOnIdle { primary.value = en }
        compose.onAllNodesWithText(en).assertCountEquals(1)
    }
}
