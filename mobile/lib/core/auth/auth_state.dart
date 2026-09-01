import 'current_user.dart';

enum AuthStatus { unknown, authenticated, unauthenticated }

/// Global authentication state shared across the whole app: whether we have
/// a valid session, who the current user is, and whether we're in the
/// middle of checking/loading that state on app start.
class AuthState {
  final AuthStatus status;
  final CurrentUser? user;
  final bool isLoading;
  final String? errorMessage;

  const AuthState({
    this.status = AuthStatus.unknown,
    this.user,
    this.isLoading = false,
    this.errorMessage,
  });

  bool get isAuthenticated => status == AuthStatus.authenticated;

  AuthState copyWith({
    AuthStatus? status,
    CurrentUser? user,
    bool? isLoading,
    String? errorMessage,
    bool clearError = false,
  }) {
    return AuthState(
      status: status ?? this.status,
      user: user ?? this.user,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: clearError ? null : (errorMessage ?? this.errorMessage),
    );
  }
}
