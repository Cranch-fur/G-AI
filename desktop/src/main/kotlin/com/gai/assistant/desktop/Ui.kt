package com.gai.assistant.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.TransformOrigin
import com.gai.assistant.ui.components.introReveal
import com.gai.assistant.ui.components.logoIntro
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import androidx.compose.ui.window.rememberWindowState
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.HistoryEntry
import com.gai.assistant.data.OpenSound
import com.gai.assistant.data.MotionLevel
import com.gai.assistant.data.PopupAnimation
import com.gai.assistant.ui.components.popupEnter
import com.gai.assistant.ui.components.popupExit
import com.gai.assistant.ui.components.RecentChats
import androidx.compose.foundation.layout.widthIn
import com.gai.assistant.data.ThemeMode
import com.gai.assistant.ui.components.GAiMark
import com.gai.assistant.ui.components.StylePreview
import com.gai.assistant.ui.glass.GlassBackground
import com.gai.assistant.ui.glass.GlassSurface
import com.gai.assistant.ui.theme.AutoTheme
import com.gai.assistant.ui.theme.LocalDesign
import kotlinx.coroutines.delay
import java.awt.GraphicsEnvironment
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage

private val POPUP_SIZE = DpSize(460.dp, 268.dp)
/** Taller popup while the recent-chats list is open. */
private val POPUP_SIZE_RECENT = DpSize(460.dp, 580.dp)

private fun popupPosition(size: DpSize = POPUP_SIZE): WindowPosition {
    val b = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds // excludes the taskbar
    return WindowPosition(
        (b.x + b.width - size.width.value - 6).dp,
        (b.y + b.height - size.height.value - 6).dp,
    )
}

@Composable
private fun appIcon(): BitmapPainter? = remember {
    (Assets.image("gai_256.png") as? BufferedImage)?.let { BitmapPainter(it.toComposeImageBitmap()) }
}

/* ================================================================== popup */

