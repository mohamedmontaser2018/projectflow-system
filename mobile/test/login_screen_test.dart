import 'dart:typed_data';

import 'package:dio/dio.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:projectflow_mobile/core/api/api_client.dart';
import 'package:projectflow_mobile/core/auth/token_storage.dart';
import 'package:projectflow_mobile/features/authentication/screens/login_screen.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// A no-op adapter so any accidental Dio call in this test resolves
/// instantly (as a connection error) instead of trying to hit the network,
/// which is never available in CI/test runs for this app.
class _RejectingAdapter implements HttpClientAdapter {
  @override
  void close({bool force = false}) {}

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? requestStream,
    Future<void>? cancelFuture,
  ) {
    throw DioException.connectionError(
      requestOptions: options,
      reason: 'No network in tests',
    );
  }
}

void main() {
  setUp(() {
    // Ensure shared_preferences (used indirectly by token storage) doesn't
    // touch platform channels in the widget test environment.
    SharedPreferences.setMockInitialValues({});
  });

  testWidgets('LoginScreen renders email/password fields and a submit button', (
    tester,
  ) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          tokenStorageProvider.overrideWithValue(TokenStorage()),
          dioProvider.overrideWith((ref) {
            final dio = Dio(BaseOptions(baseUrl: kDefaultBaseUrl));
            dio.httpClientAdapter = _RejectingAdapter();
            return dio;
          }),
        ],
        child: const MaterialApp(home: LoginScreen()),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Sign in'), findsOneWidget);
    expect(find.byKey(const Key('login_email_field')), findsOneWidget);
    expect(find.byKey(const Key('login_password_field')), findsOneWidget);
    expect(find.byKey(const Key('login_submit_button')), findsOneWidget);
    expect(find.text('Log In'), findsOneWidget);
  });

  testWidgets('LoginScreen shows validation errors for empty submission', (
    tester,
  ) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          tokenStorageProvider.overrideWithValue(TokenStorage()),
          dioProvider.overrideWith((ref) {
            final dio = Dio(BaseOptions(baseUrl: kDefaultBaseUrl));
            dio.httpClientAdapter = _RejectingAdapter();
            return dio;
          }),
        ],
        child: const MaterialApp(home: LoginScreen()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.byKey(const Key('login_submit_button')));
    await tester.pumpAndSettle();

    expect(find.text('Email is required'), findsOneWidget);
    expect(find.text('Password is required'), findsOneWidget);
  });
}
