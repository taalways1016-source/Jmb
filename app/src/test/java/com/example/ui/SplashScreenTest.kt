package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.screens.welcome.SplashScreen
import com.example.ui.theme.JamiahTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SplashScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun splashScreen_mainLogoRemainsStatic_andJmbMiniIconIsDirectlyBelow() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                SplashScreen()
            }
        }
        composeRule.mainClock.advanceTimeBy(16)

        val mainLogoNode = composeRule.onNodeWithTag("splash_institute_logo")
        val miniIconNode = composeRule.onNodeWithTag("splash_jmb_mini_icon")

        mainLogoNode.assertIsDisplayed()
        miniIconNode.assertIsDisplayed()
        composeRule.onNodeWithText("JMB", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Jamiah Muhammadia Badaria").assertIsDisplayed()
        composeRule.onNodeWithText("Ilm • Amal • Islah").assertIsDisplayed()

        val initialLogoBounds = mainLogoNode.getUnclippedBoundsInRoot()
        val initialMiniBounds = miniIconNode.getUnclippedBoundsInRoot()

        // Mini-icon must be placed directly below the main logo
        assertTrue(
            "Expected mini icon top (${initialMiniBounds.top}) >= main logo bottom (${initialLogoBounds.bottom})",
            initialMiniBounds.top >= initialLogoBounds.bottom
        )

        // Advance animation clock through multiple half-cycles and verify main logo never moves
        composeRule.mainClock.advanceTimeBy(550)
        val midLogoBounds = mainLogoNode.getUnclippedBoundsInRoot()
        assertEquals(initialLogoBounds, midLogoBounds)

        composeRule.mainClock.advanceTimeBy(600)
        val lateLogoBounds = mainLogoNode.getUnclippedBoundsInRoot()
        assertEquals(initialLogoBounds, lateLogoBounds)
    }
}
