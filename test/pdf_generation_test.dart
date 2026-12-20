import 'dart:io';
import 'package:flutter_test/flutter_test.dart';
import 'package:image/image.dart' as img;
import 'package:my_pdf/core/errors/app_exception.dart';
import 'package:my_pdf/core/utils/filename_utils.dart';
import 'package:my_pdf/features/conversion/pdf_generation_service.dart';
import 'package:my_pdf/features/image_selection/image_selection_controller.dart';
import 'package:my_pdf/features/pdf_settings/pdf_settings_model.dart';

void main() {
  late Directory tempDir;
  late PdfGenerationService service;

  setUp(() async {
    tempDir = await Directory.systemTemp.createTemp('mypdf_flutter_test_');
    service = PdfGenerationService();
  });

  tearDown(() async {
    if (tempDir.existsSync()) {
      await tempDir.delete(recursive: true);
    }
  });

  test('Single JPEG converts to valid PDF signature', () async {
    final image = img.Image(width: 800, height: 600);
    img.fill(image, color: img.ColorRgb8(79, 70, 229));
    final file = File('${tempDir.path}/sample.jpg')
      ..writeAsBytesSync(img.encodeJpg(image, quality: 95));

    final selected = await ImageSelectionController.inspectImageFile(file);
    final pdfBytes = await service.generatePdfBytes(
      images: [selected],
      settings: const PdfSettingsModel(),
    );

    final header = String.fromCharCodes(pdfBytes.sublist(0, 5));
    expect(header, equals('%PDF-'));
  });

  test('Empty selection throws AppException', () async {
    expect(
      () => service.generatePdfBytes(
        images: const [],
        settings: const PdfSettingsModel(),
      ),
      throwsA(isA<AppException>()),
    );
  });

  test('Filename sanitization appends .pdf and removes invalid characters', () {
    expect(
      FilenameUtils.sanitizePdfFilename('Invoice:2026/10*27?'),
      equals('Invoice_2026_10_27.pdf'),
    );
  });
}
