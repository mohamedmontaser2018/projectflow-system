import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/api/api_result.dart';
import '../models/approval.dart';

class ApprovalsRepository {
  final Dio _dio;

  ApprovalsRepository(this._dio);

  Future<ApiResult<List<Approval>>> fetchPendingApprovals() async {
    try {
      final response = await _dio.get('/api/approvals/pending');
      final list = response.data as List<dynamic>;
      final approvals = list
          .map((raw) => Approval.fromJson(raw as Map<String, dynamic>))
          .toList();
      return ApiResult.success(approvals);
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }

  Future<ApiResult<Approval>> respond({
    required String approvalId,
    required bool approve,
  }) async {
    try {
      final response = await _dio.post(
        '/api/approvals/$approvalId/${approve ? 'approve' : 'reject'}',
      );
      return ApiResult.success(
        Approval.fromJson(response.data as Map<String, dynamic>),
      );
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }
}

final approvalsRepositoryProvider = Provider<ApprovalsRepository>((ref) {
  return ApprovalsRepository(ref.watch(dioProvider));
});
