import 'package:flutter_test/flutter_test.dart';
import 'package:recipe_book_flutter/screens/add_edit/recipe_form_validation.dart';

void main() {
  group('validateRequiredText', () {
    test('rejects empty and whitespace-only values', () {
      expect(validateRequiredText(null), 'Required');
      expect(validateRequiredText('  '), 'Required');
    });

    test('accepts non-empty text', () {
      expect(validateRequiredText('Koshari'), isNull);
    });
  });

  group('validatePositiveInteger', () {
    test('rejects non-numeric, zero, and negative values', () {
      expect(validatePositiveInteger('abc'), isNotNull);
      expect(validatePositiveInteger('0'), isNotNull);
      expect(validatePositiveInteger('-2'), isNotNull);
    });

    test('accepts a positive integer', () {
      expect(validatePositiveInteger('15'), isNull);
    });
  });
}
