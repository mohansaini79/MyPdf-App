package com.example.features.image_selection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.example.core.errors.AppException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID

data class SelectedImageItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val localFile: File? = null,
    val displayName: String,
    val mimeType: String,
    val formatLabel: String,
    val rawWidth: Int,
    val rawHeight: Int,
    val exifOrientation: Int = ExifInterface.ORIENTATION_NORMAL,
    val rotationDegrees: Int = 0,
    val isMirrored: Boolean = false,
    val fileSizeBytes: Long
) {
    /**
     * Effective pixel width after applying EXIF orientation (90° or 270° swaps width and height).
     */
    val displayWidth: Int
        get() = if (rotationDegrees == 90 || rotationDegrees == 270) rawHeight else rawWidth

    /**
     * Effective pixel height after applying EXIF orientation.
     */
    val displayHeight: Int
        get() = if (rotationDegrees == 90 || rotationDegrees == 270) rawWidth else rawHeight

    val aspectRatio: Float
        get() = if (displayHeight > 0) displayWidth.toFloat() / displayHeight.toFloat() else 1f

    val dimensionsLabel: String
        get() = "$displayWidth × $displayHeight px"
}

object ImageInspector {

    /**
     * Inspects a content [Uri] or file [Uri] without decoding the full bitmap into memory.
     * Validates format, dimensions, file size, and EXIF rotation.
     */
    fun inspectUri(context: Context, uri: Uri): SelectedImageItem {
        if (uri.scheme == "file") {
            val path = uri.path ?: throw AppException.CorruptedImageException("Unknown File")
            return inspectFile(File(path))
        }

        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Image_${System.currentTimeMillis()}"
        var fileSize = 0L

        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        displayName = cursor.getString(nameIndex)
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        fileSize = cursor.getLong(sizeIndex)
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore metadata query failure; stream inspection follows
        }

        // Validate magic header signature first
        val headerBytes = openStream(context, uri).use { stream ->
            val buf = ByteArray(12)
            val count = stream.read(buf)
            if (count <= 0) ByteArray(0) else buf.copyOf(count)
        }
        if (!hasValidImageSignature(headerBytes)) {
            throw AppException.CorruptedImageException(
                imageName = displayName,
                details = "Invalid image header signature. The file is corrupted or not a supported image (JPEG, PNG, WebP)."
            )
        }

