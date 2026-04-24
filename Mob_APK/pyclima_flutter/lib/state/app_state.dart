import 'dart:async';
import 'dart:math' as math;

import 'package:file_picker/file_picker.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../models/app_models.dart';
import '../services/api_service.dart';

/// Default API base URL. In release builds, points to the deployed Render
/// backend. In debug builds, uses the Android emulator loopback so local
/// development works out of the box.
const String kDefaultApiBaseUrl = kReleaseMode
    ? 'https://pyclimaappp.onrender.com/api'
    : 'http://10.0.2.2:8000/api';

enum ViewMode { student, researcher }

enum CompareMode { twoDatasets, twoTimesteps }

extension ViewModeX on ViewMode {
  String get label => this == ViewMode.student ? 'Student' : 'Researcher';

  double get defaultThreshold => this == ViewMode.student ? 2.4 : 2.0;

  bool get defaultShowGrid => this == ViewMode.researcher;

  List<String> get colorscales =>
      this == ViewMode.student
          ? const ['RdYlBu_r', 'Viridis', 'Plasma']
          : const [
            'RdYlBu_r',
            'Plasma',
            'Viridis',
            'Thermal',
            'Jet',
            'Turbo',
            'Cividis',
            'Inferno',
            'Magma',
            'RdBu_r',
          ];
}

class AppState {
  const AppState({
    this.preferencesLoaded = false,
    this.viewMode = ViewMode.student,
    this.viewGatePassed = false,
    this.apiBaseUrl = '',
    this.sessionId,
    this.datasets = const [],
    this.activeDataset,
    this.selectedVariable,
    this.isBusy = false,
    this.errorMessage,
    this.anomalyThreshold = 2.4,
    this.colorscale = 'RdYlBu_r',
    this.showGrid = false,
    this.timeFilterEnabled = false,
    this.timeStartIdx = 0,
    this.timeEndIdx = 0,
    this.mapFrame = 0,
    this.mapPlaying = false,
    this.mapSpeed = 'normal',
    this.selectedLat,
    this.selectedLon,
    this.timeAggregation = 'mean',
    this.rollingWindow = 3,
    this.mlSubTab = 0,
    this.eventThreshold = 2.0,
    this.spellLength = 3,
    this.forecastSteps = 24,
    this.compareMode = CompareMode.twoDatasets,
    this.compareDatasetA,
    this.compareDatasetB,
    this.compareTimeIndexA = 0,
    this.compareTimeIndexB = 1,
    this.storyChapter = 0,
    this.globeFrame = 0,
    this.globePlaying = false,
    this.globeSpeed = 'normal',
    this.globePointCap = 16000,
    this.terrainMaxPoints = 80,
    this.zExaggeration = 1.0,
    this.showContour = true,
    this.wireframe = false,
  });

  final bool preferencesLoaded;
  final ViewMode viewMode;
  final bool viewGatePassed;
  final String apiBaseUrl;
  final String? sessionId;
  final List<DatasetSummary> datasets;
  final String? activeDataset;
  final String? selectedVariable;
  final bool isBusy;
  final String? errorMessage;
  final double anomalyThreshold;
  final String colorscale;
  final bool showGrid;
  final bool timeFilterEnabled;
  final int timeStartIdx;
  final int timeEndIdx;
  final int mapFrame;
  final bool mapPlaying;
  final String mapSpeed;
  final double? selectedLat;
  final double? selectedLon;
  final String timeAggregation;
  final int rollingWindow;
  final int mlSubTab;
  final double eventThreshold;
  final int spellLength;
  final int forecastSteps;
  final CompareMode compareMode;
  final String? compareDatasetA;
  final String? compareDatasetB;
  final int compareTimeIndexA;
  final int compareTimeIndexB;
  final int storyChapter;
  final int globeFrame;
  final bool globePlaying;
  final String globeSpeed;
  final int globePointCap;
  final int terrainMaxPoints;
  final double zExaggeration;
  final bool showContour;
  final bool wireframe;

