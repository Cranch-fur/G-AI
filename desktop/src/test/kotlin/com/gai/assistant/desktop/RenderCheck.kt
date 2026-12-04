package com.gai.assistant.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Density
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.HistoryEntry
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.ThemeMode
import com.gai.assistant.ui.glass.GlassBackground
import com.gai.assistant.ui.theme.GAiThemeCore
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/**
 * Visual check without a display: renders the tray popup offscreen in each theme/style and
 * at several points of its intro animation. Run: gradlew :desktop:renderCheck -Pout=<dir>
 */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "build/render-check").apply { mkdirs() }
    val cases = listOf(
        "dark-glass" to AppSettings(themeMode = ThemeMode.DARK, designStyle = DesignStyle.GLASS),
        "dark-material" to AppSettings(themeMode = ThemeMode.DARK, designStyle = DesignStyle.MATERIAL),
        "oled-minimal" to AppSettings(themeMode = ThemeMode.OLED, designStyle = DesignStyle.MINIMAL),
        "light-glass" to AppSettings(themeMode = ThemeMode.LIGHT, designStyle = DesignStyle.GLASS),
        "dark-glass-recent" to AppSettings(themeMode = ThemeMode.DARK, designStyle = DesignStyle.GLASS),
    )
    val now = System.currentTimeMillis()
    val hist = listOf(
        "Plan a weekend trip to Lisbon", "Explain black holes simply", "Best budget mechanical keyboard 2026",
        "How do I fix gnome-keyring prompts on Hyprland?", "Translate \u201cthank you\u201d into Japanese",
        "Why is the sky blue", "Compose Desktop tray icon example",
    ).mapIndexed { i, t -> HistoryEntry(t, now - i * 7_200_000L) }
    for ((name, s) in cases) {
        val recent = name.endsWith("recent")
        val scene = ImageComposeScene(920, if (recent) 1120 else 496, Density(2f)) {
            CompositionLocalProvider(LocalLang provides Lang("en")) {
                GAiThemeCore(s, platformScheme = { null }) { dark ->
                    Box(Modifier.fillMaxSize()) {
                        GlassBackground(enabled = s.liquidGlass, dark = dark) {
                            PopupContent(
                                text = "", onText = {}, voiceActive = false, history = hist, showRecent = recent,
                                onToggleRecent = {}, onRemove = {}, onClearAll = {},
                                focus = remember { FocusRequester() }, onSend = {}, onAsk = {},
                                onMic = {}, onSettings = {}, onClose = {},
                            )
                        }
                    }
                }
            }
        }
        // Step the frame clock in 16 ms increments; save a few points of the intro.
        val keep = if (name == "dark-glass") setOf(0L, 96L, 192L, 304L, 1504L) else setOf(1504L)
        var ms = 0L
        while (ms <= 1504L) {
            val img = scene.render(ms * 1_000_000L)
            if (ms in keep) File(out, "$name-${ms}ms.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            ms += 16
        }
        scene.close()
    }
    // Each pop-up style, as a strip of frames (0..400 ms) of the popup opening.
    for (style in com.gai.assistant.data.PopupAnimation.entries) {
        val st = AppSettings(themeMode = ThemeMode.DARK, designStyle = DesignStyle.GLASS, popupAnimation = style)
        val scene = ImageComposeScene(460, 268, Density(1f)) {
            CompositionLocalProvider(LocalLang provides Lang("en")) {
                GAiThemeCore(st, platformScheme = { null }) { dark ->
                    // Same as the app: start hidden, show from a LaunchedEffect.
                    val shown = remember { androidx.compose.animation.core.MutableTransitionState(false) }
                    androidx.compose.runtime.LaunchedEffect(Unit) { shown.targetState = true }
                    androidx.compose.animation.AnimatedVisibility(
                        visibleState = shown,
                        enter = com.gai.assistant.ui.components.popupEnter(style, st.motion, androidx.compose.ui.graphics.TransformOrigin(1f, 1f)),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            GlassBackground(enabled = true, dark = dark) {
                                PopupContent(
                                    text = "", onText = {}, voiceActive = false, history = emptyList(), showRecent = false,
                                    onToggleRecent = {}, onRemove = {}, onClearAll = {},
                                    focus = remember { FocusRequester() }, onSend = {}, onAsk = {},
                                    onMic = {}, onSettings = {}, onClose = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        var ms = 0L
        while (ms <= 400L) {
            val img = scene.render(ms * 1_000_000L)
            if (ms in setOf(48L, 112L, 192L, 400L)) {
                File(out, "popup-${style.name.lowercase()}-${ms}ms.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
            ms += 16
        }
        scene.close()
    }

    // The open sounds as WAV files, to listen to without running the app.
    for (sound in com.gai.assistant.data.OpenSound.entries) {
        val pcm = com.gai.assistant.sound.Tones.pcm(sound) ?: continue
        val bytes = java.nio.ByteBuffer.allocate(44 + pcm.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val rate = com.gai.assistant.sound.Tones.RATE
        bytes.put("RIFF".toByteArray()).putInt(36 + pcm.size * 2).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
            .put("data".toByteArray()).putInt(pcm.size * 2)
        pcm.forEach { bytes.putShort(it) }
        File(out, "sound-${sound.name.lowercase()}.wav").writeBytes(bytes.array())
    }
    println("rendered to ${out.absolutePath}")
}
