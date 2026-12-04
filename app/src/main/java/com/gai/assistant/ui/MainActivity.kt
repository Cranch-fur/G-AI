package com.gai.assistant.ui

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.MotionLevel
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.gai.assistant.gaiApp
import com.gai.assistant.settingsRepo
import com.gai.assistant.ui.components.rememberHaptic
import com.gai.assistant.ui.glass.GlassBackground
import com.gai.assistant.ui.theme.GAiTheme
import com.gai.assistant.ui.theme.SystemBarsEffect
import com.gai.assistant.util.AiMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.runBlocking

private enum class Screen { Home, Settings, Recent, Actions }

class MainActivity : AppCompatActivity() {

    private lateinit var actions: com.gai.assistant.actions.ActionRunner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        actions = com.gai.assistant.actions.ActionRunner(this)
        com.gai.assistant.actions.AndroidActions.refreshLanguages()
        // Runs again after an in-app language change (the activity is recreated).
        com.gai.assistant.util.QuickActions.publish(this)
        val repo = settingsRepo
        val appScope = gaiApp.appScope
        // Tiny local read; avoids a theme "flash" on first frame.
        val initial = runBlocking { repo.flow.first() }
        val startOnRecent = intent?.getBooleanExtra(EXTRA_OPEN_RECENT, false) == true

        setContent {
            val settings by repo.flow.collectAsStateWithLifecycle(initialValue = initial)
            GAiTheme(settings) { dark ->
                SystemBarsEffect(dark)
                AppFrame(settings, dark) {
                    var screen by rememberSaveable { mutableStateOf(if (startOnRecent) Screen.Recent else Screen.Home) }
                    var introPlayed by rememberSaveable { mutableStateOf(false) }
                    BackHandler(enabled = screen != Screen.Home) {
                        screen = if (screen == Screen.Actions) Screen.Settings else Screen.Home
                    }
                    val haptic = rememberHaptic(settings.haptics)
                    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()

                    // Save the question first, then open the answer: aggressive OEM task killers
                    // could otherwise stop the app before a background write finished.
                    val search: (String) -> Unit = { q ->
                        haptic()
                        lifecycleScope.launch {
                            withContext(NonCancellable) { repo.addHistory(q) }
                            AiMode.open(this@MainActivity, q, settings.openMode, dark, toolbarColor, REQ_TAB)
                        }
                    }
                    val context = androidx.compose.ui.platform.LocalContext.current
                    val matcher = androidx.compose.runtime.remember(settings.actions) {
                        com.gai.assistant.actions.AndroidActions.matcher(context, settings.actions)
                    }
                    // Commands (timer, route, …) run on the device; everything else goes to AI Mode.
                    val ask: (String) -> Unit = { q ->
                        val cmd = matcher.match(q)
                        if (cmd == null) search(q) else {
                            haptic()
                            lifecycleScope.launch { withContext(NonCancellable) { repo.addHistory(q) } }
                            actions.run(cmd, settings.actions) {}
                        }
                    }

                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            if (settings.motion == MotionLevel.OFF) return@AnimatedContent EnterTransition.None togetherWith ExitTransition.None
                            if (settings.motion == MotionLevel.REDUCED) return@AnimatedContent fadeIn(tween(140)) togetherWith fadeOut(tween(100))
                            val forward = targetState.ordinal > initialState.ordinal || targetState == Screen.Actions
                            (slideInHorizontally(tween(320)) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(320)))
                                .togetherWith(slideOutHorizontally(tween(320)) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(200)))
                        },
                        label = "screen",
                    ) { s ->
                        when (s) {
                            Screen.Home -> HomeScreen(
                                settings = settings,
                                onAsk = ask,
                                onOpenSettings = { screen = Screen.Settings },
                                onOpenRecent = { screen = Screen.Recent },
                                onRemoveHistory = { q -> appScope.launch { repo.removeHistory(q) } },
                                onClearHistory = { appScope.launch { repo.clearHistory() } },
                                introPlayed = introPlayed,
                                onIntroPlayed = { introPlayed = true },
                                matcher = matcher,
                                onSearch = search,
                            )
                            Screen.Settings -> SettingsScreen(
                                settings, repo,
                                onBack = { screen = Screen.Home },
                                onOpenActions = { screen = Screen.Actions },
                            )
                            Screen.Actions -> ActionsScreen(settings, repo, onBack = { screen = Screen.Settings })
                            Screen.Recent -> RecentScreen(
                                history = settings.history,
                                onAsk = ask,
                                onRemove = { q -> appScope.launch { repo.removeHistory(q) } },
                                onClear = { appScope.launch { repo.clearHistory() } },
                                onBack = { screen = Screen.Home },
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val REQ_TAB = 7
        const val EXTRA_OPEN_RECENT = "com.gai.assistant.extra.OPEN_RECENT"
    }
}

/**
 * Background (glass or plain) + edge-to-edge handling. With edge-to-edge off, content is
 * inset from the system bars and the bars get a solid colour, like a classic app.
 */
@Composable
fun AppFrame(settings: AppSettings, dark: Boolean, content: @Composable () -> Unit) {
    GlassBackground(enabled = settings.liquidGlass, dark = dark) {
        if (settings.edgeToEdge) {
            content()
        } else {
            val barColor = MaterialTheme.colorScheme.surfaceContainer
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                ) { content() }
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(barColor)
                )
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .windowInsetsBottomHeight(WindowInsets.navigationBars)
                        .background(barColor)
                )
            }
        }
    }
}
