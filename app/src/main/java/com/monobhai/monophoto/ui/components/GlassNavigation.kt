package com.monobhai.monophoto.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.monobhai.monophoto.R
import com.monobhai.monophoto.data.MainTab
import com.monobhai.monophoto.ui.theme.GlassCard
import com.monobhai.monophoto.ui.theme.LiquidGlassPressSpring
import com.monobhai.monophoto.ui.theme.LocalGlassSettings
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import com.monobhai.monophoto.ui.theme.OriginSpringColor
import com.monobhai.monophoto.ui.theme.OriginSpringDp
import com.monobhai.monophoto.ui.theme.OriginSpringFloat
import com.monobhai.monophoto.ui.theme.dynamicGlassSheen
import com.monobhai.monophoto.ui.theme.glassOnSurfacePrimary
import com.monobhai.monophoto.ui.theme.glassOnSurfaceSecondary
import com.monobhai.monophoto.ui.theme.glowOnTouchOverlay
import com.monobhai.monophoto.ui.theme.liquidGlassClickable
import com.monobhai.monophoto.ui.theme.monoGlassSurface
import androidx.compose.ui.unit.Dp

private val DockIndicatorDpSpring = spring<Dp>(
    dampingRatio = 0.68f,
    stiffness = 360f,
)
private val DockCollapseDpSpring = spring<Dp>(
    dampingRatio = 0.72f,
    stiffness = 340f,
)
private val DockCollapseFloatSpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 340f,
)

private data class NavItemSpec(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NavItemSpec(MainTab.PHOTOS, R.string.tab_photos, Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary),
    NavItemSpec(MainTab.ALBUMS, R.string.tab_albums, Icons.Filled.PhotoAlbum, Icons.Outlined.PhotoAlbum),
    NavItemSpec(MainTab.SEARCH, R.string.tab_search, Icons.Filled.Search, Icons.Outlined.Search),
    NavItemSpec(MainTab.FAVORITES, R.string.tab_favorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
)

@Composable
fun MonoFloatingTopBar(
    onMenuClick: () -> Unit,
    onBrandClick: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectClick: (() -> Unit)? = null,
) {
    val glass = LocalMonoGlass.current
    val onPrimary = glassOnSurfacePrimary()
    val brandInteraction = remember { MutableInteractionSource() }
    val brandPressed by brandInteraction.collectIsPressedAsState()
    val brandScale by animateFloatAsState(
        targetValue = if (brandPressed) 0.96f else 1f,
        animationSpec = LiquidGlassPressSpring,
        label = "brand_press_scale",
    )

    // Single lightweight 120Hz shimmer transition shared by the app icon and 2027 glass badge
    val infiniteTransition = rememberInfiniteTransition(label = "mono_brand_shimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mono_brand_shimmer_phase",
    )

    val titleStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .height(60.dp)
                .monoGlassSurface(
                    shape = RoundedCornerShape(30.dp),
                    pill = true,
                    elevation = 16.dp,
                    borderWidth = 1.dp,
                    showSheen = true,
                )
                .dynamicGlassSheen(
                    shape = RoundedCornerShape(30.dp),
                    intensity = 0.95f,
                )
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderPillIcon(
                icon = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.action_menu),
                tint = onPrimary,
                onClick = onMenuClick,
                modifier = Modifier.testTag("top_menu_button"),
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .graphicsLayer {
                        scaleX = brandScale
                        scaleY = brandScale
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .glowOnTouchOverlay(shape = RoundedCornerShape(24.dp), showRimBoost = true)
                    .clickable(
                        interactionSource = brandInteraction,
                        indication = ripple(
                            bounded = true,
                            color = if (glass.isDark) glass.glowTint.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
                        ),
                        role = Role.Button,
                        onClick = onBrandClick,
                    )
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonoAnimatedGlassLogo(
                    pressed = brandPressed,
                    shimmerPhase = shimmerPhase,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = titleStyle,
                    color = onPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(5.dp))
                NewYear2027GlassPill(shimmerPhase = shimmerPhase)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onSelectClick != null) {
                    HeaderPillIcon(
                        icon = Icons.Outlined.CheckCircle,
                        contentDescription = "Select items",
                        tint = onPrimary,
                        onClick = onSelectClick,
                        modifier = Modifier.testTag("top_select_button"),
                    )
                }
                HeaderPillIcon(
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.tab_search),
                    tint = onPrimary,
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("top_search_button"),
                )
                HeaderPillIcon(
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.action_about),
                    tint = onPrimary,
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("top_settings_button"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.brand_tagline),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.15.sp,
            ),
            color = if (glass.isDark) Color(0xFFE6ECF5) else Color(0xFF1E2634),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("brand_tagline_text"),
        )
    }
}

