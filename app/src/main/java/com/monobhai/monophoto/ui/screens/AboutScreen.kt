package com.monobhai.monophoto.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.PermissionStatus
import com.monobhai.monophoto.ui.theme.CardStyle
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.GlassIconButton
import com.monobhai.monophoto.ui.theme.LiquidGlassBackdrop
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.MonoGlassSettings
import com.monobhai.monophoto.ui.theme.ThemeMode
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import com.monobhai.monophoto.ui.theme.originVerticalRubberBand

@Composable
fun AboutScreen(
    glassSettings: MonoGlassSettings,
    permissionStatus: PermissionStatus,
    onSelectTheme: (ThemeMode) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenAbout: () -> Unit,
    onManagePermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val markPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_mono_photo_gallery) else null

    LiquidGlassBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Photo Settings Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button"),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                    )
                }
            }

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
                // SECTION 1: Appearance & Glass (pure neutral frosted surfaces & sliders)
                SectionLabel(stringResource(R.string.settings_section_appearance))
                GlassCard(
                    shape = RoundedCornerShape(28.dp),
                    strong = true,
                    elevation = 12.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = onPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OptionPill(
                                label = stringResource(R.string.settings_theme_system),
                                icon = Icons.Rounded.BrightnessAuto,
                                selected = glassSettings.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                                modifier = Modifier.weight(1f).testTag("theme_mode_system"),
                            )
                            OptionPill(
                                label = stringResource(R.string.settings_theme_light),
                                icon = Icons.Rounded.LightMode,
                                selected = glassSettings.themeMode == ThemeMode.LIGHT,
                                onClick = { onSelectTheme(ThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f).testTag("theme_mode_light"),
                            )
                            OptionPill(
                                label = stringResource(R.string.settings_theme_dark),
                                icon = Icons.Rounded.DarkMode,
                                selected = glassSettings.themeMode == ThemeMode.DARK,
                                onClick = { onSelectTheme(ThemeMode.DARK) },
                                modifier = Modifier.weight(1f).testTag("theme_mode_dark"),
                            )
                        }
                    }
                }

                // SECTION 2: Grid & Display
                SectionLabel(stringResource(R.string.settings_section_grid))
                GlassCard(
                    shape = RoundedCornerShape(28.dp),
                    strong = false,
                    elevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_grid_size),
                            style = MaterialTheme.typography.titleSmall,
                            color = onPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(3, 4, 5).forEach { cols ->
                                OptionPill(
                                    label = "$cols Col",
                                    icon = Icons.Rounded.GridView,
                                    selected = glassSettings.gridColumns == cols,
                                    onClick = { onGridColumnsChange(cols) },
                                    modifier = Modifier.weight(1f).testTag("grid_col_$cols"),
                                )
                            }
                        }
                    }
                }

                // Media Permissions quick card
                val permLabel = when (permissionStatus) {
                    PermissionStatus.FULL_ACCESS -> "Full photo & video access granted"
                    PermissionStatus.PARTIAL_ACCESS -> "Partial access (selected photos)"
                    PermissionStatus.DENIED -> "Photo & video access not granted"
                }
                GlassCard(
                    shape = RoundedCornerShape(24.dp),
                    onClick = {
                        if (permissionStatus == PermissionStatus.DENIED) onOpenSettings() else onManagePermissions()
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .monoGlassSurface(shape = CircleShape, active = true, elevation = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = onPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.about_permissions),
                                style = MaterialTheme.typography.titleSmall,
                                color = onPrimary,
                            )
                            Text(
                                text = permLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = onSecondary,
                            )
                        }
                        Text(
                            text = stringResource(R.string.action_manage_access),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = onPrimary,
                        )
                    }
                }

                // SECTION 3: About & App Info (minimal clickable rows)
                SectionLabel(stringResource(R.string.settings_section_about))
                GlassCard(
                    modifier = Modifier.testTag("settings_app_info_row"),
                    shape = RoundedCornerShape(24.dp),
                    onClick = onOpenAppInfo,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .monoGlassSurface(
                                    shape = CircleShape,
                                    active = true,
                                    elevation = 4.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = onPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_info_settings_row_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = onPrimary,
                            )
                            Text(
                                text = stringResource(R.string.app_info_settings_row_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = onSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = onSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                GlassCard(
                    modifier = Modifier.testTag("settings_about_row"),
                    shape = RoundedCornerShape(24.dp),
                    onClick = onOpenAbout,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = 1.dp,
                                    color = glass.rimHighlight.copy(alpha = if (glass.isDark) 0.45f else 0.78f),
                                    shape = RoundedCornerShape(14.dp),
                                ),
                        ) {
                            AsyncImage(
                                model = R.drawable.ic_mono_photo_gallery,
                                contentDescription = stringResource(R.string.app_name),
                                placeholder = markPreview,
                                error = markPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.about_settings_row_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = onPrimary,
                            )
                            Text(
                                text = stringResource(R.string.about_settings_row_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = onSecondary,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = onSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = LocalMonoGlass.current.textPrimary,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp),
    )
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current
    val isDarkSurface = glass.isDark || settings.cardStyle == CardStyle.FROSTED_DARK
    val onSecondary = glassOnSurfaceSecondary()
    val activeContentColor = if (isDarkSurface) Color(0xFFF8FAFC) else Color(0xFF0C1017)
    val inactiveContentColor = if (isDarkSurface) onSecondary.copy(alpha = 0.90f) else Color(0xFF1D2430)

    val pillShape = RoundedCornerShape(16.dp)
    val pillSurfaceModifier = if (selected) {
        Modifier.monoGlassSurface(
            shape = pillShape,
            active = true,
            elevation = 10.dp,
            borderWidth = 1.25.dp,
        )
    } else {
        Modifier
            .clip(pillShape)
            .background(
                if (isDarkSurface) Color.White.copy(alpha = 0.08f)
                else Color(0xFF161E2B).copy(alpha = 0.12f),
            )
            .border(
                width = 0.75.dp,
                color = if (isDarkSurface) Color.White.copy(alpha = 0.16f)
                else Color.White.copy(alpha = 0.34f),
                shape = pillShape,
            )
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(pillSurfaceModifier)
            .liquidGlassClickable(
                pressedScale = 0.93f,
                shape = pillShape,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeContentColor else inactiveContentColor,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (selected) activeContentColor else inactiveContentColor,
            maxLines = 1,
        )
    }
}
