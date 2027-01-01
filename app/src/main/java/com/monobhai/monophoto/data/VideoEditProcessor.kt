package com.monobhai.monophoto.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class VideoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    VIVID("Vivid"),
    MONO("Mono"),
    VINTAGE("Vintage"),
    CINEMATIC("Cinematic"),
}

@Immutable
data class VideoEditState(
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val filter: VideoFilterPreset = VideoFilterPreset.ORIGINAL,
    val brightness: Float = 0f,     // -80f .. 80f
    val contrast: Float = 1f,       // 0.5f .. 1.8f
    val saturation: Float = 1f,     // 0f .. 2f
    val volume: Float = 1f,         // 0f .. 1f
    val isMuted: Boolean = false,
    val isBoomerang: Boolean = false,
) {
    val effectiveVolume: Float
        get() = if (isMuted) 0f else volume.coerceIn(0f, 1f)

    val safeTrimEndMs: Long
        get() = if (trimEndMs > trimStartMs) trimEndMs else durationMs.coerceAtLeast(trimStartMs)

    val trimmedDurationMs: Long
        get() = (safeTrimEndMs - trimStartMs).coerceAtLeast(0L)

    val hasTrimChange: Boolean
        get() = durationMs > 0L && (trimStartMs > 200L || safeTrimEndMs < durationMs - 200L)

    val hasColorChanges: Boolean
        get() = filter != VideoFilterPreset.ORIGINAL ||
            abs(brightness) > 1f ||
            abs(contrast - 1f) > 0.02f ||
            abs(saturation - 1f) > 0.02f

    val hasAnyChanges: Boolean
        get() = hasTrimChange ||
            hasColorChanges ||
            abs(speed - 1f) > 0.02f ||
            isMuted ||
            volume < 0.98f ||
            isBoomerang

    fun toPhotoEditState(): PhotoEditState = PhotoEditState(
        filter = when (filter) {
            VideoFilterPreset.ORIGINAL -> PhotoFilter.ORIGINAL
            VideoFilterPreset.VIVID -> PhotoFilter.VIVID
            VideoFilterPreset.MONO -> PhotoFilter.MONO
            VideoFilterPreset.VINTAGE -> PhotoFilter.VINTAGE
            VideoFilterPreset.CINEMATIC -> PhotoFilter.CINEMATIC
        },
        brightness = brightness,
        contrast = contrast,
        saturation = saturation,
    )
}

sealed interface VideoExportResult {
    data class Success(
        val savedUri: Uri,
        val note: String? = null,
    ) : VideoExportResult

    data class Failure(val message: String) : VideoExportResult
}

object VideoEditProcessor {

    private const val MIN_TRIM_MS = 500L

    fun buildAndroidColorMatrix(state: VideoEditState): ColorMatrix =
        PhotoEditRenderer.buildAndroidColorMatrix(state.toPhotoEditState())

    fun buildComposeColorMatrix(state: VideoEditState): androidx.compose.ui.graphics.ColorMatrix =
        PhotoEditRenderer.buildComposeColorMatrix(state.toPhotoEditState())

