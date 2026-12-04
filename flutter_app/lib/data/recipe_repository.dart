import '../models/ingredient.dart';
import '../models/recipe.dart';
import '../models/recipe_with_details.dart';
import '../models/step.dart';

abstract class RecipeRepository {
  Stream<List<RecipeWithDetails>> watchAll();

  Stream<RecipeWithDetails?> watchRecipe(int id);

  Future<int> addRecipe(
    Recipe recipe,
    List<Ingredient> ingredients,
    List<Step> steps,
  );

  Future<void> updateRecipe(
    Recipe recipe,
    List<Ingredient> ingredients,
    List<Step> steps,
  );

  Future<void> toggleFavorite(int id);

  Future<void> deleteRecipe(Recipe recipe);

  Future<void> seedIfEmpty();
}
