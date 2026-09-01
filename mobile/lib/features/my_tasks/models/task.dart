import '../../../core/utils/date_utils.dart' as date_utils;

enum TaskStatus { todo, inProgress, blocked, done }

TaskStatus taskStatusFromString(String raw) {
  switch (raw.toUpperCase()) {
    case 'IN_PROGRESS':
      return TaskStatus.inProgress;
    case 'BLOCKED':
      return TaskStatus.blocked;
    case 'DONE':
    case 'COMPLETED':
      return TaskStatus.done;
    default:
      return TaskStatus.todo;
  }
}

extension TaskStatusLabel on TaskStatus {
  String get label {
    switch (this) {
      case TaskStatus.todo:
        return 'To Do';
      case TaskStatus.inProgress:
        return 'In Progress';
      case TaskStatus.blocked:
        return 'Blocked';
      case TaskStatus.done:
        return 'Done';
    }
  }

  String get apiValue {
    switch (this) {
      case TaskStatus.todo:
        return 'TODO';
      case TaskStatus.inProgress:
        return 'IN_PROGRESS';
      case TaskStatus.blocked:
        return 'BLOCKED';
      case TaskStatus.done:
        return 'DONE';
    }
  }
}

/// A task assigned to the current user, as shown in the My Tasks list.
class Task {
  final String id;
  final String title;
  final String projectName;
  final TaskStatus status;
  final int percentageComplete;
  final DateTime? endDate;

  const Task({
    required this.id,
    required this.title,
    required this.projectName,
    required this.status,
    required this.percentageComplete,
    this.endDate,
  });

  bool get isOverdue => date_utils.isOverdue(
        endDate: endDate,
        isCompleted: status == TaskStatus.done,
      );

  factory Task.fromJson(Map<String, dynamic> json) {
    return Task(
      id: json['id'].toString(),
      title: json['title'] as String? ?? json['name'] as String? ?? '',
      projectName: json['projectName'] as String? ?? '',
      status: taskStatusFromString(json['status'] as String? ?? 'TODO'),
      percentageComplete: (json['percentageComplete'] as num?)?.toInt() ?? 0,
      endDate: json['endDate'] != null
          ? DateTime.tryParse(json['endDate'] as String)
          : null,
    );
  }

  Task copyWith({
    TaskStatus? status,
    int? percentageComplete,
  }) {
    return Task(
      id: id,
      title: title,
      projectName: projectName,
      status: status ?? this.status,
      percentageComplete: percentageComplete ?? this.percentageComplete,
      endDate: endDate,
    );
  }
}
