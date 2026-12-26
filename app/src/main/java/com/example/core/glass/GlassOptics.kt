package com.example.core.glass

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.util.Locale

enum class GlassPreset(
    val displayName: String,
    val description: String
) {
    BALANCED("Balanced Glass", "Default · soft frost, balanced iOS 27 clarity"),
    CRYSTAL("Crystal", "Razor-clear lens with vivid dispersion"),
    FROSTED("Frosted", "Maximum legibility with dense frost"),
    CLASSIC("Classic", "Light frost, crisp rim, minimal tint"),
    BOLD("Bold", "Wide lens, rich saturation, deep tint"),
    CUSTOM("Custom", "User-adjusted optics parameters")
}

enum class RenderQuality(val label: String) {
    MINIMAL("Minimal"),
    STANDARD("Standard"),
    PREMIUM("Premium")
}

enum class RimGlow(val label: String) {
    OFF("Off"),
    SUBTLE("Subtle"),
    VIVID("Vivid")
}

@Immutable
data class GlassOptics(
    val preset: GlassPreset = GlassPreset.BALANCED,
    val frost: Float = 14f,
    val blurSigma: Float = 14f,
    val refractionDepth: Float = 0.85f,
    val dispersion: Float = 0.25f,
    val saturation: Float = 1.15f,
    val refractiveIndex: Float = 1.24f,
    val lensLight: Float = 0.35f,
    val dynamicTint: Boolean = true,
    val renderQuality: RenderQuality = RenderQuality.MINIMAL,
    val rimGlow: RimGlow = RimGlow.SUBTLE
) {
    fun toPrettyJson(): String {
        val obj = JSONObject()
        obj.put("preset", preset.name)
        obj.put("frost", String.format(Locale.US, "%.2f", frost).toDouble())
        obj.put("blurSigma", String.format(Locale.US, "%.2f", blurSigma).toDouble())
        obj.put("refractionDepth", String.format(Locale.US, "%.2f", refractionDepth).toDouble())
        obj.put("dispersion", String.format(Locale.US, "%.2f", dispersion).toDouble())
        obj.put("saturation", String.format(Locale.US, "%.2f", saturation).toDouble())
        obj.put("refractiveIndex", String.format(Locale.US, "%.2f", refractiveIndex).toDouble())
        obj.put("lensLight", String.format(Locale.US, "%.2f", lensLight).toDouble())
        obj.put("dynamicTint", dynamicTint)
        obj.put("renderQuality", renderQuality.name)
        obj.put("rimGlow", rimGlow.name)
        return obj.toString(2)
    }

    companion object {
        const val FROST_MIN = 0f
        const val FROST_MAX = 30f
        const val BLUR_MIN = 0f
        const val BLUR_MAX = 30f
        const val REFRACTION_MIN = 0f
        const val REFRACTION_MAX = 2f
        const val DISPERSION_MIN = 0f
        const val DISPERSION_MAX = 1f
        const val SATURATION_MIN = 0f
        const val SATURATION_MAX = 2f
        const val INDEX_MIN = 1.0f
        const val INDEX_MAX = 1.8f
        const val LIGHT_MIN = 0f
        const val LIGHT_MAX = 1f

        fun fromJson(raw: String): Result<GlassOptics> {
            return runCatching {
                val obj = JSONObject(raw.trim())
                if (obj.length() == 0) {
                    throw IllegalArgumentException("JSON object is empty.")
                }
                val presetName = obj.optString("preset", GlassPreset.CUSTOM.name)
                val preset = GlassPreset.entries.find { it.name.equals(presetName, ignoreCase = true) }
                    ?: throw IllegalArgumentException("Unknown preset: $presetName")

                val frost = readBoundedFloat(obj, "frost", 14f, FROST_MIN, FROST_MAX)
                val blur = readBoundedFloat(obj, "blurSigma", 14f, BLUR_MIN, BLUR_MAX)
                val refraction = readBoundedFloat(obj, "refractionDepth", 0.85f, REFRACTION_MIN, REFRACTION_MAX)
                val dispersion = readBoundedFloat(obj, "dispersion", 0.25f, DISPERSION_MIN, DISPERSION_MAX)
                val saturation = readBoundedFloat(obj, "saturation", 1.15f, SATURATION_MIN, SATURATION_MAX)
                val refractiveIndex = readBoundedFloat(obj, "refractiveIndex", 1.24f, INDEX_MIN, INDEX_MAX)
                val lensLight = readBoundedFloat(obj, "lensLight", 0.35f, LIGHT_MIN, LIGHT_MAX)

                val dynamicTint = if (obj.has("dynamicTint")) {
                    val v = obj.get("dynamicTint")
                    if (v is Boolean) v else throw IllegalArgumentException("dynamicTint must be boolean.")
                } else true

                val rqName = obj.optString("renderQuality", RenderQuality.MINIMAL.name)
                val renderQuality = RenderQuality.entries.find { it.name.equals(rqName, ignoreCase = true) }
                    ?: throw IllegalArgumentException("Invalid renderQuality: $rqName")

                val glowName = obj.optString("rimGlow", RimGlow.SUBTLE.name)
                val rimGlow = RimGlow.entries.find { it.name.equals(glowName, ignoreCase = true) }
                    ?: throw IllegalArgumentException("Invalid rimGlow: $glowName")

                GlassOptics(
                    preset = preset,
                    frost = frost,
                    blurSigma = blur,
                    refractionDepth = refraction,
                    dispersion = dispersion,
                    saturation = saturation,
                    refractiveIndex = refractiveIndex,
                    lensLight = lensLight,
                    dynamicTint = dynamicTint,
                    renderQuality = renderQuality,
                    rimGlow = rimGlow
                )
            }
        }

        private fun readBoundedFloat(
            obj: JSONObject,
            key: String,
            defaultValue: Float,
            min: Float,
            max: Float
        ): Float {
            if (!obj.has(key)) return defaultValue
            val number = obj.getDouble(key).toFloat()
            if (number.isNaN() || number.isInfinite() || number < min || number > max) {
                throw IllegalArgumentException("$key must be between $min and $max.")
            }
            return number
        }
    }
}
