package com.gai.assistant.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.VisibilityThreshold
import com.gai.assistant.data.MotionLevel
import com.gai.assistant.data.PopupAnimation

/** Animation level from settings; provided by GAiThemeCore. */
val LocalMotion = staticCompositionLocalOf { MotionLevel.FULL }

/**
 * Entrance of the assistant panel (Android overlay, Windows tray popup).
 * [origin] is the corner/edge it grows from: bottom-centre on phones, bottom-right on Windows.
 */
fun popupEnter(style: PopupAnimation, motion: MotionLevel, origin: TransformOrigin): EnterTransition {
    if (motion == MotionLevel.OFF) return EnterTransition.None
    if (motion == MotionLevel.REDUCED) return fadeIn(tween(140))
    val fromRight = origin.pivotFractionX > 0.75f
    return when (style) {
        PopupAnimation.RISE ->
            slideInVertically(spring(0.8f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold)) { it / 3 } +
                scaleIn(spring(0.75f, Spring.StiffnessMediumLow), initialScale = 0.88f, transformOrigin = origin) +
                fadeIn(tween(200))
        // Springy bounce from small.
        PopupAnimation.POP ->
            scaleIn(spring(0.5f, Spring.StiffnessMediumLow), initialScale = 0.55f, transformOrigin = origin) +
                fadeIn(tween(160))
        // Grows open from its bottom edge, like a sheet unfolding.
        PopupAnimation.UNFOLD ->
            expandVertically(spring(0.85f, Spring.StiffnessLow), expandFrom = Alignment.Bottom) +
                fadeIn(tween(260))
        // Glides in from the side (the right edge on Windows, the bottom on phones).
        PopupAnimation.SLIDE ->
            if (fromRight) slideInHorizontally(spring(0.85f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold)) { it } + fadeIn(tween(220))
            else slideInVertically(spring(0.85f, Spring.StiffnessMediumLow, IntOffset.VisibilityThreshold)) { it } + fadeIn(tween(220))
        PopupAnimation.FADE -> fadeIn(tween(320))
    }
}

fun popupExit(style: PopupAnimation, motion: MotionLevel, origin: TransformOrigin): ExitTransition {
    if (motion == MotionLevel.OFF) return ExitTransition.None
    if (motion == MotionLevel.REDUCED) return fadeOut(tween(100))
    val fromRight = origin.pivotFractionX > 0.75f
    return when (style) {
        PopupAnimation.RISE -> slideOutVertically(tween(170)) { it / 4 } +
            scaleOut(tween(170), targetScale = 0.94f, transformOrigin = origin) + fadeOut(tween(150))
        PopupAnimation.POP -> scaleOut(tween(150), targetScale = 0.7f, transformOrigin = origin) + fadeOut(tween(140))
        PopupAnimation.UNFOLD -> shrinkVertically(tween(200), shrinkTowards = Alignment.Bottom) + fadeOut(tween(180))
        PopupAnimation.SLIDE ->
            if (fromRight) slideOutHorizontally(tween(180)) { it } + fadeOut(tween(160))
            else slideOutVertically(tween(180)) { it } + fadeOut(tween(160))
        PopupAnimation.FADE -> fadeOut(tween(180))
    }
}
