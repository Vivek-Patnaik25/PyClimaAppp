import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import 'screens/dashboard_screen.dart';
import 'screens/splash_screen.dart';
import 'screens/upload_screen.dart';
import 'screens/view_gate_screen.dart';
import 'state/app_state.dart';
import 'theme/app_theme.dart';

/// Smooth fade-through page transition used for every route.
CustomTransitionPage<void> _fadeThrough(
  GoRouterState state,
  Widget child,
) {
  return CustomTransitionPage<void>(
    key: state.pageKey,
    child: child,
    transitionDuration: const Duration(milliseconds: 500),
    reverseTransitionDuration: const Duration(milliseconds: 350),
    transitionsBuilder: (context, animation, secondaryAnimation, child) {
      return FadeTransition(
        opacity: CurvedAnimation(parent: animation, curve: Curves.easeOut),
        child: child,
      );
    },
  );
}

/// Top-level router configuration. The splash screen lives at `/`, and the
/// view-gate is at `/gate`. Navigation guards redirect after the gate is
/// passed to ensure the user always flows through the correct sequence.
GoRouter _buildRouter(Ref ref) {
  return GoRouter(
    initialLocation: '/',
    redirect: (context, state) {
      final appState = ref.read(appStateProvider);
      final loc = state.matchedLocation;

      // Splash screen is always accessible at /
      if (loc == '/') return null;

      // Gate is accessible when the gate hasn't been passed yet
      if (loc == '/gate' && !appState.viewGatePassed) return null;

      // If gate passed, skip gate screen
      if (loc == '/gate' && appState.viewGatePassed) {
        return appState.hasDatasets ? '/home/map-atlas' : '/home/upload';
      }

      // Guard /home/** routes
      final goingHome = loc.startsWith('/home');
      if (!appState.viewGatePassed && goingHome) {
        return '/gate';
      }
      if (appState.viewGatePassed &&
          !appState.hasDatasets &&
          loc != '/home/upload') {
        return '/home/upload';
      }
      if (appState.viewGatePassed &&
          appState.hasDatasets &&
          loc == '/home/upload') {
        return '/home/map-atlas';
      }
      return null;
    },
    routes: [
      GoRoute(
        path: '/',
        pageBuilder: (context, state) =>
            _fadeThrough(state, const SplashScreen()),
      ),
      GoRoute(
        path: '/gate',
        pageBuilder: (context, state) =>
            _fadeThrough(state, const ViewGateScreen()),
      ),
      GoRoute(
        path: '/home/upload',
        pageBuilder: (context, state) =>
            _fadeThrough(state, const UploadScreen()),
      ),
      GoRoute(
        path: '/home/:tab',
        pageBuilder: (context, state) => _fadeThrough(
          state,
          DashboardScreen(
            tabSlug: state.pathParameters['tab'] ?? 'map-atlas',
          ),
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
