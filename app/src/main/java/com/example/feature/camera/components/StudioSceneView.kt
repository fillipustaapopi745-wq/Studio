package com.example.feature.camera.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.core.camera.BeautySettings
import com.example.core.camera.ProSettings
import com.example.core.effects.CameraEffect
import kotlin.math.cos
import kotlin.math.sin

/**
 * A photorealistic virtual camera subject rendered via GPU Canvas.
 * Allows interactive evaluation of face mesh tracking, beauty sliders (smoothing, slimming, eye brightening),
 * and GPU color grading filters when running in testing or emulator environments where the physical camera
 * HAL emits synthetic test patterns.
 */
@Composable
fun StudioSceneView(
    beautySettings: BeautySettings,
    proSettings: ProSettings,
    selectedEffect: CameraEffect,
    effectIntensity: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize().background(Color(0xFF0F172A))) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.46f

        // Lighting modifier from Pro EV & ISO
        val evFactor = 1f + (proSettings.exposureCompensation * 0.08f)

        // 1. Studio Backdrop (soft gradient with rim light)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF2A364F).copy(alpha = (0.9f * evFactor).coerceIn(0.2f, 1f)),
                    Color(0xFF0D131F)
                ),
                center = Offset(cx, cy * 0.8f),
                radius = w * 0.85f
            )
        )

        // 2. Torso / Shoulders
        val torsoPath = Path().apply {
            moveTo(cx - w * 0.42f, h)
            cubicTo(
                cx - w * 0.35f, cy + h * 0.28f,
                cx - w * 0.22f, cy + h * 0.20f,
                cx - w * 0.12f, cy + h * 0.16f
            )
            lineTo(cx + w * 0.12f, cy + h * 0.16f)
            cubicTo(
                cx + w * 0.22f, cy + h * 0.20f,
                cx + w * 0.35f, cy + h * 0.28f,
                cx + w * 0.42f, h
            )
            close()
        }
        drawPath(
            path = torsoPath,
            brush = Brush.linearGradient(
                listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
                start = Offset(cx, cy + h * 0.16f),
                end = Offset(cx, h)
            )
        )

        // 3. Neck
        val neckPath = Path().apply {
            moveTo(cx - w * 0.10f, cy + h * 0.05f)
            lineTo(cx - w * 0.11f, cy + h * 0.17f)
            lineTo(cx + w * 0.11f, cy + h * 0.17f)
            lineTo(cx + w * 0.10f, cy + h * 0.05f)
            close()
        }
        val baseSkin = Color(0xFFF5C8A8)
        val shadowSkin = Color(0xFFD69E7B)
        drawPath(
            path = neckPath,
            brush = Brush.verticalGradient(listOf(shadowSkin, baseSkin))
        )

        // 4. Head & Face Contour (affected by Face Slimming slider)
        val slimFactor = 1f - (beautySettings.contourSlimming * 0.14f)
        val headWidth = w * 0.44f * slimFactor
        val headHeight = h * 0.34f

        val facePath = Path().apply {
            moveTo(cx, cy - headHeight * 0.52f)
            // Left forehead and cheek
            cubicTo(
                cx - headWidth * 0.52f, cy - headHeight * 0.40f,
                cx - headWidth * 0.50f, cy + headHeight * 0.10f,
                cx - headWidth * 0.30f, cy + headHeight * 0.40f
            )
            // Chin
            cubicTo(
                cx - headWidth * 0.15f, cy + headHeight * 0.52f,
                cx + headWidth * 0.15f, cy + headHeight * 0.52f,
                cx + headWidth * 0.30f, cy + headHeight * 0.40f
            )
            // Right cheek and forehead
            cubicTo(
                cx + headWidth * 0.50f, cy + headHeight * 0.10f,
                cx + headWidth * 0.52f, cy - headHeight * 0.40f,
                cx, cy - headHeight * 0.52f
            )
            close()
        }

        // Apply warmth / blush tone
        val blushAlpha = (beautySettings.softWarmth * 0.25f)
        val adjustedSkin = Color(
            red = (baseSkin.red * (1f + blushAlpha * 0.4f)).coerceIn(0f, 1f),
            green = (baseSkin.green * (1f - blushAlpha * 0.15f)).coerceIn(0f, 1f),
            blue = (baseSkin.blue * (1f - blushAlpha * 0.15f)).coerceIn(0f, 1f)
        )

        drawPath(
            path = facePath,
            brush = Brush.radialGradient(
                colors = listOf(
                    adjustedSkin.copy(alpha = (1f * evFactor).coerceIn(0.5f, 1f)),
                    shadowSkin.copy(alpha = (0.95f * evFactor).coerceIn(0.4f, 1f))
                ),
                center = Offset(cx, cy),
                radius = headWidth * 0.65f
            )
        )

        // Skin Smoothing overlay (diffuses skin texture when slider > 0)
        if (beautySettings.smoothing > 0.05f) {
            drawPath(
                path = facePath,
                color = Color.White.copy(alpha = (beautySettings.smoothing * 0.15f))
            )
        }

        // 5. Hair (sleek dark styling)
        val hairPath = Path().apply {
            moveTo(cx, cy - headHeight * 0.62f)
            cubicTo(
                cx - headWidth * 0.68f, cy - headHeight * 0.50f,
                cx - headWidth * 0.62f, cy - headHeight * 0.05f,
                cx - headWidth * 0.54f, cy + headHeight * 0.15f
            )
            lineTo(cx - headWidth * 0.46f, cy - headHeight * 0.15f)
            cubicTo(
                cx - headWidth * 0.35f, cy - headHeight * 0.40f,
                cx, cy - headHeight * 0.42f,
                cx + headWidth * 0.35f, cy - headHeight * 0.40f
            )
            lineTo(cx + headWidth * 0.46f, cy - headHeight * 0.15f)
            cubicTo(
                cx + headWidth * 0.62f, cy - headHeight * 0.05f,
                cx + headWidth * 0.68f, cy - headHeight * 0.50f,
                cx, cy - headHeight * 0.62f
            )
            close()
        }
        drawPath(path = hairPath, color = Color(0xFF1C1917))

        // 6. Eyebrows
        val browColor = Color(0xFF3E2723)
        drawArc(
            color = browColor,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - headWidth * 0.38f, cy - headHeight * 0.18f),
            size = Size(headWidth * 0.30f, headHeight * 0.08f),
            style = Stroke(width = 4.5f)
        )
        drawArc(
            color = browColor,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx + headWidth * 0.08f, cy - headHeight * 0.18f),
            size = Size(headWidth * 0.30f, headHeight * 0.08f),
            style = Stroke(width = 4.5f)
        )

        // 7. Eyes (affected by Big Eyes / Brightening slider)
        val eyeScale = 1f + (beautySettings.eyeBrightening * 0.28f)
        val eyeWidth = headWidth * 0.22f * eyeScale
        val eyeHeight = headHeight * 0.09f * eyeScale

        drawEye(
            center = Offset(cx - headWidth * 0.23f, cy - headHeight * 0.06f),
            w = eyeWidth,
            h = eyeHeight,
            brighten = beautySettings.eyeBrightening
        )
        drawEye(
            center = Offset(cx + headWidth * 0.23f, cy - headHeight * 0.06f),
            w = eyeWidth,
            h = eyeHeight,
            brighten = beautySettings.eyeBrightening
        )

        // 8. Nose
        val nosePath = Path().apply {
            moveTo(cx, cy - headHeight * 0.08f)
            lineTo(cx, cy + headHeight * 0.12f)
            cubicTo(
                cx - headWidth * 0.08f, cy + headHeight * 0.14f,
                cx + headWidth * 0.08f, cy + headHeight * 0.14f,
                cx, cy + headHeight * 0.12f
            )
        }
        drawPath(path = nosePath, color = shadowSkin, style = Stroke(width = 3.0f))

        // 9. Lips & Smile (affected by Teeth Whitening)
        val lipPath = Path().apply {
            moveTo(cx - headWidth * 0.18f, cy + headHeight * 0.24f)
            cubicTo(
                cx - headWidth * 0.08f, cy + headHeight * 0.21f,
                cx + headWidth * 0.08f, cy + headHeight * 0.21f,
                cx + headWidth * 0.18f, cy + headHeight * 0.24f
            )
            cubicTo(
                cx + headWidth * 0.09f, cy + headHeight * 0.32f,
                cx - headWidth * 0.09f, cy + headHeight * 0.32f,
                cx - headWidth * 0.18f, cy + headHeight * 0.24f
            )
            close()
        }
        val lipColor = Color(0xFFD81B60).copy(alpha = 0.85f)
        drawPath(path = lipPath, color = lipColor)

        // Teeth Whitening fill
        if (beautySettings.teethWhitening > 0.05f) {
            val teethPath = Path().apply {
                moveTo(cx - headWidth * 0.09f, cy + headHeight * 0.245f)
                lineTo(cx + headWidth * 0.09f, cy + headHeight * 0.245f)
                cubicTo(
                    cx + headWidth * 0.06f, cy + headHeight * 0.275f,
                    cx - headWidth * 0.06f, cy + headHeight * 0.275f,
                    cx - headWidth * 0.09f, cy + headHeight * 0.245f
                )
                close()
            }
            val teethWhite = Color(0xFFFFFFFF).copy(alpha = (beautySettings.teethWhitening * 0.9f).coerceIn(0.3f, 1f))
            drawPath(path = teethPath, color = teethWhite)
        }

        // 10. Real-time Face Mesh wireframe overlay in Studio Scene
        if (beautySettings.showWireframeMesh) {
            drawStudioFaceMesh(cx, cy, headWidth, headHeight)
        }
    }
}

