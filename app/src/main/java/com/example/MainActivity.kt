package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.SoftPeach
import com.example.ui.theme.TextCharcoal
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.adaptive.MyPdfBrandLogoIcon
import com.example.core.adaptive.WindowLayoutType
import com.example.core.adaptive.classifyWindowWidth
import com.example.features.conversion.AppScreen
import com.example.features.conversion.ConversionController
import com.example.features.conversion.ConversionExecutionState
import com.example.features.conversion.ConversionSaveScreen
import com.example.features.home.HomeScreen
import com.example.features.image_editor.ImageEditorScreen
import com.example.features.image_selection.ImageSelectionScreen
import com.example.features.pdf_compression.PdfCompressionScreen
import com.example.features.pdf_merge.PdfMergeScreen
import com.example.features.pdf_preview.PdfPreviewScreen
import com.example.features.pdf_settings.PdfSettingsScreen
import com.example.features.recent_files.RecentPdfEntity
import com.example.features.tools.AppSettingsScreen
import com.example.features.tools.FilesManagerScreen
import com.example.features.tools.ToolsCatalogScreen
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MyPDFTheme
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextSlate
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val controller: ConversionController = viewModel()
            val uiState by controller.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(uiState.isDarkMode) {
                if (uiState.isDarkMode) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }
            MyPDFTheme(darkTheme = uiState.isDarkMode) {
                MyPdfAppRoot(controller = controller)
            }
        }
    }
}

