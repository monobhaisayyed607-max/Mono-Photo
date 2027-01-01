package com.monobhai.monophoto.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.CropAspect
import com.monobhai.monophoto.data.CropBounds
import com.monobhai.monophoto.data.DetectedFaceRegion
import com.monobhai.monophoto.data.FaceBlurConfig
import com.monobhai.monophoto.data.FaceBlurProcessor
import com.monobhai.monophoto.data.FaceBlurStyle
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.PhotoEditRenderer
import com.monobhai.monophoto.data.PhotoEditState
import com.monobhai.monophoto.data.PhotoFilter
import com.monobhai.monophoto.data.SaveChoice
import com.monobhai.monophoto.data.SmartGalleryTools
import com.monobhai.monophoto.ui.AiEnhanceUiState
import com.monobhai.monophoto.ui.AiWatercolorUiState
import com.monobhai.monophoto.ui.components.CollageControlsPanel
import com.monobhai.monophoto.ui.components.CollageGalleryPickerDialog
import com.monobhai.monophoto.ui.components.CollagePreviewCanvas
import com.monobhai.monophoto.ui.components.FaceDetectionOverlay
import com.monobhai.monophoto.ui.components.PrivacyBlurPanel
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.GlassSecondaryButton
import com.monobhai.monophoto.ui.theme.MonoAccentButton
import com.monobhai.monophoto.ui.theme.MonoGlassSlider
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.glowOnTouchOverlay
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class EditorTab {
    FILTERS,
    ADJUST,
    CROP,
    PRIVACY,
    COLLAGE,
}

