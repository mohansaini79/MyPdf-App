package com.example.features.image_editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.example.features.image_selection.ImageInspector
import com.example.features.image_selection.SelectedImageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class AspectRatioPreset(
    val label: String,
    val ratioWidth: Float?,
    val ratioHeight: Float?
) {
    FREE("Free", null, null),
    ORIGINAL("Original", 0f, 0f),
    A4_PORTRAIT("A4", 210f, 297f),
    SQUARE("1:1", 1f, 1f),
    PORTRAIT_3_4("3:4", 3f, 4f),
    LANDSCAPE_4_3("4:3", 4f, 3f)
}

enum class DocumentFilterMode(
    val label: String,
    val description: String
) {
    ORIGINAL("Original", "Natural source colors"),
    CLEAN_WHITE("Clear Scan", "Brightens paper backgrounds & sharpens text contrast"),
    DOCUMENT_BW("B&W Document", "High-contrast crisp black & white document filter"),
    GRAYSCALE("Grayscale", "Balanced monochrome tones"),
    SEPIA("Sepia", "Warm archival paper tone")
}

/**
 * Immutable non-destructive edit state for a single image.
 * Supports Undo/Redo stacks without mutating the source file on disk.
 */
data class ImageEditConfig(
    val rotation90Steps: Int = 0, // 0, 1 (90°), 2 (180°), 3 (270°)
    val fineStraightenDegrees: Float = 0f, // -15f .. +15f
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val aspectPreset: AspectRatioPreset = AspectRatioPreset.FREE,
    val cropLeftFraction: Float = 0f,
    val cropTopFraction: Float = 0f,
    val cropRightFraction: Float = 1f,
    val cropBottomFraction: Float = 1f,
    val brightness: Float = 0f, // -0.5f .. +0.5f
    val contrast: Float = 1f, // 0.5f .. 2.0f
    val saturation: Float = 1f, // 0f .. 2.0f
    val sharpness: Float = 0f, // 0f .. 1.0f
    val denoise: Float = 0f, // 0f .. 1.0f
    val filterMode: DocumentFilterMode = DocumentFilterMode.ORIGINAL,
    val overlayText: String = ""
) {
    val hasChanges: Boolean
        get() = rotation90Steps != 0 ||
            abs(fineStraightenDegrees) > 0.05f ||
            flipHorizontal ||
            flipVertical ||
            cropLeftFraction > 0.005f ||
            cropTopFraction > 0.005f ||
            cropRightFraction < 0.995f ||
            cropBottomFraction < 0.995f ||
            abs(brightness) > 0.01f ||
            abs(contrast - 1f) > 0.01f ||
            abs(saturation - 1f) > 0.01f ||
            sharpness > 0.01f ||
            denoise > 0.01f ||
            filterMode != DocumentFilterMode.ORIGINAL ||
            overlayText.isNotBlank()
}

class ImageEditorService {

