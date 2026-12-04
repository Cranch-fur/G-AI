package com.gai.assistant.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.MotionLevel
import com.gai.assistant.ui.components.LocalMotion
import com.gai.assistant.ui.theme.LocalDesign
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * "Liquid glass": slowly drifting colour light behind the UI, and surfaces that
 * show a blurred, tinted copy of it with a specular rim. Real blur needs Android 12+;
 * older versions get a frosted tint instead.
 */
@Stable
class GlassState(
    val dark: Boolean,
    private val colors: List<Color>,
    private val base: Color,
    private val phase: () -> Float,
    /** false = no app-drawn backdrop (e.g. the overlay, which blurs the window behind instead). */
    val hasBackdrop: Boolean,
) {
    var rootSize by mutableStateOf(Size.Zero)

    fun draw(scope: DrawScope, size: Size) {
        with(scope) {
            drawRect(base, topLeft = Offset.Zero, size = size)
            if (size.width > 0f && colors.size >= 3) drawBlobs(size)
        }
    }

    private fun DrawScope.drawBlobs(size: Size) {
        run {
            val t = phase()
            val w = size.width
            val h = size.height
            val m = max(w, h)
            blob(colors[0], Offset(w * (0.18f + 0.14f * sin(t)), h * (0.16f + 0.07f * cos(2 * t))), m * 0.55f)
            blob(colors[1], Offset(w * (0.88f + 0.10f * cos(t)), h * (0.45f + 0.10f * sin(2 * t))), m * 0.50f)
            blob(colors[2], Offset(w * (0.30f + 0.22f * cos(t + 1f)), h * (0.86f + 0.06f * sin(t))), m * 0.60f)
        }
    }

    private fun DrawScope.blob(c: Color, center: Offset, radius: Float) {
        drawCircle(
            brush = Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), center = center, radius = radius),
            radius = radius,
            center = center,
        )
    }
}

val LocalGlass = compositionLocalOf<GlassState?> { null }

/** Whether real backdrop blur is available (Android 12+, always on desktop). */
val LocalBlurSupported = staticCompositionLocalOf { true }

/** Root background. When glass is off it's a plain theme background. */
@Composable
fun GlassBackground(enabled: Boolean, dark: Boolean, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    if (!enabled) {
        Box(Modifier.fillMaxSize().background(cs.background)) {
            CompositionLocalProvider(LocalGlass provides null, LocalContentColor provides cs.onBackground) { content() }
        }
        return
    }
    // The drifting light redraws every frame; only with full motion (saves battery on low-end phones).
    val drifting = LocalMotion.current == MotionLevel.FULL
    val phase = if (drifting) {
        rememberInfiniteTransition(label = "glass").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing)),
            label = "phase",
        )
    } else remember { mutableStateOf(0.6f) }
    val colors = listOf(
        cs.primary.copy(alpha = if (dark) 0.42f else 0.36f),
        cs.tertiary.copy(alpha = if (dark) 0.30f else 0.28f),
        cs.secondary.copy(alpha = if (dark) 0.36f else 0.32f),
    )
    val state = remember(dark, colors, cs.background, drifting) {
        GlassState(dark, colors, cs.background, { phase.value }, hasBackdrop = true)
    }
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { state.rootSize = it.toSize() }
            .drawBehind { state.draw(this, size) }
    ) {
        CompositionLocalProvider(LocalGlass provides state, LocalContentColor provides cs.onBackground) { content() }
    }
}

/** A card/pill styled by the current design style: glass, tonal Material, or outlined Minimal. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = LocalDesign.current.card,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlass.current
    val cs = MaterialTheme.colorScheme
    if (glass == null) {
        val surface = when (LocalDesign.current.style) {
            // Minimal: flat, outlined
            DesignStyle.MINIMAL -> modifier
                .clip(shape)
                .background(cs.surface)
                .border(1.dp, cs.outlineVariant, shape)
            // Material (and glass-without-backdrop fallback): tonal surface
            else -> modifier
                .clip(shape)
                .background(cs.surfaceContainerHigh)
        }
        Box(surface) {
            CompositionLocalProvider(LocalContentColor provides cs.onSurface) { content() }
        }
        return
    }
    val dark = glass.dark
    val blur = LocalBlurSupported.current && glass.hasBackdrop
    var origin by remember { mutableStateOf(Offset.Zero) }

    val tint = when {
        dark && blur -> cs.surface.copy(alpha = 0.38f)
        dark -> cs.surface.copy(alpha = 0.74f)
        blur -> Color.White.copy(alpha = 0.46f)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val rim = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.30f else 0.95f),
            Color.White.copy(alpha = if (dark) 0.04f else 0.20f),
            Color.White.copy(alpha = if (dark) 0.14f else 0.65f),
        )
    )
    val sheen = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.08f else 0.40f),
        0.5f to Color.Transparent,
    )

    Box(
        modifier
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clip(shape)
    ) {
        if (blur) {
            Canvas(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = BlurEffect(56f, 56f, TileMode.Clamp) }
            ) {
                translate(-origin.x, -origin.y) { glass.draw(this, glass.rootSize) }
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .background(tint)
                .background(sheen)
                .border(1.dp, rim, shape)
        )
        CompositionLocalProvider(LocalContentColor provides cs.onSurface) { content() }
    }
}
