package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Dataset
import androidx.compose.material.icons.outlined.LayersClear
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DatasetSummary
import com.example.data.SAMPLE_NETCDF_FILES
import com.example.data.ViewMode
import com.example.ui.components.AppBackground
import com.example.ui.components.BadgePill
import com.example.ui.components.DropdownSelector
import com.example.ui.components.ErrorCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeading
import com.example.ui.screens.tabs.CompareLabTab
import com.example.ui.screens.tabs.DatasetIntelTab
import com.example.ui.screens.tabs.MapAtlasTab
import com.example.ui.screens.tabs.MlInsightsTab
import com.example.ui.screens.tabs.Orbit3DTab
import com.example.ui.screens.tabs.StoryModeTab
import com.example.ui.screens.tabs.TimeStudioTab
import com.example.ui.theme.AppColors
import com.example.viewmodel.PyClimaUiState
import com.example.viewmodel.PyClimaViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class DashboardTab(
    val slug: String,
    val label: String,
    val shortLabel: String,
    val icon: ImageVector
)

private fun tabsFor(mode: ViewMode): List<DashboardTab> = listOf(
    DashboardTab("map-atlas", "Map Atlas", "Map", Icons.Outlined.Public),
    DashboardTab("time-studio", "Time Studio", "Time", Icons.AutoMirrored.Outlined.ShowChart),
    DashboardTab(
        "ml-insights",
        if (mode == ViewMode.STUDENT) "ML Insights (Guided)" else "ML Insights (Advanced)",
        "ML",
        Icons.Outlined.Psychology
    ),
    DashboardTab(
        "compare-lab",
        if (mode == ViewMode.STUDENT) "Compare Lab" else "Compare Lab (Research)",
        "Compare",
        Icons.Outlined.CompareArrows
    ),
    DashboardTab("story-mode", "Story Mode", "Story", Icons.AutoMirrored.Outlined.MenuBook),
    DashboardTab("orbit-3d", "3D Orbit", "3D", Icons.Outlined.TravelExplore),
    DashboardTab("dataset-intel", "Dataset Intel", "Intel", Icons.Outlined.Dataset)
)

