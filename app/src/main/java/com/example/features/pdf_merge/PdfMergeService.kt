package com.example.features.pdf_merge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.core.errors.AppException
import com.example.features.conversion.PagePlacementSpec
import com.example.features.conversion.PdfGenerationResult
import com.example.features.conversion.PdfGenerationService
import com.example.features.image_selection.ImageInspector
import com.example.features.pdf_settings.ImageQuality
import com.example.features.pdf_settings.PageMargin
import com.example.features.pdf_settings.PageSizeOption
import com.example.features.pdf_settings.PdfSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class PdfMergeService(
    private val pdfGenerationService: PdfGenerationService = PdfGenerationService()
) {

    /**
     * Copies a selected PDF [Uri] into app cache, validates its PDF header,
     * extracts its page count, and renders a first-page thumbnail.
     */
    fun inspectPdfUri(context: Context, uri: Uri): SelectedPdfMergeItem {
        val displayName = queryDisplayName(context, uri) ?: "Document_${System.currentTimeMillis()}.pdf"
        val cacheDir = File(context.cacheDir, "merge_pdf_imports").apply { mkdirs() }
        val safeName = displayName.replace(Regex("""[^\w.\-]"""), "_")
            .let { if (it.lowercase(Locale.US).endsWith(".pdf")) it else "$it.pdf" }
        val localCopy = File(cacheDir, "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(localCopy).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalArgumentException("Could not open selected PDF file: $displayName")

        return inspectPdfFile(localCopy, displayName)
    }

    /**
     * Validates a local PDF [file], extracts its page count and dimensions,
     * and generates a thumbnail for page 1.
     */
    fun inspectPdfFile(file: File, customDisplayName: String? = null): SelectedPdfMergeItem {
        if (!file.exists() || file.length() < 16L) {
            throw IllegalArgumentException("PDF file '${customDisplayName ?: file.name}' is empty or missing.")
        }

        val headerBytes = ByteArray(8)
        file.inputStream().use { it.read(headerBytes) }
        val headerStr = String(headerBytes, StandardCharsets.US_ASCII)
        if (!headerStr.startsWith("%PDF-")) {
            throw IllegalArgumentException("File '${customDisplayName ?: file.name}' is not a valid PDF document.")
        }

        val pdfBytes = file.readBytes()
        val parsedMeta = pdfGenerationService.parseGeneratedPdfMetadata(pdfBytes)

        var detectedPageCount = parsedMeta.pageCount
        var firstW = parsedMeta.pageSpecs.firstOrNull()?.pageWidthPt ?: 595.28f
        var firstH = parsedMeta.pageSpecs.firstOrNull()?.pageHeightPt ?: 841.89f

        // Try Android native PdfRenderer if pageCount wasn't in metadata
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount > 0) {
                        detectedPageCount = renderer.pageCount
                        renderer.openPage(0).use { page ->
                            if (page.width > 0 && page.height > 0) {
                                firstW = page.width.toFloat()
                                firstH = page.height.toFloat()
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Fallback to regex /Count when running in JVM unit tests
        }

        if (detectedPageCount <= 0) {
            val ascii = String(pdfBytes, StandardCharsets.ISO_8859_1)
            val countMatches = Regex("""/Count\s+(\d+)""").findAll(ascii)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .toList()
            detectedPageCount = countMatches.maxOrNull() ?: 1
        }

        val thumbnail = try {
            pdfGenerationService.renderPdfPageToBitmap(file, 0, renderWidthPx = 280)
        } catch (_: Throwable) {
            null
        }

        return SelectedPdfMergeItem(
            displayName = customDisplayName ?: file.name,
            localFile = file,
            fileSizeBytes = file.length(),
            pageCount = max(1, detectedPageCount),
            firstPageWidthPt = firstW,
            firstPageHeightPt = firstH,
            thumbnailBitmap = thumbnail
        )
    }

    /**
     * Merges multiple [pdfItems] in their exact list order into [targetFile].
     * Preserves original embedded XObject streams (`/DCTDecode` or `/FlateDecode`) without
     * re-encoding when merging MyPDF documents, and uses high-DPI rendering for external PDFs.
     */
    suspend fun mergePdfsToFile(
        context: Context,
        pdfItems: List<SelectedPdfMergeItem>,
        targetFile: File,
        onProgress: (processedDocs: Int, totalDocs: Int, currentDocName: String) -> Unit = { _, _, _ -> }
    ): PdfGenerationResult = withContext(Dispatchers.Default) {
        if (pdfItems.isEmpty()) {
            throw AppException.EmptySelectionException()
        }

        val tempFile = File(
            targetFile.parentFile ?: context.cacheDir,
            ".tmp_merge_${targetFile.name}_${System.currentTimeMillis()}"
        )

        try {
            val mergedSpecs = FileOutputStream(tempFile).use { fileOut ->
                writeMergedPdfStream(
                    pdfItems = pdfItems,
                    outputStream = fileOut,
                    onProgress = onProgress
                )
            }

            currentCoroutineContext().ensureActive()

            if (!tempFile.exists() || !pdfGenerationService.verifyPdfSignature(tempFile)) {
                throw AppException.StorageWriteException("Merged PDF failed header/EOF signature verification.")
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            PdfGenerationResult(
                outputFile = targetFile,
                fileSizeBytes = targetFile.length(),
                pageCount = mergedSpecs.size,
                pageSpecs = mergedSpecs
            )
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (ae: AppException) {
            tempFile.delete()
            throw ae
        } catch (t: Throwable) {
            tempFile.delete()
            throw AppException.StorageWriteException(
                message = "Failed to merge PDF files: ${t.localizedMessage ?: "Unexpected error"}",
                cause = t
            )
        }
    }

    private data class ExtractedPagePayload(
        val spec: PagePlacementSpec,
        val streamBytes: ByteArray
    )

    private suspend fun writeMergedPdfStream(
        pdfItems: List<SelectedPdfMergeItem>,
        outputStream: OutputStream,
        onProgress: (processedDocs: Int, totalDocs: Int, currentDocName: String) -> Unit
    ): List<PagePlacementSpec> {
        val extractedPages = mutableListOf<ExtractedPagePayload>()
        val totalDocs = pdfItems.size

        for ((docIndex, item) in pdfItems.withIndex()) {
            currentCoroutineContext().ensureActive()
            onProgress(docIndex, totalDocs, item.displayName)

            val docPages = extractPagesFromPdfFile(item.localFile, item.displayName, extractedPages.size)
            extractedPages.addAll(docPages)

            onProgress(docIndex + 1, totalDocs, item.displayName)
        }

        if (extractedPages.isEmpty()) {
            throw AppException.StorageWriteException("No valid pages could be extracted from the selected PDFs.")
        }

        val countingOut = CountingOutputStream(outputStream)
        val objectOffsets = mutableMapOf<Int, Long>()
        val totalPages = extractedPages.size
        val totalObjects = 2 + totalPages * 3
        val finalSpecs = mutableListOf<PagePlacementSpec>()

        // Write PDF 1.4 Header
        countingOut.writeAscii("%PDF-1.4\n")
        countingOut.writeBytes(
            byteArrayOf(
                '%'.code.toByte(),
                0xE2.toByte(),
                0xE3.toByte(),
                0xCF.toByte(),
                0xD3.toByte(),
                '\n'.code.toByte()
            )
        )

        // Object 1: Catalog
        objectOffsets[1] = countingOut.bytesWritten
        countingOut.writeAscii(
            "1 0 obj\n" +
                "<< /Type /Catalog /Pages 2 0 R /ViewerPreferences << /PrintScaling /None >> >>\n" +
                "endobj\n"
        )

        val pageObjectRefs = StringBuilder()
        for ((globalPageIdx, pagePayload) in extractedPages.withIndex()) {
            currentCoroutineContext().ensureActive()

            val pageObjId = 3 + globalPageIdx * 3
            val contentObjId = 4 + globalPageIdx * 3
            val imageObjId = 5 + globalPageIdx * 3
            if (pageObjectRefs.isNotEmpty()) pageObjectRefs.append(' ')
            pageObjectRefs.append("$pageObjId 0 R")

            val spec = pagePayload.spec.copy(pageIndex = globalPageIdx)
            finalSpecs.add(spec)

            // Write Page Object
            objectOffsets[pageObjId] = countingOut.bytesWritten
            val mediaW = formatPdfFloat(spec.pageWidthPt)
            val mediaH = formatPdfFloat(spec.pageHeightPt)
            countingOut.writeAscii(
                "$pageObjId 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $mediaW $mediaH] " +
                    "/Resources << /ProcSet [/PDF /ImageC /ImageB] /XObject << /Im0 $imageObjId 0 R >> >> " +
                    "/Contents $contentObjId 0 R >>\n" +
                    "endobj\n"
            )

            // Write Page Content Stream
            val clipX = formatPdfFloat(spec.clipXPt)
            val clipY = formatPdfFloat(spec.clipYPt)
            val clipW = formatPdfFloat(spec.clipWidthPt)
            val clipH = formatPdfFloat(spec.clipHeightPt)
            val drawW = formatPdfFloat(spec.drawWidthPt)
            val drawH = formatPdfFloat(spec.drawHeightPt)
            val drawX = formatPdfFloat(spec.drawXPt)
            val drawY = formatPdfFloat(spec.drawYPt)

            val contentBuilder = StringBuilder()
            contentBuilder.append(
                "%MyPDF-Page-Meta: index=$globalPageIdx|widthPx=${spec.embeddedWidthPx}|heightPx=${spec.embeddedHeightPx}|" +
                    "pageW=$mediaW|pageH=$mediaH|margin=${formatPdfFloat(spec.marginPt)}|" +
                    "drawX=$drawX|drawY=$drawY|drawW=$drawW|drawH=$drawH|" +
                    "clipX=$clipX|clipY=$clipY|clipW=$clipW|clipH=$clipH|" +
                    "filter=${spec.filterName}|colorSpace=${spec.colorSpace}|" +
                    "dpi=${spec.effectiveDpi}|passthrough=${spec.directBytePassthrough}\n"
            )
            contentBuilder.append("q\n1 1 1 rg\n0 0 $mediaW $mediaH re f\nQ\n")
            contentBuilder.append("q\n")
            contentBuilder.append("$clipX $clipY $clipW $clipH re W n\n")
            contentBuilder.append("$drawW 0 0 $drawH $drawX $drawY cm\n")
            contentBuilder.append("/Im0 Do\n")
            contentBuilder.append("Q\n")

            val contentBytes = contentBuilder.toString().toByteArray(StandardCharsets.US_ASCII)
            objectOffsets[contentObjId] = countingOut.bytesWritten
            countingOut.writeAscii("$contentObjId 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n")
            countingOut.writeBytes(contentBytes)
            countingOut.writeAscii("\nendstream\nendobj\n")

            // Write Image XObject Stream
            objectOffsets[imageObjId] = countingOut.bytesWritten
            countingOut.writeAscii(
                "$imageObjId 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image " +
                    "/Width ${spec.embeddedWidthPx} /Height ${spec.embeddedHeightPx} " +
                    "/ColorSpace /${spec.colorSpace} " +
                    "/BitsPerComponent 8 " +
                    "/Interpolate true " +
                    "/Filter /${spec.filterName} " +
                    "/Length ${pagePayload.streamBytes.size} >>\n" +
                    "stream\n"
            )
            countingOut.writeBytes(pagePayload.streamBytes)
            countingOut.writeAscii("\nendstream\nendobj\n")
        }

        // Object 2: Pages Root
        objectOffsets[2] = countingOut.bytesWritten
        countingOut.writeAscii(
            "2 0 obj\n" +
                "<< /Type /Pages /Kids [$pageObjectRefs] /Count $totalPages >>\n" +
                "endobj\n"
        )

        // Write Cross-Reference Table
        val xrefOffset = countingOut.bytesWritten
        countingOut.writeAscii("xref\n0 ${totalObjects + 1}\n")
        countingOut.writeAscii("0000000000 65535 f \n")
        for (objId in 1..totalObjects) {
            val offset = objectOffsets[objId] ?: 0L
            countingOut.writeAscii(String.format(Locale.US, "%010d 00000 n \n", offset))
        }

        // Write Trailer and EOF
        countingOut.writeAscii(
            "trailer\n" +
                "<< /Size ${totalObjects + 1} /Root 1 0 R >>\n" +
                "startxref\n" +
                "$xrefOffset\n" +
                "%%EOF\n"
        )
        countingOut.flush()

        return finalSpecs
    }

    /**
     * Extracts all pages from [pdfFile].
     * Fast-path: If [pdfFile] contains embedded MyPDF XObjects, copies their raw compressed stream bytes
     * losslessly without re-encoding.
     * Fallback path: Uses Android's native [PdfRenderer] to render each page at high resolution.
     */
    private fun extractPagesFromPdfFile(
        pdfFile: File,
        docName: String,
        startingGlobalIndex: Int
    ): List<ExtractedPagePayload> {
        val pdfBytes = pdfFile.readBytes()
        val parsed = pdfGenerationService.parseGeneratedPdfMetadata(pdfBytes)

        // Fast-path: Lossless XObject stream passthrough for MyPDF-structured PDFs
        if (parsed.pageSpecs.isNotEmpty()) {
            val ascii = String(pdfBytes, StandardCharsets.ISO_8859_1)
            val losslessPages = mutableListOf<ExtractedPagePayload>()
            var allExtracted = true

            for ((localIdx, spec) in parsed.pageSpecs.withIndex()) {
                val imageObjId = 5 + localIdx * 3
                val rawStream = extractRawXObjectStreamBytes(pdfBytes, ascii, imageObjId)
                if (rawStream != null) {
                    losslessPages.add(
                        ExtractedPagePayload(
                            spec = spec.copy(
                                pageIndex = startingGlobalIndex + localIdx,
                                sourceImageName = "$docName (Page ${localIdx + 1})",
                                directBytePassthrough = true
                            ),
                            streamBytes = rawStream
                        )
                    )
                } else {
                    allExtracted = false
                    break
                }
            }

            if (allExtracted && losslessPages.isNotEmpty()) {
                return losslessPages
            }
        }

        // Fallback path for external arbitrary PDFs: Render via Android PdfRenderer at high DPI
        val renderedPages = mutableListOf<ExtractedPagePayload>()
        try {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    for (pageIdx in 0 until count) {
                        renderer.openPage(pageIdx).use { page ->
                            val pageW = if (page.width > 0) page.width.toFloat() else 595.28f
                            val pageH = if (page.height > 0) page.height.toFloat() else 841.89f
                            // Render at 2.5x point dimensions (~180-220 DPI) for clean sharpness
                            val renderW = max(600, (pageW * 2.5f).roundToInt())
                            val renderH = max(600, (pageH * 2.5f).roundToInt())

                            val bmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val jpegOut = ByteArrayOutputStream(64 * 1024)
                            bmp.compress(Bitmap.CompressFormat.JPEG, 98, jpegOut)
                            bmp.recycle()

                            val spec = PagePlacementSpec(
                                pageIndex = startingGlobalIndex + pageIdx,
                                sourceImageName = "$docName (Page ${pageIdx + 1})",
                                embeddedWidthPx = renderW,
                                embeddedHeightPx = renderH,
                                pageWidthPt = pageW,
                                pageHeightPt = pageH,
                                marginPt = 0f,
                                drawXPt = 0f,
                                drawYPt = 0f,
                                drawWidthPt = pageW,
                                drawHeightPt = pageH,
                                clipXPt = 0f,
                                clipYPt = 0f,
                                clipWidthPt = pageW,
                                clipHeightPt = pageH,
                                filterName = "DCTDecode",
                                colorSpace = "DeviceRGB",
                                effectiveDpi = 180,
                                directBytePassthrough = false
                            )
                            renderedPages.add(
                                ExtractedPagePayload(
                                    spec = spec,
                                    streamBytes = jpegOut.toByteArray()
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Ignore and check if renderedPages is empty
        }

        return renderedPages
    }

    private fun extractRawXObjectStreamBytes(
        pdfBytes: ByteArray,
        ascii: String,
        imageObjId: Int
    ): ByteArray? {
        val objMarker = "$imageObjId 0 obj\n"
        val objStart = ascii.indexOf(objMarker)
        if (objStart < 0) return null

        val streamKeyword = "stream\n"
        val streamHeaderIdx = ascii.indexOf(streamKeyword, objStart)
        if (streamHeaderIdx < 0) return null

        val dataStart = streamHeaderIdx + streamKeyword.length
        val lengthMatch = Regex("""/Length\s+(\d+)""").find(ascii, objStart) ?: return null
        val streamLen = lengthMatch.groupValues[1].toIntOrNull() ?: return null
        if (dataStart + streamLen > pdfBytes.size) return null

        return pdfBytes.copyOfRange(dataStart, dataStart + streamLen)
    }

    /**
     * Generates 2 real multi-page sample PDF documents on disk so users can test
     * reordering and merging PDFs immediately.
     */
    suspend fun generateSamplePdfsForMerge(context: Context): List<SelectedPdfMergeItem> =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "sample_merge_pdfs").apply { mkdirs() }

            // Sample PDF 1: 2-page Invoice & Cover Summary
            val img1A = createBannerImage(
                File(cacheDir, "sample_doc1_p1.jpg"),
                1200,
                1600,
                Color.rgb(79, 70, 229),
                "Document A • Page 1 (Cover)"
            )
            val img1B = createBannerImage(
                File(cacheDir, "sample_doc1_p2.jpg"),
                1200,
                1600,
                Color.rgb(67, 56, 202),
                "Document A • Page 2 (Summary)"
            )
            val pdfFileA = File(cacheDir, "Project_Overview_Part1.pdf")
            pdfGenerationService.generatePdfToFile(
                context = context,
                images = listOf(ImageInspector.inspectFile(img1A), ImageInspector.inspectFile(img1B)),
                settings = PdfSettings(
                    pageSize = PageSizeOption.A4,
                    margin = PageMargin.SMALL,
                    quality = ImageQuality.HIGH
                ),
                targetFile = pdfFileA
            )

            // Sample PDF 2: 1-page Architecture Diagram
            val img2A = createBannerImage(
                File(cacheDir, "sample_doc2_p1.jpg"),
                1600,
                1200,
                Color.rgb(5, 150, 105),
                "Document B • Page 1 (Appendix)"
            )
            val pdfFileB = File(cacheDir, "Technical_Appendix_Part2.pdf")
            pdfGenerationService.generatePdfToFile(
                context = context,
                images = listOf(ImageInspector.inspectFile(img2A)),
                settings = PdfSettings(
                    pageSize = PageSizeOption.A4,
                    margin = PageMargin.SMALL,
                    quality = ImageQuality.HIGH
                ),
                targetFile = pdfFileB
            )

            listOf(
                inspectPdfFile(pdfFileA, "Project_Overview_Part1.pdf"),
                inspectPdfFile(pdfFileB, "Technical_Appendix_Part2.pdf")
            )
        }

    private fun createBannerImage(
        file: File,
        width: Int,
        height: Int,
        accentColor: Int,
        label: String
    ): File {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(248, 250, 252))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            width * 0.08f,
            height * 0.12f,
            width * 0.92f,
            height * 0.88f,
            36f,
            36f,
            cardPaint
        )

        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            width * 0.14f,
            height * 0.24f,
            width * 0.86f,
            height * 0.76f,
            24f,
            24f,
            innerPaint
        )

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = min(width, height) * 0.045f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(label, width / 2f, height / 2f, textPaint)

        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 96, out)
        }
        bmp.recycle()
        return file
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Throwable) {
            null
        }
    }

    private fun formatPdfFloat(value: Float): String {
        val clean = if (abs(value) < 0.0001f) 0f else value
        return String.format(Locale.US, "%.4f", clean)
    }

    private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var bytesWritten: Long = 0L
            private set

        override fun write(b: Int) {
            delegate.write(b)
            bytesWritten += 1
        }

        override fun write(b: ByteArray) {
            delegate.write(b)
            bytesWritten += b.size
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            delegate.write(b, off, len)
            bytesWritten += len
        }

        fun writeAscii(text: String) {
            val bytes = text.toByteArray(StandardCharsets.US_ASCII)
            write(bytes)
        }

        fun writeBytes(bytes: ByteArray) {
            write(bytes)
        }

        override fun flush() {
            delegate.flush()
        }
    }
}
