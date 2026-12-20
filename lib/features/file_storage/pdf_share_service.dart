import 'dart:io';
import 'package:open_filex/open_filex.dart';
import 'package:share_plus/share_plus.dart';
import '../../core/errors/app_exception.dart';

class PdfShareService {
  Future<void> openPdf(File pdfFile) async {
    if (!pdfFile.existsSync()) {
      throw const AppException('The PDF file no longer exists on device storage.');
    }
    final result = await OpenFilex.open(pdfFile.path, type: 'application/pdf');
    if (result.type != ResultType.done) {
      throw AppException(
        'Could not open PDF externally (${result.message}). You can preview or share it directly from MyPDF.',
      );
    }
  }

  Future<void> sharePdf(File pdfFile) async {
    if (!pdfFile.existsSync()) {
      throw const AppException('The PDF file no longer exists on device storage.');
    }
    await Share.shareXFiles(
      [XFile(pdfFile.path, mimeType: 'application/pdf')],
      subject: pdfFile.uri.pathSegments.last,
    );
  }
}
