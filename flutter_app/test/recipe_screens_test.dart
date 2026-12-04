import 'dart:async';

import 'package:flutter/material.dart' hide Step;
import 'package:flutter_test/flutter_test.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';
import 'package:recipe_book_flutter/data/recipe_repository.dart';
import 'package:recipe_book_flutter/models/ingredient.dart';
import 'package:recipe_book_flutter/models/recipe.dart';
import 'package:recipe_book_flutter/models/recipe_with_details.dart';
import 'package:recipe_book_flutter/models/step.dart';
import 'package:recipe_book_flutter/providers/recipe_list_notifier.dart';
import 'package:recipe_book_flutter/screens/favorites/favorites_screen.dart';
import 'package:recipe_book_flutter/screens/home/home_screen.dart';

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

RecipeWithDetails _makeRecipe({
  required int id,
  required String title,
  required bool favorite,
}) {
  return RecipeWithDetails(
    recipe: Recipe(
      id: id,
      title: title,
      description: '$title description',
      category: 'Main',
      prepTimeMinutes: 20,
      servings: 2,
      isFavorite: favorite,
    ),
    ingredients: const [],
    steps: const [],
  );
}

GoRouter _createTestRouter() {
  return GoRouter(
    initialLocation: '/home',
    routes: [
      ShellRoute(
        builder: (context, state, child) {
          final selectedIndex = state.uri.path == '/favorites' ? 1 : 0;
          return Scaffold(
            body: child,
            bottomNavigationBar: NavigationBar(
              selectedIndex: selectedIndex,
              onDestinationSelected: (index) {
                context.go(index == 1 ? '/favorites' : '/home');
              },
              destinations: const [
                NavigationDestination(icon: Icon(Icons.home), label: 'Home'),
                NavigationDestination(
                  icon: Icon(Icons.favorite),
                  label: 'Favorites',
                ),
              ],
            ),
          );
        },
        routes: [
          GoRoute(
            path: '/home',
            builder: (context, state) => const HomeScreen(),
          ),
          GoRoute(
            path: '/favorites',
            builder: (context, state) => const FavoritesScreen(),
          ),
        ],
      ),
    ],
  );
}

void main() {
  late FakeRecipeRepository repository;
  late RecipeListNotifier notifier;
  late GoRouter router;

  Future<void> pumpScreens(WidgetTester tester) async {
    repository = FakeRecipeRepository([
      _makeRecipe(id: 1, title: 'Koshari', favorite: false),
      _makeRecipe(id: 2, title: 'Pancakes', favorite: true),
    ]);
    notifier = RecipeListNotifier(repository);
    router = _createTestRouter();

    await tester.pumpWidget(
      ChangeNotifierProvider<RecipeListNotifier>.value(
        value: notifier,
        child: MaterialApp.router(routerConfig: router),
      ),
    );
    await tester.pumpAndSettle();
  }

  Future<void> disposeScreens(WidgetTester tester) async {
    await tester.pumpWidget(const SizedBox.shrink());
    router.dispose();
    notifier.dispose();
    await repository.close();
  }

  testWidgets('typing in search keeps the field focused', (tester) async {
    await pumpScreens(tester);
    addTearDown(() => disposeScreens(tester));

    await tester.enterText(find.byType(SearchBar), 'no matching recipe');
    await tester.pump();

    expect(find.text('No recipes found'), findsOneWidget);
    final editable = tester.widget<EditableText>(find.byType(EditableText));
    expect(editable.focusNode.hasFocus, isTrue);
  });

  testWidgets('Home to Favorites to Home keeps the recipe list', (
    tester,
  ) async {
    await pumpScreens(tester);
    addTearDown(() => disposeScreens(tester));

    expect(find.text('Koshari'), findsOneWidget);
    await tester.tap(find.text('Favorites'));
    await tester.pumpAndSettle();
    expect(find.text('Pancakes'), findsOneWidget);

    await tester.tap(find.text('Home'));
    await tester.pumpAndSettle();
    expect(find.text('Koshari'), findsOneWidget);
    expect(find.text('Pancakes'), findsOneWidget);
  });

  testWidgets('heart changes favorites on Home and Favorites', (tester) async {
    await pumpScreens(tester);
    addTearDown(() => disposeScreens(tester));

    await tester.tap(find.text('Favorites'));
    await tester.pumpAndSettle();
    expect(find.text('Koshari'), findsNothing);

    await tester.tap(find.text('Home'));
    await tester.pumpAndSettle();
    await tester.tap(find.byTooltip('Favorite').first);
    await tester.pump();
    await tester.pumpAndSettle();

    await tester.tap(find.text('Favorites'));
    await tester.pumpAndSettle();
    expect(find.text('Koshari'), findsOneWidget);

    await tester.tap(find.byTooltip('Favorite').first);
    await tester.pump();
    await tester.pumpAndSettle();
    expect(find.text('Koshari'), findsNothing);
  });
}
