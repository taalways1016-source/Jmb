package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusPresent

/**
 * Universal Action System for Jamiah Muhammadia Badaria (JMB).
 * Consistent Material Rounded icons, refined blue-based tonal badges,
 * balanced proportions, and strict 48.dp touch targets with instant tap response.
 */
object ActionTokens {
    val TouchTargetMin: Dp = 48.dp
    val VisualBadgeSize: Dp = 38.dp
    val IconStandard: Dp = 20.dp
    val IconSmall: Dp = 18.dp
    val IconMicro: Dp = 15.dp
    val ActionCornerRadius: Dp = 12.dp
    val AvatarSizeStandard: Dp = 72.dp
    val AvatarSizeCompact: Dp = 56.dp
}

@Composable
private fun TonalActionIconBadge(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(ActionTokens.TouchTargetMin)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = tint,
            disabledContentColor = tint.copy(alpha = 0.38f)
        )
    ) {
        Surface(
            shape = RoundedCornerShape(ActionTokens.ActionCornerRadius),
            color = if (enabled) containerColor else containerColor.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.3f)),
            modifier = Modifier.size(ActionTokens.VisualBadgeSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                    modifier = Modifier.size(ActionTokens.IconStandard)
                )
            }
        }
    }
}

@Composable
fun UniversalEditIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_edit_button",
    enabled: Boolean = true,
) {
    TonalActionIconBadge(
        icon = Icons.Rounded.Edit,
        contentDescription = "Edit",
        tint = BlueSemantic.cyanAccent,
        containerColor = BlueSemantic.cyanTint.copy(alpha = 0.6f),
        borderColor = BlueSemantic.cyanBorder.copy(alpha = 0.75f),
        onClick = onClick,
        modifier = modifier,
        testTag = testTag,
        enabled = enabled,
    )
}

@Composable
fun UniversalDeleteIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_delete_button",
    enabled: Boolean = true,
) {
    val errorColor = MaterialTheme.colorScheme.error
    TonalActionIconBadge(
        icon = Icons.Rounded.DeleteOutline,
        contentDescription = "Delete",
        tint = errorColor,
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
        borderColor = errorColor.copy(alpha = 0.35f),
        onClick = onClick,
        modifier = modifier,
        testTag = testTag,
        enabled = enabled,
    )
}

@Composable
fun UniversalViewIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_view_button",
    enabled: Boolean = true,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    TonalActionIconBadge(
        icon = Icons.Rounded.Visibility,
        contentDescription = "View Details",
        tint = primaryColor,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        borderColor = BlueSemantic.border,
        onClick = onClick,
        modifier = modifier,
        testTag = testTag,
        enabled = enabled,
    )
}

@Composable
fun UniversalCopyIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_copy_button",
    contentDescription: String = "Copy",
) {
    TonalActionIconBadge(
        icon = Icons.Rounded.ContentCopy,
        contentDescription = contentDescription,
        tint = BlueSemantic.cyanAccent,
        containerColor = BlueSemantic.cyanTint.copy(alpha = 0.5f),
        borderColor = BlueSemantic.cyanBorder.copy(alpha = 0.6f),
        onClick = onClick,
        modifier = modifier,
        testTag = testTag,
    )
}

@Composable
fun UniversalCloseIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_close_button",
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(ActionTokens.TouchTargetMin)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(ActionTokens.IconStandard)
        )
    }
}

@Composable
fun UniversalDownloadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_download_button",
    enabled: Boolean = true,
) {
    TonalActionIconBadge(
        icon = Icons.Rounded.Download,
        contentDescription = "Download Document",
        tint = BlueSemantic.cyanAccent,
        containerColor = BlueSemantic.cyanTint.copy(alpha = 0.55f),
        borderColor = BlueSemantic.cyanBorder.copy(alpha = 0.65f),
        onClick = onClick,
        modifier = modifier,
        testTag = testTag,
        enabled = enabled,
    )
}

@Composable
fun UniversalUploadIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "action_upload_button",
    enabled: Boolean = true,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    TonalActionIconBadge(
        icon = Icons.Rounded.CloudUpload,
        contentDescription = "Upload Document",
        tint = primaryColor,
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        borderColor = primaryColor.copy(alpha = 0.35f),
        onClick = onClick,
        modifier = modifier,
        testTag = testTag,
        enabled = enabled,
    )
}

@Composable
fun UniversalStudentActionGroup(
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    studentId: String = "",
    distributeEvenly: Boolean = false,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = if (distributeEvenly) Arrangement.SpaceEvenly else Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UniversalViewIconButton(
            onClick = onView,
            modifier = if (distributeEvenly) Modifier.weight(1f) else Modifier,
            testTag = "view_student_btn_${studentId.ifBlank { "item" }}"
        )
        UniversalEditIconButton(
            onClick = onEdit,
            modifier = if (distributeEvenly) Modifier.weight(1f) else Modifier,
            testTag = "edit_student_btn_${studentId.ifBlank { "item" }}"
        )
        UniversalDeleteIconButton(
            onClick = onDelete,
            modifier = if (distributeEvenly) Modifier.weight(1f) else Modifier,
            testTag = "delete_student_btn_${studentId.ifBlank { "item" }}"
        )
    }
}

@Composable
fun UniversalActionButton(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    testTag: String = "",
) {
    val appliedModifier = modifier
        .heightIn(min = ActionTokens.TouchTargetMin)
        .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)

    if (isPrimary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(ActionTokens.ActionCornerRadius),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 1.dp,
                pressedElevation = 0.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = PureWhite,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = appliedModifier
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(ActionTokens.IconSmall))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(ActionTokens.ActionCornerRadius),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.85f else 0.35f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = appliedModifier
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(ActionTokens.IconSmall))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UniversalDocumentProgressBar(
    completionPercent: Int,
    uploadedCount: Int,
    missingCount: Int,
    modifier: Modifier = Modifier,
) {
    val displayPercent = if (uploadedCount > 0 && completionPercent == 0) 25 else completionPercent.coerceIn(0, 100)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = BlueSemantic.cyanAccent,
                    modifier = Modifier.size(ActionTokens.IconSmall)
                )
                Text(
                    text = "Documents: $displayPercent%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "$uploadedCount uploaded • $missingCount missing",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { (displayPercent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = if (displayPercent >= 100) StatusPresent else BlueSemantic.cyanAccent,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}
