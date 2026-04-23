import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';

import '../state/app_state.dart';
import '../theme/app_theme.dart';
import '../widgets/ui_kit.dart';

class UploadScreen extends ConsumerWidget {
  const UploadScreen({super.key});

  static const sampleFiles = [
    (
      'Air Temp (NCEP)',
      'air.mon.mean.nc',
      '~30 MB · monthly · global',
      'https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/surface/air.mon.mean.nc',
    ),
    (
      'Sea Surface Temp',
      'sst.mnmean.nc',
      '~30 MB · monthly · 1854-now',
      'https://downloads.psl.noaa.gov/Datasets/noaa.ersst.v5/sst.mnmean.nc',
    ),
    (
      'Precipitation',
      'precip.mon.mean.nc',
      '~10 MB · monthly · global',
      'https://downloads.psl.noaa.gov/Datasets/cmap/enh/precip.mon.mean.nc',
    ),
    (
      'U-Wind 850hPa',
      'uwnd.mon.mean.nc',
      '~25 MB · monthly · winds',
      'https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/pressure/uwnd.mon.mean.nc',
    ),
    (
      'Xarray example',
      'air_temperature.nc',
      '~2 MB · tiny · quick testing',
      'https://github.com/pydata/xarray/raw/main/ci/requirements/air_temperature.nc',
    ),
  ];

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(appStateProvider);
    final controller = ref.read(appStateProvider.notifier);
    final api = ref.read(apiServiceProvider);
    final health = ref.watch(healthProvider);

