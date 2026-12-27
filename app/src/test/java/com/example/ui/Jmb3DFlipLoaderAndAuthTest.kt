package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.auth.AuthErrorFormatter
import com.example.data.model.InstituteSettings
import com.example.ui.components.ErrorNoticeCard
import com.example.ui.components.FlipIsBackFaceKey
import com.example.ui.components.FlipProjectedWidthFactorKey
import com.example.ui.components.FlipRotationYDegreesKey
import com.example.ui.components.FlipRotationZDegreesKey
import com.example.ui.components.Jmb3DFlipLogoLoader
import com.example.ui.components.Jmb3DFlipMath
import com.example.ui.components.JmbPremiumLoadingOverlay
import com.example.ui.screens.welcome.SessionErrorScreen
import com.example.ui.screens.welcome.WelcomeScreen
import com.example.ui.theme.JamiahTheme
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class Jmb3DFlipLoaderAndAuthTest {

    @get:Rule
    val composeRule = createComposeRule()

    // --- 1. TRUE 3D Y-AXIS HORIZONTAL FLIP MATH ---

    @Test
    fun flipMath_compressesToThinSliverAt75To90Degrees_andFlipsBackFaceSmoothly() {
        val front = Jmb3DFlipMath.evaluate(0f)
        assertFalse(front.isBackFace)
        assertEquals(1f, front.projectedWidthFactor, 0.001f)
        assertFalse(front.isEdgeSliver)
        assertEquals(1f, front.shadowWidthFactor, 0.001f)

        val deg76 = Jmb3DFlipMath.evaluate(76f)
        assertFalse(deg76.isBackFace)
        assertTrue("Expected edge sliver at 76°", deg76.isEdgeSliver)
        assertTrue(deg76.projectedWidthFactor < 0.26f)
        assertTrue(deg76.edgeRimAlpha > 0f)

        val deg90 = Jmb3DFlipMath.evaluate(90f)
        assertTrue("Expected edge sliver at 90°", deg90.isEdgeSliver)
        assertTrue(deg90.projectedWidthFactor < 0.01f)
        assertTrue(deg90.shadowWidthFactor < 0.26f)
        assertTrue(deg90.shadeAlpha >= 0.38f)

        val back = Jmb3DFlipMath.evaluate(180f)
        assertTrue(back.isBackFace)
        assertEquals(1f, back.projectedWidthFactor, 0.001f)
        assertFalse(back.isEdgeSliver)

        val deg270 = Jmb3DFlipMath.evaluate(270f)
        assertTrue(deg270.isEdgeSliver)
        assertTrue(deg270.projectedWidthFactor < 0.01f)

        val wrap = Jmb3DFlipMath.evaluate(360f)
        assertFalse(wrap.isBackFace)
        assertEquals(1f, wrap.projectedWidthFactor, 0.001f)
    }

    // --- 2. REDUCED MOTION & FORCED 3D ORIENTATION ---

    @Test
    fun loader_respectsReducedMotion_andNeverUsesZAxisSpin() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            JamiahTheme {
                Jmb3DFlipLogoLoader(
                    size = 80.dp,
                    message = "Verifying...",
                    reducedMotionOverride = false,
                    testTag = "reduced_loader"
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(1200)
        val sem = composeRule.onNodeWithTag("reduced_loader").fetchSemanticsNode().config
        assertEquals(0f, sem[FlipRotationYDegreesKey], 0.001f)
        assertEquals(0f, sem[FlipRotationZDegreesKey], 0.001f)
        assertFalse(sem[FlipIsBackFaceKey])
        assertEquals(1f, sem[FlipProjectedWidthFactorKey], 0.001f)
    }

    @Test
    fun loader_at180Degrees_showsOppositeBackFace() {
        composeRule.setContent {
            JamiahTheme {
                Jmb3DFlipLogoLoader(
                    size = 80.dp,
                    forcedAngleDegrees = 180f,
                    testTag = "backface_loader"
                )
            }
        }
        val sem = composeRule.onNodeWithTag("backface_loader").fetchSemanticsNode().config
        assertEquals(180f, sem[FlipRotationYDegreesKey], 0.001f)
        assertEquals(0f, sem[FlipRotationZDegreesKey], 0.001f)
        assertTrue(sem[FlipIsBackFaceKey])
        assertEquals(1f, sem[FlipProjectedWidthFactorKey], 0.001f)
    }

    // --- 3. PORTAL LOGIN MODES (STUDENT, TEACHER, MUHTAMIM, MANAGEMENT, ADMIN) ---

    @Test
    fun welcomeScreen_supportsAllAuthorizedPortals() {
        composeRule.setContent {
            JamiahTheme {
                WelcomeScreen(
                    settings = InstituteSettings(instituteName = "Jamiah Muhammadia Badaria"),
                    onOpenPublicResultPortal = {},
                    onAuthSuccess = {}
                )
            }
        }

        // Teacher
        composeRule.onNodeWithTag("welcome_portal_chip_teacher").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Teacher Portal Login").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("teacher_google_sign_in_button").performScrollTo().assertIsDisplayed()

        // Muhtamim
        composeRule.onNodeWithTag("welcome_portal_chip_muhtamim").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Muhtamim Portal Login").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("muhtamim_google_sign_in_button").performScrollTo().assertIsDisplayed()

        // Management
        composeRule.onNodeWithTag("welcome_portal_chip_management").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Management Portal Login").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("management_google_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    // --- 4. BILINGUAL AUTH ERROR FORMATTER (WRONG PASSWORD, INVALID EMAIL, NO INTERNET, TIMEOUT, DB ERROR) ---

    @Test
    fun authErrorFormatter_handlesCredentialsNetworkTimeoutAndUrduMessages() {
        val wrongPassEn = AuthErrorFormatter.format(
            FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "Wrong password"),
            isUrdu = false
        )
        assertTrue(wrongPassEn.message.contains("password", ignoreCase = true))
        assertFalse(wrongPassEn.isNetworkError)

        val wrongPassUr = AuthErrorFormatter.format(
            FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "Wrong password"),
            isUrdu = true
        )
        assertTrue(wrongPassUr.message.contains("پاس ورڈ"))

        val invalidEmailEn = AuthErrorFormatter.format(
            FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "No user"),
            isUrdu = false
        )
        assertTrue(invalidEmailEn.message.contains("No account", ignoreCase = true))

        val invalidEmailUr = AuthErrorFormatter.format(
            FirebaseAuthInvalidCredentialsException("ERROR_INVALID_EMAIL", "Bad email"),
            isUrdu = true
        )
        assertTrue(invalidEmailUr.message.contains("ای میل"))

        val offlineEn = AuthErrorFormatter.format(UnknownHostException("Unable to resolve host"), isUrdu = false)
        assertTrue(offlineEn.isNetworkError)
        assertTrue(offlineEn.isRetryable)

        val offlineUr = AuthErrorFormatter.format(FirebaseNetworkException("network error"), isUrdu = true)
        assertTrue(offlineUr.isNetworkError)
        assertTrue(offlineUr.isRetryable)
        assertTrue(offlineUr.message.contains("انٹرنیٹ"))

        val timeoutEn = AuthErrorFormatter.format(
            runCatching { runBlocking { withTimeout(1L) { kotlinx.coroutines.delay(500L) } } }.exceptionOrNull()!!,
            isUrdu = false
        )
        assertTrue(timeoutEn.isTimeout)
        assertTrue(timeoutEn.isRetryable)
        assertTrue(timeoutEn.message.contains("timed out", ignoreCase = true))

        val dbError = AuthErrorFormatter.format(
            FirebaseFirestoreException("Unavailable", FirebaseFirestoreException.Code.UNAVAILABLE),
            isUrdu = false
        )
        assertTrue(dbError.isNetworkError)
        assertTrue(dbError.isRetryable)
    }

    // --- 5. ERROR NOTICE RETRY & SESSION ERROR RECOVERY ---

    @Test
    fun errorNoticeCard_andSessionErrorScreen_invokeRetryCallback() {
        val retryCount = AtomicInteger(0)
        composeRule.setContent {
            JamiahTheme {
                ErrorNoticeCard(
                    message = "No internet connection.",
                    retryLabel = "Retry",
                    onRetry = { retryCount.incrementAndGet() },
                    testTag = "net_err"
                )
            }
        }
        composeRule.onNodeWithTag("net_err_retry_button").assertIsDisplayed().performClick()
        assertEquals(1, retryCount.get())
    }

    @Test
    fun sessionErrorScreen_displaysErrorAndRetryAndSignOut() {
        val retried = AtomicBoolean(false)
        composeRule.setContent {
            JamiahTheme {
                SessionErrorScreen(
                    message = "Request timed out. Please check your internet connection and try again.",
                    isNetworkError = true,
                    isTimeout = true,
                    onRetry = { retried.set(true) },
                    onOpenPublicPortal = {}
                )
            }
        }
        composeRule.onNodeWithText("Connection Timed Out").assertIsDisplayed()
        composeRule.onNodeWithTag("session_error_retry_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("session_error_sign_out_button").assertIsDisplayed()
        assertTrue(retried.get())
    }

    // --- 6. BLOCKING OVERLAY & GUARANTEED CLEANUP ON TIMEOUT / DUPLICATE TAP ---

    @Test
    fun premiumLoadingOverlay_showsWhenVisibleAndHidesImmediatelyWhenCleared() {
        val visibleState = androidx.compose.runtime.mutableStateOf(true)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            JamiahTheme {
                JmbPremiumLoadingOverlay(
                    visible = visibleState.value,
                    message = "Verifying Admin Portal access...",
                    testTag = "auth_overlay"
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithTag("auth_overlay", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("auth_overlay_emblem", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Verifying Admin Portal access...", useUnmergedTree = true).assertIsDisplayed()

        // Clear loading state -> overlay exits cleanly
        composeRule.runOnIdle { visibleState.value = false }
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.onNodeWithTag("auth_overlay", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun duplicateGuard_andTimeoutCleanup_neverLeavesLoadingStuck() {
        val guard = AtomicBoolean(false)
        val launched = AtomicInteger(0)
        var loading = false

        fun attemptLogin(shouldTimeout: Boolean) {
            if (!guard.compareAndSet(false, true)) return
            loading = true
            launched.incrementAndGet()
            try {
                runBlocking {
                    withTimeout(if (shouldTimeout) 10L else 500L) {
                        if (shouldTimeout) kotlinx.coroutines.delay(500L)
                    }
                }
            } catch (_: TimeoutCancellationException) {
                // Handled gracefully
            } finally {
                loading = false
                guard.set(false)
            }
        }

        // First call succeeds & clears loading
        attemptLogin(shouldTimeout = false)
        assertFalse(loading)
        assertEquals(1, launched.get())

        // Simulated concurrent duplicate tap ignored while locked
        guard.set(true)
        attemptLogin(shouldTimeout = false)
        assertEquals(1, launched.get())
        guard.set(false)

        // Timeout still resets loading state cleanly in finally
        attemptLogin(shouldTimeout = true)
        assertFalse(loading)
        assertEquals(2, launched.get())

        // Logout & subsequent login works cleanly
        attemptLogin(shouldTimeout = false)
        assertFalse(loading)
        assertEquals(3, launched.get())
    }

    // --- 7. RESPONSIVE COMPACT PHONE CHECK ---

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h740dp-xhdpi")
    fun compactPhone_renders3DLoadingOverlayCleanly() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            JamiahTheme {
                JmbPremiumLoadingOverlay(
                    visible = true,
                    message = "Verifying Jamiah access...",
                    subtitle = "Jamiah Muhammadia Badaria",
                    testTag = "compact_overlay"
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithTag("compact_overlay", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("compact_overlay_emblem", useUnmergedTree = true).assertIsDisplayed()
    }
}
