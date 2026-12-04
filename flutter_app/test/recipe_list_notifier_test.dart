import 'dart:async';

import 'package:flutter_test/flutter_test.dart';
import 'package:recipe_book_flutter/data/recipe_repository.dart';
import 'package:recipe_book_flutter/models/ingredient.dart';
import 'package:recipe_book_flutter/models/recipe.dart';
import 'package:recipe_book_flutter/models/recipe_with_details.dart';
import 'package:recipe_book_flutter/models/step.dart';
import 'package:recipe_book_flutter/providers/recipe_list_notifier.dart';

class FakeRecipeRepository implements RecipeRepository {
  final List<RecipeWithDetails> _recipes;
  final _changes = StreamController<List<RecipeWithDetails>>.broadcast();

  FakeRecipeRepository(this._recipes);

  @override
  Stream<List<RecipeWithDetails>> watchAll() async* {
    yield List<RecipeWithDetails>.of(_recipes);
    yield* _changes.stream;
  }

  @override
  Stream<RecipeWithDetails?> watchRecipe(int id) =>
      Stream<RecipeWithDetails?>.value(
        _recipes.where((item) => item.recipe.id == id).firstOrNull,
      );

  @override
  Future<int> addRecipe(
    Recipe recipe,
    List<Ingredient> ingredients,
    List<Step> steps,
  ) async => recipe.id;

  @override
  Future<void> updateRecipe(
    Recipe recipe,
    List<Ingredient> ingredients,
    List<Step> steps,
  ) async {}

  @override
  Future<void> toggleFavorite(int id) async {
    final index = _recipes.indexWhere((item) => item.recipe.id == id);
    if (index < 0) {
      return;
    }
    final item = _recipes[index];
    _recipes[index] = item.copyWith(
      recipe: item.recipe.copyWith(isFavorite: !item.recipe.isFavorite),
    );
    _changes.add(List<RecipeWithDetails>.of(_recipes));
  }

  @override
  Future<void> deleteRecipe(Recipe recipe) async {}

  @override
  Future<void> seedIfEmpty() async {}

  Future<void> close() => _changes.close();
}

void main() {
  test('keeps the repository list and updates favorites immediately', () async {
    final repository = FakeRecipeRepository([
      const RecipeWithDetails(
        recipe: Recipe(
          id: 1,
          title: 'Koshari',
          description: 'Egyptian street food classic',
          category: 'Main',
          prepTimeMinutes: 45,
          servings: 4,
          isFavorite: false,
        ),
        ingredients: [],
        steps: [],
      ),
    ]);
    final notifier = RecipeListNotifier(repository);
    addTearDown(() async {
      notifier.dispose();
      await repository.close();
    });

    await Future<void>.delayed(Duration.zero);
    expect(notifier.recipes.single.recipe.isFavorite, isFalse);

    final toggle = notifier.toggleFavorite(1);
    expect(notifier.recipes.single.recipe.isFavorite, isTrue);
    await toggle;
  });
}
