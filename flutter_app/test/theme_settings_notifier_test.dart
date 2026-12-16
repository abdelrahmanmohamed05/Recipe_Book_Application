import 'package:flutter_test/flutter_test.dart';
import 'package:recipe_book_flutter/providers/theme_settings_notifier.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  setUp(() {
    SharedPreferences.setMockInitialValues({});
  });

  test('loads and persists dark mode preference', () async {
    final settings = ThemeSettingsNotifier();
    await settings.load();
    expect(settings.isDarkMode, isFalse);

    await settings.setDarkMode(true);
    expect(settings.isDarkMode, isTrue);

    final restored = ThemeSettingsNotifier();
    await restored.load();
    expect(restored.isDarkMode, isTrue);
  });
}
