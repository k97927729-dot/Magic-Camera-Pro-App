package com.example.camera.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Surface
import com.example.camera.filters.RenderConfig
import com.example.camera.filters.VideoQualityOption
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

private const val TAG = "FilteredCameraView"

/**
 * High-performance 60 FPS GLSurfaceView that receives CameraX Preview frames via SurfaceTexture,
 * applies ALL 112+ real-time GPU filters, live beauty, portrait bokeh, auto-color, and video
 * effects, feeds the shared-EGL FilteredVideoRecorder, and supports instant GPU frame snapshots.
 */
class FilteredCameraView(context: Context) : GLSurfaceView(context), GLSurfaceView.Renderer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val renderConfigRef = AtomicReference(RenderConfig())
    private val texMatrix = FloatArray(16)
    private val adjustedMatrix = FloatArray(16)

    private var oesTexId = 0
    private var surfaceTexture: SurfaceTexture? = null
    private var previewSurface: Surface? = null
    private var program = 0
    private var handles: UberShaderHandles? = null

    private var viewWidth = 1080
    private var viewHeight = 1920
    private var bufferWidth = 1080
    private var bufferHeight = 1920
    private var isFrontCamera = false
    private var startTimeNs = System.nanoTime()

    @Volatile
    private var frameAvailable = false

    @Volatile
    private var surfaceReadyCallback: ((Surface, Int, Int) -> Unit)? = null

    @Volatile
    private var pendingSnapshotCallback: ((Bitmap?) -> Unit)? = null

    @Volatile
    private var activeRecorder: FilteredVideoRecorder? = null

    private val quadBuffer: FloatBuffer = ByteBuffer.allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
            position(0)
        }

    private val texCoordBuffer: FloatBuffer = ByteBuffer.allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f))
            position(0)
        }

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(this)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun updateRenderConfig(config: RenderConfig) {
        renderConfigRef.set(config)
        requestRender()
    }

    fun setFrontCamera(isFront: Boolean) {
        isFrontCamera = isFront
    }

    fun setSurfaceReadyListener(listener: (Surface, Int, Int) -> Unit) {
        surfaceReadyCallback = listener
        val existing = previewSurface
        if (existing != null && existing.isValid) {
            mainHandler.post { listener(existing, bufferWidth, bufferHeight) }
        }
    }

    fun updateCameraBufferSize(width: Int, height: Int) {
        bufferWidth = width
        bufferHeight = height
        queueEvent {
            surfaceTexture?.setDefaultBufferSize(width, height)
        }
    }

    /**
     * Captures the current filtered live preview directly from the GPU framebuffer.
     * Super fast (~15ms) for Gemini AI scene analysis or instant zero-shutter-lag fallback.
     */
    fun captureFilteredBitmap(callback: (Bitmap?) -> Unit) {
        pendingSnapshotCallback = callback
        requestRender()
    }

    /**
     * Starts real-time GPU-filtered video recording directly into outputFile.
     */
    fun startRecording(
        outputFile: File,
        quality: VideoQualityOption,
        recordAudio: Boolean,
        timeScale: Float,
        frameSkipInterval: Int,
        onStarted: (Boolean, String?) -> Unit
    ) {
        queueEvent {
            try {
                val (w, h) = FilteredVideoRecorder.pickPortraitDimensions(quality)
                val sharedCtx = EGL14.eglGetCurrentContext()
                if (sharedCtx == EGL14.EGL_NO_CONTEXT) {
                    mainHandler.post { onStarted(false, "GL context not ready") }
                    return@queueEvent
                }
                val recorder = FilteredVideoRecorder(
                    outputFile = outputFile,
                    videoWidth = w,
                    videoHeight = h,
                    bitRate = FilteredVideoRecorder.bitRateFor(quality),
                    recordAudio = recordAudio,
                    timeScale = timeScale,
                    frameSkipInterval = frameSkipInterval,
                    rotationHint = 0
                )
                recorder.prepare(sharedCtx)
                activeRecorder = recorder
                mainHandler.post { onStarted(true, null) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start filtered video recording", e)
                mainHandler.post { onStarted(false, e.localizedMessage ?: "Encoder unavailable") }
            }
        }
    }

    fun stopRecording(onStopped: (Boolean) -> Unit) {
        val recorder = activeRecorder
        activeRecorder = null
        if (recorder == null) {
            onStopped(false)
            return
        }
        Thread {
            val ok = recorder.stop()
            mainHandler.post { onStopped(ok) }
        }.apply {
            name = "MagicCamStopMux"
            start()
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = GlUtils.createProgram(ShaderPrograms.VERTEX_SHADER, ShaderPrograms.FRAGMENT_SHADER_OES)
        handles = UberShaderHandles(program)
        oesTexId = GlUtils.createExternalOesTexture()

        val st = SurfaceTexture(oesTexId)
        st.setDefaultBufferSize(bufferWidth, bufferHeight)
        st.setOnFrameAvailableListener {
            frameAvailable = true
            requestRender()
        }
        surfaceTexture = st
        val surf = Surface(st)
        previewSurface = surf
        mainHandler.post {
            surfaceReadyCallback?.invoke(surf, bufferWidth, bufferHeight)
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val st = surfaceTexture ?: return
        var timestampNs = System.nanoTime()
        if (frameAvailable) {
            frameAvailable = false
            try {
                st.updateTexImage()
                st.getTransformMatrix(texMatrix)
                timestampNs = st.timestamp
            } catch (e: Exception) {
                Log.w(TAG, "updateTexImage skipped", e)
            }
        }

        val elapsedSec = ((System.nanoTime() - startTimeNs) / 1_000_000_000.0).toFloat()
        val cfg = renderConfigRef.get().copy(timeSec = elapsedSec)

        // Apply mirror transform for front camera feel? CameraX handles preview sensor orientation,
        // so we copy texMatrix directly and apply optional mirror only if needed.
        System.arraycopy(texMatrix, 0, adjustedMatrix, 0, 16)

        val h = handles ?: return
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(h.aPosition)
        GLES20.glVertexAttribPointer(h.aPosition, 2, GLES20.GL_FLOAT, false, 0, quadBuffer)
        GLES20.glEnableVertexAttribArray(h.aTexCoord)
        GLES20.glVertexAttribPointer(h.aTexCoord, 2, GLES20.GL_FLOAT, false, 0, texCoordBuffer)

        GLES20.glUniformMatrix4fv(h.uTexMatrix, 1, false, adjustedMatrix, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glUniform1i(h.uTexture, 0)

        h.applyConfig(cfg, viewWidth, viewHeight)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        // Feed real-time filtered video recorder if active
        val recorder = activeRecorder
        if (recorder != null) {
            val dpy = EGL14.eglGetCurrentDisplay()
            val drawSurf = EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW)
            val readSurf = EGL14.eglGetCurrentSurface(EGL14.EGL_READ)
            val ctx = EGL14.eglGetCurrentContext()
            if (dpy != EGL14.EGL_NO_DISPLAY && ctx != EGL14.EGL_NO_CONTEXT) {
                recorder.onFrameAvailable(
                    oesTexId = oesTexId,
                    texMatrix = adjustedMatrix,
                    config = cfg,
                    frameTimestampNs = timestampNs,
                    restoreDisplay = dpy,
                    restoreDrawSurface = drawSurf,
                    restoreReadSurface = readSurf,
                    restoreContext = ctx
                )
            }
        }

        // Handle pending GPU snapshot (AI analyze or fast capture)
        val snapCb = pendingSnapshotCallback
        if (snapCb != null) {
            pendingSnapshotCallback = null
            val bmp = readPixelsToBitmap(viewWidth, viewHeight)
            mainHandler.post { snapCb(bmp) }
        }
    }

    private fun readPixelsToBitmap(width: Int, height: Int): Bitmap? {
        return try {
            val buf = ByteBuffer.allocateDirect(width * height * 4)
            buf.order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
            buf.rewind()
            val raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            raw.copyPixelsFromBuffer(buf)
            // glReadPixels is bottom-up; flip vertically to upright Android Bitmap
            val flip = android.graphics.Matrix().apply { preScale(1f, -1f) }
            val upright = Bitmap.createBitmap(raw, 0, 0, width, height, flip, true)
            raw.recycle()
            upright
        } catch (e: Exception) {
            Log.e(TAG, "readPixelsToBitmap failed", e)
            null
        }
    }

    fun release() {
        val rec = activeRecorder
        activeRecorder = null
        rec?.stop()
        queueEvent {
            previewSurface?.release()
            previewSurface = null
            surfaceTexture?.release()
            surfaceTexture = null
            if (oesTexId != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(oesTexId), 0)
                oesTexId = 0
            }
            if (program != 0) {
                GLES20.glDeleteProgram(program)
                program = 0
            }
        }
    }
}
