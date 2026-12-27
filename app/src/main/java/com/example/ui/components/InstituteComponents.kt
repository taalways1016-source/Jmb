package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.AuthManager
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepNavyBlue
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.NeutralGrey
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.urduAwareFontFamily
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.util.ImageUtils
import java.util.Locale

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// =====================================================================
// PREMIUM BLUE BUTTON SYSTEM
// =====================================================================

@Composable
fun PrimaryBlueButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RoyalBlue,
            contentColor = PureWhite,
            disabledContainerColor = RoyalBlue.copy(alpha = 0.45f),
            disabledContentColor = PureWhite.copy(alpha = 0.75f)
        )
    ) {
        ButtonInnerContent(text = text, icon = icon, isLoading = isLoading, spinnerColor = PureWhite)
    }
}

@Composable
fun SecondaryBlueButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val isDark = LocalThemeController.current.isDarkTheme
    val bg = if (isDark) Color(0xFF193156) else PaleBlue
    val fg = if (isDark) SkyBlue else RoyalBlue
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg
        )
    ) {
        ButtonInnerContent(text = text, icon = icon, isLoading = false, spinnerColor = fg)
    }
}

@Composable
fun OutlineBlueButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val isDark = LocalThemeController.current.isDarkTheme
    val borderColor = if (isDark) SkyBlue else PrimaryBlue
    val textColor = if (isDark) SkyBlue else RoyalBlue
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.25.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.4f)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = textColor
        )
    ) {
        ButtonInnerContent(text = text, icon = icon, isLoading = false, spinnerColor = textColor)
    }
}

@Composable
fun SuccessActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SuccessGreen,
            contentColor = PureWhite
        )
    ) {
        ButtonInnerContent(text = text, icon = icon, isLoading = false, spinnerColor = PureWhite)
    }
}

@Composable
fun DangerActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DangerRed,
            contentColor = PureWhite
        )
    ) {
        ButtonInnerContent(text = text, icon = icon, isLoading = false, spinnerColor = PureWhite)
    }
}

@Composable
fun NeutralActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NeutralGrey,
            contentColor = PureWhite
        )
    ) {
        ButtonInnerContent(text = text, icon = icon, isLoading = false, spinnerColor = PureWhite)
    }
}

@Composable
private fun ButtonInnerContent(
    text: String,
    icon: ImageVector?,
    isLoading: Boolean,
    @Suppress("UNUSED_PARAMETER") spinnerColor: Color,
) {
    if (isLoading) {
        RotatingOfficialLogoLoader(size = 20.dp, testTag = "button_rotating_logo")
        Spacer(Modifier.width(8.dp))
    } else if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun GoogleSignInActionButton(
    label: String = "Sign in with Google",
    testTag: String = "google_sign_in_button",
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() ?: context }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (isLoading) return@Button
            isLoading = true
            AuthManager.onGoogleSignInClicked(
                context = activity,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { err ->
                    isLoading = false
                    onAuthError(err)
                },
                scope = scope,
                onAuthCancelled = {
                    isLoading = false
                }
            )
        },
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RoyalBlue,
            contentColor = PureWhite
        )
    ) {
        if (isLoading) {
            Jmb3DFlipLogoLoader(size = 24.dp, showShadow = false, testTag = "google_signin_rotating_logo")
            Spacer(Modifier.width(10.dp))
            Text("Connecting to Google...", style = MaterialTheme.typography.labelLarge, maxLines = 1)
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Login,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun BlueSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search anything...",
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = PrimaryBlue,
            unfocusedBorderColor = BlueSemantic.border
        ),
        modifier = modifier.fillMaxWidth()
    )
}

// =====================================================================
// BRANDING & DASHBOARD CARDS
// =====================================================================

