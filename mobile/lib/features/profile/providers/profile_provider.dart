import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/auth/auth_provider.dart';
import '../../../core/auth/current_user.dart';

/// Thin read-only view over the global auth state, exposed under the
/// profile feature so the profile screen doesn't need to know about
/// core/auth internals directly.
final currentUserProvider = Provider<CurrentUser?>((ref) {
  return ref.watch(authNotifierProvider).user;
});

/// Logout action, delegated to the shared [authNotifierProvider].
final logoutActionProvider = Provider<Future<void> Function()>((ref) {
  return () => ref.read(authNotifierProvider.notifier).logout();
});