    return AppBackground(
      child: Scaffold(
        backgroundColor: Colors.transparent,
        body: SafeArea(
          child: Stack(
            children: [
              SingleChildScrollView(
                padding: const EdgeInsets.all(24),
                child: Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 1160),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        HeroPanel(
                          kicker: 'PyClima Explorer+',
                          title: 'Climate Intelligence, ',
                          highlight: 'Reimagined',
                          description:
                              'Transform raw NetCDF signals into decision-ready climate intelligence: spatial diagnostics, temporal drift analysis, anomaly mining, comparison workflows, and immersive 3D context.',
                          badges: const [
                            BadgePill(
                              label: 'NetCDF Native',
                              color: AppColors.badgeBlue,
                            ),
                            BadgePill(
                              label: '3D Visualisation',
                              color: AppColors.badgeCyan,
                            ),
                            BadgePill(
                              label: 'ML Insights',
                              color: AppColors.badgeGreen,
                            ),
                            BadgePill(
                              label: 'Story Mode',
                              color: AppColors.badgeAmber,
                            ),
                            BadgePill(
                              label: 'Anomaly Detector',
                              color: AppColors.badgeRed,
                            ),
                          ],
                          railItems: const [
                            ('Spatial Domain', 'Global Grid Analysis'),
                            ('Temporal Domain', 'Trend + Event Timeline'),
                            ('ML Layer', 'Detection + Forecast'),
                            ('Visual Layer', '2D Maps + 3D Surface'),
                          ],
                          actions: [
                            FilledButton.icon(
                              onPressed:
                                  state.isBusy
                                      ? null
                                      : () => controller.pickAndUpload(api),
                              icon: const Icon(Icons.upload_file_outlined),
                              label: const Text('Upload NetCDF Files'),
                            ),
                          ],
                        ),
                        const SizedBox(height: 22),
                        Wrap(
                          spacing: 16,
                          runSpacing: 16,
                          children: [
                            MetricCard(
                              title: 'Current View',
                              value: state.viewMode.label,
                              accent:
                                  state.viewMode == ViewMode.student
                                      ? AppColors.electric
                                      : AppColors.lime,
                            ),
                            MetricCard(
                              title: 'API Status',
                              value: health.when(
                                data: (ok) => ok ? 'Connected' : 'Offline',
                                error: (_, __) => 'Offline',
                                loading: () => 'Checking',
                              ),
                              accent: AppColors.cyan,
                            ),
                            MetricCard(
                              title: 'Workflow Hint',
                              value:
                                  state.viewMode == ViewMode.student
                                      ? 'Map → Time → ML'
                                      : 'Compare → ML → 3D',
                              accent: AppColors.amber,
                            ),
                          ],
                        ),
                        const SizedBox(height: 22),
                        GlassCard(
                          accent: AppColors.cyan,
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'Backend API base URL',
                                style: Theme.of(context).textTheme.titleMedium,
                              ),
                              const SizedBox(height: 12),
                              TextFormField(
                                initialValue: state.apiBaseUrl,
                                onFieldSubmitted: controller.setApiBaseUrl,
                                decoration: const InputDecoration(
                                  hintText: 'http://10.0.2.2:8000/api',
                                  helperText:
                                      'Android emulator usually needs 10.0.2.2 for a local FastAPI server.',
                                ),
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(height: 22),
                        const SectionHeading(
                          title: 'What You Can Explore',
                          subtitle:
                              'The Flutter app mirrors the Streamlit product plan with seven analysis areas.',
                        ),
                        const SizedBox(height: 16),
                        LayoutBuilder(
                          builder: (context, constraints) {
                            final columns =
                                constraints.maxWidth > 980
                                    ? 3
                                    : constraints.maxWidth > 660
                                    ? 2
                                    : 1;
                            final cards = const [
                              (
                                Icons.public,
                                'Spatial Viz',
                                'Global heatmaps of temperature, precipitation, and anomaly distributions.',
                                AppColors.electric,
                              ),
                              (
                                Icons.show_chart,
                                'Temporal Analysis',
                                'Time-series exploration with rolling averages and trend overlays.',
                                AppColors.cyan,
                              ),
                              (
                                Icons.psychology_alt_outlined,
                                'ML Pattern Detection',
                                'Event detection, insight summaries, and forecast model comparison.',
                                AppColors.lime,
                              ),
                              (
                                Icons.compare_arrows,
                                'Compare Lab',
                                'Side-by-side dataset or timestep difference analysis.',
                                AppColors.amber,
                              ),
                              (
                                Icons.menu_book_outlined,
                                'Story Mode',
                                'Guided climate narratives built from anomalies and forecasts.',
                                AppColors.rose,
                              ),
                              (
                                Icons.travel_explore,
                                '3D Orbit',
                                'Plotly-powered globe and terrain views for spatial diagnostics.',
                                AppColors.badgeBlue,
                              ),
                            ];
                            return Wrap(
                              spacing: 16,
                              runSpacing: 16,
                              children:
                                  cards
                                      .map(
                                        (card) => SizedBox(
                                          width:
                                              columns == 1
                                                  ? double.infinity
                                                  : (constraints.maxWidth -
                                                          (16 *
                                                              (columns - 1))) /
                                                      columns,
                                          child: FeatureCard(
                                            icon: card.$1,
                                            title: card.$2,
                                            description: card.$3,
                                            color: card.$4,
                                          ),
                                        ),
                                      )
                                      .toList(),
                            );
                          },
                        ),
                        const SizedBox(height: 22),
                        const SectionHeading(
                          title: 'Sample NetCDF Files',
                          subtitle:
                              'These match the links referenced in the original Streamlit sidebar and the migration PRD.',
                        ),
                        const SizedBox(height: 16),
                        Column(
                          children:
                              sampleFiles
                                  .map(
                                    (item) => Padding(
                                      padding: const EdgeInsets.only(
                                        bottom: 12,
                                      ),
                                      child: GlassCard(
                                        accent: AppColors.electric,
                                        onTap:
                                            () => launchUrl(Uri.parse(item.$4)),
                                        child: ListTile(
                                          contentPadding: EdgeInsets.zero,
                                          leading: const Icon(
                                            Icons.download_for_offline_outlined,
                                          ),
                                          title: Text(item.$1),
                                          subtitle: Text(
                                            '${item.$2}\n${item.$3}',
                                          ),
                                          trailing: const Icon(
                                            Icons.open_in_new,
                                          ),
                                        ),
                                      ),
                                    ),
                                  )
                                  .toList(),
                        ),
                        if (state.errorMessage != null) ...[
                          const SizedBox(height: 22),
                          ErrorCard(message: state.errorMessage!),
                        ],
                      ],
                    ),
                  ),
                ),
              ),
              if (state.isBusy)
                Container(
                  color: Colors.black.withValues(alpha: 0.35),
                  child: const Center(
                    child: LoadingCard(
                      message: 'Uploading and indexing NetCDF files...',
                    ),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}
