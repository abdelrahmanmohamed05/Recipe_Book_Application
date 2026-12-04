import 'dart:async';

import 'package:sqflite/sqflite.dart';

import '../models/ingredient.dart';
import '../models/recipe.dart';
import '../models/recipe_with_details.dart';
import '../models/step.dart';
import 'database_helper.dart';
import 'recipe_repository.dart';

Recipe _recipeFromRow(Map<String, Object?> row) {
  return Recipe(
    id: row['id'] as int,
    title: row['title'] as String,
    description: row['description'] as String,
    category: row['category'] as String,
    prepTimeMinutes: row['prepTimeMinutes'] as int,
    servings: row['servings'] as int,
    isFavorite: (row['isFavorite'] as int) == 1,
  );
}

Map<String, Object?> _recipeToRow(Recipe recipe) {
  return {
    'title': recipe.title,
    'description': recipe.description,
    'category': recipe.category,
    'prepTimeMinutes': recipe.prepTimeMinutes,
    'servings': recipe.servings,
    'isFavorite': recipe.isFavorite ? 1 : 0,
  };
}

Ingredient _ingredientFromRow(Map<String, Object?> row) {
  return Ingredient(
    id: row['id'] as int,
    recipeId: row['recipeId'] as int,
    name: row['name'] as String,
    quantity: row['quantity'] as String,
  );
}

Map<String, Object?> _ingredientToRow(int recipeId, Ingredient ingredient) {
  return {
    'recipeId': recipeId,
    'name': ingredient.name,
    'quantity': ingredient.quantity,
  };
}

Step _stepFromRow(Map<String, Object?> row) {
  return Step(
    id: row['id'] as int,
    recipeId: row['recipeId'] as int,
    stepNumber: row['stepNumber'] as int,
    instruction: row['instruction'] as String,
  );
}

Map<String, Object?> _stepToRow(int recipeId, Step step) {
  return {
    'recipeId': recipeId,
    'stepNumber': step.stepNumber,
    'instruction': step.instruction,
  };
}

class SqliteRecipeRepository implements RecipeRepository {
  final DatabaseHelper databaseHelper;
  final StreamController<void> _changes = StreamController<void>.broadcast();

  Database? _database;

  SqliteRecipeRepository({required this.databaseHelper});

  Future<Database> get _db async {
    return _database ??= await databaseHelper.open();
  }

  Future<List<RecipeWithDetails>> _loadAll() async {
    final db = await _db;
    final recipeRows = await db.query('recipes');
    return _loadDetails(db, recipeRows);
  }

  Future<List<RecipeWithDetails>> _loadDetails(
    Database db,
    List<Map<String, Object?>> recipeRows,
  ) async {
    final result = <RecipeWithDetails>[];

    for (final row in recipeRows) {
      final recipe = _recipeFromRow(row);
      final ingredientRows = await db.query(
        'ingredients',
        where: 'recipeId = ?',
        whereArgs: [recipe.id],
        orderBy: 'id ASC',
      );
      final stepRows = await db.query(
        'steps',
        where: 'recipeId = ?',
        whereArgs: [recipe.id],
        orderBy: 'stepNumber ASC',
      );

      result.add(
        RecipeWithDetails(
          recipe: recipe,
          ingredients: ingredientRows.map(_ingredientFromRow).toList(),
          steps: stepRows.map(_stepFromRow).toList(),
        ),
      );
    }

    return result;
  }

  void _notify() {
    // Live queries are unavailable, so all listeners refresh from the database.
    _changes.add(null);
  }

  @override
  Stream<List<RecipeWithDetails>> watchAll() async* {
    yield await _loadAll();
    yield* _changes.stream.asyncMap((_) => _loadAll());
  }

  @override
  Stream<RecipeWithDetails?> watchRecipe(int id) async* {
    yield await _loadRecipe(id);
    yield* _changes.stream.asyncMap((_) => _loadRecipe(id));
  }

  Future<RecipeWithDetails?> _loadRecipe(int id) async {
    final db = await _db;
    final rows = await db.query(
      'recipes',
      where: 'id = ?',
      whereArgs: [id],
      limit: 1,
    );
    if (rows.isEmpty) {
      return null;
    }

    final details = await _loadDetails(db, rows);
    return details.single;
  }

  @override
  Future<int> addRecipe(
    Recipe recipe,
    List<Ingredient> ingredients,
    List<Step> steps,
  ) async {
    final db = await _db;
    final id = await db.transaction((txn) async {
      final recipeId = await txn.insert('recipes', _recipeToRow(recipe));
      for (final ingredient in ingredients) {
        await txn.insert('ingredients', _ingredientToRow(recipeId, ingredient));
      }
      for (final step in steps) {
        await txn.insert('steps', _stepToRow(recipeId, step));
      }
      return recipeId;
    });

    _notify();
    return id;
  }

