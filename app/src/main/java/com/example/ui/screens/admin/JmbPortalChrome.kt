package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.OfficialInstituteLogo
import com.example.ui.components.SubtleSyncProgressBar
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.theme.DarkBlueCard
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkMainText
import com.example.ui.theme.DarkMutedText
import com.example.ui.theme.DarkNavyBackground
import com.example.ui.theme.DarkSurfaceContainerHigh
import com.example.ui.theme.DarkSurfaceContainerLow
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.PureWhite
import com.example.util.UrduDateSheetFontProvider

@Immutable
data class JmbNavEntry(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit,
)

@Immutable
data class MonthlyTrendPoint(
    val label: String,
    val attendancePercent: Double?,
    val homeworkPercent: Double?,
)

object JmbPortalPalette {
    val DeepNavyTop = Color(0xFF08245E)
    val RoyalNavyMid = Color(0xFF0F3682)
    val RoyalNavyBright = Color(0xFF15459E)
    val TopBarNavy = Color(0xFF0F3178)
    val SidebarNavy = Color(0xFF092256)
    val WarmGold = Color(0xFFF3CE68)
    val RichGold = Color(0xFFD4AF37)
    val SoftGoldText = Color(0xFFF7DC88)
    val CanvasLight = Color(0xFFEEF3FA)
    val CardBorderLight = Color(0xFFD6E2F0)
    val TableHeaderLight = Color(0xFFF0F4FA)
    val KpiSurfaceLight = Color(0xFFF7FAFF)
    val NavyButtonBg = Color(0xFF0F3178)
    val ChartBlue = Color(0xFF1D4ED8)
    val ChartGreen = Color(0xFF16A34A)
    val PendingBg = Color(0xFFFEF3C7)
    val PendingFg = Color(0xFFB45309)
    val SubmittedBg = Color(0xFFDCFCE7)
    val SubmittedFg = Color(0xFF15803D)
    val CheckedBg = Color(0xFFDBEAFE)
    val CheckedFg = Color(0xFF1D4ED8)
    val DangerBg = Color(0xFFFEE2E2)
    val DangerFg = Color(0xFFB91C1C)

