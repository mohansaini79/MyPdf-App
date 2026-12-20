package com.example.features.pdf_settings

import kotlin.math.max
import kotlin.math.min

/**
 * Standard PDF page sizes in points (1 point = 1/72 inch).
 */
enum class PageSizeOption(
    val title: String,
    val subtitle: String,
    val widthPoints: Float,
    val heightPoints: Float
) {
    A4(
        title = "A4",
        subtitle = "210 × 297 mm (Standard Document)",
        widthPoints = 595.28f,
        heightPoints = 841.89f
    ),
    A3(
        title = "A3",
        subtitle = "297 × 420 mm (Large Poster / Spread)",
        widthPoints = 841.89f,
        heightPoints = 1190.55f
    ),
    LETTER(
        title = "Letter",
        subtitle = "8.5 × 11 in (US Letter)",
        widthPoints = 612.0f,
        heightPoints = 792.0f
    ),
    ORIGINAL(
        title = "Original Image Proportions",
        subtitle = "Page matches exact image aspect ratio at 300 DPI",
        widthPoints = 0f,
        heightPoints = 0f
    )
}

enum class PageOrientation(
    val title: String,
    val subtitle: String
) {
    AUTO(
        title = "Auto",
        subtitle = "Matches each image's portrait or landscape shape"
    ),
    PORTRAIT(
        title = "Portrait",
        subtitle = "Vertical pages for all images"
    ),
    LANDSCAPE(
        title = "Landscape",
        subtitle = "Horizontal pages for all images"
    )
}

enum class ImagePlacement(
    val title: String,
    val subtitle: String,
    val cropsWarning: String? = null
) {
    FIT_TO_PAGE(
        title = "Fit to Page",
        subtitle = "Scales image proportionally to fit completely inside the page"
    ),
    FILL_PAGE(
        title = "Fill Page",
        subtitle = "Covers the entire printable area proportionally",
        cropsWarning = "Parts of an image may be cropped along the edges if its proportions do not match the selected PDF page."
    ),
    ORIGINAL_WITH_MARGINS(
        title = "Original Proportions with Margins",
        subtitle = "Preserves 300 DPI print size centered within page margins without upscaling"
    )
}

enum class PageMargin(
    val title: String,
    val subtitle: String,
    val marginPoints: Float
) {
    NONE(
        title = "None",
        subtitle = "0 mm (Full bleed edge-to-edge)",
        marginPoints = 0f
    ),
    SMALL(
        title = "Small",
        subtitle = "6.35 mm (0.25 in / 18 pt)",
        marginPoints = 18f
    ),
    STANDARD(
        title = "Standard",
        subtitle = "12.7 mm (0.5 in / 36 pt)",
        marginPoints = 36f
    )
}

enum class ImageQuality(
    val title: String,
    val badge: String,
    val description: String,
    val jpegQuality: Int,
    val maxDimensionCap: Int?
) {
    ORIGINAL(
        title = "Original Quality",
        badge = "Default • 100% Lossless Pixel Preservation",
        description = "Preserves 100% of source pixels with zero downsampling or recompression loss. Baseline JPEGs are embedded via direct byte passthrough; PNG/WebP and EXIF-rotated images use lossless 24-bit RGB Flate streams.",
        jpegQuality = 100,
        maxDimensionCap = null
    ),
    HIGH(
        title = "High Quality",
        badge = "Full Resolution • 98% Ultra-Clean DCT",
        description = "Maintains 100% original pixel dimensions while encoding page images with ultra-clean 98% DCT streams for crisp text and universal viewer compatibility.",
        jpegQuality = 98,
        maxDimensionCap = null
    ),
    BALANCED(
        title = "Balanced",
        badge = "Compact File Size • Opt-In Only",
        description = "Reduces PDF file size by capping ultra-large images at 2048 px on the longest side (preserving aspect ratio) and applying clean 86% JPEG compression.",
        jpegQuality = 86,
        maxDimensionCap = 2048
    )
}

data class PdfSettings(
    val customFilename: String = "",
    val pageSize: PageSizeOption = PageSizeOption.A4,
    val orientation: PageOrientation = PageOrientation.AUTO,
    val placement: ImagePlacement = ImagePlacement.FIT_TO_PAGE,
    val margin: PageMargin = PageMargin.NONE,
    val quality: ImageQuality = ImageQuality.ORIGINAL
) {
    /**
     * Resolves the page width and height in PDF points (1/72 inch) for an image
     * with post-EXIF dimensions [imageWidthPx] x [imageHeightPx].
     */
    fun resolvePageDimensionsPoints(imageWidthPx: Int, imageHeightPx: Int): Pair<Float, Float> {
        val safeW = max(1, imageWidthPx).toFloat()
        val safeH = max(1, imageHeightPx).toFloat()

        if (pageSize == PageSizeOption.ORIGINAL) {
            // 300 DPI mapping: 1 inch = 300 px = 72 points -> 1 px = 72 / 300 = 0.24 points
            val baseImgPointsW = max(72f, safeW * (72f / 300f))
            val baseImgPointsH = max(72f, safeH * (72f / 300f))
            val totalW = baseImgPointsW + margin.marginPoints * 2f
            val totalH = baseImgPointsH + margin.marginPoints * 2f

            return when (orientation) {
                PageOrientation.AUTO -> Pair(totalW, totalH)
                PageOrientation.PORTRAIT -> if (totalW > totalH) Pair(totalH, totalW) else Pair(totalW, totalH)
                PageOrientation.LANDSCAPE -> if (totalW < totalH) Pair(totalH, totalW) else Pair(totalW, totalH)
            }
        }

        val minSide = min(pageSize.widthPoints, pageSize.heightPoints)
        val maxSide = max(pageSize.widthPoints, pageSize.heightPoints)

        return when (orientation) {
            PageOrientation.PORTRAIT -> Pair(minSide, maxSide)
            PageOrientation.LANDSCAPE -> Pair(maxSide, minSide)
            PageOrientation.AUTO -> {
                if (safeW > safeH) {
                    Pair(maxSide, minSide)
                } else {
                    Pair(minSide, maxSide)
                }
            }
        }
    }
}
