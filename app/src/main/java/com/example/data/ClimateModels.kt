package com.example.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

enum class ViewMode(
    val id: String,
    val label: String,
    val defaultThreshold: Double,
    val defaultShowGrid: Boolean,
    val colorscales: List<String>
) {
    STUDENT(
        id = "student",
        label = "Student",
        defaultThreshold = 2.4,
        defaultShowGrid = false,
        colorscales = listOf("RdYlBu_r", "Viridis", "Plasma")
    ),
    RESEARCHER(
        id = "researcher",
        label = "Researcher",
        defaultThreshold = 2.0,
        defaultShowGrid = true,
        colorscales = listOf(
            "RdYlBu_r",
            "Plasma",
            "Viridis",
            "Thermal",
            "Jet",
            "Turbo",
            "Cividis",
            "Inferno",
            "Magma",
            "RdBu_r"
        )
    );

    companion object {
        fun fromId(id: String?): ViewMode =
            if (id == "researcher") RESEARCHER else STUDENT
    }
}

enum class CompareMode {
    TWO_DATASETS,
    TWO_TIMESTEPS
}

data class SampleNetcdfFile(
    val title: String,
    val filename: String,
    val subtitle: String,
    val url: String
)

val SAMPLE_NETCDF_FILES = listOf(
    SampleNetcdfFile(
        title = "Air Temp (NCEP)",
        filename = "air.mon.mean.nc",
        subtitle = "~30 MB · monthly · global",
        url = "https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/surface/air.mon.mean.nc"
    ),
    SampleNetcdfFile(
        title = "Sea Surface Temp",
        filename = "sst.mnmean.nc",
        subtitle = "~30 MB · monthly · 1854-now",
        url = "https://downloads.psl.noaa.gov/Datasets/noaa.ersst.v5/sst.mnmean.nc"
    ),
    SampleNetcdfFile(
        title = "Precipitation",
        filename = "precip.mon.mean.nc",
        subtitle = "~10 MB · monthly · global",
        url = "https://downloads.psl.noaa.gov/Datasets/cmap/enh/precip.mon.mean.nc"
    ),
    SampleNetcdfFile(
        title = "U-Wind 850hPa",
        filename = "uwnd.mon.mean.nc",
        subtitle = "~25 MB · monthly · winds",
        url = "https://downloads.psl.noaa.gov/Datasets/ncep.reanalysis.derived/pressure/uwnd.mon.mean.nc"
    ),
    SampleNetcdfFile(
        title = "Xarray example",
        filename = "air_temperature.nc",
        subtitle = "~2 MB · tiny · quick testing",
        url = "https://github.com/pydata/xarray/raw/main/ci/requirements/air_temperature.nc"
    )
)

data class UploadFilePart(
    val filename: String,
    val bytes: ByteArray
)

data class UploadPayload(
    val sessionId: String,
    val datasets: List<DatasetSummary>
)

data class VariableDetail(
    val name: String,
    val longName: String,
    val units: String,
    val dims: List<String>,
    val shape: List<Int>,
    val dtype: String
)

data class CoordinateDetail(
    val name: String,
    val size: Int,
    val min: String,
    val max: String,
    val dtype: String
)

data class DatasetSummary(
    val filename: String,
    val variables: List<String>,
    val latDim: String?,
    val lonDim: String?,
    val timeDim: String?,
    val timeSteps: Int,
    val latCount: Int,
    val lonCount: Int,
    val sizeMb: Double,
    val timeLabels: List<String>,
    val globalAttrs: Map<String, String>,
    val variablesDetail: List<VariableDetail>,
    val coordinates: List<CoordinateDetail>
)

data class HeatmapData(
    val lats: List<Double?>,
    val lons: List<Double?>,
    val values: List<List<Double?>>,
    val vmin: Double,
    val vmax: Double,
    val units: String,
    val dateLabel: String,
    val latCount: Int,
    val lonCount: Int
)

