package com.example.ui.screens.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ClimateBarChart
import com.example.ui.components.ClimateLineChart
import com.example.ui.components.ErrorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LineSeriesSpec
import com.example.ui.components.LoadingCard
import com.example.ui.components.MetricCard
import com.example.ui.theme.AppColors
import com.example.viewmodel.AsyncState
import com.example.viewmodel.PyClimaUiState
import com.example.viewmodel.PyClimaViewModel
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MlInsightsTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Lime) {
            Text("ML Insights", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val subTabs = listOf("Events", "Insights", "Models")
                subTabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = state.mlSubTab == idx,
                        onClick = { viewModel.setMlSubTab(idx) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = subTabs.size),
                        label = { Text(label) },
                        modifier = Modifier.testTag("ml_subtab_$idx")
                    )
                }
            }
        }

        when (state.mlSubTab) {
            0 -> EventDetectorSubTab(state = state, viewModel = viewModel)
            1 -> InsightLayerSubTab(viewModel = viewModel)
            else -> ModelComparisonSubTab(state = state, viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventDetectorSubTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Rose) {
            Text("Climate Event Detector", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Text(String.format(Locale.US, "Anomaly threshold: %.1fσ", state.eventThreshold))
            Slider(
                value = state.eventThreshold.toFloat().coerceIn(1f, 4f),
                onValueChange = { viewModel.setEventThreshold(it.toDouble()) },
                valueRange = 1f..4f
            )
            Text("Minimum spell length: ${state.spellLength} steps")
            Slider(
                value = state.spellLength.toFloat().coerceIn(2f, 10f),
                onValueChange = { viewModel.setSpellLength(it.roundToInt()) },
                valueRange = 2f..10f,
                steps = 7
            )
        }

        when (val ev = eventsState) {
            is AsyncState.Idle, is AsyncState.Loading -> {
                LoadingCard(message = "Detecting extreme events and warm spells...")
            }
            is AsyncState.Error -> ErrorCard(message = ev.message)
            is AsyncState.Success -> {
                val data = ev.data
                val eventDots = data.events.map { it.step }.toSet()

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard("Total events", "${data.summaryTotal}", accent = AppColors.Rose)
                    MetricCard("Extreme anomalies", "${data.summaryExtremeAnomalies}", accent = AppColors.Electric)
                    MetricCard("Record breaks", "${data.summaryRecordBreaks}", accent = AppColors.Amber)
                    MetricCard("Rapid shifts", "${data.summaryRapidShifts}", accent = AppColors.Cyan)
                }

                GlassCard(accent = AppColors.Cyan) {
                    ClimateLineChart(
                        labels = data.timeLabels,
                        series = listOf(
                            LineSeriesSpec(
                                label = "Observed",
                                values = data.tsValues,
                                color = AppColors.Electric,
                                showDotsAt = eventDots
                            ),
                            LineSeriesSpec(
                                label = "Trend",
                                values = data.trend,
                                color = AppColors.Amber,
                                dashed = true
                            )
                        ),
                        height = 290.dp
                    )
                }

                GlassCard(accent = AppColors.Amber) {
                    Text("Event Catalogue", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (data.events.isEmpty()) {
                        Text(
                            "No extreme events detected at this threshold.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.TextMuted
                        )
                    } else {
                        data.events.take(24).forEachIndexed { idx, event ->
                            if (idx > 0) HorizontalDivider(color = AppColors.Line)
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = "${event.type} • ${event.date}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AppColors.TextPrimary
                                )
                                Text(
                                    text = "${event.value} • ${event.zScore} • ${event.severity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsightLayerSubTab(viewModel: PyClimaViewModel) {
    val insightState by viewModel.insightState.collectAsStateWithLifecycle()

    when (val ins = insightState) {
        is AsyncState.Idle, is AsyncState.Loading -> {
            LoadingCard(message = "Building the statistical insight layer...")
        }
        is AsyncState.Error -> ErrorCard(message = ins.message)
        is AsyncState.Success -> {
            val data = ins.data
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard("Mean", String.format(Locale.US, "%.3f", data.mean), accent = AppColors.Electric)
                    MetricCard("Std dev", String.format(Locale.US, "%.3f", data.std), accent = AppColors.Cyan)
                    MetricCard("Recent delta", String.format(Locale.US, "%.3f", data.recentDelta), accent = AppColors.Amber)
                    MetricCard(
                        "SNR",
                        String.format(Locale.US, "%.2f", data.signalToNoiseRatio ?: 0.0),
                        accent = AppColors.Lime
                    )
                }

                data.cards.forEach { card ->
                    GlassCard(accent = toneColor(card.tone)) {
                        Text(card.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = card.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppColors.TextMuted
                        )
                    }
                }

                if (data.decadalMeans.isNotEmpty()) {
                    GlassCard(accent = AppColors.Cyan) {
                        Text("Decadal Means", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        ClimateBarChart(
                            labels = data.decadalMeans.map { it.label },
                            values = data.decadalMeans.map { it.mean },
                            color = AppColors.Cyan
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ModelComparisonSubTab(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel
) {
    val modelsState by viewModel.modelsState.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(accent = AppColors.Lime) {
            Text("Forecast Horizon: ${state.forecastSteps} steps", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Slider(
                value = state.forecastSteps.toFloat().coerceIn(5f, 60f),
                onValueChange = { viewModel.setForecastSteps(it.roundToInt()) },
                valueRange = 5f..60f
            )
        }

        when (val mod = modelsState) {
            is AsyncState.Idle, is AsyncState.Loading -> {
                LoadingCard(message = "Training forecast models and ranking RMSE...")
            }
            is AsyncState.Error -> ErrorCard(message = mod.message)
            is AsyncState.Success -> {
                val data = mod.data
                val best = data.models[data.bestModel]
                val forecastLabels = data.timeLabels + List(best?.forecast?.size ?: 0) { "F${it + 1}" }
                val bestForecastSeries = List<Double?>(data.tsValues.size) { null } + (best?.forecast ?: emptyList())

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    data.models.forEach { (name, forecast) ->
                        val isBest = name == data.bestModel
                        MetricCard(
                            title = name,
                            value = String.format(Locale.US, "%.4f", forecast.rmse),
                            delta = if (isBest) "Best model" else null,
                            accent = if (isBest) AppColors.Lime else AppColors.Electric
                        )
                    }
                }

                GlassCard(accent = AppColors.Electric) {
                    Text(
                        text = "Best Model • ${data.bestModel} (${String.format(Locale.US, "%.1f%%", data.improvementPct)} improvement)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ClimateLineChart(
                        labels = forecastLabels,
                        series = listOf(
                            LineSeriesSpec(
                                label = "Historical",
                                values = data.tsValues,
                                color = AppColors.Electric
                            ),
                            LineSeriesSpec(
                                label = "${data.bestModel} Forecast",
                                values = bestForecastSeries,
                                color = AppColors.Lime,
                                dashed = true
                            )
                        ),
                        height = 290.dp
                    )
                }

                if (data.residuals.isNotEmpty()) {
                    GlassCard(accent = AppColors.Amber) {
                        Text(
                            text = "Residuals for ${data.bestModel}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ClimateBarChart(
                            labels = List(data.residuals.size) { "T${it + 1}" },
                            values = data.residuals,
                            color = AppColors.Rose,
                            negativeColor = AppColors.Electric
                        )
                    }
                }
            }
        }
    }
}

private fun toneColor(tone: String): Color = when (tone) {
    "amber" -> AppColors.Amber
    "green" -> AppColors.Lime
    "rose" -> AppColors.Rose
    "cyan" -> AppColors.Cyan
    else -> AppColors.Electric
}