/**
 * Compact New Year "2027" 3D Liquid Glass pill badge with crisp rim and gentle diagonal shimmer.
 */
@Composable
private fun NewYear2027GlassPill(
    shimmerPhase: Float,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val pillShape = RoundedCornerShape(50)
    val textColor = if (glass.isDark) Color(0xFFF3F6FC) else Color(0xFF161D29)

    Box(
        modifier = modifier
            .shadow(
                elevation = 3.dp,
                shape = pillShape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor,
            )
            .clip(pillShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (glass.isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.10f),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color(0xFFE3EAF4).copy(alpha = 0.38f),
                        )
                    },
                ),
            )
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (glass.isDark) Color(0xFFF3E4BA).copy(alpha = 0.72f) else Color(0xFFFBF3DD).copy(alpha = 0.96f),
                        glass.rimMid.copy(alpha = if (glass.isDark) 0.36f else 0.56f),
                        glass.rimSubtle,
                    ),
                ),
                shape = pillShape,
            )
            .testTag("brand_2027_pill"),
        contentAlignment = Alignment.Center,
    ) {
        // Soft, slow diagonal silver-gold specular shimmer confined strictly behind the crisp text
        Canvas(modifier = Modifier.matchParentSize()) {
            if (shimmerPhase <= 0.42f) {
                val t = shimmerPhase / 0.42f
                val band = size.width * 0.68f
                val startX = -band + (size.width + band * 2.2f) * t
                val goldTint = if (glass.isDark) Color(0xFFEBD39A) else Color(0xFFF0D58C)
                val silverTint = if (glass.isDark) Color(0xFFF4F7FC) else Color.White
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            goldTint.copy(alpha = if (glass.isDark) 0.24f else 0.30f),
                            silverTint.copy(alpha = if (glass.isDark) 0.34f else 0.48f),
                            goldTint.copy(alpha = if (glass.isDark) 0.18f else 0.22f),
                            Color.Transparent,
                        ),
                        start = Offset(startX - band * 0.55f, 0f),
                        end = Offset(startX + band * 0.55f, size.height),
                    ),
                )
            }
        }
        Text(
            text = stringResource(R.string.brand_year_badge),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.25.sp,
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Lightweight 120Hz 3D Liquid Glass logo badge with a gentle diagonal white specular glint
 * sweeping across the rounded icon every ~4 seconds, plus delicate spring tilt/scale on press.
 */
@Composable
private fun MonoAnimatedGlassLogo(
    pressed: Boolean,
    shimmerPhase: Float,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val previewMark = if (LocalInspectionMode.current) painterResource(R.drawable.ic_mono_photo_gallery) else null

    val tiltY by animateFloatAsState(
        targetValue = if (pressed) 10f else 0f,
        animationSpec = LiquidGlassPressSpring,
        label = "mono_logo_tilt_y",
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed) -8f else 0f,
        animationSpec = LiquidGlassPressSpring,
        label = "mono_logo_tilt_x",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = LiquidGlassPressSpring,
        label = "mono_logo_scale",
    )

    val iconShape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .size(30.dp)
            .graphicsLayer {
                scaleX = logoScale
                scaleY = logoScale
                rotationY = tiltY
                rotationX = tiltX
                cameraDistance = 12f * density
            }
            .shadow(
                elevation = 4.dp,
                shape = iconShape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor,
            )
            .clip(iconShape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        glass.rimHighlight.copy(alpha = if (glass.isDark) 0.72f else 0.92f),
                        glass.rimSubtle,
                    ),
                ),
                shape = iconShape,
            ),
    ) {
        AsyncImage(
            model = R.drawable.ic_mono_photo_gallery,
            contentDescription = stringResource(R.string.app_name),
            placeholder = previewMark,
            error = previewMark,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        // Soft, slow diagonal silver-gold specular shimmer confined strictly to the 30dp icon bounds
        Canvas(modifier = Modifier.matchParentSize()) {
            if (shimmerPhase <= 0.42f) {
                val t = shimmerPhase / 0.42f
                val band = size.width * 0.70f
                val startX = -band + (size.width + band * 2.2f) * t
                val goldTint = if (glass.isDark) Color(0xFFEBD39A) else Color(0xFFF2D995)
                val silverTint = if (glass.isDark) Color(0xFFF5F8FF) else Color.White
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            goldTint.copy(alpha = if (glass.isDark) 0.20f else 0.26f),
                            silverTint.copy(alpha = if (glass.isDark) 0.36f else 0.48f),
                            goldTint.copy(alpha = if (glass.isDark) 0.16f else 0.20f),
                            Color.Transparent,
                        ),
                        start = Offset(startX - band * 0.55f, 0f),
                        end = Offset(startX + band * 0.55f, size.height),
                    ),
                )
            }
        }
    }
}

