package com.example.features.file_storage

import android.content.Context
import android.net.Uri
import com.example.core.errors.AppException
import com.example.core.utils.FilenameUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class PdfStorageService(private val context: Context) {

    /**
     * Returns the app-managed directory for converted PDFs (`filesDir/converted_pdfs`).
     * Works on all Android versions with scoped storage without requiring storage permissions.
     */
    fun getConvertedPdfsDirectory(): File {
        return File(context.filesDir, "converted_pdfs").apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Returns the cache directory for temporary PDF previews (`cacheDir/preview_pdfs`).
     */
    fun getPreviewCacheDirectory(): File {
        return File(context.cacheDir, "preview_pdfs").apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Creates a unique destination [File] in the app-managed PDF directory, ensuring
     * `.pdf` extension, valid characters, and zero filename collisions.
     */
    fun prepareDestinationFile(desiredName: String): File {
        val fallback = FilenameUtils.defaultBaseName()
        val sanitized = FilenameUtils.sanitizePdfFilename(desiredName, fallback)
        return FilenameUtils.resolveUniqueFile(getConvertedPdfsDirectory(), sanitized)
    }

    /**
     * Copies a generated [sourcePdfFile] to a user-chosen Android Storage Access Framework
     * (SAF) destination [Uri] (e.g., Downloads or Documents folder).
     */
    suspend fun exportPdfToSafUri(sourcePdfFile: File, destinationUri: Uri): Long = withContext(Dispatchers.IO) {
        if (!sourcePdfFile.exists() || sourcePdfFile.length() == 0L) {
            throw AppException.StorageWriteException("Source PDF file does not exist or is empty.")
        }

        try {
            val outStream = context.contentResolver.openOutputStream(destinationUri, "wt")
                ?: context.contentResolver.openOutputStream(destinationUri)
                ?: throw AppException.StorageWriteException("Unable to open chosen destination for writing.")

            outStream.use { output ->
                FileInputStream(sourcePdfFile).use { input ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
                output.flush()
            }
            sourcePdfFile.length()
        } catch (e: AppException) {
            throw e
        } catch (t: Throwable) {
            throw AppException.StorageWriteException(
                message = "Could not export PDF to selected location: ${t.localizedMessage ?: "Write error"}",
                cause = t
            )
        }
    }

    /**
     * Safely deletes temporary preview files to keep storage clean.
     */
    fun clearPreviewCache() {
        try {
            getPreviewCacheDirectory().listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }
}
