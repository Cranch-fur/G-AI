package com.gai.assistant.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gai.assistant.R
import com.gai.assistant.data.AppSettings
import com.gai.assistant.speech.rememberVoiceInput
import com.gai.assistant.ui.components.AskBar
import com.gai.assistant.ui.components.GAiLogo
import com.gai.assistant.ui.components.GlassChip
import com.gai.assistant.ui.components.introReveal
import com.gai.assistant.ui.components.AnimatedRemovable
import com.gai.assistant.ui.components.logoIntro
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import com.gai.assistant.ui.glass.GlassSurface

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    onAsk: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecent: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    introPlayed: Boolean = true,
    onIntroPlayed: () -> Unit = {},
    /** Recognises commands (timer, route, …) while typing; send then runs it. */
    matcher: com.gai.assistant.actions.CommandMatcher? = null,
    /** Always asks AI Mode, even when the text is a command. */
    onSearch: (String) -> Unit = onAsk,
) {
    // Decided once per screen instance so the intro never restarts half-way.
    val play = remember { !introPlayed }
    LaunchedEffect(Unit) { onIntroPlayed() }
    var text by rememberSaveable { mutableStateOf("") }
    val voice = rememberVoiceInput(settings.voiceLanguage) { spoken ->
        if (settings.autoSendVoice) onAsk(spoken)
        if (!settings.autoSendVoice) text = spoken
    }
    val send = {
        if (text.isNotBlank()) {
            onAsk(text)
            text = ""
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {},
                actions = {
                    IconButton(onClick = onOpenRecent, modifier = Modifier.introReveal(play, 4, rise = 0.dp)) {
                        Icon(Icons.Rounded.History, stringResource(R.string.recent_chats))
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.introReveal(play, 4, rise = 0.dp)) {
                        Icon(Icons.Rounded.Settings, stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .introReveal(play, 4, rise = 40.dp, startScale = 0.9f),
            ) {
                val command = remember(text, matcher) { matcher?.match(text) }
                com.gai.assistant.actions.ActionPreview(
                    command = command,
                    tr = com.gai.assistant.actions.rememberTr(),
                    onSearchInstead = { onSearch(text); text = "" },
                )
                AskBar(
                    text = text,
                    onTextChange = { text = it },
                    onSend = send,
                    voice = voice,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(24.dp))
                    GAiLogo(settings.iconVariant, 88.dp, Modifier.logoIntro(play))
                    Spacer(Modifier.height(18.dp))
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.introReveal(play, 1),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp).introReveal(play, 2),
                    )
                    Spacer(Modifier.height(28.dp))
                }
            }
            item {
                val suggestions = listOf(
                    Icons.Rounded.Lightbulb to stringResource(R.string.suggestion_1),
                    Icons.Rounded.AutoAwesome to stringResource(R.string.suggestion_2),
                    Icons.Rounded.Newspaper to stringResource(R.string.suggestion_3),
                )
                FlowRow(
                    Modifier.fillMaxWidth().introReveal(play, 3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    suggestions.forEach { (icon, s) -> GlassChip(s, icon) { onAsk(s) } }
                }
            }
            if (settings.history.isNotEmpty()) {
                item(key = "recent-header") {
                    Row(
                        Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 28.dp, bottom = 4.dp)
                            .introReveal(play, 4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.recent),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onOpenRecent) { Text(stringResource(R.string.see_all)) }
                    }
                }
                item(key = "recent-list") {
                    GlassSurface(Modifier.animateItem().fillMaxWidth().introReveal(play, 5).animateContentSize()) {
                        Column {
                            val recent = settings.history.take(5).map { it.text }
                            recent.forEachIndexed { i, q -> key(q) {
                                var removing by remember { mutableStateOf(false) }
                                AnimatedRemovable(removing, onRemoved = { onRemoveHistory(q) }) {
                                Column {
                                ListItem(
                                    headlineContent = { Text(q, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                    leadingContent = { Icon(Icons.Rounded.History, null) },
                                    trailingContent = {
                                        IconButton(onClick = { removing = true }, enabled = !removing) {
                                            Icon(Icons.Rounded.Close, stringResource(R.string.remove))
                                        }
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable { onAsk(q) },
                                )
                                if (i < recent.lastIndex) {
                                    HorizontalDivider(
                                        Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                }
                                } }
                            }
                        }
                    }
                }
            }
            item { Box(Modifier.height(8.dp)) }
        }
    }
}
