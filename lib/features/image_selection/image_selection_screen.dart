import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/filename_utils.dart';
import '../../main.dart';
import '../../shared/widgets/primary_button.dart';
import '../conversion/conversion_controller.dart';

class ImageSelectionScreen extends ConsumerWidget {
  final ConversionController controller;

  const ImageSelectionScreen({super.key, required this.controller});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final activeController = ref.watch(conversionControllerProvider);
    final images = activeController.selectedImages;

    return Scaffold(
      appBar: AppBar(
        title: Text('Arrange Images (${images.length})'),
        actions: [
          TextButton.icon(
            onPressed: () => activeController.pickMultipleImages(),
            icon: const Icon(Icons.add_photo_alternate_outlined),
            label: const Text('Add More'),
          ),
        ],
      ),
      body: images.isEmpty
          ? const Center(child: Text('No images selected.'))
          : ReorderableListView.builder(
              padding: const EdgeInsets.all(16),
              itemCount: images.length,
              onReorder: activeController.reorderImages,
              itemBuilder: (context, index) {
                final item = images[index];
                return Card(
                  key: ValueKey(item.id),
                  margin: const EdgeInsets.only(bottom: 12),
                  child: ListTile(
                    contentPadding: const EdgeInsets.all(12),
                    leading: ClipRRect(
                      borderRadius: BorderRadius.circular(10),
                      child: Image.file(
                        File(item.filePath),
                        width: 64,
                        height: 64,
                        fit: BoxFit.cover,
                      ),
                    ),
                    title: Text(
                      '#${index + 1} • ${item.fileName}',
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontWeight: FontWeight.w600),
                    ),
                    subtitle: Text(
                      '${item.formatLabel} • ${item.dimensionsLabel} • ${FilenameUtils.formatFileSize(item.fileSizeBytes)}',
                    ),
                    trailing: IconButton(
                      icon: const Icon(Icons.delete_outline, color: AppTheme.errorRed),
                      onPressed: () => activeController.removeImage(item.id),
                    ),
                  ),
                );
              },
            ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: PrimaryButton(
            label: 'Configure PDF',
            icon: Icons.arrow_forward_rounded,
            onPressed: images.isEmpty
                ? null
                : () => Navigator.of(context).pushNamed(MyPdfRoutes.pdfSettings),
          ),
        ),
      ),
    );
  }
}
