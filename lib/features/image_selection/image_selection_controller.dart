import 'dart:io';
import 'package:image/image.dart' as img;
import '../../core/errors/app_exception.dart';

class SelectedImageFile {
  final String id;
  final String filePath;
  final String fileName;
  final int widthPx;
  final int heightPx;
  final int fileSizeBytes;
  final String formatLabel;

  const SelectedImageFile({
    required this.id,
    required this.filePath,
    required this.fileName,
    required this.widthPx,
    required this.heightPx,
    required this.fileSizeBytes,
    required this.formatLabel,
  });

  String get dimensionsLabel => '$widthPx × $heightPx px';
}

class ImageSelectionController {
  static Future<SelectedImageFile> inspectImageFile(File file) async {
    if (!file.existsSync() || file.lengthSync() == 0) {
      throw AppException.corruptedImage(file.uri.pathSegments.lastOrNull ?? 'Image');
    }

    final bytes = await file.readAsBytes();
    final decoded = img.decodeImage(bytes);
    if (decoded == null || decoded.width <= 0 || decoded.height <= 0) {
      throw AppException.corruptedImage(file.uri.pathSegments.last);
    }

    final oriented = img.bakeOrientation(decoded);
    final name = file.uri.pathSegments.last;
    final lower = name.toLowerCase();
    final format = lower.endsWith('.png')
        ? 'PNG'
        : lower.endsWith('.webp')
            ? 'WEBP'
            : 'JPEG';

    return SelectedImageFile(
      id: '${DateTime.now().microsecondsSinceEpoch}_${file.path.hashCode}',
      filePath: file.path,
      fileName: name,
      widthPx: oriented.width,
      heightPx: oriented.height,
      fileSizeBytes: bytes.length,
      formatLabel: format,
    );
  }
}
