package com.example.core.glass

object GlassDefaults {
    val Balanced = GlassOptics(
        preset = GlassPreset.BALANCED,
        frost = 14f,
        blurSigma = 14f,
        refractionDepth = 0.85f,
        dispersion = 0.25f,
        saturation = 1.15f,
        refractiveIndex = 1.24f,
        lensLight = 0.35f,
        dynamicTint = true,
        renderQuality = RenderQuality.MINIMAL,
        rimGlow = RimGlow.SUBTLE
    )

    val Crystal = GlassOptics(
        preset = GlassPreset.CRYSTAL,
        frost = 5f,
        blurSigma = 6f,
        refractionDepth = 1.45f,
        dispersion = 0.72f,
        saturation = 1.35f,
        refractiveIndex = 1.52f,
        lensLight = 0.62f,
        dynamicTint = true,
        renderQuality = RenderQuality.PREMIUM,
        rimGlow = RimGlow.VIVID
    )

    val Frosted = GlassOptics(
        preset = GlassPreset.FROSTED,
        frost = 26f,
        blurSigma = 24f,
        refractionDepth = 0.45f,
        dispersion = 0.08f,
        saturation = 0.95f,
        refractiveIndex = 1.12f,
        lensLight = 0.24f,
        dynamicTint = true,
        renderQuality = RenderQuality.STANDARD,
        rimGlow = RimGlow.SUBTLE
    )

    val Classic = GlassOptics(
        preset = GlassPreset.CLASSIC,
        frost = 10f,
        blurSigma = 10f,
        refractionDepth = 0.60f,
        dispersion = 0.14f,
        saturation = 1.05f,
        refractiveIndex = 1.18f,
        lensLight = 0.28f,
        dynamicTint = false,
        renderQuality = RenderQuality.MINIMAL,
        rimGlow = RimGlow.OFF
    )

    val Bold = GlassOptics(
        preset = GlassPreset.BOLD,
        frost = 18f,
        blurSigma = 20f,
        refractionDepth = 1.75f,
        dispersion = 0.58f,
        saturation = 1.72f,
        refractiveIndex = 1.62f,
        lensLight = 0.55f,
        dynamicTint = true,
        renderQuality = RenderQuality.PREMIUM,
        rimGlow = RimGlow.VIVID
    )

    fun forPreset(preset: GlassPreset): GlassOptics = when (preset) {
        GlassPreset.BALANCED -> Balanced
        GlassPreset.CRYSTAL -> Crystal
        GlassPreset.FROSTED -> Frosted
        GlassPreset.CLASSIC -> Classic
        GlassPreset.BOLD -> Bold
        GlassPreset.CUSTOM -> Balanced
    }

    val selectablePresets = listOf(
        GlassPreset.BALANCED,
        GlassPreset.CRYSTAL,
        GlassPreset.FROSTED,
        GlassPreset.CLASSIC,
        GlassPreset.BOLD
    )
}
