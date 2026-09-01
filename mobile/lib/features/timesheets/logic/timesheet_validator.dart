/// Client-side daily-cap guard for timesheet entries.
///
/// This is a UX guard only — the backend remains the source of truth and
/// will reject (or the actual persisted total may differ from) whatever the
/// client believes at submit time. Kept as a small pure-function module so
/// it can be unit tested without touching Riverpod, Dio, or widgets.
library;

/// Default maximum number of hours that can be logged against a single day
/// across all tasks.
const double kDefaultDailyCapHours = 16;

/// The outcome of validating a new timesheet entry against a day's existing
/// logged hours and the daily cap.
enum CapCheckStatus { underCap, atCap, overCap }

class CapCheckResult {
  final CapCheckStatus status;
  final double remainingCapacity;
  final double totalAfterEntry;

  const CapCheckResult({
    required this.status,
    required this.remainingCapacity,
    required this.totalAfterEntry,
  });

  bool get isAllowed => status != CapCheckStatus.overCap;
}

/// Returns the remaining capacity (in hours) for a day, given [existingHours]
/// already logged and a [cap] (defaults to [kDefaultDailyCapHours]).
///
/// A negative result means the day is already over the cap.
double remainingCapacity(double existingHours, {double cap = kDefaultDailyCapHours}) {
  return cap - existingHours;
}

/// Validates adding [newHours] on top of [existingHours] for a single day
/// against [cap]. Both boundary cases -- landing exactly on the cap, and
/// going over it -- are handled explicitly:
///   * totalAfterEntry <  cap  -> underCap
///   * totalAfterEntry == cap  -> atCap (still allowed)
///   * totalAfterEntry >  cap  -> overCap (rejected)
CapCheckResult validateDailyCap({
  required double existingHours,
  required double newHours,
  double cap = kDefaultDailyCapHours,
}) {
  final total = existingHours + newHours;
  final remaining = cap - total;

  CapCheckStatus status;
  if (total > cap) {
    status = CapCheckStatus.overCap;
  } else if (total == cap) {
    status = CapCheckStatus.atCap;
  } else {
    status = CapCheckStatus.underCap;
  }

  return CapCheckResult(
    status: status,
    remainingCapacity: remaining,
    totalAfterEntry: total,
  );
}
