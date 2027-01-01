package com.monobhai.monophoto.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.ui.components.EmptyGlassStateCard
import com.monobhai.monophoto.ui.components.MediaGridTile
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.originScroll3DParallax
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

@Composable
fun FavoritesScreen(
    favorites: List<MediaItem>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onBrowsePhotos: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedUriKeys: Set<String> = emptySet(),
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit = { _, _ -> },
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit = { _, _ -> },
) {
    val columns = LocalGlassSettings.current.gridColumns.coerceIn(3, 5)
    Column(modifier = modifier.fillMaxSize()) {
        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = stringResource(R.string.empty_favorites_title),
                    body = stringResource(R.string.empty_favorites_body),
                    showArtwork = false,
                    primaryLabel = stringResource(R.string.tab_photos),
                    primaryIcon = Icons.Rounded.PhotoLibrary,
                    onPrimaryClick = onBrowsePhotos,
                )
            }
        } else {
            val gridState = rememberLazyGridState()
            val scrollScale by animateFloatAsState(
                targetValue = if (gridState.isScrollInProgress) 0.988f else 1f,
                animationSpec = OriginSpringFloat,
                label = "favorites_scroll_bounce",
            )
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .originVerticalRubberBand()
                    .graphicsLayer { clip = false },
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = bottomPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = favorites,
                    key = { _, item -> item.id },
                ) { index, item ->
                    MediaGridTile(
                        item = item,
                        mediaRepository = mediaRepository,
                        isSelectionMode = isSelectionMode,
                        isSelected = item.uriKey in selectedUriKeys,
                        onClick = {
                            if (isSelectionMode) onToggleSelection(item, favorites)
                            else onItemClick(favorites, index)
                        },
                        onLongClick = { onEnterSelection(favorites, item) },
                        modifier = Modifier
                            .originScroll3DParallax(index = index)
                            .graphicsLayer {
                                scaleX = scrollScale
                                scaleY = scrollScale
                            },
                    )
                }
            }
        }
    }
}