@Composable
private fun HeaderPillIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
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
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun PhotosAlbumsPillSwitcher(
    isAlbumsSelected: Boolean,
    onSelectPhotos: () -> Unit,
    onSelectAlbums: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    Row(
        modifier = modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .height(50.dp)
            .monoGlassSurface(
                shape = RoundedCornerShape(25.dp),
                pill = true,
                elevation = 8.dp,
            )
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SwitchPillSegment(
            label = stringResource(R.string.tab_photos),
            selected = !isAlbumsSelected,
            activeText = onPrimary,
            inactiveText = onSecondary,
            onClick = onSelectPhotos,
            modifier = Modifier.weight(1f).testTag("switcher_photos"),
        )
        SwitchPillSegment(
            label = stringResource(R.string.tab_albums),
            selected = isAlbumsSelected,
            activeText = onPrimary,
            inactiveText = onSecondary,
            onClick = onSelectAlbums,
            modifier = Modifier.weight(1f).testTag("switcher_albums"),
        )
    }
}

@Composable
private fun SwitchPillSegment(
    label: String,
    selected: Boolean,
    activeText: Color,
    inactiveText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (selected) {
                    Modifier.monoGlassSurface(
                        shape = RoundedCornerShape(21.dp),
                        active = true,
                        elevation = 6.dp,
                    )
                } else Modifier,
            )
            .liquidGlassClickable(
                pressedScale = 0.93f,
                shape = RoundedCornerShape(21.dp),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) activeText else inactiveText,
            maxLines = 1,
        )
    }
}

@Composable
fun AllowAccessGlassBanner(
    isPartialAccess: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    val title = if (isPartialAccess) {
        stringResource(R.string.partial_access_title)
    } else {
        stringResource(R.string.permission_title)
    }
    val subtitle = if (isPartialAccess) {
        "Tap to grant access to additional photos & videos."
    } else {
        stringResource(R.string.permission_body)
    }
    val actionLabel = if (isPartialAccess) {
        stringResource(R.string.partial_access_action)
    } else {
        "Allow"
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        strong = true,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        onClick = onActionClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .monoGlassSurface(shape = CircleShape, active = true, elevation = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = onPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = onPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = onSecondary,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .monoGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        active = true,
                        elevation = 6.dp,
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = onPrimary,
                )
            }
        }
    }
}

