import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import 'screens/dashboard_screen.dart';
import 'screens/upload_screen.dart';
import 'screens/view_gate_screen.dart';
import 'state/app_state.dart';
import 'theme/app_theme.dart';

class PyClimaApp extends ConsumerWidget {
  const PyClimaApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final appState = ref.watch(appStateProvider);
    final router = GoRouter(
      initialLocation: '/',
      redirect: (context, state) {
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
        GoRoute(path: '/', builder: (context, state) => const ViewGateScreen()),
        GoRoute(
          path: '/home/upload',
          builder: (context, state) => const UploadScreen(),
        ),
        GoRoute(
          path: '/home/:tab',
          builder:
              (context, state) => DashboardScreen(
                tabSlug: state.pathParameters['tab'] ?? 'map-atlas',
              ),
        ),
      ],
    );

    return MaterialApp.router(
      debugShowCheckedModeBanner: false,
      title: 'PyClima Explorer+',
      theme: AppTheme.theme,
      routerConfig: router,
    );
  }
}
