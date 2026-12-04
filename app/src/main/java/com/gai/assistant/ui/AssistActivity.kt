package com.gai.assistant.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gai.assistant.R
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.AssistStart
import com.gai.assistant.gaiApp
import com.gai.assistant.settingsRepo
import com.gai.assistant.speech.rememberVoiceInput
import com.gai.assistant.ui.components.AskBar
import com.gai.assistant.ui.components.GAiLogo
import com.gai.assistant.ui.components.GlassChip
import com.gai.assistant.ui.components.introReveal
import com.gai.assistant.ui.components.popupEnter
import com.gai.assistant.ui.components.popupExit
import com.gai.assistant.data.MotionLevel
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.gai.assistant.ui.components.logoIntro
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.VisibilityThreshold
import com.gai.assistant.ui.components.rememberHaptic
import com.gai.assistant.ui.glass.GlassState
import com.gai.assistant.ui.glass.GlassSurface
import com.gai.assistant.ui.glass.LocalGlass
import com.gai.assistant.ui.theme.GAiTheme
import com.gai.assistant.ui.theme.LocalDesign
import com.gai.assistant.ui.theme.SystemBarsEffect
import com.gai.assistant.util.AiMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import androidx.compose.material.icons.rounded.History
import com.gai.assistant.util.OpenSoundPlayer
import kotlinx.coroutines.runBlocking

/**
 * Floating "ask" panel shown over whatever app you're in. Opened by the assistant
 * button (long-press home/power), headset voice command, share sheet, text selection
 * menu, launcher shortcuts and the Quick Settings tile.
 */
class AssistActivity : AppCompatActivity() {

    data class Request(val text: String, val voice: Boolean, val id: Long)

    private var request by mutableStateOf(Request("", false, 0L))
    private var sheetOpen by mutableStateOf(false)
    /** The user left (home / another app) while the half-screen answer was open. */
    private var leftWithSheet = false
    /** Ignore the result of a sheet we closed ourselves. */
    private var dropSheetResult = false
    private lateinit var actions: com.gai.assistant.actions.ActionRunner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        actions = com.gai.assistant.actions.ActionRunner(this)
        com.gai.assistant.actions.AndroidActions.refreshLanguages()
        val repo = settingsRepo
        val appScope = gaiApp.appScope
        val initial = runBlocking { repo.flow.first() }

        // Real cross-window blur behind the panel (Android 12+, if the device allows it).
        if (initial.liquidGlass && Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.also {
                it.blurBehindRadius = (28 * resources.displayMetrics.density).toInt()
            }
        }
        request = parse(intent, initial)
        if (savedInstanceState == null) OpenSoundPlayer.play(this, initial.openSound)

        setContent {
            val settings by repo.flow.collectAsStateWithLifecycle(initialValue = initial)
            GAiTheme(settings) { dark ->
                SystemBarsEffect(dark)
                val haptic = rememberHaptic(settings.haptics)
                val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()
                val matcher = remember(settings.actions) {
                    com.gai.assistant.actions.AndroidActions.matcher(this@AssistActivity, settings.actions)
                }
                val search: (String) -> Unit = { q ->
                    haptic()
                    // Save first (see MainActivity), then open the answer.
                    lifecycleScope.launch {
                        withContext(NonCancellable) { repo.addHistory(q) }
                        val waiting = AiMode.open(this@AssistActivity, q, settings.openMode, dark, toolbarColor, REQ_SHEET, newTask = true)
                        if (!waiting) finish()
                        sheetOpen = waiting
                    }
                }
                AssistOverlay(
                    settings = settings,
                    dark = dark,
                    request = request,
                    hidden = sheetOpen,
                    matcher = matcher,
                    onSearch = search,
                    onAsk = { q ->
                        // Commands (timer, route, …) run right here; the rest goes to AI Mode.
                        val cmd = matcher.match(q)
                        if (cmd == null) search(q) else {
                            haptic()
                            lifecycleScope.launch {
                                withContext(NonCancellable) { repo.addHistory(q) }
                                actions.run(cmd, settings.actions) { finish() }
                            }
                        }
                    },
                    onOpenRecent = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                .putExtra(MainActivity.EXTRA_OPEN_RECENT, true)
                        )
                        finish()
                    },
                    onOpenApp = {
                        startActivity(
                            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        finish()
                    },
                    onDismiss = { finish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sheetOpen = false
        val s = runBlocking { settingsRepo.flow.first() }
        OpenSoundPlayer.play(this, s.openSound)
        request = parse(intent, s)
    }

    override fun onStop() {
        super.onStop()
        // Screen turning off doesn't count as leaving.
        val interactive = (getSystemService(POWER_SERVICE) as android.os.PowerManager).isInteractive
        leftWithSheet = sheetOpen && interactive && !isChangingConfigurations
    }

    /**
     * This panel isn't in Recents, so coming back after leaving with a half-screen answer open
     * means the assistant button was pressed again (Android brings this task back instead of
     * starting a new panel). Close that old answer and show a fresh panel.
     */
    override fun onRestart() {
        super.onRestart()
        if (!leftWithSheet) return
        leftWithSheet = false
        if (sheetOpen) {
            dropSheetResult = true
            @Suppress("DEPRECATION")
            finishActivity(REQ_SHEET)
            sheetOpen = false
        }
        val s = runBlocking { settingsRepo.flow.first() }
        OpenSoundPlayer.play(this, s.openSound)
        request = parse(Intent(Intent.ACTION_ASSIST), s)
    }

    @Deprecated("Needed for partial Custom Tabs started for result")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_SHEET) return
        if (dropSheetResult) dropSheetResult = false else finish()
    }

