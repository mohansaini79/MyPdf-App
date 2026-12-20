import 'dart:math' as math;

enum PageSizeOption {
  a4('A4', '210 × 297 mm', 595.28, 841.89),
  a3('A3', '297 × 420 mm', 841.89, 1190.55),
  letter('Letter', '8.5 × 11 in', 612.0, 792.0),
  original('Original Image Proportions', 'Matches source aspect ratio at 300 DPI', 0.0, 0.0);

  final String title;
  final String subtitle;
  final double widthPoints;
  final double heightPoints;
  const PageSizeOption(this.title, this.subtitle, this.widthPoints, this.heightPoints);
}

enum PageOrientation {
  auto('Auto', 'Matches each image orientation automatically'),
  portrait('Portrait', 'Vertical pages'),
  landscape('Landscape', 'Horizontal pages');

  final String title;
  final String subtitle;
  const PageOrientation(this.title, this.subtitle);
}

enum ImagePlacement {
  fitToPage('Fit to page', 'Fits entire image inside page preserving aspect ratio', null),
  fillPage(
    'Fill page',
    'Covers entire printable area proportionally',
    'Parts of an image may be cropped if its proportions do not match the PDF page.',
  ),
  originalWithMargins(
    'Original proportions with margins',
    'Places image at 300 DPI print size within margins without upscaling',
    null,
  );

  final String title;
  final String subtitle;
  final String? cropWarning;
  const ImagePlacement(this.title, this.subtitle, this.cropWarning);
}

enum PageMargin {
  none('None', 0.0),
  small('Small', 18.0),
  standard('Standard', 36.0);

  final String title;
  final double marginPoints;
  const PageMargin(this.title, this.marginPoints);
}

enum ImageQuality {
  original(
    'Original Quality',
    'Preserves source pixels and avoids unnecessary image resizing or recompression.',
    100,
    null,
  ),
  high(
    'High Quality',
    'Preserves full source resolution with 95% JPEG encoding.',
    95,
    null,
  ),
  balanced(
    'Balanced',
    'Reduces file size by capping ultra-large images at 2048 px and using 82% JPEG quality.',
    82,
    2048,
  );

  final String title;
  final String description;
  final int jpegQuality;
  final int? maxDimensionCap;
  const ImageQuality(this.title, this.description, this.jpegQuality, this.maxDimensionCap);
}

class PdfSettingsModel {
  final String customFilename;
  final PageSizeOption pageSize;
  final PageOrientation orientation;
  final ImagePlacement placement;
  final PageMargin margin;
  final ImageQuality quality;

  const PdfSettingsModel({
    this.customFilename = '',
    this.pageSize = PageSizeOption.a4,
    this.orientation = PageOrientation.auto,
    this.placement = ImagePlacement.fitToPage,
    this.margin = PageMargin.none,
    this.quality = ImageQuality.original,
  });

  PdfSettingsModel copyWith({
    String? customFilename,
    PageSizeOption? pageSize,
    PageOrientation? orientation,
    ImagePlacement? placement,
    PageMargin? margin,
    ImageQuality? quality,
  }) {
    return PdfSettingsModel(
      customFilename: customFilename ?? this.customFilename,
      pageSize: pageSize ?? this.pageSize,
      orientation: orientation ?? this.orientation,
      placement: placement ?? this.placement,
      margin: margin ?? this.margin,
      quality: quality ?? this.quality,
    );
  }

  (double, double) resolvePageDimensionsPoints(int imageWidthPx, int imageHeightPx) {
    final safeW = math.max(1, imageWidthPx).toDouble();
    final safeH = math.max(1, imageHeightPx).toDouble();

    if (pageSize == PageSizeOption.original) {
      final baseW = math.max(72.0, safeW * (72.0 / 300.0)) + margin.marginPoints * 2.0;
      final baseH = math.max(72.0, safeH * (72.0 / 300.0)) + margin.marginPoints * 2.0;
      return switch (orientation) {
        PageOrientation.auto => (baseW, baseH),
        PageOrientation.portrait => baseW > baseH ? (baseH, baseW) : (baseW, baseH),
        PageOrientation.landscape => baseW < baseH ? (baseH, baseW) : (baseW, baseH),
      };
    }

    final minSide = math.min(pageSize.widthPoints, pageSize.heightPoints);
    final maxSide = math.max(pageSize.widthPoints, pageSize.heightPoints);

    return switch (orientation) {
      PageOrientation.portrait => (minSide, maxSide),
      PageOrientation.landscape => (maxSide, minSide),
      PageOrientation.auto => safeW > safeH ? (maxSide, minSide) : (minSide, maxSide),
    };
  }
}
