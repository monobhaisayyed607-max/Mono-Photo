package com.monobhai.monophoto.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.MediaRepository
import com.monobhai.monophoto.ui.components.FormatUtils
import com.monobhai.monophoto.ui.components.MediaThumbnailImage
import com.monobhai.monophoto.ui.components.PhotoMetadataEditorForm
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.MonoGlassSlider
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.OriginSpringIntOffset
import com.monobhai.monophoto.ui.theme.glowOnTouchOverlay
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PhotoViewerScreen(
    items: List<MediaItem>,
    initialIndex: Int,
    mediaRepository: MediaRepository,
    onClose: () -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    onEdit: (MediaItem) -> Unit,
    onDelete: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    onSaveMetadata: (MediaItem, String, Long, String) -> Unit = { _, _, _, _ -> },
) {
    if (items.isEmpty()) {
        onClose()
        return
    }

    val context = LocalContext.current
    val glass = LocalMonoGlass.current
    val safeStart = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { items.size })

    var chromeVisible by remember { mutableStateOf(true) }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var isEditingMetadata by remember { mutableStateOf(false) }
    var pendingImportedDelete by remember { mutableStateOf<MediaItem?>(null) }
    var playingVideoUri by remember { mutableStateOf<String?>(null) }

    val currentItem = items.getOrElse(pagerState.currentPage) { items.first() }

    LaunchedEffect(pagerState.currentPage) {
        isCurrentPageZoomed = false
        playingVideoUri = null
        chromeVisible = true
        isEditingMetadata = false
    }

    BackHandler {
        when {
            showInfoSheet && isEditingMetadata -> isEditingMetadata = false
            showInfoSheet -> showInfoSheet = false
            playingVideoUri != null -> playingVideoUri = null
            else -> onClose()
        }
    }

    val dismissScope = rememberCoroutineScope()
    val dismissOffsetY = remember { Animatable(0f) }
    val dragProgress = (dismissOffsetY.value / 520f).coerceIn(0f, 1f)
    val dragScale = (1f - dragProgress * 0.28f).coerceIn(0.72f, 1f)
    val backdropAlpha = (1f - dragProgress * 0.72f).coerceIn(0.28f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07080B).copy(alpha = backdropAlpha)),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isCurrentPageZoomed && playingVideoUri == null && dismissOffsetY.value < 6f,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isCurrentPageZoomed && playingVideoUri == null) {
                        Modifier.pointerInput(pagerState.currentPage) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dismissOffsetY.value > 220f) {
                                        onClose()
                                    } else {
                                        dismissScope.launch {
                                            dismissOffsetY.animateTo(0f, OriginSpringFloat)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    dismissScope.launch {
                                        dismissOffsetY.animateTo(0f, OriginSpringFloat)
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    val next = (dismissOffsetY.value + dragAmount).coerceAtLeast(0f)
                                    if (next > 0f || dismissOffsetY.value > 0f) {
                                        change.consume()
                                        dismissScope.launch { dismissOffsetY.snapTo(next) }
                                    }
                                },
                            )
                        }
                    } else Modifier,
                )
                .graphicsLayer {
                    translationY = dismissOffsetY.value
                    scaleX = dragScale
                    scaleY = dragScale
                },
            key = { index -> items[index].id },
        ) { page ->
            val item = items[page]
            if (item.isVideo) {
                VideoViewerPage(
                    item = item,
                    isPlaying = playingVideoUri == item.uriKey,
                    controlsVisible = chromeVisible && dragProgress < 0.08f,
                    mediaRepository = mediaRepository,
                    onStartPlay = {
                        playingVideoUri = item.uriKey
                        chromeVisible = true
                    },
                    onToggleControls = { chromeVisible = !chromeVisible },
                    onShowControls = { chromeVisible = true },
                    onOpenExternal = {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(item.uri, item.mimeType.ifBlank { "video/*" })
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, item.displayName))
                        } catch (_: Exception) {
                            Toast.makeText(context, "No video player found.", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            } else {
                ZoomableImagePage(
                    item = item,
                    onZoomChanged = { zoomed ->
                        if (page == pagerState.currentPage) {
                            isCurrentPageZoomed = zoomed
                        }
                    },
                    onSingleTap = { chromeVisible = !chromeVisible },
                )
            }
        }

        // Fixed inset container keeps the frosted top bar strictly below the status bar and cutout at all times
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedVisibility(
                visible = chromeVisible && dragProgress < 0.08f,
                enter = fadeIn(animationSpec = tween(180)) +
                    slideInVertically(animationSpec = spring(dampingRatio = 1f, stiffness = 420f)) { -it },
                exit = fadeOut(animationSpec = tween(140)) +
                    slideOutVertically(animationSpec = tween(160)) { -it },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 620.dp)
                            .fillMaxWidth()
                            .viewerLiquidGlassCapsule(
                                shape = RoundedCornerShape(30.dp),
                                elevation = 18.dp,
                            )
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ViewerCircleButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onClose,
                            modifier = Modifier.testTag("viewer_back_button"),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentItem.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = FormatUtils.formatShortDate(currentItem.dateTakenMillis) + " • ${pagerState.currentPage + 1}/${items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ViewerCircleButton(
                            icon = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.action_info),
                            onClick = { showInfoSheet = true },
                            modifier = Modifier.testTag("viewer_info_button"),
                        )
                    }
                }
            }
        }

        // Bottom floating liquid glass action pill (hidden while in-app video controls are active)
        val isVideoPlayerActive = currentItem.isVideo && playingVideoUri == currentItem.uriKey
        AnimatedVisibility(
            visible = chromeVisible && dragProgress < 0.08f && !isVideoPlayerActive,
            enter = fadeIn(animationSpec = spring(stiffness = 380f)) + slideInVertically(OriginSpringIntOffset) { it },
            exit = fadeOut(animationSpec = tween(140)) + slideOutVertically(OriginSpringIntOffset) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            val favScale by animateFloatAsState(
                targetValue = if (currentItem.isFavorite) 1.15f else 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
                label = "fav_pop",
            )
            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .viewerLiquidGlassCapsule(
                        shape = RoundedCornerShape(34.dp),
                        elevation = 22.dp,
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ViewerActionButton(
                    icon = Icons.Outlined.Share,
                    label = stringResource(R.string.action_share),
                    tint = Color.White,
                    onClick = {
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = currentItem.mimeType.ifBlank { if (currentItem.isVideo) "video/*" else "image/*" }
                                putExtra(Intent.EXTRA_STREAM, currentItem.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.action_share)))
                        } catch (_: Exception) {
                            Toast.makeText(context, "Unable to share this item.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("viewer_share_button"),
                )

                ViewerActionButton(
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.action_edit),
                    tint = Color.White,
                    onClick = { onEdit(currentItem) },
                    modifier = Modifier.testTag("viewer_edit_button"),
                )

                ViewerActionButton(
                    icon = if (currentItem.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = stringResource(R.string.action_favorite),
                    tint = Color.White,
                    iconModifier = Modifier.graphicsLayer {
                        scaleX = favScale
                        scaleY = favScale
                    },
                    onClick = { onToggleFavorite(currentItem) },
                    modifier = Modifier.testTag("viewer_favorite_button"),
                )

                ViewerActionButton(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.action_delete),
                    tint = Color.White.copy(alpha = 0.88f),
                    onClick = {
                        if (currentItem.isImported) {
                            pendingImportedDelete = currentItem
                        } else {
                            onDelete(currentItem)
                        }
                    },
                    modifier = Modifier.testTag("viewer_delete_button"),
                )
            }
        }
    }

    // Confirm remove for imported Photo Picker references
    val deleteTarget = pendingImportedDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingImportedDelete = null },
            containerColor = if (glass.isDark) Color(0xFF17191F) else Color(0xFFF2F4F8),
            title = {
                Text(stringResource(R.string.viewer_delete_confirm_title), color = glass.textPrimary)
            },
            text = {
                Text(stringResource(R.string.viewer_delete_confirm_body), color = glass.textSecondary)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportedDelete = null
                        onDelete(deleteTarget)
                    },
                ) {
                    Text(stringResource(R.string.action_delete), color = glass.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportedDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = glass.textSecondary)
                }
            },
        )
    }

    // Frosted Glass Photo Details Sheet — glides up with OriginOS spring overshoot
    AnimatedVisibility(
        visible = showInfoSheet,
        enter = fadeIn(animationSpec = spring(stiffness = 360f)),
        exit = fadeOut(animationSpec = tween(180)),
    ) {
        val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
        val sheetBg = if (glass.isDark) {
            Color(0xFF171A22).copy(alpha = 0.95f)
        } else {
            Color(0xFFF2F5FA).copy(alpha = 0.95f)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        isEditingMetadata = false
                        showInfoSheet = false
                    },
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .animateEnterExit(
                        enter = slideInVertically(animationSpec = OriginSpringIntOffset) { it } +
                            scaleIn(initialScale = 0.96f, animationSpec = OriginSpringFloat),
                        exit = slideOutVertically(animationSpec = OriginSpringIntOffset) { it } +
                            fadeOut(animationSpec = tween(160)),
                    )
                    .clip(sheetShape)
                    .background(sheetBg)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                glass.rimHighlight.copy(alpha = if (glass.isDark) 0.50f else 0.98f),
                                glass.rimHighlight.copy(alpha = 0.14f),
                            ),
                        ),
                        shape = sheetShape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .imePadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 14.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(glass.textTertiary.copy(alpha = 0.45f)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.viewer_info_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.textPrimary,
                    )
                    if (!isEditingMetadata) {
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    if (glass.isDark) Color.White.copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.72f),
                                )
                                .border(
                                    width = 1.dp,
                                    color = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.36f else 0.90f),
                                    shape = RoundedCornerShape(24.dp),
                                )
                                .liquidGlassClickable(
                                    pressedScale = 0.94f,
                                    shape = RoundedCornerShape(24.dp),
                                    onClick = { isEditingMetadata = true },
                                )
                                .padding(horizontal = 14.dp)
                                .testTag("metadata_edit_button"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.metadata_edit),
                                tint = glass.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.metadata_edit),
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.textPrimary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                AnimatedContent(
                    targetState = isEditingMetadata,
                    transitionSpec = {
                        (fadeIn(OriginSpringFloat) + scaleIn(initialScale = 0.97f, animationSpec = OriginSpringFloat)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.98f, animationSpec = tween(120)))
                    },
                    label = "metadata_edit_swap",
                ) { editing ->
                    if (editing) {
                        PhotoMetadataEditorForm(
                            item = currentItem,
                            onCancel = { isEditingMetadata = false },
                            onSave = { title, dateMillis, locationTag ->
                                onSaveMetadata(currentItem, title, dateMillis, locationTag)
                                isEditingMetadata = false
                            },
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            InfoDetailRow("Title", currentItem.displayName)
                            InfoDetailRow("Capture Date", FormatUtils.formatFullDate(currentItem.dateTakenMillis))
                            InfoDetailRow(
                                "Location",
                                currentItem.locationName ?: stringResource(R.string.metadata_location_none),
                            )
                            InfoDetailRow("File Size", FormatUtils.formatFileSize(currentItem.sizeBytes))
                            val resText = if (currentItem.width > 0 && currentItem.height > 0) {
                                "${currentItem.width} × ${currentItem.height} px"
                            } else {
                                "Unknown"
                            }
                            InfoDetailRow("Resolution", resText)
                            if (currentItem.isVideo && currentItem.durationMillis > 0L) {
                                InfoDetailRow("Duration", FormatUtils.formatDuration(currentItem.durationMillis))
                            }
                            InfoDetailRow("Format", currentItem.mimeType)
                            InfoDetailRow("Folder / Path", currentItem.relativePath.ifBlank { currentItem.folderName })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ZoomableImagePage(
    item: MediaItem,
    onZoomChanged: (Boolean) -> Unit,
    onSingleTap: () -> Unit,
) {
    val context = LocalContext.current
    var scale by remember(item.uriKey) { mutableFloatStateOf(1f) }
    var offset by remember(item.uriKey) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(scale) {
        onZoomChanged(scale > 1.02f)
    }

    val request = remember(item.uri, context) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .crossfade(160)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uriKey) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        if (scale > 1.1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.6f
                        }
                    },
                )
            }
            .pointerInput(item.uriKey, scale > 1.02f) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                    if (newScale > 1.01f) {
                        val maxX = (size.width * (newScale - 1f)) / 2f
                        val maxY = (size.height * (newScale - 1f)) / 2f
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (offset.y + pan.y).coerceIn(-maxY, maxY),
                        )
                    } else {
                        offset = Offset.Zero
                    }
                    scale = newScale
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = request,
            contentDescription = item.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
        )
    }
}