        // Read header bounds
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(context, uri).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw AppException.CorruptedImageException(
                imageName = displayName,
                details = "Could not decode image dimensions. The file may be corrupted or not a valid image."
            )
        }

        val detectedMime = options.outMimeType
            ?: context.contentResolver.getType(uri)
            ?: inferMimeFromHeaderOrName(headerBytes, displayName)

        val formatLabel = formatLabelForMime(detectedMime, displayName)

        // Read EXIF orientation
        val exifOrientation = try {
            openStream(context, uri).use { stream ->
                val exif = ExifInterface(stream)
                exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }

        if (fileSize <= 0L) {
            fileSize = try {
                openStream(context, uri).use { stream ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    var read: Int
                    while (stream.read(buffer).also { read = it } != -1) {
                        total += read
                    }
                    total
                }
            } catch (_: Exception) {
                0L
            }
        }

        val (rotation, mirrored) = parseExifOrientation(exifOrientation)

        return SelectedImageItem(
            uri = uri,
            localFile = null,
            displayName = displayName,
            mimeType = detectedMime,
            formatLabel = formatLabel,
            rawWidth = options.outWidth,
            rawHeight = options.outHeight,
            exifOrientation = exifOrientation,
            rotationDegrees = rotation,
            isMirrored = mirrored,
            fileSizeBytes = fileSize
        )
    }

    /**
     * Inspects a direct [File] on disk.
     */
    fun inspectFile(file: File): SelectedImageItem {
        if (!file.exists() || !file.isFile || file.length() < 8L) {
            throw AppException.CorruptedImageException(
                imageName = file.name,
                details = "File does not exist or is empty."
            )
        }

        val headerBytes = FileInputStream(file).use { stream ->
            val buf = ByteArray(12)
            val count = stream.read(buf)
            if (count <= 0) ByteArray(0) else buf.copyOf(count)
        }
        if (!hasValidImageSignature(headerBytes)) {
            throw AppException.CorruptedImageException(
                imageName = file.name,
                details = "Invalid image header signature. File is corrupted or unsupported."
            )
        }

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        FileInputStream(file).use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw AppException.CorruptedImageException(
                imageName = file.name,
                details = "Unable to decode image headers. File is corrupted or unsupported."
            )
        }

        val mimeType = options.outMimeType ?: inferMimeFromHeaderOrName(headerBytes, file.name)
        val formatLabel = formatLabelForMime(mimeType, file.name)

        val exifOrientation = try {
            val exif = ExifInterface(file.absolutePath)
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val (rotation, mirrored) = parseExifOrientation(exifOrientation)

        return SelectedImageItem(
            uri = Uri.fromFile(file),
            localFile = file,
            displayName = file.name,
            mimeType = mimeType,
            formatLabel = formatLabel,
            rawWidth = options.outWidth,
            rawHeight = options.outHeight,
            exifOrientation = exifOrientation,
            rotationDegrees = rotation,
            isMirrored = mirrored,
            fileSizeBytes = file.length()
        )
    }

    fun openStream(context: Context, item: SelectedImageItem): InputStream {
        item.localFile?.let { file ->
            if (file.exists()) return FileInputStream(file)
        }
        return openStream(context, item.uri)
    }

    fun openStream(context: Context, uri: Uri): InputStream {
        if (uri.scheme == "file") {
            val path = uri.path ?: throw AppException.CorruptedImageException("File URI")
            return FileInputStream(File(path))
        }
        return context.contentResolver.openInputStream(uri)
            ?: throw AppException.CorruptedImageException(
                imageName = uri.lastPathSegment ?: "Selected Image",
                details = "Permission denied or source image was moved/deleted."
            )
    }

    fun parseExifOrientation(exifOrientation: Int): Pair<Int, Boolean> {
        return when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> Pair(90, false)
            ExifInterface.ORIENTATION_ROTATE_180 -> Pair(180, false)
            ExifInterface.ORIENTATION_ROTATE_270 -> Pair(270, false)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Pair(0, true)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> Pair(180, true)
            ExifInterface.ORIENTATION_TRANSPOSE -> Pair(90, true)
            ExifInterface.ORIENTATION_TRANSVERSE -> Pair(270, true)
            else -> Pair(0, false)
        }
    }

    fun hasValidImageSignature(header: ByteArray): Boolean {
        if (header.size < 4) return false
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF

        // JPEG: FF D8 FF
        if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return true
        // PNG: 89 50 4E 47
        if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return true
        // WEBP: RIFF....WEBP
        if (header.size >= 12 &&
            b0 == 'R'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == 'F'.code &&
            (header[8].toInt() and 0xFF) == 'W'.code &&
            (header[9].toInt() and 0xFF) == 'E'.code &&
            (header[10].toInt() and 0xFF) == 'B'.code &&
            (header[11].toInt() and 0xFF) == 'P'.code
        ) return true
        // GIF: GIF8
        if (b0 == 'G'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == '8'.code) return true
        // BMP: BM
        if (b0 == 'B'.code && b1 == 'M'.code) return true
        return false
    }

    private fun inferMimeFromHeaderOrName(header: ByteArray, name: String): String {
        if (header.size >= 4) {
            val b0 = header[0].toInt() and 0xFF
            val b1 = header[1].toInt() and 0xFF
            if (b0 == 0x89 && b1 == 0x50) return "image/png"
            if (b0 == 0xFF && b1 == 0xD8) return "image/jpeg"
            if (b0 == 'R'.code && b1 == 'I'.code) return "image/webp"
        }
        val lower = name.lowercase(Locale.ROOT)
        return when {
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            else -> "image/jpeg"
        }
    }

    private fun formatLabelForMime(mimeType: String, name: String): String {
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        val lowerName = name.lowercase(Locale.ROOT)
        return when {
            lowerMime.contains("png") || lowerName.endsWith(".png") -> "PNG"
            lowerMime.contains("webp") || lowerName.endsWith(".webp") -> "WEBP"
            lowerMime.contains("jpeg") || lowerMime.contains("jpg") || lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") -> "JPEG"
            else -> lowerMime.substringAfterLast('/').uppercase(Locale.ROOT).take(6).ifBlank { "IMG" }
        }
    }
}

