package com.monobhai.monophoto.data

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Size
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MediaRepository(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    fun checkPermissionStatus(): PermissionStatus {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val hasImages = hasPermission(Manifest.permission.READ_MEDIA_IMAGES)
                val hasVideos = hasPermission(Manifest.permission.READ_MEDIA_VIDEO)
                val hasSelected = hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                when {
                    hasImages || hasVideos -> PermissionStatus.FULL_ACCESS
                    hasSelected -> PermissionStatus.PARTIAL_ACCESS
                    else -> PermissionStatus.DENIED
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val hasImages = hasPermission(Manifest.permission.READ_MEDIA_IMAGES)
                val hasVideos = hasPermission(Manifest.permission.READ_MEDIA_VIDEO)
                if (hasImages || hasVideos) PermissionStatus.FULL_ACCESS else PermissionStatus.DENIED
            }
            else -> {
                if (hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)) {
                    PermissionStatus.FULL_ACCESS
                } else {
                    PermissionStatus.DENIED
                }
            }
        }
    }

    fun requiredPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun observeMediaStoreChanges(): Flow<Unit> = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())
        val pendingEmit = Runnable { trySend(Unit) }
        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) {
                mainHandler.removeCallbacks(pendingEmit)
                mainHandler.postDelayed(pendingEmit, 250L)
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                mainHandler.removeCallbacks(pendingEmit)
                mainHandler.postDelayed(pendingEmit, 250L)
            }
        }
        val uris = buildList {
            add(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            add(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL))
                add(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL))
            }
        }.distinct()
        uris.forEach { uri ->
            try {
                resolver.registerContentObserver(uri, true, observer)
            } catch (_: SecurityException) {
                // Skip URIs blocked on restricted OEM builds; primary EXTERNAL_CONTENT_URI remains active.
            } catch (_: IllegalArgumentException) {
                // Skip unsupported volume URIs gracefully.
            }
        }
        awaitClose {
            mainHandler.removeCallbacks(pendingEmit)
            resolver.unregisterContentObserver(observer)
        }
    }

    suspend fun queryDeviceMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val status = checkPermissionStatus()
        if (status == PermissionStatus.DENIED) return@withContext emptyList()

        val items = mutableListOf<MediaItem>()
        if (canReadImages()) {
            val primaryImages = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val imageCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                primaryImages
            }
            val foundImages = queryMediaCollection(imageCollection, isVideo = false)
            items += if (foundImages.isEmpty() && imageCollection != primaryImages) {
                queryMediaCollection(primaryImages, isVideo = false)
            } else {
                foundImages
            }
        }
        if (canReadVideos()) {
            val primaryVideos = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            val videoCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                primaryVideos
            }
            val foundVideos = queryMediaCollection(videoCollection, isVideo = true)
            items += if (foundVideos.isEmpty() && videoCollection != primaryVideos) {
                queryMediaCollection(primaryVideos, isVideo = true)
            } else {
                foundVideos
            }
        }
        items.distinctBy { it.uriKey }.sortedByDescending { it.dateTakenMillis }
    }

    private fun canReadImages(): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            hasPermission(Manifest.permission.READ_MEDIA_IMAGES) ||
                hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            hasPermission(Manifest.permission.READ_MEDIA_IMAGES)
        else -> hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun canReadVideos(): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
            hasPermission(Manifest.permission.READ_MEDIA_VIDEO) ||
                hasPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            hasPermission(Manifest.permission.READ_MEDIA_VIDEO)
        else -> hasPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun queryMediaCollection(collection: Uri, isVideo: Boolean): List<MediaItem> {
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.WIDTH)
            add(MediaStore.MediaColumns.HEIGHT)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_TAKEN)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
                add(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.MediaColumns.DATA)
            }
            if (isVideo) {
                add(MediaStore.Video.VideoColumns.DURATION)
            }
        }.toTypedArray()

        val sortCandidates = listOf(
            "${MediaStore.MediaColumns.DATE_TAKEN} DESC, ${MediaStore.MediaColumns.DATE_ADDED} DESC",
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
            null,
        )
        val result = mutableListOf<MediaItem>()

        var cursor: android.database.Cursor? = null
        for (sortOrder in sortCandidates) {
            try {
                cursor = resolver.query(collection, projection, null, null, sortOrder)
                if (cursor != null) break
            } catch (_: SecurityException) {
                return emptyList()
            } catch (_: Exception) {
                // Retry with simpler sort order on older Android / OEM MediaProvider quirks.
            }
        }

        if (cursor == null) return emptyList()

        try {
            cursor.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val widthCol = c.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                val heightCol = c.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                val addedCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                val takenCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                } else -1
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    c.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    c.getColumnIndex(MediaStore.MediaColumns.DATA)
                } else -1
                val durationCol = if (isVideo) {
                    c.getColumnIndex(MediaStore.Video.VideoColumns.DURATION)
                } else -1

                while (c.moveToNext()) {
                    val mediaId = c.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    val name = if (nameCol >= 0 && !c.isNull(nameCol)) c.getString(nameCol) ?: "Media_$mediaId" else "Media_$mediaId"
                    val mime = if (mimeCol >= 0 && !c.isNull(mimeCol)) c.getString(mimeCol) ?: if (isVideo) "video/*" else "image/*" else if (isVideo) "video/*" else "image/*"
                    val size = if (sizeCol >= 0 && !c.isNull(sizeCol)) c.getLong(sizeCol) else 0L
                    val width = if (widthCol >= 0 && !c.isNull(widthCol)) c.getInt(widthCol) else 0
                    val height = if (heightCol >= 0 && !c.isNull(heightCol)) c.getInt(heightCol) else 0
                    val addedSec = if (addedCol >= 0 && !c.isNull(addedCol)) c.getLong(addedCol) else 0L
                    val takenMs = if (takenCol >= 0 && !c.isNull(takenCol)) c.getLong(takenCol) else 0L
                    val resolvedTime = if (takenMs > 0L) takenMs else addedSec * 1000L
                    val relPath = when {
                        relPathCol >= 0 && !c.isNull(relPathCol) -> c.getString(relPathCol) ?: ""
                        dataCol >= 0 && !c.isNull(dataCol) -> c.getString(dataCol) ?: ""
                        else -> ""
                    }
                    val folder = when {
                        bucketCol >= 0 && !c.isNull(bucketCol) -> c.getString(bucketCol)?.takeIf { it.isNotBlank() } ?: extractFolderName(relPath)
                        else -> extractFolderName(relPath)
                    }
                    val duration = if (durationCol >= 0 && !c.isNull(durationCol)) c.getLong(durationCol) else 0L

                    result += MediaItem(
                        id = if (isVideo) "vid_$mediaId" else "img_$mediaId",
                        mediaStoreId = mediaId,
                        uri = contentUri,
                        displayName = name,
                        folderName = folder,
                        relativePath = relPath.ifBlank { folder },
                        mimeType = mime,
                        dateTakenMillis = resolvedTime,
                        sizeBytes = size,
                        width = width,
                        height = height,
                        durationMillis = duration,
                        isVideo = isVideo,
                        isImported = false,
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return result
    }

    suspend fun inspectImportedUris(uris: List<Uri>): List<ImportedMediaEntity> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            try {
                try {
                    resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // Photo Picker URIs may only grant temporary access on some OS builds.
                }
                val mime = resolver.getType(uri) ?: "image/*"
                val isVideo = mime.startsWith("video/")
                var name = "Imported_${System.currentTimeMillis()}"
                var size = 0L
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nIdx >= 0 && !c.isNull(nIdx)) name = c.getString(nIdx)
                        if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
                    }
                }
                var width = 0
                var height = 0
                var duration = 0L
                if (isVideo) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    } catch (_: Exception) {
                        // Safe fallback
                    } finally {
                        try { retriever.release() } catch (_: Exception) {}
                    }
                } else {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                    width = opts.outWidth.coerceAtLeast(0)
                    height = opts.outHeight.coerceAtLeast(0)
                }
                ImportedMediaEntity(
                    uriKey = uri.toString(),
                    displayName = name,
                    mimeType = mime,
                    sizeBytes = size,
                    width = width,
                    height = height,
                    durationMillis = duration,
                    isVideo = isVideo,
                    addedAtMillis = System.currentTimeMillis(),
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun loadVideoThumbnail(uri: Uri, widthPx: Int = 360, heightPx: Int = 360): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                return@withContext resolver.loadThumbnail(uri, Size(widthPx, heightPx), null)
            }
        } catch (_: Exception) {
            // Fall through to MediaMetadataRetriever
        }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
    }

    suspend fun deleteMediaItem(item: MediaItem): DeleteResult = withContext(Dispatchers.IO) {
        if (item.isImported || item.mediaStoreId == null) {
            return@withContext DeleteResult.Deleted
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pendingIntent = MediaStore.createDeleteRequest(resolver, listOf(item.uri))
                DeleteResult.NeedsDeleteConsent(pendingIntent.intentSender, item)
            } else {
                val deleted = resolver.delete(item.uri, null, null)
                if (deleted > 0) DeleteResult.Deleted else DeleteResult.Failure("Item could not be removed.")
            }
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                DeleteResult.NeedsDeleteConsent(e.userAction.actionIntent.intentSender, item)
            } else {
                DeleteResult.Failure("Permission denied to delete this item.")
            }
        } catch (e: Exception) {
            DeleteResult.Failure(e.message ?: "Delete failed.")
        }
    }

    companion object {
        fun extractFolderName(relativePath: String): String {
            val cleaned = relativePath.trim().trimEnd('/')
            if (cleaned.isEmpty()) return "Gallery"
            val parts = cleaned.split('/').filter { it.isNotBlank() }
            if (parts.isEmpty()) return "Gallery"
            val last = parts.last()
            return if (last.contains('.')) {
                parts.getOrNull(parts.size - 2) ?: "Gallery"
            } else {
                last
            }
        }

        fun matchesAlbum(
            item: MediaItem,
            album: AlbumType,
            assignments: List<AlbumAssignmentEntity> = emptyList(),
            restoredUriKeys: Set<String> = emptySet(),
        ): Boolean {
            if (album == AlbumType.ALL) return true
            if (album == AlbumType.FAVORITES) return item.isFavorite
            if (album == AlbumType.VIDEOS) return item.isVideo
            if (album == AlbumType.RESTORED) return item.uriKey in restoredUriKeys ||
                assignments.any { it.uriKey == item.uriKey && it.albumName == AlbumType.RESTORED.name }

            val itemAssignments = assignments.filter { it.uriKey == item.uriKey }
            if (itemAssignments.any { it.albumName == album.name }) return true
            // If explicitly moved into another album, exclude it from its original folder bucket
            if (itemAssignments.any { it.isMoved }) return false

            val pathLower = "${item.relativePath} ${item.folderName} ${item.displayName}".lowercase(Locale.ROOT)
            return when (album) {
                AlbumType.ALL, AlbumType.FAVORITES, AlbumType.VIDEOS, AlbumType.RESTORED -> false
                AlbumType.CAMERA -> !item.isVideo && (pathLower.contains("camera") || pathLower.contains("dcim"))
                AlbumType.SCREENSHOTS -> pathLower.contains("screenshot")
                AlbumType.SCREEN_RECORDINGS -> item.isVideo && (
                    pathLower.contains("screenrecord") ||
                        pathLower.contains("screen record") ||
                        pathLower.contains("screen_record") ||
                        pathLower.contains("movies/record")
                    )
                AlbumType.INSTAGRAM -> pathLower.contains("instagram")
                AlbumType.PICTURES -> pathLower.contains("pictures") &&
                    !pathLower.contains("screenshot") &&
                    !pathLower.contains("instagram") &&
                    !pathLower.contains("snapchat")
                AlbumType.DOWNLOADS -> pathLower.contains("download")
                AlbumType.MOVIES -> pathLower.contains("movies") || (item.isVideo && !pathLower.contains("whatsapp"))
                AlbumType.SNAPCHAT -> pathLower.contains("snapchat")
                AlbumType.WHATSAPP -> pathLower.contains("whatsapp")
                AlbumType.OTHER -> {
                    val known = pathLower.contains("camera") ||
                        pathLower.contains("dcim") ||
                        pathLower.contains("screenshot") ||
                        pathLower.contains("instagram") ||
                        pathLower.contains("download") ||
                        pathLower.contains("snapchat") ||
                        pathLower.contains("whatsapp") ||
                        pathLower.contains("movies") ||
                        pathLower.contains("pictures")
                    !known
                }
            }
        }

        fun buildAlbums(
            items: List<MediaItem>,
            assignments: List<AlbumAssignmentEntity> = emptyList(),
            restoredUriKeys: Set<String> = emptySet(),
        ): List<AlbumSummary> {
            return AlbumType.entries.map { type ->
                val matching = items.filter { matchesAlbum(it, type, assignments, restoredUriKeys) }
                val cover = matching.firstOrNull()
                AlbumSummary(
                    type = type,
                    coverUri = cover?.uri,
                    coverIsVideo = cover?.isVideo == true,
                    itemCount = matching.size,
                    previews = matching.take(4),
                )
            }
        }

        fun splitTodayAndYesterday(items: List<MediaItem>): Pair<List<MediaItem>, List<MediaItem>> {
            if (items.isEmpty()) return emptyList<MediaItem>() to emptyList()
            val nowCal = Calendar.getInstance()
            val todayYear = nowCal.get(Calendar.YEAR)
            val todayDay = nowCal.get(Calendar.DAY_OF_YEAR)

            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yYear = yesterdayCal.get(Calendar.YEAR)
            val yDay = yesterdayCal.get(Calendar.DAY_OF_YEAR)

            val itemCal = Calendar.getInstance()
            val today = mutableListOf<MediaItem>()
            val yesterday = mutableListOf<MediaItem>()

            for (item in items) {
                itemCal.timeInMillis = item.dateTakenMillis
                val y = itemCal.get(Calendar.YEAR)
                val d = itemCal.get(Calendar.DAY_OF_YEAR)
                when {
                    y == todayYear && d == todayDay -> today.add(item)
                    y == yYear && d == yDay -> yesterday.add(item)
                }
            }
            // If user only has older real photos, populate Today/Yesterday smoothly from most recent captures
            if (today.isEmpty() && yesterday.isEmpty()) {
                val sorted = items.sortedByDescending { it.dateTakenMillis }
                val half = (sorted.size / 2).coerceIn(1, 6)
                return sorted.take(half) to sorted.drop(half).take(6)
            }
            if (today.isEmpty()) {
                return yesterday.take(4) to yesterday.drop(4).ifEmpty { yesterday.take(4) }
            }
            if (yesterday.isEmpty()) {
                val rest = items.filter { it !in today }.take(6)
                return today to rest.ifEmpty { today.takeLast(minOf(4, today.size)) }
            }
            return today to yesterday
        }

        fun groupItemsByDate(items: List<MediaItem>): List<DateGroupSection> {
            if (items.isEmpty()) return emptyList()
            val nowCal = Calendar.getInstance()
            val todayYear = nowCal.get(Calendar.YEAR)
            val todayDay = nowCal.get(Calendar.DAY_OF_YEAR)

            val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
            val yesterdayYear = yesterdayCal.get(Calendar.YEAR)
            val yesterdayDay = yesterdayCal.get(Calendar.DAY_OF_YEAR)

            val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            val itemCal = Calendar.getInstance()

            val grouped = linkedMapOf<String, MutableList<MediaItem>>()
            for (item in items) {
                val ts = if (item.dateTakenMillis > 0L) item.dateTakenMillis else System.currentTimeMillis()
                itemCal.timeInMillis = ts
                val y = itemCal.get(Calendar.YEAR)
                val d = itemCal.get(Calendar.DAY_OF_YEAR)
                val label = when {
                    y == todayYear && d == todayDay -> "Today"
                    y == yesterdayYear && d == yesterdayDay -> "Yesterday"
                    else -> monthFormat.format(Date(ts))
                }
                grouped.getOrPut(label) { mutableListOf() }.add(item)
            }
            return grouped.entries.map { (label, list) -> DateGroupSection(label, list) }
        }
    }
}
