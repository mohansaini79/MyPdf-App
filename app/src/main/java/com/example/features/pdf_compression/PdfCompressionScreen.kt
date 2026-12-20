package com.example.features.pdf_compression

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.pressScaleEffect
import com.example.core.adaptive.rememberResponsiveLayoutSpec
import com.example.core.utils.FilenameUtils
import com.example.features.pdf_merge.SelectedPdfMergeItem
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
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PdfCompressionScreen(
    windowLayoutType: WindowLayoutType = WindowLayoutType.COMPACT,
    selectedSourcePdf: SelectedPdfMergeItem?,
    recentFiles: List<RecentPdfEntity>,
    selectedPreset: CompressionPreset,
    selectedTargetKb: TargetSizePreset,
    compressionResult: PdfCompressionResult?,
    isCompressing: Boolean,
    onBackClick: () -> Unit,
    onSelectPdfFromDeviceClick: () -> Unit,
    onSelectRecentPdf: (RecentPdfEntity) -> Unit,
    onLoadSamplePdfForCompressClick: () -> Unit,
    onPresetChange: (CompressionPreset) -> Unit,
    onTargetKbChange: (TargetSizePreset) -> Unit,
    onRunCompressionClick: () -> Unit,
    onOpenCompressedPdfClick: (File) -> Unit,
    onShareCompressedPdfClick: (File) -> Unit,
    onSaveCompressedSafClick: (File) -> Unit,
    onPreviewCompressedPdfClick: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRecentDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("pdf_compression_screen")
    ) {
        // Pinned TopAppBar Header outside LazyColumn
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("compress_pinned_header"),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Compress PDF & Target Size",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCharcoal
                        )
                        Text(
                            text = "Reduce file size with quality presets or exact KB / MB targets",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSlate
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("compress_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextCharcoal
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }

        // Scrollable Body using BoxWithConstraints for responsive breakpoints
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
                    .widthIn(max = layoutSpec.maxSingleColumnWidth)
                    .testTag("compress_pdf_content_list"),
                contentPadding = PaddingValues(
                    horizontal = layoutSpec.horizontalPadding,
                    vertical = layoutSpec.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Source PDF Selector Card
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "1. Select PDF Document",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCharcoal
                            )

                            if (selectedSourcePdf != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = IndigoLight,
                                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            color = IndigoPrimary
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Description,
                                                    contentDescription = null,
                                                    tint = SurfaceWhite
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = selectedSourcePdf.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextCharcoal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Original Size: ${FilenameUtils.formatFileSize(selectedSourcePdf.fileSizeBytes)} • ${selectedSourcePdf.pageCount} page${if (selectedSourcePdf.pageCount == 1) "" else "s"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IndigoPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSelectPdfFromDeviceClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .pressScaleEffect()
                                        .testTag("compress_browse_pdf_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        tint = IndigoPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Browse PDF", color = TextCharcoal)
                                }

                                if (recentFiles.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { showRecentDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .pressScaleEffect()
                                            .testTag("compress_pick_recent_button"),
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
                                        Text("From Recent", color = TextCharcoal)
                                    }
                                }
                            }

                            if (selectedSourcePdf == null) {
                                TextButton(
                                    onClick = onLoadSamplePdfForCompressClick,
                                    modifier = Modifier.testTag("compress_load_sample_button")
                                ) {
                                    Text(
                                        text = "Try with a high-resolution sample PDF",
                                        color = IndigoPrimary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Compression Mode & Target Size Card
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
                            Text(
                                text = "2. Choose Compression Preset or Target Size",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCharcoal
                            )

                            CompressionPreset.entries.forEach { preset ->
                                val selected = preset == selectedPreset
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPresetChange(preset) }
                                        .testTag("compression_preset_${preset.name}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) IndigoLight else SurfaceWhite,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) BorderFocused else BorderSubtle
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { onPresetChange(preset) },
                                            colors = RadioButtonDefaults.colors(selectedColor = IndigoPrimary)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextCharcoal
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSlate
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedPreset == CompressionPreset.CUSTOM_TARGET) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Target File Size Ceiling:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextCharcoal
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TargetSizePreset.entries.forEach { target ->
                                        val isTargetSelected = target == selectedTargetKb
                                        FilterChip(
                                            selected = isTargetSelected,
                                            onClick = { onTargetKbChange(target) },
                                            label = { Text(target.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IndigoContainer,
                                                selectedLabelColor = IndigoPrimary
                                            ),
                                            modifier = Modifier.testTag("target_size_${target.name}")
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = onRunCompressionClick,
                                enabled = selectedSourcePdf != null && !isCompressing,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .pressScaleEffect()
                                    .testTag("execute_compress_pdf_button")
                            ) {
                                if (isCompressing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = SurfaceWhite
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Optimizing PDF Streams…")
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Compress,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedPreset == CompressionPreset.CUSTOM_TARGET) {
                                            "Compress Toward ${selectedTargetKb.label}"
                                        } else {
                                            "Compress PDF (${selectedPreset.title})"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Honest Before & After Result Card
                if (compressionResult != null) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compression_result_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.5f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = CircleShape,
                                        color = SuccessContainer
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = SuccessGreen
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "PDF Compression Complete",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextCharcoal,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = compressionResult.outputFile.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Before vs After comparison metrics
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
                                            Text("Original File Size", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            Text(
                                                FilenameUtils.formatFileSize(compressionResult.originalSizeBytes),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextCharcoal
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Compressed File Size", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            Text(
                                                FilenameUtils.formatFileSize(compressionResult.compressedSizeBytes),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = SuccessGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Actual Size Saved", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            val pctFormatted = String.format(Locale.US, "%.1f%%", compressionResult.reductionPercent)
                                            Text(
                                                "${FilenameUtils.formatFileSize(compressionResult.savedBytes)} ($pctFormatted reduction)",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = IndigoPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onPreviewCompressedPdfClick(compressionResult.outputFile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                                    ) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Preview")
                                    }

                                    OutlinedButton(
                                        onClick = { onShareCompressedPdfClick(compressionResult.outputFile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenCompressedPdfClick(compressionResult.outputFile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open External")
                                    }

                                    OutlinedButton(
                                        onClick = { onSaveCompressedSafClick(compressionResult.outputFile) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save Copy")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecentDialog) {
        AlertDialog(
            onDismissRequest = { showRecentDialog = false },
            title = { Text("Select PDF to Compress") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentFiles.take(8).forEach { recent ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectRecentPdf(recent)
                                    showRecentDialog = false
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
                                Icon(Icons.Default.Description, contentDescription = null, tint = IndigoPrimary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        recent.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${FilenameUtils.formatFileSize(recent.fileSizeBytes)} • ${recent.pageCount} pages",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSlate
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecentDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
