package com.monobhai.monophoto.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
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
import com.monobhai.monophoto.data.PhotoEditState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private const val TAG = "GeminiPhotoEnhancer"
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
    "deadline exceeded",
)

sealed interface AiEnhanceResult {
    data class Success(
        val brightness: Float,
        val contrast: Float,
        val saturation: Float,
        val warmth: Float,
        val tint: Float,
        val summary: String,
    ) : AiEnhanceResult

    data class Error(val message: String) : AiEnhanceResult
}

object GeminiPhotoEnhancer {

    private val enhanceSchema = Schema.obj(
        properties = mapOf(
            "brightness" to Schema.double(
                description = "Recommended brightness offset between -45.0 and 45.0. 0.0 means unchanged.",
            ),
            "contrast" to Schema.double(
                description = "Recommended contrast multiplier between 0.80 and 1.45. 1.0 means unchanged.",
            ),
            "saturation" to Schema.double(
                description = "Recommended saturation multiplier between 0.80 and 1.45. 1.0 means unchanged.",
            ),
            "warmth" to Schema.double(
                description = "Recommended color temperature balance between -35.0 (cooler) and 35.0 (warmer). 0.0 means neutral.",
            ),
            "tint" to Schema.double(
                description = "Recommended green-magenta tint balance between -25.0 (greener) and 25.0 (more magenta). 0.0 means neutral.",
            ),
            "summary" to Schema.string(
                description = "Short 6-to-12-word summary describing the lighting, contrast, and color improvements made.",
            ),
        ),
    )

    private val systemPrompt = content {
        text(
            "You are a professional photo colorist. Inspect the photo's exposure, shadow detail, " +
                "highlight roll-off, dynamic contrast, saturation, and white balance. " +
                "Return subtle, natural, editorial-grade numeric adjustments that enhance the image " +
                "without clipping highlights, crushing shadows, or oversaturating skin tones.",
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = enhanceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createPrimaryModel(): GenerativeModel = Firebase.ai.generativeModel(
        modelName = "gemini-4-hydrogen",
        generationConfig = buildConfig(ThinkingLevel.LOW),
        systemInstruction = systemPrompt,
    )

    private fun createFallbackModel(): GenerativeModel = Firebase.ai.generativeModel(
        modelName = "gemini-3.5-flash-lite",
        generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        systemInstruction = systemPrompt,
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(createPrimaryModel()) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(createFallbackModel()) }
    }

    suspend fun analyzePhoto(context: Context, bitmap: Bitmap): AiEnhanceResult {
        if (!ensureFirebaseInitialized(context)) {
            Log.i(TAG, "FirebaseApp unavailable; applying on-device histogram auto-enhance.")
            return analyzeLocally(bitmap)
        }

        return try {
            val prompt = content {
                image(bitmap)
                text(
                    "Analyze this photograph's lighting, exposure, contrast, saturation, and white balance. " +
                        "Provide balanced one-tap auto-enhance adjustments as JSON.",
                )
            }

            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return AiEnhanceResult.Error("Gemini returned an empty response. Please try again.")
            }

            val json = JSONObject(rawJson)
            val brightness = json.getDouble("brightness").toFloat().coerceIn(-45f, 45f)
            val contrast = json.getDouble("contrast").toFloat().coerceIn(0.80f, 1.45f)
            val saturation = json.getDouble("saturation").toFloat().coerceIn(0.80f, 1.45f)
            val warmth = json.getDouble("warmth").toFloat().coerceIn(-35f, 35f)
            val tint = json.getDouble("tint").toFloat().coerceIn(-25f, 25f)
            val summary = json.optString("summary", "Balanced lighting, contrast, and color tone.")
                .trim()
                .ifEmpty { "Balanced lighting, contrast, and color tone." }

            AiEnhanceResult.Success(
                brightness = brightness,
                contrast = contrast,
                saturation = saturation,
                warmth = warmth,
                tint = tint,
                summary = summary,
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Enhance timed out after fallback attempt", e)
            AiEnhanceResult.Error("AI Enhance timed out. Please check your connection and try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isFirebaseUninitializedError(e)) {
                Log.w(TAG, "FirebaseApp not initialized at runtime; using on-device auto-enhance.", e)
                analyzeLocally(bitmap)
            } else {
                Log.e(TAG, "AI Enhance failed", e)
                AiEnhanceResult.Error(e.localizedMessage ?: "AI Enhance failed. Please try again.")
            }
        }
    }

    /**
     * Real on-device histogram analysis fallback when FirebaseApp is not initialized.
     * Computes exposure, dynamic contrast, saturation, and white-balance corrections directly from pixel stats.
     */
    private suspend fun analyzeLocally(bitmap: Bitmap): AiEnhanceResult.Success = withContext(Dispatchers.Default) {
        val w = bitmap.width
        val h = bitmap.height
        val step = max(1, min(w, h) / 64)

        var count = 0L
        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var sumLuma = 0.0
        var sumLumaSq = 0.0
        var sumSat = 0.0

        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val px = bitmap.getPixel(x, y)
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val luma = 0.299 * r + 0.587 * g + 0.114 * b
                val mx = max(r, max(g, b)).toDouble()
                val mn = min(r, min(g, b)).toDouble()
                val sat = if (mx > 1.0) (mx - mn) / mx else 0.0

                sumR += r
                sumG += g
                sumB += b
                sumLuma += luma
                sumLumaSq += luma * luma
                sumSat += sat
                count++
                x += step
            }
            y += step
        }

