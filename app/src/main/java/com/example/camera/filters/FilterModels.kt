package com.example.camera.filters

import androidx.compose.runtime.Immutable

enum class CameraMode(val label: String, val isVideo: Boolean = false) {
    SLOW_MO("SLO-MO", isVideo = true),
    TIME_LAPSE("LAPSE", isVideo = true),
    VIDEO("VIDEO", isVideo = true),
    PHOTO("PHOTO", isVideo = false),
    PORTRAIT("PORTRAIT", isVideo = false),
    NIGHT("NIGHT", isVideo = false),
    HDR("HDR", isVideo = false)
}

enum class FilterCategory(val label: String) {
    ALL("All"),
    FAVORITES("Fav"),
    CINEMATIC("Cinema"),
    PORTRAIT("Portrait"),
    BEAUTY("Beauty"),
    FILM("Film"),
    NIGHT_HDR("Night"),
    BW("B&W"),
    VINTAGE("Vintage"),
    NATURE("Nature"),
    NEON("Neon"),
    ARTISTIC("Art")
}

enum class VideoQualityOption(val label: String, val shortLabel: String, val width: Int, val height: Int) {
    HD_720("HD 720p", "HD", 1280, 720),
    FHD_1080("FHD 1080p", "FHD", 1920, 1080),
    UHD_4K("4K UHD", "4K", 3840, 2160)
}

enum class TimeLapseSpeed(val label: String, val multiplier: Int) {
    X2("2x", 2),
    X5("5x", 5),
    X10("10x", 10),
    X30("30x", 30)
}

enum class SlowMoSpeed(val label: String, val divisor: Int) {
    HALF("0.5x", 2),
    QUARTER("0.25x", 4)
}

enum class FlashOption(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
    TORCH("Torch")
}

enum class GridMode(val label: String) {
    OFF("Off"),
    THIRDS("3x3"),
    GOLDEN("Golden"),
    CROSS("Cross")
}

enum class TimerOption(val label: String, val seconds: Int) {
    OFF("Off", 0),
    S3("3s", 3),
    S10("10s", 10)
}

enum class AspectRatioOption(val label: String, val ratio: Float) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f)
}

enum class ProTrayTab(val label: String) {
    FILTERS("Filters"),
    BEAUTY("Beauty"),
    PORTRAIT("Portrait"),
    EFFECTS("Effects"),
    COLOR("Color")
}

@Immutable
data class CameraFilterSpec(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val swatchTopHex: Long,
    val swatchBottomHex: Long,
    val exposure: Float = 0f,           // -1.0 .. 1.0
    val contrast: Float = 1f,           // 0.5 .. 1.8
    val saturation: Float = 1f,         // 0.0 .. 2.0
    val vibrance: Float = 0f,           // -0.5 .. 0.8
    val temperature: Float = 0f,        // -1.0 (cool) .. 1.0 (warm)
    val tint: Float = 0f,               // -1.0 (green) .. 1.0 (magenta)
    val shadows: Float = 0f,            // -0.6 .. 0.8
    val highlights: Float = 0f,         // -0.6 .. 0.6
    val fade: Float = 0f,               // 0.0 .. 0.45
    val vignette: Float = 0f,           // 0.0 .. 0.85
    val grain: Float = 0f,              // 0.0 .. 0.35
    val sharpen: Float = 0f,            // 0.0 .. 0.8
    val bloom: Float = 0f,              // 0.0 .. 0.6
    val sepia: Float = 0f,              // 0.0 .. 1.0
    val chromaticAberration: Float = 0f,// 0.0 .. 0.015
    val grayscaleMix: FloatArray? = null,
    val splitShadow: FloatArray = floatArrayOf(0f, 0f, 0f),
    val splitHighlight: FloatArray = floatArrayOf(0f, 0f, 0f),
    val rgbMatrix: FloatArray = IDENTITY_MATRIX,
    val invert: Float = 0f,
    val letterbox: Float = 0f,
    val scanlines: Float = 0f,
    val beautyBoost: Float = 0f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CameraFilterSpec) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()

    companion object {
        val IDENTITY_MATRIX = floatArrayOf(
            1f, 0f, 0f,
            0f, 1f, 0f,
            0f, 0f, 1f
        )
    }
}

