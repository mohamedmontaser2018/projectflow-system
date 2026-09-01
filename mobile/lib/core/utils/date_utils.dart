/// Pure date helpers, kept dependency-free so they're trivial to unit test.
library;

/// Returns true when [endDate] is strictly before [today] (defaults to
/// `DateTime.now()`) and the item is not already in a completed state.
///
/// Compares by calendar day only, ignoring time-of-day, so a task due
/// "today" is never considered overdue.
bool isOverdue({
  required DateTime? endDate,
  required bool isCompleted,
  DateTime? today,
}) {
  if (endDate == null || isCompleted) return false;
  final now = today ?? DateTime.now();
  final endDay = DateTime(endDate.year, endDate.month, endDate.day);
  final todayDay = DateTime(now.year, now.month, now.day);
  return endDay.isBefore(todayDay);
}
