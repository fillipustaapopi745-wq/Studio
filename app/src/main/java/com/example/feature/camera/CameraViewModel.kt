package com.example.feature.camera

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaPlayer
import android.net.Uri
import android.os.CountDownTimer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.camera.BeautySettings
import com.example.core.camera.CameraAspectRatio
import com.example.core.camera.CameraMode
import com.example.core.camera.FlashMode
import com.example.core.camera.ProSettings
import com.example.core.camera.TimerMode
import com.example.core.effects.CameraEffect
import com.example.core.effects.EffectCatalog
import com.example.core.performance.PerformanceMonitor
import com.example.core.performance.PoCValidationReport
import com.example.core.performance.TelemetrySnapshot
import com.example.core.rendering.ImageProcessor
import com.example.core.tracking.TrackingFrameResult
import com.example.data.MediaEntity
import com.example.data.MediaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

data class CameraUiState(
    val currentMode: CameraMode = CameraMode.PHOTO,
    val selectedEffect: CameraEffect = EffectCatalog.NONE,
    val effectIntensity: Float = 1.0f,
    val flashMode: FlashMode = FlashMode.OFF,
    val aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_4_3,
    val timerMode: TimerMode = TimerMode.OFF,
    val countdownRemaining: Int = 0,
    val isTimerCounting: Boolean = false,
    val isFrontCamera: Boolean = false,
    val proSettings: ProSettings = ProSettings(),
    val beautySettings: BeautySettings = BeautySettings(),
    val trackingResult: TrackingFrameResult? = null,
    val telemetry: TelemetrySnapshot = TelemetrySnapshot(),
    val isRecording: Boolean = false,
    val recordingDurationSec: Long = 0L,
    val lastCapturedThumbnailUri: String? = null,
    val isShutterAnimating: Boolean = false,
    val focusPoint: Pair<Float, Float>? = null,
    val activeMessage: String? = null,
    val isGridEnabled: Boolean = false,
    val isLevelerEnabled: Boolean = false,
    val isAudioEnabled: Boolean = true,
    val isGeotaggingEnabled: Boolean = false,
    val showPrivacyDialog: Boolean = false,
    val showPocDiagnostics: Boolean = false,
    val showGallery: Boolean = false,
    val showProPanel: Boolean = false,
    val showBeautyPanel: Boolean = false,
    val showEffectsBrowser: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val qualityGateReport: PoCValidationReport? = null,
    val isSimulatedCameraFallback: Boolean = false,
    val isStudioSceneActive: Boolean = false
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val mediaRepository = MediaRepository(application)
    val performanceMonitor = PerformanceMonitor(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    val galleryMedia: StateFlow<List<MediaEntity>> = mediaRepository.allMedia
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private var countdownTimer: CountDownTimer? = null

    init {
        viewModelScope.launch {
            performanceMonitor.telemetry.collect { tele ->
                _uiState.value = _uiState.value.copy(telemetry = tele)
            }
        }
        viewModelScope.launch {
            galleryMedia.collect { list ->
                if (list.isNotEmpty()) {
                    _uiState.value = _uiState.value.copy(lastCapturedThumbnailUri = list.first().uriString)
                }
            }
        }
    }

    fun setMode(mode: CameraMode) {
        _uiState.value = _uiState.value.copy(
            currentMode = mode,
            showProPanel = mode == CameraMode.PRO,
            showBeautyPanel = mode == CameraMode.BEAUTY,
            showEffectsBrowser = mode == CameraMode.EFFECTS
        )
    }

    fun setEffect(effect: CameraEffect) {
        _uiState.value = _uiState.value.copy(selectedEffect = effect)
        showMessage("Applied filter: ${effect.name}")
    }

    fun setEffectIntensity(intensity: Float) {
        _uiState.value = _uiState.value.copy(effectIntensity = intensity)
    }

    fun toggleFlash() {
        val next = when (_uiState.value.flashMode) {
            FlashMode.OFF -> FlashMode.ON
            FlashMode.ON -> FlashMode.AUTO
            FlashMode.AUTO -> FlashMode.TORCH
            FlashMode.TORCH -> FlashMode.OFF
        }
        _uiState.value = _uiState.value.copy(flashMode = next)
        showMessage("Flash: ${next.label}")
    }

    fun toggleAspectRatio() {
        val next = when (_uiState.value.aspectRatio) {
            CameraAspectRatio.RATIO_4_3 -> CameraAspectRatio.RATIO_16_9
            CameraAspectRatio.RATIO_16_9 -> CameraAspectRatio.RATIO_1_1
            CameraAspectRatio.RATIO_1_1 -> CameraAspectRatio.RATIO_FULL
            CameraAspectRatio.RATIO_FULL -> CameraAspectRatio.RATIO_4_3
        }
        _uiState.value = _uiState.value.copy(aspectRatio = next)
        showMessage("Aspect Ratio: ${next.label}")
    }

    fun toggleTimer() {
        val next = when (_uiState.value.timerMode) {
            TimerMode.OFF -> TimerMode.SEC_3
            TimerMode.SEC_3 -> TimerMode.SEC_10
            TimerMode.SEC_10 -> TimerMode.OFF
        }
        _uiState.value = _uiState.value.copy(timerMode = next)
        showMessage("Timer: ${next.label}")
    }

    fun toggleGrid() {
        val next = !_uiState.value.isGridEnabled
        _uiState.value = _uiState.value.copy(isGridEnabled = next)
        showMessage(if (next) "Grid overlay enabled" else "Grid overlay hidden")
    }

    fun toggleLeveler() {
        val next = !_uiState.value.isLevelerEnabled
        _uiState.value = _uiState.value.copy(isLevelerEnabled = next)
        showMessage(if (next) "Horizon leveler on" else "Horizon leveler off")
    }

    fun toggleGeotagging() {
        val next = !_uiState.value.isGeotaggingEnabled
        _uiState.value = _uiState.value.copy(isGeotaggingEnabled = next)
        showMessage(if (next) "Location geotagging enabled" else "Geotagging disabled")
    }

    fun toggleAudio() {
        val next = !_uiState.value.isAudioEnabled
        _uiState.value = _uiState.value.copy(isAudioEnabled = next)
        showMessage(if (next) "Video microphone on" else "Video microphone muted")
    }

    fun toggleStudioScene() {
        val next = !_uiState.value.isStudioSceneActive
        _uiState.value = _uiState.value.copy(isStudioSceneActive = next)
        showMessage(if (next) "Virtual Studio Scene Active" else "Raw CameraX HAL Stream Active")
    }

    fun toggleLens() {
        val next = !_uiState.value.isFrontCamera
        _uiState.value = _uiState.value.copy(isFrontCamera = next)
        showMessage(if (next) "Front Selfie Camera" else "Rear Ultra-Wide/Main Camera")
    }

    fun updateProSettings(settings: ProSettings) {
        _uiState.value = _uiState.value.copy(proSettings = settings)
    }

    fun updateBeautySettings(settings: BeautySettings) {
        _uiState.value = _uiState.value.copy(beautySettings = settings)
    }

    fun onTrackingFrame(result: TrackingFrameResult) {
        performanceMonitor.recordFrame(result.trackingLatencyMs)
        _uiState.value = _uiState.value.copy(trackingResult = result)
    }

    fun onFocusTapped(x: Float, y: Float) {
        _uiState.value = _uiState.value.copy(focusPoint = Pair(x, y))
        viewModelScope.launch {
            delay(1500)
            if (_uiState.value.focusPoint?.first == x && _uiState.value.focusPoint?.second == y) {
                _uiState.value = _uiState.value.copy(focusPoint = null)
            }
        }
    }

    fun triggerShutter(onExecuteCapture: () -> Unit) {
        val timer = _uiState.value.timerMode
        if (timer.seconds > 0) {
            _uiState.value = _uiState.value.copy(
                isTimerCounting = true,
                countdownRemaining = timer.seconds
            )
            countdownTimer?.cancel()
            countdownTimer = object : CountDownTimer(timer.seconds * 1000L, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val remaining = ((millisUntilFinished / 1000L) + 1).toInt()
                    _uiState.value = _uiState.value.copy(countdownRemaining = remaining)
                }

                override fun onFinish() {
                    _uiState.value = _uiState.value.copy(
                        isTimerCounting = false,
                        countdownRemaining = 0
                    )
                    executeShutter(onExecuteCapture)
                }
            }.start()
        } else {
            executeShutter(onExecuteCapture)
        }
    }

    private fun executeShutter(onExecuteCapture: () -> Unit) {
        _uiState.value = _uiState.value.copy(isShutterAnimating = true)
        viewModelScope.launch {
            delay(200)
            _uiState.value = _uiState.value.copy(isShutterAnimating = false)
        }
        onExecuteCapture()
    }

    fun cancelTimer() {
        countdownTimer?.cancel()
        _uiState.value = _uiState.value.copy(isTimerCounting = false, countdownRemaining = 0)
    }

    fun onPhotoCaptured(rawBitmap: Bitmap) {
        viewModelScope.launch {
            val state = _uiState.value
            val processed = ImageProcessor.applyEffect(
                source = rawBitmap,
                effect = state.selectedEffect,
                intensity = state.effectIntensity,
                rotationDegrees = 0,
                isFrontCamera = state.isFrontCamera
            )
            val facesCount = state.trackingResult?.faces?.size ?: 0
            val record = mediaRepository.saveCapturedPhoto(
                bitmap = processed,
                effectId = state.selectedEffect.id,
                effectName = state.selectedEffect.name,
                iso = state.proSettings.iso,
                ev = state.proSettings.exposureCompensation,
                wb = state.proSettings.whiteBalance.label,
                facesCount = facesCount
            )
            _uiState.value = _uiState.value.copy(
                lastCapturedThumbnailUri = record.uriString,
                activeMessage = "Photo saved with ${record.effectName} filter"
            )
        }
    }

    fun onVideoRecorded(videoFile: File, durationSec: Long) {
        viewModelScope.launch {
            val state = _uiState.value
            val record = mediaRepository.saveRecordedVideo(
                file = videoFile,
                effectId = state.selectedEffect.id,
                effectName = state.selectedEffect.name,
                durationSec = durationSec,
                resolution = "1920x1080"
            )
            _uiState.value = _uiState.value.copy(
                lastCapturedThumbnailUri = record.uriString,
                activeMessage = "Video recorded (${durationSec}s) with ${record.effectName}!"
            )
        }
    }

    fun deleteMediaItem(item: MediaEntity) {
        viewModelScope.launch {
            mediaRepository.deleteMedia(item)
            showMessage("Deleted ${item.mediaType.lowercase()}")
        }
    }

    fun setRecording(isRec: Boolean) {
        _uiState.value = _uiState.value.copy(isRecording = isRec)
        if (isRec) {
            performanceMonitor.startRecordingTimer()
        } else {
            performanceMonitor.stopRecordingTimer()
        }
    }

    fun showPrivacyDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showPrivacyDialog = show)
    }

    fun showPocDiagnostics(show: Boolean) {
        if (show) {
            val report = performanceMonitor.generatePoCReport()
            _uiState.value = _uiState.value.copy(showPocDiagnostics = true, qualityGateReport = report)
        } else {
            _uiState.value = _uiState.value.copy(showPocDiagnostics = false)
        }
    }

    fun showGallery(show: Boolean) {
        _uiState.value = _uiState.value.copy(showGallery = show)
    }

    fun showSettings(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSettingsDialog = show)
    }

    fun showMessage(msg: String) {
        _uiState.value = _uiState.value.copy(activeMessage = msg)
        viewModelScope.launch {
            delay(2500)
            if (_uiState.value.activeMessage == msg) {
                _uiState.value = _uiState.value.copy(activeMessage = null)
            }
        }
    }

    fun runSimulatedSampleCapture() {
        viewModelScope.launch {
            val bmp = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            val state = _uiState.value
            if (state.isStudioSceneActive) {
                // Render Studio Portrait
                paint.color = Color.rgb(18, 24, 38)
                canvas.drawRect(0f, 0f, 1080f, 1440f, paint)

                // Face base
                paint.color = Color.rgb(245, 200, 168)
                canvas.drawOval(340f, 400f, 740f, 950f, paint)

                // Eyes
                paint.color = Color.rgb(250, 250, 250)
                canvas.drawOval(400f, 600f, 490f, 650f, paint)
                canvas.drawOval(590f, 600f, 680f, 650f, paint)
                paint.color = Color.rgb(40, 25, 20)
                canvas.drawCircle(445f, 625f, 20f, paint)
                canvas.drawCircle(635f, 625f, 20f, paint)

                // Lips
                paint.color = Color.rgb(216, 27, 96)
                canvas.drawOval(470f, 780f, 610f, 830f, paint)

                // Hair
                paint.color = Color.rgb(28, 25, 23)
                canvas.drawArc(310f, 320f, 770f, 700f, 180f, 180f, true, paint)
            } else {
                // Studio camera test pattern
                paint.color = Color.rgb(20, 30, 48)
                canvas.drawRect(0f, 0f, 1080f, 1440f, paint)

                paint.color = Color.rgb(0, 229, 255)
                paint.strokeWidth = 6f
                canvas.drawCircle(540f, 720f, 260f, paint)

                paint.color = Color.rgb(255, 64, 129)
                canvas.drawCircle(540f, 720f, 180f, paint)

                paint.color = Color.WHITE
                paint.textSize = 54f
                paint.textAlign = Paint.Align.CENTER
                canvas.drawText("AuraCam Pro HDR", 540f, 735f, paint)
            }

            onPhotoCaptured(bmp)
        }
    }
}
