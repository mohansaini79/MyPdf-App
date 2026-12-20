import 'dart:convert';
import 'dart:io';
import 'package:shared_preferences/shared_preferences.dart';

class RecentPdfRecord {
  final String id;
  final String fileName;
  final String filePath;
  final int fileSizeBytes;
  final int pageCount;
  final DateTime createdAt;

  const RecentPdfRecord({
    required this.id,
    required this.fileName,
    required this.filePath,
    required this.fileSizeBytes,
    required this.pageCount,
    required this.createdAt,
  });

  Map<String, dynamic> toJson() => {
        'id': id,
        'fileName': fileName,
        'filePath': filePath,
        'fileSizeBytes': fileSizeBytes,
        'pageCount': pageCount,
        'createdAt': createdAt.toIso8601String(),
      };

  factory RecentPdfRecord.fromJson(Map<String, dynamic> json) => RecentPdfRecord(
        id: json['id'] as String,
        fileName: json['fileName'] as String,
        filePath: json['filePath'] as String,
        fileSizeBytes: json['fileSizeBytes'] as int,
        pageCount: json['pageCount'] as int,
        createdAt: DateTime.parse(json['createdAt'] as String),
      );
}

class RecentFilesRepository {
  static const String _prefsKey = 'mypdf_recent_files_v1';

  Future<List<RecentPdfRecord>> loadVerifiedRecentFiles() async {
    final prefs = await SharedPreferences.getInstance();
    final rawList = prefs.getStringList(_prefsKey) ?? <String>[];
    final valid = <RecentPdfRecord>[];

    for (final itemJson in rawList) {
      try {
        final record = RecentPdfRecord.fromJson(
          jsonDecode(itemJson) as Map<String, dynamic>,
        );
        final file = File(record.filePath);
        if (file.existsSync() && file.lengthSync() > 0) {
          valid.add(record);
        }
      } catch (_) {}
    }

    if (valid.length != rawList.length) {
      await _saveAll(valid);
    }
    return valid;
  }

  Future<void> addRecentFile(RecentPdfRecord record) async {
    final current = await loadVerifiedRecentFiles();
    final filtered = current.where((r) => r.filePath != record.filePath).toList();
    filtered.insert(0, record);
    await _saveAll(filtered);
  }

  Future<void> deleteRecentFile(RecentPdfRecord record) async {
    final file = File(record.filePath);
    if (file.existsSync()) {
      await file.delete();
    }
    final current = await loadVerifiedRecentFiles();
    current.removeWhere((r) => r.id == record.id);
    await _saveAll(current);
  }

  Future<void> _saveAll(List<RecentPdfRecord> records) async {
    final prefs = await SharedPreferences.getInstance();
    final encoded = records.map((r) => jsonEncode(r.toJson())).toList();
    await prefs.setStringList(_prefsKey, encoded);
  }
}
