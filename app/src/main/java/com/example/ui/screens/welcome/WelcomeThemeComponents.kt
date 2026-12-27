package com.example.ui.screens.welcome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.AuthManager
import com.example.ui.components.RotatingOfficialLogoLoader
import com.example.ui.components.findActivity
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.PureWhite

@Composable
fun WelcomeBackgroundDecorLayer(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val bgTop = if (isDark) Color(0xFF081426) else Color(0xFFEFF6FF)
    val bgMid = if (isDark) Color(0xFF0C1D38) else Color(0xFFFFFFFF)
    val bgBottom = if (isDark) Color(0xFF08162C) else Color(0xFFECF4FF)

    val waveDark = if (isDark) Color(0xFF061E47) else Color(0xFF0B3574)
    val waveBright = if (isDark) Color(0xFF1D4F91) else Color(0xFF1C6ED6)
    val waveAccent = if (isDark) Color(0xFF2563EB) else Color(0xFF3B92F6)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgMid, bgBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Mid-right sweeping diagonal ribbon peeking beside the Academic Year pill & top card
            val midRibbonBack = Path().apply {
                moveTo(w * 0.72f, h * 0.34f)
                cubicTo(w * 0.88f, h * 0.32f, w * 0.96f, h * 0.29f, w, h * 0.25f)
                lineTo(w, h * 0.42f)
                cubicTo(w * 0.92f, h * 0.44f, w * 0.80f, h * 0.42f, w * 0.72f, h * 0.34f)
                close()
            }
            drawPath(
                path = midRibbonBack,
                brush = Brush.linearGradient(
                    colors = listOf(waveBright.copy(alpha = 0.82f), waveDark)
                )
            )
            val midRibbonFront = Path().apply {
                moveTo(w * 0.78f, h * 0.38f)
                cubicTo(w * 0.90f, h * 0.37f, w * 0.96f, h * 0.33f, w, h * 0.29f)
                lineTo(w, h * 0.43f)
                cubicTo(w * 0.92f, h * 0.46f, w * 0.84f, h * 0.44f, w * 0.78f, h * 0.38f)
                close()
            }
            drawPath(
                path = midRibbonFront,
                brush = Brush.linearGradient(
                    colors = listOf(waveAccent.copy(alpha = 0.75f), waveDark)
                )
            )

            // Bottom sweeping dual-layer blue waves framing the footer
            val bottomBrightWave = Path().apply {
                moveTo(0f, h * 0.915f)
                cubicTo(w * 0.28f, h * 0.955f, w * 0.68f, h * 0.975f, w, h * 0.905f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = bottomBrightWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(waveAccent, waveBright, waveDark)
                )
            )

            val bottomDeepWave = Path().apply {
                moveTo(0f, h * 0.935f)
                cubicTo(w * 0.34f, h * 0.985f, w * 0.72f, h * 0.965f, w, h * 0.928f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = bottomDeepWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(waveBright, waveDark, Color(0xFF061E47))
                )
            )
        }
    }
}

