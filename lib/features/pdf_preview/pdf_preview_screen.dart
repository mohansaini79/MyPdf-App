import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:printing/printing.dart';
import '../../main.dart';
import '../../shared/widgets/primary_button.dart';
import '../conversion/conversion_controller.dart';

class PdfPreviewScreen extends ConsumerWidget {
  final ConversionController controller;

  const PdfPreviewScreen({super.key, required this.controller});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final activeController = ref.watch(conversionControllerProvider);

    return Scaffold(
      appBar: AppBar(title: const Text('PDF Preview')),
      body: PdfPreview(
        useActions: false,
        build: (_) => activeController.generatePreviewBytes(),
      ),
      bottomNavigationBar: SafeArea(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: PrimaryButton(
            label: 'Save PDF',
            icon: Icons.check_circle_outline_rounded,
            onPressed: () {
              activeController.convertAndSavePdf();
              Navigator.of(context).pushNamed(MyPdfRoutes.conversionResult);
            },
          ),
        ),
      ),
    );
  }
}
