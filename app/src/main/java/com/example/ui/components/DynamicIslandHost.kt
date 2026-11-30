package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.IslandSettings
import com.example.model.IslandState
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.ApplePink
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.IslandBlack

@Composable
fun DynamicIslandHost(
    state: IslandState,
    settings: IslandSettings,
    modifier: Modifier = Modifier,
    isOverlayMode: Boolean = false,
    onExpand: () -> Unit = {},
    onCollapse: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val isExpanded = state.mode == IslandMode.EXPANDED
    val isSplit = state.mode == IslandMode.SPLIT
    val isMini = state.mode == IslandMode.MINI
    val isIdle = state.mode == IslandMode.IDLE

    val animSpec: AnimationSpec<Dp> = remember(settings.animationSpeed) {
        when (settings.animationSpeed) {
            "Snappy" -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 480f
            )
            "Gentle" -> spring(
                dampingRatio = 0.88f,
                stiffness = 260f
            )
            else -> spring( // Apple Smooth
                dampingRatio = 0.78f,
                stiffness = 360f
            )
        }
    }

    val targetWidth: Dp = when {
        isExpanded -> settings.expandedWidthDp.dp
        isSplit -> (settings.pillWidthDp + 34).dp
        isMini -> (settings.pillWidthDp + 64).dp
        else -> settings.pillWidthDp.dp
    }

    val targetHeight: Dp = when {
        isExpanded -> when (state.primaryEvent) {
            is IslandEvent.Music -> 174.dp
            is IslandEvent.IncomingCall -> 152.dp
            is IslandEvent.Notification -> 122.dp
            is IslandEvent.Timer -> 96.dp
            is IslandEvent.Charging,
            is IslandEvent.Volume,
            is IslandEvent.Connectivity,
            is IslandEvent.Ringer -> 80.dp
            else -> 120.dp
        }
        else -> settings.pillHeightDp.dp
    }

    val targetCornerRadius: Dp = when {
        isExpanded -> when (state.primaryEvent) {
            is IslandEvent.Charging,
            is IslandEvent.Volume,
            is IslandEvent.Connectivity,
            is IslandEvent.Ringer -> 40.dp
            else -> 38.dp
        }
        else -> settings.cornerRadiusDp.dp
    }

    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = animSpec, label = "island_width")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = animSpec, label = "island_height")
    val animatedCornerRadius by animateDpAsState(targetValue = targetCornerRadius, animationSpec = animSpec, label = "island_corner")

    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier.testTag("dynamic_island_container"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Pure OLED Black Dynamic Island Pill
        Box(
            modifier = Modifier
                .width(animatedWidth)
                .height(animatedHeight)
                .clip(RoundedCornerShape(animatedCornerRadius))
                .background(IslandBlack)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    if (isExpanded) {
                        onCollapse()
                    } else if (!isIdle) {
                        onExpand()
                    }
                }
                .pointerInput(state.mode) {
                    detectVerticalDragGestures { change, dragAmount ->
                        if (dragAmount < -18f) {
                            change.consume()
                            if (isExpanded) onCollapse() else onDismiss()
                        } else if (dragAmount > 18f && !isExpanded && !isIdle) {
                            change.consume()
                            onExpand()
                        }
                    }
                }
                .testTag("primary_island_pill"),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = state.mode to state.primaryEvent,
                contentKey = { (mode, event) ->
                    Triple(mode, event?.id, event?.javaClass?.simpleName)
                },
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)))
                        .togetherWith(fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(110)))
                },
                label = "island_inner_content"
            ) { (targetMode, targetEvent) ->
                IslandContent(
                    event = targetEvent,
                    mode = targetMode,
                    settings = settings,
                    onDismiss = onDismiss,
                    onCollapse = onCollapse
                )
            }
        }

        // Secondary detached circular pill in Split mode
        AnimatedVisibility(
            visible = isSplit && state.secondaryEvent != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.8f)
        ) {
            val secondary = state.secondaryEvent
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(settings.pillHeightDp.dp)
                    .clip(CircleShape)
                    .background(IslandBlack)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onExpand() }
                    .testTag("secondary_island_pill"),
                contentAlignment = Alignment.Center
            ) {
                SecondaryPillGlyph(event = secondary)
            }
        }
    }
}

@Composable
private fun SecondaryPillGlyph(event: IslandEvent?) {
    when (event) {
        is IslandEvent.Timer -> {
            val secs = event.remainingSeconds
            Text(
                text = if (secs >= 60) "${secs / 60}m" else "${secs}s",
                color = AppleOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        is IslandEvent.Music -> {
            WaveformAnimation(
                isPlaying = event.isPlaying,
                barCount = 3,
                barWidth = 2.dp,
                barSpacing = 1.5.dp,
                maxHeight = 12.dp,
                barColor = ApplePink
            )
        }
        is IslandEvent.Charging -> {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Charging",
                tint = AppleGreen,
                modifier = Modifier.size(14.dp)
            )
        }
        is IslandEvent.IncomingCall -> {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = "Call",
                tint = AppleGreen,
                modifier = Modifier.size(14.dp)
            )
        }
        is IslandEvent.Connectivity -> {
            Icon(
                imageVector = Icons.Default.Headphones,
                contentDescription = "Connected",
                tint = AppleTeal,
                modifier = Modifier.size(14.dp)
            )
        }
        is IslandEvent.Notification -> {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Notification",
                tint = AppleBlue,
                modifier = Modifier.size(14.dp)
            )
        }
        else -> {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = AppleOrange,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