private fun DrawScope.drawEye(center: Offset, w: Float, h: Float, brighten: Float) {
    // Sclera (eyeball)
    drawOval(
        color = Color(0xFFFAFAFA),
        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
        size = Size(w, h)
    )
    // Iris
    val irisRadius = h * 0.42f
    val irisColor = Color(0xFF3E2723)
    drawCircle(
        color = irisColor,
        radius = irisRadius,
        center = center
    )
    // Pupil
    drawCircle(
        color = Color.Black,
        radius = irisRadius * 0.55f,
        center = center
    )
    // Eye Glint / Catchlight (enhanced by brighten slider)
    val glintAlpha = (0.7f + brighten * 0.3f).coerceIn(0.5f, 1f)
    drawCircle(
        color = Color.White.copy(alpha = glintAlpha),
        radius = irisRadius * 0.32f,
        center = Offset(center.x - irisRadius * 0.35f, center.y - irisRadius * 0.35f)
    )
}

private fun DrawScope.drawStudioFaceMesh(cx: Float, cy: Float, hw: Float, hh: Float) {
    val meshColor = Color(0xFF00E5FF).copy(alpha = 0.45f)
    val stroke = Stroke(width = 1.2f)

    // Forehead arcs
    drawArc(
        color = meshColor,
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(cx - hw * 0.42f, cy - hh * 0.48f),
        size = Size(hw * 0.84f, hh * 0.35f),
        style = stroke
    )
    // Cheek connecting lines
    drawLine(meshColor, Offset(cx - hw * 0.35f, cy - hh * 0.15f), Offset(cx - hw * 0.15f, cy + hh * 0.12f), strokeWidth = 1.2f)
    drawLine(meshColor, Offset(cx + hw * 0.35f, cy - hh * 0.15f), Offset(cx + hw * 0.15f, cy + hh * 0.12f), strokeWidth = 1.2f)
    drawLine(meshColor, Offset(cx - hw * 0.15f, cy + hh * 0.12f), Offset(cx, cy + hh * 0.24f), strokeWidth = 1.2f)
    drawLine(meshColor, Offset(cx + hw * 0.15f, cy + hh * 0.12f), Offset(cx, cy + hh * 0.24f), strokeWidth = 1.2f)
    drawLine(meshColor, Offset(cx, cy - hh * 0.15f), Offset(cx, cy + hh * 0.38f), strokeWidth = 1.2f)
    // Jawline
    drawLine(meshColor, Offset(cx - hw * 0.32f, cy + hh * 0.32f), Offset(cx, cy + hh * 0.48f), strokeWidth = 1.2f)
    drawLine(meshColor, Offset(cx + hw * 0.32f, cy + hh * 0.32f), Offset(cx, cy + hh * 0.48f), strokeWidth = 1.2f)
}
