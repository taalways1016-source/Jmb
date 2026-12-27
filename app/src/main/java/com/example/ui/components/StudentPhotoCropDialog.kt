package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DarkNavyBackground
import com.example.ui.theme.PaleBlue
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.UrduNastaliqFamily
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

enum class CropAspect(val label: String, val ratioWtoH: Float) {
    SQUARE_1_1("1:1 Passport", 1.0f),
    PORTRAIT_3_4("3:4 Student ID", 0.75f),
    FREE("Free", 0f)
}

/**
 * High-precision, touch-friendly image cropper dialog for student profile pictures.
 * Allows teachers to rotate, pan, pinch-zoom, and crop student photos to clean 1:1 or 3:4 portrait ratios.
 */
@Composable
fun StudentPhotoCropDialog(
    imageUri: Uri? = null,
    imageBase64: String? = null,
    onDismiss: () -> Unit,
    onPhotoCropped: (base64Result: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isApplying by remember { mutableStateOf(false) }

    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedAspect by remember { mutableStateOf(CropAspect.SQUARE_1_1) }

    LaunchedEffect(imageUri, imageBase64) {
        isLoading = true
        errorMessage = null
        try {
            val bmp = kotlinx.coroutines.withTimeout(15_000L) {
                withContext(Dispatchers.IO) {
                    when {
                        imageUri != null -> ImageUtils.loadBitmapFromUri(context, imageUri, maxDim = 1200)
                        !imageBase64.isNullOrBlank() -> ImageUtils.decodeBase64Scaled(imageBase64, maxDim = 1200)
                        else -> null
                    }
                }
            }
            if (bmp != null) {
                sourceBitmap = bmp
            } else {
                errorMessage = "Could not load image for cropping."
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            errorMessage = "Image loading timed out. Please try selecting the photo again."
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            errorMessage = e.localizedMessage ?: "Failed to load image."
        } finally {
            isLoading = false
        }
    }

    Dialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .testTag("student_photo_crop_dialog"),
            color = PureWhite,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Crop,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Crop Student Photo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                            Text(
                                text = "طالب علم کی تصویر کاٹیں اور سیدھی کریں",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = UrduNastaliqFamily,
                                color = Color.Gray
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isApplying,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = PrimaryBlue)
                            Spacer(Modifier.height(10.dp))
                            Text("Loading student picture...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (errorMessage != null || sourceBitmap == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "No valid image found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = onDismiss) {
                                Text("Close")
                            }
                        }
                    }
                } else {
                    val rawBmp = sourceBitmap!!
                    // Crop Viewport with Gesture Canvas
                    var viewportSize by remember { mutableStateOf(Size.Zero) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DarkNavyBackground)
                            .border(1.dp, PaleBlue, RoundedCornerShape(14.dp))
                            .clipToBounds()
                            .pointerInput(rawBmp) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                    panOffset = Offset(
                                        x = panOffset.x + pan.x,
                                        y = panOffset.y + pan.y
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            viewportSize = size
                            val canvasW = size.width
                            val canvasH = size.height

                            // Determine crop box rect
                            val maxBoxDim = min(canvasW, canvasH) * 0.86f
                            val (boxW, boxH) = when (selectedAspect) {
                                CropAspect.SQUARE_1_1 -> Pair(maxBoxDim, maxBoxDim)
                                CropAspect.PORTRAIT_3_4 -> Pair(maxBoxDim * 0.75f, maxBoxDim)
                                CropAspect.FREE -> {
                                    val isRotated90 = (rotationDegrees % 180f != 0f)
                                    val bmpW = if (isRotated90) rawBmp.height else rawBmp.width
                                    val bmpH = if (isRotated90) rawBmp.width else rawBmp.height
                                    val r = min(maxBoxDim / bmpW, maxBoxDim / bmpH)
                                    Pair(bmpW * r, bmpH * r)
                                }
                            }

                            val cropRect = Rect(
                                left = (canvasW - boxW) / 2f,
                                top = (canvasH - boxH) / 2f,
                                right = (canvasW + boxW) / 2f,
                                bottom = (canvasH + boxH) / 2f
                            )

                            // Draw image with rotation, scale, and pan
                            val isRotated90 = (rotationDegrees % 180f != 0f)
                            val effBmpW = if (isRotated90) rawBmp.height.toFloat() else rawBmp.width.toFloat()
                            val effBmpH = if (isRotated90) rawBmp.width.toFloat() else rawBmp.height.toFloat()

                            // Base fit-to-crop-box scale
                            val baseScale = max(boxW / effBmpW, boxH / effBmpH)
                            val totalScale = baseScale * zoom

                            // Center of image
                            val imgCenterX = canvasW / 2f + panOffset.x
                            val imgCenterY = canvasH / 2f + panOffset.y

                            drawContext.canvas.save()
                            drawContext.canvas.translate(imgCenterX, imgCenterY)
                            drawContext.canvas.rotate(rotationDegrees)
                            drawContext.canvas.scale(totalScale, totalScale)

                            // Draw bitmap centered
                            val imageBitmap = rawBmp.asImageBitmap()
                            drawImage(
                                image = imageBitmap,
                                dstOffset = IntOffset((-rawBmp.width / 2f).toInt(), (-rawBmp.height / 2f).toInt()),
                                dstSize = IntSize(rawBmp.width, rawBmp.height)
                            )
                            drawContext.canvas.restore()

                            // Dimmed Mask outside the crop box
                            val pathOutside = Path().apply {
                                addRect(Rect(0f, 0f, canvasW, canvasH))
                            }
                            val pathCrop = Path().apply {
                                addRect(cropRect)
                            }

                            clipPath(pathCrop, clipOp = ClipOp.Difference) {
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    size = size
                                )
                            }

                            // Draw Rule-of-Thirds Grid inside crop box
                            val thirdW = boxW / 3f
                            val thirdH = boxH / 3f
                            val gridColor = PureWhite.copy(alpha = 0.35f)

                            drawLine(gridColor, Offset(cropRect.left + thirdW, cropRect.top), Offset(cropRect.left + thirdW, cropRect.bottom), strokeWidth = 1f)
                            drawLine(gridColor, Offset(cropRect.left + 2 * thirdW, cropRect.top), Offset(cropRect.left + 2 * thirdW, cropRect.bottom), strokeWidth = 1f)
                            drawLine(gridColor, Offset(cropRect.left, cropRect.top + thirdH), Offset(cropRect.right, cropRect.top + thirdH), strokeWidth = 1f)
                            drawLine(gridColor, Offset(cropRect.left, cropRect.top + 2 * thirdH), Offset(cropRect.right, cropRect.top + 2 * thirdH), strokeWidth = 1f)

                            // Draw Crop Frame Border & Corner Accents
                            drawRect(
                                color = SkyBlue,
                                topLeft = cropRect.topLeft,
                                size = cropRect.size,
                                style = Stroke(width = 2.dp.toPx())
                            )

                            // Corner accents
                            val cornerLen = 22.dp.toPx()
                            val cornerStroke = 4.dp.toPx()
                            val cornerColor = PureWhite

                            // Top-left
                            drawLine(cornerColor, Offset(cropRect.left, cropRect.top), Offset(cropRect.left + cornerLen, cropRect.top), cornerStroke)
                            drawLine(cornerColor, Offset(cropRect.left, cropRect.top), Offset(cropRect.left, cropRect.top + cornerLen), cornerStroke)
                            // Top-right
                            drawLine(cornerColor, Offset(cropRect.right, cropRect.top), Offset(cropRect.right - cornerLen, cropRect.top), cornerStroke)
                            drawLine(cornerColor, Offset(cropRect.right, cropRect.top), Offset(cropRect.right, cropRect.top + cornerLen), cornerStroke)
                            // Bottom-left
                            drawLine(cornerColor, Offset(cropRect.left, cropRect.bottom), Offset(cropRect.left + cornerLen, cropRect.bottom), cornerStroke)
                            drawLine(cornerColor, Offset(cropRect.left, cropRect.bottom), Offset(cropRect.left, cropRect.bottom - cornerLen), cornerStroke)
                            // Bottom-right
                            drawLine(cornerColor, Offset(cropRect.right, cropRect.bottom), Offset(cropRect.right - cornerLen, cropRect.bottom), cornerStroke)
                            drawLine(cornerColor, Offset(cropRect.right, cropRect.bottom), Offset(cropRect.right, cropRect.bottom - cornerLen), cornerStroke)
                        }
                    }

                    // Aspect Ratio Selector Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CropAspect.values().forEach { aspect ->
                            FilterChip(
                                selected = selectedAspect == aspect,
                                onClick = {
                                    selectedAspect = aspect
                                    zoom = 1f
                                    panOffset = Offset.Zero
                                },
                                label = { Text(aspect.label, style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AspectRatio,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PaleBlue,
                                    selectedLabelColor = PrimaryBlue
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    // Tool Controls: Rotate, Zoom In, Zoom Out, Reset
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = PaleBlue.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f },
                                modifier = Modifier.testTag("crop_rotate_btn")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90°", tint = PrimaryBlue)
                                    Text("Rotate", style = MaterialTheme.typography.labelSmall, color = PrimaryBlue)
                                }
                            }

                            IconButton(
                                onClick = { zoom = (zoom * 1.25f).coerceAtMost(5f) },
                                modifier = Modifier.testTag("crop_zoom_in_btn")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", tint = PrimaryBlue)
                                    Text("Zoom +", style = MaterialTheme.typography.labelSmall, color = PrimaryBlue)
                                }
                            }

                            IconButton(
                                onClick = { zoom = (zoom / 1.25f).coerceAtLeast(1f) },
                                modifier = Modifier.testTag("crop_zoom_out_btn")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", tint = PrimaryBlue)
                                    Text("Zoom -", style = MaterialTheme.typography.labelSmall, color = PrimaryBlue)
                                }
                            }

                            IconButton(
                                onClick = {
                                    zoom = 1f
                                    panOffset = Offset.Zero
                                    rotationDegrees = 0f
                                },
                                modifier = Modifier.testTag("crop_reset_btn")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset Crop", tint = Color.Gray)
                                    Text("Reset", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                }
                            }
                        }
                    }

                    // Action Buttons (Cancel / Apply Crop)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isApplying,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                if (sourceBitmap == null || isApplying) return@Button
                                isApplying = true
                                scope.launch(Dispatchers.Default) {
                                    val bmp = sourceBitmap!!
                                    val rotated = ImageUtils.rotateBitmap(bmp, rotationDegrees)

                                    val canvasW = if (viewportSize.width > 0) viewportSize.width else 600f
                                    val canvasH = if (viewportSize.height > 0) viewportSize.height else 600f

                                    val maxBoxDim = min(canvasW, canvasH) * 0.86f
                                    val (boxW, boxH) = when (selectedAspect) {
                                        CropAspect.SQUARE_1_1 -> Pair(maxBoxDim, maxBoxDim)
                                        CropAspect.PORTRAIT_3_4 -> Pair(maxBoxDim * 0.75f, maxBoxDim)
                                        CropAspect.FREE -> {
                                            val r = min(maxBoxDim / rotated.width, maxBoxDim / rotated.height)
                                            Pair(rotated.width * r, rotated.height * r)
                                        }
                                    }

                                    val baseScale = max(boxW / rotated.width.toFloat(), boxH / rotated.height.toFloat())
                                    val totalScale = baseScale * zoom

                                    // Display coordinates of crop box relative to displayed image:
                                    val cropLeftDisp = (canvasW - boxW) / 2f
                                    val cropTopDisp = (canvasH - boxH) / 2f

                                    val imgLeftDisp = (canvasW / 2f + panOffset.x) - (rotated.width * totalScale / 2f)
                                    val imgTopDisp = (canvasH / 2f + panOffset.y) - (rotated.height * totalScale / 2f)

                                    val normX = ((cropLeftDisp - imgLeftDisp) / (rotated.width * totalScale)).coerceIn(0f, 0.95f)
                                    val normY = ((cropTopDisp - imgTopDisp) / (rotated.height * totalScale)).coerceIn(0f, 0.95f)
                                    val normW = (boxW / (rotated.width * totalScale)).coerceIn(0.05f, 1f - normX)
                                    val normH = (boxH / (rotated.height * totalScale)).coerceIn(0.05f, 1f - normY)

                                    val targetDim = if (selectedAspect == CropAspect.PORTRAIT_3_4) 480 else 360
                                    val base64 = ImageUtils.cropAndProcessBitmap(
                                        source = rotated,
                                        rotationDegrees = 0f,
                                        normX = normX,
                                        normY = normY,
                                        normW = normW,
                                        normH = normH,
                                        targetDim = targetDim,
                                        quality = 82
                                    )

                                    withContext(Dispatchers.Main) {
                                        isApplying = false
                                        if (!base64.isNullOrBlank()) {
                                            onPhotoCropped(base64)
                                        }
                                        onDismiss()
                                    }
                                }
                            },
                            enabled = !isApplying,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .testTag("apply_crop_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                        ) {
                            if (isApplying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = PureWhite,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Saving...", color = PureWhite)
                            } else {
                                Icon(Icons.Default.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Apply Crop", color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
