import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../providers/theme_settings_notifier.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<ThemeSettingsNotifier>();
    return Scaffold(
      appBar: AppBar(title: const Text('Settings')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          SwitchListTile(
            title: const Text('Dark mode'),
            value: settings.isDarkMode,
            onChanged: (value) => _changeTheme(context, value),
          ),
          const Divider(),
          Text('About', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          const Text('Recipe Book App v1.0'),
        ],
      ),
    );
  }

  Future<void> _changeTheme(BuildContext context, bool value) async {
    try {
      await context.read<ThemeSettingsNotifier>().setDarkMode(value);
    } catch (error) {
      if (!context.mounted) {
        return;
      }
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Unable to save theme setting: $error')),
      );
    }
  }
}
