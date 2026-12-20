package com.example.features.image_editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.features.image_selection.ImageInspector
import com.example.features.image_selection.SelectedImageItem
import com.example.ui.theme.BorderFocused
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private enum class EditorTab(val title: String) {
    CROP_ROTATE("Crop & Rotate"),
    ADJUST("Adjust"),
    FILTERS("Doc Filters"),
    ANNOTATE("Text Overlay")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    imageItem: SelectedImageItem,
    isSavingEdit: Boolean,
    onCancelClick: () -> Unit,
    onSaveEditedImage: (ImageEditConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val editorService = remember { ImageEditorService() }

    var currentConfig by remember(imageItem.id) { mutableStateOf(ImageEditConfig()) }
    val undoStack = remember(imageItem.id) { mutableStateListOf<ImageEditConfig>() }
    val redoStack = remember(imageItem.id) { mutableStateListOf<ImageEditConfig>() }

    var activeTab by remember { mutableStateOf(EditorTab.CROP_ROTATE) }
    var showOriginalCompare by remember { mutableStateOf(false) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    var workingPreviewSource by remember(imageItem.id) { mutableStateOf<Bitmap?>(null) }
    var renderedPreviewBitmap by remember(imageItem.id) { mutableStateOf<Bitmap?>(null) }

    // Load a high-clarity working bitmap (~1200px max edge) for instant 60fps interactive preview
    LaunchedEffect(imageItem) {
        withContext(Dispatchers.IO) {
            try {
                val bytes = ImageInspector.openStream(context, imageItem).use { it.readBytes() }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val maxSide = max(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (maxSide / sampleSize > 1400) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                workingPreviewSource = bmp
            } catch (_: Throwable) {
                // Ignore preview decode error
            }
        }
    }

    // Re-compute edited preview whenever currentConfig or showOriginalCompare changes
    LaunchedEffect(workingPreviewSource, currentConfig, showOriginalCompare) {
        val src = workingPreviewSource ?: return@LaunchedEffect
        val preview = withContext(Dispatchers.Default) {
            if (showOriginalCompare) {
                src
            } else {
                editorService.applyEditsToBitmap(src, currentConfig)
            }
        }
        renderedPreviewBitmap = preview
    }

    val pushEdit: (ImageEditConfig) -> Unit = { next ->
        undoStack.add(currentConfig)
        redoStack.clear()
        currentConfig = next
    }

    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("image_editor_screen")
    ) {
        // Pinned TopAppBar Header outside scrollable controls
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
                            text = "Image Studio Editor",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal
                        )
                        Text(
                            text = "${imageItem.displayName} • ${imageItem.dimensionsLabel} (Non-Destructive)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCancelClick,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Cancel editing",
                            tint = TextCharcoal
                        )
                    }
                },
                actions = {
                    // Undo
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(currentConfig)
                                currentConfig = prev
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (undoStack.isNotEmpty()) TextCharcoal else TextMuted.copy(alpha = 0.35f)
                        )
                    }

                    // Redo
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(currentConfig)
                                currentConfig = next
                            }
                        },
                        enabled = redoStack.isNotEmpty(),
                        modifier = Modifier.testTag("editor_redo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (redoStack.isNotEmpty()) TextCharcoal else TextMuted.copy(alpha = 0.35f)
                        )
                    }

                    // Before / After Toggle
                    IconButton(
                        onClick = { showOriginalCompare = !showOriginalCompare },
                        modifier = Modifier.testTag("editor_compare_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Compare,
                            contentDescription = "Compare Before and After",
                            tint = if (showOriginalCompare) IndigoPrimary else TextCharcoal
                        )
                    }

                    // Reset
                    IconButton(
                        onClick = {
                            if (currentConfig.hasChanges) {
                                pushEdit(ImageEditConfig())
                            }
                        },
                        enabled = currentConfig.hasChanges,
                        modifier = Modifier.testTag("editor_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset to Original",
                            tint = if (currentConfig.hasChanges) IndigoPrimary else TextMuted.copy(alpha = 0.35f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }

        // Main Body: Responsive Split on Wide Landscape Tablet/Desktop or Stacked Canvas + Controls on Mobile/Portrait Tablet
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
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                // Left: Interactive Zoomable Image Canvas
                EditorCanvasBox(
                    bitmap = renderedPreviewBitmap,
                    showOriginalCompare = showOriginalCompare,
                    zoomScale = zoomScale,
                    panX = panX,
                    panY = panY,
                    onZoomPan = { z, px, py ->
                        zoomScale = z
                        panX = px
                        panY = py
                    },
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                )

                // Right: Scrollable Tool Controls Panel
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .background(SurfaceWhite)
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    EditorTabsRow(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it }
                    )

                    EditorActiveToolPanel(
                        activeTab = activeTab,
                        config = currentConfig,
                        onUpdateConfig = pushEdit
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    EditorActionButtonsRow(
                        isSavingEdit = isSavingEdit,
                        onCancelClick = onCancelClick,
                        onSaveClick = { onSaveEditedImage(currentConfig) }
                    )
                }
                }
            } else {
                // Mobile & Portrait Tablet Layout: Canvas on top, scrollable tool panel below, sticky bottom bar
                Column(modifier = Modifier.fillMaxSize()) {
            EditorCanvasBox(
                bitmap = renderedPreviewBitmap,
                showOriginalCompare = showOriginalCompare,
                zoomScale = zoomScale,
                panX = panX,
                panY = panY,
                onZoomPan = { z, px, py ->
                    zoomScale = z
                    panX = px
                    panY = py
                },
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxWidth()
            )

            Surface(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxWidth(),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Pinned Tool Category Tabs
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        EditorTabsRow(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it }
                        )
                    }

                    // Scrollable Tool Controls
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        EditorActiveToolPanel(
                            activeTab = activeTab,
                            config = currentConfig,
                            onUpdateConfig = pushEdit
                        )
                    }

                    // Pinned Bottom Save / Cancel Bar
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = SurfaceWhite,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            EditorActionButtonsRow(
                                isSavingEdit = isSavingEdit,
                                onCancelClick = onCancelClick,
                                onSaveClick = { onSaveEditedImage(currentConfig) }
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

@Composable
private fun EditorCanvasBox(
    bitmap: Bitmap?,
    showOriginalCompare: Boolean,
    zoomScale: Float,
    panX: Float,
    panY: Float,
    onZoomPan: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(SurfaceMuted)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap == null) {
            CircularProgressIndicator(color = IndigoPrimary)
        } else {
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (zoomScale * zoom).coerceIn(1f, 4f)
                            val nx = if (newScale > 1f) panX + pan.x else 0f
                            val ny = if (newScale > 1f) panY + pan.y else 0f
                            onZoomPan(newScale, nx, ny)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Edited Image Preview",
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

            if (showOriginalCompare) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = IndigoPrimary
                ) {
                    Text(
                        text = "Showing Original (Before Edits)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            } else if (bitmap.width > 0 && bitmap.height > 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = TextCharcoal.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = "Preview Ratio: ${bitmap.width} × ${bitmap.height} • Full-Res Export Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = SurfaceWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorTabsRow(
    activeTab: EditorTab,
    onSelectTab: (EditorTab) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(EditorTab.entries) { tab ->
            val selected = activeTab == tab
            FilterChip(
                selected = selected,
                onClick = { onSelectTab(tab) },
                label = {
                    Text(
                        text = tab.title,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = when (tab) {
                            EditorTab.CROP_ROTATE -> Icons.Default.Crop
                            EditorTab.ADJUST -> Icons.Default.Tune
                            EditorTab.FILTERS -> Icons.Default.AutoFixHigh
                            EditorTab.ANNOTATE -> Icons.Default.TextFields
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun EditorActiveToolPanel(
    activeTab: EditorTab,
    config: ImageEditConfig,
    onUpdateConfig: (ImageEditConfig) -> Unit
) {
    when (activeTab) {
        EditorTab.CROP_ROTATE -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Rotate & Flip",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onUpdateConfig(config.copy(rotation90Steps = (config.rotation90Steps + 3) % 4))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_rotate_left_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("-90°")
                    }

                    OutlinedButton(
                        onClick = {
                            onUpdateConfig(config.copy(rotation90Steps = (config.rotation90Steps + 1) % 4))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_rotate_right_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+90°")
                    }

                    OutlinedButton(
                        onClick = {
                            onUpdateConfig(config.copy(flipHorizontal = !config.flipHorizontal))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_flip_h_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Flip H")
                    }

                    OutlinedButton(
                        onClick = {
                            onUpdateConfig(config.copy(flipVertical = !config.flipVertical))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_flip_v_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Flip V")
                    }
                }

                // Fine Straighten Slider
                LabeledSliderRow(
                    label = "Fine Straighten",
                    valueLabel = String.format(Locale.US, "%+.1f°", config.fineStraightenDegrees),
                    value = config.fineStraightenDegrees,
                    valueRange = -15f..15f,
                    onValueChange = { onUpdateConfig(config.copy(fineStraightenDegrees = it)) }
                )

                Text(
                    text = "Crop Aspect Ratio",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AspectRatioPreset.entries) { preset ->
                        val selected = config.aspectPreset == preset
                        Surface(
                            modifier = Modifier
                                .clickable { onUpdateConfig(config.copy(aspectPreset = preset)) }
                                .testTag("editor_aspect_${preset.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) IndigoLight else SurfaceMuted,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) BorderFocused else BorderSubtle
                            )
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) IndigoPrimary else TextCharcoal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Symmetric Edge Trim / Crop Margin Slider
                val currentTrim = ((config.cropLeftFraction + config.cropTopFraction) * 50f).roundToInt()
                LabeledSliderRow(
                    label = "Edge Trim / Border Crop",
                    valueLabel = "$currentTrim%",
                    value = config.cropLeftFraction,
                    valueRange = 0f..0.25f,
                    onValueChange = { trim ->
                        onUpdateConfig(
                            config.copy(
                                cropLeftFraction = trim,
                                cropTopFraction = trim,
                                cropRightFraction = 1f - trim,
                                cropBottomFraction = 1f - trim
                            )
                        )
                    }
                )
            }
        }

        EditorTab.ADJUST -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledSliderRow(
                    label = "Brightness",
                    valueLabel = String.format(Locale.US, "%+d%%", (config.brightness * 100).roundToInt()),
                    value = config.brightness,
                    valueRange = -0.45f..0.45f,
                    onValueChange = { onUpdateConfig(config.copy(brightness = it)) }
                )

                LabeledSliderRow(
                    label = "Contrast",
                    valueLabel = "${(config.contrast * 100).roundToInt()}%",
                    value = config.contrast,
                    valueRange = 0.5f..1.8f,
                    onValueChange = { onUpdateConfig(config.copy(contrast = it)) }
                )

                LabeledSliderRow(
                    label = "Sharpness",
                    valueLabel = "${(config.sharpness * 100).roundToInt()}%",
                    value = config.sharpness,
                    valueRange = 0f..1f,
                    onValueChange = { onUpdateConfig(config.copy(sharpness = it)) }
                )

                LabeledSliderRow(
                    label = "Denoising",
                    valueLabel = "${(config.denoise * 100).roundToInt()}%",
                    value = config.denoise,
                    valueRange = 0f..1f,
                    onValueChange = { onUpdateConfig(config.copy(denoise = it)) }
                )

                LabeledSliderRow(
                    label = "Saturation",
                    valueLabel = "${(config.saturation * 100).roundToInt()}%",
                    value = config.saturation,
                    valueRange = 0f..1.8f,
                    onValueChange = { onUpdateConfig(config.copy(saturation = it)) }
                )
            }
        }

        EditorTab.FILTERS -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DocumentFilterMode.entries.forEach { mode ->
                    val selected = config.filterMode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateConfig(config.copy(filterMode = mode)) }
                            .testTag("editor_filter_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) IndigoLight else SurfaceMuted,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) BorderFocused else BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) IndigoPrimary else TextCharcoal,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = IndigoPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        EditorTab.ANNOTATE -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add Stamp / Page Caption Overlay",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal
                )
                OutlinedTextField(
                    value = config.overlayText,
                    onValueChange = { onUpdateConfig(config.copy(overlayText = it)) },
                    label = { Text("Annotation / Stamp Text") },
                    placeholder = { Text("e.g., Exhibit A • Approved • Confidential") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_overlay_text_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextCharcoal)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = IndigoPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = IndigoPrimary,
                activeTrackColor = IndigoPrimary
            )
        )
    }
}

@Composable
private fun EditorActionButtonsRow(
    isSavingEdit: Boolean,
    onCancelClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onCancelClick,
            enabled = !isSavingEdit,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .pressScaleEffect()
                .testTag("editor_cancel_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Text("Cancel", color = TextCharcoal)
        }

        Button(
            onClick = onSaveClick,
            enabled = !isSavingEdit,
            modifier = Modifier
                .weight(1.3f)
                .heightIn(min = 50.dp)
                .pressScaleEffect()
                .testTag("editor_apply_save_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
        ) {
            if (isSavingEdit) {
                CircularProgressIndicator(
                    color = SurfaceWhite,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Applying Edits…")
            } else {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Apply Edits")
            }
        }
    }
}