@Composable
fun OfficialInstituteLogo(
    size: Dp = 84.dp,
    cornerRadius: Dp = 18.dp,
    showBorder: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .size(size)
            .then(
                if (showBorder) {
                    Modifier.border(1.5.dp, SkyBlue.copy(alpha = 0.65f), shape)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = PureWhite,
        shadowElevation = 2.dp
    ) {
        val ctx = LocalContext.current
        val logoBitmap = remember(ctx) { ImageUtils.loadOfficialLogoBitmap(ctx) }
        if (logoBitmap != null) {
            Image(
                bitmap = logoBitmap.asImageBitmap(),
                contentDescription = "Jamiah Muhammadia Badaria Official Logo",
                filterQuality = FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize()
                    .padding((size.value * 0.04f).dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.logo_jamiah_official),
                contentDescription = "Jamiah Muhammadia Badaria Official Logo",
                modifier = Modifier
                    .fillMaxSize()
                    .padding((size.value * 0.04f).dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
fun InstituteHeroBanner(
    title: String,
    subtitle: String,
    badgeText: String,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = {
        OfficialInstituteLogo(size = 56.dp, cornerRadius = 16.dp, showBorder = true)
    },
) {
    val goldAccent = Color(0xFFFACC15)
    val softGreen = Color(0xFF4ADE80)
    val softCoral = Color(0xFFFCA5A5)
    val isDark = LocalThemeController.current.isDarkTheme

    val styledBadge = remember(badgeText) {
        val openIdx = badgeText.indexOf("OPEN", ignoreCase = true)
        val closedIdx = badgeText.indexOf("CLOSED", ignoreCase = true)
        buildAnnotatedString {
            when {
                openIdx >= 0 -> {
                    append(badgeText.substring(0, openIdx))
                    withStyle(SpanStyle(color = softGreen, fontWeight = FontWeight.ExtraBold)) {
                        append(badgeText.substring(openIdx, openIdx + 4))
                    }
                    append(badgeText.substring(openIdx + 4))
                }
                closedIdx >= 0 -> {
                    append(badgeText.substring(0, closedIdx))
                    withStyle(SpanStyle(color = softCoral, fontWeight = FontWeight.ExtraBold)) {
                        append(badgeText.substring(closedIdx, closedIdx + 6))
                    }
                    append(badgeText.substring(closedIdx + 6))
                }
                else -> append(badgeText)
            }
        }
    }

    val styledTitle = remember(title) {
        val commaIdx = title.indexOf(',')
        buildAnnotatedString {
            if (commaIdx in 1 until title.length - 1) {
                append(title.substring(0, commaIdx + 1))
                withStyle(SpanStyle(color = Color(0xFFFDE047), fontWeight = FontWeight.ExtraBold)) {
                    append(title.substring(commaIdx + 1))
                }
            } else {
                append(title)
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 4.dp else 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF04163A), Color(0xFF0A2E72), Color(0xFF1A56C4))
                    )
                )
        ) {
            // Atmospheric Islamic mosque archway artwork blended on right
            Image(
                painter = painterResource(id = R.drawable.img_hero_mosque_banner),
                contentDescription = "Jamiah Muhammadia Badaria banner",
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.58f),
                contentScale = ContentScale.Crop
            )
            // Soft left-to-right gradient scrim keeping text razor-sharp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF05183D).copy(alpha = 0.90f),
                                0.52f to Color(0xFF082761).copy(alpha = 0.52f),
                                1.0f to Color(0xFF1245A8).copy(alpha = 0.14f)
                            )
                        )
                    )
            )
            // Signature sweeping bottom wave ribbons (royal blue + golden yellow + white)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Back soft royal blue wave
                val backWave = Path().apply {
                    moveTo(0f, h * 0.92f)
                    cubicTo(w * 0.28f, h * 0.78f, w * 0.62f, h * 1.04f, w, h * 0.68f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = backWave, color = Color(0xFF1D4ED8).copy(alpha = 0.55f))

                // Radiant golden ribbon sweeping up bottom right
                val goldRibbon = Path().apply {
                    moveTo(w * 0.42f, h)
                    cubicTo(w * 0.64f, h * 0.94f, w * 0.80f, h * 0.86f, w, h * 0.72f)
                    lineTo(w, h * 0.82f)
                    cubicTo(w * 0.82f, h * 0.94f, w * 0.66f, h * 0.99f, w * 0.50f, h)
                    close()
                }
                drawPath(path = goldRibbon, color = goldAccent)

                // Crisp foreground deep navy + subtle highlight wave
                val frontWave = Path().apply {
                    moveTo(0f, h * 0.96f)
                    cubicTo(w * 0.34f, h * 0.88f, w * 0.68f, h * 1.02f, w, h * 0.80f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = frontWave, color = Color(0xFF0A2A6A).copy(alpha = 0.92f))

                // Delicate white crest ribbon on far bottom-right
                val whiteRibbon = Path().apply {
                    moveTo(w * 0.56f, h)
                    cubicTo(w * 0.74f, h * 0.96f, w * 0.88f, h * 0.91f, w, h * 0.84f)
                    lineTo(w, h * 0.91f)
                    cubicTo(w * 0.89f, h * 0.97f, w * 0.76f, h, w * 0.62f, h)
                    close()
                }
                drawPath(path = whiteRibbon, color = PureWhite.copy(alpha = 0.88f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = Color(0xFF0B2E6F).copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = styledBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    trailingContent?.invoke()
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = styledTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 23.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = PaleBlue.copy(alpha = 0.94f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(goldAccent)
                    )
                }
            }
        }
    }
}

