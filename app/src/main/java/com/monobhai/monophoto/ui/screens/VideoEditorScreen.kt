package com.monobhai.monophoto.ui.screens

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.VideoEditProcessor
import com.monobhai.monophoto.data.VideoEditState
import com.monobhai.monophoto.data.VideoFilterPreset
import com.monobhai.monophoto.ui.components.FormatUtils
import com.monobhai.monophoto.ui.theme.MonoGlassSlider
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glowOnTouchOverlay
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class VideoEditorTab {
    TRIM,
    SPEED,
    FILTERS,
    ADJUST,
    AUDIO,
}

private val VideoSpeedOptions = listOf(0.5f, 1f, 1.5f, 2f)

private val VideoGlassSpring = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 360f,
)

@Composable
fun VideoEditorScreen(
    item: MediaItem,
    isSaving: Boolean,
    savingLabel: String?,
    onClose: () -> Unit,
    onSave: (VideoEditState) -> Unit,
    onExportGif: (VideoEditState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val initialDuration = item.durationMillis.coerceAtLeast(0L)

    var editState by remember(item.uriKey) {
        mutableStateOf(
            VideoEditState(
                trimStartMs = 0L,
                trimEndMs = initialDuration,
                durationMs = initialDuration,
            ),
        )
    }
    var activeTab by remember { mutableStateOf(VideoEditorTab.TRIM) }
    var timelineFrames by remember(item.uriKey) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var boomerangFrames by remember(item.uriKey) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoadingBoomerang by remember(item.uriKey) { mutableStateOf(false) }
    var boomerangFrameIdx by remember(item.uriKey) { mutableIntStateOf(0) }
    var boomerangForward by remember(item.uriKey) { mutableStateOf(true) }

    var mediaPlayerRef by remember(item.uriKey) { mutableStateOf<MediaPlayer?>(null) }
    var textureViewRef by remember(item.uriKey) { mutableStateOf<TextureView?>(null) }
    var isPrepared by remember(item.uriKey) { mutableStateOf(false) }
    var isPlaying by remember(item.uriKey) { mutableStateOf(true) }
    var playOverlayVisible by remember(item.uriKey) { mutableStateOf(false) }
    var currentPositionMs by remember(item.uriKey) { mutableLongStateOf(0L) }
    var videoWidth by remember(item.uriKey) { mutableIntStateOf(item.width.coerceAtLeast(16)) }
    var videoHeight by remember(item.uriKey) { mutableIntStateOf(item.height.coerceAtLeast(9)) }
    var isDraggingTrim by remember(item.uriKey) { mutableStateOf(false) }

    val currentEditState by rememberUpdatedState(editState)
    val composeColorMatrix = remember(
        editState.filter,
        editState.brightness,
        editState.contrast,
        editState.saturation,
    ) {
        VideoEditProcessor.buildComposeColorMatrix(editState)
    }

    // Load accurate duration + filmstrip thumbnails
    LaunchedEffect(item.uriKey) {
        val realDuration = if (initialDuration > 0L) {
            initialDuration
        } else {
            VideoEditProcessor.readDurationMs(context, item.uri)
        }
        if (realDuration > 0L) {
            editState = editState.copy(
                durationMs = realDuration,
                trimEndMs = if (editState.trimEndMs <= 0L) realDuration else editState.trimEndMs.coerceAtMost(realDuration),
            )
        }
        timelineFrames = VideoEditProcessor.extractTimelineFrames(
            context = context,
            uri = item.uri,
            frameCount = 9,
            targetHeightPx = 110,
        )
    }

    // Extract frames whenever Boomerang preview is turned on or trim range changes while active
    LaunchedEffect(item.uriKey, editState.isBoomerang, editState.trimStartMs, editState.safeTrimEndMs) {
        if (!editState.isBoomerang) {
            boomerangFrames = emptyList()
            isLoadingBoomerang = false
            return@LaunchedEffect
        }
        isLoadingBoomerang = true
        val frames = VideoEditProcessor.extractRangeFrames(
            context = context,
            uri = item.uri,
            startMs = editState.trimStartMs,
            endMs = editState.safeTrimEndMs,
            frameCount = 12,
            maxDimPx = 640,
        )
        boomerangFrames = frames
        boomerangFrameIdx = 0
        boomerangForward = true
        isLoadingBoomerang = false
    }

    // Drive smooth forward + reverse loop playback for Boomerang preview
    LaunchedEffect(editState.isBoomerang, isPlaying, boomerangFrames, editState.speed) {
        if (!editState.isBoomerang || !isPlaying || boomerangFrames.size < 2) return@LaunchedEffect
        val baseDelayMs = (68f / editState.speed.coerceIn(0.5f, 2f)).toLong().coerceIn(28L, 160L)
        while (editState.isBoomerang && isPlaying && boomerangFrames.size >= 2) {
            delay(baseDelayMs)
            val last = boomerangFrames.lastIndex
            if (boomerangForward) {
                if (boomerangFrameIdx >= last) {
                    boomerangForward = false
                    boomerangFrameIdx = (last - 1).coerceAtLeast(0)
                } else {
                    boomerangFrameIdx++
                }
            } else {
                if (boomerangFrameIdx <= 0) {
                    boomerangForward = true
                    boomerangFrameIdx = 1.coerceAtMost(last)
                } else {
                    boomerangFrameIdx--
                }
            }
        }
    }

    // Sync MediaPlayer volume live
    LaunchedEffect(mediaPlayerRef, isPrepared, editState.effectiveVolume, editState.isBoomerang) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        val vol = if (editState.isBoomerang) 0f else editState.effectiveVolume
        runCatching { mp.setVolume(vol, vol) }
    }

    // Sync MediaPlayer speed live
    LaunchedEffect(mediaPlayerRef, isPrepared, editState.speed, isPlaying) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching {
            val params = PlaybackParams().setSpeed(editState.speed.coerceIn(0.5f, 2f))
            if (mp.isPlaying) {
                mp.playbackParams = params
            } else if (!isPlaying) {
                mp.playbackParams = params
                mp.pause()
            }
        }
    }

    // Apply real-time RenderEffect ColorMatrix on TextureView (API 31+)
    LaunchedEffect(
        textureViewRef,
        editState.filter,
        editState.brightness,
        editState.contrast,
        editState.saturation,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val tv = textureViewRef ?: return@LaunchedEffect
            if (editState.hasColorChanges) {
                val cm = VideoEditProcessor.buildAndroidColorMatrix(editState)
                tv.setRenderEffect(RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm)))
            } else {
                tv.setRenderEffect(null)
            }
        }
    }

    // Poll playhead position & enforce trim loop
    LaunchedEffect(mediaPlayerRef, isPrepared, isPlaying, isDraggingTrim, editState.isBoomerang) {
        while (isPrepared && isPlaying && !isDraggingTrim && !editState.isBoomerang) {
            val mp = mediaPlayerRef ?: break
            val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
            currentPositionMs = pos
            val start = currentEditState.trimStartMs
            val end = currentEditState.safeTrimEndMs
            if (end > start && (pos >= end || pos < start - 150L)) {
                runCatching { mp.seekTo(start.toInt()) }
                currentPositionMs = start
            }
            delay(80L)
        }
    }

    // Pause underlying MediaPlayer while Boomerang bitmap loop is visible
    LaunchedEffect(editState.isBoomerang, isPlaying, isPrepared) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        runCatching {
            if (editState.isBoomerang || !isPlaying) {
                if (mp.isPlaying) mp.pause()
            } else {
                if (!mp.isPlaying) mp.start()
            }
        }
    }

    // Auto-hide play/pause overlay briefly after resuming
    LaunchedEffect(playOverlayVisible, isPlaying) {
        if (playOverlayVisible && isPlaying) {
            delay(1500L)
            playOverlayVisible = false
        }
    }

    // Safely release MediaPlayer when leaving Video Edit
    DisposableEffect(item.uriKey) {
        onDispose {
            runCatching { mediaPlayerRef?.stop() }
            runCatching { mediaPlayerRef?.release() }
            mediaPlayerRef = null
            textureViewRef = null
            timelineFrames = emptyList()
            boomerangFrames = emptyList()
        }
    }

    val seekPreviewTo: (Long) -> Unit = { targetMs ->
        val clamped = targetMs.coerceIn(0L, editState.durationMs.coerceAtLeast(targetMs))
        currentPositionMs = clamped
        val mp = mediaPlayerRef
        if (mp != null && isPrepared) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    mp.seekTo(clamped, MediaPlayer.SEEK_CLOSEST)
                } else {
                    mp.seekTo(clamped.toInt())
                }
            }
        }
    }

    val togglePlayPause: () -> Unit = {
        val next = !isPlaying
        isPlaying = next
        playOverlayVisible = true
        val mp = mediaPlayerRef
        if (mp != null && isPrepared && !editState.isBoomerang) {
            runCatching {
                if (next) {
                    if (mp.currentPosition >= editState.safeTrimEndMs - 100L) {
                        mp.seekTo(editState.trimStartMs.toInt())
                    }
                    mp.start()
                } else {
                    mp.pause()
                }
            }
        }
    }

    BackHandler {
        if (!isSaving) onClose()
    }

    val thumbBitmap = timelineFrames.getOrNull(timelineFrames.size / 2) ?: timelineFrames.firstOrNull()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D13),
                        Color(0xFF07090D),
                        Color(0xFF0C1018),
                    ),
                ),
            ),
    ) {
        // Subtle ambient obsidian radial glow behind the glass preview
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF28344A).copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = size.minDimension * 0.72f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.34f),
                radius = size.minDimension * 0.72f,
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Floating 3D Liquid Glass Bar (strictly below status bar & cutout)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                // Close button (Left)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .videoLiquidGlass(shape = CircleShape, elevation = 14.dp)
                        .videoGlowPress(
                            shape = CircleShape,
                            pressedScale = 0.88f,
                            enabled = !isSaving,
                            onClick = onClose,
                        )
                        .testTag("video_editor_close_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Title (Centered)
                Text(
                    text = stringResource(R.string.video_editor_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center),
                )

                // Glossy Glass Save Pill (Right)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .defaultMinSize(minHeight = 48.dp)
                        .videoLiquidGlass(
                            shape = RoundedCornerShape(24.dp),
                            elevation = 14.dp,
                            emphasized = true,
                        )
                        .videoGlowPress(
                            shape = RoundedCornerShape(24.dp),
                            pressedScale = 0.93f,
                            enabled = !isSaving,
                            onClick = { onSave(editState) },
                        )
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("video_editor_save_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            // 2. Center Rounded 3D Liquid Glass Beveled Video Preview Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val frameShape = RoundedCornerShape(26.dp)
                val aspect = (videoWidth.toFloat() / videoHeight.toFloat()).coerceIn(0.56f, 2.0f)

                Box(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = frameShape,
                            ambientColor = Color.Black.copy(alpha = 0.72f),
                            spotColor = Color.Black.copy(alpha = 0.72f),
                            clip = false,
                        )
                        .clip(frameShape)
                        .background(Color(0xFF050608))
                        .pointerInput(item.uriKey, editState.isBoomerang) {
                            detectTapGestures(onTap = { togglePlayPause() })
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Underlying TextureView for crisp real-time playback with speed/volume/trim/RenderEffect
                    Box(
                        modifier = Modifier
                            .aspectRatio(aspect, matchHeightConstraintsFirst = aspect < 1f)
                            .clip(frameShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    textureViewRef = this
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surfaceTexture: SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            runCatching {
                                                val surface = Surface(surfaceTexture)
                                                val mp = MediaPlayer().apply {
                                                    setDataSource(ctx, item.uri)
                                                    setSurface(surface)
                                                    isLooping = true
                                                    setOnVideoSizeChangedListener { _, w, h ->
                                                        if (w > 0 && h > 0) {
                                                            videoWidth = w
                                                            videoHeight = h
                                                        }
                                                    }
                                                    setOnPreparedListener { player ->
                                                        mediaPlayerRef = player
                                                        isPrepared = true
                                                        val dur = player.duration.toLong().coerceAtLeast(0L)
                                                        if (dur > 0L && editState.durationMs <= 0L) {
                                                            editState = editState.copy(durationMs = dur, trimEndMs = dur)
                                                        }
                                                        val vol = if (currentEditState.isBoomerang) 0f else currentEditState.effectiveVolume
                                                        player.setVolume(vol, vol)
                                                        runCatching {
                                                            player.playbackParams = PlaybackParams()
                                                                .setSpeed(currentEditState.speed.coerceIn(0.5f, 2f))
                                                        }
                                                        if (currentEditState.trimStartMs > 0L) {
                                                            player.seekTo(currentEditState.trimStartMs.toInt())
                                                        }
                                                        if (isPlaying && !currentEditState.isBoomerang) {
                                                            player.start()
                                                        }
                                                    }
                                                    prepareAsync()
                                                }
                                                mediaPlayerRef = mp
                                            }
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surface: SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) = Unit

                                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                            runCatching { mediaPlayerRef?.stop() }
                                            runCatching { mediaPlayerRef?.release() }
                                            mediaPlayerRef = null
                                            isPrepared = false
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Subtle software tint fallback for API < 31 so filter presets are always visible
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !editState.isBoomerang && editState.hasColorChanges) {
                            val tintOverlay = when (editState.filter) {
                                VideoFilterPreset.ORIGINAL -> Color.Transparent
                                VideoFilterPreset.VIVID -> Color(0x22FFFFFF)
                                VideoFilterPreset.MONO -> Color(0x661C1C1C)
                                VideoFilterPreset.VINTAGE -> Color(0x38D6B27A)
                                VideoFilterPreset.CINEMATIC -> Color(0x331B5B78)
                            }
                            if (tintOverlay != Color.Transparent) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(tintOverlay),
                                )
                            }
                        }

                        // True Boomerang forward + reverse loop preview overlay (supports full ColorMatrix on all APIs)
                        if (editState.isBoomerang && boomerangFrames.isNotEmpty()) {
                            val frame = boomerangFrames.getOrElse(boomerangFrameIdx) { boomerangFrames.first() }
                            if (!frame.isRecycled) {
                                Image(
                                    bitmap = frame.asImageBitmap(),
                                    contentDescription = stringResource(R.string.video_editor_boomerang),
                                    contentScale = ContentScale.Crop,
                                    colorFilter = ColorFilter.colorMatrix(composeColorMatrix),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("video_editor_boomerang_preview"),
                                )
                            }
                        }

                        // Loading indicator while extracting Boomerang frames
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isLoadingBoomerang,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .videoLiquidGlass(shape = RoundedCornerShape(50), elevation = 12.dp)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.video_editor_boomerang_loading),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }

                        // Active mode mini frosted badges (top-left of video frame)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (editState.isBoomerang) {
                                PreviewBadgePill(label = "BOOMERANG")
                            }
                            if (abs(editState.speed - 1f) > 0.02f) {
                                PreviewBadgePill(label = VideoEditProcessor.formatSpeedLabel(editState.speed))
                            }
                            if (editState.isMuted) {
                                PreviewBadgePill(label = "MUTED")
                            }
                            if (editState.filter != VideoFilterPreset.ORIGINAL) {
                                PreviewBadgePill(label = editState.filter.label.uppercase())
                            }
                        }

                        // Sleek frosted Play/Pause toggle overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !isPlaying || playOverlayVisible,
                            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.86f, animationSpec = OriginSpringFloat),
                            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.90f, animationSpec = tween(180)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .videoLiquidGlass(shape = CircleShape, elevation = 18.dp, emphasized = true)
                                    .videoGlowPress(
                                        shape = CircleShape,
                                        pressedScale = 0.88f,
                                        onClick = togglePlayPause,
                                    )
                                    .testTag("video_editor_play_pause_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }

                        // Subtle live timestamp pill (bottom-right of preview frame)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .videoLiquidGlass(shape = RoundedCornerShape(50), elevation = 8.dp)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${FormatUtils.formatDuration(currentPositionMs)} / ${FormatUtils.formatDuration(editState.durationMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                            )
                        }

                        // 3D Liquid Glass beveled specular rim glow overlay around preview
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.25.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.80f),
                                            Color(0xFFD5E1F5).copy(alpha = 0.28f),
                                            Color.White.copy(alpha = 0.14f),
                                            Color(0xFFEAF1FC).copy(alpha = 0.46f),
                                        ),
                                        start = Offset.Zero,
                                        end = Offset.Infinite,
                                    ),
                                    shape = frameShape,
                                ),
                        )
                    }
                }
            }

            // 3. Quick Action Pills (horizontally scrollable & centered above bottom dock)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val minRowWidth = (maxWidth - 32.dp).coerceAtLeast(0.dp)
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .widthIn(min = minRowWidth),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuickActionGlassPill(
                        label = stringResource(
                            if (editState.isMuted) R.string.video_editor_unmute else R.string.video_editor_mute,
                        ),
                        icon = if (editState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        active = editState.isMuted,
                        onClick = { editState = editState.copy(isMuted = !editState.isMuted) },
                        modifier = Modifier.testTag("video_editor_mute_chip"),
                    )

                    QuickActionGlassPill(
                        label = stringResource(R.string.video_editor_boomerang),
                        icon = Icons.Rounded.Loop,
                        active = editState.isBoomerang,
                        onClick = { editState = editState.copy(isBoomerang = !editState.isBoomerang) },
                        modifier = Modifier.testTag("video_editor_boomerang_chip"),
                    )

                    QuickActionGlassPill(
                        label = stringResource(R.string.video_editor_export_gif),
                        icon = Icons.Rounded.GifBox,
                        active = false,
                        enabled = !isSaving,
                        onClick = { onExportGif(editState) },
                        modifier = Modifier.testTag("video_editor_export_gif_chip"),
                    )

                    if (editState.hasAnyChanges) {
                        QuickActionGlassPill(
                            label = stringResource(R.string.action_reset),
                            icon = Icons.Rounded.Refresh,
                            active = false,
                            onClick = {
                                editState = VideoEditState(
                                    trimStartMs = 0L,
                                    trimEndMs = editState.durationMs,
                                    durationMs = editState.durationMs,
                                )
                                seekPreviewTo(0L)
                            },
                            modifier = Modifier.testTag("video_editor_reset_chip"),
                        )
                    }
                }
            }

            // 4. Bottom 3D Liquid Glass Tool Dock (matches Quick Edit exact language)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1D2430).copy(alpha = 0.88f),
                                Color(0xFF0E1219).copy(alpha = 0.94f),
                            ),
                        ),
                    )
                    .drawBehind {
                        // Delicate inner glass sheen along top edge
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.16f),
                                0.16f to Color.White.copy(alpha = 0.04f),
                                0.45f to Color.Transparent,
                            ),
                        )
                    }
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.56f),
                                Color(0xFFD8E3F4).copy(alpha = 0.20f),
                                Color.White.copy(alpha = 0.08f),
                            ),
                        ),
                        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                    )
                    .navigationBarsPadding()
                    .padding(top = 14.dp, bottom = 12.dp),
            ) {
                when (activeTab) {
                    VideoEditorTab.TRIM -> {
                        VideoTrimPanel(
                            frames = timelineFrames,
                            editState = editState,
                            currentPositionMs = currentPositionMs,
                            onTrimChange = { startMs, endMs ->
                                editState = editState.copy(trimStartMs = startMs, trimEndMs = endMs)
                            },
                            onDragStateChange = { dragging -> isDraggingTrim = dragging },
                            onSeekPreview = seekPreviewTo,
                        )
                    }

                    VideoEditorTab.SPEED -> {
                        VideoSpeedPanel(
                            selectedSpeed = editState.speed,
                            onSelectSpeed = { speed -> editState = editState.copy(speed = speed) },
                        )
                    }

                    VideoEditorTab.FILTERS -> {
                        VideoFiltersPanel(
                            thumbBitmap = thumbBitmap,
                            selectedFilter = editState.filter,
                            onSelectFilter = { filter -> editState = editState.copy(filter = filter) },
                        )
                    }

                    VideoEditorTab.ADJUST -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            VideoGlassSliderRow(
                                label = "Brightness",
                                value = editState.brightness,
                                valueText = "${editState.brightness.roundToInt()}",
                                valueRange = -80f..80f,
                                onValueChange = { editState = editState.copy(brightness = it) },
                            )
                            VideoGlassSliderRow(
                                label = "Contrast",
                                value = editState.contrast,
                                valueText = String.format("%.2f×", editState.contrast),
                                valueRange = 0.5f..1.8f,
                                onValueChange = { editState = editState.copy(contrast = it) },
                            )
                            VideoGlassSliderRow(
                                label = "Saturation",
                                value = editState.saturation,
                                valueText = "${(editState.saturation * 100).roundToInt()}%",
                                valueRange = 0f..2f,
                                onValueChange = { editState = editState.copy(saturation = it) },
                            )
                        }
                    }

                    VideoEditorTab.AUDIO -> {
                        VideoAudioPanel(
                            volume = editState.volume,
                            isMuted = editState.isMuted,
                            speedChanged = abs(editState.speed - 1f) > 0.02f,
                            onVolumeChange = { vol ->
                                editState = editState.copy(volume = vol, isMuted = vol <= 0.01f)
                            },
                            onToggleMute = { editState = editState.copy(isMuted = !editState.isMuted) },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Bottom Tool Dock Tab Strip (LazyRow with generous end padding so nothing ever clips)
                val tabListState = rememberLazyListState()
                val tabs = remember {
                    listOf(
                        VideoEditorTab.TRIM,
                        VideoEditorTab.SPEED,
                        VideoEditorTab.FILTERS,
                        VideoEditorTab.ADJUST,
                        VideoEditorTab.AUDIO,
                    )
                }
                LaunchedEffect(activeTab) {
                    val idx = tabs.indexOf(activeTab)
                    if (idx >= 0) tabListState.animateScrollToItem(idx)
                }

                LazyRow(
                    state = tabListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(26.dp)),
                    contentPadding = PaddingValues(start = 6.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "vtab_trim") {
                        VideoModePill(
                            label = stringResource(R.string.video_editor_tab_trim),
                            icon = Icons.Rounded.ContentCut,
                            selected = activeTab == VideoEditorTab.TRIM,
                            onClick = { activeTab = VideoEditorTab.TRIM },
                            modifier = Modifier.testTag("video_tab_trim"),
                        )
                    }
                    item(key = "vtab_speed") {
                        VideoModePill(
                            label = stringResource(R.string.video_editor_tab_speed),
                            icon = Icons.Rounded.Speed,
                            selected = activeTab == VideoEditorTab.SPEED,
                            onClick = { activeTab = VideoEditorTab.SPEED },
                            modifier = Modifier.testTag("video_tab_speed"),
                        )
                    }
                    item(key = "vtab_filters") {
                        VideoModePill(
                            label = stringResource(R.string.video_editor_tab_filters),
                            icon = Icons.Rounded.FilterVintage,
                            selected = activeTab == VideoEditorTab.FILTERS,
                            onClick = { activeTab = VideoEditorTab.FILTERS },
                            modifier = Modifier.testTag("video_tab_filters"),
                        )
                    }
                    item(key = "vtab_adjust") {
                        VideoModePill(
                            label = stringResource(R.string.video_editor_tab_adjust),
                            icon = Icons.Rounded.Tune,
                            selected = activeTab == VideoEditorTab.ADJUST,
                            onClick = { activeTab = VideoEditorTab.ADJUST },
                            modifier = Modifier.testTag("video_tab_adjust"),
                        )
                    }
                    item(key = "vtab_audio") {
                        VideoModePill(
                            label = stringResource(R.string.video_editor_tab_audio),
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            selected = activeTab == VideoEditorTab.AUDIO,
                            onClick = { activeTab = VideoEditorTab.AUDIO },
                            modifier = Modifier.testTag("video_tab_audio"),
                        )
                    }
                }
            }
        }

        // Saving / GIF export overlay
        if (isSaving) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .videoLiquidGlass(shape = RoundedCornerShape(28.dp), elevation = 24.dp, emphasized = true)
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                    Text(
                        text = savingLabel ?: stringResource(R.string.video_editor_saving),
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoTrimPanel(
    frames: List<Bitmap>,
    editState: VideoEditState,
    currentPositionMs: Long,
    onTrimChange: (Long, Long) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onSeekPreview: (Long) -> Unit,
) {
    val duration = editState.durationMs.coerceAtLeast(1000L)
    val startFrac = (editState.trimStartMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val endFrac = (editState.safeTrimEndMs.toFloat() / duration.toFloat()).coerceIn(startFrac, 1f)
    val playFrac = (currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val minGapFrac = (500f / duration.toFloat()).coerceIn(0.04f, 0.4f)

    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val currentStartFrac by rememberUpdatedState(startFrac)
    val currentEndFrac by rememberUpdatedState(endFrac)
    val density = LocalDensity.current
    val handleVisualWidth = 14.dp
    val handleTouchWidth = 48.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Start / Selected / End readouts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = FormatUtils.formatDuration(editState.trimStartMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White.copy(alpha = 0.88f),
            )
            Box(
                modifier = Modifier
                    .videoLiquidGlass(shape = RoundedCornerShape(50), elevation = 6.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = FormatUtils.formatDuration(editState.trimmedDurationMs),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
            }
            Text(
                text = FormatUtils.formatDuration(editState.safeTrimEndMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White.copy(alpha = 0.88f),
            )
        }

        // Sleek dual-handle frosted glass filmstrip timeline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) },
            contentAlignment = Alignment.CenterStart,
        ) {
            // Filmstrip track
            val trackShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(trackShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), trackShape),
            ) {
                if (frames.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.16f),
                                        Color.White.copy(alpha = 0.08f),
                                    ),
                                ),
                            ),
                    )
                } else {
                    frames.forEach { frame ->
                        if (!frame.isRecycled) {
                            Image(
                                bitmap = frame.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            // Left dimmed mask
            if (startFrac > 0.005f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(startFrac)
                        .height(50.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                        .background(Color.Black.copy(alpha = 0.62f)),
                )
            }

            // Right dimmed mask
            if (endFrac < 0.995f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth((1f - endFrac).coerceIn(0f, 1f))
                        .height(50.dp)
                        .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                        .background(Color.Black.copy(alpha = 0.62f)),
                )
            }

            // Active luminous silver/white range bracket
            val startPx = (startFrac * trackWidthPx).roundToInt()
            val endPx = (endFrac * trackWidthPx).roundToInt()
            val activeWidthDp = with(density) { (endPx - startPx).coerceAtLeast(18).toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(startPx, 0) }
                    .width(activeWidthDp)
                    .height(54.dp)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color(0xFFD5E1F5).copy(alpha = 0.78f),
                                Color.White.copy(alpha = 0.92f),
                            ),
                        ),
                        shape = RoundedCornerShape(14.dp),
                    ),
            )

            // Playhead glowing line
            val playPx = (playFrac * trackWidthPx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset((playPx - 1).coerceIn(0, trackWidthPx.toInt()), 0) }
                    .width(2.5.dp)
                    .height(58.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .shadow(6.dp, CircleShape, ambientColor = Color.White, spotColor = Color.White),
            )

            // Start draggable handle (48dp touch target, sleek 14dp frosted visual pill)
            val touchHalfPx = with(density) { (handleTouchWidth / 2).toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (startPx - touchHalfPx).roundToInt(),
                            0,
                        )
                    }
                    .size(width = handleTouchWidth, height = 62.dp)
                    .pointerInput(duration) {
                        detectHorizontalDragGestures(
                            onDragStart = { onDragStateChange(true) },
                            onDragEnd = { onDragStateChange(false) },
                            onDragCancel = { onDragStateChange(false) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaFrac = dragAmount / trackWidthPx
                                val nextStart = (currentStartFrac + deltaFrac)
                                    .coerceIn(0f, (currentEndFrac - minGapFrac).coerceAtLeast(0f))
                                val nextMs = (nextStart * duration).toLong()
                                onTrimChange(nextMs, editState.safeTrimEndMs)
                                onSeekPreview(nextMs)
                            },
                        )
                    }
                    .testTag("video_trim_start_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = handleVisualWidth, height = 54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White, Color(0xFFD5DFEE)),
                            ),
                        )
                        .border(1.dp, Color.White, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.dp, height = 18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A202C).copy(alpha = 0.72f)),
                    )
                }
            }

            // End draggable handle (48dp touch target, sleek 14dp frosted visual pill)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (endPx - touchHalfPx).roundToInt(),
                            0,
                        )
                    }
                    .size(width = handleTouchWidth, height = 62.dp)
                    .pointerInput(duration) {
                        detectHorizontalDragGestures(
                            onDragStart = { onDragStateChange(true) },
                            onDragEnd = { onDragStateChange(false) },
                            onDragCancel = { onDragStateChange(false) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaFrac = dragAmount / trackWidthPx
                                val nextEnd = (currentEndFrac + deltaFrac)
                                    .coerceIn((currentStartFrac + minGapFrac).coerceAtMost(1f), 1f)
                                val nextMs = (nextEnd * duration).toLong()
                                onTrimChange(editState.trimStartMs, nextMs)
                                onSeekPreview(nextMs)
                            },
                        )
                    }
                    .testTag("video_trim_end_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = handleVisualWidth, height = 54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White, Color(0xFFD5DFEE)),
                            ),
                        )
                        .border(1.dp, Color.White, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.dp, height = 18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A202C).copy(alpha = 0.72f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoSpeedPanel(
    selectedSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VideoSpeedOptions.forEach { speed ->
                val isSelected = abs(selectedSpeed - speed) < 0.05f
                val label = VideoEditProcessor.formatSpeedLabel(speed)
                val shape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp)
                        .videoLiquidGlass(
                            shape = shape,
                            elevation = if (isSelected) 12.dp else 4.dp,
                            emphasized = isSelected,
                        )
                        .videoGlowPress(
                            shape = shape,
                            pressedScale = 0.92f,
                            onClick = { onSelectSpeed(speed) },
                        )
                        .testTag("video_speed_${label.replace('.', '_')}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                }
            }
        }

        if (abs(selectedSpeed - 1f) > 0.02f) {
            Text(
                text = stringResource(R.string.video_editor_speed_audio_note),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun VideoFiltersPanel(
    thumbBitmap: Bitmap?,
    selectedFilter: VideoFilterPreset,
    onSelectFilter: (VideoFilterPreset) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VideoFilterPreset.entries.forEach { preset ->
            val isSelected = selectedFilter == preset
            val matrix = remember(preset) {
                VideoEditProcessor.buildComposeColorMatrix(VideoEditState(filter = preset))
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .videoGlowPress(
                        shape = RoundedCornerShape(16.dp),
                        pressedScale = 0.92f,
                        onClick = { onSelectFilter(preset) },
                    )
                    .padding(4.dp)
                    .testTag("video_filter_${preset.name.lowercase()}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2B3648), Color(0xFF141922)),
                            ),
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            brush = Brush.linearGradient(
                                if (isSelected) {
                                    listOf(Color.White, Color(0xFFD5E1F5))
                                } else {
                                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.14f))
                                },
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbBitmap != null && !thumbBitmap.isRecycled) {
                        Image(
                            bitmap = thumbBitmap.asImageBitmap(),
                            contentDescription = preset.label,
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorFilter.colorMatrix(matrix),
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.FilterVintage,
                            contentDescription = preset.label,
                            tint = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.74f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun VideoAudioPanel(
    volume: Float,
    isMuted: Boolean,
    speedChanged: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
) {
    val shownVol = if (isMuted) 0f else volume
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        VideoGlassSliderRow(
            label = stringResource(R.string.video_editor_volume_label),
            value = shownVol,
            valueText = "${(shownVol * 100).roundToInt()}%",
            valueRange = 0f..1f,
            onValueChange = onVolumeChange,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = when {
                    speedChanged -> stringResource(R.string.video_editor_speed_audio_note)
                    isMuted -> stringResource(R.string.video_editor_audio_muted_note)
                    else -> "Original audio track active"
                },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            QuickActionGlassPill(
                label = stringResource(if (isMuted) R.string.video_editor_unmute else R.string.video_editor_mute),
                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                active = isMuted,
                onClick = onToggleMute,
                modifier = Modifier.testTag("video_audio_mute_toggle"),
            )
        }
    }
}

@Composable
private fun VideoGlassSliderRow(
    label: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.92f))
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.80f),
            )
        }
        MonoGlassSlider(
            value = value,
            valueRange = valueRange,
            onValueChange = onValueChange,
        )
    }
}

