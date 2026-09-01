import '../models/task.dart';

enum TaskFilter { all, todo, inProgress, blocked, done, overdue }

extension TaskFilterLabel on TaskFilter {
  String get label {
    switch (this) {
      case TaskFilter.all:
        return 'All';
      case TaskFilter.todo:
        return 'To Do';
      case TaskFilter.inProgress:
        return 'In Progress';
      case TaskFilter.blocked:
        return 'Blocked';
      case TaskFilter.done:
        return 'Done';
      case TaskFilter.overdue:
        return 'Overdue';
    }
  }
}

/// Pure function: applies [filter] to [tasks] and returns them sorted with
/// overdue tasks first, then by soonest end date. Kept dependency-free
/// (no Riverpod) so it is trivial to unit test in isolation from the
/// provider machinery.
List<Task> filterAndSortTasks(List<Task> tasks, TaskFilter filter) {
  Iterable<Task> filtered = tasks;
  switch (filter) {
    case TaskFilter.all:
      break;
    case TaskFilter.todo:
      filtered = tasks.where((t) => t.status == TaskStatus.todo);
      break;
    case TaskFilter.inProgress:
      filtered = tasks.where((t) => t.status == TaskStatus.inProgress);
      break;
    case TaskFilter.blocked:
      filtered = tasks.where((t) => t.status == TaskStatus.blocked);
      break;
    case TaskFilter.done:
      filtered = tasks.where((t) => t.status == TaskStatus.done);
      break;
    case TaskFilter.overdue:
      filtered = tasks.where((t) => t.isOverdue);
      break;
  }

  final result = filtered.toList();
  result.sort((a, b) {
    if (a.isOverdue != b.isOverdue) {
      return a.isOverdue ? -1 : 1;
    }
    if (a.endDate == null && b.endDate == null) return 0;
    if (a.endDate == null) return 1;
    if (b.endDate == null) return -1;
    return a.endDate!.compareTo(b.endDate!);
  });
  return result;
}