    /**
     * Applies [config] non-destructively to [sourceBitmap] and returns a new [Bitmap].
     * Used both for interactive preview and for full-resolution export.
     */
    fun applyEditsToBitmap(
        sourceBitmap: Bitmap,
        config: ImageEditConfig
    ): Bitmap {
        var current = sourceBitmap

        // 1. Apply 90-degree rotations, flips, and fine straightening
        val normalized90 = ((config.rotation90Steps % 4) + 4) % 4
        val totalRotationDeg = normalized90 * 90f + config.fineStraightenDegrees
        if (normalized90 != 0 || abs(config.fineStraightenDegrees) > 0.05f || config.flipHorizontal || config.flipVertical) {
            val srcW = current.width.toFloat()
            val srcH = current.height.toFloat()
            val rad = Math.toRadians(totalRotationDeg.toDouble())
            val cosA = abs(cos(rad)).toFloat()
            val sinA = abs(sin(rad)).toFloat()
            val dstW = max(1, (srcW * cosA + srcH * sinA).roundToInt())
            val dstH = max(1, (srcW * sinA + srcH * cosA).roundToInt())

            val rotated = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
            rotated.eraseColor(Color.WHITE)
            val canvas = Canvas(rotated)
            canvas.drawColor(Color.WHITE)

            val matrix = Matrix()
            matrix.postTranslate(-srcW / 2f, -srcH / 2f)
            val sx = if (config.flipHorizontal) -1f else 1f
            val sy = if (config.flipVertical) -1f else 1f
            if (sx != 1f || sy != 1f) {
                matrix.postScale(sx, sy)
            }
            if (abs(totalRotationDeg) > 0.01f) {
                matrix.postRotate(totalRotationDeg)
            }
            matrix.postTranslate(dstW / 2f, dstH / 2f)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            canvas.drawBitmap(current, matrix, paint)
            if (current !== sourceBitmap) current.recycle()
            current = rotated
        }

        // 2. Apply crop (either aspect ratio preset or custom fractional bounds)
        val w = current.width
        val h = current.height
        val cropRect = resolveCropRect(w, h, config)
        if (cropRect.left > 0 || cropRect.top > 0 || cropRect.right < w || cropRect.bottom < h) {
            val cropW = max(1, cropRect.width())
            val cropH = max(1, cropRect.height())
            val cropped = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(cropped)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(
                current,
                Rect(cropRect.left, cropRect.top, cropRect.right, cropRect.bottom),
                Rect(0, 0, cropW, cropH),
                paint
            )
            if (current !== sourceBitmap) current.recycle()
            current = cropped
        }

        // 3. Apply Brightness, Contrast, Saturation, Document Filter, and Optional Text Overlay
        val needsColorFilter = abs(config.brightness) > 0.01f ||
            abs(config.contrast - 1f) > 0.01f ||
            abs(config.saturation - 1f) > 0.01f ||
            config.filterMode != DocumentFilterMode.ORIGINAL ||
            config.overlayText.isNotBlank() ||
            current === sourceBitmap

        if (needsColorFilter) {
            val outW = current.width
            val outH = current.height
            val filtered = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(filtered)
            canvas.drawColor(Color.WHITE)

            val combinedMatrix = buildColorMatrix(config)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(combinedMatrix)
            }
            canvas.drawBitmap(current, 0f, 0f, paint)

            // Draw optional annotation text overlay
            if (config.overlayText.isNotBlank()) {
                val textSizePx = max(18f, min(outW, outH) * 0.042f)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(190, 15, 23, 42)
                    style = Paint.Style.FILL
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = textSizePx
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                val textWidth = textPaint.measureText(config.overlayText)
                val padH = textSizePx * 0.8f
                val padV = textSizePx * 0.45f
                val centerY = outH - textSizePx * 1.4f
                val pillRect = RectF(
                    (outW - textWidth) / 2f - padH,
                    centerY - textSizePx - padV * 0.4f,
                    (outW + textWidth) / 2f + padH,
                    centerY + padV
                )
                canvas.drawRoundRect(pillRect, textSizePx * 0.5f, textSizePx * 0.5f, bgPaint)
                canvas.drawText(config.overlayText, outW / 2f, centerY, textPaint)
            }

            if (current !== sourceBitmap) current.recycle()
            current = filtered
        }

        // 4. Apply Real Sharpness & Denoising 3x3 Spatial Filter if enabled
        if (config.sharpness > 0.01f || config.denoise > 0.01f) {
            val spatiallyProcessed = applySharpnessAndDenoise(
                src = current,
                sharpness = config.sharpness.coerceIn(0f, 1f),
                denoise = config.denoise.coerceIn(0f, 1f)
            )
            if (current !== sourceBitmap && spatiallyProcessed !== current) {
                current.recycle()
            }
            current = spatiallyProcessed
        }

