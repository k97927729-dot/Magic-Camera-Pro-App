package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.camera.filters.CameraMode
import com.example.camera.filters.FlashOption
import com.example.camera.filters.ProTrayTab
import com.example.ui.theme.AiPrismCyan
import com.example.ui.theme.AiPrismViolet
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassScrim
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RecordCrimson
import com.example.ui.theme.SoftSilver
import com.example.viewmodel.CameraUiState
import java.util.Locale

@Composable
fun CameraTopBar(
    state: CameraUiState,
    onCycleFlash: () -> Unit,
    onCycleQualityOrRatio: () -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flashIcon = when (state.flashOption) {
        FlashOption.OFF -> Icons.Rounded.FlashOff
        FlashOption.AUTO -> Icons.Rounded.FlashAuto
        FlashOption.ON -> Icons.Rounded.FlashOn
        FlashOption.TORCH -> Icons.Rounded.Highlight
    }

    val badgeText = when (state.mode) {
        CameraMode.SLOW_MO -> "SLO ${state.slowMoSpeed.label}"
        CameraMode.TIME_LAPSE -> "TL ${state.timeLapseSpeed.label}"
        CameraMode.VIDEO -> "${state.videoQuality.shortLabel} 30"
        else -> state.aspectRatio.label
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Flash button
        IconButton(
            onClick = onCycleFlash,
            modifier = Modifier
                .clip(CircleShape)
                .background(GlassScrim)
                .border(1.dp, if (state.flashOption != FlashOption.OFF) ChampagneGold else GlassBorder, CircleShape)
                .testTag("flash_toggle_button")
        ) {
            Icon(
                imageVector = flashIcon,
                contentDescription = "Flash mode ${state.flashOption.label}",
                tint = if (state.flashOption != FlashOption.OFF) ChampagneGold else PureWhite,
                modifier = Modifier.size(20.dp)
            )
        }

        // Center pill cluster: AI Magic + Quality/Ratio badge
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val aiBorder = Brush.horizontalGradient(listOf(AiPrismCyan, AiPrismViolet))
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color(0xCC0D0E14))
                    .border(1.2.dp, aiBorder, CircleShape)
                    .clickable(onClick = onAnalyzeWithAi)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("ai_scene_analyze_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Scene Advisor",
                    tint = AiPrismCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AI MAGIC",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(GlassScrim)
                    .border(1.dp, GlassBorder, CircleShape)
                    .clickable(onClick = onCycleQualityOrRatio)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("quality_ratio_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold
                )
            }
        }

        // Settings button
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .clip(CircleShape)
                .background(GlassScrim)
                .border(1.dp, GlassBorder, CircleShape)
                .testTag("camera_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Camera settings",
                tint = PureWhite,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ZoomPillRow(
    minZoom: Float,
    maxZoom: Float,
    currentZoom: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val stops = buildList {
        if (minZoom <= 0.7f) add(minZoom.coerceAtLeast(0.5f))
        add(1f)
        if (maxZoom >= 2f) add(2f)
        if (maxZoom >= 4.5f) add(5f)
    }.distinct()

    if (stops.size <= 1) return

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0x990A0A0E))
            .border(1.dp, GlassBorder, CircleShape)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stops.forEach { stop ->
            val selected = kotlin.math.abs(currentZoom - stop) < 0.25f
            val label = if (stop < 1f) String.format(Locale.US, "%.1fx", stop) else "${stop.toInt()}x"
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (selected) ChampagneGold else Color.Transparent)
                    .clickable { onSelectZoom(stop) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selected) label else label.removeSuffix("x"),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) ObsidianBlack else PureWhite
                )
            }
        }
    }
}