        if (count == 0L) {
            return@withContext AiEnhanceResult.Success(
                brightness = 6f,
                contrast = 1.08f,
                saturation = 1.08f,
                warmth = 0f,
                tint = 0f,
                summary = "On-device auto-balanced exposure and crisp tone.",
            )
        }

        val meanR = sumR / count
        val meanG = sumG / count
        val meanB = sumB / count
        val meanLuma = sumLuma / count
        val variance = (sumLumaSq / count - meanLuma * meanLuma).coerceAtLeast(0.0)
        val stdLuma = sqrt(variance)
        val meanSat = sumSat / count

        // Target balanced luminance near ~130 without washing out bright shots or crushing moody scenes
        val brightness = (((130.0 - meanLuma) * 0.36).toFloat()).coerceIn(-20f, 24f)

        // Gently boost dynamic contrast for flat/hazy photos, relax slightly if already punchy
        val contrast = when {
            stdLuma < 42.0 -> 1.18f
            stdLuma < 56.0 -> 1.12f
            stdLuma < 72.0 -> 1.06f
            stdLuma > 88.0 -> 0.96f
            else -> 1.04f
        }

        // Lift muted colors gently without oversaturating vibrant scenes
        val saturation = when {
            meanSat < 0.16 -> 1.18f
            meanSat < 0.28 -> 1.12f
            meanSat < 0.42 -> 1.06f
            meanSat > 0.62 -> 0.95f
            else -> 1.04f
        }

        // Subtle grey-world white balance correction
        val warmth = (((meanB - meanR) * 0.22).toFloat()).coerceIn(-12f, 12f)
        val avgRB = (meanR + meanB) * 0.5
        val tint = (((meanG - avgRB) * 0.18).toFloat()).coerceIn(-8f, 8f)

        val parts = mutableListOf<String>()
        if (brightness >= 5f) parts.add("brightened shadows")
        else if (brightness <= -5f) parts.add("balanced highlights")
        if (contrast >= 1.08f) parts.add("crisp contrast")
        if (saturation >= 1.08f) parts.add("richer color")
        val summary = if (parts.isEmpty()) {
            "On-device fine-tuned exposure, balance, and tone."
        } else {
            "On-device ${parts.joinToString(", ")}."
        }

        AiEnhanceResult.Success(
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            warmth = warmth,
            tint = tint,
            summary = summary,
        )
    }

    fun applyToState(base: PhotoEditState, result: AiEnhanceResult.Success): PhotoEditState {
        return base.copy(
            brightness = result.brightness,
            contrast = result.contrast,
            saturation = result.saturation,
            warmth = result.warmth,
            tint = result.tint,
        )
    }
}
