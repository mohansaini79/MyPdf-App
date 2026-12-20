import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

class PdfMergeItem {
  final String id;
  final String fileName;
  final String filePath;
  final int fileSizeBytes;
  final int pageCount;

  const PdfMergeItem({
    required this.id,
    required this.fileName,
    required this.filePath,
    required this.fileSizeBytes,
    required this.pageCount,
  });
}

class PdfMergeState {
  final List<PdfMergeItem> items;
  final String outputFilename;
  final bool isMerging;

  const PdfMergeState({
    this.items = const [],
    this.outputFilename = 'Merged_MyPDF',
    this.isMerging = false,
  });

  int get totalPages => items.fold(0, (sum, item) => sum + item.pageCount);
  int get totalBytes => items.fold(0, (sum, item) => sum + item.fileSizeBytes);

  PdfMergeState copyWith({
    List<PdfMergeItem>? items,
    String? outputFilename,
    bool? isMerging,
  }) {
    return PdfMergeState(
      items: items ?? this.items,
      outputFilename: outputFilename ?? this.outputFilename,
      isMerging: isMerging ?? this.isMerging,
    );
  }
}

class PdfMergeNotifier extends StateNotifier<PdfMergeState> {
  PdfMergeNotifier() : super(const PdfMergeState());

  void reorder(int oldIndex, int newIndex) {
    if (oldIndex < newIndex) {
      newIndex -= 1;
    }
    final updated = List<PdfMergeItem>.from(state.items);
    final moved = updated.removeAt(oldIndex);
    updated.insert(newIndex, moved);
    state = state.copyWith(items: updated);
  }

  void moveUp(int index) {
    if (index <= 0) return;
    final updated = List<PdfMergeItem>.from(state.items);
    final item = updated.removeAt(index);
    updated.insert(index - 1, item);
    state = state.copyWith(items: updated);
  }

  void moveDown(int index) {
    if (index >= state.items.length - 1) return;
    final updated = List<PdfMergeItem>.from(state.items);
    final item = updated.removeAt(index);
    updated.insert(index + 1, item);
    state = state.copyWith(items: updated);
  }

  void removeItem(String id) {
    state = state.copyWith(
      items: state.items.where((e) => e.id != id).toList(),
    );
  }

  void setOutputFilename(String name) {
    state = state.copyWith(outputFilename: name);
  }
}

final pdfMergeProvider =
    StateNotifierProvider<PdfMergeNotifier, PdfMergeState>((ref) {
  return PdfMergeNotifier();
});

class PdfMergeScreen extends ConsumerWidget {
  const PdfMergeScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final mergeState = ref.watch(pdfMergeProvider);
    final notifier = ref.read(pdfMergeProvider.notifier);

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Merge PDFs'),
            Text(
              '${mergeState.items.length} PDFs • ${mergeState.totalPages} total pages',
              style: Theme.of(context).textTheme.bodySmall,
            ),
          ],
        ),
      ),
      body: Column(
        children: [
          Expanded(
            child: ReorderableListView.builder(
              padding: const EdgeInsets.all(16),
              itemCount: mergeState.items.length,
              onReorder: notifier.reorder,
              itemBuilder: (context, index) {
                final item = mergeState.items[index];
                return Card(
                  key: ValueKey(item.id),
                  margin: const EdgeInsets.only(bottom: 12),
                  child: ListTile(
                    leading: CircleAvatar(
                      backgroundColor: const Color(0xFF4F46E5),
                      foregroundColor: Colors.white,
                      child: Text('#${index + 1}'),
                    ),
                    title: Text(
                      item.fileName,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                    subtitle: Text('${item.pageCount} pages'),
                    trailing: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        IconButton(
                          icon: const Icon(Icons.arrow_upward, size: 18),
                          onPressed:
                              index > 0 ? () => notifier.moveUp(index) : null,
                        ),
                        IconButton(
                          icon: const Icon(Icons.arrow_downward, size: 18),
                          onPressed: index < mergeState.items.length - 1
                              ? () => notifier.moveDown(index)
                              : null,
                        ),
                        IconButton(
                          icon: const Icon(Icons.delete_outline),
                          onPressed: () => notifier.removeItem(item.id),
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}
