package com.monobhai.monophoto.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.monobhai.monophoto.R
import com.monobhai.monophoto.ui.theme.LocalMonoGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SaveCelebrationType {
    PHOTO,
    COLLAGE,
    VIDEO,
    GIF,
}

private enum class ParticleShape {
    DROPLET,
    STAR_GLINT,
    GLASS_TILE,
    RIBBON,
}

private data class GlassParticle(
    val angleRad: Float,
    val speedFactor: Float,       // normalized fraction of min(w, h)
    val baseSizeDp: Float,
    val rotationStart: Float,
    val rotationSpin: Float,
    val driftGravity: Float,
    val color: Color,
    val shape: ParticleShape,
    val delay: Float,             // 0..0.18 normalized
    val lifeSpan: Float,          // 0.65..1.0 normalized
)

/**
 * Non-blocking 120Hz Liquid Glass particle celebration overlay shown after saving
 * an edited photo or a custom multi-photo collage.
 */
@Composable
fun SaveParticleOverlay(
    triggerId: Long,
    type: SaveCelebrationType,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlass.current
    val progress = remember(triggerId) { Animatable(0f) }

    val particles = remember(triggerId, type) {
        val rng = Random(triggerId)
        val count = if (type == SaveCelebrationType.COLLAGE) 68 else 46
        val palette = if (type == SaveCelebrationType.COLLAGE) {
            listOf(
                Color.White,
                Color(0xFFDCE9FA), // cool silver-ice
                Color(0xFFF6E3BC), // subtle champagne gold
                Color(0xFFC5D7F0), // translucent slate blue
                Color(0xFFEFF4FC), // pure pearl
            )
        } else {
            listOf(
                Color.White,
                Color(0xFFE2ECFA), // crisp pearl ice
                Color(0xFFF4E8D2), // soft warm silver
                Color(0xFFD1DFEE), // silver mist
            )
        }

        List(count) { idx ->
            val spreadAngle = (idx.toFloat() / count.toFloat()) * (2f * PI.toFloat()) +
                (rng.nextFloat() - 0.5f) * 0.42f
            val shape = when {
                type == SaveCelebrationType.COLLAGE && idx % 5 == 0 -> ParticleShape.GLASS_TILE
                type == SaveCelebrationType.COLLAGE && idx % 4 == 0 -> ParticleShape.RIBBON
                idx % 3 == 0 -> ParticleShape.STAR_GLINT
                else -> ParticleShape.DROPLET
            }
            GlassParticle(
                angleRad = spreadAngle,
                speedFactor = when (shape) {
                    ParticleShape.RIBBON -> 0.40f + rng.nextFloat() * 0.48f
                    ParticleShape.GLASS_TILE -> 0.30f + rng.nextFloat() * 0.42f
                    ParticleShape.STAR_GLINT -> 0.34f + rng.nextFloat() * 0.54f
                    ParticleShape.DROPLET -> 0.22f + rng.nextFloat() * 0.58f
                },
                baseSizeDp = when (shape) {
                    ParticleShape.GLASS_TILE -> 8f + rng.nextFloat() * 7f
                    ParticleShape.RIBBON -> 9f + rng.nextFloat() * 8f
                    ParticleShape.STAR_GLINT -> 7f + rng.nextFloat() * 7f
                    ParticleShape.DROPLET -> 3.5f + rng.nextFloat() * 5.5f
                },
                rotationStart = rng.nextFloat() * 360f,
                rotationSpin = (rng.nextFloat() - 0.5f) * 320f,
                driftGravity = 0.08f + rng.nextFloat() * 0.14f,
                color = palette[rng.nextInt(palette.size)],
                shape = shape,
                delay = rng.nextFloat() * if (type == SaveCelebrationType.COLLAGE) 0.16f else 0.10f,
                lifeSpan = 0.64f + rng.nextFloat() * 0.36f,
            )
        }
    }

    val durationMs = when (type) {
        SaveCelebrationType.COLLAGE -> 1550
        SaveCelebrationType.GIF -> 1500
        SaveCelebrationType.VIDEO -> 1450
        SaveCelebrationType.PHOTO -> 1350
    }

    LaunchedEffect(triggerId) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        onFinished()
    }

    val t = progress.value

    // Subtle badge spring-pop timing (peaks early, dissolves gracefully before particles vanish)
    val badgeScale = when {
        t < 0.16f -> {
            val u = (t / 0.16f).coerceIn(0f, 1f)
            0.74f + 0.32f * (1f - (1f - u).pow(3))
        }
        t < 0.28f -> {
            val u = ((t - 0.16f) / 0.12f).coerceIn(0f, 1f)
            1.06f - 0.06f * u
        }
        else -> 1f + (t - 0.28f) * 0.04f
    }
    val badgeAlpha = when {
        t < 0.14f -> (t / 0.14f).coerceIn(0f, 1f)
        t < 0.64f -> 1f
        else -> (1f - FastOutLinearInEasing.transform(((t - 0.64f) / 0.28f).coerceIn(0f, 1f))).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("save_particle_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.46f)
            val minDim = size.minDimension

            // Soft specular ambient glow flash at burst origin
            if (t < 0.55f) {
                val glowT = (t / 0.55f).coerceIn(0f, 1f)
                val glowAlpha = (1f - glowT).pow(2) * (if (type == SaveCelebrationType.COLLAGE) 0.34f else 0.26f)
                val glowRadius = minDim * (0.14f + 0.34f * glowT)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = glowAlpha), Color.Transparent),
                        center = center,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = center,
                )
            }

            // Expanding liquid glass shockwave ring(s)
            drawGlassRing(
                center = center,
                rawT = t,
                start = 0f,
                duration = 0.62f,
                maxRadius = minDim * 0.46f,
                strokeWidthDp = 2.4f,
                color = Color.White,
                maxAlpha = 0.68f,
            )
            if (type == SaveCelebrationType.COLLAGE || type == SaveCelebrationType.GIF) {
                drawGlassRing(
                    center = center,
                    rawT = t,
                    start = 0.10f,
                    duration = 0.66f,
                    maxRadius = minDim * 0.54f,
                    strokeWidthDp = 1.6f,
                    color = Color(0xFFF6E3BC),
                    maxAlpha = 0.58f,
                )
            }

            // Individual 3D Liquid Glass particles
            particles.forEach { p ->
                val localT = ((t - p.delay) / p.lifeSpan).coerceIn(0f, 1f)
                if (localT <= 0f || localT >= 1f) return@forEach

                // Fast initial launch with silky exponential air-drag deceleration
                val easeOut = 1f - (1f - localT).pow(3.2f)
                val distance = minDim * p.speedFactor * easeOut
                val gravityOffset = minDim * p.driftGravity * localT * localT

                val pos = Offset(
                    x = center.x + cos(p.angleRad) * distance,
                    y = center.y + sin(p.angleRad) * distance + gravityOffset,
                )

                val alpha = when {
                    localT < 0.10f -> localT / 0.10f
                    localT < 0.55f -> 1f
                    else -> (1f - ((localT - 0.55f) / 0.45f)).pow(1.6f)
                }.coerceIn(0f, 1f)

                val sizePx = p.baseSizeDp.dp.toPx() * (0.85f + 0.35f * sin(localT * PI.toFloat()))
                val rotation = p.rotationStart + p.rotationSpin * easeOut

                when (p.shape) {
                    ParticleShape.DROPLET -> {
                        drawCircle(
                            color = p.color.copy(alpha = alpha * 0.90f),
                            radius = sizePx * 0.5f,
                            center = pos,
                        )
                        // Specular micro-dot inside larger droplets
                        if (p.baseSizeDp >= 6f) {
                            drawCircle(
                                color = Color.White.copy(alpha = alpha * 0.95f),
                                radius = sizePx * 0.18f,
                                center = Offset(pos.x - sizePx * 0.16f, pos.y - sizePx * 0.16f),
                            )
                        }
                    }
                    ParticleShape.STAR_GLINT -> {
                        rotate(degrees = rotation, pivot = pos) {
                            drawFourPointStar(
                                center = pos,
                                outerRadius = sizePx * 0.95f,
                                innerRadius = sizePx * 0.24f,
                                color = p.color.copy(alpha = alpha * 0.96f),
                            )
                        }
                    }
                    ParticleShape.GLASS_TILE -> {
                        rotate(degrees = rotation, pivot = pos) {
                            val half = sizePx * 0.5f
                            val topLeft = Offset(pos.x - half, pos.y - half)
                            val rectSize = Size(sizePx, sizePx)
                            val corner = CornerRadius(sizePx * 0.26f, sizePx * 0.26f)
                            drawRoundRect(
                                color = p.color.copy(alpha = alpha * 0.38f),
                                topLeft = topLeft,
                                size = rectSize,
                                cornerRadius = corner,
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = alpha * 0.88f),
                                topLeft = topLeft,
                                size = rectSize,
                                cornerRadius = corner,
                                style = Stroke(width = 1.2.dp.toPx()),
                            )
                        }
                    }
                    ParticleShape.RIBBON -> {
                        rotate(degrees = rotation, pivot = pos) {
                            val w = sizePx * 1.15f
                            val h = sizePx * 0.32f
                            drawRoundRect(
                                color = p.color.copy(alpha = alpha * 0.86f),
                                topLeft = Offset(pos.x - w * 0.5f, pos.y - h * 0.5f),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(h * 0.5f, h * 0.5f),
                            )
                        }
                    }
                }
            }
        }

        // Sleek centered frosted confirmation pill synced with the particle burst
        if (badgeAlpha > 0.01f) {
            val isDark = glass.isDark
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                        alpha = badgeAlpha
                        translationY = -24.dp.toPx()
                    }
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            if (isDark) {
                                listOf(Color(0xD8252E3E), Color(0xD8121722))
                            } else {
                                listOf(Color(0xE8FFFFFF), Color(0xD8E8EEF7))
                            },
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.88f),
                                Color(0xFFF6E3BC).copy(alpha = 0.52f),
                                Color.White.copy(alpha = 0.28f),
                            ),
                        ),
                        shape = RoundedCornerShape(50),
                    )
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF1D2634).copy(alpha = 0.12f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (type == SaveCelebrationType.COLLAGE || type == SaveCelebrationType.GIF) {
                            Icons.Rounded.AutoAwesome
                        } else {
                            Icons.Rounded.Check
                        },
                        contentDescription = null,
                        tint = if (isDark) Color.White else Color(0xFF10151E),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = stringResource(
                        when (type) {
                            SaveCelebrationType.COLLAGE -> R.string.save_celebration_collage
                            SaveCelebrationType.VIDEO -> R.string.save_celebration_video
                            SaveCelebrationType.GIF -> R.string.save_celebration_gif
                            SaveCelebrationType.PHOTO -> R.string.save_celebration_photo
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) Color.White else Color(0xFF10151E),
                )
            }
        }
    }
}

