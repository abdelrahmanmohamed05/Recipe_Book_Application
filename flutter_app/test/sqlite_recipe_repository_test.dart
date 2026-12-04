import 'package:flutter_test/flutter_test.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

import 'package:recipe_book_flutter/data/database_helper.dart';
import 'package:recipe_book_flutter/data/sqlite_recipe_repository.dart';

void main() {
  late SqliteRecipeRepository repository;

  setUpAll(() {
    sqfliteFfiInit();
    databaseFactory = databaseFactoryFfi;
  });

  setUp(() {
    repository = SqliteRecipeRepository(
      databaseHelper: DatabaseHelper(databasePath: ':memory:'),
    );
  });

  test('seedIfEmpty adds 3 recipes', () async {
    await repository.seedIfEmpty();

    final recipes = await repository.watchAll().first;

    expect(recipes, hasLength(3));
  });

  test('calling seedIfEmpty twice does not add more recipes', () async {
    await repository.seedIfEmpty();
    await repository.seedIfEmpty();

    final recipes = await repository.watchAll().first;

    expect(recipes, hasLength(3));
  });

  test('toggleFavorite makes watchAll emit the changed value', () async {
    await repository.seedIfEmpty();

    final initial = await repository.watchAll().first;
    expect(initial.first.recipe.isFavorite, isFalse);

    final changedFuture = repository.watchAll().firstWhere(
      (recipes) => recipes.first.recipe.isFavorite,
    );
    await repository.toggleFavorite(initial.first.recipe.id);
    final changed = await changedFuture;

    expect(changed.first.recipe.isFavorite, isTrue);
  });

  test('deleteRecipe also removes ingredients and steps', () async {
    await repository.seedIfEmpty();

    final recipes = await repository.watchAll().first;
    final recipe = recipes.first;
    expect(recipe.ingredients, isNotEmpty);
    expect(recipe.steps, isNotEmpty);

    await repository.deleteRecipe(recipe.recipe);

    final remaining = await repository.watchAll().first;
    expect(
      remaining.any((item) => item.recipe.id == recipe.recipe.id),
      isFalse,
    );

    final db = await repository.databaseHelper.open();
    expect(
      await db.query(
        'ingredients',
        where: 'recipeId = ?',
        whereArgs: [recipe.recipe.id],
      ),
      isEmpty,
    );
    expect(
      await db.query(
        'steps',
        where: 'recipeId = ?',
        whereArgs: [recipe.recipe.id],
      ),
      isEmpty,
    );
  });
}
