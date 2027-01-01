package com.monobhai.monophoto.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared OriginOS-style 120Hz spring physics ("Touch It, Watch It Bounce Back").
 */
val OriginSpringFloat = spring<Float>(
    dampingRatio = 0.65f,
    stiffness = 320f,
)
val OriginSpringIntOffset = spring<IntOffset>(
    dampingRatio = 0.65f,
    stiffness = 320f,
)
val OriginSpringDp = spring<Dp>(
    dampingRatio = 0.65f,
    stiffness = 320f,
)
val OriginSpringColor = spring<Color>(
    dampingRatio = 0.72f,
    stiffness = 340f,
)
val LiquidGlassPressSpring = spring<Float>(
    dampingRatio = 0.68f,
    stiffness = 360f,
)

/**
 * Shared scroll-velocity signal driving hardware-accelerated 120Hz 3D parallax
 * and micro-scale bounce across photo thumbnails and album cards with zero recomposition.
 */
class OriginScrollMotionState {
    val velocity = Animatable(0f) // normalized -1f..1f
    val scrollOffsetPx = mutableFloatStateOf(0f)
}

val LocalScrollMotion = staticCompositionLocalOf<OriginScrollMotionState?> { null }

/**
 * Subtle dynamic specular glass sheen sweep reacting live to scroll offset inside drawWithContent
 * (zero recomposition cost) so top header and floating search capsule shimmer like curved 3D glass.
 */
fun Modifier.dynamicGlassSheen(
    shape: Shape,
    intensity: Float = 1f,
): Modifier = composed {
    val motion = LocalScrollMotion.current ?: return@composed this
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current
    val specScale = (0.35f + settings.specularHighlight.coerceIn(0f, 1f) * 0.75f).coerceIn(0.28f, 1.15f)
    val baseAlpha = (if (glass.isDark) 0.22f else 0.34f) * intensity * specScale

    this.drawWithContent {
        drawContent()
        val scroll = motion.scrollOffsetPx.floatValue
        val normalized = ((scroll % 900f) / 900f).coerceIn(0f, 1f)
        val band = size.width * 0.34f
        val startX = -band + (size.width + band * 2f) * normalized
        val alphaBoost = (if (scroll > 8f) 1f else 0.55f) * baseAlpha
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline = outline,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    glass.rimHighlight.copy(alpha = (alphaBoost * 0.42f).coerceIn(0f, 0.32f)),
                    glass.rimHighlight.copy(alpha = (alphaBoost * 0.85f).coerceIn(0f, 0.48f)),
                    glass.rimHighlight.copy(alpha = (alphaBoost * 0.32f).coerceIn(0f, 0.24f)),
                    Color.Transparent,
                ),
                start = Offset(startX - band, 0f),
                end = Offset(startX + band, size.height),
            ),
            style = Stroke(width = 1.25.dp.toPx()),
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    glass.rimHighlight.copy(alpha = (alphaBoost * 0.16f).coerceIn(0f, 0.14f)),
                    glass.rimHighlight.copy(alpha = (alphaBoost * 0.28f).coerceIn(0f, 0.22f)),
                    Color.Transparent,
                ),
                start = Offset(startX - band * 0.75f, 0f),
                end = Offset(startX + band * 0.75f, size.height),
            ),
        )
    }
}

/**
 * Gentle GPU-accelerated fade, micro-scale, and parallax entry animation for gallery cards/tiles
 * entering the viewport at 120Hz.
 */
fun Modifier.liquidGlassScrollReveal(
    index: Int = 0,
    initialScale: Float = 0.94f,
    initialOffsetDp: Dp = 14.dp,
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    val delayMs = (index.coerceAtMost(9) * 24)
    LaunchedEffect(Unit) {
        if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = LiquidGlassPressSpring,
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        val s = initialScale + (1f - initialScale) * p
        scaleX = s
        scaleY = s
        translationY = (1f - p) * initialOffsetDp.toPx()
    }
}