        return current
    }

    private fun applySharpnessAndDenoise(
        src: Bitmap,
        sharpness: Float,
        denoise: Float
    ): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src

        val inPixels = IntArray(w * h)
        val outPixels = IntArray(w * h)
        src.getPixels(inPixels, 0, w, 0, 0, w, h)
        System.arraycopy(inPixels, 0, outPixels, 0, inPixels.size)

        val sharpAmount = sharpness * 1.4f
        val denoiseAmount = denoise * 0.65f

        for (y in 1 until h - 1) {
            val rowOffset = y * w
            for (x in 1 until w - 1) {
                val idx = rowOffset + x
                val c = inPixels[idx]
                val a = c and -0x1000000
                val cr = (c shr 16) and 0xFF
                val cg = (c shr 8) and 0xFF
                val cb = c and 0xFF

                val nTop = inPixels[idx - w]
                val nBot = inPixels[idx + w]
                val nLeft = inPixels[idx - 1]
                val nRight = inPixels[idx + 1]

                val avgR = (((nTop shr 16) and 0xFF) + ((nBot shr 16) and 0xFF) + ((nLeft shr 16) and 0xFF) + ((nRight shr 16) and 0xFF)) * 0.25f
                val avgG = (((nTop shr 8) and 0xFF) + ((nBot shr 8) and 0xFF) + ((nLeft shr 8) and 0xFF) + ((nRight shr 8) and 0xFF)) * 0.25f
                val avgB = ((nTop and 0xFF) + (nBot and 0xFF) + (nLeft and 0xFF) + (nRight and 0xFF)) * 0.25f

                // Edge-aware denoise blends small grain towards local 4-neighbor average
                val diffMag = (abs(cr - avgR) + abs(cg - avgG) + abs(cb - avgB)) / 3f
                val effectiveDenoise = if (diffMag < 36f) denoiseAmount else denoiseAmount * 0.25f

                val baseR = cr * (1f - effectiveDenoise) + avgR * effectiveDenoise
                val baseG = cg * (1f - effectiveDenoise) + avgG * effectiveDenoise
                val baseB = cb * (1f - effectiveDenoise) + avgB * effectiveDenoise

                // Unsharp mask boosts high-frequency document text edges
                val outR = (baseR + (baseR - avgR) * sharpAmount).roundToInt().coerceIn(0, 255)
                val outG = (baseG + (baseG - avgG) * sharpAmount).roundToInt().coerceIn(0, 255)
                val outB = (baseB + (baseB - avgB) * sharpAmount).roundToInt().coerceIn(0, 255)

                outPixels[idx] = a or (outR shl 16) or (outG shl 8) or outB
            }
        }

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(outPixels, 0, w, 0, 0, w, h)
        return outBitmap
    }

    /**
     * Loads the full-resolution source image for [item], applies [config], writes the result
     * to a new non-destructive file in app cache (preserving the original source file untouched),
     * and returns an updated [SelectedImageItem].
     */
    suspend fun saveEditedCopy(
        context: Context,
        item: SelectedImageItem,
        config: ImageEditConfig
    ): SelectedImageItem = withContext(Dispatchers.Default) {
        val rawBytes = ImageInspector.openStream(context, item).use { it.readBytes() }
        val decodeOpts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("Could not decode full-resolution image for editing.")

        // Bake EXIF orientation first so edits operate on the visual orientation
        if (item.rotationDegrees != 0 || item.isMirrored) {
            val srcW = decoded.width
            val srcH = decoded.height
            val dstW = if (item.rotationDegrees == 90 || item.rotationDegrees == 270) srcH else srcW
            val dstH = if (item.rotationDegrees == 90 || item.rotationDegrees == 270) srcW else srcH
            val oriented = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(oriented)
            val matrix = Matrix()
            matrix.postTranslate(-srcW / 2f, -srcH / 2f)
            if (item.isMirrored) matrix.postScale(-1f, 1f)
            if (item.rotationDegrees != 0) matrix.postRotate(item.rotationDegrees.toFloat())
            matrix.postTranslate(dstW / 2f, dstH / 2f)
            canvas.drawBitmap(decoded, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            decoded.recycle()
            decoded = oriented
        }

        val editedBitmap = applyEditsToBitmap(decoded, config)
        if (editedBitmap !== decoded) {
            decoded.recycle()
        }

        val editedDir = File(context.cacheDir, "edited_images").apply { mkdirs() }
        val baseName = item.displayName.substringBeforeLast('.').ifBlank { "Image" }
        val isPng = item.formatLabel.equals("PNG", ignoreCase = true)
        val ext = if (isPng) "png" else "jpg"
        val outFile = File(editedDir, "${baseName}_edited_${System.currentTimeMillis()}.$ext")

        FileOutputStream(outFile).use { out ->
            if (isPng) {
                editedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } else {
                editedBitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
            }
        }
        editedBitmap.recycle()

        val inspected = ImageInspector.inspectFile(outFile)
        inspected.copy(
            id = item.id, // Preserve queue slot ID when replacing in selection queue
            displayName = "${baseName}_edited.$ext"
        )
    }

    private fun resolveCropRect(width: Int, height: Int, config: ImageEditConfig): Rect {
        val left = (config.cropLeftFraction.coerceIn(0f, 0.85f) * width).roundToInt()
        val top = (config.cropTopFraction.coerceIn(0f, 0.85f) * height).roundToInt()
        val right = (config.cropRightFraction.coerceIn(left / width.toFloat() + 0.1f, 1f) * width).roundToInt()
        val bottom = (config.cropBottomFraction.coerceIn(top / height.toFloat() + 0.1f, 1f) * height).roundToInt()

        val boxW = max(1, right - left)
        val boxH = max(1, bottom - top)

        val preset = config.aspectPreset
        if (preset == AspectRatioPreset.FREE || preset == AspectRatioPreset.ORIGINAL) {
            return Rect(left, top, right, bottom)
        }

        val targetRatio = (preset.ratioWidth ?: 1f) / (preset.ratioHeight ?: 1f)
        val currentRatio = boxW.toFloat() / boxH.toFloat()

        return if (currentRatio > targetRatio) {
            val newW = max(1, (boxH * targetRatio).roundToInt())
            val offsetX = left + (boxW - newW) / 2
            Rect(offsetX, top, offsetX + newW, bottom)
        } else {
            val newH = max(1, (boxW / targetRatio).roundToInt())
            val offsetY = top + (boxH - newH) / 2
            Rect(left, offsetY, right, offsetY + newH)
        }
    }

    private fun buildColorMatrix(config: ImageEditConfig): ColorMatrix {
        val master = ColorMatrix()

        // 1. Saturation
        if (abs(config.saturation - 1f) > 0.005f) {
            val satMatrix = ColorMatrix().apply { setSaturation(config.saturation.coerceIn(0f, 2f)) }
            master.postConcat(satMatrix)
        }

        // 2. Document Filter Mode
        when (config.filterMode) {
            DocumentFilterMode.ORIGINAL -> Unit
            DocumentFilterMode.GRAYSCALE -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                master.postConcat(gray)
            }
            DocumentFilterMode.DOCUMENT_BW -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                master.postConcat(gray)
                // High-contrast threshold curve for crisp black text on white paper
                val c = 2.35f
                val t = -165f
                val bw = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                master.postConcat(bw)
            }
            DocumentFilterMode.CLEAN_WHITE -> {
                val c = 1.32f
                val b = 22f
                val clean = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, b,
                        0f, c, 0f, 0f, b,
                        0f, 0f, c, 0f, b,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                master.postConcat(clean)
            }
            DocumentFilterMode.SEPIA -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val sepia = ColorMatrix().apply { setScale(1.08f, 0.96f, 0.80f, 1f) }
                master.postConcat(gray)
                master.postConcat(sepia)
            }
        }

        // 3. Contrast & Brightness
        val contrast = config.contrast.coerceIn(0.4f, 2.2f)
        val brightnessOffset = config.brightness.coerceIn(-0.6f, 0.6f) * 255f
        val translate = (1f - contrast) * 128f + brightnessOffset
        val cbMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        master.postConcat(cbMatrix)

        return master
    }
}
