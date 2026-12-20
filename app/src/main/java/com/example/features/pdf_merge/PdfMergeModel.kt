package com.example.features.pdf_merge

import android.graphics.Bitmap
import java.io.File
import java.util.UUID

/**
 * Represents a single PDF document selected by the user to be merged into a combined PDF.
 */
data class SelectedPdfMergeItem(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val localFile: File,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val firstPageWidthPt: Float = 595.28f,
    val firstPageHeightPt: Float = 841.89f,
    val thumbnailBitmap: Bitmap? = null
)
