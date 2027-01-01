package com.monobhai.monophoto

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.monobhai.monophoto.ai.configureAppCheck
import com.monobhai.monophoto.data.AlbumOverlayScreen
import com.monobhai.monophoto.data.FaceBlurConfig
import com.monobhai.monophoto.data.MainTab
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.PermissionStatus
import com.monobhai.monophoto.data.PhotoEditState
import com.monobhai.monophoto.data.SaveChoice
import com.monobhai.monophoto.ui.AiWatercolorUiState
import com.monobhai.monophoto.ui.GalleryViewModel
import com.monobhai.monophoto.ui.UiEvent
import com.monobhai.monophoto.ui.components.AlbumPickerGlassDialog
import com.monobhai.monophoto.ui.components.CreateOptionsGlassDialog
import com.monobhai.monophoto.ui.components.FloatingGlassBottomNav
import com.monobhai.monophoto.ui.components.FloatingSearchAskPill
import com.monobhai.monophoto.ui.components.FloatingSelectionActionBar
import com.monobhai.monophoto.ui.components.FrostedSelectionTopBar
import com.monobhai.monophoto.ui.components.GlassNavigationRail
import com.monobhai.monophoto.ui.components.MonoFloatingTopBar
import com.monobhai.monophoto.ui.components.MonoGlassDrawerContent
import com.monobhai.monophoto.ui.components.PrivatePinKeypadDialog
import com.monobhai.monophoto.ui.components.SaveCelebrationType
import com.monobhai.monophoto.ui.components.SaveParticleOverlay
import com.monobhai.monophoto.ui.screens.AboutMonoPhotoScreen
import com.monobhai.monophoto.ui.screens.AboutScreen
import com.monobhai.monophoto.ui.screens.AppInfoStorageScreen
import com.monobhai.monophoto.ui.screens.AlbumsScreen
import com.monobhai.monophoto.ui.screens.CleanupSuggestionsScreen
import com.monobhai.monophoto.ui.screens.FavoritesScreen
import com.monobhai.monophoto.ui.screens.FrostedSearchSheetOverlay
import com.monobhai.monophoto.ui.screens.IntelligentClassificationScreen
import com.monobhai.monophoto.ui.screens.LocationScreen
import com.monobhai.monophoto.ui.screens.PeopleScreen
import com.monobhai.monophoto.ui.screens.PhotoEditorScreen
import com.monobhai.monophoto.ui.screens.PhotoViewerScreen
import com.monobhai.monophoto.ui.screens.PhotosScreen
import com.monobhai.monophoto.ui.screens.RecentlyDeletedScreen
import com.monobhai.monophoto.ui.screens.SearchScreen
import com.monobhai.monophoto.ui.screens.VaultMediaScreen
import com.monobhai.monophoto.ui.screens.VideoEditorScreen
import com.monobhai.monophoto.ui.theme.LiquidGlassBackdrop
import com.monobhai.monophoto.ui.theme.LocalScrollMotion
import com.monobhai.monophoto.ui.theme.MonoPhotoTheme
import com.monobhai.monophoto.ui.theme.OriginScrollMotionState
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.OriginSpringIntOffset
import com.monobhai.monophoto.ui.theme.ThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val viewModel: GalleryViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkIcons = when (uiState.glassSettings.themeMode) {
                ThemeMode.LIGHT -> true
                ThemeMode.DARK -> false
                ThemeMode.SYSTEM -> !systemDark
            }

            LaunchedEffect(useDarkIcons) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkIcons) {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    },
                    navigationBarStyle = if (useDarkIcons) {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    },
                )
            }

            MonoPhotoTheme(glassSettings = uiState.glassSettings) {
                MonoPhotoApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MonoPhotoApp(viewModel: GalleryViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allMedia by viewModel.allMedia.collectAsStateWithLifecycle()
    val todayAndYesterday by viewModel.recentTodayAndYesterday.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val albumPreviewMap by viewModel.albumPreviewMap.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val filteredAlbumItems by viewModel.filteredAlbumItems.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val classifications by viewModel.classifications.collectAsStateWithLifecycle()
    val peopleGroups by viewModel.peopleGroups.collectAsStateWithLifecycle()
    val locationGroups by viewModel.locationGroups.collectAsStateWithLifecycle()
    val cleanupBuckets by viewModel.cleanupBuckets.collectAsStateWithLifecycle()
    val cleanupTotalCount by viewModel.cleanupTotalCount.collectAsStateWithLifecycle()
    val trashedItems by viewModel.trashedItems.collectAsStateWithLifecycle()
    val hiddenItems by viewModel.hiddenItems.collectAsStateWithLifecycle()
    val privateItems by viewModel.privateItems.collectAsStateWithLifecycle()
    val selectedItems by viewModel.selectedItems.collectAsStateWithLifecycle()
    val aiEnhanceState by viewModel.aiEnhanceState.collectAsStateWithLifecycle()
    val aiWatercolorState by viewModel.aiWatercolorState.collectAsStateWithLifecycle()

    var pendingDeleteItem by remember { mutableStateOf<MediaItem?>(null) }
    var pendingWriteRequest by remember { mutableStateOf<Pair<MediaItem, PhotoEditState>?>(null) }
    var pendingWriteFaceBlur by remember { mutableStateOf<FaceBlurConfig?>(null) }
    var saveCelebration by remember { mutableStateOf<Pair<Long, SaveCelebrationType>?>(null) }
    var permissionCheckTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndMedia()
                permissionCheckTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionsAndMedia(markRequested = true)
        permissionCheckTick++
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPickedMedia(uris)
        }
    }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val item = pendingDeleteItem
        pendingDeleteItem = null
        if (item != null) {
            viewModel.onDeleteConsentResult(result.resultCode == Activity.RESULT_OK, item)
        }
    }

    val writeConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pair = pendingWriteRequest
        val blurCfg = pendingWriteFaceBlur
        pendingWriteRequest = null
        pendingWriteFaceBlur = null
        if (pair != null && result.resultCode == Activity.RESULT_OK) {
            val activeWatercolor = (aiWatercolorState as? AiWatercolorUiState.Success)?.bitmap
            viewModel.saveEdit(
                pair.first,
                pair.second,
                SaveChoice.OVERWRITE,
                skipConsent = true,
                watercolorBitmap = activeWatercolor,
                faceBlurConfig = blurCfg,
            )
        } else if (pair != null) {
            Toast.makeText(context, "Overwrite cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                is UiEvent.SaveCelebration -> {
                    saveCelebration = System.nanoTime() to event.type
                }
                is UiEvent.LaunchDeleteConsent -> {
                    pendingDeleteItem = event.item
                    deleteConsentLauncher.launch(IntentSenderRequest.Builder(event.intentSender).build())
                }
                is UiEvent.LaunchWriteConsent -> {
                    pendingWriteRequest = event.item to event.state
                    writeConsentLauncher.launch(IntentSenderRequest.Builder(event.intentSender).build())
                }
            }
        }
    }

    // Back exits Multi-Select before navigating away
    BackHandler(enabled = uiState.isSelectionMode && !uiState.isViewerOpen && uiState.editingItem == null) {
        if (uiState.showMoreMenu) {
            viewModel.toggleMoreMenu(false)
        } else {
            viewModel.exitSelectionMode()
        }
    }

    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        context.startActivity(intent)
    }

    val launchPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
        )
    }

    val requestMediaPermissions = {
        permissionLauncher.launch(viewModel.mediaRepository.requiredPermissions())
    }

    val activity = context as? Activity
    val isPermanentlyDenied = remember(
        uiState.permissionStatus,
        uiState.hasRequestedPermissionOnce,
        permissionCheckTick,
        activity,
    ) {
        uiState.permissionStatus == PermissionStatus.DENIED &&
            uiState.hasRequestedPermissionOnce &&
            activity != null &&
            viewModel.mediaRepository.requiredPermissions().none { perm ->
                ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
            }
    }

    val overlaysOpen = uiState.isViewerOpen || uiState.editingItem != null || uiState.showSettingsScreen || uiState.showAppInfoScreen || uiState.showAboutScreen || uiState.showSearchSheet

    // Active scope for top Select button on current tab/view
    val currentSelectableItems: List<MediaItem> = when (uiState.activeTab) {
        MainTab.PHOTOS -> allMedia
        MainTab.FAVORITES -> favorites
        MainTab.SEARCH -> searchResults
        MainTab.ALBUMS -> when {
            uiState.selectedAlbum != null -> filteredAlbumItems
            uiState.selectedCategory != null ->
                classifications.firstOrNull { it.category == uiState.selectedCategory }?.items.orEmpty()
            uiState.selectedPersonId != null ->
                peopleGroups.firstOrNull { it.personId == uiState.selectedPersonId }?.items.orEmpty()
            uiState.selectedLocationCity != null ->
                locationGroups.firstOrNull { it.city == uiState.selectedLocationCity }?.items.orEmpty()
            else -> emptyList()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !overlaysOpen && !uiState.isSelectionMode,
        scrimColor = Color.Black.copy(alpha = 0.54f),
        drawerContent = {
            MonoGlassDrawerContent(
                activeTab = uiState.activeTab,
                isUsingDemo = uiState.isUsingDemoMedia,
                onSelectTab = { tab ->
                    viewModel.selectTab(tab)
                    scope.launch { drawerState.close() }
                },
                onOpenSearchSheet = {
                    scope.launch { drawerState.close() }
                    viewModel.openSearchSheet()
                },
                onImportPhotos = {
                    scope.launch { drawerState.close() }
                    launchPicker()
                },
                onManagePermissions = {
                    scope.launch { drawerState.close() }
                    requestMediaPermissions()
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    viewModel.openSettings()
                },
            )
        },
    ) {
        LiquidGlassBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 840.dp
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val showFloatingAskPill = !uiState.isSelectionMode &&
                    !overlaysOpen &&
                    (uiState.activeTab == MainTab.PHOTOS ||
                        (uiState.activeTab == MainTab.ALBUMS && uiState.selectedAlbum == null && uiState.albumOverlay == null))

                var isDockCollapsed by remember { mutableStateOf(false) }
                var scrollDeltaAccum by remember { mutableStateOf(0f) }
                val scrollMotion = remember { OriginScrollMotionState() }

                LaunchedEffect(
                    uiState.activeTab,
                    uiState.isSelectionMode,
                    uiState.selectedAlbum,
                    uiState.albumOverlay,
                    overlaysOpen,
                ) {
                    isDockCollapsed = false
                    scrollDeltaAccum = 0f
                    scrollMotion.velocity.snapTo(0f)
                    scrollMotion.scrollOffsetPx.floatValue = 0f
                }

                val dockCollapseConnection = remember {
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (source == NestedScrollSource.UserInput && consumed.y != 0f) {
                                // Track live cumulative scroll offset for dynamic header/pill specular sheen
                                val nextOffset = (scrollMotion.scrollOffsetPx.floatValue - consumed.y)
                                    .coerceAtLeast(0f)
                                scrollMotion.scrollOffsetPx.floatValue = nextOffset

                                // Smooth normalized scroll velocity for 3D parallax & micro-bounce
                                val targetV = (consumed.y / 60f).coerceIn(-1f, 1f)
                                val blended = (scrollMotion.velocity.value * 0.55f + targetV * 0.45f).coerceIn(-1f, 1f)
                                scope.launch { scrollMotion.velocity.snapTo(blended) }

                                // Reset accumulator on direction reversal so response feels instant & crisp
                                if ((scrollDeltaAccum > 0f && consumed.y < 0f) ||
                                    (scrollDeltaAccum < 0f && consumed.y > 0f)
                                ) {
                                    scrollDeltaAccum = 0f
                                }
                                scrollDeltaAccum += consumed.y
                                if (scrollDeltaAccum < -18f && !isDockCollapsed) {
                                    isDockCollapsed = true
                                    scrollDeltaAccum = 0f
                                } else if (scrollDeltaAccum > 14f && isDockCollapsed) {
                                    isDockCollapsed = false
                                    scrollDeltaAccum = 0f
                                }
                            } else if (source == NestedScrollSource.UserInput && available.y > 8f && isDockCollapsed) {
                                // Reached top of list — always spring back to expanded
                                isDockCollapsed = false
                                scrollDeltaAccum = 0f
                                scrollMotion.scrollOffsetPx.floatValue = 0f
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                            scrollMotion.velocity.animateTo(0f, OriginSpringFloat)
                            return Velocity.Zero
                        }
                    }
                }

                val bottomContentPadding = when {
                    isExpanded && showFloatingAskPill -> 112.dp + navBarBottom
                    isExpanded && !uiState.isSelectionMode -> 28.dp + navBarBottom
                    showFloatingAskPill -> 224.dp + navBarBottom
                    else -> 186.dp + navBarBottom
                }

                CompositionLocalProvider(LocalScrollMotion provides scrollMotion) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(dockCollapseConnection),
                ) {
                    if (isExpanded) {
                        GlassNavigationRail(
                            activeTab = uiState.activeTab,
                            onTabSelected = viewModel::selectTab,
                        )
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        // Top bar smoothly swaps between Normal Header and Frosted Selection Bar
                        AnimatedContent(
                            targetState = uiState.isSelectionMode,
                            transitionSpec = {
                                (fadeIn(OriginSpringFloat) + slideInVertically(OriginSpringIntOffset) { -it / 2 }) togetherWith
                                    (fadeOut(tween(130)) + slideOutVertically(OriginSpringIntOffset) { -it / 2 })
                            },
                            label = "top_bar_swap",
                        ) { selectionActive ->
                            if (selectionActive) {
                                val scopeKeys = uiState.selectionScopeItems.map { it.uriKey }.toSet()
                                val allSelected = scopeKeys.isNotEmpty() && uiState.selectedUriKeys.containsAll(scopeKeys)
                                FrostedSelectionTopBar(
                                    selectedCount = uiState.selectedUriKeys.size,
                                    allSelected = allSelected,
                                    onToggleSelectAll = viewModel::toggleSelectAll,
                                    onClose = viewModel::exitSelectionMode,
                                )
                            } else {
                                MonoFloatingTopBar(
                                    onMenuClick = { scope.launch { drawerState.open() } },
                                    onBrandClick = { viewModel.selectTab(MainTab.PHOTOS) },
                                    onSearchClick = viewModel::openSearchSheet,
                                    onSettingsClick = viewModel::openSettings,
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = uiState.activeTab,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.96f, animationSpec = OriginSpringFloat) +
                                    fadeIn(animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f))) togetherWith
                                    (scaleOut(targetScale = 0.98f, animationSpec = tween(160)) +
                                        fadeOut(animationSpec = tween(140)))
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            label = "main_tab_transition",
                        ) { tab ->
                            when (tab) {
                                MainTab.PHOTOS -> PhotosScreen(
                                    todayItems = todayAndYesterday.first,
                                    yesterdayItems = todayAndYesterday.second,
                                    allItems = allMedia,
                                    albumPreviewMap = albumPreviewMap,
                                    permissionStatus = uiState.permissionStatus,
                                    isPermanentlyDenied = isPermanentlyDenied,
                                    mediaRepository = viewModel.mediaRepository,
                                    bottomPadding = bottomContentPadding,
                                    isSelectionMode = uiState.isSelectionMode,
                                    selectedUriKeys = uiState.selectedUriKeys,
                                    onItemClick = viewModel::openViewer,
                                    onEnterSelection = viewModel::enterSelectionMode,
                                    onToggleSelection = viewModel::toggleSelection,
                                    onSwitchToAlbums = { viewModel.selectTab(MainTab.ALBUMS) },
                                    onOpenAlbum = viewModel::openAlbum,
                                    onRequestPermissions = requestMediaPermissions,
                                    onOpenAppSettings = openAppSettings,
                                    isLoading = uiState.isLoading,
                                )
                                MainTab.ALBUMS -> {
                                    when (uiState.albumOverlay) {
                                        AlbumOverlayScreen.CLASSIFICATION -> IntelligentClassificationScreen(
                                            classifications = classifications,
                                            selectedCategory = uiState.selectedCategory,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            isSelectionMode = uiState.isSelectionMode,
                                            selectedUriKeys = uiState.selectedUriKeys,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onSelectCategory = viewModel::selectSmartCategory,
                                            onItemClick = viewModel::openViewer,
                                            onEnterSelection = viewModel::enterSelectionMode,
                                            onToggleSelection = viewModel::toggleSelection,
                                        )
                                        AlbumOverlayScreen.PEOPLE -> PeopleScreen(
                                            people = peopleGroups,
                                            allMedia = allMedia,
                                            selectedPersonId = uiState.selectedPersonId,
                                            showAddPersonDialog = uiState.showAddPersonDialog,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            isSelectionMode = uiState.isSelectionMode,
                                            selectedUriKeys = uiState.selectedUriKeys,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onSelectPerson = viewModel::selectPerson,
                                            onShowAddPerson = viewModel::showAddPersonDialog,
                                            onDismissAddPerson = viewModel::dismissAddPersonDialog,
                                            onAddPerson = viewModel::addPerson,
                                            onDeletePeople = viewModel::deletePeople,
                                            onItemClick = viewModel::openViewer,
                                            onEnterSelection = viewModel::enterSelectionMode,
                                            onToggleSelection = viewModel::toggleSelection,
                                        )
                                        AlbumOverlayScreen.LOCATION -> LocationScreen(
                                            locations = locationGroups,
                                            selectedCity = uiState.selectedLocationCity,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            isSelectionMode = uiState.isSelectionMode,
                                            selectedUriKeys = uiState.selectedUriKeys,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onSelectCity = viewModel::selectLocationCity,
                                            onItemClick = viewModel::openViewer,
                                            onEnterSelection = viewModel::enterSelectionMode,
                                            onToggleSelection = viewModel::toggleSelection,
                                        )
                                        AlbumOverlayScreen.CLEANUP -> CleanupSuggestionsScreen(
                                            buckets = cleanupBuckets,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            isSelectionMode = uiState.isSelectionMode,
                                            selectedUriKeys = uiState.selectedUriKeys,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onItemClick = viewModel::openViewer,
                                            onEnterSelection = viewModel::enterSelectionMode,
                                            onToggleSelection = viewModel::toggleSelection,
                                            onMoveBucketToTrash = { items ->
                                                viewModel.enterSelectionMode(items, items.firstOrNull())
                                            },
                                        )
                                        AlbumOverlayScreen.TRASH -> RecentlyDeletedScreen(
                                            trashedItems = trashedItems,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onRestoreAll = viewModel::restoreFromTrash,
                                            onEmptyTrash = viewModel::emptyTrash,
                                            onItemClick = viewModel::openViewer,
                                        )
                                        AlbumOverlayScreen.HIDDEN -> VaultMediaScreen(
                                            title = "Hidden",
                                            subtitle = "${hiddenItems.size} hidden items",
                                            emptyTitle = "Nothing hidden",
                                            emptyBody = "Select photos and tap More → Hide to keep them out of your main gallery.",
                                            restoreLabel = "Unhide all",
                                            isPrivate = false,
                                            items = hiddenItems,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onRestoreAll = viewModel::unhideItems,
                                            onTrashAll = { items ->
                                                viewModel.enterSelectionMode(items, null)
                                            },
                                            onItemClick = viewModel::openViewer,
                                        )
                                        AlbumOverlayScreen.PRIVATE_SPACE -> VaultMediaScreen(
                                            title = "Private Space",
                                            subtitle = "${privateItems.size} locked items",
                                            emptyTitle = "Private Space is empty",
                                            emptyBody = "Select photos and tap More → Move to Private Space to protect them with your PIN.",
                                            restoreLabel = "Unlock all",
                                            isPrivate = true,
                                            items = privateItems,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            onBack = viewModel::closeAlbumOverlay,
                                            onRestoreAll = viewModel::removeFromPrivate,
                                            onTrashAll = { items ->
                                                viewModel.enterSelectionMode(items, null)
                                            },
                                            onItemClick = viewModel::openViewer,
                                        )
                                        null -> AlbumsScreen(
                                            albums = albums,
                                            albumPreviewMap = albumPreviewMap,
                                            classifications = classifications,
                                            cleanupCount = cleanupTotalCount,
                                            trashCount = trashedItems.size,
                                            hiddenCount = hiddenItems.size,
                                            privateCount = privateItems.size,
                                            selectedAlbum = uiState.selectedAlbum,
                                            albumItems = filteredAlbumItems,
                                            isSelectionMode = uiState.isSelectionMode,
                                            selectedUriKeys = uiState.selectedUriKeys,
                                            mediaRepository = viewModel.mediaRepository,
                                            bottomPadding = bottomContentPadding,
                                            onSwitchToPhotos = { viewModel.selectTab(MainTab.PHOTOS) },
                                            onOpenAlbum = viewModel::openAlbum,
                                            onCloseAlbum = viewModel::closeAlbum,
                                            onOpenOverlay = viewModel::openAlbumOverlay,
                                            onSelectCategory = viewModel::selectSmartCategory,
                                            onItemClick = viewModel::openViewer,
                                            onEnterSelection = viewModel::enterSelectionMode,
                                            onToggleSelection = viewModel::toggleSelection,
                                        )
                                    }
                                }
                                MainTab.SEARCH -> SearchScreen(
                                    query = uiState.searchQuery,
                                    activeFilter = uiState.searchFilter,
                                    recentSearches = uiState.recentSearches,
                                    results = searchResults,
                                    mediaRepository = viewModel.mediaRepository,
                                    bottomPadding = bottomContentPadding,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSubmitSearch = viewModel::commitRecentSearch,
                                    onClearRecent = viewModel::clearRecentSearches,
                                    onFilterSelected = viewModel::selectSearchFilter,
                                    onOpenSettings = viewModel::openSettings,
                                    onItemClick = viewModel::openViewer,
                                    isSelectionMode = uiState.isSelectionMode,
                                    selectedUriKeys = uiState.selectedUriKeys,
                                    onEnterSelection = viewModel::enterSelectionMode,
                                    onToggleSelection = viewModel::toggleSelection,
                                )
                                MainTab.FAVORITES -> FavoritesScreen(
                                    favorites = favorites,
                                    mediaRepository = viewModel.mediaRepository,
                                    bottomPadding = bottomContentPadding,
                                    onItemClick = viewModel::openViewer,
                                    onBrowsePhotos = { viewModel.selectTab(MainTab.PHOTOS) },
                                    isSelectionMode = uiState.isSelectionMode,
                                    selectedUriKeys = uiState.selectedUriKeys,
                                    onEnterSelection = viewModel::enterSelectionMode,
                                    onToggleSelection = viewModel::toggleSelection,
                                )
                            }
                        }
                    }
                }
                }

                // Bottom floating chrome: Search or Ask AI Pill + Dynamic Floating Glass Pill Dock / 5-Action Selection Bar
                if (!overlaysOpen) {
                    AnimatedContent(
                        targetState = uiState.isSelectionMode,
                        transitionSpec = {
                            (fadeIn(OriginSpringFloat) + slideInVertically(OriginSpringIntOffset) { it / 2 }) togetherWith
                                (fadeOut(tween(130)) + slideOutVertically(OriginSpringIntOffset) { it / 2 })
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                        label = "bottom_bar_swap",
                    ) { selectionActive ->
                        if (selectionActive) {
                            FloatingSelectionActionBar(
                                selectedCount = uiState.selectedUriKeys.size,
                                showMoreMenu = uiState.showMoreMenu,
                                onShare = viewModel::shareSelected,
                                onMoveCopy = { viewModel.openAlbumPicker() },
                                onCreate = viewModel::openCreateDialog,
                                onDelete = viewModel::trashSelected,
                                onToggleMore = viewModel::toggleMoreMenu,
                                onHide = viewModel::hideSelected,
                                onMoveToPrivate = viewModel::requestMoveToPrivate,
                                onCopyClipboard = viewModel::copySelectedToClipboard,
                                onExportPdf = viewModel::exportSelectedToPdf,
                                onPrint = viewModel::printSelected,
                            )
                        } else if (!isExpanded) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (showFloatingAskPill) {
                                    FloatingSearchAskPill(
                                        isCollapsed = isDockCollapsed,
                                        onOpenSearch = {
                                            isDockCollapsed = false
                                            viewModel.openSearchSheet()
                                        },
                                    )
                                }
                                FloatingGlassBottomNav(
                                    activeTab = uiState.activeTab,
                                    isCollapsed = isDockCollapsed,
                                    onTabSelected = { tab ->
                                        isDockCollapsed = false
                                        viewModel.selectTab(tab)
                                    },
                                )
                            }
                        } else if (showFloatingAskPill) {
                            FloatingSearchAskPill(
                                isCollapsed = isDockCollapsed,
                                onOpenSearch = {
                                    isDockCollapsed = false
                                    viewModel.openSearchSheet()
                                },
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = 18.dp),
                            )
                        }
                    }
                }

                // Frosted Glass Search Sheet Overlay (OriginOS spring glide)
                AnimatedVisibility(
                    visible = uiState.showSearchSheet,
                    enter = slideInVertically(animationSpec = OriginSpringIntOffset) { it / 2 } +
                        scaleIn(initialScale = 0.95f, animationSpec = OriginSpringFloat) +
                        fadeIn(animationSpec = spring(stiffness = 380f)),
                    exit = slideOutVertically(animationSpec = OriginSpringIntOffset) { it / 2 } +
                        scaleOut(targetScale = 0.96f, animationSpec = OriginSpringFloat) +
                        fadeOut(animationSpec = tween(160)),
                ) {
                    FrostedSearchSheetOverlay(
                        query = uiState.searchQuery,
                        activeFilter = uiState.searchFilter,
                        recentSearches = uiState.recentSearches,
                        results = searchResults,
                        mediaRepository = viewModel.mediaRepository,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSubmitSearch = viewModel::commitRecentSearch,
                        onClearRecent = viewModel::clearRecentSearches,
                        onFilterSelected = viewModel::selectSearchFilter,
                        onOpenSettings = viewModel::openSettings,
                        onItemClick = viewModel::openViewer,
                        onClose = viewModel::closeSearchSheet,
                    )
                }

                // Rich Glass Photo Settings Screen overlay (OriginOS spring slide)
                AnimatedVisibility(
                    visible = uiState.showSettingsScreen,
                    enter = slideInHorizontally(animationSpec = OriginSpringIntOffset) { it } +
                        fadeIn(animationSpec = spring(stiffness = 360f)),
                    exit = slideOutHorizontally(animationSpec = OriginSpringIntOffset) { it } +
                        fadeOut(animationSpec = tween(170)),
                ) {
                    AboutScreen(
                        glassSettings = uiState.glassSettings,
                        permissionStatus = uiState.permissionStatus,
                        onSelectTheme = viewModel::setThemeMode,
                        onGridColumnsChange = viewModel::setGridColumns,
                        onOpenAppInfo = viewModel::openAppInfoScreen,
                        onOpenAbout = viewModel::openAboutScreen,
                        onManagePermissions = requestMediaPermissions,
                        onOpenSettings = openAppSettings,
                        onBack = viewModel::closeSettings,
                    )
                }

                // Dedicated App Info & Storage screen (OriginOS spring slide)
                AnimatedVisibility(
                    visible = uiState.showAppInfoScreen,
                    enter = slideInHorizontally(animationSpec = OriginSpringIntOffset) { it } +
                        fadeIn(animationSpec = spring(stiffness = 360f)),
                    exit = slideOutHorizontally(animationSpec = OriginSpringIntOffset) { it } +
                        fadeOut(animationSpec = tween(170)),
                ) {
                    AppInfoStorageScreen(
                        storageStats = uiState.storageStats,
                        onClearCache = viewModel::clearAppCache,
                        onClearData = viewModel::clearAppData,
                        onBack = viewModel::closeAppInfoScreen,
                        cloudSyncStatus = uiState.cloudSyncStatus,
                        localMediaCount = allMedia.size,
                        onToggleCloudSync = viewModel::setCloudSyncOptIn,
                        onRefreshCloudSync = { viewModel.refreshCloudSyncStatus(showToast = true) },
                    )
                }

                // Dedicated About Mono Photo screen (OriginOS spring slide)
                AnimatedVisibility(
                    visible = uiState.showAboutScreen,
                    enter = slideInHorizontally(animationSpec = OriginSpringIntOffset) { it } +
                        fadeIn(animationSpec = spring(stiffness = 360f)),
                    exit = slideOutHorizontally(animationSpec = OriginSpringIntOffset) { it } +
                        fadeOut(animationSpec = tween(170)),
                ) {
                    AboutMonoPhotoScreen(
                        showUpdatesDialog = uiState.showUpdatesDialog,
                        onCheckUpdates = viewModel::showUpdatesDialog,
                        onDismissUpdatesDialog = viewModel::dismissUpdatesDialog,
                        onBack = viewModel::closeAboutScreen,
                        cloudSyncStatus = uiState.cloudSyncStatus,
                        localMediaCount = allMedia.size,
                        onToggleCloudSync = viewModel::setCloudSyncOptIn,
                        onRefreshCloudSync = { viewModel.refreshCloudSyncStatus(showToast = true) },
                    )
                }

                // Full-Screen Photo/Video Viewer overlay (fluid OriginOS scale-up + shrink-back)
                AnimatedVisibility(
                    visible = uiState.isViewerOpen && uiState.viewerItemList.isNotEmpty(),
                    enter = scaleIn(initialScale = 0.78f, animationSpec = OriginSpringFloat) +
                        fadeIn(animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)),
                    exit = scaleOut(targetScale = 0.80f, animationSpec = OriginSpringFloat) +
                        fadeOut(animationSpec = tween(180)),
                ) {
                    PhotoViewerScreen(
                        items = uiState.viewerItemList,
                        initialIndex = uiState.viewerInitialIndex,
                        mediaRepository = viewModel.mediaRepository,
                        onClose = viewModel::closeViewer,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onEdit = viewModel::openEditor,
                        onDelete = viewModel::requestDelete,
                        onSaveMetadata = viewModel::savePhotoMetadata,
                    )
                }

                // Built-in Quick Photo Editor overlay (OriginOS spring zoom)
                val editingItem = uiState.editingItem
                AnimatedVisibility(
                    visible = editingItem != null,
                    enter = scaleIn(initialScale = 0.90f, animationSpec = OriginSpringFloat) +
                        fadeIn(animationSpec = spring(stiffness = 380f)),
                    exit = scaleOut(targetScale = 0.92f, animationSpec = OriginSpringFloat) +
                        fadeOut(animationSpec = tween(160)),
                ) {
                    if (editingItem != null) {
                        PhotoEditorScreen(
                            item = editingItem,
                            isSaving = uiState.isSavingEdit,
                            onClose = viewModel::closeEditor,
                            onSave = { editState, choice, faceBlurConfig ->
                                pendingWriteFaceBlur = faceBlurConfig
                                val activeWatercolor = (aiWatercolorState as? AiWatercolorUiState.Success)?.bitmap
                                viewModel.saveEdit(
                                    editingItem,
                                    editState,
                                    choice,
                                    watercolorBitmap = activeWatercolor,
                                    faceBlurConfig = faceBlurConfig,
                                )
                            },
                            aiEnhanceState = aiEnhanceState,
                            onAiEnhanceClick = { currentEdit ->
                                viewModel.runAiEnhance(editingItem, currentEdit)
                            },
                            onClearAiEnhance = viewModel::clearAiEnhanceState,
                            aiWatercolorState = aiWatercolorState,
                            onAiWatercolorClick = {
                                viewModel.runAiWatercolor(editingItem)
                            },
                            onClearAiWatercolor = viewModel::clearAiWatercolorState,
                            availablePhotos = allMedia.filterNot { it.isVideo },
                            onSaveCollage = viewModel::saveCollage,
                        )
                    }
                }

                // Built-in 3D Liquid Glass Video Editor overlay (OriginOS spring zoom)
                val editingVideoItem = uiState.editingVideoItem
                AnimatedVisibility(
                    visible = editingVideoItem != null,
                    enter = scaleIn(initialScale = 0.90f, animationSpec = OriginSpringFloat) +
                        fadeIn(animationSpec = spring(stiffness = 380f)),
                    exit = scaleOut(targetScale = 0.92f, animationSpec = OriginSpringFloat) +
                        fadeOut(animationSpec = tween(160)),
                ) {
                    if (editingVideoItem != null) {
                        VideoEditorScreen(
                            item = editingVideoItem,
                            isSaving = uiState.isSavingVideo,
                            savingLabel = uiState.videoSavingLabel,
                            onClose = viewModel::closeVideoEditor,
                            onSave = { editState ->
                                viewModel.saveVideoEdit(editingVideoItem, editState)
                            },
                            onExportGif = { editState ->
                                viewModel.exportVideoGif(editingVideoItem, editState)
                            },
                        )
                    }
                }

                // Frosted Dialogs: Move/Copy Album Picker, Create Options, Private Space 4-digit PIN
                uiState.albumPickerMode?.let { mode ->
                    AlbumPickerGlassDialog(
                        initialMode = mode,
                        selectedCount = uiState.selectedUriKeys.size,
                        onConfirm = viewModel::moveOrCopySelected,
                        onDismiss = viewModel::dismissAlbumPicker,
                    )
                }

                if (uiState.showCreateDialog) {
                    CreateOptionsGlassDialog(
                        selectedPhotoCount = selectedItems.count { !it.isVideo },
                        onQuickEdit = viewModel::editSelectedSingle,
                        onCreateCollage = viewModel::createCollageFromSelected,
                        onDismiss = viewModel::dismissCreateDialog,
                    )
                }

                uiState.pinModalMode?.let { pinMode ->
                    PrivatePinKeypadDialog(
                        mode = pinMode,
                        errorMessage = uiState.pinError,
                        onSubmitPin = viewModel::submitPrivatePin,
                        onDismiss = viewModel::dismissPinModal,
                    )
                }

                // Non-blocking 120Hz Liquid Glass particle celebration after saving a photo or collage
                saveCelebration?.let { (triggerId, celebrationType) ->
                    SaveParticleOverlay(
                        triggerId = triggerId,
                        type = celebrationType,
                        onFinished = {
                            if (saveCelebration?.first == triggerId) {
                                saveCelebration = null
                            }
                        },
                    )
                }
            }
        }
    }
}
