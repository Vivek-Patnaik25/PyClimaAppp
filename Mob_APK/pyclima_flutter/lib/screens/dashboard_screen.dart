import 'dart:math' as math;

import 'package:data_table_2/data_table_2.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:url_launcher/url_launcher.dart';

import '../models/app_models.dart';
import '../services/api_service.dart';
import '../state/app_state.dart';
import '../theme/app_theme.dart';
import '../widgets/charts.dart';
import '../widgets/globe_webview.dart';
import '../widgets/heatmap_chart.dart';
import '../widgets/ui_kit.dart';

class DashboardScreen extends ConsumerWidget {
  const DashboardScreen({super.key, required this.tabSlug});

  final String tabSlug;

  static const _sampleFiles = [
    (
      'Air Temp (NCEP)',
      'https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/surface/air.mon.mean.nc',
    ),
    (
      'Sea Surface Temp',
      'https://downloads.psl.noaa.gov/Datasets/noaa.ersst.v5/sst.mnmean.nc',
    ),
    (
      'Precipitation',
      'https://downloads.psl.noaa.gov/Datasets/cmap/enh/precip.mon.mean.nc',
    ),
    (
      'U-Wind 850hPa',
      'https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/pressure/uwnd.mon.mean.nc',
    ),
    (
      'Xarray example',
      'https://github.com/pydata/xarray/raw/main/ci/requirements/air_temperature.nc',
    ),
  ];

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(appStateProvider);
    final controller = ref.read(appStateProvider.notifier);
    final api = ref.read(apiServiceProvider);
    final tabs = _tabsFor(state.viewMode);
    final currentIndex = tabs.indexWhere((tab) => tab.slug == tabSlug);
    final resolvedIndex = currentIndex == -1 ? 0 : currentIndex;
    final currentTab = tabs[resolvedIndex];
    final active = state.activeDatasetSummary;
    final wide = MediaQuery.sizeOf(context).width > 1180;