    @Composable
    fun canvasBackground(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkNavyBackground else CanvasLight

    @Composable
    fun cardSurface(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkBlueCard else PureWhite

    @Composable
    fun subCardSurface(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkSurfaceContainerLow else KpiSurfaceLight

    @Composable
    fun tableHeaderSurface(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkSurfaceContainerHigh else TableHeaderLight

    @Composable
    fun cardBorder(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkBorder else CardBorderLight

    @Composable
    fun headingColor(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkMainText else Color(0xFF0A2458)

    @Composable
    fun mutedTextColor(): Color =
        if (LocalThemeController.current.isDarkTheme) DarkMutedText else Color(0xFF546883)
}

@Composable
fun JmbPortalShell(
    portalTitle: String,
    instituteName: String = "Jamiah Muhammadia Badaria (JMB)",
    instituteUrduName: String = "جامعہ محمدیہ بدریہ",
    tagline: String = "Knowledge • Discipline • Excellence",
    adminLabel: String = "Admin",
    navItems: List<JmbNavEntry>,
    selectedNavId: String,
    isBusy: Boolean = false,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    screenTestTag: String,
    headerExtras: @Composable () -> Unit = {},
    content: @Composable (isWideLayout: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val urduFontFamily = remember(context) { UrduDateSheetFontProvider.getUrduComposeFontFamily(context) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(JmbPortalPalette.canvasBackground())
            .testTag(screenTestTag)
    ) {
        val isWide = maxWidth >= 640.dp
        val isCompactPhone = maxWidth < 400.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Official JMB Architectural Navy & Gold Wave Hero Header
            JmbPortalHeroHeader(
                instituteName = instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                instituteUrduName = instituteUrduName,
                tagline = tagline,
                urduFontFamily = urduFontFamily,
                compact = !isWide
            )

            // 2. Navy Portal Sub-Bar
            Surface(
                color = JmbPortalPalette.TopBarNavy,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isWide) {
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("${screenTestTag}_menu_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Portal menu",
                                    tint = PureWhite
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                navItems.forEach { item ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = item.label,
                                                fontWeight = if (item.id == selectedNavId) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                tint = if (item.id == selectedNavId) JmbPortalPalette.TopBarNavy else Color.Unspecified
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            item.onClick()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("${screenTestTag}_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }

                    Text(
                        text = portalTitle,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isWide) 18.sp else 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )

                    if (onRefresh != null) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("${screenTestTag}_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh portal",
                                tint = JmbPortalPalette.SoftGoldText
                            )
                        }
                    }

                    ThemeToggleIconButton(
                        testTag = "${screenTestTag}_theme_toggle",
                        tintOverride = JmbPortalPalette.SoftGoldText
                    )

                    if (!isCompactPhone) {
                        Surface(
                            color = PureWhite.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.25f)),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = adminLabel,
                                    color = PureWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Optional sub-header controls (compact horizontal nav + mode tabs)
            if (!isWide) {
                JmbCompactNavStrip(
                    navItems = navItems,
                    selectedNavId = selectedNavId
                )
            }
            headerExtras()

            SubtleSyncProgressBar(visible = isBusy)

            // 3. Body: Wide Sidebar + Main Area, or Compact Full-Width Main Area
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isWide) {
                    JmbPortalSidebar(
                        navItems = navItems,
                        selectedNavId = selectedNavId,
                        modifier = Modifier
                            .width(204.dp)
                            .fillMaxHeight()
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    content(isWide)
                    var overlayTimedOut by androidx.compose.runtime.remember(isBusy) { androidx.compose.runtime.mutableStateOf(false) }
                    androidx.compose.runtime.LaunchedEffect(isBusy) {
                        if (isBusy) {
                            kotlinx.coroutines.delay(20_000L)
                            overlayTimedOut = true
                        } else {
                            overlayTimedOut = false
                        }
                    }
                    com.example.ui.components.JmbPremiumLoadingOverlay(
                        visible = isBusy && !overlayTimedOut,
                        message = if (com.example.auth.AuthErrorFormatter.isUrduLocale()) "براہِ کرم انتظار کریں..." else "Processing request...",
                        subtitle = instituteName.ifBlank { "Jamiah Muhammadia Badaria" },
                        testTag = "${screenTestTag}_loading_overlay"
                    )
                }
            }

            // 4. Institutional Gold-Bordered Navy Footer
            Surface(
                color = JmbPortalPalette.SidebarNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.5.dp, color = JmbPortalPalette.RichGold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = instituteName.ifBlank { "Jamiah Muhammadia Badaria (JMB)" },
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "  |  ",
                            color = JmbPortalPalette.SoftGoldText,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = tagline,
                            color = JmbPortalPalette.SoftGoldText,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JmbPortalHeroHeader(
    instituteName: String,
    instituteUrduName: String,
    tagline: String,
    urduFontFamily: FontFamily,
    compact: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        JmbPortalPalette.DeepNavyTop,
                        JmbPortalPalette.RoyalNavyMid,
                        JmbPortalPalette.RoyalNavyBright
                    )
                )
            )
    ) {
        // Subtle mosque silhouette backdrop on right
        Image(
            painter = painterResource(id = R.drawable.img_hero_mosque_banner),
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.32f),
            contentScale = ContentScale.Crop
        )

        // Left-to-right scrim preserving crystal clarity on text & logo
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to JmbPortalPalette.DeepNavyTop.copy(alpha = 0.90f),
                        0.55f to JmbPortalPalette.RoyalNavyMid.copy(alpha = 0.72f),
                        1.0f to JmbPortalPalette.RoyalNavyBright.copy(alpha = 0.40f)
                    )
                )
        )

        // Sweeping Gold Wave along bottom edge matching reference image
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val goldWave = Path().apply {
                moveTo(0f, h * 0.95f)
                cubicTo(w * 0.30f, h * 0.74f, w * 0.68f, h * 1.04f, w, h * 0.72f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = goldWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(JmbPortalPalette.RichGold, JmbPortalPalette.WarmGold, Color(0xFFFDE68A))
                )
            )
            val navyBottomEdge = Path().apply {
                moveTo(0f, h * 0.98f)
                cubicTo(w * 0.34f, h * 0.85f, w * 0.72f, h * 1.04f, w, h * 0.84f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = navyBottomEdge, color = JmbPortalPalette.TopBarNavy)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compact) 12.dp else 18.dp,
                    end = if (compact) 12.dp else 18.dp,
                    top = if (compact) 10.dp else 12.dp,
                    bottom = if (compact) 14.dp else 18.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OfficialInstituteLogo(
                size = if (compact) 52.dp else 66.dp,
                cornerRadius = if (compact) 14.dp else 16.dp,
                showBorder = true
            )
            Spacer(Modifier.width(if (compact) 10.dp else 16.dp))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = instituteName,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 15.sp else 20.sp,
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = instituteUrduName,
                    fontFamily = urduFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 16.sp else 20.sp,
                    color = PureWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = tagline,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 10.5.sp else 12.sp,
                    color = JmbPortalPalette.SoftGoldText,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun JmbCompactNavStrip(
    navItems: List<JmbNavEntry>,
    selectedNavId: String,
) {
    Surface(
        color = JmbPortalPalette.SidebarNavy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { item ->
                val selected = item.id == selectedNavId
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) JmbPortalPalette.WarmGold else PureWhite.copy(alpha = 0.08f),
                    border = if (selected) null else BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = item.onClick)
                        .testTag(item.testTag)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = if (selected) JmbPortalPalette.SidebarNavy else PureWhite,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = item.label,
                            color = if (selected) JmbPortalPalette.SidebarNavy else PureWhite,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JmbPortalSidebar(
    navItems: List<JmbNavEntry>,
    selectedNavId: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = JmbPortalPalette.SidebarNavy,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle architectural mosque arch watermark near bottom
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val w = size.width
                val h = size.height
                val archPath = Path().apply {
                    moveTo(w * 0.15f, h)
                    lineTo(w * 0.15f, h * 0.45f)
                    cubicTo(w * 0.15f, h * 0.18f, w * 0.5f, h * 0.05f, w * 0.5f, h * 0.05f)
                    cubicTo(w * 0.5f, h * 0.05f, w * 0.85f, h * 0.18f, w * 0.85f, h * 0.45f)
                    lineTo(w * 0.85f, h)
                }
                drawPath(
                    path = archPath,
                    color = PureWhite.copy(alpha = 0.06f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    navItems.forEach { item ->
                        val selected = item.id == selectedNavId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) JmbPortalPalette.WarmGold else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = item.onClick)
                                .testTag(item.testTag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (selected) JmbPortalPalette.SidebarNavy else PureWhite.copy(alpha = 0.92f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = item.label,
                                    color = if (selected) JmbPortalPalette.SidebarNavy else PureWhite.copy(alpha = 0.95f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Seek Knowledge,\nServe the Deen",
                    color = JmbPortalPalette.SoftGoldText,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun JmbReferenceKpiCard(
    value: String,
    label: String,
    icon: ImageVector,
    iconTint: Color,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = value,
                    color = JmbPortalPalette.headingColor(),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    maxLines = 1
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = JmbPortalPalette.mutedTextColor(),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
            Text(
                text = label,
                color = JmbPortalPalette.mutedTextColor(),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun JmbNavyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = JmbPortalPalette.NavyButtonBg,
            contentColor = PureWhite,
            disabledContainerColor = JmbPortalPalette.NavyButtonBg.copy(alpha = 0.45f),
            disabledContentColor = PureWhite.copy(alpha = 0.72f)
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun JmbGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = JmbPortalPalette.WarmGold,
            contentColor = JmbPortalPalette.SidebarNavy,
            disabledContainerColor = JmbPortalPalette.WarmGold.copy(alpha = 0.45f),
            disabledContentColor = JmbPortalPalette.SidebarNavy.copy(alpha = 0.55f)
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun JmbStatusBadge(
    text: String,
    backgroundColor: Color,
    foregroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = foregroundColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Dual-series Performance Overview line chart (Attendance blue vs Homework green)
 * matching the reference Monthly Report Portal card, driven strictly by real data points.
 */
@Composable
fun JmbPerformanceOverviewChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier,
) {
    val gridColor = JmbPortalPalette.cardBorder()
    val axisTextColor = JmbPortalPalette.mutedTextColor()
    val headingColor = JmbPortalPalette.headingColor()
    val hasAnyPoint = points.any { it.attendancePercent != null || it.homeworkPercent != null }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JmbPortalPalette.cardSurface()),
        border = BorderStroke(1.dp, JmbPortalPalette.cardBorder()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = JmbPortalPalette.TopBarNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Performance Overview",
                        color = headingColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDotLabel("Attendance", JmbPortalPalette.ChartBlue, headingColor)
                    LegendDotLabel("Homework", JmbPortalPalette.ChartGreen, headingColor)
                }
            }

            if (!hasAnyPoint) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(JmbPortalPalette.subCardSurface()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No monthly attendance or homework records yet.",
                        color = axisTextColor,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Y-axis labels
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(bottom = 18.dp, end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        listOf("100%", "75%", "50%", "25%", "0%").forEach { tick ->
                            Text(
                                text = tick,
                                color = axisTextColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            val w = size.width
                            val h = size.height

                            // 5 Horizontal gridlines (100%, 75%, 50%, 25%, 0%)
                            for (i in 0..4) {
                                val y = h * (i / 4f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val n = points.size.coerceAtLeast(1)
                            fun xAt(index: Int): Float = if (n == 1) w / 2f else (w * index / (n - 1).toFloat())
                            fun yAt(pct: Double): Float = (h * (1.0 - (pct.coerceIn(0.0, 100.0) / 100.0))).toFloat()

                            fun drawSeries(color: Color, selector: (MonthlyTrendPoint) -> Double?) {
                                val activePts = points.mapIndexedNotNull { idx, p ->
                                    selector(p)?.let { idx to it }
                                }
                                if (activePts.isEmpty()) return

                                if (activePts.size >= 2) {
                                    val path = Path()
                                    activePts.forEachIndexed { order, (idx, v) ->
                                        val pt = Offset(xAt(idx), yAt(v))
                                        if (order == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(
                                            width = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }

                                activePts.forEach { (idx, v) ->
                                    val center = Offset(xAt(idx), yAt(v))
                                    drawCircle(color = PureWhite, radius = 4.5.dp.toPx(), center = center)
                                    drawCircle(color = color, radius = 3.2.dp.toPx(), center = center)
                                }
                            }

                            drawSeries(JmbPortalPalette.ChartBlue) { it.attendancePercent }
                            drawSeries(JmbPortalPalette.ChartGreen) { it.homeworkPercent }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            points.forEach { pt ->
                                Text(
                                    text = pt.label,
                                    color = axisTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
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
private fun LegendDotLabel(label: String, color: Color, textColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
