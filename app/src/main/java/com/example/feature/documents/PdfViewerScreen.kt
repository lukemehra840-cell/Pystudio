package com.example.feature.documents

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAccentColor
import com.example.core.designsystem.LocalGlassTokens
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Native in-app PDF reader powered by Android's [PdfRenderer].
 * Supports vertical page scrolling, pinch-to-zoom, zoom controls, page counter,
 * and direct transition back to the coding workspace without losing reading position.
 */
@Composable
fun PdfViewerScreen(
    title: String,
    pdfFile: File? = null,
    pdfUri: Uri? = null,
    onOpenCodingWorkspace: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tokens = LocalGlassTokens.current
    val accent = LocalAccentColor.current
    val context = LocalContext.current

    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()

    LaunchedEffect(pdfFile, pdfUri) {
        isLoading = true
        errorMsg = null
        val rendered = mutableListOf<Bitmap>()
        withContext(Dispatchers.IO) {
            runCatching {
                val pfd: ParcelFileDescriptor? = when {
                    pdfFile != null && pdfFile.exists() ->
                        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                    pdfUri != null ->
                        context.contentResolver.openFileDescriptor(pdfUri, "r")
                    else -> null
                }
                if (pfd == null) {
                    errorMsg = "No PDF document selected or file is unavailable."
                    return@runCatching
                }
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val maxPages = renderer.pageCount.coerceAtMost(40)
                        for (i in 0 until maxPages) {
                            renderer.openPage(i).use { page ->
                                val width = (page.width * 2).coerceIn(600, 1400)
                                val height = (page.height * 2).coerceIn(800, 2000)
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                rendered.add(bmp)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                errorMsg = "Could not render PDF: ${err.localizedMessage ?: "Unknown error"}"
            }
        }
        pages = rendered
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            pages.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvasBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("pdf_viewer_screen")
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.strongText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title.ifBlank { "Document Viewer" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.strongText, maxLines = 1)
                val currentPage = (listState.firstVisibleItemIndex + 1).coerceAtMost(pages.size.coerceAtLeast(1))
                Text(
                    text = if (pages.isNotEmpty()) "Page $currentPage of ${pages.size} • ${(zoomScale * 100).toInt()}%" else "PDF Reader",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.subtleText
                )
            }
            IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) }) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = tokens.strongText)
            }
            IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = tokens.strongText)
            }
            if (onOpenCodingWorkspace != null) {
                OutlinedButton(onClick = onOpenCodingWorkspace, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Code")
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                    }
                }
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = accent)
                }
                errorMsg != null -> {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.subtleText,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(pages) { _, bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF Page",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
