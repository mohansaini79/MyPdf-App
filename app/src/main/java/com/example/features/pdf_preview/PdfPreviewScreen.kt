package com.example.features.pdf_preview

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.features.conversion.PagePlacementSpec
import com.example.features.conversion.PdfPreviewUiState
import com.example.ui.theme.BorderFocused
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSlate
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    previewState: PdfPreviewUiState,
    onBackToEditClick: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onSavePdfClick: () -> Unit,
    onSharePreviewFileClick: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    var zoomScale by remember(previewState.currentPageIndex) { mutableFloatStateOf(1f) }
    var panX by remember(previewState.currentPageIndex) { mutableFloatStateOf(0f) }
    var panY by remember(previewState.currentPageIndex) { mutableFloatStateOf(0f) }

    val currentSpec = previewState.pageSpecs.getOrNull(previewState.currentPageIndex)
    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("pdf_preview_screen")
    ) {
        // Pinned TopAppBar Header (stays fixed at the top)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (previewState.isFromRecentFile) {
                                previewState.previewFile?.name ?: "PDF Preview"
                            } else {
                                "Genuine PDF Preview"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal
                        )
                        if (!previewState.isGenerating && previewState.fileSizeBytes > 0L) {
                            Text(
                                text = "Rendered from actual PDF bytes (${FilenameUtils.formatFileSize(previewState.fileSizeBytes)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSlate
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToEditClick,
                        modifier = Modifier.testTag("preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextCharcoal
                        )
                    }
                },
                actions = {
                    if (currentSpec != null && !previewState.isGenerating) {
                        Surface(
                            modifier = Modifier.padding(end = 12.dp),
                            color = SuccessContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HighQuality,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${currentSpec.effectiveDpi} DPI • ${currentSpec.filterName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }

        // Main PDF Page Canvas Viewer (with responsive wide-screen sidebar for multi-page navigation)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val layoutSpec = rememberResponsiveLayoutSpec(
                containerWidth = maxWidth,
                containerHeight = maxHeight,
                windowLayoutType = windowLayoutType
            )

            Row(
                modifier = Modifier.fillMaxSize()
            ) {
                if (layoutSpec.useTwoPaneSplit && !previewState.isGenerating && previewState.pageSpecs.isNotEmpty()) {
                    // Wide Landscape Tablet / Desktop Left Page Selector & Stream Inspector Sidebar
                    Surface(
                        modifier = Modifier
                            .width(240.dp)
                            .fillMaxHeight(),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Document Pages (${previewState.pageCount})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(previewState.pageSpecs) { idx, spec ->
                                PageSelectorSidebarItem(
                                    index = idx,
                                    spec = spec,
                                    isSelected = idx == previewState.currentPageIndex,
                                    onClick = { onSelectPage(idx) }
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(SurfaceMuted)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    previewState.isGenerating -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = IndigoPrimary)
                            Text(
                                text = "Generating & rendering real PDF pages…",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextCharcoal
                            )
                        }
                    }

                    previewState.errorMessage != null -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Preview Error",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = previewState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSlate,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    previewState.currentPageBitmap != null -> {
                        val bmp = previewState.currentPageBitmap
                        Card(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = if (isWideScreen) 760.dp else 600.dp)
                                .pointerInput(previewState.currentPageIndex) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                        zoomScale = newScale
                                        if (newScale > 1f) {
                                            panX += pan.x
                                            panY += pan.y
                                        } else {
                                            panX = 0f
                                            panY = 0f
                                        }
                                    }
                                }
                                .testTag("rendered_pdf_page_card"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderSubtle),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            AnimatedContent(
                                targetState = Pair(previewState.currentPageIndex, bmp),
                                transitionSpec = {
                                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)))
                                        .togetherWith(fadeOut(tween(150)))
                                },
                                label = "pdfPageCanvasTransition"
                            ) { (pageIdx, pageBitmap) ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = pageBitmap.asImageBitmap(),
                                        contentDescription = "Rendered PDF Page ${pageIdx + 1}",
                                        filterQuality = FilterQuality.High,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer(
                                                scaleX = zoomScale,
                                                scaleY = zoomScale,
                                                translationX = panX,
                                                translationY = panY
                                            ),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }

                        // Floating Zoom Controls & Page Metadata Pill
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = TextCharcoal.copy(alpha = 0.85f),
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                            if (zoomScale <= 1f) {
                                                panX = 0f
                                                panY = 0f
                                            }
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("preview_zoom_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomOut,
                                            contentDescription = "Zoom out",
                                            tint = SurfaceWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Text(
                                        text = "${(zoomScale * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    IconButton(
                                        onClick = {
                                            zoomScale = (zoomScale + 0.5f).coerceAtMost(4f)
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("preview_zoom_in_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = "Zoom in",
                                            tint = SurfaceWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    if (zoomScale > 1.01f) {
                                        IconButton(
                                            onClick = {
                                                zoomScale = 1f
                                                panX = 0f
                                                panY = 0f
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CenterFocusStrong,
                                                contentDescription = "Reset zoom",
                                                tint = SurfaceWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Page Metadata & Page Navigation Strip
        if (!previewState.isGenerating && previewState.pageCount > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = IndigoLight,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isWideScreen) 840.dp else 600.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilledTonalIconButton(
                            onClick = { onSelectPage(previewState.currentPageIndex - 1) },
                            enabled = previewState.currentPageIndex > 0,
                            modifier = Modifier.testTag("preview_prev_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Page"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Page ${previewState.currentPageIndex + 1} of ${previewState.pageCount}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextCharcoal,
                                fontWeight = FontWeight.Bold
                            )
                            if (currentSpec != null) {
                                val wPt = String.format(Locale.US, "%.0f", currentSpec.pageWidthPt)
                                val hPt = String.format(Locale.US, "%.0f", currentSpec.pageHeightPt)
                                Text(
                                    text = "Page: $wPt × $hPt pt • Embedded: ${currentSpec.embeddedWidthPx} × ${currentSpec.embeddedHeightPx} px (${currentSpec.filterName})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSlate
                                )
                            }
                        }

                        FilledTonalIconButton(
                            onClick = { onSelectPage(previewState.currentPageIndex + 1) },
                            enabled = previewState.currentPageIndex < previewState.pageCount - 1,
                            modifier = Modifier.testTag("preview_next_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Page"
                            )
                        }
                    }
                }
            }
        }

        // Bottom Bar: Back to Edit + Save PDF (or Share if viewing Recent File)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = SurfaceWhite,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideScreen) 840.dp else 600.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackToEditClick,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .pressScaleEffect()
                            .testTag("preview_back_to_edit_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = if (previewState.isFromRecentFile) "Back to Home" else "Back to Edit",
                            color = TextCharcoal,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    if (previewState.isFromRecentFile && previewState.previewFile != null) {
                        Button(
                            onClick = { onSharePreviewFileClick(previewState.previewFile) },
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 52.dp)
                                .pressScaleEffect()
                                .testTag("preview_share_pdf_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Share PDF",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    } else {
                        Button(
                            onClick = onSavePdfClick,
                            enabled = !previewState.isGenerating && previewState.errorMessage == null,
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 52.dp)
                                .pressScaleEffect()
                                .testTag("preview_save_pdf_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save PDF",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageSelectorSidebarItem(
    index: Int,
    spec: PagePlacementSpec,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleEffect()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) IndigoLight else SurfaceMuted,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) BorderFocused else BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) IndigoPrimary else IndigoContainer
            ) {
                Text(
                    text = "P${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) SurfaceWhite else IndigoPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${spec.embeddedWidthPx}×${spec.embeddedHeightPx} px",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextCharcoal,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${spec.effectiveDpi} DPI • ${spec.filterName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSlate
                )
            }
        }
    }
}
