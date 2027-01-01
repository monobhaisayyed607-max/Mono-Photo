package com.monobhai.monophoto.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FaceRetouchingOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.DetectedFaceRegion
import com.monobhai.monophoto.data.FaceBlurStyle
import com.monobhai.monophoto.ui.theme.MonoGlassSlider
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws interactive frosted rings over detected faces inside the `ContentScale.Fit`
 * preview area so users can tap any face directly to toggle blur ON or OFF.
 */
@Composable
fun FaceDetectionOverlay(
    faces: List<DetectedFaceRegion>,
    imageWidth: Int,
    imageHeight: Int,
    onToggleFace: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (faces.isEmpty() || imageWidth <= 0 || imageHeight <= 0) return

    Canvas(
        modifier = modifier.pointerInput(faces, imageWidth, imageHeight) {
            detectTapGestures { tapOffset ->
                val imgBounds = computeFitBounds(
                    containerW = size.width.toFloat(),
                    containerH = size.height.toFloat(),
                    imageW = imageWidth.toFloat(),
                    imageH = imageHeight.toFloat(),
                )
                val normX = (tapOffset.x - imgBounds.left) / imgBounds.width
                val normY = (tapOffset.y - imgBounds.top) / imgBounds.height
                val hit = faces.firstOrNull { face ->
                    normX in (face.left - 0.03f)..(face.right + 0.03f) &&
                        normY in (face.top - 0.03f)..(face.bottom + 0.03f)
                }
                if (hit != null) {
                    onToggleFace(hit.id)
                }
            }
        },
    ) {
        val imgBounds = computeFitBounds(
            containerW = size.width,
            containerH = size.height,
            imageW = imageWidth.toFloat(),
            imageH = imageHeight.toFloat(),
        )
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        faces.forEach { face ->
            val l = imgBounds.left + face.left * imgBounds.width
            val t = imgBounds.top + face.top * imgBounds.height
            val w = face.width * imgBounds.width
            val h = face.height * imgBounds.height
            if (face.enabled) {
                drawOval(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(l, t),
                    size = Size(w, h),
                    style = Stroke(width = 2.dp.toPx()),
                )
            } else {
                drawOval(
                    color = Color.White.copy(alpha = 0.56f),
                    topLeft = Offset(l, t),
                    size = Size(w, h),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dashEffect),
                )
            }
        }
    }
}

private data class FitRect(val left: Float, val top: Float, val width: Float, val height: Float)

private fun computeFitBounds(
    containerW: Float,
    containerH: Float,
    imageW: Float,
    imageH: Float,
): FitRect {
    val scale = min(containerW / imageW.coerceAtLeast(1f), containerH / imageH.coerceAtLeast(1f))
    val drawnW = imageW * scale
    val drawnH = imageH * scale
    val left = (containerW - drawnW) * 0.5f
    val top = (containerH - drawnH) * 0.5f
    return FitRect(left, top, drawnW.coerceAtLeast(1f), drawnH.coerceAtLeast(1f))
}

/**
 * Bottom 3D Liquid Glass control deck for automatic face detection & blurring before sharing.
 */
@Composable
fun PrivacyBlurPanel(
    isScanning: Boolean,
    isSharing: Boolean,
    faces: List<DetectedFaceRegion>,
    style: FaceBlurStyle,
    strength: Float,
    onStyleChange: (FaceBlurStyle) -> Unit,
    onStrengthChange: (Float) -> Unit,
    onRescan: () -> Unit,
    onSetAllEnabled: (Boolean) -> Unit,
    onShareBlurred: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCount = faces.count { it.enabled }
    val statusText = when {
        isScanning -> stringResource(R.string.privacy_scanning)
        faces.isEmpty() -> stringResource(R.string.privacy_no_faces)
        faces.size == 1 -> stringResource(R.string.privacy_faces_found_one)
        else -> stringResource(R.string.privacy_faces_found_many, faces.size)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Status row + Re-scan + Share Blurred CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (faces.isNotEmpty()) Icons.Rounded.Shield else Icons.Rounded.FaceRetouchingOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            PrivacyPillButton(
                label = stringResource(R.string.privacy_rescan),
                icon = Icons.Rounded.Refresh,
                enabled = !isScanning && !isSharing,
                onClick = onRescan,
                modifier = Modifier.testTag("privacy_rescan_button"),
            )
        }

        // Blur style selector pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FaceBlurStyle.entries.forEach { option ->
                val selected = style == option
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (selected) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f),
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(24.dp),
                        )
                        .liquidGlassClickable(
                            pressedScale = 0.94f,
                            shape = RoundedCornerShape(24.dp),
                            onClick = { onStyleChange(option) },
                        )
                        .padding(horizontal = 8.dp)
                        .testTag("privacy_style_${option.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Blur strength slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.privacy_strength_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.92f),
                )
                Text(
                    text = "${(strength * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
            MonoGlassSlider(
                value = strength,
                valueRange = 0.25f..1f,
                onValueChange = onStrengthChange,
            )
        }

        // Quick actions row: Blur All, Clear All, and direct Share Blurred copy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrivacyPillButton(
                label = stringResource(R.string.privacy_blur_all),
                icon = Icons.Rounded.VisibilityOff,
                enabled = faces.isNotEmpty() && !isScanning,
                onClick = { onSetAllEnabled(true) },
                modifier = Modifier.weight(1f).testTag("privacy_blur_all_button"),
            )
            PrivacyPillButton(
                label = stringResource(R.string.privacy_clear_all),
                icon = Icons.Rounded.Visibility,
                enabled = faces.isNotEmpty() && activeCount > 0 && !isScanning,
                onClick = { onSetAllEnabled(false) },
                modifier = Modifier.weight(1f).testTag("privacy_clear_all_button"),
            )
            Row(
                modifier = Modifier
                    .weight(1.25f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            if (activeCount > 0) {
                                listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.18f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.06f))
                            },
                        ),
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (activeCount > 0) 0.85f else 0.28f),
                                Color.White.copy(alpha = 0.20f),
                            ),
                        ),
                        RoundedCornerShape(24.dp),
                    )
                    .liquidGlassClickable(
                        enabled = !isSharing && !isScanning && activeCount > 0,
                        pressedScale = 0.94f,
                        shape = RoundedCornerShape(24.dp),
                        onClick = onShareBlurred,
                    )
                    .padding(horizontal = 10.dp)
                    .testTag("privacy_share_blurred_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (isSharing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.privacy_share_blurred),
                        tint = if (activeCount > 0) Color.White else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.privacy_share_blurred),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (activeCount > 0) Color.White else Color.White.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (faces.isNotEmpty()) {
            Text(
                text = stringResource(R.string.privacy_tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun PrivacyPillButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = if (enabled) 0.14f else 0.06f))
            .border(
                1.dp,
                Color.White.copy(alpha = if (enabled) 0.28f else 0.12f),
                RoundedCornerShape(24.dp),
            )
            .liquidGlassClickable(
                enabled = enabled,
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
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
