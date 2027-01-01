package com.monobhai.monophoto.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.monobhai.monophoto.data.AlbumPickerAction
import com.monobhai.monophoto.data.AlbumType
import com.monobhai.monophoto.data.PinModalMode
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.OriginSpringIntOffset
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
private fun frostedChromeColors(): Triple<Brush, Brush, Pair<Color, Color>> {
    val glass = LocalMonoGlass.current
    val bg = Brush.verticalGradient(
        if (glass.isDark) {
            listOf(Color(0xFF1A1F29).copy(alpha = 0.72f), Color(0xFF0E1218).copy(alpha = 0.66f))
        } else {
            listOf(Color.White.copy(alpha = 0.56f), Color(0xFFE6ECF5).copy(alpha = 0.44f))
        },
    )
    val rim = Brush.linearGradient(
        if (glass.isDark) {
            listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.20f), Color(0xFF7B8596).copy(alpha = 0.30f))
        } else {
            listOf(Color.White, Color.White.copy(alpha = 0.74f), Color(0xFF8C96A8).copy(alpha = 0.42f))
        },
    )
    val ink = if (glass.isDark) {
        Color(0xFFF8FAFC) to Color(0xFFB5BECE)
    } else {
        Color(0xFF0A0E14) to Color(0xFF3E4858)
    }
    return Triple(bg, rim, ink)
}

@Composable
fun FrostedSelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onToggleSelectAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val (bg, rim, inks) = frostedChromeColors()
    val (primary, secondary) = inks
    val shape = RoundedCornerShape(30.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .height(60.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.64f else 0.22f),
                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.64f else 0.22f),
                )
                .clip(shape)
                .background(bg)
                .border(1.2.dp, rim, shape)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .liquidGlassClickable(
                        pressedScale = 0.94f,
                        shape = RoundedCornerShape(24.dp),
                        onClick = onToggleSelectAll,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (allSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (allSelected) "Deselect all" else "Select all",
                    tint = primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (allSelected) "None" else "All",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = primary,
                )
            }

            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidGlassClickable(
                        pressedScale = 0.88f,
                        shape = CircleShape,
                        onClick = onClose,
                    )
                    .testTag("selection_close_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Exit selection",
                    tint = secondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun FloatingSelectionActionBar(
    selectedCount: Int,
    showMoreMenu: Boolean,
    onShare: () -> Unit,
    onMoveCopy: () -> Unit,
    onCreate: () -> Unit,
    onDelete: () -> Unit,
    onToggleMore: (Boolean) -> Unit,
    onHide: () -> Unit,
    onMoveToPrivate: () -> Unit,
    onCopyClipboard: () -> Unit,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val (bg, rim, inks) = frostedChromeColors()
    val (primary, secondary) = inks
    val dockShape = RoundedCornerShape(34.dp)
    val enabled = selectedCount > 0

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.End,
    ) {
        // Frosted popup menu anchored right above the More button
        AnimatedVisibility(
            visible = showMoreMenu,
            enter = fadeIn(OriginSpringFloat) +
                slideInVertically(OriginSpringIntOffset) { it / 2 } +
                scaleIn(OriginSpringFloat, initialScale = 0.88f),
            exit = fadeOut(OriginSpringFloat) +
                slideOutVertically(OriginSpringIntOffset) { it / 2 } +
                scaleOut(OriginSpringFloat, targetScale = 0.90f),
        ) {
            val menuShape = RoundedCornerShape(24.dp)
            Column(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .width(236.dp)
                    .shadow(
                        elevation = 22.dp,
                        shape = menuShape,
                        ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.72f else 0.30f),
                        spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.72f else 0.30f),
                    )
                    .clip(menuShape)
                    .background(bg)
                    .border(1.2.dp, rim, menuShape)
                    .padding(vertical = 6.dp),
            ) {
                MoreMenuRow("Hide", Icons.Rounded.VisibilityOff, primary, onHide)
                MoreMenuRow("Move to Private Space", Icons.Rounded.Lock, primary, onMoveToPrivate)
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                    color = secondary.copy(alpha = 0.22f),
                )
                MoreMenuRow("Copy to clipboard", Icons.Rounded.ContentCopy, primary, onCopyClipboard)
                MoreMenuRow("PDF / PPT", Icons.Rounded.PictureAsPdf, primary, onExportPdf)
                MoreMenuRow("Print", Icons.Rounded.Print, primary, onPrint)
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .height(68.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = dockShape,
                        ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.68f else 0.28f),
                        spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.68f else 0.28f),
                    )
                    .clip(dockShape)
                    .background(bg)
                    .border(1.2.dp, rim, dockShape)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SelectionActionButton(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    tint = if (enabled) primary else secondary.copy(alpha = 0.45f),
                    enabled = enabled,
                    onClick = onShare,
                    modifier = Modifier.weight(1f).testTag("sel_action_share"),
                )
                SelectionActionButton(
                    icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                    label = "Move",
                    tint = if (enabled) primary else secondary.copy(alpha = 0.45f),
                    enabled = enabled,
                    onClick = onMoveCopy,
                    modifier = Modifier.weight(1f).testTag("sel_action_move"),
                )
                SelectionActionButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Create",
                    tint = if (enabled) primary else secondary.copy(alpha = 0.45f),
                    enabled = enabled,
                    onClick = onCreate,
                    modifier = Modifier.weight(1f).testTag("sel_action_create"),
                )
                SelectionActionButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete",
                    tint = if (enabled) primary else secondary.copy(alpha = 0.45f),
                    enabled = enabled,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).testTag("sel_action_delete"),
                )
                SelectionActionButton(
                    icon = Icons.Rounded.MoreHoriz,
                    label = "More",
                    tint = if (enabled || showMoreMenu) primary else secondary.copy(alpha = 0.45f),
                    enabled = enabled || showMoreMenu,
                    onClick = { onToggleMore(!showMoreMenu) },
                    modifier = Modifier.weight(1f).testTag("sel_action_more"),
                )
            }
        }
    }
}

