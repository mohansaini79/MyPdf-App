package com.example.features.file_storage

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

sealed class PdfActionOutcome {
    data object Success : PdfActionOutcome()
    data class Error(val userMessage: String) : PdfActionOutcome()
}

class PdfShareService(private val context: Context) {

    fun getFileProviderUri(file: File): Uri {
        val authority = "${context.packageName}.fileprovider"
        return FileProvider.getUriForFile(context, authority, file)
    }

    /**
     * Opens [pdfFile] in an external PDF viewer app using `FileProvider` and `ACTION_VIEW`.
     * Gracefully handles missing PDF viewer apps without crashing.
     */
    fun openPdfExternal(pdfFile: File): PdfActionOutcome {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return PdfActionOutcome.Error("The PDF file could not be found on disk.")
        }

        return try {
            val uri = getFileProviderUri(pdfFile)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            PdfActionOutcome.Success
        } catch (_: ActivityNotFoundException) {
            PdfActionOutcome.Error(
                "No external PDF viewer app is installed on this device. You can view the full PDF inside MyPDF's built-in Preview or share/save it."
            )
        } catch (t: Throwable) {
            PdfActionOutcome.Error(
                "Unable to open PDF externally: ${t.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    /**
     * Launches the Android system Share Sheet (`Intent.ACTION_SEND`) for [pdfFile].
     */
    fun sharePdf(pdfFile: File): PdfActionOutcome {
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            return PdfActionOutcome.Error("The PDF file could not be found to share.")
        }

        return try {
            val uri = getFileProviderUri(pdfFile)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, pdfFile.name)
                putExtra(Intent.EXTRA_TEXT, "Created with MyPDF — Image to PDF Converter (${pdfFile.name})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share ${pdfFile.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            PdfActionOutcome.Success
        } catch (t: Throwable) {
            PdfActionOutcome.Error(
                "Unable to launch share sheet: ${t.localizedMessage ?: "Unknown error"}"
            )
        }
    }
}