@Composable
fun PhotoEditorScreen(
    item: MediaItem,
    isSaving: Boolean,
    onClose: () -> Unit,
    onSave: (PhotoEditState, SaveChoice, FaceBlurConfig?) -> Unit,
    modifier: Modifier = Modifier,
    aiEnhanceState: AiEnhanceUiState = AiEnhanceUiState.Idle,
    onAiEnhanceClick: (PhotoEditState) -> Unit = {},
    onClearAiEnhance: () -> Unit = {},
    aiWatercolorState: AiWatercolorUiState = AiWatercolorUiState.Idle,
    onAiWatercolorClick: () -> Unit = {},
    onClearAiWatercolor: () -> Unit = {},
    availablePhotos: List<MediaItem> = emptyList(),
    onSaveCollage: (List<Uri>, SmartGalleryTools.CollageStyleOptions) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()

    var editState by remember(item.uriKey) { mutableStateOf(PhotoEditState()) }
    var stateBeforeEnhance by remember(item.uriKey) { mutableStateOf<PhotoEditState?>(null) }
    var activeTab by remember { mutableStateOf(EditorTab.FILTERS) }
    var showSavePrompt by remember { mutableStateOf(false) }
    var lastAppliedRequestId by remember(item.uriKey) { mutableStateOf(-1L) }
    var isShowingBefore by remember(item.uriKey) { mutableStateOf(false) }

    // Collage Maker state (always starts with current edited photo in slot 0)
    var collageOptions by remember(item.uriKey) { mutableStateOf(SmartGalleryTools.CollageStyleOptions()) }
    var collageSlots by remember(item.uriKey) { mutableStateOf<List<Uri?>>(listOf(item.uri, null, null, null)) }
    var activePickerSlot by remember(item.uriKey) { mutableStateOf<Int?>(null) }
    var showGalleryPicker by remember(item.uriKey) { mutableStateOf(false) }

    val collageSystemPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val next = collageSlots.toMutableList()
            val targetSlot = activePickerSlot
            if (targetSlot != null && uris.size == 1 && targetSlot in next.indices) {
                next[targetSlot] = uris.first()
            } else {
                var uriIdx = 0
                for (i in next.indices) {
                    if (uriIdx >= uris.size) break
                    if (next[i] == null) {
                        next[i] = uris[uriIdx++]
                    }
                }
                // If all slots were already filled, replace sequentially from slot 0
                if (uriIdx == 0) {
                    uris.take(4).forEachIndexed { idx, uri -> next[idx] = uri }
                }
            }
            collageSlots = next
            activePickerSlot = null
        }
    }

    val collageFilledUris = remember(collageSlots, collageOptions.layout) {
        collageSlots.take(collageOptions.layout.slotCount).filterNotNull()
    }
    val collageMinToast = stringResource(R.string.collage_min_photos_toast)

    LaunchedEffect(aiEnhanceState) {
        if (aiEnhanceState is AiEnhanceUiState.Success && aiEnhanceState.requestId != lastAppliedRequestId) {
            lastAppliedRequestId = aiEnhanceState.requestId
            stateBeforeEnhance = editState
            editState = aiEnhanceState.editState
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val watercolorBitmap = (aiWatercolorState as? AiWatercolorUiState.Success)?.bitmap
    val isWatercolorLoading = aiWatercolorState is AiWatercolorUiState.Loading

    // Smart Privacy (on-device face detection & blur) state
    var faceSourceBitmap by remember(item.uriKey) { mutableStateOf<Bitmap?>(null) }
    var detectedFaces by remember(item.uriKey) { mutableStateOf<List<DetectedFaceRegion>>(emptyList()) }
    var hasScannedFaces by remember(item.uriKey) { mutableStateOf(false) }
    var isScanningFaces by remember(item.uriKey) { mutableStateOf(false) }
    var isSharingBlurred by remember(item.uriKey) { mutableStateOf(false) }
    var blurStyle by remember(item.uriKey) { mutableStateOf(FaceBlurStyle.SOFT_BLUR) }
    var blurStrength by remember(item.uriKey) { mutableFloatStateOf(0.76f) }
    var faceScanTrigger by remember(item.uriKey) { mutableStateOf(0) }

    val activeFaceBlurConfig = remember(detectedFaces, blurStyle, blurStrength) {
        if (detectedFaces.any { it.enabled }) {
            FaceBlurConfig(faces = detectedFaces, style = blurStyle, strength = blurStrength)
        } else {
            null
        }
    }

    val privacyShareErrorText = stringResource(R.string.privacy_share_error)

    // Clear cached face-detection source bitmap reference when leaving this photo
    // (avoid manual recycle while Compose RenderThread or background blur may still read it)
    DisposableEffect(item.uriKey) {
        onDispose {
            faceSourceBitmap = null
        }
    }

    // Automatically run on-device face detection when entering the Privacy tab or tapping Re-scan
    LaunchedEffect(activeTab, faceScanTrigger, item.uriKey) {
        if (activeTab != EditorTab.PRIVACY) return@LaunchedEffect
        if (hasScannedFaces && faceScanTrigger == 0) return@LaunchedEffect
        isScanningFaces = true
        try {
            val src = faceSourceBitmap?.takeIf { !it.isRecycled }
                ?: PhotoEditRenderer.decodeOrientedSampledBitmap(context, item.uri, maxDim = 1440)
            if (src != null && !src.isRecycled) {
                faceSourceBitmap = src
                val found = FaceBlurProcessor.detectFaces(src)
                detectedFaces = found
            }
        } finally {
            hasScannedFaces = true
            isScanningFaces = false
        }
    }

    // Live rendered blurred preview bitmap (supports both original photo & AI Watercolor)
    val blurredPreviewBitmap by produceState<Bitmap?>(
        initialValue = null,
        watercolorBitmap,
        faceSourceBitmap,
        activeFaceBlurConfig,
    ) {
        val cfg = activeFaceBlurConfig
        val base = watercolorBitmap?.takeIf { !it.isRecycled }
            ?: faceSourceBitmap?.takeIf { !it.isRecycled }
        if (cfg == null || base == null || !cfg.hasActiveBlur) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            FaceBlurProcessor.applyFaceBlur(base, cfg)
        }
    }

    val hasAnyChanges = editState.hasChanges || watercolorBitmap != null || activeFaceBlurConfig != null

    LaunchedEffect(hasAnyChanges) {
        if (!hasAnyChanges) {
            isShowingBefore = false
        }
    }

    val isEnhancing = aiEnhanceState is AiEnhanceUiState.Loading

    val colorMatrix = remember(
        editState.filter,
        editState.brightness,
        editState.contrast,
        editState.saturation,
        editState.warmth,
        editState.tint,
    ) {
        PhotoEditRenderer.buildComposeColorMatrix(editState)
    }

    val previewRequest = remember(item.uri, context) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(1600)
            .build()
    }

    val thumbRequest = remember(item.uri, context) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(180)
            .build()
    }

    BackHandler {
        if (!isSaving) {
            when {
                showGalleryPicker -> showGalleryPicker = false
                showSavePrompt -> showSavePrompt = false
                else -> onClose()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF08090C)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = Color.White,
                    onClick = onClose,
                    enabled = !isSaving,
                    modifier = Modifier.testTag("editor_close_button"),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (activeTab == EditorTab.COLLAGE) {
                        stringResource(R.string.editor_tab_collage)
                    } else {
                        stringResource(R.string.editor_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                if (activeTab != EditorTab.COLLAGE && hasAnyChanges) {
                    TextButton(
                        onClick = {
                            editState = PhotoEditState()
                            stateBeforeEnhance = null
                            detectedFaces = detectedFaces.map { it.copy(enabled = false) }
                            onClearAiEnhance()
                            onClearAiWatercolor()
                        },
                        enabled = !isSaving && !isEnhancing && !isWatercolorLoading,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_reset), color = Color.White.copy(alpha = 0.9f))
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.14f)),
                            ),
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.18f))),
                            RoundedCornerShape(24.dp),
                        )
                        .liquidGlassClickable(
                            enabled = !isSaving,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                if (activeTab == EditorTab.COLLAGE) {
                                    if (collageFilledUris.size < 2) {
                                        Toast.makeText(context, collageMinToast, Toast.LENGTH_SHORT).show()
                                    } else {
                                        onSaveCollage(collageFilledUris, collageOptions)
                                    }
                                } else {
                                    showSavePrompt = true
                                }
                            },
                        )
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("editor_save_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }

            // Live preview canvas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (activeTab == EditorTab.COLLAGE) {
                    CollagePreviewCanvas(
                        slots = collageSlots.take(collageOptions.layout.slotCount),
                        options = collageOptions,
                        onSlotClick = { slotIdx ->
                            activePickerSlot = slotIdx
                            showGalleryPicker = true
                        },
                        onRemoveSlot = { slotIdx ->
                            val next = collageSlots.toMutableList()
                            if (slotIdx in next.indices) {
                                next[slotIdx] = null
                                collageSlots = next
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val previewBitmapToShow = when {
                            isShowingBefore -> null
                            blurredPreviewBitmap != null -> blurredPreviewBitmap
                            watercolorBitmap != null -> watercolorBitmap
                            else -> null
                        }
                        if (previewBitmapToShow != null) {
                            Image(
                                bitmap = previewBitmapToShow.asImageBitmap(),
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Fit,
                                colorFilter = ColorFilter.colorMatrix(colorMatrix),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationZ = editState.rotationDegrees.toFloat()
                                        scaleX = if (!editState.flipHorizontal) 1f else -1f
                                    }
                                    .testTag(
                                        if (blurredPreviewBitmap != null) {
                                            "editor_privacy_preview"
                                        } else {
                                            "editor_watercolor_preview"
                                        },
                                    ),
                            )
                        } else {
                            AsyncImage(
                                model = previewRequest,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (isShowingBefore) null else ColorFilter.colorMatrix(colorMatrix),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationZ = if (isShowingBefore) 0f else editState.rotationDegrees.toFloat()
                                        scaleX = if (isShowingBefore || !editState.flipHorizontal) 1f else -1f
                                    },
                            )
                        }

                        // Interactive face ovals on Privacy tab (tap any face to toggle blur on/off)
                        if (!isShowingBefore && activeTab == EditorTab.PRIVACY && detectedFaces.isNotEmpty()) {
                            val dimsSource = blurredPreviewBitmap ?: watercolorBitmap ?: faceSourceBitmap
                            if (dimsSource != null && !dimsSource.isRecycled) {
                                FaceDetectionOverlay(
                                    faces = detectedFaces,
                                    imageWidth = dimsSource.width,
                                    imageHeight = dimsSource.height,
                                    onToggleFace = { faceId ->
                                        detectedFaces = detectedFaces.map { face ->
                                            if (face.id == faceId) face.copy(enabled = !face.enabled) else face
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            rotationZ = editState.rotationDegrees.toFloat()
                                            scaleX = if (!editState.flipHorizontal) 1f else -1f
                                        },
                                )
                            }
                        }

                        if (!isShowingBefore && (activeTab == EditorTab.CROP || !editState.cropBounds.isFull)) {
                            CropOverlayCanvas(
                                bounds = editState.cropBounds,
                                interactive = activeTab == EditorTab.CROP,
                                onBoundsChange = { updated ->
                                    editState = editState.copy(cropBounds = updated)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Subtle animated frosted glass wash overlay while Gemini paints watercolor
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isWatercolorLoading,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            WatercolorLoadingOverlay()
                        }

                        // Subtle frosted indicator pill while user holds Before comparison
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isShowingBefore,
                            enter = fadeIn() + scaleIn(initialScale = 0.88f, animationSpec = OriginSpringFloat),
                            exit = fadeOut() + scaleOut(targetScale = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.56f))
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.linearGradient(
                                            listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.20f)),
                                        ),
                                        shape = RoundedCornerShape(50),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("editor_before_indicator"),
                            ) {
                                Text(
                                    text = stringResource(R.string.editor_before_label),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // One-tap AI Enhance frosted liquid glass pill + Before comparison (hidden in Collage mode)
            if (activeTab != EditorTab.COLLAGE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                when (aiEnhanceState) {
                    is AiEnhanceUiState.Success -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.14f)),
                                    ),
                                    RoundedCornerShape(18.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = aiEnhanceState.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.weight(1f),
                            )
                            val prev = stateBeforeEnhance
                            if (prev != null) {
                                TextButton(
                                    onClick = {
                                        editState = prev
                                        stateBeforeEnhance = null
                                        onClearAiEnhance()
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text("Undo", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                    }
                    is AiEnhanceUiState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF4A2024).copy(alpha = 0.80f))
                                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = aiEnhanceState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onClearAiEnhance,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text("Dismiss", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                    else -> Unit
                }

                when (aiWatercolorState) {
                    is AiWatercolorUiState.Success -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFFBBD2F0).copy(alpha = 0.24f),
                                            Color(0xFFE8E2F4).copy(alpha = 0.16f),
                                            Color(0xFFD5E4F4).copy(alpha = 0.22f),
                                        ),
                                    ),
                                )
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(Color.White.copy(alpha = 0.68f), Color.White.copy(alpha = 0.18f)),
                                    ),
                                    RoundedCornerShape(18.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brush,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.editor_ai_watercolor_applied),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onClearAiWatercolor,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.editor_ai_watercolor_revert),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                    is AiWatercolorUiState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF4A2024).copy(alpha = 0.80f))
                                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = aiWatercolorState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onClearAiWatercolor,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text("Dismiss", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                    else -> Unit
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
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
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.verticalGradient(
                                        if (aiEnhanceState is AiEnhanceUiState.Success) {
                                            listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.16f))
                                        } else {
                                            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.10f))
                                        },
                                    ),
                                )
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.22f)),
                                    ),
                                    RoundedCornerShape(24.dp),
                                )
                                .liquidGlassClickable(
                                    enabled = !isSaving && !isEnhancing && !isWatercolorLoading,
                                    pressedScale = 0.94f,
                                    shape = RoundedCornerShape(24.dp),
                                    onClick = { onAiEnhanceClick(editState) },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("editor_ai_enhance_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (isEnhancing) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "Enhancing…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "AI Enhance",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = if (aiEnhanceState is AiEnhanceUiState.Success) "Re-enhance" else "AI Enhance",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        // AI Watercolor glass wash pill button
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        if (watercolorBitmap != null) {
                                            listOf(
                                                Color(0xFFCDE0F7).copy(alpha = 0.36f),
                                                Color(0xFFE5DAF4).copy(alpha = 0.24f),
                                            )
                                        } else {
                                            listOf(
                                                Color(0xFFBBD2F0).copy(alpha = 0.24f),
                                                Color(0xFFDCD3EB).copy(alpha = 0.14f),
                                            )
                                        },
                                    ),
                                )
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (watercolorBitmap != null) 0.90f else 0.72f),
                                            Color(0xFFCDE0F7).copy(alpha = 0.32f),
                                        ),
                                    ),
                                    RoundedCornerShape(24.dp),
                                )
                                .liquidGlassClickable(
                                    enabled = !isSaving && !isWatercolorLoading,
                                    pressedScale = 0.94f,
                                    shape = RoundedCornerShape(24.dp),
                                    onClick = onAiWatercolorClick,
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("editor_ai_watercolor_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (isWatercolorLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "Painting…",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Brush,
                                    contentDescription = stringResource(R.string.editor_ai_watercolor),
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = stringResource(
                                        if (watercolorBitmap != null) {
                                            R.string.editor_ai_watercolor_reapply
                                        } else {
                                            R.string.editor_ai_watercolor
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        // Press-and-hold "Before" comparison pill (visible whenever edits or AI watercolor are active)
                        AnimatedVisibility(
                            visible = hasAnyChanges,
                            enter = fadeIn() + scaleIn(initialScale = 0.85f, animationSpec = OriginSpringFloat),
                            exit = fadeOut() + scaleOut(targetScale = 0.88f),
                        ) {
                            val beforeScale by animateFloatAsState(
                                targetValue = if (isShowingBefore) 0.93f else 1f,
                                animationSpec = OriginSpringFloat,
                                label = "before_btn_scale",
                            )
                            val pillShape = RoundedCornerShape(24.dp)
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .graphicsLayer {
                                        scaleX = beforeScale
                                        scaleY = beforeScale
                                    }
                                    .clip(pillShape)
                                    .background(
                                        Brush.verticalGradient(
                                            if (isShowingBefore) {
                                                listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.22f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.10f))
                                            },
                                        ),
                                    )
                                    .border(
                                        width = if (isShowingBefore) 1.25.dp else 1.dp,
                                        brush = Brush.linearGradient(
                                            if (isShowingBefore) {
                                                listOf(Color.White.copy(alpha = 0.96f), Color.White.copy(alpha = 0.48f))
                                            } else {
                                                listOf(Color.White.copy(alpha = 0.64f), Color.White.copy(alpha = 0.18f))
                                            },
                                        ),
                                        shape = pillShape,
                                    )
                                    .glowOnTouchOverlay(shape = pillShape, showRimBoost = true)
                                    .pointerInput(hasAnyChanges) {
                                        detectTapGestures(
                                            onPress = {
                                                isShowingBefore = true
                                                try {
                                                    tryAwaitRelease()
                                                } finally {
                                                    isShowingBefore = false
                                                }
                                            },
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("editor_before_compare_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compare,
                                    contentDescription = stringResource(R.string.editor_before_cd),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.editor_before_label),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isShowingBefore) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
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

            // Bottom pure neutral frosted glass tool deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xD91A1D24), Color(0xEC0E1015)),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.10f)),
                        ),
                        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                    )
                    .navigationBarsPadding()
                    .padding(top = 14.dp, bottom = 12.dp),
            ) {
                when (activeTab) {
                    EditorTab.FILTERS -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Dedicated AI Watercolor glass wash tile at the front of the Filters strip
                            val wcSelected = watercolorBitmap != null
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .liquidGlassClickable(
                                        enabled = !isSaving && !isWatercolorLoading,
                                        pressedScale = 0.92f,
                                        shape = RoundedCornerShape(16.dp),
                                        onClick = onAiWatercolorClick,
                                    )
                                    .padding(4.dp)
                                    .testTag("editor_filter_ai_watercolor"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(0xFFCDE0F7).copy(alpha = 0.45f),
                                                    Color(0xFFE7DFF4).copy(alpha = 0.35f),
                                                    Color(0xFFBACFE8).copy(alpha = 0.45f),
                                                ),
                                            ),
                                        )
                                        .border(
                                            width = if (wcSelected) 2.dp else 1.25.dp,
                                            brush = Brush.linearGradient(
                                                listOf(
                                                    Color.White.copy(alpha = if (wcSelected) 1f else 0.72f),
                                                    Color(0xFFCDE0F7).copy(alpha = 0.48f),
                                                ),
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (watercolorBitmap != null) {
                                        Image(
                                            bitmap = watercolorBitmap.asImageBitmap(),
                                            contentDescription = stringResource(R.string.editor_ai_watercolor),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        AsyncImage(
                                            model = thumbRequest,
                                            contentDescription = stringResource(R.string.editor_ai_watercolor),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { alpha = 0.48f },
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        Color(0x66C7DCF8),
                                                        Color(0x44EAE0F5),
                                                        Color(0x66A9C6E8),
                                                    ),
                                                ),
                                            ),
                                    )
                                    if (isWatercolorLoading) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.42f))
                                                .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Brush,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = stringResource(R.string.editor_ai_watercolor_chip),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (wcSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (wcSelected) Color.White else Color(0xFFDCE9FA),
                                )
                            }

                            PhotoFilter.entries.forEach { filter ->
                                val selected = editState.filter == filter
                                val filterMatrix = remember(filter) {
                                    PhotoEditRenderer.buildComposeColorMatrix(PhotoEditState(filter = filter))
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .liquidGlassClickable(
                                            pressedScale = 0.92f,
                                            shape = RoundedCornerShape(16.dp),
                                            onClick = { editState = editState.copy(filter = filter) },
                                        )
                                        .padding(4.dp)
                                        .testTag("editor_filter_${filter.name.lowercase()}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.24f),
                                                shape = RoundedCornerShape(14.dp),
                                            ),
                                    ) {
                                        AsyncImage(
                                            model = thumbRequest,
                                            contentDescription = filter.label,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = ColorFilter.colorMatrix(filterMatrix),
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                                    )
                                }
                            }
                        }
                    }

                    EditorTab.ADJUST -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            EditorGlassSliderRow(
                                label = "Brightness",
                                value = editState.brightness,
                                valueText = "${editState.brightness.roundToInt()}",
                                valueRange = -80f..80f,
                                onValueChange = { editState = editState.copy(brightness = it) },
                            )
                            EditorGlassSliderRow(
                                label = "Contrast",
                                value = editState.contrast,
                                valueText = String.format("%.2f×", editState.contrast),
                                valueRange = 0.5f..1.8f,
                                onValueChange = { editState = editState.copy(contrast = it) },
                            )
                            EditorGlassSliderRow(
                                label = "Saturation",
                                value = editState.saturation,
                                valueText = "${(editState.saturation * 100).roundToInt()}%",
                                valueRange = 0f..2f,
                                onValueChange = { editState = editState.copy(saturation = it) },
                            )
                            EditorGlassSliderRow(
                                label = "Warmth",
                                value = editState.warmth,
                                valueText = "${editState.warmth.roundToInt()}",
                                valueRange = -50f..50f,
                                onValueChange = { editState = editState.copy(warmth = it) },
                            )
                            EditorGlassSliderRow(
                                label = "Tint",
                                value = editState.tint,
                                valueText = "${editState.tint.roundToInt()}",
                                valueRange = -50f..50f,
                                onValueChange = { editState = editState.copy(tint = it) },
                            )
                        }
                    }

                    EditorTab.CROP -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                EditorActionChip(
                                    label = "-90°",
                                    icon = Icons.AutoMirrored.Rounded.RotateLeft,
                                    onClick = {
                                        val next = (editState.rotationDegrees - 90 + 360) % 360
                                        editState = editState.copy(rotationDegrees = next)
                                    },
                                    modifier = Modifier.weight(1f).testTag("editor_rotate_left"),
                                )
                                EditorActionChip(
                                    label = "+90°",
                                    icon = Icons.AutoMirrored.Rounded.RotateRight,
                                    onClick = {
                                        val next = (editState.rotationDegrees + 90) % 360
                                        editState = editState.copy(rotationDegrees = next)
                                    },
                                    modifier = Modifier.weight(1f).testTag("editor_rotate_right"),
                                )
                                EditorActionChip(
                                    label = "Flip",
                                    icon = Icons.Rounded.Flip,
                                    onClick = {
                                        editState = editState.copy(flipHorizontal = !editState.flipHorizontal)
                                    },
                                    modifier = Modifier.weight(1f).testTag("editor_flip"),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CropAspect.entries.forEach { aspect ->
                                    val selected = editState.cropAspect == aspect
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(
                                                if (selected) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.20f),
                                                RoundedCornerShape(24.dp),
                                            )
                                            .liquidGlassClickable(
                                                shape = RoundedCornerShape(24.dp),
                                                onClick = {
                                                    editState = editState.copy(
                                                        cropAspect = aspect,
                                                        cropBounds = boundsForAspect(aspect),
                                                    )
                                                },
                                            )
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = aspect.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    EditorTab.PRIVACY -> {
                        PrivacyBlurPanel(
                            isScanning = isScanningFaces,
                            isSharing = isSharingBlurred,
                            faces = detectedFaces,
                            style = blurStyle,
                            strength = blurStrength,
                            onStyleChange = { blurStyle = it },
                            onStrengthChange = { blurStrength = it },
                            onRescan = {
                                hasScannedFaces = false
                                faceScanTrigger++
                            },
                            onSetAllEnabled = { enableAll ->
                                detectedFaces = detectedFaces.map { it.copy(enabled = enableAll) }
                            },
                            onShareBlurred = {
                                val cfg = activeFaceBlurConfig ?: return@PrivacyBlurPanel
                                isSharingBlurred = true
                                coroutineScope.launch {
                                    val cachedSrc = watercolorBitmap?.takeIf { !it.isRecycled }
                                        ?: faceSourceBitmap?.takeIf { !it.isRecycled }
                                    val freshlyDecoded = if (cachedSrc == null) {
                                        PhotoEditRenderer.decodeOrientedSampledBitmap(context, item.uri, maxDim = 1600)
                                    } else {
                                        null
                                    }
                                    val sourceForShare = cachedSrc ?: freshlyDecoded
                                    val shared = if (sourceForShare != null && !sourceForShare.isRecycled) {
                                        val finalBitmap = withContext(Dispatchers.Default) {
                                            val blurred = FaceBlurProcessor.applyFaceBlur(sourceForShare, cfg)
                                            val transformed = PhotoEditRenderer.applyTransformsAndColor(blurred, editState)
                                            if (blurred !== sourceForShare && blurred !== transformed) {
                                                blurred.recycle()
                                            }
                                            transformed
                                        }
                                        val uri = FaceBlurProcessor.shareBlurredCopy(context, finalBitmap)
                                        if (finalBitmap !== sourceForShare) finalBitmap.recycle()
                                        freshlyDecoded?.takeIf { !it.isRecycled }?.recycle()
                                        uri != null
                                    } else {
                                        false
                                    }
                                    isSharingBlurred = false
                                    if (!shared) {
                                        Toast.makeText(context, privacyShareErrorText, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        )
                    }
                    EditorTab.COLLAGE -> {
                        CollageControlsPanel(
                            options = collageOptions,
                            onOptionsChange = { next ->
                                collageOptions = next
                                if (collageSlots.size < 4) {
                                    collageSlots = collageSlots + List(4 - collageSlots.size) { null }
                                }
                            },
                            filledCount = collageFilledUris.size,
                            onOpenGalleryPicker = {
                                activePickerSlot = null
                                showGalleryPicker = true
                            },
                            onOpenSystemPicker = {
                                activePickerSlot = null
                                collageSystemPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Mode tabs pill using LazyRow with generous end padding so "Collage" is always fully visible
                val modeListState = rememberLazyListState()
                val modeTabOrder = remember {
                    listOf(
                        EditorTab.FILTERS,
                        EditorTab.ADJUST,
                        EditorTab.CROP,
                        EditorTab.PRIVACY,
                        EditorTab.COLLAGE,
                    )
                }
                LaunchedEffect(activeTab) {
                    val idx = modeTabOrder.indexOf(activeTab)
                    if (idx >= 0) {
                        modeListState.animateScrollToItem(idx)
                    }
                }
                LazyRow(
                    state = modeListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(26.dp)),
                    contentPadding = PaddingValues(start = 6.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "tab_filters") {
                        EditorModePill(
                            label = stringResource(R.string.editor_tab_filters),
                            icon = Icons.Rounded.FilterVintage,
                            selected = activeTab == EditorTab.FILTERS,
                            onClick = { activeTab = EditorTab.FILTERS },
                        )
                    }
                    item(key = "tab_adjust") {
                        EditorModePill(
                            label = stringResource(R.string.editor_tab_adjust),
                            icon = Icons.Rounded.Tune,
                            selected = activeTab == EditorTab.ADJUST,
                            onClick = { activeTab = EditorTab.ADJUST },
                        )
                    }
                    item(key = "tab_crop") {
                        EditorModePill(
                            label = stringResource(R.string.editor_tab_crop_short),
                            icon = Icons.Rounded.Crop,
                            selected = activeTab == EditorTab.CROP,
                            onClick = { activeTab = EditorTab.CROP },
                        )
                    }
                    item(key = "tab_privacy") {
                        EditorModePill(
                            label = stringResource(R.string.editor_tab_privacy),
                            icon = Icons.Rounded.Shield,
                            selected = activeTab == EditorTab.PRIVACY,
                            onClick = { activeTab = EditorTab.PRIVACY },
                            modifier = Modifier.testTag("editor_tab_privacy"),
                        )
                    }
                    item(key = "tab_collage") {
                        EditorModePill(
                            label = stringResource(R.string.editor_tab_collage),
                            icon = Icons.Rounded.GridView,
                            selected = activeTab == EditorTab.COLLAGE,
                            onClick = { activeTab = EditorTab.COLLAGE },
                            modifier = Modifier.testTag("editor_tab_collage"),
                        )
                    }
                }
            }
        }

        if (isSaving) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(strong = true) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = onPrimary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (activeTab == EditorTab.COLLAGE) {
                                stringResource(R.string.collage_saving)
                            } else {
                                "Saving photo…"
                            },
                            color = onPrimary,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
        }
    }

    if (showGalleryPicker) {
        val targetSlot = activePickerSlot
        val maxPick = if (targetSlot != null) 1 else collageOptions.layout.slotCount
        val initialPicked = if (targetSlot != null) {
            listOfNotNull(collageSlots.getOrNull(targetSlot))
        } else {
            collageSlots.take(collageOptions.layout.slotCount).filterNotNull()
        }
        CollageGalleryPickerDialog(
            availablePhotos = availablePhotos,
            initialSelected = initialPicked,
            maxSelection = maxPick,
            onConfirm = { pickedUris ->
                val next = collageSlots.toMutableList()
                if (targetSlot != null && targetSlot in next.indices) {
                    next[targetSlot] = pickedUris.firstOrNull()
                } else {
                    for (i in 0 until collageOptions.layout.slotCount) {
                        next[i] = pickedUris.getOrNull(i)
                    }
                }
                collageSlots = next
                activePickerSlot = null
                showGalleryPicker = false
            },
            onDismiss = {
                activePickerSlot = null
                showGalleryPicker = false
            },
        )
    }

    // Ask-every-time pure frosted Save Prompt Dialog
    if (showSavePrompt) {
        Dialog(onDismissRequest = { showSavePrompt = false }) {
            GlassCard(
                shape = RoundedCornerShape(28.dp),
                strong = true,
                elevation = 20.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .monoGlassSurface(shape = CircleShape, active = true, elevation = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, tint = onPrimary, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.editor_save_prompt_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = onPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.editor_save_prompt_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    MonoAccentButton(
                        label = stringResource(R.string.editor_save_copy),
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            showSavePrompt = false
                            onSave(editState, SaveChoice.NEW_COPY, activeFaceBlurConfig)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("editor_save_copy_button"),
                    )
                    Spacer(Modifier.height(10.dp))
                    GlassSecondaryButton(
                        label = stringResource(R.string.editor_save_overwrite),
                        icon = Icons.Rounded.Save,
                        onClick = {
                            showSavePrompt = false
                            onSave(editState, SaveChoice.OVERWRITE, activeFaceBlurConfig)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("editor_save_overwrite_button"),
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { showSavePrompt = false }) {
                        Text(stringResource(R.string.action_cancel), color = onSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .liquidGlassClickable(
                pressedScale = 0.94f,
                shape = RoundedCornerShape(18.dp),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun EditorModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (selected) {
                    Modifier
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.56f), RoundedCornerShape(22.dp))
                } else Modifier,
            )
            .liquidGlassClickable(
                pressedScale = 0.92f,
                shape = RoundedCornerShape(22.dp),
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
private fun EditorGlassSliderRow(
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
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
        }
        MonoGlassSlider(
            value = value,
            valueRange = valueRange,
            onValueChange = onValueChange,
        )
    }
}

@Composable
private fun CropOverlayCanvas(
    bounds: CropBounds,
    interactive: Boolean,
    onBoundsChange: (CropBounds) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeEdge by remember { mutableStateOf<String?>(null) }

    Canvas(
        modifier = modifier.then(
            if (interactive) {
                Modifier.pointerInput(bounds) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val l = bounds.left * size.width
                            val t = bounds.top * size.height
                            val r = bounds.right * size.width
                            val b = bounds.bottom * size.height
                            val tol = 56f
                            activeEdge = when {
                                kotlin.math.abs(start.x - l) < tol && kotlin.math.abs(start.y - t) < tol -> "tl"
                                kotlin.math.abs(start.x - r) < tol && kotlin.math.abs(start.y - t) < tol -> "tr"
                                kotlin.math.abs(start.x - l) < tol && kotlin.math.abs(start.y - b) < tol -> "bl"
                                kotlin.math.abs(start.x - r) < tol && kotlin.math.abs(start.y - b) < tol -> "br"
                                kotlin.math.abs(start.x - l) < tol -> "l"
                                kotlin.math.abs(start.x - r) < tol -> "r"
                                kotlin.math.abs(start.y - t) < tol -> "t"
                                kotlin.math.abs(start.y - b) < tol -> "b"
                                start.x in l..r && start.y in t..b -> "move"
                                else -> null
                            }
                        },
                        onDragEnd = { activeEdge = null },
                        onDrag = { change, drag ->
                            val edge = activeEdge ?: return@detectDragGestures
                            change.consume()
                            val dx = drag.x / size.width.coerceAtLeast(1)
                            val dy = drag.y / size.height.coerceAtLeast(1)
                            val minSpan = 0.2f
                            val next = when (edge) {
                                "tl" -> bounds.copy(
                                    left = (bounds.left + dx).coerceIn(0f, bounds.right - minSpan),
                                    top = (bounds.top + dy).coerceIn(0f, bounds.bottom - minSpan),
                                )
                                "tr" -> bounds.copy(
                                    right = (bounds.right + dx).coerceIn(bounds.left + minSpan, 1f),
                                    top = (bounds.top + dy).coerceIn(0f, bounds.bottom - minSpan),
                                )
                                "bl" -> bounds.copy(
                                    left = (bounds.left + dx).coerceIn(0f, bounds.right - minSpan),
                                    bottom = (bounds.bottom + dy).coerceIn(bounds.top + minSpan, 1f),
                                )
                                "br" -> bounds.copy(
                                    right = (bounds.right + dx).coerceIn(bounds.left + minSpan, 1f),
                                    bottom = (bounds.bottom + dy).coerceIn(bounds.top + minSpan, 1f),
                                )
                                "l" -> bounds.copy(left = (bounds.left + dx).coerceIn(0f, bounds.right - minSpan))
                                "r" -> bounds.copy(right = (bounds.right + dx).coerceIn(bounds.left + minSpan, 1f))
                                "t" -> bounds.copy(top = (bounds.top + dy).coerceIn(0f, bounds.bottom - minSpan))
                                "b" -> bounds.copy(bottom = (bounds.bottom + dy).coerceIn(bounds.top + minSpan, 1f))
                                "move" -> {
                                    val w = bounds.width
                                    val h = bounds.height
                                    val nl = (bounds.left + dx).coerceIn(0f, 1f - w)
                                    val nt = (bounds.top + dy).coerceIn(0f, 1f - h)
                                    CropBounds(nl, nt, nl + w, nt + h)
                                }
                                else -> bounds
                            }
                            onBoundsChange(next)
                        },
                    )
                }
            } else Modifier,
        ),
    ) {
        val l = bounds.left * size.width
        val t = bounds.top * size.height
        val r = bounds.right * size.width
        val b = bounds.bottom * size.height
        val scrim = Color.Black.copy(alpha = 0.56f)

        drawRect(scrim, Offset.Zero, Size(size.width, t))
        drawRect(scrim, Offset(0f, b), Size(size.width, size.height - b))
        drawRect(scrim, Offset(0f, t), Size(l, b - t))
        drawRect(scrim, Offset(r, t), Size(size.width - r, b - t))

        drawRect(
            color = Color.White,
            topLeft = Offset(l, t),
            size = Size(r - l, b - t),
            style = Stroke(width = 2.5f),
        )
        val thirdW = (r - l) / 3f
        val thirdH = (b - t) / 3f
        val guideColor = Color.White.copy(alpha = 0.35f)
        drawLine(guideColor, Offset(l + thirdW, t), Offset(l + thirdW, b), strokeWidth = 1.5f)
        drawLine(guideColor, Offset(l + thirdW * 2, t), Offset(l + thirdW * 2, b), strokeWidth = 1.5f)
        drawLine(guideColor, Offset(l, t + thirdH), Offset(r, t + thirdH), strokeWidth = 1.5f)
        drawLine(guideColor, Offset(l, t + thirdH * 2), Offset(r, t + thirdH * 2), strokeWidth = 1.5f)

        val handleR = 11f
        listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { corner ->
            drawCircle(Color.White, radius = handleR, center = corner)
            drawCircle(Color(0xFF1A1D24), radius = handleR - 5f, center = corner)
        }
    }
}

private fun boundsForAspect(aspect: CropAspect): CropBounds {
    return when (aspect) {
        CropAspect.ORIGINAL, CropAspect.FREE -> CropBounds(0f, 0f, 1f, 1f)
        CropAspect.SQUARE -> CropBounds(0.1f, 0.1f, 0.9f, 0.9f)
        CropAspect.FOUR_THREE -> CropBounds(0.05f, 0.16f, 0.95f, 0.84f)
        CropAspect.THREE_FOUR -> CropBounds(0.16f, 0.05f, 0.84f, 0.95f)
        CropAspect.SIXTEEN_NINE -> CropBounds(0.03f, 0.24f, 0.97f, 0.76f)
    }
}

@Composable
private fun WatercolorLoadingOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "watercolor_shimmer")
    val sweep by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "watercolor_sweep",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x88101520)),
        contentAlignment = Alignment.Center,
    ) {
        // Animated liquid glass wash sheen sweeping across the photo preview
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startX = size.width * (sweep - 0.35f)
            val endX = size.width * (sweep + 0.35f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x44CFE0F7),
                        Color(0x55EDE4FA),
                        Color(0x44D3E6F6),
                        Color.Transparent,
                    ),
                    start = Offset(startX, 0f),
                    end = Offset(endX, size.height),
                ),
            )
        }

        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xCC161C28))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.78f), Color(0xFFCDE0F7).copy(alpha = 0.26f)),
                    ),
                    shape = RoundedCornerShape(24.dp),
                )
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = stringResource(R.string.editor_ai_watercolor_loading),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
    }
}
