package com.example.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ClimateBarChart
import com.example.ui.components.ClimateHeatmap
import com.example.ui.components.ClimateLineChart
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ErrorCard
import com.example.ui.components.GlassCard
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapAtlasTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val heatmapState by viewModel.heatmapState.collectAsStateWithLifecycle()
    val pointState by viewModel.pointSeriesState.collectAsStateWithLifecycle()
    val labels = state.visibleTimeLabels

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Electric) {
            Text(
                text = "Spatial Heatmap + Click-to-Analyze",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.toggleMapPlayback() },
                    enabled = state.visibleTimeSteps > 1,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Electric,
                        contentColor = AppColors.Bg0
                    ),
                    modifier = Modifier.testTag("map_play_toggle_button")
                ) {
                    Icon(
                        imageVector = if (state.mapPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.mapPlaying) "Stop" else "Play", color = AppColors.Bg0)
                }

                DropdownSelector(
                    label = "Speed",
                    options = listOf("slow", "normal", "fast"),
                    selected = state.mapSpeed,
                    onSelect = { viewModel.setMapSpeed(it) },
                    displayMapper = { it.replaceFirstChar { c -> c.uppercase() } },
                    modifier = Modifier.weight(1f),
                    testTagName = "map_speed_dropdown"
                )
            }

            if (state.visibleMaxIndex > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Slider(
                    value = state.mapFrame.toFloat().coerceIn(0f, state.visibleMaxIndex.toFloat()),
                    onValueChange = { if (!state.mapPlaying) viewModel.setMapFrame(it.roundToInt()) },
                    enabled = !state.mapPlaying,
                    valueRange = 0f..state.visibleMaxIndex.toFloat()
                )
            }
            val currentLabel = labels.getOrNull(state.mapFrame.coerceIn(0, max(0, labels.size - 1)))
                ?: "Step ${state.mapFrame}"
            Text(
                text = "$currentLabel • Frame ${state.mapFrame + 1}/${max(1, state.visibleTimeSteps)}",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.BadgeBlue
            )
        }

        when (val hm = heatmapState) {
            is AsyncState.Idle, is AsyncState.Loading -> {
                LoadingCard(message = "Rendering the active spatial frame...")
            }
            is AsyncState.Error -> {
                ErrorCard(message = hm.message)
            }
            is AsyncState.Success -> {
                val data = hm.data
                val flat = data.values.flatten().filterNotNull().filter { !it.isNaN() }

                GlassCard(accent = AppColors.Cyan) {
                    Text(data.dateLabel, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    ClimateHeatmap(
                        data = data,
                        colorscale = state.colorscale,
                        showGrid = state.showGrid,
                        selectedLat = state.selectedLat,
                        selectedLon = state.selectedLon,
                        onTap = { lat, lon -> viewModel.setSelectedPoint(lat, lon) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HeatmapLegend(
                        colorscale = state.colorscale,
                        minValue = data.vmin,
                        maxValue = data.vmax,
                        units = data.units
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Min",
                        value = if (flat.isEmpty()) "0" else String.format(Locale.US, "%.3f", flat.min()),
                        accent = AppColors.Electric
                    )
                    MetricCard(
                        title = "Max",
                        value = if (flat.isEmpty()) "0" else String.format(Locale.US, "%.3f", flat.max()),
                        accent = AppColors.Rose
                    )
                    MetricCard(
                        title = "Mean",
                        value = if (flat.isEmpty()) "0" else String.format(Locale.US, "%.3f", flat.average()),
                        accent = AppColors.Cyan
                    )
                    MetricCard(
                        title = "Cells",
                        value = "${data.latCount * data.lonCount}",
                        accent = AppColors.Lime
                    )
                }
            }
        }

        when (val ps = pointState) {
            is AsyncState.Idle -> {
                GlassCard(accent = AppColors.Amber) {
                    Text(
                        text = "Tap any map cell to run a local climate trend analysis for the nearest lat/lon grid point.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextMuted
                    )
                }
            }
            is AsyncState.Loading -> {
                LoadingCard(message = "Analyzing selected grid point...")
            }
            is AsyncState.Error -> {
                ErrorCard(message = ps.message)
            }
            is AsyncState.Success -> {
                val data = ps.data
                val anomalyDots = buildSet {
                    data.anomalyMask.forEachIndexed { idx, isAnom -> if (isAnom) add(idx) }
                }
                GlassCard(accent = AppColors.Amber) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "Local Analysis • %.2f°, %.2f°",
                                data.actualLat ?: 0.0,
                                data.actualLon ?: 0.0
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { viewModel.clearSelectedPoint() },
                            modifier = Modifier.testTag("clear_point_selection_button")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            title = "Trend",
                            value = if (data.slope >= 0) "Rising" else "Falling",
                            delta = String.format(Locale.US, "%.4f", data.slope),
                            accent = AppColors.Electric
                        )
                        MetricCard(
                            title = "Total change",
                            value = String.format(Locale.US, "%.3f", data.totalChange),
                            accent = AppColors.Cyan
                        )
                        MetricCard(
                            title = "Anomalies",
                            value = "${data.anomalyCount}",
                            delta = String.format(Locale.US, "%.1f%%", data.anomalyPct),
                            accent = AppColors.Rose
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    ClimateLineChart(
                        labels = data.timeLabels,
                        series = listOf(
                            LineSeriesSpec(
                                label = "Local",
                                values = data.values,
                                color = AppColors.Cyan,
                                showDotsAt = anomalyDots
                            ),
                            LineSeriesSpec(
                                label = "Trend",
                                values = data.trend,
                                color = AppColors.Amber,
                                dashed = true
                            )
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimeStudioTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val tsState by viewModel.timeSeriesState.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Cyan) {
            Text(
                text = "Temporal Analysis & Trend Detection",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(12.dp))
            DropdownSelector(
                label = "Spatial aggregation",
                options = listOf("mean", "max", "min", "std"),
                selected = state.timeAggregation,
                onSelect = { viewModel.setTimeAggregation(it) },
                displayMapper = {
                    when (it) {
                        "mean" -> "Global Mean"
                        "max" -> "Global Max"
                        "min" -> "Global Min"
                        else -> "Global Std"
                    }
                },
                testTagName = "time_aggregation_dropdown"
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Rolling average window: ${state.rollingWindow}",
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = state.rollingWindow.toFloat(),
                onValueChange = { viewModel.setRollingWindow(it.roundToInt()) },
                valueRange = 1f..24f,
                steps = 22
            )
        }

        when (val ts = tsState) {
            is AsyncState.Idle, is AsyncState.Loading -> {
                LoadingCard(message = "Computing the global time series...")
            }
            is AsyncState.Error -> {
                ErrorCard(message = ts.message)
            }
            is AsyncState.Success -> {
                val data = ts.data
                val anomalyDots = buildSet {
                    data.anomalyMask.forEachIndexed { idx, isAnom -> if (isAnom) add(idx) }
                }

                GlassCard(accent = AppColors.Electric) {
                    ClimateLineChart(
                        labels = data.timeLabels,
                        series = buildList {
                            add(
                                LineSeriesSpec(
                                    label = "Observed",
                                    values = data.values,
                                    color = AppColors.Electric,
                                    showDotsAt = anomalyDots
                                )
                            )
                            if (state.rollingWindow > 1) {
                                add(
                                    LineSeriesSpec(
                                        label = "Rolling",
                                        values = data.rolling,
                                        color = AppColors.Cyan
                                    )
                                )
                            }
                            add(
                                LineSeriesSpec(
                                    label = "Trend",
                                    values = data.trend,
                                    color = AppColors.Amber,
                                    dashed = true
                                )
                            )
                        },
                        height = 290.dp
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Slope",
                        value = String.format(Locale.US, "%.4f", data.slope),
                        accent = AppColors.Electric
                    )
                    MetricCard(
                        title = "Total change",
                        value = String.format(Locale.US, "%.3f", data.totalChange),
                        accent = AppColors.Cyan
                    )
                    MetricCard(
                        title = "Anomalies",
                        value = "${data.anomalyCount}",
                        delta = String.format(Locale.US, "%.1f%%", data.anomalyPct),
                        accent = AppColors.Rose
                    )
                }

                if (data.monthlyMeans.any { it != null }) {
                    GlassCard(accent = AppColors.Lime) {
                        Text(
                            text = "Monthly Mean Breakdown",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ClimateBarChart(
                            labels = listOf(
                                "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
                            ),
                            values = data.monthlyMeans,
                            color = AppColors.Cyan
                        )
                    }
                }
            }
        }
    }
}
