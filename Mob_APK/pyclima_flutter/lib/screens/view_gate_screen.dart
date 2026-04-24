import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../state/app_state.dart';
import '../theme/app_theme.dart';
import '../widgets/ui_kit.dart';

class ViewGateScreen extends ConsumerWidget {
  const ViewGateScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(appStateProvider);
    final controller = ref.read(appStateProvider.notifier);

    return AppBackground(
      child: Scaffold(
        backgroundColor: Colors.transparent,
        body: SafeArea(
          child: Center(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(24),
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 1120),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    HeroPanel(
                      kicker: 'Launch Console',
                      title: 'Choose Your Lens: ',
                      highlight: 'Student or Researcher',
                      description:
                          'Choose your experience before entering the platform. Both modes keep the full analysis stack available, but the defaults and guidance match the audience.',
                      badges: const [
                        BadgePill(
                          label: 'Data Native',
                          color: AppColors.badgeBlue,
                        ),
                        BadgePill(
                          label: '2D + 3D + Globe',
                          color: AppColors.badgeCyan,
                        ),
                        BadgePill(
                          label: 'Insight + ML',
                          color: AppColors.badgeGreen,
                        ),
                        BadgePill(
                          label: 'Instant Toggle',
                          color: AppColors.badgeAmber,
                        ),
                      ],
                      railItems: const [
                        ('Data Native', 'NetCDF + Xarray'),
                        ('Visual Stack', '2D + 3D + Globe'),
                        ('Core Engine', 'Insight + ML'),
                        ('Mode Switch', 'Instant Toggle'),
                      ],
                    ),
                    const SizedBox(height: 22),
                    LayoutBuilder(
                      builder: (context, constraints) {
                        final vertical = constraints.maxWidth < 760;
                        if (vertical) {
                          return Column(
                            children: [
                              _ModeCard(
                                title: 'Student View',
                                description:
                                    'Learn climate data exploration with guided context while keeping all tools available.',
                                accent: AppColors.electric,
                                selected: state.viewMode == ViewMode.student,
                                onTap:
                                    () =>
                                        controller.setViewMode(ViewMode.student),
                              ),
                              const SizedBox(height: 16),
                              _ModeCard(
                                title: 'Researcher View',
                                description:
                                    'Jump straight into full analysis workflows with research-focused messaging and wider control ranges.',
                                accent: AppColors.lime,
                                selected: state.viewMode == ViewMode.researcher,
                                onTap:
                                    () => controller.setViewMode(
                                      ViewMode.researcher,
                                    ),
                              ),
                            ],
                          );
                        }
                        return Row(
                          children: [
                            Expanded(
                              child: _ModeCard(
                                title: 'Student View',
                                description:
                                    'Learn climate data exploration with guided context while keeping all tools available.',
                                accent: AppColors.electric,
                                selected: state.viewMode == ViewMode.student,
                                onTap:
                                    () =>
                                        controller.setViewMode(ViewMode.student),
                              ),
                            ),
                            const SizedBox(width: 16),
                            Expanded(
                              child: _ModeCard(
                                title: 'Researcher View',
                                description:
                                    'Jump straight into full analysis workflows with research-focused messaging and wider control ranges.',
                                accent: AppColors.lime,
                                selected: state.viewMode == ViewMode.researcher,
                                onTap:
                                    () => controller.setViewMode(
                                      ViewMode.researcher,
                                    ),
                              ),
                            ),
                          ],
                        );
                      },
                    ),
                    const SizedBox(height: 22),
                    GlassCard(
                      accent:
                          state.viewMode == ViewMode.student
                              ? AppColors.electric
                              : AppColors.lime,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'Select a view to continue',
                            style: Theme.of(context).textTheme.titleMedium,
                          ),
                          const SizedBox(height: 14),
                          SegmentedButton<ViewMode>(
                            showSelectedIcon: false,
                            segments: const [
                              ButtonSegment(
                                value: ViewMode.student,
                                icon: Icon(Icons.school_outlined),
                                label: Text('Student'),
                              ),
                              ButtonSegment(
                                value: ViewMode.researcher,
                                icon: Icon(Icons.science_outlined),
                                label: Text('Researcher'),
                              ),
                            ],
                            selected: {state.viewMode},
                            onSelectionChanged: (selection) {
                              controller.setViewMode(selection.first);
                            },
                          ),
                          const SizedBox(height: 18),
                          FilledButton.icon(
                            onPressed: () async {
                              await controller.proceedPastGate();
                              if (context.mounted) {
                                context.go('/home/upload');
                              }
                            },
                            icon: const Icon(Icons.rocket_launch_outlined),
                            label: const Text('Proceed to Dashboard'),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _ModeCard extends StatelessWidget {
  const _ModeCard({
    required this.title,
    required this.description,
    required this.accent,
    required this.selected,
    required this.onTap,
  });

  final String title;
  final String description;
  final Color accent;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      onTap: onTap,
      accent: accent,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          BadgePill(label: selected ? 'Selected' : 'Available', color: accent),
          const SizedBox(height: 14),
          Text(title, style: Theme.of(context).textTheme.headlineSmall),
          const SizedBox(height: 12),
          Text(
            description,
            style: Theme.of(context).textTheme.bodyLarge?.copyWith(
              color: AppColors.textMuted,
              height: 1.55,
            ),
          ),
        ],
      ),
    );
  }
}
