import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// Persists the JWT access token on-device using shared_preferences.
///
/// This is intentionally simple ("keep it light" per the project's mobile
/// scope) rather than a full secure-storage/offline-sync layer.
class TokenStorage {
  static const _accessTokenKey = 'projectflow.access_token';
  static const _currentUserIdKey = 'projectflow.current_user_id';

  Future<String?> readAccessToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_accessTokenKey);
  }

  Future<void> saveAccessToken(String token) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_accessTokenKey, token);
  }

  Future<void> saveCurrentUserId(String userId) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_currentUserIdKey, userId);
  }

  Future<String?> readCurrentUserId() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_currentUserIdKey);
  }

  Future<void> clear() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_accessTokenKey);
    await prefs.remove(_currentUserIdKey);
  }
}

final tokenStorageProvider = Provider<TokenStorage>((ref) => TokenStorage());
