package com.monobhai.monophoto.ui.screens

import android.content.Intent
import android.widget.MediaController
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.OriginSpringIntOffset
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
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
                    mediaRepository = mediaRepository,
                    onStartPlay = { playingVideoUri = item.uriKey },
                    onTapBackground = { chromeVisible = !chromeVisible },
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

        // Top glass bar
        AnimatedVisibility(
            visible = chromeVisible && dragProgress < 0.08f,
            enter = fadeIn(animationSpec = spring(stiffness = 380f)) + slideInVertically(OriginSpringIntOffset) { -it },
            exit = fadeOut(animationSpec = tween(140)) + slideOutVertically(OriginSpringIntOffset) { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ViewerCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onClose,
                    modifier = Modifier.testTag("viewer_back_button"),
                )
                Spacer(Modifier.width(12.dp))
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
                        color = Color.White.copy(alpha = 0.75f),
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

        // Bottom floating liquid glass action pill
        AnimatedVisibility(
            visible = chromeVisible && dragProgress < 0.08f,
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
                    .clip(RoundedCornerShape(34.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xC2181A20), Color(0xD40D0F14)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.14f)),
                        ),
                        shape = RoundedCornerShape(34.dp),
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

                if (!currentItem.isVideo) {
                    ViewerActionButton(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.action_edit),
                        tint = Color.White,
                        onClick = { onEdit(currentItem) },
                        modifier = Modifier.testTag("viewer_edit_button"),
                    )
                }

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
    mediaRepository: MediaRepository,
    onStartPlay: () -> Unit,
    onTapBackground: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(item.uriKey) {
                detectTapGestures(onTap = { onTapBackground() })
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isPlaying) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(item.uri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                        setOnErrorListener { _, _, _ ->
                            onOpenExternal()
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            MediaThumbnailImage(
                uri = item.uri,
                isVideo = true,
                contentDescription = item.displayName,
                mediaRepository = mediaRepository,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f)),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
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
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                        .liquidGlassClickable(
                            shape = RoundedCornerShape(20.dp),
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
                    )
                }
            }
        }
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
            .background(Color.Black.copy(alpha = 0.48f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
            .liquidGlassClickable(
                pressedScale = 0.88f,
                shape = CircleShape,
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
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .liquidGlassClickable(
                pressedScale = 0.88f,
                shape = RoundedCornerShape(22.dp),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1,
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
