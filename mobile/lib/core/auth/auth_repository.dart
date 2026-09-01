import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api/api_client.dart';
import '../api/api_result.dart';
import 'current_user.dart';
import 'token_storage.dart';

/// Talks to the backend's authentication endpoints. Kept separate from
/// [AuthNotifier] so the network/storage concerns can be unit tested (or
/// swapped out) independently of Riverpod state transitions.
class AuthRepository {
  final Dio _dio;
  final TokenStorage _tokenStorage;

  AuthRepository(this._dio, this._tokenStorage);

  Future<ApiResult<CurrentUser>> login({
    required String email,
    required String password,
  }) async {
    try {
      final response = await _dio.post(
        '/api/auth/login',
        data: {'email': email, 'password': password},
      );
      final data = response.data as Map<String, dynamic>;
      final token = data['token'] as String? ?? data['accessToken'] as String?;
      if (token == null) {
        return const ApiResult.failure('Login response did not include a token.');
      }
      await _tokenStorage.saveAccessToken(token);
      final userJson = data['user'] as Map<String, dynamic>? ?? data;
      final user = CurrentUser.fromJson(userJson);
      await _tokenStorage.saveCurrentUserId(user.id);
      return ApiResult.success(user);
    } catch (e) {
      return ApiResult.failure(describeApiError(e));
    }
  }

  Future<void> logout() async {
    await _tokenStorage.clear();
  }

  Future<bool> hasStoredSession() async {
    final token = await _tokenStorage.readAccessToken();
    return token != null && token.isNotEmpty;
  }
}

final authRepositoryProvider = Provider<AuthRepository>((ref) {
  final dio = ref.watch(dioProvider);
  final tokenStorage = ref.watch(tokenStorageProvider);
  return AuthRepository(dio, tokenStorage);
});