data class TimeSeriesData(
    val timeLabels: List<String>,
    val values: List<Double?>,
    val rolling: List<Double?>,
    val trend: List<Double?>,
    val anomalyMask: List<Boolean>,
    val slope: Double,
    val intercept: Double,
    val totalChange: Double,
    val anomalyCount: Int,
    val anomalyPct: Double,
    val monthlyMeans: List<Double?>,
    val units: String,
    val actualLat: Double? = null,
    val actualLon: Double? = null
)

data class ClimateEvent(
    val step: Int,
    val date: String,
    val type: String,
    val value: String,
    val zScore: String,
    val severity: String
)

data class EventsData(
    val timeLabels: List<String>,
    val tsValues: List<Double?>,
    val trend: List<Double?>,
    val events: List<ClimateEvent>,
    val summaryTotal: Int,
    val summaryExtremeAnomalies: Int,
    val summaryRecordBreaks: Int,
    val summaryRapidShifts: Int,
    val units: String
)

data class InsightCardData(
    val title: String,
    val tone: String,
    val body: String
)

data class DecadalMean(
    val label: String,
    val mean: Double
)

data class InsightData(
    val timeLabels: List<String>,
    val tsValues: List<Double?>,
    val trend: List<Double?>,
    val zScores: List<Double?>,
    val percentiles: Map<String, Double?>,
    val decadalMeans: List<DecadalMean>,
    val varianceRatio: Double?,
    val signalToNoiseRatio: Double?,
    val seasonalStrength: Double?,
    val cards: List<InsightCardData>,
    val recentMean: Double,
    val historicMean: Double,
    val recentDelta: Double,
    val mean: Double,
    val std: Double,
    val cv: Double?,
    val units: String
)

data class ModelForecast(
    val rmse: Double,
    val forecast: List<Double?>,
    val testPreds: List<Double?>
)

data class ModelsData(
    val nTrain: Int,
    val nTest: Int,
    val models: Map<String, ModelForecast>,
    val bestModel: String,
    val improvementPct: Double,
    val residuals: List<Double?>,
    val tsValues: List<Double?>,
    val timeLabels: List<String>,
    val units: String
)

data class HistogramData(
    val bins: List<Double>,
    val counts: List<Double>
)

data class CompareData(
    val lats: List<Double?>,
    val lons: List<Double?>,
    val zA: List<List<Double?>>,
    val zB: List<List<Double?>>,
    val diff: List<List<Double?>>?,
    val labelA: String,
    val labelB: String,
    val meanA: Double?,
    val stdA: Double?,
    val meanB: Double?,
    val stdB: Double?,
    val netChange: Double?,
    val warmingCells: Int?,
    val coolingCells: Int?,
    val warmingPct: Double?,
    val coolingPct: Double?,
    val maxAnomaly: Double?,
    val histA: HistogramData,
    val histB: HistogramData,
    val units: String,
    val shapeMismatch: Boolean,
    val shapeA: List<Int>,
    val shapeB: List<Int>
)

data class StoryEventData(
    val step: Int,
    val date: String,
    val value: Double,
    val zScore: Double,
    val spatialZ: List<List<Double?>>,
    val spatialLats: List<Double?>,
    val spatialLons: List<Double?>
)

data class StoryForecast(
    val futureSteps: Int,
    val futureValues: List<Double?>,
    val ciUpper: List<Double?>,
    val ciLower: List<Double?>
)

data class StoryData(
    val datasetName: String,
    val variable: String,
    val longName: String,
    val units: String,
    val timeLabels: List<String>,
    val tsValues: List<Double?>,
    val trend: List<Double?>,
    val slope: Double,
    val totalChange: Double,
    val mean: Double,
    val std: Double,
    val anomalyThreshold: Double,
    val anomalyCount: Int,
    val anomalyPct: Double,
    val zScores: List<Double?>,
    val topHotEvents: List<StoryEventData>,
    val topColdEvents: List<StoryEventData>,
    val forecast: StoryForecast
)

data class GlobePoints(
    val lons: List<Double?>,
    val lats: List<Double?>,
    val values: List<Double?>
)

data class TerrainData(
    val lonGrid: List<List<Double?>>,
    val latGrid: List<List<Double?>>,
    val zGrid: List<List<Double?>>
)

data class GlobeData(
    val globePoints: GlobePoints,
    val terrain: TerrainData,
    val vmin: Double,
    val vmax: Double,
    val units: String,
    val dateLabel: String,
    val markerSize: Int
)

