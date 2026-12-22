package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.camera.filters.BeautyParams
import com.example.camera.filters.CameraFilterSpec
import com.example.camera.filters.ColorAdjustParams
import com.example.camera.filters.FilterCatalog
import com.example.camera.filters.FilterCategory
import com.example.camera.filters.PortraitParams
import com.example.camera.filters.ProTrayTab
import com.example.camera.filters.VideoEffectParams
import com.example.ui.theme.AiPrismCyan
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GraphitePanel
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RecordCrimson
import com.example.ui.theme.SoftSilver
import com.example.viewmodel.CameraUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProControlTray(
    state: CameraUiState,
    onCategorySelected: (FilterCategory) -> Unit,
    onFilterSelected: (CameraFilterSpec) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onIntensityChanged: (Float) -> Unit,
    onBeautyChanged: (BeautyParams) -> Unit,
    onBeautyPreset: (Float) -> Unit,
    onPortraitChanged: (PortraitParams) -> Unit,
    onEffectsChanged: (VideoEffectParams) -> Unit,
    onResetEffects: () -> Unit,
    onColorChanged: (ColorAdjustParams) -> Unit,
    onResetColor: () -> Unit,
    onToggleAutoColor: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = state.activeTrayTab
    AnimatedVisibility(
        visible = activeTab != null,
        enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
        modifier = modifier
    ) {
        if (activeTab != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xEB0B0B10))
                    .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                    .padding(top = 8.dp, bottom = 10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (activeTab) {
                            ProTrayTab.FILTERS -> "REAL-TIME FILTERS (${FilterCatalog.TOTAL_COUNT})"
                            ProTrayTab.BEAUTY -> "LIVE BEAUTY STUDIO"
                            ProTrayTab.PORTRAIT -> "PORTRAIT OPTICS"
                            ProTrayTab.EFFECTS -> "CINEMATIC VIDEO FX"
                            ProTrayTab.COLOR -> "AUTO & MANUAL COLOR"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                    if (activeTab == ProTrayTab.COLOR && state.colorAdjust.isModified) {
                        TextButton(onClick = onResetColor) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (activeTab == ProTrayTab.EFFECTS && state.effects.isActive) {
                        TextButton(onClick = onResetEffects) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_pro_tray_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close controls",
                            tint = SoftSilver,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                when (activeTab) {
                    ProTrayTab.FILTERS -> FiltersTrayContent(
                        selectedCategory = state.selectedCategory,
                        selectedFilter = state.selectedFilter,
                        favorites = state.favoriteFilterIds,
                        intensity = state.filterIntensity,
                        onCategorySelected = onCategorySelected,
                        onFilterSelected = onFilterSelected,
                        onToggleFavorite = onToggleFavorite,
                        onIntensityChanged = onIntensityChanged
                    )
                    ProTrayTab.BEAUTY -> BeautyTrayContent(
                        beauty = state.beauty,
                        onPreset = onBeautyPreset,
                        onChanged = onBeautyChanged
                    )
                    ProTrayTab.PORTRAIT -> PortraitTrayContent(
                        portrait = state.portrait,
                        onChanged = onPortraitChanged
                    )
                    ProTrayTab.EFFECTS -> EffectsTrayContent(
                        effects = state.effects,
                        onChanged = onEffectsChanged
                    )
                    ProTrayTab.COLOR -> ColorTrayContent(
                        adjust = state.colorAdjust,
                        autoEnabled = state.autoColorEnabled,
                        avgLuma = state.autoColorMetrics.avgLuma,
                        onToggleAuto = onToggleAutoColor,
                        onChanged = onColorChanged
                    )
                }
            }
        }
    }
}

@Composable
private fun FiltersTrayContent(
    selectedCategory: FilterCategory,
    selectedFilter: CameraFilterSpec,
    favorites: Set<String>,
    intensity: Float,
    onCategorySelected: (FilterCategory) -> Unit,
    onFilterSelected: (CameraFilterSpec) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onIntensityChanged: (Float) -> Unit
) {
    val filteredList = remember(selectedCategory, favorites) {
        FilterCatalog.filterByCategory(selectedCategory, favorites)
    }

    // Category pill strip
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterCategory.entries.forEach { cat ->
            val isSelected = cat == selectedCategory
            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelected(cat) },
                label = {
                    Text(
                        text = if (cat == FilterCategory.FAVORITES) "Fav (${favorites.size})" else cat.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ChampagneGold,
                    selectedLabelColor = ObsidianBlack,
                    containerColor = GraphitePanel,
                    labelColor = SoftSilver
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = HairlineBorder,
                    selectedBorderColor = ChampagneGold
                ),
                shape = CircleShape
            )
        }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Live filter swatch carousel
    if (filteredList.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tap the heart on any filter to save favorites",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }
    } else {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(filteredList, key = { it.id }) { filter ->
                val isSelected = filter.id == selectedFilter.id
                val isFav = favorites.contains(filter.id)
                FilterSwatchItem(
                    filter = filter,
                    isSelected = isSelected,
                    isFavorite = isFav,
                    onClick = { onFilterSelected(filter) },
                    onToggleFav = { onToggleFavorite(filter.id) }
                )
            }
        }
    }

    // Intensity slider when a non-original filter is selected
    if (selectedFilter.id != FilterCatalog.ORIGINAL.id) {
        Spacer(modifier = Modifier.height(6.dp))
        CompactProSlider(
            label = "Intensity · ${selectedFilter.name}",
            valueText = "${(intensity * 100).roundToInt()}%",
            value = intensity,
            valueRange = 0f..1f,
            onValueChange = onIntensityChanged,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}

@Composable
private fun FilterSwatchItem(
    filter: CameraFilterSpec,
    isSelected: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("filter_item_${filter.id}")
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(filter.swatchTopHex), Color(filter.swatchBottomHex))
                    )
                )
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) ChampagneGold else GlassBorder,
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            if (isSelected && filter.id != FilterCatalog.ORIGINAL.id) {
                IconButton(
                    onClick = onToggleFav,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Favorite filter",
                        tint = if (isFavorite) RecordCrimson else PureWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = filter.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) ChampagneGold else SoftSilver,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BeautyTrayContent(
    beauty: BeautyParams,
    onPreset: (Float) -> Unit,
    onChanged: (BeautyParams) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Off" to 0f, "Soft" to 0.3f, "Natural" to 0.55f, "Glam" to 0.8f, "Max" to 1f).forEach { (label, lvl) ->
                FilterChip(
                    selected = kotlin.math.abs(beauty.smoothness - lvl * 0.78f) < 0.08f,
                    onClick = { onPreset(lvl) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ChampagneGold,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = GraphitePanel,
                        labelColor = SoftSilver
                    ),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        CompactProSlider("Skin Smooth", "${(beauty.smoothness * 100).roundToInt()}", beauty.smoothness, 0f..1f) {
            onChanged(beauty.copy(smoothness = it))
        }
        CompactProSlider("Brighten", "${(beauty.brighten * 100).roundToInt()}", beauty.brighten, 0f..1f) {
            onChanged(beauty.copy(brighten = it))
        }
        CompactProSlider("Rosy Warmth", "${(beauty.rosyWarmth * 100).roundToInt()}", beauty.rosyWarmth, 0f..1f) {
            onChanged(beauty.copy(rosyWarmth = it))
        }
        CompactProSlider("Eye Clarity", "${(beauty.clarity * 100).roundToInt()}", beauty.clarity, 0f..1f) {
            onChanged(beauty.copy(clarity = it))
        }
    }
}

@Composable
private fun PortraitTrayContent(
    portrait: PortraitParams,
    onChanged: (PortraitParams) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Depth Bokeh Effect",
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite
            )
            Switch(
                checked = portrait.enabled,
                onCheckedChange = { onChanged(portrait.copy(enabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = ChampagneGold
                )
            )
        }
        CompactProSlider(
            label = "Aperture Blur",
            valueText = "f/${String.format(Locale.US, "%.1f", portrait.apertureFStop)}",
            value = 17.4f - portrait.apertureFStop,
            valueRange = 1.4f..16.0f,
            onValueChange = { onChanged(portrait.copy(enabled = true, apertureFStop = (17.4f - it).coerceIn(1.4f, 16f))) }
        )
        CompactProSlider(
            label = "Focus Zone",
            valueText = "${(portrait.focusRadius * 100).roundToInt()}%",
            value = portrait.focusRadius,
            valueRange = 0.14f..0.48f,
            onValueChange = { onChanged(portrait.copy(focusRadius = it)) }
        )
        CompactProSlider(
            label = "Studio Rim Light",
            valueText = "${(portrait.rimLight * 100).roundToInt()}%",
            value = portrait.rimLight,
            valueRange = 0f..0.6f,
            onValueChange = { onChanged(portrait.copy(rimLight = it)) }
        )
        Text(
            text = "Tip: Tap anywhere on the live preview to move the portrait focus zone.",
            style = MaterialTheme.typography.labelSmall,
            color = MutedSilver
        )
    }
}

