package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslandSettings
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.IslandCard
import com.example.ui.theme.IslandCardBorder
import com.example.ui.theme.IslandTextPrimary
import com.example.ui.theme.IslandTextSecondary
import com.example.util.HapticHelper

@Composable
fun CalibrationScreen(
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Preset selectors
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = IslandCard),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "DEVICE CAMERA CUTOUT PRESETS",
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetButton(
                        label = "iPhone 17 Pro",
                        isSelected = settings.pillWidthDp == 125 && settings.xOffsetDp == 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        onSettingsChanged(
                            settings.copy(
                                xOffsetDp = 0,
                                yOffsetDp = 12,
                                pillWidthDp = 125,
                                pillHeightDp = 36,
                                cornerRadiusDp = 18,
                                notchPosition = "Center"
                            )
                        )
                    }

                    PresetButton(
                        label = "Pixel / Galaxy",
                        isSelected = settings.pillWidthDp == 110 && settings.yOffsetDp == 10,
                        modifier = Modifier.weight(1f)
                    ) {
                        onSettingsChanged(
                            settings.copy(
                                xOffsetDp = 0,
                                yOffsetDp = 10,
                                pillWidthDp = 110,
                                pillHeightDp = 34,
                                cornerRadiusDp = 17,
                                notchPosition = "Center"
                            )
                        )
                    }

                    PresetButton(
                        label = "Corner Hole",
                        isSelected = settings.xOffsetDp != 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        onSettingsChanged(
                            settings.copy(
                                xOffsetDp = -50,
                                yOffsetDp = 12,
                                pillWidthDp = 110,
                                pillHeightDp = 34,
                                cornerRadiusDp = 17,
                                notchPosition = "Left"
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Position & Size Sliders Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = IslandCard),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DIMENSIONS & POSITIONING",
                        color = IslandTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            onSettingsChanged(
                                settings.copy(
                                    xOffsetDp = 0,
                                    yOffsetDp = 12,
                                    pillWidthDp = 125,
                                    pillHeightDp = 36,
                                    cornerRadiusDp = 18,
                                    expandedWidthDp = 360
                                )
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset",
                            tint = AppleTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            color = AppleTeal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Y Offset (Distance from top)
                SliderItem(
                    label = "Top Margin (Y Offset)",
                    value = "${settings.yOffsetDp} dp",
                    currentValue = settings.yOffsetDp.toFloat(),
                    range = 0f..50f,
                    testTag = "slider_y_offset",
                    onValueChange = { onSettingsChanged(settings.copy(yOffsetDp = it.toInt())) }
                )

                // X Offset (Horizontal shift)
                SliderItem(
                    label = "Horizontal Shift (X Offset)",
                    value = "${settings.xOffsetDp} dp",
                    currentValue = settings.xOffsetDp.toFloat(),
                    range = -80f..80f,
                    testTag = "slider_x_offset",
                    onValueChange = { onSettingsChanged(settings.copy(xOffsetDp = it.toInt())) }
                )

                // Pill Width
                SliderItem(
                    label = "Pill Width",
                    value = "${settings.pillWidthDp} dp",
                    currentValue = settings.pillWidthDp.toFloat(),
                    range = 80f..180f,
                    testTag = "slider_pill_width",
                    onValueChange = { onSettingsChanged(settings.copy(pillWidthDp = it.toInt())) }
                )

                // Pill Height
                SliderItem(
                    label = "Pill Height",
                    value = "${settings.pillHeightDp} dp",
                    currentValue = settings.pillHeightDp.toFloat(),
                    range = 24f..48f,
                    testTag = "slider_pill_height",
                    onValueChange = { onSettingsChanged(settings.copy(pillHeightDp = it.toInt())) }
                )

                // Corner Radius
                SliderItem(
                    label = "Corner Radius",
                    value = "${settings.cornerRadiusDp} dp",
                    currentValue = settings.cornerRadiusDp.toFloat(),
                    range = 8f..24f,
                    testTag = "slider_corner_radius",
                    onValueChange = { onSettingsChanged(settings.copy(cornerRadiusDp = it.toInt())) }
                )

                // Expanded Width
                SliderItem(
                    label = "Expanded Card Width",
                    value = "${settings.expandedWidthDp} dp",
                    currentValue = settings.expandedWidthDp.toFloat(),
                    range = 300f..380f,
                    testTag = "slider_expanded_width",
                    onValueChange = { onSettingsChanged(settings.copy(expandedWidthDp = it.toInt())) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Animation Physics & Haptic Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = IslandCard),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "MOTION & HAPTICS",
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Spring Transition Style",
                    color = IslandTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Apple Smooth", "Snappy", "Bouncy").forEach { style ->
                        PresetButton(
                            label = style,
                            isSelected = settings.animationSpeed == style,
                            modifier = Modifier.weight(1f)
                        ) {
                            onSettingsChanged(settings.copy(animationSpeed = style))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Haptic Vibration Intensity",
                    color = IslandTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Light", "Medium", "Strong").forEach { strength ->
                        PresetButton(
                            label = strength,
                            isSelected = settings.hapticStrength == strength,
                            modifier = Modifier.weight(1f)
                        ) {
                            onSettingsChanged(settings.copy(hapticStrength = strength))
                            HapticHelper.performHaptic(context, strength)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                SliderItem(
                    label = "Auto-Collapse Duration",
                    value = "${settings.autoCollapseSeconds} seconds",
                    currentValue = settings.autoCollapseSeconds.toFloat(),
                    range = 2f..15f,
                    testTag = "slider_auto_collapse",
                    onValueChange = { onSettingsChanged(settings.copy(autoCollapseSeconds = it.toInt())) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SliderItem(
    label: String,
    value: String,
    currentValue: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String = ""
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = Color(0xFFD1D1D6), fontSize = 13.sp)
            Text(text = value, color = AppleTeal, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Slider(
            value = currentValue,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = AppleBlue,
                inactiveTrackColor = Color(0xFF2C2C2E)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PresetButton(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) AppleBlue else Color(0xFF242630))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else Color(0xFFB0B0B8),
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