@Composable
fun MyPdfAppRoot(
    controller: ConversionController = viewModel()
) {
    val context = LocalContext.current
    val uiState by controller.uiState.collectAsStateWithLifecycle()
    val recentFiles by controller.recentFiles.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingSafSourceFile by remember { mutableStateOf<File?>(null) }

    // 1. Android System Photo Picker (Multiple Images)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        controller.onImagesSelected(uris)
    }

    // 2. Android System Document Picker (JPEG, PNG, WebP)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        controller.onImagesSelected(uris)
    }

    // 3. Full-Resolution Camera Capture via FileProvider
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        controller.onCameraPhotoCaptured(pendingCameraFile, success)
        pendingCameraFile = null
    }

    // 4. Storage Access Framework (SAF) CreateDocument for saving PDF to user-chosen folder
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri ->
        val source = pendingSafSourceFile
        if (source != null) {
            controller.exportPdfToSafDestination(source, destinationUri)
        }
        pendingSafSourceFile = null
    }

    // 5. Multiple PDF Document Picker for Merge PDFs
    val pdfMergePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        controller.onPdfFilesSelectedForMerge(uris)
    }

    // 6. Single PDF Document Picker for Compress PDF
    val pdfCompressPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        controller.onPdfSelectedForCompression(uri)
    }

    val launchPhotoPicker = {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            documentPickerLauncher.launch(arrayOf("image/*"))
        }
    }

    val launchDocumentPicker = {
        try {
            documentPickerLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp", "image/*"))
        } catch (t: Throwable) {
            controller.showMessage("Could not open file picker: ${t.localizedMessage}")
        }
    }

    val launchCameraCapture = {
        try {
            val cameraDir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
            val photoFile = File(cameraDir, "Photo_${System.currentTimeMillis()}.jpg")
            pendingCameraFile = photoFile
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, photoFile)
            takePictureLauncher.launch(uri)
        } catch (t: Throwable) {
            pendingCameraFile = null
            controller.showMessage("Camera is unavailable on this device: ${t.localizedMessage ?: "No camera app"}")
        }
    }

    val launchSafSave = { sourceFile: File ->
        try {
            pendingSafSourceFile = sourceFile
            createDocumentLauncher.launch(sourceFile.name)
        } catch (t: Throwable) {
            pendingSafSourceFile = null
            controller.showMessage("Could not open folder picker: ${t.localizedMessage}")
        }
    }

    val launchPdfMergePicker = {
        try {
            pdfMergePickerLauncher.launch(arrayOf("application/pdf"))
        } catch (t: Throwable) {
            controller.showMessage("Could not open PDF file picker: ${t.localizedMessage}")
        }
    }

    val launchPdfCompressPicker = {
        try {
            pdfCompressPickerLauncher.launch(arrayOf("application/pdf"))
        } catch (t: Throwable) {
            controller.showMessage("Could not open PDF file picker: ${t.localizedMessage}")
        }
    }

    // Show snackbar messages
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            controller.dismissSnackbar()
        }
    }

    // Intercept Back press when not on Home screen
    BackHandler(enabled = uiState.currentScreen != AppScreen.HOME || uiState.fullScreenPreviewImage != null) {
        controller.handleBackNavigation()
    }

    val isTopLevelTabScreen = uiState.currentScreen in setOf(
        AppScreen.HOME,
        AppScreen.TOOLS_CATALOG,
        AppScreen.FILES_MANAGER,
        AppScreen.APP_SETTINGS
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val windowLayoutType = classifyWindowWidth(maxWidth)
        val showNavigationRail = windowLayoutType != WindowLayoutType.COMPACT
        val showBottomBar = !showNavigationRail && isTopLevelTabScreen

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    StudioBottomNavigationBar(
                        currentScreen = uiState.currentScreen,
                        savedFileCount = recentFiles.size,
                        onNavigateHome = { controller.navigateToHome() },
                        onNavigateTools = { controller.navigateToToolsCatalog() },
                        onNavigateFiles = { controller.navigateToFilesManager() },
                        onNavigateSettings = { controller.navigateToAppSettings() }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (showNavigationRail) {
                    AdaptiveWorkflowNavigationRail(
                        currentScreen = uiState.currentScreen,
                        selectedImageCount = uiState.selectedImages.size,
                        savedFileCount = recentFiles.size,
                        onNavigateHome = { controller.navigateToHome() },
                        onNavigateTools = { controller.navigateToToolsCatalog() },
                        onNavigateMerge = { controller.navigateToPdfMerge() },
                        onNavigateFiles = { controller.navigateToFilesManager() },
                        onNavigateArrange = { controller.navigateToImageSelection() },
                        onNavigateSettings = { controller.navigateToPdfSettings() },
                        onNavigatePreview = { controller.openPdfPreview() },
                        onNavigateAppSettings = { controller.navigateToAppSettings() }
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 1.dp,
                        color = BorderSubtle
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier
                        )
                ) {
                    AnimatedContent(
                        targetState = uiState.currentScreen,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val enterSlide = slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                initialOffsetX = { fullWidth ->
                                    if (forward) (fullWidth * 0.18f).toInt() else -(fullWidth * 0.18f).toInt()
                                }
                            ) + fadeIn(
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            ) + scaleIn(
                                initialScale = 0.98f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            )

                            val exitSlide = slideOutHorizontally(
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                                targetOffsetX = { fullWidth ->
                                    if (forward) -(fullWidth * 0.10f).toInt() else (fullWidth * 0.10f).toInt()
                                }
                            ) + fadeOut(animationSpec = tween(160))

                            (enterSlide togetherWith exitSlide).using(
                                SizeTransform(clip = false)
                            )
                        },
                        label = "mypdf_animated_screen_transition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.HOME -> {
                                HomeScreen(
                                    windowLayoutType = windowLayoutType,
                                    recentFiles = recentFiles,
                                    selectedImageCount = uiState.selectedImages.size,
                                    onSelectImagesClick = launchPhotoPicker,
                                    onBrowseDocumentsClick = launchDocumentPicker,
                                    onTakePhotoClick = launchCameraCapture,
                                    onLoadSampleImagesClick = { controller.loadHighResSampleImages() },
                                    onResumeSelectionClick = { controller.navigateToImageSelection() },
                                    onEditImageStudioClick = { controller.openImageStudioFromTools() },
                                    onMergePdfsClick = { controller.navigateToPdfMerge() },
                                    onCompressPdfClick = { controller.navigateToPdfCompression() },
                                    onOpenToolsStudioClick = { controller.navigateToToolsCatalog() },
                                    onOpenFilesTabClick = { controller.navigateToFilesManager() },
                                    onOpenSettingsClick = { controller.navigateToAppSettings() },
                                    onNotificationClick = {
                                        controller.showMessage("MyPDF Studio: 100% On-Device PDF & Image Engine Ready")
                                    },
                                    onPreviewRecentClick = { recent -> controller.previewRecentPdfFile(recent) },
                                    onOpenRecentExternalClick = { recent -> controller.openPdfFile(File(recent.filePath)) },
                                    onShareRecentClick = { recent -> controller.sharePdfFile(File(recent.filePath)) },
                                    onExportRecentSafClick = { recent -> launchSafSave(File(recent.filePath)) },
                                    onDeleteRecentClick = { recent -> controller.deleteRecentPdf(recent) }
                                )
                            }

                            AppScreen.TOOLS_CATALOG -> {
                                ToolsCatalogScreen(
                                    windowLayoutType = windowLayoutType,
                                    onOpenImageToPdf = launchPhotoPicker,
                                    onOpenCameraScan = launchCameraCapture,
                                    onOpenMergePdfs = { controller.navigateToPdfMerge() },
                                    onOpenCompressPdf = { controller.navigateToPdfCompression() },
                                    onOpenImageStudio = { controller.openImageStudioFromTools() },
                                    onExportLatestPdfToImages = {
                                        val firstRecent = recentFiles.firstOrNull()
                                        if (firstRecent != null) {
                                            controller.previewRecentPdfFile(firstRecent)
                                        } else {
                                            controller.showMessage("Create or import a PDF first to inspect high-DPI pages.")
                                        }
                                    },
                                    onOpenSettingsClick = { controller.navigateToAppSettings() }
                                )
                            }

                            AppScreen.FILES_MANAGER -> {
                                FilesManagerScreen(
                                    windowLayoutType = windowLayoutType,
                                    recentFiles = recentFiles,
                                    onPreviewFileClick = { recent -> controller.previewRecentPdfFile(recent) },
                                    onOpenExternalClick = { recent -> controller.openPdfFile(File(recent.filePath)) },
                                    onShareFileClick = { recent -> controller.sharePdfFile(File(recent.filePath)) },
                                    onExportSafClick = { recent -> launchSafSave(File(recent.filePath)) },
                                    onCompressFileClick = { recent -> controller.selectRecentPdfForCompression(recent) },
                                    onAddToMergeClick = { recent -> controller.addRecentPdfToMerge(recent) },
                                    onDeleteFileClick = { recent -> controller.deleteRecentPdf(recent) },
                                    onOpenSettingsClick = { controller.navigateToAppSettings() }
                                )
                            }

                            AppScreen.APP_SETTINGS -> {
                                AppSettingsScreen(
                                    windowLayoutType = windowLayoutType,
                                    isDarkMode = uiState.isDarkMode,
                                    defaultPageSize = uiState.settings.pageSize,
                                    defaultQuality = uiState.settings.quality,
                                    onToggleDarkMode = { enabled -> controller.toggleDarkMode(enabled) },
                                    onDefaultPageSizeChange = { controller.updatePageSize(it) },
                                    onDefaultQualityChange = { controller.updateQuality(it) },
                                    onClearPreviewCacheClick = { controller.clearPreviewCache() }
                                )
                            }

                            AppScreen.IMAGE_SELECTION -> {
                                ImageSelectionScreen(
                                    windowLayoutType = windowLayoutType,
                                    images = uiState.selectedImages,
                                    fullScreenPreviewItem = uiState.fullScreenPreviewImage,
                                    onBackClick = { controller.navigateToHome() },
                                    onAddMoreImagesClick = launchPhotoPicker,
                                    onTakePhotoClick = launchCameraCapture,
                                    onMoveImage = { from, to -> controller.moveImage(from, to) },
                                    onMoveUp = { idx -> controller.moveImageUp(idx) },
                                    onMoveDown = { idx -> controller.moveImageDown(idx) },
                                    onRemoveImage = { id -> controller.removeImage(id) },
                                    onEditImageClick = { item -> controller.openImageEditor(item) },
                                    onPreviewImageClick = { item -> controller.openFullScreenImagePreview(item) },
                                    onDismissFullScreenPreview = { controller.closeFullScreenImagePreview() },
                                    onContinueToSettingsClick = { controller.navigateToPdfSettings() }
                                )
                            }

                            AppScreen.IMAGE_EDITOR -> {
                                val editingItem = uiState.editingImageItem ?: uiState.selectedImages.firstOrNull()
                                if (editingItem != null) {
                                    ImageEditorScreen(
                                        windowLayoutType = windowLayoutType,
                                        imageItem = editingItem,
                                        isSavingEdit = uiState.isSavingImageEdit,
                                        onCancelClick = { controller.handleBackNavigation() },
                                        onSaveEditedImage = { config -> controller.saveEditedImage(config) }
                                    )
                                } else {
                                    LaunchedEffect(Unit) {
                                        controller.navigateToHome()
                                    }
                                }
                            }

                            AppScreen.PDF_SETTINGS -> {
                                PdfSettingsScreen(
                                    windowLayoutType = windowLayoutType,
                                    settings = uiState.settings,
                                    selectedImages = uiState.selectedImages,
                                    onBackClick = { controller.navigateToImageSelection() },
                                    onFilenameChange = { controller.updateCustomFilename(it) },
                                    onPageSizeChange = { controller.updatePageSize(it) },
                                    onOrientationChange = { controller.updateOrientation(it) },
                                    onPlacementChange = { controller.updatePlacement(it) },
                                    onMarginChange = { controller.updateMargin(it) },
                                    onQualityChange = { controller.updateQuality(it) },
                                    onPreviewPdfClick = { controller.openPdfPreview() },
                                    onGeneratePdfClick = { controller.startConversionAndSave() }
                                )
                            }

                            AppScreen.PDF_PREVIEW -> {
                                PdfPreviewScreen(
                                    windowLayoutType = windowLayoutType,
                                    previewState = uiState.pdfPreviewState,
                                    onBackToEditClick = { controller.handleBackNavigation() },
                                    onSelectPage = { pageIdx -> controller.selectPreviewPage(pageIdx) },
                                    onSavePdfClick = { controller.startConversionAndSave() },
                                    onSharePreviewFileClick = { file -> controller.sharePdfFile(file) }
                                )
                            }

                            AppScreen.PDF_MERGE -> {
                                PdfMergeScreen(
                                    windowLayoutType = windowLayoutType,
                                    selectedPdfs = uiState.selectedMergePdfs,
                                    recentFiles = recentFiles,
                                    mergedOutputFilename = uiState.mergeOutputFilename,
                                    onBackClick = { controller.navigateToHome() },
                                    onSelectPdfFilesClick = launchPdfMergePicker,
                                    onAddRecentPdfToMerge = { recent -> controller.addRecentPdfToMerge(recent) },
                                    onLoadSamplePdfsClick = { controller.loadSamplePdfsForMerge() },
                                    onMovePdf = { from, to -> controller.moveMergePdf(from, to) },
                                    onMovePdfUp = { idx -> controller.moveMergePdfUp(idx) },
                                    onMovePdfDown = { idx -> controller.moveMergePdfDown(idx) },
                                    onRemovePdf = { id -> controller.removeMergePdf(id) },
                                    onMergedFilenameChange = { name -> controller.updateMergeOutputFilename(name) },
                                    onMergePdfsClick = { controller.startMergeAndSave() }
                                )
                            }

                            AppScreen.PDF_COMPRESSION -> {
                                PdfCompressionScreen(
                                    windowLayoutType = windowLayoutType,
                                    selectedSourcePdf = uiState.selectedCompressionPdf,
                                    recentFiles = recentFiles,
                                    selectedPreset = uiState.compressionPreset,
                                    selectedTargetKb = uiState.compressionTargetKb,
                                    compressionResult = uiState.compressionResult,
                                    isCompressing = uiState.isCompressingPdf,
                                    onBackClick = { controller.navigateToHome() },
                                    onSelectPdfFromDeviceClick = launchPdfCompressPicker,
                                    onSelectRecentPdf = { recent -> controller.selectRecentPdfForCompression(recent) },
                                    onLoadSamplePdfForCompressClick = { controller.loadSamplePdfForCompression() },
                                    onPresetChange = { preset -> controller.updateCompressionPreset(preset) },
                                    onTargetKbChange = { target -> controller.updateCompressionTargetKb(target) },
                                    onRunCompressionClick = { controller.runPdfCompression() },
                                    onOpenCompressedPdfClick = { file -> controller.openPdfFile(file) },
                                    onShareCompressedPdfClick = { file -> controller.sharePdfFile(file) },
                                    onSaveCompressedSafClick = { file -> launchSafSave(file) },
                                    onPreviewCompressedPdfClick = { file ->
                                        controller.previewRecentPdfFile(
                                            RecentPdfEntity(
                                                id = 0L,
                                                fileName = file.name,
                                                filePath = file.absolutePath,
                                                fileSizeBytes = file.length(),
                                                pageCount = uiState.compressionResult?.pageCount ?: 1,
                                                pageSizeLabel = "Compressed",
                                                qualityLabel = uiState.compressionPreset.title
                                            )
                                        )
                                    }
                                )
                            }

                            AppScreen.CONVERSION_SAVE -> {
                                ConversionSaveScreen(
                                    windowLayoutType = windowLayoutType,
                                    conversionState = uiState.conversionState,
                                    onCancelConversionClick = { controller.cancelConversion() },
                                    onOpenSavedPdfClick = { file -> controller.openPdfFile(file) },
                                    onShareSavedPdfClick = { file -> controller.sharePdfFile(file) },
                                    onSaveCopyToDeviceSafClick = { file -> launchSafSave(file) },
                                    onPreviewSavedPdfClick = {
                                        val success = uiState.conversionState as? ConversionExecutionState.Success
                                        if (success != null) {
                                            controller.previewRecentPdfFile(
                                                RecentPdfEntity(
                                                    id = 0L,
                                                    fileName = success.fileName,
                                                    filePath = success.savedFile.absolutePath,
                                                    fileSizeBytes = success.fileSizeBytes,
                                                    pageCount = success.pageCount,
                                                    pageSizeLabel = uiState.settings.pageSize.title,
                                                    qualityLabel = uiState.settings.quality.title
                                                )
                                            )
                                        }
                                    },
                                    onCreateAnotherPdfClick = { controller.startAnotherPdf() },
                                    onRetryConversionClick = { controller.startConversionAndSave() },
                                    onRemoveFailedImageAndRetryClick = { failedId ->
                                        controller.removeFailedImageAndRetry(failedId)
                                    },
                                    onBackToSettingsClick = { controller.navigateToPdfSettings() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioBottomNavigationBar(
    currentScreen: AppScreen,
    savedFileCount: Int,
    onNavigateHome: () -> Unit,
    onNavigateTools: () -> Unit,
    onNavigateFiles: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("studio_bottom_nav_bar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingPillNavItem(
                    label = "Home",
                    icon = Icons.Default.Home,
                    selected = currentScreen == AppScreen.HOME,
                    badgeCount = 0,
                    testTag = "nav_tab_home",
                    onClick = onNavigateHome,
                    modifier = Modifier.weight(1f)
                )
                FloatingPillNavItem(
                    label = "Tools",
                    icon = Icons.Default.GridView,
                    selected = currentScreen == AppScreen.TOOLS_CATALOG,
                    badgeCount = 0,
                    testTag = "nav_tab_tools",
                    onClick = onNavigateTools,
                    modifier = Modifier.weight(1f)
                )
                FloatingPillNavItem(
                    label = "Files",
                    icon = Icons.Default.Folder,
                    selected = currentScreen == AppScreen.FILES_MANAGER,
                    badgeCount = savedFileCount,
                    testTag = "nav_tab_files",
                    onClick = onNavigateFiles,
                    modifier = Modifier.weight(1f)
                )
                FloatingPillNavItem(
                    label = "Settings",
                    icon = Icons.Default.Settings,
                    selected = currentScreen == AppScreen.APP_SETTINGS,
                    badgeCount = 0,
                    testTag = "nav_tab_settings",
                    onClick = onNavigateSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FloatingPillNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBackground by animateColorAsState(
        targetValue = if (selected) SoftPeach else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "navPillBg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) CoralPrimary else TextSlate,
        animationSpec = tween(durationMillis = 220),
        label = "navContentTint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) PlumDeep else TextSlate,
        animationSpec = tween(durationMillis = 220),
        label = "navLabelTint"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(pillBackground)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = CoralPrimary,
                        contentColor = SurfaceWhite
                    ) {
                        Text("$badgeCount")
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelTint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun AdaptiveWorkflowNavigationRail(
    currentScreen: AppScreen,
    selectedImageCount: Int,
    savedFileCount: Int,
    onNavigateHome: () -> Unit,
    onNavigateTools: () -> Unit,
    onNavigateMerge: () -> Unit,
    onNavigateFiles: () -> Unit,
    onNavigateArrange: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigatePreview: () -> Unit,
    onNavigateAppSettings: () -> Unit
) {
    NavigationRail(
        modifier = Modifier
            .fillMaxHeight()
            .width(84.dp)
            .testTag("adaptive_navigation_rail"),
        containerColor = SurfaceWhite,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            MyPdfBrandLogoIcon(
                size = 44.dp,
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    ) {
        val itemColors = NavigationRailItemDefaults.colors(
            selectedIconColor = IndigoPrimary,
            selectedTextColor = IndigoPrimary,
            indicatorColor = IndigoContainer,
            unselectedIconColor = TextSlate,
            unselectedTextColor = TextSlate
        )

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            NavigationRailItem(
                selected = currentScreen == AppScreen.HOME,
                onClick = onNavigateHome,
                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                label = { Text("Home", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.TOOLS_CATALOG,
                onClick = onNavigateTools,
                icon = { Icon(Icons.Default.GridView, contentDescription = "Tools") },
                label = { Text("Tools", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.PDF_MERGE,
                onClick = onNavigateMerge,
                icon = { Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = "Merge PDFs") },
                label = { Text("Merge", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.FILES_MANAGER,
                onClick = onNavigateFiles,
                icon = {
                    BadgedBox(
                        badge = {
                            if (savedFileCount > 0) {
                                Badge(
                                    containerColor = IndigoPrimary,
                                    contentColor = SurfaceWhite
                                ) {
                                    Text("$savedFileCount")
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = "Files")
                    }
                },
                label = { Text("Files", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.IMAGE_SELECTION,
                onClick = onNavigateArrange,
                enabled = selectedImageCount > 0,
                icon = {
                    BadgedBox(
                        badge = {
                            if (selectedImageCount > 0) {
                                Badge(
                                    containerColor = IndigoPrimary,
                                    contentColor = SurfaceWhite
                                ) {
                                    Text("$selectedImageCount")
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Collections, contentDescription = "Arrange Images")
                    }
                },
                label = { Text("Arrange", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.PDF_SETTINGS,
                onClick = onNavigateSettings,
                enabled = selectedImageCount > 0,
                icon = { Icon(Icons.Default.Tune, contentDescription = "PDF Settings") },
                label = { Text("Layout", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.PDF_PREVIEW,
                onClick = onNavigatePreview,
                enabled = selectedImageCount > 0,
                icon = { Icon(Icons.Default.Visibility, contentDescription = "PDF Preview") },
                label = { Text("Preview", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )

            NavigationRailItem(
                selected = currentScreen == AppScreen.APP_SETTINGS,
                onClick = onNavigateAppSettings,
                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                label = { Text("Settings", style = MaterialTheme.typography.labelSmall) },
                colors = itemColors
            )
        }
    }
}