@Composable
fun IslamicSkylineHeroSection(
    isDark: Boolean,
    logoResId: Int,
    logoSize: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    val skyTop = if (isDark) Color(0xFF0E2344) else Color(0xFFD9EBFE)
    val skyBottom = if (isDark) Color(0xFF0B1A33) else Color(0xFFF7FBFF)
    val silhouetteFar = if (isDark) Color(0xFF173665) else Color(0xFFC5DFF9)
    val silhouetteNear = if (isDark) Color(0xFF1D447D) else Color(0xFFB3D3F6)
    val cornerArcDark = if (isDark) Color(0xFF0B2E66) else Color(0xFF0D4494)
    val cornerArcBright = if (isDark) Color(0xFF1E5CB3) else Color(0xFF2882EB)
    val lanternGold = Color(0xFFD89B1E)
    val lanternGlow = Color(0xFFFDE68A)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft sky gradient fading smoothly into lower background
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(skyTop, skyBottom)
                )
            )

            // Faint Islamic star lattice motif in center sky
            val gridColor = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFF93C5FD).copy(alpha = 0.22f)
            val step = 34.dp.toPx()
            var gx = 0f
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx + h * 0.35f, h), strokeWidth = 0.7f)
                drawLine(gridColor, Offset(gx + h * 0.35f, 0f), Offset(gx, h), strokeWidth = 0.7f)
                gx += step
            }

            // Layered Islamic Mosque Domes & Minarets Silhouette
            drawSkylineSilhouettes(
                w = w,
                h = h,
                farColor = silhouetteFar,
                nearColor = silhouetteNear
            )

            // Bottom white mist fade over skyline base
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1.0f to if (isDark) Color(0xFF0B1A33) else Color(0xFFF6FAFF)
                )
            )

            // Sweeping Top-Left & Top-Right Royal Blue Wave Corners
            val leftCornerPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.34f, 0f)
                cubicTo(w * 0.22f, h * 0.06f, w * 0.11f, h * 0.22f, 0f, h * 0.56f)
                close()
            }
            drawPath(
                path = leftCornerPath,
                brush = Brush.linearGradient(colors = listOf(cornerArcDark, cornerArcBright))
            )

            val rightCornerPath = Path().apply {
                moveTo(w, 0f)
                lineTo(w * 0.66f, 0f)
                cubicTo(w * 0.78f, h * 0.06f, w * 0.89f, h * 0.22f, w, h * 0.56f)
                close()
            }
            drawPath(
                path = rightCornerPath,
                brush = Brush.linearGradient(colors = listOf(cornerArcBright, cornerArcDark))
            )

            // Hanging Golden Lanterns (2 on Left, 2 on Right matching theme image)
            drawGoldenLantern(w * 0.12f, h * 0.30f, 1.0f, lanternGold, lanternGlow)
            drawGoldenLantern(w * 0.215f, h * 0.17f, 0.72f, lanternGold, lanternGlow)
            drawGoldenLantern(w * 0.88f, h * 0.30f, 1.0f, lanternGold, lanternGlow)
            drawGoldenLantern(w * 0.785f, h * 0.17f, 0.72f, lanternGold, lanternGlow)

            // Soft white radial halo behind center crest
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF1E3A5F).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.86f),
                        Color.Transparent
                    ),
                    center = Offset(w / 2f, h * 0.50f),
                    radius = h * 0.52f
                ),
                radius = h * 0.52f,
                center = Offset(w / 2f, h * 0.50f)
            )
        }

        // Official high-resolution Jamiah logo centered on the skyline (never blurred)
        val heroCtx = LocalContext.current
        val heroLogoBmp = remember(heroCtx) { com.example.util.ImageUtils.loadOfficialLogoBitmap(heroCtx) }
        Surface(
            modifier = Modifier
                .size(logoSize)
                .testTag("welcome_hero_logo"),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = Color.White,
            shadowElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(2.5.dp, Color(0xFFD89B1E).copy(alpha = 0.72f))
        ) {
            if (heroLogoBmp != null && logoResId == com.example.R.drawable.logo_jamiah_official) {
                Image(
                    bitmap = heroLogoBmp.asImageBitmap(),
                    contentDescription = "Jamiah Muhammadia Badaria Official Logo",
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
            } else {
                Image(
                    painter = painterResource(id = logoResId),
                    contentDescription = "Jamiah Muhammadia Badaria Official Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawSkylineSilhouettes(
    w: Float,
    h: Float,
    farColor: Color,
    nearColor: Color,
) {
    val baseY = h * 0.94f
    // Far minarets & domes
    val farPath = Path().apply {
        moveTo(0f, baseY)
        lineTo(0f, h * 0.62f)
        // Left minaret
        lineTo(w * 0.08f, h * 0.62f)
        lineTo(w * 0.08f, h * 0.38f)
        lineTo(w * 0.095f, h * 0.30f)
        lineTo(w * 0.11f, h * 0.38f)
        lineTo(w * 0.11f, h * 0.62f)
        // Left dome
        cubicTo(w * 0.15f, h * 0.52f, w * 0.22f, h * 0.52f, w * 0.26f, h * 0.66f)
        // Inner left minaret
        lineTo(w * 0.31f, h * 0.66f)
        lineTo(w * 0.31f, h * 0.42f)
        lineTo(w * 0.325f, h * 0.33f)
        lineTo(w * 0.34f, h * 0.42f)
        lineTo(w * 0.34f, h * 0.66f)
        // Center horizon
        lineTo(w * 0.66f, h * 0.66f)
        // Inner right minaret
        lineTo(w * 0.66f, h * 0.42f)
        lineTo(w * 0.675f, h * 0.33f)
        lineTo(w * 0.69f, h * 0.42f)
        lineTo(w * 0.69f, h * 0.66f)
        // Right dome
        cubicTo(w * 0.78f, h * 0.52f, w * 0.85f, h * 0.52f, w * 0.89f, h * 0.66f)
        // Far right minaret
        lineTo(w * 0.89f, h * 0.38f)
        lineTo(w * 0.905f, h * 0.30f)
        lineTo(w * 0.92f, h * 0.38f)
        lineTo(w * 0.92f, h * 0.62f)
        lineTo(w, h * 0.62f)
        lineTo(w, baseY)
        close()
    }
    drawPath(farPath, color = farColor.copy(alpha = 0.62f))

    // Near flanking domes & silhouettes
    val nearPath = Path().apply {
        moveTo(0f, baseY)
        lineTo(0f, h * 0.74f)
        cubicTo(w * 0.04f, h * 0.60f, w * 0.14f, h * 0.60f, w * 0.18f, h * 0.76f)
        cubicTo(w * 0.22f, h * 0.64f, w * 0.28f, h * 0.64f, w * 0.33f, h * 0.78f)
        lineTo(w * 0.67f, h * 0.78f)
        cubicTo(w * 0.72f, h * 0.64f, w * 0.78f, h * 0.64f, w * 0.82f, h * 0.76f)
        cubicTo(w * 0.86f, h * 0.60f, w * 0.96f, h * 0.60f, w, h * 0.74f)
        lineTo(w, baseY)
        close()
    }
    drawPath(nearPath, color = nearColor.copy(alpha = 0.55f))
}

private fun DrawScope.drawGoldenLantern(
    cx: Float,
    bodyTopY: Float,
    scale: Float,
    goldColor: Color,
    glowColor: Color,
) {
    // Hanging chain
    drawLine(
        color = goldColor.copy(alpha = 0.85f),
        start = Offset(cx, 0f),
        end = Offset(cx, bodyTopY),
        strokeWidth = 1.4.dp.toPx() * scale
    )
    val halfW = 10.dp.toPx() * scale
    val lanternH = 26.dp.toPx() * scale

    // Subtle warm lantern glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, bodyTopY + lanternH * 0.55f),
            radius = halfW * 2.4f
        ),
        radius = halfW * 2.4f,
        center = Offset(cx, bodyTopY + lanternH * 0.55f)
    )

    // Cap ring + dome
    drawCircle(goldColor, radius = 2.4.dp.toPx() * scale, center = Offset(cx, bodyTopY))
    val bodyPath = Path().apply {
        moveTo(cx - halfW * 0.45f, bodyTopY + lanternH * 0.12f)
        lineTo(cx, bodyTopY + 2f)
        lineTo(cx + halfW * 0.45f, bodyTopY + lanternH * 0.12f)
        lineTo(cx + halfW, bodyTopY + lanternH * 0.34f)
        lineTo(cx + halfW * 0.78f, bodyTopY + lanternH * 0.82f)
        lineTo(cx, bodyTopY + lanternH)
        lineTo(cx - halfW * 0.78f, bodyTopY + lanternH * 0.82f)
        lineTo(cx - halfW, bodyTopY + lanternH * 0.34f)
        close()
    }
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(goldColor, Color(0xFFB47812))
        )
    )
    // Glowing glass panes
    drawRect(
        color = glowColor,
        topLeft = Offset(cx - halfW * 0.46f, bodyTopY + lanternH * 0.36f),
        size = Size(halfW * 0.92f, lanternH * 0.40f)
    )
    drawLine(
        color = Color(0xFF92600A),
        start = Offset(cx, bodyTopY + lanternH * 0.36f),
        end = Offset(cx, bodyTopY + lanternH * 0.76f),
        strokeWidth = 1.2f * scale
    )
}

