import 'dart:io';
import 'dart:math' as math;
import 'dart:typed_data';
import 'package:image/image.dart' as img;
import 'package:pdf/pdf.dart';
import 'package:pdf/widgets.dart' as pw;
import '../../core/errors/app_exception.dart';
import '../image_selection/image_selection_controller.dart';
import '../pdf_settings/pdf_settings_model.dart';

class PdfGenerationService {
  /// Generates a high-resolution PDF document from [images] using [settings].
  /// Preserves original JPEG bytes when in Original Quality without rotation,
  /// and uses lossless PNG/raw embedding for PNG and lossless sources.
  Future<Uint8List> generatePdfBytes({
    required List<SelectedImageFile> images,
    required PdfSettingsModel settings,
    void Function(int processed, int total, String currentName)? onProgress,
    bool Function()? isCancelled,
  }) async {
    if (images.isEmpty) {
      throw AppException.emptySelection();
    }

    final doc = pw.Document(
      version: PdfVersion.pdf_1_5,
      compress: true,
      title: settings.customFilename,
      creator: 'MyPDF — Image to PDF Converter',
    );

    for (var i = 0; i < images.length; i++) {
      if (isCancelled?.call() == true) {
        throw const AppException('PDF conversion was cancelled.');
      }

      final item = images[i];
      onProgress?.call(i, images.length, item.fileName);

      final file = File(item.filePath);
      if (!file.existsSync()) {
        throw AppException.corruptedImage(item.fileName, id: item.id);
      }

      final rawBytes = await file.readAsBytes();
      if (rawBytes.length < 8) {
        throw AppException.corruptedImage(item.fileName, id: item.id);
      }

      // Decode & apply EXIF orientation
      final decoded = img.decodeImage(rawBytes);
      if (decoded == null || decoded.width <= 0 || decoded.height <= 0) {
        throw AppException.corruptedImage(item.fileName, id: item.id);
      }

      var oriented = img.bakeOrientation(decoded);
      final hadOrientationChange =
          oriented.width != decoded.width || oriented.height != decoded.height;

      // Apply user-selected quality rules
      late final pw.MemoryImage pdfImage;
      late final int finalW;
      late final int finalH;

      final isJpeg = item.fileName.toLowerCase().endsWith('.jpg') ||
          item.fileName.toLowerCase().endsWith('.jpeg');

      if (settings.quality == ImageQuality.original && isJpeg && !hadOrientationChange) {
        // Embed original JPEG bytes directly without re-encoding
        pdfImage = pw.MemoryImage(rawBytes);
        finalW = oriented.width;
        finalH = oriented.height;
      } else {
        if (settings.quality.maxDimensionCap != null) {
          final cap = settings.quality.maxDimensionCap!;
          final maxEdge = math.max(oriented.width, oriented.height);
          if (maxEdge > cap) {
            final scale = cap / maxEdge;
            oriented = img.copyResize(
              oriented,
              width: math.max(1, (oriented.width * scale).round()),
              height: math.max(1, (oriented.height * scale).round()),
              interpolation: img.Interpolation.cubic,
            );
          }
        }

        finalW = oriented.width;
        finalH = oriented.height;

        final encodedBytes = settings.quality == ImageQuality.original
            ? Uint8List.fromList(img.encodePng(oriented, level: 9))
            : Uint8List.fromList(
                img.encodeJpg(oriented, quality: settings.quality.jpegQuality),
              );
        pdfImage = pw.MemoryImage(encodedBytes);
      }

      final (pageW, pageH) = settings.resolvePageDimensionsPoints(finalW, finalH);
      final marginPt = math.min(settings.margin.marginPoints, math.min(pageW, pageH) * 0.25);

      final pageFormat = PdfPageFormat(
        pageW,
        pageH,
        marginAll: marginPt,
      );

      doc.addPage(
        pw.Page(
          pageFormat: pageFormat,
          build: (pw.Context ctx) {
            final availW = math.max(1.0, pageW - marginPt * 2.0);
            final availH = math.max(1.0, pageH - marginPt * 2.0);

            switch (settings.placement) {
              case ImagePlacement.fitToPage:
                return pw.Center(
                  child: pw.Image(
                    pdfImage,
                    fit: pw.BoxFit.contain,
                  ),
                );
              case ImagePlacement.fillPage:
                return pw.ClipRect(
                  child: pw.SizedBox(
                    width: availW,
                    height: availH,
                    child: pw.FittedBox(
                      fit: pw.BoxFit.cover,
                      child: pw.SizedBox(
                        width: finalW.toDouble(),
                        height: finalH.toDouble(),
                        child: pw.Image(pdfImage),
                      ),
                    ),
                  ),
                );
              case ImagePlacement.originalWithMargins:
                final natW = finalW * (72.0 / 300.0);
                final natH = finalH * (72.0 / 300.0);
                final scale = (natW <= availW && natH <= availH)
                    ? 1.0
                    : math.min(availW / natW, availH / natH);
                return pw.Center(
                  child: pw.SizedBox(
                    width: natW * scale,
                    height: natH * scale,
                    child: pw.Image(pdfImage, fit: pw.BoxFit.contain),
                  ),
                );
            }
          },
        ),
      );

      onProgress?.call(i + 1, images.length, item.fileName);
    }

    final outputBytes = await doc.save();
    if (outputBytes.length < 32) {
      throw AppException.storageWrite('Generated PDF output is incomplete.');
    }
    return outputBytes;
  }
}
