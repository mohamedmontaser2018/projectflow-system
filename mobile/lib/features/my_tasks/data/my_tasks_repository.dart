import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/api/api_result.dart';
import '../models/task.dart';

class MyTasksRepository {
  final Dio _dio;

  MyTasksRepository(this._dio);

  Future<ApiResult<List<Task>>> fetchMyTasks() async {
    try {
      final response = await _dio.get('/api/tasks/me');
      final list = response.data as List<dynamic>;
      final tasks = list
          .map((raw) => Task.fromJson(raw as Map<String, dynamic>))
          .toList();
      return ApiResult.success(tasks);
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }

  Future<ApiResult<Task>> updateProgress({
    required String taskId,
    required int percentageComplete,
    required TaskStatus status,
  }) async {
    try {
      final response = await _dio.patch(
        '/api/tasks/$taskId/progress',
        data: {
          'percentageComplete': percentageComplete,
          'status': status.apiValue,
        },
      );
      return ApiResult.success(Task.fromJson(response.data as Map<String, dynamic>));
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }
}

final myTasksRepositoryProvider = Provider<MyTasksRepository>((ref) {
  return MyTasksRepository(ref.watch(dioProvider));
});
