import 'package:flutter/material.dart';

/// Central theme definition for ProjectFlow. Kept as a couple of
/// `ThemeData` factories rather than a design-token system since the
/// mobile app only needs a light and dark variant.
class AppTheme {
  AppTheme._();

  static const Color primary = Color(0xFF2F5DFF);
  static const Color secondary = Color(0xFF00B894);
  static const Color danger = Color(0xFFE74C3C);
  static const Color warning = Color(0xFFF39C12);

  static ThemeData light() {
    final colorScheme = ColorScheme.fromSeed(
      seedColor: primary,
      brightness: Brightness.light,
    );
    return ThemeData(
      useMaterial3: true,
      colorScheme: colorScheme,
      appBarTheme: const AppBarTheme(centerTitle: false, elevation: 0),
      inputDecorationTheme: const InputDecorationTheme(
        border: OutlineInputBorder(),
      ),
    );
  }

  static ThemeData dark() {
    final colorScheme = ColorScheme.fromSeed(
      seedColor: primary,
      brightness: Brightness.dark,
    );
    return ThemeData(
      useMaterial3: true,
      colorScheme: colorScheme,
      appBarTheme: const AppBarTheme(centerTitle: false, elevation: 0),
      inputDecorationTheme: const InputDecorationTheme(
        border: OutlineInputBorder(),
      ),
    );
  }
}

/// Status colors shared by task/approval/timesheet chips.
Color statusColor(String status) {
  switch (status.toUpperCase()) {
    case 'DONE':
    case 'COMPLETED':
    case 'APPROVED':
      return AppTheme.secondary;
    case 'IN_PROGRESS':
    case 'PENDING':
      return AppTheme.warning;
    case 'BLOCKED':
    case 'REJECTED':
    case 'OVERDUE':
      return AppTheme.danger;
    default:
      return const Color(0xFF7F8C8D);
  }
}
