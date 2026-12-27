package com.example.ui.screens.admin.aiexams

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ExamLanguage
import com.example.ui.theme.UrduNastaliqFamily

/**
 * Module-scoped palette matching the official gold/black/white crest and navy/royal-blue
 * Examination Portal reference design without altering the app-wide Theme.kt.
 */
object ExamPortalColors {
    val DeepNavy = Color(0xFF0C2B5B)
    val RoyalBlue = Color(0xFF1A52A8)
    val PrimaryBlue = Color(0xFF1E64D8)
    val BrightSky = Color(0xFF3B82F6)
    val PaleBlue = Color(0xFFEAF2FF)
    val SoftBlueBorder = Color(0xFFC5DAF8)
    val GoldAccent = Color(0xFFC89B2B)
    val GoldSoft = Color(0xFFFAF3DC)
    val PureWhite = Color(0xFFFFFFFF)
    val CanvasWhite = Color(0xFFF7FAFF)
    val TextDark = Color(0xFF142442)
    val TextMuted = Color(0xFF5A6A82)
    val SuccessGreen = Color(0xFF16A34A)
    val SuccessSoft = Color(0xFFDCFCE7)
    val WarningAmber = Color(0xFFD97706)
    val WarningSoft = Color(0xFFFEF3C7)
    val DangerRed = Color(0xFFDC2626)
    val DangerSoft = Color(0xFFFEE2E2)
}

enum class PortalBottomTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    GENERATOR("Generator", Icons.Rounded.Description),
    DATE_SHEET("Date Sheet", Icons.Rounded.CalendarMonth),
    SCANNER("Scanner", Icons.Rounded.DocumentScanner),
    CHECKING("Checking", Icons.Rounded.VerifiedUser),
    RESULTS("Results", Icons.Rounded.BarChart);
}

@Composable
fun PortalInstitutionTopHeader(
    selectedLanguage: ExamLanguage? = null,
    onSelectLanguage: ((ExamLanguage) -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    backTestTag: String = "portal_header_back_btn",
    title: String = "",
) {
    // Only render when there is a back action, title, or language toggle — never duplicate the
    // main AdminShellScreen institution logo & branding banner.
    if (onBackClick == null && selectedLanguage == null && title.isBlank()) return

    Surface(
        color = ExamPortalColors.PureWhite,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(backTestTag)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ExamPortalColors.DeepNavy
                    )
                }
            }

            if (title.isNotBlank()) {
                Text(
                    text = title,
                    color = ExamPortalColors.DeepNavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            if (selectedLanguage != null && onSelectLanguage != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ExamPortalColors.PaleBlue)
                        .border(1.dp, ExamPortalColors.SoftBlueBorder, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ExamLanguage.entries.forEach { lang ->
                        val active = selectedLanguage == lang
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) ExamPortalColors.DeepNavy else Color.Transparent,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectLanguage(lang) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 9.dp)
                            ) {
                                Text(
                                    text = if (lang == ExamLanguage.ENGLISH) "EN" else "اردو",
                                    color = if (active) ExamPortalColors.PureWhite else ExamPortalColors.DeepNavy,
                                    fontFamily = if (lang == ExamLanguage.URDU) UrduNastaliqFamily else null,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (lang == ExamLanguage.URDU) 12.sp else 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PortalCurvedHeroBanner(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ExamPortalColors.DeepNavy,
                        ExamPortalColors.RoyalBlue,
                        ExamPortalColors.PrimaryBlue
                    )
                )
            )
    ) {
        // Subtle architectural mosque silhouette & gold ornamental crescent accent
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Gold hairline top curve
            drawLine(
                color = ExamPortalColors.GoldAccent.copy(alpha = 0.65f),
                start = Offset(0f, 3f),
                end = Offset(w, 3f),
                strokeWidth = 2.2.dp.toPx()
            )

            // Decorative subtle minaret + dome silhouette on right
            val silColor = Color.White.copy(alpha = 0.08f)
            drawCircle(color = silColor, radius = 44f, center = Offset(w * 0.86f, h * 0.88f))
            drawRect(color = silColor, topLeft = Offset(w * 0.92f, h * 0.16f), size = Size(14f, h * 0.84f))
            drawRect(color = silColor, topLeft = Offset(w * 0.06f, h * 0.25f), size = Size(12f, h * 0.75f))

            // Gold star & wave bottom divider
            val wave = Path().apply {
                moveTo(0f, h - 10f)
                quadraticBezierTo(w * 0.5f, h + 4f, w, h - 10f)
            }
            drawPath(
                path = wave,
                color = ExamPortalColors.GoldAccent.copy(alpha = 0.55f),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ExamPortalColors.GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = ExamPortalColors.PureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(
                horizontalAlignment = if (leadingIcon != null) Alignment.Start else Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    color = ExamPortalColors.PureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = if (leadingIcon != null) TextAlign.Start else TextAlign.Center
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = Color(0xFFDBEAFE),
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    textAlign = if (leadingIcon != null) TextAlign.Start else TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun CircularConfidenceGauge(
    percent: Int,
    label: String,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(78.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 7.dp.toPx()
            val pad = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            drawArc(
                color = ExamPortalColors.PaleBlue,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeW)
            )
            val sweep = (percent.coerceIn(0, 100) / 100f) * 360f
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (percent > 0) "$percent%" else "--",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = ExamPortalColors.TextDark
            )
            Text(
                text = label,
                fontSize = 9.5.sp,
                color = ExamPortalColors.TextMuted,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Compact top segmented tab bar inside the Examination Portal so the app maintains ONE single
 * global bottom navigation bar (in AdminShellScreen) without double bottom bars.
 */
@Composable
fun PortalSegmentedTabStrip(
    activeTab: PortalBottomTab,
    onSelectTab: (PortalBottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ExamPortalColors.PureWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(0.75.dp, ExamPortalColors.SoftBlueBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PortalBottomTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) ExamPortalColors.DeepNavy else ExamPortalColors.PaleBlue.copy(alpha = 0.7f),
                    border = BorderStroke(
                        width = if (selected) 0.dp else 0.75.dp,
                        color = if (selected) Color.Transparent else ExamPortalColors.SoftBlueBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("portal_bottom_tab_${tab.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) ExamPortalColors.PureWhite else ExamPortalColors.RoyalBlue,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 8.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) ExamPortalColors.PureWhite else ExamPortalColors.DeepNavy,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
