import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/filename_utils.dart';
import 'recent_files_repository.dart';

class RecentFileTile extends StatelessWidget {
  final RecentPdfRecord record;
  final VoidCallback onOpen;
  final VoidCallback onShare;
  final VoidCallback onDelete;

  const RecentFileTile({
    super.key,
    required this.record,
    required this.onOpen,
    required this.onShare,
    required this.onDelete,
  });

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: ListTile(
        leading: const Icon(Icons.description_rounded, color: AppTheme.indigoPrimary),
        title: Text(
          record.fileName,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: const TextStyle(fontWeight: FontWeight.w600),
        ),
        subtitle: Text(
          '${FilenameUtils.formatFileSize(record.fileSizeBytes)} • ${record.pageCount} pages',
        ),
        trailing: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            IconButton(
              icon: const Icon(Icons.open_in_new_rounded),
              onPressed: onOpen,
              tooltip: 'Open PDF',
            ),
            IconButton(
              icon: const Icon(Icons.share_rounded),
              onPressed: onShare,
              tooltip: 'Share PDF',
            ),
            IconButton(
              icon: const Icon(Icons.delete_outline_rounded, color: AppTheme.errorRed),
              onPressed: onDelete,
              tooltip: 'Delete PDF',
            ),
          ],
        ),
      ),
    );
  }
}