  DatasetSummary? get activeDatasetSummary {
    for (final dataset in datasets) {
      if (dataset.filename == activeDataset) return dataset;
    }
    return datasets.isEmpty ? null : datasets.first;
  }

  bool get hasDatasets => sessionId != null && datasets.isNotEmpty;

  int get totalTimeSteps => activeDatasetSummary?.timeSteps ?? 0;

  int get visibleTimeSteps {
    if (totalTimeSteps <= 0) return 0;
    if (!timeFilterEnabled) return totalTimeSteps;
    return math.max(1, timeEndIdx - timeStartIdx + 1);
  }

  int get visibleMaxIndex => math.max(0, visibleTimeSteps - 1);

  List<String> get availableVariables =>
      activeDatasetSummary?.variables ?? const [];

  AppState copyWith({
    bool? preferencesLoaded,
    ViewMode? viewMode,
    bool? viewGatePassed,
    String? apiBaseUrl,
    Object? sessionId = _sentinel,
    List<DatasetSummary>? datasets,
    Object? activeDataset = _sentinel,
    Object? selectedVariable = _sentinel,
    bool? isBusy,
    Object? errorMessage = _sentinel,
    double? anomalyThreshold,
    String? colorscale,
    bool? showGrid,
    bool? timeFilterEnabled,
    int? timeStartIdx,
    int? timeEndIdx,
    int? mapFrame,
    bool? mapPlaying,
    String? mapSpeed,
    Object? selectedLat = _sentinel,
    Object? selectedLon = _sentinel,
    String? timeAggregation,
    int? rollingWindow,
    int? mlSubTab,
    double? eventThreshold,
    int? spellLength,
    int? forecastSteps,
    CompareMode? compareMode,
    Object? compareDatasetA = _sentinel,
    Object? compareDatasetB = _sentinel,
    int? compareTimeIndexA,
    int? compareTimeIndexB,
    int? storyChapter,
    int? globeFrame,
    bool? globePlaying,
    String? globeSpeed,
    int? globePointCap,
    int? terrainMaxPoints,
    double? zExaggeration,
    bool? showContour,
    bool? wireframe,
  }) {
    return AppState(
      preferencesLoaded: preferencesLoaded ?? this.preferencesLoaded,
      viewMode: viewMode ?? this.viewMode,
      viewGatePassed: viewGatePassed ?? this.viewGatePassed,
      apiBaseUrl: apiBaseUrl ?? this.apiBaseUrl,
      sessionId: sessionId == _sentinel ? this.sessionId : sessionId as String?,
      datasets: datasets ?? this.datasets,
      activeDataset:
          activeDataset == _sentinel
              ? this.activeDataset
              : activeDataset as String?,
      selectedVariable:
          selectedVariable == _sentinel
              ? this.selectedVariable
              : selectedVariable as String?,
      isBusy: isBusy ?? this.isBusy,
      errorMessage:
          errorMessage == _sentinel
              ? this.errorMessage
              : errorMessage as String?,
      anomalyThreshold: anomalyThreshold ?? this.anomalyThreshold,
      colorscale: colorscale ?? this.colorscale,
      showGrid: showGrid ?? this.showGrid,
      timeFilterEnabled: timeFilterEnabled ?? this.timeFilterEnabled,
      timeStartIdx: timeStartIdx ?? this.timeStartIdx,
      timeEndIdx: timeEndIdx ?? this.timeEndIdx,
      mapFrame: mapFrame ?? this.mapFrame,
      mapPlaying: mapPlaying ?? this.mapPlaying,
      mapSpeed: mapSpeed ?? this.mapSpeed,
      selectedLat:
          selectedLat == _sentinel ? this.selectedLat : selectedLat as double?,
      selectedLon:
          selectedLon == _sentinel ? this.selectedLon : selectedLon as double?,
      timeAggregation: timeAggregation ?? this.timeAggregation,
      rollingWindow: rollingWindow ?? this.rollingWindow,
      mlSubTab: mlSubTab ?? this.mlSubTab,
      eventThreshold: eventThreshold ?? this.eventThreshold,
      spellLength: spellLength ?? this.spellLength,
      forecastSteps: forecastSteps ?? this.forecastSteps,
      compareMode: compareMode ?? this.compareMode,
      compareDatasetA:
          compareDatasetA == _sentinel
              ? this.compareDatasetA
              : compareDatasetA as String?,
      compareDatasetB:
          compareDatasetB == _sentinel
              ? this.compareDatasetB
              : compareDatasetB as String?,
      compareTimeIndexA: compareTimeIndexA ?? this.compareTimeIndexA,
      compareTimeIndexB: compareTimeIndexB ?? this.compareTimeIndexB,
      storyChapter: storyChapter ?? this.storyChapter,
      globeFrame: globeFrame ?? this.globeFrame,
      globePlaying: globePlaying ?? this.globePlaying,
      globeSpeed: globeSpeed ?? this.globeSpeed,
      globePointCap: globePointCap ?? this.globePointCap,
      terrainMaxPoints: terrainMaxPoints ?? this.terrainMaxPoints,
      zExaggeration: zExaggeration ?? this.zExaggeration,
      showContour: showContour ?? this.showContour,
      wireframe: wireframe ?? this.wireframe,
    );
  }
}

