package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import com.example.data.model.AttendanceFilter
import com.example.data.model.AttendanceSummaryStats
import com.example.data.model.ClassAttendanceSummary
import com.example.data.model.DailyAttendancePoint
import com.example.data.model.MonthlyAttendancePoint
import com.example.data.model.StudentAttendanceAnalytics
import com.example.data.model.YearlyAttendancePoint
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentBg
import com.example.ui.theme.StatusHoliday
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusLeaveBg
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentBg
import com.example.ui.theme.StatusUnmarked
import com.example.ui.theme.StatusUnmarkedBg
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceFilterPanel(
    filter: AttendanceFilter,
    onFilterChange: (AttendanceFilter) -> Unit,
    availableYears: List<String>,
    availableMonths: List<String>,
    availableClasses: List<String>? = null,
    modifier: Modifier = Modifier,
) {
    var yearExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }
    var classExpanded by remember { mutableStateOf(false) }
    var showDateRange by remember { mutableStateOf(filter.startDate.isNotBlank() || filter.endDate.isNotBlank()) }

    val hasActiveFilter = filter.academicYear != AttendanceFilter.ALL_YEARS ||
        filter.month != AttendanceFilter.ALL_MONTHS ||
        filter.startDate.isNotBlank() ||
        filter.endDate.isNotBlank() ||
        filter.className != AttendanceFilter.ALL_CLASSES

    SectionCard(
        title = "Analytics Filters",
        modifier = modifier.testTag("attendance_filter_panel"),
        headerAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = showDateRange,
                    onClick = {
                        showDateRange = !showDateRange
                        if (!showDateRange && (filter.startDate.isNotBlank() || filter.endDate.isNotBlank())) {
                            onFilterChange(filter.copy(startDate = "", endDate = ""))
                        }
                    },
                    label = { Text("Date Range") }
                )
                if (hasActiveFilter) {
                    IconButton(
                        onClick = {
                            showDateRange = false
                            onFilterChange(AttendanceFilter())
                        },
                        modifier = Modifier.size(36.dp).testTag("clear_attendance_filters_button")
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Reset filters")
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compact = maxWidth < 420.dp
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    YearDropdownField(
                        selectedYear = filter.academicYear,
                        years = availableYears,
                        expanded = yearExpanded,
                        onExpandedChange = { yearExpanded = it },
                        onSelect = { y ->
                            onFilterChange(filter.copy(academicYear = y, month = AttendanceFilter.ALL_MONTHS))
                            yearExpanded = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    MonthDropdownField(
                        selectedMonth = filter.month,
                        months = availableMonths,
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = it },
                        onSelect = { m ->
                            onFilterChange(filter.copy(month = m))
                            monthExpanded = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    YearDropdownField(
                        selectedYear = filter.academicYear,
                        years = availableYears,
                        expanded = yearExpanded,
                        onExpandedChange = { yearExpanded = it },
                        onSelect = { y ->
                            onFilterChange(filter.copy(academicYear = y, month = AttendanceFilter.ALL_MONTHS))
                            yearExpanded = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MonthDropdownField(
                        selectedMonth = filter.month,
                        months = availableMonths,
                        expanded = monthExpanded,
                        onExpandedChange = { monthExpanded = it },
                        onSelect = { m ->
                            onFilterChange(filter.copy(month = m))
                            monthExpanded = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (availableClasses != null) {
            Spacer(Modifier.height(8.dp))
            ExposedDropdownMenuBox(
                expanded = classExpanded,
                onExpandedChange = { classExpanded = !classExpanded }
            ) {
                OutlinedTextField(
                    value = filter.className,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Class") },
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("analytics_class_filter")
                )
                ExposedDropdownMenu(
                    expanded = classExpanded,
                    onDismissRequest = { classExpanded = false }
                ) {
                    availableClasses.forEach { cls ->
                        DropdownMenuItem(
                            text = { Text(cls) },
                            onClick = {
                                onFilterChange(filter.copy(className = cls))
                                classExpanded = false
                            }
                        )
                    }
                }
            }
        }

        if (showDateRange) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filter.startDate,
                    onValueChange = { onFilterChange(filter.copy(startDate = it)) },
                    label = { Text("Start (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("filter_start_date_input")
                )
                OutlinedTextField(
                    value = filter.endDate,
                    onValueChange = { onFilterChange(filter.copy(endDate = it)) },
                    label = { Text("End (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("filter_end_date_input")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearDropdownField(
    selectedYear: String,
    years: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedYear,
            onValueChange = {},
            readOnly = true,
            label = { Text("Academic Year") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("analytics_year_filter")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            years.forEach { year ->
                DropdownMenuItem(
                    text = { Text(year) },
                    onClick = { onSelect(year) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthDropdownField(
    selectedMonth: String,
    months: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = if (selectedMonth == AttendanceFilter.ALL_MONTHS) {
                AttendanceFilter.ALL_MONTHS
            } else {
                "${AttendanceAnalyticsEngine.shortMonthLabel(selectedMonth)} ($selectedMonth)"
            },
            onValueChange = {},
            readOnly = true,
            label = { Text("Month") },
            shape = RoundedCornerShape(12.dp),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("analytics_month_filter")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            months.forEach { m ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (m == AttendanceFilter.ALL_MONTHS) m
                            else "${AttendanceAnalyticsEngine.shortMonthLabel(m)} ($m)"
                        )
                    },
                    onClick = { onSelect(m) }
                )
            }
        }
    }
}

@Composable
fun AttendanceKpiSummaryGrid(
    stats: AttendanceSummaryStats,
    overallStats: AttendanceSummaryStats? = null,
    monthlyStats: AttendanceSummaryStats? = null,
    yearlyStats: AttendanceSummaryStats? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("attendance_kpi_summary_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMetricCard(
                title = "Working Days",
                value = "${stats.workingDays}",
                subtitle = "${stats.markedDays} marked",
                icon = Icons.Default.CalendarMonth,
                accentColor = PrimaryBlue,
                modifier = Modifier.weight(1f).testTag("kpi_working_days")
            )
            StatMetricCard(
                title = "Attendance %",
                value = if (stats.markedDays > 0) String.format(Locale.US, "%.1f%%", stats.attendancePercentage) else "0.0%",
                subtitle = "${stats.presentCount} / ${stats.markedDays} marked",
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                accentColor = if (stats.markedDays == 0) StatusUnmarked else if (stats.attendancePercentage >= 75.0) StatusPresent else StatusAbsent,
                modifier = Modifier.weight(1f).testTag("kpi_attendance_pct")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMetricCard(
                title = "Present",
                value = "${stats.presentCount}",
                subtitle = "Days",
                icon = Icons.Default.CheckCircle,
                accentColor = StatusPresent,
                modifier = Modifier.weight(1f).testTag("kpi_present_days")
            )
            StatMetricCard(
                title = "Absent",
                value = "${stats.absentCount}",
                subtitle = "Days",
                icon = Icons.Default.Cancel,
                accentColor = StatusAbsent,
                modifier = Modifier.weight(1f).testTag("kpi_absent_days")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatMetricCard(
                title = "Leave",
                value = "${stats.leaveCount}",
                subtitle = "Approved",
                icon = Icons.Default.EventBusy,
                accentColor = StatusLeave,
                modifier = Modifier.weight(1f).testTag("kpi_leave_days")
            )
            StatMetricCard(
                title = "Unmarked",
                value = "${stats.unmarkedDays}",
                subtitle = "Working days open",
                icon = Icons.Default.Schedule,
                accentColor = StatusUnmarked,
                modifier = Modifier.weight(1f).testTag("kpi_unmarked_days")
            )
        }

        if (overallStats != null || monthlyStats != null || yearlyStats != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, BlueSemantic.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    overallStats?.let {
                        SummaryPercentagePill("Overall", it, Modifier.weight(1f))
                    }
                    monthlyStats?.let {
                        SummaryPercentagePill("Monthly", it, Modifier.weight(1f))
                    }
                    yearlyStats?.let {
                        SummaryPercentagePill("Yearly", it, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPercentagePill(
    label: String,
    stats: AttendanceSummaryStats,
    modifier: Modifier = Modifier,
) {
    val pctText = if (stats.markedDays > 0) String.format(Locale.US, "%.1f%%", stats.attendancePercentage) else "0.0%"
    val color = when {
        stats.markedDays == 0 -> StatusUnmarked
        stats.attendancePercentage >= 75.0 -> StatusPresent
        else -> StatusAbsent
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(pctText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(
            "${stats.presentCount}/${stats.markedDays}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyAttendanceBarChartCard(
    monthlyPoints: List<MonthlyAttendancePoint>,
    modifier: Modifier = Modifier,
    title: String = "Monthly Attendance Breakdown",
) {
    SectionCard(
        title = title,
        modifier = modifier.testTag("monthly_bar_chart_card")
    ) {
        if (monthlyPoints.isEmpty()) {
            EmptyStateCard(
                title = "No Monthly Data",
                subtitle = "Monthly Present, Absent, and Leave bars appear automatically as attendance is recorded.",
                icon = Icons.Default.BarChart
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChartLegendDot("Present", StatusPresent)
                ChartLegendDot("Absent", StatusAbsent)
                ChartLegendDot("Leave", StatusLeave)
            }
            Spacer(Modifier.height(12.dp))

            val maxCount = monthlyPoints.maxOf {
                maxOf(it.stats.presentCount, it.stats.absentCount, it.stats.leaveCount)
            }.coerceAtLeast(1)
            val needsScroll = monthlyPoints.size > 6
            val presentColor = StatusPresent
            val absentColor = StatusAbsent
            val leaveColor = StatusLeave

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (needsScroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                monthlyPoints.forEach { pt ->
                    val barColModifier = if (needsScroll) Modifier.width(64.dp) else Modifier.weight(1f)
                    Column(
                        modifier = barColModifier,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.0f%%", pt.stats.attendancePercentage),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (pt.stats.markedDays == 0) StatusUnmarked
                            else if (pt.stats.attendancePercentage >= 75.0) StatusPresent
                            else StatusAbsent
                        )
                        Spacer(Modifier.height(4.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        ) {
                            val baselineY = size.height
                            drawLine(
                                color = Color.Gray.copy(alpha = 0.25f),
                                start = Offset(0f, baselineY),
                                end = Offset(size.width, baselineY),
                                strokeWidth = 1.dp.toPx()
                            )
                            val groupW = size.width
                            val gap = 3.dp.toPx()
                            val singleW = ((groupW - gap * 4f) / 3f).coerceAtLeast(4.dp.toPx())
                            val values = listOf(
                                pt.stats.presentCount to presentColor,
                                pt.stats.absentCount to absentColor,
                                pt.stats.leaveCount to leaveColor
                            )
                            values.forEachIndexed { i, (count, color) ->
                                val barH = if (count <= 0) 0f else ((count.toFloat() / maxCount) * (size.height - 6.dp.toPx())).coerceAtLeast(4.dp.toPx())
                                val x = gap + i * (singleW + gap)
                                if (barH > 0f) {
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(x, size.height - barH),
                                        size = Size(singleW, barH),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = pt.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "P:${pt.stats.presentCount} A:${pt.stats.absentCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyAttendanceTrendCard(
    dailyPoints: List<DailyAttendancePoint>,
    modifier: Modifier = Modifier,
    title: String = "Daily Attendance Pattern",
) {
    val gridColor = BlueSemantic.divider
    val lineColor = PrimaryBlue
    val dotFill = PureWhite
    val presentColor = StatusPresent
    val absentColor = StatusAbsent
    val leaveColor = StatusLeave
    val unmarkedColor = StatusUnmarked

    SectionCard(
        title = title,
        modifier = modifier.testTag("daily_trend_chart_card")
    ) {
        val markedPoints = dailyPoints.filter { it.markedCount > 0 }
        if (dailyPoints.isEmpty() || markedPoints.isEmpty()) {
            EmptyStateCard(
                title = "No Daily Records in Filter",
                subtitle = "Daily trend bars and % progression populate from real saved attendance.",
                icon = Icons.AutoMirrored.Filled.TrendingUp
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChartLegendDot("Present", StatusPresent)
                ChartLegendDot("Absent", StatusAbsent)
                ChartLegendDot("Leave", StatusLeave)
                ChartLegendDot("Unmarked", StatusUnmarked)
            }
            Spacer(Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val leftPad = 6.dp.toPx()
                val rightPad = 6.dp.toPx()
                val topPad = 10.dp.toPx()
                val bottomPad = 12.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + chartH * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(leftPad + chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val count = dailyPoints.size
                val slotW = chartW / count.coerceAtLeast(1)
                val barW = (slotW * 0.55f).coerceIn(3.dp.toPx(), 16.dp.toPx())

                val trendOffsets = mutableListOf<Offset>()
                dailyPoints.forEachIndexed { idx, pt ->
                    val cx = leftPad + idx * slotW + slotW / 2f
                    val totalSlot = (pt.markedCount + pt.unmarkedCount).coerceAtLeast(1)
                    var curTop = topPad + chartH
                    val segments = listOf(
                        pt.presentCount to presentColor,
                        pt.leaveCount to leaveColor,
                        pt.absentCount to absentColor,
                        pt.unmarkedCount to unmarkedColor.copy(alpha = 0.35f)
                    )
                    segments.forEach { (segCount, segColor) ->
                        if (segCount > 0) {
                            val h = (segCount.toFloat() / totalSlot) * chartH
                            drawRect(
                                color = segColor,
                                topLeft = Offset(cx - barW / 2f, curTop - h),
                                size = Size(barW, h)
                            )
                            curTop -= h
                        }
                    }

                    if (pt.markedCount > 0) {
                        val yPct = topPad + chartH * (1f - (pt.percentage.toFloat().coerceIn(0f, 100f) / 100f))
                        trendOffsets.add(Offset(cx, yPct))
                    }
                }

                if (trendOffsets.size >= 2) {
                    val path = Path().apply {
                        moveTo(trendOffsets.first().x, trendOffsets.first().y)
                        for (i in 1 until trendOffsets.size) {
                            lineTo(trendOffsets[i].x, trendOffsets[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                trendOffsets.forEach { pt ->
                    drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
                    drawCircle(color = dotFill, radius = 1.8.dp.toPx(), center = pt)
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val first = dailyPoints.first()
                val mid = dailyPoints[dailyPoints.size / 2]
                val last = dailyPoints.last()
                Text(first.shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (dailyPoints.size >= 3) {
                    Text(mid.shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (dailyPoints.size >= 2) {
                    Text(last.shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun YearlyAttendanceTrendCard(
    yearlyPoints: List<YearlyAttendancePoint>,
    modifier: Modifier = Modifier,
    title: String = "Yearly Attendance Comparison",
) {
    SectionCard(
        title = title,
        modifier = modifier.testTag("yearly_trend_card")
    ) {
        if (yearlyPoints.isEmpty()) {
            EmptyStateCard(
                title = "No Yearly Data",
                subtitle = "Yearly totals will populate automatically as attendance is marked across years.",
                icon = Icons.Default.CalendarMonth
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                yearlyPoints.forEach { yp ->
                    val pct = yp.stats.attendancePercentage.toFloat().coerceIn(0f, 100f)
                    val color = when {
                        yp.stats.markedDays == 0 -> StatusUnmarked
                        pct >= 75f -> StatusPresent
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
                                    text = "Year ${yp.year}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", pct),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = color,
                                trackColor = BlueSemantic.divider
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Working: ${yp.stats.workingDays}  •  P: ${yp.stats.presentCount}  •  A: ${yp.stats.absentCount}  •  L: ${yp.stats.leaveCount}  •  Unmarked: ${yp.stats.unmarkedDays}",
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

@Composable
fun ClassAttendanceComparisonCard(
    classComparisons: List<ClassAttendanceSummary>,
    modifier: Modifier = Modifier,
    title: String = "Class-Wise Attendance Comparison",
) {
    SectionCard(
        title = title,
        modifier = modifier.testTag("class_comparison_chart_card")
    ) {
        if (classComparisons.isEmpty()) {
            EmptyStateCard(
                title = "No Class Breakdown Available",
                subtitle = "Class attendance comparisons appear once students and attendance records exist.",
                icon = Icons.Default.BarChart
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                classComparisons.forEach { cls ->
                    val pct = cls.stats.attendancePercentage.toFloat().coerceIn(0f, 100f)
                    val color = when {
                        cls.stats.markedDays == 0 -> StatusUnmarked
                        pct >= 75f -> StatusPresent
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cls.className,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${cls.studentCount} students • Working slots: ${cls.stats.workingDays}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (cls.stats.markedDays > 0) String.format(Locale.US, "%.1f%%", pct) else "0.0%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = color,
                                trackColor = BlueSemantic.divider
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "P: ${cls.stats.presentCount}  •  A: ${cls.stats.absentCount}  •  L: ${cls.stats.leaveCount}  •  Unmarked: ${cls.stats.unmarkedDays}",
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

@Composable
private fun ChartLegendDot(label: String, color: Color) {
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
 * Shared LazyListScope builder used identically in Student Portal Attendance Tab AND Admin Student Graphs
 * so both portals calculate exact same metrics, filters, KPIs, Daily/Monthly/Yearly charts, Calendar, and History
 * inside ONE continuous page scroll container with zero nested scrolling.
 */
fun LazyListScope.studentAttendanceAnalyticsItems(
    analytics: StudentAttendanceAnalytics,
    filter: AttendanceFilter,
    onFilterChange: (AttendanceFilter) -> Unit,
    historyLimit: Int,
    onShowMoreHistory: () -> Unit,
    titlePrefix: String = "",
    itemHorizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val stu = analytics.student
    val prefix = if (titlePrefix.isNotBlank()) "$titlePrefix — " else ""
    val syncedYearMonth = filter.month.takeIf { it.matches(Regex("""^\d{4}-\d{2}$""")) }
    val syncedY = syncedYearMonth?.substring(0, 4)?.toIntOrNull()
    val syncedM = syncedYearMonth?.substring(5, 7)?.toIntOrNull()?.minus(1)
    val wrapMod = if (itemHorizontalPadding > 0.dp) {
        Modifier.padding(horizontal = itemHorizontalPadding, vertical = 6.dp)
    } else {
        Modifier
    }

    item(key = "stu_filter_${stu.id}") {
        Box(modifier = wrapMod) {
            AttendanceFilterPanel(
                filter = filter,
                onFilterChange = onFilterChange,
                availableYears = analytics.availableYears,
                availableMonths = analytics.availableMonths
            )
        }
    }

    if (analytics.filteredStats.markedDays > 0 && analytics.filteredStats.attendancePercentage < 75.0) {
        item(key = "stu_low_att_banner_${stu.id}") {
            Box(modifier = wrapMod) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusAbsentBg,
                    border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAbsent)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Low Attendance Alert (${String.format(Locale.US, "%.1f%%", analytics.filteredStats.attendancePercentage)}). Minimum target is 75%.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAbsent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    item(key = "stu_kpi_${stu.id}") {
        Box(modifier = wrapMod) {
            AttendanceKpiSummaryGrid(
                stats = analytics.filteredStats,
                overallStats = analytics.overallStats,
                monthlyStats = analytics.selectedMonthStats,
                yearlyStats = analytics.selectedYearStats
            )
        }
    }

    item(key = "stu_overview_donut_${stu.id}") {
        Box(modifier = wrapMod) {
            AttendanceOverviewChartCard(
                records = analytics.filteredRecords,
                title = "${prefix}Attendance Distribution & Trend"
            )
        }
    }

    item(key = "stu_monthly_bars_${stu.id}") {
        Box(modifier = wrapMod) {
            MonthlyAttendanceBarChartCard(
                monthlyPoints = analytics.monthlyPoints,
                title = "${prefix}Monthly Attendance Bar Graph"
            )
        }
    }

    item(key = "stu_daily_trend_${stu.id}") {
        Box(modifier = wrapMod) {
            DailyAttendanceTrendCard(
                dailyPoints = analytics.dailyPoints,
                title = "${prefix}Daily Pattern & % Trend"
            )
        }
    }

    item(key = "stu_yearly_trend_${stu.id}") {
        Box(modifier = wrapMod) {
            YearlyAttendanceTrendCard(
                yearlyPoints = analytics.yearlyPoints,
                title = "${prefix}Yearly Attendance Trend"
            )
        }
    }

    item(key = "stu_calendar_${stu.id}") {
        Box(modifier = wrapMod) {
            MonthlyAttendanceCalendarCard(
                records = analytics.allDeduplicatedRecords,
                title = "${prefix}Monthly Calendar",
                syncedYear = syncedY,
                syncedMonthZeroBased = syncedM,
                admissionDate = stu.admissionDate
            )
        }
    }

    item(key = "stu_history_header_${stu.id}") {
        Box(modifier = wrapMod) {
            Text(
                text = "Attendance History (${analytics.filteredRecords.size} marked records)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    if (analytics.filteredRecords.isEmpty()) {
        item(key = "stu_history_empty_${stu.id}") {
            Box(modifier = wrapMod) {
                EmptyStateCard(
                    title = "No Marked Attendance Records",
                    subtitle = if (analytics.allDeduplicatedRecords.isEmpty()) {
                        "Daily attendance marked by administration will appear here automatically."
                    } else {
                        "No attendance records match the selected year/month/date filters."
                    },
                    icon = Icons.Default.EventAvailable
                )
            }
        }
    } else {
        val visibleHistory = analytics.filteredRecords.take(historyLimit)
        items(visibleHistory, key = { "hist_${it.studentId}_${it.date}_${it.id}" }) { rec ->
            val (bg, fg) = when (rec.status) {
                "Present" -> StatusPresentBg to StatusPresent
                "Absent" -> StatusAbsentBg to StatusAbsent
                else -> StatusLeaveBg to StatusLeave
            }
            Box(modifier = wrapMod) {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.date, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = rec.className + if (rec.remarks.isNotBlank()) " • ${rec.remarks}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = rec.status, containerColor = bg, contentColor = fg)
                    }
                }
            }
        }
        if (analytics.filteredRecords.size > historyLimit) {
            item(key = "stu_history_more_${stu.id}") {
                Box(modifier = wrapMod) {
                    OutlinedButton(
                        onClick = onShowMoreHistory,
                        modifier = Modifier.fillMaxWidth().testTag("show_more_history_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Load More Records (${analytics.filteredRecords.size - historyLimit} remaining)")
                    }
                }
            }
        }
    }
}
