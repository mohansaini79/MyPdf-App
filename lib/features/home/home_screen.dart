import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../core/theme/app_theme.dart';
import '../../main.dart';
import '../../shared/widgets/empty_state.dart';
import '../../shared/widgets/primary_button.dart';
import '../conversion/conversion_controller.dart';
import '../recent_files/recent_files_screen.dart';

class HomeScreen extends ConsumerWidget {
  final ConversionController controller;

  const HomeScreen({super.key, required this.controller});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final activeController = ref.watch(conversionControllerProvider);

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'MyPDF',
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 20),
            ),
            RichText(
              text: const TextSpan(
                style: TextStyle(fontSize: 12, color: AppTheme.textSlate),
                children: [
                  TextSpan(text: 'Image to PDF Converter  •  '),
                  TextSpan(
                    text: 'by Mohan Saini',
                    style: TextStyle(
                      color: AppTheme.indigoPrimary,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            Card(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Column(
                  children: [
                    Container(
                      height: 112,
                      width: double.infinity,
                      decoration: BoxDecoration(
                        color: AppTheme.indigoLight,
                        borderRadius: BorderRadius.circular(16),
                      ),
                      child: const Icon(
                        Icons.picture_as_pdf_rounded,
                        size: 56,
                        color: AppTheme.indigoPrimary,
                      ),
                    ),
                    const SizedBox(height: 18),
                    const Text(
                      'Turn your images into PDFs.',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontSize: 24,
                        fontWeight: FontWeight.bold,
                        color: AppTheme.textCharcoal,
                      ),
                    ),
                    const SizedBox(height: 8),
                    const Text(
                      'Preserves full source resolution, sharpness, and text readability — 100% on your device.',
                      textAlign: TextAlign.center,
                      style: TextStyle(
                        fontSize: 14,
                        color: AppTheme.textSlate,
                      ),
                    ),
                    const SizedBox(height: 20),
                    PrimaryButton(
                      label: 'Select Images',
                      icon: Icons.add_photo_alternate_rounded,
                      onPressed: () async {
                        final added = await activeController.pickMultipleImages();
                        if (added && context.mounted) {
                          Navigator.of(context).pushNamed(MyPdfRoutes.imageSelection);
                        }
                      },
                    ),
                    const SizedBox(height: 12),
                    SizedBox(
                      width: double.infinity,
                      child: OutlinedButton.icon(
                        onPressed: () async {
                          final added = await activeController.takePhoto();
                          if (added && context.mounted) {
                            Navigator.of(context).pushNamed(MyPdfRoutes.imageSelection);
                          }
                        },
                        icon: const Icon(Icons.camera_alt_outlined),
                        label: const Text('Take Photo'),
                      ),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 24),
            const Text(
              'Recent Conversions',
              style: TextStyle(
                fontSize: 18,
                fontWeight: FontWeight.bold,
                color: AppTheme.textCharcoal,
              ),
            ),
            const SizedBox(height: 12),
            if (activeController.recentFiles.isEmpty)
              const EmptyState(
                title: 'No PDFs created yet',
                subtitle:
                    'Select images above to create your first high-resolution PDF.',
              )
            else
              ...activeController.recentFiles.map(
                (record) => RecentFileTile(
                  record: record,
                  onOpen: () =>
                      activeController.shareService.openPdf(File(record.filePath)),
                  onShare: () =>
                      activeController.shareService.sharePdf(File(record.filePath)),
                  onDelete: () => activeController.recentRepository
                      .deleteRecentFile(record)
                      .then((_) => activeController.initialize()),
                ),
              ),
            const SizedBox(height: 24),
            Center(
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                decoration: BoxDecoration(
                  color: AppTheme.surfaceWhite,
                  borderRadius: BorderRadius.circular(50),
                  border: Border.all(color: AppTheme.borderSubtle),
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Container(
                      width: 7,
                      height: 7,
                      decoration: const BoxDecoration(
                        color: AppTheme.indigoPrimary,
                        shape: BoxShape.circle,
                      ),
                    ),
                    const SizedBox(width: 8),
                    RichText(
                      text: const TextSpan(
                        style: TextStyle(fontSize: 12, letterSpacing: 0.6),
                        children: [
                          TextSpan(
                            text: 'BUILT BY  ',
                            style: TextStyle(
                              color: AppTheme.textMuted,
                              fontWeight: FontWeight.w500,
                            ),
                          ),
                          TextSpan(
                            text: 'Mohan Saini',
                            style: TextStyle(
                              color: AppTheme.indigoPrimary,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          TextSpan(
                            text: ' ✦',
                            style: TextStyle(
                              color: AppTheme.violetAccent,
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 16),
          ],
        ),
      ),
    );
  }
}
