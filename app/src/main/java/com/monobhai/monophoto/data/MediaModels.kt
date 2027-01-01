package com.monobhai.monophoto.data

import android.content.IntentSender
import android.net.Uri
import androidx.compose.runtime.Immutable

enum class MainTab {
    PHOTOS,
    ALBUMS,
    SEARCH,
    FAVORITES,
}

enum class PermissionStatus {
    DENIED,
    PARTIAL_ACCESS,
    FULL_ACCESS,
}

enum class AlbumType(val title: String, val isMainGrid: Boolean) {
    // Main 3x2 Albums Grid
    ALL("All", true),
    CAMERA("Camera", true),
    FAVORITES("Favorites", true),
    VIDEOS("Videos", true),
    SCREENSHOTS("Screenshots", true),
    SCREEN_RECORDINGS("Screen Recordings", true),

    // "More albums" section
    INSTAGRAM("Instagram", false),
    RESTORED("Restored", false),
    PICTURES("Pictures", false),
    DOWNLOADS("Download", false),
    MOVIES("Movies", false),
    SNAPCHAT("Snapchat", false),
    WHATSAPP("WhatsApp", false),
    OTHER("Other albums", false);

    companion object {
        val mainAlbums: List<AlbumType> get() = entries.filter { it.isMainGrid }
        val moreAlbums: List<AlbumType> get() = entries.filterNot { it.isMainGrid }
        val moveCopyTargets: List<AlbumType> get() = entries.filter { it != ALL }
    }
}

enum class SmartCategory(val title: String) {
    PEOPLE("People"),
    LOCATION("Location"),
    DOCUMENTS("Documents"),
    QR_CODE("QR code"),
    GROUP_PHOTO("Group photo"),
    SELFIE("Selfie"),
    PLANTS("Plants"),
    FOOD("Food"),
    BUILDING("Building"),
    ACCESSORIES("Accessories"),
    CARS("Cars"),
}

enum class CleanupBucket(val title: String, val subtitle: String) {
    DUPLICATES("Duplicates", "Matching filenames or identical media sizes"),
    LARGE_VIDEOS("Large videos", "Videos taking up the most storage space"),
    BLURRY_SCREENSHOTS("Blurry screenshots", "Low-resolution or temporary captures"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    CAMERA("Camera"),
    SCREENSHOTS("Screenshots"),
    FAVORITES("Favorites"),
}

enum class PinModalMode {
    SETUP_PRIVATE_MOVE,
    UNLOCK_PRIVATE_SPACE,
    SETUP_PRIVATE_OPEN,
}

enum class AlbumOverlayScreen {
    CLASSIFICATION,
    PEOPLE,
    LOCATION,
    CLEANUP,
    TRASH,
    HIDDEN,
    PRIVATE_SPACE,
}

enum class AlbumPickerAction(val label: String) {
    MOVE("Move"),
    COPY("Copy"),
}

@Immutable
data class MediaItem(
    val id: String,
    val mediaStoreId: Long?,
    val uri: Uri,
    val displayName: String,
    val folderName: String,
    val relativePath: String,
    val mimeType: String,
    val dateTakenMillis: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMillis: Long,
    val isVideo: Boolean,
    val isFavorite: Boolean = false,
    val isImported: Boolean = false,
    val isDemo: Boolean = false,
    val locationName: String? = null,
    val trashedAtMillis: Long? = null,
    val smartTags: Set<SmartCategory> = emptySet(),
) {
    val uriKey: String get() = uri.toString()
    val isReadOnly: Boolean get() = isImported || isDemo || mediaStoreId == null
    val daysRemainingInTrash: Int
        get() {
            val t = trashedAtMillis ?: return 30
            val elapsedDays = ((System.currentTimeMillis() - t) / 86_400_000L).toInt().coerceAtLeast(0)
            return (30 - elapsedDays).coerceIn(0, 30)
        }
}

@Immutable
data class AlbumSummary(
    val type: AlbumType,
    val coverUri: Uri?,
    val coverIsVideo: Boolean,
    val itemCount: Int,
    val previews: List<MediaItem> = emptyList(),
)

@Immutable
data class ClassificationSummary(
    val category: SmartCategory,
    val items: List<MediaItem>,
)

@Immutable
data class LocationGroup(
    val city: String,
    val items: List<MediaItem>,
)

@Immutable
data class PersonGroup(
    val personId: String,
    val name: String,
    val coverUriKey: String?,
    val items: List<MediaItem>,
)

@Immutable
data class DateGroupSection(
    val label: String,
    val items: List<MediaItem>,
)

enum class PhotoFilter(val label: String) {
    ORIGINAL("Original"),
    VIVID("Vivid"),
    MONO("Mono"),
    WARM("Warm"),
    COOL("Cool"),
    VINTAGE("Vintage"),
    CINEMATIC("Cinematic"),
}

enum class CropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    FREE("Free", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    THREE_FOUR("3:4", 3f / 4f),
    SIXTEEN_NINE("16:9", 16f / 9f),
}

enum class SaveChoice {
    NEW_COPY,
    OVERWRITE,
}

@Immutable
data class CropBounds(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.1f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.1f)
    val isFull: Boolean get() = left <= 0.005f && top <= 0.005f && right >= 0.995f && bottom >= 0.995f
}

@Immutable
data class PhotoEditState(
    val filter: PhotoFilter = PhotoFilter.ORIGINAL,
    val brightness: Float = 0f,      // -100f..100f
    val contrast: Float = 1f,        // 0.5f..1.8f
    val saturation: Float = 1f,      // 0f..2f
    val warmth: Float = 0f,          // -50f..50f (cool blue <-> warm amber)
    val tint: Float = 0f,            // -50f..50f (green <-> magenta)
    val rotationDegrees: Int = 0,    // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val cropAspect: CropAspect = CropAspect.ORIGINAL,
    val cropBounds: CropBounds = CropBounds(),
) {
    val hasChanges: Boolean
        get() = filter != PhotoFilter.ORIGINAL ||
            brightness != 0f ||
            contrast != 1f ||
            saturation != 1f ||
            warmth != 0f ||
            tint != 0f ||
            rotationDegrees != 0 ||
            flipHorizontal ||
            !cropBounds.isFull
}

sealed interface EditorSaveResult {
    data class SuccessCopy(val uri: Uri, val readOnlyFallback: Boolean = false) : EditorSaveResult
    data class SuccessOverwrite(val uri: Uri) : EditorSaveResult
    data class NeedsWriteConsent(val intentSender: IntentSender, val item: MediaItem, val state: PhotoEditState) : EditorSaveResult
    data class Failure(val message: String) : EditorSaveResult
}

sealed interface DeleteResult {
    data object Deleted : DeleteResult
    data class NeedsDeleteConsent(val intentSender: IntentSender, val item: MediaItem) : DeleteResult
    data class Failure(val message: String) : DeleteResult
}