@Composable
private fun VideoViewerPage(
    item: MediaItem,
    isPlaying: Boolean,
    controlsVisible: Boolean,
    mediaRepository: MediaRepository,
    onStartPlay: () -> Unit,
    onToggleControls: () -> Unit,
    onShowControls: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    var videoViewRef by remember(item.uriKey) { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember(item.uriKey) { mutableStateOf<MediaPlayer?>(null) }
    var isVideoPrepared by remember(item.uriKey) { mutableStateOf(false) }
    var isActuallyPlaying by remember(item.uriKey) { mutableStateOf(false) }
    var isCompleted by remember(item.uriKey) { mutableStateOf(false) }
    var isMuted by remember(item.uriKey) { mutableStateOf(false) }
    var positionMs by remember(item.uriKey) { mutableIntStateOf(0) }
    var durationMs by remember(item.uriKey) { mutableIntStateOf(item.durationMillis.toInt().coerceAtLeast(0)) }
    var isScrubbing by remember(item.uriKey) { mutableStateOf(false) }
    var scrubValueMs by remember(item.uriKey) { mutableFloatStateOf(0f) }

    DisposableEffect(item.uriKey, isPlaying) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {
            }
            videoViewRef = null
            mediaPlayerRef = null
            isVideoPrepared = false
            isActuallyPlaying = false
        }
    }

    LaunchedEffect(isPlaying, isVideoPrepared, isActuallyPlaying, isScrubbing) {
        while (isPlaying && isVideoPrepared && isActuallyPlaying && !isScrubbing) {
            val vv = videoViewRef
            if (vv != null) {
                positionMs = vv.currentPosition.coerceAtLeast(0)
                if (vv.duration > 0) durationMs = vv.duration
            }
            delay(200L)
        }
    }

    val togglePlayback: () -> Unit = {
        val vv = videoViewRef
        if (vv != null && isVideoPrepared) {
            if (isCompleted) {
                vv.seekTo(0)
                positionMs = 0
                isCompleted = false
                vv.start()
                isActuallyPlaying = true
            } else if (vv.isPlaying) {
                vv.pause()
                isActuallyPlaying = false
            } else {
                vv.start()
                isActuallyPlaying = true
            }
        }
    }

    val seekBy: (Int) -> Unit = { deltaMs ->
        val vv = videoViewRef
        if (vv != null && isVideoPrepared) {
            val maxDur = durationMs.coerceAtLeast(vv.duration.coerceAtLeast(0))
            val target = (vv.currentPosition + deltaMs).coerceIn(0, maxDur)
            vv.seekTo(target)
            positionMs = target
            isCompleted = false
        }
    }

    val toggleMute: () -> Unit = {
        val next = !isMuted
        isMuted = next
        val vol = if (next) 0f else 1f
        try {
            mediaPlayerRef?.setVolume(vol, vol)
        } catch (_: Exception) {
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uriKey, isPlaying) {
                detectTapGestures(onTap = { onToggleControls() })
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isPlaying) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        videoViewRef = this
                        setVideoURI(item.uri)
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            mp.isLooping = false
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            isVideoPrepared = true
                            durationMs = mp.duration.coerceAtLeast(0)
                            positionMs = 0
                            isCompleted = false
                            start()
                            isActuallyPlaying = true
                        }
                        setOnCompletionListener {
                            isActuallyPlaying = false
                            isCompleted = true
                            positionMs = durationMs
                            onShowControls()
                        }
                        setOnErrorListener { _, _, _ ->
                            onOpenExternal()
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Center frosted 3D Liquid Glass Play/Pause + Skip controls
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = spring(stiffness = 380f)) + scaleIn(initialScale = 0.88f, animationSpec = OriginSpringFloat),
                exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.90f, animationSpec = tween(150)),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FrostedVideoMiniCircle(
                        icon = Icons.Rounded.Replay10,
                        contentDescription = "Back 10 seconds",
                        onClick = { seekBy(-10_000) },
                        modifier = Modifier.testTag("viewer_video_rewind_button"),
                    )
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x99262D3B), Color(0xAA10141D)),
                                ),
                            )
                            .border(
                                width = 1.25.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.84f), Color.White.copy(alpha = 0.22f)),
                                ),
                                shape = CircleShape,
                            )
                            .liquidGlassClickable(
                                pressedScale = 0.88f,
                                shape = CircleShape,
                                onClick = togglePlayback,
                            )
                            .testTag("viewer_video_play_pause_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isActuallyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isActuallyPlaying) "Pause video" else "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    FrostedVideoMiniCircle(
                        icon = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10 seconds",
                        onClick = { seekBy(10_000) },
                        modifier = Modifier.testTag("viewer_video_forward_button"),
                    )
                }
            }

            // Bottom frosted 3D Liquid Glass Seek & Control Bar
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = spring(stiffness = 380f)) + slideInVertically(OriginSpringIntOffset) { it },
                exit = fadeOut(animationSpec = tween(150)) + slideOutVertically(OriginSpringIntOffset) { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
            ) {
                val safeDuration = durationMs.coerceAtLeast(1).toFloat()
                val shownPosMs = if (isScrubbing) scrubValueMs else positionMs.toFloat().coerceIn(0f, safeDuration)
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .viewerLiquidGlassCapsule(
                            shape = RoundedCornerShape(28.dp),
                            elevation = 20.dp,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(shownPosMs.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.widthIn(min = 38.dp),
                        )
                        MonoGlassSlider(
                            value = shownPosMs,
                            valueRange = 0f..safeDuration,
                            onValueChange = { nextMs ->
                                isScrubbing = true
                                scrubValueMs = nextMs
                                positionMs = nextMs.toInt()
                                isCompleted = false
                                val vv = videoViewRef
                                if (vv != null && isVideoPrepared) {
                                    vv.seekTo(nextMs.toInt())
                                }
                                isScrubbing = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("viewer_video_seek_slider"),
                        )
                        Text(
                            text = FormatUtils.formatDuration(durationMs.toLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.widthIn(min = 38.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ViewerCircleButton(
                                icon = if (isActuallyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isActuallyPlaying) "Pause" else "Play",
                                onClick = togglePlayback,
                                modifier = Modifier.testTag("viewer_video_bar_play_pause"),
                            )
                            ViewerCircleButton(
                                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isMuted) "Unmute video" else "Mute video",
                                onClick = toggleMute,
                                modifier = Modifier.testTag("viewer_video_mute_button"),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                                .liquidGlassClickable(
                                    pressedScale = 0.93f,
                                    shape = RoundedCornerShape(24.dp),
                                    onClick = onOpenExternal,
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_open_external),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        } else {
            MediaThumbnailImage(
                uri = item.uri,
                isVideo = true,
                contentDescription = item.displayName,
                mediaRepository = mediaRepository,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = spring(stiffness = 380f)) + scaleIn(initialScale = 0.88f, animationSpec = OriginSpringFloat),
                exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.90f, animationSpec = tween(140)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x99262D3B), Color(0xAA10141D)),
                                ),
                            )
                            .border(
                                width = 1.25.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.24f)),
                                ),
                                shape = CircleShape,
                            )
                            .liquidGlassClickable(
                                pressedScale = 0.88f,
                                shape = CircleShape,
                                onClick = onStartPlay,
                            )
                            .testTag("viewer_play_video_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xB81A202B), Color(0xCC0D1118)),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.50f), Color.White.copy(alpha = 0.16f)),
                                ),
                                shape = RoundedCornerShape(24.dp),
                            )
                            .liquidGlassClickable(
                                shape = RoundedCornerShape(24.dp),
                                onClick = onOpenExternal,
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_open_external),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private val ViewerGlassPressSpring = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 360f,
)

