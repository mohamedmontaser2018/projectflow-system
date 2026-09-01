import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../auth/token_storage.dart';

/// Default base URL for the ProjectFlow Spring Boot backend. This is
/// intentionally configurable (see [baseUrlProvider]) since the backend is
/// not expected to be running while the mobile app is being built/tested.
const String kDefaultBaseUrl = 'http://localhost:8080';

/// Holds the configured API base URL. Override this in tests or via a
/// settings screen to point at a different environment.
final baseUrlProvider = StateProvider<String>((ref) => kDefaultBaseUrl);

/// Provides a configured [Dio] instance with a JWT-attaching interceptor.
final dioProvider = Provider<Dio>((ref) {
  final baseUrl = ref.watch(baseUrlProvider);
  final tokenStorage = ref.watch(tokenStorageProvider);

  final dio = Dio(
    BaseOptions(
      baseUrl: baseUrl,
      connectTimeout: const Duration(seconds: 10),
      receiveTimeout: const Duration(seconds: 10),
      headers: {'Content-Type': 'application/json'},
    ),
  );

  dio.interceptors.add(
    InterceptorsWrapper(
      onRequest: (options, handler) async {
        final token = await tokenStorage.readAccessToken();
        if (token != null && token.isNotEmpty) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
      onError: (error, handler) async {
        // Placeholder for a future refresh-token flow: on a 401 we simply
        // clear the stored token so the app routes back to the login
        // screen instead of looping on an invalid token.
        if (error.response?.statusCode == 401) {
          await tokenStorage.clear();
        }
        handler.next(error);
      },
    ),
  );

  return dio;
});

/// Turns any thrown error from a Dio call into a human readable message.
String describeApiError(Object error) {
  if (error is DioException) {
    switch (error.type) {
      case DioExceptionType.connectionTimeout:
      case DioExceptionType.sendTimeout:
      case DioExceptionType.receiveTimeout:
        return 'The request timed out. Please check your connection and try again.';
      case DioExceptionType.connectionError:
        return 'Could not reach the server. Is the backend running?';
      case DioExceptionType.badResponse:
        final status = error.response?.statusCode;
        return 'Server returned an error (status $status).';
      case DioExceptionType.cancel:
        return 'Request was cancelled.';
      default:
        return 'Something went wrong: ${error.message}';
    }
  }
  return 'Unexpected error: $error';
}
