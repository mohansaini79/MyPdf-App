package com.example.core.utils

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FilenameUtils {

    private val INVALID_FILENAME_CHARS = Regex("""[\\/:*?"<>|\u0000-\u001F]""")
    private val MULTIPLE_UNDERSCORES = Regex("""_+""")

    /**
     * Sanitizes a user-provided filename, removing illegal filesystem characters
     * and ensuring a single `.pdf` extension at the end.
     */
    fun sanitizePdfFilename(rawName: String, fallbackBase: String = defaultBaseName()): String {
        val trimmed = rawName.trim()
        val withoutExtension = if (trimmed.lowercase(Locale.ROOT).endsWith(".pdf")) {
            trimmed.dropLast(4).trim()
        } else {
            trimmed
        }

        val cleaned = withoutExtension
            .replace(INVALID_FILENAME_CHARS, "_")
            .replace(MULTIPLE_UNDERSCORES, "_")
            .trim('.', ' ', '_')
            .take(80)

        val base = cleaned.ifBlank { fallbackBase }
        return "$base.pdf"
    }

    /**
     * Generates a default base name without extension, e.g. "MyPDF_20261027_084015".
     */
    fun defaultBaseName(timestampMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return "MyPDF_${formatter.format(Date(timestampMillis))}"
    }

    /**
     * Resolves filename collisions inside a directory by appending `(1)`, `(2)`, etc.
     * Never overwrites an existing file unless explicitly requested.
     */
    fun resolveUniqueFile(directory: File, desiredFilename: String): File {
        if (!directory.exists()) {
            directory.mkdirs()
        }
        val sanitized = sanitizePdfFilename(desiredFilename)
        val initialCandidate = File(directory, sanitized)
        if (!initialCandidate.exists()) {
            return initialCandidate
        }

        val baseName = sanitized.removeSuffix(".pdf").removeSuffix(".PDF")
        var counter = 1
        while (counter < 10_000) {
            val candidate = File(directory, "$baseName ($counter).pdf")
            if (!candidate.exists()) {
                return candidate
            }
            counter++
        }
        return File(directory, "${baseName}_${System.currentTimeMillis()}.pdf")
    }

    /**
     * Formats byte size into human-readable string (KB / MB).
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.1f KB", kb)
        }
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    /**
     * Formats timestamp into a concise, readable date-time string.
     */
    fun formatTimestamp(timestampMillis: Long): String {
        val formatter = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US)
        return formatter.format(Date(timestampMillis))
    }
}