/**
 * Subtle hardware-accelerated iOS/OriginOS 3D parallax tilt + micro-scale bounce
 * reacting to live scroll velocity inside graphicsLayer (zero layout/recomposition cost).
 */
fun Modifier.originScroll3DParallax(
    index: Int = 0,
    depth: Float = 1f,
): Modifier = composed {
    val motion = LocalScrollMotion.current
    if (motion == null) return@composed this
    val colStagger = 1f + (index % 3) * 0.35f
    this.graphicsLayer {
        val v = motion.velocity.value
        if (abs(v) > 0.002f) {
            translationY = (-v * 3.8f * colStagger * depth * density).coerceIn(-12f * density, 12f * density)
            rotationX = (v * 2.2f * depth).coerceIn(-3.0f, 3.0f)
            cameraDistance = 14f * density
            val s = (1f - abs(v) * 0.018f * depth).coerceIn(0.972f, 1f)
            scaleX = s
            scaleY = s
        }
    }
}

/**
 * Silky hardware-accelerated vertical rubber-band overscroll with OriginOS spring snap-back.
 */
fun Modifier.originVerticalRubberBand(
    onOffsetChange: ((Float) -> Unit)? = null,
): Modifier = composed {
    val overscroll = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = overscroll.value
                if (source == NestedScrollSource.UserInput && cur != 0f && cur * available.y < 0f) {
                    val newVal = if (abs(available.y) >= abs(cur)) 0f else cur + available.y
                    val consumedY = newVal - cur
                    scope.launch { overscroll.snapTo(newVal) }
                    onOffsetChange?.invoke(newVal)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val resistance = 1f / (1f + abs(overscroll.value) / 140f)
                    val delta = (available.y * 0.42f * resistance)
                    val target = (overscroll.value + delta).coerceIn(-110f, 110f)
                    scope.launch { overscroll.snapTo(target) }
                    onOffsetChange?.invoke(target)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overscroll.value != 0f || abs(available.y) > 40f) {
                    val kick = (available.y * 0.012f).coerceIn(-28f, 28f)
                    if (overscroll.value == 0f && abs(kick) > 2f) {
                        overscroll.snapTo(kick)
                    }
                    overscroll.animateTo(0f, OriginSpringFloat)
                    onOffsetChange?.invoke(0f)
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            val dy = overscroll.value
            translationY = dy
            val stretch = (abs(dy) / 3000f).coerceAtMost(0.032f)
            scaleY = 1f + stretch
            scaleX = 1f - stretch * 0.25f
        }
}

/**
 * Silky hardware-accelerated horizontal rubber-band overscroll for LazyRows.
 */
fun Modifier.originHorizontalRubberBand(): Modifier = composed {
    val overscroll = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = overscroll.value
                if (source == NestedScrollSource.UserInput && cur != 0f && cur * available.x < 0f) {
                    val newVal = if (abs(available.x) >= abs(cur)) 0f else cur + available.x
                    val consumedX = newVal - cur
                    scope.launch { overscroll.snapTo(newVal) }
                    return Offset(consumedX, 0f)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.x != 0f) {
                    val resistance = 1f / (1f + abs(overscroll.value) / 120f)
                    val target = (overscroll.value + available.x * 0.40f * resistance).coerceIn(-86f, 86f)
                    scope.launch { overscroll.snapTo(target) }
                    return Offset(available.x, 0f)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overscroll.value != 0f || abs(available.x) > 40f) {
                    overscroll.animateTo(0f, OriginSpringFloat)
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            val dx = overscroll.value
            translationX = dx
            val stretch = (abs(dx) / 3400f).coerceAtMost(0.025f)
            scaleX = 1f + stretch
        }
}

/**
 * Crisp & balanced "Glow on Touch" radial specular light radiating from exact pointer contact,
 * paired with soft ~320ms fade-out and subtle 1dp adaptive specular rim brightening.
 * Uses non-consuming pointer observation so clicks, long-press selection, and scroll remain fluid.
 */