    fun applyColorToBitmap(source: Bitmap, state: VideoEditState): Bitmap {
        if (!state.hasColorChanges) return source
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(state))
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    /**
     * Reads video duration in milliseconds using MediaMetadataRetriever.
     */
    suspend fun readDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Extracts evenly spaced thumbnail frames for the trim filmstrip timeline.
     */
    suspend fun extractTimelineFrames(
        context: Context,
        uri: Uri,
        frameCount: Int = 8,
        targetHeightPx: Int = 120,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: return@withContext emptyList()
            if (durationMs <= 0L) return@withContext emptyList()

            val safeCount = frameCount.coerceIn(2, 16)
            for (i in 0 until safeCount) {
                val frac = if (safeCount == 1) 0f else i.toFloat() / (safeCount - 1).toFloat()
                val timeUs = (durationMs * frac * 1000f).toLong().coerceIn(0L, durationMs * 1000L)
                val raw = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            targetHeightPx * 2,
                            targetHeightPx,
                        )
                    } else {
                        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?.let { scaleToMaxDim(it, targetHeightPx * 2) }
                    }
                } catch (_: Exception) {
                    null
                }
                if (raw != null) frames.add(raw)
            }
        } catch (_: Exception) {
            // Fall through with whatever frames succeeded
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    /**
     * Extracts frames inside [startMs, endMs] for Boomerang loop preview or GIF export.
     */
    suspend fun extractRangeFrames(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        frameCount: Int = 14,
        maxDimPx: Int = 480,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(context, uri)
            val metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val safeStart = startMs.coerceAtLeast(0L)
            val safeEnd = when {
                endMs > safeStart -> if (metaDuration > 0L) endMs.coerceAtMost(metaDuration) else endMs
                metaDuration > safeStart -> metaDuration
                else -> safeStart + 1000L
            }
            val span = (safeEnd - safeStart).coerceAtLeast(MIN_TRIM_MS)
            val count = frameCount.coerceIn(4, 28)

            for (i in 0 until count) {
                val frac = i.toFloat() / (count - 1).toFloat()
                val timeUs = ((safeStart + (span * frac).toLong()) * 1000L).coerceAtLeast(0L)
                val bmp = try {
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                        ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Exception) {
                    null
                }
                if (bmp != null) {
                    val scaled = scaleToMaxDim(bmp, maxDimPx)
                    if (scaled !== bmp) bmp.recycle()
                    frames.add(scaled)
                }
            }
        } catch (_: Exception) {
            // Return partial or empty
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    /**
     * Saves a trimmed/muted/speed-adjusted MP4 copy into Movies/Mono Photo using MediaExtractor + MediaMuxer.
     * Note: audio track is omitted when muted/zero-volume or when speed != 1x to prevent audio desync.
     */
    suspend fun saveEditedVideo(
        context: Context,
        sourceUri: Uri,
        state: VideoEditState,
    ): VideoExportResult = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "MONO_VID_$timestamp.mp4"
        val tempFile = File(context.cacheDir, "export_$timestamp.mp4")

        val speedChanged = abs(state.speed - 1f) > 0.02f
        val dropAudio = state.isMuted || state.effectiveVolume <= 0.01f || speedChanged

        val muxResult = runCatching {
            remuxVideo(
                context = context,
                sourceUri = sourceUri,
                outputFile = tempFile,
                startMs = state.trimStartMs,
                endMs = state.safeTrimEndMs,
                speed = state.speed.coerceIn(0.5f, 2f),
                dropAudio = dropAudio,
            )
        }

        if (muxResult.isFailure || !tempFile.exists() || tempFile.length() == 0L) {
            runCatching { tempFile.delete() }
            val err = muxResult.exceptionOrNull()?.message ?: "Could not export edited video."
            return@withContext VideoExportResult.Failure(err)
        }

        val savedUri = writeFileToMediaStoreVideo(context, tempFile, displayName)
        runCatching { tempFile.delete() }

        if (savedUri == null) {
            return@withContext VideoExportResult.Failure("Unable to save video to Movies/Mono Photo.")
        }

        val note = when {
            state.hasColorChanges || state.isBoomerang ->
                "Saved trimmed MP4. Use Export GIF to bake filters or boomerang."
            speedChanged ->
                "Saved ${formatSpeedLabel(state.speed)} video (audio muted to keep sync)."
            else -> null
        }

        VideoExportResult.Success(savedUri = savedUri, note = note)
    }

    private fun remuxVideo(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long,
        speed: Float,
        dropAudio: Boolean,
    ) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)

            val trackCount = extractor.trackCount
            val indexMap = HashMap<Int, Int>()
            var maxBufferSize = 1024 * 1024

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            // Preserve original rotation metadata
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, sourceUri)
                val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
                if (rotation != 0) {
                    muxer.setOrientationHint(rotation)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }

            var hasVideoTrack = false
            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                val isVideo = mime.startsWith("video/")
                val isAudio = mime.startsWith("audio/")

                if (isVideo || (isAudio && !dropAudio)) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    indexMap[i] = dstIndex
                    if (isVideo) hasVideoTrack = true
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize) maxBufferSize = size
                    }
                }
            }

            if (!hasVideoTrack || indexMap.isEmpty()) {
                throw IllegalStateException("Unsupported video format for export.")
            }

            muxer.start()

            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = if (endMs > startMs) endMs * 1000L else Long.MAX_VALUE
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var basePtsUs = -1L

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0) break
                if (endUs != Long.MAX_VALUE && sampleTimeUs > endUs) break

                val trackIndex = extractor.sampleTrackIndex
                val dstTrack = indexMap[trackIndex]
                if (dstTrack != null && sampleTimeUs >= startUs) {
                    if (basePtsUs < 0L) basePtsUs = sampleTimeUs
                    val relativeUs = (sampleTimeUs - basePtsUs).coerceAtLeast(0L)
                    bufferInfo.presentationTimeUs = (relativeUs / speed).toLong().coerceAtLeast(0L)
                    bufferInfo.flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                }

                extractor.advance()
            }
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writeFileToMediaStoreVideo(
        context: Context,
        file: File,
        displayName: String,
    ): Uri? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Mono Photo")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    /**
     * Exports a real looping animated GIF89a into Pictures/Mono Photo with filters, adjustments,
     * speed scaling, and optional Boomerang (forward + reverse) frames baked right in.
     */
    suspend fun exportGif(
        context: Context,
        sourceUri: Uri,
        state: VideoEditState,
    ): VideoExportResult = withContext(Dispatchers.IO) {
        val targetFrames = if (state.isBoomerang) 10 else 14
        val rawFrames = extractRangeFrames(
            context = context,
            uri = sourceUri,
            startMs = state.trimStartMs,
            endMs = state.safeTrimEndMs,
            frameCount = targetFrames,
            maxDimPx = 360,
        )
        if (rawFrames.isEmpty()) {
            return@withContext VideoExportResult.Failure("Could not decode frames for GIF export.")
        }

        val styledFrames = mutableListOf<Bitmap>()
        try {
            for (raw in rawFrames) {
                styledFrames.add(applyColorToBitmap(raw, state))
            }

            val sequence = if (state.isBoomerang && styledFrames.size >= 3) {
                styledFrames + styledFrames.subList(1, styledFrames.lastIndex).reversed()
            } else {
                styledFrames
            }

            val totalDurationMs = state.trimmedDurationMs.coerceAtLeast(1200L)
            val effectiveSpanMs = (totalDurationMs / state.speed.coerceIn(0.5f, 2f)).toLong().coerceAtLeast(600L)
            val delayCs = ((effectiveSpanMs / rawFrames.size.coerceAtLeast(1)) / 10L)
                .toInt()
                .coerceIn(5, 45)

            val gifBytes = encodeAnimatedGif(sequence, delayCentiseconds = delayCs)
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val displayName = if (state.isBoomerang) "MONO_BOOMERANG_$timestamp.gif" else "MONO_GIF_$timestamp.gif"

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Mono Photo")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext VideoExportResult.Failure("Unable to create GIF file.")

            try {
                resolver.openOutputStream(uri)?.use { it.write(gifBytes) }
                    ?: return@withContext VideoExportResult.Failure("Unable to write GIF file.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                VideoExportResult.Success(savedUri = uri)
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                VideoExportResult.Failure(e.message ?: "Failed to save GIF.")
            }
        } finally {
            styledFrames.forEach { bmp ->
                if (!bmp.isRecycled && rawFrames.none { it === bmp }) bmp.recycle()
            }
            rawFrames.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    private fun scaleToMaxDim(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxDim || longest <= 0) return source
        val scale = maxDim.toFloat() / longest.toFloat()
        val nw = (w * scale).roundToInt().coerceAtLeast(1)
        val nh = (h * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, nw, nh, true)
    }

    fun formatSpeedLabel(speed: Float): String {
        return when {
            abs(speed - 0.5f) < 0.05f -> "0.5x"
            abs(speed - 1.0f) < 0.05f -> "1x"
            abs(speed - 1.5f) < 0.05f -> "1.5x"
            abs(speed - 2.0f) < 0.05f -> "2x"
            else -> String.format(Locale.US, "%.1fx", speed)
        }
    }

    /**
     * Compact pure-Kotlin GIF89a animated encoder with 216-color 6x6x6 RGB cube palette,
     * grayscale ramp entries (total 256), Netscape infinite loop extension, and LZW encoding.
     */
    private fun encodeAnimatedGif(frames: List<Bitmap>, delayCentiseconds: Int): ByteArray {
        val first = frames.first()
        val width = first.width.coerceAtLeast(1)
        val height = first.height.coerceAtLeast(1)
        val out = ByteArrayOutputStream()

        // Header: GIF89a
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0xF7) // Global Color Table Flag=1, Color Res=7, Sort=0, Size=7 (256 colors)
        out.write(0)    // Background color index
        out.write(0)    // Pixel aspect ratio

        // Global Color Table: 216 (6x6x6) RGB cube + 40 neutral grays for crisp mono/skin transitions
        val palette = ByteArray(256 * 3)
        var pIdx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    palette[pIdx++] = (r * 51).toByte()
                    palette[pIdx++] = (g * 51).toByte()
                    palette[pIdx++] = (b * 51).toByte()
                }
            }
        }
        for (i in 0 until 40) {
            val v = (i * 255 / 39).coerceIn(0, 255).toByte()
            palette[pIdx++] = v
            palette[pIdx++] = v
            palette[pIdx++] = v
        }
        out.write(palette)

        // Netscape 2.0 Application Extension for infinite looping
        out.write(0x21)
        out.write(0xFF)
        out.write(11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(3)
        out.write(1)
        writeShortLE(out, 0) // Loop count 0 = infinite
        out.write(0)

        val pixels = IntArray(width * height)
        val indices = ByteArray(width * height)

        for (rawFrame in frames) {
            val frame = if (rawFrame.width == width && rawFrame.height == height) {
                rawFrame
            } else {
                Bitmap.createScaledBitmap(rawFrame, width, height, true)
            }
            frame.getPixels(pixels, 0, width, 0, 0, width, height)
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                // Prefer neutral grayscale ramp if pixel is near-monochrome
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                indices[i] = if (maxC - minC <= 10) {
                    val grayIdx = (r * 39 + 127) / 255
                    (216 + grayIdx.coerceIn(0, 39)).toByte()
                } else {
                    val ri = (r + 25) / 51
                    val gi = (g + 25) / 51
                    val bi = (b + 25) / 51
                    (ri.coerceIn(0, 5) * 36 + gi.coerceIn(0, 5) * 6 + bi.coerceIn(0, 5)).toByte()
                }
            }

            // Graphic Control Extension
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x04) // Disposal = do not dispose
            writeShortLE(out, delayCentiseconds)
            out.write(0)    // Transparent color index
            out.write(0)

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0)
            writeShortLE(out, 0)
            writeShortLE(out, width)
            writeShortLE(out, height)
            out.write(0)

            // LZW Minimum Code Size = 8
            lzwEncode(indices, minCodeSize = 8, out = out)

            if (frame !== rawFrame) frame.recycle()
        }

        // GIF Trailer
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun writeShortLE(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    private fun lzwEncode(pixels: ByteArray, minCodeSize: Int, out: OutputStream) {
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        val maxTableSize = 4096

        out.write(minCodeSize)

        val block = ByteArray(255)
        var blockLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushBlock() {
            if (blockLen > 0) {
                out.write(blockLen)
                out.write(block, 0, blockLen)
                blockLen = 0
            }
        }

        fun emitCode(code: Int, codeSize: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                block[blockLen++] = (bitBuf and 0xFF).toByte()
                if (blockLen == 255) flushBlock()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        val dict = HashMap<Int, Int>(4096)
        var codeSize = minCodeSize + 1
        var nextCode = eofCode + 1

        emitCode(clearCode, codeSize)
        if (pixels.isEmpty()) {
            emitCode(eofCode, codeSize)
        } else {
            var prefix = pixels[0].toInt() and 0xFF
            for (i in 1 until pixels.size) {
                val ch = pixels[i].toInt() and 0xFF
                val key = (prefix shl 8) or ch
                val existing = dict[key]
                if (existing != null) {
                    prefix = existing
                } else {
                    emitCode(prefix, codeSize)
                    if (nextCode < maxTableSize) {
                        dict[key] = nextCode++
                        if (nextCode > (1 shl codeSize) && codeSize < 12) {
                            codeSize++
                        }
                    } else {
                        emitCode(clearCode, codeSize)
                        dict.clear()
                        codeSize = minCodeSize + 1
                        nextCode = eofCode + 1
                    }
                    prefix = ch
                }
            }
            emitCode(prefix, codeSize)
            emitCode(eofCode, codeSize)
        }

        if (bitCount > 0) {
            block[blockLen++] = (bitBuf and 0xFF).toByte()
        }
        flushBlock()
        out.write(0) // Block terminator
    }
}
