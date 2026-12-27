package com.example.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DocumentPreviewKind
import com.example.data.model.DocumentUploadProgress
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.ui.theme.BlueSemantic
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusPresent
import com.example.util.PdfDocumentSession
import com.example.util.PdfPageSize
import com.example.util.StudentDocumentFileHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DocumentUploadProgressBanner(
    progress: DocumentUploadProgress?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = progress != null, modifier = modifier) {
        val state = progress ?: return@AnimatedVisibility
        val isError = !state.errorMessage.isNullOrBlank()
        val accentColor = when {
            isError -> MaterialTheme.colorScheme.error
            state.isCompleted -> StatusPresent
            else -> BlueSemantic.cyanAccent
        }
        val bgColor = when {
            isError -> MaterialTheme.colorScheme.errorContainer
            state.isCompleted -> BlueSemantic.presentBg
            else -> BlueSemantic.cyanTint
        }
        val borderColor = when {
            isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            state.isCompleted -> StatusPresent.copy(alpha = 0.45f)
            else -> BlueSemantic.cyanBorder
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = bgColor),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("document_upload_progress_banner")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isError -> Icons.Rounded.ErrorOutline
                            state.isCompleted -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.CloudUpload
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isError -> "Upload Failed • ${state.fileName}"
                                state.isCompleted -> "Uploaded Successfully"
                                else -> "Uploading ${state.fileName}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = state.errorMessage ?: state.phase,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.isCompleted || isError) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("dismiss_upload_progress_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss upload status")
                        }
                    } else {
                        Text(
                            text = "${state.percent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                    }
                }
                if (!state.isCompleted && !isError) {
                    LinearProgressIndicator(
                        progress = { state.fraction },
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "${StudentDocumentDefaults.formatFileSize(state.bytesTransferred)} / ${StudentDocumentDefaults.formatFileSize(state.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Full-featured in-app document viewer supporting:
 * - Continuous vertical scrolling PDF rendering (all pages top-to-bottom via PdfRenderer)
 * - High-DPI crisp page rendering with LRU memory cache
 * - Pinch-to-zoom, double-tap zoom, zoom in/out/reset controls
 * - Live current/total page indicator & page jump dialog
 * - Portrait & landscape responsive layout + fullscreen mode
 * - JPG, JPEG, PNG, WEBP image previews preserving natural aspect ratio
 * - Preview, Download, Share, and Open Externally actions
 */
@Composable
fun DocumentPreviewModal(
    doc: StudentDocument,
    onLoadBytes: suspend (StudentDocument) -> Result<ByteArray>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reloadTrigger by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var rawBytes by remember { mutableStateOf<ByteArray?>(null) }
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfSession by remember { mutableStateOf<PdfDocumentSession?>(null) }
    var naturalWidth by remember { mutableIntStateOf(0) }
    var naturalHeight by remember { mutableIntStateOf(0) }
    var isFullScreen by remember { mutableStateOf(false) }
    var showJumpPageDialog by remember { mutableStateOf(false) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    val pdfListState = rememberLazyListState()
    val totalPages = pdfSession?.pageCount ?: 1
    val currentPageIndex by remember {
        derivedStateOf {
            val layoutInfo = pdfListState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) 0
            else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { item ->
                    val itemCenter = item.offset + (item.size / 2)
                    kotlin.math.abs(itemCenter - viewportCenter)
                }?.index ?: pdfListState.firstVisibleItemIndex
            }
        }
    }

    // LRU bitmap cache sized to ~24 MB so continuous scrolling stays silky smooth without OOM
    val pageCache = remember(doc.id, reloadTrigger) {
        object : LruCache<Int, Bitmap>(24 * 1024) {
            override fun sizeOf(key: Int, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun resetZoom() {
        zoomScale = 1f
        panX = 0f
        panY = 0f
    }

    DisposableEffect(pdfSession) {
        val currentSession = pdfSession
        onDispose {
            currentSession?.close()
        }
    }

    DisposableEffect(doc.id, reloadTrigger) {
        onDispose {
            pageCache.evictAll()
        }
    }

    LaunchedEffect(doc.id, reloadTrigger) {
        isLoading = true
        errorMsg = null
        resetZoom()
        pdfSession?.close()
        pdfSession = null
        imageBitmap = null

        try {
            val bytes = rawBytes ?: withTimeout(20_000L) {
                onLoadBytes(doc)
            }.getOrElse {
                errorMsg = it.message ?: "Failed to load document."
                return@LaunchedEffect
            }.also { rawBytes = it }

            withContext(Dispatchers.IO) {
                when {
                    doc.isPdf -> {
                        PdfDocumentSession.open(context, bytes)
                            .onSuccess { session ->
                                pdfSession = session
                                val first = session.pageSizes.firstOrNull()
                                naturalWidth = first?.widthPt ?: 0
                                naturalHeight = first?.heightPt ?: 0
                            }
                            .onFailure { e ->
                                errorMsg = e.message ?: "Unable to render PDF document."
                            }
                    }
                    doc.isImage -> {
                        val bmp = StudentDocumentFileHelper.decodeImageBitmap(bytes, maxDim = 2400)
                        if (bmp != null) {
                            imageBitmap = bmp
                            naturalWidth = bmp.width
                            naturalHeight = bmp.height
                        } else {
                            errorMsg = "Unable to decode image preview. Try downloading or opening externally."
                        }
                    }
                    else -> {
                        naturalWidth = 0
                        naturalHeight = 0
                    }
                }
            }
        } catch (_: TimeoutCancellationException) {
            errorMsg = "Document loading timed out. Please check your connection and tap Retry."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            errorMsg = e.message ?: "Failed to load document."
        } finally {
            isLoading = false
        }
    }

    val previewKind = doc.previewKind
    val hasVisualContent = (doc.isPdf && pdfSession != null) || imageBitmap != null
    val subtitleText = remember(doc, totalPages, naturalWidth, naturalHeight) {
        when {
            doc.isPdf && pdfSession != null ->
                "${doc.fileName} • $totalPages ${if (totalPages == 1) "page" else "pages"} • ${StudentDocumentDefaults.formatFileSize(doc.fileSizeBytes)}"
            doc.isImage && naturalWidth > 0 && naturalHeight > 0 ->
                "${doc.fileName} • ${naturalWidth}×${naturalHeight} px"
            else -> "${doc.fileName} • ${doc.fileTypeBadge} • ${StudentDocumentDefaults.formatFileSize(doc.fileSizeBytes)}"
        }
    }

    Dialog(
        onDismissRequest = {
            if (isFullScreen) isFullScreen = false else onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            if (isFullScreen) isFullScreen = false else onDismiss()
        }

        Surface(
            modifier = if (isFullScreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize(0.96f)
                    .widthIn(max = 980.dp)
            }.testTag("document_preview_modal"),
            shape = if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header toolbar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { if (isFullScreen) isFullScreen = false else onDismiss() },
                            modifier = Modifier.testTag("preview_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (doc.isPdf) BlueSemantic.absentBg else BlueSemantic.cyanTint,
                            border = BorderStroke(1.dp, if (doc.isPdf) StatusAbsent.copy(alpha = 0.25f) else BlueSemantic.cyanBorder)
                        ) {
                            Text(
                                text = doc.fileTypeBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (doc.isPdf) StatusAbsent else BlueSemantic.cyanOnTint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = doc.categoryName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        rawBytes?.let { bytes ->
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            StudentDocumentFileHelper.shareDocument(context, doc.fileName, doc.mimeType, bytes)
                                        }.onFailure { e ->
                                            Toast.makeText(context, e.message ?: "Unable to share document.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("preview_share_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share document")
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            StudentDocumentFileHelper.exportDocumentToDownloads(context, doc, bytes)
                                        }.onSuccess {
                                            Toast.makeText(context, "Saved to Downloads/JamiahBadaria/Documents", Toast.LENGTH_SHORT).show()
                                        }.onFailure { e ->
                                            Toast.makeText(context, e.message ?: "Download failed.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("preview_download_btn")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Download document")
                            }
                        }
                        IconButton(
                            onClick = { isFullScreen = !isFullScreen },
                            modifier = Modifier.testTag("preview_fullscreen_btn")
                        ) {
                            Icon(
                                imageVector = if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = if (isFullScreen) "Exit full screen" else "Full screen"
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("preview_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                        }
                    }
                }

                HorizontalDivider(color = BlueSemantic.divider)

                // Interactive preview viewport
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            if (previewKind == DocumentPreviewKind.PHOTOGRAPH) Color(0xFF0B1522)
                            else Color(0xFF1E293B)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val viewportWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }.coerceAtLeast(600)
                    val renderTargetWidthPx = remember(viewportWidthPx) {
                        (viewportWidthPx * 1.45f).toInt().coerceIn(900, 1650)
                    }

                    when {
                        isLoading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = BlueSemantic.cyanAccent)
                                Text(
                                    text = if (doc.isPdf) "Preparing PDF pages..." else "Loading ${doc.fileTypeBadge} preview...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        errorMsg != null -> {
                            Column(
                                modifier = Modifier
                                    .padding(24.dp)
                                    .widthIn(max = 420.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = StatusAbsent,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "Unable to Preview Document",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = errorMsg!!,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            rawBytes = null
                                            reloadTrigger++
                                        },
                                        border = BorderStroke(1.dp, BlueSemantic.cyanAccent),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry", color = Color.White)
                                    }
                                    rawBytes?.let { bytes ->
                                        Button(
                                            onClick = {
                                                StudentDocumentFileHelper.openDocumentWithExternalApp(context, doc.fileName, doc.mimeType, bytes)
                                                    .onFailure { Toast.makeText(context, it.message ?: "No external viewer found.", Toast.LENGTH_SHORT).show() }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Externally")
                                        }
                                    }
                                }
                            }
                        }

                        doc.isPdf && pdfSession != null -> {
                            val session = pdfSession!!
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(doc.id, reloadTrigger) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                if (zoomScale > 1.2f) resetZoom() else zoomScale = 2.0f
                                            }
                                        )
                                    }
                                    // Enable pan/pinch gesture interception only when zoomed in so normal 1x vertical scroll is native & smooth
                                    .pointerInput(zoomScale > 1.02f) {
                                        if (zoomScale > 1.02f) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                                zoomScale = nextScale
                                                if (nextScale > 1.02f) {
                                                    val maxX = size.width * (nextScale - 1f) * 0.55f
                                                    val maxY = size.height * (nextScale - 1f) * 0.45f
                                                    panX = (panX + pan.x).coerceIn(-maxX, maxX)
                                                    panY = (panY + pan.y).coerceIn(-maxY, maxY)
                                                } else {
                                                    panX = 0f
                                                    panY = 0f
                                                }
                                            }
                                        }
                                    }
                            ) {
                                LazyColumn(
                                    state = pdfListState,
                                    userScrollEnabled = zoomScale <= 1.02f,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = panX
                                            translationY = panY
                                        }
                                        .testTag("pdf_continuous_vertical_list")
                                ) {
                                    items(
                                        items = session.pageSizes,
                                        key = { it.index }
                                    ) { pageSize ->
                                        PdfContinuousPageItem(
                                            session = session,
                                            pageSize = pageSize,
                                            totalPages = session.pageCount,
                                            targetWidthPx = renderTargetWidthPx,
                                            cache = pageCache,
                                        )
                                    }
                                }
                            }
                        }

                        imageBitmap != null -> {
                            val bmp = imageBitmap!!
                            val natRatio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.2f, 5f)
                            val availW = (maxWidth - 24.dp).coerceAtLeast(80.dp)
                            val availH = (maxHeight - 24.dp).coerceAtLeast(80.dp)
                            val containerRatio = availW.value / availH.value.coerceAtLeast(1f)
                            val (fitW, fitH) = if (natRatio >= containerRatio) {
                                availW to (availW / natRatio)
                            } else {
                                (availH * natRatio) to availH
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(bmp, zoomScale) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                if (zoomScale > 1.2f) resetZoom() else zoomScale = 2.2f
                                            }
                                        )
                                    }
                                    .pointerInput(bmp) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                            zoomScale = nextScale
                                            if (nextScale > 1.02f) {
                                                val maxX = size.width * (nextScale - 1f) * 0.5f
                                                val maxY = size.height * (nextScale - 1f) * 0.5f
                                                panX = (panX + pan.x).coerceIn(-maxX, maxX)
                                                panY = (panY + pan.y).coerceIn(-maxY, maxY)
                                            } else {
                                                panX = 0f
                                                panY = 0f
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = when (previewKind) {
                                        DocumentPreviewKind.ID_CARD -> RoundedCornerShape(14.dp)
                                        DocumentPreviewKind.PHOTOGRAPH -> RoundedCornerShape(16.dp)
                                        else -> RoundedCornerShape(8.dp)
                                    },
                                    color = Color.Transparent,
                                    border = if (previewKind == DocumentPreviewKind.PHOTOGRAPH || previewKind == DocumentPreviewKind.ID_CARD) {
                                        BorderStroke(1.5.dp, BlueSemantic.cyanAccent.copy(alpha = 0.65f))
                                    } else null,
                                    modifier = Modifier
                                        .size(fitW, fitH)
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = panX
                                            translationY = panY
                                        }
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = doc.fileName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("document_preview_image")
                                    )
                                }
                            }
                        }

                        !doc.isPdf && !doc.isImage -> {
                            val updatedText = doc.updatedAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(it)
                            } ?: "—"
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                                modifier = Modifier
                                    .padding(20.dp)
                                    .widthIn(max = 460.dp)
                                    .fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BlueSemantic.cyanTint,
                                        modifier = Modifier.size(64.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Description, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(34.dp))
                                        }
                                    }
                                    Text(doc.fileName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    Text(
                                        "${doc.fileTypeBadge} Document • ${StudentDocumentDefaults.formatFileSize(doc.fileSizeBytes)} • Updated $updatedText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    if (doc.notes.isNotBlank()) {
                                        Text(
                                            doc.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BlueSemantic.cyanOnTint,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    rawBytes?.let { bytes ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        withContext(Dispatchers.IO) {
                                                            StudentDocumentFileHelper.exportDocumentToDownloads(context, doc, bytes)
                                                        }.onSuccess {
                                                            Toast.makeText(context, "Saved to Downloads", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Download")
                                            }
                                            Button(
                                                onClick = {
                                                    StudentDocumentFileHelper.openDocumentWithExternalApp(context, doc.fileName, doc.mimeType, bytes)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Open File")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = "Preview unavailable. Tap Download or Open Externally.",
                                color = Color.White,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    // Live floating page badge when viewing multi-page PDF
                    if (doc.isPdf && pdfSession != null) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "${currentPageIndex + 1} / $totalPages",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Overlay zoom badge when zoomed
                    if (hasVisualContent && zoomScale > 1.05f) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = BlueSemantic.cyanAccent.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clickable { resetZoom() }
                        ) {
                            Text(
                                text = "${(zoomScale * 100).toInt()}% • Reset",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Bottom toolbar: Zoom controls, continuous PDF page navigator & external open
                if (hasVisualContent) {
                    HorizontalDivider(color = BlueSemantic.divider)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                enabled = zoomScale > 1.05f,
                                onClick = {
                                    zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                    if (zoomScale <= 1.05f) resetZoom()
                                },
                                modifier = Modifier.testTag("preview_zoom_out_btn")
                            ) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                            }
                            IconButton(
                                enabled = zoomScale > 1.05f,
                                onClick = { resetZoom() },
                                modifier = Modifier.testTag("preview_zoom_reset_btn")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset zoom")
                            }
                            IconButton(
                                enabled = zoomScale < 3.95f,
                                onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4f) },
                                modifier = Modifier.testTag("preview_zoom_in_btn")
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                            }
                        }

                        if (doc.isPdf && pdfSession != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    enabled = currentPageIndex > 0,
                                    onClick = {
                                        val target = (currentPageIndex - 1).coerceAtLeast(0)
                                        scope.launch { pdfListState.animateScrollToItem(target) }
                                    },
                                    modifier = Modifier.testTag("preview_pdf_prev_btn")
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous page")
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BlueSemantic.cyanTint,
                                    border = BorderStroke(1.dp, BlueSemantic.cyanBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = totalPages > 1) { showJumpPageDialog = true }
                                        .testTag("preview_pdf_page_indicator")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = BlueSemantic.cyanAccent, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Page ${currentPageIndex + 1} / $totalPages",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = BlueSemantic.cyanOnTint
                                        )
                                    }
                                }
                                IconButton(
                                    enabled = currentPageIndex + 1 < totalPages,
                                    onClick = {
                                        val target = (currentPageIndex + 1).coerceAtMost(totalPages - 1)
                                        scope.launch { pdfListState.animateScrollToItem(target) }
                                    },
                                    modifier = Modifier.testTag("preview_pdf_next_btn")
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next page")
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rawBytes?.let { bytes ->
                                    IconButton(
                                        onClick = {
                                            StudentDocumentFileHelper.openDocumentWithExternalApp(context, doc.fileName, doc.mimeType, bytes)
                                                .onFailure { Toast.makeText(context, it.message ?: "No external viewer available.", Toast.LENGTH_SHORT).show() }
                                        },
                                        modifier = Modifier.testTag("preview_open_external_btn")
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open externally")
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BlueSemantic.cyanTint
                                ) {
                                    Text(
                                        text = previewKind.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BlueSemantic.cyanOnTint,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJumpPageDialog && totalPages > 1) {
        var pageInput by remember { mutableStateOf("${currentPageIndex + 1}") }
        val parsed = pageInput.toIntOrNull()
        val isValidPage = parsed != null && parsed in 1..totalPages
        AlertDialog(
            onDismissRequest = { showJumpPageDialog = false },
            title = { Text("Go to Page") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { if (it.length <= 5) pageInput = it.filter(Char::isDigit) },
                    label = { Text("Page number (1–$totalPages)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = pageInput.isNotBlank() && !isValidPage,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = isValidPage,
                    onClick = {
                        val target = ((parsed ?: 1) - 1).coerceIn(0, totalPages - 1)
                        showJumpPageDialog = false
                        scope.launch { pdfListState.animateScrollToItem(target) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlueSemantic.cyanAccent),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Jump")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showJumpPageDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PdfContinuousPageItem(
    session: PdfDocumentSession,
    pageSize: PdfPageSize,
    totalPages: Int,
    targetWidthPx: Int,
    cache: LruCache<Int, Bitmap>,
) {
    var bitmap by remember(pageSize.index, targetWidthPx) { mutableStateOf(cache.get(pageSize.index)) }
    var failed by remember(pageSize.index, targetWidthPx) { mutableStateOf(false) }

    LaunchedEffect(session, pageSize.index, targetWidthPx) {
        if (bitmap == null) {
            val rendered = session.renderPage(pageSize.index, targetWidthPx)
            if (rendered != null) {
                cache.put(pageSize.index, rendered)
                bitmap = rendered
            } else {
                failed = true
            }
        }
    }

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_page_card_${pageSize.index + 1}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(pageSize.aspectRatio)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                when {
                    bmp != null -> Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF page ${pageSize.index + 1} of $totalPages",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    failed -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusAbsent)
                        Text(
                            text = "Could not render page ${pageSize.index + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155)
                        )
                    }
                    else -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = BlueSemantic.cyanAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Rendering page ${pageSize.index + 1}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
            Surface(
                color = Color(0xFFF1F5F9),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Page ${pageSize.index + 1} of $totalPages",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF475569)
                    )
                    Text(
                        text = "${pageSize.widthPt}×${pageSize.heightPt} pt",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}
