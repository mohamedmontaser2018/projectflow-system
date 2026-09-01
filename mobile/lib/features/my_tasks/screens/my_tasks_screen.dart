import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/app_theme.dart';
import '../logic/task_filtering.dart';
import '../models/task.dart';
import '../providers/my_tasks_provider.dart';
import 'update_progress_sheet.dart';

class MyTasksScreen extends ConsumerStatefulWidget {
  const MyTasksScreen({super.key});

  @override
  ConsumerState<MyTasksScreen> createState() => _MyTasksScreenState();
}

class _MyTasksScreenState extends ConsumerState<MyTasksScreen> {
  @override
  void initState() {
    super.initState();
    // Kick off the initial load after the first frame so tests can also
    // seed state via ProviderScope overrides without a network call firing.
    WidgetsBinding.instance.addPostFrameCallback((_) {
      ref.read(myTasksProvider.notifier).loadTasks();
    });
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(myTasksProvider);
    final notifier = ref.read(myTasksProvider.notifier);

    return Scaffold(
      appBar: AppBar(title: const Text('My Tasks')),
      body: Column(
        children: [
          _FilterBar(
            selected: state.filter,
            onSelected: notifier.setFilter,
          ),
          Expanded(child: _buildBody(state, notifier)),
        ],
      ),
    );
  }

  Widget _buildBody(MyTasksState state, MyTasksNotifier notifier) {
    if (state.isLoading && state.tasks.isEmpty) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.errorMessage != null && state.tasks.isEmpty) {
      return _ErrorView(
        message: state.errorMessage!,
        onRetry: notifier.loadTasks,
      );
    }
    final visible = state.visibleTasks;
    if (visible.isEmpty) {
      return const _EmptyView();
    }
    return RefreshIndicator(
      onRefresh: notifier.loadTasks,
      child: ListView.separated(
        padding: const EdgeInsets.all(12),
        itemCount: visible.length,
        separatorBuilder: (_, __) => const SizedBox(height: 8),
        itemBuilder: (context, index) {
          final task = visible[index];
          return _TaskCard(
            task: task,
            onUpdateProgress: () async {
              final result = await showModalBottomSheet<UpdateProgressResult>(
                context: context,
                isScrollControlled: true,
                builder: (_) => UpdateProgressSheet(task: task),
              );
              if (result != null) {
                await notifier.updateProgress(
                  taskId: task.id,
                  percentageComplete: result.percentageComplete,
                  status: result.status,
                );
              }
            },
          );
        },
      ),
    );
  }
}

class _FilterBar extends StatelessWidget {
  final TaskFilter selected;
  final ValueChanged<TaskFilter> onSelected;

  const _FilterBar({required this.selected, required this.onSelected});

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      height: 48,
      child: ListView(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
        children: [
          for (final filter in TaskFilter.values)
            Padding(
              padding: const EdgeInsets.only(right: 8),
              child: ChoiceChip(
                label: Text(filter.label),
                selected: selected == filter,
                onSelected: (_) => onSelected(filter),
              ),
            ),
        ],
      ),
    );
  }
}

class _TaskCard extends StatelessWidget {
  final Task task;
  final VoidCallback onUpdateProgress;

  const _TaskCard({required this.task, required this.onUpdateProgress});

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    task.title,
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                ),
                Chip(
                  label: Text(task.status.label),
                  backgroundColor: statusColor(task.status.apiValue).withValues(alpha: 0.15),
                  labelStyle: TextStyle(color: statusColor(task.status.apiValue)),
                ),
              ],
            ),
            const SizedBox(height: 4),
            Text(task.projectName, style: Theme.of(context).textTheme.bodySmall),
            const SizedBox(height: 8),
            LinearProgressIndicator(value: task.percentageComplete / 100),
            const SizedBox(height: 4),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text('${task.percentageComplete}% complete'),
                if (task.isOverdue)
                  const Text('Overdue', style: TextStyle(color: AppTheme.danger)),
              ],
            ),
            Align(
              alignment: Alignment.centerRight,
              child: TextButton(
                onPressed: onUpdateProgress,
                child: const Text('Update Progress'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _EmptyView extends StatelessWidget {
  const _EmptyView();

  @override
  Widget build(BuildContext context) {
    return const Center(
      child: Padding(
        padding: EdgeInsets.all(24),
        child: Text(
          'No tasks to show.',
          textAlign: TextAlign.center,
        ),
      ),
    );
  }
}

class _ErrorView extends StatelessWidget {
  final String message;
  final VoidCallback onRetry;

  const _ErrorView({required this.message, required this.onRetry});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.error_outline, size: 40, color: AppTheme.danger),
            const SizedBox(height: 12),
            Text(message, textAlign: TextAlign.center),
            const SizedBox(height: 12),
            ElevatedButton(onPressed: onRetry, child: const Text('Retry')),
          ],
        ),
      ),
    );
  }
}
