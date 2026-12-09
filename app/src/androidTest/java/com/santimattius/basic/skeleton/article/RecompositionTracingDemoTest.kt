package com.santimattius.basic.skeleton.article

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class RecompositionTracingDemoTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun writingTheCounterUpdatesItsVisibleReader() {
        compose.setContent { RecompositionTracingDemo() }

        compose.onNodeWithText("Recomposition count: 0").assertIsDisplayed()
        compose.onNodeWithText("Increment count").performClick()
        compose.onNodeWithText("Recomposition count: 1").assertIsDisplayed()
        compose.onNodeWithText("Increment count").performClick()
        compose.onNodeWithText("Recomposition count: 2").assertIsDisplayed()
    }
}