const _sentinel = Object();

class AppStateController extends Notifier<AppState> {
  @override
  AppState build() {
    final initial = AppState(apiBaseUrl: kDefaultApiBaseUrl);
    Future.microtask(_hydrate);
    return initial;
  }

  Future<void> _hydrate() async {
    final prefs = await SharedPreferences.getInstance();
    final savedMode = prefs.getString('view_mode');
    final viewMode =
        savedMode == 'researcher' ? ViewMode.researcher : ViewMode.student;
    final apiBaseUrl = prefs.getString('api_base_url') ?? state.apiBaseUrl;
    state = state.copyWith(
      preferencesLoaded: true,
      viewMode: viewMode,
      apiBaseUrl: apiBaseUrl,
      anomalyThreshold: viewMode.defaultThreshold,
      colorscale: viewMode.colorscales.first,
      showGrid: viewMode.defaultShowGrid,
      eventThreshold: viewMode.defaultThreshold,
    );
  }

  Future<void> setViewMode(ViewMode mode) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(
      'view_mode',
      mode == ViewMode.student ? 'student' : 'researcher',
    );
    state = state.copyWith(
      viewMode: mode,
      anomalyThreshold: mode.defaultThreshold,
      eventThreshold: mode.defaultThreshold,
      colorscale: mode.colorscales.first,
      showGrid: mode.defaultShowGrid,
    );
  }

  Future<void> proceedPastGate() async {
    state = state.copyWith(viewGatePassed: true);
  }

  Future<void> switchView() async {
    state = state.copyWith(viewGatePassed: false);
  }

  Future<void> setApiBaseUrl(String value) async {
    final sanitized = value.trim().replaceAll(RegExp(r'/$'), '');
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('api_base_url', sanitized);
    state = state.copyWith(apiBaseUrl: sanitized);
  }

  Future<void> pickAndUpload(ApiService api) async {
    final result = await FilePicker.pickFiles(
      allowMultiple: true,
      withData: true,
      type: FileType.custom,
      allowedExtensions: const ['nc', 'nc4', 'netcdf', 'cdf'],
    );
    if (result == null || result.files.isEmpty) return;
    state = state.copyWith(isBusy: true, errorMessage: null);
    try {
      final payload = await api.uploadFiles(result.files);
      final first = payload.datasets.first;
      state = state.copyWith(
        isBusy: false,
        sessionId: payload.sessionId,
        datasets: payload.datasets,
        activeDataset: first.filename,
        selectedVariable:
            first.variables.isEmpty ? null : first.variables.first,
        timeFilterEnabled: false,
        timeStartIdx: 0,
        timeEndIdx: math.max(0, first.timeSteps - 1),
        mapFrame: 0,
        globeFrame: 0,
        mapPlaying: false,
        globePlaying: false,
        selectedLat: null,
        selectedLon: null,
        storyChapter: 0,
        compareDatasetA: first.filename,
        compareDatasetB:
            payload.datasets.length > 1
                ? payload.datasets[1].filename
                : first.filename,
        compareTimeIndexA: 0,
        compareTimeIndexB: math.min(1, math.max(0, first.timeSteps - 1)),
      );
    } catch (error) {
      state = state.copyWith(
        isBusy: false,
        errorMessage: error.toString().replaceFirst('Exception: ', ''),
      );
    }
  }

  Future<void> clearSession(ApiService api) async {
    final sessionId = state.sessionId;
    if (sessionId != null) {
      try {
        await api.deleteSession(sessionId);
      } catch (_) {}
    }
    state = state.copyWith(
      sessionId: null,
      datasets: const [],
      activeDataset: null,
      selectedVariable: null,
      selectedLat: null,
      selectedLon: null,
      mapFrame: 0,
      globeFrame: 0,
      mapPlaying: false,
      globePlaying: false,
      storyChapter: 0,
      errorMessage: null,
    );
  }

  void clearError() {
    state = state.copyWith(errorMessage: null);
  }

  void setActiveDataset(String value) {
    final summary = state.datasets.firstWhere(
      (dataset) => dataset.filename == value,
    );
    final selectedVariable =
        summary.variables.contains(state.selectedVariable)
            ? state.selectedVariable
            : (summary.variables.isEmpty ? null : summary.variables.first);
    state = state.copyWith(
      activeDataset: value,
      selectedVariable: selectedVariable,
      timeFilterEnabled: false,
      timeStartIdx: 0,
      timeEndIdx: math.max(0, summary.timeSteps - 1),
      mapFrame: 0,
      globeFrame: 0,
      selectedLat: null,
      selectedLon: null,
      compareTimeIndexA: 0,
      compareTimeIndexB: math.min(1, math.max(0, summary.timeSteps - 1)),
    );
  }

  void setSelectedVariable(String value) {
    state = state.copyWith(
      selectedVariable: value,
      mapFrame: 0,
      globeFrame: 0,
      selectedLat: null,
      selectedLon: null,
      storyChapter: 0,
    );
  }

  void setAnomalyThreshold(double value) {
    state = state.copyWith(anomalyThreshold: value);
  }

  void setColorscale(String value) {
    state = state.copyWith(colorscale: value);
  }

  void setShowGrid(bool value) {
    state = state.copyWith(showGrid: value);
  }

  void setTimeFilterEnabled(bool value) {
    final total = state.totalTimeSteps;
    state = state.copyWith(
      timeFilterEnabled: value,
      mapFrame: 0,
      globeFrame: 0,
      timeStartIdx: 0,
      timeEndIdx: math.max(0, total - 1),
    );
  }

  void setTimeWindow(int start, int end) {
    final clampedStart =
        start.clamp(0, math.max(0, state.totalTimeSteps - 1)).toInt();
    final clampedEnd =
        end.clamp(clampedStart, math.max(0, state.totalTimeSteps - 1)).toInt();
    state = state.copyWith(
      timeStartIdx: clampedStart,
      timeEndIdx: clampedEnd,
      mapFrame: math.min(state.mapFrame, clampedEnd - clampedStart).toInt(),
      globeFrame: math.min(state.globeFrame, clampedEnd - clampedStart).toInt(),
    );
  }

  void setMapFrame(int value) {
    state = state.copyWith(mapFrame: value.clamp(0, state.visibleMaxIndex));
  }

  void setMapSpeed(String value) {
    state = state.copyWith(mapSpeed: value);
  }

  Future<void> toggleMapPlayback() async {
    if (state.mapPlaying) {
      state = state.copyWith(mapPlaying: false);
      return;
    }
    state = state.copyWith(mapPlaying: true);
    while (state.mapPlaying) {
      await Future.delayed(_speedDuration(state.mapSpeed));
      final current = state;
      if (!current.mapPlaying) break;
      if (current.mapFrame >= current.visibleMaxIndex) {
        state = current.copyWith(mapPlaying: false);
        break;
      }
      state = current.copyWith(mapFrame: current.mapFrame + 1);
    }
  }

  void setSelectedPoint(double lat, double lon) {
    state = state.copyWith(selectedLat: lat, selectedLon: lon);
  }

  void clearSelectedPoint() {
    state = state.copyWith(selectedLat: null, selectedLon: null);
  }

  void setTimeAggregation(String value) {
    state = state.copyWith(timeAggregation: value);
  }

  void setRollingWindow(int value) {
    state = state.copyWith(rollingWindow: value);
  }

  void setMlSubTab(int value) {
    state = state.copyWith(mlSubTab: value);
  }

  void setEventThreshold(double value) {
    state = state.copyWith(eventThreshold: value);
  }

  void setSpellLength(int value) {
    state = state.copyWith(spellLength: value);
  }

  void setForecastSteps(int value) {
    state = state.copyWith(forecastSteps: value);
  }

  void setCompareMode(CompareMode value) {
    state = state.copyWith(compareMode: value);
  }

  void setCompareDatasetA(String value) {
    state = state.copyWith(compareDatasetA: value);
  }

  void setCompareDatasetB(String value) {
    state = state.copyWith(compareDatasetB: value);
  }

  void setCompareTimeA(int value) {
    state = state.copyWith(compareTimeIndexA: value);
  }

  void setCompareTimeB(int value) {
    state = state.copyWith(compareTimeIndexB: value);
  }

  void setStoryChapter(int value) {
    state = state.copyWith(storyChapter: math.max(0, value));
  }

  void setGlobeFrame(int value) {
    state = state.copyWith(globeFrame: value.clamp(0, state.visibleMaxIndex));
  }

  void setGlobeSpeed(String value) {
    state = state.copyWith(globeSpeed: value);
  }

  Future<void> toggleGlobePlayback() async {
    if (state.globePlaying) {
      state = state.copyWith(globePlaying: false);
      return;
    }
    state = state.copyWith(globePlaying: true);
    while (state.globePlaying) {
      await Future.delayed(_speedDuration(state.globeSpeed));
      final current = state;
      if (!current.globePlaying) break;
      if (current.globeFrame >= current.visibleMaxIndex) {
        state = current.copyWith(globePlaying: false);
        break;
      }
      state = current.copyWith(globeFrame: current.globeFrame + 1);
    }
  }

  void setGlobePointCap(int value) {
    state = state.copyWith(globePointCap: value);
  }

  void setTerrainMaxPoints(int value) {
    state = state.copyWith(terrainMaxPoints: value);
  }

  void setZExaggeration(double value) {
    state = state.copyWith(zExaggeration: value);
  }

  void setShowContour(bool value) {
    state = state.copyWith(showContour: value);
  }

  void setWireframe(bool value) {
    state = state.copyWith(wireframe: value);
  }

  Duration _speedDuration(String speed) {
    switch (speed) {
      case 'slow':
        return const Duration(milliseconds: 700);
      case 'fast':
        return const Duration(milliseconds: 120);
      default:
        return const Duration(milliseconds: 320);
    }
  }
}

