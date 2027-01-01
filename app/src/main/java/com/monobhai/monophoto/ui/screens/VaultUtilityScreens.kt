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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.monobhai.monophoto.data.CleanupBucket
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.ui.components.EmptyGlassStateCard
import com.monobhai.monophoto.ui.components.MediaGridTile
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.originHorizontalRubberBand
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

@Composable
fun CleanupSuggestionsScreen(
    buckets: Map<CleanupBucket, List<MediaItem>>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    isSelectionMode: Boolean,
    selectedUriKeys: Set<String>,
    onBack: () -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    onEnterSelection: (List<MediaItem>, MediaItem?) -> Unit,
    onToggleSelection: (MediaItem, List<MediaItem>) -> Unit,
    onMoveBucketToTrash: (List<MediaItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val hasAny = buckets.values.any { it.isNotEmpty() }

    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = "Cleanup suggestions",
            subtitle = "Free up space safely",
            onBack = onBack,
        )

        if (!hasAny) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = "Gallery looks clean",
                    body = "No duplicates, large videos, or blurry screenshots detected.",
                    showArtwork = false,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(CleanupBucket.entries, key = { it.name }) { bucket ->
                    val bucketItems = buckets[bucket].orEmpty()
                    if (bucketItems.isNotEmpty()) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(26.dp),
                            strong = true,
                            elevation = 10.dp,
                            contentPadding = PaddingValues(vertical = 14.dp),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = bucketIcon(bucket),
                                        contentDescription = null,
                                        tint = onPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${bucket.title} (${bucketItems.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = onPrimary,
                                        )
                                        Text(
                                            text = bucket.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSecondary,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (glass.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.85f))
                                            .border(1.dp, Color.White.copy(alpha = if (glass.isDark) 0.3f else 0.9f), RoundedCornerShape(16.dp))
                                            .liquidGlassClickable(
                                                pressedScale = 0.94f,
                                                shape = RoundedCornerShape(16.dp),
                                                onClick = { onEnterSelection(bucketItems, null) },
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("Select", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = onPrimary)
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                LazyRow(
                                    modifier = Modifier.originHorizontalRubberBand(),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(bucketItems.size, key = { idx -> "${bucket.name}_${bucketItems[idx].id}" }) { idx ->
                                        val item = bucketItems[idx]
                                        MediaGridTile(
                                            item = item,
                                            mediaRepository = mediaRepository,
                                            isSelectionMode = isSelectionMode,
                                            isSelected = item.uriKey in selectedUriKeys,
                                            onClick = {
                                                if (isSelectionMode) onToggleSelection(item, bucketItems)
                                                else onItemClick(bucketItems, idx)
                                            },
                                            onLongClick = { onEnterSelection(bucketItems, item) },
                                            modifier = Modifier.size(104.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentlyDeletedScreen(
    trashedItems: List<MediaItem>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onRestoreAll: (List<MediaItem>) -> Unit,
    onEmptyTrash: () -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val columns = LocalGlassSettings.current.gridColumns.coerceIn(3, 5)

    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = "Recently deleted",
            subtitle = "${trashedItems.size} items • 30-day recovery",
            onBack = onBack,
        )

        if (trashedItems.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VaultActionPill(
                    icon = Icons.Rounded.RestoreFromTrash,
                    label = "Restore all",
                    onClick = { onRestoreAll(trashedItems) },
                    isDark = glass.isDark,
                    ink = onPrimary,
                    modifier = Modifier.weight(1f).testTag("trash_restore_all"),
                )
                VaultActionPill(
                    icon = Icons.Rounded.DeleteSweep,
                    label = "Empty trash",
                    onClick = onEmptyTrash,
                    isDark = glass.isDark,
                    ink = onPrimary,
                    modifier = Modifier.weight(1f).testTag("trash_empty_all"),
                )
            }
        }

        if (trashedItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = "Recently deleted is empty",
                    body = "Deleted photos stay here for 30 days so you can restore them anytime.",
                    showArtwork = false,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(trashedItems, key = { _, item -> item.id }) { idx, item ->
                    MediaGridTile(
                        item = item,
                        mediaRepository = mediaRepository,
                        badgeLabel = "${item.daysRemainingInTrash}d",
                        onClick = { onItemClick(trashedItems, idx) },
                    )
                }
            }
        }
    }
}

@Composable
fun VaultMediaScreen(
    title: String,
    subtitle: String,
    emptyTitle: String,
    emptyBody: String,
    restoreLabel: String,
    isPrivate: Boolean,
    items: List<MediaItem>,
    mediaRepository: MediaRepository,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onRestoreAll: (List<MediaItem>) -> Unit,
    onTrashAll: (List<MediaItem>) -> Unit,
    onItemClick: (List<MediaItem>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val columns = LocalGlassSettings.current.gridColumns.coerceIn(3, 5)

    Column(modifier = modifier.fillMaxSize()) {
        OverlayHeaderBar(
            title = title,
            subtitle = subtitle,
            onBack = onBack,
        )

        if (items.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VaultActionPill(
                    icon = if (isPrivate) Icons.Rounded.LockOpen else Icons.Rounded.Visibility,
                    label = restoreLabel,
                    onClick = { onRestoreAll(items) },
                    isDark = glass.isDark,
                    ink = onPrimary,
                    modifier = Modifier.weight(1f),
                )
                VaultActionPill(
                    icon = Icons.Rounded.DeleteForever,
                    label = "Move to trash",
                    onClick = { onTrashAll(items) },
                    isDark = glass.isDark,
                    ink = onPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyGlassStateCard(
                    title = emptyTitle,
                    body = emptyBody,
                    showArtwork = false,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize().originVerticalRubberBand(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(items, key = { _, item -> item.id }) { idx, item ->
                    MediaGridTile(
                        item = item,
                        mediaRepository = mediaRepository,
                        onClick = { onItemClick(items, idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isDark: Boolean,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.86f))
            .border(1.dp, Color.White.copy(alpha = if (isDark) 0.35f else 0.92f), shape)
            .liquidGlassClickable(pressedScale = 0.95f, shape = shape, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
        )
    }
}

private fun bucketIcon(bucket: CleanupBucket): ImageVector = when (bucket) {
    CleanupBucket.DUPLICATES -> Icons.Rounded.FileCopy
    CleanupBucket.LARGE_VIDEOS -> Icons.Rounded.VideoFile
    CleanupBucket.BLURRY_SCREENSHOTS -> Icons.Rounded.BlurOn
}
