import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../core/theme/app_theme.dart';
import '../../main.dart';
import '../../shared/widgets/primary_button.dart';
import '../conversion/conversion_controller.dart';
import 'pdf_settings_model.dart';

class PdfSettingsScreen extends ConsumerWidget {
  final ConversionController controller;

  const PdfSettingsScreen({super.key, required this.controller});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final activeController = ref.watch(conversionControllerProvider);
    final s = activeController.settings;

    return Scaffold(
      appBar: AppBar(title: const Text('PDF Settings')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Image Quality',
                    style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                  ),
                  const SizedBox(height: 8),
                  ...ImageQuality.values.map(
                    (q) => RadioListTile<ImageQuality>(
                      value: q,
                      groupValue: s.quality,
                      title: Text(q.title),
                      subtitle: Text(q.description),
                      onChanged: (val) {
                        if (val != null) {
                          activeController.updateSettings(s.copyWith(quality: val));
                        }
                      },
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Page Size',
                    style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                  ),
                  ...PageSizeOption.values.map(
                    (p) => RadioListTile<PageSizeOption>(
                      value: p,
                      groupValue: s.pageSize,
                      title: Text(p.title),
                      subtitle: Text(p.subtitle),
                      onChanged: (val) {
                        if (val != null) {
                          activeController.updateSettings(s.copyWith(pageSize: val));
                        }
                      },
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Image Placement',
                    style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                  ),
                  ...ImagePlacement.values.map(
                    (pl) => RadioListTile<ImagePlacement>(
                      value: pl,
                      groupValue: s.placement,
                      title: Text(pl.title),
                      subtitle: Text(pl.subtitle),
                      onChanged: (val) {
                        if (val != null) {
                          activeController.updateSettings(s.copyWith(placement: val));
                        }
                      },
                    ),
                  ),
                  if (s.placement.cropWarning != null)
                    Container(
                      margin: const EdgeInsets.only(top: 8),
                      padding: const EdgeInsets.all(12),
                      decoration: BoxDecoration(
                        color: const Color(0xFFFFFBEB),
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Text(
                        s.placement.cropWarning!,
                        style: const TextStyle(color: AppTheme.warningAmber),
                      ),
                    ),
                ],
              ),
            ),
          ),
        ],
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Row(
            children: [
              Expanded(
                child: OutlinedButton(
                  onPressed: () =>
                      Navigator.of(context).pushNamed(MyPdfRoutes.pdfPreview),
                  child: const Text('Preview PDF'),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: PrimaryButton(
                  label: 'Save PDF',
                  icon: Icons.save_alt_rounded,
                  onPressed: () {
                    activeController.convertAndSavePdf();
                    Navigator.of(context).pushNamed(MyPdfRoutes.conversionResult);
                  },
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
