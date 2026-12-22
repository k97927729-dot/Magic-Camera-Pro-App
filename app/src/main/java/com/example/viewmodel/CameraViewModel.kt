package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaActionSound
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAdvisorUiState
import com.example.ai.AiCameraAnalyzer
import com.example.ai.AiSceneRecommendation
import com.example.camera.CameraCapabilities
import com.example.camera.filters.AspectRatioOption
import com.example.camera.filters.AutoColorMetrics
import com.example.camera.filters.BeautyParams
import com.example.camera.filters.CameraFilterSpec
import com.example.camera.filters.CameraMode
import com.example.camera.filters.ColorAdjustParams
import com.example.camera.filters.FilterCatalog
import com.example.camera.filters.FilterCategory
import com.example.camera.filters.FlashOption
import com.example.camera.filters.GridMode
import com.example.camera.filters.PortraitParams
import com.example.camera.filters.ProTrayTab
import com.example.camera.filters.RenderConfig
import com.example.camera.filters.SlowMoSpeed
import com.example.camera.filters.TimeLapseSpeed
import com.example.camera.filters.TimerOption
import com.example.camera.filters.VideoEffectParams
import com.example.camera.filters.VideoQualityOption
import com.example.camera.gl.FilteredVideoRecorder
import com.example.camera.gl.OffscreenFilterProcessor
import com.example.data.CameraPreferencesRepository
import com.example.data.GalleryItem
import com.example.data.MediaStoreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CameraUiState(
    val mode: CameraMode = CameraMode.PHOTO,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val flashOption: FlashOption = FlashOption.OFF,
    val gridMode: GridMode = GridMode.THIRDS,
    val timerOption: TimerOption = TimerOption.OFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD_1080,
    val supportedVideoQualities: List<VideoQualityOption> = listOf(VideoQualityOption.HD_720, VideoQualityOption.FHD_1080),
    val slowMoSpeed: SlowMoSpeed = SlowMoSpeed.HALF,
    val timeLapseSpeed: TimeLapseSpeed = TimeLapseSpeed.X5,
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val currentZoom: Float = 1f,
    val currentEvIndex: Int = 0,

    // Real-time GPU rendering pipeline
    val selectedCategory: FilterCategory = FilterCategory.ALL,
    val selectedFilter: CameraFilterSpec = FilterCatalog.ORIGINAL,
    val filterIntensity: Float = 1f,
    val favoriteFilterIds: Set<String> = emptySet(),
    val beauty: BeautyParams = BeautyParams(),
    val portrait: PortraitParams = PortraitParams(),
    val colorAdjust: ColorAdjustParams = ColorAdjustParams(),
    val effects: VideoEffectParams = VideoEffectParams(),
    val autoColorEnabled: Boolean = false,
    val autoColorMetrics: AutoColorMetrics = AutoColorMetrics(),

    // UI panels & feedback
    val activeTrayTab: ProTrayTab? = null,
    val showSettingsSheet: Boolean = false,
    val showGalleryScreen: Boolean = false,
    val selectedGalleryItem: GalleryItem? = null,
    val mirrorFrontPhoto: Boolean = true,
    val shutterSoundEnabled: Boolean = true,

    // Capture & recording state
    val isCapturing: Boolean = false,
    val isRecording: Boolean = false,
    val recordingElapsedSec: Long = 0L,
    val countdownSec: Int = 0,
    val shutterFlashPulse: Long = 0L,
    val statusBanner: String? = null,

    // Gallery data
    val galleryItems: List<GalleryItem> = emptyList(),
    val latestThumbUri: Uri? = null,

    // AI advisor
    val aiState: AiAdvisorUiState = AiAdvisorUiState.Idle,
    val activeAiSceneLabel: String? = null
) {
    fun toRenderConfig(): RenderConfig = RenderConfig(
        filter = selectedFilter,
        filterIntensity = filterIntensity,
        beauty = beauty,
        portrait = if (mode == CameraMode.PORTRAIT) portrait.copy(enabled = true) else portrait,
        colorAdjust = colorAdjust,
        effects = effects,
        autoColor = autoColorMetrics.copy(enabled = autoColorEnabled),
        hdrModeBoost = if (mode == CameraMode.HDR) 0.9f else 0f,
        nightModeBoost = if (mode == CameraMode.NIGHT) 0.9f else 0f
    )
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = CameraPreferencesRepository(application)
    private val mediaRepo = MediaStoreRepository(application)
    private val aiAnalyzer = AiCameraAnalyzer()
    private val actionSound = runCatching { MediaActionSound() }.getOrNull()

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var bannerJob: Job? = null
    private var countdownJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val supported = VideoQualityOption.entries.filter { FilteredVideoRecorder.isQualitySupported(it) }
                .ifEmpty { listOf(VideoQualityOption.HD_720, VideoQualityOption.FHD_1080) }
            val saved = prefsRepo.prefsFlow.first()
            val preferred = if (supported.contains(saved.preferredVideoQuality)) {
                saved.preferredVideoQuality
            } else {
                supported.last()
            }
            _uiState.update {
                it.copy(
                    supportedVideoQualities = supported,
                    videoQuality = preferred,
                    gridMode = saved.gridMode,
                    favoriteFilterIds = saved.favoriteFilterIds,
                    selectedFilter = FilterCatalog.findById(saved.lastFilterId),
                    mirrorFrontPhoto = saved.mirrorFrontPhoto,
                    shutterSoundEnabled = saved.shutterSound,
                    autoColorEnabled = saved.autoColorOnLaunch
                )
            }
            refreshGallery()
        }

        viewModelScope.launch {
            prefsRepo.prefsFlow.collect { saved ->
                _uiState.update {
                    it.copy(
                        favoriteFilterIds = saved.favoriteFilterIds,
                        gridMode = saved.gridMode,
                        mirrorFrontPhoto = saved.mirrorFrontPhoto,
                        shutterSoundEnabled = saved.shutterSound
                    )
                }
            }
        }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            val items = mediaRepo.loadAppMedia()
            _uiState.update {
                it.copy(
                    galleryItems = items,
                    latestThumbUri = items.firstOrNull()?.uri
                )
            }
        }
    }

    fun setMode(mode: CameraMode) {
        _uiState.update { current ->
            val updatedPortrait = when {
                mode == CameraMode.PORTRAIT -> current.portrait.copy(enabled = true)
                current.mode == CameraMode.PORTRAIT -> current.portrait.copy(enabled = false)
                else -> current.portrait
            }
            val updatedBeauty = if (mode == CameraMode.PORTRAIT && !current.beauty.isActive) {
                BeautyParams(smoothness = 0.25f, brighten = 0.12f, rosyWarmth = 0.1f, clarity = 0.15f)
            } else current.beauty

            current.copy(
                mode = mode,
                portrait = updatedPortrait,
                beauty = updatedBeauty,
                activeTrayTab = if (mode == CameraMode.PORTRAIT && current.activeTrayTab == null) {
                    ProTrayTab.PORTRAIT
                } else {
                    current.activeTrayTab
                }
            )
        }
    }

    fun switchCamera() {
        _uiState.update {
            val next = if (it.lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            it.copy(lensFacing = next, currentZoom = 1f, currentEvIndex = 0)
        }
    }

    fun cycleFlash() {
        _uiState.update {
            val options = FlashOption.entries
            val next = options[(it.flashOption.ordinal + 1) % options.size]
            it.copy(flashOption = next)
        }
    }

    fun cycleGrid() {
        val next = GridMode.entries[(_uiState.value.gridMode.ordinal + 1) % GridMode.entries.size]
        _uiState.update { it.copy(gridMode = next) }
        viewModelScope.launch { prefsRepo.setGridMode(next) }
    }

    fun cycleTimer() {
        _uiState.update {
            val options = TimerOption.entries
            val next = options[(it.timerOption.ordinal + 1) % options.size]
            it.copy(timerOption = next)
        }
    }

    fun cycleAspectRatio() {
        _uiState.update {
            val options = AspectRatioOption.entries
            val next = options[(it.aspectRatio.ordinal + 1) % options.size]
            it.copy(aspectRatio = next)
        }
    }

    fun cycleVideoQuality() {
        val list = _uiState.value.supportedVideoQualities
        if (list.isEmpty()) return
        val curIdx = list.indexOf(_uiState.value.videoQuality).coerceAtLeast(0)
        val next = list[(curIdx + 1) % list.size]
        _uiState.update { it.copy(videoQuality = next) }
        viewModelScope.launch { prefsRepo.setVideoQuality(next) }
        showBanner("Video: ${next.label}")
    }

    fun setVideoQuality(quality: VideoQualityOption) {
        if (!_uiState.value.supportedVideoQualities.contains(quality)) return
        _uiState.update { it.copy(videoQuality = quality) }
        viewModelScope.launch { prefsRepo.setVideoQuality(quality) }
    }

    fun setSlowMoSpeed(speed: SlowMoSpeed) {
        _uiState.update { it.copy(slowMoSpeed = speed) }
    }

    fun setTimeLapseSpeed(speed: TimeLapseSpeed) {
        _uiState.update { it.copy(timeLapseSpeed = speed) }
    }

    fun updateCapabilities(capabilities: CameraCapabilities) {
        _uiState.update { it.copy(capabilities = capabilities) }
    }

    fun setZoom(ratio: Float) {
        val caps = _uiState.value.capabilities
        _uiState.update { it.copy(currentZoom = ratio.coerceIn(caps.minZoom, caps.maxZoom.coerceAtLeast(1f))) }
    }

    fun setEvIndex(evIndex: Int) {
        val caps = _uiState.value.capabilities
        _uiState.update { it.copy(currentEvIndex = evIndex.coerceIn(caps.exposureMinEv, caps.exposureMaxEv)) }
    }

    fun setCategory(category: FilterCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectFilter(filter: CameraFilterSpec) {
        _uiState.update { it.copy(selectedFilter = filter) }
        viewModelScope.launch { prefsRepo.setLastFilter(filter.id) }
    }

    fun toggleFavoriteFilter(filterId: String) {
        viewModelScope.launch { prefsRepo.toggleFavorite(filterId) }
    }

    fun setFilterIntensity(intensity: Float) {
        _uiState.update { it.copy(filterIntensity = intensity.coerceIn(0f, 1f)) }
    }

    fun updateBeauty(beauty: BeautyParams) {
        _uiState.update { it.copy(beauty = beauty) }
    }

    fun applyBeautyPreset(level: Float) {
        _uiState.update {
            it.copy(
                beauty = BeautyParams(
                    smoothness = level * 0.78f,
                    brighten = level * 0.42f,
                    rosyWarmth = level * 0.35f,
                    clarity = level * 0.38f
                )
            )
        }
    }

    fun updatePortrait(portrait: PortraitParams) {
        _uiState.update { it.copy(portrait = portrait) }
    }

    fun updatePortraitFocus(normX: Float, normY: Float) {
        _uiState.update {
            it.copy(portrait = it.portrait.copy(focusX = normX.coerceIn(0.1f, 0.9f), focusY = normY.coerceIn(0.1f, 0.9f)))
        }
    }

    fun updateColorAdjust(adjust: ColorAdjustParams) {
        _uiState.update { it.copy(colorAdjust = adjust) }
    }

    fun resetColorAdjust() {
        _uiState.update { it.copy(colorAdjust = ColorAdjustParams()) }
    }

    fun updateEffects(effects: VideoEffectParams) {
        _uiState.update { it.copy(effects = effects) }
    }

    fun resetEffects() {
        _uiState.update { it.copy(effects = VideoEffectParams()) }
    }

    fun toggleAutoColor() {
        val next = !_uiState.value.autoColorEnabled
        _uiState.update { it.copy(autoColorEnabled = next) }
        viewModelScope.launch { prefsRepo.setAutoColorOnLaunch(next) }
        showBanner(if (next) "Auto Color ON" else "Auto Color OFF")
    }

    fun updateAutoColorMetrics(metrics: AutoColorMetrics) {
        _uiState.update { it.copy(autoColorMetrics = metrics) }
    }

    fun toggleTrayTab(tab: ProTrayTab) {
        _uiState.update { it.copy(activeTrayTab = if (it.activeTrayTab == tab) null else tab) }
    }

    fun closeTray() {
        _uiState.update { it.copy(activeTrayTab = null) }
    }

    fun setSettingsVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun setMirrorFrontPhoto(mirror: Boolean) {
        viewModelScope.launch { prefsRepo.setMirrorFrontPhoto(mirror) }
    }

    fun setShutterSound(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShutterSound(enabled) }
    }

    fun openGallery() {
        refreshGallery()
        _uiState.update { it.copy(showGalleryScreen = true, selectedGalleryItem = null) }
    }

    fun closeGallery() {
        _uiState.update { it.copy(showGalleryScreen = false, selectedGalleryItem = null) }
    }

    fun selectGalleryItem(item: GalleryItem?) {
        _uiState.update { it.copy(selectedGalleryItem = item) }
    }

    fun deleteGalleryItem(item: GalleryItem) {
        viewModelScope.launch {
            val ok = mediaRepo.deleteItem(item.uri)
            if (ok) {
                _uiState.update { it.copy(selectedGalleryItem = null) }
                refreshGallery()
                showBanner("Deleted from Gallery")
            } else {
                showBanner("Could not delete item")
            }
        }
    }

    fun runWithCountdown(onExecute: () -> Unit) {
        val secs = _uiState.value.timerOption.seconds
        if (secs <= 0 || _uiState.value.mode.isVideo) {
            onExecute()
            return
        }
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (s in secs downTo 1) {
                _uiState.update { it.copy(countdownSec = s) }
                delay(1000L)
            }
            _uiState.update { it.copy(countdownSec = 0) }
            onExecute()
        }
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        _uiState.update { it.copy(countdownSec = 0) }
    }

    fun processAndSaveCapturedPhoto(rawBitmap: Bitmap) {
        if (_uiState.value.isCapturing) return
        val cfg = _uiState.value.toRenderConfig()
        val filterName = _uiState.value.selectedFilter.name

        if (_uiState.value.shutterSoundEnabled) {
            runCatching { actionSound?.play(MediaActionSound.SHUTTER_CLICK) }
        }

        _uiState.update { it.copy(isCapturing = true, shutterFlashPulse = System.currentTimeMillis()) }

        viewModelScope.launch {
            val processed = withContext(Dispatchers.Default) {
                OffscreenFilterProcessor.applyFilter(rawBitmap, cfg)
            }
            val uri = mediaRepo.savePhotoToGallery(processed, filterName)
            if (processed !== rawBitmap) processed.recycle()
            if (rawBitmap.isRecycled.not()) rawBitmap.recycle()

            _uiState.update { it.copy(isCapturing = false) }
            if (uri != null) {
                refreshGallery()
                showBanner("Saved to Gallery · $filterName")
            } else {
                showBanner("Failed to save photo")
            }
        }
    }

    fun onRecordingStarted() {
        if (_uiState.value.shutterSoundEnabled) {
            runCatching { actionSound?.play(MediaActionSound.START_VIDEO_RECORDING) }
        }
        _uiState.update { it.copy(isRecording = true, recordingElapsedSec = 0L) }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(recordingElapsedSec = it.recordingElapsedSec + 1L) }
            }
        }
    }

    fun onRecordingStopped(tempFile: java.io.File?, success: Boolean) {
        timerJob?.cancel()
        if (_uiState.value.shutterSoundEnabled) {
            runCatching { actionSound?.play(MediaActionSound.STOP_VIDEO_RECORDING) }
        }
        val modeTag = _uiState.value.mode.label
        _uiState.update { it.copy(isRecording = false, recordingElapsedSec = 0L) }

        if (success && tempFile != null) {
            viewModelScope.launch {
                val uri = mediaRepo.saveVideoFileToGallery(tempFile, modeTag)
                if (uri != null) {
                    refreshGallery()
                    showBanner("Video saved to Gallery ($modeTag)")
                } else {
                    showBanner("Could not save video to Gallery")
                }
            }
        } else {
            tempFile?.delete()
            showBanner("Recording stopped (no clip saved)")
        }
    }

    fun analyzeSceneWithAi(frame: Bitmap) {
        _uiState.update { it.copy(aiState = AiAdvisorUiState.Analyzing) }
        viewModelScope.launch {
            val result = aiAnalyzer.analyzeFrame(frame)
            result.onSuccess { rec ->
                _uiState.update { it.copy(aiState = AiAdvisorUiState.Ready(rec)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(aiState = AiAdvisorUiState.Error(err.localizedMessage ?: "AI analysis failed."))
                }
            }
        }
    }

    fun applyAiRecommendation(rec: AiSceneRecommendation) {
        val filter = FilterCatalog.findById(rec.recommendedFilterId)
        _uiState.update { current ->
            current.copy(
                selectedFilter = filter,
                filterIntensity = 1f,
                mode = rec.recommendedMode,
                colorAdjust = rec.colorAdjust,
                beauty = if (rec.beautySmoothness > 0.05f) {
                    current.beauty.copy(smoothness = rec.beautySmoothness, brighten = rec.beautySmoothness * 0.45f)
                } else current.beauty,
                portrait = current.portrait.copy(
                    enabled = rec.portraitEnabled || rec.recommendedMode == CameraMode.PORTRAIT,
                    apertureFStop = rec.apertureFStop
                ),
                autoColorEnabled = true,
                activeAiSceneLabel = rec.sceneLabel,
                aiState = AiAdvisorUiState.Idle
            )
        }
        viewModelScope.launch { prefsRepo.setLastFilter(filter.id) }
        showBanner("AI Applied · ${filter.name}")
    }

    fun dismissAiState() {
        _uiState.update { it.copy(aiState = AiAdvisorUiState.Idle) }
    }

    fun showBanner(message: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBanner = message) }
        bannerJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(statusBanner = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        bannerJob?.cancel()
        countdownJob?.cancel()
        runCatching { actionSound?.release() }
    }
}
