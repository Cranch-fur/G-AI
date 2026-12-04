package com.gai.assistant.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.gai.assistant.data.MotionLevel

/** Material 3 "emphasized decelerate" curve, used for everything entering the screen. */
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** Delay between consecutive staggered elements. */
const val STAGGER_MS = 70

/**
 * Entrance animation for one element of a screen: fades in, rises by [rise] and settles from a
 * slightly smaller scale. [index] staggers elements so a screen builds up top-to-bottom instead
 * of popping in all at once. With [play] = false the element is shown immediately (used when a
 * screen is re-entered and the intro has already played).
 */
fun Modifier.introReveal(
    play: Boolean,
    index: Int = 0,
    rise: Dp = 18.dp,
    startScale: Float = 0.96f,
    origin: TransformOrigin = TransformOrigin.Center,
): Modifier = composed {
    val motion = LocalMotion.current
    val animate = play && motion != MotionLevel.OFF
    val reduced = motion == MotionLevel.REDUCED
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate && progress.value < 1f) {
            // Stagger through the animation spec (frame clock), not a wall-clock delay.
            // Reduced motion: one quick fade, no stagger, no movement.
            progress.animateTo(
                1f,
                if (reduced) tween(160) else tween(520, delayMillis = index * STAGGER_MS, easing = EmphasizedDecelerate),
            )
        }
    }
    val risePx = if (reduced) 0f else with(LocalDensity.current) { rise.toPx() }
    val fromScale = if (reduced) 1f else startScale
    graphicsLayer {
        val p = progress.value
        alpha = if (reduced) p else (p * 1.6f).coerceAtMost(1f)
        translationY = (1f - p) * risePx
        val s = fromScale + (1f - fromScale) * p
        scaleX = s
        scaleY = s
        transformOrigin = origin
    }
}

/**
 * Logo entrance: springs up from small with a little overshoot and a quarter-turn wobble,
 * like the sparkle "landing". Plays once per [play] = true.
 */
fun Modifier.logoIntro(play: Boolean): Modifier = composed {
    if (!play || LocalMotion.current != MotionLevel.FULL) return@composed this
    val scale = remember { Animatable(if (play) 0.35f else 1f) }
    val rot = remember { Animatable(if (play) -24f else 0f) }
    val alpha = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(play) {
        if (!play) return@LaunchedEffect
        launch { alpha.animateTo(1f, tween(260)) }
        launch { rot.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
        scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
    }
    graphicsLayer {
        this.alpha = alpha.value
        scaleX = scale.value
        scaleY = scale.value
        rotationZ = rot.value
    }
}
