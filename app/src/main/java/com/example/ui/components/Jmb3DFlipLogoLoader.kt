package com.example.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.PureWhite
import com.example.util.ImageUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom semantics keys allowing automated UI tests to inspect true 3D Y-axis rotation state
 * without rendering any visible debug markers.
 */
val FlipRotationYDegreesKey = SemanticsPropertyKey<Float>("FlipRotationYDegrees")
val FlipRotationZDegreesKey = SemanticsPropertyKey<Float>("FlipRotationZDegrees")
val FlipIsBackFaceKey = SemanticsPropertyKey<Boolean>("FlipIsBackFace")
val FlipProjectedWidthFactorKey = SemanticsPropertyKey<Float>("FlipProjectedWidthFactor")

var SemanticsPropertyReceiver.flipRotationYDegrees by FlipRotationYDegreesKey
var SemanticsPropertyReceiver.flipRotationZDegrees by FlipRotationZDegreesKey
var SemanticsPropertyReceiver.flipIsBackFace by FlipIsBackFaceKey
var SemanticsPropertyReceiver.flipProjectedWidthFactor by FlipProjectedWidthFactorKey

/**
 * Pure mathematical projection model for a genuine 3D Y-axis coin/emblem flip.
 * Zero dependence on Android framework so it can be unit-tested thoroughly.
 */
@Immutable
data class Flip3DFrame(
    val angleDegrees: Float,
    val isBackFace: Boolean,
    /** Cosine projection factor in [0f..1f]: 1f when face-on, approaches 0f at 75–90°/255–285°. */
    val projectedWidthFactor: Float,
    /** True when the medallion is seen nearly edge-on (75–105° or 255–285°). */
    val isEdgeSliver: Boolean,
    /** Directional shading overlay alpha [0f..0.40f] simulating ambient falloff as face turns away. */
    val shadeAlpha: Float,
    /** Specular sheen normalized horizontal offset in [-1f..1f]. */
    val sheenOffset: Float,
    /** Specular sheen opacity [0f..0.38f]. */
    val sheenAlpha: Float,
    /** Ground shadow ellipse horizontal scale factor [0.24f..1f]. */
    val shadowWidthFactor: Float,
    /** Thickness of the metallic gold edge sliver rendered near edge-on angles. */
    val edgeRimAlpha: Float,
)

object Jmb3DFlipMath {
    const val DEFAULT_FLIP_DURATION_MS = 1850
    const val EDGE_SLIVER_COS_THRESHOLD = 0.26f // cos(75°) ≈ 0.2588

    fun normalizeDegrees(rawDegrees: Float): Float {
        val m = rawDegrees % 360f
        return if (m < 0f) m + 360f else m
    }

    fun evaluate(rawAngleDegrees: Float): Flip3DFrame {
        val deg = normalizeDegrees(rawAngleDegrees)
        val rad = deg * (PI / 180.0)
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val absCos = abs(c)
        val isBack = c < 0f
        val isEdge = absCos <= EDGE_SLIVER_COS_THRESHOLD
        val shade = ((1f - absCos) * 0.40f).coerceIn(0f, 0.40f)
        val sheenAlpha = (abs(s) * 0.34f * absCos.coerceAtLeast(0.15f)).coerceIn(0f, 0.36f)
        val shadowScale = (0.24f + 0.76f * absCos).coerceIn(0.24f, 1f)
        val edgeRimAlpha = if (isEdge) {
            ((1f - (absCos / EDGE_SLIVER_COS_THRESHOLD)) * 0.95f).coerceIn(0f, 0.95f)
        } else {
            0f
        }
        return Flip3DFrame(
            angleDegrees = deg,
            isBackFace = isBack,
            projectedWidthFactor = absCos,
            isEdgeSliver = isEdge,
            shadeAlpha = shade,
            sheenOffset = s,
            sheenAlpha = sheenAlpha,
            shadowWidthFactor = shadowScale,
            edgeRimAlpha = edgeRimAlpha,
        )
    }
}

private val JmbRoyalNavy = Color(0xFF0A1D3B)
private val JmbDeepGold = Color(0xFFB38728)
private val JmbMetallicGold = Color(0xFFD4AF37)
private val JmbBrightGold = Color(0xFFF6E27A)
private val JmbBackTint = Color(0xFF0F264A)

/**
 * Checks whether Android's system reduced-motion / animator scale allows motion.
 */
fun isSystemMotionEnabled(context: Context): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale > 0f
        }
    }.getOrDefault(true)
}

