package com.mythical.robocarcontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mythical.robocarcontrol.domain.model.MovementDirection

/**
 * Connected Material 3 Expressive 3x3 directional pad:
 * - Tight 4dp inner spacing between buttons
 * - Large rounded outer corners (28dp), crisp inner corners (8dp)
 * - Smooth spring shape-morphing to rounded pill (28dp) when pressed/active
 */
@Composable
fun DirectionalPad(
    activeDirection: MovementDirection,
    enabled: Boolean,
    hapticEnabled: Boolean,
    onPressDirection: (MovementDirection) -> Unit,
    onRelease: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 74.dp
) {
    val outer = 28.dp
    val inner = 8.dp
    val gap = 4.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            PadKey(
                icon = Icons.Rounded.NorthWest,
                label = "FL",
                accessibilityLabel = "Forward Left",
                isActive = activeDirection == MovementDirection.FORWARD_LEFT,
                isDiagonal = true,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = outer, topEnd = inner, bottomStart = inner, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.FORWARD_LEFT) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
            PadKey(
                icon = Icons.Rounded.ArrowUpward,
                label = "FWD",
                accessibilityLabel = "Forward",
                isActive = activeDirection == MovementDirection.FORWARD,
                isDiagonal = false,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.FORWARD) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
            PadKey(
                icon = Icons.Rounded.NorthEast,
                label = "FR",
                accessibilityLabel = "Forward Right",
                isActive = activeDirection == MovementDirection.FORWARD_RIGHT,
                isDiagonal = true,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = outer, bottomStart = inner, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.FORWARD_RIGHT) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            PadKey(
                icon = Icons.Rounded.ArrowBack,
                label = "LEFT",
                accessibilityLabel = "Turn Left",
                isActive = activeDirection == MovementDirection.LEFT,
                isDiagonal = false,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.LEFT) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
            StopPadKey(
                isStopped = activeDirection == MovementDirection.STOP,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                onStop = onStopClick,
                modifier = Modifier.weight(1f)
            )
            PadKey(
                icon = Icons.Rounded.ArrowForward,
                label = "RIGHT",
                accessibilityLabel = "Turn Right",
                isActive = activeDirection == MovementDirection.RIGHT,
                isDiagonal = false,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.RIGHT) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            PadKey(
                icon = Icons.Rounded.SouthWest,
                label = "BL",
                accessibilityLabel = "Backward Left",
                isActive = activeDirection == MovementDirection.BACKWARD_LEFT,
                isDiagonal = true,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.BACKWARD_LEFT) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
            PadKey(
                icon = Icons.Rounded.ArrowDownward,
                label = "REV",
                accessibilityLabel = "Backward",
                isActive = activeDirection == MovementDirection.BACKWARD,
                isDiagonal = false,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = inner,
                onPress = { onPressDirection(MovementDirection.BACKWARD) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
            PadKey(
                icon = Icons.Rounded.SouthEast,
                label = "BR",
                accessibilityLabel = "Backward Right",
                isActive = activeDirection == MovementDirection.BACKWARD_RIGHT,
                isDiagonal = true,
                enabled = enabled,
                hapticEnabled = hapticEnabled,
                keyHeight = keyHeight,
                topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = outer,
                onPress = { onPressDirection(MovementDirection.BACKWARD_RIGHT) },
                onRelease = onRelease,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PadKey(
    icon: ImageVector,
    label: String,
    accessibilityLabel: String,
    isActive: Boolean,
    isDiagonal: Boolean,
    enabled: Boolean,
    hapticEnabled: Boolean,
    keyHeight: Dp,
    topStart: Dp,
    topEnd: Dp,
    bottomStart: Dp,
    bottomEnd: Dp,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val latestOnPress by rememberUpdatedState(onPress)
    val latestOnRelease by rememberUpdatedState(onRelease)
    val latestHapticEnabled by rememberUpdatedState(hapticEnabled)
    val latestEnabled by rememberUpdatedState(enabled)

    val highlighted = isActive || isPressed
    val spatialDpSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val activeRadius = 28.dp

    val animatedTopStart by animateDpAsState(if (highlighted) activeRadius else topStart, spatialDpSpec, label = "ts")
    val animatedTopEnd by animateDpAsState(if (highlighted) activeRadius else topEnd, spatialDpSpec, label = "te")
    val animatedBottomStart by animateDpAsState(if (highlighted) activeRadius else bottomStart, spatialDpSpec, label = "bs")
    val animatedBottomEnd by animateDpAsState(if (highlighted) activeRadius else bottomEnd, spatialDpSpec, label = "be")

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else if (isActive) 0.98f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "padScale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            highlighted -> MaterialTheme.colorScheme.primary
            isDiagonal -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "padContainer"
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            highlighted -> MaterialTheme.colorScheme.onPrimary
            isDiagonal -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "padContent"
    )

    Surface(
        color = containerColor.copy(alpha = if (enabled) 1f else 0.45f),
        contentColor = contentColor.copy(alpha = if (enabled) 1f else 0.6f),
        shape = RoundedCornerShape(
            topStart = animatedTopStart,
            topEnd = animatedTopEnd,
            bottomStart = animatedBottomStart,
            bottomEnd = animatedBottomEnd
        ),
        tonalElevation = if (highlighted) 6.dp else 2.dp,
        modifier = modifier
            .height(keyHeight)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.Button
                contentDescription = accessibilityLabel
                stateDescription = if (highlighted) "Active" else "Idle"
                onClick(label = "Move $accessibilityLabel") {
                    if (latestEnabled) {
                        latestOnPress()
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled) return@awaitEachGesture
                    down.consume()
                    isPressed = true
                    if (latestHapticEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    latestOnPress()
                    waitForUpOrCancellation()
                    isPressed = false
                    latestOnRelease()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (isDiagonal) 22.dp else 28.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StopPadKey(
    isStopped: Boolean,
    hapticEnabled: Boolean,
    keyHeight: Dp,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }
    val latestOnStop by rememberUpdatedState(onStop)
    val latestHapticEnabled by rememberUpdatedState(hapticEnabled)

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) 28.dp else 12.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "stopRadius"
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "stopPadScale"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isStopped) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "stopPadColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isStopped) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "stopPadContent"
    )

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(cornerRadius),
        tonalElevation = 4.dp,
        modifier = modifier
            .height(keyHeight)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.Button
                contentDescription = "Stop car"
                stateDescription = if (isStopped) "Stopped" else "Moving"
                onClick(label = "Stop car") {
                    latestOnStop()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    if (latestHapticEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    latestOnStop()
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "STOP",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
