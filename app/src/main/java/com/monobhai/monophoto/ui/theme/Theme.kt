package com.monobhai.monophoto.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class BackdropMode(val label: String) {
    AMBIENT_AURORA("Silver Mist"),
    SYSTEM_BLURRED("System Blurred"),
}

enum class CardStyle(val label: String) {
    LIQUID_3D("3D Glass"),
    FROSTED_DARK("Frosted Dark"),
    CLASSIC("Classic"),
}

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("Name"),
}

@Immutable
data class MonoGlassSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val backdropMode: BackdropMode = BackdropMode.AMBIENT_AURORA,
    val blurIntensity: Float = 0.72f,
    val backdropOpacity: Float = 0.85f,
    val glassTransparency: Float = 0.58f,
    val specularHighlight: Float = 1.0f,
    val glowOnTouch: Boolean = true,
    val gridColumns: Int = 3,
    val cardStyle: CardStyle = CardStyle.LIQUID_3D,
    val sortOrder: SortOrder = SortOrder.NEWEST,
)

@Immutable
data class MonoGlassPalette(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val bloomPrimary: Color,
    val bloomSecondary: Color,
    val bloomTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassStrongTop: Color,
    val glassStrongBottom: Color,
    val glassPillTop: Color,
    val glassPillBottom: Color,
    val glassActiveFillTop: Color,
    val glassActiveFillBottom: Color,
    val rimBright: Color,
    val rimMid: Color,
    val rimSubtle: Color,
    val rimHighlight: Color,
    val glowTint: Color,
    val innerShadowTop: Color,
    val innerShadowBottom: Color,
    val shadowColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val iconActive: Color,
    val iconInactive: Color,
    val danger: Color,
    val chipFill: Color,
    val tilePlaceholder: Color,
    val sliderTrack: Color,
    val sliderActive: Color,
    val sheenColor: Color,
)

private val DarkGlassPalette = MonoGlassPalette(
    isDark = true,
    canvasTop = Color(0xFF0C1017),
    canvasMid = Color(0xFF141A24),
    canvasBottom = Color(0xFF0B0E15),
    bloomPrimary = Color(0xFF5E779A),
    bloomSecondary = Color(0xFF6B6561),
    bloomTertiary = Color(0xFF334763),
    glassFillTop = Color(0xFF1D2430).copy(alpha = 0.46f),
    glassFillBottom = Color(0xFF10151F).copy(alpha = 0.36f),
    glassStrongTop = Color(0xFF222A38).copy(alpha = 0.58f),
    glassStrongBottom = Color(0xFF131823).copy(alpha = 0.48f),
    glassPillTop = Color(0xFF232C3B).copy(alpha = 0.60f),
    glassPillBottom = Color(0xFF131924).copy(alpha = 0.50f),
    glassActiveFillTop = Color(0xFFD4E3F7).copy(alpha = 0.26f),
    glassActiveFillBottom = Color(0xFF9AB4D6).copy(alpha = 0.14f),
    rimBright = Color(0xFFDCE9FA).copy(alpha = 0.72f),
    rimMid = Color(0xFF9EB4D2).copy(alpha = 0.26f),
    rimSubtle = Color(0xFF7B93B4).copy(alpha = 0.18f),
    rimHighlight = Color(0xFFD6E5F8),
    glowTint = Color(0xFFCDE0F7),
    innerShadowTop = Color(0xFF06090F).copy(alpha = 0.38f),
    innerShadowBottom = Color(0xFF04060A).copy(alpha = 0.54f),
    shadowColor = Color(0xE0000000),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    iconActive = Color(0xFFF6F9FF),
    iconInactive = Color(0xFFB7C2D4),
    danger = SubtleDangerDark,
    chipFill = Color(0xFF9EB4D2).copy(alpha = 0.14f),
    tilePlaceholder = Color(0xFF161C26),
    sliderTrack = Color.Black.copy(alpha = 0.48f),
    sliderActive = Color(0xFFE5EFFC),
    sheenColor = Color(0xFFD6E5F8).copy(alpha = 0.22f),
)

private val LightGlassPalette = MonoGlassPalette(
    isDark = false,
    canvasTop = SlateBase,
    canvasMid = SlateMid,
    canvasBottom = SlateDeep,
    bloomPrimary = Color(0xFFC2D0E2),     // Soft silver slate-blue highlight
    bloomSecondary = Color(0xFFC8BDB2),   // Warm stone / taupe glow
    bloomTertiary = Color(0xFF566B86),    // Deep muted blue depth well
    glassFillTop = Color.White.copy(alpha = 0.28f),
    glassFillBottom = Color.White.copy(alpha = 0.18f),
    glassStrongTop = Color.White.copy(alpha = 0.34f),
    glassStrongBottom = Color.White.copy(alpha = 0.24f),
    glassPillTop = Color.White.copy(alpha = 0.34f),
    glassPillBottom = Color.White.copy(alpha = 0.24f),
    glassActiveFillTop = Color.White.copy(alpha = 0.60f),
    glassActiveFillBottom = Color.White.copy(alpha = 0.36f),
    rimBright = Color.White.copy(alpha = 0.98f),
    rimMid = Color.White.copy(alpha = 0.50f),
    rimSubtle = Color.White.copy(alpha = 0.24f),
    rimHighlight = Color(0xFFFFFFFF),
    glowTint = Color(0xFFFFFFFF),
    innerShadowTop = Color.White.copy(alpha = 0.28f),
    innerShadowBottom = Color(0xFF283448).copy(alpha = 0.08f),
    shadowColor = Color(0x52101828),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    iconActive = LightTextPrimary,
    iconInactive = LightTextSecondary,
    danger = SubtleDangerLight,
    chipFill = Color.White.copy(alpha = 0.24f),
    tilePlaceholder = Color(0xFF6B788B),
    sliderTrack = Color(0xFF141B26).copy(alpha = 0.44f),
    sliderActive = Color.White,
    sheenColor = Color.White.copy(alpha = 0.48f),
)

val LocalMonoGlass = staticCompositionLocalOf { DarkGlassPalette }
val LocalGlassSettings = staticCompositionLocalOf { MonoGlassSettings() }

private val DarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF0E1014),
    secondary = GlassNeutralSilver,
    onSecondary = Color(0xFF0E1014),
    tertiary = GlassNeutralMist,
    onTertiary = Color(0xFF0E1014),
    background = ObsidianBase,
    onBackground = DarkTextPrimary,
    surface = ObsidianMid,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianDeep,
    onSurfaceVariant = DarkTextSecondary,
    error = SubtleDangerDark,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = LightTextPrimary,
    onPrimary = Color.White,
    secondary = LightTextSecondary,
    onSecondary = Color.White,
    tertiary = LightTextTertiary,
    onTertiary = Color.White,
    background = SlateBase,
    onBackground = LightTextPrimary,
    surface = SlateMid,
    onSurface = LightTextPrimary,
    surfaceVariant = SlateDeep,
    onSurfaceVariant = LightTextSecondary,
    error = SubtleDangerLight,
    onError = Color.White,
)

private val MonoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MonoPhotoTheme(
    glassSettings: MonoGlassSettings = MonoGlassSettings(),
    content: @Composable () -> Unit,
) {
    val isDark = when (glassSettings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val glassPalette = if (isDark) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(
        LocalMonoGlass provides glassPalette,
        LocalGlassSettings provides glassSettings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonoPhotoTypography,
            shapes = MonoShapes,
            content = content,
        )
    }
}
