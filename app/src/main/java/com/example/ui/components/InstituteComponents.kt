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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
            RotatingOfficialLogoLoader(size = 22.dp, testTag = "google_signin_rotating_logo")
            Spacer(Modifier.width(10.dp))
            Text("Connecting to Google...", style = MaterialTheme.typography.labelLarge, maxLines = 1)
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Login,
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
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.primary
            )
        },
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
        Image(
            painter = painterResource(id = R.drawable.logo_jamiah_official),
            contentDescription = "Jamiah Muhammadia Badaria Official Logo",
            modifier = Modifier
                .fillMaxSize()
                .padding((size.value * 0.06f).dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun InstituteHeroBanner(
    title: String,
    subtitle: String,
    badgeText: String,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = {
        OfficialInstituteLogo(size = 54.dp, cornerRadius = 14.dp)
    },
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(DeepNavyBlue, RoyalBlue, PrimaryBlue)
                    )
                )
        ) {
            // Subtle institutional campus photography blend on trailing edge
            Image(
                painter = painterResource(id = R.drawable.img_institute_banner),
                contentDescription = "Jamiah Muhammadia Badaria banner",
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.22f),
                contentScale = ContentScale.Crop
            )
            // Geometric blue highlight arcs matching KIPS-inspired aesthetic
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val wavePath = Path().apply {
                    moveTo(w * 0.45f, 0f)
                    cubicTo(w * 0.62f, h * 0.35f, w * 0.52f, h * 0.78f, w * 0.72f, h)
                    lineTo(w, h)
                    lineTo(w, 0f)
                    close()
                }
                drawPath(path = wavePath, color = BrightBlue.copy(alpha = 0.16f))
                drawCircle(
                    color = SkyBlue.copy(alpha = 0.14f),
                    radius = h * 0.65f,
                    center = Offset(w * 0.92f, h * 0.15f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PureWhite.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = PaleBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    trailingContent?.invoke()
                }

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaleBlue.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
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
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(photoBase64) { ImageUtils.decodeBase64Bitmap(photoBase64) }
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "JB" }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, PrimaryBlue.copy(alpha = 0.55f), CircleShape),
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
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun StatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = PrimaryBlue,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BlueSemantic.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    icon: ImageVector = Icons.Default.Inbox,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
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
                    .size(48.dp)
                    .clip(CircleShape)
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

@Composable
fun LoadingCard(label: String = "Synchronizing with Firebase...") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        RotatingOfficialLogoLoader(
            size = 64.dp,
            message = label,
            testTag = "loading_card_rotating_logo"
        )
    }
}

@Composable
fun ErrorNoticeCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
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
            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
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
                        imageVector = if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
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
 * Small Madrasah logo icon animated like a 3D globe rotating continuously
 * along one horizontal axis (left-to-right spherical wrap with 3D rim shading
 * and highlight) — neither moving in a 2D circular path nor flipping/squishing
 * edge-on like a coin.
 */
@Composable
fun MadrasahGlobeMiniIcon(
    modifier: Modifier = Modifier,
    globeSize: Dp = 46.dp,
    testTag: String = "madrasah_globe_mini_icon",
) {
    val context = LocalContext.current
    val logoBitmap = remember(context) {
        val decoded = android.graphics.BitmapFactory.decodeResource(
            context.resources,
            R.drawable.logo_jamiah_official
        )
        decoded?.asImageBitmap()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "madrasah_globe_transition")
    val axisScroll by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2400,
                easing = androidx.compose.animation.core.LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "madrasah_globe_one_axis_scroll"
    )

    Box(
        modifier = modifier
            .size(globeSize)
            .clip(CircleShape)
            .background(PureWhite)
            .border(1.5.dp, PrimaryBlue.copy(alpha = 0.72f), CircleShape)
            .semantics { contentDescription = "Jamiah Muhammadia Badaria rotating globe mini icon" }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerPt = Offset(w / 2f, h / 2f)
            val radius = size.minDimension / 2f

            // Soft 3D spherical base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PureWhite, PaleBlue),
                    center = Offset(w * 0.35f, h * 0.30f),
                    radius = radius * 1.15f
                ),
                radius = radius,
                center = centerPt
            )

            // Faint globe latitude/longitude meridian curves moving in one axis
            val shiftPx = axisScroll * w
            val gridColor = SkyBlue.copy(alpha = 0.22f)
            drawLine(
                color = gridColor,
                start = Offset(0f, h * 0.5f),
                end = Offset(w, h * 0.5f),
                strokeWidth = 0.8.dp.toPx()
            )
            val meridianX1 = (shiftPx % w)
            val meridianX2 = ((shiftPx + w * 0.5f) % w)
            drawLine(
                color = gridColor,
                start = Offset(meridianX1, 0f),
                end = Offset(meridianX1, h),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = gridColor,
                start = Offset(meridianX2, 0f),
                end = Offset(meridianX2, h),
                strokeWidth = 0.8.dp.toPx()
            )

            // Draw the madrasah crest wrapping seamlessly along ONE horizontal axis (like a globe)
            if (logoBitmap != null) {
                val drawSizePx = (size.minDimension * 0.84f).toInt().coerceAtLeast(1)
                val centerX = ((w - drawSizePx) / 2f).toInt()
                val topOffset = ((h - drawSizePx) / 2f).toInt()
                val periodPx = w.toInt().coerceAtLeast(1)
                val shiftPx = ((axisScroll * periodPx) % periodPx).toInt()
                val xPrimary = centerX + shiftPx
                val xSecondary = xPrimary - periodPx

                drawImage(
                    image = logoBitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset(xPrimary, topOffset),
                    dstSize = androidx.compose.ui.unit.IntSize(drawSizePx, drawSizePx)
                )
                drawImage(
                    image = logoBitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset(xSecondary, topOffset),
                    dstSize = androidx.compose.ui.unit.IntSize(drawSizePx, drawSizePx)
                )
            }

            // 3D Spherical globe rim shading + subtle specular highlight (prevents flat coin look)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to PureWhite.copy(alpha = 0.22f),
                    0.55f to Color.Transparent,
                    0.84f to DeepNavyBlue.copy(alpha = 0.14f),
                    1.0f to DeepNavyBlue.copy(alpha = 0.34f),
                    center = Offset(w * 0.38f, h * 0.36f),
                    radius = radius * 1.05f
                ),
                radius = radius,
                center = centerPt
            )
        }
    }
}

/**
 * Separate JMB-branded animated mini-icon placed below the stationary main logo.
 * Displays the small madrasah logo moving smoothly along one axis like a 3D globe
 * (not orbiting in a circular path and not flipping flat like a coin).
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
        MadrasahGlobeMiniIcon(
            globeSize = badgeSize,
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


