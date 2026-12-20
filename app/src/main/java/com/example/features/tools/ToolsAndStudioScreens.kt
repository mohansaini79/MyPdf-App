package com.example.features.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropRotate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.MyPdfBrandLogoIcon
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.features.pdf_settings.ImageQuality
import com.example.features.pdf_settings.PageSizeOption
import com.example.features.recent_files.RecentPdfEntity
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralPlumGradientBrush
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CoralRoseGradientBrush
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.RoseSecondary
import com.example.ui.theme.SoftPeach
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSlate
import com.example.ui.theme.WarmPeachHeaderGradientBrush
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ToolCategoryFilter(val label: String) {
    ALL("All"),
    CONVERT("Convert"),
    ORGANIZE("Organize"),
    EDIT("Edit"),
    OPTIMIZE("Optimize")
}

data class StudioToolItem(
    val id: String,
    val categoryFilter: ToolCategoryFilter,
    val sectionTitle: String,
    val title: String,
    val description: String,
    val badge: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
    val isServerBacked: Boolean = false,
    val onClick: () -> Unit
)

/**
 * All PDF Tools Screen matching the reference showcase (Screen 2):
 * - Pinned Header with MyPDF coral-rose icon + "All PDF Tools" + Search bar + Category Filter pills
 *   (All, Convert, Organize, Edit, Optimize with Deep Plum active pill)
 * - Categorized 4-column tool grids on mobile and adaptive 5-column grids on Tablet/Tab
 */
