تمimport 'package:flutter/material.dart' hide Step;
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:share_plus/share_plus.dart';

import '../../data/recipe_repository.dart';
import '../../models/recipe_with_details.dart';

class RecipeDetailScreen extends StatelessWidget {
  final int recipeId;

  const RecipeDetailScreen({super.key, required this.recipeId});

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<RecipeWithDetails?>(
      stream: context.read<RecipeRepository>().watchRecipe(recipeId),
      builder: (context, snapshot) {
        if (snapshot.hasError) {
          return Scaffold(
            appBar: AppBar(title: const Text('Recipe')),
            body: Center(child: Text('Unable to load recipe: ${snapshot.error}')),
          );
        }
        if (snapshot.connectionState == ConnectionState.waiting) {
          return Scaffold(
            appBar: AppBar(title: const Text('Recipe')),
            body: const Center(child: CircularProgressIndicator()),
          );
        }

        final details = snapshot.data;
        if (details == null) {
          return Scaffold(
            appBar: AppBar(title: const Text('Recipe')),
            body: const Center(child: Text('Recipe not found')),
          );
        }

        return Scaffold(
          appBar: AppBar(
            title: Text(details.recipe.title),
            actions: [
              IconButton(
                tooltip: 'Edit recipe',
                onPressed: () => context.push('/addEdit?id=$recipeId'),
                icon: const Icon(Icons.edit_outlined),
              ),
              IconButton(
                tooltip: 'Share recipe',
                onPressed: () => _shareRecipe(context, details),
                icon: const Icon(Icons.share_outlined),
              ),
              IconButton(
                tooltip: 'Delete recipe',
                onPressed: () => _confirmDelete(context, details),
                icon: const Icon(Icons.delete_outline),
              ),
            ],
          ),
          body: ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Text(
                details.recipe.description,
                style: Theme.of(context).textTheme.bodyLarge,
              ),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                children: [
                  Chip(label: Text(details.recipe.category)),
                  Chip(label: Text('${details.recipe.prepTimeMinutes} min')),
                  Chip(label: Text('${details.recipe.servings} servings')),
                ],
              ),
              TextButton.icon(
                onPressed: () => _toggleFavorite(context),
                icon: Icon(
                  details.recipe.isFavorite
                      ? Icons.favorite
                      : Icons.favorite_border,
                ),
                label: Text(
                  details.recipe.isFavorite
                      ? 'Remove from favorites'
                      : 'Add to favorites',
                ),
              ),
              const SizedBox(height: 8),
              Text('Ingredients', style: Theme.of(context).textTheme.titleLarge),
              if (details.ingredients.isEmpty)
                const ListTile(title: Text('No ingredients added'))
              else
                ...details.ingredients.map(
                  (ingredient) => ListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text(ingredient.name),
                    trailing: Text(ingredient.quantity),
                  ),
                ),
              const SizedBox(height: 8),
              Text('Steps', style: Theme.of(context).textTheme.titleLarge),
              if (details.steps.isEmpty)
                const ListTile(title: Text('No steps added'))
              else
                ...details.steps.map(
                  (step) => ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: CircleAvatar(child: Text('${step.stepNumber}')),
                    title: Text(step.instruction),
                  ),
                ),
            ],
          ),
        );
      },
    );
  }

  Future<void> _shareRecipe(
    BuildContext context,
    RecipeWithDetails details,
  ) async {
    final ingredientList = details.ingredients
        .map((item) => '- ${item.quantity} ${item.name}')
        .join('\n');
    final stepList = details.steps
        .map((step) => '${step.stepNumber}. ${step.instruction}')
        .join('\n');
    final text = [
      details.recipe.title,
      details.recipe.description,
      'Category: ${details.recipe.category}',
      'Prep time: ${details.recipe.prepTimeMinutes} minutes',
      'Servings: ${details.recipe.servings}',
      'Ingredients:\n$ingredientList',
      'Steps:\n$stepList',
    ].join('\n\n');

    try {
      await SharePlus.instance.share(ShareParams(text: text));
    } catch (error) {
      if (!context.mounted) {
        return;
      }
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Unable to share recipe: $error')),
      );
    }
  }

  Future<void> _toggleFavorite(BuildContext context) async {
    try {
      await context.read<RecipeRepository>().toggleFavorite(recipeId);
    } catch (error) {
      if (!context.mounted) {
        return;
      }
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Unable to update favorite: $error')),
      );
    }
  }

  Future<void> _confirmDelete(
    BuildContext context,
    RecipeWithDetails details,
  ) async {
    final shouldDelete = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Delete recipe?'),
        content: Text('Delete ${details.recipe.title}? This cannot be undone.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(dialogContext, false),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext, true),
            child: const Text('Delete'),
          ),
        ],
      ),
    );
    if (shouldDelete != true || !context.mounted) {
      return;
    }

    try {
      await context.read<RecipeRepository>().deleteRecipe(details.recipe);
      if (context.mounted) {
        context.pop();
      }
    } catch (error) {
      if (!context.mounted) {
        return;
      }
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Unable to delete recipe: $error')),
      );
    }
  }
}
