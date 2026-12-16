import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import 'screens/add_edit/recipe_form_screen.dart';
import 'screens/detail/recipe_detail_screen.dart';
import 'screens/favorites/favorites_screen.dart';
import 'screens/home/home_screen.dart';
import 'screens/settings/settings_screen.dart';

final appRouter = GoRouter(
  initialLocation: '/home',
  routes: [
    ShellRoute(
      builder: (context, state, child) {
        final location = state.uri.path;
        return Scaffold(
          body: child,
          bottomNavigationBar:
              location.startsWith('/detail/') || location == '/addEdit'
              ? null
              : NavigationBar(
                  selectedIndex: switch (location) {
                    '/favorites' => 1,
                    '/settings' => 2,
                    _ => 0,
                  },
                  onDestinationSelected: (index) {
                    switch (index) {
                      case 0:
                        context.go('/home');
                        break;
                      case 1:
                        context.go('/favorites');
                        break;
                      case 2:
                        context.go('/settings');
                        break;
                    }
                  },
                  destinations: const [
                    NavigationDestination(
                      icon: Icon(Icons.home_outlined),
                      selectedIcon: Icon(Icons.home),
                      label: 'Home',
                    ),
                    NavigationDestination(
                      icon: Icon(Icons.favorite_border),
                      selectedIcon: Icon(Icons.favorite),
                      label: 'Favorites',
                    ),
                    NavigationDestination(
                      icon: Icon(Icons.settings_outlined),
                      selectedIcon: Icon(Icons.settings),
                      label: 'Settings',
                    ),
                  ],
                ),
        );
      },
      routes: [
        GoRoute(path: '/home', builder: (context, state) => const HomeScreen()),
        GoRoute(
          path: '/favorites',
          builder: (context, state) => const FavoritesScreen(),
        ),
        GoRoute(
          path: '/settings',
          builder: (context, state) => const SettingsScreen(),
        ),
        GoRoute(
          path: '/detail/:id',
          builder: (context, state) {
            final id = int.tryParse(state.pathParameters['id'] ?? '');
            return id == null
                ? const _InvalidRouteScreen()
                : RecipeDetailScreen(recipeId: id);
          },
        ),
        GoRoute(
          path: '/addEdit',
          builder: (context, state) {
            final id = int.tryParse(state.uri.queryParameters['id'] ?? '');
            return RecipeFormScreen(recipeId: id);
          },
        ),
      ],
    ),
  ],
);

class _InvalidRouteScreen extends StatelessWidget {
  const _InvalidRouteScreen();

  @override
  Widget build(BuildContext context) {
    return const Scaffold(body: Center(child: Text('Invalid recipe route')));
  }
}