@Composable
fun DashboardScreen(
    viewModel: PyClimaViewModel,
    onPickFiles: () -> Unit,
    onSwitchView: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tabs = remember(state.viewMode) { tabsFor(state.viewMode) }
    val currentTab = tabs.firstOrNull { it.slug == state.activeTabSlug } ?: tabs.first()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 1000.dp

        val mainContent: @Composable (Boolean) -> Unit = { showMenuButton ->
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!wide) {
                        NavigationBar(
                            containerColor = AppColors.GlassStrong,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            tabs.forEach { tab ->
                                val selected = tab.slug == currentTab.slug
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.setActiveTab(tab.slug) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.shortLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AppColors.Electric,
                                        selectedTextColor = AppColors.TextPrimary,
                                        indicatorColor = AppColors.Line,
                                        unselectedIconColor = AppColors.TextMuted,
                                        unselectedTextColor = AppColors.TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.slug}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (wide) {
                            Box(
                                modifier = Modifier
                                    .width(316.dp)
                                    .fillMaxHeight()
                                    .padding(16.dp)
                            ) {
                                SidebarPanel(
                                    state = state,
                                    viewModel = viewModel,
                                    onPickFiles = onPickFiles,
                                    onSwitchView = onSwitchView
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (showMenuButton) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_sidebar_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Menu,
                                            contentDescription = "Open navigation drawer",
                                            tint = AppColors.TextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                val active = state.activeDatasetSummary
                                SectionHeading(
                                    title = currentTab.label,
                                    subtitle = if (active == null) {
                                        "Upload a NetCDF file to begin."
                                    } else {
                                        "${active.filename} • ${state.selectedVariable ?: "No variable selected"}"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (wide) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    tabs.forEach { tab ->
                                        FilterChip(
                                            selected = tab.slug == currentTab.slug,
                                            onClick = { viewModel.setActiveTab(tab.slug) },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("chip_tab_${tab.slug}")
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                val active = state.activeDatasetSummary
                                if (active != null) {
                                    DatasetOverviewStrip(summary = active)
                                }

                                if (active == null || state.selectedVariable == null) {
                                    ErrorCard(
                                        message = "No active dataset is available. Open the sidebar to upload NetCDF files first."
                                    )
                                } else {
                                    when (currentTab.slug) {
                                        "map-atlas" -> MapAtlasTab(state = state, viewModel = viewModel)
                                        "time-studio" -> TimeStudioTab(state = state, viewModel = viewModel)
                                        "ml-insights" -> MlInsightsTab(state = state, viewModel = viewModel)
                                        "compare-lab" -> CompareLabTab(state = state, viewModel = viewModel)
                                        "story-mode" -> StoryModeTab(state = state, viewModel = viewModel)
                                        "orbit-3d" -> Orbit3DTab(state = state, viewModel = viewModel)
                                        "dataset-intel" -> DatasetIntelTab(state = state)
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }

                    if (state.isBusy) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.40f)),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingCard(
                                message = "Processing files and refreshing the dashboard...",
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                }
            }
        }

        AppBackground {
            if (wide) {
                mainContent(false)
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = AppColors.Bg1,
                            modifier = Modifier.width(320.dp)
                        ) {
                            Box(modifier = Modifier.padding(12.dp)) {
                                SidebarPanel(
                                    state = state,
                                    viewModel = viewModel,
                                    onPickFiles = {
                                        scope.launch { drawerState.close() }
                                        onPickFiles()
                                    },
                                    onSwitchView = {
                                        scope.launch { drawerState.close() }
                                        onSwitchView()
                                    }
                                )
                            }
                        }
                    }
                ) {
                    mainContent(true)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DatasetOverviewStrip(summary: DatasetSummary) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricCard(title = "Variables", value = "${summary.variables.size}", accent = AppColors.Electric)
        MetricCard(title = "Lat points", value = "${summary.latCount}", accent = AppColors.Cyan)
        MetricCard(title = "Lon points", value = "${summary.lonCount}", accent = AppColors.Lime)
        MetricCard(title = "Time steps", value = "${summary.timeSteps}", accent = AppColors.Amber)
        MetricCard(
            title = "Data size",
            value = String.format(Locale.US, "%.1f MB", summary.sizeMb),
            accent = AppColors.Rose
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SidebarPanel(
    state: PyClimaUiState,
    viewModel: PyClimaViewModel,
    onPickFiles: () -> Unit,
    onSwitchView: () -> Unit
) {
    val context = LocalContext.current
    val active = state.activeDatasetSummary
    val modeColor = if (state.viewMode == ViewMode.STUDENT) AppColors.Electric else AppColors.Lime
    var urlText by remember(state.apiBaseUrl) { mutableStateOf(state.apiBaseUrl) }

    GlassCard(
        accent = modeColor,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("PyClima Explorer+", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Visual Analytics Lab",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextMuted
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BadgePill(label = "${state.viewMode.label} View", color = modeColor)
                BadgePill(
                    label = when (state.apiOnline) {
                        true -> "API Online"
                        false -> "API Offline"
                        null -> "Checking API"
                    },
                    color = AppColors.BadgeCyan
                )
            }

            Button(
                onClick = onPickFiles,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Electric,
                    contentColor = AppColors.Bg0
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_upload_button")
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upload NetCDF", color = AppColors.Bg0)
            }

            OutlinedButton(
                onClick = { viewModel.clearSession() },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sidebar_clear_session_button")
            ) {
                Icon(Icons.Outlined.LayersClear, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear Session")
            }

            TextButton(
                onClick = onSwitchView,
                modifier = Modifier.testTag("sidebar_switch_view_button")
            ) {
                Text("Switch View")
            }

            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = { Text("API Base URL") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.setApiBaseUrl(urlText) }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.GlassStrong,
                    unfocusedContainerColor = AppColors.GlassStrong
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Settings", style = MaterialTheme.typography.titleMedium)

            val minThresh = if (state.viewMode == ViewMode.STUDENT) 1.0f else 0.5f
            val maxThresh = if (state.viewMode == ViewMode.STUDENT) 4.0f else 6.0f
            Text(
                text = String.format(Locale.US, "Anomaly threshold: %.1fσ", state.anomalyThreshold),
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextMuted
            )
            Slider(
                value = state.anomalyThreshold.toFloat().coerceIn(minThresh, maxThresh),
                onValueChange = { viewModel.setAnomalyThreshold(it.toDouble()) },
                valueRange = minThresh..maxThresh
            )

            val scales = state.viewMode.colorscales
            DropdownSelector(
                label = "Heatmap colorscale",
                options = scales,
                selected = if (scales.contains(state.colorscale)) state.colorscale else scales.first(),
                onSelect = { viewModel.setColorscale(it) },
                testTagName = "colorscale_dropdown"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show map grid lines", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = state.showGrid,
                    onCheckedChange = { viewModel.setShowGrid(it) },
                    modifier = Modifier.testTag("show_grid_switch")
                )
            }

            if (active != null && active.timeSteps > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Apply time range to all plots",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.timeFilterEnabled,
                        onCheckedChange = { viewModel.setTimeFilterEnabled(it) },
                        modifier = Modifier.testTag("time_filter_switch")
                    )
                }
                if (state.timeFilterEnabled) {
                    val maxF = max(1, active.timeSteps - 1).toFloat()
                    RangeSlider(
                        value = state.timeStartIdx.toFloat().coerceIn(0f, maxF)..state.timeEndIdx.toFloat().coerceIn(0f, maxF),
                        onValueChange = { range ->
                            viewModel.setTimeWindow(range.start.roundToInt(), range.endInclusive.roundToInt())
                        },
                        valueRange = 0f..maxF
                    )
                    val startLabel = active.timeLabels.getOrNull(state.timeStartIdx) ?: "Step ${state.timeStartIdx}"
                    val endLabel = active.timeLabels.getOrNull(state.timeEndIdx) ?: "Step ${state.timeEndIdx}"
                    Text(
                        "$startLabel -> $endLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextMuted
                    )
                }
            }

            if (state.datasets.isNotEmpty()) {
                DropdownSelector(
                    label = "Active dataset",
                    options = state.datasets.map { it.filename },
                    selected = state.activeDataset ?: state.datasets.first().filename,
                    onSelect = { viewModel.setActiveDataset(it) },
                    testTagName = "active_dataset_dropdown"
                )
                if (state.availableVariables.isNotEmpty()) {
                    DropdownSelector(
                        label = "Climate variable",
                        options = state.availableVariables,
                        selected = state.selectedVariable ?: state.availableVariables.first(),
                        onSelect = { viewModel.setSelectedVariable(it) },
                        testTagName = "climate_variable_dropdown"
                    )
                }
            }

            Text("Sample NetCDF Files", style = MaterialTheme.typography.titleMedium)
            SAMPLE_NETCDF_FILES.forEach { sample ->
                Text(
                    text = sample.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = AppColors.BadgeBlue,
                        textDecoration = TextDecoration.Underline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sample.url)))
                        }
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Team Algorythms · Vivek Patnaik · Ritesh Kumar Gouda · Anurag Panigrahi",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextMuted
            )
        }
    }
}
