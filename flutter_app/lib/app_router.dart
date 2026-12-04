import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';

import 'screens/favorites/favorites_screen.dart';
import 'screens/home/home_screen.dart';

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
          builder: (context, state) => const _SettingsPlaceholder(),
        ),
        GoRoute(
          path: '/detail/:id',
          builder: (context, state) {
            final id = int.tryParse(state.pathParameters['id'] ?? '');
            return _DetailPlaceholder(id: id);
          },
        ),
        GoRoute(
          path: '/addEdit',
          builder: (context, state) {
            final id = int.tryParse(state.uri.queryParameters['id'] ?? '');
            return _AddEditPlaceholder(id: id);
          },
        ),
      ],
    ),
  ],
);

class _SettingsPlaceholder extends StatelessWidget {
  const _SettingsPlaceholder();

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Settings')),
      body: const Center(child: Text('Settings placeholder')),
    );
  }
}

class _DetailPlaceholder extends StatelessWidget {
  final int? id;

  const _DetailPlaceholder({required this.id});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Recipe Detail')),
      body: Center(child: Text('Detail placeholder for recipe $id')),
    );
  }
}

class _AddEditPlaceholder extends StatelessWidget {
  final int? id;

  const _AddEditPlaceholder({required this.id});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(id == null ? 'Add Recipe' : 'Edit Recipe')),
      body: const Center(child: Text('Add/Edit placeholder')),
    );
  }
}