@Composable
fun StudentAvatar(
    name: String,
    photoBase64: String = "",
    photoUrl: String = "",
    size: Dp = 52.dp,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier,
) {
    val targetPx = remember(size) { (size.value * 3f).toInt().coerceIn(96, 360) }
    val bitmap = remember(photoBase64, targetPx) {
        if (photoBase64.isBlank()) null else ImageUtils.decodeBase64Scaled(photoBase64, maxDim = targetPx)
    }
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "JB" }
    }
    val initialsFontSize = (size.value * 0.34f).coerceIn(13f, 44f).sp

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(borderWidth, PrimaryBlue.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "$name photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            photoUrl.isNotBlank() -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "$name photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = initialsFontSize),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Computes a compact, consistent width for slide-in side navigation drawers:
 * ~78% of screen width on mobile phones, strictly bounded between 248.dp and 300.dp on tablets/desktop.
 */
fun Modifier.compactDrawerWidth(): Modifier = this
    .fillMaxWidth(0.78f)
    .widthIn(min = 248.dp, max = 300.dp)

@Composable
fun StatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = PrimaryBlue,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitleIcon: ImageVector? = null,
) {
    val isDark = LocalThemeController.current.isDarkTheme
    val cardShape = RoundedCornerShape(22.dp)
    Card(
        modifier = modifier
            .clip(cardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) accentColor.copy(alpha = 0.28f) else accentColor.copy(alpha = 0.14f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 2.dp else 4.dp, pressedElevation = 1.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Signature bottom wave ribbon accent matching reference dashboard cards
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clip(cardShape)
            ) {
                val w = size.width
                val h = size.height
                val softWave = Path().apply {
                    moveTo(0f, h * 0.87f)
                    cubicTo(w * 0.30f, h * 0.99f, w * 0.72f, h * 0.92f, w, h * 0.77f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = softWave,
                    color = accentColor.copy(alpha = if (isDark) 0.26f else 0.22f)
                )
                val richWave = Path().apply {
                    moveTo(0f, h * 0.92f)
                    cubicTo(w * 0.34f, h * 1.02f, w * 0.74f, h * 0.96f, w, h * 0.83f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = richWave,
                    color = accentColor.copy(alpha = if (isDark) 0.85f else 0.95f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 13.dp, top = 13.dp, bottom = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = if (isDark) 0.30f else 0.22f),
                                        accentColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = accentColor.copy(alpha = if (isDark) 0.35f else 0.16f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isDark) PaleBlue else Color(0xFF0F2547),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = value,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (isDark) PureWhite else Color(0xFF071B3E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(9.dp))

                Surface(
                    color = accentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (subtitleIcon != null) {
                            Icon(
                                imageVector = subtitleIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isDark) PaleBlue else Color(0xFF1E293B),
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
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = urduAwareFontFamily(text, MaterialTheme.typography.labelSmall.fontFamily),
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null || headerAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    headerAction?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, BlueSemantic.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Unobtrusive background refresh placeholder — shows a thin progress line and quiet
 * placeholder card shape without distracting "Loading..." / "Synchronizing..." text.
 */
@Composable
fun LoadingCard(label: String = "") {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("jmb_loading_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, BlueSemantic.border.copy(alpha = 0.72f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Jmb3DFlipLogoLoader(
                size = 50.dp,
                message = label.ifBlank { null },
                testTag = "jmb_loading_card_emblem"
            )
        }
    }
}

@Composable
fun ErrorNoticeCard(
    message: String,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    testTag: String = "error_notice_card",
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            if (onRetry != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${testTag}_retry_button")
                    ) {
                        Text(
                            text = retryLabel ?: "Retry",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

fun formatAmount(amount: Double): String =
    if (amount % 1.0 == 0.0) String.format(Locale.US, "%,d", amount.toLong())
    else String.format(Locale.US, "%,.2f", amount)

// =====================================================================
// THEME TOGGLE & DRAWER NAVIGATION HEADER
// =====================================================================

@Composable
fun ThemeToggleIconButton(
    modifier: Modifier = Modifier,
    testTag: String = "theme_toggle_button",
    tintOverride: Color? = null,
) {
    val themeController = LocalThemeController.current
    val isDark = themeController.isDarkTheme
    IconButton(
        onClick = themeController.onToggleTheme,
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
            tint = tintOverride ?: if (isDark) SkyBlue else RoyalBlue
        )
    }
}

@Composable
fun DrawerBrandHeader(
    title: String,
    subtitle: String,
    roleBadge: String,
    trailingAvatar: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(DeepNavyBlue, RoyalBlue)
                )
            )
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfficialInstituteLogo(size = 48.dp, cornerRadius = 12.dp)
                trailingAvatar?.invoke()
            }
            StatusPill(
                text = roleBadge,
                containerColor = PureWhite.copy(alpha = 0.18f),
                contentColor = PureWhite
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PaleBlue.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DrawerSectionLabel(text: String) {
    Text(
        text = text.uppercase(Locale.US),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
fun DrawerThemeToggleRow(
    modifier: Modifier = Modifier,
) {
    val themeController = LocalThemeController.current
    val isDark = themeController.isDarkTheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { themeController.onToggleTheme() },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, BlueSemantic.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isDark) "Dark Mode" else "Light Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isDark) "Deep Navy Theme" else "Classic Blue Theme",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = isDark,
                onCheckedChange = { themeController.onToggleTheme() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = PrimaryBlue
                ),
                modifier = Modifier.testTag("drawer_theme_switch")
            )
        }
    }
}

/**
 * Official Jamiah Muhammadia Badaria emblem rendered with the genuine 3D Y-axis
 * horizontal flip animation. Replaces the legacy scrolling globe icon.
 */
@Composable
fun MadrasahGlobeMiniIcon(
    modifier: Modifier = Modifier,
    globeSize: Dp = 46.dp,
    testTag: String = "madrasah_globe_mini_icon",
) {
    Jmb3DFlipLogoLoader(
        modifier = modifier,
        size = globeSize,
        showShadow = globeSize >= 32.dp,
        testTag = testTag,
    )
}

/**
 * Separate JMB-branded animated emblem placed below the stationary main crest on SplashScreen.
 * Uses the genuine 3D Y-axis horizontal flip animation with realistic lighting & depth.
 */
@Composable
fun JmbAnimatedMiniIcon(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 50.dp,
    testTag: String = "splash_jmb_mini_icon",
) {
    Column(
        modifier = modifier
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Jmb3DFlipLogoLoader(
            size = badgeSize,
            showShadow = true,
            testTag = "${testTag}_globe"
        )
        Text(
            text = "JMB",
            color = PrimaryBlue,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}


