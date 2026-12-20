import 'dart:io';
import 'dart:typed_data';
import 'package:path_provider/path_provider.dart';
import '../../core/errors/app_exception.dart';
import '../../core/utils/filename_utils.dart';

class PdfStorageService {
  Future<Directory> getManagedPdfDirectory() async {
    final appDir = await getApplicationDocumentsDirectory();
    final pdfDir = Directory('${appDir.path}${Platform.pathSeparator}converted_pdfs');
    if (!pdfDir.existsSync()) {
      await pdfDir.create(recursive: true);
    }
    return pdfDir;
  }

  Future<File> savePdfBytes({
    required Uint8List pdfBytes,
    required String desiredFilename,
  }) async {
    if (pdfBytes.length < 32) {
      throw AppException.storageWrite('PDF data is empty or invalid.');
    }

    final targetDir = await getManagedPdfDirectory();
    final destination = FilenameUtils.resolveUniqueFile(targetDir, desiredFilename);
    final tempFile = File('${destination.path}.tmp');

    try {
      await tempFile.writeAsBytes(pdfBytes, flush: true);
      if (!tempFile.existsSync() || tempFile.lengthSync() != pdfBytes.length) {
        throw AppException.storageWrite('Verification of written PDF bytes failed.');
      }
      return await tempFile.rename(destination.path);
    } catch (e) {
      if (tempFile.existsSync()) {
        await tempFile.delete();
      }
      throw AppException.storageWrite(e.toString(), cause: e);
    }
  }
}
