import 'package:flutter_test/flutter_test.dart';
import 'package:projectflow_mobile/features/timesheets/logic/timesheet_validator.dart';

void main() {
  group('remainingCapacity', () {
    test('returns the difference between cap and existing hours', () {
      expect(remainingCapacity(10, cap: 16), 6);
    });

    test('returns zero when existing hours equal the cap', () {
      expect(remainingCapacity(16, cap: 16), 0);
    });

    test('returns a negative value when already over the cap', () {
      expect(remainingCapacity(18, cap: 16), -2);
    });
  });

  group('validateDailyCap', () {
    test('accepts an entry that stays under the cap', () {
      final result = validateDailyCap(existingHours: 4, newHours: 3, cap: 16);

      expect(result.status, CapCheckStatus.underCap);
      expect(result.isAllowed, isTrue);
      expect(result.totalAfterEntry, 7);
      expect(result.remainingCapacity, 9);
    });

    test('accepts an entry that lands exactly on the cap (boundary)', () {
      final result = validateDailyCap(existingHours: 10, newHours: 6, cap: 16);

      expect(result.status, CapCheckStatus.atCap);
      expect(result.isAllowed, isTrue);
      expect(result.totalAfterEntry, 16);
      expect(result.remainingCapacity, 0);
    });

    test('rejects an entry that pushes the day over the cap', () {
      final result = validateDailyCap(existingHours: 10, newHours: 7, cap: 16);

      expect(result.status, CapCheckStatus.overCap);
      expect(result.isAllowed, isFalse);
      expect(result.totalAfterEntry, 17);
      expect(result.remainingCapacity, -1);
    });

    test('rejects an entry that is only fractionally over the cap', () {
      final result = validateDailyCap(existingHours: 15.5, newHours: 1, cap: 16);

      expect(result.status, CapCheckStatus.overCap);
      expect(result.isAllowed, isFalse);
    });

    test('uses the default cap of 16 hours when none is supplied', () {
      final result = validateDailyCap(existingHours: 16, newHours: 0.01);

      expect(result.status, CapCheckStatus.overCap);
    });
  });
}
