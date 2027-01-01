package com.monobhai.monophoto.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.AlbumOverlayScreen
import com.monobhai.monophoto.data.AlbumSummary
import com.monobhai.monophoto.data.AlbumType
import com.monobhai.monophoto.data.ClassificationSummary
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.data.SmartCategory
import com.monobhai.monophoto.ui.components.EmptyGlassStateCard
import com.monobhai.monophoto.ui.components.MediaGridTile
import com.monobhai.monophoto.ui.components.MediaThumbnailImage
import com.monobhai.monophoto.ui.components.PhotosAlbumsPillSwitcher
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originHorizontalRubberBand
import com.monobhai.monophoto.ui.theme.originScroll3DParallax
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

@Composable
fun AlbumsScreen(
    albums: List<AlbumSummary>,
    albumPreviewMap: Map<AlbumType, List<MediaItem>>,
    classifications: List<ClassificationSummary>,
    cleanupCount: Int,
    trashCount: Int,
    hiddenCount: Int,
    privateCount: Int,
    selectedAlbum: AlbumType?,
    albumItems: List<MediaItem>,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    onSwitchToPhotos: () -> Unit,
    onOpenAlbum: (AlbumType) -> Unit,
    onCloseAlbum: () -> Unit,
    onOpenOverlay: (AlbumOverlayScreen) -> Unit,
    onSelectCategory: (SmartCategory) -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = LocalGlassSettings.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()

    if (selectedAlbum != null) {
        BackHandler(onBack = onCloseAlbum)
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onCloseAlbum,
                    modifier = Modifier.testTag("album_back_button"),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedAlbum.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary,
                    )
                    Text(
                        text = "${albumItems.size} items",
                        style = MaterialTheme.typography.labelMedium,
                        color = onSecondary,
                    )
                }
                if (albumItems.isNotEmpty() && !isSelectionMode) {
                    GlassIconButton(
                        icon = Icons.Outlined.CheckCircle,
                        contentDescription = "Select items",
                        onClick = { onEnterSelection(albumItems, null) },
                        modifier = Modifier.testTag("album_select_button"),
                    )
                }
            }

            if (albumItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyGlassStateCard(
                        title = stringResource(R.string.empty_album_title),
                        body = stringResource(R.string.empty_album_body),
                        showArtwork = false,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(settings.gridColumns.coerceIn(3, 5)),
                    modifier = Modifier.originVerticalRubberBand(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 10.dp,
                        bottom = bottomPadding,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = albumItems,
                        key = { _, item -> item.id },
                    ) { index, item ->
                        MediaGridTile(
                            item = item,
                            mediaRepository = mediaRepository,
                            isSelectionMode = isSelectionMode,
                            isSelected = item.uriKey in selectedUriKeys,
                            onClick = {
                                if (isSelectionMode) onToggleSelection(item, albumItems)
                                else onItemClick(albumItems, index)
                            },
                            onLongClick = { onEnterSelection(albumItems, item) },
                            modifier = Modifier.originScroll3DParallax(index = index),
                        )
                    }
                }
            }
        }
        return
    }

    val fallbackPool = albumPreviewMap.values.flatten().distinctBy { it.uriKey }
    val mainAlbums = albums.filter { it.type.isMainGrid }
    val moreAlbums = albums.filterNot { it.type.isMainGrid }

    val albumsGridState = rememberLazyGridState()
    val albumsScrollScale by animateFloatAsState(
        targetValue = if (albumsGridState.isScrollInProgress) 0.988f else 1f,
        animationSpec = OriginSpringFloat,
        label = "albums_scroll_bounce",
    )

    LazyVerticalGrid(
        state = albumsGridState,
        columns = GridCells.Fixed(3),
        modifier = modifier
            .fillMaxSize()
            .originVerticalRubberBand()
            .graphicsLayer { clip = false },
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 6.dp,
            bottom = bottomPadding + 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "albums_pill_switcher", span = { GridItemSpan(maxLineSpan) }) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                PhotosAlbumsPillSwitcher(
                    isAlbumsSelected = true,
                    onSelectPhotos = onSwitchToPhotos,
                    onSelectAlbums = {},
                )
            }
        }

        // Main 3-column frosted glass Albums Grid (All, Camera, Favorites, Videos, Screenshots, Screen Recordings)
        itemsIndexed(
            items = mainAlbums,
            key = { _, it -> "main_${it.type.name}" },
        ) { idx, album ->
            CompactAlbumGlassCard(
                title = album.type.title,
                count = album.itemCount,
                previews = fillFourPreviews(albumPreviewMap[album.type].orEmpty(), fallbackPool),
                hasOwnMedia = album.itemCount > 0,
                icon = albumIcon(album.type),
                mediaRepository = mediaRepository,
                onClick = { onOpenAlbum(album.type) },
                modifier = Modifier
                    .originScroll3DParallax(index = idx, depth = 0.85f)
                    .graphicsLayer {
                        scaleX = albumsScrollScale
                        scaleY = albumsScrollScale
                    }
                    .testTag("album_card_${album.type.name.lowercase()}"),
            )
        }

        // "More albums" Section
        item(key = "more_albums_header", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "More albums",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = onPrimary,
                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp, start = 2.dp),
            )
        }

        itemsIndexed(
            items = moreAlbums,
            key = { _, it -> "more_${it.type.name}" },
        ) { idx, album ->
            CompactAlbumGlassCard(
                title = album.type.title,
                count = album.itemCount,
                previews = albumPreviewMap[album.type].orEmpty(),
                hasOwnMedia = album.itemCount > 0,
                icon = albumIcon(album.type),
                mediaRepository = mediaRepository,
                onClick = { onOpenAlbum(album.type) },
                modifier = Modifier
                    .originScroll3DParallax(index = idx, depth = 0.85f)
                    .graphicsLayer {
                        scaleX = albumsScrollScale
                        scaleY = albumsScrollScale
                    }
                    .testTag("album_card_${album.type.name.lowercase()}"),
            )
        }

        // "Intelligent classification" Horizontal Preview Row + "More >"
        item(key = "smart_classification_section", span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .liquidGlassClickable(
                            pressedScale = 0.98f,
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOpenOverlay(AlbumOverlayScreen.CLASSIFICATION) },
                        )
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Intelligent classification",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = onSecondary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "View all classifications",
                        tint = onSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(Modifier.height(6.dp))

                LazyRow(
                    modifier = Modifier.originHorizontalRubberBand(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    lazyRowItems(
                        items = classifications,
                        key = { it.category.name },
                    ) { summary ->
                        val preview = summary.items.firstOrNull()
                        SmartPreviewChipCard(
                            summary = summary,
                            previewItem = preview,
                            mediaRepository = mediaRepository,
                            onClick = { onSelectCategory(summary.category) },
                        )
                    }
                }
            }
        }

        // Bottom Frosted Utility Rows
        item(key = "utility_rows_section", span = { GridItemSpan(maxLineSpan) }) {
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                shape = RoundedCornerShape(26.dp),
                strong = true,
                elevation = 10.dp,
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AlbumUtilityRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Cleanup suggestions",
                        subtitle = "Duplicates, large videos & blurry shots",
                        count = cleanupCount,
                        onClick = { onOpenOverlay(AlbumOverlayScreen.CLEANUP) },
                        testTag = "utility_cleanup",
                    )
                    AlbumUtilityRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Recently deleted",
                        subtitle = "Items stay for 30 days",
                        count = trashCount,
                        onClick = { onOpenOverlay(AlbumOverlayScreen.TRASH) },
                        testTag = "utility_trash",
                    )
                    AlbumUtilityRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Hidden",
                        subtitle = "Hidden from your main gallery",
                        count = hiddenCount,
                        onClick = { onOpenOverlay(AlbumOverlayScreen.HIDDEN) },
                        testTag = "utility_hidden",
                    )
                    AlbumUtilityRow(
                        icon = Icons.Rounded.Lock,
                        title = "Private Space",
                        subtitle = "Protected by 4-digit PIN lock",
                        count = privateCount,
                        onClick = { onOpenOverlay(AlbumOverlayScreen.PRIVATE_SPACE) },
                        testTag = "utility_private",
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactAlbumGlassCard(
    title: String,
    count: Int,
    previews: List<MediaItem>,
    hasOwnMedia: Boolean,
    icon: ImageVector,
    mediaRepository: MediaRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassClickable(
                pressedScale = 0.95f,
                shape = RoundedCornerShape(16.dp),
                onClick = onClick,
            )
            .padding(bottom = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .monoGlassSurface(
                    shape = shape,
                    strong = true,
                    elevation = 10.dp,
                    borderWidth = 1.dp,
                    showSheen = true,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (hasOwnMedia && previews.isNotEmpty()) {
                val cover = previews.first()
                MediaThumbnailImage(
                    uri = cover.uri,
                    isVideo = cover.isVideo,
                    contentDescription = title,
                    mediaRepository = mediaRepository,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(RoundedCornerShape(17.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (glass.isDark) Color.White.copy(alpha = 0.05f)
                            else Color.White.copy(alpha = 0.14f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = onPrimary.copy(alpha = 0.80f),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
            ),
            color = onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
            ),
            color = onSecondary,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun SmartPreviewChipCard(
    summary: ClassificationSummary,
    previewItem: MediaItem?,
    mediaRepository: MediaRepository,
    onClick: () -> Unit,
) {
    val glass = LocalMonoGlass.current
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .size(width = 112.dp, height = 104.dp)
            .monoGlassSurface(shape = shape, strong = true, elevation = 8.dp, showSheen = true)
            .liquidGlassClickable(pressedScale = 0.95f, shape = shape, onClick = onClick)
            .testTag("smart_preview_${summary.category.name.lowercase()}"),
    ) {
        if (previewItem != null) {
            MediaThumbnailImage(
                uri = previewItem.uri,
                isVideo = previewItem.isVideo,
                contentDescription = summary.category.title,
                mediaRepository = mediaRepository,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(15.dp)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 3.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(bottomStart = 15.dp, bottomEnd = 15.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        if (glass.isDark) Color.White.copy(alpha = 0.08f)
                        else Color.Black.copy(alpha = 0.08f),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 9.dp, vertical = 7.dp),
        ) {
            Text(
                text = summary.category.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (previewItem != null) Color.White else glassOnSurfacePrimary(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${summary.items.size}",
                style = MaterialTheme.typography.labelSmall,
                color = if (previewItem != null) Color.White.copy(alpha = 0.85f) else glassOnSurfaceSecondary(),
            )
        }
    }
}

@Composable
private fun AlbumUtilityRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    count: Int,
    onClick: () -> Unit,
    testTag: String,
) {
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .liquidGlassClickable(
                pressedScale = 0.98f,
                shape = RoundedCornerShape(18.dp),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (glass.isDark) Color.White.copy(alpha = 0.14f)
                    else Color.White.copy(alpha = 0.34f),
                )
                .border(1.dp, Color.White.copy(alpha = if (glass.isDark) 0.32f else 0.92f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = onPrimary, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = onPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = onSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (glass.isDark) Color.White.copy(alpha = 0.14f)
                    else Color.Black.copy(alpha = 0.08f),
                )
                .padding(horizontal = 9.dp, vertical = 3.dp),
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = onPrimary,
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = onSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun albumIcon(type: AlbumType): ImageVector = when (type) {
    AlbumType.ALL -> Icons.Rounded.Collections
    AlbumType.CAMERA -> Icons.Rounded.CameraAlt
    AlbumType.FAVORITES -> Icons.Rounded.Favorite
    AlbumType.VIDEOS -> Icons.Rounded.Videocam
    AlbumType.SCREENSHOTS -> Icons.Rounded.Screenshot
    AlbumType.SCREEN_RECORDINGS -> Icons.Rounded.VideoLibrary
    AlbumType.INSTAGRAM -> Icons.Rounded.PhotoCamera
    AlbumType.RESTORED -> Icons.Rounded.Restore
    AlbumType.PICTURES -> Icons.Rounded.Image
    AlbumType.DOWNLOADS -> Icons.Rounded.Download
    AlbumType.MOVIES -> Icons.Rounded.Movie
    AlbumType.SNAPCHAT -> Icons.Rounded.AutoAwesome
    AlbumType.WHATSAPP -> Icons.Rounded.Forum
    AlbumType.OTHER -> Icons.Rounded.Folder
}
