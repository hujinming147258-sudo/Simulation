package com.liquidgeo.app.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.liquidgeo.app.data.model.GlassSettings
import com.liquidgeo.app.data.model.ThemePalette
import com.liquidgeo.app.data.model.ThemePreset

@Immutable
data class GlassThemeState(
    val preset: ThemePreset = ThemePreset.SKY_GLASS,
    val settings: GlassSettings = GlassSettings()
) {
    val activePalette: ThemePalette
        get() = preset.paletteFor(settings.isDarkForTheme(preset))
    val isDark: Boolean get() = activePalette.isDark
    val primaryText: Color get() = if (isDark) Color(0xFFECEFF4) else Color(0xFF18181B)
    val secondaryText: Color get() = if (isDark) Color(0xFF9AA4B8) else Color(0xFF64748B)
    val cardBg: Color get() = activePalette.cardBg
    val subSurfaceBg: Color get() = activePalette.subSurfaceBg
    val borderColor: Color get() = activePalette.borderColor
    val chromeSurfaceColor: Color
        get() = if (isDark) {
            Color(0xFF161A23).copy(alpha = 0.62f + 0.16f * settings.glassStrength)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.64f + 0.16f * settings.glassStrength)
        }
    val cardSurfaceColor: Color get() = activePalette.cardBg
    val accentColor: Color get() = activePalette.accent
}

val LocalGlassBackdrop = compositionLocalOf<Backdrop> { emptyBackdrop() }
val LocalGlassTheme = compositionLocalOf { GlassThemeState() }

@Composable
fun LiquidAtmosphericBackground(
    preset: ThemePreset,
    isDark: Boolean = preset.isDark,
    modifier: Modifier = Modifier
) {
    val palette = preset.paletteFor(isDark)
    val bgTop by animateColorAsState(palette.bgTop, spring(stiffness = 220f), label = "bgTop")
    val bgBottom by animateColorAsState(palette.bgBottom, spring(stiffness = 220f), label = "bgBottom")

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(bgTop, bgBottom)
            )
        )
    }
}