    return AppBackground(
      child: Scaffold(
        backgroundColor: Colors.transparent,
        drawer:
            wide
                ? null
                : Drawer(
                  child: SafeArea(
                    child: _Sidebar(
                      state: state,
                      controller: controller,
                      api: api,
                    ),
                  ),
                ),
        bottomNavigationBar:
            wide
                ? null
                : NavigationBar(
                  selectedIndex: resolvedIndex,
                  onDestinationSelected:
                      (index) => context.go('/home/${tabs[index].slug}'),
                  destinations: [
                    for (final tab in tabs)
                      NavigationDestination(
                        icon: Icon(tab.icon),
                        label: tab.shortLabel,
                      ),
                  ],
                ),
        body: SafeArea(
          child: Stack(
            children: [
              Row(
                children: [
                  if (wide)
                    SizedBox(
                      width: 308,
                      child: Padding(
                        padding: const EdgeInsets.all(20),
                        child: _Sidebar(
                          state: state,
                          controller: controller,
                          api: api,
                        ),
                      ),
                    ),
                  Expanded(
                    child: Padding(
                      padding: const EdgeInsets.all(20),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Row(
                            children: [
                              if (!wide)
                                Builder(
                                  builder:
                                      (context) => IconButton(
                                        onPressed:
                                            () =>
                                                Scaffold.of(
                                                  context,
                                                ).openDrawer(),
                                        icon: const Icon(Icons.menu),
                                      ),
                                ),
                              Expanded(
                                child: SectionHeading(
                                  title: currentTab.label,
                                  subtitle:
                                      active == null
                                          ? 'Upload a NetCDF file to begin.'
                                          : '${active.filename} • ${state.selectedVariable ?? 'No variable selected'}',
                                ),
                              ),
                            ],
                          ),
                          if (wide) ...[
                            const SizedBox(height: 16),
                            Wrap(
                              spacing: 10,
                              runSpacing: 10,
                              children: [
                                for (final tab in tabs)
                                  ChoiceChip(
                                    label: Text(tab.label),
                                    selected: tab.slug == currentTab.slug,
                                    onSelected:
                                        (_) => context.go('/home/${tab.slug}'),
                                  ),
                              ],
                            ),
                          ],
                          const SizedBox(height: 18),
                          if (active != null) _DatasetOverview(summary: active),
                          const SizedBox(height: 18),
                          Expanded(
                            child: SingleChildScrollView(
                              child:
                                  active == null ||
                                          state.selectedVariable == null
                                      ? const ErrorCard(
                                        message:
                                            'No active dataset is available. Use the sidebar to upload NetCDF files first.',
                                      )
                                      : _TabBody(
                                        slug: currentTab.slug,
                                        state: state,
                                        controller: controller,
                                      ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
              if (state.isBusy)
                Container(
                  color: Colors.black.withValues(alpha: 0.32),
                  child: const Center(
                    child: LoadingCard(
                      message:
                          'Processing files and refreshing the dashboard...',
                    ),
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }

  List<_DashboardTab> _tabsFor(ViewMode mode) => [
    const _DashboardTab('map-atlas', 'Map Atlas', 'Map', Icons.public),
    const _DashboardTab('time-studio', 'Time Studio', 'Time', Icons.show_chart),
    _DashboardTab(
      'ml-insights',
      mode == ViewMode.student
          ? 'ML Insights (Guided)'
          : 'ML Insights (Advanced)',
      'ML',
      Icons.psychology_alt_outlined,
    ),
    _DashboardTab(
      'compare-lab',
      mode == ViewMode.student ? 'Compare Lab' : 'Compare Lab (Research)',
      'Compare',
      Icons.compare_arrows,
    ),
    const _DashboardTab(
      'story-mode',
      'Story Mode',
      'Story',
      Icons.menu_book_outlined,
    ),
    const _DashboardTab('orbit-3d', '3D Orbit', '3D', Icons.travel_explore),
    const _DashboardTab(
      'dataset-intel',
      'Dataset Intel',
      'Intel',
      Icons.dataset_outlined,
    ),
  ];
}

class _Sidebar extends ConsumerWidget {
  const _Sidebar({
    required this.state,
    required this.controller,
    required this.api,
  });

  final AppState state;
  final AppStateController controller;
  final ApiService api;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final active = state.activeDatasetSummary;
    final health = ref.watch(healthProvider);
    final modeColor =
        state.viewMode == ViewMode.student
            ? AppColors.electric
            : AppColors.lime;

    return GlassCard(
      accent: modeColor,
      child: SingleChildScrollView(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'PyClima Explorer+',
              style: Theme.of(context).textTheme.headlineSmall,
            ),
            const SizedBox(height: 6),
            Text(
              'Visual Analytics Lab',
              style: Theme.of(
                context,
              ).textTheme.bodyMedium?.copyWith(color: AppColors.textMuted),
            ),
            const SizedBox(height: 14),
            Wrap(
              spacing: 10,
              runSpacing: 10,
              children: [
                BadgePill(
                  label: '${state.viewMode.label} View',
                  color: modeColor,
                ),
                BadgePill(
                  label: health.when(
                    data: (ok) => ok ? 'API Online' : 'API Offline',
                    error: (_, __) => 'API Offline',
                    loading: () => 'Checking API',
                  ),
                  color: AppColors.badgeCyan,
                ),
              ],
            ),
            const SizedBox(height: 18),
            FilledButton.icon(
              onPressed: () => controller.pickAndUpload(api),
              icon: const Icon(Icons.upload_file_outlined),
              label: const Text('Upload NetCDF'),
            ),
            const SizedBox(height: 10),
            OutlinedButton.icon(
              onPressed: () => controller.clearSession(api),
              icon: const Icon(Icons.layers_clear_outlined),
              label: const Text('Clear Session'),
            ),
            const SizedBox(height: 10),
            TextButton(
              onPressed: () async {
                await controller.switchView();
                if (context.mounted) context.go('/gate');
              },
              child: const Text('Switch View'),
            ),
            const SizedBox(height: 18),
            TextFormField(
              initialValue: state.apiBaseUrl,
              onFieldSubmitted: controller.setApiBaseUrl,
              decoration: const InputDecoration(
                labelText: 'API Base URL',
                hintText: 'http://10.0.2.2:8000/api',
              ),
            ),
            const SizedBox(height: 18),
            Text('Settings', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 12),
            Slider(
              value: state.anomalyThreshold,
              min: state.viewMode == ViewMode.student ? 1.0 : 0.5,
              max: state.viewMode == ViewMode.student ? 4.0 : 6.0,
              divisions: state.viewMode == ViewMode.student ? 15 : 55,
              label: state.anomalyThreshold.toStringAsFixed(1),
              onChanged: controller.setAnomalyThreshold,
            ),
            Text(
              'Anomaly threshold: ${state.anomalyThreshold.toStringAsFixed(1)}σ',
              style: Theme.of(
                context,
              ).textTheme.bodySmall?.copyWith(color: AppColors.textMuted),
            ),
            const SizedBox(height: 12),
            DropdownButtonFormField<String>(
              value:
                  state.viewMode.colorscales.contains(state.colorscale)
                      ? state.colorscale
                      : state.viewMode.colorscales.first,
              decoration: const InputDecoration(
                labelText: 'Heatmap colorscale',
              ),
              items: [
                for (final scale in state.viewMode.colorscales)
                  DropdownMenuItem(value: scale, child: Text(scale)),
              ],
              onChanged: (value) {
                if (value != null) controller.setColorscale(value);
              },
            ),
            const SizedBox(height: 12),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              value: state.showGrid,
              onChanged: controller.setShowGrid,
              title: const Text('Show map grid lines'),
            ),
            if (active != null && active.timeSteps > 1) ...[
              const SizedBox(height: 18),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                value: state.timeFilterEnabled,
                onChanged: controller.setTimeFilterEnabled,
                title: const Text('Apply time range to all plots'),
              ),
              if (state.timeFilterEnabled)
                RangeSlider(
                  values: RangeValues(
                    state.timeStartIdx.toDouble(),
                    state.timeEndIdx.toDouble(),
                  ),
                  min: 0,
                  max: math.max(1, active.timeSteps - 1).toDouble(),
                  divisions: math.max(1, active.timeSteps - 1),
                  labels: RangeLabels(
                    _timeLabel(active, state.timeStartIdx),
                    _timeLabel(active, state.timeEndIdx),
                  ),
                  onChanged:
                      (value) => controller.setTimeWindow(
                        value.start.round(),
                        value.end.round(),
                      ),
                ),
            ],
            if (state.datasets.isNotEmpty) ...[
              const SizedBox(height: 18),
              DropdownButtonFormField<String>(
                value: state.activeDataset,
                decoration: const InputDecoration(labelText: 'Active dataset'),
                items: [
                  for (final dataset in state.datasets)
                    DropdownMenuItem(
                      value: dataset.filename,
                      child: Text(dataset.filename),
                    ),
                ],
                onChanged: (value) {
                  if (value != null) controller.setActiveDataset(value);
                },
              ),
              const SizedBox(height: 12),
              DropdownButtonFormField<String>(
                value: state.selectedVariable,
                decoration: const InputDecoration(
                  labelText: 'Climate variable',
                ),
                items: [
                  for (final variable in state.availableVariables)
                    DropdownMenuItem(value: variable, child: Text(variable)),
                ],
                onChanged: (value) {
                  if (value != null) controller.setSelectedVariable(value);
                },
              ),
            ],
            const SizedBox(height: 18),
            Text(
              'Sample NetCDF Files',
              style: Theme.of(context).textTheme.titleMedium,
            ),
            const SizedBox(height: 10),
            for (final item in DashboardScreen._sampleFiles)
              Padding(
                padding: const EdgeInsets.only(bottom: 8),
                child: InkWell(
                  onTap: () => launchUrl(Uri.parse(item.$2)),
                  child: Text(
                    item.$1,
                    style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                      color: AppColors.badgeBlue,
                      decoration: TextDecoration.underline,
                    ),
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }

  String _timeLabel(DatasetSummary summary, int index) {
    if (summary.timeLabels.isNotEmpty && index < summary.timeLabels.length) {
      return summary.timeLabels[index];
    }
    return 'Step $index';
  }
}

class _DatasetOverview extends StatelessWidget {
  const _DatasetOverview({required this.summary});

  final DatasetSummary summary;

  @override
  Widget build(BuildContext context) {
    return Wrap(
      spacing: 14,
      runSpacing: 14,
      children: [
        MetricCard(
          title: 'Variables',
          value: '${summary.variables.length}',
          accent: AppColors.electric,
        ),
        MetricCard(
          title: 'Lat points',
          value: '${summary.latCount}',
          accent: AppColors.cyan,
        ),
        MetricCard(
          title: 'Lon points',
          value: '${summary.lonCount}',
          accent: AppColors.lime,
        ),
        MetricCard(
          title: 'Time steps',
          value: '${summary.timeSteps}',
          accent: AppColors.amber,
        ),
        MetricCard(
          title: 'Data size',
          value: '${summary.sizeMb.toStringAsFixed(1)} MB',
          accent: AppColors.rose,
        ),
      ],
    );
  }
}

class _DashboardTab {
  const _DashboardTab(this.slug, this.label, this.shortLabel, this.icon);

  final String slug;
  final String label;
  final String shortLabel;
  final IconData icon;
}

class _TabBody extends ConsumerWidget {
  const _TabBody({
    required this.slug,
    required this.state,
    required this.controller,
  });

  final String slug;
  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    switch (slug) {
      case 'map-atlas':
        return _MapAtlasTab(state: state, controller: controller);
      case 'time-studio':
        return _TimeStudioTab(state: state, controller: controller);
      case 'ml-insights':
        return _MlInsightsTab(state: state, controller: controller);
      case 'compare-lab':
        return _CompareTab(state: state, controller: controller);
      case 'story-mode':
        return _StoryModeTab(state: state, controller: controller);
      case 'orbit-3d':
        return _OrbitTab(state: state, controller: controller);
      case 'dataset-intel':
        return _DatasetIntelTab(state: state);
      default:
        return const SizedBox.shrink();
    }
  }
}

class _MapAtlasTab extends ConsumerWidget {
  const _MapAtlasTab({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final heatmap = ref.watch(heatmapProvider);
    final pointSeries = ref.watch(pointSeriesProvider);
    final labels = _visibleLabels(state);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.electric,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Spatial Heatmap + Click-to-Analyze',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  FilledButton.icon(
                    onPressed:
                        state.visibleTimeSteps <= 1
                            ? null
                            : controller.toggleMapPlayback,
                    icon: Icon(
                      state.mapPlaying ? Icons.stop : Icons.play_arrow,
                    ),
                    label: Text(state.mapPlaying ? 'Stop' : 'Play'),
                  ),
                  const SizedBox(width: 12),
                  DropdownButton<String>(
                    value: state.mapSpeed,
                    items: const [
                      DropdownMenuItem(value: 'slow', child: Text('Slow')),
                      DropdownMenuItem(value: 'normal', child: Text('Normal')),
                      DropdownMenuItem(value: 'fast', child: Text('Fast')),
                    ],
                    onChanged: (value) {
                      if (value != null) controller.setMapSpeed(value);
                    },
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      children: [
                        Slider(
                          value: state.mapFrame.toDouble(),
                          min: 0,
                          max: math.max(0, state.visibleMaxIndex).toDouble(),
                          divisions: math.max(1, state.visibleMaxIndex),
                          label:
                              labels.isEmpty
                                  ? '${state.mapFrame}'
                                  : labels[state.mapFrame
                                      .clamp(0, labels.length - 1)
                                      .toInt()],
                          onChanged:
                              state.mapPlaying
                                  ? null
                                  : (value) =>
                                      controller.setMapFrame(value.round()),
                        ),
                        Align(
                          alignment: Alignment.centerLeft,
                          child: Text(
                            labels.isEmpty
                                ? 'Frame ${state.mapFrame + 1}/${math.max(1, state.visibleTimeSteps)}'
                                : '${labels[state.mapFrame.clamp(0, labels.length - 1).toInt()]} • Frame ${state.mapFrame + 1}/${math.max(1, state.visibleTimeSteps)}',
                            style: Theme.of(context).textTheme.bodySmall
                                ?.copyWith(color: AppColors.textMuted),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        heatmap.when(
          data: (data) {
            if (data == null) {
              return const ErrorCard(
                message:
                    'Heatmap data is not available for the current selection.',
              );
            }
            final flat =
                data.values.expand((row) => row).whereType<double>().toList();
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                GlassCard(
                  accent: AppColors.cyan,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        data.dateLabel,
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      const SizedBox(height: 12),
                      ClimateHeatmap(
                        data: data,
                        colorscale: state.colorscale,
                        showGrid: state.showGrid,
                        selectedLat: state.selectedLat,
                        selectedLon: state.selectedLon,
                        onTap: controller.setSelectedPoint,
                      ),
                      const SizedBox(height: 14),
                      HeatmapLegend(
                        colorscale: state.colorscale,
                        minValue: data.vmin,
                        maxValue: data.vmax,
                        units: data.units,
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                Wrap(
                  spacing: 14,
                  runSpacing: 14,
                  children: [
                    MetricCard(
                      title: 'Min',
                      value:
                          flat.isEmpty
                              ? '0'
                              : flat.reduce(math.min).toStringAsFixed(3),
                      accent: AppColors.electric,
                    ),
                    MetricCard(
                      title: 'Max',
                      value:
                          flat.isEmpty
                              ? '0'
                              : flat.reduce(math.max).toStringAsFixed(3),
                      accent: AppColors.rose,
                    ),
                    MetricCard(
                      title: 'Mean',
                      value:
                          flat.isEmpty
                              ? '0'
                              : (flat.reduce((a, b) => a + b) / flat.length)
                                  .toStringAsFixed(3),
                      accent: AppColors.cyan,
                    ),
                    MetricCard(
                      title: 'Cells',
                      value: '${data.latCount * data.lonCount}',
                      accent: AppColors.lime,
                    ),
                  ],
                ),
              ],
            );
          },
          loading:
              () => const LoadingCard(
                message: 'Rendering the active spatial frame...',
              ),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
        const SizedBox(height: 18),
        pointSeries.when(
          data: (data) {
            if (data == null) {
              return const GlassCard(
                accent: AppColors.amber,
                child: Text(
                  'Tap any map cell to run a local climate trend analysis for the nearest lat/lon grid point.',
                ),
              );
            }
            final anomalyDots = <int>{};
            for (var i = 0; i < data.anomalyMask.length; i++) {
              if (data.anomalyMask[i]) anomalyDots.add(i);
            }
            return GlassCard(
              accent: AppColors.amber,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Local Climate Impact Explorer • ${data.actualLat?.toStringAsFixed(2) ?? '--'}°, ${data.actualLon?.toStringAsFixed(2) ?? '--'}°',
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  const SizedBox(height: 12),
                  Wrap(
                    spacing: 12,
                    runSpacing: 12,
                    children: [
                      MetricCard(
                        title: 'Trend',
                        value: data.slope >= 0 ? 'Rising' : 'Falling',
                        delta: data.slope.toStringAsFixed(4),
                        accent: AppColors.electric,
                      ),
                      MetricCard(
                        title: 'Total change',
                        value: data.totalChange.toStringAsFixed(3),
                        accent: AppColors.cyan,
                      ),
                      MetricCard(
                        title: 'Anomalies',
                        value: '${data.anomalyCount}',
                        delta: '${data.anomalyPct.toStringAsFixed(1)}%',
                        accent: AppColors.rose,
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  ClimateLineChart(
                    labels: data.timeLabels,
                    series: [
                      LineSeriesSpec(
                        label: 'Local',
                        values: data.values,
                        color: AppColors.cyan,
                        showDotsAt: anomalyDots,
                      ),
                      LineSeriesSpec(
                        label: 'Trend',
                        values: data.trend,
                        color: AppColors.amber,
                        dashed: true,
                      ),
                    ],
                  ),
                ],
              ),
            );
          },
          loading: () => const SizedBox.shrink(),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
      ],
    );
  }
}

class _TimeStudioTab extends ConsumerWidget {
  const _TimeStudioTab({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final timeseries = ref.watch(timeSeriesProvider);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.cyan,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Temporal Analysis & Trend Detection',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              const SizedBox(height: 14),
              LayoutBuilder(
                builder: (context, constraints) {
                  final stacked = constraints.maxWidth < 720;
                  final dropdown = DropdownButtonFormField<String>(
                    value: state.timeAggregation,
                    decoration: const InputDecoration(
                      labelText: 'Spatial aggregation',
                    ),
                    items: const [
                      DropdownMenuItem(
                        value: 'mean',
                        child: Text('Global Mean'),
                      ),
                      DropdownMenuItem(value: 'max', child: Text('Global Max')),
                      DropdownMenuItem(value: 'min', child: Text('Global Min')),
                      DropdownMenuItem(value: 'std', child: Text('Global Std')),
                    ],
                    onChanged: (value) {
                      if (value != null) controller.setTimeAggregation(value);
                    },
                  );
                  final slider = Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Rolling average window: ${state.rollingWindow}'),
                      Slider(
                        min: 1,
                        max: 24,
                        divisions: 23,
                        value: state.rollingWindow.toDouble(),
                        onChanged:
                            (value) =>
                                controller.setRollingWindow(value.round()),
                      ),
                    ],
                  );
                  return stacked
                      ? Column(
                        children: [
                          dropdown,
                          const SizedBox(height: 12),
                          slider,
                        ],
                      )
                      : Row(
                        children: [
                          Expanded(child: dropdown),
                          const SizedBox(width: 16),
                          Expanded(child: slider),
                        ],
                      );
                },
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        timeseries.when(
          data: (data) {
            if (data == null) {
              return const ErrorCard(
                message: 'Time series data is not available.',
              );
            }
            final anomalyDots = <int>{};
            for (var i = 0; i < data.anomalyMask.length; i++) {
              if (data.anomalyMask[i]) anomalyDots.add(i);
            }
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                GlassCard(
                  accent: AppColors.electric,
                  child: ClimateLineChart(
                    labels: data.timeLabels,
                    series: [
                      LineSeriesSpec(
                        label: 'Observed',
                        values: data.values,
                        color: AppColors.electric,
                        showDotsAt: anomalyDots,
                      ),
                      if (state.rollingWindow > 1)
                        LineSeriesSpec(
                          label: 'Rolling',
                          values: data.rolling,
                          color: AppColors.cyan,
                        ),
                      LineSeriesSpec(
                        label: 'Trend',
                        values: data.trend,
                        color: AppColors.amber,
                        dashed: true,
                      ),
                    ],
                    height: 320,
                  ),
                ),
                const SizedBox(height: 16),
                Wrap(
                  spacing: 14,
                  runSpacing: 14,
                  children: [
                    MetricCard(
                      title: 'Slope',
                      value: data.slope.toStringAsFixed(4),
                      accent: AppColors.electric,
                    ),
                    MetricCard(
                      title: 'Total change',
                      value: data.totalChange.toStringAsFixed(3),
                      accent: AppColors.cyan,
                    ),
                    MetricCard(
                      title: 'Anomalies',
                      value: '${data.anomalyCount}',
                      delta: '${data.anomalyPct.toStringAsFixed(1)}%',
                      accent: AppColors.rose,
                    ),
                  ],
                ),
                if (data.monthlyMeans.any((value) => value != null)) ...[
                  const SizedBox(height: 16),
                  GlassCard(
                    accent: AppColors.lime,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Monthly Mean Breakdown',
                          style: Theme.of(context).textTheme.titleMedium,
                        ),
                        const SizedBox(height: 14),
                        ClimateBarChart(
                          labels: const [
                            'Jan',
                            'Feb',
                            'Mar',
                            'Apr',
                            'May',
                            'Jun',
                            'Jul',
                            'Aug',
                            'Sep',
                            'Oct',
                            'Nov',
                            'Dec',
                          ],
                          values: data.monthlyMeans,
                          color: AppColors.cyan,
                        ),
                      ],
                    ),
                  ),
                ],
              ],
            );
          },
          loading:
              () => const LoadingCard(
                message: 'Computing the global time series...',
              ),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
      ],
    );
  }
}

class _MlInsightsTab extends ConsumerWidget {
  const _MlInsightsTab({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.lime,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'ML Insights',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              const SizedBox(height: 14),
              SegmentedButton<int>(
                showSelectedIcon: false,
                segments: const [
                  ButtonSegment(value: 0, label: Text('Event Detector')),
                  ButtonSegment(value: 1, label: Text('Insight Layer')),
                  ButtonSegment(value: 2, label: Text('Model Comparison')),
                ],
                selected: {state.mlSubTab},
                onSelectionChanged:
                    (value) => controller.setMlSubTab(value.first),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        if (state.mlSubTab == 0)
          _EventDetectorView(state: state, controller: controller),
        if (state.mlSubTab == 1) _InsightLayerView(state: state),
        if (state.mlSubTab == 2)
          _ModelComparisonView(state: state, controller: controller),
      ],
    );
  }
}

class _EventDetectorView extends ConsumerWidget {
  const _EventDetectorView({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final events = ref.watch(eventsProvider);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.rose,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Climate Event Detector',
                style: Theme.of(context).textTheme.titleMedium,
              ),
              const SizedBox(height: 14),
              Text(
                'Anomaly threshold: ${state.eventThreshold.toStringAsFixed(1)}σ',
              ),
              Slider(
                min: 1.0,
                max: 4.0,
                divisions: 30,
                value: state.eventThreshold,
                onChanged: controller.setEventThreshold,
              ),
              Text('Minimum spell length: ${state.spellLength} steps'),
              Slider(
                min: 2,
                max: 10,
                divisions: 8,
                value: state.spellLength.toDouble(),
                onChanged: (value) => controller.setSpellLength(value.round()),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        events.when(
          data: (data) {
            if (data == null) {
              return const ErrorCard(message: 'No event data available.');
            }
            final eventDots = data.events.map((event) => event.step).toSet();
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Wrap(
                  spacing: 14,
                  runSpacing: 14,
                  children: [
                    MetricCard(
                      title: 'Total events',
                      value: '${data.summary['total'] ?? 0}',
                      accent: AppColors.rose,
                    ),
                    MetricCard(
                      title: 'Extreme anomalies',
                      value: '${data.summary['extreme_anomalies'] ?? 0}',
                      accent: AppColors.electric,
                    ),
                    MetricCard(
                      title: 'Record breaks',
                      value: '${data.summary['record_breaks'] ?? 0}',
                      accent: AppColors.amber,
                    ),
                    MetricCard(
                      title: 'Rapid shifts',
                      value: '${data.summary['rapid_shifts'] ?? 0}',
                      accent: AppColors.cyan,
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                GlassCard(
                  accent: AppColors.cyan,
                  child: ClimateLineChart(
                    labels: data.timeLabels,
                    series: [
                      LineSeriesSpec(
                        label: 'Observed',
                        values: data.tsValues,
                        color: AppColors.electric,
                        showDotsAt: eventDots,
                      ),
                      LineSeriesSpec(
                        label: 'Trend',
                        values: data.trend,
                        color: AppColors.amber,
                        dashed: true,
                      ),
                    ],
                    height: 320,
                  ),
                ),
                const SizedBox(height: 16),
                GlassCard(
                  accent: AppColors.amber,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Event Catalogue',
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      const SizedBox(height: 10),
                      Column(
                        children:
                            data.events
                                .take(24)
                                .map(
                                  (event) => ListTile(
                                    contentPadding: EdgeInsets.zero,
                                    title: Text(
                                      '${event.type} • ${event.date}',
                                    ),
                                    subtitle: Text(
                                      '${event.value} • ${event.zScore} • ${event.severity}',
                                    ),
                                  ),
                                )
                                .toList(),
                      ),
                    ],
                  ),
                ),
              ],
            );
          },
          loading:
              () => const LoadingCard(
                message: 'Detecting extreme events and warm spells...',
              ),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
      ],
    );
  }
}

class _InsightLayerView extends ConsumerWidget {
  const _InsightLayerView({required this.state});

  final AppState state;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final insight = ref.watch(insightProvider);
    return insight.when(
      data: (data) {
        if (data == null) {
          return const ErrorCard(message: 'No insight summary available.');
        }
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Wrap(
              spacing: 14,
              runSpacing: 14,
              children: [
                MetricCard(
                  title: 'Mean',
                  value: data.mean.toStringAsFixed(3),
                  accent: AppColors.electric,
                ),
                MetricCard(
                  title: 'Std dev',
                  value: data.std.toStringAsFixed(3),
                  accent: AppColors.cyan,
                ),
                MetricCard(
                  title: 'Recent delta',
                  value: data.recentDelta.toStringAsFixed(3),
                  accent: AppColors.amber,
                ),
                MetricCard(
                  title: 'SNR',
                  value: (data.signalToNoiseRatio ?? 0).toStringAsFixed(2),
                  accent: AppColors.lime,
                ),
              ],
            ),
            const SizedBox(height: 16),
            ...data.cards.map(
              (card) => Padding(
                padding: const EdgeInsets.only(bottom: 12),
                child: GlassCard(
                  accent: _toneColor(card.tone),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        card.title,
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      const SizedBox(height: 10),
                      Text(
                        card.body,
                        style: Theme.of(context).textTheme.bodyLarge?.copyWith(
                          color: AppColors.textMuted,
                          height: 1.55,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
            if (data.decadalMeans.isNotEmpty)
              GlassCard(
                accent: AppColors.cyan,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Decadal Means',
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    const SizedBox(height: 14),
                    ClimateBarChart(
                      labels:
                          data.decadalMeans.map((item) => item.label).toList(),
                      values:
                          data.decadalMeans.map((item) => item.mean).toList(),
                      color: AppColors.cyan,
                    ),
                  ],
                ),
              ),
          ],
        );
      },
      loading:
          () => const LoadingCard(
            message: 'Building the statistical insight layer...',
          ),
      error: (error, _) => ErrorCard(message: error.toString()),
    );
  }
}

class _ModelComparisonView extends ConsumerWidget {
  const _ModelComparisonView({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final models = ref.watch(modelsProvider);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.lime,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Forecast Horizon: ${state.forecastSteps} steps'),
              Slider(
                min: 5,
                max: 60,
                divisions: 55,
                value: state.forecastSteps.toDouble(),
                onChanged:
                    (value) => controller.setForecastSteps(value.round()),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        models.when(
          data: (data) {
            if (data == null) {
              return const ErrorCard(
                message: 'No model comparison data available.',
              );
            }
            final best = data.models[data.bestModel];
            final forecastLabels = [
              ...data.timeLabels,
              for (var i = 0; i < (best?.forecast.length ?? 0); i++)
                'F${i + 1}',
            ];
            final bestValues = [
              ...data.tsValues,
              ...(best?.forecast ?? const <double?>[]),
            ];
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Wrap(
                  spacing: 14,
                  runSpacing: 14,
                  children:
                      data.models.entries
                          .map(
                            (entry) => MetricCard(
                              title: entry.key,
                              value: entry.value.rmse.toStringAsFixed(4),
                              delta:
                                  entry.key == data.bestModel
                                      ? 'Best model'
                                      : null,
                              accent:
                                  entry.key == data.bestModel
                                      ? AppColors.lime
                                      : AppColors.electric,
                            ),
                          )
                          .toList(),
                ),
                const SizedBox(height: 16),
                GlassCard(
                  accent: AppColors.electric,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Best Model • ${data.bestModel}',
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      const SizedBox(height: 14),
                      ClimateLineChart(
                        labels: forecastLabels,
                        series: [
                          LineSeriesSpec(
                            label: 'Series',
                            values: bestValues,
                            color: AppColors.electric,
                          ),
                        ],
                        height: 320,
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),
                GlassCard(
                  accent: AppColors.amber,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Residuals for ${data.bestModel}',
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      const SizedBox(height: 14),
                      ClimateBarChart(
                        labels: [
                          for (var i = 0; i < data.residuals.length; i++)
                            'T${i + 1}',
                        ],
                        values: data.residuals,
                        color: AppColors.amber,
                      ),
                    ],
                  ),
                ),
              ],
            );
          },
          loading:
              () => const LoadingCard(
                message: 'Training forecast models and ranking RMSE...',
              ),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
      ],
    );
  }
}

class _CompareTab extends ConsumerWidget {
  const _CompareTab({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final compare = ref.watch(compareProvider);
    final active = state.activeDatasetSummary;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.amber,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Comparison Mode',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              const SizedBox(height: 14),
              SegmentedButton<CompareMode>(
                showSelectedIcon: false,
                segments: const [
                  ButtonSegment(
                    value: CompareMode.twoDatasets,
                    label: Text('Two Datasets'),
                  ),
                  ButtonSegment(
                    value: CompareMode.twoTimesteps,
                    label: Text('Two Timesteps'),
                  ),
                ],
                selected: {state.compareMode},
                onSelectionChanged:
                    (value) => controller.setCompareMode(value.first),
              ),
              const SizedBox(height: 14),
              if (state.compareMode == CompareMode.twoDatasets) ...[
                if (state.datasets.length < 2)
                  const Text('Upload at least two datasets to use this mode.')
                else
                  Row(
                    children: [
                      Expanded(
                        child: DropdownButtonFormField<String>(
                          value:
                              state.compareDatasetA ??
                              state.datasets.first.filename,
                          decoration: const InputDecoration(
                            labelText: 'Dataset A',
                          ),
                          items: [
                            for (final dataset in state.datasets)
                              DropdownMenuItem(
                                value: dataset.filename,
                                child: Text(dataset.filename),
                              ),
                          ],
                          onChanged: (value) {
                            if (value != null) {
                              controller.setCompareDatasetA(value);
                            }
                          },
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: DropdownButtonFormField<String>(
                          value:
                              state.compareDatasetB ??
                              state.datasets.last.filename,
                          decoration: const InputDecoration(
                            labelText: 'Dataset B',
                          ),
                          items: [
                            for (final dataset in state.datasets)
                              DropdownMenuItem(
                                value: dataset.filename,
                                child: Text(dataset.filename),
                              ),
                          ],
                          onChanged: (value) {
                            if (value != null) {
                              controller.setCompareDatasetB(value);
                            }
                          },
                        ),
                      ),
                    ],
                  ),
              ] else if (active != null && active.timeSteps > 1) ...[
                Text('Time step A: ${state.compareTimeIndexA}'),
                Slider(
                  min: 0,
                  max: math.max(1, active.timeSteps - 1).toDouble(),
                  divisions: math.max(1, active.timeSteps - 1),
                  value: state.compareTimeIndexA.toDouble(),
                  onChanged:
                      (value) => controller.setCompareTimeA(value.round()),
                ),
                Text('Time step B: ${state.compareTimeIndexB}'),
                Slider(
                  min: 0,
                  max: math.max(1, active.timeSteps - 1).toDouble(),
                  divisions: math.max(1, active.timeSteps - 1),
                  value: state.compareTimeIndexB.toDouble(),
                  onChanged:
                      (value) => controller.setCompareTimeB(value.round()),
                ),
              ],
            ],
          ),
        ),
        const SizedBox(height: 16),
        compare.when(
          data: (data) {
            if (data == null) {
              return const ErrorCard(
                message:
                    'Comparison data is not available for the current mode.',
              );
            }
            final heatmapA = HeatmapData(
              lats: data.lats,
              lons: data.lons,
              values: data.zA,
              vmin: jsonDouble(data.statsA['mean']) ?? 0,
              vmax: jsonDouble(data.statsB['mean']) ?? 1,
              units: data.units,
              dateLabel: data.labelA,
              latCount: data.zA.length,
              lonCount: data.zA.isEmpty ? 0 : data.zA.first.length,
            );
            final heatmapB = HeatmapData(
              lats: data.lats,
              lons: data.lons,
              values: data.zB,
              vmin: jsonDouble(data.statsA['mean']) ?? 0,
              vmax: jsonDouble(data.statsB['mean']) ?? 1,
              units: data.units,
              dateLabel: data.labelB,
              latCount: data.zB.length,
              lonCount: data.zB.isEmpty ? 0 : data.zB.first.length,
            );
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Wrap(
                  spacing: 16,
                  runSpacing: 16,
                  children: [
                    SizedBox(
                      width: 460,
                      child: _compareCard(
                        context,
                        heatmapA,
                        data.labelA,
                        AppColors.electric,
                        state.colorscale,
                      ),
                    ),
                    SizedBox(
                      width: 460,
                      child: _compareCard(
                        context,
                        heatmapB,
                        data.labelB,
                        AppColors.cyan,
                        state.colorscale,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                if (data.diff != null)
                  GlassCard(
                    accent: AppColors.rose,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Difference Map (B - A)',
                          style: Theme.of(context).textTheme.titleMedium,
                        ),
                        const SizedBox(height: 14),
                        ClimateHeatmap(
                          data: HeatmapData(
                            lats: data.lats,
                            lons: data.lons,
                            values: data.diff!,
                            vmin:
                                -((jsonDouble(data.diffStats['max_anomaly']) ??
                                    1)),
                            vmax:
                                jsonDouble(data.diffStats['max_anomaly']) ?? 1,
                            units: data.units,
                            dateLabel: '${data.labelB} - ${data.labelA}',
                            latCount: data.diff!.length,
                            lonCount:
                                data.diff!.isEmpty
                                    ? 0
                                    : data.diff!.first.length,
                          ),
                          colorscale: 'RdBu_r',
                          height: 300,
                        ),
                      ],
                    ),
                  )
                else
                  ErrorCard(
                    message:
                        'Grids differ in shape (${data.shapeA} vs ${data.shapeB}). Difference map is unavailable.',
                  ),
              ],
            );
          },
          loading:
              () => const LoadingCard(
                message:
                    'Comparing datasets and computing difference statistics...',
              ),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
      ],
    );
  }

  Widget _compareCard(
    BuildContext context,
    HeatmapData data,
    String title,
    Color accent,
    String colorscale,
  ) {
    return GlassCard(
      accent: accent,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(title, style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 12),
          ClimateHeatmap(data: data, colorscale: colorscale, height: 280),
        ],
      ),
    );
  }
}

class _StoryModeTab extends ConsumerWidget {
  const _StoryModeTab({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final story = ref.watch(storyProvider);
    return story.when(
      data: (data) {
        if (data == null) {
          return const ErrorCard(message: 'Story mode data is not available.');
        }
        final chapters = _buildStoryChapters(data);
        final index =
            state.storyChapter
                .clamp(0, math.max(0, chapters.length - 1))
                .toInt();
        final chapter = chapters[index];
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            GlassCard(
              accent: chapter.accent,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  BadgePill(
                    label: 'Chapter ${index + 1} of ${chapters.length}',
                    color: chapter.accent,
                  ),
                  const SizedBox(height: 14),
                  Text(
                    chapter.title,
                    style: Theme.of(context).textTheme.titleLarge,
                  ),
                  const SizedBox(height: 12),
                  Text(
                    chapter.body,
                    style: Theme.of(context).textTheme.bodyLarge?.copyWith(
                      color: AppColors.textMuted,
                      height: 1.6,
                    ),
                  ),
                  const SizedBox(height: 18),
                  Row(
                    children: [
                      OutlinedButton(
                        onPressed:
                            index == 0
                                ? null
                                : () => controller.setStoryChapter(index - 1),
                        child: const Text('Previous'),
                      ),
                      const SizedBox(width: 12),
                      FilledButton(
                        onPressed:
                            index >= chapters.length - 1
                                ? null
                                : () => controller.setStoryChapter(index + 1),
                        child: const Text('Next'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: 16),
            chapter.builder(context),
          ],
        );
      },
      loading:
          () => const LoadingCard(
            message: 'Composing the guided climate narrative...',
          ),
      error: (error, _) => ErrorCard(message: error.toString()),
    );
  }

  List<_StoryChapter> _buildStoryChapters(StoryData data) {
    final chapters = <_StoryChapter>[
      _StoryChapter(
        title: 'Meet the Dataset',
        body:
            '${data.longName} spans ${data.timeLabels.firstOrNull ?? 'start'} to ${data.timeLabels.lastOrNull ?? 'end'} with ${data.timeLabels.length} time steps.',
        accent: AppColors.electric,
        builder:
            (context) => GlassCard(
              accent: AppColors.electric,
              child: ClimateLineChart(
                labels: data.timeLabels,
                series: [
                  LineSeriesSpec(
                    label: 'Series',
                    values: data.tsValues,
                    color: AppColors.electric,
                  ),
                ],
                height: 320,
              ),
            ),
      ),
      _StoryChapter(
        title: 'The Long-Term Trend',
        body:
            'The record shows a ${data.slope >= 0 ? 'rising' : 'falling'} trend with total change ${data.totalChange.toStringAsFixed(3)} ${data.units}.',
        accent: AppColors.amber,
        builder:
            (context) => GlassCard(
              accent: AppColors.amber,
              child: ClimateLineChart(
                labels: data.timeLabels,
                series: [
                  LineSeriesSpec(
                    label: 'Observed',
                    values: data.tsValues,
                    color: AppColors.electric,
                  ),
                  LineSeriesSpec(
                    label: 'Trend',
                    values: data.trend,
                    color: AppColors.amber,
                    dashed: true,
                  ),
                ],
                height: 320,
              ),
            ),
      ),
      _StoryChapter(
        title: 'Anomaly Landscape',
        body:
            '${data.anomalyCount} anomalous time steps were found above the ${data.anomalyThreshold.toStringAsFixed(1)}σ threshold.',
        accent: AppColors.rose,
        builder:
            (context) => GlassCard(
              accent: AppColors.rose,
              child: ClimateBarChart(
                labels: data.timeLabels,
                values: data.zScores,
                color: AppColors.rose,
                height: 260,
              ),
            ),
      ),
    ];
    for (final event in data.topHotEvents) {
      chapters.add(
        _StoryChapter(
          title: 'Hot Event • ${event.date}',
          body:
              'A high-end anomaly reached ${event.value.toStringAsFixed(3)} ${data.units} with Z-score ${event.zScore.toStringAsFixed(2)}.',
          accent: AppColors.rose,
          builder:
              (context) => GlassCard(
                accent: AppColors.rose,
                child: ClimateHeatmap(
                  data: HeatmapData(
                    lats: event.spatialLats,
                    lons: event.spatialLons,
                    values: event.spatialZ,
                    vmin: -3,
                    vmax: 3,
                    units: data.units,
                    dateLabel: event.date,
                    latCount: event.spatialZ.length,
                    lonCount:
                        event.spatialZ.isEmpty
                            ? 0
                            : event.spatialZ.first.length,
                  ),
                  colorscale: 'RdBu_r',
                  height: 320,
                ),
              ),
        ),
      );
    }
    if (data.topColdEvents.isNotEmpty) {
      final cold = data.topColdEvents.first;
      chapters.add(
        _StoryChapter(
          title: 'Coldest Event • ${cold.date}',
          body:
              'The strongest negative anomaly fell to ${cold.value.toStringAsFixed(3)} ${data.units} with Z-score ${cold.zScore.toStringAsFixed(2)}.',
          accent: AppColors.cyan,
          builder:
              (context) => GlassCard(
                accent: AppColors.cyan,
                child: ClimateHeatmap(
                  data: HeatmapData(
                    lats: cold.spatialLats,
                    lons: cold.spatialLons,
                    values: cold.spatialZ,
                    vmin: -3,
                    vmax: 3,
                    units: data.units,
                    dateLabel: cold.date,
                    latCount: cold.spatialZ.length,
                    lonCount:
                        cold.spatialZ.isEmpty ? 0 : cold.spatialZ.first.length,
                  ),
                  colorscale: 'RdBu_r',
                  height: 320,
                ),
              ),
        ),
      );
    }
    chapters.add(
      _StoryChapter(
        title: 'The Outlook',
        body:
            'The 30-step linear forecast extends the current trend with a confidence envelope.',
        accent: AppColors.lime,
        builder:
            (context) => GlassCard(
              accent: AppColors.lime,
              child: ClimateLineChart(
                labels: [
                  ...data.timeLabels,
                  for (var i = 0; i < data.forecast.futureValues.length; i++)
                    'F${i + 1}',
                ],
                series: [
                  LineSeriesSpec(
                    label: 'Historical',
                    values: data.tsValues,
                    color: AppColors.electric,
                  ),
                  LineSeriesSpec(
                    label: 'Forecast',
                    values: [
                      ...List<double?>.filled(data.tsValues.length, null),
                      ...data.forecast.futureValues,
                    ],
                    color: AppColors.lime,
                  ),
                ],
                height: 320,
              ),
            ),
      ),
    );
    return chapters;
  }
}

class _OrbitTab extends ConsumerWidget {
  const _OrbitTab({required this.state, required this.controller});

  final AppState state;
  final AppStateController controller;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final globe = ref.watch(globeProvider);
    final labels = _visibleLabels(state);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.cyan,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                '3D Globe + Terrain',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  FilledButton.icon(
                    onPressed:
                        state.visibleTimeSteps <= 1
                            ? null
                            : controller.toggleGlobePlayback,
                    icon: Icon(
                      state.globePlaying ? Icons.stop : Icons.play_arrow,
                    ),
                    label: Text(state.globePlaying ? 'Stop' : 'Play'),
                  ),
                  const SizedBox(width: 12),
                  DropdownButton<String>(
                    value: state.globeSpeed,
                    items: const [
                      DropdownMenuItem(value: 'slow', child: Text('Slow')),
                      DropdownMenuItem(value: 'normal', child: Text('Normal')),
                      DropdownMenuItem(value: 'fast', child: Text('Fast')),
                    ],
                    onChanged: (value) {
                      if (value != null) controller.setGlobeSpeed(value);
                    },
                  ),
                ],
              ),
              Slider(
                value: state.globeFrame.toDouble(),
                min: 0,
                max: math.max(0, state.visibleMaxIndex).toDouble(),
                divisions: math.max(1, state.visibleMaxIndex),
                label:
                    labels.isEmpty
                        ? null
                        : labels[state.globeFrame
                            .clamp(0, labels.length - 1)
                            .toInt()],
                onChanged:
                    state.globePlaying
                        ? null
                        : (value) => controller.setGlobeFrame(value.round()),
              ),
              Text('Point cap: ${state.globePointCap}'),
              Slider(
                min: 3000,
                max: 50000,
                divisions: 47,
                value: state.globePointCap.toDouble(),
                onChanged:
                    (value) => controller.setGlobePointCap(value.round()),
              ),
              Text('Terrain samples: ${state.terrainMaxPoints}'),
              Slider(
                min: 30,
                max: 120,
                divisions: 18,
                value: state.terrainMaxPoints.toDouble(),
                onChanged:
                    (value) => controller.setTerrainMaxPoints(value.round()),
              ),
              Text(
                'Vertical exaggeration: ${state.zExaggeration.toStringAsFixed(1)}',
              ),
              Slider(
                min: 0.1,
                max: 5.0,
                divisions: 49,
                value: state.zExaggeration,
                onChanged: controller.setZExaggeration,
              ),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                value: state.showContour,
                onChanged: controller.setShowContour,
                title: const Text('Contour lines'),
              ),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                value: state.wireframe,
                onChanged: controller.setWireframe,
                title: const Text('Wireframe'),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        globe.when(
          data: (data) {
            if (data == null) {
              return const ErrorCard(
                message: '3D globe data is not available.',
              );
            }
            return GlassCard(
              accent: AppColors.electric,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    data.dateLabel,
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  const SizedBox(height: 14),
                  GlobeWebView(
                    data: data,
                    colorscale: state.colorscale,
                    zExaggeration: state.zExaggeration,
                    showContour: state.showContour,
                    wireframe: state.wireframe,
                  ),
                ],
              ),
            );
          },
          loading:
              () => const LoadingCard(
                message: 'Preparing globe points and terrain surfaces...',
              ),
          error: (error, _) => ErrorCard(message: error.toString()),
        ),
      ],
    );
  }
}

