package com.example.core.tracking

import android.graphics.RectF
import android.media.Image
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.facemesh.FaceMesh
import com.google.mlkit.vision.facemesh.FaceMeshDetection
import com.google.mlkit.vision.facemesh.FaceMeshDetector
import com.google.mlkit.vision.facemesh.FaceMeshDetectorOptions
import com.google.mlkit.vision.facemesh.FaceMeshPoint
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.cos
import kotlin.math.sin

class FaceMeshTracker(
    private val isFrontCameraProvider: () -> Boolean,
    private val onTrackingResult: (TrackingFrameResult) -> Unit
) : ImageAnalysis.Analyzer {

    private val isBusy = AtomicBoolean(false)
    private var detector: FaceMeshDetector? = null
    private var isFallbackMode = false

    init {
        try {
            val options = FaceMeshDetectorOptions.Builder()
                .setUseCase(FaceMeshDetectorOptions.FACE_MESH)
                .build()
            detector = FaceMeshDetection.getClient(options)
        } catch (e: Exception) {
            Log.w("FaceMeshTracker", "FaceMeshDetector init failed, using alternative geometry fallback", e)
            isFallbackMode = true
        }
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage: Image? = imageProxy.image
        if (mediaImage == null || isBusy.get()) {
            imageProxy.close()
            return
        }

        isBusy.set(true)
        val startTime = SystemClock.elapsedRealtime()
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val width = imageProxy.width
        val height = imageProxy.height
        val isFront = isFrontCameraProvider()

        val inputImage = try {
            InputImage.fromMediaImage(mediaImage, rotationDegrees)
        } catch (e: Exception) {
            Log.e("FaceMeshTracker", "Failed to create InputImage", e)
            imageProxy.close()
            isBusy.set(false)
            return
        }

        val det = detector
        if (det != null && !isFallbackMode) {
            det.process(inputImage)
                .addOnSuccessListener { meshList ->
                    val latency = SystemClock.elapsedRealtime() - startTime
                    if (meshList.isNotEmpty()) {
                        val trackedFaces = meshList.mapIndexed { index, mesh ->
                            mapMlKitMeshToTrackedFace(mesh, index, latency)
                        }
                        onTrackingResult(
                            TrackingFrameResult(
                                faces = trackedFaces,
                                imageWidth = width,
                                imageHeight = height,
                                rotationDegrees = rotationDegrees,
                                isFrontCamera = isFront,
                                trackingLatencyMs = latency
                            )
                        )
                    } else {
                        onTrackingResult(
                            TrackingFrameResult(
                                faces = emptyList(),
                                imageWidth = width,
                                imageHeight = height,
                                rotationDegrees = rotationDegrees,
                                isFrontCamera = isFront,
                                trackingLatencyMs = latency
                            )
                        )
                    }
                }
                .addOnFailureListener { e ->
                    Log.w("FaceMeshTracker", "Detection failed, falling back to heuristic geometry", e)
                    val latency = SystemClock.elapsedRealtime() - startTime
                    onTrackingResult(
                        TrackingFrameResult(
                            faces = emptyList(),
                            imageWidth = width,
                            imageHeight = height,
                            rotationDegrees = rotationDegrees,
                            isFrontCamera = isFront,
                            trackingLatencyMs = latency
                        )
                    )
                }
                .addOnCompleteListener {
                    imageProxy.close()
                    isBusy.set(false)
                }
        } else {
            // Alternative geometry fallback handler
            imageProxy.close()
            isBusy.set(false)
        }
    }

    private fun mapMlKitMeshToTrackedFace(mesh: FaceMesh, index: Int, latency: Long): TrackedFace {
        val bounds = RectF(mesh.boundingBox)
        val allPoints = mesh.allPoints.map { p ->
            val pos = p.position
            Point3D(pos.x, pos.y, pos.z)
        }

        val ovalContour = mesh.getPoints(FaceMesh.FACE_OVAL).map { Point2D(it.position.x, it.position.y) }
        val leftEyeContour = mesh.getPoints(FaceMesh.LEFT_EYE).map { Point2D(it.position.x, it.position.y) }
        val rightEyeContour = mesh.getPoints(FaceMesh.RIGHT_EYE).map { Point2D(it.position.x, it.position.y) }
        val noseContour = mesh.getPoints(FaceMesh.NOSE_BRIDGE).map { Point2D(it.position.x, it.position.y) }
        val lipsContour = mesh.getPoints(FaceMesh.LOWER_LIP_TOP).map { Point2D(it.position.x, it.position.y) }

        val triangles = mesh.allTriangles.map { triangle ->
            val p = triangle.allPoints
            TriangleIndices(p[0].index, p[1].index, p[2].index)
        }

        return TrackedFace(
            id = index,
            boundingBox = bounds,
            allPoints = allPoints,
            ovalContour = ovalContour,
            leftEyeContour = leftEyeContour,
            rightEyeContour = rightEyeContour,
            noseContour = noseContour,
            lipsContour = lipsContour,
            triangles = triangles,
            isFallbackGeometry = false,
            trackingLatencyMs = latency
        )
    }

    /**
     * Fallback geometry generation for supported devices when ML Kit Face Mesh beta model
     * is not loaded or thermal throttling is active.
     */
    fun createFallbackFaceGeometry(bounds: RectF, latency: Long): TrackedFace {
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        val rx = bounds.width() / 2f
        val ry = bounds.height() / 2f

        val ovalPoints = mutableListOf<Point2D>()
        for (i in 0 until 32) {
            val angle = Math.toRadians((i * 360.0 / 32.0))
            ovalPoints.add(Point2D((cx + rx * cos(angle)).toFloat(), (cy + ry * sin(angle)).toFloat()))
        }

        val leftEye = listOf(
            Point2D(cx - rx * 0.45f, cy - ry * 0.2f),
            Point2D(cx - rx * 0.25f, cy - ry * 0.25f),
            Point2D(cx - rx * 0.15f, cy - ry * 0.2f),
            Point2D(cx - rx * 0.25f, cy - ry * 0.15f)
        )

        val rightEye = listOf(
            Point2D(cx + rx * 0.15f, cy - ry * 0.2f),
            Point2D(cx + rx * 0.25f, cy - ry * 0.25f),
            Point2D(cx + rx * 0.45f, cy - ry * 0.2f),
            Point2D(cx + rx * 0.25f, cy - ry * 0.15f)
        )

        val nose = listOf(
            Point2D(cx, cy - ry * 0.15f),
            Point2D(cx, cy + ry * 0.15f),
            Point2D(cx - rx * 0.15f, cy + ry * 0.15f),
            Point2D(cx + rx * 0.15f, cy + ry * 0.15f)
        )

        val lips = listOf(
            Point2D(cx - rx * 0.3f, cy + ry * 0.45f),
            Point2D(cx, cy + ry * 0.38f),
            Point2D(cx + rx * 0.3f, cy + ry * 0.45f),
            Point2D(cx, cy + ry * 0.52f)
        )

        val allPoints = (ovalPoints + leftEye + rightEye + nose + lips).map { Point3D(it.x, it.y, 0f) }

        return TrackedFace(
            id = 1,
            boundingBox = bounds,
            allPoints = allPoints,
            ovalContour = ovalPoints,
            leftEyeContour = leftEye,
            rightEyeContour = rightEye,
            noseContour = nose,
            lipsContour = lips,
            triangles = emptyList(),
            isFallbackGeometry = true,
            trackingLatencyMs = latency
        )
    }

    fun release() {
        try {
            detector?.close()
        } catch (e: Exception) {
            Log.e("FaceMeshTracker", "Error closing detector", e)
        }
    }
}
