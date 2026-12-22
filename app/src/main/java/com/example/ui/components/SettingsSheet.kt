package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.camera.filters.AspectRatioOption
import com.example.camera.filters.GridMode
import com.example.camera.filters.SlowMoSpeed
import com.example.camera.filters.TimeLapseSpeed
import com.example.camera.filters.TimerOption
import com.example.camera.filters.VideoQualityOption
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GraphitePanel
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSilver
import com.example.viewmodel.CameraUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraSettingsSheet(
    state: CameraUiState,
    onDismiss: () -> Unit,
    onVideoQuality: (VideoQualityOption) -> Unit,
    onSlowMoSpeed: (SlowMoSpeed) -> Unit,
    onTimeLapseSpeed: (TimeLapseSpeed) -> Unit,
    onCycleGrid: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onMirrorFront: (Boolean) -> Unit,
    onShutterSound: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Camera Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )

            HorizontalDivider(color = HairlineBorder)

            // Video Resolution
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Video Resolution (device-supported)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ChampagneGold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoQualityOption.entries.forEach { q ->
                        val supported = state.supportedVideoQualities.contains(q)
                        FilterChip(
                            selected = state.videoQuality == q,
                            onClick = { if (supported) onVideoQuality(q) },
                            enabled = supported,
                            label = {
                                Text(
                                    text = if (supported) q.shortLabel else "${q.shortLabel} N/A",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = GraphitePanel,
                                labelColor = SoftSilver
                            ),
                            shape = CircleShape
                        )
                    }
                }
            }

            // Slow Motion speed
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Slow Motion Speed", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlowMoSpeed.entries.forEach { sp ->
                        FilterChip(
                            selected = state.slowMoSpeed == sp,
                            onClick = { onSlowMoSpeed(sp) },
                            label = { Text(sp.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = GraphitePanel,
                                labelColor = SoftSilver
                            ),
                            shape = CircleShape
                        )
                    }
                }
            }

            // Time Lapse speed
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Time Lapse Acceleration", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeLapseSpeed.entries.forEach { sp ->
                        FilterChip(
                            selected = state.timeLapseSpeed == sp,
                            onClick = { onTimeLapseSpeed(sp) },
                            label = { Text(sp.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ChampagneGold,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = GraphitePanel,
                                labelColor = SoftSilver
                            ),
                            shape = CircleShape
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            SettingCycleRow("Composition Grid", state.gridMode.label, onCycleGrid)
            SettingCycleRow("Capture Timer", state.timerOption.label, onCycleTimer)
            SettingCycleRow("Preview Frame Ratio", state.aspectRatio.label, onCycleAspectRatio)

            HorizontalDivider(color = HairlineBorder)

            SettingToggleRow(
                title = "Mirror Front Photos",
                subtitle = "Keep selfie orientation natural",
                checked = state.mirrorFrontPhoto,
                onCheckedChange = onMirrorFront
            )
            SettingToggleRow(
                title = "Shutter Sound",
                subtitle = "Audio feedback on photo & video capture",
                checked = state.shutterSoundEnabled,
                onCheckedChange = onShutterSound
            )

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Hardware extensions detected: " +
                    listOfNotNull(
                        if (state.capabilities.supportsHardwareHdr) "HDR" else null,
                        if (state.capabilities.supportsHardwareNight) "Night" else null,
                        if (state.capabilities.supportsHardwareBokeh) "Bokeh" else null
                    ).ifEmpty { listOf("GPU Optical Pipeline") }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver
            )
        }
    }
}

@Composable
private fun SettingCycleRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
        FilterChip(
            selected = true,
            onClick = onClick,
            label = { Text(value, style = MaterialTheme.typography.labelLarge) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GraphitePanel,
                selectedLabelColor = ChampagneGold
            ),
            shape = CircleShape
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = ChampagneGold
            )
        )
    }
}