@Composable
fun QuickToolStrip(
    state: CameraUiState,
    onToggleTab: (ProTrayTab) -> Unit,
    onToggleAutoColor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolIconChip(
            icon = Icons.Rounded.FilterVintage,
            label = if (state.selectedFilter.id == "original") "Filters" else state.selectedFilter.name.take(7),
            active = state.activeTrayTab == ProTrayTab.FILTERS || state.selectedFilter.id != "original",
            onClick = { onToggleTab(ProTrayTab.FILTERS) },
            testTag = "tool_filters_button"
        )
        ToolIconChip(
            icon = Icons.Rounded.FaceRetouchingNatural,
            label = "Beauty",
            active = state.activeTrayTab == ProTrayTab.BEAUTY || state.beauty.isActive,
            onClick = { onToggleTab(ProTrayTab.BEAUTY) },
            testTag = "tool_beauty_button"
        )
        ToolIconChip(
            icon = Icons.Rounded.BlurOn,
            label = "Bokeh",
            active = state.activeTrayTab == ProTrayTab.PORTRAIT || state.portrait.enabled || state.mode == CameraMode.PORTRAIT,
            onClick = { onToggleTab(ProTrayTab.PORTRAIT) },
            testTag = "tool_portrait_button"
        )
        ToolIconChip(
            icon = Icons.Rounded.MovieFilter,
            label = "FX",
            active = state.activeTrayTab == ProTrayTab.EFFECTS || state.effects.isActive,
            onClick = { onToggleTab(ProTrayTab.EFFECTS) },
            testTag = "tool_effects_button"
        )
        ToolIconChip(
            icon = Icons.Rounded.Tune,
            label = "Color",
            active = state.activeTrayTab == ProTrayTab.COLOR || state.colorAdjust.isModified,
            onClick = { onToggleTab(ProTrayTab.COLOR) },
            testTag = "tool_color_button"
        )
        ToolIconChip(
            icon = Icons.Rounded.AutoFixHigh,
            label = "Auto",
            active = state.autoColorEnabled,
            activeColor = AiPrismCyan,
            onClick = onToggleAutoColor,
            testTag = "tool_auto_color_button"
        )
    }
}

@Composable
private fun ToolIconChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = ChampagneGold,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else PureWhite.copy(alpha = 0.85f),
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else SoftSilver,
            maxLines = 1
        )
    }
}

@Composable
fun ModeCarousel(
    selectedMode: CameraMode,
    onModeSelected: (CameraMode) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CameraMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val color by animateColorAsState(
                targetValue = if (selected) ChampagneGold else MutedSilver,
                label = "mode_color"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (selected) ChampagneGold.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable(enabled = enabled) { onModeSelected(mode) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("mode_${mode.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BottomShutterDock(
    isVideoMode: Boolean,
    isRecording: Boolean,
    isCapturing: Boolean,
    latestThumbUri: Uri?,
    hasFrontCamera: Boolean,
    flipRotationDeg: Float,
    onOpenGallery: () -> Unit,
    onShutterClick: () -> Unit,
    onSwitchCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shutterScale by animateFloatAsState(
        targetValue = if (isCapturing) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "shutter_scale"
    )
    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 28.dp else 58.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 360f),
        label = "shutter_inner_size"
    )
    val innerCorner by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 30.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 360f),
        label = "shutter_inner_corner"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gallery thumbnail button
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1A1A22))
                .border(1.2.dp, GlassBorder, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenGallery)
                .testTag("open_gallery_button"),
            contentAlignment = Alignment.Center
        ) {
            if (latestThumbUri != null) {
                AsyncImage(
                    model = latestThumbUri,
                    contentDescription = "Open Gallery",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Collections,
                    contentDescription = "Open Gallery",
                    tint = SoftSilver,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Tactile centerpiece Shutter / Record button
        Box(
            modifier = Modifier
                .size(78.dp)
                .scale(shutterScale)
                .clip(CircleShape)
                .border(
                    width = 3.5.dp,
                    color = if (isVideoMode || isRecording) RecordCrimson else ChampagneGold,
                    shape = CircleShape
                )
                .clickable(enabled = !isCapturing, onClick = onShutterClick)
                .testTag("shutter_button"),
            contentAlignment = Alignment.Center
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(34.dp),
                    color = ChampagneGold,
                    strokeWidth = 3.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(innerSize)
                        .clip(RoundedCornerShape(innerCorner))
                        .background(
                            color = when {
                                isRecording -> RecordCrimson
                                isVideoMode -> RecordCrimson
                                else -> PureWhite
                            }
                        )
                )
            }
        }

        // Switch Camera button
        IconButton(
            onClick = onSwitchCamera,
            enabled = hasFrontCamera && !isRecording,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(GlassScrim)
                .border(1.dp, GlassBorder, CircleShape)
                .testTag("switch_camera_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Cameraswitch,
                contentDescription = "Switch front and rear camera",
                tint = if (hasFrontCamera && !isRecording) PureWhite else MutedSilver,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(flipRotationDeg)
            )
        }
    }
}
