double? jsonDouble(dynamic value) {
  if (value == null) return null;
  if (value is num) return value.toDouble();
  return double.tryParse(value.toString());
}

List<double> jsonDoubles(List<dynamic>? values) =>
    (values ?? const []).map((value) => jsonDouble(value) ?? 0).toList();

List<double?> jsonNullableDoubles(List<dynamic>? values) =>
    (values ?? const []).map(jsonDouble).toList();

List<bool> jsonBools(List<dynamic>? values) =>
    (values ?? const []).map((value) => value == true).toList();

List<List<double?>> jsonNullableMatrix(List<dynamic>? values) =>
    (values ?? const [])
        .map((row) => jsonNullableDoubles((row as List<dynamic>?)))
        .toList();

Map<String, dynamic> jsonMap(dynamic value) =>
    value is Map<String, dynamic> ? value : <String, dynamic>{};

class UploadPayload {
  const UploadPayload({required this.sessionId, required this.datasets});

  final String sessionId;
  final List<DatasetSummary> datasets;

  factory UploadPayload.fromJson(Map<String, dynamic> json) => UploadPayload(
    sessionId: json['session_id']?.toString() ?? '',
    datasets:
        ((json['datasets'] as List<dynamic>? ?? const [])
            .map(
              (item) => DatasetSummary.fromJson(item as Map<String, dynamic>),
            )
            .toList()),
  );
}

class VariableDetail {
  const VariableDetail({
    required this.name,
    required this.longName,
    required this.units,
    required this.dims,
    required this.shape,
    required this.dtype,
  });

  final String name;
  final String longName;
  final String units;
  final List<String> dims;
  final List<int> shape;
  final String dtype;

