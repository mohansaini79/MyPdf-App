class AppException implements Exception {
  final String message;
  final String? failedImageId;
  final String? failedImageName;
  final Object? cause;

  const AppException(
    this.message, {
    this.failedImageId,
    this.failedImageName,
    this.cause,
  });

  factory AppException.emptySelection() => const AppException(
        'Please select at least one image before creating a PDF.',
      );

  factory AppException.corruptedImage(String name, {String? id, Object? cause}) =>
      AppException(
        'Unable to process "$name": The image file is corrupted or unreadable.',
        failedImageId: id,
        failedImageName: name,
        cause: cause,
      );

  factory AppException.unsupportedFormat(String name, {String? id}) =>
      AppException(
        'Unsupported image format for "$name". Supported formats include JPEG, PNG, and WebP.',
        failedImageId: id,
        failedImageName: name,
      );

  factory AppException.insufficientMemory(String name, {String? id}) =>
      AppException(
        'Insufficient device memory to process full-resolution image "$name". Try closing other apps or selecting High/Balanced quality.',
        failedImageId: id,
        failedImageName: name,
      );

  factory AppException.storageWrite(String details, {Object? cause}) =>
      AppException(
        'Failed to save PDF document: $details',
        cause: cause,
      );

  @override
  String toString() => message;
}
