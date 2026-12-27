package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.data.model.StudentIdCardHelper
import com.example.util.ImageUtils
import com.example.util.StudentDocumentFileHelper
import com.example.util.StudentIdCardPdfAndQrHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private val CardNavyDeep = Color(0xFF0A244D)
private val CardNavyMid = Color(0xFF0F3B7A)
private val CardCyan = Color(0xFF0097B2)
private val CardCyanLight = Color(0xFFE0F7FA)
private val CardGold = Color(0xFFC5962B)
private val CardGoldSoft = Color(0xFFF9EBC8)
private val CardGreen = Color(0xFF0E7A4B)
private val CardRed = Color(0xFFB3261E)
private val CardAmber = Color(0xFFB26A00)

/**
 * Exact CR80 (85.6 mm x 54 mm landscape) Digital Student ID Card composable.
 * Preserves aspect ratio across every phone/tablet size and never stretches or crops the
 * official Jamiah logo or student photograph.
 */
@Composable
fun DigitalStudentIdCardView(
    card: StudentIdCard,
    showBack: Boolean,
    modifier: Modifier = Modifier,
) {
    val qrPayload = card.verificationUrl.ifBlank { card.qrToken }
    val qrBitmap: Bitmap? by produceState<Bitmap?>(initialValue = null, key1 = qrPayload) {
        value = withContext(Dispatchers.Default) {
            runCatching {
                StudentIdCardPdfAndQrHelper.generateQrBitmap(qrPayload, sizePx = 320)
            }.getOrNull()
        }
    }
    val photoBitmap: Bitmap? by produceState<Bitmap?>(initialValue = null, key1 = card.photoBase64) {
        value = if (card.photoBase64.isNotBlank()) {
            withContext(Dispatchers.Default) {
                runCatching { ImageUtils.decodeBase64Scaled(card.photoBase64, 360) }.getOrNull()
            }
        } else {
            null
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(StudentIdCardConstants.CR80_ASPECT_RATIO)
            .testTag("cr80_student_id_card"),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        border = BorderStroke(1.5.dp, CardNavyDeep.copy(alpha = 0.28f)),
    ) {
        AnimatedContent(
            targetState = showBack,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "id_card_flip",
        ) { isBack ->
            if (isBack) {
                IdCardBackContent(card = card, qrBitmap = qrBitmap)
            } else {
                IdCardFrontContent(card = card, photoBitmap = photoBitmap, qrBitmap = qrBitmap)
            }
        }
    }
}

@Composable
private fun IdCardFrontContent(
    card: StudentIdCard,
    photoBitmap: Bitmap?,
    qrBitmap: Bitmap?,
) {
    val statusBadgeColor = when (card.status.uppercase()) {
        StudentIdCardConstants.STATUS_ACTIVE -> CardGreen
        StudentIdCardConstants.STATUS_REVOKED -> CardRed
        else -> CardAmber
    }
    val statusText = StudentIdCardHelper.normalizeStatusLabel(card.status)

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // Subtle geometric watermark
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.80f, size.height * 0.58f)
            drawCircle(
                color = CardCyan.copy(alpha = 0.06f),
                radius = size.minDimension * 0.34f,
                center = center,
                style = Stroke(width = 1.5f)
            )
            drawCircle(
                color = CardCyan.copy(alpha = 0.05f),
                radius = size.minDimension * 0.45f,
                center = center,
                style = Stroke(width = 1.2f)
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Header strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(CardNavyDeep, CardNavyMid, CardCyan)))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White)
                        .border(1.dp, CardGold, RoundedCornerShape(7.dp))
                        .padding(2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val idCtx = androidx.compose.ui.platform.LocalContext.current
                    val idLogoBmp = remember(idCtx) { com.example.util.ImageUtils.loadOfficialLogoBitmap(idCtx) }
                    if (idLogoBmp != null) {
                        Image(
                            bitmap = idLogoBmp.asImageBitmap(),
                            contentDescription = "Jamiah Muhammadia Badaria Official Logo",
                            contentScale = ContentScale.Fit,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.logo_jamiah_official),
                            contentDescription = "Jamiah Muhammadia Badaria Official Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JAMIAH MUHAMMADIA BADARIA",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "DIGITAL STUDENT ID  •  ${card.academicSession}",
                        color = CardGoldSoft,
                        fontSize = 7.5.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(CardGold))

            // Main body
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Student photo + status pill (Fit ensures zero distortion/cropping)
                Column(
                    modifier = Modifier.width(68.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardCyanLight.copy(alpha = 0.45f))
                            .border(1.2.dp, CardNavyMid.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            photoBitmap != null -> Image(
                                bitmap = photoBitmap.asImageBitmap(),
                                contentDescription = "Photo of ${card.fullName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            card.photoUrl.isNotBlank() -> AsyncImage(
                                model = card.photoUrl,
                                contentDescription = "Photo of ${card.fullName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            else -> Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(CardNavyMid.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = card.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                        color = CardNavyDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("PHOTO", fontSize = 6.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = statusBadgeColor,
                        shape = RoundedCornerShape(5.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = statusText,
                            color = Color.White,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 2.dp),
                            maxLines = 1,
                        )
                    }
                }

                // Identity fields
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column {
                        Text("STUDENT NAME", fontSize = 6.2.sp, color = CardCyan, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
                        Text(
                            text = card.fullName.ifBlank { "Student Name" },
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            color = CardNavyDeep,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CardMiniField("FATHER'S NAME", card.fatherName.ifBlank { "—" })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CardMiniField("ROLL NO.", card.rollNumber.ifBlank { "—" }, modifier = Modifier.weight(1f))
                        CardMiniField("CLASS", card.className.ifBlank { "—" }, modifier = Modifier.weight(1.2f))
                    }
                    CardMiniField("STUDENT ID", card.studentId.take(18).ifBlank { "—" })
                }

                // Compact QR block
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(1.dp, CardCyan, RoundedCornerShape(6.dp))
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Unique verification QR code for ${card.fullName}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = CardNavyDeep, modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("SCAN TO VERIFY", fontSize = 5.5.sp, color = CardNavyMid, fontWeight = FontWeight.Bold)
                }
            }

            // Bottom strip
            Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(CardGold))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardNavyDeep)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Ilm, Amal, Islah  •  85.6 × 54 mm (CR80)",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 6.5.sp,
                    maxLines = 1,
                )
                Text("FRONT", color = CardGoldSoft, fontSize = 6.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IdCardBackContent(
    card: StudentIdCard,
    qrBitmap: Bitmap?,
) {
    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(CardNavyDeep, CardCyan)))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "VERIFICATION & GUIDELINES",
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Serif,
            )
            Text(
                text = card.academicSession,
                color = CardGoldSoft,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(CardGold))

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.2.dp, CardNavyMid, RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code for ${card.fullName}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = CardNavyDeep, modifier = Modifier.size(48.dp))
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Ref: ${card.qrToken.take(10)}…",
                    fontSize = 6.5.sp,
                    color = CardNavyMid,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val idBackCtx = androidx.compose.ui.platform.LocalContext.current
                    val idBackLogoBmp = remember(idBackCtx) { com.example.util.ImageUtils.loadOfficialLogoBitmap(idBackCtx) }
                    if (idBackLogoBmp != null) {
                        Image(
                            bitmap = idBackLogoBmp.asImageBitmap(),
                            contentDescription = "Jamiah Official Logo",
                            contentScale = ContentScale.Fit,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                            modifier = Modifier.size(26.dp),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.logo_jamiah_official),
                            contentDescription = "Jamiah Official Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = "Jamiah Muhammadia Badaria",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CardNavyDeep,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "• Strictly non-transferable; valid only while active.\n• Public QR scan verifies live status without private data.\n• Present during exams & official campus checks.\n• If found, return to Jamiah administration office.",
                    fontSize = 7.sp,
                    lineHeight = 9.8.sp,
                    color = Color(0xFF334155),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.img_principal_signature),
                            contentDescription = "Principal Signature",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(18.dp).width(68.dp),
                        )
                        Box(modifier = Modifier.width(72.dp).height(0.8.dp).background(CardNavyDeep))
                        Text("Principal", fontSize = 6.sp, color = CardNavyDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(CardGold))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardNavyDeep)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = card.verificationUrl,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("BACK", color = CardGoldSoft, fontSize = 6.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CardMiniField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, fontSize = 5.8.sp, color = CardCyan, fontWeight = FontWeight.Bold, lineHeight = 6.5.sp)
        Text(
            text = value,
            fontSize = 8.4.sp,
            lineHeight = 10.sp,
            color = CardNavyDeep,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Compact inline preview for an admin-uploaded custom ID card (image or first page of PDF).
 * Never crops, stretches, or substitutes a template card.
 */
@Composable
fun UploadedCardThumbnailPreview(
    card: StudentIdCard,
    onLoadUploadedCardBytes: (suspend (StudentIdCard) -> Result<ByteArray>)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath) {
        mutableStateOf(onLoadUploadedCardBytes != null)
    }
    var errorMsg by remember(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath) { mutableStateOf<String?>(null) }

    LaunchedEffect(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath) {
        if (onLoadUploadedCardBytes == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMsg = null
        try {
            val bytesRes = withTimeout(20_000L) { onLoadUploadedCardBytes(card) }
            bytesRes.onSuccess { bytes ->
                val rendered = withContext(Dispatchers.IO) {
                    if (card.isUploadedPdf) {
                        StudentDocumentFileHelper.renderPdfPage(context, bytes, pageIndex = 0, targetWidthPx = 960)?.bitmap
                    } else {
                        StudentDocumentFileHelper.decodeImageBitmap(bytes, maxDim = 1600)
                    }
                }
                if (rendered != null) {
                    bitmap = rendered
                } else {
                    errorMsg = "Unable to decode uploaded ID card preview."
                }
            }.onFailure { err ->
                errorMsg = err.message ?: "Unable to load ID card file."
            }
        } catch (_: TimeoutCancellationException) {
            errorMsg = "Loading ID card timed out. Please check your connection and retry."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            errorMsg = e.message ?: "Unable to load ID card preview."
        } finally {
            isLoading = false
        }
    }

    val naturalRatio = remember(bitmap) {
        val bmp = bitmap
        if (bmp != null && bmp.width > 0 && bmp.height > 0) {
            (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.45f, 2.4f)
        } else {
            StudentIdCardConstants.CR80_ASPECT_RATIO
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(naturalRatio)
            .testTag("uploaded_id_card_preview"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.2.dp, CardCyan.copy(alpha = 0.55f)),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val bmp = bitmap
            when {
                bmp != null -> Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Uploaded ID card for ${card.fullName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                !card.isUploadedPdf && card.uploadedCardUrl.isNotBlank() && errorMsg == null && !isLoading -> AsyncImage(
                    model = card.uploadedCardUrl,
                    contentDescription = "Uploaded ID card for ${card.fullName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                isLoading -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(color = CardCyan, modifier = Modifier.size(28.dp))
                    Text(
                        text = "Loading issued ID card...",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardNavyDeep,
                    )
                }
                else -> Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (card.isUploadedPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (errorMsg != null) CardRed else CardNavyMid,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = errorMsg ?: (card.uploadedCardFileName.ifBlank { "Uploaded ID Card" }),
                        style = MaterialTheme.typography.bodySmall,
                        color = CardNavyDeep,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Full interactive viewer for an admin-uploaded custom student ID card (image or multi-page PDF).
 * Preserves the exact uploaded dimensions and design with zoom & page navigation.
 */
@Composable
fun UploadedStudentIdCardViewer(
    card: StudentIdCard,
    onLoadUploadedCardBytes: (suspend (StudentIdCard) -> Result<ByteArray>)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var reloadNonce by remember { mutableIntStateOf(0) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(1) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var rawBytes by remember(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath) {
        mutableStateOf<ByteArray?>(null)
    }
    var bitmap by remember(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath) {
        mutableStateOf<Bitmap?>(null)
    }
    var naturalWidth by remember { mutableIntStateOf(0) }
    var naturalHeight by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(card.id, card.uploadedCardUrl, card.uploadedCardStoragePath, pageIndex, reloadNonce) {
        if (onLoadUploadedCardBytes == null) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMsg = null
        try {
            val bytes = rawBytes ?: withTimeout(20_000L) {
                onLoadUploadedCardBytes(card)
            }.getOrElse { err ->
                errorMsg = err.message ?: "Unable to load uploaded ID card."
                return@LaunchedEffect
            }.also { rawBytes = it }

            withContext(Dispatchers.IO) {
                if (card.isUploadedPdf) {
                    val rendered = StudentDocumentFileHelper.renderPdfPage(context, bytes, pageIndex, targetWidthPx = 1240)
                    bitmap = rendered?.bitmap
                    totalPages = (rendered?.pageCount ?: 1).coerceAtLeast(1)
                    naturalWidth = rendered?.pageWidthPt ?: 0
                    naturalHeight = rendered?.pageHeightPt ?: 0
                    if (rendered == null) errorMsg = "Unable to render uploaded ID card PDF."
                } else {
                    val bmp = StudentDocumentFileHelper.decodeImageBitmap(bytes, maxDim = 2048)
                    bitmap = bmp
                    totalPages = 1
                    naturalWidth = bmp?.width ?: 0
                    naturalHeight = bmp?.height ?: 0
                    if (bmp == null) errorMsg = "Unable to decode uploaded ID card image."
                }
            }
        } catch (_: TimeoutCancellationException) {
            errorMsg = "Loading ID card timed out. Please check your internet connection and tap Retry."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            errorMsg = e.message ?: "Unable to load uploaded ID card."
        } finally {
            isLoading = false
        }
    }

    val aspectRatio = remember(bitmap, naturalWidth, naturalHeight) {
        val bmp = bitmap
        when {
            bmp != null && bmp.width > 0 && bmp.height > 0 ->
                (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.35f, 3f)
            naturalWidth > 0 && naturalHeight > 0 ->
                (naturalWidth.toFloat() / naturalHeight.toFloat()).coerceIn(0.35f, 3f)
            else -> StudentIdCardConstants.CR80_ASPECT_RATIO
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("uploaded_id_card_full_viewer"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .heightIn(min = 180.dp, max = 460.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.5.dp, CardCyan.copy(alpha = 0.65f)),
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = bitmap
                when {
                    isLoading -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(color = CardCyan)
                        Text(
                            text = "Loading issued ID card...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    errorMsg != null -> Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CardRed, modifier = Modifier.size(36.dp))
                        Text(
                            text = errorMsg!!,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                        OutlinedButton(
                            onClick = {
                                rawBytes = null
                                reloadNonce++
                            },
                            modifier = Modifier.testTag("retry_load_uploaded_card_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", color = Color.White)
                        }
                    }
                    bmp != null -> Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Official uploaded ID card for ${card.fullName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                            }
                            .testTag("uploaded_id_card_rendered_image"),
                    )
                    !card.isUploadedPdf && card.uploadedCardUrl.isNotBlank() -> AsyncImage(
                        model = card.uploadedCardUrl,
                        contentDescription = "Official uploaded ID card for ${card.fullName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                            },
                    )
                }
            }
        }

        // Metadata, zoom, and PDF page controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = buildString {
                    append(card.uploadedCardFileName.ifBlank { if (card.isUploadedPdf) "ID_Card.pdf" else "ID_Card.jpg" })
                    if (card.uploadedCardSizeBytes > 0) {
                        append(" • ")
                        append(StudentDocumentDefaults.formatFileSize(card.uploadedCardSizeBytes))
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF475569),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (card.isUploadedPdf && totalPages > 1) {
                    IconButton(
                        enabled = pageIndex > 0,
                        onClick = { pageIndex-- },
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                    }
                    Text(
                        text = "${pageIndex + 1}/$totalPages",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        enabled = pageIndex + 1 < totalPages,
                        onClick = { pageIndex++ },
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                    }
                }
                IconButton(
                    enabled = zoomScale > 1.05f,
                    onClick = { zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f) },
                ) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                }
                IconButton(
                    enabled = zoomScale < 2.95f,
                    onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(3f) },
                ) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                }
            }
        }
    }
}

@Composable
fun DigitalIdCardPreviewDialog(
    card: StudentIdCard,
    onDismiss: () -> Unit,
    onOpenVerificationPreview: ((String) -> Unit)? = null,
    onLoadUploadedCardBytes: (suspend (StudentIdCard) -> Result<ByteArray>)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showBack by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(22.dp))
                .testTag("digital_id_card_preview_dialog"),
            color = Color(0xFFF8FAFC),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (card.hasUploadedCardFile) "Issued Student ID Card" else "Digital Student ID Card",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CardNavyDeep,
                        )
                        Text(
                            text = if (card.hasUploadedCardFile) {
                                "${card.fullName} • Roll ${card.rollNumber} • ${card.academicSession}"
                            } else {
                                "CR80 Landscape • 85.6 × 54 mm • ${card.academicSession}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_id_card_dialog")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close ID card preview")
                    }
                }

                if (card.hasUploadedCardFile) {
                    UploadedStudentIdCardViewer(
                        card = card,
                        onLoadUploadedCardBytes = onLoadUploadedCardBytes,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isExporting) return@Button
                                isExporting = true
                                scope.launch {
                                    val loader = onLoadUploadedCardBytes
                                    val res = if (loader != null) {
                                        loader(card).mapCatching { bytes ->
                                            withContext(Dispatchers.IO) {
                                                StudentDocumentFileHelper.exportStudentIdCardFileToDownloads(context, card, bytes).getOrThrow()
                                            }
                                        }
                                    } else {
                                        Result.failure(IllegalStateException("File downloader is unavailable."))
                                    }
                                    isExporting = false
                                    res.onSuccess {
                                        Toast.makeText(context, "ID Card saved to Downloads/JamiahBadaria/IDCards.", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Download failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isExporting && onLoadUploadedCardBytes != null,
                            colors = ButtonDefaults.buttonColors(containerColor = CardNavyDeep),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("download_uploaded_id_card_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isExporting) "Saving..." else "Download Card")
                        }

                        OutlinedButton(
                            onClick = {
                                if (isExporting) return@OutlinedButton
                                isExporting = true
                                scope.launch {
                                    val loader = onLoadUploadedCardBytes
                                    val res = if (loader != null) {
                                        loader(card).mapCatching { bytes ->
                                            withContext(Dispatchers.IO) {
                                                StudentDocumentFileHelper.openDocumentWithExternalApp(
                                                    context = context,
                                                    fileName = card.uploadedCardFileName.ifBlank { "id_card" },
                                                    mimeType = card.uploadedCardMimeType,
                                                    bytes = bytes,
                                                ).getOrThrow()
                                            }
                                        }
                                    } else {
                                        Result.failure(IllegalStateException("Viewer is unavailable."))
                                    }
                                    isExporting = false
                                    res.onFailure {
                                        Toast.makeText(context, it.message ?: "No external viewer available.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isExporting && onLoadUploadedCardBytes != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("open_uploaded_id_card_external_button"),
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open / Share")
                        }
                    }

                    if (onOpenVerificationPreview != null && card.qrToken.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenVerificationPreview(card.qrToken) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("preview_public_verify_button"),
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify Public QR Record")
                        }
                    }
                } else {
                    DigitalStudentIdCardView(card = card, showBack = showBack)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showBack = !showBack },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("flip_id_card_button"),
                        ) {
                            Icon(Icons.Rounded.FlipCameraAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showBack) "View Front" else "View Back")
                        }
                        if (onOpenVerificationPreview != null) {
                            OutlinedButton(
                                onClick = { onOpenVerificationPreview(card.qrToken) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("preview_public_verify_button"),
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify Page")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (isExporting) return@Button
                                isExporting = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        StudentIdCardPdfAndQrHelper.exportCardPdf(context, card, share = true)
                                    }
                                    isExporting = false
                                    res.onSuccess {
                                        Toast.makeText(context, "CR80 ID Card PDF saved to Downloads/JamiahBadaria.", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "PDF export failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(containerColor = CardNavyDeep),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("download_id_card_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF")
                        }
                        Button(
                            onClick = {
                                if (isExporting) return@Button
                                isExporting = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        StudentIdCardPdfAndQrHelper.exportCardPng(context, card, share = true)
                                    }
                                    isExporting = false
                                    res.onSuccess {
                                        Toast.makeText(context, "ID Card PNG saved to Downloads/JamiahBadaria.", Toast.LENGTH_SHORT).show()
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "Image export failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(containerColor = CardCyan),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("download_id_card_png_button"),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Image")
                        }
                        Button(
                            onClick = {
                                StudentIdCardPdfAndQrHelper.printCardAtCr80Size(context, card)
                                    .onFailure {
                                        Toast.makeText(context, it.message ?: "Unable to start CR80 print job.", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            enabled = !isExporting,
                            colors = ButtonDefaults.buttonColors(containerColor = CardGold),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("print_id_card_button"),
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print")
                        }
                    }
                }
            }
        }
    }
}
