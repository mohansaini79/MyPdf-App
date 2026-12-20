package com.example.features.pdf_compression

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.core.errors.AppException
import com.example.features.conversion.PagePlacementSpec
import com.example.features.conversion.PdfGenerationService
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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CompressionPreset(
    val title: String,
    val subtitle: String,
    val maxDimensionPx: Int,
    val jpegQuality: Int
) {
    BEST_QUALITY(
        title = "Best Quality",
        subtitle = "High sharpness (2400 px • 90% DCT)",
        maxDimensionPx = 2400,
        jpegQuality = 90
    ),
    RECOMMENDED(
        title = "Recommended",
        subtitle = "Balanced clarity & file size (1600 px • 78% DCT)",
        maxDimensionPx = 1600,
        jpegQuality = 78
    ),
    SMALLER_FILE(
        title = "Smaller File",
        subtitle = "Compact email-ready size (1200 px • 64% DCT)",
        maxDimensionPx = 1200,
        jpegQuality = 64
    ),
    SMALLEST_PRACTICAL(
        title = "Smallest Practical File",
        subtitle = "Maximum compression while keeping text legible (900 px • 50% DCT)",
        maxDimensionPx = 900,
        jpegQuality = 50
    ),
    CUSTOM_TARGET(
        title = "Target KB/MB Mode",
        subtitle = "Multi-pass optimization toward your target file size",
        maxDimensionPx = 1600,
        jpegQuality = 75
    )
}

enum class TargetSizePreset(
    val label: String,
    val targetKb: Int
) {
    KB_100("100 KB", 100),
    KB_250("250 KB", 250),
    KB_500("500 KB", 500),
    MB_1("1 MB", 1024),
    MB_2("2 MB", 2048),
    MB_5("5 MB", 5120)
}

data class PdfCompressionResult(
    val outputFile: File,
    val originalSizeBytes: Long,
    val compressedSizeBytes: Long,
    val savedBytes: Long,
    val reductionPercent: Float,
    val requestedTargetBytes: Long?,
    val targetReached: Boolean,
    val passesExecuted: Int,
    val pageCount: Int,
    val pageSpecs: List<PagePlacementSpec>
)