    private fun parse(i: Intent?, s: AppSettings): Request {
        val text = i?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            ?: i?.getStringExtra(Intent.EXTRA_TEXT)
            ?: ""
        val voice = text.isBlank() && when (i?.action) {
            Intent.ACTION_VOICE_COMMAND, ACTION_VOICE -> true
            Intent.ACTION_ASSIST -> s.assistStart == AssistStart.VOICE
            else -> false
        }
        return Request(text.trim(), voice, System.nanoTime())
    }

    companion object {
        const val ACTION_VOICE = "com.gai.assistant.action.VOICE"
        const val ACTION_ASK = "com.gai.assistant.action.ASK"
        private const val REQ_SHEET = 42
    }
}

@Composable
private fun AssistOverlay(
    settings: AppSettings,
    dark: Boolean,
    request: AssistActivity.Request,
    hidden: Boolean,
    matcher: com.gai.assistant.actions.CommandMatcher,
    onSearch: (String) -> Unit,
    onAsk: (String) -> Unit,
    onOpenApp: () -> Unit,
    onOpenRecent: () -> Unit,
    onDismiss: () -> Unit,
) {
    val visible = remember { MutableTransitionState(false) }
    LaunchedEffect(hidden) { visible.targetState = !hidden }

    // No app-drawn backdrop here: the window behind is blurred by the system instead.
    val glass = remember(dark) { GlassState(dark, emptyList(), Color.Transparent, { 0f }, hasBackdrop = false) }

    Box(Modifier.fillMaxSize()) {
        val off = settings.motion == MotionLevel.OFF
        AnimatedVisibility(
            visibleState = visible,
            enter = if (off) EnterTransition.None else fadeIn(tween(260)),
            exit = if (off) ExitTransition.None else fadeOut(tween(180)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (dark) 0.45f else 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
            )
        }
        AnimatedVisibility(
            visibleState = visible,
            // Style chosen in Settings (Rise, Pop, Unfold, Slide, Fade); contents then build up in turn.
            enter = popupEnter(settings.popupAnimation, settings.motion, TransformOrigin(0.5f, 1f)),
            exit = popupExit(settings.popupAnimation, settings.motion, TransformOrigin(0.5f, 1f)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            CompositionLocalProvider(LocalGlass provides if (settings.liquidGlass) glass else null) {
                AssistPanel(settings, request, matcher, onSearch, onAsk, onOpenApp, onOpenRecent)
            }
        }
    }
}

@Composable
private fun AssistPanel(
    settings: AppSettings,
    request: AssistActivity.Request,
    matcher: com.gai.assistant.actions.CommandMatcher,
    onSearch: (String) -> Unit,
    onAsk: (String) -> Unit,
    onOpenApp: () -> Unit,
    onOpenRecent: () -> Unit,
) {
    var text by rememberSaveable(request.id) { mutableStateOf(request.text) }
    val voice = rememberVoiceInput(settings.voiceLanguage) { spoken ->
        if (settings.autoSendVoice) onAsk(spoken)
        if (!settings.autoSendVoice) text = spoken
    }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(request.id) {
        delay(120) // let the panel attach before focusing
        if (request.voice) {
            if (!voice.controller.listening) voice.toggle()
        } else {
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }

    GlassSurface(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(10.dp),
        shape = LocalDesign.current.panel,
    ) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)) {
            Row(Modifier.introReveal(true, 1), verticalAlignment = Alignment.CenterVertically) {
                GAiLogo(settings.iconVariant, 28.dp, Modifier.logoIntro(true))
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (settings.history.isNotEmpty()) {
                    IconButton(onClick = onOpenRecent) {
                        Icon(Icons.Rounded.History, stringResource(R.string.recent_chats))
                    }
                }
                IconButton(onClick = onOpenApp) {
                    Icon(Icons.Rounded.OpenInFull, stringResource(R.string.open_app))
                }
            }
            Spacer(Modifier.height(8.dp))
            val command = remember(text, matcher) { matcher.match(text) }
            com.gai.assistant.actions.ActionPreview(
                command = command,
                tr = com.gai.assistant.actions.rememberTr(),
                onSearchInstead = { onSearch(text) },
            )
            AskBar(
                text = text,
                onTextChange = { text = it },
                onSend = { if (text.isNotBlank()) onAsk(text) },
                voice = voice,
                focusRequester = focus,
                modifier = Modifier.fillMaxWidth().introReveal(true, 2),
            )
            Spacer(Modifier.height(10.dp))
            // Your recent questions when there are any, otherwise suggestions.
            val suggestions = if (settings.history.isNotEmpty()) {
                settings.history.take(6).map { Icons.Rounded.History to it.text }
            } else listOf(
                Icons.Rounded.Lightbulb to stringResource(R.string.suggestion_1),
                Icons.Rounded.AutoAwesome to stringResource(R.string.suggestion_2),
                Icons.Rounded.Newspaper to stringResource(R.string.suggestion_3),
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).introReveal(true, 3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suggestions.forEach { (icon, s) -> GlassChip(s, icon) { onAsk(s) } }
            }
        }
    }
}