@Immutable
data class BeautyParams(
    val smoothness: Float = 0f,   // 0..1 skin smoothing
    val brighten: Float = 0f,     // 0..1 radiant lift
    val rosyWarmth: Float = 0f,   // 0..1 blush warmth
    val clarity: Float = 0f       // 0..1 eye/detail sharpen
) {
    val isActive: Boolean get() = smoothness > 0.01f || brighten > 0.01f || rosyWarmth > 0.01f || clarity > 0.01f
}

@Immutable
data class PortraitParams(
    val enabled: Boolean = false,
    val apertureFStop: Float = 2.0f, // 1.4 .. 16.0 (lower = stronger bokeh)
    val focusX: Float = 0.5f,        // 0..1 normalized
    val focusY: Float = 0.42f,       // 0..1 normalized
    val focusRadius: Float = 0.28f,  // clear zone radius
    val rimLight: Float = 0.15f      // 0..0.6 subtle studio glow
) {
    val bokehStrength: Float
        get() = if (!enabled) 0f else ((16f - apertureFStop) / (16f - 1.4f)).coerceIn(0f, 1f)
}

@Immutable
data class ColorAdjustParams(
    val exposure: Float = 0f,       // -1..1
    val contrast: Float = 0f,       // -0.5..0.6
    val saturation: Float = 0f,     // -1..1
    val temperature: Float = 0f,    // -1..1
    val tint: Float = 0f,           // -1..1
    val shadows: Float = 0f,        // -0.5..0.6
    val highlights: Float = 0f,     // -0.5..0.5
    val vibrance: Float = 0f,       // -0.5..0.8
    val fade: Float = 0f            // 0..0.4
) {
    val isModified: Boolean
        get() = exposure != 0f || contrast != 0f || saturation != 0f ||
            temperature != 0f || tint != 0f || shadows != 0f ||
            highlights != 0f || vibrance != 0f || fade != 0f
}

@Immutable
data class VideoEffectParams(
    val bloom: Float = 0f,
    val grain: Float = 0f,
    val vignette: Float = 0f,
    val chromaticAberration: Float = 0f,
    val scanlines: Float = 0f,
    val letterbox: Boolean = false,
    val mirrorEffect: Boolean = false
) {
    val isActive: Boolean
        get() = bloom > 0.01f || grain > 0.01f || vignette > 0.01f ||
            chromaticAberration > 0.001f || scanlines > 0.01f || letterbox || mirrorEffect
}

@Immutable
data class AutoColorMetrics(
    val enabled: Boolean = false,
    val gainR: Float = 1f,
    val gainG: Float = 1f,
    val gainB: Float = 1f,
    val exposureOffset: Float = 0f,
    val shadowLift: Float = 0f,
    val contrastBoost: Float = 0f,
    val avgLuma: Float = 0.5f
)

@Immutable
data class RenderConfig(
    val filter: CameraFilterSpec = FilterCatalog.ORIGINAL,
    val filterIntensity: Float = 1f,
    val beauty: BeautyParams = BeautyParams(),
    val portrait: PortraitParams = PortraitParams(),
    val colorAdjust: ColorAdjustParams = ColorAdjustParams(),
    val effects: VideoEffectParams = VideoEffectParams(),
    val autoColor: AutoColorMetrics = AutoColorMetrics(),
    val hdrModeBoost: Float = 0f,   // 0..1 active during HDR mode
    val nightModeBoost: Float = 0f, // 0..1 active during Night mode
    val timeSec: Float = 0f
)
