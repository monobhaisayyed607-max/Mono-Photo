package com.monobhai.monophoto.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.monobhai.monophoto.R
import com.monobhai.monophoto.ui.components.CloudSyncIndicatorBadge
import com.monobhai.monophoto.ui.components.CloudSyncStatus
import com.monobhai.monophoto.ui.components.CloudSyncStatusCard
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.GlassSecondaryButton
import com.monobhai.monophoto.ui.theme.LiquidGlassBackdrop
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.MonoAccentButton
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

private const val URL_MONO_MOBILE_REPAIR = "https://apkpure.com/p/com.monosayyed.mobilerepair"
private const val URL_MONO_AI_CHAT = "https://github.com/monobhaisayyed607-max/Mono-AI-Chat/releases/tag/v1.0.0.0"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutMonoPhotoScreen(
    showUpdatesDialog: Boolean,
    onCheckUpdates: () -> Unit,
    onDismissUpdatesDialog: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus(),
    localMediaCount: Int = 0,
    onToggleCloudSync: (Boolean) -> Unit = {},
    onRefreshCloudSync: () -> Unit = {},
) {
    BackHandler {
        if (showUpdatesDialog) onDismissUpdatesDialog() else onBack()
    }

    val context = LocalContext.current
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val iconPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_mono_photo_gallery) else null

    fun openExternalLink(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.about_link_error), Toast.LENGTH_SHORT).show()
        }
    }

    LiquidGlassBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Floating Frosted Glass Header Bar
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
                        modifier = Modifier.testTag("about_back_button"),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.about_screen_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = onPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Scrollable centered content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .weight(1f)
                    .originVerticalRubberBand()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 2. Hero App Card (Centered Glass Card)
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_hero_card"),
                    shape = RoundedCornerShape(30.dp),
                    strong = true,
                    elevation = 14.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Centered App Icon with subtle 3D shadow and specular white rim
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.50f else 0.22f),
                                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.20f),
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = 1.25.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            glass.rimHighlight.copy(alpha = if (glass.isDark) 0.72f else 0.95f),
                                            Color.White.copy(alpha = 0.22f),
                                            glass.rimHighlight.copy(alpha = if (glass.isDark) 0.40f else 0.65f),
                                        ),
                                    ),
                                    shape = RoundedCornerShape(24.dp),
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

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.about_hero_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = onPrimary,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(10.dp))

                        // Sleek translucent glass pill badges
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .monoGlassSurface(
                                        shape = RoundedCornerShape(50),
                                        active = true,
                                        elevation = 4.dp,
                                        borderWidth = 1.dp,
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("about_version_badge"),
                            ) {
                                Text(
                                    text = stringResource(R.string.about_hero_version_badge),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = onPrimary,
                                )
                            }
                            CloudSyncIndicatorBadge(
                                status = cloudSyncStatus,
                                modifier = Modifier.testTag("about_cloud_sync_badge"),
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.about_hero_description),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                lineHeight = 22.sp,
                            ),
                            color = onSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // 3. Developer & Details Glass Card
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_details_card"),
                    shape = RoundedCornerShape(28.dp),
                    strong = false,
                    elevation = 10.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val dividerColor = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.14f else 0.30f)

                        AboutDetailRow(
                            icon = Icons.Rounded.Person,
                            label = stringResource(R.string.about_detail_developer_label),
                            value = stringResource(R.string.about_detail_developer_value),
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        AboutDetailRow(
                            icon = Icons.Rounded.LocationOn,
                            label = stringResource(R.string.about_detail_location_label),
                            value = stringResource(R.string.about_detail_location_value),
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        AboutDetailRow(
                            icon = Icons.Rounded.Smartphone,
                            label = stringResource(R.string.about_detail_specialty_label),
                            value = stringResource(R.string.about_detail_specialty_value),
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        AboutDetailRow(
                            icon = Icons.Rounded.AutoAwesome,
                            label = stringResource(R.string.about_detail_ai_label),
                            value = stringResource(R.string.about_detail_ai_value),
                        )
                        HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                        AboutDetailRow(
                            icon = Icons.Rounded.Code,
                            label = stringResource(R.string.about_detail_package_label),
                            value = stringResource(R.string.app_package_name),
                        )
                    }
                }

                // 4. Optional Cloud Sync Status Section
                Text(
                    text = stringResource(R.string.cloud_sync_section_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = 4.dp),
                )

                CloudSyncStatusCard(
                    status = cloudSyncStatus,
                    localMediaCount = localMediaCount,
                    onToggleOptIn = onToggleCloudSync,
                    onRefresh = onRefreshCloudSync,
                    modifier = Modifier.testTag("about_cloud_sync_card"),
                )

                // 5. Related Apps Section
                Text(
                    text = stringResource(R.string.about_section_related),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, top = 4.dp),
                )

                // Mono Mobile Repair card (with blue wrench icon badge + verified checkmark)
                RelatedAppCard(
                    title = stringResource(R.string.about_related_repair_title),
                    metaLine = stringResource(R.string.about_related_repair_meta),
                    byline = stringResource(R.string.about_related_repair_byline),
                    icon = Icons.Rounded.Build,
                    showVerifiedBadge = true,
                    useBlueBadge = true,
                    onClick = { openExternalLink(URL_MONO_MOBILE_REPAIR) },
                    modifier = Modifier.testTag("about_related_repair_card"),
                )

                // Mono AI Chat card
                RelatedAppCard(
                    title = stringResource(R.string.about_related_chat_title),
                    metaLine = stringResource(R.string.about_related_chat_meta),
                    byline = stringResource(R.string.about_related_chat_byline),
                    icon = Icons.Rounded.AutoAwesome,
                    showVerifiedBadge = false,
                    useBlueBadge = false,
                    onClick = { openExternalLink(URL_MONO_AI_CHAT) },
                    modifier = Modifier.testTag("about_related_chat_card"),
                )

                // Subtle Check for Updates glass button preserving update-check dialog
                Spacer(Modifier.height(2.dp))
                GlassSecondaryButton(
                    label = stringResource(R.string.about_check_updates),
                    icon = Icons.Rounded.SystemUpdate,
                    onClick = onCheckUpdates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_check_updates_button"),
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // "You're Up to Date" pure frosted glass dialog with OriginOS spring bounce-in
    if (showUpdatesDialog) {
        val dialogScale = remember { Animatable(0.84f) }
        val dialogAlpha = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            dialogAlpha.snapTo(1f)
            dialogScale.animateTo(1f, OriginSpringFloat)
        }
        Dialog(onDismissRequest = onDismissUpdatesDialog) {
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
                            .size(58.dp)
                            .monoGlassSurface(shape = CircleShape, active = true, elevation = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = onPrimary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.about_up_to_date_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = onPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_up_to_date_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    MonoAccentButton(
                        label = stringResource(R.string.action_ok),
                        onClick = onDismissUpdatesDialog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("updates_dialog_ok"),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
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
                    active = true,
                    elevation = 4.dp,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                ),
                color = onSecondary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                ),
                color = onPrimary,
            )
        }
    }
}

@Composable
private fun RelatedAppCard(
    title: String,
    metaLine: String,
    byline: String,
    icon: ImageVector,
    showVerifiedBadge: Boolean,
    useBlueBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val verifiedTint = if (glass.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        strong = false,
        elevation = 10.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (useBlueBadge) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF3B82F6).copy(alpha = if (glass.isDark) 0.34f else 0.22f),
                                    Color(0xFF1D4ED8).copy(alpha = if (glass.isDark) 0.24f else 0.14f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = Color(0xFF60A5FA).copy(alpha = if (glass.isDark) 0.55f else 0.65f),
                            shape = RoundedCornerShape(16.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (glass.isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
                        modifier = Modifier.size(22.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .monoGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            active = true,
                            elevation = 4.dp,
                            borderWidth = 0.9.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = onPrimary,
                    )
                    if (showVerifiedBadge) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = stringResource(R.string.about_verified_badge),
                            tint = verifiedTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = onSecondary.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                    ),
                    color = onPrimary.copy(alpha = 0.86f),
                )

                Spacer(Modifier.height(3.dp))

                Text(
                    text = byline,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 17.sp,
                    ),
                    color = onSecondary,
                )
            }
        }
    }
}
