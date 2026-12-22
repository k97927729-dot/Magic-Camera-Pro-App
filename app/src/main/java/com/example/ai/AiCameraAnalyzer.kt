package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.camera.filters.CameraMode
import com.example.camera.filters.ColorAdjustParams
import com.example.camera.filters.FilterCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCameraAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiSceneRecommendation(
    val sceneLabel: String,
    val recommendedFilterId: String,
    val recommendedFilterName: String,
    val recommendedMode: CameraMode,
    val beautySmoothness: Float,
    val portraitEnabled: Boolean,
    val apertureFStop: Float,
    val colorAdjust: ColorAdjustParams,
    val tip: String
)

sealed interface AiAdvisorUiState {
    data object Idle : AiAdvisorUiState
    data object Analyzing : AiAdvisorUiState
    data class Ready(val recommendation: AiSceneRecommendation) : AiAdvisorUiState
    data class Error(val message: String) : AiAdvisorUiState
}

/**
 * Gemini-powered AI Scene & Auto-Color Advisor using Firebase AI Logic + App Check.
 * Analyzes a downscaled live viewfinder frame and returns a structured JSON recipe
 * selecting the optimal GPU filter, shooting mode, beauty/bokeh levels, and color grade.
 */
class AiCameraAnalyzer {

    private val sceneSchema = Schema.obj(
        properties = mapOf(
            "sceneLabel" to Schema.string(description = "Short 2-4 word scene description, e.g. Golden Hour Portrait"),
            "recommendedFilterId" to Schema.string(description = "Exact filter ID from the provided catalog"),
            "recommendedMode" to Schema.enumeration(
                values = listOf("PHOTO", "PORTRAIT", "NIGHT", "HDR", "VIDEO"),
                description = "Best camera shooting mode for this scene"
            ),
            "beautySmoothness" to Schema.double(description = "Recommended live beauty smoothness 0.0 to 0.7"),
            "portraitEnabled" to Schema.boolean(description = "True if a human or pet subject benefits from bokeh"),
            "apertureFStop" to Schema.double(description = "Simulated aperture between 1.4 and 11.0"),
            "exposure" to Schema.double(description = "Exposure offset between -0.5 and 0.5"),
            "contrast" to Schema.double(description = "Contrast offset between -0.25 and 0.35"),
            "saturation" to Schema.double(description = "Saturation offset between -0.35 and 0.35"),
            "temperature" to Schema.double(description = "Color temperature offset between -0.4 and 0.4"),
            "tint" to Schema.double(description = "Green-magenta tint offset between -0.25 and 0.25"),
            "shadows" to Schema.double(description = "Shadow lift offset between -0.2 and 0.4"),
            "highlights" to Schema.double(description = "Highlight recovery offset between -0.35 and 0.2"),
            "vibrance" to Schema.double(description = "Vibrance offset between -0.2 and 0.45"),
            "tip" to Schema.string(description = "One concise pro photography framing or lighting tip (max 14 words)")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sceneSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level)
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency snappy.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeFrame(frame: Bitmap): Result<AiSceneRecommendation> {
        // Ensure compact inline bitmap (< 20MB, fast prefill)
        val scaled = scaleBitmapForAi(frame, maxEdge = 640)
        val prompt = content {
            image(scaled)
            text(
                """
                You are a master cinematographer & colorist inside Magic Camera Pro.
                Analyze this live viewfinder frame and recommend the single best GPU camera filter,
                mode, live beauty/portrait settings, and subtle color-correction recipe.
                Pick recommendedFilterId ONLY from this exact list:
                ${FilterCatalog.AI_FILTER_MENU_SUMMARY}
                Keep numeric adjustments tasteful and realistic for photography.
                """.trimIndent()
            )
        }

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty analysis."))
            }

            val json = JSONObject(jsonString)
            val rawFilterId = json.optString("recommendedFilterId", "original")
            val filter = FilterCatalog.findById(rawFilterId)
            val modeStr = json.optString("recommendedMode", "PHOTO")
            val mode = when (modeStr) {
                "PORTRAIT" -> CameraMode.PORTRAIT
                "NIGHT" -> CameraMode.NIGHT
                "HDR" -> CameraMode.HDR
                "VIDEO" -> CameraMode.VIDEO
                else -> CameraMode.PHOTO
            }

            Result.success(
                AiSceneRecommendation(
                    sceneLabel = json.optString("sceneLabel", "Smart Scene"),
                    recommendedFilterId = filter.id,
                    recommendedFilterName = filter.name,
                    recommendedMode = mode,
                    beautySmoothness = json.optDouble("beautySmoothness", 0.0).toFloat().coerceIn(0f, 0.7f),
                    portraitEnabled = json.optBoolean("portraitEnabled", false),
                    apertureFStop = json.optDouble("apertureFStop", 2.8).toFloat().coerceIn(1.4f, 11.0f),
                    colorAdjust = ColorAdjustParams(
                        exposure = json.optDouble("exposure", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
                        contrast = json.optDouble("contrast", 0.0).toFloat().coerceIn(-0.25f, 0.35f),
                        saturation = json.optDouble("saturation", 0.0).toFloat().coerceIn(-0.35f, 0.35f),
                        temperature = json.optDouble("temperature", 0.0).toFloat().coerceIn(-0.4f, 0.4f),
                        tint = json.optDouble("tint", 0.0).toFloat().coerceIn(-0.25f, 0.25f),
                        shadows = json.optDouble("shadows", 0.0).toFloat().coerceIn(-0.2f, 0.4f),
                        highlights = json.optDouble("highlights", 0.0).toFloat().coerceIn(-0.35f, 0.2f),
                        vibrance = json.optDouble("vibrance", 0.0).toFloat().coerceIn(-0.2f, 0.45f)
                    ),
                    tip = json.optString("tip", "Steady the frame and tap your subject to lock focus.")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI scene analysis timed out", e)
            Result.failure(Exception("AI scene analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI scene analysis failed", e)
            Result.failure(e)
        } finally {
            if (scaled !== frame) {
                scaled.recycle()
            }
        }
    }

    private fun scaleBitmapForAi(src: Bitmap, maxEdge: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
