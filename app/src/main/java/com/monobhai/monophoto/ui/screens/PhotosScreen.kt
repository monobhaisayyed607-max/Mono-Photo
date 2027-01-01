package com.monobhai.monophoto.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.AlbumType
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.data.PermissionStatus
import com.monobhai.monophoto.ui.components.AllowAccessGlassBanner
import com.monobhai.monophoto.ui.components.EmptyGlassStateCard
import com.monobhai.monophoto.ui.components.MediaGridTile
import com.monobhai.monophoto.ui.components.MediaThumbnailImage
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassSecondaryButton
import com.monobhai.monophoto.ui.theme.LiquidGlassPressSpring
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.MonoAccentButton
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.liquidGlassScrollReveal
import com.monobhai.monophoto.ui.theme.glowOnTouchOverlay
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originHorizontalRubberBand
import com.monobhai.monophoto.ui.theme.originScroll3DParallax
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

@Composable
fun PhotosScreen(
    todayItems: List<MediaItem>,
    yesterdayItems: List<MediaItem>,
    allItems: List<MediaItem>,
    albumPreviewMap: Map<AlbumType, List<MediaItem>>,
    permissionStatus: PermissionStatus,
    isPermanentlyDenied: Boolean,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    onSwitchToAlbums: () -> Unit,
    onOpenAlbum: (AlbumType) -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val settings = LocalGlassSettings.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val columns = settings.gridColumns.coerceIn(3, 5)

    // No default demo photos: if permission is denied and nothing imported yet, center a clean frosted glass card
    if (permissionStatus == PermissionStatus.DENIED && allItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(bottom = bottomPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Minimal New Year 2027 frosted glass welcome sub-badge (hidden once access is granted)
                val glass = LocalMonoGlass.current
                val pillShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = if (glass.isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.16f),
                                        Color.White.copy(alpha = 0.08f),
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.54f),
                                        Color(0xFFE7ECF4).copy(alpha = 0.34f),
                                    )
                                },
                            ),
                        )
                        .border(
                            width = 0.85.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    if (glass.isDark) Color(0xFFF3E4BA).copy(alpha = 0.58f)
                                    else Color(0xFFFBF3DD).copy(alpha = 0.92f),
                                    glass.rimSubtle,
                                ),
                            ),
                            shape = pillShape,
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("new_year_2027_welcome_pill"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.new_year_2027_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                        ),
                        color = onPrimary.copy(alpha = 0.92f),
                        maxLines = 1,
                    )
                }

                Spacer(Modifier.height(14.dp))

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("permission_glass_card"),
                    shape = RoundedCornerShape(30.dp),
                    strong = true,
                    elevation = 16.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .monoGlassSurface(shape = CircleShape, active = true, elevation = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = onPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.permission_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            if (isPermanentlyDenied) R.string.permission_permanently_denied_body
                            else R.string.permission_body,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(22.dp))
                    if (isPermanentlyDenied) {
                        MonoAccentButton(
                            label = stringResource(R.string.action_open_app_settings),
                            icon = Icons.Rounded.Settings,
                            onClick = onOpenAppSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("permission_open_settings_button"),
                        )
                        Spacer(Modifier.height(10.dp))
                        GlassSecondaryButton(
                            label = stringResource(R.string.action_allow_access),
                            onClick = onRequestPermissions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("permission_allow_button"),
                        )
                    } else {
                        MonoAccentButton(
                            label = stringResource(R.string.action_allow_access),
                            icon = Icons.Rounded.PhotoLibrary,
                            onClick = onRequestPermissions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("permission_allow_button"),
                        )
                    }
                }
            }
            }
        }
        return
    }

    if (isLoading && allItems.isEmpty()) {
        PhotosLoadingSkeletonGrid(
            columns = columns,
            bottomPadding = bottomPadding,
            modifier = modifier,
        )
        return
    }

    if (allItems.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(bottom = bottomPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (permissionStatus == PermissionStatus.PARTIAL_ACCESS) {
                    AllowAccessGlassBanner(
                        isPartialAccess = true,
                        onActionClick = onRequestPermissions,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
                EmptyGlassStateCard(
                    title = stringResource(R.string.empty_photos_title),
                    body = stringResource(R.string.empty_photos_body),
                    showArtwork = false,
                )
            }
        }
        return
    }

    val indexByUri = remember(allItems) {
        allItems.mapIndexed { idx, item -> item.uriKey to idx }.toMap()
    }

    val gridState = rememberLazyGridState()
    val scrollScale by animateFloatAsState(
        targetValue = if (gridState.isScrollInProgress) 0.985f else 1f,
        animationSpec = OriginSpringFloat,
        label = "home_scroll_bounce",
    )
    val recentParallaxY by remember {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex == 0) {
                (gridState.firstVisibleItemScrollOffset * 0.14f).coerceIn(0f, 38f)
            } else {
                0f
            }
        }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(columns),
        modifier = modifier
            .fillMaxSize()
            .originVerticalRubberBand()
            .graphicsLayer { clip = false },
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Show subtle partial-access banner only when user granted Selected Photos on Android 14+
        if (permissionStatus == PermissionStatus.PARTIAL_ACCESS) {
            item(key = "access_banner", span = { GridItemSpan(maxLineSpan) }) {
                AllowAccessGlassBanner(
                    isPartialAccess = true,
                    onActionClick = onRequestPermissions,
                )
            }
        } else if (permissionStatus == PermissionStatus.DENIED) {
            // User has imported photos via Photo Picker but hasn't granted full gallery access yet
            item(key = "access_banner", span = { GridItemSpan(maxLineSpan) }) {
                AllowAccessGlassBanner(
                    isPartialAccess = false,
                    onActionClick = if (isPermanentlyDenied) onOpenAppSettings else onRequestPermissions,
                )
            }
        }

        // Recent Captures pure neutral 3D frosted glass card (parallax + spring scroll bounce)
        item(key = "recent_captures_card", span = { GridItemSpan(maxLineSpan) }) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                    .liquidGlassScrollReveal(index = 0, initialScale = 0.96f, initialOffsetDp = 12.dp)
                    .graphicsLayer {
                        translationY = recentParallaxY
                        scaleX = scrollScale
                        scaleY = scrollScale
                    },
                shape = RoundedCornerShape(28.dp),
                strong = true,
                elevation = 16.dp,
                contentPadding = PaddingValues(top = 14.dp, bottom = 10.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_recent_captures),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = onPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .monoGlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    active = true,
                                    elevation = 3.dp,
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${allItems.size} items",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = onPrimary,
                            )
                        }
                    }

                    if (todayItems.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            LazyRow(
                                modifier = Modifier.originHorizontalRubberBand(),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                lazyRowItemsIndexed(
                                    items = todayItems,
                                    key = { idx, item -> "today_${item.id}_$idx" },
                                ) { _, item ->
                                    RecentRowThumbnail(
                                        item = item,
                                        mediaRepository = mediaRepository,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = item.uriKey in selectedUriKeys,
                                        onClick = {
                                            if (isSelectionMode) onToggleSelection(item, allItems)
                                            else onItemClick(allItems, indexByUri[item.uriKey] ?: 0)
                                        },
                                        onLongClick = { onEnterSelection(allItems, item) },
                                    )
                                }
                            }
                            OverlayRowLabel(
                                text = stringResource(R.string.home_today),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 18.dp, top = 8.dp),
                            )
                        }
                    }

                    if (yesterdayItems.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth()) {
                            LazyRow(
                                modifier = Modifier.originHorizontalRubberBand(),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                lazyRowItemsIndexed(
                                    items = yesterdayItems,
                                    key = { idx, item -> "yday_${item.id}_$idx" },
                                ) { _, item ->
                                    RecentRowThumbnail(
                                        item = item,
                                        mediaRepository = mediaRepository,
                                        isSelectionMode = isSelectionMode,
                                        isSelected = item.uriKey in selectedUriKeys,
                                        onClick = {
                                            if (isSelectionMode) onToggleSelection(item, allItems)
                                            else onItemClick(allItems, indexByUri[item.uriKey] ?: 0)
                                        },
                                        onLongClick = { onEnterSelection(allItems, item) },
                                    )
                                }
                            }
                            OverlayRowLabel(
                                text = stringResource(R.string.home_yesterday),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 18.dp, top = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Crisp 2x2 grid of 3D frosted glass Album Collage Cards (all 4 slots filled)
        item(key = "home_album_quad", span = { GridItemSpan(maxLineSpan) }) {
            val cameraItems = albumPreviewMap[AlbumType.CAMERA].orEmpty()
            val screenshotItems = albumPreviewMap[AlbumType.SCREENSHOTS].orEmpty()
            val favItems = albumPreviewMap[AlbumType.FAVORITES].orEmpty()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                    .liquidGlassScrollReveal(index = 1, initialScale = 0.95f, initialOffsetDp = 16.dp)
                    .originScroll3DParallax(index = 0, depth = 0.7f)
                    .graphicsLayer {
                        scaleX = scrollScale
                        scaleY = scrollScale
                    },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HomeCollageAlbumCard(
                        title = "Camera",
                        count = cameraItems.size,
                        previews = fillFourPreviews(cameraItems, allItems),
                        icon = Icons.Rounded.CameraAlt,
                        mediaRepository = mediaRepository,
                        onClick = { onOpenAlbum(AlbumType.CAMERA) },
                        modifier = Modifier.weight(1f).testTag("home_card_camera"),
                    )
                    HomeCollageAlbumCard(
                        title = "Screenshots",
                        count = screenshotItems.size,
                        previews = fillFourPreviews(screenshotItems, allItems.reversed()),
                        icon = Icons.Rounded.Screenshot,
                        mediaRepository = mediaRepository,
                        onClick = { onOpenAlbum(AlbumType.SCREENSHOTS) },
                        modifier = Modifier.weight(1f).testTag("home_card_screenshots"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HomeCollageAlbumCard(
                        title = "Albums",
                        count = allItems.size,
                        previews = fillFourPreviews(allItems, allItems),
                        icon = Icons.Rounded.Collections,
                        mediaRepository = mediaRepository,
                        onClick = onSwitchToAlbums,
                        modifier = Modifier.weight(1f).testTag("home_card_albums"),
                    )
                    HomeCollageAlbumCard(
                        title = "Favorites",
                        count = favItems.size,
                        previews = fillFourPreviews(favItems, allItems),
                        icon = Icons.Rounded.Favorite,
                        mediaRepository = mediaRepository,
                        onClick = { onOpenAlbum(AlbumType.FAVORITES) },
                        modifier = Modifier.weight(1f).testTag("home_card_favorites"),
                    )
                }
            }
        }

        // Full Gallery Grid respecting live Grid Size (3/4/5 Col) & Sort Order
        item(key = "all_media_header", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.home_all_media),
                    style = MaterialTheme.typography.titleMedium,
                    color = onPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$columns Col • ${settings.sortOrder.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = onSecondary,
                )
            }
        }

        itemsIndexed(
            items = allItems,
            key = { _, item -> "all_${item.id}" },
            contentType = { _, _ -> "media_tile" },
        ) { index, item ->
            MediaGridTile(
                item = item,
                mediaRepository = mediaRepository,
                isSelectionMode = isSelectionMode,
                isSelected = item.uriKey in selectedUriKeys,
                onClick = {
                    if (isSelectionMode) onToggleSelection(item, allItems)
                    else onItemClick(allItems, index)
                },
                onLongClick = { onEnterSelection(allItems, item) },
                modifier = Modifier
                    .liquidGlassScrollReveal(index = index.coerceAtMost(8), initialScale = 0.92f, initialOffsetDp = 14.dp)
                    .originScroll3DParallax(index = index),
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OverlayRowLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.56f))
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = 0.42f),
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentRowThumbnail(
    item: MediaItem,
    mediaRepository: MediaRepository,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val glass = LocalMonoGlass.current
    val shape = RoundedCornerShape(18.dp)
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.93f else 1f,
        animationSpec = LiquidGlassPressSpring,
        label = "recent_sel_scale",
    )
    Box(
        modifier = Modifier
            .size(width = 124.dp, height = 104.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(glass.tilePlaceholder)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                brush = Brush.linearGradient(
                    if (isSelected) listOf(Color.White, Color.White)
                    else listOf(glass.rimHighlight.copy(alpha = if (glass.isDark) 0.56f else 0.72f), glass.rimSubtle),
                ),
                shape = shape,
            )
            .glowOnTouchOverlay(shape = shape, enabled = true, showRimBoost = true)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        MediaThumbnailImage(
            uri = item.uri,
            isVideo = item.isVideo,
            contentDescription = item.displayName,
            mediaRepository = mediaRepository,
            modifier = Modifier.fillMaxSize(),
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = if (glass.isDark) 0.18f else 0.24f)),
            )
        }
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Black.copy(alpha = 0.36f))
                    .border(1.4.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF0A0E14),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        } else if (item.isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.48f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        if (item.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.54f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.40f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Ensures every 2x2 album collage displays 4 crisp thumbnails with zero empty grey slots.
 * Prefers unique primary album items first, then distinct URIs from the fallback pool.
 */
fun fillFourPreviews(
    primary: List<MediaItem>,
    fallbackPool: List<MediaItem>,
): List<MediaItem> {
    if (primary.isEmpty() && fallbackPool.isEmpty()) return emptyList()
    val result = mutableListOf<MediaItem>()
    val seenUris = mutableSetOf<String>()

    fun addUnique(candidates: List<MediaItem>) {
        for (item in candidates) {
            if (result.size >= 4) return
            val key = item.uri.toString()
            if (seenUris.add(key)) {
                result.add(item)
            }
        }
    }

    addUnique(primary)
    addUnique(fallbackPool)

    // If the device has fewer than 4 unique images total, cycle available items so no cell is blank
    val source = primary.ifEmpty { fallbackPool }
    var idx = 0
    while (result.size < 4 && source.isNotEmpty()) {
        result.add(source[idx % source.size])
        idx++
    }
    return result
}

@Composable
fun HomeCollageAlbumCard(
    title: String,
    count: Int,
    previews: List<MediaItem>,
    icon: ImageVector,
    mediaRepository: MediaRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.02f)
            .monoGlassSurface(
                shape = shape,
                strong = true,
                elevation = 16.dp,
                borderWidth = 1.dp,
                showSheen = false,
            )
            .liquidGlassClickable(
                pressedScale = 0.95f,
                shape = shape,
                onClick = onClick,
            ),
    ) {
        // Full-bleed crisp 2x2 photo collage inside the 3D glass rim
        MiniPhotoCollage(
            previews = previews,
            fallbackIcon = icon,
            mediaRepository = mediaRepository,
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(20.dp)),
        )

        // Glossy iOS 3D top-edge inner specular highlight + diagonal curved-glass reflection
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.34f),
                        0.16f to Color.White.copy(alpha = 0.10f),
                        0.38f to Color.Transparent,
                    ),
                )
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent,
                            Color(0xFFDCE6F7).copy(alpha = 0.10f),
                        ),
                    ),
                ),
        )

        // Subtle dark gradient scrim at bottom for razor-sharp overlaid album title
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.44f),
                            Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
                ),
        )

        // Title, icon badge & item count neatly overlaid inside bottom of card
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
fun MiniPhotoCollage(
    previews: List<MediaItem>,
    fallbackIcon: ImageVector,
    mediaRepository: MediaRepository,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.5.dp),
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
            CollageCell(previews.getOrNull(0), fallbackIcon, mediaRepository, glass.tilePlaceholder, Modifier.weight(1f))
            CollageCell(previews.getOrNull(1), fallbackIcon, mediaRepository, glass.tilePlaceholder, Modifier.weight(1f))
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
            CollageCell(previews.getOrNull(2), fallbackIcon, mediaRepository, glass.tilePlaceholder, Modifier.weight(1f))
            CollageCell(previews.getOrNull(3), fallbackIcon, mediaRepository, glass.tilePlaceholder, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CollageCell(
    item: MediaItem?,
    fallbackIcon: ImageVector,
    mediaRepository: MediaRepository,
    placeholder: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(placeholder.copy(alpha = if (item != null) 1f else 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        if (item != null) {
            MediaThumbnailImage(
                uri = item.uri,
                isVideo = item.isVideo,
                contentDescription = item.displayName,
                mediaRepository = mediaRepository,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Smooth 3D Liquid Glass shimmer skeleton mirroring the real PhotosScreen layout
 * so users never see an empty "No Photos Yet" flash while MediaStore loads on startup or resume.
 */
@Composable
private fun PhotosLoadingSkeletonGrid(
    columns: Int,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val transition = rememberInfiniteTransition(label = "photos_skeleton_shimmer")
    val phase by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "photos_skeleton_phase",
    )

    val baseTone = if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.36f)
    val peakTone = if (glass.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.72f)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            glass.rimHighlight.copy(alpha = if (glass.isDark) 0.34f else 0.70f),
            glass.rimSubtle,
        ),
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(baseTone, peakTone, baseTone),
        start = Offset(phase * 600f - 220f, phase * 240f - 140f),
        end = Offset(phase * 600f + 220f, phase * 240f + 140f),
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        userScrollEnabled = false,
        modifier = modifier
            .fillMaxSize()
            .testTag("photos_loading_skeleton"),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 4.dp,
            bottom = bottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "skel_recent", span = { GridItemSpan(maxLineSpan) }) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                shape = RoundedCornerShape(28.dp),
                strong = true,
                elevation = 12.dp,
                contentPadding = PaddingValues(top = 14.dp, bottom = 12.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 148.dp, height = 20.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(shimmerBrush),
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 20.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(shimmerBrush),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(width = 124.dp, height = 104.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(shimmerBrush)
                                    .border(0.85.dp, rimBrush, RoundedCornerShape(18.dp)),
                            )
                        }
                    }
                }
            }
        }

        item(key = "skel_quad", span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(2) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.02f)
                                    .monoGlassSurface(
                                        shape = RoundedCornerShape(24.dp),
                                        strong = true,
                                        elevation = 10.dp,
                                        borderWidth = 1.dp,
                                        showSheen = false,
                                    )
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(shimmerBrush),
                            )
                        }
                    }
                }
            }
        }

        item(key = "skel_header", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmerBrush),
                )
                Box(
                    modifier = Modifier
                        .size(width = 74.dp, height = 12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush),
                )
            }
        }

        items(count = columns * 3, key = { "skel_tile_$it" }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(shimmerBrush)
                    .border(0.8.dp, rimBrush, RoundedCornerShape(16.dp)),
            )
        }
    }
}

