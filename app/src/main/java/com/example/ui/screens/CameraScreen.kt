package com.example.ui.screens

import android.view.Surface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.camera.CameraController
import com.example.camera.filters.CameraMode
import com.example.camera.gl.FilteredCameraView
import com.example.ui.components.AiAdvisorFloatingCard
import com.example.ui.components.BottomShutterDock
import com.example.ui.components.CameraGridOverlay
import com.example.ui.components.CameraSettingsSheet
import com.example.ui.components.CameraTopBar
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.FocusReticleOverlay
import com.example.ui.components.ModeCarousel
import com.example.ui.components.ProControlTray
import com.example.ui.components.QuickToolStrip
import com.example.ui.components.RecordingIndicatorPill
import com.example.ui.components.StatusToastBanner
import com.example.ui.components.ZoomPillRow
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.CameraViewModel
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.showGalleryScreen) {
        GalleryScreen(
            items = state.galleryItems,
            selectedItem = state.selectedGalleryItem,
            onSelectItem = viewModel::selectGalleryItem,
            onDeleteItem = viewModel::deleteGalleryItem,
            onClose = viewModel::closeGallery
        )
        return
    }

    val cameraViewRef = remember { mutableStateOf<FilteredCameraView?>(null) }
    val previewSurfaceRef = remember { mutableStateOf<Surface?>(null) }
    var activeRecordingFile by remember { mutableStateOf<File?>(null) }
    var viewSize by remember { mutableStateOf(IntSize(1080, 1920)) }
    var focusX by remember { mutableStateOf<Float?>(null) }
    var focusY by remember { mutableStateOf<Float?>(null) }
    var flashAlpha by remember { mutableFloatStateOf(0f) }
    var flipRotation by remember { mutableFloatStateOf(0f) }

    val controller = remember(context) {
        CameraController(
            context = context,
            onCapabilitiesChanged = viewModel::updateCapabilities,
            onAutoColorUpdated = viewModel::updateAutoColorMetrics,
            onError = viewModel::showBanner
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.release()
            cameraViewRef.value?.release()
        }
    }

    // Push live render config to GPU shader whenever any filter/beauty/portrait/FX/color knob changes
    LaunchedEffect(
        state.selectedFilter,
        state.filterIntensity,
        state.beauty,
        state.portrait,
        state.colorAdjust,
        state.effects,
        state.autoColorEnabled,
        state.autoColorMetrics,
        state.mode
    ) {
        controller.setAutoColorEnabled(state.autoColorEnabled)
        cameraViewRef.value?.updateRenderConfig(state.toRenderConfig())
    }

    // Rebind CameraX whenever lens facing, mode, or surface changes
    LaunchedEffect(state.lensFacing, state.mode, previewSurfaceRef.value) {
        val camView = cameraViewRef.value ?: return@LaunchedEffect
        val surface = previewSurfaceRef.value ?: return@LaunchedEffect
        if (surface.isValid) {
            controller.bind(
                lifecycleOwner = lifecycleOwner,
                cameraView = camView,
                surface = surface,
                lensFacing = state.lensFacing,
                mode = state.mode,
                flash = state.flashOption
            )
        }
    }

    LaunchedEffect(state.flashOption) {
        controller.setFlash(state.flashOption)
    }

    LaunchedEffect(state.currentZoom) {
        controller.setZoomRatio(state.currentZoom)
    }

    LaunchedEffect(state.currentEvIndex) {
        controller.setExposureIndex(state.currentEvIndex)
    }

    // Auto-clear focus reticle after 2.4s
    LaunchedEffect(focusX, focusY) {
        if (focusX != null) {
            delay(2400L)
            focusX = null
            focusY = null
        }
    }

    // Subtle white shutter flash pulse on capture
    LaunchedEffect(state.shutterFlashPulse) {
        if (state.shutterFlashPulse > 0L) {
            flashAlpha = 0.72f
            delay(90L)
            flashAlpha = 0f
        }
    }

    val animatedFlip by animateFloatAsState(
        targetValue = flipRotation,
        animationSpec = tween(durationMillis = 360),
        label = "flip_rotation"
    )

    val triggerShutterAction: () -> Unit = {
        val camView = cameraViewRef.value
        if (camView != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (state.mode.isVideo) {
                if (state.isRecording) {
                    val file = activeRecordingFile
                    camView.stopRecording { ok ->
                        viewModel.onRecordingStopped(file, ok)
                        activeRecordingFile = null
                    }
                } else {
                    if (!hasAudioPermission && state.mode == CameraMode.VIDEO) {
                        onRequestAudioPermission()
                    }
                    val outFile = File(context.cacheDir, "mcp_rec_${System.currentTimeMillis()}.mp4")
                    activeRecordingFile = outFile
                    val (timeScale, frameSkip, recordAudio) = when (state.mode) {
                        CameraMode.SLOW_MO -> Triple(state.slowMoSpeed.divisor.toFloat(), 1, false)
                        CameraMode.TIME_LAPSE -> Triple(1f, state.timeLapseSpeed.multiplier, false)
                        else -> Triple(1f, 1, hasAudioPermission)
                    }
                    camView.startRecording(
                        outputFile = outFile,
                        quality = state.videoQuality,
                        recordAudio = recordAudio,
                        timeScale = timeScale,
                        frameSkipInterval = frameSkip
                    ) { started, err ->
                        if (started) {
                            viewModel.onRecordingStarted()
                        } else {
                            activeRecordingFile = null
                            outFile.delete()
                            viewModel.showBanner(err ?: "Could not start video recording")
                        }
                    }
                }
            } else {
                viewModel.runWithCountdown {
                    controller.capturePhotoBitmap(
                        mirrorFront = state.mirrorFrontPhoto,
                        cameraView = camView
                    ) { bmp ->
                        if (bmp != null) {
                            viewModel.processAndSaveCapturedPhoto(bmp)
                        } else {
                            viewModel.showBanner("Capture failed. Please retry.")
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // 1) Full-bleed 60 FPS OpenGL ES real-time filtered camera viewfinder
        AndroidView(
            factory = { ctx ->
                FilteredCameraView(ctx).apply {
                    cameraViewRef.value = this
                    updateRenderConfig(state.toRenderConfig())
                    setSurfaceReadyListener { surf, _, _ ->
                        previewSurfaceRef.value = surf
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewSize = it }
                .pointerInput(state.capabilities.minZoom, state.capabilities.maxZoom) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            viewModel.setZoom(state.currentZoom * zoom)
                        }
                    }
                }
                .pointerInput(state.mode) {
                    detectTapGestures { offset ->
                        if (viewSize.width > 0 && viewSize.height > 0) {
                            val nx = (offset.x / viewSize.width.toFloat()).coerceIn(0f, 1f)
                            val ny = (offset.y / viewSize.height.toFloat()).coerceIn(0f, 1f)
                            focusX = nx
                            focusY = ny
                            controller.focusAt(nx, ny)
                            if (state.mode == CameraMode.PORTRAIT || state.portrait.enabled) {
                                // Invert Y for GL bottom-left coordinates
                                viewModel.updatePortraitFocus(nx, 1f - ny)
                            }
                        }
                    }
                }
        )

        // 2) Top & bottom luxury obsidian gradient scrims for effortless control legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(Brush.verticalGradient(listOf(Color(0xB3000000), Color.Transparent)))
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .align(Alignment.BottomCenter)
        )

        // 3) Composition grid + Focus/Portrait reticle
        CameraGridOverlay(gridMode = state.gridMode)
        FocusReticleOverlay(
            normX = focusX,
            normY = focusY,
            isPortraitMode = state.mode == CameraMode.PORTRAIT || state.portrait.enabled,
            portraitFStop = state.portrait.apertureFStop
        )

        // 4) Shutter flash overlay
        if (flashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha))
            )
        }

        // 5) Safe-area floating camera UI chrome
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar + status pills
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                CameraTopBar(
                    state = state,
                    onCycleFlash = viewModel::cycleFlash,
                    onCycleQualityOrRatio = {
                        if (state.mode.isVideo) viewModel.cycleVideoQuality()
                        else viewModel.cycleAspectRatio()
                    },
                    onAnalyzeWithAi = {
                        val camView = cameraViewRef.value
                        if (camView != null) {
                            camView.captureFilteredBitmap { bmp ->
                                if (bmp != null) {
                                    viewModel.analyzeSceneWithAi(bmp)
                                } else {
                                    viewModel.showBanner("Wait for live preview before analyzing")
                                }
                            }
                        }
                    },
                    onOpenSettings = { viewModel.setSettingsVisible(true) }
                )

                if (state.isRecording) {
                    Spacer(Modifier.height(6.dp))
                    RecordingIndicatorPill(
                        elapsedSec = state.recordingElapsedSec,
                        modeTag = when (state.mode) {
                            CameraMode.SLOW_MO -> "SLO-MO ${state.slowMoSpeed.label}"
                            CameraMode.TIME_LAPSE -> "LAPSE ${state.timeLapseSpeed.label}"
                            else -> state.videoQuality.shortLabel
                        }
                    )
                }

                StatusToastBanner(
                    message = state.statusBanner,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Bottom floating control dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AiAdvisorFloatingCard(
                    aiState = state.aiState,
                    onApply = viewModel::applyAiRecommendation,
                    onDismiss = viewModel::dismissAiState
                )

                ProControlTray(
                    state = state,
                    onCategorySelected = viewModel::setCategory,
                    onFilterSelected = viewModel::selectFilter,
                    onToggleFavorite = viewModel::toggleFavoriteFilter,
                    onIntensityChanged = viewModel::setFilterIntensity,
                    onBeautyChanged = viewModel::updateBeauty,
                    onBeautyPreset = viewModel::applyBeautyPreset,
                    onPortraitChanged = viewModel::updatePortrait,
                    onEffectsChanged = viewModel::updateEffects,
                    onResetEffects = viewModel::resetEffects,
                    onColorChanged = viewModel::updateColorAdjust,
                    onResetColor = viewModel::resetColorAdjust,
                    onToggleAutoColor = viewModel::toggleAutoColor,
                    onClose = viewModel::closeTray
                )

                if (state.activeTrayTab == null) {
                    ZoomPillRow(
                        minZoom = state.capabilities.minZoom,
                        maxZoom = state.capabilities.maxZoom,
                        currentZoom = state.currentZoom,
                        onSelectZoom = viewModel::setZoom
                    )
                }

                QuickToolStrip(
                    state = state,
                    onToggleTab = viewModel::toggleTrayTab,
                    onToggleAutoColor = viewModel::toggleAutoColor
                )

                ModeCarousel(
                    selectedMode = state.mode,
                    onModeSelected = viewModel::setMode,
                    enabled = !state.isRecording
                )

                BottomShutterDock(
                    isVideoMode = state.mode.isVideo,
                    isRecording = state.isRecording,
                    isCapturing = state.isCapturing,
                    latestThumbUri = state.latestThumbUri,
                    hasFrontCamera = state.capabilities.hasFrontCamera,
                    flipRotationDeg = animatedFlip,
                    onOpenGallery = viewModel::openGallery,
                    onShutterClick = triggerShutterAction,
                    onSwitchCamera = {
                        flipRotation += 180f
                        viewModel.switchCamera()
                    }
                )
            }
        }

        // Countdown overlay if active
        CountdownOverlay(seconds = state.countdownSec)
    }

    if (state.showSettingsSheet) {
        CameraSettingsSheet(
            state = state,
            onDismiss = { viewModel.setSettingsVisible(false) },
            onVideoQuality = viewModel::setVideoQuality,
            onSlowMoSpeed = viewModel::setSlowMoSpeed,
            onTimeLapseSpeed = viewModel::setTimeLapseSpeed,
            onCycleGrid = viewModel::cycleGrid,
            onCycleTimer = viewModel::cycleTimer,
            onCycleAspectRatio = viewModel::cycleAspectRatio,
            onMirrorFront = viewModel::setMirrorFrontPhoto,
            onShutterSound = viewModel::setShutterSound
        )
    }
}
