package com.gai.assistant.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.ui.theme.LocalDesign

/** Tiny mock of a card in each style, drawn with the current theme colours. */
@Composable
fun StylePreview(style: DesignStyle, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val brand = design.brand
    val accent = if (style == DesignStyle.MINIMAL) cs.onSurface else brand[0]
    val outer = RoundedCornerShape(14.dp)
    val inner = when (style) {
        DesignStyle.MATERIAL -> RoundedCornerShape(10.dp)
        DesignStyle.GLASS -> RoundedCornerShape(12.dp)
        DesignStyle.MINIMAL -> RoundedCornerShape(4.dp)
    }
    val backdrop = when (style) {
        DesignStyle.GLASS -> Modifier.background(
            Brush.linearGradient(
                listOf(brand[0].copy(alpha = 0.55f), brand[2].copy(alpha = 0.45f), brand[1].copy(alpha = 0.55f))
            )
        )
        else -> Modifier.background(cs.background)
    }
    val card = when (style) {
        DesignStyle.MATERIAL -> Modifier.background(cs.surfaceContainerHigh)
        DesignStyle.GLASS -> Modifier
            .background(Color.White.copy(alpha = if (design.dark) 0.16f else 0.5f))
            .border(1.dp, Color.White.copy(alpha = if (design.dark) 0.3f else 0.8f), inner)
        DesignStyle.MINIMAL -> Modifier.border(1.dp, cs.outline, inner)
    }
    Box(
        modifier
            .height(86.dp)
            .clip(outer)
            .then(backdrop)
            .padding(9.dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(inner)
                .then(card)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.75f).height(6.dp).background(cs.onSurface.copy(alpha = 0.7f), CircleShape))
            Box(Modifier.fillMaxWidth(0.5f).height(6.dp).background(cs.onSurfaceVariant.copy(alpha = 0.45f), CircleShape))
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .align(Alignment.End)
                    .size(16.dp)
                    .background(accent, if (style == DesignStyle.MINIMAL) RoundedCornerShape(4.dp) else CircleShape)
            )
        }
    }
}

/** Logo colour variants (same as the Android launcher icons). */
enum class MarkVariant(val bg: List<Color>, val g: List<Color>, val spark: List<Color>) {
    AURORA(listOf(Color(0xFF4F7DFF), Color(0xFF8B5CF6), Color(0xFFEC4899)), listOf(Color.White), listOf(Color.White)),
    MIDNIGHT(listOf(Color(0xFF0B1020), Color(0xFF1E2547)), listOf(Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFFF472B6)), listOf(Color(0xFFFDE68A), Color(0xFFF472B6))),
    PAPER(listOf(Color.White, Color(0xFFEEF2F7)), listOf(Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFFDB2777)), listOf(Color(0xFFF59E0B), Color(0xFFEC4899))),
    SUNSET(listOf(Color(0xFFFFB347), Color(0xFFFF5E62), Color(0xFFB5179E)), listOf(Color.White), listOf(Color.White)),
    LAGOON(listOf(Color(0xFF34D399), Color(0xFF06B6D4), Color(0xFF3B82F6)), listOf(Color.White), listOf(Color.White)),
    MONO(listOf(Color(0xFF111111), Color(0xFF2A2A2A)), listOf(Color.White), listOf(Color.White));

    companion object {
        fun byId(id: String) = entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: AURORA
    }
}

private fun brush(colors: List<Color>, from: Offset, to: Offset): Brush =
    if (colors.size == 1) Brush.linearGradient(listOf(colors[0], colors[0]), from, to)
    else Brush.linearGradient(colors, from, to)

private fun sparkle(cx: Float, cy: Float, r: Float) = Path().apply {
    moveTo(cx, cy - r)
    quadraticBezierTo(cx, cy, cx + r, cy)
    quadraticBezierTo(cx, cy, cx, cy + r)
    quadraticBezierTo(cx, cy, cx - r, cy)
    quadraticBezierTo(cx, cy, cx, cy - r)
    close()
}

/** The G AI logo drawn in code (same geometry as the launcher icon, 108-unit grid). */
@Composable
fun GAiMark(variant: String, size: Dp, modifier: Modifier = Modifier) {
    val v = MarkVariant.byId(variant)
    Canvas(modifier.size(size).clip(RoundedCornerShape(size * 0.3f))) {
        val k = this.size.width / 72f // visible area is the middle 72 units
        drawRect(brush(v.bg, Offset.Zero, Offset(this.size.width, this.size.height)))
        scale(k, k, pivot = Offset.Zero) {
            val o = -18f // shift the 108 grid so its centre 72 area is visible
            val g = Path().apply {
                // Arc of radius 19 around (52,56) from -55° counter-clockwise to 0°, then the bar.
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(33f + o, 37f + o, 71f + o, 75f + o),
                    startAngleDegrees = -55f,
                    sweepAngleDegrees = -305f,
                    forceMoveTo = true,
                )
                lineTo(55f + o, 56f + o)
            }
            drawPath(g, brush(v.g, Offset(33f + o, 37f + o), Offset(75f + o, 75f + o)), style = Stroke(8f, cap = StrokeCap.Round))
            val sb = brush(v.spark, Offset(65f + o, 24f + o), Offset(87f + o, 48f + o))
            drawPath(sparkle(74f + o, 33f + o, 8.5f), sb)
            drawPath(sparkle(82f + o, 47f + o, 3.2f), sb)
        }
    }
}
