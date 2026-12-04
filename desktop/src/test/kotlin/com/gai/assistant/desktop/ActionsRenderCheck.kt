package com.gai.assistant.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Density
import com.gai.assistant.actions.ActionCategory
import com.gai.assistant.actions.ActionCategoryEditor
import com.gai.assistant.actions.ActionsConfig
import com.gai.assistant.actions.ActionsOverview
import com.gai.assistant.actions.inSettingsOrder
import com.gai.assistant.data.AppSettings
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.ThemeMode
import com.gai.assistant.ui.glass.GlassBackground
import com.gai.assistant.ui.theme.GAiThemeCore
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/** Offscreen renders of the command card, running timers, the Actions settings and the alarm card. */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "build/actions-render").apply { mkdirs() }
    fun shot(name: String, w: Int, h: Int, s: AppSettings, lang: String = "en", content: @Composable () -> Unit) {
        val scene = ImageComposeScene(w * 2, h * 2, Density(2f)) {
            CompositionLocalProvider(LocalLang provides Lang(lang)) {
                GAiThemeCore(s, platformScheme = { null }) { dark ->
                    Box(Modifier.fillMaxSize()) { GlassBackground(enabled = s.liquidGlass, dark = dark) { content() } }
                }
            }
        }
        var ms = 0L
        var img = scene.render(0)
        while (ms <= 1500) { img = scene.render(ms * 1_000_000L); ms += 16 }
        File(out, "$name.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
        println("  $name.png")
    }
    val darkGlass = AppSettings(themeMode = ThemeMode.DARK, designStyle = DesignStyle.GLASS)
    val lightMat = AppSettings(themeMode = ThemeMode.LIGHT, designStyle = DesignStyle.MATERIAL)
    val now = System.currentTimeMillis()
    val timers = listOf(
        DesktopTimers.Item(1, false, now + 299_000, 300),
        DesktopTimers.Item(2, true, now + 8 * 3_600_000L),
    )

    fun popup(name: String, s: AppSettings, text: String, lang: String, withTimers: Boolean) {
        val m = DesktopActions.matcher(ActionsConfig())
        val cmd = m.match(text)
        println("$text -> $cmd")
        val h = 268 + (if (cmd != null) 62 else 0) + (if (withTimers) 46 else 0)
        shot(name, 460, h, s, lang) {
            PopupContent(
                text = text, onText = {}, voiceActive = false, history = emptyList(), showRecent = false,
                onToggleRecent = {}, onRemove = {}, onClearAll = {},
                focus = remember { FocusRequester() }, onSend = {}, onAsk = {},
                onMic = {}, onSettings = {}, onClose = {},
                command = cmd, timers = if (withTimers) timers else emptyList(),
            )
        }
    }
    popup("popup-timer-dark", darkGlass, "Set a timer for 10 minutes", "en", true)
    popup("popup-route-ru-light", lightMat, "Маршрут до Красной площади", "ru", false)
    popup("popup-event-dark", darkGlass, "remind me to call the dentist tomorrow at 9 am", "en", false)
    popup("popup-search-dark", darkGlass, "What is the tallest building in Europe?", "en", false)

    val custom = ActionsConfig()
        .withPhrases(ActionCategory.TIMER, com.gai.assistant.actions.DefaultPhrases.of(ActionCategory.TIMER) + "pasta timer {duration}")
        .withHandler(ActionCategory.MUSIC, "spotify")
    shot("settings-overview-dark", 580, 1180, darkGlass) {
        val lang = LocalLang.current
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ActionsOverview(
                custom, inSettingsOrder(DesktopActions.available), { lang[it] }, DesktopActions.matcher(custom),
                { c -> DesktopActions.handlerName(c, custom.handler(c), lang) }, {}, {},
            )
        }
    }
    shot("settings-timer-light", 580, 900, lightMat) {
        val lang = LocalLang.current
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ActionCategoryEditor(ActionCategory.TIMER, custom, { lang[it] }, DesktopActions.handlers(ActionCategory.TIMER, lang)) {}
        }
    }
    shot("settings-music-ru-dark", 580, 700, darkGlass, "ru") {
        val lang = LocalLang.current
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            ActionCategoryEditor(ActionCategory.MUSIC, custom, { lang[it] }, DesktopActions.handlers(ActionCategory.MUSIC, lang)) {}
        }
    }
    for (tag in listOf("zh", "hi", "es")) {
        val cfg = ActionsConfig(languages = setOf("en", tag))
        shot("settings-overview-$tag", 580, 760, if (tag == "es") lightMat else darkGlass, tag) {
            val lang = LocalLang.current
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                ActionsOverview(
                    cfg, inSettingsOrder(DesktopActions.available), { lang[it] }, DesktopActions.matcher(cfg),
                    { c -> DesktopActions.handlerName(c, cfg.handler(c), lang) }, {}, {},
                )
            }
        }
    }
    run {
        com.gai.assistant.actions.PhraseLanguages.setAuto("ja")
        val cmd = DesktopActions.matcher(ActionsConfig()).match("明日の9時に牛乳を買うとリマインドして")
        println("ja -> $cmd")
        shot("popup-ja-event", 460, 330, darkGlass, "ja") {
            PopupContent(
                text = "明日の9時に牛乳を買うとリマインドして", onText = {}, voiceActive = false, history = emptyList(), showRecent = false,
                onToggleRecent = {}, onRemove = {}, onClearAll = {}, focus = remember { FocusRequester() }, onSend = {}, onAsk = {},
                onMic = {}, onSettings = {}, onClose = {}, command = cmd,
            )
        }
    }
    shot("ringing-dark", 360, 150, darkGlass) { RingingCard(timers[0], true, true) {} }
    shot("ringing-light", 360, 150, lightMat) { RingingCard(timers[1], false, false) {} }
    println("rendered to ${out.absolutePath}")
}
