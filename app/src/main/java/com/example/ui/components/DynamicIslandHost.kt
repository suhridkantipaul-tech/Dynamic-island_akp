package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.IslandBlack
import java.util.Locale

@Composable
fun DynamicIslandHost(
    state: IslandState,
    settings: IslandSettings,
    modifier: Modifier = Modifier,
    isInteractiveInOverlay: Boolean = false,
    onExpand: () -> Unit = {},
    onCollapse: () -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val isExpanded = state.mode == IslandMode.EXPANDED
    val isSplit = state.mode == IslandMode.SPLIT
    val isMini = state.mode == IslandMode.MINI
    val isIdle = state.mode == IslandMode.IDLE

    // Calculate spring physics based on settings
    val animSpec: AnimationSpec<Dp> = remember(settings.animationSpeed) {
        when (settings.animationSpeed) {
            "Snappy" -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
            "Bouncy" -> spring(
                dampingRatio = Spring.DampingRatioHighBouncy,
                stiffness = Spring.StiffnessLow
            )
            else -> spring( // Apple Smooth
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        }
    }

    // Determine target dimensions
    val targetWidth: Dp = when {
        isExpanded -> settings.expandedWidthDp.dp
        isSplit -> (settings.pillWidthDp + 20).dp
        isMini -> (settings.pillWidthDp + 30).dp
        else -> settings.pillWidthDp.dp
    }

    val targetHeight: Dp = when {
        isExpanded -> 180.dp
        else -> settings.pillHeightDp.dp
    }

    val targetCornerRadius: Dp = when {
        isExpanded -> 36.dp
        else -> settings.cornerRadiusDp.dp
    }

    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = animSpec, label = "width_anim")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = animSpec, label = "height_anim")
    val animatedCornerRadius by animateDpAsState(targetValue = targetCornerRadius, animationSpec = animSpec, label = "corner_anim")

    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .testTag("dynamic_island_container"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Primary Island Pill
        Box(
            modifier = Modifier
                .width(animatedWidth)
                .height(animatedHeight)
                .shadow(elevation = 16.dp, shape = RoundedCornerShape(animatedCornerRadius))
                .clip(RoundedCornerShape(animatedCornerRadius))
                .background(IslandBlack)
                .border(
                    width = 0.5.dp,
                    color = Color(0xFF262830),
                    shape = RoundedCornerShape(animatedCornerRadius)
                )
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
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            // Swipe up to collapse or dismiss
                            if (dragAmount.y < -20f) {
                                change.consume()
                                if (isExpanded) onCollapse() else onDismiss()
                            }
                        }
                    )
                }
                .testTag("primary_island_pill"),
            contentAlignment = Alignment.Center
        ) {
            IslandContent(
                event = state.primaryEvent,
                mode = state.mode,
                onDismiss = onDismiss
            )
        }

        // Secondary circular pill if in SPLIT mode
        AnimatedVisibility(
            visible = isSplit && state.secondaryEvent != null,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium))
        ) {
            val secondary = state.secondaryEvent
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(settings.pillHeightDp.dp)
                    .shadow(12.dp, CircleShape)
                    .clip(CircleShape)
                    .background(IslandBlack)
                    .border(0.5.dp, Color(0xFF262830), CircleShape)
                    .clickable {
                        onExpand()
                    }
                    .testTag("secondary_island_pill"),
                contentAlignment = Alignment.Center
            ) {
                if (secondary is IslandEvent.Timer) {
                    val secs = secondary.remainingSeconds % 60
                    Text(
                        text = "${secs}s",
                        color = AppleOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = AppleOrange,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
