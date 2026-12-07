package com.example.core.camera

enum class CameraMode(val label: String, val description: String) {
    PHOTO("PHOTO", "High-fidelity still capture with neural enhancements"),
    VIDEO("VIDEO", "Cinematic 1080p/4K recording with synchronized effects"),
    PRO("PRO", "Manual exposure, ISO, focus distance, and live histogram"),
    BEAUTY("BEAUTY", "Real-time face mesh tracking & TikTok-style retouch"),
    EFFECTS("EFFECTS", "GPU-accelerated color grading & stylistic shaders")
}

enum class FlashMode(val label: String) {
    OFF("Off"),
    ON("On"),
    AUTO("Auto"),
    TORCH("Torch")
}

enum class CameraAspectRatio(val label: String, val ratio: Float) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_1_1("1:1", 1f),
    RATIO_FULL("FULL", 0f)
}

enum class TimerMode(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    SEC_3(3, "3s"),
    SEC_10(10, "10s")
}

enum class WhiteBalancePreset(val label: String, val kelvin: Int) {
    AUTO("Auto", 5000),
    DAYLIGHT("Daylight (5500K)", 5500),
    CLOUDY("Cloudy (6500K)", 6500),
    TUNGSTEN("Incandescent (3200K)", 3200),
    FLUORESCENT("Fluorescent (4000K)", 4000)
}

data class ProSettings(
    val exposureCompensation: Int = 0, // steps e.g. -6 to +6
    val minExposure: Int = -6,
    val maxExposure: Int = 6,
    val exposureStep: Float = 0.5f,
    val iso: String = "AUTO",
    val whiteBalance: WhiteBalancePreset = WhiteBalancePreset.AUTO,
    val manualFocusDistance: Float = 0.5f, // 0f (macro) to 1f (infinity)
    val isManualFocusEnabled: Boolean = false
)

data class BeautySettings(
    val isEnabled: Boolean = true,
    val smoothing: Float = 0.65f,      // 0.0 to 1.0 (Skin smoothing)
    val contourSlimming: Float = 0.40f, // 0.0 to 1.0 (Face contouring)
    val eyeBrightening: Float = 0.45f,  // 0.0 to 1.0 (Eye enlargement & brighten)
    val teethWhitening: Float = 0.35f,  // 0.0 to 1.0 (Teeth whitening)
    val softWarmth: Float = 0.30f,      // 0.0 to 1.0 (Warm blush tone)
    val showWireframeMesh: Boolean = true,
    val showLandmarkPoints: Boolean = false
)
