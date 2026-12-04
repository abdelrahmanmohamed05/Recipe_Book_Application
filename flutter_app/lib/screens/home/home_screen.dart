import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../providers/recipe_list_notifier.dart';
import '../../widgets/empty_state.dart';
import '../../widgets/recipe_card.dart';
import '../../widgets/search_bar_field.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final ValueNotifier<String> _query = ValueNotifier('');

  @override
  void dispose() {
    _query.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final notifier = context.read<RecipeListNotifier>();
    final listUpdates = Listenable.merge([notifier, _query]);

    return Scaffold(
      appBar: AppBar(title: const Text('Recipes')),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          children: [
            SearchBarField(
              onChanged: (query) {
                _query.value = query;
              },
            ),
            Expanded(
              child: ListenableBuilder(
                listenable: listUpdates,
                builder: (context, _) {
                  final query = _query.value.toLowerCase();
                  final recipes = notifier.recipes.where((item) {
                    return query.isEmpty ||
                        item.recipe.title.toLowerCase().contains(query) ||
                        item.recipe.description.toLowerCase().contains(query);
                  }).toList();

                  return recipes.isEmpty
                      ? const EmptyState(message: 'No recipes found')
                      : ListView.separated(
                          itemCount: recipes.length,
                          separatorBuilder: (_, _) => const SizedBox(height: 8),
                          itemBuilder: (context, index) {
                            final item = recipes[index];
                            return RecipeCard(
                              recipe: item.recipe,
                              onTap: () =>
                                  context.push('/detail/${item.recipe.id}'),
                              onFavorite: () =>
                                  notifier.toggleFavorite(item.recipe.id),
                            );
                          },
                        );
                },
              ),
            ),
          ],
        ),
      ),
      floatingActionButton: FloatingActionButton(
        onPressed: () => context.push('/addEdit'),
        tooltip: 'Add recipe',
        child: const Icon(Icons.add),
      ),
    );
  }
}
