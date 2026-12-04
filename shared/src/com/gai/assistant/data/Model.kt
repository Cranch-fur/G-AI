package com.gai.assistant.data

/** SYSTEM follows the device (default on first launch); AUTO switches by time of day. */
enum class ThemeMode { SYSTEM, LIGHT, DARK, OLED, AUTO }

/** Overall design language. */
enum class DesignStyle { MATERIAL, GLASS, MINIMAL }

/** Where AI Mode answers open. */
enum class OpenMode { TAB, SHEET, BROWSER }

/** What happens when G AI is opened by the assistant button. */
enum class AssistStart { KEYBOARD, VOICE }

/** Sound played when the assistant panel opens. Synthesised in [com.gai.assistant.sound.Tones]. */
enum class OpenSound { OFF, CHIME, BUBBLE, SPARKLE, SOFT }

/** How the assistant panel appears. See [com.gai.assistant.ui.components.popupEnter]. */
enum class PopupAnimation { RISE, POP, UNFOLD, SLIDE, FADE }

/** FULL = everything; REDUCED = short fades only, no moving background (low-end devices); OFF = instant. */
enum class MotionLevel { FULL, REDUCED, OFF }

/** One asked question. [at] = epoch millis (0 for entries saved by older versions). */
data class HistoryEntry(val text: String, val at: Long = 0L)

const val MAX_HISTORY = 100

/** Newest first, de-duplicated (case-insensitive), capped at [MAX_HISTORY]. */
fun List<HistoryEntry>.withAsked(text: String, now: Long = System.currentTimeMillis()): List<HistoryEntry> =
    (listOf(HistoryEntry(text, now)) + filterNot { it.text.equals(text, ignoreCase = true) }).take(MAX_HISTORY)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Android: Material You wallpaper colors. Windows: system accent color. */
    val dynamicColor: Boolean = true,
    val edgeToEdge: Boolean = true,
    val designStyle: DesignStyle = DesignStyle.GLASS,
    /** Use pure black for dark mode when theme is SYSTEM or AUTO. */
    val pureBlack: Boolean = false,
    val iconVariant: String = "aurora",
    val openMode: OpenMode = OpenMode.TAB,
    val assistStart: AssistStart = AssistStart.KEYBOARD,
    val autoSendVoice: Boolean = true,
    val saveHistory: Boolean = true,
    val haptics: Boolean = true,
    val openSound: OpenSound = OpenSound.CHIME,
    val popupAnimation: PopupAnimation = PopupAnimation.RISE,
    val motion: MotionLevel = MotionLevel.FULL,
    /** Speech recognition language tag; "" = automatic (the phone's languages, not the app's). */
    val voiceLanguage: String = "",
    val history: List<HistoryEntry> = emptyList(),
    /** On-device commands (timer, route, …) and their phrases. */
    val actions: com.gai.assistant.actions.ActionsConfig = com.gai.assistant.actions.ActionsConfig(),
) {
    val liquidGlass: Boolean get() = designStyle == DesignStyle.GLASS
}
