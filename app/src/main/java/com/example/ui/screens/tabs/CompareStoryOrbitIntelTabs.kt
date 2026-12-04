package com.example.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CompareMode
import com.example.data.HeatmapData
import com.example.data.StoryData
import com.example.ui.components.BadgePill
import com.example.ui.components.ClimateBarChart
import com.example.ui.components.ClimateHeatmap
import com.example.ui.components.ClimateLineChart
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ErrorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlobeWebView
import com.example.ui.components.HeatmapLegend
import com.example.ui.components.LineSeriesSpec
import com.example.ui.components.LoadingCard
import com.example.ui.components.MetricCard
import com.example.ui.theme.AppColors
import com.example.viewmodel.AsyncState
import com.example.viewmodel.PyClimaUiState
import com.example.viewmodel.PyClimaViewModel
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompareLabTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val compareState by viewModel.compareState.collectAsStateWithLifecycle()
    val active = state.activeDatasetSummary

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Amber) {
            Text("Comparison Mode", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.compareMode == CompareMode.TWO_DATASETS,
                    onClick = { viewModel.setCompareMode(CompareMode.TWO_DATASETS) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text("Two Datasets") },
                    modifier = Modifier.testTag("compare_mode_datasets")
                )
                SegmentedButton(
                    selected = state.compareMode == CompareMode.TWO_TIMESTEPS,
                    onClick = { viewModel.setCompareMode(CompareMode.TWO_TIMESTEPS) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = { Text("Two Timesteps") },
                    modifier = Modifier.testTag("compare_mode_timesteps")
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (state.compareMode == CompareMode.TWO_DATASETS) {
                if (state.datasets.size < 2) {
                    Text(
                        "Upload at least two datasets to compare datasets side-by-side.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextMuted
                    )
                } else {
                    val names = state.datasets.map { it.filename }
                    DropdownSelector(
                        label = "Dataset A",
                        options = names,
                        selected = state.compareDatasetA ?: names.first(),
                        onSelect = { viewModel.setCompareDatasetA(it) },
                        testTagName = "compare_dataset_a"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DropdownSelector(
                        label = "Dataset B",
                        options = names,
                        selected = state.compareDatasetB ?: names.last(),
                        onSelect = { viewModel.setCompareDatasetB(it) },
                        testTagName = "compare_dataset_b"
                    )
                }
            } else if (active != null && active.timeSteps > 1) {
                val maxIdx = max(1, active.timeSteps - 1).toFloat()
                Text("Time step A: ${active.timeLabels.getOrNull(state.compareTimeIndexA) ?: state.compareTimeIndexA}")
                Slider(
                    value = state.compareTimeIndexA.toFloat().coerceIn(0f, maxIdx),
                    onValueChange = { viewModel.setCompareTimeA(it.roundToInt()) },
                    valueRange = 0f..maxIdx
                )
                Text("Time step B: ${active.timeLabels.getOrNull(state.compareTimeIndexB) ?: state.compareTimeIndexB}")
                Slider(
                    value = state.compareTimeIndexB.toFloat().coerceIn(0f, maxIdx),
                    onValueChange = { viewModel.setCompareTimeB(it.roundToInt()) },
                    valueRange = 0f..maxIdx
                )
            }
        }

        when (val cmp = compareState) {
            is AsyncState.Idle, is AsyncState.Loading -> {
                LoadingCard(message = "Comparing datasets and computing difference statistics...")
            }
            is AsyncState.Error -> ErrorCard(message = cmp.message)
            is AsyncState.Success -> {
                val data = cmp.data
                val flatAll = (data.zA.flatten() + data.zB.flatten()).filterNotNull().filter { !it.isNaN() }
                val sharedMin = flatAll.minOrNull() ?: 0.0
                val sharedMax = flatAll.maxOrNull() ?: 1.0

                val hmA = HeatmapData(
                    lats = data.lats,
                    lons = data.lons,
                    values = data.zA,
                    vmin = sharedMin,
                    vmax = sharedMax,
                    units = data.units,
                    dateLabel = data.labelA,
                    latCount = data.zA.size,
                    lonCount = data.zA.firstOrNull()?.size ?: 0
                )
                val hmB = HeatmapData(
                    lats = data.lats,
                    lons = data.lons,
                    values = data.zB,
                    vmin = sharedMin,
                    vmax = sharedMax,
                    units = data.units,
                    dateLabel = data.labelB,
                    latCount = data.zB.size,
                    lonCount = data.zB.firstOrNull()?.size ?: 0
                )

                GlassCard(accent = AppColors.Electric) {
                    Text("A • ${data.labelA}", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    ClimateHeatmap(data = hmA, colorscale = state.colorscale, height = 240.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        String.format(Locale.US, "Mean: %.3f • Std: %.3f %s", data.meanA ?: 0.0, data.stdA ?: 0.0, data.units),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextMuted
                    )
                }

                GlassCard(accent = AppColors.Cyan) {
                    Text("B • ${data.labelB}", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    ClimateHeatmap(data = hmB, colorscale = state.colorscale, height = 240.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    HeatmapLegend(
                        colorscale = state.colorscale,
                        minValue = sharedMin,
                        maxValue = sharedMax,
                        units = data.units
                    )
                }

                if (data.diff != null) {
                    val maxAnom = max(1e-3, data.maxAnomaly ?: 1.0)
                    GlassCard(accent = AppColors.Rose) {
                        Text("Difference Map (B - A)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        ClimateHeatmap(
                            data = HeatmapData(
                                lats = data.lats,
                                lons = data.lons,
                                values = data.diff,
                                vmin = -maxAnom,
                                vmax = maxAnom,
                                units = data.units,
                                dateLabel = "${data.labelB} - ${data.labelA}",
                                latCount = data.diff.size,
                                lonCount = data.diff.firstOrNull()?.size ?: 0
                            ),
                            colorscale = "RdBu_r",
                            height = 260.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HeatmapLegend("RdBu_r", -maxAnom, maxAnom, data.units)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "Net change",
                            value = String.format(Locale.US, "%.2f", data.netChange ?: 0.0),
                            accent = AppColors.Amber
                        )
                        MetricCard(
                            title = "Warming cells",
                            value = "${data.warmingCells ?: 0}",
                            delta = String.format(Locale.US, "%.1f%%", data.warmingPct ?: 0.0),
                            accent = AppColors.Rose
                        )
                        MetricCard(
                            title = "Cooling cells",
                            value = "${data.coolingCells ?: 0}",
                            delta = String.format(Locale.US, "%.1f%%", data.coolingPct ?: 0.0),
                            accent = AppColors.Electric
                        )
                        MetricCard(
                            title = "Max anomaly",
                            value = String.format(Locale.US, "%.3f", data.maxAnomaly ?: 0.0),
                            accent = AppColors.Cyan
                        )
                    }
                } else {
                    ErrorCard(
                        message = "Grids differ in shape (${data.shapeA} vs ${data.shapeB}). Difference map is unavailable."
                    )
                }
            }
        }
    }
}

private data class StoryChapterSpec(
    val title: String,
    val body: String,
    val accent: Color,
    val content: @Composable () -> Unit
)

@Composable
fun StoryModeTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val storyState by viewModel.storyState.collectAsStateWithLifecycle()

    when (val st = storyState) {
        is AsyncState.Idle, is AsyncState.Loading -> {
            LoadingCard(message = "Composing the guided climate narrative...")
        }
        is AsyncState.Error -> ErrorCard(message = st.message)
        is AsyncState.Success -> {
            val chapters = buildStoryChapters(st.data)
            val idx = state.storyChapter.coerceIn(0, max(0, chapters.size - 1))
            val chapter = chapters[idx]

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassCard(accent = chapter.accent) {
                    BadgePill(
                        label = "Chapter ${idx + 1} of ${chapters.size}",
                        color = chapter.accent
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(chapter.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = chapter.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AppColors.TextMuted
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.setStoryChapter(idx - 1) },
                            enabled = idx > 0,
                            modifier = Modifier.testTag("story_prev_button")
                        ) {
                            Text("Previous")
                        }
                        Button(
                            onClick = { viewModel.setStoryChapter(idx + 1) },
                            enabled = idx < chapters.size - 1,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Electric,
                                contentColor = AppColors.Bg0
                            ),
                            modifier = Modifier.testTag("story_next_button")
                        ) {
                            Text("Next", color = AppColors.Bg0)
                        }
                    }
                }

                chapter.content()
            }
        }
    }
}