@Composable
private fun SelectionActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (enabled) Modifier.liquidGlassClickable(
                    pressedScale = 0.90f,
                    shape = RoundedCornerShape(22.dp),
                    onClick = onClick,
                ) else Modifier,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MoreMenuRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .liquidGlassClickable(
                pressedScale = 0.96f,
                shape = RoundedCornerShape(14.dp),
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AlbumPickerGlassDialog(
    initialMode: AlbumPickerAction,
    selectedCount: Int,
    onConfirm: (AlbumType, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val glass = LocalMonoGlass.current
    val (bg, rim, inks) = frostedChromeColors()
    val (primary, secondary) = inks
    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val cardShape = RoundedCornerShape(30.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .widthIn(max = 420.dp)
                .shadow(24.dp, cardShape)
                .clip(cardShape)
                .background(bg)
                .border(1.2.dp, rim, cardShape)
                .padding(20.dp),
        ) {
            Text(
                text = "${activeMode.label} $selectedCount item(s)",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = primary,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (glass.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                    .padding(4.dp),
            ) {
                AlbumPickerAction.entries.forEach { mode ->
                    val selected = activeMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .then(
                                if (selected) Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (glass.isDark) Color.White.copy(alpha = 0.24f) else Color.White)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                                else Modifier,
                            )
                            .liquidGlassClickable(
                                pressedScale = 0.94f,
                                shape = RoundedCornerShape(20.dp),
                                onClick = { activeMode = mode },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) primary else secondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(AlbumType.moveCopyTargets, key = { it.name }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .liquidGlassClickable(
                                pressedScale = 0.97f,
                                shape = RoundedCornerShape(16.dp),
                                onClick = { onConfirm(album, activeMode == AlbumPickerAction.MOVE) },
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = primary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = activeMode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = secondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f))
                    .border(1.dp, rim, RoundedCornerShape(24.dp))
                    .liquidGlassClickable(pressedScale = 0.96f, shape = RoundedCornerShape(24.dp), onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = primary,
                )
            }
        }
    }
}

@Composable
fun CreateOptionsGlassDialog(
    selectedPhotoCount: Int,
    onQuickEdit: () -> Unit,
    onCreateCollage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val glass = LocalMonoGlass.current
    val (bg, rim, inks) = frostedChromeColors()
    val (primary, secondary) = inks
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .widthIn(max = 380.dp)
                .shadow(22.dp, shape)
                .clip(shape)
                .background(bg)
                .border(1.2.dp, rim, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Create",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = primary,
            )
            Text(
                text = "$selectedPhotoCount photo(s) selected",
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
            )
            CreateOptionRow(
                icon = Icons.Rounded.Tune,
                title = "Quick Edit",
                subtitle = if (selectedPhotoCount == 1) "Filters, crop, rotate & adjustments" else "Edits the first selected photo",
                enabled = selectedPhotoCount >= 1,
                primary = primary,
                secondary = secondary,
                isDark = glass.isDark,
                onClick = onQuickEdit,
            )
            CreateOptionRow(
                icon = Icons.Rounded.GridView,
                title = "Photo Collage",
                subtitle = "Stitch 2–4 photos into a crisp square frame",
                enabled = selectedPhotoCount >= 2,
                primary = primary,
                secondary = secondary,
                isDark = glass.isDark,
                onClick = onCreateCollage,
            )
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f))
                    .border(1.dp, rim, RoundedCornerShape(24.dp))
                    .liquidGlassClickable(pressedScale = 0.96f, shape = RoundedCornerShape(24.dp), onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge, color = primary)
            }
        }
    }
}

