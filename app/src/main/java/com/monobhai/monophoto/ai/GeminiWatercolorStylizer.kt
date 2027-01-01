package com.monobhai.monophoto.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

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
 * using Firebase AI Logic (`gemini-nano-banana-2.1`), with a smooth on-device
 * watercolor glass-wash fallback when FirebaseApp is not initialized.
 */
object GeminiWatercolorStylizer {

    private fun createModel(): GenerativeModel = Firebase.ai.generativeModel(
        modelName = "gemini-nano-banana-2.1",
        generationConfig = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        },
    )

    suspend fun stylize(context: Context, inputBitmap: Bitmap): AiWatercolorResult {
        if (!ensureFirebaseInitialized(context)) {
            Log.i(TAG, "FirebaseApp unavailable; applying on-device watercolor glass-wash filter.")
            return applyLocalWatercolorWash(inputBitmap)
        }

        return try {
            val rendered = withTimeout(WATERCOLOR_TIMEOUT_MS) {
                val response = createModel().generateContent(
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
            if (isFirebaseUninitializedError(e)) {
                Log.w(TAG, "FirebaseApp not initialized at runtime; applying on-device watercolor wash.", e)
                applyLocalWatercolorWash(inputBitmap)
            } else {
                Log.e(TAG, "AI Watercolor generation failed", e)
                AiWatercolorResult.Error(e.localizedMessage ?: "AI Watercolor failed. Please try again.")
            }
        }
    }

    /**
     * Smooth on-device watercolor painting effect with soft pigment smoothing,
     * gentle wet-edge contour definition, luminous glass color washes, and subtle paper grain.
     */
    private suspend fun applyLocalWatercolorWash(source: Bitmap): AiWatercolorResult.Success =
        withContext(Dispatchers.Default) {
            val width = source.width.coerceAtLeast(1)
            val height = source.height.coerceAtLeast(1)

            // Work on a compact working grid so smoothing feels organic and runs rapidly on device
            val maxWork = 480
            val scale = min(1f, maxWork.toFloat() / max(width, height).toFloat())
            val workW = max(2, (width * scale).toInt())
            val workH = max(2, (height * scale).toInt())

            val small = Bitmap.createScaledBitmap(source, workW, workH, true)
            val workPixels = IntArray(workW * workH)
            val tempPixels = IntArray(workW * workH)
            small.getPixels(workPixels, 0, workW, 0, 0, workW, workH)
            if (small !== source) small.recycle()

            // Pass 1: Dual separable box blur for soft wet-on-wet pigment blending
            val blurred = workPixels.copyOf()
            boxBlurPass(blurred, tempPixels, workW, workH, radius = 3)
            boxBlurPass(blurred, tempPixels, workW, workH, radius = 2)

            // Pass 2: Combine quantized watercolor pigment blooms with delicate ink-edge accents
            val outPixels = IntArray(workW * workH)
            for (y in 0 until workH) {
                val yUp = max(0, y - 1)
                val yDn = min(workH - 1, y + 1)
                for (x in 0 until workW) {
                    val idx = y * workW + x
                    val srcPx = workPixels[idx]
                    val blurPx = blurred[idx]

                    val sr = Color.red(srcPx)
                    val sg = Color.green(srcPx)
                    val sb = Color.blue(srcPx)

                    val br = Color.red(blurPx)
                    val bg = Color.green(blurPx)
                    val bb = Color.blue(blurPx)

                    // Soft pigment pooling (gentle posterization blended smoothly with wet blur)
                    val qr = ((br + 14) / 28) * 28
                    val qg = ((bg + 14) / 28) * 28
                    val qb = ((bb + 14) / 28) * 28

                    var r = (br * 0.62f + qr * 0.24f + sr * 0.14f)
                    var g = (bg * 0.62f + qg * 0.24f + sg * 0.14f)
                    var b = (bb * 0.62f + qb * 0.24f + sb * 0.14f)

                    // Subtle luminance lift so the painting feels luminous & airy like glass washes
                    val luma = 0.299f * r + 0.587f * g + 0.114f * b
                    r = luma + (r - luma) * 1.18f + 10f
                    g = luma + (g - luma) * 1.18f + 10f
                    b = luma + (b - luma) * 1.20f + 13f

                    // Delicate wet-edge darkening where adjacent pigments meet
                    val xL = max(0, x - 1)
                    val xR = min(workW - 1, x + 1)
                    val gx = abs(lumaOf(workPixels[y * workW + xR]) - lumaOf(workPixels[y * workW + xL]))
                    val gy = abs(lumaOf(workPixels[yDn * workW + x]) - lumaOf(workPixels[yUp * workW + x]))
                    val edge = ((gx + gy - 26f) / 140f).coerceIn(0f, 0.24f)
                    val edgeShade = 1f - edge

                    // Fine cotton watercolor paper grain
                    val hash = ((x * 374761393 + y * 668265263) xor 0x5BF03635) and 0xFF
                    val grain = (hash / 255f - 0.5f) * 9f

                    val fr = (r * edgeShade + grain).toInt().coerceIn(0, 255)
                    val fg = (g * edgeShade + grain).toInt().coerceIn(0, 255)
                    val fb = (b * edgeShade + grain).toInt().coerceIn(0, 255)
                    outPixels[idx] = Color.rgb(fr, fg, fb)
                }
            }

            val paintedSmall = Bitmap.createBitmap(workW, workH, Bitmap.Config.ARGB_8888)
            paintedSmall.setPixels(outPixels, 0, workW, 0, 0, workW, workH)

            val output = Bitmap.createScaledBitmap(paintedSmall, width, height, true)
                .copy(Bitmap.Config.ARGB_8888, true)
            if (paintedSmall !== output) paintedSmall.recycle()

            // Layer smooth translucent pearl/pastel liquid-glass color washes on top
            val canvas = Canvas(output)
            val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    width.toFloat(),
                    height.toFloat(),
                    intArrayOf(
                        Color.argb(34, 189, 215, 245),
                        Color.argb(18, 246, 244, 255),
                        Color.argb(32, 224, 208, 244),
                        Color.argb(26, 252, 239, 218),
                    ),
                    floatArrayOf(0f, 0.36f, 0.68f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), washPaint)

            // Gentle soft specular sheen bloom along top-left corner
            val softMatrix = ColorMatrix().apply { setSaturation(1.06f) }
            val glazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(softMatrix)
                alpha = 46
            }
            canvas.drawBitmap(output, 0f, 0f, glazePaint)

            AiWatercolorResult.Success(output)
        }

    private fun lumaOf(px: Int): Float =
        0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)

    private fun boxBlurPass(pixels: IntArray, temp: IntArray, width: Int, height: Int, radius: Int) {
        val window = radius * 2 + 1
        // Horizontal pass
        for (y in 0 until height) {
            val row = y * width
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -radius..radius) {
                val px = pixels[row + i.coerceIn(0, width - 1)]
                sr += Color.red(px)
                sg += Color.green(px)
                sb += Color.blue(px)
            }
            for (x in 0 until width) {
                temp[row + x] = Color.rgb(sr / window, sg / window, sb / window)
                val addPx = pixels[row + (x + radius + 1).coerceIn(0, width - 1)]
                val remPx = pixels[row + (x - radius).coerceIn(0, width - 1)]
                sr += Color.red(addPx) - Color.red(remPx)
                sg += Color.green(addPx) - Color.green(remPx)
                sb += Color.blue(addPx) - Color.blue(remPx)
            }
        }
        // Vertical pass
        for (x in 0 until width) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -radius..radius) {
                val px = temp[i.coerceIn(0, height - 1) * width + x]
                sr += Color.red(px)
                sg += Color.green(px)
                sb += Color.blue(px)
            }
            for (y in 0 until height) {
                pixels[y * width + x] = Color.rgb(sr / window, sg / window, sb / window)
                val addPx = temp[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                val remPx = temp[(y - radius).coerceIn(0, height - 1) * width + x]
                sr += Color.red(addPx) - Color.red(remPx)
                sg += Color.green(addPx) - Color.green(remPx)
                sb += Color.blue(addPx) - Color.blue(remPx)
            }
        }
    }
}
