package com.example.core.rendering

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.core.camera.BeautySettings
import com.example.core.tracking.Point2D
import com.example.core.tracking.TrackingFrameResult

@Composable
fun FaceMeshOverlay(
    trackingResult: TrackingFrameResult?,
    beautySettings: BeautySettings,
    modifier: Modifier = Modifier
) {
    if (trackingResult == null || trackingResult.faces.isEmpty()) {
        return
    }

    val primaryMeshColor = Color(0xFF00E5FF) // Electric cyan
    val accentMeshColor = Color(0xFFFF4081)  // Hot pink / magenta
    val goldContourColor = Color(0xFFFFD54F) // Pro gold

    Canvas(modifier = modifier.fillMaxSize()) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        // Calculate aspect fill transformation from image proxy coordinates to canvas
        val isRotated = trackingResult.rotationDegrees == 90 || trackingResult.rotationDegrees == 270
        val srcWidth = if (isRotated) trackingResult.imageHeight.toFloat() else trackingResult.imageWidth.toFloat()
        val srcHeight = if (isRotated) trackingResult.imageWidth.toFloat() else trackingResult.imageHeight.toFloat()

        if (srcWidth <= 0f || srcHeight <= 0f) return@Canvas

        val scale = maxOf(canvasWidth / srcWidth, canvasHeight / srcHeight)
        val offsetX = (canvasWidth - srcWidth * scale) / 2f
        val offsetY = (canvasHeight - srcHeight * scale) / 2f

        for (face in trackingResult.faces) {
            fun mapPoint(pt: Point2D): Offset {
                // If rotated 90 or 270 degrees, inputImage was processed with orientation.
                // In ML Kit with InputImage.fromMediaImage(rotation), coordinates are in the upright space of the input image
                var x = pt.x * scale + offsetX
                val y = pt.y * scale + offsetY

                // Mirror for front camera
                if (trackingResult.isFrontCamera) {
                    x = canvasWidth - x
                }
                return Offset(x, y)
            }

            // Draw Triangles Wireframe
            if (beautySettings.showWireframeMesh && face.triangles.isNotEmpty()) {
                val allPointsMapped = face.allPoints.map { p -> mapPoint(Point2D(p.x, p.y)) }
                val path = Path()

                // Render triangles
                for (tri in face.triangles) {
                    if (tri.i1 < allPointsMapped.size && tri.i2 < allPointsMapped.size && tri.i3 < allPointsMapped.size) {
                        val p1 = allPointsMapped[tri.i1]
                        val p2 = allPointsMapped[tri.i2]
                        val p3 = allPointsMapped[tri.i3]
                        path.moveTo(p1.x, p1.y)
                        path.lineTo(p2.x, p2.y)
                        path.lineTo(p3.x, p3.y)
                        path.close()
                    }
                }
                drawPath(
                    path = path,
                    color = primaryMeshColor.copy(alpha = 0.35f),
                    style = Stroke(width = 1.2f)
                )
            }

            // Draw Contours (Oval, Eyes, Nose, Lips)
            drawContour(face.ovalContour.map { mapPoint(it) }, goldContourColor.copy(alpha = 0.8f), closed = true)
            drawContour(face.leftEyeContour.map { mapPoint(it) }, primaryMeshColor.copy(alpha = 0.9f), closed = true)
            drawContour(face.rightEyeContour.map { mapPoint(it) }, primaryMeshColor.copy(alpha = 0.9f), closed = true)
            drawContour(face.noseContour.map { mapPoint(it) }, accentMeshColor.copy(alpha = 0.75f), closed = false)
            drawContour(face.lipsContour.map { mapPoint(it) }, accentMeshColor.copy(alpha = 0.95f), closed = true)

            // Draw Landmark Points if enabled
            if (beautySettings.showLandmarkPoints) {
                for (p in face.allPoints) {
                    val mapped = mapPoint(Point2D(p.x, p.y))
                    drawCircle(
                        color = primaryMeshColor.copy(alpha = 0.7f),
                        radius = 2.0f,
                        center = mapped
                    )
                }
            }

            // Draw Beauty Retouch Indicators (e.g. cheek contour subtle glow)
            if (beautySettings.isEnabled && beautySettings.smoothing > 0.1f) {
                val box = face.boundingBox
                val centerMapped = mapPoint(Point2D(box.centerX(), box.centerY()))
                val radius = (box.width() * scale * 0.45f).coerceAtLeast(20f)
                drawCircle(
                    color = Color.White.copy(alpha = (beautySettings.smoothing * 0.12f)),
                    radius = radius,
                    center = centerMapped
                )
            }
        }
    }
}

private fun DrawScope.drawContour(points: List<Offset>, color: Color, closed: Boolean) {
    if (points.size < 2) return
    val path = Path()
    path.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x, points[i].y)
    }
    if (closed) {
        path.close()
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.5f)
    )
}