@Composable
private fun EffectsTrayContent(
    effects: VideoEffectParams,
    onChanged: (VideoEffectParams) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = effects.letterbox,
                onClick = { onChanged(effects.copy(letterbox = !effects.letterbox)) },
                label = { Text("2.39:1 Cinema Bars", style = MaterialTheme.typography.labelLarge) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ChampagneGold,
                    selectedLabelColor = ObsidianBlack,
                    containerColor = GraphitePanel,
                    labelColor = SoftSilver
                ),
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = effects.mirrorEffect,
                onClick = { onChanged(effects.copy(mirrorEffect = !effects.mirrorEffect)) },
                label = { Text("Mirror FX", style = MaterialTheme.typography.labelLarge) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ChampagneGold,
                    selectedLabelColor = ObsidianBlack,
                    containerColor = GraphitePanel,
                    labelColor = SoftSilver
                ),
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
        }
        CompactProSlider("Glow Bloom", "${(effects.bloom * 100).roundToInt()}", effects.bloom, 0f..0.6f) {
            onChanged(effects.copy(bloom = it))
        }
        CompactProSlider("Film Grain", "${(effects.grain * 100).roundToInt()}", effects.grain, 0f..0.35f) {
            onChanged(effects.copy(grain = it))
        }
        CompactProSlider("Lens Vignette", "${(effects.vignette * 100).roundToInt()}", effects.vignette, 0f..0.8f) {
            onChanged(effects.copy(vignette = it))
        }
        CompactProSlider("RGB Split Prism", "${(effects.chromaticAberration * 1000).roundToInt()}", effects.chromaticAberration, 0f..0.015f) {
            onChanged(effects.copy(chromaticAberration = it))
        }
        CompactProSlider("VHS Scanlines", "${(effects.scanlines * 100).roundToInt()}", effects.scanlines, 0f..0.8f) {
            onChanged(effects.copy(scanlines = it))
        }
    }
}

