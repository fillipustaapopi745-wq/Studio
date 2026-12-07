package com.example.feature.camera.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Timer10
import androidx.compose.material.icons.filled.Timer3
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.camera.CameraAspectRatio
import com.example.core.camera.FlashMode
import com.example.core.camera.TimerMode
import com.example.core.performance.TelemetrySnapshot

@Composable
fun TopToolbar(
    flashMode: FlashMode,
    aspectRatio: CameraAspectRatio,
    timerMode: TimerMode,
    isGridEnabled: Boolean,
    telemetry: TelemetrySnapshot,
    isStudioSceneActive: Boolean = false,
    onToggleStudioScene: () -> Unit = {},
    onToggleFlash: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onToggleTimer: () -> Unit,
    onToggleGrid: () -> Unit,
    onOpenPocDiagnostics: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Flash Mode
        IconButton(
            onClick = onToggleFlash,
            modifier = Modifier
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .testTag("flash_toggle_button")
        ) {
            val (icon, tint) = when (flashMode) {
                FlashMode.OFF -> Pair(Icons.Default.FlashOff, Color.White.copy(alpha = 0.7f))
                FlashMode.ON -> Pair(Icons.Default.FlashOn, Color(0xFFFFD54F))
                FlashMode.AUTO -> Pair(Icons.Default.FlashAuto, Color(0xFF00E5FF))
                FlashMode.TORCH -> Pair(Icons.Default.FlashOn, Color(0xFFFF9100))
            }
            Icon(imageVector = icon, contentDescription = "Flash ${flashMode.label}", tint = tint)
        }

        // Aspect Ratio
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { onToggleAspectRatio() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("aspect_ratio_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = aspectRatio.label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Studio Scene / RAW Camera HAL Toggle
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isStudioSceneActive) Color(0xFF00E5FF).copy(alpha = 0.35f)
                    else Color.Black.copy(alpha = 0.45f)
                )
                .clickable { onToggleStudioScene() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("studio_scene_toggle_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isStudioSceneActive) "STUDIO" else "RAW HAL",
                color = if (isStudioSceneActive) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Timer
        IconButton(
            onClick = onToggleTimer,
            modifier = Modifier
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .testTag("timer_toggle_button")
        ) {
            val (icon, tint) = when (timerMode) {
                TimerMode.OFF -> Pair(Icons.Default.Timer, Color.White.copy(alpha = 0.7f))
                TimerMode.SEC_3 -> Pair(Icons.Default.Timer3, Color(0xFF00E5FF))
                TimerMode.SEC_10 -> Pair(Icons.Default.Timer10, Color(0xFFFFD54F))
            }
            Icon(imageVector = icon, contentDescription = "Timer ${timerMode.label}", tint = tint)
        }

        // Grid Toggle
        IconButton(
            onClick = onToggleGrid,
            modifier = Modifier
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .testTag("grid_toggle_button")
        ) {
            Icon(
                imageVector = Icons.Default.GridOn,
                contentDescription = "Grid Overlay",
                tint = if (isGridEnabled) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.6f)
            )
        }

        // PoC Quality Gate Status Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (telemetry.thermalState.isThrottled) Color(0xFFD32F2F).copy(alpha = 0.7f)
                    else Color(0xFF1E293B).copy(alpha = 0.75f)
                )
                .clickable { onOpenPocDiagnostics() }
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("poc_quality_gate_pill"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = "Quality Gate Diagnostics",
                tint = if (telemetry.fps >= 28f) Color(0xFF00E5FF) else Color(0xFFFFB74D),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = String.format(" %.0f FPS", if (telemetry.fps > 0) telemetry.fps else 30f),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Privacy & Compliance
        IconButton(
            onClick = onOpenPrivacy,
            modifier = Modifier
                .size(44.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .testTag("privacy_info_button")
        ) {
            Icon(
                imageVector = Icons.Default.HealthAndSafety,
                contentDescription = "Privacy Disclosures",
                tint = Color(0xFF69F0AE)
            )
        }
    }
}
