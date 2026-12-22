package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.camera.filters.AutoColorMetrics
import com.example.camera.filters.CameraMode
import com.example.camera.filters.FlashOption
import com.example.camera.gl.FilteredCameraView
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val TAG = "CameraController"

data class CameraCapabilities(
    val minZoom: Float = 1f,
    val maxZoom: Float = 1f,
    val hasFlashUnit: Boolean = false,
    val hasFrontCamera: Boolean = false,
    val supportsHardwareHdr: Boolean = false,
    val supportsHardwareNight: Boolean = false,
    val supportsHardwareBokeh: Boolean = false,
    val exposureMinEv: Int = 0,
    val exposureMaxEv: Int = 0,
    val exposureStepEv: Float = 0.5f
)

/**
 * Manages CameraX lifecycle binding into our real-time OpenGL ES FilteredCameraView,
 * handles HDR/Night/Bokeh extensions, high-res ImageCapture, live Auto-Color analysis,
 * tap-to-focus/metering, zoom, flash/torch, and exposure compensation.
 */
class CameraController(
    private val context: Context,
    private val onCapabilitiesChanged: (CameraCapabilities) -> Unit,
    private val onAutoColorUpdated: (AutoColorMetrics) -> Unit,
    private val onError: (String) -> Unit
) {
    private val mainExecutor = ContextCompat.getMainExecutor(context)
    private val analysisExecutor = Executors.newSingleThreadExecutor()

    private var cameraProvider: ProcessCameraProvider? = null
    private var extensionsManager: ExtensionsManager? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var previewUseCase: Preview? = null

    private var attachedSurface: Surface? = null
    private var lastAnalyzeMs = 0L
    private var autoColorEnabled = false
    private var currentLensFacing = CameraSelector.LENS_FACING_BACK
    private var currentMode = CameraMode.PHOTO
    private var currentFlash = FlashOption.OFF

    fun setAutoColorEnabled(enabled: Boolean) {
        autoColorEnabled = enabled
    }

    fun bind(
        lifecycleOwner: LifecycleOwner,
        cameraView: FilteredCameraView,
        surface: Surface,
        lensFacing: Int,
        mode: CameraMode,
        flash: FlashOption
    ) {
        attachedSurface = surface
        currentLensFacing = lensFacing
        currentMode = mode
        currentFlash = flash

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val extFuture = ExtensionsManager.getInstanceAsync(context, provider)
                extFuture.addListener({
                    try {
                        extensionsManager = extFuture.get()
                    } catch (e: Exception) {
                        Log.w(TAG, "ExtensionsManager unavailable", e)
                    }
                    bindUseCases(lifecycleOwner, cameraView, provider, lensFacing, mode, flash)
                }, mainExecutor)
            } catch (e: Exception) {
                Log.e(TAG, "CameraProvider initialization failed", e)
                onError("Unable to open camera: ${e.localizedMessage ?: "Hardware error"}")
            }
        }, mainExecutor)
    }

    private fun bindUseCases(
        lifecycleOwner: LifecycleOwner,
        cameraView: FilteredCameraView,
        provider: ProcessCameraProvider,
        lensFacing: Int,
        mode: CameraMode,
        flash: FlashOption
    ) {
        val baseSelector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        val safeBaseSelector = when {
            provider.hasCamera(baseSelector) -> baseSelector
            provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
            provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
            else -> {
                onError("No camera found on this device.")
                return
            }
        }

        val hasFront = runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
        val ext = extensionsManager
        val hwHdr = ext?.isExtensionAvailable(safeBaseSelector, ExtensionMode.HDR) == true
        val hwNight = ext?.isExtensionAvailable(safeBaseSelector, ExtensionMode.NIGHT) == true
        val hwBokeh = ext?.isExtensionAvailable(safeBaseSelector, ExtensionMode.BOKEH) == true

        val activeSelector = when {
            mode == CameraMode.HDR && hwHdr && ext != null ->
                ext.getExtensionEnabledCameraSelector(safeBaseSelector, ExtensionMode.HDR)
            mode == CameraMode.NIGHT && hwNight && ext != null ->
                ext.getExtensionEnabledCameraSelector(safeBaseSelector, ExtensionMode.NIGHT)
            mode == CameraMode.PORTRAIT && hwBokeh && ext != null ->
                ext.getExtensionEnabledCameraSelector(safeBaseSelector, ExtensionMode.BOKEH)
            else -> safeBaseSelector
        }

        val preview = Preview.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 960),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    ).build()
            )
            .build()

        preview.setSurfaceProvider(mainExecutor) { request ->
            val res = request.resolution
            cameraView.setFrontCamera(lensFacing == CameraSelector.LENS_FACING_FRONT)
            cameraView.updateCameraBufferSize(res.width, res.height)
            val targetSurface = attachedSurface
            if (targetSurface != null && targetSurface.isValid) {
                request.provideSurface(targetSurface, mainExecutor) { result ->
                    Log.d(TAG, "Preview surface completed: code=${result.resultCode}")
                }
            } else {
                request.willNotProvideSurface()
            }
        }
        previewUseCase = preview

        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(toImageCaptureFlash(flash))
            .build()
        imageCapture = capture

        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(Size(320, 240), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER)
                    ).build()
            )
            .build()

        analysis.setAnalyzer(analysisExecutor) { proxy ->
            analyzeFrameForAutoColor(proxy)
            proxy.close()
        }

        try {
            provider.unbindAll()
            val boundCam = try {
                provider.bindToLifecycle(lifecycleOwner, activeSelector, preview, capture, analysis)
            } catch (e: Exception) {
                Log.w(TAG, "Extension or Analysis binding failed; falling back to core preview+capture", e)
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, safeBaseSelector, preview, capture)
            }
            camera = boundCam
            applyTorch(flash == FlashOption.TORCH || (mode.isVideo && flash == FlashOption.ON))

            val zoomState = boundCam.cameraInfo.zoomState.value
            val expState = boundCam.cameraInfo.exposureState
            onCapabilitiesChanged(
                CameraCapabilities(
                    minZoom = zoomState?.minZoomRatio ?: 1f,
                    maxZoom = zoomState?.maxZoomRatio ?: 1f,
                    hasFlashUnit = boundCam.cameraInfo.hasFlashUnit(),
                    hasFrontCamera = hasFront,
                    supportsHardwareHdr = hwHdr,
                    supportsHardwareNight = hwNight,
                    supportsHardwareBokeh = hwBokeh,
                    exposureMinEv = expState.exposureCompensationRange.lower,
                    exposureMaxEv = expState.exposureCompensationRange.upper,
                    exposureStepEv = expState.exposureCompensationStep.toFloat()
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed", e)
            onError("Camera binding failed: ${e.localizedMessage ?: "Retry"}")
        }
    }

    private fun analyzeFrameForAutoColor(proxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAnalyzeMs < 380L) return
        lastAnalyzeMs = now

        try {
            val yPlane = proxy.planes.getOrNull(0) ?: return
            val yBuf = yPlane.buffer
            val rowStride = yPlane.rowStride
            val width = proxy.width
            val height = proxy.height

            var sumY = 0L
            var count = 0
            var lowCount = 0
            val step = 12

            for (y in 0 until height step step) {
                for (x in 0 until width step step) {
                    val idx = y * rowStride + x
                    if (idx < yBuf.limit()) {
                        val luma = yBuf.get(idx).toInt() and 0xFF
                        sumY += luma
                        if (luma < 55) lowCount++
                        count++
                    }
                }
            }
            if (count == 0) return

            val avgLuma = (sumY.toFloat() / count.toFloat()) / 255f
            val darkRatio = lowCount.toFloat() / count.toFloat()

            // Optional gray-world chroma balance from U/V planes
            var gainR = 1f
            var gainG = 1f
            var gainB = 1f
            if (proxy.planes.size >= 3) {
                val uPlane = proxy.planes[1]
                val vPlane = proxy.planes[2]
                val uBuf = uPlane.buffer
                val vBuf = vPlane.buffer
                var sumU = 0L
                var sumV = 0L
                var cCount = 0
                val halfW = width / 2
                val halfH = height / 2
                for (y in 0 until halfH step 8) {
                    for (x in 0 until halfW step 8) {
                        val uIdx = y * uPlane.rowStride + x * uPlane.pixelStride
                        val vIdx = y * vPlane.rowStride + x * vPlane.pixelStride
                        if (uIdx < uBuf.limit() && vIdx < vBuf.limit()) {
                            sumU += (uBuf.get(uIdx).toInt() and 0xFF) - 128
                            sumV += (vBuf.get(vIdx).toInt() and 0xFF) - 128
                            cCount++
                        }
                    }
                }
                if (cCount > 0) {
                    val avgU = (sumU.toFloat() / cCount) / 128f
                    val avgV = (sumV.toFloat() / cCount) / 128f
                    // Gentle natural white-balance nudge (clamped tightly to avoid over-shifting)
                    gainB = (1f - avgU * 0.45f).coerceIn(0.88f, 1.14f)
                    gainR = (1f - avgV * 0.45f).coerceIn(0.88f, 1.14f)
                    gainG = (1f + (avgU + avgV) * 0.12f).coerceIn(0.92f, 1.08f)
                }
            }

            // Adaptive auto exposure & shadow recovery target ~0.48 average luminance
            val targetExp = ((0.48f - avgLuma) * 0.95f).coerceIn(-0.40f, 0.52f)
            val expOffset = if (abs(targetExp) < 0.04f) 0f else targetExp
            val shadowLift = ((darkRatio - 0.18f) * 0.8f).coerceIn(0f, 0.34f)
            val contrastBoost = if (avgLuma > 0.35f && avgLuma < 0.68f) 0.10f else 0.04f

            onAutoColorUpdated(
                AutoColorMetrics(
                    enabled = autoColorEnabled,
                    gainR = gainR,
                    gainG = gainG,
                    gainB = gainB,
                    exposureOffset = expOffset,
                    shadowLift = shadowLift,
                    contrastBoost = contrastBoost,
                    avgLuma = avgLuma
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Auto color frame analysis skipped", e)
        }
    }

    fun setZoomRatio(ratio: Float) {
        val cam = camera ?: return
        val state = cam.cameraInfo.zoomState.value ?: return
        cam.cameraControl.setZoomRatio(ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio))
    }

    fun setExposureIndex(evIndex: Int) {
        val cam = camera ?: return
        val range = cam.cameraInfo.exposureState.exposureCompensationRange
        cam.cameraControl.setExposureCompensationIndex(evIndex.coerceIn(range.lower, range.upper))
    }

    fun setFlash(option: FlashOption) {
        currentFlash = option
        imageCapture?.flashMode = toImageCaptureFlash(option)
        applyTorch(option == FlashOption.TORCH || (currentMode.isVideo && option == FlashOption.ON))
    }

    private fun applyTorch(enabled: Boolean) {
        val cam = camera ?: return
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(enabled)
        }
    }

    fun focusAt(normalizedX: Float, normalizedY: Float) {
        val cam = camera ?: return
        val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
        val point = factory.createPoint(normalizedX.coerceIn(0f, 1f), normalizedY.coerceIn(0f, 1f))
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    /**
     * Captures a high-resolution upright Bitmap via CameraX ImageCapture.
     * Falls back cleanly if ImageCapture fails on constrained virtual devices.
     */
    fun capturePhotoBitmap(
        mirrorFront: Boolean,
        cameraView: FilteredCameraView,
        onResult: (Bitmap?) -> Unit
    ) {
        val capture = imageCapture
        if (capture == null) {
            cameraView.captureFilteredBitmap(onResult)
            return
        }

        capture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val rotation = image.imageInfo.rotationDegrees.toFloat()
                        image.close()

                        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (raw == null) {
                            cameraView.captureFilteredBitmap(onResult)
                            return
                        }

                        // Scale extremely huge (>2400px) sensor JPEGs modestly so EGL pbuffer stays super fast
                        val maxDim = maxOf(raw.width, raw.height)
                        val scale = if (maxDim > 2400) 2400f / maxDim.toFloat() else 1f
                        val m = Matrix().apply {
                            if (scale < 1f) postScale(scale, scale)
                            if (rotation != 0f) postRotate(rotation)
                            if (currentLensFacing == CameraSelector.LENS_FACING_FRONT && mirrorFront) {
                                postScale(-1f, 1f)
                            }
                        }
                        val oriented = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                        if (oriented !== raw) raw.recycle()
                        onResult(oriented)
                    } catch (e: Exception) {
                        Log.e(TAG, "Decode captured photo failed; using GPU preview fallback", e)
                        cameraView.captureFilteredBitmap(onResult)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.w(TAG, "ImageCapture failed; using GPU preview frame fallback", exception)
                    cameraView.captureFilteredBitmap(onResult)
                }
            }
        )
    }

    private fun toImageCaptureFlash(option: FlashOption): Int = when (option) {
        FlashOption.ON -> ImageCapture.FLASH_MODE_ON
        FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashOption.OFF, FlashOption.TORCH -> ImageCapture.FLASH_MODE_OFF
    }

    fun release() {
        runCatching { cameraProvider?.unbindAll() }
        analysisExecutor.shutdown()
    }
}
