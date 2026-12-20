package com.example.features.conversion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversionSaveScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    conversionState: ConversionExecutionState,
    onCancelConversionClick: () -> Unit,
    onOpenSavedPdfClick: (File) -> Unit,
    onShareSavedPdfClick: (File) -> Unit,
    onSaveCopyToDeviceSafClick: (File) -> Unit,
    onPreviewSavedPdfClick: () -> Unit,
    onCreateAnotherPdfClick: () -> Unit,
    onRetryConversionClick: () -> Unit,
    onRemoveFailedImageAndRetryClick: (String) -> Unit,
    onBackToSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWideScreen = windowLayoutType != WindowLayoutType.COMPACT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("conversion_save_screen")
    ) {
        // Pinned Top Header outside the LazyColumn so only the main content scrolls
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
                            text = when (conversionState) {
                                is ConversionExecutionState.InProgress -> "Converting to PDF"
                                is ConversionExecutionState.Success -> "Conversion Complete"
                                is ConversionExecutionState.Error -> "Conversion Status"
                                ConversionExecutionState.Idle -> "Export PDF"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal
                        )
                        Text(
                            text = when (conversionState) {
                                is ConversionExecutionState.InProgress -> "Embedding full-resolution image streams…"
                                is ConversionExecutionState.Success -> "${conversionState.fileName} • ${FilenameUtils.formatFileSize(conversionState.fileSizeBytes)}"
                                is ConversionExecutionState.Error -> "Action required to complete PDF export"
                                ConversionExecutionState.Idle -> "Ready"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }

        // Scrollable / Centered Main Content Area using BoxWithConstraints for responsive breakpoints
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val layoutSpec = rememberResponsiveLayoutSpec(
                containerWidth = maxWidth,
                containerHeight = maxHeight,
                windowLayoutType = windowLayoutType
            )

            when (conversionState) {
                is ConversionExecutionState.InProgress -> {
                    ConversionInProgressView(
                        state = conversionState,
                        onCancelClick = onCancelConversionClick
                    )
                }

                is ConversionExecutionState.Success -> {
                    ConversionSuccessView(
                        isWideScreen = layoutSpec.windowLayoutType != WindowLayoutType.COMPACT,
                        state = conversionState,
                        onOpenPdfClick = { onOpenSavedPdfClick(conversionState.savedFile) },
                        onSharePdfClick = { onShareSavedPdfClick(conversionState.savedFile) },
                        onSaveCopySafClick = { onSaveCopyToDeviceSafClick(conversionState.savedFile) },
                        onPreviewPdfClick = onPreviewSavedPdfClick,
                        onCreateAnotherClick = onCreateAnotherPdfClick
                    )
                }

                is ConversionExecutionState.Error -> {
                    ConversionErrorView(
                        state = conversionState,
                        onRetryClick = onRetryConversionClick,
                        onRemoveFailedAndRetryClick = onRemoveFailedImageAndRetryClick,
                        onBackToSettingsClick = onBackToSettingsClick
                    )
                }

                ConversionExecutionState.Idle -> {
                    // Idle fallback
                }
            }
        }
    }
}

