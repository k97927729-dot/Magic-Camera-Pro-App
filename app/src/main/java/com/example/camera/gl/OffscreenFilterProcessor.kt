package com.example.camera.gl

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils as AndroidGLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.camera.filters.RenderConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

private const val TAG = "OffscreenFilterProc"

/**
 * Applies the exact same GLSL ES 2.0 uber-shader to full-resolution captured photos
 * on an offscreen EGL pbuffer surface so saved gallery JPEGs match the live preview 100%.
 */
object OffscreenFilterProcessor {

    private val QUAD_COORDS = floatArrayOf(
        -1f, -1f,
         1f, -1f,
        -1f,  1f,
         1f,  1f
    )

    // Flip V for glReadPixels -> Android Bitmap row ordering
    private val TEX_COORDS = floatArrayOf(
        0f, 0f,
        1f, 0f,
        0f, 1f,
        1f, 1f
    )

    fun applyFilter(source: Bitmap, config: RenderConfig): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return source

        var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        var texId = 0
        var program = 0

        try {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return source

            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return source

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0)
            val eglConfig = configs[0] ?: return source

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, eglConfig, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) return source

            val surfAttribs = intArrayOf(
                EGL14.EGL_WIDTH, width,
                EGL14.EGL_HEIGHT, height,
                EGL14.EGL_NONE
            )
            eglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, eglConfig, surfAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) return source

            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) return source

            program = GlUtils.createProgram(ShaderPrograms.VERTEX_SHADER, ShaderPrograms.FRAGMENT_SHADER_2D)
            val handles = UberShaderHandles(program)

            texId = GlUtils.create2DTexture()
            AndroidGLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, source, 0)

            GLES20.glViewport(0, 0, width, height)
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

            GLES20.glUseProgram(program)

            val vertexBuffer = floatBuffer(QUAD_COORDS)
            val texBuffer = floatBuffer(TEX_COORDS)

            GLES20.glEnableVertexAttribArray(handles.aPosition)
            GLES20.glVertexAttribPointer(handles.aPosition, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

            GLES20.glEnableVertexAttribArray(handles.aTexCoord)
            GLES20.glVertexAttribPointer(handles.aTexCoord, 2, GLES20.GL_FLOAT, false, 0, texBuffer)

            val identity = FloatArray(16)
            Matrix.setIdentityM(identity, 0)
            GLES20.glUniformMatrix4fv(handles.uTexMatrix, 1, false, identity, 0)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(handles.uTexture, 0)

            handles.applyConfig(config, width, height)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glFinish()

            val pixelBuffer = ByteBuffer.allocateDirect(width * height * 4)
            pixelBuffer.order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixelBuffer)
            pixelBuffer.rewind()

            val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            output.copyPixelsFromBuffer(pixelBuffer)
            return output
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply offscreen GPU filter", e)
            return source
        } finally {
            if (texId != 0) {
                GLES20.glDeleteTextures(1, intArrayOf(texId), 0)
            }
            if (program != 0) {
                GLES20.glDeleteProgram(program)
            }
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglReleaseThread()
                EGL14.eglTerminate(eglDisplay)
            }
        }
    }

    private fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}
