import 'dart:io';
import 'dart:typed_data';
import 'package:flutter/foundation.dart';
import 'package:image_picker/image_picker.dart';
import '../../core/utils/filename_utils.dart';
import '../file_storage/pdf_share_service.dart';
import '../file_storage/pdf_storage_service.dart';
import '../image_selection/image_selection_controller.dart';
import '../pdf_settings/pdf_settings_model.dart';
import '../recent_files/recent_files_repository.dart';
import 'pdf_generation_service.dart';

class ConversionController extends ChangeNotifier {
  final ImagePicker _imagePicker = ImagePicker();
  final PdfGenerationService pdfService = PdfGenerationService();
  final PdfStorageService storageService = PdfStorageService();
  final PdfShareService shareService = PdfShareService();
  final RecentFilesRepository recentRepository = RecentFilesRepository();

  List<SelectedImageFile> selectedImages = [];
  List<RecentPdfRecord> recentFiles = [];
  PdfSettingsModel settings = PdfSettingsModel(
    customFilename: FilenameUtils.defaultBaseName(),
  );

  bool isConverting = false;
  bool isCancelled = false;
  int processedImages = 0;
  String? currentProcessingName;
  String? errorMessage;
  File? lastSavedPdfFile;
  Uint8List? previewPdfBytes;

  Future<void> initialize() async {
    recentFiles = await recentRepository.loadVerifiedRecentFiles();
    notifyListeners();
  }

  Future<bool> pickMultipleImages() async {
    final picked = await _imagePicker.pickMultiImage();
    if (picked.isEmpty) return false;

    for (final xfile in picked) {
      final inspected = await ImageSelectionController.inspectImageFile(File(xfile.path));
      selectedImages.add(inspected);
    }
    notifyListeners();
    return true;
  }

  Future<bool> takePhoto() async {
    final photo = await _imagePicker.pickImage(source: ImageSource.camera);
    if (photo == null) return false;

    final inspected = await ImageSelectionController.inspectImageFile(File(photo.path));
    selectedImages.add(inspected);
    notifyListeners();
    return true;
  }

  void reorderImages(int oldIndex, int newIndex) {
    if (newIndex > oldIndex) newIndex -= 1;
    final item = selectedImages.removeAt(oldIndex);
    selectedImages.insert(newIndex, item);
    previewPdfBytes = null;
    notifyListeners();
  }

  void removeImage(String id) {
    selectedImages.removeWhere((img) => img.id == id);
    previewPdfBytes = null;
    notifyListeners();
  }

  void updateSettings(PdfSettingsModel updated) {
    settings = updated;
    previewPdfBytes = null;
    notifyListeners();
  }

  Future<Uint8List> generatePreviewBytes() async {
    final bytes = await pdfService.generatePdfBytes(
      images: selectedImages,
      settings: settings,
    );
    previewPdfBytes = bytes;
    notifyListeners();
    return bytes;
  }

  Future<File?> convertAndSavePdf() async {
    if (isConverting || selectedImages.isEmpty) return null;
    isConverting = true;
    isCancelled = false;
    processedImages = 0;
    errorMessage = null;
    lastSavedPdfFile = null;
    notifyListeners();

    try {
      final bytes = await pdfService.generatePdfBytes(
        images: selectedImages,
        settings: settings,
        isCancelled: () => isCancelled,
        onProgress: (processed, total, currentName) {
          processedImages = processed;
          currentProcessingName = currentName;
          notifyListeners();
        },
      );

      if (isCancelled) {
        isConverting = false;
        notifyListeners();
        return null;
      }

      final savedFile = await storageService.savePdfBytes(
        pdfBytes: bytes,
        desiredFilename: settings.customFilename,
      );

      final record = RecentPdfRecord(
        id: DateTime.now().microsecondsSinceEpoch.toString(),
        fileName: savedFile.uri.pathSegments.last,
        filePath: savedFile.path,
        fileSizeBytes: savedFile.lengthSync(),
        pageCount: selectedImages.length,
        createdAt: DateTime.now(),
      );
      await recentRepository.addRecentFile(record);
      recentFiles = await recentRepository.loadVerifiedRecentFiles();

      lastSavedPdfFile = savedFile;
      isConverting = false;
      notifyListeners();
      return savedFile;
    } catch (e) {
      errorMessage = e.toString();
      isConverting = false;
      notifyListeners();
      return null;
    }
  }

  void cancelConversion() {
    isCancelled = true;
    notifyListeners();
  }

  void resetForNewPdf() {
    selectedImages.clear();
    previewPdfBytes = null;
    lastSavedPdfFile = null;
    errorMessage = null;
    settings = PdfSettingsModel(customFilename: FilenameUtils.defaultBaseName());
    notifyListeners();
  }
}