/**
 * Translucent, frosted iOS 3D Liquid Glass capsule matching the Quick Edit design language:
 * ambient drop shadow, layered dark glass tint, vertical specular sheen + diagonal reflection,
 * soft top-edge inner glass highlight, and crisp 1dp luminous white/silver rim border.
 */
private fun Modifier.viewerLiquidGlassCapsule(
    shape: Shape,
    elevation: Dp = 20.dp,
    borderWidth: Dp = 1.dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Color.Black.copy(alpha = 0.68f),
        spotColor = Color.Black.copy(alpha = 0.68f),
        clip = false,
    )
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF333F54).copy(alpha = 0.44f),
                Color(0xFF141B27).copy(alpha = 0.30f),
                Color(0xFF1E2738).copy(alpha = 0.40f),
            ),
        ),
        shape = shape,
    )
    .drawBehind {
        // Luminous inner top-edge glass sheen highlight + subtle lower depth well
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.36f),
                0.14f to Color.White.copy(alpha = 0.14f),
                0.38f to Color.Transparent,
                0.76f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.26f),
            ),
        )
        // Diagonal specular reflection sweep for curved 3D Liquid Glass volume
        drawRect(
            brush = Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.26f),
                0.24f to Color.White.copy(alpha = 0.08f),
                0.50f to Color.Transparent,
                0.74f to Color.Transparent,
                1.0f to Color(0xFFE1EAFA).copy(alpha = 0.16f),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
    }
    .border(
        width = borderWidth,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                Color(0xFFDFE8F8).copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.26f),
                Color(0xFFF0F5FE).copy(alpha = 0.60f),
            ),
            start = Offset.Zero,
            end = Offset.Infinite,
        ),
        shape = shape,
    )

