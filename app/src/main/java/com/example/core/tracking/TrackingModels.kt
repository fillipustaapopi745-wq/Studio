package com.example.core.tracking

import android.graphics.RectF

data class Point2D(val x: Float, val y: Float)
data class Point3D(val x: Float, val y: Float, val z: Float = 0f)

data class TriangleIndices(val i1: Int, val i2: Int, val i3: Int)

data class TrackedFace(
    val id: Int = 0,
    val boundingBox: RectF,
    val allPoints: List<Point3D>,
    val ovalContour: List<Point2D>,
    val leftEyeContour: List<Point2D>,
    val rightEyeContour: List<Point2D>,
    val noseContour: List<Point2D>,
    val lipsContour: List<Point2D>,
    val triangles: List<TriangleIndices>,
    val isFallbackGeometry: Boolean = false,
    val trackingLatencyMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

data class TrackingFrameResult(
    val faces: List<TrackedFace>,
    val imageWidth: Int,
    val imageHeight: Int,
    val rotationDegrees: Int,
    val isFrontCamera: Boolean,
    val trackingLatencyMs: Long
)
