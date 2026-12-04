package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ViewMode
import com.example.ui.components.AppBackground
import com.example.ui.components.BadgePill
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroPanel
import com.example.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewGateScreen(
    selectedMode: ViewMode,
    onSelectMode: (ViewMode) -> Unit,
    onProceed: () -> Unit
) {
    AppBackground {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val wide = maxWidth >= 760.dp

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
                        .widthIn(max = 1080.dp)
                ) {
                    HeroPanel(
                        kicker = "Launch Console",
                        title = "Choose Your Lens: ",
                        highlight = "Student or Researcher",
                        description = "Choose your experience before entering the platform. Both modes keep the full analysis stack available, but the defaults and guidance match the audience.",
                        badges = listOf(
                            "Data Native" to AppColors.BadgeBlue,
                            "2D + 3D + Globe" to AppColors.BadgeCyan,
                            "Insight + ML" to AppColors.BadgeGreen,
                            "Instant Toggle" to AppColors.BadgeAmber
                        ),
                        railItems = listOf(
                            "Data Native" to "NetCDF + Xarray",
                            "Visual Stack" to "2D + 3D + Globe",
                            "Core Engine" to "Insight + ML",
                            "Mode Switch" to "Instant Toggle"
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ModeOptionCard(
                                title = "Student View",
                                description = "Learn climate data exploration with guided context while keeping all tools available.",
                                accent = AppColors.Electric,
                                selected = selectedMode == ViewMode.STUDENT,
                                onClick = { onSelectMode(ViewMode.STUDENT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("student_mode_card")
                            )
                            ModeOptionCard(
                                title = "Researcher View",
                                description = "Jump straight into full analysis workflows with research-focused messaging and wider control ranges.",
                                accent = AppColors.Lime,
                                selected = selectedMode == ViewMode.RESEARCHER,
                                onClick = { onSelectMode(ViewMode.RESEARCHER) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("researcher_mode_card")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ModeOptionCard(
                                title = "Student View",
                                description = "Learn climate data exploration with guided context while keeping all tools available.",
                                accent = AppColors.Electric,
                                selected = selectedMode == ViewMode.STUDENT,
                                onClick = { onSelectMode(ViewMode.STUDENT) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_mode_card")
                            )
                            ModeOptionCard(
                                title = "Researcher View",
                                description = "Jump straight into full analysis workflows with research-focused messaging and wider control ranges.",
                                accent = AppColors.Lime,
                                selected = selectedMode == ViewMode.RESEARCHER,
                                onClick = { onSelectMode(ViewMode.RESEARCHER) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("researcher_mode_card")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    GlassCard(
                        accent = if (selectedMode == ViewMode.STUDENT) AppColors.Electric else AppColors.Lime
                    ) {
                        Text(
                            text = "Select a view to continue",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedMode == ViewMode.STUDENT,
                                onClick = { onSelectMode(ViewMode.STUDENT) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.School,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text("Student") },
                                modifier = Modifier.testTag("student_segment_button")
                            )
                            SegmentedButton(
                                selected = selectedMode == ViewMode.RESEARCHER,
                                onClick = { onSelectMode(ViewMode.RESEARCHER) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Science,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text("Researcher") },
                                modifier = Modifier.testTag("researcher_segment_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = onProceed,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Electric,
                                contentColor = AppColors.Bg0
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("proceed_dashboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RocketLaunch,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Proceed to Dashboard",
                                style = MaterialTheme.typography.labelLarge,
                                color = AppColors.Bg0
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    description: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        accent = accent,
        onClick = onClick
    ) {
        BadgePill(
            label = if (selected) "Selected" else "Available",
            color = accent
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = AppColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = AppColors.TextMuted
        )
    }
}