final appStateProvider = NotifierProvider<AppStateController, AppState>(
  AppStateController.new,
);

final apiServiceProvider = Provider<ApiService>(
  (ref) => ApiService(
    baseUrl: ref.watch(appStateProvider.select((state) => state.apiBaseUrl)),
  ),
);

final healthProvider = FutureProvider<bool>((ref) async {
  ref.watch(appStateProvider.select((state) => state.apiBaseUrl));
  return ref.read(apiServiceProvider).healthCheck();
});

(String? sessionId, String? dataset, String? variable, int start, int end)
_baseParams(AppState state) {
  final end =
      state.timeFilterEnabled
          ? state.timeEndIdx
          : math.max(0, state.totalTimeSteps - 1);
  final start = state.timeFilterEnabled ? state.timeStartIdx : 0;
  return (
    state.sessionId,
    state.activeDataset,
    state.selectedVariable,
    start,
    end,
  );
}

final heatmapProvider = FutureProvider<HeatmapData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select((value) => (_baseParams(value), value.mapFrame)),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchHeatmap(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        timeIndex: state.$2,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
      );
});

final pointSeriesProvider = FutureProvider<TimeSeriesData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (
        _baseParams(value),
        value.anomalyThreshold,
        value.selectedLat,
        value.selectedLon,
      ),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  final lat = state.$3;
  final lon = state.$4;
  if (sessionId == null ||
      dataset == null ||
      variable == null ||
      lat == null ||
      lon == null) {
    return null;
  }
  return ref
      .read(apiServiceProvider)
      .fetchTimeSeries(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        aggregation: 'mean',
        rollingWindow: 3,
        anomalyThreshold: state.$2,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
        lat: lat,
        lon: lon,
      );
});