/**
 * Premium, physically authentic 3D horizontal Y-axis flip loader using the official
 * Jamiah Muhammadia Badaria emblem.
 *
 * - True perspective 3D Y-axis rotation (`graphicsLayer { rotationY = ...; cameraDistance = ... }`).
 * - Never uses Z-axis rotation (`rotationZ = 0f`) or fake horizontal `scaleX` pulsing.
 * - Renders distinct front and pre-mirrored back medallion faces with metallic gold rim,
 *   edge-on thickness sliver around 75°–90° / 255°–285°, dynamic specular sheen, ambient
 *   shading, and a ground shadow ellipse reacting to the emblem's live orientation.
 * - Respects Android reduced-motion accessibility settings.
 */
@Composable
fun Jmb3DFlipLogoLoader(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    message: String? = null,
    durationMillis: Int = Jmb3DFlipMath.DEFAULT_FLIP_DURATION_MS,
    showShadow: Boolean = size >= 34.dp,
    forcedAngleDegrees: Float? = null,
    reducedMotionOverride: Boolean? = null,
    stationary: Boolean = false,
    testTag: String = "jmb_3d_flip_loader",
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = LocalThemeController.current.isDarkTheme
    val motionEnabled = !stationary && (reducedMotionOverride ?: remember(context) { isSystemMotionEnabled(context) })

    val targetPx = remember(density.density, size) {
        (size.value * density.density * 1.5f).toInt().coerceIn(96, 384)
    }
    val officialBitmap: ImageBitmap? = remember(context, targetPx) {
        ImageUtils.loadOfficialLogoLoaderBitmap(context, maxDim = targetPx)?.asImageBitmap()
    }

    val rawAngle = if (forcedAngleDegrees != null) {
        forcedAngleDegrees
    } else if (!motionEnabled) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "jmb_3d_flip_transition")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = durationMillis.coerceAtLeast(600),
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "jmb_3d_flip_rotation_y",
        )
        animated
    }

    val frame = Jmb3DFlipMath.evaluate(rawAngle)
    val rimWidth = (size * 0.045f).coerceIn(1.2.dp, 4.dp)
    // Strong realistic perspective camera distance scaled by device density
    val cameraDistancePx = remember(density.density, size) {
        val baseFactor = if (size >= 56.dp) 12f else 10f
        baseFactor * density.density
    }

    Column(
        modifier = modifier
            .semantics {
                contentDescription = message ?: "Jamiah Muhammadia Badaria loading"
                flipRotationYDegrees = frame.angleDegrees
                flipRotationZDegrees = 0f
                flipIsBackFace = frame.isBackFace
                flipProjectedWidthFactor = frame.projectedWidthFactor
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle metallic gold edge-thickness sliver visible as the emblem approaches 75–90° / 255–285°
            if (frame.isEdgeSliver && size >= 24.dp) {
                Box(
                    modifier = Modifier
                        .size(width = (size * 0.085f).coerceAtLeast(3.dp), height = size * 0.96f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    JmbDeepGold.copy(alpha = frame.edgeRimAlpha),
                                    JmbBrightGold.copy(alpha = frame.edgeRimAlpha),
                                    JmbMetallicGold.copy(alpha = frame.edgeRimAlpha),
                                    JmbDeepGold.copy(alpha = frame.edgeRimAlpha),
                                )
                            )
                        )
                )
            }

            // Genuine 3D Y-axis rotating emblem surface (rotationZ is strictly 0f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = frame.angleDegrees
                        rotationZ = 0f
                        cameraDistance = cameraDistancePx
                        // Backface pre-mirror so the opposite-facing emblem reads naturally, never reversed
                        scaleX = if (frame.isBackFace) -1f else 1f
                        shadowElevation = if (showShadow) (6.dp.toPx() * frame.projectedWidthFactor) else 0f
                        shape = CircleShape
                        clip = true
                    }
                    .background(if (frame.isBackFace) JmbBackTint else PureWhite)
                    .drawWithContent {
                        drawContent()

                        // Realistic directional shading as the emblem turns away from light
                        if (frame.shadeAlpha > 0.01f) {
                            drawCircle(
                                color = JmbRoyalNavy.copy(alpha = frame.shadeAlpha),
                            )
                        }

                        // Subtle metallic sheen sweeping across the coin face during flip
                        if (frame.sheenAlpha > 0.02f) {
                            val centerX = this.size.width * (0.5f + frame.sheenOffset * 0.42f)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        JmbBrightGold.copy(alpha = frame.sheenAlpha * 0.72f),
                                        PureWhite.copy(alpha = frame.sheenAlpha),
                                        Color.Transparent,
                                    ),
                                    start = Offset(centerX - this.size.width * 0.28f, 0f),
                                    end = Offset(centerX + this.size.width * 0.28f, this.size.height),
                                )
                            )
                        }

                        // Metallic gold circular rim bevel (slightly warmer on back side for realistic depth)
                        val strokePx = rimWidth.toPx()
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = if (frame.isBackFace) {
                                    listOf(JmbDeepGold, JmbMetallicGold, JmbBrightGold, JmbDeepGold, JmbMetallicGold, JmbDeepGold)
                                } else {
                                    listOf(JmbMetallicGold, JmbBrightGold, JmbDeepGold, JmbMetallicGold, JmbBrightGold, JmbMetallicGold)
                                }
                            ),
                            radius = (this.size.minDimension - strokePx) / 2f,
                            style = Stroke(width = strokePx),
                        )
                    }
                    .testTag("${testTag}_surface"),
                contentAlignment = Alignment.Center,
            ) {
                val logoModifier = Modifier
                    .fillMaxSize()
                    .padding(rimWidth * 0.65f)
                    .clip(CircleShape)

                if (officialBitmap != null) {
                    Image(
                        bitmap = officialBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.High,
                        alpha = if (frame.isBackFace) 0.90f else 1f,
                        modifier = logoModifier,
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.logo_jamiah_official),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alpha = if (frame.isBackFace) 0.90f else 1f,
                        modifier = logoModifier,
                    )
                }

                // Subtle antique navy/gold vignette on the reverse side for authentic coin-back contrast
                if (frame.isBackFace) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        JmbRoyalNavy.copy(alpha = 0.22f),
                                        JmbDeepGold.copy(alpha = 0.34f),
                                    )
                                )
                            )
                            .border(
                                width = (rimWidth * 0.55f).coerceAtLeast(1.dp),
                                color = JmbBrightGold.copy(alpha = 0.55f),
                                shape = CircleShape,
                            )
                    )
                }
            }
        }

        // Dynamic elliptical ground shadow that compresses edge-on as the emblem flips
        if (showShadow) {
            Spacer(Modifier.height((size * 0.11f).coerceIn(5.dp, 12.dp)))
            Canvas(
                modifier = Modifier
                    .width(size * 0.72f)
                    .height((size * 0.12f).coerceIn(6.dp, 11.dp))
            ) {
                val shadowColor = if (isDark) {
                    Color.Black.copy(alpha = 0.45f)
                } else {
                    JmbRoyalNavy.copy(alpha = 0.22f)
                }
                val scaledW = this.size.width * frame.shadowWidthFactor
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(shadowColor, Color.Transparent),
                        center = Offset(this.size.width / 2f, this.size.height / 2f),
                        radius = (scaledW / 2f).coerceAtLeast(2f),
                    ),
                    topLeft = Offset((this.size.width - scaledW) / 2f, 0f),
                    size = androidx.compose.ui.geometry.Size(scaledW, this.size.height),
                )
            }
        }

        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0A2240),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Subtle, blocking royal-navy frosted overlay displaying the genuine 3D flipping JMB emblem.
 * Consumes stray taps underneath without ripples or debug indicators to prevent duplicate submits.
 */
