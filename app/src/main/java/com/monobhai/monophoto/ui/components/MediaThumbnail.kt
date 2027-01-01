package com.monobhai.monophoto.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassSecondaryButton
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.MonoAccentButton
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glowOnTouchOverlay
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object VideoThumbCache {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaGridTile(
    item: MediaItem,
    mediaRepository: MediaRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    badgeLabel: String? = null,
) {
    val glass = LocalMonoGlass.current
    val shape = RoundedCornerShape(16.dp)
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.93f else 1f,
        animationSpec = OriginSpringFloat,
        label = "tile_select_scale",
    )
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(glass.tilePlaceholder)
            .border(
                width = if (isSelected) 2.dp else 0.75.dp,
                color = when {
                    isSelected -> Color.White
                    glass.isDark -> glass.rimHighlight.copy(alpha = 0.22f)
                    else -> glass.rimHighlight.copy(alpha = 0.80f)
                },
                shape = shape,
            )
            .glowOnTouchOverlay(shape = shape, enabled = true, showRimBoost = true)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("media_tile_${item.id}"),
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

        // Subtle bottom vignette for crisp badge contrast
        if (item.isVideo || item.isFavorite || badgeLabel != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)),
                        ),
                    ),
            )
        }

        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) Color.White.copy(alpha = 0.96f)
                        else Color.Black.copy(alpha = 0.36f),
                    )
                    .border(
                        width = 1.4.dp,
                        color = Color.White,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF0A0E14),
                        modifier = Modifier.size(15.dp),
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
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Favorite",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        if (badgeLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }

        if (item.isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = FormatUtils.formatDuration(item.durationMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
fun MediaThumbnailImage(
    uri: android.net.Uri,
    isVideo: Boolean,
    contentDescription: String,
    mediaRepository: MediaRepository,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    if (isVideo) {
        val key = uri.toString()
        var videoBitmap by remember(key) { mutableStateOf(VideoThumbCache.get(key)) }
        LaunchedEffect(key) {
            if (videoBitmap == null) {
                val loaded = mediaRepository.loadVideoThumbnail(uri)
                if (loaded != null) {
                    VideoThumbCache.put(key, loaded)
                    videoBitmap = loaded
                }
            }
        }
        val bmp = videoBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier,
            )
        } else {
            Box(
                modifier = modifier.background(LocalMonoGlass.current.tilePlaceholder),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = contentDescription,
                    tint = LocalMonoGlass.current.textSecondary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    } else {
        val request = remember(uri, context) {
            ImageRequest.Builder(context)
                .data(uri)
                .crossfade(180)
                .size(480)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

@Composable
fun EmptyGlassStateCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    showArtwork: Boolean = true,
    primaryLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = Icons.Rounded.PermMedia,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    secondaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = Icons.Rounded.AddPhotoAlternate,
) {
    val glass = LocalMonoGlass.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_gallery)
    } else {
        null
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier.widthIn(max = 460.dp),
            shape = RoundedCornerShape(30.dp),
            strong = true,
            elevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(visible = showArtwork, enter = fadeIn(), exit = fadeOut()) {
                    AsyncImage(
                        model = R.drawable.img_empty_gallery,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(22.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(glass.rimBright, glass.rimSubtle),
                                ),
                                shape = RoundedCornerShape(22.dp),
                            ),
                    )
                }
                if (showArtwork) {
                    Spacer(Modifier.height(18.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                    textAlign = TextAlign.Center,
                )
                if (primaryLabel != null && onPrimaryClick != null) {
                    Spacer(Modifier.height(20.dp))
                    MonoAccentButton(
                        label = primaryLabel,
                        icon = primaryIcon,
                        onClick = onPrimaryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_primary_button"),
                    )
                }
                if (secondaryLabel != null && onSecondaryClick != null) {
                    Spacer(Modifier.height(10.dp))
                    GlassSecondaryButton(
                        label = secondaryLabel,
                        icon = secondaryIcon,
                        onClick = onSecondaryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_secondary_button"),
                    )
                }
            }
        }
    }
}

object FormatUtils {
    private val fullDateFormat = SimpleDateFormat("EEE, MMM d, yyyy • h:mm a", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    fun formatDuration(millis: Long): String {
        if (millis <= 0L) return "0:00"
        val totalSeconds = millis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Unknown"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return "${DecimalFormat("#,##0.#").format(value)} ${units[digitGroups]}"
    }

    fun formatFullDate(millis: Long): String {
        if (millis <= 0L) return "Unknown date"
        return fullDateFormat.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        return shortDateFormat.format(Date(millis))
    }
}
