package com.monobhai.monophoto.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Fast offline smart classifier, EXIF GPS city resolver, cleanup scanner,
 * and native Android exporters (PDF, Print, Collage, Clipboard, Share).
 */
object SmartGalleryTools {

    private data class CityAnchor(val name: String, val lat: Double, val lon: Double)

    private val offlineCities = listOf(
        CityAnchor("Mumbai", 19.0760, 72.8777),
        CityAnchor("Ahmedabad", 23.0225, 72.5714),
        CityAnchor("Lunawada", 23.1333, 73.6167),
        CityAnchor("Surat", 21.1702, 72.8311),
        CityAnchor("Vadodara", 22.3072, 73.1812),
        CityAnchor("Pune", 18.5204, 73.8567),
        CityAnchor("Delhi", 28.6139, 77.2090),
        CityAnchor("Bengaluru", 12.9716, 77.5946),
        CityAnchor("Hyderabad", 17.3850, 78.4867),
        CityAnchor("Chennai", 13.0827, 80.2707),
        CityAnchor("Kolkata", 22.5726, 88.3639),
        CityAnchor("Jaipur", 26.9124, 75.7873),
        CityAnchor("Goa", 15.2993, 74.1240),
        CityAnchor("Dubai", 25.2048, 55.2708),
        CityAnchor("London", 51.5072, -0.1276),
        CityAnchor("New York", 40.7128, -74.0060),
    )