private fun buildStoryChapters(data: StoryData): List<StoryChapterSpec> = buildList {
    add(
        StoryChapterSpec(
            title = "Meet the Dataset",
            body = "${data.longName.ifBlank { data.variable }} spans ${data.timeLabels.firstOrNull() ?: "start"} to ${data.timeLabels.lastOrNull() ?: "end"} with ${data.timeLabels.size} time steps.",
            accent = AppColors.Electric
        ) {
            GlassCard(accent = AppColors.Electric) {
                ClimateLineChart(
                    labels = data.timeLabels,
                    series = listOf(LineSeriesSpec("Series", data.tsValues, AppColors.Electric)),
                    height = 280.dp
                )
            }
        }
    )
    add(
        StoryChapterSpec(
            title = "The Long-Term Trend",
            body = "The record shows a ${if (data.slope >= 0) "rising" else "falling"} trend with total change ${String.format(Locale.US, "%.3f", data.totalChange)} ${data.units}.",
            accent = AppColors.Amber
        ) {
            GlassCard(accent = AppColors.Amber) {
                ClimateLineChart(
                    labels = data.timeLabels,
                    series = listOf(
                        LineSeriesSpec("Observed", data.tsValues, AppColors.Electric),
                        LineSeriesSpec("Trend", data.trend, AppColors.Amber, dashed = true)
                    ),
                    height = 280.dp
                )
            }
        }
    )
    add(
        StoryChapterSpec(
            title = "Anomaly Landscape",
            body = "${data.anomalyCount} anomalous time steps were found above the ${String.format(Locale.US, "%.1f", data.anomalyThreshold)}σ threshold.",
            accent = AppColors.Rose
        ) {
            GlassCard(accent = AppColors.Rose) {
                ClimateBarChart(
                    labels = data.timeLabels,
                    values = data.zScores,
                    color = AppColors.Rose,
                    negativeColor = AppColors.Electric,
                    height = 250.dp
                )
            }
        }
    )
    data.topHotEvents.forEach { ev ->
        add(
            StoryChapterSpec(
                title = "Hot Event • ${ev.date}",
                body = "A high-end anomaly reached ${String.format(Locale.US, "%.3f", ev.value)} ${data.units} with Z-score ${String.format(Locale.US, "%.2f", ev.zScore)}.",
                accent = AppColors.Rose
            ) {
                GlassCard(accent = AppColors.Rose) {
                    ClimateHeatmap(
                        data = HeatmapData(
                            lats = ev.spatialLats,
                            lons = ev.spatialLons,
                            values = ev.spatialZ,
                            vmin = -3.0,
                            vmax = 3.0,
                            units = data.units,
                            dateLabel = ev.date,
                            latCount = ev.spatialZ.size,
                            lonCount = ev.spatialZ.firstOrNull()?.size ?: 0
                        ),
                        colorscale = "RdBu_r",
                        height = 280.dp
                    )
                }
            }
        )
    }
    data.topColdEvents.firstOrNull()?.let { cold ->
        add(
            StoryChapterSpec(
                title = "Coldest Event • ${cold.date}",
                body = "The strongest negative anomaly fell to ${String.format(Locale.US, "%.3f", cold.value)} ${data.units} with Z-score ${String.format(Locale.US, "%.2f", cold.zScore)}.",
                accent = AppColors.Cyan
            ) {
                GlassCard(accent = AppColors.Cyan) {
                    ClimateHeatmap(
                        data = HeatmapData(
                            lats = cold.spatialLats,
                            lons = cold.spatialLons,
                            values = cold.spatialZ,
                            vmin = -3.0,
                            vmax = 3.0,
                            units = data.units,
                            dateLabel = cold.date,
                            latCount = cold.spatialZ.size,
                            lonCount = cold.spatialZ.firstOrNull()?.size ?: 0
                        ),
                        colorscale = "RdBu_r",
                        height = 280.dp
                    )
                }
            }
        )
    }
    add(
        StoryChapterSpec(
            title = "The Outlook",
            body = "The ${data.forecast.futureValues.size}-step linear forecast extends the current trend with a confidence envelope.",
            accent = AppColors.Lime
        ) {
            GlassCard(accent = AppColors.Lime) {
                val labels = data.timeLabels + List(data.forecast.futureValues.size) { "F${it + 1}" }
                val paddedForecast = List<Double?>(data.tsValues.size) { null } + data.forecast.futureValues
                ClimateLineChart(
                    labels = labels,
                    series = listOf(
                        LineSeriesSpec("Historical", data.tsValues, AppColors.Electric),
                        LineSeriesSpec("Forecast", paddedForecast, AppColors.Lime, dashed = true)
                    ),
                    height = 280.dp
                )
            }
        }
    )
}

