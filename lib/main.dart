import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'app.dart';
import 'core/theme/app_theme.dart';
import 'features/conversion/conversion_controller.dart';
import 'features/home/home_screen.dart';
import 'features/image_selection/image_selection_screen.dart';
import 'features/pdf_preview/pdf_preview_screen.dart';
import 'features/pdf_settings/pdf_settings_screen.dart';

/// Named routes for the MyPDF application flow.
class MyPdfRoutes {
  static const String home = '/';
  static const String imageSelection = '/image-selection';
  static const String pdfSettings = '/pdf-settings';
  static const String pdfPreview = '/pdf-preview';
  static const String conversionResult = '/conversion-result';
}

/// Global Riverpod ChangeNotifierProvider for the conversion & document state.
final conversionControllerProvider =
    ChangeNotifierProvider<ConversionController>((ref) {
  final controller = ConversionController();
  controller.initialize();
  return controller;
});

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Enable Android edge-to-edge layout and configure status/navigation bar styling
  await SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      statusBarColor: Colors.transparent,
      statusBarIconBrightness: Brightness.dark,
      statusBarBrightness: Brightness.light,
      systemNavigationBarColor: Colors.transparent,
      systemNavigationBarIconBrightness: Brightness.dark,
    ),
  );

  runApp(
    const ProviderScope(
      child: MyPdfRootApp(),
    ),
  );
}

/// Root ConsumerWidget that initializes the theme and navigation structure
/// for the MyPDF application using Riverpod.
class MyPdfRootApp extends ConsumerWidget {
  const MyPdfRootApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final controller = ref.watch(conversionControllerProvider);

    return MaterialApp(
      title: 'MyPDF — Image to PDF Converter',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme,
      initialRoute: MyPdfRoutes.home,
      onGenerateRoute: (RouteSettings routeSettings) {
        switch (routeSettings.name) {
          case MyPdfRoutes.home:
            return MaterialPageRoute<void>(
              settings: routeSettings,
              builder: (_) => HomeScreen(controller: controller),
            );
          case MyPdfRoutes.imageSelection:
            return MaterialPageRoute<void>(
              settings: routeSettings,
              builder: (_) => ImageSelectionScreen(controller: controller),
            );
          case MyPdfRoutes.pdfSettings:
            return MaterialPageRoute<void>(
              settings: routeSettings,
              builder: (_) => PdfSettingsScreen(controller: controller),
            );
          case MyPdfRoutes.pdfPreview:
            return MaterialPageRoute<void>(
              settings: routeSettings,
              builder: (_) => PdfPreviewScreen(controller: controller),
            );
          case MyPdfRoutes.conversionResult:
            return MaterialPageRoute<void>(
              settings: routeSettings,
              builder: (_) => ConversionResultScreen(controller: controller),
            );
          default:
            return MaterialPageRoute<void>(
              settings: routeSettings,
              builder: (_) => HomeScreen(controller: controller),
            );
        }
      },
    );
  }
}
