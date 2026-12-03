package com.example.ui

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.InstituteSettings
import com.example.ui.screens.welcome.WelcomeScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DarkNavyBackground
import com.example.ui.theme.DarkStatusPresent
import com.example.ui.theme.JamiahTheme
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightStatusPresent
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.ThemeController
import com.example.ui.theme.ThemePreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ThemeAndDrawerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun themePreferencesRepository_persistsLightAndDarkModes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ThemePreferencesRepository(context)

        repo.setThemeMode(AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, repo.themeModeFlow.first())

        val reopenedRepo = ThemePreferencesRepository(context)
        assertEquals(AppThemeMode.DARK, reopenedRepo.themeModeFlow.first())

        reopenedRepo.toggleTheme(currentlyDark = true)
        assertEquals(AppThemeMode.LIGHT, reopenedRepo.themeModeFlow.first())
    }

    @Test
    fun jamiahTheme_switchesBluePaletteAndSemanticColors() {
        var darkState by mutableStateOf(false)
        var capturedBg = Color.Unspecified
        var capturedPresent = Color.Unspecified

        composeRule.setContent {
            JamiahTheme(
                darkTheme = darkState,
                themeController = ThemeController(
                    themeMode = if (darkState) AppThemeMode.DARK else AppThemeMode.LIGHT,
                    isDarkTheme = darkState,
                    onToggleTheme = { darkState = !darkState }
                )
            ) {
                capturedBg = MaterialTheme.colorScheme.background
                capturedPresent = StatusPresent
            }
        }

        composeRule.waitForIdle()
        assertEquals(LightBackground, capturedBg)
        assertEquals(LightStatusPresent, capturedPresent)

        darkState = true
        composeRule.waitForIdle()
        assertEquals(DarkNavyBackground, capturedBg)
        assertEquals(DarkStatusPresent, capturedPresent)
    }

    @Test
    fun welcomeScreen_hamburgerOpensDrawer_andThemeToggleSwitchesTheme() {
        var isDark by mutableStateOf(false)

        composeRule.setContent {
            JamiahTheme(
                darkTheme = isDark,
                themeController = ThemeController(
                    themeMode = if (isDark) AppThemeMode.DARK else AppThemeMode.LIGHT,
                    isDarkTheme = isDark,
                    onToggleTheme = { isDark = !isDark }
                )
            ) {
                WelcomeScreen(
                    settings = InstituteSettings(),
                    onOpenPublicResultPortal = {},
                    onAuthSuccess = {}
                )
            }
        }

        composeRule.onNodeWithTag("welcome_theme_toggle_button").performClick()
        composeRule.waitForIdle()
        assertEquals(true, isDark)

        composeRule.onNodeWithTag("welcome_hamburger_menu_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("welcome_drawer_student_login").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_drawer_admin_login").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_drawer_public_portal").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_theme_switch").assertIsDisplayed()
        composeRule.onNodeWithText("Dark Mode").assertIsDisplayed()
    }
}
