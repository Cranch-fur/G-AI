package com.gai.assistant.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.gai.assistant.actions.ActionCategory
import com.gai.assistant.actions.ActionCategoryEditor
import com.gai.assistant.actions.ActionsOverview
import com.gai.assistant.actions.durationText
import com.gai.assistant.actions.inSettingsOrder
import com.gai.assistant.actions.title
import com.gai.assistant.data.MotionLevel
import com.gai.assistant.data.OpenSound
import com.gai.assistant.ui.components.GAiMark
import com.gai.assistant.ui.glass.GlassBackground
import com.gai.assistant.ui.theme.LocalDesign
import kotlinx.coroutines.delay
import java.awt.GraphicsEnvironment
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Settings → Actions window: categories, then one category's phrases and app. */
@Composable
fun ActionsWindow(store: DesktopStore, dark: Boolean, onClose: () -> Unit) {
    val state = rememberWindowState(position = WindowPosition(Alignment.Center), size = DpSize(580.dp, 760.dp))
    val lang = LocalLang.current
    val tr: (String) -> String = { lang[it] }
    val s = store.settings
    var open by remember { mutableStateOf<ActionCategory?>(null) }

    Window(onCloseRequest = onClose, state = state, title = "G AI · ${lang["actions"]}", icon = null) {
        LaunchedEffect(Unit) { window.toFront() }
        GlassBackground(enabled = s.liquidGlass, dark = dark) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.padding(start = 12.dp, top = 14.dp, end = 16.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (open != null) {
                        IconButton(onClick = { open = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, lang["back"]) }
                    } else {
                        Spacer(Modifier.width(12.dp))
                        GAiMark("aurora", 32.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(open?.title(tr) ?: lang["actions"], style = MaterialTheme.typography.headlineSmall)
                }
                AnimatedContent(
                    targetState = open,
                    transitionSpec = {
                        if (s.motion != MotionLevel.FULL) EnterTransition.None togetherWith ExitTransition.None
                        else {
                            val forward = targetState != null
                            (slideInHorizontally(tween(260)) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(260)))
                                .togetherWith(slideOutHorizontally(tween(260)) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(160)))
                        }
                    },
                    label = "actions",
                ) { category ->
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                        if (category == null) {
                            val matcher = remember(s.actions, store.language) { DesktopActions.matcher(s.actions) }
                            ActionsOverview(
                                config = s.actions,
                                available = inSettingsOrder(DesktopActions.available),
                                tr = tr,
                                matcher = matcher,
                                handlerName = { c -> DesktopActions.handlerName(c, s.actions.handler(c), lang) },
                                onConfig = { c -> store.update { it.copy(actions = c) } },
                                onOpen = { open = it },
                            )
                        } else {
                            ActionCategoryEditor(
                                category, s.actions, tr,
                                DesktopActions.handlers(category, lang),
                            ) { c -> store.update { it.copy(actions = c) } }
                        }
                    }
                }
            }
        }
    }
}

/** "Time's up" card above the tray, with a repeating chime until stopped. */
@Composable
fun RingingWindow(timers: DesktopTimers, dark: Boolean, glass: Boolean) {
    val item = timers.ringing.firstOrNull() ?: return
    val size = DpSize(360.dp, 150.dp)
    val b = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    val state = rememberWindowState(
        position = WindowPosition((b.x + b.width - size.width.value - 6).dp, (b.y + b.height - size.height.value - 6).dp),
        size = size,
    )
    val lang = LocalLang.current
    Window(
        onCloseRequest = { timers.dismissAll() },
        state = state,
        title = "G AI",
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = true,
    ) {
        // Chime every 2 s for up to 2 minutes.
        LaunchedEffect(item.id) {
            window.toFront()
            repeat(60) {
                DesktopSound.play(OpenSound.SPARKLE)
                delay(2000)
            }
            timers.dismissAll()
        }
        RingingCard(item, dark, glass) { timers.dismissAll() }
    }
}

@Composable
internal fun RingingCard(item: DesktopTimers.Item, dark: Boolean, glass: Boolean, onStop: () -> Unit) {
    val lang = LocalLang.current
    val design = LocalDesign.current
    val cs = MaterialTheme.colorScheme
    val pulse by rememberInfiniteTransition(label = "ring").animateFloat(
        0.9f, 1.1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "s",
    )
    Box(Modifier.fillMaxSize().padding(10.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .shadow(18.dp, design.panel)
                .clip(design.panel)
                .then(if (glass) Modifier else Modifier.background(cs.background).border(1.dp, cs.outlineVariant, design.panel))
        ) {
            GlassBackground(enabled = glass, dark = dark) {
                Row(Modifier.fillMaxSize().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (item.alarm) Icons.Rounded.Alarm else Icons.Rounded.Timer, null,
                        Modifier.size(40.dp).scale(pulse), tint = cs.primary,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            lang[if (item.alarm) "action_alarm_ring" else "action_timer_done"],
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (item.alarm) Instant.ofEpochMilli(item.endsAt).atZone(ZoneId.systemDefault()).toLocalTime()
                                .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
                            else durationText(item.seconds, { lang[it] }),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Button(onClick = onStop) { Text(lang["action_stop"]) }
                }
            }
        }
    }
}
