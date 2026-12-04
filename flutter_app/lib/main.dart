import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'app_router.dart';
import 'data/database_helper.dart';
import 'data/recipe_repository.dart';
import 'data/sqlite_recipe_repository.dart';
import 'providers/recipe_list_notifier.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  final databaseHelper = DatabaseHelper();
  await databaseHelper.open();
  final repository = SqliteRecipeRepository(databaseHelper: databaseHelper);
  await repository.seedIfEmpty();

  runApp(MyApp(repository: repository));
}

class MyApp extends StatelessWidget {
  final RecipeRepository repository;

  const MyApp({super.key, required this.repository});

  @override
  Widget build(BuildContext context) {
    
    return MultiProvider(
      providers: [
        Provider<RecipeRepository>.value(value: repository),
        ChangeNotifierProvider(create: (_) => RecipeListNotifier(repository)),
      ],
      child: MaterialApp.router(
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
        themeMode: ThemeMode.system,
        routerConfig: appRouter,
      ),
    );
  }
}
