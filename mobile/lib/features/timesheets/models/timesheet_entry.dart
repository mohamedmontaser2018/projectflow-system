/// A single logged-hours entry against a task on a given day.
class TimesheetEntry {
  final String id;
  final String taskId;
  final String taskTitle;
  final DateTime date;
  final double hours;
  final String? note;

  const TimesheetEntry({
    required this.id,
    required this.taskId,
    required this.taskTitle,
    required this.date,
    required this.hours,
    this.note,
  });

  factory TimesheetEntry.fromJson(Map<String, dynamic> json) {
    return TimesheetEntry(
      id: json['id'].toString(),
      taskId: json['taskId'].toString(),
      taskTitle: json['taskTitle'] as String? ?? '',
      date: DateTime.parse(json['date'] as String),
      hours: (json['hours'] as num).toDouble(),
      note: json['note'] as String?,
    );
  }

  Map<String, dynamic> toJson() => {
        'taskId': taskId,
        'date': date.toIso8601String().split('T').first,
        'hours': hours,
        if (note != null) 'note': note,
      };
}

/// Returns true when [a] and [b] fall on the same calendar day.
bool isSameDay(DateTime a, DateTime b) {
  return a.year == b.year && a.month == b.month && a.day == b.day;
}
