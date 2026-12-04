package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ClimateApiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val octetMediaType = "application/octet-stream".toMediaType()

    private fun cleanBaseUrl(baseUrl: String): String =
        baseUrl.trim().trimEnd('/')

    suspend fun healthCheck(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        val url = "${cleanBaseUrl(baseUrl)}/health"
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun uploadFiles(
        baseUrl: String,
        files: List<UploadFilePart>
    ): UploadPayload = withContext(Dispatchers.IO) {
        val multipartBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
        for (part in files) {
            multipartBuilder.addFormDataPart(
                name = "files",
                filename = part.filename,
                body = part.bytes.toRequestBody(octetMediaType)
            )
        }
        val request = Request.Builder()
            .url("${cleanBaseUrl(baseUrl)}/upload")
            .post(multipartBuilder.build())
            .build()
        val root = executeJson(request)
        ClimateJsonParser.parseUploadPayload(root)
    }

    suspend fun deleteSession(baseUrl: String, sessionId: String) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${cleanBaseUrl(baseUrl)}/session/$sessionId")
            .delete()
            .build()
        try {
            client.newCall(request).execute().use { }
        } catch (_: Exception) {
            // Best-effort session cleanup
        }
    }

    suspend fun fetchHeatmap(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        timeIndex: Int,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): HeatmapData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("time_index", timeIndex)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseHeatmap(postJson(baseUrl, "/heatmap", body))
    }

    suspend fun fetchTimeSeries(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        aggregation: String,
        rollingWindow: Int,
        anomalyThreshold: Double,
        timeStartIdx: Int,
        timeEndIdx: Int,
        lat: Double? = null,
        lon: Double? = null
    ): TimeSeriesData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("aggregation", aggregation)
            put("rolling_window", rollingWindow)
            put("anomaly_threshold", anomalyThreshold)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
            if (lat != null) put("lat", lat)
            if (lon != null) put("lon", lon)
        }
        ClimateJsonParser.parseTimeSeries(postJson(baseUrl, "/timeseries", body))
    }

    suspend fun fetchEvents(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        anomalyThreshold: Double,
        spellLength: Int,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): EventsData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("anomaly_threshold", anomalyThreshold)
            put("spell_length", spellLength)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseEvents(postJson(baseUrl, "/ml_events", body))
    }

    suspend fun fetchInsight(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): InsightData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseInsight(postJson(baseUrl, "/ml_insight", body))
    }

    suspend fun fetchModels(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        forecastSteps: Int,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): ModelsData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("forecast_steps", forecastSteps)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseModels(postJson(baseUrl, "/ml_models", body))
    }

    suspend fun compareDatasets(
        baseUrl: String,
        sessionId: String,
        variable: String,
        filenameA: String,
        filenameB: String,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): CompareData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("variable", variable)
            put("filename_a", filenameA)
            put("filename_b", filenameB)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseCompare(postJson(baseUrl, "/compare", body))
    }

    suspend fun compareTimesteps(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        timeIndexA: Int,
        timeIndexB: Int
    ): CompareData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("time_index_a", timeIndexA)
            put("time_index_b", timeIndexB)
        }
        ClimateJsonParser.parseCompare(postJson(baseUrl, "/compare", body))
    }

    suspend fun fetchStory(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        anomalyThreshold: Double,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): StoryData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("anomaly_threshold", anomalyThreshold)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseStory(postJson(baseUrl, "/story", body))
    }

    suspend fun fetchGlobe(
        baseUrl: String,
        sessionId: String,
        filename: String,
        variable: String,
        timeIndex: Int,
        pointCap: Int,
        terrainMaxPts: Int,
        timeStartIdx: Int,
        timeEndIdx: Int
    ): GlobeData = withContext(Dispatchers.IO) {
        val body = buildJsonObject {
            put("session_id", sessionId)
            put("filename", filename)
            put("variable", variable)
            put("time_index", timeIndex)
            put("point_cap", pointCap)
            put("terrain_max_pts", terrainMaxPts)
            put("time_start_idx", timeStartIdx)
            put("time_end_idx", timeEndIdx)
        }
        ClimateJsonParser.parseGlobe(postJson(baseUrl, "/globe", body))
    }

    private fun postJson(baseUrl: String, path: String, payload: JsonObject): JsonObject {
        val request = Request.Builder()
            .url("${cleanBaseUrl(baseUrl)}$path")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        return executeJson(request)
    }

    private fun executeJson(request: Request): JsonObject {
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val detail = try {
                    val errObj = json.parseToJsonElement(raw).jsonObject
                    (errObj["detail"] as? JsonPrimitive)?.content
                } catch (_: Exception) {
                    null
                }
                throw IOException(detail ?: "HTTP ${response.code}: ${response.message}")
            }
            if (raw.isBlank()) return JsonObject(emptyMap())
            return json.parseToJsonElement(raw).jsonObject
        }
    }
}
