package com.gai.assistant.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gai.assistant.R
import com.gai.assistant.actions.ActionCategory
import com.gai.assistant.actions.ActionCategoryEditor
import com.gai.assistant.actions.ActionsConfig
import com.gai.assistant.actions.ActionsOverview
import com.gai.assistant.actions.AndroidActions
import com.gai.assistant.actions.rememberTr
import com.gai.assistant.actions.title
import com.gai.assistant.actions.inSettingsOrder
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.MotionLevel
import com.gai.assistant.data.SettingsRepository
import com.gai.assistant.ui.glass.LocalGlass
import kotlinx.coroutines.launch

/** Settings → Actions: categories, then one category's phrases and app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsScreen(settings: AppSettings, repo: SettingsRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tr = rememberTr()
    var open by rememberSaveable { mutableStateOf<ActionCategory?>(null) }
    BackHandler(enabled = open != null) { open = null }
    val config = settings.actions
    val save: (ActionsConfig) -> Unit = { c -> scope.launch { repo.setActions(c) } }
    val glassOn = LocalGlass.current != null
    val bg = MaterialTheme.colorScheme.background

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(open?.title(tr) ?: stringResource(R.string.actions)) },
                navigationIcon = {
                    IconButton(onClick = { if (open != null) open = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (glassOn) Color.Transparent else bg,
                ),
            )
        },
    ) { pad ->
        AnimatedContent(
            targetState = open,
            transitionSpec = {
                when (settings.motion) {
                    MotionLevel.OFF -> EnterTransition.None togetherWith ExitTransition.None
                    MotionLevel.REDUCED -> fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                    MotionLevel.FULL -> {
                        val forward = targetState != null
                        (slideInHorizontally(tween(280)) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(280)))
                            .togetherWith(slideOutHorizontally(tween(280)) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(180)))
                    }
                }
            },
            label = "actions",
            modifier = Modifier.padding(top = pad.calculateTopPadding()),
        ) { category ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                if (category == null) {
                    val matcher = remember(config) { AndroidActions.matcher(context, config) }
                    ActionsOverview(
                        config = config,
                        available = inSettingsOrder(AndroidActions.available),
                        tr = tr,
                        matcher = matcher,
                        handlerName = { c -> AndroidActions.handlerName(context, c, config.handler(c)) },
                        onConfig = save,
                        onOpen = { open = it },
                    )
                } else {
                    val handlers = remember(category) { AndroidActions.handlers(context, category) }
                    ActionCategoryEditor(category, config, tr, handlers, save)
                }
                Spacer(Modifier.height(24.dp))
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

