import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/approvals_repository.dart';
import '../models/approval.dart';

class ApprovalsState {
  final List<Approval> approvals;
  final bool isLoading;
  final String? errorMessage;
  final Set<String> respondingIds;

  const ApprovalsState({
    this.approvals = const [],
    this.isLoading = false,
    this.errorMessage,
    this.respondingIds = const {},
  });

  List<Approval> get pending =>
      approvals.where((a) => a.status == ApprovalStatus.pending).toList();

  ApprovalsState copyWith({
    List<Approval>? approvals,
    bool? isLoading,
    String? errorMessage,
    Set<String>? respondingIds,
    bool clearError = false,
  }) {
    return ApprovalsState(
      approvals: approvals ?? this.approvals,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
      respondingIds: respondingIds ?? this.respondingIds,
    );
  }
}

class ApprovalsNotifier extends StateNotifier<ApprovalsState> {
  final ApprovalsRepository _repository;

  ApprovalsNotifier(this._repository) : super(const ApprovalsState());

  Future<void> loadApprovals() async {
    state = state.copyWith(isLoading: true, clearError: true);
    final result = await _repository.fetchPendingApprovals();
    result.when(
      success: (approvals) {
        state = state.copyWith(approvals: approvals, isLoading: false, clearError: true);
      },
      failure: (message) {
        state = state.copyWith(isLoading: false, errorMessage: message);
      },
    );
  }

  Future<void> respond({required String approvalId, required bool approve}) async {
    state = state.copyWith(respondingIds: {...state.respondingIds, approvalId});
    final result = await _repository.respond(approvalId: approvalId, approve: approve);
    result.when(
      success: (updated) {
        final newApprovals = [
          for (final a in state.approvals)
            if (a.id == updated.id) updated else a,
        ];
        state = state.copyWith(
          approvals: newApprovals,
          respondingIds: {...state.respondingIds}..remove(approvalId),
          clearError: true,
        );
      },
      failure: (message) {
        state = state.copyWith(
          errorMessage: message,
          respondingIds: {...state.respondingIds}..remove(approvalId),
        );
      },
    );
  }
}

final approvalsProvider =
    StateNotifierProvider<ApprovalsNotifier, ApprovalsState>((ref) {
  return ApprovalsNotifier(ref.watch(approvalsRepositoryProvider));
});
