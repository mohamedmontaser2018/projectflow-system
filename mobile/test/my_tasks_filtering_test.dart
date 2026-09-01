import 'package:flutter_test/flutter_test.dart';
import 'package:projectflow_mobile/core/utils/date_utils.dart';
import 'package:projectflow_mobile/features/my_tasks/logic/task_filtering.dart';
import 'package:projectflow_mobile/features/my_tasks/models/task.dart';

Task _task({
  required String id,
  required TaskStatus status,
  DateTime? endDate,
}) {
  return Task(
    id: id,
    title: 'Task $id',
    projectName: 'Project X',
    status: status,
    percentageComplete: status == TaskStatus.done ? 100 : 40,
    endDate: endDate,
  );
}

void main() {
  group('isOverdue', () {
    final today = DateTime(2026, 9, 1);

    test('is true when the end date is before today and not completed', () {
      final result = isOverdue(
        endDate: DateTime(2026, 8, 30),
        isCompleted: false,
        today: today,
      );
      expect(result, isTrue);
    });

    test('is false for a task due today (boundary)', () {
      final result = isOverdue(
        endDate: DateTime(2026, 9, 1),
        isCompleted: false,
        today: today,
      );
      expect(result, isFalse);
    });

    test('is false when the task is already completed', () {
      final result = isOverdue(
        endDate: DateTime(2026, 8, 1),
        isCompleted: true,
        today: today,
      );
      expect(result, isFalse);
    });

    test('is false when there is no end date', () {
      final result = isOverdue(endDate: null, isCompleted: false, today: today);
      expect(result, isFalse);
    });
  });

  group('filterAndSortTasks', () {
    final tasks = [
      _task(id: 'todo-1', status: TaskStatus.todo, endDate: DateTime(2099, 1, 10)),
      _task(id: 'in-progress-1', status: TaskStatus.inProgress, endDate: DateTime(2099, 1, 5)),
      _task(id: 'blocked-1', status: TaskStatus.blocked, endDate: DateTime(2099, 1, 20)),
      _task(id: 'done-1', status: TaskStatus.done, endDate: DateTime(2020, 1, 1)),
    ];

    test('TaskFilter.all returns every task', () {
      final result = filterAndSortTasks(tasks, TaskFilter.all);
      expect(result.length, 4);
    });

    test('filters down to a single status', () {
      final result = filterAndSortTasks(tasks, TaskFilter.inProgress);
      expect(result.map((t) => t.id), ['in-progress-1']);
    });

    test('sorts non-overdue tasks by soonest end date first', () {
      final result = filterAndSortTasks(tasks, TaskFilter.all);
      // done-1 has an end date in 2020 but is completed, so it is not
      // overdue and should sort by date like the rest: in-progress-1 (Jan 5)
      // before todo-1 (Jan 10) before blocked-1 (Jan 20).
      final ids = result.map((t) => t.id).toList();
      expect(ids.indexOf('in-progress-1'), lessThan(ids.indexOf('todo-1')));
      expect(ids.indexOf('todo-1'), lessThan(ids.indexOf('blocked-1')));
    });

    test('TaskFilter.overdue only returns overdue, incomplete tasks', () {
      final withOverdue = [
        ...tasks,
        _task(id: 'overdue-1', status: TaskStatus.todo, endDate: DateTime(2020, 5, 1)),
      ];
      final result = filterAndSortTasks(withOverdue, TaskFilter.overdue);
      expect(result.map((t) => t.id), ['overdue-1']);
    });

    test('overdue tasks are sorted ahead of non-overdue ones in TaskFilter.all', () {
      final withOverdue = [
        ...tasks,
        _task(id: 'overdue-1', status: TaskStatus.todo, endDate: DateTime(2020, 5, 1)),
      ];
      final result = filterAndSortTasks(withOverdue, TaskFilter.all);
      expect(result.first.id, 'overdue-1');
    });
  });
}