@Composable
private fun QuickActionGlassPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .videoLiquidGlass(shape = shape, elevation = if (active) 12.dp else 6.dp, emphasized = active)
            .videoGlowPress(
                shape = shape,
                pressedScale = 0.93f,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.45f),
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = Color.White.copy(alpha = if (enabled) 1f else 0.45f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun VideoModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(
                if (selected) {
                    Modifier.videoLiquidGlass(shape = shape, elevation = 8.dp, emphasized = true)
                } else {
                    Modifier.clip(shape)
                },
            )
            .videoGlowPress(
                shape = shape,
                pressedScale = 0.92f,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PreviewBadgePill(label: String) {
    Box(
        modifier = Modifier
            .videoLiquidGlass(shape = RoundedCornerShape(50), elevation = 6.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            ),
            color = Color.White,
            maxLines = 1,
        )
    }
}

/**
 * Glossy iOS 3D Liquid Glass capsule matching the Quick Edit design language:
 * ambient drop shadow, translucent dark glass gradient, top inner sheen highlight,
 * diagonal specular reflection, and crisp 1dp luminous silver/white rim border.
 */
private fun Modifier.videoLiquidGlass(
    shape: Shape,
    elevation: Dp = 14.dp,
    emphasized: Boolean = false,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Color.Black.copy(alpha = 0.64f),
        spotColor = Color.Black.copy(alpha = 0.64f),
        clip = false,
    )
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = if (emphasized) {
                listOf(
                    Color(0xFF425068).copy(alpha = 0.56f),
                    Color(0xFF1F2836).copy(alpha = 0.42f),
                    Color(0xFF2B3547).copy(alpha = 0.50f),
                )
            } else {
                listOf(
                    Color(0xFF283244).copy(alpha = 0.46f),
                    Color(0xFF111620).copy(alpha = 0.34f),
                    Color(0xFF1B2332).copy(alpha = 0.42f),
                )
            },
        ),
        shape = shape,
    )
    .drawBehind {
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = if (emphasized) 0.32f else 0.24f),
                0.20f to Color.White.copy(alpha = 0.08f),
                0.50f to Color.Transparent,
                0.80f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.22f),
            ),
        )
        drawRect(
            brush = Brush.linearGradient(
                0.0f to Color.White.copy(alpha = if (emphasized) 0.24f else 0.16f),
                0.32f to Color.White.copy(alpha = 0.04f),
                0.58f to Color.Transparent,
                1.0f to Color(0xFFDCE6F7).copy(alpha = 0.12f),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
    }
    .border(
        width = if (emphasized) 1.15.dp else 1.dp,
        brush = Brush.linearGradient(
            colors = if (emphasized) {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0xFFE0E9F8).copy(alpha = 0.46f),
                    Color.White.copy(alpha = 0.28f),
                    Color(0xFFF0F5FD).copy(alpha = 0.62f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.80f),
                    Color(0xFFD8E3F4).copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.20f),
                    Color(0xFFEAF1FC).copy(alpha = 0.46f),
                )
            },
            start = Offset.Zero,
            end = Offset.Infinite,
        ),
        shape = shape,
    )

@Composable
private fun Modifier.videoGlowPress(
    shape: Shape,
    pressedScale: Float = 0.92f,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = VideoGlassSpring,
        label = "video_glass_press_scale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .glowOnTouchOverlay(shape = shape, enabled = enabled, showRimBoost = true)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}
