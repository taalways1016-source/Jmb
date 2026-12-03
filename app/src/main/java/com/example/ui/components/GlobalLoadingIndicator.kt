package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Global loading indicator displaying:
 * 1. Main Jamiah Muhammadia Badaria crest completely stationary (static)
 * 2. Small madrasah logo globe icon directly below moving along one axis (never circular orbit or coin flip).
 */
@Composable
fun RotatingOfficialLogoLoader(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    message: String? = null,
    testTag: String = "rotating_logo_loader",
) {
    Column(
        modifier = modifier.testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (size >= 36.dp) {
            Image(
                painter = painterResource(id = R.drawable.logo_jamiah_official),
                contentDescription = message ?: "Loading",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .testTag("${testTag}_main_static")
            )
            Spacer(Modifier.height(10.dp))
            MadrasahGlobeMiniIcon(
                globeSize = (size * 0.48f).coerceIn(26.dp, 42.dp),
                testTag = "${testTag}_globe_mini"
            )
        } else {
            MadrasahGlobeMiniIcon(
                globeSize = size,
                testTag = "${testTag}_globe_mini"
            )
        }
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Full-screen dimmed loading overlay for async mutations and transitions.
 * Displays at most one centered rotating logo overlay and dismisses immediately once [visible] becomes false.
 */
@Composable
fun GlobalLogoLoadingOverlay(
    visible: Boolean,
    message: String = "Processing...",
    testTag: String = "global_logo_loading_overlay",
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(150)),
        exit = fadeOut(animationSpec = tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RotatingOfficialLogoLoader(
                        size = 76.dp,
                        message = message,
                        testTag = "${testTag}_emblem"
                    )
                }
            }
        }
    }
}