@Composable
fun AskPopup(store: DesktopStore, controller: Controller, dark: Boolean, timers: DesktopTimers) {
    val settings = store.settings
    val matcher = remember(settings.actions, store.language) { DesktopActions.matcher(settings.actions) }
    val state = rememberDialogState(position = popupPosition(), size = POPUP_SIZE)
    var text by remember { mutableStateOf("") }
    val voiceActive = remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    // Drives the open/close animation. The window stays visible until the exit animation ends.
    val panel = remember { MutableTransitionState(false) }
    LaunchedEffect(controller.popupVisible) { panel.targetState = controller.popupVisible }
    var showRecent by remember { mutableStateOf(false) }

    /** [search] = always AI Mode, even when the text is a command. */
    fun send(q: String = text, search: Boolean = false) {
        val query = q.trim()
        if (query.isEmpty()) return
        store.addHistory(query)
        // Commands (timer, route, …) run here; everything else (or a command that can't run) goes to AI Mode.
        val cmd = if (search) null else matcher.match(query)
        if (cmd == null || !DesktopActions.run(cmd, settings.actions, timers)) Win.browse(Win.aiModeUri(query))
        text = ""
        voiceActive.value = false
        controller.hide()
    }
    val command = remember(text, matcher) { matcher.match(text) }
    // Extra height for the command card and the running-timers row.
    val extra = (if (command != null) 62 else 0) + (if (timers.running.isNotEmpty()) 46 else 0)

    fun startVoice() {
        voiceActive.value = true
        runCatching { focus.requestFocus() }
        Win.startVoiceTyping()
    }

    DialogWindow(
        onCloseRequest = { controller.hide() },
        state = state,
        visible = controller.popupVisible || panel.currentState || panel.targetState,
        title = "G AI",
        icon = appIcon(),
        undecorated = true,
        transparent = true,
        resizable = false,
        onPreviewKeyEvent = {
            if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                voiceActive.value = false
                controller.hide()
                true
            } else false
        },
    ) {
        // Show: dock above the tray, stay on top, focus the field.
        LaunchedEffect(controller.popupVisible) {
            if (controller.popupVisible) {
                DesktopSound.play(settings.openSound)
                showRecent = false
                val size = POPUP_SIZE.grow(extra)
                state.size = size
                state.position = popupPosition(size)
                window.isAlwaysOnTop = true
                window.toFront()
                window.requestFocus()
                delay(140)
                runCatching { focus.requestFocus() }
            } else {
                voiceActive.value = false
            }
        }
        // Recent chats: grow the popup upwards from its bottom-right corner.
        LaunchedEffect(showRecent, extra) {
            val size = if (showRecent) POPUP_SIZE_RECENT else POPUP_SIZE.grow(extra)
            state.position = popupPosition(size)
            state.size = size
        }
        // Voice requested from the tray menu.
        LaunchedEffect(controller.voiceTicket) {
            if (controller.voiceTicket > 0 && controller.popupVisible) {
                delay(250)
                startVoice()
            }
        }
        // Click outside → hide (but not while Windows voice typing is up).
        DisposableEffect(window) {
            val l = object : WindowAdapter() {
                override fun windowDeactivated(e: WindowEvent?) {
                    if (!voiceActive.value && controller.popupVisible) controller.hide(auto = true)
                }
            }
            window.addWindowListener(l)
            onDispose { window.removeWindowListener(l) }
        }
        // "Send after speaking": send once dictated text stops changing.
        val autoSend by rememberUpdatedState(settings.autoSendVoice)
        LaunchedEffect(text, voiceActive.value) {
            if (voiceActive.value && autoSend && text.isNotBlank()) {
                delay(2200)
                send()
            }
        }

        val design = LocalDesign.current
        val cs = MaterialTheme.colorScheme
        // Pops up from the tray corner: rises, grows and fades in; contents follow in sequence.
        AnimatedVisibility(
            visibleState = panel,
            // Style from Settings; grows from the tray corner (bottom-right).
            enter = popupEnter(settings.popupAnimation, settings.motion, TransformOrigin(1f, 1f)),
            exit = popupExit(settings.popupAnimation, settings.motion, TransformOrigin(1f, 1f)),
        ) {
        Box(Modifier.fillMaxSize().padding(10.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .shadow(18.dp, design.panel)
                    .clip(design.panel)
                    .then(
                        if (settings.liquidGlass) Modifier
                        else Modifier.background(cs.background).border(1.dp, cs.outlineVariant, design.panel)
                    )
            ) {
                GlassBackground(enabled = settings.liquidGlass, dark = dark) {
                    PopupContent(
                        text = text,
                        onText = { text = it },
                        voiceActive = voiceActive.value,
                        history = settings.history,
                        showRecent = showRecent,
                        onToggleRecent = { showRecent = !showRecent },
                        onRemove = { store.removeHistory(it) },
                        onClearAll = { store.clearHistory() },
                        focus = focus,
                        onSend = { send() },
                        onAsk = { send(it) },
                        command = command,
                        onSearchInstead = { send(search = true) },
                        timers = timers.running,
                        onCancelTimer = { timers.cancel(it) },
                        onMic = { if (voiceActive.value) voiceActive.value = false else startVoice() },
                        // Typing on the keyboard instead of speaking: leave voice mode (no auto-send).
                        onTyped = { voiceActive.value = false },
                        onSettings = {
                            controller.settingsOpen = true
                            controller.hide()
                        },
                        onClose = { controller.hide() },
                    )
                }
            }
        }
        }
    }
}

