package com.gai.assistant.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gai.assistant.R
import com.gai.assistant.data.HistoryEntry
import com.gai.assistant.ui.components.RecentChats
import com.gai.assistant.ui.components.rememberRecentChatsState

/** Full list of past questions, searchable. Opened from the home screen and the overlay. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentScreen(
    history: List<HistoryEntry>,
    onAsk: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberRecentChatsState()
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.recent_chats)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (history.isNotEmpty()) {
                        IconButton(onClick = { listState.clearAll() }, enabled = !listState.clearing) {
                            Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.clear_history))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { pad ->
        RecentChats(
            entries = history,
            searchHint = stringResource(R.string.search_history),
            emptyText = stringResource(R.string.no_history),
            removeLabel = stringResource(R.string.remove),
            onOpen = onAsk,
            onRemove = { onRemove(it.text) },
            state = listState,
            onClearAll = onClear,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = pad.calculateTopPadding())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        )
    }
}
