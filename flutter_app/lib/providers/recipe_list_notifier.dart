import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/recipe_repository.dart';
import '../models/recipe_with_details.dart';

class RecipeListNotifier extends ChangeNotifier {
  final RecipeRepository repository;

  StreamSubscription<List<RecipeWithDetails>>? _subscription;
  List<RecipeWithDetails> _allRecipes = const [];

  RecipeListNotifier(this.repository) {
    _subscription = repository.watchAll().listen((recipes) {
      _allRecipes = List.unmodifiable(recipes);
      notifyListeners();
    });
  }

  List<RecipeWithDetails> get recipes => _allRecipes;

  Future<void> toggleFavorite(int id) async {
    final index = _allRecipes.indexWhere((item) => item.recipe.id == id);
    final previous = index < 0 ? null : _allRecipes[index];
    if (previous != null) {
      final updated = List<RecipeWithDetails>.of(_allRecipes);
      updated[index] = previous.copyWith(
        recipe: previous.recipe.copyWith(
          isFavorite: !previous.recipe.isFavorite,
        ),
      );
      _allRecipes = List.unmodifiable(updated);
      notifyListeners();
    }

    try {
      await repository.toggleFavorite(id);
    } catch (_) {
      if (previous != null) {
        final currentIndex = _allRecipes.indexWhere(
          (item) => item.recipe.id == id,
        );
        if (currentIndex >= 0) {
          final updated = List<RecipeWithDetails>.of(_allRecipes);
          updated[currentIndex] = previous;
          _allRecipes = List.unmodifiable(updated);
          notifyListeners();
        }
      }
      rethrow;
    }
  }

  @override
  void dispose() {
    _subscription?.cancel();
    super.dispose();
  }
}
