package com.example.core.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class TouchEffectStyle(val label: String) {
    CIRCULAR_RIPPLE("Circular Ripple"),
    LIQUID_GLASS_HIGHLIGHT("Liquid Glass Highlight"),
    ELASTIC_PRESS("Elastic Press"),
    MINIMAL_FADE("Minimal Fade"),
    NO_ANIMATION("No Animation")
}

@Immutable
data class TouchEffectSettings(
    val enabled: Boolean = true,
    val style: TouchEffectStyle = TouchEffectStyle.LIQUID_GLASS_HIGHLIGHT,
    val rippleColorHex: Long = 0xFFFFFFFF,
    val rippleOpacity: Float = 0.28f,
    val rippleSizeScale: Float = 1.0f,
    val animationDurationMs: Int = 200,
    val pressScale: Float = 0.95f,
    val highlightIntensity: Float = 0.22f,
    val hapticFeedback: Boolean = true
) {
    companion object {
        val COLOR_PRESETS = listOf(
            0xFFFFFFFF, // Pure White Glass
            0xFF087FDC, // Liquid Blue
            0xFF28CD41, // Call Green
            0xFF5E5CE6, // Indigo Glow
            0xFF00B4D8, // Crystal Aqua
            0xFFFF9500  // Warm Amber
        )
    }
}

val LocalTouchEffectSettings = staticCompositionLocalOf { TouchEffectSettings() }