@Composable
fun JmbPremiumLoadingOverlay(
    visible: Boolean,
    message: String = "Please wait...",
    subtitle: String? = null,
    stationary: Boolean = false,
    testTag: String = "jmb_3d_loading_overlay",
) {
    val isDark = LocalThemeController.current.isDarkTheme
    val safetyTimedOut = remember(visible) { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(visible) {
        if (visible) {
            kotlinx.coroutines.delay(20_000L)
            safetyTimedOut.value = true
        } else {
            safetyTimedOut.value = false
        }
    }
    AnimatedVisibility(
        visible = visible && !safetyTimedOut.value,
        enter = fadeIn(animationSpec = tween(140)),
        exit = fadeOut(animationSpec = tween(120)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF071630).copy(alpha = 0.62f),
                            Color(0xFF040D1E).copy(alpha = 0.78f),
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(min = 210.dp, max = 320.dp),
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) Color(0xFF0E213F).copy(alpha = 0.96f) else PureWhite.copy(alpha = 0.97f),
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            JmbDeepGold.copy(alpha = 0.75f),
                            JmbBrightGold.copy(alpha = 0.90f),
                            JmbMetallicGold.copy(alpha = 0.75f),
                        )
                    )
                ),
                shadowElevation = 14.dp,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Jmb3DFlipLogoLoader(
                        size = 86.dp,
                        message = message.ifBlank { null },
                        stationary = stationary,
                        testTag = "${testTag}_emblem",
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFA7BBD4) else Color(0xFF475569),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