/**
 * Replaces Material ripple with crisp Glow on Touch radial specular light and 120Hz spring press-scale.
 */
@Composable
private fun Modifier.viewerGlowPressClickable(
    shape: Shape,
    pressedScale: Float = 0.90f,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = ViewerGlassPressSpring,
        label = "viewer_glass_press_scale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .glowOnTouchOverlay(shape = shape, enabled = true, showRimBoost = true)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
}

@Composable
private fun FrostedVideoMiniCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(50.dp)
            .viewerLiquidGlassCapsule(
                shape = CircleShape,
                elevation = 12.dp,
            )
            .viewerGlowPressClickable(
                shape = CircleShape,
                pressedScale = 0.88f,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ViewerCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                ),
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.16f),
                    ),
                ),
                shape = CircleShape,
            )
            .viewerGlowPressClickable(
                shape = CircleShape,
                pressedScale = 0.88f,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ViewerActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(min = 52.dp)
            .heightIn(min = 48.dp)
            .viewerGlowPressClickable(
                shape = RoundedCornerShape(24.dp),
                pressedScale = 0.90f,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = iconModifier.size(22.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.94f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun InfoDetailRow(label: String, value: String) {
    val glass = LocalMonoGlass.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = glass.textSecondary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = glass.textPrimary,
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = glass.textTertiary.copy(alpha = 0.2f))
    }
}
