import 'dart:async';

import 'package:flutter/material.dart' hide Step;
import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';
import 'package:recipe_book_flutter/data/recipe_repository.dart';
import 'package:recipe_book_flutter/models/ingredient.dart';
import 'package:recipe_book_flutter/models/recipe.dart';
import 'package:recipe_book_flutter/models/recipe_with_details.dart';
import 'package:recipe_book_flutter/models/step.dart';
import 'package:recipe_book_flutter/screens/detail/recipe_detail_screen.dart';

class _RecipeRepository implements RecipeRepository {
  final RecipeWithDetails details = const RecipeWithDetails(
    recipe: Recipe(
      id: 1,
      title: 'Koshari',
      description: 'Egyptian street food',
      category: 'Main',
      prepTimeMinutes: 45,
      servings: 4,
      isFavorite: false,
    ),
    ingredients: [
      Ingredient(id: 1, recipeId: 1, name: 'Rice', quantity: '1 cup'),
    ],
    steps: [
      Step(
        id: 1,
        recipeId: 1,
        stepNumber: 1,
        instruction: 'Boil the rice.',
      ),
    ],
  );
  Recipe? deletedRecipe;

  @override
  Stream<List<RecipeWithDetails>> watchAll() => Stream.value([details]);

  @override
  Stream<RecipeWithDetails?> watchRecipe(int id) => Stream.value(details);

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
  Future<void> toggleFavorite(int id) async {}

  @override
  Future<void> deleteRecipe(Recipe recipe) async {
    deletedRecipe = recipe;
  }

  @override
  Future<void> seedIfEmpty() async {}
}

void main() {
  testWidgets('shows recipe details and asks before deleting', (tester) async {
    final repository = _RecipeRepository();
    await tester.pumpWidget(
      Provider<RecipeRepository>.value(
        value: repository,
        child: const MaterialApp(home: RecipeDetailScreen(recipeId: 1)),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Koshari'), findsOneWidget);
    expect(find.text('Rice'), findsOneWidget);
    expect(find.text('Boil the rice.'), findsOneWidget);

    await tester.tap(find.byTooltip('Delete recipe'));
    await tester.pumpAndSettle();
    expect(find.text('Delete Koshari? This cannot be undone.'), findsOneWidget);
    expect(repository.deletedRecipe, isNull);

    await tester.tap(find.text('Cancel'));
    await tester.pumpAndSettle();
    expect(repository.deletedRecipe, isNull);
  });
}
