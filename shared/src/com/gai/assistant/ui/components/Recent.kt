package com.gai.assistant.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.style.TextAlign
import com.gai.assistant.data.MotionLevel
import kotlinx.coroutines.delay
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gai.assistant.data.HistoryEntry
import com.gai.assistant.ui.glass.GlassSurface
import com.gai.assistant.ui.theme.LocalDesign
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Localised "when": time of day for today, otherwise a short date. No strings needed. */
fun historyTime(at: Long, locale: Locale = Locale.getDefault()): String {
    if (at <= 0L) return ""
    val zone = ZoneId.systemDefault()
    val dt = Instant.ofEpochMilli(at).atZone(zone)
    return if (dt.toLocalDate() == LocalDate.now(zone))
        dt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    else
        dt.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
}

/** Lets a parent (e.g. a toolbar button) ask the list to sweep everything out, then clear. */
@Stable
class RecentChatsState {
    var clearing by mutableStateOf(false)
        internal set
    fun clearAll() { clearing = true }
}

@Composable
fun rememberRecentChatsState(): RecentChatsState = remember { RecentChatsState() }

private fun removeExit(motion: MotionLevel, delayMs: Int): ExitTransition = when (motion) {
    MotionLevel.OFF -> ExitTransition.None
    MotionLevel.REDUCED -> fadeOut(tween(120, delayMs)) + shrinkVertically(tween(160, delayMs))
    MotionLevel.FULL -> slideOutHorizontally(tween(260, delayMs, easing = FastOutSlowInEasing)) { it / 2 } +
        fadeOut(tween(220, delayMs)) +
        shrinkVertically(tween(240, delayMs + 120, easing = FastOutSlowInEasing))
}

/**
 * Plays an exit (slide aside, fade, collapse the gap) before [onRemoved] actually removes the
 * item, so entries never just vanish. [delayMs] staggers a "clear all" sweep.
 */
@Composable
fun AnimatedRemovable(
    removing: Boolean,
    onRemoved: () -> Unit,
    delayMs: Int = 0,
    content: @Composable () -> Unit,
) {
    val motion = LocalMotion.current
    val visible = remember { MutableTransitionState(true) }
    val done by rememberUpdatedState(onRemoved)
    LaunchedEffect(removing) {
        if (removing) {
            if (motion == MotionLevel.OFF) done() else visible.targetState = false
        } else if (!visible.targetState) {
            // A slot reused by another entry (or a cancelled removal) must show again.
            visible.targetState = true
        }
    }
    LaunchedEffect(visible.isIdle, visible.currentState) {
        if (removing && motion != MotionLevel.OFF && visible.isIdle && !visible.currentState) done()
    }
    androidx.compose.animation.AnimatedVisibility(
        visibleState = visible,
        enter = EnterTransition.None,
        exit = removeExit(motion, delayMs),
    ) { content() }
}

/** Total length of the clear-all sweep for [count] visible rows. */
fun clearSweepMillis(count: Int, motion: MotionLevel): Long = when (motion) {
    MotionLevel.OFF -> 0L
    MotionLevel.REDUCED -> 180L
    MotionLevel.FULL -> minOf(count, 12) * SWEEP_STEP_MS + 380L
}

private const val SWEEP_STEP_MS = 45

/**
 * Searchable list of recent questions, shared by the Android "Recent chats" screen and the
 * Windows popup. Tapping an entry asks it again; × removes it.
 */
@Composable
fun RecentChats(
    entries: List<HistoryEntry>,
    searchHint: String,
    emptyText: String,
    removeLabel: String,
    onOpen: (String) -> Unit,
    onRemove: (HistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
    state: RecentChatsState = rememberRecentChatsState(),
    onClearAll: () -> Unit = {},
    clearLabel: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    play: Boolean = true,
    dense: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(entries, query) {
        if (query.isBlank()) entries else entries.filter { it.text.contains(query.trim(), ignoreCase = true) }
    }
    val cs = MaterialTheme.colorScheme
    val motion = LocalMotion.current
    val clearAll by rememberUpdatedState(onClearAll)
    // Clear all: rows sweep out one after another, then the history is actually cleared.
    LaunchedEffect(state.clearing) {
        if (state.clearing) {
            delay(clearSweepMillis(shown.size, motion))
            clearAll()
            state.clearing = false
        }
    }
    Column(modifier) {
        if (clearLabel != null && entries.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { state.clearAll() }, enabled = !state.clearing) {
                    Icon(Icons.Rounded.DeleteSweep, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(clearLabel)
                }
            }
        }
        if (entries.size > 5) {
            GlassSurface(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).introReveal(play, 0, rise = 10.dp),
                shape = LocalDesign.current.bar,
            ) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(searchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) } }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
            }
        }
        if (shown.isEmpty()) {
            // Fades/rises in, e.g. right after a clear-all sweep.
            Box(Modifier.fillMaxWidth().padding(vertical = 40.dp).introReveal(true, 0), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.History, null, Modifier.size(36.dp), tint = cs.onSurfaceVariant)
                    Spacer(Modifier.padding(4.dp))
                    Text(emptyText, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
            }
            return@Column
        }
        GlassSurface(Modifier.fillMaxWidth().introReveal(play, 1).animateContentSize()) {
            LazyColumn(contentPadding = contentPadding) {
                itemsIndexed(shown, key = { _, e -> e.text }) { i, e ->
                    var removing by remember(e.text) { mutableStateOf(false) }
                    AnimatedRemovable(
                        removing = removing || state.clearing,
                        delayMs = if (state.clearing) i * SWEEP_STEP_MS else 0,
                        onRemoved = { if (!state.clearing) onRemove(e) },
                    ) {
                    Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !removing && !state.clearing) { onOpen(e.text) }
                            .padding(start = 16.dp, end = 4.dp, top = if (dense) 4.dp else 8.dp, bottom = if (dense) 4.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.History, null, Modifier.size(20.dp), tint = cs.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                e.text,
                                style = if (dense) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val time = historyTime(e.at)
                            if (time.isNotEmpty()) {
                                Text(time, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { removing = true }, enabled = !removing && !state.clearing) {
                            Icon(Icons.Rounded.Close, removeLabel, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                        }
                    }
                    if (i < shown.lastIndex) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = cs.outlineVariant.copy(alpha = 0.5f))
                    }
                    }
                    }
                }
            }
        }
    }
}
