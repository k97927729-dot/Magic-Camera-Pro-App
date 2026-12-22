package com.example.camera.gl

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Build
import android.util.Log
import android.view.Surface
import com.example.camera.filters.RenderConfig
import com.example.camera.filters.VideoQualityOption
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "FilteredVideoRecorder"

/**
 * Hardware-accelerated H.264 + AAC MediaMuxer video recorder that shares the live camera's
 * OpenGL ES 2.0 context so all 112+ filters, beauty, portrait bokeh, auto-color, and cinematic
 * video effects are baked directly into the recorded MP4 in real time.
 *
 * Also supports Slow Motion (scaled PTS) and Time Lapse (frame skipping + accelerated PTS).
 */
class FilteredVideoRecorder(
    private val outputFile: File,
    private val videoWidth: Int,
    private val videoHeight: Int,
    private val bitRate: Int,
    private val recordAudio: Boolean,
    private val timeScale: Float,        // 1.0 = normal, 2.0/4.0 = slow-mo (stretches PTS), 0.1 = time-lapse
    private val frameSkipInterval: Int,  // 1 = every frame, N = keep 1 of N frames (time-lapse)
    private val rotationHint: Int
) {
    private var videoEncoder: MediaCodec? = null
    private var inputSurface: Surface? = null
    private var audioEncoder: MediaCodec? = null
    private var audioRecord: AudioRecord? = null
    private var muxer: MediaMuxer? = null

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var handles: UberShaderHandles? = null

    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    private var muxerStarted = false
    private val muxerLock = Any()

    private val isRecording = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private var frameCount = 0
    private var firstFrameNs = -1L
    private var lastVideoPtsUs = -1L
    private var videoEncodedFrames = 0

    private val videoBufferInfo = MediaCodec.BufferInfo()
    private var vertexBuffer: FloatBuffer? = null
    private var texBuffer: FloatBuffer? = null

    fun prepare(sharedEglContext: EGLContext) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, videoWidth, videoHeight).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, 30)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = encoder.createInputSurface()
        encoder.start()
        videoEncoder = encoder
        inputSurface = surface

        muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4).apply {
            setOrientationHint(rotationHint)
        }

        if (recordAudio) {
            setupAudioEncoder()
        }

        setupEncoderEgl(sharedEglContext, surface)

        isRecording.set(true)
        if (recordAudio && audioEncoder != null && audioRecord != null) {
            startAudioLoop()
        }
    }

    private fun setupEncoderEgl(sharedContext: EGLContext, surface: Surface) {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(eglDisplay, version, 0, version, 1)

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGLExt.EGL_RECORDABLE_ANDROID, 1,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0)
        val eglConfig = configs[0] ?: throw RuntimeException("No recordable EGLConfig found")

        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, sharedContext, ctxAttribs, 0)
        val surfAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, eglConfig, surface, surfAttribs, 0)

        vertexBuffer = makeBuffer(
            floatArrayOf(
                -1f, -1f,
                 1f, -1f,
                -1f,  1f,
                 1f,  1f
            )
        )
        texBuffer = makeBuffer(
            floatArrayOf(
                0f, 0f,
                1f, 0f,
                0f, 1f,
                1f, 1f
            )
        )
    }

    @SuppressLint("MissingPermission")
    private fun setupAudioEncoder() {
        try {
            val sampleRate = 44100
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, AudioFormat.ENCODING_PCM_16BIT)
            if (minBuf <= 0) return

            val audioFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, maxOf(minBuf * 2, 16_384))
            }
            val aEnc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            aEnc.configure(audioFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            aEnc.start()

            val aRec = AudioRecord(
                MediaRecorder.AudioSource.CAMCORDER,
                sampleRate,
                channelConfig,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuf * 2, 16_384)
            )
            if (aRec.state != AudioRecord.STATE_INITIALIZED) {
                aRec.release()
                aEnc.stop()
                aEnc.release()
                return
            }
            audioEncoder = aEnc
            audioRecord = aRec
        } catch (e: Exception) {
            Log.w(TAG, "Audio setup unavailable; continuing video-only", e)
            audioEncoder = null
            audioRecord = null
        }
    }

    private fun startAudioLoop() {
        val aEnc = audioEncoder ?: return
        val aRec = audioRecord ?: return
        audioThread = Thread {
            try {
                aRec.startRecording()
                val info = MediaCodec.BufferInfo()
                val pcmBuf = ByteArray(4096)
                val startNs = System.nanoTime()
                while (isRecording.get()) {
                    val read = aRec.read(pcmBuf, 0, pcmBuf.size)
                    if (read > 0) {
                        val inIdx = aEnc.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = aEnc.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                inBuf.clear()
                                inBuf.put(pcmBuf, 0, read)
                                val ptsUs = (System.nanoTime() - startNs) / 1000L
                                aEnc.queueInputBuffer(inIdx, 0, read, ptsUs, 0)
                            }
                        }
                    }
                    drainAudio(aEnc, info, endOfStream = false)
                }
                val endIdx = aEnc.dequeueInputBuffer(10_000L)
                if (endIdx >= 0) {
                    val ptsUs = (System.nanoTime() - startNs) / 1000L
                    aEnc.queueInputBuffer(endIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drainAudio(aEnc, info, endOfStream = true)
            } catch (e: Exception) {
                Log.w(TAG, "Audio loop ended with error", e)
            } finally {
                try { aRec.stop() } catch (_: Exception) {}
                try { aRec.release() } catch (_: Exception) {}
            }
        }.apply {
            name = "MagicCamAudio"
            start()
        }
    }

    /**
     * Called on the GLSurfaceView GL thread for each incoming camera frame.
     * Temporarily switches to the encoder's EGL surface, draws with the exact same shader,
     * swaps buffers with scaled timestamp, and restores the display surface.
     */
    fun onFrameAvailable(
        oesTexId: Int,
        texMatrix: FloatArray,
        config: RenderConfig,
        frameTimestampNs: Long,
        restoreDisplay: EGLDisplay,
        restoreDrawSurface: EGLSurface,
        restoreReadSurface: EGLSurface,
        restoreContext: EGLContext
    ) {
        if (!isRecording.get()) return
        val enc = videoEncoder ?: return

        frameCount++
        if (frameSkipInterval > 1 && (frameCount - 1) % frameSkipInterval != 0) {
            return
        }

        if (firstFrameNs < 0L) {
            firstFrameNs = frameTimestampNs
        }

        try {
            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                return
            }

            if (program == 0) {
                program = GlUtils.createProgram(ShaderPrograms.VERTEX_SHADER, ShaderPrograms.FRAGMENT_SHADER_OES)
                handles = UberShaderHandles(program)
            }

            val h = handles ?: return
            GLES20.glViewport(0, 0, videoWidth, videoHeight)
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

            GLES20.glUseProgram(program)
            GLES20.glEnableVertexAttribArray(h.aPosition)
            GLES20.glVertexAttribPointer(h.aPosition, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)
            GLES20.glEnableVertexAttribArray(h.aTexCoord)
            GLES20.glVertexAttribPointer(h.aTexCoord, 2, GLES20.GL_FLOAT, false, 0, texBuffer)

            GLES20.glUniformMatrix4fv(h.uTexMatrix, 1, false, texMatrix, 0)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
            GLES20.glUniform1i(h.uTexture, 0)

            h.applyConfig(config, videoWidth, videoHeight)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            val rawDeltaNs = (frameTimestampNs - firstFrameNs).coerceAtLeast(0L)
            val scaledPtsNs = if (frameSkipInterval > 1) {
                // Time-lapse outputs crisp 30fps playback
                (videoEncodedFrames * 33_333_333L)
            } else {
                (rawDeltaNs * timeScale.toDouble()).toLong()
            }
            val ptsUs = (scaledPtsNs / 1000L).coerceAtLeast(lastVideoPtsUs + 1L)
            lastVideoPtsUs = ptsUs
            videoEncodedFrames++

            EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, ptsUs * 1000L)
            EGL14.eglSwapBuffers(eglDisplay, eglSurface)

            drainVideo(enc, endOfStream = false)
        } catch (e: Exception) {
            Log.e(TAG, "Error encoding video frame", e)
        } finally {
            EGL14.eglMakeCurrent(restoreDisplay, restoreDrawSurface, restoreReadSurface, restoreContext)
        }
    }

    private fun drainVideo(encoder: MediaCodec, endOfStream: Boolean) {
        if (endOfStream) {
            try {
                encoder.signalEndOfInputStream()
            } catch (_: Exception) {}
        }
        var loops = 0
        while (loops < 200) {
            loops++
            val outIdx = encoder.dequeueOutputBuffer(videoBufferInfo, if (endOfStream) 10_000L else 0L)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                    if (loops > 60) return
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(muxerLock) {
                        if (videoTrackIndex == -1) {
                            videoTrackIndex = muxer?.addTrack(encoder.outputFormat) ?: -1
                            tryStartMuxerLocked()
                        }
                    }
                }
                outIdx >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outIdx)
                    if (encodedData != null && videoBufferInfo.size > 0 &&
                        (videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        synchronized(muxerLock) {
                            if (muxerStarted && videoTrackIndex >= 0) {
                                encodedData.position(videoBufferInfo.offset)
                                encodedData.limit(videoBufferInfo.offset + videoBufferInfo.size)
                                muxer?.writeSampleData(videoTrackIndex, encodedData, videoBufferInfo)
                            }
                        }
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((videoBufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        return
                    }
                }
            }
        }
    }

    private fun drainAudio(encoder: MediaCodec, info: MediaCodec.BufferInfo, endOfStream: Boolean) {
        var loops = 0
        while (loops < 60) {
            loops++
            val outIdx = encoder.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                    if (loops > 30) return
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(muxerLock) {
                        if (audioTrackIndex == -1) {
                            audioTrackIndex = muxer?.addTrack(encoder.outputFormat) ?: -1
                            tryStartMuxerLocked()
                        }
                    }
                }
                outIdx >= 0 -> {
                    val data = encoder.getOutputBuffer(outIdx)
                    if (data != null && info.size > 0 &&
                        (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        synchronized(muxerLock) {
                            if (muxerStarted && audioTrackIndex >= 0) {
                                data.position(info.offset)
                                data.limit(info.offset + info.size)
                                muxer?.writeSampleData(audioTrackIndex, data, info)
                            }
                        }
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                }
            }
        }
    }

    private fun tryStartMuxerLocked() {
        if (muxerStarted) return
        val needsAudio = recordAudio && audioEncoder != null
        val ready = videoTrackIndex >= 0 && (!needsAudio || audioTrackIndex >= 0)
        if (ready) {
            muxer?.start()
            muxerStarted = true
        }
    }

    /**
     * Stops recording cleanly and returns true if a valid non-empty MP4 was produced.
     */
    fun stop(): Boolean {
        isRecording.set(false)
        try {
            audioThread?.join(1500L)
        } catch (_: Exception) {}

        // If muxer never got audio format on a short clip, force-start with video only? Safe guard.
        synchronized(muxerLock) {
            if (!muxerStarted && videoTrackIndex >= 0) {
                try {
                    muxer?.start()
                    muxerStarted = true
                } catch (_: Exception) {}
            }
        }

        try {
            videoEncoder?.let { drainVideo(it, endOfStream = true) }
        } catch (e: Exception) {
            Log.w(TAG, "Video drain on stop warning", e)
        }

        try { videoEncoder?.stop() } catch (_: Exception) {}
        try { videoEncoder?.release() } catch (_: Exception) {}
        videoEncoder = null

        try { audioEncoder?.stop() } catch (_: Exception) {}
        try { audioEncoder?.release() } catch (_: Exception) {}
        audioEncoder = null

        try {
            if (muxerStarted) {
                muxer?.stop()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Muxer stop warning", e)
        } finally {
            try { muxer?.release() } catch (_: Exception) {}
            muxer = null
        }

        try { inputSurface?.release() } catch (_: Exception) {}
        inputSurface = null

        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            if (program != 0) {
                try {
                    EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
                    GLES20.glDeleteProgram(program)
                } catch (_: Exception) {}
                program = 0
            }
            if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
            if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
            eglSurface = EGL14.EGL_NO_SURFACE
            eglContext = EGL14.EGL_NO_CONTEXT
        }

        return outputFile.exists() && outputFile.length() > 1024L
    }

    private fun makeBuffer(array: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(array.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(array)
                position(0)
            }

    companion object {
        fun isQualitySupported(option: VideoQualityOption): Boolean {
            return try {
                val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
                codecList.codecInfos.any { info ->
                    if (!info.isEncoder) return@any false
                    if (!info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }) {
                        return@any false
                    }
                    val caps = info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC)
                    val videoCaps = caps.videoCapabilities ?: return@any false
                    videoCaps.isSizeSupported(option.width, option.height) ||
                        videoCaps.isSizeSupported(option.height, option.width)
                }
            } catch (_: Exception) {
                option != VideoQualityOption.UHD_4K
            }
        }

        fun pickPortraitDimensions(option: VideoQualityOption): Pair<Int, Int> {
            // Ensure even dimensions aligned to 16 for broad hardware H.264 compatibility
            val rawW = option.height
            val rawH = option.width
            val w = (rawW / 16) * 16
            val h = (rawH / 16) * 16
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) w to h else w to h
        }

        fun bitRateFor(option: VideoQualityOption): Int = when (option) {
            VideoQualityOption.UHD_4K -> 35_000_000
            VideoQualityOption.FHD_1080 -> 14_000_000
            VideoQualityOption.HD_720 -> 8_000_000
        }
    }
}
