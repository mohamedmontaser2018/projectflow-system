import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../features/approvals/screens/approvals_screen.dart';
import '../../features/authentication/screens/login_screen.dart';
import '../../features/my_tasks/screens/my_tasks_screen.dart';
import '../../features/profile/screens/profile_screen.dart';
import '../../features/timesheets/screens/timesheets_screen.dart';
import '../auth/auth_provider.dart';
import '../auth/auth_state.dart';
import 'app_shell.dart';

/// Notifies [GoRouter] whenever [AuthState.status] changes so redirects are
/// re-evaluated (e.g. after a successful login or an explicit logout).
class _AuthRefreshListenable extends ChangeNotifier {
  _AuthRefreshListenable(Ref ref) {
    ref.listen<AuthState>(authNotifierProvider, (previous, next) {
      if (previous?.status != next.status) {
        notifyListeners();
      }
    });
  }
}

final appRouterProvider = Provider<GoRouter>((ref) {
  final refreshListenable = _AuthRefreshListenable(ref);

  return GoRouter(
    initialLocation: '/tasks',
    refreshListenable: refreshListenable,
    redirect: (context, state) {
      final authStatus = ref.read(authNotifierProvider).status;
      final isLoggingIn = state.matchedLocation == '/login';

      if (authStatus == AuthStatus.unknown) {
        // Still restoring the session; don't redirect yet.
        return null;
      }
      if (authStatus != AuthStatus.authenticated && !isLoggingIn) {
        return '/login';
      }
      if (authStatus == AuthStatus.authenticated && isLoggingIn) {
        return '/tasks';
      }
      return null;
    },
    routes: [
      GoRoute(path: '/login', builder: (context, state) => const LoginScreen()),
      ShellRoute(
        builder: (context, state, child) => AppShell(child: child),
        routes: [
          GoRoute(path: '/tasks', builder: (context, state) => const MyTasksScreen()),
          GoRoute(
            path: '/timesheets',
            builder: (context, state) => const TimesheetsScreen(),
          ),
          GoRoute(
            path: '/approvals',
            builder: (context, state) => const ApprovalsScreen(),
          ),
          GoRoute(path: '/profile', builder: (context, state) => const ProfileScreen()),
        ],
      ),
    ],
  );
});
