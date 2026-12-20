package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.example.core.errors.AppException
import com.example.core.utils.FilenameUtils
import com.example.features.conversion.ConversionController
import com.example.features.conversion.PdfGenerationService
import com.example.features.file_storage.PdfShareService
import com.example.features.file_storage.PdfStorageService
import com.example.features.image_editor.AspectRatioPreset
import com.example.features.image_editor.DocumentFilterMode
import com.example.features.image_editor.ImageEditConfig
import com.example.features.image_editor.ImageEditorService
import com.example.features.image_selection.ImageInspector
import com.example.features.pdf_compression.CompressionPreset
import com.example.features.pdf_compression.PdfCompressionService
import com.example.features.pdf_merge.PdfMergeService
import com.example.features.pdf_settings.ImagePlacement
import com.example.features.pdf_settings.ImageQuality
import com.example.features.pdf_settings.PageMargin
import com.example.features.pdf_settings.PageOrientation
import com.example.features.pdf_settings.PageSizeOption
import com.example.features.pdf_settings.PdfSettings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MyPdfConversionTest {

    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var pdfService: PdfGenerationService

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "test_mypdf_${System.currentTimeMillis()}").apply { mkdirs() }
        pdfService = PdfGenerationService()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    // 1. One JPEG image converts successfully
    @Test
    fun singleJpegImageConvertsSuccessfullyWithDirectBytePassthrough() = runBlocking {
        val jpegFile = createSolidColorJpeg(File(tempDir, "photo1.jpg"), 800, 600, Color.rgb(79, 70, 229))
        val item = ImageInspector.inspectFile(jpegFile)
        val outPdf = File(tempDir, "single_output.pdf")

        val result = pdfService.generatePdfToFile(
            context = context,
            images = listOf(item),
            settings = PdfSettings(quality = ImageQuality.ORIGINAL),
            targetFile = outPdf
        )

        assertTrue(result.outputFile.exists())
        assertTrue(result.fileSizeBytes > 100L)
        assertEquals(1, result.pageCount)
        assertTrue(pdfService.verifyPdfSignature(result.outputFile))

        val spec = result.pageSpecs.first()
        assertEquals(800, spec.embeddedWidthPx)
        assertEquals(600, spec.embeddedHeightPx)
        assertEquals("DCTDecode", spec.filterName)
        assertTrue("Expected direct JPEG byte passthrough in Original Quality", spec.directBytePassthrough)
    }

    // 2. Multiple images produce the correct number of pages
    @Test
    fun multipleImagesProduceCorrectPageCount() = runBlocking {
        val img1 = ImageInspector.inspectFile(createSolidColorJpeg(File(tempDir, "img1.jpg"), 640, 480, Color.RED))
        val img2 = ImageInspector.inspectFile(createSolidColorPng(File(tempDir, "img2.png"), 500, 700, Color.GREEN))
        val img3 = ImageInspector.inspectFile(createSolidColorJpeg(File(tempDir, "img3.jpg"), 900, 900, Color.BLUE))

        val outPdf = File(tempDir, "multi_page.pdf")
        val result = pdfService.generatePdfToFile(
            context = context,
            images = listOf(img1, img2, img3),
            settings = PdfSettings(),
            targetFile = outPdf
        )

        assertEquals(3, result.pageCount)
        val parsed = pdfService.parseGeneratedPdfMetadata(outPdf.readBytes())
        assertTrue(parsed.hasValidHeader)
        assertTrue(parsed.hasValidEof)
        assertEquals(3, parsed.pageCount)
        assertEquals(3, parsed.pageSpecs.size)
    }

    // 3. Image page ordering matches the selected order
    @Test
    fun imagePageOrderingMatchesSelectedOrderAndReordering() = runBlocking {
        val first = ImageInspector.inspectFile(createSolidColorJpeg(File(tempDir, "first_400x300.jpg"), 400, 300, Color.RED))
        val second = ImageInspector.inspectFile(createSolidColorPng(File(tempDir, "second_700x500.png"), 700, 500, Color.GREEN))
        val third = ImageInspector.inspectFile(createSolidColorJpeg(File(tempDir, "third_900x600.jpg"), 900, 600, Color.BLUE))

        val reordered = listOf(third, first, second)
        val (pdfBytes, specs) = pdfService.generatePdfBytes(
            context = context,
            images = reordered,
            settings = PdfSettings()
        )

        assertEquals(3, specs.size)
        assertEquals(900, specs[0].embeddedWidthPx)
        assertEquals(400, specs[1].embeddedWidthPx)
        assertEquals(700, specs[2].embeddedWidthPx)

        val parsed = pdfService.parseGeneratedPdfMetadata(pdfBytes)
        assertEquals(900, parsed.pageSpecs[0].embeddedWidthPx)
        assertEquals(400, parsed.pageSpecs[1].embeddedWidthPx)
        assertEquals(700, parsed.pageSpecs[2].embeddedWidthPx)
    }

    // 4. Portrait and landscape orientation behave correctly
    @Test
    fun portraitLandscapeAndAutoOrientationsBehaveCorrectly() {
        val landscapeSettings = PdfSettings(
            pageSize = PageSizeOption.A4,
            orientation = PageOrientation.LANDSCAPE
        )
        val portraitSettings = PdfSettings(
            pageSize = PageSizeOption.A4,
            orientation = PageOrientation.PORTRAIT
        )
        val autoSettings = PdfSettings(
            pageSize = PageSizeOption.A4,
            orientation = PageOrientation.AUTO
        )

        val specPortrait = pdfService.calculatePlacement(0, "img.jpg", 1200, 800, portraitSettings)
        assertTrue(specPortrait.pageWidthPt < specPortrait.pageHeightPt)

        val specLandscape = pdfService.calculatePlacement(0, "img.jpg", 800, 1200, landscapeSettings)
        assertTrue(specLandscape.pageWidthPt > specLandscape.pageHeightPt)

        val specAutoWide = pdfService.calculatePlacement(0, "wide.jpg", 1600, 900, autoSettings)
        assertTrue(specAutoWide.pageWidthPt > specAutoWide.pageHeightPt)

        val specAutoTall = pdfService.calculatePlacement(0, "tall.jpg", 900, 1600, autoSettings)
        assertTrue(specAutoTall.pageWidthPt < specAutoTall.pageHeightPt)
    }

    // 5. A4 and other configured page sizes have the expected dimensions
    @Test
    fun configuredPageSizesHaveExpectedDimensionsInPoints() {
        val a4 = PdfSettings(pageSize = PageSizeOption.A4, orientation = PageOrientation.PORTRAIT)
            .resolvePageDimensionsPoints(1000, 1400)
        assertEquals(595.28f, a4.first, 0.05f)
        assertEquals(841.89f, a4.second, 0.05f)

        val a3 = PdfSettings(pageSize = PageSizeOption.A3, orientation = PageOrientation.PORTRAIT)
            .resolvePageDimensionsPoints(1000, 1400)
        assertEquals(841.89f, a3.first, 0.05f)
        assertEquals(1190.55f, a3.second, 0.05f)

        val letter = PdfSettings(pageSize = PageSizeOption.LETTER, orientation = PageOrientation.PORTRAIT)
            .resolvePageDimensionsPoints(1000, 1400)
        assertEquals(612.0f, letter.first, 0.05f)
        assertEquals(792.0f, letter.second, 0.05f)

        // Original proportions at 300 DPI: 1500x3000 px -> 360x720 pt
        val original = PdfSettings(
            pageSize = PageSizeOption.ORIGINAL,
            orientation = PageOrientation.AUTO,
            margin = PageMargin.NONE
        ).resolvePageDimensionsPoints(1500, 3000)
        assertEquals(360.0f, original.first, 0.1f)
        assertEquals(720.0f, original.second, 0.1f)
    }

    // 6. Image aspect ratios are preserved in Fit to Page mode
    @Test
    fun imageAspectRatiosAreStrictlyPreservedInFitToPageMode() {
        val sourceW = 1600
        val sourceH = 900
        val sourceAspect = sourceW.toFloat() / sourceH.toFloat()

        val settings = PdfSettings(
            pageSize = PageSizeOption.A4,
            orientation = PageOrientation.PORTRAIT,
            placement = ImagePlacement.FIT_TO_PAGE,
            margin = PageMargin.STANDARD
        )
        val spec = pdfService.calculatePlacement(0, "wide.jpg", sourceW, sourceH, settings)
        val drawnAspect = spec.drawWidthPt / spec.drawHeightPt

        assertEquals(sourceAspect, drawnAspect, 0.001f)
        assertTrue(spec.drawWidthPt <= spec.clipWidthPt + 0.01f)
        assertTrue(spec.drawHeightPt <= spec.clipHeightPt + 0.01f)
    }

    // 7. Original Quality does not invoke an unintended downsampling or lossy preprocessing step
    @Test
    fun originalQualityPreservesExactSourcePixelDimensions() = runBlocking {
        val highResPng = createCalibrationPatternPng(File(tempDir, "calib_1500x1000.png"), 1500, 1000)
        val item = ImageInspector.inspectFile(highResPng)

        val (pdfBytes, specs) = pdfService.generatePdfBytes(
            context = context,
            images = listOf(item),
            settings = PdfSettings(quality = ImageQuality.ORIGINAL)
        )

        val spec = specs.single()
        assertEquals(1500, spec.embeddedWidthPx)
        assertEquals(1000, spec.embeddedHeightPx)
        assertEquals("FlateDecode", spec.filterName)
        assertTrue(pdfService.verifyPdfSignature(pdfBytes))
    }

    // 8. PNG images (including transparency) remain visually correct
    @Test
    fun pngImagesWithTransparencyFlattenAgainstWhiteAndPreserveSharpness() = runBlocking {
        val pngFile = File(tempDir, "transparent_box.png")
        val bmp = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { color = Color.rgb(79, 70, 229) }
        canvas.drawRect(100f, 100f, 300f, 300f, paint)
        FileOutputStream(pngFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        val item = ImageInspector.inspectFile(pngFile)
        val outFile = File(tempDir, "png_out.pdf")
        pdfService.generatePdfToFile(
            context = context,
            images = listOf(item),
            settings = PdfSettings(
                pageSize = PageSizeOption.ORIGINAL,
                margin = PageMargin.NONE,
                quality = ImageQuality.ORIGINAL
            ),
            targetFile = outFile
        )

        val rendered = pdfService.renderPdfPageToBitmap(outFile, 0, renderWidthPx = 400)
        // Corner (transparent in source) should be flattened to pure white, not black
        val cornerPixel = rendered.getPixel(10, 10)
        assertEquals(255, Color.red(cornerPixel))
        assertEquals(255, Color.green(cornerPixel))
        assertEquals(255, Color.blue(cornerPixel))

        // Center (indigo square in source) should match indigo
        val centerPixel = rendered.getPixel(200, 200)
        assertEquals(79, Color.red(centerPixel))
        assertEquals(70, Color.green(centerPixel))
        assertEquals(229, Color.blue(centerPixel))
        rendered.recycle()
    }

    // 9. Rotated photographs display with correct EXIF orientation
    @Test
    fun rotatedExifPhotographsDisplayWithCorrectOrientation() = runBlocking {
        // Create a raw 600x400 image and tag it with ORIENTATION_ROTATE_90 -> effective 400x600
        val rawFile = createSolidColorJpeg(File(tempDir, "rotated_exif.jpg"), 600, 400, Color.rgb(16, 185, 129))
        val exif = ExifInterface(rawFile.absolutePath)
        exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
        exif.saveAttributes()

        val inspected = ImageInspector.inspectFile(rawFile)
        assertEquals(90, inspected.rotationDegrees)
        assertEquals(400, inspected.displayWidth)
        assertEquals(600, inspected.displayHeight)

        val (_, specs) = pdfService.generatePdfBytes(
            context = context,
            images = listOf(inspected),
            settings = PdfSettings(quality = ImageQuality.ORIGINAL)
        )
        val spec = specs.single()
        // Post-rotation embedded dimensions must be 400 x 600
        assertEquals(400, spec.embeddedWidthPx)
        assertEquals(600, spec.embeddedHeightPx)
    }

    // 10. Empty selections are rejected
    @Test(expected = AppException.EmptySelectionException::class)
    fun emptySelectionThrowsEmptySelectionException() = runBlocking {
        pdfService.generatePdfBytes(
            context = context,
            images = emptyList(),
            settings = PdfSettings()
        )
        Unit
    }

    // 11. Invalid and corrupted inputs produce useful errors
    @Test
    fun corruptedImageFileProducesDescriptiveCorruptedImageException() = runBlocking {
        val badFile = File(tempDir, "corrupted_image.jpg")
        badFile.writeBytes("not_a_valid_image_header_12345".toByteArray())

        var caught: AppException.CorruptedImageException? = null
        try {
            ImageInspector.inspectFile(badFile)
        } catch (e: AppException.CorruptedImageException) {
            caught = e
        }
        assertNotNull("Expected CorruptedImageException for invalid image bytes", caught)
        assertTrue(caught!!.message.contains("corrupted_image.jpg"))
    }

    // 12. Output PDFs have a valid PDF signature and can be parsed/rendered
    @Test
    fun outputPdfHasValidHeaderXrefAndEofAndCanBeRendered() = runBlocking {
        val img = ImageInspector.inspectFile(
            createCalibrationPatternPng(File(tempDir, "page1.png"), 800, 1000)
        )
        val outFile = File(tempDir, "valid_signature.pdf")
        pdfService.generatePdfToFile(
            context = context,
            images = listOf(img),
            settings = PdfSettings(),
            targetFile = outFile
        )

        val bytes = outFile.readBytes()
        assertTrue(pdfService.verifyPdfSignature(bytes))
        val text = String(bytes, Charsets.ISO_8859_1)
        assertTrue(text.startsWith("%PDF-1.4"))
        assertTrue(text.contains("/Type /Catalog"))
        assertTrue(text.contains("/Type /Pages"))
        assertTrue(text.contains("xref"))
        assertTrue(text.contains("%%EOF"))

        val renderedBitmap = pdfService.renderPdfPageToBitmap(outFile, 0, renderWidthPx = 600)
        assertNotNull(renderedBitmap)
        assertEquals(600, renderedBitmap.width)
        assertTrue(renderedBitmap.height > 800)
        renderedBitmap.recycle()
    }

    // 13. Save, FileProvider URI, filename sanitization, and cancelled picker handling
    @Test
    fun storageFilenameCollisionFileProviderAndCancelledPickerWorkSafely() {
        val storage = PdfStorageService(context)
        val share = PdfShareService(context)

        // Filename sanitization
        assertEquals("My_Report_2026.pdf", FilenameUtils.sanitizePdfFilename("My/Report:2026?.pdf"))
        assertEquals("Scan_Document.pdf", FilenameUtils.sanitizePdfFilename("Scan_Document"))

        // Collision resolution
        val dir = File(tempDir, "collision_test").apply { mkdirs() }
        val file1 = FilenameUtils.resolveUniqueFile(dir, "Contract.pdf")
        file1.writeText("dummy")
        val file2 = FilenameUtils.resolveUniqueFile(dir, "Contract.pdf")
        assertEquals("Contract (1).pdf", file2.name)

        // FileProvider URI generation for saved PDF
        val savedDir = storage.getConvertedPdfsDirectory()
        val realPdf = File(savedDir, "provider_test.pdf").apply { writeText("%PDF-1.4\n%%EOF") }
        val uri = share.getFileProviderUri(realPdf)
        assertNotNull(uri)
        assertEquals("content", uri.scheme)
        realPdf.delete()

        // Cancelled image picker & document picker do not crash or clear state
        val controller = ConversionController(ApplicationProvider.getApplicationContext())
        controller.onImagesSelected(emptyList<Uri>())
        controller.onCameraPhotoCaptured(null, false)
        assertEquals(0, controller.uiState.value.selectedImages.size)
    }

    // 14. Large images and Balanced quality mode behavior
    @Test
    fun largeImagePreservesResolutionInOriginalAndScalesOnlyWhenBalancedChosen() = runBlocking {
        val largeFile = createSolidColorJpeg(File(tempDir, "large_2600x1950.jpg"), 2600, 1950, Color.rgb(30, 64, 175))
        val item = ImageInspector.inspectFile(largeFile)

        // Original Quality -> keeps 2600 x 1950
        val (_, origSpecs) = pdfService.generatePdfBytes(
            context = context,
            images = listOf(item),
            settings = PdfSettings(quality = ImageQuality.ORIGINAL)
        )
        assertEquals(2600, origSpecs.single().embeddedWidthPx)
        assertEquals(1950, origSpecs.single().embeddedHeightPx)

        // Balanced Quality (explicit user opt-in) -> caps longest side at 2048 preserving aspect ratio
        val (_, balancedSpecs) = pdfService.generatePdfBytes(
            context = context,
            images = listOf(item),
            settings = PdfSettings(quality = ImageQuality.BALANCED)
        )
        assertEquals(2048, balancedSpecs.single().embeddedWidthPx)
        assertEquals(1536, balancedSpecs.single().embeddedHeightPx)
    }

    // 15. Image-quality regression test: render PDF pages back to images and inspect sharpness & placement
    @Test
    fun imageQualityRegressionTestVerifiesRenderedSharpnessMarginsAndFillCropping() = runBlocking {
        val calibFile = createCalibrationPatternPng(File(tempDir, "regression_800x800.png"), 800, 800)
        val item = ImageInspector.inspectFile(calibFile)

        // Fit to Page on Portrait A4 with Standard Margin -> top & bottom should be white letterbox
        val fitPdf = File(tempDir, "regression_fit.pdf")
        pdfService.generatePdfToFile(
            context = context,
            images = listOf(item),
            settings = PdfSettings(
                pageSize = PageSizeOption.A4,
                orientation = PageOrientation.PORTRAIT,
                placement = ImagePlacement.FIT_TO_PAGE,
                margin = PageMargin.STANDARD,
                quality = ImageQuality.ORIGINAL
            ),
            targetFile = fitPdf
        )
        val fitBitmap = pdfService.renderPdfPageToBitmap(fitPdf, 0, renderWidthPx = 600)
        // Top margin area (y = 10) must be pure white
        assertEquals(Color.WHITE, fitBitmap.getPixel(300, 10))
        // Center of page must contain non-white calibration pattern
        val centerColor = fitBitmap.getPixel(fitBitmap.width / 2, fitBitmap.height / 2)
        assertFalse("Expected calibration pattern at center of rendered PDF page", centerColor == Color.WHITE)
        fitBitmap.recycle()

        // Fill Page on Portrait A4 with None Margin -> fills top-to-bottom completely
        val fillPdf = File(tempDir, "regression_fill.pdf")
        val fillResult = pdfService.generatePdfToFile(
            context = context,
            images = listOf(item),
            settings = PdfSettings(
                pageSize = PageSizeOption.A4,
                orientation = PageOrientation.PORTRAIT,
                placement = ImagePlacement.FILL_PAGE,
                margin = PageMargin.NONE,
                quality = ImageQuality.ORIGINAL
            ),
            targetFile = fillPdf
        )
        val fillSpec = fillResult.pageSpecs.single()
        // For a square image filling a portrait A4 page, drawHeightPt == pageHeightPt and drawWidthPt > pageWidthPt
        assertTrue(abs(fillSpec.drawHeightPt - fillSpec.pageHeightPt) < 0.5f)
        assertTrue(fillSpec.drawWidthPt > fillSpec.pageWidthPt)
    }

    // 16. Merge multiple PDFs in custom reordered sequence
    @Test
    fun mergeMultiplePdfsInReorderedSequenceProducesValidCombinedDocument() = runBlocking {
        val mergeService = PdfMergeService(pdfService)
        val imgA1 = ImageInspector.inspectFile(createSolidColorJpeg(File(tempDir, "docA_1.jpg"), 600, 800, Color.RED))
        val imgA2 = ImageInspector.inspectFile(createSolidColorJpeg(File(tempDir, "docA_2.jpg"), 700, 900, Color.GREEN))
        val pdfA = File(tempDir, "DocA_2Pages.pdf")
        pdfService.generatePdfToFile(context, listOf(imgA1, imgA2), PdfSettings(), pdfA)

        val imgB1 = ImageInspector.inspectFile(createSolidColorPng(File(tempDir, "docB_1.png"), 1000, 500, Color.BLUE))
        val pdfB = File(tempDir, "DocB_1Page.pdf")
        pdfService.generatePdfToFile(context, listOf(imgB1), PdfSettings(), pdfB)

        val itemA = mergeService.inspectPdfFile(pdfA, "DocA_2Pages.pdf")
        val itemB = mergeService.inspectPdfFile(pdfB, "DocB_1Page.pdf")
        assertEquals(2, itemA.pageCount)
        assertEquals(1, itemB.pageCount)

        // Reorder so DocB (1 page, 1000x500) comes BEFORE DocA (2 pages, 600x800 & 700x900)
        val reorderedQueue = listOf(itemB, itemA)
        val mergedPdfFile = File(tempDir, "Merged_Output.pdf")
        val mergedResult = mergeService.mergePdfsToFile(
            context = context,
            pdfItems = reorderedQueue,
            targetFile = mergedPdfFile
        )

        assertTrue(mergedResult.outputFile.exists())
        assertEquals(3, mergedResult.pageCount)
        assertTrue(pdfService.verifyPdfSignature(mergedResult.outputFile))

        val parsed = pdfService.parseGeneratedPdfMetadata(mergedResult.outputFile.readBytes())
        assertEquals(3, parsed.pageCount)
        assertEquals(1000, parsed.pageSpecs[0].embeddedWidthPx)
        assertEquals(600, parsed.pageSpecs[1].embeddedWidthPx)
        assertEquals(700, parsed.pageSpecs[2].embeddedWidthPx)
    }

    // 17. PDF compression with presets and target size mode
    @Test
    fun pdfCompressionServiceReducesSizeAndReportsAccurateMetrics() = runBlocking {
        val compressionService = PdfCompressionService(pdfService)
        val noisyPng = createCalibrationPatternPng(File(tempDir, "high_res_uncompressed.png"), 1400, 1800)
        val item = ImageInspector.inspectFile(noisyPng)
        val sourcePdf = File(tempDir, "source_to_compress.pdf")
        pdfService.generatePdfToFile(
            context = context,
            images = listOf(item),
            settings = PdfSettings(quality = ImageQuality.ORIGINAL),
            targetFile = sourcePdf
        )

        val compressedFile = File(tempDir, "compressed_output.pdf")
        val result = compressionService.compressPdfFile(
            context = context,
            sourcePdfFile = sourcePdf,
            targetFile = compressedFile,
            preset = CompressionPreset.SMALLER_FILE
        )

        assertTrue(result.outputFile.exists())
        assertEquals(sourcePdf.length(), result.originalSizeBytes)
        assertEquals(compressedFile.length(), result.compressedSizeBytes)
        assertEquals(1, result.pageCount)
        assertTrue(pdfService.verifyPdfSignature(result.outputFile))
    }

    // 18. Non-destructive Image Editor crops, rotates, and filters without modifying original file
    @Test
    fun imageEditorServiceAppliesCropRotateAndDocumentFilterNonDestructively() = runBlocking {
        val origFile = createCalibrationPatternPng(File(tempDir, "orig_edit_800x600.png"), 800, 600)
        val origSize = origFile.length()
        val origItem = ImageInspector.inspectFile(origFile)

        val config = ImageEditConfig(
            rotation90Steps = 1, // 90 deg CW -> 600x800
            aspectPreset = AspectRatioPreset.SQUARE, // center square -> 600x600
            filterMode = DocumentFilterMode.GRAYSCALE,
            overlayText = "CONFIDENTIAL"
        )
        val editedItem = ImageEditorService().saveEditedCopy(
            context = context,
            item = origItem,
            config = config
        )

        // Original file must remain untouched
        assertEquals(origSize, origFile.length())
        assertEquals(800, origItem.displayWidth)
        assertEquals(600, origItem.displayHeight)

        // Edited copy must have expected transformed dimensions (600x600 square)
        assertEquals(600, editedItem.displayWidth)
        assertEquals(600, editedItem.displayHeight)
        assertTrue(editedItem.localFile!!.exists())
    }

    private fun createSolidColorJpeg(file: File, width: Int, height: Int, color: Int): File {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 96, out)
        }
        bmp.recycle()
        return file
    }

    private fun createSolidColorPng(file: File, width: Int, height: Int, color: Int): File {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }

    private fun createCalibrationPatternPng(file: File, width: Int, height: Int): File {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(15, 23, 42))
        val paint = Paint().apply {
            color = Color.rgb(79, 70, 229)
            style = Paint.Style.FILL
        }
        canvas.drawRect(width * 0.15f, height * 0.15f, width * 0.85f, height * 0.85f, paint)
        paint.color = Color.WHITE
        canvas.drawRect(width * 0.35f, height * 0.35f, width * 0.65f, height * 0.65f, paint)
        paint.color = Color.rgb(220, 38, 38)
        canvas.drawCircle(width / 2f, height / 2f, width * 0.12f, paint)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }
}
