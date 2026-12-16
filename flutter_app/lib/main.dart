import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'app_router.dart';
import 'data/database_helper.dart';
import 'data/recipe_repository.dart';
import 'data/sqlite_recipe_repository.dart';
import 'providers/recipe_list_notifier.dart';
import 'providers/theme_settings_notifier.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  final databaseHelper = DatabaseHelper();
  await databaseHelper.open();
  final repository = SqliteRecipeRepository(databaseHelper: databaseHelper);
  await repository.seedIfEmpty();
  final themeSettings = ThemeSettingsNotifier();
  await themeSettings.load();

  runApp(MyApp(repository: repository, themeSettings: themeSettings));
}

class MyApp extends StatelessWidget {
  final RecipeRepository repository;
  final ThemeSettingsNotifier themeSettings;

  const MyApp({
    super.key,
    required this.repository,
    required this.themeSettings,
  });

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        Provider<RecipeRepository>.value(value: repository),
        ChangeNotifierProvider(create: (_) => RecipeListNotifier(repository)),
        ChangeNotifierProvider<ThemeSettingsNotifier>.value(
          value: themeSettings,
        ),
      ],
      child: Consumer<ThemeSettingsNotifier>(
        builder: (context, settings, _) => MaterialApp.router(
          debugShowCheckedModeBanner: false,
          title: 'Recipe Book',
          theme: ThemeData(
            useMaterial3: true,
            colorScheme: ColorScheme.fromSeed(seedColor: Colors.deepOrange),
          ),
          darkTheme: ThemeData(
            useMaterial3: true,
            colorScheme: ColorScheme.fromSeed(
              seedColor: Colors.deepOrange,
              brightness: Brightness.dark,
            ),
          ),
          themeMode: settings.isDarkMode ? ThemeMode.dark : ThemeMode.light,
          routerConfig: appRouter,
        ),
      ),
    );
  }
}