  @override
  Future<void> updateRecipe(
    Recipe recipe,
    List<Ingredient> ingredients,
    List<Step> steps,
  ) async {
    final db = await _db;
    await db.transaction((txn) async {
      await txn.update(
        'recipes',
        _recipeToRow(recipe),
        where: 'id = ?',
        whereArgs: [recipe.id],
      );
      await txn.delete(
        'ingredients',
        where: 'recipeId = ?',
        whereArgs: [recipe.id],
      );
      await txn.delete('steps', where: 'recipeId = ?', whereArgs: [recipe.id]);
      for (final ingredient in ingredients) {
        await txn.insert(
          'ingredients',
          _ingredientToRow(recipe.id, ingredient),
        );
      }
      for (final step in steps) {
        await txn.insert('steps', _stepToRow(recipe.id, step));
      }
    });

    _notify();
  }

  @override
  Future<void> toggleFavorite(int id) async {
    final db = await _db;
    await db.rawUpdate(
      'UPDATE recipes '
      'SET isFavorite = CASE WHEN isFavorite = 1 THEN 0 ELSE 1 END '
      'WHERE id = ?',
      [id],
    );
    _notify();
  }

  @override
  Future<void> deleteRecipe(Recipe recipe) async {
    final db = await _db;
    await db.delete('recipes', where: 'id = ?', whereArgs: [recipe.id]);
    _notify();
  }

  @override
  Future<void> seedIfEmpty() async {
    final db = await _db;
    await db.transaction((txn) async {
      final count = Sqflite.firstIntValue(
        await txn.rawQuery('SELECT COUNT(*) FROM recipes'),
      );
      if (count != null && count > 0) {
        return;
      }

      final recipes = <Recipe>[
        const Recipe(
          id: 0,
          title: 'Koshari',
          description: 'Egyptian street food classic',
          category: 'Main',
          prepTimeMinutes: 45,
          servings: 4,
          isFavorite: false,
        ),
        const Recipe(
          id: 0,
          title: 'Pancakes',
          description: 'Fluffy breakfast pancakes',
          category: 'Breakfast',
          prepTimeMinutes: 20,
          servings: 2,
          isFavorite: false,
        ),
        const Recipe(
          id: 0,
          title: 'Greek Salad',
          description: 'Fresh and light',
          category: 'Salad',
          prepTimeMinutes: 10,
          servings: 2,
          isFavorite: false,
        ),
      ];

      final seededDetails = <(List<Ingredient>, List<Step>)>[
        (
          const <Ingredient>[
            Ingredient(id: 0, recipeId: 0, name: 'Rice', quantity: '1 cup'),
            Ingredient(id: 0, recipeId: 0, name: 'Lentils', quantity: '1 cup'),
            Ingredient(id: 0, recipeId: 0, name: 'Macaroni', quantity: '1 cup'),
            Ingredient(
              id: 0,
              recipeId: 0,
              name: 'Tomato sauce',
              quantity: '2 cups',
            ),
          ],
          const <Step>[
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 1,
              instruction: 'Boil the lentils and rice.',
            ),
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 2,
              instruction: 'Boil the macaroni.',
            ),
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 3,
              instruction: 'Mix everything and top with sauce.',
            ),
          ],
        ),
        (
          const <Ingredient>[
            Ingredient(id: 0, recipeId: 0, name: 'Flour', quantity: '1 cup'),
            Ingredient(id: 0, recipeId: 0, name: 'Milk', quantity: '1 cup'),
            Ingredient(id: 0, recipeId: 0, name: 'Egg', quantity: '1'),
          ],
          const <Step>[
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 1,
              instruction: 'Mix all ingredients into a batter.',
            ),
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 2,
              instruction: 'Cook on a hot pan until golden on both sides.',
            ),
          ],
        ),
        (
          const <Ingredient>[
            Ingredient(id: 0, recipeId: 0, name: 'Cucumber', quantity: '2'),
            Ingredient(id: 0, recipeId: 0, name: 'Tomato', quantity: '3'),
            Ingredient(
              id: 0,
              recipeId: 0,
              name: 'Feta cheese',
              quantity: '100 g',
            ),
          ],
          const <Step>[
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 1,
              instruction: 'Chop the vegetables.',
            ),
            Step(
              id: 0,
              recipeId: 0,
              stepNumber: 2,
              instruction: 'Add feta and olive oil, then toss.',
            ),
          ],
        ),
      ];

      for (var i = 0; i < recipes.length; i++) {
        final recipeId = await txn.insert('recipes', _recipeToRow(recipes[i]));
        for (final ingredient in seededDetails[i].$1) {
          await txn.insert(
            'ingredients',
            _ingredientToRow(recipeId, ingredient),
          );
        }
        for (final step in seededDetails[i].$2) {
          await txn.insert('steps', _stepToRow(recipeId, step));
        }
      }
    });

    _notify();
  }
}
