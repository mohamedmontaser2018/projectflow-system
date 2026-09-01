import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/my_tasks_repository.dart';
import '../logic/task_filtering.dart';
import '../models/task.dart';

class MyTasksState {
  final List<Task> tasks;
  final TaskFilter filter;
  final bool isLoading;
  final String? errorMessage;

  const MyTasksState({
    this.tasks = const [],
    this.filter = TaskFilter.all,
    this.isLoading = false,
    this.errorMessage,
  });

  /// The filtered + sorted list the screen should render.
  List<Task> get visibleTasks => filterAndSortTasks(tasks, filter);

  int get overdueCount => tasks.where((t) => t.isOverdue).length;

  MyTasksState copyWith({
    List<Task>? tasks,
    TaskFilter? filter,
    bool? isLoading,
    String? errorMessage,
    bool clearError = false,
  }) {
    return MyTasksState(
      tasks: tasks ?? this.tasks,
      filter: filter ?? this.filter,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
    );
  }
}

class MyTasksNotifier extends StateNotifier<MyTasksState> {
  final MyTasksRepository _repository;

  MyTasksNotifier(this._repository) : super(const MyTasksState());

  Future<void> loadTasks() async {
    state = state.copyWith(isLoading: true, clearError: true);
    final result = await _repository.fetchMyTasks();
    result.when(
      success: (tasks) {
        state = state.copyWith(tasks: tasks, isLoading: false, clearError: true);
      },
      failure: (message) {
        state = state.copyWith(isLoading: false, errorMessage: message);
      },
    );
  }

  void setFilter(TaskFilter filter) {
    state = state.copyWith(filter: filter);
  }

  Future<void> updateProgress({
    required String taskId,
    required int percentageComplete,
    required TaskStatus status,
  }) async {
    final result = await _repository.updateProgress(
      taskId: taskId,
      percentageComplete: percentageComplete,
      status: status,
    );
    result.when(
      success: (updated) {
        final newTasks = [
          for (final t in state.tasks)
            if (t.id == updated.id) updated else t,
        ];
        state = state.copyWith(tasks: newTasks, clearError: true);
      },
      failure: (message) {
        state = state.copyWith(errorMessage: message);
      },
    );
  }
}

final myTasksProvider = StateNotifierProvider<MyTasksNotifier, MyTasksState>((ref) {
  return MyTasksNotifier(ref.watch(myTasksRepositoryProvider));
});
