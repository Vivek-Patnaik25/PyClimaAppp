package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.SAMPLE_NETCDF_FILES
import com.example.data.ViewMode
import com.example.ui.components.AppBackground
import com.example.ui.components.ErrorCard
import com.example.ui.components.FeatureCard
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroPanel
import com.example.ui.components.LoadingCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeading
import com.example.ui.theme.AppColors
import com.example.viewmodel.PyClimaUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadScreen(
    state: PyClimaUiState,
    onPickFiles: () -> Unit,
    onUpdateApiUrl: (String) -> Unit,
    onRefreshHealth: () -> Unit,
    onSwitchView: () -> Unit
) {
    val context = LocalContext.current
    var apiUrlInput by remember(state.apiBaseUrl) { mutableStateOf(state.apiBaseUrl) }

    val features = remember {
        listOf(
            Triple(
                Icons.Outlined.Public,
                "Spatial Viz",
                "Global heatmaps of temperature, precipitation, and anomaly distributions."
            ) to AppColors.Electric,
            Triple(
                Icons.AutoMirrored.Outlined.ShowChart,
                "Temporal Analysis",
                "Time-series exploration with rolling averages and trend overlays."
            ) to AppColors.Cyan,
            Triple(
                Icons.Outlined.Psychology,
                "ML Pattern Detection",
                "Event detection, insight summaries, and forecast model comparison."
            ) to AppColors.Lime,
            Triple(
                Icons.Outlined.CompareArrows,
                "Compare Lab",
                "Side-by-side dataset or timestep difference analysis."
            ) to AppColors.Amber,
            Triple(
                Icons.AutoMirrored.Outlined.MenuBook,
                "Story Mode",
                "Guided climate narratives built from anomalies and forecasts."
            ) to AppColors.Rose,
            Triple(
                Icons.Outlined.TravelExplore,
                "3D Orbit",
                "Plotly-powered globe and terrain views for spatial diagnostics."
            ) to AppColors.BadgeBlue
        )
    }

    AppBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp)
                ) {
                    HeroPanel(
                        kicker = "PyClima Explorer+",
                        title = "Climate Intelligence, ",
                        highlight = "Reimagined",
                        description = "Transform raw NetCDF signals into decision-ready climate intelligence: spatial diagnostics, temporal drift analysis, anomaly mining, comparison workflows, and immersive 3D context.",
                        badges = listOf(
                            "NetCDF Native" to AppColors.BadgeBlue,
                            "3D Visualisation" to AppColors.BadgeCyan,
                            "ML Insights" to AppColors.BadgeGreen,
                            "Story Mode" to AppColors.BadgeAmber,
                            "Anomaly Detector" to AppColors.BadgeRed
                        ),
                        railItems = listOf(
                            "Spatial Domain" to "Global Grid Analysis",
                            "Temporal Domain" to "Trend + Event Timeline",
                            "ML Layer" to "Detection + Forecast",
                            "Visual Layer" to "2D Maps + 3D Surface"
                        ),
                        actions = {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onPickFiles,
                                    enabled = !state.isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AppColors.Electric,
                                        contentColor = AppColors.Bg0
                                    ),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                                    modifier = Modifier.testTag("upload_netcdf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Upload NetCDF Files",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AppColors.Bg0
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSwitchView,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("upload_switch_view_button")
                                ) {
                                    Text("Switch View")
                                }
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MetricCard(
                            title = "Current View",
                            value = state.viewMode.label,
                            accent = if (state.viewMode == ViewMode.STUDENT) AppColors.Electric else AppColors.Lime
                        )
                        MetricCard(
                            title = "API Status",
                            value = when (state.apiOnline) {
                                true -> "Connected"
                                false -> "Offline"
                                null -> "Checking"
                            },
                            accent = AppColors.Cyan
                        )
                        MetricCard(
                            title = "Workflow Hint",
                            value = if (state.viewMode == ViewMode.STUDENT) {
                                "Map -> Time -> ML"
                            } else {
                                "Compare -> ML -> 3D"
                            },
                            accent = AppColors.Amber
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    GlassCard(accent = AppColors.Cyan) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Backend API base URL",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    onUpdateApiUrl(apiUrlInput)
                                    onRefreshHealth()
                                },
                                modifier = Modifier.testTag("refresh_api_health_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Check API health",
                                    tint = AppColors.Cyan
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = apiUrlInput,
                            onValueChange = { apiUrlInput = it },
                            singleLine = true,
                            placeholder = { Text("https://pyclimaappp.onrender.com/api") },
                            supportingText = {
                                Text(
                                    "Use the live Render URL or http://10.0.2.2:8000/api for a local FastAPI server.",
                                    color = AppColors.TextMuted
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { onUpdateApiUrl(apiUrlInput) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = AppColors.GlassStrong,
                                unfocusedContainerColor = AppColors.GlassStrong,
                                focusedBorderColor = AppColors.LineStrong,
                                unfocusedBorderColor = AppColors.Line
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_base_url_input")
                        )
                    }

                    if (state.errorMessage != null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        ErrorCard(message = state.errorMessage)
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    SectionHeading(
                        title = "What You Can Explore",
                        subtitle = "Seven scientific climate analytics modules powered by your NetCDF files."
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cols = when {
                            maxWidth > 900.dp -> 3
                            maxWidth > 600.dp -> 2
                            else -> 1
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            features.chunked(cols).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    rowItems.forEach { (triple, color) ->
                                        FeatureCard(
                                            icon = triple.first,
                                            title = triple.second,
                                            description = triple.third,
                                            color = color,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(cols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    SectionHeading(
                        title = "Sample NetCDF Files",
                        subtitle = "Download any public NOAA or Xarray sample dataset, then upload it above."
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SAMPLE_NETCDF_FILES.forEach { sample ->
                            GlassCard(
                                accent = AppColors.Electric,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(sample.url))
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.testTag("sample_file_${sample.filename}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DownloadForOffline,
                                        contentDescription = null,
                                        tint = AppColors.Electric,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sample.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AppColors.TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${sample.filename}\n${sample.subtitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AppColors.TextMuted
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = "Open download link",
                                        tint = AppColors.TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            if (state.isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingCard(
                        message = "Uploading and indexing NetCDF files...",
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }
}