@Composable
fun OrnamentalDiamondDivider(
    lineColor: Color,
    diamondColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 46.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, lineColor.copy(alpha = 0.55f))
                    )
                )
        )
        Canvas(modifier = Modifier.padding(horizontal = 10.dp).size(10.dp)) {
            val midX = size.width / 2f
            val midY = size.height / 2f
            val diamond = Path().apply {
                moveTo(midX, 0f)
                lineTo(size.width, midY)
                lineTo(midX, size.height)
                lineTo(0f, midY)
                close()
            }
            drawPath(diamond, color = diamondColor)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
fun AcademicYearPillChip(
    academicYear: String,
    instituteName: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val yearLabel = academicYear.ifBlank { "2026-2027" }
    val pillBg = if (isDark) Color(0xFF132746) else PureWhite.copy(alpha = 0.95f)
    val pillBorder = if (isDark) Color(0xFF2B4D80) else Color(0xFFC2DCF8)
    val ink = if (isDark) PureWhite else Color(0xFF0C274C)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(50),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = Color(0xFF0EA5E9),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "Academic Year: $yearLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Session info",
                    tint = ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Active Session: $yearLabel") },
                onClick = { expanded = false }
            )
            DropdownMenuItem(
                text = { Text(instituteName.ifBlank { "Jamiah Muhammadia Badaria" }) },
                onClick = { expanded = false }
            )
        }
    }
}

