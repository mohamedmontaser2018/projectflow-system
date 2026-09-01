import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/api/api_client.dart';
import '../../../core/api/api_result.dart';
import '../models/timesheet_entry.dart';

class TimesheetsRepository {
  final Dio _dio;

  TimesheetsRepository(this._dio);

  Future<ApiResult<List<TimesheetEntry>>> fetchMyEntries() async {
    try {
      final response = await _dio.get('/api/timesheets/me');
      final list = response.data as List<dynamic>;
      final entries = list
          .map((raw) => TimesheetEntry.fromJson(raw as Map<String, dynamic>))
          .toList();
      return ApiResult.success(entries);
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }

  Future<ApiResult<TimesheetEntry>> logHours(TimesheetEntry draft) async {
    try {
      final response = await _dio.post('/api/timesheets', data: draft.toJson());
      return ApiResult.success(
        TimesheetEntry.fromJson(response.data as Map<String, dynamic>),
      );
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }
}

final timesheetsRepositoryProvider = Provider<TimesheetsRepository>((ref) {
  return TimesheetsRepository(ref.watch(dioProvider));
});
