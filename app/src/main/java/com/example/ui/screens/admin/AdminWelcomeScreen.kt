package com.example.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlin.math.cos
import kotlin.math.sin

private val WelcomeNavy = Color(0xFF0A244D)
private val WelcomeNavySoft = Color(0xFF1A437A)
private val WelcomeCyan = Color(0xFF0097B2)
private val WelcomeCyanLight = Color(0xFFE0F7FA)
private val WelcomeCyanMist = Color(0xFFF2FBFD)
private val WelcomeGold = Color(0xFFC5962B)

/**
 * Premium Admin Welcome Screen shown ONCE per admin login session (never on tab switches).
 * Features cyan / light-cyan accents, deep navy typography, crisp white background, subtle
 * Islamic geometric Canvas pattern, untouched official logo, and smooth entrance animation.
 */
@Composable
fun AdminWelcomeScreen(
    adminName: String,
    onEnterDashboard: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "welcome_logo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(WelcomeCyanMist, Color.White, Color.White, WelcomeCyanLight.copy(alpha = 0.55f))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("admin_welcome_screen"),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle Islamic geometric star & arch pattern background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.28f

            val patternColor = WelcomeCyan.copy(alpha = 0.08f)
            val goldLine = WelcomeGold.copy(alpha = 0.14f)

            // Concentric halo arcs behind logo
            listOf(0.24f, 0.36f, 0.48f).forEachIndexed { idx, frac ->
                drawCircle(
                    color = if (idx == 0) goldLine else patternColor,
                    radius = w * frac,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (idx == 0) 2.2f else 1.4f)
                )
            }

            // Subtle 8-point Islamic geometric star lattice
            val outerR = w * 0.42f
            val innerR = w * 0.28f
            val starPath = Path()
            for (i in 0 until 16) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = Math.toRadians((i * 22.5))
                val x = cx + (cos(angle) * r).toFloat()
                val y = cy + (sin(angle) * r).toFloat()
                if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
            }
            starPath.close()
            drawPath(path = starPath, color = patternColor, style = Stroke(width = 1.6f))

            // Corner subtle geometric medallions
            drawCircle(
                color = WelcomeCyan.copy(alpha = 0.06f),
                radius = w * 0.32f,
                center = Offset(0f, h * 0.94f),
            )
            drawCircle(
                color = WelcomeCyan.copy(alpha = 0.05f),
                radius = w * 0.26f,
                center = Offset(w, h * 0.08f),
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Untouched Official Jamiah Logo
            Box(
                modifier = Modifier
                    .scale(logoScale)
                    .size(144.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(3.dp, WelcomeCyan.copy(alpha = 0.35f), CircleShape)
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                com.example.ui.components.OfficialInstituteLogo(
                    size = 112.dp,
                    cornerRadius = 56.dp,
                    showBorder = true,
                    modifier = Modifier.border(1.5.dp, WelcomeGold.copy(alpha = 0.65f), CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(520, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(520)) { it / 3 },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = WelcomeCyanLight,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, WelcomeCyan.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "WELCOME BACK!",
                            color = WelcomeCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Welcome to",
                        style = MaterialTheme.typography.titleMedium,
                        color = WelcomeNavySoft,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = "JAMIAH MUHAMMADIA\nBADARIA",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.ExtraBold,
                        color = WelcomeNavy,
                        textAlign = TextAlign.Center,
                        lineHeight = 34.sp,
                    )

                    // Gold hairline divider with motto
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        Box(modifier = Modifier.width(34.dp).height(1.5.dp).background(WelcomeGold))
                        Text(
                            text = "Ilm, Amal, Islah",
                            style = MaterialTheme.typography.titleSmall,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            color = WelcomeGold,
                        )
                        Box(modifier = Modifier.width(34.dp).height(1.5.dp).background(WelcomeGold))
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dynamic Admin Name Badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, WelcomeCyan.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(WelcomeCyanLight),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = WelcomeCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "Signed in as Administrator",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B),
                                )
                                Text(
                                    text = adminName.ifBlank { "Administrator" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WelcomeNavy,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(680, delayMillis = 160)) +
                    slideInVertically(tween(680, delayMillis = 160)) { it / 2 },
            ) {
                Button(
                    onClick = onEnterDashboard,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WelcomeNavy,
                        contentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("admin_welcome_enter_dashboard_button"),
                ) {
                    Text(
                        text = "ENTER DASHBOARD",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
