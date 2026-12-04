import 'ingredient.dart';
import 'recipe.dart';
import 'step.dart';

class RecipeWithDetails {
  final Recipe recipe;
  final List<Ingredient> ingredients;
  final List<Step> steps;

  const RecipeWithDetails({
    required this.recipe,
    required this.ingredients,
    required this.steps,
  });

  RecipeWithDetails copyWith({
    Recipe? recipe,
    List<Ingredient>? ingredients,
    List<Step>? steps,
  }) {
    return RecipeWithDetails(
      recipe: recipe ?? this.recipe,
      ingredients: ingredients ?? this.ingredients,
      steps: steps ?? this.steps,
    );
  }
}