fun Modifier.glowOnTouchOverlay(
    shape: Shape = RoundedCornerShape(22.dp),
    enabled: Boolean = true,
    showRimBoost: Boolean = true,
): Modifier = composed {
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current
    val active = enabled && settings.glowOnTouch

    var touchOrigin by remember { mutableStateOf<Offset?>(null) }
    var isPointerDown by remember { mutableStateOf(false) }

    val glowAlpha by animateFloatAsState(
        targetValue = if (active && isPointerDown) 1f else 0f,
        animationSpec = if (isPointerDown) {
            tween(durationMillis = 75, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 360, easing = FastOutSlowInEasing)
        },
        label = "glow_touch_alpha",
    )
    val glowRadiusFactor by animateFloatAsState(
        targetValue = if (active && isPointerDown) 0.96f else 1.28f,
        animationSpec = if (isPointerDown) {
            tween(durationMillis = 120, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 360, easing = FastOutSlowInEasing)
        },
        label = "glow_touch_radius",
    )
    val rimBoostAlpha by animateFloatAsState(
        targetValue = if (active && showRimBoost && isPointerDown) 1f else 0f,
        animationSpec = if (isPointerDown) {
            tween(durationMillis = 80, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 340, easing = FastOutSlowInEasing)
        },
        label = "glow_rim_boost",
    )

    val specScale = (0.35f + settings.specularHighlight.coerceIn(0f, 1f) * 0.65f)
    val glowColor = glass.glowTint
    val rimColor = glass.rimHighlight
    val isDark = glass.isDark

    this
        .pointerInput(active) {
            if (!active) {
                isPointerDown = false
                return@pointerInput
            }
            val slopPx = viewConfiguration.touchSlop * 2.2f
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val startPos = down.position
                touchOrigin = startPos
                isPointerDown = true
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val tracked = event.changes.firstOrNull { it.id == down.id }
                        if (tracked == null || !tracked.pressed) break
                        val dist = (tracked.position - startPos).getDistance()
                        if (dist > slopPx) {
                            // Release glow smoothly when user begins scrolling
                            break
                        }
                        if (tracked.positionChanged()) {
                            touchOrigin = tracked.position
                        }
                    }
                } finally {
                    isPointerDown = false
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (glowAlpha > 0.004f) {
                val origin = touchOrigin ?: Offset(size.width * 0.5f, size.height * 0.5f)
                val baseRadius = max(size.width, size.height).coerceAtLeast(120f) * 0.72f
                val radius = baseRadius * glowRadiusFactor
                val coreA = (if (isDark) 0.44f else 0.54f) * glowAlpha * specScale
                val midA = (if (isDark) 0.18f else 0.24f) * glowAlpha * specScale
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to glowColor.copy(alpha = coreA.coerceIn(0f, 0.66f)),
                        0.32f to glowColor.copy(alpha = midA.coerceIn(0f, 0.36f)),
                        0.68f to glowColor.copy(alpha = (midA * 0.35f).coerceIn(0f, 0.16f)),
                        1.0f to Color.Transparent,
                        center = origin,
                        radius = radius,
                    ),
                    radius = radius,
                    center = origin,
                )
                // Crisp specular glint core right at exact finger contact
                val glintR = (radius * 0.22f).coerceIn(18f, 54f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = (coreA * 0.90f).coerceIn(0f, 0.58f)),
                        1.0f to Color.Transparent,
                        center = origin,
                        radius = glintR,
                    ),
                    radius = glintR,
                    center = origin,
                )
            }
            if (rimBoostAlpha > 0.004f && showRimBoost) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val rimA = (if (isDark) 0.58f else 0.66f) * rimBoostAlpha * specScale
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            rimColor.copy(alpha = rimA.coerceIn(0f, 0.86f)),
                            rimColor.copy(alpha = (rimA * 0.48f).coerceIn(0f, 0.44f)),
                            rimColor.copy(alpha = (rimA * 0.82f).coerceIn(0f, 0.64f)),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    style = Stroke(width = 1.35.dp.toPx()),
                )
            }
        }
}

