package com.monobhai.monophoto.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.monobhai.monophoto.R
import com.monobhai.monophoto.ui.StorageStats
import com.monobhai.monophoto.ui.components.CloudSyncIndicatorBadge
import com.monobhai.monophoto.ui.components.CloudSyncStatus
import com.monobhai.monophoto.ui.components.CloudSyncStatusCard
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.LiquidGlassBackdrop
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand
import java.util.Locale

@Composable
fun AppInfoStorageScreen(
    storageStats: StorageStats,
    onClearCache: () -> Unit,
    onClearData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    localMediaCount: Int = 0,
    onToggleCloudSync: (Boolean) -> Unit = {},
    onRefreshCloudSync: () -> Unit = {},
) {
    var showClearDataDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (showClearDataDialog) showClearDataDialog = false else onBack()
    }

    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val iconPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_mono_photo_gallery) else null
    val calculatingText = stringResource(R.string.app_info_calculating)

    fun formatValue(bytes: Long): String =
        if (storageStats.isLoading) calculatingText else formatStorageBytes(bytes)

    LiquidGlassBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Floating Frosted Glass Header Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .monoGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            strong = true,
                            elevation = 10.dp,
                            borderWidth = 1.dp,
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onBack,
                        modifier = Modifier.testTag("app_info_back_button"),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.app_info_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = onPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Scrollable Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .weight(1f)
                    .originVerticalRubberBand()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 2. App Identity Glass Card
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_info_identity_card"),
                    shape = RoundedCornerShape(28.dp),
                    strong = true,
                    elevation = 12.dp,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(18.dp),
                                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.18f),
                                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.40f else 0.16f),
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = 1.2.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            glass.rimHighlight.copy(alpha = if (glass.isDark) 0.68f else 0.92f),
                                            Color.White.copy(alpha = 0.24f),
                                            glass.rimHighlight.copy(alpha = if (glass.isDark) 0.36f else 0.60f),
                                        ),
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                ),
                        ) {
                            AsyncImage(
                                model = R.drawable.ic_mono_photo_gallery,
                                contentDescription = stringResource(R.string.app_name),
                                placeholder = iconPreview,
                                error = iconPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                ),
                                color = onPrimary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.app_info_version_line),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = onSecondary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.app_package_name),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = onSecondary.copy(alpha = 0.84f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("app_info_package_name"),
                            )
                            Spacer(Modifier.height(8.dp))
                            CloudSyncIndicatorBadge(
                                status = cloudSyncStatus,
                                modifier = Modifier.testTag("app_info_cloud_sync_badge"),
                            )
                        }
                    }
                }

                // 3. Storage Usage Glass Card
                Text(
                    text = stringResource(R.string.app_info_section_storage),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                )

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_info_storage_card"),
                    shape = RoundedCornerShape(28.dp),
                    strong = false,
                    elevation = 10.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        // Subtle pure-neutral segmented glass usage bar
                        StorageProportionBar(
                            appBytes = storageStats.appBytes,
                            dataBytes = storageStats.dataBytes,
                            cacheBytes = storageStats.cacheBytes,
                            isLoading = storageStats.isLoading,
                        )
                        Spacer(Modifier.height(10.dp))

                        val dividerColor = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.14f else 0.30f)

                        StorageStatRow(
                            icon = Icons.Rounded.Storage,
                            label = stringResource(R.string.app_info_total),
                            value = formatValue(storageStats.totalBytes),
                            emphasize = true,
                            valueTestTag = "storage_total_value",
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        StorageStatRow(
                            icon = Icons.Rounded.Apps,
                            label = stringResource(R.string.app_info_apps),
                            value = formatValue(storageStats.appBytes),
                            valueTestTag = "storage_apps_value",
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        StorageStatRow(
                            icon = Icons.Rounded.FolderOpen,
                            label = stringResource(R.string.app_info_data),
                            value = formatValue(storageStats.dataBytes),
                            valueTestTag = "storage_data_value",
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        StorageStatRow(
                            icon = Icons.Rounded.Cached,
                            label = stringResource(R.string.app_info_cache),
                            value = formatValue(storageStats.cacheBytes),
                            valueTestTag = "storage_cache_value",
                        )
                    }
                }

                // 4. Optional Cloud Sync Status Card
                Text(
                    text = stringResource(R.string.cloud_sync_section_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                    modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                )

                CloudSyncStatusCard(
                    status = cloudSyncStatus,
                    localMediaCount = localMediaCount,
                    onToggleOptIn = onToggleCloudSync,
                    onRefresh = onRefreshCloudSync,
                    modifier = Modifier.testTag("app_info_cloud_sync_card"),
                )

                Spacer(Modifier.height(12.dp))
            }

            // 4. Bottom Action Bar (Two side-by-side glass pill buttons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ActionPillButton(
                    label = stringResource(R.string.app_info_clear_data),
                    icon = Icons.Rounded.DeleteOutline,
                    emphasized = false,
                    onClick = { showClearDataDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_info_clear_data_button"),
                )
                ActionPillButton(
                    label = stringResource(R.string.app_info_clear_cache),
                    icon = Icons.Rounded.CleaningServices,
                    emphasized = true,
                    onClick = onClearCache,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_info_clear_cache_button"),
                )
            }
        }
    }

    // Confirmation dialog before clearing local app data
    if (showClearDataDialog) {
        val dialogScale = remember { Animatable(0.84f) }
        val dialogAlpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            dialogAlpha.snapTo(1f)
            dialogScale.animateTo(1f, OriginSpringFloat)
        }
        Dialog(onDismissRequest = { showClearDataDialog = false }) {
            GlassCard(
                modifier = Modifier.graphicsLayer {
                    scaleX = dialogScale.value
                    scaleY = dialogScale.value
                    alpha = dialogAlpha.value
                },
                shape = RoundedCornerShape(28.dp),
                strong = true,
                elevation = 20.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .monoGlassSurface(shape = CircleShape, active = true, elevation = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = onPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.app_info_clear_data_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = onPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.app_info_clear_data_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ActionPillButton(
                            label = stringResource(R.string.action_cancel),
                            icon = null,
                            emphasized = false,
                            onClick = { showClearDataDialog = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clear_data_cancel_button"),
                        )
                        ActionPillButton(
                            label = stringResource(R.string.app_info_clear_data),
                            icon = null,
                            emphasized = true,
                            onClick = {
                                showClearDataDialog = false
                                onClearData()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("clear_data_confirm_button"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageProportionBar(
    appBytes: Long,
    dataBytes: Long,
    cacheBytes: Long,
    isLoading: Boolean,
) {
    val glass = LocalMonoGlass.current
    val total = (appBytes + dataBytes + cacheBytes).coerceAtLeast(1L).toFloat()
    val appFrac by animateFloatAsState(
        targetValue = if (isLoading) 0.55f else (appBytes / total).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
        label = "app_fraction",
    )
    val dataFrac by animateFloatAsState(
        targetValue = if (isLoading) 0.15f else (dataBytes / total).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
        label = "data_fraction",
    )
    val cacheFrac by animateFloatAsState(
        targetValue = if (isLoading) 0.10f else (cacheBytes / total).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 300f),
        label = "cache_fraction",
    )

    val trackShape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(trackShape)
            .background(
                if (glass.isDark) Color.White.copy(alpha = 0.10f)
                else Color(0xFF161E2B).copy(alpha = 0.10f),
            )
            .border(
                width = 0.75.dp,
                color = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.24f else 0.52f),
                shape = trackShape,
            ),
    ) {
        if (appFrac > 0.005f) {
            Box(
                modifier = Modifier
                    .weight(appFrac)
                    .fillMaxHeight()
                    .background(if (glass.isDark) Color(0xFFE6ECF5) else Color(0xFF1E2634)),
            )
        }
        if (dataFrac > 0.005f) {
            Box(
                modifier = Modifier
                    .weight(dataFrac)
                    .fillMaxHeight()
                    .background(if (glass.isDark) Color(0xFF9AA8BE) else Color(0xFF5D6A80)),
            )
        }
        if (cacheFrac > 0.005f) {
            Box(
                modifier = Modifier
                    .weight(cacheFrac)
                    .fillMaxHeight()
                    .background(if (glass.isDark) Color(0xFF637188) else Color(0xFFA2AEBF)),
            )
        }
        val remainder = (1f - appFrac - dataFrac - cacheFrac).coerceAtLeast(0f)
        if (remainder > 0.005f) {
            Spacer(Modifier.weight(remainder))
        }
    }
}

@Composable
private fun StorageStatRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueTestTag: String,
    emphasize: Boolean = false,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .monoGlassSurface(
                    shape = CircleShape,
                    active = emphasize,
                    elevation = if (emphasize) 6.dp else 3.dp,
                    borderWidth = 0.85.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = onPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (emphasize) onPrimary else onSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = onPrimary,
            modifier = Modifier.testTag(valueTestTag),
        )
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: ImageVector?,
    emphasized: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val pillShape = RoundedCornerShape(50)

    val contentColor = if (emphasized) {
        if (glass.isDark) Color(0xFFF8FAFC) else Color(0xFF0C1017)
    } else {
        onPrimary
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .monoGlassSurface(
                shape = pillShape,
                active = emphasized,
                strong = emphasized,
                elevation = if (emphasized) 10.dp else 6.dp,
                borderWidth = if (emphasized) 1.25.dp else 0.95.dp,
            )
            .liquidGlassClickable(
                pressedScale = 0.95f,
                shape = pillShape,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatStorageBytes(bytes: Long): String {
    if (bytes <= 0L) return "0.00 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes < 1024L -> String.format(Locale.US, "%.2f B", bytes.toDouble())
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.2f KB", bytes / kb)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / mb)
        else -> String.format(Locale.US, "%.2f GB", bytes / gb)
    }
}