  factory VariableDetail.fromJson(Map<String, dynamic> json) => VariableDetail(
    name: json['name']?.toString() ?? '',
    longName: json['long_name']?.toString() ?? '',
    units: json['units']?.toString() ?? '',
    dims:
        (json['dims'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    shape:
        (json['shape'] as List<dynamic>? ?? const [])
            .map((value) => (value as num?)?.toInt() ?? 0)
            .toList(),
    dtype: json['dtype']?.toString() ?? '',
  );
}

class CoordinateDetail {
  const CoordinateDetail({
    required this.name,
    required this.size,
    required this.min,
    required this.max,
    required this.dtype,
  });

  final String name;
  final int size;
  final dynamic min;
  final dynamic max;
  final String dtype;

  factory CoordinateDetail.fromJson(Map<String, dynamic> json) =>
      CoordinateDetail(
        name: json['name']?.toString() ?? '',
        size: (json['size'] as num?)?.toInt() ?? 0,
        min: json['min'],
        max: json['max'],
        dtype: json['dtype']?.toString() ?? '',
      );
}

class DatasetSummary {
  const DatasetSummary({
    required this.filename,
    required this.variables,
    required this.latDim,
    required this.lonDim,
    required this.timeDim,
    required this.timeSteps,
    required this.latCount,
    required this.lonCount,
    required this.sizeMb,
    required this.timeLabels,
    required this.globalAttrs,
    required this.variablesDetail,
    required this.coordinates,
  });

  final String filename;
  final List<String> variables;
  final String? latDim;
  final String? lonDim;
  final String? timeDim;
  final int timeSteps;
  final int latCount;
  final int lonCount;
  final double sizeMb;
  final List<String> timeLabels;
  final Map<String, dynamic> globalAttrs;
  final List<VariableDetail> variablesDetail;
  final List<CoordinateDetail> coordinates;

  factory DatasetSummary.fromJson(Map<String, dynamic> json) => DatasetSummary(
    filename: json['filename']?.toString() ?? '',
    variables:
        (json['variables'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    latDim: json['lat_dim']?.toString(),
    lonDim: json['lon_dim']?.toString(),
    timeDim: json['time_dim']?.toString(),
    timeSteps: (json['time_steps'] as num?)?.toInt() ?? 0,
    latCount: (json['lat_count'] as num?)?.toInt() ?? 0,
    lonCount: (json['lon_count'] as num?)?.toInt() ?? 0,
    sizeMb: (json['size_mb'] as num?)?.toDouble() ?? 0,
    timeLabels:
        (json['time_labels'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    globalAttrs: jsonMap(json['global_attrs']),
    variablesDetail:
        ((json['variables_detail'] as List<dynamic>? ?? const [])
            .map(
              (item) => VariableDetail.fromJson(item as Map<String, dynamic>),
            )
            .toList()),
    coordinates:
        ((json['coordinates'] as List<dynamic>? ?? const [])
            .map(
              (item) => CoordinateDetail.fromJson(item as Map<String, dynamic>),
            )
            .toList()),
  );
}

class HeatmapData {
  const HeatmapData({
    required this.lats,
    required this.lons,
    required this.values,
    required this.vmin,
    required this.vmax,
    required this.units,
    required this.dateLabel,
    required this.latCount,
    required this.lonCount,
  });

  final List<double?> lats;
  final List<double?> lons;
  final List<List<double?>> values;
  final double vmin;
  final double vmax;
  final String units;
  final String dateLabel;
  final int latCount;
  final int lonCount;

  factory HeatmapData.fromJson(Map<String, dynamic> json) => HeatmapData(
    lats: jsonNullableDoubles(json['lats'] as List<dynamic>?),
    lons: jsonNullableDoubles(json['lons'] as List<dynamic>?),
    values: jsonNullableMatrix(json['values'] as List<dynamic>?),
    vmin: (json['vmin'] as num?)?.toDouble() ?? 0,
    vmax: (json['vmax'] as num?)?.toDouble() ?? 1,
    units: json['units']?.toString() ?? '',
    dateLabel: json['date_label']?.toString() ?? '',
    latCount: (json['lat_count'] as num?)?.toInt() ?? 0,
    lonCount: (json['lon_count'] as num?)?.toInt() ?? 0,
  );
}

class TimeSeriesData {
  const TimeSeriesData({
    required this.timeLabels,
    required this.values,
    required this.rolling,
    required this.trend,
    required this.anomalyMask,
    required this.slope,
    required this.intercept,
    required this.totalChange,
    required this.anomalyCount,
    required this.anomalyPct,
    required this.monthlyMeans,
    required this.units,
    this.actualLat,
    this.actualLon,
  });

  final List<String> timeLabels;
  final List<double?> values;
  final List<double?> rolling;
  final List<double?> trend;
  final List<bool> anomalyMask;
  final double slope;
  final double intercept;
  final double totalChange;
  final int anomalyCount;
  final double anomalyPct;
  final List<double?> monthlyMeans;
  final String units;
  final double? actualLat;
  final double? actualLon;

  factory TimeSeriesData.fromJson(Map<String, dynamic> json) => TimeSeriesData(
    timeLabels:
        (json['time_labels'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    values: jsonNullableDoubles(json['values'] as List<dynamic>?),
    rolling: jsonNullableDoubles(json['rolling'] as List<dynamic>?),
    trend: jsonNullableDoubles(json['trend'] as List<dynamic>?),
    anomalyMask: jsonBools(json['anomaly_mask'] as List<dynamic>?),
    slope: (json['slope'] as num?)?.toDouble() ?? 0,
    intercept: (json['intercept'] as num?)?.toDouble() ?? 0,
    totalChange: (json['total_change'] as num?)?.toDouble() ?? 0,
    anomalyCount: (json['anomaly_count'] as num?)?.toInt() ?? 0,
    anomalyPct: (json['anomaly_pct'] as num?)?.toDouble() ?? 0,
    monthlyMeans: jsonNullableDoubles(json['monthly_means'] as List<dynamic>?),
    units: json['units']?.toString() ?? '',
    actualLat: jsonDouble(json['actual_lat']),
    actualLon: jsonDouble(json['actual_lon']),
  );
}

class ClimateEvent {
  const ClimateEvent({
    required this.step,
    required this.date,
    required this.type,
    required this.value,
    required this.zScore,
    required this.severity,
  });

  final int step;
  final String date;
  final String type;
  final String value;
  final String zScore;
  final String severity;

  factory ClimateEvent.fromJson(Map<String, dynamic> json) => ClimateEvent(
    step: (json['step'] as num?)?.toInt() ?? 0,
    date: json['date']?.toString() ?? '',
    type: json['type']?.toString() ?? '',
    value: json['value']?.toString() ?? '',
    zScore: json['z_score']?.toString() ?? '',
    severity: json['severity']?.toString() ?? '',
  );
}

class EventsData {
  const EventsData({
    required this.timeLabels,
    required this.tsValues,
    required this.trend,
    required this.events,
    required this.summary,
    required this.units,
  });

  final List<String> timeLabels;
  final List<double?> tsValues;
  final List<double?> trend;
  final List<ClimateEvent> events;
  final Map<String, dynamic> summary;
  final String units;

  factory EventsData.fromJson(Map<String, dynamic> json) => EventsData(
    timeLabels:
        (json['time_labels'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    tsValues: jsonNullableDoubles(json['ts_values'] as List<dynamic>?),
    trend: jsonNullableDoubles(json['trend'] as List<dynamic>?),
    events:
        ((json['events'] as List<dynamic>? ?? const [])
            .map((item) => ClimateEvent.fromJson(item as Map<String, dynamic>))
            .toList()),
    summary: jsonMap(json['summary']),
    units: json['units']?.toString() ?? '',
  );
}

class InsightCard {
  const InsightCard({
    required this.title,
    required this.tone,
    required this.body,
  });

  final String title;
  final String tone;
  final String body;

  factory InsightCard.fromJson(Map<String, dynamic> json) => InsightCard(
    title: json['title']?.toString() ?? '',
    tone: json['tone']?.toString() ?? '',
    body: json['body']?.toString() ?? '',
  );
}

class DecadalMean {
  const DecadalMean({required this.label, required this.mean});

  final String label;
  final double mean;

  factory DecadalMean.fromJson(Map<String, dynamic> json) => DecadalMean(
    label: json['label']?.toString() ?? '',
    mean: (json['mean'] as num?)?.toDouble() ?? 0,
  );
}

class InsightData {
  const InsightData({
    required this.timeLabels,
    required this.tsValues,
    required this.trend,
    required this.zScores,
    required this.percentiles,
    required this.decadalMeans,
    required this.varianceRatio,
    required this.signalToNoiseRatio,
    required this.seasonalStrength,
    required this.cards,
    required this.recentMean,
    required this.historicMean,
    required this.recentDelta,
    required this.mean,
    required this.std,
    required this.cv,
    required this.records,
    required this.units,
  });

  final List<String> timeLabels;
  final List<double?> tsValues;
  final List<double?> trend;
  final List<double?> zScores;
  final Map<String, double?> percentiles;
  final List<DecadalMean> decadalMeans;
  final double? varianceRatio;
  final double? signalToNoiseRatio;
  final double? seasonalStrength;
  final List<InsightCard> cards;
  final double recentMean;
  final double historicMean;
  final double recentDelta;
  final double mean;
  final double std;
  final double? cv;
  final Map<String, dynamic> records;
  final String units;

  factory InsightData.fromJson(Map<String, dynamic> json) => InsightData(
    timeLabels:
        (json['time_labels'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    tsValues: jsonNullableDoubles(json['ts_values'] as List<dynamic>?),
    trend: jsonNullableDoubles(json['trend'] as List<dynamic>?),
    zScores: jsonNullableDoubles(json['z_scores'] as List<dynamic>?),
    percentiles: jsonMap(
      json['percentiles'],
    ).map((key, value) => MapEntry(key, jsonDouble(value))),
    decadalMeans:
        ((json['decadal_means'] as List<dynamic>? ?? const [])
            .map((item) => DecadalMean.fromJson(item as Map<String, dynamic>))
            .toList()),
    varianceRatio: jsonDouble(json['variance_ratio']),
    signalToNoiseRatio: jsonDouble(json['signal_to_noise_ratio']),
    seasonalStrength: jsonDouble(json['seasonal_strength']),
    cards:
        ((json['cards'] as List<dynamic>? ?? const [])
            .map((item) => InsightCard.fromJson(item as Map<String, dynamic>))
            .toList()),
    recentMean: (json['recent_mean'] as num?)?.toDouble() ?? 0,
    historicMean: (json['historic_mean'] as num?)?.toDouble() ?? 0,
    recentDelta: (json['recent_delta'] as num?)?.toDouble() ?? 0,
    mean: (json['mean'] as num?)?.toDouble() ?? 0,
    std: (json['std'] as num?)?.toDouble() ?? 0,
    cv: jsonDouble(json['cv']),
    records: jsonMap(json['records']),
    units: json['units']?.toString() ?? '',
  );
}

class ModelForecast {
  const ModelForecast({
    required this.rmse,
    required this.forecast,
    required this.testPreds,
  });

  final double rmse;
  final List<double?> forecast;
  final List<double?> testPreds;

  factory ModelForecast.fromJson(Map<String, dynamic> json) => ModelForecast(
    rmse: (json['rmse'] as num?)?.toDouble() ?? 0,
    forecast: jsonNullableDoubles(json['forecast'] as List<dynamic>?),
    testPreds: jsonNullableDoubles(json['test_preds'] as List<dynamic>?),
  );
}

class ModelsData {
  const ModelsData({
    required this.nTrain,
    required this.nTest,
    required this.models,
    required this.bestModel,
    required this.improvementPct,
    required this.residuals,
    required this.tsValues,
    required this.timeLabels,
    required this.units,
  });

  final int nTrain;
  final int nTest;
  final Map<String, ModelForecast> models;
  final String bestModel;
  final double improvementPct;
  final List<double?> residuals;
  final List<double?> tsValues;
  final List<String> timeLabels;
  final String units;

  factory ModelsData.fromJson(Map<String, dynamic> json) {
    final rawModels = jsonMap(json['models']);
    return ModelsData(
      nTrain: (json['n_train'] as num?)?.toInt() ?? 0,
      nTest: (json['n_test'] as num?)?.toInt() ?? 0,
      models: rawModels.map(
        (key, value) => MapEntry(
          key,
          ModelForecast.fromJson(value as Map<String, dynamic>),
        ),
      ),
      bestModel: json['best_model']?.toString() ?? '',
      improvementPct: (json['improvement_pct'] as num?)?.toDouble() ?? 0,
      residuals: jsonNullableDoubles(json['residuals'] as List<dynamic>?),
      tsValues: jsonNullableDoubles(json['ts_values'] as List<dynamic>?),
      timeLabels:
          (json['time_labels'] as List<dynamic>? ?? const [])
              .map((value) => value.toString())
              .toList(),
      units: json['units']?.toString() ?? '',
    );
  }
}

class HistogramData {
  const HistogramData({required this.bins, required this.counts});

  final List<double> bins;
  final List<double> counts;

  factory HistogramData.fromJson(Map<String, dynamic> json) => HistogramData(
    bins: jsonDoubles(json['bins'] as List<dynamic>?),
    counts: jsonDoubles(json['counts'] as List<dynamic>?),
  );
}

class CompareData {
  const CompareData({
    required this.lats,
    required this.lons,
    required this.zA,
    required this.zB,
    required this.diff,
    required this.labelA,
    required this.labelB,
    required this.statsA,
    required this.statsB,
    required this.diffStats,
    required this.histA,
    required this.histB,
    required this.units,
    required this.shapeMismatch,
    required this.shapeA,
    required this.shapeB,
  });

  final List<double?> lats;
  final List<double?> lons;
  final List<List<double?>> zA;
  final List<List<double?>> zB;
  final List<List<double?>>? diff;
  final String labelA;
  final String labelB;
  final Map<String, dynamic> statsA;
  final Map<String, dynamic> statsB;
  final Map<String, dynamic> diffStats;
  final HistogramData histA;
  final HistogramData histB;
  final String units;
  final bool shapeMismatch;
  final List<int> shapeA;
  final List<int> shapeB;

  factory CompareData.fromJson(Map<String, dynamic> json) => CompareData(
    lats: jsonNullableDoubles(json['lats'] as List<dynamic>?),
    lons: jsonNullableDoubles(json['lons'] as List<dynamic>?),
    zA: jsonNullableMatrix(json['z_a'] as List<dynamic>?),
    zB: jsonNullableMatrix(json['z_b'] as List<dynamic>?),
    diff:
        json['diff'] == null
            ? null
            : jsonNullableMatrix(json['diff'] as List<dynamic>?),
    labelA: json['label_a']?.toString() ?? '',
    labelB: json['label_b']?.toString() ?? '',
    statsA: jsonMap(json['stats_a']),
    statsB: jsonMap(json['stats_b']),
    diffStats: jsonMap(json['diff_stats']),
    histA: HistogramData.fromJson(jsonMap(json['hist_a'])),
    histB: HistogramData.fromJson(jsonMap(json['hist_b'])),
    units: json['units']?.toString() ?? '',
    shapeMismatch: json['shape_mismatch'] == true,
    shapeA:
        (json['shape_a'] as List<dynamic>? ?? const [])
            .map((value) => (value as num?)?.toInt() ?? 0)
            .toList(),
    shapeB:
        (json['shape_b'] as List<dynamic>? ?? const [])
            .map((value) => (value as num?)?.toInt() ?? 0)
            .toList(),
  );
}

class StoryEventData {
  const StoryEventData({
    required this.step,
    required this.date,
    required this.value,
    required this.zScore,
    required this.spatialZ,
    required this.spatialLats,
    required this.spatialLons,
  });

  final int step;
  final String date;
  final double value;
  final double zScore;
  final List<List<double?>> spatialZ;
  final List<double?> spatialLats;
  final List<double?> spatialLons;

  factory StoryEventData.fromJson(Map<String, dynamic> json) => StoryEventData(
    step: (json['step'] as num?)?.toInt() ?? 0,
    date: json['date']?.toString() ?? '',
    value: (json['value'] as num?)?.toDouble() ?? 0,
    zScore: (json['z_score'] as num?)?.toDouble() ?? 0,
    spatialZ: jsonNullableMatrix(json['spatial_z'] as List<dynamic>?),
    spatialLats: jsonNullableDoubles(json['spatial_lats'] as List<dynamic>?),
    spatialLons: jsonNullableDoubles(json['spatial_lons'] as List<dynamic>?),
  );
}

class StoryForecast {
  const StoryForecast({
    required this.futureSteps,
    required this.futureValues,
    required this.ciUpper,
    required this.ciLower,
  });

  final int futureSteps;
  final List<double?> futureValues;
  final List<double?> ciUpper;
  final List<double?> ciLower;

  factory StoryForecast.fromJson(Map<String, dynamic> json) => StoryForecast(
    futureSteps: (json['future_steps'] as num?)?.toInt() ?? 0,
    futureValues: jsonNullableDoubles(json['future_values'] as List<dynamic>?),
    ciUpper: jsonNullableDoubles(json['ci_upper'] as List<dynamic>?),
    ciLower: jsonNullableDoubles(json['ci_lower'] as List<dynamic>?),
  );
}

class StoryData {
  const StoryData({
    required this.datasetName,
    required this.variable,
    required this.longName,
    required this.units,
    required this.timeLabels,
    required this.tsValues,
    required this.trend,
    required this.slope,
    required this.totalChange,
    required this.mean,
    required this.std,
    required this.anomalyThreshold,
    required this.anomalyCount,
    required this.anomalyPct,
    required this.zScores,
    required this.topHotEvents,
    required this.topColdEvents,
    required this.forecast,
  });

  final String datasetName;
  final String variable;
  final String longName;
  final String units;
  final List<String> timeLabels;
  final List<double?> tsValues;
  final List<double?> trend;
  final double slope;
  final double totalChange;
  final double mean;
  final double std;
  final double anomalyThreshold;
  final int anomalyCount;
  final double anomalyPct;
  final List<double?> zScores;
  final List<StoryEventData> topHotEvents;
  final List<StoryEventData> topColdEvents;
  final StoryForecast forecast;

  factory StoryData.fromJson(Map<String, dynamic> json) => StoryData(
    datasetName: json['dataset_name']?.toString() ?? '',
    variable: json['variable']?.toString() ?? '',
    longName: json['long_name']?.toString() ?? '',
    units: json['units']?.toString() ?? '',
    timeLabels:
        (json['time_labels'] as List<dynamic>? ?? const [])
            .map((value) => value.toString())
            .toList(),
    tsValues: jsonNullableDoubles(json['ts_values'] as List<dynamic>?),
    trend: jsonNullableDoubles(json['trend'] as List<dynamic>?),
    slope: (json['slope'] as num?)?.toDouble() ?? 0,
    totalChange: (json['total_change'] as num?)?.toDouble() ?? 0,
    mean: (json['mean'] as num?)?.toDouble() ?? 0,
    std: (json['std'] as num?)?.toDouble() ?? 0,
    anomalyThreshold: (json['anomaly_threshold'] as num?)?.toDouble() ?? 0,
    anomalyCount: (json['anomaly_count'] as num?)?.toInt() ?? 0,
    anomalyPct: (json['anomaly_pct'] as num?)?.toDouble() ?? 0,
    zScores: jsonNullableDoubles(json['z_scores'] as List<dynamic>?),
    topHotEvents:
        ((json['top_hot_events'] as List<dynamic>? ?? const [])
            .map(
              (item) => StoryEventData.fromJson(item as Map<String, dynamic>),
            )
            .toList()),
    topColdEvents:
        ((json['top_cold_events'] as List<dynamic>? ?? const [])
            .map(
              (item) => StoryEventData.fromJson(item as Map<String, dynamic>),
            )
            .toList()),
    forecast: StoryForecast.fromJson(jsonMap(json['forecast'])),
  );
}

class GlobePoints {
  const GlobePoints({
    required this.lons,
    required this.lats,
    required this.values,
  });

  final List<double?> lons;
  final List<double?> lats;
  final List<double?> values;

  factory GlobePoints.fromJson(Map<String, dynamic> json) => GlobePoints(
    lons: jsonNullableDoubles(json['lons'] as List<dynamic>?),
    lats: jsonNullableDoubles(json['lats'] as List<dynamic>?),
    values: jsonNullableDoubles(json['values'] as List<dynamic>?),
  );
}

class TerrainData {
  const TerrainData({
    required this.lonGrid,
    required this.latGrid,
    required this.zGrid,
  });

  final List<List<double?>> lonGrid;
  final List<List<double?>> latGrid;
  final List<List<double?>> zGrid;

  factory TerrainData.fromJson(Map<String, dynamic> json) => TerrainData(
    lonGrid: jsonNullableMatrix(json['lon_grid'] as List<dynamic>?),
    latGrid: jsonNullableMatrix(json['lat_grid'] as List<dynamic>?),
    zGrid: jsonNullableMatrix(json['z_grid'] as List<dynamic>?),
  );
}

class GlobeData {
  const GlobeData({
    required this.globePoints,
    required this.terrain,
    required this.vmin,
    required this.vmax,
    required this.units,
    required this.dateLabel,
    required this.markerSize,
  });

  final GlobePoints globePoints;
  final TerrainData terrain;
  final double vmin;
  final double vmax;
  final String units;
  final String dateLabel;
  final int markerSize;

  factory GlobeData.fromJson(Map<String, dynamic> json) => GlobeData(
    globePoints: GlobePoints.fromJson(jsonMap(json['globe_points'])),
    terrain: TerrainData.fromJson(jsonMap(json['terrain'])),
    vmin: (json['vmin'] as num?)?.toDouble() ?? 0,
    vmax: (json['vmax'] as num?)?.toDouble() ?? 1,
    units: json['units']?.toString() ?? '',
    dateLabel: json['date_label']?.toString() ?? '',
    markerSize: (json['marker_size'] as num?)?.toInt() ?? 4,
  );
}
