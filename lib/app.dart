import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'core/theme/app_theme.dart';
import 'core/utils/filename_utils.dart';
import 'features/conversion/conversion_controller.dart';
import 'main.dart';
import 'shared/widgets/error_view.dart';
import 'shared/widgets/loading_view.dart';
import 'shared/widgets/primary_button.dart';

/// Re-export MyPdfApp as a Riverpod ConsumerWidget wrapper for compatibility.
class MyPdfApp extends ConsumerWidget {
  const MyPdfApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return const MyPdfRootApp();
  }
}

/// Screen E — Conversion progress, cancellation, error recovery, and save confirmation.
class ConversionResultScreen extends ConsumerWidget {
  final ConversionController controller;

  const ConversionResultScreen({
    super.key,
    required this.controller,
  });

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final watchedController = ref.watch(conversionControllerProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('PDF Conversion'),
        automaticallyImplyLeading: !watchedController.isConverting,
      ),
      body: SafeArea(
        child: Builder(
          builder: (context) {
            if (watchedController.isConverting) {
              final total = watchedController.selectedImages.length;
              final done = watchedController.processedImages;
              return Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    LoadingView(
                      message:
                          'Processing image $done of $total\n${watchedController.currentProcessingName ?? ""}',
                    ),
                    const SizedBox(height: 24),
                    OutlinedButton.icon(
                      onPressed: watchedController.cancelConversion,
                      icon: const Icon(Icons.cancel_outlined, color: AppTheme.errorRed),
                      label: const Text(
                        'Cancel Conversion',
                        style: TextStyle(color: AppTheme.errorRed),
                      ),
                    ),
                  ],
                ),
              );
            }

            if (watchedController.errorMessage != null) {
              return ErrorView(
                message: watchedController.errorMessage!,
                onRetry: () => watchedController.convertAndSavePdf(),
              );
            }

            final savedFile = watchedController.lastSavedPdfFile;
            if (savedFile == null || !savedFile.existsSync()) {
              return const Center(
                child: Text('No conversion output available.'),
              );
            }

            final sizeBytes = savedFile.lengthSync();
            final fileName = savedFile.uri.pathSegments.last;

            return ListView(
              padding: const EdgeInsets.all(24),
              children: [
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Column(
                      children: [
                        const Icon(
                          Icons.check_circle_rounded,
                          size: 64,
                          color: AppTheme.successGreen,
                        ),
                        const SizedBox(height: 16),
                        const Text(
                          'PDF Created Successfully',
                          style: TextStyle(
                            fontSize: 22,
                            fontWeight: FontWeight.bold,
                            color: AppTheme.textCharcoal,
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          fileName,
                          textAlign: TextAlign.center,
                          style: const TextStyle(
                            fontSize: 16,
                            fontWeight: FontWeight.w600,
                            color: AppTheme.indigoPrimary,
                          ),
                        ),
                        const SizedBox(height: 6),
                        Text(
                          '${FilenameUtils.formatFileSize(sizeBytes)} • ${watchedController.selectedImages.length} pages',
                          style: const TextStyle(color: AppTheme.textSlate),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          'Saved to: ${savedFile.path}',
                          textAlign: TextAlign.center,
                          style: const TextStyle(
                            fontSize: 12,
                            color: AppTheme.textMuted,
                          ),
                        ),
                        const SizedBox(height: 24),
                        PrimaryButton(
                          label: 'Open PDF',
                          icon: Icons.open_in_new_rounded,
                          onPressed: () =>
                              watchedController.shareService.openPdf(File(savedFile.path)),
                        ),
                        const SizedBox(height: 12),
                        SizedBox(
                          width: double.infinity,
                          child: OutlinedButton.icon(
                            onPressed: () =>
                                watchedController.shareService.sharePdf(File(savedFile.path)),
                            icon: const Icon(Icons.share_rounded),
                            label: const Text('Share PDF'),
                          ),
                        ),
                        const SizedBox(height: 12),
                        SizedBox(
                          width: double.infinity,
                          child: OutlinedButton.icon(
                            onPressed: () {
                              watchedController.resetForNewPdf();
                              Navigator.of(context).pushNamedAndRemoveUntil(
                                MyPdfRoutes.home,
                                (route) => false,
                              );
                            },
                            icon: const Icon(Icons.add_photo_alternate_outlined),
                            label: const Text('Create Another PDF'),
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            );
          },
        ),
      ),
    );
  }
}
