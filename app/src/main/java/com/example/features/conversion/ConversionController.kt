package com.example.features.conversion

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.core.utils.FilenameUtils
import com.example.features.file_storage.PdfActionOutcome
import com.example.features.file_storage.PdfShareService
import com.example.features.file_storage.PdfStorageService
import com.example.features.image_selection.ImageInspector
import com.example.features.image_selection.SampleImageGenerator
import com.example.features.image_selection.SelectedImageItem
import com.example.features.pdf_settings.ImagePlacement
import com.example.features.pdf_settings.ImageQuality
import com.example.features.pdf_settings.PageMargin
import com.example.features.pdf_settings.PageOrientation
import com.example.features.pdf_settings.PageSizeOption
import com.example.features.pdf_settings.PdfSettings
import com.example.features.recent_files.MyPdfDatabase
import com.example.features.recent_files.RecentFilesRepository
import com.example.features.recent_files.RecentPdfEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.features.image_editor.ImageEditConfig
import com.example.features.image_editor.ImageEditorService
import com.example.features.pdf_compression.CompressionPreset
import com.example.features.pdf_compression.PdfCompressionResult
import com.example.features.pdf_compression.PdfCompressionService
import com.example.features.pdf_compression.TargetSizePreset
import com.example.features.pdf_merge.PdfMergeService
import com.example.features.pdf_merge.SelectedPdfMergeItem
import java.io.File

enum class AppScreen {
    HOME,
    TOOLS_CATALOG,
    FILES_MANAGER,
    APP_SETTINGS,
    IMAGE_SELECTION,
    IMAGE_EDITOR,
    PDF_SETTINGS,
    PDF_PREVIEW,
    PDF_MERGE,
    PDF_COMPRESSION,
    CONVERSION_SAVE
}

sealed class ConversionExecutionState {
    data object Idle : ConversionExecutionState()

    data class InProgress(
        val processedCount: Int,
        val totalCount: Int,
        val currentImageName: String
    ) : ConversionExecutionState()

    data class Success(
        val savedFile: File,
        val fileName: String,
        val fileSizeBytes: Long,
        val pageCount: Int,
        val savedLocationPath: String,
        val pageSpecs: List<PagePlacementSpec>,
        val exportedSafConfirmation: String? = null
    ) : ConversionExecutionState()

    data class Error(
        val message: String,
        val failedImageId: String? = null,
        val failedImageName: String? = null
    ) : ConversionExecutionState()
}

data class PdfPreviewUiState(
    val isGenerating: Boolean = false,
    val previewFile: File? = null,
    val pageSpecs: List<PagePlacementSpec> = emptyList(),
    val currentPageIndex: Int = 0,
    val pageCount: Int = 0,
    val currentPageBitmap: Bitmap? = null,
    val fileSizeBytes: Long = 0L,
    val isFromRecentFile: Boolean = false,
    val errorMessage: String? = null
)

data class MyPdfUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val isDarkMode: Boolean = false,
    val selectedImages: List<SelectedImageItem> = emptyList(),
    val editingImageItem: SelectedImageItem? = null,
    val isSavingImageEdit: Boolean = false,
    val fullScreenPreviewImage: SelectedImageItem? = null,
    val settings: PdfSettings = PdfSettings(
        customFilename = FilenameUtils.defaultBaseName()
    ),
    val selectedMergePdfs: List<SelectedPdfMergeItem> = emptyList(),
    val mergeOutputFilename: String = "Merged_${FilenameUtils.defaultBaseName()}",
    val selectedCompressionPdf: SelectedPdfMergeItem? = null,
    val compressionPreset: CompressionPreset = CompressionPreset.RECOMMENDED,
    val compressionTargetKb: TargetSizePreset = TargetSizePreset.KB_500,
    val compressionResult: PdfCompressionResult? = null,
    val isCompressingPdf: Boolean = false,
    val pdfPreviewState: PdfPreviewUiState = PdfPreviewUiState(),
    val conversionState: ConversionExecutionState = ConversionExecutionState.Idle,
    val isImportingImages: Boolean = false,
    val snackbarMessage: String? = null
)

