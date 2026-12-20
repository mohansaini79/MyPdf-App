package com.example.features.image_selection

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.adaptive.StaggeredAnimatedReveal
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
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
fun ImageSelectionScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    images: List<SelectedImageItem>,
    fullScreenPreviewItem: SelectedImageItem?,
    onBackClick: () -> Unit,
    onAddMoreImagesClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onMoveImage: (fromIndex: Int, toIndex: Int) -> Unit,
    onMoveUp: (index: Int) -> Unit,
    onMoveDown: (index: Int) -> Unit,
    onRemoveImage: (imageId: String) -> Unit,
    onEditImageClick: (SelectedImageItem) -> Unit = {},
    onPreviewImageClick: (SelectedImageItem) -> Unit,
    onDismissFullScreenPreview: () -> Unit,
    onContinueToSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBytes = remember(images) { images.sumOf { it.fileSizeBytes } }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) { 116.dp.toPx() }
    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Pinned TopAppBar Header (stays fixed at the top while main content scrolls)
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
                            text = "Selected Images",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${images.size} image${if (images.size == 1) "" else "s"} selected • ${FilenameUtils.formatFileSize(totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("selection_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = TextCharcoal
                        )
                    }
                },
                actions = {
                    Surface(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onAddMoreImagesClick),
                        color = Color.Transparent
                    ) {
                        Text(
                            text = "Add More",
                            style = MaterialTheme.typography.titleSmall,
                            color = IndigoPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        }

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
                // Responsive Two-Pane Layout for Wide Landscape Tablets, Foldables & ChromeOS Tabs
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = layoutSpec.horizontalPadding,
                            vertical = layoutSpec.verticalPadding
                        ),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                // Left Pane: Scrollable Reorderable Image List
                LazyColumn(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight()
                        .testTag("selected_images_list"),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ReorderHintBanner()
                    }

                    itemsIndexed(
                        items = images,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        val isDragging = draggedIndex == index
                        SelectedImageCard(
                            index = index,
                            totalCount = images.size,
                            item = item,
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
                                    if (dragOffsetY > threshold && draggedIndex < images.size - 1) {
                                        val target = draggedIndex + 1
                                        onMoveImage(draggedIndex, target)
                                        draggedIndex = target
                                        dragOffsetY -= itemHeightPx
                                    } else if (dragOffsetY < -threshold && draggedIndex > 0) {
                                        val target = draggedIndex - 1
                                        onMoveImage(draggedIndex, target)
                                        draggedIndex = target
                                        dragOffsetY += itemHeightPx
                                    }
                                }
                            },
                            onDragEnd = {
                                draggedIndex = -1
                                dragOffsetY = 0f
                            },
                            onMoveUp = { onMoveUp(index) },
                            onMoveDown = { onMoveDown(index) },
                            onEdit = { onEditImageClick(item) },
                            onRemove = { onRemoveImage(item.id) },
                            onPreviewClick = { onPreviewImageClick(item) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                // Right Supporting Pane: Document Summary, Add More Actions, and Primary Continue CTA
                Column(
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StaggeredAnimatedReveal(index = 0) {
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
                                    text = "Document Queue Summary",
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
                                            Text("Total Pages", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            Text(
                                                "${images.size} page${if (images.size == 1) "" else "s"}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextCharcoal,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Source Data", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            Text(
                                                FilenameUtils.formatFileSize(totalBytes),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = IndigoPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SuccessContainer,
                                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.HighQuality,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "100% full-resolution pixels & EXIF orientation preserved",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextCharcoal
                                        )
                                    }
                                }

                                AddMoreAndPhotoButtonsRow(
                                    onAddMoreImagesClick = onAddMoreImagesClick,
                                    onTakePhotoClick = onTakePhotoClick
                                )

                                Button(
                                    onClick = onContinueToSettingsClick,
                                    enabled = images.isNotEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .pressScaleEffect()
                                        .testTag("continue_to_settings_button")
                                ) {
                                    Text(
                                        text = "Configure PDF",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                }
            } else {
                // Mobile & Portrait Tablet Layout: Scrollable LazyColumn with sticky bottom bar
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
                                .testTag("selected_images_list"),
                            contentPadding = PaddingValues(
                                horizontal = layoutSpec.horizontalPadding,
                                vertical = layoutSpec.verticalPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                    item {
                        ReorderHintBanner()
                    }

                    item {
                        AddMoreAndPhotoButtonsRow(
                            onAddMoreImagesClick = onAddMoreImagesClick,
                            onTakePhotoClick = onTakePhotoClick
                        )
                    }

                    itemsIndexed(
                        items = images,
                        key = { _, item -> item.id }
                    ) { index, item ->
                        val isDragging = draggedIndex == index
                        SelectedImageCard(
                            index = index,
                            totalCount = images.size,
                            item = item,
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
                                    if (dragOffsetY > threshold && draggedIndex < images.size - 1) {
                                        val target = draggedIndex + 1
                                        onMoveImage(draggedIndex, target)
                                        draggedIndex = target
                                        dragOffsetY -= itemHeightPx
                                    } else if (dragOffsetY < -threshold && draggedIndex > 0) {
                                        val target = draggedIndex - 1
                                        onMoveImage(draggedIndex, target)
                                        draggedIndex = target
                                        dragOffsetY += itemHeightPx
                                    }
                                }
                            },
                            onDragEnd = {
                                draggedIndex = -1
                                dragOffsetY = 0f
                            },
                            onMoveUp = { onMoveUp(index) },
                            onMoveDown = { onMoveDown(index) },
                            onEdit = { onEditImageClick(item) },
                            onRemove = { onRemoveImage(item.id) },
                            onPreviewClick = { onPreviewImageClick(item) },
                            modifier = Modifier.animateItem()
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            // Bottom Sticky Continue Bar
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
                                text = "${images.size} Page${if (images.size == 1) "" else "s"} in Final Order",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextCharcoal
                            )
                            Text(
                                text = "Original resolution preserved",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Button(
                            onClick = onContinueToSettingsClick,
                            enabled = images.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .pressScaleEffect()
                                .testTag("continue_to_settings_button")
                        ) {
                            Text(
                                text = "Configure PDF",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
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

    // Full-screen Image Preview Dialog
    if (fullScreenPreviewItem != null) {
        FullScreenImagePreviewDialog(
            item = fullScreenPreviewItem,
            onDismiss = onDismissFullScreenPreview
        )
    }
}

@Composable
private fun ReorderHintBanner() {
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
                text = "Long-press and drag (or use the arrow buttons) to set page order. Tap the Crop/Edit icon to enhance or crop before conversion.",
                style = MaterialTheme.typography.bodySmall,
                color = TextCharcoal
            )
        }
    }
}

@Composable
private fun AddMoreAndPhotoButtonsRow(
    onAddMoreImagesClick: () -> Unit,
    onTakePhotoClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onAddMoreImagesClick,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .pressScaleEffect()
                .testTag("add_more_images_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Icon(
                imageVector = Icons.Default.AddPhotoAlternate,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Add More Images",
                color = TextCharcoal,
                style = MaterialTheme.typography.labelLarge
            )
        }

        OutlinedButton(
            onClick = onTakePhotoClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .pressScaleEffect()
                .testTag("selection_take_photo_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Take Photo",
                tint = IndigoPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Photo",
                color = TextCharcoal,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SelectedImageCard(
    index: Int,
    totalCount: Int,
    item: SelectedImageItem,
    isDragging: Boolean,
    dragTranslationY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dragCardScale"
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
            .testTag("image_item_card_$index"),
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
            // Circular Coral Page Number Badge (1, 2, 3...)
            Surface(
                modifier = Modifier.size(28.dp),
                shape = CircleShape,
                color = IndigoPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Thumbnail
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceMuted)
                    .clickable(onClick = onPreviewClick)
                    .testTag("image_thumbnail_$index")
            ) {
                AsyncImage(
                    model = item.localFile ?: item.uri,
                    contentDescription = "Thumbnail for ${item.displayName}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Fullscreen inspect icon overlay
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(20.dp),
                    shape = CircleShape,
                    color = TextCharcoal.copy(alpha = 0.65f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Full screen preview",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Image Filename, Dimensions, Format, and EXIF info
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
                            text = item.formatLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = IndigoPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = item.dimensionsLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FilenameUtils.formatFileSize(item.fileSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    if (item.rotationDegrees != 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "EXIF ${item.rotationDegrees}° auto-corrected",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoPrimary
                            )
                        }
                    }
                }
            }

            // Reorder Up / Down, Edit & Remove Actions
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("move_up_button_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Move page ${index + 1} up",
                            tint = if (index > 0) TextCharcoal else TextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < totalCount - 1,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("move_down_button_$index")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Move page ${index + 1} down",
                            tint = if (index < totalCount - 1) TextCharcoal else TextMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("edit_image_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.CropRotate,
                        contentDescription = "Edit ${item.displayName}",
                        tint = IndigoPrimary
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("remove_image_button_$index")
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
private fun FullScreenImagePreviewDialog(
    item: SelectedImageItem,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF20F172A))
                .testTag("fullscreen_image_preview_dialog")
        ) {
            AsyncImage(
                model = item.localFile ?: item.uri,
                contentDescription = item.displayName,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            if (newScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    ),
                contentScale = ContentScale.Fit
            )

            // Top Bar Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.formatLabel} • ${item.dimensionsLabel} • ${FilenameUtils.formatFileSize(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_fullscreen_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
