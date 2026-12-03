package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.data.model.InstituteSettings
import com.example.ui.components.RotatingOfficialLogoLoader
import com.example.ui.screens.welcome.WelcomeScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamiahTheme
import com.example.ui.theme.ThemeController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class LoginThemeAndLoaderTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun welcomeScreen_rendersExactThemeElementsAndSwitchesLoginModes() {
        composeRule.setContent {
            JamiahTheme(
                darkTheme = false,
                themeController = ThemeController(
                    themeMode = AppThemeMode.LIGHT,
                    isDarkTheme = false,
                    onToggleTheme = {}
                )
            ) {
                WelcomeScreen(
                    settings = InstituteSettings(
                        instituteName = "Jamiah Muhammadia Badaria",
                        tagline = "Center for Islamic & Modern Academic Excellence",
                        academicYear = "2026-2027",
                        isResultPortalOpen = true
                    ),
                    onOpenPublicResultPortal = {},
                    onAuthSuccess = {}
                )
            }
        }

        composeRule.onNodeWithTag("welcome_hero_logo").assertIsDisplayed()
        composeRule.onAllNodesWithText("Center for Islamic & Modern Academic Excellence").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Academic Year: 2026-2027").assertIsDisplayed()

        composeRule.onNodeWithTag("welcome_portal_logo").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Student Portal Login").onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Connected automatically to institute cloud").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Student Login").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Admin Login").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Private Profile").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Live Sync").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("student_google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Student Sign in with Google").performScrollTo().assertIsDisplayed()

        composeRule.onAllNodesWithText("Public Online Result Portal").onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("OPEN").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_public_result_portal_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Search Examination Results").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("© Jamiah Muhammadia Badaria").performScrollTo().assertIsDisplayed()

        // Switch to Admin Login
        composeRule.onNodeWithTag("welcome_admin_tab").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Administrator Login").onFirst().performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Server Verified").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Protected Access").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Administrator Sign in with Google").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun rotatingOfficialLogoLoader_mainLogoRemainsStatic_andGlobeMiniIconIsBelow() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                RotatingOfficialLogoLoader(
                    size = 76.dp,
                    message = "Loading Jamiah...",
                    testTag = "test_loader"
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(16)

        val mainLogo = composeRule.onNodeWithTag("test_loader_main_static", useUnmergedTree = true)
        val globeMini = composeRule.onNodeWithTag("test_loader_globe_mini", useUnmergedTree = true)

        mainLogo.assertIsDisplayed()
        globeMini.assertIsDisplayed()
        composeRule.onNodeWithText("Loading Jamiah...").assertIsDisplayed()

        val initialMainBounds = mainLogo.getUnclippedBoundsInRoot()
        val initialMiniBounds = globeMini.getUnclippedBoundsInRoot()

        assertTrue(
            "Expected globe mini top (${initialMiniBounds.top}) >= main logo bottom (${initialMainBounds.bottom})",
            initialMiniBounds.top >= initialMainBounds.bottom
        )

        composeRule.mainClock.advanceTimeBy(800)
        assertEquals(initialMainBounds, mainLogo.getUnclippedBoundsInRoot())
        assertEquals(initialMiniBounds, globeMini.getUnclippedBoundsInRoot())
    }
}