    fun resolveOfflineLocation(context: Context, item: MediaItem): String? {
        if (!item.locationName.isNullOrBlank()) return item.locationName
        if (item.isVideo || item.isDemo) return null
        return try {
            context.contentResolver.openInputStream(item.uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val latLong = FloatArray(2)
                if (exif.getLatLong(latLong)) {
                    nearestCity(latLong[0].toDouble(), latLong[1].toDouble())
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun nearestCity(lat: Double, lon: Double): String {
        var best = offlineCities.first()
        var bestDist = Double.MAX_VALUE
        for (city in offlineCities) {
            val dLat = city.lat - lat
            val dLon = city.lon - lon
            val dist = sqrt(dLat * dLat + dLon * dLon)
            if (dist < bestDist) {
                bestDist = dist
                best = city
            }
        }
        return if (bestDist <= 2.0) best.name else String.format(Locale.US, "%.1f°, %.1f°", lat, lon)
    }

    fun classifyOffline(item: MediaItem, hasPersonTag: Boolean = false): Set<SmartCategory> {
        val tags = mutableSetOf<SmartCategory>()
        tags += item.smartTags
        val text = "${item.displayName} ${item.folderName} ${item.relativePath}".lowercase(Locale.ROOT)
        val isPortrait = item.height > item.width && item.width > 0

        if (hasPersonTag || text.containsAny("person", "people", "portrait", "face", "img_", "dsc", "family", "friend", "mono", "sayyed")) {
            tags += SmartCategory.PEOPLE
        }
        if (!item.locationName.isNullOrBlank() || text.containsAny("mumbai", "ahmedabad", "lunawada", "trip", "travel", "beach", "mountain", "sunset", "skyline", "goa", "delhi", "pune")) {
            tags += SmartCategory.LOCATION
        }
        if (text.containsAny("doc", "pdf", "receipt", "bill", "invoice", "note", "id", "card", "scan", "passport", "aadhar", "pan", "ticket", "screenshot")) {
            tags += SmartCategory.DOCUMENTS
        }
        if (text.containsAny("qr", "barcode", "upi", "pay", "gpay", "phonepe", "paytm", "scanner")) {
            tags += SmartCategory.QR_CODE
        }
        if (text.containsAny("group", "team", "family", "party", "wedding", "friends", "trip")) {
            tags += SmartCategory.GROUP_PHOTO
        }
        if (text.containsAny("selfie", "front", "snapchat", "me_") || (isPortrait && text.contains("camera"))) {
            tags += SmartCategory.SELFIE
        }
        if (text.containsAny("plant", "flower", "tree", "garden", "leaf", "nature", "forest", "alpine", "cove", "green")) {
            tags += SmartCategory.PLANTS
        }
        if (text.containsAny("food", "cafe", "coffee", "meal", "dinner", "lunch", "pizza", "cake", "restaurant", "tea", "biryani")) {
            tags += SmartCategory.FOOD
        }
        if (text.containsAny("build", "skyline", "city", "tower", "arch", "house", "home", "street", "bridge", "office", "shop", "market")) {
            tags += SmartCategory.BUILDING
        }
        if (text.containsAny("watch", "ring", "bag", "shoe", "glass", "accessory", "frame", "phone", "laptop", "gadget", "prism")) {
            tags += SmartCategory.ACCESSORIES
        }
        if (text.containsAny("car", "auto", "bike", "motor", "drive", "vehicle", "bmw", "road", "highway")) {
            tags += SmartCategory.CARS
        }
        return tags
    }

    fun buildClassifications(
        items: List<MediaItem>,
        personTaggedUris: Set<String>,
    ): List<ClassificationSummary> {
        return SmartCategory.entries.map { category ->
            val matching = items.filter { item ->
                val tags = classifyOffline(item, item.uriKey in personTaggedUris)
                category in tags
            }
            ClassificationSummary(category = category, items = matching)
        }
    }

    fun buildLocationGroups(items: List<MediaItem>): List<LocationGroup> {
        return items
            .mapNotNull { item -> item.locationName?.takeIf { it.isNotBlank() }?.let { it to item } }
            .groupBy({ it.first }, { it.second })
            .entries
            .sortedByDescending { it.value.size }
            .map { LocationGroup(city = it.key, items = it.value) }
    }

    fun buildCleanupBuckets(items: List<MediaItem>): Map<CleanupBucket, List<MediaItem>> {
        val dupGroups = items.groupBy { "${it.sizeBytes}_${it.width}x${it.height}" }
            .values
            .filter { it.size > 1 }
            .flatten()
        val duplicates = if (dupGroups.isNotEmpty()) {
            dupGroups
        } else {
            items.groupBy { it.uri.toString() }.values.filter { it.size > 1 }.flatten()
        }

        val largeVideos = items
            .filter { it.isVideo && it.sizeBytes >= 20L * 1024L * 1024L }
            .ifEmpty { items.filter { it.isVideo }.sortedByDescending { it.sizeBytes }.take(4) }

        val blurryScreenshots = items.filter { item ->
            val isScreenshot = item.folderName.lowercase(Locale.ROOT).contains("screenshot") ||
                item.relativePath.lowercase(Locale.ROOT).contains("screenshot")
            val lowRes = item.width in 1..1000 || item.height in 1..720
            isScreenshot && (lowRes || item.sizeBytes in 1L..250_000L)
        }

        return mapOf(
            CleanupBucket.DUPLICATES to duplicates,
            CleanupBucket.LARGE_VIDEOS to largeVideos,
            CleanupBucket.BLURRY_SCREENSHOTS to blurryScreenshots,
        )
    }

    fun copyUrisToClipboard(context: Context, items: List<MediaItem>): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val first = items.firstOrNull() ?: return false
            val clip = ClipData.newUri(context.contentResolver, "Mono Photo", first.uri)
            items.drop(1).forEach { clip.addItem(ClipData.Item(it.uri)) }
            clipboard.setPrimaryClip(clip)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareMediaItems(context: Context, items: List<MediaItem>) {
        if (items.isEmpty()) return
        try {
            val intent = if (items.size == 1) {
                val single = items.first()
                Intent(Intent.ACTION_SEND).apply {
                    type = single.mimeType.ifBlank { if (single.isVideo) "video/*" else "image/*" }
                    putExtra(Intent.EXTRA_STREAM, single.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                val uris = ArrayList(items.map { it.uri })
                val hasVideo = items.any { it.isVideo }
                val hasImage = items.any { !it.isVideo }
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = when {
                        hasVideo && hasImage -> "*/*"
                        hasVideo -> "video/*"
                        else -> "image/*"
                    }
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(Intent.createChooser(intent, "Share ${items.size} item(s)"))
        } catch (_: Exception) {
            // Ignored gracefully
        }
    }

    suspend fun exportPhotosToPdf(context: Context, items: List<MediaItem>): Uri? = withContext(Dispatchers.IO) {
        val photos = items.filterNot { it.isVideo }
        if (photos.isEmpty()) return@withContext null

        val pdf = PdfDocument()
        try {
            val pageWidth = 595   // A4 points
            val pageHeight = 842
            val margin = 36f
            val availW = pageWidth - margin * 2f
            val availH = pageHeight - margin * 2f - 28f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 11f
            }

            photos.forEachIndexed { idx, item ->
                val bmp = decodeSampledBitmap(context, item.uri, 1200) ?: return@forEachIndexed
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val left = (pageWidth - drawW) / 2f
                val top = margin + (availH - drawH) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.drawText("${item.displayName}  •  Mono Photo", margin, pageHeight - 18f, titlePaint)
                pdf.finishPage(page)
                bmp.recycle()
            }

            val fileName = "MonoPhoto_${System.currentTimeMillis()}.pdf"
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri("external")
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MonoPhoto")
                }
            }
            val uri = context.contentResolver.insert(collection, values) ?: return@withContext null
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
            }
            uri
        } catch (_: Exception) {
            null
        } finally {
            pdf.close()
        }
    }

    enum class CollageLayout(val label: String, val slotCount: Int) {
        DUO_VERTICAL("2 Side", 2),
        DUO_HORIZONTAL("2 Stack", 2),
        TRIO_FEATURE("3 Feature", 3),
        TRIO_TOP("3 Top", 3),
        QUAD_GRID("4 Grid", 4),
        QUAD_HERO("4 Hero", 4),
    }

    enum class CollageGlassTheme(val label: String) {
        FROSTED_DARK("Obsidian"),
        PEARL_LIGHT("Pearl"),
        SILVER_MIST("Silver Mist"),
    }

    data class CollageStyleOptions(
        val layout: CollageLayout = CollageLayout.QUAD_GRID,
        val theme: CollageGlassTheme = CollageGlassTheme.FROSTED_DARK,
        val borderFraction: Float = 0.025f,   // outer padding fraction of canvas size
        val gapFraction: Float = 0.016f,      // inter-cell gap fraction of canvas size
        val cornerFraction: Float = 0.032f,   // cell corner radius fraction of canvas size
    )

    /**
     * Normalized 0..1 cell rects shared identically between live Compose preview
     * and high-resolution JPEG export.
     */
    fun normalizedCellRects(
        layout: CollageLayout,
        borderFraction: Float,
        gapFraction: Float,
    ): List<FloatArray> {
        val b = borderFraction.coerceIn(0f, 0.08f)
        val g = gapFraction.coerceIn(0f, 0.06f)
        val inner = (1f - 2f * b).coerceAtLeast(0.2f)
        return when (layout) {
            CollageLayout.DUO_VERTICAL -> {
                val w = (inner - g) / 2f
                listOf(
                    floatArrayOf(b, b, b + w, b + inner),
                    floatArrayOf(b + w + g, b, b + inner, b + inner),
                )
            }
            CollageLayout.DUO_HORIZONTAL -> {
                val h = (inner - g) / 2f
                listOf(
                    floatArrayOf(b, b, b + inner, b + h),
                    floatArrayOf(b, b + h + g, b + inner, b + inner),
                )
            }
            CollageLayout.TRIO_FEATURE -> {
                val w = (inner - g) / 2f
                val h = (inner - g) / 2f
                listOf(
                    floatArrayOf(b, b, b + w, b + inner),
                    floatArrayOf(b + w + g, b, b + inner, b + h),
                    floatArrayOf(b + w + g, b + h + g, b + inner, b + inner),
                )
            }
            CollageLayout.TRIO_TOP -> {
                val w = (inner - g) / 2f
                val h = (inner - g) / 2f
                listOf(
                    floatArrayOf(b, b, b + inner, b + h),
                    floatArrayOf(b, b + h + g, b + w, b + inner),
                    floatArrayOf(b + w + g, b + h + g, b + inner, b + inner),
                )
            }
            CollageLayout.QUAD_GRID -> {
                val w = (inner - g) / 2f
                val h = (inner - g) / 2f
                listOf(
                    floatArrayOf(b, b, b + w, b + h),
                    floatArrayOf(b + w + g, b, b + inner, b + h),
                    floatArrayOf(b, b + h + g, b + w, b + inner),
                    floatArrayOf(b + w + g, b + h + g, b + inner, b + inner),
                )
            }
            CollageLayout.QUAD_HERO -> {
                val topH = inner * 0.58f - g * 0.5f
                val botY = b + topH + g
                val botH = (b + inner - botY).coerceAtLeast(0.05f)
                val cellW = (inner - g * 2f) / 3f
                listOf(
                    floatArrayOf(b, b, b + inner, b + topH),
                    floatArrayOf(b, botY, b + cellW, botY + botH),
                    floatArrayOf(b + cellW + g, botY, b + cellW * 2f + g, botY + botH),
                    floatArrayOf(b + cellW * 2f + g * 2f, botY, b + inner, botY + botH),
                )
            }
        }
    }

    suspend fun createCollage(context: Context, items: List<MediaItem>): Uri? {
        val photos = items.filterNot { it.isVideo }.take(4)
        if (photos.size < 2) return null
        val defaultLayout = when (photos.size) {
            2 -> CollageLayout.DUO_VERTICAL
            3 -> CollageLayout.TRIO_FEATURE
            else -> CollageLayout.QUAD_GRID
        }
        return createStyledCollage(
            context = context,
            photoUris = photos.map { it.uri },
            options = CollageStyleOptions(layout = defaultLayout),
        )
    }

    private data class CollageThemeColors(
        val bgTop: Int,
        val bgMid: Int,
        val bgBottom: Int,
        val rimStart: Int,
        val rimEnd: Int,
        val cellFill: Int,
    )

    suspend fun createStyledCollage(
        context: Context,
        photoUris: List<Uri>,
        options: CollageStyleOptions,
    ): Uri? = withContext(Dispatchers.IO) {
        val slotCount = options.layout.slotCount
        val validUris = photoUris.take(slotCount)
        if (validUris.size < 2) return@withContext null

        val outSize = 1440
        val result = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Neutral 3D Liquid Glass gradient backdrop
        val colors = when (options.theme) {
            CollageGlassTheme.FROSTED_DARK -> CollageThemeColors(
                bgTop = Color.rgb(30, 38, 52),
                bgMid = Color.rgb(16, 21, 30),
                bgBottom = Color.rgb(10, 14, 21),
                rimStart = Color.argb(185, 224, 236, 255),
                rimEnd = Color.argb(58, 224, 236, 255),
                cellFill = Color.rgb(28, 34, 46),
            )
            CollageGlassTheme.PEARL_LIGHT -> CollageThemeColors(
                bgTop = Color.rgb(236, 241, 249),
                bgMid = Color.rgb(218, 226, 238),
                bgBottom = Color.rgb(200, 210, 224),
                rimStart = Color.argb(245, 255, 255, 255),
                rimEnd = Color.argb(115, 255, 255, 255),
                cellFill = Color.rgb(230, 236, 244),
            )
            CollageGlassTheme.SILVER_MIST -> CollageThemeColors(
                bgTop = Color.rgb(166, 180, 198),
                bgMid = Color.rgb(138, 152, 170),
                bgBottom = Color.rgb(112, 126, 144),
                rimStart = Color.argb(225, 248, 251, 255),
                rimEnd = Color.argb(88, 240, 245, 255),
                cellFill = Color.rgb(142, 154, 172),
            )
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, outSize.toFloat(), outSize.toFloat(),
                intArrayOf(colors.bgTop, colors.bgMid, colors.bgBottom),
                floatArrayOf(0f, 0.52f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, outSize.toFloat(), outSize.toFloat(), bgPaint)

        val cellRects = normalizedCellRects(
            layout = options.layout,
            borderFraction = options.borderFraction,
            gapFraction = options.gapFraction,
        )
        val radiusPx = (options.cornerFraction.coerceIn(0f, 0.08f) * outSize)
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.cellFill }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (options.theme == CollageGlassTheme.PEARL_LIGHT) 42 else 82, 0, 0, 0)
        }

        var decodedCount = 0
        cellRects.forEachIndexed { idx, norm ->
            val rectF = RectF(
                norm[0] * outSize,
                norm[1] * outSize,
                norm[2] * outSize,
                norm[3] * outSize,
            )
            // Soft ambient drop shadow behind each rounded glass photo cell
            val shadowRect = RectF(rectF).apply { offset(0f, 6f) }
            canvas.drawRoundRect(shadowRect, radiusPx, radiusPx, shadowPaint)

            val clipPath = android.graphics.Path().apply {
                addRoundRect(rectF, radiusPx, radiusPx, android.graphics.Path.Direction.CW)
            }
            val uri = photoUris.getOrNull(idx)
            val bmp = if (uri != null) decodeSampledBitmap(context, uri, 1080) else null
            canvas.save()
            canvas.clipPath(clipPath)
            if (bmp != null) {
                decodedCount++
                val srcRect = centerCropRect(bmp.width, bmp.height, rectF.width() / rectF.height())
                val dstRect = Rect(rectF.left.toInt(), rectF.top.toInt(), rectF.right.toInt(), rectF.bottom.toInt())
                canvas.drawBitmap(bmp, srcRect, dstRect, bitmapPaint)
                bmp.recycle()
            } else {
                canvas.drawRoundRect(rectF, radiusPx, radiusPx, placeholderPaint)
            }
            canvas.restore()

            // Crisp specular 3D glass rim border around every cell
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                shader = android.graphics.LinearGradient(
                    rectF.left, rectF.top, rectF.right, rectF.bottom,
                    colors.rimStart, colors.rimEnd,
                    android.graphics.Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(rectF, radiusPx, radiusPx, rimPaint)
        }

        if (decodedCount < 2) {
            result.recycle()
            return@withContext null
        }

        try {
            val fileName = "MonoCollage_${System.currentTimeMillis()}.jpg"
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Mono Photo")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = context.contentResolver.insert(collection, values)
                ?: return@withContext null
            context.contentResolver.openOutputStream(uri)?.use { out ->
                result.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                context.contentResolver.update(uri, done, null, null)
            }
            uri
        } catch (_: Exception) {
            null
        } finally {
            result.recycle()
        }
    }

    fun printPhotos(context: Context, items: List<MediaItem>) {
        val photos = items.filterNot { it.isVideo }
        if (photos.isEmpty()) return
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = if (photos.size == 1) photos.first().displayName else "Mono Photo (${photos.size} photos)"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO)
                    .setPageCount(photos.size)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                val pdf = PdfDocument()
                try {
                    photos.forEachIndexed { idx, item ->
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        val bmp = decodeSampledBitmap(context, item.uri, 1024) ?: return@forEachIndexed
                        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                        val page = pdf.startPage(pageInfo)
                        val scale = min(545f / bmp.width, 792f / bmp.height)
                        val w = bmp.width * scale
                        val h = bmp.height * scale
                        page.canvas.drawColor(Color.WHITE)
                        page.canvas.drawBitmap(
                            bmp,
                            null,
                            RectF((595f - w) / 2f, (842f - h) / 2f, (595f + w) / 2f, (842f + h) / 2f),
                            Paint(Paint.FILTER_BITMAP_FLAG),
                        )
                        pdf.finishPage(page)
                        bmp.recycle()
                    }
                    FileOutputStream(destination.fileDescriptor).use { out -> pdf.writeTo(out) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    private fun centerCropRect(srcW: Int, srcH: Int, targetRatio: Float): Rect {
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        return if (srcRatio > targetRatio) {
            val cropW = (srcH * targetRatio).toInt()
            val left = ((srcW - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + cropW, srcH)
        } else {
            val cropH = (srcW / targetRatio).toInt()
            val top = ((srcH - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, srcW, top + cropH)
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun String.containsAny(vararg tokens: String): Boolean {
        return tokens.any { this.contains(it) }
    }
}
