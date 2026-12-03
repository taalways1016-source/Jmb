package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceAnalyticsEngine
import com.example.data.model.AttendanceRecord
import com.example.data.model.ExamResult
import com.example.data.model.FeeRecord
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusHoliday
import com.example.ui.theme.StatusHolidayBg
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusUnmarked
import com.example.ui.theme.StatusUnmarkedBg
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

enum class CalendarDayState(val label: String) {
    PRESENT("Present"),
    ABSENT("Absent"),
    LEAVE("Leave"),
    HOLIDAY("Holiday"),
    UNMARKED("Unmarked"),
    FUTURE("Upcoming"),
}

data class CalendarDayCell(
    val dayOfMonth: Int,
    val dateString: String,
    val isSunday: Boolean,
    val isToday: Boolean,
    val state: CalendarDayState,
    val recordSummary: String,
)

/**
 * Builds a Monday-through-Sunday month calendar grid from REAL [AttendanceRecord] entries.
 * Never fabricates mock attendance statuses: days with no record become HOLIDAY on Sundays
 * or UNMARKED / FUTURE on weekdays.
 */
fun buildMonthlyCalendarGrid(
    year: Int,
    monthZeroBased: Int,
    records: List<AttendanceRecord>,
    todayCal: Calendar = Calendar.getInstance(),
    admissionDate: String = "",
): List<CalendarDayCell?> {
    val cal = Calendar.getInstance().apply {
        clear()
        set(year, monthZeroBased, 1)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Monday = 0 ... Sunday = 6
    val firstDayOfWeekMonFirst = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }

    val monthKey = String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
    val dedupedMonthRecords = AttendanceAnalyticsEngine.deduplicateRecords(
        records.filter { it.date.startsWith(monthKey) }
    )
    val byDate = dedupedMonthRecords.groupBy { it.date }
    val todayKey = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        todayCal.get(Calendar.YEAR),
        todayCal.get(Calendar.MONTH) + 1,
        todayCal.get(Calendar.DAY_OF_MONTH)
    )
    val validAdmission = admissionDate.trim().takeIf { AttendanceAnalyticsEngine.isValidIsoDate(it) }

    val cells = mutableListOf<CalendarDayCell?>()
    repeat(firstDayOfWeekMonFirst) { cells.add(null) }

    for (day in 1..daysInMonth) {
        val dateStr = String.format(Locale.US, "%s-%02d", monthKey, day)
        val dayCal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day)
        }
        val isSunday = dayCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        val isToday = dateStr == todayKey
        val dayRecords = byDate[dateStr].orEmpty()

        val state: CalendarDayState
        val summary: String
        if (dayRecords.isNotEmpty()) {
            val present = dayRecords.count { it.status == "Present" }
            val absent = dayRecords.count { it.status == "Absent" }
            val leave = dayRecords.count { it.status == "Leave" }
            state = when {
                dayRecords.size == 1 -> when (dayRecords.first().status) {
                    "Present" -> CalendarDayState.PRESENT
                    "Absent" -> CalendarDayState.ABSENT
                    "Leave" -> CalendarDayState.LEAVE
                    else -> CalendarDayState.UNMARKED
                }
                present >= absent && present >= leave -> CalendarDayState.PRESENT
                absent >= present && absent >= leave -> CalendarDayState.ABSENT
                else -> CalendarDayState.LEAVE
            }
            summary = if (dayRecords.size == 1) {
                val rec = dayRecords.first()
                "${rec.status}${if (rec.className.isNotBlank()) " • ${rec.className}" else ""}"
            } else {
                "P: $present  •  A: $absent  •  L: $leave"
            }
        } else if (isSunday) {
            state = CalendarDayState.HOLIDAY
            summary = "Sunday • Weekly Holiday"
        } else if (validAdmission != null && dateStr < validAdmission) {
            state = CalendarDayState.FUTURE
            summary = "Before Admission ($validAdmission)"
        } else if (dateStr > todayKey) {
            state = CalendarDayState.FUTURE
            summary = "Upcoming Day"
        } else {
            state = CalendarDayState.UNMARKED
            summary = "Attendance Unmarked"
        }

        cells.add(
            CalendarDayCell(
                dayOfMonth = day,
                dateString = dateStr,
                isSunday = isSunday,
                isToday = isToday,
                state = state,
                recordSummary = summary
            )
        )
    }

    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyAttendanceCalendarCard(
    records: List<AttendanceRecord>,
    modifier: Modifier = Modifier,
    title: String = "Monthly Calendar",
    initialYear: Int = remember { Calendar.getInstance().get(Calendar.YEAR) },
    initialMonthZeroBased: Int = remember { Calendar.getInstance().get(Calendar.MONTH) },
    syncedYear: Int? = null,
    syncedMonthZeroBased: Int? = null,
    admissionDate: String = "",
) {
    var displayYear by remember { mutableIntStateOf(syncedYear ?: initialYear) }
    var displayMonth by remember { mutableIntStateOf(syncedMonthZeroBased ?: initialMonthZeroBased) }
    LaunchedEffect(syncedYear, syncedMonthZeroBased) {
        if (syncedYear != null && syncedMonthZeroBased != null && syncedMonthZeroBased in 0..11) {
            displayYear = syncedYear
            displayMonth = syncedMonthZeroBased
        }
    }
    var showMonthPicker by remember { mutableStateOf(false) }
    var selectedCell by remember { mutableStateOf<CalendarDayCell?>(null) }

    val monthNames = remember { DateFormatSymbols(Locale.US).months.take(12) }
    val monthLabel = "${monthNames[displayMonth]} $displayYear"
    val cells = remember(displayYear, displayMonth, records, admissionDate) {
        buildMonthlyCalendarGrid(
            year = displayYear,
            monthZeroBased = displayMonth,
            records = records,
            admissionDate = admissionDate
        )
    }

    SectionCard(
        title = title,
        modifier = modifier.testTag("monthly_attendance_calendar"),
        headerAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (displayMonth == 0) {
                            displayMonth = 11
                            displayYear -= 1
                        } else {
                            displayMonth -= 1
                        }
                        selectedCell = null
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = {
                        if (displayMonth == 11) {
                            displayMonth = 0
                            displayYear += 1
                        } else {
                            displayMonth += 1
                        }
                        selectedCell = null
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showMonthPicker = true }
                    .testTag("calendar_month_selector")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            DropdownMenu(
                expanded = showMonthPicker,
                onDismissRequest = { showMonthPicker = false }
            ) {
                monthNames.forEachIndexed { idx, name ->
                    DropdownMenuItem(
                        text = { Text("$name $displayYear") },
                        onClick = {
                            displayMonth = idx
                            selectedCell = null
                            showMonthPicker = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Mandatory Monday through Sunday Columns
        val dayHeaders = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (idx == 6) StatusHoliday else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Calendar Grid Rows
        val weeks = cells.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    week.forEach { cell ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cell != null) {
                                val (bg, fg) = when (cell.state) {
                                    CalendarDayState.PRESENT -> StatusPresent to PureWhite
                                    CalendarDayState.ABSENT -> StatusAbsent to PureWhite
                                    CalendarDayState.LEAVE -> StatusLeave to PureWhite
                                    CalendarDayState.HOLIDAY -> StatusHolidayBg to StatusHoliday
                                    CalendarDayState.UNMARKED -> StatusUnmarkedBg to StatusUnmarked
                                    CalendarDayState.FUTURE -> Color.Transparent to MaterialTheme.colorScheme.onSurface
                                }
                                val isSelected = selectedCell?.dateString == cell.dateString
                                val borderModifier = when {
                                    isSelected -> Modifier.border(2.dp, RoyalBlue, CircleShape)
                                    cell.isToday -> Modifier.border(1.75.dp, PrimaryBlue, CircleShape)
                                    else -> Modifier
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(bg)
                                        .then(borderModifier)
                                        .clickable { selectedCell = cell }
                                        .testTag("calendar_day_${cell.dateString}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cell.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (cell.state == CalendarDayState.PRESENT ||
                                            cell.state == CalendarDayState.ABSENT ||
                                            cell.state == CalendarDayState.LEAVE ||
                                            cell.isToday
                                        ) FontWeight.Bold else FontWeight.Medium,
                                        color = fg
                                    )
                                }
                            } else {
                                Spacer(Modifier.size(34.dp))
                            }
                        }
                    }
                }
            }
        }

        selectedCell?.let { cell ->
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, BlueSemantic.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cell.dateString,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = cell.recordSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Color Legend (Responsive FlowRow prevents crowding on small phones)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalendarLegendDot("Present", StatusPresent)
            CalendarLegendDot("Absent", StatusAbsent)
            CalendarLegendDot("Leave", StatusLeave)
            CalendarLegendDot("Unmarked", StatusUnmarked)
            CalendarLegendDot("Holiday", StatusHoliday)
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Real-data Attendance Overview card combining a Donut breakdown chart (Present / Absent / Leave)
 * and a Monthly Trend Line Chart computed directly from [records].
 */
@Composable
fun AttendanceOverviewChartCard(
    records: List<AttendanceRecord>,
    modifier: Modifier = Modifier,
    title: String = "Attendance Overview",
    onViewDetails: (() -> Unit)? = null,
) {
    val deduped = remember(records) { AttendanceAnalyticsEngine.deduplicateRecords(records) }
    val presentCount = deduped.count { it.status == "Present" }
    val absentCount = deduped.count { it.status == "Absent" }
    val leaveCount = deduped.count { it.status == "Leave" }
    val total = presentCount + absentCount + leaveCount

    val presentPct = if (total > 0) (presentCount * 100f) / total else 0f
    val absentPct = if (total > 0) (absentCount * 100f) / total else 0f
    val leavePct = if (total > 0) (leaveCount * 100f) / total else 0f

    // Group real deduplicated records by YYYY-MM sorted ascending (up to last 6 recorded months)
    val monthlySeries = remember(deduped) {
        deduped.groupBy { it.month.ifBlank { it.date.take(7) } }
            .filterKeys { it.isNotBlank() }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(6)
            .map { (ym, list) ->
                val p = list.count { it.status == "Present" }
                val marked = list.count { it.status == "Present" || it.status == "Absent" || it.status == "Leave" }
                val pct = if (marked > 0) (p * 100f) / marked else 0f
                val monthLabel = shortMonthLabel(ym)
                monthLabel to pct
            }
    }

    SectionCard(
        title = title,
        modifier = modifier.testTag("attendance_overview_chart"),
        headerAction = onViewDetails?.let { action ->
            {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = action)
                ) {
                    Text(
                        text = "View Details →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    ) {
        if (total == 0) {
            EmptyStateCard(
                title = "No Attendance Recorded Yet",
                subtitle = "Once attendance is marked, your Present, Absent, and Leave analytics chart will appear here.",
                icon = Icons.AutoMirrored.Filled.TrendingUp
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 500.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DonutBreakdownBlock(
                            presentPct = presentPct,
                            absentPct = absentPct,
                            leavePct = leavePct,
                            modifier = Modifier.weight(1f)
                        )
                        MonthlyTrendLineChart(
                            points = monthlySeries,
                            modifier = Modifier.weight(1.25f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        DonutBreakdownBlock(
                            presentPct = presentPct,
                            absentPct = absentPct,
                            leavePct = leavePct,
                            modifier = Modifier.fillMaxWidth()
                        )
                        MonthlyTrendLineChart(
                            points = monthlySeries,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutBreakdownBlock(
    presentPct: Float,
    absentPct: Float,
    leavePct: Float,
    modifier: Modifier = Modifier,
) {
    val presentColor = StatusPresent
    val absentColor = StatusAbsent
    val leaveColor = StatusLeave
    val trackColor = BlueSemantic.divider

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(106.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    var startAngle = -90f
                    val segments = listOf(
                        presentPct to presentColor,
                        absentPct to absentColor,
                        leavePct to leaveColor
                    )
                    segments.forEach { (pct, color) ->
                        if (pct > 0f) {
                            val sweep = (pct / 100f) * 360f
                            drawArc(
                                color = color,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%.1f%%", presentPct),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Present",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when {
                        presentPct >= 90f -> "Excellent"
                        presentPct >= 75f -> "Good Standing"
                        else -> "Needs Attention"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DonutStatRow("Present", presentPct, presentColor)
            DonutStatRow("Absent", absentPct, absentColor)
            DonutStatRow("Leave", leavePct, leaveColor)
        }
    }
}

@Composable
private fun DonutStatRow(label: String, pct: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = String.format(Locale.US, "%.1f%%", pct),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MonthlyTrendLineChart(
    points: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
) {
    val gridColor = BlueSemantic.divider
    val lineColor = PrimaryBlue
    val dotFill = PureWhite

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, BlueSemantic.border)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly Attendance Trend",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                points.lastOrNull()?.let { (_, latestPct) ->
                    StatusPill(
                        text = String.format(Locale.US, "%.1f%%", latestPct),
                        containerColor = RoyalBlue,
                        contentColor = PureWhite
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                val leftPad = 8.dp.toPx()
                val rightPad = 12.dp.toPx()
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Horizontal grid lines at 0%, 50%, 100%
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = topPad + chartH * (1f - fraction)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (points.isNotEmpty()) {
                    val coords = points.mapIndexed { index, (_, pct) ->
                        val x = if (points.size == 1) {
                            leftPad + chartW / 2f
                        } else {
                            leftPad + (index.toFloat() / (points.size - 1)) * chartW
                        }
                        val clamped = pct.coerceIn(0f, 100f) / 100f
                        val y = topPad + chartH * (1f - clamped)
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(coords.first().x, topPad + chartH)
                            coords.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(coords.last().x, topPad + chartH)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    BrightBlue.copy(alpha = 0.28f),
                                    BrightBlue.copy(alpha = 0.02f)
                                ),
                                startY = topPad,
                                endY = topPad + chartH
                            )
                        )

                        val strokePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }
                        drawPath(
                            path = strokePath,
                            color = lineColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    coords.forEach { pt ->
                        drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = dotFill, radius = 2.5.dp.toPx(), center = pt)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEach { (label, _) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun shortMonthLabel(yyyyMm: String): String {
    val parts = yyyyMm.split("-")
    val monthIdx = parts.getOrNull(1)?.toIntOrNull()?.minus(1) ?: return yyyyMm
    val names = DateFormatSymbols(Locale.US).shortMonths
    return if (monthIdx in 0..11) names[monthIdx] else yyyyMm
}

/**
 * Subject-wise academic performance progress cards computed directly from a student's real [ExamResult].
 */
@Composable
fun SubjectPerformanceCard(
    latestResult: ExamResult?,
    onViewReport: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = "Subjects Performance",
        modifier = modifier.testTag("subject_performance_card"),
        headerAction = onViewReport?.let { action ->
            {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = action)
                ) {
                    Text(
                        text = "View Report →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    ) {
        if (latestResult == null || latestResult.subjectMarks.isEmpty()) {
            EmptyStateCard(
                title = "No Subject Marks Published",
                subtitle = "Subject-wise percentages and bars will populate automatically once exam results are published.",
                icon = Icons.Default.MenuBook
            )
        } else {
            Text(
                text = "${latestResult.examName} • Overall ${String.format(Locale.US, "%.1f%%", latestResult.percentage)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                latestResult.subjectMarks.forEach { sub ->
                    val pct = if (sub.totalMarks > 0) ((sub.obtainedMarks / sub.totalMarks) * 100.0).toFloat() else 0f
                    val progress = (pct / 100f).coerceIn(0f, 1f)
                    val barColor = when {
                        pct >= 75f -> StatusPresent
                        pct >= 50f -> PrimaryBlue
                        else -> StatusAbsent
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, BlueSemantic.border)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sub.subjectName.ifBlank { sub.urduName },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.0f%%", pct),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = barColor,
                                trackColor = BlueSemantic.divider
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Marks: ${formatAmount(sub.obtainedMarks)} / ${formatAmount(sub.totalMarks)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real Fee Collection summary bar chart computed strictly from actual [FeeRecord] data.
 */
@Composable
fun FeeCollectionOverviewCard(
    fees: List<FeeRecord>,
    modifier: Modifier = Modifier,
    onOpenFees: (() -> Unit)? = null,
) {
    val totalBilled = fees.sumOf { it.totalAmount }
    val totalCollected = fees.sumOf { it.paidAmount }
    val totalPending = fees.sumOf { it.pendingAmount }
    val collectionPct = if (totalBilled > 0) ((totalCollected / totalBilled) * 100.0).toFloat().coerceIn(0f, 100f) else 0f

    SectionCard(
        title = "Fee Collection Overview",
        modifier = modifier,
        headerAction = onOpenFees?.let { action ->
            {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = action)
                ) {
                    Text(
                        text = "Manage Fees →",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    ) {
        if (fees.isEmpty()) {
            Text(
                text = "No fee vouchers issued yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Collected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatAmount(totalCollected), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = StatusPresent)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Collection Rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(String.format(Locale.US, "%.1f%%", collectionPct), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatAmount(totalPending),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (totalPending > 0) StatusAbsent else StatusPresent
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { collectionPct / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = PrimaryBlue,
                trackColor = BlueSemantic.divider
            )
        }
    }
}
