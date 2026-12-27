package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.UrduNastaliqFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object JmbDateHelpers {
    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun yesterdayIso(): String = shiftIsoDate(todayIso(), -1)

    fun shiftIsoDate(isoDate: String, daysDelta: Int): String {
        val cal = parseIsoToCalendar(isoDate)
        cal.add(Calendar.DAY_OF_MONTH, daysDelta)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun formatFriendlyDate(isoDate: String): String {
        val cal = parseIsoToCalendar(isoDate)
        return SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US).format(cal.time)
    }

    fun parseIsoToCalendar(isoDate: String): Calendar {
        val cal = Calendar.getInstance()
        val parts = isoDate.trim().split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                cal.set(y, m - 1, d)
            }
        }
        return cal
    }
}

/**
 * Reusable prominent Date Section Card for Homework, Attendance, Award List,
 * Reward List, and other date-scoped portals.
 */
@Composable
fun JmbDateSectionCard(
    selectedDateIso: String,
    onDateSelected: (String) -> Unit,
    titleEn: String = "Select Date",
    titleUrdu: String = "تاریخ منتخب کریں",
    subtitle: String? = null,
    testTagPrefix: String = "jmb_date_section",
    showQuickChips: Boolean = true,
    showDaySteppers: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val today = remember { JmbDateHelpers.todayIso() }
    val yesterday = remember { JmbDateHelpers.yesterdayIso() }
    val friendlyLabel = remember(selectedDateIso) { JmbDateHelpers.formatFriendlyDate(selectedDateIso) }

    fun openCalendarPicker() {
        val cal = JmbDateHelpers.parseIsoToCalendar(selectedDateIso)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onDateSelected(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth().testTag(testTagPrefix)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PaleBlue,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "$titleEn • $titleUrdu",
                            fontFamily = UrduNastaliqFamily,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = ::openCalendarPicker,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.6f)),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_pick_btn")
                ) {
                    Icon(Icons.Rounded.Today, contentDescription = "Pick date", modifier = Modifier.size(16.dp), tint = PrimaryBlue)
                    Spacer(Modifier.width(4.dp))
                    Text("Pick", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                }
            }

            // Active date display strip with optional Prev / Next day steppers
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PaleBlue.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (showDaySteppers) {
                        IconButton(
                            onClick = { onDateSelected(JmbDateHelpers.shiftIsoDate(selectedDateIso, -1)) },
                            modifier = Modifier.testTag("${testTagPrefix}_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = DeepNavyBlue
                            )
                        }
                    } else {
                        Spacer(Modifier.width(10.dp))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = friendlyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavyBlue,
                            modifier = Modifier.testTag("${testTagPrefix}_friendly_label")
                        )
                        Text(
                            text = selectedDateIso,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("${testTagPrefix}_iso_label")
                        )
                    }

                    if (showDaySteppers) {
                        IconButton(
                            onClick = { onDateSelected(JmbDateHelpers.shiftIsoDate(selectedDateIso, +1)) },
                            modifier = Modifier.testTag("${testTagPrefix}_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next day",
                                tint = DeepNavyBlue
                            )
                        }
                    } else {
                        Spacer(Modifier.width(10.dp))
                    }
                }
            }

            if (showQuickChips) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDateIso == today,
                        onClick = { onDateSelected(today) },
                        label = { Text("Today • آج", fontFamily = UrduNastaliqFamily, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_today_chip")
                    )
                    FilterChip(
                        selected = selectedDateIso == yesterday,
                        onClick = { onDateSelected(yesterday) },
                        label = { Text("Yesterday • کل", fontFamily = UrduNastaliqFamily, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_yesterday_chip")
                    )
                }
            }
        }
    }
}

/**
 * Clean Date Section Header banner used inside history/report lists grouped by date.
 */
@Composable
fun JmbDateGroupHeader(
    dateIso: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PaleBlue,
        border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaleBlue)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = DeepNavyBlue, modifier = Modifier.size(16.dp))
                Text(
                    text = "${JmbDateHelpers.formatFriendlyDate(dateIso)} ($dateIso)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepNavyBlue
                )
            }
            Surface(shape = RoundedCornerShape(6.dp), color = RoyalBlue) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}