@Composable
fun ToolsCatalogScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    onOpenImageToPdf: () -> Unit,
    onOpenCameraScan: () -> Unit,
    onOpenMergePdfs: () -> Unit,
    onOpenCompressPdf: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onExportLatestPdfToImages: () -> Unit,
    onOpenSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ToolCategoryFilter.ALL) }
    var selectedServerToolDialog by remember { mutableStateOf<StudioToolItem?>(null) }

    val allTools = remember(
        onOpenImageToPdf,
        onOpenCameraScan,
        onOpenMergePdfs,
        onOpenCompressPdf,
        onOpenImageStudio,
        onExportLatestPdfToImages
    ) {
        listOf(
            // Convert
            StudioToolItem(
                id = "tool_image_to_pdf",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "Image to PDF",
                description = "Convert JPEG, PNG, and WebP photos into crisp, high-quality PDFs with direct /DCTDecode & /FlateDecode embedding.",
                badge = "On-Device",
                icon = Icons.Default.AddPhotoAlternate,
                iconTint = PlumDeep,
                iconBg = Color(0xFFF3E8FA),
                onClick = onOpenImageToPdf
            ),
            StudioToolItem(
                id = "tool_pdf_to_jpg",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "PDF to JPG",
                description = "Render and inspect PDF pages at 1800px high-DPI resolution.",
                badge = "1800px DPI",
                icon = Icons.Default.Image,
                iconTint = Color(0xFFD97706),
                iconBg = Color(0xFFFEF3C7),
                onClick = onExportLatestPdfToImages
            ),
            StudioToolItem(
                id = "tool_pdf_to_png",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "PDF to PNG",
                description = "Render lossless PNG page snapshots from your saved PDF documents.",
                badge = "Lossless",
                icon = Icons.Default.FilterNone,
                iconTint = CoralPrimary,
                iconBg = SoftPeach,
                onClick = onExportLatestPdfToImages
            ),
            StudioToolItem(
                id = "tool_pdf_to_ppt",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "PDF to PowerPoint",
                description = "Turn PDF pages into editable PowerPoint presentation slides.",
                badge = "Cloud / API",
                icon = Icons.Default.Slideshow,
                iconTint = Color(0xFFEA580C),
                iconBg = Color(0xFFFFEDD5),
                isServerBacked = true,
                onClick = {}
            ),
            StudioToolItem(
                id = "tool_pdf_to_word",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "PDF to Word",
                description = "Extract PDF pages into editable DOCX documents.",
                badge = "Cloud / API",
                icon = Icons.Default.Description,
                iconTint = Color(0xFF0284C7),
                iconBg = Color(0xFFE0F2FE),
                isServerBacked = true,
                onClick = {}
            ),
            StudioToolItem(
                id = "tool_word_to_pdf",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "Word to PDF",
                description = "Convert DOC and DOCX documents into formatted PDF files via LibreOffice/Cloud conversion engine.",
                badge = "Cloud / API",
                icon = Icons.Default.Description,
                iconTint = Color(0xFF0284C7),
                iconBg = Color(0xFFE0F2FE),
                isServerBacked = true,
                onClick = {}
            ),
            StudioToolItem(
                id = "tool_excel_to_pdf",
                categoryFilter = ToolCategoryFilter.CONVERT,
                sectionTitle = "Convert",
                title = "Excel to PDF",
                description = "Convert XLS and XLSX spreadsheets into paginated PDF tables.",
                badge = "Cloud / API",
                icon = Icons.Default.TableChart,
                iconTint = SuccessGreen,
                iconBg = SuccessContainer,
                isServerBacked = true,
                onClick = {}
            ),

            // Organize
            StudioToolItem(
                id = "tool_merge_pdfs",
                categoryFilter = ToolCategoryFilter.ORGANIZE,
                sectionTitle = "Organize",
                title = "Merge PDF",
                description = "Combine multiple PDF documents and reorder their sequence before merging.",
                badge = "On-Device",
                icon = Icons.AutoMirrored.Filled.CallMerge,
                iconTint = PlumDeep,
                iconBg = Color(0xFFF3E8FA),
                onClick = onOpenMergePdfs
            ),
            StudioToolItem(
                id = "tool_split_pdf",
                categoryFilter = ToolCategoryFilter.ORGANIZE,
                sectionTitle = "Organize",
                title = "Split PDF",
                description = "Inspect pages and export individual page ranges into separate PDF documents.",
                badge = "On-Device",
                icon = Icons.AutoMirrored.Filled.CallSplit,
                iconTint = Color(0xFFEA580C),
                iconBg = Color(0xFFFFEDD5),
                onClick = onExportLatestPdfToImages
            ),
            StudioToolItem(
                id = "tool_reorder_pages",
                categoryFilter = ToolCategoryFilter.ORGANIZE,
                sectionTitle = "Organize",
                title = "Reorder Pages",
                description = "Drag-and-drop or use arrow controls to rearrange document page order.",
                badge = "On-Device",
                icon = Icons.Default.GridView,
                iconTint = CoralPrimary,
                iconBg = SoftPeach,
                onClick = onOpenMergePdfs
            ),
            StudioToolItem(
                id = "tool_extract_pages",
                categoryFilter = ToolCategoryFilter.ORGANIZE,
                sectionTitle = "Organize",
                title = "Extract Pages",
                description = "Preview and extract specific high-resolution pages from a PDF.",
                badge = "On-Device",
                icon = Icons.Default.ContentCut,
                iconTint = PlumDeep,
                iconBg = Color(0xFFF3E8FA),
                onClick = onExportLatestPdfToImages
            ),
            StudioToolItem(
                id = "tool_rotate_pdf",
                categoryFilter = ToolCategoryFilter.ORGANIZE,
                sectionTitle = "Organize",
                title = "Rotate PDF",
                description = "Rotate pages 90°, 180°, or 270° and lock portrait or landscape orientation.",
                badge = "On-Device",
                icon = Icons.AutoMirrored.Filled.RotateRight,
                iconTint = RoseSecondary,
                iconBg = Color(0xFFFCE7F3),
                onClick = onOpenImageStudio
            ),

            // Edit
            StudioToolItem(
                id = "tool_image_editor",
                categoryFilter = ToolCategoryFilter.EDIT,
                sectionTitle = "Edit",
                title = "Edit Image",
                description = "Pre-PDF image studio: crop, rotate, perspective trim, adjust contrast, sharpness, denoising, and Clear Scan filters.",
                badge = "Studio",
                icon = Icons.Default.CropRotate,
                iconTint = SuccessGreen,
                iconBg = SuccessContainer,
                onClick = onOpenImageStudio
            ),
            StudioToolItem(
                id = "tool_edit_pdf",
                categoryFilter = ToolCategoryFilter.EDIT,
                sectionTitle = "Edit",
                title = "Edit PDF",
                description = "Open page studio to annotate, crop, adjust contrast, and re-export PDFs.",
                badge = "On-Device",
                icon = Icons.Default.EditNote,
                iconTint = PlumDeep,
                iconBg = Color(0xFFF3E8FA),
                onClick = onOpenImageStudio
            ),
            StudioToolItem(
                id = "tool_crop_pdf",
                categoryFilter = ToolCategoryFilter.EDIT,
                sectionTitle = "Edit",
                title = "Crop PDF",
                description = "Trim page borders and set A4, Letter, Square, or Freeform aspect ratios.",
                badge = "On-Device",
                icon = Icons.Default.Crop,
                iconTint = Color(0xFFD97706),
                iconBg = Color(0xFFFEF3C7),
                onClick = onOpenImageStudio
            ),
            StudioToolItem(
                id = "tool_add_watermark",
                categoryFilter = ToolCategoryFilter.EDIT,
                sectionTitle = "Edit",
                title = "Add Watermark",
                description = "Add custom text stamps and watermark captions to your pages before export.",
                badge = "On-Device",
                icon = Icons.Default.BrandingWatermark,
                iconTint = RoseSecondary,
                iconBg = Color(0xFFFCE7F3),
                onClick = onOpenImageStudio
            ),
            StudioToolItem(
                id = "tool_page_numbers",
                categoryFilter = ToolCategoryFilter.EDIT,
                sectionTitle = "Edit",
                title = "Add Page Numbers",
                description = "Stamp clean page captions or numbering overlays onto document pages.",
                badge = "On-Device",
                icon = Icons.Default.FormatListNumbered,
                iconTint = Color(0xFFD97706),
                iconBg = Color(0xFFFEF3C7),
                onClick = onOpenImageStudio
            ),
            StudioToolItem(
                id = "tool_add_signature",
                categoryFilter = ToolCategoryFilter.EDIT,
                sectionTitle = "Edit",
                title = "Add Signature",
                description = "Stamp approval text and signature blocks onto document pages.",
                badge = "On-Device",
                icon = Icons.Default.Draw,
                iconTint = PlumDeep,
                iconBg = Color(0xFFF3E8FA),
                onClick = onOpenImageStudio
            ),

            // Optimize
            StudioToolItem(
                id = "tool_compress_pdf",
                categoryFilter = ToolCategoryFilter.OPTIMIZE,
                sectionTitle = "Optimize",
                title = "Compress PDF",
                description = "Reduce PDF file size using presets or custom KB/MB targets while preserving readability.",
                badge = "KB / MB Target",
                icon = Icons.Default.Compress,
                iconTint = CoralPrimary,
                iconBg = SoftPeach,
                onClick = onOpenCompressPdf
            ),
            StudioToolItem(
                id = "tool_camera_scan",
                categoryFilter = ToolCategoryFilter.OPTIMIZE,
                sectionTitle = "Optimize",
                title = "OCR",
                description = "Capture document photos with camera and apply high-contrast Clear Scan or B&W Document filters.",
                badge = "Camera",
                icon = Icons.Default.CameraAlt,
                iconTint = CoralPrimary,
                iconBg = SoftPeach,
                onClick = onOpenCameraScan
            ),
            StudioToolItem(
                id = "tool_protect_pdf",
                categoryFilter = ToolCategoryFilter.OPTIMIZE,
                sectionTitle = "Optimize",
                title = "Protect PDF",
                description = "Encrypt PDF documents with AES password protection via security module.",
                badge = "Security",
                icon = Icons.Default.Lock,
                iconTint = PlumDeep,
                iconBg = Color(0xFFF3E8FA),
                isServerBacked = true,
                onClick = {}
            ),
            StudioToolItem(
                id = "tool_pdfa_archive",
                categoryFilter = ToolCategoryFilter.OPTIMIZE,
                sectionTitle = "Optimize",
                title = "PDF/A conversion",
                description = "Export standards-compliant archival PDF streams with embedded metadata.",
                badge = "Archival",
                icon = Icons.Default.VerifiedUser,
                iconTint = RoseSecondary,
                iconBg = Color(0xFFFCE7F3),
                onClick = onOpenImageToPdf
            )
        )
    }

    val filteredTools = remember(searchQuery, selectedCategory, allTools) {
        allTools.filter { tool ->
            val matchesCategory = selectedCategory == ToolCategoryFilter.ALL || tool.categoryFilter == selectedCategory
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase()
                tool.title.lowercase().contains(q) ||
                    tool.description.lowercase().contains(q) ||
                    tool.sectionTitle.lowercase().contains(q)
            }
            matchesCategory && matchesQuery
        }
    }

    val groupedSections = remember(filteredTools) {
        filteredTools.groupBy { it.sectionTitle }
    }

    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT
    val columnsPerRow = if (windowLayoutType == WindowLayoutType.EXPANDED) 6 else if (isWideScreen) 5 else 4

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("tools_catalog_screen")
    ) {
        // Pinned Header & Search Bar & Category Filter Pills outside LazyColumn
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tools_pinned_header"),
            color = Color.Transparent,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmPeachHeaderGradientBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Brand Row matching Screen 2 of Reference Showcase
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MyPdfBrandLogoIcon(
                            size = 42.dp,
                            cornerRadius = 12.dp
                        )
                        Column {
                            Text(
                                text = "MyPDF",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextCharcoal,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "All PDF Tools",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSlate
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = {}) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = "Notifications",
                                tint = TextCharcoal
                            )
                        }
                        IconButton(onClick = onOpenSettingsClick) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = TextCharcoal
                            )
                        }
                    }
                }

                // Rounded Search Bar ("Search tools...")
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_search_input"),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Search tools...",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceMuted,
                        unfocusedContainerColor = SurfaceMuted,
                        focusedBorderColor = CoralPrimary,
                        unfocusedBorderColor = BorderSubtle
                    )
                )

                // Category Filter Pills (All, Convert, Organize, Edit, Optimize)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolCategoryFilter.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedCategory = category }
                                .testTag("tools_category_${category.name.lowercase()}"),
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) PlumDeep else SurfaceMuted,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) PlumDeep else BorderSubtle
                            )
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) SurfaceWhite else TextCharcoal,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Categorized Tool Grid using BoxWithConstraints for responsive column counts
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = rememberResponsiveLayoutSpec(
                containerWidth = maxWidth,
                containerHeight = maxHeight,
                windowLayoutType = windowLayoutType
            )
            val dynamicColumnsPerRow = layoutSpec.toolsGridColumns

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWideScreen) 1040.dp else layoutSpec.maxSingleColumnWidth)
                    .testTag("tools_catalog_list"),
                contentPadding = PaddingValues(
                    horizontal = layoutSpec.horizontalPadding,
                    vertical = layoutSpec.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                groupedSections.forEach { (sectionTitle, sectionTools) ->
                    item(key = "section_$sectionTitle") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCharcoal,
                                fontWeight = FontWeight.Bold
                            )

                            val rows = sectionTools.chunked(dynamicColumnsPerRow)
                            rows.forEach { rowTools ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowTools.forEach { tool ->
                                        CompactReferenceToolGridCard(
                                            tool = tool,
                                            onClick = {
                                                if (tool.isServerBacked) {
                                                    selectedServerToolDialog = tool
                                                } else {
                                                    tool.onClick()
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(dynamicColumnsPerRow - rowTools.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Honest Backend Configuration / On-Device Alternative Dialog for Office/Encryption tools
    val dialogTool = selectedServerToolDialog
    if (dialogTool != null) {
        AlertDialog(
            onDismissRequest = { selectedServerToolDialog = null },
            title = {
                Text(
                    text = dialogTool.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCharcoal,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = dialogTool.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextCharcoal
                    )
                    Surface(
                        color = SoftPeach,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "MyPDF runs 100% offline by default to protect your document privacy. Office document format conversions (DOCX/PPTX/XLSX) require configuring a self-hosted LibreOffice / Gotenberg conversion endpoint in Studio Preferences, or you can use Image to PDF / Scan Document right now completely offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextCharcoal,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedServerToolDialog = null
                        onOpenImageToPdf()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Use On-Device Image to PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedServerToolDialog = null }) {
                    Text("Close", color = TextSlate)
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun CompactReferenceToolGridCard(
    tool: StudioToolItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 96.dp)
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .testTag(tool.id),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = tool.iconBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = tool.title,
                        tint = tool.iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = tool.title,
                style = MaterialTheme.typography.labelMedium,
                color = TextCharcoal,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class FilesTabSegment(val label: String) {
    RECENT("Recent"),
    ALL_FILES("All Files"),
    FAVORITES("Favorites")
}

private enum class FilesSortOrder(val label: String) {
    DATE("Date"),
    NAME("Name"),
    SIZE("Size")
}

/**
 * Files Manager Screen matching Screen 10 of the reference showcase:
 * - Pinned Header ("MyPDF" / "Your Files" + Settings icon)
 * - 3 Segmented Tabs (Recent with Coral-to-Plum gradient pill, All Files, Favorites)
 * - "Search files..." rounded bar + Sort selector
 * - File cards with Coral PDF badge, Filename, Pages & Size, Date, Favorite star, Share, and 3-dot menu
 * - Responsive 2-column grid on Tablet/Tab and single-column list on Mobile
 */
@Composable
fun FilesManagerScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    recentFiles: List<RecentPdfEntity>,
    onPreviewFileClick: (RecentPdfEntity) -> Unit,
    onOpenExternalClick: (RecentPdfEntity) -> Unit,
    onShareFileClick: (RecentPdfEntity) -> Unit,
    onExportSafClick: (RecentPdfEntity) -> Unit,
    onCompressFileClick: (RecentPdfEntity) -> Unit,
    onAddToMergeClick: (RecentPdfEntity) -> Unit,
    onDeleteFileClick: (RecentPdfEntity) -> Unit,
    onOpenSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var filterQuery by remember { mutableStateOf("") }
    var activeSegment by remember { mutableStateOf(FilesTabSegment.RECENT) }
    var sortOrder by remember { mutableStateOf(FilesSortOrder.DATE) }
    val favoritePaths = remember { mutableStateListOf<String>() }
    var pendingDeleteItem by remember { mutableStateOf<RecentPdfEntity?>(null) }

    val filteredFiles = remember(recentFiles, filterQuery, activeSegment, sortOrder, favoritePaths.size) {
        val bySegment = when (activeSegment) {
            FilesTabSegment.RECENT -> recentFiles.take(15)
            FilesTabSegment.ALL_FILES -> recentFiles
            FilesTabSegment.FAVORITES -> recentFiles.filter { it.filePath in favoritePaths }
        }
        val bySearch = if (filterQuery.isBlank()) {
            bySegment
        } else {
            bySegment.filter { it.fileName.contains(filterQuery.trim(), ignoreCase = true) }
        }
        when (sortOrder) {
            FilesSortOrder.DATE -> bySearch.sortedByDescending { it.createdAtMillis }
            FilesSortOrder.NAME -> bySearch.sortedBy { it.fileName.lowercase() }
            FilesSortOrder.SIZE -> bySearch.sortedByDescending { it.fileSizeBytes }
        }
    }

    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("files_manager_screen")
    ) {
        // Pinned Header outside LazyColumn
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("files_pinned_header"),
            color = Color.Transparent,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmPeachHeaderGradientBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Brand Row ("MyPDF" / "Your Files" + Settings icon)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MyPdfBrandLogoIcon(
                            size = 42.dp,
                            cornerRadius = 12.dp
                        )
                        Column {
                            Text(
                                text = "MyPDF",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextCharcoal,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Your Files",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSlate
                            )
                        }
                    }

                    IconButton(onClick = onOpenSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextCharcoal
                        )
                    }
                }

                // 3 Segmented Tabs (Recent | All Files | Favorites)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilesTabSegment.entries.forEach { segment ->
                            val selected = activeSegment == segment
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .then(
                                        if (selected) {
                                            Modifier.background(brush = CoralPlumGradientBrush)
                                        } else {
                                            Modifier.background(Color.Transparent)
                                        }
                                    )
                                    .clickable { activeSegment = segment }
                                    .padding(vertical = 8.dp)
                                    .testTag("files_segment_${segment.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = segment.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) SurfaceWhite else TextSlate,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Search Bar + Sort Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("files_search_input"),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Search files...",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted)
                        },
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(onClick = { filterQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceMuted,
                            unfocusedContainerColor = SurfaceMuted,
                            focusedBorderColor = CoralPrimary,
                            unfocusedBorderColor = BorderSubtle
                        )
                    )

                    // Sort Toggle Button
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val nextIndex = (FilesSortOrder.entries.indexOf(sortOrder) + 1) % FilesSortOrder.entries.size
                                sortOrder = FilesSortOrder.entries[nextIndex]
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = SoftPeach,
                        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = "Sort order",
                                tint = CoralPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = sortOrder.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = CoralPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Files List / Responsive Multi-Column Tablet & Desktop Grid
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = rememberResponsiveLayoutSpec(
                containerWidth = maxWidth,
                containerHeight = maxHeight,
                windowLayoutType = windowLayoutType
            )
            val fileCols = layoutSpec.filesGridColumns

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWideScreen) 1040.dp else layoutSpec.maxSingleColumnWidth)
                    .testTag("files_manager_list"),
                contentPadding = PaddingValues(
                    horizontal = layoutSpec.horizontalPadding,
                    vertical = layoutSpec.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredFiles.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = SoftPeach
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            tint = CoralPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (activeSegment == FilesTabSegment.FAVORITES) {
                                        "No favorite PDFs yet"
                                    } else {
                                        "No matching PDF documents"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextCharcoal,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (activeSegment == FilesTabSegment.FAVORITES) {
                                        "Tap the star icon on any saved PDF to pin it to your Favorites."
                                    } else {
                                        "Converted, merged, and compressed PDFs appear here automatically."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else if (fileCols >= 2) {
                    val rows = filteredFiles.chunked(fileCols)
                    items(rows) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowItems.forEach { item ->
                                ReferenceSavedFileCard(
                                    item = item,
                                    isFavorite = item.filePath in favoritePaths,
                                    onToggleFavorite = {
                                        if (item.filePath in favoritePaths) {
                                            favoritePaths.remove(item.filePath)
                                        } else {
                                            favoritePaths.add(item.filePath)
                                        }
                                    },
                                    onPreviewClick = { onPreviewFileClick(item) },
                                    onOpenExternalClick = { onOpenExternalClick(item) },
                                    onShareClick = { onShareFileClick(item) },
                                    onExportSafClick = { onExportSafClick(item) },
                                    onCompressClick = { onCompressFileClick(item) },
                                    onAddToMergeClick = { onAddToMergeClick(item) },
                                    onDeleteClick = { pendingDeleteItem = item },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(fileCols - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filteredFiles, key = { it.id }) { item ->
                        ReferenceSavedFileCard(
                            item = item,
                            isFavorite = item.filePath in favoritePaths,
                            onToggleFavorite = {
                                if (item.filePath in favoritePaths) {
                                    favoritePaths.remove(item.filePath)
                                } else {
                                    favoritePaths.add(item.filePath)
                                }
                            },
                            onPreviewClick = { onPreviewFileClick(item) },
                            onOpenExternalClick = { onOpenExternalClick(item) },
                            onShareClick = { onShareFileClick(item) },
                            onExportSafClick = { onExportSafClick(item) },
                            onCompressClick = { onCompressFileClick(item) },
                            onAddToMergeClick = { onAddToMergeClick(item) },
                            onDeleteClick = { pendingDeleteItem = item },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    val itemToDelete = pendingDeleteItem
    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = {
                Text(
                    text = "Delete PDF File?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCharcoal,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to remove \"${itemToDelete.fileName}\" from your saved files?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFileClick(itemToDelete)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text("Cancel", color = TextSlate)
                }
            },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun ReferenceSavedFileCard(
    item: RecentPdfEntity,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPreviewClick: () -> Unit,
    onOpenExternalClick: () -> Unit,
    onShareClick: () -> Unit,
    onExportSafClick: () -> Unit,
    onCompressClick: () -> Unit,
    onAddToMergeClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actualSize = remember(item.filePath, item.fileSizeBytes) {
        File(item.filePath).takeIf { it.exists() }?.length() ?: item.fileSizeBytes
    }
    val dateLabel = remember(item.createdAtMillis) {
        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US).format(Date(item.createdAtMillis))
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .clickable(onClick = onPreviewClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Coral PDF Icon Badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brush = CoralRoseGradientBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.pageCount} page${if (item.pageCount == 1) "" else "s"} • ${FilenameUtils.formatFileSize(actualSize)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Star Favorite Button, Share Button, 3-dot Menu
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color(0xFFF59E0B) else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share ${item.fileName}",
                        tint = TextCharcoal,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More actions",
                            tint = TextCharcoal,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Built-in PDF Preview") },
                            leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onPreviewClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open in External Viewer") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenExternalClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Compress PDF") },
                            leadingIcon = { Icon(Icons.Default.Compress, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onCompressClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Merge Queue") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onAddToMergeClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save Copy to Folder") },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onExportSafClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete File", color = ErrorRed) },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ErrorRed) },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Application Settings Screen with a pinned Top Header outside the LazyColumn.
 */
@Composable
fun AppSettingsScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    isDarkMode: Boolean,
    defaultPageSize: PageSizeOption,
    defaultQuality: ImageQuality,
    onToggleDarkMode: (Boolean) -> Unit,
    onDefaultPageSizeChange: (PageSizeOption) -> Unit,
    onDefaultQualityChange: (ImageQuality) -> Unit,
    onClearPreviewCacheClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("app_settings_screen")
    ) {
        // Pinned Header outside LazyColumn
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_settings_pinned_header"),
            color = Color.Transparent,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmPeachHeaderGradientBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MyPdfBrandLogoIcon(
                    size = 42.dp,
                    cornerRadius = 12.dp
                )
                Column {
                    Text(
                        text = "Studio Preferences & Architecture",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextCharcoal,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Configure theme, default PDF fidelity, and local storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSlate
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val layoutSpec = rememberResponsiveLayoutSpec(
                containerWidth = maxWidth,
                containerHeight = maxHeight,
                windowLayoutType = windowLayoutType
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = layoutSpec.maxSingleColumnWidth),
                contentPadding = PaddingValues(
                    horizontal = layoutSpec.horizontalPadding,
                    vertical = layoutSpec.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    modifier = Modifier.size(42.dp),
                                    shape = CircleShape,
                                    color = SoftPeach
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = CoralPrimary)
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Dark Mode Theme",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextCharcoal,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Switch between Warm Ivory Light and Deep Plum Dark palettes",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSlate
                                    )
                                }
                            }
                            Switch(
                                checked = isDarkMode,
                                onCheckedChange = onToggleDarkMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SurfaceWhite,
                                    checkedTrackColor = CoralPrimary
                                ),
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.HighQuality, contentDescription = null, tint = CoralPrimary)
                                Text(
                                    text = "PDF Rendering Engine Specification",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextCharcoal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "• Original Quality Mode embeds unrotated baseline JPEGs via direct /DCTDecode byte passthrough (0% recompression loss).\n" +
                                    "• PNG, WebP, and rotated images use Deflater.BEST_COMPRESSION lossless 24-bit RGB /FlateDecode streams.\n" +
                                    "• Every page embeds /Interpolate true, 4-decimal sub-point coordinate precision, and /PrintScaling /None.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSlate
                            )
                            OutlinedButton(
                                onClick = onClearPreviewCacheClick,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Clear Temporary Preview & Edit Cache", color = CoralPrimary)
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = SuccessGreen)
                            Column {
                                Text(
                                    text = "MyPDF Ultimate Studio • Built by Mohan Saini",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextCharcoal,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "100% On-Device Privacy • Zero Cloud Uploads Required",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