class _DatasetIntelTab extends StatelessWidget {
  const _DatasetIntelTab({required this.state});

  final AppState state;

  @override
  Widget build(BuildContext context) {
    final summary = state.activeDatasetSummary;
    if (summary == null) {
      return const ErrorCard(message: 'No dataset metadata is loaded.');
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        GlassCard(
          accent: AppColors.electric,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Global Attributes',
                style: Theme.of(context).textTheme.titleMedium,
              ),
              const SizedBox(height: 12),
              SizedBox(
                height: 280,
                child: DataTable2(
                  columns: const [
                    DataColumn2(label: Text('Attribute')),
                    DataColumn2(label: Text('Value'), size: ColumnSize.L),
                  ],
                  rows:
                      summary.globalAttrs.entries
                          .map(
                            (entry) => DataRow(
                              cells: [
                                DataCell(Text(entry.key)),
                                DataCell(Text(entry.value.toString())),
                              ],
                            ),
                          )
                          .toList(),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        GlassCard(
          accent: AppColors.cyan,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Variables', style: Theme.of(context).textTheme.titleMedium),
              const SizedBox(height: 12),
              SizedBox(
                height: 280,
                child: DataTable2(
                  columns: const [
                    DataColumn2(label: Text('Variable')),
                    DataColumn2(label: Text('Long name'), size: ColumnSize.L),
                    DataColumn2(label: Text('Units')),
                    DataColumn2(label: Text('Shape')),
                  ],
                  rows:
                      summary.variablesDetail
                          .map(
                            (detail) => DataRow(
                              cells: [
                                DataCell(Text(detail.name)),
                                DataCell(Text(detail.longName)),
                                DataCell(Text(detail.units)),
                                DataCell(Text(detail.shape.join(' × '))),
                              ],
                            ),
                          )
                          .toList(),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        GlassCard(
          accent: AppColors.lime,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Coordinates',
                style: Theme.of(context).textTheme.titleMedium,
              ),
              const SizedBox(height: 12),
              SizedBox(
                height: 220,
                child: DataTable2(
                  columns: const [
                    DataColumn2(label: Text('Coordinate')),
                    DataColumn2(label: Text('Size')),
                    DataColumn2(label: Text('Min')),
                    DataColumn2(label: Text('Max')),
                    DataColumn2(label: Text('dtype')),
                  ],
                  rows:
                      summary.coordinates
                          .map(
                            (coord) => DataRow(
                              cells: [
                                DataCell(Text(coord.name)),
                                DataCell(Text('${coord.size}')),
                                DataCell(Text('${coord.min ?? ''}')),
                                DataCell(Text('${coord.max ?? ''}')),
                                DataCell(Text(coord.dtype)),
                              ],
                            ),
                          )
                          .toList(),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _StoryChapter {
  const _StoryChapter({
    required this.title,
    required this.body,
    required this.accent,
    required this.builder,
  });

  final String title;
  final String body;
  final Color accent;
  final WidgetBuilder builder;
}

List<String> _visibleLabels(AppState state) {
  final summary = state.activeDatasetSummary;
  if (summary == null || summary.timeLabels.isEmpty) {
    return [
      for (var index = 0; index < math.max(1, state.visibleTimeSteps); index++)
        'Step $index',
    ];
  }
  if (!state.timeFilterEnabled) return summary.timeLabels;
  return summary.timeLabels.sublist(
    state.timeStartIdx,
    math.min(summary.timeLabels.length, state.timeEndIdx + 1),
  );
}

Color _toneColor(String tone) {
  switch (tone) {
    case 'amber':
      return AppColors.amber;
    case 'green':
      return AppColors.lime;
    case 'rose':
      return AppColors.rose;
    case 'cyan':
      return AppColors.cyan;
    default:
      return AppColors.electric;
  }
}

extension on List<String> {
  String? get firstOrNull => isEmpty ? null : first;
  String? get lastOrNull => isEmpty ? null : last;
}
