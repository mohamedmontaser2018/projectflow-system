import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/timesheets_repository.dart';
import '../logic/timesheet_validator.dart';
import '../models/timesheet_entry.dart';

class TimesheetsState {
  final List<TimesheetEntry> entries;
  final bool isLoading;
  final String? errorMessage;
  final String? capWarning;

  const TimesheetsState({
    this.entries = const [],
    this.isLoading = false,
    this.errorMessage,
    this.capWarning,
  });

  double hoursLoggedOn(DateTime date) {
    return entries
        .where((e) => isSameDay(e.date, date))
        .fold<double>(0, (sum, e) => sum + e.hours);
  }

  TimesheetsState copyWith({
    List<TimesheetEntry>? entries,
    bool? isLoading,
    String? errorMessage,
    String? capWarning,
    bool clearError = false,
    bool clearCapWarning = false,
  }) {
    return TimesheetsState(
      entries: entries ?? this.entries,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
      capWarning: clearCapWarning ? null : (capWarning ?? this.capWarning),
    );
  }
}

class TimesheetsNotifier extends StateNotifier<TimesheetsState> {
  final TimesheetsRepository _repository;
  final double dailyCap;

  TimesheetsNotifier(this._repository, {this.dailyCap = kDefaultDailyCapHours})
      : super(const TimesheetsState());

  Future<void> loadEntries() async {
    state = state.copyWith(isLoading: true, clearError: true);
    final result = await _repository.fetchMyEntries();
    result.when(
      success: (entries) {
        state = state.copyWith(entries: entries, isLoading: false, clearError: true);
      },
      failure: (message) {
        state = state.copyWith(isLoading: false, errorMessage: message);
      },
    );
  }

  /// Checks the daily cap client-side, then submits the entry if allowed.
  /// Returns the [CapCheckResult] so the UI can show a warning/blocking
  /// message; when the cap is exceeded no network call is made.
  Future<CapCheckResult> logHours(TimesheetEntry draft) async {
    final existing = state.hoursLoggedOn(draft.date);
    final check = validateDailyCap(
      existingHours: existing,
      newHours: draft.hours,
      cap: dailyCap,
    );

    if (!check.isAllowed) {
      state = state.copyWith(
        capWarning:
            'Logging ${draft.hours}h would exceed the $dailyCap h daily cap '
            '(already logged ${existing}h today).',
      );
      return check;
    }

    state = state.copyWith(clearCapWarning: true, clearError: true);
    final result = await _repository.logHours(draft);
    result.when(
      success: (saved) {
        state = state.copyWith(entries: [...state.entries, saved], clearError: true);
      },
      failure: (message) {
        state = state.copyWith(errorMessage: message);
      },
    );
    return check;
  }
}

final timesheetsProvider =
    StateNotifierProvider<TimesheetsNotifier, TimesheetsState>((ref) {
  return TimesheetsNotifier(ref.watch(timesheetsRepositoryProvider));
});