private fun DrawScope.drawGlassRing(
    center: Offset,
    rawT: Float,
    start: Float,
    duration: Float,
    maxRadius: Float,
    strokeWidthDp: Float,
    color: Color,
    maxAlpha: Float,
) {
    val localT = ((rawT - start) / duration).coerceIn(0f, 1f)
    if (localT <= 0f || localT >= 1f) return
    val ease = 1f - (1f - localT).pow(3f)
    val radius = maxRadius * (0.14f + 0.86f * ease)
    val alpha = (1f - localT).pow(1.8f) * maxAlpha
    val strokePx = strokeWidthDp.dp.toPx() * (1f - localT * 0.55f)
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = radius,
        center = center,
        style = Stroke(width = strokePx),
    )
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        quadraticTo(center.x + innerRadius * 0.35f, center.y - innerRadius * 0.35f, center.x + outerRadius, center.y)
        quadraticTo(center.x + innerRadius * 0.35f, center.y + innerRadius * 0.35f, center.x, center.y + outerRadius)
        quadraticTo(center.x - innerRadius * 0.35f, center.y + innerRadius * 0.35f, center.x - outerRadius, center.y)
        quadraticTo(center.x - innerRadius * 0.35f, center.y - innerRadius * 0.35f, center.x, center.y - outerRadius)
        close()
    }
    drawPath(path = path, color = color)
}