@Composable
fun FloatingSearchAskPill(
    isCollapsed: Boolean,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val pillShape = RoundedCornerShape(26.dp)

    val pillAlpha by animateFloatAsState(
        targetValue = if (isCollapsed) 0f else 1f,
        animationSpec = tween(durationMillis = if (isCollapsed) 140 else 220),
        label = "ai_pill_alpha",
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isCollapsed) 0.92f else 1f,
        animationSpec = DockCollapseFloatSpring,
        label = "ai_pill_scale",
    )
    val pillTranslateY by animateDpAsState(
        targetValue = if (isCollapsed) 8.dp else 0.dp,
        animationSpec = DockCollapseDpSpring,
        label = "ai_pill_ty",
    )
    val pillHeight by animateDpAsState(
        targetValue = if (isCollapsed) 0.dp else 52.dp,
        animationSpec = DockCollapseDpSpring,
        label = "ai_pill_height",
    )

    if (pillAlpha <= 0.02f && isCollapsed) return

    val settings = LocalGlassSettings.current
    val specScale = (0.35f + settings.specularHighlight.coerceIn(0f, 1f) * 0.75f).coerceIn(0.28f, 1.12f)
    val pillBg = Brush.verticalGradient(
        if (glass.isDark) {
            listOf(
                Color(0xFF222A3A).copy(alpha = 0.56f),
                Color(0xFF0E131D).copy(alpha = 0.42f),
                Color(0xFF161E2B).copy(alpha = 0.50f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.46f),
                Color(0xFFEEF3FA).copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.36f),
            )
        },
    )
    val pillSheen = Brush.linearGradient(
        0.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.26f else 0.44f) * specScale).coerceIn(0f, 0.56f)),
        0.30f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.08f else 0.12f) * specScale).coerceIn(0f, 0.22f)),
        0.52f to Color.Transparent,
        0.74f to Color.Transparent,
        1.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.12f else 0.22f) * specScale).coerceIn(0f, 0.32f)),
    )
    val pillRim = Brush.linearGradient(
        if (glass.isDark) {
            listOf(
                glass.rimHighlight.copy(alpha = (0.74f * specScale).coerceIn(0.22f, 0.94f)),
                glass.rimMid.copy(alpha = (0.30f * specScale).coerceIn(0.08f, 0.52f)),
                glass.rimSubtle.copy(alpha = (0.24f * specScale).coerceIn(0.08f, 0.40f)),
            )
        } else {
            listOf(
                glass.rimHighlight.copy(alpha = (1.0f * specScale).coerceIn(0.38f, 1f)),
                glass.rimHighlight.copy(alpha = (0.58f * specScale).coerceIn(0.22f, 0.80f)),
                glass.rimHighlight.copy(alpha = (0.44f * specScale).coerceIn(0.16f, 0.62f)),
            )
        },
    )
    val pillInk = if (glass.isDark) Color(0xFFF6F9FF) else Color(0xFF0A0E14)
    val pillSubtleInk = if (glass.isDark) Color(0xFFD5DFEE) else Color(0xFF1A2230)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(pillHeight)
            .graphicsLayer {
                alpha = pillAlpha
                scaleX = pillScale
                scaleY = pillScale
                translationY = pillTranslateY.toPx()
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(52.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.68f else 0.28f),
                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.68f else 0.28f),
                )
                .clip(pillShape)
                .background(pillBg)
                .background(
                    Brush.verticalGradient(
                        0.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.30f else 0.48f) * specScale).coerceIn(0f, 0.58f)),
                        0.18f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.12f else 0.20f) * specScale).coerceIn(0f, 0.28f)),
                        0.44f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to glass.innerShadowBottom.copy(alpha = if (glass.isDark) 0.34f else 0.14f),
                    ),
                )
                .background(pillSheen)
                .border(width = 1.dp, brush = pillRim, shape = pillShape)
                .dynamicGlassSheen(shape = pillShape, intensity = 1.0f)
                .liquidGlassClickable(
                    enabled = !isCollapsed,
                    pressedScale = 0.95f,
                    shape = pillShape,
                    onClick = onOpenSearch,
                )
                .padding(start = 6.dp, end = 14.dp)
                .testTag("floating_search_ask_pill"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.45f else 0.16f),
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            if (glass.isDark) {
                                listOf(glass.glowTint.copy(alpha = 0.32f), glass.glowTint.copy(alpha = 0.12f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.34f))
                            },
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                glass.rimHighlight.copy(alpha = if (glass.isDark) 0.80f else 1f),
                                glass.rimHighlight.copy(alpha = if (glass.isDark) 0.20f else 0.40f),
                            ),
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.search_ask_mono_ai),
                    tint = pillInk,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.search_or_ask_placeholder),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = pillSubtleInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.tab_search),
                tint = pillInk.copy(alpha = 0.90f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun FloatingGlassBottomNav(
    activeTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    isCollapsed: Boolean = false,
) {
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current
    val specScale = (0.35f + settings.specularHighlight.coerceIn(0f, 1f) * 0.75f).coerceIn(0.28f, 1.12f)
    val dockShape = RoundedCornerShape(34.dp)
    val dockBg = Brush.verticalGradient(
        if (glass.isDark) {
            listOf(
                Color(0xFF222A3A).copy(alpha = 0.56f),
                Color(0xFF0E131D).copy(alpha = 0.42f),
                Color(0xFF161E2B).copy(alpha = 0.50f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.46f),
                Color(0xFFEEF3FA).copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.36f),
            )
        },
    )
    val dockSheen = Brush.linearGradient(
        0.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.26f else 0.42f) * specScale).coerceIn(0f, 0.56f)),
        0.30f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.08f else 0.12f) * specScale).coerceIn(0f, 0.22f)),
        0.52f to Color.Transparent,
        0.74f to Color.Transparent,
        1.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.12f else 0.22f) * specScale).coerceIn(0f, 0.32f)),
    )
    val dockRim = Brush.linearGradient(
        if (glass.isDark) {
            listOf(
                glass.rimHighlight.copy(alpha = (0.74f * specScale).coerceIn(0.22f, 0.94f)),
                glass.rimMid.copy(alpha = (0.30f * specScale).coerceIn(0.08f, 0.52f)),
                glass.rimSubtle.copy(alpha = (0.24f * specScale).coerceIn(0.08f, 0.40f)),
            )
        } else {
            listOf(
                glass.rimHighlight.copy(alpha = (1.0f * specScale).coerceIn(0.38f, 1f)),
                glass.rimHighlight.copy(alpha = (0.58f * specScale).coerceIn(0.22f, 0.80f)),
                glass.rimHighlight.copy(alpha = (0.44f * specScale).coerceIn(0.16f, 0.62f)),
            )
        },
    )
    // Translucent refractive glass bubble for the sliding active tab indicator
    val activePillBg = Brush.verticalGradient(
        if (glass.isDark) {
            listOf(
                glass.glowTint.copy(alpha = 0.30f),
                glass.glowTint.copy(alpha = 0.10f),
                glass.glowTint.copy(alpha = 0.20f),
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.66f),
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.48f),
            )
        },
    )
    val activeInk = if (glass.isDark) Color(0xFFF6F9FF) else Color(0xFF0A0E14)
    val inactiveInk = if (glass.isDark) Color(0xFFC2CEE2) else Color(0xFF18202C)

    val dockHeight by animateDpAsState(
        targetValue = if (isCollapsed) 54.dp else 68.dp,
        animationSpec = DockCollapseDpSpring,
        label = "dock_height",
    )
    val dockMaxWidth by animateDpAsState(
        targetValue = if (isCollapsed) 288.dp else 440.dp,
        animationSpec = DockCollapseDpSpring,
        label = "dock_max_width",
    )
    val outerHorizontalPadding by animateDpAsState(
        targetValue = if (isCollapsed) 44.dp else 16.dp,
        animationSpec = DockCollapseDpSpring,
        label = "dock_outer_pad",
    )
    val innerVerticalPadding by animateDpAsState(
        targetValue = if (isCollapsed) 4.dp else 6.dp,
        animationSpec = DockCollapseDpSpring,
        label = "dock_inner_vpad",
    )
    val labelAlpha by animateFloatAsState(
        targetValue = if (isCollapsed) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "dock_label_alpha",
    )
    val labelHeight by animateDpAsState(
        targetValue = if (isCollapsed) 0.dp else 15.dp,
        animationSpec = DockCollapseDpSpring,
        label = "dock_label_height",
    )
    val iconSize by animateDpAsState(
        targetValue = if (isCollapsed) 22.dp else 21.dp,
        animationSpec = DockCollapseDpSpring,
        label = "dock_icon_size",
    )
    val selectedIndex = navItems.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = outerHorizontalPadding,
                end = outerHorizontalPadding,
                top = 2.dp,
                bottom = 12.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = dockMaxWidth)
                .fillMaxWidth()
                .height(dockHeight)
                .shadow(
                    elevation = 24.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.74f else 0.32f),
                    spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.74f else 0.32f),
                )
                .clip(dockShape)
                .background(dockBg)
                .background(
                    Brush.verticalGradient(
                        0.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.30f else 0.48f) * specScale).coerceIn(0f, 0.58f)),
                        0.18f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.12f else 0.20f) * specScale).coerceIn(0f, 0.28f)),
                        0.42f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to glass.innerShadowBottom.copy(alpha = if (glass.isDark) 0.36f else 0.14f),
                    ),
                )
                .background(dockSheen)
                .border(width = 1.dp, brush = dockRim, shape = dockShape)
                .dynamicGlassSheen(shape = dockShape, intensity = 0.65f)
                .padding(horizontal = 6.dp, vertical = innerVerticalPadding),
        ) {
            val slotWidth = maxWidth / navItems.size
            val pillShape = RoundedCornerShape(28.dp)
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = DockIndicatorDpSpring,
                label = "dock_sliding_pill",
            )
            val indicatorScale by animateFloatAsState(
                targetValue = if (isCollapsed) 0.94f else 1f,
                animationSpec = OriginSpringFloat,
                label = "dock_indicator_scale",
            )

            // Single physically sliding refractive glass bubble active tab indicator
            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = indicatorOffset.toPx()
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                    }
                    .shadow(
                        elevation = 9.dp,
                        shape = pillShape,
                        ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.48f else 0.20f),
                        spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.48f else 0.20f),
                    )
                    .clip(pillShape)
                    .background(activePillBg)
                    .background(
                        Brush.verticalGradient(
                            0.0f to glass.rimHighlight.copy(alpha = ((if (glass.isDark) 0.26f else 0.44f) * specScale).coerceIn(0f, 0.54f)),
                            0.46f to Color.Transparent,
                            1.0f to glass.innerShadowBottom.copy(alpha = if (glass.isDark) 0.20f else 0.06f),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                glass.rimHighlight.copy(alpha = (if (glass.isDark) 0.84f else 1.0f) * specScale.coerceAtMost(1f)),
                                glass.rimHighlight.copy(alpha = if (glass.isDark) 0.20f else 0.36f),
                                glass.rimHighlight.copy(alpha = if (glass.isDark) 0.36f else 0.58f),
                            ),
                        ),
                        shape = pillShape,
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navItems.forEach { spec ->
                    val selected = activeTab == spec.tab
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) activeInk else inactiveInk,
                        animationSpec = OriginSpringColor,
                        label = "nav_tint",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 48.dp)
                            .liquidGlassClickable(
                                pressedScale = 0.92f,
                                shape = pillShape,
                                onClick = { onTabSelected(spec.tab) },
                            )
                            .testTag("nav_tab_${spec.tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                contentDescription = stringResource(spec.labelRes),
                                tint = iconTint,
                                modifier = Modifier.size(iconSize),
                            )
                            if (labelHeight > 0.5.dp) {
                                Box(
                                    modifier = Modifier
                                        .height(labelHeight)
                                        .alpha(labelAlpha),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Text(
                                        text = stringResource(spec.labelRes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        color = iconTint,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassNavigationRail(
    activeTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onPrimary = glassOnSurfacePrimary()
    val onSecondary = glassOnSurfaceSecondary()
    Column(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(86.dp)
            .fillMaxHeight()
            .monoGlassSurface(
                shape = RoundedCornerShape(28.dp),
                pill = true,
                elevation = 12.dp,
            )
            .padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        navItems.forEach { spec ->
            val selected = activeTab == spec.tab
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .then(
                        if (selected) {
                            Modifier.monoGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                active = true,
                                elevation = 6.dp,
                            )
                        } else Modifier,
                    )
                    .liquidGlassClickable(
                        pressedScale = 0.92f,
                        shape = RoundedCornerShape(20.dp),
                        onClick = { onTabSelected(spec.tab) },
                    )
                    .testTag("rail_tab_${spec.tab.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                        contentDescription = stringResource(spec.labelRes),
                        tint = if (selected) onPrimary else onSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(spec.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) onPrimary else onSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun MonoGlassDrawerContent(
    activeTab: MainTab,
    isUsingDemo: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onOpenSearchSheet: () -> Unit,
    onImportPhotos: () -> Unit,
    onManagePermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val drawerShape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp)
    val drawerBg = Brush.verticalGradient(
        if (glass.isDark) {
            listOf(Color(0xFF171B24).copy(alpha = 0.93f), Color(0xFF0D1016).copy(alpha = 0.89f))
        } else {
            listOf(Color(0xFFF2F5FA).copy(alpha = 0.93f), Color(0xFFE0E6F0).copy(alpha = 0.87f))
        },
    )
    val drawerRim = Brush.linearGradient(
        if (glass.isDark) {
            listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.16f), Color(0xFF6B7485).copy(alpha = 0.25f))
        } else {
            listOf(Color.White, Color.White.copy(alpha = 0.72f), Color(0xFF8C96A8).copy(alpha = 0.36f))
        },
    )
    val drawerPrimary = if (glass.isDark) Color(0xFFF5F7FB) else Color(0xFF0B0F16)
    val drawerSecondary = if (glass.isDark) Color(0xFFB5BECE) else Color(0xFF3E4858)
    val previewMark = if (LocalInspectionMode.current) painterResource(R.drawable.ic_mono_photo_gallery) else null

    Column(
        modifier = modifier
            .width(304.dp)
            .fillMaxHeight()
            .shadow(
                elevation = 24.dp,
                shape = drawerShape,
                ambientColor = Color.Black.copy(alpha = if (glass.isDark) 0.75f else 0.35f),
                spotColor = Color.Black.copy(alpha = if (glass.isDark) 0.75f else 0.35f),
            )
            .clip(drawerShape)
            .background(drawerBg)
            .border(width = 1.2.dp, brush = drawerRim, shape = drawerShape)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f))),
                        RoundedCornerShape(16.dp),
                    ),
            ) {
                AsyncImage(
                    model = R.drawable.ic_mono_photo_gallery,
                    contentDescription = stringResource(R.string.app_name),
                    placeholder = previewMark,
                    error = previewMark,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.drawer_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = drawerPrimary,
                )
                Text(
                    text = stringResource(R.string.drawer_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = drawerSecondary,
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.drawer_section_browse),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = drawerSecondary,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
        )

        DrawerRowItem(
            label = stringResource(R.string.tab_photos),
            icon = Icons.Filled.PhotoLibrary,
            selected = activeTab == MainTab.PHOTOS,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = { onSelectTab(MainTab.PHOTOS) },
        )
        DrawerRowItem(
            label = stringResource(R.string.tab_albums),
            icon = Icons.Filled.PhotoAlbum,
            selected = activeTab == MainTab.ALBUMS,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = { onSelectTab(MainTab.ALBUMS) },
        )
        DrawerRowItem(
            label = stringResource(R.string.tab_search),
            icon = Icons.Rounded.Search,
            selected = activeTab == MainTab.SEARCH,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = onOpenSearchSheet,
        )
        DrawerRowItem(
            label = stringResource(R.string.tab_favorites),
            icon = Icons.Filled.Favorite,
            selected = activeTab == MainTab.FAVORITES,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = { onSelectTab(MainTab.FAVORITES) },
        )

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = drawerSecondary.copy(alpha = 0.24f))
        Spacer(Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.drawer_section_tools),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = drawerSecondary,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
        )
        DrawerRowItem(
            label = stringResource(R.string.action_import_photos),
            icon = Icons.Rounded.AddPhotoAlternate,
            selected = false,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = onImportPhotos,
        )
        DrawerRowItem(
            label = if (isUsingDemo) stringResource(R.string.action_allow_access) else stringResource(R.string.action_manage_access),
            icon = Icons.Rounded.PermMedia,
            selected = false,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = onManagePermissions,
        )
        DrawerRowItem(
            label = stringResource(R.string.settings_title),
            icon = Icons.Rounded.Settings,
            selected = false,
            isDark = glass.isDark,
            primaryColor = drawerPrimary,
            secondaryColor = drawerSecondary,
            onClick = onOpenSettings,
        )

        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.brand_tagline),
            style = MaterialTheme.typography.bodySmall,
            color = drawerSecondary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun DrawerRowItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
) {
    val rowShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .then(
                if (selected) {
                    Modifier
                        .shadow(
                            elevation = 6.dp,
                            shape = rowShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.14f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.14f),
                        )
                        .clip(rowShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.94f),
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = if (isDark) 0.45f else 0.95f),
                            shape = rowShape,
                        )
                } else Modifier,
            )
            .liquidGlassClickable(
                pressedScale = 0.96f,
                shape = rowShape,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) primaryColor else secondaryColor,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) primaryColor else secondaryColor,
            maxLines = 1,
        )
    }
}
