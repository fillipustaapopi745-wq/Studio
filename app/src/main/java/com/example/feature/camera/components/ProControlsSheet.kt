package com.example.feature.camera.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.camera.ProSettings
import com.example.core.camera.WhiteBalancePreset
import kotlin.math.sin

@Composable
fun ProControlsSheet(
    settings: ProSettings,
    onSettingsChanged: (ProSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val isoList = listOf("AUTO", "50", "100", "200", "400", "800", "1600", "3200")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.92f))
            .padding(16.dp)
            .testTag("pro_controls_panel")
    ) {
        // Header with Live Histogram
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PRO MANUAL EXPOSURE",
                    color = Color(0xFFFFD54F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "EV ${if (settings.exposureCompensation > 0) "+" else ""}${settings.exposureCompensation} | ISO ${settings.iso} | ${settings.whiteBalance.label}",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 11.sp
                )
            }

            // Live Histogram Canvas
            Box(
                modifier = Modifier
                    .size(width = 90.dp, height = 36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(2.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(32.dp)) {
                    val w = size.width
                    val h = size.height

                    val pathLuma = Path()
                    pathLuma.moveTo(0f, h)
                    for (i in 0..20) {
                        val normX = (i / 20f) * w
                        val amp = sin((i / 20f) * Math.PI).toFloat() * (0.8f + (settings.exposureCompensation * 0.05f))
                        val y = h - (amp.coerceIn(0.1f, 0.95f) * h)
                        pathLuma.lineTo(normX, y)
                    }
                    pathLuma.lineTo(w, h)
                    drawPath(path = pathLuma, color = Color(0xFFFFD54F).copy(alpha = 0.4f))
                    drawPath(path = pathLuma, color = Color(0xFFFFD54F), style = Stroke(width = 1.5f))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Exposure Compensation (EV) Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EV",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(36.dp)
            )
            Slider(
                value = settings.exposureCompensation.toFloat(),
                onValueChange = { newVal ->
                    onSettingsChanged(settings.copy(exposureCompensation = newVal.toInt()))
                },
                valueRange = settings.minExposure.toFloat()..settings.maxExposure.toFloat(),
                steps = (settings.maxExposure - settings.minExposure - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFD54F),
                    activeTrackColor = Color(0xFFFFD54F),
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.weight(1f).testTag("ev_slider")
            )
            Text(
                text = String.format("%+d", settings.exposureCompensation),
                color = Color(0xFFFFD54F),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(36.dp)
            )
        }

        // ISO Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ISO",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 8.dp)
            )
            isoList.forEach { iso ->
                val selected = settings.iso == iso
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.1f))
                        .clickable { onSettingsChanged(settings.copy(iso = iso)) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iso,
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // White Balance Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WB",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 8.dp)
            )
            WhiteBalancePreset.values().forEach { wb ->
                val selected = settings.whiteBalance == wb
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.1f))
                        .clickable { onSettingsChanged(settings.copy(whiteBalance = wb)) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = wb.label.substringBefore(" "),
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
