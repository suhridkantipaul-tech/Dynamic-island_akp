package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import com.example.model.IslandSettings
import com.example.model.IslandState
import com.example.ui.components.DynamicIslandHost
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.util.HapticHelper

@Composable
fun CalibrationScreen(
    state: IslandState,
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Size Preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PILL PROPORTIONS PREVIEW",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                DynamicIslandHost(state = state, settings = settings)
            }
        }

        // Camera Cutout Auto-Detect & Presets
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "CUTOUT ALIGNMENT",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Real DisplayCutout detector button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppleBlue.copy(alpha = 0.14f))
                        .clickable {
                            val insets = ViewCompat.getRootWindowInsets(view)
                            val cutout = insets?.displayCutout
                            val rect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                cutout?.boundingRects?.firstOrNull()
                            } else null

                            if (rect != null && rect.width() > 0 && rect.height() > 0) {
                                val cutoutWidthDp = (rect.width() / density).toInt().coerceIn(80, 180)
                                val cutoutHeightDp = (rect.height() / density).toInt().coerceIn(24, 48)
                                val topDp = (rect.top / density).toInt().coerceIn(0, 40)
                                val screenWidthPx = view.width.takeIf { it > 0 } ?: 1080
                                val centerOffsetPx = rect.centerX() - (screenWidthPx / 2)
                                val xDp = (centerOffsetPx / density).toInt().coerceIn(-80, 80)

                                onSettingsChanged(
                                    settings.copy(
                                        xOffsetDp = xDp,
                                        yOffsetDp = topDp,
                                        pillWidthDp = (cutoutWidthDp + 44).coerceIn(96, 170),
                                        pillHeightDp = (cutoutHeightDp + 6).coerceIn(28, 44),
                                        cornerRadiusDp = ((cutoutHeightDp + 6) / 2).coerceIn(12, 22),
                                        notchPosition = "Center"
                                    )
                                )
                            } else {
                                // Standard Redmi / HyperOS punch-hole default
                                onSettingsChanged(
                                    settings.copy(
                                        xOffsetDp = 0,
                                        yOffsetDp = 10,
                                        pillWidthDp = 122,
                                        pillHeightDp = 34,
                                        cornerRadiusDp = 17,
                                        notchPosition = "Center"
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = null,
                            tint = AppleBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Auto-Detect Camera Cutout",
                            color = AppleBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetChip(
                        label = "Center Punch",
                        isSelected = settings.notchPosition == "Center" && settings.xOffsetDp == 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        onSettingsChanged(
                            settings.copy(
                                xOffsetDp = 0,
                                yOffsetDp = 10,
                                pillWidthDp = 122,
                                pillHeightDp = 34,
                                cornerRadiusDp = 17,
                                notchPosition = "Center"
                            )
                        )
                    }

                    PresetChip(
                        label = "Left Corner",
                        isSelected = settings.notchPosition == "Left",
                        modifier = Modifier.weight(1f)
                    ) {
                        onSettingsChanged(
                            settings.copy(
                                xOffsetDp = 16,
                                yOffsetDp = 10,
                                pillWidthDp = 114,
                                pillHeightDp = 34,
                                cornerRadiusDp = 17,
                                notchPosition = "Left"
                            )
                        )
                    }

                    PresetChip(
                        label = "Right Corner",
                        isSelected = settings.notchPosition == "Right",
                        modifier = Modifier.weight(1f)
                    ) {
                        onSettingsChanged(
                            settings.copy(
                                xOffsetDp = 16,
                                yOffsetDp = 10,
                                pillWidthDp = 114,
                                pillHeightDp = 34,
                                cornerRadiusDp = 17,
                                notchPosition = "Right"
                            )
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide Pill When Idle",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Show island only when an activity or alert is active",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = settings.hideIdlePill,
                        onCheckedChange = { onSettingsChanged(settings.copy(hideIdlePill = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppleGreen
                        )
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lock Horizontal in Landscape",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Keep Dynamic Island horizontal at top-center on rotation",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = settings.keepVisibleInLandscape,
                        onCheckedChange = { onSettingsChanged(settings.copy(keepVisibleInLandscape = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppleGreen
                        ),
                        modifier = Modifier.testTag("toggle_keep_landscape")
                    )
                }
            }
        }

        // Size & Position Sliders
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "POSITION & SIZE",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            onSettingsChanged(
                                settings.copy(
                                    xOffsetDp = 0,
                                    yOffsetDp = 10,
                                    pillWidthDp = 122,
                                    pillHeightDp = 34,
                                    cornerRadiusDp = 17,
                                    expandedWidthDp = 356,
                                    notchPosition = "Center"
                                )
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset",
                            tint = AppleBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            color = AppleBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SliderItem(
                    label = "Top Offset (Y)",
                    value = "${settings.yOffsetDp} dp",
                    currentValue = settings.yOffsetDp.toFloat(),
                    range = 0f..50f,
                    testTag = "slider_y_offset",
                    onValueChange = { onSettingsChanged(settings.copy(yOffsetDp = it.toInt())) }
                )

                SliderItem(
                    label = "Horizontal Offset (X)",
                    value = "${settings.xOffsetDp} dp",
                    currentValue = settings.xOffsetDp.toFloat(),
                    range = -80f..80f,
                    testTag = "slider_x_offset",
                    onValueChange = { onSettingsChanged(settings.copy(xOffsetDp = it.toInt())) }
                )

                SliderItem(
                    label = "Pill Width",
                    value = "${settings.pillWidthDp} dp",
                    currentValue = settings.pillWidthDp.toFloat(),
                    range = 80f..180f,
                    testTag = "slider_pill_width",
                    onValueChange = { onSettingsChanged(settings.copy(pillWidthDp = it.toInt())) }
                )

                SliderItem(
                    label = "Pill Height",
                    value = "${settings.pillHeightDp} dp",
                    currentValue = settings.pillHeightDp.toFloat(),
                    range = 24f..46f,
                    testTag = "slider_pill_height",
                    onValueChange = { onSettingsChanged(settings.copy(pillHeightDp = it.toInt())) }
                )

                SliderItem(
                    label = "Corner Radius",
                    value = "${settings.cornerRadiusDp} dp",
                    currentValue = settings.cornerRadiusDp.toFloat(),
                    range = 10f..24f,
                    testTag = "slider_corner_radius",
                    onValueChange = { onSettingsChanged(settings.copy(cornerRadiusDp = it.toInt())) }
                )

                SliderItem(
                    label = "Expanded Width",
                    value = "${settings.expandedWidthDp} dp",
                    currentValue = settings.expandedWidthDp.toFloat(),
                    range = 300f..380f,
                    testTag = "slider_expanded_width",
                    onValueChange = { onSettingsChanged(settings.copy(expandedWidthDp = it.toInt())) }
                )
            }
        }

        // Motion & Haptics
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ANIMATION & HAPTICS",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Spring Curve",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Apple Smooth", "Snappy", "Gentle").forEach { style ->
                        PresetChip(
                            label = style,
                            isSelected = settings.animationSpeed == style,
                            modifier = Modifier.weight(1f)
                        ) {
                            onSettingsChanged(settings.copy(animationSpeed = style))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Haptic Feedback",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = settings.hapticEnabled,
                        onCheckedChange = { onSettingsChanged(settings.copy(hapticEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppleGreen
                        )
                    )
                }

                if (settings.hapticEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Light", "Medium", "Strong").forEach { strength ->
                            PresetChip(
                                label = strength,
                                isSelected = settings.hapticStrength == strength,
                                modifier = Modifier.weight(1f)
                            ) {
                                onSettingsChanged(settings.copy(hapticStrength = strength))
                                HapticHelper.performHaptic(context, strength)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SliderItem(
                    label = "Auto-Collapse Delay",
                    value = "${settings.autoCollapseSeconds}s",
                    currentValue = settings.autoCollapseSeconds.toFloat(),
                    range = 2f..15f,
                    testTag = "slider_auto_collapse",
                    onValueChange = { onSettingsChanged(settings.copy(autoCollapseSeconds = it.toInt())) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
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
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
            Text(text = value, color = AppleBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = currentValue,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = AppleBlue,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PresetChip(
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) AppleBlue else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
