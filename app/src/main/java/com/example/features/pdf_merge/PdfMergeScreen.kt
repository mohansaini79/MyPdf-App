package com.example.features.pdf_merge

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.StaggeredAnimatedReveal
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.features.recent_files.RecentPdfEntity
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfMergeScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    selectedPdfs: List<SelectedPdfMergeItem>,
    recentFiles: List<RecentPdfEntity>,
    mergedOutputFilename: String,
    onBackClick: () -> Unit,
    onSelectPdfFilesClick: () -> Unit,
    onAddRecentPdfToMerge: (RecentPdfEntity) -> Unit,
    onLoadSamplePdfsClick: () -> Unit,
    onMovePdf: (fromIndex: Int, toIndex: Int) -> Unit,
    onMovePdfUp: (index: Int) -> Unit,
    onMovePdfDown: (index: Int) -> Unit,
    onRemovePdf: (id: String) -> Unit,
    onMergedFilenameChange: (String) -> Unit,
    onMergePdfsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalPages = remember(selectedPdfs) { selectedPdfs.sumOf { it.pageCount } }
    val totalBytes = remember(selectedPdfs) { selectedPdfs.sumOf { it.fileSizeBytes } }
    val sanitizedFilename = remember(mergedOutputFilename) {
        FilenameUtils.sanitizePdfFilename(mergedOutputFilename)
    }

    // Calculate starting page number for each PDF document in the merged sequence
    val pageRanges = remember(selectedPdfs) {
        var runningPage = 1
        selectedPdfs.map { item ->
            val start = runningPage
            val end = runningPage + item.pageCount - 1
            runningPage = end + 1
            if (start == end) "Page $start" else "Pages $start–$end"
        }
    }

    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) { 116.dp.toPx() }
    var showRecentPickerDialog by remember { mutableStateOf(false) }

    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("pdf_merge_screen")
    ) {
        // Pinned TopAppBar Header outside the LazyColumn / verticalScroll containers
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
                            text = "Merge PDFs",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal
                        )
                        Text(
                            text = "${selectedPdfs.size} document${if (selectedPdfs.size == 1) "" else "s"} • $totalPages total page${if (totalPages == 1) "" else "s"} • ${FilenameUtils.formatFileSize(totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("merge_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = TextCharcoal
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }

        // Scrollable Main Content Area using BoxWithConstraints for responsive breakpoints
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

            if (layoutSpec.useTwoPaneSplit) {
                // Two-Pane Responsive Landscape Tablet / Desktop Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = layoutSpec.horizontalPadding,
                            vertical = layoutSpec.verticalPadding
                        ),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                // Left Pane: Scrollable Reorderable PDF List
                LazyColumn(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .testTag("merge_pdfs_list"),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MergeReorderInstructionBanner()
                    }

                    if (selectedPdfs.isEmpty()) {
                        item {
                            EmptyMergeSelectionCard(
                                hasRecentFiles = recentFiles.isNotEmpty(),
                                onSelectPdfFilesClick = onSelectPdfFilesClick,
                                onPickFromRecentClick = { showRecentPickerDialog = true },
                                onLoadSamplePdfsClick = onLoadSamplePdfsClick
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = selectedPdfs,
                            key = { _, item -> item.id }
                        ) { index, item ->
                            val isDragging = draggedIndex == index
                            MergePdfItemCard(
                                index = index,
                                totalCount = selectedPdfs.size,
                                item = item,
                                pageRangeLabel = pageRanges.getOrElse(index) { "Page ${index + 1}" },
                                isDragging = isDragging,
                                dragTranslationY = if (isDragging) dragOffsetY else 0f,
                                onDragStart = {
                                    draggedIndex = index
                                    dragOffsetY = 0f
                                },
                                onDragDelta = { dy ->
                                    if (draggedIndex == index) {
                                        dragOffsetY += dy
                                        val threshold = itemHeightPx * 0.65f
                                        if (dragOffsetY > threshold && draggedIndex < selectedPdfs.size - 1) {
                                            val target = draggedIndex + 1
                                            onMovePdf(draggedIndex, target)
                                            draggedIndex = target
                                            dragOffsetY -= itemHeightPx
                                        } else if (dragOffsetY < -threshold && draggedIndex > 0) {
                                            val target = draggedIndex - 1
                                            onMovePdf(draggedIndex, target)
                                            draggedIndex = target
                                            dragOffsetY += itemHeightPx
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggedIndex = -1
                                    dragOffsetY = 0f
                                },
                                onMoveUp = { onMovePdfUp(index) },
                                onMoveDown = { onMovePdfDown(index) },
                                onRemove = { onRemovePdf(item.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }

                // Right Supporting Pane: Output Filename, Add More PDFs, and Merge CTA
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StaggeredAnimatedReveal(index = 0) {
                        MergeSupportingInspectorCard(
                            selectedCount = selectedPdfs.size,
                            totalPages = totalPages,
                            totalBytes = totalBytes,
                            mergedOutputFilename = mergedOutputFilename,
                            sanitizedFilename = sanitizedFilename,
                            hasRecentFiles = recentFiles.isNotEmpty(),
                            onMergedFilenameChange = onMergedFilenameChange,
                            onSelectPdfFilesClick = onSelectPdfFilesClick,
                            onPickFromRecentClick = { showRecentPickerDialog = true },
                            onLoadSamplePdfsClick = onLoadSamplePdfsClick,
                            onMergePdfsClick = onMergePdfsClick
                        )
                    }
                }
                }
            } else {
                // Mobile & Portrait Tablet Layout: Scrollable LazyColumn below pinned header
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = layoutSpec.maxSingleColumnWidth)
                                .testTag("merge_pdfs_list"),
                            contentPadding = PaddingValues(
                                horizontal = layoutSpec.horizontalPadding,
                                vertical = layoutSpec.verticalPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                    item {
                        MergeReorderInstructionBanner()
                    }

                    // Add PDFs Action Bar
                    item {
                        AddPdfActionsBar(
                            hasRecentFiles = recentFiles.isNotEmpty(),
                            onSelectPdfFilesClick = onSelectPdfFilesClick,
                            onPickFromRecentClick = { showRecentPickerDialog = true },
                            onLoadSamplePdfsClick = onLoadSamplePdfsClick
                        )
                    }

                    // Merged Output Filename Card
                    item {
                        MergedFilenameCard(
                            mergedOutputFilename = mergedOutputFilename,
                            sanitizedFilename = sanitizedFilename,
                            onMergedFilenameChange = onMergedFilenameChange
                        )
                    }

                    if (selectedPdfs.isEmpty()) {
                        item {
                            EmptyMergeSelectionCard(
                                hasRecentFiles = recentFiles.isNotEmpty(),
                                onSelectPdfFilesClick = onSelectPdfFilesClick,
                                onPickFromRecentClick = { showRecentPickerDialog = true },
                                onLoadSamplePdfsClick = onLoadSamplePdfsClick
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = selectedPdfs,
                            key = { _, item -> item.id }
                        ) { index, item ->
                            val isDragging = draggedIndex == index
                            MergePdfItemCard(
                                index = index,
                                totalCount = selectedPdfs.size,
                                item = item,
                                pageRangeLabel = pageRanges.getOrElse(index) { "Page ${index + 1}" },
                                isDragging = isDragging,
                                dragTranslationY = if (isDragging) dragOffsetY else 0f,
                                onDragStart = {
                                    draggedIndex = index
                                    dragOffsetY = 0f
                                },
                                onDragDelta = { dy ->
                                    if (draggedIndex == index) {
                                        dragOffsetY += dy
                                        val threshold = itemHeightPx * 0.65f
                                        if (dragOffsetY > threshold && draggedIndex < selectedPdfs.size - 1) {
                                            val target = draggedIndex + 1
                                            onMovePdf(draggedIndex, target)
                                            draggedIndex = target
                                            dragOffsetY -= itemHeightPx
                                        } else if (dragOffsetY < -threshold && draggedIndex > 0) {
                                            val target = draggedIndex - 1
                                            onMovePdf(draggedIndex, target)
                                            draggedIndex = target
                                            dragOffsetY += itemHeightPx
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggedIndex = -1
                                    dragOffsetY = 0f
                                },
                                onMoveUp = { onMovePdfUp(index) },
                                onMoveDown = { onMovePdfDown(index) },
                                onRemove = { onRemovePdf(item.id) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            // Pinned Sticky Bottom Bar for Mobile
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
                            .widthIn(max = layoutSpec.maxSingleColumnWidth),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedPdfs.size} PDF${if (selectedPdfs.size == 1) "" else "s"} • $totalPages Page${if (totalPages == 1) "" else "s"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextCharcoal
                            )
                            Text(
                                text = if (selectedPdfs.size < 2) "Select at least 2 PDFs to merge" else "Saves as $sanitizedFilename",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onMergePdfsClick,
                            enabled = selectedPdfs.size >= 2,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .pressScaleEffect()
                                .testTag("merge_pdfs_execute_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallMerge,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Merge PDFs",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
                }
            }
        }
    }

    if (showRecentPickerDialog) {
        RecentPdfsPickerDialog(
            recentFiles = recentFiles,
            onSelectRecent = { recent ->
                onAddRecentPdfToMerge(recent)
            },
            onDismiss = { showRecentPickerDialog = false }
        )
    }
}

@Composable
private fun MergeReorderInstructionBanner() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = IndigoLight,
        border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DragIndicator,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Long-press and drag (or use the Up/Down arrows) to reorder PDF documents before merging. All pages are combined in the exact order shown.",
                style = MaterialTheme.typography.bodySmall,
                color = TextCharcoal
            )
        }
    }
}

@Composable
private fun AddPdfActionsBar(
    hasRecentFiles: Boolean,
    onSelectPdfFilesClick: () -> Unit,
    onPickFromRecentClick: () -> Unit,
    onLoadSamplePdfsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onSelectPdfFilesClick,
            modifier = Modifier
                .weight(1.2f)
                .heightIn(min = 48.dp)
                .pressScaleEffect()
                .testTag("add_pdf_files_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add PDF Files", style = MaterialTheme.typography.labelLarge)
        }

        if (hasRecentFiles) {
            OutlinedButton(
                onClick = onPickFromRecentClick,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .pressScaleEffect()
                    .testTag("add_from_recent_pdfs_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Recent", color = TextCharcoal, style = MaterialTheme.typography.labelLarge)
            }
        }

        OutlinedButton(
            onClick = onLoadSamplePdfsClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .pressScaleEffect()
                .testTag("load_sample_pdfs_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Icon(
                imageVector = Icons.Default.LibraryAdd,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Samples", color = TextCharcoal, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MergedFilenameCard(
    mergedOutputFilename: String,
    sanitizedFilename: String,
    onMergedFilenameChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            OutlinedTextField(
                value = mergedOutputFilename,
                onValueChange = onMergedFilenameChange,
                label = { Text("Merged Output Filename") },
                suffix = { Text(".pdf", color = TextMuted) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merge_filename_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    unfocusedBorderColor = BorderSubtle
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Will be saved as: $sanitizedFilename",
                style = MaterialTheme.typography.labelSmall,
                color = IndigoPrimary
            )
        }
    }
}

@Composable
private fun MergeSupportingInspectorCard(
    selectedCount: Int,
    totalPages: Int,
    totalBytes: Long,
    mergedOutputFilename: String,
    sanitizedFilename: String,
    hasRecentFiles: Boolean,
    onMergedFilenameChange: (String) -> Unit,
    onSelectPdfFilesClick: () -> Unit,
    onPickFromRecentClick: () -> Unit,
    onLoadSamplePdfsClick: () -> Unit,
    onMergePdfsClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Merge Queue Summary",
                style = MaterialTheme.typography.titleMedium,
                color = TextCharcoal
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SurfaceMuted,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Selected PDFs", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Text(
                            "$selectedCount document${if (selectedCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Combined Pages", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Text(
                            "$totalPages page${if (totalPages == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = IndigoPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Source Size", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Text(
                            FilenameUtils.formatFileSize(totalBytes),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSlate
                        )
                    }
                }
            }

            OutlinedTextField(
                value = mergedOutputFilename,
                onValueChange = onMergedFilenameChange,
                label = { Text("Merged Output Filename") },
                suffix = { Text(".pdf", color = TextMuted) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merge_filename_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    unfocusedBorderColor = BorderSubtle
                )
            )

            Text(
                text = "Will be saved as: $sanitizedFilename",
                style = MaterialTheme.typography.labelSmall,
                color = IndigoPrimary
            )

            AddPdfActionsBar(
                hasRecentFiles = hasRecentFiles,
                onSelectPdfFilesClick = onSelectPdfFilesClick,
                onPickFromRecentClick = onPickFromRecentClick,
                onLoadSamplePdfsClick = onLoadSamplePdfsClick
            )

            Button(
                onClick = onMergePdfsClick,
                enabled = selectedCount >= 2,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .pressScaleEffect()
                    .testTag("merge_pdfs_execute_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CallMerge,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedCount >= 2) "Merge $selectedCount PDFs ($totalPages Pages)" else "Select at Least 2 PDFs",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun EmptyMergeSelectionCard(
    hasRecentFiles: Boolean,
    onSelectPdfFilesClick: () -> Unit,
    onPickFromRecentClick: () -> Unit,
    onLoadSamplePdfsClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_merge_pdfs_state"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(60.dp),
                shape = CircleShape,
                color = IndigoLight
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallMerge,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Select PDFs to Merge & Reorder",
                style = MaterialTheme.typography.titleMedium,
                color = TextCharcoal
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Pick two or more PDF files from your device or recent conversions, arrange their order, and combine them into a single clean PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onSelectPdfFilesClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .pressScaleEffect(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Browse PDF Files on Device")
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasRecentFiles) {
                    FilledTonalButton(
                        onClick = onPickFromRecentClick,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .pressScaleEffect(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("From Recent")
                    }
                }

                OutlinedButton(
                    onClick = onLoadSamplePdfsClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScaleEffect(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Icon(
                        imageVector = Icons.Default.LibraryAdd,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Load 2 Sample PDFs", color = IndigoPrimary)
                }
            }
        }
    }
}

@Composable
private fun MergePdfItemCard(
    index: Int,
    totalCount: Int,
    item: SelectedPdfMergeItem,
    pageRangeLabel: String,
    isDragging: Boolean,
    dragTranslationY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mergeDragScale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = animatedScale
                scaleY = animatedScale
            }
            .pointerInput(index, totalCount) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.y)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            }
            .testTag("merge_pdf_item_card_$index"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(
            width = if (isDragging) 2.dp else 1.dp,
            color = if (isDragging) BorderFocused else BorderSubtle
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isDragging) 8.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Document Page 1 Thumbnail + Order Badge
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 80.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                if (item.thumbnailBitmap != null) {
                    Image(
                        bitmap = item.thumbnailBitmap.asImageBitmap(),
                        contentDescription = "First page preview of ${item.displayName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Order Badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = IndigoPrimary
                ) {
                    Text(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            // PDF Filename, Page Count, Output Page Range, and Size
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = IndigoContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${item.pageCount} page${if (item.pageCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IndigoPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        color = SuccessContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = pageRangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = FilenameUtils.formatFileSize(item.fileSizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Reorder Up / Down & Remove Controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("move_pdf_up_button_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Move ${item.displayName} up",
                            tint = if (index > 0) TextCharcoal else TextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < totalCount - 1,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("move_pdf_down_button_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Move ${item.displayName} down",
                            tint = if (index < totalCount - 1) TextCharcoal else TextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("remove_pdf_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove ${item.displayName}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentPdfsPickerDialog(
    recentFiles: List<RecentPdfEntity>,
    onSelectRecent: (RecentPdfEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add from Recent PDFs",
                style = MaterialTheme.typography.titleLarge,
                color = TextCharcoal
            )
        },
        text = {
            if (recentFiles.isEmpty()) {
                Text(
                    text = "No recent PDFs available yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSlate
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(recentFiles) { _, recent ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectRecent(recent)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceMuted,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = IndigoPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recent.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${recent.pageCount} page${if (recent.pageCount == 1) "" else "s"} • ${FilenameUtils.formatFileSize(recent.fileSizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSlate
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add ${recent.fileName}",
                                    tint = IndigoPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = IndigoPrimary)
            }
        },
        containerColor = SurfaceWhite
    )
}
