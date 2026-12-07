package com.example.feature.camera.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.core.camera.BeautySettings

@Composable
fun BeautyControlsSheet(
    settings: BeautySettings,
    onSettingsChanged: (BeautySettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(Color(0xFF1E102A).copy(alpha = 0.94f))
            .padding(16.dp)
            .testTag("beauty_controls_panel")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "NEURAL BEAUTY RETOUCH",
                    color = Color(0xFFFF4081),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Real-time 468-point face mesh tracking & smoothing",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.15f))
                    .clickable {
                        onSettingsChanged(
                            settings.copy(
                                smoothing = 0.65f,
                                contourSlimming = 0.40f,
                                eyeBrightening = 0.45f,
                                teethWhitening = 0.35f,
                                softWarmth = 0.30f
                            )
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Reset", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Sliders
        BeautySliderItem(
            label = "Smooth",
            value = settings.smoothing,
            onValueChange = { onSettingsChanged(settings.copy(smoothing = it)) },
            tag = "smooth_slider"
        )
        BeautySliderItem(
            label = "Slimming",
            value = settings.contourSlimming,
            onValueChange = { onSettingsChanged(settings.copy(contourSlimming = it)) },
            tag = "slim_slider"
        )
        BeautySliderItem(
            label = "Big Eyes",
            value = settings.eyeBrightening,
            onValueChange = { onSettingsChanged(settings.copy(eyeBrightening = it)) },
            tag = "eyes_slider"
        )
        BeautySliderItem(
            label = "Whitening",
            value = settings.teethWhitening,
            onValueChange = { onSettingsChanged(settings.copy(teethWhitening = it)) },
            tag = "teeth_slider"
        )

        // Mesh Visualizer Toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Show Wireframe Mesh", color = Color.White, fontSize = 12.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = settings.showWireframeMesh,
                    onCheckedChange = { onSettingsChanged(settings.copy(showWireframeMesh = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF00E5FF),
                        checkedTrackColor = Color(0xFF00E5FF).copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.testTag("toggle_wireframe")
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Landmarks", color = Color.White, fontSize = 12.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = settings.showLandmarkPoints,
                    onCheckedChange = { onSettingsChanged(settings.copy(showLandmarkPoints = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFFF4081),
                        checkedTrackColor = Color(0xFFFF4081).copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.testTag("toggle_landmarks")
                )
            }
        }
    }
}

@Composable
private fun BeautySliderItem(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFFF4081),
                activeTrackColor = Color(0xFFFF4081),
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            ),
            modifier = Modifier.weight(1f).testTag(tag)
        )
        Text(
            text = "${(value * 100).toInt()}%",
            color = Color(0xFFFF4081),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(36.dp)
        )
    }
}
