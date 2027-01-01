package com.monobhai.monophoto.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MediaItem
import com.monobhai.monophoto.data.SmartGalleryTools
import com.monobhai.monophoto.data.SmartGalleryTools.CollageGlassTheme
import com.monobhai.monophoto.data.SmartGalleryTools.CollageLayout
import com.monobhai.monophoto.data.SmartGalleryTools.CollageStyleOptions
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.MonoAccentButton
import com.monobhai.monophoto.ui.theme.MonoGlassSlider
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import kotlin.math.roundToInt

/**
 * Live 1:1 square preview of the glass-bordered collage grid using the exact same
 * normalized cell coordinates as [SmartGalleryTools.createStyledCollage].
 */
@Composable
fun CollagePreviewCanvas(
    slots: List<Uri?>,
    options: CollageStyleOptions,
    onSlotClick: (Int) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val backdropBrush = remember(options.theme) {
        when (options.theme) {
            CollageGlassTheme.FROSTED_DARK -> Brush.linearGradient(
                listOf(Color(0xFF1E2634), Color(0xFF10151E), Color(0xFF0A0E15)),
            )
            CollageGlassTheme.PEARL_LIGHT -> Brush.linearGradient(
                listOf(Color(0xFFECF1F9), Color(0xFFDAE2EE), Color(0xFFC8D2E0)),
            )
            CollageGlassTheme.SILVER_MIST -> Brush.linearGradient(
                listOf(Color(0xFFA6B4C6), Color(0xFF8A98AA), Color(0xFF707E90)),
            )
        }
    }
    val rimBrush = remember(options.theme) {
        when (options.theme) {
            CollageGlassTheme.FROSTED_DARK -> Brush.linearGradient(
                listOf(Color(0xB9E0ECFF), Color(0x3AE0ECFF)),
            )
            CollageGlassTheme.PEARL_LIGHT -> Brush.linearGradient(
                listOf(Color(0xF5FFFFFF), Color(0x73FFFFFF)),
            )
            CollageGlassTheme.SILVER_MIST -> Brush.linearGradient(
                listOf(Color(0xE1F8FBFF), Color(0x58F0F5FF)),
            )
        }
    }
    val cellFillColor = remember(options.theme) {
        when (options.theme) {
            CollageGlassTheme.FROSTED_DARK -> Color(0xFF1C222E)
            CollageGlassTheme.PEARL_LIGHT -> Color(0xFFE6ECF4)
            CollageGlassTheme.SILVER_MIST -> Color(0xFF8E9AAC)
        }
    }
    val placeholderFgColor = if (options.theme == CollageGlassTheme.PEARL_LIGHT) {
        Color(0xFF283244).copy(alpha = 0.78f)
    } else {
        Color.White.copy(alpha = 0.84f)
    }

    val cellRects = remember(options.layout, options.borderFraction, options.gapFraction) {
        SmartGalleryTools.normalizedCellRects(
            layout = options.layout,
            borderFraction = options.borderFraction,
            gapFraction = options.gapFraction,
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(1f)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.50f),
                )
                .clip(RoundedCornerShape(22.dp))
                .background(backdropBrush)
                .border(
                    width = 1.dp,
                    brush = rimBrush,
                    shape = RoundedCornerShape(22.dp),
                ),
        ) {
            val canvasSize = min(maxWidth, maxHeight)
            val cornerRadius = canvasSize * options.cornerFraction.coerceIn(0f, 0.08f)
            val cellShape = RoundedCornerShape(cornerRadius)

            cellRects.forEachIndexed { idx, norm ->
                val cellLeft = canvasSize * norm[0]
                val cellTop = canvasSize * norm[1]
                val cellWidth = canvasSize * (norm[2] - norm[0])
                val cellHeight = canvasSize * (norm[3] - norm[1])
                val uri = slots.getOrNull(idx)

                Box(
                    modifier = Modifier
                        .offset(x = cellLeft, y = cellTop)
                        .size(width = cellWidth, height = cellHeight)
                        .shadow(
                            elevation = 5.dp,
                            shape = cellShape,
                            ambientColor = Color.Black.copy(
                                alpha = if (options.theme == CollageGlassTheme.PEARL_LIGHT) 0.16f else 0.32f,
                            ),
                            spotColor = Color.Black.copy(
                                alpha = if (options.theme == CollageGlassTheme.PEARL_LIGHT) 0.20f else 0.38f,
                            ),
                        )
                        .clip(cellShape)
                        .background(cellFillColor)
                        .border(width = 1.25.dp, brush = rimBrush, shape = cellShape)
                        .liquidGlassClickable(
                            pressedScale = 0.96f,
                            shape = cellShape,
                            onClick = { onSlotClick(idx) },
                        )
                        .testTag("collage_slot_$idx"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (uri != null) {
                        val req = remember(uri, context) {
                            ImageRequest.Builder(context)
                                .data(uri)
                                .size(900)
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(
                            model = req,
                            contentDescription = "Collage photo ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Subtle frosted glass remove button with full 48dp accessible hit area
                        IconButton(
                            onClick = { onRemoveSlot(idx) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(48.dp)
                                .testTag("collage_remove_slot_$idx"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.56f))
                                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(placeholderFgColor.copy(alpha = 0.14f))
                                    .border(1.dp, placeholderFgColor.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.collage_add_photo),
                                    tint = placeholderFgColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.collage_add_photo),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = placeholderFgColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom controls for the Photo Editor's Collage Maker tab:
 * photo pickers, layout wireframe selector, glass frame theme pills, and border/gap/corner sliders.
 */
@Composable
fun CollageControlsPanel(
    options: CollageStyleOptions,
    onOptionsChange: (CollageStyleOptions) -> Unit,
    filledCount: Int,
    onOpenGalleryPicker: () -> Unit,
    onOpenSystemPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 264.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Quick pickers row + slot count pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollageActionPill(
                label = stringResource(R.string.collage_pick_gallery),
                icon = Icons.Rounded.PhotoLibrary,
                onClick = onOpenGalleryPicker,
                modifier = Modifier
                    .weight(1f)
                    .testTag("collage_pick_gallery_button"),
            )
            CollageActionPill(
                label = stringResource(R.string.collage_pick_system),
                icon = Icons.Rounded.AddPhotoAlternate,
                onClick = onOpenSystemPicker,
                modifier = Modifier
                    .weight(1f)
                    .testTag("collage_pick_system_button"),
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$filledCount / ${options.layout.slotCount}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }

        // Layout wireframe selector strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollageLayout.entries.forEach { layout ->
                val selected = options.layout == layout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .liquidGlassClickable(
                            pressedScale = 0.92f,
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOptionsChange(options.copy(layout = layout)) },
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("collage_layout_${layout.name.lowercase()}"),
                ) {
                    CollageWireframeIcon(
                        layout = layout,
                        active = selected,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = layout.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            }
        }

        // Glass Frame Theme selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.collage_frame_label),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.88f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CollageGlassTheme.entries.forEach { theme ->
                    val selected = options.theme == theme
                    val swatchColor = when (theme) {
                        CollageGlassTheme.FROSTED_DARK -> Color(0xFF1A2230)
                        CollageGlassTheme.PEARL_LIGHT -> Color(0xFFECEFF6)
                        CollageGlassTheme.SILVER_MIST -> Color(0xFF93A3B8)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (selected) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(24.dp),
                            )
                            .liquidGlassClickable(
                                pressedScale = 0.94f,
                                shape = RoundedCornerShape(24.dp),
                                onClick = { onOptionsChange(options.copy(theme = theme)) },
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.76f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Border, Gap, and Corner Radius sliders
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CollageSliderRow(
                label = stringResource(R.string.collage_border_label),
                value = options.borderFraction,
                valueText = "${(options.borderFraction * 1000f).roundToInt()}",
                valueRange = 0f..0.06f,
                onValueChange = { onOptionsChange(options.copy(borderFraction = it)) },
            )
            CollageSliderRow(
                label = stringResource(R.string.collage_gap_label),
                value = options.gapFraction,
                valueText = "${(options.gapFraction * 1000f).roundToInt()}",
                valueRange = 0f..0.045f,
                onValueChange = { onOptionsChange(options.copy(gapFraction = it)) },
            )
            CollageSliderRow(
                label = stringResource(R.string.collage_corners_label),
                value = options.cornerFraction,
                valueText = "${(options.cornerFraction * 1000f).roundToInt()}",
                valueRange = 0f..0.065f,
                onValueChange = { onOptionsChange(options.copy(cornerFraction = it)) },
            )
        }
    }
}

@Composable
private fun CollageActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
            .liquidGlassClickable(
                pressedScale = 0.94f,
                shape = RoundedCornerShape(24.dp),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun CollageWireframeIcon(
    layout: CollageLayout,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val rects = remember(layout) {
        SmartGalleryTools.normalizedCellRects(layout, borderFraction = 0.04f, gapFraction = 0.08f)
    }
    val fill = if (active) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.42f)
    val stroke = if (active) Color.White else Color.White.copy(alpha = 0.62f)
    Canvas(modifier = modifier) {
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        rects.forEach { norm ->
            val topLeft = Offset(norm[0] * size.width, norm[1] * size.height)
            val rectSize = Size((norm[2] - norm[0]) * size.width, (norm[3] - norm[1]) * size.height)
            drawRoundRect(
                color = fill,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = corner,
            )
            drawRoundRect(
                color = stroke,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = corner,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

@Composable
private fun CollageSliderRow(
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

/**
 * In-app frosted glass gallery picker dialog over already-loaded real device photos.
 */
@Composable
fun CollageGalleryPickerDialog(
    availablePhotos: List<MediaItem>,
    initialSelected: List<Uri>,
    maxSelection: Int,
    onConfirm: (List<Uri>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val picked = remember(initialSelected, maxSelection) {
        mutableStateListOf<Uri>().apply {
            addAll(initialSelected.take(maxSelection))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GlassCard(
            shape = RoundedCornerShape(28.dp),
            strong = true,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.collage_picker_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = onPrimary,
                        )
                        Text(
                            text = "${picked.size} / $maxSelection selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = onSecondary,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = onPrimary,
                        )
                    }
                }

                if (availablePhotos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.empty_photos_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp),
                    ) {
                        items(availablePhotos, key = { it.uriKey }) { photo ->
                            val selectedIndex = picked.indexOf(photo.uri)
                            val isSelected = selectedIndex >= 0
                            val thumbReq = remember(photo.uri, context) {
                                ImageRequest.Builder(context)
                                    .data(photo.uri)
                                    .size(320)
                                    .build()
                            }
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.24f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable {
                                        if (isSelected) {
                                            picked.remove(photo.uri)
                                        } else if (picked.size < maxSelection) {
                                            picked.add(photo.uri)
                                        }
                                    },
                            ) {
                                AsyncImage(
                                    model = thumbReq,
                                    contentDescription = photo.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.26f)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(1.dp, Color.Black.copy(alpha = 0.16f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${selectedIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF10151E),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .weight(1f),
                    ) {
                        Text(stringResource(R.string.action_cancel), color = onSecondary)
                    }
                    MonoAccentButton(
                        label = stringResource(R.string.collage_add_photo),
                        icon = Icons.Rounded.Check,
                        onClick = { onConfirm(picked.toList()) },
                        enabled = picked.isNotEmpty(),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("collage_picker_confirm_button"),
                    )
                }
            }
        }
    }
}
