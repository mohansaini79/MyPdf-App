package com.example.features.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.adaptive.MyPdfBrandLogoIcon
import com.example.core.adaptive.StaggeredAnimatedReveal
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.gentleFloatingAnimation
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.features.recent_files.RecentPdfEntity
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralGradientButtonBrush
import com.example.ui.theme.CoralPlumGradientBrush
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CoralRoseGradientBrush
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoseSecondary
import com.example.ui.theme.SoftPeach
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSlate
import com.example.ui.theme.WarmPeach
import com.example.ui.theme.WarmPeachHeaderGradientBrush
import java.io.File

@Composable
fun HomeScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    recentFiles: List<RecentPdfEntity>,
    selectedImageCount: Int,
    onSelectImagesClick: () -> Unit,
    onBrowseDocumentsClick: () -> Unit,
    onTakePhotoClick: () -> Unit,
    onLoadSampleImagesClick: () -> Unit,
    onResumeSelectionClick: () -> Unit,
    onEditImageStudioClick: () -> Unit = {},
    onMergePdfsClick: () -> Unit = {},
    onCompressPdfClick: () -> Unit = {},
    onOpenToolsStudioClick: () -> Unit = {},
    onOpenFilesTabClick: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onPreviewRecentClick: (RecentPdfEntity) -> Unit,
    onOpenRecentExternalClick: (RecentPdfEntity) -> Unit,
    onShareRecentClick: (RecentPdfEntity) -> Unit,
    onExportRecentSafClick: (RecentPdfEntity) -> Unit,
    onDeleteRecentClick: (RecentPdfEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Pinned Top Header with Warm Peach Gradient Background (extends edge-to-edge up behind status bar)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_pinned_header"),
            color = Color.Transparent,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WarmPeachHeaderGradientBrush)
                        .statusBarsPadding()
                        .padding(horizontal = if (isWideScreen) 24.dp else 18.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HomeTopHeader(
                        onNotificationClick = onNotificationClick,
                        onSettingsClick = onOpenSettingsClick
                    )
                }
                androidx.compose.material3.HorizontalDivider(
                    thickness = 1.dp,
                    color = BorderSubtle
                )
            }
        }

        // Scrollable Main Content Area using BoxWithConstraints (Compose equivalent of LayoutBuilder/MediaQuery)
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
                // Canonical Two-Pane Split Layout for Wide Desktop & Landscape Tablets (container >= 720.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = layoutSpec.horizontalPadding,
                            vertical = layoutSpec.verticalPadding
                        )
                        .testTag("home_screen_tablet_split"),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left Pane: Hero, Primary Coral-to-Plum Card, 4 Quick Action Cards & Secondary Actions
                    Column(
                        modifier = Modifier
                            .weight(layoutSpec.leftPaneWeight)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AnimatedVisibility(
                            visible = selectedImageCount > 0,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            ActiveSelectionBanner(
                                count = selectedImageCount,
                                onResumeClick = onResumeSelectionClick
                            )
                        }

                        StaggeredAnimatedReveal(index = 0) {
                            HomeHeroBannerSection()
                        }

                        StaggeredAnimatedReveal(index = 1) {
                            PrimaryImageToPdfGradientCard(
                                onClick = onSelectImagesClick
                            )
                        }

                        StaggeredAnimatedReveal(index = 2) {
                            QuickActionsFourCardRow(
                                onScanDocumentClick = onTakePhotoClick,
                                onEditImageClick = onEditImageStudioClick,
                                onCompressPdfClick = onCompressPdfClick,
                                onMoreToolsClick = onOpenToolsStudioClick
                            )
                        }

                        StaggeredAnimatedReveal(index = 3) {
                            SecondaryUtilityActionsStrip(
                                onMergePdfsClick = onMergePdfsClick,
                                onBrowseFilesClick = onBrowseDocumentsClick,
                                onLoadSampleImagesClick = onLoadSampleImagesClick
                            )
                        }

                        StaggeredAnimatedReveal(index = 4) {
                            MinimalCreatorSignature()
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Right Pane: Pinned Recent Conversions Header + Adaptive Grid of Saved PDFs
                    Column(
                        modifier = Modifier
                            .weight(layoutSpec.rightPaneWeight)
                            .fillMaxHeight()
                    ) {
                        StaggeredAnimatedReveal(index = 0) {
                            RecentConversionsHeader(
                                count = recentFiles.size,
                                onSeeAllClick = onOpenFilesTabClick
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (recentFiles.isEmpty()) {
                            StaggeredAnimatedReveal(index = 1) {
                                EmptyRecentFilesCard(onSelectImagesClick = onSelectImagesClick)
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 280.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("home_recent_grid"),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(
                                    items = recentFiles,
                                    key = { it.id }
                                ) { recentItem ->
                                    RecentConversionItemCard(
                                        item = recentItem,
                                        onPreviewClick = { onPreviewRecentClick(recentItem) },
                                        onOpenExternalClick = { onOpenRecentExternalClick(recentItem) },
                                        onShareClick = { onShareRecentClick(recentItem) },
                                        onExportSafClick = { onExportRecentSafClick(recentItem) },
                                        onDeleteClick = { onDeleteRecentClick(recentItem) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Mobile (< 600.dp) & Portrait Tablet (600..839.dp) Layout:
                // Full-width ergonomic container (up to 760.dp on Medium Tablet, 600.dp on Compact Mobile)
                // with 2-column Recent Conversions grid on Medium Portrait Tablets
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = layoutSpec.maxSingleColumnWidth)
                            .testTag("home_screen_list"),
                        contentPadding = PaddingValues(
                            horizontal = layoutSpec.horizontalPadding,
                            vertical = layoutSpec.verticalPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (selectedImageCount > 0) {
                            item {
                                StaggeredAnimatedReveal(index = 0) {
                                    ActiveSelectionBanner(
                                        count = selectedImageCount,
                                        onResumeClick = onResumeSelectionClick
                                    )
                                }
                            }
                        }

                        item {
                            StaggeredAnimatedReveal(index = 0) {
                                HomeHeroBannerSection()
                            }
                        }

                        item {
                            StaggeredAnimatedReveal(index = 1) {
                                PrimaryImageToPdfGradientCard(
                                    onClick = onSelectImagesClick
                                )
                            }
                        }

                        item {
                            StaggeredAnimatedReveal(index = 2) {
                                QuickActionsFourCardRow(
                                    onScanDocumentClick = onTakePhotoClick,
                                    onEditImageClick = onEditImageStudioClick,
                                    onCompressPdfClick = onCompressPdfClick,
                                    onMoreToolsClick = onOpenToolsStudioClick
                                )
                            }
                        }

                        item {
                            StaggeredAnimatedReveal(index = 3) {
                                SecondaryUtilityActionsStrip(
                                    onMergePdfsClick = onMergePdfsClick,
                                    onBrowseFilesClick = onBrowseDocumentsClick,
                                    onLoadSampleImagesClick = onLoadSampleImagesClick
                                )
                            }
                        }

                        item {
                            StaggeredAnimatedReveal(index = 4) {
                                RecentConversionsHeader(
                                    count = recentFiles.size,
                                    onSeeAllClick = onOpenFilesTabClick
                                )
                            }
                        }

                        if (recentFiles.isEmpty()) {
                            item {
                                StaggeredAnimatedReveal(index = 5) {
                                    EmptyRecentFilesCard(onSelectImagesClick = onSelectImagesClick)
                                }
                            }
                        } else if (layoutSpec.recentFilesColumns >= 2) {
                            val recentRows = recentFiles.chunked(2)
                            items(
                                items = recentRows,
                                key = { row -> row.first().id }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { recentItem ->
                                        RecentConversionItemCard(
                                            item = recentItem,
                                            onPreviewClick = { onPreviewRecentClick(recentItem) },
                                            onOpenExternalClick = { onOpenRecentExternalClick(recentItem) },
                                            onShareClick = { onShareRecentClick(recentItem) },
                                            onExportSafClick = { onExportRecentSafClick(recentItem) },
                                            onDeleteClick = { onDeleteRecentClick(recentItem) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(
                                items = recentFiles,
                                key = { it.id }
                            ) { recentItem ->
                                RecentConversionItemCard(
                                    item = recentItem,
                                    onPreviewClick = { onPreviewRecentClick(recentItem) },
                                    onOpenExternalClick = { onOpenRecentExternalClick(recentItem) },
                                    onShareClick = { onShareRecentClick(recentItem) },
                                    onExportSafClick = { onExportRecentSafClick(recentItem) },
                                    onDeleteClick = { onDeleteRecentClick(recentItem) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        item {
                            StaggeredAnimatedReveal(index = 6) {
                                MinimalCreatorSignature()
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    onNotificationClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Coral-to-Rose-to-Plum rounded brand logo container matching UI & launcher icon
            MyPdfBrandLogoIcon(
                size = 44.dp,
                cornerRadius = 13.dp
            )
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onNotificationClick,
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsNone,
                    contentDescription = "Processing Status & Notifications",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("home_settings_shortcut_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeHeroBannerSection() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.home_headline),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.4).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.home_subheadline),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSlate
            )
        }

        // Elegant Document & Image Illustration with Soft Peach and Lavender accents
        Box(
            modifier = Modifier
                .size(104.dp)
                .gentleFloatingAnimation(amplitudePx = 4f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Soft Peach ambient glow circle
                drawCircle(
                    color = Color(0xFFFFE5D9),
                    radius = w * 0.44f,
                    center = Offset(w * 0.52f, h * 0.52f)
                )

                // Back Lavender tilted card
                drawRoundRect(
                    color = Color(0xFFE9D5FF),
                    topLeft = Offset(w * 0.28f, h * 0.14f),
                    size = Size(w * 0.54f, h * 0.66f),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )

                // Front White Document Sheet
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.16f, h * 0.18f),
                    size = Size(w * 0.56f, h * 0.68f),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )

                // Coral header bar inside document
                drawRoundRect(
                    color = Color(0xFFF47768),
                    topLeft = Offset(w * 0.24f, h * 0.28f),
                    size = Size(w * 0.26f, h * 0.06f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )

                // Document text lines
                drawRoundRect(
                    color = Color(0xFFE2D9E8),
                    topLeft = Offset(w * 0.24f, h * 0.39f),
                    size = Size(w * 0.38f, h * 0.045f),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFFE2D9E8),
                    topLeft = Offset(w * 0.24f, h * 0.47f),
                    size = Size(w * 0.32f, h * 0.045f),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )

                // Floating Plum & Coral badge on bottom right
                drawRoundRect(
                    color = Color(0xFF71358F),
                    topLeft = Offset(w * 0.50f, h * 0.56f),
                    size = Size(w * 0.34f, h * 0.24f),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun PrimaryImageToPdfGradientCard(
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleEffect()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("select_images_button"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Refined Image-to-Document Illustration
                Surface(
                    modifier = Modifier.size(68.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = SoftPeach,
                    border = BorderStroke(1.dp, WarmPeach)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Back tilted photo card (Muted Rose)
                        drawRoundRect(
                            color = Color(0xFFE98A9B).copy(alpha = 0.38f),
                            topLeft = Offset(w * 0.16f, h * 0.16f),
                            size = Size(w * 0.46f, h * 0.56f),
                            cornerRadius = CornerRadius(7.dp.toPx())
                        )

                        // Front crisp white PDF document sheet
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.28f, h * 0.20f),
                            size = Size(w * 0.54f, h * 0.62f),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )

                        // Coral image thumbnail header inside PDF sheet
                        drawRoundRect(
                            color = Color(0xFFF47C68),
                            topLeft = Offset(w * 0.35f, h * 0.29f),
                            size = Size(w * 0.40f, h * 0.22f),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )

                        // Crisp PDF text lines in Deep Plum
                        drawRoundRect(
                            color = Color(0xFF74416F).copy(alpha = 0.75f),
                            topLeft = Offset(w * 0.35f, h * 0.58f),
                            size = Size(w * 0.36f, h * 0.055f),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF74416F).copy(alpha = 0.45f),
                            topLeft = Offset(w * 0.35f, h * 0.68f),
                            size = Size(w * 0.26f, h * 0.055f),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Image to PDF",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextCharcoal,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Convert images into crisp, high-quality PDFs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSlate
                    )
                }
            }

            // Prominent Coral Gradient Action Button: "Create PDF"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CoralGradientButtonBrush)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_create_pdf),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsFourCardRow(
    onScanDocumentClick: () -> Unit,
    onEditImageClick: () -> Unit,
    onCompressPdfClick: () -> Unit,
    onMoreToolsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionCompactCard(
            title = "Scan\nDocument",
            icon = Icons.Default.CameraAlt,
            iconTint = PlumDeep,
            iconBg = LavenderSoft,
            testTag = "take_photo_button",
            onClick = onScanDocumentClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionCompactCard(
            title = "Edit\nImage",
            icon = Icons.Default.Image,
            iconTint = SuccessGreen,
            iconBg = SuccessContainer,
            testTag = "edit_image_home_button",
            onClick = onEditImageClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionCompactCard(
            title = "Compress\nPDF",
            icon = Icons.Default.Compress,
            iconTint = CoralPrimary,
            iconBg = SoftPeach,
            testTag = "compress_pdf_home_button",
            onClick = onCompressPdfClick,
            modifier = Modifier.weight(1f)
        )
        QuickActionCompactCard(
            title = "PDF\nConverter",
            icon = Icons.Default.GridView,
            iconTint = RoseSecondary,
            iconBg = Color(0xFFFCE7F3),
            testTag = "tools_catalog_home_button",
            onClick = onMoreToolsClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionCompactCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .pressScaleEffect()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = iconBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 15.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun SecondaryUtilityActionsStrip(
    onMergePdfsClick: () -> Unit,
    onBrowseFilesClick: () -> Unit,
    onLoadSampleImagesClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .pressScaleEffect()
                .clickable(onClick = onMergePdfsClick)
                .testTag("merge_pdfs_home_button"),
            shape = RoundedCornerShape(12.dp),
            color = SoftPeach,
            border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CallMerge,
                    contentDescription = null,
                    tint = CoralPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Merge PDFs",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextCharcoal,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .pressScaleEffect()
                .clickable(onClick = onBrowseFilesClick)
                .testTag("browse_files_button"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = PlumDeep,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Browse Files",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Surface(
            modifier = Modifier
                .pressScaleEffect()
                .clickable(onClick = onLoadSampleImagesClick)
                .testTag("load_sample_images_button"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = "Load Sample Images",
                    tint = CoralPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Samples",
                    style = MaterialTheme.typography.labelMedium,
                    color = CoralPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun RecentConversionsHeader(
    count: Int,
    onSeeAllClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.section_recent_conversions),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSeeAllClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("recent_see_all_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (count > 0) "See All ($count)" else "See All",
                style = MaterialTheme.typography.labelLarge,
                color = CoralPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = CoralPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ActiveSelectionBanner(
    count: Int,
    onResumeClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("resume_selection_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SoftPeach),
        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count image${if (count == 1) "" else "s"} selected in queue",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextCharcoal,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Continue arranging, editing, or converting to PDF",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
            }
            Button(
                onClick = onResumeClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .pressScaleEffect()
                    .testTag("resume_selection_button")
            ) {
                Text("Continue")
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyRecentFilesCard(
    onSelectImagesClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_recent_files_state"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .size(54.dp)
                    .gentleFloatingAnimation(amplitudePx = 4f),
                shape = CircleShape,
                color = SoftPeach
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = CoralPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.empty_recent_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_recent_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = TextSlate,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RecentConversionItemCard(
    item: RecentPdfEntity,
    onPreviewClick: () -> Unit,
    onOpenExternalClick: () -> Unit,
    onShareClick: () -> Unit,
    onExportSafClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actualSize = File(item.filePath).takeIf { it.exists() }?.length() ?: item.fileSizeBytes
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPreviewClick)
            .testTag("recent_pdf_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
            // Coral-Red PDF File Icon Badge matching reference image
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = CoralPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.pageCount} page${if (item.pageCount == 1) "" else "s"} • ${FilenameUtils.formatFileSize(actualSize)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSlate
                )
                Text(
                    text = FilenameUtils.formatTimestamp(item.createdAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Compact Action Icons matching reference showcase (Open, Share, More Menu)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenExternalClick,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("open_recent_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open ${item.fileName}",
                        tint = TextSlate,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("share_recent_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share ${item.fileName}",
                        tint = TextSlate,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("more_recent_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More actions for ${item.fileName}",
                            tint = TextSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Preview in MyPDF") },
                            leadingIcon = {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = CoralPrimary)
                            },
                            onClick = {
                                showMenu = false
                                onPreviewClick()
                            },
                            modifier = Modifier.testTag("preview_recent_${item.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Save Copy to Device") },
                            leadingIcon = {
                                Icon(Icons.Default.Download, contentDescription = null, tint = PlumDeep)
                            },
                            onClick = {
                                showMenu = false
                                onExportSafClick()
                            },
                            modifier = Modifier.testTag("export_recent_${item.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Delete PDF", color = ErrorRed) },
                            leadingIcon = {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = ErrorRed)
                            },
                            onClick = {
                                showMenu = false
                                onDeleteClick()
                            },
                            modifier = Modifier.testTag("delete_recent_${item.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalCreatorSignature() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .testTag("creator_signature_badge"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BorderSubtle),
            shadowElevation = 0.5.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(CoralPrimary, CircleShape)
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = TextMuted,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp
                            )
                        ) {
                            append(stringResource(R.string.built_by_prefix).uppercase())
                            append("  ")
                        }
                        withStyle(
                            SpanStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                color = CoralPrimary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        ) {
                            append(stringResource(R.string.built_by_author))
                        }
                        withStyle(
                            SpanStyle(
                                color = PlumDeep,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append(" ✦")
                        }
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
