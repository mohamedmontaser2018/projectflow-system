import 'package:flutter/material.dart';

import '../models/task.dart';

class UpdateProgressResult {
  final int percentageComplete;
  final TaskStatus status;

  const UpdateProgressResult({
    required this.percentageComplete,
    required this.status,
  });
}

/// Bottom sheet used by the "Update Progress" action on a task card.
class UpdateProgressSheet extends StatefulWidget {
  final Task task;

  const UpdateProgressSheet({super.key, required this.task});

  @override
  State<UpdateProgressSheet> createState() => _UpdateProgressSheetState();
}

class _UpdateProgressSheetState extends State<UpdateProgressSheet> {
  late double _percentage = widget.task.percentageComplete.toDouble();
  late TaskStatus _status = widget.task.status;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.only(
        left: 16,
        right: 16,
        top: 16,
        bottom: MediaQuery.of(context).viewInsets.bottom + 16,
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('Update Progress', style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 8),
          Text(widget.task.title, style: Theme.of(context).textTheme.bodyMedium),
          const SizedBox(height: 16),
          Text('${_percentage.round()}% complete'),
          Slider(
            value: _percentage,
            min: 0,
            max: 100,
            divisions: 20,
            label: '${_percentage.round()}%',
            onChanged: (value) => setState(() => _percentage = value),
          ),
          const SizedBox(height: 8),
          DropdownButtonFormField<TaskStatus>(
            value: _status,
            decoration: const InputDecoration(labelText: 'Status'),
            items: [
              for (final status in TaskStatus.values)
                DropdownMenuItem(value: status, child: Text(status.label)),
            ],
            onChanged: (value) {
              if (value != null) setState(() => _status = value);
            },
          ),
          const SizedBox(height: 16),
          SizedBox(
            width: double.infinity,
            child: ElevatedButton(
              onPressed: () => Navigator.of(context).pop(
                UpdateProgressResult(
                  percentageComplete: _percentage.round(),
                  status: _status,
                ),
              ),
              child: const Text('Save'),
            ),
          ),
        ],
      ),
    );
  }
}
