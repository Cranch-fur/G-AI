package com.gai.assistant.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.gai.assistant.data.DesignStyle

/** Shapes and flags that differ between design styles. */
@Immutable
data class DesignTokens(
    val style: DesignStyle,
    val dark: Boolean,
    val oled: Boolean,
    /** Brand accents before Minimal turns them monochrome (for previews). */
    val brand: List<Color>,
    val card: Shape,
    val bar: Shape,
    val chip: Shape,
    val panel: Shape,
)

fun designTokens(style: DesignStyle, dark: Boolean, oled: Boolean, brand: List<Color>) = when (style) {
    DesignStyle.MATERIAL -> DesignTokens(
        style, dark, oled, brand,
        card = RoundedCornerShape(24.dp),
        bar = RoundedCornerShape(28.dp),
        chip = RoundedCornerShape(12.dp),
        panel = RoundedCornerShape(28.dp),
    )
    DesignStyle.GLASS -> DesignTokens(
        style, dark, oled, brand,
        card = RoundedCornerShape(24.dp),
        bar = RoundedCornerShape(30.dp),
        chip = RoundedCornerShape(50),
        panel = RoundedCornerShape(32.dp),
    )
    DesignStyle.MINIMAL -> DesignTokens(
        style, dark, oled, brand,
        card = RoundedCornerShape(12.dp),
        bar = RoundedCornerShape(14.dp),
        chip = RoundedCornerShape(8.dp),
        panel = RoundedCornerShape(16.dp),
    )
}

val LocalDesign = staticCompositionLocalOf {
    designTokens(DesignStyle.GLASS, dark = false, oled = false, brand = listOf(Color.Blue, Color.Magenta, Color.Red))
}