@Composable
fun Orbit3DTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val globeState by viewModel.globeState.collectAsStateWithLifecycle()
    val labels = state.visibleTimeLabels

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Cyan) {
            Text("3D Globe + Terrain", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { viewModel.toggleGlobePlayback() },
                    enabled = state.visibleTimeSteps > 1,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Electric,
                        contentColor = AppColors.Bg0
                    ),
                    modifier = Modifier.testTag("globe_play_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.globePlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.globePlaying) "Stop" else "Play", color = AppColors.Bg0)
                }

                DropdownSelector(
                    label = "Speed",
                    options = listOf("slow", "normal", "fast"),
                    selected = state.globeSpeed,
                    onSelect = { viewModel.setGlobeSpeed(it) },
                    displayMapper = { it.replaceFirstChar { c -> c.uppercase() } },
                    modifier = Modifier.weight(1f),
                    testTagName = "globe_speed_dropdown"
                )
            }

            if (state.visibleMaxIndex > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = state.globeFrame.toFloat().coerceIn(0f, state.visibleMaxIndex.toFloat()),
                    onValueChange = { if (!state.globePlaying) viewModel.setGlobeFrame(it.roundToInt()) },
                    enabled = !state.globePlaying,
                    valueRange = 0f..state.visibleMaxIndex.toFloat()
                )
                val frameLabel = labels.getOrNull(state.globeFrame.coerceIn(0, max(0, labels.size - 1))) ?: ""
                Text(frameLabel, style = MaterialTheme.typography.bodySmall, color = AppColors.BadgeBlue)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Point cap: ${state.globePointCap}", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = state.globePointCap.toFloat(),
                onValueChange = { viewModel.setGlobePointCap(it.roundToInt()) },
                valueRange = 3000f..50000f
            )

            Text("Terrain samples: ${state.terrainMaxPoints}", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = state.terrainMaxPoints.toFloat(),
                onValueChange = { viewModel.setTerrainMaxPoints(it.roundToInt()) },
                valueRange = 30f..120f
            )

            Text(
                String.format(Locale.US, "Vertical exaggeration: %.1f", state.zExaggeration),
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = state.zExaggeration.toFloat(),
                onValueChange = { viewModel.setZExaggeration(it.toDouble()) },
                valueRange = 0.1f..5.0f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Contour lines", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.showContour,
                    onCheckedChange = { viewModel.setShowContour(it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wireframe", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.wireframe,
                    onCheckedChange = { viewModel.setWireframe(it) }
                )
            }
        }

        when (val gl = globeState) {
            is AsyncState.Idle, is AsyncState.Loading -> {
                LoadingCard(message = "Preparing globe points and terrain surfaces...")
            }
            is AsyncState.Error -> ErrorCard(message = gl.message)
            is AsyncState.Success -> {
                val data = gl.data
                GlassCard(accent = AppColors.Electric) {
                    Text(data.dateLabel, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    GlobeWebView(
                        data = data,
                        colorscale = state.colorscale,
                        zExaggeration = state.zExaggeration,
                        showContour = state.showContour,
                        wireframe = state.wireframe
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HeatmapLegend(state.colorscale, data.vmin, data.vmax, data.units)
                }
            }
        }
    }
}

