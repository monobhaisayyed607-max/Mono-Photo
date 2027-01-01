package com.monobhai.monophoto.ui

import android.app.Application
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.monobhai.monophoto.R
import com.monobhai.monophoto.ai.AiEnhanceResult
import com.monobhai.monophoto.ai.AiWatercolorResult
import com.monobhai.monophoto.ai.GeminiPhotoEnhancer
import com.monobhai.monophoto.ai.GeminiWatercolorStylizer
import com.monobhai.monophoto.ai.ensureFirebaseInitialized
import com.monobhai.monophoto.data.AlbumAssignmentEntity
import com.monobhai.monophoto.data.AlbumOverlayScreen
import com.monobhai.monophoto.data.AlbumPickerAction
import com.monobhai.monophoto.data.AlbumSummary
import com.monobhai.monophoto.data.AlbumType
import com.monobhai.monophoto.data.ClassificationSummary
import com.monobhai.monophoto.data.CleanupBucket
import com.monobhai.monophoto.data.DateGroupSection
import com.monobhai.monophoto.data.DeleteResult
import com.monobhai.monophoto.data.EditorSaveResult
import com.monobhai.monophoto.data.GalleryPreferences
import com.monobhai.monophoto.data.LocalMetadataRepository
import com.monobhai.monophoto.data.LocationGroup
import com.monobhai.monophoto.data.MainTab
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.data.MediaStateEntity
import com.monobhai.monophoto.data.MonoPhotoDatabase
import com.monobhai.monophoto.data.PermissionStatus
import com.monobhai.monophoto.data.PersonEntity
import com.monobhai.monophoto.data.PersonGroup
import com.monobhai.monophoto.data.PersonTagEntity
import com.monobhai.monophoto.data.PhotoEditRenderer
import com.monobhai.monophoto.data.PhotoEditState
import com.monobhai.monophoto.data.PinModalMode
import com.monobhai.monophoto.data.SaveChoice
import com.monobhai.monophoto.data.SearchFilter
import com.monobhai.monophoto.data.SmartCategory
import com.monobhai.monophoto.data.SmartGalleryTools
import com.monobhai.monophoto.data.VideoEditProcessor
import com.monobhai.monophoto.data.VideoEditState
import com.monobhai.monophoto.data.VideoExportResult
import com.monobhai.monophoto.ui.components.CloudSyncStatus
import com.monobhai.monophoto.ui.components.SaveCelebrationType
import com.monobhai.monophoto.ui.theme.BackdropMode
import com.monobhai.monophoto.ui.theme.CardStyle
import com.monobhai.monophoto.ui.theme.MonoGlassSettings
import com.monobhai.monophoto.ui.theme.SortOrder
import com.monobhai.monophoto.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

data class StorageStats(
    val appBytes: Long = 0L,
    val dataBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val isLoading: Boolean = true,
) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

data class GalleryUiState(
    val activeTab: MainTab = MainTab.PHOTOS,
    val selectedAlbum: AlbumType? = null,
    val albumOverlay: AlbumOverlayScreen? = null,
    val selectedCategory: SmartCategory? = null,
    val selectedPersonId: String? = null,
    val selectedLocationCity: String? = null,
    val showSettingsScreen: Boolean = false,
    val showAppInfoScreen: Boolean = false,
    val showAboutScreen: Boolean = false,
    val storageStats: StorageStats = StorageStats(),
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    val showSearchSheet: Boolean = false,
    val showUpdatesDialog: Boolean = false,
    val viewerItemList: List<MediaItem> = emptyList(),
    val viewerInitialIndex: Int = 0,
    val isViewerOpen: Boolean = false,
    val editingItem: MediaItem? = null,
    val editingVideoItem: MediaItem? = null,
    val isSavingEdit: Boolean = false,
    val isSavingVideo: Boolean = false,
    val videoSavingLabel: String? = null,
    val isLoading: Boolean = false,
    val permissionStatus: PermissionStatus = PermissionStatus.DENIED,
    val searchQuery: String = "",
    val searchFilter: SearchFilter = SearchFilter.ALL,
    val glassSettings: MonoGlassSettings = MonoGlassSettings(),
    val recentSearches: List<String> = emptyList(),
    val hasRequestedPermissionOnce: Boolean = false,
    val isUsingDemoMedia: Boolean = false,
    // Multi-Select Mode
    val isSelectionMode: Boolean = false,
    val selectedUriKeys: Set<String> = emptySet(),
    val selectionScopeItems: List<MediaItem> = emptyList(),
    val showMoreMenu: Boolean = false,
    val albumPickerMode: AlbumPickerAction? = null,
    val showCreateDialog: Boolean = false,
    // Private Space PIN Vault
    val pinModalMode: PinModalMode? = null,
    val isPrivateUnlocked: Boolean = false,
    val pinError: String? = null,
    val pendingPrivateMoveUris: List<String> = emptyList(),
    // People management
    val showAddPersonDialog: Boolean = false,
)

sealed interface UiEvent {
    data class Toast(val message: String) : UiEvent
    data class SaveCelebration(val type: SaveCelebrationType) : UiEvent
    data class LaunchDeleteConsent(val intentSender: IntentSender, val item: MediaItem) : UiEvent
    data class LaunchWriteConsent(val intentSender: IntentSender, val item: MediaItem, val state: PhotoEditState) : UiEvent
}

sealed interface AiEnhanceUiState {
    data object Idle : AiEnhanceUiState
    data object Loading : AiEnhanceUiState
    data class Success(
        val editState: PhotoEditState,
        val summary: String,
        val requestId: Long,
    ) : AiEnhanceUiState
    data class Error(val message: String) : AiEnhanceUiState
}

sealed interface AiWatercolorUiState {
    data object Idle : AiWatercolorUiState
    data object Loading : AiWatercolorUiState
    data class Success(
        val bitmap: Bitmap,
        val requestId: Long,
    ) : AiWatercolorUiState
    data class Error(val message: String) : AiWatercolorUiState
}

private data class BaseMediaBundle(
    val sourceItems: List<MediaItem>,
    val states: Map<String, MediaStateEntity>,
    val sortOrder: SortOrder,
)

class GalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    val mediaRepository = MediaRepository(context)
    private val database = MonoPhotoDatabase.getInstance(context)
    private val metaRepository = LocalMetadataRepository(database.galleryMetaDao())
    private val prefs = GalleryPreferences(context)
    private val _resolvedLocations = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _deviceMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    private val initialPermissionStatus = mediaRepository.checkPermissionStatus()
    private val _uiState = MutableStateFlow(
        GalleryUiState(
            isLoading = initialPermissionStatus != PermissionStatus.DENIED,
            permissionStatus = initialPermissionStatus,
            glassSettings = prefs.loadGlassSettings(),
            recentSearches = prefs.loadRecentSearches(),
            hasRequestedPermissionOnce = prefs.loadHasRequestedPermission(),
            cloudSyncStatus = CloudSyncStatus(isOptInEnabled = prefs.loadCloudSyncOptIn()),
        ),
    )
    private var loadMediaRequestSeq = 0L
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 12)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _aiEnhanceState = MutableStateFlow<AiEnhanceUiState>(AiEnhanceUiState.Idle)
    val aiEnhanceState: StateFlow<AiEnhanceUiState> = _aiEnhanceState.asStateFlow()
    private var aiEnhanceRequestSeq = 0L

    private val _aiWatercolorState = MutableStateFlow<AiWatercolorUiState>(AiWatercolorUiState.Idle)
    val aiWatercolorState: StateFlow<AiWatercolorUiState> = _aiWatercolorState.asStateFlow()
    private var aiWatercolorRequestSeq = 0L

    private val _queryFlow = MutableStateFlow("")

    private val mediaStateMap: StateFlow<Map<String, MediaStateEntity>> = metaRepository.mediaStates
        .map { list -> list.associateBy { it.uriKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val albumAssignments: StateFlow<List<AlbumAssignmentEntity>> = metaRepository.albumAssignments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val realMedia: StateFlow<List<MediaItem>> = combine(
        _deviceMedia,
        metaRepository.importedMedia,
        metaRepository.favoriteUriKeys,
        _resolvedLocations,
        metaRepository.metadataOverrides,
    ) { device, imported, favKeys, locations, overrides ->
        val favSet = favKeys.toSet()
        val overrideMap = overrides.associateBy { it.uriKey }
        val deviceUriKeys = device.map { it.uriKey }.toSet()
        val mappedImported = imported
            .filter { it.uriKey !in deviceUriKeys }
            .map { ent ->
                val uri = Uri.parse(ent.uriKey)
                MediaItem(
                    id = "imp_${ent.uriKey.hashCode()}",
                    mediaStoreId = null,
                    uri = uri,
                    displayName = ent.displayName,
                    folderName = "Imported",
                    relativePath = "Imported",
                    mimeType = ent.mimeType,
                    dateTakenMillis = ent.addedAtMillis,
                    sizeBytes = ent.sizeBytes,
                    width = ent.width,
                    height = ent.height,
                    durationMillis = ent.durationMillis,
                    isVideo = ent.isVideo,
                    isFavorite = ent.uriKey in favSet,
                    isImported = true,
                    locationName = locations[ent.uriKey],
                )
            }
        (mappedImported + device).map { item ->
            val ov = overrideMap[item.uriKey]
            val resolvedLocation = when {
                ov?.locationName != null -> ov.locationName.ifBlank { null }
                else -> item.locationName ?: locations[item.uriKey]
            }
            item.copy(
                displayName = ov?.title?.takeIf { it.isNotBlank() } ?: item.displayName,
                dateTakenMillis = ov?.dateTakenMillis ?: item.dateTakenMillis,
                isFavorite = item.uriKey in favSet,
                locationName = resolvedLocation,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val baseBundle: StateFlow<BaseMediaBundle> = combine(
        realMedia,
        mediaStateMap,
        _uiState.map { it.glassSettings.sortOrder },
    ) { real, states, sortOrder ->
        val sorted = when (sortOrder) {
            SortOrder.NEWEST -> real.sortedByDescending { it.dateTakenMillis }
            SortOrder.OLDEST -> real.sortedBy { it.dateTakenMillis }
            SortOrder.NAME -> real.sortedBy { it.displayName.lowercase(Locale.ROOT) }
        }
        BaseMediaBundle(sorted, states, sortOrder)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        BaseMediaBundle(emptyList(), emptyMap(), SortOrder.NEWEST),
    )

    val allMedia: StateFlow<List<MediaItem>> = baseBundle
        .map { bundle ->
            bundle.sourceItems.filter { item ->
                val status = bundle.states[item.uriKey]?.status
                status != MonoPhotoDatabase.STATUS_HIDDEN &&
                    status != MonoPhotoDatabase.STATUS_PRIVATE &&
                    status != MonoPhotoDatabase.STATUS_TRASHED
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenItems: StateFlow<List<MediaItem>> = baseBundle
        .map { bundle ->
            bundle.sourceItems.filter {
                bundle.states[it.uriKey]?.status == MonoPhotoDatabase.STATUS_HIDDEN
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val privateItems: StateFlow<List<MediaItem>> = baseBundle
        .map { bundle ->
            bundle.sourceItems.filter {
                bundle.states[it.uriKey]?.status == MonoPhotoDatabase.STATUS_PRIVATE
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedItems: StateFlow<List<MediaItem>> = baseBundle
        .map { bundle ->
            bundle.sourceItems.mapNotNull { item ->
                val state = bundle.states[item.uriKey]
                if (state?.status == MonoPhotoDatabase.STATUS_TRASHED) {
                    val trashed = item.copy(trashedAtMillis = state.updatedAtMillis)
                    if (trashed.daysRemainingInTrash > 0) trashed else null
                } else {
                    null
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val restoredUriKeys: StateFlow<Set<String>> = mediaStateMap
        .map { states ->
            states.values
                .filter { it.status == MonoPhotoDatabase.STATUS_RESTORED }
                .map { it.uriKey }
                .toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val recentTodayAndYesterday: StateFlow<Pair<List<MediaItem>, List<MediaItem>>> = allMedia
        .map { items -> MediaRepository.splitTodayAndYesterday(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<MediaItem>() to emptyList())

    val dateSections: StateFlow<List<DateGroupSection>> = allMedia
        .map { items -> MediaRepository.groupItemsByDate(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumSummary>> = combine(
        allMedia,
        albumAssignments,
        restoredUriKeys,
    ) { items, assignments, restored ->
        MediaRepository.buildAlbums(items, assignments, restored)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albumPreviewMap: StateFlow<Map<AlbumType, List<MediaItem>>> = combine(
        allMedia,
        albumAssignments,
        restoredUriKeys,
    ) { items, assignments, restored ->
        AlbumType.entries.associateWith { type ->
            items.filter { MediaRepository.matchesAlbum(it, type, assignments, restored) }.take(4)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val favorites: StateFlow<List<MediaItem>> = allMedia
        .map { items -> items.filter { it.isFavorite } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAlbumItems: StateFlow<List<MediaItem>> = combine(
        allMedia,
        albumAssignments,
        restoredUriKeys,
        _uiState.map { it.selectedAlbum },
    ) { media, assignments, restored, album ->
        if (album == null) emptyList()
        else media.filter { MediaRepository.matchesAlbum(it, album, assignments, restored) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val peopleGroups: StateFlow<List<PersonGroup>> = combine(
        allMedia,
        metaRepository.people,
        metaRepository.personTags,
    ) { media, dbPeople, dbTags ->
        if (dbPeople.isNotEmpty()) {
            val mediaByUri = media.associateBy { it.uriKey }
            dbPeople.map { person ->
                val tagged = dbTags
                    .filter { it.personId == person.personId }
                    .mapNotNull { mediaByUri[it.uriKey] }
                PersonGroup(
                    personId = person.personId,
                    name = person.name,
                    coverUriKey = person.coverUriKey ?: tagged.firstOrNull()?.uriKey,
                    items = tagged,
                )
            }
        } else {
            emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classifications: StateFlow<List<ClassificationSummary>> = combine(
        allMedia,
        metaRepository.personTags,
    ) { media, dbTags ->
        val taggedUris = dbTags.map { it.uriKey }.toSet()
        SmartGalleryTools.buildClassifications(media, taggedUris)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val locationGroups: StateFlow<List<LocationGroup>> = allMedia
        .map { media -> SmartGalleryTools.buildLocationGroups(media) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cleanupBuckets: StateFlow<Map<CleanupBucket, List<MediaItem>>> = allMedia
        .map { media -> SmartGalleryTools.buildCleanupBuckets(media) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val cleanupTotalCount: StateFlow<Int> = cleanupBuckets
        .map { buckets -> buckets.values.flatten().distinctBy { it.uriKey }.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val selectedItems: StateFlow<List<MediaItem>> = combine(
        baseBundle,
        _uiState.map { it.selectedUriKeys },
    ) { bundle, keys ->
        if (keys.isEmpty()) emptyList()
        else bundle.sourceItems.filter { it.uriKey in keys }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<List<MediaItem>> = combine(
        allMedia,
        _queryFlow,
        _uiState.map { it.searchFilter },
    ) { media, query, filter ->
        val trimmed = query.trim().lowercase(Locale.ROOT)
        val (todayList, yesterdayList) = if (trimmed == "today" || trimmed == "yesterday") {
            MediaRepository.splitTodayAndYesterday(media)
        } else {
            emptyList<MediaItem>() to emptyList()
        }
        media.filter { item ->
            val chipMatch = when (filter) {
                SearchFilter.ALL -> true
                SearchFilter.PHOTOS -> !item.isVideo
                SearchFilter.VIDEOS -> item.isVideo
                SearchFilter.CAMERA -> MediaRepository.matchesAlbum(item, AlbumType.CAMERA)
                SearchFilter.SCREENSHOTS -> MediaRepository.matchesAlbum(item, AlbumType.SCREENSHOTS)
                SearchFilter.FAVORITES -> item.isFavorite
            }
            val textMatch = when {
                trimmed.isEmpty() -> true
                trimmed == "today" -> item in todayList
                trimmed == "yesterday" -> item in yesterdayList
                trimmed == "video" || trimmed == "videos" -> item.isVideo
                trimmed == "fav" || trimmed == "favorite" || trimmed == "favorites" -> item.isFavorite
                trimmed == "camera" -> MediaRepository.matchesAlbum(item, AlbumType.CAMERA)
                trimmed == "screenshot" || trimmed == "screenshots" -> MediaRepository.matchesAlbum(item, AlbumType.SCREENSHOTS)
                else -> item.displayName.lowercase(Locale.ROOT).contains(trimmed) ||
                    item.folderName.lowercase(Locale.ROOT).contains(trimmed) ||
                    item.relativePath.lowercase(Locale.ROOT).contains(trimmed) ||
                    (item.locationName?.lowercase(Locale.ROOT)?.contains(trimmed) == true)
            }
            chipMatch && textMatch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshPermissionsAndMedia()
        viewModelScope.launch {
            mediaRepository.observeMediaStoreChanges()
                .collect {
                    if (mediaRepository.checkPermissionStatus() != PermissionStatus.DENIED) {
                        loadDeviceMedia()
                    }
                }
        }
    }

    fun refreshPermissionsAndMedia(markRequested: Boolean = false) {
        val status = mediaRepository.checkPermissionStatus()
        if (markRequested) {
            prefs.saveHasRequestedPermission(true)
        }
        val shouldShowLoading = status != PermissionStatus.DENIED && _deviceMedia.value.isEmpty()
        _uiState.update {
            it.copy(
                permissionStatus = status,
                isLoading = if (status == PermissionStatus.DENIED) false else (it.isLoading || shouldShowLoading),
                hasRequestedPermissionOnce = it.hasRequestedPermissionOnce || markRequested,
            )
        }
        if (status != PermissionStatus.DENIED) {
            loadDeviceMedia()
        } else {
            loadMediaRequestSeq++
            _deviceMedia.value = emptyList()
        }
    }

    private fun loadDeviceMedia() {
        val reqId = ++loadMediaRequestSeq
        viewModelScope.launch {
            if (_deviceMedia.value.isEmpty()) {
                _uiState.update { it.copy(isLoading = true) }
            }
            try {
                val result = mediaRepository.queryDeviceMedia()
                if (reqId == loadMediaRequestSeq) {
                    _deviceMedia.value = result
                    _uiState.update { it.copy(isLoading = false) }
                    resolveExifLocationsAsync(result)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                if (reqId == loadMediaRequestSeq) {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun resolveExifLocationsAsync(items: List<MediaItem>) {
        val candidates = items.filterNot { it.isVideo || it.isDemo }.take(80)
        if (candidates.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val found = mutableMapOf<String, String>()
            val existing = _resolvedLocations.value
            for (item in candidates) {
                if (item.uriKey in existing) continue
                val city = SmartGalleryTools.resolveOfflineLocation(context, item)
                if (!city.isNullOrBlank()) {
                    found[item.uriKey] = city
                }
            }
            if (found.isNotEmpty()) {
                _resolvedLocations.update { it + found }
            }
        }
    }

    private fun updateSettings(transform: (MonoGlassSettings) -> MonoGlassSettings) {
        _uiState.update { state ->
            val updated = transform(state.glassSettings)
            prefs.saveGlassSettings(updated)
            state.copy(glassSettings = updated)
        }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setBackdropMode(mode: BackdropMode) = updateSettings { it.copy(backdropMode = mode) }
    fun setBlurIntensity(value: Float) = updateSettings { it.copy(blurIntensity = value.coerceIn(0f, 1f)) }
    fun setBackdropOpacity(value: Float) = updateSettings { it.copy(backdropOpacity = value.coerceIn(0.2f, 1f)) }
    fun setGlassTransparency(value: Float) = updateSettings { it.copy(glassTransparency = value.coerceIn(0.1f, 0.95f)) }
    fun setSpecularHighlight(value: Float) = updateSettings { it.copy(specularHighlight = value.coerceIn(0.1f, 1f)) }
    fun setGlowOnTouch(enabled: Boolean) = updateSettings { it.copy(glowOnTouch = enabled) }
    fun setGridColumns(cols: Int) = updateSettings { it.copy(gridColumns = cols.coerceIn(3, 5)) }
    fun setCardStyle(style: CardStyle) = updateSettings { it.copy(cardStyle = style) }
    fun setSortOrder(order: SortOrder) = updateSettings { it.copy(sortOrder = order) }

    fun selectTab(tab: MainTab) {
        exitSelectionMode()
        _uiState.update {
            it.copy(
                activeTab = tab,
                selectedAlbum = if (tab == MainTab.ALBUMS) it.selectedAlbum else null,
                albumOverlay = if (tab == MainTab.ALBUMS) it.albumOverlay else null,
                selectedCategory = null,
                selectedPersonId = null,
                selectedLocationCity = null,
                isPrivateUnlocked = if (tab != MainTab.ALBUMS) false else it.isPrivateUnlocked,
            )
        }
    }

    fun openAlbum(album: AlbumType) {
        exitSelectionMode()
        _uiState.update {
            it.copy(
                activeTab = MainTab.ALBUMS,
                selectedAlbum = album,
                albumOverlay = null,
            )
        }
    }

    fun closeAlbum() {
        exitSelectionMode()
        _uiState.update { it.copy(selectedAlbum = null) }
    }

    // ---- Smart Albums & Overlays ----

    fun openAlbumOverlay(overlay: AlbumOverlayScreen) {
        exitSelectionMode()
        if (overlay == AlbumOverlayScreen.PRIVATE_SPACE) {
            requestOpenPrivateSpace()
            return
        }
        _uiState.update {
            it.copy(
                activeTab = MainTab.ALBUMS,
                selectedAlbum = null,
                albumOverlay = overlay,
                selectedCategory = null,
                selectedPersonId = null,
                selectedLocationCity = null,
            )
        }
    }

    fun closeAlbumOverlay() {
        exitSelectionMode()
        _uiState.update { state ->
            when {
                state.selectedCategory != null -> state.copy(selectedCategory = null)
                state.selectedPersonId != null -> state.copy(selectedPersonId = null)
                state.selectedLocationCity != null -> state.copy(selectedLocationCity = null)
                state.albumOverlay == AlbumOverlayScreen.PEOPLE || state.albumOverlay == AlbumOverlayScreen.LOCATION ->
                    state.copy(albumOverlay = AlbumOverlayScreen.CLASSIFICATION)
                else -> state.copy(
                    albumOverlay = null,
                    isPrivateUnlocked = if (state.albumOverlay == AlbumOverlayScreen.PRIVATE_SPACE) false else state.isPrivateUnlocked,
                )
            }
        }
    }

    fun selectSmartCategory(category: SmartCategory) {
        exitSelectionMode()
        when (category) {
            SmartCategory.PEOPLE -> _uiState.update {
                it.copy(albumOverlay = AlbumOverlayScreen.PEOPLE, selectedCategory = null, selectedPersonId = null)
            }
            SmartCategory.LOCATION -> _uiState.update {
                it.copy(albumOverlay = AlbumOverlayScreen.LOCATION, selectedCategory = null, selectedLocationCity = null)
            }
            else -> _uiState.update {
                it.copy(albumOverlay = AlbumOverlayScreen.CLASSIFICATION, selectedCategory = category)
            }
        }
    }

    fun selectPerson(personId: String) {
        exitSelectionMode()
        _uiState.update { it.copy(selectedPersonId = personId) }
    }

    fun selectLocationCity(city: String) {
        exitSelectionMode()
        _uiState.update { it.copy(selectedLocationCity = city) }
    }

    fun showAddPersonDialog() = _uiState.update { it.copy(showAddPersonDialog = true) }
    fun dismissAddPersonDialog() = _uiState.update { it.copy(showAddPersonDialog = false) }

    fun addPerson(name: String, selectedUris: List<String>) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            metaRepository.addPerson(
                personId = "p_${UUID.randomUUID().toString().take(8)}",
                name = clean,
                coverUriKey = selectedUris.firstOrNull(),
                taggedUris = selectedUris,
            )
            _uiState.update { it.copy(showAddPersonDialog = false) }
            _events.emit(UiEvent.Toast("Added $clean"))
        }
    }

    fun deletePeople(personIds: List<String>) {
        if (personIds.isEmpty()) return
        viewModelScope.launch {
            metaRepository.deletePeople(personIds)
            _events.emit(UiEvent.Toast("Removed ${personIds.size} person(s)"))
        }
    }

    // ---- Multi-Select Actions ----

    fun enterSelectionMode(scopeItems: List<MediaItem>, initialItem: MediaItem? = null) {
        if (scopeItems.isEmpty() && initialItem == null) return
        val initialKeys = initialItem?.let { setOf(it.uriKey) } ?: emptySet()
        _uiState.update {
            it.copy(
                isSelectionMode = true,
                selectionScopeItems = scopeItems,
                selectedUriKeys = initialKeys,
                showMoreMenu = false,
            )
        }
    }

    fun toggleSelection(item: MediaItem, scopeItems: List<MediaItem>? = null) {
        _uiState.update { state ->
            val nextKeys = state.selectedUriKeys.toMutableSet()
            if (item.uriKey in nextKeys) nextKeys.remove(item.uriKey) else nextKeys.add(item.uriKey)
            state.copy(
                isSelectionMode = true,
                selectedUriKeys = nextKeys,
                selectionScopeItems = scopeItems ?: state.selectionScopeItems,
            )
        }
    }

    fun toggleSelectAll() {
        _uiState.update { state ->
            val scopeKeys = state.selectionScopeItems.map { it.uriKey }.toSet()
            val allSelected = scopeKeys.isNotEmpty() && state.selectedUriKeys.containsAll(scopeKeys)
            state.copy(selectedUriKeys = if (allSelected) emptySet() else scopeKeys)
        }
    }

    fun exitSelectionMode() {
        _uiState.update {
            it.copy(
                isSelectionMode = false,
                selectedUriKeys = emptySet(),
                selectionScopeItems = emptyList(),
                showMoreMenu = false,
                albumPickerMode = null,
                showCreateDialog = false,
            )
        }
    }

    fun toggleMoreMenu(show: Boolean) {
        _uiState.update { it.copy(showMoreMenu = show) }
    }

    fun openAlbumPicker(mode: AlbumPickerAction = AlbumPickerAction.MOVE) {
        if (_uiState.value.selectedUriKeys.isEmpty()) {
            emitToast("Select items first")
            return
        }
        _uiState.update { it.copy(albumPickerMode = mode, showMoreMenu = false) }
    }

    fun dismissAlbumPicker() {
        _uiState.update { it.copy(albumPickerMode = null) }
    }

    fun openCreateDialog() {
        if (_uiState.value.selectedUriKeys.isEmpty()) {
            emitToast("Select 1 photo to edit or 2–4 for a collage")
            return
        }
        _uiState.update { it.copy(showCreateDialog = true, showMoreMenu = false) }
    }

    fun dismissCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = false) }
    }

    fun shareSelected() {
        val items = currentSelectedItems()
        if (items.isEmpty()) {
            emitToast("Select items to share")
            return
        }
        SmartGalleryTools.shareMediaItems(context, items)
    }

    fun moveOrCopySelected(targetAlbum: AlbumType, isMove: Boolean) {
        val keys = _uiState.value.selectedUriKeys.toList()
        if (keys.isEmpty()) return
        viewModelScope.launch {
            metaRepository.assignToAlbum(keys, targetAlbum, isMove = isMove)
            val verb = if (isMove) "Moved" else "Copied"
            _events.emit(UiEvent.Toast("$verb ${keys.size} item(s) to ${targetAlbum.title}"))
            exitSelectionMode()
        }
    }

    fun editSelectedSingle() {
        val photo = currentSelectedItems().firstOrNull { !it.isVideo }
        if (photo == null) {
            emitToast("Select a photo to edit")
            return
        }
        exitSelectionMode()
        openEditor(photo)
    }

    fun createCollageFromSelected() {
        val photos = currentSelectedItems().filterNot { it.isVideo }.take(4)
        if (photos.size < 2) {
            emitToast("Select 2 to 4 photos for a collage")
            return
        }
        _uiState.update { it.copy(showCreateDialog = false) }
        viewModelScope.launch {
            val saved = SmartGalleryTools.createCollage(context, photos)
            if (saved != null) {
                loadDeviceMedia()
                _events.emit(UiEvent.SaveCelebration(SaveCelebrationType.COLLAGE))
                _events.emit(UiEvent.Toast("Collage saved to Pictures/MonoPhoto"))
                exitSelectionMode()
            } else {
                _events.emit(UiEvent.Toast("Couldn't create collage"))
            }
        }
    }

    fun trashSelected() {
        val keys = _uiState.value.selectedUriKeys.toList()
        if (keys.isEmpty()) {
            emitToast("Select items to delete")
            return
        }
        viewModelScope.launch {
            metaRepository.setMediaStatus(keys, MonoPhotoDatabase.STATUS_TRASHED)
            _events.emit(UiEvent.Toast("Moved ${keys.size} item(s) to Recently deleted (30 days)"))
            exitSelectionMode()
        }
    }

    fun hideSelected() {
        val keys = _uiState.value.selectedUriKeys.toList()
        if (keys.isEmpty()) return
        viewModelScope.launch {
            metaRepository.setMediaStatus(keys, MonoPhotoDatabase.STATUS_HIDDEN)
            _events.emit(UiEvent.Toast("Hidden ${keys.size} item(s)"))
            exitSelectionMode()
        }
    }

    fun requestMoveToPrivate() {
        val keys = _uiState.value.selectedUriKeys.toList()
        if (keys.isEmpty()) return
        _uiState.update { it.copy(showMoreMenu = false) }
        if (!prefs.hasPrivatePin()) {
            _uiState.update {
                it.copy(
                    pinModalMode = PinModalMode.SETUP_PRIVATE_MOVE,
                    pinError = null,
                    pendingPrivateMoveUris = keys,
                )
            }
        } else {
            viewModelScope.launch {
                metaRepository.setMediaStatus(keys, MonoPhotoDatabase.STATUS_PRIVATE)
                _events.emit(UiEvent.Toast("Moved ${keys.size} item(s) to Private Space"))
                exitSelectionMode()
            }
        }
    }

    fun copySelectedToClipboard() {
        val items = currentSelectedItems()
        _uiState.update { it.copy(showMoreMenu = false) }
        val ok = SmartGalleryTools.copyUrisToClipboard(context, items)
        emitToast(if (ok) "Copied to clipboard" else "Couldn't copy items")
    }

    fun exportSelectedToPdf() {
        val items = currentSelectedItems()
        _uiState.update { it.copy(showMoreMenu = false) }
        if (items.none { !it.isVideo }) {
            emitToast("Select at least one photo for PDF")
            return
        }
        viewModelScope.launch {
            val uri = SmartGalleryTools.exportPhotosToPdf(context, items)
            if (uri != null) {
                _events.emit(UiEvent.Toast("Saved PDF to Downloads/MonoPhoto"))
                exitSelectionMode()
            } else {
                _events.emit(UiEvent.Toast("Couldn't export PDF"))
            }
        }
    }

    fun printSelected() {
        val items = currentSelectedItems()
        _uiState.update { it.copy(showMoreMenu = false) }
        if (items.none { !it.isVideo }) {
            emitToast("Select at least one photo to print")
            return
        }
        SmartGalleryTools.printPhotos(context, items)
    }

    // ---- Vault / Trash / Hidden Actions ----

    fun requestOpenPrivateSpace() {
        val mode = if (prefs.hasPrivatePin()) {
            PinModalMode.UNLOCK_PRIVATE_SPACE
        } else {
            PinModalMode.SETUP_PRIVATE_OPEN
        }
        _uiState.update { it.copy(pinModalMode = mode, pinError = null) }
    }

    fun dismissPinModal() {
        _uiState.update { it.copy(pinModalMode = null, pinError = null, pendingPrivateMoveUris = emptyList()) }
    }

    fun submitPrivatePin(pin: String): Boolean {
        val mode = _uiState.value.pinModalMode ?: return false
        return when (mode) {
            PinModalMode.UNLOCK_PRIVATE_SPACE -> {
                if (prefs.verifyPrivatePin(pin)) {
                    _uiState.update {
                        it.copy(
                            pinModalMode = null,
                            pinError = null,
                            isPrivateUnlocked = true,
                            activeTab = MainTab.ALBUMS,
                            selectedAlbum = null,
                            albumOverlay = AlbumOverlayScreen.PRIVATE_SPACE,
                        )
                    }
                    true
                } else {
                    _uiState.update { it.copy(pinError = "Incorrect PIN. Try again.") }
                    false
                }
            }
            PinModalMode.SETUP_PRIVATE_MOVE -> {
                prefs.savePrivatePin(pin)
                val uris = _uiState.value.pendingPrivateMoveUris
                _uiState.update {
                    it.copy(
                        pinModalMode = null,
                        pinError = null,
                        pendingPrivateMoveUris = emptyList(),
                        isPrivateUnlocked = true,
                    )
                }
                viewModelScope.launch {
                    metaRepository.setMediaStatus(uris, MonoPhotoDatabase.STATUS_PRIVATE)
                    _events.emit(UiEvent.Toast("PIN saved • Moved ${uris.size} item(s) to Private Space"))
                    exitSelectionMode()
                }
                true
            }
            PinModalMode.SETUP_PRIVATE_OPEN -> {
                prefs.savePrivatePin(pin)
                _uiState.update {
                    it.copy(
                        pinModalMode = null,
                        pinError = null,
                        isPrivateUnlocked = true,
                        activeTab = MainTab.ALBUMS,
                        selectedAlbum = null,
                        albumOverlay = AlbumOverlayScreen.PRIVATE_SPACE,
                    )
                }
                emitToast("Private Space PIN set")
                true
            }
        }
    }

    fun restoreFromTrash(items: List<MediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            metaRepository.setMediaStatus(items.map { it.uriKey }, MonoPhotoDatabase.STATUS_RESTORED)
            _events.emit(UiEvent.Toast("Restored ${items.size} item(s)"))
            exitSelectionMode()
        }
    }

    fun permanentlyDeleteItems(items: List<MediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val keys = items.map { it.uriKey }
            metaRepository.clearMediaStates(keys)
            metaRepository.clearAlbumAssignments(keys)
            var deletedReal = 0
            for (item in items) {
                if (item.isDemo) continue
                if (item.isImported || item.mediaStoreId == null) {
                    metaRepository.removeImported(item.uriKey)
                    metaRepository.removeFavorite(item.uriKey)
                    deletedReal++
                } else {
                    when (val res = mediaRepository.deleteMediaItem(item)) {
                        is DeleteResult.Deleted -> {
                            metaRepository.removeFavorite(item.uriKey)
                            deletedReal++
                        }
                        is DeleteResult.NeedsDeleteConsent -> {
                            _events.emit(UiEvent.LaunchDeleteConsent(res.intentSender, res.item))
                        }
                        is DeleteResult.Failure -> Unit
                    }
                }
            }
            if (deletedReal > 0) loadDeviceMedia()
            _events.emit(
                UiEvent.Toast(
                    if (items.all { it.isDemo }) "Removed from Recently deleted"
                    else "Permanently deleted ${items.size} item(s)",
                ),
            )
            exitSelectionMode()
        }
    }

    fun emptyTrash() {
        permanentlyDeleteItems(trashedItems.value)
    }

    fun unhideItems(items: List<MediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            metaRepository.clearMediaStates(items.map { it.uriKey })
            _events.emit(UiEvent.Toast("Unhidden ${items.size} item(s)"))
            exitSelectionMode()
        }
    }

    fun removeFromPrivate(items: List<MediaItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            metaRepository.clearMediaStates(items.map { it.uriKey })
            _events.emit(UiEvent.Toast("Removed ${items.size} item(s) from Private Space"))
            exitSelectionMode()
        }
    }

    private fun currentSelectedItems(): List<MediaItem> {
        val keys = _uiState.value.selectedUriKeys
        return baseBundle.value.sourceItems.filter { it.uriKey in keys }
    }

    private fun emitToast(message: String) {
        viewModelScope.launch { _events.emit(UiEvent.Toast(message)) }
    }

    // ---- Navigation / Settings / Search ----

    fun openSettings() {
        exitSelectionMode()
        _uiState.update { it.copy(showSettingsScreen = true, showSearchSheet = false) }
    }

    fun closeSettings() {
        _uiState.update {
            it.copy(
                showSettingsScreen = false,
                showAppInfoScreen = false,
                showAboutScreen = false,
            )
        }
    }

    fun openAppInfoScreen() {
        _uiState.update { it.copy(showAppInfoScreen = true) }
        refreshStorageStats()
        refreshCloudSyncStatus()
    }

    fun closeAppInfoScreen() {
        _uiState.update { it.copy(showAppInfoScreen = false) }
    }

    fun openAboutScreen() {
        _uiState.update { it.copy(showAboutScreen = true) }
        refreshCloudSyncStatus()
    }

    fun closeAboutScreen() {
        _uiState.update { it.copy(showAboutScreen = false, showUpdatesDialog = false) }
    }

    fun setCloudSyncOptIn(enabled: Boolean) {
        prefs.saveCloudSyncOptIn(enabled)
        _uiState.update {
            it.copy(cloudSyncStatus = it.cloudSyncStatus.copy(isOptInEnabled = enabled))
        }
        refreshCloudSyncStatus()
        emitToast(
            context.getString(
                if (enabled) R.string.cloud_sync_enabled_toast
                else R.string.cloud_sync_disabled_toast,
            ),
        )
    }

    fun refreshCloudSyncStatus(showToast: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(cloudSyncStatus = it.cloudSyncStatus.copy(isChecking = true))
            }
            val (firebaseReady, networkConnected) = withContext(Dispatchers.IO) {
                val ready = ensureFirebaseInitialized(context)
                val connected = checkNetworkConnected()
                ready to connected
            }
            val checkedAt = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    cloudSyncStatus = it.cloudSyncStatus.copy(
                        isFirebaseReady = firebaseReady,
                        isNetworkConnected = networkConnected,
                        isChecking = false,
                        lastCheckedAtMillis = checkedAt,
                    ),
                )
            }
            if (showToast) {
                emitToast(context.getString(R.string.cloud_sync_refreshed_toast))
            }
        }
    }

    private fun checkNetworkConnected(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) { computeStorageStats() }
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearAppCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val imageLoader = Coil.imageLoader(context)
                imageLoader.memoryCache?.clear()
                imageLoader.diskCache?.clear()
                deleteDirContents(context.cacheDir)
                context.externalCacheDirs?.filterNotNull()?.forEach { deleteDirContents(it) }
                context.externalCacheDir?.let { deleteDirContents(it) }
            }
            val updated = withContext(Dispatchers.IO) { computeStorageStats() }
            _uiState.update {
                it.copy(storageStats = updated.copy(cacheBytes = 0L, isLoading = false))
            }
            emitToast(context.getString(R.string.app_info_cache_cleared_toast))
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearAppData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.clearAllTables()
                prefs.clearAllData()
                val imageLoader = Coil.imageLoader(context)
                imageLoader.memoryCache?.clear()
                imageLoader.diskCache?.clear()
                deleteDirContents(context.cacheDir)
                context.externalCacheDirs?.filterNotNull()?.forEach { deleteDirContents(it) }
                context.externalCacheDir?.let { deleteDirContents(it) }
            }
            _queryFlow.value = ""
            _resolvedLocations.value = emptyMap()
            val updated = withContext(Dispatchers.IO) { computeStorageStats() }
            _uiState.update {
                it.copy(
                    glassSettings = MonoGlassSettings(),
                    recentSearches = emptyList(),
                    hasRequestedPermissionOnce = false,
                    isPrivateUnlocked = false,
                    searchQuery = "",
                    selectedAlbum = null,
                    albumOverlay = null,
                    selectedCategory = null,
                    selectedPersonId = null,
                    selectedLocationCity = null,
                    storageStats = updated.copy(cacheBytes = 0L, isLoading = false),
                    cloudSyncStatus = it.cloudSyncStatus.copy(isOptInEnabled = false),
                )
            }
            emitToast(context.getString(R.string.app_info_data_cleared_toast))
        }
    }

    private fun computeStorageStats(): StorageStats {
        val appInfo = context.applicationInfo
        var apkBytes = 0L
        appInfo.sourceDir?.let { path ->
            val f = File(path)
            if (f.exists()) apkBytes += f.length()
        }
        appInfo.splitSourceDirs?.forEach { path ->
            val f = File(path)
            if (f.exists()) apkBytes += f.length()
        }

        val dataRoot = appInfo.dataDir?.let { File(it) }
        val dbDir = context.getDatabasePath("mono_photo_meta.db").parentFile
        val prefsDir = dataRoot?.let { File(it, "shared_prefs") }
        val noBackupDir = context.noBackupFilesDir
        val dataBytes = calculateDirSize(context.filesDir) +
            calculateDirSize(dbDir) +
            calculateDirSize(prefsDir) +
            calculateDirSize(noBackupDir)

        val externalCacheSet = LinkedHashSet<File>()
        context.externalCacheDir?.let { externalCacheSet.add(it) }
        context.externalCacheDirs?.filterNotNull()?.let { externalCacheSet.addAll(it) }
        val cacheBytes = calculateDirSize(context.cacheDir) +
            externalCacheSet.sumOf { calculateDirSize(it) }

        return StorageStats(
            appBytes = apkBytes,
            dataBytes = dataBytes,
            cacheBytes = cacheBytes,
            isLoading = false,
        )
    }

    private fun calculateDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        var total = 0L
        dir.listFiles()?.forEach { child ->
            total += if (child.isDirectory) calculateDirSize(child) else child.length()
        }
        return total
    }

    private fun deleteDirContents(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                child.deleteRecursively()
            } else {
                child.delete()
            }
        }
    }

    fun openSearchSheet() {
        _uiState.update { it.copy(showSearchSheet = true) }
    }

    fun closeSearchSheet() {
        _uiState.update { it.copy(showSearchSheet = false) }
    }

    fun showUpdatesDialog() {
        _uiState.update { it.copy(showUpdatesDialog = true) }
    }

    fun dismissUpdatesDialog() {
        _uiState.update { it.copy(showUpdatesDialog = false) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        _queryFlow.value = query
    }

    fun commitRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + _uiState.value.recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
        prefs.saveRecentSearches(next)
        _uiState.update { it.copy(recentSearches = next) }
    }

    fun clearRecentSearches() {
        prefs.saveRecentSearches(emptyList())
        _uiState.update { it.copy(recentSearches = emptyList()) }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        _uiState.update { it.copy(searchFilter = filter) }
    }

    fun importPickedMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val entities = mediaRepository.inspectImportedUris(uris)
            if (entities.isNotEmpty()) {
                metaRepository.addImported(entities)
                val msg = if (entities.size == 1) "Imported 1 item" else "Imported ${entities.size} items"
                _events.emit(UiEvent.Toast(msg))
            }
        }
    }

    fun openViewer(items: List<MediaItem>, startIndex: Int) {
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        _uiState.update {
            it.copy(
                viewerItemList = items,
                viewerInitialIndex = safeIndex,
                isViewerOpen = true,
                showSearchSheet = false,
            )
        }
    }

    fun closeViewer() {
        _uiState.update { it.copy(isViewerOpen = false, editingItem = null, editingVideoItem = null) }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            metaRepository.toggleFavorite(item.uriKey, item.isFavorite)
            _uiState.update { state ->
                if (!state.isViewerOpen) state
                else state.copy(
                    viewerItemList = state.viewerItemList.map {
                        if (it.uriKey == item.uriKey) it.copy(isFavorite = !item.isFavorite) else it
                    },
                )
            }
        }
    }

    fun savePhotoMetadata(
        item: MediaItem,
        title: String,
        dateTakenMillis: Long,
        locationTag: String,
    ) {
        val cleanTitle = title.trim().ifBlank { item.displayName }
        val cleanLocation = locationTag.trim()
        val safeDate = if (dateTakenMillis > 0L) dateTakenMillis else item.dateTakenMillis
        viewModelScope.launch {
            metaRepository.saveMetadataOverride(
                uriKey = item.uriKey,
                title = cleanTitle,
                dateTakenMillis = safeDate,
                locationName = cleanLocation,
            )
            _uiState.update { state ->
                if (!state.isViewerOpen) state
                else state.copy(
                    viewerItemList = state.viewerItemList.map {
                        if (it.uriKey == item.uriKey) {
                            it.copy(
                                displayName = cleanTitle,
                                dateTakenMillis = safeDate,
                                locationName = cleanLocation.ifBlank { null },
                            )
                        } else it
                    },
                )
            }
            _events.emit(UiEvent.Toast(context.getString(R.string.metadata_saved_toast)))
        }
    }

    fun requestDelete(item: MediaItem) {
        viewModelScope.launch {
            // Move to 30-day Recently Deleted first for safety
            metaRepository.setMediaStatus(listOf(item.uriKey), MonoPhotoDatabase.STATUS_TRASHED)
            removeFromViewerList(item.uriKey)
            _events.emit(UiEvent.Toast("Moved to Recently deleted (30 days)"))
        }
    }

    fun onDeleteConsentResult(granted: Boolean, item: MediaItem) {
        viewModelScope.launch {
            if (granted) {
                metaRepository.removeFavorite(item.uriKey)
                metaRepository.clearMediaStates(listOf(item.uriKey))
                removeFromViewerList(item.uriKey)
                loadDeviceMedia()
                _events.emit(UiEvent.Toast(context.getString(R.string.viewer_deleted)))
            }
        }
    }

    private fun removeFromViewerList(uriKey: String) {
        _uiState.update { state ->
            val updated = state.viewerItemList.filterNot { it.uriKey == uriKey }
            if (updated.isEmpty()) {
                state.copy(isViewerOpen = false, viewerItemList = emptyList(), viewerInitialIndex = 0)
            } else {
                state.copy(
                    viewerItemList = updated,
                    viewerInitialIndex = state.viewerInitialIndex.coerceIn(0, updated.lastIndex),
                )
            }
        }
    }

    fun openEditor(item: MediaItem) {
        if (item.isVideo) {
            _uiState.update { it.copy(editingVideoItem = item, editingItem = null) }
            return
        }
        _aiEnhanceState.value = AiEnhanceUiState.Idle
        _aiWatercolorState.value = AiWatercolorUiState.Idle
        _uiState.update { it.copy(editingItem = item, editingVideoItem = null) }
    }

    fun closeEditor() {
        _aiEnhanceState.value = AiEnhanceUiState.Idle
        _aiWatercolorState.value = AiWatercolorUiState.Idle
        _uiState.update { it.copy(editingItem = null, isSavingEdit = false) }
    }

    fun closeVideoEditor() {
        _uiState.update { it.copy(editingVideoItem = null, isSavingVideo = false, videoSavingLabel = null) }
    }

    fun saveVideoEdit(item: MediaItem, editState: VideoEditState) {
        if (_uiState.value.isSavingVideo) return
        _uiState.update {
            it.copy(
                isSavingVideo = true,
                videoSavingLabel = context.getString(R.string.video_editor_saving),
            )
        }
        viewModelScope.launch {
            val result = VideoEditProcessor.saveEditedVideo(context, item.uri, editState)
            when (result) {
                is VideoExportResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingVideo = false,
                            videoSavingLabel = null,
                            editingVideoItem = null,
                        )
                    }
                    loadDeviceMedia()
                    _events.emit(UiEvent.SaveCelebration(SaveCelebrationType.VIDEO))
                    emitToast(result.note ?: context.getString(R.string.video_editor_saved_toast))
                }
                is VideoExportResult.Failure -> {
                    _uiState.update { it.copy(isSavingVideo = false, videoSavingLabel = null) }
                    emitToast(result.message)
                }
            }
        }
    }

    fun exportVideoGif(item: MediaItem, editState: VideoEditState) {
        if (_uiState.value.isSavingVideo) return
        _uiState.update {
            it.copy(
                isSavingVideo = true,
                videoSavingLabel = context.getString(R.string.video_editor_exporting_gif),
            )
        }
        viewModelScope.launch {
            val result = VideoEditProcessor.exportGif(context, item.uri, editState)
            when (result) {
                is VideoExportResult.Success -> {
                    _uiState.update { it.copy(isSavingVideo = false, videoSavingLabel = null) }
                    loadDeviceMedia()
                    _events.emit(UiEvent.SaveCelebration(SaveCelebrationType.GIF))
                    emitToast(context.getString(R.string.video_editor_gif_saved_toast))
                }
                is VideoExportResult.Failure -> {
                    _uiState.update { it.copy(isSavingVideo = false, videoSavingLabel = null) }
                    emitToast(result.message)
                }
            }
        }
    }

    fun clearAiEnhanceState() {
        _aiEnhanceState.value = AiEnhanceUiState.Idle
    }

    fun clearAiWatercolorState() {
        _aiWatercolorState.value = AiWatercolorUiState.Idle
    }

    fun runAiWatercolor(item: MediaItem) {
        if (_aiWatercolorState.value is AiWatercolorUiState.Loading) return
        val reqId = ++aiWatercolorRequestSeq
        _aiWatercolorState.value = AiWatercolorUiState.Loading
        viewModelScope.launch {
            val sourceBitmap = PhotoEditRenderer.decodeOrientedSampledBitmap(context, item.uri, maxDim = 1024)
            if (sourceBitmap == null) {
                if (reqId == aiWatercolorRequestSeq && _uiState.value.editingItem?.uriKey == item.uriKey) {
                    _aiWatercolorState.value = AiWatercolorUiState.Error("Could not read image for AI Watercolor.")
                }
                return@launch
            }
            val result = try {
                GeminiWatercolorStylizer.stylize(context, sourceBitmap)
            } finally {
                sourceBitmap.recycle()
            }
            if (reqId != aiWatercolorRequestSeq || _uiState.value.editingItem?.uriKey != item.uriKey) {
                if (result is AiWatercolorResult.Success) {
                    result.bitmap.recycle()
                }
                return@launch
            }
            when (result) {
                is AiWatercolorResult.Success -> {
                    _aiWatercolorState.value = AiWatercolorUiState.Success(
                        bitmap = result.bitmap,
                        requestId = reqId,
                    )
                }
                is AiWatercolorResult.Error -> {
                    _aiWatercolorState.value = AiWatercolorUiState.Error(result.message)
                }
            }
        }
    }

    fun runAiEnhance(item: MediaItem, currentState: PhotoEditState) {
        if (_aiEnhanceState.value is AiEnhanceUiState.Loading) return
        val reqId = ++aiEnhanceRequestSeq
        _aiEnhanceState.value = AiEnhanceUiState.Loading
        viewModelScope.launch {
            val bitmap = PhotoEditRenderer.decodeOrientedSampledBitmap(context, item.uri, maxDim = 768)
            if (bitmap == null) {
                _aiEnhanceState.value = AiEnhanceUiState.Error("Could not read image for AI Enhance.")
                return@launch
            }
            val result = try {
                GeminiPhotoEnhancer.analyzePhoto(context, bitmap)
            } finally {
                bitmap.recycle()
            }
            // Ignore stale result if editor was closed or switched to another photo
            if (reqId != aiEnhanceRequestSeq || _uiState.value.editingItem?.uriKey != item.uriKey) {
                return@launch
            }
            when (result) {
                is AiEnhanceResult.Success -> {
                    val updated = GeminiPhotoEnhancer.applyToState(currentState, result)
                    _aiEnhanceState.value = AiEnhanceUiState.Success(
                        editState = updated,
                        summary = result.summary,
                        requestId = reqId,
                    )
                }
                is AiEnhanceResult.Error -> {
                    _aiEnhanceState.value = AiEnhanceUiState.Error(result.message)
                }
            }
        }
    }

    fun saveEdit(
        item: MediaItem,
        editState: PhotoEditState,
        choice: SaveChoice,
        skipConsent: Boolean = false,
        watercolorBitmap: Bitmap? = null,
        faceBlurConfig: com.monobhai.monophoto.data.FaceBlurConfig? = null,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingEdit = true) }
            when (
                val res = PhotoEditRenderer.saveEditedPhoto(
                    context = context,
                    item = item,
                    state = editState,
                    choice = choice,
                    skipWriteConsentRequest = skipConsent,
                    baseBitmapOverride = watercolorBitmap,
                    faceBlurConfig = faceBlurConfig,
                )
            ) {
                is EditorSaveResult.SuccessCopy -> {
                    _aiWatercolorState.value = AiWatercolorUiState.Idle
                    _uiState.update { it.copy(isSavingEdit = false, editingItem = null) }
                    loadDeviceMedia()
                    _events.emit(UiEvent.SaveCelebration(SaveCelebrationType.PHOTO))
                    val msg = if (res.readOnlyFallback) {
                        context.getString(R.string.editor_overwrite_readonly)
                    } else {
                        context.getString(R.string.editor_saved_copy)
                    }
                    _events.emit(UiEvent.Toast(msg))
                }
                is EditorSaveResult.SuccessOverwrite -> {
                    _aiWatercolorState.value = AiWatercolorUiState.Idle
                    _uiState.update { it.copy(isSavingEdit = false, editingItem = null) }
                    loadDeviceMedia()
                    _events.emit(UiEvent.SaveCelebration(SaveCelebrationType.PHOTO))
                    _events.emit(UiEvent.Toast(context.getString(R.string.editor_saved_overwrite)))
                }
                is EditorSaveResult.NeedsWriteConsent -> {
                    _uiState.update { it.copy(isSavingEdit = false) }
                    _events.emit(UiEvent.LaunchWriteConsent(res.intentSender, res.item, res.state))
                }
                is EditorSaveResult.Failure -> {
                    _uiState.update { it.copy(isSavingEdit = false) }
                    _events.emit(UiEvent.Toast(context.getString(R.string.editor_save_error)))
                }
            }
        }
    }

    fun saveCollage(
        photoUris: List<Uri>,
        options: SmartGalleryTools.CollageStyleOptions,
    ) {
        if (photoUris.size < 2) {
            emitToast(context.getString(R.string.collage_min_photos_toast))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingEdit = true) }
            val saved = SmartGalleryTools.createStyledCollage(context, photoUris, options)
            if (saved != null) {
                _uiState.update { it.copy(isSavingEdit = false, editingItem = null) }
                loadDeviceMedia()
                _events.emit(UiEvent.SaveCelebration(SaveCelebrationType.COLLAGE))
                _events.emit(UiEvent.Toast(context.getString(R.string.collage_saved_toast)))
            } else {
                _uiState.update { it.copy(isSavingEdit = false) }
                _events.emit(UiEvent.Toast(context.getString(R.string.collage_error_toast)))
            }
        }
    }
}
