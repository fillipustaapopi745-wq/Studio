package com.example.feature.camera.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.camera.CameraMode

@Composable
fun BottomControls(
    currentMode: CameraMode,
    isRecording: Boolean,
    recordingDurationSec: Long,
    lastThumbnailUri: String?,
    isShutterPressed: Boolean,
    onModeSelected: (CameraMode) -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CameraMode.values().forEach { mode ->
                val isSelected = mode == currentMode
                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) Color(0xFF00E5FF).copy(alpha = 0.25f)
                            else Color.Transparent
                        )
                        .clickable { onModeSelected(mode) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Recording timer banner if active
        if (isRecording) {
            val minutes = recordingDurationSec / 60
            val seconds = recordingDurationSec % 60
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFD32F2F))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color.White, CircleShape)
                )
                Text(
                    text = String.format(" REC %02d:%02d", minutes, seconds),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Shutter Row: Gallery | Shutter | Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gallery Thumbnail
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E293B))
                    .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    .clickable { onOpenGallery() }
                    .testTag("gallery_thumbnail_button"),
                contentAlignment = Alignment.Center
            ) {
                if (lastThumbnailUri != null) {
                    AsyncImage(
                        model = lastThumbnailUri,
                        contentDescription = "Gallery Thumbnail",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "Open Media Gallery",
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            // Shutter Button
            val scaleAnim by animateFloatAsState(
                targetValue = if (isShutterPressed) 0.88f else 1.0f,
                label = "shutter_scale"
            )

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(scaleAnim)
                    .clip(CircleShape)
                    .background(Color.Transparent)
                    .border(
                        width = 4.dp,
                        color = if (isRecording) Color(0xFFFF5252) else Color.White,
                        shape = CircleShape
                    )
                    .clickable { onShutterClick() }
                    .padding(6.dp)
                    .testTag("camera_shutter_button"),
                contentAlignment = Alignment.Center
            ) {
                if (currentMode == CameraMode.VIDEO) {
                    // Video capture state
                    Box(
                        modifier = Modifier
                            .size(if (isRecording) 32.dp else 56.dp)
                            .clip(RoundedCornerShape(if (isRecording) 8.dp else 28.dp))
                            .background(Color(0xFFFF5252))
                    )
                } else {
                    // Photo capture state
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(
                                when (currentMode) {
                                    CameraMode.PRO -> Color(0xFFFFD54F) // Gold for pro
                                    CameraMode.BEAUTY -> Color(0xFFFF4081) // Pink for beauty
                                    CameraMode.EFFECTS -> Color(0xFF00E5FF) // Cyan for effects
                                    else -> Color.White
                                }
                            )
                    )
                }
            }

            // Lens Switch
            IconButton(
                onClick = onFlipCamera,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E293B))
                    .testTag("switch_camera_lens_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Cameraswitch,
                    contentDescription = "Switch Camera Front or Rear",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