@Composable
fun DatasetIntelTab(state: PyClimaUiState) {
    val summary = state.activeDatasetSummary
    if (summary == null) {
        ErrorCard(message = "No dataset metadata is loaded.")
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Electric) {
            Text("Global Attributes", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            if (summary.globalAttrs.isEmpty()) {
                Text(
                    "No global attributes found in this dataset.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextMuted
                )
            } else {
                summary.globalAttrs.entries.forEachIndexed { idx, (k, v) ->
                    if (idx > 0) HorizontalDivider(color = AppColors.Line)
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = k,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = AppColors.BadgeBlue
                        )
                        Text(
                            text = v.take(160),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextPrimary
                        )
                    }
                }
            }
        }

        GlassCard(accent = AppColors.Cyan) {
            Text("Variables", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            summary.variablesDetail.forEachIndexed { idx, detail ->
                if (idx > 0) HorizontalDivider(color = AppColors.Line)
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "${detail.name} (${detail.units.ifBlank { "unitless" }})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextPrimary
                    )
                    if (detail.longName.isNotBlank()) {
                        Text(detail.longName, style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
                    }
                    Text(
                        text = "Dims: ${detail.dims.joinToString(", ")} • Shape: ${detail.shape.joinToString(" × ")} • ${detail.dtype}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.BadgeCyan
                    )
                }
            }
        }

        GlassCard(accent = AppColors.Lime) {
            Text("Coordinates", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            summary.coordinates.forEachIndexed { idx, coord ->
                if (idx > 0) HorizontalDivider(color = AppColors.Line)
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "${coord.name} • size ${coord.size} (${coord.dtype})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "Range: ${coord.min} -> ${coord.max}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextMuted
                    )
                }
            }
        }
    }
}
