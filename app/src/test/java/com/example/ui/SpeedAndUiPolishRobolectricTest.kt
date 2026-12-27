package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.InstituteClass
import com.example.data.model.Student
import com.example.ui.components.LoadingCard
import com.example.ui.components.SubtleSyncProgressBar
import com.example.ui.screens.admin.AdminPerformanceAndAwardHubScreen
import com.example.ui.screens.admin.aiexams.PortalBottomTab
import com.example.ui.screens.admin.aiexams.PortalSegmentedTabStrip
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamiahTheme
import com.example.ui.theme.ThemeController
import com.example.util.ImageUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SpeedAndUiPolishRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun testTheme(content: @Composable () -> Unit) {
        JamiahTheme(
            darkTheme = false,
            themeController = ThemeController(
                themeMode = AppThemeMode.LIGHT,
                isDarkTheme = false,
                onToggleTheme = {}
            ),
            content = content
        )
    }

    @Test
    fun subtleSyncProgressBar_isNonBlockingAndAllowsImmediateClick() {
        var clicks by mutableIntStateOf(0)
        composeRule.setContent {
            testTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    Button(
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("underlying_action_btn")
                    ) {
                        Text("Tap Me")
                    }
                    SubtleSyncProgressBar(
                        visible = true,
                        testTag = "test_sync_bar"
                    )
                }
            }
        }

        composeRule.onNodeWithTag("test_sync_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("underlying_action_btn").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun loadingCard_rendersAnimatedEmblemLoaderAndSupportsQuietDefaultLabel() {
        composeRule.setContent {
            testTheme {
                LoadingCard()
            }
        }

        composeRule.onNodeWithTag("jmb_loading_card").assertIsDisplayed()
        composeRule.onNodeWithTag("jmb_loading_card_emblem").assertIsDisplayed()
        composeRule.onNodeWithText("Synchronizing with Firebase...", substring = true).assertDoesNotExist()
    }

    @Test
    fun portalSegmentedTabStrip_switchesTabsOnSingleTap() {
        var active by androidx.compose.runtime.mutableStateOf(PortalBottomTab.HOME)
        composeRule.setContent {
            testTheme {
                PortalSegmentedTabStrip(
                    activeTab = active,
                    onSelectTab = { active = it }
                )
            }
        }

        composeRule.onNodeWithTag("portal_bottom_tab_date_sheet").performClick()
        assertEquals(PortalBottomTab.DATE_SHEET, active)

        composeRule.onNodeWithTag("portal_bottom_tab_checking").performClick()
        assertEquals(PortalBottomTab.CHECKING, active)
    }

    @Test
    fun awardHub_usesRealDataAndEmptyStateWithoutHardcodedFallback() {
        composeRule.setContent {
            testTheme {
                AdminPerformanceAndAwardHubScreen(
                    classes = emptyList(),
                    students = emptyList(),
                    results = emptyList(),
                    attendance = emptyList(),
                    defaultSession = "2026-2027",
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithText("No Students Found").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_monthly_report").performClick()
        composeRule.onNodeWithText("No Students Found").assertIsDisplayed()
        composeRule.onNodeWithText("محمد عبداللہ", substring = true).assertDoesNotExist()
    }

    @Test
    fun awardHub_displaysRealResultMarksWhenAvailable() {
        val cls = InstituteClass(id = "c1", name = "Class 1", urduName = "درجہ اول")
        val st = Student(id = "s1", name = "Ahmad Raza", rollNumber = "JMB-2001", classId = "c1", className = "Class 1")
        val res = ExamResult(
            id = "r1",
            studentId = "s1",
            studentName = "Ahmad Raza",
            totalMarks = 100.0,
            obtainedMarks = 87.0,
            percentage = 87.0,
            grade = "A+"
        )
        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val att = AttendanceRecord(id = "a1", studentId = "s1", date = todayIso, status = "Present")

        composeRule.setContent {
            testTheme {
                AdminPerformanceAndAwardHubScreen(
                    classes = listOf(cls),
                    students = listOf(st),
                    results = listOf(res),
                    attendance = listOf(att),
                    defaultSession = "2026-2027",
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("award_list_lazy_column")
            .performScrollToNode(hasText("احمد رضا"))
        composeRule.onNodeWithText("احمد رضا").assertIsDisplayed()
        composeRule.onNodeWithText("87/100 (A+)").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_monthly_report").performClick()
        composeRule.onNodeWithText("حاضری: 100%", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("94% (A+)", substring = true).assertIsDisplayed()
    }

    @Test
    fun imageUtils_cachesDecodedBitmapAndInvalidatesCleanly() {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

        ImageUtils.invalidateBitmapCache()
        val first = ImageUtils.decodeBase64Scaled(base64, maxDim = 64)
        val second = ImageUtils.decodeBase64Scaled(base64, maxDim = 64)

        assertNotNull(first)
        assertSame("Cached bitmap should be reused without re-decoding", first, second)

        ImageUtils.invalidateBitmapCache()
        val afterClear = ImageUtils.decodeBase64Scaled(base64, maxDim = 64)
        assertNotNull(afterClear)
        assertTrue(first !== afterClear)
    }

    @Test
    fun heroBannerAndStatMetricCard_renderWaveDesignCleanly() {
        composeRule.setContent {
            testTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.InstituteHeroBanner(
                        title = "Welcome Back, Admin",
                        subtitle = "Jamiah Muhammadia Badaria • Admin Control Center",
                        badgeText = "Result Portal OPEN"
                    )
                    com.example.ui.components.StatMetricCard(
                        title = "Total Students",
                        value = "29",
                        subtitle = "29 active accounts",
                        icon = Icons.Rounded.Groups,
                        subtitleIcon = Icons.Rounded.Groups,
                        accentColor = androidx.compose.ui.graphics.Color(0xFF2563EB)
                    )
                }
            }
        }

        composeRule.onNodeWithText("Result Portal OPEN").assertIsDisplayed()
        composeRule.onNodeWithText("Welcome Back, Admin").assertIsDisplayed()
        composeRule.onNodeWithText("Total Students").assertIsDisplayed()
        composeRule.onNodeWithText("29").assertIsDisplayed()
        composeRule.onNodeWithText("29 active accounts").assertIsDisplayed()
    }
}
