package com.monobhai.monophoto.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiWatercolorStylizer"
private const val WATERCOLOR_TIMEOUT_MS = 60_000L

private const val WATERCOLOR_PROMPT =
    "Transform this photograph into a refined, luminous fine-art watercolor painting featuring " +
        "smooth translucent liquid glass color washes, soft organic pigment blooms, delicate wet-on-wet " +
        "color gradients, gentle luminous pearl highlights, and subtle cold-press cotton watercolor paper texture. " +
        "Preserve the exact subject, pose, composition, framing, and recognizable likeness of the original photo. " +
        "Do not add text, watermarks, frames, signatures, or extra objects."

sealed interface AiWatercolorResult {
    data class Success(val bitmap: Bitmap) : AiWatercolorResult
    data class Error(val message: String) : AiWatercolorResult
}

/**
 * Generates an AI-powered watercolor painting with smooth glass color washes
 * using Firebase AI Logic (`gemini-nano-banana-2.1`).
 */
object GeminiWatercolorStylizer {

    private val model: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )
    }

    suspend fun stylize(inputBitmap: Bitmap): AiWatercolorResult {
        return try {
            val rendered = withTimeout(WATERCOLOR_TIMEOUT_MS) {
                val response = model.generateContent(
                    content {
                        image(inputBitmap)
                        text(WATERCOLOR_PROMPT)
                    },
                )
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }
            if (rendered != null) {
                AiWatercolorResult.Success(rendered)
            } else {
                AiWatercolorResult.Error("No watercolor image was returned by the AI model.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Watercolor generation timed out after 60s", e)
            AiWatercolorResult.Error("AI Watercolor timed out after 60 seconds. Please try again.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI Watercolor quota exceeded", e)
            AiWatercolorResult.Error("Rate limit or quota exceeded. Please try again later.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Watercolor generation failed", e)
            AiWatercolorResult.Error(e.localizedMessage ?: "AI Watercolor failed. Please try again.")
        }
    }
}