internal object ClimateJsonParser {

    private fun JsonElement?.asDoubleOrNull(): Double? {
        if (this == null || this is JsonNull) return null
        val prim = this as? JsonPrimitive ?: return null
        return prim.doubleOrNull ?: prim.content.toDoubleOrNull()
    }

    private fun JsonElement?.asIntOrNull(): Int? {
        if (this == null || this is JsonNull) return null
        val prim = this as? JsonPrimitive ?: return null
        return prim.intOrNull ?: prim.doubleOrNull?.toInt() ?: prim.content.toIntOrNull()
    }

    private fun JsonElement?.asStringOrEmpty(): String {
        if (this == null || this is JsonNull) return ""
        return (this as? JsonPrimitive)?.content ?: this.toString()
    }

    private fun JsonElement?.asNullableString(): String? {
        if (this == null || this is JsonNull) return null
        return (this as? JsonPrimitive)?.content ?: this.toString()
    }

    private fun JsonElement?.asNullableDoubles(): List<Double?> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.map { it.asDoubleOrNull() }
    }

    private fun JsonElement?.asDoubles(): List<Double> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.map { it.asDoubleOrNull() ?: 0.0 }
    }

    private fun JsonElement?.asNullableMatrix(): List<List<Double?>> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.map { row -> row.asNullableDoubles() }
    }

    private fun JsonElement?.asStrings(): List<String> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.map { it.asStringOrEmpty() }
    }

    private fun JsonElement?.asInts(): List<Int> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.map { it.asIntOrNull() ?: 0 }
    }

    private fun JsonElement?.asBools(): List<Boolean> {
        val arr = this as? JsonArray ?: return emptyList()
        return arr.map { (it as? JsonPrimitive)?.booleanOrNull == true }
    }

    private fun JsonObject.obj(key: String): JsonObject =
        (this[key] as? JsonObject) ?: JsonObject(emptyMap())

    fun parseUploadPayload(root: JsonObject): UploadPayload {
        val datasetsArr = (root["datasets"] as? JsonArray) ?: JsonArray(emptyList())
        return UploadPayload(
            sessionId = root["session_id"].asStringOrEmpty(),
            datasets = datasetsArr.mapNotNull { (it as? JsonObject)?.let(::parseDatasetSummary) }
        )
    }

    fun parseDatasetSummary(obj: JsonObject): DatasetSummary {
        val globalAttrsObj = obj.obj("global_attrs")
        val globalAttrs = buildMap {
            globalAttrsObj.forEach { (k, v) -> put(k, v.asStringOrEmpty()) }
        }
        val varsDetail = ((obj["variables_detail"] as? JsonArray) ?: JsonArray(emptyList()))
            .mapNotNull { el ->
                val item = el as? JsonObject ?: return@mapNotNull null
                VariableDetail(
                    name = item["name"].asStringOrEmpty(),
                    longName = item["long_name"].asStringOrEmpty(),
                    units = item["units"].asStringOrEmpty(),
                    dims = item["dims"].asStrings(),
                    shape = item["shape"].asInts(),
                    dtype = item["dtype"].asStringOrEmpty()
                )
            }
        val coords = ((obj["coordinates"] as? JsonArray) ?: JsonArray(emptyList()))
            .mapNotNull { el ->
                val item = el as? JsonObject ?: return@mapNotNull null
                CoordinateDetail(
                    name = item["name"].asStringOrEmpty(),
                    size = item["size"].asIntOrNull() ?: 0,
                    min = item["min"].asStringOrEmpty(),
                    max = item["max"].asStringOrEmpty(),
                    dtype = item["dtype"].asStringOrEmpty()
                )
            }
        return DatasetSummary(
            filename = obj["filename"].asStringOrEmpty(),
            variables = obj["variables"].asStrings(),
            latDim = obj["lat_dim"].asNullableString(),
            lonDim = obj["lon_dim"].asNullableString(),
            timeDim = obj["time_dim"].asNullableString(),
            timeSteps = obj["time_steps"].asIntOrNull() ?: 0,
            latCount = obj["lat_count"].asIntOrNull() ?: 0,
            lonCount = obj["lon_count"].asIntOrNull() ?: 0,
            sizeMb = obj["size_mb"].asDoubleOrNull() ?: 0.0,
            timeLabels = obj["time_labels"].asStrings(),
            globalAttrs = globalAttrs,
            variablesDetail = varsDetail,
            coordinates = coords
        )
    }

    fun parseHeatmap(obj: JsonObject): HeatmapData = HeatmapData(
        lats = obj["lats"].asNullableDoubles(),
        lons = obj["lons"].asNullableDoubles(),
        values = obj["values"].asNullableMatrix(),
        vmin = obj["vmin"].asDoubleOrNull() ?: 0.0,
        vmax = obj["vmax"].asDoubleOrNull() ?: 1.0,
        units = obj["units"].asStringOrEmpty(),
        dateLabel = obj["date_label"].asStringOrEmpty(),
        latCount = obj["lat_count"].asIntOrNull() ?: 0,
        lonCount = obj["lon_count"].asIntOrNull() ?: 0
    )

    fun parseTimeSeries(obj: JsonObject): TimeSeriesData = TimeSeriesData(
        timeLabels = obj["time_labels"].asStrings(),
        values = obj["values"].asNullableDoubles(),
        rolling = obj["rolling"].asNullableDoubles(),
        trend = obj["trend"].asNullableDoubles(),
        anomalyMask = obj["anomaly_mask"].asBools(),
        slope = obj["slope"].asDoubleOrNull() ?: 0.0,
        intercept = obj["intercept"].asDoubleOrNull() ?: 0.0,
        totalChange = obj["total_change"].asDoubleOrNull() ?: 0.0,
        anomalyCount = obj["anomaly_count"].asIntOrNull() ?: 0,
        anomalyPct = obj["anomaly_pct"].asDoubleOrNull() ?: 0.0,
        monthlyMeans = obj["monthly_means"].asNullableDoubles(),
        units = obj["units"].asStringOrEmpty(),
        actualLat = obj["actual_lat"].asDoubleOrNull(),
        actualLon = obj["actual_lon"].asDoubleOrNull()
    )

    fun parseEvents(obj: JsonObject): EventsData {
        val summary = obj.obj("summary")
        val events = ((obj["events"] as? JsonArray) ?: JsonArray(emptyList())).mapNotNull { el ->
            val item = el as? JsonObject ?: return@mapNotNull null
            ClimateEvent(
                step = item["step"].asIntOrNull() ?: 0,
                date = item["date"].asStringOrEmpty(),
                type = item["type"].asStringOrEmpty(),
                value = item["value"].asStringOrEmpty(),
                zScore = item["z_score"].asStringOrEmpty(),
                severity = item["severity"].asStringOrEmpty()
            )
        }
        return EventsData(
            timeLabels = obj["time_labels"].asStrings(),
            tsValues = obj["ts_values"].asNullableDoubles(),
            trend = obj["trend"].asNullableDoubles(),
            events = events,
            summaryTotal = summary["total"].asIntOrNull() ?: events.size,
            summaryExtremeAnomalies = summary["extreme_anomalies"].asIntOrNull() ?: 0,
            summaryRecordBreaks = summary["record_breaks"].asIntOrNull() ?: 0,
            summaryRapidShifts = summary["rapid_shifts"].asIntOrNull() ?: 0,
            units = obj["units"].asStringOrEmpty()
        )
    }

    fun parseInsight(obj: JsonObject): InsightData {
        val percentilesObj = obj.obj("percentiles")
        val percentiles = buildMap {
            percentilesObj.forEach { (k, v) -> put(k, v.asDoubleOrNull()) }
        }
        val decadalMeans = ((obj["decadal_means"] as? JsonArray) ?: JsonArray(emptyList()))
            .mapNotNull { el ->
                val item = el as? JsonObject ?: return@mapNotNull null
                DecadalMean(
                    label = item["label"].asStringOrEmpty(),
                    mean = item["mean"].asDoubleOrNull() ?: 0.0
                )
            }
        val cards = ((obj["cards"] as? JsonArray) ?: JsonArray(emptyList()))
            .mapNotNull { el ->
                val item = el as? JsonObject ?: return@mapNotNull null
                InsightCardData(
                    title = item["title"].asStringOrEmpty(),
                    tone = item["tone"].asStringOrEmpty(),
                    body = item["body"].asStringOrEmpty()
                )
            }
        return InsightData(
            timeLabels = obj["time_labels"].asStrings(),
            tsValues = obj["ts_values"].asNullableDoubles(),
            trend = obj["trend"].asNullableDoubles(),
            zScores = obj["z_scores"].asNullableDoubles(),
            percentiles = percentiles,
            decadalMeans = decadalMeans,
            varianceRatio = obj["variance_ratio"].asDoubleOrNull(),
            signalToNoiseRatio = obj["signal_to_noise_ratio"].asDoubleOrNull(),
            seasonalStrength = obj["seasonal_strength"].asDoubleOrNull(),
            cards = cards,
            recentMean = obj["recent_mean"].asDoubleOrNull() ?: 0.0,
            historicMean = obj["historic_mean"].asDoubleOrNull() ?: 0.0,
            recentDelta = obj["recent_delta"].asDoubleOrNull() ?: 0.0,
            mean = obj["mean"].asDoubleOrNull() ?: 0.0,
            std = obj["std"].asDoubleOrNull() ?: 0.0,
            cv = obj["cv"].asDoubleOrNull(),
            units = obj["units"].asStringOrEmpty()
        )
    }

    fun parseModels(obj: JsonObject): ModelsData {
        val rawModels = obj.obj("models")
        val models = buildMap {
            rawModels.forEach { (name, value) ->
                val m = value as? JsonObject ?: return@forEach
                put(
                    name,
                    ModelForecast(
                        rmse = m["rmse"].asDoubleOrNull() ?: 0.0,
                        forecast = m["forecast"].asNullableDoubles(),
                        testPreds = m["test_preds"].asNullableDoubles()
                    )
                )
            }
        }
        return ModelsData(
            nTrain = obj["n_train"].asIntOrNull() ?: 0,
            nTest = obj["n_test"].asIntOrNull() ?: 0,
            models = models,
            bestModel = obj["best_model"].asStringOrEmpty(),
            improvementPct = obj["improvement_pct"].asDoubleOrNull() ?: 0.0,
            residuals = obj["residuals"].asNullableDoubles(),
            tsValues = obj["ts_values"].asNullableDoubles(),
            timeLabels = obj["time_labels"].asStrings(),
            units = obj["units"].asStringOrEmpty()
        )
    }

    fun parseCompare(obj: JsonObject): CompareData {
        val statsA = obj.obj("stats_a")
        val statsB = obj.obj("stats_b")
        val diffStats = obj.obj("diff_stats")
        val histAObj = obj.obj("hist_a")
        val histBObj = obj.obj("hist_b")
        val diffEl = obj["diff"]
        val diffMatrix = if (diffEl == null || diffEl is JsonNull) null else diffEl.asNullableMatrix()
        return CompareData(
            lats = obj["lats"].asNullableDoubles(),
            lons = obj["lons"].asNullableDoubles(),
            zA = obj["z_a"].asNullableMatrix(),
            zB = obj["z_b"].asNullableMatrix(),
            diff = diffMatrix,
            labelA = obj["label_a"].asStringOrEmpty(),
            labelB = obj["label_b"].asStringOrEmpty(),
            meanA = statsA["mean"].asDoubleOrNull(),
            stdA = statsA["std"].asDoubleOrNull(),
            meanB = statsB["mean"].asDoubleOrNull(),
            stdB = statsB["std"].asDoubleOrNull(),
            netChange = diffStats["net_change"].asDoubleOrNull(),
            warmingCells = diffStats["warming_cells"].asIntOrNull(),
            coolingCells = diffStats["cooling_cells"].asIntOrNull(),
            warmingPct = diffStats["warming_pct"].asDoubleOrNull(),
            coolingPct = diffStats["cooling_pct"].asDoubleOrNull(),
            maxAnomaly = diffStats["max_anomaly"].asDoubleOrNull(),
            histA = HistogramData(
                bins = histAObj["bins"].asDoubles(),
                counts = histAObj["counts"].asDoubles()
            ),
            histB = HistogramData(
                bins = histBObj["bins"].asDoubles(),
                counts = histBObj["counts"].asDoubles()
            ),
            units = obj["units"].asStringOrEmpty(),
            shapeMismatch = (obj["shape_mismatch"] as? JsonPrimitive)?.booleanOrNull == true,
            shapeA = obj["shape_a"].asInts(),
            shapeB = obj["shape_b"].asInts()
        )
    }

    private fun parseStoryEvent(obj: JsonObject): StoryEventData = StoryEventData(
        step = obj["step"].asIntOrNull() ?: 0,
        date = obj["date"].asStringOrEmpty(),
        value = obj["value"].asDoubleOrNull() ?: 0.0,
        zScore = obj["z_score"].asDoubleOrNull() ?: 0.0,
        spatialZ = obj["spatial_z"].asNullableMatrix(),
        spatialLats = obj["spatial_lats"].asNullableDoubles(),
        spatialLons = obj["spatial_lons"].asNullableDoubles()
    )

    fun parseStory(obj: JsonObject): StoryData {
        val forecastObj = obj.obj("forecast")
        val hotEvents = ((obj["top_hot_events"] as? JsonArray) ?: JsonArray(emptyList()))
            .mapNotNull { (it as? JsonObject)?.let(::parseStoryEvent) }
        val coldEvents = ((obj["top_cold_events"] as? JsonArray) ?: JsonArray(emptyList()))
            .mapNotNull { (it as? JsonObject)?.let(::parseStoryEvent) }
        return StoryData(
            datasetName = obj["dataset_name"].asStringOrEmpty(),
            variable = obj["variable"].asStringOrEmpty(),
            longName = obj["long_name"].asStringOrEmpty(),
            units = obj["units"].asStringOrEmpty(),
            timeLabels = obj["time_labels"].asStrings(),
            tsValues = obj["ts_values"].asNullableDoubles(),
            trend = obj["trend"].asNullableDoubles(),
            slope = obj["slope"].asDoubleOrNull() ?: 0.0,
            totalChange = obj["total_change"].asDoubleOrNull() ?: 0.0,
            mean = obj["mean"].asDoubleOrNull() ?: 0.0,
            std = obj["std"].asDoubleOrNull() ?: 0.0,
            anomalyThreshold = obj["anomaly_threshold"].asDoubleOrNull() ?: 2.0,
            anomalyCount = obj["anomaly_count"].asIntOrNull() ?: 0,
            anomalyPct = obj["anomaly_pct"].asDoubleOrNull() ?: 0.0,
            zScores = obj["z_scores"].asNullableDoubles(),
            topHotEvents = hotEvents,
            topColdEvents = coldEvents,
            forecast = StoryForecast(
                futureSteps = forecastObj["future_steps"].asIntOrNull() ?: 0,
                futureValues = forecastObj["future_values"].asNullableDoubles(),
                ciUpper = forecastObj["ci_upper"].asNullableDoubles(),
                ciLower = forecastObj["ci_lower"].asNullableDoubles()
            )
        )
    }

    fun parseGlobe(obj: JsonObject): GlobeData {
        val gp = obj.obj("globe_points")
        val tr = obj.obj("terrain")
        return GlobeData(
            globePoints = GlobePoints(
                lons = gp["lons"].asNullableDoubles(),
                lats = gp["lats"].asNullableDoubles(),
                values = gp["values"].asNullableDoubles()
            ),
            terrain = TerrainData(
                lonGrid = tr["lon_grid"].asNullableMatrix(),
                latGrid = tr["lat_grid"].asNullableMatrix(),
                zGrid = tr["z_grid"].asNullableMatrix()
            ),
            vmin = obj["vmin"].asDoubleOrNull() ?: 0.0,
            vmax = obj["vmax"].asDoubleOrNull() ?: 1.0,
            units = obj["units"].asStringOrEmpty(),
            dateLabel = obj["date_label"].asStringOrEmpty(),
            markerSize = obj["marker_size"].asIntOrNull() ?: 4
        )
    }
}