@Composable
private fun CreateOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    primary: Color,
    secondary: Color,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val rowShape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clip(rowShape)
            .background(if (isDark) Color.White.copy(alpha = if (enabled) 0.12f else 0.05f) else Color.White.copy(alpha = if (enabled) 0.82f else 0.42f))
            .border(1.dp, Color.White.copy(alpha = if (isDark) 0.25f else 0.8f), rowShape)
            .then(
                if (enabled) Modifier.liquidGlassClickable(pressedScale = 0.96f, shape = rowShape, onClick = onClick)
                else Modifier,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) primary else secondary.copy(alpha = 0.45f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) primary else secondary.copy(alpha = 0.55f),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondary.copy(alpha = if (enabled) 1f else 0.5f),
            )
        }
    }
}

@Composable
fun PrivatePinKeypadDialog(
    mode: PinModalMode,
    errorMessage: String?,
    onSubmitPin: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    val glass = LocalMonoGlass.current
    val (bg, rim, inks) = frostedChromeColors()
    val (primary, secondary) = inks
    val scope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(0f) }

    val isSetup = mode == PinModalMode.SETUP_PRIVATE_MOVE || mode == PinModalMode.SETUP_PRIVATE_OPEN
    var firstPin by remember(mode) { mutableStateOf<String?>(null) }
    var entered by remember(mode) { mutableStateOf("") }
    var localError by remember(mode) { mutableStateOf<String?>(null) }

    val activeError = localError ?: errorMessage

    LaunchedEffect(activeError) {
        if (activeError != null) {
            for (delta in listOf(-26f, 26f, -18f, 18f, -8f, 0f)) {
                shakeOffset.animateTo(delta, spring(dampingRatio = 0.5f, stiffness = 900f))
            }
        }
    }

    val title = when {
        isSetup && firstPin == null -> "Set Private Space PIN"
        isSetup -> "Confirm your 4-digit PIN"
        else -> "Enter Private Space PIN"
    }
    val subtitle = when {
        activeError != null -> activeError
        isSetup -> "Your PIN is hashed and stored securely on this device."
        else -> "Unlock your hidden private vault"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shape = RoundedCornerShape(32.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 360.dp)
                .shadow(26.dp, shape)
                .clip(shape)
                .background(bg)
                .border(1.2.dp, rim, shape)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f))
                    .border(1.dp, rim, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = primary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (activeError != null) Color(0xFFD65A5A) else secondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))

            // 4-digit PIN dots with horizontal shake on wrong input
            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) primary else Color.Transparent)
                            .border(1.6.dp, if (filled) primary else secondary.copy(alpha = 0.65f), CircleShape),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "<"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        row.forEach { key ->
                            val keyShape = CircleShape
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(keyShape)
                                    .background(
                                        if (glass.isDark) Color.White.copy(alpha = 0.12f)
                                        else Color.White.copy(alpha = 0.86f),
                                    )
                                    .border(1.dp, rim, keyShape)
                                    .liquidGlassClickable(
                                        pressedScale = 0.88f,
                                        shape = keyShape,
                                        onClick = {
                                            localError = null
                                            when (key) {
                                                "C" -> entered = ""
                                                "<" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                                else -> if (entered.length < 4) {
                                                    val next = entered + key
                                                    entered = next
                                                    if (next.length == 4) {
                                                        if (isSetup && firstPin == null) {
                                                            firstPin = next
                                                            entered = ""
                                                        } else if (isSetup && firstPin != next) {
                                                            localError = "PINs didn't match. Start again."
                                                            firstPin = null
                                                            entered = ""
                                                        } else {
                                                            val ok = onSubmitPin(next)
                                                            if (!ok) {
                                                                entered = ""
                                                                scope.launch {
                                                                    for (d in listOf(-26f, 26f, -14f, 14f, 0f)) {
                                                                        shakeOffset.animateTo(d, spring(dampingRatio = 0.5f, stiffness = 900f))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                when (key) {
                                    "<" -> Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "Backspace",
                                        tint = primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    "C" -> Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = secondary,
                                    )
                                    else -> Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = secondary,
                )
            }
        }
    }
}
