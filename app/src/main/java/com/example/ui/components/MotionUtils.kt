package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.util.ChallengeCalendar
import kotlinx.coroutines.delay

/**
 * Smooth OriginOS-inspired count-up number animation for INR amounts.
 * Counts from 0 to [target] on every fresh app open ([replayKey] change),
 * and smoothly eases to new values when the user logs savings.
 */
@Composable
fun rememberAnimatedRupeeText(
    target: Double,
    replayKey: Int,
    durationMillis: Int = 900,
    delayMillis: Int = 0
): State<String> {
    val animatable = remember { Animatable(0f) }
    val state = remember { androidx.compose.runtime.mutableStateOf(ChallengeCalendar.formatInr(0.0)) }

    LaunchedEffect(replayKey) {
        if (replayKey > 0) {
            animatable.snapTo(0f)
            if (delayMillis > 0) delay(delayMillis.toLong())
            animatable.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
            ) {
                state.value = ChallengeCalendar.formatInr(value.toDouble())
            }
            state.value = ChallengeCalendar.formatInr(target)
        }
    }

    LaunchedEffect(target) {
        animatable.animateTo(
            targetValue = target.toFloat(),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            )
        ) {
            state.value = ChallengeCalendar.formatInr(value.toDouble())
        }
        state.value = ChallengeCalendar.formatInr(target)
    }

    return state
}

@Composable
fun rememberAnimatedFloatValue(
    target: Float,
    replayKey: Int,
    durationMillis: Int = 850,
    delayMillis: Int = 0
): Float {
    val animatable = remember { Animatable(0f) }

    LaunchedEffect(replayKey) {
        animatable.snapTo(0f)
        if (delayMillis > 0) delay(delayMillis.toLong())
        animatable.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(target) {
        animatable.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    return animatable.value
}

/**
 * Staggered OriginOS spring entrance animation (soft rise + slight scale settle + fade)
 * triggered each time the app opens.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    replayKey: Int
): Modifier = composed {
    val progress = remember(replayKey, index) { Animatable(0f) }

    LaunchedEffect(replayKey, index) {
        delay((index * 55L).coerceAtMost(320L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 28.dp.toPx()
        val s = 0.96f + 0.04f * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Soft tactile liquid press feedback for cards & primary buttons.
 */
fun Modifier.liquidPress(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "liquid_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