@Composable
private fun ColorTrayContent(
    adjust: ColorAdjustParams,
    autoEnabled: Boolean,
    avgLuma: Float,
    onToggleAuto: () -> Unit,
    onChanged: (ColorAdjustParams) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 230.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (autoEnabled) ElevatedSlate else GraphitePanel)
                .border(1.dp, if (autoEnabled) AiPrismCyan else HairlineBorder, RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleAuto)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                tint = if (autoEnabled) AiPrismCyan else SoftSilver,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Real-Time Auto Color Correction",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite
                )
                Text(
                    text = "Live luma ${(avgLuma * 100).roundToInt()}% · Auto white-balance & exposure",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (autoEnabled) AiPrismCyan else MutedSilver
                )
            }
            Text(
                text = if (autoEnabled) "ON" else "OFF",
                style = MaterialTheme.typography.labelLarge,
                color = if (autoEnabled) AiPrismCyan else MutedSilver
            )
        }

        Spacer(Modifier.height(4.dp))
        CompactProSlider("Exposure", signedPct(adjust.exposure), adjust.exposure, -0.8f..0.8f) {
            onChanged(adjust.copy(exposure = it))
        }
        CompactProSlider("Contrast", signedPct(adjust.contrast * 2f), adjust.contrast, -0.45f..0.55f) {
            onChanged(adjust.copy(contrast = it))
        }
        CompactProSlider("Saturation", signedPct(adjust.saturation), adjust.saturation, -1f..1f) {
            onChanged(adjust.copy(saturation = it))
        }
        CompactProSlider("Vibrance", signedPct(adjust.vibrance), adjust.vibrance, -0.5f..0.8f) {
            onChanged(adjust.copy(vibrance = it))
        }
        CompactProSlider("Temperature", signedPct(adjust.temperature), adjust.temperature, -0.8f..0.8f) {
            onChanged(adjust.copy(temperature = it))
        }
        CompactProSlider("Tint", signedPct(adjust.tint), adjust.tint, -0.8f..0.8f) {
            onChanged(adjust.copy(tint = it))
        }
        CompactProSlider("Shadows", signedPct(adjust.shadows), adjust.shadows, -0.5f..0.6f) {
            onChanged(adjust.copy(shadows = it))
        }
        CompactProSlider("Highlights", signedPct(adjust.highlights), adjust.highlights, -0.5f..0.5f) {
            onChanged(adjust.copy(highlights = it))
        }
        CompactProSlider("Matte Fade", "${(adjust.fade * 100).roundToInt()}", adjust.fade, 0f..0.4f) {
            onChanged(adjust.copy(fade = it))
        }
    }
}

private fun signedPct(v: Float): String {
    val pct = (v * 100f).roundToInt()
    return if (pct > 0) "+$pct" else "$pct"
}

@Composable
private fun CompactProSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = HairlineBorder
            ),
            modifier = Modifier.height(32.dp)
        )
    }
}
