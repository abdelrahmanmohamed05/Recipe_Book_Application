import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../providers/recipe_list_notifier.dart';
import '../../widgets/empty_state.dart';
import '../../widgets/recipe_card.dart';

class FavoritesScreen extends StatelessWidget {
  const FavoritesScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final notifier = context.read<RecipeListNotifier>();
    return Scaffold(
      appBar: AppBar(title: const Text('Favorites')),
      body: ListenableBuilder(
        listenable: notifier,
        builder: (context, _) {
          final recipes = notifier.recipes
              .where((item) => item.recipe.isFavorite)
              .toList();
          return recipes.isEmpty
              ? const EmptyState(message: 'No favorite recipes')
              : ListView.separated(
                  padding: const EdgeInsets.all(16),
                  itemCount: recipes.length,
                  separatorBuilder: (_, _) => const SizedBox(height: 8),
                  itemBuilder: (context, index) {
                    final item = recipes[index];
                    return RecipeCard(
                      recipe: item.recipe,
                      onTap: () => context.push('/detail/${item.recipe.id}'),
                      onFavorite: () => notifier.toggleFavorite(item.recipe.id),
                    );
                  },
                );
        },
      ),
    );
  }
}