/**
 * Tactile MonoOS 7 120Hz spring bounce-back + radial Glow on Touch + neutral frosted Material ripple.
 */
fun Modifier.liquidGlassClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    shape: Shape = RoundedCornerShape(22.dp),
    role: Role? = Role.Button,
    rippleColor: Color = Color.Unspecified,
    showGlowOnTouch: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = LiquidGlassPressSpring,
        label = "origin_glass_spring",
    )
    val glass = LocalMonoGlass.current
    val resolvedRipple = if (rippleColor != Color.Unspecified) {
        rippleColor
    } else if (glass.isDark) {
        glass.glowTint.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }

    val base = this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)

    val glowing = if (showGlowOnTouch) {
        base.glowOnTouchOverlay(shape = shape, enabled = enabled, showRimBoost = true)
    } else {
        base
    }

    glowing.clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = resolvedRipple),
        role = role,
        onClick = onClick,
    )
}

/**
 * Pure neutral translucent 3D frosted liquid glass surface.
 * Features crisp 1dp luminous white specular rim (top-left bright white -> bottom-right subtle grey),
 * diagonal specular sheen, and balanced realistic drop shadow.
 */
fun Modifier.monoGlassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    pill: Boolean = false,
    active: Boolean = false,
    elevation: Dp = 10.dp,
    borderWidth: Dp = 1.dp,
    showSheen: Boolean = true,
): Modifier = composed {
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current

    val alphaScale = (1.31f - settings.glassTransparency * 0.50f).coerceIn(0.62f, 1.25f)
    val specScale = (0.28f + settings.specularHighlight.coerceIn(0f, 1f) * 0.85f).coerceIn(0.20f, 1.15f)

    val (baseTop, baseBottom) = when (settings.cardStyle) {
        CardStyle.FROSTED_DARK -> {
            val baseA = if (active) 0.80f else if (strong || pill) 0.70f else 0.60f
            val top = if (active) Color(0xFF323B4B) else Color(0xFF171E29)
            val bot = if (active) Color(0xFF212835) else Color(0xFF0E131B)
            top.copy(alpha = (baseA * alphaScale).coerceIn(0.42f, 0.88f)) to
                bot.copy(alpha = ((baseA - 0.08f) * alphaScale).coerceIn(0.38f, 0.84f))
        }
        CardStyle.CLASSIC -> {
            val solid = when {
                glass.isDark && active -> Color(0xFF2A3240)
                glass.isDark -> Color(0xFF171D26)
                active -> Color(0xFFFFFFFF)
                else -> Color(0xFFE5EAF2)
            }
            solid.copy(alpha = 0.96f) to solid.copy(alpha = 0.92f)
        }
        CardStyle.LIQUID_3D -> {
            val t = when {
                active -> glass.glassActiveFillTop
                pill -> glass.glassPillTop
                strong -> glass.glassStrongTop
                else -> glass.glassFillTop
            }
            val b = when {
                active -> glass.glassActiveFillBottom
                pill -> glass.glassPillBottom
                strong -> glass.glassStrongBottom
                else -> glass.glassFillBottom
            }
            val effectiveScale = if (active) 1f else alphaScale
            val maxTop = if (glass.isDark) 0.78f else 0.70f
            val maxBot = if (glass.isDark) 0.68f else 0.56f
            t.copy(alpha = (t.alpha * effectiveScale).coerceIn(0.08f, maxTop)) to
                b.copy(alpha = (b.alpha * effectiveScale).coerceIn(0.06f, maxBot))
        }
    }

    val isFrostedDarkOverride = settings.cardStyle == CardStyle.FROSTED_DARK
    val rimColors = when (settings.cardStyle) {
        CardStyle.CLASSIC -> listOf(
            glass.rimHighlight.copy(alpha = (if (glass.isDark) 0.24f else 0.88f) * specScale),
            if (glass.isDark) glass.rimSubtle else Color(0xFF9EA8B8),
        )
        else -> {
            val baseBright = if (isFrostedDarkOverride) (if (active) 0.84f else 0.54f)
            else (if (active) 1f else glass.rimBright.alpha)
            val bright = glass.rimHighlight.copy(alpha = (baseBright * specScale).coerceIn(0.10f, 1f))
            val mid = glass.rimMid.copy(alpha = (glass.rimMid.alpha * specScale).coerceIn(0.05f, 0.72f))
            val baseSubtle = if (isFrostedDarkOverride) 0.22f else glass.rimSubtle.alpha
            val subtle = glass.rimSubtle.copy(alpha = (baseSubtle * specScale).coerceIn(0.04f, 0.52f))
            listOf(bright, mid, subtle)
        }
    }

    val effectiveElevation = when {
        settings.cardStyle == CardStyle.CLASSIC -> elevation * 0.55f
        active -> elevation + 4.dp
        else -> elevation
    }

    val (sheenStartAlpha, sheenEndAlpha) = when (settings.cardStyle) {
        CardStyle.CLASSIC -> 0f to 0f
        CardStyle.FROSTED_DARK -> if (active) 0.22f to 0.10f else 0.14f to 0.06f
        CardStyle.LIQUID_3D -> when {
            glass.isDark -> if (active) 0.28f to 0.12f else 0.20f to 0.09f
            else -> if (active) 0.54f to 0.24f else 0.46f to 0.18f
        }
    }
    val sheenCapStart = if (pill) 0.30f else 0.44f
    val sheenCapEnd = if (pill) 0.14f else 0.24f
    val scaledSheenStart = (sheenStartAlpha * specScale).coerceIn(0f, sheenCapStart)
    val scaledSheenEnd = (sheenEndAlpha * specScale).coerceIn(0f, sheenCapEnd)
    val drawNightDepth = (glass.isDark || isFrostedDarkOverride) && settings.cardStyle != CardStyle.CLASSIC

    this
        .shadow(
            elevation = effectiveElevation,
            shape = shape,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor,
            clip = false,
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(colors = listOf(baseTop, baseBottom)),
            shape = shape,
        )
        .drawBehind {
            if (showSheen && scaledSheenStart > 0f) {
                // Glossy iOS 3D top-edge inner specular highlight band
                val topCatchAlpha = (if (glass.isDark) 0.22f else 0.44f) * specScale
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to glass.rimHighlight.copy(alpha = topCatchAlpha.coerceIn(0f, 0.54f)),
                        0.16f to glass.rimHighlight.copy(alpha = (topCatchAlpha * 0.28f).coerceIn(0f, 0.20f)),
                        0.42f to Color.Transparent,
                    ),
                )
                // Adaptive luminous top-edge pearl (day) / silver-blue (night) reflection sweep
                drawRect(
                    brush = Brush.linearGradient(
                        0.0f to glass.rimHighlight.copy(alpha = scaledSheenStart),
                        0.26f to glass.rimHighlight.copy(alpha = scaledSheenStart * 0.20f),
                        0.50f to Color.Transparent,
                        0.74f to Color.Transparent,
                        1.0f to glass.rimHighlight.copy(alpha = scaledSheenEnd),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
            }
            if (drawNightDepth) {
                // Subtle ambient inner shadow well along lower edge for layered 3D night depth
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to glass.rimHighlight.copy(alpha = (0.08f * specScale).coerceIn(0f, 0.14f)),
                        0.14f to Color.Transparent,
                        0.70f to Color.Transparent,
                        1.0f to glass.innerShadowBottom.copy(alpha = 0.28f),
                    ),
                )
            }
        }
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = rimColors,
                start = Offset.Zero,
                end = Offset.Infinite,
            ),
            shape = shape,
        )
}

