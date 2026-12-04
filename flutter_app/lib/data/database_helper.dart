import 'package:path/path.dart' as path;
import 'package:sqflite/sqflite.dart';

class DatabaseHelper {
  final String? databasePath;
  Database? _database;

  DatabaseHelper({this.databasePath});

  Future<Database> open() async {
    if (_database != null) {
      return _database!;
    }

    final resolvedPath =
        databasePath ?? path.join(await getDatabasesPath(), 'recipe_book.db');

    _database = await openDatabase(
      resolvedPath,
      version: 1,
      onConfigure: (db) async {
        // Required so deleting a recipe also removes its related records.
        await db.execute('PRAGMA foreign_keys = ON');
      },
      onCreate: (db, version) async {
        await db.execute('''
          CREATE TABLE recipes(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT,
            description TEXT,
            category TEXT,
            prepTimeMinutes INTEGER,
            servings INTEGER,
            isFavorite INTEGER DEFAULT 0
          )
        ''');
        await db.execute('''
          CREATE TABLE ingredients(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            recipeId INTEGER,
            name TEXT,
            quantity TEXT,
            FOREIGN KEY(recipeId) REFERENCES recipes(id) ON DELETE CASCADE
          )
        ''');
        await db.execute('''
          CREATE TABLE steps(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            recipeId INTEGER,
            stepNumber INTEGER,
            instruction TEXT,
            FOREIGN KEY(recipeId) REFERENCES recipes(id) ON DELETE CASCADE
          )
        ''');
      },
    );
    return _database!;
  }
}
