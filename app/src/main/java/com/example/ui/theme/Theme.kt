package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AccentTheme
import com.example.model.AppLanguage
import com.example.model.GlassStyle
import com.example.model.GlassThemeMode
import com.example.model.GlassTransparency

@Immutable
data class SonoraGlassTokens(
    val isDark: Boolean = true,
    val glassStyle: GlassStyle = GlassStyle.LIQUID,
    val transparency: GlassTransparency = GlassTransparency.BALANCED,
    val backdropColor: Color = Color(0xFF0A0A0C),
    val glassSurfaceColor: Color = Color(0x6B15161D),
    val panelSurfaceColor: Color = Color(0xB8181921),
    val chipSurfaceColor: Color = Color(0x28FFFFFF),
    val primaryText: Color = Color.White,
    val secondaryText: Color = Color(0xB8FFFFFF),
    val tertiaryText: Color = Color(0x78FFFFFF),
    val specularTopLeft: Color = Color(0x3DFFFFFF),
    val specularBottomRight: Color = Color(0x14FFFFFF),
    val dividerColor: Color = Color(0x1AFFFFFF),
    val ambientGlowStrength: Float = 1.0f,
    val sheenAlpha: Float = 0.14f
) {
    val isLiquid: Boolean get() = glassStyle == GlassStyle.LIQUID
    val isLight: Boolean get() = !isDark
}

val LocalSonoraAccent = staticCompositionLocalOf { AccentTheme.APPLE_RED }
val LocalSonoraThemeMode = staticCompositionLocalOf { GlassThemeMode.DARK }
val LocalSonoraGlassTokens = staticCompositionLocalOf { SonoraGlassTokens() }

val SonoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonoraTheme(
    themeMode: GlassThemeMode = GlassThemeMode.DARK,
    glassStyle: GlassStyle = GlassStyle.LIQUID,
    glassTransparency: GlassTransparency = GlassTransparency.BALANCED,
    accentTheme: AccentTheme = AccentTheme.APPLE_RED,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        GlassThemeMode.DARK -> true
        GlassThemeMode.LIGHT -> false
        GlassThemeMode.AUTO -> systemDark
    }
    val isLiquid = glassStyle == GlassStyle.LIQUID

    val animSpecColor = tween<Color>(durationMillis = 360)
    val animSpecFloat = tween<Float>(durationMillis = 360)

    val backdropColor by animateColorAsState(
        targetValue = if (isDark) Color(0xFF0A0A0C) else Color(0xFFF4F5F7),
        animationSpec = animSpecColor,
        label = "glass_backdrop"
    )

    // Base tint alpha adapts dynamically to Clear / Balanced / Frosted while keeping legibility crisp
    val baseGlassAlpha = if (isDark) glassTransparency.darkTintAlpha else glassTransparency.lightTintAlpha
    val panelAlpha = (baseGlassAlpha + if (isDark) 0.28f else 0.24f).coerceAtMost(0.92f)

    val glassSurfaceColor by animateColorAsState(
        targetValue = if (isDark) {
            Color(0xFF14151D).copy(alpha = baseGlassAlpha)
        } else {
            Color(0xFFFFFFFF).copy(alpha = baseGlassAlpha)
        },
        animationSpec = animSpecColor,
        label = "glass_surface"
    )

    val panelSurfaceColor by animateColorAsState(
        targetValue = if (isDark) {
            Color(0xFF161720).copy(alpha = panelAlpha)
        } else {
            Color(0xFFFCFDFF).copy(alpha = panelAlpha)
        },
        animationSpec = animSpecColor,
        label = "panel_surface"
    )

    val chipSurfaceColor by animateColorAsState(
        targetValue = if (isDark) {
            Color.White.copy(alpha = (baseGlassAlpha * 0.34f).coerceIn(0.08f, 0.24f))
        } else {
            Color.White.copy(alpha = (baseGlassAlpha + 0.16f).coerceIn(0.45f, 0.88f))
        },
        animationSpec = animSpecColor,
        label = "chip_surface"
    )

    val primaryText by animateColorAsState(
        targetValue = if (isDark) Color.White else Color(0xFF12131A),
        animationSpec = animSpecColor,
        label = "primary_text"
    )

    val secondaryText by animateColorAsState(
        targetValue = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF494D5C),
        animationSpec = animSpecColor,
        label = "secondary_text"
    )

    val tertiaryText by animateColorAsState(
        targetValue = if (isDark) Color.White.copy(alpha = 0.48f) else Color(0xFF6F7485),
        animationSpec = animSpecColor,
        label = "tertiary_text"
    )

    val specularTopLeft by animateColorAsState(
        targetValue = when {
            isDark && isLiquid -> Color.White.copy(alpha = 0.24f)
            isDark && !isLiquid -> Color.White.copy(alpha = 0.15f)
            !isDark && isLiquid -> Color.White.copy(alpha = 0.85f)
            else -> Color.White.copy(alpha = 0.58f)
        },
        animationSpec = animSpecColor,
        label = "specular_top_left"
    )

    val specularBottomRight by animateColorAsState(
        targetValue = when {
            isDark && isLiquid -> Color.White.copy(alpha = 0.08f)
            isDark && !isLiquid -> Color.White.copy(alpha = 0.05f)
            !isDark && isLiquid -> Color(0xFF1A1E2E).copy(alpha = 0.10f)
            else -> Color(0xFF1A1E2E).copy(alpha = 0.08f)
        },
        animationSpec = animSpecColor,
        label = "specular_bottom_right"
    )

    val dividerColor by animateColorAsState(
        targetValue = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1A1E2E).copy(alpha = 0.09f),
        animationSpec = animSpecColor,
        label = "divider_color"
    )

    val ambientGlowStrength by animateFloatAsState(
        targetValue = when (glassTransparency) {
            GlassTransparency.CLEAR -> if (isLiquid) 1.25f else 1.05f
            GlassTransparency.BALANCED -> if (isLiquid) 1.05f else 0.88f
            GlassTransparency.FROSTED -> if (isLiquid) 0.78f else 0.65f
        },
        animationSpec = animSpecFloat,
        label = "ambient_glow_strength"
    )

    val sheenAlpha by animateFloatAsState(
        targetValue = when {
            isLiquid && isDark -> 0.15f
            isLiquid && !isDark -> 0.45f
            !isLiquid && isDark -> 0.05f
            else -> 0.18f
        },
        animationSpec = animSpecFloat,
        label = "sheen_alpha"
    )

    val glassTokens = SonoraGlassTokens(
        isDark = isDark,
        glassStyle = glassStyle,
        transparency = glassTransparency,
        backdropColor = backdropColor,
        glassSurfaceColor = glassSurfaceColor,
        panelSurfaceColor = panelSurfaceColor,
        chipSurfaceColor = chipSurfaceColor,
        primaryText = primaryText,
        secondaryText = secondaryText,
        tertiaryText = tertiaryText,
        specularTopLeft = specularTopLeft,
        specularBottomRight = specularBottomRight,
        dividerColor = dividerColor,
        ambientGlowStrength = ambientGlowStrength,
        sheenAlpha = sheenAlpha
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentTheme.primary,
            onPrimary = TextPrimary,
            primaryContainer = accentTheme.primary.copy(alpha = 0.22f),
            onPrimaryContainer = accentTheme.bright,
            secondary = accentTheme.bright,
            onSecondary = TextPrimary,
            secondaryContainer = ElevatedCharcoal,
            onSecondaryContainer = TextPrimary,
            tertiary = MidnightAccent,
            onTertiary = TextPrimary,
            background = backdropColor,
            onBackground = primaryText,
            surface = CharcoalSurface,
            onSurface = primaryText,
            surfaceVariant = ElevatedCharcoal,
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = ObsidianBlack,
            surfaceContainerLow = CharcoalSurface,
            surfaceContainer = ElevatedCharcoal,
            surfaceContainerHigh = SubtleSurface,
            outline = specularTopLeft,
            outlineVariant = GlassWhiteFaint
        )
    } else {
        lightColorScheme(
            primary = accentTheme.primary,
            onPrimary = Color.White,
            primaryContainer = accentTheme.primary.copy(alpha = 0.14f),
            onPrimaryContainer = accentTheme.primary,
            secondary = accentTheme.bright,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE9ECF5),
            onSecondaryContainer = Color(0xFF14151C),
            tertiary = MidnightAccent,
            onTertiary = Color.White,
            background = backdropColor,
            onBackground = primaryText,
            surface = Color(0xFFFAFBFE),
            onSurface = primaryText,
            surfaceVariant = Color(0xFFE6EAF4),
            onSurfaceVariant = secondaryText,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF6F7FB),
            surfaceContainer = Color(0xFFECEFF7),
            surfaceContainerHigh = Color(0xFFE2E6F2),
            outline = Color(0x28000000),
            outlineVariant = Color(0x16000000)
        )
    }

    val strings = sonoraStringsFor(language)
    val typography = sonoraTypographyFor(language)

    CompositionLocalProvider(
        LocalSonoraAccent provides accentTheme,
        LocalSonoraThemeMode provides themeMode,
        LocalSonoraGlassTokens provides glassTokens,
        LocalSonoraStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SonoraShapes,
            content = content
        )
    }
}
