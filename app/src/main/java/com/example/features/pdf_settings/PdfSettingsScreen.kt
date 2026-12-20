package com.example.features.pdf_settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Padding
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.AnimatedPageBlueprintVisualizer
import com.example.core.adaptive.StaggeredAnimatedReveal
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.features.image_selection.SelectedImageItem
import com.example.ui.theme.BorderFocused
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSlate
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfSettingsScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    settings: PdfSettings,
    selectedImages: List<SelectedImageItem>,
    onBackClick: () -> Unit,
    onFilenameChange: (String) -> Unit,
    onPageSizeChange: (PageSizeOption) -> Unit,
    onOrientationChange: (PageOrientation) -> Unit,
    onPlacementChange: (ImagePlacement) -> Unit,
    onMarginChange: (PageMargin) -> Unit,
    onQualityChange: (ImageQuality) -> Unit,
    onPreviewPdfClick: () -> Unit,
    onGeneratePdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sanitizedPreviewName = remember(settings.customFilename) {
        FilenameUtils.sanitizePdfFilename(settings.customFilename)
    }
    val firstImgW = selectedImages.firstOrNull()?.displayWidth ?: 1200
    val firstImgH = selectedImages.firstOrNull()?.displayHeight ?: 1600
    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Pinned TopAppBar Header (stays fixed at the top while main settings scroll)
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
                            text = "PDF Settings",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal
                        )
                        Text(
                            text = "${selectedImages.size} page${if (selectedImages.size == 1) "" else "s"} • $sanitizedPreviewName",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Arrange Images",
                            tint = TextCharcoal
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceWhite
                )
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
                        )
                        .testTag("pdf_settings_list"),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left Pane: Interactive Animated Page Blueprint + Filename + Quality
                    Column(
                        modifier = Modifier
                            .weight(layoutSpec.leftPaneWeight)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                    StaggeredAnimatedReveal(index = 0) {
                        AnimatedPageBlueprintVisualizer(
                            settings = settings,
                            sampleImageWidthPx = firstImgW,
                            sampleImageHeightPx = firstImgH
                        )
                    }

                    StaggeredAnimatedReveal(index = 1) {
                        FilenameSettingsCard(
                            customFilename = settings.customFilename,
                            sanitizedPreviewName = sanitizedPreviewName,
                            onFilenameChange = onFilenameChange
                        )
                    }

                    StaggeredAnimatedReveal(index = 2) {
                        QualitySettingsCard(
                            selectedQuality = settings.quality,
                            onQualityChange = onQualityChange
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                    // Right Pane: Page Size, Orientation, Image Placement, and Margins
                    Column(
                        modifier = Modifier
                            .weight(layoutSpec.rightPaneWeight)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        StaggeredAnimatedReveal(index = 0) {
                            PageSizeSettingsCard(
                                selectedPageSize = settings.pageSize,
                                onPageSizeChange = onPageSizeChange
                            )
                        }

                        StaggeredAnimatedReveal(index = 1) {
                            OrientationSettingsCard(
                                selectedOrientation = settings.orientation,
                                onOrientationChange = onOrientationChange
                            )
                        }

                        StaggeredAnimatedReveal(index = 2) {
                            PlacementSettingsCard(
                                selectedPlacement = settings.placement,
                                onPlacementChange = onPlacementChange
                            )
                        }

                        StaggeredAnimatedReveal(index = 3) {
                            MarginSettingsCard(
                                selectedMargin = settings.margin,
                                onMarginChange = onMarginChange
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            } else {
                // Mobile & Portrait Tablet Layout: Single-column LazyColumn below pinned header
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = layoutSpec.maxSingleColumnWidth)
                            .testTag("pdf_settings_list"),
                        contentPadding = PaddingValues(
                            horizontal = layoutSpec.horizontalPadding,
                            vertical = layoutSpec.verticalPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                    // Live Interactive Page Blueprint Visualizer
                    item {
                        StaggeredAnimatedReveal(index = 0) {
                            AnimatedPageBlueprintVisualizer(
                                settings = settings,
                                sampleImageWidthPx = firstImgW,
                                sampleImageHeightPx = firstImgH
                            )
                        }
                    }

                    // 1. Custom Output Filename
                    item {
                        StaggeredAnimatedReveal(index = 1) {
                            FilenameSettingsCard(
                                customFilename = settings.customFilename,
                                sanitizedPreviewName = sanitizedPreviewName,
                                onFilenameChange = onFilenameChange
                            )
                        }
                    }

                    // 2. Image Quality (Most critical section)
                    item {
                        StaggeredAnimatedReveal(index = 2) {
                            QualitySettingsCard(
                                selectedQuality = settings.quality,
                                onQualityChange = onQualityChange
                            )
                        }
                    }

                    // 3. Page Size
                    item {
                        StaggeredAnimatedReveal(index = 3) {
                            PageSizeSettingsCard(
                                selectedPageSize = settings.pageSize,
                                onPageSizeChange = onPageSizeChange
                            )
                        }
                    }

                    // 4. Page Orientation
                    item {
                        StaggeredAnimatedReveal(index = 4) {
                            OrientationSettingsCard(
                                selectedOrientation = settings.orientation,
                                onOrientationChange = onOrientationChange
                            )
                        }
                    }

                    // 5. Image Placement
                    item {
                        StaggeredAnimatedReveal(index = 5) {
                            PlacementSettingsCard(
                                selectedPlacement = settings.placement,
                                onPlacementChange = onPlacementChange
                            )
                        }
                    }

                    // 6. Margins
                    item {
                        StaggeredAnimatedReveal(index = 6) {
                            MarginSettingsCard(
                                selectedMargin = settings.margin,
                                onMarginChange = onMarginChange
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
        }

        // Sticky Bottom Bar: Preview PDF & Generate PDF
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
                        onClick = onPreviewPdfClick,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .pressScaleEffect()
                            .testTag("preview_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, IndigoPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Preview PDF",
                            color = IndigoPrimary,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Button(
                        onClick = onGeneratePdfClick,
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 52.dp)
                            .pressScaleEffect()
                            .testTag("generate_save_pdf_button"),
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
                            text = "Create PDF",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilenameSettingsCard(
    customFilename: String,
    sanitizedPreviewName: String,
    onFilenameChange: (String) -> Unit
) {
    SettingsSectionCard(
        icon = Icons.Default.Description,
        title = "Output Filename",
        subtitle = "Automatically appends .pdf and sanitizes invalid characters"
    ) {
        OutlinedTextField(
            value = customFilename,
            onValueChange = onFilenameChange,
            label = { Text("Document Filename") },
            suffix = { Text(".pdf", color = TextMuted) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("filename_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = IndigoPrimary,
                unfocusedBorderColor = BorderSubtle
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Will be saved as: $sanitizedPreviewName",
            style = MaterialTheme.typography.labelSmall,
            color = IndigoPrimary
        )
    }
}

@Composable
private fun QualitySettingsCard(
    selectedQuality: ImageQuality,
    onQualityChange: (ImageQuality) -> Unit
) {
    SettingsSectionCard(
        icon = Icons.Default.HighQuality,
        title = "Image Quality & Resolution",
        subtitle = "Original Quality preserves every source pixel without downsampling"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ImageQuality.entries.forEach { option ->
                val isSelected = selectedQuality == option
                QualityOptionRow(
                    option = option,
                    isSelected = isSelected,
                    onClick = { onQualityChange(option) }
                )
            }
        }
    }
}

@Composable
private fun PageSizeSettingsCard(
    selectedPageSize: PageSizeOption,
    onPageSizeChange: (PageSizeOption) -> Unit
) {
    SettingsSectionCard(
        icon = Icons.Default.AspectRatio,
        title = "Page Size",
        subtitle = "Standard print dimensions or exact image proportions"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PageSizeOption.entries.forEach { option ->
                SelectableSettingRow(
                    title = option.title,
                    subtitle = option.subtitle,
                    isSelected = selectedPageSize == option,
                    testTag = "page_size_${option.name.lowercase()}",
                    onClick = { onPageSizeChange(option) }
                )
            }
        }
    }
}

@Composable
private fun OrientationSettingsCard(
    selectedOrientation: PageOrientation,
    onOrientationChange: (PageOrientation) -> Unit
) {
    SettingsSectionCard(
        icon = Icons.Default.ScreenRotation,
        title = "Page Orientation",
        subtitle = "Auto-detect per photo or lock all pages to Portrait/Landscape"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PageOrientation.entries.forEach { option ->
                val selected = selectedOrientation == option
                val bgColor by animateColorAsState(
                    targetValue = if (selected) IndigoLight else SurfaceMuted,
                    animationSpec = tween(220),
                    label = "orientationBg"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .pressScaleEffect()
                        .clickable { onOrientationChange(option) }
                        .testTag("orientation_${option.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) BorderFocused else BorderSubtle
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) IndigoPrimary else TextCharcoal,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when (option) {
                                PageOrientation.AUTO -> "Smart Match"
                                PageOrientation.PORTRAIT -> "Vertical"
                                PageOrientation.LANDSCAPE -> "Horizontal"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacementSettingsCard(
    selectedPlacement: ImagePlacement,
    onPlacementChange: (ImagePlacement) -> Unit
) {
    SettingsSectionCard(
        icon = Icons.Default.FitScreen,
        title = "Image Placement",
        subtitle = "Aspect ratios are strictly preserved — images are never stretched"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ImagePlacement.entries.forEach { option ->
                SelectableSettingRow(
                    title = option.title,
                    subtitle = option.subtitle,
                    isSelected = selectedPlacement == option,
                    testTag = "placement_${option.name.lowercase()}",
                    onClick = { onPlacementChange(option) }
                )
            }

            // Explicit animated cropping warning for Fill Page
            val warning = selectedPlacement.cropsWarning
            AnimatedVisibility(
                visible = warning != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("fill_page_crop_warning"),
                    shape = RoundedCornerShape(12.dp),
                    color = WarningContainer,
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = warning ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextCharcoal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarginSettingsCard(
    selectedMargin: PageMargin,
    onMarginChange: (PageMargin) -> Unit
) {
    SettingsSectionCard(
        icon = Icons.Default.Padding,
        title = "Page Margins",
        subtitle = "White border space around each placed image"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PageMargin.entries.forEach { option ->
                val selected = selectedMargin == option
                val bgColor by animateColorAsState(
                    targetValue = if (selected) IndigoLight else SurfaceMuted,
                    animationSpec = tween(220),
                    label = "marginBg"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .pressScaleEffect()
                        .clickable { onMarginChange(option) }
                        .testTag("margin_${option.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) BorderFocused else BorderSubtle
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) IndigoPrimary else TextCharcoal
                        )
                        Text(
                            text = "${option.marginPoints.toInt()} pt",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = IndigoLight
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextCharcoal
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun QualityOptionRow(
    option: ImageQuality,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) IndigoLight else SurfaceMuted,
        animationSpec = tween(220),
        label = "qualityRowBg"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .testTag("quality_${option.name.lowercase()}"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) BorderFocused else BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = IndigoPrimary)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = option.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextCharcoal,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = if (isSelected) IndigoPrimary else IndigoContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = option.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) SurfaceWhite else IndigoPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
            }
        }
    }
}

@Composable
private fun SelectableSettingRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) IndigoLight else SurfaceMuted,
        animationSpec = tween(220),
        label = "selectableRowBg"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) BorderFocused else BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) IndigoPrimary else TextCharcoal
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = IndigoPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
