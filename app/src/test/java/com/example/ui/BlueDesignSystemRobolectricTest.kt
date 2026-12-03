package com.example.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.SubjectMark
import com.example.ui.components.AttendanceOverviewChartCard
import com.example.ui.components.CalendarDayState
import com.example.ui.components.MonthlyAttendanceCalendarCard
import com.example.ui.components.SubjectPerformanceCard
import com.example.ui.components.buildMonthlyCalendarGrid
import com.example.ui.screens.admin.AttendanceStatusButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JamiahTheme
import com.example.ui.theme.NeutralGrey
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.ThemeController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class BlueDesignSystemRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun buildMonthlyCalendarGrid_alignsMonToSun_andMapsRealAttendanceRecords() {
        // December 2026 starts on Tuesday (index 1 in Mon..Sun)
        val today = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.DECEMBER, 10)
        }
        val records = listOf(
            AttendanceRecord(id = "1", date = "2026-12-01", month = "2026-12", status = "Present"),
            AttendanceRecord(id = "2", date = "2026-12-02", month = "2026-12", status = "Absent"),
            AttendanceRecord(id = "3", date = "2026-12-03", month = "2026-12", status = "Leave"),
        )

        val cells = buildMonthlyCalendarGrid(
            year = 2026,
            monthZeroBased = Calendar.DECEMBER,
            records = records,
            todayCal = today
        )

        // First slot (Monday Nov 30) is null padding; second slot (Tuesday Dec 1) is day 1
        assertEquals(null, cells[0])
        assertEquals(1, cells[1]?.dayOfMonth)
        assertEquals(CalendarDayState.PRESENT, cells[1]?.state)
        assertEquals(CalendarDayState.ABSENT, cells[2]?.state)
        assertEquals(CalendarDayState.LEAVE, cells[3]?.state)
        // Dec 4 (past relative to Dec 10) with no record -> UNMARKED
        assertEquals(CalendarDayState.UNMARKED, cells[4]?.state)
        // Dec 6 is Sunday -> HOLIDAY
        val dec6 = cells.filterNotNull().first { it.dayOfMonth == 6 }
        assertTrue(dec6.isSunday)
        assertEquals(CalendarDayState.HOLIDAY, dec6.state)
        // Dec 10 is Today
        val dec10 = cells.filterNotNull().first { it.dayOfMonth == 10 }
        assertTrue(dec10.isToday)
    }

    @Test
    fun calendarAndCharts_renderRealData_andEmptyStatesCleanly() {
        val records = listOf(
            AttendanceRecord(id = "a1", date = "2026-12-01", month = "2026-12", status = "Present", className = "Dars-e-Nizami"),
            AttendanceRecord(id = "a2", date = "2026-12-02", month = "2026-12", status = "Absent", className = "Dars-e-Nizami"),
            AttendanceRecord(id = "a3", date = "2026-12-03", month = "2026-12", status = "Leave", className = "Dars-e-Nizami"),
        )
        val result = ExamResult(
            id = "r1",
            examName = "Annual Examination",
            percentage = 92.5,
            subjectMarks = listOf(
                SubjectMark(subjectName = "Quran Majeed", totalMarks = 100.0, obtainedMarks = 95.0),
                SubjectMark(subjectName = "Fiqh", totalMarks = 100.0, obtainedMarks = 90.0),
            )
        )

        composeRule.setContent {
            JamiahTheme(
                darkTheme = true,
                themeController = ThemeController(themeMode = AppThemeMode.DARK, isDarkTheme = true)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                    AttendanceOverviewChartCard(records = records)
                    MonthlyAttendanceCalendarCard(
                        records = records,
                        initialYear = 2026,
                        initialMonthZeroBased = Calendar.DECEMBER
                    )
                    SubjectPerformanceCard(latestResult = result)
                }
            }
        }

        composeRule.onNodeWithText("Attendance Overview").assertIsDisplayed()
        composeRule.onNodeWithText("Monthly Calendar").assertIsDisplayed()
        composeRule.onNodeWithText("December 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Mon").assertIsDisplayed()
        composeRule.onNodeWithText("Sun").assertIsDisplayed()
        composeRule.onNodeWithText("Subjects Performance").assertIsDisplayed()
        composeRule.onNodeWithText("Quran Majeed").assertIsDisplayed()

        // Navigate month back to November 2026
        composeRule.onNodeWithTag("calendar_prev_month").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("November 2026").assertIsDisplayed()
    }

    @Test
    fun attendanceStatusButtons_switchBetweenPresentAbsentAndLeave() {
        var selected by mutableStateOf("Present")

        composeRule.setContent {
            JamiahTheme(darkTheme = false) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    AttendanceStatusButton(
                        label = "Present",
                        icon = Icons.Default.CheckCircle,
                        selected = selected == "Present",
                        selectedColor = SuccessGreen,
                        onClick = { selected = "Present" },
                        modifier = Modifier.weight(1f).testTag("btn_present")
                    )
                    AttendanceStatusButton(
                        label = "Absent",
                        icon = Icons.Default.Cancel,
                        selected = selected == "Absent",
                        selectedColor = DangerRed,
                        onClick = { selected = "Absent" },
                        modifier = Modifier.weight(1f).testTag("btn_absent")
                    )
                    AttendanceStatusButton(
                        label = "Leave",
                        icon = Icons.Default.EventBusy,
                        selected = selected == "Leave",
                        selectedColor = NeutralGrey,
                        onClick = { selected = "Leave" },
                        modifier = Modifier.weight(1f).testTag("btn_leave")
                    )
                }
            }
        }

        composeRule.onNodeWithTag("btn_absent").performClick()
        composeRule.waitForIdle()
        assertEquals("Absent", selected)

        composeRule.onNodeWithTag("btn_leave").performClick()
        composeRule.waitForIdle()
        assertEquals("Leave", selected)
    }
}