/**
 * Rich multi-tone muted slate-blue & warm-grey blurred glass backdrop (Day)
 * and deep translucent charcoal-slate silver-blue backdrop (Night) so 3D frosted
 * glass cards pop with realistic translucency and specular rim depth.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current

    val opacity = settings.backdropOpacity.coerceIn(0.25f, 1f)
    val blurSpread = 0.62f + settings.blurIntensity.coerceIn(0f, 1f) * 0.58f

    val bloomStrength = when (settings.backdropMode) {
        BackdropMode.AMBIENT_AURORA -> if (glass.isDark) 0.40f else 0.72f
        BackdropMode.SYSTEM_BLURRED -> if (glass.isDark) 0.22f else 0.44f
    } * opacity

    val accentGlowA = if (glass.isDark) Color(0xFF4F698D) else Color(0xFFA7BCD4) // Cool silver-blue / steel-blue
    val accentGlowB = if (glass.isDark) Color(0xFF5A5451) else Color(0xFFCBBBAE) // Warm slate-taupe stone
    val accentGlowC = if (glass.isDark) Color(0xFF283A52) else Color(0xFF4D627E) // Deep midnight slate shadow well
    val accentGlowD = if (glass.isDark) Color(0xFF6B84A6) else Color(0xFFE3E9F2) // Pearl mist / moonlight highlight

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(glass.canvasTop, glass.canvasMid, glass.canvasBottom),
                    start = Offset.Zero,
                    end = Offset(1000f, 2200f),
                ),
            )
            .drawBehind {
                val w = size.width
                val h = size.height

                // Upper-left luminous cool slate-blue glass light well
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentGlowA.copy(alpha = bloomStrength), Color.Transparent),
                        center = Offset(w * 0.16f, h * 0.10f),
                        radius = w * 0.88f * blurSpread,
                    ),
                    radius = w * 0.88f * blurSpread,
                    center = Offset(w * 0.16f, h * 0.10f),
                )
                // Right upper-mid warm stone / taupe glass glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentGlowB.copy(alpha = bloomStrength * 0.88f), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.30f),
                        radius = w * 0.82f * blurSpread,
                    ),
                    radius = w * 0.82f * blurSpread,
                    center = Offset(w * 0.92f, h * 0.30f),
                )
                // Center-left soft pearl specular wash behind Recent Captures / Settings cards
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentGlowD.copy(alpha = bloomStrength * 0.42f), Color.Transparent),
                        center = Offset(w * 0.42f, h * 0.52f),
                        radius = w * 0.72f * blurSpread,
                    ),
                    radius = w * 0.72f * blurSpread,
                    center = Offset(w * 0.42f, h * 0.52f),
                )
                // Lower-left deep slate-blue tonal anchor so floating dock pops crisply
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentGlowC.copy(alpha = bloomStrength * 0.80f), Color.Transparent),
                        center = Offset(w * 0.20f, h * 0.86f),
                        radius = w * 0.92f * blurSpread,
                    ),
                    radius = w * 0.92f * blurSpread,
                    center = Offset(w * 0.20f, h * 0.86f),
                )
                // Lower-right warm grey balance glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentGlowB.copy(alpha = bloomStrength * 0.52f), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.78f),
                        radius = w * 0.70f * blurSpread,
                    ),
                    radius = w * 0.70f * blurSpread,
                    center = Offset(w * 0.88f, h * 0.78f),
                )
            },
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    strong: Boolean = false,
    active: Boolean = false,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val base = modifier.monoGlassSurface(
        shape = shape,
        strong = strong,
        active = active,
        elevation = elevation,
    )
    val interactive = if (onClick != null) {
        base.liquidGlassClickable(shape = shape, onClick = onClick)
    } else {
        base
    }
    Box(
        modifier = interactive.padding(contentPadding),
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    iconSize: Dp = 22.dp,
    strong: Boolean = false,
    enabled: Boolean = true,
) {
    val glass = LocalMonoGlass.current
    val resolvedTint = tint ?: glassOnSurfacePrimary()
    Box(
        modifier = modifier
            .size(48.dp)
            .monoGlassSurface(
                shape = CircleShape,
                strong = strong,
                elevation = if (strong) 8.dp else 5.dp,
            )
            .liquidGlassClickable(
                enabled = enabled,
                pressedScale = 0.88f,
                shape = CircleShape,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) resolvedTint else glass.textTertiary,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Pure elevated neutral frosted glass primary button — zero solid blue/rainbow fills.
 */
