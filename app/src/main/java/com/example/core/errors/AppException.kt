package com.example.core.errors

sealed class AppException(
    override val message: String,
    override val cause: Throwable? = null,
    val failedImageId: String? = null,
    val failedImageName: String? = null
) : Exception(message, cause) {

    class EmptySelectionException(
        message: String = "Please select at least one image before creating a PDF."
    ) : AppException(message)

    class CorruptedImageException(
        imageName: String,
        imageId: String? = null,
        details: String = "The image file appears to be corrupted or unreadable.",
        cause: Throwable? = null
    ) : AppException(
        message = "Unable to process \"$imageName\": $details",
        cause = cause,
        failedImageId = imageId,
        failedImageName = imageName
    )

    class UnsupportedFormatException(
        imageName: String,
        imageId: String? = null,
        mimeType: String? = null
    ) : AppException(
        message = "Unsupported image format for \"$imageName\"${if (mimeType != null) " ($mimeType)" else ""}. Supported formats include JPEG, PNG, and WebP.",
        failedImageId = imageId,
        failedImageName = imageName
    )

    class InsufficientMemoryException(
        imageName: String,
        imageId: String? = null,
        cause: Throwable? = null
    ) : AppException(
        message = "Not enough available device memory to process full-resolution image \"$imageName\" without quality loss. Close background apps or switch Image Quality to High/Balanced.",
        cause = cause,
        failedImageId = imageId,
        failedImageName = imageName
    )

    class StorageWriteException(
        message: String = "Failed to write PDF file to device storage. Please verify available storage space.",
        cause: Throwable? = null
    ) : AppException(message, cause)

    class ConversionCancelledException(
        message: String = "PDF conversion was cancelled. No partial file was saved."
    ) : AppException(message)
}
