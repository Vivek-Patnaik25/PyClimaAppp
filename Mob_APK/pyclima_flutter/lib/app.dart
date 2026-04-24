import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import 'screens/dashboard_screen.dart';
import 'screens/upload_screen.dart';
import 'screens/view_gate_screen.dart';
import 'state/app_state.dart';
import 'theme/app_theme.dart';

/// Top-level router configuration. The [redirect] callback reads the current
/// [AppState] via the provided [Ref] so navigation guards stay reactive while
/// the router object itself is created only once.
GoRouter _buildRouter(Ref ref) {
  return GoRouter(
    initialLocation: '/',
    redirect: (context, state) {
      final appState = ref.read(appStateProvider);
      final goingHome = state.matchedLocation.startsWith('/home');
      if (!appState.viewGatePassed && goingHome) {
        return '/';
      }
      if (appState.viewGatePassed && state.matchedLocation == '/') {
        return appState.hasDatasets ? '/home/map-atlas' : '/home/upload';
      }
      if (appState.viewGatePassed &&
          !appState.hasDatasets &&
          state.matchedLocation != '/home/upload') {
        return '/home/upload';
      }
      if (appState.viewGatePassed &&
          appState.hasDatasets &&
          state.matchedLocation == '/home/upload') {
        return '/home/map-atlas';
      }
      return null;
    },
    routes: [
      GoRoute(
        path: '/',
        builder: (context, state) => const ViewGateScreen(),
      ),
      GoRoute(
        path: '/home/upload',
        builder: (context, state) => const UploadScreen(),
      ),
      GoRoute(
        path: '/home/:tab',
        builder: (context, state) => DashboardScreen(
          tabSlug: state.pathParameters['tab'] ?? 'map-atlas',
        ),
      ),
    ],
  );
}

/// Riverpod provider that creates the router exactly once and keeps it stable
/// across rebuilds. Navigation guards still read live state via [ref.read].
final _routerProvider = Provider<GoRouter>((ref) => _buildRouter(ref));

class PyClimaApp extends ConsumerWidget {
  const PyClimaApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final router = ref.watch(_routerProvider);

    return MaterialApp.router(
      debugShowCheckedModeBanner: false,
      title: 'PyClima Explorer+',
      theme: AppTheme.theme,
      routerConfig: router,
    );
  }
}