class ConversionController(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = MyPdfDatabase.getInstance(appContext)
    private val recentFilesRepository = RecentFilesRepository(database.recentPdfDao())
    val pdfGenerationService = PdfGenerationService()
    val pdfMergeService = PdfMergeService(pdfGenerationService)
    val pdfCompressionService = PdfCompressionService(pdfGenerationService)
    val storageService = PdfStorageService(appContext)
    val shareService = PdfShareService(appContext)

    private val _uiState = MutableStateFlow(MyPdfUiState())
    val uiState: StateFlow<MyPdfUiState> = _uiState.asStateFlow()

    val recentFiles: StateFlow<List<RecentPdfEntity>> = recentFilesRepository.recentFilesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var activeConversionJob: Job? = null
    private var activePreviewJob: Job? = null

    init {
        viewModelScope.launch {
            recentFilesRepository.pruneMissingFiles()
        }
    }

    fun dismissSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    /**
     * Adds one or more content [Uri]s selected from the Android Photo Picker or Document Picker.
     * Gracefully handles empty/cancelled selections without clearing existing images.
     */
    fun onImagesSelected(uris: List<Uri>) {
        if (uris.isEmpty()) {
            // Cancelled selection — preserve existing state gracefully
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImages = true) }
            val imported = mutableListOf<SelectedImageItem>()
            var firstError: String? = null

            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    try {
                        val inspected = ImageInspector.inspectUri(appContext, uri)
                        imported.add(inspected)
                    } catch (e: AppException) {
                        if (firstError == null) firstError = e.message
                    } catch (t: Throwable) {
                        if (firstError == null) {
                            firstError = "Could not load selected image: ${t.localizedMessage ?: "Invalid file"}"
                        }
                    }
                }
            }

            _uiState.update { state ->
                val updatedList = state.selectedImages + imported
                val nextScreen = if (updatedList.isNotEmpty() && state.currentScreen == AppScreen.HOME) {
                    AppScreen.IMAGE_SELECTION
                } else {
                    state.currentScreen
                }
                state.copy(
                    selectedImages = updatedList,
                    currentScreen = nextScreen,
                    isImportingImages = false,
                    snackbarMessage = firstError ?: if (imported.isNotEmpty()) {
                        "Added ${imported.size} image${if (imported.size == 1) "" else "s"}"
                    } else null
                )
            }
        }
    }

    /**
     * Adds a full-resolution camera photo captured to [photoFile].
     */
    fun onCameraPhotoCaptured(photoFile: File?, success: Boolean) {
        if (!success || photoFile == null || !photoFile.exists() || photoFile.length() == 0L) {
            photoFile?.delete()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImages = true) }
            try {
                val item = withContext(Dispatchers.IO) {
                    ImageInspector.inspectFile(photoFile)
                }
                _uiState.update { state ->
                    val updatedList = state.selectedImages + item
                    val nextScreen = if (state.currentScreen == AppScreen.HOME) {
                        AppScreen.IMAGE_SELECTION
                    } else {
                        state.currentScreen
                    }
                    state.copy(
                        selectedImages = updatedList,
                        currentScreen = nextScreen,
                        isImportingImages = false,
                        snackbarMessage = "Captured full-resolution photo (${item.dimensionsLabel})"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImportingImages = false,
                        snackbarMessage = e.message ?: "Failed to read captured photo."
                    )
                }
            }
        }
    }

    /**
     * Generates and loads 3 real high-resolution sample images (PNG & JPEG) on disk
     * so users can test full-resolution conversion immediately.
     */
    fun loadHighResSampleImages() {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImages = true) }
            try {
                val samples = withContext(Dispatchers.IO) {
                    SampleImageGenerator.generateHighResSampleImages(appContext)
                }
                _uiState.update { state ->
                    val updatedList = state.selectedImages + samples
                    state.copy(
                        selectedImages = updatedList,
                        currentScreen = AppScreen.IMAGE_SELECTION,
                        isImportingImages = false,
                        snackbarMessage = "Loaded ${samples.size} high-resolution sample images"
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isImportingImages = false,
                        snackbarMessage = "Could not create sample images: ${t.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Reorders images by moving the item at [fromIndex] to [toIndex].
     */
    fun moveImage(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val current = state.selectedImages
            if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
                return@update state
            }
            val mutable = current.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            state.copy(selectedImages = mutable)
        }
    }

    fun moveImageUp(index: Int) {
        if (index > 0) {
            moveImage(index, index - 1)
        }
    }

    fun moveImageDown(index: Int) {
        val size = _uiState.value.selectedImages.size
        if (index in 0 until (size - 1)) {
            moveImage(index, index + 1)
        }
    }

    fun removeImage(imageId: String) {
        _uiState.update { state ->
            val updated = state.selectedImages.filterNot { it.id == imageId }
            val nextScreen = if (updated.isEmpty() && state.currentScreen != AppScreen.HOME) {
                AppScreen.HOME
            } else {
                state.currentScreen
            }
            state.copy(
                selectedImages = updated,
                currentScreen = nextScreen,
                fullScreenPreviewImage = if (state.fullScreenPreviewImage?.id == imageId) null else state.fullScreenPreviewImage
            )
        }
    }

    fun clearAllSelectedImages() {
        _uiState.update {
            it.copy(
                selectedImages = emptyList(),
                fullScreenPreviewImage = null,
                currentScreen = AppScreen.HOME
            )
        }
    }

    fun openFullScreenImagePreview(item: SelectedImageItem) {
        _uiState.update { it.copy(fullScreenPreviewImage = item) }
    }

    fun closeFullScreenImagePreview() {
        _uiState.update { it.copy(fullScreenPreviewImage = null) }
    }

    // Settings updates
    fun updateCustomFilename(name: String) {
        _uiState.update { it.copy(settings = it.settings.copy(customFilename = name)) }
    }

    fun updatePageSize(pageSize: PageSizeOption) {
        _uiState.update { it.copy(settings = it.settings.copy(pageSize = pageSize)) }
    }

    fun updateOrientation(orientation: PageOrientation) {
        _uiState.update { it.copy(settings = it.settings.copy(orientation = orientation)) }
    }

    fun updatePlacement(placement: ImagePlacement) {
        _uiState.update { it.copy(settings = it.settings.copy(placement = placement)) }
    }

    fun updateMargin(margin: PageMargin) {
        _uiState.update { it.copy(settings = it.settings.copy(margin = margin)) }
    }

    fun updateQuality(quality: ImageQuality) {
        _uiState.update { it.copy(settings = it.settings.copy(quality = quality)) }
    }

    // Navigation
    fun navigateToHome() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                fullScreenPreviewImage = null
            )
        }
    }

    fun navigateToImageSelection() {
        if (_uiState.value.selectedImages.isEmpty()) {
            showMessage("Please select at least one image first.")
            return
        }
        _uiState.update { it.copy(currentScreen = AppScreen.IMAGE_SELECTION) }
    }

    fun navigateToPdfSettings() {
        if (_uiState.value.selectedImages.isEmpty()) {
            showMessage("Please select at least one image before configuring PDF settings.")
            return
        }
        _uiState.update { state ->
            val currentName = state.settings.customFilename.ifBlank { FilenameUtils.defaultBaseName() }
            state.copy(
                currentScreen = AppScreen.PDF_SETTINGS,
                settings = state.settings.copy(customFilename = currentName)
            )
        }
    }

    /**
     * Generates the actual PDF file in preview cache and opens Screen D (PDF Preview).
     */
    fun openPdfPreview() {
        val state = _uiState.value
        if (state.selectedImages.isEmpty()) {
            showMessage("Please select at least one image to preview.")
            return
        }

        activePreviewJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.PDF_PREVIEW,
                pdfPreviewState = PdfPreviewUiState(
                    isGenerating = true,
                    isFromRecentFile = false
                )
            )
        }

        activePreviewJob = viewModelScope.launch {
            try {
                val previewDir = storageService.getPreviewCacheDirectory()
                val previewFile = File(previewDir, "preview_document.pdf")
                val result = pdfGenerationService.generatePdfToFile(
                    context = appContext,
                    images = state.selectedImages,
                    settings = state.settings,
                    targetFile = previewFile
                )

                val firstPageBitmap = withContext(Dispatchers.Default) {
                    pdfGenerationService.renderPdfPageToBitmap(
                        pdfFile = result.outputFile,
                        pageIndex = 0,
                        renderWidthPx = 1800
                    )
                }

                _uiState.update { current ->
                    current.copy(
                        pdfPreviewState = PdfPreviewUiState(
                            isGenerating = false,
                            previewFile = result.outputFile,
                            pageSpecs = result.pageSpecs,
                            currentPageIndex = 0,
                            pageCount = result.pageCount,
                            currentPageBitmap = firstPageBitmap,
                            fileSizeBytes = result.fileSizeBytes,
                            isFromRecentFile = false,
                            errorMessage = null
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { current ->
                    current.copy(
                        pdfPreviewState = current.pdfPreviewState.copy(
                            isGenerating = false,
                            errorMessage = t.message ?: "Failed to generate PDF preview."
                        )
                    )
                }
            }
        }
    }

    /**
     * Opens an already-saved recent PDF file inside the built-in PDF Preview screen.
     */
    fun previewRecentPdfFile(recentItem: RecentPdfEntity) {
        val file = File(recentItem.filePath)
        if (!file.exists() || file.length() <= 0L) {
            showMessage("This PDF file was moved or deleted.")
            viewModelScope.launch { recentFilesRepository.pruneMissingFiles() }
            return
        }

        activePreviewJob?.cancel()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.PDF_PREVIEW,
                pdfPreviewState = PdfPreviewUiState(
                    isGenerating = true,
                    isFromRecentFile = true
                )
            )
        }

        activePreviewJob = viewModelScope.launch {
            try {
                val (parsed, firstBitmap) = withContext(Dispatchers.Default) {
                    val info = pdfGenerationService.parseGeneratedPdfMetadata(file.readBytes())
                    val bmp = pdfGenerationService.renderPdfPageToBitmap(
                        pdfFile = file,
                        pageIndex = 0,
                        renderWidthPx = 1800
                    )
                    Pair(info, bmp)
                }

                _uiState.update { current ->
                    current.copy(
                        pdfPreviewState = PdfPreviewUiState(
                            isGenerating = false,
                            previewFile = file,
                            pageSpecs = parsed.pageSpecs,
                            currentPageIndex = 0,
                            pageCount = maxOf(1, parsed.pageCount),
                            currentPageBitmap = firstBitmap,
                            fileSizeBytes = file.length(),
                            isFromRecentFile = true,
                            errorMessage = null
                        )
                    )
                }
            } catch (t: Throwable) {
                _uiState.update { current ->
                    current.copy(
                        pdfPreviewState = current.pdfPreviewState.copy(
                            isGenerating = false,
                            errorMessage = "Could not render PDF preview: ${t.localizedMessage}"
                        )
                    )
                }
            }
        }
    }

    /**
     * Changes the currently displayed page inside Screen D (PDF Preview).
     */
    fun selectPreviewPage(pageIndex: Int) {
        val previewState = _uiState.value.pdfPreviewState
        val pdfFile = previewState.previewFile ?: return
        if (pageIndex !in 0 until previewState.pageCount || pageIndex == previewState.currentPageIndex) {
            return
        }

        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.Default) {
                    pdfGenerationService.renderPdfPageToBitmap(
                        pdfFile = pdfFile,
                        pageIndex = pageIndex,
                        renderWidthPx = 1800
                    )
                }
                _uiState.update { current ->
                    current.copy(
                        pdfPreviewState = current.pdfPreviewState.copy(
                            currentPageIndex = pageIndex,
                            currentPageBitmap = bitmap
                        )
                    )
                }
            } catch (t: Throwable) {
                showMessage("Failed to render page ${pageIndex + 1}: ${t.localizedMessage}")
            }
        }
    }

    /**
     * Executes full PDF conversion and commits the output to app-managed storage.
     * Prevents duplicate conversion requests, tracks per-image progress, supports safe
     * cancellation before commit, and updates Recent Conversions.
     */
    fun startConversionAndSave() {
        val currentState = _uiState.value
        if (currentState.conversionState is ConversionExecutionState.InProgress) {
            // Prevent duplicate conversion requests
            return
        }
        val images = currentState.selectedImages
        if (images.isEmpty()) {
            showMessage("Please select at least one image to convert.")
            return
        }

        val settings = currentState.settings
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.CONVERSION_SAVE,
                conversionState = ConversionExecutionState.InProgress(
                    processedCount = 0,
                    totalCount = images.size,
                    currentImageName = images.first().displayName
                )
            )
        }

        activeConversionJob = viewModelScope.launch {
            try {
                val destinationFile = storageService.prepareDestinationFile(settings.customFilename)
                val result = pdfGenerationService.generatePdfToFile(
                    context = appContext,
                    images = images,
                    settings = settings,
                    targetFile = destinationFile,
                    onProgress = { processed, total, imageName ->
                        _uiState.update { st ->
                            if (st.conversionState is ConversionExecutionState.InProgress) {
                                st.copy(
                                    conversionState = ConversionExecutionState.InProgress(
                                        processedCount = processed,
                                        totalCount = total,
                                        currentImageName = imageName
                                    )
                                )
                            } else {
                                st
                            }
                        }
                    }
                )

                // Record in Recent Conversions only after the file is verified written on disk
                recentFilesRepository.recordSavedPdf(
                    file = result.outputFile,
                    pageCount = result.pageCount,
                    pageSizeLabel = settings.pageSize.title,
                    qualityLabel = settings.quality.title
                )

                _uiState.update { st ->
                    st.copy(
                        conversionState = ConversionExecutionState.Success(
                            savedFile = result.outputFile,
                            fileName = result.outputFile.name,
                            fileSizeBytes = result.fileSizeBytes,
                            pageCount = result.pageCount,
                            savedLocationPath = "App Storage / converted_pdfs / ${result.outputFile.name}",
                            pageSpecs = result.pageSpecs
                        )
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { st ->
                    st.copy(
                        currentScreen = AppScreen.PDF_SETTINGS,
                        conversionState = ConversionExecutionState.Idle,
                        snackbarMessage = "Conversion cancelled. No file was written."
                    )
                }
            } catch (ae: AppException) {
                _uiState.update { st ->
                    st.copy(
                        conversionState = ConversionExecutionState.Error(
                            message = ae.message,
                            failedImageId = ae.failedImageId,
                            failedImageName = ae.failedImageName
                        )
                    )
                }
            } catch (t: Throwable) {
                _uiState.update { st ->
                    st.copy(
                        conversionState = ConversionExecutionState.Error(
                            message = t.localizedMessage ?: "An unexpected error occurred during PDF conversion."
                        )
                    )
                }
            }
        }
    }

    /**
     * Safely cancels an in-progress conversion before the output file is committed.
     */
    fun cancelConversion() {
        activeConversionJob?.cancel()
        activeConversionJob = null
    }

    /**
     * Removes a problematic image reported during conversion and immediately retries conversion
     * with the remaining valid images.
     */
    fun removeFailedImageAndRetry(failedImageId: String) {
        removeImage(failedImageId)
        if (_uiState.value.selectedImages.isNotEmpty()) {
            startConversionAndSave()
        } else {
            navigateToHome()
        }
    }

    /**
     * Resets the current selection and settings to start a fresh PDF conversion.
     */
    fun startAnotherPdf() {
        storageService.clearPreviewCache()
        _uiState.update {
            MyPdfUiState(
                currentScreen = AppScreen.HOME,
                selectedImages = emptyList(),
                settings = PdfSettings(customFilename = FilenameUtils.defaultBaseName()),
                conversionState = ConversionExecutionState.Idle
            )
        }
    }

    /**
     * Exports a saved PDF file to a user-selected Android SAF document URI.
     */
    fun exportPdfToSafDestination(sourceFile: File, destinationUri: Uri?) {
        if (destinationUri == null) {
            // Cancelled document picker — handle gracefully
            return
        }
        viewModelScope.launch {
            try {
                val bytes = storageService.exportPdfToSafUri(sourceFile, destinationUri)
                val sizeLabel = FilenameUtils.formatFileSize(bytes)
                _uiState.update { st ->
                    val updatedConv = (st.conversionState as? ConversionExecutionState.Success)?.copy(
                        exportedSafConfirmation = "Saved copy to selected device folder ($sizeLabel)"
                    ) ?: st.conversionState
                    st.copy(
                        conversionState = updatedConv,
                        snackbarMessage = "PDF saved to selected folder ($sizeLabel)"
                    )
                }
            } catch (e: Exception) {
                showMessage(e.message ?: "Failed to save PDF to selected folder.")
            }
        }
    }

    fun openPdfFile(file: File) {
        when (val result = shareService.openPdfExternal(file)) {
            is PdfActionOutcome.Success -> Unit
            is PdfActionOutcome.Error -> showMessage(result.userMessage)
        }
    }

    fun sharePdfFile(file: File) {
        when (val result = shareService.sharePdf(file)) {
            is PdfActionOutcome.Success -> Unit
            is PdfActionOutcome.Error -> showMessage(result.userMessage)
        }
    }

    fun deleteRecentPdf(item: RecentPdfEntity) {
        viewModelScope.launch {
            recentFilesRepository.deleteRecentPdf(item)
            showMessage("Deleted ${item.fileName}")
        }
    }

    // =========================================================================
    // PDF MERGE & REORDER WORKFLOW
    // =========================================================================

    fun navigateToPdfMerge() {
        _uiState.update { state ->
            val currentMergeName = state.mergeOutputFilename.ifBlank {
                "Merged_${FilenameUtils.defaultBaseName()}"
            }
            state.copy(
                currentScreen = AppScreen.PDF_MERGE,
                mergeOutputFilename = currentMergeName
            )
        }
    }

    fun updateMergeOutputFilename(name: String) {
        _uiState.update { it.copy(mergeOutputFilename = name) }
    }

    /**
     * Imports one or more PDF files selected from the Android system document picker
     * and appends them to the Merge PDFs queue.
     */
    fun onPdfFilesSelectedForMerge(uris: List<Uri>) {
        if (uris.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImages = true) }
            val imported = mutableListOf<SelectedPdfMergeItem>()
            var firstError: String? = null

            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    try {
                        val item = pdfMergeService.inspectPdfUri(appContext, uri)
                        imported.add(item)
                    } catch (t: Throwable) {
                        if (firstError == null) {
                            firstError = t.localizedMessage ?: "Could not read selected PDF file."
                        }
                    }
                }
            }

            _uiState.update { state ->
                val updated = state.selectedMergePdfs + imported
                state.copy(
                    selectedMergePdfs = updated,
                    currentScreen = AppScreen.PDF_MERGE,
                    isImportingImages = false,
                    snackbarMessage = firstError ?: if (imported.isNotEmpty()) {
                        "Added ${imported.size} PDF file${if (imported.size == 1) "" else "s"} (${imported.sumOf { it.pageCount }} pages)"
                    } else null
                )
            }
        }
    }

    /**
     * Adds an existing saved PDF from Recent Conversions into the Merge PDFs queue.
     */
    fun addRecentPdfToMerge(recent: RecentPdfEntity) {
        val file = File(recent.filePath)
        if (!file.exists() || file.length() <= 0L) {
            showMessage("PDF file '${recent.fileName}' is no longer available.")
            return
        }

        viewModelScope.launch {
            try {
                val item = withContext(Dispatchers.IO) {
                    pdfMergeService.inspectPdfFile(file, recent.fileName)
                }
                _uiState.update { state ->
                    state.copy(
                        selectedMergePdfs = state.selectedMergePdfs + item,
                        currentScreen = AppScreen.PDF_MERGE,
                        snackbarMessage = "Added ${recent.fileName} (${item.pageCount} pages)"
                    )
                }
            } catch (t: Throwable) {
                showMessage("Could not add PDF: ${t.localizedMessage}")
            }
        }
    }

    /**
     * Generates 2 real multi-page sample PDF documents on disk and adds them to the Merge queue.
     */
    fun loadSamplePdfsForMerge() {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImages = true) }
            try {
                val samples = pdfMergeService.generateSamplePdfsForMerge(appContext)
                _uiState.update { state ->
                    state.copy(
                        selectedMergePdfs = state.selectedMergePdfs + samples,
                        currentScreen = AppScreen.PDF_MERGE,
                        isImportingImages = false,
                        snackbarMessage = "Loaded ${samples.size} sample PDF documents (${samples.sumOf { it.pageCount }} total pages)"
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isImportingImages = false,
                        snackbarMessage = "Could not generate sample PDFs: ${t.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Reorders PDF files in the merge queue by moving the item at [fromIndex] to [toIndex].
     */
    fun moveMergePdf(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val current = state.selectedMergePdfs
            if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
                return@update state
            }
            val mutable = current.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            state.copy(selectedMergePdfs = mutable)
        }
    }

    fun moveMergePdfUp(index: Int) {
        if (index > 0) {
            moveMergePdf(index, index - 1)
        }
    }

    fun moveMergePdfDown(index: Int) {
        val size = _uiState.value.selectedMergePdfs.size
        if (index in 0 until (size - 1)) {
            moveMergePdf(index, index + 1)
        }
    }

    fun removeMergePdf(id: String) {
        _uiState.update { state ->
            state.copy(
                selectedMergePdfs = state.selectedMergePdfs.filterNot { it.id == id }
            )
        }
    }

    /**
     * Merges all PDFs in [selectedMergePdfs] in their current order into a single PDF document,
     * saves it to app storage, records it in Recent Conversions, and displays the result screen.
     */
    fun startMergeAndSave() {
        val currentState = _uiState.value
        if (currentState.conversionState is ConversionExecutionState.InProgress) {
            return
        }
        val pdfItems = currentState.selectedMergePdfs
        if (pdfItems.size < 2) {
            showMessage("Please select at least 2 PDF files to merge.")
            return
        }

        val outputBaseName = currentState.mergeOutputFilename.ifBlank {
            "Merged_${FilenameUtils.defaultBaseName()}"
        }

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.CONVERSION_SAVE,
                conversionState = ConversionExecutionState.InProgress(
                    processedCount = 0,
                    totalCount = pdfItems.size,
                    currentImageName = pdfItems.first().displayName
                )
            )
        }

        activeConversionJob = viewModelScope.launch {
            try {
                val destinationFile = storageService.prepareDestinationFile(outputBaseName)
                val result = pdfMergeService.mergePdfsToFile(
                    context = appContext,
                    pdfItems = pdfItems,
                    targetFile = destinationFile,
                    onProgress = { processed, total, docName ->
                        _uiState.update { st ->
                            if (st.conversionState is ConversionExecutionState.InProgress) {
                                st.copy(
                                    conversionState = ConversionExecutionState.InProgress(
                                        processedCount = processed,
                                        totalCount = total,
                                        currentImageName = docName
                                    )
                                )
                            } else {
                                st
                            }
                        }
                    }
                )

                recentFilesRepository.recordSavedPdf(
                    file = result.outputFile,
                    pageCount = result.pageCount,
                    pageSizeLabel = "Merged (${pdfItems.size} PDFs)",
                    qualityLabel = "Lossless Merge"
                )

                _uiState.update { st ->
                    st.copy(
                        selectedMergePdfs = emptyList(),
                        conversionState = ConversionExecutionState.Success(
                            savedFile = result.outputFile,
                            fileName = result.outputFile.name,
                            fileSizeBytes = result.fileSizeBytes,
                            pageCount = result.pageCount,
                            savedLocationPath = "App Storage / converted_pdfs / ${result.outputFile.name}",
                            pageSpecs = result.pageSpecs
                        )
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { st ->
                    st.copy(
                        currentScreen = AppScreen.PDF_MERGE,
                        conversionState = ConversionExecutionState.Idle,
                        snackbarMessage = "PDF merge cancelled. No file was written."
                    )
                }
            } catch (ae: AppException) {
                _uiState.update { st ->
                    st.copy(
                        conversionState = ConversionExecutionState.Error(
                            message = ae.message
                        )
                    )
                }
            } catch (t: Throwable) {
                _uiState.update { st ->
                    st.copy(
                        conversionState = ConversionExecutionState.Error(
                            message = t.localizedMessage ?: "An unexpected error occurred while merging PDFs."
                        )
                    )
                }
            }
        }
    }

    // =========================================================================
    // IMAGE EDITOR, PDF COMPRESSION & STUDIO TABS
    // =========================================================================

    fun navigateToToolsCatalog() {
        _uiState.update { it.copy(currentScreen = AppScreen.TOOLS_CATALOG) }
    }

    fun navigateToFilesManager() {
        _uiState.update { it.copy(currentScreen = AppScreen.FILES_MANAGER) }
    }

    fun navigateToAppSettings() {
        _uiState.update { it.copy(currentScreen = AppScreen.APP_SETTINGS) }
    }

    fun toggleDarkMode(enabled: Boolean) {
        _uiState.update { it.copy(isDarkMode = enabled) }
    }

    fun clearPreviewCache() {
        storageService.clearPreviewCache()
        showMessage("Cleared temporary preview and edit cache")
    }

    fun openImageEditor(item: SelectedImageItem) {
        _uiState.update {
            it.copy(
                editingImageItem = item,
                currentScreen = AppScreen.IMAGE_EDITOR
            )
        }
    }

    fun openImageStudioFromTools() {
        val existing = _uiState.value.selectedImages.firstOrNull()
        if (existing != null) {
            openImageEditor(existing)
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(isImportingImages = true) }
                try {
                    val samples = withContext(Dispatchers.IO) {
                        SampleImageGenerator.generateHighResSampleImages(appContext)
                    }
                    val first = samples.firstOrNull()
                    _uiState.update { state ->
                        state.copy(
                            selectedImages = state.selectedImages + samples,
                            editingImageItem = first,
                            currentScreen = if (first != null) AppScreen.IMAGE_EDITOR else AppScreen.IMAGE_SELECTION,
                            isImportingImages = false,
                            snackbarMessage = "Opened Image Editor with high-resolution sample image"
                        )
                    }
                } catch (t: Throwable) {
                    _uiState.update {
                        it.copy(
                            isImportingImages = false,
                            snackbarMessage = "Could not open Image Editor: ${t.localizedMessage}"
                        )
                    }
                }
            }
        }
    }

    fun saveEditedImage(config: ImageEditConfig) {
        val targetItem = _uiState.value.editingImageItem ?: return
        if (!config.hasChanges) {
            _uiState.update {
                it.copy(
                    editingImageItem = null,
                    currentScreen = AppScreen.IMAGE_SELECTION
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingImageEdit = true) }
            try {
                val editedItem = ImageEditorService().saveEditedCopy(
                    context = appContext,
                    item = targetItem,
                    config = config
                )
                _uiState.update { state ->
                    val updatedList = state.selectedImages.map { existing ->
                        if (existing.id == targetItem.id) editedItem else existing
                    }
                    state.copy(
                        selectedImages = updatedList,
                        editingImageItem = null,
                        isSavingImageEdit = false,
                        currentScreen = AppScreen.IMAGE_SELECTION,
                        snackbarMessage = "Applied non-destructive edits (${editedItem.dimensionsLabel})"
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isSavingImageEdit = false,
                        snackbarMessage = "Could not apply edits: ${t.localizedMessage}"
                    )
                }
            }
        }
    }

    // PDF Compression
    fun navigateToPdfCompression() {
        _uiState.update {
            it.copy(currentScreen = AppScreen.PDF_COMPRESSION)
        }
    }

    fun onPdfSelectedForCompression(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            try {
                val inspected = withContext(Dispatchers.IO) {
                    pdfMergeService.inspectPdfUri(appContext, uri)
                }
                _uiState.update {
                    it.copy(
                        selectedCompressionPdf = inspected,
                        compressionResult = null,
                        currentScreen = AppScreen.PDF_COMPRESSION,
                        snackbarMessage = "Selected ${inspected.displayName} (${FilenameUtils.formatFileSize(inspected.fileSizeBytes)})"
                    )
                }
            } catch (t: Throwable) {
                showMessage("Could not read PDF file: ${t.localizedMessage}")
            }
        }
    }

    fun selectRecentPdfForCompression(recent: RecentPdfEntity) {
        val file = File(recent.filePath)
        if (!file.exists() || file.length() <= 0L) {
            showMessage("PDF file is no longer available.")
            return
        }
        viewModelScope.launch {
            try {
                val inspected = withContext(Dispatchers.IO) {
                    pdfMergeService.inspectPdfFile(file, recent.fileName)
                }
                _uiState.update {
                    it.copy(
                        selectedCompressionPdf = inspected,
                        compressionResult = null,
                        currentScreen = AppScreen.PDF_COMPRESSION
                    )
                }
            } catch (t: Throwable) {
                showMessage("Could not inspect PDF: ${t.localizedMessage}")
            }
        }
    }

    fun loadSamplePdfForCompression() {
        viewModelScope.launch {
            try {
                val samples = pdfMergeService.generateSamplePdfsForMerge(appContext)
                val first = samples.firstOrNull() ?: return@launch
                _uiState.update {
                    it.copy(
                        selectedCompressionPdf = first,
                        compressionResult = null,
                        currentScreen = AppScreen.PDF_COMPRESSION,
                        snackbarMessage = "Loaded sample PDF (${FilenameUtils.formatFileSize(first.fileSizeBytes)})"
                    )
                }
            } catch (t: Throwable) {
                showMessage("Could not generate sample PDF: ${t.localizedMessage}")
            }
        }
    }

    fun updateCompressionPreset(preset: CompressionPreset) {
        _uiState.update { it.copy(compressionPreset = preset) }
    }

    fun updateCompressionTargetKb(target: TargetSizePreset) {
        _uiState.update {
            it.copy(
                compressionPreset = CompressionPreset.CUSTOM_TARGET,
                compressionTargetKb = target
            )
        }
    }

    fun runPdfCompression() {
        val state = _uiState.value
        val source = state.selectedCompressionPdf ?: return
        if (state.isCompressingPdf) return

        viewModelScope.launch {
            _uiState.update { it.copy(isCompressingPdf = true, compressionResult = null) }
            try {
                val baseName = "Compressed_${source.displayName.removeSuffix(".pdf")}"
                val destinationFile = storageService.prepareDestinationFile(baseName)
                val result = pdfCompressionService.compressPdfFile(
                    context = appContext,
                    sourcePdfFile = source.localFile,
                    targetFile = destinationFile,
                    preset = state.compressionPreset,
                    targetSizeKb = if (state.compressionPreset == CompressionPreset.CUSTOM_TARGET) {
                        state.compressionTargetKb.targetKb
                    } else null
                )

                recentFilesRepository.recordSavedPdf(
                    file = result.outputFile,
                    pageCount = result.pageCount,
                    pageSizeLabel = "Compressed",
                    qualityLabel = state.compressionPreset.title
                )

                _uiState.update {
                    it.copy(
                        isCompressingPdf = false,
                        compressionResult = result,
                        snackbarMessage = "Compressed to ${FilenameUtils.formatFileSize(result.compressedSizeBytes)}"
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isCompressingPdf = false,
                        snackbarMessage = "Compression failed: ${t.localizedMessage}"
                    )
                }
            }
        }
    }

    /**
     * Handles hardware/gesture Back navigation across all screens.
     */
    fun handleBackNavigation(): Boolean {
        val state = _uiState.value
        if (state.fullScreenPreviewImage != null) {
            closeFullScreenImagePreview()
            return true
        }
        return when (state.currentScreen) {
            AppScreen.HOME -> false
            AppScreen.TOOLS_CATALOG,
            AppScreen.FILES_MANAGER,
            AppScreen.APP_SETTINGS,
            AppScreen.PDF_MERGE,
            AppScreen.PDF_COMPRESSION -> {
                navigateToHome()
                true
            }
            AppScreen.IMAGE_EDITOR -> {
                _uiState.update {
                    it.copy(
                        editingImageItem = null,
                        currentScreen = AppScreen.IMAGE_SELECTION
                    )
                }
                true
            }
            AppScreen.IMAGE_SELECTION -> {
                navigateToHome()
                true
            }
            AppScreen.PDF_SETTINGS -> {
                navigateToImageSelection()
                true
            }
            AppScreen.PDF_PREVIEW -> {
                activePreviewJob?.cancel()
                if (state.pdfPreviewState.isFromRecentFile) {
                    navigateToHome()
                } else {
                    _uiState.update { it.copy(currentScreen = AppScreen.PDF_SETTINGS) }
                }
                true
            }
            AppScreen.CONVERSION_SAVE -> {
                when (state.conversionState) {
                    is ConversionExecutionState.InProgress -> {
                        cancelConversion()
                        true
                    }
                    is ConversionExecutionState.Success -> {
                        startAnotherPdf()
                        true
                    }
                    is ConversionExecutionState.Error, ConversionExecutionState.Idle -> {
                        val fallbackScreen = if (state.selectedMergePdfs.isNotEmpty()) {
                            AppScreen.PDF_MERGE
                        } else if (state.selectedImages.isNotEmpty()) {
                            AppScreen.PDF_SETTINGS
                        } else {
                            AppScreen.HOME
                        }
                        _uiState.update {
                            it.copy(
                                currentScreen = fallbackScreen,
                                conversionState = ConversionExecutionState.Idle
                            )
                        }
                        true
                    }
                }
            }
        }
    }
}
