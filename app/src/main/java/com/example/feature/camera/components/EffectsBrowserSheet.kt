package com.example.feature.camera.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.effects.CameraEffect
import com.example.core.effects.EffectCatalog

@Composable
fun EffectsBrowserSheet(
    selectedEffect: CameraEffect,
    intensity: Float,
    onEffectSelected: (CameraEffect) -> Unit,
    onIntensityChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.94f))
            .padding(16.dp)
            .testTag("effects_browser_panel")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "GPU COLOR GRADING SHADERS",
                    color = Color(0xFF00E5FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${selectedEffect.name} — ${selectedEffect.description}",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Intensity slider if not True Tone
        if (selectedEffect.id != "none") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Strength",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.width(60.dp)
                )
                Slider(
                    value = intensity,
                    onValueChange = onIntensityChanged,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF00E5FF),
                        activeTrackColor = Color(0xFF00E5FF),
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.weight(1f).testTag("effect_intensity_slider")
                )
                Text(
                    text = "${(intensity * 100).toInt()}%",
                    color = Color(0xFF00E5FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(36.dp)
                )
            }
        }

        // Horizontal Carousel of Effects
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EffectCatalog.ALL_EFFECTS.forEach { effect ->
                val isSelected = effect.id == selectedEffect.id
                val gradientBrush = getGradientForEffect(effect.id)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEffectSelected(effect) }
                        .padding(4.dp)
                        .testTag("filter_${effect.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(gradientBrush)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = effect.name,
                        color = if (isSelected) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

private fun getGradientForEffect(id: String): Brush {
    return when (id) {
        "teal_orange" -> Brush.linearGradient(listOf(Color(0xFF00838F), Color(0xFFFF8F00)))
        "cyberpunk" -> Brush.linearGradient(listOf(Color(0xFFE040FB), Color(0xFF00E5FF)))
        "tokyo_noir" -> Brush.linearGradient(listOf(Color(0xFF212121), Color(0xFFE0E0E0)))
        "vintage_70s" -> Brush.linearGradient(listOf(Color(0xFFBF360C), Color(0xFFFFD54F)))
        "golden_hour" -> Brush.linearGradient(listOf(Color(0xFFFF6F00), Color(0xFFFFEE58)))
        "emerald_mint" -> Brush.linearGradient(listOf(Color(0xFF1B5E20), Color(0xFF69F0AE)))
        "pastel_dream" -> Brush.linearGradient(listOf(Color(0xFFF48FB1), Color(0xFF80DEEA)))
        "thermal" -> Brush.linearGradient(listOf(Color(0xFF311B92), Color(0xFFFF1744), Color(0xFFFFEA00)))
        else -> Brush.linearGradient(listOf(Color(0xFF546E7A), Color(0xFFB0BEC5)))
    }
}
