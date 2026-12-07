package com.example.core.performance

data class TelemetrySnapshot(
    val fps: Float = 30.0f,
    val trackingLatencyMs: Long = 18L,
    val totalFrames: Long = 0L,
    val droppedFrames: Long = 0L,
    val dropRatePercent: Float = 0.0f,
    val thermalState: ThermalStatusLevel = ThermalStatusLevel.NORMAL,
    val usedMemoryMb: Long = 42L,
    val maxMemoryMb: Long = 256L,
    val isRecordingActive: Boolean = false,
    val recordingDurationSec: Long = 0L
)

enum class ThermalStatusLevel(val label: String, val isThrottled: Boolean) {
    NORMAL("Normal (Cool)", false),
    LIGHT("Light (Nominal)", false),
    MODERATE("Moderate (Warm)", false),
    SEVERE("Severe (Throttled)", true),
    CRITICAL("Critical (Cooldown Required)", true)
}

data class QualityGateResult(
    val name: String,
    val criteria: String,
    val currentMetric: String,
    val passed: Boolean,
    val details: String
)

data class PoCValidationReport(
    val timestamp: Long = System.currentTimeMillis(),
    val previewFrameratesMet: Boolean,
    val trackingLatencyMet: Boolean,
    val frameDropsMet: Boolean,
    val thermalWithinBounds: Boolean,
    val mediaEffectFidelityVerified: Boolean,
    val gateResults: List<QualityGateResult>
) {
    val overallPass: Boolean
        get() = previewFrameratesMet && trackingLatencyMet && frameDropsMet && thermalWithinBounds && mediaEffectFidelityVerified
}
