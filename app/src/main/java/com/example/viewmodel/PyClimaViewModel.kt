package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClimateApiService
import com.example.data.CompareData
import com.example.data.CompareMode
import com.example.data.DatasetSummary
import com.example.data.EventsData
import com.example.data.GlobeData
import com.example.data.HeatmapData
import com.example.data.InsightData
import com.example.data.ModelsData
import com.example.data.PreferencesRepository
import com.example.data.StoryData
import com.example.data.TimeSeriesData
import com.example.data.UploadFilePart
import com.example.data.ViewMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

sealed interface AsyncState<out T> {
    data object Idle : AsyncState<Nothing>
    data object Loading : AsyncState<Nothing>
    data class Success<T>(val data: T) : AsyncState<T>
    data class Error(val message: String) : AsyncState<Nothing>
}

data class PyClimaUiState(
    val preferencesLoaded: Boolean = false,
    val viewMode: ViewMode = ViewMode.STUDENT,
    val viewGatePassed: Boolean = false,
    val apiBaseUrl: String = PreferencesRepository.DEFAULT_API_BASE_URL,
    val apiOnline: Boolean? = null,
    val sessionId: String? = null,
    val datasets: List<DatasetSummary> = emptyList(),
    val activeDataset: String? = null,
    val selectedVariable: String? = null,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val anomalyThreshold: Double = ViewMode.STUDENT.defaultThreshold,
    val colorscale: String = ViewMode.STUDENT.colorscales.first(),
    val showGrid: Boolean = ViewMode.STUDENT.defaultShowGrid,
    val timeFilterEnabled: Boolean = false,
    val timeStartIdx: Int = 0,
    val timeEndIdx: Int = 0,
    val activeTabSlug: String = "map-atlas",
    val mapFrame: Int = 0,
    val mapPlaying: Boolean = false,
    val mapSpeed: String = "normal",
    val selectedLat: Double? = null,
    val selectedLon: Double? = null,
    val timeAggregation: String = "mean",
    val rollingWindow: Int = 3,
    val mlSubTab: Int = 0,
    val eventThreshold: Double = ViewMode.STUDENT.defaultThreshold,
    val spellLength: Int = 3,
    val forecastSteps: Int = 24,
    val compareMode: CompareMode = CompareMode.TWO_DATASETS,
    val compareDatasetA: String? = null,
    val compareDatasetB: String? = null,
    val compareTimeIndexA: Int = 0,
    val compareTimeIndexB: Int = 1,
    val storyChapter: Int = 0,
    val globeFrame: Int = 0,
    val globePlaying: Boolean = false,
    val globeSpeed: String = "normal",
    val globePointCap: Int = 16000,
    val terrainMaxPoints: Int = 80,
    val zExaggeration: Double = 1.0,
    val showContour: Boolean = true,
    val wireframe: Boolean = false
) {
    val activeDatasetSummary: DatasetSummary?
        get() = datasets.firstOrNull { it.filename == activeDataset } ?: datasets.firstOrNull()

    val hasDatasets: Boolean
        get() = sessionId != null && datasets.isNotEmpty()

    val totalTimeSteps: Int
        get() = activeDatasetSummary?.timeSteps ?: 0

    val visibleTimeSteps: Int
        get() = when {
            totalTimeSteps <= 0 -> 0
            !timeFilterEnabled -> totalTimeSteps
            else -> max(1, timeEndIdx - timeStartIdx + 1)
        }

    val visibleMaxIndex: Int
        get() = max(0, visibleTimeSteps - 1)

    val availableVariables: List<String>
        get() = activeDatasetSummary?.variables ?: emptyList()

    val effectiveTimeStart: Int
        get() = if (timeFilterEnabled) timeStartIdx else 0

    val effectiveTimeEnd: Int
        get() = if (timeFilterEnabled) timeEndIdx else max(0, totalTimeSteps - 1)

    val visibleTimeLabels: List<String>
        get() {
            val summary = activeDatasetSummary
            if (summary == null || summary.timeLabels.isEmpty()) {
                return List(max(1, visibleTimeSteps)) { "Step $it" }
            }
            if (!timeFilterEnabled) return summary.timeLabels
            val safeStart = timeStartIdx.coerceIn(0, max(0, summary.timeLabels.size - 1))
            val safeEnd = (timeEndIdx + 1).coerceIn(safeStart + 1, summary.timeLabels.size)
            return summary.timeLabels.subList(safeStart, safeEnd)
        }
}

class PyClimaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val api = ClimateApiService()

    private val _uiState = MutableStateFlow(PyClimaUiState())
    val uiState: StateFlow<PyClimaUiState> = _uiState.asStateFlow()

    private val _heatmapState = MutableStateFlow<AsyncState<HeatmapData>>(AsyncState.Idle)
    val heatmapState: StateFlow<AsyncState<HeatmapData>> = _heatmapState.asStateFlow()

    private val _pointSeriesState = MutableStateFlow<AsyncState<TimeSeriesData>>(AsyncState.Idle)
    val pointSeriesState: StateFlow<AsyncState<TimeSeriesData>> = _pointSeriesState.asStateFlow()

    private val _timeSeriesState = MutableStateFlow<AsyncState<TimeSeriesData>>(AsyncState.Idle)
    val timeSeriesState: StateFlow<AsyncState<TimeSeriesData>> = _timeSeriesState.asStateFlow()

    private val _eventsState = MutableStateFlow<AsyncState<EventsData>>(AsyncState.Idle)
    val eventsState: StateFlow<AsyncState<EventsData>> = _eventsState.asStateFlow()

    private val _insightState = MutableStateFlow<AsyncState<InsightData>>(AsyncState.Idle)
    val insightState: StateFlow<AsyncState<InsightData>> = _insightState.asStateFlow()

    private val _modelsState = MutableStateFlow<AsyncState<ModelsData>>(AsyncState.Idle)
    val modelsState: StateFlow<AsyncState<ModelsData>> = _modelsState.asStateFlow()

    private val _compareState = MutableStateFlow<AsyncState<CompareData>>(AsyncState.Idle)
    val compareState: StateFlow<AsyncState<CompareData>> = _compareState.asStateFlow()

    private val _storyState = MutableStateFlow<AsyncState<StoryData>>(AsyncState.Idle)
    val storyState: StateFlow<AsyncState<StoryData>> = _storyState.asStateFlow()

    private val _globeState = MutableStateFlow<AsyncState<GlobeData>>(AsyncState.Idle)
    val globeState: StateFlow<AsyncState<GlobeData>> = _globeState.asStateFlow()

    private var mapPlaybackJob: Job? = null
    private var globePlaybackJob: Job? = null
    private var heatmapJob: Job? = null
    private var pointJob: Job? = null
    private var timeSeriesJob: Job? = null
    private var eventsJob: Job? = null
    private var insightJob: Job? = null
    private var modelsJob: Job? = null
    private var compareJob: Job? = null
    private var storyJob: Job? = null
    private var globeJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = prefsRepo.load()
            _uiState.update {
                it.copy(
                    preferencesLoaded = true,
                    viewMode = stored.viewMode,
                    apiBaseUrl = stored.apiBaseUrl,
                    anomalyThreshold = stored.viewMode.defaultThreshold,
                    eventThreshold = stored.viewMode.defaultThreshold,
                    colorscale = stored.viewMode.colorscales.first(),
                    showGrid = stored.viewMode.defaultShowGrid
                )
            }
            checkHealth()
        }
    }

    fun checkHealth() {
        val url = _uiState.value.apiBaseUrl
        _uiState.update { it.copy(apiOnline = null) }
        viewModelScope.launch {
            val ok = api.healthCheck(url)
            _uiState.update { it.copy(apiOnline = ok) }
        }
    }

    fun setViewMode(mode: ViewMode) {
        viewModelScope.launch { prefsRepo.saveViewMode(mode) }
        _uiState.update {
            it.copy(
                viewMode = mode,
                anomalyThreshold = mode.defaultThreshold,
                eventThreshold = mode.defaultThreshold,
                colorscale = mode.colorscales.first(),
                showGrid = mode.defaultShowGrid
            )
        }
        refreshActiveTab()
    }

    fun proceedPastGate() {
        _uiState.update { it.copy(viewGatePassed = true) }
    }

    fun switchView() {
        stopPlayback()
        _uiState.update { it.copy(viewGatePassed = false) }
    }

    fun setApiBaseUrl(rawUrl: String) {
        val sanitized = rawUrl.trim().trimEnd('/')
        if (sanitized.isBlank()) return
        viewModelScope.launch { prefsRepo.saveApiBaseUrl(sanitized) }
        _uiState.update { it.copy(apiBaseUrl = sanitized) }
        checkHealth()
    }

    fun uploadUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val appContext = getApplication<Application>().applicationContext
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val parts = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: return@mapNotNull null
                        val filename = resolveDisplayName(appContext, uri)
                        UploadFilePart(filename = filename, bytes = bytes)
                    }
                }
                if (parts.isEmpty()) {
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = "Unable to read the selected file(s).")
                    }
                    return@launch
                }
                val payload = api.uploadFiles(_uiState.value.apiBaseUrl, parts)
                val first = payload.datasets.firstOrNull()
                if (first == null) {
                    _uiState.update {
                        it.copy(isBusy = false, errorMessage = "No valid NetCDF datasets were returned.")
                    }
                    return@launch
                }
                stopPlayback()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        apiOnline = true,
                        sessionId = payload.sessionId,
                        datasets = payload.datasets,
                        activeDataset = first.filename,
                        selectedVariable = first.variables.firstOrNull(),
                        timeFilterEnabled = false,
                        timeStartIdx = 0,
                        timeEndIdx = max(0, first.timeSteps - 1),
                        mapFrame = 0,
                        globeFrame = 0,
                        selectedLat = null,
                        selectedLon = null,
                        storyChapter = 0,
                        compareDatasetA = first.filename,
                        compareDatasetB = if (payload.datasets.size > 1) {
                            payload.datasets[1].filename
                        } else {
                            first.filename
                        },
                        compareTimeIndexA = 0,
                        compareTimeIndexB = min(1, max(0, first.timeSteps - 1)),
                        errorMessage = null
                    )
                }
                resetTabCaches()
                refreshActiveTab()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = e.message ?: "Failed to upload NetCDF files."
                    )
                }
            }
        }
    }

    private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "dataset.nc" } ?: "dataset.nc"
    }

    fun clearSession() {
        stopPlayback()
        val sid = _uiState.value.sessionId
        val url = _uiState.value.apiBaseUrl
        if (sid != null) {
            viewModelScope.launch { api.deleteSession(url, sid) }
        }
        resetTabCaches()
        _uiState.update {
            it.copy(
                sessionId = null,
                datasets = emptyList(),
                activeDataset = null,
                selectedVariable = null,
                selectedLat = null,
                selectedLon = null,
                mapFrame = 0,
                globeFrame = 0,
                storyChapter = 0,
                errorMessage = null
            )
        }
    }

    fun setActiveTab(slug: String) {
        if (_uiState.value.activeTabSlug != slug) {
            stopPlayback()
            _uiState.update { it.copy(activeTabSlug = slug) }
        }
        refreshActiveTab()
    }

    fun setActiveDataset(filename: String) {
        val summary = _uiState.value.datasets.firstOrNull { it.filename == filename } ?: return
        stopPlayback()
        val variable = if (summary.variables.contains(_uiState.value.selectedVariable)) {
            _uiState.value.selectedVariable
        } else {
            summary.variables.firstOrNull()
        }
        _uiState.update {
            it.copy(
                activeDataset = filename,
                selectedVariable = variable,
                timeFilterEnabled = false,
                timeStartIdx = 0,
                timeEndIdx = max(0, summary.timeSteps - 1),
                mapFrame = 0,
                globeFrame = 0,
                selectedLat = null,
                selectedLon = null,
                compareTimeIndexA = 0,
                compareTimeIndexB = min(1, max(0, summary.timeSteps - 1))
            )
        }
        resetTabCaches()
        refreshActiveTab()
    }

    fun setSelectedVariable(variable: String) {
        stopPlayback()
        _uiState.update {
            it.copy(
                selectedVariable = variable,
                mapFrame = 0,
                globeFrame = 0,
                selectedLat = null,
                selectedLon = null,
                storyChapter = 0
            )
        }
        resetTabCaches()
        refreshActiveTab()
    }

    fun setAnomalyThreshold(value: Double) {
        _uiState.update { it.copy(anomalyThreshold = value) }
        if (_uiState.value.selectedLat != null && _uiState.value.selectedLon != null) {
            loadPointSeries()
        }
        if (_uiState.value.activeTabSlug == "time-studio") loadTimeSeries()
        if (_uiState.value.activeTabSlug == "story-mode") loadStory()
    }

    fun setColorscale(value: String) {
        _uiState.update { it.copy(colorscale = value) }
    }

    fun setShowGrid(value: Boolean) {
        _uiState.update { it.copy(showGrid = value) }
    }

    fun setTimeFilterEnabled(enabled: Boolean) {
        stopPlayback()
        val total = _uiState.value.totalTimeSteps
        _uiState.update {
            it.copy(
                timeFilterEnabled = enabled,
                mapFrame = 0,
                globeFrame = 0,
                timeStartIdx = 0,
                timeEndIdx = max(0, total - 1)
            )
        }
        resetTabCaches()
        refreshActiveTab()
    }

    fun setTimeWindow(start: Int, end: Int) {
        val maxIdx = max(0, _uiState.value.totalTimeSteps - 1)
        val clampedStart = start.coerceIn(0, maxIdx)
        val clampedEnd = end.coerceIn(clampedStart, maxIdx)
        _uiState.update {
            it.copy(
                timeStartIdx = clampedStart,
                timeEndIdx = clampedEnd,
                mapFrame = min(it.mapFrame, clampedEnd - clampedStart),
                globeFrame = min(it.globeFrame, clampedEnd - clampedStart)
            )
        }
        refreshActiveTab()
    }

    fun setMapFrame(frame: Int) {
        val clamped = frame.coerceIn(0, _uiState.value.visibleMaxIndex)
        _uiState.update { it.copy(mapFrame = clamped) }
        loadHeatmap()
    }

    fun setMapSpeed(speed: String) {
        _uiState.update { it.copy(mapSpeed = speed) }
    }

    fun toggleMapPlayback() {
        if (_uiState.value.mapPlaying) {
            mapPlaybackJob?.cancel()
            _uiState.update { it.copy(mapPlaying = false) }
            return
        }
        _uiState.update { it.copy(mapPlaying = true) }
        mapPlaybackJob = viewModelScope.launch {
            while (_uiState.value.mapPlaying) {
                delay(speedDelayMs(_uiState.value.mapSpeed))
                val cur = _uiState.value
                if (!cur.mapPlaying) break
                if (cur.mapFrame >= cur.visibleMaxIndex) {
                    _uiState.update { it.copy(mapPlaying = false) }
                    break
                }
                _uiState.update { it.copy(mapFrame = it.mapFrame + 1) }
                loadHeatmap()
            }
        }
    }

    fun setSelectedPoint(lat: Double, lon: Double) {
        _uiState.update { it.copy(selectedLat = lat, selectedLon = lon) }
        loadPointSeries()
    }

    fun clearSelectedPoint() {
        pointJob?.cancel()
        _uiState.update { it.copy(selectedLat = null, selectedLon = null) }
        _pointSeriesState.value = AsyncState.Idle
    }

    fun setTimeAggregation(agg: String) {
        _uiState.update { it.copy(timeAggregation = agg) }
        loadTimeSeries()
    }

    fun setRollingWindow(window: Int) {
        _uiState.update { it.copy(rollingWindow = window.coerceIn(1, 24)) }
        loadTimeSeries()
    }

    fun setMlSubTab(index: Int) {
        _uiState.update { it.copy(mlSubTab = index) }
        when (index) {
            0 -> loadEvents()
            1 -> loadInsight()
            2 -> loadModels()
        }
    }

    fun setEventThreshold(value: Double) {
        _uiState.update { it.copy(eventThreshold = value) }
        loadEvents()
    }

    fun setSpellLength(value: Int) {
        _uiState.update { it.copy(spellLength = value.coerceIn(2, 10)) }
        loadEvents()
    }

    fun setForecastSteps(value: Int) {
        _uiState.update { it.copy(forecastSteps = value.coerceIn(5, 60)) }
        loadModels()
    }

    fun setCompareMode(mode: CompareMode) {
        _uiState.update { it.copy(compareMode = mode) }
        loadCompare()
    }

    fun setCompareDatasetA(name: String) {
        _uiState.update { it.copy(compareDatasetA = name) }
        loadCompare()
    }

    fun setCompareDatasetB(name: String) {
        _uiState.update { it.copy(compareDatasetB = name) }
        loadCompare()
    }

    fun setCompareTimeA(idx: Int) {
        _uiState.update { it.copy(compareTimeIndexA = idx) }
        loadCompare()
    }

    fun setCompareTimeB(idx: Int) {
        _uiState.update { it.copy(compareTimeIndexB = idx) }
        loadCompare()
    }

    fun setStoryChapter(chapter: Int) {
        _uiState.update { it.copy(storyChapter = max(0, chapter)) }
    }

    fun setGlobeFrame(frame: Int) {
        val clamped = frame.coerceIn(0, _uiState.value.visibleMaxIndex)
        _uiState.update { it.copy(globeFrame = clamped) }
        loadGlobe()
    }

    fun setGlobeSpeed(speed: String) {
        _uiState.update { it.copy(globeSpeed = speed) }
    }

    fun toggleGlobePlayback() {
        if (_uiState.value.globePlaying) {
            globePlaybackJob?.cancel()
            _uiState.update { it.copy(globePlaying = false) }
            return
        }
        _uiState.update { it.copy(globePlaying = true) }
        globePlaybackJob = viewModelScope.launch {
            while (_uiState.value.globePlaying) {
                delay(speedDelayMs(_uiState.value.globeSpeed))
                val cur = _uiState.value
                if (!cur.globePlaying) break
                if (cur.globeFrame >= cur.visibleMaxIndex) {
                    _uiState.update { it.copy(globePlaying = false) }
                    break
                }
                _uiState.update { it.copy(globeFrame = it.globeFrame + 1) }
                loadGlobe()
            }
        }
    }

    fun setGlobePointCap(cap: Int) {
        _uiState.update { it.copy(globePointCap = cap.coerceIn(3000, 50000)) }
        loadGlobe()
    }

    fun setTerrainMaxPoints(pts: Int) {
        _uiState.update { it.copy(terrainMaxPoints = pts.coerceIn(30, 120)) }
        loadGlobe()
    }

    fun setZExaggeration(value: Double) {
        _uiState.update { it.copy(zExaggeration = value.coerceIn(0.1, 5.0)) }
    }

    fun setShowContour(show: Boolean) {
        _uiState.update { it.copy(showContour = show) }
    }

    fun setWireframe(wireframe: Boolean) {
        _uiState.update { it.copy(wireframe = wireframe) }
    }

    fun refreshActiveTab() {
        val s = _uiState.value
        if (!s.hasDatasets || s.selectedVariable == null) return
        when (s.activeTabSlug) {
            "map-atlas" -> {
                loadHeatmap()
                if (s.selectedLat != null && s.selectedLon != null) loadPointSeries()
            }
            "time-studio" -> loadTimeSeries()
            "ml-insights" -> when (s.mlSubTab) {
                0 -> loadEvents()
                1 -> loadInsight()
                else -> loadModels()
            }
            "compare-lab" -> loadCompare()
            "story-mode" -> loadStory()
            "orbit-3d" -> loadGlobe()
        }
    }

    private fun loadHeatmap() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        heatmapJob?.cancel()
        _heatmapState.value = AsyncState.Loading
        heatmapJob = viewModelScope.launch {
            try {
                val res = api.fetchHeatmap(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    timeIndex = s.mapFrame,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _heatmapState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _heatmapState.value = AsyncState.Error(e.message ?: "Failed to load heatmap.")
            }
        }
    }

    private fun loadPointSeries() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        val lat = s.selectedLat ?: return
        val lon = s.selectedLon ?: return
        pointJob?.cancel()
        _pointSeriesState.value = AsyncState.Loading
        pointJob = viewModelScope.launch {
            try {
                val res = api.fetchTimeSeries(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    aggregation = "mean",
                    rollingWindow = 3,
                    anomalyThreshold = s.anomalyThreshold,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd,
                    lat = lat,
                    lon = lon
                )
                _pointSeriesState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _pointSeriesState.value = AsyncState.Error(e.message ?: "Failed to load local series.")
            }
        }
    }

    private fun loadTimeSeries() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        timeSeriesJob?.cancel()
        _timeSeriesState.value = AsyncState.Loading
        timeSeriesJob = viewModelScope.launch {
            try {
                val res = api.fetchTimeSeries(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    aggregation = s.timeAggregation,
                    rollingWindow = s.rollingWindow,
                    anomalyThreshold = s.anomalyThreshold,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _timeSeriesState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _timeSeriesState.value = AsyncState.Error(e.message ?: "Failed to load time series.")
            }
        }
    }

    private fun loadEvents() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        eventsJob?.cancel()
        _eventsState.value = AsyncState.Loading
        eventsJob = viewModelScope.launch {
            try {
                val res = api.fetchEvents(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    anomalyThreshold = s.eventThreshold,
                    spellLength = s.spellLength,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _eventsState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _eventsState.value = AsyncState.Error(e.message ?: "Failed to detect events.")
            }
        }
    }

    private fun loadInsight() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        insightJob?.cancel()
        _insightState.value = AsyncState.Loading
        insightJob = viewModelScope.launch {
            try {
                val res = api.fetchInsight(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _insightState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _insightState.value = AsyncState.Error(e.message ?: "Failed to build insight layer.")
            }
        }
    }

    private fun loadModels() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        modelsJob?.cancel()
        _modelsState.value = AsyncState.Loading
        modelsJob = viewModelScope.launch {
            try {
                val res = api.fetchModels(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    forecastSteps = s.forecastSteps,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _modelsState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _modelsState.value = AsyncState.Error(e.message ?: "Failed to compare forecast models.")
            }
        }
    }

    private fun loadCompare() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val variable = s.selectedVariable ?: return
        compareJob?.cancel()
        if (s.compareMode == CompareMode.TWO_DATASETS) {
            val fileA = s.compareDatasetA ?: s.datasets.firstOrNull()?.filename
            val fileB = s.compareDatasetB ?: s.datasets.lastOrNull()?.filename
            if (s.datasets.size < 2 || fileA == null || fileB == null) {
                _compareState.value = AsyncState.Error("Upload at least two datasets to compare datasets side-by-side.")
                return
            }
            _compareState.value = AsyncState.Loading
            compareJob = viewModelScope.launch {
                try {
                    val res = api.compareDatasets(
                        baseUrl = s.apiBaseUrl,
                        sessionId = sid,
                        variable = variable,
                        filenameA = fileA,
                        filenameB = fileB,
                        timeStartIdx = s.effectiveTimeStart,
                        timeEndIdx = s.effectiveTimeEnd
                    )
                    _compareState.value = AsyncState.Success(res)
                } catch (e: Exception) {
                    _compareState.value = AsyncState.Error(e.message ?: "Comparison failed.")
                }
            }
        } else {
            val file = s.activeDataset ?: return
            _compareState.value = AsyncState.Loading
            compareJob = viewModelScope.launch {
                try {
                    val res = api.compareTimesteps(
                        baseUrl = s.apiBaseUrl,
                        sessionId = sid,
                        filename = file,
                        variable = variable,
                        timeIndexA = s.compareTimeIndexA,
                        timeIndexB = s.compareTimeIndexB
                    )
                    _compareState.value = AsyncState.Success(res)
                } catch (e: Exception) {
                    _compareState.value = AsyncState.Error(e.message ?: "Timestep comparison failed.")
                }
            }
        }
    }

    private fun loadStory() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        storyJob?.cancel()
        _storyState.value = AsyncState.Loading
        storyJob = viewModelScope.launch {
            try {
                val res = api.fetchStory(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    anomalyThreshold = s.anomalyThreshold,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _storyState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _storyState.value = AsyncState.Error(e.message ?: "Failed to compose story mode.")
            }
        }
    }

    private fun loadGlobe() {
        val s = _uiState.value
        val sid = s.sessionId ?: return
        val file = s.activeDataset ?: return
        val variable = s.selectedVariable ?: return
        globeJob?.cancel()
        _globeState.value = AsyncState.Loading
        globeJob = viewModelScope.launch {
            try {
                val res = api.fetchGlobe(
                    baseUrl = s.apiBaseUrl,
                    sessionId = sid,
                    filename = file,
                    variable = variable,
                    timeIndex = s.globeFrame,
                    pointCap = s.globePointCap,
                    terrainMaxPts = s.terrainMaxPoints,
                    timeStartIdx = s.effectiveTimeStart,
                    timeEndIdx = s.effectiveTimeEnd
                )
                _globeState.value = AsyncState.Success(res)
            } catch (e: Exception) {
                _globeState.value = AsyncState.Error(e.message ?: "Failed to load 3D globe.")
            }
        }
    }

    private fun stopPlayback() {
        mapPlaybackJob?.cancel()
        globePlaybackJob?.cancel()
        _uiState.update { it.copy(mapPlaying = false, globePlaying = false) }
    }

    private fun resetTabCaches() {
        _heatmapState.value = AsyncState.Idle
        _pointSeriesState.value = AsyncState.Idle
        _timeSeriesState.value = AsyncState.Idle
        _eventsState.value = AsyncState.Idle
        _insightState.value = AsyncState.Idle
        _modelsState.value = AsyncState.Idle
        _compareState.value = AsyncState.Idle
        _storyState.value = AsyncState.Idle
        _globeState.value = AsyncState.Idle
    }

    private fun speedDelayMs(speed: String): Long = when (speed) {
        "slow" -> 700L
        "fast" -> 120L
        else -> 320L
    }
}