@Composable
private fun ConversionInProgressView(
    state: ConversionExecutionState.InProgress,
    onCancelClick: () -> Unit
) {
    val rawFraction = if (state.totalCount > 0) {
        (state.processedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 260),
        label = "conversionProgressFraction"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .padding(24.dp)
            .testTag("conversion_progress_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Generating High-Resolution PDF…",
                style = MaterialTheme.typography.headlineSmall,
                color = TextCharcoal,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Processed ${state.processedCount} of ${state.totalCount} image${if (state.totalCount == 1) "" else "s"}",
                style = MaterialTheme.typography.titleMedium,
                color = IndigoPrimary
            )

            Spacer(modifier = Modifier.height(20.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .testTag("conversion_progress_bar"),
                color = IndigoPrimary,
                trackColor = IndigoLight
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Current: ${state.currentImageName}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedButton(
                onClick = onCancelClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressScaleEffect()
                    .testTag("cancel_conversion_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cancel Conversion",
                    color = ErrorRed,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ConversionSuccessView(
    isWideScreen: Boolean,
    state: ConversionExecutionState.Success,
    onOpenPdfClick: () -> Unit,
    onSharePdfClick: () -> Unit,
    onSaveCopySafClick: () -> Unit,
    onPreviewPdfClick: () -> Unit,
    onCreateAnotherClick: () -> Unit
) {
    var iconRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        iconRevealed = true
    }
    val checkScale by animateFloatAsState(
        targetValue = if (iconRevealed) 1f else 0.6f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "successCheckScale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = if (isWideScreen) 720.dp else 600.dp)
            .testTag("conversion_success_view"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderSubtle),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier
                            .size(68.dp)
                            .graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            },
                        shape = CircleShape,
                        color = SuccessContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "PDF Saved Successfully",
                                tint = SuccessGreen,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "PDF Created Successfully",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextCharcoal,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = state.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = IndigoPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("saved_pdf_filename_text")
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // File details summary box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceMuted,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryDetailRow(
                                label = "Actual File Size",
                                value = FilenameUtils.formatFileSize(state.fileSizeBytes)
                            )
                            SummaryDetailRow(
                                label = "Pages Generated",
                                value = "${state.pageCount} page${if (state.pageCount == 1) "" else "s"}"
                            )
                            val firstSpec = state.pageSpecs.firstOrNull()
                            if (firstSpec != null) {
                                SummaryDetailRow(
                                    label = "Embedded Stream",
                                    value = "${firstSpec.embeddedWidthPx} × ${firstSpec.embeddedHeightPx} px (${firstSpec.filterName})"
                                )
                                SummaryDetailRow(
                                    label = "Effective Print Sharpness",
                                    value = "${firstSpec.effectiveDpi} DPI • ${if (firstSpec.directBytePassthrough) "Direct Byte Passthrough" else "Lossless / Clean RGB"}"
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = IndigoPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Saved to: ${state.savedLocationPath}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSlate
                                )
                            }
                            if (state.exportedSafConfirmation != null) {
                                Text(
                                    text = "✓ ${state.exportedSafConfirmation}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Primary Actions: Open PDF & Share PDF
                    Button(
                        onClick = onOpenPdfClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .pressScaleEffect()
                            .testTag("success_open_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open PDF",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSharePdfClick,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .pressScaleEffect()
                                .testTag("success_share_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Share PDF",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        FilledTonalButton(
                            onClick = onSaveCopySafClick,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .pressScaleEffect()
                                .testTag("success_save_device_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Save to Folder",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onPreviewPdfClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScaleEffect()
                            .testTag("success_preview_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Inspect in Built-in PDF Preview",
                            color = TextCharcoal,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onCreateAnotherClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .pressScaleEffect()
                            .testTag("create_another_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, IndigoPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Create Another PDF",
                            color = IndigoPrimary,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = TextCharcoal,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ConversionErrorView(
    state: ConversionExecutionState.Error,
    onRetryClick: () -> Unit,
    onRemoveFailedAndRetryClick: (String) -> Unit,
    onBackToSettingsClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .padding(24.dp)
            .testTag("conversion_error_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(60.dp),
                shape = CircleShape,
                color = ErrorContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Conversion Could Not Complete",
                style = MaterialTheme.typography.headlineSmall,
                color = TextCharcoal,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (state.failedImageId != null) {
                Button(
                    onClick = { onRemoveFailedAndRetryClick(state.failedImageId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .pressScaleEffect()
                        .testTag("remove_failed_and_retry_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Remove \"${state.failedImageName ?: "Failed Image"}\" & Retry",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Button(
                onClick = onRetryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .pressScaleEffect()
                    .testTag("retry_conversion_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Retry Conversion",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onBackToSettingsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressScaleEffect()
                    .testTag("error_back_to_settings_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text(
                    text = "Back to PDF Settings",
                    color = TextCharcoal,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
