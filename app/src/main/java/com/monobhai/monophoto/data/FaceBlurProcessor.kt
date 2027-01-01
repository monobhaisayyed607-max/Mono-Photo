package com.monobhai.monophoto.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

enum class FaceBlurStyle(val label: String) {
    SOFT_BLUR("Soft Blur"),
    MOSAIC("Mosaic"),
    GLASS_VEIL("Glass Veil"),
}

data class DetectedFaceRegion(
    val id: Int,
    /** Normalized 0..1 coordinates relative to the oriented source photo. */
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val enabled: Boolean = true,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.01f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.01f)
}

data class FaceBlurConfig(
    val faces: List<DetectedFaceRegion>,
    val style: FaceBlurStyle = FaceBlurStyle.SOFT_BLUR,
    val strength: Float = 0.72f,
) {
    val hasActiveBlur: Boolean get() = faces.any { it.enabled }
}

/**
 * 100% on-device face detection & privacy blur processor powered by ML Kit.
 * Zero cloud uploads — faces are detected and obscured locally before sharing.
 */
object FaceBlurProcessor {

    suspend fun detectFaces(bitmap: Bitmap): List<DetectedFaceRegion> = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return@withContext emptyList()
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_NONE)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .setMinFaceSize(0.07f)
            .build()

        val detector = FaceDetection.getClient(options)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()

        try {
            val faces = suspendCancellableCoroutine<List<DetectedFaceRegion>> { cont ->
                detector.process(inputImage)
                    .addOnSuccessListener { detected ->
                        val mapped = detected.mapIndexedNotNull { idx, face ->
                            val box = face.boundingBox
                            // Add generous padding so foreheads, chins, and ears stay covered
                            val padX = box.width() * 0.14f
                            val padY = box.height() * 0.18f
                            val l = ((box.left - padX) / w).coerceIn(0f, 0.98f)
                            val t = ((box.top - padY) / h).coerceIn(0f, 0.98f)
                            val r = ((box.right + padX) / w).coerceIn(l + 0.02f, 1f)
                            val b = ((box.bottom + padY) / h).coerceIn(t + 0.02f, 1f)
                            DetectedFaceRegion(
                                id = idx,
                                left = l,
                                top = t,
                                right = r,
                                bottom = b,
                                enabled = true,
                            )
                        }.sortedBy { it.left }
                        if (cont.isActive) cont.resume(mapped)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(emptyList())
                    }
            }
            faces
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        } finally {
            detector.close()
        }
    }

    /**
     * Renders a new bitmap with every enabled face region obscured using the selected
     * privacy style and strength (`0.25f..1.0f`).
     */
    fun applyFaceBlur(source: Bitmap, config: FaceBlurConfig): Bitmap {
        if (source.isRecycled) return source
        val activeFaces = config.faces.filter { it.enabled }
        if (activeFaces.isEmpty()) return source

        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val w = result.width.toFloat()
        val h = result.height.toFloat()
        val clampedStrength = config.strength.coerceIn(0.25f, 1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        activeFaces.forEach { face ->
            val left = (face.left * w).roundToInt().coerceIn(0, result.width - 1)
            val top = (face.top * h).roundToInt().coerceIn(0, result.height - 1)
            val right = (face.right * w).roundToInt().coerceIn(left + 1, result.width)
            val bottom = (face.bottom * h).roundToInt().coerceIn(top + 1, result.height)
            val regionW = right - left
            val regionH = bottom - top
            if (regionW < 4 || regionH < 4) return@forEach

            val crop = Bitmap.createBitmap(source, left, top, regionW, regionH)
            val ovalRect = RectF(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
            val clipPath = Path().apply { addOval(ovalRect, Path.Direction.CW) }

            val obscured = when (config.style) {
                FaceBlurStyle.SOFT_BLUR -> createSoftBlurPatch(crop, clampedStrength)
                FaceBlurStyle.MOSAIC -> createMosaicPatch(crop, clampedStrength)
                FaceBlurStyle.GLASS_VEIL -> createSoftBlurPatch(crop, clampedStrength.coerceAtLeast(0.65f))
            }
            if (obscured !== crop) crop.recycle()

            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(obscured, null, ovalRect, paint)
            if (config.style == FaceBlurStyle.GLASS_VEIL) {
                val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        ovalRect.left,
                        ovalRect.top,
                        ovalRect.right,
                        ovalRect.bottom,
                        intArrayOf(
                            Color.argb((125 * clampedStrength).roundToInt().coerceIn(60, 175), 240, 245, 255),
                            Color.argb((85 * clampedStrength).roundToInt().coerceIn(45, 130), 196, 210, 232),
                        ),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawOval(ovalRect, veilPaint)
            }
            canvas.restore()

            if (config.style == FaceBlurStyle.GLASS_VEIL) {
                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = max(1.5f, minOf(regionW, regionH) * 0.015f)
                    shader = LinearGradient(
                        ovalRect.left,
                        ovalRect.top,
                        ovalRect.right,
                        ovalRect.bottom,
                        Color.argb(175, 255, 255, 255),
                        Color.argb(55, 218, 230, 248),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawOval(ovalRect, rimPaint)
            }

            obscured.recycle()
        }
        return result
    }

    /**
     * Multi-pass downscale/upscale bilinear blur for silky, artifact-free face anonymization
     * across every Android version (API 24–37+).
     */
    private fun createSoftBlurPatch(crop: Bitmap, strength: Float): Bitmap {
        val factor = (6f + strength * 22f).coerceIn(6f, 30f)
        val tinyW = max(3, (crop.width / factor).roundToInt())
        val tinyH = max(3, (crop.height / factor).roundToInt())
        val pass1 = Bitmap.createScaledBitmap(crop, tinyW, tinyH, true)
        val midW = max(6, (crop.width / (factor * 0.45f)).roundToInt())
        val midH = max(6, (crop.height / (factor * 0.45f)).roundToInt())
        val pass2 = Bitmap.createScaledBitmap(pass1, midW, midH, true)
        if (pass1 !== pass2) pass1.recycle()
        val finalPatch = Bitmap.createScaledBitmap(pass2, crop.width, crop.height, true)
        if (pass2 !== finalPatch) pass2.recycle()
        return finalPatch
    }

    /**
     * Crisp block-pixelated mosaic anonymizer scaled cleanly to face size and strength.
     */
    private fun createMosaicPatch(crop: Bitmap, strength: Float): Bitmap {
        val cellsAcross = (14f - strength * 8.5f).roundToInt().coerceIn(5, 14)
        val aspect = crop.height.toFloat() / crop.width.toFloat().coerceAtLeast(1f)
        val cellsDown = max(4, (cellsAcross * aspect).roundToInt())
        val tiny = Bitmap.createScaledBitmap(crop, cellsAcross, cellsDown, true)
        val mosaic = Bitmap.createScaledBitmap(tiny, crop.width, crop.height, false)
        if (tiny !== mosaic) tiny.recycle()
        return mosaic
    }

    /**
     * Saves a temporary JPEG to `cacheDir/privacy_shares/` and opens the native Android
     * Share Sheet via `FileProvider` so users can share a privacy-blurred photo instantly.
     */
    suspend fun shareBlurredCopy(context: Context, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "privacy_shares").apply { mkdirs() }
            // Prune stale temp files older than 24 hours
            val cutoff = System.currentTimeMillis() - 86_400_000L
            dir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoff) file.delete()
            }
            val outFile = File(dir, "MonoPhoto_Private_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                    return@withContext null
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share Private Photo"))
            }
            uri
        } catch (_: Exception) {
            null
        }
    }
}
