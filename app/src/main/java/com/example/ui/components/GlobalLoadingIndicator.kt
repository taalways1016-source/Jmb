package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlueSemantic

/**
 * Global official logo loader powered by the genuine 3D Y-axis flipping JMB emblem.
 */
@Composable
fun RotatingOfficialLogoLoader(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    message: String? = null,
    stationary: Boolean = false,
    testTag: String = "rotating_logo_loader",
) {
    Jmb3DFlipLogoLoader(
        modifier = modifier,
        size = size,
        message = message,
        showShadow = size >= 34.dp,
        stationary = stationary,
        testTag = testTag,
    )
}

/**
 * Unobtrusive 2.5.dp top hairline progress indicator for lightweight background sync.
 * Never blocks taps or covers screen content.
 */
@Composable
fun SubtleSyncProgressBar(
    visible: Boolean,
    modifier: Modifier = Modifier,
    testTag: String = "subtle_sync_progress_bar",
) {
    if (visible) {
        LinearProgressIndicator(
            modifier = modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .testTag(testTag),
            color = BlueSemantic.cyanAccent,
            trackColor = Color.Transparent,
        )
    }
}

/**
 * Full-screen frosted royal-navy & metallic-gold loading overlay showing the animated
 * 3D Y-axis flipping JMB official emblem while blocking duplicate taps underneath.
 */
@Composable
fun GlobalLogoLoadingOverlay(
    visible: Boolean,
    message: String = "",
    subtitle: String? = null,
    stationary: Boolean = false,
    testTag: String = "global_logo_loading_overlay",
) {
    JmbPremiumLoadingOverlay(
        visible = visible,
        message = message,
        subtitle = subtitle,
        stationary = stationary,
        testTag = testTag,
    )
}
