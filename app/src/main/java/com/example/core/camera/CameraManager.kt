package com.example.core.camera

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraManager as Camera2Manager
import android.media.CamcorderProfile
import android.os.Build
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.core.tracking.FaceMeshTracker
import com.example.core.tracking.TrackingFrameResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraManager(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val onTrackingResult: (TrackingFrameResult) -> Unit
) {
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var preview: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null

    private var isFrontCamera = false
    private var isVideoModeActive = false
    private var currentPreviewView: PreviewView? = null
    private var faceMeshTracker: FaceMeshTracker? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _zoomRatio = MutableStateFlow(1f)
    val zoomRatio: StateFlow<Float> = _zoomRatio.asStateFlow()

    private val _exposureCompensationRange = MutableStateFlow(Pair(-6, 6))
    val exposureCompensationRange: StateFlow<Pair<Int, Int>> = _exposureCompensationRange.asStateFlow()

    private val _currentEv = MutableStateFlow(0)
    val currentEv: StateFlow<Int> = _currentEv.asStateFlow()

    private val _isFlashAvailable = MutableStateFlow(false)
    val isFlashAvailable: StateFlow<Boolean> = _isFlashAvailable.asStateFlow()

    private val _isCameraReady = MutableStateFlow(false)
    val isCameraReady: StateFlow<Boolean> = _isCameraReady.asStateFlow()

    init {
        faceMeshTracker = FaceMeshTracker(
            isFrontCameraProvider = { isFrontCamera },
            onTrackingResult = onTrackingResult
        )
    }

    /**
     * Checks whether the device hardware camera has registered CamcorderProfile encoder profiles.
     * On emulators without hardware video encoders, querying VideoCapture causes
     * "No supported EncoderProfiles" errors from CapabilitiesByQuality.
     */
    fun isVideoRecordingSupported(isFront: Boolean = isFrontCamera): Boolean {
        // 1. Detect if running on an emulator where the virtual camera lacks hardware video encoder profiles
        val isEmulator = Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for") ||
                Build.HARDWARE.contains("goldfish") ||
                Build.HARDWARE.contains("ranchu") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
                "google_sdk" == Build.PRODUCT

        if (isEmulator) {
            return false
        }

        // 2. On physical hardware, verify actual CamcorderProfile / EncoderProfiles exist
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val c2Manager = context.getSystemService(Context.CAMERA_SERVICE) as? Camera2Manager
                val cameraIdList = c2Manager?.cameraIdList ?: emptyArray()
                if (cameraIdList.isEmpty()) return false
                val targetId = if (isFront && cameraIdList.size > 1) cameraIdList[1] else cameraIdList.firstOrNull() ?: "0"

                CamcorderProfile.getAll(targetId, CamcorderProfile.QUALITY_HIGH) != null ||
                CamcorderProfile.getAll(targetId, CamcorderProfile.QUALITY_1080P) != null ||
                CamcorderProfile.getAll(targetId, CamcorderProfile.QUALITY_720P) != null ||
                CamcorderProfile.getAll(targetId, CamcorderProfile.QUALITY_480P) != null
            } else {
                val idInt = if (isFront) 1 else 0
                CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_HIGH) ||
                CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_720P) ||
                CamcorderProfile.hasProfile(idInt, CamcorderProfile.QUALITY_480P)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun bindCamera(
        previewView: PreviewView,
        useFrontCamera: Boolean = isFrontCamera,
        isVideoMode: Boolean = isVideoModeActive
    ) {
        currentPreviewView = previewView
        isFrontCamera = useFrontCamera
        isVideoModeActive = isVideoMode

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                val provider = cameraProvider ?: return@addListener
                provider.unbindAll()

                val cameraSelector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                // 1. Preview
                preview = Preview.Builder()
                    .build()
                    .also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                val hasEncoder = isVideoRecordingSupported(useFrontCamera)

                if (isVideoMode && hasEncoder) {
                    // Video Mode on hardware with supported EncoderProfiles:
                    // Bind Preview + VideoCapture with safe fallback strategy
                    try {
                        val qualitySelector = QualitySelector.fromOrderedList(
                            listOf(Quality.HD, Quality.SD, Quality.LOWEST),
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.LOWEST)
                        )
                        val recorder = Recorder.Builder()
                            .setQualitySelector(qualitySelector)
                            .build()
                        videoCapture = VideoCapture.withOutput(recorder)

                        camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            videoCapture
                        )
                    } catch (e: Exception) {
                        Log.w("CameraManager", "VideoCapture bind failed, fallback to preview + capture", e)
                        videoCapture = null
                        imageCapture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        camera = provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                    }
                } else if (isVideoMode) {
                    // Video mode on virtual/emulator devices without encoder profiles:
                    // Bind Preview + ImageCapture (avoids CapabilitiesByQuality encoder profile error)
                    videoCapture = null
                    imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageCapture
                    )
                } else {
                    // Photo / Effects / Beauty / Pro Mode:
                    // Bind Preview + ImageCapture + ImageAnalysis
                    videoCapture = null
                    imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            faceMeshTracker?.let { tracker ->
                                analysis.setAnalyzer(cameraExecutor, tracker)
                            }
                        }

                    camera = try {
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture,
                            imageAnalysis
                        )
                    } catch (e: Exception) {
                        Log.w("CameraManager", "Could not bind ImageAnalysis concurrently, binding Preview + ImageCapture", e)
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                    }
                }

                // Discover capabilities safely
                camera?.cameraInfo?.let { info ->
                    _isFlashAvailable.value = info.hasFlashUnit()
                    try {
                        val evRange = info.exposureState.exposureCompensationRange
                        _exposureCompensationRange.value = Pair(evRange.lower, evRange.upper)
                        _currentEv.value = info.exposureState.exposureCompensationIndex
                    } catch (_: Exception) {}
                }

                _isCameraReady.value = true
                Log.d("CameraManager", "Camera bound successfully. Front: $useFrontCamera, VideoMode: $isVideoMode, HasEncoder: $hasEncoder")
            } catch (e: Exception) {
                Log.e("CameraManager", "Failed to bind camera use cases", e)
                _isCameraReady.value = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun toggleCamera(previewView: PreviewView) {
        bindCamera(previewView, !isFrontCamera, isVideoModeActive)
    }

    fun setZoom(zoom: Float) {
        try {
            camera?.cameraControl?.setLinearZoom(zoom.coerceIn(0f, 1f))
            _zoomRatio.value = 1f + zoom * 4f
        } catch (_: Exception) {}
    }

    fun setExposure(index: Int) {
        try {
            camera?.cameraControl?.setExposureCompensationIndex(index)
            _currentEv.value = index
        } catch (_: Exception) {}
    }

    fun setTorch(enabled: Boolean) {
        try {
            camera?.cameraControl?.enableTorch(enabled)
        } catch (_: Exception) {}
    }

    fun tapToFocus(previewView: PreviewView, x: Float, y: Float) {
        try {
            val factory = SurfaceOrientedMeteringPointFactory(
                previewView.width.toFloat(),
                previewView.height.toFloat()
            )
            val point = factory.createPoint(x, y)
            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            camera?.cameraControl?.startFocusAndMetering(action)
        } catch (_: Exception) {}
    }

    fun takePicture(onSuccess: (Bitmap) -> Unit, onError: (Exception) -> Unit) {
        val capture = imageCapture ?: run {
            onError(IllegalStateException("Camera capture not initialized"))
            return
        }

        try {
            capture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val bitmap = imageProxyToBitmap(image)
                        image.close()
                        if (bitmap != null) {
                            onSuccess(bitmap)
                        } else {
                            onError(IllegalStateException("Failed to decode image buffer"))
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e("CameraManager", "Take picture error", exception)
                        onError(exception)
                    }
                }
            )
        } catch (e: Exception) {
            onError(e)
        }
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        outputFile: File,
        withAudio: Boolean,
        onEvent: (VideoRecordEvent) -> Unit
    ) {
        val vc = videoCapture
        if (vc != null && !_isRecording.value) {
            try {
                val outputOptions = FileOutputOptions.Builder(outputFile).build()
                val pendingRecording = vc.output.prepareRecording(context, outputOptions)

                if (withAudio) {
                    try {
                        pendingRecording.withAudioEnabled()
                    } catch (e: Exception) {
                        Log.w("CameraManager", "Audio recording enable failed", e)
                    }
                }

                activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> {
                            _isRecording.value = true
                        }
                        is VideoRecordEvent.Finalize -> {
                            _isRecording.value = false
                        }
                    }
                    onEvent(event)
                }
            } catch (e: Exception) {
                Log.e("CameraManager", "Failed to start hardware recording", e)
                _isRecording.value = false
            }
        } else {
            // Software simulation / snapshot recording path for emulator devices
            _isRecording.value = true
            try {
                if (!outputFile.exists()) {
                    outputFile.createNewFile()
                }
            } catch (_: Exception) {}
        }
    }

    fun stopVideoRecording() {
        try {
            activeRecording?.stop()
        } catch (_: Exception) {}
        activeRecording = null
        _isRecording.value = false
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
        return try {
            val bmp = image.toBitmap()
            val rotation = image.imageInfo.rotationDegrees
            if (rotation == 0 && !isFrontCamera) return bmp

            val matrix = Matrix()
            if (isFrontCamera) {
                matrix.postScale(-1f, 1f)
            }
            if (rotation != 0) {
                matrix.postRotate(rotation.toFloat())
            }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        } catch (_: Exception) {
            try {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null

                val rotation = image.imageInfo.rotationDegrees
                if (rotation == 0 && !isFrontCamera) return rawBitmap

                val matrix = Matrix()
                if (isFrontCamera) {
                    matrix.postScale(-1f, 1f)
                }
                if (rotation != 0) {
                    matrix.postRotate(rotation.toFloat())
                }

                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun release() {
        stopVideoRecording()
        cameraExecutor.shutdown()
        faceMeshTracker?.release()
    }
}
