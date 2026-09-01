import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/theme/app_theme.dart';
import '../logic/timesheet_validator.dart';
import '../models/timesheet_entry.dart';
import '../providers/timesheets_provider.dart';

class TimesheetsScreen extends ConsumerStatefulWidget {
  const TimesheetsScreen({super.key});

  @override
  ConsumerState<TimesheetsScreen> createState() => _TimesheetsScreenState();
}

class _TimesheetsScreenState extends ConsumerState<TimesheetsScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      ref.read(timesheetsProvider.notifier).loadEntries();
    });
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(timesheetsProvider);
    final notifier = ref.read(timesheetsProvider.notifier);
    final today = DateTime.now();
    final loggedToday = state.hoursLoggedOn(today);
    final remaining = remainingCapacity(loggedToday, cap: notifier.dailyCap);

    return Scaffold(
      appBar: AppBar(title: const Text('Timesheets')),
      floatingActionButton: FloatingActionButton(
        onPressed: () => _showLogHoursDialog(context, notifier),
        child: const Icon(Icons.add),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(12),
            child: Card(
              child: Padding(
                padding: const EdgeInsets.all(12),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('Logged today: ${loggedToday}h'),
                    Text(
                      remaining >= 0
                          ? 'Remaining: ${remaining}h'
                          : 'Over cap by ${-remaining}h',
                      style: TextStyle(
                        color: remaining >= 0 ? AppTheme.secondary : AppTheme.danger,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
          if (state.capWarning != null)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12),
              child: Text(
                state.capWarning!,
                style: const TextStyle(color: AppTheme.danger),
              ),
            ),
          Expanded(child: _buildBody(state, notifier)),
        ],
      ),
    );
  }

  Widget _buildBody(TimesheetsState state, TimesheetsNotifier notifier) {
    if (state.isLoading && state.entries.isEmpty) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.errorMessage != null && state.entries.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(state.errorMessage!, textAlign: TextAlign.center),
              const SizedBox(height: 12),
              ElevatedButton(
                onPressed: notifier.loadEntries,
                child: const Text('Retry'),
              ),
            ],
          ),
        ),
      );
    }
    if (state.entries.isEmpty) {
      return const Center(child: Text('No hours logged yet.'));
    }
    return RefreshIndicator(
      onRefresh: notifier.loadEntries,
      child: ListView.builder(
        padding: const EdgeInsets.all(12),
        itemCount: state.entries.length,
        itemBuilder: (context, index) {
          final entry = state.entries[index];
          return ListTile(
            title: Text(entry.taskTitle),
            subtitle: Text('${entry.date.toLocal()}'.split(' ').first),
            trailing: Text('${entry.hours}h'),
          );
        },
      ),
    );
  }

  Future<void> _showLogHoursDialog(
    BuildContext context,
    TimesheetsNotifier notifier,
  ) async {
    final hoursController = TextEditingController();
    final taskController = TextEditingController();
    final formKey = GlobalKey<FormState>();

    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return AlertDialog(
          title: const Text('Log Hours'),
          content: Form(
            key: formKey,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                TextFormField(
                  controller: taskController,
                  decoration: const InputDecoration(labelText: 'Task ID'),
                  validator: (v) =>
                      (v == null || v.trim().isEmpty) ? 'Required' : null,
                ),
                TextFormField(
                  controller: hoursController,
                  decoration: const InputDecoration(labelText: 'Hours'),
                  keyboardType: const TextInputType.numberWithOptions(decimal: true),
                  validator: (v) {
                    final parsed = double.tryParse(v ?? '');
                    if (parsed == null || parsed <= 0) return 'Enter valid hours';
                    return null;
                  },
                ),
              ],
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Cancel'),
            ),
            ElevatedButton(
              onPressed: () async {
                if (!(formKey.currentState?.validate() ?? false)) return;
                final draft = TimesheetEntry(
                  id: 'pending',
                  taskId: taskController.text.trim(),
                  taskTitle: taskController.text.trim(),
                  date: DateTime.now(),
                  hours: double.parse(hoursController.text),
                );
                Navigator.of(dialogContext).pop();
                await notifier.logHours(draft);
              },
              child: const Text('Save'),
            ),
          ],
        );
      },
    );
  }
}
