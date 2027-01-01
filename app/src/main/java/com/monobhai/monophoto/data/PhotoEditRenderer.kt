package com.monobhai.monophoto.data

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoEditRenderer {

    /**
     * Builds the exact 4x5 ColorMatrix combining filter preset, brightness, contrast,
     * and saturation so live Compose preview and exported JPEG match cleanly.
     */
    fun buildAndroidColorMatrix(state: PhotoEditState): ColorMatrix {
        val matrix = ColorMatrix()

        // Base filter preset
        when (state.filter) {
            PhotoFilter.ORIGINAL -> Unit
            PhotoFilter.VIVID -> {
                val sat = ColorMatrix().apply { setSaturation(1.38f) }
                val boost = ColorMatrix(
                    floatArrayOf(
                        1.08f, 0f, 0f, 0f, 6f,
                        0f, 1.06f, 0f, 0f, 4f,
                        0f, 0f, 1.10f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(sat)
                matrix.postConcat(boost)
            }
            PhotoFilter.MONO -> {
                val bw = ColorMatrix().apply { setSaturation(0f) }
                val punch = ColorMatrix(
                    floatArrayOf(
                        1.14f, 0f, 0f, 0f, -12f,
                        0f, 1.14f, 0f, 0f, -12f,
                        0f, 0f, 1.14f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(bw)
                matrix.postConcat(punch)
            }
            PhotoFilter.WARM -> {
                val warm = ColorMatrix(
                    floatArrayOf(
                        1.12f, 0f, 0f, 0f, 14f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 0.86f, 0f, -10f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(warm)
            }
            PhotoFilter.COOL -> {
                val cool = ColorMatrix(
                    floatArrayOf(
                        0.88f, 0f, 0f, 0f, -8f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 1.16f, 0f, 14f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(cool)
            }
            PhotoFilter.VINTAGE -> {
                // Soft faded analog film: muted saturation, lifted warm shadows, subtle sepia cross-tone
                val fadeSat = ColorMatrix().apply { setSaturation(0.76f) }
                val analog = ColorMatrix(
                    floatArrayOf(
                        1.02f, 0.10f, 0.04f, 0f, 16f,
                        0.04f, 0.96f, 0.06f, 0f, 10f,
                        0.02f, 0.06f, 0.80f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(fadeSat)
                matrix.postConcat(analog)
            }
            PhotoFilter.CINEMATIC -> {
                // Teal-and-amber movie grade: balanced saturation, crisp contrast, subtle warm/cool split
                val filmSat = ColorMatrix().apply { setSaturation(0.92f) }
                val grade = ColorMatrix(
                    floatArrayOf(
                        1.14f, 0.04f, -0.04f, 0f, -6f,
                        0.02f, 1.04f, 0.04f, 0f, -8f,
                        -0.06f, 0.08f, 1.10f, 0f, 6f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                matrix.postConcat(filmSat)
                matrix.postConcat(grade)
            }
        }

        // Saturation slider
        if (state.saturation != 1f) {
            val sat = ColorMatrix().apply { setSaturation(state.saturation.coerceIn(0f, 2f)) }
            matrix.postConcat(sat)
        }

        // Contrast & Brightness sliders
        val c = state.contrast.coerceIn(0.4f, 2.0f)
        val t = (-0.5f * c + 0.5f) * 255f + state.brightness * 1.4f
        val bc = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        matrix.postConcat(bc)

        // Color Balance: Warmth (cool <-> warm) & Tint (green <-> magenta)
        if (state.warmth != 0f || state.tint != 0f) {
            val w = state.warmth.coerceIn(-50f, 50f) / 50f
            val ti = state.tint.coerceIn(-50f, 50f) / 50f
            val rScale = (1f + w * 0.14f + ti * 0.08f).coerceIn(0.75f, 1.30f)
            val gScale = (1f - ti * 0.12f).coerceIn(0.75f, 1.30f)
            val bScale = (1f - w * 0.14f + ti * 0.08f).coerceIn(0.75f, 1.30f)
            val rOff = w * 14f + ti * 6f
            val gOff = -ti * 8f
            val bOff = -w * 14f + ti * 6f
            val wb = ColorMatrix(
                floatArrayOf(
                    rScale, 0f, 0f, 0f, rOff,
                    0f, gScale, 0f, 0f, gOff,
                    0f, 0f, bScale, 0f, bOff,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            matrix.postConcat(wb)
        }

        return matrix
    }

    fun buildComposeColorMatrix(state: PhotoEditState): androidx.compose.ui.graphics.ColorMatrix {
        return androidx.compose.ui.graphics.ColorMatrix(buildAndroidColorMatrix(state).array)
    }

    suspend fun decodeOrientedSampledBitmap(
        context: Context,
        uri: Uri,
        maxDim: Int = 768,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            decodeOrientedBitmap(context.contentResolver, uri, maxDim)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveEditedPhoto(
        context: Context,
        item: MediaItem,
        state: PhotoEditState,
        choice: SaveChoice,
        skipWriteConsentRequest: Boolean = false,
        baseBitmapOverride: Bitmap? = null,
        faceBlurConfig: FaceBlurConfig? = null,
    ): EditorSaveResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        try {
            val rawBase = baseBitmapOverride
                ?: decodeOrientedBitmap(resolver, item.uri, maxDim = 2560)
                ?: return@withContext EditorSaveResult.Failure("Unable to decode image.")
            val blurredBase = if (faceBlurConfig != null && faceBlurConfig.hasActiveBlur) {
                FaceBlurProcessor.applyFaceBlur(rawBase, faceBlurConfig)
            } else {
                rawBase
            }
            if (baseBitmapOverride == null && blurredBase !== rawBase) {
                rawBase.recycle()
            }
            val transformed = applyTransformsAndColor(blurredBase, state)
            if (blurredBase !== rawBase && transformed !== blurredBase) {
                blurredBase.recycle()
            } else if (baseBitmapOverride == null && transformed !== blurredBase) {
                blurredBase.recycle()
            }

            if (choice == SaveChoice.OVERWRITE && !item.isReadOnly) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !skipWriteConsentRequest) {
                        val pending = MediaStore.createWriteRequest(resolver, listOf(item.uri))
                        transformed.recycle()
                        return@withContext EditorSaveResult.NeedsWriteConsent(
                            intentSender = pending.intentSender,
                            item = item,
                            state = state,
                        )
                    }
                    resolver.openOutputStream(item.uri, "rwt")?.use { out ->
                        if (!transformed.compress(Bitmap.CompressFormat.JPEG, 94, out)) {
                            throw IOException("JPEG encoding failed.")
                        }
                    } ?: throw IOException("Cannot open output stream.")
                    transformed.recycle()
                    return@withContext EditorSaveResult.SuccessOverwrite(item.uri)
                } catch (e: SecurityException) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException && !skipWriteConsentRequest) {
                        transformed.recycle()
                        return@withContext EditorSaveResult.NeedsWriteConsent(
                            intentSender = e.userAction.actionIntent.intentSender,
                            item = item,
                            state = state,
                        )
                    }
                    // Fall back to saving a new copy below if overwrite isn't permitted
                    val copyUri = writeNewCopy(resolver, transformed)
                    transformed.recycle()
                    return@withContext if (copyUri != null) {
                        EditorSaveResult.SuccessCopy(copyUri, readOnlyFallback = true)
                    } else {
                        EditorSaveResult.Failure("Could not save edited photo.")
                    }
                }
            }

            val copyUri = writeNewCopy(resolver, transformed)
            transformed.recycle()
            if (copyUri != null) {
                EditorSaveResult.SuccessCopy(
                    uri = copyUri,
                    readOnlyFallback = (choice == SaveChoice.OVERWRITE && item.isReadOnly),
                )
            } else {
                EditorSaveResult.Failure("Could not create edited copy.")
            }
        } catch (e: Exception) {
            EditorSaveResult.Failure(e.message ?: "Failed to export edited photo.")
        }
    }

    private fun writeNewCopy(resolver: ContentResolver, bitmap: Bitmap): Uri? {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "MonoPhoto_$stamp.jpg"
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Mono Photo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val targetUri = resolver.insert(collection, values) ?: return null
        return try {
            resolver.openOutputStream(targetUri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)) {
                    throw IOException("JPEG compress returned false")
                }
            } ?: throw IOException("Failed to open output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(targetUri, done, null, null)
            }
            targetUri
        } catch (_: Exception) {
            try { resolver.delete(targetUri, null, null) } catch (_: Exception) {}
            null
        }
    }

    private fun decodeOrientedBitmap(resolver: ContentResolver, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return null

        val exifOrientation = try {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return raw
        }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }

    private fun applyTransformsAndColor(source: Bitmap, state: PhotoEditState): Bitmap {
        // 1. Rotate / flip
        val transform = Matrix().apply {
            if (state.flipHorizontal) {
                postScale(-1f, 1f)
            }
            if (state.rotationDegrees != 0) {
                postRotate(state.rotationDegrees.toFloat())
            }
        }
        val oriented = if (state.flipHorizontal || state.rotationDegrees != 0) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, transform, true)
        } else {
            source
        }

        // 2. Crop normalized bounds
        val b = state.cropBounds
        val cropX = (b.left.coerceIn(0f, 0.9f) * oriented.width).toInt()
        val cropY = (b.top.coerceIn(0f, 0.9f) * oriented.height).toInt()
        val cropW = (b.width.coerceIn(0.1f, 1f) * oriented.width).toInt().coerceAtMost(oriented.width - cropX).coerceAtLeast(1)
        val cropH = (b.height.coerceIn(0.1f, 1f) * oriented.height).toInt().coerceAtMost(oriented.height - cropY).coerceAtLeast(1)

        val cropped = if (!b.isFull) {
            Bitmap.createBitmap(oriented, cropX, cropY, cropW, cropH)
        } else {
            oriented
        }
        if (oriented !== source && oriented !== cropped) {
            oriented.recycle()
        }

        // 3. Apply ColorMatrix
        val result = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(state))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped !== source && cropped !== result) {
            cropped.recycle()
        }
        return result
    }
}