class PdfCompressionService(
    private val pdfGenerationService: PdfGenerationService = PdfGenerationService()
) {

    /**
     * Compresses [sourcePdfFile] into [targetFile] using [preset] and optional [targetSizeKb].
     * In Target KB/MB mode, executes iterative passes with progressively smaller resolution/quality
     * steps while preserving legibility (minimum 640px / 38% JPEG floor), measuring actual bytes
     * after each pass.
     */
    suspend fun compressPdfFile(
        context: Context,
        sourcePdfFile: File,
        targetFile: File,
        preset: CompressionPreset,
        targetSizeKb: Int? = null
    ): PdfCompressionResult = withContext(Dispatchers.Default) {
        if (!sourcePdfFile.exists() || sourcePdfFile.length() < 32L) {
            throw AppException.StorageWriteException("Source PDF file is missing or invalid.")
        }

        val originalSize = sourcePdfFile.length()
        val parsed = pdfGenerationService.parseGeneratedPdfMetadata(sourcePdfFile.readBytes())
        val pageCount = max(1, parsed.pageCount)

        // Extract source page bitmaps once at clean resolution
        val sourcePageBitmaps = mutableListOf<Pair<Bitmap, Pair<Float, Float>>>()
        try {
            for (pageIdx in 0 until pageCount) {
                currentCoroutineContext().ensureActive()
                val spec = parsed.pageSpecs.getOrNull(pageIdx)
                val pageW = spec?.pageWidthPt ?: 595.28f
                val pageH = spec?.pageHeightPt ?: 841.89f
                val renderW = min(2400, max(800, spec?.embeddedWidthPx ?: 1600))
                val bmp = pdfGenerationService.renderPdfPageToBitmap(sourcePdfFile, pageIdx, renderWidthPx = renderW)
                sourcePageBitmaps.add(Pair(bmp, Pair(pageW, pageH)))
            }

            val requestedTargetBytes = targetSizeKb?.takeIf { it > 0 }?.let { it * 1024L }

            val candidatePasses = if (requestedTargetBytes != null) {
                listOf(
                    Pair(2000, 86),
                    Pair(1600, 76),
                    Pair(1280, 66),
                    Pair(1024, 56),
                    Pair(840, 46),
                    Pair(680, 38)
                )
            } else {
                listOf(Pair(preset.maxDimensionPx, preset.jpegQuality))
            }

            var bestBytes: ByteArray? = null
            var bestSpecs: List<PagePlacementSpec> = emptyList()
            var passesCount = 0

            for ((maxDim, quality) in candidatePasses) {
                currentCoroutineContext().ensureActive()
                passesCount++
                val (passBytes, passSpecs) = buildCompressedPdfBytes(
                    pages = sourcePageBitmaps,
                    maxDimensionPx = maxDim,
                    jpegQuality = quality
                )
                bestBytes = passBytes
                bestSpecs = passSpecs

                if (requestedTargetBytes == null || passBytes.size.toLong() <= requestedTargetBytes) {
                    break
                }
            }

            val finalBytes = bestBytes
                ?: throw AppException.StorageWriteException("Compression produced no output.")

            FileOutputStream(targetFile).use { out ->
                out.write(finalBytes)
                out.flush()
            }

            val compressedSize = targetFile.length()
            val saved = max(0L, originalSize - compressedSize)
            val pct = if (originalSize > 0L) {
                ((originalSize - compressedSize).toFloat() / originalSize.toFloat() * 100f).coerceAtLeast(0f)
            } else 0f

            val reached = requestedTargetBytes == null || compressedSize <= requestedTargetBytes

            PdfCompressionResult(
                outputFile = targetFile,
                originalSizeBytes = originalSize,
                compressedSizeBytes = compressedSize,
                savedBytes = saved,
                reductionPercent = pct,
                requestedTargetBytes = requestedTargetBytes,
                targetReached = reached,
                passesExecuted = passesCount,
                pageCount = pageCount,
                pageSpecs = bestSpecs
            )
        } finally {
            sourcePageBitmaps.forEach { (bmp, _) ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private fun buildCompressedPdfBytes(
        pages: List<Pair<Bitmap, Pair<Float, Float>>>,
        maxDimensionPx: Int,
        jpegQuality: Int
    ): Pair<ByteArray, List<PagePlacementSpec>> {
        val out = ByteArrayOutputStream(32 * 1024)
        val countingOut = CountingOutputStream(out)
        val objectOffsets = mutableMapOf<Int, Long>()
        val totalPages = pages.size
        val totalObjects = 2 + totalPages * 3
        val specs = mutableListOf<PagePlacementSpec>()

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

        objectOffsets[1] = countingOut.bytesWritten
        countingOut.writeAscii(
            "1 0 obj\n" +
                "<< /Type /Catalog /Pages 2 0 R /ViewerPreferences << /PrintScaling /None >> >>\n" +
                "endobj\n"
        )

        val pageRefs = StringBuilder()
        for ((index, pair) in pages.withIndex()) {
            val (srcBmp, dims) = pair
            val (pageW, pageH) = dims

            val pageObjId = 3 + index * 3
            val contentObjId = 4 + index * 3
            val imageObjId = 5 + index * 3
            if (pageRefs.isNotEmpty()) pageRefs.append(' ')
            pageRefs.append("$pageObjId 0 R")

            val longest = max(srcBmp.width, srcBmp.height)
            val workingBmp = if (longest > maxDimensionPx) {
                val scale = maxDimensionPx.toFloat() / longest.toFloat()
                val tw = max(1, (srcBmp.width * scale).roundToInt())
                val th = max(1, (srcBmp.height * scale).roundToInt())
                Bitmap.createScaledBitmap(srcBmp, tw, th, true)
            } else {
                srcBmp
            }

            val jpegStream = ByteArrayOutputStream(16 * 1024)
            workingBmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(30, 98), jpegStream)
            val encodedBytes = jpegStream.toByteArray()
            val embW = workingBmp.width
            val embH = workingBmp.height
            if (workingBmp !== srcBmp && !workingBmp.isRecycled) {
                workingBmp.recycle()
            }

            val printWInches = max(0.01f, pageW / 72f)
            val effDpi = (embW / printWInches).roundToInt()

            val spec = PagePlacementSpec(
                pageIndex = index,
                sourceImageName = "Compressed_Page_${index + 1}",
                embeddedWidthPx = embW,
                embeddedHeightPx = embH,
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
                effectiveDpi = effDpi,
                directBytePassthrough = false
            )
            specs.add(spec)

            val mediaW = formatPdfFloat(pageW)
            val mediaH = formatPdfFloat(pageH)

            objectOffsets[pageObjId] = countingOut.bytesWritten
            countingOut.writeAscii(
                "$pageObjId 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $mediaW $mediaH] " +
                    "/Resources << /ProcSet [/PDF /ImageC] /XObject << /Im0 $imageObjId 0 R >> >> " +
                    "/Contents $contentObjId 0 R >>\n" +
                    "endobj\n"
            )

            val contentBuilder = StringBuilder()
            contentBuilder.append(
                "%MyPDF-Page-Meta: index=$index|widthPx=$embW|heightPx=$embH|" +
                    "pageW=$mediaW|pageH=$mediaH|margin=0.0000|" +
                    "drawX=0.0000|drawY=0.0000|drawW=$mediaW|drawH=$mediaH|" +
                    "clipX=0.0000|clipY=0.0000|clipW=$mediaW|clipH=$mediaH|" +
                    "filter=DCTDecode|colorSpace=DeviceRGB|dpi=$effDpi|passthrough=false\n"
            )
            contentBuilder.append("q\n1 1 1 rg\n0 0 $mediaW $mediaH re f\nQ\n")
            contentBuilder.append("q\n$mediaW 0 0 $mediaH 0 0 cm\n/Im0 Do\nQ\n")

            val contentBytes = contentBuilder.toString().toByteArray(StandardCharsets.US_ASCII)
            objectOffsets[contentObjId] = countingOut.bytesWritten
            countingOut.writeAscii("$contentObjId 0 obj\n<< /Length ${contentBytes.size} >>\nstream\n")
            countingOut.writeBytes(contentBytes)
            countingOut.writeAscii("\nendstream\nendobj\n")

            objectOffsets[imageObjId] = countingOut.bytesWritten
            countingOut.writeAscii(
                "$imageObjId 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image " +
                    "/Width $embW /Height $embH " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Interpolate true " +
                    "/Filter /DCTDecode /Length ${encodedBytes.size} >>\n" +
                    "stream\n"
            )
            countingOut.writeBytes(encodedBytes)
            countingOut.writeAscii("\nendstream\nendobj\n")
        }

        objectOffsets[2] = countingOut.bytesWritten
        countingOut.writeAscii(
            "2 0 obj\n<< /Type /Pages /Kids [$pageRefs] /Count $totalPages >>\nendobj\n"
        )

        val xrefOffset = countingOut.bytesWritten
        countingOut.writeAscii("xref\n0 ${totalObjects + 1}\n")
        countingOut.writeAscii("0000000000 65535 f \n")
        for (objId in 1..totalObjects) {
            val offset = objectOffsets[objId] ?: 0L
            countingOut.writeAscii(String.format(Locale.US, "%010d 00000 n \n", offset))
        }

        countingOut.writeAscii(
            "trailer\n<< /Size ${totalObjects + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n"
        )
        countingOut.flush()

        return Pair(out.toByteArray(), specs)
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
