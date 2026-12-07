package com.example.core.effects

import androidx.compose.ui.graphics.ColorMatrix

data class CameraEffect(
    val id: String,
    val name: String,
    val category: EffectCategory,
    val description: String,
    val colorMatrixValues: FloatArray,
    val defaultIntensity: Float = 1.0f
) {
    fun toComposeColorMatrix(intensity: Float = 1.0f): ColorMatrix {
        if (intensity >= 0.99f) {
            return ColorMatrix(colorMatrixValues)
        }
        // Lerp between identity matrix and effect matrix based on intensity
        val identity = FloatArray(20) { index ->
            if (index % 6 == 0 && index < 20) 1f else 0f
        }
        val blended = FloatArray(20) { index ->
            identity[index] + (colorMatrixValues[index] - identity[index]) * intensity
        }
        return ColorMatrix(blended)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as CameraEffect
        return id == other.id
    }

    override fun hashCode(): Int {
        return id.hashCode()
    }
}

enum class EffectCategory {
    COLOR_PRESET,
    CINEMATIC,
    STYLIZED,
    VINTAGE
}

object EffectCatalog {
    val NONE = CameraEffect(
        id = "none",
        name = "True Tone",
        category = EffectCategory.COLOR_PRESET,
        description = "Unfiltered natural camera output",
        colorMatrixValues = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    val TEAL_ORANGE = CameraEffect(
        id = "teal_orange",
        name = "Cinematic",
        category = EffectCategory.CINEMATIC,
        description = "Blockbuster teal shadows with vibrant warm skin tones",
        colorMatrixValues = floatArrayOf(
            1.25f, 0.05f, -0.15f, 0f, 15f,
            -0.05f, 1.15f, 0.10f, 0f, -5f,
            -0.20f, 0.15f, 1.35f, 0f, 25f,
            0f,     0f,    0f,    1f, 0f
        )
    )

    val CYBERPUNK = CameraEffect(
        id = "cyberpunk",
        name = "Cyberpunk",
        category = EffectCategory.STYLIZED,
        description = "Electric neon cyan highlights with deep magenta shadows",
        colorMatrixValues = floatArrayOf(
            1.40f, -0.15f, 0.20f, 0f, 25f,
            -0.10f, 0.90f, 0.25f, 0f, -10f,
            0.30f,  0.10f, 1.50f, 0f, 30f,
            0f,     0f,    0f,    1f, 0f
        )
    )

    val TOKYO_NOIR = CameraEffect(
        id = "tokyo_noir",
        name = "Tokyo Noir",
        category = EffectCategory.CINEMATIC,
        description = "High-contrast monochrome street photography",
        colorMatrixValues = floatArrayOf(
            0.33f * 1.3f, 0.59f * 1.3f, 0.11f * 1.3f, 0f, -25f,
            0.33f * 1.3f, 0.59f * 1.3f, 0.11f * 1.3f, 0f, -25f,
            0.33f * 1.3f, 0.59f * 1.3f, 0.11f * 1.3f, 0f, -25f,
            0f,           0f,           0f,           1f, 0f
        )
    )

    val VINTAGE_70S = CameraEffect(
        id = "vintage_70s",
        name = "Vintage 70s",
        category = EffectCategory.VINTAGE,
        description = "Warm faded Kodachrome film stock with golden cast",
        colorMatrixValues = floatArrayOf(
            1.15f, 0.10f, 0.00f, 0f, 20f,
            0.05f, 1.05f, 0.05f, 0f, 10f,
            -0.10f, 0.05f, 0.85f, 0f, -15f,
            0f,     0f,    0f,    1f, 0f
        )
    )

    val GOLDEN_HOUR = CameraEffect(
        id = "golden_hour",
        name = "Golden Hour",
        category = EffectCategory.COLOR_PRESET,
        description = "Sunset amber glow and warm radiant skin highlights",
        colorMatrixValues = floatArrayOf(
            1.25f, 0.15f, -0.05f, 0f, 30f,
            0.05f, 1.10f, 0.00f,  0f, 15f,
            -0.15f, -0.05f, 0.80f, 0f, -20f,
            0f,     0f,    0f,    1f, 0f
        )
    )

    val EMERALD_MINT = CameraEffect(
        id = "emerald_mint",
        name = "Emerald",
        category = EffectCategory.COLOR_PRESET,
        description = "Lush deep foliage greens with moody cool shadows",
        colorMatrixValues = floatArrayOf(
            0.90f, 0.05f, 0.00f, 0f, -10f,
            0.10f, 1.30f, 0.05f, 0f, 20f,
            0.05f, 0.10f, 1.15f, 0f, 15f,
            0f,    0f,    0f,    1f, 0f
        )
    )

    val PASTEL_DREAM = CameraEffect(
        id = "pastel_dream",
        name = "Pastel Dream",
        category = EffectCategory.STYLIZED,
        description = "Diffused soft lighting with gentle pastel tone curve",
        colorMatrixValues = floatArrayOf(
            0.95f, 0.10f, 0.10f, 0f, 25f,
            0.05f, 0.95f, 0.10f, 0f, 25f,
            0.10f, 0.05f, 1.05f, 0f, 30f,
            0f,    0f,    0f,    1f, 0f
        )
    )

    val THERMAL = CameraEffect(
        id = "thermal",
        name = "Thermal Vision",
        category = EffectCategory.STYLIZED,
        description = "Infrared false-color spectrum heat mapping",
        colorMatrixValues = floatArrayOf(
            1.8f, -0.6f, -0.4f, 0f, 40f,
            -0.3f, 1.2f, -0.2f, 0f, -20f,
            -0.5f, -0.3f, 2.0f, 0f, 50f,
            0f,    0f,    0f,   1f, 0f
        )
    )

    val ALL_EFFECTS = listOf(
        NONE,
        TEAL_ORANGE,
        CYBERPUNK,
        TOKYO_NOIR,
        VINTAGE_70S,
        GOLDEN_HOUR,
        EMERALD_MINT,
        PASTEL_DREAM,
        THERMAL
    )
}