@Composable
fun MonoAccentButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val textColor = glassOnSurfacePrimary()
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .monoGlassSurface(
                shape = shape,
                active = enabled,
                strong = true,
                elevation = if (enabled) 10.dp else 2.dp,
            )
            .liquidGlassClickable(
                enabled = enabled,
                pressedScale = 0.94f,
                shape = shape,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) textColor else LocalMonoGlass.current.textTertiary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) textColor else LocalMonoGlass.current.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
fun GlassSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color? = null,
    content: (@Composable RowScope.() -> Unit)? = null,
) {
    val resolvedColor = contentColor ?: glassOnSurfacePrimary()
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .monoGlassSurface(
                shape = shape,
                strong = false,
                elevation = 6.dp,
            )
            .liquidGlassClickable(
                pressedScale = 0.94f,
                shape = shape,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (content != null) {
            content()
        } else {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = resolvedColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Custom monochromatic frosted glass slider with glossy crystal glass thumb knob.
 * Zero rainbow or bright solid colors.
 */
@Composable
fun MonoGlassSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val settings = LocalGlassSettings.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val isDarkGlass = glass.isDark || settings.cardStyle == CardStyle.FROSTED_DARK

    val trackBg = if (isDarkGlass) {
        Color.Black.copy(alpha = 0.50f)
    } else {
        Color(0xFF131A26).copy(alpha = 0.42f)
    }
    val activeFill = Brush.horizontalGradient(
        if (isDarkGlass) {
            listOf(Color(0xFFBDC6D6), Color.White)
        } else {
            listOf(Color(0xFFE3E8F2), Color.White)
        },
    )
    val thumbBg = Brush.verticalGradient(
        listOf(Color.White, Color(0xFFDCE2EC)),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val density = LocalDensity.current
        val trackHeight = 11.dp
        val thumbSize = 27.dp
        val thumbSizePx = with(density) { thumbSize.roundToPx() }
        val usableWidthPx = (constraints.maxWidth - thumbSizePx).coerceAtLeast(1)
        val thumbOffsetX = (usableWidthPx * fraction).roundToInt()

        // High-contrast translucent dark-glass rail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .shadow(
                    elevation = 3.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.25f),
                )
                .clip(CircleShape)
                .background(trackBg)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDarkGlass) 0.42f else 0.72f),
                            Color.White.copy(alpha = if (isDarkGlass) 0.14f else 0.26f),
                        ),
                    ),
                    shape = CircleShape,
                ),
        ) {
            // Glowing glossy white/silver filled bar
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceAtLeast(0.05f))
                    .clip(CircleShape)
                    .background(activeFill)
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.90f),
                        shape = CircleShape,
                    ),
            )
        }

        // Elevated glossy crystal glass thumb knob
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX, 0) }
                .size(thumbSize)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.55f),
                )
                .clip(CircleShape)
                .background(thumbBg)
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        listOf(Color.White, Color(0xFF7D8798).copy(alpha = 0.60f)),
                    ),
                    shape = CircleShape,
                ),
        )
    }
}

@Composable
fun glassOnSurfacePrimary(): Color {
    val glass = LocalMonoGlass.current
    return if (LocalGlassSettings.current.cardStyle == CardStyle.FROSTED_DARK) Color(0xFFF5F7FA) else glass.textPrimary
}

@Composable
fun glassOnSurfaceSecondary(): Color {
    val glass = LocalMonoGlass.current
    return if (LocalGlassSettings.current.cardStyle == CardStyle.FROSTED_DARK) Color(0xFFBAC1CF) else glass.textSecondary
}
