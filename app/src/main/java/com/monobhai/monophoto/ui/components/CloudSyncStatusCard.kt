package com.monobhai.monophoto.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import java.text.DateFormat
import java.util.Date

enum class CloudSyncMode {
    LOCAL_ONLY,
    CLOUD_READY,
    OFFLINE,
    LOCAL_FALLBACK,
}

data class CloudSyncStatus(
    val isOptInEnabled: Boolean = false,
    val isFirebaseReady: Boolean = false,
    val isNetworkConnected: Boolean = false,
    val isChecking: Boolean = false,
    val lastCheckedAtMillis: Long = 0L,
) {
    val mode: CloudSyncMode
        get() = when {
            !isOptInEnabled -> CloudSyncMode.LOCAL_ONLY
            !isFirebaseReady -> CloudSyncMode.LOCAL_FALLBACK
            !isNetworkConnected -> CloudSyncMode.OFFLINE
            else -> CloudSyncMode.CLOUD_READY
        }
}

private data class CloudSyncVisuals(
    val labelRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val dotColor: Color,
)

@Composable
private fun rememberCloudSyncVisuals(mode: CloudSyncMode): CloudSyncVisuals {
    val glass = LocalMonoGlass.current
    return remember(mode, glass.isDark) {
        when (mode) {
            CloudSyncMode.LOCAL_ONLY -> CloudSyncVisuals(
                labelRes = R.string.cloud_sync_badge_local,
                descRes = R.string.cloud_sync_desc_local,
                icon = Icons.Rounded.Smartphone,
                dotColor = if (glass.isDark) Color(0xFFB6C2D4) else Color(0xFF5D6A80),
            )
            CloudSyncMode.CLOUD_READY -> CloudSyncVisuals(
                labelRes = R.string.cloud_sync_badge_cloud_ready,
                descRes = R.string.cloud_sync_desc_cloud_ready,
                icon = Icons.Rounded.CloudDone,
                dotColor = if (glass.isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
            )
            CloudSyncMode.OFFLINE -> CloudSyncVisuals(
                labelRes = R.string.cloud_sync_badge_offline,
                descRes = R.string.cloud_sync_desc_offline,
                icon = Icons.Rounded.CloudOff,
                dotColor = if (glass.isDark) Color(0xFFFCD34D) else Color(0xFFD97706),
            )
            CloudSyncMode.LOCAL_FALLBACK -> CloudSyncVisuals(
                labelRes = R.string.cloud_sync_badge_fallback,
                descRes = R.string.cloud_sync_desc_fallback,
                icon = Icons.Rounded.CloudQueue,
                dotColor = if (glass.isDark) Color(0xFF93C5FD) else Color(0xFF2563EB),
            )
        }
    }
}

@Composable
fun CloudSyncIndicatorBadge(
    status: CloudSyncStatus,
    modifier: Modifier = Modifier,
) {
    val onPrimary = glassOnSurfacePrimary()
    val visuals = rememberCloudSyncVisuals(status.mode)
    val label = stringResource(visuals.labelRes)
    val badgeCd = stringResource(R.string.cloud_sync_badge_cd, label)

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = badgeCd }
            .monoGlassSurface(
                shape = RoundedCornerShape(50),
                active = status.mode == CloudSyncMode.CLOUD_READY,
                elevation = 4.dp,
                borderWidth = 0.9.dp,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(visuals.dotColor),
        )
        Icon(
            imageVector = visuals.icon,
            contentDescription = null,
            tint = onPrimary.copy(alpha = 0.92f),
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
            ),
            color = onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CloudSyncStatusCard(
    status: CloudSyncStatus,
    localMediaCount: Int,
    onToggleOptIn: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val visuals = rememberCloudSyncVisuals(status.mode)
    val dividerColor = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.14f else 0.30f)

    val libraryValue = if (localMediaCount == 1) {
        stringResource(R.string.cloud_sync_value_local_one)
    } else {
        stringResource(R.string.cloud_sync_value_local_items, localMediaCount)
    }
    val networkValue = if (status.isNetworkConnected) {
        stringResource(R.string.cloud_sync_value_connected)
    } else {
        stringResource(R.string.cloud_sync_value_offline)
    }
    val serviceValue = if (status.isFirebaseReady) {
        stringResource(R.string.cloud_sync_value_ready)
    } else {
        stringResource(R.string.cloud_sync_value_unconfigured)
    }
    val neverText = stringResource(R.string.cloud_sync_value_never)
    val lastCheckedValue = remember(status.lastCheckedAtMillis, neverText) {
        if (status.lastCheckedAtMillis <= 0L) {
            neverText
        } else {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(status.lastCheckedAtMillis))
        }
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_sync_status_card"),
        shape = RoundedCornerShape(28.dp),
        strong = false,
        elevation = 10.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row with glass cloud icon, title, and live status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .monoGlassSurface(
                            shape = CircleShape,
                            active = status.mode == CloudSyncMode.CLOUD_READY,
                            elevation = 5.dp,
                            borderWidth = 0.9.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = visuals.icon,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_sync_card_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    CloudSyncIndicatorBadge(
                        status = status,
                        modifier = Modifier.testTag("cloud_sync_card_badge"),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(visuals.descRes),
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = onSecondary,
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

            // Optional toggle row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_sync_toggle_title),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = onPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.cloud_sync_toggle_desc),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = onSecondary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = status.isOptInEnabled,
                    onCheckedChange = onToggleOptIn,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = if (glass.isDark) Color(0xFF0F141C) else Color(0xFFFFFFFF),
                        checkedTrackColor = if (glass.isDark) Color(0xFFE6ECF5) else Color(0xFF1E2634),
                        checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = onSecondary,
                        uncheckedTrackColor = if (glass.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF161E2B).copy(alpha = 0.12f),
                        uncheckedBorderColor = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.28f else 0.48f),
                    ),
                    modifier = Modifier.testTag("cloud_sync_toggle_switch"),
                )
            }

            HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
            Spacer(Modifier.height(6.dp))

            // Real device & app status rows
            CloudSyncDetailRow(
                label = stringResource(R.string.cloud_sync_row_library),
                value = libraryValue,
                valueTestTag = "cloud_sync_library_value",
            )
            CloudSyncDetailRow(
                label = stringResource(R.string.cloud_sync_row_network),
                value = networkValue,
                valueTestTag = "cloud_sync_network_value",
            )
            CloudSyncDetailRow(
                label = stringResource(R.string.cloud_sync_row_service),
                value = serviceValue,
                valueTestTag = "cloud_sync_service_value",
            )
            CloudSyncDetailRow(
                label = stringResource(R.string.cloud_sync_row_checked),
                value = lastCheckedValue,
                valueTestTag = "cloud_sync_checked_value",
            )

            // Honest inline note when opted in
            AnimatedVisibility(
                visible = status.isOptInEnabled,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (glass.isDark) Color.White.copy(alpha = 0.06f)
                            else Color(0xFF161E2B).copy(alpha = 0.05f),
                        )
                        .border(
                            width = 0.75.dp,
                            color = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.20f else 0.42f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = onSecondary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.cloud_sync_honest_note),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = onSecondary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Refresh Status glass pill button
            val pillShape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .monoGlassSurface(
                        shape = pillShape,
                        active = false,
                        strong = false,
                        elevation = 5.dp,
                        borderWidth = 0.95.dp,
                    )
                    .liquidGlassClickable(
                        pressedScale = 0.96f,
                        shape = pillShape,
                        onClick = { if (!status.isChecking) onRefresh() },
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("cloud_sync_refresh_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (status.isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = onPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (status.isChecking) R.string.cloud_sync_refreshing
                        else R.string.cloud_sync_refresh,
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CloudSyncDetailRow(
    label: String,
    value: String,
    valueTestTag: String,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = onSecondary,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(valueTestTag),
        )
    }
}
