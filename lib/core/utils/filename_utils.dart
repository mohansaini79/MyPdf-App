import 'dart:io';

class FilenameUtils {
  static final RegExp _invalidChars = RegExp(r'[\\/:*?"<>|\x00-\x1F]');
  static final RegExp _multipleUnderscores = RegExp(r'_+');

  static String sanitizePdfFilename(String rawName, {String? fallbackBase}) {
    final trimmed = rawName.trim();
    final withoutExt = trimmed.toLowerCase().endsWith('.pdf')
        ? trimmed.substring(0, trimmed.length - 4).trim()
        : trimmed;

    final cleaned = withoutExt
        .replaceAll(_invalidChars, '_')
        .replaceAll(_multipleUnderscores, '_')
        .replaceAll(RegExp(r'^[.\s_]+|[.\s_]+$'), '');

    final limited = cleaned.length > 80 ? cleaned.substring(0, 80) : cleaned;
    final base = limited.isEmpty ? (fallbackBase ?? defaultBaseName()) : limited;
    return '$base.pdf';
  }

  static String defaultBaseName([DateTime? now]) {
    final dt = now ?? DateTime.now();
    final y = dt.year.toString().padLeft(4, '0');
    final m = dt.month.toString().padLeft(2, '0');
    final d = dt.day.toString().padLeft(2, '0');
    final hh = dt.hour.toString().padLeft(2, '0');
    final mm = dt.minute.toString().padLeft(2, '0');
    final ss = dt.second.toString().padLeft(2, '0');
    return 'MyPDF_$y$m${d}_$hh$mm$ss';
  }

  static File resolveUniqueFile(Directory directory, String desiredFilename) {
    if (!directory.existsSync()) {
      directory.createSync(recursive: true);
    }
    final sanitized = sanitizePdfFilename(desiredFilename);
    final initial = File('${directory.path}${Platform.pathSeparator}$sanitized');
    if (!initial.existsSync()) {
      return initial;
    }

    final base = sanitized.substring(0, sanitized.length - 4);
    for (var i = 1; i < 10000; i++) {
      final candidate = File('${directory.path}${Platform.pathSeparator}$base ($i).pdf');
      if (!candidate.existsSync()) {
        return candidate;
      }
    }
    return File(
      '${directory.path}${Platform.pathSeparator}${base}_${DateTime.now().millisecondsSinceEpoch}.pdf',
    );
  }

  static String formatFileSize(int bytes) {
    if (bytes <= 0) return '0 B';
    if (bytes < 1024) return '$bytes B';
    final kb = bytes / 1024.0;
    if (kb < 1024.0) return '${kb.toStringAsFixed(1)} KB';
    final mb = kb / 1024.0;
    return '${mb.toStringAsFixed(2)} MB';
  }
}