@Composable
fun WelcomeModeToggleTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        selected && isDark -> Color(0xFF193560)
        selected && !isDark -> PureWhite
        !selected && isDark -> Color(0xFF11223E)
        else -> PureWhite.copy(alpha = 0.90f)
    }
    val border = when {
        selected && isDark -> Color(0xFF60A5FA)
        selected && !isDark -> Color(0xFF1D4F91)
        !selected && isDark -> Color(0xFF233D66)
        else -> Color(0xFFCDE1F9)
    }
    val tint = if (isDark) Color(0xFF93C5FD) else Color(0xFF0C2E5E)
    val textColor = if (isDark) PureWhite else Color(0xFF0A2240)

    Surface(
        onClick = onClick,
        modifier = modifier.height(82.dp),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, border),
        shadowElevation = if (selected) 6.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WelcomeFeatureMiniCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isDark) Color(0xFF112340) else PureWhite.copy(alpha = 0.93f)
    val border = if (isDark) Color(0xFF223C66) else Color(0xFFCDE1F9)
    val ink = if (isDark) PureWhite else Color(0xFF0A2240)
    val muted = if (isDark) Color(0xFFB0C4DE) else Color(0xFF445C78)
    val iconTint = if (isDark) Color(0xFF60A5FA) else Color(0xFF0C2E5E)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FrostedGoogleSignInPillButton(
    label: String,
    testTag: String,
    isDark: Boolean,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
    retryNonce: Int = 0,
    onLoadingChange: (Boolean) -> Unit = {},
    onAuthFailureInfo: ((com.example.auth.AuthFailureInfo) -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() ?: context }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    val startSignIn = {
        if (!isLoading && !AuthManager.isSignInInProgress()) {
            isLoading = true
            onLoadingChange(true)
            AuthManager.onGoogleSignInClicked(
                context = activity,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onLoadingChange(false)
                    onAuthSuccess()
                },
                onAuthError = { err ->
                    isLoading = false
                    onLoadingChange(false)
                    onAuthError(err)
                },
                scope = scope,
                onAuthCancelled = {
                    isLoading = false
                    onLoadingChange(false)
                },
                onAuthFailureInfo = onAuthFailureInfo,
                onFinished = {
                    isLoading = false
                    onLoadingChange(false)
                }
            )
        }
    }

    androidx.compose.runtime.LaunchedEffect(retryNonce) {
        if (retryNonce > 0) {
            startSignIn()
        }
    }

    val pillBg = if (isDark) Color(0xFF152A4A) else PureWhite.copy(alpha = 0.96f)
    val pillBorder = if (isDark) Color(0xFF335990) else Color(0xFFC0DAF8)
    val ink = if (isDark) PureWhite else Color(0xFF0A2240)

    Surface(
        onClick = startSignIn,
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = pillBg,
        border = BorderStroke(1.2.dp, pillBorder),
        shadowElevation = 5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                com.example.ui.components.Jmb3DFlipLogoLoader(
                    size = 26.dp,
                    showShadow = false,
                    testTag = "${testTag}_loader"
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (com.example.auth.AuthErrorFormatter.isUrduLocale()) "گوگل سے منسلک ہو رہا ہے..." else "Connecting to Google...",
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            } else {
                GoogleFourColorLogo(modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = ink,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GoogleFourColorLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.21f
        val inset = strokeW / 2f
        val arcSize = Size(size.width - strokeW, size.height - strokeW)
        val topLeft = Offset(inset, inset)

        // Red upper arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 42f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Blue right-lower arc + horizontal bar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.94f, size.height * 0.50f),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
fun DeepNavyGradientPillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF0E447E), Color(0xFF072347))
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