@Composable
internal fun PopupContent(
    text: String,
    onText: (String) -> Unit,
    voiceActive: Boolean,
    history: List<HistoryEntry>,
    showRecent: Boolean,
    onToggleRecent: () -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    focus: FocusRequester,
    onSend: () -> Unit,
    onAsk: (String) -> Unit,
    onMic: () -> Unit,
    onSettings: () -> Unit,
    onTyped: () -> Unit = {},
    onClose: () -> Unit,
    command: com.gai.assistant.actions.Command? = null,
    onSearchInstead: () -> Unit = {},
    timers: List<DesktopTimers.Item> = emptyList(),
    onCancelTimer: (DesktopTimers.Item) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val design = LocalDesign.current
    val lang = LocalLang.current
    Column(Modifier.fillMaxSize().padding(14.dp)) {
        Row(Modifier.introReveal(true, 1, rise = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            GAiMark("aurora", 26.dp, Modifier.logoIntro(true))
            Spacer(Modifier.width(10.dp))
            Text("G AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(
                onClick = onToggleRecent,
                colors = if (showRecent) IconButtonDefaults.filledTonalIconButtonColors() else IconButtonDefaults.iconButtonColors(),
            ) { Icon(Icons.Rounded.History, str("recent_chats")) }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, str("settings")) }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, str("back")) }
        }
        Spacer(Modifier.height(8.dp))
        if (timers.isNotEmpty() && !showRecent) {
            RunningTimers(timers, onCancelTimer)
            Spacer(Modifier.height(8.dp))
        }
        com.gai.assistant.actions.ActionPreview(command, { lang[it] }, onSearchInstead)

        GlassSurface(Modifier.fillMaxWidth().introReveal(true, 2, rise = 10.dp), shape = design.bar) {
            Column {
                AnimatedVisibility(voiceActive) {
                    val pulse by rememberInfiniteTransition(label = "mic").animateFloat(
                        0.35f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a",
                    )
                    Row(
                        Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Mic, null, Modifier.size(18.dp).alpha(pulse), tint = cs.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(str("voice_typing_hint"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = text,
                        onValueChange = onText,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focus)
                            .onPreviewKeyEvent {
                                if (voiceActive && it.type == KeyEventType.KeyDown && isPhysicalTyping(it)) onTyped()
                                if (it.key == Key.Enter && it.type == KeyEventType.KeyDown && !it.isShiftPressed) {
                                    onSend()
                                    true
                                } else false
                            },
                        placeholder = { Text(str("ask_hint")) },
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodyLarge,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                    IconButton(
                        onClick = onMic,
                        colors = if (voiceActive) IconButtonDefaults.filledIconButtonColors() else IconButtonDefaults.iconButtonColors(),
                    ) { Icon(Icons.Rounded.Mic, str("voice_input")) }
                    Spacer(Modifier.width(4.dp))
                    FilledIconButton(onClick = onSend, enabled = text.isNotBlank()) {
                        Icon(Icons.Rounded.ArrowUpward, str("send"))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        val chips: List<Pair<ImageVector, String>> =
            if (history.isNotEmpty()) history.take(4).map { Icons.Rounded.History to it.text }
            else listOf(
                Icons.Rounded.Lightbulb to str("suggestion_1"),
                Icons.Rounded.AutoAwesome to str("suggestion_2"),
                Icons.Rounded.Newspaper to str("suggestion_3"),
            )
        if (showRecent) {
            RecentChats(
                entries = history,
                searchHint = str("search_history"),
                emptyText = str("no_history"),
                removeLabel = str("remove"),
                onOpen = onAsk,
                onRemove = { onRemove(it.text) },
                onClearAll = onClearAll,
                clearLabel = str("clear_history"),
                modifier = Modifier.weight(1f),
                dense = true,
            )
            Spacer(Modifier.height(6.dp))
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()).introReveal(true, 3, rise = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { (icon, label) -> Chip(icon, label) { onAsk(label) } }
            }
            Spacer(Modifier.weight(1f))
        }
        Text(
            LocalLang.current.format("hotkey_hint", Win.HOTKEY_LABEL),
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

private fun DpSize.grow(extraDp: Int) = DpSize(width, height + extraDp.dp)

/** Remaining time of running timers/alarms, each with a cancel button. */
@Composable
private fun RunningTimers(timers: List<DesktopTimers.Item>, onCancel: (DesktopTimers.Item) -> Unit) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(500) } }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        timers.forEach { t ->
            GlassSurface(shape = LocalDesign.current.chip) {
                Row(Modifier.padding(start = 12.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (t.alarm) Icons.Rounded.Alarm else Icons.Rounded.Timer, null,
                        Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (t.alarm) java.time.Instant.ofEpochMilli(t.endsAt).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
                            .format(java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT))
                        else remaining(t.endsAt - now),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    IconButton(onClick = { onCancel(t) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, str("action_cancel"), Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

internal fun remaining(ms: Long): String {
    val total = ((ms + 999) / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = total % 3600 / 60
    val sec = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

@Composable
private fun Chip(icon: ImageVector, label: String, onClick: () -> Unit) {
    GlassSurface(shape = LocalDesign.current.chip) {
        Row(
            Modifier.clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 200.dp),
            )
        }
    }
}

/* ================================================================== settings */

@Composable
fun SettingsWindow(
    store: DesktopStore,
    dark: Boolean,
    onClose: () -> Unit,
    onPreviewPopup: () -> Unit = {},
    onOpenActions: () -> Unit = {},
) {
    val state = rememberWindowState(position = WindowPosition(Alignment.Center), size = DpSize(560.dp, 780.dp))
    val s = store.settings
    val lang = LocalLang.current
    var autostart by remember { mutableStateOf(Win.isAutostart()) }

    Window(onCloseRequest = onClose, state = state, title = "G AI · ${str("settings")}", icon = appIcon()) {
        LaunchedEffect(Unit) { window.toFront() }
        GlassBackground(enabled = s.liquidGlass, dark = dark) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
                    .introReveal(true, 0, rise = 24.dp, startScale = 0.98f)
            ) {
                Row(Modifier.padding(start = 24.dp, top = 22.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    GAiMark("aurora", 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(str("settings"), style = MaterialTheme.typography.headlineSmall)
                }

                Group(str("section_appearance")) {
                    StylePicker(s.designStyle) { style -> store.update { it.copy(designStyle = style) } }
                    Divider()
                    Row(Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, null)
                        Spacer(Modifier.width(16.dp))
                        Text(str("theme"), style = MaterialTheme.typography.bodyLarge)
                    }
                    val autoHint = lang.format("theme_auto_desc", AutoTheme.label(AutoTheme.DARK_FROM), AutoTheme.label(AutoTheme.DARK_UNTIL))
                    listOf(
                        ThemeMode.SYSTEM to str("theme_system"),
                        ThemeMode.LIGHT to str("theme_light"),
                        ThemeMode.DARK to str("theme_dark"),
                        ThemeMode.OLED to str("theme_oled"),
                        ThemeMode.AUTO to "${str("theme_auto")} · $autoHint",
                    ).forEach { (mode, label) ->
                        Radio(label, s.themeMode == mode) { store.update { it.copy(themeMode = mode) } }
                    }
                    if (s.themeMode == ThemeMode.SYSTEM || s.themeMode == ThemeMode.AUTO) {
                        Divider()
                        SwitchItem(Icons.Rounded.Contrast, str("pure_black"), str("pure_black_desc"), s.pureBlack) { v ->
                            store.update { it.copy(pureBlack = v) }
                        }
                    }
                    Divider()
                    SwitchItem(Icons.Rounded.Palette, str("windows_accent"), str("windows_accent_desc"), s.dynamicColor) { v ->
                        store.update { it.copy(dynamicColor = v) }
                    }
                }

                Group(str("section_language")) {
                    var open by remember { mutableStateOf(false) }
                    val current = Strings.languages.firstOrNull { it.first == store.language }?.second ?: str("theme_system")
                    Box {
                        ClickItem(Icons.Rounded.Language, str("section_language"), current) { open = true }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            DropdownMenuItem(text = { Text(str("theme_system")) }, onClick = { store.changeLanguage(null); open = false })
                            Strings.languages.forEach { (tag, name) ->
                                DropdownMenuItem(text = { Text(name) }, onClick = { store.changeLanguage(tag); open = false })
                            }
                        }
                    }
                }

                Group(str("animations")) {
                    listOf(
                        MotionLevel.FULL to str("motion_full"),
                        MotionLevel.REDUCED to str("motion_reduced"),
                        MotionLevel.OFF to str("motion_off"),
                    ).forEach { (m, label) ->
                        Radio(label, s.motion == m) { store.update { it.copy(motion = m) } }
                    }
                    if (s.motion != MotionLevel.OFF) {
                        Divider()
                        Text(
                            str("popup_animation"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 52.dp, top = 10.dp, bottom = 2.dp),
                        )
                        listOf(
                            PopupAnimation.RISE to str("popup_rise"),
                            PopupAnimation.POP to str("popup_pop"),
                            PopupAnimation.UNFOLD to str("popup_unfold"),
                            PopupAnimation.SLIDE to str("popup_slide"),
                            PopupAnimation.FADE to str("popup_fade"),
                        ).forEach { (p, label) ->
                            Radio(label, s.popupAnimation == p) {
                                store.update { it.copy(popupAnimation = p) }
                                onPreviewPopup() // show it
                            }
                        }
                    }
                }

                Group(str("open_sound")) {
                    listOf(
                        OpenSound.OFF to str("sound_off"),
                        OpenSound.CHIME to str("sound_chime"),
                        OpenSound.BUBBLE to str("sound_bubble"),
                        OpenSound.SPARKLE to str("sound_sparkle"),
                        OpenSound.SOFT to str("sound_soft"),
                    ).forEach { (sound, label) ->
                        Radio(label, s.openSound == sound) {
                            store.update { it.copy(openSound = sound) }
                            DesktopSound.play(sound) // preview
                        }
                    }
                }

                Group(str("section_voice")) {
                    Text(
                        LocalLang.current.format("hotkey_start", Win.HOTKEY_LABEL),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 52.dp, top = 10.dp, bottom = 2.dp),
                    )
                    listOf(
                        com.gai.assistant.data.AssistStart.KEYBOARD to str("hotkey_start_type"),
                        com.gai.assistant.data.AssistStart.VOICE to str("hotkey_start_voice"),
                    ).forEach { (mode, label) ->
                        Radio(label, s.assistStart == mode) { store.update { it.copy(assistStart = mode) } }
                    }
                    Divider()
                    SwitchItem(Icons.Rounded.RecordVoiceOver, str("auto_send"), str("auto_send_desc"), s.autoSendVoice) { v ->
                        store.update { it.copy(autoSendVoice = v) }
                    }
                    Divider()
                    InfoItem(Icons.Rounded.Keyboard, str("voice_typing_info"))
                }

                Group(str("actions")) {
                    ClickItem(
                        Icons.Rounded.Bolt,
                        str("actions"),
                        if (s.actions.enabled) str("actions_desc") else str("action_off"),
                    ) { onOpenActions() }
                }

                Group(str("section_general")) {
                    SwitchItem(Icons.Rounded.PowerSettingsNew, str("start_with_windows"), null, autostart, enabled = Win.isWindows) { v ->
                        if (Win.setAutostart(v)) autostart = Win.isAutostart()
                    }
                    Divider()
                    SwitchItem(Icons.Rounded.History, str("save_history"), null, s.saveHistory) { v ->
                        store.update { it.copy(saveHistory = v, history = if (v) it.history else emptyList()) }
                    }
                    Divider()
                    ClickItem(Icons.Rounded.DeleteSweep, str("clear_history"), null) {
                        store.clearHistory()
                    }
                }

                Group(str("section_about")) {
                    InfoItem(Icons.Rounded.Info, lang.format("version", "1.1") + "\n" + str("disclaimer"))
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp),
    )
    GlassSurface(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(content = content)
    }
}

@Composable
private fun Divider() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
private fun SwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val supporting: (@Composable () -> Unit)? = subtitle?.let { t -> { Text(t) } }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting,
        leadingContent = { Icon(icon, null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    )
}

@Composable
private fun ClickItem(icon: ImageVector, title: String, value: String?, onClick: () -> Unit) {
    val supporting: (@Composable () -> Unit)? = value?.let { t -> { Text(t) } }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting,
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun InfoItem(icon: ImageVector, text: String) {
    Row(Modifier.padding(16.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Radio(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(start = 52.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun StylePicker(selected: DesignStyle, onPick: (DesignStyle) -> Unit) {
    val options = listOf(
        Triple(DesignStyle.MATERIAL, "style_material", "style_material_desc"),
        Triple(DesignStyle.GLASS, "liquid_glass", "liquid_glass_desc"),
        Triple(DesignStyle.MINIMAL, "style_minimal", "style_minimal_desc"),
    )
    val cs = MaterialTheme.colorScheme
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Style, null)
            Spacer(Modifier.width(16.dp))
            Text(str("design_style"), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { (style, label, _) ->
                val sel = style == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(selected = sel, role = Role.RadioButton) { onPick(style) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StylePreview(
                        style,
                        Modifier
                            .fillMaxWidth()
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) cs.primary else cs.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(4.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        str(label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) cs.primary else cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            str(options.first { it.first == selected }.third),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
    }
}

/**
 * A real key press in the field. Windows voice typing inserts text as injected characters
 * (VK_PACKET, seen by AWT as an undefined key) or through the input method, so dictation
 * doesn't count as typing; modifier keys and Win-key shortcuts don't either.
 */
private fun isPhysicalTyping(e: androidx.compose.ui.input.key.KeyEvent): Boolean {
    val awt = e.nativeKeyEvent as? java.awt.event.KeyEvent ?: return false
    if (e.isMetaPressed || e.isCtrlPressed || e.isAltPressed) return false
    return when (awt.keyCode) {
        java.awt.event.KeyEvent.VK_UNDEFINED, java.awt.event.KeyEvent.VK_SHIFT,
        java.awt.event.KeyEvent.VK_CONTROL, java.awt.event.KeyEvent.VK_ALT,
        java.awt.event.KeyEvent.VK_WINDOWS, java.awt.event.KeyEvent.VK_META,
        java.awt.event.KeyEvent.VK_ENTER, java.awt.event.KeyEvent.VK_ESCAPE,
        java.awt.event.KeyEvent.VK_CAPS_LOCK -> false
        else -> true
    }
}