final timeSeriesProvider = FutureProvider<TimeSeriesData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (
        _baseParams(value),
        value.timeAggregation,
        value.rollingWindow,
        value.anomalyThreshold,
      ),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchTimeSeries(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        aggregation: state.$2,
        rollingWindow: state.$3,
        anomalyThreshold: state.$4,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
      );
});

final eventsProvider = FutureProvider<EventsData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (_baseParams(value), value.eventThreshold, value.spellLength),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchEvents(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        anomalyThreshold: state.$2,
        spellLength: state.$3,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
      );
});

final insightProvider = FutureProvider<InsightData?>((ref) async {
  final params = ref.watch(appStateProvider.select(_baseParams));
  final sessionId = params.$1;
  final dataset = params.$2;
  final variable = params.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchInsight(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        timeStartIdx: params.$4,
        timeEndIdx: params.$5,
      );
});

final modelsProvider = FutureProvider<ModelsData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (_baseParams(value), value.forecastSteps),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchModels(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        forecastSteps: state.$2,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
      );
});

final compareProvider = FutureProvider<CompareData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (
        _baseParams(value),
        value.compareMode,
        value.compareDatasetA,
        value.compareDatasetB,
        value.compareTimeIndexA,
        value.compareTimeIndexB,
      ),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || variable == null) return null;
  if (state.$2 == CompareMode.twoDatasets) {
    final datasetA = state.$3;
    final datasetB = state.$4;
    if (datasetA == null || datasetB == null) return null;
    return ref
        .read(apiServiceProvider)
        .compareDatasets(
          sessionId: sessionId,
          variable: variable,
          filenameA: datasetA,
          filenameB: datasetB,
          timeStartIdx: state.$1.$4,
          timeEndIdx: state.$1.$5,
        );
  }
  if (dataset == null) return null;
  return ref
      .read(apiServiceProvider)
      .compareTimesteps(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        timeIndexA: state.$5,
        timeIndexB: state.$6,
      );
});

final storyProvider = FutureProvider<StoryData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (_baseParams(value), value.anomalyThreshold),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchStory(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        anomalyThreshold: state.$2,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
      );
});

final globeProvider = FutureProvider<GlobeData?>((ref) async {
  final state = ref.watch(
    appStateProvider.select(
      (value) => (
        _baseParams(value),
        value.globeFrame,
        value.globePointCap,
        value.terrainMaxPoints,
      ),
    ),
  );
  final sessionId = state.$1.$1;
  final dataset = state.$1.$2;
  final variable = state.$1.$3;
  if (sessionId == null || dataset == null || variable == null) return null;
  return ref
      .read(apiServiceProvider)
      .fetchGlobe(
        sessionId: sessionId,
        filename: dataset,
        variable: variable,
        timeIndex: state.$2,
        pointCap: state.$3,
        terrainMaxPts: state.$4,
        timeStartIdx: state.$1.$4,
        timeEndIdx: state.$1.$5,
      );
});
