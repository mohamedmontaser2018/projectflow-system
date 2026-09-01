import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

/// A deliberately lightweight local persistence layer. Rather than pulling
/// in sqflite for a handful of simple lists, we cache the last-known JSON
/// payload for each feature (tasks, timesheets, approvals) so the app has
/// something to show offline, plus a queue of pending writes (e.g. a
/// progress update or timesheet entry made while offline) to replay once
/// connectivity returns.
class LocalCache {
  static const _queuePrefix = 'projectflow.pending_queue.';
  static const _snapshotPrefix = 'projectflow.snapshot.';

  Future<void> saveSnapshot(String key, String jsonPayload) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('$_snapshotPrefix$key', jsonPayload);
  }

  Future<String?> readSnapshot(String key) async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString('$_snapshotPrefix$key');
  }

  /// Queues an arbitrary write (e.g. a progress update) so it can be
  /// retried later if it fails while offline.
  Future<void> enqueuePending(String key, Map<String, dynamic> payload) async {
    final prefs = await SharedPreferences.getInstance();
    final existing = prefs.getStringList('$_queuePrefix$key') ?? <String>[];
    existing.add(jsonEncode(payload));
    await prefs.setStringList('$_queuePrefix$key', existing);
  }

  Future<List<Map<String, dynamic>>> readPending(String key) async {
    final prefs = await SharedPreferences.getInstance();
    final existing = prefs.getStringList('$_queuePrefix$key') ?? <String>[];
    return existing
        .map((raw) => jsonDecode(raw) as Map<String, dynamic>)
        .toList(growable: false);
  }

  Future<void> clearPending(String key) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove('$_queuePrefix$key');
  }
}

final localCacheProvider = Provider<LocalCache>((ref) => LocalCache());