/**
 * Generates high-resolution, real local image files (PNG & JPEG with sharp typography,
 * calibration grids, and EXIF tags) so users can test full-resolution PDF conversion
 * immediately even on an emulator without personal gallery photos.
 */
object SampleImageGenerator {

    fun generateHighResSampleImages(context: Context): List<SelectedImageItem> {
        val sampleDir = File(context.filesDir, "sample_images").apply { mkdirs() }

        val file1 = File(sampleDir, "01_Architecture_Specification_Sheet.png")
        createHighResDocumentScanPng(file1, width = 1240, height = 1754)

        val file2 = File(sampleDir, "02_Alpine_Landscape_Panorama.jpg")
        createHighResLandscapeJpeg(file2, width = 1600, height = 1066)

        val file3 = File(sampleDir, "03_Financial_Summary_Chart.png")
        createHighResChartPng(file3, width = 1200, height = 1600)

        return listOf(
            ImageInspector.inspectFile(file1),
            ImageInspector.inspectFile(file2),
            ImageInspector.inspectFile(file3)
        )
    }

    private fun createHighResDocumentScanPng(targetFile: File, width: Int, height: Int) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header banner
        paint.color = Color.parseColor("#4F46E5")
        canvas.drawRoundRect(RectF(70f, 70f, width - 70f, 250f), 24f, 24f, paint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 46f
        canvas.drawText("ARCHITECTURAL SPECIFICATION SHEET", 110f, 150f, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 26f
        canvas.drawText("Resolution Verification Target • 1240 × 1754 px Lossless PNG", 110f, 205f, paint)

        // Fine calibration lines and sharp typography block
        paint.color = Color.parseColor("#0F172A")
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 34f
        canvas.drawText("1. Sharpness & Micro-Text Readability Test", 80f, 340f, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.color = Color.parseColor("#334155")
        paint.textSize = 24f
        val lines = listOf(
            "This high-resolution PNG source verifies that fine text, vector borders, and",
            "1-pixel rules remain crisp and readable inside the generated PDF document.",
            "Original Quality preserves every source pixel without JPEG artifacts."
        )
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, 80f, 395f + idx * 38f, paint)
        }

        // Technical blueprint grid box
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.parseColor("#4F46E5")
        val gridRect = RectF(80f, 540f, width - 80f, 1180f)
        canvas.drawRoundRect(gridRect, 16f, 16f, paint)

        paint.strokeWidth = 1f
        paint.color = Color.parseColor("#CBD5E1")
        var gx = 140f
        while (gx < width - 80f) {
            canvas.drawLine(gx, 540f, gx, 1180f, paint)
            gx += 60f
        }
        var gy = 600f
        while (gy < 1180f) {
            canvas.drawLine(80f, gy, width - 80f, gy, paint)
            gy += 60f
        }

        // Geometric elevation drawing inside blueprint
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = Color.parseColor("#1E1B4B")
        canvas.drawRect(220f, 680f, width - 220f, 1080f, paint)
        canvas.drawLine(220f, 680f, width / 2f, 570f, paint)
        canvas.drawLine(width / 2f, 570f, width - 220f, 680f, paint)

        // Footer metadata table
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(RectF(80f, 1250f, width - 80f, height - 90f), 18f, 18f, paint)

        paint.color = Color.parseColor("#0F172A")
        paint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        paint.textSize = 26f
        canvas.drawText("DOC-ID: MYPDF-SPEC-001   |   FORMAT: PNG-24   |   DPI TARGET: 300", 115f, 1330f, paint)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 22f
        canvas.drawText("Fine print check: 0123456789 ABCDEFGHIJKLMNOPQRSTUVWXYZ abcdefghijklmnopqrstuvwxyz", 115f, 1410f, paint)

        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }

    private fun createHighResLandscapeJpeg(targetFile: File, width: Int, height: Int) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Sky gradient
        paint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.parseColor("#1E1B4B"),
                Color.parseColor("#4F46E5"),
                Color.parseColor("#E0E7FF")
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        // Sun disc
        paint.color = Color.parseColor("#FEF08A")
        canvas.drawCircle(width * 0.72f, height * 0.28f, 95f, paint)

        // Layered mountain ridges
        val ridge1 = android.graphics.Path().apply {
            moveTo(0f, height.toFloat())
            lineTo(0f, height * 0.62f)
            lineTo(width * 0.28f, height * 0.34f)
            lineTo(width * 0.55f, height * 0.58f)
            lineTo(width * 0.82f, height * 0.29f)
            lineTo(width.toFloat(), height * 0.52f)
            lineTo(width.toFloat(), height.toFloat())
            close()
        }
        paint.color = Color.parseColor("#312E81")
        canvas.drawPath(ridge1, paint)

        val ridge2 = android.graphics.Path().apply {
            moveTo(0f, height.toFloat())
            lineTo(0f, height * 0.75f)
            lineTo(width * 0.38f, height * 0.48f)
            lineTo(width * 0.68f, height * 0.69f)
            lineTo(width * 0.92f, height * 0.50f)
            lineTo(width.toFloat(), height * 0.64f)
            lineTo(width.toFloat(), height.toFloat())
            close()
        }
        paint.color = Color.parseColor("#1E293B")
        canvas.drawPath(ridge2, paint)

        // Caption badge
        paint.color = Color.argb(215, 255, 255, 255)
        canvas.drawRoundRect(RectF(60f, height - 170f, 820f, height - 55f), 20f, 20f, paint)
        paint.color = Color.parseColor("#0F172A")
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 32f
        canvas.drawText("02 • Alpine Panorama (1600 × 1066 Landscape JPEG)", 90f, height - 115f, paint)
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 22f
        canvas.drawText("Direct /DCTDecode stream preservation in Original Quality mode", 90f, height - 78f, paint)

        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
        }
        bitmap.recycle()
    }

    private fun createHighResChartPng(targetFile: File, width: Int, height: Int) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#F8FAFC"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.WHITE
        canvas.drawRoundRect(RectF(60f, 60f, width - 60f, height - 60f), 28f, 28f, paint)

        paint.color = Color.parseColor("#0F172A")
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 42f
        canvas.drawText("Q4 Executive Metrics & Resolution Report", 110f, 160f, paint)

        paint.color = Color.parseColor("#64748B")
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 26f
        canvas.drawText("Page 3 Sample • Portrait 1200 × 1600 px Lossless PNG", 110f, 210f, paint)

        // Bar chart
        val barColors = listOf("#4F46E5", "#6366F1", "#7C3AED", "#059669", "#2563EB")
        val barValues = listOf(0.68f, 0.82f, 0.94f, 0.76f, 0.98f)
        val barLabels = listOf("Q1", "Q2", "Q3", "Q4", "Proj")

        val chartBottom = 1150f
        val chartTop = 360f
        val chartHeight = chartBottom - chartTop

        barValues.forEachIndexed { i, fraction ->
            val left = 150f + i * 185f
            val right = left + 115f
            val top = chartBottom - chartHeight * fraction
            paint.color = Color.parseColor(barColors[i])
            canvas.drawRoundRect(RectF(left, top, right, chartBottom), 16f, 16f, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.textSize = 26f
            canvas.drawText("${(fraction * 100).toInt()}%", left + 22f, top - 20f, paint)
            canvas.drawText(barLabels[i], left + 32f, chartBottom + 48f, paint)
        }

        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }
}
